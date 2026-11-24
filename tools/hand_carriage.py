"""Hand-built carriages: every part is drawn on purpose, in metres, from the photographs (no cutting out of a plate).
A carriage is a list of parts on one height field that is lit once, so the parts shade and shadow each other like the earlier guns:
    L = Layers(ppm, x0, y0, W, H)          # (x0, y0) is the pixel of the trunnion
    L.poly(pts, 'iron', tier, dome)        # a plate / a beam, outline in metres (x toward the muzzle, y down), domed at the edges
    L.disc(c, r, ...) / L.ring(c, r1, r2, ...) / L.bar(p0, p1, w, ...)
    L.rivets(points) / L.rivet_line(p0, p1, step) / L.groove(points, w, depth)
    img = L.render()                        # RGBA, iron and wood coloured, lit from the upper left
"""
import numpy as np, math, os, sys
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter, distance_transform_edt
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from relief import lit

IRON = np.array([74, 78, 86], np.float32); STONE = np.array([112, 111, 107], np.float32); WOOD = np.array([128, 92, 58], np.float32)

class Layers:
    SS = 3
    def __init__(self, ppm, x0, y0, W, H, seed=3):
        self.ppm, self.x0, self.y0, self.W, self.H = ppm, x0, y0, W, H; self.rng = np.random.default_rng(seed)
        self.h = np.zeros((H, W), np.float32); self.a = np.zeros((H, W), np.float32); self.col = np.zeros((H, W, 3), np.float32); self.grv = np.zeros((H, W), np.float32)
        self.k = np.random.default_rng(seed + 1)
    def P(self, p): return ((self.x0 + p[0] * self.ppm), (self.y0 + p[1] * self.ppm))
    def _mask(self, draw):
        ss = self.SS; im = Image.new('L', (self.W * ss, self.H * ss), 0); d = ImageDraw.Draw(im); draw(d, ss)
        return np.asarray(im.resize((self.W, self.H), Image.BOX)).astype(np.float32) / 255.0
    def _tex(self, mat, tone, seed):
        r = np.random.default_rng(seed); h, w = self.H, self.W
        def nz(sy, sx):
            n = r.random((h // sy + 2, w // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((w, h), Image.BICUBIC))
        if mat == 'iron':
            t = nz(40, 60) * 0.5 + nz(10, 14) * 0.3 + nz(2, 2) * 0.2; base = IRON * tone * (0.86 + 0.28 * t[..., None])
            rust = np.clip((nz(9, 11) * 0.6 + nz(3, 3) * 0.4 - 0.72) * 3.2, 0, 1); base = base * (1 - 0.5 * rust[..., None]) + np.array([112, 66, 40], np.float32) * 0.5 * rust[..., None]
        elif mat == 'stone':
            g = nz(30, 40) * 0.45 + nz(8, 10) * 0.3 + nz(2, 2) * 0.25; base = STONE * tone * (0.80 + 0.40 * g[..., None])
            dk = np.clip((nz(12, 16) * 0.6 + nz(4, 5) * 0.4 - 0.52) * 3.0, 0, 1); base = base * (1 - 0.22 * dk[..., None]) * np.array([0.99, 1.0, 0.98], np.float32)
            pit = (r.random((h, w)) > 0.975).astype(np.float32); base = base * (1 - 0.18 * pit[..., None])
        else:
            g = nz(2, 40) * 0.6 + nz(10, 90) * 0.4; base = WOOD * tone * (0.82 + 0.34 * g[..., None])
        return base
    def put(self, m, mat, tier, dome, tone=1.0, seed=1):
        m = np.clip(m, 0, 1); inside = m > 0.5
        if inside.sum() < 4: return
        d = distance_transform_edt(inside); hh = tier + dome * (1.0 - np.exp(-d / 2.6))
        self.h = np.where(inside, hh, self.h); self.a = np.maximum(self.a, m); tx = self._tex(mat, tone, seed); self.col = np.where(inside[..., None], tx, self.col); self.grv = np.where(inside, 0, self.grv)
    def poly(self, pts, mat='iron', tier=0.0, dome=14.0, tone=1.0, seed=1):
        pp = [self.P(p) for p in pts]; self.put(self._mask(lambda d, ss: d.polygon([(x * ss, y * ss) for x, y in pp], fill=255)), mat, tier, dome, tone, seed)
    def disc(self, c, r, mat='iron', tier=0.0, dome=10.0, tone=1.0, seed=1):
        x, y = self.P(c); R = r * self.ppm; self.put(self._mask(lambda d, ss: d.ellipse([(x - R) * ss, (y - R) * ss, (x + R) * ss, (y + R) * ss], fill=255)), mat, tier, dome, tone, seed)
    def ring(self, c, r1, r2, mat='iron', tier=0.0, dome=8.0, tone=1.0, seed=1):
        x, y = self.P(c); R1, R2 = r1 * self.ppm, r2 * self.ppm
        def dr(d, ss): d.ellipse([(x - R2) * ss, (y - R2) * ss, (x + R2) * ss, (y + R2) * ss], fill=255); d.ellipse([(x - R1) * ss, (y - R1) * ss, (x + R1) * ss, (y + R1) * ss], fill=0)
        self.put(self._mask(dr), mat, tier, dome, tone, seed)
    def bar(self, p0, p1, w, mat='iron', tier=0.0, dome=8.0, tone=1.0, seed=1):
        a = math.atan2(p1[1] - p0[1], p1[0] - p0[0]); nx, ny = -math.sin(a) * w / 2, math.cos(a) * w / 2
        self.poly([(p0[0] + nx, p0[1] + ny), (p1[0] + nx, p1[1] + ny), (p1[0] - nx, p1[1] - ny), (p0[0] - nx, p0[1] - ny)], mat, tier, dome, tone, seed)
    def spokes(self, c, r1, r2, n, w, a0=0.0, mat='iron', tier=0.0, dome=6.0, tone=1.0, seed=1):
        for q in range(n):
            a = math.radians(a0 + 360.0 * q / n); self.bar((c[0] + r1 * math.cos(a), c[1] + r1 * math.sin(a)), (c[0] + r2 * math.cos(a), c[1] + r2 * math.sin(a)), w, mat, tier, dome, tone, seed + q)
    def rivets(self, pts, r=0.018, lift=5.0):
        for p in pts:
            x, y = self.P(p); R = r * self.ppm; m = self._mask(lambda d, ss: d.ellipse([(x - R) * ss, (y - R) * ss, (x + R) * ss, (y + R) * ss], fill=255))
            self.h = self.h + gaussian_filter(m, 0.5) * lift * (self.a > 0.5)
    def rivet_line(self, p0, p1, step=0.09, r=0.018, lift=5.0, inset=0.0):
        n = max(2, int(math.hypot(p1[0] - p0[0], p1[1] - p0[1]) / step) + 1); self.rivets([(p0[0] + (p1[0] - p0[0]) * i / (n - 1), p0[1] + (p1[1] - p0[1]) * i / (n - 1)) for i in range(n)], r, lift)
    def groove(self, pts, w=0.012, depth=4.0):
        pp = [self.P(p) for p in pts]; m = self._mask(lambda d, ss: d.line([(x * ss, y * ss) for x, y in pp], fill=255, width=max(1, int(w * self.ppm * ss))))
        self.h = self.h - gaussian_filter(m, 0.6) * depth * (self.a > 0.5); self.col = self.col * (1 - 0.35 * gaussian_filter(m, 0.6)[..., None])
    def streak(self, p0, p1, w, color, amt=0.5):
        pp = [self.P(p0), self.P(p1)]; m = self._mask(lambda d, ss: d.line([(x * ss, y * ss) for x, y in pp], fill=255, width=max(1, int(w * self.ppm * ss))))
        m = gaussian_filter(m, 1.6) * (self.a > 0.5) * amt; self.col = self.col * (1 - m[..., None]) + np.array(color, np.float32) * m[..., None]
    def render(self, shadow=1.5):
        sh = np.asarray(lit(self.h, np.full((self.H, self.W, 3), 215.0, np.float32), np.clip(self.a, 0, 1), spec=0.32, amb=0.36, k=1.9, ao=1.2, shadow=shadow)).astype(np.float32)
        ratio = sh[..., :3] / (215.0 * 0.82); out = np.dstack([np.clip(self.col * ratio, 0, 255), np.clip(self.a, 0, 1) * 255]); return Image.fromarray(out.astype(np.uint8), 'RGBA')
