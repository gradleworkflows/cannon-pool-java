"""Removes the leftover white that the background cut left in the part pictures (a white sliver between the bandana tail and the neck of three crew heads, and a few bright edge pixels on arms, torsos and a thigh).
Near-white pixels that form a small blob are cleared (and one pixel around them, so no white fringe stays). Run: python3 fix_white.py [--dry]"""
from PIL import Image
import numpy as np, glob, sys
from scipy import ndimage as ndi
DRY = '--dry' in sys.argv
def fix(path, maxsize=80):
    im = Image.open(path).convert('RGBA'); a = np.array(im).astype(int); m = a[..., 3] > 40
    mn = a[..., :3].min(2); mx = a[..., :3].max(2); w = m & (mn > 200) & ((mx - mn) < 36)
    lab, n = ndi.label(w, structure=np.ones((3, 3))); hit = np.zeros_like(w); found = []
    for i in range(1, n + 1):
        c = lab == i; s = int(c.sum())
        near = (ndi.binary_dilation(c, iterations=3) & ~m).any()      # touches the outside: a leftover fringe
        if s <= maxsize and (s >= 8 or near): hit |= c; found.append(s)
    if not hit.any(): return found
    kill = ndi.binary_dilation(hit, iterations=1) & m
    # colour the fringe from the nearest kept pixel so nothing white bleeds back in when the picture is smoothed
    keep = m & ~kill; idx = ndi.distance_transform_edt(~keep, return_distances=False, return_indices=True)
    out = np.array(im); out[..., 3] = np.where(kill, 0, out[..., 3]); out[..., :3] = np.where(kill[..., None], out[..., :3][idx[0], idx[1]], out[..., :3])
    if not DRY: Image.fromarray(out.astype('uint8')).save(path)
    return found
for p in ['parts/%s.png' % n for n in ['head', 'torso', 'arm', 'thigh_a', 'thigh_b', 'boot_a', 'boot_b']] + sorted(glob.glob('chars/*/[!p]*.png')):
    if '.pre' in p or '.orig' in p: continue
    f = fix(p)
    if f: print(p, f)
