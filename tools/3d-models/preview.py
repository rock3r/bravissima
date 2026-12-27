"""Import the final GLBs into Blender and render a neutral studio contact set."""

import sys
from pathlib import Path

import bpy
from mathutils import Vector

ROOT = Path(__file__).resolve().parent
OUT = ROOT / "previews"
OUT.mkdir(exist_ok=True)
args = sys.argv[sys.argv.index("--") + 1 :] if "--" in sys.argv else []
quick = "quick" in args


def studio():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    scene = bpy.context.scene
    scene.render.engine = "CYCLES"
    scene.cycles.samples = 4 if quick else 18
    scene.cycles.max_bounces = 4
    scene.cycles.use_denoising = True
    scene.world = bpy.data.worlds.new("Studio")
    scene.world.use_nodes = True
    scene.world.node_tree.nodes["Background"].inputs[0].default_value = (0.52, 0.56, 0.63, 1)
    scene.world.node_tree.nodes["Background"].inputs[1].default_value = 0.56
    scene.view_settings.view_transform = "AgX"
    scene.view_settings.look = "AgX - Medium High Contrast"
    scene.render.image_settings.file_format = "PNG"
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
    bpy.ops.import_scene.gltf(filepath=str(ROOT / (name + ".glb")))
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
