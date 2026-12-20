"""Optional step 2b. Auto background removal for plates with a flat background (several swords on one photo).
python3 autocut.py photo.jpg swords_work [first_id=1] [--inset top,bottom,left,right]
Writes swords_work/cut/Sxxx.png (RGBA, one per sword, left to right).  Holes are kept OPEN (rings, loops, basket gaps);
only small holes (< HOLE_MAX px) are closed, so dark blade areas with low contrast do not get see-through spots."""
import sys, os
import numpy as np, cv2
HOLE_MAX = int(os.environ.get("HOLE_MAX", 60))   # px area of the largest hole that is still filled (small spots only; rings and loops stay open)
THR = int(os.environ.get('THR', 16))                # difference from the background that counts as sword
src, work = sys.argv[1], sys.argv[2]
first = int(sys.argv[3]) if len(sys.argv) > 3 and sys.argv[3].isdigit() else 1
inset = None            # None = find the plate automatically (skips a black glass-plate frame, labels at the edge)
if "--inset" in sys.argv: inset = tuple(int(v) for v in sys.argv[sys.argv.index("--inset") + 1].split(","))
os.makedirs(os.path.join(work, "cut"), exist_ok=True)
im = cv2.imread(src); g = cv2.cvtColor(im, cv2.COLOR_BGR2GRAY); H, W = g.shape
inner = np.zeros_like(g)
if inset is None:
    lit = (cv2.GaussianBlur(g, (0, 0), 3) > 45).astype(np.uint8)            # the plate itself is lighter than the black frame
    lit = cv2.morphologyEx(lit, cv2.MORPH_OPEN, np.ones((25, 25), np.uint8))
    n0, l0, s0, _ = cv2.connectedComponentsWithStats(lit)
    if n0 > 1:
        j = 1 + int(np.argmax(s0[1:, 4])); x0, y0, w0, h0 = s0[j, :4]
        m = int(0.03 * min(w0, h0)) + 6                                       # a little inside, away from the edge shadow
        inner[y0 + m:y0 + h0 - m, x0 + m:x0 + w0 - m] = 1
    else: inner[:] = 1
else: inner[inset[0]:H - inset[1], inset[2]:W - inset[3]] = 1
bg = cv2.resize(cv2.medianBlur(cv2.resize(g, (W // 8, H // 8)), 31), (W, H))
m = ((cv2.absdiff(g, bg) > THR) & (inner > 0)).astype(np.uint8)
m = cv2.morphologyEx(m, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8))
m = cv2.morphologyEx(m, cv2.MORPH_CLOSE, np.ones((5, 5), np.uint8))
# join pieces of one sword (thin blade areas can break), but keep big holes open
n, lab, st, _ = cv2.connectedComponentsWithStats(cv2.dilate(m, np.ones((15, 15), np.uint8)))
def swordlike(i):
    """long, thin, big enough: a sword, not a shadow blob, a plate number or a smudge"""
    ys, xs = np.nonzero(lab == i)
    if len(xs) < 3000: return False
    (cx, cy), (rw, rh), _ = cv2.minAreaRect(np.stack([xs, ys], 1).astype(np.float32))
    L, Wd = max(rw, rh), max(1.0, min(rw, rh))
    fill = len(xs) / (L * Wd)
    hull = cv2.contourArea(cv2.convexHull(np.stack([xs, ys], 1).astype(np.int32)))
    if hull < 1 or len(xs) / hull < 0.55: return False          # ragged / broken pieces (faint blades) are not usable
    return L >= 0.22 * max(H, W) and L / Wd >= 4.5 and fill < 0.75 or (L >= 0.22 * max(H, W) and L / Wd >= 9)
comps = sorted([i for i in range(1, n) if swordlike(i)], key=lambda i: st[i, 0])
for k, i in enumerate(comps, first):
    x, y, w, h = st[i, :4]
    sw = ((lab == i) & (m > 0)).astype(np.uint8) * 255
    inv = (sw == 0).astype(np.uint8)                       # close only small holes
    nh, hl, hs, _ = cv2.connectedComponentsWithStats(inv, connectivity=4)
    for j in range(1, nh):
        if hs[j, 4] < HOLE_MAX: sw[hl == j] = 255
    sw = cv2.GaussianBlur(sw, (3, 3), 0)
    cv2.imwrite(os.path.join(work, "cut", "S%03d.png" % k), np.dstack([im, sw])[y:y + h, x:x + w])
print(len(comps), "swords cut", flush=True)
