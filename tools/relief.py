"""Height-field relief painter for the gun sprites: draw masks, add them as relief, light them from the upper left and get an RGBA sprite.
Lighting: a height field lit from the upper left with a soft specular (options: supersampling, cavity darkening, cast shadows)."""
import numpy as np
from PIL import Image, ImageDraw
from scipy.ndimage import gaussian_filter, zoom
rng = np.random.default_rng(1586)
def blur(a, r): return gaussian_filter(np.asarray(a, np.float32), r)
def noise(h, w, sc, amp=1.0):
    n = rng.random((h // sc + 2, w // sc + 2)).astype(np.float32)
    return np.asarray(Image.fromarray(n, 'F').resize((w, h), Image.BICUBIC)) * amp
def mask_of(draw_fn, w, h):
    im = Image.new('F', (w, h), 0); d = ImageDraw.Draw(im); draw_fn(d); return np.asarray(im)
def lit(H, base, alpha, spec=0.14, amb=0.42, k=1.0, ao=0.0, shadow=0.0, ss=1):
    """light a height field from the upper left. ss=2 lights at double size and averages down (smoother edges, but softer highlights: the default 1 keeps the crisp look);
    ao darkens hollows, shadow darkens behind raised edges (both off by default)"""
    h, w = H.shape; f = ss
    H2 = zoom(H, f, order=3) if f > 1 else H; A2 = np.clip(zoom(alpha, f, order=1), 0, 1) if f > 1 else np.clip(alpha, 0, 1); B2 = zoom(base, (f, f, 1), order=1) if f > 1 else base
    gy, gx = np.gradient(H2)
    nx, ny, nz = -gx * k * f, -gy * k * f, np.ones_like(H2); l = np.sqrt(nx * nx + ny * ny + nz * nz); nx /= l; ny /= l; nz /= l
    L = np.array([-0.5, -0.62, 0.62]); L /= np.linalg.norm(L)
    d = np.clip(nx * L[0] + ny * L[1] + nz * L[2], 0, 1)
    hv = L + np.array([0, 0, 1.0]); hv /= np.linalg.norm(hv); sp = np.clip(nx * hv[0] + ny * hv[1] + nz * hv[2], 0, 1) ** 24 * spec
    I = (amb + (1 - amb) * 1.15 * d)[..., None]
    if ao: I = I * (1 - np.clip((gaussian_filter(H2, 8) - H2) * ao, 0, 0.5))[..., None]
    if shadow: I = I * (1 - np.clip((np.roll(np.roll(H2, 4, 0), 4, 1) - H2 - 3) * shadow, 0, 0.45))[..., None]
    rgb = np.clip(B2 * I + 255 * sp[..., None], 0, 255)
    if f == 1: return Image.fromarray(np.dstack([rgb, A2 * 255]).astype(np.uint8), 'RGBA')
    wa = A2.reshape(h, f, w, f).sum(axis=(1, 3)); col = (rgb * A2[..., None]).reshape(h, f, w, f, 3).sum(axis=(1, 3)) / np.maximum(wa, 1e-3)[..., None]
    return Image.fromarray(np.dstack([col, A2.reshape(h, f, w, f).mean(axis=(1, 3)) * 255]).astype(np.uint8), 'RGBA')

# ------------------------------------------------------------------ sculpting: relief layers, ornaments, wrapping on a cylinder
class Sculpt:
    """A relief canvas: H (height in px) and A (alpha). draw(fn) gives a mask from PIL drawing calls; add() raises or cuts it; layer() sculpts on a scratch layer that can be enlarged and stamped back."""
    mode = 'max'                                                     # how shapes combine by default: 'max' (a shape sits at its height) or 'plus' (heights add up)
    def __init__(self, w, h): self.w, self.h = w, h; self.H = np.zeros((h, w), np.float32); self.A = np.zeros((h, w), np.float32)
    def mask(self, fn): return mask_of(fn, self.w, self.h)
    def solid(self, m): self.A = np.maximum(self.A, np.clip(blur(m, 0.7) * 1.4, 0, 1))
    def add(self, m, h, rad=2.5, mode=None):
        mode = mode or self.mode                       # mode: max (a raised shape), plus (engraving on top of what is there), cut (a hollow)
        b = blur(m, rad)
        if mode == 'cut': self.H -= b * h
        elif mode == 'plus': self.H = self.H + b * h
        else: self.H = np.maximum(self.H, b * h)
    def shape(self, fn, h, rad=2.5, mode=None, solid=False):
        m = self.mask(fn)
        if solid: self.solid(m)
        self.add(m, h, rad, mode); return m
    def layer(self):
        L = Sculpt(self.w, self.h); return L
    def stamp(self, L, cx, cy, k=1.0, hmul=1.0, kx=None):           # put layer L on this canvas, enlarged by k (kx across) about (cx, cy)
        from scipy.ndimage import affine_transform
        kx = k if kx is None else kx
        g = lambda a: affine_transform(a, [1 / k, 1 / kx], offset=[cy - cy / k, cx - cx / kx], order=1, mode='constant')
        self.H = np.maximum(self.H, g(L.H) * hmul); self.A = np.maximum(self.A, np.clip(g(L.A), 0, 1))

class Flat(Sculpt):
    mode = 'plus'
    """Ornament for a cylinder: draw flat (x along the axis, y round the surface, row c0 = the side facing the viewer), then wrap(R) onto a barrel of radius profile R(x)."""
    def __init__(self, w, vn=290): super().__init__(w, vn); self.c0 = vn // 2
    def line(self, pts, h, wid=3, rad=0.7): return self.shape(lambda d: d.line(pts, fill=1, width=wid), h, rad)
    def ellipse(self, box, h, rad=0.8, **kw): return self.shape(lambda d: d.ellipse(box, fill=1), h, rad, **kw)
    def rope(self, x1, x2, h=3.2, step=7, slant=7):
        for xx in np.arange(x1, x2, 5):
            for yy in range(0, self.h, step * 2): self.line([(xx, yy), (xx + slant, yy + step)], h)
    def beads(self, x, r=3.4, h=5, step=11):
        for yy in range(5, self.h, step): self.ellipse([x - r, yy - r, x + r, yy + r], h)
    def bar(self, x, wd=10, h=3.5): self.shape(lambda d: d.rectangle([x - wd / 2, 0, x + wd / 2, self.h], fill=1), h, 0.9)
    def leaves(self, x, h=4.5, ln=26, wd=8, step=22, off=0):
        for yy in range(off, self.h, step):
            self.shape(lambda d: d.polygon([(x, yy), (x + ln * 0.45, yy - wd), (x + ln, yy), (x + ln * 0.45, yy + wd)], fill=1), h, 0.8)
            self.line([(x + 2, yy), (x + ln - 3, yy)], -h * 0.7, 1, 0.5)
    def rosette(self, cx, cy, r, h=5):
        self.shape(lambda d: d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=1, width=2), h, 0.8)
        for i in range(8):
            a = 2 * np.pi * i / 8; self.ellipse([cx + np.cos(a) * r * 0.55 - r * 0.28, cy + np.sin(a) * r * 0.55 - r * 0.2, cx + np.cos(a) * r * 0.55 + r * 0.28, cy + np.sin(a) * r * 0.55 + r * 0.2], h * 0.9, 0.7)
        self.ellipse([cx - r * 0.22, cy - r * 0.22, cx + r * 0.22, cy + r * 0.22], h * 1.2, 0.7)
    def scroll(self, cx, cy, r, turns=1.6, sgn=1, h=4, wid=3):
        pts = [(cx + np.cos(a * sgn) * r * (1 - a / (2 * np.pi * turns) * 0.85), cy + np.sin(a * sgn) * r * (1 - a / (2 * np.pi * turns) * 0.85)) for a in np.linspace(0, 2 * np.pi * turns, 40)]
        self.line(pts, h, wid)
    def arabesque(self, x1, x2, step=46):
        k = 0
        for xx in np.arange(x1, x2, step):
            for yy in range(14 + (step // 2 if k % 2 else 0), self.h, step):
                self.rosette(xx, yy, 13); self.scroll(xx + 24, yy - 9, 9, 1.5, 1); self.scroll(xx + 24, yy + 9, 9, 1.5, -1)
            k += 1
    def lattice(self, x1, x2, step=11, h=2.6):
        for k in range(-60, 120):
            y = k * step * 0.7 - 30 + self.c0 - 100
            self.line([(x1, y), (x2, y + (x2 - x1))], h, 1, 0.6); self.line([(x1, y + (x2 - x1)), (x2, y)], h, 1, 0.6)
    def cartouche(self, x1, x2, s1, s2, lattice=True, h=6, w=7, rad=10):
        fr = self.mask(lambda d: d.rounded_rectangle([x1, self.c0 + s1, x2, self.c0 + s2], rad, fill=1)); fr2 = self.mask(lambda d: d.rounded_rectangle([x1 + w, self.c0 + s1 + w, x2 - w, self.c0 + s2 - w], max(2, rad - 4), fill=1))
        if lattice:
            t = Flat(self.w, self.h); t.lattice(x1, x2); self.H += t.H * blur(fr2, 1.0)
        self.H += blur(fr, 1.0) * h - blur(fr2, 1.0) * (h * 0.58)
    def glyphs(self, x1, x2, s, hgt=11, h=3.8):                    # lines of cast lettering (letter-like marks, not a real text)
        xx = x1
        while xx < x2:
            g = rng.integers(0, 5); w = int(rng.integers(5, 10)); y1, y2 = self.c0 + s, self.c0 + s + hgt
            def gl(d, xx=xx, g=g, w=w, y1=y1, y2=y2):
                if g == 0: d.line([(xx, y1), (xx, y2)], fill=1, width=2); d.line([(xx, y1 + 2), (xx + w, y1 + 2)], fill=1, width=2)
                elif g == 1: d.arc([xx, y1, xx + w, y2], 90, 270, fill=1, width=2); d.line([(xx + w // 2, y1), (xx + w // 2, y2)], fill=1, width=2)
                elif g == 2: d.line([(xx, y2), (xx + w // 2, y1), (xx + w, y2)], fill=1, width=2); d.line([(xx + 2, y2 - 4), (xx + w - 2, y2 - 4)], fill=1, width=1)
                elif g == 3: d.ellipse([xx, y1, xx + w, y2], outline=1, width=2)
                else: d.line([(xx, y1), (xx + w, y2)], fill=1, width=2); d.line([(xx + w, y1), (xx, y2)], fill=1, width=2)
            self.shape(gl, h, 0.6); xx += w + rng.integers(3, 6) + (10 if rng.random() < 0.12 else 0)
    def acanthus(self, cx, cy, sc=1.0, up=-1, h=6):
        """a curl of acanthus: a spiral stem with three leaves, drawn on this layer at (cx, cy); up = -1 grows upward"""
        self.scroll(cx, cy, 14 * sc, 1.7, 1, h, int(3 * sc) + 1)
        for ang, ln in ((-2.2, 22), (-0.6, 26), (1.0, 20), (2.4, 16)):
            ca, sa = np.cos(ang), np.sin(ang); l = ln * sc; w = 6.5 * sc
            self.shape(lambda d: d.polygon([(cx, cy), (cx + ca * l * .5 - sa * w, cy + sa * l * .5 + ca * w), (cx + ca * l, cy + sa * l), (cx + ca * l * .5 + sa * w, cy + sa * l * .5 - ca * w)], fill=1), h * 0.9, 0.8)
    def acanthus_band(self, x1, x2, step=34, sc=1.0, h=5.5):
        """a vertical panel of acanthus scrolls (frame, then alternating curls) like the bands round the Tsar Cannon's barrel"""
        fr = self.mask(lambda d: d.rounded_rectangle([x1, 2, x2, self.h - 2], 6, fill=1)); fr2 = self.mask(lambda d: d.rounded_rectangle([x1 + 5, 7, x2 - 5, self.h - 7], 4, fill=1))
        self.H += blur(fr, 1.0) * 4 - blur(fr2, 1.0) * 2.5
        for k, yy in enumerate(range(10, self.h - 6, step)):
            cx = (x1 + x2) / 2 + (-4 if k % 2 else 4) * sc
            t = Flat(self.w, self.h); t.acanthus(cx, yy, sc * (x2 - x1) / 46, 1, h)
            if k % 2: t.H = t.H[:, ::-1] if False else t.H
            self.H += t.H * blur(fr2, 1.0)
    def wrap(self, R, H, W, c0=None):
        """relief of this flat ornament as an (H, W) array on a horizontal cylinder whose radius at column x is R[x]; the axis is row H//2 unless given"""
        from scipy.ndimage import map_coordinates
        cy = H // 2 if c0 is None else c0; dy = np.arange(H)[:, None] - cy; Rr = np.maximum(np.asarray(R)[None, :], 1)
        sidx = Rr * np.arcsin(np.clip(dy / Rr, -1, 1)) + self.c0
        xi = np.broadcast_to(np.arange(W)[None, :], (H, W)).astype(np.float32)
        return map_coordinates(self.H, [np.clip(sidx, 0, self.h - 1), xi], order=1, mode='nearest') * np.clip(np.cos(np.arcsin(np.clip(dy / Rr, -1, 1))) ** 0.6, 0, 1)

def montage(paths, out, bg=(125, 155, 175), scale=1.0, colors=96):
    """small preview sheet of sprites on a sky colour (keeps files small for a slow connection)"""
    ims = [Image.open(p).convert('RGBA') for p in paths]; W = max(i.width for i in ims); Hh = sum(i.height for i in ims)
    sheet = Image.new('RGBA', (W, Hh), bg + (255,)); y = 0
    for i in ims: sheet.alpha_composite(i, (0, y)); y += i.height
    sheet = sheet.convert('RGB'); sheet = sheet.resize((int(W * scale), int(Hh * scale)), Image.LANCZOS).quantize(colors); sheet.save(out, optimize=True)


def line_template(path, size, k, ox, oy, flip=True, thr=100):
    """Load a line-art template (black lines in the alpha channel), mirror it, scale by k and put its top-left corner at (ox, oy) on a canvas of size (w, h).
    Returns (lines, filled): the line pixels, and every area that lines enclose (an ornament's body), both as bool arrays on the canvas."""
    from PIL import Image
    from scipy import ndimage as ndi
    w, h = size; im = Image.open(path).convert('RGBA'); a = (np.asarray(im)[..., 3] > thr)
    if im.getextrema()[3][1] == 0 or a.mean() > 0.5: a = np.asarray(im.convert('L')) < 128
    c = np.asarray(im); a = a & ~((c[..., 0] > 150) & (c[..., 1] < 90) & (c[..., 2] < 90))        # red strokes are marks, not lines
    t = Image.fromarray((a * 255).astype(np.uint8))
    if flip: t = t.transpose(Image.FLIP_LEFT_RIGHT)
    t = np.asarray(t.resize((int(t.width * k), int(t.height * k)), Image.LANCZOS)) > 90
    L = np.zeros((h, w), bool); x0, y0 = int(ox), int(oy)
    sx0, sy0 = max(0, -x0), max(0, -y0); dx0, dy0 = max(0, x0), max(0, y0)
    ww, hh = min(t.shape[1] - sx0, w - dx0), min(t.shape[0] - sy0, h - dy0)
    if ww > 0 and hh > 0: L[dy0:dy0 + hh, dx0:dx0 + ww] = t[sy0:sy0 + hh, sx0:sx0 + ww]
    lab, _ = ndi.label(~L); edge = np.unique(np.r_[lab[0], lab[-1], lab[:, 0], lab[:, -1]])
    return L, (~np.isin(lab, edge)) & ~L


def template_mark(path, k, ox, oy, flip=True):
    """Centre of the red marker strokes of a line template, in canvas coordinates (same transform as line_template), or None."""
    from PIL import Image
    c = np.asarray(Image.open(path).convert('RGBA')); m = (c[..., 3] > 100) & (c[..., 0] > 150) & (c[..., 1] < 90) & (c[..., 2] < 90)
    if not m.any(): return None
    ys, xs = np.nonzero(m); x, y = xs.mean(), ys.mean()
    if flip: x = c.shape[1] - 1 - x
    return ox + x * k, oy + y * k
