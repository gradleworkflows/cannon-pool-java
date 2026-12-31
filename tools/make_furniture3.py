#!/usr/bin/env python3
"""Replaces the old generated furniture pictures with procedural ones in the same style (same ids and sizes)."""
import sys, os
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_furniture2 as m
from make_furniture2 import *

def legs(cv, xs, y0, y1, sp, w=1.0): table_legs(cv, xs, y0, y1, sp, w)
def drawers_block(cv, x0, y0, x1, y1, rows, sp, cols=1):
    h = (y1 - y0) / rows; cw = (x1 - x0) / cols
    for r in range(rows):
        for c in range(cols): drawer(cv, x0 + c * cw + 0.15, y0 + r * h + 0.15, x0 + (c + 1) * cw - 0.15, y0 + (r + 1) * h - 0.15, sp)
def chest_of_drawers(w, h, rows, sp, seed, cols=1, feet=1.6, top=1.4):
    cv = Canvas(w, h, seed)
    for x in (1.6, w - 1.6): foot_bun(cv, x, h - feet - 0.2, h - 0.05, 1.3, sp)
    slab(cv, 0.3, top, w - 0.3, h - feet, sp, 0.3, shadow=0.5, tone=0.88)
    drawers_block(cv, 1.0, top + 0.6, w - 1.0, h - feet - 0.6, rows, sp, cols)
    slab(cv, 0.0, 0.1, w, top + 0.2, sp, 0.3, shadow=0.5, tone=1.08)
    return cv
def cabinet(w, h, seed, sp, doors=2, drawer_rows=0, glass=False, base=2.0, shelves=0, books=False):
    cv = Canvas(w, h, seed)
    for x in (1.6, w - 1.6): foot_bun(cv, x, h - base - 0.2, h - 0.05, 1.3, sp)
    slab(cv, 0.2, 1.4, w - 0.2, h - base, sp, 0.3, shadow=0.5, tone=0.55 if (glass or books) else 0.88)
    top = 1.4 + 0.8; bot = h - base - 0.8; dh = 0
    if drawer_rows: dh = min(7.0, (bot - top) * 0.3 * drawer_rows)
    dw = (w - 2.0) / doors
    for i in range(doors):
        x0 = 1.0 + i * dw + 0.15; x1 = 1.0 + (i + 1) * dw - 0.15
        if glass or books:
            slab(cv, x0, top, x1, bot - dh, sp, 0.1, shadow=0.3)
            cv.put(cv.box(x0 + 0.9, top + 0.9, x1 - 0.9, bot - dh - 0.9), lambda bb: cv.flat(bb, (22, 18, 14), 0.1), bevel=0.2)
            n = max(2, int((bot - dh - top) / 7))
            for k in range(n):
                y1 = top + 0.9 + (k + 1) * (bot - dh - top - 1.8) / n; yb = y1 - 0.2
                sh = (bot - dh - top - 1.8) / n
                if books:
                    xx = x0 + 1.0
                    while xx < x1 - 1.4:
                        bw = 0.9 + cv.rng.random() * 0.9; bh = sh * (0.62 + cv.rng.random() * 0.3); c = [(120, 36, 30), (36, 62, 100), (40, 86, 56), (126, 96, 40), (70, 40, 26), (94, 52, 80)][int(cv.rng.random() * 6)]
                        cv.put(cv.box(xx, yb - bh, min(xx + bw, x1 - 1.0), yb), lambda bb, c=c: cv.leather(bb, c), bevel=0.9, shadow=0.2); xx += bw + 0.05
                slab(cv, x0 + 0.8, yb, x1 - 0.8, y1 + 0.3, sp, 0.1, shadow=0.35)
            if glass:
                cv.put(cv.poly([(x0 + 0.9, top + 0.9), (x0 + 0.9 + (x1 - x0) * 0.5, top + 0.9), (x0 + 0.9, top + 0.9 + (bot - dh - top) * 0.5)]), lambda bb: cv.flat(bb, (190, 214, 230), 0.1), bevel=0.0)
        else: panel(cv, x0, top, x1, bot - dh, sp, 1.0, 0.8)
        brass_fitting(cv, x1 - 1.4 if i % 2 == 0 and doors > 1 else x0 + 1.4, (top + bot - dh) / 2, 0.9, 0.9, 'pull') if not glass or True else None
    if dh: drawers_block(cv, 1.0, bot - dh + 0.2, w - 1.0, bot, drawer_rows, sp)
    cornice(cv, 0.6, w - 0.6, 0.1, sp, 2.2)
    for i in range(doors):
        hinges(cv, 1.0 + i * dw + 0.2 if i % 2 == 0 else 1.0 + (i + 1) * dw - 0.2, top, bot - dh, 1 if i % 2 == 0 else -1)
    return cv
def chair_arm(w, h, seed, sp, wing=False, fab=(112, 36, 40)):
    cv = Canvas(w, h, seed); sx = w / 19.7
    for x in (2.0 * sx, w - 2.0 * sx): post(cv, x, h * 0.66, h - 0.1, [(0, 0.55), (0.3, 0.7), (0.5, 0.5), (1, 0.45)], sp, 0.3, 0.7)
    if wing:
        cv.put(cv.poly([(1.0, h * 0.12), (w - 1.0, h * 0.12), (w - 0.5, h * 0.56), (0.5, h * 0.56)]), lambda bb: cv.cloth(bb, fab, 3.0, ((140, 52, 56), 2.6, 0.6)), bevel=1.3, shadow=0.5)
        cv.put(cv.ell(1.0, 0.1, w * 0.34, h * 0.4), lambda bb: cv.cloth(bb, fab, 3.0), bevel=1.4, shadow=0.35); cv.put(cv.ell(w * 0.66, 0.1, w - 1.0, h * 0.4), lambda bb: cv.cloth(bb, fab, 3.0), bevel=1.4, shadow=0.35)
        cv.put(cv.box(w * 0.22, 0.2, w * 0.78, h * 0.5, 2.2), lambda bb: cv.cloth(bb, fab, 3.0), bevel=1.4, shadow=0.4)
    else:
        for x in (0.8 * sx, w - 0.8 * sx): post(cv, x, 0.4, h * 0.64, [(0, 0.6), (0.05, 0.85), (0.1, 0.55), (0.5, 0.65), (1, 0.7)], sp, 0.4)
        for y in (2.2, 5.6): slab(cv, 0.8 * sx, y, w - 0.8 * sx, y + 1.6, sp, 0.3, shadow=0.4)
        for x in np.linspace(3.5 * sx, w - 3.5 * sx, 4): rod(cv, x, 3.8, x, 5.8, 0.5, sp, 0.2)
        cv.put(cv.box(2.8 * sx, 7.4, w - 2.8 * sx, h * 0.5, 0.5), lambda bb: cv.rush(bb), bevel=0.6, shadow=0.3)
    for sd in (0, 1):
        xx = (0.4, w - 3.0)[sd]; slab(cv, xx, h * 0.52, xx + 2.6, h * 0.62, sp, 0.3, shadow=0.4)
        cv.put(cv.box(xx - 0.1, h * 0.44, xx + 2.7, h * 0.54, 1.0), lambda bb: cv.cloth(bb, fab, 3.0), bevel=1.3, shadow=0.35)
    cv.put(cv.box(1.4 * sx, h * 0.56, w - 1.4 * sx, h * 0.68, 0.9), lambda bb: cv.cloth(bb, fab, 3.0, ((140, 52, 56), 2.6, 0.6)), bevel=1.3, shadow=0.5)
    slab(cv, 1.0 * sx, h * 0.66, w - 1.0 * sx, h * 0.71, sp, 0.2, shadow=0.4)
    return cv
def mk_armchair(): return chair_arm(19.7, 29.6, 31, 'oak', False, (72, 56, 36))
def mk_wing(): return chair_arm(19.6, 31.0, 32, 'mahogany', True, (60, 82, 70))
def mk_side(): 
    cv = Canvas(15.6, 26.8, 33); sp = 'oak'
    for x in (3.4, 12.2): post(cv, x, 14.6, 26.7, [(0, 0.5), (0.4, 0.6), (0.6, 0.42), (1, 0.38)], sp, 0.2, 0.7)
    for x in (1.8, 13.8): post(cv, x, 0.4, 26.6, [(0, 0.6), (0.04, 0.8), (0.08, 0.55), (0.55, 0.7), (1, 0.55)], sp, 0.4)
    cv.put(cv.box(2.4, 2.0, 13.2, 11.8, 1.6), lambda bb: cv.cloth(bb, (110, 36, 38), 3.0, ((136, 52, 52), 2.6, 0.6)), bevel=1.4, shadow=0.5)
    slab(cv, 2.0, 1.0, 13.6, 2.2, sp, 0.4, shadow=0.4, tone=1.1)
    cv.put(cv.box(0.8, 14.0, 14.8, 17.0, 0.9), lambda bb: cv.cloth(bb, (110, 36, 38), 3.0), bevel=1.3, shadow=0.5)
    slab(cv, 0.6, 16.6, 15.0, 18.0, sp, 0.3, shadow=0.45)
    rod(cv, 3.2, 22.6, 12.4, 22.6, 0.55, sp)
    return cv
def mk_sea_chest():
    cv = Canvas(23.6, 14.1, 34); sp = 'pine'
    cv.put(cv.poly([(0.4, 5.4)] + [(0.4 + 22.8 * i / 20, 5.4 - 3.8 * np.sin(np.pi * i / 20) ** 0.8) for i in range(21)] + [(23.2, 5.4)]), lambda bb: cv.wood(bb, sp, False, 0.8), bevel=1.0, shadow=0.4)
    slab(cv, 0.2, 5.3, 23.4, 13.9, sp, 0.3, shadow=0.5, tone=0.85)
    for x in (1.6, 6.8, 16.8, 22.0):
        cv.put(cv.box(x - 0.55, 1.4, x + 0.55, 13.9), cv.iron_tex, bevel=1.0, shadow=0.3)
    cv.put(cv.box(0.2, 5.0, 23.4, 5.9), cv.iron_tex, bevel=1.0, shadow=0.3)
    for x in (4.2, 19.4): cv.put(cv.ell(x - 0.5, 6.6, x + 0.5, 7.6), cv.iron_tex, bevel=1.4)
    for sd in (0.0, 1.0):                                                                       # rope beckets
        xx = 0.6 if sd == 0 else 23.0
        cv.put(cv.line(xx, 6.4, xx + (-0.6 if sd == 0 else 0.6), 8.8, 0.45), lambda bb: cv.cloth(bb, (170, 140, 90), 1.5), bevel=1.0, shadow=0.3)
    cv.put(cv.box(10.6, 5.6, 13.0, 8.4, 0.3), cv.iron_tex, bevel=1.0, shadow=0.4); cv.put(cv.ell(11.4, 6.6, 12.2, 7.4), lambda bb: cv.flat(bb, (10, 8, 8)), bevel=0.2)
    return cv
def mk_cask():
    cv = Canvas(34, 32.5, 35); sp = 'oak'
    pts = [(17 - (13.5 + 2.5 * np.sin(np.pi * i / 30)), 0.8 + 30.9 * i / 30) for i in range(31)]
    pts = [(17 - (13.0 + 3.2 * np.sin(np.pi * i / 30)), 0.8 + 30.9 * i / 30) for i in range(31)] + [(17 + (13.0 + 3.2 * np.sin(np.pi * i / 30)), 0.8 + 30.9 * i / 30) for i in range(30, -1, -1)]
    cv.put(cv.poly(pts), lambda bb: cv.wood(bb, sp, True, 0.9), bevel=1.2, shadow=0.4, cyl=(0, 1))
    for x in np.linspace(3, 31, 13): cv.put(cv.line(x, 1.4, x * 0.12 + 14.96, 31.6, 0.07), lambda bb: cv.flat(bb, (30, 20, 12)), bevel=0.1)
    for y, hw in ((3.6, 13.9), (9.6, 16.0), (23.0, 16.0), (29.0, 13.9)):
        cv.put(cv.box(17 - hw - 0.1, y - 0.7, 17 + hw + 0.1, y + 0.7), cv.brass_tex, bevel=1.4, shadow=0.3)
    cv.put(cv.ell(15.4, 14.6, 18.6, 17.8), lambda bb: cv.flat(bb, (22, 14, 8)), bevel=1.2); cv.put(cv.ell(16.0, 15.2, 18.0, 17.2), cv.brass_tex, bevel=1.4)
    return cv
def mk_dropleaf():
    cv = Canvas(29.8, 21.2, 36); sp = 'mahogany'
    for x in (7.0, 22.8): post(cv, x, 5.0, 21.0, [(0, 0.8), (0.2, 0.55), (0.4, 0.9), (0.6, 0.5), (1, 0.6)], sp, 0.3, 0.7)
    slab(cv, 6.0, 4.0, 23.8, 6.4, sp, 0.3, shadow=0.45, tone=0.85)
    slab(cv, 6.0, 1.0, 23.8, 4.2, sp, 0.3, shadow=0.5)
    for x0, x1 in ((0.6, 5.6), (24.2, 29.2)): quad(cv, [(x0, 4.0), (x1, 4.0), (x1, 12.0), (x0, 12.0)], sp, False, 0.4)
    brass_fitting(cv, 3.1, 4.4, 0.8, 0.6, 'rect'); brass_fitting(cv, 26.7, 4.4, 0.8, 0.6, 'rect')
    return cv
def mk_meat_safe():
    cv = Canvas(34.9, 42.4, 37); sp = 'pine'
    for x in (2.0, 32.9): post(cv, x, 38.0, 42.3, [(0, 1.2), (1, 0.9)], sp, 0.3)
    slab(cv, 0.4, 0.6, 34.5, 38.6, sp, 0.3, shadow=0.5, tone=0.8)
    for i in range(2):
        x0 = 1.8 + i * 15.8
        slab(cv, x0, 2.4, x0 + 14.2, 36.8, sp, 0.1, shadow=0.3)
        cv.put(cv.box(x0 + 1.2, 3.6, x0 + 13.0, 35.6), lambda bb: cv.flat(bb, (18, 14, 10), 0.1), bevel=0.2)
        for y in np.arange(5.0, 35.0, 1.5): cv.put(cv.box(x0 + 1.2, y, x0 + 13.0, y + 0.6), cv.iron_tex, bevel=0.8)
        for x in np.arange(x0 + 2.0, x0 + 13.0, 1.5): cv.put(cv.box(x, 3.6, x + 0.35, 35.6), cv.iron_tex, bevel=0.6)
    brass_fitting(cv, 17.2, 19.0, 0.9, 0.9, 'pull')
    slab(cv, 0.0, 0.0, 34.9, 1.6, sp, 0.3, shadow=0.4, tone=1.1)
    return cv
def mk_plate_rack():
    cv = Canvas(35.8, 36.7, 38); sp = 'pine'
    slab(cv, 0.4, 0.4, 35.4, 36.4, sp, 0.1, shadow=0.0, tone=0.45)
    for y in (11.0, 22.0, 33.0):
        slab(cv, 0.3, y - 0.4, 35.5, y + 1.4, sp, 0.3, shadow=0.5)
        cv.put(cv.box(0.8, y - 0.9, 35.0, y - 0.45), lambda bb: cv.flat(bb, (12, 8, 5), 0.1), bevel=0.2)                      # the plate groove
        for x in np.arange(2.8, 34.0, 3.9): cv.put(cv.box(x, y - 2.6, x + 0.5, y - 0.3), lambda bb: cv.wood(bb, sp, True), bevel=0.8, shadow=0.3)      # the pegs plates lean on
    for y0 in (0.4, 11.4, 22.4):
        for x in np.arange(2.8, 34.0, 3.9): cv.put(cv.box(x - 0.15, y0, x + 0.65, y0 + 8.6), lambda bb: cv.wood(bb, sp, True, 0.8), bevel=0.5, shadow=0.15)   # back slats
    for x in (0.5, 35.3): post(cv, x, 0.0, 36.6, [(0, 0.6), (0.5, 0.5), (1, 0.6)], sp, 0.3)
    return cv
def mk_sideboard():
    cv = cabinet(37, 32.5, 39, 'mahogany', 2, 1)
    for x in (9.6, 18.5, 27.4): cv.put(cv.ell(x - 1.3, 1.6, x + 1.3, 5.0), lambda bb: cv.flat(bb, (14, 9, 6), 0.1), bevel=0.3)       # empty bottle recesses
    return cv
def mk_mess_table():
    cv = Canvas(53.6, 48.8, 40); sp = 'pine'
    for x in (6.0, 47.6): cv.put(cv.line(x, 0.0, x, 24.0, 0.7), lambda bb: cv.cloth(bb, (168, 138, 88), 1.6), bevel=1.0, shadow=0.3)
    for x in (6.0, 47.6): cv.put(cv.box(x - 1.0, 0.0, x + 1.0, 1.4), cv.iron_tex, bevel=1.0)
    slab(cv, 2.0, 24.0, 51.6, 28.4, sp, 0.4, shadow=0.5)
    rod(cv, 2.2, 22.2, 51.4, 22.2, 0.55, sp, 0.3, 1.1)
    for x in np.linspace(2.6, 51.0, 23): post(cv, x, 22.2, 24.2, [(0, 0.3), (0.5, 0.4), (1, 0.3)], sp, 0.2)
    slab(cv, 4.0, 28.2, 49.6, 30.6, sp, 0.3, shadow=0.4, tone=0.75)
    for x in (10, 43.6): cv.put(cv.box(x - 0.5, 30.4, x + 0.5, 34.0), cv.iron_tex, bevel=1.0)
    slab(cv, 8.0, 33.6, 45.6, 35.0, sp, 0.3, shadow=0.4, tone=0.8)
    return cv
def mk_galley_dresser():
    cv = cabinet(49.9, 53.6, 41, 'pine', 2, 1, base=2.4)
    cv.put(cv.box(0.0, 0.0, 49.9, 22.0), lambda bb: cv.wood(bb, 'pine', False, 0.45), bevel=0.2)
    for y in (9.0, 20.0):
        slab(cv, 0.6, y - 0.2, 49.3, y + 1.0, 'pine', 0.2, shadow=0.5)
        cv.put(cv.box(1.0, y - 0.8, 48.9, y - 0.3), lambda bb: cv.flat(bb, (12, 8, 5), 0.1), bevel=0.2)                          # plate groove (shelves are empty; the cook stores plates here)
        slab(cv, 0.6, y - 2.0, 49.3, y - 1.4, 'pine', 0.2, shadow=0.3)                                                          # the front rail that keeps things on
    for x in np.arange(4.0, 48.0, 5.5): cv.put(cv.ell(x - 0.5, 1.0, x + 0.5, 2.0), cv.brass_tex, bevel=1.5, shadow=0.3); cv.put(cv.line(x, 1.4, x, 3.4, 0.2), cv.brass_tex, bevel=1.2)      # cup hooks
    slab(cv, 0.0, 21.2, 49.9, 24.0, 'pine', 0.3, shadow=0.55, tone=1.1)
    return cv
def mk_bachelor(): return chest_of_drawers(23.8, 24.0, 4, 'walnut', 42)
def mk_chest_of_drawers(): return chest_of_drawers(36.7, 28.2, 3, 'oak', 43, 2)
def mk_lowboy():
    cv = Canvas(19.0, 21.2, 44); sp = 'walnut'
    for x in (2.0, 17.0): post(cv, x, 7.0, 21.1, [(0, 0.9), (0.15, 0.6), (0.35, 0.9), (0.6, 0.55), (1, 0.7)], sp, 0.3, 0.8)
    slab(cv, 1.4, 6.0, 17.6, 9.0, sp, 0.3, shadow=0.45, tone=0.85)
    drawer(cv, 6.4, 6.4, 12.6, 8.6, sp); drawer(cv, 2.0, 6.4, 6.0, 8.6, sp); drawer(cv, 13.0, 6.4, 17.0, 8.6, sp)
    slab(cv, 0.2, 2.6, 18.8, 6.0, sp, 0.5, shadow=0.5)
    cv.put(cv.ell(7.0, 0.2, 12.0, 2.8), lambda bb: cv.flat(bb, (214, 220, 224), 0.1), bevel=1.2, shadow=0.3)
    return cv
def mk_tilt():
    cv = Canvas(21.0, 20.3, 45); sp = 'mahogany'
    for x0, x1 in ((2.0, 10.4), (18.9, 10.6)): quad(cv, [(x0 - 0.6, 20.2), (x0 + 0.6, 20.2), (x1 + 0.3, 14.0), (x1 - 0.3, 14.0)], sp, True, 0.3)
    post(cv, 10.5, 4.2, 18.6, [(0, 0.5), (0.2, 0.9), (0.4, 0.5), (0.6, 0.8), (1, 0.55)], sp, 0.3, 0.8)
    cv.put(cv.ell(8.4, 17.0, 12.6, 18.8), wd(cv, sp), bevel=1.2)
    cv.put(cv.ell(0.6, 0.8, 20.4, 5.4), lambda bb: cv.wood(bb, sp, False, 1.05), bevel=1.2, shadow=0.45)
    cv.put(cv.ell(1.4, 1.4, 19.6, 4.0), lambda bb: cv.wood(bb, sp, False, 1.15), bevel=0.3)
    return cv
def mk_dressing():
    cv = Canvas(30.3, 22.6, 46); sp = 'mahogany'
    for x in (2.4, 27.9): post(cv, x, 12.4, 22.5, [(0, 0.9), (0.25, 0.6), (0.5, 0.8), (1, 0.55)], sp, 0.3, 0.8)
    slab(cv, 1.2, 10.0, 29.1, 13.2, sp, 0.3, shadow=0.45, tone=0.85)
    drawer(cv, 10.0, 10.4, 20.0, 12.8, sp)
    slab(cv, 0.2, 8.0, 30.1, 10.2, sp, 0.4, shadow=0.5)
    cv.put(cv.ell(6.0, 0.4, 24.0, 8.4), lambda bb: cv.wood(bb, sp, False), bevel=1.0, shadow=0.4)
    cv.put(cv.ell(7.0, 1.2, 23.0, 7.8), lambda bb: cv.flat(bb, (176, 198, 214), 0.25), bevel=-0.2 if False else 0.3)
    cv.put(cv.poly([(9, 3.0), (14, 1.4), (11, 6.4)]), lambda bb: cv.flat(bb, (230, 240, 246), 0.1), bevel=0.0)
    cv.put(cv.box(4.0, 6.6, 8.6, 8.2, 0.3), lambda bb: cv.flat(bb, (226, 222, 210), 0.1), bevel=1.2)
    return cv
def mk_writing_table():
    cv = Canvas(23.8, 21.2, 47); sp = 'oak'
    for x in (2.0, 21.8): post(cv, x, 5.2, 21.1, [(0, 0.9), (0.3, 0.5), (0.55, 0.85), (1, 0.6)], sp, 0.3, 0.8)
    slab(cv, 1.4, 4.0, 22.4, 7.0, sp, 0.3, shadow=0.45, tone=0.85); drawer(cv, 6.0, 4.4, 17.8, 6.6, sp)
    slab(cv, 0.2, 1.8, 23.6, 4.2, sp, 0.4, shadow=0.5)
    cv.put(cv.box(3.2, 0.9, 12.0, 2.1, 0.2), lambda bb: cv.flat(bb, (224, 214, 186), 0.15), bevel=0.8)
    cv.put(cv.ell(16.0, 0.0, 17.8, 1.9), lambda bb: cv.flat(bb, (20, 20, 26), 0.1), bevel=1.4)
    return cv
def mk_secretary():
    cv = Canvas(26.1, 48.0, 48); sp = 'mahogany'
    cb = cabinet(26.1, 14, 49, sp, 1, 0, True)
    for x in (2.2, 23.9): foot_bun(cv, x, 45.0, 47.9, 1.5, sp)
    slab(cv, 0.4, 24.0, 25.7, 45.4, sp, 0.3, shadow=0.5, tone=0.85)
    drawers_block(cv, 1.2, 33.2, 24.9, 44.6, 3, sp)
    slab(cv, 0.0, 23.0, 26.1, 24.8, sp, 0.3, shadow=0.5)
    cv.put(cv.poly([(1.0, 33.0), (25.1, 33.0), (25.1, 25.0), (1.0, 25.0)]), lambda bb: cv.wood(bb, sp, False, 0.8), bevel=0.8, shadow=0.4)           # fall-front desk lid
    brass_fitting(cv, 13.0, 29.0, 1.4, 1.8, 'plate')
    slab(cv, 0.6, 0.6, 25.5, 22.8, sp, 0.3, shadow=0.5, tone=0.5)
    for k in range(2):
        y0 = 2.0 + k * 10.6; slab(cv, 1.6, y0, 24.5, y0 + 9.4, sp, 0.1, shadow=0.3)
        cv.put(cv.box(2.4, y0 + 0.8, 23.7, y0 + 8.6), lambda bb: cv.flat(bb, (20, 16, 12), 0.1), bevel=0.2)
        xx = 3.0
        while xx < 22.6:
            bw = 0.9 + cv.rng.random() * 0.8; bh = 5.4 + cv.rng.random() * 2.6; c = [(120, 36, 30), (36, 62, 100), (40, 86, 56), (126, 96, 40), (70, 40, 26)][int(cv.rng.random() * 5)]
            cv.put(cv.box(xx, y0 + 8.6 - bh, xx + bw, y0 + 8.6), lambda bb, c=c: cv.leather(bb, c), bevel=0.9, shadow=0.2); xx += bw + 0.05
    slab(cv, 0.0, 0.0, 26.1, 1.8, sp, 0.4, shadow=0.0, tone=1.1)
    return cv
def mk_highboy():
    cv = Canvas(25.2, 48.0, 50); sp = 'walnut'
    for x in (2.0, 23.2): post(cv, x, 38.0, 47.9, [(0, 0.9), (0.3, 0.55), (0.6, 0.8), (1, 0.6)], sp, 0.3, 0.8)
    slab(cv, 0.3, 21.0, 24.9, 40.0, sp, 0.3, shadow=0.5, tone=0.85)
    drawers_block(cv, 1.0, 21.8, 24.2, 39.2, 3, sp)
    slab(cv, 0.0, 20.0, 25.2, 21.6, sp, 0.3, shadow=0.55, tone=1.05)
    slab(cv, 1.0, 2.0, 24.2, 20.2, sp, 0.3, shadow=0.5, tone=0.9)
    drawers_block(cv, 1.8, 2.8, 23.4, 19.4, 4, sp)
    slab(cv, 0.4, 0.2, 24.8, 2.6, sp, 0.5, shadow=0.4, tone=1.1)
    cv.put(cv.ell(10.6, 0.0, 14.6, 1.6), cv.brass_tex, bevel=1.4)
    return cv
def mk_captain_desk():
    cv = Canvas(42.3, 35.0, 51); sp = 'mahogany'
    for x in (2.0, 40.3): foot_bun(cv, x, 31.0, 34.9, 1.5, sp)
    slab(cv, 0.6, 12.0, 41.7, 31.6, sp, 0.3, shadow=0.5, tone=0.85)
    panel(cv, 1.6, 13.0, 14.0, 30.6, sp, 1.0, 0.82); drawers_block(cv, 15.4, 13.0, 26.6, 30.6, 3, sp)
    panel(cv, 28.0, 13.0, 40.6, 30.6, sp, 1.0, 0.82); brass_fitting(cv, 12.8, 22.0, 1.0, 1.0, 'pull'); brass_fitting(cv, 29.2, 22.0, 1.0, 1.0, 'pull')
    slab(cv, 0.0, 9.2, 42.3, 12.2, sp, 0.4, shadow=0.5)
    cv.put(cv.box(2.0, 8.2, 40.3, 9.6, 0.3), lambda bb: cv.leather(bb, (96, 28, 28)), bevel=0.6)
    cv.put(cv.box(4.0, 5.0, 12.0, 8.4, 0.5), lambda bb: cv.flat(bb, (230, 224, 204), 0.15), bevel=0.8, shadow=0.3)
    cv.put(cv.ell(30.0, 1.0, 31.6, 8.2), lambda bb: cv.flat(bb, (240, 238, 230), 0.1), bevel=1.2, shadow=0.3)
    slab(cv, 0.4, 6.0, 4.0, 9.2, sp, 0.2, shadow=0.0); slab(cv, 38.3, 6.0, 41.9, 9.2, sp, 0.2, shadow=0.0)
    return cv
def mk_nav_desk():
    cv = m.navigation_table(); return cv
def mk_chart_table():
    cv = Canvas(39.5, 28.0, 52); sp = 'oak'
    table_legs(cv, (3.0, 36.5), 6.5, 27.9, sp, 1.4)
    slab(cv, 3.0, 6.5, 36.5, 10.4, sp, 0.4, shadow=0.5, tone=0.8); drawer(cv, 8.0, 7.0, 31.5, 9.9, sp)
    slab(cv, 0.2, 3.6, 39.3, 6.6, sp, 0.4, shadow=0.5)
    cv.put(cv.poly([(2.0, 3.5), (37.5, 3.5), (37.5, 2.4), (2.0, 2.4)]), lambda bb: cv.flat(bb, (222, 204, 160), 0.2), bevel=0.4)
    cv.put(cv.box(4.0, 1.4, 14.0, 3.6, 0.2), lambda bb: cv.flat(bb, (222, 204, 160), 0.2), bevel=0.8, shadow=0.2)
    rod(cv, 2.0, 0.9, 37.5, 0.9, 0.4, sp, 0.2)
    cv.put(cv.line(22, 3.2, 25, 0.2, 0.4), cv.brass_tex, bevel=1.2); cv.put(cv.line(24, 3.4, 25, 0.2, 0.4), cv.brass_tex, bevel=1.2)
    return cv
def mk_wardrobe():
    cv = cabinet(49.0, 56.4, 53, 'walnut', 2, 1, base=2.6)
    return cv
def mk_bookcase(): return cabinet(47.9, 56.4, 54, 'oak', 2, 0, False, 2.4, books=True)
def mk_glazed(): return cabinet(53.2, 53.6, 55, 'mahogany', 3, 0, True, 2.4)
def mk_writing_desk():
    cv = Canvas(36.7, 31.9, 56); sp = 'walnut'
    for x in (2.0, 34.7): foot_bun(cv, x, 28.6, 31.8, 1.4, sp)
    slab(cv, 0.6, 12.6, 36.1, 29.0, sp, 0.3, shadow=0.5, tone=0.85)
    drawers_block(cv, 1.4, 13.4, 11.6, 28.2, 3, sp); drawers_block(cv, 25.0, 13.4, 35.3, 28.2, 3, sp)
    drawer(cv, 12.4, 13.4, 24.0, 17.0, sp)
    slab(cv, 0.0, 10.0, 36.7, 12.8, sp, 0.4, shadow=0.5)
    cv.put(cv.box(3.0, 9.0, 34.0, 10.4, 0.3), lambda bb: cv.leather(bb, (34, 78, 52)), bevel=0.6)
    cv.put(cv.box(4.0, 6.6, 9.6, 9.2, 0.3), lambda bb: cv.flat(bb, (228, 222, 204), 0.15), bevel=0.8, shadow=0.2)
    cv.put(cv.ell(26.0, 7.0, 28.0, 9.2), lambda bb: cv.flat(bb, (20, 20, 26), 0.1), bevel=1.4)
    cv.put(cv.line(27.0, 7.4, 29.6, 3.0, 0.15), lambda bb: cv.flat(bb, (240, 240, 232), 0.1), bevel=0.3)
    return cv
def mk_galley_stove():
    cv = Canvas(42.4, 39.5, 57)
    cv.put(cv.box(33.0, 0.0, 36.2, 14.0, 0.3), cv.iron_tex, bevel=1.0, shadow=0.3)          # chimney pipe
    cv.put(cv.box(32.4, 13.0, 36.8, 15.0, 0.3), cv.iron_tex, bevel=1.2, shadow=0.3)
    for x in (3.0, 39.4): post(cv, x, 35.0, 39.4, [(0, 1.3), (1, 0.9)], 'ebony', 0.3)
    cv.put(cv.box(1.0, 14.4, 41.4, 36.0, 1.2), cv.iron_tex, bevel=1.4, shadow=0.5)
    cv.put(cv.box(1.0, 14.4, 41.4, 17.4, 0.5), cv.iron_tex, bevel=1.6, shadow=0.0)
    for x0 in (5.0, 21.6): cv.put(cv.ell(x0, 12.2, x0 + 11.0, 15.0), cv.iron_tex, bevel=1.4, shadow=0.3); cv.put(cv.ell(x0 + 1.6, 12.8, x0 + 9.4, 14.4), lambda bb: cv.flat(bb, (12, 12, 14), 0.2), bevel=0.4)       # hobs
    cv.put(cv.box(4.0, 19.8, 20.0, 31.8, 0.8), lambda bb: cv.flat(bb, (10, 8, 8), 0.1), bevel=0.8, shadow=0.0)         # firebox
    cv.put(cv.box(5.0, 20.8, 19.0, 30.8, 0.6), lambda bb: cv.flat(bb, (214, 98, 28), 0.5), bevel=0.2)
    cv.put(cv.ell(7.0, 25.0, 17.0, 31.0), lambda bb: cv.flat(bb, (250, 190, 70), 0.4), bevel=0.0)
    cv.put(cv.box(24.0, 19.8, 38.4, 31.8, 0.8), cv.iron_tex, bevel=1.5, shadow=0.4); cv.put(cv.ell(30.2, 24.0, 32.2, 26.0), cv.brass_tex, bevel=1.5)
    for x in (4.0, 38.4): cv.put(cv.ell(x - 0.6, 33.6, x + 0.6, 34.6), cv.brass_tex, bevel=1.4)
    cv.put(cv.box(1.0, 36.0, 41.4, 37.0), cv.brass_tex, bevel=1.0)
    return cv
def mk_kitchen_table():
    cv = Canvas(45.1, 25.4, 58); sp = 'pine'
    table_legs(cv, (2.6, 42.5), 5.4, 25.3, sp, 1.4)
    slab(cv, 2.6, 5.4, 42.5, 8.4, sp, 0.4, shadow=0.5, tone=0.8); drawer(cv, 16.0, 5.8, 29.0, 8.0, sp)
    slab(cv, 0.2, 2.4, 44.9, 5.6, sp, 0.4, shadow=0.5)
    slab(cv, 0.6, 2.1, 44.5, 3.0, sp, 0.4, shadow=0.0, tone=1.2, bevel=1.5)
    cv.put(cv.box(24.0, 0.8, 34.0, 2.3, 0.2), cv.iron_tex, bevel=1.2, shadow=0.3)
    return cv
def mk_operating():
    cv = Canvas(47.9, 22.6, 59); sp = 'oak'
    table_legs(cv, (4.0, 44.0), 6.4, 22.5, sp, 1.4)
    rod(cv, 4.0, 18.6, 44.0, 18.6, 0.6, sp, 0.3)
    slab(cv, 4.0, 6.4, 44.0, 7.8, sp, 0.3, shadow=0.4, tone=0.8)
    slab(cv, 0.4, 3.6, 47.5, 6.6, sp, 0.6, shadow=0.55, tone=0.9)
    cv.put(cv.box(1.6, 2.4, 46.4, 3.8, 0.4), lambda bb: cv.cloth(bb, (214, 206, 190), 3.0), bevel=1.0, shadow=0.3)
    cv.put(cv.box(2.0, 1.6, 8.0, 2.6, 0.5), lambda bb: cv.cloth(bb, (230, 228, 220), 3.0), bevel=1.0)
    for x in (13.0, 35.0): cv.put(cv.box(x - 0.4, 3.4, x + 0.4, 6.4), lambda bb: cv.leather(bb, (84, 50, 28)), bevel=0.8)
    cv.put(cv.box(40.0, 0.0, 47.0, 3.0, 0.3), lambda bb: cv.wood(bb, sp, False, 1.1), bevel=1.0)
    return cv
def mk_instrument():
    cv = Canvas(28.2, 25.3, 60); sp = 'oak'
    table_legs(cv, (2.4, 25.8), 6.0, 25.2, sp, 1.2); slab(cv, 2.4, 6.0, 25.8, 8.0, sp, 0.3, shadow=0.4, tone=0.8)
    slab(cv, 0.2, 3.4, 28.0, 6.2, sp, 0.4, shadow=0.5)
    cv.put(cv.box(2.4, 2.6, 25.8, 3.6, 0.3), lambda bb: cv.cloth(bb, (60, 100, 70), 3.0), bevel=0.8)
    for i, (x, l) in enumerate(((4, 5.0), (7.2, 4.0), (10.4, 5.4), (13.6, 3.6), (17, 4.6))):
        cv.put(cv.box(x, 2.8 - l * 0.5, x + 0.6, 2.8, 0.2), cv.iron_tex if i % 2 == 0 else (lambda bb: cv.flat(bb, (196, 200, 204), 0.2)), bevel=1.2, shadow=0.2)
        cv.put(cv.box(x - 0.1, 2.8 - l * 0.5 - 1.8, x + 0.7, 2.8 - l * 0.5 + 0.1, 0.2), lambda bb: cv.wood(bb, 'ebony'), bevel=1.0)
    cv.put(cv.box(20.0, 0.8, 26.0, 2.8, 0.2), lambda bb: cv.flat(bb, (226, 220, 200), 0.15), bevel=0.8)
    return cv
def mk_apothecary():
    cv = Canvas(29.5, 36.7, 61); sp = 'walnut'
    for x in (2.0, 27.5): foot_bun(cv, x, 33.6, 36.6, 1.3, sp)
    slab(cv, 0.3, 1.2, 29.2, 34.0, sp, 0.3, shadow=0.5, tone=0.7)
    for r in range(4):
        for c in range(3): drawer(cv, 1.2 + c * 9.0, 2.2 + r * 7.8, 9.4 + c * 9.0, 9.6 + r * 7.8, sp, False); cv.put(cv.box(3.6 + c * 9.0, 3.4 + r * 7.8, 7.0 + c * 9.0, 5.6 + r * 7.8, 0.15), lambda bb: cv.flat(bb, (224, 216, 190), 0.15), bevel=0.6); brass_fitting(cv, 5.3 + c * 9.0, 7.6 + r * 7.8, 0.9, 0.9, 'pull')
    slab(cv, 0.0, 0.0, 29.5, 1.6, sp, 0.3, shadow=0.5, tone=1.1)
    return cv
def mk_washstand():
    cv = Canvas(25.4, 25.2, 62); sp = 'pine'
    for x in (2.2, 23.2): post(cv, x, 9.0, 25.1, [(0, 0.9), (0.3, 0.55), (0.6, 0.8), (1, 0.6)], sp, 0.3, 0.8)
    slab(cv, 1.6, 8.0, 23.8, 11.6, sp, 0.3, shadow=0.45, tone=0.85); drawer(cv, 5.0, 8.4, 20.4, 11.0, sp)
    slab(cv, 0.2, 6.0, 25.2, 8.2, sp, 0.4, shadow=0.5)
    cv.put(cv.poly([(5.0, 0.8), (20.4, 0.8), (18.6, 6.2), (6.8, 6.2)]), lambda bb: cv.flat(bb, (226, 230, 232), 0.1), bevel=1.2, shadow=0.4)
    cv.put(cv.box(2.0, 2.0, 4.6, 6.0, 0.5), lambda bb: cv.flat(bb, (214, 220, 224), 0.1), bevel=1.2, shadow=0.3); cv.put(cv.ell(1.4, 0.8, 5.2, 2.6), lambda bb: cv.flat(bb, (214, 220, 224), 0.1), bevel=1.2)
    slab(cv, 3.4, 16.4, 21.8, 17.6, sp, 0.3, shadow=0.4)
    return cv
def mk_iron_chest():
    cv = Canvas(31.0, 20.7, 63)
    cv.put(cv.poly([(0.4, 7.4)] + [(0.4 + 30.2 * i / 20, 7.4 - 5.8 * np.sin(np.pi * i / 20) ** 0.8) for i in range(21)] + [(30.6, 7.4)]), cv.iron_tex, bevel=1.4, shadow=0.4)
    cv.put(cv.box(0.2, 7.2, 30.8, 20.4, 0.6), cv.iron_tex, bevel=1.4, shadow=0.5)
    for x in (4.0, 11.0, 20.0, 27.0): cv.put(cv.box(x - 0.6, 1.8, x + 0.6, 20.4), lambda bb: cv.flat(bb, (60, 60, 66), 0.2), bevel=1.2, shadow=0.3)
    for y in (4.0, 11.0, 17.0):
        for x in np.arange(1.0, 30.0, 2.4): cv.put(cv.ell(x - 0.35, y - 0.35, x + 0.35, y + 0.35), lambda bb: cv.flat(bb, (100, 100, 108), 0.2), bevel=1.6)
    cv.put(cv.box(13.4, 7.0, 17.6, 11.4, 0.5), cv.brass_tex, bevel=1.4, shadow=0.4); cv.put(cv.ell(14.8, 8.2, 16.2, 9.6), lambda bb: cv.flat(bb, (10, 8, 8)), bevel=0.2)
    return cv
def mk_long_table():
    cv = Canvas(62.0, 29.0, 64); sp = 'pine'
    for x in (5.0, 57.0): quad(cv, [(x - 2.4, 6.0), (x + 2.4, 6.0), (x + 3.4, 28.9), (x - 3.4, 28.9)], sp, True, 0.5, 0.85)
    slab(cv, 5.0, 6.0, 57.0, 9.0, sp, 0.3, shadow=0.4, tone=0.75); rod(cv, 5.0, 24.0, 57.0, 24.0, 0.9, sp, 0.4)
    slab(cv, 0.2, 2.6, 61.8, 6.2, sp, 0.5, shadow=0.55); slab(cv, 0.6, 2.3, 61.4, 3.2, sp, 0.3, shadow=0.0, tone=1.2, bevel=1.5)
    return cv
def mk_settle():
    cv = Canvas(36.7, 27.1, 65); sp = 'oak'
    for k in range(3): panel(cv, 0.6 + k * 11.9, 0.4, 12.0 + k * 11.9, 13.0, sp, 1.0, 0.8)
    slab(cv, 0.0, 13.0, 36.7, 14.2, sp, 0.3, shadow=0.5)
    for x in (0.2, 36.5): slab(cv, x - 0.2, 0.0, x + 0.2 + 0.0, 20.0, sp, 0.2)
    slab(cv, 0.0, 14.0, 4.0, 22.4, sp, 0.3, shadow=0.4); slab(cv, 32.7, 14.0, 36.7, 22.4, sp, 0.3, shadow=0.4)
    cv.put(cv.box(4.0, 14.4, 32.7, 17.6, 0.8), lambda bb: cv.cloth(bb, (84, 66, 44), 3.0), bevel=1.2, shadow=0.4)
    slab(cv, 4.0, 17.4, 32.7, 18.6, sp, 0.3, shadow=0.4)
    for k in range(2): panel(cv, 4.4 + k * 14.2, 18.6, 18.0 + k * 14.2, 25.4, sp, 0.8, 0.82)
    slab(cv, 0.0, 25.2, 36.7, 27.0, sp, 0.3, shadow=0.4, tone=0.8)
    return cv
def mk_captain_bed():
    cv = Canvas(56.4, 45.7, 66); sp = 'mahogany'
    for x in (1.6, 54.8): post(cv, x, 0.2, 45.6, [(0, 0.9), (0.04, 1.3), (0.1, 0.8), (0.3, 1.1), (0.45, 0.8), (0.7, 1.0), (0.9, 1.2), (1, 1.0)], sp, 0.5)
    slab(cv, 0.4, 0.4, 56.0, 3.2, sp, 0.4, shadow=0.4)
    cv.put(cv.box(2.4, 3.2, 54.0, 7.0), lambda bb: cv.cloth(bb, (96, 34, 36), 3.0, ((130, 54, 52), 4.0, 0.8)), bevel=0.8, shadow=0.4)           # canopy valance
    for x in np.arange(3.2, 54.0, 2.4): cv.put(cv.poly([(x, 7.0), (x + 2.4, 7.0), (x + 1.2, 8.6)]), lambda bb: cv.cloth(bb, (96, 34, 36), 3.0), bevel=0.6)
    slab(cv, 2.4, 3.0, 54.0, 45.0, sp, 0.1, shadow=0.0, tone=0.35)
    slab(cv, 2.4, 14.0, 20.0, 34.0, sp, 0.2, shadow=0.45, tone=0.7)            # headboard
    cv.put(cv.box(3.0, 29.0, 53.4, 35.4, 1.4), lambda bb: cv.cloth(bb, (214, 206, 186), 3.0, ((60, 80, 120), 3.6, 0.8)), bevel=1.3, shadow=0.45)
    cv.put(cv.box(3.6, 25.0, 17.0, 31.0, 2.4), lambda bb: cv.cloth(bb, (232, 230, 220), 4.0), bevel=1.6, shadow=0.45)
    cv.put(cv.box(19.0, 29.6, 53.0, 37.0, 1.0), lambda bb: cv.cloth(bb, (110, 34, 36), 3.0, ((60, 18, 16), 7.0, 1.0)), bevel=1.0, shadow=0.45)
    slab(cv, 2.0, 35.6, 54.4, 41.4, sp, 0.3, shadow=0.5, tone=0.9)
    for k in range(2): drawer(cv, 3.0 + k * 25.8, 36.4, 28.0 + k * 25.8, 40.6, sp)
    slab(cv, 0.4, 40.6, 56.0, 45.6, sp, 0.3, shadow=0.0, tone=0.5)
    return cv
def mk_peg_rack():
    cv = Canvas(41.7, 45.1, 67); sp = 'pine'
    slab(cv, 0.4, 0.4, 41.3, 44.7, sp, 0.3, shadow=0.4, tone=0.8)
    slab(cv, 0.0, 0.0, 41.7, 3.0, sp, 0.3, shadow=0.5, tone=1.05)
    for x in np.arange(4.0, 40.0, 5.6):
        post(cv, x, 4.0, 4.0 + 6.2, [(0, 0.3), (1, 0.6)], sp, 0.3); cv.put(cv.ell(x - 0.8, 9.2, x + 0.8, 11.0), lambda bb: cv.wood(bb, sp, False, 1.1), bevel=1.4)
    cv.put(cv.poly([(8.0, 8.6), (16.0, 8.6), (17.0, 30.0), (7.0, 30.0)]), lambda bb: cv.cloth(bb, (44, 62, 100), 3.0), bevel=1.2, shadow=0.5)          # a coat
    cv.put(cv.poly([(24.0, 8.6), (31.0, 8.6), (31.4, 26.0), (23.6, 26.0)]), lambda bb: cv.cloth(bb, (122, 100, 60), 3.0), bevel=1.2, shadow=0.5)
    cv.put(cv.ell(33.4, 8.6, 38.6, 12.0), lambda bb: cv.flat(bb, (36, 30, 26), 0.2), bevel=1.2, shadow=0.4)
    for x in np.arange(5.0, 38.0, 8.0): cv.put(cv.ell(x - 0.9, 33.4, x + 0.9, 35.2), lambda bb: cv.wood(bb, sp, False, 1.1), bevel=1.4); post(cv, x, 30.8, 34.0, [(0, 0.3), (1, 0.6)], sp, 0.3)
    return cv

OLD = [('mess_table', mk_mess_table), ('galley_dresser', mk_galley_dresser), ('cask', mk_cask), ('dropleaf_table', mk_dropleaf), ('meat_safe', mk_meat_safe), ('plate_rack', mk_plate_rack),
 ('sideboard', mk_sideboard), ('sea_chest', mk_sea_chest), ('armchair', mk_armchair), ('bachelor_chest', mk_bachelor), ('lowboy_table', mk_lowboy), ('secretary', mk_secretary),
 ('tilt_table', mk_tilt), ('wing_chair', mk_wing), ('dressing_table', mk_dressing), ('highboy', mk_highboy), ('side_chair', mk_side), ('writing_table', mk_writing_table),
 ('captain_desk', mk_captain_desk), ('captain_bed', mk_captain_bed), ('peg_rack', mk_peg_rack), ('wardrobe', mk_wardrobe), ('nav_desk', mk_nav_desk), ('chest_of_drawers', mk_chest_of_drawers),
 ('chart_table', mk_chart_table), ('bookcase', mk_bookcase), ('writing_desk', mk_writing_desk), ('glazed_cabinet', mk_glazed), ('galley_stove', mk_galley_stove), ('kitchen_table', mk_kitchen_table),
 ('pantry', lambda: cabinet(52.1, 42.3, 68, 'pine', 3, 1, base=2.0)), ('operating_table', mk_operating), ('instrument_table', mk_instrument), ('apothecary', mk_apothecary),
 ('washstand', mk_washstand), ('iron_chest', mk_iron_chest), ('long_table', mk_long_table), ('settle_bench', mk_settle)]
m.ITEMS = m.ITEMS + OLD
m.main()
