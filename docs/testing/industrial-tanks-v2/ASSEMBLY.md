# Industrial tanks V2

Form with four IE Treated Fences at the bottom corners and IE Steel
Sheetmetal for the central bottom block, one-block-thick walls and roof.
Leave all remaining cells inside the bounding box empty. Hammer the middle
of the rear wall on layer 3. The click determines orientation.

| Size | Dimensions | Steel Sheetmetal | Treated Fence | Capacity |
| --- | --- | --- | --- | --- |
| Small | 3 × 5 × 3 | 34 | 4 | 1,024,000 mB |
| Large | 3 × 7 × 3 | 50 | 4 | 2,048,000 mB |
| Heavy | 5 × 8 × 5 | 122 | 4 | 8,192,000 mB |

The bottom center is the manifold. Its down and four horizontal faces
provide fluid access. Keep the block below free for plumbing. The roof
center provides an upward fluid connection. The redstone control is on
the right wall, layer 3. The hammer target is on the rear wall, layer 3.

Existing V36 formed blocks retain their registration, fluid and original
template. They cannot be formed again with the hammer. No fluid is
automatically transferred. V2 records original block states for restoration
on disassembly. Keep the V36 resources and registrations in future releases.

Run `python tools/assets/generate_industrial_tanks_v2.py --check` and
`python -m unittest discover -s tools/validation -p test_industrial_tanks_v2_resources.py`
for resource checks. The native IndustrialTankGameTests cover formation,
ports, redstone, save/reload and pump intake. Validate V36 world migration
and exact block-state restoration on the separate approved bench before release.
