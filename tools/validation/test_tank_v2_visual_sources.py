"""Static checks of the adapted mesh, not a rendered visual qualification."""
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MODELS = ROOT / "src/main/resources/assets/immersive_engineer_decor_controls_tool_reforged/models/block/industrial_tanks"


class TankVisualSources(unittest.TestCase):
    def test_original_details_and_materials_survive(self):
        for size in ("small", "large", "heavy"):
            with self.subTest(size=size):
                source = (MODELS / f"{size}_industrial_tank.obj").read_text()
                mesh = (MODELS / f"{size}_industrial_tank_v2.obj").read_text()
                for marker in (".PORT.TOP_CENTER.", ".PORT.BOTTOM_CENTER.", ".REDSTONE.",
                               ".SERVICE_HATCH.", ".detail.gauge_", ".wood.post."):
                    self.assertIn(marker, source)
                    self.assertIn(marker, mesh)
                self.assertIn("usemtl texture3", mesh)
                self.assertNotIn("# IEDCTR V2 shell", mesh)
                self.assertIn("g V2.steel.panel.", mesh)

    def test_structural_wood_is_recoated_as_steel(self):
        for size in ("small", "large", "heavy"):
            group, material = "", ""
            checked = set()
            for line in (MODELS / f"{size}_industrial_tank_v2.obj").read_text().splitlines():
                w = line.split()
                if not w:
                    continue
                if w[0] == "g":
                    group = w[1]
                elif w[0] == "usemtl":
                    material = w[1]
                elif w[0] == "f" and any(s in group for s in
                        (".wood.apron.", ".wood.lower.rail.", ".wood.diagonal.")):
                    self.assertEqual(material, "texture3")
                    checked.add(group)
            self.assertTrue(checked)

    def test_faces_reference_valid_uvs_and_relocated_manifold(self):
        for size in ("small", "large", "heavy"):
            mesh = (MODELS / f"{size}_industrial_tank_v2.obj").read_text()
            vertices, uv, normals = [], [], []
            group = ""
            bottom = []
            for line in mesh.splitlines():
                w = line.split()
                if not w:
                    continue
                if w[0] == "v":
                    vertices.append(tuple(map(float, w[1:4])))
                elif w[0] == "vt":
                    uv.append(w[1:3])
                elif w[0] == "vn":
                    normals.append(w[1:4])
                elif w[0] == "g":
                    group = w[1]
                elif w[0] == "f":
                    for ref in w[1:]:
                        v, t, n = map(int, ref.split("/"))
                        self.assertTrue(0 < v <= len(vertices) and 0 < t <= len(uv) and 0 < n <= len(normals))
                        if ".PORT.BOTTOM_CENTER." in group:
                            bottom.append(vertices[v-1][1])
            self.assertTrue(bottom)
            self.assertAlmostEqual(min(bottom), 0)
            self.assertAlmostEqual(max(bottom), 1)
