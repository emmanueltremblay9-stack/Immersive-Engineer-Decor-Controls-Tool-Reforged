"""Exact GUI04 R1 history adaptation, separate from current runtime qualification."""
import copy
import json
from pathlib import Path
import subprocess
import unittest
from unittest.mock import patch

import prism_210_history_projection as projection


BASE = "317535e759e0d64d709b38d500a3ad3bf331b27c"
PATHS = {
    "docs/testing/factory-placer-v2-reference/NATIVE_VALIDATION.md",
    "docs/testing/gui18-runtime-matrix.json",
    "src/factoryPlacerNativeValidation/java/com/oblixorprime/iedctrtest/factoryplacer/NativeFactoryPlacerV2ReferenceValidation.java",
    "src/factoryPlacerNativeValidation/java/com/oblixorprime/iedctrtest/factoryplacer/PackagedRuntimeProof.java",
    "src/main/java/com/oblixorprime/engineersdecorreforged/client/FactoryPlacerV2ReferenceScreen.java",
    "tools/validation/factory_placer_v2_reference_native.py",
    "tools/validation/test_factory_placer_v2_reference_native.py",
    "tools/validation/test_gui18_runtime_matrix.py",
}


def at_baseline(path):
    return subprocess.check_output(["git", "show", BASE + ":" + path], cwd=projection.ROOT)


class Gui04MechanicalProjectionTests(unittest.TestCase):
    def test_record_has_exact_scope_and_reverses_to_verified_baseline(self):
        record = projection._gui04_mechanical_r1_record()
        self.assertEqual(record["base_commit"], BASE)
        self.assertEqual(set(record["files"]), PATHS)
        self.assertEqual(projection.GUI04_MECHANICAL_R1_RECORD.read_bytes(),
                         projection.GUI04_MECHANICAL_R1_RECORD_BYTES)
        for path, layer in record["files"].items():
            with self.subTest(path=path):
                previous = at_baseline(path)
                candidate = (projection.ROOT / path).read_bytes()
                self.assertEqual(projection.expected_current_sha256(path), projection.sha256(candidate))
                candidate = projection.project_before_gui04_mechanical_input(path, candidate)
                self.assertEqual(layer["previous_source_commit"], BASE)
                self.assertEqual(projection.sha256(previous), layer["old_sha256"])
                self.assertEqual(projection.sha256(candidate), layer["new_sha256"])
                self.assertEqual(projection.sha256(candidate), layer["new_sha256"])
                self.assertEqual(projection.project_before_gui04_mechanical_r1(
                    path, candidate, strict=True), previous)
                self.assertEqual(projection.project_before_gui04_mechanical_r1(
                    path, previous, strict=True), previous)

    def test_projection_composes_with_existing_records_without_changing_runtime_bytes(self):
        for path in PATHS:
            with self.subTest(path=path):
                candidate = (projection.ROOT / path).read_bytes()
                previous = at_baseline(path)
                self.assertEqual(projection.project_current_candidate(path, candidate, strict=True),
                                 projection.project_current_candidate(path, previous, strict=False))
                self.assertEqual(projection.project_before_v5c_native_fit(path, candidate),
                                 projection.project_before_v5c_native_fit(path, previous))
                self.assertEqual((projection.ROOT / path).read_bytes(), candidate)

    def test_unknown_edits_fail_closed_in_exact_and_complete_projections(self):
        for path in PATHS:
            candidate = (projection.ROOT / path).read_bytes()
            changed_first_byte = bytes((candidate[0] ^ 1,)) + candidate[1:]
            for changed in (candidate + b"outside recorded R1 hunks\n", changed_first_byte):
                with self.subTest(path=path, length=len(changed)):
                    with self.assertRaises(AssertionError):
                        projection.project_before_gui04_mechanical_r1(path, changed, strict=True)
                    with self.assertRaises(AssertionError):
                        projection.project_current_candidate(path, changed, strict=True)

    def test_reversal_checks_exact_hunk_content_and_previous_digest(self):
        record = projection._gui04_mechanical_r1_record()
        for path, layer in record["files"].items():
            candidate = (projection.ROOT / path).read_bytes()
            candidate = projection.project_before_gui04_mechanical_input(path, candidate)
            with self.subTest(path=path):
                wrong_hunk = copy.deepcopy(layer)
                wrong_hunk["hunks"][0]["current"] += "unrecorded"
                with self.assertRaisesRegex(AssertionError, "hunk mismatch"):
                    projection._reverse_layer(path, candidate, wrong_hunk)
                wrong_previous = copy.deepcopy(layer)
                wrong_previous["old_sha256"] = "0" * 64
                with self.assertRaisesRegex(AssertionError, "outside recorded hunks"):
                    projection._reverse_layer(path, candidate, wrong_previous)

    def test_record_bytes_schema_and_base_are_independently_guarded(self):
        original = projection.GUI04_MECHANICAL_R1_RECORD_BYTES
        with patch.object(projection, "GUI04_MECHANICAL_R1_RECORD_BYTES", original + b" "):
            with self.assertRaisesRegex(AssertionError, "record changed"):
                projection._gui04_mechanical_r1_record()
        for key, value in (("schema", "unknown"), ("base_commit", "0" * 40)):
            changed = json.loads(original)
            changed[key] = value
            encoded = json.dumps(changed).encode()
            with self.subTest(key=key), patch.multiple(projection,
                    GUI04_MECHANICAL_R1_RECORD_BYTES=encoded,
                    GUI04_MECHANICAL_R1_RECORD_SHA256=projection.sha256(encoded)):
                with self.assertRaisesRegex(AssertionError, "baseline changed"):
                    projection._gui04_mechanical_r1_record()

    def test_prior_projection_records_retain_all_original_bytes(self):
        prior_records = subprocess.check_output([
            "git", "ls-tree", "-r", "--name-only", BASE, "--", "tools/validation"
        ], cwd=projection.ROOT, text=True).splitlines()
        prior_records = [path for path in prior_records
                         if Path(path).name.startswith("prism_210_") and path.endswith("projection.json")]
        self.assertGreaterEqual(len(prior_records), 10)
        for path in prior_records:
            with self.subTest(path=path):
                self.assertEqual((projection.ROOT / path).read_bytes(), at_baseline(path))

    def test_new_runtime_files_are_not_admitted_to_historical_allowlist(self):
        path = "src/main/java/com/oblixorprime/engineersdecorreforged/client/FactoryPlacerMechanicalArtwork.java"
        candidate = (projection.ROOT / path).read_bytes()
        self.assertIsNone(projection.expected_current_sha256(path))
        self.assertEqual(projection.project_before_gui04_mechanical_r1(path, candidate), candidate)
        with self.assertRaisesRegex(AssertionError, "outside the #210 projection allowlist"):
            projection.project_current_candidate(path, candidate, strict=True)


if __name__ == "__main__":
    unittest.main()
