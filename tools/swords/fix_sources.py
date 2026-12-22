"""Hand fixes on the source photos of the museum swords (background leftovers, a missing pommel, a blown-out blade).
Writes assets_src/swords/fixed/<ID>.png; build_atlas.py prefers a fixed picture over the plain one.
Only pixels are removed, or real pixels of another photographed sword are copied in; nothing is drawn.
python3 tools/swords/fix_sources.py [repo_root]"""
import os, sys, cv2, numpy as np
R = sys.argv[1] if len(sys.argv) > 1 else "."
S = os.path.join(R, "assets_src/swords/swords"); O = os.path.join(R, "assets_src/swords/fixed"); os.makedirs(O, exist_ok=True)
def load(k):  # hilt up
    return np.rot90(cv2.imread(os.path.join(S, k + ".png"), cv2.IMREAD_UNCHANGED), 2).copy()
def save(k, im): cv2.imwrite(os.path.join(O, k + ".png"), np.rot90(im, 2).copy())
def hsv(im): h = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2HSV); return h[..., 1].astype(int), h[..., 2].astype(int)
def corridor(im, f0=.6, f1=.8):
    a = im[..., 3] > 40; ys = np.nonzero(a.any(1))[0]; y0, y1 = ys.min(), ys.max(); H = y1 - y0
    L, Rr = [], []
    for y in range(y0 + int(H * f0), y0 + int(H * f1)):
        xs = np.nonzero(a[y])[0]
        if len(xs): L.append(xs.min()); Rr.append(xs.max())
    return y0, H, int(np.median(L)), int(np.median(Rr))
def drop_pale_beside_blade(im, f0, f1, vmin=185, smax=45, pad=2, c0=.6, c1=.8):
    """in the hilt/ricasso zone remove pale, grey-white pixels that lie beside the blade (leftover photo background)"""
    y0, H, l, r = corridor(im, c0, c1); S_, V = hsv(im); a = im[..., 3].copy()
    for y in range(y0 + int(H * f0), y0 + int(H * f1)):
        for x in range(im.shape[1]):
            if (x < l - pad or x > r + pad) and V[y, x] > vmin and S_[y, x] < smax: a[y, x] = 0
    n, lab, st, _ = cv2.connectedComponentsWithStats((a > 40).astype(np.uint8), connectivity=8)   # drop islands the cut left behind
    keep = 1 + np.argmax(st[1:, 4]); a[(lab != keep) & (lab > 0)] = 0
    im = im.copy(); im[..., 3] = a; return im

# KB041: a pale hook hangs beside the blade
im = load("KB041"); im = drop_pale_beside_blade(im, .25, .6); im = drop_pale_beside_blade(im, .0, .14, vmin=120, smax=90, pad=1, c0=.04, c1=.12); y0_, H_, gl, gr = corridor(im, .08, .16); im[:int(im.shape[0] * 0 + y0_ + H_ * .07), gr + 2:, 3] = 0   # the little flag beside the pommel
im = drop_pale_beside_blade(im, .45, .66, vmin=140, smax=60, pad=1); save("KB041", im)
# KB129 (Toledo montante), KB132, KB140: white flecks around the guard and ricasso
for k, f in (("KB129", (.2, .5)), ("KB132", (.2, .5)), ("KB140", (.2, .6))):
    save(k, drop_pale_beside_blade(load(k), *f, vmin=(165 if k == "KB140" else 185), pad=(0 if k == "KB140" else 2)))
# KB061: ghost edge beside the grip and a pale blob beside the blade shoulder
im = load("KB061"); a = im[..., 3]; H = im.shape[0]
hz = np.zeros_like(a, bool); hz[:int(H * .5)] = True
core = (a > 200).astype(np.uint8); core = cv2.morphologyEx(core, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8))
S_, V = hsv(im); pale = (V > 150) & (S_ < 50)
na = np.where(hz & ((core == 0) | (pale & (a < 255))), 0, a)
n, lab, st, _ = cv2.connectedComponentsWithStats((na > 40).astype(np.uint8), connectivity=8); keep = 1 + np.argmax(st[1:, 4]); na[(lab != keep)] = 0
im = im.copy(); im[..., 3] = na; save("KB061", im)

# KA120: the photo has no pommel (bare tang stub). Take the real iron ball pommel of KB061, scaled to this grip, and set it on the grip.
a = load("KA120"); b = load("KB061")
ball = b[:23].copy(); sc = 10.5 / 18.0                       # grip widths: KA120 about 10.5 px, KB061 about 18 px
ball = cv2.resize(ball, (max(4, int(ball.shape[1] * sc)), max(4, int(ball.shape[0] * sc))), interpolation=cv2.INTER_AREA)
ys, xs = np.nonzero(ball[..., 3] > 40); ball = ball[:, xs.min():xs.max() + 1]
a = a[12:]                                                   # cut off the bare stub
gx = np.nonzero(a[2, :, 3] > 40)[0]; gc = int(gx.mean())
out = np.zeros((a.shape[0] + ball.shape[0] - 1, a.shape[1], 4), np.uint8); out[ball.shape[0] - 1:] = a
bx = gc - ball.shape[1] // 2; bx = max(0, bx); w = min(ball.shape[1], out.shape[1] - bx)
reg = out[:ball.shape[0], bx:bx + w]; al = ball[:, :w, 3:4] / 255.
reg[..., :3] = (ball[:, :w, :3] * al + reg[..., :3] * (1 - al)).astype(np.uint8); reg[..., 3] = np.maximum(reg[..., 3], ball[:, :w, 3])
save("KA120", out)

# KA225 / KA227: the photo blew the blade out to flat white. Give the blade the real steel surface of the katana KA006,
# laid along the same blade (matched by position along the blade and across it), keeping each sword's own outline.
def steel_from(donor, tgt):
    d = donor; ad = d[..., 3] > 40
    out = tgt.copy(); at = tgt[..., 3] > 40; S_, V = hsv(tgt)
    ys = np.nonzero(at.any(1))[0]; ty0, ty1 = ys.min(), ys.max()
    blade = at & (V > 190) & (S_ < 60)                          # the white part
    bys = np.nonzero(blade.sum(1) > 3)[0]; by0, by1 = bys.min(), bys.max()
    dys = np.nonzero(ad.any(1))[0]; dby0 = dys.min() + int(.32 * (dys.max() - dys.min()))     # donor blade starts below its hilt
    dby1 = dys.max()
    for y in range(by0, by1 + 1):
        xs = np.nonzero(blade[y])[0]
        if len(xs) < 2: continue
        l, r = xs.min(), xs.max(); f = (y - by0) / max(1, by1 - by0); dy = int(dby0 + f * (dby1 - dby0))
        fy = dby0 + f * (dby1 - dby0); dy = int(fy); wy = fy - dy; dy2 = min(dy + 1, d.shape[0] - 1)
        dx = np.nonzero(ad[dy])[0]
        if len(dx) < 2: continue
        dl, dr = dx.min() + 1, dx.max() - 1                      # stay inside the donor blade edge (no dark rim)
        for x in range(l, r + 1):
            if not at[y, x]: continue
            u = (x - l) / max(1, r - l); sx = dl + u * (dr - dl); x0 = int(sx); wx = sx - x0; x1 = min(x0 + 1, d.shape[1] - 1)
            row = lambda yy: d[yy, x0, :3] * (1 - wx) + d[yy, x1, :3] * wx
            out[y, x, :3] = np.clip(row(dy) * (1 - wy) + row(dy2) * wy, 0, 255)
    return out
don = load("KA006")
for k in ("KA225", "KA227"): save(k, steel_from(don, load(k)))
