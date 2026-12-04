import subprocess
import unittest

import prism_210_history_projection as projection


class JarArtworkCleanupProjectionTests(unittest.TestCase):
    def test_exact_cleanup_projects_to_immutable_history_and_rejects_unrecorded_edits(self):
        path = "build.gradle"
        record = projection._jar_artwork_cleanup_record()
        self.assertEqual(set(record["files"]), {path})

        before, candidate, historical = (
            subprocess.check_output(["git", "show", f"{revision}:{path}"], cwd=projection.ROOT)
            for revision in (record["base_commit"], record["source_commit"], projection.BASE_COMMIT)
        )
        self.assertEqual((projection.ROOT / path).read_bytes(), candidate)
        self.assertEqual(projection.expected_current_sha256(path), projection.sha256(candidate))
        self.assertEqual(projection.project_before_jar_artwork_cleanup(path, candidate), before)
        self.assertEqual(projection.project_current_candidate(path, before, strict=True), historical)
        self.assertEqual(projection.project_current_candidate(path, candidate, strict=True), historical)

        mutations = {
            "inside exclusions": candidate.replace(
                b"block_breaker_v08/background.png", b"block_breaker_v08/other.png", 1
            ),
            "outside exclusions": candidate + b"\n// Unreviewed Gradle edit\n",
        }
        for location, mutated in mutations.items():
            with self.subTest(location=location):
                self.assertNotEqual(mutated, candidate)
                with self.assertRaisesRegex(AssertionError, "Unrecognized #210 candidate bytes: build.gradle"):
                    projection.project_current_candidate(path, mutated, strict=True)
