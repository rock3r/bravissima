"""Import the final GLBs into Blender and render a neutral studio contact set."""

import sys
from pathlib import Path

import bpy
from mathutils import Vector

REPO = Path(__file__).resolve().parents[2]
MODELS = REPO / "app/src/main/assets/models"
OUT = REPO / "docs/3d-models/previews"
OUT.mkdir(parents=True, exist_ok=True)
args = sys.argv[sys.argv.index("--") + 1 :] if "--" in sys.argv else []
quick = "quick" in args


def studio():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.render.engine = "CYCLES"
    scene.cycles.samples = 8 if quick else 18
    scene.cycles.max_bounces = 4
    scene.cycles.use_denoising = True
    scene.world = bpy.data.worlds.new("Studio")
    scene.world.use_nodes = True
    scene.world.node_tree.nodes["Background"].inputs[0].default_value = (0.52, 0.56, 0.63, 1)
    scene.world.node_tree.nodes["Background"].inputs[1].default_value = 0.56
    scene.view_settings.view_transform = "AgX"
    scene.view_settings.look = "AgX - Medium High Contrast"
    scene.render.image_settings.file_format = "PNG"
    scene.render.image_settings.color_mode = "RGB"
    scene.render.resolution_percentage = 50 if quick else 100
    bpy.ops.mesh.primitive_plane_add(size=200, location=(0, 0, -0.00015))
    mat = bpy.data.materials.new("Studio sweep")
    mat.use_nodes = True
    p = mat.node_tree.nodes["Principled BSDF"]
    p.inputs["Base Color"].default_value = (0.46, 0.48, 0.51, 1)
    p.inputs["Roughness"].default_value = 0.78
    bpy.context.object.data.materials.append(mat)
    for pos, power, w, h, color in [
        ((-1.4, -1.7, 1.9), 112, 1.35, 2.1, (1, 0.96, 0.91)),
        ((1.7, -0.6, 1.1), 54, 0.6, 1.9, (0.86, 0.92, 1)),
        ((-0.95, 1.45, 1.08), 78, 2, 0.56, (0.91, 0.96, 1)),
    ]:
        bpy.ops.object.light_add(type="AREA", location=pos)
        o = bpy.context.object
        o.rotation_euler = (-Vector(pos)).to_track_quat("-Z", "Y").to_euler()
        o.data.shape = "RECTANGLE"
        o.data.size = w
        o.data.size_y = h
        o.data.energy = power
        o.data.color = color
    bpy.ops.object.camera_add()
    scene.camera = bpy.context.object
    return scene


def load(name, loc=(0, 0, 0), yaw=0):
    bpy.ops.import_scene.gltf(filepath=str(MODELS / (name + ".glb")))
    root = next(o for o in bpy.context.selected_objects if not o.parent)
    root.location = loc
    root.rotation_euler.z = yaw
    return root


def render(name, cam, target, width, px, height, lens=0):
    scene = bpy.context.scene
    obj = scene.camera
    obj.location = cam
    obj.rotation_euler = (Vector(target) - Vector(cam)).to_track_quat("-Z", "Y").to_euler()
    obj.data.clip_start = 0.001
    obj.data.type = "PERSP" if lens else "ORTHO"
    obj.data.ortho_scale = width
    if lens:
        obj.data.lens = lens
    scene.render.resolution_x = px
    scene.render.resolution_y = height
    scene.render.filepath = str(OUT / (name + ".png"))
    bpy.ops.render.render(write_still=True)


def requested(key):
    return not set(args) - {"quick"} or key in args


if requested("bar"):
    studio()
    load("ht-a9000")
    render("ht-a9000", (-0.81, -2.4, 0.93), (0, 0, 0.03), 1.43, 2000, 480)
    render("ht-a9000-ports", (-0.58, 0.36, 0.065), (-0.37, 0.04, 0.026), 0.146, 1152, 704)
    render("ht-a9000-end", (0.9, -0.35, 0.25), (0.572, 0, 0.031), 0.252, 1200, 820)
if requested("sub"):
    studio()
    load("sa-sw5")
    render("sa-sw5", (1.2, -1.58, 0.87), (0, 0, 0.195), 0.635, 1300, 1300)
    render("sa-sw5-back", (-0.65, 1.7, 0.50), (0, 0, 0.20), 0.55, 1100, 1100)
if requested("rear"):
    studio()
    root = load("sa-rs5")
    render("sa-rs5", (0.80, -0.72, 0.536), (0, 0, 0.123), 0.35, 1200, 1350)
    render("sa-rs5-back", (0.34, 0.87, 0.41), (0, 0, 0.124), 0.34, 1050, 1200)
    for o in root.children:
        if "Fabric shell" in o.name or "Controls" in o.name:
            o.hide_render = True
    render("sa-rs5-drivers", (0.73, -0.84, 0.61), (0, 0, 0.121), 0.34, 1050, 1200)
if requested("group"):
    studio()
    load("ht-a9000", (0, -0.204, 0))
    load("sa-sw5", (-0.493, 0.126, 0))
    load("sa-rs5", (0.268, 0.036, 0), -0.27)
    load("sa-rs5", (0.482, 0.071, 0), 0.24)
    render("system", (0.98, -3.9, 1.49), (-0.024, 0.01, 0.135), 1.74, 2100, 1080)

# Product lineups, not room placement. Preserve true scale within each shot.
for name, width in [("ht-a8000", 1.24), ("ht-a7100", 1.10), ("ht-s2000", 0.92)]:
    if requested(name):
        studio()
        load(name)
        render(name, (-0.81, -2.4, 0.93), (0, 0, 0.03), width, 1600, 480)

for name in ("ht-b500", "ht-b600", "ht-s60"):
    if requested(name):
        studio()
        load(name, (0, -0.224, 0))
        load(name + "-sub", (-0.29, 0.08, 0), 0.24)
        if name == "ht-s60":
            load("ht-s60-amp", (-0.002, 0.016, 0))
            load("ht-s60-rear", (0.174, 0.03, 0), -0.26)
            load("ht-s60-rear", (0.34, 0.05, 0), 0.16)
        render(name, (0.72, -3.9, 1.48), (0, 0.01, 0.192), 1.32, 1500, 810)

for name, spacing in [("ht-a9m2", 0.332), ("ht-a9", 0.203)]:
    if requested(name):
        studio()
        for i in (-1.5, -0.5, 0.5, 1.5):
            load(name + "-speaker", (spacing * i, 0, 0), -0.17 * i)
        load(name + "-control", (0, -0.189, 0))
        render(name, (0.8, -3.5, 1.2), (0, -0.03, 0.13), 4.8 * spacing, 1600, 870)

if requested("ht-a8"):
    studio()
    load("ht-a8", (0, -0.1, 0))
    for i in (-1, 1):
        load("ht-a8-front", (0.42 * i, 0.03, 0), -0.19 * i)
    render("ht-a8", (0.62, -3.9, 1.4), (0, 0, 0.138), 1.2, 1600, 760)

if requested("ht-ax7"):
    studio()
    load("ht-ax7")
    for s in (-1, 1):
        load("ht-ax7-rear", (0.092 * s, -0.145, 0))
    render("ht-ax7", (0.65, -2, 1.32), (0, -0.048, 0.043), 0.48, 1360, 820)

for name, height, width in [
    ("sa-sw3", 0.3825, 0.61),
    ("sa-sw7", 0.358, 0.565),
    ("sa-sw8", 0.4, 0.64),
    ("sa-sw9", 0.4, 0.71),
    ("sa-rs3s", 0.187, 0.26),
    ("sa-rs8", 0.202, 0.29),
    ("sa-rs9", 0.286, 0.407),
]:
    if requested(name):
        studio()
        load(name)
        angle = -2.05 if name in ("sa-sw7", "sa-sw8", "sa-sw9") else 1.14
        render(name, (angle, -1.7, 1.03), (0, 0, height * 0.48), width, 980, 980)
