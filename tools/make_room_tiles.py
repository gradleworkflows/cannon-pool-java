#!/usr/bin/env python3
"""High-resolution tiles for room walls (wallpapers, wood cover, marble, granite) and skirting boards.
Wall tiles are 48x48 px, skirting 48x24 px (the game draws them 12 / 14 px wide, so about 4 art px per game px). All are tileable.
Each id gets V variants; the game repeats them and picks a variant and a mirroring per cell, like the port floors.
Writes res/art/OBJ_rt_<id>_<v>.png, registers them in res/art/index.json and writes src/cp/draw/RoomTiles.java (the catalogue)."""
import json, os, math
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
N = 48
def smooth(t): return t * t * (3 - 2 * t)
def noise(rng, w, h, cx, cy):
    """tileable value noise, cx x cy lattice cells across the tile"""
    g = rng.random((cy, cx)); ys = np.arange(h) * cy / h; xs = np.arange(w) * cx / w
    y0 = ys.astype(int); x0 = xs.astype(int); fy = smooth(ys - y0)[:, None]; fx = smooth(xs - x0)[None, :]
    y1 = (y0 + 1) % cy; x1 = (x0 + 1) % cx
    a = g[y0][:, x0]; b = g[y0][:, x1]; c = g[y1][:, x0]; d = g[y1][:, x1]
    return (a * (1 - fx) + b * fx) * (1 - fy) + (c * (1 - fx) + d * fx) * fy
def fbm(rng, w, h, cx, cy, oct=4):
    t = np.zeros((h, w)); amp = 1; tot = 0
    for o in range(oct): t += amp * noise(rng, w, h, cx * 2 ** o, cy * 2 ** o); tot += amp; amp *= 0.5
    return t / tot
def colour(base): return np.array(base[:3], dtype=float)
def img(a): return Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGB').convert('RGBA')
# ------------------------------------------------------------------ wood
_BASE = [(150, 108, 62)]; _MAPS = {}
def set_base(base): _BASE[0] = tuple(base[:3])
def _pick(base):
    lum = sum(base) / 3.0; r, g, b = base[:3]
    if lum < 70: return ['ebony_1']
    if lum < 100 and r > g + 20: return ['mahogany_1', 'mahogany_2']
    if lum < 110: return ['walnut_1', 'walnut_2']
    if lum < 165: return ['oak_1', 'oak_2', 'elm_1']
    return ['pine_1', 'pine_2', 'pine_3', 'pine_4']
def _map(name, kind='wood'):
    if (kind, name) not in _MAPS:
        a = np.asarray(Image.open(os.path.join(R, 'res/textures', kind, name + '.jpg')).convert('L').resize((512, 512), Image.LANCZOS), float)
        if np.abs(np.diff(a, axis=1)).mean() > np.abs(np.diff(a, axis=0)).mean(): a = np.rot90(a)         # grain along x
        _MAPS[(kind, name)] = np.ascontiguousarray(a)
    return _MAPS[(kind, name)]
def real_grain(rng, w, h, horizontal=True, kind='wood', names=None, zoom=7):
    """a w x h light-and-dark map cut from a real map (res/textures): grain along x when horizontal; about 0.5 +- 0.3"""
    names = names or _pick(_BASE[0]); m = _map(names[int(rng.integers(0, len(names)))], kind)
    ww, hh = (w, h) if horizontal else (h, w); cw, ch = min(512, int(ww * zoom)), min(512, int(hh * zoom))
    y0, x0 = int(rng.integers(0, 512 - ch + 1)), int(rng.integers(0, 512 - cw + 1))
    c = Image.fromarray(np.clip(m[y0:y0 + ch, x0:x0 + cw], 0, 255).astype(np.uint8)).resize((ww, hh), Image.LANCZOS); c = np.asarray(c, float)
    if ww > 8:                                                                                          # blend the left and right edges so the tile repeats
        f = np.minimum(np.arange(ww), np.arange(ww)[::-1])[None, :] / 6.0; f = np.clip(f, 0, 1); c = c * f + np.roll(c, ww // 2, 1) * (1 - f)
    det = c / max(1.0, c.mean()); g = np.clip(0.5 + 0.62 * (det - 1.0), 0.0, 1.0)
    return g if horizontal else g.T
def grain(rng, w, h, horizontal=True): return real_grain(rng, w, h, horizontal)
def planks(rng, base, rows=3, knots=0):
    set_base(base)
    w = h = N; out = np.zeros((h, w, 3)); ph = h // rows
    for r in range(rows):
        g = grain(rng, w, ph, True); k = 0.86 + rng.random() * 0.22
        plank = colour(base)[None, None, :] * (k * (0.8 + 0.4 * g))[..., None]
        plank = plank * np.linspace(1.0, 0.95, ph)[:, None, None]
        plank[0] *= 1.18; plank[1] *= 1.07; plank[-1] *= 0.55; plank[-2] *= 0.8
        jx = rng.integers(8, w - 8)
        plank[2:-1, jx] *= 0.55; plank[2:-1, (jx + 1) % w] *= 1.1
        for nx in (jx - 5, jx + 6):
            if 0 <= nx < w: plank[ph // 2, nx] *= 0.4
        out[r * ph:(r + 1) * ph] = plank
    for _ in range(knots):
        kx, ky = rng.integers(8, w - 8), rng.integers(6, h - 6)
        yy, xx = np.mgrid[0:h, 0:w]; d = np.hypot((xx - kx) / 1.8, yy - ky)
        out = out * np.where(d < 4, 0.62 + 0.38 * (d / 4) ** 0.7, 1.0)[..., None]
    return out
def vboards(rng, base, cols=4):
    set_base(base)
    w = h = N; out = np.zeros((h, w, 3)); bw = w // cols
    for c in range(cols):
        g = grain(rng, bw, h, False); k = 0.86 + rng.random() * 0.22
        b = colour(base)[None, None, :] * (k * (0.8 + 0.4 * g))[..., None]
        b[:, 0] *= 1.18; b[:, 1] *= 1.07; b[:, -1] *= 0.55; b[:, -2] *= 0.8
        out[:, c * bw:(c + 1) * bw] = b
    return out
def panel(rng, base, trim=None):
    set_base(base)
    w = h = N; yy, xx = np.mgrid[0:h, 0:w]; e = np.minimum(np.minimum(xx, yy), np.minimum(w - 1 - xx, h - 1 - yy))
    g = grain(rng, w, h, True); wood = colour(base)[None, None, :] * (0.88 + 0.24 * g)[..., None]
    out = wood.copy()
    frame = e < 6; mould = (e >= 6) & (e < 9); centre = e >= 9
    lit = ((xx < w / 2) & (xx <= yy)) | ((yy < h / 2) & (yy < xx))   # light from the top left
    out = np.where(frame[..., None], wood * np.where(lit, 1.12, 0.9)[..., None], out)
    out = np.where(mould[..., None], wood * np.where(lit, 0.62, 1.22)[..., None], out)
    out = np.where(centre[..., None], wood * 0.88 * (1 + 0.1 * np.where(lit, -1, 1)[..., None] * (e < 11)[..., None]), out)
    out[e == 0] *= 0.5
    if trim is not None:
        t = colour(trim); line = (e == 4) | (e == 5)
        out = np.where(line[..., None], t[None, None, :] * np.where(e == 4, 1.15, 0.8)[..., None], out)
        for cx, cy in ((9, 9), (w - 10, 9), (9, h - 10), (w - 10, h - 10)):
            d = np.hypot(xx - cx, yy - cy); out = np.where((d < 2.2)[..., None], t[None, None, :] * (1.2 - d / 4)[..., None], out)
    return out
# ------------------------------------------------------------------ stone
def marble(rng, base, vein, bright=1.0, w=N, h=N):
    f = fbm(rng, w, h, 2, 2, 4); out = colour(base)[None, None, :] * (bright * (0.9 + 0.2 * f))[..., None]
    yy, xx = np.mgrid[0:h, 0:w]
    for fa, fb, wid, strength in ((1, 1, 0.16, 0.9), (2, 1, 0.09, 0.6), (1, 2, 0.05, 0.45)):
        warp = fbm(rng, w, h, 3, 3, 4) * 2.4
        s = (xx / w * fa + yy / h * fb) * 2 * math.pi + warp * 2 * math.pi + rng.random() * 6
        v = np.abs(np.sin(s / 2)); m = np.clip(1 - v / wid, 0, 1) ** 1.5 * strength
        m = m * (0.6 + 0.8 * fbm(rng, w, h, 3, 3, 3))
        out = out * (1 - m[..., None]) + colour(vein)[None, None, :] * m[..., None]
    return out
def granite(rng, base, cols, w=N, h=N):
    f = fbm(rng, w, h, 4, 4, 4); out = colour(base)[None, None, :] * (0.82 + 0.3 * f)[..., None]
    for col, dens, size in ((cols[0], 0.14, 1), (cols[1], 0.10, 1), (cols[-1], 0.05, 2)):
        m = (rng.random((h, w)) < dens).astype(float)
        if size > 1: m = np.array(Image.fromarray((m * 255).astype(np.uint8)).filter(ImageFilter.MaxFilter(3))) / 255.0
        out = out * (1 - 0.8 * m[..., None]) + colour(col)[None, None, :] * 0.8 * m[..., None] * (0.8 + 0.4 * rng.random((h, w)))[..., None]
    return out
# ------------------------------------------------------------------ papers
S = 4   # supersampling for the motifs
def canvas(bg, noise_amt, rng):
    f = fbm(rng, N, N, 6, 6, 3); return colour(bg)[None, None, :] * (1 + (f - 0.5) * noise_amt)[..., None]
def to_big(a): return Image.fromarray(np.clip(np.kron(a, np.ones((S, S, 1))), 0, 255).astype(np.uint8), 'RGB')
def from_big(im): return np.array(im.resize((N, N), Image.LANCZOS)).astype(float)
def wrap_draw(draw_fn, big):
    d = ImageDraw.Draw(big); M = N * S
    for ox in (-M, 0, M):
        for oy in (-M, 0, M): draw_fn(d, ox, oy)
def tup(c, k): return tuple(max(0, min(255, int(v * k))) for v in c[:3])
def paper(rng, bg, fg, kind, fg2=None):
    base = canvas(bg, 0.10, rng); big = to_big(base); d = ImageDraw.Draw(big); M = N * S; f = tuple(fg)
    if kind == 'stripe':
        P = 12 * S
        for k in range(4):
            x0 = k * P
            d.rectangle([x0 + 2 * S, 0, x0 + 8 * S - 1, M], fill=f)
            d.rectangle([x0 + 2 * S, 0, x0 + 3 * S - 1, M], fill=tup(fg, 0.72)); d.rectangle([x0 + 7 * S, 0, x0 + 8 * S - 1, M], fill=tup(fg, 1.18))
            d.rectangle([x0 + 10 * S, 0, x0 + 10 * S + S // 2, M], fill=tup(bg, 0.86))
    elif kind == 'check':
        for i in range(4):
            for j in range(4):
                if (i + j) % 2 == 0: d.rectangle([i * M // 4, j * M // 4, (i + 1) * M // 4 - 1, (j + 1) * M // 4 - 1], fill=f)
        for i in range(5): d.line([i * M // 4, 0, i * M // 4, M], fill=tup(fg, 0.75), width=S // 2 + 1); d.line([0, i * M // 4, M, i * M // 4], fill=tup(fg, 0.75), width=S // 2 + 1)
    elif kind == 'dots':
        def dot(d, ox, oy):
            for cx, cy, r in ((M // 4, M // 4, 6), (3 * M // 4, 3 * M // 4, 6), (3 * M // 4, M // 4, 3), (M // 4, 3 * M // 4, 3)):
                d.ellipse([ox + cx - r * S, oy + cy - r * S, ox + cx + r * S, oy + cy + r * S], fill=f)
                d.ellipse([ox + cx - r * S * 0.6, oy + cy - r * S * 0.7, ox + cx - r * S * 0.1, oy + cy - r * S * 0.2], fill=tup(fg, 1.25))
        wrap_draw(dot, big)
    elif kind == 'damask':
        def motif(d, ox, oy):
            for cx, cy in ((M // 2, M // 2), (0, 0), (M, 0), (0, M), (M, M)):
                for sgn in (-1, 1):
                    pts = [(cx + sgn * 2 * S, cy - 18 * S), (cx + sgn * 12 * S, cy - 9 * S), (cx + sgn * 14 * S, cy), (cx + sgn * 8 * S, cy + 9 * S), (cx + sgn * 2 * S, cy + 3 * S)]
                    d.polygon([(ox + x, oy + y) for x, y in pts], fill=f)
                    d.ellipse([ox + cx + sgn * 14 * S - 4 * S, oy + cy - 18 * S - 4 * S, ox + cx + sgn * 14 * S + 4 * S, oy + cy - 18 * S + 4 * S], fill=f)
                d.polygon([(ox + cx, oy + cy - 22 * S), (ox + cx + 6 * S, oy + cy - 6 * S), (ox + cx, oy + cy + 12 * S), (ox + cx - 6 * S, oy + cy - 6 * S)], fill=tup(fg, 0.85))
                d.ellipse([ox + cx - 2 * S, oy + cy - 8 * S, ox + cx + 2 * S, oy + cy - 4 * S], fill=tuple(int(c) for c in bg))
        wrap_draw(motif, big)
    elif kind == 'floral':
        leaf = (110, 150, 96); gold = fg2 or (236, 200, 110)
        def rose(d, ox, oy):
            for cx, cy, s in ((M // 4, M // 4, 1.0), (3 * M // 4, 3 * M // 4, 0.85)):
                for a in range(5):
                    ang = a * 2 * math.pi / 5; px, py = cx + math.cos(ang) * 6 * S * s, cy + math.sin(ang) * 6 * S * s
                    d.ellipse([ox + px - 6 * S * s, oy + py - 6 * S * s, ox + px + 6 * S * s, oy + py + 6 * S * s], fill=f)
                d.ellipse([ox + cx - 4 * S * s, oy + cy - 4 * S * s, ox + cx + 4 * S * s, oy + cy + 4 * S * s], fill=tup(fg, 0.8)); d.ellipse([ox + cx - 2 * S * s, oy + cy - 2 * S * s, ox + cx + 2 * S * s, oy + cy + 2 * S * s], fill=gold)
                for sgn in (-1, 1): d.polygon([(ox + cx + sgn * 10 * S, oy + cy + 12 * S), (ox + cx + sgn * 22 * S, oy + cy + 8 * S), (ox + cx + sgn * 12 * S, oy + cy + 20 * S)], fill=leaf)
            for cx, cy in ((3 * M // 4, M // 4), (M // 4, 3 * M // 4)):
                d.ellipse([ox + cx - 3 * S, oy + cy - 3 * S, ox + cx + 3 * S, oy + cy + 3 * S], fill=gold)
        wrap_draw(rose, big)
    else:
        for i in range(6):
            for j in range(6):
                cx, cy = int((i + 0.5) * M / 6), int((j + 0.5) * M / 6); r = 2 * S; d.polygon([(cx, cy - r), (cx + r, cy), (cx, cy + r), (cx - r, cy)], fill=f)
    return from_big(big)
# ------------------------------------------------------------------ skirting (48 x 24)
SW, SH = 48, 24
def profile(h, cap=1.2):
    y = np.arange(h) / h; k = 1.0 + 0.2 * np.sin(y * math.pi * 3 + 0.4); k[: h // 8] = cap; k[h // 8: h // 6] = 0.78; k[-h // 8:] = 0.66; k[-1] = 0.5
    return k
def skirt_wood(rng, base, w=SW, h=SH):
    set_base(base)
    g = grain(rng, w, h, True); return colour(base)[None, None, :] * ((0.86 + 0.28 * g) * profile(h)[:, None])[..., None]
def skirt_gold(rng, base, gold):
    a = skirt_wood(rng, base); g = colour(gold)
    for y, k in ((1, 1.2), (2, 0.9), (3, 0.6), (SH - 5, 1.2), (SH - 4, 0.9), (SH - 3, 0.6)): a[y] = g * k
    for x in range(3, SW, 8):
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                if abs(dx) + abs(dy) <= 2: a[SH // 2 + dy, (x + dx) % SW] = g * (1.15 - 0.1 * (abs(dx) + abs(dy)))
    return a
def skirt_carved(rng, base):
    a = skirt_wood(rng, base); c = colour(base); yy, xx = np.mgrid[0:SH, 0:SW]
    zig = np.abs(((xx % 8) - 4)) + 7; band = ((yy > 5) & (yy < SH - 6))[..., None]
    a = np.where((np.abs(yy - zig - 2) < 1.2)[..., None] & band, c * 0.35, a)
    a = np.where((np.abs(yy - zig - 3.5) < 0.9)[..., None] & band, c * 1.35, a)
    for cx in (12, 36):
        d = np.abs(xx - cx) + np.abs(yy - SH // 2)
        a = np.where(((d >= 6) & (d < 8))[..., None], c * 0.3, a); a = np.where((d < 6)[..., None], c * (0.55 + 0.1 * d[..., None]), a)
        a = np.where((d < 2)[..., None], c * 1.45, a)
    return a
def skirt_stone(rng, base, vein, kind):
    a = marble(rng, base, vein, 1.0, SW, SH) if kind == 'marble' else granite(rng, base, vein, SW, SH)
    return a * (profile(SH, 1.25) * 0.9 + 0.1)[:, None, None]
def skirt_metal(rng, base):
    c = colour(base); f = real_grain(rng, SW, SH, True, 'metal', ['brass_1'] if base[0] > 150 else ['iron_2', 'iron_1'], 5); a = c[None, None, :] * ((0.9 + 0.2 * f) * profile(SH, 1.3)[:, None])[..., None]
    yy, xx = np.mgrid[0:SH, 0:SW]
    for cx in (6, 18, 30, 42):
        d = np.hypot(xx - cx, yy - SH // 2); a = np.where((d < 3)[..., None], c * (0.7 + 0.8 * np.clip(1 - np.hypot(xx - cx + 1, yy - SH // 2 + 1) / 3, 0, 1))[..., None], a)
        a = np.where(((d >= 3) & (d < 4))[..., None], c * 0.45, a)
    return a

# ------------------------------------------------------------------ real marble (the user's CC0 texture maps, res/textures/stone)
def seamless(a):
    """make a tile repeat without a seam: cross-fade it with itself shifted by half"""
    h, w = a.shape[:2]; wy = (0.5 - 0.5 * np.cos(2 * np.pi * np.arange(h) / h))[:, None, None]; wx = (0.5 - 0.5 * np.cos(2 * np.pi * np.arange(w) / w))[None, :, None]
    b = np.roll(np.roll(a, h // 2, 0), w // 2, 1); m = wy * wx * 0 + np.minimum(np.sin(np.pi * np.arange(h) / h)[:, None, None], 1) ** 0 * 0
    ax = a * (1 - wx) + np.roll(a, w // 2, 1) * wx; return ax * (1 - wy) + np.roll(ax, h // 2, 0) * wy
def real_marble(name, w, h, k, span=1.0):
    """the marble maps tile by themselves: shrink the whole map to one tile, shifted and mirrored a little differently for each variant"""
    im = Image.open(os.path.join(R, 'res/textures/stone', name + '.jpg')).convert('RGB').resize((N, N), Image.LANCZOS); a = np.asarray(im, float)
    rng = np.random.default_rng(900 + k); a = np.roll(np.roll(a, int(rng.integers(0, N)), 0), int(rng.integers(0, N)), 1)
    if k % 2: a = a[:, ::-1]
    if k % 3 == 2: a = a[::-1]
    return a[:h, :w]
def skirt_real(name, k):
    return real_marble(name, SW, SH, k, 0.22) * (profile(SH, 1.25) * 0.9 + 0.1)[:, None, None]
# ------------------------------------------------------------------ build
OUT = []
HI_IDS = ('wood_', 'board_', 'panel_', 'skirt_pine', 'skirt_oak', 'skirt_mahogany', 'skirt_ebony', 'skirt_ironwood', 'skirt_brass', 'skirt_iron')
def hires(a, seed):
    """the wood tiles are saved at twice the size (the index keeps the logical size): the design is smoothed up, then the fine grain of a real map is laid over it"""
    h, w = a.shape[:2]; big = np.asarray(Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).resize((w * 2, h * 2), Image.BICUBIC), float)
    rng = np.random.default_rng(seed); g = real_grain(rng, w * 2, h * 2, True, 'wood', None, 3.5) if True else None
    from scipy.ndimage import gaussian_filter
    det = g - gaussian_filter(g, 2.0); return big * (1 + 0.55 * det[..., None])
def save(i, name, kind, arrs):
    if i.startswith(HI_IDS):
        set_base(tuple(np.clip(arrs[0].reshape(-1, 3).mean(0), 0, 255))); hi = [hires(a, 77 + k) for k, a in enumerate(arrs)]
    else: hi = arrs
    for v, a in enumerate(hi): img(a).save(os.path.join(R, 'res/art', 'OBJ_rt_%s_%d.png' % (i, v)))
    avg = [int(np.mean([np.clip(a[..., c], 0, 255).mean() for a in arrs])) for c in range(3)]
    OUT.append((i, name, kind, len(arrs), avg, (arrs[0].shape[1], arrs[0].shape[0])))
def V(f, n=4, seed=1): return [f(np.random.default_rng(seed * 1000 + k)) for k in range(n)]
save('paper_cream', 'Cream lattice paper', 'wall', V(lambda r: paper(r, (232, 222, 196), (214, 202, 176), 'lattice'), 2))
save('paper_green', 'Green striped paper', 'wall', V(lambda r: paper(r, (200, 214, 170), (128, 164, 112), 'stripe'), 2))
save('paper_red', 'Red striped paper', 'wall', V(lambda r: paper(r, (228, 208, 180), (170, 70, 64), 'stripe'), 2))
save('paper_damask', 'Blue damask paper', 'wall', V(lambda r: paper(r, (150, 170, 204), (96, 120, 168), 'damask'), 2))
save('paper_floral', 'Rose floral paper', 'wall', V(lambda r: paper(r, (232, 214, 196), (198, 100, 116), 'floral', (236, 200, 110)), 2))
save('paper_check', 'Brown check paper', 'wall', V(lambda r: paper(r, (204, 174, 130), (150, 112, 76), 'check'), 2))
save('paper_dots', 'Ochre dotted paper', 'wall', V(lambda r: paper(r, (222, 200, 152), (176, 130, 60), 'dots'), 2))
for i, n, b, kn in (('oak', 'Oak planking', (150, 108, 62), 1), ('mahogany', 'Mahogany planking', (112, 52, 36), 0), ('teak', 'Teak planking', (176, 132, 70), 0), ('pine', 'Pale pine planking', (212, 176, 120), 2), ('ebony', 'Ebony planking', (58, 44, 40), 0), ('ironwood', 'Ironwood planking', (92, 62, 48), 0)):
    save('wood_' + i, n, 'wall', V(lambda r, b=b, kn=kn: planks(r, b, 3, kn), 4, 7))
for i, n, b in (('oak', 'Oak boards (upright)', (150, 108, 62)), ('pine', 'Pine boards (upright)', (212, 176, 120)), ('mahogany', 'Mahogany boards (upright)', (112, 52, 36))):
    save('board_' + i, n, 'wall', V(lambda r, b=b: vboards(r, b), 4, 9))
for i, n, b, t in (('oak', 'Oak wainscot panels', (150, 108, 62), None), ('mahogany', 'Mahogany wainscot panels', (112, 52, 36), None), ('ironwood_gilt', 'Ironwood panels, gold trim', (92, 62, 48), (214, 176, 70)), ('ebony_gilt', 'Ebony panels, gold trim', (58, 44, 40), (214, 176, 70)), ('teak_brass', 'Teak panels, brass trim', (176, 132, 70), (190, 150, 60))):
    save('panel_' + i, n, 'wall', V(lambda r, b=b, t=t: panel(r, b, t), 2, 11))
LUX = ' (ultra-luxury: very rare on ships)'
for i, n, tx in (('white', 'White marble wall', 'marble_white_1'), ('black', 'Black marble wall', 'marble_black_1'), ('green', 'Green marble wall', 'marble_green_1'), ('golden', 'Golden marble wall', 'marble_golden_1'), ('veined', 'Dark veined marble wall', 'marble_dark_veined_1')):
    save('marble_' + i, n + LUX, 'wall', [real_marble(tx, N, N, k, 0.34) for k in range(6)])
save('marble_rose', 'Rose marble wall' + LUX, 'wall', V(lambda r: marble(r, (218, 172, 166), (130, 78, 82)), 6, 27))
def sk(i, n, arrs): save('skirt_' + i, n, 'skirt', arrs)
sk('pine', 'Pine skirting', V(lambda r: skirt_wood(r, (212, 176, 120)), 3, 41))
sk('oak', 'Oak skirting', V(lambda r: skirt_wood(r, (150, 108, 62)), 3, 43))
sk('mahogany', 'Mahogany skirting', V(lambda r: skirt_wood(r, (112, 52, 36)), 3, 45))
sk('ebony', 'Ebony skirting', V(lambda r: skirt_wood(r, (58, 44, 40)), 3, 47))
sk('ironwood', 'Ironwood skirting', V(lambda r: skirt_wood(r, (92, 62, 48)), 3, 49))
sk('ironwood_carved', 'Carved ironwood skirting (voodoo)', V(lambda r: skirt_carved(r, (92, 62, 48)), 2, 51))
sk('oak_gilt', 'Oak skirting, gold trim', V(lambda r: skirt_gold(r, (150, 108, 62), (222, 184, 78)), 2, 53))
sk('ebony_gilt', 'Ebony skirting, gold trim', V(lambda r: skirt_gold(r, (58, 44, 40), (222, 184, 78)), 2, 55))
for i, n, tx in (('white', 'White marble skirting', 'marble_white_1'), ('black', 'Black marble skirting', 'marble_black_1'), ('green', 'Green marble skirting', 'marble_green_1'), ('golden', 'Golden marble skirting', 'marble_golden_1'), ('veined', 'Dark veined marble skirting', 'marble_dark_veined_1')):
    sk('marble_' + i, n, [skirt_real(tx, k) for k in range(4)])
sk('granite', 'Granite skirting', V(lambda r: skirt_stone(r, (128, 128, 130), [(50, 50, 56), (206, 206, 210)], 'granite'), 4, 61))
sk('iron', 'Riveted iron skirting', V(lambda r: skirt_metal(r, (100, 104, 114)), 2, 63))
sk('brass', 'Brass skirting', V(lambda r: skirt_metal(r, (200, 160, 72)), 2, 65))
p = os.path.join(R, 'res/art/index.json'); ix = json.load(open(p)); tgt = ix['OBJ_ART']
for i, n, kind, nv, avg, sz in OUT:
    for v in range(nv): tgt['RT_%s_%d' % (i, v)] = {"w": sz[0], "h": sz[1], "ox": 0.0, "oy": 0.0, "file": "OBJ_rt_%s_%d.png" % (i, v)}
json.dump(ix, open(p, 'w'), indent=1)
j = ['package cp.draw;', '', '/** Generated by tools/make_room_tiles.py: the room wall covers and skirting boards. {id, name, kind, variants, avg r, g, b} */', 'public final class RoomTiles {', '  private RoomTiles() {}', '  public static final String[][] ALL = {']
j += ['    { "%s", "%s", "%s", "%d", "%d", "%d", "%d" },' % (i, n, k, nv, a[0], a[1], a[2]) for i, n, k, nv, a, sz in OUT]
j += ['  };', '}', '']
open(os.path.join(R, 'src/cp/draw/RoomTiles.java'), 'w').write('\n'.join(j))
print(len(OUT), 'tile sets')
