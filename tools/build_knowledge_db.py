#!/usr/bin/env python3
"""
Motor agnóstico de construção do Grafo de Conhecimento e Índice FTS5 do Verbum (`conhecimento.db`).

Arquitetura Plug-and-Play (Domain Packs)
----------------------------------------
Este módulo contém **zero conteúdo de domínio embutido**. Toda a definição de
passagens, nós, aliases, arestas e autotestes semânticos reside em módulos
independentes dentro de `tools/domain_packs/` (por padrão, `semeador_pack.py`).

Para adicionar um novo domínio (por exemplo, `bioblocks_glicolise_pack.py`)
**sem alterar uma única linha deste script**:

1. Crie `tools/domain_packs/bioblocks_glicolise_pack.py` definindo:
   - `PACK_ID = "bioblocks_glicolise"`
   - `METADATA = { ... }` (metadados descritivos e critérios opcionais de autoteste)
   - `PASSAGES = [(referencia, texto), ...]`
   - `NODES = [(nome, tipo, "alias1|alias2|..."), ...]`
   - `EDGES = [(origem, destino, relacao, peso, referencia_ou_None), ...]`
2. Execute:
   `python3 tools/build_knowledge_db.py --pack bioblocks_glicolise`

Compatibilidade de Schema SQLite
--------------------------------
O schema gerado é 100% compatível com `KnowledgeGraphEngine.kt`:
- `passagens (id, referencia, texto)`
- `passagens_fts` (FTS5 external-content com `unicode61 remove_diacritics 2`)
- `grafo_nos (id, nome, tipo, aliases)`
- `grafo_arestas (origem_id, destino_id, relacao, peso, passagem_id)`
- Índices `idx_arestas_origem` e `idx_arestas_destino`
"""

from __future__ import annotations

import argparse
import hashlib
import re
import sqlite3
import sys
from collections import defaultdict, deque
from pathlib import Path
from typing import Any

TOOLS_DIR = Path(__file__).resolve().parent
if str(TOOLS_DIR) not in sys.path:
    sys.path.insert(0, str(TOOLS_DIR))

from domain_packs import DomainPack, discover_packs, load_pack  # noqa: E402

DEFAULT_PACK_ID = "semeador"

DB_PATH = TOOLS_DIR.parent / "verbum-native/app/src/main/assets/conhecimento.db"

SCHEMA_SQL = """
PRAGMA foreign_keys = ON;
PRAGMA journal_mode = DELETE;

DROP TABLE IF EXISTS grafo_arestas;
DROP TABLE IF EXISTS grafo_nos;
DROP TABLE IF EXISTS passagens_fts;
DROP TABLE IF EXISTS passagens;

CREATE TABLE passagens (
    id INTEGER PRIMARY KEY,
    referencia TEXT NOT NULL,
    texto TEXT NOT NULL
);

CREATE VIRTUAL TABLE passagens_fts USING fts5(
    referencia,
    texto,
    content='passagens',
    content_rowid='id',
    tokenize='unicode61 remove_diacritics 2'
);

CREATE TABLE grafo_nos (
    id INTEGER PRIMARY KEY,
    nome TEXT UNIQUE NOT NULL,
    tipo TEXT NOT NULL,
    aliases TEXT
);

CREATE TABLE grafo_arestas (
    origem_id INTEGER NOT NULL,
    destino_id INTEGER NOT NULL,
    relacao TEXT NOT NULL,
    peso REAL DEFAULT 1.0,
    passagem_id INTEGER,
    FOREIGN KEY (origem_id) REFERENCES grafo_nos(id),
    FOREIGN KEY (destino_id) REFERENCES grafo_nos(id),
    FOREIGN KEY (passagem_id) REFERENCES passagens(id)
);

CREATE INDEX idx_arestas_origem ON grafo_arestas(origem_id);
CREATE INDEX idx_arestas_destino ON grafo_arestas(destino_id);
"""


def build_db(pack: DomainPack | None = None, db_path: Path = DB_PATH) -> DomainPack:
    """Constrói o banco SQLite `conhecimento.db` a partir do Domain Pack informado."""
    resolved_pack = pack if pack is not None else load_pack(DEFAULT_PACK_ID)

    db_path.parent.mkdir(parents=True, exist_ok=True)
    if db_path.exists():
        db_path.unlink()

    passage_id_by_ref = {ref: idx + 1 for idx, (ref, _) in enumerate(resolved_pack.passages)}
    node_id_by_name = {nome: idx + 1 for idx, (nome, _, _) in enumerate(resolved_pack.nodes)}

    conn = sqlite3.connect(str(db_path))
    try:
        conn.executescript(SCHEMA_SQL)

        # 1. Inserir passagens e indexar FTS5
        conn.executemany(
            "INSERT INTO passagens (id, referencia, texto) VALUES (?, ?, ?)",
            [(idx + 1, ref, txt) for idx, (ref, txt) in enumerate(resolved_pack.passages)],
        )
        conn.execute("INSERT INTO passagens_fts(passagens_fts) VALUES('rebuild')")

        # 2. Inserir nós
        conn.executemany(
            "INSERT INTO grafo_nos (id, nome, tipo, aliases) VALUES (?, ?, ?, ?)",
            [
                (idx + 1, nome, tipo, aliases)
                for idx, (nome, tipo, aliases) in enumerate(resolved_pack.nodes)
            ],
        )

        # 3. Validar e inserir arestas direcionadas
        edge_rows = []
        for origem, destino, relacao, peso, ref in resolved_pack.edges:
            if origem not in node_id_by_name:
                raise KeyError(f"Nó de origem desconhecido: {origem}")
            if destino not in node_id_by_name:
                raise KeyError(f"Nó de destino desconhecido: {destino}")
            pid = passage_id_by_ref[ref] if ref is not None else None
            edge_rows.append(
                (node_id_by_name[origem], node_id_by_name[destino], relacao, float(peso), pid)
            )

        conn.executemany(
            "INSERT INTO grafo_arestas (origem_id, destino_id, relacao, peso, passagem_id) "
            "VALUES (?, ?, ?, ?, ?)",
            edge_rows,
        )

        conn.commit()
        conn.execute("VACUUM")
        conn.commit()
    finally:
        conn.close()

    return resolved_pack


def _fallback_fts_queries(passages: list[tuple[str, str]]) -> list[str]:
    if not passages:
        return []
    tokens = [t for t in re.findall(r"[A-Za-z0-9]{4,}", passages[0][1])][:4]
    return [" OR ".join(tokens)] if tokens else []


def _compute_ppr(
    node_ids: list[int],
    adj_out: dict[int, list[tuple[int, float, str]]],
    seed_ids: list[int],
    alpha: float = 0.85,
    iterations: int = 25,
) -> dict[int, float]:
    seed_set = set(seed_ids)
    seed_vec = {nid: (1.0 / len(seed_ids) if nid in seed_set else 0.0) for nid in node_ids}
    ppr = dict(seed_vec)

    for _ in range(iterations):
        new_ppr = {nid: (1.0 - alpha) * seed_vec[nid] for nid in node_ids}
        for u in node_ids:
            nbrs = adj_out.get(u, [])
            if not nbrs:
                for s in seed_ids:
                    new_ppr[s] += alpha * ppr[u] / len(seed_ids)
            else:
                total_w = sum(w for _, w, _ in nbrs)
                for v, w, _ in nbrs:
                    new_ppr[v] += alpha * ppr[u] * (w / total_w)
        ppr = new_ppr

    return ppr


def _bfs_path(
    id_by_name: dict[str, int],
    nodes_by_id: dict[int, str],
    adj_out: dict[int, list[tuple[int, float, str]]],
    start_name: str,
    goal_name: str,
    rel_filter: str | None = None,
) -> list[str]:
    s = id_by_name[start_name]
    g = id_by_name[goal_name]
    q: deque[tuple[int, list[int]]] = deque([(s, [s])])
    visited = {s}
    while q:
        cur, path = q.popleft()
        if cur == g:
            return [nodes_by_id[x] for x in path]
        for nxt, _, rel in adj_out.get(cur, []):
            if rel_filter is not None and rel != rel_filter:
                continue
            if nxt not in visited:
                visited.add(nxt)
                q.append((nxt, path + [nxt]))
    return []


def run_self_tests(pack: DomainPack | None = None, db_path: Path = DB_PATH) -> dict[str, Any]:
    """Executa verificações estruturais, de integridade SQLite, FTS5 BM25, PPR e BFS."""
    resolved_pack = pack if pack is not None else load_pack(DEFAULT_PACK_ID)
    assert db_path.exists(), f"DB não encontrado: {db_path}"

    raw_bytes = db_path.read_bytes()
    size_bytes = len(raw_bytes)
    max_size = int(resolved_pack.metadata.get("max_db_size_bytes", 500 * 1024))
    assert size_bytes < max_size, f"DB muito grande: {size_bytes} bytes (limite: {max_size})"
    assert raw_bytes[:16].startswith(b"SQLite format 3\x00"), "Cabeçalho SQLite inválido"
    sha256_hex = hashlib.sha256(raw_bytes).hexdigest()

    conn = sqlite3.connect(f"file:{db_path}?mode=ro", uri=True)
    try:
        integrity = conn.execute("PRAGMA integrity_check").fetchone()[0]
        assert integrity == "ok", f"PRAGMA integrity_check falhou: {integrity}"

        fk_violations = conn.execute("PRAGMA foreign_key_check").fetchall()
        assert not fk_violations, f"Violações de foreign key: {fk_violations}"

        journal_mode = conn.execute("PRAGMA journal_mode").fetchone()[0]
        assert journal_mode.lower() == "delete", f"journal_mode inesperado: {journal_mode}"

        # Verificar exatamente as queries usadas por KnowledgeGraphEngine.kt
        passagens_rows = conn.execute("SELECT id, referencia, texto FROM passagens").fetchall()
        nos_rows = conn.execute("SELECT id, nome, tipo, aliases FROM grafo_nos").fetchall()
        arestas_rows = conn.execute(
            "SELECT origem_id, destino_id, relacao, peso, passagem_id FROM grafo_arestas"
        ).fetchall()
        n_fts = conn.execute("SELECT COUNT(*) FROM passagens_fts").fetchone()[0]

        n_passagens = len(passagens_rows)
        n_nos = len(nos_rows)
        n_arestas = len(arestas_rows)

        assert n_passagens == len(resolved_pack.passages), (
            f"Esperado {len(resolved_pack.passages)} passagens, obtido {n_passagens}"
        )
        assert n_fts == n_passagens, f"passagens_fts ({n_fts}) != passagens ({n_passagens})"
        assert n_nos == len(resolved_pack.nodes), (
            f"Esperado {len(resolved_pack.nodes)} nós, obtido {n_nos}"
        )
        assert n_arestas == len(resolved_pack.edges), (
            f"Esperado {len(resolved_pack.edges)} arestas, obtido {n_arestas}"
        )

        expected_counts = resolved_pack.metadata.get("expected_counts") or {}
        if "passages" in expected_counts:
            assert n_passagens == expected_counts["passages"], (
                f"Contagem de passagens divergiu de METADATA: {n_passagens} != {expected_counts['passages']}"
            )
        if "nodes" in expected_counts:
            assert n_nos == expected_counts["nodes"], (
                f"Contagem de nós divergiu de METADATA: {n_nos} != {expected_counts['nodes']}"
            )
        if "edges" in expected_counts:
            assert n_arestas == expected_counts["edges"], (
                f"Contagem de arestas divergiu de METADATA: {n_arestas} != {expected_counts['edges']}"
            )

        # Verificar presença dos índices esperados
        indexes = {
            r[0]
            for r in conn.execute(
                "SELECT name FROM sqlite_master WHERE type='index'"
            ).fetchall()
        }
        assert {"idx_arestas_origem", "idx_arestas_destino"}.issubset(indexes), (
            f"Índices obrigatórios ausentes: {indexes}"
        )

        # Self-test 1: FTS5 BM25 (query idêntica ao KnowledgeGraphEngine.searchPassagesFts)
        fts_queries = list(
            resolved_pack.metadata.get("fts_queries")
            or _fallback_fts_queries(resolved_pack.passages)
        )
        fts_results: dict[str, list[tuple[str, float]]] = {}
        for q in fts_queries:
            rows = conn.execute(
                """
                SELECT p.id, p.referencia, p.texto, bm25(passagens_fts) AS rank
                FROM passagens_fts f
                JOIN passagens p ON p.id = f.rowid
                WHERE passagens_fts MATCH ?
                ORDER BY rank ASC
                LIMIT 5
                """,
                (q,),
            ).fetchall()
            assert len(rows) > 0, f"FTS5 falhou para query: {q}"
            fts_results[q] = [(r[1], round(float(r[3]), 3)) for r in rows]

        # Carregar grafo em memória para PPR e BFS
        nodes_by_id = {r[0]: r[1] for r in nos_rows}
        id_by_name = {name: nid for nid, name in nodes_by_id.items()}
        adj_out: dict[int, list[tuple[int, float, str]]] = defaultdict(list)
        for u, v, rel, w, _ in arestas_rows:
            adj_out[u].append((v, float(w), rel))

        # Self-test 2: Personalized PageRank (PPR)
        ppr_spec = resolved_pack.metadata.get("ppr_test") or {}
        if ppr_spec.get("seeds"):
            seed_names = list(ppr_spec["seeds"])
            seeds = [id_by_name[name] for name in seed_names]
        elif nos_rows:
            best_nid = max(nodes_by_id, key=lambda nid: len(adj_out.get(nid, [])))
            seed_names = [nodes_by_id[best_nid]]
            seeds = [best_nid]
        else:
            seed_names = []
            seeds = []

        top_ppr: list[tuple[str, float]] = []
        if seeds:
            ppr = _compute_ppr(list(nodes_by_id.keys()), adj_out, seeds)
            total_mass = sum(ppr.values())
            assert abs(total_mass - 1.0) < 1e-4, f"Massa PPR não conservada: {total_mass}"

            top_k = int(ppr_spec.get("top_k", min(8, len(nodes_by_id))))
            top_ppr = sorted(
                [(nodes_by_id[nid], score) for nid, score in ppr.items()],
                key=lambda x: x[1],
                reverse=True,
            )[:top_k]
            top_scores = dict(top_ppr)
            for expected_node in ppr_spec.get("expected_top", []):
                assert expected_node in top_scores and top_scores[expected_node] > 0.0, (
                    f"Nó '{expected_node}' ausente ou com score 0 no PPR top-{top_k}: {top_ppr}"
                )

        # Self-test 3: BFS menor caminho
        bfs_paths: dict[str, list[str]] = {}
        bfs_specs = list(resolved_pack.metadata.get("bfs_tests") or [])
        if bfs_specs:
            for spec in bfs_specs:
                start_name = spec["start"]
                goal_name = spec["goal"]
                rel_filter = spec.get("rel_filter")
                expected_path = spec.get("expected_path")
                label = spec.get("label") or f"{start_name}->{goal_name}"
                path = _bfs_path(id_by_name, nodes_by_id, adj_out, start_name, goal_name, rel_filter)
                if expected_path is not None:
                    assert path == expected_path, (
                        f"BFS '{label}' inesperado: obtido {path}, esperado {expected_path}"
                    )
                else:
                    assert len(path) >= 2, f"BFS '{label}' não encontrou caminho: {path}"
                bfs_paths[label] = path
        elif arestas_rows:
            u, v, _, _, _ = arestas_rows[0]
            start_name, goal_name = nodes_by_id[u], nodes_by_id[v]
            path = _bfs_path(id_by_name, nodes_by_id, adj_out, start_name, goal_name)
            assert len(path) >= 2, f"BFS fallback falhou para {start_name} -> {goal_name}"
            bfs_paths[f"{start_name}->{goal_name}"] = path

        return {
            "pack_id": resolved_pack.pack_id,
            "pack_name": resolved_pack.metadata.get("name", resolved_pack.pack_id),
            "pack_source": str(resolved_pack.source_path),
            "db_path": str(db_path),
            "size_bytes": size_bytes,
            "size_kb": round(size_bytes / 1024, 2),
            "sha256": sha256_hex,
            "integrity_check": integrity,
            "journal_mode": journal_mode,
            "passagens": n_passagens,
            "passagens_fts": n_fts,
            "nos": n_nos,
            "arestas": n_arestas,
            "fts_samples": fts_results,
            "ppr_seeds": seed_names,
            "ppr_top": [(name, round(score, 4)) for name, score in top_ppr],
            "bfs_paths": bfs_paths,
        }
    finally:
        conn.close()


def _parse_args(argv: list[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Constrói e verifica o banco conhecimento.db a partir de um Domain Pack."
    )
    parser.add_argument(
        "--pack",
        default=DEFAULT_PACK_ID,
        help=f"ID do Domain Pack em tools/domain_packs/ (padrão: {DEFAULT_PACK_ID})",
    )
    parser.add_argument(
        "--output",
        "-o",
        type=Path,
        default=DB_PATH,
        help=f"Caminho do arquivo SQLite de saída (padrão: {DB_PATH})",
    )
    parser.add_argument(
        "--list-packs",
        action="store_true",
        help="Lista os Domain Packs disponíveis em tools/domain_packs/ e encerra.",
    )
    return parser.parse_args(argv)


def main(argv: list[str] | None = None) -> int:
    args = _parse_args(argv)
    if args.list_packs:
        packs = discover_packs()
        print("=== Domain Packs disponíveis ===")
        for pid, pack in sorted(packs.items()):
            title = pack.metadata.get("name", pid)
            print(
                f"  - {pid}: {title} "
                f"({len(pack.passages)} passagens, {len(pack.nodes)} nós, {len(pack.edges)} arestas) "
                f"[{pack.source_path.name}]"
            )
        return 0

    pack = load_pack(args.pack)
    build_db(pack=pack, db_path=args.output)
    report = run_self_tests(pack=pack, db_path=args.output)

    print("=== conhecimento.db GERADO E VERIFICADO COM SUCESSO ===")
    print(f"Pack     : {report['pack_id']} ({report['pack_name']})")
    print(f"Arquivo  : {report['db_path']}")
    print(f"Tamanho  : {report['size_kb']} KB ({report['size_bytes']} bytes)")
    print(f"SHA-256  : {report['sha256']}")
    print(f"SQLite   : integrity_check={report['integrity_check']}, journal_mode={report['journal_mode']}")
    print(f"Passagens: {report['passagens']} (FTS5: {report['passagens_fts']})")
    print(f"Nós      : {report['nos']}")
    print(f"Arestas  : {report['arestas']}")
    print("\n--- FTS5 BM25 Top Hits ---")
    for q, hits in report["fts_samples"].items():
        print(f"  Query '{q}': {hits}")
    print(f"\n--- PPR Top (Seeds: {', '.join(report['ppr_seeds'])}) ---")
    for name, score in report["ppr_top"]:
        print(f"  {name}: {score}")
    print("\n--- BFS Shortest Paths ---")
    for label, path in report["bfs_paths"].items():
        print(f"  {label} ({len(path) - 1} saltos): {' -> '.join(path)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
