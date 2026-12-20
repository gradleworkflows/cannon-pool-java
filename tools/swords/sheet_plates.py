"""Plan B that works on messy photos: put the ORIGINAL photos (plate cropped, background kept) on numbered sheets;
the user removes the background; split_plates.py then finds every sword in the returned sheets, stands it up and colours it.
python3 sheet_plates.py photos_dir work_dir [per_sheet=30]     -> work_dir/plates_1.jpg ... + plates_layout.json
Only photos that look like a sword photo are used (a flat-ish background with at least one long thin object)."""
import sys, os, json, math
import numpy as np, cv2
SRC, WORK = sys.argv[1], sys.argv[2]
PER = int(sys.argv[3]) if len(sys.argv) > 3 else 30
COLS = 6; CW, CH, GUT, LAB = 420, 560, 16, 30
os.makedirs(WORK, exist_ok=True)

def plate_bbox(g):
    lit = (cv2.GaussianBlur(g, (0, 0), 3) > 45).astype(np.uint8)
    lit = cv2.morphologyEx(lit, cv2.MORPH_OPEN, np.ones((25, 25), np.uint8))
    n, l, s, _ = cv2.connectedComponentsWithStats(lit)
    H, W = g.shape
    if n < 2: return 0, 0, W, H
    j = 1 + int(np.argmax(s[1:, 4])); x, y, w, h = s[j, :4]
    m = int(0.03 * min(w, h)) + 6
    return x + m, y + m, w - 2 * m, h - 2 * m

def count_swords(g):
    H, W = g.shape
    b = np.concatenate([g[:6].ravel(), g[-6:].ravel(), g[:, :6].ravel(), g[:, -6:].ravel()]).astype(np.float32)
    uni = (np.abs(b - np.median(b)) < 32).mean()
    if uni < 0.60: return 0      # busy background (display case, room): skip
    studio = uni >= 0.85 and os.environ.get('EDGE_OK') == '1'      # clean studio backdrop: a sword that fills the frame is still a whole sword
    bg = cv2.resize(cv2.medianBlur(cv2.resize(g, (max(8, W // 8), max(8, H // 8))), 31), (W, H))
    m = (cv2.absdiff(g, bg) > 16).astype(np.uint8)
    m = cv2.morphologyEx(m, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8)); m = cv2.morphologyEx(m, cv2.MORPH_CLOSE, np.ones((5, 5), np.uint8))
    n, lab, st, _ = cv2.connectedComponentsWithStats(cv2.dilate(m, np.ones((15, 15), np.uint8)))
    c = 0
    for i in range(1, n):
        if st[i, 4] < 3000: continue
        ys, xs = np.nonzero((lab == i) & (m > 0))
        if len(xs) < 3000: continue
        (cx, cy), (rw, rh), _ = cv2.minAreaRect(np.stack([xs, ys], 1).astype(np.float32))
        L, Wd = max(rw, rh), max(1.0, min(rw, rh))
        hull = cv2.contourArea(cv2.convexHull(np.stack([xs, ys], 1).astype(np.int32)))
        if L >= 0.25 * max(H, W) and L / Wd >= 4.5 and Wd <= 0.22 * min(H, W) and len(xs) / max(hull, 1) >= 0.3:   # not a close-up of a blade
            e = 5
            if not studio and (xs.min() <= e or ys.min() <= e or xs.max() >= W - 1 - e or ys.max() >= H - 1 - e): return 0     # a sword runs off the picture: not a whole sword, skip the photo
            c += 1
    if c == 0 and studio and os.environ.get('LENIENT') == '1':       # curved blades, scabbarded swords: looser shape rule, still on a clean backdrop and not a close-up
        for i in range(1, n):
            ys, xs = np.nonzero((lab == i) & (m > 0))
            if len(xs) < 0.015 * H * W: continue
            (cx, cy), (rw, rh), _ = cv2.minAreaRect(np.stack([xs, ys], 1).astype(np.float32)); L, Wd = max(rw, rh), max(1.0, min(rw, rh))
            bx, by = xs.max() - xs.min(), ys.max() - ys.min()
            if max(bx, by) >= 0.55 * max(H, W) and max(bx, by) / max(1, min(bx, by)) >= 1.8 and min(bx, by) <= 0.45 * min(H, W) and L / Wd >= 2.2: c += 1
    return c

files = sorted(f for f in os.listdir(SRC) if f.lower().endswith((".jpg", ".jpeg", ".png")))
use = []
for f in files:
    im = cv2.imread(os.path.join(SRC, f))
    if im is None: continue
    g = cv2.cvtColor(im, cv2.COLOR_BGR2GRAY)
    k = 900 / max(g.shape); gs = cv2.resize(g, None, fx=k, fy=k, interpolation=cv2.INTER_AREA) if k < 1 else g
    x, y, w, h = plate_bbox(gs)
    n = 1 if os.environ.get('FORCE') == '1' else count_swords(gs[y:y + h, x:x + w])      # FORCE: hand-picked photos, no automatic filter (busy backgrounds are cut out by the user)
    if os.environ.get('FORCE') == '1': x, y, w, h = 0, 0, gs.shape[1], gs.shape[0]
    if 1 <= n <= 8: use.append((f, int(x / k), int(y / k), int(w / k), int(h / k), n))
print(len(use), "of", len(files), "photos used;", sum(u[5] for u in use), "swords expected")

lay = {"cell": [CW, CH], "sheets": []}
rows = math.ceil(PER / COLS); SW = COLS * (CW + GUT) + GUT; SH = rows * (CH + LAB + GUT) + GUT
for s in range(math.ceil(len(use) / PER)):
    part = use[s * PER:(s + 1) * PER]
    sheet = np.full((SH, SW, 3), 60, np.uint8); cells = []
    for i, (f, x, y, w, h, n) in enumerate(part):
        im = cv2.imread(os.path.join(SRC, f))[y:y + h, x:x + w]
        r, c = divmod(i, COLS); x0 = GUT + c * (CW + GUT); y0 = GUT + r * (CH + LAB + GUT)
        k = min(CW / im.shape[1], CH / im.shape[0]); im = cv2.resize(im, (max(1, int(im.shape[1] * k)), max(1, int(im.shape[0] * k))), interpolation=cv2.INTER_AREA)
        sheet[y0:y0 + CH, x0:x0 + CW] = 128
        ox, oy = x0 + (CW - im.shape[1]) // 2, y0 + (CH - im.shape[0]) // 2
        sheet[oy:oy + im.shape[0], ox:ox + im.shape[1]] = im
        pid = os.environ.get("PFX", "P") + "%03d" % (s * PER + i + 1)
        cv2.putText(sheet, pid, (x0 + 4, y0 + CH + 24), cv2.FONT_HERSHEY_SIMPLEX, 0.8, (255, 255, 255), 2, cv2.LINE_AA)
        cells.append({"id": pid, "file": f, "x": x0, "y": y0, "w": CW, "h": CH, "img": [ox, oy, im.shape[1], im.shape[0]], "swords": n})
    name = f"plates_{s + 1}.jpg"; cv2.imwrite(os.path.join(WORK, name), sheet, [cv2.IMWRITE_JPEG_QUALITY, 88])
    lay["sheets"].append({"file": name, "size": [SW, SH], "cells": cells}); print(name, SW, "x", SH, len(part))
json.dump(lay, open(os.path.join(WORK, "plates_layout.json"), "w"), indent=1)
