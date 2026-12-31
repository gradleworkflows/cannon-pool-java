#!/usr/bin/env python3
"""Draws the four-tier naval bunk and the hammock (with real wood, cloth and rope textures) in 6 textile looks.
Writes res/art/OBJ_bunk_bed[__k].png and OBJ_hammock[__k].png and registers BunkBed / Hammock [__k] in res/art/index.json."""
import sys, os, json
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from PIL import Image
import furnlib
from furnlib import *
from make_furniture2 import slab, post, rod, quad, brass_fitting
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
# name, blanket (texture, colour or None = the map's own colours, hue turn), mattress ticking colour, pillow colour
LOOKS = [('Plain linen', ('linen_1', (222, 212, 188), 0), (214, 206, 184), (234, 230, 216)),
         ('Red wool', ('wool_1', (150, 36, 32), 0), (206, 198, 174), (228, 222, 206)),
         ('Blue knit', ('knit_blue_1', None, 0), (206, 198, 174), (228, 222, 206)),
         ('Green twill', ('twill_1', (66, 112, 70), 0), (206, 198, 174), (228, 222, 206)),
         ('Red plaid', ('plaid_red_1', None, 0), (214, 204, 178), (232, 228, 214)),
         ('Dark plaid', ('plaid_dark_1', None, 0), (214, 204, 178), (232, 228, 214)),
         ('Brown canvas', ('canvas_1', None, 0), (200, 188, 160), (224, 214, 192)),
         ('Cream knit', ('knit_1', None, 0), (214, 204, 178), (232, 228, 214))]
def blanket(cv, bl, scale=0.45):
    tx, col, hue = bl
    return lambda bb: cv.fabric(bb, tx, col, scale, 1.7, hue)
def ticking(cv, mc):
    def f(bb):
        x0, y0, x1, y1 = bb; w = x1 - x0
        a = cv.fabric(bb, 'linen_1', mc, 0.35, 1.4); b = cv.fabric(bb, 'canvas_1', (70, 92, 138), 0.35, 1.2)
        xs = np.arange(w, dtype=np.float32)[None, :]; m = (np.mod(xs, 3.4 * furnlib.K) < 1.1 * furnlib.K)[..., None]
        return np.where(m, b, a)
    return f
def bunk(look):
    name, bl, mc, pc = LOOKS[look]; W, H = 66.0, 71.0
    cv = Canvas(W, H, 71 + look); sp = 'oak'
    # the back wall of the bunk space, dark
    slab(cv, 5.0, 0.5, W - 0.5, H - 0.3, sp, 0.1, shadow=0.0, tone=0.6)
    tiers = [3.0, 20.7, 38.4, 56.1]                      # top y of each tier's mattress zone
    for ty in tiers:
        base = ty + 14.0
        slab(cv, 5.0, base, W - 0.6, base + 2.6, sp, 0.3, shadow=0.55, tone=0.95)                                   # the bed boards
        cv.put(cv.box(6.0, base - 5.4, W - 3.0, base + 0.2, 1.8), ticking(cv, mc), bevel=1.2, shadow=0.45)   # ticking mattress
        cv.put(cv.box(6.2, base - 9.0, 18.5, base - 4.0, 2.4), lambda bb, pc=pc: cv.fabric(bb, 'linen_1', pc, 0.3, 1.3), bevel=1.6, shadow=0.4)                            # pillow
        cv.put(cv.box(19.5, base - 8.0, W - 4.2, base - 4.2, 1.6), blanket(cv, bl), bevel=1.3, shadow=0.45)             # the blanket
        cv.put(cv.box(19.5, base - 8.0, 22.5, base - 4.2, 1.2), lambda bb: cv.flat(bb, (70, 60, 50), 0.1), bevel=1.4, shadow=0.2)  # a fold
        slab(cv, W - 3.2, base - 7.4, W - 0.6, base + 2.6, sp, 0.4, shadow=0.5)                                      # the lee board along the front
        slab(cv, W - 3.8, base - 7.8, W - 0.2, base - 6.8, sp, 0.3, shadow=0.0, tone=1.15, bevel=1.4)
    # the end frame: panelled head board with iron rings
    slab(cv, 0.2, 0.2, 6.2, H - 0.2, sp, 0.3, shadow=0.5, tone=0.85)
    for k in range(4):
        y0 = 0.8 + k * 17.7; cv.put(cv.box(0.9, y0, 5.6, y0 + 15.6, 0.2), lambda bb: cv.wood(bb, sp, True, 0.75), bevel=1.3, shadow=0.0)
        cv.put(cv.ell(1.9, y0 + 5.0, 4.6, y0 + 7.7), cv.iron_tex, bevel=1.6, shadow=0.3); cv.put(cv.ell(2.6, y0 + 5.7, 3.9, y0 + 7.0), lambda bb: cv.flat(bb, (16, 12, 10), 0.1), bevel=0.2)
    for y in (0.4, H - 1.0): cv.put(cv.box(0.2, y, 6.2, y + 0.8), cv.iron_tex, bevel=1.0, shadow=0.2)
    post(cv, W - 1.6, 0.0, H, [(0, 0.8), (0.03, 1.0), (0.06, 0.7), (1, 0.8)], sp, 0.4, 0.9)
    return cv, W, H
def hammock(look):
    name, bl, mc, pc = LOOKS[look]; W, H = 56.0, 29.0
    cv = Canvas(W, H, 91 + look); import math
    n = 90; xa, xb = 8.0, 48.0
    X = lambda t: xa + (xb - xa) * t
    sn = lambda t, e: math.sin(math.pi * t) ** e
    c = lambda t: 6.0 + 10.5 * sn(t, 1.0)                     # the line the hammock hangs along
    belly = lambda t: c(t) + 0.3 + 6.8 * sn(t, 0.62)
    rim = lambda t: c(t) - 0.6 + 0.35 * math.sin(t * 23.0) * sn(t, 0.5) + 0.2 * math.sin(t * 51.0 + 1.0) * sn(t, 0.5)
    ts = [i / n for i in range(n + 1)]
    can = lambda bb: cv.fabric(bb, 'canvas_1', (176, 162, 128), 0.5, 1.7)
    dark = lambda bb: cv.fabric(bb, 'canvas_1', (112, 100, 74), 0.5, 1.7)
    # the far side of the cloth, in shade
    cv.put(cv.poly([(X(t), rim(t) - 0.4) for t in ts] + [(X(t), belly(t) - 0.6) for t in ts[::-1]]), dark, bevel=0.8, shadow=0.45)
    # the bedding: a mattress and a blanket rolled in, heaped above the rim
    lo, hi = 0.17, 0.86
    bu = [(X(lo + (hi - lo) * u), c(lo + (hi - lo) * u) - 0.6 - 3.6 * sn(u, 0.55)) for u in [i / 50 for i in range(51)]]
    bd = [(X(lo + (hi - lo) * u), c(lo + (hi - lo) * u) + 2.0) for u in [i / 50 for i in range(51)]]
    cv.put(cv.poly(bu + bd[::-1]), blanket(cv, bl, 0.5), bevel=1.0, shadow=0.35)
    for k in (0.3, 0.5, 0.7):                                                                         # folds of the blanket
        tt = lo + (hi - lo) * k; cv.put(cv.line(X(tt), c(tt) - 0.6 - 3.3 * sn(k, 0.55), X(tt) + 0.5, c(tt) + 1.2, 0.16), lambda bb: cv.flat(bb, (36, 26, 22), 0.1), bevel=0.2)
    cv.put(cv.ell(X(0.05), c(0.1) - 2.9, X(0.05) + 8.8, c(0.1) + 1.6), lambda bb: cv.fabric(bb, 'linen_1', pc, 0.3, 1.3), bevel=1.0, shadow=0.35)       # the pillow
    # the near side of the cloth: it hides the foot of the bedding, with a hem and stitching along its top edge
    near = [(X(t), rim(t)) for t in ts] + [(X(t), belly(t)) for t in ts[::-1]]
    cv.put(cv.poly(near), can, bevel=0.9, shadow=0.5)
    for k in range(16):                                                                               # sag creases in the cloth
        t = 0.2 + 0.04 * k + 0.012 * math.sin(k * 7.0); cv.put(cv.line(X(t), rim(t) + 1.7, X(t) + (0.5 - t) * 3.5 + 0.3 * math.sin(k * 3.0), belly(t) - 0.5 - 0.6 * (k % 3), 0.09 + 0.05 * (k % 2)), lambda bb: cv.flat(bb, (84, 74, 52), 0.3), bevel=0.15)
    cv.put(cv.poly([(X(t), rim(t)) for t in ts] + [(X(t), rim(t) + 1.1) for t in ts[::-1]]), lambda bb: cv.fabric(bb, 'canvas_1', (160, 146, 112), 0.5, 1.5), bevel=0.7, shadow=0.1)
    cv.put(cv.poly([(X(t), rim(t) + 1.15) for t in ts] + [(X(t), rim(t) + 1.35) for t in ts[::-1]]), lambda bb: cv.flat(bb, (70, 60, 42), 0.2), bevel=0.0)
    # pleats gathering into each end
    for sx, xe in ((1, xa), (-1, xb)):
        for k in range(10):
            f = k / 9.0; tt = 0.16 * (0.3 + 0.7 * f); x1 = X(tt) if sx > 0 else X(1 - tt)
            y1 = rim(tt) + (belly(tt) - rim(tt)) * f * 0.95 + 0.6
            cv.put(cv.line(xe, c(0.0) - 0.4 + 0.7 * f, x1, y1, 0.13), lambda bb: cv.flat(bb, (100, 86, 58), 0.2), bevel=0.15)
    # the clews: cords from the gathered cloth to an iron ring
    for sx, xe in ((1, xa), (-1, xb)):
        rx, ry = xe - sx * 4.8, 2.2
        for k in range(14):
            yy = c(0.0) - 0.4 + (k - 7) * 0.2
            cv.put(cv.line(xe + sx * 0.4, yy + 0.5, rx, ry + (k - 7) * 0.05, 0.11), lambda bb: cv.fabric(bb, 'canvas_1', (150, 128, 88), 0.12, 1.6), bevel=0.3, shadow=0.03)
        cv.put(cv.ell(rx - 1.5, ry - 1.5, rx + 1.5, ry + 1.5), cv.iron_tex, bevel=1.0, shadow=0.3)
        cv.put(cv.ell(rx - 0.9, ry - 0.9, rx + 0.9, ry + 0.9), lambda bb: cv.flat(bb, (22, 18, 14), 0.1), bevel=0.2)
    return cv, W, H
def main():
    ix = json.load(open(os.path.join(R, 'res/art/index.json'))); A = ix['OBJ_ART']
    for look in range(len(LOOKS)):
        for nm, fn, base in (('BunkBed', bunk, 'OBJ_bunk_bed'), ('Hammock', hammock, 'OBJ_hammock')):
            cv, W, H = fn(look); im = cv.image().resize((int(W * 12), int(H * 12)), Image.LANCZOS).quantize(256, method=Image.FASTOCTREE, dither=Image.NONE)
            sfx = '__%d' % look if look else ''; f = '%s%s.png' % (base, sfx); im.save(os.path.join(R, 'res/art', f), optimize=True)
            A[nm + sfx] = {"w": im.size[0], "h": im.size[1], "ox": im.size[0] / 2.0, "oy": float(im.size[1]), "file": f}; print(nm, look, im.size, flush=True)
    json.dump(ix, open(os.path.join(R, 'res/art/index.json'), 'w'), indent=1)
    if '--sheet' in sys.argv:
        S = Image.new('RGBA', (len(LOOKS) * 810, 1260), (118, 146, 168, 255))
        for look in range(len(LOOKS)):
            a = Image.open(os.path.join(R, 'res/art', 'OBJ_bunk_bed%s.png' % ('__%d' % look if look else ''))).convert('RGBA'); b = Image.open(os.path.join(R, 'res/art', 'OBJ_hammock%s.png' % ('__%d' % look if look else ''))).convert('RGBA')
            S.alpha_composite(a, (look * 810 + 5, 5)); S.alpha_composite(b.resize((b.width * 1, b.height * 1)), (look * 810 + 5, 870 - 0)) if False else S.alpha_composite(b, (look * 810 + 5, 900))
        S.convert('RGB').resize((2400, 560)).save('/tmp/fv/beds_new.png')
main()
