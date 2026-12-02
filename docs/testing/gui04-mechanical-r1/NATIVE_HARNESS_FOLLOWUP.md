# GUI04 R1 — native pointer preparation follow-up

## Observed execution

Factory Placer run `46180058857` executed source
`7e53db8a776e9ff2cca1339d5509db9ee56ca874`. Its build/JUnit/GameTest job passed.
The default 1280 × 720 English native profile passed its bounded smoke checks,
including the new mechanical classes and textures against the actual normal JAR
`b2807e55a95384821ae3da0e1cbdcd2388e8ef06d9daf53d7cba81ae6bc92667`.
This default profile does not exercise the three mechanical press sequences.

The seven complete interaction profiles failed. All seven logs were inspected
and report `Native Factory Placer timeout at MECHANICAL_PRESS`.
The inspected French proof reaches all 54 pickup/return routes and the six row
selection actions, confirmed by the server. Its last image is
`mechanical-redstone-rest`, with observed stages `[0, 0, 0]`. It never reaches the
first held-button capture. A failure before pressing cannot qualify the button
depression or release rendering.

Actual focus and pointer coordinates were not recorded at the failed wait.
The underlying OS event cause is therefore UNKNOWN. The existing test path used
`glfwSetCursorPos` and repeated a focus request while waiting; the follow-up
uses the already established XTest pointer path of the same isolated harness.

## Bounded correction and acceptance

Only the opt-in native validation source set changes. Its X11 initialization
must retain the exact nonce-owned Xvfb marker check, run before the first
mechanical pointer movement, and be idempotent for later tooltip/Shift tests.
The harness must observe actual focus and pointer arrival before sending the
screen event. It must retain the S3 held-state check, independent S0 checks for
the other buttons, native PNG oracle, outside-release case, 400 ms settling
interval and server confirmations. The rendered state is never forced.

On a failed pointer wait, record the target and observed coordinates, active
window/focus state and control. These diagnostics do not replace acceptance.
No timeout is extended, no assertion is removed and no production GUI, action,
texture or normal-JAR byte is changed by this harness follow-up.

The previous failed execution remains failed. Acceptance requires a new CI
execution tied to the exact follow-up commit and its unchanged normal-JAR hash.
Agent review and machine checks are separate from owner visual acceptance.
