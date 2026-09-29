/**
 * VERBUM — Study Flow Controller
 * Learning path rendering, lesson state machine, question types, AI evaluation.
 */
// ==========================================================================
// JOGO 1: JORNADA DA SABEDORIA (TRILHA COM CURVA SVG DINÂMICA)
// ==========================================================================
function renderLearningPath() {
  const container = document.getElementById("learningPath");
  if (!container) return;
  container.innerHTML = "";

  let activeFound = false;
  let globalLessonIndex = 0;

  BIBLE_CURRICULUM.forEach((unit, uIdx) => {
    const unitHeader = document.createElement("div");
    unitHeader.style.width = "100%";
    unitHeader.style.maxWidth = "520px";
    unitHeader.style.textAlign = "center";
    unitHeader.style.margin = uIdx === 0 ? "0 0 24px 0" : "36px 0 24px 0";
    unitHeader.innerHTML = `
      <div style="font-size: 0.8rem; font-weight: 900; color: var(--gold-primary); text-transform: uppercase; letter-spacing: 1px;">UNIDADE ${uIdx + 1}</div>
      <h3 style="font-size: 1.35rem; font-weight: 900; margin-top: 4px;">${unit.icon} ${unit.title}</h3>
      <p style="font-size: 0.88rem; color: var(--text-secondary); margin-top: 4px;">${unit.desc || ""}</p>
    `;
    container.appendChild(unitHeader);

    unit.lessons.forEach((les) => {
      const isCompleted = game.completedLessons.has(les.id);
      const isCurrent = !isCompleted && !activeFound;
      if (isCurrent) activeFound = true;

      const pattern = ["node-left", "node-center", "node-right", "node-center"];
      const alignClass = pattern[globalLessonIndex % pattern.length];
      globalLessonIndex++;

      const node = document.createElement("button");
      let nodeClasses = `node-btn ${alignClass}`;
      if (isCompleted) nodeClasses += " completed";
      if (isCurrent) nodeClasses += " node-current";

      node.className = nodeClasses;
      node.id = `node_${les.id}`;
      node.title = `${les.title} (${isCompleted ? "Concluída ✓" : (isCurrent ? "Próxima Lição" : "Disponível")})`;

      let badgeHtml = "";
      if (isCurrent) {
        badgeHtml = `<span class="node-badge-next">PRÓXIMO ⚡</span>`;
      }

      node.innerHTML = `
        ${badgeHtml}
        <span>${les.icon}</span>
        <div class="node-title-badge">${les.title}</div>
      `;

      node.onclick = () => startLesson(les);
      container.appendChild(node);
    });
  });

  setTimeout(() => {
    drawTrailSvgCurve();
  }, 100);
}

function drawTrailSvgCurve() {
  const svg = document.getElementById("pathSvgCanvas");
  const container = document.getElementById("learningPath");
  if (!svg || !container) return;

  const nodes = container.querySelectorAll(".node-btn");
  if (nodes.length <= 1) {
    svg.innerHTML = "";
    return;
  }

  const wrapperRect = svg.parentElement.getBoundingClientRect();
  if (wrapperRect.width === 0 || wrapperRect.height === 0) return;

  svg.setAttribute("width", wrapperRect.width);
  svg.setAttribute("height", wrapperRect.height);

  let pathD = "";
  for (let i = 0; i < nodes.length; i++) {
    const rect = nodes[i].getBoundingClientRect();
    const x = rect.left + rect.width / 2 - wrapperRect.left;
    const y = rect.top + rect.height / 2 - wrapperRect.top;

    if (i === 0) {
      pathD += `M ${x} ${y}`;
    } else {
      const prevRect = nodes[i - 1].getBoundingClientRect();
      const prevX = prevRect.left + prevRect.width / 2 - wrapperRect.left;
      const prevY = prevRect.top + prevRect.height / 2 - wrapperRect.top;
      const cp1Y = prevY + (y - prevY) / 2;
      const cp2Y = prevY + (y - prevY) / 2;
      pathD += ` C ${prevX} ${cp1Y}, ${x} ${cp2Y}, ${x} ${y}`;
    }
  }

  svg.innerHTML = `
    <defs>
      <linearGradient id="trailGrad" x1="0%" y1="0%" x2="0%" y2="100%">
        <stop offset="0%" stop-color="#F59E0B" stop-opacity="0.8" />
        <stop offset="100%" stop-color="#D97706" stop-opacity="0.4" />
      </linearGradient>
    </defs>
    <path d="${pathD}" fill="none" stroke="url(#trailGrad)" stroke-width="6" stroke-linecap="round" stroke-dasharray="8 8" />
  `;
}

function startLesson(lesson) {
  if (game.hearts <= 0 && !game.isAdmin) {
    showRichDialog(
      "💔",
      "Vidas Esgotadas",
      "Você não possui corações suficientes no momento.<br><br>Restaure suas vidas no <strong>Perfil</strong> ou use o <strong>Cálice de Águas Vivas</strong> no Mercado!",
      () => {
        document.getElementById("studyJourneyModal").style.display = "none";
      }
    );
    return;
  }

  currentLesson = lesson;
  currentQuestions = [...lesson.questions];
  currentQIndex = 0;
  isAnswerChecked = false;

  document.getElementById("journeyViewWrapper").style.display = "none";
  document.getElementById("quizBody").style.display = "flex";
  document.getElementById("quizFooter").style.display = "block";
  renderCurrentQuestion();
}

function renderCurrentQuestion() {
  const q = currentQuestions[currentQIndex];
  const body = document.getElementById("quizBody");
  const fill = document.getElementById("quizProgressFill");
  const banner = document.getElementById("feedbackBanner");
  const btn = document.getElementById("btnCheckAnswer");

  isAnswerChecked = false;
  selectedOption = null;
  currentOrderedTokens = [];
  currentClozeAnswers = {};
  banner.style.display = "none";
  btn.textContent = "VERIFICAR RESPOSTA";
  btn.disabled = false;

  const progress = (currentQIndex / currentQuestions.length) * 100;
  fill.style.width = progress + "%";

  if (q.type === "choice") {
    let optsHtml = "";
    q.options.forEach((opt, i) => {
      optsHtml += `<div class='luxury-option' tabindex='0' onkeydown='if(event.key==="Enter"||event.key===" ")selectOption(${i})' onclick='selectOption(${i})'>${opt}</div>`;
    });
    body.innerHTML = `<h2 class='q-title'>${q.question}</h2><div class='options-list' id='optionsContainer'>${optsHtml}</div>`;
  } else if (q.type === "open") {
    // Esconder quizBody padrão e footer
    body.style.display = "block"; // We need the body block for the title
    document.getElementById("quizFooter").style.display = "none";
    
    // Clear options, leave title
    body.innerHTML = `<h2 class='q-title'>${q.question}</h2>`;
    
    // Revelar Interação de IA
    const aiInteraction = document.getElementById("aiInteractionArea");
    if (aiInteraction) {
        aiInteraction.style.display = "block";
        const answerInput = document.getElementById("ai-user-answer");
        if (answerInput) {
            answerInput.value = "";
            answerInput.placeholder = `Escreva sua reflexão bíblica baseada na questão acima...`;
        }
        
        // Atrelar o evento do botão de IA
        const btnSubmitAi = document.getElementById("btn-submit-ai");
        if (btnSubmitAi) {
            btnSubmitAi.onclick = handleActionClick;
        }
    }
  }
}

function selectOption(index) {
  if (isAnswerChecked) return;
  selectedOption = index;
  document.querySelectorAll(".luxury-option").forEach((card, i) => {
    card.classList.toggle("selected", i === index);
  });
  game.playChord([587.33], "sine", 0.12);
}

function handleOrderTokenClick(tokenText, elementId) {
  if (isAnswerChecked) return;
  const el = document.getElementById(elementId);
  const target = document.getElementById("orderTargetContainer");
  const placeholder = document.getElementById("orderPlaceholder");
  if (!el || !target) return;

  if (placeholder) placeholder.style.display = "none";
  el.classList.add("used");
  currentOrderedTokens.push({ text: tokenText, sourceId: elementId });

  const tokenEl = document.createElement("div");
  tokenEl.className = "token-pill";
  tokenEl.style.borderColor = "var(--gold-primary)";
  tokenEl.textContent = tokenText;
  tokenEl.onclick = () => {
    if (isAnswerChecked) return;
    tokenEl.remove();
    el.classList.remove("used");
    currentOrderedTokens = currentOrderedTokens.filter(t => t.sourceId !== elementId);
    if (currentOrderedTokens.length === 0 && placeholder) placeholder.style.display = "block";
  };
  target.appendChild(tokenEl);
  game.playChord([659.25], "sine", 0.1);
}

function selectClozeOption(blankId, optValue, btnEl) {
  if (isAnswerChecked) return;
  currentClozeAnswers[blankId] = optValue;
  const blankEl = document.getElementById(`cloze_blank_${blankId}`);
  if (blankEl) {
    blankEl.textContent = optValue;
  }
  btnEl.parentElement.querySelectorAll(".cloze-btn-opt").forEach(b => b.classList.remove("selected"));
  btnEl.classList.add("selected");
  game.playChord([523.25], "sine", 0.1);
}

function handleActionClick() {
  if (!isAnswerChecked) {
    checkAnswer();
  } else {
    advanceQuestion();
  }
}

async function checkAnswer() {
  const q = currentQuestions[currentQIndex];
  const banner = document.getElementById("feedbackBanner");
  const title = document.getElementById("feedbackTitle");
  const text = document.getElementById("feedbackText");
  const breakdownBox = document.getElementById("conceptBreakdownBox");
  const btn = document.getElementById("btnCheckAnswer");

  const registerFSRS = (isCorrect) => {
    try {
      if (!window.Verbum || !window.Verbum.FSRSEngine) return;
      const fsrs = new window.Verbum.FSRSEngine();
      // Use q.id if available, fallback to a sanitized version of the question text
      const qId = q.id || q.question.replace(/\s+/g, "_").slice(0, 64);
      if (!qId) return;
      const raw = localStorage.getItem(`fsrs_${qId}`);
      let state = null;
      if (raw) {
        try { state = JSON.parse(raw); } catch (_) { state = null; }
      }
      // Validate state shape before use
      if (!state || typeof state !== "object" || isNaN(state.interval)) {
        state = fsrs.createInitialState(qId);
      }
      const rating = isCorrect ? window.Verbum.Rating.Good : window.Verbum.Rating.Again;
      const nextState = fsrs.evaluateReview(state, rating);
      // Only save if state looks valid
      if (nextState && !isNaN(nextState.interval)) {
        localStorage.setItem(`fsrs_${qId}`, JSON.stringify(nextState));
      }
    } catch(e) {}
  };


  if (q.type === "choice") {
    if (selectedOption === null) {
      showToast("Selecione uma alternativa antes de continuar!", "error");
      return;
    }
    const isCorrect = selectedOption === q.correctIndex;
    const cards = document.querySelectorAll(".luxury-option");

    game.recordAnswer(isCorrect); registerFSRS(isCorrect);

    if (isCorrect) {
      game.playCorrectSound();
      game.addXP(q.xp || 15);
      triggerHaptic(20);
      cards[selectedOption].classList.add("correct");
      banner.className = "socratic-card correct";
      title.textContent = "Excelente! Resposta Correta 🎉";
      title.style.color = "var(--emerald)";
      text.textContent = "Você compreendeu com precisão a passagem das Sagradas Escrituras.";
    } else {
      game.playWrongSound();
      triggerHaptic([40, 60, 40]);
      const shieldRes = game.loseHeart();
      cards[selectedOption].classList.add("incorrect");
      cards[q.correctIndex].classList.add("correct");
      banner.className = "socratic-card incorrect";
      title.textContent = "Não foi dessa vez 💡";
      title.style.color = "var(--crimson)";
      text.textContent = `A resposta correta segundo as Escrituras é: "${q.options[q.correctIndex]}".` + (shieldRes === "shielded_by_clan" ? " (Protegido pela Tribo de Benjamim!)" : "");
    }
    if (breakdownBox) breakdownBox.style.display = "none";
  } else if (q.type === "order") {
    const isCorrect = currentOrderedTokens.map(t => t.text).join(" ") === q.correctSequence.join(" ");
    game.recordAnswer(isCorrect); registerFSRS(isCorrect);

    if (isCorrect) {
      game.playCorrectSound();
      game.addXP(q.xp || 20);
      banner.className = "socratic-card correct";
      title.textContent = "Versículo Perfeito! 🎉";
      title.style.color = "var(--emerald)";
      text.textContent = "Você memorizou com precisão a ordem das palavras inspiradas.";
    } else {
      game.playWrongSound();
      game.loseHeart();
      banner.className = "socratic-card incorrect";
      title.textContent = "Ordem Incorreta 💡";
      title.style.color = "var(--crimson)";
      text.textContent = `A sequência correta é: "${q.correctSequence.join(" ")}"`;
    }
    if (breakdownBox) breakdownBox.style.display = "none";
  } else if (q.type === "cloze") {
    let allCorrect = true;
    q.blanks.forEach(b => {
      if (currentClozeAnswers[b.id] !== b.correct) allCorrect = false;
    });

    game.recordAnswer(allCorrect);

    if (allCorrect) {
      game.playCorrectSound();
      game.addXP(q.xp || 20);
      banner.className = "socratic-card correct";
      title.textContent = "Texto Sagrado Completo! 🎉";
      title.style.color = "var(--emerald)";
      text.textContent = "Você preencheu com exatidão as palavras chave do versículo.";
    } else {
      game.playWrongSound();
      game.loseHeart();
      banner.className = "socratic-card incorrect";
      title.textContent = "Atenção aos Termos Bíblicos 💡";
      title.style.color = "var(--crimson)";
      text.textContent = "Algumas palavras não correspondem à passagem exata das Escrituras.";
    }
    if (breakdownBox) breakdownBox.style.display = "none";
  } else if (q.type === "open") {
    const input = document.getElementById("ai-user-answer");
    const ans = input ? input.value : "";

    if (!ans.trim() || ans.trim().length < 5) {
      showToast("Digite sua reflexão bíblica com mais detalhes!", "error");
      return;
    }

    const btnAi = document.getElementById("btn-submit-ai");
    if (btnAi) {
        btnAi.textContent = "⏳ ANALISANDO COM IA...";
        btnAi.disabled = true;
    }

    const clan = game.getClan();
    const evalResult = await BiblingoAIEvaluator.evaluateWithGeminiIfAvailable(q, ans, null, clan ? clan.id : "juda");
    
    if (btnAi) {
        btnAi.disabled = false;
        btnAi.textContent = "📖 Avaliar com o Mentor IA";
    }

    // Salva no IndexedDB
    try {
      if (typeof dbService !== "undefined") {
        const questionKey = `${currentLesson.id || "gen"}_q${currentQIndex}`;
        await dbService.saveOpenAnswerLog("user_felipe", questionKey, ans, evalResult);
      }
    } catch (e) {}

    const isHit = evalResult.status === "correct" || evalResult.status === "partial";
    game.recordAnswer(isHit);

    if (evalResult.score >= 10.0) {
      game.recordPerfectAi();
    }

    if (evalResult.status === "correct") {
      game.playCorrectSound();
      game.addXP(q.xp || 25);
      banner.className = "socratic-card correct";
      title.style.color = "var(--emerald)";
    } else if (evalResult.status === "partial") {
      game.playCorrectSound();
      game.addXP(Math.round((q.xp || 25) * 0.7));
      banner.className = "socratic-card partial";
      title.style.color = "var(--gold-primary)";
    } else {
      game.playWrongSound();
      game.loseHeart();
      banner.className = "socratic-card incorrect";
      title.style.color = "var(--crimson)";
    }

    title.textContent = `${evalResult.feedbackTitle} (Nota: ${evalResult.score}/${evalResult.maxScore})`;
    text.textContent = evalResult.feedbackText;

    if (breakdownBox && evalResult.conceptBreakdown && evalResult.conceptBreakdown.length > 0) {
      let bHtml = `<div style="font-size: 0.8rem; font-weight: 800; color: var(--gold-primary); margin-bottom: 6px; text-transform: uppercase;">Conceitos Analisados:</div><div style="display: flex; flex-direction: column; gap: 4px;">`;
      evalResult.conceptBreakdown.forEach(c => {
        if (c.type === "required") {
          const icon = c.isHit ? "✅" : "⏳";
          const color = c.isHit ? "var(--emerald)" : "var(--text-muted)";
          bHtml += `<div style="font-size: 0.82rem; color: ${color};">${icon} ${c.desc}</div>`;
        }
      });
      bHtml += `</div>`;
      breakdownBox.innerHTML = bHtml;
      breakdownBox.style.display = "block";
    }
  }

  banner.style.display = "flex";
  btn.textContent = "CONTINUAR ➔";
  isAnswerChecked = true;
}

function advanceQuestion() {
  currentQIndex++;
  if (currentQIndex < currentQuestions.length) {
    renderCurrentQuestion();
  } else {
    document.getElementById("quizProgressFill").style.width = "100%";

    if (currentLesson.id !== "smart_daily") {
      game.markLessonComplete(currentLesson.id);
      // Grava progresso também no IndexedDB
      try {
        if (typeof dbService !== "undefined") {
          dbService.saveLessonProgress("user_felipe", currentLesson.id, 100);
        }
      } catch (e) {}
    } else {
      game.addXP(50);
    }
    game.playCorrectSound();
    triggerConfetti();
    renderLeaderboard();
    renderAchievements();

    showRichDialog(
      "🎉",
      "Lição Concluída com Glória!",
      `Parabéns! Você concluiu <strong>${currentLesson.title}</strong> com sucesso e conquistou <strong>+50 XP</strong> para o seu clã no Reino!`,
      () => {
        document.getElementById("journeyViewWrapper").style.display = "block";
        document.getElementById("quizBody").style.display = "none";
        document.getElementById("quizFooter").style.display = "none";
        renderLearningPath();
      }
    );
  }
}

