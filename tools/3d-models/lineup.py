"""Assemble the studio renders without requiring Pillow in Blender's Python."""

from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

PREVIEWS = Path(__file__).resolve().parents[2] / "docs/3d-models/previews"
font = Path("/System/Library/Fonts/Supplemental/Arial Bold.ttf")
face = ImageFont.truetype(str(font) if font.exists() else "DejaVuSans-Bold.ttf", 23)
rows = [
    ("ht-a9000", "ht-a8000", "ht-a7100"),
    ("ht-b500", "ht-b600", "ht-s60"),
    ("ht-a9m2", "ht-a9", "ht-a8"),
    ("ht-s2000", "ht-ax7", "system"),
    ("sa-sw3", "sa-sw5", "sa-sw7", "sa-sw8", "sa-sw9"),
    ("sa-rs3s", "sa-rs5", "sa-rs8", "sa-rs9"),
]
# Keep the documentation compact without banding the dark cabinet gradients.
for row in [*rows, ("ht-a9000-ports", "ht-a9000-end", "sa-sw5-back", "sa-rs5-back", "sa-rs5-drivers")]:
    for name in row:
        path = PREVIEWS / (name + ".png")
        with Image.open(path) as image:
            if image.mode == "RGB":
                image.quantize(method=Image.Quantize.MAXCOVERAGE).save(path, optimize=True)

sheet = Image.new("RGB", (1800, len(rows) * 360), "#18191d")
draw = ImageDraw.Draw(sheet)
for i, row in enumerate(rows):
    width = sheet.width // len(row)
    for j, name in enumerate(row):
        x, y = j * width, i * 360
        im = Image.open(PREVIEWS / (name + ".png")).convert("RGB")
        im.thumbnail((width - 12, 304), Image.Resampling.LANCZOS)
        dx, dy = width - 12 - im.width, 304 - im.height
        padding = ((dy // 2, dy - dy // 2), (dx // 2, dx - dx // 2), (0, 0))
        tile = Image.fromarray(np.pad(np.asarray(im), padding, mode="edge"))
        sheet.paste(tile, (x + 6, y + 6))
        title = name.upper() if name != "system" else "HT-A9000 + SA-SW5 + SA-RS5"
        draw.text((x + 15, y + 322), title, font=face, fill="#ececef")
sheet.quantize(method=Image.Quantize.MAXCOVERAGE).save(PREVIEWS / "lineup.png", optimize=True)
