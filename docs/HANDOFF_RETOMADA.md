# Handoff & Retomada — `verbum_2_0`

> **Última sincronização com o GitHub:** commit `5b25f6a` (`origin/main`)  
> **Origem:** sessão `agy cli` `9eb2f090-4c52-4a2a-bdba-04ee2df0f4ea` + subagente `a1f69420-c50a-4baa-82d0-c58ef31ed37c` (interrompidos por falta de créditos em `2026-12-03 11:54–11:56`).

---

## 1. O que JÁ foi feito e enviado ao GitHub (`5b25f6a`)

O subagente `Cross-Clause Bug Fixer & Moto G30 Re-Benchmarker` (`a1f69420`) chegou a concluir as edições de código e testes minutos antes de os créditos acabarem (todas preservadas intactas e já enviadas para `origin/main`):

1. **Código de produção editado (correção agnóstica de domínio):**
   - `verbum-native/app/src/main/java/com/example/verbum/engine/NeuroSymbolicAsagEngine.kt` (`+120/-46` linhas nas mudanças pendentes): diferença matemática de conjuntos de entidades distintivas entre proposições irmãs + proteção de entailment holístico (para evitar interferência cruzada entre cláusulas sem hardcode de domínio).
   - `verbum-native/app/src/main/java/com/example/verbum/domain/BomSamaritanoDomainPack.kt` (`+15/-15` linhas).
2. **Testes adicionados:**
   - `verbum-native/app/src/test/kotlin/com/example/verbum/engine/AsagAlgoV2AndGraphIntegrityTest.kt` (`+61` linhas).
   - `verbum-native/app/src/test/kotlin/com/example/verbum/engine/MatrizComplianceTest.kt` (`+139` linhas).
3. **Documentação & LaTeX da Matriz adicionados:**
   - `Matriz.pdf` (`477 KB`).
   - `Source/` (`main.tex`, `Makefile`, `style/book-style.tex`, capítulos `00` a `09` e apêndices `A` a `D`).

---

## 2. Onde o `agy cli` parou (e o que NÃO deu tempo de rodar)

Logo após aplicar as edições em `MatrizComplianceTest.kt` e `AsagAlgoV2AndGraphIntegrityTest.kt` (`11:54:24`), o subagente `a1f69420` caiu por falta de créditos. Por isso:

- **NÃO rodou** `./gradlew testDebugUnitTest` depois dessas últimas edições.
- **NÃO recompilou** o APK (`verbum-native/app/build/outputs/apk/debug/app-debug.apk` ainda é o build anterior, de `11:34`).
- **NÃO reinstalou** no Moto G30 nem re-executou o benchmark cego de 40 casos (tabela *Antes vs. Depois*).
- **NÃO gerou** o arquivo `.zip` mínimo pedido no último prompt.

---

## 3. Últimos prompts registrados antes da queda

1. **`11:44` / `11:46`:** corrigir o bug de forma **genérica/agnóstica de domínio** (não só o caso isolado do Bom Samaritano, mas qualquer caso de borda futuro).
2. **`11:48`:** estruturar métricas e modelagem sólida com **dicionário de sinônimos e antônimos** (no grafo/banco de dados/rubrica, alinhado à `Matriz.pdf`), sem ficar tratando caso por caso ao trocar de domínio.
3. **`11:54`:** discussão sobre usar `grafo_nos.aliases` para canonizar siglas técnicas (ex.: `PFK-1 → fosfofrutoquinase-1` no BioBlocks) vs. necessidade imediata na parábola do Bom Samaritano.
4. **`11:56` (último prompt):** ao terminar tudo, enviar ao GitHub e gerar um **`.zip` mínimo** contendo:
   - o APK atualizado do app;
   - o mapa de arquivos ([docs/MAPA_DO_QUEBRA_CABECA.md](MAPA_DO_QUEBRA_CABECA.md));
   - resumo do que já foi feito e do que falta fazer.

---

## 4. Checklist exato para retomar quando os créditos voltarem

1. **Validar as últimas edições no JVM:**
   ```bash
   cd /home/felipe/Documents/verbum_2_0/verbum-native
   ./gradlew testDebugUnitTest
   ```
2. **Gerar novo APK atualizado (e instalar no Moto G30 se estiver conectado):**
   ```bash
   ./gradlew assembleDebug
   ```
3. **Re-executar o benchmark cego de 40 casos no Moto G30** para validar a tabela *Antes vs. Depois* da correção agnóstica de `NeuroSymbolicAsagEngine.kt` e atualizar o relatório/`docs/MAPA_DO_QUEBRA_CABECA.md` se houver novos números.
4. **Decidir sobre melhoria futura (BioBlocks):** implementar leitura de `grafo_nos.aliases` na camada de normalização (canonização de siglas técnicas) e revisar o dicionário de sinônimos/antônimos previsto na `Matriz.pdf`.
5. **Gerar o `.zip` mínimo** com o APK recém-compilado, `docs/MAPA_DO_QUEBRA_CABECA.md` e este resumo/status final, e subir o commit final no GitHub.
---

## 5. Melhorias & Otimizações Aplicadas na Revisão Seguinte (Agnósticas de Domínio)

Além do commit `5b25f6a`, foram aplicadas melhorias cirúrgicas alinhadas à `Matriz.pdf` e ao `MANUAL.md` (Regressão Zero):

1. **Canonização via `grafo_nos.aliases` + Pré-indexação (`KnowledgeGraphEngine.kt` & `NeuroSymbolicAsagEngine.kt`):**
   - Pré-indexação dos aliases normalizados por nó (`normalizedAliasesByNodeId`), eliminando re-normalizações NFD e recompilações de `Regex` dentro de loops em `findAnchorNodes()` e `verifyChronologicalOrder()`.
   - Novo método `canonicalizeText(text)` movido estritamente por `grafo_nos.aliases` (ex.: `PFK-1 → fosfofrutoquinase 1`, `HK → hexoquinase`, `estalagem → hospedaria`), integrado ao gate de sobreposição de tópico do `NeuroSymbolicAsagEngine`.
   - Suporte seguro a siglas técnicas de 2 caracteres (`HK`, `PK`, etc.) filtrando stopwords portuguesas de 2 letras.
2. **Portabilidade BioBlocks e Hot-Path no `Orbis4OutputGuard.kt`:**
   - Pré-compilação única das listas de marcadores normalizados (zero alocação/normalização repetida por chamada).
   - Verificação de alucinações 270M consciente de domínio: termos presentes na rubrica/fatos ativos (como `"citrato"` no Ciclo de Krebs do BioBlocks) passam a ser aceitos automaticamente, mantendo o bloqueio integral no Verbum.
3. **Conformidade de Hardware com a Matriz (`NeuroSymbolicMemoryManager.kt`):**
   - `HardwareTier.TIER_1_ENTRY` atualizado para refletir `mDeBERTa-v3 NLI Selective INT8 (384 MB)` + `Templates Dinâmicos Estruturados (0 MB RAM)` (alinhado ao Checklist #4 e #5 da `Matriz.pdf`).
4. **Higiene e Segurança em `HybridSearchEngine.kt`:**
   - `WHITESPACE_REGEX` promovido para constante de `companion object` e cálculo de tamanho binário `VEMB` protegido contra overflow de `Int` (`Long`).
5. **Novos Testes Unitários JVM (`MatrizComplianceTest.kt`):**
   - Cobertura adicionada para `canonicalizeText` + siglas de 2 caracteres (BioBlocks), `Orbis4OutputGuard` consciente de domínio (`citrato`) e `HardwareTier.TIER_1_ENTRY`.

6. **Ajustes Cirúrgicos Pós-Benchmark Moto G30 + CI de APK na Nuvem:**
   - `NeuroSymbolicAsagEngine.kt`: resgate seguro de parágrafos longos (`> 24` palavras) encadeados por vírgula sem quebrar o veto de contraste `", mas"` em frases curtas (endereça falsos negativos tipo `Q1_04`/`Q1_05`).
   - `BomSamaritanoDomainPack.kt`: refinamento de `lc10_q4_p1_pergunta_origem` explicitando *"Um doutor da lei perguntou a Jesus quem é o seu próximo."* (fecha a brecha de meia-verdade `Q4_09`).
   - `.github/workflows/build-android-apk.yml`: workflow GitHub Actions que roda `./gradlew testDebugUnitTest`, compila `./gradlew assembleDebug` e publica `verbum-2.0-debug-apk` para download direto no celular a cada push na `main` ou acionamento manual (`workflow_dispatch`).

> **Validação pendente na máquina local (JDK + Android SDK):** rodar `./gradlew testDebugUnitTest`, `./gradlew assembleDebug` e o re-benchmark de 40 casos no Moto G30.
