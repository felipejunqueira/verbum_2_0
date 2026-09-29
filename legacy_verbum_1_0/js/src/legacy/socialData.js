/**
 * VERBUM — Sistema Social, Ligas e Conquistas do Discípulo
 */

const LEADERBOARD_USERS = [
  { id: "usr_1", name: "Pr. Mateus Oliveira", avatar: "👑", xp: 1450, rank: 1, isFollowing: true, clan: "juda" },
  { id: "usr_2", name: "Ana Beatriz", avatar: "🕊️", xp: 1320, rank: 2, isFollowing: true, clan: "levi" },
  { id: "usr_3", name: "Felipe Junqueira (Você)", avatar: "⚔️", xp: 380, rank: 3, isCurrentUser: true, clan: "juda" },
  { id: "usr_4", name: "Lucas Teologia", avatar: "📜", xp: 980, rank: 4, isFollowing: false, clan: "benjamim" },
  { id: "usr_5", name: "Priscila Santos", avatar: "🛡️", xp: 850, rank: 5, isFollowing: false, clan: "efraim" },
  { id: "usr_6", name: "Gabriel Arcanjo", avatar: "🎺", xp: 720, rank: 6, isFollowing: true, clan: "dã" },
  { id: "usr_7", name: "Débora Juíza", avatar: "🌿", xp: 640, rank: 7, isFollowing: false, clan: "naftali" }
];

const ACHIEVEMENTS_DATA = [
  { 
    id: "ach_1", 
    title: "Discípulo Fiel", 
    desc: "Mantenha uma ofensiva de pelo menos 3 dias seguidos.", 
    icon: "🔥", 
    category: "ofensiva",
    rewardXP: 50,
    requiredCount: 3,
    progressKey: "streak"
  },
  { 
    id: "ach_2", 
    title: "Mestre das Origens", 
    desc: "Conclua todas as lições da Unidade 1 (Gênesis e Criação).", 
    icon: "🌱", 
    category: "conhecimento",
    rewardXP: 60,
    requiredCount: 2,
    progressKey: "unit_1_done"
  },
  { 
    id: "ach_3", 
    title: "Sabedoria Salomônica", 
    desc: "Acerte uma reflexão discursiva com nota 10 pela IA Socrática.", 
    icon: "👑", 
    category: "reflexao",
    rewardXP: 75,
    requiredCount: 1,
    progressKey: "perfect_ai_score"
  },
  { 
    id: "ach_4", 
    title: "Campeão do Tabernáculo", 
    desc: "Vença um duelo na Arena TCG contra Golias ou outro adversário.", 
    icon: "⚔️", 
    category: "duelo",
    rewardXP: 80,
    requiredCount: 1,
    progressKey: "tcg_wins"
  },
  { 
    id: "ach_5", 
    title: "Escriba da Palavra", 
    desc: "Desvende 5 palavras sagradas no jogo bíblico de vocabulário.", 
    icon: "🧩", 
    category: "palavras",
    rewardXP: 50,
    requiredCount: 5,
    progressKey: "words_solved"
  },
  { 
    id: "ach_6", 
    title: "Colecionador Real", 
    desc: "Reúna 10 cartas sagradas diferentes na sua coleção.", 
    icon: "🃏", 
    category: "colecao",
    rewardXP: 100,
    requiredCount: 10,
    progressKey: "cards_collected"
  },
  { 
    id: "ach_7", 
    title: "Cronologista Sagrado", 
    desc: "Ordene com exatidão as eras na Linha do Tempo Sagrada.", 
    icon: "⏳", 
    category: "cronologia",
    rewardXP: 70,
    requiredCount: 1,
    progressKey: "timeline_solved"
  },
  { 
    id: "ach_8", 
    title: "Seguidor dos Evangelhos", 
    desc: "Conclua todas as lições da Unidade 2 (Evangelhos e Vida de Cristo).", 
    icon: "✝️", 
    category: "conhecimento",
    rewardXP: 80,
    requiredCount: 2,
    progressKey: "unit_2_done"
  },
  { 
    id: "ach_9", 
    title: "Salmista de Sião", 
    desc: "Conclua todas as lições da Unidade 3 (Salmos e Sabedoria).", 
    icon: "🎵", 
    category: "conhecimento",
    rewardXP: 90,
    requiredCount: 2,
    progressKey: "unit_3_done"
  }
];

if (typeof module !== "undefined" && module.exports) {
  module.exports = { LEADERBOARD_USERS, ACHIEVEMENTS_DATA };
}
