#!/usr/bin/env python3
"""Generate assembly templates, split offsets and group hulls from the checked-in V36 OBJ files."""
import argparse
import gzip
import json
import math
from pathlib import Path
import struct

ROOT = Path(__file__).resolve().parents[2] / "src/main/resources"
MOD = "immersive_engineer_decor_controls_tool_reforged"
ASSETS = ROOT / "assets" / MOD
DATA = ROOT / "data" / MOD
VARIANTS = {"small": (1, 5), "large": (1, 7), "heavy": (2, 8)}
EPSILON = 1e-5


def clip(points, axis, limit, sign):
    result = []
    for a, b in zip(points, points[1:] + points[:1]):
        da = sign * (a[axis] - limit)
        db = sign * (b[axis] - limit)
        if da >= 0:
            result.append(a)
        if (da >= 0) != (db >= 0):
            t = da / (da - db)
            result.append(tuple(x + t * (y - x) for x, y in zip(a, b)))
    return result


def area(points):
    # Newell's formula works for both triangles and the tessellated OBJ quads.
    with_next = list(zip(points, points[1:] + points[:1]))
    return math.sqrt(sum(sum((a[i] - b[i]) * (a[j] + b[j])
                            for a, b in with_next)**2
                         for i, j in ((1, 2), (2, 0), (0, 1)))) / 2


def model_cells(path, radius, height):
    vertices = [None]
    groups = {}
    rows = {}
    bounds = ((-radius, radius), (0, height - 1), (-radius, radius))
    for line in path.read_text().splitlines():
        words = line.split()
        if not words:
            continue
        marker, *values = words
        if marker == "v":
            coords = tuple(float(x) for x in values[:3])
            coords = tuple(round(x) if abs(x - round(x)) < EPSILON else x for x in coords)
            vertices.append(coords)
        elif marker == "g":
            group = values[0]
        elif marker == "f":
            polygon = [vertices[int(index.split("/")[0])] for index in values]
            groups.setdefault(group, []).extend(polygon)
            ranges = []
            for axis, (minimum, maximum) in enumerate(bounds):
                coords = [point[axis] for point in polygon]
                low, high = min(coords), max(coords)
                first = max(minimum, min(maximum, math.floor(low)))
                last = max(first, min(maximum, math.ceil(high) - 1))
                ranges.append(range(first, last + 1))
            for x in ranges[0]:
                for y in ranges[1]:
                    for z in ranges[2]:
                        cell = (x, y, z)
                        clipped = polygon
                        for axis, edge in enumerate(cell):
                            clipped = clip(clip(clipped, axis, edge, 1), axis, edge + 1, -1)
                        if len(clipped) >= 3 and area(clipped) > EPSILON:
                            rows.setdefault(cell, set()).add(group)

    boxes = {}
    group_bounds = {g: (tuple(map(min, zip(*points))), tuple(map(max, zip(*points))))
                    for g, points in groups.items()}
    for cell, names in rows.items():
        hulls = set()
        for group in names:
            minimum, maximum = group_bounds[group]
            low = tuple(max(0, round(a - c, 5)) for a, c in zip(minimum, cell))
            high = tuple(min(1, round(a - c, 5)) for a, c in zip(maximum, cell))
            if all(b > a for a, b in zip(low, high)):
                hulls.add(low + high)
        if not hulls:
            # A polygon exactly on a voxel boundary can be assigned to the
            # neighboring cell even though its supporting group is inside.
            # IE's clumping keeps the boundary with the adjacent formed part.
            continue
        # Eliminate hulls entirely contained by another group.
        boxes[cell] = sorted(h for h in hulls if not any(
            h != other and all(a >= b for a, b in zip(h[:3], other[:3]))
            and all(a <= b for a, b in zip(h[3:], other[3:])) for other in hulls))
    return dict(sorted(boxes.items(), key=lambda entry: (entry[0] != (0, 1, 0), entry[0])))


def integer(value):
    return struct.pack(">i", value)


def string(value):
    data = value.encode("utf-8")
    return struct.pack(">H", len(data)) + data


def tag(kind, key, payload):
    return bytes([kind]) + string(key) + payload


def nbt_list(kind, key, elements):
    return tag(9, key, bytes([kind]) + integer(len(elements)) + b"".join(elements))


def template(positions, radius, height):
    width = 2 * radius + 1
    blocks = [nbt_list(3, "pos", [integer(x) for x in pos]) + tag(3, "state", integer(0)) + b"\x00"
              for pos in positions]
    palette = tag(8, "Name", string("immersiveengineering:sheetmetal_steel")) + b"\x00"
    payload = (tag(3, "DataVersion", integer(3955))
               + nbt_list(3, "size", [integer(n) for n in (width, height, width)])
               + nbt_list(10, "palette", [palette])
               + nbt_list(10, "blocks", blocks)
               + nbt_list(10, "entities", []) + b"\x00")
    return gzip.compress(tag(10, "", payload), mtime=0)


def json_bytes(data):
    return (json.dumps(data, ensure_ascii=False, indent=2) + "\n").encode()


def generate(check):
    def write(path, value):
        if check:
            if path.read_bytes() != value:
                raise ValueError(f"Generated resource changed: {path}")
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(value)

    for name, (radius, height) in VARIANTS.items():
        tank_id = f"{name}_industrial_tank"
        model_dir = ASSETS / "models/block/industrial_tanks"
        cells = model_cells(model_dir / f"{tank_id}.obj", radius, height)
        assert (0, 1, 0) in cells and (0, 0, 0) not in cells
        assert (0, height - 1, 0) in cells and (radius, 2, 0) in cells
        assert (0, 2, radius) in cells
        positions = [(x + radius, y, z + radius) for x, y, z in cells]
        write(DATA / "structure/multiblocks" / f"{tank_id}.nbt", template(positions, radius, height))
        write(ASSETS / "industrial_tanks" / f"{tank_id}_shapes.json",
              ("[\n" + ",\n".join("  " + json.dumps({"pos": p, "boxes": cells[c]})
                                    for p, c in zip(positions, cells)) + "\n]\n").encode())

        # IE split offsets are relative to the master in the lower manifold.
        inner = json.loads((model_dir / f"{tank_id}.json").read_bytes())
        inner["transform"] = {"translation": [0, -1, 0]}
        write(model_dir / f"{tank_id}_formed.json", json_bytes({
            "loader": "immersiveengineering:basic_split",
            "dynamic": False,
            "inner_model": inner,
            "split_parts": [(x, y - 1, z) for x, y, z in cells],
        }))
        model = f"{MOD}:block/industrial_tanks/{tank_id}_formed"
        write(ASSETS / "blockstates" / f"{tank_id}.json", json_bytes({
            "variants": {
                f"facing={facing}": {"model": model, **({"y": j * 90} if j else {})}
                for j, facing in enumerate(("north", "east", "south", "west"))
            },
        }))
        write(ASSETS / "models/item" / f"{tank_id}.json", json_bytes({
            "parent": f"{MOD}:block/industrial_tanks/{tank_id}",
        }))
        write(DATA / "loot_table/blocks" / f"{tank_id}.json", json_bytes({
            "type": "minecraft:block",
            "pools": [{"rolls": 1, "conditions": [{"condition": "minecraft:survives_explosion"}],
                       "entries": [{"type": "immersiveengineering:multiblock"}]}],
        }))
        print(f"{tank_id}: {len(cells)} Steel Sheetmetal, {2 * radius + 1}x{height}x{2 * radius + 1}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true", help="Check existing outputs without writing")
    generate(parser.parse_args().check)
