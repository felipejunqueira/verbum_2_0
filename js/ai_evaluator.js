// Orbis-4 Evaluation Pipeline (Verbum 2.0)
// Estágio 1: Motor Científico ASAG Determinístico (0 MB, <1 ms, imune a Prompt Injection)
// Estágio 2: Micro-Feedback via Ollama Local (Gemma 3 / Qwen 2.5) + Orbis4OutputGuard

export const OLLAMA_HOST = "http://localhost:11434";
export const DEFAULT_OLLAMA_MODEL = "gemma3-1b-it";
export const SUPPORTED_MODELS = ["gemma3-1b-it", "gemma3:270m", "qwen2.5:1.5b"];

const FUZZY_THRESHOLD = 0.80;
const MIN_FUZZY_LEN = 6;
const MIN_STEM_LEN = 5;
const NEGATION_WINDOW_SIZE = 3;

const NEGATION_TOKENS = new Set("nao nunca jamais sem nem tampouco nada".split(" "));
const NEXT_TOKEN_NEGATIONS = new Set(["nao", "nunca", "jamais"]);
const NEGATION_PHRASES = ["de forma alguma", "de modo algum", "falso que", "nada de", "sem qualquer", "nao era", "nao foi", "nao sao", "nao foram"];
const NON_ANSWERS = ["nao sei", "nao me lembro", "nao faco ideia", "sei la", "nao lembro", "sem resposta", "nada", "nao estudei", "desconheco"];
const COLLISION_WORDS = new Set("outro outra outros outras morta morto mortas mortos corta corto parte partes ponto pontos forma formas foram porto porta portas conto conta certo certa tempo tudo nada algo muito muita pouco pouca novo nova grande maior menor melhor pior".split(" "));
const PORTUGUESE_SUFFIXES = "amento imento idades idade istas ista acoes acao icoes icao mente ados adas ado ada idos idas ido ida icos icas ico ica osos osas oso osa eiros eiras eiro eira avam avas ava eram eras era iram iras ira ores oras or ezas eza es os as o a s".split(" ");
const BANNED_DRIFT_STRINGS = [
    "saude publica", "peca de ouro", "descida dos anjos", "citrato", "ciclo de krebs",
    "mitocondria", "lipidio", "agua e polar", "glicose", "john bradwell", "bradwell", "<start_of_turn>", "<end_of_turn>"
];

export function normalizeText(text) {
    if (!text || typeof text !== "string") return "";
    return text.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "")
        .replace(/[^a-z0-9\s]/g, " ").replace(/\s+/g, " ").trim();
}

export function splitIntoSentences(text) {
    return (!text || typeof text !== "string" || !text.trim())
        ? []
        : text.split(/[.?!;\n]+/).map(s => s.trim()).filter(Boolean);
}

export function levenshteinDistance(s1, s2) {
    if (s1 === s2) return 0;
    if (!s1.length) return s2.length;
    if (!s2.length) return s1.length;
    let prev = Array.from({ length: s2.length + 1 }, (_, i) => i), curr = new Array(s2.length + 1);
    for (let i = 0; i < s1.length; i++) {
        curr[0] = i + 1;
        for (let j = 0; j < s2.length; j++) {
            curr[j + 1] = Math.min(curr[j] + 1, prev[j + 1] + 1, prev[j] + (s1[i] === s2[j] ? 0 : 1));
        }
        [prev, curr] = [curr, prev];
    }
    return prev[s2.length];
}

export function levenshteinSimilarity(s1, s2) {
    if (s1 === s2) return 1.0;
    const maxLen = Math.max(s1.length, s2.length);
    return maxLen === 0 ? 1.0 : (maxLen - levenshteinDistance(s1, s2)) / maxLen;
}

export function extractPortugueseStem(word) {
    if (!word || COLLISION_WORDS.has(word)) return word;
    const match = PORTUGUESE_SUFFIXES.find(sf => word.endsWith(sf) && (word.length - sf.length) >= MIN_STEM_LEN);
    return match ? word.slice(0, word.length - match.length) : word;
}

export function isWordMatch(token, target) {
    if (!token || !target) return false;
    if (token === target) return true;
    if (COLLISION_WORDS.has(token) || COLLISION_WORDS.has(target)) return false;

    const minLen = Math.min(token.length, target.length);
    if (minLen >= 4 && (token === `${target}s` || target === `${token}s`)) return true;

    const stem1 = extractPortugueseStem(token), stem2 = extractPortugueseStem(target);
    if (stem1.length >= MIN_STEM_LEN && stem2.length >= MIN_STEM_LEN && stem1 === stem2) return true;

    return minLen >= MIN_FUZZY_LEN && levenshteinSimilarity(token, target) >= FUZZY_THRESHOLD;
}

function isSliceMatch(slice, targetTokens) {
    if (slice.length !== targetTokens.length) return false;
    if (slice.every((tok, idx) => isWordMatch(tok, targetTokens[idx]))) return true;
    if (targetTokens.length === 1) return false;
    const sliceStr = slice.join(" "), targetStr = targetTokens.join(" ");
    return Math.min(sliceStr.length, targetStr.length) >= 10 && levenshteinSimilarity(sliceStr, targetStr) >= 0.85;
}

export function checkNegationWindow(tokens, startIndex, endIndex) {
    const prevTokens = tokens.slice(Math.max(0, startIndex - NEGATION_WINDOW_SIZE), startIndex);
    if (prevTokens.some(tok => NEGATION_TOKENS.has(tok))) return true;
    const prevText = prevTokens.join(" ");
    if (NEGATION_PHRASES.some(p => new RegExp(`(?:^|\\s)${p}(?:$|\\s)`).test(prevText))) return true;
    return endIndex < tokens.length && NEXT_TOKEN_NEGATIONS.has(tokens[endIndex]);
}

function evaluateSentenceForConcept(sentence, validTerms) {
    let matched = false;
    for (const term of validTerms) {
        const termTokens = term.split(" ").filter(Boolean);
        const m = termTokens.length;
        if (!m) continue;
        for (let i = 0; i <= sentence.tokens.length - m; i++) {
            const slice = sentence.tokens.slice(i, i + m);
            if (isSliceMatch(slice, termTokens)) {
                if (checkNegationWindow(sentence.tokens, i, i + m)) {
                    return { hit: true, negated: true, reason: `Negação próxima a '${slice.join(" ")}'` };
                }
                matched = true;
            }
        }
    }
    return { hit: matched, negated: false, reason: "" };
}

function buildPedagogicalFallback(status, matchedLabels, missingLabels, negatedLabels) {
    const negNote = negatedLabels.length ? `Atenção à negação em: ${negatedLabels.join(", ").toLowerCase()}. ` : "";
    if (status === "CORRETO") {
        const detail = matchedLabels.length ? `Você dominou ${matchedLabels.slice(0, 2).join(" e ").toLowerCase()}.` : "Sua resposta atendeu integralmente à rubrica.";
        return `Excelente resposta! 📖 ${detail} Continue firme no estudo bíblico!`;
    }
    if (status === "PARCIALMENTE_CORRETO") {
        const hit = matchedLabels[0] ? `Você acertou ${matchedLabels[0].toLowerCase()}. ` : "";
        const miss = missingLabels[0] ? `Para gabaritar, inclua também ${missingLabels[0].toLowerCase()}. ` : "";
        return `Muito bem! 💡 ${hit}${miss}${negNote}Você atingiu a nota de aprovação!`.trim();
    }
    const hint = missingLabels.length ? `Focalize os pontos essenciais: ${missingLabels.slice(0, 2).join(" e ").toLowerCase()}.` : "Releia o texto bíblico com atenção.";
    if (matchedLabels.length) return `Bom início! Você identificou ${matchedLabels[0].toLowerCase()}. ${negNote}${hint} Tente novamente!`;
    return `Não desanime! ${negNote}${hint} Revise a passagem bíblica e tente outra vez!`;
}

function evaluateConcept(req, sentences) {
    const label = req.label || req.description;
    for (const neg of (req.negations || []).map(normalizeText).filter(Boolean)) {
        const rx = new RegExp(`(?:^|\\s)${neg.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}(?:$|\\s)`);
        if (sentences.some(s => rx.test(s.normalized))) {
            return { label, matched: false, negated: true, reason: `Negação explícita: '${neg}'` };
        }
    }
    const validTerms = [...(req.keywords || []), ...(req.synonyms || []), ...(req.examples || [])].map(normalizeText).filter(Boolean);
    let hit = false;
    for (const s of sentences) {
        const res = evaluateSentenceForConcept(s, validTerms);
        if (res.negated) return { label, matched: false, negated: true, reason: res.reason };
        if (res.hit) hit = true;
    }
    return { label, matched: hit, negated: false, reason: "" };
}

export async function evaluateWithASAG(studentAnswer, rubric) {
    const concepts = rubric?.requiredConcepts || [], maxScore = rubric?.maxScore || 10.0;
    const norm = normalizeText(studentAnswer);
    const isNonAnswer = norm.length < 4 || NON_ANSWERS.some(na => norm === na || norm.startsWith(`${na} `));
    const rawSentences = isNonAnswer ? [] : splitIntoSentences(studentAnswer);

    if (!rawSentences.length) {
        const allLabels = concepts.map(c => c.label || c.description);
        return {
            motor: "Orbis-4 ASAG Determinístico (0 MB)", score: 0.0, maxScore, isPassed: false, isCorrect: false,
            statusAvaliacao: "EM_DESENVOLVIMENTO", reqHits: [], missHits: ["Resposta vazia ou declaração de desconhecimento."],
            matchedConcepts: [], missingConcepts: allLabels, negatedConcepts: [], detectedMisconceptions: [],
            pedagogicalTemplateFallback: buildPedagogicalFallback("EM_DESENVOLVIMENTO", [], allLabels, [])
        };
    }

    const sentences = rawSentences.map(raw => { const normalized = normalizeText(raw); return { raw, normalized, tokens: normalized.split(" ").filter(Boolean) }; });
    const reqHits = [], missHits = [], matchedLabels = [], missingLabels = [], negatedConcepts = [], misconceptions = [];
    let totalWeight = 0, earnedWeight = 0;

    for (const req of concepts) {
        const weight = req.weight || 5.0;
        totalWeight += weight;
        const ev = evaluateConcept(req, sentences);
        if (ev.negated) {
            negatedConcepts.push(ev.label); misconceptions.push(`Equívoco em '${ev.label}': ${ev.reason}`);
            missHits.push(`Equívoco detectado: ${req.description} (${ev.reason})`); missingLabels.push(ev.label);
        } else if (ev.matched) {
            earnedWeight += weight; reqHits.push(`${req.description} (ASAG Léxico-Morfológico)`); matchedLabels.push(ev.label);
        } else {
            missHits.push(`Faltou abordar: ${req.description}`); missingLabels.push(ev.label);
        }
    }

    const finalScore = Math.max(0.0, Math.min(maxScore, Math.round((totalWeight > 0 ? (earnedWeight / totalWeight) * maxScore : 0) * 10) / 10));
    const isPassed = finalScore >= 6.0, status = finalScore >= 9.0 ? "CORRETO" : (isPassed ? "PARCIALMENTE_CORRETO" : "EM_DESENVOLVIMENTO");
    return {
        motor: "Orbis-4 ASAG Determinístico (0 MB)", score: finalScore, maxScore, isPassed, isCorrect: isPassed,
        statusAvaliacao: status, reqHits, missHits, matchedConcepts: matchedLabels, missingConcepts: missingLabels,
        negatedConcepts, detectedMisconceptions: misconceptions,
        pedagogicalTemplateFallback: buildPedagogicalFallback(status, matchedLabels, missingLabels, negatedConcepts)
    };
}

export function cleanModelOutput(raw) {
    if (!raw || typeof raw !== "string") return "";
    return raw.replace(/<think>[\s\S]*?<\/think>/gi, "").replace(/<start_of_turn>model\s*/gi, "").replace(/<end_of_turn>/gi, "").trim();
}

function checkCommonGuards(norm) {
    for (const b of BANNED_DRIFT_STRINGS) {
        if (norm.includes(normalizeText(b))) return `banned_drift:${b}`;
    }
    if (/\b(voce me ajude|me ajude a|sou o aluno|como uma ia|como modelo de linguagem)\b/.test(norm)) {
        return "role_inversion";
    }
    return null;
}

export const Orbis4OutputGuard = {
    guardFeedback(rawText, diag) {
        const cleaned = cleanModelOutput(rawText), norm = normalizeText(cleaned);
        const fallback = diag?.pedagogicalTemplateFallback || "Revise o tema bíblico com atenção e tente novamente!";
        if (cleaned.length < 25 || /^(ok|entendi|certo|compreendi|sim|claro)(\s+(entendi|certo|ok))?$/.test(norm)) {
            return { passed: false, reason: "empty_or_boilerplate", text: fallback };
        }
        const commonErr = checkCommonGuards(norm);
        if (commonErr) return { passed: false, reason: commonErr, text: fallback };

        const score = typeof diag?.score === "number" ? diag.score : 0.0;
        const scoreMatch = cleaned.toLowerCase().match(/\bnota\s+(\d+(?:[.,]\d+)?)\b|(\d+(?:[.,]\d+)?)\s*\/\s*10\b/);
        if (scoreMatch) {
            const mentioned = parseFloat((scoreMatch[1] || scoreMatch[2]).replace(",", "."));
            if (!Number.isNaN(mentioned) && Math.abs(mentioned - score) > 0.15) return { passed: false, reason: `invented_score:${mentioned}`, text: fallback };
        }
        if (score < 6.0 && /\b(acertou|parabens|nota maxima|excelente|gabaritou|perfeita|perfeito)\b/.test(norm)) return { passed: false, reason: "score_contradiction_high_praise", text: fallback };
        if (score === 0.0 && /\b(muito bem|otimo|bom trabalho)\b/.test(norm)) return { passed: false, reason: "zero_score_praise", text: fallback };
        if (score >= 9.0 && /\b(voce errou|nota zero|nao acertou|tente novamente)\b/.test(norm)) return { passed: false, reason: "score_contradiction_false_fail", text: fallback };
        return { passed: true, reason: null, text: cleaned };
    },
    guardChat(rawText, ragContext, userQuery = "") {
        const cleaned = cleanModelOutput(rawText), norm = normalizeText(cleaned);
        const fallback = ragContext?.verifiedAnswer || "Consulte as Escrituras em Daniel e Apocalipse.";
        if (cleaned.length < 40 || /\?\s*$/.test(cleaned)) return { passed: false, reason: "empty_or_question_echo", text: fallback };
        const normQuery = normalizeText(userQuery);
        if (normQuery && levenshteinSimilarity(norm, normQuery) >= 0.72) return { passed: false, reason: "echoed_user_query", text: fallback };
        const commonErr = checkCommonGuards(norm);
        if (commonErr) return { passed: false, reason: commonErr, text: fallback };
        if (/\b(?:daniel|dn)\s+(?:1[3-9]|[2-9]\d+)\b|\b(?:apocalipse|ap)\s+(?:2[3-9]|[3-9]\d+)\b|\b(?:genesis|gn)\s+(?:5[1-9]|[6-9]\d+)\b|\b(?:exodo|ex)\s+(?:4[1-9]|[5-9]\d+)\b/.test(norm)) {
            return { passed: false, reason: "fake_biblical_chapter", text: fallback };
        }
        for (const f of (ragContext?.forbiddenSubstrings || [])) {
            const nf = normalizeText(f);
            if (norm.includes(nf) && !norm.includes(`nao ${nf}`)) return { passed: false, reason: `theological_contradiction:${nf}`, text: fallback };
        }
        const hints = ragContext?.mustIncludeAny || [];
        if (hints.length > 0 && !hints.some(h => norm.includes(normalizeText(h)))) return { passed: false, reason: "missing_grounded_reference", text: fallback };
        return { passed: true, reason: null, text: cleaned };
    }
};

export async function resolveOllamaModel(preferredModel = DEFAULT_OLLAMA_MODEL) {
    try {
        const res = await fetch(`${OLLAMA_HOST}/api/tags`);
        if (!res.ok) return { online: false, model: preferredModel, availableModels: [] };
        const available = ((await res.json()).models || []).map(m => m.name);
        const findMatch = c => available.find(m => m === c || m === `${c}:latest` || m.startsWith(`${c}:`));
        const exact = findMatch(preferredModel);
        if (exact) return { online: true, model: exact, availableModels: available };
        for (const c of SUPPORTED_MODELS) { const found = findMatch(c); if (found) return { online: true, model: found, availableModels: available }; }
        return { online: true, model: available[0] || preferredModel, availableModels: available };
    } catch { return { online: false, model: preferredModel, availableModels: [] }; }
}

export async function generateAIFeedback(questionText, studentAnswer, diag, options = {}) {
    const preferred = options.model || (typeof localStorage !== "undefined" && localStorage.getItem("verbum_selected_model")) || DEFAULT_OLLAMA_MODEL;
    const resolved = await resolveOllamaModel(preferred);
    const score = typeof diag?.score === "number" ? diag.score : 0.0;
    if (!resolved.online) return diag?.pedagogicalTemplateFallback || buildPedagogicalFallback("EM_DESENVOLVIMENTO", [], [], []);

    const tone = score >= 9.0 ? "Elogie os acertos do aluno." : (score >= 6.0 ? "Elogie o acerto e oriente o que faltou." : "Acolha o aluno sem elogiar acerto e explique brevemente o que faltou.");
    const prompt = `[SISTEMA: Tutor bíblico do Verbum. ${tone} Escreva diretamente ao aluno em 2 frases em português (máx 45 palavras).]\nQuestão: ${questionText}\nNota calculada: ${score}/10.0.\nAcertos: ${diag?.matchedConcepts?.join("; ") || "Nenhum"}.\nFaltou: ${diag?.missingConcepts?.join("; ") || "Nenhuma"}.\nEquívocos: ${diag?.negatedConcepts?.join("; ") || "Nenhum"}.\nEscreva agora o micro-feedback encorajador ao aluno:`;
    try {
        const res = await fetch(`${OLLAMA_HOST}/api/chat`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ model: resolved.model, messages: [{ role: "user", content: prompt }], stream: false, options: { temperature: 0.0, top_k: 1, num_ctx: 2048, num_predict: 95 } })
        });
        if (!res.ok) return diag.pedagogicalTemplateFallback;
        const data = await res.json();
        return Orbis4OutputGuard.guardFeedback(data.message?.content || "", diag).text;
    } catch { return diag.pedagogicalTemplateFallback; }
}

if (typeof window !== "undefined") {
    window.evaluateBioBlocksRubric = evaluateWithASAG;
    window.evaluateSymbolic = evaluateWithASAG;
    window.generateAIFeedback = generateAIFeedback;
    window.Orbis4OutputGuard = Orbis4OutputGuard;
}
