"""Paint the ground tackle into game sprites: forged iron bars lit from the upper left (rounded, with hammer dents, pits, rust in the hollows, worn bright edges), wood with grain, laid rope, woven canvas,
rough stone. Every anchor is built from rounded bars and bevelled plates whose heights are lit as a relief; the wrought-iron picture of the game (res/art/METAL_wrought.png) gives the iron its grain.
   python3 tools/bake_anchors.py [index ...]      -> res/art/anchors/a<i>.png and res/art/anchors/anchors.json
The sizes are the lengths of cp/Anchors.java (LEN_M here must equal Anchors.ALL lenM; AnchorT checks it). The picture is stored SC times denser than the game draws it; (ox, oy) is where the ring is."""
import sys, os, json, math
import numpy as np, cv2
from PIL import Image
from scipy import ndimage as ndi

M = 24.6                 # game px per metre
SC = 3                   # sprite px per game px (the game draws it smaller)
SS = 3                   # supersampling while painting
OUT = 'res/art/anchors'; os.makedirs(OUT, exist_ok=True)
NAMES = ['kedge', 'stocked', 'admiralty', 'trotman', 'sheet', 'great', 'killick', 'grapnel', 'mushroom', 'fluke', 'drogue']
LEN_M = [1.3, 2.6, 3.4, 4.6, 4.4, 5.4, 1.1, 1.0, 1.8, 2.0, 2.2]
IRON, WOOD, ROPE, CANVAS, STONE = 0, 1, 2, 3, 4
TEXN = np.asarray(Image.open('res/art/METAL_wrought.png').convert('L'), np.float32) / 255.0
rng = np.random.default_rng(7)


def noise(h, w, scale, seed):
    r = np.random.default_rng(seed); n = r.random((max(2, int(h / scale) + 2), max(2, int(w / scale) + 2))).astype(np.float32)
    return cv2.resize(n, (w, h), interpolation=cv2.INTER_CUBIC)


def fbm(h, w, scale, seed, octs=4):
    t = np.zeros((h, w), np.float32); a = 1.0; tot = 0
    for o in range(octs): t += a * noise(h, w, scale / (2 ** o), seed + o); tot += a; a *= 0.5
    return t / tot


def catmull(pts, n=18):
    q = [pts[0]] + list(pts) + [pts[-1]]; out = []
    for i in range(1, len(q) - 2):
        p0, p1, p2, p3 = [np.array(v, float) for v in q[i - 1:i + 3]]
        for t in np.linspace(0, 1, n, endpoint=False): out.append(tuple(0.5 * ((2 * p1) + (-p0 + p2) * t + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t * t + (-p0 + 3 * p1 - 3 * p2 + p3) * t ** 3)))
    out.append(tuple(pts[-1])); return out


def spade(tip, tang, length=0.2, width=0.12):
    """the palm of a fluke: a rounded spade laid along the tangent where the arm ends"""
    tx, ty = tang; l = math.hypot(tx, ty); tx, ty = tx / l, ty / l; nx, ny = -ty, tx; pts = []
    prof = [(-0.25, 0.25), (-0.05, 0.85), (0.12, 1.0), (0.50, 0.62), (1.0, 0.0)]
    for a, w in prof: pts.append((tip[0] + tx * a * length + nx * w * width / 2, tip[1] + ty * a * length + ny * w * width / 2))
    for a, w in reversed(prof[:-1]): pts.append((tip[0] + tx * a * length - nx * w * width / 2, tip[1] + ty * a * length - ny * w * width / 2))
    return pts


class Canvas:
    def __init__(self, U, wide, top, bottom):
        self.U = U; self.W = int(wide * U); self.H = int((top + bottom) * U); self.ox = self.W / 2; self.oy = top * U
        self.G = np.zeros((self.H, self.W), np.float32); self.mat = np.full((self.H, self.W), -1, np.int8); self.par = np.zeros((self.H, self.W), np.float32)
        self.z = 0.0; self.dir = np.zeros((self.H, self.W), np.float32); self.tp = np.zeros((self.H, self.W), np.float32); self.ts = np.zeros((self.H, self.W), np.float32)

    def p(self, x, y): return (self.ox + x * self.U, self.oy + y * self.U)

    def put(self, mask, h, mat, ang=0.0, ts=None, tp=None):
        self.z += 0.04 * self.U
        m = mask > 0
        self.G[m] = (self.z + h)[m]; self.mat[m] = mat; self.dir[m] = ang
        if ts is not None: self.ts[m] = ts[m]
        if tp is not None: self.tp[m] = tp[m]

    def bar(self, pts, w0, w1, mat, round0=True, round1=True, hscale=1.0, smooth=True):
        """a rounded bar along a polyline (normalised points; three or more points make a smooth curve), width from w0 to w1 (in units of U)"""
        if smooth and len(pts) >= 3: pts = catmull(pts)
        P = [self.p(*q) for q in pts]; seg = []
        for i in range(len(P) - 1): seg.append(math.dist(P[i], P[i + 1]))
        L = max(1e-6, sum(seg)); n = max(2, int(L)); mask = np.zeros((self.H, self.W), np.uint8); rad = np.zeros((self.H, self.W), np.float32); ts = np.zeros((self.H, self.W), np.float32); tpp = np.zeros((self.H, self.W), np.float32)
        acc = 0.0; ang = 0.0
        for i in range(len(P) - 1):
            a, b = np.array(P[i]), np.array(P[i + 1]); k = max(1, int(seg[i]))
            ang = math.atan2(b[1] - a[1], b[0] - a[0])
            for j in range(k + 1):
                t = j / k; c = a + (b - a) * t; s = (acc + seg[i] * t) / L; r = (w0 + (w1 - w0) * s) * self.U / 2
                cv2.circle(mask, (int(round(c[0])), int(round(c[1]))), max(1, int(round(r))), 255, -1); cv2.circle(rad, (int(round(c[0])), int(round(c[1]))), max(1, int(round(r))), float(r), -1)
                cv2.circle(ts, (int(round(c[0])), int(round(c[1]))), max(1, int(round(r))), float(acc + seg[i] * t), -1)
            acc += seg[i]
        d = ndi.distance_transform_edt(mask > 0).astype(np.float32); r = np.maximum(rad, 1)
        h = np.sqrt(np.maximum(0, r * r - (r - np.minimum(d, r)) ** 2)) * hscale
        self.put(mask, h, mat, ang, ts=ts)

    def plate(self, poly, mat, bevel=0.025, thick=0.03, ang=0.0, soft=False, ripple=0.0):
        mask = np.zeros((self.H, self.W), np.uint8); cv2.fillPoly(mask, [np.array([self.p(*q) for q in poly], np.int32)], 255)
        d = ndi.distance_transform_edt(mask > 0).astype(np.float32); b = bevel * self.U; e = np.clip(d / b, 0, 1); e = np.sqrt(1 - (1 - e) ** 2) if soft else e * e * (3 - 2 * e)
        ys, xs = np.mgrid[0:self.H, 0:self.W]; h = e * thick * self.U
        if ripple: h = h + ripple * self.U * np.sin((xs - self.ox) / (0.05 * self.U) + 2.0 * np.sin(ys / (0.17 * self.U))) * np.clip(d / (0.06 * self.U), 0, 1)
        self.put(mask, h, mat, ang, ts=ys.astype(np.float32), tp=xs.astype(np.float32))

    def ring(self, c, R, w, mat=IRON):
        cx, cy = self.p(*c); mask = np.zeros((self.H, self.W), np.uint8); cv2.circle(mask, (int(cx), int(cy)), int(R * self.U), 255, max(2, int(w * self.U)))
        d = ndi.distance_transform_edt(mask > 0).astype(np.float32); r = w * self.U / 2
        self.put(mask, np.sqrt(np.maximum(0, r * r - (r - np.minimum(d, r)) ** 2)), mat, 0.0)

    def dome(self, c, rx, ry, mat=IRON, depth=0.28):
        cx, cy = self.p(*c); mask = np.zeros((self.H, self.W), np.uint8); cv2.ellipse(mask, (int(cx), int(cy)), (int(rx * self.U), int(ry * self.U)), 0, 180, 360, 255, -1)
        ys, xs = np.mgrid[0:self.H, 0:self.W]; q = ((xs - cx) / (rx * self.U)) ** 2 + ((ys - cy) / (ry * self.U)) ** 2
        self.put(mask, np.sqrt(np.maximum(0, 1 - q)) * depth * self.U, mat, 0.0)

    def blob(self, poly, mat, h=0.1, ang=0.0):
        mask = np.zeros((self.H, self.W), np.uint8); cv2.fillPoly(mask, [np.array([self.p(*q) for q in poly], np.int32)], 255)
        d = ndi.distance_transform_edt(mask > 0).astype(np.float32); dm = max(1.0, float(d.max())); e = np.sqrt(np.clip(d / dm, 0, 1))
        self.put(mask, e * h * self.U, mat, ang)


# ----------------------------------------------------------------------------------------------------------------------------- the tackle
def arm(c, s, spread=1.3, R=0.44, crown_y=0.93, w0=0.08, w1=0.05, palm=0.30, pw=0.19):
    """a curved arm from the crown, an arc, out to a spade-shaped fluke, mirrored by s"""
    pts = [(s * R * math.sin(t), crown_y - R + R * math.cos(t)) for t in np.linspace(0, spread, 9)]
    c.bar(pts, w0, w1, IRON, hscale=0.55); tip = pts[-1]; tang = (pts[-1][0] - pts[-2][0], pts[-1][1] - pts[-2][1])
    c.plate(spade(tip, tang, palm, pw), IRON, bevel=0.012, thick=0.022, soft=False)
    tx, ty = tang; l = math.hypot(tx, ty); tx, ty = tx / l, ty / l
    c.bar([(tip[0] - tx * 0.05, tip[1] - ty * 0.05), (tip[0] + tx * palm * 0.85, tip[1] + ty * palm * 0.85)], 0.022, 0.008, IRON, hscale=0.5)   # the rib down the palm


def stocked(c, stock=True, sheet=False):
    c.bar([(0, 0.0), (0, 0.55), (0, 0.84)], 0.05, 0.068, IRON, hscale=0.55)                                              # the shank, stouter toward the crown
    for s in (-1, 1): arm(c, s)
    c.plate([(-0.11, 0.80), (0.11, 0.80), (0.13, 0.92), (0.05, 1.0), (-0.05, 1.0), (-0.13, 0.92)], IRON, bevel=0.018, thick=0.05)                    # the crown
    if stock:
        c.bar([(-0.38, 0.115), (0.38, 0.115)], 0.034, 0.034, IRON, hscale=0.55)
        for sx in (-1, 1): c.plate([(sx * 0.35, 0.085), (sx * 0.41, 0.085), (sx * 0.41, 0.145), (sx * 0.35, 0.145)], IRON, bevel=0.01, thick=0.03)   # the stock and its knobs
        c.plate([(-0.07, 0.07), (0.07, 0.07), (0.07, 0.16), (-0.07, 0.16)], IRON, bevel=0.012, thick=0.04)                                  # the collar where the stock passes the shank
    c.ring((0, -0.075), 0.062, 0.03)


def stockless(c):
    c.bar([(0, 0.0), (0, 0.6), (0, 0.80)], 0.056, 0.078, IRON, hscale=0.55)
    for s_ in (-1, 1): arm(c, s_, spread=1.2, R=0.40, crown_y=0.90, w0=0.09, w1=0.06, palm=0.36, pw=0.26)
    c.plate([(-0.12, 0.76), (0.12, 0.76), (0.15, 0.90), (0.06, 1.0), (-0.06, 1.0), (-0.15, 0.90)], IRON, bevel=0.02, thick=0.06)             # the head the flukes turn on
    c.bar([(0, 0.70), (0, 0.80)], 0.12, 0.12, IRON, hscale=0.8); c.ring((0, -0.085), 0.07, 0.036)


def killick(c):
    c.bar([(0, 0.02), (0, 0.9)], 0.075, 0.075, WOOD)                                                         # the wooden shank
    for s in (-1, 1): c.bar([(0, 0.93), (s * 0.16, 0.90), (s * 0.30, 0.80), (s * 0.34, 0.66)], 0.08, 0.05, WOOD)         # two crooked flukes
    c.blob([(-0.17, 0.40), (-0.12, 0.30), (0.10, 0.28), (0.18, 0.40), (0.20, 0.58), (0.12, 0.70), (-0.12, 0.70), (-0.19, 0.58)], STONE, h=0.14)     # the stone
    for y0 in (0.34, 0.46, 0.58, 0.70):                                                                      # the lashing round the stone and the shank
        c.bar([(-0.205, y0 - 0.02), (0.205, y0 + 0.04)], 0.03, 0.03, ROPE)
    c.bar([(-0.30, 0.20), (0.30, 0.20)], 0.055, 0.055, WOOD)                                                 # the cross-bar the stone is wedged under
    c.bar([(0, -0.04), (0.0, 0.02)], 0.09, 0.09, ROPE)
    c.ring((0, -0.085), 0.058, 0.03, ROPE)


def grapnel(c):
    c.bar([(0, 0.0), (0, 0.78)], 0.06, 0.08, IRON)
    for s in (-1, 1):
        c.bar([(0, 0.80), (s * 0.18, 0.84), (s * 0.34, 0.74), (s * 0.40, 0.58)], 0.075, 0.028, IRON)            # the outer prongs end in a point
        c.bar([(0, 0.82), (s * 0.07, 0.90), (s * 0.12, 0.96)], 0.06, 0.025, IRON)                          # the inner prongs, end on
    c.blob([(-0.07, 0.76), (0.07, 0.76), (0.09, 0.86), (0, 0.9), (-0.09, 0.86)], IRON, h=0.07)
    c.ring((0, -0.08), 0.075, 0.04)


def mushroom(c):
    c.bar([(0, 0.0), (0, 0.66)], 0.075, 0.1, IRON); c.dome((0, 0.98), 0.40, 0.42, IRON, depth=0.30)
    c.bar([(0, 0.62), (0, 0.72)], 0.15, 0.15, IRON, hscale=0.9); c.ring((0, -0.085), 0.08, 0.04)


def fluke(c):
    c.bar([(0, 0.0), (0, 0.78)], 0.07, 0.09, IRON)
    for s in (-1, 1):
        c.plate([(s * 0.03, 0.70), (s * 0.36, 0.80), (s * 0.47, 0.93), (s * 0.44, 1.0), (s * 0.03, 1.0)], IRON, bevel=0.04, thick=0.05, soft=True)           # the broad flukes
        c.bar([(s * 0.03, 0.74), (s * 0.40, 0.95)], 0.025, 0.02, IRON, hscale=0.7)                                # a rib down each
    c.bar([(-0.30, 0.82), (0.30, 0.82)], 0.045, 0.045, IRON); c.bar([(-0.30, 0.82), (-0.30, 0.82)], 0.075, 0.075, IRON); c.bar([(0.30, 0.82), (0.30, 0.82)], 0.075, 0.075, IRON)
    c.bar([(0, 0.68), (0, 0.88)], 0.12, 0.12, IRON, hscale=0.9); c.ring((0, -0.08), 0.07, 0.036)


def drogue(c):
    for dx in (-0.26, 0.0, 0.26): c.bar([(0, 0.0), (dx, 0.44)], 0.014, 0.014, ROPE)                           # the bridle
    c.bar([(0, -0.02), (0, 0.06)], 0.026, 0.026, ROPE)
    c.plate([(-0.27, 0.44), (0.27, 0.44), (0.17, 0.74), (0.07, 0.97), (-0.07, 0.97), (-0.17, 0.74)], CANVAS, bevel=0.09, thick=0.10, soft=True, ripple=0.012)                # the cone
    pts = [(0.27 * math.cos(a), 0.44 + 0.055 * math.sin(a)) for a in np.linspace(math.pi, 2 * math.pi, 18)]; c.bar(pts, 0.022, 0.022, ROPE)           # the hoop at the mouth
    c.bar([(-0.065, 0.97), (0.065, 0.97)], 0.03, 0.03, IRON)
    c.ring((0, -0.07), 0.05, 0.026, ROPE)


BUILD = [(stocked, dict(stock=True)), (stocked, dict(stock=True)), (stocked, dict(stock=True)), (stockless, {}), (stocked, dict(stock=True, sheet=True)), (stocked, dict(stock=True)),
         (killick, {}), (grapnel, {}), (mushroom, {}), (fluke, {}), (drogue, {})]


# ----------------------------------------------------------------------------------------------------------------------------- lighting
def shade(c, idx):
    H, W = c.G.shape; G = cv2.GaussianBlur(c.G, (0, 0), 1.0 * SS * 0.6); mat = c.mat; alpha = (mat >= 0).astype(np.float32)
    gx = cv2.Sobel(G, cv2.CV_32F, 1, 0, ksize=3) / 8.0; gy = cv2.Sobel(G, cv2.CV_32F, 0, 1, ksize=3) / 8.0
    ys, xs = np.mgrid[0:H, 0:W].astype(np.float32)
    dent = (fbm(H, W, 9 * SS, 11 + idx, 3) - 0.5); dent2 = (fbm(H, W, 3 * SS, 31 + idx, 2) - 0.5)                  # hammer dents and the unevenness of forging
    gx = gx + 0.10 * np.gradient(dent, axis=1) * SS * 2 + 0.05 * np.gradient(dent2, axis=1) * SS; gy = gy + 0.10 * np.gradient(dent, axis=0) * SS * 2 + 0.05 * np.gradient(dent2, axis=0) * SS
    k = 1.6; nx, ny, nz = -gx * k, -gy * k, np.ones_like(gx); ln = np.sqrt(nx * nx + ny * ny + nz * nz); nx, ny, nz = nx / ln, ny / ln, nz / ln
    L = np.array([-0.5, -0.65, 0.58]); L = L / np.linalg.norm(L); diff = np.clip(nx * L[0] + ny * L[1] + nz * L[2], 0, 1)
    Hh = L + np.array([0, 0, 1.0]); Hh = Hh / np.linalg.norm(Hh); spec = np.clip(nx * Hh[0] + ny * Hh[1] + nz * Hh[2], 0, 1)
    blur = cv2.GaussianBlur(c.G, (0, 0), 7 * SS); ao = np.clip(1 - (blur - c.G) * 0.9 / (0.06 * c.U), 0.35, 1.0)        # the creases between parts are darker
    d_all = ndi.distance_transform_edt(alpha > 0).astype(np.float32); rim = np.clip(d_all / (2.2 * SS), 0, 1)
    # tile of the game's wrought iron picture, 1:1 in game pixels (SC*SS working px per game px)
    sc = 1.0 / (SC * SS) * 1.9; tu = (xs * sc) % 256; tv = (ys * sc) % 256; tex = cv2.remap(TEXN, tu.astype(np.float32), tv.astype(np.float32), cv2.INTER_LINEAR, borderMode=cv2.BORDER_WRAP)
    tex = (tex - tex.mean()) / (tex.std() + 1e-6)
    rgb = np.zeros((H, W, 3), np.float32)
    pit = fbm(H, W, 2.2 * SS, 91 + idx, 2); pits = np.clip((pit - 0.62) * 6, 0, 1)
    rust = np.clip((fbm(H, W, 14 * SS, 61 + idx, 4) - 0.50) * 3.2, 0, 1) * np.clip(1.25 - ao * 0.9, 0, 1) * np.clip((ys / H) * 1.6 - 0.15, 0, 1) * 0.8
    # iron
    iron = np.stack([np.full((H, W), 78.0), np.full((H, W), 82.0), np.full((H, W), 92.0)], -1) * (0.86 + 0.20 * tex[..., None]) * (1 - 0.35 * pits[..., None])
    rc = np.array([118.0, 66.0, 38.0]); iron = iron * (1 - rust[..., None]) + rc * rust[..., None] * (0.7 + 0.5 * tex[..., None] * 0.3)
    # wood: grain along the part (the polyline direction)
    ang = c.dir; ca, sa = np.cos(ang), np.sin(ang); along = xs * ca + ys * sa; across = -xs * sa + ys * ca
    gr = np.sin(across / (2.2 * SS) + 3.0 * fbm(H, W, 20 * SS, 5 + idx, 3)) * 0.5 + 0.5; gr2 = fbm(H, W, 3 * SS, 17 + idx, 2)
    wood = np.stack([np.full((H, W), 112.0), np.full((H, W), 82.0), np.full((H, W), 52.0)], -1) * (0.62 + 0.45 * gr[..., None] + 0.2 * (gr2[..., None] - 0.5))
    # rope: laid strands, twisting along the bar
    tw = np.sin((c.ts / (3.6 * SS)) * 2 * math.pi * 0.5 + across / (1.8 * SS)) * 0.5 + 0.5
    rope = np.stack([np.full((H, W), 168.0), np.full((H, W), 140.0), np.full((H, W), 96.0)], -1) * (0.55 + 0.6 * tw[..., None])
    # canvas: weave, folds, a stain from the sea
    weave = (np.sin(xs / (1.6 * SS)) * np.sin(ys / (1.6 * SS)) * 0.5 + 0.5); fold = np.sin(xs / (7 * SS) + 2 * fbm(H, W, 30 * SS, 3 + idx, 2)) * 0.5 + 0.5
    stain = np.clip(fbm(H, W, 18 * SS, 41 + idx, 3) * 1.4 + (ys / H) * 0.5 - 0.55, 0, 1)
    canvas = np.stack([np.full((H, W), 214.0), np.full((H, W), 196.0), np.full((H, W), 152.0)], -1) * (0.72 + 0.12 * weave[..., None] + 0.2 * fold[..., None]) * (1 - 0.35 * stain[..., None])
    # stone
    sn = fbm(H, W, 4 * SS, 71 + idx, 4); stone = np.stack([np.full((H, W), 128.0), np.full((H, W), 126.0), np.full((H, W), 118.0)], -1) * (0.6 + 0.7 * sn[..., None])
    base = np.where((mat == IRON)[..., None], iron, np.where((mat == WOOD)[..., None], wood, np.where((mat == ROPE)[..., None], rope, np.where((mat == CANVAS)[..., None], canvas, stone))))
    amb = 0.30; lit = amb + (1 - amb) * diff
    sp_i = (spec ** 24) * 0.55 + (spec ** 6) * 0.10; sp_w = (spec ** 10) * 0.06; sp_c = 0.0
    spv = np.where(mat == IRON, sp_i, np.where(mat == WOOD, sp_w, np.where(mat == STONE, 0.04 * spec ** 4, sp_c)))
    out = base * (lit * ao * (0.55 + 0.45 * rim))[..., None] + 255 * spv[..., None] * ao[..., None]
    # worn bright edge where the iron is struck and rubbed: a thin lit line along the edges that face the light
    edge = np.clip(1 - d_all / (1.6 * SS), 0, 1) * np.clip(-(gx * L[0] + gy * L[1]) * 4, 0, 1) * (mat == IRON); out += edge[..., None] * 60
    # the shadow the parts cast on one another (a short drop to the lower right)
    sh = cv2.warpAffine(alpha, np.float32([[1, 0, 3.0 * SS], [0, 1, 4.0 * SS]]), (W, H)); sh = cv2.GaussianBlur(sh, (0, 0), 2.5 * SS)
    cast = np.clip(sh - alpha * 0, 0, 1) * (c.G < cv2.warpAffine(c.G, np.float32([[1, 0, 3.0 * SS], [0, 1, 4.0 * SS]]), (W, H), borderValue=0)) * 0
    out = np.clip(out, 0, 255)
    return np.dstack([out, alpha * 255]).astype(np.float32)


def bake(i):
    L = LEN_M[i] * M; U = L * SC * SS; wide = 1.35 if i not in (10,) else 0.95
    c = Canvas(U, wide, 0.22, 1.1); fn, kw = BUILD[i]; fn(c, **kw) if kw else fn(c)
    img = shade(c, i)
    # supersample down; premultiply to avoid dark fringes
    a = img[..., 3:4] / 255.0; pm = np.concatenate([img[..., :3] * a, img[..., 3:4]], -1)
    sm = cv2.resize(pm, (c.W // SS, c.H // SS), interpolation=cv2.INTER_AREA); al = np.clip(sm[..., 3:4], 1e-3, 255) / 255.0
    rgb = np.clip(sm[..., :3] / al, 0, 255); out = np.dstack([rgb, sm[..., 3:4]]).astype(np.uint8)
    ys, xs = np.where(out[..., 3] > 8); x0, x1, y0, y1 = max(0, xs.min() - 2), min(out.shape[1], xs.max() + 3), max(0, ys.min() - 2), min(out.shape[0], ys.max() + 3)
    crop = out[y0:y1, x0:x1]; ox = c.ox / SS - x0; oy = (c.oy - 0.075 * c.U) / SS - y0          # the ring's centre
    Image.fromarray(crop, 'RGBA').save(f'{OUT}/a{i}.png', optimize=True)
    return dict(file=f'anchors/a{i}.png', w=crop.shape[1], h=crop.shape[0], ox=round(ox, 2), oy=round(oy, 2), mag=SC, len=round(LEN_M[i] * M, 2))


if __name__ == '__main__':
    todo = [int(a) for a in sys.argv[1:]] or list(range(len(NAMES)))
    try: meta = json.load(open(f'{OUT}/anchors.json'))
    except Exception: meta = {}
    for i in todo:
        meta[f'a{i}'] = bake(i); print(i, NAMES[i], meta[f'a{i}'], os.path.getsize(f'{OUT}/a{i}.png') // 1024, 'KB')
    json.dump(meta, open(f'{OUT}/anchors.json', 'w'), indent=1, sort_keys=True)
