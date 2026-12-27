"""Independent checks of the exported static GLBs: layout, bounds, normals, indices and budget."""

import json
import struct
from pathlib import Path

import numpy as np

REPO = Path(__file__).resolve().parents[2]
MODELS = REPO / "app/src/main/assets/models"

# Independent expected vertex bounds, in Sony W x H x D order (see docs/3d-models.md).
DIMENSIONS_MM = {
    "ht-a9000": (1300, 64, 113),
    "ht-a8000": (1100, 64, 113),
    "ht-a7100": (950, 64, 125),
    "ht-a9m2-speaker": (289, 306, 129),
    "ht-a9m2-control": (160, 56, 160),
    "ht-a8": (589, 64, 165),
    "ht-a8-front": (160, 337, 165),
    "ht-b500": (900, 64, 100),
    "ht-b500-sub": (192, 388, 400),
    "ht-b600": (950, 64, 110),
    "ht-b600-sub": (210, 388, 388),
    "ht-s60": (907, 64, 90),
    "ht-s60-sub": (275, 388, 388),
    "ht-s60-rear": (106, 216, 98),
    "ht-s60-amp": (175, 52, 175),
    "ht-s2000": (800, 64, 124),
    "ht-ax7": (306, 97, 123),
    "ht-ax7-rear": (122, 39, 122),
    "ht-a9-speaker": (160, 313, 147),
    "ht-a9-control": (150, 52, 150),
    "sa-sw5": (277, 409, 422),
    "sa-sw3": (201, 382.5, 402),
    "sa-sw7": (352, 358, 134),
    "sa-sw8": (390, 400, 170),
    "sa-sw9": (390, 400, 350),
    "sa-rs5": (145, 250, 134),
    "sa-rs3s": (100, 187, 100),
    "sa-rs8": (116, 202, 116),
    "sa-rs9": (154, 286, 154),
}


def check(name, size):
    blob = (MODELS / (name + ".glb")).read_bytes()
    magic, version, length, js_size, js_tag = struct.unpack_from("<4sIII4s", blob)
    assert (magic, version, length, js_tag) == (b"glTF", 2, len(blob), b"JSON")
    doc = json.loads(blob[20 : 20 + js_size])
    bin_size, bin_tag = struct.unpack_from("<I4s", blob, 20 + js_size)
    binary = memoryview(blob)[28 + js_size :]
    assert bin_tag == b"BIN\0" and bin_size == len(binary)
    assert len(doc["buffers"]) == 1 and "uri" not in doc["buffers"][0]
    assert 0 <= bin_size - doc["buffers"][0]["byteLength"] < 4
    assert doc["asset"]["version"] == "2.0" and not doc.get("extensionsRequired")
    assert doc["scenes"][doc["scene"]]["nodes"] == [0]
    nodes = doc["nodes"]
    assert nodes[0]["name"].lower() == name
    assert [nodes[i]["mesh"] for i in nodes[0]["children"]] == list(range(len(doc["meshes"])))
    assert all(not set(node).intersection(("scale", "rotation", "translation", "matrix")) for node in nodes)
    for img in doc["images"]:
        view = doc["bufferViews"][img["bufferView"]]
        start = view["byteOffset"]
        assert "uri" not in img and binary[start : start + 8] == b"\x89PNG\r\n\x1a\n"
        assert max(struct.unpack_from(">II", binary, start + 16)) <= 256

    def read(index):
        a = doc["accessors"][index]
        v = doc["bufferViews"][a["bufferView"]]
        dtype = {5123: "<u2", 5126: "<f4"}[a["componentType"]]
        components = {"SCALAR": 1, "VEC2": 2, "VEC3": 3}[a["type"]]
        data = np.frombuffer(binary, dtype, count=a["count"] * components, offset=v["byteOffset"])
        assert np.isfinite(data).all() and data.nbytes == v["byteLength"]
        return data.reshape(-1, components)

    points = []
    tris = 0
    prims = 0
    for mesh in doc["meshes"]:
        for p in mesh["primitives"]:
            prims += 1
            assert p.get("mode", 4) == 4
            idx = read(p["indices"]).reshape(-1, 3)
            pos = read(p["attributes"]["POSITION"]).astype("float64")
            normals = read(p["attributes"]["NORMAL"])
            assert len(normals) == len(pos) and np.allclose(np.linalg.norm(normals, axis=1), 1)
            assert idx.max() < len(pos) and idx.dtype == np.dtype("<u2")
            material = doc["materials"][p["material"]]["pbrMetallicRoughness"]
            if "baseColorTexture" in material:
                assert read(p["attributes"]["TEXCOORD_0"]).shape == (len(pos), 2)
            a, b, c = pos[idx].transpose((1, 0, 2))
            cross = np.cross(b - a, c - a)
            assert np.all((cross[:, None] * normals[idx]).sum(2) > 0), mesh["name"]
            points.append(pos)
            tris += len(idx)
    vertices = np.vstack(points) * 1000
    w, h, d = size
    bounds = np.array([vertices.min(0), vertices.max(0)])
    np.testing.assert_allclose(bounds, [[-w / 2, 0, -d / 2], [w / 2, h, d / 2]], atol=0.001)
    assert 0 < tris <= 25000
    print(
        f"{name}.glb: {len(blob):,} bytes | {tris:,} triangles | {prims} primitives | {w} x {h} x {d} mm | PASS"
    )


if __name__ == "__main__":
    found = {f.stem for f in MODELS.glob("*.glb")}
    assert found == DIMENSIONS_MM.keys(), found.symmetric_difference(DIMENSIONS_MM)
    for name, size in DIMENSIONS_MM.items():
        check(name, size)
