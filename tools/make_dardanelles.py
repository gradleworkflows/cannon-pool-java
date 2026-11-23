"""Dardanelles Gun (Great Turkish Bombard, 1464, cast bronze by Munir Ali, 5.18 m, outer diameter ~1.05 m, 17 t; Fort Nelson / ex Tower of London).
Two pieces (from the user's sketch): a barrel and a slightly narrower chamber joined by a wide slotted collar; notched rims at both ends and engraved bands of leaves, arrows and spikes. Smooth bronze.
The bed is a reconstruction (the gun was fired from a timber sled and stone-weighted ramp): sleeper frame, rear stop block with a rope, chock wedge behind the barrel.
Writes res/art/CANNON_ART_dardanelles.png (barrel), _c (front) and _b (behind); python3 tools/make_dardanelles.py [preview.png]"""
import numpy as np, json, os, sys
from PIL import Image, ImageDraw
from scipy.ndimage import map_coordinates
from relief import *
from make_pumhart import woodp, colour
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
PPM = 110; LEN = 5.18; PIV = 0.9
XS0, XS1 = 18.0, 920.0; XC = 552.0; CYF = 111.0              # the user's sketch: x of the muzzle and breech end, of the centre of the gun, and its axis row
K = LEN / (XS1 - XS0); SK = PPM * K                          # metres / sprite px per sketch pixel
FS = 2; FW, FH = 1000 * FS, 250 * FS                         # feature canvas: the engraving drawn flat at twice the sketch resolution, then warped onto the barrel
def smooth(x): x = np.clip(x, 0, 1); return x * x * (3 - 2 * x)
HOOPS = [147, 228, 300, 375, 452, 655, 722, 775]            # raised hoops on the barrel and chamber bodies (each has a groove on both sides)
RINGS = [62, 76, 90, 838, 850, 862]                          # the concentric rings inside each end flange
def rad(x):
    """radius in sketch px at feature x"""
    r = np.full_like(x, 69.0)
    r = np.where(x < 100, 77.0, r); r = np.where((x >= 100) & (x < 133), 77 - 8 * smooth((x - 100) / 33), r)                     # muzzle flange, then the leaf band tapering into the body
    r = np.where(x >= 497, 67.0, r)                                                                                               # the chamber is a little narrower
    r = np.where((x >= 497) & (x < 606), 81.5, r)                                                                                 # the wide joint collar
    r = np.where(x >= 606, 67.0, r)
    r = np.where((x >= 828), 67 + 10 * smooth((x - 828) / 6), r)                                                                  # breech flange
    for h in HOOPS: r = r + 3.0 * np.exp(-(((x - h) / 4.5) ** 4))
    for h in RINGS: r = r + 1.6 * np.exp(-(((x - h) / 3.0) ** 4))
    r = r + 2.0 * np.exp(-(((x - 99) / 3.0) ** 2)) + 2.0 * np.exp(-(((x - 832) / 3.0) ** 2))
    r = r * (1 - 0.05 * smooth((XS0 + 6 - x) / 6)) * (1 - 0.05 * smooth((x - (XS1 - 6)) / 6))
    return np.where((x < XS0) | (x > XS1), 0, r)

DK = [(-77, -70), (-58, -53), (-38, -27), (-7, 7), (23, 35), (53, 60), (73, 80)]                                                 # the dark blocks of the slotted strips (offsets from the axis, sketch px)
BC = [(-72, -63), (-63, -42), (-37, -30), (-14, 13), (30, 40), (44, 50), (57, 64)]                                               # the barcode strip on each flange
GLY = {                                                                                                                           # engraved motifs, tip pointing right, in sketch px
    'leaf':  [(0, -5), (8, -9), (9, -4), (17, -8), (17, -3), (26, 0), (17, 3), (17, 8), (9, 4), (8, 9), (0, 5)],
    'arrow': [(0, -2), (9, -2), (7, -7), (22, 0), (7, 7), (9, 2), (0, 2)],
    'spike': [(0, -7), (6, -7), (10, -4), (8, -8), (14, -3), (24, 0), (14, 3), (8, 8), (10, 4), (6, 7), (0, 7)]}
def feats():
    cut = Image.new('F', (FW, FH), 0); dk = Image.new('F', (FW, FH), 0); dc = ImageDraw.Draw(cut); dd = ImageDraw.Draw(dk)
    P = lambda x, y: (x * FS, (CYF + y) * FS)
    def box(d, x1, x2, y1, y2): d.rectangle([P(x1, y1), P(x2, y2)], fill=1)
    for x1, x2 in ((32, 55), (873, 905)):                                                                                         # barcode strips on the flanges
        for y1, y2 in BC: box(dd, x1, x2, y1, y2); box(dc, x1, x2, y1, y2)
    for x1, x2 in ((514, 535), (568, 592)):                                                                                       # slotted strips on the collar
        for y1, y2 in DK: box(dd, x1, x2, y1, y2); box(dc, x1, x2, y1, y2)
    for x in (514, 535, 538, 548, 552, 568, 592): dc.line([P(x, -80), P(x, 80)], fill=1, width=2)                                  # the collar's thin grooves
    for h in HOOPS: 
        for e in (-4.5, 4.5): dc.line([P(h + e, -72), P(h + e, 72)], fill=1, width=2)                                              # a groove either side of each hoop
    for x in (21, 32, 55, 99, 133, 833, 873, 905, 918): dc.line([P(x, -78), P(x, 78)], fill=1, width=2)                            # flange joints
    for x0, kind, flip, rows in ((112, 'leaf', -1, 6), (463, 'arrow', 1, 6), (700, 'spike', 1, 6)):                               # engraved bands of motifs
        th = np.linspace(-1.15, 1.15, rows)
        for t in th:
            y = 60 * np.sin(t); s = 1.05 * (0.75 + 0.25 * np.cos(t)); pts = [P(x0 + flip * gx * s - (13 * s if flip < 0 else 0), y + gy * s * (1.0 if kind != 'arrow' else 1.2)) for gx, gy in GLY[kind]]
            dc.polygon(pts, fill=0.45); dc.line(pts + [pts[0]], fill=1, width=2)
    c = np.asarray(cut, np.float32); d = np.asarray(dk, np.float32)
    return blur(c, 0.8), blur(d, 0.8)

def barrel():
    W, Hh = 640, 210; cy = 100; x0 = 8; Rn = 75.0
    col = np.arange(W)[None, :]; row = np.arange(Hh)[:, None]
    x = (col - x0) / PPM / K + XS0; dys = (row - cy) / SK                                                                           # sketch coordinates of each pixel
    f = np.clip(1 - (dys / Rn) ** 2, 0, 1); sgn = -np.clip((x - XC) / 45, -1, 1); b = 0.02 * np.abs(x - XC)
    xf = x + sgn * b * f                                                                                                              # perspective: the camera is at the middle of the gun, so every ring bulges away from it
    Rs = rad(xf) * SK; dy = row - cy
    inside = np.clip(Rs - np.abs(dy) + 0.5, 0, 1) * (Rs > 0.5)
    cyl = np.sqrt(np.clip(Rs * Rs - dy * dy, 0, None))
    cutF, dkF = feats()
    smp = lambda G: map_coordinates(G, [((CYF + dys) * FS).repeat(W, 1), (xf * FS)], order=1, mode='constant')
    cutS = smp(cutF); dkS = smp(dkF)
    H = cyl - cutS * 4.0 * (inside > 0.5)
    n1 = noise(Hh, W, 24) * 0.55 + noise(Hh, W, 9) * 0.3 + noise(Hh, W, 3) * 0.15
    H = H + (noise(Hh, W, 3) - 0.5) * 0.35 * (inside > 0.5)
    # verdigris: oxidised copper, teal-green with paler and darker patches, near-black green in the deep slots
    mid = np.array([88, 140, 126], np.float32); pale = np.array([128, 176, 158], np.float32); deep = np.array([52, 98, 90], np.float32); black = np.array([10, 42, 38], np.float32)
    t = np.clip((n1 - 0.45) * 1.5, -1, 1)[..., None]
    base = np.where(t > 0, mid * (1 - t) + pale * t, mid * (1 + t) + deep * (-t))
    base = base * (1 - np.clip(dkS, 0, 1)[..., None]) + black * np.clip(dkS, 0, 1)[..., None]
    img = lit(H, base, inside, spec=0.12, amb=0.5, k=1.0, ao=0.6)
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
