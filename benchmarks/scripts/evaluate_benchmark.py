#!/usr/bin/env python3
"""
Orbit M3 Benchmark Evaluator
Scores on-device SLM JSONL outputs against orbit_bench_v1.jsonl and verifies
Budget 4 GB Android Phone hardware constraints (CPU-only, <=400 MB disk, <=950 MB PSS).
"""

from __future__ import annotations

import argparse
import json
import statistics
from pathlib import Path
from typing import Any

VALID_INTENTS = {"create_plan", "set_reminder", "unknown"}
VALID_ACTIONS = {"calendar_event", "alarm", "task_only"}


def load_jsonl(path: Path) -> list[dict[str, Any]]:
    records: list[dict[str, Any]] = []
    for line in path.read_text(encoding="utf-8-sig").splitlines():
        stripped = line.strip()
        if stripped:
            records.append(json.loads(stripped))
    return records


def strip_fences_and_think(raw: str) -> str:
    text = raw.strip()
    if "<think>" in text and "</think>" in text:
        end_idx = text.find("</think>")
        text = text[end_idx + len("</think>"):].strip()
    if text.startswith("```"):
        lines = text.splitlines()
        if len(lines) >= 2:
            lines = lines[1:]
            if lines and lines[-1].strip().startswith("```"):
                lines = lines[:-1]
            text = "\n".join(lines).strip()
    start = text.find("{")
    end = text.rfind("}")
    if start != -1 and end > start:
        return text[start : end + 1]
    return text


def is_valid_v1_schema(obj: Any) -> bool:
    if not isinstance(obj, dict):
        return False
    if obj.get("intent") not in VALID_INTENTS:
        return False
    tasks = obj.get("tasks")
    if not isinstance(tasks, list):
        return False
    for task in tasks:
        if not isinstance(task, dict):
            return False
        title = task.get("title")
        if not isinstance(title, str) or not title.strip():
            return False
        action = task.get("action_type")
        if action not in VALID_ACTIONS:
            return False
    return True


def evaluate_model(
    dataset_path: Path,
    results_path: Path,
    summary_path: Path | None = None,
) -> dict[str, Any]:
    dataset = {row["id"]: row for row in load_jsonl(dataset_path)}
    outputs = {row["id"]: row for row in load_jsonl(results_path)}

    total = len(dataset)
    json_valid = 0
    schema_valid = 0
    intent_matches = 0
    task_count_matches = 0
    field_checks = 0
    field_correct = 0
    null_checks = 0
    null_preserved = 0
    ttfts: list[float] = []
    tps_values: list[float] = []

    for item_id, gold in dataset.items():
        exp = gold["expected"]
        rec = outputs.get(item_id, {})
        raw_out = str(rec.get("raw_output", ""))

        if isinstance(rec.get("ttft_ms"), (int, float)) and rec["ttft_ms"] > 0:
            ttfts.append(float(rec["ttft_ms"]))
        if isinstance(rec.get("tokens_per_sec"), (int, float)) and rec["tokens_per_sec"] > 0:
            tps_values.append(float(rec["tokens_per_sec"]))

        parsed = rec.get("parsed_json")
        if parsed is None and raw_out:
            try:
                parsed = json.loads(strip_fences_and_think(raw_out))
            except Exception:
                parsed = None

        if isinstance(parsed, dict):
            json_valid += 1
        if is_valid_v1_schema(parsed):
            schema_valid += 1
        else:
            # Still count expected fields against total denominator
            for exp_task in exp["tasks"]:
                field_checks += 3
                null_checks += len(exp.get("must_be_null_fields", []))
            continue

        if parsed.get("intent") == exp["intent"]:
            intent_matches += 1

        pred_tasks = parsed.get("tasks", [])
        if len(pred_tasks) == exp["expected_task_count"]:
            task_count_matches += 1

        for idx, exp_task in enumerate(exp["tasks"]):
            pred_task = pred_tasks[idx] if idx < len(pred_tasks) else {}
            # Check duration_minutes, start_time, action_type
            field_checks += 3
            if pred_task.get("duration_minutes") == exp_task.get("duration_minutes"):
                field_correct += 1
            if pred_task.get("start_time") == exp_task.get("start_time"):
                field_correct += 1
            if pred_task.get("action_type") == exp_task.get("action_type"):
                field_correct += 1

        # Non-hallucination check: must_be_null_fields must remain None across tasks
        must_be_null = exp.get("must_be_null_fields", [])
        if must_be_null:
            for field_name in must_be_null:
                null_checks += 1
                expected_null_count = sum(
                    1 for t in exp["tasks"] if t.get(field_name) is None
                )
                actual_null_count = sum(
                    1 for t in pred_tasks if t.get(field_name) is None
                )
                if actual_null_count >= expected_null_count and pred_tasks:
                    null_preserved += 1

    summary_data = {}
    if summary_path and summary_path.exists():
        summary_data = json.loads(summary_path.read_text(encoding="utf-8-sig"))

    json_validity_pct = round(100.0 * json_valid / total, 1) if total else 0.0
    schema_validity_pct = round(100.0 * schema_valid / total, 1) if total else 0.0
    intent_acc_pct = round(100.0 * intent_matches / total, 1) if total else 0.0
    task_count_pct = round(100.0 * task_count_matches / total, 1) if total else 0.0
    field_acc_pct = round(100.0 * field_correct / field_checks, 1) if field_checks else 0.0
    non_hallucination_pct = (
        round(100.0 * null_preserved / null_checks, 1) if null_checks else 100.0
    )

    peak_pss_mb = float(summary_data.get("peak_pss_mb", 0.0))
    model_size_mb = float(summary_data.get("model_size_mb", 0.0))
    cold_start_ms = float(summary_data.get("cold_start_ms", 0.0))
    gpu_layers = int(summary_data.get("gpu_layers", 0))
    median_ttft = round(statistics.median(ttfts), 1) if ttfts else 0.0
    median_tps = round(statistics.median(tps_values), 2) if tps_values else 0.0

    budget_4gb_pass = (
        model_size_mb <= 400.0
        and peak_pss_mb <= 950.0
        and gpu_layers == 0
        and cold_start_ms <= 5000.0
        and median_ttft <= 2500.0
        and schema_validity_pct >= 90.0
    )

    return {
        "total_prompts": total,
        "evaluated_prompts": len(outputs),
        "json_validity_pct": json_validity_pct,
        "schema_validity_pct": schema_validity_pct,
        "intent_accuracy_pct": intent_acc_pct,
        "task_count_accuracy_pct": task_count_pct,
        "field_accuracy_pct": field_acc_pct,
        "non_hallucination_pct": non_hallucination_pct,
        "median_ttft_ms": median_ttft,
        "median_tokens_per_sec": median_tps,
        "model_size_mb": model_size_mb,
        "peak_pss_mb": peak_pss_mb,
        "cold_start_ms": cold_start_ms,
        "gpu_layers": gpu_layers,
        "passes_4gb_budget_phone_gate": budget_4gb_pass,
    }


def main() -> None:
    parser = argparse.ArgumentParser(description="Evaluate Orbit M3 benchmark JSONL.")
    parser.add_argument("--dataset", required=True, type=Path)
    parser.add_argument("--results", required=True, type=Path)
    parser.add_argument("--summary", required=False, type=Path, default=None)
    args = parser.parse_args()

    report = evaluate_model(args.dataset, args.results, args.summary)
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
