#!/usr/bin/env python3
"""Mons Meg's wooden carriage (CANNON_ART basilisk_c) and the two culverin pictures (culverin, gun_culverin), drawn with the real wood, iron and brass maps.
The files are 3-6x sharper than the index size (the index keeps the logical size and pivots the game lays them out by).  python3 -I tools/make_cannon_art.py [--sheet out.png]"""
import sys, os, json, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from PIL import Image, ImageDraw
import furnlib as F
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
def setres(px):
    F.PX = px; F.K = px * F.SS
def _norm(cv, kind, name, bb, scale):
    x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; real = F.tex_fill(kind, name, cv.rng, w, h, scale, False, cv.pick)
    lum = real.mean(axis=2); return np.clip(lum / max(1.0, lum.mean()), 0.3, 2.2)
def _blotch(cv, w, h, sig):
    from scipy.ndimage import gaussian_filter
    n = gaussian_filter(cv.rng.random((h, w)).astype(np.float32), sig); return (n - n.mean()) / max(1e-6, n.std())
def iron_fn(cv, rust=0.5, dim=1.0):
    def f(bb):
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; det = _norm(cv, 'metal', 'iron', bb, 0.7)
        col = np.array([58, 58, 62], np.float32)[None, None, :] * (0.55 + 0.75 * det[..., None]) * dim; n = _blotch(cv, w, h, F.K * 1.6)
        r = np.clip((n - 1.1) * 1.4 * rust, 0, 0.55)[..., None]; return col * (1 - r) + np.array([128, 72, 38], np.float32) * (0.6 + 0.6 * det[..., None]) * r
    f.__name__ = 'iron_tex'; return f
def bronze_fn(cv):
    def f(bb):
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; det = _norm(cv, 'metal', 'brass', bb, 0.5); n = _blotch(cv, w, h, F.K * 2.5)
        col = np.array([142, 98, 42], np.float32)[None, None, :] * (0.5 + 0.85 * det[..., None]) * (0.9 + 0.08 * n[..., None])
        v = np.clip((n - 1.7) * 1.2, 0, 0.5)[..., None]; return col * (1 - v) + np.array([78, 112, 86], np.float32) * (0.6 + 0.5 * det[..., None]) * v        # verdigris in the hollows
    f.__name__ = 'brass_tex'; return f
def wood_fn(cv, sp, tone, vert=False):
    def f(bb):
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; t = cv.wood(bb, sp, vert, tone); n = _blotch(cv, w, h, F.K * 5)
        return np.clip(t * (0.94 + 0.07 * n[..., None]) * np.array([0.92, 0.91, 0.94], np.float32), 0, 255)          # weathered, greyed and blotchy
    return f
def weather(cv, drips=(), amount=1.0):
    """dirt over everything: darker in the low parts, vertical streaks, rust drips under the bolts"""
    from scipy.ndimage import gaussian_filter
    h, w = cv.a.shape; rng = cv.rng; a = cv.a > 0.05
    streak = gaussian_filter(rng.random((h, w)).astype(np.float32), (F.K * 14, F.K * 0.6)); streak = (streak - streak.mean()) / max(1e-6, streak.std())
    low = np.linspace(0.92, 1.0, h)[:, None]; cv.rgb *= ((1 + 0.07 * streak * amount) * low)[..., None]
    for (x, y, L) in drips:
        ys, xs = np.mgrid[0:h, 0:w]; m = np.exp(-((xs - x * F.K) / (F.K * 0.9)) ** 2) * np.clip(1 - (ys - y * F.K) / (L * F.K), 0, 1) * (ys > y * F.K) * a
        cv.rgb = cv.rgb * (1 - 0.42 * m[..., None]) + np.array([110, 62, 34], np.float32) * 0.42 * m[..., None]
def ring_mask(cv, cx, cy, r0, r1):
    return cv.mask(lambda d, k: (d.ellipse([(cx - r1) * k, (cy - r1) * k, (cx + r1) * k, (cy + r1) * k], fill=255), d.ellipse([(cx - r0) * k, (cy - r0) * k, (cx + r0) * k, (cy + r0) * k], fill=0)))
def wheel(cv, cx, cy, r, sp='oak', spokes=12, hub=None):
    hub = hub or r * 0.19; iron = iron_fn(cv, 0.6)
    for k in range(spokes):
        a = 2 * math.pi * k / spokes + 0.2; x0, y0 = cx + math.cos(a) * hub, cy + math.sin(a) * hub; x1, y1 = cx + math.cos(a) * r * 0.85, cy + math.sin(a) * r * 0.85
        cv.put(cv.line(x0, y0, x1, y1, r * 0.085), wood_fn(cv, sp, 0.78 + 0.08 * (k % 3), True), bevel=1.0, shadow=0.3)
    for k in range(spokes // 2):                                                                                                  # the felloes: each a separate curved piece with a joint
        a0 = 2 * math.pi * k / (spokes // 2); a1 = a0 + 2 * math.pi / (spokes // 2) - 0.02; pts = []
        for i in range(9): a = a0 + (a1 - a0) * i / 8; pts.append((cx + math.cos(a) * r * 0.93, cy + math.sin(a) * r * 0.93))
        for i in range(8, -1, -1): a = a0 + (a1 - a0) * i / 8; pts.append((cx + math.cos(a) * r * 0.79, cy + math.sin(a) * r * 0.79))
        cv.put(cv.poly(pts), wood_fn(cv, sp, 0.7 + 0.12 * (k % 3), False), bevel=1.2, shadow=0.35)
    cv.put(ring_mask(cv, cx, cy, r * 0.93, r), iron, bevel=2.0, shadow=0.45)                                                       # the iron tyre
    for k in range(18):
        a = 2 * math.pi * k / 18; bolt(cv, cx + math.cos(a) * r * 0.965, cy + math.sin(a) * r * 0.965, r * 0.018, cv)
    cv.put(cv.ell(cx - hub * 1.35, cy - hub * 1.35, cx + hub * 1.35, cy + hub * 1.35), wood_fn(cv, sp, 0.6), bevel=2.0, shadow=0.3)
    cv.put(ring_mask(cv, cx, cy, hub * 0.9, hub * 1.35), iron, bevel=2.0, shadow=0.2)
    cv.put(cv.ell(cx - hub * 0.6, cy - hub * 0.6, cx + hub * 0.6, cy + hub * 0.6), iron, bevel=2.4, shadow=0.3)
def bolt(cv, x, y, r, cv2=None):
    cv.put(cv.ell(x - r, y - r, x + r, y + r), iron_fn(cv, 0.2), bevel=2.0, shadow=0.3)
def strap(cv, x0, y0, x1, y1, bolts=()):
    cv.put(cv.box(x0, y0, x1, y1, 0.8), iron_fn(cv, 0.7), bevel=2.0, shadow=0.4)
    for (x, y) in bolts: bolt(cv, x, y, 2.3)
def meg_carriage():
    """after the photo of the real carriage at Edinburgh Castle (the display plinths are left out): a near-black weathered oak box with a raised iron-bound rim, two small square plates,
    and two heavy 8-spoke wheels with broad spokes, a wide iron tyre and a big iron-bound nave. Logical picture 540 x 178, ground at the bottom, trunnion pivot x 378 at the top edge."""
    setres(3); W, H = 540, 178; cv = F.Canvas(W, H, 61); drips = []
    bx0, bx1, by0, by1 = 42, 486, 6, 122
    WX = (122, 378); WRS = (78, 64); WYS = tuple(H - r - 1 for r in WRS)     # the rear wheel is bigger than the front one, as on the real carriage
    dark = lambda t: wood_fn(cv, 'oak', t)
    for X, WY in zip(WX, WYS): cv.put(cv.box(X - 16, WY - 6, X + 16, WY + 8, 2), dark(0.6), bevel=1.4, shadow=0.3)                                  # axle blocks
    SX = 131; SX2 = 155; lo = by0 + 13; RW = 3.5                                                                                       # the rear third sits 13 units lower, with a sloped step up (measured from the photo)
    cv.put(cv.poly([(bx0, lo), (SX, lo), (SX2, by0), (bx1, by0), (bx1, by1), (bx0, by1)]), dark(0.8), bevel=2.6, shadow=0.5)
    n = 6; ph = (by1 - by0 - 14) / n
    for i in range(1, n):                                                                                                              # faint board lines in the inner panel
        y = by0 + 7 + i * ph; cv.put(cv.box(bx0 + 7, y, bx1 - 7, y + 1.0), lambda bb: cv.flat(bb, (6, 5, 4), 0.2), bevel=0.3)
    iron = iron_fn(cv, 0.1, 0.6)
    dk = iron_fn(cv, 0.1, 0.8)
    cv.put(cv.line(bx0 + RW / 2, lo + RW / 2, SX, lo + RW / 2, RW), dk, bevel=1.4, shadow=0.3); cv.put(cv.line(SX, lo + RW / 2, SX2, by0 + RW / 2, RW), dk, bevel=1.4, shadow=0.3)     # the thin raised iron rim follows the silhouette
    cv.put(cv.line(SX2, by0 + RW / 2, bx1, by0 + RW / 2, RW), dk, bevel=1.4, shadow=0.3); cv.put(cv.line(bx0 + RW / 2, lo, bx0 + RW / 2, by1, RW), dk, bevel=1.4, shadow=0.3)
    cv.put(cv.line(bx1 - RW / 2, by0, bx1 - RW / 2, by1, RW), dk, bevel=1.4, shadow=0.3); cv.put(cv.line(bx0, by1 - RW / 2, bx1, by1 - RW / 2, RW), dk, bevel=1.4, shadow=0.3)
    for (x0, y0, x1, y1) in ((238, 34, 274, 70), (440, 34, 470, 64)):                                                                   # two small square plates
        cv.put(cv.box(x0, y0, x1, y1, 1.0), dk, bevel=1.8, shadow=0.3); cv.put(cv.box(x0 + 5, y0 + 5, x1 - 5, y1 - 5, 0.8), dark(0.6), bevel=1.2, shadow=0.1)
    for x in range(bx0 + 20, bx1 - 10, 44): bolt(cv, x, (lo if x < SX else by0) + 1.8, 1.3); bolt(cv, x, by1 - 1.8, 1.3)
    for sx in (159, 240): cv.put(cv.box(sx - 24, by0 - 4, sx + 24, by0 + 8, 2), iron, bevel=2.2, shadow=0.3)         # two bearing seats, one per trunnion                                                          # the trunnion seat
    drips += [(200, by0 + 7, 20), (430, by0 + 7, 16)]
    tyre = iron_fn(cv, 0.15, 0.55)
    for X, WY, WR in zip(WX, WYS, WRS):
        cx, cy, R = X, WY, WR; hub = R * 0.2
        cv.put(cv.ell(cx - R, cy - R, cx + R, cy + R), dark(0.7), bevel=2.6, shadow=0.45)                                              # the wheel disc behind the spokes
        cv.put(cv.ell(cx - R * 0.8, cy - R * 0.8, cx + R * 0.8, cy + R * 0.8), dark(0.4), bevel=0.3)
        for k in range(8):                                                                                                             # eight broad spokes
            a = 2 * math.pi * k / 8 + 0.2; x0, y0 = cx + math.cos(a) * hub, cy + math.sin(a) * hub; x1, y1 = cx + math.cos(a) * R * 0.84, cy + math.sin(a) * R * 0.84
            cv.put(cv.line(x0, y0, x1, y1, R * 0.10), dark(0.72 + 0.08 * (k % 2)), bevel=1.4, shadow=0.35)
        cv.put(ring_mask(cv, cx, cy, R * 0.80, R), dark(0.8), bevel=1.8, shadow=0.3)                                                   # the felloe
        cv.put(ring_mask(cv, cx, cy, R * 0.9, R), tyre, bevel=2.4, shadow=0.45)                                                       # the wide iron tyre
        for k in range(16): a = 2 * math.pi * k / 16; bolt(cv, cx + math.cos(a) * R * 0.93, cy + math.sin(a) * R * 0.93, 1.6)
        cv.put(cv.ell(cx - hub * 1.6, cy - hub * 1.6, cx + hub * 1.6, cy + hub * 1.6), dark(0.6), bevel=2.0, shadow=0.3)               # the nave, iron-bound
        cv.put(ring_mask(cv, cx, cy, hub * 1.1, hub * 1.6), tyre, bevel=2.0, shadow=0.25)
        cv.put(cv.ell(cx - hub * 0.7, cy - hub * 0.7, cx + hub * 0.7, cy + hub * 0.7), tyre, bevel=2.6, shadow=0.3)
        cv.put(ring_mask(cv, cx, cy + hub * 1.15, hub * 0.28, hub * 0.5), tyre, bevel=1.6, shadow=0.2)                                  # the linch-pin ring below the nave
        cv.put(cv.ell(cx - hub * 0.25, cy - hub * 0.25, cx + hub * 0.25, cy + hub * 0.25), lambda bb: cv.flat(bb, (12, 11, 10), 0.1), bevel=0.3)
    weather(cv, drips, 0.5); return cv, 'basilisk_c'
BARREL = [(0.00, 0.35), (0.012, 0.52), (0.03, 0.44), (0.045, 0.30), (0.06, 0.62), (0.075, 0.95), (0.13, 1.0), (0.15, 0.93), (0.19, 0.95), (0.40, 0.80), (0.42, 0.74), (0.44, 0.78), (0.80, 0.62), (0.86, 0.60), (0.89, 0.70), (0.91, 0.62), (0.93, 0.66), (0.955, 0.80), (0.985, 0.84), (1.0, 0.76)]
def barrel(cv, cx, y0, y1, half, prof=BARREL):
    p = [(t, r * half) for t, r in prof]; br = bronze_fn(cv)
    cv.put(cv.turned(cx, y0, y1, p), br, bevel=1.0, shadow=0.35, cyl=(0, 1))
    for t in (0.075, 0.15, 0.40, 0.44, 0.89, 0.93):                                                                                    # moulded bands: a dark groove with a lit lip
        y = y0 + (y1 - y0) * t; r = np.interp(t, [a for a, _ in p], [b for _, b in p]); th = (y1 - y0) / 313.0
        cv.put(cv.box(cx - r, y - 0.5 * th, cx + r, y + 0.6 * th), lambda bb: cv.flat(bb, (46, 32, 14), 0.2), bevel=0.3)
        cv.put(cv.box(cx - r, y - 1.5 * th, cx + r, y - 0.6 * th), lambda bb: cv.flat(bb, (226, 186, 110), 0.15), bevel=0.2)
    # the cascabel ball and a touch-hole with its raised pan
    th = (y1 - y0) / 313.0
    cv.put(cv.ell(cx - 0.36 * half, y0 + 0.2 * th, cx + 0.36 * half, y0 + 6 * th), br, bevel=2.0, shadow=0.2)
MEG = [(0.0, 1.0), (0.02, 1.0), (0.025, 0.96), (0.038, 0.93), (0.05, 0.90), (0.06, 0.894), (0.14, 0.894), (0.15, 0.915), (0.165, 0.918), (0.175, 0.896), (0.39, 0.896), (0.40, 0.915), (0.425, 0.92), (0.435, 0.896), (0.505, 0.896), (0.515, 0.92), (0.528, 0.926), (0.54, 0.896), (0.66, 0.894), (0.675, 0.878), (0.688, 0.815), (0.70, 0.74), (0.725, 0.70), (0.775, 0.699), (0.79, 0.748), (0.81, 0.764), (0.9, 0.775), (0.913, 0.807), (0.925, 0.82), (0.938, 0.864), (0.962, 0.864), (0.975, 0.72), (0.988, 0.56), (1.0, 0.3)]
def meg_barrel():
    """after the photos and the model of the real gun (wrought-iron hooped bars, black): flared muzzle lip with stepped rings, long body with raised hoops, narrower chamber with bands and a domed end; the trunnion keeps the old pivot (x 560)."""
    setres(2); L, T = 764.0, 137.0; half = 66.0; cx = T / 2; cv = F.Canvas(T, L, 66); p = [(t, r * half) for t, r in MEG]; iron = iron_fn(cv, 0.03, 0.95)
    cv.put(cv.turned(cx, 0.0, L, p), iron, bevel=1.0, shadow=0.35, cyl=(0, 1))
    def r_at(t): return float(np.interp(t, [a for a, _ in p], [b for _, b in p]))
    for k in range(38):                                                                                                                  # the many fine hoops along the body
        t = 0.19 + k * (0.46 / 38); y = L * t; r = r_at(t)
        cv.put(cv.box(cx - r, y, cx + r, y + 0.5, 0.2), lambda bb: cv.flat(bb, (24, 24, 27), 0.2), bevel=0.3); cv.put(cv.box(cx - r, y + 0.5, cx + r, y + 1.1, 0.2), lambda bb: cv.flat(bb, (78, 78, 84), 0.2), bevel=0.3)
    for t in (0.02, 0.036, 0.05, 0.155, 0.41, 0.52, 0.79, 0.913, 0.938, 0.968):                                                                   # the main rings: dark groove, lit lip
        y = L * t; r = r_at(t)
        cv.put(cv.box(cx - r, y - 0.6, cx + r, y + 0.7), lambda bb: cv.flat(bb, (10, 10, 12), 0.2), bevel=0.3)
        cv.put(cv.box(cx - r, y + 0.7, cx + r, y + 1.6), lambda bb: cv.flat(bb, (96, 96, 102), 0.15), bevel=0.2)
    plate = iron_fn(cv, 0.02, 1.0)
    cv.put(cv.box(cx - 24, L * 0.395, cx + 24, L * 0.395 + 22, 1.5), plate, bevel=1.8, shadow=0.3)                                        # the lifting plate on top of the body (it lies on the barrel's side here)
    tr = L * 0.733
    cv.put(cv.ell(cx - 15, tr - 15, cx + 15, tr + 15), plate, bevel=2.4, shadow=0.35)                                                    # the trunnion, end on
    cv.put(ring_mask(cv, cx, tr, 7, 15), iron_fn(cv, 0.03, 1.1), bevel=2.0, shadow=0.2)
    cv.put(cv.ell(cx - 5, tr - 5, cx + 5, tr + 5), plate, bevel=2.0, shadow=0.2)
    weather(cv, (), 0.15)
    return cv.image().rotate(90, expand=True).resize((1528, 274), Image.LANCZOS), 'basilisk'
def gun_culverin():
    setres(6); L, T = 313.0, 48.0; cv = F.Canvas(T, L, 62); barrel(cv, T - 24.7, 0.0, L, 14.6)
    cv.put(cv.ell(T - 24.7 - 2.4, 100.0, T - 24.7 + 2.4, 106.0), bronze_fn(cv), bevel=1.6, shadow=0.2)
    for dx in (-1, 1): cv.put(cv.box(T - 24.7 + dx * 13.0 - 2.5, 113.0, T - 24.7 + dx * 13.0 + 2.5, 118.0, 1), bronze_fn(cv), bevel=1.8, shadow=0.3)
    weather(cv, (), 0.6); return cv, 'gun_culverin'
def culverin_full():
    setres(6); W, H = 170, 42
    bar = F.Canvas(H, W, 63); barrel(bar, H - 5.3, 0.0, W, 5.2); weather(bar, (), 0.5)
    bi = bar.image().rotate(90, expand=True)
    cv = F.Canvas(W, H, 64)
    for x in (56, 102): cv.put(cv.box(x - 5, 17, x + 5, 27, 1), wood_fn(cv, 'oak', 0.6), bevel=1.4, shadow=0.35)
    cv.put(cv.poly([(38, 9), (118, 9), (118, 13), (110, 24), (46, 24), (38, 13)]), wood_fn(cv, 'oak', 0.9), bevel=1.5, shadow=0.45)
    cv.put(cv.box(38, 9, 118, 12, 1), wood_fn(cv, 'oak', 1.1), bevel=1.5, shadow=0.2)
    for x in (48, 90, 112): strap(cv, x - 1.6, 9, x + 1.6, 24)
    cv.put(cv.poly([(56, 10), (82, 10), (82, 5.4), (56, 6.5)]), iron_fn(cv, 0.4), bevel=1.6, shadow=0.3)
    wheel(cv, 56, 30, 12, 'oak', 10); wheel(cv, 102, 30, 12, 'oak', 10); weather(cv, ())
    im = cv.image(); bi = bi.resize(im.size, Image.LANCZOS); out = Image.new('RGBA', im.size, (0, 0, 0, 0)); out.alpha_composite(im); out.alpha_composite(bi)
    return out, 'culverin'
def main():
    ix = json.load(open(os.path.join(R, 'res/art/index.json'))); A = ix['CANNON_ART']; made = {}
    cv, key = meg_carriage()       # drawn in the photo's orientation (muzzle right) at 540 wide, then mirrored to the game's orientation (muzzle left, like every barrel and carriage) and scaled so the box is 545 long against the 764-long barrel, as in the user's full model
    made[key] = cv.image().transpose(Image.FLIP_LEFT_RIGHT).resize((1989, 654), Image.LANCZOS)
    cv, key = gun_culverin(); made[key] = cv.image().rotate(90, expand=True)
    im, key = culverin_full(); made[key] = im
    for key, im in made.items():
        f = 'CANNON_ART_%s.png' % key; im.quantize(256, method=Image.FASTOCTREE, dither=Image.NONE).save(os.path.join(R, 'res/art', f), optimize=True) if False else im.save(os.path.join(R, 'res/art', f), optimize=True)
        if key == 'basilisk_c': A[key].update(w=663, h=218, bot=218, px=468.3, mx=368.3, py=2.4, my=2.4)
        print(key, im.size, 'logical', A[key]['w'], A[key]['h'], flush=True)
    json.dump(ix, open(os.path.join(R, 'res/art/index.json'), 'w'), indent=1)
    if '--sheet' in sys.argv:
        S = Image.new('RGBA', (1600, 1150), (110, 130, 150, 255)); y = 6
        for k in ('basilisk_c', 'gun_culverin', 'culverin'):
            im = made[k]; s = min(1.0, 1500 / im.width) if k == 'basilisk_c' else 1.0; im = im.resize((int(im.width * s), int(im.height * s))); S.alpha_composite(im, (10, y)); y += im.height + 10
        S.convert('RGB').save(sys.argv[sys.argv.index('--sheet') + 1])
main()
