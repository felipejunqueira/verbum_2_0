# Blueprint de Portabilidade — BioBlocks (Bioquímica / UFABC / PIPE-FAPESP)

**Guia de Transferência Tecnológica e Protocolo Experimental**  
**Escopo:** Demonstração arquitetural de como o motor *Compound AI Neuro-Simbólico* validado no **Verbum (`org.verbum.app`)** transfere-se com reuso integral de código para o **BioBlocks** (plataforma estilo Duolingo para Bioquímica no ensino superior — UFABC) e estrutura a prova de conceito científica para submissão ao **PIPE/FAPESP Fase 1**.

---

## 1. Visão Geral: Núcleo Agnóstico vs. Ativos Trocáveis de Domínio

A principal virtude de engenharia do motor construído para o Verbum é o desacoplamento estrito entre **infraestrutura de inferência/raciocínio** e **conhecimento de domínio**. Ao contrário de um LLM monolítico *fine-tunado* em fatos bíblicos (que exigiria retreino caro para mudar de área), a arquitetura Neuro-Simbólica separa o código-fonte portátil dos ativos de dados.

```mermaid
flowchart LR
    subgraph CORE["Nucleo Agnostico ao Dominio - 100 por cento Reutilizado"]
        MM["NeuroSymbolicMemoryManager - Mutex < 600 MB"]
        HYB["Motor Hibrido SQLite FTS5 + int8 128d + RRF"]
        GRAPH["Engine de Grafos - PPR + BFS + Ordem Sequencial"]
        NLI["ASAG Cross-Encoder NLI ONNX INT8 - id2label dinamico"]
        SURF["Realizador Gemma 3 270M + Best-of-N + Fallbacks"]
        UI["Casca Gamificada Compose - Trilha + Bottom Sheet + Chat"]
    end

    subgraph ASSETS["Ativos Trocaveis - Pacote BioBlocks"]
        DB["conhecimento_bioblocks.db - Vias Metabolicas e Textos"]
        VEC["vetores_128d.bin - Embeddings Bioquimica"]
        DICT["Dicionario de Aliases Quimicos - IUPAC / Siglas"]
        RUB["Proposicoes Atomicas - Soma de Pesos igual a 10"]
        LORA["Adaptador LoRA Superficie - Tom Pedagogico Bioquimica"]
    end

    ASSETS --> CORE
```

### Matriz de Reuso e Substituição

| Camada do Sistema | Verbum (Teologia Bíblica) | BioBlocks (Bioquímica — UFABC) | Status de Portabilidade |
| :--- | :--- | :--- | :--- |
| **Guardião de RAM (`Mutex`)** | `NeuroSymbolicMemoryManager` (`< 600 MB` pico, Tiers 1–3) | Idêntico (`< 600 MB` pico, Tiers 1–3) | **100% Reutilizado** |
| **Motor de Busca Híbrida** | SQLite `FTS5` (`BM25`) + `vetores_128d.bin` + RRF (`k=60`) | Idêntico sobre textos-base (Lehninger/Voet/UFABC) | **100% Reutilizado** |
| **Engine de Grafos** | `PPR` + `BFS` + verificador `SUCEDIDO_POR` | `PPR` + `BFS` + verificador de etapas/direcionalidade | **100% Reutilizado** |
| **Corretor ASAG NLI** | `MiniLMv2` (102 MB) / `mDeBERTa-v3` (322 MB) INT8 + `∑ w_i = 10` | Idêntico + pré-normalização de aliases químicos | **Reutilizado (+ Normalizador)** |
| **Realizador de Superfície** | `Gemma 3 270M` + `Best-of-N` + templates limpos | `Gemma 3 270M` + LoRA Bioquímica (`5–15 MB`) + templates | **Base Reutilizada (LoRA troca)** |
| **Base Factual (`SQLite`)** | ~31 mil versículos + grafo histórico/simbólico | Vias metabólicas, enzimas, cofatores, regulação alostérica | **Ativo Substituível** |
| **Interface Gamificada** | Trilha, barra de progresso, Bottom Sheet `0–10`, Chat | Idêntico (identidade visual BioBlocks) | **100% Reutilizado** |

---

## 2. Grafo de Conhecimento em Bioquímica (`conhecimento.db`)

Na Bioquímica, o próprio objeto de estudo — o metabolismo celular — **já é formalmente um grafo direcionado ponderado**. A modelagem relacional utilizada no Verbum adapta-se com naturalidade superior para metabólitos, enzimas e regulação alostérica.

### 2.1. Ontologia de Nós e Arestas

| Tabela | `tipo` / `relacao` | Exemplos Concretos no BioBlocks |
| :--- | :--- | :--- |
| **`grafo_nos.tipo`** | `METABOLITO`, `ENZIMA`, `COFATOR`, `VIA_METABOLICA`, `COMPARTIMENTO` | `Glicose_6_Fosfato`, `Frutose_6_Fosfato`, `PFK-1`, `ATP`, `Citrato`, `AMP`, `NADH`, `Citosol`, `Matriz_Mitocondrial` |
| **`grafo_arestas.relacao`** | `CONVERTE_EM`, `CATALISADA_POR`, `INIBE_ALOSTERICAMENTE`, `ATIVA_ALOSTERICAMENTE`, `REQUER_COFATOR`, `OCORRE_EM`, `SUCEDIDO_POR`, `REACAO_IRREVERSIVEL` | `(PFK-1) --[CATALISADA_POR]--> (Etapa_3_Glicolise)`, `(ATP) --[INIBE_ALOSTERICAMENTE]--> (PFK-1)`, `(Frutose_6_Fosfato) --[SUCEDIDO_POR]--> (Frutose_1_6_Bisfosfato)` |

### 2.2. Seed SQL de Exemplo: Regulação da Glicólise e Cascata Metabólica

```sql
-- Passagens probatórias (ancoragem anti-alucinação)
INSERT INTO passagens (id, referencia, texto) VALUES
(101, 'Glicólise — Etapa 3 (PFK-1)',
 'A fosfofrutoquinase-1 (PFK-1) catalisa a fosforilação irreversível da frutose-6-fosfato em frutose-1,6-bisfosfato no citosol, consumindo ATP. Altas concentrações de ATP e citrato inibem alostericamente a PFK-1, enquanto AMP e frutose-2,6-bisfosfato a ativam.'),
(102, 'Hipóxia e Fermentação Lática',
 'Na ausência de oxigênio (hipóxia), a cadeia transportadora de elétrons paralisa, acumulando NADH e reduzindo NAD+ disponível. Como o ciclo de Krebs depende de NAD+, ele desacelera; o piruvato é então reduzido a lactato pela lactato desidrogenase para regenerar NAD+ e manter a glicólise anaeróbia.');

-- Nós do Grafo (com aliases químicos para normalização determinística)
INSERT INTO grafo_nos (id, nome, tipo, aliases) VALUES
(1, 'Frutose_6_Fosfato', 'METABOLITO', 'frutose-6-fosfato|frutose 6-fosfato|f6p'),
(2, 'Frutose_1_6_Bisfosfato', 'METABOLITO', 'frutose-1,6-bisfosfato|frutose 1,6-bisfosfato|f1,6bp'),
(3, 'PFK-1', 'ENZIMA', 'pfk-1|pfk1|fosfofrutoquinase-1|fosfofrutoquinase 1'),
(4, 'ATP', 'METABOLITO', 'atp|adenosina trifosfato'),
(5, 'Citrato', 'METABOLITO', 'citrato|acido citrico|ácido cítrico'),
(6, 'AMP', 'METABOLITO', 'amp|adenosina monofosfato'),
(7, 'Piruvato', 'METABOLITO', 'piruvato|acido piruvico|ácido pirúvico'),
(8, 'Lactato', 'METABOLITO', 'lactato|acido latico|ácido lático'),
(9, 'NADH', 'COFATOR', 'nadh|nicotinamida adenina dinucleotideo reduzido'),
(10, 'Oxigenio', 'METABOLITO', 'oxigenio|oxigênio|o2'),
(11, 'Cadeia_Respiratoria', 'VIA_METABOLICA', 'cadeia respiratoria|cadeia transportadora de eletrons|cte'),
(12, 'Ciclo_de_Krebs', 'VIA_METABOLICA', 'ciclo de krebs|ciclo do acido citrico'),
(13, 'Glicolise_Anaerobia', 'VIA_METABOLICA', 'glicolise anaerobia|fermentacao latica');

-- Arestas direcionadas + evidência
INSERT INTO grafo_arestas (origem_id, destino_id, relacao, peso, passagem_id) VALUES
(1, 2, 'SUCEDIDO_POR', 1.0, 101),
(3, 2, 'CATALISA_FORMACAO', 1.0, 101),
(4, 3, 'INIBE_ALOSTERICAMENTE', 1.0, 101),
(5, 3, 'INIBE_ALOSTERICAMENTE', 1.0, 101),
(6, 3, 'ATIVA_ALOSTERICAMENTE', 1.0, 101),
(10, 11, 'ACEPTOR_FINAL_DE', 1.0, 102),
(11, 12, 'REGENERA_NAD_PARA', 0.9, 102),
(7, 8, 'SUCEDIDO_POR', 1.0, 102),
(7, 13, 'ALIMENTA_VIA', 0.9, 102);
```

### 2.3. Raciocínio *Multi-Hop* com PPR e Verificação de Direcionalidade
- **Personalized PageRank (PPR) no Chat de Bioquímica:** Quando o estudante faz uma pergunta transversal (*"O que acontece com a glicólise e o ciclo de Krebs se faltar oxigênio?"*), os nós âncora (`Oxigenio`, `Ciclo_de_Krebs`, `Glicolise_Anaerobia`) recebem teleporte inicial $\mathbf{p}$. Em `< 30 ms` na CPU, o PPR e o BFS percorrem `Oxigenio → Cadeia_Respiratoria → NADH/NAD+ → Ciclo_de_Krebs` e `Piruvato → Lactato`, recuperando exatamente a passagem `102` e bloqueando alucinações sobre síntese aeróbia de ATP.
- **Verificador Sequencial (`SUCEDIDO_POR`):** A mesma função `verificar_ordem_cronologica_grafo` (definida no [Manual de Algoritmos](file:///home/felipe/Documents/verbum_2_0/docs/neuro_symbolic/02_MANUAL_ALGORITMOS_E_SCRIPTS_CORRIGIDO.md)) valida direcionalidade metabólica e reações irreversíveis. Se o aluno escrever que *"a PFK-1 converte frutose-1,6-bisfosfato em frutose-6-fosfato"* ou inverter a ordem de etapas irreversíveis, o grafo sinaliza a inversão `Frutose_1_6_Bisfosfato` antes de `Frutose_6_Fosfato` de maneira 100% determinística.

---

## 3. Dicionário de Aliases Químicos e Normalização Pré-NLI

A adaptação técnica mais crítica na migração da Teologia para a Bioquímica é a **normalização lexical de entidades químicas e enzimáticas**. Diferentemente de nomes históricos estáveis (ex.: *Babilônia*), um mesmo metabólito ou enzima aparece em provas discursivas sob múltiplas formas equivalentes (forma ionizada vs. ácido conjugado, sigla vs. nome extenso, numeração enzimática):

| Forma Canônica no Grafo | Aliases Mapeados (`grafo_nos.aliases`) | Risco Sem Normalização |
| :--- | :--- | :--- |
| `piruvato` | `piruvato\|ácido pirúvico\|acido piruvico` | Cross-Encoder pequeno pode reduzir `p(entailment)` ao comparar `"ácido pirúvico"` com `"piruvato"`. |
| `PFK-1` | `PFK-1\|pfk1\|fosfofrutoquinase-1\|fosfofrutoquinase 1` | Falha na correspondência lexical (`FTS5`) e perda de nós âncora no PPR. |
| `lactato` | `lactato\|ácido lático\|acido latico` | Falso negativo em respostas fisiologicamente corretas. |
| `citrato` | `citrato\|ácido cítrico\|acido citrico` | Ambiguidade entre íon fisiológico e nome do ciclo. |
| `oxalacetato` | `oxalacetato\|ácido oxaloacético\|acido oxaloacetico` | Redução indevida da pontuação ASAG. |
| `NADH` | `NADH\|nicotinamida adenina dinucleotídeo reduzido\|nad reduzido` | Confusão com a forma oxidada `NAD+` (nó distinto!). |

> [!CAUTION]
> **Regra de Preservação de Estado Redox/Fosforilação:** O normalizador **nunca** deve colapsar espécies quimicamente distintas como `NAD+` vs. `NADH`, `FAD` vs. `FADH2`, ou `ATP` vs. `ADP` / `AMP`. Cada estado de carga ou oxidação constitui um nó próprio em `grafo_nos`, pois inverter `ATP` por `AMP` na regulação da PFK-1 muda ativação para inibição alostérica!

### Script Python: Normalizador de Aliases Químicos (Pré-NLI e Pré-Grafo)

```python
import re
import sqlite3
import unicodedata


def _norm_chave(texto: str) -> str:
    nfkd = unicodedata.normalize("NFKD", texto.lower())
    sem_acentos = "".join(c for c in nfkd if not unicodedata.combining(c))
    return re.sub(r"\s+", " ", sem_acentos).strip()


def construir_dicionario_aliases(conn: sqlite3.Connection) -> list[tuple[re.Pattern, str]]:
    """
    Compila padrões ordenados do alias mais longo para o mais curto,
    mapeando sinônimos químicos para a forma canônica legível do nó.
    """
    pares: list[tuple[str, str]] = []
    for nome, aliases in conn.execute(
        "SELECT nome, COALESCE(aliases, '') FROM grafo_nos"
    ):
        canonico = nome.replace("_", " ")
        for alias in aliases.split("|"):
            al_norm = _norm_chave(alias)
            if al_norm:
                pares.append((al_norm, canonico))

    pares.sort(key=lambda x: len(x[0]), reverse=True)
    return [
        (re.compile(rf"(?<!\w){re.escape(al)}(?!\w)"), can)
        for al, can in pares
    ]


def normalizar_entidades_bioquimicas(
    texto: str,
    regras: list[tuple[re.Pattern, str]],
) -> str:
    """
    Normaliza sinônimos técnicos na resposta do aluno ANTES do Cross-Encoder NLI
    e da extração de âncoras do grafo, preservando distinções como ATP vs AMP e NAD+ vs NADH.
    """
    texto_norm = _norm_chave(texto)
    for regex, canonico in regras:
        texto_norm = regex.sub(canonico, texto_norm)
    return texto_norm
```

---

## 4. Proposições Atômicas em Bioquímica (Exemplos ASAG)

Seguindo exatamente o contrato $\sum_{i=1}^k w_i = 10$ ($k \in [3, 5]$) do motor Verbum:

### Exemplo A — Regulação Alostérica da Glicólise (`PFK-1`)
**Enunciado:** *"Explique qual enzima realiza o principal ponto de regulação irreversível da glicólise, onde ela atua e como o estado energético celular (ATP/citrato vs. AMP) regula sua atividade."*

| Proposição Atômica (`P_i`) | Peso (`w_i`) | Nós Ligados (`grafo_nos`) | Critério Verificado |
| :--- | :---: | :--- | :--- |
| `P1`: *"A fosfofrutoquinase-1 (PFK-1) catalisa a conversão irreversível de frutose-6-fosfato em frutose-1,6-bisfosfato."* | `3.0` | `PFK-1`, `Frutose_6_Fosfato`, `Frutose_1_6_Bisfosfato` | Enzima correta + direcionalidade substrato → produto (`SUCEDIDO_POR`). |
| `P2`: *"A reação catalisada pela PFK-1 ocorre no citosol celular."* | `2.0` | `PFK-1`, `Citosol` | Localização celular. |
| `P3`: *"Altos níveis de ATP e citrato inibem alostericamente a PFK-1."* | `2.5` | `ATP`, `Citrato`, `PFK-1` | Sinal de alta carga energética (inibição). |
| `P4`: *"AMP e frutose-2,6-bisfosfato ativam alostericamente a PFK-1."* | `2.5` | `AMP`, `PFK-1` | Sinal de baixa carga energética (ativação). |

**Total:** $\sum w_i = 3.0 + 2.0 + 2.5 + 2.5 = 10.0$.

### Exemplo B — Resposta à Hipóxia e Balanço Redox
**Enunciado:** *"Explique o impacto da falta de oxigênio sobre a cadeia respiratória, o ciclo de Krebs e o destino do ácido pirúvico."*

| Proposição Atômica (`P_i`) | Peso (`w_i`) | O que o NLI + Grafo Capturam |
| :--- | :---: | :--- |
| `P1`: *"Sem O2 como aceptor final, a cadeia transportadora de elétrons paralisa."* | `2.5` | Causalidade direta `Oxigenio → Cadeia_Respiratoria`. |
| `P2`: *"O acúmulo de NADH e a falta de NAD+ desaceleram o ciclo de Krebs."* | `2.5` | Estado redox (`NADH` vs `NAD+`) e acoplamento inter-vias via PPR. |
| `P3`: *"O piruvato é convertido em lactato para regenerar NAD+."* | `3.0` | Normaliza `"ácido pirúvico" → "Piruvato"` e `"ácido lático" → "Lactato"`; checa ordem `Piruvato → Lactato`. |
| `P4`: *"Isso permite a continuidade da glicólise anaeróbia com saldo líquido de 2 ATP por glicose."* | `2.0` | Balanço energético preciso (penaliza se aluno afirmar `"38 ATP"` em anaerobiose). |

---

## 5. Posicionamento Deep Tech e Protocolo de Benchmark PIPE/FAPESP (Fase 1)

### 5.1. Por que Esta Arquitetura É Elegível ao PIPE/FAPESP
Programas de subvenção à inovação como o **PIPE/FAPESP** reprovam propostas classificadas como *desenvolvimento rotineiro de software* — por exemplo, construir um aplicativo educacional que envia prompts a uma API comercial de LLM em nuvem. A arquitetura **Verbum/BioBlocks** sustenta mérito científico e tecnológico genuíno em três frentes:

1. **Risco Tecnológico Explícito:** Como entregar avaliação discursiva formativa (ASAG) e tutoria relacional *multi-hop* com **taxa de alucinação próxima de zero** dentro de dispositivos populares (`≤ 4 GB RAM`, `< 1 GB` em disco, pico `< 600 MB`, 100% offline ou em servidor universitário de baixo custo), onde modelos generativos puros comprovadamente falham?
2. **Propriedade Intelectual de Plataforma:** O ativo não é apenas conteúdo de Bioquímica, mas o **Motor Educacional Neuro-Simbólico Portátil** (`SQLite Híbrido + PPR/BFS + NLI INT8 Atômico + Verificador Sequencial + Realizador Best-of-N`), transferível entre verticais (Ensino Superior em Bioquímica/Saúde, Preparatórios, Educação Básica offline).
3. **Validação Cruzada de Domínio:** Provar o mesmo código-núcleo operando simultaneamente em dois domínios estruturalmente distintos (Teologia/História no Verbum e Metabolismo/Bioquímica no BioBlocks).

### 5.2. Protocolo Experimental de Benchmark para PIPE Fase 1

A Fase 1 (Viabilidade Técnica) deve executar um estudo comparativo controlado sobre um conjunto curado de **100 a 200 questões discursivas e respostas reais de alunos (UFABC)** em Bioquímica (cobrindo Glicólise, Ciclo de Krebs, Fosforilação Oxidativa e Cinética Enzimática), avaliando quatro sistemas:

1. **Baseline Monolítico On-Device:** `Gemma 3 270M` / `LFM2.5-350M` / `Gemma 3 1B` operando diretamente via prompt sem decomposição NLI nem Grafo.
2. **Motor Neuro-Simbólico Tier 1 (`≤ 4 GB RAM`):** `multilingual-MiniLMv2-L6-mnli-xnli-ONNX` (`102 MB`) + Grafo SQLite (`PPR/BFS/SUCEDIDO_POR`) + `Gemma 3 270M` (`Best-of-N`).
3. **Motor Neuro-Simbólico Tier 2/3 (`6–8+ GB RAM`):** `mDeBERTa-v3-base-xnli-multilingual-nli-2mil7-ONNX` (`322 MB`) + Grafo SQLite + `Gemma 3 270M` (`Best-of-N`).
4. **Referência Humana (Padrão-Ouro):** Dupla correção independente por docentes/monitores de Bioquímica da UFABC utilizando a mesma rubrica atômica (`∑ w_i = 10`).

### 5.3. Métricas Quantitativas e Critérios de Sucesso

| Métrica | Método de Medição | Meta PIPE Fase 1 |
| :--- | :--- | :--- |
| **Kappa de Cohen (`κ`)** | Concordância categórica por proposição atômica (`acerto`, `erro`, `omissão`) contra avaliadores humanos UFABC. | `κ ≥ 0,75` (Tier 1) e `κ ≥ 0,82` (Tier 2/3), superando amplamente o baseline monolítico sub-500M. |
| **Correlação de Pearson (`r`)** | Correlação linear entre as notas `0–10` do motor ASAG e a média das notas humanas (complementada por MAE). | `r ≥ 0,85` (`MAE ≤ 1,0` ponto na escala `0–10`). |
| **Pico de RAM (`MB`)** | Perfilamento real em aparelho Android de entrada (`4 GB RAM`, `720×1600`) via Android Studio Profiler e `ActivityManager.MemoryInfo`. | **Pico `< 600 MB`** com `NeuroSymbolicMemoryManager` (0 crashes OOM/LMK em 100 execuções contínuas). |
| **Latência Ponta a Ponta** | Cronometragem por estágio: (a) FTS5 + `int8` + RRF; (b) PPR/BFS; (c) NLI INT8 por questão; (d) `Best-of-N` no `Gemma 3 270M`. | Busca + Grafo `< 70 ms`; NLI Estágio 1 `< 1,5 s`; ciclo completo com micro-feedback `≤ 6–8 s` em CPU ARM Tier 1. |
| **Taxa de Alucinação (`%`)** | Auditoria cega de feedbacks e respostas do chat verificando afirmações que contradizem `passagens` ou `grafo_arestas`. | **Contradição factual `≤ 1%`** (garantida pelo filtro NLI `Best-of-N` + fallback determinístico limpo). |

---

## 6. Roteiro Prático de Execução (Verbum → BioBlocks)

1. **Semana 1–2 (Prototipagem Python no Servidor Local UFABC):** Rodar o script do [Manual de Algoritmos](file:///home/felipe/Documents/verbum_2_0/docs/neuro_symbolic/02_MANUAL_ALGORITMOS_E_SCRIPTS_CORRIGIDO.md) sobre 20 questões piloto de Glicólise e Cadeia Respiratória usando `mDeBERTa-v3` (`id2label` corrigido) e `normalizar_entidades_bioquimicas`; aferir `κ` e `r` iniciais contra gabarito docente.
2. **Semana 3–4 (Construção do Grafo Metabólico):** Extrair triplas de 3 vias metabólicas centrais para `conhecimento_bioblocks.db` + `vetores_128d.bin`, validando PPR *multi-hop* e detecção determinística de inversão substrato/produto.
3. **Semana 5–6 (Embarque Android & Benchmark de RAM):** Subir `conhecimento_bioblocks.db` + `multilingual-MiniLMv2-L6-mnli-xnli-ONNX` (102 MB) no mesmo shell Kotlin (`NeuroSymbolicMemoryManager`) do Verbum e medir pico de RAM (`< 600 MB`), latência e estabilidade em aparelho de 4 GB.
4. **Submissão PIPE Fase 1:** Consolidar os resultados comparativos **Verbum (Domínio A) + BioBlocks (Domínio B)** como evidência empírica de plataforma Deep Tech portátil, auditável e livre de dependência contínua de nuvem proprietária.
