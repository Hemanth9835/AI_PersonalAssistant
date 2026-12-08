#!/usr/bin/env python3
"""Unit tests for Orbit M3 benchmark dataset integrity and evaluator scoring."""

import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import evaluate_benchmark as eb

DATASET_PATH = Path(__file__).resolve().parents[1] / "datasets" / "orbit_bench_v1.jsonl"

EXPECTED_CATEGORIES = {
    "single_task",
    "multi_task",
    "durations",
    "exact_dates",
    "relative_dates",
    "time_only",
    "missing_info",
    "ambiguous",
    "conflicting",
    "recurring",
    "reminders_alarms",
    "goal_decomposition",
    "invalid_unsupported",
}


class BenchmarkEvaluatorTests(unittest.TestCase):
    def test_dataset_has_at_least_50_prompts_and_all_13_categories(self) -> None:
        rows = eb.load_jsonl(DATASET_PATH)
        self.assertGreaterEqual(len(rows), 50)
        ids = [r["id"] for r in rows]
        self.assertEqual(len(ids), len(set(ids)), "Duplicate prompt IDs found")
        cats = {r["category"] for r in rows}
        self.assertEqual(EXPECTED_CATEGORIES, cats)

    def test_evaluator_scores_perfect_vs_malformed_outputs(self) -> None:
        rows = eb.load_jsonl(DATASET_PATH)
        with tempfile.TemporaryDirectory() as tmp:
            tmp_dir = Path(tmp)
            results_file = tmp_dir / "results.jsonl"
            summary_file = tmp_dir / "summary.json"

            # Synthesize exact gold-matching predictions for all 55 prompts
            lines = []
            for row in rows:
                exp = row["expected"]
                pred_tasks = [
                    {
                        "title": " ".join(t["title_keywords"]) or "Task",
                        "raw_date_text": t.get("raw_date_text"),
                        "start_time": t.get("start_time"),
                        "duration_minutes": t.get("duration_minutes"),
                        "priority": None,
                        "action_type": t["action_type"],
                    }
                    for t in exp["tasks"]
                ]
                pred_obj = {
                    "schema_version": "1.0",
                    "intent": exp["intent"],
                    "tasks": pred_tasks,
                }
                lines.append(
                    json.dumps(
                        {
                            "id": row["id"],
                            "raw_output": json.dumps(pred_obj),
                            "ttft_ms": 620,
                            "tokens_per_sec": 18.5,
                        }
                    )
                )
            results_file.write_text("\n".join(lines), encoding="utf-8")
            summary_file.write_text(
                json.dumps(
                    {
                        "model_size_mb": 241.4,
                        "peak_pss_mb": 520.0,
                        "cold_start_ms": 950.0,
                        "gpu_layers": 0,
                    }
                ),
                encoding="utf-8",
            )

            report = eb.evaluate_model(DATASET_PATH, results_file, summary_file)
            self.assertEqual(100.0, report["json_validity_pct"])
            self.assertEqual(100.0, report["schema_validity_pct"])
            self.assertEqual(100.0, report["intent_accuracy_pct"])
            self.assertEqual(100.0, report["field_accuracy_pct"])
            self.assertEqual(100.0, report["non_hallucination_pct"])
            self.assertTrue(report["passes_4gb_budget_phone_gate"])

            # Now test a 768 MB model exceeding the 4 GB budget phone RAM/size gate
            summary_file.write_text(
                json.dumps(
                    {
                        "model_size_mb": 768.7,
                        "peak_pss_mb": 1150.0,
                        "cold_start_ms": 2200.0,
                        "gpu_layers": 0,
                    }
                ),
                encoding="utf-8",
            )
            heavy_report = eb.evaluate_model(DATASET_PATH, results_file, summary_file)
            self.assertFalse(heavy_report["passes_4gb_budget_phone_gate"])


if __name__ == "__main__":
    unittest.main()
