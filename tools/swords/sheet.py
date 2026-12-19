"""Step 2. Build numbered contact sheets for background removal.
python3 sheet.py cc0_swords swords_work [n_sheets=4]
Output: swords_work/sheet_1.png .. sheet_N.png (+ layout.json).  Remove the backgrounds on these PNGs
(keep them the same size, keep the transparency) and send them back; split.py cuts them apart.
Every tile has a flat grey cell, a gutter and the number under it, so cells never touch."""
import sys, os, json, math
import numpy as np, cv2

SRC, WORK = sys.argv[1], sys.argv[2]
N = int(sys.argv[3]) if len(sys.argv) > 3 else 4
items = json.load(open(os.path.join(WORK, "intake.json")))
per = math.ceil(len(items) / N)
COLS = 4
rows = math.ceil(per / COLS)
CW, CH, GUT, LAB = 640, 300, 24, 34       # cell, gutter, label strip
SW = COLS * (CW + GUT) + GUT
SH = rows * (CH + LAB + GUT) + GUT
layout = {"sheets": [], "cell": [CW, CH]}
for s in range(N):
    part = items[s * per:(s + 1) * per]
    if not part: break
    sheet = np.full((SH, SW, 3), 90, np.uint8)
    cells = []
    for i, it in enumerate(part):
        r, c = divmod(i, COLS)
        x0 = GUT + c * (CW + GUT); y0 = GUT + r * (CH + LAB + GUT)
        im = cv2.imread(os.path.join(SRC, it["file"]))
        h, w = im.shape[:2]
        k = min(CW / w, CH / h)
        im = cv2.resize(im, (max(1, int(w * k)), max(1, int(h * k))), interpolation=cv2.INTER_AREA)
        ih, iw = im.shape[:2]
        sheet[y0:y0 + CH, x0:x0 + CW] = 128
        ox, oy = x0 + (CW - iw) // 2, y0 + (CH - ih) // 2
        sheet[oy:oy + ih, ox:ox + iw] = im
        cv2.putText(sheet, it["id"], (x0 + 4, y0 + CH + 26), cv2.FONT_HERSHEY_SIMPLEX, 0.9, (255, 255, 255), 2, cv2.LINE_AA)
        cells.append({"id": it["id"], "x": x0, "y": y0, "w": CW, "h": CH, "scale": k, "img": [ox, oy, iw, ih]})
    name = f"sheet_{s + 1}.png"
    cv2.imwrite(os.path.join(WORK, name), sheet)
    layout["sheets"].append({"file": name, "size": [SW, SH], "cells": cells})
    print(name, SW, "x", SH, len(part), "swords")
json.dump(layout, open(os.path.join(WORK, "layout.json"), "w"), indent=1)
