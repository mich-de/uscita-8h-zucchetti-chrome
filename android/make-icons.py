#!/usr/bin/env python3
"""Icona launcher PNG per densita' legacy: orologio teal su blu notte, lancetta ambra."""
from PIL import Image, ImageDraw
import os

ROOT = os.path.dirname(os.path.abspath(__file__))
SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
NAVY = (20, 33, 61, 255)
TEAL = (14, 124, 123, 255)
CREAM = (255, 243, 220, 255)
AMBER = (242, 194, 48, 255)

for density, size in SIZES.items():
    s = size * 4  # supersampling
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, s - 1, s - 1], radius=int(s * 0.22), fill=NAVY)
    cx = cy = s / 2
    r_out, r_in = s * 0.34, s * 0.265
    d.ellipse([cx - r_out, cy - r_out, cx + r_out, cy + r_out], fill=TEAL)
    d.ellipse([cx - r_in, cy - r_in, cx + r_in, cy + r_in], fill=NAVY)
    w = max(4, int(s * 0.045))
    d.line([cx, cy, cx, cy - r_in * 0.78], fill=CREAM, width=w)          # lancetta ore su
    d.line([cx, cy, cx + r_in * 0.72, cy], fill=AMBER, width=w)          # lancetta minuti
    hub = s * 0.045
    d.ellipse([cx - hub, cy - hub, cx + hub, cy + hub], fill=CREAM)
    img = img.resize((size, size), Image.LANCZOS)
    out_dir = os.path.join(ROOT, "res", "mipmap-" + density)
    os.makedirs(out_dir, exist_ok=True)
    img.save(os.path.join(out_dir, "ic_launcher.png"))
    print("icona", density, size)
