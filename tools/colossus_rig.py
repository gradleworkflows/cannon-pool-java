"""Colossus puppet: ONE body, the closed-mouth drawing. The jaws are cut from it along the mouth line (the cut runs back through the cheek to the hinge), upper and lower piece swing apart,
and what shows in the gape is the interior of the open-mouth drawing (maroon flesh and fangs), stretched in every column to fill exactly the space between the two pieces.
Body undulation and steering are the leviathan's (whale_rig bend)."""
import sys, json, math, numpy as np, cv2
from PIL import Image
from scipy import ndimage as nd
from scipy.ndimage import map_coordinates
sys.path.insert(0, 'tools')
import whale_rig
from whale_rig import warp, field, kappa, over, spine
from leviathan_rig import bend_jaw, steer_kap, despeck, smooth
M = 200
CFG = dict(closed='tools/colossus_closed.png', open='tools/colossus.png', hinge=(1835, 268),
           seam=[(1800, 272), (1835, 268), (1865, 262), (1900, 258), (1950, 259), (2000, 261), (2100, 262), (2160, 263), (2185, 264)],
           up=-0.58, lo=0.62)        # radians of the upper and lower piece at 'as drawn' (open)
def crop(path, box):
    im = np.array(Image.open(path).convert('RGBA')).astype(np.float32); x0, y0, x1, y1 = box; pad = np.pad(im, ((M, M), (M, M), (0, 0))); return pad[y0 + M:y1 + M, x0 + M:x1 + M].copy()
def interior_of(op):
    """the maroon gape of the open drawing with its fangs: an RGBA layer, and top / bottom of it in every column"""
    a = op[..., 3] > 20; rgb = op[..., :3]; lum = rgb.mean(2); mar = (lum < 115) & (rgb[..., 0] > rgb[..., 2] + 6) & a
    sub = np.zeros_like(mar); H, W = mar.shape; sub[:, :] = mar; sub = nd.binary_closing(nd.binary_opening(sub, iterations=1), iterations=3); lab, n = nd.label(sub)
    k = lab[int(H * 0.45), int(W * 0.92)] if False else None
    return sub
def parts():
    c = CFG; cl = np.array(Image.open(c['closed']).convert('RGBA')).astype(np.float32); ys, xs = np.where(cl[..., 3] > 20)
    box = (xs.min() - M, ys.min() - M, xs.max() + M + 1, ys.max() + M + 1); x0, y0 = box[0], box[1]; sh = crop(c['closed'], box); op = crop(c['open'], box); H, W = sh.shape[:2]
    S = lambda p: (p[0] - x0, p[1] - y0); seam = [S(p) for p in c['seam']]; hinge = S(c['hinge']); sline = np.interp(np.arange(W), [p[0] for p in seam], [p[1] for p in seam])
    Y, X = np.mgrid[0:H, 0:W].astype(np.float32); a = sh[..., 3]
    ab = np.clip((sline[None, :] - Y) / 1.5 + 0.5, 0, 1); be = np.clip((Y - sline[None, :]) / 1.5 + 0.5, 0, 1); ramp = np.clip((X - (hinge[0] - 8)) / 22.0, 0, 1)
    up = sh.copy(); up[..., 3] = a * np.clip((sline[None, :] - Y) / 1.5 + 1.5, 0, 1) * np.clip((X - (hinge[0] - 8)) / 2.0, 0, 1)
    lo = sh.copy(); lo[..., 3] = a * np.clip((Y - sline[None, :]) / 1.5 + 1.5, 0, 1) * np.clip((X - (hinge[0] - 8)) / 2.0, 0, 1)
    body = sh.copy(); body[..., 3] = a * (1 - (ab + be) * ramp).clip(0, 1)
    # interior of the open drawing
    ia = op[..., 3] > 20; rgb = op[..., :3]; lum = rgb.mean(2); mar = (lum < 115) & (rgb[..., 0] > rgb[..., 2] + 6) & ia; sub = np.zeros_like(mar); sub[90 - y0 + 0:470 - y0, 1810 - x0:] = mar[90 - y0:470 - y0, 1810 - x0:]
    sub = nd.binary_closing(nd.binary_opening(sub, iterations=1), iterations=3); lab, n = nd.label(sub); m = lab == lab[270 - y0, 1950 - x0]
    inter = op.copy(); inter[..., 3] = np.where(nd.binary_dilation(m, iterations=2), 255, 0)
    cols = np.where(m.any(0))[0]; roof = np.full(W, np.nan, np.float32); floor = np.full(W, np.nan, np.float32)
    for x in cols: r = np.where(m[:, x])[0]; roof[x] = r.min(); floor[x] = r.max()
    ok = ~np.isnan(roof); xi = np.arange(W); roof = np.interp(xi, xi[ok], roof[ok]); floor = np.interp(xi, xi[ok], floor[ok]); roof = nd.gaussian_filter1d(roof, 6); floor = nd.gaussian_filter1d(floor, 6)
    return dict(body=body, up=up, lo=lo, inter=inter, roof=roof, floor=floor, icols=(cols.min(), cols.max()), hinge=hinge, sline=sline, W=W, H=H, mid=spine(sh[..., 3] > 60), off=(x0, y0), M=M)
def gap_fill(P, up, lo):
    """the flesh between the two swung jaw pieces: in every column from the lower edge of the upper piece to the upper edge of the lower piece, the open drawing's interior stretched to fit"""
    H, W = up.shape[:2]; au, al = up[..., 3] > 40, lo[..., 3] > 40; hu, hl = au.any(0), al.any(0); bot = np.where(hu, H - 1 - au[::-1].argmax(0), -1).astype(np.float32); top = np.where(hl, al.argmax(0), H).astype(np.float32)
    ok = hu & hl & (top - bot > 1); out = np.zeros((H, W, 4), np.float32)
    if not ok.any(): return out
    X = np.arange(W, dtype=np.float32); gt = np.where(ok, bot - 1, 0); gb = np.where(ok, top + 1, 0); gt = nd.gaussian_filter1d(gt, 2) * ok + gt * ~ok; gb = nd.gaussian_filter1d(gb, 2) * ok + gb * ~ok
    ic0, ic1 = P['icols']; hx = P['hinge'][0]; kx = (ic1 - ic0) / max(1.0, (np.where(ok)[0].max() - hx)); sx0 = ic0 + (X - hx) * kx; sx = np.clip(sx0, 0, W - 1)
    Y = np.mgrid[0:H, 0:W][0].astype(np.float32); v = np.clip((Y - gt[None, :]) / np.maximum(gb - gt, 1)[None, :], 0, 1)
    r = np.interp(sx, np.arange(W), P['roof']); f = np.interp(sx, np.arange(W), P['floor']); sy = r[None, :] + v * (f - r)[None, :]; SX = np.broadcast_to(sx[None, :], (H, W))
    inter = P['inter']; pm = inter.copy(); pm[..., :3] *= pm[..., 3:4] / 255.0
    for ch in range(4): out[..., ch] = map_coordinates(pm[..., ch], [sy, SX], order=1, mode='nearest')
    a = out[..., 3:4] / 255.0; dark = np.array([52, 20, 28], np.float32); shade = 0.55 + 0.45 * (1 - np.abs(v - 0.5) * 2)[..., None]
    rgb = np.where(a > 0.02, out[..., :3] / np.maximum(a, 1e-3), dark * shade) * 1.0; mix = np.clip(a, 0, 1); rgb = rgb * mix + dark * shade * (1 - mix)
    inside = ((Y >= gt[None, :] - 1) & (Y <= gb[None, :] + 1) & ok[None, :]).astype(np.float32); wall = smooth((ic0 + 0.62 * (ic1 - ic0) - SX) / (0.14 * (ic1 - ic0)))       # a solid back wall of flesh, open toward the front (water shows through between the rims)
    alpha = inside * np.maximum(np.clip(a[..., 0] * 1.4, 0, 1), wall) * smooth((ic1 - np.broadcast_to(sx0[None, :], (H, W))) / (0.2 * (ic1 - ic0))) * (np.broadcast_to(sx0[None, :], (H, W)) > ic0 - 30); out = np.concatenate([np.clip(rgb, 0, 255), (alpha * 255.0)[..., None]], -1); return out
def frame(P, t, mouth, A=0.10, wave=2.0, steer=0.0, pad=40):
    """mouth in -1..1: -1 shut (the closed drawing itself), 0 open as drawn, +1 wider"""
    o = mouth + 1.0; au, al = CFG['up'] * o, CFG['lo'] * o; H, W = P['H'], P['W']; hinge = P['hinge']
    up = bend_jaw(P['up'], hinge, au); lo = bend_jaw(P['lo'], hinge, al); fill = gap_fill(P, up, lo) if o > 0.02 else np.zeros((H, W, 4), np.float32)
    whale_rig.PAD = pad; whale_rig.ITERS = 6 if abs(steer) < 0.05 else 16; phi, D, ex = field(W, P['mid'], kappa(W, t, A=A, wave=wave, boost=1.0) - steer_kap(W, steer)); L = lambda q: warp(q, P['mid'], phi, D, ex)
    out = over(over(over(L(P['body']), L(fill)), L(lo)), L(up)); return Image.fromarray(despeck(np.clip(out, 0, 255).astype(np.uint8)), 'RGBA')
def scaled(P, sc):
    rs = lambda im: cv2.resize(im, (int(P['W'] * sc), int(P['H'] * sc)), interpolation=cv2.INTER_AREA); W2 = int(P['W'] * sc); Q = dict(P); xs = np.arange(W2) / sc; ip = lambda a: np.interp(xs, np.arange(P['W']), a) * sc
    Q.update(body=rs(P['body']), up=rs(P['up']), lo=rs(P['lo']), inter=rs(P['inter']), roof=ip(P['roof']), floor=ip(P['floor']), icols=(P['icols'][0] * sc, P['icols'][1] * sc), hinge=(P['hinge'][0] * sc, P['hinge'][1] * sc), sline=ip(P['sline']), mid=ip(P['mid']), W=W2, H=int(P['H'] * sc)); return Q
if __name__ == '__main__':
    od = sys.argv[1]; F = 12; P = parts(); ph = [f / F for f in range(F)]; sn = lambda p: math.sin(2 * math.pi * p)
    json.dump(dict(size=[P['W'] + 80, P['H'] + 80], jaw_hinge=[int(P['hinge'][0] + 40), int(P['hinge'][1] + 40)], jaw_range_rad=[CFG['up'], CFG['lo']], note='colossus: one body (the closed drawing); mouth -1 shut .. 0 open as drawn .. +1 wider; body undulates along its spine, steer arcs the body behind the head'), open(f'{od}/colossus.json', 'w'))
    sets = dict(swim=[frame(P, p, -1.0, 0.10) for p in ph], bite=[frame(P, p, -1.0 + 1.0 * (0.5 + 0.5 * sn(p) * -1 + 0.0)) for p in ph])
    for k, fr in sets.items():
        g = [Image.alpha_composite(Image.new('RGBA', x.size, (120, 170, 200, 255)), x).convert('P', palette=Image.ADAPTIVE) for x in fr]; g[0].save(f'{od}/colossus_{k}.gif', save_all=True, append_images=g[1:], duration=90, loop=0)
        w, h = fr[0].size; sh = Image.new('RGB', (w, h * 3), (120, 170, 200))
        for j, i in enumerate((0, 4, 8)): sh.paste(fr[i], (0, j * h), fr[i])
        sh.resize((w // 4, h * 3 // 4)).save(f'{od}/colossus_{k}.jpg', quality=82)
    print('ok')
