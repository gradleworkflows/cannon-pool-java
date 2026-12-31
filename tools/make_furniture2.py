#!/usr/bin/env python3
"""Draws the new furniture (seats, benches, tables, desks, chests, cupboards, berths, cot) with procedural textures, writes res/art/OBJ_furn_<id>.png and registers them.
usage: make_furniture2.py [ids...] [--sheet out.png] [--noreg]"""
import sys, os, json
import numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from furnlib import *
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

def wd(cv, sp, **kw): return lambda bb: cv.wood(bb, sp, **kw)
def post(cv, cx, y0, y1, prof, sp, shadow=0.4, tone=1.0):
    m = cv.turned(cx, y0, y1, prof); cv.put(m, lambda bb: cv.wood(bb, sp, True, tone), bevel=0.6, shadow=shadow, cyl=(0, 1))
def slab(cv, x0, y0, x1, y1, sp, r=0.3, vert=False, shadow=0.35, tone=1.0, bevel=1.0):
    cv.put(cv.box(x0, y0, x1, y1, r), lambda bb: cv.wood(bb, sp, vert, tone), bevel=bevel, shadow=shadow)
    if x1 - x0 > 3 and y1 - y0 > 1.1 and shadow > 0:                                  # a rounded edge: a bright line on top, a dark line under it
        cv.put(cv.box(x0 + 0.25, y0 + 0.08, x1 - 0.25, y0 + 0.22), lambda bb: cv.flat(bb, (255, 226, 190), 0.1), bevel=0.15)
        cv.put(cv.box(x0 + 0.25, y1 - 0.28, x1 - 0.25, y1 - 0.1), lambda bb: cv.flat(bb, (18, 9, 5), 0.1), bevel=0.15)
def rod(cv, x0, y0, x1, y1, w, sp, shadow=0.3, tone=1.0):
    cv.put(cv.line(x0, y0, x1, y1, w), lambda bb: cv.wood(bb, sp, abs(y1 - y0) > abs(x1 - x0), tone), bevel=0.7, shadow=shadow)
def quad(cv, pts, sp, vert=True, shadow=0.35, tone=1.0, bevel=0.8):
    cv.put(cv.poly(pts), lambda bb: cv.wood(bb, sp, vert, tone), bevel=bevel, shadow=shadow)
def panel(cv, x0, y0, x1, y1, sp, inset=0.9, tone=0.78):
    """a framed panel (door / drawer front): moulded rails and stiles round a raised centre with cross grain, lit top-left and shadowed bottom-right"""
    slab(cv, x0, y0, x1, y1, sp, 0.1, shadow=0.3)
    ix0, iy0, ix1, iy1 = x0 + inset, y0 + inset, x1 - inset, y1 - inset
    if ix1 - ix0 < 1.0 or iy1 - iy0 < 1.0: return
    cv.put(cv.box(ix0 - 0.18, iy0 - 0.18, ix1 + 0.18, iy1 + 0.18), lambda bb: cv.flat(bb, (14, 8, 5), 0.1), bevel=0.1)          # the dark groove
    cv.put(cv.box(ix0, iy0, ix1, iy1, 0.1), lambda bb: cv.wood(bb, sp, (iy1 - iy0) > (ix1 - ix0) * 1.3, tone), bevel=1.3, shadow=0.0)
    m = min(0.45, inset * 0.45)
    if ix1 - ix0 > 6 and iy1 - iy0 > 5: stringing(cv, ix0 + m * 2.2, iy0 + m * 2.2, ix1 - m * 2.2, iy1 - m * 2.2)
    if ix1 - ix0 > 9 and iy1 - iy0 > 9: rosette(cv, (ix0 + ix1) / 2, (iy0 + iy1) / 2, min(1.6, (ix1 - ix0) * 0.12))
    cv.put(cv.box(ix0 + m, iy0 + m, ix1 - m, iy0 + m * 1.5), lambda bb: cv.flat(bb, (255, 232, 200), 0.1), bevel=0.1)       # moulding highlights
    cv.put(cv.box(ix0 + m, iy0 + m, ix0 + m * 1.5, iy1 - m), lambda bb: cv.flat(bb, (255, 232, 200), 0.1), bevel=0.1)
    cv.put(cv.box(ix0 + m, iy1 - m * 1.5, ix1 - m, iy1 - m), lambda bb: cv.flat(bb, (20, 10, 6), 0.1), bevel=0.1)
    cv.put(cv.box(ix1 - m * 1.5, iy0 + m, ix1 - m, iy1 - m), lambda bb: cv.flat(bb, (20, 10, 6), 0.1), bevel=0.1)
def stringing(cv, x0, y0, x1, y1, col=(224, 196, 140)):
    for (a, b, c, d) in ((x0, y0, x1, y0 + 0.12), (x0, y1 - 0.12, x1, y1), (x0, y0, x0 + 0.12, y1), (x1 - 0.12, y0, x1, y1)):
        cv.put(cv.box(a, b, c, d), lambda bb: cv.flat(bb, col, 0.1), bevel=0.1)
def rosette(cv, x, y, r, sp='oak'):
    cv.put(cv.ell(x - r, y - r, x + r, y + r), lambda bb: cv.wood(bb, sp, False, 0.85), bevel=1.6, shadow=0.35)
    for k in range(8):
        a = k * np.pi / 4; cv.put(cv.ell(x + np.cos(a) * r * 0.5 - r * 0.28, y + np.sin(a) * r * 0.5 - r * 0.28, x + np.cos(a) * r * 0.5 + r * 0.28, y + np.sin(a) * r * 0.5 + r * 0.28), lambda bb: cv.wood(bb, sp, False, 1.15), bevel=1.2)
    cv.put(cv.ell(x - r * 0.25, y - r * 0.25, x + r * 0.25, y + r * 0.25), cv.brass_tex, bevel=1.5, shadow=0.2)
def hinges(cv, x, y0, y1, side=1):
    for y in (y0 + 1.2, y1 - 1.2):
        cv.put(cv.box(x - 0.9 * side if side > 0 else x, y - 0.35, x if side > 0 else x + 0.9, y + 0.35, 0.1), cv.iron_tex, bevel=1.2, shadow=0.3)
def cornice(cv, x0, x1, y, sp, h=1.8):
    """a moulded cornice with dentils"""
    slab(cv, x0 - 0.5, y, x1 + 0.5, y + h * 0.55, sp, 0.2, shadow=0.55, tone=1.12)
    slab(cv, x0, y + h * 0.55, x1, y + h, sp, 0.1, shadow=0.3, tone=0.85)
    n = int((x1 - x0) / 0.9)
    for i in range(n): cv.put(cv.box(x0 + 0.3 + i * (x1 - x0 - 0.6) / n, y + h * 0.6, x0 + 0.3 + i * (x1 - x0 - 0.6) / n + 0.42, y + h - 0.1), lambda bb: cv.wood(bb, sp, True, 1.2), bevel=0.8)
def drawer(cv, x0, y0, x1, y1, sp, pull=True):
    panel(cv, x0, y0, x1, y1, sp, 0.55, 0.85)
    if pull:
        if x1 - x0 > 7: brass_fitting(cv, x0 + (x1 - x0) * 0.3, (y0 + y1) / 2, 0.9, 0.9, 'pull'); brass_fitting(cv, x0 + (x1 - x0) * 0.7, (y0 + y1) / 2, 0.9, 0.9, 'pull')
        else: brass_fitting(cv, (x0 + x1) / 2, (y0 + y1) / 2, 1.0, 1.0, 'pull')
        if x1 - x0 > 5: brass_fitting(cv, (x0 + x1) / 2, (y0 + y1) / 2 - 0.1, 0.5, 0.8, 'plate')
def foot_bun(cv, cx, y0, y1, w, sp): post(cv, cx, y0, y1, [(0, w * 0.6), (0.35, w * 0.5), (0.7, w), (1, w * 0.7)], sp)

# ---------------------------------------------------------------- seats
def stool():
    cv = Canvas(13, 15, 11); sp = 'oak'
    for x in (3.6, 9.4): post(cv, x, 3.0, 14.2, [(0, 0.5), (0.3, 0.7), (0.5, 0.55), (0.8, 0.7), (1, 0.5)], sp, 0.2, 0.7)
    quad(cv, [(1.7, 3.0), (3.1, 3.0), (2.5, 14.8), (1.2, 14.8)], sp); quad(cv, [(11.9, 3.0), (10.4, 3.0), (10.9, 14.8), (12.2, 14.8)], sp)
    rod(cv, 2.2, 9.4, 10.8, 9.4, 0.7, sp)
    for x in (2.2, 10.8): cv.put(cv.ell(x - 0.9, 8.5, x + 0.9, 10.3), wd(cv, sp), bevel=1.2)
    slab(cv, 0.6, 1.2, 12.4, 3.4, sp, 0.7, shadow=0.45)
    slab(cv, 0.9, 1.0, 12.1, 1.9, sp, 0.4, bevel=1.4, shadow=0.0, tone=1.15)
    return cv
def domestic_chair():
    cv = Canvas(16, 27, 12); sp = 'elm'
    for x in (4.4, 11.6): post(cv, x, 14.8, 26.7, [(0, 0.45), (0.3, 0.6), (0.5, 0.42), (0.75, 0.6), (1, 0.38)], sp, 0.2, 0.7)
    # back posts (the rear legs go up to a turned finial)
    for x, fl in ((2.3, 1), (13.7, -1)): post(cv, x, 0.4, 24.5, [(0, 0.6), (0.05, 0.85), (0.1, 0.55), (0.2, 0.7), (0.5, 0.75), (0.8, 0.8), (1, 0.55)], sp, 0.4)
    for y, h in ((3.2, 1.7), (6.8, 1.7), (10.4, 1.7)):   # three arched slats
        pts = [(2.4, y + 0.3)] + [(2.4 + 11.2 * i / 20, y - 0.55 * np.sin(np.pi * i / 20) + 0.0) for i in range(21)] + [(13.6, y + h + 0.3)] + [(2.4 + 11.2 * i / 20, y + h - 0.55 * np.sin(np.pi * i / 20)) for i in range(20, -1, -1)]
        quad(cv, pts, sp, False, 0.45)
    cv.put(cv.poly([(1.6, 14.0), (14.4, 14.0), (15.2, 17.4), (0.8, 17.4)]), lambda bb: cv.rush(bb), bevel=0.8, shadow=0.5)
    slab(cv, 0.8, 17.0, 15.2, 18.2, sp, 0.3, shadow=0.45)
    for x in (2.0, 14.0): post(cv, x, 18.0, 26.8, [(0, 0.7), (0.15, 0.55), (0.3, 0.8), (0.5, 0.55), (0.75, 0.65), (0.9, 0.5), (1, 0.6)], sp, 0.5)
    rod(cv, 2.4, 22.4, 13.6, 22.4, 0.55, sp)
    return cv
def windsor_chair():
    cv = Canvas(16, 27, 13); sp = 'oak'; sp2 = 'walnut'
    for x in (5.0, 11.0): post(cv, x, 15.2, 26.6, [(0, 0.45), (0.5, 0.4), (1, 0.35)], sp2, 0.2, 0.7)
    # spindles
    for i in range(9):
        t = i / 8; xb = 3.2 + 9.6 * t; xt = 2.2 + 11.6 * t; rod(cv, xb, 15.4, xt, 3.2, 0.5, sp, 0.25)
    # hoop / comb rail
    pts = [(1.8, 5.6)] + [(1.8 + 12.4 * i / 24, 2.8 - 2.2 * np.sin(np.pi * i / 24)) for i in range(25)] + [(14.2, 5.6)] + [(14.2 - 12.4 * i / 24, 4.6 - 2.4 * np.sin(np.pi * i / 24)) for i in range(25)]
    quad(cv, pts, sp, False, 0.5, 1.05)
    slab(cv, 0.9, 14.6, 15.1, 17.0, sp, 1.0, shadow=0.55)                                 # saddle seat
    slab(cv, 1.4, 14.5, 14.6, 15.3, sp, 0.4, shadow=0.0, tone=1.2, bevel=1.5)
    quad(cv, [(2.4, 17.0), (4.2, 17.0), (3.4, 26.7), (1.8, 26.7)], sp2, True, 0.4); quad(cv, [(13.6, 17.0), (11.8, 17.0), (12.6, 26.7), (14.2, 26.7)], sp2, True, 0.4)
    for (xa, xb) in ((2.8, 3.6), (13.2, 12.4)):
        cv.put(cv.ell(xa - 0.9, 20.3, xa + 0.9, 21.7), wd(cv, sp2), bevel=1.2)
    rod(cv, 3.0, 22.2, 13.0, 22.2, 0.55, sp2)
    return cv
def folding_chair():
    cv = Canvas(15, 24, 14); sp = 'teak'
    for x in (2.2, 12.8): post(cv, x, 0.6, 23.0, [(0, 0.4), (0.04, 0.6), (0.08, 0.4), (0.4, 0.5), (1, 0.4)], sp, 0.3, 0.8)
    cv.put(cv.box(2.8, 1.8, 12.2, 9.4, 0.4), lambda bb: cv.leather(bb, (96, 56, 28)), bevel=1.1, shadow=0.5)   # leather back
    for y in (2.6, 8.6): cv.put(cv.box(2.8, y - 0.15, 12.2, y + 0.15), lambda bb: cv.flat(bb, (40, 22, 12)), bevel=0.2)
    cv.put(cv.poly([(2.0, 11.0), (13.0, 11.0), (12.6, 12.6), (2.4, 12.6)]), lambda bb: cv.leather(bb, (92, 54, 26)), bevel=0.9, shadow=0.55)
    slab(cv, 1.6, 10.4, 13.4, 11.2, sp, 0.3, shadow=0.4)
    rod(cv, 3.0, 12.4, 12.0, 23.0, 0.9, sp, 0.5); rod(cv, 12.0, 12.4, 3.0, 23.0, 0.9, sp, 0.5)
    brass_fitting(cv, 7.5, 17.6, 1.2, 1.2, 'pull')
    for x in (2.6, 12.4): cv.put(cv.box(x - 0.55, 22.0, x + 0.55, 23.4, 0.2), cv.brass_tex, bevel=1.0, shadow=0.3)
    return cv
def concertina_chair():
    cv = Canvas(17, 26, 15); sp = 'teak'
    for x in (2.6, 14.4): post(cv, x, 0.5, 11.2, [(0, 0.5), (0.08, 0.75), (0.16, 0.45), (0.5, 0.55), (1, 0.5)], sp, 0.3, 0.8)
    cv.put(cv.box(3.2, 2.6, 13.8, 10.4, 0.5), lambda bb: cv.leather(bb, (84, 52, 30)), bevel=1.1, shadow=0.5)
    for y in (3.4, 9.6): cv.put(cv.box(3.2, y - 0.12, 13.8, y + 0.12), lambda bb: cv.flat(bb, (34, 20, 12)), bevel=0.2)
    # arms
    slab(cv, 0.8, 11.0, 3.6, 12.0, sp, 0.4); slab(cv, 13.4, 11.0, 16.2, 12.0, sp, 0.4)
    cv.put(cv.poly([(3.2, 12.4), (13.8, 12.4), (13.2, 14.4), (3.8, 14.4)]), lambda bb: cv.leather(bb, (80, 48, 26)), bevel=0.9, shadow=0.55)
    slab(cv, 2.4, 11.8, 14.6, 12.6, sp, 0.3, shadow=0.45)
    n = 3; w = 11.6 / n
    for i in range(n):
        xa = 2.7 + w * i; xb = xa + w
        rod(cv, xa, 12.8, xb, 24.8, 0.75, sp, 0.35); rod(cv, xb, 12.8, xa, 24.8, 0.75, sp, 0.35)
        for xx, yy in ((xa + w / 2, 18.8),): brass_fitting(cv, xx, yy, 1.0, 1.0, 'pull')
    for x in (2.2, 14.2): cv.put(cv.box(x - 0.6, 24.0, x + 0.6, 25.4, 0.2), cv.brass_tex, bevel=1.0, shadow=0.3)
    return cv

# ---------------------------------------------------------------- benches
def mess_bench():
    cv = Canvas(44, 15, 16); sp = 'pine'
    for x in (5.0, 39.0):
        quad(cv, [(x - 2.6, 3.6), (x + 2.6, 3.6), (x + 3.8, 14.9), (x - 3.8, 14.9)], sp, True, 0.5, 0.85)
        cv.put(cv.poly([(x - 1.0, 9.0), (x + 1.0, 9.0), (x + 1.4, 14.9), (x - 1.4, 14.9)]), lambda bb: cv.flat(bb, (16, 10, 6), 0.1), bevel=0.2)
    rod(cv, 5.0, 11.2, 39.0, 11.2, 0.9, sp, 0.4)
    slab(cv, 0.4, 0.6, 43.6, 3.8, sp, 0.5, shadow=0.5)
    slab(cv, 0.8, 0.5, 43.2, 1.3, sp, 0.3, shadow=0.0, bevel=1.5, tone=1.15)
    return cv
def built_in_bench():
    cv = Canvas(52, 24, 17); sp = 'oak'
    for k in range(4):                                   # wainscot behind the sitters
        x0 = 0.3 + k * 12.9; panel(cv, x0, 0.4, x0 + 12.5, 11.0, sp, 1.0, 0.8)
    slab(cv, 0.0, 11.4, 52.0, 12.8, sp, 0.3, shadow=0.55)                                 # back rail / shelf
    cv.put(cv.box(0.6, 12.6, 51.4, 15.6, 0.5), lambda bb: cv.cloth(bb, (46, 78, 110)), bevel=1.2, shadow=0.45)   # seat cushion
    for x in np.linspace(5, 47, 7): cv.put(cv.ell(x - 0.45, 13.5, x + 0.45, 14.4), lambda bb: cv.flat(bb, (22, 40, 62)), bevel=1.4)
    slab(cv, 0.0, 15.4, 52.0, 16.8, sp, 0.3, shadow=0.5)                                 # seat board
    for k in range(3):
        x0 = 0.8 + k * 17.0; panel(cv, x0, 16.8, x0 + 16.4, 22.6, sp, 0.9, 0.82)
    slab(cv, 0.0, 22.6, 52.0, 24.0, sp, 0.2, shadow=0.4, tone=0.8)
    return cv
def transom_bench():
    cv = Canvas(60, 24, 18); sp = 'mahogany'
    slab(cv, 0.0, 0.3, 60.0, 1.9, sp, 0.3, shadow=0.0, tone=1.1)
    cv.put(cv.box(0.8, 1.0, 59.2, 6.4, 1.5), lambda bb: cv.cloth(bb, (122, 36, 32), 3.0, ((150, 52, 44), 3.0, 1.0)), bevel=1.3, shadow=0.45)
    for x in np.linspace(4, 56, 9): cv.put(cv.ell(x - 0.5, 3.0, x + 0.5, 4.0), lambda bb: cv.flat(bb, (66, 16, 14)), bevel=1.5)
    slab(cv, 0.0, 6.2, 60.0, 8.0, sp, 0.3, shadow=0.55)                                    # the lid
    for k in range(4):
        x0 = 0.8 + k * 14.8; panel(cv, x0, 8.0, x0 + 14.2, 21.6, sp, 1.1, 0.8)
    brass_fitting(cv, 7.9, 12.0, 1.2, 1.9, 'plate'); brass_fitting(cv, 37.5, 12.0, 1.2, 1.9, 'plate')
    for x in (22.6, 52.4): brass_fitting(cv, x, 11.0, 1.4, 1.4, 'pull')
    slab(cv, 0.0, 21.6, 60.0, 24.0, sp, 0.3, shadow=0.45, tone=0.85)
    return cv

# ---------------------------------------------------------------- tables
def table_legs(cv, xs, y0, y1, sp, w=1.1):
    prof = [(0, w * 0.8), (0.1, w), (0.2, w * 0.55), (0.35, w * 0.9), (0.45, w * 0.5), (0.7, w * 0.62), (0.9, w * 0.5), (1, w * 0.62)]
    for x in xs[1:-1] if len(xs) > 2 else []: post(cv, x, y0, y1, prof, sp, 0.25, 0.65)
    for x in (xs[0], xs[-1]): post(cv, x, y0, y1, prof, sp, 0.4)
def fiddle(cv, x0, x1, y, sp):
    rod(cv, x0, y, x1, y, 0.5, sp, 0.3, 1.1)
    n = int((x1 - x0) / 2.2)
    for i in range(n + 1):
        x = x0 + (x1 - x0) * i / n; post(cv, x, y, y + 2.4, [(0, 0.3), (0.5, 0.42), (1, 0.3)], sp, 0.2)
def captain_dining_table():
    cv = Canvas(56, 27, 19); sp = 'mahogany'
    table_legs(cv, (3.0, 12.0, 44.0, 53.0), 7.0, 26.8, sp, 1.4)
    slab(cv, 3.0, 7.0, 53.0, 10.8, sp, 0.4, shadow=0.5, tone=0.8)           # apron
    drawer(cv, 20.0, 7.6, 36.0, 10.2, sp)
    slab(cv, 0.2, 3.9, 55.8, 7.0, sp, 0.6, shadow=0.55)
    slab(cv, 0.6, 3.6, 55.4, 4.5, sp, 0.4, shadow=0.0, tone=1.25, bevel=1.5)
    fiddle(cv, 1.6, 54.4, 3.6, sp) if False else None
    cv2 = cv
    for x in np.linspace(2, 54, 14):                         # a low brass-edged fiddle rail
        pass
    return cv
def wardroom_table():
    cv = Canvas(70, 28, 20); sp = 'oak'
    table_legs(cv, (3.5, 15.0, 55.0, 66.5), 8.2, 27.8, sp, 1.5)
    slab(cv, 3.5, 8.2, 66.5, 12.0, sp, 0.4, shadow=0.5, tone=0.8)
    drawer(cv, 14.0, 8.8, 28.0, 11.4, sp); drawer(cv, 42.0, 8.8, 56.0, 11.4, sp)
    slab(cv, 0.2, 5.0, 69.8, 8.2, sp, 0.6, shadow=0.55)
    slab(cv, 0.6, 4.7, 69.4, 5.6, sp, 0.4, shadow=0.0, tone=1.25, bevel=1.5)
    # fiddle rails (to keep plates from sliding) along the top
    rod(cv, 1.0, 1.9, 69.0, 1.9, 0.55, sp, 0.3, 1.15)
    for x in np.linspace(1.4, 68.6, 25): post(cv, x, 1.9, 4.9, [(0, 0.3), (0.5, 0.42), (1, 0.3)], sp, 0.2)
    return cv
def navigation_table():
    cv = Canvas(44, 31, 21); sp = 'walnut'
    # shelf of rolled charts under the top
    table_legs(cv, (3.0, 41.0), 11.0, 30.8, sp, 1.5)
    slab(cv, 3.0, 24.0, 41.0, 25.6, sp, 0.3, shadow=0.4)
    for i, x in enumerate((8, 12.4, 17, 22, 28)):
        cv.put(cv.box(x - 1.0, 21.6, x + 1.0, 24.0, 0.9), lambda bb: cv.flat(bb, (214, 196, 150), 0.18), bevel=1.3, shadow=0.35)
        cv.put(cv.box(x - 1.0, 22.0, x + 1.0, 22.5), lambda bb: cv.flat(bb, (140, 40, 36), 0.1), bevel=0.2)
    slab(cv, 3.0, 11.0, 41.0, 14.8, sp, 0.4, shadow=0.5, tone=0.8)
    drawer(cv, 8.0, 11.6, 21.0, 14.2, sp); drawer(cv, 23.0, 11.6, 36.0, 14.2, sp)
    slab(cv, 0.2, 8.0, 43.8, 11.0, sp, 0.6, shadow=0.55)
    # the chart on the sloping top
    cv.put(cv.poly([(2.0, 7.9), (42.0, 7.9), (43.0, 5.4), (1.0, 5.4)]), lambda bb: cv.flat(bb, (222, 204, 160), 0.2), bevel=0.5, shadow=0.3)
    cv.put(cv.line(4, 6.7, 40, 6.7, 0.12), lambda bb: cv.flat(bb, (60, 40, 24)), bevel=0.1); cv.put(cv.line(6, 6.1, 38, 7.4, 0.12), lambda bb: cv.flat(bb, (120, 50, 40)), bevel=0.1)
    # brass dividers and a compass on the chart
    cv.put(cv.line(30, 6.6, 33, 3.0, 0.45), cv.brass_tex, bevel=1.2, shadow=0.3); cv.put(cv.line(32, 6.8, 33, 3.0, 0.45), cv.brass_tex, bevel=1.2, shadow=0.3)
    cv.put(cv.ell(32.4, 2.4, 33.8, 3.8), cv.brass_tex, bevel=1.4, shadow=0.3)
    cv.put(cv.ell(10, 2.4, 16.0, 6.0), cv.brass_tex, bevel=1.4, shadow=0.4); cv.put(cv.ell(10.7, 2.9, 15.3, 5.5), lambda bb: cv.flat(bb, (226, 212, 170), 0.1), bevel=0.8)
    cv.put(cv.line(12.6, 4.2, 14.2, 3.4, 0.2), lambda bb: cv.flat(bb, (150, 30, 24)), bevel=0.1)
    slab(cv, 0.2, 4.8, 3.0, 8.2, sp, 0.3, shadow=0.3); slab(cv, 41.0, 4.8, 43.8, 8.2, sp, 0.3, shadow=0.3)           # fiddle ends
    return cv

# ---------------------------------------------------------------- desks and boxes
def davenport_desk():
    cv = Canvas(28, 31, 22); sp = 'mahogany'
    for x in (2.2, 25.8): foot_bun(cv, x, 27.0, 30.8, 1.5, sp)
    slab(cv, 0.8, 11.4, 27.2, 27.4, sp, 0.4, shadow=0.5, tone=0.85)
    panel(cv, 1.6, 12.4, 12.4, 26.4, sp, 1.0, 0.82)                                         # false side drawers
    for y0 in (12.6, 16.8, 21.0): drawer(cv, 13.4, y0, 26.4, y0 + 4.0, sp)
    slab(cv, 0.4, 8.4, 27.6, 11.4, sp, 0.4, shadow=0.5, tone=1.0)
    cv.put(cv.poly([(1.4, 8.4), (26.6, 8.4), (25.0, 4.2), (3.0, 4.2)]), lambda bb: cv.leather(bb, (34, 78, 52)), bevel=0.8, shadow=0.4)    # the sloped writing leather
    cv.put(cv.line(3.6, 4.7, 24.4, 4.7, 0.18), cv.brass_tex, bevel=0.3)
    cv.put(cv.line(2.4, 6.3, 25.6, 6.3, 0.18), cv.brass_tex, bevel=0.3)
    slab(cv, 3.0, 1.6, 25.0, 4.2, sp, 0.3, shadow=0.45)                                    # the gallery at the back
    for x in np.linspace(4.0, 24.0, 8): cv.put(cv.box(x - 0.35, 2.2, x + 0.35, 3.8), cv.brass_tex, bevel=1.4)
    slab(cv, 2.6, 1.1, 25.4, 1.9, sp, 0.3, shadow=0.0, tone=1.2, bevel=1.5)
    return cv
def box_with_slope(w, h, seed, handle):
    cv = Canvas(w, h, seed); sp = 'walnut'
    top = h * 0.36
    cv.put(cv.poly([(0.3, top), (w - 0.3, top), (w - 1.1, h * 0.06), (1.1, h * 0.06)]), lambda bb: cv.leather(bb, (116, 36, 34)), bevel=0.7, shadow=0.0)
    cv.put(cv.poly([(1.1 + 0.5, h * 0.06 + 0.35), (w - 1.1 - 0.5, h * 0.06 + 0.35), (w - 0.3 - 1.1, top - 0.35), (0.3 + 1.1, top - 0.35)]), lambda bb: cv.flat(bb, (150, 46, 42), 0.2), bevel=0.2)   # the writing leather
    slab(cv, 0.0, top, w, h - 0.1, sp, 0.4, shadow=0.5)
    cv.put(cv.line(0.2, top + 0.35, w - 0.2, top + 0.35, 0.28), cv.brass_tex, bevel=0.5)
    for x in (0.6, w - 0.6):
        cv.put(cv.box(x - 0.5, top - 0.2, x + 0.5, h - 0.1, 0.1), cv.brass_tex, bevel=1.0, shadow=0.3)
    brass_fitting(cv, w / 2, top + (h - top) * 0.45, 1.0, 1.1, 'plate')
    if handle: cv.put(cv.box(w / 2 - 1.8, 0.0, w / 2 + 1.8, 0.9, 0.35), cv.brass_tex, bevel=1.3, shadow=0.25)
    return cv
def lap_desk():
    cv = box_with_slope(14, 8, 23, False)
    cv.put(cv.ell(10.4, 0.0, 12.2, 1.6), lambda bb: cv.flat(bb, (22, 22, 28), 0.1), bevel=1.4)       # an ink pot
    cv.put(cv.poly([(11.2, 0.1), (13.2, -0.0), (13.9, 1.2), (12.2, 1.0)]), lambda bb: cv.flat(bb, (240, 236, 224), 0.1), bevel=0.8)
    return cv
def writing_slope():
    return box_with_slope(15, 9, 24, True)
def campaign_chest():
    cv = Canvas(28, 22, 25); sp = 'teak'
    for x in (2.6, 25.4): post(cv, x, 19.4, 21.9, [(0, 0.9), (1, 0.6)], sp, 0.3)
    slab(cv, 0.2, 10.6, 27.8, 20.0, sp, 0.3, shadow=0.5, tone=0.9)
    slab(cv, 0.0, 0.2, 28.0, 10.8, sp, 0.3, shadow=0.45)
    for y0, y1 in ((0.9, 3.7), (3.9, 6.5), (6.7, 10.0)):
        panel(cv, 0.9, y0, 27.1, y1, sp, 0.45, 0.88)
        cv.put(cv.box(11.8, (y0 + y1) / 2 - 0.45, 16.2, (y0 + y1) / 2 + 0.45, 0.15), cv.brass_tex, bevel=1.4, shadow=0.45)       # flush recessed handle
    for y0, y1 in ((10.9, 15.2), (15.4, 19.6)):
        panel(cv, 0.9, y0, 27.1, y1, sp, 0.45, 0.88)
        cv.put(cv.box(11.8, (y0 + y1) / 2 - 0.45, 16.2, (y0 + y1) / 2 + 0.45, 0.15), cv.brass_tex, bevel=1.4, shadow=0.45)
    for (cx, cy) in ((0.3, 0.3), (27.7, 0.3), (0.3, 19.6), (27.7, 19.6), (0.3, 10.7), (27.7, 10.7)):                          # brass corner caps
        sx = 1 if cx < 14 else -1; sy = 1 if cy < 14 else -1
        cv.put(cv.poly([(cx, cy), (cx + sx * 2.4, cy), (cx + sx * 2.4, cy + sy * 0.6), (cx + sx * 0.6, cy + sy * 0.6), (cx + sx * 0.6, cy + sy * 2.4), (cx, cy + sy * 2.4)]), cv.brass_tex, bevel=1.1, shadow=0.3)
    return cv

# ---------------------------------------------------------------- cupboards and beds
def buffet_cupboard():
    cv = Canvas(38, 37, 26); sp = 'oak'
    for x in (2.0, 36.0): foot_bun(cv, x, 33.4, 36.9, 1.7, sp)
    slab(cv, 0.4, 16.0, 37.6, 34.0, sp, 0.4, shadow=0.5, tone=0.9)
    panel(cv, 1.2, 16.8, 18.4, 25.0, sp, 1.0, 0.82)
    panel(cv, 19.6, 16.8, 36.8, 25.0, sp, 1.0, 0.82)
    brass_fitting(cv, 17.6, 21.0, 1.0, 1.0, 'pull'); brass_fitting(cv, 20.4, 21.0, 1.0, 1.0, 'pull')
    drawer(cv, 1.2, 25.4, 18.4, 29.4, sp); drawer(cv, 19.6, 25.4, 36.8, 29.4, sp)
    panel(cv, 1.2, 29.6, 18.4, 33.6, sp, 0.7, 0.84); panel(cv, 19.6, 29.6, 36.8, 33.6, sp, 0.7, 0.84)
    slab(cv, 0.0, 14.8, 38.0, 16.4, sp, 0.3, shadow=0.55, tone=1.1)
    # the open hutch: back board, two shelves with plates standing
    slab(cv, 1.4, 0.6, 36.6, 14.8, sp, 0.2, shadow=0.0, tone=0.55)
    for y in (6.6, 12.6): slab(cv, 1.0, y, 37.0, y + 0.8, sp, 0.2, shadow=0.5)
    for y in (6.6, 12.6): cv.put(cv.box(1.4, y - 0.7, 36.6, y - 0.2), lambda bb: cv.flat(bb, (16, 10, 6), 0.1), bevel=0.2)          # plate grooves (the shelves are empty: plates are stored here by the cook)
    for x in (0.4, 37.6): post(cv, x, 0.3, 15.0, [(0, 0.55), (0.04, 0.9), (0.1, 0.55), (1, 0.6)], sp, 0.3)
    slab(cv, 0.0, 0.0, 38.0, 1.0, sp, 0.3, shadow=0.0, tone=1.15)
    return cv
def built_in_berth():
    cv = Canvas(58, 37, 27); sp = 'pine'
    slab(cv, 0.0, 0.2, 58.0, 36.8, sp, 0.1, shadow=0.0, tone=0.45)                      # the dark boxed-in bunk space
    cv.put(cv.box(1.4, 2.4, 56.6, 20.0), lambda bb: cv.wood(bb, sp, False, 0.4), bevel=0.2)
    # bedding: ticking mattress, linen pillow, a wool blanket
    cv.put(cv.box(2.4, 13.4, 55.6, 19.6, 1.8), lambda bb: cv.cloth(bb, (214, 206, 186), 3.0, ((60, 80, 120), 3.6, 0.8)), bevel=1.3, shadow=0.5)
    cv.put(cv.box(3.2, 10.0, 15.6, 15.0, 2.2), lambda bb: cv.cloth(bb, (232, 230, 220), 4.0), bevel=1.6, shadow=0.5)
    cv.put(cv.poly([(17.6, 14.2), (54.4, 14.2), (54.4, 19.8), (17.6, 19.8)]), lambda bb: cv.cloth(bb, (132, 40, 34), 3.0, ((60, 18, 16), 7.0, 1.0)), bevel=1.0, shadow=0.45)
    cv.put(cv.box(17.4, 13.6, 54.6, 15.4, 0.7), lambda bb: cv.cloth(bb, (150, 50, 42), 3.0), bevel=1.4, shadow=0.3)
    # the lee board (a high plank rail with a scalloped top) and the end posts
    pts = [(0.4, 36.0 - 14.0)] + [(0.4 + 57.2 * i / 56, 19.8 - 1.0 * (np.sin(i * np.pi / 7) ** 2)) for i in range(57)] + [(57.6, 36.0 - 14.0)]
    quad(cv, pts + [(57.6, 21.0), (0.4, 21.0)], sp, False, 0.6, 0.95)
    for x in (0.2, 57.8): post(cv, x, 0.0, 36.8, [(0, 0.5), (0.03, 0.95), (0.07, 0.55), (0.5, 0.75), (0.93, 0.6), (1, 0.8)], sp, 0.4, 0.9)
    # drawers under the bunk
    slab(cv, 0.6, 21.0, 57.4, 36.6, sp, 0.2, shadow=0.45, tone=0.85)
    for k in range(2): drawer(cv, 1.6 + k * 28.0, 22.0, 28.4 + k * 28.0, 35.4, sp)
    for x in (3.0, 55.0): cv.put(cv.box(x - 1.3, 20.0, x + 1.3, 21.4, 0.3), lambda bb: cv.wood(bb, sp, False, 0.8), bevel=0.8)
    return cv
def cot_frame():
    cv = Canvas(52, 24, 28); sp = 'ash' if False else 'oak'
    for x in (6.0, 46.0):                                                                    # the two X frames at the ends
        rod(cv, x - 3.2, 8.4, x + 3.2, 23.2, 1.0, sp, 0.4); rod(cv, x + 3.2, 8.4, x - 3.2, 23.2, 1.0, sp, 0.4)
        brass_fitting(cv, x, 15.8, 1.2, 1.2, 'pull')
        for xx in (x - 3.2, x + 3.2): cv.put(cv.box(xx - 0.6, 22.4, xx + 0.6, 23.9, 0.2), cv.brass_tex, bevel=1.0, shadow=0.3)
    slab(cv, 1.0, 7.4, 51.0, 9.4, sp, 0.5, shadow=0.5)                                    # side rail
    cv.put(cv.poly([(1.6, 8.0), (50.4, 8.0), (50.4, 12.6), (1.6, 12.6)]), lambda bb: cv.cloth(bb, (200, 186, 150), 3.0), bevel=0.8, shadow=0.4)         # the sagging canvas
    for i in range(17):
        x = 2.4 + i * 3.0; cv.put(cv.line(x, 8.8, x + 1.4, 12.0, 0.18), lambda bb: cv.flat(bb, (96, 72, 40)), bevel=0.2)
    cv.put(cv.box(3.0, 3.4, 49.0, 8.2, 2.2), lambda bb: cv.cloth(bb, (214, 206, 186), 3.0, ((60, 80, 120), 3.6, 0.8)), bevel=1.3, shadow=0.45)     # thin mattress
    cv.put(cv.box(3.6, 1.2, 12.4, 5.2, 1.8), lambda bb: cv.cloth(bb, (232, 230, 220), 4.0), bevel=1.5, shadow=0.45)
    cv.put(cv.box(15.0, 3.0, 48.6, 7.6, 1.0), lambda bb: cv.cloth(bb, (60, 78, 112), 3.0, ((30, 40, 70), 6.0, 1.0)), bevel=1.0, shadow=0.4)
    return cv

SIZES = {  # id: (game w, h, anchor)
}
ITEMS = [  # id, name, builder, role/notes handled in Furniture.java
    ('stool', stool), ('domestic_chair', domestic_chair), ('windsor_chair', windsor_chair), ('folding_chair', folding_chair), ('concertina_chair', concertina_chair),
    ('mess_bench', mess_bench), ('built_in_bench', built_in_bench), ('transom_bench', transom_bench),
    ('captain_dining_table', captain_dining_table), ('wardroom_table', wardroom_table), ('navigation_table', navigation_table),
    ('davenport_desk', davenport_desk), ('lap_desk', lap_desk), ('writing_slope', writing_slope), ('campaign_chest', campaign_chest),
    ('buffet_cupboard', buffet_cupboard), ('built_in_berth', built_in_berth), ('cot_frame', cot_frame)]

def main():
    args = sys.argv[1:]; sheet = None; reg = True; look = 0
    if '--look' in args: i = args.index('--look'); look = int(args[i + 1]); del args[i:i + 2]
    import furnlib; furnlib.set_look(look)
    if '--sheet' in args: i = args.index('--sheet'); sheet = args[i + 1]; del args[i:i + 2]
    if '--noreg' in args: args.remove('--noreg'); reg = False
    todo = [it for it in ITEMS if not args or it[0] in args]; made = {}
    for id_, fn in todo:
        cv = fn(); im = cv.image()
        if look: im = im.resize((int(round(cv.wg * 12)), int(round(cv.hg * 12))), Image.LANCZOS)       # the extra looks are drawn smaller
        im = im.quantize(256, method=Image.FASTOCTREE, dither=Image.NONE)                       # 256 colours: small files
        made[id_] = (im, cv.wg, cv.hg); print(id_, im.size, flush=True)
        if reg: im.save(os.path.join(R, 'res/art/OBJ_furn_%s%s.png' % (id_, '__%d' % look if look else '')), optimize=True)
    if reg:
        p = os.path.join(R, 'res/art/index.json'); ix = json.load(open(p)); fp = os.path.join(R, 'res/furniture/furniture.json'); fj = json.load(open(fp))
        for id_, (im, wg, hg) in made.items():
            sfx = '__%d' % look if look else ''
            ix['OBJ_ART']['Furn_' + id_ + sfx] = {"w": im.size[0], "h": im.size[1], "ox": im.size[0] / 2.0, "oy": float(im.size[1]), "file": "OBJ_furn_%s%s.png" % (id_, sfx)}
            if look: continue
            fj['items'][id_] = {"file": "%s.png" % id_, "src_w": im.size[0], "src_h": im.size[1], "w": wg, "h": hg, "anchor": "bottom"}
        json.dump(ix, open(p, 'w'), indent=1); json.dump(fj, open(fp, 'w'), indent=1)
    if sheet:
        ims = [m[0].convert('RGBA') for m in made.values()]; sc = 0.5; rows = []; x = 8; y = 8; rowh = 0; W = 2400; pos = []
        for im in ims:
            w, h = int(im.width * sc), int(im.height * sc)
            if x + w > W: x = 8; y += rowh + 10; rowh = 0
            pos.append((x, y, w, h)); x += w + 10; rowh = max(rowh, h)
        S = Image.new('RGBA', (W, y + rowh + 8), (118, 146, 168, 255))
        for im, (x, y, w, h) in zip(ims, pos): r = im.resize((w, h), Image.LANCZOS); S.alpha_composite(r, (x, y))
        S.save(sheet)
if __name__ == "__main__": main()
