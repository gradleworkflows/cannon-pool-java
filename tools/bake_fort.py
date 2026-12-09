"""Bakes the seamless fort textures (res/art/fort/*.png + fort.json): ashlar stone, cliff rock, roof tile, gate planks, dark interior stone, turf, floor boards."""
import numpy as np, json, os
from PIL import Image
rng = np.random.default_rng(7)
S = 192
OUT = os.path.join(os.path.dirname(__file__), '..', 'res', 'art', 'fort')

def pnoise(n, sc, seed):
    """periodic value noise 0..1: a few octaves of random grids, cosine-interpolated and wrapped"""
    r = np.random.default_rng(seed); out = np.zeros((n, n)); amp = 1.0; tot = 0
    for o in range(4):
        g = max(2, int(sc * 2 ** o)); grid = r.random((g, g))
        xs = np.linspace(0, g, n, endpoint=False); i0 = xs.astype(int); f = xs - i0; f = f * f * (3 - 2 * f); i1 = (i0 + 1) % g
        a = grid[i0][:, i0] * (1 - f)[None, :] + grid[i0][:, i1] * f[None, :]
        b = grid[i1][:, i0] * (1 - f)[None, :] + grid[i1][:, i1] * f[None, :]
        out += amp * (a * (1 - f)[:, None] + b * f[:, None]); tot += amp; amp *= 0.5
    return out / tot

def save(name, img):
    Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), 'RGB').save(os.path.join(OUT, name))

def ashlar(seed, base, course=24, var=0.16, dark=False):
    r = np.random.default_rng(seed); img = np.zeros((S, S, 3)); mort = np.zeros((S, S)); lit = np.zeros((S, S))
    rows = S // course; fine = pnoise(S, 24, seed + 1); mid = pnoise(S, 6, seed + 2)
    yy, xx = np.mgrid[0:S, 0:S]
    for ry in range(rows):
        y0, y1 = ry * course, (ry + 1) * course; x = -int(r.integers(0, 60))
        while x < S:
            w = int(r.integers(int(course * 1.3), int(course * 3.0))); x0, x1 = x, x + w; x = x1
            tone = 1 + r.uniform(-var, var); warm = r.uniform(-0.05, 0.05)
            m = ((xx % S) >= 0)
            for sx in (0, -S, S):                                               # wrap blocks that cross the tile edge
                a0, a1 = x0 + sx, x1 + sx
                if a1 <= 0 or a0 >= S: continue
                a0c, a1c = max(a0, 0), min(a1, S)
                blk = np.zeros((S, S), bool); blk[y0:y1, a0c:a1c] = True
                col = np.array(base) * tone * (1 + np.array([warm, 0, -warm]))
                img[blk] = col
                u = (xx - a0) / max(1, a1 - a0); v = (yy - y0) / course
                edge = np.minimum.reduce([xx - a0, a1 - 1 - xx, yy - y0, y1 - 1 - yy])
                mort[blk & (edge < 1.5)] = 1
                lit[blk] = (np.clip(1 - v * 1.6, 0, 1) * 0.12 + np.clip(1 - u * 5, 0, 1) * 0.08 - np.clip((v - 0.8) * 5, 0, 1) * 0.12 - np.clip((u - 0.9) * 8, 0, 1) * 0.1)[blk]
    shade = (0.78 + 0.3 * fine + 0.25 * (mid - 0.5))[..., None]
    img = img * shade * (1 + lit)[..., None]
    mc = np.array(base) * 0.38
    img[mort > 0] = mc * (0.8 + 0.4 * fine[mort > 0])[:, None]
    # chips and pits
    for _ in range(90):
        cx, cy = r.integers(0, S, 2); rr = r.integers(1, 3); d = ((xx - cx) ** 2 + (yy - cy) ** 2) < rr * rr; img[d] *= 0.72
    return img

def rock():
    """a natural sea cliff: sloping strata of grey-brown rock, earthy stains, dark irregular cracks, grit (no masonry)"""
    yy, xx = np.mgrid[0:S, 0:S].astype(float); n1 = pnoise(S, 3, 61); n2 = pnoise(S, 8, 62); n3 = pnoise(S, 26, 63)
    strata = np.sin(((yy / S) * 7 + n1 * 3.2 + (xx / S) * 1.0) * 2 * np.pi) * 0.5 + 0.5
    v = 0.52 + 0.22 * strata + 0.30 * (n2 - 0.5) + 0.22 * (n3 - 0.5)
    img = np.stack([v * 132, v * 124, v * 112], -1)
    earth = (pnoise(S, 5, 64) > 0.55)[..., None] * np.array([10, 2, -8]) * (0.5 + n3[..., None]); img += earth
    ang = pnoise(S, 4, 65) * 6.0; cr = np.abs(np.sin((xx * np.cos(ang) + yy * np.sin(ang)) / S * 2 * np.pi * 2 + pnoise(S, 6, 66) * 9)); img[cr < 0.05] *= 0.55
    ridge = np.abs(pnoise(S, 10, 67) - 0.5) < 0.018; img[ridge] *= 1.28
    return img

def roof():
    r = np.random.default_rng(21); img = np.zeros((S, S, 3)); fine = pnoise(S, 20, 22); th, tw = 24, 24
    yy, xx = np.mgrid[0:S, 0:S]
    for ry in range(S // th):
        off = (tw // 2) if ry % 2 else 0
        for cx in range(-1, S // tw + 1):
            x0 = cx * tw + off; tone = 1 + r.uniform(-0.14, 0.14)
            for sx in (0, S, -S):
                u = (xx - (x0 + sx)) / tw; v = (yy - ry * th) / th
                m = (u >= 0) & (u < 1) & (v >= 0) & (v < 1)
                # scalloped lower edge
                scal = v > 0.62 + 0.38 * (1 - np.sqrt(np.clip(1 - (2 * u - 1) ** 2, 0, 1)))
                col = np.array([176, 78, 52]) * tone
                lit = 1.18 - 0.55 * v
                img[m] = (col[None, :] * lit[m][:, None])
                img[m & scal] *= 0.55
                img[m & (u < 0.05)] *= 0.7
    img *= (0.85 + 0.3 * fine)[..., None]; return img

def planks(vertical=True, seed=31, base=(122, 84, 50), n=6):
    r = np.random.default_rng(seed); img = np.zeros((S, S, 3)); fine = pnoise(S, 28, seed + 1); w = S // n
    yy, xx = np.mgrid[0:S, 0:S]; a = xx if vertical else yy; b = yy if vertical else xx
    grain = np.sin((b / S * 60 + pnoise(S, 5, seed + 2) * 14) * np.pi) * 0.5 + 0.5
    for i in range(n):
        m = (a >= i * w) & (a < (i + 1) * w); tone = 1 + r.uniform(-0.13, 0.13)
        img[m] = np.array(base) * tone
        edge = np.minimum(a - i * w, (i + 1) * w - 1 - a); img[m & (edge < 1.5)] *= 0.35
        img[m & (edge >= 1.5) & (edge < 3)] *= 1.12
    img *= (0.82 + 0.22 * grain + 0.18 * fine)[..., None]
    for _ in range(14):                                                       # knots
        cx, cy = r.integers(0, S, 2); d = ((xx - cx) ** 2 + ((yy - cy) * 1.6) ** 2) < 14; img[d] *= 0.6
    return img

def turf():
    r = np.random.default_rng(41); n1 = pnoise(S, 16, 42); n2 = pnoise(S, 40, 43)
    g = 0.7 + 0.5 * (n1 - 0.5) + 0.4 * (n2 - 0.5)
    img = np.stack([g * 78, g * 124, g * 52], -1)
    for _ in range(900):
        x, y = r.integers(0, S, 2); h = r.integers(3, 8); t = r.uniform(0.8, 1.3)
        for k in range(h): img[(y - k) % S, (x + (k // 3)) % S] = np.array([70, 128, 44]) * t * (0.8 + 0.05 * k)
    return img


def grassfringe():
    """a tileable strip of grass blades with their own tapered tips (alpha), drawn along the top edge of the ground"""
    from PIL import ImageDraw
    W, H = 256, 52; r = np.random.default_rng(77); im = Image.new('RGBA', (W * 3, H), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    for layer in range(3):
        for _ in range(170):
            x = r.uniform(0, W); h = r.uniform(16, 46) * (0.75 + 0.1 * layer); lean = r.uniform(-9, 9); w = r.uniform(2.0, 4.2); tone = r.uniform(0.7, 1.15) * (0.7 + 0.15 * layer)
            base = (int(62 * tone), int(112 * tone), int(38 * tone), 255); tip = (int(150 * tone), int(190 * tone), 70, 255)
            for off in (0, W, 2 * W):
                bx = x + off; pts = [(bx - w / 2, H), (bx + lean * 0.35 - w * 0.35, H - h * 0.55), (bx + lean, H - h), (bx + lean * 0.35 + w * 0.35, H - h * 0.55), (bx + w / 2, H)]
                d.polygon(pts, fill=base); d.polygon([pts[1], pts[2], pts[3], (bx + lean * 0.2, H - h * 0.4)], fill=tip)
    d.rectangle([0, H - 6, W * 3, H], fill=(58, 98, 34, 255))
    return im.crop((W, 0, 2 * W, H))

os.makedirs(OUT, exist_ok=True)
def bleed(im):                                   # transparent texels take the grass colour so filtering at the edges never darkens
    a = np.array(im); m = a[..., 3] == 0; a[m, 0] = 110; a[m, 1] = 170; a[m, 2] = 50; return Image.fromarray(a)
bleed(grassfringe()).save(os.path.join(OUT, 'fort_grassfringe.png'))
tiles = {'rock': rock(), 'stone': ashlar(1, (152, 146, 134)), 'dark': ashlar(5, (140, 134, 124), 24, 0.12), 'roof': roof(), 'gate': planks(True), 'floor': planks(False, 51, (138, 98, 60), 8), 'turf': turf()}
for k, v in tiles.items(): save('fort_' + k + '.png', v)
json.dump({'tiles': [{'key': k, 'file': 'fort_' + k + '.png', 'w': S, 'h': S} for k in tiles] + [{'key': 'grassfringe', 'file': 'fort_grassfringe.png', 'w': 256, 'h': 52}]}, open(os.path.join(OUT, 'fort.json'), 'w'), indent=1)
print('ok')
