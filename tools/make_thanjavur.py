"""The Thanjavur Cannon (Rajagopala Beerangi): a forge-welded barrel of 94 rings (wide hoops among narrow rings) with a stepped, conical breech and a thick muzzle flange, eight leaf-shaped lifting lugs
on top (two lifting rings survive), lying on three white plastered plinths. Drawn from the user's photographs; the proportions (length 7.92 m, outer diameter ~0.83 m, bore ~0.48 m) are solved from the 20-22 t weight.
python3 tools/make_thanjavur.py    -> res/art/CANNON_ART_thanjavur.png (barrel) and _k.png (plinths)"""
import numpy as np, sys, os, json, math
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_paixhans as P
from hand_carriage import Layers
HERE = os.path.dirname(os.path.abspath(__file__)); HAND = os.path.join(HERE, 'hand'); OUT = os.path.join(HERE, '..', 'res', 'art')
PPM, L, R0 = 100.0, 7.92, 0.415            # px per metre, length, outer radius (m)
W, H = 840, 128; CY = H / 2.0; XM = W - 24  # the muzzle's column (drawn muzzle-right, written muzzle-left)
BREECH = 0.31; BODY_END = L - BREECH
# breech pieces tuned in the tuner app: (radius px, length px), 100 px = 1 m
_P = [(42.8, 7), (37.0, 4), (34.1, 3), (30.6, 2), (27.1, 1), (23.5, 2), (22.0, 2), (19.0, 2), (15.8, 1), (14.5, 2)]
RINGS = []; _u = 0.0
for _r, _l in _P: _u += _l / 100; RINGS.append((_u, _r / 100))
KNOB_R = 0.145; SEAMS = [0.0] + [e for e, _ in RINGS[:-2]] + [RINGS[-2][0]]; NECK_U = RINGS[-1][0]
rng = np.random.default_rng(7)
# ---- the rings: wide and narrow bands along the body, a raised hoop under every lifting lug
lug_s = [0.95 + i * (BODY_END - 1.25 - 0.95) / 7.0 for i in range(8)]
bounds = []; s = 0.24; k = 0
while s < BODY_END - 0.04:
    bounds.append(s); s += [0.105, 0.062, 0.062][k % 3] * rng.uniform(0.9, 1.1); k += 1
print('ring boundaries', len(bounds))
def prof(s):
    if s < 0 or s > L: return 0.0
    if s < 0.045:                                                                                      # the last band at the muzzle (notched): thin, much shorter than the flange behind it
        r = 1.035 * R0; return r * (0.90 + 0.10 * s / 0.010) if s < 0.010 else r
    if s < 0.175: return 1.055 * R0
    if s < 0.24: return 0.985 * R0
    if s < BODY_END:
        r = R0 * (0.975 + 0.025 * s / BODY_END)
        for ls in lug_s:
            if abs(s - ls) < 0.045: r += 0.034
        return r
    u = s - BODY_END                                                                                   # the breech: straight (not bent) tapering rings, six low steps in a squashed-triangle envelope, then a small knob
    for ue, rr in RINGS:
        if u < ue: return rr
    return KNOB_R * math.sqrt(max(0.0, 1 - max(0.0, u - (BREECH - 0.02)) ** 2 / 0.020 ** 2)) if u > BREECH - 0.02 else KNOB_R
sil = np.zeros((H, W), bool); gr = np.zeros((H, W), np.uint8); loop = np.zeros((H, W), np.uint8)
bcol = {int(round(XM - b * PPM)) for b in bounds}
for x in range(W):
    s = (XM - (x + 0.5)) / PPM; r = prof(s) * PPM
    if x in bcol and 0.24 < s < BODY_END: r -= 0.9
    if r > 0.4: sil[int(round(CY - r)):int(round(CY + r)), x] = True
    if x in bcol and sil[:, x].any():
        rr = int(sil[:, x].sum() / 2) - 1; gr[int(CY - rr):int(CY + rr), x] = 255
for u_ in SEAMS:                                                                                 # the seams between the rings
    x = int(round(XM - (BODY_END + u_) * PPM))
    if sil[:, x].any(): rr = int(sil[:, x].sum() / 2); gr[int(CY - rr):int(CY + rr), x] = 255
Rr = 1.035 * R0 * PPM                                                                                    # the notches of the last band: thin and very deep (nearly through the band), eighteen seen on the visible half
for k in range(18):
    al = -math.pi / 2 + math.pi * (k + 0.5) / 18; yc = CY + Rr * math.sin(al); hh = max(1.2, 0.30 * (2 * math.pi * Rr / 36) * math.cos(al))
    gr[int(round(yc - hh / 2)):int(round(yc + hh / 2)) + 1, XM - 4:XM] = 255
x = int(round(XM - 0.045 * PPM)); rr = int(sil[:, x].sum() / 2) - 1; gr[int(CY - rr):int(CY + rr), x] = 255                      # the seam between the notched band and the flange
for ls in lug_s:                                                                                         # a hoop is a pair of deep seams
    for d in (-0.046, 0.046):
        x = int(round(XM - (ls + d) * PPM)); rr = int(sil[:, x].sum() / 2) - 1; gr[int(CY - rr):int(CY + rr), x] = 255
# ---- the lugs: thin leaf-shaped buds on a small flared base (thick in depth, so thin here), sunk 2 px into the barrel and drawn BEHIND it (art0); the two lifting rings stay in front
S = 4; im = Image.new('L', (W * S, H * S), 0); d = ImageDraw.Draw(im); ir = Image.new('L', (W * S, H * S), 0); dr_ = ImageDraw.Draw(ir)
def pt(s_, y_): return ((XM - s_ * PPM) * S, (CY - y_ * PPM) * S)
for i, ls in enumerate(lug_s):
    top = prof(ls) - 0.02
    bud = [(-0.07, 0.0), (-0.05, 0.03), (-0.035, 0.07), (-0.032, 0.12), (-0.022, 0.17), (-0.009, 0.21), (0.0, 0.27), (0.009, 0.21), (0.022, 0.17), (0.032, 0.12), (0.035, 0.07), (0.05, 0.03), (0.07, 0.0)]
    d.polygon([pt(ls + dx, top + dy) for dx, dy in bud] + [pt(ls + 0.07, top - 0.04), pt(ls - 0.07, top - 0.04)], fill=255)
    if i in (2, 5):
        cx, cy, rr = ls + 0.01, prof(ls) - 0.05, 0.075; x1, y1 = pt(cx + rr, cy + rr); x2, y2 = pt(cx - rr, cy - rr); dr_.ellipse([x1, y1, x2, y2], outline=255, width=int(0.014 * PPM * S))
lugm = (np.asarray(im.resize((W, H), Image.BOX))).astype(np.uint8); loop = (np.asarray(ir.resize((W, H), Image.BOX))).astype(np.uint8)
def save(a, name):
    o = np.zeros(a.shape + (4,), np.uint8); o[..., :3] = 255; o[..., 3] = (a * 255).astype(np.uint8) if a.dtype == bool else a; Image.fromarray(o).save(os.path.join(HAND, name + '.png'))
save(sil, 'thanjavur_sil'); save(gr, 'thanjavur_groove'); save(loop, 'thanjavur_loop'); save(lugm, 'thanjavur_lug')
img, meta = P.barrel_hand({'up': 0.0}, 'thanjavur'); a = np.asarray(img).astype(np.float32)
lum = (a[..., :3] @ np.array([0.30, 0.59, 0.11], np.float32))[..., None]; tint = np.array([1.02, 0.85, 0.75], np.float32)
a[..., :3] = np.clip(lum * tint * 0.80 + np.array([3, 2, 1], np.float32), 0, 255)                         # dark brown wrought iron
import polish_art as PA
img = PA.polish(Image.fromarray(a.astype(np.uint8), 'RGBA'), 'barrel', 0.55, seed=5)
lh = (lugm > 100).astype(np.float32); LH = P.blur(lh, 1.2) * 9; rgb = np.where((lugm > 100)[..., None], np.array([62.0, 52.0, 48.0], np.float32), 0).astype(np.float32)
lugimg = P.lit(LH, rgb, np.clip(P.blur(lh, 0.7) * 1.5, 0, 1), spec=0.10, amb=0.5, k=0.9)
img = Image.alpha_composite(lugimg.convert('RGBA'), img.convert('RGBA'))      # the lugs belong to the barrel: they are baked in UNDER it, so they turn with the barrel (they used to sit in the carriage layer and stayed level while the barrel was aimed)
pivot_s = L / 2.0; xp = XM - pivot_s * PPM
idx = json.load(open(os.path.join(OUT, 'index.json'))); I = idx['CANNON_ART']
I['thanjavur'] = dict(w=W, h=H, mx=float(W - XM), my=CY, px=float(W - xp), py=CY, bot=CY + 100, file='CANNON_ART_thanjavur.png')
I['thanjavur_b'] = dict(I['thanjavur'], file='CANNON_ART_thanjavur_b.png')
img.transpose(Image.FLIP_LEFT_RIGHT).save(os.path.join(OUT, 'CANNON_ART_thanjavur.png'), optimize=True); lugimg.transpose(Image.FLIP_LEFT_RIGHT).save(os.path.join(OUT, 'CANNON_ART_thanjavur_b.png'), optimize=True)
# ---- the rampart (muzzle-right, pivot at the middle of the barrel). It was set straight into an earth-and-brick barricade on the east rampart and never had a carriage; the lugs (two iron rings survive) only served to haul it into line.
# Reconstruction: a rammed-earth bank behind the barrel (behind layer, the lugs sit on it), a brick facing with a lime-plaster coping in front that holds the lower part of the barrel, and a few timber chocks
G = 1.30; PW, PH, X0, Y0 = 840, 80 + 130 + 14, 419, 80
XL, XR = -4.15, 4.12                                                                                   # the rampart's ends (the breech end left, the muzzle end right)
earth = Layers(PPM, X0, Y0, PW, PH, seed=41)
earth.poly([(XL, G), (XL, -0.30), (-3.2, -0.26), (-1.0, -0.30), (1.2, -0.24), (3.2, -0.16), (XR, 0.10), (XR, G)], 'stone', 0, 9, 0.95, 5)
for k_ in range(14):                                                                                   # clods and tufts on the earth
    ex = XL + 0.3 + k_ * 0.58 + (k_ % 3) * 0.07; earth.streak((ex, -0.30 + (k_ % 4) * 0.06), (ex + 0.22, -0.26 + (k_ % 3) * 0.08), 0.07, (74, 92, 52) if k_ % 3 == 0 else (118, 92, 62), 0.55)
earth.streak((XL, G - 0.25), (XR, G - 0.22), 0.34, (126, 98, 66), 0.5)
bk = earth.render()
K = Layers(PPM, X0, Y0, PW, PH, seed=22)
TOP = 0.12                                                                                             # the facing's top edge, a little below the axis; it dips toward the muzzle (the embrasure)
face = [(XL, G), (XL, TOP - 0.40), (XL + 0.30, TOP - 0.40), (XL + 0.30, TOP), (3.1, TOP), (3.6, TOP + 0.20), (XR, TOP + 0.26), (XR, G)]
K.poly(face, 'stone', 0, 7, 1.45, 51)
for yy in np.arange(TOP + 0.20, G - 0.02, 0.15):                                                       # brick courses
    K.groove([(XL + 0.02, yy), (XR - 0.02, yy + 0.01)], 0.007, 1.3)
rng_ = np.random.default_rng(5)
for ci, yy in enumerate(np.arange(TOP + 0.20, G - 0.15, 0.15)):                                        # the upright joints, staggered
    xx = XL + 0.12 + (0.20 if ci % 2 else 0.0)
    while xx < XR - 0.1: K.groove([(xx, yy), (xx + 0.004, yy + 0.15)], 0.006, 1.0); xx += 0.40 + rng_.random() * 0.06
K.poly([(XL, TOP - 0.01), (3.1, TOP - 0.01), (3.6, TOP + 0.19), (XR, TOP + 0.25), (XR, TOP + 0.34), (3.6, TOP + 0.28), (3.1, TOP + 0.10), (XL + 0.30, TOP + 0.10), (XL + 0.30, TOP - 0.01)], 'stone', 1, 4, 1.75, 52)  # lime-plaster coping
K.streak((XL, TOP + 0.5), (XR, TOP + 0.55), 0.55, (150, 104, 82), 0.42); K.streak((XL, G - 0.4), (XR, G - 0.35), 0.5, (140, 98, 74), 0.4)
K.streak((XL + 0.4, TOP + 0.3), (XL + 1.4, G - 0.2), 0.20, (150, 96, 74), 0.35); K.streak((0.6, TOP + 0.2), (1.3, G - 0.3), 0.28, (80, 96, 66), 0.35); K.streak((2.8, TOP + 0.35), (3.3, G - 0.1), 0.22, (92, 84, 74), 0.4)
for cx_ in (-2.6, 0.5, 2.7):                                                                           # timber chocks under the barrel
    K.poly([(cx_ - 0.30, TOP), (cx_ + 0.30, TOP), (cx_ + 0.20, TOP - 0.17), (cx_ - 0.20, TOP - 0.17)], 'wood', 2, 5, 0.85, int(cx_ * 7) + 90)
kimg = K.render()
I['thanjavur_b'] = dict(w=PW, h=PH, px=float(PW - 1 - X0), py=float(Y0), mx=float(PW - 1 - X0 - 396), my=float(Y0), bot=float(Y0 + G * PPM), file='CANNON_ART_thanjavur_b.png')
I['thanjavur_k'] = dict(I['thanjavur_b'], file='CANNON_ART_thanjavur_k.png')
bk.transpose(Image.FLIP_LEFT_RIGHT).save(os.path.join(OUT, 'CANNON_ART_thanjavur_b.png'), optimize=True); kimg.transpose(Image.FLIP_LEFT_RIGHT).save(os.path.join(OUT, 'CANNON_ART_thanjavur_k.png'), optimize=True)
json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1); print('ok G=%.3f ph=%.1f' % (G, G * 28), I['thanjavur'], I['thanjavur_k'])
cv = Image.new('RGBA', (PW, PH), (150, 170, 190, 255)); cv.alpha_composite(bk.transpose(Image.FLIP_LEFT_RIGHT)); cv.alpha_composite(img.transpose(Image.FLIP_LEFT_RIGHT), (0, Y0 - int(CY))); cv.alpha_composite(kimg.transpose(Image.FLIP_LEFT_RIGHT)); cv.convert('RGB').save('/tmp/thj_prev.png')
