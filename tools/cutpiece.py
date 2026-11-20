"""cutpiece.py - paints a plank texture in the carriage's own palette (grain along the length, dark edges, light bevel) so the game can cut it at any angles
at runtime (GfxShip.cutPiece maps it onto an arbitrary quad). Run from the repo root:  python3 tools/cutpiece.py  ->  res/art/CANNON_ART_quoin.png (+ the index.json entry)"""
import random, json
from PIL import Image
random.seed(7); W, H = 160, 36
im = Image.new('RGBA', (W, H)); px = im.load()
base = (112, 78, 48); dark = (44, 27, 16); lite = (150, 108, 66)
streak = [random.uniform(-14, 14) for _ in range(H)]
for y in range(H):
    for x in range(W):
        k = streak[y] + random.uniform(-5, 5)
        wob = 7 * __import__('math').sin(x * 0.045 + y * 0.9) + 4 * __import__('math').sin(x * 0.13 + y * 0.35)
        c = [max(0, min(255, int(base[i] + k + wob * (1 if i == 0 else 0.7 if i == 1 else 0.45)))) for i in range(3)]
        if y < 3: c = [int(dark[i] + (base[i] - dark[i]) * y / 3 * 0.6) for i in range(3)]               # dark edge
        elif y == 3: c = list(lite)                                                                      # light bevel just inside
        elif y >= H - 3: c = [int(dark[i] + (base[i] - dark[i]) * (H - 1 - y) / 3 * 0.6) for i in range(3)]
        elif y == H - 4: c = [int(base[i] * 0.78) for i in range(3)]
        px[x, y] = (c[0], c[1], c[2], 255)
for sx in (56, 120):                                                                                      # a couple of dark seams and knots across the grain
    for y in range(4, H - 4): px[sx + (y % 2), y] = (70, 44, 26, 255)
for _ in range(6):
    gx, gy = random.randint(10, W - 10), random.randint(8, H - 8)
    for dx in range(-5, 6): px[gx + dx, gy] = (66, 40, 24, 255)
im.save('res/art/CANNON_ART_quoin.png')
ix = json.load(open('res/art/index.json')); ix['CANNON_ART']['quoin'] = {"w": W, "h": H, "px": 0, "py": 0, "mx": 1, "my": 0, "bot": H, "file": "CANNON_ART_quoin.png"}
json.dump(ix, open('res/art/index.json', 'w'), indent=1); print('ok')
