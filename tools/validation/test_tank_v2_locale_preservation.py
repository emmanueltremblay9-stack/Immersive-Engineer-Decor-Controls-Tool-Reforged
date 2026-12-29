import json
import subprocess
import unittest
from pathlib import Path
from tank_v2_locale_projection import BASE_COMMIT, RECORDS, project, digest

ROOT = Path(__file__).resolve().parents[2]


class TankV2LocalePreservation(unittest.TestCase):
    def test_exact_additions_only(self):
        self.assertEqual(len(RECORDS), 3)
        for path, row in RECORDS.items():
            with self.subTest(path=path):
                before = subprocess.check_output(["git", "show", BASE_COMMIT + ":" + path], cwd=ROOT)
                after = (ROOT / path).read_bytes()
                self.assertEqual(digest(before), row["old"])
                self.assertEqual(digest(after), row["current"])
                self.assertEqual(project(path, after, strict=True), before)
                a, b = json.loads(before), json.loads(after)
                added = set(b) - set(a)
                self.assertEqual(added, {f"block.immersive_engineer_decor_controls_tool_reforged.{size}_industrial_tank_v2"
                                         for size in ("small", "large", "heavy")})
                self.assertEqual({k: b[k] for k in a}, a)
                with self.assertRaises(AssertionError):
                    project(path, after.replace(b'"', b"!", 1), strict=True)
                with self.assertRaises(AssertionError):
                    project(path, after + b" ", strict=True)
