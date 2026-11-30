"""The resize layer must link the actual candidate to the exact #210 parent."""
import subprocess
import unittest
from unittest.mock import patch

import prism_210_history_projection as projection

JAVA = "src/main/java/com/oblixorprime/engineersdecorreforged/"
PRODUCTION = {
    JAVA + "client/Gui11V5CArtwork.java",
    JAVA + "client/MachineScreen.java",
    JAVA + "client/ThermalVerticalScreen.java",
    JAVA + "compat/jei/EngineersDecorJeiPlugin.java",
}


class GuiResizeProjectionTests(unittest.TestCase):
    def test_exact_production_delta_reverses_to_parent_blobs(self):
        record = projection._gui_resize_record()
        self.assertEqual(set(record["files"]), PRODUCTION)
        git = lambda *args: subprocess.check_output(["git", *args], cwd=projection.ROOT)
        base, code = record["base_commit"], record["code_commit"]
        self.assertEqual(git("rev-parse", code + "^").decode().strip(), base)
        for path in sorted(PRODUCTION):
            with self.subTest(path=path):
                current = (projection.ROOT / path).read_bytes()
                original = git("show", f"{base}:{path}")
                self.assertEqual(projection.project_before_fitted_native_qa(path, current, strict=True),
                                 git("show", f"{code}:{path}"))
                self.assertEqual(projection.sha256(current), projection.expected_current_sha256(path))
                self.assertEqual(projection.project_before_gui_resize(path, current, strict=True), original)
                self.assertEqual(projection.project_before_gui_resize(path, original, strict=True), original)
                self.assertEqual(
                    projection.project_current_candidate(path, current),
                    projection.project_current_candidate(path, original),
                )

    def test_foreign_source_bytes_and_modified_record_are_rejected(self):
        for path in sorted(PRODUCTION):
            current = (projection.ROOT / path).read_bytes()
            with self.subTest(path=path), self.assertRaisesRegex(AssertionError, "GUI resize layer"):
                projection.project_before_gui_resize(path, current + b"// unreviewed\n", strict=True)
        with patch.object(projection, "GUI_RESIZE_RECORD_BYTES", projection.GUI_RESIZE_RECORD_BYTES + b"\n"):
            with self.assertRaisesRegex(AssertionError, "projection record changed"):
                projection._gui_resize_record()

    def test_foreign_source_is_still_rejected_by_historical_entry_points(self):
        path = JAVA + "client/MachineScreen.java"
        mutation = (projection.ROOT / path).read_bytes() + b"// unreviewed\n"
        for project in (projection.project_current_candidate, projection.project_before_gui11_v5c):
            with self.subTest(project=project.__name__), self.assertRaisesRegex(
                AssertionError, "Unrecognized #210 candidate bytes"
            ):
                project(path, mutation, strict=True)


if __name__ == "__main__":
    unittest.main()
