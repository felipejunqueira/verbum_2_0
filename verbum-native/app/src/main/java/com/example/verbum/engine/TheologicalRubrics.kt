package com.example.verbum.engine

import com.example.verbum.domain.ActiveDomainPack
import com.example.verbum.domain.SemeadorDomainPack
import com.example.verbum.domain.TheologicalRubric
import com.example.verbum.model.TheologicalConcept

/**
 * Fachada agnóstica de Rubricas que delega ao [ActiveDomainPack.current].
 *
 * Mantém a assinatura pública esperada pelos motores [VerbumEvaluationPipeline] e
 * [HybridAiEngine], permitindo trocar todo o domínio em uma única atribuição.
 */
object TheologicalRubrics {

    val MATEUS_13_SEMEADOR: List<TheologicalConcept>
        get() = ActiveDomainPack.current.getRubric(SemeadorDomainPack.RUBRIC_ID)
            ?: SemeadorDomainPack.MATEUS_13_SEMEADOR

    fun allRubrics(): List<TheologicalRubric> = ActiveDomainPack.current.allRubrics()

    fun getRubricForQuestion(questionId: String): List<TheologicalConcept> =
        ActiveDomainPack.current.getRubricForQuestion(questionId)?.concepts
            ?: ActiveDomainPack.current.allRubrics().firstOrNull()?.concepts
            ?: emptyList()

    fun getRubric(id: String): List<TheologicalConcept> =
        ActiveDomainPack.current.getRubric(id)
            ?: ActiveDomainPack.current.allRubrics().firstOrNull()?.concepts
            ?: emptyList()
}
