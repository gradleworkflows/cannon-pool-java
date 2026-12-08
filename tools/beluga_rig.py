"""Beluga puppet (same idea as the sperm whale and humpback rigs): the whale bends along its spine , the lower lip is cut out of the body at the
hand-drawn mouth seam and hinged at the mouth corner so the mouth opens, and the side fin swings on its root.
usage: beluga_rig.py outdir      (parts from res/art/animals/beluga/parts, cut from tools/beluga_sheet.png)"""
import sys, json, math, numpy as np, cv2
from PIL import Image
from scipy import ndimage as nd
sys.path.insert(0, 'tools')
from whale_rig import turn, warp, field, over, spine, place, kappa
PARTS = 'res/art/animals/beluga/parts'; PADB = 100
SEAM = [(-5, 8), (-23, 11), (-43, 11), (-63, 8), (-81, 5), (-93, 2)]      # offsets from the snout tip, drawn by hand on the zoomed head: the dark mouth line
def load(nm, k): return np.array(Image.open(f'{PARTS}/{nm}{k}.png')).astype(np.float32)
def head_of(a):
    """the snout tip: right-most point of the body, and the middle of the head's height there"""
    xh = int(np.where(a.any(0))[0].max()); ys = np.where(a[:, xh - 3])[0]; return xh, float(ys.mean())
OLD_FLIPPER = [(-288, 8), (-270, 20), (-250, 32), (-230, 42), (-210, 46), (-190, 46), (-175, 38), (-165, 27), (-158, 12)]   # (dx from the snout, height above the belly line): the flipper painted on the belly of the body
def lift_old_flipper(body, a, xh):
    """the small flipper drawn on the body is lassoed (its lower edge is the belly line, kept) and inpainted from the skin around it"""
    H, W = a.shape; xs = np.arange(int(xh - 292), int(xh - 154)); sil = np.array([np.where(a[:, x])[0].max() for x in xs], float)
    hx = np.array([p[0] for p in OLD_FLIPPER]) + xh; hh = np.interp(xs, hx, [p[1] for p in OLD_FLIPPER], left=0, right=0); m = np.zeros((H, W), np.uint8)
    for x, sy, h in zip(xs, sil, hh):
        if h > 1: m[int(sy - h):int(sy - 4), x] = 255
    m = cv2.dilate(m, np.ones((3, 3), np.uint8), iterations=2)
    rgb = cv2.inpaint(np.clip(body[..., :3], 0, 255).astype(np.uint8), m, 11, cv2.INPAINT_TELEA).astype(np.float32)
    sm = cv2.GaussianBlur(rgb, (0, 0), 3.0); soft = cv2.GaussianBlur((m > 0).astype(np.float32), (0, 0), 2.0)[..., None]
    body[..., :3] = np.where(m[..., None] > 0, rgb * 0.45 + sm * 0.55, body[..., :3]); return body
def parts_of(k):
    b = load('body', k); h0, W = b.shape[:2]; H = h0 + PADB; body = np.zeros((H, W, 4), np.float32); body[:h0] = b
    a = body[..., 3] > 128; xh, yc = head_of(a); body = lift_old_flipper(body, a, xh); pts = [(xh + dx, yc + dy) for dx, dy in SEAM]
    px = np.array([p[0] for p in pts])[::-1]; py = np.array([p[1] for p in pts])[::-1]; X = np.arange(W)[None, :].repeat(H, 0); Y = np.arange(H)[:, None].repeat(W, 1)
    seam_y = np.interp(np.arange(W), px, py, left=py[0] + 40, right=py[-1]); cx = pts[-1][0]
    below = (Y > seam_y[None, :]) & (X >= cx - 20) & a
    jaw = body.copy(); jaw[..., 3] *= below
    ramp = np.clip((X - (cx - 8)) / 22.0, 0, 1); sm = cv2.GaussianBlur((below * ramp).astype(np.float32), (0, 0), 0.7); body[..., 3] *= (1 - sm)
    top = {x: float(seam_y[x]) for x in range(int(cx), xh + 1)}; hinge = (cx + 5.0, pts[-1][1] - 1.0)
    best = None
    for nm in ('flipL', 'flipR'):
        fp = load(nm, k); yy, xx = np.nonzero(fp[..., 3] > 128); cov = np.cov(xx, yy)[0, 1]
        if best is None or cov < best[0]: best = (cov, fp)
    fp = best[1]; fa = fp[..., 3] > 128; fy, fx = np.nonzero(fa); i0 = np.argmax(fx - fy); i1 = np.argmin(fx - fy)
    rx = xh - 160.0; ry = int(np.where(a[:, int(rx)])[0].max()) - 30.0; L = 0.8 * math.hypot(fx[i1] - fx[i0], fy[i1] - fy[i0]); d = np.array([-0.5, 0.866])
    flip = place(fp, W, H, ((fx[i0], fy[i0]), (fx[i1], fy[i1])), ((rx, ry), (rx + d[0] * L, ry + d[1] * L)))
    return body, jaw, flip, hinge, (rx, ry), top, (int(cx), xh), below, xh
def mouth_fill(top, hinge, ang, W, H, xl, xr, below):
    """the inside of the small mouth: dark pink-grey lining, from the upper lip down to the turned lip"""
    o = np.zeros((H, W, 4), np.float32); o[below] = (112, 82, 90, 255); jx, jy = hinge
    for x in range(xl + 2, xr - 3):
        yu = top[x] - 1.0; yl = top[x] + (x - jx) * math.sin(ang) + (top[x] - jy) * (math.cos(ang) - 1); g = int(round(yl - yu))
        t = min(1.0, (x - xl) / 8.0)
        for yy in range(max(0, g)):
            yi = int(yu) + yy
            if 0 <= yi < H: o[yi, x, :3] = np.array([122, 88, 96], np.float32) * (0.75 + 0.25 * (1 - yy / max(1, g))); o[yi, x, 3] = 255 * t
    return o
def frame(P, t, mouth, fin):
    body, jaw, flip, hinge, froot, top, (xl, xr), below, xh, mid = P; H, W = body.shape[:2]; ang = 0.20 * mouth
    jj = turn(jaw, hinge, ang); fill = mouth_fill(top, hinge, ang, W, H, xl, xr, below); ff = turn(flip, froot, 0.28 * fin)
    phi, D, ex = field(W, mid, kappa(W, t)); L = lambda q: warp(q, mid, phi, D, ex)
    out = over(over(over(L(fill), L(jj)), L(body)), L(ff)); return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGBA')
if __name__ == '__main__':
    od = sys.argv[1]; F = 12; sh = []
    for k in range(5):
        body, jaw, flip, hinge, froot, top, ext, below, xh = parts_of(k); mid = spine(body[..., 3] > 60)
        json.dump(dict(size=[body.shape[1], body.shape[0]], jaw_hinge=hinge, jaw_open_max=0.20, fin_joint=froot, fin_swing=0.28, note='beluga from tools/beluga_sheet.png; jaw hinged at the mouth corner'), open(f'{od}/beluga{k}.json', 'w'))
        P = (body, jaw, flip, hinge, froot, top, ext, below, xh, mid)
        fr = [frame(P, f / F, 0.5 + 0.5 * math.sin(2 * math.pi * f / F), math.sin(2 * math.pi * (f / F - 0.25))) for f in range(F)]
        g = [Image.alpha_composite(Image.new('RGBA', x.size, (150, 190, 215, 255)), x).convert('P', palette=Image.ADAPTIVE) for x in fr]
        g[0].save(f'{od}/beluga{k}_swim.gif', save_all=True, append_images=g[1:], duration=80, loop=0); sh.append(fr); print(k, flush=True)
    fr = sh[2]; w, h = fr[0].size; cs = Image.new('RGB', (w, h * 3), (150, 190, 215))
    for j, i in enumerate((0, 3, 6)): cs.paste(fr[i], (0, j * h), fr[i])
    cs.resize((w // 2, h * 3 // 2), Image.LANCZOS).save(f'{od}/beluga_swim.jpg', quality=82)
