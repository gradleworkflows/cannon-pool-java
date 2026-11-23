"""Dardanelles Gun mount (reconstruction). The gun was a direct-fire fortress/siege piece laid almost flat (a few degrees) in a long low timber cradle, its breech wedged tight against the rear timbers.
Built like the Pumhart mount, only longer and heavier: a long thick sleeper frame under the whole barrel (its top follows the barrel's slope, the barrel sunk into it), low feet, iron straps and bolts,
and a rear stop of baulks bound with thick rope, touching the breech. Sprite units = the barrel sprite's pixels (the barrel's pivot is at PX,PY).
Writes res/art/CANNON_ART_dardanelles_c (front: the frame), _b (behind: far feet and the far sleeper) and _w (the barrel turned to its elevation, for the wiki); python3 tools/make_dardanelles_bed.py [preview.png]"""
import numpy as np, json, os, sys, math
from PIL import Image
from relief import *
from make_pumhart import woodp, colour
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
EL_DEG = 5.0; TAN = math.tan(math.radians(EL_DEG))
CW, CH = 1180, 470; PX, PY = 880, 210
SX1, SX2 = PX - 770, PX + 250; SB = PY + 190; GROUND = SB + 44; BRK = PX + 92              # frame ends, bottom of the slab, the ground, the rear stop's face (the breech end touches it)
def barrel_turned():
    bi = Image.open(os.path.join(OUT, 'CANNON_ART_dardanelles.png')); mb = json.load(open(os.path.join(OUT, 'index.json')))['CANNON_ART']['dardanelles']
    big = Image.new('RGBA', (CW, CH)); big.paste(bi, (int(PX - mb['px']), int(PY - mb['py'])), bi)
    return big.rotate(-EL_DEG, resample=Image.BICUBIC, center=(PX, PY))                # PIL turns counter-clockwise: the negative lifts the muzzle (left end)
TURNED = None
def outline():
    a = np.asarray(TURNED)[..., 3] > 128; top = np.full(CW, np.nan); bot = np.full(CW, np.nan)
    for x in range(CW):
        ys = np.nonzero(a[:, x])[0]
        if len(ys): top[x] = ys[0]; bot[x] = ys[-1]
    ok = ~np.isnan(bot); xs = np.arange(CW); bot = np.interp(xs, xs[ok], bot[ok]); top = np.interp(xs, xs[ok], top[ok]); return top, bot       # held at the ends (the barrel stops just short of the rear stop)
BOTARR = None; BX0 = BX1 = 0; SINK = 38                                                      # the barrel lies this deep in the frame: the frame is in FRONT of it and hides its underside
def T(x):
    """top of the frame: it follows the barrel's underside, SINK px above it, so the barrel lies in the frame; past the barrel's ends it keeps the slope"""
    x = float(x)
    if x < BX0: return BOTARR[BX0] - SINK + (x - BX0) * TAN
    if x > BX1: return BOTARR[BX1] - SINK + (x - BX1) * TAN
    return BOTARR[int(x)] - SINK
def strap(S, iron, x, y1, y2, w=16):
    m = S.mask(lambda d: d.rectangle([x - w / 2, y1, x + w / 2, y2], fill=1)); S.H = np.where(m > 0.5, S.H + 6, S.H); S.A = np.maximum(S.A, m); iron[:] = np.maximum(iron, m)
    for yy in np.arange(y1 + 10, y2 - 4, 26): S.shape(lambda d: d.ellipse([x - 3.5, yy - 3.5, x + 3.5, yy + 3.5], fill=1), 26, 0.7, 'plus')
from scipy.ndimage import gaussian_filter as _gf, distance_transform_edt as _edt
def rope_layer(paths, th=15, seed=1):
    """realistic hemp rope: each path is a three-strand twisted rope, round in section, lit from the upper left, thickness and lay varying along its length, with a soft drop shadow"""
    rg = np.random.default_rng(seed); H = np.zeros((CH, CW), np.float32); A = np.zeros((CH, CW), np.float32); B = np.zeros((CH, CW, 3), np.float32)
    dark = np.array([88, 64, 34], np.float32); light = np.array([216, 186, 126], np.float32)
    for pts in paths:
        P = np.array(pts, float); seg = np.hypot(*np.diff(P, axis=0).T); arc = np.concatenate([[0], np.cumsum(seg)])
        L = np.arange(0, arc[-1], 0.5); cx = np.interp(L, arc, P[:, 0]); cy = np.interp(L, arc, P[:, 1]); tx = np.gradient(cx); ty = np.gradient(cy); n = np.hypot(tx, ty) + 1e-9; nx, ny = -ty / n, tx / n
        wob = 1 + 0.07 * np.sin(L * 0.045 + rg.uniform(0, 6)) + 0.04 * np.sin(L * 0.13 + rg.uniform(0, 6)); lay = rg.uniform(8.0, 10.0)
        v = np.linspace(-1, 1, int(th * 1.8))[None, :]; Lc = np.arange(len(L))[:, None]; r = (th / 2) * wob[:, None]
        ph = 2 * np.pi * (L[:, None] / lay + v * 0.42); ridge = 0.5 + 0.5 * np.cos(ph) + (rg.random((len(L), v.shape[1])) - 0.5) * 0.12
        prof = np.sqrt(np.clip(1 - v * v, 0, 1)); h = r * prof * (0.74 + 0.26 * ridge)
        x = np.rint(cx[:, None] + nx[:, None] * v * r).astype(int); y = np.rint(cy[:, None] + ny[:, None] * v * r).astype(int)
        col = dark[None, None, :] + (light - dark)[None, None, :] * np.clip(ridge * 0.75 + prof * 0.3 - 0.1, 0, 1)[..., None]
        ok = (x >= 0) & (x < CW) & (y >= 0) & (y < CH); x, y, h, col = x[ok], y[ok], h[ok], col[ok]
        o = np.argsort(h); x, y, h, col = x[o], y[o], h[o], col[o]; keep = h >= H[y, x] * 0.9
        H[y[keep], x[keep]] = h[keep]; B[y[keep], x[keep]] = col[keep]; A[y[keep], x[keep]] = 1
    A = np.clip(_gf(A, 0.6) * 1.25, 0, 1); H = _gf(H, 0.5)
    img = lit(H, B, A, spec=0.05, amb=0.45, k=1.5, ao=0.5, shadow=0.5)
    sh = np.zeros((CH, CW, 4), np.uint8); sa = np.roll(np.roll(_gf(A, 2.0), 3, 0), 3, 1) * 0.55; sh[..., 3] = (sa * 255).astype(np.uint8)
    return Image.alpha_composite(Image.fromarray(sh, 'RGBA'), img)
def wood_real(img, bot, seed=7):
    """age the timber: long grain, growth rings, knots, cracks, weathered patches, a shadow under the barrel, darker toward the ground and at the edges"""
    a = np.asarray(img, np.float32).copy(); rgb = a[..., :3]; al = a[..., 3]; rg = np.random.default_rng(seed)
    wood = (al > 128) & (rgb[..., 0] > rgb[..., 2] + 22) & (rgb[..., 0] > 70)
    nrm = lambda z: (z - z.mean()) / (z.std() + 1e-6)
    fib = nrm(_gf(rg.random((CH, CW)).astype(np.float32), (0.6, 24))); patch = nrm(_gf(rg.random((CH, CW)).astype(np.float32), (14, 80))); patch2 = nrm(_gf(rg.random((CH, CW)).astype(np.float32), (6, 40)))
    ring = np.sin(np.arange(CH)[:, None] * 0.45 + _gf(rg.random((CH, CW)).astype(np.float32), (9, 140)) * 80)
    f = 1 + 0.085 * fib + 0.06 * ring + 0.10 * patch
    ys, xs = np.nonzero(wood); yy, xx = np.mgrid[0:CH, 0:CW]
    for k in rg.choice(len(ys), 7, replace=False):                                                                           # knots: dark eyes with swirling rings round them
        ky, kx = ys[k], xs[k]; r = np.hypot((xx - kx) / 2.0, yy - ky)
        f *= 1 - 0.42 * np.exp(-(r / 4.5) ** 2) + 0.12 * np.sin(r * 0.9) * np.exp(-(r / 18) ** 2)
    cm = Image.new('F', (CW, CH), 0); from PIL import ImageDraw as _ID; d = _ID.Draw(cm)
    for k in rg.choice(len(ys), 26, replace=False):                                                                           # cracks along the grain
        x, y = xs[k], ys[k]; pts = [(x, y)]
        for _ in range(int(rg.integers(5, 14))): x += rg.uniform(4, 11); y += rg.uniform(-1.6, 1.6); pts.append((x, y))
        d.line(pts, fill=1, width=1)
    cr = _gf(np.asarray(cm, np.float32), 0.55) * 1.6; cr = np.clip(cr, 0, 1); f *= 1 - 0.5 * cr; f *= 1 + 0.25 * np.roll(cr, 1, 0)
    col = np.stack([yy * 0 + 0] * 3, -1)[..., :0]
    sh = np.ones((CH, CW), np.float32); d_ = yy - bot[np.clip(xx, 0, CW - 1)]; sh *= 1 - 0.5 * np.where(d_ > 0, np.exp(-np.clip(d_, 0, None) / 28), 0)     # the barrel shades the timber under it
    sh *= 1 - 0.30 * np.clip((yy - 200) / 260.0, 0, 1)                                                                          # darker toward the ground
    ed = _edt(wood); sh *= 1 - 0.28 * np.exp(-ed / 4.5)                                                                         # darker in the corners and along edges
    out = rgb * (f * sh)[..., None]
    grey = np.array([160, 140, 112], np.float32); wk = np.clip(0.16 + 0.12 * patch2, 0, 0.35)[..., None]; out = out * (1 - wk) + grey * (f * sh)[..., None] * wk * 0.8        # sun-bleached patches
    a[..., :3] = np.where(wood[..., None], np.clip(out, 0, 255), rgb)
    return Image.fromarray(a.astype(np.uint8), 'RGBA')
def frame():
    top, bot = outline(); S = Sculpt(CW, CH); iron = np.zeros((CH, CW), np.float32)
    XN1, XN2 = PX - 80, BRK                                                                        # the notch in the frame's top for the quoin (the wedge under the breech)
    fl = lambda x: bot[int(x)] + 40 + (x - XN1) / (XN2 - XN1) * 44                                   # its floor: deeper toward the rear, so the wedge is thick there
    woodp(S, [(x, T(x)) for x in range(SX1, int(XN1), 8)] + [(XN1, T(XN1)), (XN1, fl(XN1)), (XN2, fl(XN2)), (XN2, T(XN2))] + [(x, T(x)) for x in range(int(XN2) + 8, SX2, 8)] + [(SX2, T(SX2)), (SX2, SB), (SX1, SB)], 1.8, 22)             # the long thick sleeper frame
    S.shape(lambda d: d.line([(SX1 + 6, T(SX1) + 52), (XN1 - 4, T(XN1) + 52)], fill=1, width=3), 6, 1.0, 'cut'); S.shape(lambda d: d.line([(XN2 + 4, T(XN2) + 52), (SX2 - 6, T(SX2) + 52)], fill=1, width=3), 6, 1.0, 'cut')
    for x0, x1 in ((SX1 + 40, SX1 + 190), (PX - 330, PX - 180), (PX - 20, PX + 130)): woodp(S, [(x0, SB), (x1, SB), (x1, GROUND), (x0, GROUND)], 1.2, 16)   # low feet
    # the quoin: a loose wooden wedge, thin toward the muzzle, driven under the breech; an iron-shod end with a ring to pull it out
    def sand_top(x):                                                                                 # the sand is IN FRONT of the barrel and heaped to the level of the frame's top (a touch higher, lumpy), so the breech lies sunk in it; it rounds off at the near wall
        t = np.clip((x - XN1) / 45.0, 0, 1); t = t * t * (3 - 2 * t); u = np.clip((XN2 - x) / 30.0, 0, 1)
        y = T(x) - 7 * t + 3.0 * math.sin(x * 0.09) * t + 6 * (1 - t) - 3 * (1 - u)
        return max(y, T(XN1 + 60) + (x - XN1 - 60) * TAN - 6)                                          # never higher than the frame's own sloping line, even where the barrel's rounded end lifts it
    xs_ = list(range(int(XN1) + 2, int(XN2) - 1, 5))
    wp = [(XN1 + 1, fl(XN1) + 4)] + [(x, sand_top(x)) for x in xs_] + [(XN2 - 2, sand_top(XN2 - 2)), (XN2 - 2, fl(XN2) + 4)]
    # the sand bed under the breech: loose sand heaped in the notch (it takes up the recoil and sets the elevation), a soft mound with a granular surface, not wood
    S2 = Sculpt(CW, CH); S2.shape(lambda d: d.polygon(wp, fill=1), 20, 5.0, solid=True)
    n1 = noise(CH, CW, 1); n2 = noise(CH, CW, 2); n3 = noise(CH, CW, 7)
    S2.H = S2.H + (n1 - 0.5) * 2.6 + (n2 - 0.5) * 2.0                                                                            # grains
    grain = np.clip(0.55 + (n1 - 0.5) * 0.9 + (n3 - 0.5) * 0.5, 0, 1)[..., None]
    sand = np.array([208, 168, 90], np.float32); dark = np.array([146, 108, 56], np.float32); lightg = np.array([230, 198, 126], np.float32)
    base = np.where(grain > 0.5, sand + (lightg - sand) * (grain - 0.5) * 2, dark + (sand - dark) * grain * 2)
    wimg = lit(S2.H, base, np.clip(S2.A, 0, 1), spec=0.04, amb=0.5, k=1.2, ao=0.6)
    # the rear stop: baulks standing against the breech, bound with a thick rope
    hh = 46
    for i in range(3): woodp(S, [(BRK, T(BRK) - hh * (i + 1) - 1), (SX2, T(SX2) - hh * (i + 1) - 1), (SX2, T(SX2) - hh * i + 1), (BRK, T(BRK) - hh * i + 1)], 1.2, 18 + i)
    for x in (SX1 + 70, SX1 + 330, PX - 380, PX - 120, PX + 60): 
        if not (XN1 - 10 < x < XN2 + 10): strap(S, iron, x, T(x), SB)                              # iron straps clamping the frame
    for x in (BRK + 14, SX2 - 14): strap(S, iron, x, T(x) - 3 * hh + 4, T(x), 12)                    # and the stop
    img = wood_real(colour(S, iron, None), bot); img = Image.alpha_composite(img, wimg)
    ytop = int(T(SX2) - 3 * hh + 12)
    paths = [[(BRK + 12 + q * (SX2 - BRK - 24) / 8, yy + 7 + 2.5 * math.sin(q * 0.9 + yy)) for q in range(9)] for yy in range(ytop, int(T(SX2)) - 8, 23)]          # wraps of thick rope round the stop
    img = Image.alpha_composite(img, rope_layer(paths, 15, 3))
    return img
def front():
    """in front of the barrel: only what crosses over it, the iron hold-down straps and the rope lashing; the barrel itself stays whole, lying on top of the frame (which is behind it)"""
    top, bot = outline(); S = Sculpt(CW, CH); iron = np.zeros((CH, CW), np.float32)
    for x0 in (PX - 566, PX - 142):                                                                                            # each strap arches over the barrel's top edge and goes down its face to the frame
        yt = top[int(x0)] - 9; yb = bot[int(x0)] + 8; w = 16
        S.shape(lambda d: d.rounded_rectangle([x0 - w / 2, yt, x0 + w / 2, yb], 8, fill=1), 20, 1.0, solid=True)
        iron = np.maximum(iron, S.mask(lambda d: d.rounded_rectangle([x0 - w / 2, yt, x0 + w / 2, yb], 8, fill=1)))
        for yy in (yt + 14, (yt + yb) / 2, yb - 12): S.shape(lambda d: d.ellipse([x0 - 4, yy - 4, x0 + 4, yy + 4], fill=1), 26, 0.7, 'plus')
    img = colour(S, iron, None)
    xl = PX - 354; yt = top[xl] - 6; paths = []                                                                                  # a thick rope lashing over the barrel beside the collar: three turns, each rounding the top of the barrel and slanting down its face
    for k in range(3):
        x0 = xl + k * 18; yb = bot[x0] + 8
        paths.append([(x0 - 4, yt + 12), (x0, yt + 2), (x0 + 6, yt - 3), (x0 + 12, yt + 3), (x0 + 14 + (yb - yt) * 0.05, yt + 18), (x0 + 20 + (yb - yt) * 0.10, yt + (yb - yt) * 0.5), (x0 + 26 + (yb - yt) * 0.14, yb)])
    img = Image.alpha_composite(img, rope_layer(paths, 15, 5))
    return img, dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))
def behind():
    S = Sculpt(CW, CH)
    for x0, x1 in ((SX1 + 200, SX1 + 330), (PX - 150, PX - 20)): woodp(S, [(x0, SB - 6), (x1, SB - 6), (x1, GROUND - 6), (x0, GROUND - 6)], 1.0, 10)   # the far feet
    return wood_real(colour(S, np.zeros((CH, CW), np.float32), None, 0.75), outline()[1], 11), dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))
def carriage():
    return frame(), dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))

if __name__ == '__main__':
    TURNED = barrel_turned(); a_ = np.asarray(TURNED)[..., 3] > 128; cols_ = np.nonzero(a_.any(0))[0]; BX0, BX1 = int(cols_[0]), int(cols_[-1])
    from scipy.ndimage import gaussian_filter1d
    BOTARR = gaussian_filter1d(outline()[1], 6)
    parts = {'dardanelles_b': behind(), 'dardanelles_c': front(), 'dardanelles_k': carriage()}    # order of drawing: far feet, barrel, straps + lashing (over the barrel), then the wooden carriage in front of all of them
    idx = json.load(open(os.path.join(OUT, 'index.json')))
    for k, (img, meta) in parts.items():
        f = f'CANNON_ART_{k}.png'; img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART'][k] = meta; print(k, img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    big = TURNED
    wf = 'CANNON_ART_dardanelles_w.png'; big.save(os.path.join(OUT, wf), optimize=True)
    idx['CANNON_ART']['dardanelles_w'] = dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND), file=wf)
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    sheet = Image.new('RGBA', (CW, CH), (125, 155, 175, 255)); sheet.alpha_composite(parts['dardanelles_b'][0]); sheet.alpha_composite(big); sheet.alpha_composite(parts['dardanelles_c'][0]); sheet.alpha_composite(parts['dardanelles_k'][0])
    sheet.convert('RGB').resize((CW // 2, CH // 2), Image.LANCZOS).quantize(64).save(sys.argv[1] if len(sys.argv) > 1 else '/tmp/dd_bed.png', optimize=True)
