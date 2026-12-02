# GUI04 R1 — capture after the pointer has actually left

## Native evidence at 12770e4c

Factory Placer run `46181754724` executed source
`12770e4c878e89efb5cf48d5be85fa595a469dc7`, using the unchanged normal JAR
`b2807e55a95384821ae3da0e1cbdcd2388e8ef06d9daf53d7cba81ae6bc92667`.
Compilation, JUnit, all 845 required GameTests and the 80 Python qualification
tests passed. Five native profiles passed: the default profile, English
1920 × 1080 scale 2, and English, French and French-Canadian
1920 × 1080 scale 3. The run's overall conclusion remains FAILURE because
the three scale-1 interaction profiles failed their screenshot checks.

The new XTest preparation passed the former `MECHANICAL_PRESS` blockage.
However, the French 1280 × 260, English 1280 × 720 and English 1920 × 1080
scale-1 profiles reported a pixel mismatch while checking Redstone at rest.
Their native action fixture completed; the pixel oracle correctly rejected
the screenshot evidence. A fixture completion marker alone is not a passing
visual qualification.

The French archive is artifact `15277599188`, SHA-256
`b2b4a792f89eef2100a6fc10c966b85e6a4dc274a39ca63662382e0ae7d42727`.
It contains all nine mechanical captures and the expected recorded stages.
The three held captures have zero mismatches against the existing strict
button oracle; their changed-pixel counts are 130 for Redstone, 130 for Cycle
and 86 for Manual. No alternate texture or tolerance was used.

The rejected pixel `(703, 96)` in `mechanical-redstone-released.png` is
RGBA `(16, 1, 16, 255)`: the visible background of the native Redstone tooltip.
The corresponding source texel `(100, 2)` is `(19, 17, 17, 253)` and appears
correctly in the clean rest and held captures. The released Redstone image
and the following Cycle rest image both retain this tooltip. Equivalent
contamination occurs after releasing Cycle and Manual. The three original
button faces and their depression frames are not the cause of this mismatch.

## Missing synchronization

The first follow-up sent one native parking motion and waited 400 ms. It did
not require the pointer to arrive at the parking point or require a subsequent
rendered frame there. In particular, the shared native motion helper can request
focus and return before moving the pointer. The existing selection qualification
already retries motion until the pointer is observed; in the same French proof,
it reaches `(1278, 258)` outside the GUI for all 18 selection captures.

The next correction is confined to the isolated native harness. Released-state
captures must retain the 400 ms interval and additionally require actual focus,
arrival at the parking coordinates, and at least two rendered frames of the
same screen with the rendered pointer outside the canvas and no tooltip.
Native motion is retried until that observable condition is met. The fixture
does not hide tooltips, force animation states or modify production rendering.

The pixel oracle, allowed source neighborhood, alpha checks, nine-frame matrix,
server acknowledgements, timeouts, runtime resources and JAR identity remain
unchanged. A separate exact reversible history layer records only the harness
delta from `12770e4c`; earlier records remain immutable.

The failed runs remain failed. The fresh follow-up commit must pass the complete
native matrix before those profiles can be reported as qualified. Owner visual
acceptance and full accessibility review remain separate decisions.
