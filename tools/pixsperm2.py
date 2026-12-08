#!/usr/bin/env python3
"""Sperm whale, hand-outlined once (world units, 104x40) and re-drawn at each level with more resolution and more detail:
level 0 = pixel art (4 tones, crisp plate lines), then smoother light, real plates, individual teeth, scars, fine wrinkles.
Facing left while drawing (like the reference); mirrored on output."""
import sys, math
import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter, distance_transform_edt
from scipy.spatial import cKDTree
WW, WH = 104, 40
SC = [1, 2, 4, 6, 9, 12]
BODY = [(3, 14), (4, 12), (7, 10), (12, 9), (20, 9.2), (30, 10.2), (40, 11), (50, 11.6), (58, 12.6), (66, 13.6), (72, 14.2), (76, 13.6), (79, 14.6), (82, 14.4), (85, 15.6), (89, 16.4), (89.5, 20.6), (85, 21.4), (78, 22.6), (68, 24.2), (58, 25.4), (46, 26.4), (36, 27), (26, 27.5), (14, 27.5), (6, 27), (3, 25), (2, 20)]
HUMP = [(62, 13.4), (65, 11.2), (68, 10.6), (71, 11.4), (73.5, 13.6)]
FLUKES = [(87, 16.4), (89.5, 13.5), (92, 10), (95.5, 7), (95, 12.5), (90.8, 18.2), (94, 22.5), (95.5, 27), (91, 25), (87, 21)]
FLIP = [(32, 25.5), (38.5, 25.8), (43, 29), (43.5, 33.5), (40, 35), (35.5, 31.5)]
JAW = [(3, 27.0), (26, 27.9), (27.5, 29.3), (6, 30.0), (3, 28.8)]
def spline(pts, closed=True, n=12):
    """Catmull-Rom through the hand-placed points: smooth outline, no straight polygon edges"""
    P = np.array(pts, np.float64); m = len(P); out = []
    for i in range(m if closed else m - 1):
        p0, p1, p2, p3 = P[(i - 1) % m], P[i], P[(i + 1) % m], P[(i + 2) % m]
        for k in range(n):
            u = k / n; out.append(0.5 * ((2 * p1) + (-p0 + p2) * u + (2 * p0 - 5 * p1 + 4 * p2 - p3) * u * u + (-p0 + 3 * p1 - 3 * p2 + p3) * u ** 3))
    return [tuple(q) for q in out]
RAMP = [(30, 28, 40), (52, 50, 62), (78, 76, 88), (108, 106, 118), (146, 144, 156)]     # deep, dark, base, lite, hi
def ramp(t, n=None):
    """t in 0..1 -> colour; n = number of hard tones (pixel levels) or None for smooth"""
    t = np.clip(t, 0, 1)
    if n: t = np.floor(t * (n - 1e-4)) / (n - 1)
    x = t * (len(RAMP) - 1); i = np.clip(np.floor(x).astype(int), 0, len(RAMP) - 2); f = (x - i)[..., None]; R = np.array(RAMP, np.float32)
    return R[i] * (1 - f) + R[i + 1] * f
def render(level):
    S = SC[level]; R = S * (2 if S >= 4 else 1); Wr, Hr = WW * R, WH * R
    xs = (np.arange(Wr) + 0.5) / R; ys = (np.arange(Hr) + 0.5) / R; X, Y = np.meshgrid(xs, ys); X = X.astype(np.float32); Y = Y.astype(np.float32)
    def poly(pts):
        im = Image.new('L', (Wr, Hr), 0); ImageDraw.Draw(im).polygon([(x * R, y * R) for x, y in pts], fill=255); return np.asarray(im) > 127
    body = poly(spline(BODY)) | poly(spline(HUMP)); body = gaussian_filter(body.astype(np.float32), 0.9 * R) > 0.5 if level >= 2 else body      # the hump melts into the back
    flukes = poly(spline(FLUKES)); flip = poly(spline(FLIP)); jaw = poly(spline(JAW)) & ~body
    alive = body | flukes | flip | jaw
    # --- light across the body: each column's top/bottom edge give a rounded cross-section
    top = np.where(body.any(0), body.argmax(0), 0); bot = np.where(body.any(0), Hr - 1 - body[::-1].argmax(0), 0); h = np.maximum(bot - top, 1)
    u = np.clip((np.arange(Hr)[:, None] - top[None, :]) / h[None, :], 0, 1); ny = 2 * u - 1
    lit = np.clip(0.52 - 0.55 * ny + 0.2 * np.sqrt(np.clip(1 - ny * ny, 0, 1)), 0, 1)
    n = 5 if level == 0 else (7 if level == 1 else None)
    col = ramp(lit * 0.8 + 0.02, n)
    # --- cobblestone skin: voronoi plates in world space, fading toward the head
    rs = np.random.RandomState(11); gx, gy = np.meshgrid(np.arange(24, 91, 5.6), np.arange(9.0, 28.0, 3.3)); seeds = np.stack([gx.ravel() + (gy.ravel() // 3.3 % 2) * 2.8 + rs.uniform(-2.0, 2.0, gx.size), gy.ravel() + rs.uniform(-1.2, 1.2, gx.size)], 1)
    tree = cKDTree(seeds * [1.0, 1.7]); d, idx = tree.query(np.stack([X.ravel(), Y.ravel() * 1.7], 1), k=2); d1 = d[:, 0].reshape(Hr, Wr); d2 = d[:, 1].reshape(Hr, Wr); cid = idx[:, 0].reshape(Hr, Wr)
    cx = (seeds[cid.ravel(), 0]).reshape(Hr, Wr); cy = (seeds[cid.ravel(), 1]).reshape(Hr, Wr)
    cw = max(0.34, 0.95 / R * 1.0 if level == 0 else 0.34); crev = np.clip(1 - (d2 - d1) / cw, 0, 1) if level >= 2 else (((d2 - d1) < cw) * 1.0)
    face = np.clip(-((X - cx) * 0.45 + (Y - cy) * 0.9) / 1.6, -1, 1)                           # upper-left of each plate catches light
    fade = np.clip((X - 26) / 10, 0, 1) * np.clip((88 - X) / 3, 0, 1) * (np.clip((Y - (top[None, :] + 0.8 * R / R)) , -1, 1) > -9)
    tp = top[None, :] / R; bt = bot[None, :] / R; mosaic = fade * np.clip((Y - tp) / 0.8, 0, 1) * np.clip((bt - Y) / 1.4, 0, 1)
    dome = np.clip((d2 - d1) / 1.4, 0, 1); pv = ((cid * 7919) % 100 / 100.0 - 0.5) * 0.12
    lit2 = lit + mosaic * (0.14 * face + 0.10 * dome + pv)
    col = ramp(lit2 * 0.8 + 0.02, n)
    col = col * (1 - (mosaic * crev)[..., None] * 0.72) + np.array(RAMP[0], np.float32) * (mosaic * crev)[..., None] * 0.72
    # --- fine skin: wrinkle noise on the head and rear (high levels)
    if level >= 3:
        rng = np.random.RandomState(3); nz = gaussian_filter(rng.rand(Hr, Wr).astype(np.float32), (R * 0.35, R * 1.8)); nz = (nz - nz.mean()) / (nz.std() + 1e-6); col = col * (1 + 0.05 * nz[..., None] * (0.4 + 0.6 * (X < 30))[..., None])
    # --- belly side: a touch lighter and warmer, mouth lining pale
    belly = np.clip((u - 0.72) / 0.2, 0, 1) * (1 - mosaic * 0.5); col = col + belly[..., None] * np.array([10, 7, 6], np.float32) * (1 if level else 0.6)
    # --- lower jaw, flipper, flukes
    jl = 0.55 + 0.45 * np.clip((29.6 - Y) / 1.8, 0, 1)
    col = np.where(jaw[..., None], (np.array([196, 184, 182], np.float32) * jl[..., None]) if level else np.array([150, 142, 142], np.float32), col)
    fl = np.clip(0.36 + 0.5 * np.clip(1 - (Y - 25.5) / 9, 0, 1) * np.clip((44 - X) / 12, 0, 1) - 0.12 * np.clip((Y - 29) / 6, 0, 1), 0, 1)
    col = np.where(flip[..., None], ramp(fl * 0.9 + 0.1 if level else 0.3, n), col)
    fk = np.clip(0.42 + 0.22 * np.sin(np.arctan2(Y - 17.5, X - 88) * 6) * (level >= 4), 0, 1)
    col = np.where((flukes & ~body)[..., None], ramp(0.34 + 0.25 * np.clip((Y - 8) / 18, 0, 1) * 0 + 0.12 * np.clip((17 - Y) / 10, -0.3, 1) + 0.1 * (fk - 0.42), n), col)
    mouth = poly([(4, 26.9), (26, 27.7), (27, 28.6), (4, 29.0)]) & ~body; col = np.where(mouth[..., None], np.array([74, 52, 58], np.float32), col); alive = alive | mouth
    img = np.zeros((Hr, Wr, 4), np.float32); img[..., :3] = col; img[..., 3] = alive * 255
    # --- details painted last: mouth line, teeth, eye, blowhole, scars
    im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), 'RGBA'); d = ImageDraw.Draw(im); P = lambda x, y: (x * R, y * R)
    d.line([P(5, 27.0), P(26.5, 27.8)], fill=RAMP[0] + (255,), width=max(1, round(0.9 * R)))
    nt = 11 if level < 2 else 18
    for i in range(nt):
        x = 6 + i * (20 / nt); w = (1.0 if level < 2 else 0.55); yb = 27.4 + (x - 6) * 0.04
        d.polygon([P(x, yb + 1.9), P(x + w, yb + 1.9), P(x + w / 2, yb + 0.5)], fill=(238, 232, 214, 255)) if level >= 1 else d.point(P(x, 29.2 + (x - 6) * 0.05), fill=(238, 232, 214, 255))
    ex, ey = 26.5, 22.2
    if level == 0: d.point(P(ex, ey), fill=(14, 12, 18, 255))
    else:
        er = 0.55 if level < 3 else 0.7; d.ellipse([P(ex - er, ey - er * 0.8), P(ex + er, ey + er * 0.8)], fill=(14, 12, 18, 255))
        if level >= 2: d.ellipse([P(ex - er * 0.5, ey - er * 0.6), P(ex - er * 0.1, ey - er * 0.2)], fill=(240, 240, 248, 255))
        if level >= 3: d.arc([P(ex - 1.4, ey - 1.3), P(ex + 1.4, ey + 1.0)], 190, 350, fill=RAMP[0] + (255,), width=max(1, round(0.14 * R)))
    d.ellipse([P(6, 9.6), P(9, 10.5)], fill=RAMP[0] + (255,)) if level else d.line([P(6, 10.2), P(8.9, 10.2)], fill=RAMP[0] + (255,))     # blowhole
    if level >= 4:
        import random; rr = random.Random(9)
        for i in range(14):                                                                          # old scars: pale scratches on the head
            x = 6 + rr.random() * 18; y = 13 + rr.random() * 10; a = rr.uniform(-0.6, 0.6); l = rr.uniform(1.5, 4)
            d.line([P(x, y), P(x + l * math.cos(a), y + l * math.sin(a) * 0.5)], fill=(170, 168, 180, 150), width=max(1, round(0.1 * R)))
    if level >= 5:                                                                                  # a few round sucker-scar rings near the jaw
        for (x, y) in ((12, 24.2), (15.5, 25), (19, 24.1)): d.ellipse([P(x - 0.45, y - 0.45), P(x + 0.45, y + 0.45)], outline=(170, 168, 180, 140), width=max(1, round(0.08 * R)))
    # clean outline alpha at hi res
    if R != S: im = im.resize((WW * S, WH * S), Image.LANCZOS)
    return im.transpose(Image.FLIP_LEFT_RIGHT)
def sheet(out):
    ims = []
    for lv in range(6):
        im = render(lv); im.save(f'{out}/sperm2_L{lv}_{WW * SC[lv]}.png'); ims.append(im); print('level', lv, im.size, flush=True)
    cw, ch = 520, 200; sh = Image.new('RGB', (cw * 2, ch * 3), (150, 190, 215))
    for i, im in enumerate(ims):
        t = im.resize((cw, ch), Image.NEAREST if i < 2 else Image.LANCZOS); cell = Image.new('RGBA', (cw, ch), (150, 190, 215, 255)); cell.alpha_composite(t); sh.paste(cell.convert('RGB'), ((i % 2) * cw, (i // 2) * ch))
    sh.save(f'{out}/sperm2_levels.jpg', quality=84)
if __name__ == '__main__': sheet(sys.argv[1] if len(sys.argv) > 1 else '/tmp/px')
