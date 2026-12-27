"""Build standalone GLBs. Authoring axes: mm, X right, Y back, Z up."""

import itertools
import json
import struct
from collections import defaultdict
from functools import partial
from io import BytesIO
from math import cos, pi, sin
from pathlib import Path

import mapbox_earcut as earcut
import numpy as np
from PIL import Image, ImageDraw, ImageFont

REPO = Path(__file__).resolve().parents[2]
MODELS = REPO / "app/src/main/assets/models"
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
    elif name in ("Mesh", "Fine mesh"):
        dx = (x + 4 + 4 * (y // 8 % 2)) % 8 - 4
        dy = y % 8 - 4
        r = np.hypot(dx, dy)
        v = np.where(r < 2.65, 32, np.where(r < 3.5, 175 - 16 * dy, 178))
        if name == "Fine mesh":
            v = 165 + (v - 130) * 0.26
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
    "Pearl mesh": ("d2d0cb", 0.26, 0.67, "Fine mesh", 17),
    "Silver knit": ("c9c7c3", 0, 0.91, "Knit", 18),
    "Mist knit": ("efefea", 0, 0.93, "Knit", 14),
    "Pearl": ("bcbcb8", 0.05, 0.51),
    "Stone": ("76756e", 0, 0.78),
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
        (MODELS / (self.name.lower() + ".glb")).write_bytes(out)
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
    mat,
    rows,
    at=(0, 0, 0),
    frame=TOP,
    caps=(True, True),
    smooth=True,
    closed=True,
    tip=False,
    pockets=(),
    side_ports=False,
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
        # Each recess: height above floor, width, height, radius, depth and optional back-view X.
        back = p[:, :, 1].max()
        quads = p.reshape(-1, 3)[q]
        a = (np.abs(quads[:, :, 1] - back) < 1e-6).all(1)
        a &= quads[:, :, 2].min(1) < min(c - h / 2 for c, _, h, *_ in pockets)
        a &= quads[:, :, 2].max(1) > max(c + h / 2 for c, _, h, *_ in pockets)
        assert a.sum() == 1
        face = quads[a][0]
        q = q[~a]
        rings = [face[:, [0, 2]] * [-1, 1]]
        for center, w, h, r, depth, *offset in pockets:
            ring = rect(w, h, r, 7) + [offset[0] if offset else 0, center]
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
    if side_ports:
        # S2000 bass outlets replace the two flat end quads between the corner returns.
        for sign, side in ((-1, LEFT), (1, RIGHT)):
            x = sign * p[:, :, 0].max()
            quads = p.reshape(-1, 3)[q]
            mask = (np.abs(quads[:, :, 0] - x) < 1e-6).all(1)
            assert mask.sum() == 1
            face = quads[mask][0]
            center = face.mean(0)
            port_face("Satin", center, side, (face - center) @ side[:, :2], rect(46, 27, 12, 8), [0, -5])
            q = q[~mask]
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


def bar_skin(inset, half):
    x = half - inset
    r = 28 - inset
    return np.array(
        [(-x, 42.7)]
        + [
            (s * (half - 28) + r * cos(a), -28.35 + r * sin(a))
            for s, start in [(-1, pi), (1, 1.5 * pi)]
            for a in np.linspace(start, start + pi / 2, 13)
        ]
        + [(x, 42.7)]
    )


HDMI_OUTLINE = np.array([[-7.6, 3.2], [-7.6, -1.2], [-5.7, -3.3], [5.7, -3.3], [7.6, -1.2], [7.6, 3.2]])


def hdmi(c, orient=BACK, output=True):
    shape = HDMI_OUTLINE
    c = np.array(c)
    loft(
        "Steel",
        [(0, shape), (1.2, shape), (1.2, shape * 0.90), (0.25, shape * 0.90)],
        c,
        orient,
        (False, "Recess"),
        smooth=False,
    )
    box("Trim", c + orient @ [0, 0, 0.6], 11.8, 0.85, 0.7, frame=orient)
    for i in range(-4, 5):
        box("Gold", c + orient @ [1.13 * i, 0, 0.98], 0.34, 0.4, 0.12, frame=orient)
    print_mark(3 if output else 2, c + orient @ [0, -7.4, 0.14], 16, 2.4, orient)


def theatre_bar(half):
    # Reuse the Bar 9 end profile and cable wells for the narrower Bar 8.
    shift = half - 650
    model.part = "Fabric shell"
    loft(
        "Graphite cloth",
        [
            (2.8, bar_skin(1.7, half)),
            (3.2, bar_skin(0.6, half)),
            (4.5, bar_skin(0, half)),
            (62.1, bar_skin(0, half)),
            (63.3, bar_skin(0.45, half)),
            (63.8, bar_skin(1, half)),
            (64, bar_skin(1.9, half)),
        ],
        closed=False,
        caps=(False, True),
        tip=True,
    )
    model.part = "Spine and base"
    # The spine is interrupted from below by two differently sized cable wells.
    box("Satin", (0, 49.8, 62.6), 2 * half - 1, 13.4, 2.6, 2.8)
    box("Recess", (0, 42.87, 62), 2 * half - 4, 0.55, 2.3)
    box("Trim", (0, -20, 2.4), 2 * half - 4, 69, 1.4, 26, TOP, 10)
    box("Trim", (0, 14.4, 2.45), 2 * half - 4, 8.5, 1.3)
    print_mark(0, (29 - half, 49.9, 64), 24, 4.4)
    for a, b, z in [
        (2 - half, -407, 2),
        (-407, -333, 50),
        (-333, 335, 2),
        (335, 397, 23),
        (397, half - 2, 2),
    ]:
        x = (a + b) / 2
        box("Trim", (x, 36.8, (z + 61.3) / 2), b - a, 36.4, 61.3 - z)
        box("Ribbed ABS", (x, 55.8, (z + 61.3) / 2), b - a, 1.4, 61.3 - z, frame=TOP)
        if z == 2:
            box("Heat slots", (x, 36.95, 1.9), b - a, 37.3, 0.5)
        else:
            box("Recess", (x, 18.3, (z + 2) / 2), b - a, 0.9, z - 2)
    for side in (-1, 1):
        box("Satin", ((half - 1.8) * side, 49.7, 32), 2.6, 12.9, 60, 1.1)
    # Right end power button and glyph (no top control bank on the A9000).
    box("Recess", (half - 0.45, 49.55, 34), 6.4, 16, 0.22, 3, RIGHT)
    box("Satin", (half - 0.21, 49.55, 34), 5, 14.6, 0.4, 2.4, RIGHT)
    power((half - 0.43, 49.55, 18), 4.6, RIGHT)
    for x in (30 - half, -60, 0, 60, half - 30):
        for y in (-34, 28):
            disk("Rubber", (x, y, 1.2), 11, 2.4, n=12)
    for x in (shift + 582, shift + 590):
        disk("Sensor", (x, -56.36, 9), 3.2, 0.12, FRONT, 14)
    disk("Status", (shift + 590, -56.455, 9), 1.85, 0.09, FRONT, 12)
    box("Sensor", (shift + 571, -56.36, 9), 7, 3, 0.12, 1.3, FRONT)
    model.part = "Connections"
    inlet((380, 36, 22.75), DOWN)
    for z in (14, 36):
        box("Satin", (-333.65, 38, z), 28.3, 21.8, 1.4, 1.2, LEFT)
        # The long axis is vertical on the bay sidewall.
        hdmi((-334.3, 40, z), LEFT @ np.array([[0, -1, 0], [1, 0, 0], [0, 0, 1]]), z == 14)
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
    box("Trim", (0, -11, 31), 2 * half - 40, 73, 53, 18)
    driver((0, -54, 32), 22, 22)
    for s, frame in [(-1, LEFT), (1, RIGHT)]:
        for x in (86, 337):
            driver((s * x, -54, 32), 90, 45)
        driver((s * 241, -53, 33), 10, 10)
        if half == 650:
            driver((s * 533, -53, 34), 16, 16)
        driver((s * (half - 6), -2, 32), 54, 46, frame)
        driver((s * (half - 95), -7, 62), 46, 54, TOP)
        if half == 650:
            driver((s * 466, -7, 62), 88, 49, TOP, True)


def pads(x, y, height, diameter):
    for sx, sy in itertools.product((-1, 1), repeat=2):
        disk("Trim", (sx * x, sy * y, height * 0.75), diameter, height * 0.64)
        disk("Rubber", (sx * x, sy * y, height * 0.25), diameter * 0.9, height * 0.5)


def keyhole(at, frame=BACK):
    box("Trim", at, 23, 39, 0.45, 8, frame)
    disk("Steel", at + frame @ [0, 9, 0.35], 6, 0.4, frame)
    disk("Recess", at + frame @ [0, 9, 0.65], 4.6, 0.25, frame)
    box("Recess", at + frame @ [0, -5, 0.4], 5, 13, 0.4, 2, frame)
    disk("Recess", at + frame @ [0, -10, 0.62], 9, 0.3, frame)


def link_button(at, frame):
    disk("Recess", at, 12, 0.55, frame)
    disk("Satin", at + frame[:, 2] * 0.5, 10, 0.65, frame)
    power(at + frame[:, 2] * 0.86, 5, frame)


def bar_outline(w, d, r, back_radius):
    # Broad returns on the listening side, tighter bends on the rear rail.
    return np.vstack((rect(w, d, r, 12)[:26], rect(w, d, back_radius, 6)[14:]))


def compact_bar(w, d):
    trio = model.name == "HT-A8"
    seven = model.name == "HT-A7100"
    wired = model.name == "HT-S60"
    touch = model.name == "HT-S2000"
    atmos = model.name == "HT-B600"
    cloth = seven or trio
    x, y = w / 2, d / 2
    r = 79 if trio else 32 if touch else 38
    rear = 15 if touch else 4
    body = bar_outline(w, d, r, rear) if wired else bar_outline(w, d - 0.4, r, rear) + [0, 0.2]
    model.part = "Fabric shell" if cloth else "Steel grille and lid"
    mat = "Graphite cloth" if cloth else "Punched steel"
    pockets = [] if wired else [(29, 144, 42, 4, 34)]
    if cloth:
        pockets.append((20, 62, 24, 3, 32, x - 77))
    loft(
        mat,
        [(3, body * [0.998, 0.98]), (4, body), (61, body), (62, body * [0.999, 0.99])],
        caps=("Trim", "Trim"),
        pockets=pockets,
        side_ports=touch,
    )
    lid = bar_outline(w - 0.6, d - 1, r - 0.5, rear)
    loft("Satin", [(62, lid), (63.4, lid), (63.9, lid * [0.999, 0.99])], caps=(False, True))
    if cloth:
        # A narrow hard rail behind the fabric on Bar 7; oval inset on the Trio.
        fabric = rect(w - 3, d - 15, 74, 14) if trio else bar_outline(w - 3, d - 16, r - 1, 3)
        loft(mat, [(63.8, fabric), (64, fabric * [0.999, 0.996])], (0, -6, 0), caps=(False, True))
    if atmos:
        for s in (-1, 1):
            disk("Trim", (s * (x - 70), 0, 63.83), 90, 0.24, n=56)
            disk("Punched steel", (s * (x - 70), 0, 63.94), 86, 0.12, n=56)
    model.part = "Controls and foot rail"
    box("Trim", (0, 0, 2.85), w - 14, d - 14, 1.7, r - 6, n=10)
    pads(x - 51, y - 17, 2.2, 12)
    if not cloth:
        print_mark(0, (-x + 37, y - 14, 64), 26, 4.7)
    elif seven:
        print_mark(0, (-x + 35, y - 7, 64), 24, 4.5)
    if touch:
        power((x - 125, 7, 63.98), 7)
        for i in range(4):
            cx = x - 103 + 22 * i
            if i < 2:
                disk("Trim", (cx, 7, 63.95), 6, 0.1)
                disk("Ink", (cx, 7, 63.99), 2, 0.02)
            else:
                box("Ink", (cx, 7, 63.95), 6, 0.1, 0.1)
        box("Ink", (x - 37, 7, 63.95), 0.3, 6, 0.1)
    elif not wired:
        box("Trim", (x - 0.27, y - 10, 32), 7, 18, 0.5, 3, RIGHT)
        power((x - 0.02, y - 10, 32), 5, RIGHT)
    if not wired:
        for i, m in enumerate(("Status", "Sensor")):
            disk(m, (x - r - 29 - 8 * i, -y + 0.2, 10), 2.3, 0.4, FRONT)
        model.part = "Input bay"
        # Opposing sidewalls inside the cut-out, leaving room for cable bends.
        hdmi((71.8, y - 13, 25), LEFT)
        if cloth:
            hdmi((71.8, y - 13, 39), LEFT, False)
        else:
            box("Satin", (71.5, y - 25, 24), 10, 10, 1, 1, LEFT)
            box("Sensor", (70.9, y - 25, 24), 8, 8, 0.35, 1, LEFT)
        if cloth:
            inlet((77 - x, y - 15, 31.8), DOWN)
        else:
            inlet((-71.8, y - 17, 23), RIGHT)
        box("Steel", (0, y - 33.8, 29), 13, 6, 0.6, 0.6, BACK)
        box("Recess", (0, y - 33.4, 29), 11, 4, 0.4, 0.4, BACK)
    else:
        box("Rubber", (0, y - 0.3, 24), 22, 14, 0.6, 3, BACK)
    for sign in (-1, 1):
        box("Heat slots", (sign * w * 0.28, 12, 2), w * 0.22, 18, 0.4, 1)
    model.part = "Transducers"
    box("Trim", (0, 0, 30), w - 20, d - 30, 44, r - 12)
    center = (25, 25) if trio else (54, 46) if seven or atmos else (82, 45)
    driver((0, 5 - y, 32), *center)
    for s, frame in ((-1, LEFT), (1, RIGHT)):
        if seven:
            driver((s * 241, 5 - y, 32), 108, 45)
            driver((s * 334, 5 - y, 32), 16, 16)
            driver((s * (x - 6), 4, 32), 54, 46, frame)
            driver((s * 103, 5 - y, 32), 92, 45, FRONT, True)
            driver((s * 167, y - 9, 32), 92, 45, BACK, True)
        elif trio:
            driver((s * 100, 5 - y, 32), 108, 45)
            disk("Recess", (s * (x - 13), 16, 32), 42, 11, frame)
        else:
            driver((s * (x - 93), 5 - y, 32), 54 if atmos else 82, 46 if atmos else 45)
            if touch:
                driver((s * 148, 5 - y, 32), 82, 45)
            if wired:
                driver((s * (x - 155), 5 - y, 32), 16, 16)
        if atmos or seven:
            driver((s * (x - 70), 0, 61), 46, 54, TOP)


def electronics(w, h):
    amp = model.name == "HT-S60-AMP"
    model.part = "Case and lid"
    edge = w / 2
    outline = rect(w, w - 0.6, 26 if amp else 16, 10) + [0, 0.3]
    loft(
        "Satin",
        [(4, outline * 0.96), (6, outline), (h - 3, outline), (h - 2, outline * 0.995)],
        pockets=[(h * 0.5, w - 57, h - 18, 5, 8)],
    )
    loft(
        "Trim",
        [(h - 2, outline * 0.99), (h - 1.6, outline * 0.99), (h - 0.1, outline * 0.974)],
        caps=(False, "Satin"),
    )
    pads(edge - 28, edge - 28, 4, 17)
    print_mark(0, (0, 0, h), 30, 5.4)
    model.part = "Front panel"
    if not amp:
        box("Sensor", (0, -edge + 0.44, h / 2), w - 37, 24, 0.56, 6, FRONT, 8)
        disk("Trim", (edge - 34, -edge + 0.22, h / 2), 15, 0.3, FRONT)
        power((edge - 34, -edge + 0.04, h / 2), 7, FRONT)
    disk("Status", (-edge + 32, -edge + 0.12, h / 2), 1.8, 0.24, FRONT)
    model.part = "Connection panel"
    back = edge - 7.9
    if amp:
        inlet((-37, back, 24), BACK)
        link_button((42, back, 25), BACK)
        for x in (11, 23):
            box("Rubber", (x, back, 24), 11, 19, 0.8, 1, BACK)
            for z in (20, 28):
                disk("Recess", (x, back + 0.6, z), 5, 0.6, BACK)
        box("Heat slots", (-7, back, 32), 20, 15, 0.5, 1, BACK)
    else:
        for i, x in enumerate((26, 3)):
            hdmi((x, back, 23), BACK, i == 0)
        for x in (-34, 39):
            disk("Steel", (x, back, 23), 7, 0.8, BACK)
            disk("Recess", (x, back + 0.55, 23), 4.6, 0.5, BACK)
        box("Steel", (-16, back, 24), 14, 13, 0.7, 0.5, BACK)
        box("Recess", (-16, back + 0.6, 24), 12, 10, 0.6, 0.5, BACK)
        box("Heat slots", (0, 4, 4), 88, 70, 0.4, 3)


def quad():
    model.part = "Loop stand"
    outer = rect(270, 129, 27, 10)
    inner = rect(248, 107, 16, 10)
    loft(
        "Trim",
        [
            (0, outer * 0.99),
            (1, outer),
            (9, outer),
            (10, outer * 0.99),
            (10, inner),
            (1, inner),
            (0, inner * 1.01),
            (0, outer * 0.99),
        ],
        caps=(False, False),
        smooth=False,
    )
    for s in (-1, 1):
        box("Trim", (129 * s, 0, 20), 12, 20, 25, 5)
    model.part = "Fabric shell"
    profile = rect(289, 55, 19, 10)
    loft(
        "Silver knit",
        [(31, profile * 0.98), (33, profile), (303, profile), (305, profile * 0.993)],
        caps=("Stone", False),
        pockets=[(112, 60, 103, 10, 6)],
    )
    loft("Stone", [(304, profile * 0.98), (306, profile * 0.965)], caps=(False, "Punched steel"))
    model.part = "Rear mounting and power"
    keyhole((0, 22, 138))
    inlet((0, 22, 80), BACK)
    link_button((17, 22, 104), BACK)
    model.part = "Transducers"
    box("Trim", (0, 2, 163), 250, 28, 241, 10)
    driver((0, -22, 99), 85, 85)
    driver((0, -22, 186), 60, 60)
    driver((0, -22, 244), 19, 19)
    driver((0, 0, 303), 79, 36, TOP)


def tower():
    trio = model.name == "HT-A8-FRONT"
    a9 = model.name == "HT-A9-SPEAKER"
    eight = model.name == "SA-RS8"
    h = {"HT-A8-FRONT": 337, "HT-A9-SPEAKER": 313, "SA-RS8": 202, "SA-RS9": 286}[model.name]
    model.part = "Steel grille" if a9 else "Fabric shell"
    if a9:
        # Same flattened chord concept as the RS5 but a taller, pale metal cylinder.
        body = d_ring(0) * [160 / 145, 147 / 134]
        mat, top = "Pearl mesh", "Pearl"
        front = 73.5
    elif trio:
        body = bar_outline(160, 165, 79, 6)
        mat, top = "Black cloth", "Trim"
        front = 82.5
    elif eight:
        a = np.arange(64) * pi / 32
        xy = np.column_stack((np.cos(a), np.sin(a)))
        body = 58 * np.sign(xy) * abs(xy) ** 0.78
        mat, top = "Graphite cloth", "Satin"
        front = 58
    else:
        body = oval(154, 154, 64)
        mat, top = "Heather cloth", "Trim"
        front = 77
    # Short rear chord for the recessed mounting plate on the round rears.
    if not (trio or a9):
        keep = (abs(body[:, 0]) > 15) | (body[:, 1] < 0)
        body = np.vstack((body[keep], [[15, front], [-15, front]]))
        body = body[np.argsort(np.arctan2(body[:, 1], body[:, 0]))]
    loft(
        mat,
        [(3, body * 0.955), (4, body * 0.98), (6, body), (h - 10, body), (h - 8, body * 0.996)],
        caps=(top, top),
        pockets=[] if trio else [(h * 0.69, 27, 46, 8, 2)],
    )
    loft(top, [(h - 8, body * 0.993), (h - 2, body * 0.993), (h - 1, body * 0.977)], caps=(False, True))
    if eight:
        loft("Trim", [(h - 1, body * 0.85), (h - 0.1, body * 0.81)], caps=(False, "Satin"))
        print_mark(0, (0, 0, h), 24, 4.2)
    else:
        rim = oval(155, 155, 64) + [0, -2.5] if trio else body * 0.961
        loft(top, [(h - 1, rim), (h, rim * 0.985)], caps=(False, "Pearl mesh" if a9 else "Punched steel"))
    model.part = "Mount and base"
    loft("Rubber", [(0, body * 0.83), (1.6, body * 0.86), (3.3, body * 0.93)], caps=(False, True))
    well = rect(54, 34, 6, 6) - [0, front * 0.27]
    perforated_panel("Rubber", (0, 0, 0), DOWN, body[::-1] * [0.83, -0.83], well)
    loft("Trim", [(0, well), (-2.8, well)], frame=DOWN, caps=(False, "Recess"))
    inlet((-10, front * 0.27, 2.7), DOWN)
    link_button((15, front * 0.27, 2.7), DOWN)
    if not trio:
        keyhole((0, front - 1.75, h * 0.69))
    model.part = "Transducers"
    loft("Trim", [(9, body * 0.68), (h - 32, body * 0.68)])
    w, d = (100, 100) if trio else (70, 82) if a9 else (46, 54) if eight else (80, 80)
    driver((0, (20 if trio else 12) - front, h * 0.51), w, d)
    tweeter = 20 if trio else 19 if a9 else 16
    driver((0, 6 - front, h * 0.76), tweeter, tweeter)
    if not eight:
        size = (46, 54) if a9 else (80, 80)
        driver((0, 0, h - 4), *size, TOP)
    if model.name == "SA-RS9":
        for s, frame in ((-1, LEFT), (1, RIGHT)):
            driver((s * 65, 0, 143), 65, 85, frame, True)
    else:
        disk("Recess", (0, 10 - front, h * 0.22), w * 0.38, 8, FRONT)


def small_rear(w, h, d):
    wired = model.name == "HT-S60-REAR"
    model.part = "Steel grille"
    if wired:
        shape = bar_outline(w, d, 39, 7)
        loft(
            "Punched steel",
            [(3, shape * 0.99), (5, shape), (h - 3, shape)],
            caps=("Trim", "Trim"),
            pockets=[(h * 0.74, 28, 44, 6, 2)],
        )
        loft("Trim", [(h - 3, shape), (h, shape * 0.97)], caps=(False, "Satin"))
    else:
        # Rounded shoulder and side seams of the RS3S metal grille.
        rows = []
        for angle in np.linspace(0, pi / 2, 9):
            r = 16 * (1 - sin(angle))
            rows.append((h - 16 * (1 - cos(angle)), rect(w - 0.8 - r * 2, d - r * 2, 18 - r, 8)))
        loft(
            "Punched steel",
            [(3, rect(w - 4, d - 4, 16, 8)), (6, rect(w - 0.8, d, 18, 8)), *reversed(rows)],
            tip=True,
            pockets=[(h * 0.74, 28, 44, 6, 2), (23, 34, 25, 5, 4)],
        )
        for s, frame in ((-1, LEFT), (1, RIGHT)):
            box("Trim", (s * (w / 2 - 0.31), 0, h / 2), 59, h - 32, 0.4, 6, frame)
            print_mark(0, (s * w / 2, 0, h / 2), 22, 4, frame)
    model.part = "Backplate and pads"
    pads(w * 0.29, d * 0.27, 3, 11)
    keyhole((0, d / 2 - 1.7, h * 0.74))
    if not wired:
        for sx, sz in itertools.product((-1, 1), repeat=2):
            disk("Rubber", (sx * 27, 49.8, 85 + sz * 64), 4, 0.4, BACK)
        inlet((0, d / 2 - 3.8, 23), BACK)
    model.part = "Transducers"
    box("Trim", (0, 4, h / 2), w - 26, d - 37, h - 38, 17)
    driver((0, 9 - d / 2, h * 0.5), 45 if wired else 46, 82 if wired else 54)
    driver((0, 7 - d / 2, h * 0.8), 16, 16)
    disk("Recess", (0, 9 - d / 2, 38), 22, 9, FRONT)


def perforated_panel(mat, at, frame, outline, hole):
    xy = np.vstack((outline, hole))
    faces = earcut.triangulate_float64(xy, np.array([len(outline), len(xy)], dtype=np.uint32)).reshape(-1, 3)
    model.emit(mat, np.column_stack((xy, np.zeros(len(xy)))), (0, 0, 1), faces, xy * [1, -1], at, frame)


def port_face(mat, at, frame, outline, opening, center):
    """Pierced planar baffle with a flared lip and deep, dark reflex duct."""
    perforated_panel(mat, at, frame, outline, opening + center)
    rings = [
        (0, opening),
        (-0.6, opening * 0.95),
        (-2, opening * 0.88),
        (-6, opening * 0.82),
        (-14, opening * 0.78),
        (-37, opening * 0.76),
    ]
    loft("Trim", rings, at + frame[:, :2] @ center, frame, (False, "Recess"))


def reflex_sub(w, h, d, cone):
    sw3 = model.name == "SA-SW3"
    slim = model.name in ("SA-SW7", "SA-SW8")
    system = model.name == "HT-S60-SUB"
    # The slim subs' ports are on the LEFT, not on their broad cloth fronts.
    face, span, run = (LEFT, d, w) if slim else (FRONT, w, d)
    foot = 7 if slim else 5
    center = np.array([0, 1 if slim else 0, (h + foot) / 2])
    mat = "Black cloth" if sw3 or slim else "Punched steel"
    model.part = "Fabric shell" if slim or sw3 else "Cabinet and grille"
    edge = rect(
        span - (2 if slim else 0.2 if sw3 else 0), h - foot - (0.2 if slim else 0), 16 if sw3 else 6, 9
    )
    loft(
        mat if sw3 else "Satin",
        [(2.4 - run / 2, edge * 0.985), (4 - run / 2, edge), (run / 2 - 9, edge)],
        center,
        face,
        caps=(True, False),
    )
    # Stand the connector plate back from the cabinet lip.
    rear = center - face[:, 2] * run / 2
    loft(
        "Trim",
        [(2.45, edge * 0.985), (0.6, edge * 0.978), (0, edge * 0.96), (0, edge * 0.926), (2.5, edge * 0.92)],
        rear,
        face,
        (False, False),
    )
    front = center + face[:, 2] * run / 2
    loft("Trim", [(-9, edge), (-7, edge * 0.998), (-6, edge * 0.993)], front, face, caps=(False, False))
    loft(
        mat if not slim else "Satin",
        [(-6, edge * 0.993), (-3, edge * 0.993), (0, edge * 0.98)],
        front,
        face,
        caps=(False, False),
    )
    if slim:
        box(mat, (0, 1.2 - d / 2, h / 2 + foot / 2), w - 14, h - foot - 13, 2.2, 4, FRONT)
        opening = rect(59, 104, 28, 12)
    elif sw3:
        opening = oval(98, 98, 56)
    else:
        opening = rect(w * 0.75, 82, 39, 12)
    port_face(
        mat if not slim else "Satin",
        front,
        face,
        edge * 0.98,
        opening,
        [0, h * (0.26 if slim or sw3 else 0.22) - center[2]],
    )
    model.part = "Controls and isolation feet"
    pads(w / 2 - 27, d / 2 - 27, foot, 19)
    disk("Status", (w / 2 - 28, 0.12 - d / 2, 33 if slim else h - 41), 2, 0.24, FRONT)
    if slim:
        print_mark(0, (0, 0, h), 34, 6.3)
        link_button((w / 2 - 2.2, -20, 72), RIGHT)
        box("Recess", (w * 0.29, 0, 4.7), 74, 92, 1, 6, DOWN)
        inlet((w * 0.29, 0, 4.3), DOWN)
    elif system:
        # System 6's input electronics live on the sub, not the soundbar.
        back = d / 2 - 2.4
        box("Heat slots", (0, back, 298), 216, 112, 0.6, 7, BACK)
        box("Trim", (16, back + 0.5, 289), 183, 40, 0.65, 4, BACK)
        inlet((-68, back, 290), BACK)
        link_button((-46, back + 1, 290), BACK)
        hdmi((20, back + 1, 290))
        for x in (-6, 50, 73):
            box("Recess", (x, back + 1, 290), 14, 11, 1.8, 1, BACK)
        disk("Steel", (92, back + 1, 290), 5, 1.6, BACK)
    else:
        back = d / 2
        box("Trim", (0, back - 2.35, 43), 87, 61, 0.4, 6, BACK)
        inlet((0, back - 2, 46), BACK)
        link_button((0, back - 2.2, h * 0.53), BACK)
        if sw3:
            box("Rubber", (0, back - 2.25, 337), 112, 30, 0.5, 14, BACK, 10)
            for s, frame in ((-1, LEFT), (1, RIGHT)):
                print_mark(0, (s * w / 2, 0, h * 0.53), 32, 6, frame, True)
    model.part = "Transducers"
    driver((0, 9 - d / 2, h * 0.61), cone, cone)
    disk("Trim", (0, 48 - d / 2, h * 0.61), cone * 0.96, 34, FRONT, 36)


def sw9():
    model.part = "Opposed sealed chambers"
    for sign in (-1, 1):
        at = (0, sign * 98, 0)
        sheet = rect(390, 154, 6, 8)
        loft(
            "Black cloth",
            [(6, sheet * 0.985), (9, sheet), (397, sheet), (400, sheet * 0.985)],
            at,
            caps=("Trim", "Satin"),
        )
    model.part = "Bridges and base"
    box("Trim", (0, 0, 373), 369, 45, 33.8, 5)
    box("Satin", (0, 0, 48), 365, 45, 79, 6)
    box("Heat slots", (0, 0, 7), 306, 258, 4, 4)
    print_mark(0, (0, 0, 390), 36, 6.8)
    inlet((112, 0, 5), DOWN)
    pads(163, 143, 6, 20)
    link_button((-194.1, 66, 79), LEFT)
    disk("Status", (-194.9, 66, 65), 2, 0.2, LEFT)
    model.part = "Transducers"
    for s, frame in ((1, FRONT), (-1, BACK)):
        disk("Trim", (0, 22 * s, 222), 214, 6, frame, 48)
        driver((0, 14 * s, 222), 200, 200, frame)


def portable():
    model.part = "Fabric shell"
    body = rect(306, 123, 61, 16)
    loft(
        "Mist knit",
        [
            (18, body * 0.975),
            (20, body * 0.992),
            (22, body),
            (94, body),
            (96, body * 0.992),
            (97, body * 0.98),
        ],
        caps=("Pearl", False),
    )
    model.part = "Charging deck and controls"
    deck = rect(280, 97, 48, 16)
    perforated_panel("Pearl", (0, 0, 97), TOP, body * 0.98, deck)
    loft("Stone", [(97, deck), (96, deck * 0.99)], caps=(False, True))
    for s in (-1, 1):
        disk("Rubber", (92 * s, 0, 96.25), 23, 0.5, n=36)
        for y in (-4, 0, 4):
            disk("Gold", (92 * s, y, 96.65), 2, 0.32)
    # Shallow marks on the central strip remain visible between the docked pucks.
    power((-25, -32, 96.3), 6)
    for x in (-12, 0, 12, 24):
        box("Pearl", (x, -32, 96.2), 5, 0.7, 0.4)
    box("Pearl", (24, -32, 96.2), 0.7, 5, 0.4)
    disk("Pearl", (0, 1, 96.2), 11, 0.4)
    base = rect(276, 97, 48, 14)
    loft("Stone", [(0, base * 0.96), (2, base), (18, base)], pockets=[(9, 83, 13, 3, 6)])
    box("Steel", (-94, 48.25, 9), 10, 5, 0.5, 2, BACK)
    box("Recess", (-94, 48.38, 9), 8, 3, 0.4, 1, BACK)
    model.part = "Transducers"
    box("Stone", (0, 0, 58), 230, 77, 64, 28)
    for s, frame in ((-1, LEFT), (1, RIGHT)):
        driver((s * 72, -54, 58), 71, 49)
        driver((s * 139, 0, 58), 59, 50, frame, True)


def portable_rear():
    model.part = "Fabric shell"
    body = oval(122, 122, 64)
    loft(
        "Mist knit",
        [(3, body * 0.94), (5, body * 0.98), (7, body), (35, body), (38, body * 0.98), (39, body * 0.94)],
        tip=True,
    )
    model.part = "Charging contacts"
    disk("Stone", (0, 0, 2.5), 100, 3.8, n=48)
    disk("Rubber", (0, 0, 0.5), 88, 0.8, n=48)
    for y in (-4, 0, 4):
        disk("Gold", (0, y, 0.1), 2, 0.2, DOWN)
    model.part = "Transducers"
    disk("Trim", (0, 0, 19), 84, 18, n=48)
    driver((0, 0, 35), 60, 60, TOP)


if __name__ == "__main__":
    MODELS.mkdir(parents=True, exist_ok=True)
    for name, build in [
        ("HT-A9000", partial(theatre_bar, 650)),
        ("HT-A8000", partial(theatre_bar, 550)),
        ("HT-A7100", partial(compact_bar, 950, 125)),
        ("HT-A9M2-SPEAKER", quad),
        ("HT-A9M2-CONTROL", partial(electronics, 160, 56)),
        ("HT-A8", partial(compact_bar, 589, 165)),
        ("HT-A8-FRONT", tower),
        ("HT-B500", partial(compact_bar, 900, 100)),
        ("HT-B500-SUB", partial(reflex_sub, 192, 388, 400, 160)),
        ("HT-B600", partial(compact_bar, 950, 110)),
        ("HT-B600-SUB", partial(reflex_sub, 210, 388, 388, 160)),
        ("HT-S60", partial(compact_bar, 907, 90)),
        ("HT-S60-SUB", partial(reflex_sub, 275, 388, 388, 200)),
        ("HT-S60-REAR", partial(small_rear, 106, 216, 98)),
        ("HT-S60-AMP", partial(electronics, 175, 52)),
        ("HT-S2000", partial(compact_bar, 800, 124)),
        ("HT-AX7", portable),
        ("HT-AX7-REAR", portable_rear),
        ("HT-A9-SPEAKER", tower),
        ("HT-A9-CONTROL", partial(electronics, 150, 52)),
        ("SA-SW5", sw5),
        ("SA-SW3", partial(reflex_sub, 201, 382.5, 402, 160)),
        ("SA-SW7", partial(reflex_sub, 352, 358, 134, 130)),
        ("SA-SW8", partial(reflex_sub, 390, 400, 170, 200)),
        ("SA-SW9", sw9),
        ("SA-RS5", rs5),
        ("SA-RS3S", partial(small_rear, 100, 187, 100)),
        ("SA-RS8", tower),
        ("SA-RS9", tower),
    ]:
        model = Model(name)
        build()
        model.save()
