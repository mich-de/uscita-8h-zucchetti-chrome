#!/usr/bin/env python3
"""Genera le icone PNG dell'estensione (richiede Pillow)."""
import os
from PIL import Image, ImageDraw

base = os.path.join(os.path.dirname(os.path.abspath(__file__)), "icons")
os.makedirs(base, exist_ok=True)
for s in (16, 32, 48, 128):
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for y in range(s):
        t = y / s
        d.line([(0, y), (s, y)], fill=(int(245 - 6*t), int(158 - 90*t), int(11 + 57*t), 255))
    mask = Image.new("L", (s, s), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, s-1, s-1], radius=s//4, fill=255)
    img.putalpha(mask)
    d = ImageDraw.Draw(img)
    c, r, w = s/2, s*0.31, max(2, s//14)
    d.ellipse([c-r, c-r, c+r, c+r], outline=(255, 255, 255, 255), width=w)
    d.line([c, c, c, c-r*0.62], fill=(255, 255, 255, 255), width=w)
    d.line([c, c, c+r*0.55, c+r*0.25], fill=(255, 255, 255, 255), width=w)
    img.save(os.path.join(base, f"icon{s}.png"))
print("icons ok")
