#!/usr/bin/env python3
"""Generic 'six levels of realism' renderer: one species = a spec (geometry layers, colours, face), same renderer as the cat.
Level 0 is 32 px wide with a tiny palette and hard edges; every level up adds resolution and detail (fur noise, soft light, eyes, hairs) up to 1024 px.
Usage: tools/creature_levels.py <species> outdir"""
import sys, os, math, random
import numpy as np
from scipy.ndimage import gaussian_filter
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import pixcat
from cat_levels import cap, chain, ell, tri, smooth, fbm, shade, L

WIDTHS = [32, 64, 128, 256, 512, 1024]; PAL = [12, 20, 40, 0, 0, 0]
FUR = [0, 0.04, 0.07, 0.09, 0.11, 0.13]; STR = [0, 0, 0, 0, 9000, 60000]
def smax(hs, p=12.0):
    """soft union of height fields: blends the creases where parts meet"""
    return sum(np.maximum(h, 0) ** p for h in hs) ** (1.0 / p)
def mix(a, b, k): k = k[..., None]; return a * (1 - k) + b * k

def render(spec, level):
    out_w = WIDTHS[level]; S = 1 if level < 3 else 2; w, h = out_w * S, out_w * 3 // 4 * S; px = 32.0 / w; sc = w / 32.0
    Xs = (np.arange(w) + 0.5) * px; Ys = (np.arange(h) + 0.5) * px; X, Y = np.meshgrid(Xs, Ys); X = X.astype(np.float32); Y = Y.astype(np.float32)
    rng = random.Random(level); G = spec['geom'](X, Y)       # list of (kind, H, far)
    img = np.zeros((h, w, 4), np.float32)
    sx, sy, srx = spec['shadow']; sh = np.exp(-(((X - sx) / srx) ** 2 + ((Y - sy) / 0.9) ** 2)); img[..., :3] = 0.05; img[..., 3] = sh * (0.28 if level >= 3 else 0.0)
    strands = []
    for kind, Hl, far in G:
        if Hl.max() <= 0: continue
        alpha = (Hl > 0.04).astype(np.float32)
        Hs = gaussian_filter(Hl, max(0.7, 0.35 / px * 0.5) * spec.get('blur', {}).get(kind, 1.0)) if level >= 2 else Hl
        if level >= 2:      # a lightly rounded silhouette: soft union corners, anti-aliased edge at the high levels
            Hsil = gaussian_filter(Hl, max(0.8, 0.5 / px * 0.5)); alpha = np.clip((Hsil - 0.05) / (0.02 + 0.5 * px), 0, 1) if level >= 3 else (Hsil > 0.05).astype(np.float32)
        n = shade(Hs, px); dif = np.clip((n * L).sum(2), 0, 1)
        col = spec['color'](kind, Hl, n, X, Y, level)
        lit = 0.34 + 0.95 * dif
        if far: lit *= 0.68
        rim = np.clip(1 - n[..., 2], 0, 1) ** 2.5 * 0.22; ao = 0.72 + 0.28 * smooth(0.0, 0.9, Hs) if level >= 3 else 1.0
        amp = FUR[level] * spec.get('fur', 1.0)
        if amp > 0:
            fx, fy = spec['furdir'](kind); fz = [0, 1, 1, 1.6, 2.2, 3.0][level]
            f = fbm(h, w, sc * fx * 1.2 / max(0.6, 2.0 / fz), sc * fy * 1.2 / max(0.6, 2.0 / fz), 5 + level, 3 if level >= 3 else 2); col = col * (1 + amp * (f[..., None] - 0.5) * 2)
        shaded = col * (lit * ao)[..., None] + rim[..., None] * np.array([0.8, 0.85, 1.0])
        m = alpha[..., None]; img[..., :3] = img[..., :3] * (1 - m) + shaded * m; img[..., 3:4] = np.maximum(img[..., 3:4], m)
        if spec.get('hairs', True): strands.append((kind, alpha))
    base = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8), 'RGBA'); ov = Image.new('RGBA', base.size, (0, 0, 0, 0)); d = ImageDraw.Draw(ov)
    if STR[level]:
        arr = np.asarray(base).copy(); H0, W0 = arr.shape[:2]
        for kind, a in strands:
            ys, xs = np.nonzero(a > 0.5)
            if not len(ys): continue
            cnt = int(STR[level] * len(ys) / (H0 * W0) * 4.0)
            for _ in range(min(cnt, 60000)):
                k = rng.randrange(len(ys)); x, y = xs[k], ys[k]; c = arr[y, x, :3].astype(float); j = rng.uniform(0.95, 1.38) if level == 5 else rng.uniform(0.9, 1.32)
                dx, dy = spec['hairdir'](kind, rng, y / sc); ln = sc * rng.uniform(0.1, 0.22) * (1.0 if level == 5 else 1.7); nn = math.hypot(dx, dy)
                d.line([(x, y), (x + dx / nn * ln, y + dy / nn * ln)], fill=tuple(int(min(255, v * j)) for v in c) + (150,), width=1)
    spec['face'](d, lambda x, y: (x * sc, y * sc), sc, level)
    out = Image.alpha_composite(base, ov)
    if S > 1: out = out.resize((out_w, out_w * 3 // 4), Image.LANCZOS)
    pal = PAL[level]
    if pal:
        arr = np.asarray(out); a = arr[..., 3] > 127; q = Image.fromarray(arr[..., :3]).quantize(pal, Image.MEDIANCUT, dither=Image.NONE).convert('RGB')
        out = Image.fromarray(np.dstack([np.asarray(q), (a * 255).astype(np.uint8)]), 'RGBA')
    return out

def sheet(spec, outdir):
    os.makedirs(outdir, exist_ok=True); imgs = []
    for lv in range(6):
        im = render(spec, lv); im.save(f'{outdir}/{spec["name"]}_L{lv}_{WIDTHS[lv]}.png'); imgs.append(im); print('level', lv, flush=True)
    cw, ch = 480, 360; sh = Image.new('RGB', (cw * 3, ch * 2), (150, 190, 215))
    for i, im in enumerate(imgs):
        t = im.resize((cw, ch), Image.NEAREST if i < 3 else Image.LANCZOS); cell = Image.new('RGBA', (cw, ch), (150, 190, 215, 255)); cell.alpha_composite(t); sh.paste(cell.convert('RGB'), ((i % 3) * cw, (i // 3) * ch))
    sh.save(f'{outdir}/{spec["name"]}_levels.jpg', quality=82)
    bg = Image.new('RGBA', imgs[5].size, (150, 190, 215, 255)); bg.alpha_composite(imgs[5]); bg.convert('RGB').crop((560, 40, 1024, 440)).save(f'{outdir}/{spec["name"]}_head.jpg', quality=85)

if __name__ == '__main__':
    import species
    sheet(species.SPECIES[sys.argv[1]], sys.argv[2])
