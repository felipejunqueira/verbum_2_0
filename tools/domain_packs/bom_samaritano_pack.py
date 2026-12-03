"""
Domain Pack: Parábola do Bom Samaritano (Lucas 10:25-37).

Micro-mundo teológico fechado com exatamente:
- 8 passagens bíblicas granulares (`Lucas 10:25-29` até `Lucas 10:36-37`)
- 10 nós (`Viajante`, `Estrada`, `Assaltantes`, `Sacerdote`, `Levita`,
          `Samaritano`, `Jumento`, `Hospedaria`, `Hospedeiro`, `Proximo`)
- 9 arestas direcionadas tipadas
"""

from __future__ import annotations

from typing import Any

PACK_ID: str = "bom_samaritano"

METADATA: dict[str, Any] = {
    "pack_id": PACK_ID,
    "name": "Parábola do Bom Samaritano (Lucas 10:25-37)",
    "domain": "teologia_biblica",
    "source_reference": "Lucas 10:25-37",
    "version": "1.0.0",
    "description": (
        "Micro-mundo da Parábola do Bom Samaritano contendo exclusivamente 8 passagens "
        "granulares de Lucas 10:25-37, seus 10 nós conceituais e 9 arestas causais direcionadas."
    ),
    "expected_counts": {
        "passages": 8,
        "nodes": 10,
        "edges": 9,
    },
    "max_db_size_bytes": 500 * 1024,
    "fts_queries": [
        "samaritano hospedaria",
        "viajante estrada jerico assaltantes",
        "sacerdote ferido ignorou",
        "levita ferido",
        "samaritano compaixao oleo vinho",
        "denarios hospedeiro",
        "proximo misericordia",
    ],
    "ppr_test": {
        "seeds": ["Samaritano"],
        "expected_top": [
            "Samaritano",
            "Viajante",
            "Jumento",
            "Hospedaria",
            "Hospedeiro",
            "Proximo",
            "Estrada",
        ],
        "top_k": 7,
    },
    "bfs_tests": [
        {
            "label": "lc10_samaritano_to_estrada",
            "start": "Samaritano",
            "goal": "Estrada",
            "expected_path": ["Samaritano", "Viajante", "Estrada"],
        },
        {
            "label": "lc10_assaltantes_to_estrada",
            "start": "Assaltantes",
            "goal": "Estrada",
            "expected_path": ["Assaltantes", "Viajante", "Estrada"],
        },
        {
            "label": "lc10_sacerdote_to_estrada",
            "start": "Sacerdote",
            "goal": "Estrada",
            "expected_path": ["Sacerdote", "Viajante", "Estrada"],
        },
        {
            "label": "lc10_levita_to_estrada",
            "start": "Levita",
            "goal": "Estrada",
            "expected_path": ["Levita", "Viajante", "Estrada"],
        },
        {
            "label": "lc10_samaritano_to_hospedeiro",
            "start": "Samaritano",
            "goal": "Hospedeiro",
            "expected_path": ["Samaritano", "Hospedeiro"],
        },
        {
            "label": "lc10_samaritano_to_proximo",
            "start": "Samaritano",
            "goal": "Proximo",
            "expected_path": ["Samaritano", "Proximo"],
        },
    ],
}

# Passagens textuais granulares (IDs 1..8): (referencia, texto)
PASSAGES: list[tuple[str, str]] = [
    (
        "Lucas 10:25-29",
        "Um doutor da lei perguntou a Jesus o que fazer para herdar a vida eterna e, querendo justificar-se, perguntou: Quem é o meu próximo?",
    ),
    (
        "Lucas 10:30",
        "Um viajante descia pela estrada de Jerusalém para Jericó e caiu nas mãos de assaltantes, que o despojaram, o espancaram, o feriram e o deixaram semimorto à beira da estrada.",
    ),
    (
        "Lucas 10:31",
        "Por acaso descia um sacerdote por aquela mesma estrada; quando viu o viajante ferido, passou pelo outro lado e o ignorou.",
    ),
    (
        "Lucas 10:32",
        "Do mesmo modo um levita chegou ao lugar, viu o viajante ferido e também passou de largo pelo outro lado, ignorando-o.",
    ),
    (
        "Lucas 10:33-34a",
        "Mas um samaritano, que estava de viagem, chegou onde se encontrava o viajante ferido e, quando o viu, teve compaixão dele, aproximou-se e tratou suas feridas com óleo e vinho, enfaixando-as.",
    ),
    (
        "Lucas 10:34b",
        "Em seguida, o samaritano colocou o viajante sobre o seu próprio jumento, levou-o até uma hospedaria e cuidou dele.",
    ),
    (
        "Lucas 10:35",
        "No dia seguinte, o samaritano tirou dois denários, entregou-os ao hospedeiro e confiou-lhe os cuidados do viajante, prometendo pagar na volta qualquer despesa adicional.",
    ),
    (
        "Lucas 10:36-37",
        "Jesus perguntou qual dos três se tornou o próximo do homem que caiu nas mãos dos assaltantes. O doutor da lei respondeu: Aquele que teve misericórdia dele. Jesus concluiu: Vá e faça o mesmo — o samaritano exemplifica o conceito de próximo.",
    ),
]

# Nós do Grafo (IDs 1..10): (nome, tipo, aliases separados por |)
NODES: list[tuple[str, str, str]] = [
    (
        "Viajante",
        "PERSONAGEM",
        "viajante|homem|ferido|vitima|vítima|homem ferido|semimorto|homem assaltado",
    ),
    (
        "Estrada",
        "LUGAR",
        "estrada|estrada jerusalem a jerico|jerusalem a jerico|jerusalém a jericó|caminho|caminho de jerico|jerusalem|jerico|jericó",
    ),
    (
        "Assaltantes",
        "AGENTE",
        "assaltantes|ladroes|ladrões|salteadores|bandidos|criminosos|assalto|roubaram",
    ),
    (
        "Sacerdote",
        "PERSONAGEM",
        "sacerdote|padre|lider religioso|líder religioso|religioso",
    ),
    (
        "Levita",
        "PERSONAGEM",
        "levita|auxiliar do templo|servo do templo",
    ),
    (
        "Samaritano",
        "PERSONAGEM",
        "samaritano|bom samaritano|estrangeiro|viajante de samaria",
    ),
    (
        "Jumento",
        "MEIO",
        "jumento|animal|cavalgadura|montaria|burro",
    ),
    (
        "Hospedaria",
        "LUGAR",
        "hospedaria|estalagem|pousada|abrigo|albergue",
    ),
    (
        "Hospedeiro",
        "PERSONAGEM",
        "hospedeiro|dono da hospedaria|estalajadeiro|dono da pousada",
    ),
    (
        "Proximo",
        "CONCEITO",
        "proximo|próximo|licao moral|lição moral|misericordia|misericórdia|amor ao proximo|amor ao próximo|compaixao pratica|compaixão prática|quem e o meu proximo",
    ),
]

# Arestas direcionadas (9 arestas): (origem_nome, destino_nome, relacao, peso, referencia_passagem_ou_None)
EDGES: list[tuple[str, str, str, float, str | None]] = [
    ("Viajante", "Estrada", "PERCORRE", 1.0, "Lucas 10:30"),
    ("Assaltantes", "Viajante", "ATACA_E_FERE", 1.0, "Lucas 10:30"),
    ("Sacerdote", "Viajante", "VE_E_IGNORA", 1.0, "Lucas 10:31"),
    ("Levita", "Viajante", "VE_E_IGNORA", 1.0, "Lucas 10:32"),
    ("Samaritano", "Viajante", "SENTE_COMPAIXAO_E_CUIDA_DE", 1.0, "Lucas 10:33-34a"),
    ("Samaritano", "Jumento", "COLOCA_VIAJANTE_NO", 1.0, "Lucas 10:34b"),
    ("Samaritano", "Hospedaria", "LEVA_VIAJANTE_ATE", 1.0, "Lucas 10:34b"),
    ("Samaritano", "Hospedeiro", "PAGA_E_CONFIA_CUIDADOS_AO", 1.0, "Lucas 10:35"),
    ("Samaritano", "Proximo", "EXEMPLIFICA_CONCEITO_DE", 1.0, "Lucas 10:36-37"),
]
