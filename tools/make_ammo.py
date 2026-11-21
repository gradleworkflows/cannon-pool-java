"""Pictures of the later shot (first pass): every ammo of the LATER list gets its own sprite 'Am_<slug>' in the canvas of the kind of shot it belongs to (round, heavy, small, shell, chain, bar).
Each sprite is a lit height field painted on a supersampled canvas (the iron balls of the old sprites are dark pitted iron). Run: python3 tools/make_ammo.py [montage.png]"""
import numpy as np, json, os, sys
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
from relief import lit, noise, blur, rng
S = 4; OUT = os.path.join(os.path.dirname(__file__), '..', 'res', 'art')
IRON=(58,54,52); STEEL=(108,113,124); STONE=(150,140,124); LEAD=(112,116,128); COPPER=(180,106,64); BRASS=(192,154,74); WOOD=(152,106,62); CANVAS=(198,178,134)
TIN=(150,152,158); CLAY=(176,98,62); WHITE=(226,224,214); RED=(172,40,36); TAR=(40,34,30); ROPE=(168,140,90); PAPER=(228,214,176); DARK=(36,36,40)
CAN = {'round': (43, 44), 'heavy': (60, 60), 'small': (44, 43), 'shell': (52, 54), 'chain': (72, 25), 'bar': (72, 26)}

class Sp:
    def __init__(s, kind):
        s.kind = kind; w, h = CAN[kind]; s.w, s.h = w, h; s.W, s.Hh = w * S, h * S
        s.H = np.zeros((s.Hh, s.W), np.float32); s.A = np.zeros((s.Hh, s.W), np.float32); s.C = np.zeros((s.Hh, s.W, 3), np.float32)
        s.yy, s.xx = np.mgrid[0:s.Hh, 0:s.W].astype(np.float32); s.glow = np.zeros((s.Hh, s.W), np.float32)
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
def stone_ball(big=False):
    s = Sp('heavy'); s.sphere(30, 30, 28 if not big else 28.5, STONE)
    n = noise(s.Hh, s.W, 4 * S) * 5 * S; s.H = s.H + n * (s.A > 0.5) * 0.5
    n2 = noise(s.Hh, s.W, 9 * S); s.tint((n2 > 0.62).astype(np.float32) * s.A, (116, 106, 94), 0.6); s.tint((n2 < 0.18).astype(np.float32) * s.A, (170, 160, 142), 0.5)
    if big:
        for i in range(60):                                          # chisel marks of the dressing
            x, y = rng.uniform(8, 52), rng.uniform(8, 52)
            if (x - 30) ** 2 + (y - 30) ** 2 < 25 ** 2: s.dent([(x, y), (x + 4, y + 1.2)], 0.8, 3)
    else:
        for i in range(10): x, y = rng.uniform(10, 50), rng.uniform(10, 50); s.dent([(x, y), (x + rng.uniform(-3, 3), y + rng.uniform(-3, 3))], 1.0, 2.0)
    return s
def chilled():
    s = Sp('heavy'); s.sphere(30, 30, 28, DARK, rough=0.35); s.dent([(8, 30), (52, 30)], 1.2, 2); return s.image(spec=0.55, amb=0.34)
def capped_bolt():
    s = Sp('heavy'); xn = 40; s.rev(5, 56, 30, ogive(11.5, 5, 56, 38, 0.55), IRON, colfn=lambda x: STEEL if x > 41 else IRON)
    s.dent([(41, 20), (41, 40)], 1.4, 3); s.dent([(6, 30), (40, 30)], 0.8, 1.0); return s.image(spec=0.35)
def whitworth():
    s = Sp('round'); xn = 31; f = ogive(5.4, 3, 41, 29, 0.7); s.rev(3, 41, 22, f, STEEL, rough=0.5)
    for dy in (-3.2, 0, 3.2): s.dent([(4, 22 + dy), (30, 22 + dy)], 0.6, 1.4)                                  # the hexagon's edges
    s.dent([(30, 17), (30, 27)], 0.8, 1.2); return s.image(spec=0.45)
def sabot():
    s = Sp('round'); s.rev(3, 19, 22, lambda x: 12 if x > 4 else 10, WOOD, colfn=lambda x: (110, 76, 44) if 14 < x < 17 else WOOD)
    s.dent([(6, 14), (6, 30)], 0.7, 1); s.sphere(28, 22, 14, IRON); s.dent([(18, 22 - 12), (18, 22 + 12)], 1.2, 2.5); return s.image()
def studded():
    s = Sp('shell'); shell_body(s, 27, 4, 49, 11.5, 0.38)
    for x in (10, 18, 26): 
        for yy in (27 - 8.5, 27, 27 + 8.5): s.sphere(x, yy, 1.8, (150, 152, 158), add=True) if False else s.sphere(x, yy, 1.8, (150, 152, 158))
    return s.image()
def exp_cup():
    s = Sp('shell'); xn = shell_body(s, 27, 4, 49, 10.5, 0.42, colfn=lambda x: COPPER if x < 17 else IRON)
    s.rev(3, 16, 27, lambda x: 12.6 - (x - 3) * 0.08, COPPER); s.dent([(16.5, 15), (16.5, 39)], 1.2, 2); return s.image(spec=0.3)
def hotchkiss():
    s = Sp('shell'); shell_body(s, 27, 4, 49, 11, 0.40)
    s.rev(11, 19, 27, lambda x: 12.2, LEAD); s.rev(3, 10, 27, lambda x: 11.3, BRASS); s.dent([(10.5, 16), (10.5, 38)], 1, 2); return s.image(spec=0.3)
def schenkl():
    s = Sp('shell'); shell_body(s, 27, 4, 49, 11, 0.40)
    s.rev(3, 17, 27, lambda x: 11.8, (190, 154, 106), colfn=lambda x: (156, 120, 78) if 8 < x < 10 else (190, 154, 106)); s.dent([(17.5, 15), (17.5, 39)], 1.2, 2); return s.image()
def james():
    s = Sp('shell'); shell_body(s, 27, 4, 49, 11.5, 0.38, col=LEAD)
    for x in (12, 20, 28): s.rev(x - 1.2, x + 1.2, 27, lambda xx: 12.6, (88, 92, 102))
    return s.image(spec=0.3)
def winged():
    s = Sp('heavy'); s.sphere(30, 30, 17, IRON)
    for a in (45, 135, 225, 315):
        c, sn = np.cos(np.radians(a)), np.sin(np.radians(a)); p = [(30 + c * 14, 30 + sn * 14), (30 + c * 29 - sn * 5, 30 + sn * 29 + c * 5), (30 + c * 29 + sn * 5, 30 + sn * 29 - c * 5)]
        s.poly(p, (86, 82, 80), 1.4)
    s.sphere(30, 30, 17, IRON); return s.image()
def fin_arrow():
    s = Sp('round'); s.rev(4, 42, 22, lambda x: 2.4 if x < 33 else max(0.3, 4.4 * (1 - ((x - 33) / 9.5) ** 1.8) ** 0.6), STEEL, rough=0.5)
    for sgn in (-1, 1): s.poly([(4, 22), (14, 22), (11, 22 + sgn * 11), (3, 22 + sgn * 9)], WOOD, 1.0)
    s.rev(2, 8, 22, lambda x: 2.8, BRASS); return s.image(spec=0.4)
def can(s, x0, x1, cy, r, col=TIN, lid=(118, 120, 126)):
    s.rev(x0, x1, cy, lambda x: r, col, colfn=lambda x: lid if (x < x0 + 2.2 or x > x1 - 2.2) else col); s.rev(x0 - 1, x0 + 1.2, cy, lambda x: r + 1, lid); s.rev(x1 - 1.2, x1 + 1, cy, lambda x: r + 1, lid)
    s.dent([(x0 + 3, cy - r * 0.2), (x1 - 3, cy - r * 0.2)], 0.5, 0.8)
def canister():
    s = Sp('small'); can(s, 5, 39, 21.5, 14.5); return s.image(spec=0.45)
def double_canister():
    s = Sp('small'); can(s, 2, 22, 21.5, 12.5); can(s, 22, 42, 21.5, 12.5, (140, 142, 148)); s.rev(20, 24, 21.5, lambda x: 13.8, COPPER); return s.image(spec=0.4)
def quilted():
    s = Sp('round'); s.sphere(21.5, 22, 19, CANVAS)
    for k in range(-5, 6):
        s.dent([(21.5 + k * 7 - 20, 2), (21.5 + k * 7 + 20, 42)], 1.0, 4); s.dent([(21.5 + k * 7 + 20, 2), (21.5 + k * 7 - 20, 42)], 1.0, 4)
    s.sphere(21.5, 4, 3, ROPE); s.rev(19, 24, 6, lambda x: 2, ROPE); return s.image()
def caffin():
    s = Sp('round'); s.sphere(11, 22, 6.5, IRON); s.sphere(32, 22, 6.5, IRON); s.sphere(21.5, 12.5, 6.5, IRON); s.sphere(21.5, 32, 6.5, IRON); s.sphere(21.5, 22, 6.5, IRON)
    s.box(3, 3, 40, 8, (84, 84, 90), 8, rad=2); s.box(3, 36, 40, 41, (84, 84, 90), 8, rad=2); s.rev(20, 23, 22, lambda x: 2, STEEL); s.line([(21.5, 4), (21.5, 40)], STEEL, 2.4, 3); return s.image()
def shell_sphere(fuse=None, band=None, plug=False):
    s = Sp('shell'); iron_ball(s, 26, 28, 23.5)
    s.dent([(26 - 23, 28), (26 + 23, 28)], 0.6, 1.2)
    return s
def fuse_stub(s, cx, cy, col=BRASS, ang=-45, ln=9, w=4.2):
    a = np.radians(ang); dx, dy = np.cos(a), np.sin(a); s.line([(cx, cy), (cx + dx * ln, cy + dy * ln)], col, w, 5); s.sphere(cx + dx * ln, cy + dy * ln, w * 0.55, (212, 176, 90))
def shrapnel():
    s = shell_sphere(); fuse_stub(s, 30, 10, BRASS, -60, 8); return s.image()
def diaphragm():
    s = shell_sphere(); s.rev(23.5 - 1.6, 26 + 1.6, 28, lambda x: 0, IRON); band = s.disc_mask(26, 28, 24); s.dent([(26 - 3, 5), (26 - 3, 51)], 2.2, 3); s.dent([(26 + 3, 5), (26 + 3, 51)], 2.2, 3)
    s.tint(band * (np.abs(s.xx - 26 * S) < 3 * S), LEAD, 0.9); fuse_stub(s, 33, 10, BRASS, -55, 8); return s.image(spec=0.3)
def segment():
    s = shell_sphere()
    for a in range(0, 180, 30):
        t = np.radians(a); s.dent([(26 + np.cos(t) * 24, 28 + np.sin(t) * 24), (26 - np.cos(t) * 24, 28 - np.sin(t) * 24)], 1.0, 4)
    fuse_stub(s, 31, 9, BRASS, -60, 8); return s.image()
def langrage():
    s = Sp('small'); s.rev(6, 36, 22, lambda x: 12.5 * (0.93 + 0.07 * np.sin((x - 6) / 30 * 3.14)), CANVAS)
    s.rev(5, 8, 22, lambda x: 9.5, ROPE); s.rev(34, 37, 22, lambda x: 9.5, ROPE)
    for i in range(26):
        x, y = rng.uniform(8, 38), rng.uniform(11, 33); a = rng.uniform(0, 6.28); s.line([(x, y), (x + np.cos(a) * 4.5, y + np.sin(a) * 4.5)], (88, 84, 84), 0.9, 2)
    s.rev(36, 41, 22, lambda x: 1.2 + (41 - x) * 0.4, (88, 84, 84)); return s.image()
def buck_ball():
    s = Sp('small'); can(s, 3, 30, 21.5, 13.2)
    for cx, cy in ((35, 14), (36, 25), (31, 30), (38, 19.5)): s.sphere(cx, cy, 5.0, LEAD)
    return s.image(spec=0.4)
def link(s, x, y, w=7, h=4.2, col=(76, 72, 72), vertical=False):
    im = Image.new('F', (s.W, s.Hh), 0); d = ImageDraw.Draw(im)
    bb = [(x - w / 2) * S, (y - h / 2) * S, (x + w / 2) * S, (y + h / 2) * S] if not vertical else [(x - h / 2) * S, (y - w / 2) * S, (x + h / 2) * S, (y + w / 2) * S]
    d.ellipse(bb, outline=1, width=int(1.5 * S)); m = blur(np.asarray(im), 0.8); s.put(m, blur(m, 1.4 * S) * 3 * S, col)
def sliding_bar():
    s = Sp('bar'); s.sphere(11, 13, 10, IRON, stretch=0.8); s.sphere(61, 13, 10, IRON, stretch=0.8); s.rev(14, 58, 13, lambda x: 2.0, STEEL, rough=0.5); s.rev(30, 44, 13, lambda x: 4.2, BRASS); s.dent([(30, 8.8), (30, 17.2)], 0.9, 1.2); s.dent([(44, 8.8), (44, 17.2)], 0.9, 1.2)
    return s.image(spec=0.35)
def star_shot():
    s = Sp('chain'); 
    for (a, b) in (((5, 3), (67, 22)), ((5, 22), (67, 3))): s.line([a, b], STEEL, 2.6, 4)
    for p in ((5, 3), (5, 22), (67, 3), (67, 22)): s.sphere(p[0] + (3 if p[0] < 30 else -3), p[1] + (1.5 if p[1] < 12 else -1.5), 3.6, IRON)
    s.sphere(36, 12.5, 3.4, (84, 84, 90)); return s.image(spec=0.3)
def angel():
    s = Sp('chain'); 
    for cx, sg in ((10, 1), (62, -1)):
        s.sphere(cx, 12.5, 9.5, IRON, stretch=1.0); s.tint(s.disc_mask(cx, 12.5, 9.5) * (((s.xx / S - cx) * sg) < -0.5), (96, 92, 90), 0.0)
    for i in range(7): link(s, 22 + i * 4.7, 12.5, 6.2, 3.8, (84, 80, 80))
    return s.image()
def dismantling():
    s = Sp('chain')
    for i in range(10): link(s, 6 + i * 6.6, 12.5, 7, 4.2)
    for i in range(3):
        x = 16 + i * 20; s.poly([(x - 3, 12.5), (x + 3, 12.5), (x, 2.5)], (96, 96, 102), 3); s.poly([(x - 3, 12.5), (x + 3, 12.5), (x, 22.5)], (96, 96, 102), 3)
    s.sphere(5, 12.5, 4.4, IRON); s.sphere(67, 12.5, 4.4, IRON); return s.image()
def common_shell():
    s = shell_sphere(); s.rev(23, 29, 8, lambda x: 3.4, WOOD); s.sphere(26, 8, 3.4, (184, 142, 90)); return s.image()
def blind_shell():
    s = shell_sphere(); s.sphere(26, 7, 3.6, (84, 80, 78)); s.dent([(23, 7), (29, 7)], 0.8, 1.2); return s.image()
def hot_shot():
    s = Sp('heavy'); s.sphere(30, 30, 28, (150, 40, 24)); r = np.sqrt((s.xx - 30 * S) ** 2 + (s.yy - 30 * S) ** 2) / (28 * S); s.glow = np.clip(0.9 - r * 0.45, 0, 1) * s.A
    n = noise(s.Hh, s.W, 6 * S); s.glow = np.clip(s.glow + (n - 0.5) * 0.25, 0, 1) * (s.A > 0.2); im = s.image(spec=0.1, amb=0.55); return im
def molten_shell():
    s = shell_sphere(); g = np.zeros((s.Hh, s.W), np.float32)
    for k in range(5):
        x, y = 26 + rng.uniform(-9, 9), 28 + rng.uniform(-9, 9); pts = [(x, y)]
        for j in range(5): x += rng.uniform(-5, 5); y += rng.uniform(-3, 7); pts.append((x, y))
        im = Image.new('F', (s.W, s.Hh), 0); ImageDraw.Draw(im).line([(a * S, b * S) for a, b in pts], fill=1, width=int(1.6 * S)); g = np.maximum(g, blur(np.asarray(im), 1.0))
    s.glow = np.clip(g * 1.5, 0, 1) * s.A; return s.image()
def greek_fire():
    s = shell_sphere(); s.sphere(26, 28, 23.5, (74, 68, 52)); s.dent([(4, 28), (48, 28)], 1.4, 2)
    for k, x in enumerate((16, 24, 33, 40)): 
        h = 12 + (k % 2) * 6; s.poly([(x - 4, 7), (x + 4, 7), (x + 1, 7 - h)], (255, 190, 60), 1)
    s.poly([(18, 7), (30, 7), (24, -2)], (255, 120, 30), 1); return s.image(spec=0.15, amb=0.7)
def stinkpot():
    s = Sp('shell'); s.sphere(26, 31, 20, CLAY); s.rev(21, 31, 10, lambda x: 5.2, CLAY); s.rev(19.5, 32.5, 7, lambda x: 6.4, (120, 66, 44)); s.sphere(26, 6, 4.2, (150, 40, 32))
    s.dent([(8, 31), (44, 31)], 1.0, 1.5); s.dent([(9, 38), (43, 38)], 1.0, 1.5); return s.image()
def quicklime():
    s = Sp('shell'); s.sphere(26, 28, 23.5, WHITE, rough=0.6); s.rev(23, 29, 7, lambda x: 3.2, (160, 150, 140))
    n = noise(s.Hh, s.W, 3 * S); s.tint((n > 0.7).astype(np.float32) * s.A, (190, 186, 176), 0.7); s.dent([(3, 28), (49, 28)], 1.0, 1.5); return s.image(spec=0.1, amb=0.55)
def light_ball():
    s = Sp('shell'); s.sphere(26, 28, 23.5, TAR)
    for k in range(-4, 5): s.dent([(26 + k * 6 - 20, 5), (26 + k * 6 + 20, 51)], 1.0, 3); s.dent([(26 + k * 6 + 20, 5), (26 + k * 6 - 20, 51)], 1.0, 3)
    s.tint(((s.H > 0) & ((s.yy % (6 * S)) < 1.5 * S)).astype(np.float32) * 0, ROPE, 0); s.tint(s.A * (noise(s.Hh, s.W, 5 * S) > 0.78), ROPE, 0.5)
    s.poly([(22, 6), (30, 6), (26, -3)], (255, 170, 60), 1); return s.image(spec=0.08)
def parachute():
    s = Sp('shell'); s.sphere(26, 41, 10.5, IRON); s.poly([(2, 26), (50, 26), (44, 15), (36, 8), (26, 6), (16, 8), (8, 15)], (232, 226, 212), 5)
    for xx in (8, 16, 26, 36, 44): s.dent([(xx, 26), (26 + (xx - 26) * 0.35, 8)], 0.6, 1.5)
    for xx in (4, 16, 26, 36, 48): s.line([(xx, 26), (26 + (xx - 26) * 0.4, 36)], (140, 130, 112), 0.5, 1)
    return s.image(spec=0.1, amb=0.55)
def smoke_ball():
    s = Sp('shell'); s.sphere(26, 33, 19, (88, 86, 86))
    for (x, y, r) in ((22, 14, 8), (32, 9, 7), (27, 4, 5.5), (14, 18, 5)): s.sphere(x, y, r, (196, 196, 200), rough=0.5)
    return s.image(spec=0.05, amb=0.6)
def dynamite():
    s = shell_sphere()
    for y in (-8, 8): s.rev(0, 52, 28 + y, lambda x: 0, IRON)
    s.tint(s.A * (np.abs(s.yy - 20 * S) < 3.2 * S), RED, 0.95); s.tint(s.A * (np.abs(s.yy - 36 * S) < 3.2 * S), RED, 0.95); fuse_stub(s, 31, 9, (200, 160, 70), -62, 8); return s.image()
def message():
    s = Sp('shell'); s.rev(6, 42, 27, lambda x: 12, BRASS, colfn=lambda x: (170, 130, 56) if 10 < x < 12 or 36 < x < 38 else BRASS)
    s.rev(40, 48, 27, lambda x: 9 * (1 - ((x - 40) / 8) ** 2) ** 0.5 + 1, (212, 176, 90)); s.line([(8, 20), (8, 34)], PAPER, 3, 2); s.rev(2, 7, 27, lambda x: 8, PAPER, colfn=lambda x: PAPER)
    s.dent([(6, 27), (6, 27)], 1, 1); return s.image(spec=0.4)
def stone_grape():
    s = Sp('heavy'); pos = [(18, 40, 10), (40, 42, 11), (30, 28, 11.5), (14, 22, 9), (44, 22, 9), (28, 11, 8.5), (51, 33, 6.5)]
    for x, y, r in pos:
        s.sphere(x, y, r, STONE, stretch=rng.uniform(0.85, 1.15)); s.H = s.H + noise(s.Hh, s.W, 3 * S) * 2.5 * S * 0.3 * (s.A > 0.5)
    n2 = noise(s.Hh, s.W, 9 * S); s.tint((n2 > 0.6).astype(np.float32) * s.A, (116, 106, 94), 0.6); return s.image()
def blank():
    s = Sp('shell'); s.rev(8, 44, 27, lambda x: 14 * np.sin((x - 8) / 36 * 3.14) ** 0.35 * (0.96 + 0.04 * np.sin(x)), (222, 208, 170), colfn=lambda x: (222, 208, 170))
    for xx in (11, 41): s.rev(xx - 1.5, xx + 1.5, 27, lambda x: 7.5, ROPE)
    s.dent([(10, 24), (42, 24)], 0.7, 1.4); s.dent([(10, 31), (42, 31)], 0.7, 1.4); s.line([(6, 27), (10, 27)], ROPE, 2.4, 2); s.line([(42, 27), (46, 27)], ROPE, 2.4, 2); return s.image(spec=0.05, amb=0.55)

PIC = {'Stone ball': lambda: stone_ball().image(), 'Chilled iron shot': chilled, 'Steel-capped bolt': capped_bolt, 'Whitworth bolt': whitworth, 'Sabot shot': sabot, 'Studded shell': studded, 'Expanding-cup shell': exp_cup,
  'Hotchkiss shell': hotchkiss, 'Schenkl shell': schenkl, 'James projectile': james, 'Winged shot': winged, 'Fin arrow': fin_arrow, 'Canister': canister, 'Double canister': double_canister, 'Quilted grapeshot': quilted,
  'Caffin grapeshot': caffin, 'Shrapnel shell': shrapnel, 'Diaphragm shrapnel': diaphragm, 'Segment shell': segment, 'Langrage': langrage, 'Buck-and-ball canister': buck_ball, 'Sliding bar shot': sliding_bar,
  'Star shot': star_shot, 'Angel shot': angel, 'Dismantling shot': dismantling, 'Common shell': common_shell, 'Blind shell': blind_shell, 'Hot shot': hot_shot, 'Molten iron shell': molten_shell, 'Greek fire shell': greek_fire,
  'Stinkpot shell': stinkpot, 'Quicklime shell': quicklime, 'Light ball': light_ball, 'Parachute light ball': parachute, 'Smoke ball': smoke_ball, 'Dynamite shell': dynamite, 'Message shell': message,
  'Stone grapeshot': stone_grape, 'Pumhart stone ball': lambda: stone_ball(True).image(), 'Blank charge': blank}
def slug(n): return ''.join(ch for ch in n.title() if ch.isalnum())
if __name__ == '__main__':
    idx = json.load(open(os.path.join(OUT, 'index.json'))); rows = []
    for name, fn in PIC.items():
        im = fn(); k = [kk for kk, v in CAN.items() if v == im.size][0]; sl = slug(name); f = f'OBJ_am_{sl}.png'
        im.save(os.path.join(OUT, f), optimize=True); idx['OBJ_ART']['Am_' + sl] = dict(w=im.width, h=im.height, ox=im.width / 2, oy=im.height / 2, file=f); rows.append((name, im))
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    print(len(rows), 'sprites', sum(os.path.getsize(os.path.join(OUT, f'OBJ_am_{slug(n)}.png')) for n, _ in rows) // 1024, 'KB')
    if len(sys.argv) > 1:
        cols = 8; cw, chh = 84, 82; sheet = Image.new('RGBA', (cols * cw, ((len(rows) + cols - 1) // cols) * chh), (150, 200, 235, 255))
        for i, (n, im) in enumerate(rows): sheet.alpha_composite(im.resize((im.width * 1, im.height * 1)), ((i % cols) * cw + (cw - im.width) // 2, (i // cols) * chh + (chh - im.height) // 2))
        sheet = sheet.resize((sheet.width * 2, sheet.height * 2), Image.NEAREST); sheet.convert('RGB').quantize(96).save(sys.argv[1], optimize=True)
