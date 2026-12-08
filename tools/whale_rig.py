"""Stretch puppet for a whale sprite (the crew idea: parts on joints, a pose is a few numbers), now without seams.
Body: the picture is bent along its spine, every pixel column is turned by the local angle of the spine and carried along it (a smooth stretch, no cut lines).
The spine bend is a travelling wave from the fixed head to the tail; the flukes beat hardest.
Lower jaw: cut out of the sprite, extended backwards under the body, and hung on a hinge hidden under the head; the mouth opens by turning it about that hinge.
usage: whale_rig.py sheet.png outdir   (sheet = the six hand-made variations)  -> whale<k>.json, whale<k>_swim.gif, whale_swim.jpg"""
import sys, json, math, numpy as np, cv2
from PIL import Image, ImageDraw
from scipy import ndimage as nd
from scipy.ndimage import map_coordinates
PAD = 40
ITERS = 6      # fixed-point steps of the inverse map; very big bends need more
def variants(sheet):
    im = Image.open(sheet).convert('RGBA'); a = np.array(im)[..., 3] > 20; l, n = nd.label(a); out = []
    for i, s in enumerate(nd.find_objects(l)):
        if (l[s] == i + 1).sum() > 5000: out.append((s[1].start, s[0].start, s[1].stop, s[0].stop))
    out.sort(key=lambda b: (round(b[1] / 200), b[0])); return im, out
# The jaw is cut with a lasso: a closed outline drawn by hand around the real lower jaw (teeth, rim and tip) on the zoomed sprite, smoothed and
# rasterised with anti-aliasing. Points are for variation 3 (sprite 750 x 229, head to the right); the other variations get the same outline moved by
# their own right edge and jaw bottom.
JAW_LASSO = [(518, 154.6), (560, 154.2), (575, 153.4), (600, 153.4), (640, 152.4), (680, 150.8), (705, 150.0), (714, 151.5), (721, 154), (722.5, 157.5), (716, 161.5), (706, 164.5),
             (690, 167.5), (660, 169.8), (630, 170.4), (600, 168.6), (575, 166), (555, 162.6), (535, 159.6), (518, 157.6)]
TIP_CUT = [(703, 150.4), (712, 148.6), (720, 146.2), (727.5, 143.6), (731, 146), (731, 154), (703, 154)]
TEETH_REF = (643.7, 158.9)
def smooth_closed(pts, n=12):
    P = np.array(pts, float); m = len(P); out = []
    for i in range(m):
        p0, p1, p2, p3 = P[(i - 1) % m], P[i], P[(i + 1) % m], P[(i + 2) % m]
        for t in np.linspace(0, 1, n, endpoint=False):
            out.append(0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (-p0 + 3 * p1 - 3 * p2 + p3) * t ** 3))
    return out
def lasso_mask(pts, size, ss=4):
    W, H = size; m = Image.new('L', (W * ss, H * ss), 0); ImageDraw.Draw(m).polygon([(x * ss, y * ss) for x, y in smooth_closed(pts)], fill=255)
    return np.array(m.resize((W, H), Image.LANCZOS)).astype(np.float32) / 255.0
PARTS = 'res/art/animals/whale/parts'; JAWS = [0, 2, 3, 5]
FLIP_LASSO = [(486, 137), (498, 131), (510, 131), (521, 135), (523, 142), (517, 155), (503, 172), (485, 194), (463, 214), (442, 227), (428, 229), (421, 222), (424, 208), (437, 187), (452, 167), (468, 150)]
FLIP_ROOT, FLIP_TIP = (513.0, 134.0), (428.0, 226.0)
def teeth_of(a_):
    H, W = a_.shape[:2]; r = (a_[..., 0] > 200) & (a_[..., 1] > 185) & (a_[..., 2] > 150) & (a_[..., 3] > 200); r[:, :W - 260] = False; r[:int(H * 0.5)] = False; yy, xx = np.nonzero(r); return xx.mean(), yy.mean(), xx.min(), xx.max()
def darken(part, target, k):
    """a dark layer over a part from the sheet so it sits in the darkness of this whale (ivory teeth only a little)"""
    a = part.astype(np.float32); al = a[..., 3] > 40; ivory = (a[..., 0] > 190) & (a[..., 1] > 175) & (a[..., 2] > 140)
    mean = a[..., :3][al & ~ivory].mean(0); f = np.minimum(1.0, np.array(target, np.float32) * k / mean)
    a[..., :3] = np.where(ivory[..., None], a[..., :3] * 0.88, a[..., :3] * f); return a
def place(part, W, H, src_pts, dst_pts):
    """similarity warp of a part onto a W x H canvas so that two source points land on two destination points"""
    (ax, ay), (bx, by) = src_pts; (cx, cy), (dx_, dy_) = dst_pts; sv = np.array([bx - ax, by - ay]); dv = np.array([dx_ - cx, dy_ - cy])
    sc = np.hypot(*dv) / np.hypot(*sv); ang = math.atan2(dv[1], dv[0]) - math.atan2(sv[1], sv[0]); c, s_ = sc * math.cos(ang), sc * math.sin(ang)
    M = np.array([[c, -s_, cx - (c * ax - s_ * ay)], [s_, c, cy - (s_ * ax + c * ay)]], np.float32)
    pm = part.copy(); pm[..., :3] *= pm[..., 3:4] / 255.0; o = cv2.warpAffine(pm, M, (W, H), flags=cv2.INTER_LINEAR)
    al = o[..., 3:4]; o[..., :3] = np.where(al > 1, o[..., :3] * 255.0 / np.maximum(al, 1), 0); return o
def split_parts(spr, k):
    """body (jaw and flipper lifted off, the belly healed), jaw layer, flipper layer, hinges. The jaw and the fin come from the second sheet (parts/), darkened."""
    s = np.array(spr).astype(np.float32); H, W = s.shape[:2]; tx, ty, tx0, tx1 = teeth_of(s); dx = tx - TEETH_REF[0]; dy = ty - TEETH_REF[1]
    # body: lasso the old jaw and the old fin away
    jm = lasso_mask([(x + dx, y + dy) for x, y in JAW_LASSO], (W, H)); fm = lasso_mask([(x + dx, y + dy) for x, y in FLIP_LASSO], (W, H)); fm = nd.grey_dilation(fm, size=(15, 15))
    body = s.copy(); body[..., 3] *= (1 - jm); cut = lasso_mask([(x + dx, y + dy) for x, y in TIP_CUT], (W, H)); body[..., 3] *= (1 - cut)
    for x in range(W):                                                                           # nothing of the old jaw (not even its outline) stays below the head
        c = np.where(jm[:, x] > 0.2)[0]
        if len(c): body[c.min():, x, 3] = 0
    hole = (fm > 0.3); yy = np.arange(H)[:, None]; xl = int(450 + dx); xr = int(525 + dx); belly = np.interp(np.arange(W), [xl, xr], [158 + dy, 154 + dy])[None, :]
    inside = hole & (yy < belly); outside = hole & ~inside
    strip = (np.arange(W)[None, :] > xl - 70) & (np.arange(W)[None, :] < xr + 15) & (yy >= belly + 1.5) & (yy < belly + 90) & (np.arange(W)[None, :] < xr + 4)    # any rest of the old jaw or fin hanging below the belly line
    body[..., 3] = np.where(strip, 0, body[..., 3]); outside = outside | strip
    rgb = cv2.inpaint(np.clip(body[..., :3], 0, 255).astype(np.uint8), (inside * 255).astype(np.uint8), 6, cv2.INPAINT_TELEA).astype(np.float32)
    body[..., :3] = np.where(inside[..., None], rgb, body[..., :3]); body[..., 3] = np.where(inside, 255, np.where(outside, 0, body[..., 3]))
    ref = s[:int(H * 0.6), int(W * 0.62):W - 40][s[:int(H * 0.6), int(W * 0.62):W - 40, 3] > 200][:, :3].mean(0)        # the whale's own head colour = how dark it is
    # the jaw from the sheet: scaled by its teeth, laid on the old jaw line, hung on a hinge under the head
    jp = np.array(Image.open(f'{PARTS}/jaw{JAWS[k % 4]}.png')).astype(np.float32); jp = cv2.resize(jp, (jp.shape[1], int(jp.shape[0] * 0.6)), interpolation=cv2.INTER_AREA)   # the sheet's jaw is deeper than the whale's
    jr = (jp[..., 0] > 200) & (jp[..., 1] > 185) & (jp[..., 2] > 150) & (jp[..., 3] > 200); jy_, jx_ = np.nonzero(jr); sc = (tx1 - tx0) / max(1, jx_.max() - jx_.min())
    jp = darken(jp, ref, 1.1)
    src = ((jx_.min(), jy_.mean()), (jx_.max(), jy_.mean())); dst = ((tx0, ty - 5.0), (tx1, ty - 5.0)); jaw = place(jp, W, H, src, dst); jaw[:, :int(tx0 - 14)] = 0      # tucked up under the head; the thin back tail of the part is cut
    al = jaw[..., 3] > 128; top = {x: np.where(al[:, x])[0].min() for x in range(W) if al[:, x].any()}; xs0 = min(top)
    for x in range(xs0 + 6, max(top) - 30):                                                         # dark mouth lining over the jaw's top edge, turning with it
        t = top[x]; jaw[max(0, t - 7):t, x] = np.where(jaw[max(0, t - 7):t, x, 3:4] < 128, np.array([44, 36, 44, 255], np.float32), jaw[max(0, t - 7):t, x])
    hinge = (xs0 + 28.0, float(top[xs0 + 28]) + 4)
    # the fin from the sheet, darkened, laid on the old fin's line with its root as the joint
    fp = np.array(Image.open(f'{PARTS}/flip{k}.png')).astype(np.float32); fa = fp[..., 3] > 128; fy, fx = np.nonzero(fa); i0 = np.argmax(fx - fy); i1 = np.argmin(fx - fy)
    fp = darken(fp, ref, 1.3); root, tip = (fx[i0], fy[i0]), (fx[i1], fy[i1])
    flip = place(fp, W, H, (root, tip), ((FLIP_ROOT[0] + dx, FLIP_ROOT[1] + dy), (FLIP_TIP[0] + dx, FLIP_TIP[1] + dy)))
    return body, jaw, flip, hinge, (FLIP_ROOT[0] + dx, FLIP_ROOT[1] + dy)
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
    for _ in range(ITERS):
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
def frame(parts, t, mouth, fin=0.0):
    body, jaw, flip, hinge, froot, mid = parts; H, W = body.shape[:2]
    jj = turn(jaw, hinge, 0.15 * mouth); ff = turn(flip, froot, 0.30 * fin)
    phi, D, ex = field(W, mid, kappa(W, t)); L = lambda q: warp(q, mid, phi, D, ex)
    out = over(over(L(jj), L(body)), L(ff)); return Image.fromarray(np.clip(out, 0, 255).astype(np.uint8), 'RGBA')
OLD_HEAD = (91.5, 91.4, 105.7)      # how dark the first whales were (their head colour): the bodies of the new sheet are darkened to this
def whale_of(sheet, k):
    """the k-th whale of the second sheet, lassoed (edge-traced and filled) off its vignette background"""
    img = cv2.cvtColor(cv2.imread(sheet), cv2.COLOR_BGR2RGB); H, W = img.shape[:2]; g = cv2.GaussianBlur(cv2.cvtColor(img, cv2.COLOR_RGB2GRAY), (0, 0), 1.0)
    cy = (132, 300, 455, 620, 783, 942)[k]; x0, y0, x1, y1 = 40, cy - 108, 800, cy + 42
    e = np.zeros((H, W), np.uint8); e[y0:y1, x0:x1] = cv2.Canny(g[y0:y1, x0:x1], 14, 40); e = cv2.dilate(e, np.ones((3, 3), np.uint8), iterations=2)
    f = nd.binary_erosion(nd.binary_fill_holes(e > 0), np.ones((3, 3)), iterations=2); l, n = nd.label(f); m = l == (1 + int(np.argmax(nd.sum(f, l, range(1, n + 1)))))
    m = nd.binary_dilation(m, np.ones((3, 3)), iterations=1); m = nd.binary_erosion(m, np.ones((3, 3)), iterations=1)
    m = nd.binary_closing(m, np.ones((5, 5)), iterations=3); m = nd.binary_fill_holes(m); m = nd.gaussian_filter(m.astype(np.float32), 2.2) > 0.5          # fill notches and round the stair-steps of the traced edge
    ys, xs = np.nonzero(m)
    a = cv2.GaussianBlur((m * 255).astype(np.uint8), (0, 0), 0.7); c = Image.fromarray(np.dstack([img, a])).crop((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1)); o = Image.new('RGBA', (c.width, c.height + 100), (0, 0, 0, 0)); o.paste(c, (0, 0)); return o      # room below for the fin to swing
def parts_of(spr, k):
    """body darkened to the old whales, its own closed-mouth strip taken off, the jaw and the fin from the sheet (darkened) hung on joints"""
    s = np.array(spr).astype(np.float32); H, W = s.shape[:2]; al = s[..., 3] > 200
    head = s[:int(H * 0.6), int(W * 0.7):W - 30]; hm = head[head[..., 3] > 200][:, :3].mean(0); f = np.minimum(1.0, np.array(OLD_HEAD) / hm)
    lum0 = s[..., :3].mean(2).copy()
    s[..., :3] *= f                                                                                       # the dark layer over the body
    yb = lambda x: int(np.where(s[:, int(x), 3] > 128)[0].max())
    body = s.copy()
    cuts = {}
    for x in range(W - 200, W - 2):                                                                       # the closed-mouth strip along the belly is cut off (the jaw part replaces it)
        b = yb(x); n = 0
        while n < 13 and not (n > 3 and lum0[b - n, x] < 48): n += 1                                         # the pale strip down to its dark line
        cuts[x] = n
    xsr = sorted(cuts); arr = nd.median_filter(np.array([cuts[x] for x in xsr], float), size=15, mode='nearest'); arr = nd.uniform_filter1d(arr, 9, mode='nearest')      # one smooth cut line, no comb teeth
    for x, n in zip(xsr, arr): body[yb(x) - int(round(n * min(1.0, (x - (W - 200)) / 40.0))):, x, 3] = 0
    ref = OLD_HEAD
    jp = np.array(Image.open(f'{PARTS}/jaw{k}.png')).astype(np.float32); jp = cv2.resize(jp, (jp.shape[1], int(jp.shape[0] * 0.8)), interpolation=cv2.INTER_AREA)
    jp = darken(jp, ref, 1.1); ja = jp[..., 3] > 128; jy, jx = np.nonzero(ja); xl, xr = jx.min(), jx.max()
    xt, xb_ = W - 24.0, W - 214.0; yl, yr = yb(xb_) - 1.0, yb(xt - 3) - 1.0
    jaw = place(jp, W, H, ((xl, jy.mean()), (xr, jy.mean())), ((xb_, yb(xb_) - 8.0), (xt, yr + 10)))
    al2 = jaw[..., 3] > 128; top = {x: np.where(al2[:, x])[0].min() for x in range(W) if al2[:, x].any()}; xs0 = min(top)
    for x in range(xs0 + 6, max(top) - 30):                                                               # dark mouth lining over the jaw's top edge
        t = top[x]; jaw[max(0, t - 7):t, x] = np.where(jaw[max(0, t - 7):t, x, 3:4] < 128, np.array([44, 36, 44, 255], np.float32), jaw[max(0, t - 7):t, x])
    hinge = (xb_ + 14.0, yb(xb_) - 6.0)                                                                   # the back end of the jaw is the joint, and it sits inside the body (the body is drawn over it)
    fp = np.array(Image.open(f'{PARTS}/flip{k}.png')).astype(np.float32); fa = fp[..., 3] > 128; fy, fx = np.nonzero(fa); i0 = np.argmax(fx - fy); i1 = np.argmin(fx - fy)
    fp = darken(fp, ref, 1.3); r = W / 750.0; rx = W - 237.0 * r; ry = yb(rx) - 22.0 * r
    flip = place(fp, W, H, ((fx[i0], fy[i0]), (fx[i1], fy[i1])), ((rx, ry), (rx - 87 * r * 1.3, ry + 95 * r * 1.3)))
    return body, jaw, flip, hinge, (rx, ry)
if __name__ == '__main__':
    sheet, od = sys.argv[1], sys.argv[2]; F = 12; sh = []
    for k in range(6):
        spr = whale_of(sheet, k); body, jaw, flip, hinge, froot = parts_of(spr, k); mid = spine(np.array(spr)[..., 3] > 20); W, H = spr.size
        json.dump(dict(size=[W, H], jaw_hinge=hinge, jaw_open_max=0.15, fin_joint=froot, fin_swing=0.30, pose=dict(amp=0.07, wave=1.1, flukeBoost=1.7), note='whale, jaw and fin from tools/whale_sheet.png (lassoed, darkened to the first whales); body bent along its spine, jaw and fin on joints'), open(f'{od}/whale{k}.json', 'w'))
        spr.save(f'{od}/parts/whale{k}_body_raw.png')
        P = (body, jaw, flip, hinge, froot, mid); fr = [frame(P, f / F, 0.5 + 0.5 * math.sin(2 * math.pi * f / F), math.sin(2 * math.pi * (f / F - 0.25))) for f in range(F)]
        g = [Image.alpha_composite(Image.new('RGBA', x.size, (150, 190, 215, 255)), x).convert('P', palette=Image.ADAPTIVE) for x in fr]
        g[0].save(f'{od}/whale{k}_swim.gif', save_all=True, append_images=g[1:], duration=80, loop=0); sh.append(fr); print(k, flush=True)
    fr = sh[3]; w, h = fr[0].size; cs = Image.new('RGB', (w // 2 * 2, h // 2 * 3), (150, 190, 215))
    for j in range(6):
        tt = fr[j * 2].resize((w // 2, h // 2), Image.LANCZOS); cs.paste(tt, ((j % 2) * (w // 2), (j // 2) * (h // 2)), tt)
    cs.save(f'{od}/whale_swim.jpg', quality=82)
