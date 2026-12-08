"""Humpback puppet (same idea as the sperm whale rig): the whale body bends along its spine, the lower jaw from the sheet is hung on a hinge inside the body at the mouth corner,
and the open mouth is filled with baleen (the baleen band of the jaw is stretched down to the gap, plate by plate). The side fin swings on its root.
usage: humpback_rig.py outdir     (parts from res/art/animals/humpback/parts, cut from tools/humpback_sheet.png)"""
import sys, json, math, numpy as np, cv2
from PIL import Image
from scipy import ndimage as nd
sys.path.insert(0, 'tools')
from whale_rig import turn, warp, field, kappa, over, spine, place
PARTS = 'res/art/animals/humpback/parts'; PADB = 130
def load(nm, k): return np.array(Image.open(f'{PARTS}/{nm}{k}.png')).astype(np.float32)
def canvas(img, W, H, x, y):
    o = np.zeros((H, W, 4), np.float32); h, w = img.shape[:2]; o[y:y + h, x:x + w] = img; return o
# The mouth seam of the body, as offsets from the snout tip (tip = right-most point of the body), drawn by hand on the zoomed whale: the line where the dark upper head meets the white lower jaw
# and runs back under the eye to the mouth corner.
SEAM = [(-3, 5), (-22, 3), (-42, 2), (-62, 1), (-82, 0), (-102, 0), (-122, 5), (-139, 12), (-157, 21), (-175, 29), (-192, 36), (-207, 41)]
def parts_of(k):
    b = load('body', k); h0, W = b.shape[:2]; H = h0 + PADB; body = np.zeros((H, W, 4), np.float32); body[:h0] = b
    a = body[..., 3] > 128; tx = int(np.where(a.any(0))[0].max()); ty = float(np.where(a[:, tx])[0].mean())
    pts = [(tx + dx, ty + dy) for dx, dy in SEAM]; px = np.array([p[0] for p in pts])[::-1]; py = np.array([p[1] for p in pts])[::-1]
    X = np.arange(W)[None, :].repeat(H, 0); Y = np.arange(H)[:, None].repeat(W, 1); seam_y = np.interp(np.arange(W), px, py, left=py[0] + 60, right=py[-1])
    cx = pts[-1][0]; below = (Y > seam_y[None, :]) & (X >= cx - 34) & a                                       # the lower jaw: everything under the seam from the mouth corner (plus a hidden back end) to the snout
    jaw = body.copy(); jaw[..., 3] *= below                                                                  # the jaw layer is cut out of the body itself
    ramp = np.clip((X - (cx - 6)) / 26.0, 0, 1); sm = cv2.GaussianBlur((below * ramp).astype(np.float32), (0, 0), 0.7); body[..., 3] *= (1 - sm)     # the body lets go of the jaw gradually at the mouth corner, no cut line
    top = {x: float(seam_y[x]) for x in range(int(cx), tx + 1)}; xl, xr = int(cx), tx
    hinge = (cx + 8.0, pts[-1][1] - 3.0)
    # the baleen: the dark striped band of the sheet's jaw piece, stretched to fill the open mouth plate by plate
    jp = load('jaw', k); jh, jw_ = jp.shape[:2]; ja = jp[..., 3] > 128; lum = jp[..., :3].mean(2); band = {}
    for c in range(jw_):
        cc = np.where(ja[:, c])[0]
        if len(cc) == 0: continue
        t = cc.min(); n = 0
        while t + 2 + n < jh and lum[t + 2 + n, c] < 105 and n < 22: n += 1
        if n >= 5: band[c] = jp[t + 2:t + 2 + n, c, :3]
    cols = sorted(band)
    best = None
    for nm in ('flipL', 'flipR'):
        fpiece = load(nm, k); yy, xx = np.nonzero(fpiece[..., 3] > 128); cov = np.cov(xx, yy)[0, 1]
        if best is None or cov < best[0]: best = (cov, fpiece)
    fpiece = best[1]; fa = fpiece[..., 3] > 128; fy, fx = np.nonzero(fa); i0 = np.argmax(fx - fy); i1 = np.argmin(fx - fy)
    rx = W * 0.68; ry = int(np.where(a[:, int(rx)])[0].max()) - 52.0; L = 1.3 * math.hypot(fx[i1] - fx[i0], fy[i1] - fy[i0])
    flip = place(fpiece, W, H, ((fx[i0], fy[i0]), (fx[i1], fy[i1])), ((rx, ry), (rx - 0.30 * L, ry + 0.954 * L)))
    return body, jaw, flip, hinge, (rx, ry), top, band, cols, (xl, xr), below
def mouth_fill(top, band, cols, hinge, ang, W, H, xl, xr, hole):
    """dark mouth lining and the baleen plates, hanging from the upper lip line down to the (turned) jaw"""
    o = np.zeros((H, W, 4), np.float32); c, s = math.cos(ang), math.sin(ang); jx, jy = hinge
    bandmean = np.mean([band[c].mean() for c in cols]); bandstd = np.std([band[c].mean(1).std() for c in cols]) + np.mean([band[c].mean(1).std() for c in cols]) + 1.0
    o[hole] = (30, 22, 28, 255)                                      # dark mouth lining behind everything, so nothing of the sky shows through the hole
    for x in range(xl + 3, xr - 10):
        if x not in top: continue
        yu = top[x] - 1.0                                            # the upper lip stays where it was
        # the jaw's top edge after turning: where the column of the turned jaw begins (the turned jaw's top at this x)
        xr_ = x - jx; ys = jy + (top[x] - jy) * c - xr_ * s * 0 ; yl = jy + (top[x] - jy) * c + (x - jx) * s     # approximate drop of the edge
        yl = top[x] + (x - jx) * math.sin(ang) + (top[x] - jy) * (math.cos(ang) - 1)
        g = int(round((yl - yu) * min(1.0, (xr - 8 - x) / 26.0) ** 0.6))                                   # the plates shorten to nothing toward the snout
        if g < 2: continue
        t = min(1.0, (x - (xl + 3)) / 20.0); cx = cols[min(len(cols) - 1, max(0, int((x - xl) / max(1, (xr - xl)) * len(cols))))]; bcol = band[cx]
        n = len(bcol); idx = np.minimum(n - 1, (np.arange(g) * n / max(1, g)).astype(int)); col = bcol[idx]
        # humpback baleen is black, dark grey or brownish, with the odd paler plate: the sheet's plate lines in a brown-grey, a few plates lightened
        seed = (x // 3) * 2654435761 % 1000 / 1000.0; pale = seed < 0.045; tint = np.array([1.0, 1.0, 1.0], np.float32)
        shade = (0.72 + 0.28 * np.minimum(1.0, np.arange(g) / max(1.0, g * 0.8)))[:, None]                 # a little lighter toward the fringe
        for yy in range(g):
            yi = int(yu) + yy
            c0 = col[yy] * tint * shade[yy, 0]
            if pale: c0 = c0 * 0.5 + np.array([150, 150, 150], np.float32) * 0.5 * (0.8 + 0.2 * shade[yy, 0])
            if 0 <= yi < H: o[yi, x, :3] = np.clip(c0, 0, 255); o[yi, x, 3] = 255 * t
    return o
def frame(P, t, mouth, fin):
    body, jaw, flip, hinge, froot, top, band, cols, (xl, xr), hole, mid = P; H, W = body.shape[:2]; ang = 0.34 * mouth
    fx_ = 1.0 + 0.45 * mouth * np.clip((np.arange(W) - (hinge[0] - 12)) / 90.0, 0, 1)                      # the throat pouch swells as the mouth opens, most at the chin, not at all at the corner
    mapx, mapy = np.meshgrid(np.arange(W, dtype=np.float32), np.arange(H, dtype=np.float32)); mapy = (hinge[1] + (mapy - hinge[1]) / fx_[None, :]).astype(np.float32)
    jst = cv2.remap(jaw, mapx, mapy, cv2.INTER_LINEAR, borderMode=cv2.BORDER_CONSTANT, borderValue=0)
    jj = turn(jst, hinge, ang); fill = mouth_fill(top, band, cols, hinge, ang, W, H, xl, xr, hole); ff = turn(flip, froot, 0.30 * fin)
    phi, D, ex = field(W, mid, kappa(W, t)); L = lambda q: warp(q, mid, phi, D, ex)
    out = over(over(over(L(fill), L(jj)), L(body)), L(ff)); return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGBA')
if __name__ == '__main__':
    od = sys.argv[1]; F = 12; sh = []
    for k in range(5):
        body, jaw, flip, hinge, froot, top, band, cols, xr_, hole = parts_of(k); mid = spine(body[..., 3] > 60)
        json.dump(dict(size=[body.shape[1], body.shape[0]], jaw_hinge=hinge, jaw_open_max=0.34, fin_joint=froot, fin_swing=0.30, note='humpback from tools/humpback_sheet.png; jaw on a hinge inside the body, baleen stretched to fill the open mouth'), open(f'{od}/humpback{k}.json', 'w'))
        P = (body, jaw, flip, hinge, froot, top, band, cols, xr_, hole, mid)
        fr = [frame(P, f / F, 0.5 + 0.5 * math.sin(2 * math.pi * f / F), math.sin(2 * math.pi * (f / F - 0.25))) for f in range(F)]
        g = [Image.alpha_composite(Image.new('RGBA', x.size, (150, 190, 215, 255)), x).convert('P', palette=Image.ADAPTIVE) for x in fr]
        g[0].save(f'{od}/humpback{k}_swim.gif', save_all=True, append_images=g[1:], duration=80, loop=0); sh.append(fr); print(k, flush=True)
    fr = sh[0]; w, h = fr[0].size; cs = Image.new('RGB', (w, h * 3 // 1), (150, 190, 215))
    for j, i in enumerate((0, 3, 6)):
        cs.paste(fr[i], (0, j * h), fr[i])
    cs.resize((w // 2, h * 3 // 2), Image.LANCZOS).save(f'{od}/humpback_swim.jpg', quality=82)
