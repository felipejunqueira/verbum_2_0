// Motor Oficial do BioBlocks: Pipeline Híbrido (Embeddings Multilíngues + Matemática Pura Simbólica)
// Executa o Estágio 1: Extração vetorial semântica via nomic-embed-text/MiniLM com fusão por casamento direto de termos

const OLLAMA_HOST = "http://localhost:11434";
const EMBED_MODEL = "nomic-embed-text"; // Modelo multilíngue de alta precisão semântica (substitui all-minilm inglês)
const SIMILARITY_THRESHOLD = 0.52;     // Limiar calibrado para embeddings em português

// Cache em memória para não recomputar embeddings das rubricas repetidamente
const embeddingCache = new Map();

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
 * Calcula a Similaridade de Cosseno entre dois vetores densos:
 * cos_sim = (A . B) / (||A|| * ||B||)
 */
function cosineSimilarity(vecA, vecB) {
    if (!vecA || !vecB || vecA.length !== vecB.length) return 0.0;
    let dot = 0.0;
    let normA = 0.0;
    let normB = 0.0;
    for (let i = 0; i < vecA.length; i++) {
        dot += vecA[i] * vecB[i];
        normA += vecA[i] * vecA[i];
        normB += vecB[i] * vecB[i];
    }
    const denom = Math.sqrt(normA) * Math.sqrt(normB);
    return denom > 0 ? (dot / denom) : 0.0;
}

/**
 * Obtém o vetor de embedding denso via Ollama (nomic-embed-text)
 */
async function getDenseEmbedding(text) {
    const clean = text.trim();
    if (embeddingCache.has(clean)) {
        return embeddingCache.get(clean);
    }

    try {
        const response = await fetch(`${OLLAMA_HOST}/api/embeddings`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                model: EMBED_MODEL,
                prompt: clean
            })
        });

        if (response.ok) {
            const data = await response.json();
            const vec = data.embedding;
            embeddingCache.set(clean, vec);
            return vec;
        }
    } catch (e) {
        console.warn("Falha ao obter embedding via Ollama:", e);
    }
    return null;
}

/**
 * Avalia a resposta do aluno utilizando a arquitetura híbrida oficial do BioBlocks:
 * Semântica Densa (Embeddings) + Matemática Pura (Casamento Léxico e Raiz de Termos).
 * @param {string} studentAnswer Resposta do aluno
 * @param {object} rubric Rubrica da questão
 */
export async function evaluateWithMiniLM(studentAnswer, rubric) {
    const norm = normalizeText(studentAnswer);
    const words = norm.split(/\s+/).filter(w => w.length > 0);
    const maxScore = rubric.maxScore || 10.0;

    // 1. Detecção de Não-Resposta ("não sei", vazio ou evasivo)
    const nonAnswers = ["nao sei", "nao me lembro", "nao faco ideia", "sei la", "nao lembro", "sem resposta", "nada"];
    const isNonAnswer = nonAnswers.some(na => norm === na || norm.startsWith(na)) || norm.length < 4;

    if (isNonAnswer) {
        return {
            motor: "Matriz Híbrida BioBlocks (Embeddings + Simbólico)",
            score: 0.0,
            maxScore: maxScore,
            isCorrect: false,
            reqHits: [],
            missHits: ["O aluno declarou explicitamente que não sabe a resposta ou enviou texto vazio."]
        };
    }

    // 2. Extrai vetor denso da resposta do aluno com modelo multilíngue
    const studentVec = await getDenseEmbedding(studentAnswer);

    let reqHits = [];
    let missHits = [];
    let totalReqWeight = 0;
    let earnedWeight = 0;

    for (const req of (rubric.requiredConcepts || [])) {
        const weight = req.weight || 5.0;
        totalReqWeight += weight;

        let maxSim = 0.0;

        // A. Avaliação Semântica (Cosseno via Vetores Densos)
        if (studentVec) {
            for (const ex of (req.examples || [])) {
                const exVec = await getDenseEmbedding(ex);
                if (exVec) {
                    const sim = cosineSimilarity(studentVec, exVec);
                    if (sim > maxSim) maxSim = sim;
                }
            }
        }

        // B. Avaliação Simbólica / Léxica (Matemática Pura - Substring e Radicais sem Stopwords)
        const STOPWORDS = new Set(["de", "do", "da", "dos", "das", "em", "no", "na", "nos", "nas", "para", "por", "com", "sem", "que", "uma", "uns", "umas", "seu", "sua", "seus", "suas", "pelo", "pela", "pelos", "pelas", "entre", "este", "esta"]);
        
        const hasKeywordMatch = (req.examples || []).some(ex => {
            const exNorm = normalizeText(ex);
            // Correspondência exata da expressão completa
            if (exNorm.length > 5 && norm.includes(exNorm)) return true;
            // Correspondência de radicais de palavras substantivas (ignorando stopwords)
            const exWords = exNorm.split(/\s+/).filter(w => w.length >= 4 && !STOPWORDS.has(w));
            return exWords.some(w => {
                const stem = w.substring(0, Math.min(w.length, 5));
                return words.some(sw => !STOPWORDS.has(sw) && (sw.startsWith(stem) || sw.includes(stem)));
            });
        });

        // Critério BioBlocks de Ativação Híbrida:
        // 1. Alta confiança semântica pura (>= 0.72) OU
        // 2. Confiança semântica moderada (>= 0.55) COM presença comprovada de termos do conceito OU
        // 3. Correspondência léxica direta de palavras-chave
        const isHighSemanticConfidence = studentVec && maxSim >= 0.72;
        const isModerateSemanticWithTerms = studentVec && maxSim >= 0.55 && hasKeywordMatch;
        const isDirectLexicalMatch = hasKeywordMatch;

        const conceptPassed = isHighSemanticConfidence || isModerateSemanticWithTerms || isDirectLexicalMatch;

        if (conceptPassed) {
            earnedWeight += weight;
            let detalhe = "";
            if (studentVec && hasKeywordMatch) {
                detalhe = ` (Semântica: ${Math.round(maxSim * 100)}% + Termo Direto)`;
            } else if (studentVec) {
                detalhe = ` (Similaridade Semântica: ${Math.round(maxSim * 100)}%)`;
            } else {
                detalhe = ` (Correspondência Direta de Conceito)`;
            }
            reqHits.push(req.description + detalhe);
        } else {
            missHits.push("Faltou abordar: " + req.description);
        }
    }

    const calculatedScore = totalReqWeight > 0 ? (earnedWeight / totalReqWeight) * maxScore : 0.0;
    const finalScore = Math.round(calculatedScore * 10) / 10;

    return {
        motor: studentVec ? "Matriz Híbrida BioBlocks (Embeddings Multilíngues + Simbólico)" : "Matemática Pura Simbólica (C#)",
        score: finalScore,
        maxScore: maxScore,
        isCorrect: finalScore >= 5.0,
        reqHits: reqHits,
        missHits: missHits
    };
}

// Expõe globalmente
window.evaluateBioBlocksRubric = evaluateWithMiniLM;
window.evaluateSymbolic = evaluateWithMiniLM;
