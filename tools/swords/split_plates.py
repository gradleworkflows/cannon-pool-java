"""After the background is removed on the plates_N sheets:
python3 split_plates.py work_dir [returned_dir=work_dir/returned]
Finds every sword in each returned (RGBA) cell, cuts it out -> work_dir/cut/Sxxx.png, stands it up (normalize.py) and colours it (colorize.py).
Leave junk cells (drawings, displays) untouched or erase them completely; they are ignored when nothing sword-shaped is left."""
import sys, os, json, subprocess
import numpy as np, cv2
WORK = sys.argv[1]; RET = sys.argv[2] if len(sys.argv) > 2 else os.path.join(WORK, "returned")
HERE = os.path.dirname(os.path.abspath(__file__))
lay = json.load(open(os.path.join(WORK, "plates_layout.json")))
os.makedirs(os.path.join(WORK, "cut"), exist_ok=True)
n, src = 0, {}
for sh in lay["sheets"]:
    p = os.path.join(RET, sh["file"].replace(".jpg", ".png"))
    if not os.path.exists(p): p = os.path.join(RET, sh["file"])
    im = cv2.imread(p, cv2.IMREAD_UNCHANGED) if os.path.exists(p) else None
    if im is None or im.ndim < 3 or im.shape[2] != 4: print("no transparency in / missing", p); continue
    for c in sh["cells"]:
        ox, oy, iw, ih = c["img"]
        t = im[oy:oy + ih, ox:ox + iw].copy()
        a = (t[..., 3] > 20).astype(np.uint8)
        if a.mean() > 0.6: continue                                  # background was not removed here
        a = cv2.morphologyEx(a, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8))
        k, lab, st, _ = cv2.connectedComponentsWithStats(cv2.dilate(a, np.ones((9, 9), np.uint8)))
        for i in range(1, k):
            ys, xs = np.nonzero((lab == i) & (a > 0))
            if len(xs) < 0.004 * iw * ih: continue
            (cx, cy), (rw, rh), _ = cv2.minAreaRect(np.stack([xs, ys], 1).astype(np.float32))
            if max(rw, rh) / max(1.0, min(rw, rh)) < 3.0: continue    # not long and thin
            x0, y0, x1, y1 = xs.min(), ys.min(), xs.max() + 1, ys.max() + 1
            piece = t[y0:y1, x0:x1].copy(); piece[..., 3] = np.where(lab[y0:y1, x0:x1] == i, piece[..., 3], 0)
            n += 1; sid = "S%03d" % n; src[sid] = {"plate": c["id"], "file": c["file"]}
            cv2.imwrite(os.path.join(WORK, "cut", sid + ".png"), piece)
json.dump(src, open(os.path.join(WORK, "cut_src.json"), "w"), indent=1)
print(n, "swords cut")
for d in ("upright", "colour"): os.makedirs(os.path.join(WORK, d), exist_ok=True)
subprocess.run([sys.executable, os.path.join(HERE, "normalize.py"), WORK], check=True)
subprocess.run([sys.executable, os.path.join(HERE, "colorize.py"), WORK], check=True)
