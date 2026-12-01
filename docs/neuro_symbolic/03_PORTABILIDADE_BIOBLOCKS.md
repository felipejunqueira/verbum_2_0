# Blueprint de Portabilidade — BioBlocks (Bioquímica / UFABC / PIPE-FAPESP)

**Guia de Transferência Tecnológica e Protocolo Experimental**  
**Escopo:** Demonstração arquitetural de como o motor *Compound AI Neuro-Simbólico* validado no **Verbum (`org.verbum.app`)** transfere-se com reuso integral de código para o **BioBlocks** (plataforma estilo Duolingo para Bioquímica no ensino superior — UFABC) e estrutura a prova de conceito científica para submissão ao **PIPE/FAPESP Fase 1**.

---

## 1. Visão Geral: Núcleo Agnóstico vs. Ativos Trocáveis de Domínio

A principal virtude de engenharia do motor construído para o Verbum é o desacoplamento estrito entre **infraestrutura de inferência/raciocínio** e **conhecimento de domínio**. Ao contrário de um LLM monolítico *fine-tunado* em fatos bíblicos (que exigiria retreino caro para mudar de área), a arquitetura Neuro-Simbólica separa o código-fonte portátil dos ativos de dados.

```mermaid
flowchart LR
    subgraph CORE["Nucleo Agnostico ao Dominio - 100 por cento Reutilizado"]
        MM["NeuroSymbolicMemoryManager - Plato ~595-620 MB PSS"]
        HYB["Motor Hibrido SQLite FTS5 + int8 128d + RRF"]
        GRAPH["Grafo SQLite - Escopo Componente Conexo + SUCEDIDO_POR + Narracao Reversa"]
        NLI["mDeBERTa-v3 Selective INT8 384 MB + AlgoV2 + Short-Circuit 2 passos"]
        SURF["Estagio 2 Opcao C: Templates Dinamicos sobre FactualPlan < 2 ms"]
        UI["Compose + Caixa de Vidro Raio-X: E/N/C, subgrafo, latencia, RAM"]
    end

    subgraph ASSETS["Ativos Trocaveis - Pacote BioBlocks"]
        DB["conhecimento_bioblocks.db - Vias Metabolicas e Textos"]
        VEC["vetores_128d.bin - Embeddings Bioquimica"]
        DICT["Normalizador de Siglas e Aliases Quimicos - IUPAC / Siglas"]
        RUB["Proposicoes Atomicas - Soma de Pesos igual a 10"]
        FT["Fine-tuning de Dominio / LoRA Opcional ChatMentor e Tier 2-3"]
    end

    ASSETS --> CORE
```

### Matriz de Reuso e Substituição

| Camada do Sistema | Verbum (Teologia Bíblica — Validado Moto G30) | BioBlocks (Bioquímica — UFABC) | Status de Portabilidade |
| :--- | :--- | :--- | :--- |
| **Guardião de RAM e Runtime** | `NeuroSymbolicMemoryManager` (`~595–620 MB` PSS em platô plano, `0` *memory leak* no Moto G30) | Idêntico (`~595–620 MB` PSS em 4 GB RAM, Tiers 1–3) | **100% Reutilizado** |
| **Motor de Busca Híbrida** | SQLite `FTS5` (`BM25`) + `vetores_128d.bin` + RRF (`k=60`) | Idêntico sobre textos-base (Lehninger/Voet/UFABC) | **100% Reutilizado** |
| **Engine de Grafos** | Grafo SQLite (`87` nós / `135` arestas), **escopo por componente conexo**, `PPR/BFS`, `SUCEDIDO_POR` + narração reversa e desambiguação NLI | Grafo metabólico com escopo por via/questão, `PPR/BFS` e verificador de direcionalidade | **100% Reutilizado** |
| **Corretor ASAG NLI** | **`mDeBERTa-v3 Selective MatMul-only INT8` (`384 MB`)** + *AlgoV2* + *Short-Circuit* 2 passos (`4` intra / `1` inter ORT; `MAE 1.550`, `0/11` Crit FP) *(e `MiniLMv2 FP16` `204 MB` como opção `~0,7s`)* | Mesma stack exata + pré-normalização de siglas/aliases bioquímicos + *fine-tuning* de domínio | **Reutilizado (+ Normalizador)** |
| **Estágio 2 (Feedback ASAG)** | **Opção C: NLG Estruturado Determinístico sobre `FactualPlan`** (`< 2 ms`, `0 MB` extra, `0%` alucinação) *(LiteRT-LM / Gemma 3 / LFM2.5 opcionais apenas p/ `ChatMentor`, Tier 2–3 ou futuro LoRA)* | Idêntico: **Opção C** sobre `FactualPlan` bioquímico (`LiteRT-LM` / LoRA opcionais para `ChatMentor` ou Tier 2–3) | **100% Reutilizado** |
| **Observabilidade (`🔬 Raio-X`)** | Caixa de Vidro em tempo real: `(E/N/C)`, subgrafo acionado, latência, chamadas ONNX e RAM | Idêntico para auditoria pedagógica docente/discente | **100% Reutilizado** |
| **Base Factual (`SQLite`)** | ~31 mil versículos + grafo histórico/parábolas (`conhecimento.db`) | Vias metabólicas, enzimas, cofatores, regulação alostérica | **Ativo Substituível** |
| **Interface Gamificada** | Trilha, barra de progresso, Bottom Sheet `0–10`, Chat | Idêntico (identidade visual BioBlocks) | **100% Reutilizado** |

> [!CAUTION]
> **Modelos Descartados por Colapso Empírico (Não Portar para o BioBlocks):**
> - **Quantizações comunitárias ingênuas (`MiniLMv2 INT8` de `102 MB` e `mDeBERTa-v3` comunitário de `322 MB`):** sofreram colapso empírico de logits (`MAE 4.062` e `0,00 / 10` em paráfrases no `mDeBERTa-v3` comunitário). O BioBlocks herda exclusivamente a receita **`tools/export_mdeberta_selective_int8.py` (`384 MB`)** (que mantém `/pooler`, `/classifier` e as 12 projeções `output/dense/MatMul` em `FP32`).
> - **LLM `sub-500M` no Estágio 2 ASAG Tier 1 (`LFM2.5-350M_int4` / `Gemma 3 270M` + *Best-of-N*):** testes no Moto G30 mostraram que `LFM2.5-350M` levou `13–15s`, vazou prompts e alucinou fatos históricos, enquanto `Gemma 3 270M` é *gated* e não opera como gerador padrão no Tier 1. Por isso, o feedback discursivo Tier 1 no BioBlocks usa a **Opção C determinística** (`< 2 ms`, `0%` alucinação), deixando `LiteRT-LM` (`LFM2.5` / `Gemma 3` / `Qwen3.5`) reservado apenas para `ChatMentor`, Tier 2–3 ou futura destilação LoRA.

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

### 2.3. Escopo de Subgrafo, Raciocínio *Multi-Hop* (PPR) e Narração Reversa
- **Escopo de Subgrafo por Componente Conexo da Questão:** Assim como no Verbum (onde questões de Daniel, Apocalipse e Parábolas não vazam nós entre si), uma questão de *Glicólise* restringe o escopo do grafo ao componente conexo da via glicolítica, evitando interferência espúria de nós do *Ciclo de Krebs* ou *Beta-Oxidação* durante o cálculo de sobreposição e verificação sequencial.
- **Personalized PageRank (PPR) no Chat de Bioquímica:** Quando o estudante faz uma pergunta transversal (*"O que acontece com a glicólise e o ciclo de Krebs se faltar oxigênio?"*), os nós âncora (`Oxigenio`, `Ciclo_de_Krebs`, `Glicolise_Anaerobia`) recebem teleporte inicial $\mathbf{p}$. Em `< 30 ms` na CPU, o PPR e o BFS percorrem `Oxigenio → Cadeia_Respiratoria → NADH/NAD+ → Ciclo_de_Krebs` e `Piruvato → Lactato`, recuperando exatamente a passagem `102` e bloqueando alucinações sobre síntese aeróbia de ATP.
- **Verificador Sequencial (`SUCEDIDO_POR`) com Narração Reversa Explícita + Desambiguação NLI:** A mesma função de verificação cronológica/sequencial valida direcionalidade metabólica e reações irreversíveis. Se o aluno escrever que *"a PFK-1 converte frutose-1,6-bisfosfato em frutose-6-fosfato"*, o grafo sinaliza a inversão `Frutose_1_6_Bisfosfato → Frutose_6_Fosfato` de maneira determinística; já se o aluno escrever em narração reversa válida (*"a frutose-1,6-bisfosfato é formada após a frutose-6-fosfato"*), os marcadores explícitos de narração reversa somados à desambiguação NLI evitam falso positivo.

---

## 3. Teto em Paráfrases Zero-Overlap (`2,5/10`), Normalização de Siglas e Fine-Tuning de Domínio

A auditoria real no Moto G30 com `mDeBERTa-v3 Selective INT8 (384 MB) + AlgoV2 + Short-Circuit` revelou tanto o salto expressivo de precisão (`MAE 1.550`, `0/11` falsos positivos críticos) quanto um limite científico honesto que orienta diretamente o desenho do BioBlocks: **o teto de `2,5 / 10` em paráfrases radicais com zero *overlap* lexical** (observado nos casos mais difíceis da bateria cega, onde respostas conceitualmente corretas, porém formuladas sem nenhum termo compartilhado com as proposições atômicas, atingiram apenas `2,5/10` dentro da média de `4,24/10` das paráfrases radicais).

Em Bioquímica, esse fenômeno se intensificaria sem adaptação prévia porque um mesmo metabólito ou enzima aparece sob siglas, nomes IUPAC, formas ionizadas e ácidos conjugados distintos (`F6P` vs. `frutose-6-fosfato`, `ácido pirúvico` vs. `piruvato`, `CTE` vs. `cadeia transportadora de elétrons`, `PFK-1` vs. `fosfofrutoquinase-1`). A solução no BioBlocks combina duas camadas complementares sobre a mesma stack do Verbum:
1. **Normalização Determinística Pré-NLI de Siglas e Aliases Bioquímicos (`normalizar_entidades_bioquimicas`):** converte siglas e sinônimos técnicos para sua forma canônica antes de acionar o `mDeBERTa-v3 Selective INT8` e o grafo, eliminando artificialmente parte substancial do *zero-overlap* lexical.
2. ***Fine-Tuning* de Domínio no Cross-Encoder NLI:** ajuste supervisionado (ou destilação *cross-encoder* com pares `(resposta_discente, proposição_atômica)` rotulados por docentes da UFABC) para ensinar equivalências semânticas bioquímicas que modelos XNLI generalistas não capturam (ex.: *"falta de aceptor final de elétrons"* $\leftrightarrow$ *"ausência de $O_2$ paralisa a CTE"*), superando o teto de `2,5/10` em paráfrases zero-overlap.

| Forma Canônica no Grafo | Aliases Mapeados (`grafo_nos.aliases`) | Risco Sem Normalização |
| :--- | :--- | :--- |
| `piruvato` | `piruvato\|ácido pirúvico\|acido piruvico` | Cross-Encoder genérico pode reduzir `p(entailment)` ao comparar `"ácido pirúvico"` com `"piruvato"`. |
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

1. **Risco Tecnológico Explícito:** Como entregar avaliação discursiva formativa (ASAG) e tutoria relacional *multi-hop* com **0% de alucinação no feedback ASAG** dentro de dispositivos populares (`≤ 4 GB RAM`, `< 1 GB` em disco, platô PSS de `~595–620 MB` sem *memory leak*, 100% offline ou em servidor universitário de baixo custo), onde modelos generativos *sub-500M* comprovadamente falham (`13–15s`, vazamento de prompt e alucinação factual) e quantizações `INT8` comunitárias colapsam?
2. **Propriedade Intelectual de Plataforma:** O ativo não é apenas conteúdo de Bioquímica, mas o **Motor Educacional Neuro-Simbólico Portátil** (`mDeBERTa-v3 Selective INT8 384 MB + AlgoV2 + Short-Circuit 2 passos + Grafo SQLite com escopo de domínio + Opção C Determinística sobre FactualPlan + Caixa de Vidro Raio-X`), transferível entre verticais (Ensino Superior em Bioquímica/Saúde, Preparatórios, Educação Básica offline).
3. **Validação Cruzada de Domínio:** Provar o mesmo código-núcleo operando simultaneamente em dois domínios estruturalmente distintos (Teologia/História no Verbum — já validado no Moto G30 com `MAE 1.550` e `0/11` falsos positivos críticos — e Metabolismo/Bioquímica no BioBlocks).

### 5.2. Protocolo Experimental de Benchmark para PIPE Fase 1

A Fase 1 (Viabilidade Técnica) deve executar um estudo comparativo controlado sobre um conjunto curado de **100 a 200 questões discursivas e respostas reais de alunos (UFABC)** em Bioquímica (cobrindo Glicólise, Ciclo de Krebs, Fosforilação Oxidativa e Cinética Enzimática), avaliando quatro sistemas:

1. **Baseline Monolítico On-Device:** `LFM2.5-350M` / `Gemma 3` / `Gemma 3 1B` operando diretamente via prompt sem decomposição NLI nem Grafo (no Moto G30, `LFM2.5-350M_int4` já falhou como realizador em `13–15s` com alucinação factual).
2. **Motor Neuro-Simbólico Tier 1 Ultra-Leve (`≤ 4 GB RAM`):** `MiniLMv2-L6 FP16` (`204,2 MB`) + *AlgoV2* + *Short-Circuit* + Grafo SQLite (escopo por via metabólica) + **Opção C** (`< 2 ms`). *(Quantizações comunitárias `MiniLMv2 INT8` de `102 MB` e `mDeBERTa-v3` de `322 MB` são excluídas por colapso empírico.)*
3. **Motor Neuro-Simbólico Tier 1 Validado / Domínio BioBlocks:** **`mDeBERTa-v3 Selective MatMul-only INT8` (`384 MB`)** + *AlgoV2* + *Short-Circuit* em 2 passos + Grafo SQLite com escopo por componente conexo + **Opção C** (`FactualPlan → Templates Estruturados`), comparado antes e após **normalização de siglas/aliases bioquímicos + *fine-tuning* de domínio** (para superar o teto de `2,5/10` em paráfrases *zero-overlap*). *(No Tier 2/3, inclui também `mDeBERTa-v3 FP16` `533 MB`; `LiteRT-LM` / `Gemma 3` / `LFM2.5` permanecem opcionais apenas para `ChatMentor`, Tier 2–3 ou futura destilação LoRA.)*
4. **Referência Humana (Padrão-Ouro):** Dupla correção independente por docentes/monitores de Bioquímica da UFABC utilizando a mesma rubrica atômica (`∑ w_i = 10`).

### 5.3. Métricas Quantitativas e Critérios de Sucesso

| Métrica | Método de Medição | Meta PIPE Fase 1 |
| :--- | :--- | :--- |
| **Kappa de Cohen (`κ`)** | Concordância categórica por proposição atômica (`acerto`, `erro`, `omissão`) contra avaliadores humanos UFABC. | `κ ≥ 0,75` (sem fine-tuning, c/ normalizador) e `κ ≥ 0,82` (com fine-tuning de domínio), superando o baseline monolítico. |
| **Correlação de Pearson (`r`) & MAE** | Correlação linear e MAE (`0–10`) contra a média humana (ancorado no baseline real Moto G30 do Verbum: `MAE 1.550`, `0/11` Crit FP). | `r ≥ 0,85` (`MAE ≤ 1,2` com normalização + fine-tuning bioquímico; `0%` falsos positivos críticos). |
| **Estabilidade de RAM (`PSS`)** | Perfilamento real em aparelho Android de entrada (`Moto G30`, `3,64–4 GB RAM`) via `dumpsys meminfo` / Profiler. | **Platô plano `~595–620 MB` PSS** com `mDeBERTa-v3 Selective INT8` (`~456 MB` no `MiniLMv2 FP16`), **0 crashes OOM/LMK e 0 memory leak** em baterias contínuas. |
| **Latência Ponta a Ponta** | Cronometragem por estágio (telemetria **`🔬 Raio-X`**): busca/grafo, NLI ONNX (`4` intra / `1` inter, *pre-warming* `~9,7s`, *Short-Circuit* 2 passos) e **Opção C**. | Grafo `< 30 ms`; **Opção C `< 2 ms`**; NLI warm `~0,7s` (`MiniLMv2 FP16`) ou `~8,0–8,4s` (`mDeBERTa-v3 Selective INT8` no Snapdragon 662). |
| **Taxa de Alucinação (`%`)** | Auditoria cega dos feedbacks ASAG gerados a partir do `FactualPlan` e respostas do `ChatMentor`. | **0% de alucinação factual no ASAG Tier 1** (garantido pela **Opção C** determinística sobre `FactualPlan` + escopo de subgrafo). |

---

## 6. Roteiro Prático de Execução (Verbum → BioBlocks)

1. **Semana 1–2 (Prototipagem Python + Fine-Tuning de Domínio):** Rodar o pipeline `mDeBERTa-v3` (`id2label` e `tokenizer.json` dinâmicos + `normalizar_entidades_bioquimicas`) sobre questões piloto de Glicólise e Cadeia Respiratória, medindo o ganho de `κ` e `MAE` sobre o teto `2,5/10` de paráfrases *zero-overlap* antes e após o *fine-tuning* bioquímico, seguido de exportação via `tools/export_mdeberta_selective_int8.py` (`384 MB`).
2. **Semana 3–4 (Construção do Grafo Metabólico com Escopo):** Extrair triplas de 3 vias metabólicas centrais para `conhecimento_bioblocks.db` + `vetores_128d.bin`, validando escopo de subgrafo por componente conexo, PPR *multi-hop* e detecção determinística de inversão substrato/produto (com suporte a narração reversa explícita + desambiguação NLI).
3. **Semana 5–6 (Embarque Android & Benchmark de RAM no Moto G30):** Subir `conhecimento_bioblocks.db` + **`mDeBERTa-v3 Selective INT8 (384 MB)`** (mais `MiniLMv2 FP16` `204 MB` como perfil ultra-rápido opcional) no mesmo shell Kotlin do Verbum (**AlgoV2 + Short-Circuit + Opção C + `🔬 Raio-X`**) e validar platô de RAM (`~595–620 MB` PSS), latência warm e 0 *memory leak* em dispositivo Tier 1 (`3,64–4 GB` RAM).
4. **Submissão PIPE Fase 1:** Consolidar os resultados comparativos **Verbum (Domínio A) + BioBlocks (Domínio B)** como evidência empírica de plataforma Deep Tech portátil, auditável (`🔬 Raio-X`) e livre de dependência contínua de nuvem proprietária.
