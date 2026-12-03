package com.example.verbum.engine

import com.example.verbum.model.AtomicProposition
import com.example.verbum.model.FactualPlan
import com.example.verbum.model.NliProbabilities
import com.example.verbum.model.PropositionEvaluation
import com.example.verbum.model.PropositionVerdict
import com.example.verbum.model.TheologicalConcept
import kotlin.math.round

/**
 * Perfil calibrado de operação do Cross-Encoder NLI (ponto ótimo 0-FP validado no benchmark).
 */
enum class AsagModelProfile(
    val entailmentThreshold: Float,
    val contradictionThreshold: Float = NeuroSymbolicAsagEngine.DEFAULT_CONTRADICTION_THRESHOLD
) {
    MINILM_V2_FP16(entailmentThreshold = 0.50f),
    MDEBERTA_V3_FP16(entailmentThreshold = 0.50f),
    MDEBERTA_V3_SELECTIVE_INT8(entailmentThreshold = 0.65f);

    companion object {
        fun inferFromEngineName(engineName: String?): AsagModelProfile {
            val lower = engineName?.lowercase().orEmpty()
            return when {
                lower.contains("mdeberta") && (lower.contains("int8") || lower.contains("selective") || lower.contains("quant")) ->
                    MDEBERTA_V3_SELECTIVE_INT8
                lower.contains("mdeberta") ->
                    MDEBERTA_V3_FP16
                else ->
                    MINILM_V2_FP16
            }
        }
    }
}

/**
 * Estágio 1 da Arquitetura Compound AI Neuro-Simbólica (ASAG):
 * Combina Cross-Encoder NLI Bidirecional (ONNX FP16/INT8) sobre Proposições Atômicas (AlgoV2)
 * + Verificação Cronológica/Relacional no Grafo de Conhecimento (SUCEDIDO_POR + PPR)
 * + Fallback Simbólico Determinístico quando o modelo ONNX ainda não foi baixado.
 */
class NeuroSymbolicAsagEngine(
    private val nliEncoder: NliCrossEncoder? = null,
    private val knowledgeGraph: KnowledgeGraphEngine = KnowledgeGraphEngine.createBuiltInCoreGraph(),
    private val symbolicEngine: AsagScoringEngine = AsagScoringEngine(),
    private val memoryManager: NeuroSymbolicMemoryManager = NeuroSymbolicMemoryManager(),
    entailmentThreshold: Float? = null,
    private val contradictionThreshold: Float = DEFAULT_CONTRADICTION_THRESHOLD,
    private val contradictionPenaltyFactor: Float = DEFAULT_CONTRADICTION_PENALTY,
    val modelProfile: AsagModelProfile = AsagModelProfile.inferFromEngineName(nliEncoder?.engineName)
) {
    private val explicitEntailmentThreshold: Float? = entailmentThreshold
    private val entailmentThreshold: Float
        get() = explicitEntailmentThreshold
            ?: (nliEncoder as? OnnxNliCrossEncoder)?.recommendedEntailmentThreshold
            ?: modelProfile.entailmentThreshold

    companion object {
        const val DEFAULT_ENTAILMENT_THRESHOLD = 0.50f
        const val MDEBERTA_SELECTIVE_INT8_ENTAILMENT_THRESHOLD = 0.65f
        const val DEFAULT_CONTRADICTION_THRESHOLD = 0.72f
        const val DEFAULT_CONTRADICTION_VETO = 0.50f
        const val DEFAULT_CONTRADICTION_PENALTY = 0.50f
        private const val LONG_RUNON_WORD_THRESHOLD = 14
        private const val SLIDING_WINDOW_WORDS = 11
        private const val SLIDING_WINDOW_STRIDE = 5
        private const val MAX_CLAUSE_UNITS = 10

        private val PUNCTUATION_CLAUSE_REGEX = Regex("[.?!;\\n]+")
        private val MOBILE_CONJUNCTION_SPLIT_REGEX = Regex(
            "\\s+(?=(?:mas\\s+|por[eé]m\\s+|porque\\s+|pq\\s+|a[ií]\\s+|depois\\s+|dps\\s+|j[aá]\\s+|e\\s+(?:o|a|os|as|no|na|nos|nas|de|do|da|em|que|q|depois|dps)\\s+))",
            RegexOption.IGNORE_CASE
        )
        private val BARE_E_SPLIT_REGEX = Regex("\\s+(?=e\\s+)", RegexOption.IGNORE_CASE)
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val CANONICAL_NEGATION_MARKERS = setOf(
            "sem", "nao", "nunca", "jamais", "nem", "tampouco", "nada"
        )
        private val GENERIC_TOPIC_STOPWORDS = setOf(
            "representa", "representam", "representando", "simboliza", "simbolizam", "simbolizando",
            "significa", "significam", "significando", "mostra", "mostram", "indica", "indicam",
            "corresponde", "correspondem", "equivale", "equivalem", "refere", "referem",
            "ocorre", "ocorrem", "acontece", "acontecem", "possui", "possuem", "trata", "tratam",
            "envolve", "envolvem", "havia", "tambem",
            "quem", "qual", "quais", "onde", "quando", "como", "para", "pelo", "pela", "pelos", "pelas",
            "sobre", "entre", "isso", "isto", "esse", "essa", "este", "esta", "eles", "elas",
            "muito", "muita", "todo", "toda", "todos", "todas", "cada", "mais", "menos",
            "outro", "outra", "outros", "outras", "tudo", "algo", "alguem", "seus", "suas", "nosso", "nossa",
            "dele", "dela", "deles", "delas", "mesmo", "mesma", "mesmos", "mesmas",
            "lado", "direto", "longe", "perto", "apos", "antes", "depois", "durante",
            "entao", "assim", "porem", "contudo", "porque", "apenas", "somente", "ainda",
            "fazer", "faze", "fazem", "feito",
            "passou", "passar", "passam", "passaram", "passa",
            "ajudou", "ajudar", "ajudam", "ajudaram", "ajuda",
            "ignorou", "ignorar", "ignoram", "ignoraram",
            "parou", "parar", "param", "pararam",
            "cuidou", "cuidar", "cuidam", "cuidaram", "cuidado", "cuidados",
            "levou", "levar", "levam", "levaram",
            "colocou", "colocar", "colocam", "colocaram",
            "sentiu", "sentir", "sentem", "sentiram",
            "seguiu", "seguir", "seguem", "seguiram",
            "serve", "servem", "responde", "respondem", "demonstra", "demonstram",
            "ficou", "ficar", "deixou", "deixar"
        )

        internal data class ClauseUnit(
            val text: String,
            val isFullAnswer: Boolean
        )

        internal data class ClauseNliScore(
            val clause: String,
            val probs: NliProbabilities,
            val isFullAnswer: Boolean = false
        )

        internal data class AggregatedNliResult(
            val probabilities: NliProbabilities,
            val contradictingClauseHasTopicOverlap: Boolean
        )

        internal fun propositionTopicTokens(prop: AtomicProposition): Set<String> =
            (prop.keywords + prop.synonyms + listOf(prop.statement))
                .flatMap { AsagTextUtils.tokenize(it) }
                .filter { it.length >= 4 && it !in GENERIC_TOPIC_STOPWORDS }
                .toSet()

        /**
         * Calcula o conjunto de tokens distintivos por proposição (`D_i = T_i - Union_{j != i} T_j`),
         * de forma 100% agnóstica de domínio, isolando as entidades que identificam cada proposição
         * específica frente às suas irmãs na mesma questão.
         */
        internal fun computeDistinctiveTokensByProposition(
            propositions: List<AtomicProposition>
        ): List<Set<String>> {
            if (propositions.size <= 1) return propositions.map { emptySet() }
            val tokenSets = propositions.map { propositionTopicTokens(it) }
            return tokenSets.indices.map { i ->
                val otherUnion = HashSet<String>()
                for (j in tokenSets.indices) {
                    if (j != i) otherUnion.addAll(tokenSets[j])
                }
                tokenSets[i] - otherUnion
            }
        }

        /**
         * Verifica se o aluno ao menos tocou no assunto da proposição antes de classificar uma
         * saída NLI como CONTRADIÇÃO (evita o artefato clássico do XNLI de marcar tópicos omitidos
         * como contradição).
         */
        internal fun hasTopicOverlap(studentAnswer: String, prop: AtomicProposition): Boolean {
            val studentTokens = AsagTextUtils.tokenize(studentAnswer)
                .filter { it.length >= 4 && it !in GENERIC_TOPIC_STOPWORDS }
                .toSet()
            if (studentTokens.isEmpty()) return false
            val propTokens = propositionTopicTokens(prop)
            return studentTokens.any { st ->
                st in propTokens || propTokens.any { pt -> AsagTextUtils.isStemMatch(st, pt) }
            }
        }

        /**
         * Verifica se uma cláusula menciona os tokens distintivos da proposição (`D_i`) antes de aceitar
         * uma contradição NLI, evitando que substantivos ou ações compartilhadas entre proposições irmãs
         * disparem falsas contradições entre cláusulas de personagens ou etapas diferentes.
         */
        internal fun hasContradictionTopicOverlap(
            clauseText: String,
            prop: AtomicProposition,
            distinctiveTokens: Set<String> = emptySet()
        ): Boolean {
            if (distinctiveTokens.isEmpty()) {
                return hasTopicOverlap(clauseText, prop)
            }
            val clauseTokens = AsagTextUtils.tokenize(clauseText)
                .filter { it.length >= 4 && it !in GENERIC_TOPIC_STOPWORDS }
                .toSet()
            if (clauseTokens.isEmpty()) return false
            return clauseTokens.any { ct ->
                ct in distinctiveTokens || distinctiveTokens.any { dt -> AsagTextUtils.isStemMatch(ct, dt) }
            }
        }

        /**
         * Detecta se a própria proposição/rubrica expressa uma negação canônica positiva
         * (ex.: "pedra cortada sem mãos", "não se curvaram", "sem gasto de ATP", "não requer oxigênio"),
         * evitando que a janela lexical W=3 converta respostas corretas em falsas contradições.
         */
        internal fun propositionHasNegationMarker(
            concept: TheologicalConcept,
            prop: AtomicProposition = concept.toAtomicProposition()
        ): Boolean {
            val sources = prop.allStatements() + prop.keywords + prop.synonyms + listOf(concept.description)
            return sources.any { text ->
                AsagTextUtils.tokenize(text).any { tok ->
                    tok in CANONICAL_NEGATION_MARKERS || tok.startsWith("nenhum")
                }
            }
        }

        internal fun matchesExplicitNegations(concept: TheologicalConcept, studentAnswer: String): Boolean {
            if (concept.negations.isEmpty()) return false
            val sentenceTokens = AsagTextUtils.splitIntoSentences(studentAnswer)
                .map { AsagTextUtils.tokenize(it) }
                .filter { it.isNotEmpty() }
            if (sentenceTokens.isEmpty()) return false
            return concept.negations.any { explicitNegation ->
                val negTokens = AsagTextUtils.tokenize(explicitNegation)
                negTokens.isNotEmpty() && sentenceTokens.any { st ->
                    AsagTextUtils.containsContiguousSequence(st, negTokens)
                }
            }
        }

        /**
         * Divide respostas compostas em cláusulas atômicas + janelas deslizantes (para texto móvel sem pontuação)
         * + texto integral para maximizar a precisão do Cross-Encoder NLI (AlgoV2).
         */
        internal fun splitIntoClauses(answer: String): List<String> =
            splitIntoClauseUnits(answer).map { it.text }

        internal fun splitIntoClauseUnits(answer: String): List<ClauseUnit> {
            val cleaned = answer.trim()
            if (cleaned.isEmpty()) return emptyList()

            val punctParts = cleaned
                .split(PUNCTUATION_CLAUSE_REGEX)
                .map { it.trim() }
                .filter { it.length >= 4 }

            val subParts = mutableListOf<String>()
            val hasInternalComma = cleaned.contains(',')
            for (part in punctParts) {
                subParts.add(part)
                val words = part.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
                if (punctParts.size <= 1 && !hasInternalComma && words.size > LONG_RUNON_WORD_THRESHOLD) {
                    val conjParts = part
                        .split(MOBILE_CONJUNCTION_SPLIT_REGEX)
                        .map { it.trim() }
                        .filter { it.length >= 4 && it.split(WHITESPACE_REGEX).count { w -> w.isNotBlank() } >= 2 }
                    if (conjParts.size > 1) {
                        subParts.addAll(conjParts)
                    } else if (punctParts.size <= 1) {
                        val bareEParts = part
                            .split(BARE_E_SPLIT_REGEX)
                            .map { it.trim() }
                            .filter { it.length >= 4 && it.split(WHITESPACE_REGEX).count { w -> w.isNotBlank() } >= 2 }
                        if (bareEParts.size > 1) {
                            subParts.addAll(bareEParts)
                        }
                    }

                    var start = 0
                    while (start < words.size) {
                        val end = (start + SLIDING_WINDOW_WORDS).coerceAtMost(words.size)
                        val window = words.subList(start, end).joinToString(" ")
                        if (window.length >= 4) {
                            subParts.add(window)
                        }
                        if (end >= words.size) break
                        start += SLIDING_WINDOW_STRIDE
                    }
                } else if (punctParts.size <= 1 && hasInternalComma && words.size > 24) {
                    val commaParts = part.split(",")
                        .map { it.trim() }
                        .filter { seg ->
                            val segWords = seg.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
                            val lower = seg.lowercase()
                            segWords.size >= 5 &&
                                !lower.startsWith("mas ") &&
                                !lower.startsWith("porém ") &&
                                !lower.startsWith("porem ") &&
                                !lower.startsWith("contudo ") &&
                                !lower.startsWith("todavia ")
                        }
                    if (commaParts.size > 1) {
                        subParts.addAll(commaParts)
                    }
                }
            }

            val units = ArrayList<ClauseUnit>(MAX_CLAUSE_UNITS)
            val seen = HashSet<String>()
            seen.add(cleaned)
            units.add(ClauseUnit(cleaned, isFullAnswer = true))
            for (part in subParts) {
                if (seen.add(part)) {
                    units.add(ClauseUnit(part, isFullAnswer = false))
                    if (units.size >= MAX_CLAUSE_UNITS) break
                }
            }
            return units
        }
    }

    data class Stage1Output(
        val factualPlan: FactualPlan,
        val matchedConcepts: List<TheologicalConcept>,
        val missingConcepts: List<TheologicalConcept>,
        val negatedLabels: List<String>,
        val nliActive: Boolean
    )

    suspend fun evaluate(
        concepts: List<TheologicalConcept>,
        studentAnswer: String,
        biblicalReference: String = "",
        maxScore: Float = 10.0f
    ): Stage1Output {
        val propositions = normalizePropositions(concepts, maxScore)
        if (propositions.isEmpty()) {
            val emptyPlan = FactualPlan(
                score = maxScore,
                maxScore = maxScore,
                isPassed = true,
                status = "CORRETO",
                propositionEvaluations = emptyList(),
                biblicalReference = biblicalReference,
                scoringSource = "Rubrica Simbólica"
            )
            return Stage1Output(emptyPlan, emptyList(), emptyList(), emptyList(), nliActive = false)
        }

        val trimmed = studentAnswer.trim()
        if (trimmed.length < 3 || AsagTextUtils.isNonAnswer(trimmed)) {
            val omissions = propositions.map {
                PropositionEvaluation(it, PropositionVerdict.OMISSION, null, 0f, "Resposta ausente ou insuficiente.")
            }
            val zeroPlan = FactualPlan(
                score = 0.0f,
                maxScore = maxScore,
                isPassed = false,
                status = "EM_DESENVOLVIMENTO",
                propositionEvaluations = omissions,
                biblicalReference = biblicalReference,
                scoringSource = if (nliEncoder?.isReady() == true) "Cross-Encoder NLI + Grafo" else "Grafo + Rubrica Simbólica"
            )
            return Stage1Output(zeroPlan, emptyList(), concepts, emptyList(), nliActive = nliEncoder?.isReady() == true)
        }

        // 1) Verificação simbólica de ordem cronológica no Grafo de Conhecimento (SUCEDIDO_POR)
        val orderChecks = LinkedHashMap<String, OrderCheckResult>()
        val orderViolationsByProp = HashMap<String, MutableList<String>>()
        val allOrderViolations = mutableListOf<String>()
        val chronologicalDiagnostics = mutableListOf<String>()
        for (prop in propositions) {
            if (prop.chronologicalOrder.size >= 2) {
                val check = knowledgeGraph.verifyChronologicalOrder(trimmed, prop.chronologicalOrder)
                orderChecks[prop.id] = check
                if (!check.isValid) {
                    orderViolationsByProp.getOrPut(prop.id) { mutableListOf() }.addAll(check.violations)
                    allOrderViolations.addAll(check.violations)
                    chronologicalDiagnostics.add(
                        "Violação cronológica (enumeração sem conectivos): ${check.violations.first()}"
                    )
                }
            }
        }

        // 2) Diagnóstico simbólico base (rápido, detecta negações explícitas e janela W=3)
        val symbolicDiag = symbolicEngine.evaluateDiagnostic(concepts, trimmed, maxScore)
        val symbolicMatchedIds = symbolicDiag.matchedConcepts.map { it.id }.toSet()
        val symbolicNegatedLabels = symbolicDiag.negatedConcepts.toSet()

        // 3) Inferência Neural via Cross-Encoder NLI Bidirecional com Short-Circuit + AlgoV2
        var nliAggResults: List<AggregatedNliResult>? = null
        var nliUsed = false
        var totalOnnxCalls = 0
        val encoder = nliEncoder
        if (encoder != null && encoder.isReady()) {
            nliAggResults = runCatching {
                memoryManager.runWith(ActiveEngine.NLI_ENCODER) {
                    val canonicalizedAnswer = knowledgeGraph.canonicalizeText(trimmed)
                    val clauseUnits = splitIntoClauseUnits(trimmed)
                    val subClauseCount = clauseUnits.count { !it.isFullAnswer }

                    // Pass 1 (Fast Pass): pontuação integral para todas as proposições em lote único
                    val pass1Pairs = propositions.map { prop -> trimmed to prop.statement }
                    val pass1Batch = encoder.scoreBatch(pass1Pairs) ?: return@runWith null
                    totalOnnxCalls += pass1Pairs.size

                    val results = arrayOfNulls<AggregatedNliResult>(propositions.size)
                    val pendingIndices = mutableListOf<Int>()
                    for (idx in propositions.indices) {
                        val prop = propositions[idx]
                        val p1 = pass1Batch[idx]
                        val isStrongEntailment = subClauseCount <= 1 &&
                            p1.entailment >= 0.72f &&
                            p1.contradiction < 0.25f
                        val isClearOmission = p1.entailment <= 0.20f &&
                            p1.contradiction < 0.40f &&
                            !hasTopicOverlap(trimmed, prop) &&
                            !hasTopicOverlap(canonicalizedAnswer, prop) &&
                            prop.alternativeStatements.isEmpty()
                        if (isStrongEntailment || isClearOmission) {
                            results[idx] = AggregatedNliResult(p1, contradictingClauseHasTopicOverlap = false)
                        } else {
                            pendingIndices.add(idx)
                        }
                    }

                    // Pass 2: nível de cláusula + paráfrases apenas para proposições não short-circuitadas
                    val distinctiveTokensByProp = computeDistinctiveTokensByProposition(propositions)
                    if (pendingIndices.isNotEmpty()) {
                        val pass2Pairs = ArrayList<Pair<String, String>>()
                        val pass2Meta = ArrayList<Pair<Int, ClauseUnit>>()
                        for (idx in pendingIndices) {
                            val prop = propositions[idx]
                            for (stmt in prop.allStatements()) {
                                for (unit in clauseUnits) {
                                    if (unit.isFullAnswer && stmt == prop.statement) continue
                                    pass2Pairs.add(unit.text to stmt)
                                    pass2Meta.add(idx to unit)
                                }
                            }
                        }

                        val pass2Batch = if (pass2Pairs.isNotEmpty()) {
                            val batch = encoder.scoreBatch(pass2Pairs) ?: return@runWith null
                            totalOnnxCalls += pass2Pairs.size
                            batch
                        } else {
                            emptyList()
                        }

                        val groupedScores = HashMap<Int, MutableList<ClauseNliScore>>(pendingIndices.size)
                        for (idx in pendingIndices) {
                            groupedScores[idx] = mutableListOf(
                                ClauseNliScore(
                                    clause = trimmed,
                                    probs = pass1Batch[idx],
                                    isFullAnswer = true
                                )
                            )
                        }
                        for (i in pass2Batch.indices) {
                            val (propIdx, unit) = pass2Meta[i]
                            groupedScores[propIdx]?.add(
                                ClauseNliScore(
                                    clause = unit.text,
                                    probs = pass2Batch[i],
                                    isFullAnswer = unit.isFullAnswer
                                )
                            )
                        }
                        for (idx in pendingIndices) {
                            results[idx] = aggregateClauseProbabilities(
                                groupedScores[idx].orEmpty(),
                                propositions[idx],
                                distinctiveTokensByProp[idx]
                            )
                        }

                        // Pass 3 (Tie-Breaker cirúrgico): só roda janelas de 2 frases adjacentes para
                        // proposições que ainda ficaram na zona cinzenta neutra (0.30 <= E < threshold e C < 0.15)
                        val sentenceParts = trimmed
                            .split(PUNCTUATION_CLAUSE_REGEX)
                            .map { it.trim() }
                            .filter { it.length >= 4 }
                        if (sentenceParts.size >= 2) {
                            val grayIndices = pendingIndices.filter { idx ->
                                val res = results[idx]
                                val p = res?.probabilities
                                p != null &&
                                    !res.contradictingClauseHasTopicOverlap &&
                                    p.entailment >= 0.30f &&
                                    p.entailment < entailmentThreshold &&
                                    p.contradiction < 0.15f
                            }
                            if (grayIndices.isNotEmpty()) {
                                val adjWindows = (0 until sentenceParts.size - 1)
                                    .map { i -> "${sentenceParts[i]} ${sentenceParts[i + 1]}" }
                                    .distinct()
                                val pass3Pairs = ArrayList<Pair<String, String>>(grayIndices.size * adjWindows.size)
                                val pass3Meta = ArrayList<Pair<Int, String>>(grayIndices.size * adjWindows.size)
                                for (idx in grayIndices) {
                                    val prop = propositions[idx]
                                    for (win in adjWindows) {
                                        pass3Pairs.add(win to prop.statement)
                                        pass3Meta.add(idx to win)
                                    }
                                }
                                val pass3Batch = encoder.scoreBatch(pass3Pairs)
                                if (pass3Batch != null) {
                                    totalOnnxCalls += pass3Pairs.size
                                    for (i in pass3Batch.indices) {
                                        val (propIdx, winText) = pass3Meta[i]
                                        groupedScores[propIdx]?.add(
                                            ClauseNliScore(
                                                clause = winText,
                                                probs = pass3Batch[i],
                                                isFullAnswer = false
                                            )
                                        )
                                    }
                                    for (idx in grayIndices) {
                                        results[idx] = aggregateClauseProbabilities(
                                            groupedScores[idx].orEmpty(),
                                            propositions[idx],
                                            distinctiveTokensByProp[idx]
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Desambiguação NLI para inversões lexicais com conectivos temporais/contrastivos
                    val ambiguousEntries = orderChecks.entries.filter { it.value.ambiguousInversions.isNotEmpty() }
                    if (ambiguousEntries.isNotEmpty()) {
                        val chronoPairs = ArrayList<Pair<String, String>>()
                        val chronoMeta = ArrayList<Pair<String, ChronologicalInversionCandidate>>()
                        for ((propId, check) in ambiguousEntries) {
                            for (candidate in check.ambiguousInversions) {
                                chronoPairs.add(
                                    trimmed to "Segundo o texto, ${candidate.expectedFirstLabel} veio antes de ${candidate.expectedSecondLabel}."
                                )
                                chronoMeta.add(propId to candidate)
                            }
                        }
                        val chronoBatch = encoder.scoreBatch(chronoPairs)
                        if (chronoBatch != null) {
                            totalOnnxCalls += chronoPairs.size
                            val validatedPairs = mutableListOf<String>()
                            for (i in chronoBatch.indices) {
                                val (propId, candidate) = chronoMeta[i]
                                val probs = chronoBatch[i]
                                if (probs.contradiction >= contradictionThreshold &&
                                    probs.contradiction > probs.entailment
                                ) {
                                    orderViolationsByProp.getOrPut(propId) { mutableListOf() }.add(candidate.defaultMessage)
                                    allOrderViolations.add(candidate.defaultMessage)
                                    chronologicalDiagnostics.add(
                                        "Contradição cronológica confirmada pelo NLI: ${candidate.defaultMessage}"
                                    )
                                } else {
                                    validatedPairs.add("${candidate.expectedFirstLabel}→${candidate.expectedSecondLabel}")
                                }
                            }
                            if (validatedPairs.isNotEmpty()) {
                                chronologicalDiagnostics.add(
                                    "Ordem validada pelo NLI (conectivos temporais corretos: ${validatedPairs.distinct().joinToString(", ")})"
                                )
                            }
                        } else {
                            chronologicalDiagnostics.add(
                                "Conectivos temporais detectados; falha no NLI impediu falsa penalidade por indexOf."
                            )
                        }
                    }

                    results.map { it!! }
                }
            }.getOrNull()
            if (nliAggResults != null && nliAggResults.size == propositions.size) {
                nliUsed = true
            }
        }

        if (!nliUsed) {
            val ambiguousCandidates = orderChecks.values.flatMap { it.ambiguousInversions }
            if (ambiguousCandidates.isNotEmpty() && chronologicalDiagnostics.isEmpty()) {
                val pairSummary = ambiguousCandidates
                    .map { "${it.expectedFirstLabel}→${it.expectedSecondLabel}" }
                    .distinct()
                    .joinToString(", ")
                chronologicalDiagnostics.add(
                    "Conectivos temporais detectados ($pairSummary): penalidade posicional por indexOf evitada sem NLI."
                )
            }
        }

        // 4) Fusão Neuro-Simbólica + Fórmula Determinística de Nota (0.0 .. 10.0)
        val evaluations = mutableListOf<PropositionEvaluation>()
        val matchedConcepts = mutableListOf<TheologicalConcept>()
        val missingConcepts = mutableListOf<TheologicalConcept>()
        val negatedLabels = mutableListOf<String>()
        var rawScore = 0.0f

        for (idx in propositions.indices) {
            val prop = propositions[idx]
            val concept = concepts[idx]
            val aggResult = if (nliUsed) nliAggResults!![idx] else null
            val probs = aggResult?.probabilities
            val propOrderErrors = orderViolationsByProp[prop.id].orEmpty()
            val explicitRubricNeg = matchesExplicitNegations(concept, trimmed)
            val w3SymbolicNeg = (concept.label in symbolicNegatedLabels) && !explicitRubricNeg
            val propHasCanonicalNeg = propositionHasNegationMarker(concept, prop)
            val nliStrongEntailment = probs != null &&
                probs.entailment >= entailmentThreshold &&
                probs.entailment > probs.contradiction &&
                probs.contradiction < DEFAULT_CONTRADICTION_VETO
            val effectiveSymbolicNeg = explicitRubricNeg || (!nliUsed && w3SymbolicNeg && !propHasCanonicalNeg && !nliStrongEntailment)

            val evaluation = when {
                propOrderErrors.isNotEmpty() -> {
                    val delta = -contradictionPenaltyFactor * prop.weight
                    rawScore += delta
                    negatedLabels.add("${concept.label} (ordem cronológica invertida)")
                    missingConcepts.add(concept)
                    PropositionEvaluation(
                        proposition = prop,
                        verdict = PropositionVerdict.CONTRADICTION,
                        probabilities = probs,
                        scoreDelta = delta,
                        reason = propOrderErrors.first()
                    )
                }

                effectiveSymbolicNeg -> {
                    val delta = -contradictionPenaltyFactor * prop.weight
                    rawScore += delta
                    negatedLabels.add(concept.label)
                    missingConcepts.add(concept)
                    PropositionEvaluation(
                        proposition = prop,
                        verdict = PropositionVerdict.CONTRADICTION,
                        probabilities = probs,
                        scoreDelta = delta,
                        reason = "Negação ou contradição textual explícita."
                    )
                }

                probs != null -> {
                    when {
                        probs.contradiction >= DEFAULT_CONTRADICTION_VETO &&
                            probs.contradiction > probs.entailment &&
                            aggResult.contradictingClauseHasTopicOverlap -> {
                            val delta = -contradictionPenaltyFactor * prop.weight
                            rawScore += delta
                            negatedLabels.add(concept.label)
                            missingConcepts.add(concept)
                            PropositionEvaluation(
                                proposition = prop,
                                verdict = PropositionVerdict.CONTRADICTION,
                                probabilities = probs,
                                scoreDelta = delta,
                                reason = "Contradição semântica detectada pelo Cross-Encoder NLI.",
                                awardedWeight = 0f,
                                creditRatio = 0f
                            )
                        }

                        probs.entailment >= entailmentThreshold &&
                            probs.entailment > probs.contradiction &&
                            probs.contradiction < DEFAULT_CONTRADICTION_VETO -> {
                            rawScore += prop.weight
                            matchedConcepts.add(concept)
                            PropositionEvaluation(
                                proposition = prop,
                                verdict = PropositionVerdict.ENTAILMENT,
                                probabilities = probs,
                                scoreDelta = prop.weight,
                                reason = "Implicação validada pelo Cross-Encoder NLI.",
                                awardedWeight = prop.weight,
                                creditRatio = 1.0f
                            )
                        }

                        else -> {
                            missingConcepts.add(concept)
                            PropositionEvaluation(
                                proposition = prop,
                                verdict = PropositionVerdict.OMISSION,
                                probabilities = probs,
                                scoreDelta = 0f,
                                reason = "Proposição não evidenciada na resposta.",
                                awardedWeight = 0f,
                                creditRatio = 0f
                            )
                        }
                    }
                }

                concept.id in symbolicMatchedIds -> {
                    rawScore += prop.weight
                    matchedConcepts.add(concept)
                    PropositionEvaluation(
                        proposition = prop,
                        verdict = PropositionVerdict.ENTAILMENT,
                        probabilities = null,
                        scoreDelta = prop.weight,
                        reason = "Conceito identificado pela rubrica simbólica."
                    )
                }

                else -> {
                    missingConcepts.add(concept)
                    PropositionEvaluation(
                        proposition = prop,
                        verdict = PropositionVerdict.OMISSION,
                        probabilities = null,
                        scoreDelta = 0f,
                        reason = "Conceito ausente na resposta."
                    )
                }
            }
            evaluations.add(evaluation)
        }

        val finalScore = (round(rawScore.coerceIn(0.0f, maxScore) * 10.0f) / 10.0f)
        val isPassed = finalScore >= 6.0f && allOrderViolations.isEmpty()
        val status = when {
            finalScore >= 9.0f && allOrderViolations.isEmpty() -> "CORRETO"
            isPassed -> "PARCIALMENTE_CORRETO"
            else -> "EM_DESENVOLVIMENTO"
        }

        val scopeNodeIds = knowledgeGraph.resolveScopeNodeIds(
            biblicalReference = biblicalReference,
            chronologicalNodeNames = propositions.flatMap { it.chronologicalOrder },
            rubricTexts = propositions.map { it.statement }
        )
        val graphQuery = knowledgeGraph.queryRelationalContext(
            text = trimmed,
            allowedNodeIds = scopeNodeIds.takeIf { it.isNotEmpty() }
        )
        val scoringSource = if (nliUsed) {
            "${nliEncoder?.engineName ?: "Cross-Encoder NLI"} + Grafo"
        } else {
            "Grafo + Rubrica Simbólica"
        }
        val chronologicalDiagnostic = chronologicalDiagnostics
            .distinct()
            .takeIf { it.isNotEmpty() }
            ?.joinToString(" | ")
            ?: orderChecks.values
                .firstOrNull { it.matchedEntitiesInOrder.size >= 2 }
                ?.let { "Ordem cronológica validada no grafo (${it.matchedEntitiesInOrder.joinToString("→")})." }

        val plan = FactualPlan(
            score = finalScore,
            maxScore = maxScore,
            isPassed = isPassed,
            status = status,
            propositionEvaluations = evaluations,
            orderViolations = allOrderViolations.distinct(),
            graphBridges = graphQuery.bridges,
            biblicalReference = biblicalReference.ifBlank { graphQuery.references.firstOrNull().orEmpty() },
            scoringSource = scoringSource,
            subgraphEdges = graphQuery.subgraphEdges,
            chronologicalDiagnostic = chronologicalDiagnostic,
            onnxCallCount = totalOnnxCalls,
            pprTopNodes = graphQuery.topRankedNodes.map { it.first.name to it.second },
            topologicalNegativeProof = graphQuery.topologicalNegativeProof
        )

        return Stage1Output(
            factualPlan = plan,
            matchedConcepts = matchedConcepts,
            missingConcepts = missingConcepts,
            negatedLabels = negatedLabels.distinct(),
            nliActive = nliUsed
        )
    }

    internal fun aggregateClauseProbabilities(
        clauseScores: List<ClauseNliScore>,
        prop: AtomicProposition,
        distinctiveTokens: Set<String> = emptySet()
    ): AggregatedNliResult {
        if (clauseScores.isEmpty()) {
            return AggregatedNliResult(NliProbabilities(0f, 1f, 0f), contradictingClauseHasTopicOverlap = false)
        }
        val subClauses = clauseScores.filter { !it.isFullAnswer }
        val isSingleClause = subClauses.asSequence()
            .map { it.clause }
            .distinct()
            .count() <= 1
        val fullScore = clauseScores.firstOrNull { it.isFullAnswer }
        val bestAnyEntail = clauseScores.maxBy { it.probs.entailment }
        val bestSubEntail = subClauses.maxByOrNull { it.probs.entailment }

        // Guardião de consistência global: se a resposta completa já implica fortemente a proposição
        // com contradição global quase nula (< 0.25), uma sub-cláusula isolada (ex.: anáfora sem
        // sujeito após ';') não pode reverter essa implicação em falsa contradição.
        val hasHolisticEntailment = fullScore != null &&
            fullScore.probs.entailment >= entailmentThreshold &&
            fullScore.probs.entailment > fullScore.probs.contradiction &&
            fullScore.probs.contradiction < 0.25f

        val chosenEntail = if (!isSingleClause && bestSubEntail != null &&
            bestSubEntail.probs.entailment >= entailmentThreshold &&
            bestSubEntail.probs.entailment > bestSubEntail.probs.contradiction &&
            bestSubEntail.probs.contradiction < DEFAULT_CONTRADICTION_VETO
        ) {
            bestSubEntail
        } else if (hasHolisticEntailment && bestAnyEntail.probs.contradiction >= DEFAULT_CONTRADICTION_VETO) {
            fullScore!!
        } else {
            bestAnyEntail
        }

        if (hasHolisticEntailment) {
            return AggregatedNliResult(chosenEntail.probs, contradictingClauseHasTopicOverlap = false)
        }

        val eligibleContra = clauseScores.filter { score ->
            (!score.isFullAnswer || isSingleClause) &&
                (hasContradictionTopicOverlap(score.clause, prop, distinctiveTokens) ||
                    hasContradictionTopicOverlap(knowledgeGraph.canonicalizeText(score.clause), prop, distinctiveTokens))
        }
        val strongestEligibleContra = eligibleContra.maxByOrNull { it.probs.contradiction }

        val entailRefScore = if (!isSingleClause && bestSubEntail != null) {
            bestSubEntail.probs.entailment
        } else {
            bestAnyEntail.probs.entailment
        }

        if (strongestEligibleContra != null &&
            strongestEligibleContra.probs.contradiction >= DEFAULT_CONTRADICTION_VETO &&
            strongestEligibleContra.probs.contradiction > entailRefScore
        ) {
            return AggregatedNliResult(strongestEligibleContra.probs, contradictingClauseHasTopicOverlap = true)
        }

        return if (chosenEntail.probs.entailment >= entailmentThreshold &&
            chosenEntail.probs.entailment > chosenEntail.probs.contradiction &&
            chosenEntail.probs.contradiction < DEFAULT_CONTRADICTION_VETO
        ) {
            AggregatedNliResult(chosenEntail.probs, contradictingClauseHasTopicOverlap = false)
        } else if (strongestEligibleContra != null &&
            strongestEligibleContra.probs.contradiction >= DEFAULT_CONTRADICTION_VETO &&
            strongestEligibleContra.probs.contradiction > chosenEntail.probs.entailment
        ) {
            AggregatedNliResult(strongestEligibleContra.probs, contradictingClauseHasTopicOverlap = true)
        } else {
            AggregatedNliResult(chosenEntail.probs, contradictingClauseHasTopicOverlap = false)
        }
    }

    private fun normalizePropositions(
        concepts: List<TheologicalConcept>,
        maxScore: Float
    ): List<AtomicProposition> {
        val totalWeight = concepts.sumOf { it.weight.toDouble() }.toFloat().coerceAtLeast(0.0001f)
        return concepts.map { c ->
            val scaledWeight = (c.weight / totalWeight) * maxScore
            c.toAtomicProposition(normalizedWeight = scaledWeight)
        }
    }
}
