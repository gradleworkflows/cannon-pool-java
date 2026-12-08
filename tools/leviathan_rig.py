"""Leviathan puppets (two variations): the long body undulates along its spine (whale_rig bend), the lower jaw is cut at a hand-placed seam and hinged at the mouth corner;
the jaw bends open / shut smoothly (the back stays with the neck, the front swings), the gape is lined dark when it opens wider than drawn."""
import sys, json, math, numpy as np, cv2
from PIL import Image
from scipy import ndimage as nd
from scipy.ndimage import map_coordinates
sys.path.insert(0, 'tools')
import whale_rig
from whale_rig import warp, field, kappa, over, spine
M = 60
V = {
 'a': dict(file='tools/leviathan1.png', hinge=(1975, 376), jawtip=2165,
           seam=[(1925, 382), (1975, 376), (2000, 379), (2030, 387), (2060, 399), (2090, 409), (2120, 419), (2150, 427), (2175, 433)], tail=260),
 'b': dict(file='tools/leviathan2.png', hinge=(1990, 386), jawtip=2165,
           seam=[(1940, 392), (1990, 380), (2020, 386), (2050, 398), (2080, 411), (2110, 421), (2140, 436), (2175, 448)], tail=250),
 'c': dict(file='tools/colossus.png', hinge=(1850, 268), jawtip=2165, rng=(0.15, 0.61), closed='tools/colossus_closed.png', hs=1.17, fitx=1700, trunk=1690,
           seam=[(1800, 262), (1850, 266), (1900, 270), (2000, 274), (2100, 277), (2175, 280)], tail=240),
}
def smooth(x): x = np.clip(x, 0, 1); return x * x * (3 - 2 * x)
def fit_maps(c):
    """the open drawing's neck is up to 20% fatter than the shut drawing's: per column (up to c['fitx'], held beyond) the open sheet is squeezed so its top and bottom edges land on the shut sheet's; returns top/bottom of both as functions of x"""
    A = np.array(Image.open(c['file']).convert('RGBA'))[..., 3] > 20; B = np.array(Image.open(c['closed']).convert('RGBA'))[..., 3] > 20; W = A.shape[1]; xs = np.minimum(np.arange(W), c['fitx'])
    ext = lambda m: np.array([[np.where(m[:, x])[0].min(), np.where(m[:, x])[0].max()] if m[:, x].any() else [m.shape[0] / 2 - 1, m.shape[0] / 2] for x in range(W)], np.float32)
    ea, eb = ext(A), ext(B); k = np.ones(25) / 25; sm = lambda e: np.stack([np.convolve(np.pad(e[:, i], 12, mode='edge'), k, 'valid') for i in range(2)], 1)
    ea, eb = sm(ea)[xs], sm(eb)[xs]; w = smooth((np.arange(W) - 1250) / 300.0)[:, None]        # no change in the trunk, full fit from about x=1550 on
    return ea, (1 - w) * ea + w * eb       # (open top/bottom, where they go)
def squeeze(im, c):
    ea, tb = fit_maps(c); H, W = im.shape[:2]; out = np.zeros_like(im); Y = np.arange(H, dtype=np.float32)
    for x in range(W):
        a0, a1 = ea[x]; b0, b1 = tb[x]
        if abs((a1 - a0) - (b1 - b0)) < 0.5 and abs(a0 - b0) < 0.5: out[:, x] = im[:, x]; continue
        sy = a0 + (Y - b0) * (a1 - a0) / max(b1 - b0, 1); pm = im[:, x].copy(); pm[:, :3] *= pm[:, 3:4] / 255.0
        o = np.stack([np.interp(sy, Y, pm[:, ch], left=0, right=0) for ch in range(4)], 1); al = o[:, 3:4]; o[:, :3] = np.where(al > 1, o[:, :3] * 255.0 / np.maximum(al, 1), 0); out[:, x] = o
    return out
def fwd(c, x, y):
    """where a point of the open sheet goes after squeeze"""
    ea, tb = fit_maps(c); xi = int(min(max(x, 0), len(ea) - 1)); a0, a1 = ea[xi]; b0, b1 = tb[xi]; return x, b0 + (y - a0) * (b1 - b0) / max(a1 - a0, 1)
def load(v):
    c = V[v]; im = np.array(Image.open(c['file']).convert('RGBA')).astype(np.float32)
    if 'fitx' in c: im = squeeze(im, c)
    ys, xs = np.where(im[..., 3] > 20)
    x0, x1, y0, y1 = xs.min() - M, xs.max() + M + 1, ys.min() - M, ys.max() + M + 1; c['box'] = (x0, y0, x1, y1); pad = np.pad(im, ((M, M), (M, M), (0, 0))); out = pad[y0 + M:y1 + M, x0 + M:x1 + M].copy(); return out, (x0, y0)
def split(body, seam, hinge):
    H, W = body.shape[:2]; a = body[..., 3]; Y, X = np.mgrid[0:H, 0:W].astype(np.float32); sx = np.array([p[0] for p in seam], float); sy = np.array([p[1] for p in seam], float)
    sline = np.interp(np.arange(W), sx, sy); below = np.clip((Y - sline[None, :]) / 1.5 + 0.5, 0, 1); ramp = np.clip((X - (hinge[0] - 8)) / 22.0, 0, 1); reg = below * ramp
    jaw = body.copy(); jaw[..., 3] = a * np.clip((Y - sline[None, :]) / 1.5 + 1.5, 0, 1) * np.clip((X - (hinge[0] - 8)) / 2.0, 0, 1); bo = body.copy(); bo[..., 3] = a * (1 - reg)
    lab, n = nd.label(bo[..., 3] > 30); area = nd.sum(bo[..., 3] > 30, lab, range(1, n + 1)); zone = (X > hinge[0]) & (Y > sline[None, :] - 60) & (Y < sline[None, :] + 4)
    loose = np.isin(lab, [i + 1 for i in range(n) if area[i] < 1500]) & zone; bo[..., 3] = np.where(nd.binary_dilation(loose, iterations=2), 0, bo[..., 3])       # tooth tips the cut left hanging in the air
    ell = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (13, 13)); opened = cv2.morphologyEx((bo[..., 3] > 30).astype(np.uint8), cv2.MORPH_OPEN, ell) > 0; zn = (X > hinge[0]) & (Y > sline[None, :] - 22) & (Y < sline[None, :] + 4)
    stub = zn & (bo[..., 3] > 0) & ~opened; bo[..., 3] = np.where(nd.binary_dilation(stub, iterations=1), 0, bo[..., 3])      # thin stubs of the gape's roof that the cut leaves pointing into the water
    lum = bo[..., :3].mean(2); band = ((X > hinge[0] - 4) & (X < hinge[0] + 140) & (Y > sline[None, :] - 12) & (Y < sline[None, :] + 3) & (lum > 95)).astype(np.float32)
    wb = cv2.GaussianBlur(band, (0, 0), 1.2)[..., None] * (bo[..., 3:4] > 20); dark = np.array([58, 22, 30], np.float32); bo[..., :3] = bo[..., :3] * (1 - wb) + dark * wb       # leftover tooth pieces in the roof of the mouth go dark
    return bo, jaw, sline
def bend_jaw(layer, hinge, ang, hs=1.0):
    """the jaw swings about the mouth corner; the part behind stays with the neck (angle ramps from 0 at the corner to full in front of it)"""
    H, W = layer.shape[:2]; Y, X = np.mgrid[0:H, 0:W].astype(np.float32); rp = smooth((X - (hinge[0] - 8)) / 110.0); a = ang * rp; c, s = np.cos(a), np.sin(a); jx, jy = hinge; k = 1 + (hs - 1) * rp       # hs > 1 draws the head smaller (sampled further out), the same ramp as the swing
    sx = k * (c * (X - jx) + s * (Y - jy)) + jx; sy = k * (-s * (X - jx) + c * (Y - jy)) + jy; pm = layer.copy(); pm[..., :3] *= pm[..., 3:4] / 255.0; out = np.zeros_like(pm)
    for ch in range(4): out[..., ch] = map_coordinates(pm[..., ch], [sy, sx], order=1, mode='constant')
    al = out[..., 3:4]; out[..., :3] = np.where(al > 1, out[..., :3] * 255.0 / np.maximum(al, 1), 0); return out
def gape_edges(c):
    """top and bottom of the dark gape in every column of the open drawing (the interior with the teeth that hang into it): that span is what gets squeezed shut"""
    im = np.array(Image.open(c['file']).convert('RGBA')).astype(np.float32); a = im[..., 3] > 20; rgb = im[..., :3]; lum = rgb.mean(2); mar = (lum < 115) & (rgb[..., 0] > rgb[..., 2] + 6) & a
    sub = np.zeros_like(mar); sub[90:470, 1810:] = mar[90:470, 1810:]; sub = nd.binary_closing(nd.binary_opening(sub, iterations=1), iterations=3); lab, n = nd.label(sub); m = lab == lab[270, 1950]
    xs = [x for x in range(1810, im.shape[1]) if m[:, x].any()]; ro = [np.where(m[:, x])[0].min() for x in xs]; fl = [np.where(m[:, x])[0].max() for x in xs]
    k = 12; pad = lambda v: np.pad(np.array(v, float), k, mode='edge'); sm = lambda v: np.convolve(pad(v), np.ones(2 * k + 1) / (2 * k + 1), 'valid'); ro, fl = sm(ro), sm(fl)
    return xs, ro, fl
def shut(layer, P, u):
    """closes the mouth without swinging the jaws: in every column of the head the span between the upper and the lower rim is squeezed toward the seam line, the skin above it slides down and the skin below it up, so the back of the throat shuts as well as the front"""
    H, W = layer.shape[:2]; roof, floor = P['rf']; sl = P['sline']; hx = P['hinge'][0]; wx = u; r0 = np.minimum(np.where(np.isnan(roof), sl - 1, roof), sl - 1); f0 = np.maximum(np.where(np.isnan(floor), sl + 1, floor), sl + 1); r1 = sl - (sl - r0) * (1 - wx); f1 = sl + (f0 - sl) * (1 - wx)
    Y = np.mgrid[0:H, 0:W][0].astype(np.float32); X = np.mgrid[0:H, 0:W][1].astype(np.float32)
    mid = r0[None, :] + (Y - r1[None, :]) * ((f0 - r0) / np.maximum(f1 - r1, 1e-3))[None, :]
    sy = np.where(Y < r1[None, :], Y - (r1 - r0)[None, :], np.where(Y > f1[None, :], Y - (f1 - f0)[None, :], mid))
    pm = layer.copy(); pm[..., :3] *= pm[..., 3:4] / 255.0; out = np.zeros_like(pm)
    for ch in range(4): out[..., ch] = map_coordinates(pm[..., ch], [sy, X], order=1, mode='constant')
    al = out[..., 3:4]; out[..., :3] = np.where(al > 1, out[..., :3] * 255.0 / np.maximum(al, 1), 0); return out
def edges_of(al, thr=20):
    ok = al > thr; has = ok.any(0); top = np.where(has, ok.argmax(0), np.nan).astype(np.float32); bot = np.where(has, al.shape[0] - 1 - ok[::-1].argmax(0), np.nan).astype(np.float32); return top, bot
def fatten(layers, P, u):
    """the shut drawing has fuller cheeks than the thin shells of the open one: as the mouth shuts the skin above and below the seam is stretched so the head's outline arrives exactly on the closed drawing's (so the last fade changes only texture)"""
    H, W = layers[0].shape[:2]; sl = P['sline']; al = np.maximum.reduce([l[..., 3] for l in layers]); top, bot = edges_of(al); ct, cb = P['ctb']
    sm = lambda a: nd.gaussian_filter1d(np.nan_to_num(a, nan=-1.0), 4)
    ok = ~np.isnan(top) & ~np.isnan(ct) & (np.arange(W) > P['rf0'] - 150); x = np.arange(W)
    ku = np.where(ok, np.clip((sl - ct) / np.maximum(sl - top, 4), 1.0, 2.4), 1.0); kd = np.where(ok, np.clip((cb - sl) / np.maximum(bot - sl, 4), 1.0, 2.4), 1.0)
    w = smooth((x - (P['rf0'] - 150)) / 150.0) * smooth(u); ku = 1 + (nd.gaussian_filter1d(ku, 6) - 1) * w; kd = 1 + (nd.gaussian_filter1d(kd, 6) - 1) * w
    Y = np.mgrid[0:H, 0:W][0].astype(np.float32); X = np.mgrid[0:H, 0:W][1].astype(np.float32); d = Y - sl[None, :]; sy = sl[None, :] + np.where(d < 0, d / ku[None, :], d / kd[None, :]); res = []
    for layer in layers:
        pm = layer.copy(); pm[..., :3] *= pm[..., 3:4] / 255.0; out = np.zeros_like(pm)
        for ch in range(4): out[..., ch] = map_coordinates(pm[..., ch], [sy, X], order=1, mode='constant')
        a = out[..., 3:4]; out[..., :3] = np.where(a > 1, out[..., :3] * 255.0 / np.maximum(a, 1), 0); res.append(out)
    return res
def trim_needles(layer, hx):
    """thin slivers (a stretched tooth tip) that stick out of the head are cut away: alpha opening in the head region"""
    al = layer[..., 3]; m = (al > 20).astype(np.uint8); op = cv2.morphologyEx(m, cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7))); keep = cv2.dilate(op, np.ones((3, 3), np.uint8)) > 0
    out = layer.copy(); X = np.arange(layer.shape[1])[None, :]; kill = (m > 0) & ~keep & (X > hx - 20); out[..., 3] = np.where(kill, 0, al); return out
def lining(H, W, sline, hinge, ang, x1, roof):
    o = np.zeros((H, W, 4), np.float32)
    if ang <= 0.003: return o
    ss = 3; cov = roof[np.clip((sline - 8).astype(int), 0, H - 1), np.arange(W), 3] > 200; xe = int(hinge[0]) + 1
    while xe < W - 1 and cov[xe]: xe += 1                                                                      # the lining never goes past where the roof of the gape actually reaches
    xs = np.arange(int(hinge[0] - 8), int(min(x1, hinge[0] + 64, xe - 6))); w = smooth((xs - (hinge[0] - 8)) / 110.0); a = ang * w; c, s = np.cos(a), np.sin(a); jx, jy = hinge
    top = [(x, sline[x] - 3) for x in xs]; rot = [(jx + (x - jx) * ci - (sline[x] - jy) * si, jy + (x - jx) * si + (sline[x] - jy) * ci) for x, ci, si in zip(xs, c, s)]
    tp = np.clip(1 - (xs - jx) / 70.0, 0, 1) ** 0.9; bot = [(x + (rx - x) * q, y + (ry - y) * q) for (x, y), (rx, ry), q in zip(top, rot, tp)]      # the gape closes to a point toward the front, so no dark slab hangs in the water
    poly = np.array(top + bot[::-1], np.float64) * ss; m = np.zeros((H * ss, W * ss), np.uint8); cv2.fillPoly(m, [np.round(poly).astype(np.int32)], 255)
    m = cv2.resize(m, (W, H), interpolation=cv2.INTER_AREA).astype(np.float32) / 255.0; cols = roof[np.clip((sline - 7).astype(int), 0, H - 1), np.arange(W), :3]; Y = np.arange(H, dtype=np.float32)[:, None]; shade = np.clip(1 - 0.012 * np.maximum(Y - (sline[None, :] - 3), 0), 0.45, 1)      # the roof's last colours run down to the jaw, a little darker with depth
    o[..., :3] = (cols[None, :, :] * 0.6 + np.array([58, 22, 30], np.float32) * 0.4) * shade[..., None] * 0.9; o[..., 3] = 255 * m; return o
def parts_of(v):
    c = V[v]; sh, off = load(v); ox, oy = off; S = lambda p: (p[0] - ox, p[1] - oy); seam = [S(fwd(c, *p) if 'fitx' in c else p) for p in c['seam']]; hinge = S(fwd(c, *c['hinge']) if 'fitx' in c else c['hinge']); body, jaw, sline = split(sh, seam, hinge); cl = None
    if 'closed' in c:      # the shut-mouth drawing: same canvas, so the trunk is taken from it, and the whole of it is faded in when the jaws meet
        x0, y0, x1, y1 = c['box']; im = np.array(Image.open(c['closed']).convert('RGBA')).astype(np.float32); pad = np.pad(im, ((M, M), (M, M), (0, 0))); cl = pad[y0 + M:y1 + M, x0 + M:x1 + M].copy()
        X = np.arange(sh.shape[1], dtype=np.float32)[None, :, None]; r = smooth((X - (c['trunk'] - ox)) / 28.0); a1 = cl[..., 3:4] * (1 - r); a2 = body[..., 3:4] * r; oa = a1 + a2
        body = np.concatenate([np.where(oa > 0, (cl[..., :3] * a1 + body[..., :3] * a2) / np.maximum(oa, 1e-6), 0), oa], -1)
    rf = None
    if 'closed' in c:
        xs_, ro, fl = gape_edges(c); tf = lambda x, y: S(fwd(c, x, y) if 'fitx' in c else (x, y))[1]; W0 = sh.shape[1]; roof = np.full(W0, np.nan); floor = np.full(W0, np.nan)
        for x, r_, f_ in zip(xs_, ro, fl): xi = int(x - ox)
        for x, r_, f_ in zip(xs_, ro, fl):
            xi = int(x) - ox
            if 0 <= xi < W0: roof[xi] = tf(x, r_); floor[xi] = tf(x, f_)
        i0 = int(xs_[0]) - ox; ramp = smooth((np.arange(W0) - (i0 - 130)) / 130.0)          # left of the gape the rims come down to the seam line smoothly, so the skin does not step
        for arr in (roof, floor):
            v0 = arr[i0]; left = np.arange(W0) < i0; arr[left] = sline[left] + (v0 - sline[left]) * ramp[left]
        rf = (roof, floor)
    ctb = edges_of(cl[..., 3]) if cl is not None else None
    return dict(ctb=ctb, rf0=(int(xs_[0]) - ox + 30) if rf is not None else 0, rf=rf, hs=c.get('hs', 1.0), cl=cl, rng=c.get('rng', (0.20, 0.50)), body=body, jaw=jaw, sline=sline, hinge=hinge, W=sh.shape[1], H=sh.shape[0], mid=spine(sh[..., 3] > 60), off=off, c=c, tip=c['jawtip'] - ox)
def scaled(P, sc):
    """the same puppet at a smaller size (big turns on a long body are heavy to draw at full size)"""
    rs = lambda im: cv2.resize(im, (int(P['W'] * sc), int(P['H'] * sc)), interpolation=cv2.INTER_AREA); Q = dict(P); W2 = int(P['W'] * sc)
    Q.update(ctb=None if P.get('ctb') is None else tuple(np.interp(np.arange(W2) / sc, np.arange(P['W']), np.nan_to_num(a, nan=-1e9)) * sc for a in P['ctb']), rf0=P['rf0'] * sc, rf=None if P.get('rf') is None else tuple(np.where(np.isnan(np.interp(np.arange(W2) / sc, np.arange(P['W']), np.nan_to_num(a, nan=-1e9))) | (np.interp(np.arange(W2) / sc, np.arange(P['W']), np.nan_to_num(a, nan=-1e9)) < -1e8), np.nan, np.interp(np.arange(W2) / sc, np.arange(P['W']), np.nan_to_num(a, nan=-1e9)) * sc) for a in P['rf']), cl=rs(P['cl']) if P.get('cl') is not None else None, body=rs(P['body']), jaw=rs(P['jaw']), W=W2, H=int(P['H'] * sc), hinge=(P['hinge'][0] * sc, P['hinge'][1] * sc), tip=P['tip'] * sc,
             sline=np.interp(np.arange(W2) / sc, np.arange(P['W']), P['sline']) * sc, mid=np.interp(np.arange(W2) / sc, np.arange(P['W']), P['mid']) * sc); return Q
def despeck(o, minpx=60):
    import cv2
    m = (o[..., 3] > 8).astype(np.uint8); n, lab, st, _ = cv2.connectedComponentsWithStats(m, connectivity=8)
    keep = np.zeros(n, bool); keep[1:] = st[1:, cv2.CC_STAT_AREA] >= max(minpx, st[1:, cv2.CC_STAT_AREA].max() * 0.004); o = o.copy(); o[~keep[lab]] = 0; return o
def steer_kap(W, total):
    """extra bend that makes the whole body arc as the head turns: total radians spread along the body, none in the head, a little more toward the neck (the body trails the head)"""
    x = np.arange(W); sd = 1 - x / (W - 1); w = (1 - 0.5 * sd) * (sd > 0.07) * np.clip((0.93 - sd) / 0.06, 0, 1);      # the tail fin itself is not bent by the arc
    w = w / w.sum(); return total * w
def frame(P, t, mouth, A=0.10, wave=2.0, steer=0.0, pad=40):
    """mouth in -1..1: -1 jaw shut as far as it goes, 0 as drawn, +1 wider"""
    H, W = P['H'], P['W']; sq = P.get('rf') is not None and mouth < 0; ang = P['rng'][0] * mouth if mouth >= 0 else (0.0 if sq else P['rng'][1] * mouth); hinge = P['hinge']
    jl, bl = tuple(fatten([shut(P['jaw'], P, min(1, -mouth / 0.9)), shut(P['body'], P, min(1, -mouth / 0.9))], P, min(1, -mouth / 0.9))) if sq else (P['jaw'], P['body']); hs = P['hs'] - (P['hs'] - 1.07) * smooth(-mouth / 0.9) if sq else P['hs']; jl, bl = (trim_needles(jl, hinge[0]), trim_needles(bl, hinge[0])) if sq else (jl, bl); jj = bend_jaw(jl, hinge, ang, hs); fill = lining(H, W, P['sline'], hinge, ang, P['tip'] + 10, P['body'])
    whale_rig.PAD = pad; whale_rig.ITERS = 6 if abs(steer) < 0.05 else 16; phi, D, ex = field(W, P['mid'], kappa(W, t, A=A, wave=wave, boost=1.0) - steer_kap(W, steer));
    L = lambda q: warp(q, P['mid'], phi, D, ex)      # steer > 0: the head turns up and the body trails below it
    bb = bend_jaw(bl, hinge, -0.95 * ang, hs) if P.get('cl') is not None else bl      # the head above the mouth swings the other way, so both jaws meet level
    out = over(over(L(fill), L(jj)), L(bb)) if ang >= 0 else over(over(L(fill), L(bb)), L(jj))
    if P.get('cl') is not None and mouth < -0.9:       # shut: the drawn closed head takes over from the swung one
        w = smooth((-mouth - 0.9) / 0.1); out[..., 3] *= (1 - w); top = L(P['cl']); top[..., 3] *= w; out = over(out, top)
    return Image.fromarray(despeck(np.clip(out, 0, 255).astype(np.uint8)), 'RGBA')
if __name__ == '__main__':
    od = sys.argv[1]; vs = sys.argv[2:] or list(V); F = 12
    for v in vs:
        P = parts_of(v); ph = [f / F for f in range(F)]; sn = lambda p: math.sin(2 * math.pi * p)
        json.dump(dict(size=[P['W'] + 80, P['H'] + 80], jaw_hinge=[int(P['hinge'][0] + 40), int(P['hinge'][1] + 40)], jaw_range_rad=[-P['rng'][1], P['rng'][0]], note=f'leviathan {v}: body bends along its spine, jaw hinged at the mouth corner (-1 shut .. 0 as drawn .. +1 wider)'), open(f'{od}/leviathan_{v}.json', 'w'))
        sets = dict(swim=[frame(P, p, 0.0, 0.10) for p in ph], bite=[frame(P, p, -0.1 - 0.9 * (0.5 + 0.5 * sn(p))) for p in ph])
        for k, fr in sets.items():
            g = [Image.alpha_composite(Image.new('RGBA', x.size, (120, 170, 200, 255)), x).convert('P', palette=Image.ADAPTIVE) for x in fr]; g[0].save(f'{od}/leviathan_{v}_{k}.gif', save_all=True, append_images=g[1:], duration=90, loop=0)
            w, h = fr[0].size; sh = Image.new('RGB', (w, h * 3), (120, 170, 200))
            for j, i in enumerate((0, 4, 8)): sh.paste(fr[i], (0, j * h), fr[i])
            sh.resize((w // 3, h), Image.LANCZOS).save(f'{od}/leviathan_{v}_{k}.jpg', quality=80)
        print(v, flush=True)
