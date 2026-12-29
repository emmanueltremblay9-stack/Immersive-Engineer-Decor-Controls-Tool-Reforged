"""Static contract for the legacy Barrel artifact handoff across rerun attempts."""
from pathlib import Path
import unittest


WORKFLOW = Path(__file__).resolve().parents[2] / ".github/workflows/barrel-packaged-native.yml"


def validate_contract(workflow):
    producer, consumer = workflow.split("\n  native-packaged-default:\n", 1)
    assert "artifact_id: ${{ steps.upload.outputs.artifact-id }}" in producer
    assert "jar_sha256: ${{ steps.build.outputs.jar_sha256 }}" in producer
    assert "id: build" in producer and "id: upload" in producer
    assert "output.write('jar_sha256='+digest+" in producer
    assert "needs: ordinary-artifact" in consumer
    gate, download = consumer.split("      - name: Download the shared ordinary artifact", 1)
    download, verify = download.split("      - name: Verify shared artifact source and bytes", 1)
    assert "ARTIFACT_ID: ${{ needs.ordinary-artifact.outputs.artifact_id }}" in gate
    assert "JAR_SHA256: ${{ needs.ordinary-artifact.outputs.jar_sha256 }}" in gate
    assert '[[ "$ARTIFACT_ID" =~ ^[1-9][0-9]*$ ]]' in gate
    assert '[[ "$JAR_SHA256" =~ ^[a-f0-9]{64}$ ]]' in gate
    assert "artifact-ids: ${{ needs.ordinary-artifact.outputs.artifact_id }}" in download
    assert "digest-mismatch: error" in download
    assert "\n          name:" not in download and "pattern:" not in download
    assert "EXPECTED_JAR_SHA256: ${{ needs.ordinary-artifact.outputs.jar_sha256 }}" in verify
    assert "identity['source_sha'] == source" in verify
    assert "identity['sha256'] == digest == os.environ['EXPECTED_JAR_SHA256']" in verify
    assert "digest+'  normal.jar\\n'" in verify
    for name in ("barrel-production-build-results-", "barrel-packaged-${{ matrix.fluid }}-"):
        line = next((line for line in workflow.splitlines() if "name: " + name in line), "")
        assert "${{ github.run_id }}-${{ github.run_attempt }}" in line
    assert "overwrite: true" not in workflow


class BarrelPackagedWorkflowContract(unittest.TestCase):
    def test_handoff(self):
        validate_contract(WORKFLOW.read_text(encoding="utf-8"))

    def test_reject_attempt_based_download_and_missing_hash(self):
        workflow = WORKFLOW.read_text(encoding="utf-8")
        for before, after in (
            ("artifact-ids: ${{ needs.ordinary-artifact.outputs.artifact_id }}",
             "name: barrel-production-jar-${{ github.run_id }}-${{ github.run_attempt }}"),
            ("digest == os.environ['EXPECTED_JAR_SHA256']", "digest"),
            ("barrel-production-build-results-${{ github.run_id }}-${{ github.run_attempt }}",
             "barrel-production-build-results"),
        ):
            with self.subTest(before=before):
                self.assertIn(before, workflow)
                with self.assertRaises(AssertionError):
                    validate_contract(workflow.replace(before, after, 1))


if __name__ == "__main__":
    unittest.main()
