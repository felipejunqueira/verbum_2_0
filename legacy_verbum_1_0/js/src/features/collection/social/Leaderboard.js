// ==========================================================================
// ABA: LEADERBOARD, PERFIL & CONQUISTAS
// ==========================================================================
async function renderLeaderboard() {
  const container = document.getElementById("leaderboardList");
  if (!container) return;
  container.innerHTML = "";

  let dbUsers = [];
  try {
    if (typeof dbService !== "undefined") dbUsers = await dbService.getAllUsers();
  } catch (e) {}

  const allUsers = [...LEADERBOARD_USERS];
  dbUsers.forEach(dbU => {
    if (dbU.id !== "user_felipe" && !allUsers.some(u => u.id === dbU.id)) {
      allUsers.push({ id: dbU.id, name: dbU.name, avatar: dbU.avatar, xp: dbU.xp, isFollowing: true });
    }
  });

  allUsers.sort((a, b) => {
    const xpA = a.isCurrentUser ? game.xp : a.xp;
    const xpB = b.isCurrentUser ? game.xp : b.xp;
    return xpB - xpA;
  });

  allUsers.forEach((usr, idx) => {
    const isCurrentUser = usr.isCurrentUser;
    const isFollowing = game.followingUsers.has(usr.id);
    const rankClass = idx === 0 ? "rank-1" : (idx === 1 ? "rank-2" : (idx === 2 ? "rank-3" : ""));

    const card = document.createElement("div");
    card.className = "leaderboard-card" + (isCurrentUser ? " current-user" : "");

    let btnHtml = isCurrentUser
      ? "<span style='font-size: 0.85rem; font-weight: 900; color: var(--gold-primary);'>VOCÊ</span>"
      : `<button class='btn-follow ${isFollowing ? "following" : ""}' onclick='handleFollowToggle("${usr.id}")'>${isFollowing ? "Seguindo ✓" : "+ Seguir"}</button>`;

    card.innerHTML = `
      <div class='rank-pos ${rankClass}'>#${idx + 1}</div>
      <div class='user-avatar'>${usr.avatar}</div>
      <div class='user-meta'>
        <div class='user-name'>${usr.name}</div>
        <div class='user-xp'>💎 ${(isCurrentUser ? game.xp : usr.xp)} XP</div>
      </div>
      ${btnHtml}
    `;

    container.appendChild(card);
  });
}
