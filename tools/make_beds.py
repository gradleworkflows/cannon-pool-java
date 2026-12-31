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
LOOKS = [  # name, blanket colour, blanket stripe, mattress colour, pillow colour
    ('Plain linen', (206, 198, 176), None, (216, 206, 180), (232, 228, 214)),
    ('Red wool', (148, 40, 36), None, (208, 198, 172), (226, 220, 204)),
    ('Blue wool', (46, 70, 118), None, (208, 198, 172), (226, 220, 204)),
    ('Green wool', (52, 96, 62), None, (208, 198, 172), (226, 220, 204)),
    ('Striped ticking', (222, 214, 192), ((70, 90, 136), 3.2, 1.0), (214, 204, 178), (232, 228, 214)),
    ('Brown twill', (110, 78, 46), None, (200, 188, 160), (224, 214, 192))]
def bunk(look):
    name, bc, bs, mc, pc = LOOKS[look]; W, H = 66.0, 71.0
    cv = Canvas(W, H, 71 + look); sp = 'oak'
    # the back wall of the bunk space, dark
    slab(cv, 5.0, 0.5, W - 0.5, H - 0.3, sp, 0.1, shadow=0.0, tone=0.6)
    tiers = [3.0, 20.7, 38.4, 56.1]                      # top y of each tier's mattress zone
    for ty in tiers:
        base = ty + 14.0
        slab(cv, 5.0, base, W - 0.6, base + 2.6, sp, 0.3, shadow=0.55, tone=0.95)                                   # the bed boards
        cv.put(cv.box(6.0, base - 5.4, W - 3.0, base + 0.2, 1.8), lambda bb, mc=mc: cv.cloth(bb, mc, 3.0, ((70, 90, 130), 3.4, 0.8)), bevel=1.2, shadow=0.45)   # ticking mattress
        cv.put(cv.box(6.2, base - 9.0, 18.5, base - 4.0, 2.4), lambda bb, pc=pc: cv.cloth(bb, pc, 4.0), bevel=1.6, shadow=0.4)                            # pillow
        cv.put(cv.box(19.5, base - 8.0, W - 4.2, base - 4.2, 1.6), lambda bb, bc=bc, bs=bs: cv.cloth(bb, bc, 3.0, bs), bevel=1.3, shadow=0.45)             # the blanket
        cv.put(cv.box(19.5, base - 8.0, 22.5, base - 4.2, 1.2), lambda bb, bc=bc: cv.cloth(bb, tuple(int(c * 0.8) for c in bc), 3.0), bevel=1.4, shadow=0.2)  # a fold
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
    name, bc, bs, mc, pc = LOOKS[look]; W, H = 56.0, 29.0
    cv = Canvas(W, H, 91 + look); import math
    n = 60; top = []; bot = []
    for i in range(n + 1):                               # a catenary-like sag
        t = i / n; x = 5.0 + 46.0 * t; sag = 20.5 * (1 - (2 * t - 1) ** 2) ** 0.8; top.append((x, 2.0 + 4.0 * (1 - (1 - abs(2 * t - 1)) ** 0.5) + sag * 0.0)); 
    body = [(5.0 + 46.0 * i / n, 3.0 + 19.0 * math.sin(math.pi * i / n) ** 1.0) for i in range(n + 1)]
    upper = [(5.0 + 46.0 * i / n, 3.0 + 4.0 * math.sin(math.pi * i / n) ** 0.6) for i in range(n + 1)]
    pts = upper + body[::-1]
    cv.put(cv.poly(pts), lambda bb: cv.cloth(bb, (214, 204, 176) if look == 0 else mc, 3.0), bevel=1.2, shadow=0.35)
    # the blanket laid in it
    inner = [(10.0 + 36.0 * i / n, 6.0 + 12.0 * math.sin(math.pi * i / n)) for i in range(n + 1)]
    inner2 = [(10.0 + 36.0 * i / n, 8.0 + 4.0 * math.sin(math.pi * i / n) ** 0.7) for i in range(n + 1)]
    if look > 0: cv.put(cv.poly(inner + inner2[::-1]), lambda bb: cv.cloth(bb, bc, 3.0, bs), bevel=1.3, shadow=0.3)
    cv.put(cv.ell(7.0, 7.0, 15.0, 13.4), lambda bb: cv.cloth(bb, pc, 4.0), bevel=1.6, shadow=0.3)
    # gathered ends: clews of rope to a ring at each end, and short ropes up
    for sx in (1, -1):
        x0 = 5.0 if sx > 0 else 51.0
        for k in range(7):
            yy = 3.4 + k * 0.5; cv.put(cv.line(x0, yy + 4.0 * 0, x0 - sx * 3.6, 0.9 + 0.05 * k, 0.12), lambda bb: cv.flat(bb, (176, 150, 104), 0.2), bevel=0.4)
        cv.put(cv.ell(x0 - sx * 4.6 - 1.4, 0.0, x0 - sx * 4.6 + 1.4, 2.8), lambda bb: cv.flat(bb, (150, 124, 82), 0.2), bevel=1.6, shadow=0.2)
        cv.put(cv.ell(x0 - sx * 4.6 - 0.7, 0.7, x0 - sx * 4.6 + 0.7, 2.1), lambda bb: cv.flat(bb, (30, 24, 18), 0.1), bevel=0.2)
    return cv, W, H
def main():
    ix = json.load(open(os.path.join(R, 'res/art/index.json'))); A = ix['OBJ_ART']
    for look in range(6):
        for nm, fn, base in (('BunkBed', bunk, 'OBJ_bunk_bed'), ('Hammock', hammock, 'OBJ_hammock')):
            cv, W, H = fn(look); im = cv.image().resize((int(W * 12), int(H * 12)), Image.LANCZOS).quantize(256, method=Image.FASTOCTREE, dither=Image.NONE)
            sfx = '__%d' % look if look else ''; f = '%s%s.png' % (base, sfx); im.save(os.path.join(R, 'res/art', f), optimize=True)
            A[nm + sfx] = {"w": im.size[0], "h": im.size[1], "ox": im.size[0] / 2.0, "oy": float(im.size[1]), "file": f}; print(nm, look, im.size, flush=True)
    json.dump(ix, open(os.path.join(R, 'res/art/index.json'), 'w'), indent=1)
    if '--sheet' in sys.argv:
        S = Image.new('RGBA', (6 * 810, 1260), (118, 146, 168, 255))
        for look in range(6):
            a = Image.open(os.path.join(R, 'res/art', 'OBJ_bunk_bed%s.png' % ('__%d' % look if look else ''))).convert('RGBA'); b = Image.open(os.path.join(R, 'res/art', 'OBJ_hammock%s.png' % ('__%d' % look if look else ''))).convert('RGBA')
            S.alpha_composite(a, (look * 810 + 5, 5)); S.alpha_composite(b.resize((b.width * 1, b.height * 1)), (look * 810 + 5, 870 - 0)) if False else S.alpha_composite(b, (look * 810 + 5, 900))
        S.convert('RGB').resize((1800, 420)).save('/tmp/fv/beds_new.png')
main()
