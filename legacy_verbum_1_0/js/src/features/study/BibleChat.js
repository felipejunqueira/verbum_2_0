// ==========================================================================
// ABA: ESTUDO BÍBLICO COM IA (CHAT LLAMA)
// ==========================================================================
function formatMarkdownToHTML(text) {
  if (!text) return "";
  let html = text
    .replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>')
    .replace(/\*(.*?)\*/g, '<em>$1</em>')
    .replace(/^> (.*$)/gim, '<blockquote style="border-left: 3px solid var(--gold-primary); margin: 6px 0; padding: 4px 10px; background: rgba(245,158,11,0.08); border-radius: 4px; font-style: italic;">$1</blockquote>')
    .replace(/^- (.*$)/gim, '<li style="margin-left: 18px; margin-bottom: 4px;">$1</li>')
    .replace(/\n\n/g, '<br><br>')
    .replace(/\n/g, '<br>');
  return html;
}

function renderChatHistory() {
  const container = document.getElementById("chatMessagesContainer");
  if (!container) return;
  container.innerHTML = "";

  bibleChat.chatHistory.forEach(msg => {
    const bubble = document.createElement("div");
    bubble.className = `chat-bubble ${msg.sender}`;
    if (msg.sender === "user") {
      bubble.textContent = msg.text; // Anti-XSS Sanitization
    } else {
      bubble.innerHTML = formatMarkdownToHTML(msg.text);
    }
    container.appendChild(bubble);
  });

  container.scrollTop = container.scrollHeight;
}

async function handleSendChatMessage() {
  const input = document.getElementById("bibleChatInput");
  const text = input ? input.value.trim() : "";
  if (!text) return;

  input.value = "";
  renderChatHistory();

  const container = document.getElementById("chatMessagesContainer");
  const typingBubble = document.createElement("div");
  typingBubble.className = "chat-bubble ai";
  typingBubble.id = "chatTypingIndicator";
  typingBubble.innerHTML = "🕊️ <em>O Tutor Bíblico está consultando as Escrituras...</em>";
  container.appendChild(typingBubble);
  container.scrollTop = container.scrollHeight;

  await bibleChat.askQuestion(text);
  
  const indicator = document.getElementById("chatTypingIndicator");
  if (indicator) indicator.remove();

  game.playCorrectSound();
  renderChatHistory();
}

function askQuickTopic(topic) {
  const input = document.getElementById("bibleChatInput");
  if (input) input.value = topic;
  handleSendChatMessage();
}

document.getElementById("btnClearChatHistory")?.addEventListener("click", () => {
  bibleChat.clearHistory();
  renderChatHistory();
  showToast("Conversa limpa com sucesso!", "success");
});
