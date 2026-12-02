"""Fail-closed checks for PR179's exact merge parents and resolved paths."""
from pathlib import Path
import subprocess
import unittest

from pr179_merge_resolution import (
    MERGE_RESOLUTION_RECORD,
    MAIN_COMMIT,
    PR_COMMIT,
    assert_merge_resolution,
    is_latest_main_snapshot,
    is_merge_result,
    project_latest_main,
    project_pr179_branch,
)


ROOT = Path(__file__).resolve().parents[2]


class PR179MergeResolutionTests(unittest.TestCase):
    def test_pinned_merge_and_all_resolved_files(self):
        assert_merge_resolution(ROOT)
        self.assertGreater(len(MERGE_RESOLUTION_RECORD['files']), 0)

    def test_both_parent_projections_are_exact(self):
        for path in MERGE_RESOLUTION_RECORD['files']:
            with self.subTest(path=path):
                merged = (ROOT / path).read_bytes()
                branch = project_pr179_branch(path, merged)
                main = project_latest_main(path, merged)
                self.assertIsNotNone(branch)
                self.assertIsNotNone(main)
                self.assertEqual(branch, subprocess.check_output(['git', 'show', f'{PR_COMMIT}:{path}'], cwd=ROOT))
                self.assertEqual(main, subprocess.check_output(['git', 'show', f'{MAIN_COMMIT}:{path}'], cwd=ROOT))

    def test_unchanged_latest_main_file_requires_exact_parent_bytes(self):
        path = 'src/main/java/com/oblixorprime/engineersdecorreforged/client/BarrelReferenceScreen.java'
        base = subprocess.check_output(['git', 'show', f'{MAIN_COMMIT}:{path}'], cwd=ROOT)
        self.assertTrue(is_latest_main_snapshot(path, base))
        self.assertFalse(is_latest_main_snapshot(path, base + b' '))

    def test_breaker_probe_overlay_rejects_unrecorded_mutations(self):
        path = 'tools/validation/fixtures/block_breaker/BreakerTextProbe.java.in'
        current = (ROOT / path).read_bytes()
        self.assertTrue(is_merge_result(path, current))
        self.assertFalse(is_merge_result(path, current + b' '))


if __name__ == '__main__':
    unittest.main()
