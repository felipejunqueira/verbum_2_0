/**
 * VERBUM — As 12 Tribos de Israel
 * Clãs bíblicos com brasões heráldicos e Habilidades Passivas Reais (Perks) no jogo.
 */

const ISRAEL_TRIBES = [
  {
    id: "juda",
    name: "Tribo de Judá",
    title: "O Leão Conquistador",
    symbol: "🦁",
    perkName: "Força de Conquista",
    perkDesc: "+2 de Poder de Ataque em todas as cartas da Arena TCG.",
    perkType: "tcg_power",
    perkValue: 2,
    desc: "Tribo real de Davi e da linhagem do Messias. Foco em liderança, louvor vitorioso e batalha espiritual."
  },
  {
    id: "levi",
    name: "Tribo de Levi",
    title: "O Sacerdócio Sagrado",
    symbol: "📜",
    perkName: "Sabedoria do Templo",
    perkDesc: "+25% de Cristais de XP ganhos em todas as lições e reflexões bíblicas.",
    perkType: "xp_boost",
    perkValue: 1.25,
    desc: "Consagrados ao serviço do Tabernáculo e ao ensino da Lei Divina. Foco em conhecimento profundo e comunhão."
  },
  {
    id: "benjamim",
    name: "Tribo de Benjamim",
    title: "Guerreiros Destros e Valentes",
    symbol: "🏹",
    perkName: "Segunda Chance",
    perkDesc: "1 erro gratuito por dia sem perder coração/vida em lições.",
    perkType: "heart_shield",
    perkValue: 1,
    desc: "Famosos por sua coragem inabalável, arqueiros de elite e lealdade fraternal."
  },
  {
    id: "efraim",
    name: "Tribo de Efraim",
    title: "Frutífera e Próspera",
    symbol: "🍇",
    perkName: "Colheita Abundante",
    perkDesc: "+10 XP bônus ao manter ofensiva diária ativa.",
    perkType: "streak_bonus",
    perkValue: 10,
    desc: "Descendentes de José, símbolo de prosperidade após a aflição e crescimento espiritual."
  },
  {
    id: "manasses",
    name: "Tribo de Manassés",
    title: "Superação e Fé",
    symbol: "🛡️",
    perkName: "Escudo Restaurador",
    perkDesc: "+5 de Vida máxima na Arena de Duelos de Cartas.",
    perkType: "tcg_hp",
    perkValue: 5,
    desc: "Representa a superação do passado e a conquista de novas terras sob a bênção de Deus."
  },
  {
    id: "zebulom",
    name: "Tribo de Zebulom",
    title: "Navegantes do Reino",
    symbol: "⛵",
    perkName: "Mercadores do Templo",
    perkDesc: "15% de desconto em todos os pacotes de cartas no Mercado.",
    perkType: "shop_discount",
    perkValue: 0.15,
    desc: "Pioneiros no comércio marítimo e generosos no sustento das obras sagradas."
  },
  {
    id: "issacar",
    name: "Tribo de Issacar",
    title: "Entendedores dos Tempos",
    symbol: "⏳",
    perkName: "Discernimento Divino",
    perkDesc: "Dicas gratuitas sem custo de XP no jogo da Palavra Sagrada.",
    perkType: "word_hint_free",
    perkValue: 1,
    desc: "Homens sábios que conheciam os sinais dos tempos e sabiam o que Israel devia fazer."
  },
  {
    id: "dã",
    name: "Tribo de Dã",
    title: "Justiça e Vigilância",
    symbol: "⚖️",
    perkName: "Julgamento Crítico",
    perkDesc: "+1 de Fé em cartas proféticas no TCG.",
    perkType: "tcg_faith",
    perkValue: 1,
    desc: "Juízes sagrados chamados para manter a equidade e a defesa das fronteiras."
  },
  {
    id: "gade",
    name: "Tribo de Gade",
    title: "A Tropa Triunfante",
    symbol: "⛺",
    perkName: "Contra-Ataque Fiel",
    perkDesc: "+3 de dano ao oponente na Arena quando sua vida estiver abaixo de 10.",
    perkType: "tcg_clutch",
    perkValue: 3,
    desc: "Tropas valorosas que enfrentavam invasões e prevaleciam no final pela fé."
  },
  {
    id: "aser",
    name: "Tribo de Aser",
    title: "O Pão Real e o Azeite",
    symbol: "🌿",
    perkName: "Unção Restauradora",
    perkDesc: "Restaura 1 coração automaticamente a cada 2 horas (modo comum).",
    perkType: "heart_regen",
    perkValue: 2,
    desc: "Abençoados com azeite fino e manjares dignos de reis, símbolo da unção do Espírito."
  },
  {
    id: "naftali",
    name: "Tribo de Naftali",
    title: "Gazela Solta e Palavras Formosas",
    symbol: "🦌",
    perkName: "Eloquência Sagrada",
    perkDesc: "Bônus de nota de reflexão na IA por clareza argumentativa.",
    perkType: "ai_bonus",
    perkValue: 0.5,
    desc: "Ágeis em proclamar boas novas e conhecidos por sua poesia inspirada."
  },
  {
    id: "ruben",
    name: "Tribo de Rúben",
    title: "A Primogenitura Restaurada",
    symbol: "🌊",
    perkName: "Força Matinal",
    perkDesc: "+50 XP no primeiro estudo completado a cada dia.",
    perkType: "first_daily_bonus",
    perkValue: 50,
    desc: "O primogênito de Jacó, chamado a levantar a bandeira da retidão e da restauração."
  }
];

if (typeof module !== "undefined" && module.exports) {
  module.exports = { ISRAEL_TRIBES };
}
