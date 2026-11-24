"""A polish pass over the finished gun art (res/art/CANNON_ART_*.png): the sprites come out of the generators clean but a little flat, like drawings. This adds what a photograph of old iron has:
 - a top-lit sheen on barrels (a soft highlight band along the upper third, a darker belly), so a cylinder reads as round metal;
 - micro-contrast ('clarity') and a light from the upper left on every edge, grooves and bolts, from the picture's own brightness read as height;
 - grime and rust bloom in the low places, speckle, and bare bright metal on the worn edges;
 - near-black iron lifted to gun-metal (the generators' black is almost 0), wood given a darker oiled grain.
The result of each file is marked in index.json ('pol': 1) so a second run leaves it alone; regenerate a gun with its tool and run this again to polish it.
python3 tools/polish_art.py [--force] [key ...]    (no key: every gun listed in KINDS)"""
import numpy as np, json, os, sys
from PIL import Image
from scipy.ndimage import gaussian_filter, sobel, distance_transform_edt
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
# art key -> (kind, strength).  kind: 'barrel' (a cylinder, muzzle either way), 'iron' (carriage metal), 'mixed' (iron and wood: carriages and wheels)
KINDS = {}
for k in ('dahlgren32', 'dahlgren8', 'dahlgren8r', 'dahlgren11', 'dahlgren_r20', 'dahlgren_r30', 'dahlgren_r50', 'dahlgren_r80', 'dahlgren_r150', 'dahlgren_r12in', 'dahlgren20', 'dahlgren10l', 'dahlgren10', 'dahlgren9', 'dahlgren13', 'dahlgren15', 'dahlgren15l', 'paix_prus', 'paix_fr', 'paix_ru'):
    KINDS[k] = ('barrel', 1.0)
for k in ('dahlgren32_k', 'dahlgren8_k', 'dahlgren8r_k', 'dahlgren11_k', 'dahlgren_r20_k', 'dahlgren_r30_k', 'dahlgren_r50_k', 'dahlgren_r80_k', 'dahlgren_r150_k', 'dahlgren_r12in_k', 'dahlgren20_k', 'dahlgren10_k', 'paix_ru_k', 'dahlgren11_s', 'dahlgren8_s', 'dahlgren8r_s', 'dahlgren_r50_s', 'dahlgren_r80_s', 'dahlgren_r150_s', 'dahlgren_r20_s', 'dahlgren_r30_s'):
    KINDS[k] = ('iron', 1.0)
for k in ('paix_prus_b', 'paix_prus_k', 'paix_fr_k'): KINDS[k] = ('mixed', 1.0)
for k in ('dahlgren_h12', 'dahlgren_h12l', 'dahlgren_h12s', 'dahlgren_h24', 'dahlgren_h12r'): KINDS[k] = ('barrel', 0.6)
def noise(h, w, sy, sx, rng):
    n = rng.random((h // sy + 2, w // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((w, h), Image.BICUBIC))

def polish(im, kind, strength=1.0, seed=1):
    rng = np.random.default_rng(seed); a = np.asarray(im.convert('RGBA')).astype(np.float32); h, w = a.shape[:2]; A = a[..., 3] / 255.0; op = A > 0.5
    if op.sum() < 50: return im
    rgb = a[..., :3].copy(); L = rgb @ np.array([0.30, 0.59, 0.11], np.float32); s = strength
    # near-black iron up to gun-metal
    mean = L[op].mean(); lift = np.clip((110.0 - mean) / 110.0, 0, 1) * s
    rgb = 255.0 * (rgb / 255.0) ** (1.0 - 0.30 * lift) + 14.0 * lift
    L = rgb @ np.array([0.30, 0.59, 0.11], np.float32); Lm = np.where(op, L, L[op].mean()); Ls = gaussian_filter(Lm, 1.1)
    # the picture's brightness as height, lit from the upper left
    gy, gx = sobel(Ls, axis=0) / 8.0, sobel(Ls, axis=1) / 8.0; rel = (-gx * 0.55 - gy * 0.85) * 5.0 * s
    clarity = (Lm - gaussian_filter(Lm, 4.0)) * 0.9 * s
    add = np.clip(rel, -18, 18) + np.clip(clarity, -24, 24)
    if kind == 'barrel':                                                                             # a cylinder: highlight band on the upper third, shade the belly
        top = np.full(w, -1.0); bot = np.full(w, -1.0)
        for x in range(w):
            col = np.nonzero(op[:, x])[0]
            if len(col): top[x], bot[x] = col[0], col[-1]
        yy = np.arange(h)[:, None]; ext = np.maximum(bot - top, 1.0)[None, :]; t = (yy - top[None, :]) / ext; ok = (top >= 0)[None, :] & op
        band = np.exp(-((t - 0.22) / 0.10) ** 2) * 62.0 + np.exp(-((t - 0.34) / 0.30) ** 2) * 16.0; belly = np.clip((t - 0.70) / 0.30, 0, 1) ** 1.3 * -26.0
        stripe = (noise(h, w, 3, 90, rng) - 0.5) * 2.0                                              # the sheen breaks up along the barrel: the casting is not perfect
        bf = 0.30 + 0.70 * np.clip((140.0 - mean) / 140.0, 0, 1); add += np.where(ok, (band * bf * (0.75 + 0.4 * stripe) + belly * (0.5 + 0.5 * bf)) * s, 0)
    # grime and rust in the low places, speckle, bare metal on the worn edges
    ed = distance_transform_edt(op); edge = np.clip(1.0 - ed / 2.2, 0, 1) * op
    patch = noise(h, w, 24, 30, rng) * 0.55 + noise(h, w, 7, 9, rng) * 0.45; low = np.clip(-(Ls - gaussian_filter(Ls, 6.0)) / 14.0, 0, 1)
    rust = np.clip((patch - 0.62) * 4.0, 0, 1) * (0.25 + 0.75 * low) * (0.35 if kind == 'mixed' else 1.0) * s
    spk = (rng.random((h, w)) > 0.985).astype(np.float32) * (rng.random((h, w)) - 0.3) * 18.0 * s
    tint = (noise(h, w, 30, 45, rng) - 0.5) * 2.0; rgb = rgb + add[..., None] + spk[..., None] + np.stack([tint * 9.0, tint * 2.0, -tint * 7.0], -1) * s
    rgb = rgb * (1 - 0.30 * rust[..., None]) + np.array([112, 70, 44], np.float32) * 0.30 * rust[..., None]
    rgb = rgb + (np.array([150, 150, 156], np.float32) - rgb) * (edge[..., None] * 0.10 * s)
    orig = np.asarray(im.convert('RGBA')).astype(np.float32)[..., :3]; a[..., :3] = np.where(A[..., None] > 0.02, np.clip(rgb, 0, 255), orig); return Image.fromarray(a.astype(np.uint8), 'RGBA')

def run(keys, force=False):
    p = os.path.join(OUT, 'index.json'); idx = json.load(open(p)); n = 0
    for k in keys:
        e = idx['CANNON_ART'].get(k)
        if not e or k not in KINDS: continue
        if e.get('pol') and not force: continue
        f = os.path.join(OUT, e['file']); im = Image.open(f).convert('RGBA'); kind, s = KINDS[k]; polish(im, kind, s, seed=abs(hash(k)) % 1000).save(f, optimize=True); e['pol'] = 1; n += 1; print('polished', k, kind)
    json.dump(idx, open(p, 'w'), indent=1); return n

if __name__ == '__main__':
    force = '--force' in sys.argv; ks = [a for a in sys.argv[1:] if not a.startswith('--')] or list(KINDS)
    run(ks, force)
