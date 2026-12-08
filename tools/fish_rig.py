"""Reef fish puppets: each body has its own painted pectoral fin; it is healed out of the body (inpaint + blur inside a hand-drawn lasso), and the spare fin piece
from the sheet is hung on that spot so it can swing. Swimming: only the tail swings (its length changes); speeding up: the tail shrinks in height; climbing / diving: the pectoral tilts."""
import sys, json, math, numpy as np, cv2
from scipy.ndimage import map_coordinates
from PIL import Image
from scipy import ndimage as nd
sys.path.insert(0, 'tools')
from shark_rig import squash_tail, over
SHEET = "tools/fish_sheet.png"; M = 90      # room around the fish: the tail lengthens up to 1.2x, fins stretch and turn, the mane swells; nothing may be cut off
# comp: body component; fin: spare fin piece (hub on its right, fan spreading back); old: lasso of the painted pectoral fin on the body; root: where the fin hangs; s: piece scale; tail: (root x, ...)
FISH = {
 'tuna':      dict(comp=1,  fin=3,  old=[(602, 104), (580, 100), (560, 103), (554, 108), (562, 120), (575, 131), (590, 136), (600, 128), (604, 115)], root=(600, 118), s=0.42, tailx=128),
 'clown':     dict(comp=4,  fin=6,  old=[(548, 292), (530, 288), (512, 296), (505, 308), (512, 322), (528, 328), (545, 322), (550, 305)], root=(548, 303), s=0.36, tailx=188),
 'butterfly': dict(comp=7,  fin=8,  old=[(548, 468), (530, 457), (505, 453), (480, 455), (485, 468), (500, 480), (520, 489), (540, 490), (550, 480)], root=(548, 470), s=0.42, tailx=218),
 'angel':     dict(comp=10, fin=11, old=[(565, 600), (552, 584), (540, 588), (533, 600), (525, 612), (520, 625), (530, 640), (548, 640), (562, 628), (567, 614)], root=(562, 606), s=0.42, tailx=212),
 'lion':      dict(comp=13, fin=14, old=[(555, 785), (540, 777), (525, 780), (520, 792), (528, 803), (545, 805), (556, 798)], root=(556, 790), s=0.45, tailx=215,
          mane=dict(top=[(250, 743), (300, 738), (340, 736), (400, 730), (450, 727), (500, 725), (560, 722), (600, 716)], xt=(250, 585),
                    bot=[(300, 788), (340, 789), (400, 790), (450, 793), (500, 797), (540, 800)], xb=(305, 515))),
 'grouper':   dict(comp=16, fin=17, old=[(512, 950), (495, 943), (475, 942), (459, 946), (458, 962), (470, 974), (490, 978), (508, 968), (514, 958)], root=(512, 955), s=0.38, tailx=178),
}
def lasso(pts, size, ss=4):
    H, W = size; m = np.zeros((H * ss, W * ss), np.uint8); cv2.fillPoly(m, [np.round(np.array(pts, np.float64) * ss).astype(np.int32)], 255)
    return cv2.resize(m, (W, H), interpolation=cv2.INTER_AREA).astype(np.float32) / 255.0
def load(name):
    c = FISH[name]; im = np.array(Image.open(SHEET).convert('RGBA')); lab, _ = nd.label(im[..., 3] > 20)
    mb = lab == c['comp']; ys, xs = np.where(mb); x0, x1, y0, y1 = xs.min() - M, xs.max() + M + 1, ys.min() - M, ys.max() + M + 1
    pad = np.pad(im, ((M, M), (M, M), (0, 0))); mbp = np.pad(mb, M); body = pad[y0 + M:y1 + M, x0 + M:x1 + M].astype(np.float32).copy(); body[..., 3] *= mbp[y0 + M:y1 + M, x0 + M:x1 + M]
    mf = lab == c['fin']; fy, fx = np.where(mf); fin = im[fy.min():fy.max() + 1, fx.min():fx.max() + 1].astype(np.float32).copy(); fin[..., 3] *= mf[fy.min():fy.max() + 1, fx.min():fx.max() + 1]
    return body, (x0, y0), fin
def heal(body, poly, off):
    """take the painted pectoral fin off the body: inpaint inside the lasso from the skin around it, then blur the patch so no ghost edge is left"""
    H, W = body.shape[:2]; m = lasso([(p[0] - off[0], p[1] - off[1]) for p in poly], (H, W)); md = cv2.dilate((m > 0.05).astype(np.uint8), np.ones((3, 3), np.uint8), iterations=2)
    rgb = np.clip(body[..., :3], 0, 255).astype(np.uint8); out = cv2.inpaint(rgb, md * 255, 9, cv2.INPAINT_TELEA).astype(np.float32)
    sm = cv2.GaussianBlur(out, (0, 0), 3.5); w = cv2.GaussianBlur(md.astype(np.float32), (0, 0), 2.0)[..., None]; out = out * 0.45 + sm * 0.55
    res = body.copy(); res[..., :3] = body[..., :3] * (1 - w) + out * w; return res
def smooth(x): x = np.clip(x, 0, 1); return x * x * (3 - 2 * x)
def mane_warp(img, off, base_pts, xr, side, k, hs, ripple=0.0, phase=0.0):
    """the lionfish mane (long dorsal / ventral spines) bent from its base: k > 0 sweeps the spines back, k < 0 forward; hs scales their height (folding down); ripple makes them wave one after another"""
    H, W = img.shape[:2]; xs = np.arange(W); bx = np.array([p[0] - off[0] for p in base_pts], float); by = np.array([p[1] - off[1] for p in base_pts], float)
    base = np.interp(xs, bx, by); Y, X = np.mgrid[0:H, 0:W].astype(np.float32); h = (base[None, :] - Y) if side == 'top' else (Y - base[None, :])
    x0, x1 = xr[0] - off[0], xr[1] - off[0]; wx = smooth((X - x0) / 14.0) * smooth((x1 - X) / 14.0); wy = smooth(h / 9.0); w = wx * wy
    kk = k + ripple * np.sin(X * 0.045 - phase); xsrc = X + w * kk * np.maximum(h, 0); hsrc = np.maximum(h, 0) / (1 + (hs - 1) * w)
    ysrc = np.interp(np.clip(xsrc, 0, W - 1).ravel(), xs, base).reshape(H, W) + (-hsrc if side == 'top' else hsrc); ysrc = np.where(w > 0, ysrc, Y); xsrc = np.where(w > 0, xsrc, X)
    pm = img.copy(); pm[..., :3] *= pm[..., 3:4] / 255.0; out = np.zeros_like(pm)
    for ch in range(4): out[..., ch] = map_coordinates(pm[..., ch], [ysrc, xsrc], order=1, mode='constant')
    al = out[..., 3:4]; out[..., :3] = np.where(al > 1, out[..., :3] * 255.0 / np.maximum(al, 1), 0); return out
def mane_pose(vx=0.0, vy=0.0, accel=0.0, cx=0.0, cy=0.0, turb=0.0):
    """what the mane does, from what the fish is doing: vx forward speed, vy vertical speed (+ down), accel (+ speeding up, - slowing), c: current pushing the water (+x forward, +y down), turb: hurricane / sinkhole turbulence 0..1.
    speeding up or fast: swept back and flattened; slowing: spreads and tips forward; moving up: swept back; moving down: folds down (shrinks); a current from behind pushes it forward, one from ahead sweeps it back"""
    fx = float(np.clip(vx - cx, -1, 1)); fy = float(np.clip(vy - cy, -1, 1)); up = max(-fy, 0); down = max(fy, 0); acc = float(np.clip(accel, -1, 1))
    k = 0.85 * fx + 0.40 * up + 0.30 * max(acc, 0) - 0.35 * max(-acc, 0); hs = 1.0 - 0.40 * abs(fx) - 0.50 * down - 0.15 * max(acc, 0) + 0.14 * max(-acc, 0) + 0.06 * up
    return float(np.clip(k, -0.8, 1.1)), float(np.clip(hs, 0.3, 1.15)), 0.35 * turb
def hub_of(fin):
    a = fin[..., 3] > 40; cols = np.where(a.any(0))[0]; xr = cols.max(); ys = np.where(a[:, xr - 10:xr + 1].any(1))[0]; return (xr - 8, float(ys.mean()))
def hang(fin, hub, root, s, phi, size, sx=1.0, sy=1.0):
    """fin piece scaled by s, turned by phi about its hub (positive lifts the tip), hub placed on root"""
    H, W = size; c, sn = math.cos(phi), math.sin(phi); A = s * np.array([[c, -sn], [sn, c]]) @ np.diag([sx, sy]);     # sx: fin length along its axis, sy: fin height
    t = np.array(root) - A @ np.array(hub)
    Mx = np.hstack([A, t[:, None]]).astype(np.float32); pm = fin.copy(); pm[..., :3] *= pm[..., 3:4] / 255.0
    out = cv2.warpAffine(pm, Mx, (W, H), flags=cv2.INTER_AREA if s < 1 else cv2.INTER_LINEAR, borderValue=(0, 0, 0, 0)); al = out[..., 3:4]
    out[..., :3] = np.where(al > 1, out[..., :3] * 255.0 / np.maximum(al, 1), 0); return out
def parts_of(name):
    c = FISH[name]; body, off, fin = load(name); body = heal(body, c['old'], off); a = body[..., 3] > 60; ox, oy = off; tx = c['tailx'] - ox
    col = np.where(a[:, tx + 3])[0]; yc = (col.min() + col.max()) / 2
    return dict(body=body, fin=fin, hub=hub_of(fin), root=(c['root'][0] - ox, c['root'][1] - oy), s=c['s'], tx=tx, yc=yc, off=off, c=c)
def frame(P, swing=1.0, tail=1.0, flen=1.0, fhei=1.0, turn=0.0, mane=None, t=0.0):
    body = P['body']
    if mane is not None and 'mane' in P['c']:
        m = P['c']['mane']; k, hs, rip = mane; ph = 2 * math.pi * t; body = mane_warp(body, P['off'], m['top'], m['xt'], 'top', k, hs, rip, ph); body = mane_warp(body, P['off'], m['bot'], m['xb'], 'bot', k, 0.5 + 0.5 * hs, rip, ph)
    body = squash_tail(body, P['tx'], P['yc'], tail, swing); H, W = body.shape[:2]
    fl = hang(P['fin'], P['hub'], P['root'], P['s'], -0.18 + 0.42 * turn, (H, W), flen, fhei)     # the side fins push like the shark's tail: length swings, height shrinks when speeding up, and they turn a little to push toward where the fish is going
    return Image.fromarray(np.clip(over(body, fl), 0, 255).astype(np.uint8), 'RGBA')
if __name__ == '__main__':
    od = sys.argv[1]; names = sys.argv[2:] or list(FISH); F = 12
    for nm in names:
        P = parts_of(nm); ph = [f / F for f in range(F)]; sn = lambda p: math.sin(2 * math.pi * p); cs = lambda p: math.cos(2 * math.pi * p)
        ln = nm == 'lion'; mn = lambda **kw: mane_pose(**kw) if ln else None      # the lionfish mane follows what the fish is doing
        sets = dict(swim=[frame(P, 1 + 0.2 * sn(p), 1.0, 1 + 0.25 * sn(p + 0.25), 1.0, 0.15 * sn(p + 0.25), mn(vx=0.4, turb=0.0), p) for p in ph],                      # moving forward: tail and side fins both swing (fins a quarter beat apart)
                    fast=[frame(P, 1 + 0.1 * sn(2 * p), 0.68 + 0.32 * cs(p), 1 + 0.12 * sn(2 * p), 0.68 + 0.32 * cs(p), 0.1 * sn(2 * p), mn(vx=1.0, accel=1.0), p) for p in ph],   # speeding up: both shrink in height, as if turning in depth; the mane lies back
                    climb=[frame(P, 1 + 0.2 * sn(p), 1.0, 1 + 0.25 * sn(p + 0.25) + 0.12 * sn(p), 1.0, sn(p), mn(vx=0.3, vy=-sn(p)), p) for p in ph])               # climbing (+) / diving (-): the side fins turn to push up / down; the mane sweeps back going up and folds down going down
        if ln:       # the mane on its own: idle, speeding up, slowing, up, down, a storm current
            st = [dict(), dict(vx=1, accel=1), dict(vx=0.2, accel=-1), dict(vx=0.3, vy=-1), dict(vx=0.3, vy=1), dict(turb=1.0, cx=-0.5), dict()]; mf = []
            for a_, b_ in zip(st[:-1], st[1:]):
                for q in range(6):
                    u = q / 6; kw = {key: (1 - u) * a_.get(key, 0.0) + u * b_.get(key, 0.0) for key in set(a_) | set(b_)}; mf.append(frame(P, 1.0, 1.0, 1.0, 1.0, 0.0, mane_pose(**kw), len(mf) / 6.0))
            sets['mane'] = mf
        ox, oy = P['off']; json.dump(dict(size=list(sets['swim'][0].size), tail_root=[int(P['tx']), int(P['yc'])], pectoral_root=[int(P['root'][0]), int(P['root'][1])], note=f'{nm}: painted pectoral healed out, spare fin piece hung on it; tail and side fins swing by length (x-scale 0.75..1.25 for the fin), speed-up shrinks their height, and the fins turn up to 0.42 rad to push toward the direction of travel'), open(f'{od}/{nm}.json', 'w'))
        for k, fr in sets.items():
            g = [Image.alpha_composite(Image.new('RGBA', x.size, (120, 170, 200, 255)), x).convert('P', palette=Image.ADAPTIVE) for x in fr]; g[0].save(f'{od}/{nm}_{k}.gif', save_all=True, append_images=g[1:], duration=80 if k != 'mane' else 110, loop=0)
            w, h = fr[0].size; sh = Image.new('RGB', (w, h * 3), (120, 170, 200))
            for j, i in enumerate((0, 3, 9)): sh.paste(fr[i], (0, j * h), fr[i])
            sh.save(f'{od}/{nm}_{k}.jpg', quality=80)
        print(nm, flush=True)
