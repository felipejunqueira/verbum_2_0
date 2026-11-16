let currentQuiz = null;
let currentQuestionIndex = 0;

// Rubricas Orbis-4 com suporte a conceitos obrigatórios e detecção explícita de negações/equívocos
const QUIZ_DATA = {
    bolinha1: [
        {
            id: "genesis_6_diluvio",
            type: "discursive",
            question: "Por que Deus decidiu enviar o dilúvio à terra no relato de Gênesis?",
            rubric: {
                maxScore: 10.0,
                requiredConcepts: [
                    {
                        id: "REQ-001",
                        label: "Maldade, pecado contínuo e corrupção moral humana",
                        description: "Menciona a grande maldade, pecado contínuo ou corrupção moral dos seres humanos.",
                        weight: 5.0,
                        examples: ["maldade do homem", "pensamentos continuamente maus", "corrupcao", "corrompida", "pecado", "maldade", "afastamento de Deus"],
                        negations: ["nao havia maldade", "sem pecado", "nao pecaram", "humanidade era boa"]
                    },
                    {
                        id: "REQ-002",
                        label: "Terra cheia de violência",
                        description: "Menciona que a terra se encheu de violência.",
                        weight: 5.0,
                        examples: ["violencia", "terra cheia de violencia", "violencia generalizada", "violenta"],
                        negations: ["nao havia violencia", "sem violencia", "mundo pacifico"]
                    }
                ]
            }
        },
        {
            id: "exodo_20_sabado",
            type: "discursive",
            question: "O que significa o Sábado para a Igreja Adventista do Sétimo Dia?",
            rubric: {
                maxScore: 10.0,
                requiredConcepts: [
                    {
                        id: "REQ-001",
                        label: "Memorial da criação no sétimo dia",
                        description: "Identifica o sábado como memorial da criação estabelecido por Deus no sétimo dia.",
                        weight: 5.0,
                        examples: ["memorial da criacao", "lembranca da criacao", "Deus descansou no setimo dia", "setimo dia", "criador dos ceus", "memorial", "criacao"],
                        negations: ["nao e memorial", "nao foi no setimo dia", "domingo e o memorial"]
                    },
                    {
                        id: "REQ-002",
                        label: "Dia sagrado de descanso, adoração e lealdade a Deus",
                        description: "Explica que o sábado é um dia sagrado de descanso, adoração e sinal de lealdade a Deus.",
                        weight: 5.0,
                        examples: ["dia de descanso", "descanso sagrado", "sinal entre Deus e seu povo", "comunhao", "lealdade a Deus", "sinal de alianca", "descanso", "adoracao"],
                        negations: ["nao e dia de descanso", "sem descanso", "nao precisa guardar"]
                    }
                ]
            }
        }
    ],
    bolinha2: [
        {
            id: "daniel_2_estatua",
            type: "discursive",
            question: "Na estátua de Daniel 2, o que representam a cabeça de ouro e a pedra cortada sem mãos?",
            rubric: {
                maxScore: 10.0,
                requiredConcepts: [
                    {
                        id: "REQ-001",
                        label: "Cabeça de ouro = Império da Babilônia",
                        description: "Identifica a cabeça de ouro como Nabucodonosor e o Império da Babilônia.",
                        weight: 5.0,
                        examples: ["ouro", "babilonia", "nabucodonosor", "imperio babilonico", "cabeca de ouro"],
                        negations: ["nao era babilonia", "nunca foi ouro", "nunca foi babilonia"]
                    },
                    {
                        id: "REQ-002",
                        label: "Pedra = Reino Eterno de Deus",
                        description: "Compreende que a pedra simboliza Cristo e o Seu Reino Eterno.",
                        weight: 5.0,
                        examples: ["pedra", "reino de deus", "reino eterno", "cristo", "jesus", "segunda vinda"],
                        negations: ["nao representa cristo", "nao e reino de deus"]
                    }
                ]
            }
        },
        {
            id: "daniel_8_2300_dias",
            type: "discursive",
            question: "Quando começou e quando terminou a profecia das 2300 tardes e manhãs de Daniel 8:14?",
            rubric: {
                maxScore: 10.0,
                requiredConcepts: [
                    {
                        id: "REQ-001",
                        label: "Início em 457 a.C. (decreto de Artaxerxes)",
                        description: "Identifica 457 a.C. (decreto de Artaxerxes) pelo princípio dia-ano.",
                        weight: 5.0,
                        examples: ["457", "artaxerxes", "decreto", "dia ano"],
                        negations: ["nao comecou em 457"]
                    },
                    {
                        id: "REQ-002",
                        label: "Término em 1844 d.C. (Santuário Celestial / Juízo)",
                        description: "Indica 1844 d.C. como início da purificação do Santuário Celestial.",
                        weight: 5.0,
                        examples: ["1844", "santuario", "purificacao", "juizo investigativo"],
                        negations: ["nao terminou em 1844", "sem juizo"]
                    }
                ]
            }
        }
    ]
};

function escapeQuizHtml(str) {
    return String(str || "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;");
}

function loadQuestion() {
    const q = currentQuiz[currentQuestionIndex];
    document.getElementById("quiz-title").innerText =
        `Pergunta ${currentQuestionIndex + 1} de ${currentQuiz.length} (Pipeline Orbis-4: ASAG Determinístico + Gemma 3 Local)`;
    document.getElementById("quiz-question").innerText = q.question;

    document.getElementById("quiz-options").style.display = "none";
    document.getElementById("quiz-discursive").style.display = "block";
    document.getElementById("quiz-textarea").value = "";
    document.getElementById("quiz-feedback-box").style.display = "none";
    document.getElementById("btn-verify").style.display = "block";
}

async function startQuiz(nodeId) {
    currentQuiz = QUIZ_DATA[nodeId] || QUIZ_DATA.bolinha1;
    currentQuestionIndex = 0;
    await mudarAba("quiz");
    loadQuestion();
}

async function verifyAnswer() {
    const q = currentQuiz[currentQuestionIndex];
    const btnVerify = document.getElementById("btn-verify");
    const feedbackBox = document.getElementById("quiz-feedback-box");
    const feedbackTitle = document.getElementById("quiz-feedback-title");
    const feedbackText = document.getElementById("quiz-feedback-text");

    const userAnswer = document.getElementById("quiz-textarea").value.trim();
    if (!userAnswer) {
        alert("Por favor, digite sua resposta.");
        return;
    }

    btnVerify.style.display = "none";
    feedbackBox.style.display = "block";
    feedbackTitle.innerText = "⏳ Avaliando com Pipeline Orbis-4...";
    feedbackText.innerText = "Estágio 1: Executando Motor ASAG Determinístico (sentenças, negações e radicais)...";

    try {
        const evalResult = await globalThis.evaluateBioBlocksRubric(userAnswer, q.rubric);
        const passed = evalResult.score >= 6.0;

        feedbackTitle.innerText = passed
            ? `🎉 Nota ASAG: ${evalResult.score} / ${evalResult.maxScore} (${evalResult.statusAvaliacao})`
            : `📘 Nota ASAG: ${evalResult.score} / ${evalResult.maxScore} (${evalResult.statusAvaliacao})`;
        feedbackTitle.style.color = passed ? "#4ade80" : "#f87171";

        feedbackText.innerText = "ASAG concluiu a nota! Estágio 2: Redigindo micro-feedback com Gemma 3 Local + OutputGuard...";
        const feedback = await globalThis.generateAIFeedback(q.question, userAnswer, evalResult);

        const acertosHtml = evalResult.reqHits.length > 0
            ? evalResult.reqHits.map(h => `<li>${escapeQuizHtml(h)}</li>`).join("")
            : "<li>Nenhum conceito principal atendido.</li>";

        const lacunasHtml = evalResult.missHits.length > 0
            ? evalResult.missHits.map(m => `<li>${escapeQuizHtml(m)}</li>`).join("")
            : "<li>Nenhuma lacuna crítica detectada.</li>";

        const negacoes = evalResult.negatedConcepts || [];
        const equivocos = evalResult.detectedMisconceptions || [];
        const equivocosHtml = negacoes.length > 0 || equivocos.length > 0
            ? `<div style="margin-top: 6px;"><strong>⚠️ Equívocos / Negações Detectadas:</strong><ul style="margin: 4px 0; padding-left: 20px; color: #fbbf24;">${
                (equivocos.length ? equivocos : negacoes).map(e => `<li>${escapeQuizHtml(e)}</li>`).join("")
            }</ul></div>`
            : "";

        feedbackText.innerHTML = `
            <div style="background: rgba(255, 255, 255, 0.05); padding: 12px; border-left: 4px solid #38bdf8; border-radius: 6px; margin-bottom: 12px; font-size: 0.92em; line-height: 1.5;">
                <b style="color: #38bdf8;">📊 Diagnóstico do Estágio 1 (Pipeline Orbis-4):</b><br>
                <strong>Motor:</strong> <span>${escapeQuizHtml(evalResult.motor)}</span><br>
                <div style="margin-top: 6px;"><strong>Conceitos Atendidos:</strong><ul style="margin: 4px 0; padding-left: 20px; color: #4ade80;">${acertosHtml}</ul></div>
                <div style="margin-top: 6px;"><strong>Lacunas Identificadas:</strong><ul style="margin: 4px 0; padding-left: 20px; color: #f87171;">${lacunasHtml}</ul></div>
                ${equivocosHtml}
            </div>
            <div style="background: rgba(34, 197, 94, 0.08); padding: 12px; border: 1.5px solid #22c55e; border-radius: 6px; line-height: 1.5;">
                <b style="color: #4ade80;">🤖 Micro-Feedback do Estágio 2 (Gemma 3 Local + Orbis4OutputGuard):</b><br>
                <div style="margin-top: 4px; font-size: 0.95em;">${escapeQuizHtml(feedback).replace(/\n/g, "<br>")}</div>
            </div>
        `;
    } catch (error) {
        console.error(error);
        feedbackTitle.innerText = "⚠️ Erro na Avaliação";
        feedbackText.innerText = "Erro: " + error.message;
    }
}

function nextQuestion() {
    currentQuestionIndex++;
    if (currentQuestionIndex < currentQuiz.length) {
        loadQuestion();
    } else {
        alert("Você completou as perguntas com o Pipeline Orbis-4 (ASAG Determinístico + Gemma 3 Local)!");
        mudarAba("trilha");
    }
}

globalThis.QUIZ_DATA = QUIZ_DATA;
if (typeof window !== "undefined") {
    window.startQuiz = startQuiz;
    window.verifyAnswer = verifyAnswer;
    window.nextQuestion = nextQuestion;
}
