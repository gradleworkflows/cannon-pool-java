"""Soft effect pictures for the weapon wiki's animation (smoke, muzzle flash, sparks, powder, a lead ball, a ramrod, a cap, a glow). Made with noise and shading so that they do not look like flat vector shapes.
build(res_dir) writes res/art/GUI_fx_*.png and returns the GUI_ART entries."""
import numpy as np, cv2
from PIL import Image

def fbm(h, w, seed, octaves=5, base=4):
    r = np.random.RandomState(seed); out = np.zeros((h, w), np.float32); amp = 1.0; tot = 0
    for o in range(octaves):
        n = base * 2 ** o; g = r.rand(n, n).astype(np.float32)
        out += amp * cv2.resize(g, (w, h), interpolation=cv2.INTER_CUBIC); tot += amp; amp *= 0.5
    out /= tot; return (out - out.min()) / (out.max() - out.min() + 1e-6)

def save(res, name, rgba):
    Image.fromarray(np.clip(rgba, 0, 255).astype(np.uint8), 'RGBA').save(f'{res}/GUI_fx_{name}.png'); return dict(w=rgba.shape[1], h=rgba.shape[0], file=f'GUI_fx_{name}.png')

def radial(n):
    y, x = np.mgrid[0:n, 0:n].astype(np.float32); c = (n - 1) / 2; return np.hypot(x - c, y - c) / c

def smoke(n, seed):
    r = radial(n); f = fbm(n, n, seed); fall = np.clip(1 - r, 0, 1) ** 1.3
    a = np.clip((f * 1.5 - 0.35) * fall * 1.6, 0, 1) ** 1.2
    shade = 0.55 + 0.45 * fbm(n, n, seed + 9) * (1 - 0.4 * np.clip(np.mgrid[0:n, 0:n][0] / n, 0, 1))      # lit from above
    g = 120 + 100 * shade; rgb = np.dstack([g, g * 0.98, g * 0.95])
    return np.dstack([rgb, a * 235])

def flash(n):
    r = radial(n); f = fbm(n, n, 3, 4, 3); core = np.exp(-(r * 3.2) ** 2); mid = np.exp(-(r * 1.7) ** 2) * (0.6 + 0.6 * f); rim = np.clip(1 - r, 0, 1) ** 2 * (0.4 + f)
    a = np.clip(core + mid * 0.9 + rim * 0.5, 0, 1)
    R = 255 * np.ones_like(r); G = 170 + 85 * core + 20 * mid; B = 40 + 190 * core ** 1.5
    return np.dstack([R, np.clip(G, 0, 255), np.clip(B, 0, 255), a * 255])

def spark(w, h):
    x = np.linspace(0, 1, w)[None, :].repeat(h, 0); y = np.abs(np.linspace(-1, 1, h))[:, None].repeat(w, 1)
    a = np.clip(1 - y, 0, 1) ** 1.5 * x ** 2.2; hot = np.clip(x - 0.6, 0, 1) / 0.4
    return np.dstack([255 * np.ones((h, w)), 170 + 85 * hot, 60 + 170 * hot ** 2, a * 255])

def grain(n):
    r = np.random.RandomState(5); img = np.zeros((n, n, 4), np.float32)
    for _ in range(7):
        cx, cy = r.randint(3, n - 3, 2); rad = r.uniform(1.2, 2.2); yy, xx = np.mgrid[0:n, 0:n]
        d = np.hypot(xx - cx - 0.3, yy - cy - 0.3); a = np.clip(rad - d, 0, 1)
        base = 28 + 20 * np.clip(1 - np.hypot(xx - cx + 0.8, yy - cy + 0.8) / rad, 0, 1)      # a little sheen
        for c in range(3): img[:, :, c] = np.where(a > img[:, :, 3] / 255, base, img[:, :, c])
        img[:, :, 3] = np.maximum(img[:, :, 3], a * 255)
    return img

def ball(n):
    r = radial(n); a = np.clip((1 - r) * n * 0.5, 0, 1); y, x = np.mgrid[0:n, 0:n].astype(np.float32); c = (n - 1) / 2
    nx = (x - c) / c; ny = (y - c) / c; nz = np.sqrt(np.clip(1 - nx ** 2 - ny ** 2, 0, 1)); l = np.clip(-0.5 * nx - 0.6 * ny + 0.62 * nz, 0, 1)
    spec = np.clip(l, 0, 1) ** 24 * 0.9; v = 55 + 110 * l + 120 * spec; return np.dstack([v * 0.95, v, v * 1.08, a * 255])

def rod(w, h):
    y = np.linspace(-1, 1, h)[:, None].repeat(w, 1); x = np.linspace(0, 1, w)[None, :].repeat(h, 0)
    light = np.clip(0.55 + 0.45 * np.sqrt(np.clip(1 - y ** 2, 0, 1)) - 0.25 * y, 0, 1.2); grain_ = 0.9 + 0.1 * np.sin(x * 140 + y * 3) + 0.06 * fbm(h, w, 11, 3, 6)
    R = 190 * light * grain_; G = 140 * light * grain_; B = 82 * light * grain_
    brass = x > 0.955; R = np.where(brass, 225 * light, R); G = np.where(brass, 175 * light, G); B = np.where(brass, 70 * light, B)
    a = np.clip((1 - np.abs(y)) * h * 0.5, 0, 1) * 255
    return np.dstack([R, G, B, a])

def cap(n):
    r = radial(n); a = np.clip((1 - r) * n * 0.5, 0, 1); y, x = np.mgrid[0:n, 0:n].astype(np.float32); c = (n - 1) / 2
    nz = np.sqrt(np.clip(1 - ((x - c) / c) ** 2 - ((y - c) / c) ** 2, 0, 1)); l = np.clip(0.4 + 0.7 * nz - 0.25 * (y - c) / c - 0.2 * (x - c) / c, 0, 1.3)
    return np.dstack([235 * l, 125 * l, 62 * l, a * 255])

def glow(n):
    r = radial(n); a = np.clip(1 - r, 0, 1) ** 2.2; return np.dstack([255 * np.ones((n, n)), 215 * np.ones((n, n)), 120 * np.ones((n, n)), a * 150])

def horn(w, h):
    x = np.linspace(0, 1, w)[None, :].repeat(h, 0); y = np.linspace(-1, 1, h)[:, None].repeat(w, 1)
    half = 0.15 + 0.8 * x; a = np.clip((half - np.abs(y)) * h * 0.5, 0, 1); light = np.clip(0.6 + 0.5 * np.sqrt(np.clip(1 - (y / np.maximum(half, 0.05)) ** 2, 0, 1)) - 0.3 * y / np.maximum(half, 0.05), 0, 1.3)
    t = fbm(h, w, 21, 3, 5); R = (120 + 40 * t) * light; G = (82 + 30 * t) * light; B = (42 + 20 * t) * light
    tip = x < 0.12; R = np.where(tip, 220 * light, R); G = np.where(tip, 175 * light, G); B = np.where(tip, 75 * light, B)
    return np.dstack([R, G, B, a * 255])

def build(res):
    E = {}
    for i in range(3): E[f'fx_smoke{i}'] = save(res, f'smoke{i}', smoke(128, 40 + i * 7))
    E['fx_flash'] = save(res, 'flash', flash(128)); E['fx_spark'] = save(res, 'spark', spark(48, 8)); E['fx_grain'] = save(res, 'grain', grain(16))
    E['fx_ball'] = save(res, 'ball', ball(40)); E['fx_rod'] = save(res, 'rod', rod(256, 14)); E['fx_cap'] = save(res, 'cap', cap(28)); E['fx_glow'] = save(res, 'glow', glow(64)); E['fx_horn'] = save(res, 'horn', horn(96, 40))
    return E

if __name__ == '__main__':
    import sys, json; res = sys.argv[1] if len(sys.argv) > 1 else 'res/art'; E = build(res); print(len(E), 'effect pictures')
