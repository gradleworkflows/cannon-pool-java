# lightflat: you draw a side view in FLAT colours (no shading, no texture); this inflates every colour region into a rounded volume
# (large regions become cylinders, small regions sit on top of the region around them), then lights it with gunforge.
# brown regions are treated as wood (matte + grain); everything else as iron. run from the repo root.
# usage: python3 tools/lightflat.py flat.png out.png [--rough 0.5] [--metal 0.85] [--rim 2.0]   (flat.png: transparent background; any multiple of 220x185)
import sys, numpy as np, scipy.ndimage as ndi
from PIL import Image
sys.path.insert(0, __file__.rsplit('/', 1)[0])
from gunforge import Forge

def run(src, out, rough=0.5, metal=0.85, cap=30.0, tex=None):
    wood = np.array(Image.open('res/art/WOODS_10.jpg').convert('L')).astype(float) / 128.0 if __import__('os').path.exists('res/art/WOODS_10.jpg') else None
    im = Image.open(src).convert('RGBA'); w, h = im.size
    SS = w // 220
    assert w == 220 * SS and h == 185 * SS, 'size must be a multiple of 220x185'
    a = np.array(im).astype(float)
    f = Forge(220, 185, SS)
    alpha = a[..., 3] > 127
    col = (a[..., :3] // 12).astype(int)                 # near-equal colours count as one region
    key = col[..., 0] * 400 + col[..., 1] * 20 + col[..., 2]
    labels = np.zeros((h, w), int); n = 0
    for k in np.unique(key[alpha]):
        lab, c = ndi.label((key == k) & alpha)
        labels[lab > 0] = lab[lab > 0] + n; n += c
    regs = ndi.find_objects(labels)
    areas = [(labels == i + 1).sum() for i in range(n)]
    hgt = np.zeros((h, w)); Z0 = 14.0
    for i in np.argsort(areas)[::-1]:
        m = labels == i + 1
        if areas[i] < SS * SS * 0.5: continue
        dt = ndi.distance_transform_edt(m) / SS         # canvas px from the region's edge
        R = min(dt.max(), cap)
        R = max(R, 0.8)
        prof = np.sqrt(np.clip(1 - (1 - np.clip(dt, 0, R) / R) ** 2, 0, 1)) * R
        ring = ndi.binary_dilation(m, iterations=2 * SS) & ~m & (hgt > 0)
        base = np.median(hgt[ring]) if ring.any() else Z0
        hgt[m] = base + prof[m] * (1.0 if R > 3 else 0.6) + (1.5 if ring.any() and R < 6 else 0)
        c = np.array([a[..., 0][m].mean(), a[..., 1][m].mean(), a[..., 2][m].mean()]) / 255.0
        isw = (c[0] > c[1] > c[2]) and (c[0] - c[2]) > 0.10            # brown = wood: matte, grain texture, no metal shine
        if isw and wood is not None:
            yi = (f.Y * SS * 0.5).astype(int) % 256; xi = (f.X * SS * 0.5).astype(int) % 256
            g = wood[yi, xi][..., None]
            f.put(m, hgt, np.clip(c * (0.55 + 0.45 * g), 0, 1), rough=0.9, metal=0.0)
        else:
            f.put(m, hgt, c, rough=rough, metal=metal)
    f.shade(light=(-0.50, -0.55, 0.68), bloom_k=0.45, env_k=1.1)
    f.save(out, preview='/tmp/lightflat_preview.png')

if __name__ == '__main__':
    A = sys.argv; kw = {}
    for i, t in enumerate(A):
        if t in ('--rough', '--metal', '--cap'): kw[t[2:]] = float(A[i + 1])
    run(A[1], A[2], **kw)
