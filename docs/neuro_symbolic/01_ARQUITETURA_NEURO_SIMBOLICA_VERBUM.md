# Arquitetura Neuro-Simbólica do Verbum (`org.verbum.app`)

**Documento de Referência Técnica Consolidada**  
**Escopo:** Evolução arquitetural do Verbum — da falha do modelo generativo monolítico *sub-500M* à arquitetura híbrida *Compound AI Neuro-Simbólica* validada em silício real (Motorola Moto G30, Snapdragon 662, `3,64 GB` RAM, pacote `< 1 GB`, platô plano de `~595–620 MB` PSS sem *memory leak*).  
**Status:** Especificação oficial consolidada e alinhada aos benchmarks em hardware real ([Relatório Moto G30](file:///home/felipe/Documents/verbum_2_0/docs/benchmarks/asag_stress_report_motog30.md)), auditoria do APK (`verbum_ui.xml`) e manifesto tecnológico.

---

## 1. Resumo Executivo e Problema Central

O projeto **Verbum (`org.verbum.app`)** foi concebido como uma plataforma gamificada de estudo bíblico (estilo Duolingo) operando em duas frentes de inteligência artificial sobre uma base fechada de ~31 mil versículos (~4 MB em texto puro):

1. **Corretor Discursivo (ASAG — *Automated Short Answer Grading*):** avaliar respostas abertas em português com nota de `0` a `10` e gerar um micro-feedback formativo de **2 a 3 frases** (máximo de 4 linhas).
2. **Mentor Conversacional 100% Bíblico:** responder dúvidas exclusivamente ancoradas nas Escrituras recuperadas via RAG, recusando temas fora do domínio.

Na primeira iteração, adotou-se uma **arquitetura monolítica** tentando delegar todas as funções cognitivas (memória factual, compreensão de leitura, checagem cronológica, cálculo de nota e redação em português) a um único LLM embarcado pequeno. Os testes empíricos em smartphone Android de entrada (`720×1600`, ~4 GB de RAM) comprovaram o colapso dessa abordagem por limitações físicas de memória e atenção causal.

A solução definitiva adota o paradigma **Compound AI Systems** (Zaharia et al., BAIR 2024) combinado à **IA Neuro-Simbólica**: separa-se o **Planejamento de Conteúdo e Verificação** — delegado a um Cross-Encoder NLI bidirecional em ONNX Runtime Mobile (`mDeBERTa-v3-base-xnli-multilingual-nli-2mil7` com **Quantização Seletiva MatMul-only INT8 de `384 MB`**, `4` threads intra-op / `1` inter-op, pre-warming silencioso `~9,7s` e *Short-Circuit* em 2 passos), Banco Híbrido SQLite e Grafo de Conhecimento (`conhecimento.db`, `87` nós / `135` arestas) com escopo de subgrafo por componente conexo — da **Realização de Superfície**. No **ASAG Tier 1**, após testes empíricos no Moto G30 comprovarem falha grave de mini-LLMs generativos em português, o Estágio 2 adota a **Opção C (Templates Dinâmicos Estruturados sobre `FactualPlan`, `< 2 ms`, `0 MB` extra, `0%` de alucinação)**, mantendo `LiteRT-LM 0.20.0` (`LFM2.5` / `Gemma 3` / `Qwen3.5`) estritamente opcional/reservado para o `ChatMentor`, dispositivos Tier 2–3 ou futura destilação LoRA.

---

## 2. Diagnóstico da Falha Monolítica (Evidências Empíricas)

### 2.1. O Gargalo Físico da RAM e o Low Memory Killer (LMK)
Em smartphones populares de **4 GB de RAM**, o sistema operacional Android e serviços residentes consomem entre `2,0 GB` e `2,5 GB`, restando uma fatia útil de apenas **`~800 MB` a `1,2 GB`** para o processo inteiro da aplicação (UI + SQLite + runtime + modelo). Um arquivo de `500 MB` em disco consome substancialmente mais RAM devido a quatro componentes simultâneos:

1. **Pesos quantizados** mapeados em memória para leitura contínua pela CPU;
2. **KV Cache** (vetores *Key/Value* de atenção crescente por token de contexto);
3. **Buffers temporários de ativação** (`FP16`/`FP32`) durante *prefill* e *decode*;
4. **Overhead do runtime** e da camada visual Jetpack Compose.

### 2.2. Falhas Confirmadas na Auditoria do APK e Testes Reais
A inspeção do APK original (`org.verbum.app`, dump `verbum_ui.xml` em tela `720×1600`) e os testes comparativos no **PocketPal** e **Google AI Edge Gallery** registraram quatro falhas críticas:

| Falha Observada | Evidência Técnica | Causa Raiz |
| :--- | :--- | :--- |
| **OOM no Gemma 3 1B** | Crash por falta de memória e travamento com `gemma3-1b-it-int4.task` (529 MB). | Modelo de 1B no formato legado MediaPipe `.task` excede o orçamento do LMK ao somar pesos + KV Cache + buffers. |
| **Timeout (~6s) e Fallback Silencioso** | Motor caiu para `Motor: ASAG Determinístico (Timeout Fallback)`. | Timeout agressivo de *prefill* em CPU móvel lenta combinado a modelo superdimensionado. |
| **Falso Positivo Pedagógico (Daniel 2)** | Para a resposta `"Babilônia Grécia médio persa e Roma"` (ordem histórica invertida e sem metais), o sistema deu nota **`5.0 / 10.0`**, marcou `✅ Acertos: Cabeça de Ouro = Império Babilônico, Sucessão dos Impérios (Prata, Bronze e Ferro)` e gerou texto robótico em minúsculas. | *Keyword matching* ingênuo sem verificação relacional/cronológica nem inferência semântica real. |
| **Baixa Compreensão Sub-500M Monolítico** | Mesmo com prompts curtos e o trecho bíblico injetado diretamente no contexto, modelos *sub-500M* geraram respostas imprecisas em português. | Modelos *decoder-only* pequenos têm atenção causal unidirecional e baixa memória de trabalho para ler, raciocinar e redigir simultaneamente. |

### 2.3. Por que Fine-Tuning Isolado Não Salva o Modelo Monolítico
Experimentos e análise teórica confirmaram que o *fine-tuning* (LoRA) em modelos de `270M–350M` aumenta a acurácia em **tarefas estreitas e padronizadas** (ex.: obedecer formato JSON ou verbalizar fatos já mastigados via *Knowledge Distillation*), mas **não amplia a memória de trabalho nem a capacidade de raciocínio multi-hop ou leitura crítica** em textos longos. Ademais, modelos como o **Gemma 4 E2B** (`2,3B` efetivos / `5,1B` totais por tabelas *Per-Layer Embeddings* e encoders multimodais; `2,58 GB` em disco e `1,4–1,7 GB` de RAM) são fisicamente inviáveis para aparelhos de entrada.

---

## 3. A Solução: Arquitetura Compound AI Neuro-Simbólica

A nova arquitetura aplica a separação clássica de Sistemas de Geração de Linguagem Natural (Reiter & Dale, 2000) em dois estágios sequenciais orquestrados por software determinístico:

```mermaid
flowchart TD
    U["Resposta do Aluno ou Pergunta no Chat"] --> S0["Normalizacao + Escopo de Subgrafo por Componente Conexo"]
    S0 -->|"Fluxo ASAG - Tier 1 Validado"| NLI["Estagio 1A: mDeBERTa-v3 Selective INT8 384 MB - ORT 4 intra / 1 inter + Short-Circuit 2 passos"]
    S0 -->|"Fluxo Chat ou Ordem"| KG["Estagio 1B: Grafo SQLite 87 nos / 135 arestas + SUCEDIDO_POR + Narracao Reversa"]
    NLI --> PLAN["FactualPlan Verificado + Nota Deterministica 0-10"]
    KG --> PLAN
    PLAN -->|"Tier 1 ASAG Padrao"| S2["Estagio 2 Opcao C: NLG Estruturado Deterministico < 2 ms, 0 MB extra, 0% alucinacao"]
    S2 --> OUT["Micro-Feedback Formativo + Caixa de Vidro Raio-X: E/N/C, subgrafo, latencia, ONNX, RAM"]
    PLAN -.->|"Opcional: ChatMentor / Tier 2-3 / Futuro LoRA"| LLM["LiteRT-LM 0.20.0: Gemma 3 / LFM2.5 / Qwen3.5"]
```

### 3.1. Os 5 Pilares de Engenharia Aplicados
1. **Quantização Seletiva MatMul-only INT8 (Sem Colapso):** Em vez de usar quantizações comunitárias ingênuas (`MiniLMv2 INT8` de `102 MB` ou `mDeBERTa-v3` comunitário de `322 MB`, ambos reprovados por colapso empírico), o Tier 1 utiliza **`mDeBERTa-v3-base-xnli-multilingual-nli-2mil7`** exportado com **Quantização Seletiva MatMul-only INT8 (`384 MB` / `383,9 MB`)** via `tools/export_mdeberta_selective_int8.py`, mantendo `/pooler`, `/classifier` e as 12 projeções FFN `output/dense/MatMul` em `FP32`. Como perfil alternativo ultra-leve (`~0,7s` warm, menor capacidade em paráfrases), mantém-se `MiniLMv2-L6 FP16` (`204,2 MB`). Embeddings `EmbeddingGemma 2` truncados por *Matryoshka Representation Learning* (`MRL 768d → 128d`) em `int8` e runtimes `.litertlm` via **Google LiteRT-LM 0.20.0** ficam reservados para o `ChatMentor`, Tier 2–3 ou futura destilação LoRA (formato legado `.task` / `tasks-genai` removido).
2. **RAG Híbrido + Grafo com Escopo de Domínio (`conhecimento.db`):** Combinação de busca lexical exata (`SQLite FTS5` com `BM25`) + varredura vetorial `int8` em Kotlin (`< 40 ms` sem NDK/`sqlite-vec`) fundidas por **Reciprocal Rank Fusion (RRF, `k = 60`)**, somada a um **Grafo de Conhecimento** (`87` nós / `135` arestas, incluindo o micro-mundo de `9` nós da Parábola do Semeador em `Mateus 13:3-23`) com **escopo de subgrafo por componente conexo da questão** para impedir vazamento semântico entre livros/temas.
3. **NLI Bidirecional por Proposições Atômicas + *AlgoV2* + *Short-Circuit*:** Cross-Encoder bidirecional `[CLS] Resposta_Aluno [SEP] P_i [SEP]` com correções do *AlgoV2* (eliminação do veto falso em negações bíblicas válidas, checagem lexical na cláusula específica, segmentação resiliente a texto sem pontuação) e **Short-Circuit em 2 passos** para reduzir chamadas ONNX em respostas óbvias/inválidas.
4. **Realização de Superfície Determinística (Opção C) no Tier 1 ASAG:** O Estágio 2 no Tier 1 gera o feedback exclusivamente via **Templates Dinâmicos Estruturados sobre `FactualPlan`** (`< 2 ms`, `0 MB` extra, `0%` de alucinação factual), após testes no Moto G30 reprovarem `LFM2.5-350M_int4` (`13–15s`, vazamento de prompt e alucinação histórica). `LiteRT-LM` (`Gemma 3`, `LFM2.5`, `Qwen3.5`) permanece opcional/reservado para `ChatMentor`, Tier 2–3 ou futura destilação LoRA.
5. **Observabilidade Caixa de Vidro (`🔬 Raio-X`) & Desacoplamento (`BibleAiProvider`):** O app expõe telemetria ao vivo `(E/N/C)`, subgrafo acionado, latência, chamadas ONNX e RAM em tempo real, mantendo UI, SQLite e gamificação locais com alternância limpa entre `LocalAiProvider` e `RemoteAiProvider`.

---

## 4. Estágio 1: Raciocínio Simbólico, Grafo e Cross-Encoder NLI

### 4.1. Cross-Encoder NLI via ONNX Runtime Mobile (Benchmark Real no Moto G30)
Modelos *encoder-only* bidirecionais comparam todos os tokens da resposta do aluno contra todos os tokens de cada proposição de referência simultaneamente, superando largamente *decoders* de 270M–350M na detecção de paráfrases e contradições.

**Descoberta Empírica Crítica — Colapso de Quantizações Comunitárias vs. Quantização Seletiva Própria:**
Testes comparativos e auditoria de estresse adversarial (32 casos cegos contínuos no silício real do Moto G30, Snapdragon 662, `3,64 GB` RAM) comprovaram que modelos `INT8` genéricos/comunitários sofrem **colapso de quantização severo** e não devem ser usados:
- **`MiniLMv2` `onnx/model_int8.onnx` (`102,4 MB`) — Reprovado (Colapso de Quantização):** A quantização simétrica agressiva aplicada a todas as camadas colapsou os logits do modelo, produzindo `E = 0.39` em *entailment* trivial e `C = 0.32` (ruído uniforme) em contradições claras.
- **`mDeBERTa-v3` `model_quantized.onnx` comunitário (`322,7 MB`) — Reprovado (Colapso de Quantização):** Sofreu colapso total na bateria adversarial (`MAE 4.062`, **`0,00 / 10`** em Paráfrases Radicais e **`0,00 / 10`** em Português de Celular), devido à saturação de acumulador `MatMulInteger` sem `reduce_range=True` e *outliers* extremos nas 12 projeções down-FFN (`output/dense/MatMul`).
- **`mDeBERTa-v3` Quantização Seletiva MatMul-only INT8 (`384 MB` / `383,9 MB`) — Aprovado em Produção (Tier 1 Padrão):** Exportado via `tools/export_mdeberta_selective_int8.py` (`quant_pre_process` + `quantize_dynamic(op_types=['MatMul', 'Gather'], weight_type=QInt8, reduce_range=True, per_channel=True)`), mantendo `/pooler/dense/Gemm`, `/classifier/Gemm` e as 12 projeções FFN `output/dense/MatMul` em `FP32`. Rodando no **ONNX Runtime Mobile** (`4` threads intra-op, `1` thread inter-op, *pre-warming* silencioso `~9,7s`, *Short-Circuit* em 2 passos), atingiu no Moto G30 real **`MAE 1.550`** (-40,5% de erro vs baseline), **`20/32 (62,5%)`** na faixa esperada, **`0/11 (0,0%)` falsos positivos críticos**, **`4,24 / 10`** em Paráfrases Radicais (salto de 17,7×) e **`5,62 / 10`** em Português de Celular, com **platô plano de `~595–620 MB` PSS** (`578,2 → 620,8 MB` em 32 execuções contínuas, zero *memory leak*).
- **`MiniLMv2-L6` `onnx/model_fp16.onnx` (`204,2 MB`) — Opção Ultra-Rápida (`~0,7s`):** Mantido como alternativa ultraleve de baixa latência (`0,70 s` mediana / `0,76 s` média warm no Moto G30, `~456 MB` PSS), porém com teto semântico inferior em paráfrases sem overlap lexical (`MAE 2.606` baseline Moto G30; `MAE 2.381` / `radAvg 0.48` com *AlgoV2*).

| Perfil NLI ONNX | Critério / Uso | Modelo e Precisão | Tamanho em Disco | Resultado Validado (32 Casos Cegos) |
| :--- | :--- | :--- | :--- | :--- |
| **Tier 1 Padrão (Validado Moto G30)** | `≤ 4 GB RAM` (equilíbrio acurácia/RAM) | `mDeBERTa-v3-base-xnli-multilingual-nli-2mil7` (**Selective MatMul-only INT8** + *AlgoV2* + *Short-Circuit*) | **384 MB** (`383,9 MB`) | **`MAE 1.550`**, **`0/11` Crit FP**, `4,24` radAvg, `5,62` mobAvg, PSS **`~595–620 MB`** |
| **Tier 1 Ultra-Rápido (Opcional)** | Dispositivos limitados buscando `< 1s` warm | `multilingual-MiniLMv2-L6-mnli-xnli-ONNX` (`FP16`) | **204,2 MB** (+ 16 MB tok.) | `~0,7s` warm no G30, PSS `~456 MB`, `0/11` Crit FP, menor capacidade em paráfrases (`MAE 2.38–2.61`) |
| **Tier 2 / 3 (Máxima Precisão FP16)** | `6–8+ GB RAM` | `mDeBERTa-v3-base-xnli-multilingual-nli-2mil7` (`model_fp16_clean.onnx`) | **533 MB** | `MAE 1.547`, `4,74` radAvg, `6,25` mobAvg em x86 (nota: `onnx/model_fp16.onnx` upstream requer reconversão com `keep_io_types=True`) |
| **Reprovados (Colapso Empírico)** | **Não usar** | `MiniLMv2 INT8` (`102 MB`) / `mDeBERTa-v3` comunitário (`322 MB`) | `102,4 MB` / `322,7 MB` | Colapso de logits (`E=0.39/C=0.32` no MiniLM; `MAE 4.062` e `0,00` em paráfrases no mDeBERTa comunitário) |

> [!IMPORTANT]
> **Mapeamento Dinâmico (`id2label` e `tokenizer.json`):** Tanto `MoritzLaurer/multilingual-MiniLMv2-L6-mnli-xnli` quanto `MoritzLaurer/mDeBERTa-v3-base-xnli-multilingual-nli-2mil7` definem em `config.json` o mapeamento **`{'0': 'entailment', '1': 'neutral', '2': 'contradiction'}`**. Além disso, o `SentencePieceUnigramTokenizer.kt` lê dinamicamente os IDs especiais e o separador de par do `tokenizer.json` para suportar nativamente tanto XLM-R/MiniLMv2 (`<s> A </s></s> B </s>`) quanto `mDeBERTa-v3` (`[CLS]=1, [SEP]=2, [PAD]=0, [UNK]=3`, par `[CLS] A [SEP] B [SEP]`).

### 4.2. Decomposição em Proposições Atômicas (`∑ w_i = 10`), *AlgoV2* e *Short-Circuit*
Cada questão discursiva é modelada no banco com **3 a 5 proposições atômicas verificáveis** `{(P_i, w_i)}` cuja soma dos pesos é exatamente `10`:

$$
\sum_{i=1}^{k} w_i = 10, \quad k \in [3, 5]
$$

Para o caso clássico de **Daniel 2**:
- `P1 (w=2.5)`: *"A cabeça de ouro representa o Império Babilônico."*
- `P2 (w=2.5)`: *"O peito e os braços de prata representam a Medo-Pérsia, que sucedeu a Babilônia."*
- `P3 (w=2.5)`: *"O ventre e as coxas de bronze representam a Grécia, que sucedeu a Medo-Pérsia."*
- `P4 (w=2.5)`: *"As pernas de ferro representam Roma, e os pés de ferro e barro os reinos divididos antes do reino eterno (pedra)."*

A avaliação aplica o pipeline **AlgoV2 + Short-Circuit em 2 passos**:
1. **Segmentação Resiliente:** divisão por cláusulas (*clause-level splitting*) com quebra adaptativa por conjunções/janelas deslizantes em texto corrido sem pontuação ("português de celular").
2. **Checagem de Contradição Localizada e Respeito a Negações Válidas:** `hasTopicOverlap(clause, prop)` é verificado **na cláusula específica** que gerou contradição (eliminando penalidades fantasmas cross-clause) e a janela lexical de negação não sobrescreve *entailment* NLI válido em proposições afirmativas que contêm negação (*"pedra cortada sem mãos"*, *"não se unem"*).
3. **Short-Circuit em 2 Passos:** reduz chamadas ONNX desnecessárias ao detectar rapidamente respostas vazias, *prompt injection* ou consenso conclusivo nas primeiras passagens, preservando `0/11` falsos positivos críticos.

### 4.3. Grafo de Conhecimento, Escopo por Componente Conexo e Narração Reversa
Para garantir robustez contra inversões de ordem e evitar contaminação temática entre livros bíblicos, o Estágio 1 combina o **Grafo SQLite (`conhecimento.db`, `87` nós / `135` arestas — incluindo o micro-mundo de `9` nós da Parábola do Semeador em `Mateus 13:3-23`)** com regras simbólicas determinísticas:

1. **Escopo de Subgrafo por Componente Conexo da Questão:** Antes de navegar ou pontuar âncoras, o motor restringe a busca ao componente conexo pertencente à questão ativa, impedindo vazamento semântico entre livros/temas distintos (ex.: termos de Apocalipse ou Parábolas não interferem em Daniel 2).
2. **Navegação em Runtime (`< 30 ms` em CPU):**
   - **Personalized PageRank (PPR):** propaga relevância a partir dos nós âncora da consulta (`α ∈ [0.75, 0.85]`, `15–25` iterações) para gerar `graphBridges` e apoiar pontes conceituais *multi-hop* no Chat Bíblico (ex.: *Pedra de Daniel 2 → Pedra Angular → Cristo*).
   - **BFS de Caminhos Curtos:** valida se existe conexão real até `max_saltos = 3`, bloqueando invenções quando não há ligação textual.
   - **Verificador Cronológico `SUCEDIDO_POR` com Narração Reversa Explícita + Desambiguação NLI:** extrai a sequência de entidades mencionadas (ex.: `Purificacao_Santuario_1844`, corrigido em `TheologicalRubrics.kt`) e consulta as arestas `SUCEDIDO_POR`. Se a ordem textual divergir da cadeia histórica, o verificador checa marcadores explícitos de narração reversa (ex.: *"depois de X, mas antes veio Y"* / *"após"* / *"antes de"*) apoiados por **desambiguação NLI**, penalizando apenas inversões factuais reais e preservando construções gramaticais válidas em ordem inversa.

---

## 5. Estágio 2: Realização de Superfície — Opção C Determinística no Tier 1 (e Papel Opcional do `LiteRT-LM`)

No Estágio 2, o realizador atua **exclusivamente como conversor *Data-to-Text*** sobre o `FactualPlan` fechado emitido pelo Estágio 1 (`nota`, `acertos`, `erros_factuais`, `omissões`, `referência_bíblica`, `graphBridges`).

### 5.1. Veredito Empírico no Moto G30: Por Que o ASAG Tier 1 Usa **Opção C** (e Não LLM Generativo)
Em teste instrumentado no silício real do Moto G30 (`Stage2SurfaceBattleTest.kt`), comparamos a geração via mini-LLM (`LFM2.5-350M_int4.litertlm`, `236 MB`, `maxOutputToken = 48`, `enable_thinking = false`), `Gemma 3 270M` (artefato *gated*/HTTP 401 no HF sem token configurado, **não** utilizado como gerador ativo padrão no Tier 1) e a **Opção C (Templates Dinâmicos Estruturados sobre `FactualPlan`)**:

| Caso (`Stage2SurfaceBattleTest` — Moto G30 Real) | Latência `LFM2.5-350M_int4` | Saída Verbatim do Mini-LLM no Silício | Opção C (`SurfaceRealizerEngine` sobre `FactualPlan`) |
| :--- | :---: | :--- | :--- |
| `CASE_OK_10` (10/10, Daniel 2) | **14,4 s** (`5.173 + 9.234 ms`) | `"Daniel 2 nos acertou o ouro, prata ou bronze, elogiamos com admiração."` | **< 2 ms**, `0 MB` extra, português natural impecável |
| `CASE_PARTIAL_75` (7.5/10, faltou pés) | **13,4 s** (`4.671 + 8.737 ms`) | `"A acertagem... Dê feedback encorajador: a acertagem foi sólida"` (**neologismo + vazamento de prompt**) | **< 2 ms**, cita exatamente acertos e omissões |
| `CASE_ERR_0` (0/10, inverteu Grécia/Medo-Pérsia) | **14,8 s** (`4.734 + 10.113 ms`) | `"A ordem histórica era Grécia antes de Medo-Pérsia. A corria de Grécia até o Egito."` (**alucinação factual perigosa + vazamento de prompt**) | **< 2 ms**, **0% alucinação**, tom firme em `nota 0` / *prompt injection* |

> [!IMPORTANT]
> **Decisão Definitiva do Estágio 2 no Tier 1 ASAG:** `LFM2.5-350M_int4` e geração *Best-of-N* por LLM **não são usados** no feedback discursivo do Tier 1 (tomavam **13–15s**, vazavam instruções do prompt e alucinavam fatos históricos). O Tier 1 ASAG utiliza exclusivamente a **Opção C: Templates Dinâmicos Estruturados sobre `FactualPlan`** (`< 2 ms`, `0 MB` de RAM extra, **0% de alucinação**, com correção de tom para nunca elogiar `nonAnswer`, `promptInjection` ou `nota 0`).

### 5.2. Papel Opcional/Reservado do `LiteRT-LM 0.20.0` (`LFM2.5` / `Gemma 3` / `Qwen3.5`)
O projeto substituiu o legado MediaPipe `.task` (`tasks-genai` removido do Gradle) pelo runtime **Google LiteRT-LM 0.20.0 (`.litertlm`)**, mantendo esses modelos exclusivamente **opcionais/reservados** para:
1. **`ChatMentor` (RAG Conversacional):** onde o usuário solicita explicação livre ancorada em `passagens` e `grafo_nos` (nunca para decidir notas ASAG).
2. **Dispositivos Tier 2 / 3 (`6–8+ GB RAM`):** modelos maiores como `Qwen3.5-0.8B_int8.litertlm` (`920,0 MiB`) e `LFM3-1.7B_mixed_int4_ekv2048.litertlm` (`1,37 GiB`), que possuem fluência em português superior à faixa 270M–350M.
3. **Futura Destilação LoRA:** treinamento *Distilling Step-by-Step* sobre pares `(FactualPlan → micro_feedback)` caso se deseje habilitar realização neural auditada por NLI (*Best-of-N* com risco `≤ 0.45`) em hardware superior.

*(Diretrizes mantidas em `LiteRtLmProvider.kt` quando ativado no `ChatMentor` ou Tier 2–3: engine fresco por sessão para evitar vazamento de estado recorrente/convolucional, `ThinkingConfig(enableThinking = false)`, `libvndksupport.so` opcional no `AndroidManifest.xml`, e degradação automática para a Opção C.)*

---

## 6. Guardião de RAM (`NeuroSymbolicMemoryManager`) e Orçamento Validado no Moto G30

Os testes contínuos no Moto G30 (`3,64 GB` RAM) validaram que os motores neurais não precisam coexistir na memória nativa e que o núcleo ASAG Tier 1 estabiliza sem *OOM* nem *memory leak*.

### 6.1. Fluxo Validado Tier 1 (ASAG) vs. Swap via `Mutex` (`ChatMentor` Opcional)
Um singleton `NeuroSymbolicMemoryManager` (Kotlin Coroutines `Mutex`) garante exclusão mútua quando módulos opcionais do `ChatMentor` estão ativos (`EMBEDDER` / `MINI_LLM`):

```
[Estado Inicial / Pre-Warming Silencioso (~9,7s): NLI_ENCODER residente no ASAG Tier 1]
   │
   ├─► Fluxo Corretor ASAG (Tier 1 Padrão — Validado no Moto G30):
   │     1. Grafo/SQLite (`conhecimento.db`: 87 nós, 135 arestas) + Escopo por Componente Conexo
   │     2. runWith(NLI_ENCODER) -> mDeBERTa-v3 Selective INT8 (384 MB, ORT 4 intra / 1 inter)
   │        -> AlgoV2 + Short-Circuit em 2 passos -> FactualPlan + Nota (MAE 1.550, 0/11 Crit FP)
   │     3. Estágio 2 Opção C -> Templates Dinâmicos Estruturados sobre FactualPlan (< 2 ms, 0 MB extra)
   │     4. Caixa de Vidro (`🔬 Raio-X`) -> Telemetria (E/N/C), subgrafo, latência, chamadas ONNX e RAM
   │     [Platô PSS no Moto G30: ~595–620 MB (578,2 → 620,8 MB em 32 casos seguidos, 0 memory leak)]
   │
   └─► Fluxo ChatMentor (Opcional — RAG + LiteRT-LM via Mutex):
         1. runWith(EMBEDDER) -> Carrega EmbeddingGemma 2 (~191 MB) -> Vetoriza pergunta -> close()
         2. Busca Híbrida (FTS5 + vetores int8 + RRF) + Grafo PPR/BFS (< 70 ms CPU)
         3. Guardrail de Escopo: se fora do domínio, responde redirecionamento sem acordar LLM
         4. runWith(MINI_LLM) -> Carrega modelo .litertlm opcional (engine fresco) -> Verbaliza fatos do grafo
```

### 6.2. Orçamento de Disco, Manifesto e Roteamento por Hardware
- **Orçamento Real do Núcleo ASAG Tier 1 Validado (`~475 MB` em disco — abaixo de `0,5 GB`):**
  - `nli_mdeberta_selective_int8.onnx` (**`384 MB`** / `383,9 MB`) + `tokenizer.json` (`~16 MB`) = `~400 MB` *(ou `204,2 MB` + `16 MB` na opção ultra-rápida `MiniLMv2 FP16`)*
  - `conhecimento.db` (SQLite FTS5 + Grafo com **87 nós, 135 arestas**, incluindo o micro-mundo de 9 nós de `Mateus 13:3-23`) = **`~88–100 KB`**
  - App + Runtime ONNX Runtime Mobile (`4` intra-op / `1` inter-op) = `~60–75 MB`
  - **Total do núcleo ASAG Tier 1:** **`~460–475 MB`** (subindo para `~700 MB` apenas se o usuário baixar opcionalmente `LFM2.5-350M_int4.litertlm` de `236,3 MiB` para o `ChatMentor`; Tier 2 com `Qwen3.5-0.8B_int8.litertlm` totaliza `~1,4 GB`; Tier 3 com `LFM3-1.7B` totaliza `~1,9 GB`).
- **Configurações Obrigatórias Android:**
  - `android:largeHeap="true"` e declaração opcional de `libvndksupport.so` no `AndroidManifest.xml`.
  - Remoção definitiva da dependência legada `tasks-genai` do Gradle, mantendo ONNX Runtime Mobile como motor ASAG principal e `LiteRT-LM 0.20.0` opcional.
  - Detecção automática via `ActivityManager.MemoryInfo` para *Tiered On-Device Delivery*.
  - **Desenvolvimento ágil:** Modelos não devem ser empacotados em `assets/` do APK; usar `adb push` para `getExternalFilesDir(null)/models/` durante desenvolvimento e download sob demanda na primeira abertura em produção.

---

## 7. Auditoria de Produto, Caixa de Vidro (`🔬 Raio-X`) e UI/UX (`720×1600`)

A auditoria sobre o dump `verbum_ui.xml` estabeleceu quatro frentes de produto em Jetpack Compose, complementadas pela camada de explicabilidade **Caixa de Vidro (`🔬 Raio-X`)**:

1. **Caixa de Vidro (`🔬 Raio-X`) em Tempo Real no App:**
   - Painel inspecionável na tela de correção exibindo a telemetria completa de cada avaliação: probabilidades **`(E/N/C)`** por proposição/cláusula, **subgrafo acionado** (nós e arestas do componente conexo da questão), **latência** por etapa, **número de chamadas ONNX** (evidenciando o *Short-Circuit* em 2 passos) e **uso de RAM (PSS)** em tempo real.
2. **Isolamento de Controles Técnicos em `Perfil`:**
   - Remover da tela principal do `Mentor IA` os botões e textos de debug (`📂 Importar .task`, `⬇️ Baixar Gemma 270M`, `gemma3-1b-it-int4.task (529 MB)`, `Timeout Fallback`).
   - Consolidar diagnósticos de motor, seleção de perfil NLI (`mDeBERTa-v3 Selective INT8` vs `MiniLMv2 FP16`), download e importação manual de modelos em **`Perfil → Configurações de IA Local`**.
3. **Separação Limpa de Fluxos (`Trilha` vs. `Mentor IA`):**
   - Mover o **`🎯 Desafio Discursivo`** para fora do chat, integrando-o à aba **`Trilha`** como tela dedicada de lição estilo Duolingo: barra de progresso superior, enunciado da questão, campo de resposta aberto e **Bottom Sheet animado** exibindo nota `0–10` com cor dinâmica, micro-feedback natural da Opção C (2–3 frases), referência bíblica clicável, acesso ao **`🔬 Raio-X`** e botão `"Continuar"`.
   - Manter o **`Mentor IA`** focado em chat bíblico ancorado no SQLite/Grafo com citações clicáveis e sugestões dinâmicas.
   - Persistir toda a gamificação (`XP`, `streak`, `vidas`, `tentativas`) em **Room/SQLite**, eliminando valores hardcoded (`🔥 7`, `💎 450`, `⭐ 1250`, `❤️ 5`).
4. **Correção de Bugs Objetivos de Layout em `720×1600` e Acessibilidade:**
   - **Sobreposição no cabeçalho:** eliminar o posicionamento/offset que colocava o elemento `[77,209][149,278]` sobre o avatar (`[21,193][92,264]`), título (`[107,195][419,228]`) e subtítulo (`[126,228][544,261]`), usando `Row`/`Column` limpos com espaçamento explícito.
   - **Overflow de chips (`+16 px`):** ajustar `padding`, `wrapContentHeight()` e `FlowRow`/altura intrínseca nos balões para que os chips `📖 Daniel 2:31-45` nunca extravasem os containers pai (`691→707` e `1258→1274`).
   - **Fileira superior de ações:** adicionar `Modifier.horizontalScroll(rememberScrollState())` na barra de ações/chips (`x=24..672`) para evitar corte horizontal em telas estreitas ou fontes ampliadas.
   - **Testabilidade e Acessibilidade:** adicionar `Modifier.testTag(...)` e `contentDescription` semânticos em todos os botões, abas, campos de texto, chips de citação e cartões do Bottom Sheet para viabilizar testes instrumentados (Compose UI Tests / UIAutomator) e leitores de tela.

---

## 8. Referências Fundamentais

- **Zaharia, M. et al. (2024).** *The Shift from Models to Compound AI Systems.* BAIR, UC Berkeley.
- **Gutiérrez, B. J. et al. (2024).** *HippoRAG: Neurobiologically Inspired Long-Term Memory for Large Language Models.* NeurIPS 2024.
- **He, P., Gao, J., & Chen, W. (2023).** *DeBERTaV3: Improving DeBERTa using ELECTRA-Style Pre-Training with Gradient-Disentangled Embedding Sharing.* ICLR 2023.
- **Hsieh, C.-Y. et al. (2023).** *Distilling Step-by-Step! Outperforming Larger Language Models with Less Training Data and Smaller Model Sizes.* ACL 2023 Findings.
- **Snell, C. et al. (2024).** *Scaling LLM Test-Time Compute Optimally can be More Effective than Scaling Model Parameters.* arXiv:2408.03314.
- **Haveliwala, T. H. (2002).** *Topic-Sensitive PageRank.* WWW 2002, ACM.
- **Reiter, E., & Dale, R. (2000).** *Building Natural Language Generation Systems.* Cambridge University Press.
