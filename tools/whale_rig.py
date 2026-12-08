"""Stretch puppet for a whale sprite (the crew idea: parts on joints, a pose is a few numbers), now without seams.
Body: the picture is bent along its spine, every pixel column is turned by the local angle of the spine and carried along it (a smooth stretch, no cut lines).
The spine bend is a travelling wave from the fixed head to the tail; the flukes beat hardest.
Lower jaw: cut out of the sprite, extended backwards under the body, and hung on a hinge hidden under the head; the mouth opens by turning it about that hinge.
usage: whale_rig.py sheet.png outdir   (sheet = the six hand-made variations)  -> whale<k>.json, whale<k>_swim.gif, whale_swim.jpg"""
import sys, json, math, numpy as np
from PIL import Image
from scipy import ndimage as nd
from scipy.ndimage import map_coordinates
PAD = 40
def variants(sheet):
    im = Image.open(sheet).convert('RGBA'); a = np.array(im)[..., 3] > 20; l, n = nd.label(a); out = []
    for i, s in enumerate(nd.find_objects(l)):
        if (l[s] == i + 1).sum() > 5000: out.append((s[1].start, s[0].start, s[1].stop, s[0].stop))
    out.sort(key=lambda b: (round(b[1] / 200), b[0])); return im, out
def split_jaw(spr):
    """returns body (jaw removed, dark lip left), jaw (cut-out) and the extension under the body, plus the hinge point"""
    s = np.array(spr).astype(np.float32); H, W = s.shape[:2]; a = s[..., 3] > 20; lum = s[..., :3].mean(2)
    yb = np.array([np.where(a[:, x])[0].max() if a[:, x].any() else 0 for x in range(W)]); m = np.zeros_like(a)
    for x in range(W - 250, W):
        r0 = max(0, yb[x] - 26); m[r0:yb[x] + 1, x] = a[r0:yb[x] + 1, x] & (lum[r0:yb[x] + 1, x] > 88)
    l, n = nd.label(m); big = l == (1 + int(np.argmax(nd.sum(m, l, range(1, n + 1)))))
    big = nd.binary_closing(big, np.ones((5, 5)), iterations=2); big = nd.binary_fill_holes(big); big = nd.binary_dilation(big, np.ones((3, 3))) & a
    xs = np.where(big.any(0))[0]; xs0 = int(xs.min()); jaw = s.copy(); jaw[~big] = 0
    body = s.copy(); body[big] = 0
    # a dark lip where the jaw was, so the mouth is never an open hole
    lip = big & (np.arange(H)[:, None] < np.array([np.where(big[:, x])[0].min() + 7 if big[:, x].any() else 0 for x in range(W)])[None, :])
    body[lip] = (46, 36, 44, 255)
    xm0 = int(xs.max())
    for x in range(xm0 - 24, W):                            # no lip stub at the very front, the end of the jaw is simply cut
        if big[:, x].any(): body[int(np.where(big[:, x])[0].min()) - 6:, x] = 0
    # extension: the jaw carried back under the body to a hinge, filled with the jaw's own colour
    xh = max(0, xs0 - 55); col = jaw[:, xs0:xs0 + 8][big[:, xs0:xs0 + 8]][:, :3].mean(0)
    top = np.array([np.where(big[:, x])[0].min() if big[:, x].any() else 0 for x in range(W)]); bot = np.array([np.where(big[:, x])[0].max() if big[:, x].any() else 0 for x in range(W)])
    ext = np.zeros_like(s); t0, b0 = top[xs0], bot[xs0]
    for x in range(xh, xs0):
        f = (x - xh) / max(1, xs0 - xh); t = t0 - 8 * (1 - f); b = b0 - 3 - 9 * (1 - f)
        ext[int(t):int(b) + 1, x, :3] = col; ext[int(t):int(b) + 1, x, 3] = 255
    xm = int(xs.max()); jaw[:, xm - 12:] = 0; big[:, xm - 12:] = False; xm -= 12
    for x in range(xm - 22, xm + 1):                        # cut the upturned hook at the front end of the jaw: keep only the lower rim there
        if big[:, x].any(): b = int(bot[x]); jaw[:max(0, b - 7 + (x - xm + 22) // 3), x] = 0; top[x] = b - 7
    for x in range(xs0, xm - 24):                           # a dark mouth-lining strip above the jaw that turns with it, so an open mouth shows a lining and never a gap
        if big[:, x].any():
            t = int(top[x]); jaw[max(0, t - 9):t, x] = (46, 36, 44, 255)
    for x in range(xh, xs0): t = int(ext[:, x, 3].argmax()); ext[max(0, t - 9):t, x] = (46, 36, 44, 255)
    return body, jaw, ext, (float(xh), float((t0 + b0) / 2 - 3)), big
def spine(body_alpha):
    H, W = body_alpha.shape; mid = np.zeros(W)
    for x in range(W):
        c = np.where(body_alpha[:, x])[0]; mid[x] = (c.min() + c.max()) / 2 if len(c) else H / 2
    return np.convolve(np.pad(mid, 8, mode='edge'), np.ones(17) / 17, 'valid')
def kappa(W, t, A=0.07, wave=1.1, boost=1.7, N=16):
    """bend per pixel (rad) along the body at stroke phase t; 0 at the head (right end), strongest at the tail"""
    x = np.arange(W); s = 1 - x / (W - 1); env = 0.10 + 0.90 * s ** 1.5; fk = 1 + (boost - 1) * np.clip((s - 0.88) / 0.08, 0, 1)
    return A * env * fk * np.sin(2 * np.pi * (t - wave * s)) / (W / N) * (s < 0.995)
def field(W, mid, kap):
    phi = np.cumsum(kap[::-1])[::-1]; phi = phi - phi[-1] * 0                           # angle of the spine at x: the bend summed from the head
    D = -np.cumsum(np.sin(phi)[::-1])[::-1] + np.sin(phi)[-1]; ex = np.cumsum((1 - np.cos(phi))[::-1])[::-1]
    return phi, D - D[-1], ex - ex[-1]
def warp(layer, mid, phi, D, ex):
    """stretch the layer (H,W,4) along the bent spine; canvas has PAD around"""
    H, W = layer.shape[:2]; OH, OW = H + 2 * PAD, W + 2 * PAD
    Xo, Yo = np.meshgrid(np.arange(OW) - PAD, np.arange(OH) - PAD); x = Xo.astype(np.float64); xi = np.arange(W)
    f = lambda tab, q: np.interp(q, xi, tab)
    for _ in range(6):
        c = np.cos(f(phi, x)); v = (Yo - f(mid, x) - f(D, x)) / c; x = np.clip(Xo - f(ex, x) + v * np.sin(f(phi, x)), -2, W + 1)
    v = (Yo - f(mid, x) - f(D, x)) / np.cos(f(phi, x)); sy = f(mid, x) + v
    pm = layer.copy(); pm[..., :3] *= pm[..., 3:4] / 255.0; out = np.zeros((OH, OW, 4), np.float32)
    for ch in range(4): out[..., ch] = map_coordinates(pm[..., ch], [sy, x], order=1, mode='constant', cval=0)
    al = out[..., 3:4]; out[..., :3] = np.where(al > 1, out[..., :3] * 255.0 / np.maximum(al, 1), 0); return out
def turn(layer, hinge, ang):
    """rotate a whole layer about the hinge (jaw opening): positive = the tip drops"""
    H, W = layer.shape[:2]; c, s = math.cos(ang), math.sin(ang); jx, jy = hinge; Y, X = np.mgrid[0:H, 0:W].astype(np.float64)
    sx = c * (X - jx) + s * (Y - jy) + jx; sy = -s * (X - jx) + c * (Y - jy) + jy
    pm = layer.copy(); pm[..., :3] *= pm[..., 3:4] / 255.0; out = np.zeros_like(pm)
    for ch in range(4): out[..., ch] = map_coordinates(pm[..., ch], [sy, sx], order=1, mode='constant')
    al = out[..., 3:4]; out[..., :3] = np.where(al > 1, out[..., :3] * 255.0 / np.maximum(al, 1), 0); return out
def over(base, top):
    a = top[..., 3:4] / 255.0; b = base[..., 3:4] / 255.0; oa = a + b * (1 - a)
    rgb = np.where(oa > 0, (top[..., :3] * a + base[..., :3] * b * (1 - a)) / np.maximum(oa, 1e-6), 0); return np.concatenate([rgb, oa * 255], -1)
def frame(parts, t, mouth):
    body, jaw, ext, hinge, mid = parts; H, W = body.shape[:2]
    jj = turn(jaw, hinge, 0.085 * mouth); ee = turn(ext, hinge, 0.085 * mouth)
    phi, D, ex = field(W, mid, kappa(W, t)); L = lambda q: warp(q, mid, phi, D, ex)
    # order: extension under the body, the body, then the jaw's visible part in front
    out = over(over(L(ee), L(body)), L(jj)); return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGBA')
if __name__ == '__main__':
    sheet, od = sys.argv[1], sys.argv[2]; im, bb = variants(sheet); F = 12; sh = []
    for k, b in enumerate(bb):
        spr = im.crop(b); body, jaw, ext, hinge, big = split_jaw(spr); mid = spine(np.array(spr)[..., 3] > 20); W, H = spr.size
        json.dump(dict(size=[W, H], hinge=hinge, jaw_open_max=0.085, pose=dict(amp=0.07, wave=1.1, flukeBoost=1.7), note='slice-free bend of the whole picture along its spine; jaw layer + extension hang on the hinge'), open(f'{od}/whale{k}.json', 'w'))
        P = (body, jaw, ext, hinge, mid); fr = [frame(P, f / F, 0.5 + 0.5 * math.sin(2 * math.pi * f / F)) for f in range(F)]
        g = [Image.alpha_composite(Image.new('RGBA', x.size, (150, 190, 215, 255)), x).convert('P', palette=Image.ADAPTIVE) for x in fr]
        g[0].save(f'{od}/whale{k}_swim.gif', save_all=True, append_images=g[1:], duration=80, loop=0); sh.append(fr); print(k, flush=True)
    fr = sh[3]; w, h = fr[0].size; cs = Image.new('RGB', (w // 2 * 2, h // 2 * 3), (150, 190, 215))
    for j in range(6):
        tt = fr[j * 2].resize((w // 2, h // 2), Image.LANCZOS); cs.paste(tt, ((j % 2) * (w // 2), (j // 2) * (h // 2)), tt)
    cs.save(f'{od}/whale_swim.jpg', quality=82)
