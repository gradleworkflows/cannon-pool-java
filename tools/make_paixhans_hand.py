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
    ppm = 106.6; x0, y0, W, H = 300, 46, 430, 272; L = Layers(ppm, x0, y0, W, H, seed=5)
    A, B, C, D, F = (0.57, -0.20), (0.05, -0.30), (-2.55, 1.60), (-2.62, 2.02), (0.55, 1.10)
    # the cheek plate (wrought iron), tall at the trunnion and tapering to the rear skid
    L.poly([A, B, C, D, (-2.30, 2.04), F], 'iron', 0, 13, 1.0, 11)
    # flanges: a strip along the top edge and the rear edge, a lower one along the bottom
    L.poly([(0.57, -0.20), (0.05, -0.30), (-2.55, 1.60), (-2.55, 1.50), (-2.50, 1.46), (0.02, -0.22), (0.50, -0.12)], 'iron', 5, 7, 1.12, 12)
    L.poly([(0.55, 1.10), (-2.30, 2.04), (-2.62, 2.02), (-2.55, 1.90), (0.50, 1.00)], 'iron', 5, 7, 1.10, 13)
    L.rivet_line((0.50, -0.16), (-2.45, 1.52), 0.13); L.rivet_line((0.46, 1.04), (-2.50, 1.96), 0.14)
    # front truck wheel: tyre, spokes, hub
    wc = (0.62, 1.55); L.ring(wc, 0.40, 0.45, 'iron', 6, 8, 1.1, 20); L.disc(wc, 0.40, 'iron', 1, 6, 0.9, 21); L.spokes(wc, 0.05, 0.40, 8, 0.045, 10, 'iron', 4, 5, 1.0, 30); L.disc(wc, 0.09, 'iron', 8, 8, 1.1, 22)
    # trunnion cap: a round plate with a rim and bolts
    L.disc((0, 0), 0.19, 'iron', 6, 9, 1.05, 40); L.ring((0, 0), 0.15, 0.19, 'iron', 9, 5, 1.15, 41)
    import math
    L.rivets([(0.165 * math.cos(math.radians(a)), 0.165 * math.sin(math.radians(a))) for a in range(0, 360, 60)], 0.016, 6)
    # cross bolts through the cheek and a rear skid lug
    L.rivets([(-0.9, 0.55), (-0.9, 0.80), (-1.6, 1.02), (-1.6, 1.26)], 0.03, 6)
    L.poly([(-2.62, 2.02), (-2.40, 2.04), (-2.38, 2.08), (-2.66, 2.08)], 'iron', 6, 4, 0.9, 50)
    img = L.render(); ground = y0 + 2.08 * ppm; save('paix_ru_k', img, x0, y0, ground, W); img.save('/tmp/ru_k_prev.png'); print('ru ok', ground)
if __name__ == '__main__':
    for a in sys.argv[1:]: {'ru': russian}[a]()
