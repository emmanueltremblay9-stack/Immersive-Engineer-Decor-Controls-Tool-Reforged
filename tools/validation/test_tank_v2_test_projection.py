import subprocess
import unittest
from pathlib import Path
from tank_v2_test_projection import PATH, PREVIOUS, CURRENT, digest, project

ROOT = Path(__file__).resolve().parents[2]
BASE = "619d656286fadf354c2e993b51e8b211acc404e7"


class TankCatalogueProjectionTest(unittest.TestCase):
    def test_only_count_changed(self):
        previous = subprocess.check_output(["git", "show", BASE + ":" + PATH], cwd=ROOT)
        current = (ROOT / PATH).read_bytes()
        self.assertEqual(digest(previous), PREVIOUS)
        self.assertEqual(digest(current), CURRENT)
        self.assertEqual(project(PATH, current, strict=True), previous)
        with self.assertRaises(AssertionError):
            project(PATH, current + b" ", strict=True)
