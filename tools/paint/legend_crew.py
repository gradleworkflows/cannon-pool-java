import cv2, numpy as np
from headmix import *
from batch2 import rag_color, smooth_skin
from crew import *
import crew
BLK = (26, 26, 30); DARK = (38, 44, 58); GING = (36, 66, 178); BRN = (40, 60, 90)
def hd(i, base, hair=None, rag=None, rag_poly=None, tone_a=(0, 0), warps=None, scars=(), dirt_a=0.0, beard=None, young=0.0):
    h = load(base)
    if warps: h = warp(h, warps)
    if young: h = smooth_skin(h, young, base if base in BEARD else 'cap')
    h = tone(h, base, *tone_a)
    if rag is not None:
        if rag_poly: h = rag_color(h, rag_poly, *rag)
        else: h = recolor_cloth(h, rag[0], rag[1], rag[2], rag[3] if len(rag) > 3 else 0.0)
    if hair is not None: h = hair_color(h, base, hair, 0.95)
    if beard is not None: h = hair_color(h, base, beard, 0.9, BEARD[base])
    if dirt_a: h = dirt(h, dirt_a, i)
    for pts in scars: h = scar(h, pts, 0.95, i)
    cv2.imwrite('/tmp/paint/heads/lc_%d.png' % i, h); return h
def make_heads():
    hd(1, 'ch0', hair=DARK, tone_a=(-8, 8), warps=[(72, 55, 12, 1, 4), (62, 45, 14, 2, 0)], scars=[[(60, 22), (64, 29), (67, 36)]], dirt_a=.3, beard=BLK)
    hd(2, 'ch4', rag=(0, 0, .3), rag_poly=[(12, 30), (22, 8), (44, 0), (68, 6), (76, 20), (60, 24), (44, 28), (30, 38), (20, 56), (8, 52)], tone_a=(-4, 8), warps=[(78, 38, 8, 3, 1), (70, 44, 6, 1, 3)], scars=[[(62, 30), (68, 40), (74, 52)]], dirt_a=.3)
    hd(3, 'cap', rag=(0, 0, .3), rag_poly=[(12, 10), (22, 2), (40, 0), (58, 6), (62, 18), (50, 20), (40, 25), (28, 29), (18, 32), (6, 40), (2, 34), (8, 22)], hair=BLK, beard=BLK, tone_a=(-12, 10), warps=[(60, 56, 8, 1, 3), (58, 29, 8, 2, -1.5)])
    hd(4, 'ch5', rag=(355, 1.0, .75, .5), tone_a=(-2, 6), warps=[(66, 40, 8, 2, 1)], scars=[[(58, 24), (63, 33), (68, 42)]], dirt_a=.4)
    hd(5, 'ch2', rag=(0, 0, .22, .0), tone_a=(-6, 8), warps=[(62, 52, 10, 0, 3)], scars=[[(66, 36), (70, 44), (74, 54)]], dirt_a=.25)
    hd(6, 'ch3', rag=(0, 0, .3), rag_poly=HAIR['ch3'][:6] + [(44, 27), (34, 34), (28, 46), (14, 60), (10, 52), (14, 40)], tone_a=(8, 12), warps=[(72, 56, 10, 1, 3), (66, 40, 7, 2, 1)], scars=[[(60, 26), (64, 33), (68, 40)]], young=.3)
    hd(7, 'ch7', rag=(0, 0, .3), rag_poly=HAIR['ch7'][:6] + [(46, 28), (38, 36), (30, 50), (18, 62), (12, 52), (18, 40)], tone_a=(-6, 8), warps=[(78, 41, 7, 2, -1), (66, 58, 9, -1, 3)], scars=[[(64, 20), (68, 28), (72, 36)]], dirt_a=.2)
    hd(8, 'ch6', rag=(355, 1.0, .5, .5), tone_a=(-14, 6), warps=[(80, 40, 10, 3, 1), (68, 56, 10, 0, 4)], scars=[[(70, 24), (72, 33), (76, 44)]])
CREW = [  # name, body, head, vest, sash, pants, wear
 ('1', 'ch0', 'lc_1', (350, .5, .25, 0.0), (355, 1, .8, .4), (30, .3, .55), 10),
 ('2', 'ch4', 'lc_2', (0, .0, .3, 0.0), (355, 1.1, .85, .5), (215, .25, .55), 14),
 ('3', 'ch2', 'lc_3', (355, .9, .6), (0, 0, .35, 0.0), (28, .3, .5), 8),
 ('4', 'ch5', 'lc_4', (0, 0, .3, 0.0), (355, 1, .9, .5), (210, .2, .55), 16),
 ('5', 'ch7', 'lc_5', (350, .8, .55), (355, 1, .9, .5), (25, .3, .6), 10),
 ('6', 'ch3', 'lc_6', (0, 0, .28, 0.0), (355, 1.1, .85, .5), (30, .25, .6), 6),
 ('7', 'ch0', 'lc_7', (355, .9, .5), (0, 0, .3, 0.0), (35, .25, .5), 12),
 ('8', 'ch3', 'lc_8', (0, 0, .3, 0.0), (355, 1.1, .85, .5), (215, .25, .55), 4),
]
def fig(body, head, vest, sash, pn, wn, seed, bulk):
    P, L = build(body, head, vest, sash, None, wn, seed, None, bulk)
    for k in ('thigh_a', 'thigh_b'):
        im, pv = P[k]; P[k] = (recolor(im, pn[0], pn[1], pn[2], smin=0.0, vmax=0.95, sth=0.08), pv)
    return P, L
if __name__ == '__main__':
    make_heads(); S = 1.5; cw, H = 215, 345; tiles = []
    P, L = fig('ch4', 'b2_legend', (0, 0, .26, 0.0), (355, 1.1, .8, .5), (210, .2, .5), 6, 1, 1.2)
    c = np.full((H, cw, 3), (92, 80, 70), np.uint8); draw(P, L, c, -423, 0); cv2.putText(c, 'THE LEGEND', (4, 14), 0, .45, (255, 255, 255), 1, cv2.LINE_AA); tiles.append(c)
    for i, (n, body, head, vest, sash, pn, wn) in enumerate(CREW):
        P, L = fig(body, head, vest, sash, pn, wn, i + 2, 1.11)
        c = np.full((H, cw, 3), (92, 80, 70), np.uint8); draw(P, L, c, -423, 0); cv2.putText(c, 'crew ' + n, (4, 14), 0, .45, (255, 255, 255), 1, cv2.LINE_AA); tiles.append(c)
    tiles.append(np.full((H, cw, 3), (92, 80, 70), np.uint8))
    rows = [np.hstack(tiles[:5]), np.hstack(tiles[5:])]
    cv2.imwrite('/tmp/paint/legend_crew.png', cv2.resize(np.vstack(rows), None, fx=S, fy=S, interpolation=cv2.INTER_CUBIC))
