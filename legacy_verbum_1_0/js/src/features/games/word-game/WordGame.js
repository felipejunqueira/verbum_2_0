// ==========================================================================
// JOGO 3: PALAVRA SAGRADA (WORD GAME)
// ==========================================================================
function startWordGameSession() {
  currentWordIndex = 0;
  document.getElementById("wordGameModal").style.display = "flex";
  renderWordChallenge();
}

function renderWordChallenge() {
  const challenge = WORD_CHALLENGES_DATABASE[currentWordIndex];
  currentWordTyped = [];
  usedKeyButtons = [];

  document.getElementById("wordRefTag").textContent = `${challenge.category ? challenge.category.toUpperCase() + " • " : ""}${challenge.verseRef}`;
  document.getElementById("wordIncompleteVerse").textContent = challenge.incompleteVerse;

  const slotsContainer = document.getElementById("wordSlotsRow");
  slotsContainer.className = "word-slots-row";
  slotsContainer.innerHTML = "";
  for (let i = 0; i < challenge.targetWord.length; i++) {
    const slot = document.createElement("div");
    slot.className = "word-slot";
    slot.id = "wslot_" + i;
    slotsContainer.appendChild(slot);
  }

  const keyboardContainer = document.getElementById("wordKeyboardGrid");
  keyboardContainer.innerHTML = "";

  const alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
  let letterPool = challenge.targetWord.split("");
  while (letterPool.length < 12) {
    const rL = alphabet[Math.floor(Math.random() * alphabet.length)];
    letterPool.push(rL);
  }
  letterPool.sort(() => Math.random() - 0.5);

  letterPool.forEach(letter => {
    const key = document.createElement("button");
    key.className = "key-tile";
    key.textContent = letter;
    key.onclick = () => typeWordLetter(letter, key);
    keyboardContainer.appendChild(key);
  });
}

function typeWordLetter(letter, btnElement) {
  const challenge = WORD_CHALLENGES_DATABASE[currentWordIndex];
  if (currentWordTyped.length < challenge.targetWord.length) {
    const slotIndex = currentWordTyped.length;
    currentWordTyped.push(letter);
    usedKeyButtons.push(btnElement);

    if (btnElement) {
      btnElement.classList.add("used");
    }

    const slot = document.getElementById("wslot_" + slotIndex);
    if (slot) {
      slot.textContent = letter;
      slot.classList.add("filled");
    }
    game.playChord([659.25], "sine", 0.1);
  }
}

function backspaceWordLetter() {
  if (currentWordTyped.length > 0) {
    const slotIndex = currentWordTyped.length - 1;
    currentWordTyped.pop();
    const lastBtn = usedKeyButtons.pop();

    if (lastBtn) {
      lastBtn.classList.remove("used");
    }

    const slot = document.getElementById("wslot_" + slotIndex);
    if (slot) {
      slot.textContent = "";
      slot.classList.remove("filled");
    }
    game.playChord([392.00], "sine", 0.1);
  }
}

function verifyWordAnswer() {
  const challenge = WORD_CHALLENGES_DATABASE[currentWordIndex];
  const typedWord = currentWordTyped.join("");

  if (typedWord === challenge.targetWord) {
    game.playCorrectSound();
    game.addXP(challenge.xp);
    game.recordWordSolved();
    triggerHaptic(20);
    triggerConfetti();
    renderAchievements();

    const isLast = currentWordIndex === WORD_CHALLENGES_DATABASE.length - 1;
    if (isLast) {
      game.addXP(50);
      showRichDialog(
        "🏆",
        "Mestre da Palavra Sagrada!",
        `Espetacular! Você desvendou todas as palavras sagradas e conquistou <strong>+50 XP de Bônus</strong>!`,
        () => {
          currentWordIndex = 0;
          document.getElementById("wordGameModal").style.display = "none";
        }
      );
    } else {
      showRichDialog(
        "✨",
        "Palavra Sagrada Desvendada!",
        `Perfeito! A palavra correta era <strong>${challenge.targetWord}</strong>.<br><br>Você conquistou <strong>+${challenge.xp} XP</strong>!`,
        () => {
          currentWordIndex++;
          renderWordChallenge();
        }
      );
    }
  } else {
    game.playWrongSound();
    triggerHaptic([40, 60, 40]);
    const slots = document.getElementById("wordSlotsRow");
    if (slots) {
      slots.classList.remove("shake-anim");
      void slots.offsetWidth;
      slots.classList.add("shake-anim");
    }
    showToast(`Dica: ${challenge.hint}`, "error");
  }
}
