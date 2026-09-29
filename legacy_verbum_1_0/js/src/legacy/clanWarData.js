/**
 * VERBUM — Guerra das Tribos: Batalha dos Clãs (6 vs 6 Bíblico)
 * Dados dos Esquadrões das 12 Tribos com Comandantes, Vanguarda, Arqueiros e Sacerdotes de Suporte.
 */

const CLAN_WAR_UNITS_DATABASE = {
  juda: {
    clanName: "Tribo de Judá",
    symbol: "🦁",
    themeColor: "#F59E0B",
    squadName: "Leões de Sião",
    squad: [
      { id: "u_juda_1", name: "Rei Davi", role: "Comandante", type: "commander", icon: "👑", hp: 35, maxHp: 35, atk: 10, def: 8, ability: "Grito do Ungido (+4 Atk para todo o esquadrão)" },
      { id: "u_juda_2", name: "Valente de Gate", role: "Vanguarda", type: "frontline", icon: "⚔️", hp: 25, maxHp: 25, atk: 8, def: 7, ability: "Investida Pesada" },
      { id: "u_juda_3", name: "Guerreiro do Cetro", role: "Vanguarda", type: "frontline", icon: "🛡️", hp: 25, maxHp: 25, atk: 7, def: 8, ability: "Muralha de Bronze" },
      { id: "u_juda_4", name: "Arqueiro de Belém", role: "Retaguarda", type: "ranged", icon: "🏹", hp: 18, maxHp: 18, atk: 9, def: 4, ability: "Flecha Certeira" },
      { id: "u_juda_5", name: "Fundibulário Real", role: "Retaguarda", type: "ranged", icon: "🎯", hp: 18, maxHp: 18, atk: 9, def: 4, ability: "Pedra Sagrada" },
      { id: "u_juda_6", name: "Levita de Louvor", role: "Suporte", type: "support", icon: "🎺", hp: 20, maxHp: 20, atk: 4, def: 6, ability: "Cântico de Triunfo (+6 HP para a tropa)" }
    ]
  },
  levi: {
    clanName: "Tribo de Levi",
    symbol: "📜",
    themeColor: "#8B5CF6",
    squadName: "Guardiões do Tabernáculo",
    squad: [
      { id: "u_levi_1", name: "Moisés, o Profeta", role: "Comandante", type: "commander", icon: "📜", hp: 32, maxHp: 32, atk: 8, def: 10, ability: "Vara de Deus (Cura +8 e Escudo Divino)" },
      { id: "u_levi_2", name: "Guardião da Arca", role: "Vanguarda", type: "frontline", icon: "🛡️", hp: 26, maxHp: 26, atk: 6, def: 9, ability: "Proteção Sagrada" },
      { id: "u_levi_3", name: "Guerreiro da Aliança", role: "Vanguarda", type: "frontline", icon: "⚔️", hp: 24, maxHp: 24, atk: 7, def: 7, ability: "Golpe da Retidão" },
      { id: "u_levi_4", name: "Arqueiro de Siló", role: "Retaguarda", type: "ranged", icon: "🏹", hp: 18, maxHp: 18, atk: 8, def: 5, ability: "Flecha Consagrada" },
      { id: "u_levi_5", name: "Atirador do Templo", role: "Retaguarda", type: "ranged", icon: "🎯", hp: 18, maxHp: 18, atk: 8, def: 5, ability: "Impacto de Fé" },
      { id: "u_levi_6", name: "Sumo Sacerdote Arão", role: "Suporte", type: "support", icon: "✨", hp: 22, maxHp: 22, atk: 4, def: 8, ability: "Bênção Aarônica (+10 Cura em área)" }
    ]
  },
  benjamim: {
    clanName: "Tribo de Benjamim",
    symbol: "🏹",
    themeColor: "#EC4899",
    squadName: "Arqueiros Destros de Gibeá",
    squad: [
      { id: "u_benj_1", name: "Comandante Jonatas", role: "Comandante", type: "commander", icon: "👑", hp: 30, maxHp: 30, atk: 11, def: 7, ability: "Tiro do Amor Fraternal (Dano Crítico Duplo)" },
      { id: "u_benj_2", name: "Valente Ambidestro", role: "Vanguarda", type: "frontline", icon: "⚔️", hp: 24, maxHp: 24, atk: 8, def: 6, ability: "Espada Dupla" },
      { id: "u_benj_3", name: "Guardião da Colina", role: "Vanguarda", type: "frontline", icon: "🛡️", hp: 26, maxHp: 26, atk: 6, def: 8, ability: "Barreira de Escudos" },
      { id: "u_benj_4", name: "Arqueiro Canhoto", role: "Retaguarda", type: "ranged", icon: "🏹", hp: 19, maxHp: 19, atk: 10, def: 4, ability: "Disparo Inesquivável" },
      { id: "u_benj_5", name: "Fundibulário Fiel", role: "Retaguarda", type: "ranged", icon: "🎯", hp: 19, maxHp: 19, atk: 10, def: 4, ability: "Fio de Cabelo (Certeiro)" },
      { id: "u_benj_6", name: "Intercessor Guerreiro", role: "Suporte", type: "support", icon: "🎺", hp: 20, maxHp: 20, atk: 5, def: 6, ability: "Toque de Alarme (+3 Agilidade)" }
    ]
  },
  efraim: {
    clanName: "Tribo de Efraim",
    symbol: "🍇",
    themeColor: "#10B981",
    squadName: "Carros de Guerra de Josué",
    squad: [
      { id: "u_efr_1", name: "Josué, Filho de Num", role: "Comandante", type: "commander", icon: "☀️", hp: 36, maxHp: 36, atk: 10, def: 9, ability: "Sol de Gibeom (Ataque Extra e Imunidade)" },
      { id: "u_efr_2", name: "Carro de Ferro", role: "Vanguarda", type: "frontline", icon: "⚔️", hp: 28, maxHp: 28, atk: 8, def: 8, ability: "Atropelamento" },
      { id: "u_efr_3", name: "Valente de Siquém", role: "Vanguarda", type: "frontline", icon: "🛡️", hp: 25, maxHp: 25, atk: 7, def: 8, ability: "Defesa Inabalável" },
      { id: "u_efr_4", name: "Arqueiro do Monte", role: "Retaguarda", type: "ranged", icon: "🏹", hp: 18, maxHp: 18, atk: 9, def: 4, ability: "Chuva de Flechas" },
      { id: "u_efr_5", name: "Atirador Fértil", role: "Retaguarda", type: "ranged", icon: "🎯", hp: 18, maxHp: 18, atk: 9, def: 4, ability: "Impacto Duplo" },
      { id: "u_efr_6", name: "Sacerdote da Promessa", role: "Suporte", type: "support", icon: "🕊️", hp: 20, maxHp: 20, atk: 4, def: 7, ability: "Frutificação (+6 Vida)" }
    ]
  },
  manasses: {
    clanName: "Tribo de Manassés",
    symbol: "🛡️",
    themeColor: "#6366F1",
    squadName: "Guerreiros do Além-Jordão",
    squad: [
      { id: "u_man_1", name: "Gideão, o Juiz", role: "Comandante", type: "commander", icon: "🎺", hp: 34, maxHp: 34, atk: 9, def: 9, ability: "Trombetas de Midiã (Confusão no inimigo)" },
      { id: "u_man_2", name: "Guerreiro de Ofra", role: "Vanguarda", type: "frontline", icon: "⚔️", hp: 26, maxHp: 26, atk: 8, def: 7, ability: "Investida Noturna" },
      { id: "u_man_3", name: "Valente do Jordão", role: "Vanguarda", type: "frontline", icon: "🛡️", hp: 25, maxHp: 25, atk: 7, def: 8, ability: "Escudo do Deserto" },
      { id: "u_man_4", name: "Arqueiro de Gileade", role: "Retaguarda", type: "ranged", icon: "🏹", hp: 18, maxHp: 18, atk: 9, def: 4, ability: "Flecha Silenciosa" },
      { id: "u_man_5", name: "Fundibulário de Basã", role: "Retaguarda", type: "ranged", icon: "🎯", hp: 18, maxHp: 18, atk: 8, def: 5, ability: "Pedra da Fé" },
      { id: "u_man_6", name: "Profeta de Gileade", role: "Suporte", type: "support", icon: "🕊️", hp: 20, maxHp: 20, atk: 4, def: 7, ability: "Bálsamo de Gileade (+5 Cura)" }
    ]
  },
  zebulom: {
    clanName: "Tribo de Zebulom",
    symbol: "⛵",
    themeColor: "#0EA5E9",
    squadName: "Navegantes de Porto Seguro",
    squad: [
      { id: "u_zeb_1", name: "Eliabe, Capitão Naval", role: "Comandante", type: "commander", icon: "⛵", hp: 32, maxHp: 32, atk: 9, def: 8, ability: "Maré de Guerra (+3 Atk para retaguarda)" },
      { id: "u_zeb_2", name: "Marinheiro de Sidom", role: "Vanguarda", type: "frontline", icon: "⚔️", hp: 24, maxHp: 24, atk: 8, def: 7, ability: "Golpe das Ondas" },
      { id: "u_zeb_3", name: "Guerreiro Costeiro", role: "Vanguarda", type: "frontline", icon: "🛡️", hp: 25, maxHp: 25, atk: 7, def: 8, ability: "Muralha de Coral" },
      { id: "u_zeb_4", name: "Arponeiro Sagrado", role: "Retaguarda", type: "ranged", icon: "🏹", hp: 19, maxHp: 19, atk: 9, def: 4, ability: "Arpão Certeiro" },
      { id: "u_zeb_5", name: "Atirador do Porto", role: "Retaguarda", type: "ranged", icon: "🎯", hp: 18, maxHp: 18, atk: 8, def: 5, ability: "Disparo Naval" },
      { id: "u_zeb_6", name: "Mercador Abençoado", role: "Suporte", type: "support", icon: "💰", hp: 20, maxHp: 20, atk: 3, def: 7, ability: "Provisão Marítima (+6 HP)" }
    ]
  },
  issacar: {
    clanName: "Tribo de Issacar",
    symbol: "⏳",
    themeColor: "#F97316",
    squadName: "Sábios dos Tempos",
    squad: [
      { id: "u_iss_1", name: "Tola, Juiz de Israel", role: "Comandante", type: "commander", icon: "⏳", hp: 30, maxHp: 30, atk: 8, def: 10, ability: "Discernimento (+50% Def para o esquadrão)" },
      { id: "u_iss_2", name: "Valente Estudioso", role: "Vanguarda", type: "frontline", icon: "⚔️", hp: 24, maxHp: 24, atk: 7, def: 8, ability: "Golpe Calculado" },
      { id: "u_iss_3", name: "Guardião do Pergaminho", role: "Vanguarda", type: "frontline", icon: "🛡️", hp: 26, maxHp: 26, atk: 6, def: 9, ability: "Defesa Sábia" },
      { id: "u_iss_4", name: "Vigia do Oriente", role: "Retaguarda", type: "ranged", icon: "🏹", hp: 18, maxHp: 18, atk: 8, def: 5, ability: "Flecha Profética" },
      { id: "u_iss_5", name: "Astrólogo do Templo", role: "Retaguarda", type: "ranged", icon: "🎯", hp: 17, maxHp: 17, atk: 9, def: 4, ability: "Estrela Guia" },
      { id: "u_iss_6", name: "Escriba Real", role: "Suporte", type: "support", icon: "📜", hp: 22, maxHp: 22, atk: 3, def: 8, ability: "Pergaminho de Sabedoria (+7 Cura)" }
    ]
  },
  "dã": {
    clanName: "Tribo de Dã",
    symbol: "⚖️",
    themeColor: "#DC2626",
    squadName: "Juízes da Serpente",
    squad: [
      { id: "u_da_1", name: "Sansão, o Nazireu", role: "Comandante", type: "commander", icon: "🦁", hp: 38, maxHp: 38, atk: 12, def: 6, ability: "Força do Espírito (Dano Devastador)" },
      { id: "u_da_2", name: "Guerreiro de Laís", role: "Vanguarda", type: "frontline", icon: "⚔️", hp: 26, maxHp: 26, atk: 9, def: 6, ability: "Mandíbula de Jumento" },
      { id: "u_da_3", name: "Valente Danita", role: "Vanguarda", type: "frontline", icon: "🛡️", hp: 24, maxHp: 24, atk: 8, def: 7, ability: "Emboscada Noturna" },
      { id: "u_da_4", name: "Atirador de Zora", role: "Retaguarda", type: "ranged", icon: "🏹", hp: 19, maxHp: 19, atk: 10, def: 3, ability: "Disparo Venenoso" },
      { id: "u_da_5", name: "Fundibulário de Estaol", role: "Retaguarda", type: "ranged", icon: "🎯", hp: 18, maxHp: 18, atk: 9, def: 4, ability: "Pedra Justa" },
      { id: "u_da_6", name: "Juiz Vigilante", role: "Suporte", type: "support", icon: "⚖️", hp: 20, maxHp: 20, atk: 4, def: 7, ability: "Sentença Justa (+5 Cura)" }
    ]
  },
  gade: {
    clanName: "Tribo de Gade",
    symbol: "⛺",
    themeColor: "#84CC16",
    squadName: "Tropa do Contra-Ataque",
    squad: [
      { id: "u_gad_1", name: "Jefté, o Gileadita", role: "Comandante", type: "commander", icon: "⚔️", hp: 35, maxHp: 35, atk: 11, def: 7, ability: "Voto de Sacrifício (Dano Crítico ao Comandante)" },
      { id: "u_gad_2", name: "Guerreiro de Ramote", role: "Vanguarda", type: "frontline", icon: "🛡️", hp: 26, maxHp: 26, atk: 8, def: 7, ability: "Investida de Fúria" },
      { id: "u_gad_3", name: "Valente do Deserto", role: "Vanguarda", type: "frontline", icon: "⛺", hp: 25, maxHp: 25, atk: 9, def: 6, ability: "Contra-Ataque Feroz" },
      { id: "u_gad_4", name: "Arqueiro Nômade", role: "Retaguarda", type: "ranged", icon: "🏹", hp: 18, maxHp: 18, atk: 9, def: 4, ability: "Flecha do Deserto" },
      { id: "u_gad_5", name: "Atirador Selvagem", role: "Retaguarda", type: "ranged", icon: "🎯", hp: 18, maxHp: 18, atk: 10, def: 3, ability: "Tiro de Sobrevivência" },
      { id: "u_gad_6", name: "Curandeiro do Jordão", role: "Suporte", type: "support", icon: "🌿", hp: 20, maxHp: 20, atk: 4, def: 6, ability: "Ervas de Gileade (+5 Cura)" }
    ]
  },
  aser: {
    clanName: "Tribo de Aser",
    symbol: "🌿",
    themeColor: "#14B8A6",
    squadName: "Guardiões do Azeite Real",
    squad: [
      { id: "u_aser_1", name: "Ana, a Profetisa", role: "Comandante", type: "commander", icon: "🕊️", hp: 30, maxHp: 30, atk: 7, def: 11, ability: "Unção Sagrada (+8 Cura em área)" },
      { id: "u_aser_2", name: "Guerreiro do Carmelo", role: "Vanguarda", type: "frontline", icon: "⚔️", hp: 24, maxHp: 24, atk: 7, def: 8, ability: "Golpe do Azeite" },
      { id: "u_aser_3", name: "Valente de Tiro", role: "Vanguarda", type: "frontline", icon: "🛡️", hp: 26, maxHp: 26, atk: 6, def: 9, ability: "Escudo de Oliva" },
      { id: "u_aser_4", name: "Arqueiro do Líbano", role: "Retaguarda", type: "ranged", icon: "🏹", hp: 18, maxHp: 18, atk: 8, def: 5, ability: "Flecha Ungida" },
      { id: "u_aser_5", name: "Atirador Fértil", role: "Retaguarda", type: "ranged", icon: "🎯", hp: 18, maxHp: 18, atk: 8, def: 5, ability: "Impacto de Fartura" },
      { id: "u_aser_6", name: "Curandeiro do Azeite", role: "Suporte", type: "support", icon: "🌿", hp: 22, maxHp: 22, atk: 3, def: 8, ability: "Bálsamo Restaurador (+7 Cura)" }
    ]
  },
  naftali: {
    clanName: "Tribo de Naftali",
    symbol: "🦌",
    themeColor: "#A855F7",
    squadName: "Gazelas de Quedes",
    squad: [
      { id: "u_naf_1", name: "Baraque, General", role: "Comandante", type: "commander", icon: "🦌", hp: 33, maxHp: 33, atk: 10, def: 8, ability: "Carga Relâmpago (+4 Atk primeira rodada)" },
      { id: "u_naf_2", name: "Corredor de Quedes", role: "Vanguarda", type: "frontline", icon: "⚔️", hp: 23, maxHp: 23, atk: 9, def: 6, ability: "Golpe Veloz" },
      { id: "u_naf_3", name: "Sentinela do Monte", role: "Vanguarda", type: "frontline", icon: "🛡️", hp: 25, maxHp: 25, atk: 7, def: 8, ability: "Defesa Ágil" },
      { id: "u_naf_4", name: "Arqueiro de Hazor", role: "Retaguarda", type: "ranged", icon: "🏹", hp: 18, maxHp: 18, atk: 10, def: 3, ability: "Disparo Veloz" },
      { id: "u_naf_5", name: "Atirador da Galiléia", role: "Retaguarda", type: "ranged", icon: "🎯", hp: 18, maxHp: 18, atk: 9, def: 4, ability: "Tiro Preciso" },
      { id: "u_naf_6", name: "Poeta Sagrado", role: "Suporte", type: "support", icon: "🎵", hp: 20, maxHp: 20, atk: 4, def: 7, ability: "Palavras Formosas (+5 Moral)" }
    ]
  },
  ruben: {
    clanName: "Tribo de Rúben",
    symbol: "🌊",
    themeColor: "#3B82F6",
    squadName: "Primogênitos da Restauração",
    squad: [
      { id: "u_rub_1", name: "Eliabe, o Primogênito", role: "Comandante", type: "commander", icon: "🌊", hp: 34, maxHp: 34, atk: 9, def: 9, ability: "Força Primogênita (+3 Atk e Def)" },
      { id: "u_rub_2", name: "Guerreiro do Mar Morto", role: "Vanguarda", type: "frontline", icon: "⚔️", hp: 26, maxHp: 26, atk: 8, def: 7, ability: "Golpe das Águas" },
      { id: "u_rub_3", name: "Valente de Hesbom", role: "Vanguarda", type: "frontline", icon: "🛡️", hp: 25, maxHp: 25, atk: 7, def: 8, ability: "Muralha Oriental" },
      { id: "u_rub_4", name: "Arqueiro do Jordão", role: "Retaguarda", type: "ranged", icon: "🏹", hp: 18, maxHp: 18, atk: 9, def: 4, ability: "Flecha do Amanhecer" },
      { id: "u_rub_5", name: "Fundibulário Matinal", role: "Retaguarda", type: "ranged", icon: "🎯", hp: 18, maxHp: 18, atk: 8, def: 5, ability: "Pedra da Aurora" },
      { id: "u_rub_6", name: "Sacerdote Restaurador", role: "Suporte", type: "support", icon: "🕊️", hp: 21, maxHp: 21, atk: 4, def: 7, ability: "Restauração Matinal (+6 Cura)" }
    ]
  }
};

const TACTICAL_ORDERS_DATABASE = [
  {
    id: "order_charge",
    name: "Investida de Fé",
    icon: "⚔️",
    desc: "A vanguarda avança causando dano massivo na linha de frente inimiga.",
    target: "frontline",
    powerMod: 1.3,
    faithCost: 2
  },
  {
    id: "order_volley",
    name: "Chuva de Flechas",
    icon: "🏹",
    desc: "Arqueiros disparam contra toda a retaguarda adversária simultaneamente.",
    target: "ranged",
    powerMod: 1.1,
    faithCost: 2
  },
  {
    id: "order_shofar",
    name: "Toque do Shofar",
    icon: "🎺",
    desc: "O clamor sagrado eleva a moral, aumentando o ataque do time em +4 na rodada.",
    target: "all_buff",
    powerMod: 1.0,
    faithCost: 3
  },
  {
    id: "order_shield",
    name: "Muralha de Oração",
    icon: "🛡️",
    desc: "Ergue escudos espirituais reduzindo 50% do dano sofrido e curando +5 HP.",
    target: "defense_heal",
    powerMod: 0.8,
    faithCost: 2
  }
];

if (typeof module !== "undefined" && module.exports) {
  module.exports = { CLAN_WAR_UNITS_DATABASE, TACTICAL_ORDERS_DATABASE };
}
