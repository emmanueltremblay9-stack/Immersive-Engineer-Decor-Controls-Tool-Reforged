#!/usr/bin/env python3
"""Generate V2 resources without overwriting V36 assets."""
import argparse
import gzip
import json
from pathlib import Path

from generate_industrial_tanks import integer, string, tag, nbt_list, json_bytes
from industrial_tank_layout_v2 import VARIANTS, STEEL, FENCE, layout

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "src/main/resources"
MOD = "immersive_engineer_decor_controls_tool_reforged"
ASSETS = f"assets/{MOD}"
DATA = f"data/{MOD}"


def template(blocks, width, height):
    palette = [tag(8, "Name", string(name)) + b"\x00" for name in (STEEL, FENCE)]
    master = (width // 2, 0, width // 2)
    ordered = sorted(blocks.items(), key=lambda entry: entry[0] != master)
    entries = [
        nbt_list(3, "pos", [integer(n) for n in pos])
        + tag(3, "state", integer(0 if material == STEEL else 1)) + b"\x00"
        for pos, material in ordered
    ]
    payload = (tag(3, "DataVersion", integer(3955))
               + nbt_list(3, "size", [integer(n) for n in (width, height, width)])
               + nbt_list(10, "palette", palette) + nbt_list(10, "blocks", entries)
               + nbt_list(10, "entities", []) + b"\x00")
    return gzip.compress(tag(10, "", payload), mtime=0)


def obj(blocks, mid):
    lines = ["# IEDCTR V2 shell", "mtllib industrial_tanks.mtl", "s off"]
    shapes = []
    index = 1
    for (x, y, z), material in blocks.items():
        # OBJ coordinates are in blocks, relative to the master center column.
        a, b = (x - mid, z - mid)
        lo, hi = ((0.375, 0, 0.375), (0.625, 1, 0.625)) if material == FENCE else ((0, 0, 0), (1, 1, 1))
        x0, y0, z0 = a + lo[0], y + lo[1], b + lo[2]
        x1, y1, z1 = a + hi[0], y + hi[1], b + hi[2]
        lines += [f"g cell_{x}_{y}_{z}", "usemtl " + ("texture0" if material == FENCE else "texture3")]
        vertices = [(x0,y0,z0),(x1,y0,z0),(x1,y1,z0),(x0,y1,z0),
                    (x0,y0,z1),(x1,y0,z1),(x1,y1,z1),(x0,y1,z1)]
        lines += [f"v {vx} {vy} {vz}" for vx, vy, vz in vertices]
        lines += ["vt 0 0", "vt 1 0", "vt 1 1", "vt 0 1"] if index == 1 else []
        for face in ((0,3,2,1),(4,5,6,7),(0,4,7,3),(1,2,6,5),(0,1,5,4),(3,7,6,2)):
            lines.append("f " + " ".join(f"{index + v}/{uv + 1}" for uv, v in enumerate(face)))
        index += 8
        shapes.append({"pos": [x,y,z], "boxes": [list(lo + hi)]})
    return ("\n".join(lines) + "\n").encode(), shapes


def outputs():
    result = {}
    def put(path, data):
        result[path] = data if isinstance(data, bytes) else json_bytes(data)
    for name, (width, height, _) in VARIANTS.items():
        base = f"{name}_industrial_tank"
        formed = base + "_v2"
        blocks = layout(width, height)
        mid = width // 2
        put(f"{DATA}/structure/multiblocks/{formed}.nbt", template(blocks, width, height))
        mesh, shapes = obj(blocks, mid)
        model_dir = f"{ASSETS}/models/block/industrial_tanks"
        put(f"{model_dir}/{formed}.obj", mesh)
        put(f"{ASSETS}/industrial_tanks/{formed}_shapes.json", shapes)
        textures = {f"texture{i}": f"{MOD}:block/industrial_tanks/{tex}" for i, tex in
                    ((0, "treated_wood_fittings"), (1, "fluid_port"), (2, "redstone_port"), (3, "industrial_steel"), (4, "gauge_fittings"))}
        textures["particle"] = textures["texture3"]
        inner = {"loader": "neoforge:obj", "model": f"{MOD}:models/block/industrial_tanks/{formed}.obj",
                 "automatic_culling": False, "shade_quads": True, "flip_v": True,
                 "emissive_ambient": False, "ambientocclusion": False,
                 "render_type": "minecraft:solid", "textures": textures}
        put(f"{model_dir}/{formed}.json", inner)
        put(f"{model_dir}/{formed}_formed.json", {
            "loader": "immersiveengineering:basic_split", "dynamic": False, "inner_model": inner,
            "split_parts": [[x-mid,y,z-mid] for x,y,z in blocks]})
        model = f"{MOD}:block/industrial_tanks/{formed}_formed"
        put(f"{ASSETS}/blockstates/{formed}.json", {"variants": {
            f"facing={facing}": {"model": model, **({"y": i*90} if i else {})}
            for i, facing in enumerate(("north","east","south","west"))}})
        put(f"{ASSETS}/models/item/{formed}.json", {"parent": f"{MOD}:block/industrial_tanks/{formed}"})
        put(f"{DATA}/loot_table/blocks/{formed}.json", {
            "type": "minecraft:block", "pools": [{"rolls": 1, "conditions": [{"condition": "minecraft:survives_explosion"}],
            "entries": [{"type": "immersiveengineering:multiblock"}]}]})
    return result


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    for name, data in outputs().items():
        path = RES / name
        if args.check:
            if not path.exists() or path.read_bytes() != data:
                raise SystemExit(f"Generated resource mismatch: {name}")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)
