"""The Legend of Qdar Coast: red hair, a long braided beard with silver rings set with obsidian, one milky blind eye."""
import cv2, numpy as np
from headmix import *
from beard import *
from crew import fade_bottom
RED = [(18, 30, 98), (26, 46, 140), (34, 64, 172), (42, 82, 196), (54, 102, 212), (16, 26, 74), (30, 54, 156), (24, 40, 120)]
RED_BGR = (34, 62, 172)
def crop_bottom(im, pad=3):
    ys = np.nonzero(im[..., 3] > 8)[0]; return im[:ys.max() + 1 + pad]
def blind_eye(im, cx, cy, rx=4.0, ry=2.5, scar_pts=None):
    """a milky, clouded eye and a pale scar through it, painted at 4x"""
    S4 = 4; big = cv2.resize(im, None, fx=S4, fy=S4, interpolation=cv2.INTER_CUBIC); rgb = big[..., :3].astype(np.float32)
    m = np.zeros(big.shape[:2], np.float32); cv2.ellipse(m, (int(cx * S4), int(cy * S4)), (int(rx * S4), int(ry * S4)), -8, 0, 360, 1, -1, cv2.LINE_AA); m = cv2.GaussianBlur(m, (0, 0), 1.2)
    yy, xx = np.mgrid[0:big.shape[0], 0:big.shape[1]].astype(np.float32); d = np.clip(1 - (((xx - cx * S4) / (rx * S4)) ** 2 + ((yy - cy * S4) / (ry * S4)) ** 2), 0, 1)
    milk = np.array([186, 196, 192], np.float32) * (0.78 + 0.3 * d[..., None]) + 0   # cloudy white-blue, lit in the middle
    rgb = rgb * (1 - m[..., None] * 0.92) + milk * m[..., None] * 0.92
    pup = np.zeros(big.shape[:2], np.float32); cv2.circle(pup, (int((cx + .6) * S4), int(cy * S4)), int(1.0 * S4), 1, -1, cv2.LINE_AA); pup = cv2.GaussianBlur(pup, (0, 0), 1.6) * 0.35
    rgb = rgb * (1 - pup[..., None]) + np.array([95, 100, 98], np.float32) * pup[..., None]
    lid = np.zeros(big.shape[:2], np.float32); cv2.ellipse(lid, (int(cx * S4), int((cy - ry * 0.95) * S4)), (int(rx * 1.1 * S4), int(ry * 0.6 * S4)), -8, 180, 360, 1, 1, cv2.LINE_AA)
    lid = cv2.GaussianBlur(lid, (0, 0), 1.3) * 0.7; rgb = rgb * (1 - lid[..., None]) + np.array([40, 52, 80], np.float32) * lid[..., None]        # the upper lid's shadow
    if scar_pts:
        sc = np.zeros(big.shape[:2], np.float32); pts = np.array([(int(x * S4), int(y * S4)) for x, y in scar_pts], np.int32).reshape(-1, 1, 2)
        cv2.polylines(sc, [pts], False, 1, int(1.0 * S4), cv2.LINE_AA); sc = cv2.GaussianBlur(sc, (0, 0), 1.1)
        edge = cv2.GaussianBlur(sc, (0, 0), 3.0) - sc * 0.6
        rgb = rgb * (1 - np.clip(edge, 0, 1)[..., None] * 0.35) + np.array([120, 120, 190], np.float32) * np.clip(edge, 0, 1)[..., None] * 0.0      # a faint shadow around the ridge
        rgb = rgb * (1 - sc[..., None] * 0.85) + np.array([150, 150, 205], np.float32) * sc[..., None] * 0.8                                         # the pale ridge
    out = np.dstack([np.clip(rgb, 0, 255).astype(np.uint8), big[..., 3]]); return cv2.resize(out, (im.shape[1], im.shape[0]), interpolation=cv2.INTER_AREA)
def freckles(im, hid, n=90, seed=3, region=((52, 22), (76, 50))):
    r = np.random.RandomState(seed); out = im[..., :3].astype(np.float32); sm = skin_mask(im, hid)
    layer = np.zeros(im.shape[:2], np.float32)
    for _ in range(n):
        x, y = r.randint(region[0][0], region[1][0]), r.randint(region[0][1], region[1][1]); layer[y, x] = r.uniform(.25, .6)
    layer = cv2.GaussianBlur(layer, (0, 0), 0.55) * 3.2 * sm
    out = out * (1 - layer[..., None] * .5) + np.array([60, 105, 160], np.float32) * layer[..., None] * .5; return np.dstack([np.clip(out, 0, 255).astype(np.uint8), im[..., 3]])
def swept_hair(im, pal, n=1100, seed=21, S=4):
    """long hair combed back from the hairline, over the skull, falling behind the ear to the shoulders"""
    H, W = im.shape[:2]; r = np.random.RandomState(seed); lay = np.zeros((H * S, W * S, 3), np.uint8); al = np.zeros((H * S, W * S), np.uint8)
    P = lambda x, y: (int(round(x * S)), int(round(y * S)))
    def bez(p0, p1, p2, p3, t): return tuple((1 - t) ** 3 * a + 3 * (1 - t) ** 2 * t * b + 3 * (1 - t) * t ** 2 * c + t ** 3 * d for a, b, c, d in zip(p0, p1, p2, p3))
    # a dark base so no gaps show between strands
    sil = np.array([P(61, 13), P(55, 6), P(45, 2.5), P(35, 5), P(28.5, 14), P(28, 34), P(30, 48), P(36, 44), P(37, 28), P(46, 22), P(58, 18)], np.int32)
    cv2.fillPoly(lay, [sil], shade(pal[len(pal) // 2], 0.42)); cv2.fillPoly(al, [sil], 255)
    for i in r.permutation(n):
        u = r.uniform(); lock = int(u * 9); lr = np.random.RandomState(900 + lock)
        p0 = (62 - 24 * u + r.uniform(-1.5, 1.5), 12.5 - 9 * u + r.uniform(-.8, .8))
        w = float(np.clip(u * 0.8 + r.uniform(-.25, .45), 0, 1))                          # where on the back of the skull this strand ends up: the strands fan over the whole skull
        p2 = (28.6 + r.uniform(-1.0, 1.2) + 1.2 * w, 12 + 25 * w + r.uniform(-1.5, 1.5))
        p1 = ((p0[0] + p2[0]) / 2 + 2, (p0[1] + p2[1]) / 2 - 3.5 + r.uniform(-1, 1))
        p3 = (26 + lr.uniform(-3, 9) + r.uniform(-1.2, 1.2), 54 + lr.uniform(0, 24) + r.uniform(-2, 2))
        c = pal[r.randint(len(pal))]; th = r.uniform(1.2, 2.1); wv = lr.uniform(0, 6.28)
        pts = []
        for t in np.linspace(0, 1, 34):
            x, y = bez(p0, p1, p2, p3, t); x += 1.3 * np.sin(wv + t * 9) * t * t; pts.append((x, y))
        for j in range(len(pts) - 1):
            t = j / 33; f = (0.7 + 0.55 * np.sin(np.pi * min(1, t * 1.2)) * 0.5 + 0.3 * u) * r.uniform(0.9, 1.1)
            cv2.line(lay, P(*pts[j]), P(*pts[j + 1]), shade(c, f), max(1, int(th * S * 0.5)), cv2.LINE_AA); cv2.line(al, P(*pts[j]), P(*pts[j + 1]), 255, max(1, int(th * S * 0.5)), cv2.LINE_AA)
    lay = cv2.resize(lay, (W, H), interpolation=cv2.INTER_AREA); al = cv2.resize(al, (W, H), interpolation=cv2.INTER_AREA)
    a_b = al[..., None].astype(np.float32) / 255; a_h = im[..., 3:4].astype(np.float32) / 255
    out = lay.astype(np.float32) * a_b + im[..., :3].astype(np.float32) * (1 - a_b)
    return np.dstack([np.clip(out, 0, 255).astype(np.uint8), (np.clip(a_b + a_h * (1 - a_b), 0, 1)[..., 0] * 255).astype(np.uint8)])
LONG_HAIR = False
def blind_eye2(im, S8=8):
    """a clouded, blind eye with lids, brow and a stitched scar: painted at 8x on the existing face"""
    big = cv2.resize(im, None, fx=S8, fy=S8, interpolation=cv2.INTER_CUBIC); rgb = big[..., :3].astype(np.float32); Hh, Ww = big.shape[:2]
    X = lambda x: x * S8; r8 = np.random.RandomState(5)
    def pts(lst): return np.array([(int(X(x)), int(X(y))) for x, y in lst], np.int32).reshape(-1, 1, 2)
    yy, xx = np.mgrid[0:Hh, 0:Ww].astype(np.float32)
    # 1. the opening of the eye (almond)
    op = pts([(61.2, 31.8), (62.6, 30.3), (64.6, 29.4), (67, 29.1), (69.3, 29.5), (71.4, 30.4), (73.0, 31.5), (71.8, 32.5), (69.5, 33.2), (66.8, 33.3), (64.0, 33.0), (62.2, 32.5)])
    m = np.zeros((Hh, Ww), np.float32); cv2.fillPoly(m, [op], 1.0, cv2.LINE_AA); m = cv2.GaussianBlur(m, (0, 0), S8 * 0.12)
    cx, cy = X(67.3), X(31.3)
    d = np.sqrt(((xx - cx) / X(6.2)) ** 2 + ((yy - cy) / X(2.3)) ** 2)
    sclera = np.array([140, 152, 148], np.float32) + np.array([30, 26, 26], np.float32) * np.clip(1 - d, 0, 1)[..., None]       # milky, a little blue-grey, lit in the middle
    # iris: a cloudy grey-blue disk with a darker ring and fine streaks
    di = np.sqrt((xx - X(67.6)) ** 2 + (yy - X(31.2)) ** 2) / X(1.95); ang = np.arctan2(yy - X(31.2), xx - X(67.6))
    streak = 0.5 + 0.5 * np.sin(ang * 23 + 3 * np.sin(ang * 5)); iris = np.clip(1 - (di - 0.9) * 10, 0, 1)
    icol = np.array([112, 126, 126], np.float32) * (0.8 + 0.3 * streak[..., None]); ring = np.clip((di - 0.55) * 3.2, 0, 1) * iris
    icol = icol * (1 - ring[..., None] * 0.5)
    eye = sclera * (1 - iris[..., None] * 0.85) + icol * iris[..., None] * 0.85
    dp = np.sqrt((xx - X(67.9)) ** 2 + (yy - X(31.3)) ** 2) / X(0.78); pup = np.clip(1 - (dp - 0.8) * 3, 0, 1) * 0.8
    eye = eye * (1 - pup[..., None]) + np.array([48, 50, 56], np.float32) * pup[..., None]                                          # a dull, smeared pupil
    haze = np.clip(1 - np.sqrt(((xx - X(66.9)) / X(3.8)) ** 2 + ((yy - X(30.6)) / X(1.3)) ** 2), 0, 1) * 0.22
    eye = eye * (1 - haze[..., None]) + np.array([238, 240, 236], np.float32) * haze[..., None]                                     # the milky film over the cornea
    spec = np.clip(1 - np.sqrt((xx - X(66.5)) ** 2 + (yy - X(30.4)) ** 2) / X(0.42), 0, 1) * 0.8; eye = eye * (1 - spec[..., None]) + 246 * spec[..., None]
    # the upper lid throws a shadow on the ball; the lower lid is lit
    t = np.clip((yy - X(29.0)) / X(2.8), 0, 1); lid = (1 - t) ** 1.4 * 0.78
    eye = eye * (1 - lid[..., None]) + np.array([46, 60, 92], np.float32) * lid[..., None]
    rgb = rgb * (1 - m[..., None]) + eye * m[..., None]
    # veins in the corners
    for (x0, y0, x1, y1) in [(61.6, 31.8, 63.6, 31.4), (61.8, 32.2, 63.4, 32.6), (72.6, 31.6, 71.0, 31.9), (72.4, 31.9, 70.9, 32.6)]:
        v = np.zeros((Hh, Ww), np.float32); cv2.line(v, (int(X(x0)), int(X(y0))), (int(X(x1)), int(X(y1))), 1, max(1, int(S8 * 0.16)), cv2.LINE_AA); v = cv2.GaussianBlur(v, (0, 0), 1.2) * m * 0.55
        rgb = rgb * (1 - v[..., None]) + np.array([70, 76, 170], np.float32) * v[..., None]
    # lash line on top, a soft lower lid line below
    ll = np.zeros((Hh, Ww), np.float32); cv2.polylines(ll, [op[:7]], False, 1, int(S8 * 0.5), cv2.LINE_AA); ll = cv2.GaussianBlur(ll, (0, 0), S8 * 0.12) * 0.85
    rgb = rgb * (1 - ll[..., None]) + np.array([28, 36, 58], np.float32) * ll[..., None]
    lo = np.zeros((Hh, Ww), np.float32); cv2.polylines(lo, [op[6:]], False, 1, int(S8 * 0.3), cv2.LINE_AA); lo = cv2.GaussianBlur(lo, (0, 0), S8 * 0.15) * 0.5
    rgb = rgb * (1 - lo[..., None]) + np.array([60, 74, 120], np.float32) * lo[..., None]
    # a puffy, drooping lid fold above and a bag below
    fold = np.zeros((Hh, Ww), np.float32); cv2.polylines(fold, [pts([(61.6, 29.9), (64, 28.5), (67, 28.0), (70.5, 28.6), (72.8, 29.8)])], False, 1, int(S8 * 0.45), cv2.LINE_AA); fold = cv2.GaussianBlur(fold, (0, 0), S8 * 0.3) * 0.5
    rgb = rgb * (1 - fold[..., None]) + np.array([40, 54, 88], np.float32) * fold[..., None]
    # 2. the scar: through the brow, the lids and the cheek; a pale raised ridge with dark edges and stitch marks
    path = [(60.3, 16.5), (62.3, 21.8), (63.8, 26.0), (65.4, 30.2), (67.0, 33.8), (69.0, 38.2), (71.0, 42.4), (72.6, 46.2)]
    path = [(x + 0.55 * np.sin(i * 2.1 + 0.6), y) for i, (x, y) in enumerate(path)]
    sp = np.array([(X(x), X(y)) for x, y in path], np.float32); pl = pts(path)
    def ridge(w, blur): s = np.zeros((Hh, Ww), np.float32); cv2.polylines(s, [pl], False, 1, int(S8 * w), cv2.LINE_AA); return cv2.GaussianBlur(s, (0, 0), S8 * blur)
    shadow = ridge(1.9, .35) - ridge(0.8, .2); shadow = np.clip(shadow, 0, 1) * 0.5
    rgb = rgb * (1 - shadow[..., None]) + np.array([54, 66, 112], np.float32) * shadow[..., None]
    core = np.clip(ridge(0.8, .14) * 1.3, 0, 1); rgb = rgb * (1 - core[..., None] * 0.6) + np.array([150, 158, 214], np.float32) * core[..., None] * 0.6
    hl = np.zeros((Hh, Ww), np.float32); hp = pts([(x - 0.18, y) for x, y in path]); cv2.polylines(hl, [hp], False, 1, int(S8 * 0.28), cv2.LINE_AA); hl = cv2.GaussianBlur(hl, (0, 0), S8 * 0.1) * 0.4
    rgb = rgb * (1 - hl[..., None]) + np.array([228, 230, 250], np.float32) * hl[..., None]
    # stitch marks across the scar (not over the eye)
    for (x, y, ang) in [(61.2, 19.2, 20), (62.6, 23.4, 18), (68.2, 36.6, 24), (70.0, 40.4, 24), (71.6, 44.2, 20)]:
        a = np.deg2rad(ang); dx, dy = np.cos(a) * 1.15, -np.sin(a) * 1.15 + 0.0
        tk = np.zeros((Hh, Ww), np.float32); cv2.line(tk, (int(X(x - dx)), int(X(y - dy))), (int(X(x + dx)), int(X(y + dy))), 1, max(1, int(S8 * 0.26)), cv2.LINE_AA); tk = cv2.GaussianBlur(tk, (0, 0), S8 * 0.08)
        rgb = rgb * (1 - tk[..., None] * 0.85) + np.array([74, 84, 128], np.float32) * tk[..., None] * 0.85
        tp = np.zeros((Hh, Ww), np.float32); cv2.circle(tp, (int(X(x - dx)), int(X(y - dy))), max(1, int(S8 * 0.2)), 1, -1, cv2.LINE_AA); cv2.circle(tp, (int(X(x + dx)), int(X(y + dy))), max(1, int(S8 * 0.2)), 1, -1, cv2.LINE_AA); tp = cv2.GaussianBlur(tp, (0, 0), S8 * 0.08)
        rgb = rgb * (1 - tp[..., None] * 0.7) + np.array([50, 56, 96], np.float32) * tp[..., None] * 0.7
    out = np.dstack([np.clip(rgb, 0, 255).astype(np.uint8), big[..., 3]]); return cv2.resize(out, (im.shape[1], im.shape[0]), interpolation=cv2.INTER_AREA)
def legend_head():
    h = load('ch0'); h = fade_bottom(h, 10)
    h = tone(h, 'ch0', 16, 10); h = freckles(h, 'ch0'); h = hair_color(h, 'ch0', RED_BGR, 0.98)
    h = blind_eye2(h)
    # long red hair from the back of the skull, over the shoulders
    if LONG_HAIR: h = np.pad(h, ((0, 22), (0, 0), (0, 0))); h = swept_hair(h, RED); h = crop_bottom(h)
    # the beard: sideburns, cheek, jaw
    h, _ = long_beard(h, [(44, 36), (50, 42), (58, 48), (67, 51), (76, 51)], 62, L=26, taper=.3, lean=.16, belly=.22, pal=RED, seed=12, wave=1.4, ramp=7, clumps=8, canvas_L=40); h = crop_bottom(h)
    # moustache over the lip
    h, _ = long_beard(h, [(67, 44.5), (76, 45.5)], 72, L=3.4, taper=.25, lean=.12, belly=0, pal=RED, seed=13, n=60, ramp=2, clumps=3, thick=(1.0, 1.6), canvas_L=8); h = crop_bottom(h)
    # the loose beard gathers into three plaits
    def extra(lay, al, P, rng):
        for x, ln, w, rg, sw, ln_ in [(54, 56, 4.8, [.22, .54, .86], 1.2, .0), (61, 70, 5.2, [.14, .4, .68, .95], -1.0, .03), (67.5, 50, 4.6, [.3, .66, .97], 1.0, .06)]:
            plait(lay, al, P, rng, x, 76, ln, w, RED, rg, sway=sw, lean=ln_, style='obsidian')
    h, _ = long_beard(h, [(44, 58), (52, 62), (62, 63), (72, 58)], 61, L=26, taper=.22, lean=.04, belly=.12, pal=RED, seed=14, wave=1.4, ramp=8, clumps=7, canvas_L=90, extra=extra); h = crop_bottom(h)
    return h
if __name__ == '__main__':
    h = legend_head(); cv2.imwrite('/tmp/paint/heads/b2_legend.png', h); print(h.shape)
    bg = np.full(h.shape[:2] + (3,), (92, 80, 70), np.uint8); a = h[..., 3:] / 255.; f = (h[..., :3] * a + bg * (1 - a)).astype(np.uint8)
    cv2.imwrite('/tmp/paint/legend_head.png', cv2.resize(f, None, fx=6, fy=6, interpolation=cv2.INTER_CUBIC))
