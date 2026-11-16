// Mentor Bíblico Elias — Orbis-4 Chat RAG + Desafio Discursivo (Verbum 2.0)
// Camada 1: Recuperação Determinística ([QUERY] RAG) + Motor ASAG
// Camada 2: Ollama Local (Gemma 3 1B / 270M / Qwen 2.5) + Orbis4OutputGuard

import {
    OLLAMA_HOST, DEFAULT_OLLAMA_MODEL, SUPPORTED_MODELS,
    evaluateWithASAG, generateAIFeedback, Orbis4OutputGuard, resolveOllamaModel
} from "./ai_evaluator.js";
import { retrieveBiblicalContext, buildRagPrompt, DISCURSIVE_CHALLENGES } from "./biblical_rag.js";

const HISTORY_KEY = "verbum_orbis4_chat_history";
const MODEL_KEY = "verbum_selected_model";
const WELCOME_MSG = {
    role: "assistant",
    label: "Elias (Orbis-4 RAG)",
    content: "Graça e paz! 🕊️ Sou Elias, seu Mentor Bíblico (Orbis-4 + Gemma 3 Local). Pergunte sobre Daniel 2, 3, 7, 8–9, Apocalipse 2–3, 6, 14, 21–22, Gênesis 6 ou Sábado, ou clique em 🎯 Desafio Discursivo!",
    refs: ["Dn 12:4", "Ap 1:3"]
};

let activeEngineStatus = "standby";
let activeChallenge = null;
let challengeCursor = 0;

const readStorage = k => (typeof localStorage !== "undefined" ? localStorage.getItem(k) : null);
const writeStorage = (k, v) => { if (typeof localStorage !== "undefined") localStorage.setItem(k, v); };

let chatHistory = (() => {
    try {
        const parsed = JSON.parse(readStorage(HISTORY_KEY) || "null");
        if (Array.isArray(parsed) && parsed.length > 0) return parsed;
    } catch {}
    return [WELCOME_MSG];
})();

const saveHistory = () => writeStorage(HISTORY_KEY, JSON.stringify(chatHistory));
const escapeHtml = s => String(s || "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");

export function getSelectedModel() {
    if (typeof document !== "undefined") {
        const sel = document.getElementById("ai-model-select");
        if (sel?.value) return sel.value;
    }
    return readStorage(MODEL_KEY) || DEFAULT_OLLAMA_MODEL;
}

function renderHistory() {
    if (typeof document === "undefined") return;
    const chatMessages = document.getElementById("chat-messages");
    if (!chatMessages) return;
    chatMessages.innerHTML = "";
    for (const msg of chatHistory) {
        const container = document.createElement("div");
        container.className = msg.role === "user" ? "chat-msg-user-container" : "chat-msg-ai-container";
        const bubble = document.createElement("div");
        bubble.className = msg.role === "user" ? "chat-msg-user" : "chat-msg-ai";
        if (msg.role === "assistant") {
            const refsHtml = msg.refs?.length
                ? `<div class="text-small" style="margin-top:6px;opacity:0.8;">📖 Refs: ${escapeHtml(msg.refs.join(" | "))}</div>` : "";
            bubble.innerHTML = `<b>🕊️ ${escapeHtml(msg.label || "Elias (Orbis-4)")}:</b><br>${escapeHtml(msg.content).replace(/\n/g, "<br>")}${refsHtml}`;
        } else {
            bubble.innerText = msg.content;
        }
        container.appendChild(bubble);
        chatMessages.appendChild(container);
    }
    chatMessages.scrollTop = chatMessages.scrollHeight;
}

function enableChatInputs() {
    if (typeof document === "undefined") return;
    const input = document.getElementById("chat-input");
    const btn = document.getElementById("btn-send-chat");
    if (input) input.disabled = false;
    if (btn) btn.disabled = false;
}

export async function askBiblicalMentor(query, options = {}) {
    const ragEntry = retrieveBiblicalContext(query);
    const resolved = await resolveOllamaModel(options.model || getSelectedModel());
    if (!resolved.online) {
        return { reply: ragEntry.verifiedAnswer, source: "rag-offline", model: null, refs: ragEntry.refs, guardPassed: true, guardReason: null, ragTopicId: ragEntry.id };
    }

    try {
        const response = await fetch(`${OLLAMA_HOST}/api/chat`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({
                model: resolved.model,
                messages: [{ role: "user", content: buildRagPrompt(query, ragEntry) }],
                stream: false,
                options: { temperature: 0.0, top_k: 1, num_ctx: 2048, num_predict: 110 }
            })
        });
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        const data = await response.json();
        const guarded = Orbis4OutputGuard.guardChat(data.message?.content || "", ragEntry, query);
        return {
            reply: guarded.text,
            source: guarded.passed ? "ollama+rag" : "rag-guard-fallback",
            model: resolved.model,
            refs: ragEntry.refs,
            guardPassed: guarded.passed,
            guardReason: guarded.reason,
            ragTopicId: ragEntry.id
        };
    } catch {
        return { reply: ragEntry.verifiedAnswer, source: "rag-offline-fallback", model: resolved.model, refs: ragEntry.refs, guardPassed: true, guardReason: null, ragTopicId: ragEntry.id };
    }
}

export async function evaluateChatChallenge(userAnswer, challenge, options = {}) {
    const diag = await evaluateWithASAG(userAnswer, challenge.rubric);
    const feedback = await generateAIFeedback(challenge.question, userAnswer, diag, options);
    const hits = diag.matchedConcepts.join("; ") || "Nenhum";
    const misses = diag.missingConcepts.join("; ") || "Nenhuma";
    const negs = diag.negatedConcepts.length ? `\n⚠️ Equívocos/Negações: ${diag.negatedConcepts.join("; ")}` : "";
    const formattedMessage = `📊 Nota ASAG: ${diag.score}/${diag.maxScore} (${diag.statusAvaliacao})\n✅ Conceitos: ${hits}\n📌 Lacunas: ${misses}${negs}\n\n💬 Tutor: ${feedback}`;
    return { diag, feedback, formattedMessage };
}

function syncChatUI() {
    if (typeof document === "undefined") return;
    const sel = document.getElementById("ai-model-select");
    const saved = readStorage(MODEL_KEY) || DEFAULT_OLLAMA_MODEL;
    if (sel && SUPPORTED_MODELS.includes(saved)) sel.value = saved;
    renderHistory();
}

async function startAI() {
    if (typeof document === "undefined") return;
    const btn = document.getElementById("btn-start-ai");
    const statusText = document.getElementById("ai-status");
    const progressText = document.getElementById("ai-progress-text");
    const sel = document.getElementById("ai-model-select");
    if (btn) btn.disabled = true;

    const chosen = getSelectedModel();
    writeStorage(MODEL_KEY, chosen);
    if (statusText) statusText.innerText = `Detectando Ollama Local (${chosen})...`;

    const resolved = await resolveOllamaModel(chosen);
    if (resolved.online) {
        activeEngineStatus = "ollama";
        if (sel) {
            const matched = SUPPORTED_MODELS.find(m => resolved.model === m || resolved.model.startsWith(`${m}:`));
            if (matched) sel.value = matched;
        }
        if (statusText) statusText.innerText = `🟢 Orbis-4 Pronto (${resolved.model} + RAG Bíblico)!`;
        if (progressText) progressText.innerText = `Modelos detectados: ${resolved.availableModels.join(", ")}`;
    } else {
        activeEngineStatus = "offline-rag";
        if (statusText) statusText.innerText = "🟡 Modo RAG Determinístico Offline (Ollama desconectado)";
        if (progressText) progressText.innerText = "Respostas bíblicas verificadas e Desafio ASAG seguem 100% funcionais.";
    }
    if (btn) btn.disabled = false;
    enableChatInputs();
    renderHistory();
}

function onModelChange(newModel) {
    writeStorage(MODEL_KEY, newModel);
    const statusText = typeof document !== "undefined" ? document.getElementById("ai-status") : null;
    if (statusText && activeEngineStatus === "ollama") {
        statusText.innerText = `🟢 Orbis-4 ativo — modelo selecionado: ${newModel}`;
    }
}

function startDiscursiveChallenge() {
    const challenge = DISCURSIVE_CHALLENGES[challengeCursor++ % DISCURSIVE_CHALLENGES.length];
    activeChallenge = challenge;
    enableChatInputs();
    chatHistory.push({
        role: "assistant",
        label: `🎯 Desafio Discursivo (${challenge.topic})`,
        content: `${challenge.question}\n\nResponda abaixo para receber sua nota determinística ASAG + feedback formativo!`,
        refs: ["Avaliação ASAG Orbis-4"]
    });
    saveHistory();
    renderHistory();
    if (typeof document !== "undefined") {
        const input = document.getElementById("chat-input");
        if (input) { input.placeholder = "Digite sua resposta para o Desafio Discursivo..."; input.focus(); }
    }
}

async function processUserMessage(userMessage) {
    chatHistory.push({ role: "user", content: userMessage });
    saveHistory();
    renderHistory();

    if (/^\/desafio$/i.test(userMessage) || userMessage.toLowerCase() === "desafio discursivo") {
        startDiscursiveChallenge();
        return;
    }
    if (activeChallenge) {
        const challenge = activeChallenge;
        activeChallenge = null;
        const result = await evaluateChatChallenge(userMessage, challenge, { model: getSelectedModel() });
        chatHistory.push({ role: "assistant", label: `Correção Orbis-4 (${getSelectedModel()})`, content: result.formattedMessage, refs: [challenge.topic] });
    } else {
        const res = await askBiblicalMentor(userMessage, { model: getSelectedModel() });
        chatHistory.push({ role: "assistant", label: res.model ? `Elias (${res.model} + RAG)` : "Elias (RAG Determinístico)", content: res.reply, refs: res.refs });
    }
    saveHistory();
    renderHistory();
}

async function sendChatMessage() {
    if (typeof document === "undefined") return;
    const chatInput = document.getElementById("chat-input");
    const btnSend = document.getElementById("btn-send-chat");
    if (!chatInput || !chatInput.value.trim()) return;
    const userMessage = chatInput.value.trim();
    chatInput.value = "";
    chatInput.placeholder = "Pergunte a Elias (Perspectiva ASD)...";
    chatInput.disabled = true;
    if (btnSend) btnSend.disabled = true;
    try { await processUserMessage(userMessage); } finally {
        chatInput.disabled = false;
        if (btnSend) btnSend.disabled = false;
        chatInput.focus();
    }
}

function resetChatHistory() {
    activeChallenge = null;
    chatHistory = [WELCOME_MSG];
    saveHistory();
    renderHistory();
}

async function askSuggestedTopic(questionText) {
    enableChatInputs();
    activeChallenge = null;
    await processUserMessage(questionText);
}

if (typeof document !== "undefined") {
    const root = document.getElementById("content");
    if (root && typeof MutationObserver !== "undefined") {
        new MutationObserver(() => { if (document.getElementById("ai-model-select")) syncChatUI(); }).observe(root, { childList: true });
    }
}

if (typeof window !== "undefined") {
    window.startAI = startAI;
    window.onModelChange = onModelChange;
    window.sendChatMessage = sendChatMessage;
    window.startDiscursiveChallenge = startDiscursiveChallenge;
    window.resetChatHistory = resetChatHistory;
    window.askSuggestedTopic = askSuggestedTopic;
}
