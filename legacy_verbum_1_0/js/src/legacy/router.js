/**
 * VERBUM — Router & UI Utilities
 * Navigation tabs, modal management, keyboard shortcuts, toast notifications.
 */
// ==========================================================================
// ATALHOS DE TECLADO FÍSICO & ACESSIBILIDADE GLOBAL (ESC & DIGITAÇÃO COM ACENTOS)
// ==========================================================================
function setupKeyboardShortcuts() {
  window.addEventListener("keydown", (e) => {
    // Tecla ESC fecha qualquer modal aberto
    if (e.key === "Escape") {
      closeAllActiveModals();
      return;
    }

    // Teclado físico no Jogo da Palavra Sagrada
    const wordModal = document.getElementById("wordGameModal");
    if (wordModal && wordModal.style.display === "flex") {
      if (e.key === "Backspace") {
        e.preventDefault();
        backspaceWordLetter();
      } else if (e.key === "Enter") {
        e.preventDefault();
        verifyWordAnswer();
      } else if (/^[a-zA-ZÀ-ÿ]$/.test(e.key)) {
        // Normaliza caracteres acentuados (ex: Ç -> C, Á -> A, É -> E)
        const rawChar = e.key.toUpperCase();
        const char = rawChar.normalize("NFD").replace(/[\u0300-\u036f]/g, "");

        // Procura a tecla correspondente no grid virtual
        const keys = document.querySelectorAll("#wordKeyboardGrid .key-tile:not(.used)");
        for (let k of keys) {
          if (k.textContent === char) {
            typeWordLetter(char, k);
            break;
          }
        }
      }
    }
  });
}

function closeAllActiveModals() {
  const modalIds = [
    "studyJourneyModal",
    "cardDuelModal",
    "clanWarModal",
    "wordGameModal",
    "timelineGameModal",
    "editProfileModal",
    "addFriendModal",
    "studyNotesModal",
    "tcgModeSelectModal",
    "onlineLobbyModal",
    "richNoticeModal",
    "pwaHelpModal"
  ];
  modalIds.forEach(id => {
    const el = document.getElementById(id);
    if (el) el.style.display = "none";
  });
  if (netService.isConnected) {
    netService.disconnect();
  }
}

// ==========================================================================
// VISIBILITYCHANGE — PAUSA AUTOMÁTICA DE ÁUDIO AO TROCAR DE ABA
// ==========================================================================
document.addEventListener("visibilitychange", () => {
  if (typeof game === "undefined" || !game.audioCtx) return;
  if (document.hidden) {
    if (game.audioCtx.state === "running") {
      game.audioCtx.suspend().catch(() => {});
    }
  } else {
    if (game.audioCtx.state === "suspended") {
      game.audioCtx.resume().catch(() => {});
    }
  }
});

// ==========================================================================
// SISTEMA DE NOTIFICAÇÃO TOAST & DIÁLOGOS RICOS
// ==========================================================================
function showToast(message, type = "success") {
  const container = document.getElementById("toastContainer");
  if (!container) return;

  const toast = document.createElement("div");
  toast.className = `app-toast ${type}`;
  const icon = type === "success" ? "✨" : (type === "error" ? "⚠️" : "💡");
  toast.innerHTML = `<span>${icon}</span><span>${message}</span>`;
  container.appendChild(toast);

  setTimeout(() => {
    toast.style.opacity = "0";
    toast.style.transform = "translateX(50px)";
    toast.style.transition = "all 0.3s ease";
    setTimeout(() => toast.remove(), 300);
  }, 3500);
}

function showRichDialog(icon, title, message, onDismiss = null) {
  const modal = document.getElementById("richNoticeModal");
  if (!modal) return;

  document.getElementById("noticeModalIcon").textContent = icon;
  document.getElementById("noticeModalTitle").textContent = title;
  document.getElementById("noticeModalMessage").innerHTML = message;
  onNoticeDismissCallback = onDismiss;

  modal.style.display = "flex";
}

document.getElementById("btnDismissNotice")?.addEventListener("click", () => {
  document.getElementById("richNoticeModal").style.display = "none";
  if (typeof onNoticeDismissCallback === "function") {
    const cb = onNoticeDismissCallback;
    onNoticeDismissCallback = null;
    cb();
  }
});

// ==========================================================================
// SISTEMA DE NAVEGAÇÃO DE ABAS
// ==========================================================================
function setupNavigationTabs() {
  const allNavItems = document.querySelectorAll(".nav-item, .mobile-nav-item");
  allNavItems.forEach(item => {
    item.addEventListener("click", () => {
      const targetTab = item.getAttribute("data-tab");
      if (!targetTab) return;

      allNavItems.forEach(n => {
        n.classList.toggle("active", n.getAttribute("data-tab") === targetTab);
      });

      document.querySelectorAll(".tab-view").forEach(view => {
        view.classList.toggle("active", view.id === targetTab);
      });

      if (targetTab === "tab-profile") {
        renderAchievements();
        renderProfileQRCode();
        renderProfileInventory();
        loadUserProfile();
      } else if (targetTab === "tab-bible-chat") {
        renderChatHistory();
      }

      game.playChord([440, 554], "sine", 0.12);
    });
  });

  document.getElementById("btnToggleTheme")?.addEventListener("click", () => game.toggleTheme());

  // Mute Toggle
  document.getElementById("btnToggleMute")?.addEventListener("click", () => {
    const muted = game.toggleMute();
    const btn = document.getElementById("btnToggleMute");
    if (btn) btn.textContent = muted ? "🔇" : "🔊";
    showToast(muted ? "Sons desativados" : "Sons ativados", "success");
  });
}

function updateClanHeaderDisplay() {
  const clan = game.getClan();
  const iconEl = document.getElementById("headerClanIcon");
  const nameEl = document.getElementById("headerClanName");
  if (iconEl && clan) iconEl.textContent = clan.symbol || "🦁";
  if (nameEl && clan) nameEl.textContent = clan.name.replace("Tribo de ", "");
}

function setupModals() {
  document.getElementById("btnOpenEditProfile")?.addEventListener("click", async () => {
    const user = await dbService.getCurrentUser();
    if (user) {
      document.getElementById("editProfileName").value = user.name;
      document.getElementById("editProfileVerse").value = user.verse;
      const key = localStorage.getItem("biblingo_gemini_api_key") || "";
      document.getElementById("editProfileGeminiKey").value = key;
      
      const llamaEp = localStorage.getItem("verbum_llama_endpoint") || "http://localhost:11434/api/generate";
      const llamaInput = document.getElementById("editProfileLlamaEndpoint");
      if (llamaInput) llamaInput.value = llamaEp;

      selectedEditAvatar = user.avatar || "⚔️";
      updateAvatarSelection("avatarPicker", selectedEditAvatar);

      const adminToggle = document.getElementById("editProfileAdminToggle");
      if (adminToggle) adminToggle.checked = game.isAdmin;
    }
    document.getElementById("editProfileModal").style.display = "flex";
  });

  document.getElementById("btnCloseEditProfile")?.addEventListener("click", () => {
    document.getElementById("editProfileModal").style.display = "none";
  });

  document.getElementById("btnSaveProfile")?.addEventListener("click", async () => {
    const name = document.getElementById("editProfileName").value.trim() || "Felipe Junqueira";
    const verse = document.getElementById("editProfileVerse").value.trim() || "Salmos 119:105";
    const geminiKey = document.getElementById("editProfileGeminiKey").value.trim();
    const llamaEp = document.getElementById("editProfileLlamaEndpoint")?.value.trim();
    const adminChecked = document.getElementById("editProfileAdminToggle")?.checked || false;

    if (geminiKey) {
      localStorage.setItem("biblingo_gemini_api_key", geminiKey);
    } else {
      localStorage.removeItem("biblingo_gemini_api_key");
    }

    if (llamaEp) {
      localStorage.setItem("verbum_llama_endpoint", llamaEp);
      localStorage.setItem("verbum_use_llama", "true");
    }

    game.setAdminMode(adminChecked);

    const currentUser = await dbService.getCurrentUser();
    if (currentUser) {
      currentUser.name = name;
      currentUser.verse = verse;
      currentUser.avatar = selectedEditAvatar;
      await dbService.saveUser(currentUser);
      await loadUserProfile();
      await renderLeaderboard();
      renderProfileQRCode();
      renderProfileInventory();
      game.playCorrectSound();
      showToast("Perfil, IA e configurações atualizados com sucesso!", "success");
    }
    document.getElementById("editProfileModal").style.display = "none";
  });

  // Exportar Backup
  document.getElementById("btnExportBackup")?.addEventListener("click", () => {
    const backupJson = game.exportFullBackup();
    const blob = new Blob([backupJson], { type: "application/json" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `VERBUM_backup_${game.getTodayDateString()}.json`;
    a.click();
    URL.revokeObjectURL(url);
    showToast("Backup baixado com sucesso! Guarde este arquivo em segurança.", "success");
  });

  // Importar Backup Trigger
  const importFileInput = document.getElementById("inputImportBackupFile");
  document.getElementById("btnImportBackupTrigger")?.addEventListener("click", () => {
    if (importFileInput) importFileInput.click();
  });

  importFileInput?.addEventListener("change", (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = (ev) => {
      const content = ev.target?.result;
      if (typeof content === "string") {
        const success = game.importFullBackup(content);
        if (success) {
          game.playCorrectSound();
          triggerConfetti();
          renderLearningPath();
          renderLeaderboard();
          renderAchievements();
          renderProfileInventory();
          loadUserProfile();
          showToast("Dados do discípulo restaurados com sucesso! ✨", "success");
        } else {
          showToast("Arquivo de backup inválido ou corrompido.", "error");
        }
      }
    };
    reader.readAsText(file);
    e.target.value = "";
  });

  document.getElementById("btnResetProgressConfirm")?.addEventListener("click", () => {
    document.getElementById("editProfileModal").style.display = "none";
    showRichDialog(
      "⚠️",
      "Resetar Progresso?",
      "Esta ação é <strong>irreversível</strong>. Todo o progresso de lições, XP e conquistas será apagado.<br><br>Tem certeza que deseja começar uma nova jornada?<br><br>"
        + `<button id="btnConfirmHardReset" style="background: var(--crimson); color: #fff; border: none; padding: 10px 24px; border-radius: var(--radius-md); font-weight: 900; cursor: pointer; font-size: 0.95rem;">Sim, resetar tudo</button>`,
      null
    );
    setTimeout(() => {
      document.getElementById("btnConfirmHardReset")?.addEventListener("click", () => {
        document.getElementById("richNoticeModal").style.display = "none";
        game.resetAllProgress();
        renderLearningPath();
        renderLeaderboard();
        renderAchievements();
        loadUserProfile();
        renderProfileInventory();
        showToast("Progresso resetado com sucesso!", "success");
      }, { once: true });
    }, 100);
  });

  const openAddFriend = () => {
    document.getElementById("newFriendName").value = "";
    document.getElementById("addFriendModal").style.display = "flex";
  };
  document.getElementById("btnOpenAddFriendModal")?.addEventListener("click", openAddFriend);
  document.getElementById("btnOpenAddFriendModalQr")?.addEventListener("click", openAddFriend);

  document.getElementById("btnCloseAddFriend")?.addEventListener("click", () => {
    document.getElementById("addFriendModal").style.display = "none";
  });
  document.getElementById("btnConfirmAddFriend")?.addEventListener("click", async () => {
    const name = document.getElementById("newFriendName").value.trim();
    if (!name) return;
    const newFriend = await dbService.addCustomFriend(name, selectedFriendAvatar);
    game.followingUsers.add(newFriend.id);
    game.saveState();
    game.playCorrectSound();
    await renderLeaderboard();
    showToast(`Irmão ${name} cadastrado com sucesso!`, "success");
    document.getElementById("addFriendModal").style.display = "none";
  });

  document.getElementById("btnClosePwaHelp")?.addEventListener("click", () => {
    document.getElementById("pwaHelpModal").style.display = "none";
  });
  document.getElementById("btnDismissPwaHelp")?.addEventListener("click", () => {
    document.getElementById("pwaHelpModal").style.display = "none";
  });

  document.querySelectorAll("#avatarPicker .avatar-opt").forEach(btn => {
    btn.addEventListener("click", () => {
      selectedEditAvatar = btn.getAttribute("data-av");
      updateAvatarSelection("avatarPicker", selectedEditAvatar);
    });
  });
  document.querySelectorAll("#friendAvatarPicker .avatar-opt").forEach(btn => {
    btn.addEventListener("click", () => {
      selectedFriendAvatar = btn.getAttribute("data-av");
      updateAvatarSelection("friendAvatarPicker", selectedFriendAvatar);
    });
  });
}

function updateAvatarSelection(containerId, activeAvatar) {
  document.querySelectorAll("#" + containerId + " .avatar-opt").forEach(btn => {
    btn.classList.toggle("active", btn.getAttribute("data-av") === activeAvatar);
  });
}

function triggerConfetti() {
  const canvas = document.getElementById("confettiCanvas");
  if (!canvas) return;
  canvas.style.display = "block";
  canvas.width = window.innerWidth;
  canvas.height = window.innerHeight;
  const ctx = canvas.getContext("2d");
  const pieces = [];
  const colors = ["#F59E0B", "#FCD34D", "#3B82F6", "#EF4444", "#10B981", "#8B5CF6", "#FFFFFF"];

  for (let i = 0; i < 110; i++) {
    pieces.push({
      x: canvas.width / 2,
      y: canvas.height / 2,
      vx: (Math.random() - 0.5) * 22,
      vy: (Math.random() - 0.7) * 22,
      size: Math.random() * 9 + 5,
      color: colors[Math.floor(Math.random() * colors.length)],
      rot: Math.random() * 360,
      vRot: (Math.random() - 0.5) * 14
    });
  }

  let frames = 0;
  function update() {
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    pieces.forEach(p => {
      p.x += p.vx;
      p.y += p.vy;
      p.vy += 0.42;
      p.rot += p.vRot;
      ctx.save();
      ctx.translate(p.x, p.y);
      ctx.rotate((p.rot * Math.PI) / 180);
      ctx.fillStyle = p.color;
      ctx.fillRect(-p.size / 2, -p.size / 2, p.size, p.size);
      ctx.restore();
    });

    frames++;
    if (frames < 90) {
      requestAnimationFrame(update);
    } else {
      canvas.style.display = "none";
    }
  }
  update();
}

