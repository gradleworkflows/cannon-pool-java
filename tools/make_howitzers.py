"""the Dahlgren boat howitzers on the Naval Field Carriage: a bronze barrel (girth solved from the real weight, bronze 8,800 kg/m3, bore depth = length - 1.5 calibres),
trunnion at mid length, two big spoked wheels (the near one drawn over the barrel), a bent iron trail with a small trail wheel and a handspike, a tie rod,
and, on the heavier guns, an elevating screw standing on the trail under the breech (drawn behind the barrel)."""
import numpy as np, math, sys, os, json
from PIL import Image, ImageDraw, ImageOps
from scipy.ndimage import gaussian_filter
sys.path.insert(0, os.path.dirname(__file__))
from relief import blur, lit, Sculpt
import make_paixhans as P
import make_dahlgren as D

HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art'); HAND = os.path.join(HERE, 'hand')
PPM = 496.0                                       # sprite px per metre, the same for every howitzer
K = 2.2                                           # carriage view px -> sprite px at wr = 1
BRONZE_D = np.array([70, 46, 14], np.float32); BRONZE_M = np.array([150, 108, 30], np.float32); BRONZE_L = np.array([226, 182, 76], np.float32); VERD = np.array([74, 112, 84], np.float32)
WOOD = np.array([128, 96, 66], np.float32); IRON = np.array([30, 32, 38], np.float32)
# key: length m, mass kg, bore m, wheel factor, trail factor, screw?
HOW = {
    'dahlgren_h12':  dict(L=1.613, M=340, d=0.1173, wr=1.00, tr=1.00, screw=True),                     # 12-pdr heavy smoothbore, 750 lb, 63.5 in
    'dahlgren_h12l': dict(L=1.314, M=195, d=0.1173, wr=0.82, tr=1.0, screw=False),                    # 12-pdr light, 430 lb, 51.75 in
    'dahlgren_h12s': dict(L=0.826, M=136, d=0.1173, wr=0.50, tr=1.25, screw=False),                    # 12-pdr small, 300 lb, 32.5 in
    'dahlgren_h24':  dict(L=1.702, M=590, d=0.1478, wr=1.05, tr=1.0, screw=True),                     # 24-pdr, 1,300 lb, 67 in
    'dahlgren_h12r': dict(L=1.613, M=399, d=0.0864, wr=1.00, tr=1.00, screw=True, rifle=True),         # 12-pdr rifled, 880 lb, 63.5 in
}
# barrel profile r/R against u (0 = the end of the cascabel, 1 = the muzzle face)
PROF = [(0.0, 0.0), (0.008, 0.16), (0.022, 0.23), (0.038, 0.24), (0.05, 0.19), (0.062, 0.17), (0.075, 0.30), (0.09, 0.52), (0.105, 0.70), (0.12, 0.84), (0.14, 0.94), (0.16, 0.985), (0.19, 1.0),
        (0.205, 0.99), (0.24, 0.975), (0.5, 0.86), (0.78, 0.70), (0.88, 0.64), (0.905, 0.66), (0.915, 0.80), (0.975, 0.82), (0.99, 0.74), (1.0, 0.70)]

def prof(n):
    us = np.array([p[0] for p in PROF]); rs = np.array([p[1] for p in PROF]); u = (np.arange(n) + 0.5) / n
    s = np.interp(u, us, rs)
    return s

def solve(h):
    Lpx = int(round(h['L'] * PPM)); s = prof(Lpx); dx = h['L'] / Lpx; lo, hi = 0.02, 1.0
    for _ in range(60):
        Rm = (lo + hi) / 2; V = (math.pi * (Rm * s) ** 2).sum() * dx; bore = math.pi * (h['d'] / 2) ** 2 * max(0, h['L'] - 1.5 * h['d'])
        m = 8800 * (V - bore); lo, hi = (Rm, hi) if m < h['M'] else (lo, Rm)
    return Rm, s, Lpx

def make_barrel(k):
    h = HOW[k]; Rm, s, Lpx = solve(h); rpx = Rm * PPM; x0 = 24; W = x0 + Lpx + 24; Hh = 2 * (int(math.ceil(rpx)) + 26); CY = Hh / 2.0
    sil = np.zeros((Hh, W), bool)
    for i in range(Lpx):
        r = rpx * s[i]
        if r > 0.4: sil[int(round(CY - r)):int(round(CY + r)), x0 + i] = True
    if h.get('rifle'):
        for u, w_, hh in ((0.32, 7, 0.12), (0.965, 5, 0.09)):                                          # the rifle sights
            xi = int(x0 + u * Lpx); top = int(round(CY - rpx * s[int(u * Lpx)])); sil[top - int(hh * rpx):top + 2, xi:xi + w_] = True
    gr = Image.new('L', (W, Hh), 0); d = ImageDraw.Draw(gr)
    for u in (0.195, 0.215, 0.905, 0.915, 0.975):                                                  # base ring, reinforce, astragals and the muzzle swell
        x = x0 + u * Lpx; r = rpx * s[min(Lpx - 1, int(u * Lpx))]; d.line([(x, CY - r), (x, CY + r)], fill=255, width=2)
    gr = np.where(sil, np.array(gr), 0); lp = np.zeros((Hh, W), bool)
    def save(a, name):
        o = np.zeros((Hh, W, 4), np.uint8); o[..., 3] = (a.astype(np.uint8) * 255) if a.dtype == bool else a; Image.fromarray(o).save(os.path.join(HAND, name + '.png'))
    save(sil, k + '_sil'); save(gr, k + '_groove'); save(lp, k + '_loop')
    print(k, 'breech D %.3f m' % (2 * Rm), 'R px %.1f' % rpx, 'Lpx', Lpx, 'tl %.1f' % (14 * h['L']))
    img, meta = bronze_barrel(k, Lpx)
    return img, meta, rpx, s, x0, Lpx, CY

def bronze_barrel(k, Lpx):
    """cast bronze: smooth cylinder shading with a bright sheen along the top, mouldings that stand out, a darker golden-brown body and green patina gathering in the grooves and underneath"""
    rng = np.random.default_rng(1851); sil = np.asarray(Image.open(os.path.join(HAND, k + '_sil.png')).convert('RGBA'))[..., 3] > 0
    groove = np.asarray(Image.open(os.path.join(HAND, k + '_groove.png')).convert('RGBA'))[..., 3].astype(np.float32) / 255
    Hh, W = sil.shape; CY = Hh / 2.0; dy = np.arange(Hh)[:, None] + 0.5 - CY; r = gaussian_filter(sil.sum(0) / 2.0, 4.0); R = np.maximum(r[None, :], 0.5)
    ring = gaussian_filter(groove, 1.6); H = np.sqrt(np.clip(R * R - dy * dy, 0, None)) + ring * 9.0 - blur(groove, 0.8) * 1.5
    def nz(sy, sx):
        n = rng.random((Hh // sy + 2, W // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((W, Hh), Image.BICUBIC))
    H = H + (nz(2, 2) - 0.5) * 0.35 + (nz(9, 12) - 0.5) * 1.0; H = np.where(sil, H, 0).astype(np.float32); alpha = np.clip(blur(sil.astype(np.float32), 0.7) * 1.3, 0, 1)
    t = np.clip(0.5 + (nz(28, 36) - 0.5) * 0.55 + (nz(3, 3) - 0.5) * 0.12, 0, 1)[..., None]
    base = np.where(t < 0.5, BRONZE_D + (BRONZE_M - BRONZE_D) * t * 2, BRONZE_M + (BRONZE_L - BRONZE_M) * (t - 0.5) * 2)
    under = np.clip((dy / R - 0.35) * 1.6, 0, 1); pat = np.clip((nz(6, 8) - 0.55) * 3.0, 0, 1) * (0.25 + 0.75 * under) * 0.7 + np.clip(blur(groove, 2.2) * 1.6, 0, 1) * 0.55
    base = base * (1 - pat[..., None]) + VERD * pat[..., None]
    img = lit(H, base.astype(np.float32), alpha, spec=0.45, amb=0.40, k=0.9, ao=0.8, shadow=0.0)
    cols = np.nonzero(sil.any(0))[0]; mx = float(cols[-1] + 1)
    return img, dict(w=W, h=Hh, mx=mx, my=CY, px=mx - Lpx / 2.0, py=CY, bot=CY + 100, x0=int(cols[0]))

def render(S, base, seed=5, spec=0.12, k=1.0, ao=0.6, var=0.3, metal=False, hstreak=False):
    """metal=True: iron that looks like iron: fine grain, brushed streaks along the part, scratches, rust bloom in patches and bare worn edges"""
    rng = np.random.default_rng(seed); h, w = S.H.shape
    def nz(sy, sx):
        n = rng.random((h // sy + 2, w // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((w, h), Image.BICUBIC))
    t = nz(40, 60) * 0.5 + nz(12, 16) * 0.3 + nz(3, 3) * 0.2
    A = np.clip(S.A, 0, 1); Hh = S.H
    if metal == 'copper':
        grain = nz(2, 2) - 0.5; blot = nz(30, 40) - 0.5; edge = np.clip(A - gaussian_filter(A, 2.4), 0, 1) * 2.0
        Hh = Hh + grain * 0.08 + blot * 0.8
        b = np.array(base, np.float32)[None, None, :] * (1 + blot[..., None] * 0.45 + grain[..., None] * 0.03)
        pat = np.clip((nz(7, 9) - 0.72) * 4.0, 0, 1) * np.clip(0.3 + edge, 0, 1) * 0.55; b = b * (1 - pat[..., None]) + np.array([78, 128, 108], np.float32) * pat[..., None]
        b = b + (np.array([245, 190, 150], np.float32) - b) * np.clip(edge, 0, 1)[..., None] * 0.25
        return lit(Hh.astype(np.float32), np.clip(b, 0, 255).astype(np.float32), A, spec=0.5, amb=0.38, k=k, ao=ao)
    if metal:
        grain = nz(2, 2) - 0.5; streak = (nz(3, 40) if hstreak else nz(40, 3)) - 0.5                                   # streaks: long across, short down, so they run along the part
        sc = np.zeros((h, w), np.float32)
        for _ in range(26):
            x0, y0 = rng.integers(0, w), rng.integers(0, h); ln = rng.integers(10, 60); a = rng.normal(0.0, 0.25); x1, y1 = int(x0 + ln * math.cos(a)), int(y0 + ln * math.sin(a))
            n = max(abs(x1 - x0), abs(y1 - y0), 1); xs = np.clip(np.linspace(x0, x1, n).astype(int), 0, w - 1); ys = np.clip(np.linspace(y0, y1, n).astype(int), 0, h - 1); sc[ys, xs] = rng.random()
        sc = gaussian_filter(sc, 0.6) * 3.5
        Hh = Hh + grain * 0.10 + streak * 0.30 - sc * 0.5
        edge = np.clip(A - gaussian_filter(A, 2.6), 0, 1) * 2.2                                 # paint worn off the corners: bare metal
        rust = np.clip((nz(12, 16) * 0.6 + nz(4, 4) * 0.4 - 0.70) * 3.0, 0, 1) * np.clip(0.25 + edge * 2, 0, 1)
        b = (np.array(base, np.float32)[None, None, :] * (1 - var / 2 + var * t[..., None]) * (1 + (streak[..., None]) * 0.08 + grain[..., None] * 0.02)).astype(np.float32)
        b = b * (1 - rust[..., None] * 0.7) + np.array([112, 66, 38], np.float32) * rust[..., None] * 0.7
        b = b + (np.array([140, 140, 148], np.float32) - b) * np.clip(edge, 0, 1)[..., None] * 0.22 + sc[..., None] * 8
        return lit(Hh.astype(np.float32), np.clip(b, 0, 255).astype(np.float32), A, spec=spec * 1.4, amb=0.40, k=k, ao=ao)
    b = (np.array(base, np.float32)[None, None, :] * (1 - var / 2 + var * t[..., None])).astype(np.float32)
    return lit(S.H, b, A, spec=spec, amb=0.44, k=k, ao=ao)

def bez(p0, p1, p2, p3, n=80):
    t = np.linspace(0, 1, n)[:, None]; p0, p1, p2, p3 = map(np.array, (p0, p1, p2, p3))
    return (1 - t) ** 3 * p0 + 3 * (1 - t) ** 2 * t * p1 + 3 * (1 - t) * t ** 2 * p2 + t ** 3 * p3

def carriage(k, rpx, s_, x0, Lpx, CY):
    h = HOW[k]; wr, tr = h['wr'], h['tr']; s = K * wr; dy = max(0.0, rpx / s + 34 - 68); ground = int(round((217 + dy) * s))      # dy: how much higher the trunnion sits above the axle than in the plate, so a thick barrel clears the trail
    xend = (535 + 355 * (tr - 1)) * s
    PX = int(math.ceil(xend)) + 40; PY = 300; CW = PX + int(max(Lpx / 2, 150 * s)) + 60; CH = PY + ground + 30
    T = lambda vx, vy: (PX + vx * s, PY + (vy + dy) * s)
    E = lambda vx: (PX - vx * s * tr)                                                                      # a trail x, vx > 0 behind the trunnion
    # ---- the carriage is traced by hand in tools/pe.py from the plate (tools/hand/howitzer_*.png, in photo pixels; hub at (515,160)); each part is placed with an affine map
    from scipy.ndimage import distance_transform_edt
    SH = 0.04; hand = {n: Image.open(os.path.join(HAND, f'howitzer_{n}.png')).convert('RGBA').split()[3] for n in ('plate', 'rod', 'link', 'twheel', 'ttyre', 'rope', 'eyes', 'tyre', 'wood', 'cap')}
    def place(n, kx=1.0, off=0.0, sh=0.0, hgt=10.0, rmax=6.0):
        q = 1.0 / (s * kx); r = off - PX * q
        m = hand[n].transform((CW, CH), Image.AFFINE, (q, 0, 515 + r, -sh * q, 1.0 / s, 160 - 68 - dy - PY / s - sh * r), Image.BILINEAR); m = gaussian_filter(np.asarray(m, np.float32) / 255, 0.45 * s); m = np.clip((m - 0.5) * 3 + 0.5, 0, 1)
        dt = distance_transform_edt(m > 0.5); S_ = Sculpt(CW, CH); S_.A = np.clip(m * 1.4 - 0.2, 0, 1); S_.H = (hgt * np.sqrt(np.clip(dt / (rmax * s / K), 0, 1))).astype(np.float32); return S_, m
    en = dict(kx=1.0, off=355 * (tr - 1), sh=SH)                                                          # the end of the trail (link, trail wheel) keeps its size and moves with the plate's end
    fwd = lambda px_, py_: (PX + (px_ - 515 + 355 * (tr - 1)) * s, PY + (68 + dy + (py_ - 160) + SH * (px_ - 515 + 355 * (tr - 1))) * s)
    Sp, mp = place('plate', kx=tr, sh=SH, hgt=14, rmax=9); Sr, _ = place('rod', kx=tr, sh=SH, hgt=6, rmax=3); Sl, _ = place('link', hgt=11, rmax=6, **en); St, _ = place('twheel', hgt=10, rmax=8, **en); Stt, _ = place('ttyre', hgt=9, rmax=3, **en); Srp, _ = place('rope', hgt=7, rmax=2, **en); Sey, _ = place('eyes', hgt=9, rmax=2, **en)
    ccx, ccy = fwd(76, 284); yy_, xx_ = np.mgrid[0:CH, 0:CW]; rr = np.hypot(xx_ - ccx, yy_ - ccy); th_ = np.arctan2(yy_ - ccy, xx_ - ccx); mk = Srp.A > 0.5; rc = float(rr[mk].mean())
    per = 6.5 * s / K; rope_rng = np.random.default_rng(3); fib = gaussian_filter(rope_rng.random((CH, CW)).astype(np.float32), 0.8)
    Srp.H = (Srp.H * 0.5 + 3.2 * np.sin(2 * math.pi * (th_ * rc / per + (rr - rc) / (per * 0.9))) + 1.2 * fib).astype(np.float32) * mk
    Sy, _ = place('tyre', hgt=9, rmax=4); Sw, _ = place('wood', hgt=9, rmax=5); Sc, _ = place('cap', hgt=15, rmax=8)
    cols = np.nonzero((mp > 0.5).any(0))[0]; tops_ = np.array([np.nonzero(mp[:, x] > 0.5)[0][0] for x in cols], np.float32); tx = cols.astype(np.float32); ty = tops_
    trail_top = lambda x: float(np.interp(x, tx, ty))
    I = Sculpt(CW, CH)                                                                                      # iron: the trunnion bracket and cap
    bx, by = PX, PY; hx, hy = T(0, 68)
    I.shape(lambda d: d.rectangle([bx - 13 * s, by, bx + 13 * s, hy], fill=1), 14, 2.0, solid=True)
    I.shape(lambda d: d.ellipse([bx - 19 * s, by - 19 * s, bx + 19 * s, by + 19 * s], fill=1), 18, 2.5, solid=True)
    I.shape(lambda d: d.ellipse([bx - 11 * s, by - 11 * s, bx + 11 * s, by + 11 * s], fill=1), 7, 1.2, 'cut'); D.paint_rivet(I, bx, by, 6.0, 9)
    for a in range(4):
        ang = a * math.pi / 2 + 0.6; D.paint_rivet(I, bx + 15 * s * math.cos(ang), by + 15 * s * math.sin(ang), 3.2, 7)
    for (qx, qy) in ((146, 297), (165, 298)): D.paint_rivet(Sl, *fwd(qx, qy), 5.0, 9)
    LIGHT = np.array([96, 100, 110], np.float32); COPPER = np.array([182, 100, 62], np.float32); BRZ = np.array([176, 108, 52], np.float32)
    layers = [render(Sp, np.array([66, 70, 80], np.float32), 3, 0.18, 1.1, 0.7, 0.25, metal=True), render(Sr, LIGHT * 1.1, 4, 0.2, 1.1, 0.5, 0.2, metal=True), render(St, COPPER, 9, 0.3, 1.1, 0.7, 0.25, metal='copper'), render(Stt, COPPER * 0.82, 12, 0.35, 1.2, 0.7, 0.2, metal='copper'), render(Sl, np.array([78, 82, 92], np.float32), 5, 0.2, 1.1, 0.6, 0.2, metal=True), render(Srp, np.array([176, 146, 94], np.float32), 13, 0.04, 1.2, 0.9, 0.5), render(Sey, IRON * 1.3, 14, 0.2, 1.1, 0.6, 0.2, metal=True),
              render(Sy, COPPER * 0.82, 8, 0.35, 1.2, 0.7, 0.2, metal='copper'), render(Sw, COPPER, 7, 0.3, 1.1, 0.7, 0.25, metal='copper'), render(I, IRON, 6, 0.16, 1.1, 0.7, 0.25, metal=True), render(Sc, IRON * 1.4, 10, 0.25, 1.1, 0.6, 0.2, metal=True)]
    img = layers[0]
    for l_ in layers[1:]: img = Image.alpha_composite(img, l_)
    # the elevating screw, standing on the trail under the breech (behind the barrel)
    scr = None
    if h['screw']:
        X0 = -0.40 * Lpx; ycol = int(round(PX + X0 - PX)) ; yfoot = trail_top(PX + X0) - PY; col = int(0.10 * Lpx); ytop = (rpx * s_[int(0.10 * Lpx)]) * 0.8
        S = Sculpt(CW, CH); Tt = lambda x, y: (PX + x, PY + y); w = max(12, int(0.22 * rpx))
        S.shape(lambda d: d.polygon([Tt(X0 - 40, yfoot + 4), Tt(X0 + 40, yfoot + 4), Tt(X0 + 40, yfoot - 10), Tt(X0 + 30, yfoot - 18), Tt(X0 - 30, yfoot - 18), Tt(X0 - 40, yfoot - 10)], fill=1), 16, 1.6, solid=True)
        S.shape(lambda d: d.rectangle([*Tt(X0 - 1.5 * w, yfoot - 62), *Tt(X0 + 1.5 * w, yfoot - 18)], fill=1), 18, 1.4, solid=True)
        for yy in (yfoot - 52, yfoot - 36, yfoot - 24): D.paint_rivet(S, *Tt(X0 - 8, yy), 3.0, 6); D.paint_rivet(S, *Tt(X0 + 8, yy), 3.0, 6)
        S.shape(lambda d: d.rectangle([*Tt(X0 - w, ytop), *Tt(X0 + w, yfoot - 60)], fill=1), 30, 1.0, solid=True)
        for yy in np.arange(ytop + 6, yfoot - 62, 7.0): S.shape(lambda d: d.line([Tt(X0 - w, yy), Tt(X0 + w, yy + 3)], fill=1, width=3), 5, 0.9, 'cut')
        S.shape(lambda d: d.rectangle([*Tt(X0 - 2 * w, ytop - 12), *Tt(X0 + 2 * w, ytop + 4)], fill=1), 14, 1.2, solid=True)
        scr = render(S, np.array([70, 72, 78], np.float32), 11, 0.14, 1.1, 0.7, 0.4, metal=True)
    return img, scr, dict(CW=CW, CH=CH, PX=PX, PY=PY, ground=ground, trail_top=trail_top, tx=tx, ty=ty)

def flip(im, m, W_):
    m = dict(m); m['px'] = W_ - 1 - m['px']; m['mx'] = W_ - 1 - m['mx']; return ImageOps.mirror(im), m

def build(k):
    h = HOW[k]; img, meta, rpx, s_, x0, Lpx, CY = make_barrel(k); car, scr, c = carriage(k, rpx, s_, x0, Lpx, CY)
    CW, CH, PX, PY = c['CW'], c['CH'], c['PX'], c['PY']; W, Hh = img.size
    idx = json.load(open(os.path.join(OUT, 'index.json'))); big = Image.new('RGBA', (CW, CH)); big.paste(img, (int(round(PX - meta['px'])), int(round(PY - meta['py']))), img)
    fm = dict(meta); fm.pop('x0', None); f, fm = flip(img, fm, W); fn = f'CANNON_ART_{k}.png'; f.save(os.path.join(OUT, fn), optimize=True); fm['file'] = fn; idx['CANNON_ART'][k] = fm
    cm = dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX + Lpx / 2.0), my=float(PY), bot=float(PY + c['ground']))
    im2, m2 = flip(car, cm, CW); fn = f'CANNON_ART_{k}_k.png'; im2.save(os.path.join(OUT, fn), optimize=True); m2['file'] = fn; idx['CANNON_ART'][k + '_k'] = m2
    if scr is not None:
        im3, m3 = flip(scr, cm, CW); fn = f'CANNON_ART_{k}_s.png'; im3.save(os.path.join(OUT, fn), optimize=True); m3['file'] = fn; idx['CANNON_ART'][k + '_s'] = m3
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    sheet = Image.new('RGBA', (CW, CH), (125, 155, 175, 255))
    if scr is not None: sheet.alpha_composite(scr)
    sheet.alpha_composite(big); sheet.alpha_composite(car)
    sheet.convert('RGB').resize((CW // 3, CH // 3), Image.LANCZOS).quantize(64).save(f'/tmp/{k}_sheet.png', optimize=True)
    # geometric elevation limits: rotate the barrel about the trunnion (muzzle up by th) and keep it off the trail
    a = np.asarray(img)[..., 3] > 128; ys, xs = np.nonzero(a); bx = xs - meta['px']; by = ys - meta['py']; tx, ty = c['tx'] - PX, c['ty'] - PY
    ok = []
    for th in range(-20, 41):
        t = math.radians(th); X = bx * math.cos(t) + by * math.sin(t); Y = by * math.cos(t) - bx * math.sin(t)
        under = np.interp(X, tx[np.argsort(tx)], ty[np.argsort(tx)]); hit = ((Y > under - 1) & (X > tx.min()) & (X < 0)).any() or (Y.max() > c['ground'] - 2)
        ok.append((th, not hit))
    good = [t for t, o in ok if o]; print(k, 'sprite', CW, CH, 'ppx', Lpx / 2, 'ground', c['ground'], 'limits', min(good), max(good), 'tl %.1f ph %.1f' % (14 * h['L'], c['ground'] * 14 * h['L'] / (Lpx / 2.0)))

if __name__ == '__main__':
    for k in ([a for a in sys.argv[1:] if a in HOW] or list(HOW)): build(k)
