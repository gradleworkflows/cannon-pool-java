"""Seamless 128x128 textures for the structural materials: the 24 ship timbers and the metals (wrought iron, cast iron, steel, copper).
Index n = the design 'wood' number (timbers.json order, then the metals as in Timbers.java). Writes res/art/STEX_<n>.png and the "STRUCT_TEX" list in res/art/index.json.
The grain runs along u (to the right); the game rotates the tile to follow a beam. Wood: grain streaks, growth rings, pores, a few knots; metals: forged fibre, cast grain, brushed steel, tarnished copper.
python3 tools/make_struct_tex.py [contact_sheet.png]"""
import json, os, sys
import numpy as np
from PIL import Image
from scipy.ndimage import gaussian_filter

HERE = os.path.dirname(os.path.abspath(__file__)); ART = os.path.join(HERE, '..', 'res', 'art')
N = 128
METALS = [('Wrought iron', (100, 106, 116)), ('Cast iron', (86, 88, 94)), ('Steel', (146, 151, 160)), ('Copper', (176, 104, 70))]

def noise(rng, sy, sx):
    """tileable noise, blurred by (sy, sx) pixels, rescaled to 0..1"""
    a = gaussian_filter(rng.random((N, N)).astype(np.float32), (sy, sx), mode='wrap'); a -= a.min(); return a / max(1e-6, a.max())

def shade(base, lum, tone=None):
    c = np.array(base, np.float32)[None, None, :] / 255.0
    t = 1 if tone is None else (np.asarray(tone, np.float32) if np.ndim(tone) == 3 else np.asarray(tone, np.float32)[None, None, :])
    out = c * lum[..., None] * t
    return np.clip(out * 255, 0, 255)

def wood(i, col, janka, kg):
    rng = np.random.default_rng(100 + i); hard = np.clip(janka / 6000.0, 0.3, 3.2); dark = sum(col) < 330
    # growth rings: stripes along u whose phase is bent by slow noise; harder woods have tighter, finer rings
    cyc = int(round(np.clip(5 + 3.2 * np.log2(hard + 0.5), 4, 11)))
    y = np.arange(N, dtype=np.float32)[:, None] / N
    warp = (noise(rng, 18, 70) - 0.5) * 0.20 + (noise(rng, 5, 30) - 0.5) * 0.045
    ring = 0.5 + 0.5 * np.sin(2 * np.pi * (cyc * (y + warp)))
    ring = ring ** (1.4 + 0.5 * hard)                                                      # late wood is a thin dark line
    streak = noise(rng, 0.7, 18) * 0.6 + noise(rng, 1.6, 40) * 0.4                         # long fibres
    fine = noise(rng, 0.5, 5)
    pores = (noise(rng, 0.6, 3.5) > (0.80 if hard < 1.5 else 0.88)).astype(np.float32); pores = gaussian_filter(pores, (0.5, 1.6), mode='wrap')
    amp = 0.34 if not dark else 0.22
    lum = 0.90 + (amp + 0.08) * (streak - 0.5) + 0.13 * (0.5 - ring) + 0.12 * (fine - 0.5) - 0.20 * pores
    # a slow colour drift (heartwood / sapwood) and the odd knot
    drift = noise(rng, 30, 60) - 0.5; tone = np.stack([1 + 0.10 * drift, 1 + 0.05 * drift, 1 - 0.10 * drift], -1)
    for _ in range(2 if hard < 4 else 1):
        kx, ky = rng.integers(0, N), rng.integers(0, N); yy, xx = np.mgrid[0:N, 0:N]
        dx = np.minimum(abs(xx - kx), N - abs(xx - kx)) / 7.0; dy = np.minimum(abs(yy - ky), N - abs(yy - ky)) / 3.0
        k = np.exp(-(dx * dx + dy * dy)); lum -= 0.16 * k * (0.7 + 0.3 * np.sin(9 * np.sqrt(dx * dx + dy * dy)))
    if i == 20:                                                                            # zebrawood: bold dark stripes
        lum *= 1 - 0.40 * (np.sin(2 * np.pi * (6 * (y + warp * 1.6))) > 0.6).astype(np.float32)
    if i == 18: lum = 0.9 + 0.25 * (streak - 0.5) - 0.25 * pores                           # ebony: nearly black, faint streaks
    return shade(col, lum, tone)

def rivets(out, rows, step, r, rng, tone=1.0, jitter=0.0):
    """domed rivet heads in rows (each row y, spacing step along u), lit from the upper left; wraps around the tile"""
    yy, xx = np.mgrid[0:N, 0:N].astype(np.float32); lum = np.zeros((N, N), np.float32)
    for y0 in rows:
        for x0 in np.arange(step / 2, N, step):
            x0 = x0 + (rng.random() - 0.5) * jitter; dx = (xx - x0 + N / 2) % N - N / 2; dy = (yy - y0 + N / 2) % N - N / 2; d2 = dx * dx + dy * dy
            dome = np.clip(1 - d2 / (r * r), 0, 1) ** 0.6                                              # the head
            hi = np.exp(-(((dx + 0.35 * r) ** 2 + (dy + 0.35 * r) ** 2) / (0.35 * r) ** 2)) * 0.5      # the glint, upper left
            sh = np.clip(1 - (((dx - 0.5 * r) ** 2 + (dy - 0.6 * r) ** 2) / (1.35 * r) ** 2), 0, 1) * (d2 > r * r)   # the shadow it throws, lower right
            lum += dome * 0.28 * tone + hi * dome - 0.28 * sh
    out = out * (1 + lum[..., None]); return out

def scratches(out, rng, n, amt):
    im = Image.new('L', (N, N), 0); from PIL import ImageDraw; d = ImageDraw.Draw(im)
    for _ in range(n):
        x0, y0 = rng.integers(0, N), rng.integers(0, N); L = rng.integers(10, 60); a = rng.normal(0, 0.12)
        for ox in (-N, 0, N):
            for oy in (-N, 0, N): d.line([(x0 + ox, y0 + oy), (x0 + ox + L * np.cos(a), y0 + oy + L * np.sin(a))], fill=int(120 + 120 * rng.random()), width=1)
    m = np.asarray(im, np.float32) / 255.0; return out * (1 + amt * (m[..., None] - 0.1 * m.mean()))

def metal(i, name, col):
    rng = np.random.default_rng(900 + i)
    if name == 'Wrought iron':                                                             # forged fibre, hammer dimples, dark mill scale, weld lines and a row of rivets
        fib = noise(rng, 0.5, 24) * 0.55 + noise(rng, 1.2, 60) * 0.45; slag = (noise(rng, 0.4, 30) > 0.9).astype(np.float32)
        dim = noise(rng, 4, 4); scale = np.clip((noise(rng, 3, 5) - 0.62) * 4, 0, 1)
        lum = 0.80 + 0.42 * (fib - 0.5) - 0.18 * gaussian_filter(slag, 0.5, mode='wrap') + 0.30 * (dim - 0.5) - 0.20 * scale
        out = shade(col, lum, np.array([0.95, 1.0, 1.05], np.float32)); heat = np.clip((noise(rng, 12, 30) - 0.7) * 3, 0, 1)        # a faint heat tint (straw to blue)
        out = out * (1 - 0.25 * heat[..., None]) + np.array([120, 104, 120], np.float32) * 0.25 * heat[..., None]
        for y0 in (31, 95): out[y0:y0 + 1, :] *= 0.62; out[y0 + 1:y0 + 2, :] *= 1.18              # two plate seams (a dark joint and the lit edge under it)
        out = rivets(out, (16, 48, 80, 112), 16, 2.6, rng, 1.0, 1.0); return np.clip(scratches(out, rng, 24, 0.10), 0, 255)
    if name == 'Cast iron':                                                                # sand-cast skin: coarse grain, pits, a parting line, ribs, graphite sheen, rust bloom
        g = noise(rng, 0.6, 0.6) * 0.5 + noise(rng, 2, 2) * 0.3 + noise(rng, 6, 6) * 0.2; pit = (rng.random((N, N)) > 0.985).astype(np.float32); pit = gaussian_filter(pit, 0.9, mode='wrap') * 6
        rust = np.clip((noise(rng, 7, 9) - 0.60) * 3.5, 0, 1); gl = np.clip((noise(rng, 3, 3) - 0.78) * 5, 0, 1)
        lum = 0.74 + 0.5 * (g - 0.5) - 0.24 * np.clip(pit, 0, 1) + 0.18 * gl
        for y0 in (20, 52, 84, 116):                                                       # raised casting ribs, lit above and shaded below
            lum[y0:y0 + 2, :] += 0.20; lum[y0 + 2:y0 + 4, :] -= 0.20
        lum[N // 2 - 1:N // 2 + 1, :] *= 0.80
        out = shade(col, lum, np.array([1.0, 1.0, 1.03], np.float32)); rc = np.array([118, 64, 36], np.float32); out = np.clip(out * (1 - 0.5 * rust[..., None]) + rc * 0.5 * rust[..., None], 0, 255)
        return np.clip(scratches(rivets(out, (36,), 32, 3.0, rng, 0.8, 0.0), rng, 10, 0.08), 0, 255)
    if name == 'Steel':                                                                    # polished steel: fine brushed lines, a sheen band, scratches, bright countersunk bolts
        br = noise(rng, 0.35, 48) * 0.6 + noise(rng, 0.6, 90) * 0.4; sheen = 0.5 + 0.5 * np.sin(2 * np.pi * (np.arange(N)[:, None] / N * 2 + noise(rng, 20, 50) * 0.4))
        lum = 0.88 + 0.28 * (br - 0.5) + 0.18 * (sheen - 0.5); out = shade(col, lum, np.array([0.97, 1.0, 1.04], np.float32))
        for y0 in (31, 95): out[y0:y0 + 1, :] *= 0.70; out[y0 + 1:y0 + 2, :] *= 1.15
        out = rivets(out, (16, 48, 80, 112), 32, 2.4, rng, 0.9, 0.0); return np.clip(scratches(out, rng, 46, 0.22), 0, 255)
    br = noise(rng, 0.4, 34) * 0.6 + noise(rng, 1.0, 70) * 0.4; tarn = np.clip((noise(rng, 9, 14) - 0.55) * 3.0, 0, 1); ver = np.clip((noise(rng, 6, 10) - 0.76) * 4.0, 0, 1) * 0.6
    dimp = noise(rng, 3.5, 3.5)                                                            # copper: hammered dimples, brushed, dark tarnish, verdigris in the dips, rows of nail heads
    lum = 0.86 + 0.26 * (br - 0.5) + 0.40 * (dimp - 0.5); out = shade(col, lum, np.array([1.0, 1.0, 1.0], np.float32))
    ver = np.clip(ver + np.clip((0.40 - dimp) * 1.6, 0, 1) * 0.5 * (tarn > 0.1), 0, 0.75)
    out = out * (1 - 0.45 * tarn[..., None]) + np.array([86, 50, 38], np.float32) * 0.45 * tarn[..., None]
    out = out * (1 - 0.7 * ver[..., None]) + np.array([86, 150, 128], np.float32) * (0.85 + 0.3 * br[..., None]) * 0.7 * ver[..., None]
    for y0 in (47, 111): out[y0:y0 + 1, :] *= 0.66; out[y0 + 1:y0 + 2, :] *= 1.2
    out = rivets(out, (16, 80), 12, 1.9, rng, 1.0, 1.2); return np.clip(scratches(out, rng, 20, 0.12), 0, 255)

def main():
    tj = json.load(open(os.path.join(HERE, '..', 'res', 'timbers.json'))); tiles = []; names = []
    for i, t in enumerate(tj): tiles.append(wood(i, t['col'], t['janka_hardness_n'], t['density_kg_m3'])); names.append(t['name'])
    for k, (nm, col) in enumerate(METALS): tiles.append(metal(len(tj) + k, nm, col)); names.append(nm)
    idx = json.load(open(os.path.join(ART, 'index.json'))); lst = []
    for n, (arr, nm) in enumerate(zip(tiles, names)):
        im = Image.fromarray(arr.astype(np.uint8), 'RGB').convert('P', palette=Image.ADAPTIVE, colors=(128 if n >= len(tj) else 96), dither=Image.NONE); fn = 'STEX_%d.png' % n
        im.save(os.path.join(ART, fn), optimize=True); lst.append({'name': nm, 'w': N, 'h': N, 'file': fn})
    idx['STRUCT_TEX'] = lst; json.dump(idx, open(os.path.join(ART, 'index.json'), 'w'), indent=1)
    if len(sys.argv) > 1:
        cols = 7; rows = (len(tiles) + cols - 1) // cols; sheet = Image.new('RGB', (cols * N, rows * N));
        for n, arr in enumerate(tiles): sheet.paste(Image.fromarray(arr.astype(np.uint8), 'RGB'), ((n % cols) * N, (n // cols) * N))
        sheet.convert('P', palette=Image.ADAPTIVE, colors=128).save(sys.argv[1], optimize=True)
    print(len(tiles), 'tiles', sum(os.path.getsize(os.path.join(ART, x['file'])) for x in lst) // 1024, 'KB')

main()
