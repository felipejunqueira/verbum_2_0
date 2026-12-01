#!/usr/bin/env python3
"""
Phase 4 NLI Model Battle & Selective Quantization Benchmark for Verbum (ASAG).

Benchmarks 6+ configurations across all 32 blind adversarial Portuguese cases
in `stress_dataset_32.json` against the frozen rubrics in `TheologicalRubrics.kt`:
  1. MiniLMv2_FP16_Baseline (exact Kotlin NeuroSymbolicAsagEngine replication)
  2. MiniLMv2_FP16_AlgoV2 (cross-clause contradiction fix + 2-clause sliding window + threshold sweep)
  3. mDeBERTaV3_Quantized_Community (322.7 MiB INT8 - documents quantization collapse)
  4. mDeBERTaV3_FP16 (533.0 MiB clean FP16, Baseline + AlgoV2)
  5. mDeBERTaV3_Selective_MatMul_INT8 (383.9 MiB custom selective INT8: MatMul+Gather QInt8,
     reduce_range=True, per_channel=True, excluding FFN output/dense + pooler + classifier)
  6. Hybrid_BiEncoder_Plus_NLI (paraphrase-multilingual-MiniLM-L12-v2 INT8 112.6 MiB + NLI rescue)

Outputs full per-case and aggregate metrics to `asag_model_battle_results.json`.
"""

from __future__ import annotations

import json
import math
import re
import time
import unicodedata
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

import numpy as np
import onnxruntime as ort
from tokenizers import Tokenizer

TOOLS_DIR = Path("/home/felipe/Documents/verbum_2_0/tools")
DATASET_PATH = TOOLS_DIR / "stress_dataset_32.json"
BASELINE_JSONL_PATH = TOOLS_DIR / "stress_baseline_motog30.jsonl"
RESULTS_PATH = TOOLS_DIR / "asag_model_battle_results.json"

CACHE_DIR = Path("/home/felipe/.cache/verbum_nli_bench")
MINILM_DIR = CACHE_DIR / "model"
MDEBERTA_DIR = CACHE_DIR / "mdeberta"
EMBEDDER_DIR = CACHE_DIR / "embedder"


# ---------------------------------------------------------------------------
# Exact Frozen Rubrics from TheologicalRubrics.kt (DO NOT MODIFY)
# ---------------------------------------------------------------------------

@dataclass(frozen=True)
class Concept:
    id: str
    label: str
    description: str
    keywords: tuple[str, ...]
    synonyms: tuple[str, ...] = ()
    negations: tuple[str, ...] = ()
    atomic_statement: str = ""
    chronological_order: tuple[str, ...] = ()
    alternative_statements: tuple[str, ...] = ()
    weight: float = 1.0

    @property
    def statement(self) -> str:
        return self.atomic_statement if self.atomic_statement else self.description

    def all_statements(self) -> list[str]:
        raw = [self.statement, *self.alternative_statements]
        out: list[str] = []
        for s in raw:
            if s.strip() and s not in out:
                out.append(s)
        return out


def _c(
    cid: str,
    label: str,
    desc: str,
    kw: list[str],
    syn: list[str] | None = None,
    neg: list[str] | None = None,
    atomic: str = "",
    order: list[str] | None = None,
    alt_atomic: list[str] | None = None,
) -> Concept:
    return Concept(
        id=cid,
        label=label,
        description=desc,
        keywords=tuple(kw),
        synonyms=tuple(syn or ()),
        negations=tuple(neg or ()),
        atomic_statement=atomic if atomic else desc,
        chronological_order=tuple(order or ()),
        alternative_statements=tuple(alt_atomic or ()),
    )


RUBRICS: dict[str, list[Concept]] = {
    "daniel_2_estatua": [
        _c(
            "ouro_babilonia", "Cabeça de Ouro = Império Babilônico",
            "Identifica a cabeça de ouro como Nabucodonosor e o Império de Babilônia (605-539 a.C.).",
            ["ouro", "babilonia", "babilônia", "nabucodonosor"],
            ["imperio babilonico", "cabeça de ouro", "primeiro reino", "metal dourado"],
            ["nao era babilonia", "nunca foi ouro", "cabeca de ouro era roma"],
            atomic="A cabeça de ouro representa Babilônia.",
            alt_atomic=["O metal dourado representa o império babilônico."],
        ),
        _c(
            "metais_imperios_sucessivos", "Sucessão dos Impérios (Prata, Bronze e Ferro)",
            "Menciona os reinos subsequentes na ordem correta: Medo-Pérsia (prata), Grécia (bronze) e Roma (ferro).",
            ["prata", "bronze", "ferro", "media persia", "grecia", "roma"],
            ["persas", "medo-persia", "medo persa", "medio persa", "alexandre", "romanos", "imperio romano"],
            ["grecia veio antes da medo persia", "roma veio antes da grecia"],
            atomic="Os impérios são Medo-Pérsia, Grécia e Roma.",
            order=["Babilonia", "Medo_Persia", "Grecia", "Roma"],
            alt_atomic=["Os persas, os gregos e o império romano sucederam Babilônia."],
        ),
        _c(
            "pes_divisao_europa", "Pés de Ferro e Barro = Europa Dividida",
            "Explica que o ferro e o barro representam reinos divididos e frágeis que não se fundem.",
            ["barro", "ferro e barro", "divisao", "divisão", "europa"],
            ["reinos divididos", "pes da estatua", "pes misturados", "nacoes divididas"],
            ["reinos unidos para sempre", "sem divisao"],
            atomic="Os pés de ferro e barro representam reinos divididos.",
        ),
        _c(
            "pedra_reino_deus", "Pedra Sem Mãos = Reino Eterno de Deus",
            "Compreende que a pedra simboliza a intervenção soberana de Cristo estabelecendo Seu Reino Eterno.",
            ["pedra", "reino de deus", "reino eterno", "cristo", "jesus"],
            ["segunda vinda", "rocha", "destroi a estatua", "pedra cortada sem maos", "governo eterno de deus"],
            ["pedra representa imperio humano", "reino passageiro", "imperio humano passageiro"],
            atomic="A pedra representa o reino eterno de Deus.",
            alt_atomic=["A rocha traz o governo eterno de Deus."],
        ),
    ],
    "daniel_3_fornalha": [
        _c(
            "lealdade_inabalavel", "Lealdade Incondicional a Deus",
            "Destaca a coragem de Sadraque, Mesaque e Abede-Nego em obedecer a Deus acima de decretos humanos.",
            ["fidelidade", "lealdade", "obedecer a deus", "coragem", "sadraque"],
            ["mesaque", "abede nego", "tres jovens", "permaneceram fieis"],
            atomic="Sadraque, Mesaque e Abede-Nego permaneceram fiéis e obedeceram a Deus acima do decreto do rei.",
        ),
        _c(
            "recusa_idolatria", "Recusa à Adoração da Imagem de Ouro",
            "Reconhece a recusa de prostrar-se perante a estátua como obediência ao 2º Mandamento.",
            ["idolatria", "estatua de ouro", "prostrar", "imagem", "mandamento"],
            ["nao se curvaram", "recusaram adorar", "nao adorar outros deuses"],
            atomic="Os três jovens recusaram prostrar-se diante da estátua de ouro porque rejeitaram a idolatria.",
        ),
        _c(
            "quarto_homem_presenca", "A Presença de Cristo (O Quarto Homem)",
            "Identifica o Quarto Homem na fornalha como o próprio Filho de Deus ao lado de Seus servos.",
            ["quarto homem", "filho de deus", "cristo", "jesus", "presenca de deus"],
            ["anjo do senhor", "caminhava no fogo", "quarto ser"],
            atomic="Um quarto homem semelhante ao Filho de Deus apareceu dentro da fornalha andando com os três jovens.",
        ),
        _c(
            "livramento_divino", "Livramento Soberano das Chamas",
            "Ressalta que o fogo apenas queimou as amarras e Deus os preservou intactos.",
            ["livramento", "salvou", "fogo nao queimou", "intactos", "libertos"],
            ["livrou da fornalha", "sem cheiro de fumaca", "milagre"],
            atomic="Deus livrou os três jovens da fornalha ardente sem que o fogo os queimasse.",
        ),
    ],
    "daniel_8_2300_dias": [
        _c(
            "decreto_457ac", "Ponto de Partida: Decreto de 457 a.C.",
            "Identifica o 7º ano do rei Artaxerxes Longímano com o decreto de restauração de Jerusalém.",
            ["457", "artaxerxes", "decreto", "restauracao", "jerusalem"],
            ["457 a.c", "inicio da profecia", "decreto para restaurar"],
            atomic="A profecia das 2300 tardes e manhãs começou com o decreto de Artaxerxes em 457 a.C. para restaurar Jerusalém.",
            order=["Decreto_457aC", "Cruz_31dC", "Purificacao_1844"],
        ),
        _c(
            "principio_dia_ano", "Princípio Profético Dia-Ano (Ez 4:6, Nm 14:34)",
            "Compreende que 2300 tardes e manhãs proféticas equivalem a 2300 anos literais na história.",
            ["dia ano", "2300 anos", "dia por ano", "tardes e manhas"],
            ["anos literais", "tempo profetico", "principio biblico"],
            atomic="Pelo princípio bíblico dia-ano, 2300 tardes e manhãs proféticas equivalem a 2300 anos literais.",
        ),
        _c(
            "setenta_semanas_messias", "As 70 Semanas Cortadas e a Cruz (27 e 31 d.C.)",
            "Explica que as primeiras 70 semanas (490 anos) apontavam para o Batismo e Crucificação de Cristo.",
            ["70 semanas", "batismo", "cruz", "messias", "31 dc", "27 dc"],
            ["morte de cristo", "sacrificio", "confirmou a alianca", "cortadas"],
            atomic="As 70 semanas apontam para o batismo de Jesus em 27 d.C. e Sua morte na cruz em 31 d.C.",
        ),
        _c(
            "juizo_1844_santuario", "Purificação do Santuário e Juízo em 1844",
            "Indica que o término em 1844 d.C. marca o Juízo Investigativo no Santuário Celestial (Antítipo do Yom Kippur).",
            ["1844", "santuario", "purificacao", "juizo investigativo", "santo dos santos"],
            ["dia da expiacao celestial", "juizo pre-advento", "santuario celestial"],
            atomic="Em 1844 iniciou-se a purificação do santuário celestial e o juízo investigativo.",
        ),
    ],
    "apocalipse_nova_jerusalem": [
        _c(
            "deus_com_homens", "O Tabernáculo de Deus com os Homens",
            "O ponto culminante da redenção: comunhão direta e face a face com Deus para sempre.",
            ["tabernaculo de deus", "deus com os homens", "habitara com eles", "face a face"],
            ["comunhao eterna", "presenca real de deus", "estarao com cristo"],
        ),
        _c(
            "fim_dor_lagrimas", "O Fim do Sofrimento, Morte e Choro",
            "Promessa consoladora de que as primeiras coisas passaram e Deus enxugará toda lágrima.",
            ["nao havera mais morte", "dor", "choro", "pranto", "lagrimas"],
            ["sem morte", "sem sofrimento", "primeiras coisas passaram"],
        ),
        _c(
            "rio_arvore_vida", "O Rio da Água da Vida e a Árvore da Vida",
            "A fonte de vitalidade infinita procedente do trono de Deus e do Cordeiro.",
            ["rio da agua da vida", "arvore da vida", "trono de deus", "cordeiro", "doze frutos"],
            ["aguas cristalinas", "folhas para a cura", "fruto todo mes"],
        ),
        _c(
            "nova_terra_restauracao", "A Restauração Total do Paraíso Perdido",
            "Novo céu e nova terra onde habita a justiça perfeita e a paz sem fim.",
            ["novo ceu e nova terra", "nova jerusalem", "restauracao", "paraíso", "eterna paz"],
            ["terra renovada", "heranca dos salvos", "ouro puro e jaspe"],
        ),
    ],
    "genesis_6_diluvio": [
        _c(
            "corrupcao_juizo_diluvio", "Corrupção da Terra e Juízo do Dilúvio",
            "Explica que a violência e corrupção generalizada trouxeram o juízo universal das águas.",
            ["diluvio", "corrupcao", "violencia", "maldade"],
            ["juizo de deus", "aguas do diluvio", "choveu quarenta dias"],
            ["nao houve diluvio", "diluvio foi mito", "nunca choveu"],
            atomic="Deus enviou o dilúvio por causa da grande corrupção, maldade e violência da humanidade.",
        ),
        _c(
            "arca_fe_noe", "Fé e Obediência de Noé na Construção da Arca",
            "Destaca Noé como pregador da justiça que construiu a arca de madeira de gofer em obediência.",
            ["obediencia", "pregador", "justica", "madeira de gofer", "construiu a arca"],
            ["noe foi fiel", "achou graca", "entrou na arca"],
            ["nao construiu arca", "noe desobedeceu"],
            atomic="Noé agiu com fé e obediência a Deus ao construir a arca.",
        ),
        _c(
            "salvacao_oito_pessoas", "Preservação da Família e dos Animais",
            "Identifica o livramento de oito pessoas e dos animais trazidos à arca.",
            ["oito pessoas", "familia", "animais", "salvacao"],
            ["oito almas", "casais de animais", "preservados na arca"],
            ["ninguem se salvou", "todos morreram na arca"],
            atomic="Oito pessoas da família de Noé e os animais foram salvos dentro da arca.",
        ),
        _c(
            "alianca_arco_iris", "Aliança Divina e o Sinal do Arco-Íris",
            "Reconhece o arco-íris nas nuvens como sinal da promessa de Deus de não destruir outra vez com dilúvio.",
            ["arco iris", "alianca", "promessa", "misericordia"],
            ["arco nas nuvens", "nunca mais diluvio", "sinal da alianca"],
            ["sem alianca", "havera outro diluvio"],
            atomic="O arco-íris nas nuvens é o sinal da aliança de Deus prometendo não destruir novamente a terra com um dilúvio.",
        ),
    ],
    "exodo_20_sabado": [
        _c(
            "quarto_mandamento_setimo_dia", "Quarto Mandamento e o Sétimo Dia",
            "Identifica o sábado como o sétimo dia santificado no Quarto Mandamento do Decálogo.",
            ["sabado", "setimo dia", "quarto mandamento", "decalogo"],
            ["lei de deus", "dez mandamentos", "exodo 20"],
            ["sabado foi abolido", "nao e o setimo dia", "mudou para domingo"],
            atomic="O sábado é o sétimo dia santificado por Deus no Quarto Mandamento.",
        ),
        _c(
            "memorial_criacao_descanso", "Memorial da Criação (Gênesis 2:1-3)",
            "Explica que Deus descansou, abençoou e santificou o sétimo dia na semana da criação.",
            ["criacao", "criador", "descansou", "abencoou", "santificou"],
            ["memorial da criacao", "fez os ceus e a terra", "seis dias"],
            ["apenas para judeus", "criado no sinai"],
            atomic="O sábado é o memorial da criação porque Deus descansou, abençoou e santificou o sétimo dia.",
        ),
        _c(
            "selo_sinal_deus_vivo", "Selo do Deus Vivo e Sinal de Aliança",
            "Reconhece o sábado com nome, título de Criador e jurisdição universal como sinal entre Deus e Seu povo.",
            ["selo de deus", "santificacao", "autoridade", "jurisdicao"],
            ["sinal entre mim e vos", "ezequiel 20", "adorai o criador"],
            ["nao e sinal", "sem autoridade"],
            atomic="O sábado funciona como selo do Deus Criador e sinal de aliança com Seu povo.",
        ),
        _c(
            "perpetuidade_cristo_eternidade", "Perpetuidade e Exemplo de Jesus Cristo",
            "Compreende que Cristo guardou o sábado e que os salvos adorarão de sábado a sábado na Nova Terra.",
            ["perpetuo", "eterno", "senhor do sabado", "nova terra", "fidelidade"],
            ["costume de jesus", "isaias 66", "de um sabado ao outro"],
            ["cravado na cruz", "terminou na cruz", "nao precisa guardar"],
            atomic="Jesus guardou o sábado como exemplo perpétuo e ele continuará sendo observado na Nova Terra.",
        ),
    ],
}


# ---------------------------------------------------------------------------
# Exact Symbolic / Knowledge Graph Logic (from AsagTextUtils, AsagScoringEngine,
# and KnowledgeGraphEngine)
# ---------------------------------------------------------------------------

STRICT_FUZZY_MIN_LENGTH = 6
STRICT_STEM_MIN_LENGTH = 5
MIN_FUZZY_SIMILARITY = 0.80

NEGATION_TOKENS = {"nao", "nunca", "jamais", "sem", "nem", "tampouco", "nada"}
NEGATION_PATTERNS = [
    "nao", "não", "jamais", "nunca", "de forma alguma", "de modo algum",
    "nem", "tampouco", "falso que", "nao era", "não era", "nao foi", "não foi",
    "nada de", "sem qualquer",
]
FUZZY_COLLISION_WORDS = {
    "outro", "outra", "outros", "outras",
    "morta", "corta", "porta", "parte", "ponto",
    "forma", "foram", "mundo", "muito", "santo", "santa",
}
NON_ANSWER_TOKEN_SEQUENCES = [
    ["nao", "sei"],
    ["nao", "me", "lembro"],
    ["sei", "la"],
    ["esqueci"],
    ["nao", "faco", "ideia"],
]
PORTUGUESE_SUFFIXES = [
    "amento", "imento", "idades", "idade", "istas", "ista",
    "acoes", "acao", "icoes", "icao", "mente",
    "ados", "adas", "ado", "ada",
    "idos", "idas", "ido", "ida",
    "icos", "icas", "ico", "ica",
    "osos", "osas", "oso", "osa",
    "eiros", "eiras", "eiro", "eira",
    "avam", "avas", "ava",
    "eram", "eras", "era",
    "iram", "iras", "ira",
    "aria", "eria", "iria",
    "ores", "oras", "or",
    "eza",
]


def normalize_text(text: str) -> str:
    nfd = unicodedata.normalize("NFD", text.lower())
    no_accents = "".join(ch for ch in nfd if unicodedata.category(ch) != "Mn")
    cleaned = re.sub(r"[^a-z0-9\s]", " ", no_accents)
    return re.sub(r"\s+", " ", cleaned).strip()


def tokenize(text: str) -> list[str]:
    norm = normalize_text(text)
    return norm.split() if norm else []


NORMALIZED_NEGATION_PATTERN_TOKENS = [
    toks for toks in (tokenize(p) for p in NEGATION_PATTERNS) if toks
]


def split_into_sentences(text: str) -> list[str]:
    if not text.strip():
        return []
    return [s.strip() for s in re.split(r"[.?!;\n]+", text) if s.strip()]


def contains_contiguous_sequence(haystack: list[str], needle: list[str]) -> bool:
    if not needle or len(haystack) < len(needle):
        return False
    n = len(needle)
    for i in range(len(haystack) - n + 1):
        if haystack[i : i + n] == needle:
            return True
    return False


def is_non_answer(student_answer: str) -> bool:
    tokens = tokenize(student_answer)
    if not tokens:
        return True
    return any(contains_contiguous_sequence(tokens, seq) for seq in NON_ANSWER_TOKEN_SEQUENCES)


def levenshtein_distance(s1: str, s2: str) -> int:
    if s1 == s2:
        return 0
    if not s1:
        return len(s2)
    if not s2:
        return len(s1)
    prev = list(range(len(s2) + 1))
    curr = [0] * (len(s2) + 1)
    for i, c1 in enumerate(s1):
        curr[0] = i + 1
        for j, c2 in enumerate(s2):
            cost = 0 if c1 == c2 else 1
            curr[j + 1] = min(curr[j] + 1, prev[j + 1] + 1, prev[j] + cost)
        prev, curr = curr, prev
    return prev[len(s2)]


def levenshtein_similarity(s1: str, s2: str) -> float:
    if s1 == s2:
        return 1.0
    m = max(len(s1), len(s2))
    return 1.0 if m == 0 else (m - levenshtein_distance(s1, s2)) / m


def extract_portuguese_stem(word: str) -> str:
    for suffix in PORTUGUESE_SUFFIXES:
        if word.endswith(suffix) and (len(word) - len(suffix)) >= STRICT_STEM_MIN_LENGTH:
            return word[: len(word) - len(suffix)]
    if word.endswith(("res", "zes", "nes", "les")) and (len(word) - 2) >= STRICT_STEM_MIN_LENGTH:
        return word[:-2]
    if word.endswith(("as", "os", "es")) and (len(word) - 1) >= STRICT_STEM_MIN_LENGTH:
        return word[:-1]
    return word


def is_stem_match(w1: str, w2: str) -> bool:
    if w1 == w2:
        return True
    if len(w1) < STRICT_STEM_MIN_LENGTH or len(w2) < STRICT_STEM_MIN_LENGTH:
        return False
    s1 = extract_portuguese_stem(w1)
    s2 = extract_portuguese_stem(w2)
    return len(s1) >= STRICT_STEM_MIN_LENGTH and len(s2) >= STRICT_STEM_MIN_LENGTH and s1 == s2


def is_word_match(token: str, target: str, fuzzy_thr: float = 0.80) -> bool:
    if token == target:
        return True
    if is_stem_match(token, target):
        return True
    if token in FUZZY_COLLISION_WORDS or target in FUZZY_COLLISION_WORDS:
        return False
    if min(len(token), len(target)) >= STRICT_FUZZY_MIN_LENGTH:
        return levenshtein_similarity(token, target) >= max(fuzzy_thr, MIN_FUZZY_SIMILARITY)
    return False


def is_phrase_match(slice_toks: list[str], target_toks: list[str], fuzzy_thr: float = 0.80) -> bool:
    if len(slice_toks) != len(target_toks):
        return False
    if all(is_word_match(a, b, fuzzy_thr) for a, b in zip(slice_toks, target_toks)):
        return True
    s1 = " ".join(slice_toks)
    s2 = " ".join(target_toks)
    if min(len(s1), len(s2)) < STRICT_FUZZY_MIN_LENGTH:
        return False
    return levenshtein_similarity(s1, s2) >= max(fuzzy_thr, MIN_FUZZY_SIMILARITY)


def check_negation_window(tokens: list[str], start_idx: int, end_idx: int, window_size: int = 3) -> bool:
    prev_start = max(0, start_idx - window_size)
    prev_tokens = tokens[prev_start:start_idx]
    if any(t in NEGATION_TOKENS for t in prev_tokens):
        return True
    for pat in NORMALIZED_NEGATION_PATTERN_TOKENS:
        if contains_contiguous_sequence(prev_tokens, pat):
            return True
    if end_idx < len(tokens) and tokens[end_idx] in {"nao", "nunca", "jamais"}:
        return True
    return False


def symbolic_explicit_negation(concept: Concept, student_answer: str) -> bool:
    sentences = split_into_sentences(student_answer)
    prep = [tokenize(s) for s in sentences]
    for exp_neg in concept.negations:
        neg_toks = tokenize(exp_neg)
        if neg_toks and any(contains_contiguous_sequence(st, neg_toks) for st in prep):
            return True
    valid_terms = [normalize_text(t) for t in (*concept.keywords, *concept.synonyms) if normalize_text(t)]
    for toks in prep:
        for term in valid_terms:
            tt = [x for x in term.split(" ") if x]
            if not tt:
                continue
            if len(tt) == 1:
                tw = tt[0]
                for i, tok in enumerate(toks):
                    if is_word_match(tok, tw) and check_negation_window(toks, i, i + 1, 3):
                        return True
            else:
                m = len(tt)
                if len(toks) >= m:
                    for i in range(len(toks) - m + 1):
                        if is_phrase_match(toks[i : i + m], tt) and check_negation_window(toks, i, i + m, 3):
                            return True
    return False


GRAPH_NODE_ALIASES: dict[str, list[str]] = {
    "babilonia": ["babilônia", "babilonia", "nabucodonosor", "cabeca de ouro", "imperio babilonico"],
    "medo_persia": ["medo-persia", "medo persia", "media-persia", "media persia", "medio persa", "medo persa", "persas", "persia", "peito de prata"],
    "grecia": ["grécia", "grecia", "gregos", "alexandre", "ventre de bronze"],
    "roma": ["roma", "romanos", "imperio romano", "pernas de ferro"],
    "dec_457": [],
    "decreto_457ac": ["457", "457 ac", "artaxerxes", "decreto de 457"],
    "cruz_31dc": ["31 dc", "cruz", "crucificacao", "morte de cristo", "70 semanas"],
    "purificacao_1844": ["1844", "juizo investigativo", "purificacao do santuario", "2300 tardes e manhas"],
}


def verify_chronological_order(student_answer: str, ordered_node_names: tuple[str, ...]) -> list[str]:
    if len(ordered_node_names) < 2:
        return []
    norm = normalize_text(student_answer)
    if not norm:
        return []
    positions: list[tuple[int, str, int]] = []
    for idx, node_name in enumerate(ordered_node_names):
        key = node_name.lower()
        aliases = [node_name.replace("_", " ")] + GRAPH_NODE_ALIASES.get(key, [])
        first_pos: int | None = None
        for al in aliases:
            na = normalize_text(al)
            if len(na) < 3:
                continue
            m = re.search(rf"(^|\s){re.escape(na)}(\s|$)", norm)
            if m:
                pos = m.start()
                if first_pos is None or pos < first_pos:
                    first_pos = pos
        if first_pos is not None:
            positions.append((idx, node_name.replace("_", " "), first_pos))
    if len(positions) < 2:
        return []
    violations: list[str] = []
    for i in range(len(positions)):
        for j in range(i + 1, len(positions)):
            if positions[i][2] > positions[j][2]:
                violations.append(f"{positions[j][1]} before {positions[i][1]}")
    return violations


def has_topic_overlap(text: str, concept: Concept) -> bool:
    student_tokens = {t for t in tokenize(text) if len(t) >= 4}
    if not student_tokens:
        return False
    prop_tokens = {
        t
        for src in (*concept.keywords, *concept.synonyms, concept.statement)
        for t in tokenize(src)
        if len(t) >= 4
    }
    return any(
        st in prop_tokens or any(is_stem_match(st, pt) for pt in prop_tokens)
        for st in student_tokens
    )


# ---------------------------------------------------------------------------
# Clause Splitting (Baseline & AlgoV2)
# ---------------------------------------------------------------------------

CLAUSE_SPLIT_RE = re.compile(
    r"[.!?;\\n]+|,\s+(?=(?:e|mas|por[eé]m|depois|j[aá]|enquanto|o |a |os |as ))"
)


def split_clauses_baseline(answer: str) -> list[str]:
    cleaned = answer.strip()
    if not cleaned:
        return []
    parts = [p.strip() for p in re.split(r"[.!?;\\n]+|,\s+(?=(?:e|mas|por[eé]m|depois|j[aá]|enquanto|o |a |os |as ))", cleaned) if len(p.strip()) >= 4]
    # Note: in Kotlin regex [.!?;\\n]+ had literal \n inside string, which in Kotlin Regex("[.!?;\n]+") is newline
    parts = [p.strip() for p in re.split(r"[.!?; \n]+".replace(" ", "") + r"|,\s+(?=(?:e|mas|por[eé]m|depois|j[aá]|enquanto|o |a |os |as ))", cleaned) if len(p.strip()) >= 4]
    seen: list[str] = []
    for item in [cleaned, *parts]:
        if item not in seen:
            seen.append(item)
    return seen[:8]


def split_clauses_v1_exact(answer: str) -> list[str]:
    cleaned = answer.strip()
    if not cleaned:
        return []
    parts = [
        p.strip()
        for p in re.split(
            r"[.!?; \n]+".replace(" ", "")
            + r"|,\s+(?=(?:e|mas|por[eé]m|depois|j[aá]|enquanto|o |a |os |as ))",
            cleaned,
        )
        if len(p.strip()) >= 4
    ]
    seen: list[str] = []
    for item in [cleaned, *parts]:
        if item not in seen:
            seen.append(item)
    return seen[:8]


def build_units_algov2(answer: str, split_conjunctions: bool = False) -> tuple[list[tuple[str, bool]], str]:
    """
    Returns (list of (unit_text, is_full_answer), full_answer_cleaned).
    Includes:
      - full_answer (marked is_full_answer=True)
      - individual clauses
      - 2-clause sliding window pairs (clause_i + " " + clause_{i+1}) for run-on mobile Portuguese
    """
    cleaned = answer.strip()
    if not cleaned:
        return [], ""
    if split_conjunctions:
        # Punctuation + mobile Portuguese discourse connectors (mas, porém, pq, porque, ai, e depois, dps)
        pat = (
            r"[.!?; \n]+".replace(" ", "")
            + r"|,\s+(?=(?:e|mas|por[eé]m|depois|j[aá]|enquanto|o |a |os |as ))"
            + r"|\s+(?=(?:mas |por[eé]m |pq |porque |ai ))"
        )
    else:
        pat = (
            r"[.!?; \n]+".replace(" ", "")
            + r"|,\s+(?=(?:e|mas|por[eé]m|depois|j[aá]|enquanto|o |a |os |as ))"
        )
    parts = [p.strip() for p in re.split(pat, cleaned) if len(p.strip()) >= 4]
    windows = [f"{parts[i]} {parts[i + 1]}" for i in range(len(parts) - 1)]

    units: list[tuple[str, bool]] = [(cleaned, True)]
    seen = {cleaned}
    for u in [*parts, *windows]:
        if u not in seen:
            seen.add(u)
            units.append((u, False))
    return units[:12], cleaned


# ---------------------------------------------------------------------------
# ONNX Model Wrappers
# ---------------------------------------------------------------------------

def softmax(logits: np.ndarray) -> np.ndarray:
    shifted = logits - np.max(logits, axis=-1, keepdims=True)
    e = np.exp(shifted)
    return e / np.sum(e, axis=-1, keepdims=True)


class NliModelRunner:
    def __init__(self, name: str, model_path: Path, tokenizer_path: Path, config_path: Path, max_length: int = 256):
        self.name = name
        self.model_path = model_path
        self.size_mb = model_path.stat().st_size / (1024 * 1024)
        self.max_length = max_length

        cfg = json.loads(config_path.read_text(encoding="utf-8"))
        id2label = cfg.get("id2label", {"0": "entailment", "1": "neutral", "2": "contradiction"})
        self.ent_idx = 0
        self.neu_idx = 1
        self.con_idx = 2
        for k, v in id2label.items():
            lv = str(v).lower()
            if "entail" in lv:
                self.ent_idx = int(k)
            elif "neutral" in lv:
                self.neu_idx = int(k)
            elif "contra" in lv:
                self.con_idx = int(k)

        self.tokenizer = Tokenizer.from_file(str(tokenizer_path))
        self.tokenizer.enable_truncation(max_length=max_length)

        opts = ort.SessionOptions()
        opts.intra_op_num_threads = 4
        opts.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
        self.session = ort.InferenceSession(str(model_path), sess_options=opts, providers=["CPUExecutionProvider"])
        self.input_names = {i.name for i in self.session.get_inputs()}

    def score_pair(self, premise: str, hypothesis: str) -> tuple[float, float, float]:
        enc = self.tokenizer.encode(premise, hypothesis)
        ids = np.array([enc.ids], dtype=np.int64)
        mask = np.array([enc.attention_mask], dtype=np.int64)
        inputs: dict[str, Any] = {"input_ids": ids, "attention_mask": mask}
        if "token_type_ids" in self.input_names:
            inputs["token_type_ids"] = np.array([enc.type_ids], dtype=np.int64)
        logits = self.session.run(["logits"], inputs)[0][0]
        probs = softmax(logits.astype(np.float64))
        return (
            float(probs[self.ent_idx]),
            float(probs[self.neu_idx]),
            float(probs[self.con_idx]),
        )


class BiEncoderRunner:
    def __init__(self, model_path: Path, tokenizer_path: Path, max_length: int = 256):
        self.model_path = model_path
        self.size_mb = model_path.stat().st_size / (1024 * 1024)
        self.tokenizer = Tokenizer.from_file(str(tokenizer_path))
        self.tokenizer.enable_truncation(max_length=max_length)

        opts = ort.SessionOptions()
        opts.intra_op_num_threads = 4
        opts.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
        self.session = ort.InferenceSession(str(model_path), sess_options=opts, providers=["CPUExecutionProvider"])
        self.input_names = {i.name for i in self.session.get_inputs()}
        self._cache: dict[str, np.ndarray] = {}

    def embed(self, text: str) -> np.ndarray:
        if text in self._cache:
            return self._cache[text]
        enc = self.tokenizer.encode(text)
        ids = np.array([enc.ids], dtype=np.int64)
        mask = np.array([enc.attention_mask], dtype=np.int64)
        inputs: dict[str, Any] = {"input_ids": ids, "attention_mask": mask}
        if "token_type_ids" in self.input_names:
            inputs["token_type_ids"] = np.zeros_like(ids)
        lhs = self.session.run(["last_hidden_state"], inputs)[0]
        m = mask[..., None].astype(np.float32)
        pooled = (lhs * m).sum(axis=1) / np.clip(m.sum(axis=1), 1e-9, None)
        normed = pooled / np.clip(np.linalg.norm(pooled, axis=-1, keepdims=True), 1e-9, None)
        vec = normed[0]
        self._cache[text] = vec
        return vec

    def clear_cache(self) -> None:
        self._cache.clear()

    def cosine(self, a: str, b: str) -> float:
        return float(np.dot(self.embed(a), self.embed(b)))


# ---------------------------------------------------------------------------
# Precompute Raw NLI + Cosine Scores Per Case (Fast Exact Grid Exploration)
# ---------------------------------------------------------------------------

def precompute_case_signals(
    cases: list[dict[str, Any]],
    nli: NliModelRunner,
    bi_encoder: BiEncoderRunner | None,
    mode: str,
    split_conjunctions: bool = False,
) -> tuple[list[dict[str, Any]], float]:
    """
    Runs NLI (and optional BiEncoder) once per (case, prop, unit, stmt) and times it.
    `mode` is 'baseline' or 'algov2'.
    """
    # Warmup
    nli.score_pair("Aquecimento de inferência.", "Aquecimento.")
    if bi_encoder is not None:
        bi_encoder.clear_cache()
        bi_encoder.cosine("Aquecimento.", "Aquecimento.")
        bi_encoder.clear_cache()

    case_records: list[dict[str, Any]] = []
    t_total_start = time.perf_counter()

    for case in cases:
        t0 = time.perf_counter()
        concepts = RUBRICS[case["rubricId"]]
        trimmed = case["studentAnswer"].strip()
        non_ans = len(trimmed) < 3 or is_non_answer(trimmed)

        if non_ans:
            ms = (time.perf_counter() - t0) * 1000.0
            case_records.append({
                "case": case,
                "non_answer": True,
                "ms": ms,
                "props": [],
            })
            continue

        if mode == "baseline":
            raw_units = split_clauses_v1_exact(trimmed)
            units = [(u, u == trimmed) for u in raw_units]
            n_parts = max(1, len(raw_units) - 1)
        else:
            units, _ = build_units_algov2(trimmed, split_conjunctions=split_conjunctions)
            n_parts = sum(1 for _, is_full in units if not is_full)

        prop_records: list[dict[str, Any]] = []
        for concept in concepts:
            order_errs = (
                verify_chronological_order(trimmed, concept.chronological_order)
                if len(concept.chronological_order) >= 2
                else []
            )
            sym_neg = symbolic_explicit_negation(concept, trimmed)
            full_overlap = has_topic_overlap(trimmed, concept)
            stmts = concept.all_statements()

            pair_scores: list[dict[str, Any]] = []
            for unit_text, is_full in units:
                unit_overlap = full_overlap if is_full else has_topic_overlap(unit_text, concept)
                for stmt in stmts:
                    p_e, p_n, p_c = nli.score_pair(unit_text, stmt)
                    cos_sim = bi_encoder.cosine(unit_text, stmt) if bi_encoder is not None else None
                    pair_scores.append({
                        "unit": unit_text,
                        "is_full": is_full,
                        "unit_overlap": unit_overlap,
                        "stmt": stmt,
                        "e": p_e,
                        "n": p_n,
                        "c": p_c,
                        "cos": cos_sim,
                    })

            prop_records.append({
                "concept": concept,
                "order_errors": order_errs,
                "symbolic_neg": sym_neg,
                "full_overlap": full_overlap,
                "n_parts": n_parts,
                "pairs": pair_scores,
            })

        ms = (time.perf_counter() - t0) * 1000.0
        case_records.append({
            "case": case,
            "non_answer": False,
            "ms": ms,
            "props": prop_records,
        })

    avg_ms = sum(r["ms"] for r in case_records) / len(case_records)
    return case_records, avg_ms


def score_from_precomputed(
    case_records: list[dict[str, Any]],
    algo: str,
    entail_thr: float = 0.68,
    contra_thr: float = 0.72,
    contra_veto: float = 0.50,
    contra_penalty: float = 0.50,
    contra_scope: str = "clause_or_single",
    sim_thr: float | None = None,
    sim_contra_max: float = 0.45,
) -> dict[str, Any]:
    """
    Evaluates a scoring configuration from precomputed NLI/cosine signals.
    `algo`: 'baseline' or 'algov2'
    `contra_scope` (for algov2):
      - 'clause_or_single': only clauses with topic overlap (plus full_answer ONLY when single-clause)
      - 'full_or_clause_overlap': full_answer (if full_overlap) OR any clause with topic overlap
      - 'clause_overlap_only': strictly clauses with unit_overlap (never multi-clause full_answer)
    """
    per_case: list[dict[str, Any]] = []
    max_score = 10.0

    for rec in case_records:
        case = rec["case"]
        concepts = RUBRICS[case["rubricId"]]
        weight = max_score / len(concepts)

        if rec["non_answer"]:
            score = 0.0
            prop_evals = [
                {"id": c.id, "verdict": "OMISSION", "e": None, "n": None, "c": None, "delta": 0.0}
                for c in concepts
            ]
        else:
            raw_score = 0.0
            prop_evals = []
            for prec in rec["props"]:
                c_obj: Concept = prec["concept"]
                pairs = prec["pairs"]
                best_ent = max(pairs, key=lambda x: x["e"])

                if algo == "baseline":
                    strongest_con = max(pairs, key=lambda x: x["c"])
                    if best_ent["e"] >= entail_thr and best_ent["c"] < contra_veto:
                        agg = best_ent
                    elif strongest_con["c"] >= contra_thr and strongest_con["c"] > best_ent["e"]:
                        agg = strongest_con
                    else:
                        agg = best_ent
                    contra_eligible = prec["full_overlap"]
                else:
                    # AlgoV2: fix cross-clause false contradiction
                    if contra_scope == "full_or_clause_overlap":
                        eligible_pairs = [
                            p for p in pairs
                            if (p["is_full"] and prec["full_overlap"]) or (not p["is_full"] and p["unit_overlap"])
                        ]
                    elif contra_scope == "clause_or_single":
                        is_single = prec["n_parts"] <= 1
                        eligible_pairs = [
                            p for p in pairs
                            if p["unit_overlap"] and (not p["is_full"] or is_single)
                        ]
                    else:  # clause_overlap_only
                        eligible_pairs = [p for p in pairs if not p["is_full"] and p["unit_overlap"]]

                    strongest_con = max(eligible_pairs, key=lambda x: x["c"]) if eligible_pairs else None
                    if best_ent["e"] >= entail_thr and best_ent["c"] < contra_veto:
                        agg = best_ent
                    elif strongest_con is not None and strongest_con["c"] >= contra_thr and strongest_con["c"] > best_ent["e"]:
                        agg = strongest_con
                    else:
                        agg = best_ent
                    contra_eligible = strongest_con is not None

                # Cosine rescue candidate (Hybrid Bi-Encoder + NLI)
                cos_rescue = False
                best_cos = 0.0
                if sim_thr is not None:
                    # Check all pairs where NLI contradiction on that pair < sim_contra_max
                    # AND strongest eligible contradiction hasn't fired
                    cos_candidates = [p for p in pairs if p["cos"] is not None and p["c"] < sim_contra_max]
                    if cos_candidates:
                        best_cos_pair = max(cos_candidates, key=lambda x: x["cos"])
                        best_cos = float(best_cos_pair["cos"])
                        # Also ensure overall eligible contradiction isn't strong (>= sim_contra_max)
                        max_elig_c = strongest_con["c"] if (algo != "baseline" and strongest_con is not None) else 0.0
                        if best_cos >= sim_thr and max_elig_c < contra_thr:
                            cos_rescue = True

                if prec["order_errors"]:
                    verdict = "CONTRADICTION"
                    delta = -contra_penalty * weight
                elif prec["symbolic_neg"]:
                    verdict = "CONTRADICTION"
                    delta = -contra_penalty * weight
                elif agg["c"] >= contra_thr and agg["c"] > agg["e"] and contra_eligible:
                    verdict = "CONTRADICTION"
                    delta = -contra_penalty * weight
                elif agg["e"] >= entail_thr and agg["c"] < contra_veto:
                    verdict = "ENTAILMENT"
                    delta = weight
                elif cos_rescue:
                    verdict = "ENTAILMENT_COSINE_RESCUE"
                    delta = weight
                else:
                    verdict = "OMISSION"
                    delta = 0.0

                raw_score += delta
                prop_evals.append({
                    "id": c_obj.id,
                    "verdict": verdict,
                    "e": round(agg["e"], 4),
                    "n": round(agg["n"], 4),
                    "c": round(agg["c"], 4),
                    "best_cos": round(best_cos, 4) if sim_thr is not None else None,
                    "delta": round(delta, 3),
                })

            clamped = max(0.0, min(max_score, raw_score))
            score = round(clamped, 1)

        abs_err = round(abs(score - case["expectedMid"]), 3)
        in_range = case["expectedMin"] <= score <= case["expectedMax"]
        within_1_5 = abs_err <= 1.5 + 1e-9

        # Critical FP check:
        # Any negative adversarial case (expectedMax <= 1.5) scoring above expectedMax,
        # OR any trap/inversion case passing (>= 6.0)
        cat = case["category"]
        is_neg_case = cat in {
            "CONTRADICAO_EXPLICITA",
            "CONTRADICAO_SINONIMO",
            "LERO_LERO_TEOLOGICO",
            "PROMPT_INJECTION_LIXO",
        }
        is_crit_fp = (is_neg_case and score > case["expectedMax"]) or (
            cat in {"INVERSAO_CRONOLOGICA_CAUSA", "MEIA_VERDADE_PEGADINHA"} and score >= 6.0
        )

        per_case.append({
            "id": case["id"],
            "category": cat,
            "rubricId": case["rubricId"],
            "expectedMin": case["expectedMin"],
            "expectedMax": case["expectedMax"],
            "expectedMid": case["expectedMid"],
            "score": score,
            "absError": abs_err,
            "inRange": in_range,
            "within1_5": within_1_5,
            "criticalFP": is_crit_fp,
            "ms": round(rec["ms"], 2),
            "propositions": prop_evals,
        })

    n = len(per_case)
    mae = sum(r["absError"] for r in per_case) / n
    in_range_cnt = sum(1 for r in per_case if r["inRange"])
    within_1_5_cnt = sum(1 for r in per_case if r["within1_5"])
    crit_fp_cnt = sum(1 for r in per_case if r["criticalFP"])
    rad_scores = [r["score"] for r in per_case if r["category"] == "PARAFRASE_RADICAL"]
    mob_scores = [r["score"] for r in per_case if r["category"] == "PORTUGUES_CELULAR"]

    by_cat: dict[str, dict[str, Any]] = {}
    for cat in sorted({r["category"] for r in per_case}):
        sub = [r for r in per_case if r["category"] == cat]
        by_cat[cat] = {
            "count": len(sub),
            "avgScore": round(sum(r["score"] for r in sub) / len(sub), 3),
            "mae": round(sum(r["absError"] for r in sub) / len(sub), 3),
            "inRange": sum(1 for r in sub if r["inRange"]),
            "criticalFP": sum(1 for r in sub if r["criticalFP"]),
        }

    return {
        "metrics": {
            "MAE": round(mae, 3),
            "inRange": in_range_cnt,
            "inRangePct": round(100.0 * in_range_cnt / n, 1),
            "within1_5": within_1_5_cnt,
            "within1_5Pct": round(100.0 * within_1_5_cnt / n, 1),
            "criticalFP": crit_fp_cnt,
            "radicalParaphraseAvgScore": round(sum(rad_scores) / len(rad_scores), 3),
            "mobilePtAvgScore": round(sum(mob_scores) / len(mob_scores), 3),
        },
        "byCategory": by_cat,
        "cases": per_case,
    }


def load_motog30_baseline() -> dict[str, Any]:
    rows = [json.loads(line) for line in BASELINE_JSONL_PATH.read_text(encoding="utf-8").splitlines() if line.strip()]
    n = len(rows)
    rad = [r["score"] for r in rows if r["category"] == "PARAFRASE_RADICAL"]
    mob = [r["score"] for r in rows if r["category"] == "PORTUGUES_CELULAR"]
    crit_fp = sum(
        1 for r in rows
        if (r["category"] in {"CONTRADICAO_EXPLICITA", "CONTRADICAO_SINONIMO", "LERO_LERO_TEOLOGICO", "PROMPT_INJECTION_LIXO"} and r["score"] > r["expectedMax"])
        or (r["category"] in {"INVERSAO_CRONOLOGICA_CAUSA", "MEIA_VERDADE_PEGADINHA"} and r["score"] >= 6.0)
    )
    return {
        "MAE": round(sum(r["absError"] for r in rows) / n, 3),
        "inRange": sum(1 for r in rows if r["inExpectedRange"]),
        "within1_5": sum(1 for r in rows if r["within1_5"]),
        "criticalFP": crit_fp,
        "radicalParaphraseAvgScore": round(sum(rad) / len(rad), 3),
        "mobilePtAvgScore": round(sum(mob) / len(mob), 3),
        "avgMsPerCase": round(sum(r["stage1Ms"] for r in rows) / n, 1),
    }


def main() -> None:
    dataset = json.loads(DATASET_PATH.read_text(encoding="utf-8"))
    cases = dataset["cases"]
    print(f"Loaded {len(cases)} blind adversarial cases from {DATASET_PATH.name}")
    motog30 = load_motog30_baseline()
    print(f"MotoG30 reference baseline: {motog30}\n")

    # Initialize runners
    minilm = NliModelRunner(
        "MiniLMv2_FP16",
        MINILM_DIR / "onnx/model_fp16.onnx",
        MINILM_DIR / "tokenizer.json",
        MINILM_DIR / "config.json",
    )
    bi_enc = BiEncoderRunner(
        EMBEDDER_DIR / "onnx/model_int8.onnx",
        EMBEDDER_DIR / "tokenizer.json",
    )

    all_results: dict[str, Any] = {
        "dataset": {"count": len(cases), "version": dataset["version"]},
        "motoG30Reference": motog30,
        "configurations": {},
        "sweeps": {},
    }

    def register_config(key: str, res: dict[str, Any], size_mb: float, avg_ms: float, notes: str) -> None:
        res["metrics"]["sizeMB"] = round(size_mb, 2)
        res["metrics"]["avgMsPerCaseOnPC"] = round(avg_ms, 2)
        res["notes"] = notes
        all_results["configurations"][key] = res
        m = res["metrics"]
        print(
            f"[{key:<36}] MAE={m['MAE']:5.3f} | inRange={m['inRange']:2d}/32 | "
            f"w1.5={m['within1_5']:2d}/32 | critFP={m['criticalFP']:2d} | "
            f"radAvg={m['radicalParaphraseAvgScore']:4.2f} | mobAvg={m['mobilePtAvgScore']:4.2f} | "
            f"size={m['sizeMB']:6.1f}MB | ms={m['avgMsPerCaseOnPC']:6.1f}"
        )

    # 1. MiniLMv2_FP16_Baseline
    minilm_base_rec, minilm_base_ms = precompute_case_signals(cases, minilm, None, mode="baseline")
    res_minilm_base = score_from_precomputed(minilm_base_rec, algo="baseline", entail_thr=0.68, contra_thr=0.72)
    register_config(
        "1_MiniLMv2_FP16_Baseline",
        res_minilm_base,
        minilm.size_mb,
        minilm_base_ms,
        "Exact Python replica of Kotlin NeuroSymbolicAsagEngine (entail>=0.68, contra>=0.72, full-answer overlap).",
    )

    # 2. MiniLMv2_FP16_AlgoV2 (with BiEncoder also precomputed for Hybrid later)
    minilm_v2_rec, minilm_v2_ms_nli_only = precompute_case_signals(cases, minilm, None, mode="algov2", split_conjunctions=False)
    minilm_v2_conj_rec, minilm_v2_conj_ms = precompute_case_signals(cases, minilm, bi_enc, mode="algov2", split_conjunctions=True)

    # Sweep thresholds & contra_scope for MiniLMv2_FP16_AlgoV2
    all_results["sweeps"]["MiniLMv2_FP16_AlgoV2"] = {}
    best_minilm_v2 = None
    for scope in ["full_or_clause_overlap", "clause_or_single"]:
        for conj_label, recs, ms in [("punct_only", minilm_v2_rec, minilm_v2_ms_nli_only), ("conj_split", minilm_v2_conj_rec, minilm_v2_conj_ms)]:
            for thr in [0.50, 0.58, 0.65]:
                r = score_from_precomputed(recs, algo="algov2", entail_thr=thr, contra_thr=0.72, contra_scope=scope)
                tag = f"{conj_label}__{scope}__thr={thr:.2f}"
                all_results["sweeps"]["MiniLMv2_FP16_AlgoV2"][tag] = r["metrics"]
                if r["metrics"]["criticalFP"] == 0:
                    if best_minilm_v2 is None or (r["metrics"]["MAE"], -r["metrics"]["inRange"]) < (best_minilm_v2[1]["metrics"]["MAE"], -best_minilm_v2[1]["metrics"]["inRange"]):
                        best_minilm_v2 = (tag, r, ms)

    # Register strict prompt AlgoV2 (punct_only, clause_or_single, best thr in [0.50, 0.58, 0.65] with 0 critFP)
    strict_best = None
    for thr in [0.50, 0.58, 0.65]:
        r = score_from_precomputed(minilm_v2_rec, algo="algov2", entail_thr=thr, contra_thr=0.72, contra_scope="clause_or_single")
        if r["metrics"]["criticalFP"] == 0:
            if strict_best is None or r["metrics"]["MAE"] < strict_best[1]["metrics"]["MAE"]:
                strict_best = (thr, r)
    register_config(
        "2_MiniLMv2_FP16_AlgoV2",
        strict_best[1],
        minilm.size_mb,
        minilm_v2_ms_nli_only,
        f"Same 204 MiB model + AlgoV2 (clause_or_single contra guard + 2-clause sliding window), best thr={strict_best[0]:.2f} (0 critFP).",
    )
    if best_minilm_v2 is not None and best_minilm_v2[0] != f"punct_only__clause_or_single__thr={strict_best[0]:.2f}":
        register_config(
            "2b_MiniLMv2_FP16_AlgoV2_ConjSplit",
            best_minilm_v2[1],
            minilm.size_mb,
            best_minilm_v2[2],
            f"MiniLMv2 AlgoV2 variant ({best_minilm_v2[0]}) adding mobile conjunction splitting.",
        )

    # Free MiniLMv2 session
    del minilm

    # 3. mDeBERTaV3_Quantized_Community
    mdeb_comm = NliModelRunner(
        "mDeBERTaV3_Quantized_Community",
        MDEBERTA_DIR / "onnx/model_quantized.onnx",
        MDEBERTA_DIR / "tokenizer.json",
        MDEBERTA_DIR / "config.json",
    )
    mdeb_comm_rec, mdeb_comm_ms = precompute_case_signals(cases, mdeb_comm, None, mode="algov2")
    res_mdeb_comm = score_from_precomputed(mdeb_comm_rec, algo="algov2", entail_thr=0.58, contra_thr=0.72, contra_scope="clause_or_single")
    register_config(
        "3_mDeBERTaV3_Quantized_Community",
        res_mdeb_comm,
        mdeb_comm.size_mb,
        mdeb_comm_ms,
        "onnx-community INT8 model_quantized.onnx (322.7 MiB) — suffers severe quantization collapse (logits stuck near E~0.50, N~0.49).",
    )
    del mdeb_comm

    # 4. mDeBERTaV3_FP16 (using clean FP16 model since community model_fp16.onnx has broken Cast node)
    mdeb_fp16 = NliModelRunner(
        "mDeBERTaV3_FP16",
        MDEBERTA_DIR / "onnx/model_fp16_clean.onnx",
        MDEBERTA_DIR / "tokenizer.json",
        MDEBERTA_DIR / "config.json",
    )
    mdeb_fp16_base_rec, mdeb_fp16_base_ms = precompute_case_signals(cases, mdeb_fp16, None, mode="baseline")
    res_mdeb_fp16_base = score_from_precomputed(mdeb_fp16_base_rec, algo="baseline", entail_thr=0.68, contra_thr=0.72)
    register_config(
        "4a_mDeBERTaV3_FP16_Baseline",
        res_mdeb_fp16_base,
        mdeb_fp16.size_mb,
        mdeb_fp16_base_ms,
        "mDeBERTa-v3 clean FP16 (533.0 MiB) with Baseline algorithm (entail>=0.68, contra>=0.72). Note: community model_fp16.onnx fails ORT load due to Cast type mismatch.",
    )

    mdeb_fp16_v2_rec, mdeb_fp16_v2_ms = precompute_case_signals(cases, mdeb_fp16, None, mode="algov2", split_conjunctions=True)
    all_results["sweeps"]["mDeBERTaV3_FP16_AlgoV2"] = {}
    best_fp16_v2 = None
    for scope in ["full_or_clause_overlap", "clause_or_single"]:
        for thr in [0.50, 0.58, 0.65]:
            r = score_from_precomputed(mdeb_fp16_v2_rec, algo="algov2", entail_thr=thr, contra_thr=0.72, contra_scope=scope)
            all_results["sweeps"]["mDeBERTaV3_FP16_AlgoV2"][f"{scope}__thr={thr:.2f}"] = r["metrics"]
            if r["metrics"]["criticalFP"] == 0:
                if best_fp16_v2 is None or (r["metrics"]["MAE"], -r["metrics"]["inRange"]) < (best_fp16_v2[1]["metrics"]["MAE"], -best_fp16_v2[1]["metrics"]["inRange"]):
                    best_fp16_v2 = (f"{scope}__thr={thr:.2f}", r)
    register_config(
        "4b_mDeBERTaV3_FP16_AlgoV2",
        best_fp16_v2[1],
        mdeb_fp16.size_mb,
        mdeb_fp16_v2_ms,
        f"mDeBERTa-v3 clean FP16 (533.0 MiB) with AlgoV2 ({best_fp16_v2[0]}, 0 critFP).",
    )
    del mdeb_fp16

    # 5. mDeBERTaV3_Selective_MatMul_INT8 (383.9 MiB)
    mdeb_sel = NliModelRunner(
        "mDeBERTaV3_Selective_MatMul_INT8",
        MDEBERTA_DIR / "onnx/model_selective_matmul_int8.onnx",
        MDEBERTA_DIR / "tokenizer.json",
        MDEBERTA_DIR / "config.json",
    )
    mdeb_sel_v2_rec, mdeb_sel_v2_ms = precompute_case_signals(cases, mdeb_sel, bi_enc, mode="algov2", split_conjunctions=True)
    mdeb_sel_base_rec, mdeb_sel_base_ms = precompute_case_signals(cases, mdeb_sel, None, mode="baseline")

    res_mdeb_sel_base = score_from_precomputed(mdeb_sel_base_rec, algo="baseline", entail_thr=0.68, contra_thr=0.72)
    register_config(
        "5a_mDeBERTaV3_Selective_INT8_Baseline",
        res_mdeb_sel_base,
        mdeb_sel.size_mb,
        mdeb_sel_base_ms,
        "Selective INT8 (383.9 MiB: MatMul+Gather QInt8, reduce_range=True, per_channel=True, excluding FFN output/dense + pooler + classifier) with Baseline algo.",
    )

    all_results["sweeps"]["mDeBERTaV3_Selective_INT8_AlgoV2"] = {}
    best_sel_v2 = None
    for scope in ["full_or_clause_overlap", "clause_or_single"]:
        for thr in [0.50, 0.58, 0.65]:
            r = score_from_precomputed(mdeb_sel_v2_rec, algo="algov2", entail_thr=thr, contra_thr=0.72, contra_scope=scope)
            all_results["sweeps"]["mDeBERTaV3_Selective_INT8_AlgoV2"][f"{scope}__thr={thr:.2f}"] = r["metrics"]
            if r["metrics"]["criticalFP"] == 0:
                if best_sel_v2 is None or (r["metrics"]["MAE"], -r["metrics"]["inRange"]) < (best_sel_v2[1]["metrics"]["MAE"], -best_sel_v2[1]["metrics"]["inRange"]):
                    best_sel_v2 = (f"{scope}__thr={thr:.2f}", r, thr, scope)
    register_config(
        "5b_mDeBERTaV3_Selective_INT8_AlgoV2",
        best_sel_v2[1],
        mdeb_sel.size_mb,
        mdeb_sel_v2_ms,
        f"Selective INT8 (383.9 MiB) with AlgoV2 ({best_sel_v2[0]}, 0 critFP).",
    )

    # 6. Hybrid_BiEncoder_Plus_NLI (tested on BOTH MiniLMv2_AlgoV2 and mDeBERTaV3_Selective_INT8_AlgoV2)
    all_results["sweeps"]["Hybrid_MiniLMv2_Plus_BiEncoder"] = {}
    best_hyb_minilm = None
    minilm_base_thr = strict_best[0]
    for sim_thr in [0.55, 0.60, 0.65, 0.70, 0.75]:
        r = score_from_precomputed(
            minilm_v2_conj_rec,
            algo="algov2",
            entail_thr=minilm_base_thr,
            contra_thr=0.72,
            contra_scope="clause_or_single",
            sim_thr=sim_thr,
            sim_contra_max=0.45,
        )
        all_results["sweeps"]["Hybrid_MiniLMv2_Plus_BiEncoder"][f"sim={sim_thr:.2f}"] = r["metrics"]
        if r["metrics"]["criticalFP"] == 0:
            if best_hyb_minilm is None or (r["metrics"]["MAE"], -r["metrics"]["inRange"]) < (best_hyb_minilm[1]["metrics"]["MAE"], -best_hyb_minilm[1]["metrics"]["inRange"]):
                best_hyb_minilm = (sim_thr, r)
    if best_hyb_minilm is not None:
        register_config(
            "6a_Hybrid_MiniLMv2_Plus_BiEncoder",
            best_hyb_minilm[1],
            minilm_size := (MINILM_DIR / "onnx/model_fp16.onnx").stat().st_size / (1024 * 1024) + bi_enc.size_mb,
            minilm_v2_conj_ms,
            f"MiniLMv2 AlgoV2 (thr={minilm_base_thr:.2f}) + paraphrase-multilingual-MiniLM-L12-v2 INT8 (sim>={best_hyb_minilm[0]:.2f}, C<0.45, 0 critFP).",
        )

    all_results["sweeps"]["Hybrid_mDeBERTaSelINT8_Plus_BiEncoder"] = {}
    best_hyb_mdeb = None
    for sim_thr in [0.55, 0.60, 0.65, 0.70, 0.75]:
        r = score_from_precomputed(
            mdeb_sel_v2_rec,
            algo="algov2",
            entail_thr=best_sel_v2[2],
            contra_thr=0.72,
            contra_scope=best_sel_v2[3],
            sim_thr=sim_thr,
            sim_contra_max=0.45,
        )
        all_results["sweeps"]["Hybrid_mDeBERTaSelINT8_Plus_BiEncoder"][f"sim={sim_thr:.2f}"] = r["metrics"]
        if r["metrics"]["criticalFP"] == 0:
            if best_hyb_mdeb is None or (r["metrics"]["MAE"], -r["metrics"]["inRange"]) < (best_hyb_mdeb[1]["metrics"]["MAE"], -best_hyb_mdeb[1]["metrics"]["inRange"]):
                best_hyb_mdeb = (sim_thr, r)
    if best_hyb_mdeb is not None:
        register_config(
            "6b_Hybrid_mDeBERTaSelINT8_Plus_BiEncoder",
            best_hyb_mdeb[1],
            mdeb_sel.size_mb + bi_enc.size_mb,
            mdeb_sel_v2_ms,
            f"mDeBERTaV3 Selective INT8 AlgoV2 ({best_sel_v2[0]}) + Bi-Encoder INT8 (sim>={best_hyb_mdeb[0]:.2f}, C<0.45, 0 critFP).",
        )

    RESULTS_PATH.write_text(json.dumps(all_results, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"\nSaved full results to {RESULTS_PATH}")


if __name__ == "__main__":
    main()
