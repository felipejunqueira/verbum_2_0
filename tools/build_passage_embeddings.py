#!/usr/bin/env python3
"""
Pré-computa embeddings INT8 (`vetores_passagens_int8.bin`) para todas as passagens
de `conhecimento.db` usando `Xenova/multilingual-e5-small` (ONNX INT8).

Formato binário little-endian (`vetores_passagens_int8.bin`):
  - Bytes 0..3   : Magic ASCII "VEMB"
  - Bytes 4..7   : int32 little-endian `count` (número de passagens, IDs 1..count)
  - Bytes 8..11  : int32 little-endian `dim` (= 384)
  - Bytes 12..   : `count * dim` bytes `int8` assinados:
                   round(clip(v_norm, -1.0, 1.0) * 127.0)
                   onde `v_norm` é o embedding L2-normalizado (mean-pool) de
                   `"passage: " + passage_text`.
"""

from __future__ import annotations

import argparse
import sqlite3
import struct
import sys
from pathlib import Path

import numpy as np
import onnxruntime as ort
from tokenizers import Tokenizer

TOOLS_DIR = Path(__file__).resolve().parent
ASSETS_DIR = TOOLS_DIR.parent / "verbum-native/app/src/main/assets"
DEFAULT_DB_PATH = ASSETS_DIR / "conhecimento.db"
DEFAULT_OUT_PATH = ASSETS_DIR / "vetores_passagens_int8.bin"
DEFAULT_MODEL_DIR = Path("/home/felipe/.cache/verbum_nli_bench/e5_small")

MAGIC = b"VEMB"
MAX_SEQ_LEN = 512


def encode_e5_text(
    session: ort.InferenceSession,
    tokenizer: Tokenizer,
    text: str,
) -> np.ndarray:
    """Computa embedding L2-normalizado (float32, dim=384) via mean pooling com attention_mask."""
    enc = tokenizer.encode(text)
    ids = enc.ids[:MAX_SEQ_LEN]
    mask = enc.attention_mask[:MAX_SEQ_LEN]
    type_ids = enc.type_ids[:MAX_SEQ_LEN] if enc.type_ids else [0] * len(ids)

    input_ids = np.array([ids], dtype=np.int64)
    attention_mask = np.array([mask], dtype=np.int64)
    token_type_ids = np.array([type_ids], dtype=np.int64)

    (last_hidden_state,) = session.run(
        ["last_hidden_state"],
        {
            "input_ids": input_ids,
            "attention_mask": attention_mask,
            "token_type_ids": token_type_ids,
        },
    )

    mask_f = attention_mask[..., None].astype(np.float32)
    summed = np.sum(last_hidden_state * mask_f, axis=1)
    counts = np.clip(np.sum(mask_f, axis=1), a_min=1e-9, a_max=None)
    pooled = (summed / counts)[0]

    norm = float(np.linalg.norm(pooled))
    if norm > 1e-12:
        pooled = pooled / norm
    return pooled.astype(np.float32)


def build_embeddings(
    db_path: Path,
    out_path: Path,
    model_dir: Path,
) -> tuple[int, int, list[tuple[int, str, str]], np.ndarray, np.ndarray]:
    onnx_path = model_dir / "onnx" / "model_int8.onnx"
    tok_path = model_dir / "tokenizer.json"
    if not onnx_path.exists():
        raise FileNotFoundError(f"Modelo ONNX não encontrado: {onnx_path}")
    if not tok_path.exists():
        raise FileNotFoundError(f"Tokenizer não encontrado: {tok_path}")
    if not db_path.exists():
        raise FileNotFoundError(f"Banco SQLite não encontrado: {db_path}")

    conn = sqlite3.connect(f"file:{db_path}?mode=ro", uri=True)
    try:
        rows = conn.execute(
            "SELECT id, referencia, texto FROM passagens ORDER BY id ASC"
        ).fetchall()
    finally:
        conn.close()

    if not rows:
        raise ValueError(f"Nenhuma passagem encontrada em {db_path}")

    expected_ids = list(range(1, len(rows) + 1))
    actual_ids = [r[0] for r in rows]
    if actual_ids != expected_ids:
        raise ValueError(f"IDs de passagens devem ser 1..{len(rows)}, obtido {actual_ids}")

    tokenizer = Tokenizer.from_file(str(tok_path))
    tokenizer.enable_truncation(max_length=MAX_SEQ_LEN)
    session = ort.InferenceSession(str(onnx_path), providers=["CPUExecutionProvider"])

    float_vecs: list[np.ndarray] = []
    int8_vecs: list[np.ndarray] = []
    for pid, ref, texto in rows:
        emb = encode_e5_text(session, tokenizer, f"passage: {texto}")
        q = np.round(np.clip(emb, -1.0, 1.0) * 127.0).astype(np.int8)
        float_vecs.append(emb)
        int8_vecs.append(q)

    float_mat = np.stack(float_vecs, axis=0)
    int8_mat = np.stack(int8_vecs, axis=0)
    count, dim = int8_mat.shape

    out_path.parent.mkdir(parents=True, exist_ok=True)
    header = struct.pack("<4sii", MAGIC, count, dim)
    payload = int8_mat.tobytes(order="C")
    out_path.write_bytes(header + payload)

    return count, dim, rows, float_mat, int8_mat


def verify_binary_and_queries(
    out_path: Path,
    rows: list[tuple[int, str, str]],
    float_mat: np.ndarray,
    model_dir: Path,
) -> None:
    raw = out_path.read_bytes()
    magic, count, dim = struct.unpack("<4sii", raw[:12])
    assert magic == MAGIC, f"Magic inválido: {magic!r}"
    assert count == len(rows), f"count={count} != {len(rows)}"
    assert len(raw) == 12 + count * dim, f"Tamanho inesperado: {len(raw)}"

    loaded_i8 = np.frombuffer(raw[12:], dtype=np.int8).reshape(count, dim)
    dequant = loaded_i8.astype(np.float32) / 127.0
    dequant_norms = np.linalg.norm(dequant, axis=1, keepdims=True)
    dequant_unit = dequant / np.clip(dequant_norms, a_min=1e-9, a_max=None)

    print(f"=== {out_path.name} GERADO E VERIFICADO ===")
    print(f"Arquivo : {out_path}")
    print(f"Tamanho : {len(raw)} bytes (header=12 + {count}x{dim}={count * dim})")
    print(f"Header  : magic={magic.decode('ascii')}, count={count}, dim={dim}")
    print(f"Float32 min/max: {float_mat.min():.4f} / {float_mat.max():.4f}")
    print(f"Int8 min/max   : {loaded_i8.min()} / {loaded_i8.max()}")

    tokenizer = Tokenizer.from_file(str(model_dir / "tokenizer.json"))
    tokenizer.enable_truncation(max_length=MAX_SEQ_LEN)
    session = ort.InferenceSession(
        str(model_dir / "onnx" / "model_int8.onnx"),
        providers=["CPUExecutionProvider"],
    )

    test_queries = [
        "quem ajudou o homem assaltado e pagou a pousada?",
        "quem ignorou o homem ferido na estrada?",
        "qual a licao moral sobre quem e o meu proximo e misericordia?",
        "com o que o samaritano tratou as feridas do viajante?",
    ]
    for q in test_queries:
        qv = encode_e5_text(session, tokenizer, f"query: {q}")
        sims_f32 = float_mat @ qv
        sims_i8 = dequant_unit @ qv
        ranked = sorted(
            [
                (rows[i][0], rows[i][1], float(sims_i8[i]), float(sims_f32[i]))
                for i in range(count)
            ],
            key=lambda x: x[2],
            reverse=True,
        )
        top_str = ", ".join(
            f"P{pid}({ref}): i8={si8:.4f}/f32={sf32:.4f}"
            for pid, ref, si8, sf32 in ranked[:4]
        )
        print(f"Query: {q!r}\n  Top-4: {top_str}")


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Gera vetores_passagens_int8.bin com E5-small INT8.")
    parser.add_argument("--db", type=Path, default=DEFAULT_DB_PATH)
    parser.add_argument("--output", "-o", type=Path, default=DEFAULT_OUT_PATH)
    parser.add_argument("--model-dir", type=Path, default=DEFAULT_MODEL_DIR)
    args = parser.parse_args(argv)

    count, dim, rows, float_mat, _ = build_embeddings(
        db_path=args.db,
        out_path=args.output,
        model_dir=args.model_dir,
    )
    verify_binary_and_queries(
        out_path=args.output,
        rows=rows,
        float_mat=float_mat,
        model_dir=args.model_dir,
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
