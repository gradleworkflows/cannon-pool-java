#!/usr/bin/env python3
"""More period furniture: day bed, ship's locker, hat stand, chart chest, barrel table, card table, globe stand, long-case clock, spice cabinet,
officer's trunk, lectern, ladder-back chair, hanging mirror.  python3 -I tools/make_furniture4.py [--look k] [--sheet f] [--noreg] [ids]"""
import sys, os, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from furnlib import *
import make_furniture2 as m
from make_furniture2 import slab, post, rod, quad, panel, hinges, drawer, foot_bun, table_legs, cornice, stringing, rosette, wd
def day_bed():
    cv = Canvas(52, 22, 41); sp = 'walnut'
    for x in (3.0, 49.0): foot_bun(cv, x, 14.0, 21.8, 1.0, sp)
    for x in (14.0, 38.0): post(cv, x, 15.0, 21.6, [(0, 0.5), (0.5, 0.8), (1, 0.5)], sp, 0.3, 0.8)
    quad(cv, [(0.6, 4.0), (3.0, 1.0), (3.9, 15.0), (1.4, 15.0)], sp, True, 0.4)                       # the raised scrolled head end
    cv.put(cv.ell(0.2, 0.2, 4.6, 4.6), wd(cv, sp), bevel=1.6, shadow=0.4)
    slab(cv, 1.0, 12.4, 51.0, 15.4, sp, 0.4, shadow=0.5)
    cv.put(cv.box(4.0, 8.8, 49.6, 12.6, 1.6), lambda bb: cv.fabric(bb, 'wool_1', (116, 40, 44), 0.4, 1.6), bevel=1.7, shadow=0.45)   # the mattress
    for x in range(8, 48, 8): cv.put(cv.ell(x - 0.5, 9.7, x + 0.5, 10.7), cv.brass_tex, bevel=1.0)   # buttons
    cv.put(cv.box(4.2, 4.4, 14.0, 9.4, 2.4), lambda bb: cv.fabric(bb, 'linen_1', (212, 196, 160), 0.3, 1.4), bevel=1.9, shadow=0.4)   # bolster
    return cv
def ship_locker():
    cv = Canvas(20, 40, 42); sp = 'pine'
    slab(cv, 0.0, 38.0, 20.0, 40.0, sp, 0.3, shadow=0.4, tone=0.8)
    slab(cv, 0.4, 0.2, 19.6, 38.2, sp, 0.3, shadow=0.55)
    for x0, x1 in ((1.2, 9.8), (10.2, 18.8)): panel(cv, x0, 1.2, x1, 37.0, sp, 0.9, 0.85)
    hinges(cv, 1.2, 1.2, 37.0, 1); hinges(cv, 18.8, 1.2, 37.0, -1)
    cv.put(cv.box(9.0, 18.0, 11.0, 22.0, 0.15), cv.iron_tex, bevel=1.3, shadow=0.3); cv.put(cv.ell(9.6, 19.4, 10.4, 20.2), lambda bb: cv.flat(bb, (14, 10, 8), 0.1), bevel=0.2)
    slab(cv, 0.0, 0.0, 20.0, 1.8, sp, 0.3, shadow=0.4, tone=1.1)
    return cv
def hat_stand():
    cv = Canvas(11, 50, 43); sp = 'mahogany'
    post(cv, 5.5, 3.0, 47.0, [(0, 0.55), (0.1, 0.75), (0.5, 0.55), (0.8, 0.7), (1, 0.9)], sp, 0.3, 0.9)
    cv.put(cv.ell(3.4, 0.2, 7.6, 3.6), wd(cv, sp), bevel=1.6, shadow=0.3)
    for y, l in ((9.0, 4.4), (16.0, 4.0), (23.0, 3.4)):
        for sx in (-1, 1):
            cv.put(cv.line(5.5, y, 5.5 + sx * l, y - 3.0, 0.55), cv.brass_tex, bevel=0.9, shadow=0.2)
            cv.put(cv.ell(5.5 + sx * l - 0.5, y - 3.5, 5.5 + sx * l + 0.5, y - 2.5), cv.brass_tex, bevel=1.0)
    for sx in (-1, 1): quad(cv, [(5.5, 45.0), (5.5 + sx * 5.2, 49.6), (5.5 + sx * 4.2, 49.9), (5.5, 47.4)], sp, False, 0.4)
    cv.put(cv.box(4.2, 46.2, 6.8, 49.6, 0.3), wd(cv, sp), bevel=1.0, shadow=0.3)
    return cv
def chart_chest():
    cv = Canvas(34, 16, 44); sp = 'oak'
    for x in (2.0, 32.0): foot_bun(cv, x, 12.6, 15.9, 0.8, sp)
    slab(cv, 0.0, 0.1, 34.0, 13.2, sp, 0.3, shadow=0.5)
    for k in range(4): drawer(cv, 1.0, 0.9 + k * 3.0, 33.0, 3.6 + k * 3.0, sp)
    slab(cv, 0.0, 0.0, 34.0, 1.1, sp, 0.3, shadow=0.3, tone=1.12)
    for x in (0.4, 33.6): cv.put(cv.box(x - 0.5, 0.2, x + 0.5, 13.0, 0.1), cv.brass_tex, bevel=1.0, shadow=0.2)
    return cv
def barrel_table():
    cv = Canvas(18, 22, 45); sp = 'oak'
    cv.put(cv.poly([(2.2, 3.2), (15.8, 3.2), (16.8, 7), (17.2, 11), (16.8, 15), (15.6, 21.8), (2.4, 21.8), (1.2, 15), (0.8, 11), (1.2, 7)]), lambda bb: cv.wood(bb, sp, True, 0.9), bevel=1.3, shadow=0.5)
    for y in (6.0, 9.2, 13.2, 17.4): cv.put(cv.line(1.0, y, 17.0, y, 0.55), cv.iron_tex, bevel=1.2, shadow=0.15)          # the iron hoops
    for x in (4.6, 7.0, 9.0, 11.0, 13.4): cv.put(cv.line(x, 3.5, x, 21.5, 0.07), lambda bb: cv.flat(bb, (22, 12, 6), 0.1), bevel=0.0)
    slab(cv, 0.0, 0.8, 18.0, 3.4, sp, 0.6, shadow=0.45, tone=1.1)
    return cv
def card_table():
    cv = Canvas(26, 20, 46); sp = 'mahogany'
    cv.put(cv.box(0.2, 0.6, 25.8, 2.6, 0.4), lambda bb: cv.fabric(bb, 'wool_1', (34, 96, 58), 0.4, 1.6), bevel=1.0, shadow=0.3)     # green baize
    slab(cv, 0.0, 1.8, 26.0, 4.8, sp, 0.5, shadow=0.5)
    for x in (3.0, 23.0): post(cv, x, 4.6, 19.8, [(0, 0.7), (0.3, 0.55), (0.55, 0.8), (0.8, 0.45), (1, 0.55)], sp, 0.35, 0.85)
    slab(cv, 2.0, 5.0, 24.0, 6.6, sp, 0.3, shadow=0.3, tone=0.9)
    for x in (4.2, 21.8): cv.put(cv.ell(x - 0.6, 1.0, x + 0.6, 2.0), cv.brass_tex, bevel=0.8)
    return cv
def globe_stand():
    cv = Canvas(16, 34, 47); sp = 'walnut'
    post(cv, 8.0, 18.0, 33.8, [(0, 0.5), (0.3, 0.9), (0.5, 0.5), (0.8, 0.8), (1, 1.2)], sp, 0.3, 0.9)
    for sx in (-1, 1): quad(cv, [(8.0, 31.0), (8.0 + sx * 6.5, 33.9), (8.0 + sx * 5.4, 34.0), (8.0, 32.6)], sp, False, 0.4)
    cv.put(cv.ell(1.0, 0.8, 15.0, 14.8), lambda bb: cv.flat(bb, (186, 190, 168), 0.2), bevel=2.4, shadow=0.45, cyl=(0, 1))      # the globe, parchment sea
    for k, (a, b, c_, d) in enumerate(((2.4, 3.8, 6.6, 8.4), (8.0, 5.0, 12.0, 10.4), (5.4, 9.8, 9.0, 12.4), (10.0, 3.0, 13.0, 5.2))):
        cv.put(cv.ell(a, b, c_, d), lambda bb: cv.flat(bb, (126, 150, 98), 0.3), bevel=0.4)          # land masses
    cv.put(cv.ell(1.0, 0.8, 15.0, 14.8), lambda bb: cv.flat(bb, (0, 0, 0), 0.0), bevel=0.0, glow=0.0) if False else None
    cv.put(cv.line(2.4, 14.6, 8.0, 17.8, 0.5), cv.brass_tex, bevel=0.8); cv.put(cv.line(13.6, 14.6, 8.0, 17.8, 0.5), cv.brass_tex, bevel=0.8)
    cv.put(cv.ell(0.6, 0.4, 15.4, 15.2), lambda bb: cv.flat(bb, (0, 0, 0), 0.0), bevel=0.0) if False else None
    for dx in (-0.0,): cv.put(cv.box(7.7, 0.0, 8.3, 16.0, 0.1), cv.brass_tex, bevel=0.9)
    return cv
def grandfather_clock():
    cv = Canvas(10, 56, 48); sp = 'mahogany'
    slab(cv, 0.4, 50.0, 9.6, 56.0, sp, 0.4, shadow=0.5, tone=0.9)
    slab(cv, 1.2, 18.0, 8.8, 50.0, sp, 0.3, shadow=0.5)
    panel(cv, 2.0, 30.0, 8.0, 49.0, sp, 0.8, 0.85)
    cv.put(cv.ell(3.8, 33.0, 6.2, 35.4), cv.brass_tex, bevel=1.4)                        # the pendulum bob seen through the door's glass
    cv.put(cv.box(2.8, 31.0, 7.2, 48.0, 0.1), lambda bb: cv.flat(bb, (40, 34, 30), 0.1), bevel=0.0) if False else None
    slab(cv, 0.4, 15.0, 9.6, 18.4, sp, 0.3, shadow=0.45, tone=1.1)
    slab(cv, 0.8, 0.0, 9.2, 15.2, sp, 0.4, shadow=0.45)                                   # the hood
    cv.put(cv.ell(1.6, 2.6, 8.4, 13.4), cv.brass_tex, bevel=1.5, shadow=0.2)
    cv.put(cv.ell(2.1, 3.1, 7.9, 12.9), lambda bb: cv.flat(bb, (236, 230, 212), 0.15), bevel=0.9)     # the dial
    for k in range(12):
        a = k * math.pi / 6; cv.put(cv.line(5 + 2.6 * math.sin(a), 8 - 2.6 * math.cos(a), 5 + 3.0 * math.sin(a), 8 - 3.0 * math.cos(a), 0.2), lambda bb: cv.flat(bb, (20, 16, 14), 0.1), bevel=0.0)
    cv.put(cv.line(5, 8, 5.9, 5.6, 0.26), lambda bb: cv.flat(bb, (14, 12, 12), 0.1), bevel=0.2); cv.put(cv.line(5, 8, 3.2, 9.0, 0.2), lambda bb: cv.flat(bb, (14, 12, 12), 0.1), bevel=0.2)
    cv.put(cv.ell(4.2, 0.0, 5.8, 1.4), cv.brass_tex, bevel=1.4)
    return cv
def spice_cabinet():
    cv = Canvas(14, 18, 49); sp = 'pine'
    slab(cv, 0.0, 0.0, 14.0, 17.8, sp, 0.3, shadow=0.5)
    for r in range(4):
        for c in range(3):
            x0 = 0.9 + c * 4.1; y0 = 1.0 + r * 4.2; panel(cv, x0, y0, x0 + 3.8, y0 + 3.9, sp, 0.4, 0.85)
            cv.put(cv.ell(x0 + 1.5, y0 + 1.5, x0 + 2.3, y0 + 2.3), cv.brass_tex, bevel=1.0)
    return cv
def officers_trunk():
    cv = Canvas(26, 16, 50)
    cv.put(cv.poly([(1.0, 6.0), (2.4, 2.0), (6.0, 0.4), (20.0, 0.4), (23.6, 2.0), (25.0, 6.0)]), lambda bb: cv.leather(bb, (92, 56, 34)), bevel=2.0, shadow=0.45)      # the domed lid
    cv.put(cv.box(0.2, 6.0, 25.8, 15.6, 0.5), lambda bb: cv.leather(bb, (84, 50, 30)), bevel=1.6, shadow=0.5)
    for x in (3.6, 22.4): cv.put(cv.box(x - 0.9, 0.8, x + 0.9, 15.6, 0.1), cv.iron_tex, bevel=1.2, shadow=0.2)               # iron straps
    cv.put(cv.box(0.0, 5.6, 26.0, 6.8, 0.1), cv.brass_tex, bevel=1.3, shadow=0.2)
    for x in np.arange(1.0, 25.5, 2.2):
        for y in (3.0, 9.0, 14.0): cv.put(cv.ell(x - 0.3, y - 0.3, x + 0.3, y + 0.3), cv.brass_tex, bevel=0.9) if y != 3.0 or 6 < x < 20 else None
    brass_fitting(cv, 13.0, 8.0, 1.2, 1.6, 'plate')
    for x in (0.2, 25.8): cv.put(cv.box(x - 0.9, 13.4, x + 0.9, 16.0, 0.2), cv.brass_tex, bevel=1.2)
    return cv
def lectern():
    cv = Canvas(14, 34, 51); sp = 'oak'
    post(cv, 7.0, 10.0, 33.6, [(0, 0.8), (0.3, 0.55), (0.6, 0.8), (1, 0.7)], sp, 0.3, 0.85)
    slab(cv, 2.0, 32.0, 12.0, 34.0, sp, 0.5, shadow=0.4, tone=0.9)
    cv.put(cv.poly([(0.4, 8.0), (13.6, 8.0), (13.6, 4.6), (0.4, 1.8)]), lambda bb: cv.wood(bb, sp, False, 1.05), bevel=1.2, shadow=0.45)
    cv.put(cv.poly([(1.0, 5.0), (13.0, 5.0), (13.0, 3.4), (1.0, 0.8)]), lambda bb: cv.flat(bb, (222, 208, 170), 0.3), bevel=1.0)        # a book lying open
    cv.put(cv.line(7.0, 0.9, 7.0, 4.8, 0.12), lambda bb: cv.flat(bb, (60, 44, 30), 0.1), bevel=0.0)
    slab(cv, 0.0, 6.6, 14.0, 9.0, sp, 0.3, shadow=0.4, tone=1.0)
    return cv
def ladder_back_chair():
    cv = Canvas(15, 27, 52); sp = 'elm'
    for x in (3.2, 11.8): post(cv, x, 13.0, 26.8, [(0, 0.5), (0.4, 0.6), (0.8, 0.45), (1, 0.4)], sp, 0.2, 0.7)
    for x in (3.2, 11.8): post(cv, x, 0.4, 13.4, [(0, 0.5), (0.5, 0.5), (1, 0.55)], sp, 0.2, 0.8)
    for y in (2.2, 4.8, 7.4, 10.0): rod(cv, 3.2, y, 11.8, y, 0.7 if y > 3 else 0.9, sp, 0.3)                    # the ladder slats
    cv.put(cv.box(1.8, 13.4, 13.2, 15.8, 0.5), lambda bb: cv.rush(bb, False), bevel=1.2, shadow=0.45)                        # rush seat
    for x in (4.4, 10.6): rod(cv, x, 22.0, x, 25.6, 0.4, sp, 0.1)
    rod(cv, 3.2, 21.6, 11.8, 21.6, 0.5, sp, 0.2)
    return cv
def hanging_mirror():
    cv = Canvas(14, 20, 53)
    cv.put(cv.box(0.0, 0.0, 14.0, 20.0, 1.2), lambda bb: cv.gold_tex(bb), bevel=2.2, shadow=0.35)
    cv.put(cv.box(1.4, 1.4, 12.6, 18.6, 0.5), lambda bb: cv.flat(bb, (118, 138, 146), 0.12), bevel=1.2)
    cv.put(cv.poly([(2.0, 18.0), (5.5, 2.0), (7.5, 2.0), (4.0, 18.0)]), lambda bb: cv.flat(bb, (214, 228, 232), 0.3), bevel=0.0)
    return cv
ITEMS = [('day_bed', day_bed), ('ship_locker', ship_locker), ('hat_stand', hat_stand), ('chart_chest', chart_chest), ('barrel_table', barrel_table), ('card_table', card_table),
         ('globe_stand', globe_stand), ('grandfather_clock', grandfather_clock), ('spice_cabinet', spice_cabinet), ('officers_trunk', officers_trunk),
         ('lectern', lectern), ('ladder_back_chair', ladder_back_chair), ('hanging_mirror', hanging_mirror)]
if __name__ == "__main__":
    m.ITEMS = ITEMS; m.main()
