"""Pictures of the later shot (first pass): every ammo of the LATER list gets its own sprite 'Am_<slug>' in the canvas of the kind of shot it belongs to (round, heavy, small, shell, chain, bar).
Each sprite is a lit height field painted on a supersampled canvas (the iron balls of the old sprites are dark pitted iron). Run: python3 tools/make_ammo.py [montage.png]"""
import numpy as np, json, os, sys
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
from relief import lit, noise, blur, rng
S = 4; OUT = os.path.join(os.path.dirname(__file__), '..', 'res', 'art')
IRON=(58,54,52); STEEL=(108,113,124); STONE=(150,140,124); LEAD=(112,116,128); COPPER=(180,106,64); BRASS=(192,154,74); WOOD=(152,106,62); CANVAS=(198,178,134)
TIN=(150,152,158); CLAY=(176,98,62); WHITE=(226,224,214); RED=(172,40,36); TAR=(40,34,30); ROPE=(168,140,90); PAPER=(228,214,176); DARK=(36,36,40)
CAN = {'half': (14, 24), 'linkf': (13, 9), 'linke': (13, 5), 'spike': (13, 25), 'rod': (150, 9), 'blade': (78, 20), 'hub': (11, 11), 'round': (43, 44), 'heavy': (60, 60), 'small': (44, 43), 'shell': (52, 54), 'chain': (72, 25), 'bar': (72, 26)}

class Sp:
    def __init__(s, kind):
        s.kind = kind; w, h = CAN[kind]; s.w, s.h = w, h; s.W, s.Hh = w * S, h * S
        s.H = np.zeros((s.Hh, s.W), np.float32); s.A = np.zeros((s.Hh, s.W), np.float32); s.C = np.zeros((s.Hh, s.W, 3), np.float32)
        s.yy, s.xx = np.mgrid[0:s.Hh, 0:s.W].astype(np.float32); s.glow = np.zeros((s.Hh, s.W), np.float32); s.emit = None; s.emw = None
    def put(s, mask, hgt, col, rough=1.0, add=False):
        """mask 0..1 (coverage), hgt = height field value (hi-res px), col = (r,g,b) or array"""
        m = np.clip(mask, 0, 1); upd = m > 0.02
        if add: s.H = np.where(upd, s.H + hgt * m, s.H)
        else: s.H = np.where(m > s.A - 0.02, np.maximum(s.H * (1 - m) + hgt * m, 0), s.H)
        c = np.asarray(col, np.float32) if np.ndim(col) == 1 else col
        n = (0.84 + 0.32 * (noise(s.Hh, s.W, 3 * S) * 0.6 + noise(s.Hh, s.W, 9 * S) * 0.4))[..., None] * rough + (1 - rough)
        s.C = np.where(upd[..., None], s.C * (1 - m[..., None]) + c * n * m[..., None], s.C); s.A = np.maximum(s.A, m)
    def sphere(s, cx, cy, r, col, rough=1.0, add=False, stretch=1.0):
        cx, cy, r = cx * S, cy * S, r * S; d2 = ((s.xx - cx) / stretch) ** 2 + (s.yy - cy) ** 2; d = np.sqrt(d2)
        s.put(np.clip(r - d + 0.5, 0, 1), np.sqrt(np.clip(r * r - d2, 0, None)), col, rough, add)
    def rev(s, x0, x1, cy, prof, col, rough=1.0, colfn=None):
        """a body of revolution about a horizontal axis: prof(x) = radius at x (final px), x0..x1"""
        xs = (np.arange(s.W) / S).astype(np.float32); R = np.zeros(s.W, np.float32)
        ok = (xs >= x0) & (xs <= x1); R[ok] = [prof(x) for x in xs[ok]]; R = R[None, :] * S; dy = s.yy - cy * S
        cov = np.clip(R - np.abs(dy) + 0.5, 0, 1) * (R > 0.4); hgt = np.sqrt(np.clip(R * R - dy * dy, 0, None))
        if colfn is not None:
            cc = np.zeros((s.Hh, s.W, 3), np.float32)
            for i in range(s.W): cc[:, i, :] = colfn(xs[i])
            col = cc
        s.put(cov, hgt, col, rough)
    def box(s, x0, y0, x1, y1, col, h=6, rough=1.0, rad=0.0):
        im = Image.new('F', (s.W, s.Hh), 0); d = ImageDraw.Draw(im); d.rounded_rectangle([x0 * S, y0 * S, x1 * S, y1 * S], rad * S, fill=1); m = blur(np.asarray(im), 0.8)
        s.put(m, m * h * S * 0.5 + blur(m, 3 * S) * h * S * 0.5, col, rough)
    def poly(s, pts, col, h=4, rough=1.0):
        im = Image.new('F', (s.W, s.Hh), 0); d = ImageDraw.Draw(im); d.polygon([(x * S, y * S) for x, y in pts], fill=1); m = blur(np.asarray(im), 0.8)
        s.put(m, blur(m, 2 * S) * h * S, col, rough)
    def line(s, pts, col, w=1.5, h=3, rough=1.0):
        im = Image.new('F', (s.W, s.Hh), 0); d = ImageDraw.Draw(im); d.line([(x * S, y * S) for x, y in pts], fill=1, width=int(w * S), joint='curve'); m = blur(np.asarray(im), 0.8)
        s.put(m, blur(m, 1.2 * S) * h * S, col, rough)
    def dent(s, pts, w=1.0, h=2.0):                                   # an engraved line
        im = Image.new('F', (s.W, s.Hh), 0); d = ImageDraw.Draw(im); d.line([(x * S, y * S) for x, y in pts], fill=1, width=max(1, int(w * S))); m = blur(np.asarray(im), 0.7)
        s.H = s.H - m * h * S * 0.5 * (s.A > 0.5)
    def tint(s, mask, col, k):                                        # paint over what is there (colour only)
        s.C = s.C * (1 - mask[..., None] * k) + np.asarray(col, np.float32) * mask[..., None] * k
    def disc_mask(s, cx, cy, r): return np.clip(r * S - np.sqrt((s.xx - cx * S) ** 2 + (s.yy - cy * S) ** 2) + 0.5, 0, 1)
    def image(s, spec=0.2, amb=0.4, k=1.0):
        im = lit(s.H, s.C, s.A, spec=spec, amb=amb, k=k * 0.9, ao=0.0, ss=1); a = np.asarray(im).astype(np.float32)
        if s.glow.any():
            g = np.clip(s.glow, 0, 1)[..., None]; a[..., :3] = a[..., :3] * (1 - g) + np.array([255, 150, 50], np.float32) * g
        if s.emit is not None: w_ = s.emw[..., None]; a[..., :3] = a[..., :3] * (1 - w_) + s.emit * w_
        # downsample with premultiplied alpha
        al = a[..., 3:4] / 255.0; pm = a[..., :3] * al; f = lambda x: x.reshape(s.h, S, s.w, S, x.shape[-1]).mean(axis=(1, 3))
        P = f(pm); Al = f(al); rgb = P / np.maximum(Al, 1e-3)
        return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.clip(Al * 255, 0, 255)]).astype(np.uint8), 'RGBA')

def iron_ball(s, cx, cy, r, col=IRON): s.sphere(cx, cy, r, col)
def ogive(r, x0, x1, xn, sharp=0.6):
    """radius profile of a shell: a cylinder of radius r from x0 to xn, then an ogive nose to x1, a small chamfer at the rear"""
    def f(x):
        if x < x0 + 1.0: return r * (0.82 + 0.18 * (x - x0))
        if x <= xn: return r
        t = (x - xn) / max(1e-3, x1 - xn); return r * max(0, 1 - t ** 1.7) ** sharp
    return f

def shell_body(s, cy=27, x0=4, x1=49, r=11.5, nose=0.40, col=IRON, colfn=None):
    xn = x1 - (x1 - x0) * nose; s.rev(x0, x1, cy, ogive(r, x0, x1, xn), col, colfn=colfn); return xn

# ----------------------------------------------------------------------------------------------------------- the pictures
def fbm(s, scales=(3, 6, 12, 24), w=(1, .8, .6, .4)):
    t = sum(noise(s.Hh, s.W, int(sc * S)) * ww for sc, ww in zip(scales, w)); t = t - t.min(); return t / t.max()
def wob_sphere(s, cx, cy, r, col, wob=0.03, seed=3, rough=1.0):
    """a sphere that is a little out of round (the radius wobbles with the angle), for the dressed stones"""
    g = np.random.default_rng(seed); cx, cy, r = cx * S, cy * S, r * S; dx, dy = s.xx - cx, s.yy - cy; th = np.arctan2(dy, dx); d = np.sqrt(dx * dx + dy * dy)
    rr = r * (1 + sum(wob * g.uniform(0.4, 1) * np.sin(k * th + g.uniform(0, 6.28)) / k ** 0.5 for k in (2, 3, 4, 5, 7)))
    s.put(np.clip(rr - d + 0.5, 0, 1), np.sqrt(np.clip(rr * rr - d * d, 0, None)), col, rough); return rr, d
def stone_surface(s, rr, d, tones, fine=1.0, facets=14, chips=3, strokes=0, seed=5):
    """the skin of a dressed stone: facets of slightly different height and tone (the mason's cuts), a pecked fine pitting, mineral flecks, a few fresh chips and old stains"""
    from scipy.ndimage import distance_transform_edt
    g = np.random.default_rng(seed); inside = (s.A > 0.5).astype(np.float32)
    seeds = np.stack([g.uniform(0, s.W, facets), g.uniform(0, s.Hh, facets)], 1)
    dist = np.stack([(s.xx - sx) ** 2 + (s.yy - sy) ** 2 for sx, sy in seeds]); idn = dist.argmin(0)
    tone = np.array([g.uniform(0, 1) for _ in range(facets)], np.float32)[idn]; hoff = np.array([g.uniform(-1, 1) for _ in range(facets)], np.float32)[idn]
    s.H = s.H + hoff * 0.9 * S * inside
    f1 = fbm(s); c = np.zeros_like(s.C); t = np.clip(0.5 * tone + 0.5 * f1 + (fbm(s, (2, 4)) - 0.5) * 0.35, 0, 1)
    for i in range(3): c[..., i] = tones[0][i] * (1 - t) + tones[1][i] * t
    s.C = np.where(inside[..., None] > 0, c * (0.9 + 0.2 * noise(s.Hh, s.W, S)[..., None]), s.C)
    peck = noise(s.Hh, s.W, int(1.5 * S)) ; s.H = s.H - peck * 0.9 * S * fine * inside; s.H = s.H + fbm(s, (4, 9)) * 1.6 * S * inside
    fl = g.random((s.Hh, s.W)); dark = (fl > 0.9965) & (inside > 0); light = (fl < 0.0035) & (inside > 0)
    dd = blur(dark.astype(np.float32), 0.9 * S / 2) * 6; ll = blur(light.astype(np.float32), 0.9 * S / 2) * 6
    s.C = s.C * (1 - np.clip(dd, 0, 0.8)[..., None]) + np.array([40, 38, 36], np.float32) * np.clip(dd, 0, 0.8)[..., None]; s.C = s.C * (1 - np.clip(ll, 0, 0.8)[..., None]) + np.array([236, 232, 222], np.float32) * np.clip(ll, 0, 0.8)[..., None]
    for _ in range(chips):                                          # a fresh chip: a shallow scoop with a paler floor
        cx, cy = rr.shape[1] / 2 + g.uniform(-0.6, 0.6) * rr.mean() * 0.7, rr.shape[0] / 2 + g.uniform(-0.6, 0.6) * rr.mean() * 0.7
        m = s.disc_mask(cx / S, cy / S, g.uniform(1.6, 3.4)) * (d < rr * 0.9); s.H = s.H - blur(m, 1.2 * S) * 2.4 * S; s.C = s.C * (1 - m[..., None] * 0.7) + np.array([206, 198, 182], np.float32) * m[..., None] * 0.7
    for _ in range(strokes):                                         # chisel strokes
        x, y = g.uniform(0.15, 0.85) * s.W, g.uniform(0.15, 0.85) * s.Hh; a = g.uniform(0.2, 0.9)
        if d[int(y), int(x)] < rr[int(y), int(x)] * 0.85: s.dent([(x / S, y / S), (x / S + 5 * np.cos(a), y / S + 5 * np.sin(a))], 0.7, 2.2)
    stain = (fbm(s, (10, 20)) > 0.72).astype(np.float32) * inside; s.tint(blur(stain, S), (110, 100, 84), 0.35)
def stone_ball(big=False):
    s = Sp('heavy'); rr, d = wob_sphere(s, 30, 30, 28.2 if big else 27.6, (170, 160, 140), wob=0.012 if big else 0.03, seed=11 if big else 4)
    if big: stone_surface(s, rr, d, ((190, 176, 146), (150, 138, 112)), fine=1.2, facets=22, chips=2, strokes=70, seed=2)
    else: stone_surface(s, rr, d, ((158, 154, 148), (112, 108, 104)), fine=0.9, facets=16, chips=4, strokes=14, seed=9)
    return s
def chilled():
    s = Sp('heavy'); s.sphere(30, 30, 27.8, (46, 48, 56), rough=0.18)
    inside = (s.A > 0.5).astype(np.float32); s.H = s.H - noise(s.Hh, s.W, int(1.2 * S)) * 0.35 * S * inside                       # the chill: a hard, close-grained skin
    s.tint(blur(((fbm(s, (14, 30)) > 0.62) * inside).astype(np.float32), 2 * S), (66, 62, 64), 0.35)                              # a faint bloom of oxide
    seam = Image.new('F', (s.W, s.Hh), 0); ImageDraw.Draw(seam).line([(2 * S, 30 * S), (58 * S, 30 * S)], fill=1, width=max(1, int(0.9 * S))); m = blur(np.asarray(seam), 0.7 * S / 2)
    s.H = s.H + m * 1.1 * S * inside; s.sphere(41, 12, 2.4, (70, 72, 80), add=True)                                              # the mould seam round the equator and the scar of the casting gate
    return s.image(spec=0.7, amb=0.3, k=1.0)
def hot_shot():
    s = Sp('heavy'); s.sphere(30, 30, 27.8, (60, 30, 24), rough=0.5); inside = (s.A > 0.5).astype(np.float32)
    dx, dy = (s.xx - 30 * S) / (27.8 * S), (s.yy - 30 * S) / (27.8 * S); r = np.sqrt(dx * dx + dy * dy)
    n1 = fbm(s, (3, 7, 14), (1, .8, .6)); T = np.clip(1.08 - 0.62 * r ** 1.6 + (n1 - 0.5) * 0.7 - 0.12 * (dx + dy), 0, 1)                      # hottest towards the middle and the lit side
    scale = fbm(s, (2, 5, 10), (1, .7, .5)); sc = np.clip((scale - 0.60) * 7, 0, 1) * np.clip(r * 1.3 - 0.15, 0, 1); T = T * (1 - 0.85 * sc)         # black scale crusts the cooler edge
    ramp = np.array([(34, 20, 20), (120, 22, 14), (214, 54, 18), (250, 130, 30), (255, 206, 96), (255, 244, 200)], np.float32); k = np.clip(T, 0, 0.999) * 5; i0 = k.astype(int); fr = (k - i0)[..., None]
    E = ramp[i0] * (1 - fr) + ramp[np.minimum(i0 + 1, 5)] * fr; s.emit = E; s.emw = (0.86 * inside * (1 - 0.7 * sc)).astype(np.float32); s.C = np.where(sc[..., None] > 0.3, np.array([48, 34, 32], np.float32), s.C)
    s.H = s.H + sc * 1.5 * S * inside; return s.image(spec=0.06, amb=0.6)
def stone_grape():
    from scipy.ndimage import distance_transform_edt
    s = Sp('heavy'); g = np.random.default_rng(21); pos = [(17, 41, 9.5), (41, 43, 10.5), (29, 29, 11.5), (13, 22, 8.5), (45, 21, 9), (29, 10, 8), (52, 33, 6.5), (8, 52, 5.5), (27, 51, 6)]
    tones = [((166, 156, 138), (122, 114, 100)), ((150, 142, 128), (104, 98, 90)), ((176, 160, 132), (132, 118, 96)), ((140, 138, 134), (98, 96, 94))]
    for i, (x, y, r) in enumerate(pos):                                    # rounded field stones, not true balls: each a lumpy cobble with its own tone and a few cracks
        th = np.linspace(0, 2 * np.pi, 9, endpoint=False) + g.uniform(0, 1); rad = r * g.uniform(0.82, 1.12, 9); pts = [(x + np.cos(t) * q, y + np.sin(t) * q * g.uniform(0.85, 1.1)) for t, q in zip(th, rad)]
        im = Image.new('F', (s.W, s.Hh), 0); ImageDraw.Draw(im).polygon([(a * S, b * S) for a, b in pts], fill=1); m = np.asarray(im)
        m2 = blur(m, 1.6 * S); edt = distance_transform_edt(m > 0.5).astype(np.float32); hh = np.minimum(edt * 1.0, r * 0.95 * S) ** 0.62 * (r * S) ** 0.38 * 1.05 + blur(m, 3 * S) * 3 * S
        m_ = np.clip(blur(m, 0.7 * S / 2) * 1.3, 0, 1); upd = m_ >= s.A - 0.01
        s.H = np.where(upd & (m_ > 0.02), hh * m_, s.H); t0, t1 = tones[i % 4]; f1 = noise(s.Hh, s.W, 5 * S)[..., None]
        col = (np.array(t0, np.float32) * (1 - f1) + np.array(t1, np.float32) * f1) * (0.9 + 0.2 * noise(s.Hh, s.W, S)[..., None])
        s.C = np.where((upd & (m_ > 0.02))[..., None], col, s.C); s.A = np.maximum(s.A, m_)
        for _ in range(2): a = g.uniform(0, 6.28); s.dent([(x + np.cos(a) * r * 0.2, y + np.sin(a) * r * 0.2), (x + np.cos(a + 0.5) * r * 0.8, y + np.sin(a + 0.5) * r * 0.8)], 0.5, 1.4)
    return s.image(spec=0.12)
def weather(s, amt=1.0, rust=(104, 70, 48), x0=0, x1=999, pit=0.5):
    """cast-iron weathering: close pitting in the height field, patchy rust and a little uneven tone, over the part of the sprite between x0 and x1 (final px)"""
    inside = ((s.A > 0.5) & (s.xx >= x0 * S) & (s.xx <= x1 * S)).astype(np.float32); s.H = s.H - noise(s.Hh, s.W, int(1.1 * S)) * pit * S * inside
    s.tint(blur(((fbm(s, (6, 14)) > 0.66) * inside).astype(np.float32), 1.6 * S), rust, 0.32 * amt); s.C = s.C * (1 + (fbm(s, (3, 8))[..., None] - 0.5) * 0.18 * inside[..., None])
def grain(s, x0, x1, base, dark, seed=1, freq=2.4):
    """wood grain along x: streaks that wander with the noise, on the covered pixels between x0 and x1 (final px)"""
    m = ((s.A > 0.5) & (s.xx >= x0 * S) & (s.xx <= x1 * S)).astype(np.float32)[..., None]; t = 0.5 + 0.5 * np.sin(s.yy / S * freq + fbm(s, (3, 10)) * 7 + seed)
    col = np.array(base, np.float32) * (1 - t[..., None]) + np.array(dark, np.float32) * t[..., None]; s.C = s.C * (1 - m) + col * m * (0.92 + 0.16 * noise(s.Hh, s.W, S)[..., None])
def studs(s, x, rows, cy, R, col=(176, 178, 182), r=2.5, phase=0.0, n=8):
    """a ring of round-headed studs seen from the side: the stud at angle a sits at height R*sin(a) and is squeezed by cos(a)"""
    for k in range(n):
        a = phase + k * 2 * np.pi / n; c = np.cos(a)
        if c > -0.1: s.sphere(x, cy + R * np.sin(a), r * (0.55 + 0.45 * c), col, rough=0.5, stretch=0.55 + 0.45 * c)
def fuze_nose(s, x, cy, r=2.3, col=BRASS): s.sphere(x, cy, r, col, rough=0.4); s.dent([(x - r * .6, cy), (x + r * .6, cy)], 0.5, 0.7)
def rifling(s, x0, x1, cy, R, n=6, col=None, slope=3.0, w=0.9):
    """diagonal groove marks of the rifling pressed into a soft driving band"""
    for k in range(n): x = x0 + (x1 - x0) * (k + 0.5) / n; s.dent([(x - slope, cy - R * 0.86), (x + slope, cy + R * 0.86)], w, 1.3)
def capped_bolt():
    s = Sp('heavy'); f = ogive(11.5, 4, 57, 42, 0.5); s.rev(4, 57, 30, f, (74, 70, 70), colfn=lambda x: (118, 126, 140) if x > 42.5 else (74, 70, 70), rough=0.7)
    s.rev(9, 16, 30, lambda x: 12.1, COPPER, rough=0.5); rifling(s, 9, 16, 30, 12.1, 4, slope=2.0)                                                     # the copper driving band
    s.dent([(42.5, 18.5), (42.5, 41.5)], 1.2, 3.0); s.dent([(41.2, 19), (41.2, 41)], 0.5, 1.0)                                                       # the joint of the steel cap
    s.dent([(18, 30), (41, 30)], 0.7, 0.8); weather(s, 0.8, x0=17, x1=42.5, pit=0.6); weather(s, 0.15, x0=43, x1=60, pit=0.1); return s.image(spec=0.5, amb=0.4)
def whitworth():
    s = Sp('round'); f = ogive(5.6, 3, 42, 28, 0.8); s.rev(3, 42, 22, f, (116, 122, 134), rough=0.5); m = (s.A > 0.5) & (s.xx < 38 * S)
    for k, (lo, hi, fac) in enumerate(((-6, -2.8, 0.78), (-2.8, 2.8, 1.12), (2.8, 6, 0.88))):                                                   # the six-sided section: three facets of different brightness
        st = ((s.yy >= (22 + lo) * S) & (s.yy < (22 + hi) * S) & m)[..., None]; s.C = np.where(st, s.C * fac, s.C)
    for dy in (-2.8, 2.8): s.dent([(3.5, 22 + dy), (30, 22 + dy)], 0.5, 1.6)
    s.dent([(28.5, 16.5), (28.5, 27.5)], 0.6, 1.0); s.sphere(40.4, 22, 1.2, (168, 174, 186), rough=0.3); return s.image(spec=0.7, amb=0.35)
def sabot():
    s = Sp('round'); s.sphere(29, 22, 13.5, IRON); weather(s, 0.7, x0=15, x1=44)
    s.rev(3, 20, 22, lambda x: 12.4 if x > 4 else 10.5, WOOD, rough=0.5); grain(s, 3, 20, (156, 108, 62), (112, 76, 44), seed=2.0, freq=1.8)                     # the wooden sabot block behind the ball
    for xx in (9, 15): s.rev(xx - 1.1, xx + 1.1, 22, lambda x: 13.0, (150, 152, 158), rough=0.4); s.sphere(xx, 22 - 11.4, 0.8, (210, 212, 216), add=True); s.sphere(xx, 22 + 11.4, 0.8, (210, 212, 216), add=True)   # two tin straps with their tacks
    s.dent([(19.6, 10.5), (19.6, 33.5)], 0.8, 2.0); return s.image(spec=0.3, amb=0.5)
def studded():
    s = Sp('shell'); shell_body(s, 27, 4, 49, 11.5, 0.38, col=(66, 62, 62)); studs(s, 12, 0, 27, 11.2, phase=0.0); studs(s, 22, 0, 27, 11.2, phase=np.pi / 8)                # two rings of zinc studs, staggered
    fuze_nose(s, 49.5, 27, 2.0, (96, 92, 90)); s.dent([(4.8, 16.5), (4.8, 37.5)], 0.8, 1.4); weather(s, 0.9, x0=4, x1=49, pit=0.55); return s.image(spec=0.3, amb=0.4)
def exp_cup():
    s = Sp('shell'); shell_body(s, 27, 4, 49, 10.2, 0.42, col=(66, 62, 62), colfn=lambda x: (66, 62, 62))
    s.rev(3, 17, 27, lambda x: 12.9 - (x - 3) * 0.17 if x < 11 else 11.5 - (x - 11) * 0.15, COPPER, rough=0.5); s.rev(2.5, 5.5, 27, lambda x: 13.3, (206, 130, 80), rough=0.4)       # a flaring copper cup that the powder gas spreads into the rifling
    s.dent([(11.5, 15), (11.5, 39)], 0.8, 1.8); s.tint(blur(((fbm(s, (4, 9)) > 0.62) & (s.xx < 17 * S)).astype(np.float32), 1.5 * S), (86, 140, 110), 0.5)
    fuze_nose(s, 49.5, 27, 1.9, (96, 92, 90)); weather(s, 0.8, x0=17, x1=49); return s.image(spec=0.45, amb=0.4)
def hotchkiss():
    s = Sp('shell'); shell_body(s, 27, 4, 49, 11, 0.40, col=(66, 62, 62)); s.rev(4, 9, 27, lambda x: 11.2, (60, 58, 60))                                      # the iron cap behind the lead
    s.rev(9.5, 19.5, 27, lambda x: 12.0 - (x - 9.5) * 0.05, (126, 130, 142), rough=0.45); rifling(s, 9.5, 19.5, 27, 12, 4, slope=2.2)                    # the soft lead ring, rifling-marked
    s.dent([(9.2, 14.5), (9.2, 39.5)], 0.9, 2.2); s.dent([(19.8, 14.5), (19.8, 39.5)], 0.9, 2.0); fuze_nose(s, 49.5, 27, 1.9, (96, 92, 90)); weather(s, 0.8, x0=20, x1=49); weather(s, 0.5, x0=4, x1=9); return s.image(spec=0.35, amb=0.4)
def schenkl():
    s = Sp('shell'); shell_body(s, 27, 4, 49, 11, 0.40, col=(66, 62, 62)); s.rev(3, 17.5, 27, lambda x: 11.9 + (0.5 if x < 5 else 0), (192, 160, 112), rough=0.6)
    for xx in np.arange(5.5, 17, 2.2): s.dent([(xx, 16), (xx + 0.4, 38)], 0.5, 0.7)                                                                     # the glued layers of the papier-mache sabot
    s.C = s.C * (1 + 0.12 * (fbm(s, (2, 5))[..., None] - 0.5) * (s.xx < 17.5 * S)[..., None]); s.rev(15.8, 17.8, 27, lambda x: 12.1, (92, 88, 88)); s.dent([(18, 14.8), (18, 39.2)], 0.8, 1.6)
    fuze_nose(s, 49.5, 27, 1.9, (96, 92, 90)); weather(s, 0.8, x0=18, x1=49); return s.image(spec=0.15, amb=0.5)
def james():
    s = Sp('shell'); shell_body(s, 27, 4, 49, 11.5, 0.38, col=(128, 132, 142)); m = (s.A > 0.5)
    for k in range(-5, 6): s.dent([(10 + k * 2.2, 16), (30 + k * 2.2, 38)], 0.45, 0.9)                                                                   # shallow spiral flutes in the lead coat
    for xx in (11, 24): s.rev(xx - 1.0, xx + 1.0, 27, lambda x: 12.3, (104, 108, 120), rough=0.4)
    s.tint(blur(((fbm(s, (5, 12)) > 0.62) & m).astype(np.float32), 1.5 * S), (176, 178, 184), 0.25); fuze_nose(s, 49.5, 27, 2.0, (150, 152, 160)); return s.image(spec=0.3, amb=0.5)
def winged():
    s = Sp('heavy'); s.sphere(30, 30, 16.5, (66, 62, 62)); weather(s, 0.8, pit=0.5)
    for a in (45, 135, 225, 315):
        c, sn = np.cos(np.radians(a)), np.sin(np.radians(a)); p = [(30 + c * 13, 30 + sn * 13), (30 + c * 28.5 - sn * 5.2, 30 + sn * 28.5 + c * 5.2), (30 + c * 28.5 + sn * 5.2, 30 + sn * 28.5 - c * 5.2)]
        s.poly(p, (96, 92, 92), 1.6); s.line([(30 + c * 14, 30 + sn * 14), (30 + c * 27.5, 30 + sn * 27.5)], (118, 114, 114), 0.9, 2); s.sphere(30 + c * 17, 30 + sn * 17, 1.0, (150, 146, 146), add=True)    # a riveted iron vane with a stiffening rib
    s.sphere(30, 30, 16.5, (66, 62, 62)); weather(s, 0.8, x0=12, x1=48, pit=0.5); return s.image(spec=0.3, amb=0.4)
def fin_arrow():
    s = Sp('round'); s.rev(5, 42, 22, lambda x: 2.1 if x < 33 else max(0.3, 4.2 * (1 - ((x - 33) / 9.5) ** 1.8) ** 0.6), (116, 122, 134), rough=0.5)
    for sgn in (-1, 1):
        s.poly([(4, 22), (15, 22), (12, 22 + sgn * 11), (2.5, 22 + sgn * 9.5)], WOOD, 1.1)                                                              # the wooden fins
    grain(s, 2, 15, (166, 118, 70), (118, 82, 48), seed=1.0, freq=2.8); s.rev(14, 17.5, 22, lambda x: 3.8, BRASS, rough=0.4); s.dent([(7, 22), (14, 22)], 0.4, 0.8); return s.image(spec=0.4)

def shell_sphere(fuse=None, band=None, plug=False):
    s = Sp('shell'); iron_ball(s, 26, 28, 23.5)
    s.dent([(26 - 23, 28), (26 + 23, 28)], 0.6, 1.2)
    return s
def fuse_stub(s, cx, cy, col=BRASS, ang=-45, ln=9, w=4.2):
    a = np.radians(ang); dx, dy = np.cos(a), np.sin(a); s.line([(cx, cy), (cx + dx * ln, cy + dy * ln)], col, w, 5); s.sphere(cx + dx * ln, cy + dy * ln, w * 0.55, (212, 176, 90))
FUZ = (np.cos(np.radians(-62)), np.sin(np.radians(-62)))
def iron_shell(seed=1, ears=True):
    """a round shell: pitted cast iron, the mould seam, two lifting-ear holes and a raised boss where the fuze hole is"""
    s = Sp('shell'); s.sphere(26, 28, 23.5, (62, 58, 58), rough=1.0); weather(s, 1.0, pit=0.6)
    s.dent([(26 - 23, 28.5), (26 + 23, 28.5)], 0.6, 1.4)
    if ears:
        for a in (205, 335): x, y = 26 + np.cos(np.radians(a)) * 19, 28 + np.sin(np.radians(a)) * 19; s.sphere(x, y, 2.0, (30, 28, 28)); s.dent([(x, y), (x, y)], 1.8, 2.2)
    bx, by = 26 + FUZ[0] * 22.5, 28 + FUZ[1] * 22.5; s.sphere(bx, by, 4.6, (74, 70, 70), add=True); return s, (bx, by)
def bormann(s, bx, by):
    """a Bormann time fuze: a brass drum screwed into the fuze hole, its top face a ring of graduations and a pin"""
    ox, oy = FUZ[0] * 3.0, FUZ[1] * 3.0; s.sphere(bx + ox, by + oy, 4.2, (150, 112, 44), rough=0.4); s.sphere(bx + ox * 1.6, by + oy * 1.6, 3.0, (182, 142, 62), rough=0.3)
    a0 = np.arctan2(FUZ[1], FUZ[0]) + np.pi / 2
    for k in range(-3, 4): a = a0 + k * 0.24; s.dent([(bx + ox * 1.6 + np.cos(a) * 1.0, by + oy * 1.6 + np.sin(a) * 1.0), (bx + ox * 1.6 + np.cos(a) * 2.8, by + oy * 1.6 + np.sin(a) * 2.8)], 0.3, 0.5)
def wood_fuze(s, bx, by):
    """a wooden (beech) fuze plug driven into the hole, tapered, with the fuze composition and a paper cap on its end"""
    x1, y1 = bx + FUZ[0] * 8.5, by + FUZ[1] * 8.5
    s.line([(bx, by), (x1, y1)], (196, 156, 102), 5.4, 4.0, rough=0.6); s.line([(bx + FUZ[0] * 1.5 - FUZ[1] * 1.2, by + FUZ[1] * 1.5 + FUZ[0] * 1.2), (x1 - FUZ[1] * 1.2, y1 + FUZ[0] * 1.2)], (150, 108, 62), 0.6, 0.8)
    s.sphere(x1, y1, 2.2, (214, 196, 150), rough=0.8); s.sphere(x1 + FUZ[0] * 0.5, y1 + FUZ[1] * 0.5, 1.0, (92, 60, 40))
def window(s, base, a0, a1, fill):
    """cut a wedge-shaped window into the shell wall and show what is inside: fill(t) draws the inside on a fresh sprite t"""
    t = Sp('shell'); t.sphere(26, 28, 20.5, (34, 30, 30), rough=0.8); fill(t); im = Image.new('F', (s.W, s.Hh), 0)
    ImageDraw.Draw(im).polygon([(26 * S, 28 * S)] + [((26 + np.cos(np.radians(a)) * 40) * S, (28 + np.sin(np.radians(a)) * 40) * S) for a in np.linspace(a0, a1, 12)], fill=1)
    m = np.asarray(im) * (np.sqrt((s.xx - 26 * S) ** 2 + (s.yy - 28 * S) ** 2) < 21 * S); m = blur(m.astype(np.float32), 0.5 * S / 2)[..., None]
    s.C = s.C * (1 - m) + t.C * m; s.H = s.H * (1 - m[..., 0]) + (t.H - 5 * S) * m[..., 0]
def packed_lead(t, rows=((12, 20), (20, 28), (28, 36)), r=3.4):
    g = np.random.default_rng(4)
    for yi, y in enumerate(range(12, 46, 6)):
        for xi in range(8):
            x = 8 + xi * 6.3 + (3.1 if yi % 2 else 0)
            t.sphere(x, y, r * g.uniform(0.95, 1.04), (120, 122, 132), rough=0.45, add=True)
def shrapnel():
    s, (bx, by) = iron_shell(); bormann(s, bx, by); window(s, s, 100, 215, lambda t: (packed_lead(t), t.line([(26, 30), (30, 7)], (70, 66, 64), 3.2, 4)))       # lead balls packed round the bursting charge tube
    return s.image(spec=0.3, amb=0.42)
def diaphragm():
    s, (bx, by) = iron_shell(); bormann(s, bx, by)
    def fill(t):
        t.line([(6, 34), (46, 34)], (150, 152, 158), 2.0, 3)                                           # Boxer's iron diaphragm: the balls above it, the bursting charge (dark powder) below
        for yi, y in enumerate(range(10, 32, 6)):
            for xi in range(8): t.sphere(8 + xi * 6.3 + (3.1 if yi % 2 else 0), y, 3.4, (120, 122, 132), rough=0.45, add=True)
        t.sphere(26, 42, 9, (28, 24, 24), add=True)
    window(s, s, 110, 220, fill); return s.image(spec=0.3, amb=0.42)
def segment():
    s, (bx, by) = iron_shell(ears=False)
    for a in range(0, 180, 30):
        t = np.radians(a); s.dent([(26 + np.cos(t) * 23, 28 + np.sin(t) * 23), (26 - np.cos(t) * 23, 28 - np.sin(t) * 23)], 0.9, 2.6)               # the meridian grooves where the wall breaks into segments
    for r in (7, 14, 20): s.rev(0, 0, 0, lambda x: 0, IRON) if False else None
    for yy in (14, 28, 42): s.dent([(26 - np.sqrt(max(0, 23.5 ** 2 - (yy - 28) ** 2)), yy), (26 + np.sqrt(max(0, 23.5 ** 2 - (yy - 28) ** 2)), yy)], 0.7, 1.8)
    bormann(s, bx, by); return s.image(spec=0.25, amb=0.42)
def common_shell():
    s, (bx, by) = iron_shell(); wood_fuze(s, bx, by); return s.image(spec=0.25, amb=0.42)
def blind_shell():
    s, (bx, by) = iron_shell(); s.sphere(bx, by, 3.6, (88, 84, 82), add=True); s.dent([(bx - 2.6, by + 0.8), (bx + 2.6, by - 0.8)], 0.7, 1.4)             # a flat iron plug where a fuze would go
    s.tint(s.disc_mask(26, 28, 23.5) * (np.abs(s.yy - 28 * S) < 2.4 * S), (216, 214, 206), 0.55); return s.image(spec=0.25, amb=0.42)                    # a whitewashed band marks a shell without a fuze
def dynamite():
    s = Sp('shell'); cy = 27; s.rev(9, 38, cy, lambda x: 8.6, (92, 94, 98), rough=0.5, colfn=lambda x: RED if 19 < x < 25 else (92, 94, 98))
    s.rev(37, 50, cy, ogive(8.6, 37, 50, 38, 0.2) if False else (lambda x: 8.6 * (1 - ((x - 37) / 13.5) ** 1.8) ** 0.55), (190, 150, 70), rough=0.4)            # the brass nose with its fuze
    s.rev(3, 9.5, cy, lambda x: 3.0, (84, 82, 84), rough=0.6)
    for sg in (-1, 1): s.poly([(2, cy), (12, cy), (12.5, cy + sg * 9), (3, cy + sg * 12)], (126, 124, 128), 1.2)                                                    # the tail vanes of an aerial torpedo
    s.dent([(9.5, cy - 8), (9.5, cy + 8)], 0.8, 1.6); s.dent([(37.5, cy - 8), (37.5, cy + 8)], 0.8, 1.6); weather(s, 0.15, pit=0.08); return s.image(spec=0.4, amb=0.42)

RAMP = np.array([(34, 20, 20), (120, 22, 14), (214, 54, 18), (250, 130, 30), (255, 206, 96), (255, 244, 200)], np.float32)
def fire_col(T):
    k = np.clip(T, 0, 0.999) * 5; i0 = k.astype(int); fr = (k - i0)[..., None]; return RAMP[i0] * (1 - fr) + RAMP[np.minimum(i0 + 1, 5)] * fr
def emit_add(s, mask, T, w=0.95):
    if s.emit is None: s.emit = np.zeros((s.Hh, s.W, 3), np.float32); s.emw = np.zeros((s.Hh, s.W), np.float32)
    m = np.clip(mask, 0, 1); s.emit = np.where(m[..., None] > 0.02, fire_col(T), s.emit); s.emw = np.maximum(s.emw, m * w)
def flame(s, x, y, h, w, ang=-90, seed=1, hot=1.0):
    """a tongue of flame from (x, y), length h and width w, leaning/wavering a little: hot white-yellow at the root, orange to red at the licking tip"""
    g = np.random.default_rng(seed); a = np.radians(ang); ax, ay = np.cos(a), np.sin(a); dx, dy = s.xx / S - x, s.yy / S - y; u = (dx * ax + dy * ay) / h; v = -dx * ay + dy * ax
    wob = g.uniform(-0.12, 0.12) * h * np.sin(np.clip(u, 0, 1) * 5 + g.uniform(0, 6)); prof = 0.5 * w * np.sin(np.pi * np.clip(u, 0.001, 1) ** 0.55) * (1 - 0.25 * np.clip(u, 0, 1))
    m = np.clip((prof - np.abs(v - wob)) * S / (0.9 * S) + 0.5, 0, 1) * ((u > 0) & (u < 1)); T = np.clip(hot * (1.0 - 0.85 * np.clip(u, 0, 1) ** 0.8) + (fbm(s, (2, 5)) - 0.5) * 0.35, 0, 1)
    s.put(m, 1.5 * S, (250, 140, 40), 0.5); s.A = np.maximum(s.A, m); emit_add(s, m, T)
def molten_shell():
    s, (bx, by) = iron_shell(); g = np.zeros((s.Hh, s.W), np.float32); rg = np.random.default_rng(6)
    pts = [(26 - 23, 28.5), (26 + 23, 28.5)]
    for k in range(4):                                                    # the iron inside has cracked the shell along the seam and across the wall
        x, y = 26 + rg.uniform(-14, 14), 28 + rg.uniform(-12, 12); pp = [(x, y)]
        for j in range(5): x += rg.uniform(-4, 4); y += rg.uniform(-2, 6); pp.append((x, y))
        im = Image.new('F', (s.W, s.Hh), 0); ImageDraw.Draw(im).line([(a * S, b * S) for a, b in pp], fill=1, width=int(1.3 * S)); g = np.maximum(g, blur(np.asarray(im), 0.9))
    im = Image.new('F', (s.W, s.Hh), 0); ImageDraw.Draw(im).line([(a * S, b * S) for a, b in [(5 * S / S, 28.5), (47, 28.5)]], fill=1, width=int(0.9 * S)); g = np.maximum(g, blur(np.asarray(im), 0.7) * (noise(s.Hh, s.W, 4 * S) > 0.3))
    inside = (s.A > 0.5).astype(np.float32); emit_add(s, np.clip(g * 1.6, 0, 1) * inside, 0.55 + 0.4 * fbm(s, (3, 8)), 0.9)
    emit_add(s, s.disc_mask(bx, by, 4.4), 0.95, 0.98); s.sphere(bx + FUZ[0] * 3, by + FUZ[1] * 3, 3.0, (255, 150, 40), add=True)                            # the white-hot iron at the open fuze hole
    dr = Image.new('F', (s.W, s.Hh), 0); ImageDraw.Draw(dr).line([(bx * S, by * S), ((bx + 3) * S, (by + 12) * S)], fill=1, width=int(2.0 * S)); dm = blur(np.asarray(dr), 0.8); s.put(dm, 2 * S, (250, 120, 30), 0.5); s.A = np.maximum(s.A, dm); emit_add(s, dm, 0.7, 0.95)
    return s.image(spec=0.15, amb=0.5)
def greek_fire():
    s = Sp('shell'); s.sphere(26, 35, 16.5, (96, 60, 40), rough=1.0); weather(s, 0.5, rust=(70, 50, 36), pit=0.5)                                          # a clay-and-iron pot of the burning mixture, pitch-black with soot
    s.tint(blur(((fbm(s, (4, 10)) > 0.5) & (s.A > 0.5)).astype(np.float32), 2 * S), (30, 26, 24), 0.7); s.dent([(10, 35), (42, 35)], 0.8, 1.6)
    for xx in (17, 26, 35): s.rev(xx - 1.4, xx + 1.4, 22, lambda x: 1.0, (40, 36, 34)) if False else s.sphere(xx, 21.0 + abs(xx - 26) * 0.35, 2.4, (30, 28, 28))                   # three vents
    for i, (xx, hh, ang) in enumerate(((17, 17, -100), (26, 22, -90), (35, 16, -80))): flame(s, xx, 20.6 + abs(xx - 26) * 0.2, hh, 8.5, ang, seed=i + 3)
    return s.image(spec=0.1, amb=0.55)
def stinkpot():
    s = Sp('shell'); s.sphere(26, 32, 19, (128, 76, 46), rough=0.9)
    s.rev(20.5, 31.5, 12, lambda x: 6.2, (122, 70, 44), rough=0.9); s.rev(19.5, 32.5, 8.2, lambda x: 7.4, (134, 80, 48), rough=0.5)                          # the neck and rolled lip of a clay jar
    s.sphere(26, 7, 5.4, (186, 150, 96), rough=0.8); s.sphere(26, 5.5, 2.4, (130, 96, 60))                                                                    # the mouth sealed with a plug of wax and rag, a fuse tail on top
    g = np.random.default_rng(2)
    for k in range(-4, 5):                                                                                                                                  # rope netting round the belly
        s.dent([(26 + k * 5 - 12, 14), (26 + k * 5 + 12, 50)], 0.8, 1.6); s.dent([(26 + k * 5 + 12, 14), (26 + k * 5 - 12, 50)], 0.8, 1.6)
    s.tint(s.A * (fbm(s, (3, 8)) > 0.6), (84, 52, 36), 0.45); s.tint(s.A * (np.abs(s.yy - 20 * S) < 1.2 * S), (206, 176, 120), 0.8); return s.image(spec=0.35, amb=0.45)
def quicklime():
    s = Sp('shell'); s.sphere(26, 28, 23.5, (226, 222, 210), rough=0.7); inside = (s.A > 0.5).astype(np.float32)
    s.H = s.H - noise(s.Hh, s.W, int(1.3 * S)) * 0.9 * S * inside; s.tint(blur(((fbm(s, (5, 12)) > 0.62) * inside).astype(np.float32), 1.8 * S), (196, 190, 176), 0.55)
    g = np.random.default_rng(9)
    for k in range(5): a = g.uniform(0, 6.28); x, y = 26 + np.cos(a) * g.uniform(4, 16), 28 + np.sin(a) * g.uniform(4, 16); s.dent([(x, y), (x + g.uniform(-9, 9), y + g.uniform(-9, 9)), (x + g.uniform(-9, 9), y + g.uniform(-9, 9))], 0.45, 0.9)    # crazing of the lime-washed shell
    bx, by = 26 + FUZ[0] * 22, 28 + FUZ[1] * 22; s.sphere(bx, by, 4.2, (150, 40, 34), rough=0.5, add=True); s.sphere(bx + FUZ[0] * 0.8, by + FUZ[1] * 0.8, 2.4, (176, 56, 44), add=True)     # the red wax seal of the plug
    s.dent([(2.5, 28.5), (49.5, 28.5)], 0.6, 1.2); return s.image(spec=0.12, amb=0.55)
def light_ball():
    s = Sp('shell'); s.sphere(26, 28, 23.5, (66, 52, 36), rough=1.0); inside = (s.A > 0.5).astype(np.float32); s.H = s.H - noise(s.Hh, s.W, int(1.2 * S)) * 0.7 * S * inside               # a canvas bag soaked in pitch
    s.C = s.C * (1 + 0.15 * (np.sin(s.xx / S * 2.7) * np.sin(s.yy / S * 2.7))[..., None] * inside[..., None])
    for k in range(-5, 6): s.dent([(26 + k * 5.2 - 22, 4), (26 + k * 5.2 + 22, 52)], 0.9, 2.0); s.dent([(26 + k * 5.2 + 22, 4), (26 + k * 5.2 - 22, 52)], 0.9, 2.0)   # the cord net that holds it
    s.tint(blur(((fbm(s, (4, 9)) > 0.64) * inside).astype(np.float32), 1.5 * S), (24, 20, 18), 0.6)
    bx, by = 26 + FUZ[0] * 21, 28 + FUZ[1] * 21; s.sphere(bx, by, 3.2, (30, 26, 24), add=True); flame(s, bx, by, 13, 7.5, -80, seed=11, hot=0.9); return s.image(spec=0.05, amb=0.55)
def star_shell():
    """the period star shell: a hollow iron shell packed with pyrotechnic stars round a bursting charge, a wooden fuze in the hole; shown with a window cut in the wall"""
    s, (bx, by) = iron_shell(); wood_fuze(s, bx, by); g = np.random.default_rng(12)
    def fill(t):
        t.line([(26, 30), (30, 7)], (96, 84, 70), 3.4, 4)
        for yi, y in enumerate(range(12, 46, 6)):
            for xi in range(8):
                x = 8 + xi * 6.3 + (3.1 if yi % 2 else 0); c = (214, 200, 176) if (xi + yi) % 3 else (222, 170, 150)
                t.box(x - 2.6, y - 2.6, x + 2.6, y + 2.6, c, 3.4, rad=0.5); t.sphere(x + 1.2, y - 1.2, 0.9, (255, 170, 60), add=True)            # each star: a small square block of composition with a lit priming spot
    window(s, s, 100, 215, fill); return s.image(spec=0.2, amb=0.45)

def parachute():
    s = Sp('shell'); cx = 26; top = 5; rim = 22
    s.poly([(2, rim), (50, rim)] + [(cx + np.cos(t) * 24, rim - np.sin(t) * 17 * 1.0) for t in np.linspace(0.0, np.pi, 17)][::-1][:0] + [(cx - 24 * np.cos(t), rim - 17 * np.sin(t)) for t in np.linspace(0, np.pi, 18)], (232, 226, 212), 5)   # the silk canopy
    for k in range(7):                                                                                                                                       # gores
        a = np.pi * k / 6; x = cx - 24 * np.cos(a); s.dent([(x, rim), (cx + (x - cx) * 0.55, rim - 17 * np.sin(a) * 0.95)], 0.7, 1.6)
    s.tint(s.A * (s.yy < (rim + 2) * S) * (np.abs(((s.xx / S - cx) / 24)) > 0.7) * 0, (200, 200, 190), 0)
    for k in range(-3, 4): s.dent([(cx + k * 8.2, rim), (cx + k * 8.2, rim)], 0.1, 0.1)
    for xx in (4, 14, 26, 38, 48): s.line([(xx, rim + 1), (26 + (xx - 26) * 0.15, 40)], (150, 142, 124), 0.55, 1)                                              # shroud lines to the flare
    s.rev(20, 32, 44, lambda x: 5.2, (86, 84, 88), rough=0.6) if False else None
    s.sphere(26, 44, 6.4, (86, 82, 80), rough=0.6); s.sphere(26, 50, 3.8, (255, 214, 120), add=True); emit_add(s, s.disc_mask(26, 50.5, 4.2), 0.9, 0.95)    # the flare hanging below it, burning white
    return s.image(spec=0.1, amb=0.6)
def smoke_ball():
    s = Sp('shell'); s.sphere(26, 38, 15.5, (74, 66, 56), rough=1.0); inside = (s.A > 0.5).astype(np.float32); s.H = s.H - noise(s.Hh, s.W, int(1.2 * S)) * 0.5 * S * inside
    s.C = s.C * (1 + 0.12 * (np.sin(s.xx / S * 2.6) * np.sin(s.yy / S * 2.6))[..., None] * inside[..., None])
    for k in range(-3, 4): s.dent([(26 + k * 5 - 12, 24), (26 + k * 5 + 12, 52)], 0.8, 1.6)
    g = np.random.default_rng(5)
    for (x, y, r, c) in ((26, 25, 4.4, 214), (22, 17, 6.2, 196), (31, 11, 7.0, 184), (24, 5, 5.6, 170), (36, 7, 4.2, 160)):                                         # the smoke rolling up, lighter and wider as it climbs
        pc = (c, c, c + 4); s.sphere(x, y, r, pc, rough=0.5, add=False)
        for _ in range(3): s.sphere(x + g.uniform(-r, r) * 0.7, y + g.uniform(-r, r) * 0.5, r * 0.6, (c - 14, c - 14, c - 8), rough=0.5, add=True)
    return s.image(spec=0.03, amb=0.62)
def message():
    s = Sp('shell'); cy = 27; s.rev(6, 40, cy, lambda x: 12, BRASS, rough=0.4); s.rev(39, 47.5, cy, lambda x: 11.5 * (1 - ((x - 39) / 8.5) ** 2.2) ** 0.5 + 0.6, (212, 176, 90), rough=0.35)    # the carrier and its screw-on nose
    for k in range(0, 4): s.dent([(36.5 + k * 0.9, cy - 11), (36.5 + k * 0.9, cy + 11)], 0.4, 0.8)                                                                        # thread
    s.dent([(10.5, cy - 12), (10.5, cy + 12)], 0.8, 1.2); s.dent([(33, cy - 12), (33, cy + 12)], 0.7, 1.0); s.line([(6.2, cy - 8), (6.2, cy + 8)], (110, 86, 40), 1.4, 2)
    s.rev(1.5, 7, cy, lambda x: 8, PAPER, rough=0.9); s.line([(1.5, cy - 4), (6, cy - 4.2)], (170, 150, 110), 0.6, 1); s.line([(1.5, cy + 1), (6, cy + 1.2)], (170, 150, 110), 0.6, 1)   # the rolled message in the open base
    s.line([(14, 33), (28, 33)], (200, 40, 40), 2.2, 2); s.tint(s.A * (fbm(s, (4, 9)) > 0.64), (120, 90, 40), 0.3); return s.image(spec=0.5, amb=0.4)
def blank():
    s = Sp('shell'); cy = 27; s.rev(9, 43, cy, lambda x: 13.5 * np.sin((x - 9) / 34 * 3.14) ** 0.4, (212, 196, 150), rough=0.9)                                # a cartridge: a serge bag of powder
    inside = (s.A > 0.5).astype(np.float32); s.C = s.C * (1 + 0.16 * (np.sin(s.xx / S * 2.4) * np.sin(s.yy / S * 2.4))[..., None] * inside[..., None]); s.tint(blur(((fbm(s, (3, 8)) > 0.6) * inside).astype(np.float32), 1.4 * S), (150, 120, 84), 0.4)
    for xx in (10.5, 41.5): s.rev(xx - 1.4, xx + 1.4, cy, lambda x: 6.8, ROPE, rough=0.6)
    s.line([(42, cy), (48, cy - 2.5)], ROPE, 1.8, 2); s.line([(10, cy), (4, cy + 2.5)], ROPE, 1.8, 2); s.dent([(12, cy - 5), (40, cy - 5)], 0.5, 1.0); return s.image(spec=0.05, amb=0.58)

def link(s, x, y, w=7, h=4.2, col=(76, 72, 72), vertical=False):
    im = Image.new('F', (s.W, s.Hh), 0); d = ImageDraw.Draw(im)
    bb = [(x - w / 2) * S, (y - h / 2) * S, (x + w / 2) * S, (y + h / 2) * S] if not vertical else [(x - h / 2) * S, (y - w / 2) * S, (x + h / 2) * S, (y + w / 2) * S]
    d.ellipse(bb, outline=1, width=int(1.5 * S)); m = blur(np.asarray(im), 0.8); s.put(m, blur(m, 1.4 * S) * 3 * S, col)
FE = (62, 58, 58)
def dome(s, xc, cy, r, side, col=FE):
    """half a cannonball seen from the side: a dome with its flat face at xc, side=-1 for the dome that lies to the left"""
    x0, x1 = (xc - r, xc) if side < 0 else (xc, xc + r); s.rev(x0, x1, cy, lambda x: float(np.sqrt(max(0.0, r * r - (x - xc) ** 2))), col, rough=1.0)
    s.dent([(xc + (0.7 if side < 0 else -0.7), cy - r * 0.95), (xc + (0.7 if side < 0 else -0.7), cy + r * 0.95)], 0.7, 1.4)                               # the rim of the flat face
def chain_run(s, x0, x1, cy, n, w=7.0, h=4.4, col=(84, 80, 80)):
    """links that alternate between face-on rings and edge-on bars, as a real chain lies"""
    for i in range(n):
        x = x0 + (x1 - x0) * (i + 0.5) / n
        if i % 2 == 0: link(s, x, cy, w * 1.05, h, col)
        else: s.line([(x - w * 0.5, cy), (x + w * 0.5, cy)], col, 2.1, 3.2); s.sphere(x - w * 0.5, cy, 1.4, col, add=True); s.sphere(x + w * 0.5, cy, 1.4, col, add=True)
def eye(s, x, cy, col=(96, 92, 92)): link(s, x, cy, 4.2, 4.2, col)
def sliding_bar():
    s = Sp('bar'); s.line([(7, 13), (65, 13)], (84, 82, 86), 3.2, 4, rough=0.6)
    dome(s, 25, 13, 10.5, -1); dome(s, 47, 13, 10.5, 1)
    for x in (7, 65): s.box(x - 2.2, 10.4, x + 2.2, 15.6, (96, 94, 98), 5, rad=0.8)                                            # the squared stops at the ends of the bar
    for x in (25, 47): s.rev(x - 1.4, x + 1.4, 13, lambda xx: 4.6, (110, 106, 108), rough=0.5)                               # the collars the half-balls slide through
    s.dent([(30, 12), (42, 12)], 0.4, 0.8); weather(s, 0.9, pit=0.45); return s.image(spec=0.35, amb=0.42)
def angel():
    s = Sp('chain'); dome(s, 19, 12.5, 10.5, -1); dome(s, 53, 12.5, 10.5, 1); eye(s, 21.2, 12.5); eye(s, 50.8, 12.5); chain_run(s, 23.5, 48.5, 12.5, 5, 6.2, 4.0)
    weather(s, 0.9, pit=0.45); return s.image(spec=0.3, amb=0.42)
def star_shot():
    s = Sp('chain'); hub = (36, 12.5); ends = ((8, 3.5), (8, 21.5), (64, 3.5), (64, 21.5))
    for e in ends: s.line([hub, e], (92, 88, 90), 3.0, 4, rough=0.7)
    for e in ends:
        a = np.arctan2(e[1] - hub[1], e[0] - hub[0]); s.sphere(e[0] - np.cos(a) * 1.5, e[1] - np.sin(a) * 1.5, 4.1, FE); s.dent([(e[0] - 3 * np.sin(a) - np.cos(a) * 6, e[1] + 3 * np.cos(a) - np.sin(a) * 6), (e[0] + 3 * np.sin(a) - np.cos(a) * 6, e[1] - 3 * np.cos(a) - np.sin(a) * 6)], 0.5, 1.0)
    s.sphere(hub[0], hub[1], 4.4, (96, 92, 94), rough=0.5); link(s, hub[0], hub[1], 5.2, 5.2, (118, 114, 116)); weather(s, 0.9, pit=0.4); return s.image(spec=0.35, amb=0.42)
def dismantling():
    s = Sp('chain'); dome(s, 11, 12.5, 7.5, -1); dome(s, 61, 12.5, 7.5, 1); chain_run(s, 12, 60, 12.5, 9, 6.8, 4.2)
    for x in (24, 36, 48):
        for sg in (-1, 1): s.poly([(x - 2.8, 12.5 + sg * 1.5), (x + 2.8, 12.5 + sg * 1.5), (x, 12.5 + sg * 11.5)], (108, 106, 112), 3.6); s.box(x - 3.3, 12.5 + sg * 1.5 - 1, x + 3.3, 12.5 + sg * 1.5 + 1, (84, 82, 86), 3)    # a forged spike on a collar
    weather(s, 0.8, pit=0.4); return s.image(spec=0.35, amb=0.42)

# ---- the parts of the linked shots (chain, sliding bar, scissor star): they fly as separate bodies, so each part has its own small sprite; origin = the joint ----
def part_half():
    s = Sp('half'); dome(s, 12.5, 12, 10.5, -1); s.rev(11, 13.5, 12, lambda x: 2.6, (104, 100, 102), rough=0.5); weather(s, 0.8, pit=0.4); return s.image(spec=0.35, amb=0.42)
def part_linkf():
    s = Sp('linkf'); link(s, 6.5, 4.5, 11.5, 7.0, (88, 84, 84)); return s.image(spec=0.3, amb=0.45)
def part_linke():
    s = Sp('linke'); s.line([(1.5, 2.5), (11.5, 2.5)], (84, 80, 80), 3.0, 3.4); s.sphere(1.8, 2.5, 1.6, (96, 92, 92), add=True); s.sphere(11.2, 2.5, 1.6, (96, 92, 92), add=True); return s.image(spec=0.3, amb=0.45)
def part_spike():
    s = Sp('spike')
    for sg in (-1, 1): s.poly([(3.5, 12.5 + sg * 1.5), (9.5, 12.5 + sg * 1.5), (6.5, 12.5 + sg * 11.5)], (108, 106, 112), 3.6)
    s.box(3, 11.5, 10, 13.5, (84, 82, 86), 3); return s.image(spec=0.35, amb=0.42)
def part_rod():
    s = Sp('rod'); s.line([(4, 4.5), (146, 4.5)], (88, 86, 90), 3.2, 4, rough=0.6)
    for x in (4, 146): s.box(x - 2.2, 1.7, x + 2.2, 7.3, (98, 96, 100), 5, rad=0.8)
    weather(s, 0.8, pit=0.35); return s.image(spec=0.35, amb=0.42)
def part_blade():
    s = Sp('blade'); s.line([(10, 10), (68, 10)], (94, 90, 92), 3.0, 4, rough=0.7); s.sphere(10, 10, 9.2, FE); s.sphere(68, 10, 9.2, FE); s.sphere(39, 10, 1.6, (120, 116, 118), add=True)       # a ball on each end, nearly the size of a chain shot's ball
    weather(s, 0.8, pit=0.35); return s.image(spec=0.35, amb=0.42)
def part_hub():
    s = Sp('hub'); s.sphere(5.5, 5.5, 4.6, (112, 108, 110), rough=0.5); s.sphere(5.5, 5.5, 1.8, (150, 146, 148), add=True); return s.image(spec=0.5, amb=0.4)
RIGPIC = {'RigHalf': (part_half, 12.5, 12), 'RigLinkF': (part_linkf, 6.5, 4.5), 'RigLinkE': (part_linke, 6.5, 2.5), 'RigSpike': (part_spike, 6.5, 12.5), 'RigRod': (part_rod, 75, 4.5), 'RigBlade': (part_blade, 39, 10), 'RigHub': (part_hub, 5.5, 5.5)}



def tin_can(s, x0, x1, cy, r, col=(150, 152, 158), lid=(108, 110, 116), rust=0.5):
    """a sheet-tin can on its side: lapped seam along the top, rolled rims at both ends, scuffs and rust"""
    s.rev(x0, x1, cy, lambda x: r, col, rough=0.5); s.rev(x0 - 0.8, x0 + 1.6, cy, lambda x: r + 0.9, lid, rough=0.4); s.rev(x1 - 1.6, x1 + 0.8, cy, lambda x: r + 0.9, lid, rough=0.4)
    s.dent([(x0 + 2, cy - r * 0.55), (x1 - 2, cy - r * 0.55)], 0.5, 0.9)
    for xx in np.arange(x0 + 3, x1 - 2, 3.6): s.sphere(xx, cy - r * 0.55, 0.7, (200, 202, 208), add=True)                                                    # the rivets of the seam
    weather(s, rust, x0=x0, x1=x1, pit=0.25)
def spill(s, pts, col, r, rough=0.9):
    for (x, y) in pts: s.sphere(x, y, r, col, rough=rough)
def canister():
    s = Sp('small'); tin_can(s, 3, 27, 21.5, 13.0); s.rev(2, 4, 21.5, lambda x: 12, WOOD)
    spill(s, [(33, 14.5), (33, 22), (33, 29.5), (38.5, 18), (38.5, 26), (30, 18), (30, 25.5)][::-1], (58, 54, 52), 4.7); return s.image(spec=0.4, amb=0.45)
def double_canister():
    s = Sp('small'); tin_can(s, 2, 15, 21.5, 12.2, (140, 142, 148)); tin_can(s, 15, 28, 21.5, 12.2, (156, 158, 164)); s.rev(14, 16.4, 21.5, lambda x: 13.2, COPPER, rough=0.5); s.rev(1, 3, 21.5, lambda x: 11.4, WOOD)
    spill(s, [(36, 21.5), (35, 14), (35, 29), (40, 17.5), (40, 25.5)], (58, 54, 52), 4.3); return s.image(spec=0.4, amb=0.45)
def quilted():
    s = Sp('round'); s.box(8, 36, 35, 41, (60, 56, 56), 7, rad=1.0)                                                                                          # the iron plate under the shot
    for ti, y in enumerate((29.5, 20, 10.5)):
        for x in (12.5, 21.5, 30.5): s.sphere(x + (ti % 2) * 0.0, y, 5.4, CANVAS, rough=0.6)                                                                  # nine balls in three tiers, each bulging in its canvas
    s.C = s.C * (1 + 0.14 * (np.sin(s.xx / S * 2.6) * np.sin(s.yy / S * 2.6))[..., None] * (s.A > 0.5)[..., None])
    for k in range(-5, 6): s.dent([(21.5 + k * 6 - 14, 5), (21.5 + k * 6 + 14, 36)], 0.6, 1.4); s.dent([(21.5 + k * 6 + 14, 5), (21.5 + k * 6 - 14, 36)], 0.6, 1.4)   # the cord net of the quilting
    s.box(8, 3, 35, 7, (60, 56, 56), 7, rad=1.0); s.sphere(21.5, 2.6, 2.0, ROPE); s.tint(blur(((fbm(s, (5, 12)) > 0.62) & (s.A > 0.5)).astype(np.float32), 1.6 * S), (116, 100, 70), 0.35)
    return s.image(spec=0.1, amb=0.55)
def caffin():
    s = Sp('round'); IR = (60, 56, 56); s.line([(21.5, 4), (21.5, 40)], (86, 84, 88), 2.6, 3)
    for cx, cy in ((11.5, 22), (31.5, 22), (21.5, 12.5), (21.5, 31.5), (21.5, 22)): s.sphere(cx, cy, 6.6, IR)
    s.box(3, 3, 40, 8, (84, 84, 90), 8, rad=2); s.box(3, 36, 40, 41, (84, 84, 90), 8, rad=2)
    for x in (8, 21.5, 35): s.sphere(x, 5.5, 1.0, (150, 152, 158), add=True); s.sphere(x, 38.5, 1.0, (150, 152, 158), add=True)                              # rivets
    s.rev(18.5, 24.5, 1.8, lambda x: 0, IR); s.sphere(21.5, 2.2, 2.4, (92, 90, 94)); weather(s, 0.9, pit=0.45); return s.image(spec=0.3, amb=0.45)
def langrage():
    s = Sp('small'); s.rev(5, 35, 22, lambda x: 12.0 * (0.94 + 0.06 * np.sin((x - 5) / 30 * 3.14)), CANVAS, rough=0.7)
    s.C = s.C * (1 + 0.14 * (np.sin(s.xx / S * 2.8) * np.sin(s.yy / S * 2.8))[..., None] * (s.A > 0.5)[..., None])                                              # the weave of the bag
    for xx in (7, 15, 23, 31): s.rev(xx - 0.9, xx + 0.9, 22, lambda x: 12.4, ROPE, rough=0.5)
    g = np.random.default_rng(8)
    for i in range(7): x, y = g.uniform(9, 33), g.uniform(12, 32); a = g.uniform(-0.9, 0.9) + (0 if i % 2 else 3.14); s.line([(x, y), (x + np.cos(a) * 3, y + np.sin(a) * 3)], (84, 80, 80), 1.3, 2)   # the scrap shows through the cloth
    for i, (y, a) in enumerate(((15, -0.35), (21, 0.05), (27, 0.4), (18, 0.2))): s.line([(36, y), (36 + np.cos(a) * 7, y + np.sin(a) * 7)], (86, 82, 82), 1.4, 3); s.sphere(36 + np.cos(a) * 7, y + np.sin(a) * 7, 1.3, (104, 100, 98))      # nails and bolts poking out of the mouth
    s.tint(blur(((fbm(s, (4, 9)) > 0.64) & (s.A > 0.5)).astype(np.float32), 1.5 * S), (120, 104, 74), 0.4); s.rev(2, 5, 22, lambda x: 11, (150, 152, 158)); return s.image(spec=0.1, amb=0.55)
def buck_ball():
    s = Sp('small'); tin_can(s, 3, 27, 21.5, 12.6, (156, 158, 164))
    for cx, cy, r, c in ((35.5, 21.5, 6.4, (120, 122, 132)), (32, 13.5, 3.4, (112, 114, 124)), (32, 29.5, 3.4, (112, 114, 124)), (40, 14.5, 3.0, (118, 120, 130)), (40, 28.5, 3.0, (118, 120, 130))): s.sphere(cx, cy, r, c, rough=0.4)   # a musket ball and its buckshot
    return s.image(spec=0.4, amb=0.5)

# ---- single pellets of the multiple shots: 4 variations each, one picked at random per pellet in flight (the shot's own picture stays the whole bundle) ----
def pel_ball(col, seed, r0=10.0):
    g = np.random.default_rng(seed + 100); s = Sp('small'); r = r0 * g.uniform(0.9, 1.03); s.sphere(22 + g.uniform(-.5, .5), 21.5, r, col, rough=1.0)
    for _ in range(2 + seed % 2): a = g.uniform(0, 6.28); c = (22 + np.cos(a) * r * .45, 21.5 + np.sin(a) * r * .45); s.dent([c, (c[0] + g.uniform(-2, 2), c[1] + g.uniform(-2, 2))], 0.6, 1.6)
    return s.image(spec=0.3, amb=0.45)
def pel_lead(seed):
    g = np.random.default_rng(seed + 7); s = Sp('small'); r = 9.6 * g.uniform(0.92, 1.02); s.sphere(22, 21.5, r, (118, 120, 130), rough=0.4)
    if seed % 2: s.dent([(22 - 6, 21.5 + 2), (22 + 5, 21.5 - 3)], 1.6, 2.6)              # a flat where it was rammed in the cup
    return s.image(spec=0.35, amb=0.5)
def pel_rock(seed):
    s = Sp('small'); rr, d = wob_sphere(s, 22, 21.5, 10.0, (150, 142, 128), wob=0.07, seed=seed * 5 + 3)
    stone_surface(s, rr, d, [((166, 156, 138), (122, 114, 100)), ((150, 142, 128), (104, 98, 90)), ((176, 160, 132), (132, 118, 96)), ((140, 138, 134), (98, 96, 94))][seed % 4], fine=0.8, facets=6, chips=1, strokes=0, seed=seed + 40)
    return s.image(spec=0.12, amb=0.42)
def pel_segment(seed):
    g = np.random.default_rng(seed + 31); s = Sp('small'); a0 = g.uniform(0, 6.28); w = g.uniform(1.1, 1.5); R1, R2 = 12.0, 3.0 + g.uniform(0, 2)
    pts = [(22 + np.cos(a0 + t) * R1, 21.5 + np.sin(a0 + t) * R1) for t in np.linspace(-w * .5, w * .5, 7)] + [(22 + np.cos(a0 + t * 1.2) * R2 * g.uniform(.9, 1.1), 21.5 + np.sin(a0 + t * 1.2) * R2 * g.uniform(.9, 1.1)) for t in np.linspace(w * .5, -w * .5, 4)]
    im = Image.new('F', (s.W, s.Hh), 0); ImageDraw.Draw(im).polygon([(x * S, y * S) for x, y in pts], fill=1); m = np.asarray(im); m_ = blur(m, 0.8); s.put(m_, m_ * 3 * S + blur(m, 2.5 * S) * 3 * S, (70, 64, 62), 1.0)
    s.dent([(pts[0][0], pts[0][1]), (pts[6][0], pts[6][1])], 0.7, 1.4); return s.image(spec=0.3, amb=0.45)
def pel_scrap(seed):
    g = np.random.default_rng(seed + 55); s = Sp('small'); a = [0.5, 2.2, 3.8, 5.3][seed]
    if seed == 0:  s.line([(22 - np.cos(a) * 11, 21.5 - np.sin(a) * 11), (22 + np.cos(a) * 11, 21.5 + np.sin(a) * 11)], (72, 68, 66), 2.4, 3); s.sphere(22 - np.cos(a) * 11, 21.5 - np.sin(a) * 11, 3.2, (80, 76, 74))     # a nail
    elif seed == 1: s.line([(22 - 9, 21.5 - 4), (22 + 9, 21.5 + 4)], (76, 72, 72), 5.0, 4); s.sphere(22 + 9, 21.5 + 4, 4.5, (84, 80, 78))                                                                              # a bolt
    elif seed == 2: s.box(9, 17, 35, 26, (86, 82, 82), 5, rad=1.2)                                                                                                                                                   # a piece of bar
    else: s.sphere(22, 21.5, 5.2, (88, 84, 82)); s.sphere(15, 24, 3.6, (80, 76, 76)); s.sphere(28, 18, 3.8, (92, 88, 86))                                                                                         # a lump of old iron
    return s.image(spec=0.25, amb=0.5)
PEL = {'Canister': lambda i: pel_ball((60, 56, 54), i), 'Double canister': lambda i: pel_ball((64, 60, 58), i), 'Quilted grapeshot': pel_lead, 'Caffin grapeshot': lambda i: pel_ball((60, 56, 54), i, 10.5),
  'Shrapnel shell': pel_lead, 'Diaphragm shrapnel': pel_lead, 'Segment shell': pel_segment, 'Langrage': pel_scrap, 'Buck-and-ball canister': lambda i: pel_lead(i) if i % 2 == 0 else pel_ball((120, 122, 132), i, 7.5), 'Stone grapeshot': pel_rock}
PEL_N = 4

PIC = {'Stone ball': lambda: stone_ball().image(spec=0.12, amb=0.4), 'Chilled iron shot': chilled, 'Steel-capped bolt': capped_bolt, 'Whitworth bolt': whitworth, 'Sabot shot': sabot, 'Studded shell': studded, 'Expanding-cup shell': exp_cup,
  'Hotchkiss shell': hotchkiss, 'Schenkl shell': schenkl, 'James projectile': james, 'Winged shot': winged, 'Fin arrow': fin_arrow, 'Canister': canister, 'Double canister': double_canister, 'Quilted grapeshot': quilted,
  'Caffin grapeshot': caffin, 'Shrapnel shell': shrapnel, 'Diaphragm shrapnel': diaphragm, 'Segment shell': segment, 'Langrage': langrage, 'Buck-and-ball canister': buck_ball, 'Sliding bar shot': sliding_bar,
  'Star shot': star_shot, 'Angel shot': angel, 'Dismantling shot': dismantling, 'Common shell': common_shell, 'Blind shell': blind_shell, 'Hot shot': hot_shot, 'Molten iron shell': molten_shell, 'Greek fire shell': greek_fire,
  'Stinkpot shell': stinkpot, 'Quicklime shell': quicklime, 'Star shell': star_shell, 'Parachute light ball': parachute, 'Smoke ball': smoke_ball, 'Dynamite shell': dynamite, 'Message shell': message,
  'Stone grapeshot': stone_grape, 'Pumhart stone ball': lambda: stone_ball(True).image(spec=0.1, amb=0.42), 'Blank charge': blank,
  'Dulle Griet stone ball': lambda: stone_ball(True).image(spec=0.1, amb=0.42), 'Paixhans shell': common_shell}
def slug(n): return ''.join(ch for ch in n.title() if ch.isalnum())
if __name__ == '__main__':
    idx = json.load(open(os.path.join(OUT, 'index.json'))); rows = []; prow = []
    for name, fn in PIC.items():
        im = fn(); k = [kk for kk, v in CAN.items() if v == im.size][0]; sl = slug(name); f = f'OBJ_am_{sl}.png'
        im.save(os.path.join(OUT, f), optimize=True); idx['OBJ_ART']['Am_' + sl] = dict(w=im.width, h=im.height, ox=im.width / 2, oy=im.height / 2, file=f); rows.append((name, im))
    for name, (fn, ox, oy) in RIGPIC.items():
        im = fn(); f = f'OBJ_am_{name}.png'; im.save(os.path.join(OUT, f), optimize=True); idx['OBJ_ART']['Am_' + name] = dict(w=im.width, h=im.height, ox=ox, oy=oy, file=f)
    for name, fn in PEL.items():
        for i in range(PEL_N):
            im = fn(i); f = f'OBJ_am_{slug(name)}_p{i}.png'; im.save(os.path.join(OUT, f), optimize=True); idx['OBJ_ART'][f'Am_{slug(name)}_p{i}'] = dict(w=im.width, h=im.height, ox=im.width / 2, oy=im.height / 2, file=f); prow.append((name, im))
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    print(len(rows), 'sprites', sum(os.path.getsize(os.path.join(OUT, f'OBJ_am_{slug(n)}.png')) for n, _ in rows) // 1024, 'KB')
    if len(sys.argv) > 1:
        cols = 8; cw, chh = 84, 82; sheet = Image.new('RGBA', (cols * cw, ((len(rows) + cols - 1) // cols) * chh), (150, 200, 235, 255))
        for i, (n, im) in enumerate(rows): sheet.alpha_composite(im.resize((im.width * 1, im.height * 1)), ((i % cols) * cw + (cw - im.width) // 2, (i // cols) * chh + (chh - im.height) // 2))
        sheet = sheet.resize((sheet.width * 2, sheet.height * 2), Image.NEAREST); sheet.convert('RGB').quantize(96).save(sys.argv[1], optimize=True)
    if len(sys.argv) > 2:
        sh = Image.new('RGBA', (PEL_N * 50 * 3, len(PEL) * 46 * 3 // 2 * 2 // 2 + 0), (150, 200, 235, 255)); cell = 46 * 2; sh = Image.new('RGBA', (PEL_N * cell + 150, len(PEL) * cell), (58, 74, 92, 255)); d = ImageDraw.Draw(sh)
        for j, nm in enumerate(PEL):
            d.text((4, j * cell + cell // 2 - 5), nm[:22], fill=(255, 255, 255, 255))
            for i in range(PEL_N): im = prow[j * PEL_N + i][1]; im = im.resize((im.width * 2, im.height * 2), Image.NEAREST); sh.alpha_composite(im, (150 + i * cell, j * cell))
        sh.convert('RGB').quantize(64).save(sys.argv[2], optimize=True)
