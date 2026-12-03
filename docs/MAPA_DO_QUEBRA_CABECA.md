# 🧩 Mapa do Quebra-Cabeça — Verbum 2.0 (`verbum-native`)

> **Leitura de 2 minutos · Planta baixa do projeto inteiro**
>
> O Verbum 2.0 funciona como um **relógio de precisão em dois blocos**: um **núcleo Neuro-Simbólico agnóstico de domínio** (que nunca muda quando você troca o tema) e uma **peça de domínio plug-and-play** (hoje `BomSamaritanoDomainPack`; amanhã `BioBlocks` em 4 arquivos).

```text
Fluxo 1 — Mentor / Consulta de Domínio Fechado (pula NLI e rubrica ASAG):
  Pergunta -> HybridSearchEngine.search() [FTS5 + E5 int8 + RRF k=60]
           -> KnowledgeGraphEngine [Âncoras + PPR + BFS + Prova Negativa]
           -> LiteRtLmProvider (opcional) + Orbis4OutputGuard -> Resposta

Fluxo 2 — Corretor Discursivo ASAG (pula busca vetorial para manter NLI em RAM):
  Resposta -> HybridSearchEngine.searchFtsOnly() [SQLite FTS5, 0 MB extra]
           -> NeuroSymbolicAsagEngine [Cross-Encoder NLI + Cronologia/Grafo + Fallback AsagScoringEngine]
           -> FactualPlan (imutável)
           -> SurfaceRealizerEngine [Opção C <2ms no Tier 1 | Best-of-N + NLI + Orbis4OutputGuard no Tier 2–3]
           -> FeedbackBottomSheet + Raio-X
```

---

## Bloco 1 — Mapa Visual das 6 Engrenagens da Matriz → Arquivos Exatos

| Engrenagem (`Matriz.pdf`) | Papel exato no relógio | Arquivos exatos no projeto |
| :--- | :--- | :--- |
| **0. Interface, Lab Discursivo & DI** | Recebe perguntas/respostas do aluno, dispara aquecimento silencioso do NLI e exibe o painel **Raio-X** (`E/N/C`, subgrafo, latência, PSS RAM). | `VerbumAppContainer.kt` · `MainActivity.kt` · `Navigation.kt` · `MainContainerScreen.kt` · `TrilhaScreen.kt` · `QuizScreen.kt` · `QuizViewModel.kt` · `FeedbackBottomSheet.kt` · `ChatMentorScreen.kt` · `ChatMentorViewModel.kt` |
| **1. Entrada & Contrato de Domínio (Peça Encaixável)** | Isola enunciados, rubricas ($\sum w_i = 10$), chips de Raio-X e grafo fallback do domínio ativo em 1 única troca (`ActiveDomainPack.current`). | `domain/MicroWorldDomainPack.kt` · `domain/BomSamaritanoDomainPack.kt` *(ativo)* · `tools/domain_packs/__init__.py` · `tools/domain_packs/bom_samaritano_pack.py` |
| **2. Banco SQLite/FTS5 + Embeddings `int8` + RRF (`k=60`)** | Gera e consulta `conhecimento.db` (`FTS5 unicode61` + grafo) e `vetores_passagens_int8.bin` (`VEMB`); funde ranking lexical + cosseno `int8` via RRF (`k=60`) no Fluxo 1 e só `FTS5` no Fluxo 2. *(Nota: a Matriz projeta MRL 128d `EmbeddingGemma 2`; o binário atual usa `E5-small INT8` 384d, plugável sem mudar o leitor).* | `engine/HybridSearchEngine.kt` · `engine/OnnxEmbeddingEncoder.kt` · `engine/KnowledgeGraphEngine.kt` (`searchPassagesFts`) · `engine/SentencePieceUnigramTokenizer.kt` · `assets/conhecimento.db` · `assets/vetores_passagens_int8.bin` · `tools/build_knowledge_db.py` · `tools/build_passage_embeddings.py` |
| **3. Grafo + PPR ($\alpha=0{,}85$) + BFS + Prova Negativa** | Localiza nós âncora, propaga relevância via Personalized PageRank (`20` iterações com redistribuição de *dangling nodes*), acha pontes BFS (`maxHops=3`), isola escopo do subgrafo, detecta inversão `SUCEDIDO_POR` (respeitando narração reversa) e sinaliza `topologicalNegativeProof`. | `engine/KnowledgeGraphEngine.kt` · `domain/BomSamaritanoDomainPack.kt` (`createFallbackGraph`) · `assets/conhecimento.db` |
| **4. Juiz NLI Bidirecional (Cross-Encoder)** | Avalia `(resposta, proposição atômica)` via ONNX Runtime Mobile (`mDeBERTa-v3 Selective INT8` limiar `0.65` ou `MiniLMv2 FP16` `0.50`) com **Short-Circuit em 3 passos**, sobreposição de tópico por cláusula, desambiguação cronológica e penalidade `-0.5 * peso` + fallback simbólico (`AsagScoringEngine`). | `engine/NliCrossEncoder.kt` · `engine/OnnxNliCrossEncoder.kt` · `engine/SentencePieceUnigramTokenizer.kt` · `engine/NeuroSymbolicAsagEngine.kt` · `engine/AsagScoringEngine.kt` · `engine/AsagTextUtils.kt` · `model/AtomicProposition.kt` · `tools/export_mdeberta_selective_int8.py` |
| **5. Realizador de Superfície + Best-of-N + `OutputGuard`** | Redige o feedback curto (2–3 frases, máx. 300 chars) sempre sobre `FactualPlan` imutável: usa Opção C determinística (`<2 ms`, `0 MB`) no Tier 1 ou gera rascunhos no LiteRT-LM (`Best-of-N`, risco $\le 0{,}45$) filtrados pelo `Orbis4OutputGuard`. | `engine/VerbumEvaluationPipeline.kt` · `engine/SurfaceRealizerEngine.kt` · `engine/Orbis4OutputGuard.kt` · `engine/LiteRtLmProvider.kt` · `engine/ModelFileManager.kt` · `model/EvaluationResult.kt` · `engine/HybridAiEngine.kt` |
| **6. Guardião de Memória (`Mutex` + Swap Sequencial)** | Garante exclusão mútua estrita (`NONE`, `EMBEDDING_ENCODER`, `NLI_ENCODER`, `MINI_LLM`), descarregando o motor anterior antes de carregar o próximo e classificando o aparelho em `TIER_1_ENTRY`, `TIER_2_MID` ou `TIER_3_HIGH`. | `engine/NeuroSymbolicMemoryManager.kt` · `engine/VerbumEvaluationPipeline.kt` (`onUnload`) · `engine/SurfaceRealizerEngine.kt` (`TierExecutionPolicy`) |

---

## Bloco 2 — Inventário Completo de Arquivos (Por Pasta)

Legenda de status: `[ATIVO]` peça em uso · `[LEGADO]` código antigo mantido para transição/testes/UI · `[MORTO]` sem chamadores reais (candidato a remoção no Bloco 3).

### 2.1 `verbum-native/` — Build, Manifesto e Recursos Android

- `verbum-native/settings.gradle.kts` `[ATIVO]` — Configura repositórios Google/MavenCentral e registra o módulo `:app` do projeto `Verbum`.
- `verbum-native/build.gradle.kts` `[ATIVO]` — Declara plugins globais de Android Application, Compose Compiler e Kotlin Serialization.
- `verbum-native/gradle/libs.versions.toml` `[ATIVO]` — Centraliza versões de dependências (`Compose BOM 2026.03.01`, `Navigation 3`, `LiteRT-LM 0.20.0`, `ONNX Runtime 1.32.0`, `Kotlin 2.3.20`).
- `verbum-native/gradle.properties` / `gradlew` / `gradlew.bat` / `gradle/wrapper/*` `[ATIVO]` — Wrapper e propriedades padrão do Gradle.
- `verbum-native/app/build.gradle.kts` `[ATIVO]` — Configura `applicationId = "org.verbum.app"`, ABI padrão `arm64-v8a` e dependências do `:app`.
- `verbum-native/app/src/main/AndroidManifest.xml` `[ATIVO]` — Declara `MainActivity`, permissão `INTERNET`, `largeHeap="true"` e bibliotecas nativas opcionais (`libOpenCL.so`).
- `verbum-native/app/src/main/res/` (`values/strings.xml`, `themes.xml`, `drawable/*`, `mipmap-*/*`, `xml/*`) `[ATIVO]` — Nome do app (`Verbum`), tema XML base, ícones do launcher e regras de backup.

### 2.2 `verbum-native/app/src/main/java/com/example/verbum/`

#### Raiz do pacote Android (`4 arquivos`)
- `MainActivity.kt` (`29L`) `[ATIVO]` — Inicializa o contêiner `VerbumApp.init(applicationContext)` e renderiza `MainNavigation()` dentro de `VerbumTheme`.
- `VerbumAppContainer.kt` (`74L`) `[ATIVO]` — Mantém o singleton `VerbumApp` com progresso, currículo, `HybridAiEngine` e `ChatMentorRepository` compartilhados.
- `NavigationKeys.kt` (`16L`) `[ATIVO]` — Define as rotas serializáveis `MainScreenRoute` e `QuizRoute(lessonId)` para o Navigation 3.
- `Navigation.kt` (`33L`) `[ATIVO]` — Liga a tela principal de abas à tela cheia de quiz/laboratório discursivo via `NavDisplay`.

#### `domain/` — Pacotes de Domínio Plug-and-Play (`3 arquivos`)
- `domain/MicroWorldDomainPack.kt` (`90L`) `[ATIVO]` — Define a interface plug-and-play `MicroWorldDomainPack` e o ponteiro único `ActiveDomainPack.current`.
- `domain/BomSamaritanoDomainPack.kt` (`455L`) `[ATIVO]` — Pacote ativo padrão (Lucas 10:25-37) com 4 questões/rubricas ($\sum w_i=10$), 16 chips de Raio-X e grafo fallback de 10 nós / 9 arestas / 8 passagens.
- `domain/SemeadorDomainPack.kt` (`155L`) `[LEGADO]` — Pacote anterior (Mateus 13:3-23, 1 questão, 5 chips, grafo 9 nós/9 arestas), preservado para `TheologicalRubrics` e suítes de regressão.

#### `engine/` — Motor Neuro-Simbólico (`23 arquivos`)
- `engine/VerbumEvaluationPipeline.kt` (`357L`) `[ATIVO]` — Orquestrador principal do Fluxo 2 (FTS-only $\rightarrow$ Estágio 1 NLI+Grafo $\rightarrow$ Estágio 2 Surface Realizer) e coleta de telemetria/PSS.
- `engine/HybridAiEngine.kt` (`180L`) `[ATIVO]` — Fachada principal usada pelo app que une `VerbumEvaluationPipeline` (ASAG) e `generateTutorReply()` (Chat), porém ainda carrega construtor secundário morto e chamada legada a `BiblicalKnowledgeEngine`.
- `engine/NeuroSymbolicAsagEngine.kt` (`768L`) `[ATIVO]` — Estágio 1 ASAG: executa Cross-Encoder NLI com Short-Circuit em 3 passos, isolamento de tópico por cláusula, checagem cronológica e fallback simbólico.
- `engine/NeuroSymbolicMemoryManager.kt` (`127L`) `[ATIVO]` — Guardião de RAM com `Mutex` que impõe swap sequencial entre embeddings, NLI e Mini-LLM e detecta `HardwareTier`.
- `engine/KnowledgeGraphEngine.kt` (`838L`) `[ATIVO]` — Lê/sincroniza `conhecimento.db` via `.sha256` e executa `FTS5`/`BM25`, `PPR` ($\alpha=0{,}85$), `BFS`, prova negativa topológica, escopo de subgrafo e ordem `SUCEDIDO_POR`.
- `engine/HybridSearchEngine.kt` (`255L`) `[ATIVO]` — Implementa busca híbrida (`FTS5 + vetores int8 + RRF k=60`) no Fluxo 1 e busca lexical `searchFtsOnly()` (`0 MB`) no Fluxo 2.
- `engine/OnnxEmbeddingEncoder.kt` (`306L`) `[ATIVO]` — Carrega o Bi-Encoder `E5-Small INT8` via ONNX Runtime, faz *mean pooling* ponderado pela máscara L2-normalizado e quantiza para `int8`.
- `engine/NliCrossEncoder.kt` (`35L`) `[ATIVO]` — Interface do Cross-Encoder NLI bidirecional com contrato `scorePair`, `scoreBatch` e `contradictionRisk` para o `Best-of-N`.
- `engine/OnnxNliCrossEncoder.kt` (`373L`) `[ATIVO]` — Executa `mDeBERTa-v3` (`INT8`/`FP16`) ou `MiniLMv2` (`FP16`) em ONNX Runtime lendo dinamicamente `id2label` e limiar recomendado no `config.json`.
- `engine/SentencePieceUnigramTokenizer.kt` (`1240L`) `[ATIVO]` — Parser streaming (`64 KB`) de `tokenizer.json` e codificador SentencePiece/Unigram (Viterbi DP) compatível com XLM-R e DeBERTa-v3.
- `engine/SurfaceRealizerEngine.kt` (`382L`) `[ATIVO]` — Estágio 2: gera micro-feedback sobre `FactualPlan` via Opção C determinística (Tier 1) ou `Best-of-N` com verificador NLI e política `TierExecutionPolicy`.
- `engine/Orbis4OutputGuard.kt` (`174L`) `[ATIVO]` — Filtro determinístico pós-geração que bloqueia vazamento de prompt, inversão de papéis, eco, capítulos falsos e contradições de nota.
- `engine/LiteRtLmProvider.kt` (`446L`) `[ATIVO]` — Provedor on-device via Google `LiteRT-LM 0.20.0` (`.litertlm`: `LFM2.5`, `Qwen3.5`, `LFM3`, `Gemma 3`) com dispatcher sequencial e `thinking` desligado.
- `engine/ModelFileManager.kt` (`624L`) `[ATIVO]` — Cataloga, localiza, importa via URI e baixa modelos ONNX (NLI e E5) e `.litertlm` para o armazenamento interno do app.
- `engine/AsagScoringEngine.kt` (`319L`) `[ATIVO/FALLBACK]` — Motor léxico-morfológico determinístico (`W=3` de negação, Levenshtein `>=0.80`) usado como fallback sem ONNX e detector de não-resposta.
- `engine/AsagTextUtils.kt` (`253L`) `[ATIVO]` — Utilitários compartilhados de normalização sem acentos, tokenização, *stemming* em português, Levenshtein e detecção de não-resposta.
- `engine/TheologicalRubrics.kt` (`39L`) `[LEGADO]` — Fachada de compatibilidade que delega ao `ActiveDomainPack.current` mantendo atalho legado para `SemeadorDomainPack`.
- `engine/OnDeviceInferenceProvider.kt` (`95L`) `[LEGADO]` — Interface de inferência textual do Estágio 2 junto da classe antiga `TemplateFeedbackProvider` (com strings *"Bom começo!"* já superadas pela Opção C).
- `engine/BiblicalKnowledgeCatalog.kt` (`192L`) `[LEGADO]` — Catálogo hardcoded em memória com 12 tópicos adventistas de Daniel/Apocalipse anterior à migração para `conhecimento.db`.
- `engine/BiblicalKnowledgeEngine.kt` (`197L`) `[LEGADO]` — Motor BM25 em Kotlin puro sobre `BiblicalKnowledgeCatalog`, ainda consultado em `HybridAiEngine.generateTutorReply()`.
- `engine/BibleAiProvider.kt` (`22L`) `[MORTO]` — Interface *Strategy* implementada apenas por `HybridAiEngine`, sem nenhum consumidor usando-a como abstração.
- `engine/RubricEvaluator.kt` (`75L`) `[MORTO]` — Wrapper antigo sobre `AsagScoringEngine` referenciado apenas no construtor secundário não chamado de `HybridAiEngine`.
- `engine/FeedbackGenerator.kt` (`30L`) `[MORTO]` — Wrapper antigo sobre `OnDeviceInferenceProvider` referenciado apenas no mesmo construtor secundário morto de `HybridAiEngine`.

#### `model/` — Contratos Imutáveis de Dados (`6 arquivos`)
- `model/AtomicProposition.kt` (`109L`) `[ATIVO]` — Define `PropositionVerdict`, `NliProbabilities`, `AtomicProposition`, `PropositionEvaluation` e o contrato imutável `FactualPlan`.
- `model/EvaluationResult.kt` (`86L`) `[ATIVO]` — Agrega nota, status, feedback, diagnóstico do grafo, resultados de busca híbrida, estatísticas do `Best-of-N` e `EvaluationTimings`.
- `model/TheologicalConcept.kt` (`45L`) `[ATIVO]` — Modelo de item da rubrica (`keywords`, `synonyms`, `negations`, `weight`, `chronologicalOrder`) conversível em `AtomicProposition`.
- `model/Lesson.kt` (`39L`) `[ATIVO]` — Representa `Lesson`, `LessonStatus` e `PropheticUnit` exibidos na trilha serpentina.
- `model/Question.kt` (`36L`) `[ATIVO]` — Interface selada `Question` com as variantes `MultipleChoiceQuestion` e `DiscursiveQuestion`.
- `model/UserProgress.kt` (`66L`) `[ATIVO]` — Modelos de gamificação (`UserProgress`, `Badge`, `ShopItem`, `ShopItemType`) e `ChatMessage`.

#### `data/` — Repositórios e Catálogo da Trilha (`4 arquivos`)
- `data/CurriculumRepository.kt` (`204L`) `[ATIVO]` — Monta a trilha determinística de múltipla escolha (Unidade 1 Daniel) e gera a lição `discursive_lab` a partir do `ActiveDomainPack.current`.
- `data/ApocalipseCurriculumCatalog.kt` (`191L`) `[ATIVO]` — Catálogo da Unidade 2 (Apocalipse 1–4) da trilha determinística, separado apenas pelo antigo limite de 300 linhas.
- `data/UserProgressRepository.kt` (`166L`) `[ATIVO]` — Persiste vidas, sequência, gemas, XP, conquistas de Daniel/Apocalipse e compras da loja em `SharedPreferences`.
- `data/ChatMentorRepository.kt` (`323L`) `[ATIVO/DRIFT]` — Gerencia histórico do Mentor Elias, downloads/importações de modelos e desafios discursivos (porém com prompts/desafios ainda fixos em Daniel/Êxodo e 2 métodos mortos).

#### `ui/` — Camada Visual Jetpack Compose (`21 arquivos`)
- `ui/main/MainContainerScreen.kt` (`71L`) `[ATIVO]` — Scaffold principal com `VerbumTopBar`, `VerbumBottomBar` e troca entre as 4 abas (`TRILHA`, `MENTOR`, `PERFIL`, `LOJA`).
- `ui/components/DuoButton.kt` (`127L`) `[ATIVO]` — Botão 3D estilizado no padrão Duolingo com borda inferior rebaixada ao pressionar.
- `ui/components/PathNode.kt` (`167L`) `[ATIVO]` — Nó circular animado da trilha serpentina com estados bloqueado, disponível e concluído.
- `ui/components/VerbumTopBar.kt` (`109L`) `[ATIVO]` — Barra superior fixa exibindo vidas, dias de ofensiva, gemas e XP.
- `ui/components/VerbumBottomBar.kt` (`104L`) `[ATIVO]` — Barra inferior de navegação com as abas Trilha, Mentor IA, Perfil e Loja.
- `ui/components/FeedbackBottomSheet.kt` (`766L`) `[ATIVO]` — Painel deslizante de correção discursiva/objetiva com checklist de proposições e card expansível de auditoria **🔬 Raio-X**.
- `ui/screens/trilha/TrilhaViewModel.kt` (`54L`) `[ATIVO]` — Combina progresso do usuário e unidades do currículo reativo da trilha e lição selecionada.
- `ui/screens/trilha/TrilhaScreen.kt` (`288L`) `[ATIVO]` — Renderiza o card de entrada do Laboratório Discursivo (`ActiveDomainPack`) e a trilha serpentina das unidades.
- `ui/screens/quiz/QuizViewModel.kt` (`224L`) `[ATIVO]` — Gerencia estado da lição atual, dispara `triggerNliWarmUp()`, toggles `isXRayMode` / `isBestOfNEnabled` e chama `aiEngine.evaluateAnswer()`.
- `ui/screens/quiz/QuizScreen.kt` (`529L`) `[ATIVO]` — Tela de exercício com seletor de questões do Lab, pills de Raio-X / Best-of-N / NLI Warmup, campo de resposta e `FeedbackBottomSheet`.
- `ui/screens/quiz/QuizComponents.kt` (`157L`) `[ATIVO]` — Componentes visuais dos cartões de múltipla escolha e tela final de celebração da lição.
- `ui/screens/mentor/ChatMentorViewModel.kt` (`69L`) `[ATIVO]` — Expõe mensagens do Mentor Elias, estado de digitação, desafios e ações de importação/download de modelos.
- `ui/screens/mentor/ChatMentorScreen.kt` (`231L`) `[ATIVO]` — Interface conversacional do Mentor IA com sugestões rápidas, botão de Desafio Discursivo e campo de envio.
- `ui/screens/mentor/ChatMentorComponents.kt` (`180L`) `[ATIVO]` — Barra compacta de status/modelo no topo do chat e bolhas de mensagem do aluno e do mentor.
- `ui/screens/perfil/PerfilViewModel.kt` (`86L`) `[ATIVO]` — Expõe conquistas, perfil de memória RAM do aparelho, contagem de nós/arestas do grafo e controle de modelos locais.
- `ui/screens/perfil/PerfilScreen.kt` (`301L`) `[ATIVO]` — Exibe estatísticas, medalhas e painel completo de gerenciamento/download dos modelos NLI ONNX e LiteRT-LM.
- `ui/screens/loja/LojaViewModel.kt` (`34L`) `[ATIVO]` — Coordena a compra de itens da loja com gemas via `UserProgressRepository`.
- `ui/screens/loja/LojaScreen.kt` (`185L`) `[ATIVO]` — Vitrine de itens da loja (recarga de corações, escudo da fé, congelador de ofensiva, etc.).
- `ui/theme/Color.kt` (`43L`) `[ATIVO]` — Paleta de cores inspirada no Duolingo (modos claro e escuro).
- `ui/theme/Theme.kt` (`59L`) `[ATIVO]` — Configura `MaterialTheme` claro/escuro (`VerbumTheme`) e cor da status bar.
- `ui/theme/Type.kt` (`59L`) `[ATIVO]` — Escala tipográfica padrão do app em Compose.

#### `assets/` — Artefatos Embarcados (`2 arquivos`)
- `assets/conhecimento.db` (`45.056 B`) `[ATIVO]` — Banco SQLite do `bom_samaritano` verificado no disco: `8` passagens (`Lucas 10:25-29` a `10:36-37`), `passagens_fts`, `10` nós (`Viajante`..`Proximo`) e `9` arestas.
- `assets/vetores_passagens_int8.bin` (`3.084 B`) `[ATIVO]` — Binário `VEMB` little-endian contendo `8` vetores `int8` de dimensão `384` alinhados às passagens do banco ativo.

### 2.3 `verbum-native/app/src/test/` — Testes Unitários JVM (`10 suítes · 89 testes`)

- `engine/MatrizComplianceTest.kt` (`382L · 6 testes`) `[ATIVO]` — Audita aderência estrita à `Matriz.pdf`: `BomSamaritanoDomainPack` (10/9/8), leitor `VEMB` + RRF `k=60`, PPR ($\alpha=0{,}85$), Mutex sem carga do embedder no Fluxo 2 e fórmula A.4.
- `engine/AsagAlgoV2AndGraphIntegrityTest.kt` (`545L · 14 testes`) `[ATIVO]` — Valida isolamento de domínio em `conhecimento.db`, regressão do Semeador, AlgoV2 (negação canônica, cláusulas, perfis `0.50`/`0.65`), Opção C (sem `"Bom começo"` em nota 0) e ordem reversa no grafo.
- `engine/MDebertaTokenizerCompatibilityTest.kt` (`399L · 8 testes`) `[ATIVO]` — Garante compatibilidade de tokenização (`DeBERTa-v3` vs `XLM-R`), ordem dinâmica de chaves JSON, truncamento, byte-fallback e comparação bit-a-bit com vetores do HuggingFace.
- `engine/NeuroSymbolicPipelineTest.kt` (`345L · 10 testes`) `[ATIVO]` — Testa ordem cronológica no grafo, PPR/BFS no Semeador, `id2label`, tokenização XLM-R, swap sequencial no `Mutex` e política Tier 1 sem deadlock.
- `engine/VerbumEvaluationPipelineTest.kt` (`226L · 11 testes`) `[ATIVO]` — Prova invariância da nota perante LLM alucinatório e fallback imediato quando o Mini-LLM falha, dá timeout ou retorna vazio.
- `engine/AsagScoringEngineTest.kt` (`252L · 11 testes`) `[ATIVO]` — Testa o motor simbólico puro (`W=3` de negação, Levenshtein, detecção de *prompt injection* e divisão de sentenças).
- `engine/LiteRtLmProviderTest.kt` (`157L · 8 testes`) `[ATIVO]` — Verifica formatação de mensagens sem chat tags, limpeza de `<think>`, política GPU Tier 2/3, reuso só no Gemma e fallback sem arquivo no disco.
- `engine/HybridAiEngineTest.kt` (`151L · 8 testes`) `[LEGADO-TESTE]` — Testa `HybridAiEngine.evaluateByRubricId` sobre o pack `Semeador` (acertos, negação, *prompt injection* e *gibberish*).
- `engine/Orbis4GuardAndKnowledgeTest.kt` (`170L · 6 testes`) `[LEGADO-TESTE]` — Testa `Orbis4OutputGuard` e o motor legado `BiblicalKnowledgeEngine` (Daniel/Apocalipse).
- `data/CurriculumAndProgressTest.kt` (`283L · 7 testes`) `[ATIVO]` — Verifica unidades Daniel/Apocalipse, 4 questões do `BomSamaritano`, troca dinâmica de `ActiveDomainPack`, regressão do Semeador, corações e conquistas.

### 2.4 `verbum-native/app/src/androidTest/` — Testes On-Device Moto G30 (`7 suítes · 9 testes`)

- `BomSamaritano40EvalOnDeviceTest.kt` (`553L · 3 testes`) `[ATIVO]` — Executa no silício do Moto G30 as **40 respostas humanas** do Bom Samaritano, o **Fluxo 1 completo** (E5 + FTS5 + RRF + Grafo + Prova Negativa + Swap Mutex) e o **Best-of-N ao vivo** (`LFM2.5 + mDeBERTa + OutputGuard`).
- `AsagAdversarialStressTest.kt` (`855L · 1 teste`) `[HISTÓRICO]` — Bateria cega de 32 casos adversariais em Daniel/Apocalipse/Gn/Ex usada para gerar os logs `stress_*_motog30.jsonl` da `Matriz.pdf`.
- `SemeadorMetamorphicOnDeviceTest.kt` (`305L · 1 teste`) `[HISTÓRICO]` — Suíte metamórfica de 13 casos sobre o `SemeadorDomainPack` no mDeBERTa-v3 no Moto G30.
- `NeuroSymbolicOnDeviceBenchmarkTest.kt` (`154L · 1 teste`) `[HISTÓRICO]` — Valida 5 casos reais em português no silício usando `SemeadorDomainPack`.
- `ProfessorRedTeamOnDeviceTest.kt` (`235L · 1 teste`) `[HISTÓRICO]` — Executa 8 ataques de *Red-Team* (WhatsApp/ironia/injeção) e 4 casos prévios de Bioquímica (`BioBlocks`) no Moto G30.
- `Stage2SurfaceBattleTest.kt` (`86L · 1 teste`) `[HISTÓRICO]` — Benchmark empírico da latência do `LFM2.5-350M_int4.litertlm` com prompt curto de 48 tokens no Estágio 2.
- `ui/main/MainScreenTest.kt` (`34L · 1 teste`) `[DESATUALIZADO]` — Teste de UI do `MainContainerScreen` que ainda exige o texto antigo `"Pacote ativo: Parábola do Semeador (Mateus 13:3-23)"`.

### 2.5 `tools/` — Scripts Offline, Domain Packs e Dados de Benchmark

- `tools/domain_packs/__init__.py` (`175L`) `[ATIVO]` — Descoberta dinâmica, carregamento e validação estrutural de qualquer `*_pack.py` sem hardcodes.
- `tools/domain_packs/bom_samaritano_pack.py` (`196L`) `[ATIVO]` — Define `PASSAGES` (8), `NODES` (10), `EDGES` (9) e autotestes do domínio ativo `bom_samaritano`.
- `tools/domain_packs/semeador_pack.py` (`159L`) `[HISTÓRICO]` — Define o pack anterior `semeador` (1 passagem, 9 nós, 9 arestas) + exemplo comentado de `bioblocks_glicolise_pack.py`.
- `tools/build_knowledge_db.py` (`457L`) `[ATIVO]` — Construtor agnóstico que gera `conhecimento.db`, índice `FTS5` e roda autotestes de BFS/PPR/FTS para qualquer pack em `domain_packs/`.
- `tools/build_passage_embeddings.py` (`205L`) `[ATIVO]` — Codifica todas as passagens de `conhecimento.db` via `multilingual-e5-small` ONNX (`"passage: ..."`) e grava `vetores_passagens_int8.bin`.
- `tools/export_mdeberta_selective_int8.py` (`449L`) `[ATIVO]` — Exporta e quantiza seletivamente o `mDeBERTa-v3` (`~384 MB` mantendo `/pooler`, `/classifier` e `output/dense` em FP32) e gera `fp16-clean`.
- `tools/bom_samaritano_corpus_40.json` (`21,8 KB · 286L`) `[ATIVO]` — Corpus cego sincronizado com 40 respostas humanas (4 questões $\times$ 10 personas) para o runner Moto G30.
- `tools/asag_model_battle.py` (`1272L`) `[HISTÓRICO]` — Script Python da Fase 4 que compara 6+ configurações NLI/Bi-Encoder sobre os 32 casos antigos de estresse.
- `tools/asag_model_battle_results.json` (`496 KB · 17.869L`) `[HISTÓRICO]` — Saída bruta da batalha de modelos citada no relatório do Moto G30.
- `tools/generate_stress_report.py` (`267L`) `[HISTÓRICO]` — Gera `docs/benchmarks/asag_stress_report_motog30.md` a partir do dataset de 32 casos, baseline JSONL e resultados da batalha.
- `tools/benchmark_nli_asag.py` (`602L`) `[OBS/MORTO]` — Experimento preliminar da Fase 3 (MiniLMv2 INT8 vs FP16 em 19 casos), sem referências no resto do repo e superado por `asag_model_battle.py`.
- `tools/stress_dataset_32.json` (`21,3 KB · 32 casos`) `[HISTÓRICO]` — Banco cego adversarial de 32 questões em Daniel/Apocalipse/Gn/Ex.
- `tools/*.jsonl` (`6 arquivos`: `stress_baseline_motog30.jsonl`, `stress_algov2_minilm_motog30.jsonl`, `stress_algov2_mdeberta_int8_motog30.jsonl`, `stress_v3_shortcircuit_mdeberta_motog30.jsonl`, `semeador_metamorphic_motog30.jsonl`, `professor_redteam_motog30.jsonl`) `[HISTÓRICO]` — Logs reais gravados no Moto G30 que fundamentam os números da `Matriz.pdf` (Apêndice B) e do `asag_stress_report_motog30.md`.

### 2.6 `docs/` — Documentação Técnica e Benchmarks

- `docs/MATRIZ_CANONICA_REFERENCIA.md` (`1099L`) `[CANÔNICO]` — Espelho integral em Markdown da `Matriz.pdf` (Caps. 1–9, Apêndices A–D e Checklist §1–8 Verbum $\rightarrow$ BioBlocks).
- `docs/neuro_symbolic/01_ARQUITETURA_NEURO_SIMBOLICA_VERBUM.md` (`217L`) `[CANÔNICO]` — Consolidado técnico explicando por que monolíticos falharam no Edge e como funciona o Compound AI no Moto G30.
- `docs/neuro_symbolic/02_MANUAL_ALGORITMOS_E_SCRIPTS_CORRIGIDO.md` (`860L`) `[CANÔNICO]` — Referência matemática/SQLite/Python/Kotlin corrigida (BFS, ordem `id2label` e verificação `SUCEDIDO_POR`).
- `docs/neuro_symbolic/03_PORTABILIDADE_BIOBLOCKS.md` (`246L`) `[CANÔNICO]` — Blueprint de transferência do núcleo do Verbum para Bioquímica (UFABC / PIPE-FAPESP).
- `docs/benchmarks/bom_samaritano_corpus_40_respostas.md` (`214L`) `[ATIVO]` — Especificação humana e respostas-referência do corpus cego de 40 casos do Bom Samaritano.
- `docs/benchmarks/asag_stress_report_motog30.md` (`217L`) `[HISTÓRICO]` — Relatório sem maquiagem das rodadas de estresse de 32 casos e comparação de modelos no Moto G30.
- `docs/HARDWARE_REQUIREMENTS.md` (`38L`) `[LEGADO WEB]` — Análise antiga da limitação `32 KB` de *workgroup* no WebGPU (superada pelo runtime nativo Android).
- `docs/MAPA_DO_QUEBRA_CABECA.md` *(este arquivo)* `[ATIVO]` — Planta baixa executiva de todas as engrenagens, arquivos, código morto e portabilidade.

---

## Bloco 3 — Auditoria de Redundâncias e Arquivos Mortos (Proposta de Faxina Cirúrgica)

> **Status:** Auditoria somente leitura realizada. **Nenhum arquivo foi alterado ou removido** (testes on-device em andamento).

### A) Código morto / legado interno em `verbum-native/`

| Item / Arquivo | Evidência exata (referências no código) | Diagnóstico & Ação sugerida |
| :--- | :--- | :--- |
| **`engine/RubricEvaluator.kt`** (`75L`) | **0 referências** fora da própria declaração e de 2 linhas em `HybridAiEngine.kt` (`evaluator` + construtor secundário com **0 chamadores** em `main/`, `test/` e `androidTest/`). | **Código morto puro.** Deletar `RubricEvaluator.kt` junto do construtor secundário de `HybridAiEngine`. |
| **`engine/FeedbackGenerator.kt`** (`30L`) | **0 referências** fora da própria declaração e do mesmo construtor secundário morto de `HybridAiEngine.kt`. | **Código morto puro.** Deletar junto com `RubricEvaluator.kt`. |
| **`engine/BibleAiProvider.kt`** (`22L`) | **0 referências** fora de `HybridAiEngine.kt`. `evaluateDiscursive()` tem **0 chamadores**; `answerBibleQuestion()` tem apenas 1 chamada em `MatrizComplianceTest.kt:281` sobre referência concreta `HybridAiEngine`. | **Abstração morta.** Remover interface (e trocar linha 281 do teste para `generateTutorReply`) ou reavaliar uso antes de deletar. |
| `ChatMentorRepository.sendUserMessage()` (`L164-170`) | **0 chamadores** em todo o projeto (`ChatMentorViewModel` só usa `sendUserMessageAsync`). | **Método morto.** Remover o método síncrono que ainda chama `BiblicalKnowledgeEngine`. |
| `PerfilViewModel.downloadGemma270mModel()` (`L79`) e `ChatMentorRepository.downloadGemma270mModel()` (`L254`) | **0 chamadores** externos em `main/`, `test/` ou `androidTest/`. | **Aliases mortos.** Podem ser removidos (tudo já usa `downloadSelectedLiteRtModel()`). |
| **`engine/BiblicalKnowledgeCatalog.kt`** (`192L`) e **`engine/BiblicalKnowledgeEngine.kt`** (`197L`) | Usados em `HybridAiEngine.generateTutorReply()` (`L107`), `sendUserMessage()` (morto), overload `Orbis4OutputGuard.guardChatReply(KnowledgeEntry?)` (**0 chamadores** em `main/`), e `Orbis4GuardAndKnowledgeTest.kt` (`7` refs). | **RAG legado pré-SQLite.** Em `generateTutorReply()`, ele ainda **sobrepõe** Daniel/Apocalipse quando deveria responder pelo `conhecimento.db` ativo. Aposentar quando o Chat Mentor for migrado 100% para `HybridSearchEngine` + `KnowledgeGraphEngine`. |
| `ChatMentorRepository.suggestedQuestions`, `challenges` (`L82-96`) e `welcome_1` (`L49-52`) | Hardcodam perguntas e `rubricId` de Daniel 2/8, Gênesis 6 e Êxodo 20 (`"daniel_2_estatua"`, etc.) inexistentes no `BomSamaritanoDomainPack`. | **Drift funcional.** Ao iniciar desafio no chat, `TheologicalRubrics.getRubric()` cai no fallback silencioso para Q1 do Bom Samaritano. Alinhar com `ActiveDomainPack.current`. |
| `TemplateFeedbackProvider` em `engine/OnDeviceInferenceProvider.kt` (`L33-95`) | Instanciado só no `FeedbackGenerator` (morto), como default de `LiteRtLmProvider.fallbackProvider` e em `LiteRtLmProviderTest.kt:139`. | **Substituído pela Opção C** (`SurfaceRealizerEngine.buildNaturalMicroFeedback`), pois ainda contém `"Bom começo!"` e `"jornada da profecia"`. |
| **`androidTest/.../ui/main/MainScreenTest.kt`** (`34L`) | Linha 29 exige `"Pacote ativo: Parábola do Semeador (Mateus 13:3-23)"`. | **Quebrado por drift.** Atualizar para ler dinamicamente `ActiveDomainPack.current.displayName` (Bom Samaritano). |
| **`domain/SemeadorDomainPack.kt`** (`155L`) + atalho em `TheologicalRubrics.kt` | **7 testes unitários + 2 `androidTest`** ainda referenciam `SemeadorDomainPack` e `TheologicalRubrics`. | **Legado de regressão (NÃO deletar agora).** Só remover se reescrever esses 9 testes para Bom Samaritano / pack sintético. |
| `CurriculumRepository` + `ApocalipseCurriculumCatalog` + `UserProgressRepository` | Usados na aba `Trilha` e testados em `CurriculumAndProgressTest.kt`. | **Ativos (determinísticos, 0 IA).** `ApocalipseCurriculumCatalog` só existe separada por causa da antiga regra de `<300 linhas` do `MANUAL.md`. |

### B) Arquivos históricos / web v1 na raiz do repo *(aguardando aprovação do Felipe para arquivar ou apagar)*

| Pasta / Arquivo | Volume | O que é & recomendação |
| :--- | :---: | :--- |
| `legacy_verbum_1_0/` | `20 MB` | Versão v1.0 completa (.NET 9 API/Domain/Tests + TS + CSS + Docker + TWA). Preservar em tag/branch histórica ou mover para fora do repo se não precisar no working tree. |
| `index.html`, `css/styles.css`, `js/` (`5` scripts), `views/` (`11` HTMLs) | `~128 KB` | Protótipo Web v2 (Ollama/WebGPU) substituído pelo app nativo `verbum-native/`. Candidato claro a remoção ou pasta `archive/web_v2/` após confirmação do Felipe. |
| `modelos_duolingo/` (`7 PNGs`), `modelos_hub_jogos/` (`2 PNGs`) | `~2,4 MB` | Mockups/referências visuais de UI que inspiraram o design Compose. Manter apenas se servirem de referência visual, ou arquivar fora do repo. |
| `prints_ia_localoffline/` (`7 JPGs + 26 ANALISADO_* + 1 TXT`) | `5,5 MB` | Prints antigos de testes iniciais com Llama/PocketPal no celular. Evidência histórica; mover para pasta de arquivos históricos se quiser limpar a raiz. |
| `docs_prompts/promptnovoappverbum.txt` | `16 KB` | Prompt histórico que originou a arquitetura inicial MediaPipe Gemma 270M + ASAG. Arquivar ou remover se desejar raiz limpa. |
| `MANUAL.md`, `README.md`, `docs/HARDWARE_REQUIREMENTS.md` | `~10 KB` | Descrevem protótipo web (`views/*.html`), WebGPU `32 KB` e regras antigas (`<=300 linhas`, Llama 3.2 1B). Atualizar `README.md` apontando para `verbum-native/` e `docs/MAPA_DO_QUEBRA_CABECA.md`. |

### C) Scripts e JSONLs antigos em `tools/`

- **MANTER (Núcleo Plug-and-Play Ativo + Corpus 40):** `build_knowledge_db.py`, `build_passage_embeddings.py`, `export_mdeberta_selective_int8.py`, `domain_packs/__init__.py`, `domain_packs/bom_samaritano_pack.py`, `bom_samaritano_corpus_40.json`.
- **PRESERVAR / MOVER PARA `tools/archive/` (Evidência Científica da `Matriz.pdf` Apêndice B & `asag_stress_report_motog30.md`):**
  `stress_dataset_32.json`, `asag_model_battle.py`, `asag_model_battle_results.json` (`496 KB`), `generate_stress_report.py`, `domain_packs/semeador_pack.py`, e os 6 logs reais do Moto G30 (`stress_baseline_motog30.jsonl`, `stress_algov2_minilm_motog30.jsonl`, `stress_algov2_mdeberta_int8_motog30.jsonl`, `stress_v3_shortcircuit_mdeberta_motog30.jsonl`, `semeador_metamorphic_motog30.jsonl`, `professor_redteam_motog30.jsonl`). *Não deletar sem preservar a evidência em relatório/arquivo.*
- **DESCARTÁVEIS / LIMPEZA IMEDIATA (quando liberado):**
  - `tools/benchmark_nli_asag.py` (`602L`) — script preliminar da Fase 3 (apenas MiniLMv2 em 19 casos, **0 referências**, superado por `asag_model_battle.py`).
  - `tools/__pycache__/` e `tools/domain_packs/__pycache__/` — cache Python `.pyc` ignorado pelo `.gitignore`.

---

## Bloco 4 — Receita Plug-and-Play para Replicar Idêntico no BioBlocks

> **Regra de ouro:** **4 arquivos que você cria/troca · 0 arquivos do motor (`engine/`) alterados.**

### Os 4 passos exatos (ex.: `bioblocks_glicolise`)

1. **Criar o Pack de Grafo & Passagens em Python** $\rightarrow$ `tools/domain_packs/bioblocks_glicolise_pack.py`
   Exporte exatamente `PACK_ID`, `METADATA` (com `expected_counts`, `fts_queries`, `ppr_test`, `bfs_tests`), `PASSAGES`, `NODES` (`nome, tipo, aliases|...`) e `EDGES` (`origem, destino, relacao, peso, referencia`).
2. **Gerar o novo Banco SQLite/FTS5** $\rightarrow$ `verbum-native/app/src/main/assets/conhecimento.db`
   ```bash
   python3 tools/build_knowledge_db.py --pack bioblocks_glicolise
   ```
   *(O próprio script valida contagens, FTS5, PPR e BFS antes de gravar e imprimir o SHA-256 — o app sincroniza o banco automaticamente na próxima abertura via `.sha256`.)*
3. **Regenerar os Vetores `int8` das Passagens** $\rightarrow$ `verbum-native/app/src/main/assets/vetores_passagens_int8.bin`
   ```bash
   python3 tools/build_passage_embeddings.py
   ```
   *(Gera o cabeçalho `"VEMB"` alinhado ao novo `conhecimento.db`.)*
4. **Criar o Domain Pack Kotlin e virar a chave de 1 linha** $\rightarrow$
   - Crie `verbum-native/app/src/main/java/com/example/verbum/domain/BioBlocksGlicoliseDomainPack.kt` implementando `MicroWorldDomainPack` (questões, rubricas $\sum w_i = 10$, chips de Raio-X e `createFallbackGraph()`).
   - Em `verbum-native/app/src/main/java/com/example/verbum/domain/MicroWorldDomainPack.kt`, altere apenas **1 linha**:
     ```kotlin
     var current: MicroWorldDomainPack = BioBlocksGlicoliseDomainPack
     ```

### Cuidados específicos de Bioquímica (Checklist rápido)
- **Aliases químicos estritos (`grafo_nos.aliases`):** nunca misturar estados redox/fosforilação no mesmo nó (`NAD+` separado de `NADH`; `ATP` separado de `ADP`/`AMP`; manter variantes como `glicose-6-fosfato|g6p`, `pfk-1|fosfofrutoquinase-1`).
- **Arestas causais:** usar `CATALISA`, `CONVERTE_EM`, `CONSOME`, `PRODUZ`, `INIBE`, `ATIVA` e `SUCEDIDO_POR` na ordem metabólica para o verificador topológico agir automaticamente.
- **Chat Mentor:** se o `ChatMentor` também for usado no BioBlocks, lembre-se de limpar/atualizar `suggestedQuestions`, `challenges` e a referência a `BiblicalKnowledgeEngine` (Bloco 3A) para que as dúvidas caiam 100% no `conhecimento.db` bioquímico.
