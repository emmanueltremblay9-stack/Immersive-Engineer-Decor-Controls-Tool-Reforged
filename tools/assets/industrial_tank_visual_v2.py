"""Adapt V36 artwork to the V2 split layout without replacing legacy assets.

Only the bottom manifold and wooden post tops move. Existing face UVs,
normals and material assignments are retained. New exposed cells receive
steel panels. The split loader clips the mesh to the V2 occupied cells.
"""
from generate_industrial_tanks import model_cells


class TextMesh:
    def __init__(self, text):
        self.text = text

    def read_text(self):
        return self.text


def clip_post(face):
    # Each corner carries position and UV. Interpolate UV at the cut.
    out = []
    for a, b in zip(face, face[1:] + face[:1]):
        ay, by = a[0][1], b[0][1]
        if ay <= 1:
            out.append(a)
        if (ay <= 1) != (by <= 1):
            t = (1 - ay) / (by - ay)
            out.append(tuple(tuple(x + t * (y-x) for x, y in zip(u, v))
                             for u, v in zip(a, b)))
    return out


def steel_support(group):
    return any(part in group for part in (".wood.apron.", ".wood.lower.rail.", ".wood.diagonal."))


def adapt_visual(path, blocks, radius, height):
    source = path.read_text()
    vertices, uvs, normals = [None], [None], [None]
    groups, group = {}, ""
    lines = source.splitlines()
    for line in lines:
        w = line.split()
        if not w:
            continue
        if w[0] == "v":
            vertices.append(tuple(map(float, w[1:4])))
        elif w[0] == "vt":
            uvs.append(tuple(map(float, w[1:3])))
        elif w[0] == "vn":
            normals.append(tuple(map(float, w[1:4])))
        elif w[0] == "g":
            group = w[1]
        elif w[0] == "f" and ".wood.top_endgrain." in group:
            ys = [vertices[int(c.split("/")[0])][1] for c in w[1:]]
            groups[group] = max(groups.get(group, -100), *ys)

    out = []
    group = ""
    source_material = "texture3"
    nv = nt = nn = 0
    for line in lines:
        w = line.split()
        if not w:
            continue
        kind = w[0]
        if kind == "v":
            nv += 1
        elif kind == "vt":
            nt += 1
        elif kind == "vn":
            nn += 1
        elif kind == "g":
            group = w[1]
            out.append(line)
            out.append("usemtl " + ("texture3" if steel_support(group) else source_material))
            continue
        elif kind == "usemtl":
            source_material = w[1]
            out.append("usemtl " + ("texture3" if steel_support(group) else source_material))
            continue
        if kind != "f" or not any(s in group for s in
                (".PORT.BOTTOM_CENTER.", ".wood.post.", ".wood.top_endgrain.")):
            out.append(line)
            continue
        refs = [tuple(map(int, c.split("/"))) for c in w[1:]]
        face = [(vertices[v], uvs[t]) for v, t, _ in refs]
        if ".wood.post." in group:
            face = clip_post(face)
        else:
            dy = -1 if ".PORT.BOTTOM_CENTER." in group else 1 - groups[group]
            face = [((p[0], p[1]+dy, p[2]), uv) for p, uv in face]
        if len(face) < 3:
            continue
        corners = []
        normal = refs[0][2]
        for pos, uv in face:
            nv += 1
            nt += 1
            out.append("v " + " ".join(f"{x:.7f}" for x in pos))
            out.append("vt " + " ".join(f"{x:.7f}" for x in uv))
            corners.append(f"{nv}/{nt}/{normal}")
        out.append("f " + " ".join(corners))

    # Identify cells already supported by the adapted source mesh. The
    # original splitter's hull calculation is also used for V2 collisions.
    mesh = "\n".join(out) + "\n"
    cells = model_cells(TextMesh(mesh), radius, height)
    mid = radius
    missing = [(x,y,z) for x,y,z in blocks if (x-mid,y,z-mid) not in cells]
    for x,y,z in missing:
        if y == 0:
            raise ValueError(f"V36 foot or manifold missing at {(x,y,z)}")
        a, b = x-mid, z-mid
        out += [f"g V2.steel.panel.{x}.{y}.{z}", "usemtl texture3"]
        points = [(a,y,b),(a+1,y,b),(a+1,y+1,b),(a,y+1,b),
                  (a,y,b+1),(a+1,y,b+1),(a+1,y+1,b+1),(a,y+1,b+1)]
        base = nv + 1
        for p in points:
            nv += 1
            out.append("v " + " ".join(map(str, p)))
        uvbase = nt + 1
        for uv in ((0,0),(1,0),(1,1),(0,1)):
            nt += 1
            out.append("vt " + " ".join(map(str, uv)))
        faces = ((0,3,2,1),(4,5,6,7),(0,4,7,3),(1,2,6,5),(0,1,5,4),(3,7,6,2))
        for face, normal in zip(faces, ((0,0,-1),(0,0,1),(-1,0,0),(1,0,0),(0,-1,0),(0,1,0))):
            nn += 1
            out.append("vn " + " ".join(map(str, normal)))
            out.append("f " + " ".join(f"{base+v}/{uvbase+i}/{nn}" for i,v in enumerate(face)))
    mesh = "\n".join(out) + "\n"
    if missing:
        cells = model_cells(TextMesh(mesh), radius, height)
    shapes = []
    for x,y,z in blocks:
        key = (x-mid,y,z-mid)
        if key not in cells:
            raise ValueError(f"Missing V2 collision: {key}")
        shapes.append({"pos": [x,y,z], "boxes": cells[key]})
    return mesh.encode("utf-8"), shapes
