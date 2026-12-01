"""Exact TFC pin and test-harness input layers over GUI04 R1, without runtime edits."""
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
HARNESS = "src/factoryPlacerNativeValidation/java/com/oblixorprime/iedctrtest/factoryplacer/NativeFactoryPlacerV2ReferenceValidation.java"
TFC_PATHS = {
    ".github/workflows/tfc-packaged-native.yml",
    "gradle/tfc-packaged-validation.gradle",
    "tools/validation/tfc_packaged_recovery_native.py",
    "tools/validation/tfc_packaged_mooshroom_native.py",
    "tools/validation/test_tfc_packaged_driver.py",
}


def at_baseline(path):
    return subprocess.check_output(["git", "show", BASE + ":" + path], cwd=projection.ROOT)


def layers():
    return (
        ("GUI04_TFC_REPIN", projection._gui04_tfc_repin_record,
         projection.project_before_gui04_tfc_repin, TFC_PATHS),
        ("GUI04_MECHANICAL_INPUT", projection._gui04_mechanical_input_record,
         projection.project_before_gui04_mechanical_input, {HARNESS}),
    )


class Gui04FollowupProjectionTests(unittest.TestCase):
    def test_records_have_exact_scope_and_observed_provenance(self):
        for name, read, _, paths in layers():
            with self.subTest(layer=name):
                record = read()
                self.assertEqual(record["base_commit"], BASE)
                self.assertEqual(set(record["files"]), paths)
                self.assertEqual(getattr(projection, name + "_RECORD").read_bytes(),
                                 getattr(projection, name + "_RECORD_BYTES"))
        tfc = projection._gui04_tfc_repin_record()
        self.assertEqual(tfc["artifact"], projection._gui04_mechanical_repin_record()["artifact"])
        self.assertEqual(tfc["artifact"]["sha256"], NEW)
        self.assertEqual(tfc["artifact"]["source_sha"], BASE)
        harness = projection._gui04_mechanical_input_record()["files"][HARNESS]
        self.assertEqual(harness["old_sha256"], "ee51e7bc43f2a9a01f459e88399155ba3f1ada5a154a25b0263d5160741d8ef7")
        self.assertEqual(harness["new_sha256"], "0111b17e93d5cbfb0dbb6d4638ca4d0d6be33fcf7bf27c3f3eda83b10586d781")
        self.assertTrue(HARNESS.startswith("src/factoryPlacerNativeValidation/"))

    def test_tfc_changes_exactly_five_hash_literals_and_nothing_else(self):
        record = projection._gui04_tfc_repin_record()
        self.assertEqual(sum(item["replacement_count"] for item in record["files"].values()), 5)
        for path, layer in record["files"].items():
            with self.subTest(path=path):
                previous = at_baseline(path)
                candidate = (projection.ROOT / path).read_bytes()
                current = projection.project_before_fitted_native_qa(path, candidate, strict=True)
                self.assertEqual(layer["replacement_count"], 1)
                self.assertEqual(previous.count(OLD.encode()), 1)
                self.assertEqual(current.count(NEW.encode()), 1)
                self.assertEqual(current, previous.replace(OLD.encode(), NEW.encode()))

    def test_each_layer_reverses_exactly_and_composes_without_rewriting_files(self):
        for name, read, strip, _ in layers():
            for path, layer in read()["files"].items():
                with self.subTest(layer=name, path=path):
                    previous = at_baseline(path)
                    candidate = (projection.ROOT / path).read_bytes()
                    self.assertEqual(projection.expected_current_sha256(path), projection.sha256(candidate))
                    current = projection.project_before_gui04_mechanical_capture(path, candidate)
                    self.assertEqual(layer["previous_source_commit"], BASE)
                    self.assertEqual(projection.sha256(previous), layer["old_sha256"])
                    self.assertEqual(projection.sha256(current), layer["new_sha256"])
                    self.assertEqual(strip(path, current, strict=True), previous)
                    self.assertEqual(strip(path, previous, strict=True), previous)
                    self.assertEqual(projection.project_current_candidate(path, current, strict=True),
                                     projection.project_current_candidate(path, previous, strict=True))
                    self.assertEqual(projection.project_before_gui11_v5c(path, current),
                                     projection.project_before_gui11_v5c(path, previous))
                    self.assertEqual((projection.ROOT / path).read_bytes(), candidate)

    def test_unknown_edits_inside_and_outside_recorded_hunks_fail_closed(self):
        for name, read, strip, _ in layers():
            for path in read()["files"]:
                current = (projection.ROOT / path).read_bytes()
                changed_first_byte = bytes((current[0] ^ 1,)) + current[1:]
                mutations = [current + b"unrecorded change\n", changed_first_byte]
                if path in TFC_PATHS:
                    historical = projection.project_before_fitted_native_qa(path, current, strict=True)
                    mutations.append(historical.replace(NEW.encode(), b"0" * 64, 1))
                for mutated in mutations:
                    with self.subTest(layer=name, path=path, mutation=projection.sha256(mutated)):
                        self.assertNotEqual(mutated, current)
                        with self.assertRaisesRegex(AssertionError, "Unrecognized #210"):
                            strip(path, mutated, strict=True)
                        with self.assertRaises(AssertionError):
                            projection.project_current_candidate(path, mutated, strict=True)

    def test_record_bytes_schema_and_baseline_are_guarded(self):
        for name, read, _, _ in layers():
            original = getattr(projection, name + "_RECORD_BYTES")
            with self.subTest(layer=name), patch.object(projection, name + "_RECORD_BYTES", original + b" "):
                with self.assertRaisesRegex(AssertionError, "record changed"):
                    read()
            for key, value in (("schema", "unknown"), ("base_commit", "0" * 40)):
                changed = json.loads(original)
                changed[key] = value
                encoded = json.dumps(changed).encode()
                with self.subTest(layer=name, key=key), patch.multiple(projection, **{
                        name + "_RECORD_BYTES": encoded,
                        name + "_RECORD_SHA256": projection.sha256(encoded)}):
                    with self.assertRaisesRegex(AssertionError, "baseline changed"):
                        read()

    def test_reversal_rejects_forged_hunks_or_previous_digest(self):
        for name, read, _, _ in layers():
            for path, layer in read()["files"].items():
                current = (projection.ROOT / path).read_bytes()
                current = projection.project_before_gui04_mechanical_capture(path, current)
                with self.subTest(layer=name, path=path):
                    wrong_hunk = copy.deepcopy(layer)
                    wrong_hunk["hunks"][0]["current"] += "unrecorded"
                    with self.assertRaisesRegex(AssertionError, "hunk mismatch"):
                        projection._reverse_layer(path, current, wrong_hunk)
                    wrong_previous = copy.deepcopy(layer)
                    wrong_previous["old_sha256"] = "0" * 64
                    with self.assertRaisesRegex(AssertionError, "outside recorded hunks"):
                        projection._reverse_layer(path, current, wrong_previous)

    def test_all_prior_records_and_barrel_workflow_keep_original_bytes(self):
        paths = subprocess.check_output([
            "git", "ls-tree", "-r", "--name-only", BASE, "--", "tools/validation"
        ], cwd=projection.ROOT, text=True).splitlines()
        paths = [path for path in paths
                 if Path(path).name.startswith("prism_210_") and path.endswith("projection.json")]
        self.assertGreaterEqual(len(paths), 10)
        paths.append(".github/workflows/barrel-v5-packaged-native.yml")
        for path in paths:
            with self.subTest(path=path):
                self.assertEqual((projection.ROOT / path).read_bytes(), at_baseline(path))
        self.assertEqual(projection.sha256(projection.GUI04_MECHANICAL_REPIN_RECORD.read_bytes()),
                         "e6ace26c211226497167d98d4ed1e9042a69414e8a7f5f2e544406083991b71c")


if __name__ == "__main__":
    unittest.main()
