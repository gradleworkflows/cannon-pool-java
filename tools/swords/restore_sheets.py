"""Restore first, then sheet.  python3 restore_sheets.py cc0_swords swords_work [n_sheets=4] [--bg 0,200,0]
For every kept photo (intake.json): cut the swords out (autocut), stand them upright, colour them by part,
then lay them on ONE flat background colour (default bright green, a colour no sword has) in numbered sheets.
You remove that background (a magic-wand/colour select is enough) and send the sheets back; split.py cuts them apart.
Photos with a busy background (autocut finds no sword) are listed in swords_work/manual.txt: send them to me separately."""
import sys, os, json, math, subprocess
import numpy as np, cv2
SRC, WORK = sys.argv[1], sys.argv[2]
N = int(sys.argv[3]) if len(sys.argv) > 3 and sys.argv[3].isdigit() else 4
BG = (0, 200, 0)
if "--bg" in sys.argv: BG = tuple(int(v) for v in sys.argv[sys.argv.index("--bg") + 1].split(","))
HERE = os.path.dirname(os.path.abspath(__file__))
items = json.load(open(os.path.join(WORK, "intake.json")))
for d in ("cut", "upright", "colour"):
    os.makedirs(os.path.join(WORK, d), exist_ok=True)
if "--sheets-only" in sys.argv:
    src_of = json.load(open(os.path.join(WORK, "restored_src.json"))); manual = []
else:
    src_of, manual, nxt = {}, [], 1
    for it in items:
        r = subprocess.run([sys.executable, os.path.join(HERE, "autocut.py"), os.path.join(SRC, it["file"]), WORK, str(nxt)], capture_output=True, text=True)
        n = int(r.stdout.split()[0]) if r.stdout.strip() and r.stdout.split()[0].isdigit() else 0
        if n == 0: manual.append(it["file"]); continue
        for k in range(nxt, nxt + n): src_of["S%03d" % k] = it["file"]
        nxt += n
    open(os.path.join(WORK, "manual.txt"), "w").write("\n".join(manual))
    subprocess.run([sys.executable, os.path.join(HERE, "normalize.py"), WORK], check=True)
    subprocess.run([sys.executable, os.path.join(HERE, "colorize.py"), WORK], check=True)
    json.dump(src_of, open(os.path.join(WORK, "restored_src.json"), "w"), indent=1)
ids = sorted(src_of)
CW, CH, GUT, LAB, COLS = 230, 640, 20, 34, 10
if "--per" in sys.argv: N = math.ceil(len(ids) / int(sys.argv[sys.argv.index("--per") + 1]))
per = math.ceil(len(ids) / N); rows = math.ceil(per / COLS)
SW = COLS * (CW + GUT) + GUT; SH = rows * (CH + LAB + GUT) + GUT
lay = {"sheets": [], "bg": BG}
for s in range(N):
    part = ids[s * per:(s + 1) * per]
    if not part: break
    sheet = np.zeros((SH, SW, 3), np.uint8); sheet[:] = (60, 60, 60)
    cells = []
    for i, sid in enumerate(part):
        r, c = divmod(i, COLS); x0 = GUT + c * (CW + GUT); y0 = GUT + r * (CH + LAB + GUT)
        im = cv2.imread(os.path.join(WORK, "colour", sid + ".png"), cv2.IMREAD_UNCHANGED)
        h, w = im.shape[:2]; k = min((CW - 6) / w, (CH - 6) / h)
        im = cv2.resize(im, (max(1, int(w * k)), max(1, int(h * k))), interpolation=cv2.INTER_AREA)
        ih, iw = im.shape[:2]; tile = np.zeros((CH, CW, 3), np.uint8); tile[:] = BG
        ox, oy = (CW - iw) // 2, (CH - ih) // 2
        a = im[..., 3:4].astype(np.float32) / 255
        tile[oy:oy + ih, ox:ox + iw] = (im[..., :3] * a + tile[oy:oy + ih, ox:ox + iw] * (1 - a)).astype(np.uint8)
        sheet[y0:y0 + CH, x0:x0 + CW] = tile
        cv2.putText(sheet, sid, (x0 + 4, y0 + CH + 26), cv2.FONT_HERSHEY_SIMPLEX, 0.8, (255, 255, 255), 2, cv2.LINE_AA)
        cells.append({"id": sid, "x": x0, "y": y0, "w": CW, "h": CH, "scale": k, "img": [ox, oy, iw, ih], "src_len_px": h})
    name = f"sheet_{s + 1}.png"; cv2.imwrite(os.path.join(WORK, name), sheet)
    lay["sheets"].append({"file": name, "size": [SW, SH], "cells": cells}); print(name, SW, "x", SH, len(part), "swords")
json.dump(lay, open(os.path.join(WORK, "layout.json"), "w"), indent=1)
print(len(ids), "swords restored;", len(manual), "photos need manual cut (manual.txt)")
