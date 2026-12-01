import subprocess
import unittest

import prism_210_history_projection as projection


class FittedNativeQAProjectionTests(unittest.TestCase):
    def test_project_only_exact_authorized_delta(self):
        record = projection._fitted_native_qa_record()
        for path, layer in record["files"].items():
            with self.subTest(path=path):
                candidate = (projection.ROOT / path).read_bytes()
                current = projection.project_before_factory_placer_row_selection(path, candidate, strict=True)
                before = subprocess.check_output(["git", "show", record["base_commit"] + ":" + path],
                                                 cwd=projection.ROOT)
                self.assertEqual(projection.sha256(current), layer["new_sha256"])
                self.assertEqual(projection.project_before_fitted_native_qa(path, current, strict=True), before)
                with self.assertRaisesRegex(AssertionError, "Unrecognized #210"):
                    projection.project_before_fitted_native_qa(path, current + b"# unknown edit\n", strict=True)
