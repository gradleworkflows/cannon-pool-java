"""Dardanelles Gun carriage (reconstruction; the gun had no wheeled carriage: it lay on heavy timber beds at the Dardanelles forts with a huge timber recoil bed behind to take the shock).
Elevated at 40 deg: a long inclined bed beam under the barrel standing on cribbing (stacked baulks, a staircase wedge), laid on ground sleepers; a tall wall of baulks behind the breech (the recoil bed)
with raking braces; iron straps and bolts; a near cheek along the barrel. Sprite units = the barrel sprite's pixels (the barrel's pivot is at PX,PY).
Writes res/art/CANNON_ART_dardanelles_b.png (behind the barrel) and _c (in front); python3 tools/make_dardanelles_bed.py [preview.png]"""
import numpy as np, json, os, sys, math
from PIL import Image
from relief import *
from make_pumhart import woodp, colour
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
CW, CH = 1060, 620; PX, PY = 650, 380; GROUND = PY + 190; EL = math.radians(40)
AX = (-math.cos(EL), -math.sin(EL)); NR = (-math.sin(EL), math.cos(EL))
def P(s, o): return (PX + s * AX[0] + o * NR[0], PY + s * AX[1] + o * NR[1])
O_TOP, O_BOT = 72, 152; S_REAR, S_FRONT = -120, 560; LAY = 46
def xb(y):                                                                       # x of the beam's lower edge at height y
    (x1, y1), (x2, y2) = P(S_REAR, O_BOT), P(S_FRONT, O_BOT); return x2 + (y - y2) * (x1 - x2) / (y1 - y2)
RX1, RX2 = PX + 112, PX + 340; WALL_TOP = GROUND - 5 * LAY

def iron_strap(S, iron, pts):
    m = S.mask(lambda d: d.polygon(pts, fill=1)); S.H = np.where(m > 0.5, S.H + 6, S.H); S.A = np.maximum(S.A, m); iron[:] = np.maximum(iron, m)
    cx = sum(p[0] for p in pts) / len(pts); cy = sum(p[1] for p in pts) / len(pts)
    return cx, cy
def bolts(S, pts):
    for x, y in pts: S.shape(lambda d: d.ellipse([x - 3, y - 3, x + 3, y + 3], fill=1), 10, 0.9, 'plus')

def behind():
    S = Sculpt(CW, CH); iron = np.zeros((CH, CW), np.float32)
    # ground sleepers and the staircase of cribbing under the beam
    k = 0; yb = GROUND
    while yb - LAY > P(S_FRONT, O_BOT)[1] - 4:
        yt = yb - LAY; x0 = 96 + (12 if k % 2 else 0); x1 = (PX + 340 if k == 0 else xb(yt) + 34)
        woodp(S, [(x0, yt + 2), (x1, yt + 2), (x1, yb - 2), (x0, yb - 2)], 1.4, 18); yb = yt; k += 1
    # the bed beam: a thick timber parallel to the barrel, with a cap plank
    woodp(S, [P(S_REAR, O_TOP), P(S_FRONT, O_TOP), P(S_FRONT, O_BOT), P(S_REAR, O_BOT)], 1.6, 22)
    S.shape(lambda d: d.line([P(S_REAR + 4, 112), P(S_FRONT - 4, 112)], fill=1, width=3), 6, 1.0, 'cut')                     # the seam between the two planks of the beam
    for s0 in (10, 250, 470): iron_strap(S, iron, [P(s0 - 8, O_TOP - 2), P(s0 + 8, O_TOP - 2), P(s0 + 8, O_BOT + 2), P(s0 - 8, O_BOT + 2)]); bolts(S, [P(s0, o) for o in (O_TOP + 12, 112, O_BOT - 12)])
    # the recoil bed: a wall of baulks behind the breech, with raking braces
    for j in range(5):
        yt = GROUND - (j + 1) * LAY; xa = RX1 + (10 if j % 2 else 0); woodp(S, [(xa, yt + 2), (RX2, yt + 2), (RX2, yt + LAY - 2), (xa, yt + LAY - 2)], 1.5, 20)
    woodp(S, [(RX1 + 10, WALL_TOP - 2), (RX2 - 10, WALL_TOP - 2), (RX2 - 30, WALL_TOP - 40), (RX1 + 30, WALL_TOP - 34)], 1.0, 22)           # a sloped cap baulk
    for x0 in (RX2 - 30, RX2 - 110): woodp(S, [(x0, WALL_TOP - 20), (x0 + 36, WALL_TOP - 20), (x0 + 200, GROUND), (x0 + 164, GROUND)], 1.0, 18)  # the raking braces
    for x in (RX1 + 36, RX2 - 36): iron_strap(S, iron, [(x - 8, WALL_TOP - 36), (x + 8, WALL_TOP - 36), (x + 8, GROUND), (x - 8, GROUND)]); bolts(S, [(x, y) for y in range(WALL_TOP - 14, GROUND, 46)])
    return colour(S, iron, None), dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))

def front():
    S = Sculpt(CW, CH); iron = np.zeros((CH, CW), np.float32)
    ch0, ch1 = 36, O_TOP + 2                                                                                               # the near cheek: a side timber along the beam, rising round the barrel's underside
    woodp(S, [P(-100, ch0), P(440, ch0), P(470, ch0 + 16), P(470, ch1), P(-100, ch1)], 1.2, 24)
    for s0 in (10, 250, 420): iron_strap(S, iron, [P(s0 - 7, ch0 - 2), P(s0 + 7, ch0 - 2), P(s0 + 7, ch1), P(s0 - 7, ch1)]); bolts(S, [P(s0, o) for o in (ch0 + 10, ch1 - 8)])
    return colour(S, iron, None), dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))

if __name__ == '__main__':
    parts = {'dardanelles_b': behind(), 'dardanelles_c': front()}
    idx = json.load(open(os.path.join(OUT, 'index.json')))
    for k, (img, meta) in parts.items():
        f = f'CANNON_ART_{k}.png'; img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART'][k] = meta; print(k, img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    # preview: the barrel drawn at 40 deg between the two parts
    bi = Image.open(os.path.join(OUT, 'CANNON_ART_dardanelles.png')); mb = idx['CANNON_ART']['dardanelles']
    ox, oy = int(PX - mb['px']), int(PY - mb['py']); big = Image.new('RGBA', (CW, CH)); big.paste(bi, (ox, oy), bi); big = big.rotate(-40, resample=Image.BICUBIC, center=(PX, PY))   # PIL turns counter-clockwise: -40 lifts the muzzle (left end)
    wk = big.copy(); wf = 'CANNON_ART_dardanelles_w.png'; wk.save(os.path.join(OUT, wf), optimize=True)                    # the barrel turned 40 deg on the bed's canvas, for the wiki picture (it draws sprites unrotated)
    idx['CANNON_ART']['dardanelles_w'] = dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND), file=wf); json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    sheet = Image.new('RGBA', (CW, CH), (125, 155, 175, 255)); sheet.alpha_composite(parts['dardanelles_b'][0]); sheet.alpha_composite(big); sheet.alpha_composite(parts['dardanelles_c'][0])
    sheet.convert('RGB').resize((CW // 2, CH // 2), Image.LANCZOS).quantize(64).save(sys.argv[1] if len(sys.argv) > 1 else '/tmp/dd_bed.png', optimize=True)
