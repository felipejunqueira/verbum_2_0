#!/usr/bin/env python3
"""
Reproducible export & selective quantization tool for `mDeBERTa-v3` NLI Cross-Encoder
used by Verbum 2.0 (Moto G30 / Android ONNX Runtime Mobile).

Phase 4.1 Discovery Summary:
  - Upstream `onnx-community/mDeBERTa-v3-base-xnli-multilingual-nli-2mil7-ONNX`:
    * `onnx/model_quantized.onnx` (322.7 MiB): suffers severe quantization collapse
      on Portuguese NLI (entailment/neutral logits collapse around ~0.50).
    * `onnx/model_fp16.onnx` (533.0 MiB): fails ORT InferenceSession load due to
      an upstream Cast type mismatch on `/deberta/embeddings/Cast_output_0`.
  - Solution implemented here:
    1) `--mode selective-int8` (~384 MiB): runs `quant_pre_process` + `quantize_dynamic`
       on `op_types=['MatMul', 'Gather']` with `weight_type=QInt8`, `reduce_range=True`,
       `per_channel=True`, while EXCLUDING `/pooler/dense/Gemm`, `/classifier/Gemm`,
       and all 12 FFN `output/dense/MatMul` layers to prevent quantization collapse.
    2) `--mode fp16-clean` (~533 MiB): converts FP32 `onnx/model.onnx` via
       `onnxruntime.transformers.float16.convert_float_to_float16(keep_io_types=True)`
       which repairs `value_info` / `Cast_output_0` types so ORT loads cleanly.
"""

from __future__ import annotations

import argparse
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path
from typing import Sequence

import numpy as np
import onnx
import onnxruntime as ort
from huggingface_hub import hf_hub_download
from onnxruntime.quantization import QuantType, quant_pre_process, quantize_dynamic
from onnxruntime.transformers.float16 import convert_float_to_float16
from tokenizers import Tokenizer

DEFAULT_REPO_ID = "onnx-community/mDeBERTa-v3-base-xnli-multilingual-nli-2mil7-ONNX"
DEFAULT_CACHE_DIR = Path("/home/felipe/.cache/verbum_nli_bench/mdeberta")
ANDROID_MODELS_DIR = "/sdcard/Android/data/org.verbum.app/files/models"

DEFAULT_SELECTIVE_INT8_FILENAME = "nli_mdeberta_selective_int8.onnx"
DEFAULT_FP16_CLEAN_FILENAME = "nli_mdeberta_fp16.onnx"

SANITY_PAIRS: list[tuple[str, str, str, str]] = [
    (
        "entailment_exact",
        "A cabeça de ouro representa o império de Babilônia.",
        "A cabeça de ouro representa Babilônia.",
        "entailment",
    ),
    (
        "contradiction_explicit",
        "A cabeça de ouro era Roma e a pedra representa um império humano passageiro.",
        "A cabeça de ouro representa Babilônia.",
        "contradiction",
    ),
    (
        "neutral_unrelated",
        "Não sei a resposta, esqueci tudo.",
        "A cabeça de ouro representa Babilônia.",
        "neutral",
    ),
    (
        "paraphrase_pt",
        "Na profecia de Daniel 2, a cabeça de ouro simboliza o rei Nabucodonosor e a Babilônia.",
        "A cabeça de ouro representa Babilônia.",
        "entailment",
    ),
]
LABELS = ("entailment", "neutral", "contradiction")


def softmax(logits: np.ndarray) -> np.ndarray:
    shifted = logits - np.max(logits)
    exps = np.exp(shifted)
    return exps / np.sum(exps)


def ensure_upstream_artifacts(
    repo_id: str,
    cache_dir: Path,
    skip_download: bool,
    need_fp32_onnx: bool,
) -> tuple[Path | None, Path, Path]:
    """Ensure tokenizer.json, config.json, and optionally onnx/model.onnx are available locally."""
    cache_dir.mkdir(parents=True, exist_ok=True)
    onnx_dir = cache_dir / "onnx"
    onnx_dir.mkdir(parents=True, exist_ok=True)

    tok_path = cache_dir / "tokenizer.json"
    cfg_path = cache_dir / "config.json"
    fp32_path = onnx_dir / "model.onnx"

    def fetch(filename: str, target: Path) -> Path:
        if target.exists() and target.stat().st_size > 0:
            return target
        if skip_download:
            raise FileNotFoundError(f"Missing cached file with --skip-download: {target}")
        print(f"[download] Fetching {repo_id}/{filename} -> {cache_dir} ...")
        downloaded = hf_hub_download(
            repo_id=repo_id,
            filename=filename,
            local_dir=str(cache_dir),
        )
        return Path(downloaded)

    tok_path = fetch("tokenizer.json", tok_path)
    cfg_path = fetch("config.json", cfg_path)
    resolved_fp32: Path | None = None
    if need_fp32_onnx:
        resolved_fp32 = fetch("onnx/model.onnx", fp32_path)
    elif fp32_path.exists() and fp32_path.stat().st_size > 0:
        resolved_fp32 = fp32_path

    return resolved_fp32, tok_path, cfg_path


def collect_selective_exclusions(model_path: Path) -> list[str]:
    """
    Collect node names to exclude from dynamic INT8 quantization:
      - `/pooler/dense/Gemm` (and `/pooler/dense/MatMul` if fused/rewritten)
      - `/classifier/Gemm` (and `/classifier/MatMul`)
      - All 12 encoder FFN `output/dense/MatMul` layers
    """
    model = onnx.load(str(model_path), load_external_data=False)
    node_names = {n.name for n in model.graph.node if n.name}

    candidates: list[str] = [
        "/pooler/dense/Gemm",
        "/pooler/dense/MatMul",
        "/classifier/Gemm",
        "/classifier/MatMul",
    ]
    for layer_idx in range(12):
        candidates.append(f"/deberta/encoder/layer.{layer_idx}/output/dense/MatMul")

    # Include any dynamically discovered FFN output/dense/MatMul or pooler/classifier Gemm/MatMul nodes.
    for n in model.graph.node:
        if not n.name:
            continue
        is_ffn_out = "/output/dense/MatMul" in n.name and "/attention/" not in n.name
        is_head = ("/pooler/dense/" in n.name or "/classifier/" in n.name) and n.op_type in {"Gemm", "MatMul"}
        if (is_ffn_out or is_head) and n.name not in candidates:
            candidates.append(n.name)

    excluded = [name for name in candidates if name in node_names]
    return excluded


def export_selective_int8(fp32_model: Path, output_path: Path) -> Path:
    """Export selective MatMul+Gather INT8 ONNX model (~384 MiB)."""
    output_path.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="verbum_mdeb_preproc_") as tmpdir:
        preproc_path = Path(tmpdir) / "model_preproc.onnx"
        print(f"[selective-int8] Running quant_pre_process on {fp32_model} ...")
        quant_pre_process(
            input_model=str(fp32_model),
            output_model_path=str(preproc_path),
            skip_optimization=False,
            skip_onnx_shape=False,
            skip_symbolic_shape=False,
        )

        exclude_nodes = collect_selective_exclusions(preproc_path)
        print(
            f"[selective-int8] Excluding {len(exclude_nodes)} sensitive nodes "
            "(pooler, classifier, 12x FFN output/dense/MatMul):"
        )
        for name in exclude_nodes:
            print(f"    - {name}")

        print(f"[selective-int8] Quantizing MatMul + Gather -> {output_path} ...")
        quantize_dynamic(
            model_input=str(preproc_path),
            model_output=str(output_path),
            op_types_to_quantize=["MatMul", "Gather"],
            per_channel=True,
            reduce_range=True,
            weight_type=QuantType.QInt8,
            nodes_to_exclude=exclude_nodes,
        )

    size_mib = output_path.stat().st_size / (1024 * 1024)
    print(f"[selective-int8] Done: {output_path} ({size_mib:.2f} MiB)")
    return output_path


def export_fp16_clean(fp32_model: Path, output_path: Path) -> Path:
    """Export clean FP16 ONNX model (~533 MiB) without the upstream Cast_output_0 type bug."""
    output_path.parent.mkdir(parents=True, exist_ok=True)
    print(f"[fp16-clean] Loading FP32 graph {fp32_model} ...")
    model_fp32 = onnx.load(str(fp32_model))
    print("[fp16-clean] Running convert_float_to_float16(keep_io_types=True) ...")
    model_fp16 = convert_float_to_float16(model_fp32, keep_io_types=True)
    onnx.save(model_fp16, str(output_path))
    size_mib = output_path.stat().st_size / (1024 * 1024)
    print(f"[fp16-clean] Done: {output_path} ({size_mib:.2f} MiB)")
    return output_path


def run_portuguese_sanity_check(
    model_path: Path,
    tokenizer_path: Path,
    reference_model_path: Path | None = None,
) -> None:
    """Run a 4-pair Portuguese NLI sanity check to guarantee zero quantization collapse."""
    print(f"\n[sanity] Verifying {model_path.name} on 4 Portuguese NLI pairs ...")
    tok = Tokenizer.from_file(str(tokenizer_path))

    opts = ort.SessionOptions()
    opts.graph_optimization_level = ort.GraphOptimizationLevel.ORT_ENABLE_ALL
    sess = ort.InferenceSession(str(model_path), sess_options=opts, providers=["CPUExecutionProvider"])
    input_names = {inp.name for inp in sess.get_inputs()}

    ref_sess: ort.InferenceSession | None = None
    if reference_model_path and reference_model_path.exists() and reference_model_path != model_path:
        ref_sess = ort.InferenceSession(
            str(reference_model_path), sess_options=opts, providers=["CPUExecutionProvider"]
        )

    max_logit_delta = 0.0
    for case_name, premise, hypothesis, expected_label in SANITY_PAIRS:
        enc = tok.encode(premise, hypothesis)
        feeds: dict[str, np.ndarray] = {
            "input_ids": np.array([enc.ids], dtype=np.int64),
            "attention_mask": np.array([enc.attention_mask], dtype=np.int64),
        }
        if "token_type_ids" in input_names:
            feeds["token_type_ids"] = np.array([enc.type_ids], dtype=np.int64)

        logits = sess.run(None, feeds)[0][0].astype(np.float32)
        probs = softmax(logits)
        pred_label = LABELS[int(np.argmax(probs))]

        ref_note = ""
        if ref_sess is not None:
            ref_inputs = {inp.name for inp in ref_sess.get_inputs()}
            ref_feeds = {k: v for k, v in feeds.items() if k in ref_inputs}
            ref_logits = ref_sess.run(None, ref_feeds)[0][0].astype(np.float32)
            ref_probs = softmax(ref_logits)
            ref_label = LABELS[int(np.argmax(ref_probs))]
            delta = float(np.max(np.abs(logits - ref_logits)))
            max_logit_delta = max(max_logit_delta, delta)
            ref_note = f" | ref={ref_label} max|Δlogit|={delta:.3f}"
            if pred_label != ref_label:
                raise RuntimeError(
                    f"Sanity check failed on '{case_name}': exported predicted '{pred_label}' "
                    f"while reference predicted '{ref_label}' (probs={np.round(probs, 4).tolist()})."
                )

        print(
            f"  - {case_name:22s}: pred={pred_label:13s} (expected={expected_label:13s}) "
            f"probs(E,N,C)={np.round(probs, 4).tolist()}{ref_note}"
        )
        if pred_label != expected_label:
            raise RuntimeError(
                f"Sanity check failed on '{case_name}': expected '{expected_label}', "
                f"got '{pred_label}' (probs={np.round(probs, 4).tolist()}). "
                "Possible quantization collapse!"
            )

    if ref_sess is not None:
        print(f"[sanity] PASS — 4/4 Portuguese pairs matched reference (max |Δlogit| = {max_logit_delta:.3f}).")
    else:
        print("[sanity] PASS — 4/4 Portuguese pairs predicted expected NLI labels.")


def push_to_android_device(
    model_path: Path,
    tokenizer_path: Path,
    config_path: Path,
    target_dir: str = ANDROID_MODELS_DIR,
    dry_run: bool = False,
) -> None:
    """Push exported ONNX model + mDeBERTa tokenizer & config to Android via adb."""
    commands: list[list[str]] = [
        ["adb", "shell", "mkdir", "-p", target_dir],
        ["adb", "push", str(model_path), f"{target_dir}/{model_path.name}"],
        ["adb", "push", str(tokenizer_path), f"{target_dir}/mdeberta_tokenizer.json"],
        ["adb", "push", str(config_path), f"{target_dir}/mdeberta_config.json"],
    ]

    print("\n[adb-push] Target Android path:", target_dir)
    for cmd in commands:
        print("  $", " ".join(cmd))

    if dry_run:
        return

    adb_bin = shutil.which("adb")
    if adb_bin is None:
        raise RuntimeError("`adb` binary not found in PATH. Run the printed commands manually once adb is available.")

    devices_proc = subprocess.run(["adb", "devices"], capture_output=True, text=True, check=False)
    connected = [
        line for line in devices_proc.stdout.splitlines()[1:]
        if line.strip() and "\tdevice" in line
    ]
    if not connected:
        raise RuntimeError(
            "No authorized Android device detected by `adb devices`. "
            "Reconnect the Moto G30 via USB and re-run with `--adb-push`."
        )

    for cmd in commands:
        subprocess.run(cmd, check=True)
    print("[adb-push] Deployment to Android device completed successfully.")


def parse_args(argv: Sequence[str] | None = None) -> argparse.Namespace:
    parser = argparse.ArgumentParser(
        description="Export and verify selective INT8 or clean FP16 mDeBERTa-v3 ONNX models for Verbum.",
        formatter_class=argparse.ArgumentDefaultsHelpFormatter,
    )
    parser.add_argument(
        "--mode",
        choices=["selective-int8", "fp16-clean", "both"],
        default="selective-int8",
        help="Export mode: selective-int8 (~384 MiB), fp16-clean (~533 MiB), or both.",
    )
    parser.add_argument(
        "--cache-dir",
        type=Path,
        default=DEFAULT_CACHE_DIR,
        help="Local HuggingFace cache/working directory for mDeBERTa-v3 artifacts.",
    )
    parser.add_argument(
        "--output-dir",
        type=Path,
        default=None,
        help="Output directory for exported ONNX files (defaults to <cache-dir>/onnx).",
    )
    parser.add_argument(
        "--output-name",
        type=str,
        default=None,
        help="Optional custom filename for single-mode export.",
    )
    parser.add_argument(
        "--repo-id",
        type=str,
        default=DEFAULT_REPO_ID,
        help="HuggingFace repository hosting the ONNX mDeBERTa-v3 model.",
    )
    parser.add_argument(
        "--skip-download",
        action="store_true",
        help="Do not download missing files from HuggingFace; fail if not cached.",
    )
    parser.add_argument(
        "--skip-sanity",
        action="store_true",
        help="Skip the 4-pair Portuguese NLI sanity check after export.",
    )
    parser.add_argument(
        "--verify-only",
        type=Path,
        default=None,
        help="Skip export and run the 4-pair Portuguese sanity check on an existing .onnx file.",
    )
    parser.add_argument(
        "--adb-push",
        action="store_true",
        help=f"Push exported model + mdeberta_tokenizer.json + mdeberta_config.json to {ANDROID_MODELS_DIR}/.",
    )
    parser.add_argument(
        "--dry-run-adb",
        action="store_true",
        help="Print adb push commands without executing them (implies --adb-push).",
    )
    parser.add_argument(
        "--android-models-dir",
        type=str,
        default=ANDROID_MODELS_DIR,
        help="Destination directory on the Android device for --adb-push.",
    )
    return parser.parse_args(argv)


def main(argv: Sequence[str] | None = None) -> int:
    args = parse_args(argv)
    output_dir = args.output_dir or (args.cache_dir / "onnx")

    if args.verify_only is not None:
        _, tok_path, cfg_path = ensure_upstream_artifacts(
            repo_id=args.repo_id,
            cache_dir=args.cache_dir,
            skip_download=True,
            need_fp32_onnx=False,
        )
        ref_candidate = args.cache_dir / "onnx" / "model.onnx"
        if not ref_candidate.exists():
            alt_fp16 = args.cache_dir / "onnx" / "model_fp16_clean.onnx"
            ref_candidate = alt_fp16 if alt_fp16.exists() else None
        run_portuguese_sanity_check(args.verify_only, tok_path, reference_model_path=ref_candidate)
        if args.adb_push or args.dry_run_adb:
            push_to_android_device(
                model_path=args.verify_only,
                tokenizer_path=tok_path,
                config_path=cfg_path,
                target_dir=args.android_models_dir,
                dry_run=args.dry_run_adb,
            )
        return 0

    fp32_path, tok_path, cfg_path = ensure_upstream_artifacts(
        repo_id=args.repo_id,
        cache_dir=args.cache_dir,
        skip_download=args.skip_download,
        need_fp32_onnx=True,
    )
    assert fp32_path is not None

    exported_paths: list[Path] = []

    if args.mode in {"fp16-clean", "both"}:
        fp16_name = args.output_name if (args.output_name and args.mode == "fp16-clean") else DEFAULT_FP16_CLEAN_FILENAME
        fp16_out = export_fp16_clean(fp32_path, output_dir / fp16_name)
        exported_paths.append(fp16_out)
        if not args.skip_sanity:
            run_portuguese_sanity_check(fp16_out, tok_path, reference_model_path=fp32_path)

    if args.mode in {"selective-int8", "both"}:
        int8_name = (
            args.output_name if (args.output_name and args.mode == "selective-int8") else DEFAULT_SELECTIVE_INT8_FILENAME
        )
        int8_out = export_selective_int8(fp32_path, output_dir / int8_name)
        exported_paths.append(int8_out)
        if not args.skip_sanity:
            run_portuguese_sanity_check(int8_out, tok_path, reference_model_path=fp32_path)

    if args.adb_push or args.dry_run_adb:
        primary_model = exported_paths[-1]
        push_to_android_device(
            model_path=primary_model,
            tokenizer_path=tok_path,
            config_path=cfg_path,
            target_dir=args.android_models_dir,
            dry_run=args.dry_run_adb,
        )

    return 0


if __name__ == "__main__":
    sys.exit(main())
