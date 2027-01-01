#!/usr/bin/env python3
"""The culverin pictures (CANNON_ART gun_culverin = the barrel alone, culverin = barrel on its ship truck carriage), redrawn as a true culverin (not a demi-culverin): bore about 5.5 in,
length 25-32 bores, so the gun is long and slender (about 13.5 : 1 overall).  Cast bronze, Tudor/Elizabethan style: cascabel, base ring, a thick first reinforce with a reinforce ring, a slimmer second reinforce
with its ring, a long tapering chase and a muzzle astragal with the muzzle swell; the two trunnions sit at the forward end of the first reinforce with a pair of dolphins (lifting handles) above them.
The barrel is a body of revolution from a measured-style profile, lit per pixel like round metal.  python3 -I tools/make_culverin.py"""
import sys, os, json, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
import furnlib as F
import make_cannon_art as M
R0 = M.R
# t = 0 at the breech (cascabel), 1 at the muzzle; radius relative to the base ring
PROF = [(0.0075, 0.000), (0.0077, 0.066), (0.0085, 0.130), (0.0096, 0.189), (0.0112, 0.240), (0.0131, 0.283), (0.0153, 0.314), (0.0177, 0.333), (0.0201, 0.340), (0.0226, 0.333), (0.0249, 0.314), (0.0271, 0.283), (0.0290, 0.240), (0.0306, 0.220), (0.0318, 0.220), (0.0325, 0.220), (0.0327, 0.220), (0.040, 0.22), (0.042, 0.30), (0.045, 0.30), (0.047, 0.22), (0.050, 0.22), (0.052, 0.50), (0.054, 0.80), (0.058, 0.93), (0.064, 0.985), (0.070, 1.0), (0.098, 1.0), (0.104, 0.95), (0.112, 0.93),
        (0.370, 0.86), (0.374, 0.905), (0.384, 0.905), (0.388, 0.85), (0.600, 0.78), (0.604, 0.83), (0.614, 0.83), (0.618, 0.775), (0.925, 0.645), (0.930, 0.69), (0.938, 0.69), (0.943, 0.625), (0.962, 0.615), (0.966, 0.66), (0.972, 0.745), (0.990, 0.765), (0.997, 0.735), (1.000, 0.60)]
BEADS = (0.070, 0.097); BEADS2 = (0.972, 0.995)                                                                                                                  # the beaded (twisted) moulding on the base ring, as in the 1592 engraving
def noise(H, W, sc, seed):
    r = np.random.default_rng(seed); n = r.random((int(H / sc) + 3, int(W / sc) + 3)).astype(np.float32)
    return np.asarray(Image.fromarray((n * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC), np.float32) / 255
def bronze_barrel(W, H, cy, half, seed=3, tr=None, dolphins=False, sc=6):
    """a lit body of revolution; returns (RGBA image, top-edge y for each column)."""
    x = np.arange(W); t = x / (W - 1); ts = [a for a, _ in PROF]; rs = [b for _, b in PROF]
    r = np.maximum(np.interp(t, ts, rs) * half, 1e-3); slope = np.gradient(r)
    yy = np.arange(H)[:, None] - cy + 0.5; s = np.clip(yy / r[None, :], -1, 1); inside = np.abs(yy / r[None, :]) < 1
    nv = np.sqrt(1 - s * s); nz = -s; nu = np.clip(-slope[None, :] * 0.9, -1.4, 1.4); nn = np.sqrt(nv ** 2 + nz ** 2 + nu ** 2); nv, nz, nu = nv / nn, nz / nn, nu / nn
    Ld = np.array([0.5, 0.8, 0.3]); Ld /= np.linalg.norm(Ld)
    lam = np.clip(nv * Ld[0] + nz * Ld[1] + nu * Ld[2], 0, 1); shade = 0.18 + 0.85 * lam ** 0.85
    spec = np.clip(nv * 0.4 + nz * 0.92 + nu * 0.1, 0, 1) ** 22 * 0.6
    tex = np.asarray(Image.open(os.path.join(R0, 'res/textures/metal/copper_1.jpg')).convert('L'), np.float32); tex /= tex.mean(); th, tw = tex.shape
    tex = np.clip(np.tile(tex, (H // th + 2, W // tw + 2))[:H, :W], 0.4, 1.7)
    bump = 0.6 * noise(H, W, 7 * sc / 6, seed) + 0.4 * noise(H, W, 2.2 * sc / 6, seed + 1)                                              # cast surface: slight grain and pitting
    g = np.gradient(bump, axis=0) * 5; shade = np.clip(shade + 0.18 * g, 0.05, 1.3)
    base = np.array([98, 66, 36], np.float32)[None, None, :]
    col = base * shade[..., None] * (0.7 + 0.4 * tex[..., None]) * (0.85 + 0.3 * noise(H, W, 40 * sc / 6, seed + 2)[..., None])
    curv = np.abs(np.gradient(slope)) * 40; curv = np.asarray(Image.fromarray((np.clip(np.repeat(curv[None, :], H, 0), 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(3 * sc / 6)), np.float32) / 255
    verd = np.clip((noise(H, W, 30 * sc / 6, seed + 4) - 0.74) * 3 + curv * 0.35, 0, 1) * 0.3                                        # a little green patina in the hollows and beside the mouldings
    col = col * (1 - verd[..., None]) + np.array([62, 104, 84], np.float32)[None, None, :] * (0.4 + 0.7 * shade[..., None]) * verd[..., None]
    col += spec[..., None] * np.array([235, 190, 120], np.float32) * (1 - verd[..., None])
    bd = (((t >= BEADS[0]) & (t <= BEADS[1])) | ((t >= BEADS2[0]) & (t <= BEADS2[1])))[None, :] * (np.sin(yy * 0.9 * 6 / sc + x[None, :] * 0.0) > 0.2)
    col *= (1 - 0.30 * bd[..., None])
    col *= (1 - 0.35 * np.clip(np.abs(np.gradient(slope)) * 60, 0, 1)[None, :, None])
    im = Image.fromarray(np.dstack([np.clip(col, 0, 255).astype(np.uint8), (inside * 255).astype(np.uint8)]), 'RGBA')
    d = ImageDraw.Draw(im)
    if tr is not None:                                                                                                                 # the trunnion, end on: a raised disc with a collar
        tx, rr = tr; d.ellipse((tx - rr * 1.3, cy - rr * 1.3, tx + rr * 1.3, cy + rr * 1.3), fill=(70, 48, 24, 255), outline=(30, 20, 10, 255), width=max(1, sc // 3))
        d.ellipse((tx - rr, cy - rr, tx + rr, cy + rr), fill=(126, 88, 44, 255), outline=(190, 146, 84, 255), width=max(1, sc // 3)); d.ellipse((tx - rr * 0.45, cy - rr * 0.45, tx + rr * 0.45, cy + rr * 0.45), fill=(92, 64, 32, 255))
    if dolphins and tr is not None:                                                                                                    # two small lifting loops near the trunnions
        tx = tr[0]; top = cy - np.interp(tx / (W - 1), ts, rs) * half
        for off in (-0.045, 0.045):
            cx0 = tx + off * W; w = 0.06 * half; hh = 0.22 * half; rad = 0.05 * W / 2
            pts = [(cx0 - rad + 2 * rad * i / 40, top + 1 - hh * math.sin(math.pi * i / 40) ** 0.7) for i in range(41)]
            for wd, c in ((w, (60, 40, 20, 255)), (w * 0.7, (108, 74, 36, 255)), (w * 0.35, (170, 128, 72, 255))):
                for (xx, yy2) in pts: d.ellipse((xx - wd, yy2 - wd, xx + wd, yy2 + wd), fill=c)
    return im
def truck(W, H, PX):
    """after the 1592 engraving (Collado, third figure): a ship's truck carriage; a tall block at the trunnion and four steps down toward the breech, a lower front end, a sole timber, iron strap, ring bolt,
    and two solid truck wheels of planks with iron bands and an axle boss, overlapping the cheek's lower edge.  Muzzle to the right."""
    M.setres(PX); cv = F.Canvas(W, H, 64); dark = lambda t: M.wood_fn(cv, 'oak', t); iron = M.iron_fn(cv, 0.3, 0.8)
    cv.put(cv.box(8, 27.2, 104, 30.4, 0.6), dark(0.7), bevel=1.2, shadow=0.35)                                                           # the sole timber
    cheek = [(12, 28), (12, 17.5), (22, 17.5), (22, 15), (32, 15), (32, 12.5), (42, 12.5), (42, 10), (53, 10), (53, 7.6), (84, 7.6), (84, 11), (100, 11), (100, 28)]
    cv.put(cv.poly(cheek), dark(1.05), bevel=1.6, shadow=0.45)
    for x0, x1, y in ((12, 22, 17.5), (22, 32, 15), (32, 42, 12.5), (42, 53, 10)):                                                       # a worn iron plate on each step
        cv.put(cv.box(x0 + 1.2, y + 0.3, x1 - 0.6, y + 1.3, 0.2), iron, bevel=0.8, shadow=0.2)
    cv.put(cv.box(58, 7.2, 79, 8.8, 0.4), iron, bevel=1.0, shadow=0.3); M.bolt(cv, 60.5, 8.0, 0.6); M.bolt(cv, 76.5, 8.0, 0.6)                # the capsquare over the trunnion
    cv.put(cv.poly([(24, 22.2), (28, 20.9), (62, 20.9), (66, 22.2), (62, 23.5), (28, 23.5)]), iron, bevel=1.0, shadow=0.25)               # the arrow-ended iron strap
    cv.put(M.ring_mask(cv, 76, 17.5, 1.4, 2.4), iron, bevel=1.0, shadow=0.25); M.bolt(cv, 76, 15.2, 0.7)                                  # a ring bolt
    for X in (36, 88):
        cy = 32.0; r = 10.0
        cv.put(cv.ell(X - r, cy - r, X + r, cy + r), dark(0.62), bevel=1.6, shadow=0.4)
        for dy in (-3.2, 3.2): cv.put(cv.box(X - math.sqrt(r * r - dy * dy) + 0.5, cy + dy - 0.45, X + math.sqrt(r * r - dy * dy) - 0.5, cy + dy + 0.45, 0.2), iron, bevel=0.6, shadow=0.15)
        cv.put(M.ring_mask(cv, X, cy, r - 0.9, r), iron, bevel=1.0, shadow=0.3); cv.put(cv.ell(X - 2.2, cy - 2.2, X + 2.2, cy + 2.2), lambda bb: cv.flat(bb, (22, 18, 14), 0.2), bevel=1.0)
    M.weather(cv, (), 0.4); return cv
def main():
    ix = json.load(open(os.path.join(R0, 'res/art/index.json'))); A = ix['CANNON_ART']
    # 1. the barrel alone: 313 x 48 logical at 6x, barrel centre y 24.7, half thickness 11.6 (length / diameter = 13.5), trunnion at x 115.2
    S = 6; W, H = 313 * S, 48 * S; cy = 24.7277 * S; half = 11.6 * S
    im = bronze_barrel(W, H, cy, half, 3, (115.18 * S, 0.40 * half), True, S); im.save(os.path.join(R0, 'res/art/CANNON_ART_gun_culverin.png'), optimize=True)
    A['gun_culverin']['th'] = round(2 * 11.6, 2); A['gun_culverin']['pu'] = 115.18
    # 2. barrel on its truck carriage: 170 x 42 logical, barrel centre y 6.9, half 6.3 (13.5 : 1), trunnion at x 68.66
    W2, H2 = 170 * S, 42 * S; cy2 = 6.9 * S; half2 = 6.3 * S
    car = truck(170, 42, S).image(); bar = bronze_barrel(W2, H2, cy2, half2, 5, (68.66 * S, 0.40 * half2), False, S)
    out = Image.new('RGBA', car.size, (0, 0, 0, 0)); out.alpha_composite(bar); out.alpha_composite(car)                                    # the near cheek is in front of the barrel's lower half
    out.save(os.path.join(R0, 'res/art/CANNON_ART_culverin.png'), optimize=True)
    A['culverin'].update(py=6.9, my=6.9)
    json.dump(ix, open(os.path.join(R0, 'res/art/index.json'), 'w'), indent=1)
    sheet = Image.new('RGBA', (1878, 288 + 252 + 30), (150, 160, 170, 255)); sheet.alpha_composite(im, (0, 0)); sheet.alpha_composite(out, (0, 300)); sheet.convert('RGB').save('/tmp/fv/culv_new.png')
if __name__ == '__main__': main()
