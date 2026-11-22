"""Dardanelles Gun (Great Turkish Bombard, 1464, cast bronze by Munir Ali, 5.18 m, outer diameter ~1.05 m, 17 t; Fort Nelson / ex Tower of London).
Two pieces: the big barrel and a narrower powder chamber screwed into its rear (levers go in the holes round the chamber). Smooth bronze, a swelling muzzle with rope-moulded bands, a wide joint collar, lifting lugs.
The bed is a reconstruction (the gun was fired from a timber sled and stone-weighted ramp): sleeper frame, rear stop block with a rope, chock wedge behind the barrel.
Writes res/art/CANNON_ART_dardanelles.png (barrel), _c (front) and _b (behind); python3 tools/make_dardanelles.py [preview.png]"""
import numpy as np, json, os, sys
from PIL import Image
from relief import *
from make_pumhart import woodp, colour
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
PPM = 110; LEN = 5.18; PIV = 0.9
U_J = 2.95                                                   # the joint: barrel ends, chamber begins
R_B, R_C = 0.50, 0.335
def smooth(x): x = np.clip(x, 0, 1); return x * x * (3 - 2 * x)
BANDS = [(0.10, 0.03, 0.030), (0.24, 0.03, 0.022), (0.36, 0.025, 0.018), (1.05, 0.03, 0.016), (1.95, 0.03, 0.016), (2.45, 0.03, 0.016)]   # (u, half width, height in m)
def rad(u):
    r = np.full_like(u, R_B, dtype=float)
    r = r + 0.04 * (1 - smooth(u / 0.9)) - 0.02 * smooth((u - 0.9) / 2.0)                              # the muzzle swells a little
    r = np.where(u < 0.035, r * 0.985, r)
    for ub, hw, hh in BANDS: r = r + hh * np.exp(-(((u - ub) / hw) ** 4))
    r = r + 0.03 * smooth((u - 2.72) / 0.06) * (u < U_J)                                                  # the wide joint collar
    ch = np.full_like(u, R_C, dtype=float) + 0.02 * np.exp(-(((u - 4.95) / 0.07) ** 4)) + 0.015 * np.exp(-(((u - 3.2) / 0.05) ** 4))
    ch = ch * np.sqrt(np.clip(1 - np.clip((u - (LEN - 0.12)) / 0.12, 0, 1) ** 2, 0, 1)) ** 0.7                 # the rounded breech end
    return np.where(u < U_J, r, ch) * PPM

def barrel():
    W, Hh = 640, 210; cy = 100; x0 = 8; xs = np.arange(W); u = (xs - x0) / PPM; ok = (u >= 0) & (u <= LEN)
    R = np.where(ok, rad(np.clip(u, 0, LEN)), 0)[None, :]; dy = np.arange(Hh)[:, None] - cy
    inside = np.clip(R - np.abs(dy) + 0.5, 0, 1) * (R > 0.5)
    cyl = np.sqrt(np.clip(R * R - dy * dy, 0, None)); S = Sculpt(W, Hh); X = lambda uu: x0 + uu * PPM
    H = cyl.copy()
    # rope moulding on the muzzle bands: slanting strands cut across the band
    for ub in (0.10, 0.24):
        for k in range(-24, 25):
            yy = cy + k * 2.6; m = S.mask(lambda d: d.line([(X(ub) - 3.2, yy + 1.8), (X(ub) + 3.2, yy - 1.8)], fill=1, width=1)); H = H - blur(m, 0.5) * 3.0 * (R > 0.5)
    # the bore mouth: a thin dark lip ring at the very end
    H += np.exp(-(((u - 0.02) / 0.012) ** 2))[None, :] * 2.0 * (R > 0.5)
    # the joint: a deep seam, with a raised step where the chamber enters
    H -= np.exp(-(((u - U_J) / 0.012) ** 2))[None, :] * 7.0 * (R > 0.5)
    H += np.exp(-(((u - (U_J + 0.04)) / 0.02) ** 2))[None, :] * 3.0 * (R > 0.5)
    # lever holes round the chamber
    holes = []
    for i, uu in enumerate((3.35, 3.55, 3.75, 3.95)):
        yy = cy + (-7 if i % 2 == 0 else 8) * (0.5 + 0.3 * i); holes.append((X(uu), yy))
        m = S.mask(lambda d: d.ellipse([X(uu) - 4, yy - 4, X(uu) + 4, yy + 4], fill=1)); H -= blur(m, 0.9) * 8 * (R > 0.5)
        r2 = S.mask(lambda d: d.ellipse([X(uu) - 6, yy - 6, X(uu) + 6, yy + 6], fill=1)); H += blur(r2, 1.4) * 2.2 * (R > 0.5)
    # lifting lugs: two on top of the barrel (loops seen from the side)
    tops = Sculpt(W, Hh)
    for uu in (1.35, 2.30):
        xc = X(uu); yt = cy - float(rad(np.array([uu]))[0])
        tops.shape(lambda d: d.rounded_rectangle([xc - 12, yt - 13, xc + 12, yt + 3], 4, fill=1), 14, 1.0, 'plus')
        tops.shape(lambda d: d.rounded_rectangle([xc - 6, yt - 9, xc + 6, yt - 3], 2, fill=1), 14, 0.7, 'cut')
    tm = np.clip(blur((tops.H > 1.0).astype(np.float32), 0.6) * 1.4, 0, 1)
    H = H + tops.H * 1.0 * (tm > 0.2)
    A = np.clip(np.maximum(inside, tm), 0, 1)
    n1 = noise(Hh, W, 24) * 0.7 + noise(Hh, W, 7) * 0.3
    H = H + (noise(Hh, W, 4) - 0.5) * 0.12 * (inside > 0.5)                                                 # cast bronze: nearly smooth
    # colour: warm bronze, richer in the hollows and bands, a faint greener tint along the seam
    dark = np.array([112, 72, 34], np.float32); light = np.array([186, 132, 62], np.float32)
    t = np.clip(0.55 + (n1 - 0.5) * 0.6, 0, 1)[..., None]
    base = dark * (1 - t) + light * t
    seam = np.exp(-(((u - U_J) / 0.05) ** 2))[None, :, None]; base = base * (1 - 0.5 * seam) + np.array([84, 74, 40], np.float32) * 0.5 * seam
    img = lit(H, base, A, spec=0.34, amb=0.40, k=1.1)
    return img, dict(w=W, h=Hh, px=float(x0 + PIV * LEN * PPM), py=float(cy), mx=float(x0), my=float(cy), bot=float(cy + 70))

# ---------------------------------------------------------------- the reconstructed bed
CW, CH = 760, 300; PX, PY = 560, 110
SX1, SX2 = PX - 440, PX + 120; TOP = PY + 44; BOT = TOP + 56; GROUND = BOT + 20
def front():
    S = Sculpt(CW, CH)
    woodp(S, [(SX1, TOP), (SX2, TOP), (SX2, BOT), (SX1, BOT)], 1.5, 20)                                         # the long sleeper
    for x in (SX1 + 20, PX - 150, PX - 40, SX2 - 28):                                                                        # iron straps clamping it
        S.shape(lambda d: d.rectangle([x - 6, TOP - 1, x + 6, BOT + 1], fill=1), 22, 1.0, solid=True)
        for yy in (TOP + 8, BOT - 8): S.shape(lambda d: d.ellipse([x - 2.5, yy - 2.5, x + 2.5, yy + 2.5], fill=1), 28, 0.6, 'plus')
    woodp(S, [(SX1 + 60, BOT), (SX1 + 130, BOT), (SX1 + 130, GROUND), (SX1 + 60, GROUND)], 1.0, 14)             # feet
    woodp(S, [(SX2 - 140, BOT), (SX2 - 70, BOT), (SX2 - 70, GROUND), (SX2 - 140, GROUND)], 1.0, 14)
    # the rear stop: stacked beams against the breech end, with the rope bound round them
    bx1 = PX + 58
    for i, hh in enumerate((0, 1, 2)): woodp(S, [(bx1, TOP - 24 * (i + 1)), (SX2, TOP - 24 * (i + 1)), (SX2, TOP - 24 * i), (bx1, TOP - 24 * i)], 1.0, 16 + i)
    iron = np.zeros((CH, CW), np.float32)
    for x in (SX1 + 20, PX - 150, PX - 40, SX2 - 28):
        iron = np.maximum(iron, S.mask(lambda d: d.rectangle([x - 6, TOP - 1, x + 6, BOT + 1], fill=1)))
    img = colour(S, iron, None)
    tex = Image.open(os.path.join(OUT, 'ROPE_TEX.jpg')).convert('RGB'); th = 11
    tex_a = np.asarray(tex.resize((int(tex.width * th / tex.height), th)), np.float32); tw = tex_a.shape[1]
    arr = np.zeros((CH, CW, 4), np.float32)
    for yy in (TOP - 62, TOP - 38, TOP - 14):                                                                              # three wraps of thick rope round the stack
        for x in range(bx1 - 3, SX2 + 4):
            for j in range(th):
                y = int(yy + j - th / 2); arr[y, x, :3] = tex_a[j, x % tw]; arr[y, x, 3] = 255
    for x in (bx1 - 3, SX2 + 3):
        for y in range(TOP - 68, TOP - 8): arr[y, x, :3] = tex_a[(y % th), x % tw]; arr[y, x, 3] = 255
    rp = Image.fromarray(arr.astype(np.uint8), 'RGBA'); img = Image.alpha_composite(img, rp)
    return img, dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))

def behind():
    S = Sculpt(CW, CH)
    woodp(S, [(SX1 + 20, TOP - 6), (SX2 - 20, TOP - 6), (SX2 - 20, BOT - 6), (SX1 + 20, BOT - 6)], 1.2, 12)       # the far sleeper
    woodp(S, [(PX - 250, TOP - 6), (PX - 40, TOP - 6), (PX - 40, PY + 8), (PX - 250, TOP - 6 - 2)], 1.0, 12)       # the chock wedge behind the barrel body
    woodp(S, [(PX - 250, TOP - 6), (PX - 40, TOP - 6), (PX - 40, PY + 12), (PX - 140, PY + 40)], 1.0, 14)
    return colour(S, np.zeros((CH, CW), np.float32), None, 0.75), dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))

if __name__ == '__main__':
    parts = {'dardanelles': barrel(), 'dardanelles_c': front(), 'dardanelles_b': behind()}
    idx = json.load(open(os.path.join(OUT, 'index.json')))
    for k, (img, meta) in parts.items():
        f = f'CANNON_ART_{k}.png'; img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART'][k] = meta; print(k, img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    if len(sys.argv) > 1:
        b = Image.open(os.path.join(OUT, 'CANNON_ART_dardanelles_b.png')); t = Image.open(os.path.join(OUT, 'CANNON_ART_dardanelles.png')); c = Image.open(os.path.join(OUT, 'CANNON_ART_dardanelles_c.png'))
        mi = parts['dardanelles'][1]; ox = PX - int(mi['px']); oy = PY - int(mi['py'])
        sheet = Image.new('RGBA', (CW + 60, CH + 40), (125, 155, 175, 255)); sheet.alpha_composite(b, (30, 20)); sheet.alpha_composite(t, (30 + ox, 20 + oy)); sheet.alpha_composite(c, (30, 20))
        sheet.convert('RGB').quantize(64).save(sys.argv[1], optimize=True)
