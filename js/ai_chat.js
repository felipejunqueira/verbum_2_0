import * as webllm from "https://esm.run/@mlc-ai/web-llm";

let engine = null;
const MODEL_ID = "Qwen2.5-0.5B-Instruct-q4f16_1-MLC"; 

// Precisamos manter a conversa para o contexto (Memória da IA)
let chatHistory = [
    { role: "system", content: "Você é um conselheiro bíblico especializado na doutrina da Igreja Adventista do Sétimo Dia. Seu público são adolescentes e jovens. Aja como um mentor sábio e normal, nunca infantil. REGRA ABSOLUTA: Seja extremamente direto e sucinto. Responda usando no máximo 40 a 50 palavras por vez." }
];

window.startAI = async function() {
    const btn = document.getElementById("btn-start-ai");
    const statusText = document.getElementById("ai-status");
    const progressText = document.getElementById("ai-progress-text");
    const chatInput = document.getElementById("chat-input");
    const btnSend = document.getElementById("btn-send-chat");

    if (btn) btn.disabled = true;

    // Proteção: Se a IA já foi carregada, não baixa de novo ao voltar para a aba
    if (engine !== null) {
        if (statusText) statusText.innerText = "🟢 IA Pronta e 100% Offline!";
        if (progressText) progressText.innerText = "IA já está na memória. Pode conversar.";
        if (btn) btn.style.display = "none";
        if (chatInput) chatInput.disabled = false;
        if (btnSend) btnSend.disabled = false;
        
        // Recuperar o histórico visual na tela
        const chatMessages = document.getElementById("chat-messages");
        if (chatMessages) {
            chatMessages.innerHTML = "";
            for (let i = 1; i < chatHistory.length; i++) {
                const msg = chatHistory[i];
                const container = document.createElement("div");
                container.className = msg.role === "user" ? "chat-msg-user-container" : "chat-msg-ai-container";
                const bubble = document.createElement("div");
                bubble.className = msg.role === "user" ? "chat-msg-user" : "chat-msg-ai";
                
                if (msg.role === "assistant") {
                    bubble.innerHTML = "<b>🤖 IA:</b><br>" + msg.content.replace(/\n/g, '<br>');
                } else {
                    bubble.innerText = msg.content;
                }
                
                container.appendChild(bubble);
                chatMessages.appendChild(container);
            }
            chatMessages.scrollTop = chatMessages.scrollHeight;
        }
        return;
    }

    if (statusText) statusText.innerText = "Verificando Placa de Vídeo (WebGPU)...";

    try {
        const initProgressCallback = (initProgress) => {
            if (progressText) {
                progressText.innerText = initProgress.text;
            }
        };

        engine = await webllm.CreateMLCEngine(MODEL_ID, {
            initProgressCallback: initProgressCallback
        });

        if (statusText) statusText.innerText = "🟢 IA Pronta e 100% Offline!";
        if (progressText) progressText.innerText = "Você já pode desligar sua internet se quiser.";
        if (btn) btn.style.display = "none"; // Esconde o botão após o download
        
        if (chatInput) chatInput.disabled = false;
        if (btnSend) btnSend.disabled = false;
        
    } catch (error) {
        console.error(error);
        if (statusText) statusText.innerText = "🔴 Erro Crítico (WebGPU não suportada neste navegador)";
        if (progressText) progressText.innerText = error.message;
    }
};

window.sendChatMessage = async function() {
    const chatInput = document.getElementById("chat-input");
    const chatMessages = document.getElementById("chat-messages");
    const btnSend = document.getElementById("btn-send-chat");

    if (!chatInput || !chatInput.value.trim() || !engine) return;

    const userMessage = chatInput.value.trim();
    chatInput.value = "";
    
    // 1. Mostrar mensagem do usuário na interface
    const userDivContainer = document.createElement("div");
    userDivContainer.className = "chat-msg-user-container";
    const userDiv = document.createElement("div");
    userDiv.className = "chat-msg-user";
    userDiv.innerText = userMessage;
    userDivContainer.appendChild(userDiv);
    chatMessages.appendChild(userDivContainer);

    chatMessages.scrollTop = chatMessages.scrollHeight; // Rolar para baixo

    // Bloquear input enquanto a IA pensa
    chatInput.disabled = true;
    btnSend.disabled = true;

    // 2. Criar espaço para a resposta da IA
    const aiDivContainer = document.createElement("div");
    aiDivContainer.className = "chat-msg-ai-container";
    const aiDiv = document.createElement("div");
    aiDiv.className = "chat-msg-ai";
    aiDiv.innerHTML = "<b>🤖 IA:</b><br><i>Pensando (Pode demorar na 1ª vez)...</i>";
    aiDivContainer.appendChild(aiDiv);
    chatMessages.appendChild(aiDivContainer);

    chatMessages.scrollTop = chatMessages.scrollHeight;

    // 3. Atualizar histórico lógico
    chatHistory.push({ role: "user", content: userMessage });

    try {
        // 4. Pedir resposta para a placa de vídeo local
        const chunks = await engine.chat.completions.create({
            messages: chatHistory,
            temperature: 0.7,
            max_tokens: 100, // Limite forçado via hardware para impedir que ela fale demais e demore
            stream: true, // Modo máquina de escrever (letra por letra)
        });

        let reply = "";
        aiDiv.innerHTML = "<b>🤖 IA:</b><br>";
        
        for await (const chunk of chunks) {
            reply += chunk.choices[0]?.delta.content || "";
            // Substituir quebras de linha nativas por <br> do HTML
            aiDiv.innerHTML = "<b>🤖 IA:</b><br>" + reply.replace(/\n/g, '<br>');
            chatMessages.scrollTop = chatMessages.scrollHeight;
        }

        // Salvar a resposta final no contexto para ela lembrar do assunto
        chatHistory.push({ role: "assistant", content: reply });

    } catch (error) {
        console.error(error);
        aiDiv.innerHTML = "<b>🤖 IA:</b><br><i>[Erro Crítico no Motor]</i>";
    }

    // Liberar interface
    chatInput.disabled = false;
    btnSend.disabled = false;
    chatInput.focus();
};
