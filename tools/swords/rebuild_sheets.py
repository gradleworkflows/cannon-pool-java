"""Keep only the wanted cells of a plates layout and repack them into new, fuller sheets:
python3 rebuild_sheets.py work_dir out_dir prefix id,id,...   (cells are copied pixel for pixel; new sheets are <prefix>_1.jpg ...)"""
import sys, os, json, math
import numpy as np, cv2
work, out, pre, keep = sys.argv[1], sys.argv[2], sys.argv[3], set(sys.argv[4].split(","))
lay = json.load(open(os.path.join(work, "plates_layout.json"))); CW, CH = lay["cell"]; GUT = 16; COLS, ROWS = 6, 6; PER = COLS * ROWS
cells = []
for sh in lay["sheets"]:
    im = cv2.imread(os.path.join(work, sh["file"]))
    for c in sh["cells"]:
        if c["id"] in keep: cells.append((c, im[c["y"]:c["y"] + c["h"], c["x"]:c["x"] + c["w"]].copy()))
os.makedirs(out, exist_ok=True); new = {"cell": lay["cell"], "sheets": []}
SW = COLS * (CW + GUT) + GUT; SH = ROWS * (CH + 0 + GUT) + GUT
if cells: SH = ROWS * (cells[0][1].shape[0] + GUT) + GUT; CH = cells[0][1].shape[0]
for s in range(math.ceil(len(cells) / PER)):
    sheet = np.full((SH, SW, 3), 60, np.uint8); lst = []
    for k, (c, img) in enumerate(cells[s * PER:(s + 1) * PER]):
        x = GUT + (k % COLS) * (CW + GUT); y = GUT + (k // COLS) * (CH + GUT); sheet[y:y + img.shape[0], x:x + img.shape[1]] = img
        d = dict(c); d.update(x=x, y=y, img=[x + (c["img"][0] - c["x"]), y + (c["img"][1] - c["y"]), c["img"][2], c["img"][3]]); lst.append(d)
    f = "%s_%d.jpg" % (pre, s + 1); cv2.imwrite(os.path.join(out, f), sheet, [cv2.IMWRITE_JPEG_QUALITY, 88]); new["sheets"].append({"file": f, "size": [SW, SH], "cells": lst})
json.dump(new, open(os.path.join(out, "plates_layout.json"), "w")); print(len(cells), "cells,", len(new["sheets"]), "sheets", SW, "x", SH)
