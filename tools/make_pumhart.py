"""Pumhart von Steyr (1410, wrought iron, bore 820 mm, 8 t): a stave-and-hoop barrel that flares to the muzzle, with lifting lugs (Heeresgeschichtliches Museum, Vienna).
Its carriage is lost, so the bed is a reconstruction: heavy timber sleepers and cheeks held by iron straps, a rear stop, and a thick recoil rope, as in the miniature render the user supplied.
Writes res/art/CANNON_ART_pumhart.png (barrel), _c (front: near cheek and sleeper) and _b (behind: far cheek, rear stop, rope); python3 tools/make_pumhart.py [preview.png]"""
import numpy as np, json, os, sys
from PIL import Image
from relief import *
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
PPM = 150; LEN = 2.5; PIV = 0.56           # px per metre, barrel length (m), pivot at this fraction of the length from the muzzle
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
        tops.shape(lambda d: d.rectangle([xc - 9, yt - 11, xc + 9, yt - 6], fill=1), 18, 0.5, 'plus')                                  # a rectangular staple standing out in z depth is seen edge-on: a thin bar, with a stub at each end where it is fixed to the barrel
        tops.shape(lambda d: d.rectangle([xc - 9, yt - 11, xc - 5, yt + 2], fill=1), 18, 0.5, 'plus'); tops.shape(lambda d: d.rectangle([xc + 5, yt - 11, xc + 9, yt + 2], fill=1), 18, 0.5, 'plus')
        sh = tops.mask(lambda d: d.rectangle([xc - 6, yt - 5, xc + 8, yt + 3], fill=1)); H = H - blur(sh, 1.6) * 7 * (inside > 0.5)         # its shadow on the barrel under the bar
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
CW, CH = 720, 380; PX, PY = 330, 105; GROUND = 340; TOPC = 75      # TOPC: the cheek top is this far below the pivot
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
    wood(S, [PX - 190, PY + TOPC, PX + 235, GROUND - 38], 1.3, 3, 20)                                 # the near cheek: three planks
    for xx in (PX - 160, PX - 20, PX + 120, PX + 215): strap(I, xx, PY + TOPC, GROUND - 38)         # iron straps holding the planks
    I.shape(lambda d: d.rectangle([PX - 190, PY + TOPC, PX + 235, PY + TOPC + 10], fill=1), 18, 1.0, solid=True)    # an iron cap along the top edge
    for xx in np.arange(PX - 180, PX + 230, 24): I.shape(lambda d: d.ellipse([xx - 3, PY + TOPC + 2, xx + 3, PY + TOPC + 8], fill=1), 24, 0.6, 'plus')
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
    wood(S, [PX - 180, PY + TOPC - 16, PX + 250, GROUND - 52], 1.2, 3, 16)                                  # the far cheek, seen above the near one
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
