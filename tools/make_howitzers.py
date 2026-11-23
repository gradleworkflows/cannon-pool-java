"""the Dahlgren boat howitzers on the Naval Field Carriage: a bronze barrel (girth solved from the real weight, bronze 8,800 kg/m3, bore depth = length - 1.5 calibres),
trunnion at mid length, two big spoked wheels (the near one drawn over the barrel), a bent iron trail with a small trail wheel and a handspike, a tie rod,
and, on the heavier guns, an elevating screw standing on the trail under the breech (drawn behind the barrel)."""
import numpy as np, math, sys, os, json
from PIL import Image, ImageDraw, ImageOps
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
PROF = [(0.0, 0.0), (0.006, 0.17), (0.02, 0.27), (0.04, 0.29), (0.055, 0.22), (0.065, 0.15), (0.078, 0.16), (0.085, 0.62), (0.10, 0.90), (0.16, 1.0), (0.24, 0.985),
        (0.5, 0.86), (0.78, 0.70), (0.88, 0.64), (0.905, 0.66), (0.915, 0.80), (0.975, 0.82), (0.99, 0.74), (1.0, 0.70)]

def prof(n):
    us = np.array([p[0] for p in PROF]); rs = np.array([p[1] for p in PROF]); u = (np.arange(n) + 0.5) / n
    s = np.interp(u, us, rs)
    ball = u < 0.05; s[ball] = np.minimum(s[ball], 0.29 * np.sqrt(np.clip(1 - ((u[ball] - 0.022) / 0.024) ** 2, 0, 1)) + 0.0)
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
    for u in (0.085, 0.10, 0.185, 0.905, 0.915, 0.975):                                                  # base ring, reinforce, astragals and the muzzle swell
        x = x0 + u * Lpx; r = rpx * s[min(Lpx - 1, int(u * Lpx))]; d.line([(x, CY - r), (x, CY + r)], fill=255, width=2)
    gr = np.where(sil, np.array(gr), 0); lp = np.zeros((Hh, W), bool)
    def save(a, name):
        o = np.zeros((Hh, W, 4), np.uint8); o[..., 3] = (a.astype(np.uint8) * 255) if a.dtype == bool else a; Image.fromarray(o).save(os.path.join(HAND, name + '.png'))
    save(sil, k + '_sil'); save(gr, k + '_groove'); save(lp, k + '_loop')
    print(k, 'breech D %.3f m' % (2 * Rm), 'R px %.1f' % rpx, 'Lpx', Lpx, 'tl %.1f' % (14 * h['L']))
    P.IRON_D, P.IRON_M, P.IRON_L, P.RUSTC = BRONZE_D, BRONZE_M, BRONZE_L, VERD
    img, meta = P.barrel_hand({'up': (Lpx / 2.0) / P.PPM}, k)
    return img, meta, rpx, s, x0, Lpx, CY

def render(S, base, seed=5, spec=0.12, k=1.0, ao=0.6, var=0.3):
    rng = np.random.default_rng(seed); h, w = S.H.shape
    def nz(sy, sx):
        n = rng.random((h // sy + 2, w // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((w, h), Image.BICUBIC))
    t = nz(40, 60) * 0.5 + nz(12, 16) * 0.3 + nz(3, 3) * 0.2
    b = (np.array(base, np.float32)[None, None, :] * (1 - var / 2 + var * t[..., None])).astype(np.float32)
    return lit(S.H, b, np.clip(S.A, 0, 1), spec=spec, amb=0.44, k=k, ao=ao)

def bez(p0, p1, p2, p3, n=80):
    t = np.linspace(0, 1, n)[:, None]; p0, p1, p2, p3 = map(np.array, (p0, p1, p2, p3))
    return (1 - t) ** 3 * p0 + 3 * (1 - t) ** 2 * t * p1 + 3 * (1 - t) * t ** 2 * p2 + t ** 3 * p3

def carriage(k, rpx, s_, x0, Lpx, CY):
    h = HOW[k]; wr, tr = h['wr'], h['tr']; s = K * wr; dy = max(0.0, rpx / s + 34 - 68); ground = int(round((210 + dy) * s))      # dy: how much higher the trunnion sits above the axle than in the plate, so a thick barrel clears the trail
    xend = (420 * tr + 95) * s
    PX = int(math.ceil(xend + 150 * s)) + 40; PY = 300; CW = PX + int(max(Lpx / 2, 150 * s)) + 60; CH = PY + ground + 30
    T = lambda vx, vy: (PX + vx * s, PY + (vy + dy) * s)
    E = lambda vx: (PX - vx * s * tr)                                                                      # a trail x, vx > 0 behind the trunnion
    # the trail: a bent S from under the axle to the trail wheel
    from scipy.interpolate import PchipInterpolator
    xc = 420 * tr - 65; kx = xc / 355.0                                                                   # where the curved plate ends (the flat bar to the trail wheel follows)
    px_ = np.array([0, -115, -195, -255, -310, -355]) * kx; py_ = np.array([68, 80, 92, 125, 158, 172.0]); xs_ = np.linspace(0, -xc, 90)[::-1]
    cl = np.stack([xs_[::-1] * 0 - xs_[::-1], PchipInterpolator(px_[::-1], py_[::-1])(-xs_[::-1])], 1) if False else np.stack([-np.linspace(0, xc, 90), PchipInterpolator(-px_, py_)(np.linspace(0, xc, 90))], 1)
    tw = np.interp(-cl[:, 0], -px_, [30, 32, 35, 33, 26, 16])
    nrm = np.gradient(cl, axis=0); nrm = np.stack([-nrm[:, 1], nrm[:, 0]], 1); nrm /= np.linalg.norm(nrm, axis=1, keepdims=True)
    top = cl - nrm * (tw[:, None] / 2) * np.sign(nrm[:, 1:2] + 1e-9) * 0 - np.array([0, 1]) * 0; up = cl + nrm * tw[:, None] / 2; dn = cl - nrm * tw[:, None] / 2
    topc = np.where((up[:, 1] < dn[:, 1])[:, None], up, dn); botc = np.where((up[:, 1] < dn[:, 1])[:, None], dn, up)
    P2 = lambda a: [T(x, y) for x, y in a]
    tx = np.array([T(x, y)[0] for x, y in topc]); ty = np.array([T(x, y)[1] for x, y in topc])
    order = np.argsort(tx); trail_top = lambda x: float(np.interp(x, tx[order], ty[order]))
    # ---- iron: trail, tie rod, trunnion bracket, tyres
    I = Sculpt(CW, CH)
    I.shape(lambda d: d.polygon(P2(topc) + P2(botc[::-1]), fill=1), 12, 2.2, solid=True)
    I.shape(lambda d: d.line(P2(topc[3:-3]), fill=1, width=3), 4, 1.0, 'plus'); I.shape(lambda d: d.line(P2(botc[3:-3]), fill=1, width=3), -3, 1.0, 'plus')
    for i in range(6, len(cl) - 6, 7): D.paint_rivet(I, *T(*cl[i]), 3.0, 6)
    I.shape(lambda d: d.line([T(0, 68), T(-xc, 172)], fill=1, width=max(3, int(4.5 * s))), 6, 1.2, solid=True)      # the tie rod
    bx, by = PX, PY; hx, hy = T(0, 68)
    I.shape(lambda d: d.rectangle([bx - 13 * s, by, bx + 13 * s, hy], fill=1), 14, 2.0, solid=True)                          # the trunnion bracket rising from the hub
    I.shape(lambda d: d.ellipse([bx - 19 * s, by - 19 * s, bx + 19 * s, by + 19 * s], fill=1), 18, 2.5, solid=True)         # the trunnion cap
    I.shape(lambda d: d.ellipse([bx - 11 * s, by - 11 * s, bx + 11 * s, by + 11 * s], fill=1), 7, 1.2, 'cut'); D.paint_rivet(I, bx, by, 6.0, 9)
    for a in range(4):
        ang = a * math.pi / 2 + 0.6; D.paint_rivet(I, bx + 15 * s * math.cos(ang), by + 15 * s * math.sin(ang), 3.2, 7)
    # the near wheel: iron tyre, wooden felloe, 14 wooden spokes, iron nave
    R = 142 * s; C = (hx, hy); I.shape(lambda d: (d.ellipse([C[0] - R, C[1] - R, C[0] + R, C[1] + R], fill=1), d.ellipse([C[0] - R + 6 * s, C[1] - R + 6 * s, C[0] + R - 6 * s, C[1] + R - 6 * s], fill=0)), 9, 2.0, solid=True)
    Wd = Sculpt(CW, CH)
    Wd.shape(lambda d: (d.ellipse([C[0] - R + 5 * s, C[1] - R + 5 * s, C[0] + R - 5 * s, C[1] + R - 5 * s], fill=1), d.ellipse([C[0] - R + 19 * s, C[1] - R + 19 * s, C[0] + R - 19 * s, C[1] + R - 19 * s], fill=0)), 7, 2.0, solid=True)
    for i in range(14):
        a = i * 2 * math.pi / 14 + 0.12; p0 = (C[0] + 14 * s * math.cos(a), C[1] + 14 * s * math.sin(a)); p1 = (C[0] + (R - 18 * s) * math.cos(a), C[1] + (R - 18 * s) * math.sin(a))
        Wd.shape(lambda d: d.line([p0, p1], fill=1, width=max(5, int(5.5 * s))), 9, 1.6, solid=True)
    Wd.shape(lambda d: d.ellipse([C[0] - 20 * s, C[1] - 20 * s, C[0] + 20 * s, C[1] + 20 * s], fill=1), 12, 2.0, solid=True)
    I.shape(lambda d: d.ellipse([C[0] - 17 * s, C[1] - 17 * s, C[0] + 17 * s, C[1] + 17 * s], fill=1), 20, 2.5, solid=True)       # the nave with its iron cap
    I.shape(lambda d: d.ellipse([C[0] - 9 * s, C[1] - 9 * s, C[0] + 9 * s, C[1] + 9 * s], fill=1), 8, 1.5, 'plus')
    for a in range(6):
        ang = a * math.pi / 3; D.paint_rivet(I, C[0] + 13 * s * math.cos(ang), C[1] + 13 * s * math.sin(ang), 2.4, 5)
    # the trail wheel (4 holes) and the handspike
    r2 = 38 * wr * K; ex, ey = T(-420 * tr, 172); Wd.shape(lambda d: d.ellipse([ex - r2, ey - r2, ex + r2, ey + r2], fill=1), 10, 2.0, solid=True)
    for a in range(4):
        ang = a * math.pi / 2 + 0.78; px_, py_ = ex + 0.55 * r2 * math.cos(ang), ey + 0.55 * r2 * math.sin(ang)
        m = Wd.shape(lambda d: d.ellipse([px_ - 0.24 * r2, py_ - 0.24 * r2, px_ + 0.24 * r2, py_ + 0.24 * r2], fill=1), 10, 1.0, 'cut'); Wd.A = np.where(m > 0.5, 0, Wd.A)
    I.shape(lambda d: (d.ellipse([ex - r2 - 3, ey - r2 - 3, ex + r2 + 3, ey + r2 + 3], fill=1), d.ellipse([ex - r2 + 7, ey - r2 + 7, ex + r2 - 7, ey + r2 - 7], fill=0)), 7, 1.4, solid=True)
    I.shape(lambda d: d.ellipse([ex - 9 * wr * K, ey - 9 * wr * K, ex + 9 * wr * K, ey + 9 * wr * K], fill=1), 18, 1.5, solid=True)
    hs0 = T(-xc, 172); hs1 = T(-420 * tr - 85, 172)
    I.shape(lambda d: d.line([hs0, hs1], fill=1, width=int(10 * s)), 10, 1.6, solid=True); I.shape(lambda d: d.rectangle([hs1[0] - 10 * s, hs1[1] - 7 * s, hs1[0] + 14 * s, hs1[1] + 7 * s], fill=1), 14, 1.6, solid=True); D.paint_rivet(I, hs0[0], hs0[1], 6.0, 9)
    # the near wheel's wooden parts and the iron cut the Wd holes through the iron too
    img = Image.alpha_composite(render(Wd, WOOD, 7, 0.08, 1.0, 0.7, 0.28), render(I, IRON, 3, 0.16, 1.1, 0.7, 0.25))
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
        scr = render(S, np.array([70, 72, 78], np.float32), 11, 0.14, 1.1, 0.7, 0.4)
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
