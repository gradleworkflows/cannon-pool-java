#!/usr/bin/env python3
"""The four generic side pictures (CANNON_ART gun_swivel, gun_long, gun_carronade, gun_bombard) redrawn as lit bodies of revolution: cast-iron (swivel, long gun, carronade) and hammered wrought-iron hoops (bombard),
with real iron texture, pitting, a little rust, a round cascabel ball, rings and a trunnion.  The light painted into them is soft, because the game's light shader adds its own.  Sizes and pivots in the index are unchanged.
python3 -I tools/make_base_guns.py"""
import sys, os, json, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
R0 = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
S = 6
def noise(H, W, sc, seed):
    r = np.random.default_rng(seed); n = r.random((int(H / sc) + 3, int(W / sc) + 3)).astype(np.float32)
    return np.asarray(Image.fromarray((n * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC), np.float32) / 255
def noise_an(H, W, sy, sx, seed):
    r = np.random.default_rng(seed); n = r.random((int(H / sy) + 3, int(W / sx) + 3)).astype(np.float32)
    return np.asarray(Image.fromarray((n * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC), np.float32) / 255
def ball(c, rb, half, W, neck, n=16):
    """a round ball (radius rb in units of half) centred at t = c, joined to a neck of radius `neck`"""
    dt = rb * half / (W - 1); pts = [(c - dt * math.cos(math.pi * i / n), rb * math.sin(math.pi * i / n)) for i in range(n + 1)]
    pts = [(t, max(r, neck) if t >= c else r) for t, r in pts]; pts[0] = (pts[0][0], 0.0); return pts
def barrel(W, H, cy, half, prof, seed, wrought=False, tr=None, loops=None, base=(78, 74, 74), rust=0.18, patina=(112, 62, 32), speccol=(130, 128, 126), spec_k=0.3, hard=True):
    x = np.arange(W); t = x / (W - 1); ts = [a for a, _ in prof]; rs = [b for _, b in prof]
    r = np.interp(t, ts, rs) * half; k = np.exp(-0.5 * (np.arange(-6, 7) / 2.0) ** 2); k /= k.sum(); r = np.maximum(np.convolve(np.pad(r, 6, mode='edge'), k, 'valid'), 1e-3); slope = np.gradient(r)          # cast edges are never razor sharp
    yy = np.arange(H)[:, None] - cy + 0.5; s = np.clip(yy / r[None, :], -1, 1); inside = np.abs(yy / r[None, :]) < 1
    nv = np.sqrt(1 - s * s); nz = -s; nu = np.clip(-slope[None, :] * 0.9, -1.4, 1.4); nn = np.sqrt(nv ** 2 + nz ** 2 + nu ** 2); nv, nz, nu = nv / nn, nz / nn, nu / nn
    Ld = np.array([0.5, 0.8, 0.3]); Ld /= np.linalg.norm(Ld)
    lam = np.clip(nv * Ld[0] + nz * Ld[1] + nu * Ld[2], 0, 1); shade = (0.16 + 0.9 * lam ** 0.85) if hard else (0.38 + 0.62 * lam ** 0.9)                                      # the painted light: hard enough to read as real metal
    spec = np.clip(nv * 0.4 + nz * 0.92 + nu * 0.1, 0, 1) ** 24 * spec_k
    tex = np.asarray(Image.open(os.path.join(R0, 'res/textures/metal/' + ('copper_1.jpg' if base[0] > base[2] * 1.4 else 'iron_2.jpg'))).convert('L'), np.float32); tex /= tex.mean(); tex = np.asarray(Image.fromarray(tex).resize((int(tex.shape[1] * 2.6), int(tex.shape[0] * 2.6)), Image.BICUBIC), np.float32); th, tw = tex.shape      # a big texture: coarse grain, not fine noise
    tex = np.clip(np.tile(tex, (H // th + 2, W // tw + 2))[:H, :W], 0.4, 1.7)
    bump = 0.5 * noise(H, W, 22, seed) + 0.3 * noise(H, W, 7, seed + 1) + 0.2 * noise(H, W, 2.5, seed + 2)
    shade = np.clip(shade + (0.3 if wrought else 0.2 if hard else 0.12) * (np.gradient(bump, axis=0) * 6 + np.gradient(bump, axis=1) * 2), 0.08, 1.3)
    pits = (noise(H, W, 2.2, seed + 7) > 0.92).astype(np.float32); pits = np.asarray(Image.fromarray((pits * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(0.8)), np.float32) / 255
    shade = np.clip(shade - 0.3 * pits, 0.1, 1.2)
    col = np.array(base, np.float32)[None, None, :] * shade[..., None] * (0.5 + 0.7 * tex[..., None]) * (0.78 + 0.44 * noise(H, W, 50, seed + 3)[..., None])
    curv = np.abs(np.gradient(slope)) * 40; near = np.asarray(Image.fromarray((np.clip(np.repeat(curv[None, :], H, 0), 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(4)), np.float32) / 255
    rr = np.clip((noise(H, W, 26, seed + 4) - 0.6) * 2.4 + near * 0.5, 0, 1) * rust
    col = col * (1 - 0.6 * rr[..., None]) + np.array(patina, np.float32)[None, None, :] * (0.5 + 0.7 * shade[..., None]) * 0.6 * rr[..., None]
    col += spec[..., None] * np.array(speccol, np.float32)
    if hard:
        ao = np.asarray(Image.fromarray((np.clip(np.repeat(np.abs(np.gradient(slope))[None, :] * 90, H, 0), 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(5)), np.float32) / 255
        col *= (1 - 0.35 * ao[..., None])                                                                                              # dirt and shadow pile up beside every ring and moulding
        soot = np.clip(1 - t / 0.05, 0, 1) ** 1.5 * 0.5 + np.clip((t - 0.93) / 0.07, 0, 1) ** 1.2 * 0.5; col *= (1 - 0.45 * soot[None, :, None])   # powder soot at the breech and the muzzle
        blot = np.clip((noise(H, W, 60, seed + 21) - 0.5) * 1.6, -0.5, 0.5); col *= (1 + 0.35 * blot[..., None])                       # uneven old surface: blotchy tone
        dent = np.clip((noise(H, W, 14, seed + 22) - 0.82) * 6, 0, 1); dent = np.asarray(Image.fromarray((dent * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(2)), np.float32) / 255
        col *= (1 - 0.35 * dent[..., None]); col += np.clip(np.gradient(dent, axis=0) * -120, -30, 30)[..., None]                       # knocks and dents with a lit lip
    col *= (1 - 0.4 * np.clip(np.abs(np.gradient(slope)) * 60, 0, 1)[None, :, None])
    if wrought:                                                                                                                        # hand-forged iron: fibrous grain, slag streaks, scale, irregular hoops and staves
        rg = np.random.default_rng(seed)
        fib = 0.6 * noise_an(H, W, 1.6, 90, seed + 11) + 0.4 * noise_an(H, W, 0.9, 40, seed + 12)                                       # the long fibre of wrought iron runs along the bar
        col *= (0.86 + 0.32 * fib[..., None])
        slag = np.clip((noise_an(H, W, 1.3, 16, seed + 13) - 0.80) * 6, 0, 1); slag = np.asarray(Image.fromarray((slag * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(0.7)), np.float32) / 255
        col *= (1 - 0.55 * slag[..., None])                                                                                            # dark slag stringers
        flake = np.clip((noise(H, W, 9, seed + 14) - 0.68) * 4, 0, 1) * np.clip(noise_an(H, W, 4, 30, seed + 15) * 1.6 - 0.3, 0, 1)
        col += flake[..., None] * np.array([30, 30, 32], np.float32)                                                                     # bluish hammer-scale flakes
        base_r = np.convolve(np.pad(r, 60, mode='edge'), np.ones(121) / 121, 'valid'); hoop = np.clip((r - base_r) / (0.03 * half), 0, 1)[None, :]
        seam = np.zeros((H, W), np.float32)
        for fy in np.linspace(-0.85, 0.85, 9):                                                                                          # forge-welded staves: uneven dark seams, some open
            w = np.abs(s - (fy + rg.normal(0, 0.02) + np.cumsum(rg.normal(0, 0.0022, W))[None, :])); wd = 0.010 + 0.012 * noise_an(1, W, 1, 90, seed + int(fy * 50 + 60) + 30)[0][None, :]
            seam += (w < wd) * (0.5 + 0.5 * noise_an(1, W, 1, 60, seed + int(fy * 70 + 80) + 5)[0][None, :])
        seam = np.asarray(Image.fromarray((np.clip(seam, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(0.9)), np.float32) / 255
        hm = (hoop[0] > 0.45); seg = []; st = None                                                                                       # each shrunk-on hoop as its own forged band
        for xx in range(W):
            if hm[xx] and st is None: st = xx
            if (not hm[xx] or xx == W - 1) and st is not None:
                if xx - st > 8 * S // 2: seg.append((st, xx))
                st = None
        YY = np.arange(H)[:, None] - cy + 0.5; XX = np.arange(W)[None, :]; rgh = np.random.default_rng(seed + 99)
        for (x0, x1) in seg:
            wd = x1 - x0; inb = (XX >= x0) & (XX < x1) & inside
            e = np.clip(np.minimum(XX - x0, x1 - 1 - XX) / (0.09 * wd + 1), 0, 1)                                                      # rounded edges: a lit chamfer on the top half, a dark one below
            rim = (1 - e) * inb
            cg = noise_an(H, W, 30, 1.3, seed + 120 + x0 % 97); col *= np.where(inb, 1.22 + 0.5 * (cg - 0.5), 1.0)[..., None]      # a hoop is a separate bar: lighter, its grain runs round the barrel
            col += (rim * np.clip(-YY / (r[None, :] + 1e-3), -1, 1) * 40)[..., None]
            col *= (1 - 0.32 * rim[..., None])
            jx = x0 + wd * rgh.uniform(0.3, 0.7); jl = np.abs(XX - (jx + 0.16 * wd * np.sin(YY / (r[None, :] + 1e-3) * 2.2 + rgh.uniform(0, 6)))) < max(2.4, 0.022 * wd)   # the lap weld: a wavy dark line across the band
            col *= (1 - 0.7 * (jl & inb)[..., None])
            key = inb & (np.abs(XX - (x0 + wd * 0.5)) < 0.22 * wd) & (np.abs(YY + 0.55 * r[None, :]) < 0.09 * r[None, :] + 2)          # an iron key (wedge) driven through the band
            col *= (1 - 0.5 * key[..., None]); col += (key & (np.abs(YY + 0.55 * r[None, :]) < 2))[..., None] * 35
            for k in range(int(rgh.integers(2, 4))):                                                                                    # hammered dents and the odd rivet head on the band
                ry = rgh.uniform(-0.7, 0.7); rx = x0 + wd * rgh.uniform(0.2, 0.8); rr2 = max(3.0, 0.16 * wd)
                dd = np.hypot(XX - rx, YY - ry * r[int(min(W - 1, rx))]) / rr2
                col *= (1 - 0.35 * np.clip(1 - dd, 0, 1)[..., None] * inb[..., None]); col += (np.clip(1 - np.abs(dd - 0.85) * 5, 0, 1) * 26 * inb)[..., None]
        col *= (1 - 0.5 * seam[..., None]); col += seam[..., None] * np.array([28, 12, 4], np.float32) * rust * 2.2                        # rust creeps into the open seams
        ox = np.clip((noise(H, W, 34, seed + 16) - 0.66) * 2.6, 0, 1) * 0.4 + near * 0.25
        col = col * (1 - 0.35 * ox[..., None]) + np.array([118, 64, 30], np.float32)[None, None, :] * (0.4 + 0.6 * shade[..., None]) * 0.35 * ox[..., None]
    im = Image.fromarray(np.dstack([np.clip(col, 0, 255).astype(np.uint8), (inside * 255).astype(np.uint8)]), 'RGBA'); d = ImageDraw.Draw(im)
    if loops: handles(im, W, H, S, ts, rs, cy, half, loops, base, speccol, seed); d = ImageDraw.Draw(im)
    if tr is not None:
        tx, ty, rt = tr; k = np.array(base, float) / 78.0
        cc = lambda v: tuple(int(min(255, c * q)) for c, q in zip(v, k)) + (255,)
        d.ellipse((tx - rt * 1.25, ty - rt * 1.25, tx + rt * 1.25, ty + rt * 1.25), fill=cc((28, 27, 28)), outline=cc((12, 12, 12)), width=S // 2)
        d.ellipse((tx - rt, ty - rt, tx + rt, ty + rt), fill=cc((60, 58, 58)), outline=cc((120, 118, 118)), width=S // 2); d.ellipse((tx - rt * 0.4, ty - rt * 0.4, tx + rt * 0.4, ty + rt * 0.4), fill=cc((34, 33, 33)))
    return im
def handles(im, W, H, S, ts, rs, cy, half, loops, base, speccol, seed, wf=0.075):
    """lifting handles: cast arches with a round, lit section, each foot on a raised boss with a contact shadow; drawn into im"""
    hl = Image.new('RGBA', (W, H), (0, 0, 0, 0)); sh = Image.new('RGBA', (W, H), (0, 0, 0, 0)); hd = ImageDraw.Draw(hl); sd = ImageDraw.Draw(sh); bc = np.array(base, float)
    def tone(b):                                                                                                                   # brightness ramp: dark edge -> body colour -> highlight
        c = bc * (0.35 + 0.9 * b) + np.array(speccol, float) * max(0, b - 0.7) * 1.6; return tuple(int(min(255, max(0, v))) for v in c) + (255,)
    for lx, lrad, lh in loops:
        top = cy - np.interp(lx / (W - 1), ts, rs) * half; w = wf * half; feet = (lx - lrad, lx + lrad)
        pts = [(lx - lrad + 2 * lrad * i / 240, top + 2 - lh * 1.05 * math.sin(math.pi * i / 240) ** 0.7) for i in range(241)]
        for (xx, yy2) in pts: sd.ellipse((xx - w * 1.2 + w * 0.5, yy2 - w * 0.6 + w * 0.7, xx + w * 1.2 + w * 0.5, yy2 + w * 1.4 + w * 0.7), fill=(0, 0, 0, 120))
        for fx in feet: sd.ellipse((fx - w * 2.2, top - w * 0.6, fx + w * 2.2, top + w * 1.6), fill=(0, 0, 0, 140))                    # shadow on the barrel under each foot
        for fx in feet:                                                                                                            # the bosses
            for i in range(8): f = 1 - i / 8; hd.ellipse((fx - w * 1.9 * f - i * 0.15 * w, top - w * 0.05 - w * 0.95 * f - i * 0.12 * w, fx + w * 1.9 * f - i * 0.15 * w, top + w * 0.95 * f), fill=tone(0.2 + 0.75 * (i / 7) ** 0.9))
        for i in range(10):
            f = 1 - i / 10; off = (-0.16 * w * i / 10, -0.2 * w * i / 10)
            for (xx, yy2) in pts: hd.ellipse((xx + off[0] - w * f, yy2 + off[1] - w * f, xx + off[0] + w * f, yy2 + off[1] + w * f), fill=tone(0.15 + 0.85 * (i / 9) ** 0.9))
    sh = sh.filter(ImageFilter.GaussianBlur(S * 0.7)); im.alpha_composite(sh)
    ha = np.asarray(hl, np.float32); gn = (0.8 + 0.4 * noise(H, W, 3, seed + 31))[..., None]; ha[..., :3] = np.clip(ha[..., :3] * gn, 0, 255); im.alpha_composite(Image.fromarray(ha.astype(np.uint8), 'RGBA'))

def ring(t0, t1, r, f=0.006): return [(t0 - f, None), (t0, r), (t1, r), (t1 + f, None)]
def build(spec):
    """spec: list of (t, r) control points where r may be None (filled from the surrounding taper)."""
    pts = spec; out = []
    for i, (t, r) in enumerate(pts):
        if r is None:
            a = max((p for p in pts[:i] if p[1] is not None), key=lambda p: p[0]); b = min((p for p in pts[i + 1:] if p[1] is not None), key=lambda p: p[0])
            r = a[1] + (b[1] - a[1]) * (t - a[0]) / max(1e-9, b[0] - a[0])
        out.append((t, r))
    return sorted(out)
def gun(name, W0, H0, cy0, half0, pu, prof, wrought=False, seed=1, trdy=0.62, trr=0.26, loops=True, base=(78, 74, 74), rust=0.18, **kw):
    W, H, cy, half = W0 * S, H0 * S, cy0 * S, half0 * S
    lp = [(pu * S - 0.30 * half0 * S * 0.0 - 22 * S * 0.0 + dx * S, 3.2 * S * half0 / 14.5, 0.22 * half) for dx in (-11, 11)] if loops else None
    im = barrel(W, H, cy, half, prof, seed, wrought, (pu * S, cy + trdy * half, trr * half), lp, base, rust, **kw)
    im.save(os.path.join(R0, 'res/art/CANNON_ART_%s.png' % name), optimize=True); return im
def main():
    ix = json.load(open(os.path.join(R0, 'res/art/index.json'))); A = ix['CANNON_ART']; sheet = []
    def ent(k): e = A[k]; return e['w'], e['h'], e['cy'], e['th'] / 2, e['pu']
    # long gun (cast iron naval gun): ball cascabel, base ring, two reinforces with rings, chase, muzzle astragal and swell
    W, H, cy, hf, pu = ent('gun_long')
    P = build(ball(0.028, 0.30, hf * S, W * S, 0.20) + [(0.045, 0.20), (0.050, 0.62), (0.055, 0.93), (0.062, 1.0), (0.085, 1.0), (0.092, 0.95), (0.098, 0.94), (0.33, 0.885), (0.336, 0.95), (0.346, 0.95), (0.352, 0.88), (0.62, 0.78), (0.626, 0.84), (0.636, 0.84), (0.642, 0.775),
         (0.925, 0.60), (0.931, 0.65), (0.939, 0.65), (0.945, 0.58), (0.962, 0.57), (0.968, 0.63), (0.976, 0.71), (0.992, 0.72), (0.997, 0.70), (1.0, 0.56)])
    sheet.append(gun('gun_long', W, H, cy, hf, pu, P, False, 11))
    # swivel gun: short, plain taper, a trumpet muzzle
    W, H, cy, hf, pu = ent('gun_swivel')
    P = build(ball(0.030, 0.30, hf * S, W * S, 0.20) + [(0.047, 0.20), (0.052, 0.62), (0.058, 0.93), (0.066, 1.0), (0.090, 1.0), (0.098, 0.95), (0.104, 0.94), (0.50, 0.80), (0.506, 0.85), (0.516, 0.85), (0.522, 0.79),
         (0.90, 0.64), (0.93, 0.66), (0.96, 0.74), (0.985, 0.90), (1.0, 0.96)])
    sheet.append(gun('gun_swivel', W, H, cy, hf, pu, P, False, 21))
    # carronade: short and fat, ball cascabel on a thick neck, a broad reinforce ring, a plain muzzle with a slight lip
    W, H, cy, hf, pu = ent('gun_carronade')
    P = build(ball(0.045, 0.30, hf * S, W * S, 0.22) + [(0.070, 0.22), (0.078, 0.65), (0.088, 0.95), (0.100, 1.0), (0.14, 1.0), (0.150, 0.96), (0.156, 0.95), (0.50, 0.92), (0.506, 0.99), (0.525, 0.99), (0.531, 0.91),
         (0.95, 0.86), (0.962, 0.95), (0.985, 0.98), (1.0, 0.92)])
    sheet.append(gun('gun_carronade', W, H, cy, hf, pu, P, False, 31, 0.35))
    # bombard: forged iron; narrow chamber with bands at the breech, a taper to the hooped body, a heavy muzzle flange
    W, H, cy, hf, pu = ent('gun_bombard')
    rj = np.random.default_rng(5); body = [(0.40, 0.92), (0.405, 0.95), (0.42, 0.95), (0.425, 0.92)]; c = 0.45        # hoops: uneven spacing, width and height
    while c < 0.90:
        wd = 0.016 + 0.02 * rj.random(); ht = 0.045 + 0.05 * rj.random(); body += [(c, 0.92), (c + 0.004, 0.92 + ht), (c + wd, 0.92 + ht), (c + wd + 0.004, 0.92)]; c += wd + 0.03 + 0.03 * rj.random()
    P = build(ball(0.030, 0.30, hf * S, W * S, 0.22) + [(0.048, 0.22), (0.054, 0.55), (0.062, 0.74), (0.070, 0.76), (0.13, 0.76), (0.134, 0.80), (0.150, 0.80), (0.154, 0.76), (0.22, 0.76), (0.224, 0.80), (0.240, 0.80), (0.244, 0.76), (0.31, 0.76), (0.315, 0.80), (0.33, 0.80), (0.335, 0.76),
         (0.36, 0.78), (0.395, 0.92)] + body + [(0.925, 0.92), (0.93, 0.98), (0.945, 0.98), (0.95, 0.94), (0.964, 0.94), (0.968, 1.0), (0.995, 1.0), (1.0, 0.94)])
    sheet.append(gun('gun_bombard', W, H, cy, hf, pu, P, True, 41, 0.38, 0.28, True, (80, 76, 76), 0.14))
    # naval bombard (the ship's gun, not the siege bombard): short, stout and cast in bronze, a narrow powder chamber behind a shoulder, a wide bore that flares into a bell mouth
    e = dict(w=112, h=72, pu=50.0, cy=36.0, th=62.0, px=0, py=0, mx=1, my=0, bot=0, file='CANNON_ART_gun_naval_bombard.png'); A['gun_naval_bombard'] = e      # very thick and short: length only about 1.8 diameters
    W, H, cy, hf, pu = e['w'], e['h'], e['cy'], e['th'] / 2, e['pu']
    beads = []                                                                                                                                  # a beaded moulding before the muzzle
    for k in range(9): c0 = 0.925 + k * 0.0075; beads += [(c0, 0.93), (c0 + 0.002, 0.985), (c0 + 0.0055, 0.985), (c0 + 0.0075, 0.93)]
    P = build([(0.0, 0.0)] + [(0.045 * (1 - math.cos(a)), 0.58 * math.sin(a)) for a in np.linspace(0.08, math.pi / 2, 8)] +                      # a rounded breech, narrow: the bell shape of a sea mortar
        [(0.05, 0.58), (0.056, 0.66), (0.075, 0.66), (0.082, 0.60), (0.092, 0.60), (0.098, 0.68), (0.112, 0.68), (0.118, 0.62),                   # base ring with a cyma moulding
         (0.26, 0.66), (0.268, 0.76), (0.285, 0.76), (0.292, 0.69),                                                                               # first reinforce ring
         (0.38, 0.72), (0.386, 0.80), (0.395, 0.80), (0.40, 0.76), (0.50, 0.76), (0.505, 0.80), (0.514, 0.80), (0.52, 0.73),                      # the trunnion band between two collars
         (0.62, 0.76), (0.76, 0.86), (0.84, 0.93), (0.855, 0.99), (0.872, 0.99), (0.878, 0.91), (0.92, 0.92)] + beads +
        [(0.995, 0.93), (0.998, 1.0), (1.0, 0.98)])
    sheet.append(gun('gun_naval_bombard', W, H, cy, hf, pu, P, False, 51, 0.30, 0.30, True, (126, 88, 48), 0.10, patina=(62, 104, 84), speccol=(225, 180, 110), spec_k=0.5))
    json.dump(ix, open(os.path.join(R0, 'res/art/index.json'), 'w'), indent=1)
    Hs = sum(i.height // 2 + 10 for i in sheet); out = Image.new('RGBA', (1300, Hs + 10), (150, 160, 170, 255)); y = 0
    for i in sheet: j = i.resize((min(1300, i.width // 2), i.height // 2), Image.LANCZOS); out.alpha_composite(j, (0, y)); y += j.height + 10
    out.convert('RGB').save('/tmp/fv/base_new.png')
if __name__ == '__main__': main()
