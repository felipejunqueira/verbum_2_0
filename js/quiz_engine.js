let currentQuiz = null;
let currentQuestionIndex = 0;

const QUIZ_DATA = {
    bolinha1: [
        { type: "objective", question: "O que Deus criou no primeiro dia?", options: ["A Luz", "Os Animais", "O Homem"], answer: 0 },
        { type: "objective", question: "Quem foi o primeiro homem?", options: ["Abraão", "Adão", "Moisés"], answer: 1 },
        { type: "objective", question: "Qual foi o sinal da promessa de Deus a Noé?", options: ["Uma pomba", "Um arco-íris", "Uma ovelha"], answer: 1 }
    ],
    bolinha2: [
        { type: "discursive", question: "Por que Deus decidiu enviar o dilúvio à terra?", expected: "Porque a terra estava cheia de corrupção e maldade humana." },
        { type: "discursive", question: "O que significa o Sábado para a Igreja Adventista?", expected: "É um dia de descanso sagrado, um memorial da criação de Deus." }
    ]
};

window.startQuiz = async function(nodeId) {
    if (!QUIZ_DATA[nodeId]) {
        alert("Nível ainda em desenvolvimento.");
        return;
    }
    
    currentQuiz = QUIZ_DATA[nodeId];
    currentQuestionIndex = 0;
    
    // Mostra a tela de quiz
    await mudarAba('quiz');
    
    // Se for discursiva, inicializa o MiniLM em background (Regra Híbrida)
    if (currentQuiz.some(q => q.type === "discursive")) {
        if (window.initMiniLM) {
            window.initMiniLM(progress => console.log("MiniLM:", progress));
        }
    }
    
    loadQuestion();
};

function loadQuestion() {
    const q = currentQuiz[currentQuestionIndex];
    document.getElementById("quiz-title").innerText = `Pergunta ${currentQuestionIndex + 1} de ${currentQuiz.length}`;
    document.getElementById("quiz-question").innerText = q.question;
    
    document.getElementById("quiz-options").style.display = "none";
    document.getElementById("quiz-discursive").style.display = "none";
    document.getElementById("quiz-feedback-box").style.display = "none";
    document.getElementById("btn-verify").style.display = "block";
    
    if (q.type === "objective") {
        const optsDiv = document.getElementById("quiz-options");
        optsDiv.style.display = "block";
        optsDiv.innerHTML = "";
        q.options.forEach((opt, index) => {
            optsDiv.innerHTML += `<div><input type="radio" name="quiz-opt" value="${index}" id="opt-${index}"> <label for="opt-${index}">${opt}</label></div><br>`;
        });
    } else {
        document.getElementById("quiz-discursive").style.display = "block";
        document.getElementById("quiz-textarea").value = "";
    }
}

window.verifyAnswer = async function() {
    const q = currentQuiz[currentQuestionIndex];
    const btnVerify = document.getElementById("btn-verify");
    const feedbackBox = document.getElementById("quiz-feedback-box");
    const feedbackTitle = document.getElementById("quiz-feedback-title");
    const feedbackText = document.getElementById("quiz-feedback-text");
    
    btnVerify.style.display = "none";
    feedbackBox.style.display = "block";
    feedbackText.innerText = "Avaliando...";
    feedbackTitle.innerText = "⏳";
    
    let isCorrect = false;
    
    if (q.type === "objective") {
        const selected = document.querySelector('input[name="quiz-opt"]:checked');
        if (!selected) {
            alert("Selecione uma opção.");
            btnVerify.style.display = "block";
            feedbackBox.style.display = "none";
            return;
        }
        isCorrect = parseInt(selected.value) === q.answer;
        feedbackTitle.innerText = isCorrect ? "🎉 Correto!" : "❌ Incorreto";
        feedbackText.innerText = isCorrect ? "Exato! Você domina esse assunto." : `A resposta certa seria: ${q.options[q.answer]}`;
    } else {
        // DISCURSIVA - Lógica Híbrida (MiniLM + Llama)
        const userAnswer = document.getElementById("quiz-textarea").value.trim();
        if (!userAnswer) {
             alert("Escreva alguma coisa.");
             btnVerify.style.display = "block";
             feedbackBox.style.display = "none";
             return;
        }
        
        try {
            feedbackText.innerText = "Calculando similaridade vetorial (MiniLM)...";
            const evalResult = await window.evaluateTextSimilarity(userAnswer, q.expected);
            isCorrect = evalResult.isCorrect;
            const diagText = isCorrect ? "CORRETA" : "INCORRETA";
            feedbackTitle.innerText = isCorrect ? "🎉 Acerto Matemático!" : "❌ Erro Matemático";
            feedbackText.innerText = `Similaridade calculada: ${(evalResult.score * 100).toFixed(1)}%. Gerando feedback formativo com o Llama...`;
            
            if (window.generateAIFeedback) {
                const llamaFeedback = await window.generateAIFeedback(q.question, userAnswer, diagText);
                feedbackText.innerText = llamaFeedback;
            } else {
                feedbackText.innerText = `Sem Llama para feedback detalhado. Diagnóstico: ${diagText}.`;
            }
        } catch (error) {
            console.error(error);
            feedbackTitle.innerText = "⚠️ Erro no Motor Híbrido";
            feedbackText.innerText = "Certifique-se de baixar a IA no Chat antes de testar a discursiva. Erro: " + error.message;
        }
    }
};

window.nextQuestion = function() {
    currentQuestionIndex++;
    if (currentQuestionIndex < currentQuiz.length) {
        loadQuestion();
    } else {
        alert("Parabéns! Você completou este nível da trilha.");
        mudarAba('trilha');
    }
};
