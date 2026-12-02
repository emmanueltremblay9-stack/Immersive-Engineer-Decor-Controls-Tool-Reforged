# GUI04 R1 — one native pointer path

## Observation at 2d6399df

Factory Placer run `46183732168` executed source
`2d6399dfa46b94d5503006423af10d6f70abd569` with the unchanged normal JAR
`b2807e55a95384821ae3da0e1cbdcd2388e8ef06d9daf53d7cba81ae6bc92667`.
The capture barrier correctly rejected the three scale-1 profiles before
creating a released-state image: their rendered pointer had not left the
button, and a native tooltip was still visible. The scale-2 and scale-3
profiles did pass the same barrier and unchanged pixel oracle.

The scale-1 timeout receipts show a focused window, initialized XTest and
GLFW reporting the requested parking coordinates. Minecraft's MouseHandler
and ScreenEvent.Render.Post retain the previous button coordinates:

| Profile | GLFW pointer | Minecraft/rendered pointer |
| --- | --- | --- |
| French 1280 × 260, scale 1 | (1278, 258) | (695, 106) |
| English 1280 × 720, scale 1 | (1278, 718) | (711, 329) |
| English 1920 × 1080, scale 1 | (1918, 1078) | (1031, 509) |

Thus the failed parking is a callback-delivery problem. It is not evidence
of an incorrect button texture or an insufficient animation delay.

## Primary-source diagnosis

The harness still used `glfwSetCursorPos` for its initial parking before
XTest was initialized. Subsequent parking used XTest. In the official GLFW
X11 implementation, a GLFW warp records `warpCursorPosX/Y`. MotionNotify
at that exact position does not dispatch `_glfwInputCursorPos`; the marker
is retained. In normal cursor mode, `glfwGetCursorPos` reads the platform
position directly, so it can differ from the application's last callback.

Verified immutable sources:

- [GLFW 3.3.8 X11 implementation, commit 7482de6071d21db77a7236155da44c172a7f6c9e](https://github.com/glfw/glfw/blob/7482de6071d21db77a7236155da44c172a7f6c9e/src/x11_window.c)
- [GLFW 3.3.9 X11 implementation, commit e2c92645460f680fd272fd2eed591efb2be7dc31](https://github.com/glfw/glfw/blob/e2c92645460f680fd272fd2eed591efb2be7dc31/src/x11_window.c)
- [GLFW 3.3.8 cursor query](https://github.com/glfw/glfw/blob/7482de6071d21db77a7236155da44c172a7f6c9e/src/input.c)

The original warp used physical `(W−2, H−2)`. The XTest parking for these
profiles maps GUI coordinates to `(W−2×scale, H−2×scale)`. At scale 1 these
positions coincide; at scales 2 and 3 they differ. This source-backed
diagnosis explains the observed profile split. The old proof records
LWJGL 3.3.3+5 but not its exact loaded GLFW version; that binary version
remains UNKNOWN in the old evidence. The new harness records the actual
`glfwGetVersionString()` in its result and timeout diagnostics.

## Bounded correction and acceptance

Initialize native input before the first parking operation and use XTest
for every parking operation. Remove the remaining GLFW warp. The NORMAL
stage also waits for Minecraft's observed pointer to reach the parking
point, retrying the native motion when needed.

Keep the released-state barrier: at least 400 ms, actual focus and parking,
and at least two rendered frames from the same screen with the rendered
pointer outside the canvas and no tooltip. Keep every timeout, source
pixel check, alpha check, nine-frame matrix and server acknowledgement.
No production source, texture, workflow, JAR identity or oracle changes.

The exact append-only history layer is
`prism_210_gui04_native_pointer_projection.json`. It reverses only this
harness delta from SHA-256
`c8cd7059ef5efaec9d541e463ccfcff8881e9c84ee80d31d0ba8991695a5ae68`
to `bfacaad54f24c4a106c397465e22f2166bc66ae1e2381f389a4569c235cc2d40`.
All older records remain unchanged. The 60 projection tests and
`git diff --check` passed before submission. Compilation and native
qualification of this follow-up are NOT_PERFORMED at this document's
creation; the next commit's actual CI results provide that evidence.

Earlier failed runs retain their failure status. Owner visual acceptance,
full accessibility review, merge, release and installation remain separate.
