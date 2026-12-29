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

## Visual adaptation

V2 derives its mesh from the corresponding V36 OBJ. The bottom manifold
moves down one block, wooden posts are cut at the base and their end caps
are repositioned. Original material assignments, face UVs and normals are
retained, with interpolated UVs at post cuts. Aprons, lower rails and diagonal
supports are recoated with the existing steel material; only the feet retain wood. Steel panels fill newly occupied
cells without source geometry. The split excludes cells outside the V2
construction pattern. Legacy OBJ, textures and V36 split resources are unchanged.

This is a static adaptation. The split can crop vessel details at the new
shell boundary. Inspect Heavy first in game for gauge continuity, roof and
manifold seams, exposed steel panels and fence contact. If seams or texture
stretching remain, hand the V36 OBJ and V2 generated OBJ to the 3D artist
for local UV and panel adjustments. No native visual approval is claimed.

### Static visual evidence

| Size | V36 OBJ Git blob | V2 OBJ SHA-256 | New steel panels |
| --- | --- | --- | --- |
| Small | 15607218428d42ed535250d914ddfa88fe903770 | d38af19a5a0303faf0b0df1e4692f5ba36af4315b9f551df0307406835499199 | 4 |
| Large | 371d55e762ab11fbf52e45e865668b8655ae9153 | 77325aaa24f56dc475bb78a425e401e4aaf29744874aa9ea75fcd86c4ce08a31 | 4 |
| Heavy | 4190a76d4066f2f5b02e5b4170f914bb58d623fd | 4966f25fe928ffeab2d362a087f6efec7c023b21c68cee9d75f3b781e128ee0a | 8 |

A local polygon/occupied-cell intersection check found no wholly excluded
original group after adaptation. The top and bottom ports, redstone face,
service hatch and gauge groups intersect the split throughout their adapted
surface. Two lower-rail groups are partly clipped in each size. Heavy also
clips the sloped underbelly group. This check cannot establish rendered
seams, lighting, texture appearance or actual in-game collision. Heavy needs
first visual review, especially the underbelly and new y1 steel panels.
