// Motor de Matemática Pura (Regras Simbólicas e Correspondência)
// Substitui a dependência pesada do MiniLM por uma lógica de CPU ultra-rápida nativa.

function normalizeText(text) {
    if (!text) return "";
    return text
        .toLowerCase()
        .normalize("NFD")
        .replace(/[\u0300-\u036f]/g, "") // Remove acentos
        .replace(/[^\w\s]/gi, ' ')       // Remove pontuação
        .trim();
}

/**
 * Avalia a resposta do aluno com base em uma rubrica simbólica.
 * @param {string} studentAnswer Resposta do aluno
 * @param {object} rubric Objeto da rubrica com requiredConcepts
 * @returns {object} { score: number, isCorrect: boolean, feedback: string }
 */
export async function evaluateSymbolic(studentAnswer, rubric) {
    const normalizedAnswer = normalizeText(studentAnswer);
    let score = 0;
    
    if (!rubric.requiredConcepts || rubric.requiredConcepts.length === 0) {
        throw new Error("Rubrica inválida: faltam requiredConcepts.");
    }

    let conceptsFound = 0;
    const totalConcepts = rubric.requiredConcepts.length;

    rubric.requiredConcepts.forEach(concept => {
        const normalizedConcept = normalizeText(concept);
        if (normalizedAnswer.includes(normalizedConcept)) {
            conceptsFound++;
        }
    });

    score = conceptsFound / totalConcepts;

    return {
        score: score,
        isCorrect: score >= 0.5, // Pelo menos 50% dos conceitos necessários encontrados
        conceptsFound: conceptsFound,
        totalConcepts: totalConcepts
    };
}

// Expõe globalmente
window.evaluateSymbolic = evaluateSymbolic;
