"""gritty.py - a small painting kit for gritty, realistic game art (numpy + OpenCV).
Everything is drawn at S times the final size and scaled down at the end. Layers are float RGBA arrays (0..1).
Tools: shapes from polygons, inflated shading (a height map from the shape's own distance field), soft blobs, strand brushes (hair, stubble), noise textures, grain and dirt."""
import numpy as np, cv2

S = 4

class Canvas:
    def __init__(self, w, h, scale=S):
        self.w, self.h, self.s = w * scale, h * scale, scale
        self.rgb = np.zeros((self.h, self.w, 3), np.float32); self.a = np.zeros((self.h, self.w), np.float32)
    def pts(self, P): return (np.array(P, np.float32) * self.s)
    def mask(self, P, blur=0.6):
        m = np.zeros((self.h, self.w), np.uint8); cv2.fillPoly(m, [np.round(self.pts(P)).astype(np.int32)], 255, lineType=cv2.LINE_AA)
        m = m.astype(np.float32) / 255
        return cv2.GaussianBlur(m, (0, 0), blur * self.s / 2) if blur > 0 else m
    def over(self, rgb, a):
        """paint colour rgb (H,W,3 or 3) with alpha a (H,W) over the canvas"""
        a = np.clip(a, 0, 1)[..., None]; rgb = np.broadcast_to(np.asarray(rgb, np.float32), self.rgb.shape)
        na = a[..., 0] + self.a * (1 - a[..., 0]); w = np.where(na > 1e-6, 1 / np.maximum(na, 1e-6), 0)[..., None]
        self.rgb = (rgb * a + self.rgb * self.a[..., None] * (1 - a)) * w; self.a = na
    def result(self):
        out = np.dstack([np.clip(self.rgb, 0, 1), self.a]); out = cv2.resize(out, (self.w // self.s, self.h // self.s), interpolation=cv2.INTER_AREA)
        return (np.clip(out, 0, 1) * 255).astype(np.uint8)

def fbm(h, w, scale, octaves=4, seed=0, gain=0.5):
    rng = np.random.RandomState(seed); out = np.zeros((h, w), np.float32); amp = 1; tot = 0
    for o in range(octaves):
        sh, sw = max(2, int(h / scale * 2 ** o)), max(2, int(w / scale * 2 ** o)); n = rng.rand(sh, sw).astype(np.float32)
        out += amp * cv2.resize(n, (w, h), interpolation=cv2.INTER_CUBIC); tot += amp; amp *= gain
    out /= tot; return (out - out.min()) / (out.max() - out.min() + 1e-6)

def inflate(mask, depth, soft=1.0):
    """a height map from a mask: rounded like a pillow (distance field, square-rooted), blurred"""
    d = cv2.distanceTransform((mask > 0.5).astype(np.uint8), cv2.DIST_L2, 5).astype(np.float32); d = np.sqrt(d / max(1e-6, d.max())) * depth
    return cv2.GaussianBlur(d, (0, 0), soft)

def light(height, lx=-0.5, ly=-0.7, lz=0.6, k=1.0):
    gy, gx = np.gradient(height); n = np.dstack([-gx * k, -gy * k, np.ones_like(height)]); n /= np.linalg.norm(n, axis=2, keepdims=True)
    L = np.array([lx, ly, lz], np.float32); L /= np.linalg.norm(L); return np.clip((n * L).sum(2), 0, 1), n

def ramp(t, stops):
    """colour ramp: stops = [(pos, (r,g,b)), ...] with t in 0..1"""
    pos = np.array([p for p, _ in stops], np.float32); col = np.array([c for _, c in stops], np.float32) / 255
    return np.dstack([np.interp(t, pos, col[:, i]) for i in range(3)])

def blob(c, x, y, rx, ry, rot=0):
    yy, xx = np.mgrid[0:c.h, 0:c.w].astype(np.float32); x, y, rx, ry = x * c.s, y * c.s, rx * c.s, ry * c.s
    ca, sa = np.cos(rot), np.sin(rot); dx, dy = xx - x, yy - y; u = (dx * ca + dy * sa) / rx; v = (-dx * sa + dy * ca) / ry
    return np.exp(-(u * u + v * v) * 1.5)

def strands(c, region, n, flow, length, color_a, color_b, width=0.5, alpha=0.5, seed=1, jitter=0.25):
    """n thin curved strokes inside `region` (mask 0..1) that follow the flow function (x,y) -> angle, colours blended between a and b"""
    rng = np.random.RandomState(seed); lay = np.zeros((c.h, c.w, 3), np.float32); al = np.zeros((c.h, c.w), np.float32)
    ys, xs = np.where(region > 0.5)
    if len(ys) == 0: return lay, al
    for _ in range(n):
        i = rng.randint(len(ys)); x, y = xs[i] / c.s, ys[i] / c.s; col = np.array(color_a) * (1 - (t := rng.rand())) + np.array(color_b) * t; col = col / 255 * (0.85 + 0.3 * rng.rand())
        P = [(x * c.s, y * c.s)]; L = length * (0.6 + 0.8 * rng.rand()); step = 0.6; a0 = flow(x, y)
        for k in range(int(L / step)):
            a = flow(x, y) + rng.randn() * jitter * 0.2; x += np.cos(a) * step; y += np.sin(a) * step; P.append((x * c.s, y * c.s))
        tmp = np.zeros((c.h, c.w), np.uint8); cv2.polylines(tmp, [np.round(np.array(P)).astype(np.int32)], False, 255, max(1, int(round(width * c.s))), cv2.LINE_AA)
        m = tmp.astype(np.float32) / 255 * alpha; lay = lay * (1 - m[..., None]) + col * m[..., None]; al = np.maximum(al, m)
    return lay, al

def grain(c, strength=0.06, seed=3):
    n = fbm(c.h, c.w, 1.5, 2, seed) - 0.5; c.rgb = np.clip(c.rgb * (1 + n[..., None] * strength * 2), 0, 1)
