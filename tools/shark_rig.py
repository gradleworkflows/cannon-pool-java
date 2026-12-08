"""Shark puppet: the whole shark picture is bent along its spine (whale_rig helpers); the tail is squashed vertically to read as turning in depth;
dorsal and pectoral fins are stretched longer / shorter along their own axis; the lower jaw is cut at a hand-placed seam and hinged at the mouth corner."""
import sys, json, math, numpy as np, cv2
from PIL import Image
from scipy import ndimage as nd
from scipy.ndimage import map_coordinates
sys.path.insert(0, 'tools')
from whale_rig import turn, warp, field, over, spine, kappa
SHEET = 'tools/shark_sheet.png'; COMP = [1, 6, 11, 16]
MARGIN = 40      # room around the shark on the canvas: the tail swings longer, the fins stretch and tilt, nothing may be cut off
# per shark, in sheet coordinates: seam (mouth line through the dark gape), hinge (mouth corner), tail root x / spine y, dorsal base x range, pectoral exit
CFG = {
 0: dict(seam=[(836, 173), (850, 174), (860, 175), (870, 176), (880, 177), (890, 178), (900, 179), (910, 180), (925, 182), (945, 185), (990, 190)], hinge=(843, 174), jawtip=921,
         tail=(175, 150), dors=(455, 595), dorsu=(-0.55, -0.83), pect=(585, 700), pectu=(-0.75, 0.66), pectR=(680, 212)),
 1: dict(seam=[(830, 421), (850, 422), (860, 424), (870, 425), (880, 427), (890, 429), (900, 431), (910, 433), (925, 435), (945, 438), (992, 442)], hinge=(849, 423), jawtip=915,
         tail=(178, 395), dors=(480, 600), dorsu=(-0.4, -0.92), pect=(590, 700), pectu=(-0.78, 0.62), pectR=(668, 466)),
 2: dict(seam=[(822, 651), (845, 653), (860, 655), (875, 657), (890, 659), (905, 660), (930, 664), (990, 670)], hinge=(838, 653), jawtip=899,
         tail=(165, 634), dors=(478, 585), dorsu=(-0.5, -0.87), pect=(595, 705), pectu=(-0.77, 0.64), pectR=(685, 676)),
 3: dict(seam=[(770, 903), (785, 900), (800, 896), (815, 894), (830, 893), (850, 893), (870, 895), (890, 896), (910, 897), (930, 898), (1000, 900)], hinge=(783, 901), jawtip=929,
         tail=(185, 862), dors=(470, 592), dorsu=(-0.45, -0.89), pect=(575, 705), pectu=(-0.68, 0.73), pectR=(672, 910)),
 4: dict(sheet='tools/reef_shark_sheet.png', comp=1, seam=[(825, 150), (845, 151), (860, 152), (875, 153), (890, 154), (905, 156), (930, 160), (990, 166)], hinge=(845, 152), jawtip=899,
         tail=(182, 115), dors=(478, 590), dorsu=(-0.45, -0.89), pect=(595, 705), pectu=(-0.80, 0.59), pectR=(688, 180)),
}
def load(k):
    c = CFG[k]; im = np.pad(np.array(Image.open(c.get('sheet', SHEET)).convert('RGBA')), ((MARGIN, MARGIN), (MARGIN, MARGIN), (0, 0))); lab, _ = nd.label(im[..., 3] > 20); m = lab == c.get('comp', COMP[k] if k < 4 else 1); ys, xs = np.where(m)
    x0, x1, y0, y1 = xs.min() - MARGIN, xs.max() + MARGIN + 1, ys.min() - MARGIN, ys.max() + MARGIN + 1; out = im[y0:y1, x0:x1].astype(np.float32).copy(); out[..., 3] *= m[y0:y1, x0:x1]; return out, (x0 - MARGIN, y0 - MARGIN)
def silhouette(a, side):
    H, W = a.shape; f = np.zeros(W)
    for x in range(W):
        c = np.where(a[:, x] > 128)[0]; f[x] = (c.min() if side == 'top' else c.max()) if len(c) else np.nan
    return f
def fin_mask(a, xr, side, ext=4):
    """pixels of a fin sticking out of the top (or bottom) of the body: everything beyond the body line interpolated across the fin base"""
    H, W = a.shape; line = silhouette(a, side); xa, xb = xr; xi = np.arange(W); good = (xi < xa - 6) | (xi > xb + 6)
    # the body line across the base: straight from the edge of the base range
    l2 = line.copy(); l2[(xi >= xa - 6) & (xi <= xb + 6)] = np.interp(xi[(xi >= xa - 6) & (xi <= xb + 6)], xi[good & ~np.isnan(line)], line[good & ~np.isnan(line)])
    Y = np.arange(H)[:, None]; inx = ((xi >= xa) & (xi <= xb))[None, :]
    m = ((Y < l2[None, :] - 1) if side == 'top' else (Y > l2[None, :] + 1)) & inx & (a > 40)
    lab, n = nd.label(m)
    if n > 1: m = lab == (1 + int(np.argmax(nd.sum(m, lab, range(1, n + 1)))))     # only the fin itself, no loose bits of outline
    return m, l2
def stretch_fin(img, m, R, u, a0, s):
    """lengthen (s>1) or shorten the fin along its axis u from root R; only inside the fin mask, soft edge"""
    H, W = m.shape; Y, X = np.mgrid[0:H, 0:W].astype(np.float32); ux, uy = u; vx, vy = -uy, ux
    d = X - R[0], Y - R[1]; a = d[0] * ux + d[1] * uy; b = d[0] * vx + d[1] * vy
    asrc = np.where(a > a0, a0 + (a - a0) / s, a); sx = R[0] + asrc * ux + b * vx; sy = R[1] + asrc * uy + b * vy
    pm = img.copy(); pm[..., :3] *= pm[..., 3:4] / 255.0; out = np.zeros_like(pm)
    for ch in range(4): out[..., ch] = map_coordinates(pm[..., ch], [sy, sx], order=1, mode='constant')
    w = cv2.GaussianBlur(cv2.dilate(m.astype(np.uint8), np.ones((3, 3), np.uint8), iterations=6).astype(np.float32), (0, 0), 2.0)[..., None]
    base = pm.copy(); res = base * (1 - w) + out * w; al = res[..., 3:4]; res[..., :3] = np.where(al > 1, res[..., :3] * 255.0 / np.maximum(al, 1), 0); return res
def tilt_fin(img, R, ang):
    """swing a fin layer about its root; positive angle lifts the tip (fin tilted up)"""
    H, W = img.shape[:2]; Y, X = np.mgrid[0:H, 0:W].astype(np.float32); c, s_ = math.cos(ang), math.sin(ang); dx, dy = X - R[0], Y - R[1]
    sx = R[0] + c * dx + s_ * dy; sy = R[1] - s_ * dx + c * dy; pm = img.copy(); pm[..., :3] *= pm[..., 3:4] / 255.0; out = np.zeros_like(pm)
    for ch in range(4): out[..., ch] = map_coordinates(pm[..., ch], [sy, sx], order=1, mode='constant')
    al = out[..., 3:4]; out[..., :3] = np.where(al > 1, out[..., :3] * 255.0 / np.maximum(al, 1), 0); return out
def squash_tail(img, xr, yc, s, sx=1.0):
    """tail seen turning in depth: its height shrinks about the spine line; full effect at the fin, none at the tail root"""
    H, W = img.shape[:2]; Y, X = np.mgrid[0:H, 0:W].astype(np.float32); ramp = np.clip((xr - X) / 60.0, 0, 1) ** 1.2; sy = 1 - (1 - s) * ramp; sxx = 1 - (1 - sx) * ramp                      # s: height (turning in depth, used when the shark speeds up); sx: length (the swing of the swim cycle)
    src = yc + (Y - yc) / sy; srcx = xr - (xr - X) / sxx; pm = img.copy(); pm[..., :3] *= pm[..., 3:4] / 255.0; out = np.zeros_like(pm)
    for ch in range(4): out[..., ch] = map_coordinates(pm[..., ch], [src, srcx], order=1, mode='constant')
    al = out[..., 3:4]; out[..., :3] = np.where(al > 1, out[..., :3] * 255.0 / np.maximum(al, 1), 0); return out
def split_jaw(body, seam, hinge, tip):
    H, W = body.shape[:2]; a = body[..., 3]; Y, X = np.mgrid[0:H, 0:W].astype(np.float32); sx = np.array([p[0] for p in seam], float); sy = np.array([p[1] for p in seam], float)
    sline = np.interp(np.arange(W), sx, sy, left=sy[0] - 0.0, right=sy[-1]); below = np.clip((Y - sline[None, :]) / 1.5 + 0.5, 0, 1); cx = hinge[0]
    ramp = np.clip((X - (cx - 8)) / 22.0, 0, 1); reg = below * ramp
    jaw = body.copy(); jaw[..., 3] = a * reg; bo = body.copy(); bo[..., 3] = a * (1 - reg); bo = clean_gape(bo, sline, hinge, tip); return bo, jaw, sline
def clean_gape(bo, sline, hinge, tip):
    """what the cut leaves behind in the upper half of the mouth: loose specks (tooth tips that stood on the lower jaw) and thin pale slivers of lower gum; painted over with the gape colour"""
    H, W = bo.shape[:2]; a = bo[..., 3] > 40; Y, X = np.mgrid[0:H, 0:W]; sl = sline[None, :]; zone = (X > hinge[0] - 4) & (X < tip + 30) & (Y > sl - 34) & (Y < sl + 3)
    lab, n = nd.label(a); area = nd.sum(a, lab, range(1, n + 1)); small = np.isin(lab, [i + 1 for i in range(n) if area[i] < 500]) & zone
    lum = bo[..., :3].mean(2); L = (lum > 110) & a & zone; Lo = nd.binary_opening(L, structure=np.ones((5, 1))); Lo = nd.binary_dilation(Lo, iterations=1)    # teeth and the upper lip are taller than 4 px, slivers are not
    sliver = L & ~Lo & (Y > sl - 12); fix = (sliver | nd.binary_dilation(small, iterations=1)); out = bo.copy()
    dark = np.array([46, 20, 25], np.float32); w = cv2.GaussianBlur(fix.astype(np.float32), (0, 0), 0.8)[..., None]
    out[..., :3] = out[..., :3] * (1 - w) + dark * w; out[..., 3] = np.where(small, 0, out[..., 3]) * 1.0; return out
def lining(H, W, sline, hinge, ang, x0, x1):
    """dark gape revealed between the seam and the turned jaw"""
    o = np.zeros((H, W, 4), np.float32)
    if ang <= 0.003: return o
    ss = 4; pts = []; xs = np.arange(int(x0), int(min(x1, x0 + 60))); c, s = math.cos(ang), math.sin(ang); hx, hy = hinge
    top = [(x, sline[x]) for x in xs]; rot0 = [(hx + (x - hx) * c - (y - hy) * s, hy + (x - hx) * s + (y - hy) * c) for x, y in top]
    rot = [(x + (rx - x) * tp, y + (ry - y) * tp) for (x, y), (rx, ry), tp in zip(top, rot0, np.clip(1 - (xs - hx) / 62.0, 0, 1) ** 0.7)]   # the gape closes to a point toward the front
    poly = np.array(top + rot[::-1], np.float64) * ss; m = np.zeros((H * ss, W * ss), np.uint8); cv2.fillPoly(m, [np.round(poly).astype(np.int32)], 255)
    m = cv2.resize(m, (W, H), interpolation=cv2.INTER_AREA).astype(np.float32) / 255.0
    X = np.arange(W, dtype=np.float32)[None, :]; fade = 1.0                  # only the back of the gape is lined; the front stays open to the water
    o[..., 0], o[..., 1], o[..., 2] = 40, 14, 20; o[..., 3] = 255 * m * fade; return o
def parts_of(k):
    c = CFG[k]; sh, off = load(k); H, W = sh.shape[:2]; ox, oy = off
    S = lambda p: (p[0] - ox, p[1] - oy)
    seam = [S(p) for p in c['seam']]; hinge = S(c['hinge']); body, jaw, sline = split_jaw(sh, seam, hinge, c['jawtip'] - ox)
    a = sh[..., 3]; dm, dl = fin_mask(a, (c['dors'][0] - ox, c['dors'][1] - ox), 'top'); pm_, pl = fin_mask(a, (c['pect'][0] - ox, c['pect'][1] - ox), 'bottom')
    # the pectoral fin is lifted out of the body as its own layer (a little of its root is kept overlapping the belly) so it can tilt
    soft = cv2.GaussianBlur(nd.binary_dilation(pm_, iterations=3).astype(np.float32), (0, 0), 1.2); up = nd.binary_dilation(pm_, structure=np.ones((3, 1)), iterations=12) & (a > 40); fm = np.median(sh[..., :3][pm_], axis=0); up &= np.linalg.norm(sh[..., :3] - fm, axis=2) < 34     # root overlapping the belly: only fin-coloured pixels
    up = nd.binary_opening(nd.binary_closing(up, np.ones((5, 5))), np.ones((3, 3))) | pm_; lab, n = nd.label(up); keep = np.unique(lab[pm_]); up = np.isin(lab, keep[keep > 0])    # smooth, and joined to the fin
    fl = sh.copy(); fl[..., 3] = a * np.clip(cv2.GaussianBlur(up.astype(np.float32), (0, 0), 1.0) * 1.3, 0, 1); rest = body.copy(); rest[..., 3] = rest[..., 3] * (1 - np.clip(soft * 1.6, 0, 1))
    body = rest
    return dict(finl=fl, body=body, jaw=jaw, sline=sline, hinge=hinge, dmask=dm, pmask=pm_, dl=dl, pl=pl, W=W, H=H, off=off, c=c, mid=spine(a > 60))
def frame(P, t, mouth, fin, tail, swing=1.0, bend=0.0, pitch=0.0):
    c = P['c']; ox, oy = P['off']; body, jaw = P['body'], P['jaw']
    if abs(fin) > 1e-3 or True:
        s_d = 1 + 0.16 * fin; s_p = 1 + 0.18 * pitch + 0.03 * fin      # climbing: pectoral tilts up and reaches out; diving: tilts down and tucks in
        # the fins are part of the body layer (not of the jaw): lengthen / shorten them
        body = stretch_fin(body, P['dmask'], (c['dors'][0] / 1 - ox + 55, P['dl'][int(c['dors'][0] - ox + 55)]), c['dorsu'], 6, s_d)
        R = (c['pectR'][0] - ox, c['pectR'][1] - oy); fl = stretch_fin(P['finl'], np.ones(P['finl'].shape[:2], bool), R, c['pectu'], 22, s_p)
        fl = tilt_fin(fl, R, 0.30 * pitch); body = over(body, fl)
    body = squash_tail(body, c['tail'][0] - ox, c['tail'][1] - oy, tail, swing)
    ang = 0.30 * mouth; hinge = P['hinge']; H, W = P['H'], P['W']
    jj = turn(jaw, hinge, ang); fill = lining(H, W, P['sline'], hinge, ang, hinge[0], c['jawtip'] - ox)
    phi, D, ex = field(W, P['mid'], kappa(W, t, A=bend)); L = lambda q: warp(q, P['mid'], phi, D, ex)
    out = over(over(L(fill), L(jj)), L(body)); return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGBA')
if __name__ == '__main__':
    od = sys.argv[1]; ks = [int(x) for x in sys.argv[2:]] or sorted(CFG); F = 12
    for k in ks:
        P = parts_of(k); sw = []; fa = []; cl = []; c = CFG[k]; ox, oy = P['off']; q = lambda p: [int(p[0] - ox + 40), int(p[1] - oy + 40)]     # +40: the canvas padding of the bend warp
        json.dump(dict(size=[int(P['W']) + 80, int(P['H']) + 80], jaw_hinge=q(c['hinge']), jaw_open_max=0.30, tail_root=q(c['tail']), pectoral_root=q(c['pectR']), pitch_range=[-1, 1], note=f'shark {k}: tail swing = x-scale of the tail 0.8..1.2, speed-up = tail height 0.36..1, pitch tilts the pectoral fin 0.30 rad and stretches 0.18; the canvas has room so nothing is cut off'), open(f'{od}/shark{k}.json', 'w'))
        for f in range(F):
            ph = f / F; mo = 0.5 + 0.5 * math.sin(2 * math.pi * ph); fn = math.sin(2 * math.pi * ph)
            sw.append(frame(P, ph, mo, fn, 1.0, 1.0 + 0.2 * math.sin(2 * math.pi * ph)))                              # swimming: only the tail swings (its length changes), the body stays put
            cl.append(frame(P, ph, mo, 0.0, 1.0, 1.0 + 0.2 * math.sin(2 * math.pi * ph), 0.0, math.sin(2 * math.pi * ph)))                  # climbing (+) and diving (-): the pectoral fins tilt and stretch
            fa.append(frame(P, ph, mo, fn, 0.68 + 0.32 * math.cos(2 * math.pi * ph), 1.0 + 0.1 * math.sin(4 * math.pi * ph)))    # speeding up: the tail shrinks in height as if turning in depth
        for nm, fr in (('swim', sw), ('fast', fa), ('climb', cl)):
            g = [Image.alpha_composite(Image.new('RGBA', x.size, (120, 170, 200, 255)), x).convert('P', palette=Image.ADAPTIVE) for x in fr]
            g[0].save(f'{od}/shark{k}_{nm}.gif', save_all=True, append_images=g[1:], duration=80, loop=0)
            w, h = fr[0].size; cs = Image.new('RGB', (w, h * 3), (120, 170, 200))
            for j, i in enumerate((0, 3, 9)): cs.paste(fr[i], (0, j * h), fr[i])
            cs.resize((w // 2, h * 3 // 2), Image.LANCZOS).save(f'{od}/shark{k}_{nm}.jpg', quality=80)
        print(k, flush=True)
