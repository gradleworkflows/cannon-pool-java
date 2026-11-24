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
def french():
    """the stepped masonry mount of the 22 cm canon-obusier (St. Gervais): outline from the user's sketch (px, 442 px per metre, circle = trunnion), surface from the photo"""
    import math
    ppm = 108.0; x0, y0, W, H = 178, 22, 244, 112; L = Layers(ppm, x0, y0, W, H, seed=8)
    T = lambda p: ((p[0] - 652) / 442.0, (p[1] - 363) / 442.0)
    G = T((0, 700))[1]
    L.poly([T(p) for p in [(-25, 656), (880, 656), (880, 700), (-25, 700)]], 'stone', 0, 4, 0.82, 61)                   # the flat slab it stands on
    blk = [(7, 555), (316, 555), (316, 450), (475, 450), (475, 366), (767, 366), (767, 448), (855, 448), (855, 660), (7, 660)]
    L.poly([T(p) for p in blk], 'stone', 3, 7, 1.0, 62)
    # hairline cracks, chips and the rust streak under the trunnion
    L.groove([T(p) for p in [(560, 366), (566, 410), (556, 452), (562, 500)]], 0.007, 2.5); L.groove([T(p) for p in [(120, 555), (126, 600), (118, 650)]], 0.007, 2.5)
    L.groove([T(p) for p in [(700, 448), (706, 520), (698, 590)]], 0.006, 2.0)
    L.streak(T((652, 380)), T((655, 470)), 0.045, (150, 88, 48), 0.55); L.streak(T((332, 452)), T((336, 540)), 0.03, (130, 80, 46), 0.4)
    # the trunnion end: an iron disc with a rim and a bolt
    L.disc((0, 0), 0.075, 'iron', 9, 6, 0.95, 70); L.ring((0, 0), 0.052, 0.075, 'iron', 12, 4, 1.15, 71); L.disc((0, 0), 0.016, 'iron', 14, 3, 0.8, 72)
    img = L.render(); ground = y0 + G * ppm; save('paix_fr_k', img, x0, y0, ground, W); print('fr ok G=%.3f ph=%.1f' % (G, G * 28))
def prussian():
    """the Prussian 25-pounder bomb cannon on its wheeled field carriage. Geometry from the user's sketch of the German 15 cm 'Kurze Kanone' photo (0.00393 m per sketch px, wheel R 0.70 m,
    trunnion 0.82 m above the axle): a big spoked wheel (behind the barrel), a long sloping wooden trail with an axle boss and an eye near the spade end, two iron trunnion struts, tie rods and the elevating nut (in front)"""
    import math
    ppm = 170.4; x0, y0, W, H = 385, 40, 500, 308; R = 0.70; A = (-0.16, 0.82); G = A[1] + R
    Lb = Layers(ppm, x0, y0, W, H, seed=11); Lf = Layers(ppm, x0, y0, W, H, seed=12)
    # ---- behind the barrel: the wheel (wooden felloe in a thin iron tyre, 12 spokes, a big hub)
    Lb.disc(A, R, 'iron', 2, 5, 0.9, 100); Lb.disc(A, R - 0.035, 'wood', 6, 6, 0.68, 101)
    Lb.ring(A, R - 0.22, R - 0.035, 'wood', 8, 6, 0.62, 102); Lb.ring(A, R - 0.235, R - 0.22, 'iron', 7, 3, 0.8, 103); Lb.ring(A, R - 0.035, R, 'iron', 10, 5, 1.1, 104)
    for q in range(12):
        a = math.radians(6 + 30 * q); c, sn = math.cos(a), math.sin(a)
        Lb.bar((A[0] + 0.12 * c, A[1] + 0.12 * sn), (A[0] + (R - 0.225) * c, A[1] + (R - 0.225) * sn), 0.06, 'wood', 7, 5, 0.66, 110 + q)
    Lb.disc(A, 0.16, 'wood', 10, 8, 0.6, 130); Lb.ring(A, 0.09, 0.16, 'iron', 13, 5, 1.0, 131); Lb.disc(A, 0.09, 'iron', 15, 8, 1.1, 132)
    Lb.rivets([(A[0] + (R - 0.125) * math.cos(math.radians(6 + 30 * q)), A[1] + (R - 0.125) * math.sin(math.radians(6 + 30 * q))) for q in range(12)], 0.013, 4)
    # ---- in front: the trail (a sloping plank box), its iron strips, the axle boss, the eye near the spade end
    T1, T2, R1, B2, B1 = (0.056, 0.584), (-2.145, 1.146), (-2.007, 1.39), (-1.75, 1.472), (0.048, 0.989)
    trail = [T1, T2, (-2.20, 1.19), R1, B2, B1]
    Lf.poly(trail, 'wood', 0, 9, 0.68, 140)
    def along(p, q, t): return (p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t)
    Lf.poly([T1, T2, along(T2, B2, 0.10), along(T1, B1, 0.10)], 'iron', 5, 4, 1.05, 141)                               # iron strap along the top edge
    Lf.poly([B1, B2, along(B2, T2, 0.10), along(B1, T1, 0.10)], 'iron', 5, 4, 1.0, 142)                                # and along the bottom edge
    Lf.poly([T1, B1, along(B1, T1, 0.12), along(T1, B1, 0.0)] , 'iron', 6, 4, 1.05, 143)
    for t in [i / 12.0 for i in range(1, 12)]:
        p = along(T1, T2, t); Lf.rivets([(p[0], p[1] + 0.03)], 0.014, 4)
        q = along(B1, B2, t); Lf.rivets([(q[0], q[1] - 0.03)], 0.014, 4)
    Lf.bar((-0.95, 0.90), (-0.94, 1.20), 0.05, 'iron', 7, 4, 1.0, 146); Lf.bar((-1.30, 1.00), (-1.29, 1.30), 0.05, 'iron', 7, 4, 1.0, 147)   # the straps round the trail
    Lf.ring((-1.74, 1.26), 0.035, 0.075, 'iron', 8, 5, 1.1, 148)                                                       # the eye
    Lf.ring(A, 0.08, 0.135, 'iron', 8, 6, 1.1, 149); Lf.disc(A, 0.08, 'iron', 12, 7, 0.95, 150); Lf.disc(A, 0.03, 'iron', 16, 3, 0.8, 151)     # the axle boss on the trail
    Lf.rivets([(A[0] + 0.105 * math.cos(math.radians(45 + 90 * q)), A[1] + 0.105 * math.sin(math.radians(45 + 90 * q))) for q in range(4)], 0.014, 5)
    # the trunnion struts (a flat iron bar down-back to the trail), two tie rods and the elevating nut on the rear rod
    Lf.bar((0.0, 0.02), (-0.70, 0.79), 0.10, 'iron', 9, 5, 1.0, 160); Lf.bar((-0.01, 0.0), (-0.66, 0.74), 0.035, 'iron', 14, 3, 1.25, 161)
    Lf.bar((-0.16, 0.10), (-0.18, 0.72), 0.032, 'iron', 8, 3, 1.0, 162); Lf.bar((0.065, 0.07), (0.07, 0.62), 0.032, 'iron', 8, 3, 1.0, 163)
    Lf.poly([(-0.26, 0.38), (-0.07, 0.38), (-0.07, 0.41), (-0.26, 0.41)], 'iron', 11, 3, 1.1, 164); Lf.poly([(-0.26, 0.44), (-0.07, 0.44), (-0.07, 0.47), (-0.26, 0.47)], 'iron', 11, 3, 1.1, 165)
    Lf.disc((0, 0), 0.155, 'iron', 12, 9, 1.05, 170); Lf.ring((0, 0), 0.115, 0.155, 'iron', 16, 5, 1.15, 171); Lf.disc((0, 0), 0.05, 'iron', 18, 4, 0.9, 172)
    Lf.rivets([(0.135 * math.cos(math.radians(a)), 0.135 * math.sin(math.radians(a))) for a in range(0, 360, 60)], 0.013, 5)
    # the elevating screw: from a swivel block under the back of the barrel down to a nut on the trail, a thread along it and a hand-wheel
    Lf.poly([(-1.11, 0.17), (-1.00, 0.17), (-1.00, 0.27), (-1.11, 0.27)], 'iron', 10, 4, 1.05, 180)
    Lf.bar((-1.055, 0.26), (-1.05, 0.82), 0.038, 'iron', 8, 4, 1.0, 181)
    for k in range(10): Lf.groove([(-1.075, 0.33 + 0.036 * k), (-1.035, 0.35 + 0.036 * k)], 0.008, 2.0)
    Lf.poly([(-1.17, 0.64), (-0.93, 0.64), (-0.93, 0.69), (-1.17, 0.69)], 'iron', 12, 4, 1.1, 182); Lf.disc((-1.17, 0.665), 0.03, 'iron', 14, 4, 1.0, 183); Lf.disc((-0.93, 0.665), 0.03, 'iron', 14, 4, 1.0, 184)
    Lf.poly([(-1.10, 0.78), (-1.00, 0.78), (-0.98, 0.90), (-1.12, 0.90)], 'iron', 10, 5, 1.0, 185); Lf.rivets([(-1.06, 0.84)], 0.014, 5)
    ground = y0 + G * ppm
    save('paix_prus_b', Lb.render(), x0, y0, ground, W); save('paix_prus_k', Lf.render(), x0, y0, ground, W); print('prus ok G=%.3f ph=%.1f' % (G, G * 28))
if __name__ == '__main__':
    for a in sys.argv[1:]: {'ru': russian, 'fr': french, 'prus': prussian}[a]()
