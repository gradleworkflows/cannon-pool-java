#!/usr/bin/env python3
"""weaponshade: you draw a weapon flat in the pixel editor (tools/pe.py), one KEY COLOUR per material, and this gives it the realistic look:
smoothed edges, a rounded or bevelled solid for every region, lighting, a metal shine, material textures, shadows between parts. No outline is added.

   python3 tools/weaponshade.py drawn.png out.png [scale=3]     (scale: how many times bigger the result is than the drawing)

Key colours (draw with exactly these):
  #c0c8d0 steel blade (flat with bevels)   #8e98a4 fuller / groove in a blade (a sunken line)   #606468 iron   #c8a040 brass
  #7a5230 wood   #46301e leather   #cec0a0 bone   #967c56 cord/wire wrap   #202020 hollow (the inside of a cup: lit as a bowl)
A part that sits above another (a guard over the blade) simply covers it in the drawing; the shader raises each material to its own level so the step reads as depth."""
import sys, os
import numpy as np, cv2
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import weaponforge as wf

KEYS = {  # key colour -> (material, round, level, concave, tone)
  (0xc0, 0xc8, 0xd0): ('steel', .32, 0.30, False, None),
  (0x8e, 0x98, 0xa4): ('groove', 0, 0, False, None),
  (0x60, 0x64, 0x68): ('iron', 1.0, 0.90, False, None),
  (0xc8, 0xa0, 0x40): ('brass', 1.0, 0.80, False, None),
  (0x7a, 0x52, 0x30): ('wood', 1.0, 0.55, False, None),
  (0x46, 0x30, 0x1e): ('leather', 1.0, 0.55, False, None),
  (0xce, 0xc0, 0xa0): ('bone', 1.0, 0.55, False, None),
  (0x96, 0x7c, 0x56): ('cord', 1.0, 0.60, False, None),
  (0xa4, 0xa8, 0xac): ('steel', 1.0, 0.85, False, (235, 235, 240)),   # bright hilt steel: round bars, rings, quillons
  (0x8c, 0x90, 0x96): ('wire', 1.0, 0.85, False, None, 'lathe'),       # wire grip: a true cylinder (round across, never rounded at its ends)
  (0xb0, 0xb4, 0xb8): ('steel', 1.0, 0.85, False, (235, 235, 240), 'facet8'),   # faceted turned part (a barrel pommel): 8 flat facets               # wire-wrapped grip
  (0xa8, 0xac, 0xb0): ('steel', 1.0, 0.85, False, (235, 235, 240), 'lathe'),   # plain turned steel (necks, collars, ferrules): a true cylinder
  (0xc0, 0x98, 0x38): ('brass', 1.0, 0.85, False, None, 'lathe'),     # turned brass (caps, ferrules, rims)
  (0x4a, 0x32, 0x1f): ('leather', 1.0, 0.85, False, None, 'lathe'),   # a leather / cord wrapped grip, a true cylinder
  (0x58, 0x5c, 0x60): ('iron', 1.0, 0.85, False, None, 'lathe'),      # turned iron (a cup guard is a bowl turned about the blade axis)
  (0x34, 0x28, 0x22): ('leather', 1.0, 0.85, False, (150, 150, 150), 'lathe'),   # dark (black) leather grip
  (0xb0, 0x88, 0x30): ('brass', 1.0, 0.45, True, (255, 235, 180)),      # the hollow inside a brass cup: lit as a bowl
  (0x20, 0x20, 0x20): ('iron', 1.0, 0.40, True, (125, 120, 116)),
}

D = float(os.environ.get('WS_D', 1))   # how many times bigger than the old 440 px/m drawings this drawing is: scales every smoothing size

def shade(src, scale=3, seed=1):
    a = np.asarray(Image.open(src).convert('RGBA')); h, w = a.shape[:2]; rgb = a[..., :3].astype(int); op = a[..., 3] > 127
    keys = np.array(list(KEYS.keys())); d = ((rgb[:, :, None, :] - keys[None, None]) ** 2).sum(3); idx = d.argmin(2); ok = op & (d.min(2) < 60 ** 2)
    S = scale; SD = S * D; H, W = h * S, w * S; PX = wf.PXM
    img = np.zeros((H, W, 3), np.float32); alpha = np.zeros((H, W), np.float32); z = np.zeros((H, W), np.float32)
    big = cv2.resize(ok.astype(np.float32), (W, H), interpolation=cv2.INTER_CUBIC); big = cv2.GaussianBlur(big, (0, 0), SD * 1.1); allm = big > .5
    for ki, kc in enumerate(KEYS):
        mat, rnd, lvl, conc, tone = KEYS[kc][:5]; mode = KEYS[kc][5] if len(KEYS[kc]) > 5 else None; m0 = (idx == ki) & ok
        if mat == 'groove': continue
        if mat == 'steel': m0 = m0 | ((idx == list(KEYS).index((0x8e, 0x98, 0xa4))) & ok)
        if not m0.any(): continue
        mm = cv2.GaussianBlur(cv2.resize(m0.astype(np.float32), (W, H), interpolation=cv2.INTER_CUBIC), (0, 0), SD * (0.4 if mode else 1.1)) > .5
        mm &= allm | mm
        if not mm.any(): continue
        dt = cv2.distanceTransform(mm.astype(np.uint8), cv2.DIST_L2, 5).astype(np.float32)
        loc = cv2.dilate(dt, np.ones((int(SD * 14) | 1,) * 2, np.uint8)); loc = np.maximum(loc, 1.0)
        t = np.clip(dt / loc, 0, 1); prof = np.sqrt(np.clip(1 - (1 - t) ** 2, 0, 1)); flat = np.minimum(1, t / max(.12, 1 - rnd))
        hgt = (rnd * prof + (1 - rnd) * flat) * np.minimum(loc, 7 * SD) + lvl * 6 * SD
        if mode:   # turned parts: the height depends only on the distance from the axis, row by row, so the ends are flat cuts and the sides are a true cylinder / faceted barrel
            xs = np.arange(W)[None, :]; has = mm.any(1); x0 = mm.argmax(1).astype(np.float32); x1 = (W - 1 - mm[:, ::-1].argmax(1)).astype(np.float32)
            if mode == 'lathe':   # turned silhouettes: smooth the edge row by row so the pixel steps of the drawing do not show as a jagged side
                rows = np.where(has)[0]; k = max(1.0, SD * 1.6)
                for arr in (x0, x1):
                    seg = arr[rows]; arr[rows] = cv2.GaussianBlur(seg.reshape(-1, 1).astype(np.float32), (1, 0), 0, sigmaY=k, borderType=cv2.BORDER_REPLICATE).ravel() if len(seg) > 3 else seg
                mm = has[:, None] & (xs >= x0[:, None] - .5) & (xs <= x1[:, None] + .5)
            hw = np.maximum((x1 - x0) / 2 + .5, 1)[:, None]; cc = ((x0 + x1) / 2)[:, None]; sv = np.clip((xs - cc) / hw, -.999, .999)
            if mode.startswith('facet'):
                n_ = int(mode[5:]); th = np.arcsin(sv); dl = np.pi / n_; tc = (np.floor(th / dl) + .5) * dl; hh = hw / np.cos(tc) - sv * hw * np.tan(tc); hh = np.minimum(hh, hw)
            else: hh = hw * np.sqrt(1 - sv ** 2)
            hgt = np.where(has[:, None], hh, 0).astype(np.float32) * .9 + lvl * 6 * SD
        hgt = cv2.GaussianBlur(hgt, (0, 0), SD * (0.35 if mode else 1.4))
        if mat == 'steel':
            gm = cv2.resize(((idx == list(KEYS).index((0x8e, 0x98, 0xa4))) & ok).astype(np.float32), (W, H), interpolation=cv2.INTER_CUBIC)
            if gm.any(): hgt -= 3.2 * SD * cv2.GaussianBlur(gm, (0, 0), SD * 1.6) / max(1e-3, cv2.GaussianBlur(gm, (0, 0), SD * 1.6).max())
        hgt[~mm] = 0
        z = np.where(mm, hgt, z)
        gy, gx = np.gradient(hgt)
        if conc: gx, gy = -gx, -gy
        gk = 2.4 if (mode and mode.startswith('facet')) else 1.3; n = np.dstack([-gx * gk, -gy * gk, np.ones_like(hgt)]); n /= np.linalg.norm(n, axis=2, keepdims=True)
        dif = np.clip((n * wf.LIGHT).sum(2), 0, 1); hv = wf.LIGHT + np.array([0, 0, 1.]); hv /= np.linalg.norm(hv); sp = np.clip((n * hv).sum(2), 0, 1)
        M = wf.MAT[mat]; col = np.array(M['c'], np.float32)
        if tone: col = col * np.array(tone, np.float32) / 255.
        base = np.ones((H, W), np.float32)
        if M.get('tex'): base = 1 + M['tt'] * wf.tile(M['tex'], H, W, seed) * 2.2
        if M.get('grain'): g = wf.noise(H, max(2, W // 6 + 1), 3 * S, seed); g = cv2.resize(g, (W, H)); base = 1 + .11 * np.sin(np.arange(W)[None, :] * .5 / S * 3 + g * 7) + .25 * (wf.noise(H, W, 14 * S, seed) - .5)
        if M.get('leather'): base = 1 + .5 * (wf.noise(H, W, 2 * S, seed) - .5) + .3 * (wf.noise(H, W, 7 * S, seed + 3) - .5)
        if M.get('wire'): base = 1 + .32 * np.sin(np.arange(H)[:, None] * 2 * np.pi / (1.1 * SD) + np.arange(W)[None, :] * .25 / SD) + 0 * np.arange(W)[None, :]
        if M.get('cord'): base = 1 + .35 * np.sin(np.arange(H)[:, None] * 2.7 / S + np.arange(W)[None, :] * .5 / S)
        rgbm = col[None, None] * (base * (.34 + .78 * dif))[..., None] + 255 * M['spec'] * (sp ** M['sh'])[..., None] * .55
        img = np.where(mm[..., None], rgbm, img); alpha = np.maximum(alpha, mm.astype(np.float32))
    # shadows: a region that stands higher than its neighbour darkens the lower one beside it
    hi = cv2.GaussianBlur(z, (0, 0), SD * 2.2); occ = np.clip((hi - z) / (6 * SD), 0, 1) * .45; img *= (1 - occ[..., None])
    out = np.dstack([np.clip(img, 0, 255), alpha * 255]).astype(np.uint8)
    return out

def layers(paths, scale=3, seed=1):
    """paths run BACK to FRONT. Each is shaded on its own; a nearer layer covers the one behind it and throws a soft shadow on it,
    so the picture always says which bar passes in front of which. Also returns the parts that are not joined to the main body."""
    out = None
    for i, pth in enumerate(paths):
        im = shade(pth, scale, seed + i).astype(np.float32); a = im[..., 3:4] / 255.
        if out is None: out = im.copy(); continue
        m = im[..., 3]; sh = cv2.GaussianBlur(np.roll(np.roll(m, int(scale * D * 2.2), 0), int(scale * D * 1.6), 1) / 255., (0, 0), scale * D * 1.7)
        under = out[..., 3:4] / 255.; k = .10 if '_soft' in os.path.basename(pth) else .55   # '_soft' pieces are joined to what is behind them (pommel, collar, ferrule): hardly any cast shadow, so no dark seam
        out[..., :3] *= (1 - k * sh[..., None] * under)
        out[..., :3] = out[..., :3] * (1 - a) + im[..., :3] * a; out[..., 3] = np.maximum(out[..., 3], im[..., 3])
    return np.clip(out, 0, 255).astype(np.uint8)

def floating(paths, grow=2):
    """pieces of the drawing that do not touch the biggest connected piece (loose bars hanging in the air). Returns [(x, y, pixels)] in drawing pixels."""
    u = None
    for pth in paths:
        o = np.asarray(Image.open(pth).convert('RGBA'))[..., 3] > 127; u = o if u is None else (u | o)
    k = cv2.dilate(u.astype(np.uint8), np.ones((grow * 2 + 1,) * 2, np.uint8)); n, lab, st, cen = cv2.connectedComponentsWithStats(k, connectivity=8)
    if n <= 2: return []
    big = 1 + int(np.argmax(st[1:, cv2.CC_STAT_AREA])); return [(int(cen[i][0]), int(cen[i][1]), int(st[i, cv2.CC_STAT_AREA])) for i in range(1, n) if i != big]

def silhouette(paths, dst):
    """the bare black outline of the whole drawing, for checking the structure before shading"""
    u = None
    for pth in paths:
        o = np.asarray(Image.open(pth).convert('RGBA'))[..., 3] > 127; u = o if u is None else (u | o)
    im = np.full(u.shape + (3,), 255, np.uint8); im[u] = 0; Image.fromarray(im).save(dst)

if __name__ == '__main__' and len(sys.argv) > 2 and sys.argv[1] == '--layers':
    # python3 tools/weaponshade.py --layers OUT.png SCALE back.png mid.png front.png
    dst, sc, ps = sys.argv[2], int(sys.argv[3]), sys.argv[4:]
    fl = floating(ps); print('FLOATING pieces (x, y, px):', fl if fl else 'none')
    Image.fromarray(layers(ps, sc), 'RGBA').save(dst); silhouette(ps, dst.replace('.png', '_sil.png')); print(dst)
    raise SystemExit
if __name__ == '__main__':
    src, dst = sys.argv[1], sys.argv[2]; sc = int(sys.argv[3]) if len(sys.argv) > 3 else 3
    Image.fromarray(shade(src, sc), 'RGBA').save(dst); print(dst)
