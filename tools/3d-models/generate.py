"""Build the three standalone GLBs. Authoring axes: mm, X right, Y back, Z up."""

import itertools
import json
import struct
from collections import defaultdict
from io import BytesIO
from math import cos, pi, sin
from pathlib import Path

import mapbox_earcut as earcut
import numpy as np
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent
TOP = np.eye(3)
FRONT = np.array([[1, 0, 0], [0, 0, -1], [0, 1, 0]])
BACK = FRONT @ np.diag([-1, 1, -1])
RIGHT = np.array([[0, 0, 1], [1, 0, 0], [0, 1, 0]])
LEFT = RIGHT @ np.diag([-1, 1, -1])
DOWN = np.diag([1, -1, -1])


def texture(name):
    """Seamless sRGB albedo tiles. Small raised stitches are baked, not geometry."""
    y, x = np.mgrid[:128, :128] + 0.5
    rng = np.random.default_rng(945)
    if name == "Knit":
        a = (x + y * 0.25 + 1.6 * np.sin(pi * y / 8)) * pi / 4
        b = y * pi / 4
        # Integer repeats keep the weave continuous across the tile boundary.
        v = 164 + 37 * np.cos(a) + 26 * np.cos(b + a / 2) + 17 * np.sin(b - a / 2)
        v += rng.normal(0, 20, x.shape)
    elif name == "Mesh":
        dx = (x + 4 + 4 * (y // 8 % 2)) % 8 - 4
        dy = y % 8 - 4
        r = np.hypot(dx, dy)
        v = np.where(r < 2.65, 32, np.where(r < 3.5, 175 - 16 * dy, 178))
    elif name == "Grid":
        v = np.where((x < 12) | (y % 2**6 < 10), 65, np.where((x < 15) | (y % 64 < 12), 225, 164))
    elif name == "Vents":
        v = np.where(x % 32 < 13, 40, np.where(x % 32 < 16, 222, 155))
    else:
        return labels()
    return Image.fromarray(v.clip(0, 255).astype("uint8")).convert("RGB")


def labels():
    # Alpha-tested printing only; the cloth and metal surfaces are opaque.
    fonts = Path("/System/Library/Fonts/Supplemental")
    serif = fonts / "Times New Roman Bold.ttf"
    sans = fonts / "Arial Bold.ttf"

    def lettering(line, size, logo=False):
        font = serif if logo else sans
        if not font.exists():
            font = "DejaVuSerif-Bold.ttf" if logo else "DejaVuSans-Bold.ttf"
        face = ImageFont.truetype(str(font), 100)
        image = Image.new("L", (1800, 180))
        ImageDraw.Draw(image).text((5, 5), line, font=face, fill=255, stroke_width=1 if logo else 0)
        return image.crop(image.getbbox()).resize(size, Image.Resampling.LANCZOS)

    im = Image.new("RGBA", (256, 128), (255, 255, 255, 0))
    mask = Image.new("L", im.size)
    for i, word in enumerate(["SONY", "OPTIMIZE", "HDMI IN", "TV eARC/ARC", "S-CENTER OUT"]):
        size = [(248, 48), (114, 24), (114, 24), (114, 24), (114, 24)][i]
        mask.paste(lettering(word, size, i == 0), [(4, 4), (4, 60), (132, 60), (4, 96), (132, 96)][i])
    im.putalpha(mask)
    return im


# sRGB swatches, metal fraction, roughness, optional tile & size (mm).
MATS = {
    "Graphite cloth": ("393838", 0, 0.89, "Knit", 16),
    "Heather cloth": ("434143", 0, 0.92, "Knit", 24),
    "Black cloth": ("383739", 0, 0.90, "Knit", 15),
    "Punched steel": ("444347", 0.64, 0.66, "Mesh", 30),
    "Ribbed ABS": ("414042", 0, 0.58, "Grid", 15),
    "Heat slots": ("3a393b", 0, 0.57, "Vents", 13),
    "Satin": ("28282a", 0.06, 0.49),
    "Trim": ("1b1a1d", 0.13, 0.37),
    "Piano lacquer": ("242328", 0.32, 0.15),
    "Rubber": ("121214", 0, 0.78),
    "Recess": ("070709", 0, 0.83),
    "Steel": ("8c8a86", 0.79, 0.32),
    "Gold": ("cc994d", 0.7, 0.33),
    "Ink": ("b3b0a9", 0.12, 0.55),
    "Status": ("e2f1e8", 0.04, 0.26),
    "Sensor": ("090811", 0.17, 0.16),
    "Silver print": ("c4c0b9", 0.22, 0.47, "Print", 1),
    "Bronze print": ("dab28b", 0.48, 0.39, "Print", 1),
    "Foam": ("18181a", 0, 0.69),
    "Diaphragm": ("353437", 0.17, 0.43),
}


def unit(v):
    return v / np.linalg.norm(v, axis=-1, keepdims=True)


def rgb(code):
    a = np.array(list(bytes.fromhex(code))) / 255
    return np.where(a < 0.04045, a / 12.92, ((a + 0.055) / 1.055) ** 2.4).tolist()


class Model:
    def __init__(self, name):
        self.name = name
        self.part = "Housing"
        self.parts = defaultdict(lambda: defaultdict(list))

    def emit(self, mat, points, normals, faces, uv=None, at=(0, 0, 0), frame=TOP):
        p = np.asarray(points) @ frame.T + at
        n = np.broadcast_to(normals, p.shape) @ frame.T
        data = np.column_stack((p @ FRONT / 1000, n @ FRONT))
        if len(MATS[mat]) > 3:
            data = np.column_stack((data, np.asarray(uv) / MATS[mat][4]))
        self.parts[self.part][mat].append((data, np.asarray(faces)))

    def save(self):
        doc = {
            "asset": {"version": "2.0", "generator": "Bravissima / generate.py"},
            "scene": 0,
            "scenes": [{"nodes": [0]}],
            "nodes": [{"name": self.name, "children": []}],
            "meshes": [],
            "materials": [],
            "accessors": [],
            "bufferViews": [],
            "images": [],
            "textures": [],
        }
        buf = bytearray()
        materials, textures = {}, {}

        def view(data):
            buf.extend(b"\0" * (-len(buf) % 4))
            doc["bufferViews"].append({"buffer": 0, "byteOffset": len(buf), "byteLength": len(data)})
            buf.extend(data)
            return len(doc["bufferViews"]) - 1

        def accessor(data, position=False):
            t = {1: "SCALAR", 2: "VEC2", 3: "VEC3"}[data.shape[1]]
            a = {
                "bufferView": view(data.tobytes()),
                "componentType": 5123 if t == "SCALAR" else 5126,
                "count": len(data),
                "type": t,
            }
            doc["bufferViews"][a["bufferView"]]["target"] = 34963 if t == "SCALAR" else 34962
            if position:
                a.update(min=data.min(0).tolist(), max=data.max(0).tolist())
            doc["accessors"].append(a)
            return len(doc["accessors"]) - 1

        def material(name):
            if name in materials:
                return materials[name]
            color, metal, rough, *tile = MATS[name]
            pbr = {"baseColorFactor": rgb(color) + [1], "metallicFactor": metal, "roughnessFactor": rough}
            m = {"name": name, "pbrMetallicRoughness": pbr}
            if name == "Status":
                m["emissiveFactor"] = [0.34, 0.40, 0.37]
            if tile:
                key = tile[0]
                if key not in textures:
                    png = BytesIO()
                    texture(key).save(png, format="PNG", optimize=True)
                    textures[key] = len(doc["images"])
                    doc["images"].append(
                        {"name": key, "mimeType": "image/png", "bufferView": view(png.getvalue())}
                    )
                    doc["textures"].append({"source": textures[key]})
                pbr["baseColorTexture"] = {"index": textures[key]}
                if key == "Print":
                    m.update(alphaMode="MASK", alphaCutoff=0.43)
            materials[name] = len(doc["materials"])
            doc["materials"].append(m)
            return materials[name]

        tris = 0
        for name, groups in self.parts.items():
            prims = []
            for mat, items in groups.items():
                base = 0
                faces = []
                vertices = []
                for data, f in items:
                    faces.append(f + base)
                    vertices.append(data)
                    base += len(data)
                data, inverse = np.unique(np.vstack(vertices).astype("<f4"), axis=0, return_inverse=True)
                assert np.isfinite(data).all() and len(data) < 65535
                idx = inverse.ravel()[np.vstack(faces)]
                assert np.all(np.diff(np.sort(idx, axis=1), axis=1) > 0)
                tris += len(idx)
                attrs = {"POSITION": accessor(data[:, :3], True), "NORMAL": accessor(data[:, 3:6])}
                if data.shape[1] == 8:
                    attrs["TEXCOORD_0"] = accessor(data[:, 6:])
                prims.append(
                    {
                        "attributes": attrs,
                        "indices": accessor(idx.astype("<u2").reshape(-1, 1)),
                        "material": material(mat),
                    }
                )
            doc["nodes"][0]["children"].append(len(doc["nodes"]))
            doc["nodes"].append({"name": name, "mesh": len(doc["meshes"])})
            doc["meshes"].append({"name": name, "primitives": prims})
        doc["buffers"] = [{"byteLength": len(buf)}]
        buf.extend(b"\0" * (-len(buf) % 4))
        js = json.dumps(doc, separators=(",", ":")).encode()
        js += b" " * (-len(js) % 4)
        out = (
            struct.pack("<4sIII4s", b"glTF", 2, 28 + len(buf) + len(js), len(js), b"JSON")
            + js
            + struct.pack("<I4s", len(buf), b"BIN\0")
            + buf
        )
        (ROOT / (self.name.lower() + ".glb")).write_bytes(out)
        print(
            self.name,
            tris,
            "triangles,",
            len(out),
            "bytes,",
            sum(map(len, self.parts.values())),
            "primitives",
        )


def rect(w, d, r=0, n=4):
    """Counterclockwise rounded rectangle, no coincident corners."""
    if not r:
        return np.array([[-w, -d], [w, -d], [w, d], [-w, d]]) / 2
    return np.array(
        [
            (sx * (w / 2 - r) + r * cos(a), sy * (d / 2 - r) + r * sin(a))
            for i, (sx, sy) in enumerate([(-1, -1), (1, -1), (1, 1), (-1, 1)])
            for a in np.linspace(pi + i * pi / 2, pi + (i + 1) * pi / 2, n + 1)
        ]
    )


def oval(w, d, n=24):
    a = np.arange(n) * 2 * pi / n
    return np.column_stack((np.cos(a) * w / 2, np.sin(a) * d / 2))


def cap(mat, ring, z, at, frame, up=True):
    # Convex fan with a separate flat normal; no radial shading on planar faces.
    p = np.column_stack((np.vstack((ring, ring.mean(0))), np.full(len(ring) + 1, z)))
    i = np.arange(len(ring))
    f = np.column_stack((i, (i + 1) % len(i), np.full(len(i), len(i))))
    model.emit(mat, p, (0, 0, 1 if up else -1), f if up else f[:, ::-1], p[:, :2] * [1, -1], at, frame)


def loft(
    mat, rows, at=(0, 0, 0), frame=TOP, caps=(True, True), smooth=True, closed=True, tip=False, pockets=()
):
    """Sweep equal-sized rings. Rows are (height, XY polygon); tip flattens the last normal."""
    p = np.array([np.column_stack((r, np.full(len(r), z))) for z, r in rows])
    if closed:
        p = np.concatenate((p, p[:, :1]), axis=1)
    n = p.shape[1]
    edge = unit(np.diff(p, axis=1))
    run = unit(np.diff(p, axis=0))
    tan = np.concatenate((edge[:, :1], edge), axis=1)
    tan[:, 1:-1] = unit(edge[:, :-1] + edge[:, 1:])
    if closed:
        tan[:, 0] = tan[:, -1] = unit(edge[:, -1] + edge[:, 0])
    slope = np.concatenate((run[:1], run), axis=0)
    slope[1:-1] = unit(run[:-1] + run[1:])
    norm = unit(np.cross(tan, slope))
    if tip:
        norm[-1] = [0, 0, 1]
    u = np.r_[0, np.cumsum(np.linalg.norm(np.diff(p[len(p) // 2], axis=0), axis=1))]
    v = np.r_[0, np.cumsum(np.linalg.norm(np.diff(p[:, 0], axis=0), axis=1))]
    uv = np.stack(np.meshgrid(u, -v), axis=2)
    i = np.arange((len(rows) - 1) * n).reshape(-1, n)[:, :-1].ravel()
    q = np.column_stack((i, i + 1, i + 1 + n, i + n))
    if pockets:
        # Replace just the long, flat back face with a triangulated panel with holes.
        back = p[:, :, 1].max()
        quads = p.reshape(-1, 3)[q]
        a = (np.abs(quads[:, :, 1] - back) < 1e-6).all(1)
        a &= quads[:, :, 2].min(1) < min(c - h / 2 for c, w, h, r, depth in pockets)
        a &= quads[:, :, 2].max(1) > max(c + h / 2 for c, w, h, r, depth in pockets)
        assert a.sum() == 1
        face = quads[a][0]
        q = q[~a]
        rings = [face[:, [0, 2]] * [-1, 1]]
        for center, w, h, r, depth in pockets:
            ring = rect(w, h, r, 7) + [0, center]
            rings.append(ring)
            loft("Trim", [(0, ring), (-depth, ring)], (0, back, 0), BACK, (False, "Recess"))
        xy = np.vstack(rings)
        indices = earcut.triangulate_float64(xy, np.cumsum(list(map(len, rings)), dtype=np.uint32)).reshape(
            -1, 3
        )
        model.emit(
            mat,
            np.column_stack((xy, np.zeros(len(xy)))),
            (0, 0, 1),
            indices,
            xy * [1, -1],
            (0, back, 0),
            BACK,
        )
    if not smooth:
        p = p.reshape(-1, 3)[q]
        uv = uv.reshape(-1, 2)[q]
        norm = np.broadcast_to(unit(np.cross(p[:, 1] - p[:, 0], p[:, 3] - p[:, 0]))[:, None], p.shape)
        q = np.arange(len(q) * 4).reshape(-1, 4)
    if mat == "Ribbed ABS":
        uv = np.stack((p[:, :, 0], -p[:, :, 2]), axis=-1)
    f = np.vstack((q[:, [0, 1, 2]], q[:, [0, 2, 3]]))
    model.emit(mat, p.reshape(-1, 3), norm.reshape(-1, 3), f, uv.reshape(-1, 2), at, frame)
    for k, j in enumerate((0, -1)):
        if caps[k]:
            cap(mat if caps[k] is True else caps[k], rows[j][1], rows[j][0], at, frame, k == 1)


def box(mat, at, w, d, h, r=0, frame=TOP, n=4):
    ring = rect(w, d, r, n)
    loft(mat, [(-h / 2, ring), (h / 2, ring)], at, frame, smooth=bool(r))


def disk(mat, at, d, h, frame=TOP, n=18):
    ring = oval(d, d, n)
    loft(mat, [(-h / 2, ring), (h / 2, ring)], at, frame)


def print_mark(k, at, w, h, frame=TOP, bronze=False, curve=0):
    u, v, du, dv = [
        (2, 2, 252, 52),
        (2, 58, 118, 28),
        (130, 58, 118, 28),
        (2, 94, 118, 28),
        (130, 94, 118, 28),
    ][k]
    xs = np.linspace(-w / 2, w / 2, 9 if curve else 2)
    points = []
    normals = []
    uv = []
    faces = []
    for i, x in enumerate(xs):
        a = x / curve if curve else 0
        for j in range(2):
            points.append((curve * sin(a) if curve else x, (j - 0.5) * h, curve * (cos(a) - 1)))
            normals.append((sin(a), 0, cos(a)))
            uv.append(((u + du * (x / w + 0.5)) / 256, (v + dv * (1 - j)) / 128))
        if i:
            l = i * 2
            faces.extend([(l - 2, l, l + 1), (l - 2, l + 1, l - 1)])
    model.emit("Bronze print" if bronze else "Silver print", points, normals, faces, uv, at, frame)


def power(at, d, frame=TOP):
    angles = np.linspace(pi * 0.71, pi * 2.29, 20)
    p = [(r * cos(a), r * sin(a), 0) for a in angles for r in (0.35 * d, 0.45 * d)]
    f = [t for i in range(0, len(p) - 2, 2) for t in ((i, i + 1, i + 3), (i, i + 3, i + 2))]
    model.emit("Ink", p, (0, 0, 1), f, at=at, frame=frame)
    box("Ink", np.array(at) + frame[:, 1] * d * 0.3, d * 0.10, d * 0.52, 0.04, frame=frame)


def driver(at, w, h, frame=FRONT, passive=False):
    """A radiused suspension, diaphragm and dome oriented along local +Z."""
    if abs(w - h) < 0.1:
        outline = oval(w, h, 24)
    else:
        outline = rect(w, h, min(w, h) * 0.40, 5)
    z = min(w, h) * 0.10

    def sweep(m, sections, cap=False):
        loft(m, [(dz * z, outline * s) for s, dz in sections], at, frame, (False, cap))

    sweep("Trim", [(1, -1.3), (1, -0.38), (0.96, -0.17), (0.87, -0.17)])
    sweep("Foam", [(0.87, -0.17), (0.83, -0.04), (0.78, 0), (0.73, -0.04), (0.68, -0.20)], passive)
    if not passive:
        dome = unit(outline) * min(w, h) * 0.18
        loft(
            "Diaphragm",
            [(-0.2 * z, outline * 0.68), (-0.56 * z, outline * 0.56), (-0.97 * z, dome)],
            at,
            frame,
            (False, False),
        )
        loft(
            "Trim",
            [(-0.97 * z, dome), (-0.54 * z, dome * 0.8), (-0.34 * z, dome * 0.45)],
            at,
            frame,
            (False, True),
        )


def inlet(at, frame):
    for m, w, d, r, offset in [("Trim", 23, 15, 4, 0), ("Recess", 18, 10, 3.8, 0.65)]:
        box(m, np.array(at) + frame[:, 2] * offset, w, d, 0.9, r, frame)
    for x in (-4.2, 4.2):
        disk("Steel", np.array(at) + frame @ [x, 0, 1.4], 1.9, 1.1, frame, 12)


def plinth():
    """Four real through-openings. The shell rolls under continuously at each corner."""

    def shape(z):
        a = np.arcsin(min(0, (z - 43) / 37))
        inset = 37 * (1 - cos(a)) + 0.65 * max(0, (69 - z) / 63)
        return 138.5 - inset, 211 - inset, 38 - inset, a

    def loop(z):
        x, y, r, _ = shape(z)
        return rect(x * 2, y * 2, r, 10)

    lower = [43 - 37 * cos(a) for a in np.linspace(0, np.arccos(27 / 37), 6)]
    for levels in [lower, [52, 57, 65, 69]]:
        loft("Piano lacquer", [(z, loop(z)) for z in levels], caps=("Trim", "Trim"))
    for sx, sy in [(1, 1), (-1, 1), (-1, -1), (1, -1)]:
        # Horizontal slices of the two adjacent racetrack ends, joined around the bend.
        points = []
        normals = []
        inside = []
        faces = []
        for i, t in enumerate(np.linspace(-pi / 2, pi / 2, 17)):
            z = 34 + 18 * sin(t)
            x, y, r, tilt = shape(z)
            corner = np.linspace(0, pi / 2, 11)
            xy = (
                [(x, 145 + 18 * cos(t))]
                + [(x - r + r * cos(b), y - r + r * sin(b)) for b in corner]
                + [(71 + 18 * cos(t), y)]
            )
            dirs = [0] + list(corner) + [pi / 2]
            for (xx, yy), b in zip(xy, dirs):
                points.append([sx * xx, sy * yy, z])
                normals.append([sx * cos(b) * cos(tilt), sy * sin(b) * cos(tilt), sin(tilt)])
            inside.append(
                [(sx * xx, sy * yy) for xx, yy in (xy[-1], (xy[-1][0], y - 18), (x - 18, xy[0][1]), xy[0])]
            )
            if i:
                for j in range(12):
                    k = (i - 1) * 13 + j
                    faces.extend([(k, k + 1, k + 14), (k, k + 14, k + 13)])
        model.emit("Piano lacquer", points, normals, np.array(faces)[:, :: sx * sy])
        loft(
            "Trim",
            [(points[13 * i][2], np.array(row)[:: sx * sy]) for i, row in enumerate(inside)],
            caps=(False, False),
            smooth=False,
            closed=False,
        )
        disk("Trim", (sx * 90, sy * 154, 5.3), 39, 4.6, n=24)
        disk("Rubber", (sx * 90, sy * 154, 1.7), 35, 3.4, n=24)


def sw5():
    model.part = "Fabric shell"
    rows = [
        (69, rect(276, 421, 36, 10)),
        (70.2, rect(276.6, 421.8, 36, 10)),
        (375, rect(276.6, 421.8, 36, 10)),
    ]
    for t in np.linspace(0, pi / 2, 11)[1:]:
        s = 34 * (1 - cos(t))
        rows.append((375 + 34 * sin(t), rect(276.6 - 2 * s, 421.8 - 2 * s, 36 - s, 10)))
    loft(
        "Black cloth",
        rows,
        caps=(False, True),
        tip=True,
        pockets=[(321, 154, 52, 14, 9), (119, 34, 26, 6, 6)],
    )
    print_mark(0, (138.5, 0, 220), 39, 7.3, RIGHT, True)
    model.part = "Open base and isolation feet"
    plinth()
    model.part = "Rear panel"
    box("Trim", (0, 202.4, 321), 150, 48, 0.5, 12, BACK, 7)
    for z in (312, 330):
        disk("Recess", (51, 202.8, z), 11.5, 0.4, BACK)
        disk("Satin", (51, 203.2, z), 9.2, 0.6, BACK)
    power((51, 203.54, 330), 5.2, BACK)
    box("Ink", (51, 203.55, 312), 3, 0.6, 0.05, frame=BACK)
    inlet((0, 205.4, 119), BACK)
    disk("Status", (0, -210.89, 324), 1.7, 0.22, FRONT, 12)
    model.part = "Transducers"
    driver((0, -204, 178), 180, 180)
    driver((0, -87, 70), 213, 213, DOWN, True)
    box("Satin", (0, -5, 90), 245, 377, 33, 23)
    disk("Trim", (0, -157, 178), 166, 53, FRONT, 24)


def d_ring(shrink):
    # 145 mm circular body with a flat chord at the back, two small tangent blends.
    r = 72.5 - shrink
    blend = min(7, r * 0.22)
    theta = np.arcsin((61.5 - shrink - blend) / (r - blend))
    x = (r - blend) * cos(theta)
    y = (r - blend) * sin(theta)
    angles = np.r_[
        np.linspace(pi - theta, pi, 9)[:-1], np.linspace(pi, 2 * pi, 33), np.linspace(0, theta, 9)[1:]
    ]
    xy = [(r * cos(t), r * sin(t) + 5.5) for t in angles]
    for sign, ts in [(1, np.linspace(theta, pi / 2, 5)[1:]), (-1, np.linspace(pi / 2, theta, 5)[:-1])]:
        xy.extend((sign * (x + blend * cos(t)), y + blend * sin(t) + 5.5) for t in ts)
    return np.array(xy)


def rs5():
    model.part = "Fabric shell"
    rows = [(2.4 + 29 * (1 - cos(a)), d_ring(29 * (1 - sin(a)))) for a in np.linspace(0, pi / 2, 10)]
    rows.extend([(246.5, d_ring(0)), (248, d_ring(0.4)), (249.1, d_ring(1.7)), (249.4, d_ring(3.2))])
    loft("Heather cloth", rows, caps=(True, False), pockets=[(196, 56.6, 88, 12, 4)])
    loft("Trim", [(248.7, d_ring(3.15)), (249.4, d_ring(3.7))], caps=(False, "Punched steel"))
    angle = 0.58
    frame = RIGHT @ np.array([[cos(angle), 0, sin(angle)], [0, 1, 0], [-sin(angle), 0, cos(angle)]])
    print_mark(0, (72.5 * cos(angle), 5.5 + 72.5 * sin(angle), 228.5), 28, 5, frame, True, 72.5)
    model.part = "Controls and mounting plate"
    box("Recess", (0, 45, 249.35), 49.8, 14.4, 0.4, 7, n=7)
    box("Satin", (0, 45, 249.7), 47.8, 12.4, 0.5, 6, n=7)
    power((-13.7, 45, 249.98), 7.3)
    print_mark(1, (12, 45, 250), 13, 2)
    # The rear terminal and keyhole are shown with the small cover removed.
    box("Trim", (0, 63.45, 196), 56.2, 87.6, 0.6, 12, BACK, 7)
    box("Rubber", (0, 63.85, 221), 43, 26, 0.1, 7, BACK, 6)
    box("Recess", (0, 63.85, 178), 45, 43, 0.12, 8, BACK, 6)
    box("Satin", (0, 64.065, 178), 42, 40, 0.08, 7, BACK, 6)
    for x in (-16.4, 16.4):
        for z in (165, 191):
            disk("Rubber", (x, 64.33, z), 4, 0.08, BACK, 10)
            box("Recess", (x, 64.48, z), 2.6, 0.6, 0.03, frame=BACK)
    disk("Gold", (0, 64.34, 189), 7.1, 0.08, BACK)
    disk("Recess", (0, 64.6, 189), 4.8, 0.08, BACK)
    box("Recess", (0, 64.33, 171), 6, 14, 0.07, 2.9, BACK)
    disk("Recess", (0, 64.6, 167), 11, 0.06, BACK)
    model.part = "Foot and DC panel"
    disk("Trim", (0, 5.5, 2.1), 113, 2.1, n=48)
    # Open horseshoe pad and the cable channel between its two ends.
    t = np.linspace(pi * 0.745, pi * 2.255, 47)
    shoe = np.array(
        [(r * cos(a), r * sin(a) + 5.5) for r, angles in [(55, t), (48, t[::-1])] for a in angles]
    )
    loft("Rubber", [(0, shoe), (1.2, shoe)], caps=(False, False))
    for a, b in itertools.pairwise(t):
        p = [(r * cos(v), r * sin(v) + 5.5, 0) for r, v in [(55, a), (48, a), (48, b), (55, b)]]
        model.emit("Rubber", p, (0, 0, -1), [(0, 1, 2), (0, 2, 3)])
    box("Recess", (0, 29, 1.15), 64, 33, 0.8, 8, DOWN)
    box("Recess", (0, 52, 1.25), 24, 24, 0.7, 2, DOWN)
    box("Recess", (0, 56, 6.8), 25, 14, 10.5, 3)
    box("Trim", (-18, 29, 0.8), 22, 27, 0.7, 6, DOWN)
    disk("Satin", (0, 23, 0.66), 11, 0.45, DOWN)
    box("Steel", (20, 23, 0.75), 9, 11, 0.4, 0.7, DOWN)
    disk("Recess", (20, 23, 0.4), 5, 0.5, DOWN)
    disk("Gold", (20, 23, 0.23), 1.5, 0.4, DOWN, 10)
    model.part = "Transducers"
    loft("Satin", [(5, d_ring(24)), (32, d_ring(19)), (215, d_ring(19)), (235, d_ring(23))])
    box("Trim", (0, -38, 108), 72, 85, 20, 27, FRONT, 5)
    driver((0, -57, 108), 70, 82)
    disk("Trim", (0, -50, 193), 17, 9, FRONT)
    driver((0, -55, 193), 14, 14)
    for sign, frame in [(1, RIGHT), (-1, LEFT)]:
        box("Trim", (sign * 47, 5.5, 108), 56, 85, 21, 21, frame, 5)
        driver((sign * 64, 5.5, 108), 55, 83, frame, True)
    box("Trim", (0, -7, 235), 46, 54, 4, 18)
    tilt = 0.15
    driver((0, -7, 242), 46, 54, np.array([[1, 0, 0], [0, cos(tilt), -sin(tilt)], [0, sin(tilt), cos(tilt)]]))


def bar_skin(inset):
    x = 650 - inset
    r = 28 - inset
    return np.array(
        [(-x, 42.7)]
        + [
            (s * 622 + r * cos(a), -28.35 + r * sin(a))
            for s, start in [(-1, pi), (1, 1.5 * pi)]
            for a in np.linspace(start, start + pi / 2, 13)
        ]
        + [(x, 42.7)]
    )


def hdmi(z, output):
    # The long axis of each type A connector is vertical on the bay sidewall.
    orient = LEFT @ np.array([[0, -1, 0], [1, 0, 0], [0, 0, 1]])
    shape = np.array([[-7.6, 3.2], [-7.6, -1.2], [-5.7, -3.3], [5.7, -3.3], [7.6, -1.2], [7.6, 3.2]])
    c = np.array([-334.3, 40, z])
    loft(
        "Steel",
        [(0, shape), (1.2, shape), (1.2, shape * 0.90), (0.25, shape * 0.90)],
        c,
        orient,
        (False, "Recess"),
        smooth=False,
    )
    box("Trim", c + [-0.6, 0, 0], 11.8, 0.85, 0.7, frame=orient)
    for i in range(-4, 5):
        box("Gold", c + [-0.98, 0, 1.13 * i], 0.34, 0.4, 0.12, frame=orient)
    print_mark(3 if output else 2, (-334.44, 32.6, z), 16, 2.4, orient)


def bar():
    model.part = "Fabric shell"
    loft(
        "Graphite cloth",
        [
            (2.8, bar_skin(1.7)),
            (3.2, bar_skin(0.6)),
            (4.5, bar_skin(0)),
            (62.1, bar_skin(0)),
            (63.3, bar_skin(0.45)),
            (63.8, bar_skin(1)),
            (64, bar_skin(1.9)),
        ],
        closed=False,
        caps=(False, True),
        tip=True,
    )
    model.part = "Spine and base"
    # The spine is interrupted from below by two differently sized cable wells.
    box("Satin", (0, 49.8, 62.6), 1299, 13.4, 2.6, 2.8)
    box("Recess", (0, 42.87, 62), 1296, 0.55, 2.3)
    box("Trim", (0, -20, 2.4), 1296, 69, 1.4, 26, TOP, 10)
    box("Trim", (0, 14.4, 2.45), 1296, 8.5, 1.3)
    print_mark(0, (-621, 49.9, 64), 24, 4.4)
    for a, b, z in [(-648, -407, 2), (-407, -333, 50), (-333, 335, 2), (335, 397, 23), (397, 648, 2)]:
        x = (a + b) / 2
        box("Trim", (x, 36.8, (z + 61.3) / 2), b - a, 36.4, 61.3 - z)
        box("Ribbed ABS", (x, 55.8, (z + 61.3) / 2), b - a, 1.4, 61.3 - z, frame=TOP)
        if z == 2:
            box("Heat slots", (x, 36.95, 1.9), b - a, 37.3, 0.5)
        else:
            box("Recess", (x, 18.3, (z + 2) / 2), b - a, 0.9, z - 2)
    for side in (-1, 1):
        box("Satin", (648.2 * side, 49.7, 32), 2.6, 12.9, 60, 1.1)
    # Right end power button and glyph (no top control bank on the A9000).
    box("Recess", (649.55, 49.55, 34), 6.4, 16, 0.22, 3, RIGHT)
    box("Satin", (649.79, 49.55, 34), 5, 14.6, 0.4, 2.4, RIGHT)
    power((649.57, 49.55, 18), 4.6, RIGHT)
    for x in (-620, -60, 0, 60, 620):
        for y in (-34, 28):
            disk("Rubber", (x, y, 1.2), 11, 2.4, n=12)
    for x in (582, 590):
        disk("Sensor", (x, -56.36, 9), 3.2, 0.12, FRONT, 14)
    disk("Status", (590, -56.455, 9), 1.85, 0.09, FRONT, 12)
    box("Sensor", (571, -56.36, 9), 7, 3, 0.12, 1.3, FRONT)
    model.part = "Connections"
    inlet((380, 36, 22.75), DOWN)
    for z in (14, 36):
        box("Satin", (-333.65, 38, z), 28.3, 21.8, 1.4, 1.2, LEFT)
        hdmi(z, z == 14)
        disk("Trim", (-334.6, 48, z), 4, 0.65, LEFT, 12)
    disk("Steel", (-334.53, 27, 6.6), 6.4, 0.42, LEFT)
    disk("Recess", (-334.8, 27, 6.6), 4.3, 0.36, LEFT)
    print_mark(4, (-334.5, 27, 17), 13, 1.8, LEFT @ np.array([[0, -1, 0], [1, 0, 0], [0, 0, 1]]))
    for y in [46, 43.5, 41, 33, 30.5]:
        disk("Steel", (-334.59, y, 4.5), 1.15, 0.42, LEFT, 10)
    box("Steel", (-250, 30, 1.43), 14, 6, 0.45, 0.6, DOWN)
    box("Recess", (-250, 30, 1.15), 12.8, 5, 0.25, 0.5, DOWN)
    box("Trim", (-250, 31.3, 1), 10, 1.5, 0.4, frame=DOWN)
    model.part = "Transducers"
    box("Trim", (0, -11, 31), 1260, 73, 53, 18)
    driver((0, -54, 32), 22, 22)
    for s, frame in [(-1, LEFT), (1, RIGHT)]:
        for x in (86, 337):
            driver((s * x, -54, 32), 90, 45)
        driver((s * 241, -53, 33), 10, 10)
        driver((s * 533, -53, 34), 16, 16)
        driver((s * 644, -2, 32), 54, 46, frame)
        driver((s * 555, -7, 62), 46, 54, TOP)
        driver((s * 466, -7, 62), 88, 49, TOP, True)


if __name__ == "__main__":
    for name, build in [("HT-A9000", bar), ("SA-SW5", sw5), ("SA-RS5", rs5)]:
        model = Model(name)
        build()
        model.save()
