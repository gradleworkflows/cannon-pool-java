"""Draws the Tsar Cannon (1586, Moscow Kremlin) and its ornate 1835 cast-iron carriage into res/art/CANNON_ART_tsar(.png, _b, _c) and their index.json entries.
Built with tools/relief.py (Sculpt/Flat ornament tools): bronze with verdigris, belts, muzzle mouldings, side hooks, the Fyodor panel; carriage with a lion head at the front,
scroll-filled cheek and spoked wheels. 150 px per metre (the game scales it).   python3 tools/make_tsar.py [preview.png]"""
import numpy as np, json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image
from relief import *
PPM = 150
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'res', 'art')

# ---------------------------------------------------------------- barrel
PIV = 0.57          # the barrel turns where the carriage's finial stands: this fraction of its length behind the muzzle
def profile(W, x0):
    u = (np.arange(W) - x0) / PPM; r = np.zeros(W)
    def seg(a, b, ra, rb):
        sel = (u >= a) & (u < b); r[sel] = ra + (rb - ra) * (u[sel] - a) / (b - a)
    seg(0, 0.04, 78, 95); seg(0.04, 0.55, 95, 96); seg(0.55, 0.72, 96, 90); seg(0.72, 4.6, 89, 84); seg(4.6, 5.08, 84, 90); seg(5.08, 5.30, 90, 90)
    for c, w, a in ((1.76, 0.022, 4), (1.88, 0.022, 4), (2.0, 0.022, 4), (4.97, 0.02, 4), (5.06, 0.02, 4), (0.62, 0.03, 3)): r += np.exp(-((u - c) / w) ** 2) * a
    tt = np.clip((u - 5.30) / 0.04, 0, 1); r = np.where(u > 5.30, np.sqrt(np.clip(1 - tt ** 2, 0, 1)) * 90, r)
    return np.where((u > 5.34) | (u < 0), 0, r), u

def barrel():
    W, Hh = 830, 230; cy = 112; x0 = 8; X = lambda ux: x0 + ux * PPM
    r, u = profile(W, x0); dy = np.arange(Hh)[:, None] - cy; R = r[None, :]
    inside = np.clip(R - np.abs(dy) + 0.5, 0, 1); cyl = np.sqrt(np.clip(R * R - dy * dy, 0, None))
    F = Flat(W)
    # muzzle ring: a column of rosettes in square frames; acanthus bands; moulding rings; the inscription line; breech ring squares
    def squares(ux):
        for sy in range(-110, 111, 34):
            c = F.c0 + sy; F.shape(lambda d: d.rectangle([X(ux) - 14, c - 14, X(ux) + 14, c + 14], outline=1, width=3), 5, 0.8); F.rosette(X(ux), c, 8, 5)
    squares(0.2); squares(5.19)
    for ux1, ux2 in ((0.40, 0.70), (1.45, 1.78), (3.12, 3.40), (4.62, 4.95)): F.acanthus_band(X(ux1), X(ux2), 36, 1.0)
    for ux in (1.76, 1.88, 2.0, 4.97, 5.06): F.bar(X(ux), 4, 3.0)
    F.glyphs(X(2.12), X(3.05), -70, 9); F.glyphs(X(2.12), X(3.05), -58, 7)
    for ux in (1.19, 2.55, 3.76, 4.65):                                                 # the hooks: handles standing out to the viewer, seen from the side as a bar with a short stub at each end, and a shadow
        xa, xb = X(ux) - 32, X(ux) + 32; y = F.c0 - 4
        o = F.mask(lambda d: (d.rounded_rectangle([xa, y - 5, xb, y + 5], 2, fill=1), d.rectangle([xa, y - 9, xa + 7, y + 6], fill=1), d.rectangle([xb - 7, y - 9, xb, y + 6], fill=1)))
        sh = F.mask(lambda d: d.rounded_rectangle([xa + 3, y + 4, xb + 3, y + 15], 3, fill=1))
        F.H = F.H - blur(sh, 2.5) * 7 * (1 - blur(o, 1)); F.H = F.H * (1 - blur(o, 0.9)) + blur(o, 0.9) * 22
    streak = np.asarray(Image.fromarray(noise(Hh // 14 + 2, W // 40 + 2, 1), 'F').resize((W, Hh), Image.BICUBIC)) - 0.5                     # long horizontal casting marks
    H = cyl + F.wrap(r, Hh, W) * (inside > 0.5) + streak * 1.6 * (inside > 0.5)
    rel = H - cyl; gy, gx = np.gradient(rel); edge = np.clip(np.sqrt(gx * gx + gy * gy) * 0.9, 0, 1)
    n1 = noise(Hh, W, 5) * 0.6 + noise(Hh, W, 17) * 0.4; stre = np.asarray(Image.fromarray(noise(Hh // 8, W, 2), 'F').resize((W, Hh), Image.BICUBIC))
    w = np.clip(0.82 + (n1 - 0.5) * 0.5 + (stre - 0.5) * 0.35 - edge * 0.5 - np.clip(rel, 0, 6) * 0.03, 0, 1)[..., None]
    bronze = np.array([112, 90, 58], np.float32); teal = np.array([74, 146, 124], np.float32); dark = np.array([36, 80, 74], np.float32)
    base = bronze * (1 - w) + (teal * (0.6 + 0.4 * n1[..., None]) + dark * (1 - n1[..., None]) * 0.35) * w
    return lit(H, base, inside, spec=0.18, amb=0.40), dict(w=W, h=Hh, px=float(x0 + PIV * 5.34 * PPM), py=float(cy), mx=float(x0), my=float(cy), bot=float(cy + 105))

# ---------------------------------------------------------------- carriage
# proportions and ornament follow the photographs: a long cast-iron cheek with the acanthus frieze, the palmette finial, the lion and serpent, the rear ring,
# a plain heavy wheel rim with eight leaf-shaped spokes round a big hub cap, a small rear wheel, and the lion's head on the front end.
Q = PPM / 198.5      # photograph pixels -> sprite pixels
X0, Y0 = 290, 70     # the barrel's pivot
def P(xb, yb): return (X0 + (xb - 600) * Q, Y0 + (yb - 205) * Q)

def lion_head(S, FXe, ly):
    L = S.layer()
    L.shape(lambda d: d.ellipse([FXe - 20, ly - 58, FXe + 62, ly + 58], fill=1), 14, 4, solid=True)
    for a in np.linspace(-1.9, 1.9, 13):
        cx, cy = FXe - 4 + np.cos(a) * 44, ly + np.sin(a) * 50
        L.shape(lambda d: d.ellipse([cx - 13, cy - 13, cx + 13, cy + 13], fill=1), 28, 1.8, solid=True); L.shape(lambda d: d.arc([cx - 7, cy - 7, cx + 7, cy + 7], 0, 300, fill=1, width=2), 5, 0.6, 'plus')
    L.shape(lambda d: d.polygon([(FXe + 6, ly - 40), (FXe - 14, ly - 36), (FXe - 36, ly - 24), (FXe - 46, ly - 14), (FXe - 78, ly - 2), (FXe - 82, ly + 8), (FXe - 76, ly + 14), (FXe - 66, ly + 17), (FXe - 70, ly + 24), (FXe - 62, ly + 32), (FXe - 40, ly + 38), (FXe - 22, ly + 38), (FXe + 8, ly + 34)], fill=1), 44, 3.2, solid=True)
    L.shape(lambda d: d.polygon([(FXe - 74, ly + 15), (FXe - 36, ly + 12), (FXe - 30, ly + 22), (FXe - 60, ly + 30)], fill=1), 14, 1.0, 'cut')
    for tx, ty, sg in ((-70, 15, 1), (-62, 14, 1), (-54, 13, 1), (-46, 12, 1), (-64, 28, -1), (-54, 26, -1), (-44, 24, -1)):
        L.shape(lambda d: d.polygon([(FXe + tx - 3, ly + ty), (FXe + tx + 3, ly + ty), (FXe + tx, ly + ty + 10 * sg)], fill=1), 52, 0.5)
    L.shape(lambda d: d.ellipse([FXe - 52, ly + 20, FXe - 30, ly + 30], fill=1), 36, 0.8)
    L.shape(lambda d: d.polygon([(FXe - 12, ly - 22), (FXe - 40, ly - 18), (FXe - 46, ly - 10), (FXe - 20, ly - 12)], fill=1), 62, 1.0)
    L.shape(lambda d: d.ellipse([FXe - 34, ly - 12, FXe - 22, ly - 2], fill=1), 14, 0.6, 'cut'); L.shape(lambda d: d.ellipse([FXe - 30, ly - 10, FXe - 26, ly - 5], fill=1), 60, 0.4)
    L.shape(lambda d: d.ellipse([FXe - 86, ly - 6, FXe - 70, ly + 8], fill=1), 62, 1.0)
    for i in range(3): L.shape(lambda d: d.line([(FXe - 52 + i * 5, ly - 12 + i * 3), (FXe - 62 + i * 5, ly - 4 + i * 3)], fill=1, width=2), 4, 0.5, 'cut')
    L.shape(lambda d: d.ellipse([FXe - 6, ly - 52, FXe + 12, ly - 36], fill=1), 50, 1.5, solid=True)
    for i in range(6): L.shape(lambda d: d.ellipse([FXe - 58 + i * 11, ly + 32 + (i % 2) * 4, FXe - 46 + i * 11, ly + 48 + (i % 2) * 4], fill=1), 38, 1.4, solid=True)
    S.stamp(L, FXe, ly, 1.35, kx=0.75)            # the head juts about 0.4 m from the front face

def wheel(S, cx, cy, R, petals=8, hub=0.27):
    rim = S.mask(lambda d: (d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=1), d.ellipse([cx - R * 0.80, cy - R * 0.80, cx + R * 0.80, cy + R * 0.80], fill=0)))
    S.A = np.maximum(S.A, np.clip(blur(rim, 0.7) * 1.4, 0, 1)); S.add(rim, 20, 1.6)
    S.add(S.mask(lambda d: (d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=1), d.ellipse([cx - R + 6, cy - R + 6, cx + R - 6, cy + R - 6], fill=0))), 10, 1.0, 'plus')                  # outer lip
    S.add(S.mask(lambda d: (d.ellipse([cx - R * 0.84, cy - R * 0.84, cx + R * 0.84, cy + R * 0.84], fill=1), d.ellipse([cx - R * 0.80, cy - R * 0.80, cx + R * 0.80, cy + R * 0.80], fill=0))), 14, 1.0, 'plus')  # inner lip
    for i in range(petals):                                                              # leaf-shaped spokes, bulbous, with a midrib and veins
        a = 2 * np.pi * i / petals + 0.2; ca, sa = np.cos(a), np.sin(a); nx, ny = -sa, ca
        def pt(rr, ww): return (cx + ca * rr + nx * ww, cy + sa * rr + ny * ww)
        outline = [pt(R * 0.2, 0)] + [pt(R * (0.2 + 0.6 * t), R * 0.115 * np.sin(np.pi * t) ** 0.6) for t in np.linspace(0.05, 1, 12)] + [pt(R * (0.17 + 0.6 * t), -R * 0.115 * np.sin(np.pi * t) ** 0.6) for t in np.linspace(1, 0.05, 12)]
        S.shape(lambda d: d.polygon(outline, fill=1), 34, 3.4, solid=True)
        S.shape(lambda d: d.line([pt(R * 0.24, 0), pt(R * 0.74, 0)], fill=1, width=3), 6, 0.8, 'cut')
        for t in (0.3, 0.45, 0.6):
            S.shape(lambda d: d.line([pt(R * (0.17 + 0.6 * t), 0), pt(R * (0.17 + 0.6 * (t + 0.12)), R * 0.11)], fill=1, width=2), 4, 0.6, 'cut'); S.shape(lambda d: d.line([pt(R * (0.17 + 0.6 * t), 0), pt(R * (0.17 + 0.6 * (t + 0.12)), -R * 0.11)], fill=1, width=2), 4, 0.6, 'cut')
        S.shape(lambda d: d.ellipse([pt(R * 0.8, 0)[0] - R * 0.05, pt(R * 0.8, 0)[1] - R * 0.05, pt(R * 0.8, 0)[0] + R * 0.05, pt(R * 0.8, 0)[1] + R * 0.05], fill=1), 8, 0.8, 'plus')
    S.shape(lambda d: d.ellipse([cx - R * hub * 1.3, cy - R * hub * 1.3, cx + R * hub * 1.3, cy + R * hub * 1.3], fill=1), 36, 2.5, solid=True)
    S.shape(lambda d: d.ellipse([cx - R * hub, cy - R * hub, cx + R * hub, cy + R * hub], fill=1), 52, 2.5, solid=True)
    S.shape(lambda d: d.ellipse([cx - R * hub * 0.5, cy - R * hub * 0.5, cx + R * hub * 0.5, cy + R * hub * 0.5], fill=1), 62, 1.5)
    S.shape(lambda d: d.rectangle([cx - 2, cy - R * hub * 0.35, cx + 2, cy + R * hub * 0.35], fill=1), 10, 0.5, 'cut')

def wheel_t(S, cx, cy, R):
    """The big wheel from the user's template: hub, hoop and rim as in the drawing; spoke type 1 (numbers 1-4) pointing up and its copies every 90 degrees, spoke type Z between them."""
    from scipy import ndimage as ndi
    from scipy.ndimage import affine_transform
    k = R / 134.5; ox, oy = cx - (645 - 457) * k, cy - 267 * k; size = (S.w, S.h); yy, xx = np.mgrid[:S.h, :S.w]; rr = np.hypot(xx - cx, yy - cy)
    T = lambda n: os.path.join(HERE, 'tpl', n)
    lay = lambda n: line_template(T(n), size, k, ox, oy)[0]
    rim = (rr <= R) & (rr > R * 118 / 134.5); S.A = np.maximum(S.A, np.clip(blur(rim.astype(np.float32), 0.7) * 1.4, 0, 1)); S.add(rim.astype(np.float32), 20, 1.6)
    S.add(((rr <= R) & (rr > R - 6)).astype(np.float32), 10, 1.0, 'plus'); S.add(((rr <= R * 0.877) & (rr > R * 0.877 - 4)).astype(np.float32), 14, 1.0, 'plus')
    S.add(((rr < R * 95 / 134.5 + 2) & (rr > R * 95 / 134.5 - 2)).astype(np.float32), 14, 1.0, 'plus')                     # the hoop that ties the spokes
    rot = lambda a, deg: affine_transform(a.astype(np.float32), (lambda t: np.array([[np.cos(t), -np.sin(t)], [np.sin(t), np.cos(t)]]))(np.radians(deg)), offset=None, order=1) if False else a
    SC = 1.13                                                                                 # the inner assembly (hub + spokes) is enlarged until every spoke tip meets the rim
    def turn(a, deg):
        t = np.radians(deg); M = np.array([[np.cos(t), -np.sin(t)], [np.sin(t), np.cos(t)]]) / SC; c = np.array([cy, cx])
        return affine_transform(a.astype(np.float32), M, offset=c - M @ c, order=1)
    for name, angs in (('tsar_spoke1.png', (0, 90, 180, 270)), ('tsar_spokeZ.png', (0, 90, 180, 270))):
        Ls = lay(name); ring = (np.abs(rr - R * 95 / 134.5) <= 2.2 * k) | (np.abs(rr - R * 118.5 / 134.5) <= 2.2 * k)
        body = ndi.binary_fill_holes(ndi.binary_closing(Ls & ~ring, structure=np.ones((3, 3)), iterations=4)) & (rr > R * 0.2) & (rr < R * 0.95)
        for a in angs:
            m, ln = turn(body, a), turn(Ls, a)
            S.A = np.maximum(S.A, np.clip(blur(m, 0.7) * 1.4, 0, 1)); S.H = np.maximum(S.H, blur(m, 2.2) * 34) - blur(ln, 0.8) * 7 * (m > 0.5)
    hub = (rr <= 38 * k * SC).astype(np.float32); Lh = turn(lay('tsar_hub.png'), 0)
    S.A = np.maximum(S.A, np.clip(blur(hub, 0.7) * 1.4, 0, 1)); S.H = np.maximum(S.H, blur(hub, 1.6) * 46) - blur(Lh, 0.8) * 8 * hub
    S.shape(lambda d: d.ellipse([cx - 36 * k, cy - 36 * k, cx + 36 * k, cy + 36 * k], fill=1), 56, 1.5)

def solid_wheel(S, cx, cy, R):
    """The small rear wheel is a solid disc: rim, a recessed face with a ring of rivets, and a big hub cap."""
    e = lambda r: [cx - r, cy - r, cx + r, cy + r]
    S.shape(lambda d: d.ellipse(e(R), fill=1), 24, 2.0, solid=True)
    S.shape(lambda d: d.ellipse(e(R), outline=1, width=max(3, int(R * 0.1))), 14, 1.4, 'plus')                 # rim band
    S.shape(lambda d: d.ellipse(e(R * 0.8), outline=1, width=2), 6, 0.8, 'cut')                                    # step down to the face
    S.shape(lambda d: d.ellipse(e(R * 0.72), fill=1), 8, 2.0, 'cut')                                               # the face sits lower than the rim
    for i in range(12):
        a = 2 * np.pi * i / 12; px, py = cx + np.cos(a) * R * 0.88, cy + np.sin(a) * R * 0.88; z = max(1.5, R * 0.03)
        S.shape(lambda d: d.ellipse([px - z, py - z, px + z, py + z], fill=1), 8, 0.7, 'plus')                    # rivets on the rim
    S.shape(lambda d: d.ellipse(e(R * 0.38), fill=1), 36, 2.0, solid=True); S.shape(lambda d: d.ellipse(e(R * 0.28), fill=1), 14, 1.4, 'plus')
    S.shape(lambda d: d.ellipse(e(R * 0.12), fill=1), 14, 1.0, 'plus')

def iron(S, tint=1.0, rust=0.0):
    H, A = S.H, np.clip(S.A, 0, 1); n = noise(*H.shape, 4) * 0.5 + noise(*H.shape, 14) * 0.5
    base = np.array([84, 88, 98], np.float32)[None, None, :] * (0.85 + 0.3 * n[..., None]) * tint
    base = base * (1 - rust) + np.array([120, 80, 56], np.float32) * rust * n[..., None]
    return lit(H, base, A, spec=0.20, amb=0.40, k=1.2)

def carriage(far):
    W, Hh = 860, 470; SM = 98; YB = 205 + (P(0, 505)[1] + 225 * Q - SM * Q - Y0) / Q; S = Sculpt(W, Hh); bigc = P(570, 505); bigR = 225 * Q; smR = SM * Q; smc = (P(1135, 0)[0], bigc[1] + bigR - smR)   # rear wheel stands on the same ground line
    meta = dict(w=W, h=Hh, px=float(X0), py=float(Y0), mx=float(X0 - 200), my=float(Y0), bot=float(bigc[1] + bigR))
    k = bigR / 134.5; TP = os.path.join(HERE, 'tpl', 'tsar_carriage_outline.png'); ox_, oy_ = bigc[0] - 188 * k, bigc[1] - 267 * k + 2; mk = template_mark(TP, k, ox_, oy_)
    if mk: smc = (mk[0], mk[1]); smR = bigc[1] + bigR - mk[1]                         # the rear wheel's centre is marked on the template; it stands on the same ground line
    if far:
        solid_wheel(S, smc[0], smc[1], smR); return iron(S, 0.75), meta
    # carriage ornament from the user's line template (mirrored so the muzzle looks left); the wheel is drawn apart from it
    from scipy import ndimage as ndi
    k = bigR / 134.5; ytop = P(0, 236)[1]
    Lc, Fc = line_template(TP, (W, Hh), k, ox_, oy_); mk = template_mark(TP, k, ox_, oy_)
    yy0, xx0 = np.mgrid[:Hh, :W]; disc0 = ((xx0 - bigc[0]) ** 2 + (yy0 - bigc[1]) ** 2) < (bigR * 1.07) ** 2
    lab, nl = ndi.label(Fc & ~disc0); sizes = ndi.sum(Fc, lab, range(1, nl + 1)); big = 1 + int(np.argmax(sizes))
    inner = lab == big                                                                      # the plain plate between the border line and the ornaments
    orn = (Fc & ~disc0) & ~inner; grv = Lc & ~disc0
    plate = ndi.binary_fill_holes(Lc | Fc) | (((xx0 - bigc[0]) ** 2 + (yy0 - bigc[1]) ** 2) < (bigR * 1.0) ** 2)
    pf = plate.astype(np.float32); of = orn.astype(np.float32)
    S.A = np.maximum(S.A, np.clip(blur(np.maximum(pf, of), 0.8) * 1.4, 0, 1))
    S.H = S.H + blur(pf, 1.5) * 22 + blur(pf - ndi.binary_erosion(plate, iterations=int(10 * Q) + 3), 1.4) * 8 + blur(of, 1.1) * 16 - blur(grv.astype(np.float32), 0.8) * 7
    poly = None
    lion_head(S, P(425, 0)[0], P(0, 360)[1])
    # keep the two ornament sets apart: the cheek behind the wheel is left plain, the wheel is its own sculpt with its own lighting
    disc = np.asarray(S.mask(lambda d: d.ellipse([bigc[0] - bigR - 3, bigc[1] - bigR - 3, bigc[0] + bigR + 3, bigc[1] + bigR + 3], fill=1)))
    base = plate.astype(np.float32) * 22
    S.H = np.where(disc > 0.5, np.minimum(S.H, base + 0), S.H)
    Wh = Sculpt(W, Hh); wheel_t(Wh, bigc[0], bigc[1], bigR)
    WM = np.clip(Wh.A, 0, 1); WI = np.asarray(Wh.mask(lambda d: d.ellipse([bigc[0] - bigR * 0.8, bigc[1] - bigR * 0.8, bigc[0] + bigR * 0.8, bigc[1] + bigR * 0.8], fill=1)))
    cheek = plate.astype(np.float32)
    cimg = np.asarray(iron(S, 1.0, 0.1)).astype(np.float32); wimg = np.asarray(iron(Wh, 1.05, 0.05)).astype(np.float32)
    sh = blur(np.roll(np.roll(WM, 9, 0), 7, 1), 5) * (1 - WM) * 0.6
    gap = WI * (1 - WM) * 0.55                                                              # cheek seen deep behind the spokes
    cimg[..., :3] *= (1 - np.maximum(sh, gap))[..., None]
    yy = np.arange(Hh)[:, None] * np.ones((1, W)); ytop = P(0, 236)[1]
    cast = blur(np.roll(cheek, -14, 0), 5) * (1 - np.clip(S.A, 0, 1)) * (yy < ytop) * 0.55
    ca = cimg[..., 3] / 255.0; ca2 = np.maximum(ca, cast); cimg[..., :3] = cimg[..., :3] * ca[..., None] / np.maximum(ca2, 1e-3)[..., None]
    wa = wimg[..., 3:4] / 255.0 * (WM > 0.02)[..., None]
    out = cimg.copy(); out[..., :3] = wimg[..., :3] * wa + cimg[..., :3] * (1 - wa); out[..., 3] = np.maximum(ca2, wa[..., 0]) * 255
    a = out
    return Image.fromarray(a.astype(np.uint8), 'RGBA'), meta

if __name__ == '__main__':
    parts = {'tsar': barrel(), 'tsar_c': carriage(False), 'tsar_b': carriage(True)}
    idx = json.load(open(os.path.join(OUT, 'index.json')))
    for k, (img, meta) in parts.items():
        f = f'CANNON_ART_{k}.png'; img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART'][k] = meta; print(k, img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    if len(sys.argv) > 1: montage([os.path.join(OUT, 'CANNON_ART_tsar.png'), os.path.join(OUT, 'CANNON_ART_tsar_c.png')], sys.argv[1], scale=0.6)
