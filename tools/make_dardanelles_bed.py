"""Dardanelles Gun mount (reconstruction). The gun was a direct-fire fortress/siege piece laid almost flat (a few degrees) in a long low timber cradle, its breech wedged tight against the rear timbers.
Built like the Pumhart mount, only longer and heavier: a long thick sleeper frame under the whole barrel (its top follows the barrel's slope, the barrel sunk into it), low feet, iron straps and bolts,
and a rear stop of baulks bound with thick rope, touching the breech. Sprite units = the barrel sprite's pixels (the barrel's pivot is at PX,PY).
Writes res/art/CANNON_ART_dardanelles_c (front: the frame), _b (behind: far feet and the far sleeper) and _w (the barrel turned to its elevation, for the wiki); python3 tools/make_dardanelles_bed.py [preview.png]"""
import numpy as np, json, os, sys, math
from PIL import Image
from relief import *
from make_pumhart import woodp, colour
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
EL_DEG = 5.0; TAN = math.tan(math.radians(EL_DEG))
CW, CH = 1100, 470; PX, PY = 800, 210
SX1, SX2 = PX - 770, PX + 250; SB = PY + 190; GROUND = SB + 44; BRK = PX + 92              # frame ends, bottom of the slab, the ground, the rear stop's face (the breech end touches it)
def T(x): return PY + 26 - (PX - x) * TAN                                                  # top of the frame: it follows the barrel's slope, so the barrel sits sunk in it
def strap(S, iron, x, y1, y2, w=16):
    m = S.mask(lambda d: d.rectangle([x - w / 2, y1, x + w / 2, y2], fill=1)); S.H = np.where(m > 0.5, S.H + 6, S.H); S.A = np.maximum(S.A, m); iron[:] = np.maximum(iron, m)
    for yy in np.arange(y1 + 10, y2 - 4, 26): S.shape(lambda d: d.ellipse([x - 3.5, yy - 3.5, x + 3.5, yy + 3.5], fill=1), 26, 0.7, 'plus')
def front():
    S = Sculpt(CW, CH); iron = np.zeros((CH, CW), np.float32)
    woodp(S, [(SX1, T(SX1)), (SX2, T(SX2)), (SX2, SB), (SX1, SB)], 1.8, 22)                                                  # the long thick sleeper frame
    S.shape(lambda d: d.line([(SX1 + 6, T(SX1) + 52), (SX2 - 6, T(SX2) + 52)], fill=1, width=3), 6, 1.0, 'cut')               # the seam between its two timbers
    for x0, x1 in ((SX1 + 40, SX1 + 190), (PX - 330, PX - 180), (PX - 20, PX + 130)): woodp(S, [(x0, SB), (x1, SB), (x1, GROUND), (x0, GROUND)], 1.2, 16)   # low feet
    # the rear stop: baulks standing against the breech, bound with a thick rope
    hh = 70
    for i in range(3): woodp(S, [(BRK, T(BRK) - hh * (i + 1) + 2), (SX2, T(SX2) - hh * (i + 1) + 2), (SX2, T(SX2) - hh * i - 2), (BRK, T(BRK) - hh * i - 2)], 1.2, 18 + i)
    for x in (SX1 + 70, SX1 + 330, PX - 380, PX - 120, PX + 60): strap(S, iron, x, T(x), SB)                                # iron straps clamping the frame
    for x in (BRK + 14, SX2 - 14): strap(S, iron, x, T(x) - 3 * hh + 4, T(x), 12)                                              # and the stop
    img = colour(S, iron, None)
    tex = Image.open(os.path.join(OUT, 'ROPE_TEX.jpg')).convert('RGB'); th = 13
    tex_a = np.asarray(tex.resize((int(tex.width * th / tex.height), th)), np.float32); tw = tex_a.shape[1]; arr = np.zeros((CH, CW, 4), np.float32)
    ytop = int(T(SX2) - 3 * hh + 12)
    for yy in range(ytop, int(T(SX2)) - 6, 30):                                                                                # wraps of rope round the stop
        for x in range(BRK + 18, SX2 - 18):
            for j in range(th): arr[yy + j, x, :3] = tex_a[j, x % tw]; arr[yy + j, x, 3] = 255
            arr[yy + th, x, :] = (0, 0, 0, 70)
    img = Image.alpha_composite(img, Image.fromarray(arr.astype(np.uint8), 'RGBA'))
    return img, dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))
def behind():
    S = Sculpt(CW, CH)
    for x0, x1 in ((SX1 + 200, SX1 + 330), (PX - 150, PX - 20)): woodp(S, [(x0, SB - 6), (x1, SB - 6), (x1, GROUND - 6), (x0, GROUND - 6)], 1.0, 10)   # the far feet
    return colour(S, np.zeros((CH, CW), np.float32), None, 0.75), dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))

if __name__ == '__main__':
    parts = {'dardanelles_b': behind(), 'dardanelles_c': front()}
    idx = json.load(open(os.path.join(OUT, 'index.json')))
    for k, (img, meta) in parts.items():
        f = f'CANNON_ART_{k}.png'; img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART'][k] = meta; print(k, img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    bi = Image.open(os.path.join(OUT, 'CANNON_ART_dardanelles.png')); mb = idx['CANNON_ART']['dardanelles']
    big = Image.new('RGBA', (CW, CH)); big.paste(bi, (int(PX - mb['px']), int(PY - mb['py'])), bi); big = big.rotate(-EL_DEG, resample=Image.BICUBIC, center=(PX, PY))   # PIL turns counter-clockwise: the negative lifts the muzzle (left end)
    wf = 'CANNON_ART_dardanelles_w.png'; big.save(os.path.join(OUT, wf), optimize=True)
    idx['CANNON_ART']['dardanelles_w'] = dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND), file=wf)
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    sheet = Image.new('RGBA', (CW, CH), (125, 155, 175, 255)); sheet.alpha_composite(parts['dardanelles_b'][0]); sheet.alpha_composite(big); sheet.alpha_composite(parts['dardanelles_c'][0])
    sheet.convert('RGB').resize((CW // 2, CH // 2), Image.LANCZOS).quantize(64).save(sys.argv[1] if len(sys.argv) > 1 else '/tmp/dd_bed.png', optimize=True)
