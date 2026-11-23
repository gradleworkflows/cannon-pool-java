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
CW, CH = 1300, 470; PX, PY = 880, 210
SX1, SX2 = PX - 770, PX + 150; SB = PY + 190; GROUND = SB + 44; BRK = PX + 92              # frame ends, bottom of the slab, the ground, the rear stop's face (the breech end touches it)
def barrel_turned():
    bi = Image.open(os.path.join(OUT, 'CANNON_ART_dardanelles.png')); mb = json.load(open(os.path.join(OUT, 'index.json')))['CANNON_ART']['dardanelles']
    big = Image.new('RGBA', (CW, CH)); big.paste(bi, (int(PX - mb['px']), int(PY - mb['py'])), bi)
    return big.rotate(-EL_DEG, resample=Image.BICUBIC, center=(PX, PY))                # PIL turns counter-clockwise: the negative lifts the muzzle (left end)
TURNED = None
def outline():
    a = np.asarray(TURNED)[..., 3] > 128; top = np.full(CW, np.nan); bot = np.full(CW, np.nan)
    for x in range(CW):
        ys = np.nonzero(a[:, x])[0]
        if len(ys): top[x] = ys[0]; bot[x] = ys[-1]
    ok = ~np.isnan(bot); xs = np.arange(CW); bot = np.interp(xs, xs[ok], bot[ok]); top = np.interp(xs, xs[ok], top[ok]); return top, bot       # held at the ends (the barrel stops just short of the rear stop)
BOTARR = None; BX0 = BX1 = 0; SINK = 38                                                      # the barrel lies this deep in the frame: the frame is in FRONT of it and hides its underside
def T(x):
    """top of the frame: it follows the barrel's underside, SINK px above it, so the barrel lies in the frame; past the barrel's ends it keeps the slope"""
    x = float(x)
    if x < BX0: return BOTARR[BX0] - SINK + (x - BX0) * TAN
    if x > BX1: return BOTARR[BX1] - SINK + (x - BX1) * TAN
    return BOTARR[int(x)] - SINK
def strap(S, iron, x, y1, y2, w=16):
    m = S.mask(lambda d: d.rectangle([x - w / 2, y1, x + w / 2, y2], fill=1)); S.H = np.where(m > 0.5, S.H + 6, S.H); S.A = np.maximum(S.A, m); iron[:] = np.maximum(iron, m)
    for yy in np.arange(y1 + 10, y2 - 4, 26): S.shape(lambda d: d.ellipse([x - 3.5, yy - 3.5, x + 3.5, yy + 3.5], fill=1), 26, 0.7, 'plus')
def sandbags():
    """the sand recoil bed: a low bank of sandbags on the ground at the far bottom behind the carriage, stacked in staggered rows against its rear end, each a lumpy canvas pillow with tied ends and creases"""
    S = Sculpt(CW, CH); rg = np.random.default_rng(1464); BW, BH = 112, 58; base = GROUND - 10; tint = np.zeros((CH, CW), np.float32)
    for r in range(3):
        x = BRK - (BW // 2 if r % 2 else 0) + (BW // 2 if r % 2 else 0)
        xs0 = SX2 - 6; xe = CW - 8 - r * 56                                      # each row is shorter than the one below it: the bank slopes down at the back
        cx = xs0
        while cx < xe - 20:
            w = BW + rg.integers(-8, 9); h = BH + rg.integers(-3, 4); y1 = base - (r + 1) * (BH - 4) + rg.integers(-2, 3); y2 = y1 + h + 6
            xa, xb = cx, min(cx + w, xe) if (r % 2 or cx > xs0) else cx + w // 2 + 6
            if r % 2 == 1 and cx == xs0: xb = cx + w // 2 + 6
            if xb - xa < 34: break
            box = [xa, y1, xb, y2]
            S.shape(lambda d: d.rounded_rectangle(box, 17, fill=1), 22, 2.8, solid=True)                                   # the pillow
            t = S.mask(lambda d: d.rounded_rectangle(box, 17, fill=1)); tint = np.maximum(tint, t * (0.75 + 0.35 * rg.random()))
            for k in range(rg.integers(2, 4)):                                                                              # creases across the bag
                yy = rg.uniform(y1 + 10, y2 - 10); x0_ = rg.uniform(xa + 10, max(xa + 11, xb - 40)); S.shape(lambda d: d.line([(x0_, yy), (x0_ + rg.uniform(14, 34), yy + rg.uniform(-5, 5))], fill=1, width=1), 3.0, 0.6, 'cut')
            for ex in (xa + 6, xb - 6):                                                                                    # the tied-off ends: pinched with a stitched seam
                S.shape(lambda d: d.line([(ex, y1 + 6), (ex, y2 - 6)], fill=1, width=1), 4.0, 0.6, 'cut')
            cx = xb - 4
    H = S.H; A = np.clip(S.A, 0, 1); n = noise(CH, CW, 3) * 0.5 + noise(CH, CW, 9) * 0.5
    weave = (np.sin(np.arange(CW)[None, :] * 1.7) * np.sin(np.arange(CH)[:, None] * 1.7)) * 0.05                              # fine canvas weave
    sand = np.array([194, 166, 114], np.float32); dust = np.array([150, 124, 84], np.float32)
    col = (dust + (sand - dust) * np.clip(tint * (0.7 + 0.6 * n) + weave, 0, 1)[..., None])
    return lit(H + n * 0.8, col, A, spec=0.05, amb=0.5, k=1.1, ao=1.0, shadow=0.3)
def frame():
    top, bot = outline(); S = Sculpt(CW, CH); iron = np.zeros((CH, CW), np.float32)
    XN1, XN2 = PX - 80, BRK                                                                        # the notch in the frame's top for the quoin (the wedge under the breech)
    fl = lambda x: bot[int(x)] + 14 + (x - XN1) / (XN2 - XN1) * 56                                   # its floor: deeper toward the rear, so the wedge is thick there
    woodp(S, [(x, T(x)) for x in range(SX1, int(XN1), 8)] + [(XN1, T(XN1)), (XN1, fl(XN1)), (XN2, fl(XN2)), (XN2, T(XN2))] + [(x, T(x)) for x in range(int(XN2) + 8, SX2, 8)] + [(SX2, T(SX2)), (SX2, SB), (SX1, SB)], 1.8, 22)             # the long thick sleeper frame
    S.shape(lambda d: d.line([(SX1 + 6, T(SX1) + 52), (XN1 - 4, T(XN1) + 52)], fill=1, width=3), 6, 1.0, 'cut'); S.shape(lambda d: d.line([(XN2 + 4, T(XN2) + 52), (SX2 - 6, T(SX2) + 52)], fill=1, width=3), 6, 1.0, 'cut')
    for x0, x1 in ((SX1 + 40, SX1 + 190), (PX - 330, PX - 180), (PX - 20, PX + 130)): woodp(S, [(x0, SB), (x1, SB), (x1, GROUND), (x0, GROUND)], 1.2, 16)   # low feet
    # the quoin: a loose wooden wedge, thin toward the muzzle, driven under the breech; an iron-shod end with a ring to pull it out
    wp = [(x, bot[x] + 1) for x in range(int(XN1) + 3, int(XN2), 6)] + [(XN2 - 2, bot[int(XN2) - 3] + 1), (XN2 - 2, fl(XN2) - 2), (XN1 + 3, fl(XN1) - 2)]
    S2 = Sculpt(CW, CH); woodp(S2, wp, 1.6, 30)                                                                                 # drawn on its own layer: newer, paler timber, so it reads as a separate loose piece
    pl = [(XN2 - 18, bot[int(XN2) - 9] + 2), (XN2 - 2, bot[int(XN2) - 9] + 2), (XN2 - 2, fl(XN2) - 2), (XN2 - 18, fl(XN2) - 14)]
    ir2 = np.zeros((CH, CW), np.float32)
    wimg = colour(S2, ir2, None, 1.0); wa = np.asarray(wimg, np.float32).copy(); keep = (ir2[..., None] < 0.5) & (wa[..., 3:4] > 0)
    wa[..., :3] = np.where(keep, wa[..., :3] * 0.55 + np.array([222, 178, 112], np.float32) * 0.5, wa[..., :3]); wimg = Image.fromarray(np.clip(wa, 0, 255).astype(np.uint8), 'RGBA')      # pale new timber against the dark old frame
    for x in (SX1 + 70, SX1 + 330, PX - 380, PX - 120, PX + 60): 
        if not (XN1 - 10 < x < XN2 + 10): strap(S, iron, x, T(x), SB)                              # iron straps clamping the frame
    img = colour(S, iron, None); img = Image.alpha_composite(img, wimg); img = Image.alpha_composite(img, sandbags())
    return img
def front():
    """in front of the barrel: only what crosses over it, the iron hold-down straps and the rope lashing; the barrel itself stays whole, lying on top of the frame (which is behind it)"""
    top, bot = outline(); S = Sculpt(CW, CH); iron = np.zeros((CH, CW), np.float32)
    for x0 in (PX - 566, PX - 142):                                                                                            # each strap arches over the barrel's top edge and goes down its face to the frame
        yt = top[int(x0)] - 9; yb = bot[int(x0)] + 8; w = 16
        S.shape(lambda d: d.rounded_rectangle([x0 - w / 2, yt, x0 + w / 2, yb], 8, fill=1), 20, 1.0, solid=True)
        iron = np.maximum(iron, S.mask(lambda d: d.rounded_rectangle([x0 - w / 2, yt, x0 + w / 2, yb], 8, fill=1)))
        for yy in (yt + 14, (yt + yb) / 2, yb - 12): S.shape(lambda d: d.ellipse([x0 - 4, yy - 4, x0 + 4, yy + 4], fill=1), 26, 0.7, 'plus')
    img = colour(S, iron, None)
    tex = Image.open(os.path.join(OUT, 'ROPE_TEX.jpg')).convert('RGB'); th = 13
    tex_a = np.asarray(tex.resize((int(tex.width * th / tex.height), th)), np.float32); tw = tex_a.shape[1]; arr = np.zeros((CH, CW, 4), np.float32)
    xl = PX - 354; yt = top[xl] - 6                                                                                           # a thick rope lashing over the barrel beside the collar: three turns, each a slanted band across its face
    for k in range(3):
        x0 = xl + k * 17
        for y in range(int(yt) - 4, int(bot[x0] + 8)):
            sh = max(0, (y - yt)) * 0.10
            for j in range(th + 2):
                xx = int(x0 + sh + j - th / 2)
                if 0 <= xx < CW: arr[y, xx, :3] = tex_a[min(th - 1, j), (y * 2) % tw]; arr[y, xx, 3] = 255
    img = Image.alpha_composite(img, Image.fromarray(arr.astype(np.uint8), 'RGBA'))
    return img, dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))
def behind():
    S = Sculpt(CW, CH)
    for x0, x1 in ((SX1 + 200, SX1 + 330), (PX - 150, PX - 20)): woodp(S, [(x0, SB - 6), (x1, SB - 6), (x1, GROUND - 6), (x0, GROUND - 6)], 1.0, 10)   # the far feet
    return colour(S, np.zeros((CH, CW), np.float32), None, 0.75), dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))
def carriage():
    return frame(), dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))

if __name__ == '__main__':
    TURNED = barrel_turned(); a_ = np.asarray(TURNED)[..., 3] > 128; cols_ = np.nonzero(a_.any(0))[0]; BX0, BX1 = int(cols_[0]), int(cols_[-1])
    from scipy.ndimage import gaussian_filter1d
    BOTARR = gaussian_filter1d(outline()[1], 6)
    parts = {'dardanelles_b': behind(), 'dardanelles_c': front(), 'dardanelles_k': carriage()}    # order of drawing: far feet, barrel, straps + lashing (over the barrel), then the wooden carriage in front of all of them
    idx = json.load(open(os.path.join(OUT, 'index.json')))
    for k, (img, meta) in parts.items():
        f = f'CANNON_ART_{k}.png'; img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART'][k] = meta; print(k, img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    big = TURNED
    wf = 'CANNON_ART_dardanelles_w.png'; big.save(os.path.join(OUT, wf), optimize=True)
    idx['CANNON_ART']['dardanelles_w'] = dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND), file=wf)
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    sheet = Image.new('RGBA', (CW, CH), (125, 155, 175, 255)); sheet.alpha_composite(parts['dardanelles_b'][0]); sheet.alpha_composite(big); sheet.alpha_composite(parts['dardanelles_c'][0]); sheet.alpha_composite(parts['dardanelles_k'][0])
    sheet.convert('RGB').resize((CW // 2, CH // 2), Image.LANCZOS).quantize(64).save(sys.argv[1] if len(sys.argv) > 1 else '/tmp/dd_bed.png', optimize=True)
