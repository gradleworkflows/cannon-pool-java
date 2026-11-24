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
BREECH = 0.40; BODY_END = L - BREECH
rng = np.random.default_rng(7)
# ---- the rings: wide and narrow bands along the body, a raised hoop under every lifting lug
lug_s = [0.95 + i * (BODY_END - 1.25 - 0.95) / 7.0 for i in range(8)]
bounds = []; s = 0.29; k = 0
while s < BODY_END - 0.04:
    bounds.append(s); s += [0.105, 0.062, 0.062][k % 3] * rng.uniform(0.9, 1.1); k += 1
print('ring boundaries', len(bounds))
def prof(s):
    if s < 0 or s > L: return 0.0
    if s < 0.09:                                                                                       # the new last band at the muzzle (notched), a little shorter than the flange behind it
        r = 1.035 * R0; return r * (0.90 + 0.10 * s / 0.012) if s < 0.012 else r
    if s < 0.22: return 1.055 * R0
    if s < 0.29: return 0.985 * R0
    if s < BODY_END:
        r = R0 * (0.975 + 0.025 * s / BODY_END)
        for ls in lug_s:
            if abs(s - ls) < 0.045: r += 0.034
        return r
    u = s - BODY_END                                                                                   # the breech: only a small pronunciation, a flange, four low steps and a small knob
    if u < 0.07: return 1.025 * R0
    u -= 0.07
    if u < 0.20: return R0 * [0.98, 0.95, 0.91, 0.86][min(3, int(u / 0.05))]
    u -= 0.20
    if u < 0.03: return 0.55 * R0
    u -= 0.03; kn = 0.50 * R0; return kn * math.sqrt(max(0.0, 1 - max(0.0, u - 0.06) ** 2 / 0.040 ** 2)) if u > 0.06 else kn
sil = np.zeros((H, W), bool); gr = np.zeros((H, W), np.uint8); loop = np.zeros((H, W), np.uint8)
bcol = {int(round(XM - b * PPM)) for b in bounds}
for x in range(W):
    s = (XM - (x + 0.5)) / PPM; r = prof(s) * PPM
    if x in bcol and 0.29 < s < BODY_END: r -= 0.9
    if r > 0.4: sil[int(round(CY - r)):int(round(CY + r)), x] = True
    if x in bcol and sil[:, x].any():
        rr = int(sil[:, x].sum() / 2) - 1; gr[int(CY - rr):int(CY + rr), x] = 255
for u_ in range(0, 5):                                                                                 # the low steps of the breech
    x = int(round(XM - (BODY_END + 0.07 + u_ * 0.05) * PPM)); 
    if sil[:, x].any(): rr = int(sil[:, x].sum() / 2); gr[int(CY - rr):int(CY + rr), x] = 255
Rr = 1.035 * R0 * PPM                                                                                    # the notches of the last band: thin and very deep (nearly through the band), eighteen seen on the visible half
for k in range(18):
    al = -math.pi / 2 + math.pi * (k + 0.5) / 18; yc = CY + Rr * math.sin(al); hh = max(1.2, 0.30 * (2 * math.pi * Rr / 36) * math.cos(al))
    gr[int(round(yc - hh / 2)):int(round(yc + hh / 2)) + 1, XM - 9:XM] = 255
x = int(round(XM - 0.09 * PPM)); rr = int(sil[:, x].sum() / 2) - 1; gr[int(CY - rr):int(CY + rr), x] = 255                      # the seam between the notched band and the flange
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
pivot_s = L / 2.0; xp = XM - pivot_s * PPM
idx = json.load(open(os.path.join(OUT, 'index.json'))); I = idx['CANNON_ART']
I['thanjavur'] = dict(w=W, h=H, mx=float(W - XM), my=CY, px=float(W - xp), py=CY, bot=CY + 100, file='CANNON_ART_thanjavur.png')
I['thanjavur_b'] = dict(I['thanjavur'], file='CANNON_ART_thanjavur_b.png')
img.transpose(Image.FLIP_LEFT_RIGHT).save(os.path.join(OUT, 'CANNON_ART_thanjavur.png'), optimize=True); lugimg.transpose(Image.FLIP_LEFT_RIGHT).save(os.path.join(OUT, 'CANNON_ART_thanjavur_b.png'), optimize=True)
# ---- the three white plastered plinths (muzzle-right, pivot at the middle of the barrel; the ground G below)
G = R0 * 0.93 + 0.95; PW, PH, X0, Y0 = 840, 176, 420, 24
K = Layers(PPM, X0, Y0, PW, PH, seed=21)
for c_s in (0.95, 3.7, 6.8):
    cx = pivot_s - c_s; top = R0 * 0.93
    K.poly([(cx - 0.55, top), (cx + 0.55, top), (cx + 0.60, G - 0.30), (cx + 0.72, G - 0.30), (cx + 0.72, G), (cx - 0.72, G), (cx - 0.72, G - 0.30), (cx - 0.60, G - 0.30)], 'stone', 0, 6, 1.55, int(c_s * 10) + 30)
    for yy in (top + 0.24, top + 0.47):                                                                    # faint brick courses
        K.groove([(cx - 0.56, yy), (cx + 0.58, yy + 0.01)], 0.006, 1.2)
    K.streak((cx + 0.30, top + 0.02), (cx + 0.34, top + 0.45), 0.10, (96, 90, 78), 0.45); K.streak((cx - 0.40, top + 0.30), (cx - 0.38, G - 0.05), 0.12, (88, 100, 70), 0.35)
    K.streak((cx - 0.60, G - 0.32), (cx + 0.60, G - 0.32), 0.05, (100, 94, 84), 0.5); K.streak((cx + 0.5, G - 0.2), (cx + 0.7, G - 0.02), 0.09, (150, 96, 74), 0.5)
kimg = K.render(); I['thanjavur_k'] = dict(w=PW, h=PH, px=float(PW - 1 - X0), py=float(Y0), mx=0.0, my=float(Y0), bot=float(Y0 + G * PPM), file='CANNON_ART_thanjavur_k.png')
kimg.transpose(Image.FLIP_LEFT_RIGHT).save(os.path.join(OUT, 'CANNON_ART_thanjavur_k.png'), optimize=True)
json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1); print('ok G=%.3f ph=%.1f' % (G, G * 28), I['thanjavur'], I['thanjavur_k'])
bg = Image.new('RGBA', (W, H + PH), (150, 170, 190, 255)); b2 = img.transpose(Image.FLIP_LEFT_RIGHT); k2 = kimg.transpose(Image.FLIP_LEFT_RIGHT)
cv = Image.new('RGBA', (W, 330), (150, 170, 190, 255)); cv.alpha_composite(lugimg.transpose(Image.FLIP_LEFT_RIGHT), (0, 20)); cv.alpha_composite(b2, (0, 20)); cv.alpha_composite(k2, (int(W - xp) - (PW - 1 - X0), 20 + int(CY) - Y0)); cv.convert('RGB').save('/tmp/thj_prev.png')
