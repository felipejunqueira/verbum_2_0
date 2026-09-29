/**
 * VERBUM — Linha do Tempo Sagrada (Cronologia Bíblica)
 * Mini-jogo interativo de ordenação de grandes eventos históricos e salvíficos das Sagradas Escrituras.
 */

const TIMELINE_STAGES_DATABASE = [
  {
    id: "stage_1",
    title: "A Aliança Antiga e os Patriarcas",
    era: "Gênesis e Êxodo",
    desc: "Ordene os primeiros grandes marcos da humanidade e dos Patriarcas de Israel.",
    xp: 40,
    events: [
      {
        id: "ev_1",
        title: "A Criação do Universo e do Homem",
        ref: "Gênesis 1-2",
        order: 1,
        icon: "🌱",
        desc: "Deus cria os céus, a terra e o ser humano à Sua imagem."
      },
      {
        id: "ev_2",
        title: "O Dilúvio e a Aliança com Noé",
        ref: "Gênesis 6-9",
        order: 2,
        icon: "🕊️",
        desc: "O juízo sobre as águas e o arco-íris da promessa."
      },
      {
        id: "ev_3",
        title: "O Chamado de Abraão",
        ref: "Gênesis 12",
        order: 3,
        icon: "⛺",
        desc: "Deus chama Abraão para sair da sua terra e ser pai de muitas nações."
      },
      {
        id: "ev_4",
        title: "O Êxodo e a Abertura do Mar Vermelho",
        ref: "Êxodo 14",
        order: 4,
        icon: "🌊",
        desc: "Libertação do povo de Israel do cativeiro do Egito sob Moisés."
      }
    ]
  },
  {
    id: "stage_2",
    title: "O Reino Unido e os Grandes Profetas",
    era: "Monarquia e Sabedoria",
    desc: "Ordene os acontecimentos da era de ouro dos Reis e Profetas de Israel.",
    xp: 50,
    events: [
      {
        id: "ev_5",
        title: "Davi é Ungido Rei de Israel",
        ref: "1 Samuel 16",
        order: 1,
        icon: "👑",
        desc: "O jovem pastor é escolhido por Deus como homem segundo o Seu coração."
      },
      {
        id: "ev_6",
        title: "Salomão Constrói o Primeiro Templo",
        ref: "1 Reis 6",
        order: 2,
        icon: "🏛️",
        desc: "A consagração do suntuoso Templo do Senhor em Jerusalém."
      },
      {
        id: "ev_7",
        title: "Elias e o Fogo no Monte Carmelo",
        ref: "1 Reis 18",
        order: 3,
        icon: "🔥",
        desc: "Deus responde com fogo do céu contra os profetas de Baal."
      },
      {
        id: "ev_8",
        title: "O Cativeiro e Daniel na Babilônia",
        ref: "Daniel 1-6",
        order: 4,
        icon: "🦁",
        desc: "Fidelidade e visões proféticas durante o exílio babilônico."
      }
    ]
  },
  {
    id: "stage_3",
    title: "O Cumprimento em Cristo e a Igreja Primitiva",
    era: "Novo Testamento",
    desc: "Ordene os momentos centrais do Evangelho e da expansão da Igreja.",
    xp: 60,
    events: [
      {
        id: "ev_9",
        title: "O Nascimento de Jesus em Belém",
        ref: "Lucas 2",
        order: 1,
        icon: "⭐",
        desc: "O Verbo se faz carne e habita entre nós."
      },
      {
        id: "ev_10",
        title: "O Sermão da Montanha e o Ministério",
        ref: "Mateus 5-7",
        order: 2,
        icon: "⛰️",
        desc: "Os ensinamentos do Reino e as Bem-Aventuranças."
      },
      {
        id: "ev_11",
        title: "A Morte e Ressurreição de Jesus",
        ref: "João 19-20",
        order: 3,
        icon: "✝️",
        desc: "O sacrifício na cruz e a vitória definitiva sobre a morte."
      },
      {
        id: "ev_12",
        title: "O Derramamento do Espírito Santo no Pentecostes",
        ref: "Atos 2",
        order: 4,
        icon: "🕊️",
        desc: "O nascimento da Igreja e o envio dos Apóstolos às nações."
      }
    ]
  }
];

if (typeof module !== "undefined" && module.exports) {
  module.exports = { TIMELINE_STAGES_DATABASE };
}
