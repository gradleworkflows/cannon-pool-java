#!/usr/bin/env python3
"""Pixel-art tiles for room walls (wallpapers, wood cover, marble, granite) and skirting boards.
Each id gets V variants (16x16 wall tiles, 16x8 skirting); the game repeats them and picks a variant per cell, like the port floors.
Writes res/art/OBJ_rt_<id>_<v>.png, registers them in res/art/index.json and writes src/cp/draw/RoomTiles.java (the catalogue)."""
import json, random, os
from PIL import Image
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
def sh(c, k): return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (255,)
def mk(w, h): return Image.new('RGBA', (w, h), (0, 0, 0, 0))
def planks(rng, base, w=16, h=16, ph=4, grain=0.12, seam=0.62, knots=0):
    im = mk(w, h); P = im.load()
    for r in range(h // ph):
        k = 0.92 + rng.random() * 0.16
        for y in range(r * ph, (r + 1) * ph):
            for x in range(w):
                c = sh(base, k * (1.0 + (rng.random() - 0.5) * grain * 2 if rng.random() < 0.35 else k))
                P[x, y] = c
        for x in range(w): P[x, r * ph + ph - 1] = sh(base, seam); P[x, r * ph] = sh(base, 1.12)
        # stagger: a butt joint
        jx = rng.randrange(w); 
        for y in range(r * ph, r * ph + ph - 1): P[jx, y] = sh(base, seam + 0.1)
    for _ in range(knots):
        x, y = rng.randrange(2, w - 2), rng.randrange(1, h - 1); P[x, y] = sh(base, 0.5); P[x + 1, y] = sh(base, 0.62)
    return im
def vboards(rng, base, w=16, h=16, bw=4):
    im = mk(w, h); P = im.load()
    for b in range(w // bw):
        k = 0.92 + rng.random() * 0.16
        for x in range(b * bw, (b + 1) * bw):
            for y in range(h): P[x, y] = sh(base, k * (0.95 + rng.random() * 0.1))
        for y in range(h): P[b * bw + bw - 1, y] = sh(base, 0.62); P[b * bw, y] = sh(base, 1.1)
    return im
def panel(rng, base, trim=None, w=16, h=16):
    """a raised panel: a frame of rails and stiles with a sunk centre (wainscot)"""
    im = mk(w, h); P = im.load()
    for y in range(h):
        for x in range(w):
            edge = min(x, y, w - 1 - x, h - 1 - y)
            if edge < 2: c = sh(base, 1.12 if (x < 2 or y < 2) else 0.85)
            elif edge == 2: c = sh(base, 0.6)
            elif edge == 3: c = sh(base, 0.78 if (x == 3 or y == 3) else 1.18)
            else: c = sh(base, 0.97 + (rng.random() - 0.5) * 0.08)
            P[x, y] = c
    if trim:
        for i in range(1, w - 1): P[i, 1] = trim; P[i, h - 2] = trim; P[1, i] = trim; P[w - 2, i] = trim
    return im
def marble(rng, base, vein, w=16, h=16, nv=1, bright=1.0):
    im = mk(w, h); P = im.load()
    bl = [[rng.random() for _ in range(4)] for _ in range(4)]      # soft clouds, repeating (4x4 cells, blended)
    for y in range(h):
        for x in range(w):
            a = bl[(y // 4) % 4][(x // 4) % 4]; P[x, y] = sh(base, bright * (0.95 + a * 0.08 + (rng.random() - 0.5) * 0.03))
    for _ in range(nv):   # a thin vein that wanders mostly one way and wraps round the tile edges so the tiles join
        x, y = rng.randrange(w), rng.randrange(h); dx, dy = rng.choice([(1, 1), (1, 0), (0, 1), (1, -1)])
        for _ in range(rng.randrange(18, 34)):
            P[x % w, y % h] = sh(vein, 0.9 + rng.random() * 0.3)
            if rng.random() < 0.18: P[(x + dy) % w, (y - dx) % h] = sh(vein, 1.35)
            x += dx; y += dy
            if rng.random() < 0.1: dy += rng.choice([-1, 1]); dy = max(-1, min(1, dy))
    return im
def granite(rng, base, cols, w=16, h=16):
    im = mk(w, h); P = im.load()
    for y in range(h):
        for x in range(w):
            r = rng.random(); P[x, y] = sh(base, 0.93 + rng.random() * 0.14) if r < 0.6 else sh(rng.choice(cols), 0.9 + rng.random() * 0.2)
    return im
BM = {  # tiny motif bitmaps, 1 = motif colour
 'damask': ["0000000110000000","0000001111000000","0000011111100000","0000001111000000","0000000110000000","0000000110000000","0001000110001000","0011100110011100","0111110110111110","0011100110011100","0001000110001000","0000000110000000","0000001111000000","0000011111100000","0000001111000000","0000000110000000"],
 'floral': ["0000000000000000","0000011000000000","0000111100000100","0000011000001110","0000001000000100","0000001000000100","0011001100000000","0111100100000000","0011000100000000","0000000100001100","0000000000011110","0000000000001100","0000000001001000","0000000001110000","0000000000000000","0000000000000000"],
}
def paper(rng, bg, fg, kind, fg2=None):
    im = mk(16, 16); P = im.load()
    for y in range(16):
        for x in range(16): P[x, y] = sh(bg, 0.98 + rng.random() * 0.04)
    if kind == 'stripe':
        for x in range(16):
            if (x // 2) % 2 == 0:
                for y in range(16): P[x, y] = sh(fg, 0.96 + rng.random() * 0.08)
            if x % 8 == 0 or x % 8 == 7:
                for y in range(16): P[x, y] = sh(bg, 1.1)
    elif kind == 'check':
        for y in range(16):
            for x in range(16):
                if ((x // 4) + (y // 4)) % 2 == 0: P[x, y] = sh(fg, 0.95 + rng.random() * 0.1)
    elif kind == 'dots':
        for cy in (3, 11):
            for cx in (3, 11):
                for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)): P[cx + dx, cy + dy] = fg
        for cx, cy in ((7, 7), (15, 15), (7, 15), (15, 7)): P[cx % 16, cy % 16] = sh(fg, 0.85)
    else:
        for y, row in enumerate(BM[kind]):
            for x, ch in enumerate(row):
                if ch == '1': P[x, y] = fg
        if kind == 'floral':
            for y, row in enumerate(BM[kind]):
                for x, ch in enumerate(row):
                    if ch == '1' and y in (3, 4) and x in (5, 6, 7) : P[x, y] = fg2 or fg
    return im
def gilt_edges(im, col):
    P = im.load()
    for i in range(im.width): P[i, 0] = col; P[i, im.height - 1] = col
    return im
GL = {'glyph_eye': ["0000000000000000","0000011111100000","0001100000011000","0010001111000100","0100011111100010","0100011001100010","0100011111100010","0010001111000100","0001100000011000","0000011111100000","0000000000000000","0000000000000000","0000000000000000","0000000000000000","0000000000000000","0000000000000000"]}
def skirt_plain(rng, base, w=16, h=8, cap=1.15):
    im = mk(w, h); P = im.load()
    for y in range(h):
        for x in range(w):
            k = cap if y == 0 else (0.7 if y == h - 1 else 1.0 - (y > 5) * 0.12 + (rng.random() - 0.5) * 0.08)
            P[x, y] = sh(base, k)
    for x in range(w): P[x, 2] = sh(base, 0.78); P[x, 3] = sh(base, 1.08)
    return im
def skirt_marble(rng, base, vein):
    im = marble(rng, base, vein, 16, 8, 1, 1.0); P = im.load()
    for x in range(16): P[x, 0] = sh(base, 1.2); P[x, 7] = sh(base, 0.7); P[x, 1] = sh(base, 1.1)
    return im
def skirt_gold(rng, base, gold):
    im = skirt_plain(rng, base); P = im.load()
    for x in range(16): P[x, 0] = gold; P[x, 1] = sh(gold, 0.8); P[x, 6] = gold; P[x, 7] = sh(gold, 0.6)
    for x in range(1, 16, 4): P[x, 3] = gold; P[x, 4] = sh(gold, 0.8)
    return im
def skirt_iron(rng, base):
    im = mk(16, 8); P = im.load()
    for y in range(8):
        for x in range(16): P[x, y] = sh(base, 1.2 if y == 0 else 0.65 if y == 7 else 0.95 + (rng.random() - 0.5) * 0.08)
    for x in (2, 10): 
        P[x, 3] = sh(base, 1.5); P[x + 1, 3] = sh(base, 0.8); P[x, 4] = sh(base, 0.7)
    return im
def skirt_carved(rng, base):
    im = skirt_plain(rng, base, cap=1.05); P = im.load()
    for x in range(1, 15):   # a carved zigzag with a lozenge every 8 px (voodoo band)
        y = 3 + (1 if (x % 4) in (1, 2) else 0); P[x, y] = sh(base, 0.45)
    for cx in (3, 11):
        for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)): P[cx + dx, 3 + dy + 1] = sh(base, 0.4)
        P[cx, 4] = sh(base, 1.35)
    return im
OUT = []  # (id, name, kind, variants, avg)
def save(i, name, kind, imgs):
    for v, im in enumerate(imgs): im.save(os.path.join(R, 'res/art', 'OBJ_rt_%s_%d.png' % (i, v)))
    n = 0; s = [0, 0, 0]
    for im in imgs:
        for p in im.getdata(): s = [s[k] + p[k] for k in range(3)]; n += 1
    OUT.append((i, name, kind, len(imgs), [int(x / n) for x in s], imgs[0].size))
def variants(f, n=4, seed=1):
    return [f(random.Random(seed * 100 + k)) for k in range(n)]
# ---- wall covers
save('paper_cream', 'Cream paper', 'wall', variants(lambda r: paper(r, (232, 222, 196), (214, 202, 176), 'dots'), 2))
save('paper_green', 'Green striped paper', 'wall', variants(lambda r: paper(r, (200, 214, 170), (128, 164, 112), 'stripe'), 2))
save('paper_red', 'Red striped paper', 'wall', variants(lambda r: paper(r, (228, 208, 180), (170, 70, 64), 'stripe'), 2))
save('paper_damask', 'Blue damask paper', 'wall', variants(lambda r: paper(r, (150, 170, 204), (96, 120, 168), 'damask'), 2))
save('paper_floral', 'Rose floral paper', 'wall', variants(lambda r: paper(r, (232, 214, 196), (198, 100, 116), 'floral', (236, 200, 110)), 2))
save('paper_check', 'Brown check paper', 'wall', variants(lambda r: paper(r, (204, 174, 130), (150, 112, 76), 'check'), 2))
save('paper_dots', 'Ochre dotted paper', 'wall', variants(lambda r: paper(r, (222, 200, 152), (176, 130, 60), 'dots'), 2))
for i, n, b, kn in (('oak', 'Oak planking', (150, 108, 62), 1), ('mahogany', 'Mahogany planking', (112, 52, 36), 0), ('teak', 'Teak planking', (176, 132, 70), 0), ('pine', 'Pale pine planking', (212, 176, 120), 2), ('ebony', 'Ebony planking', (52, 40, 36), 0), ('ironwood', 'Ironwood planking', (84, 58, 46), 0)):
    save('wood_' + i, n, 'wall', variants(lambda r, b=b, kn=kn: planks(r, b, knots=kn), 4, 7))
for i, n, b in (('oak', 'Oak boards (upright)', (150, 108, 62)), ('pine', 'Pine boards (upright)', (212, 176, 120)), ('mahogany', 'Mahogany boards (upright)', (112, 52, 36))):
    save('board_' + i, n, 'wall', variants(lambda r, b=b: vboards(r, b), 4, 9))
for i, n, b, t in (('oak', 'Oak wainscot panels', (150, 108, 62), None), ('mahogany', 'Mahogany wainscot panels', (112, 52, 36), None), ('ironwood_gilt', 'Ironwood panels, gold trim', (84, 58, 46), (214, 176, 70, 255)), ('ebony_gilt', 'Ebony panels, gold trim', (52, 40, 36), (214, 176, 70, 255)), ('teak_brass', 'Teak panels, brass trim', (176, 132, 70), (190, 150, 60, 255))):
    save('panel_' + i, n, 'wall', variants(lambda r, b=b, t=t: panel(r, b, t), 2, 11))
save('marble_white', 'White marble', 'wall', variants(lambda r: marble(r, (232, 232, 226), (168, 170, 178, 255)), 6, 21))
save('marble_black', 'Black marble', 'wall', variants(lambda r: marble(r, (46, 46, 52), (190, 190, 196, 255)), 6, 23))
save('marble_green', 'Green marble', 'wall', variants(lambda r: marble(r, (70, 118, 92), (200, 224, 208, 255)), 6, 25))
save('marble_rose', 'Rose marble', 'wall', variants(lambda r: marble(r, (214, 170, 164), (150, 100, 102, 255)), 6, 27))
save('granite_grey', 'Grey granite', 'wall', variants(lambda r: granite(r, (128, 128, 130), [(60, 60, 64), (200, 200, 204), (150, 140, 130)]), 6, 31))
save('granite_red', 'Red granite', 'wall', variants(lambda r: granite(r, (150, 84, 76), [(70, 40, 40), (226, 190, 170), (200, 140, 120)]), 6, 33))
# ---- skirting boards (16x8)
SK = []
def sk(i, n, imgs): save('skirt_' + i, n, 'skirt', imgs)
sk('pine', 'Pine skirting', variants(lambda r: skirt_plain(r, (212, 176, 120)), 3, 41))
sk('oak', 'Oak skirting', variants(lambda r: skirt_plain(r, (150, 108, 62)), 3, 43))
sk('mahogany', 'Mahogany skirting', variants(lambda r: skirt_plain(r, (112, 52, 36)), 3, 45))
sk('ebony', 'Ebony skirting', variants(lambda r: skirt_plain(r, (52, 40, 36)), 3, 47))
sk('ironwood', 'Ironwood skirting', variants(lambda r: skirt_plain(r, (84, 58, 46)), 3, 49))
sk('ironwood_carved', 'Carved ironwood skirting (voodoo)', variants(lambda r: skirt_carved(r, (84, 58, 46)), 3, 51))
sk('oak_gilt', 'Oak skirting, gold trim', variants(lambda r: skirt_gold(r, (150, 108, 62), (222, 184, 78, 255)), 2, 53))
sk('ebony_gilt', 'Ebony skirting, gold trim', variants(lambda r: skirt_gold(r, (52, 40, 36), (222, 184, 78, 255)), 2, 55))
sk('marble_white', 'White marble skirting', variants(lambda r: skirt_marble(r, (232, 232, 226), (150, 152, 160, 255)), 4, 57))
sk('marble_black', 'Black marble skirting', variants(lambda r: skirt_marble(r, (46, 46, 52), (200, 200, 205, 255)), 4, 59))
sk('granite', 'Granite skirting', variants(lambda r: granite(r, (128, 128, 130), [(60, 60, 64), (200, 200, 204)], 16, 8), 4, 61))
sk('iron', 'Riveted iron skirting', variants(lambda r: skirt_iron(r, (96, 100, 110)), 2, 63))
sk('brass', 'Brass skirting', variants(lambda r: skirt_iron(r, (196, 158, 70)), 2, 65))
# ---- register + catalogue
p = os.path.join(R, 'res/art/index.json'); ix = json.load(open(p)); tgt = ix['OBJ_ART']
for i, n, kind, nv, avg, sz in OUT:
    for v in range(nv): tgt['RT_%s_%d' % (i, v)] = {"w": sz[0], "h": sz[1], "ox": 0.0, "oy": 0.0, "file": "OBJ_rt_%s_%d.png" % (i, v)}
json.dump(ix, open(p, 'w'), indent=1)
j = ['package cp.draw;', '', '/** Generated by tools/make_room_tiles.py: the room wall covers and skirting boards. {id, name, kind, variants, avg r, g, b} */', 'public final class RoomTiles {', '  private RoomTiles() {}', '  public static final String[][] ALL = {']
j += ['    { "%s", "%s", "%s", "%d", "%d", "%d", "%d" },' % (i, n, k, nv, a[0], a[1], a[2]) for i, n, k, nv, a, sz in OUT]
j += ['  };', '}', '']
open(os.path.join(R, 'src/cp/draw/RoomTiles.java'), 'w').write('\n'.join(j))
print(len(OUT), 'tile sets')
