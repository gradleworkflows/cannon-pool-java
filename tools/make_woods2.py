#!/usr/bin/env python3
"""The hull plank textures (res/art/WOODS_<n>.jpg, index.json "WOODS") at 512 px, made from the real wood and gold maps in res/textures.
37 tiles: 11 woods x 3 plank layouts (0 random cuts, 1 evenly cut, 2 continuing) + gold x 4 layouts (the 4th a plankless sheet). Colours are matched to each entry's old average colour.
python3 -I tools/make_woods2.py [sheet.png]"""
import os, sys, json
import numpy as np
from PIL import Image
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); T = os.path.join(R, 'res/textures'); ART = os.path.join(R, 'res/art')
S = 512; ROWS = 8     # the picture files are 512 px; the index keeps the old 256 as the size the game maps them by, so they just come out sharper
SRC = ['wood/weathered_1', 'wood/oak_1', 'wood/oak_2', 'wood/pine_1', 'wood/pine_3', 'wood/weathered_3', 'wood/walnut_1', 'wood/oak_1', 'wood/weathered_2', 'wood/mahogany_2', 'wood/pine_2']
SEAM = [0.5, 0.95, 0.6, 0.5, 0.6, 0.6, 0.6, 0.6, 0.5, 0.6, 0.6]            # how dark the seams between planks are (teak decking is caulked black)
GOLD = ['metal/gold_2', 'metal/gold_3']      # gold_1 is a flat yellow: too plain for planks
def load(rel, size=S):
    a = np.asarray(Image.open(os.path.join(T, rel + '.jpg')).convert('RGB').resize((size, size), Image.LANCZOS), np.float32)
    l = a.mean(axis=2)
    if np.abs(np.diff(l, axis=1)).mean() > np.abs(np.diff(l, axis=0)).mean(): a = np.rot90(a)         # grain along x
    return np.ascontiguousarray(a)
def tile(src, lay, rng, seam, w=S, h=S):
    m = load(src, S); ph = h // ROWS; out = np.zeros((h, w, 3), np.float32); xs = np.arange(w)
    for r in range(ROWS):
        y0 = int(rng.integers(0, S)); strip = np.take(m, (np.arange(ph) + y0) % S, axis=0)
        if lay == 0: j = np.sort(rng.integers(0, w, int(rng.integers(1, 4))))                           # random cuts
        elif lay == 1: j = np.array([(r * 0.37 * w + w * 0.2) % w, (r * 0.37 * w + w * 0.7) % w]); j = np.sort(j.astype(int))   # evenly cut: the joints step across the rows
        else: j = np.array([int((r * 0.61 * w) % w)])                                                   # continuing: long planks, one joint a row
        seg = (np.searchsorted(j, xs, 'right') - 1) % len(j); roll = rng.integers(0, S, len(j)); bri = 0.84 + 0.30 * rng.random(len(j))
        cols = (xs + roll[seg]) % S; row = strip[:, cols] * bri[seg][None, :, None]
        if rng.random() < 0.5: row = row[::-1]
        for jx in j:                                                                                    # the butt joint: a dark line with a lit edge
            for dx, f in ((-1, 0.45 + 0.4 * seam), (0, 0.22 * (1 - seam) + 0.18), (1, 1.15)): row[:, (jx + dx) % w] *= f if dx != 0 else f
        row[:3] *= 1.14; row[3:5] *= 1.04; row[-2:] *= 0.30 + 0.5 * (1 - seam); row[-4:-2] *= 0.7                 # the lit top edge and the dark seam under each plank
        out[r * ph:(r + 1) * ph] = row
    return out
def match(a, avg, k=0.95):
    mean = a.reshape(-1, 3).mean(0); return np.clip(a * ((np.array(avg, np.float32) / np.maximum(mean, 1)) ** k), 0, 255)
def gild(lay, rng, avg):
    """gold LEAF on planks, as on real ships: a thin worn layer of gilding over painted wood, so the grain and plank seams still show, and the red bole or bare wood shows through where it is rubbed"""
    from scipy.ndimage import gaussian_filter
    wood = match(tile('wood/oak_1' if lay != 2 else 'wood/pine_2', 0 if lay == 3 else lay, rng, 0.6), (128, 66, 34), 0.95)         # the red-brown bole under the leaf
    if lay == 3: wood = match(np.roll(load('wood/oak_2'), (int(rng.integers(0, S)), int(rng.integers(0, S))), (0, 1)), (128, 66, 34), 0.95)
    g = np.roll(load(GOLD[lay % 2]), (int(rng.integers(0, S)), int(rng.integers(0, S))), (0, 1)); g = match(g, avg, 0.9)
    wl = wood.mean(axis=2); det = np.clip(wl / max(1.0, wl.mean()), 0.5, 1.6)
    n = gaussian_filter(rng.random((S, S)).astype(np.float32), (S / 160, S / 70), mode='wrap'); n = (n - n.mean()) / max(1e-6, n.std())
    y = np.arange(S)[:, None] % (S // ROWS); edge = np.minimum(y, S // ROWS - y) / (S // ROWS) * 2                                   # 0 at a plank's edge, 1 in the middle
    worn = np.clip((n - 1.45) * 2.5, 0, 1) + 0.5 * np.clip(1 - edge * 6, 0, 1) * np.clip(n + 0.6, 0, 1)                           # rubbed through in small patches, and along the plank edges
    cover = np.clip(1 - worn, 0.0, 1)[..., None]
    leaf = g * (0.62 + 0.5 * det[..., None]) * (0.92 + 0.08 * np.clip(n, -1.5, 1.5)[..., None])                                                                                  # the grain shows faintly through the thin leaf
    return leaf * cover + wood * (1 - cover) * 0.9
def main():
    ix = json.load(open(os.path.join(ART, 'index.json'))); W = ix['WOODS']; sheet = []
    for n, rec in enumerate(W):
        rng = np.random.default_rng(5000 + n); avg = rec['avg']
        if n >= 33:
            lay = n - 33
            a = gild(lay, rng, avg)
        else:
            base = n % 11; lay = n // 11; w = S
            narrow = base == 5                                                                           # "Mauve barn" was a narrow tile: keep its proportions (256 x 512)
            a = match(tile(SRC[base], lay, rng, SEAM[base], 256 if narrow else S, S), avg)
        im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)); f = 'WOODS_%d.jpg' % n; im.save(os.path.join(ART, f), quality=88, optimize=True)
        rec['name'] = rec['name'].replace('Gold', 'Gilded (gold leaf)').replace('(plankless)', 'sheet') if rec['name'].startswith('Gold') else rec['name']; rec['w'], rec['h'] = (128, 256) if (n < 33 and n % 11 == 5) else (256, 256); rec['file'] = f      # w, h stay the LOGICAL size the game lays the picture out by (the files are twice as sharp); sheet.append(im)
    json.dump(ix, open(os.path.join(ART, 'index.json'), 'w'), indent=1)
    if len(sys.argv) > 1:
        Sh = Image.new('RGB', (8 * 130, 5 * 130))
        for i, im in enumerate(sheet): Sh.paste(im.resize((128, 128)), ((i % 8) * 130, (i // 8) * 130))
        Sh.save(sys.argv[1])
    print(len(W), 'tiles', sum(os.path.getsize(os.path.join(ART, 'WOODS_%d.jpg' % i)) for i in range(len(W))) // 1024, 'KB')
main()
