"""Narwhal puppet (same idea as the sperm whale and humpback rigs): the whale bends along its spine (the head and the tusk stay rigid), the lower lip is cut out of the body at the
hand-drawn mouth seam and hinged at the mouth corner so the small mouth opens, and the side fin swings on its root.
usage: narwhal_rig.py outdir      (parts from res/art/animals/narwhal/parts, cut from tools/narwhal_sheet.png)"""
import sys, json, math, numpy as np, cv2
from PIL import Image
from scipy import ndimage as nd
sys.path.insert(0, 'tools')
from whale_rig import turn, warp, field, over, spine, place
PARTS = 'res/art/animals/narwhal/parts'; PADB = 90
SEAM = [(-1, 12), (-12, 17), (-25, 21), (-38, 22), (-50, 21), (-57, 20)]      # offsets from the snout (where the tusk comes out), drawn by hand on the zoomed head
def load(nm, k): return np.array(Image.open(f'{PARTS}/{nm}{k}.png')).astype(np.float32)
def head_of(a):
    """x of the snout (the body is much thicker than the tusk) and the tusk's centre line there"""
    h = a.sum(0); xs = np.where(h > 40)[0]; xh = int(xs.max()); ys = np.where(a[:, xh + 18])[0]; return xh, float(ys.mean())
def kappa(W, t, xh, A=0.075, wave=1.1, boost=1.7, N=16):
    x = np.arange(W); s = np.clip((xh - x) / float(xh), 0, 1); env = 0.10 + 0.90 * s ** 1.5; fk = 1 + (boost - 1) * np.clip((s - 0.88) / 0.08, 0, 1)
    return A * env * fk * np.sin(2 * np.pi * (t - wave * s)) / (W / N) * (x < xh - 30)
def parts_of(k):
    b = load('body', k); h0, W = b.shape[:2]; H = h0 + PADB; body = np.zeros((H, W, 4), np.float32); body[:h0] = b
    a = body[..., 3] > 128; xh, yc = head_of(a); pts = [(xh + dx, yc + dy) for dx, dy in SEAM]
    px = np.array([p[0] for p in pts])[::-1]; py = np.array([p[1] for p in pts])[::-1]; X = np.arange(W)[None, :].repeat(H, 0); Y = np.arange(H)[:, None].repeat(W, 1)
    seam_y = np.interp(np.arange(W), px, py, left=py[0] + 40, right=py[-1]); cx = pts[-1][0]
    below = (Y > seam_y[None, :]) & (X >= cx - 14) & (X <= xh + 4) & a
    jaw = body.copy(); jaw[..., 3] *= below
    ramp = np.clip((X - (cx - 4)) / 14.0, 0, 1); sm = cv2.GaussianBlur((below * ramp).astype(np.float32), (0, 0), 0.7); body[..., 3] *= (1 - sm)
    top = {x: float(seam_y[x]) for x in range(int(cx), xh + 1)}; hinge = (cx + 5.0, pts[-1][1] - 1.0)
    best = None
    for nm in ('flipL', 'flipR'):
        fp = load(nm, k); yy, xx = np.nonzero(fp[..., 3] > 128); cov = np.cov(xx, yy)[0, 1]
        if best is None or cov < best[0]: best = (cov, fp)
    fp = best[1]; fa = fp[..., 3] > 128; fy, fx = np.nonzero(fa); i0 = np.argmax(fx - fy); i1 = np.argmin(fx - fy)
    rx = xh - 118.0; ry = int(np.where(a[:, int(rx)])[0].max()) - 30.0; L = 0.9 * math.hypot(fx[i1] - fx[i0], fy[i1] - fy[i0]); d = np.array([fx[i1] - fx[i0], fy[i1] - fy[i0]], float); d /= np.hypot(*d)
    flip = place(fp, W, H, ((fx[i0], fy[i0]), (fx[i1], fy[i1])), ((rx, ry), (rx + d[0] * L, ry + d[1] * L)))
    return body, jaw, flip, hinge, (rx, ry), top, (int(cx), xh), below, xh
def mouth_fill(top, hinge, ang, W, H, xl, xr, below):
    """the inside of the small mouth: dark pink-grey lining, from the upper lip down to the turned lip"""
    o = np.zeros((H, W, 4), np.float32); o[below] = (66, 46, 54, 255); jx, jy = hinge
    for x in range(xl + 2, xr - 3):
        yu = top[x] - 1.0; yl = top[x] + (x - jx) * math.sin(ang) + (top[x] - jy) * (math.cos(ang) - 1); g = int(round(yl - yu))
        t = min(1.0, (x - xl) / 8.0)
        for yy in range(max(0, g)):
            yi = int(yu) + yy
            if 0 <= yi < H: o[yi, x, :3] = np.array([72, 50, 58], np.float32) * (0.75 + 0.25 * (1 - yy / max(1, g))); o[yi, x, 3] = 255 * t
    return o
def frame(P, t, mouth, fin):
    body, jaw, flip, hinge, froot, top, (xl, xr), below, xh, mid = P; H, W = body.shape[:2]; ang = 0.24 * mouth
    jj = turn(jaw, hinge, ang); fill = mouth_fill(top, hinge, ang, W, H, xl, xr, below); ff = turn(flip, froot, 0.28 * fin)
    phi, D, ex = field(W, mid, kappa(W, t, xh)); L = lambda q: warp(q, mid, phi, D, ex)
    out = over(over(over(L(fill), L(jj)), L(body)), L(ff)); return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGBA')
if __name__ == '__main__':
    od = sys.argv[1]; F = 12; sh = []
    for k in range(5):
        body, jaw, flip, hinge, froot, top, ext, below, xh = parts_of(k); a = body[..., 3] > 60; a[:, xh - 5:] = False; mid = spine(a) if True else None
        json.dump(dict(size=[body.shape[1], body.shape[0]], head_x=xh, jaw_hinge=hinge, jaw_open_max=0.24, fin_joint=froot, fin_swing=0.28, note='narwhal from tools/narwhal_sheet.png; head and tusk rigid, lip hinged at the mouth corner'), open(f'{od}/narwhal{k}.json', 'w'))
        P = (body, jaw, flip, hinge, froot, top, ext, below, xh, mid)
        fr = [frame(P, f / F, 0.5 + 0.5 * math.sin(2 * math.pi * f / F), math.sin(2 * math.pi * (f / F - 0.25))) for f in range(F)]
        g = [Image.alpha_composite(Image.new('RGBA', x.size, (150, 190, 215, 255)), x).convert('P', palette=Image.ADAPTIVE) for x in fr]
        g[0].save(f'{od}/narwhal{k}_swim.gif', save_all=True, append_images=g[1:], duration=80, loop=0); sh.append(fr); print(k, flush=True)
    fr = sh[2]; w, h = fr[0].size; cs = Image.new('RGB', (w, h * 3), (150, 190, 215))
    for j, i in enumerate((0, 3, 6)): cs.paste(fr[i], (0, j * h), fr[i])
    cs.resize((w // 2, h * 3 // 2), Image.LANCZOS).save(f'{od}/narwhal_swim.jpg', quality=82)
