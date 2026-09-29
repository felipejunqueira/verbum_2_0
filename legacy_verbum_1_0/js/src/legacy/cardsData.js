/**
 * VERBUM — Coleção de Cartas Sagradas, Oponentes e Mercado do Templo (TCG)
 * Raridades: Comum (Prata/Cinza), Rara (Safira/Azul), Épica (Ametista/Roxo), Lendária (Ouro Imperial)
 */

const BIBLE_CARDS_DATABASE = [
  {
    id: "card_davi",
    name: "Davi e a Funda",
    title: "O Ungido de Deus",
    rarity: "legendary",
    type: "heroi",
    power: 9,
    faith: 10,
    health: 12,
    cost: 4,
    icon: "👑",
    desc: "Causa +5 de dano adicional se o oponente tiver mais de 7 de poder (Derruba Gigantes).",
    quote: "Você vem contra mim com espada, mas eu vou em nome do Senhor! — 1 Sm 17:45"
  },
  {
    id: "card_sansao",
    name: "Sansão, o Nazireu",
    title: "Força Sobrenatural",
    rarity: "epic",
    type: "heroi",
    power: 10,
    faith: 6,
    health: 14,
    cost: 5,
    icon: "🦁",
    desc: "Ataque devastador: Causa dano massivo direto.",
    quote: "O Espírito do Senhor se apossou dele com poder. — Jz 14:6"
  },
  {
    id: "card_moises",
    name: "Moisés, o Libertador",
    title: "O Homem Mais Manso",
    rarity: "legendary",
    type: "profeta",
    power: 7,
    faith: 12,
    health: 15,
    cost: 5,
    icon: "📜",
    desc: "Abre o Mar Vermelho: Restaura +4 de Vida para seu guerreiro.",
    quote: "O Senhor pelejará por vós, e vós vos calareis. — Êx 14:14"
  },
  {
    id: "card_elias",
    name: "Elias no Monte Carmelo",
    title: "Profeta de Fogo",
    rarity: "epic",
    type: "profeta",
    power: 11,
    faith: 9,
    health: 10,
    cost: 5,
    icon: "🔥",
    desc: "Fogo dos Céus: Invoca chamas sagradas com dano fulminante.",
    quote: "Responde-me, Senhor, para que este povo conheça que tu és Deus! — 1 Rs 18:37"
  },
  {
    id: "card_arca",
    name: "A Arca da Aliança",
    title: "Presença Divina",
    rarity: "legendary",
    type: "reliquia",
    power: 12,
    faith: 15,
    health: 20,
    cost: 7,
    icon: "✨",
    desc: "Glória Shekinah: Fortalece o impacto de todas as cartas jogadas em +3.",
    quote: "A glória do Senhor enchia o tabernáculo. — Êx 40:34"
  },
  {
    id: "card_gideao",
    name: "Gideão e os 300",
    title: "Homem Valoroso",
    rarity: "rare",
    type: "guerreiro",
    power: 8,
    faith: 8,
    health: 9,
    cost: 3,
    icon: "🎺",
    desc: "Toque das Trombetas: Confunde as tropas inimigas (+2 de poder).",
    quote: "Pelo Senhor e por Gideão! — Jz 7:18"
  },
  {
    id: "card_ester",
    name: "Rainha Ester",
    title: "Coragem e Intercessão",
    rarity: "rare",
    type: "intercessora",
    power: 6,
    faith: 11,
    health: 11,
    cost: 3,
    icon: "🕊️",
    desc: "Banquete Real: Concede escudo espiritual (-2 no ataque inimigo) e cura +3 de Vida.",
    quote: "Se perecer, pereci! — Et 4:16"
  },
  {
    id: "card_jerico",
    name: "Muralhas de Jericó",
    title: "Fortaleza Caída",
    rarity: "common",
    type: "evento",
    power: 6,
    faith: 7,
    health: 8,
    cost: 2,
    icon: "🧱",
    desc: "Após o clamor, rompe defesas inimigas causando impacto direto.",
    quote: "Gritou o povo e as muralhas caíram. — Js 6:20"
  },
  {
    id: "card_daniel",
    name: "Daniel na Cova dos Leões",
    title: "Fidelidade Inabalável",
    rarity: "epic",
    type: "profeta",
    power: 7,
    faith: 12,
    health: 13,
    cost: 4,
    icon: "🛡️",
    desc: "Boca dos Leões Fechada: Reduz o dano sofrido em 50%.",
    quote: "O meu Deus enviou o seu anjo e fechou a boca dos leões. — Dn 6:22"
  },
  {
    id: "card_josue",
    name: "Josué em Jericó",
    title: "Comandante de Israel",
    rarity: "rare",
    type: "guerreiro",
    power: 8,
    faith: 9,
    health: 10,
    cost: 4,
    icon: "☀️",
    desc: "Sol, Detém-te em Gibeom: Concede golpe certeiro inesquivável.",
    quote: "Sol, detém-te em Gibeom, e tu, lua, no vale de Aijalom. — Js 10:12"
  },
  {
    id: "card_salomao",
    name: "Rei Salomão",
    title: "O Homem Mais Sábio",
    rarity: "epic",
    type: "heroi",
    power: 7,
    faith: 14,
    health: 12,
    cost: 4,
    icon: "💎",
    desc: "Julgamento Salomônico: Absorve o ataque do adversário convertendo metade em cura.",
    quote: "Dá, pois, ao teu servo um coração compreensivo. — 1 Rs 3:9"
  },
  {
    id: "card_paulo",
    name: "Apóstolo Paulo",
    title: "Vaso Escolhido",
    rarity: "legendary",
    type: "apostolo",
    power: 8,
    faith: 15,
    health: 12,
    cost: 5,
    icon: "📖",
    desc: "Combati o Bom Combate: Se for derrotado nesta rodada, sobrevive com 1 HP.",
    quote: "Posso todas as coisas naquele que me fortalece. — Fp 4:13"
  },
  {
    id: "card_pedro",
    name: "Apóstolo Pedro",
    title: "A Rocha Firme",
    rarity: "rare",
    type: "apostolo",
    power: 8,
    faith: 10,
    health: 11,
    cost: 3,
    icon: "⚓",
    desc: "Pescador de Homens: Causa dano e concede +1 de Fé para a próxima rodada.",
    quote: "Tu és o Cristo, o Filho do Deus vivo. — Mt 16:16"
  },
  {
    id: "card_debora",
    name: "Débora, a Profetisa",
    title: "Mãe de Israel",
    rarity: "rare",
    type: "intercessora",
    power: 7,
    faith: 11,
    health: 10,
    cost: 3,
    icon: "🌿",
    desc: "Cântico de Triunfo: Fortalece o ataque do guerreiro em +3.",
    quote: "Desperta, Débora, desperta, entoa um cântico! — Jz 5:12"
  }
];

const OPPONENTS_DATABASE = [
  {
    id: "opp_golias",
    name: "Rei Golias de Gate",
    title: "O Campeão dos Filisteus",
    icon: "👑",
    maxHP: 30,
    quote: "Hoje darei a tua carne às aves do céu e às feras do campo!",
    handPowerMin: 5,
    handPowerMax: 10
  },
  {
    id: "opp_farao",
    name: "Faraó do Egito",
    title: "Soberano do Nilo",
    icon: "🏛️",
    maxHP: 35,
    quote: "Quem é o Senhor para que eu ouça a sua voz e deixe Israel ir?",
    handPowerMin: 6,
    handPowerMax: 11
  },
  {
    id: "opp_nabucodonosor",
    name: "Rei Nabucodonosor",
    title: "Imperador da Babilônia",
    icon: "🦁",
    maxHP: 40,
    quote: "Quem é o Deus que vos poderá livrar das minhas mãos?",
    handPowerMin: 7,
    handPowerMax: 12
  },
  {
    id: "opp_sisera",
    name: "General Sísera",
    title: "Comandante dos 900 Carros de Ferro",
    icon: "⚔️",
    maxHP: 28,
    quote: "Nenhum guerreiro resistirá à força dos meus exércitos!",
    handPowerMin: 5,
    handPowerMax: 9
  }
];

const CARD_PACKS_STORE = [
  { 
    id: "pack_basic", 
    name: "Pacote dos Patriarcas", 
    costXP: 100, 
    cardsCount: 3, 
    icon: "📦", 
    desc: "Contém 3 cartas sagradas (Garantida pelo menos 1 Rara ou superior)." 
  },
  { 
    id: "pack_epic", 
    name: "Pacote dos Profetas", 
    costXP: 250, 
    cardsCount: 3, 
    icon: "🔮", 
    desc: "Contém 3 cartas de poder bíblico (Garantida pelo menos 1 Épica ou Lendária)." 
  },
  { 
    id: "pack_legendary", 
    name: "Arca Imperial Sagrada", 
    costXP: 500, 
    cardsCount: 4, 
    icon: "👑", 
    desc: "Contém 4 cartas magníficas com 1 Carta Lendária de Ouro Garantida!" 
  }
];

const CONSUMABLES_STORE = [
  {
    id: "item_streak_freeze",
    name: "Escudo de Fogo Sagrado",
    subtitle: "Proteção de Ofensiva Diária",
    icon: "🛡️",
    costXP: 120,
    desc: "Protege sua sequência de ofensiva diária (Streak) por 1 dia caso você não consiga estudar.",
    type: "streak_shield"
  },
  {
    id: "item_instant_refill",
    name: "Cálice de Águas Vivas",
    subtitle: "Restauração de Vidas",
    icon: "🍷",
    costXP: 80,
    desc: "Restaura instantaneamente todos os seus 5 Corações de Vida para continuar as lições.",
    type: "heart_refill"
  },
  {
    id: "item_double_xp",
    name: "Bênção da Sabedoria Dupla",
    subtitle: "XP em Dobro (2x)",
    icon: "✨",
    costXP: 150,
    desc: "Dobra todos os Cristais de XP ganhos nas próximas 3 lições completadas.",
    type: "xp_double"
  }
];

if (typeof module !== "undefined" && module.exports) {
  module.exports = { BIBLE_CARDS_DATABASE, OPPONENTS_DATABASE, CARD_PACKS_STORE, CONSUMABLES_STORE };
}
