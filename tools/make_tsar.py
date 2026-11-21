"""Draws the Tsar Cannon (1586, Moscow Kremlin) and its ornate 1835 cast-iron carriage: res/art/CANNON_ART_tsar(.png, _b, _c) and their index.json entries.
Bronze with verdigris, eight cast brackets, muzzle ring and belts, a relief panel of Tsar Fyodor on horseback; the carriage has the lion's head, scroll borders and spoked wheels.
Height-field relief lit from the upper left, 150 px per metre (the game scales it)."""
import numpy as np, json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image, ImageDraw
from relief import *
PPM = 150
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'res', 'art')

# ---------------------------------------------------------------- barrel
def barrel():
    W, Hh = 830, 230; cy = 112; x0 = 8; L = int(5.34 * PPM)
    xs = np.arange(W); u = (xs - x0) / PPM                                   # metres from the muzzle
    r = np.zeros(W)
    def seg(a, b, ra, rb, m):
        sel = (u >= a) & (u < b); t = (u[sel] - a) / (b - a); r[sel] = ra + (rb - ra) * t
    seg(0, 0.04, 80, 98, 0); seg(0.04, 0.32, 98, 99, 0); seg(0.32, 0.40, 99, 90, 0); seg(0.40, 0.50, 90, 90, 0)
    seg(0.50, 0.62, 90, 100, 0); seg(0.62, 0.72, 100, 88, 0)                 # the muzzle moulding
    seg(0.72, 4.62, 87, 93, 0); seg(4.62, 4.72, 93, 99, 0); seg(4.72, 5.02, 99, 99, 0); seg(5.02, 5.08, 99, 92, 0)
    seg(5.08, 5.34, 92, 92, 0)
    for c, w, a in ((1.55, 0.07, 6), (2.75, 0.07, 6), (3.95, 0.07, 6), (4.38, 0.07, 6), (0.95, 0.045, 4)):      # belts
        r += np.exp(-((u - c) / w) ** 2) * a
    tt = np.clip((u - 5.08) / 0.26, 0, 1); cap = np.where(u > 5.08, np.sqrt(np.clip(1 - tt ** 2, 0, 1)) * 92 + 4, r); r = np.where(u > 5.08, np.maximum(cap, 0), r)
    knob = (u > 5.30) & (u <= 5.46); r = np.where(knob, 30 * np.sqrt(np.clip(1 - ((u - 5.30) / 0.16) ** 2 * 0.2, 0, 1)), r)
    r = np.where(u > 5.46, 0, r); r = np.where(u < 0, 0, r)
    ys = np.arange(Hh)[:, None]; dy = ys - cy
    R = r[None, :]
    inside = np.clip(R - np.abs(dy) + 0.5, 0, 1)
    cyl = np.sqrt(np.clip(R * R - dy * dy, 0, None))
    # reliefs (height in px)
    rel = np.zeros((Hh, W), np.float32)
    def box(x1, y1, x2, y2, h, rad=3):
        m = mask_of(lambda d: d.rectangle([x1, y1, x2, y2], fill=h), W, Hh); return blur(m, rad)
    lug = np.zeros((Hh, W), np.float32); lugm = np.zeros((Hh, W), np.float32)      # (the eight brackets sit on the sides of the barrel: four pairs, the near four are drawn in the flat ornament below)
    # ---- the ornament is drawn flat (x along the barrel, s round it) and then wrapped on the cylinder, so it narrows towards the edges like the real thing
    VN = 290; c0 = VN // 2; F = np.zeros((VN, W), np.float32)
    def fl(fn, h, rad=0.8):
        nonlocal F
        F += blur(mask_of(fn, W, VN), rad) * h
    def X(ux): return x0 + ux * PPM
    def rope(ux1, ux2, h=3.2, step=7, slant=7):                              # twisted rope moulding
        for xx in np.arange(X(ux1), X(ux2), 5):
            for yy in range(0, VN, step * 2):
                fl(lambda d: d.line([(xx, yy), (xx + slant, yy + step)], fill=1, width=3), h, 0.7)
    def beads(ux, r=3.4, h=5, step=11):
        for yy in range(5, VN, step): fl(lambda d: d.ellipse([X(ux) - r, yy - r, X(ux) + r, yy + r], fill=1), h, 0.8)
    def leaves(ux1, ux2, n=2, h=4.5, ln=26, wd=8, step=22, off=0):         # rows of pointed leaves
        for k in range(n):
            xx = X(ux1) + k * (X(ux2) - X(ux1)) / max(1, n - 1) if n > 1 else X(ux1)
            for yy in range(off, VN, step):
                fl(lambda d: d.polygon([(xx, yy), (xx + ln * 0.45, yy - wd), (xx + ln, yy), (xx + ln * 0.45, yy + wd)], fill=1), h, 0.8)
                fl(lambda d: d.line([(xx + 2, yy), (xx + ln - 3, yy)], fill=1, width=1), -h * 0.7, 0.5)
    def rosette(cx, cy, r, h=5):
        fl(lambda d: d.ellipse([cx - r, cy - r, cx + r, cy + r], outline=1, width=2), h, 0.8)
        for i in range(8):
            a = 2 * np.pi * i / 8; fl(lambda d: d.ellipse([cx + np.cos(a) * r * 0.55 - r * 0.28, cy + np.sin(a) * r * 0.55 - r * 0.2, cx + np.cos(a) * r * 0.55 + r * 0.28, cy + np.sin(a) * r * 0.55 + r * 0.2], fill=1), h * 0.9, 0.7)
        fl(lambda d: d.ellipse([cx - r * 0.22, cy - r * 0.22, cx + r * 0.22, cy + r * 0.22], fill=1), h * 1.2, 0.7)
    def scroll(cx, cy, r, turns=1.6, sgn=1, h=4):                           # a spiral curl
        pts = [(cx + np.cos(a * sgn) * r * (1 - a / (2 * np.pi * turns) * 0.85), cy + np.sin(a * sgn) * r * (1 - a / (2 * np.pi * turns) * 0.85)) for a in np.linspace(0, 2 * np.pi * turns, 40)]
        fl(lambda d: d.line(pts, fill=1, width=3), h, 0.7)
    def arabesque(ux1, ux2, step=46):                                      # medallions joined by S-scrolls
        k = 0
        for xx in np.arange(X(ux1), X(ux2), step):
            for yy in range(14 + (step // 2 if k % 2 else 0), VN, step):
                rosette(xx, yy, 13); scroll(xx + 24, yy - 9, 9, 1.5, 1); scroll(xx + 24, yy + 9, 9, 1.5, -1)
            k += 1
    def lattice(ux1, ux2, s1, s2, step=11, h=2.6):                          # diamond lattice inside a panel
        x1, x2 = X(ux1), X(ux2)
        for k in range(-60, 120):
            fl(lambda d: d.line([(x1, c0 + s1 + k * step * 0.7 - 30), (x2, c0 + s1 + k * step * 0.7 - 30 + (x2 - x1))], fill=1, width=1), h, 0.6)
            fl(lambda d: d.line([(x1, c0 + s1 + k * step * 0.7 - 30 + (x2 - x1)), (x2, c0 + s1 + k * step * 0.7 - 30)], fill=1, width=1), h, 0.6)
    def frame(ux1, ux2, s1, s2, h=7, w=7, rad=10):
        fr = mask_of(lambda d: d.rounded_rectangle([X(ux1), c0 + s1, X(ux2), c0 + s2], rad, fill=1), W, VN); fr2 = mask_of(lambda d: d.rounded_rectangle([X(ux1) + w, c0 + s1 + w, X(ux2) - w, c0 + s2 - w], max(2, rad - 4), fill=1), W, VN)
        return fr, fr2
    def cartouche(ux1, ux2, s1, s2, fill_lattice=True):
        nonlocal F
        fr, fr2 = frame(ux1, ux2, s1, s2); F += blur(fr, 1.0) * 6 - blur(fr2, 1.0) * 3.5
        if fill_lattice:
            L0 = F.copy(); F *= 0; lattice(ux1, ux2, s1, s2); lat = F.copy(); F = L0 + lat * blur(fr2, 1.0)
    def glyphs(ux1, ux2, s, hgt=11):                                       # lines of cast lettering
        xx = X(ux1); end = X(ux2)
        while xx < end:
            g = rng.integers(0, 5); w = int(rng.integers(5, 10)); y1, y2 = c0 + s, c0 + s + hgt
            def gl(d, xx=xx, g=g, w=w, y1=y1, y2=y2):
                if g == 0: d.line([(xx, y1), (xx, y2)], fill=1, width=2); d.line([(xx, y1 + 2), (xx + w, y1 + 2)], fill=1, width=2)
                elif g == 1: d.arc([xx, y1, xx + w, y2], 90, 270, fill=1, width=2); d.line([(xx + w // 2, y1), (xx + w // 2, y2)], fill=1, width=2)
                elif g == 2: d.line([(xx, y2), (xx + w // 2, y1), (xx + w, y2)], fill=1, width=2); d.line([(xx + 2, y2 - 4), (xx + w - 2, y2 - 4)], fill=1, width=1)
                elif g == 3: d.ellipse([xx, y1, xx + w, y2], outline=1, width=2)
                else: d.line([(xx, y1), (xx + w, y2)], fill=1, width=2); d.line([(xx + w, y1), (xx, y2)], fill=1, width=2)
            fl(gl, 3.8, 0.6); xx += w + rng.integers(3, 6) + (10 if rng.random() < 0.12 else 0)
    # muzzle: rope on the lip, beads, a leaf frieze on the moulding, then a palmette band
    rope(0.06, 0.30); beads(0.45); leaves(0.53, 0.53, 1, 4.5, 24, 9, 24); leaves(0.60, 0.60, 1, 4.5, 24, 9, 24, 12)
    for ub in (0.33, 0.36): fl(lambda d: d.rectangle([X(ub), 0, X(ub) + 3, VN], fill=1), 3.5, 0.8)
    for ux in (0.74, 1.62, 2.72, 3.92, 4.35, 4.66): fl(lambda d: d.rectangle([X(ux) - 5, 0, X(ux) + 5, VN], fill=1), 3.5, 0.9); beads(ux, 2.6, 4, 9)
    arabesque(0.84, 1.5)
    cartouche(1.7, 2.0, -100, 100); cartouche(3.12, 3.45, -100, 100); cartouche(3.55, 3.85, -100, 100)
    # the main panel: a frame, the Tsar on horseback, and lettering above and below
    cartouche(2.05, 3.05, -62, 62, False)
    cxm = int((X(2.05) + X(3.05)) // 2)
    def horse(d):
        cy = c0 + 14
        d.ellipse([cxm - 34, cy - 4, cxm + 26, cy + 20], fill=1)
        d.polygon([(cxm + 16, cy - 2), (cxm + 40, cy - 24), (cxm + 50, cy - 18), (cxm + 34, cy + 10)], fill=1)
        d.polygon([(cxm + 46, cy - 26), (cxm + 62, cy - 14), (cxm + 54, cy - 10), (cxm + 42, cy - 18)], fill=1)
        for lx, ang in ((-28, -4), (-14, 3), (10, -2), (22, 5)): d.line([(cxm + lx, cy + 14), (cxm + lx + ang, cy + 34)], fill=1, width=6)
        d.line([(cxm - 34, cy + 4), (cxm - 48, cy + 24)], fill=1, width=5)
        d.polygon([(cxm - 10, cy - 4), (cxm + 4, cy - 4), (cxm + 2, cy - 32), (cxm - 8, cy - 32)], fill=1)
        d.ellipse([cxm - 10, cy - 44, cxm + 4, cy - 30], fill=1)
        d.polygon([(cxm - 11, cy - 42), (cxm - 6, cy - 52), (cxm - 1, cy - 45), (cxm + 4, cy - 52), (cxm + 5, cy - 42)], fill=1)
        d.line([(cxm - 2, cy - 28), (cxm + 22, cy - 38)], fill=1, width=3)
    fl(horse, 8, 0.9)
    glyphs(2.2, 2.9, -56, 9); glyphs(2.2, 2.9, 46, 9)
    # breech: wreath of leaves round the cap and a fine ring
    leaves(4.78, 4.78, 1, 4, 26, 9, 22); leaves(4.92, 4.92, 1, 4, 22, 8, 22, 11); beads(5.04, 2.6, 4, 9)
    # the cast brackets: rectangular loops standing out of both sides of the barrel (the near side shows here, in the middle of the face)
    for c in (0.98, 1.6, 3.5, 4.15):                                        # a hook stands out toward the viewer, so from the side it is only a short bar with its shadow
        xa, xb = X(c) - 22, X(c) + 22
        o = mask_of(lambda d: d.rounded_rectangle([xa, c0 - 4, xb, c0 + 4], 2, fill=1), W, VN)
        sh = mask_of(lambda d: d.rounded_rectangle([xa + 2, c0 + 2, xb + 2, c0 + 12], 3, fill=1), W, VN)
        F = F - blur(sh, 2.5) * 6 * (1 - blur(o, 1))
        F = F * (1 - blur(o, 0.9)) + blur(o, 0.9) * 20
    # wrap the flat ornament round the barrel: pixel (y, x) -> s = R * asin(dy / R)
    Rr = np.maximum(R, 1)
    sidx = Rr * np.arcsin(np.clip(dy / Rr, -1, 1)) + c0
    from scipy.ndimage import map_coordinates
    xi = np.broadcast_to(np.arange(W)[None, :], (Hh, W)).astype(np.float32)
    rel += map_coordinates(F, [np.clip(sidx, 0, VN - 1), xi], order=1, mode='nearest') * np.clip(np.cos(np.arcsin(np.clip(dy / Rr, -1, 1))) ** 0.6, 0, 1)
    rel *= (inside > 0.5)
    H = cyl + rel + lug
    alpha = np.maximum(inside, np.clip(lugm, 0, 1)); alpha = np.clip(alpha, 0, 1)
    # bronze gone green: verdigris in the hollows, bare bronze on the high edges, streaks along the barrel
    gy, gx = np.gradient(rel + lug)
    edge = np.clip(np.sqrt(gx * gx + gy * gy) * 0.9, 0, 1)
    n1 = noise(Hh, W, 5) * 0.6 + noise(Hh, W, 17) * 0.4; stre = noise(Hh, W, 3)
    stre = np.asarray(Image.fromarray(noise(Hh // 8, W, 2), 'F').resize((W, Hh), Image.BICUBIC))
    w = np.clip(0.80 + (n1 - 0.5) * 0.5 + (stre - 0.5) * 0.35 - edge * 0.55 - np.clip(rel, 0, 6) * 0.03, 0, 1)[..., None]
    bronze = np.array([128, 94, 54], np.float32); teal = np.array([66, 132, 112], np.float32); dark = np.array([40, 84, 76], np.float32)
    base = bronze * (1 - w) + (teal * (0.6 + 0.4 * n1[..., None]) + dark * (1 - n1[..., None]) * 0.35) * w
    img = lit(H, base, alpha, spec=0.18, amb=0.40)
    px = x0 + 0.72 * L
    return img, dict(w=W, h=Hh, px=float(px), py=float(cy), mx=float(x0), my=float(cy), bot=float(cy + 105))

# ---------------------------------------------------------------- carriage
def iron(H, alpha, tint=1.0, rust=0.0):
    n = noise(*H.shape, 4) * 0.5 + noise(*H.shape, 14) * 0.5
    base = np.array([92, 96, 104], np.float32)[None, None, :] * (0.85 + 0.3 * n[..., None]) * tint
    base = base * (1 - rust) + np.array([120, 80, 56], np.float32) * rust * n[..., None]
    return lit(H, base, alpha, spec=0.20, amb=0.40, k=1.2)

def carriage(far):
    W, Hh = 720, 400; X0, Y0 = 370, 100
    H = np.zeros((Hh, W), np.float32); A = np.zeros((Hh, W), np.float32); WM = np.zeros((Hh, W), np.float32)
    def add(m, h, rad=2.5, sub=False, plus=False):
        nonlocal H, A
        b = blur(m, rad)
        if sub: H -= b * h
        elif plus: H = H + b * h
        else: H = np.maximum(H, b * h)
    def solid(m): 
        nonlocal A
        A = np.maximum(A, np.clip(blur(m, 0.7) * 1.4, 0, 1))
    def wsolid(m):
        nonlocal WM
        solid(m); WM = np.maximum(WM, np.clip(blur(m, 0.7) * 1.4, 0, 1))
    def wheel(cx, cy, R, nsp, shift=0):
        rim = mask_of(lambda d: (d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=1), d.ellipse([cx - R + 15, cy - R + 15, cx + R - 15, cy + R - 15], fill=0)), W, Hh)
        tire = mask_of(lambda d: (d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=1), d.ellipse([cx - R + 7, cy - R + 7, cx + R - 7, cy + R - 7], fill=0)), W, Hh)
        wsolid(rim); add(rim, 30); add(tire, 8)
        for i in range(nsp):
            a = 2 * np.pi * i / nsp + 0.17
            cv = [(cx + np.cos(a + 0.2 * np.sin(np.pi * t)) * (20 + (R - 32) * t), cy + np.sin(a + 0.2 * np.sin(np.pi * t)) * (20 + (R - 32) * t)) for t in np.linspace(0, 1, 16)]
            sp = mask_of(lambda d: d.line(cv, fill=1, width=int(R * 0.09)), W, Hh)
            wsolid(sp); add(sp, 26, 2)
            # ornamental curl on every spoke
            cm = mask_of(lambda d: d.line([(cx + np.cos(a) * R * 0.42, cy + np.sin(a) * R * 0.42), (cx + np.cos(a + 0.35) * R * 0.62, cy + np.sin(a + 0.35) * R * 0.62), (cx + np.cos(a + 0.1) * R * 0.78, cy + np.sin(a + 0.1) * R * 0.78)], fill=1, width=3), W, Hh)
            add(cm, 5, 1)
        hub = mask_of(lambda d: d.ellipse([cx - R * 0.24, cy - R * 0.24, cx + R * 0.24, cy + R * 0.24], fill=1), W, Hh); wsolid(hub); add(hub, 40)
        for i in range(12):
            a = 2 * np.pi * i / 12; pm = mask_of(lambda d: d.ellipse([cx + np.cos(a) * R * 0.2 - R * 0.07, cy + np.sin(a) * R * 0.2 - R * 0.05, cx + np.cos(a) * R * 0.2 + R * 0.07, cy + np.sin(a) * R * 0.2 + R * 0.05], fill=1), W, Hh); add(pm, 46, 1.2)
        boss = mask_of(lambda d: d.ellipse([cx - R * 0.13, cy - R * 0.13, cx + R * 0.13, cy + R * 0.13], fill=1), W, Hh); add(boss, 50, 2)
        for i in range(8):
            a = 2 * np.pi * i / 8; bm = mask_of(lambda d: d.ellipse([cx + np.cos(a) * R * 0.19 - 3, cy + np.sin(a) * R * 0.19 - 3, cx + np.cos(a) * R * 0.19 + 3, cy + np.sin(a) * R * 0.19 + 3], fill=1), W, Hh); add(bm, 6, 1)
    if far:
        wheel(X0 + 60 + 6, Y0 + 160 - 5, 118, 10); wheel(X0 - 165 + 5, Y0 + 222 - 4, 58, 8)
        iron_img = iron(H, np.clip(A, 0, 1), tint=0.55); return iron_img, dict(w=W, h=Hh, px=float(X0), py=float(Y0), mx=float(X0 - 200), my=float(Y0), bot=float(Y0 + 279))
    # cheek: ornate cast-iron box with scalloped bottom and scroll border
    def cheek_poly(d):
        pts = [(X0 - 215, Y0 + 56), (X0 + 215, Y0 + 56), (X0 + 215, Y0 + 150)]
        for i in range(0, 9):                                              # scalloped underside
            xx = X0 + 215 - i * 48; pts.append((xx, Y0 + 205 + (10 if i % 2 else 0)))
        pts.append((X0 - 215, Y0 + 150)); d.polygon(pts, fill=1)
    ch = mask_of(cheek_poly, W, Hh); solid(ch); add(ch, 20)
    bord = mask_of(lambda d: d.rounded_rectangle([X0 - 195, Y0 + 72, X0 + 195, Y0 + 168], 14, outline=1, width=7), W, Hh); add(bord, 9, 1.4)
    # engraved ground: a field of interlaced scrolls (spiral curls with leaves) between the frame and the lion, as on the 1835 carriage
    FX1, FX2, FY1, FY2 = X0 - 190, X0 + 190, Y0 + 76, Y0 + 166
    fld = mask_of(lambda d: d.rounded_rectangle([FX1, FY1, FX2, FY2], 12, fill=1), W, Hh)
    G = np.zeros((Hh, W), np.float32)
    def spiral(cx, cy, r, sgn, turns=2.1, wid=4):
        pts = [(cx + np.cos(a * sgn) * r * (1 - a / (2 * np.pi * turns) * 0.9), cy + np.sin(a * sgn) * r * (1 - a / (2 * np.pi * turns) * 0.9)) for a in np.linspace(0, 2 * np.pi * turns, 50)]
        return mask_of(lambda d: d.line(pts, fill=1, width=wid), W, Hh)
    def leaf(cx, cy, ang, ln=14, wd=5):
        ca, sa = np.cos(ang), np.sin(ang)
        pts = [(cx, cy), (cx + ca * ln * 0.5 - sa * wd, cy + sa * ln * 0.5 + ca * wd), (cx + ca * ln, cy + sa * ln), (cx + ca * ln * 0.5 + sa * wd, cy + sa * ln * 0.5 - ca * wd)]
        return mask_of(lambda d: d.polygon(pts, fill=1), W, Hh)
    k = 0
    for gx in range(int(FX1 + 24), int(FX2 - 10), 46):
        for gy in range(int(FY1 + 22), int(FY2 - 8), 44):
            sg = 1 if (k + (gy // 44)) % 2 == 0 else -1
            G = np.maximum(G, blur(spiral(gx, gy, 17, sg), 0.8))
            G = np.maximum(G, blur(leaf(gx + 14 * sg, gy - 16, -0.7 * sg, 15, 5), 0.7)); G = np.maximum(G, blur(leaf(gx - 12 * sg, gy + 15, 2.4 * sg, 13, 4.5), 0.7))
            em = mask_of(lambda d: d.ellipse([gx - 3, gy - 3, gx + 3, gy + 3], fill=1), W, Hh); G = np.maximum(G, blur(em, 0.8))
        k += 1
    # stems joining the curls
    for gx in range(int(FX1 + 24), int(FX2 - 40), 46):
        for gy in range(int(FY1 + 22), int(FY2 - 8), 44):
            m = mask_of(lambda d: d.arc([gx + 4, gy - 14, gx + 50, gy + 14], 200, 340, fill=1, width=3), W, Hh); G = np.maximum(G, blur(m, 0.8))
    H = H + blur(G * fld, 0.5) * 8
    # twisted-rope inner frame and a bead row on the lip
    rp = mask_of(lambda d: [d.line([(xx, Y0 + 62), (xx + 6, Y0 + 70)], fill=1, width=3) for xx in range(int(X0 - 205), int(X0 + 205), 7)], W, Hh); add(rp, 6, 0.6, plus=True)
    bd = mask_of(lambda d: [d.ellipse([xx - 3, Y0 + 176 - 3, xx + 3, Y0 + 176 + 3], fill=1) for xx in range(int(X0 - 190), int(X0 + 190), 12)], W, Hh); add(bd, 7, 0.6, plus=True)
    # the lion's head juts out of the front end of the carriage, seen here in profile: mane behind, brow, nose, open mouth with teeth, beard locks
    FXe = X0 - 215; ly = Y0 + 112; H0, A0 = H, A; H = np.zeros_like(H); A = np.zeros_like(A)         # drawn on its own layer, then enlarged
    def blob(m, h, rad=2.5): add(m, h, rad)
    mane = mask_of(lambda d: d.ellipse([FXe - 20, ly - 58, FXe + 62, ly + 58], fill=1), W, Hh); solid(mane); blob(mane, 14, 4)
    for a in np.linspace(-1.9, 1.9, 13):                                                    # ringlets of the mane round the back of the head
        cx2, cy2 = FXe + 18 + np.cos(a + np.pi) * -1 * 0 + np.cos(a) * 44 - 22, ly + np.sin(a) * 50
        rl = mask_of(lambda d: d.ellipse([cx2 - 13, cy2 - 13, cx2 + 13, cy2 + 13], fill=1), W, Hh); solid(rl); blob(rl, 28, 1.8)
        rc = mask_of(lambda d: d.arc([cx2 - 7, cy2 - 7, cx2 + 7, cy2 + 7], 0, 300, fill=1, width=2), W, Hh); add(rc, 5, 0.6, plus=True)
    head = mask_of(lambda d: d.polygon([(FXe + 6, ly - 40), (FXe - 14, ly - 36), (FXe - 36, ly - 24), (FXe - 46, ly - 14), (FXe - 78, ly - 2), (FXe - 82, ly + 8), (FXe - 76, ly + 14), (FXe - 66, ly + 17),
                                         (FXe - 70, ly + 24), (FXe - 62, ly + 32), (FXe - 40, ly + 38), (FXe - 22, ly + 38), (FXe + 8, ly + 34)], fill=1), W, Hh)
    solid(head); blob(head, 44, 3.2)
    mouth = mask_of(lambda d: d.polygon([(FXe - 74, ly + 15), (FXe - 36, ly + 12), (FXe - 30, ly + 22), (FXe - 60, ly + 30)], fill=1), W, Hh); add(mouth, 14, 1.0, True)
    for tx, ty in ((-70, 15), (-62, 14), (-54, 13), (-46, 12)):
        tm = mask_of(lambda d: d.polygon([(FXe + tx - 3, ly + ty), (FXe + tx + 3, ly + ty), (FXe + tx, ly + ty + 10)], fill=1), W, Hh); add(tm, 52, 0.5)
    for tx, ty in ((-64, 28), (-54, 26), (-44, 24)):
        tm = mask_of(lambda d: d.polygon([(FXe + tx - 3, ly + ty), (FXe + tx + 3, ly + ty), (FXe + tx, ly + ty - 8)], fill=1), W, Hh); add(tm, 52, 0.5)
    tg = mask_of(lambda d: d.ellipse([FXe - 52, ly + 20, FXe - 30, ly + 30], fill=1), W, Hh); add(tg, 36, 0.8)
    br = mask_of(lambda d: d.polygon([(FXe - 12, ly - 22), (FXe - 40, ly - 18), (FXe - 46, ly - 10), (FXe - 20, ly - 12)], fill=1), W, Hh); add(br, 62, 1.0)           # heavy brow
    ey = mask_of(lambda d: d.ellipse([FXe - 34, ly - 12, FXe - 22, ly - 2], fill=1), W, Hh); add(ey, 14, 0.6, True)
    pu = mask_of(lambda d: d.ellipse([FXe - 30, ly - 10, FXe - 26, ly - 5], fill=1), W, Hh); add(pu, 60, 0.4)
    ns = mask_of(lambda d: d.ellipse([FXe - 86, ly - 6, FXe - 70, ly + 8], fill=1), W, Hh); add(ns, 62, 1.0)
    for i in range(3):                                                                         # wrinkles on the nose bridge, whisker pits
        wr = mask_of(lambda d: d.line([(FXe - 52 + i * 5, ly - 12 + i * 3), (FXe - 62 + i * 5, ly - 4 + i * 3)], fill=1, width=2), W, Hh); add(wr, 4, 0.5, True)
    for k2 in range(5):
        wk = mask_of(lambda d: d.ellipse([FXe - 56 + k2 * 6 - 1.5, ly + 6 - 1.5 - (k2 % 2) * 3, FXe - 56 + k2 * 6 + 1.5, ly + 6 + 1.5 - (k2 % 2) * 3], fill=1), W, Hh); add(wk, 5, 0.4, True)
    ear = mask_of(lambda d: d.ellipse([FXe - 6, ly - 52, FXe + 12, ly - 36], fill=1), W, Hh); solid(ear); add(ear, 50, 1.5)
    for i in range(6):                                                                         # beard locks under the chin
        bm = mask_of(lambda d: d.ellipse([FXe - 52 + i * 11 - 6, ly + 36 - 4 + (i % 2) * 4, FXe - 52 + i * 11 + 6, ly + 36 + 12 + (i % 2) * 4], fill=1), W, Hh); solid(bm); add(bm, 38, 1.4)
    from scipy.ndimage import affine_transform
    K = 1.4
    def grow(a, mul=1.0): return affine_transform(a, [1 / K, 1 / K], offset=[ly - ly / K, FXe - FXe / K], order=1, mode='constant') * mul
    H = np.maximum(H0, grow(H, 1.0)); A = np.maximum(A0, np.clip(grow(A), 0, 1))
    # rear foot / trail knob
    foot = mask_of(lambda d: d.polygon([(X0 + 200, Y0 + 150), (X0 + 245, Y0 + 205), (X0 + 245, Y0 + 279), (X0 + 190, Y0 + 279), (X0 + 190, Y0 + 205)], fill=1), W, Hh); solid(foot); add(foot, 14)
    # trunnion cradle lip on top of the cheek
    lip = mask_of(lambda d: d.rectangle([X0 - 215, Y0 + 50, X0 + 215, Y0 + 62], fill=1), W, Hh); solid(lip); add(lip, 26, 1.2)
    wheel(X0 + 60, Y0 + 160, 118, 10); wheel(X0 - 165, Y0 + 222, 58, 8)
    sh = blur(np.roll(np.roll(WM, 9, axis=0), 7, axis=1), 5) * (1 - WM) * 0.55          # the wheel's shadow on the cheek
    img = iron(H, np.clip(A, 0, 1), tint=1.0, rust=0.12)
    a = np.asarray(img).astype(np.float32); fac = (1 - sh)[..., None] * (1 + 0.22 * WM[..., None]) * (1 - 0.12 * (1 - WM[..., None]))
    a[..., :3] = np.clip(a[..., :3] * fac, 0, 255); img = Image.fromarray(a.astype(np.uint8), 'RGBA')
    return img, dict(w=W, h=Hh, px=float(X0), py=float(Y0), mx=float(X0 - 200), my=float(Y0), bot=float(Y0 + 279))

if __name__ == '__main__':
    parts = {'tsar': barrel(), 'tsar_c': carriage(False), 'tsar_b': carriage(True)}
    idx = json.load(open(os.path.join(OUT, 'index.json')))
    for k, (img, meta) in parts.items():
        f = f'CANNON_ART_{k}.png'; img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART'][k] = meta
        print(k, img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
