"""Independent checks of the exported static GLBs: layout, bounds, normals, indices and budget."""

import json
import struct
from pathlib import Path

import numpy as np

DIMENSIONS_MM = {"ht-a9000": (1300, 64, 113), "sa-sw5": (277, 409, 422), "sa-rs5": (145, 250, 134)}


def check(name, size):
    blob = Path(__file__).with_name(name + ".glb").read_bytes()
    magic, version, length, js_size, js_tag = struct.unpack_from("<4sIII4s", blob)
    assert (magic, version, length, js_tag) == (b"glTF", 2, len(blob), b"JSON")
    doc = json.loads(blob[20 : 20 + js_size])
    bin_size, bin_tag = struct.unpack_from("<I4s", blob, 20 + js_size)
    binary = memoryview(blob)[28 + js_size :]
    assert bin_tag == b"BIN\0" and bin_size == len(binary)
    assert len(doc["buffers"]) == 1 and "uri" not in doc["buffers"][0]
    assert 0 <= bin_size - doc["buffers"][0]["byteLength"] < 4
    assert not doc.get("extensionsRequired")
    assert doc["scenes"][doc["scene"]]["nodes"] == [0]
    nodes = doc["nodes"]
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
            assert np.all((cross * normals[idx].mean(1)).sum(1) > 0), mesh["name"]
            points.append(pos)
            tris += len(idx)
    vertices = np.vstack(points) * 1000
    w, h, d = size
    bounds = np.array([vertices.min(0), vertices.max(0)])
    np.testing.assert_allclose(bounds, [[-w / 2, 0, -d / 2], [w / 2, h, d / 2]], atol=0.001)
    assert 0 < tris < 50000
    print(
        f"{name}.glb: {len(blob):,} bytes | {tris:,} triangles | {prims} primitives | {w} x {h} x {d} mm | PASS"
    )


if __name__ == "__main__":
    for name, size in DIMENSIONS_MM.items():
        check(name, size)
