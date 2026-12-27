# Sony BRAVIA Theatre Bar 9 system — display assets

> Runtime location: `app/src/main/assets/models/{ht-a9000,sa-sw5,sa-rs5}.glb`. Generators and validation scripts live in `tools/3d-models/`. Rendered in Bravissima by Filament (`SoundbarScene.kt`).

[System preview](previews/system.png) · [Bar controls](previews/ht-a9000-end.png) · [HDMI bay](previews/ht-a9000-ports.png) · [Rear speaker cutaway](previews/sa-rs5-drivers.png)

These are independently modeled product visualizations, not Sony CAD. **Only the three GLBs are needed at runtime.** Each uses metres, right-handed **+Y up, +Z forward**, +X to the right as viewed from the front. The root is at the center of the bounding footprint on the support plane: X = Z = 0, bottom Y = 0. No rotation or scale is baked into the node transforms. Use `sa-rs5.glb` **twice**, with each front pointed toward the listening position. The group render is a product lineup at common scale, not a room layout.

| File | Product | Sony W × H × D (mm) | Triangles | Primitives | Bytes |
|---|---|---:|---:|---:|---:|
| [ht-a9000.glb](ht-a9000.glb) | BRAVIA Theatre Bar 9 | 1300 × 64 × 113 | 11,394 | 20 | 360,496 |
| [sa-sw5.glb](sa-sw5.glb) | Wireless subwoofer | 277 × 409 × 422 | 6,808 | 17 | 240,708 |
| [sa-rs5.glb](sa-rs5.glb) | Wireless rear, **one unit** | 145 × 250 × 134 | 7,480 | 22 | 262,856 |

Sony's dimensions are nominal. The exported vertex bounds match those values, including the small pads, without cables, mounting hardware or accessory risers. A bar, sub and two rears total 33,162 triangles, including the hidden driver geometry.

## Compatibility and observed details

[Sony Japan's compatibility matrix](https://www.sony.jp/home-theater/related_chart/) marks **both SA-SW5 and SA-RS5 compatible with HT-A9000**. Its Bar 9 row also lists SA-SW3, SA-SW7, SA-SW8 and SA-SW9; the latter three have a separate dual-subwoofer marking. SW5 is a supported pairing, not the only or newest option. Sony's SW5 and RS5 pages both show Bar 9 combinations. The [English installation guide](https://helpguide.sony.net/ht/208283c/v1/en/contents/013_Using_with_the_Optional_Speakers.html) describes rear placement.

- **HT-A9000:** [Sony specifications](https://www.sony.jp/home-theater/products/HT-A9000/spec/) · [English dimensions, model YY2083C](https://helpguide.sony.net/ht/208283c/v1/en/contents/200_Specifications.html) · [controls and jacks](https://helpguide.sony.net/ht/208283c/v1/en/contents/003_Bar_Speaker.html) · [indicator states](https://helpguide.sony.net/ht/208283c/v1/en/contents/005_About_the_Indicators.html) · [product gallery](https://www.sony.jp/home-theater/products/HT-A9000/) ([corner](https://sony.scene7.com/is/image/sonyglobalsolutions/HT-A9000_CloseUP?wid=2400), [top](https://sony.scene7.com/is/image/sonyglobalsolutions/HT-A9000_top?wid=2400), [HDMI](https://sony.scene7.com/is/image/sonyglobalsolutions/HT-A9000_rear_A?wid=2400), [AC](https://sony.scene7.com/is/image/sonyglobalsolutions/HT-A9000_rear_B?wid=2400), [cutaway](https://sony.scene7.com/is/image/sonyglobalsolutions/HT-A9000_skeleton?wid=2400)). Rounded front returns, fixed cloth over the front, ends and top, thin rear rail and five pad positions across the width. Sony shows **one power control on the right end**, not a top touch strip. The white main indicator represents TV input; the secondary indicator and IR window are dark. Separate wells house the downward AC inlet and stacked, sideways HDMI IN, TV eARC/ARC and S-CENTER OUT; the service socket faces down. The internal layout represents 13 active speakers plus two passive radiators. The 64 mm cabinet is the standard version, not Sony's 76.2 mm raised-foot configuration.
- **SA-SW5:** [Sony specifications](https://www.sony.jp/home-theater/products/SA-SW5/spec.html) · [product page](https://www.sony.jp/home-theater/products/SA-SW5/) · [size view](https://www.sony.jp/products/picture/SA-SW5_size.jpg) · [front](https://www.sony.jp/products/picture/SA-SW5_front.jpg) · [side](https://www.sony.jp/products/picture/SA-SW5_side.jpg) · [back](https://www.sony.jp/products/picture/SA-SW5_rear.jpg) · [cutaway](https://www.sony.jp/products/picture/SA-SW5_skelton.jpg). The narrow face is forward. Rounded cloth cabinet, glossy lower frame with actual openings on all four sides, four isolation feet, recessed control and AC panels. A 180 mm forward driver and downward passive radiator sit inside. The openings are not a single front bass-reflex port.
- **SA-RS5:** [Sony specifications](https://www.sony.jp/home-theater/products/SA-RS5/spec.html) · [product page](https://www.sony.jp/home-theater/products/SA-RS5/) · [top](https://www.sony.jp/products/picture/SA-RS5_top.jpg) · [mount](https://www.sony.jp/products/picture/SA-RS5_terminal.jpg) · [bottom](https://www.sony.jp/products/picture/SA-RS5_bottom.jpg) · [driver diagram](https://www.sony.jp/products/picture/original_SA-RS5_enebled.jpg). Cylindrical wrap with a flattened rear chord, rounded heel, metal grille, power/OPTIMIZE pad, exposed mounting plate and underside DC/link detail. Front 70 × 82 mm woofer and 14 mm tweeter, **46 × 54 mm up-firing driver and two passive side radiators**, not powered side drivers. The front cloth is uninterrupted as in the unlit product photos.

## Rendering and limits

- Core glTF 2.0 metallic-roughness, indexed triangles with 16-bit indices, explicit normals, static meshes grouped by assembly and material. No external files, required extensions, compression decoders, scene lights or cameras. The procedural weave, metal perforations, rear ribbing and small print use embedded PNGs no larger than 256 × 128. Only lettering uses alpha masking. Use environment lighting in Filament so the dark finishes and glossy base remain distinct.
- Fixed grilles are opaque like Sony's exterior photos. `Transducers` is a separate mesh node on each unit; `Fabric shell` covers it. The RS5 cutaway preview hides the shell and control assembly for inspection. Interior baffles are schematic, not an engineering teardown. Radii, driver offsets and angles, LED locations and states, button legends, lettering, connector detailing, seams and optical finishes are photo-based approximations. Fine holes are represented by shading rather than thousands of cutouts. Not suitable for mounting templates or mechanical clearances.
- [Bar](previews/ht-a9000.png), [end](previews/ht-a9000-end.png), [ports](previews/ht-a9000-ports.png), [sub](previews/sa-sw5.png), [sub back](previews/sa-sw5-back.png), [rear speaker](previews/sa-rs5.png), [rear back](previews/sa-rs5-back.png), [rear drivers](previews/sa-rs5-drivers.png) and [lineup](previews/system.png) are Blender Cycles renders of the exported GLBs. They are not reference photos or Android screenshots.

## Rebuild and verification

`generate.py` writes the assets directly. `validate.py` independently reads their JSON and BIN chunks, checks buffer data, indexed winding against unit normals, embedded images, bounds, pivots and triangle budgets. `preview.py` imports the GLBs into Blender. From this directory with a Python virtual environment active:

```sh
python -m pip install numpy pillow mapbox-earcut
python generate.py
python validate.py
blender -b --factory-startup --python-exit-code 1 -P preview.py
```

Built with Python 3.13, NumPy 2.5.5, Pillow 13.0.0, mapbox-earcut 2.1.0 and Blender 4.1.1. Lettering uses local macOS Times New Roman Bold / Arial Bold or DejaVu Serif Bold / Sans Bold as fallbacks; substitutions can change the print and file sizes. The supplied binaries also passed the Khronos `gltf-validator` 2.0.0-dev.3.10 with **zero errors, warnings, infos or hints**. No Android device or Filament runtime was used for testing.
