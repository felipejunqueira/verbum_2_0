package com.example.verbum.engine

import com.example.verbum.model.NliProbabilities
import java.io.Closeable

/**
 * Contrato do Cross-Encoder NLI Bidirecional (ex.: MiniLMv2-L6 ou mDeBERTa-v3 em ONNX INT8).
 * Avalia pares (Premissa = Resposta do Aluno, Hipótese = Proposição Atômica)
 * e também verifica rascunhos no Best-of-N (Test-Time Compute).
 */
interface NliCrossEncoder : Closeable {
    val engineName: String

    fun isReady(): Boolean

    fun scorePair(premise: String, hypothesis: String): NliProbabilities?

    fun scoreBatch(pairs: List<Pair<String, String>>): List<NliProbabilities>? {
        val out = ArrayList<NliProbabilities>(pairs.size)
        for ((p, h) in pairs) {
            val prob = scorePair(p, h) ?: return null
            out.add(prob)
        }
        return out
    }

    /**
     * Calcula o risco de contradição/alucinação de um rascunho de micro-feedback
     * contra a premissa factual do [FactualPlan] (usado no Best-of-N).
     */
    fun contradictionRisk(factualPremise: String, candidateDraft: String): Float {
        val probs = scorePair(factualPremise, candidateDraft) ?: return 0.5f
        return probs.contradiction
    }
}
