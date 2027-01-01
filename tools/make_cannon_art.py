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
def iron_fn(cv, rust=0.5):
    def f(bb):
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; det = _norm(cv, 'metal', 'iron', bb, 0.7)
        col = np.array([58, 58, 62], np.float32)[None, None, :] * (0.55 + 0.75 * det[..., None]); n = _blotch(cv, w, h, F.K * 1.6)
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
    setres(3); W, H = 506, 200; cv = F.Canvas(W, H, 61)
    for x in (115, 400): cv.put(cv.box(x - 26, 112, x + 26, 146, 3), wood_fn(cv, 'oak', 0.6), bevel=1.6, shadow=0.4)                  # the axle beams
    cv.put(cv.box(8, 100, 498, 126, 3), wood_fn(cv, 'oak', 0.7), bevel=1.6, shadow=0.45)                                              # the sole beam
    planks = [(14, 38, 0.95), (38, 62, 0.82), (62, 84, 1.0), (84, 108, 0.88)]
    for i, (y0, y1, tn) in enumerate(planks):                                                                                        # the bed: four heavy planks, each its own grain and tone
        cv.put(cv.box(8, y0, 498, y1 - 0.5, 1.2), wood_fn(cv, 'oak', tn), bevel=1.8, shadow=0.35 if i == 0 else 0.15)
        cv.put(cv.box(8, y1 - 1.2, 498, y1 - 0.2), lambda bb: cv.flat(bb, (20, 12, 7), 0.15), bevel=0.3)
    for x in (97, 236, 318, 440):                                                                                                      # plank joints: a dark gap and a lit edge
        i = (x // 100) % 4; y0, y1, _ = planks[i]; cv.put(cv.box(x, y0, x + 1.6, y1 - 1), lambda bb: cv.flat(bb, (18, 10, 6), 0.2), bevel=0.4)
    cv.put(cv.box(4, 9, 502, 24, 3), wood_fn(cv, 'oak', 1.15), bevel=2.2, shadow=0.4)                                                # the top rail
    drips = []
    for x in (36, 178, 330, 468):                                                                                                      # iron straps, each with its bolts
        bl = [(x - 4, y) for y in (26, 50, 74, 98, 116)] + [(x + 4, y) for y in (38, 62, 86, 108)]; strap(cv, x - 8, 8, x + 8, 126, bl); drips += [(x - 4, 50, 22), (x + 4, 86, 18), (x - 4, 116, 14)]
    for x in (128, 378):                                                                                                               # the iron trunnion caps
        cv.put(cv.poly([(x - 32, 24), (x - 24, 5), (x + 24, 5), (x + 32, 24)]), iron_fn(cv, 0.6), bevel=2.6, shadow=0.45)
        cv.put(cv.box(x - 16, 2, x + 16, 11, 2), iron_fn(cv, 0.4), bevel=2.2, shadow=0.3)
        for dx in (-23, 23): bolt(cv, x + dx, 15, 2.8)
    strap(cv, 3, 24, 14, 100, [(8.5, 34), (8.5, 62), (8.5, 90)]); strap(cv, 492, 24, 503, 100, [(497.5, 34), (497.5, 62), (497.5, 90)])
    # carved work on the side, as on the real carriage (oak and iron, 1934, copied from the 17th-century carved panel): thistles and a lettered panel
    from PIL import ImageFont
    font = os.path.join(R, 'tools', 'LibreBaskerville-Regular.ttf')
    def carve(maskfn):
        cv.put(maskfn(0.0), lambda bb: cv.flat(bb, (30, 18, 10), 0.2), bevel=0.6)                    # the cut
        cv.put(maskfn(0.7), lambda bb: cv.flat(bb, (214, 168, 122), 0.2), bevel=0.3) if False else None
    def letters(txt, x, y, size):
        f = ImageFont.truetype(font, int(size * F.K))
        def mk(dx, dy): return cv.mask(lambda d, k: d.text(((x + dx) * k, (y + dy) * k), txt, font=f, fill=255))
        cv.put(mk(0.55, 0.7), lambda bb: cv.flat(bb, (200, 158, 112), 0.1), bevel=0.2)               # the lit lower edge of the cut
        cv.put(mk(0, 0), lambda bb: cv.flat(bb, (26, 16, 9), 0.2), bevel=0.3)                        # the cut itself
    def thistle(cx, cy, k, flip=1):
        def draw(dx, dy, col):
            cv.put(cv.line(cx + dx, cy + 26 * k + dy, cx + dx + 2 * flip, cy + 2 * k + dy, 1.4), lambda bb: cv.flat(bb, col, 0.2), bevel=0.2)                          # the stem
            for sx in (-1, 1): cv.put(cv.poly([(cx + dx, cy + 20 * k + dy), (cx + dx + sx * 13 * k, cy + 10 * k + dy), (cx + dx + sx * 4 * k, cy + 19 * k + dy)]), lambda bb: cv.flat(bb, col, 0.2), bevel=0.2)   # leaves
            cv.put(cv.ell(cx + dx + 2 * flip - 5 * k, cy - 3 * k + dy, cx + dx + 2 * flip + 5 * k, cy + 7 * k + dy), lambda bb: cv.flat(bb, col, 0.2), bevel=0.2)            # the bulb
            for a in (-50, -25, 0, 25, 50):
                r = math.radians(a - 90); cv.put(cv.line(cx + dx + 2 * flip, cy - 2 * k + dy, cx + dx + 2 * flip + math.cos(r) * 10 * k, cy - 2 * k + dy + math.sin(r) * 10 * k, 1.0), lambda bb: cv.flat(bb, col, 0.2), bevel=0.2)   # the purple crown, as spines
        draw(0.6, 0.8, (200, 158, 112)); draw(0, 0, (30, 18, 10))
    thistle(98, 46, 1.2); thistle(415, 46, 1.2, -1)
    cv.put(cv.box(226, 40, 318, 96, 1.5), lambda bb: cv.flat(bb, (18, 10, 6), 0.1), bevel=0.4)                                                       # a sunk panel with the lettering
    cv.put(cv.box(228, 42, 316, 94, 1.0), wood_fn(cv, 'oak', 0.78), bevel=1.4, shadow=0.0)
    letters('MONS', 236, 44, 17); letters('MEG', 248, 67, 17)
    for (x, y) in ((20, 40), (20, 84)):                                                                                                  # iron eyes and hooks at the rear for the recoil chains
        cv.put(ring_mask(cv, x, y, 3.4, 7.2), iron_fn(cv, 0.3), bevel=2.0, shadow=0.4); cv.put(cv.box(x - 9, y - 1.6, x - 3, y + 1.6, 0.8), iron_fn(cv, 0.3), bevel=1.6, shadow=0.3)
    wheel(cv, 115, 150, 50, 'oak', 12); wheel(cv, 400, 150, 50, 'oak', 12)
    weather(cv, drips); return cv, 'basilisk_c'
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
    cv, key = meg_carriage(); made[key] = cv.image()
    cv, key = gun_culverin(); made[key] = cv.image().rotate(90, expand=True)
    im, key = culverin_full(); made[key] = im
    for key, im in made.items():
        f = 'CANNON_ART_%s.png' % key; im.quantize(256, method=Image.FASTOCTREE, dither=Image.NONE).save(os.path.join(R, 'res/art', f), optimize=True) if False else im.save(os.path.join(R, 'res/art', f), optimize=True)
        print(key, im.size, 'logical', A[key]['w'], A[key]['h'], flush=True)
    if '--sheet' in sys.argv:
        S = Image.new('RGBA', (1600, 1150), (110, 130, 150, 255)); y = 6
        for k in ('basilisk_c', 'gun_culverin', 'culverin'):
            im = made[k]; s = min(1.0, 1500 / im.width) if k == 'basilisk_c' else 1.0; im = im.resize((int(im.width * s), int(im.height * s))); S.alpha_composite(im, (10, y)); y += im.height + 10
        S.convert('RGB').save(sys.argv[sys.argv.index('--sheet') + 1])
main()
