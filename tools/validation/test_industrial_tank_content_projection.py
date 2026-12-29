import subprocess
import unittest

import prism_210_history_projection as projection
from tank_v2_locale_projection import project
from tank_v2_test_projection import project as project_test


class IndustrialTankContentProjectionTests(unittest.TestCase):
    def test_only_the_exact_tank_additions_are_reversible(self):
        record = projection._industrial_tank_content_record()
        self.assertEqual(len(record["files"]), 4)
        for path, layer in record["files"].items():
            with self.subTest(path=path):
                before = subprocess.check_output(["git", "show", record["base_commit"] + ":" + path],
                                                 cwd=projection.ROOT)
                current = (projection.ROOT / path).read_bytes()
                self.assertEqual(projection.sha256(before), layer["old_sha256"])
                retained = project_test(path, project(path, current, strict=True), strict=True)
                self.assertEqual(projection.sha256(retained), layer["new_sha256"])
                self.assertEqual(projection.expected_current_sha256(path), projection.sha256(current))
                self.assertEqual(projection.project_before_industrial_tanks(path, retained, strict=True), before)
                self.assertEqual(projection.project_current_candidate(path, current),
                                 projection.project_current_candidate(path, before))
                with self.assertRaisesRegex(AssertionError, "Unrecognized industrial tank"):
                    projection.project_before_industrial_tanks(path, retained + b" ", strict=True)
