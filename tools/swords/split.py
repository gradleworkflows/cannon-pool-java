"""Step 3. Cut the returned (background-removed) sheets into single swords.
python3 split.py swords_work [returned_dir=swords_work/returned]
Reads returned_dir/sheet_N.png (RGBA), crops each cell, trims to the alpha box, writes swords_work/cut/S001.png.
Anything outside the cell grid (labels, gutter) is ignored."""
import sys, os, json
import numpy as np, cv2
WORK = sys.argv[1]
RET = sys.argv[2] if len(sys.argv) > 2 else os.path.join(WORK, "returned")
lay = json.load(open(os.path.join(WORK, "layout.json")))
os.makedirs(os.path.join(WORK, "cut"), exist_ok=True)
n = 0
for sh in lay["sheets"]:
    p = os.path.join(RET, sh["file"])
    if not os.path.exists(p): print("missing", p); continue
    im = cv2.imread(p, cv2.IMREAD_UNCHANGED)
    if im is None or im.shape[2] != 4: print("no alpha in", p); continue
    if im.shape[1] != sh["size"][0]: print("size differs", p, im.shape[:2], "(expected", sh["size"], ")")
    for c in sh["cells"]:
        t = im[c["y"]:c["y"] + c["h"], c["x"]:c["x"] + c["w"]].copy()
        a = (t[..., 3] > 12).astype(np.uint8)
        k = cv2.connectedComponentsWithStats(a)           # drop specks
        keep = np.zeros_like(a)
        for i in range(1, k[0]):
            if k[2][i, cv2.CC_STAT_AREA] >= 0.01 * max(1, a.sum()): keep[k[1] == i] = 1
        t[..., 3] = t[..., 3] * keep
        ys, xs = np.where(keep)
        if len(xs) < 50: print("empty", c["id"]); continue
        t = t[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
        cv2.imwrite(os.path.join(WORK, "cut", c["id"] + ".png"), t); n += 1
print(n, "swords cut")
