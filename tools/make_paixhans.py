"""Paixhans shell guns (France, 1823 on): smooth cast-iron tubes with a thick breech, a tapering muzzle half, trunnions at the middle and a big iron ring at the breech,
mounted on stepped timber blocks / wheeled or iron slide carriages. One generator draws all the variants from a table of measurements (metres) and a carriage kind.
The art is drawn with the muzzle on the RIGHT (like the reference engravings) and flipped at the end: the game wants these muzzle-left ("nat" list in GfxShip).
Writes res/art/CANNON_ART_<key>.png (barrel), _b (behind), _c (over the barrel), _k (carriage) and the index entries;  python3 tools/make_paixhans.py [key ...] [-p preview.png]"""
import numpy as np, json, os, sys, math
from PIL import Image, ImageOps
from scipy.ndimage import gaussian_filter, gaussian_filter1d
from relief import blur, lit, Sculpt
import make_dardanelles_bed as D
from make_pumhart import woodp, colour
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
PPM = 180
IRON_D = np.array([34, 36, 40], np.float32); IRON_M = np.array([70, 74, 80], np.float32); IRON_L = np.array([116, 121, 128], np.float32); RUSTC = np.array([96, 62, 40], np.float32)

# --- the guns: u in metres from the muzzle.  rm = radius at the muzzle, rb = radius of the breech body, taper ends at ut (the join seam), trunnion at up, breech end at ub
GUNS = {
    'paixhans': dict(rm=0.255, rb=0.374, ut=1.60, up=1.62, ub=2.85, ring=True, carriage='naval'),
}

def profile(g, W, x0):
    """radius (px) per column: the muzzle is at the right end, column x0 + ub*PPM is the breech"""
    x = np.arange(W); u = (x0 + g['ub'] * PPM - x) / PPM                                       # metres from the muzzle for each column (muzzle at the right)
    xm = x0 + g['ub'] * PPM; u = (xm - x) / PPM
    rm, rb, ut, ub = g['rm'] * PPM, g['rb'] * PPM, g['ut'], g['ub']
    rj = rb - 0.022 * PPM                                                                            # at the join the body is a touch wider than the end of the cone: a small step, as in the engraving
    r = np.where(u < ut, rm + (rj - 0.012 * PPM - rm) * np.clip(u / ut, 0, 1), rb - (rb - rj) * np.clip((ub - u) / (ub - ut), 0, 1) * 0 - (rb - rj) * np.clip((u - ut) / (ub - ut), 0, 1) * -1 * 0 - (rb - rj) * (1 - np.clip((u - ut) / (ub - ut), 0, 1)))
    r = r + np.where(u < 0.10, 5.0 * np.clip((0.10 - u) / 0.10, 0, 1) ** 0.6, 0)                  # the muzzle swell (astragal and lip)
    r = r + np.where((u > ub - 0.42) & (u < ub - 0.34), 3.0, 0)                                   # the reinforcing ring near the breech
    cn = 0.13 * PPM; dd = np.clip((ub - u) * PPM, 0, cn)                                           # the breech end is a flat face with a rounded corner
    r = np.where(u > ub - 0.13, np.maximum(r - cn + np.sqrt(np.clip(cn * cn - (cn - dd) ** 2, 0, None)), 1.0), r)
    r = np.where((u < 0) | (u > ub), 0, r); return gaussian_filter1d(r, 0.8), u

def barrel(g):
    rng = np.random.default_rng(1823); LEN = g['ub']; X0 = 20; W = int(LEN * PPM) + 90 + 20; Hh = int(g['rb'] * PPM * 2) + 40; CY = Hh // 2
    r, u = profile(g, W, X0)
    dy = np.arange(Hh)[:, None] - CY; R = np.maximum(r[None, :], 0.5); solid = (np.abs(dy) <= R + 0.5) & (r[None, :] > 0.5)
    H = np.sqrt(np.clip(R * R - dy * dy, 0, None))
    seam = np.exp(-((u - g['ut']) / 0.006) ** 2) * 1.6 + np.exp(-((u - 0.10) / 0.006) ** 2) * 1.2                      # the join of the two cones and the muzzle astragal
    H = H - seam[None, :] + (blur(rng.random((Hh, W)), 1.2) - 0.5) * 0.8 + (blur(rng.random((Hh, W)), 6.0) - 0.5) * 1.8       # a cast surface: smooth with a slight waver
    xm = X0 + LEN * PPM
    sx = xm - 0.04 * PPM                                                                                                       # the sight button on top of the muzzle
    X = np.arange(W)[None, :]; H = np.where(((X - sx) / 4.0) ** 2 + ((dy + r[int(sx)] - 1) / 4.0) ** 2 <= 1, H + 3, H)
    solid = solid | (((X - sx) / 4.0) ** 2 + ((dy + r[int(sx)] - 1) / 4.0) ** 2 <= 1)
    H = np.where(solid, H, 0).astype(np.float32); alpha = np.clip(blur(solid.astype(np.float32), 0.7) * 1.3, 0, 1)
    def nz(sy, sx_):
        n = rng.random((Hh // sy + 2, W // sx_ + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((W, Hh), Image.BICUBIC))
    patch = nz(30, 40) * 0.5 + nz(10, 14) * 0.3 + nz(3, 3) * 0.2; streak = np.asarray(Image.fromarray(rng.random((5, W // 4 + 2)).astype(np.float32), 'F').resize((W, Hh), Image.BICUBIC))
    t = np.clip(0.5 + (patch - 0.5) * 0.9 + (streak - 0.5) * 0.25, 0, 1)[..., None]
    base = np.where(t < 0.5, IRON_D + (IRON_M - IRON_D) * t * 2, IRON_M + (IRON_L - IRON_M) * (t - 0.5) * 2)
    rb_ = np.clip((nz(5, 5) - 0.70) * 3.5, 0, 1) * np.clip(patch * 1.4 - 0.4, 0, 1) * 0.55 + np.clip(blur(np.tile(seam[None, :], (Hh, 1)), 2.0), 0, 1) * 0.5
    base = base * (1 - rb_[..., None]) + RUSTC * rb_[..., None]
    img = lit(H, base.astype(np.float32), alpha, spec=0.07, amb=0.42, k=1.0, ao=0.8, shadow=0.0)
    if g.get('ring'):                                                                                                         # the big iron ring at the back of the breech
        S = Sculpt(W, Hh); xb = X0; rx0, rx1, ry0, ry1 = xb - 34, xb + 8, CY - 29, CY + 29
        outer = S.mask(lambda d: d.rounded_rectangle([rx0, ry0, rx1, ry1], 6, fill=1)); inner = S.mask(lambda d: d.rounded_rectangle([rx0 + 9, ry0 + 9, rx1 - 4, ry1 - 9], 3, fill=1))
        ring = np.clip(outer - inner, 0, 1); S.H = ring * 9; S.A = np.clip(blur(ring, 0.6) * 1.4, 0, 1)
        rgb = np.where(ring[..., None] > 0.5, np.array([60, 62, 68], np.float32), 0).astype(np.float32)
        im2 = lit(blur(S.H, 1.0), rgb, S.A, spec=0.2, amb=0.42, k=1.2); img = Image.alpha_composite(img, im2)
    a = np.asarray(img)[..., 3] > 20; cols = np.nonzero(a.any(0))[0]
    return img, dict(w=W, h=Hh, mx=float(xm), my=float(CY), px=float(xm - g['up'] * PPM), py=float(CY), bot=float(CY + 100), x0=int(cols[0]))


HAND = os.path.join(HERE, 'hand')
def barrel_hand(g, key):
    """the barrel as drawn by hand in tools/pe.py: sil = the silhouette (the radius of every column), groove = seams cut into it, loop = the iron ring behind it. The editor draws the shape; this adds the cylinder shading, cast-iron colour, rust and texture."""
    rng = np.random.default_rng(1823); sil = np.asarray(Image.open(os.path.join(HAND, key + '_sil.png')).convert('RGBA'))[..., 3] > 0
    groove = np.asarray(Image.open(os.path.join(HAND, key + '_groove.png')).convert('RGBA'))[..., 3].astype(np.float32) / 255; loop = np.asarray(Image.open(os.path.join(HAND, key + '_loop.png')).convert('RGBA'))[..., 3] > 0
    Hh, W = sil.shape; CY = Hh / 2.0; dy = np.arange(Hh)[:, None] + 0.5 - CY; r = sil.sum(0) / 2.0; r = gaussian_filter1d(r, 0.6); R = np.maximum(r[None, :], 0.5)
    H = np.sqrt(np.clip(R * R - dy * dy, 0, None)) - blur(groove, 0.8) * 2.2 + (blur(rng.random((Hh, W)), 1.2) - 0.5) * 0.8 + (blur(rng.random((Hh, W)), 6.0) - 0.5) * 1.8
    H = np.where(sil, H, 0).astype(np.float32); alpha = np.clip(blur(sil.astype(np.float32), 0.7) * 1.3, 0, 1)
    def nz(sy, sx_):
        n = rng.random((Hh // sy + 2, W // sx_ + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((W, Hh), Image.BICUBIC))
    patch = nz(30, 40) * 0.5 + nz(10, 14) * 0.3 + nz(3, 3) * 0.2; streak = np.asarray(Image.fromarray(rng.random((5, W // 4 + 2)).astype(np.float32), 'F').resize((W, Hh), Image.BICUBIC))
    t = np.clip(0.5 + (patch - 0.5) * 0.9 + (streak - 0.5) * 0.25, 0, 1)[..., None]
    base = np.where(t < 0.5, IRON_D + (IRON_M - IRON_D) * t * 2, IRON_M + (IRON_L - IRON_M) * (t - 0.5) * 2)
    rb_ = np.clip((nz(5, 5) - 0.70) * 3.5, 0, 1) * np.clip(patch * 1.4 - 0.4, 0, 1) * 0.55 + np.clip(blur(groove, 2.0) * 1.5, 0, 1) * 0.5
    base = base * (1 - rb_[..., None]) + RUSTC * rb_[..., None]
    img = lit(H, base.astype(np.float32), alpha, spec=0.07, amb=0.42, k=1.0, ao=0.8, shadow=0.0)
    lh = loop.astype(np.float32); LH = blur(lh, 2.0) * 13; rgb = np.where(loop[..., None], np.array([60, 62, 68], np.float32), 0).astype(np.float32)
    img = Image.alpha_composite(img, lit(LH, rgb, np.clip(blur(lh, 0.8) * 1.5, 0, 1), spec=0.12, amb=0.45, k=0.9))
    cols = np.nonzero(sil.any(0))[0]; mx = float(cols[-1] + 1)
    return img, dict(w=W, h=Hh, mx=mx, my=CY, px=mx - g['up'] * PPM, py=CY, bot=CY + 100, x0=int(cols[0]))

# ---------------------------------------------------------------- carriages (drawn muzzle right, trunnion at (PX, PY), the ground GROUND px below)
CW, CH, PX, PY = 640, 320, 330, 110
D.CW, D.CH, D.PX, D.PY, D.TAN, D.SINK = CW, CH, PX, PY, 0.0, 14

def setup(g, meta, img):
    big = Image.new('RGBA', (CW, CH)); big.paste(img, (int(round(PX - meta['px'])), int(round(PY - meta['py']))), img); D.TURNED = big
    a_ = np.asarray(big)[..., 3] > 128; cols_ = np.nonzero(a_.any(0))[0]; D.BX0, D.BX1 = int(cols_[0]), int(cols_[-1]); D.BOTARR = gaussian_filter1d(D.outline()[1], 6); return big

def bolt(S, iron, x, y, R=11):
    """a tie-bolt end in the face of the timber (as in the engraving): a round iron washer with a square nut inside it, sunk in a round recess"""
    S.shape(lambda d: d.ellipse([x - R - 3, y - R - 3, x + R + 3, y + R + 3], outline=1, width=3), 8, 1.0, 'cut')
    m = S.shape(lambda d: d.ellipse([x - R, y - R, x + R, y + R], fill=1), 14, 1.4, solid=True); iron[:] = np.maximum(iron, m)
    S.shape(lambda d: d.rectangle([x - 5.5, y - 5.5, x + 5.5, y + 5.5], fill=1), 22, 0.8, 'plus'); S.shape(lambda d: d.ellipse([x - 2, y - 2, x + 2, y + 2], fill=1), 8, 0.6, 'cut')

def cap(S, iron, x, ybase, w=21, h=15):
    """the iron nut-box on the top of a vertical tie-rod: a small banded block standing on the timber"""
    m = S.shape(lambda d: d.rounded_rectangle([x - w / 2, ybase - h, x + w / 2, ybase], 3, fill=1), 20, 1.0, solid=True); iron[:] = np.maximum(iron, m)
    for yy in (ybase - h * 0.62, ybase - h * 0.3): S.shape(lambda d: d.line([(x - w / 2 + 1, yy), (x + w / 2 - 1, yy)], fill=1, width=1), 4, 0.6, 'cut')

def solid_wheel(S, iron, cx, cy, R):
    """a solid wooden wheel sawn from planks, so it reads as its own object: a dark gap round it where it sits in its slot, a thin iron tyre, plank seams, a big iron hub with a ring of bolts"""
    S.shape(lambda d: d.ellipse([cx - R - 5, cy - R - 5, cx + R + 5, cy + R + 5], outline=1, width=5), 14, 1.2, 'cut')
    S.H = np.where(S.mask(lambda d: d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=1)) > 0.5, 46.0, S.H); S.shape(lambda d: d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=1), 8, 2.0, 'plus', solid=True)
    tyre = np.clip(S.mask(lambda d: d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=1)) - S.mask(lambda d: d.ellipse([cx - R + 4, cy - R + 4, cx + R - 4, cy + R - 4], fill=1)), 0, 1)
    S.H = np.where(tyre > 0.5, S.H + 4, S.H); iron[:] = np.maximum(iron, tyre)
    for dx in (-R * 0.5, 0, R * 0.5):                                                                  # the seams between the planks
        S.shape(lambda d: d.line([(cx + dx, cy - R * 0.9), (cx + dx, cy + R * 0.9)], fill=1, width=2), 6, 0.8, 'cut')
    hub = S.shape(lambda d: d.ellipse([cx - 13, cy - 13, cx + 13, cy + 13], fill=1), 26, 1.2, solid=True); iron[:] = np.maximum(iron, hub)
    for a_ in np.arange(0, 2 * math.pi, math.pi / 3): S.shape(lambda d: d.ellipse([cx + 9 * math.cos(a_) - 2, cy + 9 * math.sin(a_) - 2, cx + 9 * math.cos(a_) + 2, cy + 9 * math.sin(a_) + 2], fill=1), 8, 0.5, 'plus')
    S.shape(lambda d: d.ellipse([cx - 4, cy - 4, cx + 4, cy + 4], fill=1), 30, 0.7, 'plus')

def naval(g):
    """the stepped timber block: a thick level block under the trunnions with three steps down to the rear where the breech rests, tie bolts with square plates, a toothed wheel"""
    top, bot = D.outline(); S = Sculpt(CW, CH); iron = np.zeros((CH, CW), np.float32); GR = PY + 183
    L1, L2, L3, L4, R1 = PX - 264, PX - 223, PX - 174, PX - 145, PX + 77
    T0, T1, T2, T3 = PY - 2, PY + 22, PY + 47, PY + 70
    woodp(S, [(L4, T0), (R1, T0), (R1, GR), (L1, GR), (L1, T3), (L2, T3), (L2, T2), (L3, T2), (L3, T1), (L4, T1)], 2.0, 26)
    for yy in (PY + 147,): S.shape(lambda d: d.line([(L1 + 4, yy), (R1 - 4, yy)], fill=1, width=3), 6, 1.0, 'cut')
    S.shape(lambda d: d.line([(L1 + 4, PY + 100), (R1 - 4, PY + 80)], fill=1, width=3), 6, 1.0, 'cut')                      # the sloped joint of the quoin timber
    for x in (PX - 224, PX - 50, PX + 22): S.shape(lambda d: d.line([(x, T0 + 18), (x, GR - 6)], fill=1, width=2), 5, 0.9, 'cut')
    for x, y in ((PX - 206, PY + 132), (PX - 151, PY + 132), (PX - 6, PY + 77)): bolt(S, iron, x, y)
    for x, yb in ((PX - 243, T3), (PX - 166, T1), (PX - 106, T0), (PX - 43, T0), (PX + 40, T0)): cap(S, iron, x, yb)
    solid_wheel(S, iron, PX + 12, PY + 137, 43)
    im = D.wood_real(colour(S, iron, None), np.full(CW, 10000.0)); a = np.asarray(im, np.float32).copy(); yy, xx = np.mgrid[0:CH, 0:CW]
    wood = (a[..., 3] > 128) & (a[..., 0] > a[..., 2] + 22) & (((xx - (PX + 12)) ** 2 + (yy - (PY + 137)) ** 2) > 48 ** 2)       # the timber of the carriage, not the wheel
    a[..., :3] = np.where(wood[..., None], np.clip(a[..., :3] * 1.22 + 6, 0, 255), a[..., :3])
    d2 = (xx - (PX + 12 + 4)) ** 2 + (yy - (PY + 137 + 5)) ** 2; sh = (d2 < (49) ** 2) & (((xx - (PX + 12)) ** 2 + (yy - (PY + 137)) ** 2) > 44 ** 2) & (a[..., 3] > 128)
    a[..., :3] = np.where(sh[..., None] & ~(a[..., :3].sum(-1, keepdims=True) < 200), a[..., :3] * 0.62, a[..., :3])               # its shadow on the timber, lower right
    disc = (((xx - (PX + 12)) ** 2 + (yy - (PY + 137)) ** 2) <= 40 ** 2) & (a[..., 0] > a[..., 2] + 22); stk = np.random.default_rng(3).random(CW)[None, :] * 0.5 + 0.75
    a[..., :3] = np.where(disc[..., None], np.clip(a[..., :3] * (0.95 + 0.25 * gaussian_filter1d(stk, 1.2, axis=1)[..., None]) + np.array([14, 8, -4]), 0, 255), a[..., :3]); im = Image.fromarray(a.astype(np.uint8), 'RGBA')
    return im, dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX + 292), my=float(PY), bot=float(PY + 183))

def trunnion(g):
    """the trunnion end seen from the side and the iron cap-square clamping it down"""
    S = Sculpt(CW, CH); iron = np.zeros((CH, CW), np.float32); R = 19
    d = S.shape(lambda dr: dr.ellipse([PX - R, PY - R, PX + R, PY + R], fill=1), 14, 2.0, solid=True); iron[:] = np.maximum(iron, d)
    cap = S.mask(lambda dr: dr.pieslice([PX - R - 8, PY - R - 8, PX + R + 8, PY + R + 8], 180, 360, fill=1)) - S.mask(lambda dr: dr.pieslice([PX - R - 1, PY - R - 1, PX + R + 1, PY + R + 1], 180, 360, fill=1))
    cap = np.clip(cap, 0, 1); S.H = np.where(cap > 0.5, S.H + 8, S.H); S.A = np.maximum(S.A, cap); iron[:] = np.maximum(iron, cap)
    for x in (PX - R - 4, PX + R + 4): S.shape(lambda dr: dr.rectangle([x - 6, PY - 4, x + 6, PY + 10], fill=1), 8, 0.7, 'plus', solid=True); iron[:] = np.maximum(iron, S.mask(lambda dr: dr.rectangle([x - 6, PY - 4, x + 6, PY + 10], fill=1)))
    return colour(S, iron, None), dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX + 292), my=float(PY), bot=float(PY + 183))

CARR = {'naval': naval}

def build(k):
    g = GUNS[k]; img, meta = barrel_hand(g, k) if os.path.exists(os.path.join(HAND, k + '_sil.png')) else barrel(g); idx = json.load(open(os.path.join(OUT, 'index.json'))); big = setup(g, meta, img)
    kim, km = CARR[g['carriage']](g); tim, _ = trunnion(g); parts = {k + '_k': (Image.alpha_composite(kim, tim), km)}          # the cap-square is part of the carriage layer: it must sit in front of the timber
    sheet = Image.new('RGBA', (CW, CH), (125, 155, 175, 255)); sheet.alpha_composite(big)
    for kk in (k + '_k',): sheet.alpha_composite(parts[kk][0])
    W = img.size[0]
    def flip(im, m, W_):
        m = dict(m); m['px'] = W_ - 1 - m['px']; m['mx'] = W_ - 1 - m['mx']; return ImageOps.mirror(im), m
    fm = dict(meta); fm.pop('x0', None); f, fm = flip(img, fm, W); fn = f'CANNON_ART_{k}.png'; f.save(os.path.join(OUT, fn), optimize=True); fm['file'] = fn; idx['CANNON_ART'][k] = fm
    for kk, (im, m) in parts.items():
        im2, m2 = flip(im, m, CW); fn = f'CANNON_ART_{kk}.png'; im2.save(os.path.join(OUT, fn), optimize=True); m2['file'] = fn; idx['CANNON_ART'][kk] = m2; print(kk, im2.size, os.path.getsize(os.path.join(OUT, fn)) // 1024, 'KB')
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    sheet.convert('RGB').quantize(64).save(f'/tmp/{k}_sheet.png', optimize=True)

if __name__ == '__main__':
    keys = [a for a in sys.argv[1:] if a in GUNS] or list(GUNS)
    for k in keys: build(k)
