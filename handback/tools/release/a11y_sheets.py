#!/usr/bin/env python3
"""Downscaled contact sheets of the accessibility captures (the full-size PNGs stay local, git-ignored)."""
import glob, os
from PIL import Image, ImageDraw

ROOT = os.path.join(os.path.dirname(__file__), "..", "..", "evidence", "a11y")
ORDER = ["home", "restore", "mark", "item-chairs", "item-signs", "compare-wipe", "handover", "close", "settings"]
W = 240

for d in sorted(p for p in glob.glob(os.path.join(ROOT, "*")) if os.path.isdir(p)):
    shots = [os.path.join(d, f"{n}.png") for n in ORDER if os.path.exists(os.path.join(d, f"{n}.png"))]
    if not shots:
        continue
    ims = []
    for s in shots:
        im = Image.open(s).convert("RGB")
        ims.append(im.resize((W, round(im.height * W / im.width)), Image.LANCZOS))
    h = max(i.height for i in ims) + 28
    sheet = Image.new("RGB", (W * len(ims) + 8 * (len(ims) + 1), h + 8), (244, 241, 234))
    dr = ImageDraw.Draw(sheet)
    for k, (im, s) in enumerate(zip(ims, shots)):
        x = 8 + k * (W + 8)
        sheet.paste(im, (x, 8))
        dr.text((x, h - 14), os.path.basename(s)[:-4], fill=(23, 43, 48))
    out = d + "-sheet.jpg"
    sheet.save(out, quality=78, optimize=True)
    print(out, os.path.getsize(out) // 1024, "KB")
