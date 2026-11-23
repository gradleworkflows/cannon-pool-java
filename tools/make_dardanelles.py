"""Dardanelles Gun (Great Turkish Bombard, 1464, cast bronze by Munir Ali, 5.18 m, outer diameter ~1.05 m, 17 t; Fort Nelson / ex Tower of London).
Two pieces (from the user's sketch): a barrel and a slightly narrower chamber joined by a wide slotted collar; notched rims at both ends and engraved bands of leaves, arrows and spikes. Smooth bronze.
The bed is a reconstruction (the gun was fired from a timber sled and stone-weighted ramp): sleeper frame, rear stop block with a rope, chock wedge behind the barrel.
Writes res/art/CANNON_ART_dardanelles.png (barrel), _c (front) and _b (behind); python3 tools/make_dardanelles.py [preview.png]"""
import numpy as np, json, os, sys
from PIL import Image
from relief import *
from make_pumhart import woodp, colour
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
PPM = 110; LEN = 5.18; PIV = 0.9
XS0, XS1 = 18.0, 920.0                                       # the user's sketch: x pixels of the muzzle and breech end
K = LEN / (XS1 - XS0); SK = PPM * K                          # metres / sprite px per sketch pixel
def SX(u): return u / K + XS0                                # sprite-relative metres -> sketch x
def smooth(x): x = np.clip(x, 0, 1); return x * x * (3 - 2 * x)
HOOPS = [135, 228, 300, 375, 452, 655, 722, 775]            # the curved hoop lines of the sketch
def rad(u):
    x = SX(u); r = np.full_like(x, 72.0)
    r = np.where(x < 125, 82 - 10 * smooth((x - 100) / 25), r)                                          # muzzle flange, then down to the body
    r = np.where(x >= 497, 67.0, r)                                                                      # the chamber is a little narrower than the barrel
    r = np.where((x >= 497) & (x < 608), 85.0, r)                                                        # the wide joint collar
    r = np.where(x >= 608, 67.0, r)
    r = np.where(x >= 828, 67 + 14 * smooth((x - 828) / 22), r)                                           # breech flange
    for h in HOOPS: r = r + 3.2 * np.exp(-(((x - h) / 5.5) ** 4))
    r = r * (1 - 0.06 * smooth((XS0 + 10 - x) / 10)) * (1 - 0.06 * smooth((x - (XS1 - 10)) / 10))        # rounded corners at both ends
    r = r + 2.5 * np.exp(-(((x - 112) / 4) ** 2)) + 2.5 * np.exp(-(((x - 838) / 4) ** 2))               # the flange shoulders
    r = r + 3 * (np.exp(-(((x - 499) / 3) ** 4)) + np.exp(-(((x - 606) / 3) ** 4)))                       # collar edges
    return np.where((x < XS0) | (x > XS1), 0, r) * SK

def barrel():
    W, Hh = 640, 210; cy = 100; x0 = 8; xs = np.arange(W); u = (xs - x0) / PPM; ok = (u >= 0) & (u <= LEN)
    R = np.where(ok, rad(np.clip(u, 0, LEN)), 0)[None, :]; dy = np.arange(Hh)[:, None] - cy
    inside = np.clip(R - np.abs(dy) + 0.5, 0, 1) * (R > 0.5)
    cyl = np.sqrt(np.clip(R * R - dy * dy, 0, None)); S = Sculpt(W, Hh); X = lambda sx: x0 + (sx - XS0) * K * PPM
    H = cyl.copy(); Rm = (R > 0.5)
    def cutm(fn, depth, rad_=0.8):
        global H
        m = S.mask(fn); return blur(m, rad_) * depth * Rm
    # the notched rims on both flanges: a row of short grooves across the ring, like the sketch's striped ends
    for a, b in ((26, 98), (846, 912)):
        for k in range(10):
            yy = cy - 62 * SK + 4 + k * (124 * SK - 8) / 9; H = H - cutm(lambda d: d.rectangle([X(a), yy - 2.4, X(b), yy + 2.4], fill=1), 5.5)
            H = H - cutm(lambda d: d.line([(X(a), yy), (X(b), yy)], fill=1, width=1), 9, 0.45)
    # engraved spiky bands: left of the barrel (leaves), next to the collar (arrows), and on the chamber (spikes)
    def glyph(cx, y, kind):
        w = 9 * SK
        if kind == 'leaf': pts = [(cx - w, y), (cx - w * 0.2, y - 5), (cx + w, y - 3), (cx + w * 0.3, y), (cx + w, y + 3), (cx - w * 0.2, y + 5)]
        elif kind == 'arrow': pts = [(cx - w, y - 1), (cx + w * 0.2, y - 1), (cx + w * 0.2, y - 4), (cx + w, y), (cx + w * 0.2, y + 4), (cx + w * 0.2, y + 1), (cx - w, y + 1)]
        else: pts = [(cx - w * 0.8, y - 4), (cx + w, y), (cx - w * 0.8, y + 4), (cx - w * 0.3, y)]
        return pts
    for sx0, kind in ((112, 'leaf'), (465, 'arrow'), (700, 'spike')):
        for k in range(6):
            yy = cy - 58 * SK + 4 + k * (116 * SK - 8) / 5; sh = 0.85 + 0.15 * np.cos((yy - cy) / (62 * SK) * 1.2)
            pts = glyph(X(sx0), yy, kind); H = H - cutm(lambda d: d.polygon(pts, fill=1), 3.6, 0.5)
            H = H - cutm(lambda d: d.line(pts + [pts[0]], fill=1, width=1), 5, 0.4)
    # the joint collar: two columns of rectangular slots and thin grooves between them
    for a, b in ((513, 535), (570, 592)):
        for k in range(9):
            yy = cy - 70 * SK + 3 + k * (140 * SK - 6) / 8; H = H - cutm(lambda d: d.rectangle([X(a), yy - 3.2, X(b), yy + 3.2], fill=1), 6.5)
    for sx0 in (548, 557): H = H - cutm(lambda d: d.line([(X(sx0), cy - 70 * SK), (X(sx0), cy + 70 * SK)], fill=1, width=1), 7, 0.45)
    A = inside
    n1 = noise(Hh, W, 24) * 0.7 + noise(Hh, W, 7) * 0.3
    H = H + (noise(Hh, W, 4) - 0.5) * 0.12 * (inside > 0.5)                                               # cast bronze: nearly smooth
    dark = np.array([112, 72, 34], np.float32); light = np.array([186, 132, 62], np.float32)
    t = np.clip(0.55 + (n1 - 0.5) * 0.6, 0, 1)[..., None]
    base = dark * (1 - t) + light * t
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
    parts = {'dardanelles': barrel()}   # the carriage (front()/behind() below is only a placeholder bed) is made by the user
    idx = json.load(open(os.path.join(OUT, 'index.json')))
    for k, (img, meta) in parts.items():
        f = f'CANNON_ART_{k}.png'; img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART'][k] = meta; print(k, img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
