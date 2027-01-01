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
PROF = [(0.000, 0.06), (0.004, 0.22), (0.012, 0.30), (0.022, 0.29), (0.030, 0.19), (0.040, 0.13), (0.050, 0.16), (0.058, 0.55), (0.064, 0.90), (0.070, 0.99), (0.075, 1.0), (0.092, 1.0), (0.097, 0.93), (0.102, 0.95), (0.110, 0.99),
        (0.38, 0.90), (0.385, 0.97), (0.398, 0.97), (0.403, 0.88), (0.408, 0.90), (0.60, 0.76), (0.605, 0.83), (0.618, 0.83), (0.623, 0.74), (0.628, 0.75), (0.925, 0.58),
        (0.930, 0.67), (0.938, 0.67), (0.943, 0.58), (0.952, 0.58), (0.962, 0.64), (0.980, 0.74), (0.992, 0.74), (0.996, 0.70), (1.000, 0.62)]
def noise(H, W, sc, seed):
    r = np.random.default_rng(seed); n = r.random((int(H / sc) + 3, int(W / sc) + 3)).astype(np.float32)
    return np.asarray(Image.fromarray((n * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC), np.float32) / 255
def bronze_barrel(W, H, cy, half, seed=3, tr=None, dolphins=False, sc=6):
    """a lit body of revolution; returns (RGBA image, top-edge y for each column)."""
    x = np.arange(W); t = x / (W - 1); ts = [a for a, _ in PROF]; rs = [b for _, b in PROF]
    r = np.interp(t, ts, rs) * half; slope = np.gradient(r)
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
    col *= (1 - 0.35 * np.clip(np.abs(np.gradient(slope)) * 60, 0, 1)[None, :, None])
    im = Image.fromarray(np.dstack([np.clip(col, 0, 255).astype(np.uint8), (inside * 255).astype(np.uint8)]), 'RGBA')
    d = ImageDraw.Draw(im)
    if tr is not None:                                                                                                                 # the trunnion, end on: a raised disc with a collar
        tx, rr = tr; d.ellipse((tx - rr * 1.3, cy - rr * 1.3, tx + rr * 1.3, cy + rr * 1.3), fill=(70, 48, 24, 255), outline=(30, 20, 10, 255), width=max(1, sc // 3))
        d.ellipse((tx - rr, cy - rr, tx + rr, cy + rr), fill=(126, 88, 44, 255), outline=(190, 146, 84, 255), width=max(1, sc // 3)); d.ellipse((tx - rr * 0.45, cy - rr * 0.45, tx + rr * 0.45, cy + rr * 0.45), fill=(92, 64, 32, 255))
    if dolphins and tr is not None:                                                                                                    # the dolphins: a lifting handle arching over the barrel, round in section
        tx = tr[0]; x0, x1 = tx - 0.055 * W, tx + 0.055 * W; top = cy - np.interp(tx / (W - 1), ts, rs) * half; hh = 0.5 * half; w = 0.17 * half
        pts = []
        for i in range(60):
            u = i / 59; xx = x0 + (x1 - x0) * u; yy2 = top + 1 - hh * math.sin(math.pi * u) ** 0.7; pts.append((xx, yy2))
        for wd, c in ((w, (60, 40, 20, 255)), (w * 0.8, (108, 74, 36, 255)), (w * 0.5, (150, 108, 56, 255)), (w * 0.2, (214, 170, 104, 255))):
            for k, (xx, yy2) in enumerate(pts): d.ellipse((xx - wd, yy2 - wd - (w - wd) * 0.3, xx + wd, yy2 + wd - (w - wd) * 0.3), fill=c)
    return im
def truck(W, H, PX):
    """the ship's truck carriage at logical 170 x 42: a stepped cheek (high and square over the trunnion, stepping down toward the muzzle), two axletrees, four small solid truck wheels (two show)."""
    M.setres(PX); cv = F.Canvas(W, H, 64); dark = lambda t: M.wood_fn(cv, 'oak', t); iron = M.iron_fn(cv, 0.3, 0.8)
    for X in (51, 97): cv.put(cv.box(X - 6, 26, X + 6, 33, 1), dark(0.55), bevel=1.2, shadow=0.35)                                          # the axletrees
    cheek = [(40, 9), (60, 9), (60, 7.6), (80, 7.6), (80, 13.5), (92, 13.5), (92, 17), (106, 17), (106, 27), (40, 27)]
    cv.put(cv.poly(cheek), dark(0.85), bevel=1.6, shadow=0.45)
    for (x0, x1, yy) in ((60, 80, 7.6),):                                                                                              # the trunnion seat: an iron cap-square with two bolts
        cv.put(cv.box(x0, yy - 1.3, x1, yy + 1.4, 0.6), iron, bevel=1.4, shadow=0.3)
    for x in (48, 66, 100):
        y0 = 9 if x < 80 else 16; cv.put(cv.box(x - 1.0, y0, x + 1.0, 27, 0.4), iron, bevel=1.0, shadow=0.3)
        for yb in (y0 + 3, 24): M.bolt(cv, x, yb, 0.7)
    for X in (51, 97):                                                                                                                 # solid truck wheels: three planks, an iron-banded tread and hub
        cy = 35.0; r = 7.0
        cv.put(cv.ell(X - r, cy - r, X + r, cy + r), dark(0.6), bevel=1.6, shadow=0.4)
        for dx in (-2.3, 2.3): cv.put(cv.box(X + dx - 0.25, cy - math.sqrt(max(0, r * r - dx * dx)) + 0.4, X + dx + 0.25, cy + math.sqrt(max(0, r * r - dx * dx)) - 0.4), lambda bb: cv.flat(bb, (20, 12, 6), 0.2), bevel=0.2)
        cv.put(M.ring_mask(cv, X, cy, r - 1.0, r), iron, bevel=1.2, shadow=0.3); cv.put(cv.ell(X - 1.3, cy - 1.3, X + 1.3, cy + 1.3), iron, bevel=1.2, shadow=0.25)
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
