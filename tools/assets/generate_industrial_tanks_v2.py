#!/usr/bin/env python3
"""Generate V2 resources without overwriting V36 assets."""
import argparse
import gzip
import json
from pathlib import Path

from generate_industrial_tanks import integer, string, tag, nbt_list, json_bytes
from industrial_tank_layout_v2 import VARIANTS, STEEL, FENCE, layout
from industrial_tank_visual_v2 import adapt_visual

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
    compressed = gzip.compress(tag(10, "", payload), mtime=0)
    # Preserve the tracked gzip header across Python/zlib versions.
    return compressed[:9] + b"\x03" + compressed[10:]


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
        source = RES / ASSETS / 'models/block/industrial_tanks' / f'{base}.obj'
        mesh, shapes = adapt_visual(source, blocks, mid, height)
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
