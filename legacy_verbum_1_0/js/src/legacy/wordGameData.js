/**
 * VERBUM — Palavra Sagrada (Jogo Bíblico de Palavras e Versículos)
 * Banco expandido de desafios com versículos célebres, categorias e dicas enriquecidas.
 */

const WORD_CHALLENGES_DATABASE = [
  {
    id: "word_1",
    verseRef: "Gênesis 1:1",
    category: "Criação",
    incompleteVerse: "No princípio, criou Deus os céus e a _______.",
    targetWord: "TERRA",
    hint: "O planeta onde a humanidade habita, criado do nada por Deus.",
    xp: 20
  },
  {
    id: "word_2",
    verseRef: "Salmos 23:1",
    category: "Salmos",
    incompleteVerse: "O Senhor é o meu _______; nada me faltará.",
    targetWord: "PASTOR",
    hint: "Aquele que guia, cuida e protege as ovelhas do rebanho.",
    xp: 20
  },
  {
    id: "word_3",
    verseRef: "João 1:1",
    category: "Evangelho",
    incompleteVerse: "No princípio era o _______, e Ele estava com Deus.",
    targetWord: "VERBO",
    hint: "A Palavra encarnada de Deus (Jesus Cristo), o Logos Eterno.",
    xp: 25
  },
  {
    id: "word_4",
    verseRef: "1 Coríntios 13:13",
    category: "Cartas Paulinas",
    incompleteVerse: "Agora permanecem a fé, a esperança e o _______; mas o maior destes é...",
    targetWord: "AMOR",
    hint: "A virtude suprema e incondicional que nunca falha (Ágape).",
    xp: 20
  },
  {
    id: "word_5",
    verseRef: "Provérbios 1:7",
    category: "Sabedoria",
    incompleteVerse: "O temor do Senhor é o princípio da _______.",
    targetWord: "SABEDORIA",
    hint: "Discernimento divino pedido por Salomão no Templo.",
    xp: 30
  },
  {
    id: "word_6",
    verseRef: "Salmos 119:105",
    category: "Salmos",
    incompleteVerse: "Lâmpada para os meus pés é tua palavra e _______ para o meu caminho.",
    targetWord: "LUZ",
    hint: "Aquilo que dissipa as trevas e ilumina a vereda dos justos.",
    xp: 15
  },
  {
    id: "word_7",
    verseRef: "Hebreus 11:1",
    category: "Epístolas",
    incompleteVerse: "Ora, a _______ é o firme fundamento das coisas que se esperam.",
    targetWord: "FE",
    hint: "A certeza convicta daquilo que não vemos com os olhos naturais.",
    xp: 15
  },
  {
    id: "word_8",
    verseRef: "Isaías 9:6",
    category: "Profecias",
    incompleteVerse: "E o seu nome será: Maravilhoso Conselheiro, Deus Forte, Pai da Eternidade, Príncipe da _______.",
    targetWord: "PAZ",
    hint: "A serenidade profunda que excede todo o entendimento (Shalom).",
    xp: 20
  },
  {
    id: "word_9",
    verseRef: "Êxodo 20:8",
    category: "Mandamentos",
    incompleteVerse: "Lembra-te do dia do _______, para o santificar.",
    targetWord: "SABADO",
    hint: "O dia consagrado de descanso sagrado ordenado na Lei.",
    xp: 25
  },
  {
    id: "word_10",
    verseRef: "Efésios 2:8",
    category: "Graça",
    incompleteVerse: "Porque pela _______ sois salvos, por meio da fé; e isto não vem de vós, é dom de Deus.",
    targetWord: "GRACA",
    hint: "O favor imerecido e amoroso de Deus sobre os homens.",
    xp: 25
  },
  {
    id: "word_11",
    verseRef: "Mateus 6:33",
    category: "Sermão da Montanha",
    incompleteVerse: "Buscai primeiro o _______ de Deus, e a sua justiça, e todas estas coisas vos serão acrescentadas.",
    targetWord: "REINO",
    hint: "O domínio soberano e o governo celestial de Deus nos corações.",
    xp: 20
  },
  {
    id: "word_12",
    verseRef: "Salmos 46:1",
    category: "Salmos",
    incompleteVerse: "Deus é o nosso _______ e fortaleza, socorro bem presente na angústia.",
    targetWord: "REFUGIO",
    hint: "Lugar seguro de abrigo, proteção e descanso seguro.",
    xp: 25
  }
];

if (typeof module !== "undefined" && module.exports) {
  module.exports = { WORD_CHALLENGES_DATABASE };
}
