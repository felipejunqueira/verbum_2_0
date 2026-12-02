"""
Domain Pack: Parábola do Semeador (Mateus 13:3-23).

Micro-mundo teológico fechado com exatamente:
- 1 passagem bíblica (`Mateus 13:3-23`)
- 9 nós (`Semente`, `Beira_do_Caminho`, `Aves`, `Solo_Pedregoso`, `Raiz`,
         `Sol`, `Espinhos`, `Boa_Terra`, `Fruto`)
- 9 arestas direcionadas tipadas

Exemplo de como criar um novo Domain Pack (ex.: `bioblocks_glicolise_pack.py`)
e plugá-lo ao motor sem alterar nenhuma linha de `build_knowledge_db.py`:

```python
# tools/domain_packs/bioblocks_glicolise_pack.py
PACK_ID = "bioblocks_glicolise"

METADATA = {
    "pack_id": "bioblocks_glicolise",
    "name": "Via Glicolítica (BioBlocks)",
    "domain": "bioquimica",
    "source_reference": "Lehninger Cap. 14",
    "version": "1.0.0",
    "description": "Subgrafo metabólico da glicólise.",
    "expected_counts": {"passages": 1, "nodes": 4, "edges": 3},
    "fts_queries": ["glicose hexoquinase piruvato"],
    "ppr_test": {"seeds": ["Glicose"], "expected_top": ["Glicose_6_Fosfato", "Piruvato"], "top_k": 5},
    "bfs_tests": [{"start": "Glicose", "goal": "Piruvato", "expected_path": ["Glicose", "Glicose_6_Fosfato", "Piruvato"]}],
}

PASSAGES = [
    ("Lehninger 14.1", "A glicose é fosforilada pela hexoquinase em glicose-6-fosfato até gerar piruvato."),
]

NODES = [
    ("Glicose", "METABOLITO", "glicose|glucose|c6h12o6"),
    ("Glicose_6_Fosfato", "METABOLITO", "glicose-6-fosfato|g6p"),
    ("Piruvato", "METABOLITO", "piruvato|acido piruvico"),
    ("Hexoquinase", "ENZIMA", "hexoquinase|hk"),
]

EDGES = [
    ("Glicose", "Glicose_6_Fosfato", "CONVERTE_EM", 1.0, "Lehninger 14.1"),
    ("Hexoquinase", "Glicose", "CATALISA", 1.0, "Lehninger 14.1"),
    ("Glicose_6_Fosfato", "Piruvato", "ORIGINA", 1.0, "Lehninger 14.1"),
]
```

Depois basta executar:
    `python3 tools/build_knowledge_db.py --pack bioblocks_glicolise`
"""

from __future__ import annotations

from typing import Any

PACK_ID: str = "semeador"

METADATA: dict[str, Any] = {
    "pack_id": PACK_ID,
    "name": "Parábola do Semeador (Mateus 13:3-23)",
    "domain": "teologia_biblica",
    "source_reference": "Mateus 13:3-23",
    "version": "1.0.0",
    "description": (
        "Micro-mundo da Parábola do Semeador contendo exclusivamente a passagem "
        "de Mateus 13:3-23, seus 9 nós conceituais e 9 arestas causais direcionadas."
    ),
    "expected_counts": {
        "passages": 1,
        "nodes": 9,
        "edges": 9,
    },
    "max_db_size_bytes": 500 * 1024,
    "fts_queries": [
        "semeador semente espinhos boa terra fruto",
        "beira caminho aves maligno",
        "pedregoso raiz sol tribulacao perseguicao",
        "cuidados riquezas frut*",
    ],
    "ppr_test": {
        "seeds": ["Semente"],
        "expected_top": [
            "Semente",
            "Beira_do_Caminho",
            "Solo_Pedregoso",
            "Espinhos",
            "Boa_Terra",
            "Raiz",
            "Fruto",
        ],
        "top_k": 7,
    },
    "bfs_tests": [
        {
            "label": "mt13_semente_to_fruto",
            "start": "Semente",
            "goal": "Fruto",
            "expected_path": ["Semente", "Boa_Terra", "Fruto"],
        },
        {
            "label": "mt13_semente_to_raiz",
            "start": "Semente",
            "goal": "Raiz",
            "expected_path": ["Semente", "Solo_Pedregoso", "Raiz"],
        },
        {
            "label": "mt13_sol_to_raiz",
            "start": "Sol",
            "goal": "Raiz",
            "expected_path": ["Sol", "Solo_Pedregoso", "Raiz"],
        },
        {
            "label": "mt13_espinhos_to_fruto",
            "start": "Espinhos",
            "goal": "Fruto",
            "expected_path": ["Espinhos", "Semente", "Boa_Terra", "Fruto"],
        },
        {
            "label": "mt13_aves_to_beira_do_caminho",
            "start": "Aves",
            "goal": "Beira_do_Caminho",
            "expected_path": ["Aves", "Beira_do_Caminho"],
        },
    ],
}

# Passagens textuais: (referencia, texto)
PASSAGES: list[tuple[str, str]] = [
    (
        "Mateus 13:3-23",
        "Eis que o semeador saiu a semear. Uma parte da semente caiu à beira do caminho, e vieram as aves e a comeram; ouve a palavra e não a entende, e vem o maligno e arrebata o que foi semeado. Outra caiu em solo pedregoso, onde não havia muita terra; e, não tendo raiz, secou quando veio o sol, representando quem desiste na tribulação ou perseguição. Outra caiu entre espinhos, e os espinhos cresceram e a sufocaram; são os cuidados do mundo e o engano das riquezas que sufocam a palavra, tornando-a infrutífera. Mas a que caiu em boa terra é o que ouve e compreende a palavra, e dá fruto, produzindo a cem, a sessenta e a trinta por um.",
    ),
]

# Nós do Grafo: (nome, tipo, aliases separados por | em minúsculas)
NODES: list[tuple[str, str, str]] = [
    ("Semente", "SIMBOLO", "semente|palavra|palavra de deus|mensagem do reino|evangelho"),
    ("Beira_do_Caminho", "SOLO", "beira do caminho|caminho|coração sem entendimento|coracao sem entendimento|não entende|nao entende"),
    ("Aves", "AGENTE", "aves|pássaros|passaros|maligno|inimigo|diabo"),
    ("Solo_Pedregoso", "SOLO", "solo pedregoso|pedregoso|pedregais|pedras|fé superficial|fe superficial"),
    ("Raiz", "CONCEITO", "raiz|raízes|raizes|profundidade|firmeza"),
    ("Sol", "AGENTE", "sol|calor|tribulação|tribulacao|perseguição|perseguicao|provação|provacao"),
    ("Espinhos", "SOLO", "espinhos|espinheiros|preocupações|preocupacoes|cuidados do mundo|riquezas|engano das riquezas"),
    ("Boa_Terra", "SOLO", "boa terra|terra boa|solo fértil|solo fertil|terra fértil|terra fertil|ouve e compreende"),
    ("Fruto", "CONCEITO", "fruto|frutos|colheita|perseverança|perseveranca|produz fruto|cem por um"),
]

# Arestas direcionadas: (origem_nome, destino_nome, relacao, peso, referencia_passagem_ou_None)
EDGES: list[tuple[str, str, str, float, str | None]] = [
    ("Semente", "Beira_do_Caminho", "CAI_EM", 1.0, "Mateus 13:3-23"),
    ("Aves", "Beira_do_Caminho", "ROUBA_EM", 1.0, "Mateus 13:3-23"),
    ("Semente", "Solo_Pedregoso", "CAI_EM", 1.0, "Mateus 13:3-23"),
    ("Solo_Pedregoso", "Raiz", "CARECE_DE", 1.0, "Mateus 13:3-23"),
    ("Sol", "Solo_Pedregoso", "QUEIMA_EM", 1.0, "Mateus 13:3-23"),
    ("Semente", "Espinhos", "CAI_EM", 1.0, "Mateus 13:3-23"),
    ("Espinhos", "Semente", "SUFOCA_EM", 1.0, "Mateus 13:3-23"),
    ("Semente", "Boa_Terra", "CAI_EM", 1.0, "Mateus 13:3-23"),
    ("Boa_Terra", "Fruto", "PRODUZ", 1.0, "Mateus 13:3-23"),
]
