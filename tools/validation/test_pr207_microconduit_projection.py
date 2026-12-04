import subprocess
import unittest

import prism_210_history_projection as projection


class Pr207MicroconduitProjectionTests(unittest.TestCase):
    def test_only_recorded_microconduit_blobs_project_to_exact_main_bytes(self):
        record = projection._pr207_microconduit_record()
        self.assertCountEqual(
            [path.rsplit("/", 1)[-1] for path in record["files"]],
            ["ModBlocks.java", "ExternalFluidloggingGameTests.java", "en_us.json", "fr_fr.json"],
        )
        for path, layer in record["files"].items():
            with self.subTest(path=path):
                before, candidate = (
                    subprocess.check_output(["git", "show", f"{record[commit]}:{path}"],
                                            cwd=projection.ROOT)
                    for commit in ("base_commit", "source_commit")
                )
                self.assertEqual(projection.sha256(before), layer["old_sha256"])
                self.assertEqual(projection.sha256(candidate), layer["new_sha256"])
                self.assertEqual((projection.ROOT / path).read_bytes(), candidate)
                self.assertEqual(projection.expected_current_sha256(path), layer["new_sha256"])
                self.assertEqual(projection.project_before_pr207_microconduits(path, candidate, strict=True), before)
                self.assertEqual(projection.project_before_pr207_microconduits(path, before, strict=True), before)
                self.assertEqual(projection.project_current_candidate(path, candidate),
                                 projection.project_current_candidate(path, before))
                changed_line = next(hunk["current"].encode("utf-8") for hunk in layer["hunks"]
                                    if hunk["current"])
                for mutation in (candidate + b" ", candidate.replace(changed_line, b"\n", 1)):
                    self.assertNotEqual(mutation, candidate)
                    with self.assertRaisesRegex(AssertionError, "Unrecognized #207 microconduit"):
                        projection.project_before_pr207_microconduits(path, mutation, strict=True)
