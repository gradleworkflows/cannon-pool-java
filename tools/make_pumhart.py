"""Pumhart von Steyr (1410, wrought iron, bore 820 mm, 8 t): a stave-and-hoop barrel that flares to the muzzle, with lifting lugs (Heeresgeschichtliches Museum, Vienna).
Its carriage is lost, so the bed is a reconstruction: heavy timber sleepers and cheeks held by iron straps, a rear stop, and a thick recoil rope, as in the miniature render the user supplied.
Writes res/art/CANNON_ART_pumhart.png (barrel), _c (front: near cheek and sleeper) and _b (behind: far cheek, rear stop, rope); python3 tools/make_pumhart.py [preview.png]"""
import numpy as np, json, os, sys
from PIL import Image
from relief import *
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
PPM = 150; LEN = 2.5; PIV = 0.66           # px per metre, barrel length (m), pivot at this fraction of the length from the muzzle

def rad(u):
    r = 94 - 44 * (u / LEN) ** 0.85                                   # flares to the muzzle: 93 px at the lip, about 57 at the breech
    r = np.where(u < 0.09, 101, r)
    return np.where(u > LEN - 0.14, r * np.sqrt(np.clip(1 - ((u - (LEN - 0.14)) / 0.14) ** 2, 0, 1)) , r)

HOOPS = [0.03, 0.20, 0.42, 0.64, 0.86, 1.08, 1.30, 1.52, 1.74, 1.96, 2.18]

def barrel():
    W, Hh = 420, 240; cy = 118; x0 = 10; xs = np.arange(W); u = (xs - x0) / PPM; ok = (u >= 0) & (u <= LEN)
    r = np.where(ok, rad(np.clip(u, 0, LEN)), 0); hb = np.zeros(W)
    for h0 in HOOPS: hb += np.exp(-(((u - h0 - 0.055) / 0.05) ** 8)) * 5.5                                    # the hoops stand out of the staves
    r = r + hb * ok; dy = np.arange(Hh)[:, None] - cy; R = r[None, :]
    inside = np.clip(R - np.abs(dy) + 0.5, 0, 1) * (R > 0.5)
    # lifting lugs: two blocks standing on the top with a slot through each
    A = inside.copy(); lug = np.zeros((Hh, W), np.float32); S = Sculpt(W, Hh)
    for ul in (0.50, 1.55):
        xl = x0 + ul * PPM; top = cy - rad(np.array([ul]))[0] - 5.5
        m = S.mask(lambda d: d.rounded_rectangle([xl - 11, top - 15, xl + 11, top + 12], 3, fill=1)); sl = S.mask(lambda d: d.rounded_rectangle([xl - 6, top - 9, xl + 6, top - 2], 2, fill=1))
        A = np.maximum(A, np.clip(blur(m, 0.6) * 1.4, 0, 1)); lug += blur(m, 1.0) * 9 - blur(sl, 0.8) * 8
    cyl = np.sqrt(np.clip(R * R - dy * dy, 0, None))
    H = cyl + lug
    # staves: lengthwise seams at fixed angles round the barrel (nearer the middle they are further apart), hammer marks, rivet heads on every hoop
    for k in range(-11, 12):
        phi = np.radians(k * 7.5); yk = R * np.sin(phi); H -= 1.6 * np.exp(-((dy - yk) / 1.0) ** 2) * (np.cos(phi) > 0) * (R > 0)
    rv = Sculpt(W, Hh)
    for h0 in HOOPS:
        xh = x0 + (h0 + 0.055) * PPM
        for k in range(-7, 8):
            phi = np.radians(k * 11 + 5.5 * (HOOPS.index(h0) % 2)); ry = cy + float(rad(np.array([min(max(h0 + 0.055, 0), LEN)]))[0] + 4) * np.sin(phi)
            rv.shape(lambda d: d.ellipse([xh - 3 * np.cos(phi) - 1, ry - 3, xh + 3 * np.cos(phi) + 1, ry + 3], fill=1), 4.5, 0.7, 'plus')
    H = H + rv.H * (inside > 0.5)
    n1 = noise(Hh, W, 6) * 0.6 + noise(Hh, W, 20) * 0.4; hit = noise(Hh, W, 3)
    H = H + (hit - 0.5) * 1.4 * (inside > 0.5)
    hoopm = np.zeros(W); 
    for h0 in HOOPS: hoopm += np.exp(-(((u - h0 - 0.055) / 0.05) ** 8))
    dark = np.array([40, 38, 40], np.float32); rust = np.array([112, 66, 38], np.float32); steel = np.array([70, 72, 78], np.float32)
    rustw = np.clip((n1 - 0.45) * 2.4, 0, 1)[..., None] * 0.7
    base = (dark * (0.8 + 0.5 * n1[..., None])) * (1 - rustw) + rust * rustw
    base = base * (1 - 0.35 * np.clip(hoopm, 0, 1)[None, :, None]) + steel * 0.35 * np.clip(hoopm, 0, 1)[None, :, None]
    img = lit(H, base, np.clip(A, 0, 1), spec=0.16, amb=0.42, k=1.1)
    return img, dict(w=W, h=Hh, px=float(x0 + PIV * LEN * PPM), py=float(cy), mx=float(x0), my=float(cy), bot=float(cy + 70))

# ---------------------------------------------------------------- the reconstructed bed
CW, CH = 720, 330; PX, PY = 330, 95; GROUND = 296
def wood(S, box, grain=1, planks=1, h=14):
    x1, y1, x2, y2 = box; m = S.shape(lambda d: d.rectangle([x1, y1, x2, y2], fill=1), h, 2.2, solid=True)
    ph = (y2 - y1) / planks
    for i in range(1, planks): yy = y1 + i * ph; S.shape(lambda d: d.line([(x1, yy), (x2, yy)], fill=1, width=3), 6, 0.9, 'cut')
    for _ in range(int((x2 - x1) * (y2 - y1) / 700 * grain)):                                                  # grain and splits
        gx = rng.uniform(x1 + 4, x2 - 30); gy = rng.uniform(y1 + 3, y2 - 3); L_ = rng.uniform(14, 60)
        S.shape(lambda d: d.line([(gx, gy), (gx + L_, gy + rng.uniform(-1.5, 1.5))], fill=1, width=1), 2.2, 0.5, 'cut')
    return m
def strap(S, x, y1, y2, w=14):
    S.shape(lambda d: d.rectangle([x - w / 2, y1 - 2, x + w / 2, y2 + 2], fill=1), 20, 1.0, solid=True)
    for yy in np.arange(y1 + 8, y2, 20): S.shape(lambda d: d.ellipse([x - 3, yy - 3, x + 3, yy + 3], fill=1), 26, 0.6, 'plus')
def colour(S, iron_mask, rope_mask=None, tint=1.0):
    H = S.H; A = np.clip(S.A, 0, 1); n = noise(*H.shape, 5) * 0.5 + noise(*H.shape, 17) * 0.5
    wd = np.array([138, 96, 58], np.float32)[None, None, :] * (0.78 + 0.4 * n[..., None]) * tint
    fe = np.array([54, 54, 60], np.float32)[None, None, :] * (0.8 + 0.5 * n[..., None]) * tint
    rp = np.array([160, 132, 86], np.float32)[None, None, :] * (0.8 + 0.4 * n[..., None]) * tint
    b = np.where(iron_mask[..., None] > 0.5, fe, wd)
    if rope_mask is not None: b = np.where(rope_mask[..., None] > 0.5, rp, b)
    return lit(H, b, A, spec=0.12, amb=0.42, k=1.0)

def front():
    S = Sculpt(CW, CH); I = Sculpt(CW, CH)
    wood(S, [PX - 215, GROUND - 38, PX + 275, GROUND], 1, 1, 16)                                    # the sleeper under the near cheek
    for xx in (PX - 205, PX + 255): S.shape(lambda d: d.rectangle([xx, GROUND - 38, xx + 10, GROUND], fill=1), 4, 0.8, 'cut')
    wood(S, [PX - 190, PY + 52, PX + 235, GROUND - 38], 1.3, 3, 20)                                 # the near cheek: three planks
    for xx in (PX - 160, PX - 20, PX + 120, PX + 215): strap(I, xx, PY + 52, GROUND - 38)         # iron straps holding the planks
    I.shape(lambda d: d.rectangle([PX - 190, PY + 52, PX + 235, PY + 62], fill=1), 18, 1.0, solid=True)    # an iron cap along the top edge
    for xx in np.arange(PX - 180, PX + 230, 24): I.shape(lambda d: d.ellipse([xx - 3, PY + 54, xx + 3, PY + 60], fill=1), 24, 0.6, 'plus')
    # a coil of the recoil rope falls over the rear end of the cheek
    Rp = Sculpt(CW, CH)
    for i, yy in enumerate(np.arange(PY + 56, GROUND - 46, 15)):
        Rp.shape(lambda d: d.ellipse([PX + 218, yy, PX + 262, yy + 18], fill=1), 18, 2.4, solid=True)
        for t in range(6): xx = PX + 222 + t * 7; Rp.shape(lambda d: d.line([(xx, yy + 3), (xx + 5, yy + 15)], fill=1, width=1), 3, 0.5, 'cut')
    S.H = np.maximum(S.H, I.H + 20 * (I.A > 0.3)); S.A = np.maximum(S.A, I.A)
    S.H = np.where(Rp.A > 0.3, Rp.H + 18, S.H); S.A = np.maximum(S.A, Rp.A)
    ironm = (I.A > 0.3) & (Rp.A < 0.3); rope = (Rp.A > 0.3)
    img = colour(S, ironm.astype(np.float32), rope.astype(np.float32))
    a = np.asarray(img).astype(np.float32)
    sh = blur(np.roll(np.clip(S.A, 0, 1), 10, 0), 6) * (1 - np.clip(S.A, 0, 1)) * 0.0
    return Image.fromarray(a.astype(np.uint8), 'RGBA'), dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - PIV * LEN * PPM * 0 - 200), my=float(PY), bot=float(GROUND))

def behind():
    S = Sculpt(CW, CH); I = Sculpt(CW, CH)
    wood(S, [PX - 205, GROUND - 52, PX + 262, GROUND - 14], 1, 1, 12)                              # the far sleeper, a little higher up in the picture
    wood(S, [PX - 180, PY + 36, PX + 250, GROUND - 52], 1.2, 3, 16)                                  # the far cheek, seen above the near one
    wood(S, [PX + 232, PY - 12, PX + 282, GROUND - 40], 1.2, 1, 16)                                  # the rear stop: a heavy baulk standing behind the breech
    for yy in (PY + 8, PY + 70): strap(I, PX + 257, PY - 10, PY + 56) if yy == PY + 8 else None
    Rp = Sculpt(CW, CH)
    for i in range(4):                                                                              # the thick twisted recoil rope laid over the rear stop
        y0 = PY - 6 + i * 16; Rp.shape(lambda d: d.ellipse([PX + 190, y0, PX + 300, y0 + 20], fill=1), 18, 2.6, solid=True)
        for t in range(14): xx = PX + 196 + t * 7.5; Rp.shape(lambda d: d.line([(xx, y0 + 3), (xx + 5, y0 + 17)], fill=1, width=1), 3, 0.5, 'cut')
    S.H = np.maximum(S.H, I.H + 20 * (I.A > 0.3)); S.A = np.maximum(S.A, I.A)
    S.H = np.where(Rp.A > 0.3, Rp.H + 18, S.H); S.A = np.maximum(S.A, Rp.A)
    img = colour(S, ((I.A > 0.3) & (Rp.A < 0.3)).astype(np.float32), (Rp.A > 0.3).astype(np.float32), 0.8)
    return img, dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))

if __name__ == '__main__':
    parts = {'pumhart': barrel(), 'pumhart_c': front(), 'pumhart_b': behind()}
    idx = json.load(open(os.path.join(OUT, 'index.json')))
    for k, (img, meta) in parts.items():
        f = f'CANNON_ART_{k}.png'; img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART'][k] = meta; print(k, img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    if len(sys.argv) > 1:
        b = Image.open(os.path.join(OUT, 'CANNON_ART_pumhart_b.png')); t = Image.open(os.path.join(OUT, 'CANNON_ART_pumhart.png')); c = Image.open(os.path.join(OUT, 'CANNON_ART_pumhart_c.png'))
        mi = parts['pumhart'][1]; ox = PX - int(mi['px']); oy = PY - int(mi['py'])
        sheet = Image.new('RGBA', (CW + 60, CH + 40), (125, 155, 175, 255)); sheet.alpha_composite(b, (30, 20)); sheet.alpha_composite(t, (30 + ox, 20 + oy)); sheet.alpha_composite(c, (30, 20))
        sheet.convert('RGB').quantize(64).save(sys.argv[1], optimize=True)
