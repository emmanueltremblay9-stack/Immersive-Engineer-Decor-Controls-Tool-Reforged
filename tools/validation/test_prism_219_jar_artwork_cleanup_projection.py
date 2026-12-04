import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import prism_210_history_projection as projection


class JarArtworkCleanupProjectionTests(unittest.TestCase):
    def test_exact_cleanup_projects_to_immutable_history_and_rejects_unrecorded_edits(self):
        path = "build.gradle"
        record = projection._jar_artwork_cleanup_record()
        self.assertEqual(set(record["files"]), {path})

        before, historical = (
            subprocess.check_output(["git", "show", f"{revision}:{path}"], cwd=projection.ROOT)
            for revision in (record["base_commit"], projection.BASE_COMMIT)
        )
        candidate = (projection.ROOT / path).read_bytes()
        self.assertEqual(projection.expected_current_sha256(path), projection.sha256(candidate))
        self.assertEqual(projection.project_before_jar_artwork_cleanup(path, candidate), before)
        self.assertEqual(projection.project_current_candidate(path, before, strict=True), historical)
        self.assertEqual(projection.project_current_candidate(path, candidate, strict=True), historical)
        cleanup_only = candidate.removesuffix(projection.COMPACT_JAR_APPLY)
        self.assertEqual(projection.sha256(cleanup_only), record["files"][path]["new_sha256"])
        self.assertEqual(projection.project_current_candidate(path, cleanup_only, strict=True), historical)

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

        with tempfile.TemporaryDirectory() as directory:
            tampered = Path(directory) / projection.COMPACT_JAR_SCRIPT.name
            tampered.write_bytes(projection.COMPACT_JAR_SCRIPT.read_bytes() + b"\n// Unreviewed compression edit\n")
            with patch.object(projection, "COMPACT_JAR_SCRIPT", tampered):
                with self.assertRaisesRegex(AssertionError, "Ordinary JAR compression script changed"):
                    projection.project_current_candidate(path, candidate, strict=True)
