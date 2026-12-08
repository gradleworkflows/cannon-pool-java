#!/usr/bin/env python3
"""Sperm whale drawn like in a pixel editor: hand-placed outline polygons, then shading and detail passes, pixel by pixel.
Drawn facing left (like the reference drawing) and mirrored on output. Canvas 96x40."""
import sys, random
import numpy as np
from PIL import Image, ImageDraw
W, H = 104, 40
PAL = dict(base=(92, 90, 100), lite=(124, 122, 134), hi=(152, 150, 160), dark=(62, 60, 72), deep=(40, 38, 50), jaw=(150, 142, 142), jawd=(110, 102, 106), tooth=(238, 232, 214), eye=(14, 12, 18), crev=(46, 44, 56))
def mask_poly(pts):
    im = Image.new('L', (W, H), 0); ImageDraw.Draw(im).polygon(pts, fill=255); return np.asarray(im) > 127
def build():
    # ---- outline of the body (facing left), drawn point by point
    body = [(3, 14), (4, 12), (7, 10), (12, 9), (20, 9), (30, 10), (40, 11), (50, 12), (60, 14), (68, 15), (76, 16), (84, 17), (89, 17.5), (89, 19.5), (84, 20.5), (76, 21.5), (66, 23), (56, 24.5), (46, 26), (36, 27), (26, 27.5), (14, 27.5), (6, 27), (3, 25), (2, 20)]
    hump = [(64, 15), (66, 12.5), (69, 11.5), (72, 12.5), (74, 15.5)]
    flukes = [(87, 17), (89.5, 14), (92, 10.5), (95.5, 7.5), (95, 12.5), (90.6, 17.2), (94, 21.5), (95.5, 26), (91, 24), (87, 20.5)]
    flip = [(29, 26), (35, 26), (39, 29), (39, 33.5), (36, 34.5), (32, 31.5)]
    jaw = [(3, 26), (27, 27.5), (28, 29.5), (6, 30), (3, 28.5)]
    m_body = mask_poly(body) | mask_poly(hump) | mask_poly(flukes)
    m_flip = mask_poly(flip); m_jaw = mask_poly(jaw)
    return m_body, m_flip, m_jaw
def shade(m):
    """each pixel's depth below the top edge / above the bottom edge decides the tone: light from above, like painting with three brush sizes"""
    out = np.zeros((H, W), np.int8)       # 0 none, 1 base, 2 lite, 3 hi, 4 dark, 5 deep
    for x in range(W):
        ys = np.nonzero(m[:, x])[0]
        if not len(ys): continue
        top, bot = ys.min(), ys.max(); h = bot - top + 1
        for y in ys:
            dt, db = y - top, bot - y
            if dt == 0: t = 3 if h > 6 else 2
            elif dt <= max(1, h // 8): t = 2
            elif db == 0: t = 5
            elif db <= max(1, h // 6): t = 4
            else: t = 1
            out[y, x] = t
    return out
def render(scale=1, mirror=True):
    mb, mf, mj = build(); rnd = random.Random(7)
    s = shade(mb); img = np.zeros((H, W, 4), np.uint8); cols = [None, PAL['base'], PAL['lite'], PAL['hi'], PAL['dark'], PAL['deep']]
    for y in range(H):
        for x in range(W):
            if s[y, x]: img[y, x] = cols[s[y, x]] + (255,)
    # ---- cobblestone skin: rounded plates, a dark crevice around each, light top-left of each plate (hand-stamped over the rear two thirds)
    def plate(cx, cy, rx, ry):
        for y in range(int(cy - ry - 1), int(cy + ry + 2)):
            for x in range(int(cx - rx - 1), int(cx + rx + 2)):
                if not (0 <= x < W and 0 <= y < H) or not mb[y, x] or img[y, x, 3] == 0: continue
                d = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
                if d > 1.0: continue
                if d > 0.8: img[y, x, :3] = PAL['crev']
                elif (x - cx) / rx + (y - cy) / ry < -0.35: img[y, x, :3] = [min(255, v + 22) for v in img[y, x, :3]]
                elif (x - cx) / rx + (y - cy) / ry > 0.7: img[y, x, :3] = [max(0, v - 12) for v in img[y, x, :3]]
    for row in range(8):
        for k in range(18):
            cx = 28 + k * 4.4 + (row % 2) * 2.2 + rnd.uniform(-0.5, 0.5); cy = 12 + row * 2.4 + rnd.uniform(-0.3, 0.3) + (cx - 30) * 0.09
            if cx > 87 or cx < 30 or cy > 26: continue
            ys = np.nonzero(mb[:, int(cx)])[0]
            if not len(ys) or cy < ys.min() + 1 or cy > ys.max() - 2: continue
            fade = 1.0 if cx > 38 else (cx - 30) / 8.0
            if rnd.random() < fade: plate(cx, cy, rnd.uniform(1.9, 2.2), rnd.uniform(1.4, 1.6))
    # ---- lower jaw, flipper, teeth, eye, mouth, blowhole, belly light
    for y in range(H):
        for x in range(W):
            if mj[y, x] and not mb[y, x]: img[y, x] = (PAL['jaw'] if y < 29 else PAL['jawd']) + (255,)
            if mf[y, x]: img[y, x] = (PAL['lite'] if (x - y) % 7 == 0 else PAL['base'] if y < 31 else PAL['dark']) + (255,)
    for x in range(5, 27): img[27, x] = PAL['deep'] + (255,)                                       # mouth line
    for x in range(6, 26, 2): img[28, x] = PAL['tooth'] + (255,)                                  # teeth poking up
    img[22, 26] = PAL['eye'] + (255,); img[21, 26] = PAL['hi'] + (255,)                           # eye + glint
    for x in range(6, 9): img[10, x] = PAL['deep'] + (255,)                                        # blowhole
    # ---- little dark fringe under the crevices of the wrinkle rows and the notch between the flukes
    im = Image.fromarray(img, 'RGBA')
    if mirror: im = im.transpose(Image.FLIP_LEFT_RIGHT)
    if scale > 1: im = im.resize((W * scale, H * scale), Image.NEAREST)
    return im
if __name__ == '__main__':
    out = sys.argv[1] if len(sys.argv) > 1 else '/tmp/px'
    im = render(1); im.save(f'{out}/sperm_px.png')
    bg = Image.new('RGBA', (W * 8, H * 8), (150, 190, 215, 255)); bg.alpha_composite(render(8)); bg.convert('RGB').save(f'{out}/sperm_px_x8.jpg', quality=88)
