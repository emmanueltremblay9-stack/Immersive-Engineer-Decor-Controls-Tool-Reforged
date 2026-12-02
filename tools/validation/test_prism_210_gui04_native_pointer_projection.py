"""Exact XTest-only harness pointer preparation, preserving every older record."""
import copy
import json
from pathlib import Path
import subprocess
import unittest
from unittest.mock import patch

import prism_210_history_projection as projection


BASE = "2d6399dfa46b94d5503006423af10d6f70abd569"
HARNESS = "src/factoryPlacerNativeValidation/java/com/oblixorprime/iedctrtest/factoryplacer/NativeFactoryPlacerV2ReferenceValidation.java"


def at_baseline(path):
    return subprocess.check_output(["git", "show", BASE + ":" + path], cwd=projection.ROOT)


class Gui04NativePointerProjectionTests(unittest.TestCase):
    def test_exact_scope_baseline_and_harness_hashes(self):
        record = projection._gui04_native_pointer_record()
        self.assertEqual(record["base_commit"], BASE)
        self.assertEqual(set(record["files"]), {HARNESS})
        layer = record["files"][HARNESS]
        self.assertEqual(layer["previous_source_commit"], BASE)
        self.assertEqual(layer["old_sha256"], "bfacaad54f24c4a106c397465e22f2166bc66ae1e2381f389a4569c235cc2d40")
        self.assertEqual(layer["new_sha256"], "c8cd7059ef5efaec9d541e463ccfcff8881e9c84ee80d31d0ba8991695a5ae68")
        self.assertEqual(projection.GUI04_NATIVE_POINTER_RECORD.read_bytes(), projection.GUI04_NATIVE_POINTER_RECORD_BYTES)

    def test_reversal_and_composition_preserve_exact_history_without_writes(self):
        previous = at_baseline(HARNESS)
        current = (projection.ROOT / HARNESS).read_bytes()
        layer = projection._gui04_native_pointer_record()["files"][HARNESS]
        self.assertEqual(projection.sha256(previous), layer["old_sha256"])
        self.assertEqual(projection.sha256(current), projection.expected_current_sha256(HARNESS))
        at_pointer_layer = projection.project_before_factory_placer_row_selection(HARNESS, current, strict=True)
        self.assertEqual(projection.sha256(at_pointer_layer), layer["new_sha256"])
        self.assertEqual(projection.project_before_gui04_native_pointer(HARNESS, current, strict=True), previous)
        self.assertEqual(projection.project_before_gui04_native_pointer(HARNESS, previous, strict=True), previous)
        for project in (projection.project_before_gui04_mechanical_capture,
                        projection.project_before_gui04_mechanical_input,
                        projection.project_before_gui04_mechanical_r1,
                        projection.project_current_candidate):
            with self.subTest(project=project.__name__):
                self.assertEqual(project(HARNESS, current, strict=True), project(HARNESS, previous, strict=True))
        self.assertEqual((projection.ROOT / HARNESS).read_bytes(), current)

    def test_unrecorded_changes_inside_and_outside_the_layer_fail_closed(self):
        current = (projection.ROOT / HARNESS).read_bytes()
        layer = projection._gui04_native_pointer_record()["files"][HARNESS]
        first = layer["hunks"][0]
        self.assertTrue(first["current"])
        offset = sum(len(line) for line in current.splitlines(keepends=True)[:first["start"]])
        inside = current[:offset] + bytes((current[offset] ^ 1,)) + current[offset + 1:]
        for mutated in (inside, current + b"unrecorded pointer edit\n", bytes((current[0] ^ 1,)) + current[1:]):
            with self.subTest(mutation=projection.sha256(mutated)):
                self.assertNotEqual(mutated, current)
                with self.assertRaisesRegex(AssertionError, "Unrecognized #210"):
                    projection.project_before_gui04_native_pointer(HARNESS, mutated, strict=True)
                with self.assertRaises(AssertionError):
                    projection.project_current_candidate(HARNESS, mutated, strict=True)

    def test_reversal_rejects_forged_hunks_and_old_hash(self):
        layer = projection._gui04_native_pointer_record()["files"][HARNESS]
        current = projection.project_before_factory_placer_row_selection(
            HARNESS, (projection.ROOT / HARNESS).read_bytes(), strict=True)
        wrong_hunk = copy.deepcopy(layer)
        wrong_hunk["hunks"][0]["current"] += "unrecorded"
        with self.assertRaisesRegex(AssertionError, "hunk mismatch"):
            projection._reverse_layer(HARNESS, current, wrong_hunk)
        wrong_previous = copy.deepcopy(layer)
        wrong_previous["old_sha256"] = "0" * 64
        with self.assertRaisesRegex(AssertionError, "outside recorded hunks"):
            projection._reverse_layer(HARNESS, current, wrong_previous)

    def test_record_bytes_schema_and_base_remain_guarded(self):
        original = projection.GUI04_NATIVE_POINTER_RECORD_BYTES
        with patch.object(projection, "GUI04_NATIVE_POINTER_RECORD_BYTES", original + b" "):
            with self.assertRaisesRegex(AssertionError, "record changed"):
                projection._gui04_native_pointer_record()
        for key, value in (("schema", "unknown"), ("base_commit", "0" * 40)):
            changed = json.loads(original)
            changed[key] = value
            encoded = json.dumps(changed).encode()
            with self.subTest(key=key), patch.multiple(projection,
                    GUI04_NATIVE_POINTER_RECORD_BYTES=encoded,
                    GUI04_NATIVE_POINTER_RECORD_SHA256=projection.sha256(encoded)):
                with self.assertRaisesRegex(AssertionError, "baseline changed"):
                    projection._gui04_native_pointer_record()

    def test_every_prior_record_keeps_its_original_bytes(self):
        paths = subprocess.check_output([
            "git", "ls-tree", "-r", "--name-only", BASE, "--", "tools/validation"
        ], cwd=projection.ROOT, text=True).splitlines()
        paths = [path for path in paths
                 if Path(path).name.startswith("prism_210_") and path.endswith("projection.json")]
        self.assertGreaterEqual(len(paths), 10)
        for path in paths:
            with self.subTest(path=path):
                self.assertEqual((projection.ROOT / path).read_bytes(), at_baseline(path))

    def test_runtime_oracle_workflows_and_jar_pins_remain_unchanged(self):
        paths = (
            "tools/validation/factory_placer_v2_reference_native.py",
            "tools/validation/test_factory_placer_v2_reference_native.py",
            ".github/workflows/barrel-v5-packaged-native.yml",
            ".github/workflows/smelter-packaged-native.yml",
            ".github/workflows/milking-packaged-native.yml",
            ".github/workflows/tfc-packaged-native.yml",
            "gradle/tfc-packaged-validation.gradle",
            "tools/validation/tfc_packaged_recovery_native.py",
            "tools/validation/tfc_packaged_mooshroom_native.py",
            "src/main/java/com/oblixorprime/engineersdecorreforged/client/FactoryPlacerMechanicalArtwork.java",
            "src/main/java/com/oblixorprime/engineersdecorreforged/client/FactoryPlacerV2ReferenceScreen.java",
            "src/main/java/com/oblixorprime/engineersdecorreforged/utility/FactoryPlacerButtonAnimation.java",
        )
        for path in paths:
            with self.subTest(path=path):
                candidate = (projection.ROOT / path).read_bytes()
                current = projection.project_before_fitted_native_qa(path, candidate, strict=True)
                self.assertEqual(current, at_baseline(path))
                self.assertEqual(projection.project_before_gui04_native_pointer(path, current), current)


if __name__ == "__main__":
    unittest.main()
