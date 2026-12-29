"""Industrial tank V2 formation contract. Coordinates are template-local."""
VARIANTS = {"small": (3, 5, 1_024_000), "large": (3, 7, 2_048_000), "heavy": (5, 8, 8_192_000)}
STEEL = "immersiveengineering:sheetmetal_steel"
FENCE = "immersiveengineering:treated_fence"


def layout(width, height):
    if width < 3 or width % 2 != 1 or height < 3:
        raise ValueError("Expected odd width >= 3 and height >= 3")
    last = width - 1
    blocks = {}
    for x in range(width):
        for z in range(width):
            if x in (0, last) and z in (0, last):
                blocks[x, 0, z] = FENCE
            elif x == z == width // 2:
                blocks[x, 0, z] = STEEL
            for y in range(1, height):
                if x in (0, last) or z in (0, last) or y == height - 1:
                    blocks[x, y, z] = STEEL
    return dict(sorted(blocks.items(), key=lambda entry: (entry[0][1], entry[0][0], entry[0][2])))


def rotate(position, width, turns):
    x, y, z = position
    for _ in range(turns % 4):
        x, z = width - 1 - z, x
    return x, y, z
