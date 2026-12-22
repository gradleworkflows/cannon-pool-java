#!/usr/bin/env python3
"""make_sheets.py - step 1. Puts all the original photos on a few big sheets so you can remove the backgrounds in one go.
Needs: sudo apt install python3-pil python3-numpy

  python3 make_sheets.py <photos folder> <output folder> [--width 6000] [--max-height 9000]

Writes <output>/sheet_1.png, sheet_2.png ... (photos at FULL size on a no gaps: each photo is extended 40 px on every side by copying its own edge pixels,
so its background runs on and merges with the next photo's (the removal tool sees one continuous background)) and <output>/layout.json.
Remove the background of each sheet (keep the sword, make everything else transparent) and save it as PNG with the SAME file name
into a new folder, e.g. cleaned/sheet_1.png. Do not move, crop or resize the sheets. Then run cut_sheets.py."""
import sys, os, json
import numpy as np
from PIL import Image
Image.MAX_IMAGE_PIXELS = None
PAD = 40; FILL = (128, 128, 128)

def main():
    a = sys.argv[1:]
    if len(a) < 2: print(__doc__); return
    src, out = a[0], a[1]; W, MH = 6000, 9000
    for i in range(2, len(a)):
        if a[i] == "--width": W = int(a[i + 1])
        if a[i] == "--max-height": MH = int(a[i + 1])
    os.makedirs(out, exist_ok=True)
    files = sorted(f for f in os.listdir(src) if f.lower().endswith((".jpg", ".jpeg", ".png")))
    ims = []
    for f in files:
        w, h = Image.open(os.path.join(src, f)).size; ims.append((h, f, w))
    ims.sort(reverse=True)                                   # tall first: tidy shelves
    sheets = []; cur = []; x = y = rowh = 0
    for h, f, w in ims:
        cw, ch = w + 2 * PAD, h + 2 * PAD
        if cw > W: print("photo", f, "is wider than --width, raise --width"); return
        if x + cw > W: x = 0; y += rowh; rowh = 0
        if y + ch > MH and cur: sheets.append((cur, y)); cur = []; x = 0; y = 0; rowh = 0
        cur.append({"file": f, "x": x + PAD, "y": y + PAD, "w": w, "h": h}); x += cw; rowh = max(rowh, ch)
    if cur: sheets.append((cur, y + rowh))
    lay = []
    for n, (cells, _) in enumerate(sheets, 1):
        H = max(c["y"] + c["h"] for c in cells) + PAD
        im = Image.new("RGB", (W, H), FILL)
        for c in cells:
            a = np.pad(np.asarray(Image.open(os.path.join(src, c["file"])).convert("RGB")), ((PAD, PAD), (PAD, PAD), (0, 0)), mode="edge")
            im.paste(Image.fromarray(a), (c["x"] - PAD, c["y"] - PAD))
        name = "sheet_%d.png" % n; im.save(os.path.join(out, name)); lay.append({"sheet": name, "size": [W, H], "cells": cells})
        print(name, W, "x", H, len(cells), "photos")
    json.dump({"sheets": lay}, open(os.path.join(out, "layout.json"), "w"), indent=1)
    print("Now remove the backgrounds, save the results as PNG with the same names in a new folder, then run cut_sheets.py")
main()
