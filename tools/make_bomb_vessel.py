#!/usr/bin/env python3
"""The Bomb-vessel bombard (the big naval bombard of the bomb ketches and galiots): a short, thick cast-bronze mortar-like barrel, longer than the small sea mortar, with a narrow powder chamber,
trunnions near the breech, reinforce rings and a moulded muzzle; and its solid oak bed with a trunnion seat, iron cap-square, straps and a quoin wedge, on a swivel plank.  Muzzle to the RIGHT.
CANNON_ART bomb_vessel (barrel, 200 x 104, pivot on the trunnion), bomb_vessel_c (bed, drawn over the barrel's breech), gun_bomb_vessel (side picture).  python3 -I tools/make_bomb_vessel.py"""
import sys, os, json, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from PIL import Image
import furnlib as F
import make_cannon_art as M
import make_base_guns as B
R0 = B.R0; S = 6
W, H, CY, HF, PU = 200, 104, 52.0, 46.0, 44.0
PY_BED = 18.0
OX = 26                                                                                                                                      # extra room behind the breech: the turned barrel's breech must sit inside the bed
def bed():
    M.setres(S); cv = F.Canvas(W + OX, 96, 64); wood = lambda t: M.wood_fn(cv, 'oak', t); iron = M.iron_fn(cv, 0.3, 0.8); X = lambda v: v + OX
    Pl = lambda pts: cv.poly([(X(x), y) for x, y in pts]); Bx = lambda x0, y0, x1, y1, r: cv.box(X(x0), y0, X(x1), y1, r)
    cv.put(Bx(-24, 88, 200, 93, 0.4), iron, bevel=1.0, shadow=0.35)                                                                        # the wrought-iron square floor, bolted down through the deck
    for x in (-19, 0, 24, 48, 72, 96, 120, 144, 168, 195): M.bolt(cv, X(x), 90.5, 0.8)
    cv.put(Pl([(-24, 93), (-24, 84), (-18, 84), (-18, 93)]), iron, bevel=0.9, shadow=0.3); cv.put(Pl([(194, 93), (194, 84), (200, 84), (200, 93)]), iron, bevel=0.9, shadow=0.3)   # corner lugs of the floor frame
    cv.put(Bx(-18, 80, 192, 88, 0.5), iron, bevel=1.2, shadow=0.4)                                                                          # the iron bed: a heavy slide on the floor, with a raised rim and the swivel pin
    cv.put(Bx(-18, 77.5, 192, 80, 0.3), iron, bevel=0.8, shadow=0.3)
    for x in (-10, 30, 70, 110, 150, 184): M.bolt(cv, X(x), 84, 0.9)
    cv.put(Bx(92, 86, 108, 91, 0.3), iron, bevel=0.8, shadow=0.25)
    cv.put(Bx(-16, 70, 190, 78, 0.6), wood(0.8), bevel=1.4, shadow=0.4)                                                                     # the oak sole timber of the carriage, resting on the iron bed
    cheek = [(-16, 78), (-16, 60), (-2, 60), (-2, 48), (12, 48), (12, 36), (26, 36), (26, 24), (30, 24), (30, 8), (60, 8), (60, 24), (96, 24), (96, 34), (130, 34), (130, 44), (172, 44), (172, 78)]   # tall at the trunnion, stepped down toward the muzzle
    cv.put(Pl(cheek), wood(1.0), bevel=1.8, shadow=0.5)
    cv.put(Bx(28, 12, 64, 16, 0.6), iron, bevel=1.0, shadow=0.3)                                                                            # the cap-square over the trunnion
    M.bolt(cv, X(31.5), 14, 0.9); M.bolt(cv, X(60.5), 14, 0.9)
    cv.put(M.ring_mask(cv, X(PU), PY_BED, 6.2, 8.8), iron, bevel=1.0, shadow=0.3)                                                           # the bearing ring round the trunnion
    for x in (-8, 80, 116, 150):                                                                                                            # iron straps down the cheek
        y0 = 44 if x < 0 else 30 if x < 110 else 40
        cv.put(Bx(x, y0, x + 4.2, 70, 0.4), iron, bevel=0.9, shadow=0.25); M.bolt(cv, X(x + 2.1), y0 + 8, 0.8); M.bolt(cv, X(x + 2.1), 64, 0.8)
    cv.put(Pl([(52, 72), (60, 72), (128, 36), (120, 36)]), iron, bevel=0.9, shadow=0.25)                                                   # a diagonal iron strap
    for rx in (92, 140): cv.put(M.ring_mask(cv, X(rx), 56, 3.2, 5.4), iron, bevel=1.0, shadow=0.25); cv.put(Bx(rx - 1.6, 47, rx + 1.6, 52, 0.3), iron, bevel=0.8, shadow=0.2)   # iron rings on staples
    cv.put(Pl([(178, 70), (178, 58), (190, 58), (190, 70)]), wood(0.7), bevel=1.0, shadow=0.3)                                              # the end block
    cv.put(Pl([(-18, 70), (-18, 62), (30, 68), (30, 70)]), wood(1.15), bevel=0.9, shadow=0.3)                                               # the quoin wedge under the breech
    cv.put(M.ring_mask(cv, X(188), 50, 1.6, 2.7), iron, bevel=1.0, shadow=0.25); M.bolt(cv, X(188), 47, 0.7)                                # a ring bolt
    M.weather(cv, (), 0.4); return cv.image()
def main():
    ix = json.load(open(os.path.join(R0, 'res/art/index.json'))); A = ix['CANNON_ART']
    beads = []
    for k in range(11): c0 = 0.915 + k * 0.0075; beads += [(c0, 0.93), (c0 + 0.002, 0.985), (c0 + 0.0055, 0.985), (c0 + 0.0075, 0.93)]
    P = B.build([(0.0, 0.0)] + [(0.035 * (1 - math.cos(a)), 0.60 * math.sin(a)) for a in np.linspace(0.08, math.pi / 2, 8)] +                   # a rounded breech, then the bell shape of a sea mortar
        [(0.04, 0.60), (0.045, 0.68), (0.06, 0.68), (0.066, 0.62), (0.074, 0.62), (0.079, 0.70), (0.09, 0.70), (0.096, 0.64),                      # base ring with a cyma moulding
         (0.15, 0.68), (0.156, 0.78), (0.17, 0.78), (0.176, 0.72),                                                                               # first reinforce ring
         (0.20, 0.73), (0.205, 0.81), (0.214, 0.81), (0.219, 0.77), (0.265, 0.77), (0.27, 0.81), (0.279, 0.81), (0.284, 0.74),                    # the trunnion band between its collars
         (0.42, 0.76), (0.426, 0.82), (0.44, 0.82), (0.446, 0.76),                                                                               # second reinforce ring
         (0.60, 0.79), (0.70, 0.845), (0.80, 0.905), (0.835, 0.93), (0.85, 1.0), (0.865, 1.0), (0.871, 0.92), (0.905, 0.92)] + beads +
        [(0.995, 0.93), (0.998, 1.0), (1.0, 0.98)])
    im = B.gun('bomb_vessel', W, H, CY, HF, PU, P, False, 61, 0.0, 0.30, False, (126, 88, 48), 0.10, patina=(62, 104, 84), speccol=(225, 180, 110), spec_k=0.5)
    bd = bed(); bd.save(os.path.join(R0, 'res/art/CANNON_ART_bomb_vessel_c.png'), optimize=True)
    A['bomb_vessel'] = dict(w=W, h=H, px=PU, py=CY, mx=W - 1, my=CY, bot=CY + HF, file='CANNON_ART_bomb_vessel.png')
    A['bomb_vessel_c'] = dict(w=W + OX, h=96, px=PU + OX, py=PY_BED, mx=W - 1 + OX, my=PY_BED, bot=93, file='CANNON_ART_bomb_vessel_c.png')
    A['gun_bomb_vessel'] = dict(w=W, h=H, pu=PU, cy=CY, th=2 * HF, px=0, py=0, mx=1, my=0, bot=0, file='CANNON_ART_bomb_vessel.png')
    json.dump(ix, open(os.path.join(R0, 'res/art/index.json'), 'w'), indent=1)
    sheet = Image.new('RGBA', (1200 * 2 // 1, 700), (150, 160, 170, 255))
    for k, ang in enumerate((45, 70)):                                                                                                      # a preview at two elevations: barrel turned about the trunnion, bed in front
        lay = Image.new('RGBA', (W * S * 2, W * S * 2), (0, 0, 0, 0)); ox, oy = W * S // 2 - int(PU * S) + W * S // 2, W * S - int(CY * S)
        lay.alpha_composite(im, (W * S // 2 + W * S // 2 - int(PU * S) + int(PU * S) - int(PU * S) + 0, oy)) if False else None
        c = Image.new('RGBA', (W * S * 2, W * S * 2), (0, 0, 0, 0)); c.alpha_composite(im, (W * S - int(PU * S), W * S - int(CY * S)))
        c = c.rotate(ang, center=(W * S, W * S), resample=Image.BICUBIC); c.alpha_composite(bd, (W * S - int((PU + OX) * S), W * S - int(PY_BED * S)))
        c = c.crop((W * S - 900, W * S - 1100, W * S + 1400, W * S + 650)).resize((600, 456), Image.LANCZOS); sheet.alpha_composite(c, (k * 600, 0))
    sheet.convert('RGB').save('/tmp/fv/bomb_vessel.png')
if __name__ == '__main__': main()
