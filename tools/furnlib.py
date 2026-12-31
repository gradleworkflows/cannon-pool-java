#!/usr/bin/env python3
"""Toolkit to draw front-view furniture sprites with real textures (wood grain, brass, cloth, leather, rush, canvas, rope).
Coordinates are in game px (28.2 px = 1 m); a Canvas turns them into a sprite PX output pixels per game px (supersampled SS times)."""
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
PX = 18          # output pixels per game px
SS = 2           # supersampling
K = PX * SS      # internal pixels per game px

def smooth(rng, w, h, cx, cy):
    """smooth value noise w x h with cx x cy random cells"""
    g = rng.random((max(2, cy + 1), max(2, cx + 1))).astype(np.float32)
    return np.asarray(Image.fromarray(g, 'F').resize((w, h), Image.BICUBIC), dtype=np.float32)

WOODS = {   # (stops of the colour ramp from dark to light)
    'mahogany': [(0.0, (46, 18, 10)), (0.3, (92, 38, 20)), (0.6, (134, 62, 32)), (0.85, (170, 90, 48)), (1.0, (196, 118, 66))],
    'walnut':   [(0.0, (34, 22, 14)), (0.3, (70, 44, 26)), (0.6, (104, 68, 40)), (0.85, (140, 96, 58)), (1.0, (168, 122, 78))],
    'oak':      [(0.0, (62, 42, 22)), (0.3, (112, 80, 42)), (0.6, (154, 116, 68)), (0.85, (190, 150, 94)), (1.0, (212, 176, 120))],
    'pine':     [(0.0, (92, 62, 30)), (0.3, (150, 106, 56)), (0.6, (192, 146, 84)), (0.85, (218, 176, 112)), (1.0, (232, 198, 140))],
    'elm':      [(0.0, (52, 34, 20)), (0.3, (98, 64, 36)), (0.6, (138, 96, 56)), (0.85, (172, 128, 80)), (1.0, (196, 156, 104))],
    'teak':     [(0.0, (60, 40, 18)), (0.3, (116, 78, 34)), (0.6, (158, 112, 54)), (0.85, (190, 144, 76)), (1.0, (210, 168, 98))],
    'ebony':    [(0.0, (14, 12, 12)), (0.5, (30, 26, 24)), (1.0, (58, 50, 44))],
}
def ramp(v, stops):
    out = np.zeros(v.shape + (3,), np.float32)
    for (a, ca), (b, cb) in zip(stops, stops[1:]):
        m = (v >= a) & (v <= b); t = ((v - a) / (b - a))[..., None]; out = np.where(m[..., None], np.array(ca, np.float32) + (np.array(cb, np.float32) - np.array(ca, np.float32)) * t, out)
    return out

import glob, os
TEXDIR = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), 'res', 'textures')
_tc = {}
def tex_file(kind, name, pick):
    fs = sorted(glob.glob(os.path.join(TEXDIR, kind, name + '*.*')))
    fs = [f for f in fs if f.lower().endswith(('.jpg', '.jpeg', '.png'))]
    return fs[pick % len(fs)] if fs else None
def tex_fill(kind, name, rng, w, h, scale=1.0, vert=False, pick=0):
    """w x h pixels of a real texture map (tiled, random offset), or None when none is in res/textures"""
    f = tex_file(kind, name, pick)
    if f is None: return None
    if f not in _tc: _tc[f] = np.asarray(Image.open(f).convert('RGB'), np.float32)
    t = _tc[f]; th, tw = t.shape[:2]; k = max(1, int(round(K * 6 * scale / tw * 1.0 * tw / 1.0 / K)))  # tile scale: texture ~ 6 game px wide
    sz = max(8, int(K * 28 * scale)); im = Image.fromarray(t.astype(np.uint8)).resize((sz, int(sz * th / tw)), Image.LANCZOS); t = np.asarray(im, np.float32); th, tw = t.shape[:2]
    oy, ox = int(rng.random() * th), int(rng.random() * tw); ys = (np.arange(h) + oy) % th; xs = (np.arange(w) + ox) % tw
    out = t[ys][:, xs]
    return out
import colorsys
LOOKS = [   # look 0 is the default art; 1.. : wood map (species -> species), hue turn of cloth and leather (degrees), texture pick offset
    {'name': 'Default', 'wood': {}, 'hue': 0, 'pick': 0},
    {'name': 'Pine and oak', 'wood': {'oak': 'pine', 'mahogany': 'oak', 'walnut': 'oak', 'elm': 'pine', 'teak': 'pine', 'ebony': 'walnut'}, 'hue': 20, 'pick': 1},
    {'name': 'Dark walnut', 'wood': {'oak': 'walnut', 'mahogany': 'walnut', 'pine': 'walnut', 'elm': 'walnut', 'teak': 'walnut'}, 'hue': -15, 'pick': 1},
    {'name': 'Mahogany', 'wood': {'oak': 'mahogany', 'pine': 'mahogany', 'walnut': 'mahogany', 'elm': 'mahogany', 'teak': 'mahogany'}, 'hue': 8, 'pick': 1},
    {'name': 'Old weathered', 'wood': {'oak': 'weathered', 'pine': 'weathered', 'walnut': 'weathered', 'elm': 'weathered', 'teak': 'weathered', 'mahogany': 'weathered'}, 'hue': 45, 'pick': 0},
    {'name': 'Elm and teak', 'wood': {'oak': 'elm', 'pine': 'teak', 'walnut': 'elm', 'mahogany': 'teak', 'teak': 'elm'}, 'hue': -8, 'pick': 2}]
LOOK = LOOKS[0]
def set_look(k):
    global LOOK; LOOK = LOOKS[k]
def hue_shift(col):
    if LOOK['hue'] == 0: return col
    r, g, b = [c / 255.0 for c in col[:3]]; h, l, sat = colorsys.rgb_to_hls(r, g, b); h = (h + LOOK['hue'] / 360.0) % 1.0
    return tuple(int(c * 255) for c in colorsys.hls_to_rgb(h, l, sat))
class Canvas:
    def __init__(self, wg, hg, seed=1):
        self.wg, self.hg = wg, hg; self.W, self.H = int(round(wg * K)), int(round(hg * K))
        self.rgb = np.zeros((self.H, self.W, 3), np.float32); self.a = np.zeros((self.H, self.W), np.float32); self.rng = np.random.default_rng(seed); self.pick = int(seed) * 7 + int(seed) // 3 + LOOK['pick']     # one real texture per piece of furniture (all its parts match)
    # ---- masks
    def mask(self, fn):
        im = Image.new('L', (self.W, self.H), 0); fn(ImageDraw.Draw(im), K); return im
    def box(self, x0, y0, x1, y1, r=0):
        return self.mask(lambda d, k: d.rounded_rectangle([x0 * k, y0 * k, x1 * k, y1 * k], radius=r * k, fill=255) if r else d.rectangle([x0 * k, y0 * k, x1 * k, y1 * k], fill=255))
    def poly(self, pts):
        return self.mask(lambda d, k: d.polygon([(x * k, y * k) for x, y in pts], fill=255))
    def ell(self, x0, y0, x1, y1):
        return self.mask(lambda d, k: d.ellipse([x0 * k, y0 * k, x1 * k, y1 * k], fill=255))
    def turned(self, cx, y0, y1, prof):
        """a lathe-turned piece: prof = [(t 0..1 along the length, half width game px)]; vertical"""
        n = 60; pts = []
        for i in range(n + 1):
            t = i / n; w = np.interp(t, [p[0] for p in prof], [p[1] for p in prof]); pts.append((cx - w, y0 + (y1 - y0) * t))
        for i in range(n, -1, -1):
            t = i / n; w = np.interp(t, [p[0] for p in prof], [p[1] for p in prof]); pts.append((cx + w, y0 + (y1 - y0) * t))
        return self.poly(pts)
    def line(self, x0, y0, x1, y1, w):
        return self.mask(lambda d, k: d.line([(x0 * k, y0 * k), (x1 * k, y1 * k)], fill=255, width=max(1, int(w * k))))
    # ---- textures
    def wood(self, bb, sp='mahogany', vert=False, tone=1.0, seed=None):
        sp = LOOK['wood'].get(sp, sp)
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; rng = self.rng if seed is None else np.random.default_rng(seed)
        if vert: w, h = h, w
        real = tex_fill('wood', sp, rng, w, h, 1.0, False, self.pick)
        if real is not None:
            real = np.clip(real * tone, 0, 255); return np.transpose(real, (1, 0, 2)) if vert else real
        # grain runs along the long axis (x in the working frame)
        warp = smooth(rng, w, h, 5, 4) * 0.8
        rings = np.sin((np.arange(h, dtype=np.float32)[:, None] * 0.07 + warp * 7.0 + smooth(rng, w, h, 3, 2) * 2.5)) * 0.5 + 0.5
        streak = smooth(rng, w, h, 4, max(12, h // 6)) * 0.55 + smooth(rng, w, h, 9, max(30, h // 2)) * 0.3 + smooth(rng, w, h, 3, 3) * 0.25
        v = 0.5 * streak + 0.28 * rings + 0.22 * smooth(rng, w, h, 2, 2)
        pores = (rng.random((h, w)) < 0.004).astype(np.float32); pores = np.asarray(Image.fromarray(pores).filter(ImageFilter.GaussianBlur(0.6)), dtype=np.float32) if False else pores
        pr = Image.fromarray((pores * 255).astype(np.uint8)).resize((w, h)); pr = np.asarray(pr.filter(ImageFilter.BoxBlur(1)), dtype=np.float32) / 255
        pr2 = np.asarray(Image.fromarray((rng.random((max(2, h // 3), max(2, w // 9))) < 0.03).astype(np.uint8) * 255).resize((w, h), Image.BILINEAR), dtype=np.float32) / 255
        v = np.clip((v - 0.28) * 1.2 * tone * 0.85 - 0.35 * pr2 * 0.8 - 0.1 * pr, 0, 1)
        t = ramp(v, WOODS[sp])
        if vert: t = np.transpose(t, (1, 0, 2))
        return t
    def _tint(self, kind, name, bb, col, scale):
        col = hue_shift(col)
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0
        real = tex_fill(kind, name, self.rng, w, h, scale, False, self.pick)
        if real is None: return None
        lum = real.mean(axis=2); det = np.clip(lum / max(1.0, lum.mean()), 0.45, 1.7)
        return np.array(col, np.float32)[None, None, :] * (0.55 + 0.45 * det[..., None])
    def fabric(self, bb, name, col=None, scale=0.5, contrast=1.6, hue=0.0):
        """a real cloth map (res/textures/cloth/<name>.jpg). col=None keeps its own colours (plaid, gingham, knit); else it is recoloured to col keeping the weave light and dark."""
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0
        f = tex_file('cloth', name, 0)
        if f is None: return self.cloth(bb, col or (180, 170, 150))
        real = tex_fill('cloth', name, self.rng, w, h, scale, False, 0)
        if col is None:
            if hue:
                import colorsys
                v = real / 255.0; mx = v.max(axis=2); mn = v.min(axis=2); d = mx - mn + 1e-6
                r, g, b = v[..., 0], v[..., 1], v[..., 2]
                hh = np.where(mx == r, ((g - b) / d) % 6, np.where(mx == g, (b - r) / d + 2, (r - g) / d + 4)) / 6.0; hh = (hh + hue / 360.0) % 1.0
                ss = d / (mx + 1e-6); i = np.floor(hh * 6).astype(int) % 6; ff = hh * 6 - np.floor(hh * 6); p_ = mx * (1 - ss); q = mx * (1 - ff * ss); t = mx * (1 - (1 - ff) * ss)
                out = np.zeros_like(v); 
                for k, (a_, b_, c_) in enumerate([(mx, t, p_), (q, mx, p_), (p_, mx, t), (p_, q, mx), (t, p_, mx), (mx, p_, q)]):
                    m = (i == k); out[..., 0] = np.where(m, a_, out[..., 0]); out[..., 1] = np.where(m, b_, out[..., 1]); out[..., 2] = np.where(m, c_, out[..., 2])
                return out * 255.0
            return real
        lum = real.mean(axis=2); det = np.clip(lum / max(1.0, lum.mean()), 0.2, 2.2)
        return np.clip(np.array(col, np.float32)[None, None, :] * (1 + (det[..., None] - 1) * contrast), 0, 255)
    def cloth(self, bb, col, weave=3.0, stripe=None):
        col = hue_shift(col)
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; rng = self.rng
        base = self.fabric(bb, ('linen_1', 'knit_1', 'wool_1')[self.pick % 3] if sum(col) > 520 else ('wool_1', 'twill_1', 'canvas_1')[self.pick % 3], col, 0.4, 1.5)
        if base is not None:
            if stripe is not None:
                sc, per, wd = stripe; xs = np.arange(w, dtype=np.float32)[None, :]; m = (np.mod(xs, per * K) < wd * K)[..., None]
                alt = self.fabric(bb, 'wool_1', sc, 0.4, 1.5); base = np.where(m, alt, base)
            return base
        xs = np.arange(w, dtype=np.float32)[None, :]; ys = np.arange(h, dtype=np.float32)[:, None]
        wv = 0.5 + 0.22 * np.sin(xs * (2 * np.pi / (K * 0.06 * weave))) * np.sin(ys * (2 * np.pi / (K * 0.06 * weave))) + 0.12 * (smooth(rng, w, h, 40, 40) - 0.5)
        t = np.array(col, np.float32)[None, None, :] * (0.62 + 0.7 * wv[..., None])
        if stripe is not None:
            sc, per, wd = stripe; m = (np.mod(xs, per * K) < wd * K)[..., None]; t = np.where(m, np.array(sc, np.float32)[None, None, :] * (0.62 + 0.7 * wv[..., None]), t)
        return t
    def leather(self, bb, col):
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; rng = self.rng
        t = self._tint('leather', 'leather', bb, col, 0.5)
        if t is not None: return t
        n = smooth(rng, w, h, int(w / (K * 0.35)) + 2, int(h / (K * 0.35)) + 2) * 0.5 + smooth(rng, w, h, int(w / (K * 0.12)) + 2, int(h / (K * 0.12)) + 2) * 0.5
        return np.array(col, np.float32)[None, None, :] * (0.7 + 0.5 * n[..., None])
    def rush(self, bb, vert=False):
        """woven rush / cane seat"""
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; rng = self.rng; xs = np.arange(w, dtype=np.float32)[None, :]; ys = np.arange(h, dtype=np.float32)[:, None]; p = K * 0.34
        real = tex_fill('rush', 'cane' if self.pick % 2 else 'rush', rng, w, h, 0.45, False, self.pick)
        if real is not None: return real
        a = (np.sin((xs + ys) * 2 * np.pi / p) * 0.5 + 0.5); b = (np.sin((xs - ys) * 2 * np.pi / p) * 0.5 + 0.5); chk = ((np.floor((xs + ys) / p) + np.floor((xs - ys) / p)) % 2)
        v = np.where(chk > 0, a, b) * 0.5 + 0.5 * smooth(rng, w, h, 24, 24); v = np.clip(v, 0, 1)
        return ramp(v, [(0.0, (92, 66, 28)), (0.5, (170, 132, 66)), (1.0, (222, 188, 112))])
    def brass_tex(self, bb):
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; rng = self.rng
        real = tex_fill('metal', 'brass', rng, w, h, 0.5, False, self.pick)
        if real is not None: return real
        v = np.clip(0.55 + 0.25 * (smooth(rng, w, h, 3, max(8, h // 3)) - 0.5) + 0.2 * (smooth(rng, w, h, 14, 14) - 0.5), 0, 1)
        return ramp(v, [(0.0, (60, 38, 14)), (0.3, (120, 82, 30)), (0.55, (184, 138, 52)), (0.8, (228, 186, 88)), (1.0, (255, 238, 184))])
    def gold_tex(self, bb):
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; rng = self.rng
        real = tex_fill('metal', 'gold', rng, w, h, 0.5, False, self.pick)
        if real is not None: return np.clip(real * (0.8 + 0.4 * smooth(rng, w, h, 5, 5))[..., None], 0, 255)
        return self.brass_tex(bb)
    def iron_tex(self, bb):
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; rng = self.rng
        real = tex_fill('metal', 'iron', rng, w, h, 0.5, False, self.pick)
        if real is not None: return real
        v = np.clip(0.4 + 0.5 * (smooth(rng, w, h, 20, 20) - 0.5) + 0.2 * (rng.random((h, w)) - 0.5), 0, 1)
        return ramp(v, [(0.0, (14, 14, 16)), (0.5, (44, 44, 48)), (1.0, (92, 92, 98))])
    def flat(self, bb, col, var=0.08):
        x0, y0, x1, y1 = bb; w, h = x1 - x0, y1 - y0; return np.array(col, np.float32)[None, None, :] * (1 - var / 2 + var * smooth(self.rng, w, h, 12, 12))[..., None]
    # ---- compositing
    def put(self, m, texfn, bevel=1.0, shadow=0.0, cyl=None, edge=0.0, glow=0.0):
        """paint mask m with a texture: texfn(bbox) -> array; bevel: lit edge strength; shadow: how dark a soft shadow the part casts on what is behind it;
        cyl: (x0,x1) across which to shade like a cylinder"""
        a = np.asarray(m, np.float32) / 255.0; ys, xs = np.nonzero(a > 0.01)
        if len(ys) == 0: return
        x0, x1, y0, y1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1; bb = (x0, y0, x1, y1); tex = texfn(bb) if callable(texfn) else texfn
        sub = a[y0:y1, x0:x1]
        if sub.shape[0] < 3 or sub.shape[1] < 3: return
        if shadow > 0:
            pad = int(K * 1.6); big = Image.fromarray((np.asarray(m) ).astype(np.uint8)).filter(ImageFilter.GaussianBlur(K * 0.55))
            sh = np.asarray(big, np.float32) / 255.0; sh = np.roll(np.roll(sh, int(K * 0.5), 0), int(K * 0.25), 1) * shadow
            self.rgb *= (1 - sh * (self.a > 0.05))[..., None]
        im8 = Image.fromarray((sub * 255).astype(np.uint8))
        bl = np.asarray(im8.filter(ImageFilter.GaussianBlur(K * 0.28 * bevel + 0.01)), np.float32) / 255.0
        b2 = np.asarray(im8.filter(ImageFilter.GaussianBlur(K * 0.07 * max(bevel, 0.4) + 0.01)), np.float32) / 255.0
        gy, gx = np.gradient(bl); gy2, gx2 = np.gradient(b2)
        lit = np.clip(1 + (-gx * 0.45 - gy * 0.6) * K * 0.5 * bevel + (-gx2 * 0.5 - gy2 * 0.8) * K * 0.2 * bevel, 0.5, 1.4)    # a soft roundness plus a crisp edge that catches the light
        ine = np.clip(bl * 1.6, 0, 1)                      # darker towards the very edge (rounded)
        sh2 = lit * (0.82 + 0.18 * ine)
        if cyl is not None:
            cx0, cx1 = cyl; xx = np.linspace(0, 1, x1 - x0)[None, :]; sh2 = sh2 * (0.7 + 0.5 * np.exp(-((xx - 0.33) / 0.22) ** 2) - 0.25 * np.clip((xx - 0.7) / 0.3, 0, 1))
        col = np.clip(tex * sh2[..., None], 0, 255)
        nm = getattr(texfn, '__name__', ''); spec = 0.7 if nm in ('brass_tex', 'gold_tex') else 0.3 if nm == 'iron_tex' else 0.0
        if spec:                                           # a bright glint on the metal where the surface faces the light
            g = np.clip((-gx2 * 0.7 - gy2 * 1.0) * K * 0.35 * max(bevel, 0.6), 0, 1) ** 1.4
            col = np.clip(col + (g * 255 * spec)[..., None] * np.array([1.0, 0.92, 0.7])[None, None, :], 0, 255)
        al = self.a[y0:y1, x0:x1]; na = sub + al * (1 - sub)
        self.rgb[y0:y1, x0:x1] = np.where(sub[..., None] > 0, col * sub[..., None] + self.rgb[y0:y1, x0:x1] * (1 - sub[..., None]), self.rgb[y0:y1, x0:x1])
        self.a[y0:y1, x0:x1] = na
    def wood_part(self, m, sp, vert=False, **kw):
        self.put(m, lambda bb: self.wood(bb, sp, vert), **kw)
    def image(self):
        out = np.concatenate([np.clip(self.rgb, 0, 255), np.clip(self.a, 0, 1)[..., None] * 255], axis=2).astype(np.uint8)
        im = Image.fromarray(out, 'RGBA').resize((int(round(self.wg * PX)), int(round(self.hg * PX))), Image.LANCZOS)
        return im.filter(ImageFilter.UnsharpMask(radius=1.4, percent=55, threshold=2))

def brass_fitting(cv, x, y, w, h, kind='pull'):
    """a small brass piece: a drop pull (kind='pull'), a keyhole plate, a corner cap, a hinge"""
    if kind == 'pull':
        cv.put(cv.ell(x - w / 2, y - h / 2, x + w / 2, y + h / 2), cv.brass_tex, bevel=1.4, shadow=0.5)
        cv.put(cv.box(x - w * 0.75, y + h * 0.2, x + w * 0.75, y + h * 0.7, 0.25), cv.brass_tex, bevel=1.0, shadow=0.35)
    elif kind == 'plate':
        cv.put(cv.box(x - w / 2, y - h / 2, x + w / 2, y + h / 2, min(w, h) * 0.3), cv.brass_tex, bevel=1.2, shadow=0.4)
        cv.put(cv.ell(x - w * 0.12, y - h * 0.2, x + w * 0.12, y + h * 0.1), lambda bb: cv.flat(bb, (12, 8, 6), 0.1), bevel=0.2)
    elif kind == 'rect':
        cv.put(cv.box(x - w / 2, y - h / 2, x + w / 2, y + h / 2, 0.2), cv.brass_tex, bevel=1.2, shadow=0.4)
