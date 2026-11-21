"""Draws the Tsar Cannon (1586, Moscow Kremlin) and its ornate 1835 cast-iron carriage into res/art/CANNON_ART_tsar(.png, _b, _c) and their index.json entries.
Built with tools/relief.py (Sculpt/Flat ornament tools): bronze with verdigris, belts, muzzle mouldings, side hooks, the Fyodor panel; carriage with a lion head at the front,
scroll-filled cheek and spoked wheels. 150 px per metre (the game scales it).   python3 tools/make_tsar.py [preview.png]"""
import numpy as np, json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image
from relief import *
PPM = 150
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'res', 'art')

# ---------------------------------------------------------------- barrel
def profile(W, x0):
    u = (np.arange(W) - x0) / PPM; r = np.zeros(W)
    def seg(a, b, ra, rb):
        sel = (u >= a) & (u < b); r[sel] = ra + (rb - ra) * (u[sel] - a) / (b - a)
    seg(0, 0.04, 80, 98); seg(0.04, 0.32, 98, 99); seg(0.32, 0.40, 99, 90); seg(0.40, 0.50, 90, 90); seg(0.50, 0.62, 90, 100); seg(0.62, 0.72, 100, 88)
    seg(0.72, 4.62, 87, 93); seg(4.62, 4.72, 93, 99); seg(4.72, 5.02, 99, 99); seg(5.02, 5.08, 99, 92); seg(5.08, 5.34, 92, 92)
    for c, w, a in ((1.55, 0.07, 6), (2.75, 0.07, 6), (3.95, 0.07, 6), (4.38, 0.07, 6), (0.95, 0.045, 4)): r += np.exp(-((u - c) / w) ** 2) * a
    tt = np.clip((u - 5.08) / 0.26, 0, 1); r = np.where(u > 5.08, np.sqrt(np.clip(1 - tt ** 2, 0, 1)) * 92 + 4, r)
    knob = (u > 5.30) & (u <= 5.46); r = np.where(knob, 30 * np.sqrt(np.clip(1 - ((u - 5.30) / 0.16) ** 2 * 0.2, 0, 1)), r)
    return np.where((u > 5.46) | (u < 0), 0, r), u

def barrel():
    W, Hh = 830, 230; cy = 112; x0 = 8; X = lambda ux: x0 + ux * PPM
    r, u = profile(W, x0); dy = np.arange(Hh)[:, None] - cy; R = r[None, :]
    inside = np.clip(R - np.abs(dy) + 0.5, 0, 1); cyl = np.sqrt(np.clip(R * R - dy * dy, 0, None))
    F = Flat(W)                                                                         # the ornament, flat
    F.rope(X(0.06), X(0.30)); F.beads(X(0.45)); F.leaves(X(0.53), 4.5, 24, 9, 24); F.leaves(X(0.60), 4.5, 24, 9, 24, 12)
    for ub in (0.33, 0.36): F.bar(X(ub) + 1.5, 3, 3.5)
    for ux in (0.74, 1.62, 2.72, 3.92, 4.35, 4.66): F.bar(X(ux)); F.beads(X(ux), 2.6, 4, 9)
    F.arabesque(X(0.84), X(1.5))
    F.cartouche(X(1.7), X(2.0), -100, 100); F.cartouche(X(3.12), X(3.45), -100, 100); F.cartouche(X(3.55), X(3.85), -100, 100)
    F.cartouche(X(2.05), X(3.05), -62, 62, lattice=False)                               # the main panel: the Tsar on horseback
    cxm = int((X(2.05) + X(3.05)) // 2); c = F.c0 + 14
    def horse(d):
        d.ellipse([cxm - 34, c - 4, cxm + 26, c + 20], fill=1); d.polygon([(cxm + 16, c - 2), (cxm + 40, c - 24), (cxm + 50, c - 18), (cxm + 34, c + 10)], fill=1)
        d.polygon([(cxm + 46, c - 26), (cxm + 62, c - 14), (cxm + 54, c - 10), (cxm + 42, c - 18)], fill=1)
        for lx, ang in ((-28, -4), (-14, 3), (10, -2), (22, 5)): d.line([(cxm + lx, c + 14), (cxm + lx + ang, c + 34)], fill=1, width=6)
        d.line([(cxm - 34, c + 4), (cxm - 48, c + 24)], fill=1, width=5); d.polygon([(cxm - 10, c - 4), (cxm + 4, c - 4), (cxm + 2, c - 32), (cxm - 8, c - 32)], fill=1)
        d.ellipse([cxm - 10, c - 44, cxm + 4, c - 30], fill=1); d.polygon([(cxm - 11, c - 42), (cxm - 6, c - 52), (cxm - 1, c - 45), (cxm + 4, c - 52), (cxm + 5, c - 42)], fill=1)
        d.line([(cxm - 2, c - 28), (cxm + 22, c - 38)], fill=1, width=3)
    F.shape(horse, 8, 0.9); F.glyphs(X(2.2), X(2.9), -56, 9); F.glyphs(X(2.2), X(2.9), 46, 9)
    F.leaves(X(4.78), 4, 26, 9, 22); F.leaves(X(4.92), 4, 22, 8, 22, 11); F.beads(X(5.04), 2.6, 4, 9)
    for ux in (0.98, 1.6, 3.5, 4.15):                                                   # side hooks stand out toward the viewer: a short bar and its shadow
        xa, xb = X(ux) - 22, X(ux) + 22; o = F.mask(lambda d: d.rounded_rectangle([xa, F.c0 - 4, xb, F.c0 + 4], 2, fill=1)); sh = F.mask(lambda d: d.rounded_rectangle([xa + 2, F.c0 + 2, xb + 2, F.c0 + 12], 3, fill=1))
        F.H = F.H - blur(sh, 2.5) * 6 * (1 - blur(o, 1)); F.H = F.H * (1 - blur(o, 0.9)) + blur(o, 0.9) * 20
    H = cyl + F.wrap(r, Hh, W) * (inside > 0.5)
    rel = H - cyl; gy, gx = np.gradient(rel); edge = np.clip(np.sqrt(gx * gx + gy * gy) * 0.9, 0, 1)
    n1 = noise(Hh, W, 5) * 0.6 + noise(Hh, W, 17) * 0.4; stre = np.asarray(Image.fromarray(noise(Hh // 8, W, 2), 'F').resize((W, Hh), Image.BICUBIC))
    w = np.clip(0.80 + (n1 - 0.5) * 0.5 + (stre - 0.5) * 0.35 - edge * 0.55 - np.clip(rel, 0, 6) * 0.03, 0, 1)[..., None]            # verdigris in the hollows, bare bronze on the high edges
    bronze = np.array([128, 94, 54], np.float32); teal = np.array([66, 132, 112], np.float32); dark = np.array([40, 84, 76], np.float32)
    base = bronze * (1 - w) + (teal * (0.6 + 0.4 * n1[..., None]) + dark * (1 - n1[..., None]) * 0.35) * w
    return lit(H, base, inside, spec=0.18, amb=0.40), dict(w=W, h=Hh, px=float(x0 + 0.72 * 5.34 * PPM), py=float(cy), mx=float(x0), my=float(cy), bot=float(cy + 105))

# ---------------------------------------------------------------- carriage
def lion(S, FXe, ly):
    """the lion's head on the front end of the carriage, in profile: mane ringlets, brow, nose, open mouth, teeth, beard locks"""
    L = S.layer()
    m = L.shape(lambda d: d.ellipse([FXe - 20, ly - 58, FXe + 62, ly + 58], fill=1), 14, 4, solid=True)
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
    for k in range(5): L.shape(lambda d: d.ellipse([FXe - 57 + k * 6, ly + 4.5 - (k % 2) * 3, FXe - 54 + k * 6, ly + 7.5 - (k % 2) * 3], fill=1), 5, 0.4, 'cut')
    L.shape(lambda d: d.ellipse([FXe - 6, ly - 52, FXe + 12, ly - 36], fill=1), 50, 1.5, solid=True)
    for i in range(6): L.shape(lambda d: d.ellipse([FXe - 58 + i * 11, ly + 32 + (i % 2) * 4, FXe - 46 + i * 11, ly + 48 + (i % 2) * 4], fill=1), 38, 1.4, solid=True)
    S.stamp(L, FXe, ly, 1.4)

def wheel(S, cx, cy, R, n):
    S.solid(S.mask(lambda d: d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=1)))
    rim = S.mask(lambda d: (d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=1), d.ellipse([cx - R + 15, cy - R + 15, cx + R - 15, cy + R - 15], fill=0)))
    tire = S.mask(lambda d: (d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=1), d.ellipse([cx - R + 7, cy - R + 7, cx + R - 7, cy + R - 7], fill=0)))
    S.A = np.maximum(S.A, np.clip(blur(rim, 0.7) * 1.4, 0, 1)); S.add(rim, 30); S.add(tire, 8)
    for i in range(n):
        a = 2 * np.pi * i / n + 0.17; cv = [(cx + np.cos(a + 0.2 * np.sin(np.pi * t)) * (20 + (R - 32) * t), cy + np.sin(a + 0.2 * np.sin(np.pi * t)) * (20 + (R - 32) * t)) for t in np.linspace(0, 1, 16)]
        S.shape(lambda d: d.line(cv, fill=1, width=int(R * 0.09)), 26, 2, solid=True)
        S.shape(lambda d: d.line([(cx + np.cos(a) * R * 0.42, cy + np.sin(a) * R * 0.42), (cx + np.cos(a + 0.35) * R * 0.62, cy + np.sin(a + 0.35) * R * 0.62), (cx + np.cos(a + 0.1) * R * 0.78, cy + np.sin(a + 0.1) * R * 0.78)], fill=1, width=3), 5, 1)
    S.shape(lambda d: d.ellipse([cx - R * 0.24, cy - R * 0.24, cx + R * 0.24, cy + R * 0.24], fill=1), 40, 2.5, solid=True)
    for i in range(12):
        a = 2 * np.pi * i / 12; S.shape(lambda d: d.ellipse([cx + np.cos(a) * R * 0.2 - R * 0.07, cy + np.sin(a) * R * 0.2 - R * 0.05, cx + np.cos(a) * R * 0.2 + R * 0.07, cy + np.sin(a) * R * 0.2 + R * 0.05], fill=1), 46, 1.2)
    S.shape(lambda d: d.ellipse([cx - R * 0.13, cy - R * 0.13, cx + R * 0.13, cy + R * 0.13], fill=1), 50, 2)
    for i in range(8):
        a = 2 * np.pi * i / 8; S.shape(lambda d: d.ellipse([cx + np.cos(a) * R * 0.19 - 3, cy + np.sin(a) * R * 0.19 - 3, cx + np.cos(a) * R * 0.19 + 3, cy + np.sin(a) * R * 0.19 + 3], fill=1), 6, 1)

def iron(S, tint=1.0, rust=0.0):
    H, A = S.H, np.clip(S.A, 0, 1); n = noise(*H.shape, 4) * 0.5 + noise(*H.shape, 14) * 0.5
    base = np.array([92, 96, 104], np.float32)[None, None, :] * (0.85 + 0.3 * n[..., None]) * tint
    base = base * (1 - rust) + np.array([120, 80, 56], np.float32) * rust * n[..., None]
    return lit(H, base, A, spec=0.20, amb=0.40, k=1.2)

def carriage(far):
    W, Hh = 720, 400; X0, Y0 = 370, 100; S = Sculpt(W, Hh); meta = dict(w=W, h=Hh, px=float(X0), py=float(Y0), mx=float(X0 - 200), my=float(Y0), bot=float(Y0 + 279))
    big, small = (X0 + 60, Y0 + 160, 118, 10), (X0 - 165, Y0 + 222, 58, 8)
    if far:
        wheel(S, big[0] + 6, big[1] - 5, big[2], big[3]); wheel(S, small[0] + 5, small[1] - 4, small[2], small[3]); return iron(S, 0.55), meta
    def cheek(d):
        pts = [(X0 - 215, Y0 + 56), (X0 + 215, Y0 + 56), (X0 + 215, Y0 + 150)] + [(X0 + 215 - i * 48, Y0 + 205 + (10 if i % 2 else 0)) for i in range(9)] + [(X0 - 215, Y0 + 150)]; d.polygon(pts, fill=1)
    S.shape(cheek, 20, 2.5, solid=True)
    S.shape(lambda d: d.rounded_rectangle([X0 - 195, Y0 + 72, X0 + 195, Y0 + 168], 14, outline=1, width=7), 9, 1.4)
    # engraved ground: spiral curls with leaves joined by stems
    FX1, FX2, FY1, FY2 = X0 - 190, X0 + 190, Y0 + 76, Y0 + 166; fld = S.mask(lambda d: d.rounded_rectangle([FX1, FY1, FX2, FY2], 12, fill=1)); G = Sculpt(W, Hh)
    def spiral(cx, cy, r, sg, turns=2.1): return [(cx + np.cos(a * sg) * r * (1 - a / (2 * np.pi * turns) * 0.9), cy + np.sin(a * sg) * r * (1 - a / (2 * np.pi * turns) * 0.9)) for a in np.linspace(0, 2 * np.pi * turns, 50)]
    def leaf(cx, cy, ang, ln, wd): ca, sa = np.cos(ang), np.sin(ang); return [(cx, cy), (cx + ca * ln * .5 - sa * wd, cy + sa * ln * .5 + ca * wd), (cx + ca * ln, cy + sa * ln), (cx + ca * ln * .5 + sa * wd, cy + sa * ln * .5 - ca * wd)]
    for k, gx in enumerate(range(int(FX1 + 24), int(FX2 - 10), 46)):
        for gy in range(int(FY1 + 22), int(FY2 - 8), 44):
            sg = 1 if (k + (gy // 44)) % 2 == 0 else -1
            G.shape(lambda d: d.line(spiral(gx, gy, 17, sg), fill=1, width=4), 1, 0.8); G.shape(lambda d: d.polygon(leaf(gx + 14 * sg, gy - 16, -0.7 * sg, 15, 5), fill=1), 1, 0.7)
            G.shape(lambda d: d.polygon(leaf(gx - 12 * sg, gy + 15, 2.4 * sg, 13, 4.5), fill=1), 1, 0.7); G.shape(lambda d: d.ellipse([gx - 3, gy - 3, gx + 3, gy + 3], fill=1), 1, 0.8)
            if gx < FX2 - 40: G.shape(lambda d: d.arc([gx + 4, gy - 14, gx + 50, gy + 14], 200, 340, fill=1, width=3), 1, 0.8)
    S.H += blur(np.clip(G.H, 0, 1) * fld, 0.5) * 8
    S.shape(lambda d: [d.line([(xx, Y0 + 62), (xx + 6, Y0 + 70)], fill=1, width=3) for xx in range(int(X0 - 205), int(X0 + 205), 7)], 6, 0.6, 'plus')
    S.shape(lambda d: [d.ellipse([xx - 3, Y0 + 173, xx + 3, Y0 + 179], fill=1) for xx in range(int(X0 - 190), int(X0 + 190), 12)], 7, 0.6, 'plus')
    lion(S, X0 - 215, Y0 + 112)
    S.shape(lambda d: d.polygon([(X0 + 200, Y0 + 150), (X0 + 245, Y0 + 205), (X0 + 245, Y0 + 279), (X0 + 190, Y0 + 279), (X0 + 190, Y0 + 205)], fill=1), 14, 2.5, solid=True)       # rear foot
    S.shape(lambda d: d.rectangle([X0 - 215, Y0 + 50, X0 + 215, Y0 + 62], fill=1), 26, 1.2, solid=True)                                                                          # lip of the cradle
    wheel(S, big[0], big[1], big[2], big[3]); wheel(S, small[0], small[1], small[2], small[3])
    WM = np.zeros_like(S.A)                                                                                                                                                         # the wheels' shadow on the cheek
    for cx, cy, R, _ in (big, small): WM = np.maximum(WM, np.asarray(S.mask(lambda d: d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=1))))
    sh = blur(np.roll(np.roll(WM, 9, 0), 7, 1), 5) * (1 - WM) * 0.55
    img = iron(S, 1.0, 0.12); a = np.asarray(img).astype(np.float32); a[..., :3] = np.clip(a[..., :3] * ((1 - sh)[..., None] * (1 + 0.22 * WM[..., None]) * (1 - 0.12 * (1 - WM[..., None]))), 0, 255)
    return Image.fromarray(a.astype(np.uint8), 'RGBA'), meta

if __name__ == '__main__':
    parts = {'tsar': barrel(), 'tsar_c': carriage(False), 'tsar_b': carriage(True)}
    idx = json.load(open(os.path.join(OUT, 'index.json')))
    for k, (img, meta) in parts.items():
        f = f'CANNON_ART_{k}.png'; img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART'][k] = meta; print(k, img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    if len(sys.argv) > 1: montage([os.path.join(OUT, 'CANNON_ART_tsar.png'), os.path.join(OUT, 'CANNON_ART_tsar_c.png')], sys.argv[1], scale=0.6)
