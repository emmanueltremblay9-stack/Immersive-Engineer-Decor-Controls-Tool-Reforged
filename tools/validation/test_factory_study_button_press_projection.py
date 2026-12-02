"""Factory Study button press provenance, independent of older pinned tests."""
import subprocess
import unittest

from prism_210_history_projection import (
    ROOT, _factory_study_button_press_record, project_before_factory_study_button_press,
    project_current_candidate,
)


class FactoryStudyButtonPressProjectionTests(unittest.TestCase):
    def test_factory_study_button_press_accepts_only_exact_screen_delta(self):
        path = "src/main/java/com/oblixorprime/engineersdecorreforged/client/FactoryStudyScreen.java"
        record = _factory_study_button_press_record()
        self.assertEqual(set(record["files"]), {path})
        candidate = (ROOT / path).read_bytes()
        base = subprocess.check_output(["git", "show", f"{record['base_commit']}:{path}"], cwd=ROOT)
        self.assertEqual(project_before_factory_study_button_press(path, candidate, strict=True), base)
        self.assertEqual(project_before_factory_study_button_press(path, base, strict=True), base)
        self.assertEqual(project_current_candidate(path, candidate, strict=True),
                         project_current_candidate(path, base, strict=True))
        mutated = candidate.replace(b"animation.press(", b"animation.release(", 1)
        self.assertNotEqual(mutated, candidate)
        for project in (project_before_factory_study_button_press, project_current_candidate):
            with self.subTest(project=project.__name__):
                with self.assertRaisesRegex(AssertionError, "Unrecognized #210 candidate bytes|outside the #210 projection allowlist"):
                    project(path, mutated, strict=True)
        self.assertEqual((ROOT / path).read_bytes(), candidate)
