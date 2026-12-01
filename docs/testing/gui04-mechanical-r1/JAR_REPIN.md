# GUI04 R1 — renewed ordinary-JAR validation identity

The original GUI04 buttons and mechanical input feedback were integrated at
`7e53db8a776e9ff2cca1339d5509db9ee56ca874`, with source tree
`6d101d9243d61ef69adf7b6789ad3e6a684bc1d3`.

The new runtime necessarily changes the normal JAR. Smelter, Milking and TFC/Mooshroom's
qualification workflows still required the previous JAR digest
`cb8a3b76ca7e11698265f599df84606a84372c4bf39aad71cbe0808f18a52221`.
Both Smelter profiles and all five Milking profiles stopped at that identity
comparison before launching their native clients. Both TFC/Mooshroom profiles
in run `46180058799` also stopped before their native clients with
`FAIL: Normal candidate bytes differ`. These failures did not establish a
rendering or mechanics regression.

## Verified replacement

The normal JAR was recovered from the successful build portion of Smelter run
`46180058753`, artifact `15277206233`, at the exact GUI04 source above. The archive
digest was verified against GitHub's artifact metadata before inspection:
`835e8f9e086e323fa46cc6fa30e126f5137aff978a97a20f4ab099b78b577c67`.

The extracted JAR is `immersive_engineer_decor_controls_tool_reforged-1.1.67-reconstructed.jar`,
124081364 bytes, SHA-256
`b2807e55a95384821ae3da0e1cbdcd2388e8ef06d9daf53d7cba81ae6bc92667`.
Its bytes match the packaged-classpath report. All four R1 textures match the
source checkout, the original `04.png` remains unchanged, the new renderer and
animation classes are present, and no isolated test-harness classes are included.
`BUILD_ARTIFACT_VERIFICATION.json` records the checks and class/resource hashes.

## Bounded correction

The expected-JAR literal in the command and human-readable summary of each
Smelter and Milking workflow is renewed: four replacements in two files.
The same observed JAR also renews five TFC/Mooshroom literals: the workflow
summary, the Gradle packaging guard, the two native drivers' `EXPECTED_JAR`
constants and the corresponding test assertion. All identity comparisons remain
strict. There is no alternate compatibility build of the normal JAR.

The runtime, versions, classpath equality gates, client scenarios, timeouts and
protected Barrel workflow are unchanged by this follow-up. Separate reversible
history layers retain the previous bytes for historical qualification;
unknown edits remain rejected and previous records remain unchanged.

The receipt proves artifact identity and contents. The failed Smelter/Milking/TFC
runs are not relabeled as native successes. The workflows must run again with
the renewed pin; current CI results, tied to their own source revision, are the
authority for those executions. No installation, merge or release is performed.
