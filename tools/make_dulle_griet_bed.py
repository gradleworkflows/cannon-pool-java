"""Dulle Griet carriage (reconstruction: the gun stood on wooden trestles after 1578, a 1743 verse says it once 'stood on wheels'): a hefty wheeled carriage for the 16 t wrought-iron bombard laid flat.
Two massive timber cheeks hug the barrel (it lies sunk in them, so they are in FRONT of it), two pairs of heavy plank-built wheels with iron tyres, studs, cross-bars and big iron hubs,
a tow beam with an iron ring at the muzzle end, a rear baulk against the breech, iron bands, and hold-down straps + a rope lashing over the barrel.
Reuses the timber ageing and rope code of the Dardanelles mount. Writes res/art/CANNON_ART_dulle_griet_b (behind: far wheels), _c (straps + lashing over the barrel), _k (the cheeks and near wheels);
python3 tools/make_dulle_griet_bed.py [preview.png]"""
import numpy as np, json, os, sys, math
from PIL import Image
from scipy.ndimage import gaussian_filter1d
from relief import *
import make_dardanelles_bed as D
from make_pumhart import woodp, colour
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
CW, CH = 1180, 420; PX, PY = 880, 175; RW = 90; GROUND = PY + 216; AXY = GROUND - RW; SB = AXY - 6
SX1, SX2 = PX - 690, PX + 215; BRK = PX + 147                                                   # cheek ends, the rear baulk's face (the breech touches it)
WHEELS = (PX - 500, PX - 40)
D.CW, D.CH, D.PX, D.PY, D.TAN, D.SINK = CW, CH, PX, PY, 0.0, 24
META = dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))

def barrel_flat():
    bi = Image.open(os.path.join(OUT, 'CANNON_ART_dulle_griet.png')); mb = json.load(open(os.path.join(OUT, 'index.json')))['CANNON_ART']['dulle_griet']
    big = Image.new('RGBA', (CW, CH)); big.paste(bi, (int(round(PX - mb['px'])), int(round(PY - mb['py']))), bi); return big

def wheel(S, iron, cx, cy, R=RW):
    """a heavy built-up wheel: three planks across the grain held by two iron cross-bars, an iron tyre studded with nails, a big iron-banded hub"""
    disc = S.shape(lambda d: d.ellipse([cx - R, cy - R, cx + R, cy + R], fill=1), 18, 2.2, solid=True)
    inner = S.mask(lambda d: d.ellipse([cx - R + 7, cy - R + 7, cx + R - 7, cy + R - 7], fill=1))
    for dx in (-R * 0.34, R * 0.34):                                                               # the seams between the planks
        m = S.mask(lambda d: d.line([(cx + dx, cy - R), (cx + dx, cy + R)], fill=1, width=3)) * inner; S.add(m, 7, 0.9, 'cut')
    ring = np.clip(disc - S.mask(lambda d: d.ellipse([cx - R + 11, cy - R + 11, cx + R - 11, cy + R - 11], fill=1)), 0, 1)                     # the iron tyre
    S.H = np.where(ring > 0.5, S.H + 6, S.H); iron[:] = np.maximum(iron, ring)
    for a in np.arange(0, 2 * math.pi, 15.0 / R):                                                  # nail heads along the tyre
        x = cx + (R - 5.5) * math.cos(a); y = cy + (R - 5.5) * math.sin(a); S.shape(lambda d: d.ellipse([x - 2.6, y - 2.6, x + 2.6, y + 2.6], fill=1), 26, 0.6, 'plus')
    for dy in (-R * 0.50, R * 0.50):                                                               # iron cross-bars across the planks
        bar = S.mask(lambda d: d.rectangle([cx - R + 8, cy + dy - 6, cx + R - 8, cy + dy + 6], fill=1)) * inner
        S.H = np.where(bar > 0.5, S.H + 5, S.H); iron[:] = np.maximum(iron, bar)
        for x in np.arange(cx - R + 22, cx + R - 18, 22): S.shape(lambda d: d.ellipse([x - 2.6, cy + dy - 2.6, x + 2.6, cy + dy + 2.6], fill=1), 26, 0.6, 'plus')
    hub = S.shape(lambda d: d.ellipse([cx - 26, cy - 26, cx + 26, cy + 26], fill=1), 26, 1.6, solid=True)
    hring = np.clip(hub - S.mask(lambda d: d.ellipse([cx - 19, cy - 19, cx + 19, cy + 19], fill=1)), 0, 1); iron[:] = np.maximum(iron, hring)
    cap = S.shape(lambda d: d.ellipse([cx - 9, cy - 9, cx + 9, cy + 9], fill=1), 32, 1.0, 'plus'); iron[:] = np.maximum(iron, cap)

def strap(S, iron, x, y1, y2, w=18):
    m = S.mask(lambda d: d.rectangle([x - w / 2, y1, x + w / 2, y2], fill=1)); S.H = np.where(m > 0.5, S.H + 6, S.H); S.A = np.maximum(S.A, m); iron[:] = np.maximum(iron, m)
    for yy in np.arange(y1 + 10, y2 - 4, 26): S.shape(lambda d: d.ellipse([x - 3.5, yy - 3.5, x + 3.5, yy + 3.5], fill=1), 26, 0.7, 'plus')

def carriage():
    top, bot = D.outline(); S = Sculpt(CW, CH); iron = np.zeros((CH, CW), np.float32); T = D.T
    woodp(S, [(x, T(x)) for x in range(SX1, SX2, 8)] + [(SX2, T(SX2)), (SX2, SB), (SX1, SB)], 2.0, 24)                         # the massive near cheek, its top following the barrel's underside
    S.shape(lambda d: d.line([(SX1 + 8, SB - 18), (SX2 - 8, SB - 18)], fill=1, width=3), 6, 1.0, 'cut')                      # the seam of the doubled lower timber
    woodp(S, [(SX1 - 14, T(SX1) - 2), (SX1 + 30, T(SX1) - 2), (SX1 + 30, SB + 12), (SX1 - 14, SB + 12)], 1.4, 28)               # the tow beam across the front
    ring = S.mask(lambda d: d.ellipse([SX1 - 46, (T(SX1) + SB) / 2 - 17, SX1 - 12, (T(SX1) + SB) / 2 + 17], fill=1)) - S.mask(lambda d: d.ellipse([SX1 - 37, (T(SX1) + SB) / 2 - 8, SX1 - 21, (T(SX1) + SB) / 2 + 8], fill=1))
    ring = np.clip(ring, 0, 1); S.H = np.where(ring > 0.5, S.H + 12, S.H); S.A = np.maximum(S.A, ring); iron[:] = np.maximum(iron, ring)      # the big iron towing ring
    hh = 46
    for i in range(2): woodp(S, [(BRK, T(BRK) - hh * (i + 1) - 1), (SX2, T(SX2) - hh * (i + 1) - 1), (SX2, T(SX2) - hh * i + 1), (BRK, T(BRK) - hh * i + 1)], 1.2, 20 + i)     # the rear baulks the breech rests against
    for x in (SX1 + 90, PX - 300, PX - 190, PX + 70, SX2 - 40): strap(S, iron, x, T(x), SB)                                      # iron bands clamping the cheek
    for x in (BRK + 12, SX2 - 14): strap(S, iron, x, T(x) - 2 * hh + 4, T(x), 12)
    for cx in WHEELS: wheel(S, iron, cx, AXY)                                                                                      # the near wheels, in front of the cheek
    return D.wood_real(colour(S, iron, None), bot), dict(META)

def front():
    """what crosses over the barrel: two iron hold-down straps and a rope lashing"""
    top, bot = D.outline(); S = Sculpt(CW, CH); iron = np.zeros((CH, CW), np.float32)
    for x0 in (PX - 612, PX + 20):
        yt = top[int(x0)] - 9; yb = bot[int(x0)] + 8; w = 18
        S.shape(lambda d: d.rounded_rectangle([x0 - w / 2, yt, x0 + w / 2, yb], 8, fill=1), 20, 1.0, solid=True)
        iron = np.maximum(iron, S.mask(lambda d: d.rounded_rectangle([x0 - w / 2, yt, x0 + w / 2, yb], 8, fill=1)))
        for yy in (yt + 14, (yt + yb) / 2, yb - 12): S.shape(lambda d: d.ellipse([x0 - 4, yy - 4, x0 + 4, yy + 4], fill=1), 26, 0.7, 'plus')
    img = colour(S, iron, None); xl = PX - 400; paths = []
    for k in range(3):
        x0 = xl + k * 18; yt = top[x0] - 6; yb = bot[x0] + 8
        paths.append([(x0 - 4, yt + 12), (x0, yt + 2), (x0 + 6, yt - 3), (x0 + 12, yt + 3), (x0 + 14 + (yb - yt) * 0.05, yt + 18), (x0 + 20 + (yb - yt) * 0.10, yt + (yb - yt) * 0.5), (x0 + 26 + (yb - yt) * 0.14, yb)])
    return Image.alpha_composite(img, D.rope_layer(paths, 15, 5)), dict(META)

def behind():
    """the far wheels, a little up and to the right (perspective), darker"""
    S = Sculpt(CW, CH); iron = np.zeros((CH, CW), np.float32)
    for cx in WHEELS: wheel(S, iron, cx + 14, AXY - 9)
    return D.wood_real(colour(S, iron, None, 0.72), D.outline()[1], 11), dict(META)

if __name__ == '__main__':
    D.TURNED = barrel_flat(); a_ = np.asarray(D.TURNED)[..., 3] > 128; cols_ = np.nonzero(a_.any(0))[0]; D.BX0, D.BX1 = int(cols_[0]), int(cols_[-1])
    D.BOTARR = gaussian_filter1d(D.outline()[1], 6)
    parts = {'dulle_griet_b': behind(), 'dulle_griet_c': front(), 'dulle_griet_k': carriage()}
    idx = json.load(open(os.path.join(OUT, 'index.json')))
    for k, (img, meta) in parts.items():
        f = f'CANNON_ART_{k}.png'; img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART'][k] = meta; print(k, img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    sheet = Image.new('RGBA', (CW, CH), (125, 155, 175, 255)); sheet.alpha_composite(parts['dulle_griet_b'][0]); sheet.alpha_composite(D.TURNED); sheet.alpha_composite(parts['dulle_griet_c'][0]); sheet.alpha_composite(parts['dulle_griet_k'][0])
    sheet.convert('RGB').resize((CW // 2, CH // 2), Image.LANCZOS).quantize(64).save(sys.argv[1] if len(sys.argv) > 1 else '/tmp/dg_bed.png', optimize=True)
