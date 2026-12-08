#!/usr/bin/env python3
"""The cat at six resolutions, each more realistic than the last: 32x24 hand-pixelled -> 64 -> 128 -> 256 -> 512 -> 1024 px wide.
One geometry (the same pose as the pixel cat) is lit and textured by a renderer whose detail grows with the level: few colours and hard edges at the bottom,
then fur noise, whiskers and eye detail, then soft shading with anti-aliasing, then individual hairs, wet eyes and stray whiskers at the top.
Usage: tools/cat_levels.py outdir"""
import sys, os, math, random
import numpy as np
from scipy.ndimage import gaussian_filter
from PIL import Image, ImageDraw, ImageFilter
sys.path.insert(0, os.path.dirname(__file__))
import pixcat

L = np.array([-0.5, -0.7, 0.55]); L = L / np.linalg.norm(L)
def smooth(a, b, x): t = np.clip((x - a) / (b - a), 0, 1); return t * t * (3 - 2 * t)
def noise(h, w, cell_x, cell_y, seed):
    r = np.random.RandomState(seed); g = r.rand(int(h / cell_y) + 3, int(w / cell_x) + 3).astype(np.float32)
    return np.asarray(Image.fromarray(g).resize((w + int(2 * cell_x), h + int(2 * cell_y)), Image.BICUBIC))[:h, :w]
def fbm(h, w, cx, cy, seed, oct=3):
    out = np.zeros((h, w), np.float32); a = 1; tot = 0
    for o in range(oct): out += a * noise(h, w, max(1, cx / 2 ** o), max(1, cy / 2 ** o), seed + o * 7); tot += a; a *= 0.5
    return out / tot

# ---------------------------------------------------------------- geometry (design space 32 x 24, y down)
def cap(X, Y, p0, p1, r0, r1):
    dx, dy = p1[0] - p0[0], p1[1] - p0[1]; l2 = dx * dx + dy * dy + 1e-9; t = np.clip(((X - p0[0]) * dx + (Y - p0[1]) * dy) / l2, 0, 1)
    cx, cy = p0[0] + t * dx, p0[1] + t * dy; r = r0 + (r1 - r0) * t; d2 = (X - cx) ** 2 + (Y - cy) ** 2
    return np.sqrt(np.clip(r * r - d2, 0, None)) * (d2 < r * r)
def chain(X, Y, pts, rs):
    H = np.zeros_like(X)
    for i in range(len(pts) - 1): H = np.maximum(H, cap(X, Y, pts[i], pts[i + 1], rs[i], rs[i + 1]))
    return H
def ell(X, Y, cx, cy, rx, ry, rot=0.0):
    c, s = math.cos(rot), math.sin(rot); dx, dy = X - cx, Y - cy; u = (dx * c + dy * s) / rx; v = (-dx * s + dy * c) / ry; d2 = u * u + v * v
    return np.sqrt(np.clip(1 - d2, 0, None)) * min(rx, ry) * 1.15 * (d2 < 1)
def sd_tri(X, Y, A, B, C):
    """signed distance to a triangle (negative inside)"""
    e0 = (B[0] - A[0], B[1] - A[1]); e1 = (C[0] - B[0], C[1] - B[1]); e2 = (A[0] - C[0], A[1] - C[1]); best = None; sg = None
    for (P, e) in ((A, e0), (B, e1), (C, e2)):
        px, py = X - P[0], Y - P[1]; l2 = e[0] ** 2 + e[1] ** 2; t = np.clip((px * e[0] + py * e[1]) / l2, 0, 1); dx, dy = px - e[0] * t, py - e[1] * t; d = dx * dx + dy * dy
        best = d if best is None else np.minimum(best, d)
    def cr(P, Q): return (Q[0] - P[0]) * (Y - P[1]) - (Q[1] - P[1]) * (X - P[0])
    area = (B[0] - A[0]) * (C[1] - A[1]) - (B[1] - A[1]) * (C[0] - A[0]); sgn = np.sign(area)
    inside = (cr(A, B) * sgn >= 0) & (cr(B, C) * sgn >= 0) & (cr(C, A) * sgn >= 0)
    return np.where(inside, -np.sqrt(best), np.sqrt(best))
def tri(X, Y, A, B, C, k=0.5, rnd=0.0, th=0.7):
    """a rounded triangular ear: a dome that rises from the edge; rnd rounds the corners"""
    cx, cy = (A[0] + B[0] + C[0]) / 3, (A[1] + B[1] + C[1]) / 3; sh = 1 - rnd / 1.4
    A2, B2, C2 = [(cx + (P[0] - cx) * sh, cy + (P[1] - cy) * sh) for P in (A, B, C)]
    sd = sd_tri(X, Y, A2, B2, C2) - rnd; u = np.clip(-sd / th, 0, 1)
    return th * np.sqrt(u * (2 - u)) * (sd < 0)

def pose(t=0.125):
    """the joints of the walking cat at gait phase t: same numbers as the pixel cat"""
    hipx, shx, hy = 10.0, 20.0, 13.0; legs = {}
    for side in ('far', 'near'):
        off = 0.5 if side == 'far' else 0.0
        fh = pixcat.foot(t + off, hipx, 4.2, 2.2); ff = pixcat.foot(t + off + 0.25, shx, 4.2, 2.2)
        toe = (fh[0], pixcat.GROUND - fh[1]); ank = (toe[0] - 0.9, toe[1] - 2.0); knee, a2 = pixcat.ik(hipx, hy + 1.2, ank[0], ank[1], 3.6, 3.4, -1)
        hind = [(hipx, hy + 0.2), knee, a2, (toe[0] + 0.3, toe[1] - 0.3)]
        toe = (ff[0], pixcat.GROUND - ff[1]); wr = (toe[0], toe[1] - 1.4); el, w2 = pixcat.ik(shx, hy + 1.2, wr[0], wr[1], 3.8, 3.6, 1)
        fore = [(shx, hy + 0.2), el, w2, (toe[0] + 0.5, toe[1] - 0.3)]
        legs[side] = (hind, fore)
    tail = [(8.0, 10.5), (5.5, 9.0), (4.2, 6.2), (4.6, 3.6)]
    return legs, tail

# ---------------------------------------------------------------- the renderer
class Layer:
    def __init__(s, H, color_fn, flow, far=False): s.H = H; s.col = color_fn; s.flow = flow; s.far = far

def shade(Hh, px):
    gy, gx = np.gradient(Hh); k = 1.0 / px
    n = np.dstack([-gx * k, -gy * k, np.ones_like(Hh)]); n /= np.linalg.norm(n, axis=2, keepdims=True); return n

def render(level, out_w):
    S = {0: 1, 1: 1, 2: 1, 3: 2, 4: 2, 5: 2}[level]; w, h = out_w * S, out_w * 3 // 4 * S; px = 32.0 / w
    Xs = (np.arange(w) + 0.5) * px; Ys = (np.arange(h) + 0.5) * px; X, Y = np.meshgrid(Xs, Ys); X = X.astype(np.float32); Y = Y.astype(np.float32)
    legs, tail = pose(); rng = random.Random(level)
    ORANGE = np.array([0.86, 0.52, 0.22]); DARK = np.array([0.50, 0.24, 0.10]); CREAM = np.array([0.96, 0.88, 0.72]); PINK = np.array([0.90, 0.60, 0.58])
    fur_amp = [0, 0, 0.05, 0.08, 0.10, 0.12][level]; stripes_soft = [0.0, 0.0, 0.1, 0.25, 0.4, 0.55][level]
    # ---- the parts
    far_legs = np.maximum(chain(X, Y, legs['far'][0], [2.3, 1.4, 1.1, 1.2]), chain(X, Y, legs['far'][1], [2.1, 1.3, 1.1, 1.2]))
    near_legs = np.maximum(chain(X, Y, legs['near'][0], [2.5, 1.5, 1.15, 1.25]), chain(X, Y, legs['near'][1], [2.2, 1.4, 1.15, 1.25]))
    tailH = chain(X, Y, tail, [1.2, 1.1, 1.0, 0.85])
    body = np.maximum.reduce([ell(X, Y, 11.2, 11.9, 4.9, 3.6, 0.05), ell(X, Y, 18.6, 12.1, 4.7, 3.9, -0.05), ell(X, Y, 15, 11.6, 5.2, 3.4), cap(X, Y, (20.5, 10.5), (23.2, 8.6), 2.5, 2.2)])
    head = np.maximum.reduce([ell(X, Y, 25.7, 8.2, 3.6, 3.1, -0.08), ell(X, Y, 28.6, 9.4, 2.0, 1.5, 0.15), ell(X, Y, 24.4, 9.2, 2.2, 2.0)])
    ears = np.maximum(tri(X, Y, (22.0, 8.4), (23.4, 3.0), (26.6, 7.2), rnd=0.45, th=0.8), tri(X, Y, (25.4, 7.2), (28.2, 3.0), (29.2, 8.6), rnd=0.45, th=0.8))
    earin = np.maximum(tri(X, Y, (23.3, 5.9), (23.8, 3.6), (25.6, 5.3), rnd=0.25, th=0.5), tri(X, Y, (26.5, 5.3), (27.7, 3.7), (28.2, 6.0), rnd=0.25, th=0.5))
    layers = []
    def color_body(Hl, n, flow, kind):
        c = np.zeros(Hl.shape + (3,), np.float32) + ORANGE
        under = smooth(0.15, 0.75, n[..., 1]); under *= (Y > 10.5)                                    # the belly faces down and is paler
        if kind in ('torso',): under = under * smooth(11.0, 13.2, Y)
        c = c * (1 - under[..., None] * 0.9) + CREAM * under[..., None] * 0.9
        warp = 1.1 * np.sin(Y * 0.8) ; stripe = np.sin((X + warp) * 2.1) if kind == 'torso' else np.sin((Y * 1.3 + X * 0.3) * 2.4) if kind in ('far', 'near') else np.sin(X * 3.0 + 1.0)
        st = smooth(0.35 - stripes_soft * 0.3, 0.55 + stripes_soft * 0.3, stripe) * (1 - under * 0.9)
        if kind == 'near' or kind == 'far': st *= (Y < GROUND_Y - 4.5) * 0.55
        if kind == 'tail': st = smooth(0.0, 0.3, stripe)
        c = c * (1 - st[..., None] * 0.75) + DARK * st[..., None] * 0.75
        if kind in ('far', 'near'): paw = smooth(GROUND_Y - 3.4, GROUND_Y - 2.3, Y); c = c * (1 - paw[..., None] * 0.7) + CREAM * paw[..., None] * 0.7
        if kind == 'tail': tip = smooth(3.9, 3.0, Y); c = c * (1 - tip[..., None] * 0.6) + DARK * tip[..., None] * 0.6
        return c
    GROUND_Y = pixcat.GROUND
    def add(Hl, kind, far=False): layers.append((Hl, kind, far))
    add(far_legs, 'far', True); add(tailH, 'tail'); add(body, 'torso'); add(near_legs, 'near'); add(head, 'head')
    img = np.zeros((h, w, 4), np.float32)
    # ground shadow
    sh = np.exp(-(((X - 15.5) / 11.0) ** 2 + ((Y - 21.3) / 0.9) ** 2)); img[..., :3] = 0.05; img[..., 3] = sh * (0.28 if level >= 3 else 0.0)
    strands = []
    for Hl, kind, far in layers:
        if Hl.max() <= 0: continue
        alpha = (Hl > 0.04).astype(np.float32)
        Hs = gaussian_filter(Hl, max(0.7, 0.35 / px * 0.5)) if level >= 2 else Hl
        n = shade(Hs, px); dif = np.clip((n * L).sum(2), 0, 1)
        if kind == 'head':
            col = color_body(Hl, n, None, 'head'); cheek = smooth(24.5, 29.5, X) * smooth(9.6, 8.0, np.abs(Y - 9.4)); muz = smooth(27.4, 28.4, X) * smooth(11.2, 8.4, Y)
            col = col * (1 - muz[..., None] * 0.85) + CREAM * muz[..., None] * 0.85
            # forehead M and cheek lines
            for (x0, y0, x1, y1) in ((25.2, 5.9, 25.5, 7.2), (26.1, 5.7, 26.4, 7.1), (27.0, 5.8, 27.2, 7.0), (23.8, 8.6, 25.6, 9.2), (23.8, 9.6, 25.4, 10.3)):
                d = np.abs((Y - y0) * (x1 - x0) - (X - x0) * (y1 - y0)) / math.hypot(x1 - x0, y1 - y0); st = smooth(0.34, 0.16, d) * (X > min(x0, x1) - 0.4) * (X < max(x0, x1) + 0.4) * (Y > min(y0, y1) - 0.4) * (Y < max(y0, y1) + 0.4); col = col * (1 - st[..., None] * 0.7) + DARK * st[..., None] * 0.7
            # ears: back is orange with a dark rim, inside pink
            eh = ears; ea = (eh > 0.02)
        else: col = color_body(Hl, n, None, kind)
        lit = 0.34 + 0.95 * dif + 0.12 * (n[..., 1] < -0.2) * 0.5
        if far: lit *= 0.68
        rim = np.clip(1 - n[..., 2], 0, 1) ** 2.5 * 0.22; ao = 0.72 + 0.28 * smooth(0.0, 0.9, Hs) if level >= 3 else 1.0
        if fur_amp > 0:
            fx, fy = (1.6, 0.35) if kind in ('torso', 'head', 'tail') else (0.35, 1.6); fz = [0, 0, 1, 1.6, 2.2, 3.0][level]
            f = fbm(h, w, (w / 32.0) * fx * 1.2 / max(0.6, 2.0 / fz), (w / 32.0) * fy * 1.2 / max(0.6, 2.0 / fz), 5 + level, 3 if level >= 3 else 2); col = col * (1 + fur_amp * (f[..., None] - 0.5) * 2)
        shaded = col * (lit * ao)[..., None] + (rim[..., None] * np.array([0.8, 0.85, 1.0]))
        if kind == 'head' or kind == 'torso': pass
        a = alpha
        if kind == 'head':       # ears behind the head layer's own shading
            eH = ears - 0.55 * earin; eHs = gaussian_filter(eH, max(0.7, 0.3 / px * 0.5)) if level >= 2 else eH; en = shade(eHs, px); ed = np.clip((en * L).sum(2), 0, 1)
            ec = np.zeros(Hl.shape + (3,), np.float32) + ORANGE; tipk = smooth(4.6, 2.8, Y)[..., None]; ec = ec * (1 - tipk * 0.55) + DARK * tipk * 0.55
            inner = (earin > 0.02)[..., None]; base_in = ec * 0.0 + np.array([0.92, 0.66, 0.62]); depth = smooth(0.0, 0.5, earin)[..., None]; ec = np.where(inner, base_in * (0.78 + 0.22 * depth) * (0.8 + 0.2 * smooth(3.6, 5.8, Y)[..., None]), ec)
            ec = ec * (0.38 + 0.95 * ed)[..., None]; ea = (ears > 0.02).astype(np.float32)
            for_ear = ea[..., None]; 
            m = img[..., 3:4]; img[..., :3] = img[..., :3] * (1 - for_ear * 1) + ec * for_ear; img[..., 3:4] = np.maximum(m, for_ear)
        m = a[..., None]; img[..., :3] = img[..., :3] * (1 - m) + shaded * m; img[..., 3:4] = np.maximum(img[..., 3:4], m)
        strands.append((kind, a, Hl))
        if kind == 'head': strands.append(('ear', ((ears > 0.02) & (head < 0.02)).astype(np.float32), ears))
    out = Image.fromarray((np.clip(img, 0, 1) * 255).astype(np.uint8), 'RGBA')
    # ---- strokes drawn on top: hairs, eye, nose, mouth, whiskers
    base = out; out = Image.new('RGBA', base.size, (0, 0, 0, 0)); sc = w / 32.0; d = ImageDraw.Draw(out); P = lambda x, y: (x * sc, y * sc)
    nstr = [0, 0, 0, 0, 9000, 60000][level]
    if nstr:
        arr = np.asarray(out).copy(); H0, W0 = arr.shape[:2]
        for kind, a, Hl in strands:
            ys, xs = np.nonzero(a > 0.5); cnt = int(nstr * len(ys) / (H0 * W0) * 4.0)
            for _ in range(min(cnt, 60000)):
                k = rng.randrange(len(ys)); x, y = xs[k], ys[k]; col = arr[y, x, :3].astype(float); j = rng.uniform(0.95, 1.38) if level == 5 else rng.uniform(0.9, 1.32)
                if kind in ('near', 'far'): dx, dy = rng.uniform(-0.25, 0.25), 1.0
                elif kind == 'tail': dx, dy = rng.uniform(-0.3, 0.3), -1.0
                elif kind == 'head': dx, dy = -1.0, rng.uniform(0.1, 0.5)
                elif kind == 'ear': dx, dy = rng.uniform(-0.25, 0.35), -1.0
                else: dx, dy = -1.0, 0.15 + 0.5 * (y / sc - 11.5) / 3.5 + rng.uniform(-0.15, 0.15)
                ln = sc * rng.uniform(0.1, 0.22) * (1.0 if level == 5 else 1.7); nn = math.hypot(dx, dy); x1, y1 = x + dx / nn * ln, y + dy / nn * ln
                d.line([(x, y), (x1, y1)], fill=tuple(int(min(255, c * j)) for c in col) + (150,), width=1)
    eye = P(27.0, 7.3)
    if level >= 2:
        er = 0.95 * sc; d.ellipse([eye[0] - er, eye[1] - er * 0.62, eye[0] + er, eye[1] + er * 0.62], fill=(214, 196, 70, 255) if level < 5 else (200, 190, 62, 255))
        if level >= 3: d.ellipse([eye[0] - er * 0.28, eye[1] - er * 0.6, eye[0] + er * 0.28, eye[1] + er * 0.6], fill=(18, 14, 10, 255))
        else: d.rectangle([eye[0] - er * 0.2, eye[1] - er * 0.4, eye[0] + er * 0.2, eye[1] + er * 0.4], fill=(18, 14, 10, 255))
        if level >= 3: d.arc([eye[0] - er, eye[1] - er * 0.62, eye[0] + er, eye[1] + er * 0.62], 180, 360, fill=(90, 50, 24, 255), width=max(1, int(sc * 0.12)))
        if level >= 4: d.ellipse([eye[0] - er * 0.55, eye[1] - er * 0.42, eye[0] - er * 0.3, eye[1] - er * 0.18], fill=(255, 255, 255, 235))
        if level >= 5:
            for r in (0.62, 0.8): d.arc([eye[0] - er * r, eye[1] - er * 0.62 * r, eye[0] + er * r, eye[1] + er * 0.62 * r], 20, 160, fill=(150, 130, 40, 90), width=max(1, int(sc * 0.05)))
    nose = P(30.5, 8.9)
    if level >= 1: d.polygon([nose, (nose[0] - 0.45 * sc, nose[1] - 0.35 * sc), (nose[0] + 0.1 * sc, nose[1] - 0.45 * sc)] if level >= 3 else [(nose[0] - 0.3 * sc, nose[1] - 0.3 * sc), (nose[0] + 0.3 * sc, nose[1] - 0.3 * sc), (nose[0], nose[1] + 0.1 * sc)], fill=(214, 120, 126, 255))
    if level >= 3: d.line([nose, (nose[0] - 0.1 * sc, nose[1] + 0.7 * sc), (nose[0] - 1.1 * sc, nose[1] + 1.0 * sc)], fill=(120, 70, 60, 200), width=max(1, int(sc * 0.07)))
    if level >= 2:
        wc = (250, 248, 240, 230 if level >= 3 else 255)
        for ang, ln in (((-0.5, 4.0), (0.0, 4.4), (0.5, 3.8)) if level == 2 else ((-0.5, 4.0), (-0.12, 4.4), (0.25, 4.0), (0.6, 3.4))):
            a0 = P(29.3, 9.4 + ang * 0.6); a1 = (a0[0] + math.cos(ang * 0.6) * ln * sc, a0[1] + math.sin(ang) * ln * sc * 0.9 + 0.5 * sc); d.line([a0, a1], fill=wc, width=max(1, int(sc * (0.06 if level >= 4 else 0.12))))
        if level >= 4:
            for ang, ln in ((-0.9, 2.6), (0.9, 2.4)): a0 = P(28.6, 8.6); a1 = (a0[0] + math.cos(ang * 0.6) * ln * sc, a0[1] + math.sin(ang) * ln * sc); d.line([a0, a1], fill=(250, 248, 240, 150), width=max(1, int(sc * 0.04)))
    if level >= 5:       # paw toes, claws hint, nose shine, a few stray hairs in the light
        for lg in ('near',):
            for lim in legs[lg]:
                t = lim[-1]; d.line([P(t[0] + 0.1, t[1] - 0.5), P(t[0] + 0.3, t[1] - 0.05)], fill=(150, 110, 80, 130), width=max(1, int(sc * 0.04))); d.line([P(t[0] + 0.5, t[1] - 0.5), P(t[0] + 0.6, t[1] - 0.05)], fill=(150, 110, 80, 130), width=max(1, int(sc * 0.04)))
        d.ellipse([nose[0] - 0.25 * sc, nose[1] - 0.45 * sc, nose[0] - 0.05 * sc, nose[1] - 0.3 * sc], fill=(255, 255, 255, 120))
    out = Image.alpha_composite(base, out)
    if S > 1: out = out.resize((out_w, out_w * 3 // 4), Image.LANCZOS)
    arr = np.asarray(out).astype(np.float32) / 255
    if level == 1: pal = 20
    elif level == 2: pal = 40
    else: pal = 0
    if pal:   # a limited palette, hard edges: it is what makes the low levels read as pixel art
        a = arr[..., 3] > 0.5; q = Image.fromarray((arr[..., :3] * 255).astype(np.uint8)).quantize(pal, Image.MEDIANCUT, dither=Image.NONE).convert('RGB')
        o = np.dstack([np.asarray(q), (a * 255).astype(np.uint8)]); return Image.fromarray(o, 'RGBA')
    return out

def main(outdir):
    os.makedirs(outdir, exist_ok=True); imgs = []
    l0 = pixcat.draw_cat('orange', 0.125); l0.save(f'{outdir}/L0_32.png'); imgs.append(l0)
    for lv, wpx in ((1, 64), (2, 128), (3, 256), (4, 512), (5, 1024)):
        im = render(lv, wpx); im.save(f'{outdir}/L{lv}_{wpx}.png'); imgs.append(im); print('level', lv, wpx, im.size, flush=True)
    # a sheet at one display size (low levels are blown up with nearest neighbour so the pixels show)
    cw, ch = 480, 360; sheet = Image.new('RGB', (cw * 3, ch * 2), (150, 190, 215))
    for i, im in enumerate(imgs):
        m = Image.NEAREST if i < 3 else Image.LANCZOS; t = im.resize((cw, ch), m); cell = Image.new('RGBA', (cw, ch), (150, 190, 215, 255)); cell.alpha_composite(t)
        sheet.paste(cell.convert('RGB'), ((i % 3) * cw, (i // 3) * ch))
    sheet.save(f'{outdir}/levels.png'); sheet.save(f'{outdir}/levels.jpg', quality=82)
if __name__ == '__main__': main(sys.argv[1] if len(sys.argv) > 1 else 'out_levels')
