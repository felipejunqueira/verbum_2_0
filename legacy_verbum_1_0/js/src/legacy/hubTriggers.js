/**
 * VERBUM — Hub Game Triggers
 * Entry points for the 5 mini-games from the games hub.
 */
// ==========================================================================
// HUB DE JOGOS: TRIGGERS PARA OS 5 JOGOS
// ==========================================================================
function setupHubGameTriggers() {
  // Game 1: Trilha
  const openJourney = (e) => {
    if (e) e.stopPropagation();
    document.getElementById("studyJourneyModal").style.display = "flex";
    document.getElementById("journeyViewWrapper").style.display = "block";
    document.getElementById("quizBody").style.display = "none";
    document.getElementById("quizFooter").style.display = "none";
    renderLearningPath();

    // Múltiplos passos para garantir cálculo preciso da curva SVG após transição CSS
    setTimeout(drawTrailSvgCurve, 50);
    setTimeout(drawTrailSvgCurve, 150);
    setTimeout(drawTrailSvgCurve, 300);
  };
  document.getElementById("cardLaunchStudyJourney")?.addEventListener("click", openJourney);
  document.getElementById("btnLaunchStudyJourney")?.addEventListener("click", openJourney);
  document.getElementById("btnCloseJourneyModal")?.addEventListener("click", () => {
    document.getElementById("studyJourneyModal").style.display = "none";
  });

  // Game 2: Duelo TCG (Abre Seletor Solo vs Online)
  const openDuelSelect = (e) => {
    if (e) e.stopPropagation();
    document.getElementById("tcgModeSelectModal").style.display = "flex";
  };
  document.getElementById("cardLaunchCardDuel")?.addEventListener("click", openDuelSelect);
  document.getElementById("btnLaunchCardDuel")?.addEventListener("click", openDuelSelect);
  document.getElementById("btnCloseTcgModeSelect")?.addEventListener("click", () => {
    document.getElementById("tcgModeSelectModal").style.display = "none";
  });
  document.getElementById("btnCloseDuelModal")?.addEventListener("click", () => {
    document.getElementById("cardDuelModal").style.display = "none";
    netService.disconnect();
  });

  // Game 3: Palavra Sagrada
  const openWord = (e) => {
    if (e) e.stopPropagation();
    startWordGameSession();
  };
  document.getElementById("cardLaunchWordGame")?.addEventListener("click", openWord);
  document.getElementById("btnLaunchWordGame")?.addEventListener("click", openWord);
  document.getElementById("btnCloseWordGameModal")?.addEventListener("click", () => {
    document.getElementById("wordGameModal").style.display = "none";
  });

  // Game 4: Linha do Tempo Sagrada
  const openTimeline = (e) => {
    if (e) e.stopPropagation();
    startTimelineGameSession();
  };
  document.getElementById("cardLaunchTimelineGame")?.addEventListener("click", openTimeline);
  document.getElementById("btnLaunchTimelineGame")?.addEventListener("click", openTimeline);
  document.getElementById("btnCloseTimelineModal")?.addEventListener("click", () => {
    document.getElementById("timelineGameModal").style.display = "none";
  });

  // Game 5: Guerra das Tribos 6v6
  const openClanWar = (e) => {
    if (e) e.stopPropagation();
    startClanWarSession();
  };
  document.getElementById("cardLaunchClanWar")?.addEventListener("click", openClanWar);
  document.getElementById("btnLaunchClanWar")?.addEventListener("click", openClanWar);
  document.getElementById("btnCloseClanWarModal")?.addEventListener("click", () => {
    document.getElementById("clanWarModal").style.display = "none";
    netService.disconnect();
  });

  // Modais de Lobby Online
  document.getElementById("btnCloseOnlineLobby")?.addEventListener("click", () => {
    document.getElementById("onlineLobbyModal").style.display = "none";
    netService.disconnect();
  });
}

