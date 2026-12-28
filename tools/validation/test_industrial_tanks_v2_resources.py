"""Check the actual checked-in V2 resources against the source generator."""
import json
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools/assets"))
import generate_industrial_tanks_v2 as gen


class TankV2Resources(unittest.TestCase):
    def test_checked_in_resources_match_generator(self):
        for name, data in gen.outputs().items():
            with self.subTest(resource=name):
                self.assertEqual((gen.RES / name).read_bytes(), data)

    def test_generated_shape_and_split_cover_same_cells(self):
        resources = gen.outputs()
        for size, (width, height, _) in gen.VARIANTS.items():
            base = f"{size}_industrial_tank_v2"
            shapes = json.loads(resources[f"{gen.ASSETS}/industrial_tanks/{base}_shapes.json"])
            split = json.loads(resources[f"{gen.ASSETS}/models/block/industrial_tanks/{base}_formed.json"])
            mid = width // 2
            self.assertEqual({(x-mid,y,z-mid) for x,y,z in (s["pos"] for s in shapes)},
                             {tuple(p) for p in split["split_parts"]})
            self.assertIn([mid,0,mid], [s["pos"] for s in shapes])
            self.assertNotIn([mid,1,mid], [s["pos"] for s in shapes])


if __name__ == "__main__":
    unittest.main()
