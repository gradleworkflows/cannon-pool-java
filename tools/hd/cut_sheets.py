#!/usr/bin/env python3
"""cut_sheets.py - step 2. Cuts your cleaned sheets back into one small PNG per sword, trimmed tight.
Needs: sudo apt install python3-pil python3-numpy python3-opencv

  python3 cut_sheets.py <cleaned folder> <layout.json> <output folder>

<cleaned folder> has sheet_1.png ... (same names and same size as make_sheets.py made, background transparent).
Writes <output>/<photo name>__1.png, __2.png ... (every separate sword piece in each photo, trimmed to its edges, full resolution)
and <output>/report.txt. Then pack the output for sending:
  tar czf cutouts.tar.gz <output>  &&  split -b 1000000 -d -a 3 cutouts.tar.gz CO_   (and push the CO_* files)"""
import sys, os, json
import numpy as np, cv2
from PIL import Image
Image.MAX_IMAGE_PIXELS = None
MIN_AREA = 0.0015          # a piece must cover at least this share of its photo's height^2... (see below)

def main():
    a = sys.argv[1:]
    if len(a) < 3: print(__doc__); return
    clean, layf, out = a; os.makedirs(out, exist_ok=True)
    lay = json.load(open(layf)); rep = []; total = 0
    for s in lay["sheets"]:
        p = os.path.join(clean, s["sheet"])
        if not os.path.exists(p): print("missing", p); rep.append("MISSING SHEET " + s["sheet"]); continue
        im = Image.open(p).convert("RGBA")
        if list(im.size) != s["size"]: print("WARNING", s["sheet"], "is", im.size, "but the layout says", s["size"], "- cells will not line up"); rep.append("SIZE MISMATCH " + s["sheet"])
        for c in s["cells"]:
            cell = np.asarray(im.crop((c["x"], c["y"], c["x"] + c["w"], c["y"] + c["h"])))
            al = cell[..., 3]; m = (al > 40).astype(np.uint8)
            if m.sum() == 0: rep.append(c["file"] + ": nothing left (all transparent)"); continue
            k = max(3, c["h"] // 150) | 1                                # join the bits of one sword (guard, grip, blade) but not neighbours
            d = cv2.dilate(m, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (k, k)))
            n, lab, st, _ = cv2.connectedComponentsWithStats(d, connectivity=8)
            keep = [i for i in range(1, n) if (lab == i)[m > 0].sum() > c["h"] * c["w"] * 0.002 or st[i, cv2.CC_STAT_HEIGHT] > c["h"] * 0.25]
            keep.sort(key=lambda i: (st[i, cv2.CC_STAT_LEFT], st[i, cv2.CC_STAT_TOP]))
            base = os.path.splitext(c["file"])[0].replace(".jpg", "")
            for j, i in enumerate(keep, 1):
                x, y, w, h = st[i, 0], st[i, 1], st[i, 2], st[i, 3]
                piece = cell[y:y + h, x:x + w].copy(); piece[..., 3] = np.where(lab[y:y + h, x:x + w] == i, piece[..., 3], 0)
                ys, xs = np.nonzero(piece[..., 3] > 8)
                if len(ys) == 0: continue
                piece = piece[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
                Image.fromarray(piece, "RGBA").save(os.path.join(out, "%s__%d.png" % (base, j))); total += 1
            rep.append("%s: %d piece(s)" % (c["file"], len(keep)))
    open(os.path.join(out, "report.txt"), "w").write("\n".join(rep) + "\n")
    print(total, "pieces written to", out, "- see report.txt")
main()
