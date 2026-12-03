"""
Plug-and-play Domain Pack registry and loader for Verbum (`conhecimento.db`).

How to add a new domain pack (e.g., `bioblocks_glicolise_pack.py`) without
modifying `build_knowledge_db.py` or this file:

1. Create `tools/domain_packs/bioblocks_glicolise_pack.py`.
2. Export the required module-level attributes:
   - `PACK_ID: str` — unique short identifier passed to `--pack <id>`
   - `METADATA: dict[str, Any]` — descriptive metadata & optional self-test specs
   - `PASSAGES: list[tuple[str, str]]` — `(referencia, texto)`
   - `NODES: list[tuple[str, str, str]]` — `(nome, tipo, aliases_pipe_separated)`
   - `EDGES: list[tuple[str, str, str, float, str | None]]` —
     `(origem_nome, destino_nome, relacao, peso, passagem_referencia_ou_None)`
3. Run:
   `python3 tools/build_knowledge_db.py --pack bioblocks_glicolise`
"""

from __future__ import annotations

import importlib.util
from dataclasses import dataclass
from pathlib import Path
from types import ModuleType
from typing import Any

PACKS_DIR = Path(__file__).resolve().parent
DEFAULT_PACK_ID = "bom_samaritano"

PassageEntry = tuple[str, str]
NodeEntry = tuple[str, str, str]
EdgeEntry = tuple[str, str, str, float, str | None]


@dataclass(frozen=True)
class DomainPack:
    """Validated in-memory representation of a plug-and-play Domain Pack."""

    pack_id: str
    passages: list[PassageEntry]
    nodes: list[NodeEntry]
    edges: list[EdgeEntry]
    metadata: dict[str, Any]
    source_path: Path


def _import_pack_module(path: Path) -> ModuleType:
    module_name = f"domain_packs.{path.stem}"
    spec = importlib.util.spec_from_file_location(module_name, str(path))
    if spec is None or spec.loader is None:
        raise ImportError(f"Não foi possível criar spec para o pack: {path}")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


def _validate_pack_module(module: ModuleType, source_path: Path) -> DomainPack:
    required_attrs = ("PACK_ID", "PASSAGES", "NODES", "EDGES", "METADATA")
    missing = [attr for attr in required_attrs if not hasattr(module, attr)]
    if missing:
        raise ValueError(
            f"Pack '{source_path.name}' está incompleto; faltando atributos obrigatórios: {missing}"
        )

    pack_id = getattr(module, "PACK_ID")
    passages = list(getattr(module, "PASSAGES"))
    nodes = list(getattr(module, "NODES"))
    edges = list(getattr(module, "EDGES"))
    metadata = dict(getattr(module, "METADATA"))

    if not isinstance(pack_id, str) or not pack_id.strip():
        raise ValueError(f"PACK_ID inválido em '{source_path.name}': {pack_id!r}")

    seen_refs: set[str] = set()
    for idx, entry in enumerate(passages):
        if not isinstance(entry, tuple) or len(entry) != 2:
            raise ValueError(f"[{pack_id}] PASSAGES[{idx}] deve ser (referencia, texto).")
        ref, txt = entry
        if not isinstance(ref, str) or not ref.strip():
            raise ValueError(f"[{pack_id}] PASSAGES[{idx}] referencia vazia/inválida.")
        if not isinstance(txt, str) or not txt.strip():
            raise ValueError(f"[{pack_id}] PASSAGES[{idx}] texto vazio/inválido.")
        if ref in seen_refs:
            raise ValueError(f"[{pack_id}] Referência duplicada em PASSAGES: {ref!r}")
        seen_refs.add(ref)

    seen_nodes: set[str] = set()
    for idx, entry in enumerate(nodes):
        if not isinstance(entry, tuple) or len(entry) != 3:
            raise ValueError(f"[{pack_id}] NODES[{idx}] deve ser (nome, tipo, aliases).")
        nome, tipo, aliases = entry
        if not isinstance(nome, str) or not nome.strip():
            raise ValueError(f"[{pack_id}] NODES[{idx}] nome vazio/inválido.")
        if not isinstance(tipo, str) or not tipo.strip():
            raise ValueError(f"[{pack_id}] NODES[{idx}] tipo vazio/inválido.")
        if aliases is not None and not isinstance(aliases, str):
            raise ValueError(f"[{pack_id}] NODES[{idx}] aliases deve ser str ou None.")
        if nome in seen_nodes:
            raise ValueError(f"[{pack_id}] Nó duplicado em NODES: {nome!r}")
        seen_nodes.add(nome)

    for idx, entry in enumerate(edges):
        if not isinstance(entry, tuple) or len(entry) != 5:
            raise ValueError(
                f"[{pack_id}] EDGES[{idx}] deve ser (origem, destino, relacao, peso, referencia_passagem)."
            )
        origem, destino, relacao, peso, ref = entry
        if origem not in seen_nodes:
            raise ValueError(f"[{pack_id}] EDGES[{idx}] nó de origem desconhecido: {origem!r}")
        if destino not in seen_nodes:
            raise ValueError(f"[{pack_id}] EDGES[{idx}] nó de destino desconhecido: {destino!r}")
        if not isinstance(relacao, str) or not relacao.strip():
            raise ValueError(f"[{pack_id}] EDGES[{idx}] relacao vazia/inválida.")
        if float(peso) <= 0.0:
            raise ValueError(f"[{pack_id}] EDGES[{idx}] peso deve ser > 0, obtido {peso!r}")
        if ref is not None and ref not in seen_refs:
            raise ValueError(f"[{pack_id}] EDGES[{idx}] passagem desconhecida: {ref!r}")

    return DomainPack(
        pack_id=pack_id.strip(),
        passages=passages,
        nodes=nodes,
        edges=edges,
        metadata=metadata,
        source_path=source_path,
    )


def discover_packs(packs_dir: Path = PACKS_DIR) -> dict[str, DomainPack]:
    """Descobre e valida todos os Domain Packs disponíveis em `packs_dir`."""
    packs: dict[str, DomainPack] = {}
    if not packs_dir.exists():
        return packs

    for path in sorted(packs_dir.glob("*.py")):
        if path.name.startswith("_"):
            continue
        module = _import_pack_module(path)
        pack = _validate_pack_module(module, path)
        if pack.pack_id in packs:
            raise ValueError(
                f"PACK_ID duplicado '{pack.pack_id}' em '{path.name}' e '{packs[pack.pack_id].source_path.name}'"
            )
        packs[pack.pack_id] = pack
    return packs


def load_pack(pack_name: str = DEFAULT_PACK_ID, packs_dir: Path = PACKS_DIR) -> DomainPack:
    """Carrega um Domain Pack pelo `PACK_ID` (ou pelo nome do módulo `*_pack.py`)."""
    packs = discover_packs(packs_dir)
    normalized = pack_name.strip()
    if normalized in packs:
        return packs[normalized]

    # Fallback conveniente: aceitar nome do arquivo sem .py (ex.: semeador_pack)
    for pack in packs.values():
        if pack.source_path.stem == normalized:
            return pack

    available = ", ".join(sorted(packs)) or "<nenhum>"
    raise KeyError(
        f"Domain Pack '{pack_name}' não encontrado em {packs_dir}. Packs disponíveis: {available}"
    )


__all__ = [
    "DEFAULT_PACK_ID",
    "DomainPack",
    "EdgeEntry",
    "NodeEntry",
    "PACKS_DIR",
    "PassageEntry",
    "discover_packs",
    "load_pack",
]
