"""Dulle Griet ("Mad Meg", Ghent, 15th c.): a forged wrought-iron bombard, 4.98 m, 32 longitudinal staves held by 61 hoops, bore 64 cm.
Side view, muzzle on the left. The wide barrel and the narrower chamber are built from rods (visible as faint long ridges, foreshortened round the curve) and shrunk-on hoops;
the surface is orange-red rust (it was red, 'the Red Devil'): bright orange scale, brown-red hollows, dark pitting, rain streaks.
Writes res/art/CANNON_ART_dulle_griet.png + index entry; python3 tools/make_dulle_griet.py"""
import numpy as np, json, os
from PIL import Image
from scipy.ndimage import gaussian_filter
from relief import blur, lit
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
PPM = 180; PIV = 0.84; W, Hh = 940, 196; CY = 98; X0 = 10
LEN, LBAR = 4.98, 3.45                                     # overall and barrel (muzzle to the chamber step), metres
RB, RC = 0.452, 0.355                                      # barrel and chamber radii (outer diameter 90.5 cm at the barrel)
DARK = np.array([92, 40, 22], np.float32); MID = np.array([172, 84, 36], np.float32); LIGHT = np.array([222, 132, 62], np.float32); SCALE = np.array([238, 168, 92], np.float32)

def layout(rng):
    """61 hoops as flat wrought bands, each its own width, height and tint; the rods show in the narrow gaps between them."""
    out = []
    for i in range(61):
        if i < 41: c = 0.10 + i * (LBAR - 0.20) / 40; pitch = (LBAR - 0.20) / 40
        else: c = LBAR + 0.17 + (i - 41) * (LEN - LBAR - 0.36) / 19; pitch = (LEN - LBAR - 0.36) / 19
        wd = pitch * rng.uniform(0.60, 0.80); ht = rng.uniform(2.6, 5.4)
        out.append((c + rng.uniform(-0.006, 0.006), wd, ht, rng.uniform(0.82, 1.14)))
    return out

def profile(hl):
    u = (np.arange(W) - X0) / PPM; r = np.where(u < LBAR, RB, RC) * PPM
    r = r + np.where(u < LBAR, np.clip((0.3 - u) / 0.3, 0, 1) * 4, 0)
    hm = np.zeros(W, np.float32); tint = np.ones(W, np.float32)
    for c, wd, ht, tn in hl:
        m = np.clip((wd / 2 - np.abs(u - c)) * PPM * 0.9 + 0.5, 0, 1); r = r + m * ht; hm = np.maximum(hm, m); tint = np.where(m > 0.5, tn, tint)
    r += np.exp(-((u - (LBAR + 0.025)) / 0.045) ** 6) * 9                                  # the shoulder ring where the barrel meets the chamber
    r += np.exp(-((u - 0.03) / 0.035) ** 6) * 6                                            # muzzle band
    tt = np.clip((u - (LEN - 0.12)) / 0.12, 0, 1); r = np.where(u > LEN - 0.12, r * np.sqrt(np.clip(1 - tt ** 2, 0, 1)), r)   # rounded breech
    r = np.where((u < 0) | (u > LEN), 0, r)
    return gaussian_filter(r, 0.5), u, hm, tint

def barrel():
    rng = np.random.default_rng(1382); r, u, hm, tint = profile(layout(rng))
    dy = np.arange(Hh)[:, None] - CY; R = np.maximum(r[None, :], 0.5)
    solid = (np.abs(dy) <= R) & (r[None, :] > 0.5)
    cyl = np.sqrt(np.clip(R * R - dy * dy, 0, None)); th = np.arcsin(np.clip(dy / R, -1, 1))         # angle round the barrel, 0 = facing the viewer
    # 32 staves: ridges between them, foreshortened because they curve away at the top and the bottom
    ph = (th * 32 / (2 * np.pi)) % 1.0; sg = np.abs(ph - 0.5) * 2; groove = np.clip(1 - sg * 3.0, 0, 1) * np.clip(np.cos(th) * 1.4, 0, 1) * 2.4
    sw = blur(rng.random((Hh, W)), 6.0) * 0.0 + (np.asarray(Image.fromarray(rng.random((Hh // 24 + 2, W // 90 + 2)).astype(np.float32), 'F').resize((W, Hh), Image.BICUBIC)) - 0.5) * 1.5
    H = cyl - groove + sw                                                                      # staves are slightly wavy and uneven where they were forge-welded
    H = H + hm[None, :] * 3.0 + (blur(rng.random((Hh, W)), 0.8) - 0.5) * 1.4 + (blur(rng.random((Hh, W)), 3.0) - 0.5) * 3.2
    H = H - (1 - hm[None, :]) * 2.2 * (groove * 0 + 1)                                    # gaps between the hoops sit lower, the rods show in them
    # lifting lugs: two forged eyes standing on top of the barrel
    H = np.where(solid, H, 0).astype(np.float32); alpha = np.clip(blur(solid.astype(np.float32), 0.7) * 1.3, 0, 1)
    def nz(sy, sx, amp=1.0):
        n = rng.random((Hh // sy + 2, W // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((W, Hh), Image.BICUBIC)) * amp
    patch = nz(26, 34) * 0.45 + nz(9, 12) * 0.35 + nz(3, 3) * 0.2
    streak = np.asarray(Image.fromarray(rng.random((6, W // 5 + 2)).astype(np.float32), 'F').resize((W, Hh), Image.BICUBIC))          # rain runs: long vertical streaks
    t = np.clip(0.5 + (patch - 0.5) * 1.1 + (streak - 0.5) * 0.5, 0, 1)[..., None]
    base = np.where(t < 0.5, DARK + (MID - DARK) * t * 2, MID + (LIGHT - MID) * (t - 0.5) * 2)
    scale = np.clip((nz(4, 4) - 0.62) * 4, 0, 1)[..., None] * np.clip(patch * 1.5 - 0.5, 0, 1)[..., None]                               # bright flaking scale
    base = base * (1 - 0.55 * scale) + SCALE * 0.55 * scale
    pit = np.clip((nz(2, 2) - 0.78) * 5, 0, 1)[..., None]; base = base * (1 - 0.5 * pit)
    base = base * tint[None, :, None]; base = base * (1 - 0.35 * (1 - hm[None, :, None]))
    img = lit(H, base.astype(np.float32), alpha, spec=0.1, amb=0.4, k=1.2, ao=1.0, shadow=0.3)
    arr = np.asarray(img, np.float32).copy(); lift = np.zeros((Hh, W), np.float32)                  # end caps: lift the rims so the gun does not look cut off
    for y in range(Hh):
        xs_ = np.nonzero(solid[y])[0]
        if len(xs_) == 0: continue
        for x in range(xs_[0], min(xs_[0] + 16, W)): lift[y, x] = max(lift[y, x], (16 - (x - xs_[0])) / 16)
        for x in range(max(xs_[-1] - 16, 0), xs_[-1] + 1): lift[y, x] = max(lift[y, x], (16 - (xs_[-1] - x)) / 16)
    lift = blur(lift, 1.2)[..., None] * 0.45; arr[..., :3] = arr[..., :3] * (1 - lift) + MID * 1.05 * lift
    img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), 'RGBA')
    return img, dict(w=W, h=Hh, px=float(X0 + PIV * LEN * PPM), py=float(CY), mx=float(X0), my=float(CY), bot=float(CY + 88))

if __name__ == '__main__':
    img, meta = barrel(); idx = json.load(open(os.path.join(OUT, 'index.json'))); f = 'CANNON_ART_dulle_griet.png'
    img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART']['dulle_griet'] = meta
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1); print(img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    bg = Image.new('RGBA', img.size, (120, 112, 100, 255)); bg.alpha_composite(img); bg.convert('RGB').quantize(64).save('/tmp/dg_b.png', optimize=True)
