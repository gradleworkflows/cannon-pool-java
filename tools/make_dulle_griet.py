"""Dulle Griet ("Mad Meg", Ghent, 15th c.): forged wrought-iron bombard, 4.98 m, bore 64 cm, built of rods under hoops. Drawn from a photo of the real gun in Ghent:
side view, muzzle on the left. It is repainted red-orange and mostly smooth: a muzzle flange with two thin rings, a long barrel of five big bands separated by shallow seams,
a collar with small slots where the chamber screws in, the narrower chamber (about 84 % of the barrel) and a rear ring with round holes, then the flat breech.
Writes res/art/CANNON_ART_dulle_griet.png + index entry; python3 tools/make_dulle_griet.py"""
import numpy as np, json, os
from PIL import Image
from scipy.ndimage import gaussian_filter
from relief import blur, lit
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
PPM = 180; PIV = 0.84; W, Hh = 950, 196; CY = 98; X0 = 24
LEN = 4.98; RB = 0.445 * PPM; RC = 0.84 * RB                      # barrel and chamber radius in px
DARK = np.array([128, 44, 30], np.float32); MID = np.array([204, 82, 50], np.float32); LIGHT = np.array([232, 116, 76], np.float32); RUST = np.array([150, 62, 36], np.float32)
SEAMS = [(0.106, 1.5), (0.191, 1.5), (0.58, 0.7), (0.90, 0.7), (1.33, 1.6), (1.80, 0.6), (2.27, 1.6), (2.78, 1.8), (2.88, 1.2), (4.22, 0.8)]       # u in metres, strength (px of recess)
RINGS = []                                                            # thin muzzle rings: u, half width, height in px

def profile():
    u = (np.arange(W) - X0) / PPM
    # radii measured on the photo of the real gun (px at 180 px/m): the barrel is not a plain tube, it swells from the muzzle towards the chamber
    ks = [(0.0, 78.5), (0.105, 78.5), (0.108, 76.0), (0.190, 76.0), (0.193, 73.5), (0.272, 73.5), (0.275, 71.0), (1.33, 72.4), (1.42, 73.0), (2.26, 74.8), (2.34, 76.0), (2.77, 77.0), (2.95, 80.6), (3.15, 83.2), (3.35, 81.2), (3.48, 78.4), (3.50, 76.0), (3.56, 76.0), (3.563, 71.0), (3.623, 71.0), (3.626, 67.0), (3.686, 67.0), (3.689, 64.0), (3.749, 64.0), (3.752, 60.5), (4.75, 63.8), (4.78, 66.6), (5.0, 66.6)]   # each band tapers slightly and swells toward the chamber; the shoulders between them are soft
    r = np.interp(u, [k[0] for k in ks], [k[1] for k in ks]).astype(np.float32)
    wsh = np.clip(np.exp(-((u - 0.14) / 0.16) ** 4) + np.exp(-((u - 3.64) / 0.19) ** 6) + np.exp(-((u - 3.50) / 0.04) ** 2) + np.exp(-((u - 4.77) / 0.05) ** 2), 0, 1)     # the flange, the collar step and the rear ring stay crisp
    r = r * wsh + (gaussian_filter(r, 4.5) * 0.7 + r * 0.3) * (1 - wsh)                                                       # round the shoulders: the real outline is a smooth swelling curve
    for c, w, h in RINGS: r = r + np.exp(-((u - c) / w) ** 2) * h
    r = gaussian_filter(r, 0.4)
    cn = 10.0                                                                                              # the flat end faces have rounded corners: a quarter circle of this radius (px)
    for ue, sg in ((0.0, 1), (LEN, -1)):
        d = np.clip(((u - ue) * sg) * PPM, 0, cn); r = np.where(d < cn, np.maximum(r - cn + np.sqrt(np.clip(cn * cn - (cn - d) ** 2, 0, None)), 0.5), r)
    r = np.where((u < 0) | (u > LEN), 0, r)
    return r, u

def barrel():
    rng = np.random.default_rng(1382); r, u = profile()
    dy = np.arange(Hh)[:, None] - CY; R = np.maximum(r[None, :], 0.5); solid = (np.abs(dy) <= R + 0.5) & (r[None, :] > 0.5)                                                   # +0.5 so a flat band of whole-pixel radius cannot flicker between two rows
    wst = np.exp(-((u - 0.274) / 0.03) ** 2); rH = r * (1 - wst) + gaussian_filter(r, 3.5) * wst; RH = np.maximum(rH[None, :], 0.5)                       # the shading uses a softened step at the muzzle flange: in the photo it is a thin soft line, not a dark crescent
    cyl = np.sqrt(np.clip(RH * RH - dy * dy, 0, None))
    seam = np.zeros(W, np.float32)
    for c, s in SEAMS: seam += np.exp(-((u - c) / 0.007) ** 2) * s
    H = cyl - seam[None, :] + (blur(rng.random((Hh, W)), 1.0) - 0.5) * 0.7 + (blur(rng.random((Hh, W)), 5.0) - 0.5) * 1.6       # painted wrought iron: smooth, a slight hammered waver
    # slots in the collar and round holes in the rear ring, cut in
    def hole(ux, dyy, rx, ry, depth):
        nonlocal H
        X = np.arange(W)[None, :]; cx = X0 + ux * PPM
        m = (((X - cx) / rx) ** 2 + ((dy - dyy) / ry) ** 2) <= 1.0; H = np.where(m, H - depth, H); return m
    cav = np.zeros((Hh, W), bool)
    for dyy in (-41, 6, 48): cav |= hole(3.656, dyy, 3.6, 4.4, 4.0)                                          # three small round holes in the first ring (positions measured on the photo)
    for dyy in (-42, 11): cav |= hole(4.84, dyy, 4.2, 4.8, 5.0)                                             # only two in the rear ring
    H = np.where(solid, H, 0).astype(np.float32); alpha = np.clip(blur(solid.astype(np.float32), 0.7) * 1.3, 0, 1)
    def nz(sy, sx):
        n = rng.random((Hh // sy + 2, W // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((W, Hh), Image.BICUBIC))
    patch = nz(30, 40) * 0.5 + nz(10, 14) * 0.3 + nz(3, 3) * 0.2
    streak = np.asarray(Image.fromarray(rng.random((5, W // 4 + 2)).astype(np.float32), 'F').resize((W, Hh), Image.BICUBIC))               # rain runs
    t = np.clip(0.5 + (patch - 0.5) * 0.8 + (streak - 0.5) * 0.22, 0, 1)[..., None]
    base = np.where(t < 0.5, DARK + (MID - DARK) * t * 2, MID + (LIGHT - MID) * (t - 0.5) * 2)
    # paint worn thin: orange-brown rust showing through along the seams and in blotches
    sm = np.clip(blur(np.tile(seam[None, :], (Hh, 1)), 2.5) * 0.9, 0, 1) * np.clip(streak * 1.4, 0.3, 1)
    rb = np.clip((nz(5, 5) - 0.66) * 3.5, 0, 1) * np.clip(patch * 1.4 - 0.4, 0, 1); rm = np.clip(sm + rb, 0, 0.85)[..., None]
    base = base * (1 - rm) + RUST * rm
    base = base * (1 - 0.7 * blur(cav.astype(np.float32), 1.0)[..., None])
    base = base * (1 + 0.16 * np.clip((0.30 - u) / 0.05, 0, 1))[None, :, None]                                                  # the muzzle flange is as bright as the body in the photo
    img = lit(H, base.astype(np.float32), alpha, spec=0.08, amb=0.42, k=1.15, ao=0.9, shadow=0.0)
    arr = np.asarray(img, np.float32).copy(); lift = np.zeros((Hh, W), np.float32)                  # the end faces turn away from the light: lift the rims so the gun does not look cut off
    for y in range(Hh):
        xs_ = np.nonzero(solid[y])[0]
        if len(xs_) == 0: continue
        for x in range(xs_[0], min(xs_[0] + 12, W)): lift[y, x] = max(lift[y, x], (12 - (x - xs_[0])) / 12)
        for x in range(max(xs_[-1] - 12, 0), xs_[-1] + 1): lift[y, x] = max(lift[y, x], (12 - (xs_[-1] - x)) / 12)
    lift = blur(lift, 1.0)[..., None] * 0.6; arr[..., :3] = arr[..., :3] * (1 - lift) + MID * 1.05 * lift
    # perspective: the camera is level with the middle of the gun, so every ring, seam and end face bows away from the middle, most at the ends and not at all on the top and bottom edges
    import cv2
    A0 = 9.0; xc = X0 + 3.6 * PPM; xx, yy = np.meshgrid(np.arange(W, dtype=np.float32), np.arange(Hh, dtype=np.float32))      # the camera is level with the rings behind the thick band: they stay straight, the far ends bow away
    vi = np.nonzero(r > 0.5)[0]; vi0, vi1 = int(vi.min()), int(vi.max())                                   # columns off the gun use the radius of its nearest end, or a stray line is dragged out of the middle row
    xs_ = xx.copy()
    for _ in range(5):                                                                                 # the bow is a function of the SOURCE column (its own radius), so solve for it: every ring keeps a level top edge
        rloc = np.maximum(r[np.clip(np.round(xs_).astype(int), vi0, vi1)], 1.0); k = np.sqrt(np.clip(1 - ((yy - CY) / rloc) ** 2, 0, 1));       # a circular rim seen at an angle is an ellipse: its edge bows like a sqrt, steep near the top and bottom corners
        xs_ = xx - np.where(xs_ < xc, 6.5, 9.0) * (xs_ - xc) / (3.6 * PPM) * k
    mapx = xs_.astype(np.float32)
    arr8 = cv2.remap(np.clip(arr, 0, 255).astype(np.uint8), mapx, yy, cv2.INTER_LINEAR, borderMode=cv2.BORDER_CONSTANT, borderValue=(0, 0, 0, 0))
    img = Image.fromarray(arr8, 'RGBA')
    return img, dict(w=W, h=Hh, px=float(X0 + PIV * LEN * PPM), py=float(CY), mx=float(X0), my=float(CY), bot=float(CY + 88))

if __name__ == '__main__':
    img, meta = barrel(); idx = json.load(open(os.path.join(OUT, 'index.json'))); f = 'CANNON_ART_dulle_griet.png'
    img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART']['dulle_griet'] = meta
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1); print(img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    bg = Image.new('RGBA', img.size, (120, 112, 100, 255)); bg.alpha_composite(img); bg.convert('RGB').quantize(64).save('/tmp/dg_b.png', optimize=True)
