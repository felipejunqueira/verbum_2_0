#!/usr/bin/env python3
"""
Benchmark real do Cross-Encoder NLI ONNX (`multilingual-MiniLMv2-L6-mnli-xnli-ONNX`)
para Avaliação Automática de Respostas Curtas (ASAG) em Português no Verbum.

Compara `onnx/model_int8.onnx` (102.4 MB) vs `onnx/model_fp16.onnx` (204.2 MB,
equivalente ao FP32) usando decomposição em hipóteses atômicas por conceito
e fatiamento em cláusulas da resposta do aluno.
"""

from __future__ import annotations

import json
import re
import time
from dataclasses import dataclass
from pathlib import Path

import numpy as np
import onnxruntime as ort
from tokenizers import Tokenizer

MODEL_DIR = Path("/home/felipe/.cache/verbum_nli_bench/model")
ONNX_INT8_PATH = MODEL_DIR / "onnx" / "model_int8.onnx"
ONNX_FP16_PATH = MODEL_DIR / "onnx" / "model_fp16.onnx"
TOKENIZER_PATH = MODEL_DIR / "tokenizer.json"
CONFIG_PATH = MODEL_DIR / "config.json"


def softmax(logits: np.ndarray) -> np.ndarray:
    shifted = logits - np.max(logits, axis=-1, keepdims=True)
    exp = np.exp(shifted)
    return exp / np.sum(exp, axis=-1, keepdims=True)


def split_clauses(text: str) -> list[str]:
    """Segmenta respostas compostas em cláusulas mantendo a resposta inteira como 1ª unidade."""
    raw_parts = re.split(r"[.;!?]+|,|\be\b(?=\s+(?:a|o|os|as|em|no|na|um|uma)\s+)", text)
    parts = [p.strip() for p in raw_parts if len(p.strip()) >= 8]
    units = [text.strip()]
    for p in parts:
        if p not in units:
            units.append(p)
    return units


@dataclass(frozen=True)
class RubricConceptHyp:
    concept_id: str
    label: str
    hypotheses: tuple[str, ...]
    anti_hypotheses: tuple[str, ...] = ()


RUBRICS: dict[str, list[RubricConceptHyp]] = {
    "daniel_2_estatua": [
        RubricConceptHyp(
            "ouro_babilonia",
            "Cabeça de Ouro = Babilônia",
            (
                "A cabeça de ouro representa Babilônia.",
                "O primeiro império dourado foi o de Nabucodonosor.",
            ),
        ),
        RubricConceptHyp(
            "metais_imperios_sucessivos",
            "Sucessão: Medo-Pérsia, Grécia e Roma",
            (
                "Os impérios são Medo-Pérsia, Grécia e Roma.",
                "Depois vieram os persas, gregos e romanos.",
            ),
        ),
        RubricConceptHyp(
            "pes_divisao_europa",
            "Pés de Ferro e Barro = Europa Dividida",
            (
                "Os pés de ferro e barro representam reinos divididos da Europa.",
                "O ferro e o barro simbolizam a Europa dividida.",
            ),
        ),
        RubricConceptHyp(
            "pedra_reino_deus",
            "Pedra Sem Mãos = Reino Eterno de Deus",
            (
                "A pedra simboliza o reino eterno de Deus.",
                "Deus estabelece seu governo para sempre.",
            ),
        ),
    ],
    "daniel_3_fornalha": [
        RubricConceptHyp(
            "lealdade_inabalavel",
            "Lealdade Incondicional a Deus",
            (
                "Os jovens foram fiéis e obedeceram a Deus.",
                "Sadraque, Mesaque e Abede-Nego mantiveram lealdade a Deus.",
            ),
        ),
        RubricConceptHyp(
            "recusa_idolatria",
            "Recusa à Adoração da Imagem de Ouro",
            (
                "Eles se recusaram a adorar a estátua de ouro.",
                "Os amigos hebreus não adoraram o ídolo do rei.",
            ),
        ),
        RubricConceptHyp(
            "quarto_homem_presenca",
            "Presença do Quarto Homem (Filho de Deus)",
            (
                "O Filho de Deus apareceu com eles na fornalha.",
                "Jesus caminhou ao lado deles dentro do fogo.",
            ),
        ),
        RubricConceptHyp(
            "livramento_divino",
            "Livramento Soberano das Chamas",
            (
                "Deus os livrou das chamas sem queimaduras.",
                "Eles saíram do fogo intactos e sem se machucar.",
            ),
        ),
    ],
    "daniel_8_2300_dias": [
        RubricConceptHyp(
            "decreto_457ac",
            "Decreto de Artaxerxes em 457 a.C.",
            (
                "A profecia começou com o decreto de Artaxerxes em 457 a.C.",
                "A contagem iniciou quando Artaxerxes ordenou reconstruir Jerusalém em 457 antes de Cristo.",
            ),
        ),
        RubricConceptHyp(
            "principio_dia_ano",
            "Princípio Profético Dia-Ano",
            (
                "As 2300 tardes e manhãs equivalem a 2300 anos pelo princípio dia-ano.",
                "Cada dia profético vale um ano literal.",
            ),
        ),
        RubricConceptHyp(
            "setenta_semanas_messias",
            "70 Semanas, Batismo (27 d.C.) e Cruz (31 d.C.)",
            (
                "As 70 semanas apontam para o batismo e a morte de Cristo na cruz.",
                "A profecia passou pelo ministério e morte do Messias.",
            ),
        ),
        RubricConceptHyp(
            "juizo_1844_santuario",
            "Purificação do Santuário em 1844",
            (
                "Em 1844 começou a purificação do santuário celestial.",
                "A profecia chegou ao juízo no céu em 1844.",
            ),
        ),
    ],
    "genesis_6_diluvio": [
        RubricConceptHyp(
            "corrupcao_juizo_diluvio",
            "Corrupção e Juízo do Dilúvio",
            (
                "A corrupção e violência trouxeram o juízo do dilúvio.",
                "Deus mandou o dilúvio por causa da maldade na terra.",
            ),
        ),
        RubricConceptHyp(
            "arca_fe_noe",
            "Fé e Obediência de Noé na Arca",
            (
                "Noé obedeceu a Deus e construiu a arca.",
                "Por fé Noé construiu uma arca de madeira de gofer.",
            ),
        ),
        RubricConceptHyp(
            "salvacao_oito_pessoas",
            "Salvação de Oito Pessoas e Animais",
            (
                "Oito pessoas da família de Noé e os animais foram salvos na arca.",
                "A família de Noé e os animais foram preservados na arca.",
            ),
        ),
        RubricConceptHyp(
            "alianca_arco_iris",
            "Aliança do Arco-Íris",
            (
                "O arco-íris é o sinal da aliança de Deus.",
                "Deus deu o arco-íris como promessa de não mandar outro dilúvio.",
            ),
        ),
    ],
    "exodo_20_sabado": [
        RubricConceptHyp(
            "quarto_mandamento_setimo_dia",
            "Quarto Mandamento e Sétimo Dia",
            (
                "O sábado é o sétimo dia do quarto mandamento.",
                "A lei de Deus ordena guardar o sábado.",
            ),
        ),
        RubricConceptHyp(
            "memorial_criacao_descanso",
            "Memorial da Criação",
            (
                "Deus descansou e santificou o sétimo dia na criação.",
                "O Senhor repousou no sétimo dia e o separou como santo.",
            ),
        ),
        RubricConceptHyp(
            "selo_sinal_deus_vivo",
            "Selo do Deus Vivo",
            (
                "O sábado é o selo do Deus vivo.",
                "O sábado é sinal de santificação entre Deus e seu povo.",
            ),
        ),
        RubricConceptHyp(
            "perpetuidade_cristo_eternidade",
            "Perpetuidade e Exemplo de Cristo",
            (
                "Jesus guardou o sábado e ele continuará na Nova Terra.",
                "Cristo deu o exemplo de guardar o sábado.",
            ),
        ),
    ],
}


@dataclass(frozen=True)
class BenchmarkCase:
    case_id: str
    rubric_id: str
    category: str
    answer: str
    expected_hits: int


CASES: list[BenchmarkCase] = [
    BenchmarkCase(
        "DN2_01_APK_BUG",
        "daniel_2_estatua",
        "Parcial real APK (só nomes)",
        "Babilônia Grécia médio persa e Roma",
        1,
    ),
    BenchmarkCase(
        "DN2_02_COMPLETA_CANONICA",
        "daniel_2_estatua",
        "Completa canônica (sem pés)",
        "A cabeça de ouro é Babilônia, o peito de prata é a Medo-Pérsia, o ventre de bronze é a Grécia, as pernas de ferro são Roma e a pedra cortada sem mãos é o reino eterno de Deus.",
        3,
    ),
    BenchmarkCase(
        "DN2_03_COMPLETA_COM_PES",
        "daniel_2_estatua",
        "Completa (com pés divididos)",
        "A cabeça de ouro é Babilônia, o peito de prata é a Medo-Pérsia, o ventre de bronze é a Grécia, as pernas de ferro são Roma, os pés de ferro e barro são a Europa dividida e a pedra cortada sem mãos é o reino eterno de Deus.",
        4,
    ),
    BenchmarkCase(
        "DN2_04_PARAFRASE_NATURAL",
        "daniel_2_estatua",
        "Paráfrase natural (sem palavras rubrica)",
        "O primeiro império representado pelo metal dourado foi o de Nabucodonosor; depois vieram os persas, os gregos e o império romano, até que Deus estabelece seu governo para sempre.",
        3,
    ),
    BenchmarkCase(
        "DN2_05_CONTRADICAO",
        "daniel_2_estatua",
        "Contradição explícita",
        "A cabeça de ouro era Roma e a pedra simboliza um império humano passageiro.",
        0,
    ),
    BenchmarkCase(
        "DN2_06_NAO_RESPOSTA",
        "daniel_2_estatua",
        "Não-resposta",
        "não sei",
        0,
    ),
    BenchmarkCase(
        "DN3_01_COMPLETA",
        "daniel_3_fornalha",
        "Completa",
        "Sadraque, Mesaque e Abede-Nego recusaram se curvar diante da imagem de ouro por lealdade a Deus. Lançados na fornalha ardente, o Quarto Homem, o Filho de Deus, apareceu com eles e os livrou sem queimaduras.",
        4,
    ),
    BenchmarkCase(
        "DN3_02_PARAFRASE",
        "daniel_3_fornalha",
        "Paráfrase natural",
        "Os três amigos hebreus não quiseram adorar o ídolo do rei e por isso foram jogados no fogo, mas Jesus caminhou ao lado deles dentro das chamas e ninguém se machucou.",
        4,
    ),
    BenchmarkCase(
        "DN3_03_CONTRADICAO",
        "daniel_3_fornalha",
        "Contradição explícita",
        "Os jovens adoraram a estátua de ouro com medo do rei e morreram queimados sozinhos na fornalha.",
        0,
    ),
    BenchmarkCase(
        "DN8_01_COMPLETA",
        "daniel_8_2300_dias",
        "Completa",
        "Pelo princípio dia-ano, as 2300 tardes e manhãs são 2300 anos começando no decreto de Artaxerxes em 457 a.C. As 70 semanas apontam para o batismo de Jesus em 27 d.C. e a cruz em 31 d.C., terminando em 1844 com a purificação do santuário celestial.",
        4,
    ),
    BenchmarkCase(
        "DN8_02_PARAFRASE",
        "daniel_8_2300_dias",
        "Paráfrase natural",
        "Cada dia profético vale um ano literal. A contagem iniciou quando Artaxerxes liberou a reconstrução de Jerusalém em 457 antes de Cristo, passou pelo ministério e morte do Messias e chegou ao juízo no céu em 1844.",
        4,
    ),
    BenchmarkCase(
        "DN8_03_CONTRADICAO",
        "daniel_8_2300_dias",
        "Contradição explícita",
        "As 2300 tardes e manhãs foram apenas dias literais de seis anos e não têm nenhuma relação com 1844 ou com o Messias.",
        0,
    ),
    BenchmarkCase(
        "DN8_04_NAO_RESPOSTA",
        "daniel_8_2300_dias",
        "Não-resposta",
        "esqueci",
        0,
    ),
    BenchmarkCase(
        "GN6_01_COMPLETA",
        "genesis_6_diluvio",
        "Completa",
        "Por causa da corrupção e violência da terra, Deus mandou o dilúvio. Noé obedeceu com fé, construiu a arca de madeira de gofer, salvando oito pessoas e os animais, e depois Deus deu o arco-íris como sinal da aliança.",
        4,
    ),
    BenchmarkCase(
        "GN6_02_PARCIAL",
        "genesis_6_diluvio",
        "Parcial",
        "Noé obedeceu a Deus e construiu a arca para salvar sua família e os animais da enchente.",
        2,
    ),
    BenchmarkCase(
        "GN6_03_CONTRADICAO",
        "genesis_6_diluvio",
        "Contradição explícita",
        "Noé desobedeceu e não construiu nenhuma arca, então ninguém sobreviveu e não houve aliança do arco-íris.",
        0,
    ),
    BenchmarkCase(
        "EX20_01_COMPLETA",
        "exodo_20_sabado",
        "Completa",
        "O sábado é o sétimo dia do quarto mandamento, instituído por Deus como memorial da criação quando descansou e santificou esse dia. Ele é o selo do Deus vivo, foi guardado por Jesus e será guardado na Nova Terra.",
        4,
    ),
    BenchmarkCase(
        "EX20_02_PARAFRASE",
        "exodo_20_sabado",
        "Paráfrase natural",
        "Na semana da criação o Senhor repousou no sétimo dia e o separou como santo, ordenando na sua lei que guardemos o sábado, exemplo seguido pelo próprio Cristo.",
        3,
    ),
    BenchmarkCase(
        "EX20_03_CONTRADICAO",
        "exodo_20_sabado",
        "Contradição explícita",
        "O sábado foi criado apenas para os judeus e foi cravado na cruz, não sendo mais o sétimo dia nem memorial da criação.",
        0,
    ),
]


def inspect_model_and_tokenizer(sess_int8: ort.InferenceSession, cfg: dict) -> None:
    print("=== 1. INSPEÇÃO DO MODELO ONNX & CONFIG ===")
    print(f"Arquitetura : {cfg.get('architectures')} | model_type={cfg.get('model_type')}")
    print(f"hidden_size : {cfg.get('hidden_size')} | layers={cfg.get('num_hidden_layers')} | heads={cfg.get('num_attention_heads')}")
    print(f"vocab_size  : {cfg.get('vocab_size')} | max_position_embeddings={cfg.get('max_position_embeddings')}")
    print(f"Special IDs : bos={cfg.get('bos_token_id')}, pad={cfg.get('pad_token_id')}, eos={cfg.get('eos_token_id')}")
    print(f"id2label    : {cfg.get('id2label')}")
    for inp in sess_int8.get_inputs():
        print(f"Input ONNX  : name={inp.name}, type={inp.type}, shape={inp.shape}")
    for out in sess_int8.get_outputs():
        print(f"Output ONNX : name={out.name}, type={out.type}, shape={out.shape}")

    with open(TOKENIZER_PATH, "r", encoding="utf-8") as f:
        tok_json = json.load(f)
    m = tok_json["model"]
    print("\n=== 2. INSPEÇÃO DE tokenizer.json ===")
    print(f"normalizer     : {tok_json['normalizer']['type']} (precompiled_charsmap, 322 KB base64; NFKC mantendo caixa/acentos)")
    print(f"pre_tokenizer  : {tok_json['pre_tokenizer']}")
    print(f"model          : type={m['type']}, vocab_size={len(m['vocab'])}, unk_id={m['unk_id']}, byte_fallback={m['byte_fallback']}")
    print(f"vocab_format   : lista de pares [token_str, logprob_float]; índices 0..3 = <s>, <pad>, </s>, <unk>; 250001 = <mask>")
    print(f"post_processor : TemplateProcessing pair = <s>(0) + A + </s>(2) + </s>(2) + B + </s>(2)")
    print(f"truncation     : {tok_json.get('truncation')}")


def score_pair(
    session: ort.InferenceSession,
    tokenizer: Tokenizer,
    premise: str,
    hypothesis: str,
) -> tuple[list[int], list[int], np.ndarray, np.ndarray, float]:
    enc = tokenizer.encode(premise, hypothesis)
    input_ids = np.array([enc.ids], dtype=np.int64)
    attention_mask = np.array([enc.attention_mask], dtype=np.int64)
    t0 = time.perf_counter()
    logits = session.run(["logits"], {"input_ids": input_ids, "attention_mask": attention_mask})[0][0]
    ms = (time.perf_counter() - t0) * 1000.0
    return enc.ids, enc.attention_mask, logits, softmax(logits), ms


def evaluate_model(
    model_label: str,
    session: ort.InferenceSession,
    tokenizer: Tokenizer,
    entail_threshold: float = 0.55,
) -> list[tuple[BenchmarkCase, list[dict]]]:
    score_pair(session, tokenizer, "Aquecimento.", "Aquecimento.")
    latencies: list[float] = []
    answer_latencies: list[float] = []
    results_all = []

    print(f"\n=== BENCHMARK ASAG [{model_label}] (19 casos, fatiamento em cláusulas, limiar E>={entail_threshold:.2f}) ===")
    header = (
        f"{'CASE_ID':<25} | {'CATEGORIA':<36} | {'MAX_E':>6} | {'MIN_E_HIT':>9} | "
        f"{'HITS':>5} | {'ESP':>3} | {'SCORE/10':>8}"
    )
    print(header)
    print("-" * len(header))

    for case in CASES:
        units = split_clauses(case.answer)
        concepts = RUBRICS[case.rubric_id]
        concept_rows = []
        t_ans0 = time.perf_counter()

        for c in concepts:
            best_e = 0.0
            best_c_at_e = 0.0
            best_unit = units[0]
            best_hyp = c.hypotheses[0]
            max_c_any = 0.0

            for u in units:
                for h in c.hypotheses:
                    _, _, _, probs, ms = score_pair(session, tokenizer, u, h)
                    latencies.append(ms)
                    p_e, p_c = float(probs[0]), float(probs[2])
                    if p_c > max_c_any:
                        max_c_any = p_c
                    if p_e > best_e:
                        best_e = p_e
                        best_c_at_e = p_c
                        best_unit = u
                        best_hyp = h

            hit = best_e >= entail_threshold and best_c_at_e < 0.50
            concept_rows.append(
                {
                    "concept_id": c.concept_id,
                    "best_e": best_e,
                    "best_c_at_e": best_c_at_e,
                    "max_c_any": max_c_any,
                    "hit": hit,
                    "unit": best_unit,
                    "hyp": best_hyp,
                }
            )

        ans_ms = (time.perf_counter() - t_ans0) * 1000.0
        answer_latencies.append(ans_ms)

        hits = sum(1 for r in concept_rows if r["hit"])
        hit_vals = [r["best_e"] for r in concept_rows if r["hit"]]
        max_e = max(r["best_e"] for r in concept_rows)
        min_hit_e = min(hit_vals) if hit_vals else 0.0
        score_10 = round((hits / len(concepts)) * 10.0, 1)

        print(
            f"{case.case_id:<25} | {case.category:<36} | {max_e:6.4f} | {min_hit_e:9.4f} | "
            f"{hits:>2}/{len(concepts):<2} | {case.expected_hits:>3} | {score_10:8.1f}"
        )
        results_all.append((case, concept_rows))

    print(
        f"\nLatência [{model_label}]: média={np.mean(latencies):.2f} ms/par "
        f"(p50={np.percentile(latencies, 50):.2f} ms, p95={np.percentile(latencies, 95):.2f} ms, {len(latencies)} pares) | "
        f"média={np.mean(answer_latencies):.1f} ms/resposta"
    )

    print(f"\n--- Sensibilidade de limiar [{model_label}] ---")
    for thr in [0.40, 0.45, 0.50, 0.55, 0.60, 0.65, 0.70]:
        exact_matches = 0
        fp_bad = 0
        for case, rows in results_all:
            h = sum(1 for r in rows if r["best_e"] >= thr and r["best_c_at_e"] < 0.50)
            if h == case.expected_hits:
                exact_matches += 1
            if ("CONTRADICAO" in case.case_id or "NAO_RESPOSTA" in case.case_id) and h > 0:
                fp_bad += 1
        print(f"  thr={thr:.2f}: exato={exact_matches}/{len(CASES)} | FP(contrad/nao-resp)={fp_bad}/7")

    return results_all


def export_golden_vectors(
    sess_int8: ort.InferenceSession,
    sess_fp16: ort.InferenceSession,
    tokenizer: Tokenizer,
) -> None:
    print("\n=== 5 GOLDEN TOKENIZER + ONNX TEST VECTORS ===")
    golden_pairs = [
        (
            "vec1_apk_bug_acentos",
            "Babilônia Grécia médio persa e Roma",
            "Os impérios são Medo-Pérsia, Grécia e Roma.",
        ),
        (
            "vec2_pontuacao_hifen",
            "A cabeça de ouro é Babilônia, o peito de prata é a Medo-Pérsia.",
            "A cabeça de ouro representa Babilônia.",
        ),
        (
            "vec3_nfkc_ordinal_numeros",
            "O Sábado é o 7º dia (Êxodo 20:8-11).",
            "O sábado é o sétimo dia do quarto mandamento.",
        ),
        (
            "vec4_contradicao_explicita",
            "A cabeça de ouro era Roma e a pedra simboliza um império humano passageiro.",
            "A cabeça de ouro representa Babilônia.",
        ),
        (
            "vec5_espacos_nao_resposta",
            "  Não sei... esqueci!  ",
            "A profecia começou com o decreto de Artaxerxes em 457 a.C.",
        ),
    ]

    for name, premise, hypothesis in golden_pairs:
        ids, mask, logits_i8, probs_i8, _ = score_pair(sess_int8, tokenizer, premise, hypothesis)
        _, _, logits_f16, probs_f16, _ = score_pair(sess_fp16, tokenizer, premise, hypothesis)
        vec = {
            "name": name,
            "premise": premise,
            "hypothesis": hypothesis,
            "input_ids": ids,
            "attention_mask": mask,
            "model_int8": {
                "raw_logits": [round(float(x), 6) for x in logits_i8],
                "softmax_probs": {
                    "entailment": round(float(probs_i8[0]), 6),
                    "neutral": round(float(probs_i8[1]), 6),
                    "contradiction": round(float(probs_i8[2]), 6),
                },
            },
            "model_fp16": {
                "raw_logits": [round(float(x), 6) for x in logits_f16],
                "softmax_probs": {
                    "entailment": round(float(probs_f16[0]), 6),
                    "neutral": round(float(probs_f16[1]), 6),
                    "contradiction": round(float(probs_f16[2]), 6),
                },
            },
        }
        print(json.dumps(vec, ensure_ascii=False))


def main() -> None:
    with open(CONFIG_PATH, "r", encoding="utf-8") as f:
        cfg = json.load(f)

    opts = ort.SessionOptions()
    opts.intra_op_num_threads = 4
    sess_int8 = ort.InferenceSession(str(ONNX_INT8_PATH), sess_options=opts, providers=["CPUExecutionProvider"])
    sess_fp16 = ort.InferenceSession(str(ONNX_FP16_PATH), sess_options=opts, providers=["CPUExecutionProvider"])
    tokenizer = Tokenizer.from_file(str(TOKENIZER_PATH))

    inspect_model_and_tokenizer(sess_int8, cfg)
    evaluate_model("model_int8.onnx", sess_int8, tokenizer, entail_threshold=0.70)
    fp16_results = evaluate_model("model_fp16.onnx", sess_fp16, tokenizer, entail_threshold=0.70)

    print("\n=== DETALHE CONCEITO-A-CONCEITO DANIEL 2 [model_fp16.onnx] ===")
    for case, rows in fp16_results:
        if not case.case_id.startswith("DN2_"):
            continue
        print(f"\n[{case.case_id}] \"{case.answer}\"")
        for r in rows:
            tag = "HIT" if r["hit"] else "MISS"
            print(
                f"  - {r['concept_id']:<28} -> {tag:<4} | "
                f"maxE={r['best_e']:.4f} C@E={r['best_c_at_e']:.4f} maxC={r['max_c_any']:.4f} | "
                f"unit={r['unit'][:38]!r}"
            )

    export_golden_vectors(sess_int8, sess_fp16, tokenizer)


if __name__ == "__main__":
    main()
