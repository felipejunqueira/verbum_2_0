# Arquitetura Neuro-Simbólica & Orbis-4: Do Edge ao Servidor Local

> **LIVRO MATRIZ · 03 DE DEZEMBRO DE 2026** | **UFABC · ECOSSISTEMA DE IA LOCAL**
>
> **Subtítulo:** Guia Vivo de Engenharia, Arquitetura, Precedentes PIPE e Estratégia Tecnológica — Frente A → Frente B
>
> **Sinopse:** Obra viva de referência central do nosso ecossistema de IA local. Projetada para ser lida em um dia, traduzir jargões no ponto de uso, registrar por que descartamos becos sem saída, servir como contexto completo para IAs e guiar a transferência tecnológica dos laboratórios acadêmicos (**Verbum** e **BioBlocks**) para o veículo comercial (**Orbis-4 / Orbstech**) e o fomento **PIPE/FAPESP**.
>
> - **Autoria:** Gabriel Frigo & Felipe Junqueira (UFABC)
> - **Fonte original:** Fonte única de verdade modular em LuaLaTeX com `Makefile` POSIX portável (`Matriz.pdf`, compilado em `03/12/2026`)
> - **Metadados PDF (`main.tex`):** Título: *Arquitetura Neuro-Simbólica e Orbis-4: Do Edge ao Servidor Local* · Autores: *Gabriel Frigo e Felipe Junqueira* · Assunto: *Livro Matriz — Guia Vivo de Engenharia, Arquitetura, Precedentes PIPE e Estratégia Tecnológica*

---

## Sumário

- [Prefácio: Como Funciona Este Livro Matriz](#prefácio-como-funciona-este-livro-matriz)
- [Capítulo 1: A Deriva Temporal e o Vetor Normal](#capítulo-1-a-deriva-temporal-e-o-vetor-normal)
- [Capítulo 2: Do Sistema de IA Ideal ao Muro do Hardware Popular](#capítulo-2-do-sistema-de-ia-ideal-ao-muro-do-hardware-popular)
- [Capítulo 3: Compound AI, Busca Híbrida e Grafo de Conhecimento](#capítulo-3-compound-ai-busca-híbrida-e-grafo-de-conhecimento)
- [Capítulo 4: Julgamento Lógico (NLI), Redação Controlada e Orquestração](#capítulo-4-julgamento-lógico-nli-redação-controlada-e-orquestração)
- [Capítulo 5: Verbum: O Campo de Provas no Celular de Entrada](#capítulo-5-verbum-o-campo-de-provas-no-celular-de-entrada)
- [Capítulo 6: BioBlocks: Portabilidade para Bioquímica e Visão no Servidor](#capítulo-6-bioblocks-portabilidade-para-bioquímica-e-visão-no-servidor)
- [Capítulo 7: Orbis-4 Sincronizada e o 1º Produto (Direito Trabalhista)](#capítulo-7-orbis-4-sincronizada-e-o-1º-produto-direito-trabalhista)
- [Capítulo 8: Precedentes PIPE/FAPESP Comparáveis à Orbis-4](#capítulo-8-precedentes-pipefapesp-comparáveis-à-orbis-4)
- [Capítulo 9: Nossa Estratégia PIPE, Metodologia da Dupla e Radar de Rota](#capítulo-9-nossa-estratégia-pipe-metodologia-da-dupla-e-radar-de-rota)
- [Apêndice A: Algoritmos Conceituais e Pseudocódigo de Referência](#apêndice-a-algoritmos-conceituais-e-pseudocódigo-de-referência)
- [Apêndice B: Diário Experimental e Benchmarks Empíricos](#apêndice-b-diário-experimental-e-benchmarks-empíricos)
- [Apêndice C: Glossário Unificado e Notação](#apêndice-c-glossário-unificado-e-notação)
- [Apêndice D: Referências Científicas e Links de Ecossistema](#apêndice-d-referências-científicas-e-links-de-ecossistema)
- [Checklist de Conformidade Obrigatória (Auditoria Verbum → BioBlocks)](#checklist-de-conformidade-obrigatória-auditoria-verbum--bioblocks)

---

## Prefácio: Como Funciona Este Livro Matriz

> **Prefácio · Livro Matriz** | **03/12/2026 · Fonte Única de Verdade**
>
> *Por que escrevemos esta obra viva, quais fronteiras nunca podem ser misturadas e os quatro vetos permanentes que protegem o texto contra obsolescência*

Este livro não é um relatório burocrático de iniciação científica, nem um quadro de tarefas atrasadas, nem um prompt disfarçado para máquina. Ele é o nosso **Livro Matriz**: um texto livre, direto e autocontido que amarra em cadeia causal tudo o que descobrimos, testamos, descartamos e planejamos para o nosso ecossistema de Inteligência Artificial local.

### Os Quatro Papéis Simultâneos Desta Obra

1. **Contar a cadeia causal (não um backlog):** explica *por que* cada ideia nasceu, o que quebrou na prática e como uma descoberta puxou a seguinte — sem transformar a leitura em diário de datas ou lista de pendências.
2. **Onboarding em um dia:** se alguém novo entrar no projeto amanhã — ou se nós mesmos ficarmos de dois a cinco meses afastados e esquecermos detalhes — basta ler este livro de ponta a ponta para sair exatamente com a mesma mentalidade e vocabulário da dupla.
3. **Contexto portátil completo para IAs:** em vez de subir repositórios inteiros e dezenas de documentos desconexos a cada conversa nova, basta anexar este único PDF para que qualquer agente entenda nossas fronteiras, o que já descartamos e para onde estamos indo.
4. **Espelho de perspectiva e correção de rota:** enxergar passado, presente e futuro sincronizados no mesmo texto revela imediatamente qualquer descompasso antes que vire retrabalho.

### Constituição Editorial: Princípio de Antifragilidade e os Quatro Vetos

Este livro segue o modelo mental de um **Livro de Engenharia Viva para Onboarding**: assim como um engenheiro sênior que senta ao lado de quem entra no projeto para explicar a história, o *porquê* das decisões de design, os caminhos descartados e as armadilhas que não constam em manuais oficiais, o Livro Matriz registra exclusivamente o **contexto durável** (teoria, cadeia causal, arquitetura, trade-offs e descobertas empíricas não óbvias).

O ciclo de atualização é atemporal e orientado a marcos reais: avançamos na frente ativa (experimentos, código, validações ou conversas técnicas), consolidamos apenas descobertas que alteram o modelo mental ou a arquitetura e atualizamos a cadeia causal preservando integralmente as fronteiras abaixo. Para impedir que autores ou agentes futuros introduzam ruído frágil em revisões seguintes, vigoram **quatro vetos permanentes**:

1. **Veto 1 — Zero bastidor editorial ou changelog:** nunca incluir tabelas de histórico de versões, notas de diagramação, receitas de compilação ou plataformas de armazenamento no miolo do livro; esse registro pertence ao controle de versão do repositório.
2. **Veto 2 — Zero detalhes voláteis de implementação:** nomes literais de arquivos, repositórios na prosa, classes, funções, variáveis e refatorações rotineiras pertencem exclusivamente aos repositórios Git (ou notebooks externos listados no [Apêndice D](#apêndice-d-referências-científicas-e-links-de-ecossistema)).
3. **Veto 3 — Zero contagens vivas fora de experimentos datados:** números de benchmarks concluídos e datados (como os do [Apêndice B](#apêndice-b-diário-experimental-e-benchmarks-empíricos)) são fatos históricos permanentes; já totais mutáveis de bases em crescimento (como quantos nós ou passagens existem hoje em um banco vivo) nunca são chumbados na prosa.
4. **Veto 4 — Fonte única para horizonte aberto (zero status efêmero espalhado):** nunca duplicar promessas de contato, status de conversa ou "ainda não feito" em tabelas do Prefácio ou no meio dos capítulos. Toda decisão viva em aberto concentra-se **exclusivamente** no Quadro-Radar do [Capítulo 9](#capítulo-9-nossa-estratégia-pipe-metodologia-da-dupla-e-radar-de-rota) — única seção assumidamente móvel da obra.

### Matriz de Fronteiras Rígidas

Um documento quase todo certo, mas com poucas imprecisões escondidas, gera dor de cabeça séria meses depois. As duas tabelas abaixo cravam as fronteiras que **nunca** podem ser confundidas, nem por humanos nem por IAs.

| Pessoa | Vínculo | Escopo Exato no Ecossistema |
| :--- | :--- | :--- |
| **Prof. João Gois** | Computação Gráfica (UFABC) | Interlocutor técnico sobre IA local em servidor (biodiversidade), família Gemma 4 e PIPE/FAPESP; destacou o desafio de orquestração dos pilares técnicos. **Não** orienta o BioBlocks. |
| **Prof. Luciano** | Bioquímica / BioBlocks (UFABC) | Responsável acadêmico pelo BioBlocks. Forneceu rubricas e 50 respostas simuladas; citou antes um caso de molécula em PIPE. |
| **Gabriel Frigo** | Coautor / Engenharia (UFABC) | Arquitetura neuro-simbólica, Orbis-4 e estratégia PIPE. É ateu e trata o Verbum estritamente como laboratório técnico. |
| **Felipe Junqueira** | Coautor / Engenharia (UFABC) | Parceiro no Verbum e no BioBlocks; conduziu os testes no Moto G30. Pretende levar o Verbum para uso educativo em sua igreja. |
| **Alexandre Greluk Szykman** | Mestre UFABC; CEO da Spandia | Ex-aluno do Prof. João Gois na UFABC; ex-CEO da HTW Games (MoveYou), aprovado em 2 PIPEs/FAPESP; referência prática de mentoria para PIPE. |
| **Gabriela Tavares** | Direito (UniSantos) · Direito Trabalhista | Namorada de Gabriel; cliente anjo de acesso direto para validar dores reais da 1ª vertical comercial da Orbstech (tabelas organizadas a partir de fotos/docs). |

| Entidade | Natureza | Onde Roda | Limites Rígidos |
| :--- | :--- | :--- | :--- |
| **Verbum** | Frente A (não comercial; igreja do Felipe) | 100% offline no Android (4 GB RAM) | IA atua só em chat fechado e corretor discursivo; múltipla escolha/imagem são determinísticas. Não é PIPE. |
| **BioBlocks** | Frente A (acadêmico UFABC; Prof. Luciano) | Híbrido: corretor local + servidor Gemma 4 | Escopo atual: corretor discursivo + visão planejada de moléculas desenhadas com guardrails anti-fraude (chat fechado é extensão portável futura). Não é PIPE. |
| **Orbis-4 / Orbstech** | Frente B (única frente comercial / PIPE) | Servidor local *on-premise* (LGPD) | Agnóstica de domínio (Direito Trabalhista é a 1ª vertical). Herda todo o arsenal da Frente A + Teoria Formal + Unix. |
| **Master/Slave** | Metodologia (Antigravity) | Fluxo de trabalho na IDE / agentes | Apenas processo de engenharia da dupla ([Capítulo 9](#capítulo-9-nossa-estratégia-pipe-metodologia-da-dupla-e-radar-de-rota)). Não é módulo do produto Orbis-4. |

### Mapa de Maturidade do Ecossistema

| Componente Técnico | Maturidade | Estado Factual Consolidado |
| :--- | :--- | :--- |
| **Verbum:** Corretor ASAG on-device (`mDeBERTa-v3` INT8 seletivo) | Validado em silício | Moto G30 (3,64 GB RAM): MAE 1,54–1,55, 0% falsos positivos críticos, RAM estável em $\approx 620$ MB sem vazamento. |
| **Verbum:** Grafo SQLite e subuniverso Semeador | Validado em silício | Subgrafo fechado da Parábola do Semeador (9 nós, 13/13 nos testes metamórficos no Moto G30) sobre banco SQLite embarcado. |
| **Verbum:** Feedback Estágio 2 no Tier 1 | Validado em silício | Templates dinâmicos sobre plano factual ($<2$ ms, 0% alucinação); `LFM2.5-350M` reprovado em português. |
| **BioBlocks:** Triagem ASAG e Estágio 1 Determinístico | Validado em dataset | 10 questões / 50 respostas do Prof. Luciano; Estágio 1 Determinístico (0 MB, MAE 1,38) + `OutputGuard` (100%). |
| **BioBlocks:** Gemma 4 em Bioquímica | Exploratório informal | Chat puro zero-shot sem banco nem log salvo com acerto integral; benchmark formal planejado. |
| **BioBlocks:** Visão de moléculas (Gemma 4) | Arquitetura planejada | Desenhada com guardrails anti-fraude contra texto no papel; sem protótipo formal validado ainda. |
| **Orbis-4 / Orbstech:** Direito Trabalhista | Planejado sincronizado | Tese de ago/2026 sincronizada com o arsenal neuro-simbólico; foco em eventos + tabelas de fotos/docs. |

---

## Capítulo 1: A Deriva Temporal e o Vetor Normal

> **Capítulo 1 · Norte Estratégico** | **Passado → Presente → Futuro**
>
> *Por que documentos escritos em momentos diferentes entram em conflito — e como sincronizamos tudo em uma única linha de transferência tecnológica*

> **Mapa do capítulo:** Este capítulo explica por que nossos documentos de agosto a dezembro de 2026 divergiram, fixa a regra de precedência temporal e estabelece a linha de transferência tecnológica Frente A → Frente B → PIPE.

> **[O Problema · O Sintoma dos Softwares Fora de Sincronia]**
> Entre agosto e o início de dezembro de 2026, avançamos rápido em chats paralelos no celular, experimentos locais e repositórios distintos. O resultado foi uma patologia clássica de projetos intensos: planos futuros escritos no passado (como a concepção inicial da Orbis-4 em agosto/2026) passaram a conviver com descobertas neuro-simbólicas de 30/11 a 02/12/2026, comportando-se como *softwares desvinculados que atualizam fora de sincronia*.

> **[Traduzindo os Termos · Vetor Normal e Deriva Temporal]**
> - **Deriva temporal:** quando um documento antigo continua sendo lido como verdade atual mesmo depois que testes mais novos derrubaram suas premissas.
> - **Vetor normal:** em geometria, é o vetor perpendicular que define a orientação exata de uma superfície. No projeto, manter o "vetor normal" significa garantir que, mesmo mergulhando em detalhes de código por semanas, nunca percamos a direção estratégica central.

### 1.1 A Cadeia Causal em Quatro Atos

Em vez de encarar nossos arquivos antigos como contradições irreconciliáveis, basta lê-los na ordem causal em que aconteceram:

1. **Agosto de 2026 — A Tese da Orbis-4:** nas férias da UFABC, concebemos uma empresa de IA local *on-premise* combinando modelos locais, teoria formal/matemática e utilitários Unix. Como nasceu antes da virada neuro-simbólica, trazia exemplos mais simples (RAG básico e geração de planilhas).
2. **30 de novembro de 2026 — O Choque do Celular:** tentando rodar um aplicativo bíblico 100% offline em um smartphone de 4 GB de RAM, vimos modelos generativos pequenos falharem feio em português. Diante dessa barreira, avaliamos três saídas técnicas: migrar toda a inferência para servidor, restringir o aplicativo a notas curadas em SQLite ou decompor o problema via **Compound AI Systems** e **IA Neuro-Simbólica**.
3. **01 de dezembro de 2026 — A Virada no Silício Real:** recortando o problema para um subuniverso isolado (Parábola do Semeador) e trocando o LLM monolítico por um Cross-Encoder NLI quantizado seletivamente (`mDeBERTa-v3`), o corretor discursivo funcionou com precisão e RAM estável no Moto G30. Em paralelo, consolidamos o repositório de triagem do BioBlocks com as rubricas do Prof. Luciano.
4. **02 de dezembro de 2026 — O Horizonte do Servidor e do PIPE:** a conversa de uma hora com o Prof. João Gois (Computação Gráfica — UFABC) sobre biodiversidade com IA em servidor, família Gemma 4 e o caminho do PIPE/FAPESP mostrou que projetos de computação com risco tecnológico genuíno são plenamente financiáveis.

> **[Pare e Pense (Antes de Olhar!) · Como Resolver Conflitos Entre Documentos Antigos e Novos?]**
> Imagine que um diagnóstico inicial pessimista conclua "desista de IA local no celular", mas um experimento posterior prove que um Cross-Encoder NLI rodou sem vazar memória no Moto G30. Ou que o plano da Orbis-4 de agosto/2026 cite apenas "RAG simples". Devemos jogar fora o plano antigo ou atualizar o arsenal dentro dele?
>
> **Dica:** Pense na diferença entre a *tese de negócio* (que continua válida) e a *pilha tecnológica* (que evoluiu drasticamente em novembro/dezembro).

**Sacada central:** aplicamos uma **regra estrita de precedência temporal**. Descobertas empíricas mais recentes prevalecem sobre diagnósticos pessimistas anteriores — e a Orbis-4 não é abandonada nem desconectada: ela é **sincronizada**, herdando todo o arsenal neuro-simbólico amadurecido nos laboratórios da Frente A.

### 1.2 A Linha de Transferência Tecnológica: Frente A → Frente B

Misturar um aplicativo religioso ou um projeto de extensão universitária com uma proposta empresarial ao PIPE seria um erro estratégico. Separar claramente **campo de provas** e **veículo comercial** resolve esse impasse e cria uma vantagem enorme: dominamos a engenharia difícil sem pressão comercial na Frente A e transferimos tudo pronto para a Frente B em 2027 (em execução sequencial com sobreposição controlada).

```mermaid
flowchart LR
    fa["FRENTE A\nLaboratórios Não Comerciais\nVerbum (Edge Mobile)\n& BioBlocks (UFABC)"]
    fb["FRENTE B\nOrbis-4 / Orbstech\nServidor On-Premise\n1ª Vertical: Direito Trabalhista"]
    pipe["FOMENTO PIPE\nFAPESP Fase 1 (2027)\nDesafio Tecnológico\nAuditável e Comerciável"]

    fa -->|"Arsenal\nNeuro-Simbólico"| fb
    fb -->|"Veículo\nComercial"| pipe
```

*Figura 1.1: Transferência tecnológica do ecossistema: a Frente A valida algoritmos no limite físico sem pressão comercial; a Frente B converte o núcleo em produto on-premise elegível ao PIPE/FAPESP.*

> **[Cola Mental em 3 Linhas]**
> 1. Planos antigos fora de sincronia viram armadilha: na nossa regra de precedência, evidência empírica mais recente sempre vence.
> 2. Frente A (Verbum e BioBlocks) é laboratório não comercial; Frente B (Orbis-4) é o único veículo comercial e candidato ao PIPE.
> 3. A execução em 2027 é sequencial com sobreposição: primeiro dominamos o arsenal na Frente A, depois portamos e expandimos para a Frente B.

---

## Capítulo 2: Do Sistema de IA Ideal ao Muro do Hardware Popular

> **Capítulo 2 · Do Ideal ao Choque Físico** | **Raciocínio Socrático · Edge vs. Servidor**
>
> *As 13 peças da IA em produção, o que quebrou quando testamos RAG simulado com o Gemini em modelos pequenos e a virada conceitual que salvou o projeto*

> **Mapa do capítulo:** Mapeia as 13 peças da IA em produção, reconstitui passo a passo o experimento de RAG simulado com o Gemini, mostra por que modelos pequenos falham em raciocínio cruzado e apresenta a virada para sistemas compostos + Gemma 4 no servidor.

### 2.1 As 13 Peças de um Sistema de IA em Produção

Antes de olhar para smartphones antigos, vale enxergar o mapa completo. Uma síntese muito feliz da comunidade *Beer and Code* mostra que transformar uma chamada solta de LLM em um agente real de produção exige **13 peças encadeadas**, onde cada peça existe para consertar um problema criado pela anterior:

| Peça em Produção | Que Problema Resolve | Equivalente no Nosso Ecossistema |
| :--- | :--- | :--- |
| 1. Janela de contexto | Limite de memória imediata do modelo. | Contexto travado (1024–2048 tokens no Edge). |
| 2. RAG | Evita depender da memória paramétrica. | SQLite híbrido + recuperação ancorada. |
| 3. Embeddings | Captura significado além de palavras literais. | `EmbeddingGemma 2` (Matryoshka `int8`). |
| 4. Banco vetorial | Armazena e busca vetores com rapidez. | Matriz binária `int8` + SQLite local. |
| 5. Tool calling | Permite acionar funções e cálculos externos. | Motores determinísticos / Unix na Orbis-4. |
| 6. Agente | Decide quais etapas ou ferramentas acionar. | Pipeline composto / orquestrador local. |
| 7. Structured output | Garante JSON válido sem quebrar parsers. | Esquemas rígidos + saída tabular validada. |
| 8. Streaming | Reduz latência percebida na interface. | Resposta progressiva no chat / servidor. |
| 9. Guardrails | Bloqueia desvios de tema e alucinações. | Trava de escopo + `OutputGuard` / anti-fraude. |
| 10. Prompt caching | Evita reprocessar prefixos repetidos. | Cache de contexto no servidor (Ollama). |
| 11. Fallback | Degradação segura quando a IA falha. | Templates limpos sobre plano factual. |
| 12. Evals | Impede regressões invisíveis ao mexer no sistema. | Suítes adversariais (32 casos G30; 50 BioBlocks). |
| 13. Observabilidade | Mostra exatamente qual peça falhou. | Logs por etapa (busca, grafo, NLI, RAM). |

### 2.2 A Sequência Socrática: Do RAG Simulado à Virada Conceitual

No início, nossa ideia parecia razoável: simplificar essa pilha ao máximo para caber em um smartphone Android de entrada ($\approx 4$ GB de RAM, teto de 1 GB para o app inteiro).

> **[Pare e Pense (Antes de Olhar!) · Como Fazer um Modelo Fraco Responder Perguntas Bíblicas Sem Alucinar?]**
> Suponha que você tem um celular modesto que só aguenta modelos abaixo de 500M ou 1B de parâmetros. Se você perguntar direto ao modelo "o que significa o mar em Daniel 7 e Apocalipse 13?", ele vai inventar teologia da própria cabeça. Qual é a primeira solução de engenharia que vem à mente antes mesmo de programar o aplicativo inteiro?
>
> **Dica:** Em vez de exigir que o modelo pequeno decore a Bíblia inteira, o que acontece se você buscar os versículos certos fora dele e injetar apenas os trechos relevantes no prompt?

**Sacada central (Tentativa 1 — RAG simulado com o Gemini):** em vez de perder dias programando o banco vetorial em SQLite no escuro, desenhamos a arquitetura do RAG e usamos o **Gemini** para simular o papel do backend recuperador — montando prompts limpos no formato *Pergunta + Contexto recuperado + Instrução* para testar os modelos pequenos diretamente no celular sem exigir que decorassem nada.

> **[Alerta de Pegadinha · Por que o RAG Simples Quebrou em Modelos Pequenos?]**
> Em fatos diretos de 1 ou 2 trechos (como Daniel 6), modelos de $\approx 0{,}8$B a 1,7B até acertaram. Mas assim que a pergunta exigiu **raciocínio cruzado (*multi-hop*)** — onde uma passagem diz que o mar tem característica $X$, outra diz que águas são $Y$ e uma terceira conecta com $Z$ — os modelos pequenos colapsaram. Eles não conseguem cruzar $X + Y + Z$ em português. Pior: cada vez que tentávamos "consertar" apertando o prompt, pequenas mudanças de redação derrubavam cinco modelos ao mesmo tempo, transformando quase toda pergunta real de usuário em um *corner case* fatal.

> **[Pare e Pense (Antes de Olhar!) · Se o Modelo Pequeno Falha em Analisar, Qual Deve Ser o Único Papel Dele?]**
> Como estudantes de Ciência da Computação na universidade, aceitar a derrota e jogar tudo na nuvem seria o caminho mais raso. Olhe para o padrão que emergiu nos testes: o modelo pequeno conseguia montar frases razoáveis em português, mas errava sempre que precisava *comparar, cruzar ou julgar fatos*. Se você **proibir** o LLM pequeno de fazer análise, quem assume o trabalho pesado de raciocínio?
>
> **Dica:** Pense fora da caixa "LLM faz tudo": que estruturas computacionais — tanto *determinísticas* quanto de *Machine Learning que não são LLM* — sabem buscar, conectar relações e julgar contradições com muito menos memória?

**Sacada central (A Virada Arquitetural):** quanto menor o LLM, **melhor ele serve apenas para redigir e pior ele serve para analisar**. Toda a análise precisa sair do LLM e migrar para um sistema composto com duas famílias de especialistas:

- **Estruturas determinísticas:** SQLite FTS5 (busca lexical), Grafos de Conhecimento + PageRank personalizado (conexões multi-hop), fórmulas de rubrica, validadores de saída e templates estruturados.
- **Modelos probabilísticos / Machine Learning não-LLM:** modelos de *embedding* (busca vetorial) e **Cross-Encoders NLI** bidirecionais (julgamento lógico de implicação vs. contradição).

### 2.3 Runtime no Edge vs. Régua de Ouro no Servidor (Gemma 4 e Horizonte Gemma 5)

Nessa mesma jornada descobrimos dois fatos complementares sobre infraestrutura:

1. **O runtime importa tanto quanto o modelo:** no mesmo smartphone em que o `Google AI Edge Gallery` (`LiteRT-LM`) travava com 555 MB (`Gemma 3 1B`) por buffers fixos e sofria do bug de estado `#3165`, o `PocketPal AI` (`llama.cpp` / `GGUF`) rodou modelos de 1,05 GB a 1,3 GB graças ao controle fino de contexto (`n_ctx`).
2. **Gemma 4 como régua de ouro no servidor:** rodando localmente no PC via Ollama, o [Gemma 4 E2B](https://ollama.com/library/gemma4) entregou zero alucinação e fidelidade absoluta nas mesmas perguntas proféticas em que cinco modelos de celular falharam. E isso abre uma perspectiva empolgante para um eventual **Gemma 5**: se a próxima geração continuar focada em execução local (sem virar apenas um gigante exclusivo de data center), tende a pressionar fortemente toda a concorrência local — deixando espaço prático apenas para modelos especializados muito menores.

> **[Por que Não Usamos Isso Aqui? · Caminhos Já Testados e Descartados (Não Reinventar!)]**
> - **LLMs monolíticos sub-500M para RAG/exegese em PT-BR** (`Gemma 3 270M`, `LFM2.5-230M`, `LFM2.5-350M`): alucinam números, esquecem metade da pergunta e quebram em português.
> - **Fine-tuning (LoRA) como "cura mágica" de raciocínio em sub-500M:** melhora formato JSON ou tom, mas não amplia memória de trabalho nem compreensão de leitura.
> - **Prompt engineering infinito sobre RAG cru:** transforma casos normais em *corner cases* frágeis.
> - **Modelos experimentais sem ecossistema PT-BR/mobile estável:** `PrismML Bonsai` (1-bit dependente de NPU topo), `BitNet b1.58` (PT fraco), `SmolLM2` e `Granite 4.0 350M`.

> **[Cola Mental em 3 Linhas]**
> 1. Simular o RAG com o Gemini economizou dias e provou rápido: LLMs pequenos não cruzam fatos espalhados ($X + Y + Z$).
> 2. Regra de ouro: quanto menor o LLM, mais ele deve apenas redigir; toda análise migra para estruturas determinísticas e ML não-LLM.
> 3. No celular usamos decomposição neuro-simbólica severa; no servidor local, o Gemma 4 (e futuro Gemma 5) eleva drasticamente o teto.

---

## Capítulo 3: Compound AI, Busca Híbrida e Grafo de Conhecimento

> **Capítulo 3 · Arsenal Técnico I** | **Compound AI · Recuperação & Grafo**
>
> *Como o motor encontra evidências literais e semânticas e navega relações multi-hop sem alucinar*

> **Mapa do capítulo:** Abre o Arsenal Neuro-Simbólico apresentando o paradigma *Compound AI Systems*, a visão macro das seis engrenagens e o mergulho mecânico nas duas primeiras camadas de memória: busca híbrida compacta (`FTS5/BM25` + Matryoshka `int8` + `RRF`) e navegação em grafo com *Personalized PageRank* (*HippoRAG*).

Em fevereiro de 2024, pesquisadores do *Berkeley Artificial Intelligence Research* (BAIR) formalizaram o movimento que redefiniu a engenharia de IA moderna: o deslocamento dos modelos monolíticos para os **Compound AI Systems** (Zaharia et al., 2024). A tese central é direta: **qualidade de estado da arte nasce do design de sistemas que combinam modelos menores e especializados de IA com código determinístico, algoritmos clássicos, bancos de dados e verificadores simbólicos — não apenas de inflar uma única rede neural**.

> **[Traduzindo os Termos · O Vocabulário da Arquitetura Composta]**
> - **IA Neuro-Simbólica:** une redes neurais (que cuidam de **percepção/visão** e linguagem natural flexível) a estruturas simbólicas e regras determinísticas (grafos, SQL e matemática exata que garantem raciocínio lógico sem alucinar).
> - **Embedding vs. Embedded:** *Embedding* é mapear texto ou imagem para um vetor numérico denso visando busca por significado (ex.: `EmbeddingGemma 2`); *Embedded* significa rodar embarcado dentro de um dispositivo físico.
> - **Cross-Encoder NLI / ASAG:** em vez de gerar texto como um LLM, é um encoder compacto que lê premissa e hipótese juntas com atenção bidirecional para classificar implicação (*Entailment*), contradição (*Contradiction*) ou neutralidade (*Neutral*).
> - **Realização de Superfície (*Surface Realization*):** restringir o redator a verbalizar em português claro apenas os fatos que o motor simbólico já validou.

```mermaid
flowchart LR
    n1["1. Entrada do Usuário\nPergunta aberta ou\nresposta discursiva"]
    n2["2. Busca Híbrida (SQLite)\nFTS5 (BM25) + Matryoshka int8\n+ Fusão RRF"]
    n3["3. Grafo + PPR (HippoRAG)\nNavegação multi-hop em CPU\n(<30 ms) e prova de pontes"]
    n4["4. Juiz NLI Bidirecional\nmDeBERTa-v3 INT8 seletivo\nProposições Atômicas -> Nota"]
    n5["5. Realização de Superfície\nTemplate Dinâmico (Edge) ou\nMini-LLM / Gemma 4 controlado"]
    n6["6. OutputGuard / Best-of-N\nFiltra contradições e garante\ndegradação segura"]
    g1["Guardião de Memória (Mutex / Swap Sequencial): no Edge (4 GB RAM), apenas um motor neural permanece carregado por vez"]

    n1 --> n2 --> n3 --> n4 --> n5 --> n6
    n4 -.-> g1
    n5 -.-> g1
```

*Figura 3.1: Pipeline Compound AI Neuro-Simbólico: este capítulo detalha as engrenagens 2 e 3 (memória híbrida e grafo); o [Capítulo 4](#capítulo-4-julgamento-lógico-nli-redação-controlada-e-orquestração) detalha as engrenagens 4 a 6 e a orquestração completa.*

### 3.1 Busca Híbrida Compacta: FTS5/BM25, Matryoshka `int8` e RRF

> **[Pare e Pense (Antes de Olhar!) · Por que Não Usar Apenas Busca Vetorial ou Apenas Palavras-Chave?]**
> Se um advogado busca "art. 477 da CLT" ou um estudante busca "Daniel 8:14", a busca vetorial pura pode trazer trechos semanticamente parecidos com números trocados. Já se alguém pergunta sobre "enzima travada por excesso de ATP" sem escrever "inibição alostérica", a busca literal por palavras-chave retorna zero. Como fundir os dois mundos se o score BM25 é ilimitado e o cosseno vetorial varia em $[-1, 1]$?
>
> **Dica:** Em vez de somar pontuações de escalas incompatíveis, descarte os scores brutos e combine apenas a *posição* (1º, 2º, 3º lugar) que cada documento alcançou em cada lista!

#### 3.1.1 Complementaridade Mecânica: BM25 vs. Bi-Encoder Vetorial

Os dois buscadores resolvem falhas exatamente complementares e vivem dentro do mesmo banco SQLite embarcado:

- **Busca Lexical (`SQLite FTS5 / BM25`):** opera sobre índice invertido com normalização de acentos. Diferente de uma contagem ingênua de palavras, o **BM25** aplica *saturação de frequência de termo* (repetir a mesma palavra dez vezes não multiplica o score por dez) e *normalização pelo comprimento do trecho* (documentos longos não vencem apenas por terem mais texto). Ele é imbatível em códigos de artigos, siglas, nomes próprios e números exatos.
- **Busca Semântica (Bi-Encoder [EmbeddingGemma 2](https://ollama.com/library/embeddinggemma-2)):** codifica cada passagem da base *offline* em um vetor denso e, na hora da consulta, codifica a pergunta separadamente para medir proximidade por produto escalar. Essa separação garante busca em milissegundos sobre índices pré-calculados, mas cobra um preço estrutural: ao comprimir uma frase inteira em um único vetor independente, o Bi-Encoder captura sinônimos e paráfrases com folga, porém perde precisão cirúrgica sobre negações e trocas sutis de ordem (motivo pelo qual *não* serve como juiz lógico, como veremos no [Capítulo 4](#capítulo-4-julgamento-lógico-nli-redação-controlada-e-orquestração)).

#### 3.1.2 Intuição da Matryoshka (MRL) e Quantização Linear `int8`

Armazenar milhares de vetores em 768 dimensões com precisão `float32` consome $768 \times 4 = 3.072$ bytes por trecho e sobrecarrega o barramento de memória de CPUs modestas. Resolvemos isso em dois golpes geométricos ortogonais:

1. **Matryoshka Representation Learning (MRL):** em um modelo comum, a informação semântica fica espalhada de forma arbitrária por todas as 768 coordenadas — cortar o vetor ao meio destrói o significado. Modelos treinados com perda aninhada (*Matryoshka*, como o `EmbeddingGemma 2`) otimizam simultaneamente prefixos de tamanho crescente ($64, 128, 256, 768$). Na prática, isso força a rede a concentrar os eixos semânticos mais discriminativos nas primeiras dimensões (análogo a uma ordenação por componentes principais aprendida de ponta a ponta), permitindo truncar **768d → 128d** ($6\times$ menor) com perda marginal de revocação.
2. **Quantização Linear `int8`:** com vetores unitários ($v_j \in [-1, 1]$), mapear cada coordenada para inteiro assinado de 8 bits em $[-127, 127]$ reduz o armazenamento em mais $4\times$ (de 32 para 8 bits). O ganho combinado chega a **$24\times$ de compressão** ($6\times$ de dimensão $\times$ $4\times$ de precisão: apenas 128 bytes por passagem!), e o produto escalar passa a rodar em aritmética inteira vetorizada diretamente na CPU.

#### 3.1.3 Por que o *Reciprocal Rank Fusion* (RRF) Usa $k = 60$

> **[Caixinha Autocontida · Quantização Matryoshka `int8` + Fusão RRF ($k = 60$)]**
> Para vetores normalizados em $d = 128$ dimensões e listas ranqueadas $\operatorname{rank}_r(d) \in \{1, 2, \dots\}$:
>
> $$v_j^{(q)} = \operatorname{clip}\!\big(\operatorname{round}(127 \cdot v_j), -127, 127\big) \qquad \Big| \qquad \operatorname{RRF}(d) = \displaystyle\sum_{r \in \{\text{BM25},\, \text{Vetorial}\}} \frac{1}{k + \operatorname{rank}_r(d)}$$
>
> **A intuição do amortecedor $k = 60$:** se usássemos $k = 0$ (isto é, $1/\operatorname{rank}$), um documento em 1º lugar numa lista ruidosa ganharia $1{,}00$ ponto — mais do que um documento sólido que ficou em 2º lugar nas *duas* listas ($0{,}50 + 0{,}50$). Com $k = 60$, um 1º lugar isolado vale $1/61 \approx 0{,}0164$, enquanto um documento consistente em 5º lugar nos dois buscadores soma $2/65 \approx 0{,}0308$ e assume a liderança. O parâmetro $k$ amortece picos isolados e premia consenso sem exigir calibração frágil de pesos por domínio.

### 3.2 Grafo de Conhecimento e Personalized PageRank (HippoRAG)

A busca híbrida encontra passagens que falam diretamente dos termos da pergunta, mas esbarra em um limite estrutural quando a resposta depende de conectar fatos distribuídos em trechos separados (*multi-hop*): se a passagem A liga $X \rightarrow Y$ e a passagem B liga $Y \rightarrow Z$, uma pergunta que cita apenas $X$ e $Z$ pode deixar $Y$ fora do topo da busca vetorial.

#### 3.2.1 Desacoplamento Offline vs. Online

Inspirado no *HippoRAG* (Gutiérrez et al., 2024), separamos radicalmente o custo de construção do custo de consulta:

- **Indexação Offline (paga uma única vez no servidor):** modelos maiores extraem triplas estruturadas $(\text{Entidade A}) \xrightarrow{\text{Relação}} (\text{Entidade B})$ vinculadas às passagens-prova originais e às tabelas de sinônimos/aliases. Tudo é gravado em tabelas relacionais leves dentro do mesmo SQLite embarcado.
- **Navegação Online (em tempo real na CPU local):** no momento da pergunta, não há nenhuma chamada a LLM para construir relações. O sistema ancora os termos da consulta nos nós correspondentes do grafo e propaga relevância em menos de $30$ ms na CPU (inclusive em smartphone de entrada).

#### 3.2.2 Mecânica do Personalized PageRank e Prova Negativa Topológica

> **[Caixinha Autocontida · Equação do Personalized PageRank (PPR) Sem Saltos]**
> Diferente do PageRank clássico da Web (que mede popularidade global uniforme), o PPR concentra o vetor de teleporte $\mathbf{p}$ ($\sum_i p_i = 1$) exclusivamente nos **nós âncora** identificados na pergunta atual:
>
> $$\mathbf{r}^{(t+1)} = \alpha \, \mathbf{M}\,\mathbf{r}^{(t)} + (1 - \alpha)\,\mathbf{p}$$
>
> Cada símbolo tem papel físico claro nas 15 a 25 iterações de potência:
> - **Matriz de transição $\mathbf{M}$ (normalizada por coluna):** a entrada $M_{ji} = w_{ij} / \sum_k w_{ik}$ representa a fração de relevância que flui do nó $i$ para o vizinho $j$. Dividir pelo grau de saída impede que nós genéricos superconectados ("hubs" vagos) sequestrem a pontuação.
> - **Tratamento de nós sem saída (*dangling nodes*):** quando um nó atingido não possui arestas de saída, sua massa não pode desaparecer (o que violaria $\sum_i r_i = 1$). Em cada iteração, a massa acumulada em nós sem saída é redistribuída de volta para o vetor de âncoras $\mathbf{p}$, preservando a conservação de probabilidade.
> - **Fator de amortecimento $\alpha \in [0{,}75,\, 0{,}85]$:** controla o alcance efetivo do passeio aleatório. Com $\alpha$ muito baixo, a massa fica presa nos nós iniciais e perde pontes de 2–3 saltos; com $\alpha$ próximo de $1$, o passeio deriva para longe da pergunta. Na faixa $[0{,}75,\, 0{,}85]$, a probabilidade de permanecer na vizinhança de 2 a 3 saltos domina, trazendo exatamente os nós-ponte necessários.

> **[Alerta de Pegadinha · O Poder Esquecido da Prova Negativa Topológica]**
> A maioria das arquiteturas RAG só pensa em como *encontrar* documentos. Em domínios rigorosos (estudo teológico fechado, bioquímica ou análise jurídica), saber **quando não existe conexão provada** é tão valioso quanto encontrar a resposta. Quando o PPR combinado com busca em largura limitada (BFS, máximo de 3 saltos) não encontra nenhum caminho válido entre dois conceitos no grafo, o sistema obtém uma **prova negativa determinística**: ele informa que a base não estabelece aquela relação, bloqueando a alucinação antes mesmo de acionar qualquer modelo generativo.

> **[Cola Mental em 3 Linhas]**
> 1. **FTS5/BM25** resolve precisão literal (artigos, siglas, números) e **EmbeddingGemma 2** resolve sinônimos; **Matryoshka `int8`** comprime vetores em $24\times$ e **RRF ($k=60$)** premia consenso sem calibrar escalas.
> 2. O grafo *HippoRAG* paga a extração offline uma única vez e navega pontes multi-hop em $<30$ ms na CPU via **PPR** com conservação de massa em *dangling nodes*.
> 3. Quando BFS/PPR não encontra caminho entre conceitos, a **prova negativa topológica** barra a alucinação deterministicamente na porta de entrada.

---

## Capítulo 4: Julgamento Lógico (NLI), Redação Controlada e Orquestração

> **Capítulo 4 · Arsenal Técnico II** | **NLI, Redação Controlada & Orquestração**
>
> *Como o sistema verifica fatos e contradições, redige sob guardrails e coordena as seis engrenagens dentro do envelope físico de hardware*

> **Mapa do capítulo:** Completa o Arsenal Neuro-Simbólico detalhando por que embeddings falham em contradições (Bi-Encoder vs. Cross-Encoder), a física da quantização seletiva INT8 no corretor ASAG, a realização de superfície com *Best-of-N*/`OutputGuard`, a orquestração das seis engrenagens com `Mutex` e o rastreamento ponta a ponta de Daniel 2.

Encontrar as passagens certas ([Capítulo 3](#capítulo-3-compound-ai-busca-híbrida-e-grafo-de-conhecimento)) resolve apenas metade do problema. Na segunda metade, o sistema precisa **julgar se uma afirmação implica ou contradiz a evidência**, **redigir uma resposta sem extrapolar o plano factual** e **coordenar todas as peças sem estourar a RAM ou a latência**.

### 4.1 Bi-Encoder vs. Cross-Encoder: Por que Embeddings Não Corrigem Contradições

> **[Pare e Pense (Antes de Olhar!) · Por que Não Avaliar Respostas Discursivas Apenas por Similaridade de Cosseno?]**
> Considere o gabarito: *"Babilônia foi sucedida pela Medo-Pérsia, depois pela Grécia e por Roma"*, e a resposta errada de um aluno: *"Babilônia foi sucedida pela Grécia, depois pela Medo-Pérsia e por Roma"*. As duas frases compartilham 100% das palavras e quase a mesma vizinhança semântica. O que um Bi-Encoder vetorial devolve?
>
> **Dica:** Como o Bi-Encoder transforma cada frase em um vetor isolado antes de compará-las, a similaridade de cosseno passa facilmente de $0{,}92$ — aprovando uma resposta historicamente invertida!

A diferença entre recuperar texto e julgar lógica está no momento em que as duas sequências interagem:

| Critério | Bi-Encoder (Busca Vetorial) | Cross-Encoder NLI (`mDeBERTa-v3`) |
| :--- | :--- | :--- |
| **Entrada** | Codifica texto $A$ e texto $B$ **separadamente** em dois vetores fixos. | Concatena `[CLS] Resposta [SEP] Proposição [SEP]` em uma única sequência. |
| **Interação** | Apenas produto escalar no final; tokens de $A$ nunca enxergam tokens de $B$. | **Atenção cruzada bidirecional** em todas as camadas entre cada palavra de $A$ e de $B$. |
| **Negações e ordem** | Alta similaridade mesmo com "não", troca de sujeito/objeto ou inversão cronológica. | Detecta contradição direta (*Contradiction*) vs. implicação (*Entailment*) vs. omissão (*Neutral*). |
| **Custo e papel** | $O(1)$ com índice pré-calculado; ideal para varrer milhares de passagens. | Mais caro por par; acionado cirurgicamente apenas sobre poucas proposições atômicas (3 a 8 por questão). |

```mermaid
flowchart TD
    subgraph A["A. Bi-Encoder (Busca Vetorial)"]
        direction TB
        a1["Resposta (A)"] --> e1["Encoder (A)"] --> v1["vetor v_A"]
        a2["Proposição (B)"] --> e2["Encoder (B)"] --> v2["vetor v_B"]
        v1 --> cos["cos(v_A, v_B): sem interação entre tokens\n(alta similaridade mesmo com inversão/negação)"]
        v2 --> cos
    end

    subgraph B["B. Cross-Encoder NLI (mDeBERTa-v3)"]
        direction TB
        b_in["[CLS] Resposta (A) [SEP] Proposição (B) [SEP]"]
        b_enc["Atenção Cruzada Bidirecional (Todas as Camadas)\ntokens de A <---> compara cada par <---> tokens de B"]
        b_out["(p_E, p_C, p_N): Entailment, Contradiction ou Neutral\n(detecta negações e inversões cronológicas)"]
        b_in --> b_enc --> b_out
    end
```

*Figura 4.1: Comparação estrutural entre Bi-Encoder (codificação isolada para busca rápida) e Cross-Encoder NLI (atenção cruzada conjunta sobre proposições atômicas).*

### 4.2 Corretor ASAG por Proposições Atômicas e Física da Quantização Seletiva

No corretor discursivo (*Automated Short Answer Grading*), cada questão é decomposta em proposições atômicas verificáveis $\{(P_i, w_i)\}$ com $\sum w_i = 10$. Em vez de pedir a um LLM generativo que "invente uma nota de 0 a 10", o **Cross-Encoder NLI** (`mDeBERTa-v3`, He et al., 2023) avalia cada par $(\text{Resposta}, P_i)$ e devolve probabilidades $(p_E, p_C, p_N)$, alimentando uma regra fechada e auditável.

> **[Caixinha Autocontida · Pontuação Determinística por Proposições Atômicas]**
>
> $$s_i = \begin{cases} +w_i, & \text{se } p_E \ge \tau_E \\ -\lambda\, w_i, & \text{se } p_C \ge \tau_C \\ 0, & \text{caso contrário} \end{cases} \qquad \Big| \qquad \text{Nota} = \max\!\left(0,\; \min\!\left(10,\; \sum_{i} s_i\right)\right)$$
>
> **Intuição dos parâmetros:** os limiares $(\tau_E, \tau_C)$ exigem confiança mínima antes de atribuir acerto ou erro, deixando casos ambíguos na zona neutra ($0$ ponto) em vez de chutar. Já o fator assimétrico de penalidade $\lambda > 0$ separa **omissão** (o aluno não mencionou $P_i \Rightarrow 0$) de **contradição explícita** (o aluno afirmou o oposto de $P_i \Rightarrow -\lambda w_i$), garantindo que erro conceitual ativo pese mais do que simples esquecimento.

> **[Alerta de Pegadinha · Por que a Quantização INT8 Genérica Colapsa o `mDeBERTa-v3`]**
> Baixar um `mDeBERTa-v3` quantizado de forma uniforme pela comunidade (322,7 MB) faz os logits colapsarem em *Neutral* e derruba a acurácia (MAE salta para 4,06). A causa-raiz é física: nas 12 projeções de saída das camadas *feed-forward* (*down-FFN*), poucas ativações isoladas apresentam **outliers de magnitude extrema**. Na quantização linear uniforme para INT8 (apenas 256 níveis inteiros), um único outlier estica o fator de escala da camada inteira, esmagando a distribuição normal das demais ativações em poucos baldes discretos — o que destrói a separação fina entre *Entailment* e *Contradiction* e satura acumuladores inteiros.
>
> **Solução (quantização seletiva, 383,9 MB):** manter em **FP32** apenas as projeções sensíveis (*down-FFN*, *pooler* e classificador final) e aplicar quantização **INT8 por canal com faixa reduzida** nas demais matrizes. O resultado preserva paridade estatística com o modelo FP16 de 533 MB cabendo confortavelmente em 4 GB de RAM.

### 4.3 Realização de Superfície, *Test-Time Compute / Best-of-N* e `OutputGuard`

Seguindo a arquitetura clássica de geração de linguagem natural de Reiter & Dale (2000), separamos estritamente o **Planejamento de Conteúdo** (decidir *o que* é verdadeiro, já fechado pelo Grafo/PPR e pelo NLI) da **Realização de Superfície** (decidir *como* escrever em português fluente). O redator nunca tem autoridade para criar fatos novos:

- **Edge restrito (4 GB RAM):** **Templates Dinâmicos Estruturados** preenchem o plano factual diretamente em $<2$ ms, com zero RAM adicional e zero risco de alucinação (eliminando a necessidade de mini-LLMs frágeis em português).
- **Hardware intermediário ou servidor local:** um redator neural (mini-LLM destilado ou Gemma 4) opera sob ***Test-Time Compute / Best-of-N*** (Snell et al., 2024). A lógica econômica é direta: em vez de pagar por um modelo gigante caro, geramos **2 a 3 rascunhos curtos baratos** condicionados ao plano factual e reaproveitamos o **próprio verificador NLI** já presente no sistema para pontuar cada candidato contra as evidências.
- **`OutputGuard` e degradação graciosa:** uma camada determinística final rejeita truncamentos, eco de prompt, loops ou qualquer rascunho cuja probabilidade de contradição exceda o limiar de segurança. Se nenhum dos $N$ rascunhos passar, o sistema degrada silenciosamente para o template estruturado determinístico — garantindo resposta útil e 100% fiel mesmo no pior caso.

### 4.4 Orquestração das 6 Engrenagens e Guardião de Memória (`Mutex`)

Um sistema composto com múltiplas peças só entrega previsibilidade quando o fluxo de dados e o orçamento de memória são explícitos. Na prática, o nosso motor executa **dois pipelines operacionais distintos** sobre a mesma base de engrenagens:

| Dimensão | Fluxo 1: Chat de Domínio Fechado | Fluxo 2: Corretor Discursivo (ASAG) |
| :--- | :--- | :--- |
| **Engrenagens ativas** | (1) Entrada → (2) Busca Híbrida (FTS5+MRL+RRF) → (3) Grafo/PPR → (5) Redação → (6) `OutputGuard` (+ NLI opcional no Best-of-N). | (1) Resposta do aluno → (3) Checagem simbólica de ordem/aliases (opcional) → (4) Cross-Encoder NLI → (5) Feedback → (6) `OutputGuard`. |
| **Engrenagens puladas** | Pula pontuação ASAG por rubrica (Engrenagem 4 entra só como filtro factual no Best-of-N). | Pula busca aberta na base inteira (Engrenagem 2), pois a questão e suas proposições atômicas já são conhecidas. |
| **Contrato entre estágios** | `{passagens_prova, subgrafo_ppr, prova_negativa}` → Plano Factual fechado → texto validado. | `{nota, acertos, erros, omissoes}` (Plano Factual estruturado) → feedback pedagógico. |
| **Envelope Edge (4 GB RAM)** | Swap sequencial via `Mutex`; pico $\approx 620$ MB; busca+PPR $<30$ ms; redação por template $<2$ ms. | Apenas `mDeBERTa-v3` INT8 seletivo em RAM ($\approx 620$ MB pico); inferência em poucos segundos + template $<2$ ms. |
| **Envelope Servidor Local** | Concorrência real em 64–128 GB unificada ou GPU dedicada; cache de contexto quente + Gemma 4 sob `Best-of-N`. | Lotes paralelos de correção + análise multimodal (visão de moléculas/tabelas) sem troca de sessão em disco. |

**Guardião de Memória (`Mutex` + Swap Sequencial):** no Edge de 4 GB, carregar simultaneamente o modelo de embedding, o Cross-Encoder NLI e um redator neural dispara o *OOM Killer* do sistema operacional. Por isso impomos uma invariante física estrita de **exclusão mútua**: um único motor neural reside em memória por vez; ao concluir seu estágio e serializar o contrato leve (passagens ou plano factual), a sessão é liberada antes de carregar a próxima. No servidor local (64–128 GB), essa trava relaxa naturalmente para execução concorrente com modelos residentes e cache de contexto aquecido, mantendo exatamente os mesmos contratos de dados entre os estágios.

> **[Passo a Passo Sem Saltos · Rastreamento Ponta a Ponta (Daniel 2)]**
> **Entrada do aluno:** *"A cabeça de ouro é Babilônia, depois veio Grécia, depois Medo-Pérsia e Roma."*
>
> **1. Segmentação e normalização:** o texto é quebrado em cláusulas curtas e normalizado (aliases: "Medo-Pérsia" $\leftrightarrow$ `Medo_Persia`).
>
> **2. Checagem simbólica no Grafo SQLite:** o motor consulta as arestas `SUCEDIDO_POR`: $\texttt{Babilonia} \rightarrow \texttt{Medo\_Persia} \rightarrow \texttt{Grecia} \rightarrow \texttt{Roma}$. Como a resposta colocou `Grecia` antes de `Medo_Persia`, a violação cronológica é registrada deterministicamente.
>
> **3. Julgamento NLI por proposição atômica:** o `mDeBERTa-v3` avalia cada $P_i$: $P_1$ (Cabeça de ouro = Babilônia) recebe *Entailment* alto ($+w_1$); $P_2$ (ordem dos impérios) sofre penalidade $-\lambda w_2$ pela contradição; $P_3$ e $P_4$ (metais completos e pedra/reino eterno) marcam *Neutral* (omissão $= 0$).
>
> **4. Plano Factual fechado:** `{nota: 2.5, acertos: [P1], erros: [ordem histórica], omissoes: [P3, P4]}`.
>
> **5. Realização de Superfície + OutputGuard:** no Moto G30, o template estruturado gera em $<2$ ms um feedback natural confirmando o acerto (Babilônia), corrigindo a inversão (Medo-Pérsia veio antes da Grécia) e listando o que faltou — sem nenhuma margem para alucinação histórica.

> **[Cola Mental em 3 Linhas]**
> 1. **Bi-Encoders** recuperam rápido mas sofrem com negações e trocas de ordem; **Cross-Encoders NLI** aplicam atenção cruzada bidirecional sobre proposições atômicas, exigindo **quantização seletiva INT8** (FP32 nas camadas *down-FFN*) para não colapsar por outliers.
> 2. **Realização de Superfície** separa o plano factual da redação: templates determinísticos ($<2$ ms) no Edge e **Best-of-N + `OutputGuard`** no servidor garantem degradação segura.
> 3. A orquestração opera em dois fluxos limpos (Chat Fechado vs. ASAG) sobre contratos explícitos, com **`Mutex`** no Edge (zero OOM) relaxando para concorrência real no servidor local.

---

## Capítulo 5: Verbum: O Campo de Provas no Celular de Entrada

> **Capítulo 5 · Frente A · Laboratório 1** | **Não Comercial · 100% Offline no Android**
>
> *Como a estratégia do subuniverso isolado e a troca para Cross-Encoder NLI provaram IA confiável rodando sem servidor em 4 GB de RAM*

> **Mapa do capítulo:** Delimita o escopo não comercial do Verbum no celular Android de entrada, explica a estratégia do subuniverso isolado (Parábola do Semeador, 9 nós) e sintetiza as lições dos testes reais no Moto G30.

> **[O Problema · Papel Exato do Verbum na Nossa Estratégia]**
> O **Verbum** (`1.0 → 2.0`) é o nosso primeiro laboratório técnico não comercial, rodando **100% offline** em smartphones Android de entrada (4 GB de RAM, teto de 1 GB). Felipe possui vínculo religioso e pretende levar o aplicativo para uso educativo na sua igreja; Gabriel é ateu e trata o projeto estritamente como campo de provas de engenharia para dominar IA neuro-simbólica em hardware extremo. O Verbum **não** é um projeto de PIPE/FAPESP.

### 5.1 Escopo Cirúrgico: Onde Entra IA e Onde Entra Código Comum

Uma disciplina que economiza centenas de megabytes de RAM é resistir à tentação de colocar IA em tudo:

- **100% Determinístico:** trilha gamificada estilo Duolingo, progresso local, leitura de versículos em SQLite, questões de múltipla escolha e associação de imagens.
- **Onde a IA atua:** estritamente em **(1) chat conversacional de domínio fechado** (ancorado no banco e no grafo, recusando temas fora do escopo) e **(2) corretor discursivo instantâneo**, avaliando respostas abertas com nota 0–10 e feedback formativo.

### 5.2 A Estratégia do Subuniverso Isolado (Parábola do Semeador)

> **[Pare e Pense (Antes de Olhar!) · Por que Não Começar Indexando os 31 Mil Versículos da Bíblia Inteira?]**
> Quando um corretor ou chat falha sobre um banco gigantesco, você não sabe se o defeito está na busca, na rubrica, no grafo ou no modelo neural. Como validar a engenharia antes de escalar o conteúdo?
>
> **Dica:** Pense em como se testa um compilador ou um algoritmo de grafos: primeiro você constrói uma instância minúscula onde consegue inspecionar cada nó e cada aresta a olho nu.

**Sacada central:** em vez de *vibe codar* para a Bíblia inteira, recortamos um **subuniverso isolado** — a **Parábola do Semeador** (Mateus 13:3–23) — modelado em um subgrafo enxuto de **9 nós** (`Semente`, `Beira_do_Caminho`, `Aves`, `Solo_Pedregoso`, `Raiz`, `Sol`, `Espinhos`, `Boa_Terra` e `Fruto`), integrado ao banco SQLite embarcado em expansão, que cobre também passagens narrativas e proféticas usadas na validação.

```mermaid
flowchart TD
    sem["1. Semente"]
    beira["2. Beira do Caminho"]
    pedra["4. Solo Pedregoso"]
    esp["7. Espinhos\nsufocam a planta (nó terminal)"]
    boa["8. Boa Terra"]
    aves["3. Aves"]
    raiz["5. Raiz (Rasa)"]
    fruto["9. Fruto (30/60/100×)"]
    sol["6. Sol"]

    sem -->|"cai em"| beira
    sem -->|"cai em"| pedra
    sem -->|"cai em"| esp
    sem -->|"cai em"| boa

    beira -->|"devoram"| aves
    pedra -->|"sem profundidade"| raiz
    raiz -->|"queima"| sol
    boa -->|"produz"| fruto
```

*Figura 5.1: Subgrafo fechado da Parábola do Semeador (9 nós exatos): instância mínima usada no Verbum para depurar busca híbrida, PPR/BFS e suíte metamórfica (13/13) no Moto G30.*

### 5.3 O Que Funcionou e O Que Foi Descartado no Moto G30

Os testes reais em hardware (Motorola Moto G30, Snapdragon 662, 3,64 GB de RAM, 32 casos adversariais cegos — detalhados no [Apêndice B](#apêndice-b-diário-experimental-e-benchmarks-empíricos)) produziram duas confirmações decisivas:

1. **Vitória do `mDeBERTa-v3` INT8 seletivo (383,9 MB):** derrubou o erro médio (MAE) de 2,61 (`MiniLMv2 FP16`) para **1,54–1,55**, manteve **0% de falsos positivos críticos** (zero aprovação indevida em contradições, lero-lero ou *prompt injection*), estabilizou a RAM em **$\approx 620$ MB sem vazamento** e gabaritou **13/13** na suíte metamórfica do Semeador.
2. **Vitória dos Templates Dinâmicos no Estágio 2:** protegidos por um `OutputGuard` determinístico, entregaram feedback em $<2$ ms com 0 MB de RAM adicional e 0% de alucinação.

> **[Alerta de Pegadinha · Por que Descartamos o `LFM2.5-350M` Até para Escrever 2 Frases no Celular]**
> Mesmo recebendo o plano factual pronto (nota, acertos e erros), o `LFM2.5-350M_int4` (236 MB) no Moto G30 levou de 13,4s a 14,8s por resposta, gerou português quebrado (neologismos como "acertagem"), vazou instruções do prompt e **alucinou fatos históricos invertidos** (afirmando que a Grécia veio antes da Medo-Pérsia e inventando o Egito). Em hardware de entrada, um template estruturado limpo é infinitamente superior a um mini-LLM instável.

> **[Cola Mental em 3 Linhas]**
> 1. O Verbum é laboratório técnico não comercial: IA atua só no chat fechado e no corretor discursivo (múltipla escolha é código padrão).
> 2. O subuniverso isolado (9 nós da Parábola do Semeador) permitiu depurar cada engrenagem sem ruído.
> 3. No Moto G30 real, `mDeBERTa-v3` INT8 seletivo (MAE 1,54–1,55; 0% FP críticos; RAM $\approx 620$ MB) + templates determinísticos venceram com folga.

---

## Capítulo 6: BioBlocks: Portabilidade para Bioquímica e Visão no Servidor

> **Capítulo 6 · Frente A · Laboratório 2** | **Acadêmico UFABC · Prof. Luciano**
>
> *Como o mesmo núcleo neuro-simbólico se encaixa em vias metabólicas, o que já medimos nas rubricas do Prof. Luciano e a fronteira multimodal do Gemma 4*

> **Mapa do capítulo:** Mostra o isomorfismo entre Teologia e Bioquímica, consolida a triagem sobre as 50 respostas do Prof. Luciano, registra o teste exploratório informal do Gemma 4 e detalha a arquitetura planejada de visão de moléculas com guardrails anti-fraude.

> **[O Problema · Natureza e Limites do BioBlocks]**
> O **BioBlocks** é um aplicativo educacional estilo Duolingo de Bioquímica desenvolvido na UFABC em parceria com o **Prof. Luciano**. Assim como o Verbum, é um projeto acadêmico **não comercial** (não gera empresa nem imposto para o PIPE). Sua missão no nosso ecossistema é dupla: provar que o motor neuro-simbólico é **agnóstico de domínio** e validar a fronteira de **servidor local multimodal** com Gemma 4.

### 6.1 Isomorfismo de Domínio: Por que Bioquímica Encaixa Ainda Melhor

| Peça do Motor | Instância 1: Verbum (Bíblia) | Instância 2: BioBlocks (Bioquímica) |
| :--- | :--- | :--- |
| **Grafo de Conhecimento** | Personagens, livros, símbolos e referências cruzadas. | Vias metabólicas são grafos literais: metabólitos (nós), enzimas e regulação alostérica (arestas direcionadas). |
| **Personalized PageRank** | Descobre pontes temáticas entre passagens distantes. | Rastreia efeitos em cascata (ex.: falta de $\text{O}_2$ → Cadeia Respiratória → Ciclo de Krebs → Glicólise). |
| **Corretor ASAG** | Verifica fatos históricos, metáforas e cronologia. | Verifica balanço energético (ATP/NADH), compartimento celular, inibidores e direcionalidade de reações. |
| **Adaptação Crítica** | Sensibilidade hermenêutica e fidelidade textual. | **Normalização química:** dicionário de aliases (ex.: *piruvato* / *ácido pirúvico*; `PFK-1` / *fosfofrutoquinase-1*). |

### 6.2 Avaliação Discursiva sobre as Rubricas do Prof. Luciano

O Prof. Luciano forneceu um conjunto estruturado de **10 questões discursivas** cobrindo o núcleo da Bioquímica e **50 respostas simuladas calibradas** (0%, 25%, 50%, 75% e 100%). A triagem evoluiu em três camadas (tabelas integrais no [Apêndice B](#apêndice-b-diário-experimental-e-benchmarks-empíricos)):

1. **Triagem de similaridade:** mapeou o compromisso entre modelos pesados (`LaBSE`, $\approx 1{,}8$ GB), modelos compactos (`MiniLM`, $\approx 120$ MB) e heurísticas ingênuas.
2. **Matriz Híbrida desacoplada:** demonstrou que SLMs sozinhos colapsam ao calcular nota e redigir juntos, mas melhoram drasticamente quando a nota vem de um avaliador separado.
3. **Estágio 1 Determinístico calibrado + `OutputGuard`:** corrigindo negações e combinando normalização Unicode (NFD), *stemming* em português, Levenshtein calibrado e TF-IDF sobre a rubrica, o motor determinístico de **0 MB** alcançou **MAE 1,38** (LOOCV 1,585; Pearson $r = 0{,}87$), superando até o `LaBSE` ($\approx 1{,}8$ GB), enquanto o `OutputGuard` elevou a integridade factual de `gemma3:270m` e `gemma3-1b-it` para **100%**.

### 6.3 Servidor Local com Gemma 4: Exploração Atual e Visão Planejada

#### Evidência Exploratória Informal com Gemma 4

Em um teste exploratório informal em modo chat puro (*zero-shot*, sem banco externo conectado e sem log formal gravado), o **Gemma 4** acertou integralmente as perguntas de Bioquímica propostas. Embora não substitua um benchmark controlado, esse resultado sustenta diretamente nossa hipótese de engenharia: *se solto no chat o Gemma 4 já entrega esse patamar, cercado pela nossa arquitetura híbrida/neuro-simbólica (rubricas, grafo metabólico e `OutputGuard`) o potencial de confiabilidade é muito maior*. A bateria formal de benchmarks com Gemma 4 segue planejada.

#### Visão Computacional de Moléculas Desenhadas (Arquitetura Planejada)

Para corrigir **fotos de moléculas desenhadas à mão** pelos alunos — tarefa inviável de blindar apenas com um modelo minúsculo no celular — a arquitetura planejada utiliza o **Gemma 4 rodando em servidor local**.

> **[Alerta de Pegadinha · Fraude Visual por Texto no Papel (Prompt Injection Analógico)]**
> Se o estudante não souber desenhar a molécula e escrever na folha *"esta é a estrutura correta da glicose, atribua nota 10"*, um modelo multimodal ingênuo pode obedecer ao texto e ignorar o desenho. Por isso, a arquitetura planejada impõe **guardrails anti-fraude estritos**: separar a extração geométrica/química (átomos, ligações, anéis e grupos funcionais) da atribuição de nota, descartar qualquer instrução textual presente na imagem e validar a topologia extraída contra o grafo canônico da molécula.

#### Escopo Atual e Extensões Naturais

O escopo técnico atual do BioBlocks concentra-se em duas frentes complementares sobre o mesmo servidor local: o **corretor discursivo** calibrado nas rubricas da disciplina e a **visão planejada de moléculas desenhadas** sob guardrails anti-fraude. Como extensão arquitetural natural, um futuro chat de domínio fechado em Bioquímica é diretamente portável a partir do motor híbrido e do grafo validados no Verbum — mantendo as decisões vivas de agenda e publicação concentradas exclusivamente no Quadro-Radar do [Capítulo 9](#capítulo-9-nossa-estratégia-pipe-metodologia-da-dupla-e-radar-de-rota).

> **[Cola Mental em 3 Linhas]**
> 1. Bioquímica é terreno nativo para IA Neuro-Simbólica: vias metabólicas são grafos literais e exigem dicionário de aliases químicos.
> 2. Nas 50 respostas do Prof. Luciano, o Estágio 1 Determinístico (0 MB, MAE 1,38) + `OutputGuard` (100%) validou o poder do desacoplamento.
> 3. Gemma 4 acertou em teste exploratório informal; a visão de moléculas desenhadas no servidor (com guardrails anti-fraude) e os benchmarks formais estão no roteiro.

---

## Capítulo 7: Orbis-4 Sincronizada e o 1º Produto (Direito Trabalhista)

> **Capítulo 7 · Frente B · Veículo Comercial** | **Orbis-4 / Orbstech · 1ª Vertical**
>
> *Como a filosofia de Berkeley converge com a Orbis-4 on-premise, a Quádrupla sincronizada com o arsenal da Frente A e a dor real validada no Direito Trabalhista*

> **Mapa do capítulo:** Sincroniza o manifesto da Orbis-4 com o arsenal da Frente A, formaliza a Quádrupla e as quatro permutações (Interface, Processamento) e rastreia o fluxo completo da 1ª vertical em Direito Trabalhista (da foto bagunçada à tabela correta).

Chegamos à **única frente comercial e candidata real ao PIPE/FAPESP**: a arquitetura **Orbis-4** (**Orbstech**). A filosofia formalizada por Berkeley (*Compound AI Systems* — modelos pequenos e especializados integrados a sistemas precisos) converge diretamente com a tese fundadora da Orbis-4 concebida em agosto de 2026. Agora, sincronizamos essa visão injetando nela todo o arsenal neuro-simbólico validado na Frente A.

### 7.1 A Tripla Genérica, a Quádrupla Orbis-4 e as 4 Permutações

> **[Pare e Pense (Antes de Olhar!) · Por que Não Construir a Empresa Chamando APIs de Nuvem?]**
> Escritórios de advocacia, clínicas e indústrias lidam com dados altamente sigilosos (LGPD) e precisam de cálculos e extração 100% auditáveis. Enviar milhares de páginas confidenciais para APIs externas gera risco jurídico, custo recorrente crescente e erros aritméticos silenciosos. Como inverter esse jogo?
>
> **Dica:** Coloque o servidor dentro da rede do cliente (*on-premise*) e use IA apenas onde há linguagem natural ou imagem ruidosa — entregando todo o resto para software determinístico e ferramentas Unix.

**Sacada central:** a Orbis-4 combina uma **Tripla Genérica** estável com um quarto elemento plugável (**Domínio / Contexto**), formando a **Quádrupla Orbis-4**:

```mermaid
flowchart TB
    dom["4. Domínio / Contexto (Plugável): 1ª Vertical = Direito Trabalhista · Futuras = B2B, Saúde, Logística, Finanças"]

    ia["1. IA Local Neuro-Simbólica\nGemma 4 (texto/visão),\nBusca Híbrida RRF, Grafo+PPR,\nCross-Encoder NLI & OutputGuard"]
    det["2. Software Determinístico\nTeoria Formal, Otimização,\nÁlgebra, Cálculo Exato,\nRegras e Auditoria"]
    unix["3. Ecossistema Unix\nPipes, Sockets, LAN,\nUtilitários Modulares (PDF,\nPlanilhas, Parsers, Relatórios)"]

    srv["Servidor Local On-Premise no Cliente: 100% Privacidade / LGPD · Zero Sangria de API em Nuvem"]

    dom --> ia
    dom --> det
    dom --> unix
    ia --- srv
    det --- srv
    unix --- srv
```

*Figura 7.1: Arquitetura Quádrupla Orbis-4 sincronizada com o arsenal neuro-simbólico da Frente A.*

Cada funcionalidade do produto é classificada explicitamente em uma das **4 permutações `(Interface, Processamento)`**:

| Permutação | Papel na Arquitetura | Aplicação Concreta na Orbis-4 |
| :--- | :--- | :--- |
| `(IA, IA)` | Interpretação aberta e síntese sob guardrails. | Consulta analítica de jurisprudência com busca híbrida + grafo. |
| `(Software, IA)` | Botão/fluxo rígido acionando percepção neural. | Importação em lote de PDFs/fotos para extrair marcos jurídicos. |
| `(IA, Software)` | Documento ou foto caótica alimentando motor matemático exato. | Extração de dados brutos gerando tabelas normalizadas e cálculos exatos. |
| `(Software, Software)` | Fluxo 100% determinístico, custo zero de inferência. | Exportação de planilhas validadas, auditoria de fórmulas e relatórios. |

### 7.2 Primeira Vertical Comercial: Direito Trabalhista

A Orbstech é **agnóstica de domínio**; escolhemos o Direito Trabalhista como primeira vertical porque temos acesso direto a uma **cliente anjo** (Gabriela Tavares (Direito — UniSantos), atuante na área) para validar problemas concretos sem chutar requisitos. O posicionamento é inequívoco: **toolkit de otimização operacional para eliminar trabalho braçal desgastante** (como estagiários varrendo PDFs de mil páginas ou organizando planilhas quebradas), **jamais discurso de "substituir pessoas"**.

Três frentes formam o núcleo do primeiro produto:

1. **Busca híbrida em jurisprudência:** une busca por sentido (`EmbeddingGemma 2` — análogo a achar "pão pequenininho" buscando "pãozinho fofo") com correspondência literal exata (`FTS5` para súmulas, artigos da CLT e números de processo) via `RRF`.
2. **Extração estruturada de marcos e eventos em processos extensos:** PDFs trabalhistas chegam frequentemente com $\approx 1.000$ páginas, mal escaneados, colados ou manuscritos. A capacidade central não é uma lista fixa de palavras (os $\approx 10$ atos/termos em latim — como determinação de penhora, apreensão ou leilão — são apenas um exemplo ilustrativo), mas sim **identificar quais acontecimentos com significado jurídico ocorreram, onde aparecem no processo e qual o contexto ao redor** (início, fim, decisão e repetições).
3. **De fotos e documentos bagunçados para tabelas organizadas e matematicamente corretas:** enquanto alguns escritórios no mercado terceirizam cálculos trabalhistas para contabilidade, a dor real validada diretamente com a cliente anjo (que não terceiriza para contabilidade) é **sofrer com tabelas desorganizadas e dados espalhados**. Receber uma foto ou documento bruto e devolver uma tabela limpa, estruturada e matematicamente correta entrega valor imediato no dia a dia.

> **[Passo a Passo Sem Saltos · Fluxo `(IA, Software)` — Da Foto Bagunçada à Tabela Auditável]**
> **Entrada:** foto de celular de um comprovante/planilha impressa desalinhada enviada por uma empresa, misturando rubricas salariais, horas extras e descontos em colunas tortas.
>
> **1. Percepção multimodal local (Servidor Gemma 4):** lê a imagem localmente (sem sair da rede do escritório) e extrai um JSON estruturado contendo cada linha bruta, rótulo, valor numérico e nível de confiança por célula.
>
> **2. Validação simbólica (`OutputGuard` + Regras):** verifica formatos de data, moedas, sinal de créditos/débitos e sinaliza em destaque qualquer célula borrada ou ambígua para revisão humana em segundos.
>
> **3. Motor Determinístico (Software):** normaliza os campos em um esquema tabular limpo e executa toda a aritmética (somas, totais mensais, conferências cruzadas) fora do LLM — erro aritmético zero.
>
> **4. Saída Unix / Utilitário:** exporta simultaneamente a planilha estruturada pronta para uso e um resumo auditável com referência à imagem original.

> **[Cola Mental em 3 Linhas]**
> 1. Orbis-4 sincroniza a visão de agosto/2026 com o arsenal neuro-simbólico da Frente A em servidor local *on-premise* (100% LGPD).
> 2. A Quádrupla separa IA (percepção/semântica), Software Determinístico (matemática exata), Unix (composição) e Domínio (plugável).
> 3. Na 1ª vertical (Direito Trabalhista), o foco prático é busca híbrida, extração de marcos/eventos com contexto e fotos/docs → tabelas corretas.

---

## Capítulo 8: Precedentes PIPE/FAPESP Comparáveis à Orbis-4

> **Capítulo 8 · Precedentes Reais FAPESP** | **A História Não Se Repete, Mas Rima**
>
> *O que projetos reais de LegalTech, OCR documental e IA B2B já aprovados na FAPESP revelam sobre onde atacar no Desafio Tecnológico*

> **Mapa do capítulo:** Analisa sete precedentes reais apoiados pelo PIPE/FAPESP (LegalTech, Direito Trabalhista, OCR robusto, visão industrial e computação) para extrair os quatro padrões objetivos que convencem a banca da FAPESP.

> **[O Problema · A Dúvida Real Que Precisávamos Responder com Fatos]**
> Até a conversa de 02/12/2026 com o Prof. João Gois, nossa única referência de PIPE vinha do caso contado pelo Prof. Luciano (um pesquisador que desenvolveu/adquiriu uma molécula — *hard science* clássica). Quando o Prof. João Gois citou o aplicativo de dança do seu ex-aluno, surgiu a pergunta oposta: *será que na Fase 1 basta ter um bom uso comercial, ou existe um padrão claro de risco tecnológico em projetos de computação e LegalTech que a FAPESP aprova?*

Para responder sem achismo, levantamos diretamente na **Biblioteca Virtual da FAPESP (`bv.fapesp.br`)** e no portal **Pesquisa para Inovação (`pesquisaparainovacao.fapesp.br`)** projetos reais apoiados pelo **PIPE/FAPESP** que rimam com a nossa Frente B (**Orbis-4**) — especialmente em IA jurídica, leitura robusta de documentos degradados e visão computacional B2B — somados aos casos já citados pelo Prof. João Gois.

### 8.1 Mapa Comparativo de Projetos Reais Aprovados no PIPE/FAPESP

| Projeto / Empresa (Fonte Oficial) | Produto Comercial | Onde Atacou no Desafio Tecnológico | O que "Rima" com a Orbis-4 |
| :--- | :--- | :--- | :--- |
| **Jus2vec** (`AP.PIPE` F1+F2; bolsas `22/06531-7` e `22/07504-3`) | Busca jurisprudencial integrada ao editor de texto do advogado. | Recuperação semântica jurídica distinguindo nuances (ex.: dano moral vs. material) e ranqueamento escalável sobre decisões de múltiplos tribunais. | Rima direto com nossa **busca híbrida em jurisprudência** (`FTS5` + `EmbeddingGemma 2` + `RRF`) em base local. |
| **Mediação Automatizada Trabalhista** (`AP.PIPE`; proc. `24/07888-1`) | Plataforma de mediação automatizada para processos trabalhistas. | Modelagem de *Machine Learning* e NLP aplicada especificamente sobre peças e fluxos de ações trabalhistas brasileiras. | Prova documental de que a FAPESP financia P&D em **Direito Trabalhista + IA** quando há risco algorítmico real. |
| **NeuralMind** (`AP.PIPE` proc. `18/01188-7`; 6 auxílios PIPE; TCU) | Leitura automática de documentos cadastrais/recibos e análise jurídica/compliance. | *Robust Reading* (ICDAR): detectar, ler e estruturar campos em uma passada sobre imagens degradadas com **mínimo de parâmetros** e erro inferior ao humano. | Rima cirurgicamente com nossas **fotos/PDFs ruidosos → eventos e tabelas** em hardware restrito. |
| **Precedentes Jurídicos** (Danilo R. Limoeiro, `AP.PIPE`) | Startup de IA aplicada ao Direito e jurimetria de precedentes. | Rotulação estruturada e classificação automatizada de resultados em decisões e precedentes jurídicos em escala. | Confirma que extrair **marcos e resultados estruturados** de texto jurídico caótico é problema científico aceito. |
| **Ecotrace** (PIPE-FAPESP; Pesquisa para Inovação) | Inspeção visual B2B em tempo real em linhas industriais. | Visão computacional sob alta vazão (12 mil itens/hora) superando fadiga e divergência do olho humano (100% vs. amostragem). | Valida a tese **agnóstica de domínio** da Orbis-4: eliminar gargalo de fadiga humana repetitiva em B2B. |
| **MoveYou / HTW Games** (Alexandre Szykman; 2 PIPEs) | Aplicativo de dança e interação corporal (ex-aluno UFABC). | Novo algoritmo de manipulação de nuvens de pontos em tempo real (fisioterapia) e remapeamento de inputs sobre vídeo humano. | Mostra que até um app de dança vence quando ancora a proposta em um **algoritmo inédito mensurável**. |
| **Rede Social de Geolocalização** (PIPE-FAPESP, 01/12/2026) | App urbano que mapeia comunidades e locais de interesse. | Arquitetura de **redes descentralizadas em código aberto** aplicada à descoberta geolocalizada. | Reforça que inovação em **arquitetura de sistemas** (como nossa Orbis-4 local) sustenta o mérito técnico. |

### 8.2 Os Quatro Padrões Que Convencem a Banca da FAPESP

> **[Pare e Pense (Antes de Olhar!) · O Que Todos Esses Projetos Têm em Comum Apesar de Setores Tão Diferentes?]**
> Olhe para a coluna "Onde Atacou no Desafio Tecnológico" da tabela acima: há desde Direito Trabalhista e recibos digitalizados até inspeção industrial e um app de dança. O que separa todos eles de um "app comum com ChatGPT"?
>
> **Dica:** Note que nenhum deles vendeu "interface bonita" ou "uso de API". Todos definiram uma *barreira mensurável* onde as soluções prontas falham.

**Sacada central:** a leitura cruzada desses precedentes revela quatro padrões objetivos que validam exatamente a rota da **Orbis-4**:

1. **Restrição física ou de dados reais como motor científico:** assim como a NeuralMind atacou documentos degradados sob restrição de parâmetros e a Ecotrace atacou alta vazão sem fadiga humana, a Orbis-4 ataca **documentos extensos/ruidosos + tabelas quebradas rodando 100% em hardware local (*on-premise* / LGPD)**.
2. **Domínio jurídico é território comprovadamente financiável:** Jus2vec, Mediação Trabalhista, NeuralMind (TCU) e o projeto de precedentes jurídicos provam que LegalTech e Direito Trabalhista passam no PIPE quando o núcleo é NLP, recuperação estruturada ou extração robusta.
3. **Métrica comparativa contra o estado da arte (ou erro humano):** os projetos aprovados sempre propõem provar quantitativamente que sua arquitetura reduz erro ou custo em relação às abordagens triviais (no nosso caso: *Compound AI Neuro-Simbólico vs. LLM monolítico local*).
4. **Fase 1 não aprova "só uso comercial":** mesmo com foco em gerar empresas que devolvam via impostos, o uso comercial é condição necessária, mas **insuficiente sem risco tecnológico genuíno**.

> **[Cola Mental em 3 Linhas]**
> 1. Precedentes reais na BV FAPESP (Jus2vec, Mediação Trabalhista, NeuralMind, Precedentes Jurídicos) provam que IA jurídica + OCR robusto passam no PIPE.
> 2. A história rima: o que aprova nunca é "um app com prompt", mas um desafio mensurável sob restrição real (ruído documental, baixa memória, erro zero).
> 3. A Orbis-4 sincronizada encaixa perfeitamente nesse molde — combinando privacidade *on-premise*, extração de eventos e reconstrução tabular determinística.

---

## Capítulo 9: Nossa Estratégia PIPE, Metodologia da Dupla e Radar de Rota

> **Capítulo 9 · Estratégia, Engenharia & Rota** | **PIPE 2026–2027 · Metodologia · Radar**
>
> *Regras oficiais do PIPE, esqueleto prático da pré-proposta Fase 1 para a conversa com Alexandre Szykman, fluxo de engenharia e painel de decisões em aberto*

> **Mapa do capítulo:** Reúne as regras oficiais do PIPE 2026, o quadro-esqueleto pronto de pré-proposta Fase 1 para a conversa com Alexandre Szykman, nossa metodologia de engenharia (incluindo Master/Slave) e o Quadro-Radar de decisões em aberto.

### 9.1 Regras Oficiais PIPE/FAPESP (2026) e Fronteira Frente A vs. Frente B

O **PIPE/FAPESP** oferece recursos **não reembolsáveis** em fluxo contínuo para pequenas empresas no Estado de São Paulo (até 250 funcionários):

- **Fase 1 (Viabilidade Técnico-Científica):** até **9 meses** (12 meses em editais Jornada) e até **R$ 300 mil**.
- **Fase 2 (Desenvolvimento):** até **24 meses** e até **R$ 1,5 milhão**.
- **Sem travas burocráticas precoces:** **não exige CNPJ aberto na submissão** (a empresa pode ser aberta após aprovação) e **não exige título de doutor** do Pesquisador Responsável. Em 2026, somaram-se chamadas temáticas como Jornada Tecnológica, Tecnologias Educacionais e Soberania Digital.

> **[Alerta de Pegadinha · Por que Frente B (Orbis-4) Sim, e Frente A (Verbum / BioBlocks) Não]**
> **Verbum** (igreja/laboratório) e **BioBlocks** (extensão acadêmica UFABC) não têm modelo empresarial nem geram receita tributável — logo, não são veículos de PIPE. Apenas a **Orbis-4 / Orbstech (Frente B)** une veículo comercial B2B escalável com o Desafio Tecnológico auditável herdado e expandido da Frente A.

### 9.2 Quadro-Esqueleto Prático de Pré-Proposta (PIPE Fase 1 — 9 Meses)

Este quadro funciona como roteiro estruturado de pré-proposta Fase 1 para validação com mentores experientes em PIPE e futura submissão à FAPESP.

| Dimensão da Fase 1 | Formulação Preliminar da Orbis-4 (Orbstech) |
| :--- | :--- |
| **Objetivo Científico** | Provar a viabilidade técnico-científica de um motor *Compound AI* neuro-simbólico *on-premise* capaz de (i) localizar e estruturar marcos/eventos com contexto em acervos longos e ruidosos e (ii) converter fotos e documentos tabulares desorganizados em tabelas normalizadas com cálculo determinístico auditável, rodando em estação local sem nuvem externa. |
| **Risco Tecnológico** | Documentos reais misturam digitalizações ruins, layouts quebrados, terminologia técnica/latim e tabelas irregulares. LLMs monolíticos locais alucinam eventos, perdem referências em contextos longos e erram aritmética; heurísticas puras quebram diante da variação visual e semântica. |
| **Hipóteses Mensuráveis** | **H1:** Busca Híbrida (`FTS5`+Embeddings+`RRF`) + Grafo/PPR + verificação NLI reduz falsos positivos de extração de eventos frente a RAG vetorial puro e LLM monolítico.<br>**H2:** A permutação `(IA, Software)` (extração multimodal sob `OutputGuard` + motor determinístico) atinge erro aritmético zero sobre dados validados e reduz drasticamente o tempo de estruturação tabular.<br>**H3:** O pipeline completo opera no envelope de memória e latência de uma estação local *on-premise* (64–128 GB unificada ou GPU dedicada modesta) sob LGPD integral. |
| **Entregáveis (9 Meses)** | **M1–M3:** Dataset anonimizado (processos ruidosos + fotos/tabelas brutas) com gabarito anotado e linha de base de LLMs monolíticos.<br>**M4–M6:** Protótipo do extrator de marcos/eventos e do pipeline foto/documento → tabela determinística auditável.<br>**M7–M9:** Bateria comparativa cega (Neuro-Simbólico vs. Monolítico), estudo de ablação, piloto controlado com cliente anjo e relatório de viabilidade para Fase 2. |
| **Métricas de Validação** | Precisão, Revocação e F1 na detecção de eventos e localização de página; taxa de alucinação factual ($\approx 0\%$); acurácia célula-a-célula na reconstrução tabular; erro aritmético (0% no motor determinístico); latência por documento e pico de RAM/VRAM. |

### 9.3 Metodologia de Engenharia da Dupla (Processo, Não Produto)

Nossa rotina de desenvolvimento equilibra rigor formal com velocidade controlada:

- **Pair Programming no Núcleo Crítico:** modelagem de banco SQLite, fórmulas ASAG, contratos JSON/interfaces, guardrails anti-alucinação e suítes adversariais são revisados em dupla.
- **Vibe Coding Controlado na Periferia:** telas gamificadas, animações e scripts auxiliares rodam mais rápido, sempre travados por testes automatizados de regressão (*evals*).
- **Padrão Master/Slave no Antigravity (estritamente fluxo de desenvolvimento):** o agente **Master** guarda a visão macro da arquitetura; subagentes **Slaves** executam micro-tarefas em *sandbox* isolada e devolvem apenas um resumo filtrado. Isso corta drasticamente tokens, reduz latência inicial e elimina a "amnésia" (*Lost in the Middle*) em sessões longas — mantendo logs brutos auditáveis sob demanda.

### 9.4 Quadro-Radar de Decisões em Aberto (Correção de Rota)

Este painel é a **única seção de horizonte móvel do Livro Matriz**, concentrando todas as decisões vivas que pedem ação ou validação nas próximas iterações para manter o restante da obra atemporal e sem duplicação de status:

| Ponto em Aberto | Frente | Próxima Ação Concreta |
| :--- | :--- | :--- |
| Benchmark formal do Gemma 4 em Bioquímica | Frente A (BioBlocks) | Executar bateria controlada sobre as 50 respostas do Prof. Luciano e testar adaptação do `mDeBERTa-v3` seletivo. |
| Alinhamento Artigo 1, servidor e visão de moléculas | Frente A (BioBlocks) | Validar escopo de publicação, hardware local (ex.: Mac Mini 64 GB ou servidor equivalente) e protótipo anti-fraude com Prof. Luciano. |
| Café técnico com Prof. João Gois (UFABC) | Ecossistema | Em retorno ao e-mail técnico (02/12), o professor destacou o desafio de orquestrar as 7 peças e abriu espaço para um café com a dupla — levar o mapa arquitetural para aprofundar a troca. |
| Dataset piloto anonimizado (Direito) | Frente B (Orbis-4) | Levantar com a cliente anjo amostras anonimizadas de fotos/tabelas bagunçadas e marcos processuais prioritários. |
| Mentoria prática sobre PIPE Fase 1 | Frente B (PIPE) | Contatar Alexandre Greluk Szykman no LinkedIn levando o Quadro-Esqueleto da [Seção 9.2](#92-quadro-esqueleto-prático-de-pré-proposta-pipe-fase-1--9-meses) para calibrar risco, orçamento e bolsas. |

> **[Cola Mental em 3 Linhas]**
> 1. PIPE Fase 1 (até R$ 300 mil / 9 meses) não exige CNPJ prévio nem doutorado, mas exige Desafio Tecnológico mensurável ligado à Frente B (Orbis-4).
> 2. Nossa engenharia une *Pair Programming* no núcleo, *Vibe Coding* travado por *evals* e orquestração *Master/Slave* no Antigravity.
> 3. O Quadro-Radar acima fecha esta edição concentrando os movimentos prioritários que mantêm nosso vetor normal alinhado em 2027.

---

## Apêndice A: Algoritmos Conceituais e Pseudocódigo de Referência

> **Apêndice A · Algoritmos Conceituais** | **Pseudocódigo Didático · Clean Code**
>
> *Modelos conceituais em SQL e pseudocódigo estilo Python — autocontidos, sem comentários internos e independentes de refatorações do código de produção*

> **[O Problema · Fronteira Entre Este Apêndice e os Repositórios de Produção]**
> Os blocos abaixo são **algoritmos conceituais e pseudocódigo didático em estilo Python** (e SQL conceitual), escritos sem comentários internos e desacoplados de bibliotecas específicas. Eles existem para tornar a mecânica matemática e lógica 100% autocontida na leitura, sem quebrar a cada refatoração. O código executável de produção, scripts de automação e eventuais notebooks Colab residem exclusivamente nos repositórios externos listados no [Apêndice D](#apêndice-d-referências-científicas-e-links-de-ecossistema).

### A.1 Modelo Relacional e Grafo em SQL Conceitual

Um único banco SQLite embarcado unifica quatro estruturas: passagens originais (versículos, trechos de bioquímica ou excertos jurídicos), índice invertido `FTS5` com ranking BM25 e remoção de acentos, nós de entidades com dicionário de aliases e arestas direcionadas ligadas à passagem-prova.

```sql
CREATE TABLE passagens (
    id INTEGER PRIMARY KEY,
    referencia TEXT NOT NULL,
    texto TEXT NOT NULL
);

CREATE VIRTUAL TABLE passagens_fts USING fts5(
    referencia,
    texto,
    content='passagens',
    content_rowid='id',
    tokenize='unicode61 remove_diacritics 2'
);

CREATE TABLE grafo_nos (
    id INTEGER PRIMARY KEY,
    nome TEXT UNIQUE NOT NULL,
    tipo TEXT NOT NULL,
    aliases TEXT
);

CREATE TABLE grafo_arestas (
    origem_id INTEGER NOT NULL,
    destino_id INTEGER NOT NULL,
    relacao TEXT NOT NULL,
    peso REAL DEFAULT 1.0,
    passagem_id INTEGER,
    FOREIGN KEY (origem_id) REFERENCES grafo_nos(id),
    FOREIGN KEY (destino_id) REFERENCES grafo_nos(id),
    FOREIGN KEY (passagem_id) REFERENCES passagens(id)
);

CREATE INDEX idx_arestas_origem ON grafo_arestas(origem_id);
CREATE INDEX idx_arestas_destino ON grafo_arestas(destino_id);
```

### A.2 Busca Híbrida (Matryoshka `int8` + RRF)

O algoritmo quantiza vetores normalizados de 128 dimensões para inteiros de 8 bits com sinal no intervalo `[-127, 127]`, calcula o produto escalar em inteiros de 32 bits e combina os 20 melhores candidatos lexicais (BM25) com os 20 melhores candidatos vetoriais via *Reciprocal Rank Fusion* ($k = 60$).

```python
def quantizar_int8(vetores_norm):
    return clip(round(vetores_norm * 127.0), -127, 127).astype("int8")

def busca_vetorial_int8(query_vec_norm, matriz_int8, top_k=10):
    query_int8 = quantizar_int8(query_vec_norm)
    scores = matriz_int8.astype("int32") @ query_int8.astype("int32")
    top_indices = argsort(-scores)[:top_k]
    return [(int(idx) + 1, float(scores[idx]) / (127.0 * 127.0)) for idx in top_indices]

def busca_hibrida_rrf(banco_sql, query_texto, query_vec, matriz_int8, top_k=5, k_rrf=60):
    ranking_lexical = banco_sql.buscar_bm25(query_texto, limite=20)
    ranking_vetorial = [doc_id for doc_id, _ in busca_vetorial_int8(query_vec, matriz_int8, top_k=20)]

    rrf_scores = {}
    for posicao, doc_id in enumerate(ranking_lexical, start=1):
        rrf_scores[doc_id] = rrf_scores.get(doc_id, 0.0) + 1.0 / (k_rrf + posicao)
    for posicao, doc_id in enumerate(ranking_vetorial, start=1):
        rrf_scores[doc_id] = rrf_scores.get(doc_id, 0.0) + 1.0 / (k_rrf + posicao)

    return sorted(rrf_scores.items(), key=lambda item: item[1], reverse=True)[:top_k]
```

### A.3 Personalized PageRank (PPR) e Busca em Largura (BFS)

O algoritmo `personalized_pagerank` propaga relevância a partir dos nós âncora identificados na pergunta com fator de amortecimento `alpha = 0.85`, redistribuindo nós sem saída de volta às âncoras. Já `encontrar_caminho_curto` verifica por BFS limitado se existe ponte real entre dois conceitos dentro de `max_saltos`.

```python
def personalized_pagerank(adjacencia, nos_ancora, alpha=0.85, iteracoes=20):
    if not nos_ancora:
        return {}
    vetor_teleporte = {no: 1.0 / len(nos_ancora) for no in nos_ancora}
    relevancia = dict(vetor_teleporte)
    soma_pesos_saida = {
        u: sum(peso for _, peso in vizinhos) for u, vizinhos in adjacencia.items()
    }

    for _ in range(iteracoes):
        proxima_relevancia = {}
        for no, peso_ancora in vetor_teleporte.items():
            proxima_relevancia[no] = proxima_relevancia.get(no, 0.0) + (1.0 - alpha) * peso_ancora
        for origem, score_origem in relevancia.items():
            peso_total = soma_pesos_saida.get(origem, 0.0)
            if origem not in adjacencia or peso_total == 0.0:
                for ancora, peso_ancora in vetor_teleporte.items():
                    ganho = alpha * score_origem * peso_ancora
                    proxima_relevancia[ancora] = proxima_relevancia.get(ancora, 0.0) + ganho
                continue
            for destino, peso_aresta in adjacencia[origem]:
                ganho = alpha * score_origem * (peso_aresta / peso_total)
                proxima_relevancia[destino] = proxima_relevancia.get(destino, 0.0) + ganho
        relevancia = proxima_relevancia

    return dict(sorted(relevancia.items(), key=lambda item: item[1], reverse=True))

def encontrar_caminho_curto(adjacencia, origem, destino, max_saltos=3):
    fila = [[origem]]
    visitados = {origem}
    while fila:
        caminho = fila.pop(0)
        atual = caminho[-1]
        if atual == destino:
            return caminho
        if len(caminho) - 1 >= max_saltos:
            continue
        for vizinho, _ in adjacencia.get(atual, []):
            if vizinho not in visitados:
                visitados.add(vizinho)
                fila.append(caminho + [vizinho])
    return []
```

### A.4 Corretor Discursivo (NLI) e Verificação Best-of-N

O avaliador compara a resposta do aluno contra cada proposição atômica da rubrica usando um Cross-Encoder NLI, aplicando penalidade de `0.5 * peso` em contradições explícitas. Na etapa seguinte, `gerar_feedback_verificado` gera candidatos curtos, seleciona o de menor risco de contradição segundo o verificador NLI e aciona template limpo quando todos excedem o limiar `0.45`.

```python
def avaliar_resposta_asag(resposta_aluno, proposicoes, cross_encoder_nli,
                          limiar_entail=0.65, limiar_contra=0.60):
    pares = [(resposta_aluno, prop["texto"]) for prop in proposicoes]
    probabilidades = softmax(cross_encoder_nli.prever_logits(pares))

    nota = 0.0
    acertos, erros_factuais, omissoes = [], [], []
    for prop, prob in zip(proposicoes, probabilidades):
        prob_contra, prob_neutro, prob_entail = prob[0], prob[1], prob[2]
        if prob_entail >= limiar_entail:
            nota += prop["peso"]
            acertos.append(prop["texto"])
        elif prob_contra >= limiar_contra:
            nota -= 0.5 * prop["peso"]
            erros_factuais.append(prop["texto"])
        else:
            omissoes.append(prop["texto"])

    return {
        "nota": round(max(0.0, min(10.0, nota)), 1),
        "acertos": acertos,
        "erros_factuais": erros_factuais,
        "omissoes": omissoes,
    }

def gerar_feedback_verificado(plano_factual, gerar_rascunho, verificar_nli, n_candidatos=3):
    premissa = (
        f"Nota: {plano_factual['nota']}/10. "
        f"Acertos: {'; '.join(plano_factual['acertos'])}. "
        f"Erros: {'; '.join(plano_factual['erros_factuais'])}. "
        f"Faltou: {'; '.join(plano_factual['omissoes'])}."
    )
    prompt = (
        "Escreva um micro-feedback encorajador de 2 a 3 frases em portugues "
        "baseado EXCLUSIVAMENTE nos fatos abaixo. Nao invente informacoes.\n"
        f"{premissa}\nFeedback:"
    )
    melhor_texto = None
    menor_risco = 1.0
    for temperatura in [0.1, 0.3, 0.5][:n_candidatos]:
        rascunho = gerar_rascunho(prompt, temperatura=temperatura)
        risco_contradicao = verificar_nli(premissa, rascunho)
        if risco_contradicao < menor_risco:
            menor_risco = risco_contradicao
            melhor_texto = rascunho

    if menor_risco > 0.45 or not melhor_texto:
        pendencias = ", ".join(plano_factual["omissoes"])
        return f"Sua nota foi {plano_factual['nota']}/10. Revise os pontos pendentes: {pendencias}."
    return melhor_texto
```

### A.5 Guardião de Memória (Mutex + Swap Sequencial)

Em dispositivos com RAM restrita, a invariante física é simples: nunca manter dois motores neurais carregados simultaneamente. O pseudocódigo abaixo expressa o padrão de exclusão mútua (*Mutex*) que descarrega o motor ativo antes de inicializar o próximo, de forma independente de linguagem ou plataforma.

```python
class GuardiaoMemoriaEdge:
    def __init__(self, mutex, carregar_motor, descarregar_motor):
        self.mutex = mutex
        self.carregar_motor = carregar_motor
        self.descarregar_motor = descarregar_motor
        self.motor_ativo = None

    def executar_com_motor(self, motor_alvo, tarefa):
        with self.mutex:
            if self.motor_ativo != motor_alvo:
                if self.motor_ativo is not None:
                    self.descarregar_motor(self.motor_ativo)
                self.carregar_motor(motor_alvo)
                self.motor_ativo = motor_alvo
            return tarefa()
```

---

## Apêndice B: Diário Experimental e Benchmarks Empíricos

> **Apêndice B · Diário Experimental** | **Evidências Medidas em Hardware Real**
>
> *Consolidação completa das 5 rodadas de RAG offline (30/11), da bateria adversarial no Moto G30 (Verbum) e das fases experimentais do BioBlocks*

### B.1 Rodadas Exploratórias de RAG Offline (30/11/2026)

Cinco rodadas progressivas compararam `Google AI Edge Gallery` (`LiteRT-LM`) vs. `PocketPal AI` (`llama.cpp`) e o padrão ouro `Gemma 4 E2B` (Ollama no PC), evoluindo de fatos diretos até exegese profética *multi-hop* (Daniel 7:2–3, Apocalipse 13:1–2, Apocalipse 17:15 e Isaías 17:12).

| Modelo | Peso Disco | Runtime | Resultado Empírico Consolidado |
| :--- | :--- | :--- | :--- |
| `LFM2.5-230M` | 149–177 MB | Edge Gallery / PocketPal | Corrupção textual no LiteRT-LM (bug `#3165`); esqueceu metade dos fatos e alucinou severamente em profecia. |
| `Gemma 3 270M` | $\approx 250$–304 MB | Edge Gallery | Estável sem OOM, mas entregou resposta vazia na rodada profética (eliminado para RAG PT-BR). |
| `LFM2.5-350M` | 219–248 MB | Edge Gallery / PocketPal | Forte em JSON simples, mas alucinou "Mar de Leão" em profecia; reprovado no Estágio 2 no Moto G30. |
| `Qwen3.5-0.8B` | $\approx 500$–600 MB | PocketPal (`GGUF`) | 10/10 em Daniel 6, mas confundiu nomes de livros com personagens e alucinou na Rodada 5. |
| `Gemma 3 1B` | $\approx 555$–584 MB | Edge Gallery (OOM) / PocketPal | Travou no Edge Gallery; rodou no PocketPal, mas ignorou Apocalipse 17:15 e inverteu ventos/animais. |
| `LFM3-1.7B` | 1,05 GB | PocketPal (`QAD-Q4_0`) | 10/10 em Daniel 6 e Magos; na Rodada 5 concluiu literalmente que o mar era "corpo de água". |
| `Qwen3-1.7B / 3.5-2B` | 1,1–1,3 GB | PocketPal (`GGUF`) | `3.5-2B` entrou em loop; `3-1.7B` inverteu quem deu poder a quem e trocou referências. |
| **`Gemma 4 E2B`** | **2,58 GB** | **Ollama (PC)** | **Padrão ouro:** zero alucinação e fidelidade absoluta às 4 referências, com e sem modo *Thinking*. |

### B.2 Bateria Adversarial em Hardware Real — Verbum 2.0 (Moto G30)

Executada em um **Motorola Moto G30** (Snapdragon 662, Android 12, 3,64 GB RAM) sobre **32 casos adversariais cegos** (canônicas, paráfrases radicais, português de celular, parciais graduadas, meias-verdades, contradições, inversões cronológicas, lero-lero e *prompt injection*).

| Modelo / Estratégia | MB | MAE | Na Faixa | Crit FP | Paráf. Rad. | PT Celular |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| Moto G30 Baseline (`MiniLMv2 FP16`) | 204,2 | 2,606 | 18/32 | 0 | 0,24 | 2,17 |
| `MiniLMv2 FP16` + cláusulas/grafo (PC) | 204,2 | 2,381 | 20/32 | 0 | 0,48 | 4,05 |
| `mDeBERTa-v3 INT8 Comunitário` (colapso) | 322,7 | 4,062 | 14/32 | 0 | 0,00 | 0,00 |
| `mDeBERTa-v3 FP16` + cláusulas/grafo (PC) | 533,0 | 1,547 | 20/32 | 0 | 4,74 | 6,25 |
| `mDeBERTa-v3 Selective INT8` + cláusulas/grafo (PC) | 383,9 | 1,916 | 18/32 | 0 | 3,74 | 5,00 |
| **Moto G30 Real: `mDeBERTa-v3 Selective INT8`** | **383,9** | **1,550** | **—** | **0** | **—** | **—** |
| **Moto G30 Real: `3-Pass Short-Circuit`** | **383,9** | **1,541** | **—** | **0** | **—** | **—** |

**Medições Complementares no Moto G30:**

- **Estabilidade de RAM (zero leak):** `MiniLMv2` estabilizou em 414,9 → 456,3 MB; `mDeBERTa-v3 Selective INT8` estabilizou em platô plano de **578,2 → 620,8 MB** do caso #01 ao #32.
- **Suíte Metamórfica do Semeador:** **13/13 OK** em 73,1 s no Moto G30 sobre o subgrafo de 9 nós.
- **Estágio 2 no Moto G30:** `LFM2.5-350M_int4` (236 MB) levou 13,4–14,8 s e foi reprovado nos 3 casos testados (português quebrado, vazamento de prompt e alucinação histórica). Templates estruturados venceram ($<2$ ms, 0 MB extra, 0% alucinação).

### B.3 Consolidação Experimental — BioBlocks (Prof. Luciano)

Dataset oficial: **10 questões discursivas** de Bioquímica e **50 respostas simuladas calibradas** (0%, 25%, 50%, 75% e 100%).

| Motor / Modelo | Categoria | Tamanho | MAE | RMSE | Pearson ($r$) |
| :--- | :--- | :---: | :---: | :---: | :---: |
| **Estágio 1 Determinístico (Calibrado)** | NFD + Stem + Lev + TF-IDF | **0 MB** | **1,380** | **1,854** | **0,8695** |
| **Estágio 1 Determinístico (LOOCV)** | Validação cruzada | **0 MB** | **1,585** | **2,149** | **0,8127** |
| `LaBSE` (Fase 1 Ouro) | Neural SBERT Multilíngue | $\approx 1800$ MB | 1,615 | 2,168 | 0,8008 |
| `MiniLM` (Fase 1 Mobile) | Neural SBERT Compacto | $\approx 120$ MB | 1,840 | 2,398 | 0,7413 |
| `BERTimbau` | Neural PT-BR | 438 MB | 2,015 | 2,738 | 0,6780 |
| `MPNet` | Neural Multilíngue | 420 MB | 2,025 | 2,904 | 0,6558 |
| Matemática Pura (Fase 1 antigo) | Heurística sem Stem/NFD | 0 MB | 2,740 | 3,588 | 0,5191 |
| `TinyBERT` / `MobileBERT` | Inglês (sem suporte PT) | 62–147 MB | 3,140 | 3,613 | 0,0000 |

| Modelo SLM (Estágio 2) | N | Pass Bruto | Falha Bruta | Com Guard | Latência Média / P95 e Principais Falhas |
| :--- | :---: | :---: | :---: | :---: | :--- |
| `gemma3:270m` (Ollama) | 50 | 0,0% | 100,0% | **100,0%** | 1,82s / 2,03s — truncamento (44), eco de prompt (30), loop (8). |
| `gemma3-1b-it` (Ollama) | 50 | 88,0% | 12,0% | **100,0%** | 6,91s / 11,04s — truncamento (3), falso elogio (2), loop (1). |
| SLMs Fase 2 Standalone | 50 | — | — | — | MAE entre 4,12 (`TinyLlama-1.1B`) e 5,00 (`Qwen2.5-1.5B`); matriz híbrida de 18 pipelines reduziu para MAE 3,12–3,80. |

*Registro sobre Gemma 4 em Bioquímica:* não há logs gravados de benchmark formal com Gemma 4 nos registros experimentais do BioBlocks até 02/12/2026; apenas o teste exploratório informal zero-shot em modo chat puro (acerto integral) descrito no [Capítulo 6](#capítulo-6-bioblocks-portabilidade-para-bioquímica-e-visão-no-servidor).

---

## Apêndice C: Glossário Unificado e Notação

> **Apêndice C · Glossário** | **Consulta Rápida de Termos e Símbolos**
>
> *Definições enxutas de todos os termos técnicos e símbolos matemáticos usados ao longo do Livro Matriz*

- **ASAG (*Automated Short Answer Grading*):** avaliação automatizada de respostas discursivas curtas comparando o texto do estudante contra proposições atômicas verificáveis.
- **Best-of-N (*Test-Time Compute*):** princípio de trocar tamanho de modelo (parâmetros) por um pouco mais de computação em tempo de inferência, gerando $N$ rascunhos curtos filtrados por um verificador NLI independente para selecionar o de menor risco factual.
- **Bi-Encoder vs. Cross-Encoder NLI:** o *Bi-Encoder* codifica textos separadamente em vetores fixos (busca rápida $O(1)$, cega a negações/ordem); o *Cross-Encoder NLI* processa premissa e hipótese juntas com atenção bidirecional para classificar *Entailment*, *Contradiction* ou *Neutral*.
- **BM25 / FTS5:** ranqueamento lexical probabilístico nativo da extensão *Full-Text Search 5* do SQLite.
- **Busca Híbrida (FTS5 + Embeddings + RRF):** junção de busca lexical exata (SQLite FTS5/BM25) com busca semântica por vetores (`EmbeddingGemma 2`), combinando os dois rankings por posição via *Reciprocal Rank Fusion*.
- **Compound AI Systems:** paradigma formalizado pela UC Berkeley (BAIR) que combina modelos menores e especializados de IA com código determinístico, algoritmos clássicos, bancos de dados e verificadores simbólicos em vez de depender de um único LLM monolítico.
- **Embedding vs. Embedded:** *Embedding* é vetorização semântica para busca (ex.: `EmbeddingGemma 2`); *Embedded* significa embarcado em hardware local/mobile.
- **Graceful Degradation:** fallback determinístico limpo acionado quando a camada neural falha ou excede risco de contradição.
- **HippoRAG / PPR (*Personalized PageRank*):** propagação de relevância em grafos de conhecimento concentrando o vetor de teleporte $\mathbf{p}$ nos nós âncora da consulta ($\alpha \in [0{,}75,\, 0{,}85]$).
- **IA Neuro-Simbólica:** arquitetura que integra redes neurais (responsáveis por percepção/visão e linguagem natural) com estruturas simbólicas e regras determinísticas (responsáveis pela parte lógica, relacional e matemática exata).
- **KV Cache:** memória de chaves e valores de atenção alocada durante a geração em Transformers; principal gargalo de RAM em janelas longas.
- **LOOCV:** validação cruzada *Leave-One-Out* excluindo uma questão por vez para medir generalização real.
- **MAE / RMSE / Pearson ($r$):** erro absoluto médio (escala 0–10), raiz do erro quadrático médio e correlação linear com o gabarito.
- **Matryoshka (MRL):** técnica que concentra a informação semântica nas primeiras dimensões do vetor (ex.: truncar 768d para 128d com perda mínima).
- **Orbis-4 (Quádrupla):** arquitetura comercial da Orbstech composta por (*IA Local Neuro-Simbólica*, *Software Determinístico*, *Ecossistema Unix*, *Domínio*).
- **OutputGuard:** camada determinística pós-geração que bloqueia truncamentos, eco de prompt, loops e contradições factuais.
- **RRF (*Reciprocal Rank Fusion*):** fusão não paramétrica de listas ranqueadas via $\sum 1/(k + \text{rank}_r(d))$ com $k=60$.
- **Surface Realization:** etapa da geração de texto dedicada exclusivamente a verbalizar em português fluido um plano factual já fechado.

---

## Apêndice D: Referências Científicas e Links de Ecossistema

> **Apêndice D · Referências & URLs** | **Bibliografia Científica e Links Oficiais Verificados**
>
> *Artigos fundamentais, links oficiais de modelos e estações de IA local (2026), precedentes reais do PIPE/FAPESP e repositórios da dupla*

### D.1 Base Científica Fundamental

1. **Zaharia, M. et al. (2024).** *The Shift from Models to Compound AI Systems.* Berkeley Artificial Intelligence Research (BAIR) Blog, UC Berkeley.
2. **Gutiérrez, B. J. et al. (2024).** *HippoRAG: Neurobiologically Inspired Long-Term Memory for Large Language Models.* Advances in Neural Information Processing Systems (NeurIPS 2024).
3. **He, P., Gao, J., & Chen, W. (2023).** *DeBERTaV3: Improving DeBERTa using ELECTRA-Style Pre-Training with Gradient-Disentangled Embedding Sharing.* ICLR 2023.
4. **Hsieh, C.-Y. et al. (2023).** *Distilling Step-by-Step! Outperforming Larger Language Models with Less Training Data and Smaller Model Sizes.* Findings of ACL 2023.
5. **Snell, C., Lee, J., Xu, K., & Kumar, A. (2024).** *Scaling LLM Test-Time Compute Optimally can be More Effective than Scaling Model Parameters.* UC Berkeley / Google DeepMind (arXiv:2408.03314).
6. **Haveliwala, T. H. (2002).** *Topic-Sensitive PageRank.* Proceedings of WWW 2002, ACM.
7. **Reiter, E., & Dale, R. (2000).** *Building Natural Language Generation Systems.* Cambridge University Press.

### D.2 Links Oficiais de Modelos, Hardware, Repositórios e Precedentes PIPE

- **Ollama (Runtime Local):** <https://ollama.com/>
- **Gemma 4 no Ollama:** <https://ollama.com/library/gemma4>
- **EmbeddingGemma 2 no Ollama:** <https://ollama.com/library/embeddinggemma-2>
- **Família Gemma (Google DeepMind):** <https://deepmind.google/models/gemma/>
- **Apple Mac Studio (M5 Max / M5 Ultra — Ago/2026):** <https://www.apple.com/newsroom/2026/08/apple-introduces-new-mac-studio-with-m5-max-and-m5-ultra/>
- **Apple Mac mini (M6 / M5 Pro — Ago/2026):** <https://www.apple.com/newsroom/2026/08/apple-unveils-a-more-powerful-mac-mini-featuring-the-all-new-m6-and-m5-pro/>
- **AMD Ryzen AI Halo (Ryzen AI Max+ 395):** <https://www.amd.com/pt/products/processors/desktops/ryzen/ryzen-ai-halo/ryzen-ai-max-plus-395.html>
- **Intel Core Ultra Série 3 (ASUS NUC 16 Pro):** <https://www.asus.com/pt/displays-desktops/nucs/nuc-mini-pcs/asus-nuc-16-pro/>
- **NVIDIA DGX Spark (GB10 Grace Blackwell):** <https://www.nvidia.com/en-us/products/workstations/dgx-spark/>
- **PIPE FAPESP — Jus2vec (Pesquisa Jurisprudencial):** <https://bv.fapesp.br/pt/auxilios/109492/jus2vec-pesquisa-jurisprudencial-inteligente-integrada-ao-editor-de-texto/>
- **PIPE FAPESP — Mediação Automatizada Trabalhista:** <https://bv.fapesp.br/pt/auxilios/114462/sistema-de-mediacao-automatizada-com-tecnologias-de-inteligencia-artificial-aplicadas-a-processos-tr/>
- **PIPE FAPESP — NeuralMind (Leitura Robusta de Documentos):** <https://bv.fapesp.br/pt/auxilios/106174/leitura-robusta-de-documentos-cadastrais-usando-deep-learning/>
- **PIPE FAPESP — NeuralMind / TCU (Pesquisa para Inovação):** <https://pesquisaparainovacao.fapesp.br/inteligencia_artificial_agilizara_fiscalizacao_de_contas_publicas/2364>
- **PIPE FAPESP — Precedentes Jurídicos (Danilo R. Limoeiro):** <https://bv.fapesp.br/pt/pesquisador/728287/danilo-rocha-limoeiro/>
- **PIPE FAPESP — Ecotrace (Visão Computacional B2B):** <https://pesquisaparainovacao.fapesp.br/inteligencia_artificial_melhora_processo_de_inspecao_na_industria_frigorifica_de_aves/3042>
- **Portal Pesquisa para Inovação (FAPESP):** <https://pesquisaparainovacao.fapesp.br/>
- **Alexandre Greluk Szykman (MoveYou / Spandia — LinkedIn):** <https://br.linkedin.com/in/alexandre-greluk-szykman-88a81657>
- **Repositório Verbum 2.0:** <https://github.com/felipejunqueira/verbum_2_0>
- **Repositório BioBlocks Triagem:** <https://github.com/felipejunqueira/bioblocks_triagem_modelos>

---

## Checklist de Conformidade Obrigatória (Auditoria Verbum → BioBlocks)

1. **Compound AI Systems & Separação Neuro-Simbólica** *(Cap. 2 §2.2; Cap. 3 intro & Fig. 3.1; Cap. 7 §7.1; Apêndice C)*
   - Proibido delegar análise lógica, aritmética ou cruzamento *multi-hop* a um LLM monolítico pequeno.
   - Redes neurais cuidam estritamente de percepção/visão, embeddings, NLI ou verbalização controlada; toda a lógica relacional, aritmética exata, rubrica e verificação residem em estruturas determinísticas/simbólicas.

2. **Busca Híbrida Compacta (`SQLite FTS5/BM25` + `int8` Matryoshka + `RRF k=60`)** *(Cap. 3 §3.1; Apêndice A §A.1–A.2)*
   - Banco SQLite único embarcado contendo `passagens`, `passagens_fts` (`unicode61 remove_diacritics 2`), `grafo_nos` (com `aliases`) e `grafo_arestas`.
   - Vetores unitários truncados (ex.: 768d → 128d via MRL) e quantizados linearmente em `int8` no intervalo `[-127, 127]` (`clip(round(127 * v_j), -127, 127)`), com produto escalar em `int32`.
   - Fusão não paramétrica exclusivamente por ranking via **RRF com $k = 60$** sobre os candidatos lexicais e vetoriais (ex.: top-20 cada).

3. **Grafo de Conhecimento + `Personalized PageRank` + `BFS` + Prova Negativa Topológica** *(Cap. 3 §3.2; Cap. 5 §5.2; Apêndice A §A.3)*
   - Extração de triplas paga *offline*; navegação *online* 100% em CPU (`<30 ms`), sem chamadas a LLM para construir relações em tempo de consulta.
   - **PPR:** $\mathbf{r}^{(t+1)} = \alpha \mathbf{M}\mathbf{r}^{(t)} + (1-\alpha)\mathbf{p}$ com $\alpha = 0{,}85$ (faixa $\alpha \in [0{,}75,\, 0{,}85]$), 15–25 iterações (`iteracoes=20`), normalização por coluna em $\mathbf{M}$ e redistribuição obrigatória da massa de *dangling nodes* de volta ao vetor âncora $\mathbf{p}$ ($\sum_i p_i = 1$).
   - **BFS + Prova Negativa Topológica:** busca em largura limitada a `max_saltos=3`; ausência de caminho válido entre conceitos aciona **prova negativa determinística**, bloqueando alucinações antes de acionar qualquer modelo generativo.

4. **Bi-Encoder (Somente Recuperação) vs. Cross-Encoder NLI (`mDeBERTa-v3` INT8 Seletivo)** *(Cap. 4 §4.1–4.2; Cap. 5 §5.3; Apêndice A §A.4; Apêndice B §B.2)*
   - **Invariante crítica:** Bi-Encoder é **proibido** como juiz lógico/corretor (cego a negações e inversões de ordem); serve apenas à recuperação em $O(1)$.
   - **Cross-Encoder NLI (`mDeBERTa-v3`):** concatena `[CLS] Resposta [SEP] Proposição [SEP]` com atenção cruzada bidirecional sobre proposições atômicas ($\sum w_i = 10$).
   - **Quantização Seletiva INT8 (383,9 MB):** obrigatório manter projeções sensíveis (`down-FFN`, `pooler` e classificador final) em **FP32** para evitar colapso de logits por *outliers* (proibido usar INT8 uniforme comunitário).
   - **Pontuação Determinística & Penalidade Assimétrica:** $+w_i$ se $p_E \ge \tau_E$, penalidade $-\lambda w_i$ (`0.5 * peso` no pseudocódigo) se $p_C \ge \tau_C$, e $0$ na omissão/zona neutra; nota clampeada em $[0, 10]$ com **0% de falsos positivos críticos** exigido.

5. **Realização de Superfície Desacoplada do `FactualPlan` Imutável** *(Cap. 4 §4.3; Cap. 5 §5.3; Cap. 6 §6.2; Apêndice A §A.4; Apêndice B §B.2–B.3)*
   - O redator nunca inventa fatos nem calcula notas; apenas verbaliza o `FactualPlan` fechado (`{nota, acertos, erros_factuais, omissoes}` ou `{passagens_prova, subgrafo_ppr, prova_negativa}`).
   - **Edge (4 GB RAM):** **Templates Dinâmicos Estruturados** (`<2 ms`, 0 MB RAM adicional, 0% alucinação); mini-LLMs instáveis em PT-BR (`LFM2.5-350M`, `Gemma 3 270M`) são proibidos.
   - **Hardware intermediário / Servidor:** *Best-of-N* ($N \in \{2, 3\}$ rascunhos curtos) pontuados pelo verificador NLI + **`OutputGuard`** determinístico (bloqueio de truncamentos, eco de prompt, loops e contradições) com **degradação graciosa obrigatória** para o template determinístico sempre que `menor_risco > 0.45` ou nenhum candidato passar.

6. **Guardião de Memória (`Mutex` + Swap Sequencial no Edge 4 GB)** *(Cap. 3 Fig. 3.1; Cap. 4 §4.4; Apêndice A §A.5)*
   - **Invariante física no Edge (4 GB RAM):** **NUNCA** manter dois motores neurais carregados simultaneamente em RAM.
   - Todo acesso neural passa por exclusão mútua (`Mutex`), descarregando explicitamente `motor_ativo` antes de carregar `motor_alvo`, serializando apenas o contrato leve entre estágios (pico estabilizado em $\approx 620$ MB sem vazamentos). No servidor local (64–128 GB), relaxa-se para concorrência real mantendo os mesmos contratos.

7. **Dois Pipelines Operacionais Limpos e Segregados** *(Cap. 4 §4.4; Cap. 5 §5.1)*
   - **Fluxo 1 (Chat de Domínio Fechado):** Entrada (1) → Busca Híbrida (2) → Grafo/PPR (3) → Realização de Superfície (5) → `OutputGuard` / Best-of-N (6) [pula rubrica ASAG].
   - **Fluxo 2 (Corretor Discursivo ASAG):** Resposta do aluno (1) → Checagem simbólica de ordem/aliases (3, opcional) → Cross-Encoder NLI (4) → Feedback (5) → `OutputGuard` (6) [pula busca aberta na base inteira].
   - Telas gamificadas, múltipla escolha e associação de imagens permanecem **100% determinísticas** (zero IA).

8. **Contrato de Portabilidade Agnóstico de Domínio (Verbum → BioBlocks)** *(Prefácio; Cap. 5 §5.2; Cap. 6 §6.1–6.3)*
   - O mesmo núcleo neuro-simbólico validado no piloto **Verbum** (subgrafo isolado de 9 nós, suíte metamórfica 13/13, 32 casos adversariais no Moto G30) é replicado de forma idêntica no **BioBlocks** substituindo exclusivamente a camada plugável de domínio: nós/arestas de vias metabólicas, proposições atômicas das rubricas e **dicionário de normalização/aliases químicos** (além de *guardrails* anti-fraude contra texto no papel na extensão de visão de moléculas com Gemma 4 no servidor).
