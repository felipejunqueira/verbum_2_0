/**
 * VERBUM — Motor de IA Semântica & Avaliação Socrática
 * Processamento de Linguagem Natural (NLP) em Português com detecção de negações,
 * lematização, dicionário teológico e fallback para Google Gemini API.
 */

class VerbumAIEvaluator {
  static STOP_WORDS = new Set([
    "a", "o", "os", "as", "um", "uma", "uns", "umas", "de", "do", "da", "dos", "das",
    "em", "no", "na", "nos", "nas", "por", "pelo", "pela", "pelos", "pelas", "para", "pra",
    "com", "sem", "sob", "sobre", "tras", "atras", "e", "ou", "mas", "porem", "contudo",
    "todavia", "que", "se", "porque", "pois", "como", "quando", "onde", "quem", "qual",
    "cujo", "este", "esta", "estes", "estas", "esse", "essa", "esses", "essas", "aquele",
    "aquela", "aqueles", "aquelas", "isto", "isso", "aquilo", "meu", "minha", "meus", "minhas",
    "teu", "tua", "teus", "tuas", "seu", "sua", "seus", "suas", "nosso", "nossa", "nossos",
    "nossas", "ele", "ela", "eles", "elas", "eu", "tu", "voce", "voces", "nos", "vos",
    "lhe", "lhes", "me", "te", "se", "ser", "estar", "ter", "haver", "fazer",
    "ir", "vir", "foi", "era", "sera", "seria", "sao", "estava", "estao", "tem",
    "tinha", "tera", "ha", "havia", "muito", "pouco", "mais", "menos", "ja", "ainda", "so",
    "apenas", "tambem", "nem"
  ]);

  static THEOLOGICAL_THESAURUS = {
    "descanso": ["descansar", "repouso", "repousar", "parar", "cessar", "folga", "recarregar", "renovacao", "renovar", "alivio", "tranquilidade", "refrigerio", "sabado", "shabbat", "pausa"],
    "repouso": ["descanso", "descansar", "repousar", "parar", "cessar", "folga", "recarregar", "renovar", "refrigerio", "alivio"],
    "soberania": ["autoridade", "dominio", "supremacia", "poder", "reinado", "governo", "senhorio", "majestade", "criador", "santo", "sagrado", "consagracao", "consagrar", "honra"],
    "consagracao": ["consagrar", "santificar", "santificacao", "sagrado", "santo", "adoracao", "adorar", "culto", "comunhao", "dedicar", "dedicacao", "separado", "tempo de deus"],
    "criador": ["deus", "senhor", "eterno", "pai", "altissimo", "onipotente", "criacao", "criar", "arquiteto", "origem", "autor"],
    "deus": ["senhor", "pai", "criador", "eterno", "altissimo", "onipotente", "yahweh", "jeova", "divino", "divindade"],
    "homem": ["humano", "humanidade", "pessoa", "pessoas", "criatura", "ser humano", "homens", "nos"],
    "vitoria": ["vencer", "triunfo", "triunfar", "conquista", "conquistar", "derrota", "derrotar", "esmagar", "superar", "prevalecer"],
    "jesus": ["cristo", "messias", "salvador", "redentor", "descendente", "filho de deus", "cordeiro", "verbo"],
    "perdao": ["perdoar", "misericordia", "graca", "amor", "acolhimento", "acolher", "reconciliacao", "reconciliar", "remissao", "absolvicao"],
    "graca": ["favor", "misericordia", "amor", "incondicional", "perdao", "benevolencia", "bondade", "generosidade", "acolhimento"],
    "arrependimento": ["arrepender", "conversao", "converter", "mudanca", "retorno", "voltar", "reconhecer", "humildade"],
    "salvacao": ["salvar", "redencao", "resgate", "libertacao", "libertar", "vida eterna", "restauracao", "restaurar"],
    "confianca": ["fe", "crer", "acreditar", "seguranca", "fidelidade", "esperanca", "refugio", "entrega"],
    "protecao": ["cuidado", "guarda", "defesa", "escudo", "amparo", "livramento", "provisao", "sustento"],
    "cuidado": ["zelo", "atencao", "amor", "provisao", "pastoreio", "guiar", "pastor", "alimentar"]
  };

  static normalize(text) {
    if (!text || typeof text !== "string") return "";
    return text
      .toLowerCase()
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .replace(/[^\w\s]/g, " ")
      .replace(/\s+/g, " ")
      .trim();
  }

  static stem(word) {
    if (!word || word.length <= 3) return word;
    let w = word.toLowerCase();

    if (w.endsWith("s") && !w.endsWith("is") && !w.endsWith("us") && !w.endsWith("os")) {
      w = w.slice(0, -1);
    }

    const suffixes = [
      "amentos", "amento", "imentos", "imento", "acoes", "acao", "ismos", "ismo",
      "istas", "ista", "ezas", "eza", "idades", "idade", "âncias", "ancia",
      "encias", "encia", "ativos", "ativo", "ativas", "ativa", "aveis", "avel",
      "iveis", "ivel", "assem", "essem", "issem", "ariam", "eriam",
      "iriam", "ando", "endo", "indo", "adas", "ados",
      "ada", "ado", "aram", "eram", "iram", "ara", "era", "ira", "avam",
      "ava", "iam", "ia", "asse", "esse", "isse", "ou", "eu", "iu", "ar", "er", "ir"
    ];

    for (const suf of suffixes) {
      if (w.length > suf.length + 3 && w.endsWith(suf)) {
        return w.slice(0, -suf.length);
      }
    }
    return w;
  }

  static extractKeywords(text) {
    const clean = this.normalize(text);
    if (!clean) return { tokens: [], stems: [], rawTokens: [], rawText: "" };

    const rawTokens = clean.split(" ").filter(t => t.length >= 2 && !this.STOP_WORDS.has(t));
    const tokenSet = new Set();
    const stemSet = new Set();

    for (const t of rawTokens) {
      tokenSet.add(t);
      const st = this.stem(t);
      stemSet.add(st);

      if (this.THEOLOGICAL_THESAURUS[t]) {
        for (const syn of this.THEOLOGICAL_THESAURUS[t]) {
          const normSyn = this.normalize(syn);
          tokenSet.add(normSyn);
          stemSet.add(this.stem(normSyn));
        }
      }
    }

    return {
      tokens: Array.from(tokenSet),
      stems: Array.from(stemSet),
      rawTokens: rawTokens,
      rawText: clean
    };
  }

  static evaluateConceptMatch(studentKw, concept) {
    const studentTokens = studentKw.tokens;
    const studentStems = studentKw.stems;
    const studentRaw = studentKw.rawText;

    const targets = [concept.desc, ...(concept.examples || [])];
    let maxMatchRatio = 0;
    let matchedKeywords = [];

    for (const target of targets) {
      const targetKw = this.extractKeywords(target);
      if (targetKw.tokens.length === 0) continue;

      let hits = 0;
      let matchedInThisTarget = [];

      for (const tToken of targetKw.tokens) {
        const tStem = this.stem(tToken);

        if (studentRaw.includes(tToken) || studentTokens.includes(tToken)) {
          hits += 1.0;
          matchedInThisTarget.push(tToken);
          continue;
        }

        if (studentStems.includes(tStem)) {
          hits += 0.95;
          matchedInThisTarget.push(tToken);
          continue;
        }

        const syns = this.THEOLOGICAL_THESAURUS[tToken] || [];
        let synMatched = false;
        for (const syn of syns) {
          const normSyn = this.normalize(syn);
          if (studentRaw.includes(normSyn) || studentTokens.includes(normSyn) || studentStems.includes(this.stem(normSyn))) {
            hits += 0.90;
            matchedInThisTarget.push(tToken + " (via " + syn + ")");
            synMatched = true;
            break;
          }
        }
        if (synMatched) continue;

        for (const sToken of studentTokens) {
          if (this.isFuzzyMatch(sToken, tToken)) {
            hits += 0.85;
            matchedInThisTarget.push(tToken);
            break;
          }
        }
      }

      const ratio = targetKw.tokens.length > 0 ? (hits / targetKw.tokens.length) : 0;
      if (ratio > maxMatchRatio) {
        maxMatchRatio = ratio;
        matchedKeywords = matchedInThisTarget;
      }
    }

    return {
      isMatched: maxMatchRatio >= 0.48,
      matchStrength: Math.min(1.0, maxMatchRatio),
      matchedKeywords: matchedKeywords
    };
  }

  static isFuzzyMatch(a, b) {
    if (!a || !b) return false;
    if (Math.abs(a.length - b.length) > 2) return false;
    if (a === b) return true;
    if (a.length >= 5 && b.length >= 5) {
      if (a.startsWith(b.slice(0, 4)) || b.startsWith(a.slice(0, 4))) return true;
    }
    return false;
  }

  static evaluateOpenAnswer(question, studentAnswer, clanId = "juda") {
    const rubric = question.rubric || { maxScore: 10.0, requiredConcepts: [], misconceptions: [] };
    const ans = (studentAnswer || "").trim();
    const studentKw = this.extractKeywords(ans);

    if (!ans || ans.length < 8 || studentKw.rawTokens.length < 2) {
      return {
        score: 0,
        maxScore: rubric.maxScore,
        percentage: 0,
        status: "incorrect",
        feedbackTitle: "Resposta Muito Curta ✍️",
        feedbackText: "Escreva sua reflexão bíblica em uma frase mais completa para que o tutor de IA possa avaliar seus argumentos!",
        conceptBreakdown: []
      };
    }

    // Detecção de negação pura ou resposta sarcástica/negativa (ex: "não sei", "nada a ver", "não acho")
    const normAns = this.normalize(ans);
    const negativeSentences = ["nao sei", "nao lembro", "nao existe", "nada a ver", "porque sim", "tanto faz", "bobagem", "nao acredito", "nao acho"];
    const containsNegation = negativeSentences.some(neg => normAns.includes(neg));
    if (containsNegation && (normAns.split(" ").length < 12 || normAns.includes("nao sei") || normAns.includes("nao acho"))) {
      return {
        score: 0,
        maxScore: rubric.maxScore,
        percentage: 0,
        status: "incorrect",
        feedbackTitle: "Reflexão Incompleta 💡",
        feedbackText: "Sua resposta expressa dúvida ou negação. Procure refletir sobre o significado sagrado da passagem proposta.",
        conceptBreakdown: []
      };
    }

    let conceptBreakdown = [];
    let reqEarnedWeight = 0;
    let totalReqWeight = 0;
    let reqHits = [];

    // 1. Avalia Conceitos Obrigatórios
    for (const req of (rubric.requiredConcepts || [])) {
      totalReqWeight += req.weight;
      const match = this.evaluateConceptMatch(studentKw, req);
      const earned = match.isMatched ? (req.weight * Math.max(0.6, match.matchStrength)) : 0;
      reqEarnedWeight += earned;

      conceptBreakdown.push({
        id: req.id,
        desc: req.desc,
        type: "required",
        isHit: match.isMatched,
        strength: match.matchStrength,
        matchedKeywords: match.matchedKeywords
      });

      if (match.isMatched) {
        reqHits.push(req);
      }
    }

    // 2. Avalia Conceitos Parciais / Bônus
    let partEarnedWeight = 0;
    let partHits = [];
    for (const part of (rubric.partialConcepts || [])) {
      const match = this.evaluateConceptMatch(studentKw, part);
      if (match.isMatched) {
        const earned = part.weight * match.matchStrength;
        partEarnedWeight += earned;
        partHits.push(part);
        conceptBreakdown.push({
          id: part.id,
          desc: part.desc,
          type: "partial",
          isHit: true,
          strength: match.matchStrength
        });
      }
    }

    // 3. Avalia Equívocos Teológicos / Misconceptions
    let misPenalty = 0;
    let misHits = [];
    for (const mis of (rubric.misconceptions || [])) {
      const explicitExamples = mis.examples && mis.examples.length > 0 ? mis.examples : [];
      let isMisconceptionTriggered = false;

      for (const ex of explicitExamples) {
        const normEx = this.normalize(ex);
        if (normEx && studentKw.rawText.includes(normEx)) {
          isMisconceptionTriggered = true;
          break;
        }
      }

      if (isMisconceptionTriggered) {
        misPenalty += Math.abs(mis.weight);
        misHits.push(mis);
        conceptBreakdown.push({
          id: mis.id,
          desc: mis.desc,
          type: "misconception",
          isHit: true
        });
      }
    }

    if (totalReqWeight === 0) totalReqWeight = 10.0;

    // Cálculo da Pontuação Final
    let rawScore = ((reqEarnedWeight + partEarnedWeight - misPenalty) / totalReqWeight) * rubric.maxScore;
    
    // Bonificação por riqueza argumentativa
    if (reqHits.length > 0 && ans.split(" ").length >= 10) {
      rawScore += 0.5;
    }

    // Bônus de Clã Naftali: +0.5 de Nota pela Eloquência Sagrada
    if (clanId === "naftali") {
      rawScore += 0.5;
    }

    let finalScore = Math.max(0, Math.min(rubric.maxScore, rawScore));
    let percentage = (finalScore / rubric.maxScore) * 100;

    let status = percentage >= 70 ? "correct" : (percentage >= 40 ? "partial" : "incorrect");
    let feedbackTitle = status === "correct" 
      ? "Excelente Compreensão Teológica! 🎉" 
      : (status === "partial" ? "Bom Raciocínio! Quase Completo ✨" : "Vamos Refletir Juntos 💡");

    // Construção do Micro-Feedback Formativo Socrático
    let feedbackText = "";
    if (percentage >= 75) {
      feedbackText = `Parabéns! Sua reflexão abordou com precisão os princípios fundamentais: ${reqHits.map(r => r.desc).join(" e ")}. Excelente discernimento bíblico!`;
    } else if (percentage >= 40) {
      if (reqHits.length > 0) {
        feedbackText = `Muito bem! Você identificou corretamente que ${reqHits[0].desc}. `;
      } else if (partHits.length > 0) {
        feedbackText = `Boa reflexão! Sua menção a ${partHits[0].desc} aponta na direção certa. `;
      } else {
        feedbackText = `Você começou bem o seu raciocínio! `;
      }

      if (misHits.length > 0) {
        feedbackText += `Atenção: evite a interpretação de que ${misHits[0].desc}. `;
      }

      const missingReq = (rubric.requiredConcepts || []).find(r => !reqHits.includes(r));
      if (missingReq) {
        feedbackText += `💡 Dica do Tutor: para alcançar a nota máxima, lembre-se também de destacar ${missingReq.desc}.`;
      }
    } else {
      if (misHits.length > 0) {
        feedbackText = `Atenção ao seguinte equívoco: ${misHits[0].desc}. `;
      } else {
        feedbackText = `Sua resposta foi registrada, mas ainda não tocou nos pontos centrais deste versículo. `;
      }
      if (rubric.requiredConcepts && rubric.requiredConcepts.length > 0) {
        feedbackText += `💡 Dica de reflexão: pense em como a passagem ensina sobre "${rubric.requiredConcepts[0].desc}". Tente desenvolver esse aspecto!`;
      }
    }

    return {
      score: Math.round(finalScore * 10) / 10,
      maxScore: rubric.maxScore,
      percentage: Math.round(percentage),
      status: status,
      feedbackTitle: feedbackTitle,
      feedbackText: feedbackText,
      conceptBreakdown: conceptBreakdown,
      activatedConcepts: reqHits.map(r => r.id),
      detectedMisconceptions: misHits.map(m => m.id),
      timestamp: new Date().toISOString()
    };
  }

  static async evaluateWithGeminiIfAvailable(question, studentAnswer, apiKey = null, clanId = "juda") {
    const key = apiKey || localStorage.getItem("biblingo_gemini_api_key");
    if (!key) {
      return this.evaluateOpenAnswer(question, studentAnswer, clanId);
    }

    try {
      const prompt = `Você é um tutor de teologia e estudos bíblicos do app VERBUM.
Avalie a seguinte resposta do aluno para a pergunta bíblica com base na rubrica.
Retorne ESTRITAMENTE um JSON no formato:
{
  "score": <número de 0.0 a 10.0>,
  "status": "<correct | partial | incorrect>",
  "feedbackTitle": "<título encorajador com emoji>",
  "feedbackText": "<micro-feedback formativo socrático em português>"
}

Pergunta: "${question.question}"
Rubrica: ${JSON.stringify(question.rubric)}
Resposta do Aluno: "${studentAnswer}"`;

      const response = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${key}`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents: [{ parts: [{ text: prompt }] }],
          generationConfig: { responseMimeType: "application/json" }
        })
      });

      if (!response.ok) throw new Error("Gemini API request failed");
      const data = await response.json();
      const rawText = data.candidates?.[0]?.content?.parts?.[0]?.text;
      const parsed = JSON.parse(rawText);

      return {
        score: Math.min(question.rubric.maxScore, Math.max(0, parsed.score || 0)),
        maxScore: question.rubric.maxScore,
        percentage: Math.round((parsed.score / question.rubric.maxScore) * 100),
        status: parsed.status || "correct",
        feedbackTitle: parsed.feedbackTitle || "Avaliação do Tutor IA 🕊️",
        feedbackText: parsed.feedbackText,
        engine: "Gemini 1.5 Flash (Cloud)",
        timestamp: new Date().toISOString()
      };
    } catch (e) {
      console.warn("[VerbumAIEvaluator] Fallback para motor semântico on-device:", e);
      return this.evaluateOpenAnswer(question, studentAnswer, clanId);
    }
  }
}

if (typeof module !== "undefined" && module.exports) {
  module.exports = { VerbumAIEvaluator };
}
