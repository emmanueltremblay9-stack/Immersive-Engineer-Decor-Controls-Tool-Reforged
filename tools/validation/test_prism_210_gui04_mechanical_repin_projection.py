"""Four exact pin replacements for the observed GUI04 JAR; no gate relaxation."""
import copy
import json
from pathlib import Path
import subprocess
import unittest
from unittest.mock import patch

import prism_210_history_projection as projection


BASE = "7e53db8a776e9ff2cca1339d5509db9ee56ca874"
OLD = "cb8a3b76ca7e11698265f599df84606a84372c4bf39aad71cbe0808f18a52221"
NEW = "b2807e55a95384821ae3da0e1cbdcd2388e8ef06d9daf53d7cba81ae6bc92667"
PATHS = {
    ".github/workflows/milking-packaged-native.yml",
    ".github/workflows/smelter-packaged-native.yml",
}


def at_baseline(path):
    return subprocess.check_output(["git", "show", BASE + ":" + path], cwd=projection.ROOT)


class Gui04MechanicalRepinProjectionTests(unittest.TestCase):
    def test_receipt_identifies_the_exact_observed_ci_jar_and_no_native_pass(self):
        record = projection._gui04_mechanical_repin_record()
        self.assertEqual(record["base_commit"], BASE)
        self.assertEqual(record["artifact"], {
            "source_sha": BASE,
            "source_tree": "6d101d9243d61ef69adf7b6789ad3e6a684bc1d3",
            "sha256": NEW,
            "previous_sha256": OLD,
            "size_bytes": 124081364,
            "workflow_run_id": 46180058753,
            "artifact_id": 15277206233,
            "artifact_sha256": "835e8f9e086e323fa46cc6fa30e126f5137aff978a97a20f4ab099b78b577c67",
            "native_result_for_artifact": "NOT_PERFORMED: expected old JAR hash stopped the native launch",
        })
        self.assertEqual(projection.GUI04_MECHANICAL_REPIN_RECORD.read_bytes(),
                         projection.GUI04_MECHANICAL_REPIN_RECORD_BYTES)

    def test_exactly_four_literals_change_and_reverse_to_7e53(self):
        record = projection._gui04_mechanical_repin_record()
        self.assertEqual(set(record["files"]), PATHS)
        self.assertEqual(sum(layer["replacement_count"] for layer in record["files"].values()), 4)
        for path, layer in record["files"].items():
            with self.subTest(path=path):
                previous = at_baseline(path)
                candidate = (projection.ROOT / path).read_bytes()
                current = projection.project_before_fitted_native_qa(path, candidate, strict=True)
                self.assertEqual(layer["previous_source_commit"], BASE)
                self.assertEqual(layer["replacement_count"], 2)
                self.assertEqual(previous.count(OLD.encode()), 2)
                self.assertEqual(current.count(NEW.encode()), 2)
                self.assertEqual(current, previous.replace(OLD.encode(), NEW.encode()))
                self.assertEqual(projection.sha256(previous), layer["old_sha256"])
                self.assertEqual(projection.sha256(current), layer["new_sha256"])
                self.assertEqual(projection.expected_current_sha256(path), projection.sha256(candidate))
                self.assertEqual(projection.project_before_gui04_mechanical_repin(
                    path, current, strict=True), previous)
                self.assertEqual(projection.project_before_gui04_mechanical_repin(
                    path, previous, strict=True), previous)

    def test_composition_preserves_every_historical_view_and_runtime_bytes(self):
        for path in PATHS:
            with self.subTest(path=path):
                current = (projection.ROOT / path).read_bytes()
                previous = at_baseline(path)
                old = subprocess.check_output([
                    "git", "show", "f3189eb153a4c1ac31f9072be49a2c8872c0f1e6:" + path
                ], cwd=projection.ROOT)
                self.assertEqual(projection.project_current_candidate(path, current, strict=True),
                                 projection.project_current_candidate(path, previous, strict=True))
                self.assertEqual(projection.project_current_candidate(path, current, strict=True),
                                 projection.project_current_candidate(path, old, strict=True))
                self.assertEqual(projection.project_before_gui11_v5c(path, current),
                                 projection.project_before_gui11_v5c(path, previous))
                self.assertEqual(projection.project_before_gui04_mechanical_repin(path, old), old)
                self.assertEqual((projection.ROOT / path).read_bytes(), current)

    def test_wrong_digest_and_any_unrecorded_workflow_edit_are_rejected(self):
        for path in PATHS:
            candidate = (projection.ROOT / path).read_bytes()
            current = projection.project_before_fitted_native_qa(path, candidate, strict=True)
            mutations = (
                current.replace(NEW.encode(), b"0" * 64, 1),
                current.replace(b"--timeout 900", b"--timeout 1", 1),
                current + b"unrecorded workflow change\n",
            )
            for mutated in mutations:
                with self.subTest(path=path, mutation=projection.sha256(mutated)):
                    self.assertNotEqual(mutated, current)
                    with self.assertRaisesRegex(AssertionError, "Unrecognized #210"):
                        projection.project_before_gui04_mechanical_repin(path, mutated, strict=True)
                    with self.assertRaisesRegex(AssertionError, "Unrecognized #210"):
                        projection.project_current_candidate(path, mutated, strict=True)

    def test_reversal_checks_exact_hunks_and_previous_digest(self):
        for path, layer in projection._gui04_mechanical_repin_record()["files"].items():
            candidate = (projection.ROOT / path).read_bytes()
            current = projection.project_before_fitted_native_qa(path, candidate, strict=True)
            with self.subTest(path=path):
                wrong_hunk = copy.deepcopy(layer)
                wrong_hunk["hunks"][0]["current"] += "unrecorded"
                with self.assertRaisesRegex(AssertionError, "hunk mismatch"):
                    projection._reverse_layer(path, current, wrong_hunk)
                wrong_previous = copy.deepcopy(layer)
                wrong_previous["old_sha256"] = "0" * 64
                with self.assertRaisesRegex(AssertionError, "outside recorded hunks"):
                    projection._reverse_layer(path, current, wrong_previous)

    def test_record_bytes_schema_and_base_remain_guarded(self):
        original = projection.GUI04_MECHANICAL_REPIN_RECORD_BYTES
        with patch.object(projection, "GUI04_MECHANICAL_REPIN_RECORD_BYTES", original + b" "):
            with self.assertRaisesRegex(AssertionError, "record changed"):
                projection._gui04_mechanical_repin_record()
        for key, value in (("schema", "unknown"), ("base_commit", "0" * 40)):
            changed = json.loads(original)
            changed[key] = value
            encoded = json.dumps(changed).encode()
            with self.subTest(key=key), patch.multiple(projection,
                    GUI04_MECHANICAL_REPIN_RECORD_BYTES=encoded,
                    GUI04_MECHANICAL_REPIN_RECORD_SHA256=projection.sha256(encoded)):
                with self.assertRaisesRegex(AssertionError, "baseline changed"):
                    projection._gui04_mechanical_repin_record()

    def test_prior_records_and_runtime_gates_are_unchanged_after_exact_tfc_layer(self):
        prior_records = subprocess.check_output([
            "git", "ls-tree", "-r", "--name-only", BASE, "--", "tools/validation"
        ], cwd=projection.ROOT, text=True).splitlines()
        unchanged = [path for path in prior_records
                     if Path(path).name.startswith("prism_210_") and path.endswith("projection.json")]
        self.assertGreaterEqual(len(unchanged), 10)
        unchanged.extend([
            ".github/workflows/barrel-v5-packaged-native.yml",
            ".github/workflows/tfc-packaged-native.yml",
            "gradle/milking-packaged-validation.gradle",
            "gradle/smelter-packaged-validation.gradle",
            "gradle/tfc-packaged-validation.gradle",
            "tools/validation/milking_packaged_native.py",
            "tools/validation/smelter_packaged_native.py",
            "tools/validation/tfc_packaged_recovery_native.py",
            "tools/validation/tfc_packaged_mooshroom_native.py",
            "tools/validation/test_tfc_packaged_driver.py",
        ])
        for path in unchanged:
            with self.subTest(path=path):
                current = (projection.ROOT / path).read_bytes()
                prior = projection.project_before_gui04_tfc_repin(path, current, strict=True)
                self.assertEqual(prior, at_baseline(path))


if __name__ == "__main__":
    unittest.main()
