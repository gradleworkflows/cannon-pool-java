# gunforge: a tiny "paint with height" renderer for gun sprites.
# You describe parts as (mask, height, albedo, roughness); the forge z-sorts them, then lights the result:
# key light + sky/ground reflections for metal, ambient occlusion in crevices, cast shadows between parts,
# a warm bounce glow from the floor, specular bloom, and a thin dark edge. Output: RGBA PNG at 1x (4x supersampled).
# usage: from gunforge import Forge ; f=Forge(220,185) ; f.put(...) ; f.shade() ; f.save('x.png')
import numpy as np, scipy.ndimage as ndi
from PIL import Image


class Forge:
    def __init__(s, W, H, SS=4):
        s.W, s.H, s.SS = W, H, SS
        s.w, s.h = W * SS, H * SS
        yy, xx = np.mgrid[0:s.h, 0:s.w]
        s.X = (xx + 0.5) / SS                     # canvas coordinates of every sub-pixel
        s.Y = (yy + 0.5) / SS
        s.alb = np.zeros((s.h, s.w, 3))
        s.hgt = np.zeros((s.h, s.w))              # height in canvas pixels
        s.alpha = np.zeros((s.h, s.w))
        s.rough = np.full((s.h, s.w), 0.5)
        s.metal = np.zeros((s.h, s.w))
        s.emit = np.zeros((s.h, s.w, 3))          # glow that does not need light
        s.nrm = None                              # optional explicit normals (n,3) for faces
        s.out = None
        s.tex_cache = {}

    # ---- textures
    def tex(s, path, scale=1.0, ox=0, oy=0):
        if path not in s.tex_cache:
            s.tex_cache[path] = np.array(Image.open(path).convert('RGB')).astype(float)
        t = s.tex_cache[path]
        n = t.shape[0]
        xi = ((s.X * s.SS * scale + ox).astype(int)) % n
        yi = ((s.Y * s.SS * scale + oy).astype(int)) % t.shape[1]
        return t[yi, xi]

    def noise(s, sigma, seed=1):
        r = np.random.default_rng(seed).normal(size=(s.h, s.w))
        r = ndi.gaussian_filter(r, sigma * s.SS)
        return r / (r.std() + 1e-9)

    # ---- painting: z-buffered
    def put(s, mask, height, albedo, rough=0.5, metal=1.0):
        h = np.broadcast_to(height, (s.h, s.w))
        m = mask & ((h >= s.hgt) | (s.alpha < 0.5))
        s.hgt[m] = h[m]
        s.alpha[m] = 1
        a = np.broadcast_to(albedo, (s.h, s.w, 3))
        s.alb[m] = a[m]
        s.rough[m] = np.broadcast_to(rough, (s.h, s.w))[m]
        s.metal[m] = np.broadcast_to(metal, (s.h, s.w))[m]
        return m

    def paint(s, mask, albedo, k=1.0):          # recolor what is already there (rust, wear, stains) without touching height
        m = mask & (s.alpha > 0.5)
        a = np.broadcast_to(albedo, (s.h, s.w, 3))
        s.alb[m] = s.alb[m] * (1 - k) + a[m] * k

    def glow(s, mask_or_field, color, k=1.0):  # self-lit light (heat, lamp, rim) added after lighting
        f = mask_or_field.astype(float) if mask_or_field.dtype == bool else mask_or_field
        s.emit += f[..., None] * np.array(color, float) * k

    # ---- geometry helpers
    def poly(s, pts):
        from PIL import ImageDraw
        im = Image.new('L', (s.w, s.h), 0)
        ImageDraw.Draw(im).polygon([(x * s.SS, y * s.SS) for x, y in pts], fill=255)
        return np.array(im) > 127

    def disc(s, cx, cy, r):
        return (s.X - cx) ** 2 + (s.Y - cy) ** 2 <= r * r

    def seg(s, a, b, r):                        # capsule between a and b
        ax, ay = a; bx, by = b
        dx, dy = bx - ax, by - ay
        L2 = dx * dx + dy * dy + 1e-9
        t = np.clip(((s.X - ax) * dx + (s.Y - ay) * dy) / L2, 0, 1)
        return (s.X - (ax + t * dx)) ** 2 + (s.Y - (ay + t * dy)) ** 2 <= r * r

    # ---- lighting
    def shade(s, light=(-0.45, -0.55, 0.70), key=(1.0, 0.93, 0.80), amb=(0.20, 0.19, 0.20),
              bounce=(0.55, 0.22, 0.12), bounce_k=0.35, ao_k=0.9, ao_r=3.0, shadow_k=0.55, shadow_len=14.0,
              bloom_k=0.45, edge_k=0.55, sky=(0.78, 0.82, 0.90), ground=(0.30, 0.12, 0.08), env_k=1.0):
        SS = s.SS
        L = np.array(light, float); L /= np.linalg.norm(L)
        a = s.alpha > 0.5
        hs = ndi.gaussian_filter(s.hgt, 0.7 * SS / 2)
        gy, gx = np.gradient(hs)
        gx *= SS; gy *= SS                        # slope per canvas pixel
        n = np.dstack([-gx, -gy, np.ones_like(gx)])
        if s.nrm is not None:
            use = np.isfinite(s.nrm[..., 0])
            n[use] = s.nrm[use]
        n /= np.linalg.norm(n, axis=2, keepdims=True)
        nl = (n * L).sum(2)
        diff = np.clip(nl * 0.85 + 0.15, 0, 1)
        # cast shadow: march toward the light across the height field
        lx, ly = L[0], L[1]; l2 = np.hypot(lx, ly) + 1e-9
        slope = L[2] / l2
        sh = np.zeros_like(s.hgt)
        steps = int(shadow_len * SS / 2)
        for i in range(1, steps + 1):
            d = i * 2.0                           # sub-pixels
            h2 = ndi.shift(s.hgt, (ly / l2 * d * -1, lx / l2 * d * -1), order=1, mode='nearest')
            over = h2 - (s.hgt + d / SS * slope)
            sh = np.maximum(sh, np.clip(over * 1.2, 0, 1))
        shadow = 1 - shadow_k * sh
        # ambient occlusion: lower than the neighbourhood = darker
        ao = np.clip(1 - ao_k * np.clip(ndi.gaussian_filter(s.hgt, ao_r * SS) - s.hgt, 0, None) / (ao_r * 2.2), 0.25, 1)
        # reflections for metal: sky above, floor below, a long window streak
        V = np.array([0, 0, 1.0])
        r = 2 * n[..., 2:3] * n - V
        up = np.clip(-r[..., 1], -1, 1)           # screen-up component of the reflection
        t = (up + 1) / 2
        sky = np.array(sky); gr = np.array(ground)
        env = gr[None, None] * (1 - t[..., None]) + sky[None, None] * t[..., None]
        env *= (0.55 + 0.45 * np.clip(r[..., 0] * -1 + 0.4, 0, 1))[..., None]
        Hh = L + V; Hh /= np.linalg.norm(Hh)
        nh = np.clip((n * Hh).sum(2), 0, 1)
        gloss = 1 - s.rough
        spec = (nh ** (6 + 90 * gloss ** 2)) * (0.15 + 0.85 * gloss)
        low = np.clip(n[..., 1], 0, 1)            # faces looking down catch the warm floor bounce
        key = np.array(key); amb = np.array(amb); bo = np.array(bounce)
        met = s.metal[..., None]
        base = s.alb * (amb + key * diff[..., None]) * (1 - 0.55 * met)
        base += s.alb * met * env * 0.55 * env_k * (0.4 + 0.6 * diff[..., None])
        base += (spec[..., None] * key) * (0.5 + 0.5 * met)
        base += s.alb * bo * (low ** 1.5 * bounce_k)[..., None]
        col = base * (ao * shadow)[..., None] + s.emit
        # bloom of the brightest highlights
        br = np.clip(col.max(2) - 0.78, 0, None)
        bl = np.dstack([ndi.gaussian_filter(br * col[..., c] / (col.max(2) + 1e-6), 2.2 * SS) for c in range(3)])
        col = col + bloom_k * bl * 2.0
        # thin dark edge where the part meets nothing
        er = ndi.binary_erosion(a, iterations=max(1, int(0.8 * SS)))
        col[a & ~er] *= (1 - edge_k)
        s.out = np.clip(col, 0, 1)
        s.normal, s.ao, s.shadow = n, ao, shadow
        return s.out

    def save(s, path, preview=None):
        a = s.alpha.copy()
        a = ndi.gaussian_filter(a, 0.35 * s.SS)
        rgba = np.dstack([s.out * a[..., None], a])
        small = rgba.reshape(s.H, s.SS, s.W, s.SS, 4).mean((1, 3))
        al = small[..., 3]
        rgb = np.where(al[..., None] > 1e-4, small[..., :3] / np.maximum(al[..., None], 1e-4), 0)
        im = np.dstack([np.clip(rgb * 255, 0, 255), np.clip(al * 255, 0, 255)]).astype(np.uint8)
        Image.fromarray(im, 'RGBA').save(path)
        if preview:
            bg = Image.new('RGBA', (s.W, s.H), (70, 70, 80, 255))
            bg.alpha_composite(Image.fromarray(im, 'RGBA'))
            bg.resize((s.W * 3, s.H * 3), Image.LANCZOS).save(preview)
        return im
