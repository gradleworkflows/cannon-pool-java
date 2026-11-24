"""Hand-built Paixhans carriages (tools/hand_carriage.py), drawn muzzle-right in metres from the photographs, written muzzle-left.
python3 tools/make_paixhans_hand.py ru"""
import sys, os, json, numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from hand_carriage import Layers
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'res', 'art')

def save(key, img, x0, y0, ground_y, W):
    img = img.transpose(Image.FLIP_LEFT_RIGHT); p = os.path.join(OUT, 'index.json'); idx = json.load(open(p)); e = idx['CANNON_ART'][key]
    img.save(os.path.join(OUT, e['file']), optimize=True)
    e.update(w=img.width, h=img.height, px=float(W - 1 - x0), py=float(y0), bot=float(ground_y)); e.pop('pol', None)
    json.dump(idx, open(p, 'w'), indent=1)

def russian():
    import math
    ppm = 106.6; x0, y0, W, H = 310, 46, 440, 270; L = Layers(ppm, x0, y0, W, H, seed=5); G = 2.05
    def inset(pts, d):
        cx = sum(p[0] for p in pts) / len(pts); cy = sum(p[1] for p in pts) / len(pts); n = len(pts); out = []
        for i in range(n):
            p0, p1, p2 = pts[i - 1], pts[i], pts[(i + 1) % n]; ax, ay = p1[0] - p0[0], p1[1] - p0[1]; bx, by = p2[0] - p1[0], p2[1] - p1[1]
            la, lb = math.hypot(ax, ay), math.hypot(bx, by); na = (ay / la, -ax / la); nb = (by / lb, -bx / lb)
            if (cx - p1[0]) * na[0] + (cy - p1[1]) * na[1] < 0: na = (-na[0], -na[1]); nb = (-nb[0], -nb[1])
            mx, my = na[0] + nb[0], na[1] + nb[1]; k = d / max(0.3, (mx * na[0] + my * na[1])); out.append((p1[0] + mx * k, p1[1] + my * k))
        return out
    cheek = [(0.50, -0.10), (0.02, -0.32), (-2.60, 1.22), (-2.60, 1.86), (0.56, 1.86)]
    L.poly(cheek, 'iron', 0, 12, 1.0, 11)                                     # the plate with a raised rim all round, a flat panel inside
    L.poly(inset(cheek, 0.075), 'iron', -3, 6, 0.93, 12)
    L.rivet_line((0.46, -0.04), (-0.02, -0.26), 0.11); L.rivet_line((-0.02, -0.26), (-2.55, 1.20), 0.14); L.rivet_line((-2.555, 1.26), (-2.555, 1.80), 0.12)
    L.rivet_line((0.51, 0.0), (0.51, 1.80), 0.13)
    # the base rail along the ground and the rear block / skid
    L.poly([(0.60, 1.80), (-2.62, 1.80), (-2.62, G), (0.60, G)], 'iron', 6, 7, 1.12, 13); L.rivet_line((0.55, 1.93), (-2.57, 1.93), 0.15)
    L.poly([(-2.62, 1.55), (-2.86, 1.62), (-2.86, G), (-2.62, G)], 'iron', 8, 6, 1.05, 14); L.rivets([(-2.74, 1.75), (-2.74, 1.93)], 0.03, 6)
    # a fitting box and cross bolts on the panel, a stay across the lower part
    L.poly([(-0.98, 0.42), (-0.70, 0.42), (-0.70, 0.70), (-0.98, 0.70)], 'iron', 4, 5, 1.1, 15); L.disc((-0.84, 0.56), 0.06, 'iron', 9, 5, 0.9, 16)
    L.poly([(-1.95, 1.05), (-1.35, 1.05), (-1.35, 1.18), (-1.95, 1.18)], 'iron', 4, 4, 1.08, 17); L.rivets([(-1.88, 1.115), (-1.42, 1.115)], 0.025, 5)
    L.poly([(0.0, 1.10), (0.42, 1.10), (0.42, 1.32), (0.0, 1.32)], 'iron', 4, 5, 1.1, 18); L.disc((0.21, 1.21), 0.055, 'iron', 9, 5, 0.9, 19)
    # front truck wheel, ahead of the plate: tyre, spokes, hub
    wc = (0.80, 1.65); R = G - wc[1]; L.ring(wc, R - 0.06, R, 'iron', 6, 8, 1.1, 20); L.disc(wc, R - 0.05, 'iron', 1, 6, 0.9, 21); L.spokes(wc, 0.05, R - 0.05, 8, 0.05, 12, 'iron', 4, 5, 1.0, 30); L.disc(wc, 0.10, 'iron', 8, 8, 1.1, 22)
    L.poly([(0.56, 1.58), (0.80, 1.60), (0.80, 1.70), (0.56, 1.72)], 'iron', 5, 4, 1.0, 23)   # the axle bracket
    # trunnion cap: a round plate with a rim and bolts
    L.disc((0, 0), 0.20, 'iron', 8, 9, 1.05, 40); L.ring((0, 0), 0.155, 0.20, 'iron', 11, 5, 1.15, 41)
    L.rivets([(0.178 * math.cos(math.radians(a)), 0.178 * math.sin(math.radians(a))) for a in range(0, 360, 60)], 0.016, 6)
    img = L.render(); ground = y0 + G * ppm; save('paix_ru_k', img, x0, y0, ground, W); print('ru ok', ground)
if __name__ == '__main__':
    for a in sys.argv[1:]: {'ru': russian}[a]()
