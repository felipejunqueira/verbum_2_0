const fs = require('fs');

const BIBLE_CURRICULUM = [
  {
    id: "unit_1",
    title: "Gênesis & As Origens da Criação",
    icon: "🌱",
    desc: "A criação do universo, o padrão de descanso e a promessa da redenção.",
    lessons: [
      {
        id: "les_1_1", title: "A Criação dos Céus e da Terra", icon: "✨",
        questions: [{ type: "choice", question: "O que Deus criou no princípio?", options: ["Luz", "Céus e Terra", "Animais", "Homem"], correctIndex: 1, xp: 15 }]
      }
    ]
  },
  {
    id: "unit_2",
    title: "Os Patriarcas da Fé",
    icon: "🐪",
    desc: "Abraão, Isaque, Jacó e José no Egito.",
    lessons: [
      {
        id: "les_2_1", title: "O Chamado de Abraão", icon: "⭐",
        questions: [{ type: "choice", question: "De onde Deus chamou Abraão?", options: ["Egito", "Babilônia", "Ur dos Caldeus", "Canaã"], correctIndex: 2, xp: 15 }]
      }
    ]
  },
  {
    id: "unit_3",
    title: "O Êxodo & O Santuário no Deserto",
    icon: "🌊",
    desc: "Moisés, Dez Mandamentos e o Tabernáculo.",
    lessons: [
      {
        id: "les_3_1", title: "A Libertação", icon: "🔥",
        questions: [{ type: "choice", question: "Que mar o povo de Israel atravessou?", options: ["Mar Morto", "Mar Mediterrâneo", "Mar Vermelho", "Mar da Galileia"], correctIndex: 2, xp: 15 }]
      }
    ]
  },
  {
    id: "unit_4",
    title: "A Conquista da Terra Prometida & Os Juízes",
    icon: "⚔️",
    desc: "Josué, Débora, Gideão e Sansão.",
    lessons: [
      {
        id: "les_4_1", title: "A Queda de Jericó", icon: "🎺",
        questions: [{ type: "choice", question: "Quem sucedeu Moisés na liderança de Israel?", options: ["Calebe", "Josué", "Gideão", "Davi"], correctIndex: 1, xp: 15 }]
      }
    ]
  },
  {
    id: "unit_5",
    title: "O Reino Unido de Israel",
    icon: "👑",
    desc: "Saul, Davi e o Templo de Salomão.",
    lessons: [
      {
        id: "les_5_1", title: "O Homem Segundo o Coração de Deus", icon: "🛡️",
        questions: [{ type: "choice", question: "Quem foi o segundo rei de Israel?", options: ["Saul", "Salomão", "Jeroboão", "Davi"], correctIndex: 3, xp: 15 }]
      }
    ]
  },
  {
    id: "unit_6",
    title: "Os Grandes Profetas & O Cativeiro",
    icon: "📜",
    desc: "Elias, Isaías, Jeremias e Daniel na Babilônia.",
    lessons: [
      {
        id: "les_6_1", title: "O Profeta de Fogo", icon: "🔥",
        questions: [{ type: "choice", question: "Qual profeta foi arrebatado num redemoinho?", options: ["Eliseu", "Elias", "Enoque", "Isaías"], correctIndex: 1, xp: 15 }]
      }
    ]
  },
  {
    id: "unit_7",
    title: "Os Evangelhos & A Vida de Cristo",
    icon: "✝️",
    desc: "Encarnação, Milagres, Sermão da Montanha e Parábolas.",
    lessons: [
      {
        id: "les_7_1", title: "O Nascimento do Messias", icon: "🌟",
        questions: [{ type: "choice", question: "Em que cidade Jesus nasceu?", options: ["Nazaré", "Jerusalém", "Belém", "Cafarnaum"], correctIndex: 2, xp: 15 }]
      }
    ]
  },
  {
    id: "unit_8",
    title: "A Paixão, Ressurreição & A Grande Comissão",
    icon: "🌅",
    desc: "A Cruz, a vitória sobre a morte e o envio.",
    lessons: [
      {
        id: "les_8_1", title: "A Vitória Sobre a Morte", icon: "🕊️",
        questions: [{ type: "choice", question: "Ao terceiro dia, o que aconteceu com Jesus?", options: ["Foi levado aos céus", "Ressuscitou", "Apareceu a Pilatos", "Nenhuma das alternativas"], correctIndex: 1, xp: 15 }]
      }
    ]
  },
  {
    id: "unit_9",
    title: "A Igreja Primitiva & As Viagens de Paulo",
    icon: "🚢",
    desc: "Pentecostes, expansão missionária e epístolas.",
    lessons: [
      {
        id: "les_9_1", title: "O Apóstolo dos Gentios", icon: "📖",
        questions: [{ type: "choice", question: "Para onde Paulo estava indo quando teve sua conversão?", options: ["Roma", "Éfeso", "Damasco", "Jerusalém"], correctIndex: 2, xp: 15 }]
      }
    ]
  },
  {
    id: "unit_10",
    title: "Profecias Finais & A Nova Jerusalém",
    icon: "🏰",
    desc: "O Santuário Celestial, a Segunda Vinda e o Apocalipse.",
    lessons: [
      {
        id: "les_10_1", title: "O Alfa e o Ômega", icon: "⏳",
        questions: [{ type: "choice", question: "Quem escreveu o livro do Apocalipse?", options: ["João", "Pedro", "Paulo", "Tiago"], correctIndex: 0, xp: 15 }]
      }
    ]
  }
];

const content = `/**
 * VERBUM — Currículo Bíblico e Banco de Questões
 * Lições interativas de múltipla escolha, ordenação de versículos, preenchimento de lacunas e questões discursivas avaliadas por IA.
 */

export const BIBLE_CURRICULUM = ${JSON.stringify(BIBLE_CURRICULUM, null, 2)};
`;

fs.writeFileSync('js/src/legacy/bibleData.js', content);
console.log('bibleData.js atualizado com as 10 unidades.');
