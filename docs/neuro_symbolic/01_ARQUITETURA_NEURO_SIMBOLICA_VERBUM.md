# Arquitetura Neuro-Simbólica do Verbum (`org.verbum.app`)

**Documento de Referência Técnica Consolidada**  
**Escopo:** Evolução arquitetural do Verbum — da falha do modelo generativo monolítico *sub-500M* à arquitetura híbrida *Compound AI Neuro-Simbólica* para dispositivos móveis populares (Android 4 GB RAM, pacote `< 1 GB`, pico de RAM `< 600 MB`).  
**Status:** Especificação oficial consolidada a partir dos registros de engenharia, auditoria do APK (`verbum_ui.xml`), testes empíricos em dispositivo real e manifesto tecnológico.

---

## 1. Resumo Executivo e Problema Central

O projeto **Verbum (`org.verbum.app`)** foi concebido como uma plataforma gamificada de estudo bíblico (estilo Duolingo) operando em duas frentes de inteligência artificial sobre uma base fechada de ~31 mil versículos (~4 MB em texto puro):

1. **Corretor Discursivo (ASAG — *Automated Short Answer Grading*):** avaliar respostas abertas em português com nota de `0` a `10` e gerar um micro-feedback formativo de **2 a 3 frases** (máximo de 4 linhas).
2. **Mentor Conversacional 100% Bíblico:** responder dúvidas exclusivamente ancoradas nas Escrituras recuperadas via RAG, recusando temas fora do domínio.

Na primeira iteração, adotou-se uma **arquitetura monolítica** tentando delegar todas as funções cognitivas (memória factual, compreensão de leitura, checagem cronológica, cálculo de nota e redação em português) a um único LLM embarcado pequeno. Os testes empíricos em smartphone Android de entrada (`720×1600`, ~4 GB de RAM) comprovaram o colapso dessa abordagem por limitações físicas de memória e atenção causal.

A solução definitiva adota o paradigma **Compound AI Systems** (Zaharia et al., BAIR 2024) combinado à **IA Neuro-Simbólica**: separa-se o **Planejamento de Conteúdo e Verificação** (delegado a Cross-Encoders NLI bidirecionais em ONNX Runtime Mobile, Banco Híbrido SQLite e Grafo de Conhecimento com Personalized PageRank) da **Realização de Superfície** (executada via **Google LiteRT-LM 0.20.0** `.litertlm` — catálogo Tiered 2026 liderado por `LFM2.5-350M_int4.litertlm` no Tier 1 — com verificação *Test-Time Compute Best-of-N* e degradação segura para templates naturais).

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
    U["Resposta do Aluno ou Pergunta no Chat"] --> S0["Normalizacao e Busca Hibrida SQLite FTS5 + Matryoshka int8 + RRF"]
    S0 -->|"Fluxo ASAG - Corretor"| NLI["Estagio 1A: Cross-Encoder NLI FP16/INT8 via ONNX Runtime Mobile"]
    S0 -->|"Fluxo Chat ou Ordem"| KG["Estagio 1B: Grafo de Conhecimento SQLite + PPR / BFS / SUCEDIDO_POR"]
    NLI --> PLAN["Plano Factual Verificado + Nota Deterministica 0-10"]
    KG --> PLAN
    PLAN -->|"Swap Sequencial via Mutex"| S2["Estagio 2: Realizacao de Superficie LiteRT-LM 0.20.0 - max 2 a 3 frases"]
    S2 -->|"Best-of-N: 2 a 3 rascunhos"| VER["Verificador NLI contra Plano Factual"]
    VER -->|"Contradicao <= 0.45"| OUT["Micro-Feedback Natural Validado"]
    VER -->|"Todos reprovados"| FB["Degradacao Segura: Template Deterministico Limpo"]
```

### 3.1. Os 5 Pilares de Engenharia Aplicados
1. **Quantização e Precisão Seletiva:** Cross-Encoder NLI em `FP16` no Tier 1 (`204,2 MB` via ONNX Runtime Mobile, evitando o colapso de quantização `INT8` comunitária), embeddings `EmbeddingGemma 2` truncados por *Matryoshka Representation Learning* (`MRL 768d → 128d`) quantizados em `int8`, e realizadores de superfície modernos em `.litertlm` via **Google LiteRT-LM 0.20.0** (`LFM2.5-350M_int4.litertlm`, `236,3 MiB` no Tier 1), substituindo integralmente o formato legado MediaPipe `.task` (`tasks-genai` removido do Gradle).
2. **RAG Híbrido + Grafo em Arquivo Único (`conhecimento.db`):** Combinação de busca lexical exata (`SQLite FTS5` com `BM25`) + varredura vetorial `int8` em Kotlin (`< 40 ms` sem NDK/`sqlite-vec`) fundidas por **Reciprocal Rank Fusion (RRF, `k = 60`)**, somada a um **Grafo de Conhecimento** inspirado no **HippoRAG** (Gutiérrez et al., 2024).
3. **NLI Bidirecional por Proposições Atômicas:** Substituição do *LLM-as-a-Judge* por Cross-Encoders bidirecionais que leem simultaneamente `[CLS] Resposta_Aluno [SEP] P_i [SEP]`.
4. **Realização de Superfície Restrita + Test-Time Compute (`Best-of-N`):** O mini-LLM não decide a nota nem busca fatos na memória paramétrica; apenas verbaliza o plano factual em 2–3 frases, sendo auditado em tempo de inferência pelo NLI.
5. **Desacoplamento via Padrão Strategy (`BibleAiProvider`):** O app mantém UI, SQLite FTS5, Room e gamificação 100% locais, permitindo alternar de forma transparente entre `LocalAiProvider` (motor Neuro-Simbólico on-device) e `RemoteAiProvider` (servidor universitário ou API em nuvem).

---

## 4. Estágio 1: Raciocínio Simbólico, Grafo e Cross-Encoder NLI

### 4.1. Cross-Encoder NLI via ONNX Runtime Mobile (Benchmark Real: `FP16` vs. `INT8`)
Modelos *encoder-only* bidirecionais comparam todos os tokens da resposta do aluno contra todos os tokens de cada proposição de referência simultaneamente, superando largamente *decoders* de 270M–350M na detecção de paráfrases e contradições.

**Descoberta Empírica Crítica (`onnx-community/multilingual-MiniLMv2-L6-mnli-xnli-ONNX`):**
- **`onnx/model_int8.onnx` (`102,4 MB`) — Reprovado (Colapso de Quantização):** A quantização simétrica agressiva (`reduce_range=true`) aplicada a todas as camadas colapsou os logits do modelo, produzindo `E = 0.39` em *entailment* trivial e `C = 0.32` (ruído uniforme) em contradições claras.
- **`onnx/model_fp16.onnx` (`204,2 MB`) — Aprovado em Produção (Tier 1):** Reproduziu a saída FP32 com precisão até a 4ª casa decimal (`0.9405`, `0.9796`, `0.9923`), executando em **`6,30 ms/par`** na CPU (`~212 ms` por resposta completa). Combinado à divisão por cláusulas (*clause-level splitting*) e limiares calibrados (`entail_threshold = 0.68..0.70`, `contradiction_veto = 0.50`, `contradiction_threshold = 0.60`), atingiu **0/7 falsos positivos** em todas as contradições/não-respostas e **100% de acerto nos 6 casos de teste de Daniel 2**.

| Tier de Hardware | Critério de RAM | Modelo NLI ONNX | Tamanho em Disco | Papel no Estágio 1 e Verificação |
| :--- | :--- | :--- | :--- | :--- |
| **Tier 1 (Entrada)** | `≤ 4 GB RAM` | `multilingual-MiniLMv2-L6-mnli-xnli-ONNX` (`onnx/model_fp16.onnx` + `tokenizer.json`) | **204,2 MB** (+ 16 MB tok.) | Inferência NLI fiel ao FP32 (`6,30 ms/par`, `~212 ms/resposta`) para proposições por cláusulas e *Best-of-N*. |
| **Tier 2 / 3 (Interm./Moderno)** | `6 GB` / `8+ GB RAM` | `mDeBERTa-v3-base-xnli-multilingual-nli-2mil7-ONNX` (`INT8` / `FP16`) | **322 MB** (INT8) | Máxima acurácia multilíngue em nuances semânticas, negações e paráfrases complexas em português. |

> [!IMPORTANT]
> **Mapeamento Real de Rótulos (`id2label`):** Tanto `MoritzLaurer/multilingual-MiniLMv2-L6-mnli-xnli` quanto `MoritzLaurer/mDeBERTa-v3-base-xnli-multilingual-nli-2mil7` definem em seus arquivos `config.json` do HuggingFace o mapeamento **`{'0': 'entailment', '1': 'neutral', '2': 'contradiction'}`**. O código de produção **deve ler `id2label` dinamicamente** (nunca assumir índices fixos invertidos), evitando o bug crítico documentado no manual anterior.

### 4.2. Decomposição em Proposições Atômicas (`∑ w_i = 10`)
Cada questão discursiva é modelada no banco com **3 a 5 proposições atômicas verificáveis** `{(P_i, w_i)}` cuja soma dos pesos é exatamente `10`:

$$
\sum_{i=1}^{k} w_i = 10, \quad k \in [3, 5]
$$

Para o caso clássico de **Daniel 2**:
- `P1 (w=2.5)`: *"A cabeça de ouro representa o Império Babilônico."*
- `P2 (w=2.5)`: *"O peito e os braços de prata representam a Medo-Pérsia, que sucedeu a Babilônia."*
- `P3 (w=2.5)`: *"O ventre e as coxas de bronze representam a Grécia, que sucedeu a Medo-Pérsia."*
- `P4 (w=2.5)`: *"As pernas de ferro representam Roma, e os pés de ferro e barro os reinos divididos antes do reino eterno (pedra)."*

A avaliação aplica **divisão por cláusulas (*clause-level splitting*)** sobre a resposta do aluno e limiares empiricamente calibrados: `entail_threshold = 0.68..0.70` (crédito `+w_i`), `contradiction_veto = 0.50` (veto ao *entailment* caso alguma cláusula contradiga o fato) e `contradiction_threshold = 0.60` (penalidade explícita `-λ · w_i`), com nota final truncada em `[0.0, 10.0]`.

### 4.3. Verificação Cronológica e Relacional no Grafo de Conhecimento
Para garantir robustez absoluta contra inversões de ordem mesmo em respostas telegráficas sem conectivos explícitos (ex.: `"Babilônia Grécia médio persa e Roma"`), o Estágio 1 executa uma **verificação simbólica determinística sobre arestas `SUCEDIDO_POR`** no SQLite:

1. **Extração Offline (Build Time):** Um LLM professor processa o corpus em servidor universitário gerando triplas `(Entidade A) --[Relação]--> (Entidade B)` vinculadas ao `passagem_id` probatório.
2. **Navegação em Runtime (`< 30 ms` em CPU):**
   - **Personalized PageRank (PPR):** propaga relevância a partir dos nós âncora da consulta (`α ∈ [0.75, 0.85]`, `15–25` iterações) para descobrir pontes conceituais *multi-hop* no Chat Bíblico (ex.: *Pedra de Daniel 2 → Pedra Angular → Cristo*).
   - **BFS de Caminhos Curtos:** valida se existe conexão real até `max_saltos = 3`, bloqueando invenções quando não há ligação textual.
   - **Verificador Cronológico `SUCEDIDO_POR`:** extrai a sequência de entidades mencionadas na resposta do aluno (via tabela de aliases em `grafo_nos`), consulta as arestas `SUCEDIDO_POR` entre elas e verifica se a ordem textual viola a cadeia histórica (`Babilônia → Medo-Pérsia → Grécia → Roma`). Qualquer inversão dispara penalidade determinística imediata e registra o erro factual explícito para o Estágio 2.

---

## 5. Estágio 2: Realização de Superfície (`LiteRT-LM 0.20.0`) e Test-Time Compute

No Estágio 2, o modelo generativo atua **exclusivamente como realizador de superfície (*Data-to-Text*)**, recebendo o pacote factual fechado emitido pelo Estágio 1 (`nota`, `acertos`, `erros_factuais`, `omissões`, `referência_bíblica`). O projeto migrou definitivamente do formato legado MediaPipe `.task` (removendo `tasks-genai` do Gradle) para o runtime moderno **Google LiteRT-LM 0.20.0 (`.litertlm`)**.

### 5.1. Catálogo Tiered 2026 (`litert-community`) e Configuração de Runtime
Todos os artefatos abaixo são 100% públicos na organização `litert-community` (validados com `HTTP 200` via `curl -I`) e roteados automaticamente pela RAM do aparelho:

| Tier de Hardware | Critério de RAM | Modelo `.litertlm` (`LiteRT-LM 0.20.0`) | Tamanho Exato (Disco) | Pacote Total Estimado (c/ NLI + App + DB) | Observações Arquiteturais |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Tier 1 (Padrão)** | `≤ 4 GB RAM` | `LFM2.5-350M_int4.litertlm` | **247.808.000 bytes** (`236,3 MiB`) | **`~543 MB` totais** (c/ NLI FP16) | Arquitetura híbrida (KV Cache minúsculo); execução padrão em **CPU**. |
| **Tier 1 (Avançado)** | `≤ 4 GB RAM` (folga) | `LFM2.5-350M_int8.litertlm` | **403.472.384 bytes** (`384,8 MiB`) | `~692 MB` totais | Maior precisão de quantização mantendo baixa pressão de KV Cache. |
| **Tier 2** | `6 GB RAM` | `Qwen3.5-0.8B_int8.litertlm` | **964.657.152 bytes** (`920,0 MiB`) | `~1,26 GB` totais | Excelente fluência em português na faixa sub-1B. |
| **Tier 3** | `8+ GB RAM` | `LFM3-1.7B_mixed_int4_ekv2048.litertlm` | **1.441.620.928 bytes** (`1,37 GiB`) | `~1,74 GB` totais | Arquitetura tri-híbrida de alta capacidade para aparelhos modernos. |

**Diretrizes Obrigatórias de Execução (`LiteRtLmProvider.kt`):**
- **Engine Fresco por Avaliação:** Cada chamada em `LiteRtLmProvider.kt` instancia e encerra uma sessão limpa de engine, evitando **vazamento de estado recorrente/convolucional** típico de arquiteturas híbridas (`LFM2.5` / `LFM3` / `Qwen3.5`) entre avaliações distintas.
- **Modo Direto sem Raciocínio Oculto:** Configurado com `ThinkingConfig(enableThinking = false)` e `extraContext["enable_thinking"] = false` para impedir geração de tokens internos de pensamento antes do micro-feedback.
- **Chat Template Nativo e Restrição de Saída:** Prompts formatados via API nativa `Conversation` / `Message` do LiteRT-LM; micro-feedback restrito a **2 a 3 frases curtas (máximo de 4 linhas)** em português natural (estilo Duolingo), janela travada em `maxTokens = 1024`, temperatura baixa (`0.1–0.5`) e timeout por inatividade de token (`20 s`).
- **Infraestrutura Nativa Android:** Uso padrão de backend **CPU** no Tier 1 e declaração obrigatória da biblioteca nativa `libvndksupport.so` (`<uses-native-library android:name="libvndksupport.so" android:required="false" />`) no `AndroidManifest.xml`.
- **Especialização Opcional via Destilação (LoRA):** Um adaptador LoRA leve (`5–15 MB`) pode ser treinado via *Distilling Step-by-Step* (Unsloth/TRL em GPU T4) sobre `3.000–5.000` pares `(plano_factual → micro_feedback_2_3_frases)`, maximizando naturalidade sem alterar a lógica de correção.

### 5.2. Test-Time Compute: *Best-of-N* Verificado + Fallback Limpo
Em vez de escalar o tamanho do modelo, troca-se memória por verificação em tempo de inferência para saídas curtas (`30–50 tokens`):

1. O realizador ativo no `LiteRtLmProvider.kt` (ex.: `LFM2.5-350M_int4.litertlm` no Tier 1) gera **`N = 2` ou `3` rascunhos** candidatos com variação leve de temperatura (`[0.1, 0.3, 0.5]`), cada qual em sessão isolada sem vazamento de estado.
2. O **Cross-Encoder NLI** avalia cada rascunho contra a premissa factual verificada do Estágio 1, medindo `p(contradiction)` e `p(entailment)`.
3. Seleciona-se o rascunho de menor risco de contradição (`risco ≤ 0.45`).
4. **Degradação Segura (*Graceful Degradation*):** Se todos os candidatos excederem o limiar de risco ou falharem na validação estrutural, o sistema exibe um **template determinístico natural em português bem pontuado** (nunca strings minúsculas concatenadas nem mensagens de erro mascaradas como acerto). Em falhas reais de execução, a UI exibe ação explícita **"Tentar novamente"**.

---

## 6. Guardião de RAM (`NeuroSymbolicMemoryManager`) e Entrega por Camadas

Para garantir que o pico de memória nunca ultrapasse **`< 600 MB`** e evitar o *Low Memory Killer* em celulares de 4 GB, os motores neurais **nunca coexistem na memória nativa**.

### 6.1. Swap Sequencial Protegido por `Mutex`
Um singleton `NeuroSymbolicMemoryManager` (Kotlin Coroutines `Mutex`) impõe exclusão mútua estrita entre `ActiveEngine.NLI_ENCODER`, `ActiveEngine.EMBEDDER` (`EmbeddingGemma 2 Text-Only`, `165 MB` disco / `~191 MB` RAM) e `ActiveEngine.MINI_LLM` (`LiteRT-LM 0.20.0`, ex.: `LFM2.5-350M_int4.litertlm` no Tier 1):

```
[Estado Inicial: NONE]
   │
   ├─► Fluxo Corretor:
   │     1. Grafo/SQLite (`conhecimento.db`: 88 KB — 47 passagens, 78 nós, 126 arestas)
   │     2. runWith(NLI_ENCODER) -> Carrega MiniLMv2 FP16 (204,2 MB) -> Avalia cláusulas (~212 ms) -> close()
   │     3. runWith(MINI_LLM)    -> Carrega LFM2.5-350M_int4.litertlm (236,3 MiB, engine fresco) -> Gera N rascunhos -> close()
   │     4. runWith(NLI_ENCODER) -> Carrega MiniLMv2 FP16 -> Valida Best-of-N -> Retorna feedback final
   │
   └─► Fluxo Chat Bíblico:
         1. runWith(EMBEDDER) -> Carrega EmbeddingGemma 2 (~191 MB) -> Vetoriza pergunta -> close()
         2. Busca Híbrida (FTS5 + vetores int8 + RRF) + Grafo PPR/BFS (< 70 ms CPU)
         3. Guardrail de Escopo: se fora do domínio, responde redirecionamento sem acordar LLM
         4. runWith(MINI_LLM) -> Carrega modelo .litertlm do Tier (engine fresco) -> Verbaliza fatos do grafo em streaming
```

### 6.2. Orçamento de Disco, Manifesto e Roteamento por Hardware
- **Orçamento Real de Armazenamento (`~543 MB` no Tier 1 — muito abaixo de `1 GB`):**
  - `onnx/model_fp16.onnx` (`204,2 MB`) + `tokenizer.json` (`16 MB`) = `~220 MB`
  - `LFM2.5-350M_int4.litertlm` (Tier 1 padrão) = `247.808.000 bytes` (`236,3 MiB` / `~248 MB`; ou `384,8 MiB` na opção `int8`)
  - `conhecimento.db` (SQLite FTS5 + Grafo com **47 passagens, 78 nós, 126 arestas**) = **`88 KB`**
  - App + Runtimes (`LiteRT-LM 0.20.0` / ONNX Runtime Mobile) = `~60–75 MB`
  - **Total medido no núcleo corretor (Tier 1):** **`~543 MB` totais** (no Tier 2 com `Qwen3.5-0.8B_int8.litertlm` totaliza `~1,26 GB`; no Tier 3 com `LFM3-1.7B_mixed_int4_ekv2048.litertlm` totaliza `~1,74 GB`).
- **Configurações Obrigatórias Android:**
  - `android:largeHeap="true"` e declaração de `libvndksupport.so` no `AndroidManifest.xml`.
  - Remoção definitiva da dependência legada `tasks-genai` do Gradle, adotando `LiteRT-LM 0.20.0`.
  - Detecção automática via `ActivityManager.MemoryInfo` para *Tiered On-Device Delivery* (Tier 1 `≤ 4 GB`, Tier 2 `6 GB`, Tier 3 `8+ GB`).
  - **Desenvolvimento ágil:** Modelos não devem ser empacotados em `assets/` do APK; usar `adb push` para `getExternalFilesDir(null)/models/` durante desenvolvimento e download sob demanda na primeira abertura em produção.

---

## 7. Auditoria de Produto e Correções de UI/UX (`720×1600`)

A auditoria sobre o dump `verbum_ui.xml` estabeleceu quatro frentes obrigatórias de correção em Jetpack Compose para consolidar o produto `org.verbum.app`:

1. **Isolamento de Controles Técnicos em `Perfil`:**
   - Remover da tela principal do `Mentor IA` os botões e textos de debug (`📂 Importar .task`, `⬇️ Baixar Gemma 270M`, `gemma3-1b-it-int4.task (529 MB)`, `Timeout Fallback`).
   - Consolidar diagnósticos de motor, seleção de Tier, download e importação manual de modelos em **`Perfil → Configurações de IA Local`**.
2. **Separação Limpa de Fluxos (`Trilha` vs. `Mentor IA`):**
   - Mover o **`🎯 Desafio Discursivo`** para fora do chat, integrando-o à aba **`Trilha`** como tela dedicada de lição estilo Duolingo: barra de progresso superior, enunciado da questão, campo de resposta aberto e **Bottom Sheet animado** exibindo nota `0–10` com cor dinâmica, micro-feedback natural (2–3 frases), referência bíblica clicável e botão `"Continuar"`.
   - Manter o **`Mentor IA`** focado exclusivamente em chat bíblico com streaming, citações clicáveis ancoradas no SQLite/Grafo e sugestões dinâmicas.
   - Persistir toda a gamificação (`XP`, `streak`, `vidas`, `tentativas`) em **Room/SQLite**, eliminando valores hardcoded (`🔥 7`, `💎 450`, `⭐ 1250`, `❤️ 5`).
3. **Correção de Bugs Objetivos de Layout em `720×1600`:**
   - **Sobreposição no cabeçalho:** eliminar o posicionamento/offset que colocava o elemento `[77,209][149,278]` sobre o avatar (`[21,193][92,264]`), título (`[107,195][419,228]`) e subtítulo (`[126,228][544,261]`), usando `Row`/`Column` limpos com espaçamento explícito.
   - **Overflow de chips (`+16 px`):** ajustar `padding`, `wrapContentHeight()` e `FlowRow`/altura intrínseca nos balões para que os chips `📖 Daniel 2:31-45` nunca extravasem os containers pai (`691→707` e `1258→1274`).
   - **Fileira superior de ações:** adicionar `Modifier.horizontalScroll(rememberScrollState())` na barra de ações/chips (`x=24..672`) para evitar corte horizontal em telas estreitas ou fontes ampliadas.
4. **Testabilidade e Acessibilidade:**
   - Adicionar `Modifier.testTag(...)` e `contentDescription` semânticos em todos os botões, abas, campos de texto, chips de citação e cartões do Bottom Sheet para viabilizar testes instrumentados (Compose UI Tests / UIAutomator) e leitores de tela.

---

## 8. Referências Fundamentais

- **Zaharia, M. et al. (2024).** *The Shift from Models to Compound AI Systems.* BAIR, UC Berkeley.
- **Gutiérrez, B. J. et al. (2024).** *HippoRAG: Neurobiologically Inspired Long-Term Memory for Large Language Models.* NeurIPS 2024.
- **He, P., Gao, J., & Chen, W. (2023).** *DeBERTaV3: Improving DeBERTa using ELECTRA-Style Pre-Training with Gradient-Disentangled Embedding Sharing.* ICLR 2023.
- **Hsieh, C.-Y. et al. (2023).** *Distilling Step-by-Step! Outperforming Larger Language Models with Less Training Data and Smaller Model Sizes.* ACL 2023 Findings.
- **Snell, C. et al. (2024).** *Scaling LLM Test-Time Compute Optimally can be More Effective than Scaling Model Parameters.* arXiv:2408.03314.
- **Haveliwala, T. H. (2002).** *Topic-Sensitive PageRank.* WWW 2002, ACM.
- **Reiter, E., & Dale, R. (2000).** *Building Natural Language Generation Systems.* Cambridge University Press.
