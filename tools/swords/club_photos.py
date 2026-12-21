"""Studded clubs from your own photo downloads (Wikimedia Commons): cut out, coloured when black-and-white, turned head up, written to assets_src/swords/extra/extra_club.json
   python3 tools/swords/club_photos.py .      (reads assets_src/swords/_work/club/*.jpg)"""
import cv2, numpy as np, os, sys, json
R = sys.argv[1] if len(sys.argv) > 1 else "."; W = os.path.join(R, "assets_src", "swords", "_work", "club"); OUT = os.path.join(R, "assets_src", "swords", "extra"); PXM = 420; meta = []
def ramp(v, lo, hi):                      # v 0..1 -> colour between lo and hi (BGR)
    v = np.clip(v, 0, 1)[..., None]; return (np.array(lo) * (1 - v) + np.array(hi) * v)
def kanabo_ring():
    g = cv2.imread(os.path.join(W, "kanabo_ring.jpg"), 0); h, w = g.shape; b = cv2.GaussianBlur(g, (0, 0), 2)
    m = np.zeros_like(g); m[:, :1730] = (b[:, :1730] < 118); m[:, 1730:] = (b[:, 1730:] < 95); m = (m * 255).astype(np.uint8)
    m = cv2.morphologyEx(m, cv2.MORPH_CLOSE, np.ones((7, 7), np.uint8)); n, lab, st, _ = cv2.connectedComponentsWithStats(m); m = ((lab == 1 + np.argmax(st[1:, 4])) * 255).astype(np.uint8)
    ff = m.copy(); mm = np.zeros((h + 2, w + 2), np.uint8); cv2.floodFill(ff, mm, (0, 0), 255); holes = cv2.bitwise_not(ff); holes[:, 1700:] = 0; m = m | holes      # the ring keeps its hole
    gc = np.full(g.shape, cv2.GC_BGD, np.uint8); gc[cv2.dilate(m, np.ones((9, 9), np.uint8)) > 0] = cv2.GC_PR_BGD; gc[m > 0] = cv2.GC_PR_FGD; gc[cv2.erode(m, np.ones((9, 9), np.uint8)) > 0] = cv2.GC_FGD
    cv2.grabCut(cv2.cvtColor(g, cv2.COLOR_GRAY2BGR), gc, None, np.zeros((1, 65)), np.zeros((1, 65)), 4, cv2.GC_INIT_WITH_MASK); m = ((gc == 1) | (gc == 3)).astype(np.uint8) * 255
    fringe = (m > 0) & (cv2.erode(m, np.ones((31, 31), np.uint8)) == 0) & (b > 125); m[fringe] = 0          # pale cloth shadow along the edge
    m = cv2.morphologyEx(m, cv2.MORPH_OPEN, np.ones((5, 5), np.uint8)); n, lab, st, _ = cv2.connectedComponentsWithStats(m); m = ((lab == 1 + np.argmax(st[1:, 4])) * 255).astype(np.uint8)
    # the shaft is a straight bar: per column keep only the rows between the smoothed top and bottom edges (kills cloth specks stuck to it)
    top = np.full(w, -1.0); bot = np.full(w, -1.0)
    for x in range(520, 1722):
        r = np.nonzero(m[:, x] > 0)[0]
        if len(r): top[x] = r.min(); bot[x] = r.max()
    for x in range(520, 1722):
        lo, hi = max(520, x - 60), min(1722, x + 61); t_ = np.median(top[lo:hi][top[lo:hi] >= 0]); b_ = np.median(bot[lo:hi][bot[lo:hi] >= 0])
        m[:int(t_) - 1, x] = 0; m[int(b_) + 2:, x] = 0
    # colour: wood, iron ring and collar, iron studs (the photo is black and white)
    f = g.astype(np.float32) / 255.0; wood = ramp((f / 0.55) ** 0.9, (16, 24, 40), (82, 120, 176)); iron = ramp(f / 0.5, (30, 30, 28), (150, 150, 146)); stud = ramp(f / 0.7, (36, 40, 46), (170, 178, 186))
    col = wood.copy(); X = np.arange(w)[None, :].repeat(h, 0); col[X >= 1722] = iron[X >= 1722]
    s = np.zeros((h, w), np.uint8)
    for cx_, cy_, r_ in ((178, 156, 17), (230, 155, 18), (290, 153, 18), (348, 152, 18), (410, 152, 18)): cv2.circle(s, (cx_, cy_), int(r_ * 0.9), 1, -1)      # the five round studs (circle search on the photo)
    s = (s > 0) & (m > 0)
    col[s] = stud[s]; col = np.clip(col, 0, 255).astype(np.uint8)
    rgba = np.dstack([col, cv2.GaussianBlur(m, (0, 0), 1.0)]); ys, xs = np.nonzero(m > 0); rgba = rgba[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    rgba = cv2.rotate(rgba, cv2.ROTATE_90_CLOCKWISE)                              # the studded head up, the ring at the grip
    rgba = cv2.copyMakeBorder(rgba, 3, 3, 3, 3, cv2.BORDER_CONSTANT, value=(0, 0, 0, 0)); return rgba
def add(id_, name, rgba, lenM, **kw):
    k = PXM * lenM / rgba.shape[0]; im = cv2.resize(rgba, (max(3, int(round(rgba.shape[1] * k))), int(round(PXM * lenM))), interpolation=cv2.INTER_AREA)
    xs = np.nonzero(im[im.shape[0] * 3 // 4, :, 3] > 40)[0]; cx = float(xs.mean()) if len(xs) else im.shape[1] / 2
    cv2.imwrite(os.path.join(OUT, id_ + ".png"), im); meta.append(dict(id=id_, name=name, w=im.shape[1], h=im.shape[0], pxm=PXM, cx=round(cx, 1), lenM=lenM, **kw))
add("club_kanabo_ring", "Studded club with iron ring (kanabo type)", kanabo_ring(), 1.15, family="blunt", hands=2, gripA=0.2, gripB=0.5, dmin=26, dmax=42, speed=0.75, risky=False)
json.dump(meta, open(os.path.join(OUT, "extra_club.json"), "w"), indent=1); print("clubs:", [m["id"] for m in meta])
