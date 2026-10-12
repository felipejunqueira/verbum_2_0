let currentQuiz = null;
let currentQuestionIndex = 0;

// Exatamente 2 perguntas discursivas estruturadas no padrão oficial de Rubricas do BioBlocks
const QUIZ_DATA = {
    bolinha1: [
        {
            type: "discursive",
            question: "Por que Deus decidiu enviar o dilúvio à terra no relato de Gênesis?",
            rubric: {
                maxScore: 10.0,
                requiredConcepts: [
                    {
                        id: "REQ-001",
                        description: "Menciona a grande maldade, pecado contínuo ou corrupção moral dos seres humanos.",
                        weight: 5.0,
                        examples: ["maldade do homem", "pensamentos continuamente maus", "corrupcao", "pecado", "maldade", "afastamento de Deus"]
                    },
                    {
                        id: "REQ-002",
                        description: "Menciona que a terra se encheu de violência.",
                        weight: 5.0,
                        examples: ["violencia", "terra cheia de violencia", "violencia generalizada", "destruicao"]
                    }
                ]
            }
        },
        {
            type: "discursive",
            question: "O que significa o Sábado para a Igreja Adventista do Sétimo Dia?",
            rubric: {
                maxScore: 10.0,
                requiredConcepts: [
                    {
                        id: "REQ-001",
                        description: "Identifica o sábado como memorial da criação estabelecido por Deus no sétimo dia.",
                        weight: 5.0,
                        examples: ["memorial da criacao", "lembrança da criação", "Deus descansou no sétimo dia", "criador dos céus", "memorial", "criacao"]
                    },
                    {
                        id: "REQ-002",
                        description: "Explica que o sábado é um dia sagrado de descanso, adoração e sinal de lealdade a Deus.",
                        weight: 5.0,
                        examples: ["dia de descanso", "descanso sagrado", "sinal entre Deus e seu povo", "comunhão", "lealdade a Deus", "sinal de aliança", "descanso"]
                    }
                ]
            }
        }
    ]
};

// Vincula a bolinha2 ao mesmo teste de 2 perguntas para acesso rápido na trilha
QUIZ_DATA.bolinha2 = QUIZ_DATA.bolinha1;

window.startQuiz = async function(nodeId) {
    currentQuiz = QUIZ_DATA.bolinha1;
    currentQuestionIndex = 0;
    
    // Mostra a tela de quiz
    await mudarAba('quiz');
    loadQuestion();
};

function loadQuestion() {
    const q = currentQuiz[currentQuestionIndex];
    document.getElementById("quiz-title").innerText = `Pergunta ${currentQuestionIndex + 1} de ${currentQuiz.length} (Pipeline BioBlocks: MiniLM + Llama 3.2)`;
    document.getElementById("quiz-question").innerText = q.question;
    
    document.getElementById("quiz-options").style.display = "none";
    document.getElementById("quiz-discursive").style.display = "block";
    document.getElementById("quiz-textarea").value = "";
    document.getElementById("quiz-feedback-box").style.display = "none";
    document.getElementById("btn-verify").style.display = "block";
}

window.verifyAnswer = async function() {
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
    feedbackTitle.innerText = "⏳ Avaliando com MiniLM...";
    feedbackText.innerText = "Estágio 1: Extraindo vetores semânticos e calculando similaridade de cosseno com MiniLM...";
    
    try {
        // Estágio 1: Motor MiniLM (all-minilm via Ollama)
        const evalResult = await window.evaluateBioBlocksRubric(userAnswer, q.rubric);
        
        feedbackTitle.innerText = evalResult.score >= 5.0 
            ? `🎉 Nota Calculada pela Rubrica: ${evalResult.score} / 10.0`
            : `❌ Nota Calculada pela Rubrica: ${evalResult.score} / 10.0`;
        feedbackTitle.style.color = evalResult.score >= 5.0 ? "#4ade80" : "#f87171";
            
        feedbackText.innerText = "MiniLM concluiu a nota! Estágio 2: Redigindo micro-feedback com o Llama 3.2...";
        
        // Estágio 2: Geração de Micro-Feedback Formativo via Llama 3.2 1B
        const feedback = await window.generateAIFeedback(q.question, userAnswer, evalResult);
        
        const acertosHtml = evalResult.reqHits.length > 0 
            ? evalResult.reqHits.map(h => `<li>${h}</li>`).join('') 
            : '<li>Nenhum conceito principal atendido.</li>';
            
        const lacunasHtml = evalResult.missHits.length > 0 
            ? evalResult.missHits.map(m => `<li>${m}</li>`).join('') 
            : '<li>Nenhuma lacuna crítica detectada.</li>';

        feedbackText.innerHTML = `
            <div style="background: rgba(255, 255, 255, 0.05); padding: 12px; border-left: 4px solid #38bdf8; border-radius: 6px; margin-bottom: 12px; font-size: 0.92em; line-height: 1.5;">
                <b style="color: #38bdf8;">📊 Diagnóstico do Estágio 1 (Rubrica BioBlocks):</b><br>
                <strong>Motor:</strong> <span>${evalResult.motor}</span><br>
                <div style="margin-top: 6px;"><strong>Conceitos Atendidos:</strong><ul style="margin: 4px 0; padding-left: 20px; color: #4ade80;">${acertosHtml}</ul></div>
                <div style="margin-top: 6px;"><strong>Lacunas Identificadas:</strong><ul style="margin: 4px 0; padding-left: 20px; color: #f87171;">${lacunasHtml}</ul></div>
            </div>
            <div style="background: rgba(34, 197, 94, 0.08); padding: 12px; border: 1.5px solid #22c55e; border-radius: 6px; line-height: 1.5;">
                <b style="color: #4ade80;">🤖 Micro-Feedback do Estágio 2 (Llama 3.2 1B):</b><br>
                <div style="margin-top: 4px; font-size: 0.95em;">${feedback.replace(/\n/g, '<br>')}</div>
            </div>
        `;
        
    } catch (error) {
        console.error(error);
        feedbackTitle.innerText = "⚠️ Erro na Avaliação";
        feedbackText.innerText = "Erro: " + error.message;
    }
};

window.nextQuestion = function() {
    currentQuestionIndex++;
    if (currentQuestionIndex < currentQuiz.length) {
        loadQuestion();
    } else {
        alert("Você completou as 2 perguntas do teste com o pipeline MiniLM + Llama 3.2!");
        mudarAba('trilha');
    }
};
