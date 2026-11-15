"""Removes the head that was left in the torso pictures: the cut had kept 7 px above the neck's narrowest row, and those rows still held the jaw, beard and hair, which showed under the real head when it turned.
Rows well above the valley go; the last 3 rows keep only the neck's own width. Run: python3 fix_neck.py   (edits parts/torso.png and chars/*/torso.png in place; the head picture reaches 9 px below the valley, so nothing opens up)"""
from PIL import Image
import numpy as np, glob
def fix(path, keep=3, pad=1):
    im = Image.open(path).convert('RGBA'); a = np.array(im); al = a[..., 3] > 40; w = al.sum(1)
    v = min(range(0, 14), key=lambda r: w[r] if w[r] > 0 else 999)
    # the valley is the narrowest row of the first 14 that is below the wide head rows (first narrow plateau start)
    wide = [r for r in range(v) if w[r] > w[v] + 4]
    xs = np.where(al[v])[0]; lo, hi = xs.min() - pad, xs.max() + pad
    for r in range(0, v):
        if r < v - keep: a[r, :, 3] = 0
        else: a[r, :lo, 3] = 0; a[r, hi + 1:, 3] = 0
    Image.fromarray(a).save(path); return v, int(lo), int(hi), len(wide)
for p in ['parts/torso.png'] + sorted(glob.glob('chars/*/torso.png')): print(p, fix(p))
