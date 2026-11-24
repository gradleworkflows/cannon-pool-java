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
    """the plate outline is the user's own sketch of the 1849 cheek carriage (traced in drawing px, 114 px per metre, notch centre = trunnion)"""
    import math
    ppm = 106.6; x0, y0, W, H = 270, 40, 412, 274; L = Layers(ppm, x0, y0, W, H, seed=5)
    T = lambda p: (-(p[0] - 137) / 114.0, (p[1] - 150) / 114.0)               # sketch px -> metres, muzzle to the right
    G = T((0, 390))[1]
    def inset(pts, d):
        n = len(pts); area = sum(pts[i][0] * pts[(i + 1) % n][1] - pts[(i + 1) % n][0] * pts[i][1] for i in range(n)); sg = 1 if area > 0 else -1; out = []
        for i in range(n):
            p0, p1, p2 = pts[i - 1], pts[i], pts[(i + 1) % n]; ax, ay = p1[0] - p0[0], p1[1] - p0[1]; bx, by = p2[0] - p1[0], p2[1] - p1[1]
            la, lb = math.hypot(ax, ay) or 1, math.hypot(bx, by) or 1; na = (-ay / la * sg, ax / la * sg); nb = (-by / lb * sg, bx / lb * sg)
            mx, my = na[0] + nb[0], na[1] + nb[1]; k = d / max(0.35, (mx * na[0] + my * na[1])); out.append((p1[0] + mx * k, p1[1] + my * k))
        return out
    raw = [(83, 128), (200, 151), (247, 255), (262, 277), (290, 290), (390, 297), (385, 385), (215, 368), (203, 360), (178, 336), (62, 336)]
    cheek = [T(p) for p in raw]
    L.poly(cheek, 'iron', 0, 12, 1.0, 11)                                         # the plate: a raised rim all round and a flat panel inside
    L.poly(inset(cheek, 0.07), 'iron', -3, 6, 0.93, 12)
    rv = inset(cheek, 0.035)
    for i in range(len(rv)):
        p, q = rv[i], rv[(i + 1) % len(rv)]
        if i == len(rv) - 1: continue                                            # the front edge hides behind the wheel
        L.rivet_line(p, q, 0.13, 0.017, 5.0)
    # a fitting box with a bolt, a stay and cross bolts on the panel
    L.poly([(-0.95, 0.52), (-0.67, 0.52), (-0.67, 0.80), (-0.95, 0.80)], 'iron', 4, 5, 1.1, 15); L.disc((-0.81, 0.66), 0.06, 'iron', 9, 5, 0.9, 16)
    L.poly([(-1.55, 1.30), (-0.95, 1.30), (-0.95, 1.43), (-1.55, 1.43)], 'iron', 4, 4, 1.08, 17); L.rivets([(-1.48, 1.365), (-1.02, 1.365)], 0.025, 5)
    L.rivets([(-0.25, 0.35), (-0.25, 0.85), (-0.25, 1.35)], 0.03, 6)
    # the front truck wheel sits on the plate's front-bottom corner: tyre, spokes, hub
    wc = T((75, 327)); R = 62 / 114.0
    L.disc(wc, R, 'iron', 4, 8, 1.0, 20); L.ring(wc, R - 0.07, R, 'iron', 8, 9, 1.12, 21); L.ring(wc, 0.10, R - 0.07, 'iron', 1, 4, 0.85, 22)
    L.spokes(wc, 0.08, R - 0.07, 8, 0.06, 12, 'iron', 5, 5, 1.0, 30); L.disc(wc, 0.11, 'iron', 9, 8, 1.1, 23); L.disc(wc, 0.04, 'iron', 13, 3, 0.8, 24)
    # trunnion cap: a round plate with a rim and bolts over the notch
    L.disc((0, 0), 0.19, 'iron', 8, 9, 1.05, 40); L.ring((0, 0), 0.15, 0.19, 'iron', 11, 5, 1.15, 41)
    L.rivets([(0.17 * math.cos(math.radians(a)), 0.17 * math.sin(math.radians(a))) for a in range(0, 360, 60)], 0.016, 6)
    img = L.render(); ground = y0 + G * ppm; save('paix_ru_k', img, x0, y0, ground, W); print('ru ok G=%.3f ph=%.1f' % (G, G * 28))
if __name__ == '__main__':
    for a in sys.argv[1:]: {'ru': russian}[a]()
