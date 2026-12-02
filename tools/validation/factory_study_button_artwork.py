"""Derive the three pressed frames for each original Factory Study button."""
import argparse
import math
from pathlib import Path

from PIL import Image


ASSETS = (Path(__file__).resolve().parents[2] / "src/main/resources/assets"
          / "immersive_engineer_decor_controls_tool_reforged/textures/gui/gui11_v5c")
TILE_WIDTH, TILE_HEIGHT, TRAVEL_FRAMES = 84, 76, 3

# Source pixel coordinates in MANUAL, REDSTONE, TRIGGER order.
# Each row gives the tile's left edge and the moving face's centre and radii.
PANELS = {
    "01": (460, ((739, 781, 500, 30, 29), (880, 922, 499, 38, 22), (1016, 1058, 500, 38, 23))),
    "02": (488, ((701, 743, 525, 33, 32), (932, 974, 524, 36, 23), (1039, 1081, 525, 36, 24))),
}


def press_frame(original, center, radii, circular, depth):
    """Move and shade the face inside its socket, retaining the mount and alpha."""
    x, y = center
    radius_x, radius_y = radii
    scale_x, scale_y = 1 - 0.04 * depth, 1 - 0.10 * depth
    travel = 5 * depth
    moved = original.transform(
        original.size, Image.Transform.AFFINE,
        (1 / scale_x, 0, x - x / scale_x, 0, 1 / scale_y, y - (y + travel) / scale_y),
        resample=Image.Resampling.BICUBIC,
    )
    frame = original.copy()
    for row in range(TILE_HEIGHT):
        for col in range(TILE_WIDTH):
            u, v = (col + 0.5 - x) / radius_x, (row + 0.5 - y) / radius_y
            distance = math.hypot(u, v) if circular else max(abs(u), abs(v))
            if distance >= 1:
                continue
            blend = min(1, (1 - distance) * (5 if circular else 7))
            shade = (0.20 + 0.13 * max(0, -v)) * depth
            rgba = original.getpixel((col, row))
            rgb = moved.getpixel((col, row))[:3]
            frame.putpixel((col, row), tuple(
                round(before + blend * (after * (1 - shade) - before))
                for before, after in zip(rgba[:3], rgb)
            ) + (rgba[3],))
    return frame


def button_atlas(source, top, buttons):
    atlas = Image.new("RGBA", (TILE_WIDTH * TRAVEL_FRAMES, TILE_HEIGHT * len(buttons)))
    for index, (left, x, y, rx, ry) in enumerate(buttons):
        original = source.crop((left, top, left + TILE_WIDTH, top + TILE_HEIGHT))
        for stage in range(TRAVEL_FRAMES):
            frame = press_frame(original, (x - left, y - top), (rx, ry), index == 0,
                                (stage + 1) / TRAVEL_FRAMES)
            atlas.paste(frame, (stage * TILE_WIDTH, index * TILE_HEIGHT))
    return atlas


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Compare atlas pixels without rewriting files")
    args = parser.parse_args()
    for panel, (top, buttons) in PANELS.items():
        with Image.open(ASSETS / f"{panel}.png") as source:
            atlas = button_atlas(source.convert("RGBA"), top, buttons)
        path = ASSETS / f"{panel}_button_press.png"
        if args.check:
            with Image.open(path) as actual:
                if actual.mode != "RGBA" or actual.size != atlas.size or actual.tobytes() != atlas.tobytes():
                    raise SystemExit(f"{path.name}: does not match original faceplate and cap masks")
            print(f"{path.name}: all three control rows match")
        else:
            atlas.save(path, optimize=True)


if __name__ == "__main__":
    main()
