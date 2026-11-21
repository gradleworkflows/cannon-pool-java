"""Pumhart von Steyr (1410, wrought iron, bore 820 mm, 8 t): a stave-and-hoop barrel that flares to the muzzle, with lifting lugs (Heeresgeschichtliches Museum, Vienna).
Its carriage is lost, so the bed is a reconstruction: heavy timber sleepers and cheeks held by iron straps, a rear stop, and a thick recoil rope, as in the miniature render the user supplied.
Writes res/art/CANNON_ART_pumhart.png (barrel), _c (front: near cheek and sleeper) and _b (behind: far cheek, rear stop, rope); python3 tools/make_pumhart.py [preview.png]"""
import numpy as np, json, os, sys
from PIL import Image
from relief import *
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
PPM = 150; LEN = 2.5; PIV = 0.92           # px per metre, barrel length (m), pivot at this fraction of the length from the muzzle
K = LEN / 305.0                            # metres per pixel of the user's sketch (the barrel is 305 px long there, muzzle at its right end)
SK = PPM * K                               # sprite pixels per sketch pixel (1.23)
def U(xs): return (357 - xs) * K           # sketch x -> metres from the muzzle (the sprite is mirrored: muzzle on the left)
# from the sketch: muzzle teeth (u 0..0.1), flange, a straight body of many narrow hoops, a thick ring, a cone, a short collar and the narrow powder chamber
R_BODY, R_RING, R_CONE, R_COLLAR, R_CH = 62.5 * SK, 71 * SK, 54 * SK, 34 * SK, 22 * SK
U_FL, U_BODY, U_RING, U_CONE, U_COLL, U_CH = U(332), U(212), U(165), U(135), U(128), U(52)

def rad(u):
    r = np.full_like(u, R_BODY, dtype=float)
    r = np.where(u < U_FL, R_BODY + 2.5, r); r = np.where(u < U(345), R_BODY, r)      # the flange stands a little proud; only the tiny notched strip at the very end is the barrel's own diameter
    #                                                     # the muzzle flange
    r = np.where((u >= U_BODY) & (u < U_RING), R_RING, r)                                            # the thick ring
    c = np.clip((u - U_RING) / (U_CONE - U_RING), 0, 1); r = np.where((u >= U_RING) & (u < U_CONE), R_RING + (R_CONE - R_RING) * c, r)     # the cone
    r = np.where((u >= U_CONE) & (u < U_COLL), R_COLLAR, r); r = np.where(u >= U_COLL, R_CH, r)    # the collar, then the chamber
    return np.where(u > U_CH, 0, r)

HOOPS = [U(217 + i * 7.6) for i in range(16)]                                                       # the narrow hoops on the body (sketch lines)

def hook(S, cx, cy, w=17, h=34):
    """a hook seen from the side: a flat plate with a square eye, standing out of the barrel, with a shadow below it"""
    o = S.mask(lambda d: d.rounded_rectangle([cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2], 2, fill=1)); eye = S.mask(lambda d: d.rectangle([cx - 3.5, cy - h / 2 + 5, cx + 3.5, cy - h / 2 + 12], fill=1))
    sh = S.mask(lambda d: d.rounded_rectangle([cx - w / 2 + 2, cy - h / 2 + 3, cx + w / 2 + 3, cy + h / 2 + 4], 2, fill=1))
    return o, eye, sh

def barrel():
    W, Hh = 420, 270; cy = 146; x0 = 8; xs = np.arange(W); u = (xs - x0) / PPM; ok = (u >= 0) & (u <= LEN)
    r = np.where(ok, rad(np.clip(u, 0, LEN)), 0); dy = np.arange(Hh)[:, None] - cy; R = r[None, :]
    inside = np.clip(R - np.abs(dy) + 0.5, 0, 1) * (R > 0.5)
    tz = (u < U(345))[None, :] & ok[None, :]; pitch = 13 * SK                                      # the muzzle end ring: a straight edge, with notches engraved in it (not cut out)
    cyl = np.sqrt(np.clip(R * R - dy * dy, 0, None)); S = Sculpt(W, Hh); X = lambda uu: x0 + uu * PPM
    H = cyl.copy()
    hm = np.zeros(W)
    for h0 in HOOPS: hm += np.exp(-(((u - h0 + 0.012) / 0.016) ** 6))                                     # narrow raised hoops with a groove between each
    H += np.clip(hm, 0, 1)[None, :] * 5.5 * (R > 0.5)
    for a, b, hh in ((0.0, U_FL, 3.5), (U_FL, U_FL + 0.0, 0), (U_BODY, U_RING, 2.0)):                       # flange and the thick ring are plain bands with a bevel at each end
        m = ((u >= a) & (u < b)).astype(np.float32); H += blur(m[None, :] * np.ones((Hh, 1), np.float32), 1.0) * hh * (R > 0.5)
    for ux in (U_RING, U_BODY, U_FL, U_CONE): H += np.exp(-(((u - ux) / 0.012) ** 2))[None, :] * 2.5 * (R > 0.5)       # a bead where each part meets the next
    for k in range(9):                                                                               # the engraved notches: short grooves across the ring, evenly spaced
        yy = cy - R_BODY + 8 + k * (2 * R_BODY - 16) / 8; nm = S.mask(lambda d: d.rectangle([X(0.012), yy - 2.5, X(U(345) - 0.004), yy + 2.5], fill=1)); H = H - blur(nm, 0.8) * 6 * (R > 0.5)
        gm = S.mask(lambda d: d.line([(X(0.012), yy), (X(U(345) - 0.004), yy)], fill=1, width=1)); H = H - blur(gm, 0.45) * 16 * (R > 0.5)      # a very thin, deep groove down the middle of each notch
    # the hooks (the small rectangles with a square in them): near the muzzle on the body, two on the thick ring (one near the top), one on the collar, and a small ring edge on the top line
    marks = [(U(313), -7 * SK, 'body'), (U(174.5), -4 * SK, 'ring'), (U(114), -13.5 * SK, 'collar')]      # positions from the user's red marks
    hookm = np.zeros((Hh, W), np.float32)
    for uu, off, _ in marks:
        o, eye, sh = hook(S, X(uu), cy + off); H -= blur(sh, 2.2) * 6 * (1 - blur(o, 1)); H = H * (1 - blur(o, 0.8)) + blur(o, 0.8) * (cyl + 9)           # the back plate, like a coat hook's
        H = H - blur(np.roll(np.roll(eye, 5, 0), 3, 1), 1.3) * 6 * (1 - blur(eye, 0.7)) * blur(o, 0.8); H = H + blur(eye, 0.6) * 15      # the peg stands out toward the viewer (its square end), with its shadow on the plate
        hookm = np.maximum(hookm, blur(o, 0.8))
    # the hooks on the top line are seen more from the side: a short stem standing out of the barrel and a long curved arm, like a coat hook in profile
    tops = Sculpt(W, Hh)
    for uu, rt in ((U(297.5), R_BODY), (U(175), R_RING)):
        xc = X(uu); yt = cy - rt
        tops.shape(lambda d: d.rounded_rectangle([xc - 11, yt - 3, xc + 6, yt + 9], 2, fill=1), 14, 0.8, 'plus')                         # the base plate, fixed to the barrel
        tops.shape(lambda d: d.rectangle([xc - 2, yt - 12, xc + 2, yt + 1], fill=1), 20, 0.5, 'plus')                                      # seen edge-on in z depth the top hook is only a thin upright line standing on the top edge
        tops.shape(lambda d: d.rectangle([xc - 4, yt - 2, xc + 4, yt + 2], fill=1), 14, 0.5, 'plus')                                      # with a small foot where it is fixed
        sh = tops.mask(lambda d: d.rectangle([xc + 1, yt - 4, xc + 5, yt + 4], fill=1)); H = H - blur(sh, 1.2) * 5 * (inside > 0.5)         # and a little shadow beside it on the barrel
    lm = np.clip(tops.A, 0, 1); tm = np.clip(blur((tops.H > 1.5).astype(np.float32), 0.6) * 1.4, 0, 1)
    H = np.maximum(H, tops.H + np.where(tops.H > 1.5, cyl.max() * 0.0 + 0, 0) + 40 * (tm > 0.3)) if False else H + tops.H * 2.0 * (tm > 0.2)
    A = np.clip(np.maximum(inside, tm), 0, 1)
    n1 = noise(Hh, W, 6) * 0.6 + noise(Hh, W, 20) * 0.4; H = H + (noise(Hh, W, 3) - 0.5) * 1.4 * (inside > 0.5)
    hoopm = np.clip(hm, 0, 1)
    dark = np.array([58, 60, 66], np.float32); light = np.array([92, 95, 102], np.float32); steel = np.array([84, 88, 96], np.float32)     # wrought iron: blue-grey, hammer-scaled, no rust
    t = np.clip((n1 - 0.3) * 1.6, 0, 1)[..., None]
    base = dark * (1 - t) + light * t
    base = base * (1 - 0.3 * hoopm[None, :, None]) + steel * 0.3 * hoopm[None, :, None]
    base = base * (1 - 0.6 * hookm[..., None]) + np.array([118, 122, 132], np.float32) * 0.6 * hookm[..., None]          # the hooks are forged plates: a lighter metal that stands out
    img = lit(H, base, A, spec=0.16, amb=0.42, k=1.1)
    return img, dict(w=W, h=Hh, px=float(x0 + PIV * LEN * PPM), py=float(cy), mx=float(x0), my=float(cy), bot=float(cy + 90))

# ---------------------------------------------------------------- the reconstructed bed
CW, CH = 520, 280; PX, PY = 360, 105; TOPC = 75      # TOPC: the cheek top is this far below the pivot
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
    rp = np.array([206, 178, 118], np.float32)[None, None, :] * (0.8 + 0.4 * n[..., None]) * tint
    b = np.where(iron_mask[..., None] > 0.5, fe, wd)
    if rope_mask is not None: b = np.where(rope_mask[..., None] > 0.5, rp, b)
    return lit(H, b, A, spec=0.12, amb=0.42, k=1.0)

def twisted(S, box, turns=4, wid=14):
    """a thick twisted rope bound round a block: horizontal bands with the lay of the strands cut across each"""
    x1, y1, x2, y2 = box
    for i in range(turns):
        yy = y1 + i * (y2 - y1 - wid) / max(1, turns - 1)
        S.shape(lambda d: d.rounded_rectangle([x1, yy, x2, yy + wid], wid // 2, fill=1), 18, 2.2, solid=True)
        for xx in np.arange(x1 + 4, x2 - 6, 6): S.shape(lambda d: d.line([(xx, yy + 2), (xx + 4, yy + wid - 2)], fill=1, width=1), 3, 0.5, 'cut')

def woodp(S, pts, grain=1, h=18):
    S.shape(lambda d: d.polygon(pts, fill=1), h, 2.2, solid=True)
    xs = [q[0] for q in pts]; ys = [q[1] for q in pts]; x1, x2, y1, y2 = min(xs), max(xs), min(ys), max(ys)
    for _ in range(int((x2 - x1) * (y2 - y1) / 700 * grain)):
        gx = rng.uniform(x1 + 4, x2 - 30); gy = rng.uniform(y1 + 3, y2 - 3); L_ = rng.uniform(14, 60)
        S.shape(lambda d: d.line([(gx, gy), (gx + L_, gy + rng.uniform(-1.5, 1.5))], fill=1, width=1), 2.2, 0.5, 'cut')

# the user's second carriage sketch: a level timber frame, thick under the barrel body and stepping down by a slope to a thinner rear part; a low foot flush with each end; a metal strap hook on each
# end (they hold the side of the frame to the plank behind it, out of view); the rear block on the thin part against the chamber, with a thick rope bound round it
SX1, SX2 = PX - 320, PX + 120
TOP_HI = PY - 15; TOP_LO = TOP_HI + 43; SLAB_BOT = TOP_HI + 96; GROUND = SLAB_BOT + 32; ST1, ST2 = PX - 135, PX - 85      # the barrel (breech pivot, 25 deg) rests on the shoulder of the thick part
BX1 = PX + 30
def front():
    S = Sculpt(CW, CH)
    woodp(S, [(SX1, TOP_HI), (ST1, TOP_HI), (ST2, TOP_LO), (SX2, TOP_LO), (SX2, SLAB_BOT), (SX1, SLAB_BOT)], 1.4, 20)                      # the frame
    woodp(S, [(SX1, SLAB_BOT), (SX1 + 55, SLAB_BOT), (SX1 + 55, GROUND), (SX1, GROUND)], 1.0, 14); woodp(S, [(SX2 - 55, SLAB_BOT), (SX2, SLAB_BOT), (SX2, GROUND), (SX2 - 55, GROUND)], 1.0, 14)   # the feet
    woodp(S, [(BX1, TOP_LO - 43), (SX2, TOP_LO - 43), (SX2, TOP_LO), (BX1, TOP_LO)], 1.0, 16)                                                # the rear block
    iron = np.zeros((CH, CW), np.float32)
    def bar(xc, y1, y2, w):
        m = S.mask(lambda d: d.rectangle([xc - w / 2, y1, xc + w / 2, y2], fill=1)); S.H = np.where(m > 0.5, S.H + 6, S.H); S.A = np.maximum(S.A, m)
        for yy in (y1 + 5, y2 - 5): S.shape(lambda d: d.ellipse([xc - 2, yy - 2, xc + 2, yy + 2], fill=1), 3, 0.7, 'plus')
        return m
    iron = np.maximum(iron, bar(SX1 + 28, TOP_HI + 40, TOP_HI + 83, 10))                                                                       # plain flat metal bars on the side of the frame, nothing more
    iron = np.maximum(iron, bar(SX2 - 25, TOP_LO + 11, TOP_LO + 35, 9))
    img = colour(S, iron, None); bt = TOP_LO - 43
    tex = Image.open(os.path.join(OUT, 'ROPE_TEX.jpg')).convert('RGB')                                                                    # the ships' own rope texture, as on the shrouds
    def rope_path(pts, th=11, rc=8):
        """one continuous rope: the texture runs along the path and bends round the corners (no cut and paste of straight pieces)"""
        P = [np.array(q, float) for q in pts]; path = [P[0]]
        for i in range(1, len(P) - 1):                                                                                                           # round each corner
            a_, b_, c_ = P[i - 1], P[i], P[i + 1]; u = (a_ - b_) / np.linalg.norm(a_ - b_); v = (c_ - b_) / np.linalg.norm(c_ - b_); p1 = b_ + u * rc; p2 = b_ + v * rc
            path.append(p1)
            for tt in np.linspace(0, 1, 10)[1:-1]: path.append((1 - tt) ** 2 * p1 + 2 * tt * (1 - tt) * b_ + tt * tt * p2)
            path.append(p2)
        path.append(P[-1]); path = np.array(path); seg = np.linalg.norm(np.diff(path, axis=0), axis=1); arc = np.concatenate([[0], np.cumsum(seg)])
        tex_a = np.asarray(tex.resize((int(tex.width * th / tex.height), th)), np.float32); tw = tex_a.shape[1]
        L = np.arange(0, arc[-1], 0.4); cx = np.interp(L, arc, path[:, 0]); cy = np.interp(L, arc, path[:, 1]); tx = np.gradient(cx); ty = np.gradient(cy); n = np.hypot(tx, ty) + 1e-9; nx, ny = -ty / n, tx / n
        arr = np.asarray(img).astype(np.float32); sh = np.zeros(arr.shape[:2], np.float32)
        for k in range(len(L)):
            for j in range(th):
                o = j - th / 2 + 0.5; x = int(round(cx[k] + nx[k] * o)); y = int(round(cy[k] + ny[k] * o)); e = np.sin((j + 0.5) / th * np.pi) ** 0.5
                if 0 <= x < CW and 0 <= y < CH:
                    col = tex_a[j, int(L[k]) % tw]; arr[y, x, :3] = col; arr[y, x, 3] = 255
                    if 0 <= y + 2 < CH and 0 <= x + 2 < CW: sh[y + 2, x + 2] = max(sh[y + 2, x + 2], e)
        base = np.asarray(img).astype(np.float32); m = (arr[..., 3] > 0) & (np.abs(arr[..., :3] - base[..., :3]).sum(-1) > 0) | (arr[..., 3] > base[..., 3])
        out = arr.copy(); dark = (sh > 0) & ~m & (base[..., 3] > 0); out[dark, :3] = out[dark, :3] * 0.62
        return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGBA')
    img = rope_path([(BX1 - 5.5, TOP_LO), (BX1 - 5.5, bt - 5.5), (SX2 + 5.5, bt - 5.5), (SX2 + 5.5, TOP_LO)])                           # the rope goes round the block, outside it, touching but not over it (its far stretch is behind the block)
    return img, dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))

def behind():
    S = Sculpt(CW, CH)
    woodp(S, [(SX1 + 70, SLAB_BOT - 6), (SX1 + 120, SLAB_BOT - 6), (SX1 + 120, GROUND - 6), (SX1 + 70, GROUND - 6)], 1.0, 10); woodp(S, [(SX2 - 120, SLAB_BOT - 6), (SX2 - 70, SLAB_BOT - 6), (SX2 - 70, GROUND - 6), (SX2 - 120, GROUND - 6)], 1.0, 10)
    return colour(S, np.zeros((CH, CW), np.float32), None, 0.75), dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX - 200), my=float(PY), bot=float(GROUND))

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
