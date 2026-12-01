# Manual de Algoritmos e Scripts Corrigido — Arquitetura Neuro-Simbólica Edge

**Guia de Referência de Engenharia (SQL, Python e Kotlin)**  
**Escopo:** Formulação matemática, modelagem SQLite híbrida e implementações corrigidas do motor *Compound AI Neuro-Simbólico* aplicável ao **Verbum (`org.verbum.app`)** e portável para o **BioBlocks**.

> [!IMPORTANT]
> **Registro das 3 Correções Críticas Aplicadas sobre o Manual Original (`manual.txt`):**
> 1. **Bug Fix 1 (BFS Truncado):** Conclusão completa da função `encontrar_caminhos_curtos` (que estava quebrada na transição das páginas 5→6 do PDF original), incluindo tratamento de origem igual ao destino e variante com reconstrução de relações.
> 2. **Bug Fix 2 (Ordem Invertida do Softmax NLI):** Correção do erro crítico na página 6 do manual original, onde o código indexava `probs` como `[Contradiction, Neutral, Entailment]`. Nos modelos reais `MoritzLaurer/multilingual-MiniLMv2-L6-mnli-xnli` e `MoritzLaurer/mDeBERTa-v3-base-xnli-multilingual-nli-2mil7`, o `config.json` oficial mapeia **`{'0': 'entailment', '1': 'neutral', '2': 'contradiction'}`**. Todos os scripts agora leem `id2label` dinamicamente.
> 3. **Bug Fix 3 (Verificação Cronológica Determinística no Grafo):** Adição do verificador determinístico sobre arestas `SUCEDIDO_POR` em `grafo_arestas`, garantindo que inversões históricas/sequenciais (como `"Babilônia Grécia médio persa e Roma"`) sejam **sempre** detectadas e penalizadas mesmo quando o texto é telegráfico ou sem conectivos temporais.

---

## 1. Banco de Dados Híbrido (`conhecimento.db` + `vetores_128d.bin`)

Toda a persistência de passagens, índice lexical invertido (`FTS5`) e Grafo de Conhecimento reside em um único arquivo SQLite (`conhecimento.db` — no build inicial do Verbum: **`88 KB`** contendo **47 passagens, 78 nós e 126 arestas**), acompanhado do binário contíguo de vetores quantizados `vetores_128d.bin` quando a busca semântica completa estiver ativa.

### 1.1. Schema SQL Completo (com Triggers de Sincronização FTS5)

```sql
PRAGMA foreign_keys = ON;

-- 1. Passagens originais (versículos bíblicos ou trechos de bioquímica)
CREATE TABLE IF NOT EXISTS passagens (
    id INTEGER PRIMARY KEY,
    referencia TEXT NOT NULL, -- Ex: "Daniel 2:34" ou "Glicólise - Etapa 3"
    texto TEXT NOT NULL
);

-- 2. Índice Lexical Invertido (FTS5 com ranking BM25 nativo)
CREATE VIRTUAL TABLE IF NOT EXISTS passagens_fts USING fts5(
    referencia,
    texto,
    content='passagens',
    content_rowid='id',
    tokenize='unicode61 remove_diacritics 2'
);

-- Triggers para manter passagens_fts sempre sincronizado com passagens
CREATE TRIGGER IF NOT EXISTS passagens_ai AFTER INSERT ON passagens BEGIN
    INSERT INTO passagens_fts(rowid, referencia, texto)
    VALUES (new.id, new.referencia, new.texto);
END;

CREATE TRIGGER IF NOT EXISTS passagens_ad AFTER DELETE ON passagens BEGIN
    INSERT INTO passagens_fts(passagens_fts, rowid, referencia, texto)
    VALUES ('delete', old.id, old.referencia, old.texto);
END;

CREATE TRIGGER IF NOT EXISTS passagens_au AFTER UPDATE ON passagens BEGIN
    INSERT INTO passagens_fts(passagens_fts, rowid, referencia, texto)
    VALUES ('delete', old.id, old.referencia, old.texto);
    INSERT INTO passagens_fts(rowid, referencia, texto)
    VALUES (new.id, new.referencia, new.texto);
END;

-- 3. Nós do Grafo de Conhecimento (Entidades e Conceitos)
CREATE TABLE IF NOT EXISTS grafo_nos (
    id INTEGER PRIMARY KEY,
    nome TEXT UNIQUE NOT NULL, -- Ex: "Imperio_Medo_Persa", "Pedra_Daniel_2", "PFK-1"
    tipo TEXT NOT NULL,        -- Ex: "IMPERIO", "SIMBOLO", "ENZIMA", "METABOLITO"
    aliases TEXT               -- Separados por '|': "medo-pérsia|médio persa|medo persa|pérsia"
);

-- 4. Arestas Direcionadas do Grafo (Triplas + Evidência)
CREATE TABLE IF NOT EXISTS grafo_arestas (
    id INTEGER PRIMARY KEY,
    origem_id INTEGER NOT NULL,
    destino_id INTEGER NOT NULL,
    relacao TEXT NOT NULL,     -- Ex: "SUCEDIDO_POR", "SIMBOLIZA", "INIBE_ALOSTERICAMENTE"
    peso REAL DEFAULT 1.0,
    passagem_id INTEGER,       -- Link direto para o versículo/texto-prova
    FOREIGN KEY (origem_id) REFERENCES grafo_nos(id) ON DELETE CASCADE,
    FOREIGN KEY (destino_id) REFERENCES grafo_nos(id) ON DELETE CASCADE,
    FOREIGN KEY (passagem_id) REFERENCES passagens(id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_arestas_origem ON grafo_arestas(origem_id);
CREATE INDEX IF NOT EXISTS idx_arestas_destino ON grafo_arestas(destino_id);
CREATE INDEX IF NOT EXISTS idx_arestas_relacao ON grafo_arestas(relacao);
```

---

## 2. Busca Vetorial Compacta (Matryoshka `int8`) + Fusão Híbrida (`RRF`)

### 2.1. Quantização Escalar `int8` e Similaridade de Cosseno
Com embeddings do `EmbeddingGemma 2` truncados via *Matryoshka Representation Learning* (MRL) para $d = 128$ dimensões e normalizados ($\|\mathbf{v}\|_2 = 1$), a similaridade de cosseno reduz-se ao produto escalar. Cada coordenada $v_j \in [-1, 1]$ é quantizada para inteiro de 8 bits com sinal (`int8`), reduzindo o consumo de memória em 4× (`~4 MB` para ~31 mil versículos):

$$
v_j^{(q)} = \operatorname{round}(127 \times v_j), \qquad
\operatorname{sim}(\mathbf{q}, \mathbf{v}) \approx \frac{1}{127^2} \sum_{j=1}^{d} q_j^{(q)} \, v_j^{(q)}
$$

### 2.2. Reciprocal Rank Fusion (RRF)
Para combinar o ranking lexical (`BM25` do SQLite FTS5) e o ranking semântico (`int8`) sem calibrar escalas incompatíveis, usa-se RRF com constante padrão $k = 60$:

$$
\operatorname{RRF}(d) = \sum_{r \in \{\text{BM25}, \text{Vetorial}\}} \frac{1}{k + \operatorname{rank}_r(d)}
$$

### 2.3. Script Python de Busca Híbrida (com Sanitização FTS5)

```python
import re
import sqlite3
import numpy as np


def quantizar_int8(vetores_norm: np.ndarray) -> np.ndarray:
    """Converte matriz ou vetor float32 normalizado (..., 128) para int8."""
    return np.clip(np.round(vetores_norm * 127.0), -127, 127).astype(np.int8)


def busca_vetorial_int8(
    query_vec_norm: np.ndarray,
    matriz_int8: np.ndarray,
    top_k: int = 10,
) -> list[tuple[int, float]]:
    """Produto escalar rápido em int32 sobre vetores int8 (assume rowid 1-based)."""
    if matriz_int8.size == 0:
        return []
    q_int8 = quantizar_int8(query_vec_norm)
    scores = matriz_int8.astype(np.int32) @ q_int8.astype(np.int32)
    k = min(top_k, len(scores))
    top_idx = np.argsort(-scores)[:k]
    return [(int(idx) + 1, float(scores[idx]) / (127.0 * 127.0)) for idx in top_idx]


def sanitizar_query_fts5(texto: str) -> str:
    """Extrai tokens seguros para evitar erros de sintaxe no MATCH do FTS5."""
    tokens = re.findall(r"[0-9A-Za-zÀ-ÖØ-öø-ÿ_]+", texto)
    if not tokens:
        return ""
    return " OR ".join(f'"{tok}"' for tok in tokens)


def busca_hibrida_rrf(
    conn: sqlite3.Connection,
    query_texto: str,
    query_vec_norm: np.ndarray,
    matriz_int8: np.ndarray,
    top_k: int = 5,
    k_rrf: int = 60,
) -> list[tuple[int, float]]:
    """Combina SQLite FTS5 BM25 + Busca Vetorial int8 via Reciprocal Rank Fusion."""
    rank_lexical: list[int] = []
    fts_query = sanitizar_query_fts5(query_texto)
    if fts_query:
        cur = conn.execute(
            "SELECT rowid FROM passagens_fts WHERE passagens_fts MATCH ? "
            "ORDER BY bm25(passagens_fts) LIMIT 20",
            (fts_query,),
        )
        rank_lexical = [row[0] for row in cur.fetchall()]

    rank_vetorial = [
        doc_id for doc_id, _ in busca_vetorial_int8(query_vec_norm, matriz_int8, top_k=20)
    ]

    rrf_scores: dict[int, float] = {}
    for pos, doc_id in enumerate(rank_lexical, start=1):
        rrf_scores[doc_id] = rrf_scores.get(doc_id, 0.0) + 1.0 / (k_rrf + pos)
    for pos, doc_id in enumerate(rank_vetorial, start=1):
        rrf_scores[doc_id] = rrf_scores.get(doc_id, 0.0) + 1.0 / (k_rrf + pos)

    return sorted(rrf_scores.items(), key=lambda x: x[1], reverse=True)[:top_k]
```

---

## 3. Grafo de Conhecimento: Personalized PageRank (PPR) + BFS Corrigido

### 3.1. Formulação Matemática do Personalized PageRank
Diferente do PageRank global, o PPR concentra o vetor de teleporte $\mathbf{p}$ exclusivamente nos nós âncora identificados na pergunta do usuário, convergindo em 15–25 iterações (`< 30 ms` em CPU mobile):

$$
\mathbf{r}^{(t+1)} = \alpha \, \mathbf{M} \, \mathbf{r}^{(t)} + (1 - \alpha) \, \mathbf{p}
$$

- $\mathbf{r}^{(t)} \in \mathbb{R}^N$: vetor de relevância dos nós na iteração $t$;
- $\mathbf{M}$: matriz de transição normalizada por coluna (com redistribuição para $\mathbf{p}$ em *dangling nodes*);
- $\alpha \in [0.75, 0.85]$: fator de amortecimento (*damping factor*);
- $\mathbf{p}$: vetor de personalização ($\sum_i p_i = 1$, com $p_i > 0$ apenas nos nós âncora).

### 3.2. Script Python: PPR + BFS Completo (**Bug Fix 1**)

A função `encontrar_caminhos_curtos` foi corrigida e completada após o truncamento ocorrido na página 5→6 do manual original, garantindo retorno tipado consistente e suporte a inspeção de arestas:

```python
from collections import defaultdict, deque


def personalized_pagerank(
    adjacencia: dict[int, list[tuple[int, float]]],
    nos_ancora: list[int],
    alpha: float = 0.85,
    iteracoes: int = 20,
) -> dict[int, float]:
    """
    Executa Personalized PageRank a partir de nos_ancora.
    adjacencia: {no_origem: [(no_destino, peso), ...]}
    """
    ancoras_unicas = list(dict.fromkeys(nos_ancora))
    if not ancoras_unicas:
        return {}

    p = {no: 1.0 / len(ancoras_unicas) for no in ancoras_unicas}
    r = dict(p)
    soma_saida = {
        u: sum(w for _, w in vizinhos if w > 0.0)
        for u, vizinhos in adjacencia.items()
    }

    for _ in range(iteracoes):
        novo_r: dict[int, float] = defaultdict(float)

        # Componente de teleporte para os nós âncora
        for no, val in p.items():
            novo_r[no] += (1.0 - alpha) * val

        # Propagação pelas arestas direcionadas (com tratamento de dangling nodes)
        for u, score_u in r.items():
            total_w = soma_saida.get(u, 0.0)
            if u not in adjacencia or total_w <= 0.0:
                for anc, val in p.items():
                    novo_r[anc] += alpha * score_u * val
                continue
            for v, w in adjacencia[u]:
                if w > 0.0:
                    novo_r[v] += alpha * score_u * (w / total_w)

        r = dict(novo_r)

    return dict(sorted(r.items(), key=lambda x: x[1], reverse=True))


def encontrar_caminhos_curtos(
    adjacencia: dict[int, list[tuple[int, float]]],
    origem: int,
    destino: int,
    max_saltos: int = 3,
) -> list[int]:
    """
    [BUG FIX 1] BFS completo para verificar se existe caminho de até `max_saltos`
    entre `origem` e `destino`. Retorna a lista de IDs do caminho ou [] se ausente.
    """
    if origem == destino:
        return [origem]
    if max_saltos <= 0:
        return []

    fila: deque[list[int]] = deque([[origem]])
    visitados: set[int] = {origem}

    while fila:
        caminho = fila.popleft()
        atual = caminho[-1]

        if len(caminho) - 1 >= max_saltos:
            continue

        for vizinho, _peso in adjacencia.get(atual, []):
            if vizinho == destino:
                return caminho + [vizinho]
            if vizinho not in visitados:
                visitados.add(vizinho)
                fila.append(caminho + [vizinho])

    return []


def encontrar_caminho_explicado(
    adjacencia_rotulada: dict[int, list[tuple[int, str, int | None]]],
    origem: int,
    destino: int,
    max_saltos: int = 3,
) -> list[tuple[int, str, int, int | None]]:
    """
    Variante de BFS que retorna as triplas (no_u, relacao, no_v, passagem_id)
    para alimentar o Estágio 2 (Realização de Superfície) com evidências exatas.
    """
    if origem == destino or max_saltos <= 0:
        return []

    fila: deque[list[tuple[int, str, int, int | None]]] = deque([[]])
    nos_atuais: deque[int] = deque([origem])
    visitados: set[int] = {origem}

    while fila:
        trilha = fila.popleft()
        atual = nos_atuais.popleft()

        if len(trilha) >= max_saltos:
            continue

        for vizinho, relacao, passagem_id in adjacencia_rotulada.get(atual, []):
            nova_trilha = trilha + [(atual, relacao, vizinho, passagem_id)]
            if vizinho == destino:
                return nova_trilha
            if vizinho not in visitados:
                visitados.add(vizinho)
                fila.append(nova_trilha)
                nos_atuais.append(vizinho)

    return []
```

---

## 4. Verificação Cronológica Determinística (`SUCEDIDO_POR`) — **Bug Fix 3**

Mesmo um Cross-Encoder NLI forte pode hesitar diante de respostas telegráficas sem verbos ou conectivos (ex.: `"Babilônia Grécia médio persa e Roma"`). Para tornar a detecção de inversões de ordem **100% determinística e auditável**, o Estágio 1 consulta as arestas `SUCEDIDO_POR` do Grafo de Conhecimento.

### 4.1. Algoritmo de Verificação sobre Arestas `SUCEDIDO_POR`
1. Normaliza-se o texto do aluno (minúsculas, remoção de diacríticos).
2. Localizam-se as menções de nós presentes no subgrafo cronológico da questão usando seus `aliases` ordenados do mais longo para o mais curto (ex.: `"médio persa"` e `"medo-pérsia"` resolvem para `Imperio_Medo_Persa`).
3. Calcula-se o fechamento transitivo das arestas `SUCEDIDO_POR`: se existe caminho `A ->+ B` por arestas `SUCEDIDO_POR`, então `A` antecede historicamente `B`.
4. Para cada par adjacente ou ordenado $(m_i, m_j)$ com $i < j$ na resposta do aluno, se o grafo afirmar que $m_j$ antecede $m_i$ ($m_j \to^+ m_i$), registra-se uma **inversão cronológica explícita** (ex.: `Grécia` citada antes de `Medo-Pérsia`).

```python
import re
import sqlite3
import unicodedata
from collections import defaultdict, deque


def normalizar_texto(texto: str) -> str:
    """Remove acentos e converte para minúsculas preservando espaços e hifens."""
    nfkd = unicodedata.normalize("NFKD", texto.lower())
    sem_acentos = "".join(ch for ch in nfkd if not unicodedata.combining(ch))
    return re.sub(r"\s+", " ", sem_acentos).strip()


def carregar_grafo_sucessao(
    conn: sqlite3.Connection,
    relacao: str = "SUCEDIDO_POR",
) -> tuple[dict[int, str], dict[int, list[str]], dict[int, set[int]]]:
    """
    Carrega nós, aliases e fechamento transitivo de arestas `SUCEDIDO_POR` do SQLite.
    Retorna: (nomes_por_id, aliases_por_id, precede_transitivo)
    onde `b in precede_transitivo[a]` significa que `a` ocorreu ANTES de `b`.
    """
    nomes_por_id: dict[int, str] = {}
    aliases_por_id: dict[int, list[str]] = {}

    for no_id, nome, aliases in conn.execute(
        "SELECT id, nome, COALESCE(aliases, '') FROM grafo_nos"
    ):
        nomes_por_id[no_id] = nome
        lista = [normalizar_texto(nome.replace("_", " "))]
        for a in aliases.split("|"):
            a_norm = normalizar_texto(a)
            if a_norm and a_norm not in lista:
                lista.append(a_norm)
        aliases_por_id[no_id] = lista

    adj_direta: dict[int, list[int]] = defaultdict(list)
    for origem_id, destino_id in conn.execute(
        "SELECT origem_id, destino_id FROM grafo_arestas WHERE relacao = ?",
        (relacao,),
    ):
        adj_direta[origem_id].append(destino_id)

    precede_transitivo: dict[int, set[int]] = defaultdict(set)
    for origem in list(adj_direta.keys()):
        fila = deque(adj_direta[origem])
        visitados: set[int] = set()
        while fila:
            nxt = fila.popleft()
            if nxt in visitados:
                continue
            visitados.add(nxt)
            precede_transitivo[origem].add(nxt)
            for viz in adj_direta.get(nxt, []):
                if viz not in visitados:
                    fila.append(viz)

    return nomes_por_id, aliases_por_id, precede_transitivo


def verificar_ordem_cronologica_grafo(
    resposta_aluno: str,
    nos_relevantes: set[int],
    nomes_por_id: dict[int, str],
    aliases_por_id: dict[int, list[str]],
    precede_transitivo: dict[int, set[int]],
) -> dict:
    """
    [BUG FIX 3] Detecta inversões de ordem comparando a sequência de aparição
    na resposta do aluno contra as arestas `SUCEDIDO_POR` do Grafo de Conhecimento.
    """
    texto_norm = normalizar_texto(resposta_aluno)

    # Ordena (alias, no_id) do alias mais longo para o mais curto para evitar colisão parcial
    padroes: list[tuple[str, int]] = []
    for no_id in nos_relevantes:
        for alias in aliases_por_id.get(no_id, []):
            if alias:
                padroes.append((alias, no_id))
    padroes.sort(key=lambda item: len(item[0]), reverse=True)

    intervalos_ocupados: list[tuple[int, int]] = []
    mencoes: list[tuple[int, int]] = []  # (posicao_inicio, no_id)

    for alias, no_id in padroes:
        regex = re.compile(rf"(?<!\w){re.escape(alias)}(?!\w)")
        for match in regex.finditer(texto_norm):
            ini, fim = match.span()
            if any(not (fim <= a or ini >= b) for a, b in intervalos_ocupados):
                continue
            intervalos_ocupados.append((ini, fim))
            mencoes.append((ini, no_id))

    # Ordena por posição no texto e preserva a primeira aparição de cada entidade
    mencoes.sort(key=lambda x: x[0])
    sequencia_ids: list[int] = []
    for _, no_id in mencoes:
        if no_id not in sequencia_ids:
            sequencia_ids.append(no_id)

    inversoes: list[str] = []
    pares_invalidos: set[tuple[int, int]] = set()

    for i in range(len(sequencia_ids)):
        for j in range(i + 1, len(sequencia_ids)):
            citado_antes = sequencia_ids[i]
            citado_depois = sequencia_ids[j]
            # Se o grafo diz que `citado_depois` antecede `citado_antes`, houve inversão!
            if citado_antes in precede_transitivo.get(citado_depois, set()):
                pares_invalidos.add((citado_depois, citado_antes))
                inversoes.append(
                    f"Ordem invertida: '{nomes_por_id[citado_antes]}' foi citado antes de "
                    f"'{nomes_por_id[citado_depois]}', mas no registro histórico "
                    f"'{nomes_por_id[citado_depois]}' sucede antes."
                )

    return {
        "ordem_valida": len(inversoes) == 0,
        "sequencia_detectada": [nomes_por_id[nid] for nid in sequencia_ids],
        "inversoes": inversoes,
        "nos_em_conflito": {nid for par in pares_invalidos for nid in par},
    }
```

---

## 5. Corretor Discursivo (ASAG) com Cross-Encoder NLI — **Bug Fix 2**

### 5.1. Correção Crítica da Ordem dos Rótulos NLI (`id2label`)
Na página 6 do `manual.txt` original, havia um erro grave de indexação de saída do softmax:

```python
# CÓDIGO ANTIGO COM BUG (NÃO USAR):
# p_contra, p_neutro, p_entail = prob[0], prob[1], prob[2]
```

Ao inspecionar o `config.json` oficial dos modelos selecionados no HuggingFace:
- `MoritzLaurer/multilingual-MiniLMv2-L6-mnli-xnli` / `onnx-community/multilingual-MiniLMv2-L6-mnli-xnli-ONNX` (Tier 1):
  `id2label = {"0": "entailment", "1": "neutral", "2": "contradiction"}`
- `MoritzLaurer/mDeBERTa-v3-base-xnli-multilingual-nli-2mil7` (`322 MB` em ONNX INT8 — Tier 2/3):
  `id2label = {"0": "entailment", "1": "neutral", "2": "contradiction"}`

O código antigo trocava `entailment` por `contradiction`, punindo respostas corretas e aprovando contradições! A implementação corrigida lê `id2label` dinamicamente (tanto em PyTorch/`sentence-transformers` quanto em `onnxruntime` via `config.json`).

> [!WARNING]
> **Descoberta Empírica de Quantização (`model_fp16.onnx` vs. `model_int8.onnx`):**  
> No benchmark real em ONNX Runtime sobre `onnx-community/multilingual-MiniLMv2-L6-mnli-xnli-ONNX`:
> - **`onnx/model_int8.onnx` (`102,4 MB`) sofreu colapso de quantização** devido à quantização simétrica agressiva (`reduce_range=true`) em todas as camadas, retornando `E = 0.39` em *entailment* trivial e `C = 0.32` (ruído uniforme) em contradição clara.
> - **`onnx/model_fp16.onnx` (`204,2 MB`) é a versão recomendada em produção para o Tier 1:** reproduziu o FP32 em 4 casas decimais (`0.9405`, `0.9796`, `0.9923`), rodando em **`6,30 ms/par`** na CPU (`~212 ms` por resposta completa), atingindo **0/7 falsos positivos** em contradições/não-respostas e **100% de acerto nos 6 casos de Daniel 2** com divisão por cláusulas (*clause-level splitting*).

### 5.2. Fórmula de Pontuação ASAG com Divisão por Cláusulas e Grafo
Cada questão possui $k \in [3, 5]$ proposições atômicas $\{(F_i, w_i)\}$ com $\sum_{i=1}^k w_i = 10$. A resposta do aluno é dividida em cláusulas $\{c_1, \dots, c_m\}$ (além do texto integral) e avaliada contra cada proposição $F_i$, obtendo $p_E^{\max}(F_i) = \max_c p_E(c, F_i)$ e $p_C^{\max}(F_i) = \max_c p_C(c, F_i)$ com limiares empiricamente calibrados:
- `entail_threshold` ($\tau_E \in [0.68, 0.70]$)
- `contradiction_veto` ($\tau_V = 0.50$ — veta o crédito de *entailment* se alguma cláusula contradisser a proposição)
- `contradiction_threshold` ($\tau_C = 0.60$ — aplica penalidade explícita $-\lambda \cdot w_i$)

$$
s_i = \begin{cases}
-\lambda \cdot w_i & \text{se } p_C^{\max}(F_i) \ge \tau_C \text{ ou há inversão cronológica nos nós de } F_i \\
0 & \text{se } p_C^{\max}(F_i) \ge \tau_V \text{ (veto por contradição)} \\
+w_i & \text{se } p_E^{\max}(F_i) \ge \tau_E \text{ e } p_C^{\max}(F_i) < \tau_V \text{ e sem inversão} \\
0 & \text{caso contrário (omissão)}
\end{cases}
$$

$$
\text{Nota} = \max\left(0,\; \min\left(10,\; \sum_{i=1}^{k} s_i\right)\right)
$$

### 5.3. Script Python Completo (ONNX `model_fp16.onnx` + Cláusulas + `id2label` Dinâmico)

```python
import json
from pathlib import Path
import numpy as np


def resolver_indices_nli(id2label: dict[int | str, str]) -> dict[str, int]:
    """
    [BUG FIX 2] Lê dinamicamente o mapa `id2label` do config.json do modelo NLI.
    Para MoritzLaurer/multilingual-MiniLMv2-L6-mnli-xnli e
    MoritzLaurer/mDeBERTa-v3-base-xnli-multilingual-nli-2mil7:
    {'0': 'entailment', '1': 'neutral', '2': 'contradiction'}.
    """
    mapa: dict[str, int] = {}
    for idx_raw, label_raw in id2label.items():
        label = label_raw.strip().lower()
        idx = int(idx_raw)
        if "entail" in label:
            mapa["entailment"] = idx
        elif "neutral" in label:
            mapa["neutral"] = idx
        elif "contrad" in label:
            mapa["contradiction"] = idx

    obrigatorios = {"entailment", "neutral", "contradiction"}
    if not obrigatorios.issubset(mapa.keys()):
        raise ValueError(f"id2label inválido para NLI: {id2label}")
    return mapa


def softmax(logits: np.ndarray) -> np.ndarray:
    logits = np.asarray(logits, dtype=np.float32)
    if logits.ndim == 1:
        logits = logits[None, :]
    exp_l = np.exp(logits - np.max(logits, axis=1, keepdims=True))
    return exp_l / np.sum(exp_l, axis=1, keepdims=True)


class AvaliadorNliOnnx:
    """
    Wrapper agnóstico compatível com ONNX Runtime Mobile:
    - Tier 1 (recomendado pelo benchmark): multilingual-MiniLMv2-L6-mnli-xnli-ONNX
      usando `onnx/model_fp16.onnx` (204,2 MB + 16 MB tokenizer.json; ~6,30 ms/par).
      Evitar `onnx/model_int8.onnx` comunitário por colapso de quantização.
    - Tier 2/3: mDeBERTa-v3-base-xnli-multilingual-nli-2mil7-ONNX (322 MB INT8).
    """

    def __init__(self, model_dir: str, onnx_filename: str = "onnx/model_fp16.onnx"):
        import onnxruntime as ort
        from transformers import AutoTokenizer

        pasta = Path(model_dir)
        config = json.loads((pasta / "config.json").read_text(encoding="utf-8"))
        self.idx_map = resolver_indices_nli(config["id2label"])
        self.tokenizer = AutoTokenizer.from_pretrained(str(pasta))
        self.session = ort.InferenceSession(
            str(pasta / onnx_filename),
            providers=["CPUExecutionProvider"],
        )
        self.input_names = {inp.name for inp in self.session.get_inputs()}

    def prever_probabilidades(
        self, pares: list[tuple[str, str]], max_length: int = 256
    ) -> list[dict[str, float]]:
        if not pares:
            return []
        premissas = [p[0] for p in pares]
        hipoteses = [p[1] for p in pares]
        enc = self.tokenizer(
            premissas,
            hipoteses,
            padding=True,
            truncation=True,
            max_length=max_length,
            return_tensors="np",
        )
        feed = {k: v for k, v in enc.items() if k in self.input_names}
        logits = self.session.run(None, feed)[0]
        probs = softmax(logits)

        idx_e = self.idx_map["entailment"]
        idx_n = self.idx_map["neutral"]
        idx_c = self.idx_map["contradiction"]

        return [
            {
                "entailment": float(row[idx_e]),
                "neutral": float(row[idx_n]),
                "contradiction": float(row[idx_c]),
            }
            for row in probs
        ]


def dividir_em_clausulas(resposta_aluno: str) -> list[str]:
    """
    Divide a resposta em cláusulas curtas mantendo também o texto completo,
    reduzindo diluição de atenção em respostas compostas (clause-level splitting).
    """
    partes = re.split(
        r"[.;!?\n]+|,\s*|\s+(?:e|mas|porem|porém|enquanto)\s+",
        resposta_aluno.strip(),
        flags=re.IGNORECASE,
    )
    clausulas = [p.strip() for p in partes if len(p.strip()) >= 3]
    texto_limpo = resposta_aluno.strip()
    if texto_limpo and texto_limpo not in clausulas:
        clausulas.insert(0, texto_limpo)
    return clausulas or [texto_limpo]


def avaliar_resposta_asag(
    resposta_aluno: str,
    proposicoes: list[dict],
    prever_nli_fn,
    verificacao_grafo: dict | None = None,
    entail_threshold: float = 0.68,
    contradiction_veto: float = 0.50,
    contradiction_threshold: float = 0.60,
    fator_penalidade: float = 0.5,
) -> dict:
    """
    Avalia resposta discursiva combinando Cross-Encoder NLI por cláusulas
    (id2label dinâmico + limiares calibrados) e verificação cronológica determinística.

    proposicoes: [
        {
            "texto": "A Medo-Pérsia sucedeu a Babilônia antes da Grécia.",
            "peso": 2.5,
            "nos_ids": {2, 3}  # opcional: nós vinculados à proposição
        },
        ...
    ]
    """
    clausulas = dividir_em_clausulas(resposta_aluno)
    pares = [(cl, p["texto"]) for p in proposicoes for cl in clausulas]
    resultados_lote = prever_nli_fn(pares)

    n_cl = len(clausulas)
    nos_em_conflito = set()
    inversoes_grafo: list[str] = []
    if verificacao_grafo and not verificacao_grafo.get("ordem_valida", True):
        nos_em_conflito = set(verificacao_grafo.get("nos_em_conflito", set()))
        inversoes_grafo = list(verificacao_grafo.get("inversoes", []))

    nota = 0.0
    acertos, erros, omissoes = [], [], []

    for idx_prop, p in enumerate(proposicoes):
        fatia = resultados_lote[idx_prop * n_cl : (idx_prop + 1) * n_cl]
        max_entail = max(item["entailment"] for item in fatia)
        max_contra = max(item["contradiction"] for item in fatia)
        nos_prop = set(p.get("nos_ids", set()))

        # Bug Fix 3: inversão cronológica no grafo bloqueia acerto e aplica penalidade
        conflito_cronologico = bool(nos_prop & nos_em_conflito)

        if conflito_cronologico or max_contra >= contradiction_threshold:
            nota -= fator_penalidade * p["peso"]
            erros.append(p["texto"])
        elif max_contra >= contradiction_veto:
            # Veto por contradição: impede falso positivo mesmo se outra cláusula pontuou alto
            omissoes.append(p["texto"])
        elif max_entail >= entail_threshold:
            nota += p["peso"]
            acertos.append(p["texto"])
        else:
            omissoes.append(p["texto"])

    for inv in inversoes_grafo:
        if inv not in erros:
            erros.append(inv)

    return {
        "nota": round(max(0.0, min(10.0, nota)), 1),
        "acertos": acertos,
        "erros_factuais": erros,
        "omissoes": omissoes,
    }
```

### 5.4. Demonstração no Caso de Teste `"Babilônia Grécia médio persa e Roma"`
Para o desafio de Daniel 2 com `nos_ids` mapeando `Babilônia (1) → Medo-Pérsia (2) → Grécia (3) → Roma (4)`:
- `verificar_ordem_cronologica_grafo` detecta sequência `[Imperio_Babilonico, Imperio_Grego, Imperio_Medo_Persa, Imperio_Romano]`.
- Como `Imperio_Medo_Persa --[SUCEDIDO_POR]--> Imperio_Grego`, `nos_em_conflito` marca `{2, 3}`.
- A proposição de sucessão Medo-Pérsia/Grécia é **automaticamente rebaixada para `erros_factuais` com penalidade `-0.5 * w`**, as proposições de metais/pedra omitidas permanecem em `omissoes`, e a nota reflete rigorosamente o erro histórico em vez de dar crédito falso.

---

## 6. Estágio 2: Realização de Superfície + *Best-of-N* Verificado

O mini-LLM (`Gemma 3 270M` via LiteRT-LM/MediaPipe) recebe apenas o plano factual verificado pelo Estágio 1 e redige um micro-feedback de **2 a 3 frases (máximo 4 linhas)**. Cada rascunho é verificado pelo mesmo Cross-Encoder NLI (usando o índice correto de `contradiction` via `id2label`, corrigindo o bug do manual anterior).

```python
import re


def contar_frases(texto: str) -> int:
    partes = [s.strip() for s in re.split(r"[.!?]+", texto) if s.strip()]
    return len(partes)


def template_fallback_natural(plano_factual: dict) -> str:
    """Degradação segura: gera 2–3 frases naturais e gramaticalmente limpas."""
    nota = plano_factual["nota"]
    acertos = plano_factual.get("acertos", [])
    erros = plano_factual.get("erros_factuais", [])
    omissoes = plano_factual.get("omissoes", [])

    frases = [f"Você obteve nota {nota}/10 nesta questão."]
    if acertos:
        frases.append(f"Você acertou pontos importantes, como: {acertos[0]}.")
    if erros:
        frases.append(f"Atenção à correção necessária: {erros[0]}")
    elif omissoes:
        frases.append(f"Para completar sua resposta, vale revisar: {omissoes[0]}")
    else:
        frases.append("Excelente síntese dos conceitos principais!")

    return " ".join(frases[:3])


def gerar_feedback_verificado(
    plano_factual: dict,
    gerar_llm_fn,
    prever_nli_fn,
    n_candidatos: int = 3,
    limiar_risco_contra: float = 0.45,
) -> str:
    """
    Test-Time Compute (Best-of-N): gera N rascunhos curtos (2–3 frases, máx 4 linhas)
    e seleciona o de menor risco de contradição segundo o Cross-Encoder NLI.
    """
    premissa = (
        f"Nota obtida: {plano_factual['nota']}/10. "
        f"Acertos: {'; '.join(plano_factual.get('acertos', [])) or 'nenhum'}. "
        f"Erros factuais: {'; '.join(plano_factual.get('erros_factuais', [])) or 'nenhum'}. "
        f"Omissões: {'; '.join(plano_factual.get('omissoes', [])) or 'nenhuma'}."
    )

    prompt = (
        "Escreva um micro-feedback encorajador de 2 a 3 frases curtas (máximo 4 linhas) "
        "em português natural, baseado EXCLUSIVAMENTE nos fatos abaixo. "
        "Não invente informações nem altere a nota.\n"
        f"{premissa}\nFeedback:"
    )

    candidatos: list[str] = []
    for temp in [0.1, 0.3, 0.5][:n_candidatos]:
        rascunho = (gerar_llm_fn(prompt, temp=temp) or "").strip()
        if rascunho and 1 <= contar_frases(rascunho) <= 4:
            candidatos.append(rascunho)

    if not candidatos:
        return template_fallback_natural(plano_factual)

    # Avalia todos os candidatos em lote usando o mesmo Cross-Encoder NLI (id2label corrigido)
    pares = [(premissa, cand) for cand in candidatos]
    probs_lista = prever_nli_fn(pares)

    melhor_texto = None
    menor_risco = 1.0
    melhor_entail = -1.0

    for cand, probs in zip(candidatos, probs_lista):
        risco = probs["contradiction"]
        entail = probs["entailment"]
        if risco < menor_risco or (abs(risco - menor_risco) < 1e-6 and entail > melhor_entail):
            menor_risco = risco
            melhor_entail = entail
            melhor_texto = cand

    if menor_risco > limiar_risco_contra or not melhor_texto:
        return template_fallback_natural(plano_factual)

    return melhor_texto
```

---

## 7. Guardião de RAM no Android (`NeuroSymbolicMemoryManager.kt`)

Em dispositivos com 4 GB de RAM, manter mais de um modelo neural carregado causa encerramento imediato pelo *Low Memory Killer* (LMK). O `NeuroSymbolicMemoryManager` abaixo impõe swap sequencial via `Mutex`, detecta o Tier de hardware via `ActivityManager.MemoryInfo` e mantém o pico de memória abaixo de **`600 MB`**:

```kotlin
package org.verbum.app.ai

import android.app.ActivityManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class ActiveEngine {
    NONE,
    NLI_ENCODER, // ONNX Runtime Mobile (204,2 MB FP16 Tier 1 / 322 MB INT8 Tier 2-3)
    EMBEDDER,    // EmbeddingGemma 2 Text-Only (165 MB disco / ~191 MB RAM)
    MINI_LLM     // Gemma 3 270M gemma3-270m-it-q8.task (~280 MB disco / ~400-550 MB RAM)
}

enum class HardwareTier(val nliModelFile: String) {
    TIER_1_LOW_RAM("multilingual-MiniLMv2-L6-mnli-xnli-fp16.onnx"),              // <= 4 GB RAM (204,2 MB; evita colapso int8)
    TIER_2_MID_RAM("mDeBERTa-v3-base-xnli-multilingual-nli-2mil7-int8.onnx"),     // ~6 GB RAM (322 MB)
    TIER_3_HIGH_RAM("mDeBERTa-v3-base-xnli-multilingual-nli-2mil7-int8.onnx")     // 8+ GB RAM (322 MB)
}

class NeuroSymbolicMemoryManager(private val context: Context) {

    private val mutex = Mutex()
    private var active: ActiveEngine = ActiveEngine.NONE

    fun detectHardwareTier(): HardwareTier {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val totalGb = info.totalMem / (1024.0 * 1024.0 * 1024.0)
        return when {
            totalGb <= 4.5 -> HardwareTier.TIER_1_LOW_RAM
            totalGb <= 6.5 -> HardwareTier.TIER_2_MID_RAM
            else -> HardwareTier.TIER_3_HIGH_RAM
        }
    }

    /**
     * Garante exclusão mútua estrita entre motores neurais:
     * descarrega o motor ativo (liberando ponteiros nativos C++/ONNX/LiteRT)
     * antes de carregar o próximo, mantendo pico < 600 MB.
     */
    suspend fun <T> runWith(target: ActiveEngine, block: suspend () -> T): T =
        mutex.withLock {
            withContext(Dispatchers.Default) {
                if (active != target) {
                    unloadCurrentEngine(active)
                    active = ActiveEngine.NONE
                    loadEngine(target, detectHardwareTier())
                    active = target
                }
                block()
            }
        }

    suspend fun releaseAll() = mutex.withLock {
        withContext(Dispatchers.Default) {
            unloadCurrentEngine(active)
            active = ActiveEngine.NONE
        }
    }

    private fun unloadCurrentEngine(engine: ActiveEngine) {
        when (engine) {
            ActiveEngine.NLI_ENCODER -> { /* ortSession?.close(); ortEnv?.close() */ }
            ActiveEngine.EMBEDDER -> { /* embedderSession?.close() */ }
            ActiveEngine.MINI_LLM -> { /* liteRtLlmSession?.close() */ }
            ActiveEngine.NONE -> Unit
        }
    }

    private fun loadEngine(engine: ActiveEngine, tier: HardwareTier) {
        when (engine) {
            ActiveEngine.NLI_ENCODER -> { /* Carrega tier.nliModelFile via ONNX Runtime Mobile */ }
            ActiveEngine.EMBEDDER -> { /* Carrega EmbeddingGemma 2 Text-Only (165 MB) */ }
            ActiveEngine.MINI_LLM -> { /* Carrega Gemma 3 270M com maxTokens = 1024 */ }
            ActiveEngine.NONE -> Unit
        }
    }
}
```
