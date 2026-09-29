/**
 * VERBUM — Motor de Estudo Bíblico com IA (Tutor Teológico / Llama Engine)
 * Chat conversacional focado exclusivamente nas Sagradas Escrituras,
 * fundamentado em versículos bíblicos com suporte a Llama (Ollama local), Gemini e Motor On-Device.
 */

class BibleChatEngine {
  constructor() {
    this.storageKey = "verbum_bible_chat_history_v1";
    this.chatHistory = this.loadHistory();
    this.llamaEndpoint = localStorage.getItem("verbum_llama_endpoint") || "http://localhost:11434/api/generate";
    this.llamaModel = localStorage.getItem("verbum_llama_model") || "llama3";
    this.maxStoredMessages = 60; // Evita overflow no LocalStorage
  }

  loadHistory() {
    const saved = localStorage.getItem(this.storageKey);
    if (saved) {
      try {
        const parsed = JSON.parse(saved);
        if (Array.isArray(parsed) && parsed.length > 0) {
          return parsed;
        }
      } catch (e) {}
    }
    return [
      {
        sender: "ai",
        text: "Paz seja convosco! Sou o seu **Tutor Teológico do VERBUM**. Pergunte qualquer dúvida sobre as Sagradas Escrituras, profecias, parábolas ou doutrinas bíblicas. Como posso auxiliar seu estudo hoje?",
        timestamp: new Date().toISOString()
      }
    ];
  }

  saveHistory() {
    // Rotação: mantém apenas as últimas 60 mensagens
    if (this.chatHistory.length > this.maxStoredMessages) {
      this.chatHistory = this.chatHistory.slice(-this.maxStoredMessages);
    }
    localStorage.setItem(this.storageKey, JSON.stringify(this.chatHistory));
  }

  clearHistory() {
    this.chatHistory = [
      {
        sender: "ai",
        text: "Paz seja convosco! O histórico foi limpo. O que você gostaria de pesquisar nas Escrituras?",
        timestamp: new Date().toISOString()
      }
    ];
    this.saveHistory();
  }

  async askQuestion(userMessage) {
    const userMsgObj = {
      sender: "user",
      text: userMessage.trim(),
      timestamp: new Date().toISOString()
    };
    this.chatHistory.push(userMsgObj);

    let aiResponseText = "";

    // 1. Tenta Llama Local / Ollama se configurado
    const tryLlama = localStorage.getItem("verbum_use_llama") === "true";

    if (tryLlama) {
      try {
        aiResponseText = await this.queryLlamaApi(userMessage);
      } catch (err) {
        console.warn("[BibleChat] Llama query failed (possível CORS ou offline), tentando fallback:", err);
      }
    }

    // 2. Tenta Google Gemini API se chave estiver cadastrada
    const geminiKey = localStorage.getItem("biblingo_gemini_api_key");
    if (!aiResponseText && geminiKey) {
      try {
        aiResponseText = await this.queryGeminiApi(userMessage, geminiKey);
      } catch (err) {
        console.warn("[BibleChat] Gemini query failed, usando motor bíblico on-device:", err);
      }
    }

    // 3. Fallback: Motor Teológico On-Device Especializado
    if (!aiResponseText) {
      aiResponseText = this.generateOnDeviceTheologicalResponse(userMessage);
    }

    const aiMsgObj = {
      sender: "ai",
      text: aiResponseText,
      timestamp: new Date().toISOString()
    };
    this.chatHistory.push(aiMsgObj);
    this.saveHistory();

    return aiMsgObj;
  }

  async queryLlamaApi(prompt) {
    const systemInstruction = "Você é um sábio e acolhedor tutor de teologia e estudos bíblicos do app VERBUM. Responda com amor, reverência e profundidade, citando sempre passagens e versículos bíblicos (livro, capítulo e versículo) para fundamentar cada ponto. Mantenha fidelidade aos ensinamentos bíblicos da Criação, do Sábado sagrado, da Graça de Cristo, do Santuário e da Segunda Vinda. Responda em português claro e formatado em tópicos.";
    
    const response = await fetch(this.llamaEndpoint, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        model: this.llamaModel,
        prompt: `${systemInstruction}\n\nPergunta do Estudante da Bíblia: ${prompt}\n\nResposta do Tutor Bíblico:`,
        stream: false
      })
    });

    if (!response.ok) throw new Error("Llama API offline");
    const data = await response.json();
    return data.response || data.text;
  }

  async queryGeminiApi(prompt, apiKey) {
    const systemPrompt = "Você é um sábio tutor de teologia e estudos bíblicos do app VERBUM. Explique com profundidade bíblica, clareza e acolhimento, citando sempre capítulos e versículos bíblicos exatos (com suas referências). Destaque o amor de Deus, a graça salvadora de Cristo, a autoridade da Palavra e a esperança profética.";

    const response = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${apiKey}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({
        contents: [
          { role: "user", parts: [{ text: `${systemPrompt}\n\nPergunta do Estudante da Bíblia: "${prompt}"` }] }
        ]
      })
    });

    if (!response.ok) throw new Error("Gemini API error");
    const data = await response.json();
    return data.candidates?.[0]?.content?.parts?.[0]?.text || "";
  }

  generateOnDeviceTheologicalResponse(prompt) {
    const q = prompt.toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");

    // 1. O SÁBADO SAGRADO
    if (q.includes("sabado") || q.includes("dia de descanso") || q.includes("quarto mandamento") || q.includes("guardar")) {
      return `📖 **O Sábado na Perspectiva Bíblica**

O Sábado é apresentado nas Sagradas Escrituras como um memorial perpétuo da Criação e um símbolo de comunhão íntima com Deus:

1. **Origem na Criação:** Instituído no Éden antes da entrada do pecado, quando Deus descansou, abençoou e santificou o sétimo dia (*Gênesis 2:1-3*).
2. **Nos Dez Mandamentos:** Gravado pelo próprio dedo de Deus: *"Lembra-te do dia do sábado, para o santificar... porque em seis dias fez o Senhor os céus e a terra..."* (*Êxodo 20:8-11*).
3. **Exemplo de Jesus e Apóstolos:** Cristo afirmou que *"o sábado foi feito por causa do homem, e não o homem por causa do sábado; assim o Filho do Homem é Senhor também do sábado"* (*Marcos 2:27-28*), mantendo o costume de congregar aos sábados (*Lucas 4:16*), prática continuada pelos apóstolos (*Atos 17:2*).
4. **Na Nova Terra:** A Bíblia revela que o sábado continuará sendo celebrado na eternidade (*Isaías 66:22-23*).

💡 *Reflexão:* O sábado é um presente divino de descanso físico, restauração espiritual e comunhão com o Criador!`;
    }

    // 2. ESTADO DOS MORTOS E RESSURREIÇÃO
    if (q.includes("morte") || q.includes("mortos") || q.includes("alma") || q.includes("vida apos a morte") || q.includes("morre")) {
      return `📖 **A Morte e a Esperança da Ressurreição segundo a Bíblia**

A Bíblia descreve a morte não como uma passagem imediata para outro plano consciente, mas como um sono tranquilo até o dia do retorno de Cristo:

1. **O Fôlego de Vida:** O ser humano é a união do pó da terra com o fôlego de vida soprado por Deus (*Gênesis 2:7*). Na morte, o fôlego retorna a Deus e o corpo volta ao pó (*Eclesiastes 12:7*).
2. **Inconsciência na Morte:** *"Pois os vivos sabem que hão de morrer, mas os mortos não sabem coisa nenhuma..."* (*Eclesiastes 9:5-6, 10; Salmos 146:4*).
3. **O 'Sono' segundo Jesus:** Ao falar sobre Lázaro, Jesus declarou: *"Nosso amigo Lázaro dorme, mas vou despertá-lo do sono"* (*João 11:11-14*).
4. **A Bendita Esperança:** A recompensa e a imortalidade serão concedidas no Dia da Ressurreição, quando a trombeta soará e os mortos em Cristo ressuscitarão primeiro (*1 Tessalonicenses 4:13-18; 1 Coríntios 15:51-55*).

🕊️ *Esperança:* A morte foi vencida na cruz por Jesus, e Ele tem as chaves da morte e da vida eterna (*Apocalipse 1:18*)!`;
    }

    // 3. SEGUNDA VINDA DE CRISTO
    if (q.includes("segunda vinda") || q.includes("volta de jesus") || q.includes("fim do mundo") || q.includes("arrebatamento") || q.includes("apocalipse")) {
      return `📖 **A Gloriosa Segunda Vinda de Jesus**

O retorno de Cristo é o clímax de toda a promessa bíblica:

1. **Visível e Literal:** Não será secreta nem invisível. *"Eis que vem com as nuvens, e todo olho o verá"* (*Apocalipse 1:7; Mateus 24:27*).
2. **Com Poder e Glória:** Ele virá acompanhado por todos os anjos celestiais com voz de arcanjo e trombeta de Deus (*Mateus 25:31; 1 Tessalonicenses 4:16*).
3. **A Promessa Pessoal de Jesus:** *"Na casa de meu Pai há muitas moradas... e quando eu for e vos preparar lugar, voltarei e vos receberei para mim mesmo"* (*João 14:1-3*).
4. **Sinais dos Tempos:** Jesus nos exortou a vigiar e orar, reconhecendo os sinais nos céus e na terra (*Mateus 24:3-14*).

👑 *Marana tha:* "Ora, vem, Senhor Jesus!" (*Apocalipse 22:20*).`;
    }

    // 4. SANTUÁRIO E PROFECIAS DE DANIEL
    if (q.includes("santuario") || q.includes("daniel") || q.includes("2300") || q.includes("profecia") || q.includes("expiacao")) {
      return `📖 **O Santuário e as Profecias de Daniel**

O Santuário terrestre construído por Moisés era uma cópia ilustrativa do verdadeiro Santuário Celestial:

1. **O Cordeiro de Deus:** O sacrifício diário apontava para Jesus, o Cordeiro que tira o pecado do mundo (*João 1:29; Hebreus 9:11-14*).
2. **Ministério Sacerdotal de Cristo:** Jesus é o nosso Sumo Sacerdote no Santuário Celeste, intercedendo continuamente por nós (*Hebreus 8:1-2; 7:25*).
3. **A Profecia das 2.300 Tardes e Manhãs:** Em *Daniel 8:14*, é profetizado: *"Até duas mil e trezentas tardes e manhãs; e o santuário será purificado"*, apontando para a fase final do juízo e purificação celestial.
4. **A Graça no Juízo:** Para aqueles que estão em Cristo Jesus, o juízo não é motivo de terror, mas de justificação e vindicação (*Romanos 8:1; Apocalipse 14:6-7*).

✨ *Certeza:* Em Jesus, temos pleno perdão, acolhimento e um Advogado fiel diante do trono do Pai!`;
    }

    // 5. SALVAÇÃO PELA GRAÇA E FÉ
    if (q.includes("salvacao") || q.includes("graca") || q.includes("perdao") || q.includes("fe") || q.includes("obras")) {
      return `📖 **Salvação: Pura Graça por Meio da Fé**

As Escrituras são cristalinas sobre como somos reconciliados com Deus:

1. **Dom Gratuito:** *"Porque pela graça sois salvos, por meio da fé; e isto não vem de vós, é dom de Deus. Não vem das obras, para que ninguém se glorie"* (*Efésios 2:8-9*).
2. **Amor Incondicional do Pai:** *"Porque Deus amou o mundo de tal maneira que deu o seu Filho unigênito, para que todo aquele que nele crê não pereça, mas tenha a vida eterna"* (*João 3:16*).
3. **O Papel das Obras:** As boas obras não compram a salvação, mas são o fruto genuíno e a manifestação de amor e gratidão de um coração transformado (*Tiago 2:17-18; João 14:15*).
4. **Justificação Plena:** Em Cristo somos declarados justos e adotados como filhos amados (*Romanos 5:1; 1 João 3:1*).

🕊️ *Mensagem do Evangelho:* Venha a Jesus como você está; Ele perdoa, renova e concede vida abundante!`;
    }

    // 6. RESPOSTA GERAL SOBRE OUTRAS DÚVIDAS BÍBLICAS
    return `📖 **Compreensão das Sagradas Escrituras**

Sua pergunta sobre *"**${prompt}**"* toca em princípios fundamentais da Revelação Divina:

1. **A Bíblia como Guia Supremo:** *"Toda a Escritura é inspirada por Deus e útil para o ensino, para a repreensão, para a correção, para a educação na justiça"* (*2 Timóteo 3:16*).
2. **Luz para a Caminhada:** *"Lâmpada para os meus pés é tua palavra e luz, para o meu caminho"* (*Salmos 119:105*).
3. **O Espírito Santo como Mestre:** Jesus prometeu que o Consolador nos guiaria a toda a verdade (*João 16:13*).

💡 *Sugestão de Estudo:* Você pode aprofundar este tema orando e lendo diretamente os Evangelhos e as Epístolas. Se desejar, faça uma pergunta específica sobre versículos, personagens ou profecias!`;
  }
}

if (typeof module !== "undefined" && module.exports) {
  module.exports = { BibleChatEngine };
}
