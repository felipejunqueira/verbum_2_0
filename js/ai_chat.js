// Motor de IA Local para o Verbum 2.0
// Suporta Ollama nativo local (Llama-3.2-1B / Qwen-2.5) sem depender de WebGPU, com fallback para WebLLM.

let engine = null;
const OLLAMA_HOST = "http://localhost:11434";
const OLLAMA_MODEL = "llama3.2:1b";

// Tenta carregar do disco local, se não existir, cria o novo.
let chatHistory = JSON.parse(localStorage.getItem('verbum_chat_history')) || [
    { role: "system", content: "Você é um conselheiro bíblico especializado na doutrina da Igreja Adventista do Sétimo Dia. Seu público são adolescentes e jovens. Aja como um mentor sábio e acolhedor, nunca infantil. REGRA ABSOLUTA: Seja direto e sucinto. Responda em português usando no máximo 40 a 50 palavras por vez." }
];

function saveHistory() {
    localStorage.setItem('verbum_chat_history', JSON.stringify(chatHistory));
}

function renderHistory() {
    const chatMessages = document.getElementById("chat-messages");
    if (!chatMessages) return;
    chatMessages.innerHTML = "";
    
    // Pula o índice 0 porque é o System Prompt
    for (let i = 1; i < chatHistory.length; i++) {
        const msg = chatHistory[i];
        const container = document.createElement("div");
        container.className = msg.role === "user" ? "chat-msg-user-container" : "chat-msg-ai-container";
        const bubble = document.createElement("div");
        bubble.className = msg.role === "user" ? "chat-msg-user" : "chat-msg-ai";
        
        if (msg.role === "assistant") {
            bubble.innerHTML = "<b>🤖 IA (Llama 3.2):</b><br>" + msg.content.replace(/\n/g, '<br>');
        } else {
            bubble.innerText = msg.content;
        }
        
        container.appendChild(bubble);
        chatMessages.appendChild(container);
    }
    chatMessages.scrollTop = chatMessages.scrollHeight;
}

window.startAI = async function() {
    const btn = document.getElementById("btn-start-ai");
    const statusText = document.getElementById("ai-status");
    const progressText = document.getElementById("ai-progress-text");
    const chatInput = document.getElementById("chat-input");
    const btnSend = document.getElementById("btn-send-chat");

    if (btn) btn.disabled = true;
    if (statusText) statusText.innerText = "Conectando ao Motor Local Nativo (Llama 3.2 1B)...";

    // 1. Tenta conectar no motor nativo local Ollama (Llama 3.2)
    try {
        const res = await fetch(`${OLLAMA_HOST}/api/tags`);
        if (res.ok) {
            engine = "ollama";
            if (statusText) statusText.innerText = "🟢 IA Pronta e 100% Offline (Llama-3.2-1B Nativo)!";
            if (progressText) progressText.innerText = "Rodando direto no seu processador AMD Ryzen (Zero WebGPU / Zero Nuvem).";
            if (btn) btn.style.display = "none";
            
            if (chatInput) chatInput.disabled = false;
            if (btnSend) btnSend.disabled = false;
            
            renderHistory();
            return;
        }
    } catch (e) {
        console.warn("Ollama não detectado na porta 11434. Tentando WebLLM...", e);
    }

    // 2. Fallback para WebLLM caso não encontre Ollama
    try {
        if (statusText) statusText.innerText = "Verificando Placa de Vídeo (WebGPU)...";
        const webllm = await import("https://esm.run/@mlc-ai/web-llm");
        const initProgressCallback = (initProgress) => {
            if (progressText) progressText.innerText = initProgress.text;
        };

        engine = await webllm.CreateMLCEngine("Qwen2.5-0.5B-Instruct-q4f16_1-MLC", {
            initProgressCallback: initProgressCallback
        });

        if (statusText) statusText.innerText = "🟢 IA Pronta e 100% Offline!";
        if (progressText) progressText.innerText = "Você já pode desligar sua internet se quiser.";
        if (btn) btn.style.display = "none";
        
        if (chatInput) chatInput.disabled = false;
        if (btnSend) btnSend.disabled = false;
        renderHistory();
    } catch (error) {
        console.error(error);
        if (statusText) statusText.innerText = "🔴 Erro: Inicie o motor Ollama local ('ollama serve') ou use navegador com WebGPU.";
        if (progressText) progressText.innerText = error.message;
        if (btn) btn.disabled = false;
    }
};

window.sendChatMessage = async function() {
    const chatInput = document.getElementById("chat-input");
    const chatMessages = document.getElementById("chat-messages");
    const btnSend = document.getElementById("btn-send-chat");

    if (!chatInput || !chatInput.value.trim() || !engine) return;

    const userMessage = chatInput.value.trim();
    chatInput.value = "";
    
    // 1. Mostrar mensagem do usuário
    const userDivContainer = document.createElement("div");
    userDivContainer.className = "chat-msg-user-container";
    const userDiv = document.createElement("div");
    userDiv.className = "chat-msg-user";
    userDiv.innerText = userMessage;
    userDivContainer.appendChild(userDiv);
    chatMessages.appendChild(userDivContainer);
    chatMessages.scrollTop = chatMessages.scrollHeight;

    chatInput.disabled = true;
    btnSend.disabled = true;

    // 2. Criar espaço para a resposta da IA
    const aiDivContainer = document.createElement("div");
    aiDivContainer.className = "chat-msg-ai-container";
    const aiDiv = document.createElement("div");
    aiDiv.className = "chat-msg-ai";
    aiDiv.innerHTML = "<b>🤖 IA:</b><br><i>Processando no processador local...</i>";
    aiDivContainer.appendChild(aiDiv);
    chatMessages.appendChild(aiDivContainer);
    chatMessages.scrollTop = chatMessages.scrollHeight;

    // 3. Atualizar histórico
    chatHistory.push({ role: "user", content: userMessage });
    saveHistory();

    try {
        let reply = "";
        aiDiv.innerHTML = "<b>🤖 IA:</b><br>";

        if (engine === "ollama") {
            const response = await fetch(`${OLLAMA_HOST}/api/chat`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({
                    model: OLLAMA_MODEL,
                    messages: chatHistory,
                    stream: true,
                    options: {
                        temperature: 0.5,
                        num_predict: 120
                    }
                })
            });

            const reader = response.body.getReader();
            const decoder = new TextDecoder("utf-8");

            while (true) {
                const { done, value } = await reader.read();
                if (done) break;
                const chunk = decoder.decode(value, { stream: true });
                const lines = chunk.split("\n");
                for (const line of lines) {
                    if (!line.trim()) continue;
                    try {
                        const json = JSON.parse(line);
                        if (json.message && json.message.content) {
                            reply += json.message.content;
                            aiDiv.innerHTML = "<b>🤖 IA (Llama 3.2):</b><br>" + reply.replace(/\n/g, '<br>');
                            chatMessages.scrollTop = chatMessages.scrollHeight;
                        }
                    } catch (err) {}
                }
            }
        } else {
            // WebLLM engine fallback
            const chunks = await engine.chat.completions.create({
                messages: chatHistory,
                temperature: 0.7,
                max_tokens: 100,
                stream: true
            });

            for await (const chunk of chunks) {
                reply += chunk.choices[0]?.delta.content || "";
                aiDiv.innerHTML = "<b>🤖 IA:</b><br>" + reply.replace(/\n/g, '<br>');
                chatMessages.scrollTop = chatMessages.scrollHeight;
            }
        }

        chatHistory.push({ role: "assistant", content: reply });
        saveHistory();

    } catch (error) {
        console.error(error);
        aiDiv.innerHTML = "<b>🤖 IA:</b><br><i>[Erro de conexão com o motor local]</i>";
    }

    chatInput.disabled = false;
    btnSend.disabled = false;
    chatInput.focus();
};

window.generateAIFeedback = async function(questionText, studentAnswer, diag) {
    if (!engine) {
        try {
            const check = await fetch(`${OLLAMA_HOST}/api/tags`);
            if (check.ok) engine = "ollama";
        } catch (e) {}
    }

    const score = (diag && typeof diag.score === 'number') ? diag.score : 0.0;
    const reqAcertos = (diag && diag.reqHits && diag.reqHits.length > 0)
        ? diag.reqHits.map(r => "- Acertou: " + r).join("\n")
        : "Nenhum conceito principal atendido.";
    const erros = (diag && diag.missHits && diag.missHits.length > 0)
        ? diag.missHits.map(m => "- " + m).join("\n")
        : "Nenhum equívoco identificado.";

    let instrucaoPedagogica = "";
    if (score === 0.0) {
        instrucaoPedagogica = "O aluno tirou nota 0.0 (não soube ou errou tudo). NUNCA diga 'Você acertou!'. Seja acolhedor e gentil, diga que não tem problema não saber, e explique brevemente em 2 linhas o conceito bíblico correto que a pergunta pedia.";
    } else if (score >= 10.0) {
        instrucaoPedagogica = "O aluno tirou nota máxima (10.0/10.0). Elogie com entusiasmo os acertos bíblicos e reforce os conceitos em 2 a 3 linhas amigáveis no estilo Duolingo.";
    } else {
        instrucaoPedagogica = `O aluno tirou nota parcial (${score}/10.0). Destaque positivamente o que ele acertou e dê uma dica rápida e amigável sobre o que faltou completar.`;
    }

    const systemPrompt = 
        "Você é o tutor pedagógico do jogo educacional Verbum.\n" +
        "Sua função é redigir um micro-feedback amigável, encorajador e direto (estilo Duolingo) em português.\n\n" +
        "Instrução Pedagógica Específica:\n" +
        instrucaoPedagogica + "\n\n" +
        "Regras Formais:\n" +
        "- Máximo de 2 a 3 linhas (30 a 50 palavras).\n" +
        "- Atenha-se ESTRITAMENTE aos fatos bíblicos da pergunta. NUNCA invente doutrinas fictícias ou detalhes alheios ao tema.\n" +
        "- Escreva APENAS o feedback formativo, sem introduções ou títulos.";

    const userPrompt = 
        `PERGUNTA: ${questionText}\n\n` +
        `RESPOSTA DO ALUNO: "${studentAnswer}"\n\n` +
        `DIAGNÓSTICO DA RUBRICA:\n` +
        `Nota: ${score}/10.0\n` +
        `Acertos:\n${reqAcertos}\n` +
        `Lacunas e Erros:\n${erros}\n\n` +
        `Feedback formativo:`;

    if (engine === "ollama") {
        try {
            const response = await fetch(`${OLLAMA_HOST}/api/chat`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({
                    model: OLLAMA_MODEL,
                    messages: [
                        { role: "system", content: systemPrompt },
                        { role: "user", content: userPrompt }
                    ],
                    stream: false,
                    options: { temperature: 0.2, num_predict: 110 }
                })
            });
            const data = await response.json();
            return data.message?.content || "";
        } catch (e) {
            console.warn("Ollama inacessível na nuvem/web:", e);
        }
    }

    if (engine && typeof engine.chat === 'object' && engine.chat.completions) {
        try {
            const reply = await engine.chat.completions.create({
                messages: [
                    { role: "system", content: systemPrompt },
                    { role: "user", content: userPrompt }
                ],
                temperature: 0.2,
                max_tokens: 110
            });
            return reply.choices[0].message.content || "";
        } catch (e) {
            console.warn("WebLLM feedback falhou:", e);
        }
    }

    if (score >= 10.0) {
        return "Excelente resposta! Você abordou perfeitamente todos os conceitos bíblicos fundamentais esperados.";
    } else if (score > 0) {
        return `Bom começo! Você atingiu parte dos conceitos esperados (nota ${score}/10.0). Continue praticando para aprofundar seu estudo.`;
    }
    return "Não desanime! Revise o tema com atenção e tente novamente na próxima rodada de estudos.";
};
