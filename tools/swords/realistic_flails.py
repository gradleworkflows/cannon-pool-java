"""Flail handles and the chain whip, drawn with real lighting: a height map per part gives normals, then diffuse, specular and contact shadows; wood grain, a spiral leather cord, iron with rust, steel links.
python3 realistic_flails.py repo_root  -> assets_src/swords/extra/{flail,flail2,chain}.png + extra_real.json   (260 px/m, hilt up, business end down)"""
import sys, os, json, math
import numpy as np, cv2
R = sys.argv[1] if len(sys.argv) > 1 else "."
OUT = os.path.join(R, "assets_src", "swords", "extra"); PXM = 260; SS = 3
LIGHT = np.array([-0.55, -0.45, 0.70]); LIGHT /= np.linalg.norm(LIGHT)
class Cv:
    def __init__(s, w, h):
        s.W, s.H = w * SS, h * SS; s.Z = np.zeros((s.H, s.W), np.float32); s.A = np.zeros((s.H, s.W, 3), np.float32); s.M = np.zeros((s.H, s.W), np.float32)
        s.KS = np.zeros((s.H, s.W), np.float32); s.SH = np.full((s.H, s.W), 20., np.float32); s.rng = np.random.RandomState(7)
    def put(s, mask, z, albedo, ks, shin):
        m = mask > 0.5; s.M = np.where(m, 1., s.M); s.Z = np.where(m, z, s.Z); s.KS = np.where(m, ks, s.KS); s.SH = np.where(m, shin, s.SH)
        a = albedo if albedo.ndim == 3 else np.broadcast_to(albedo, (s.H, s.W, 3)); s.A = np.where(m[..., None], a, s.A)
    def noise(s, sy, sx, amp=1.0):
        n = s.rng.normal(0, 1, (s.H, s.W)).astype(np.float32); n = cv2.GaussianBlur(n, (0, 0), sigmaX=sx, sigmaY=sy); return n / (n.std() + 1e-6) * amp
    def render(s):
        Z = cv2.GaussianBlur(s.Z, (0, 0), 0.6); gx = cv2.Sobel(Z, cv2.CV_32F, 1, 0, ksize=3) / 8; gy = cv2.Sobel(Z, cv2.CV_32F, 0, 1, ksize=3) / 8
        n = np.dstack([-gx, -gy, np.ones_like(Z)]); n /= np.linalg.norm(n, axis=2, keepdims=True)
        diff = np.clip((n * LIGHT).sum(2), 0, 1); Hh = LIGHT + np.array([0, 0, 1.]); Hh /= np.linalg.norm(Hh); spec = np.clip((n * Hh).sum(2), 0, 1) ** s.SH * s.KS
        ao = np.clip(1 - np.clip(cv2.GaussianBlur(Z, (0, 0), 3.0 * SS) - Z, 0, None) * 0.22, 0.45, 1)                 # crevices and where a part sits against another are darker
        rim = np.clip(1 - n[..., 2], 0, 1)[..., None] * 0.10                                                          # a little cool bounce on the edges
        col = s.A * (0.28 + 0.78 * diff)[..., None] * ao[..., None] + spec[..., None] * 255 + rim * np.array([70, 60, 50]) * 0.3
        out = np.zeros((s.H, s.W, 4), np.float32); out[..., :3] = np.clip(col, 0, 255); out[..., 3] = s.M * 255
        out = cv2.resize(out, (s.W // SS, s.H // SS), interpolation=cv2.INTER_AREA)
        sh = cv2.GaussianBlur(s.M, (0, 0), 1.6 * SS); sh = cv2.resize(sh, (s.W // SS, s.H // SS), interpolation=cv2.INTER_AREA)       # soft edge darkening so the picture is not cut out with scissors
        return np.clip(out, 0, 255).astype(np.uint8)
def grid(c): return np.mgrid[0:c.H, 0:c.W].astype(np.float32)
def cyl(c, cx, y0, y1, r, rr=None):
    """a vertical cylinder (radius r, optional rounded ends radius rr): mask and height"""
    yy, xx = grid(c); dx = np.abs(xx - cx * SS); R_ = r * SS; m = (dx < R_) & (yy >= y0 * SS) & (yy <= y1 * SS); z = np.sqrt(np.clip(R_ ** 2 - dx ** 2, 0, None))
    if rr:
        e = np.minimum(yy - y0 * SS, y1 * SS - yy); z = z * np.clip(e / (rr * SS), 0, 1) ** 0.5
    return m.astype(np.float32), z, xx, yy
def sphere(c, cx, cy, r, sy=1.0):
    yy, xx = grid(c); d2 = ((xx - cx * SS) / (r * SS)) ** 2 + ((yy - cy * SS) / (r * sy * SS)) ** 2; return (d2 < 1).astype(np.float32), np.sqrt(np.clip(1 - d2, 0, None)) * r * SS, xx, yy
def torus(c, cx, cy, Rr, rt, squash=1.0):
    yy, xx = grid(c); dx = (xx - cx * SS); dy = (yy - cy * SS) / squash; d = np.hypot(dx, dy) - Rr * SS; m = np.abs(d) < rt * SS; return m.astype(np.float32), np.sqrt(np.clip((rt * SS) ** 2 - d ** 2, 0, None)), xx, yy
def wood(c, base, xx, n_amp=0.22):
    g = c.noise(26 * SS / 3, 0.9 * SS / 3, 1.0) ; ring = np.sin((xx / SS) * 1.7 + c.noise(40, 3, 1.0) * 0.9) * 0.5
    f = 1 + n_amp * g + 0.10 * ring; return np.array(base, np.float32)[None, None, :] * f[..., None]
def iron(c, base, rust=0.25):
    n = c.noise(1.2 * SS / 3, 1.2 * SS / 3, 1.0); lo = c.noise(6 * SS / 3, 6 * SS / 3, 1.0); a = np.array(base, np.float32)[None, None, :] * (1 + 0.14 * n[..., None] + 0.10 * lo[..., None])
    rustc = np.array([40, 75, 120], np.float32); k = np.clip(lo * 0.5 + 0.35 * n - 0.3, 0, 1)[..., None] * rust; return a * (1 - k) + rustc * k
def handle(c, cx, y0, y1, w, wrap0, wrap1):
    r = w / 2
    m, z, xx, yy = cyl(c, cx, y0, y1, r); c.put(m, z, wood(c, (52, 92, 150), xx), 0.10, 14)                                          # the haft: oak with grain
    m, z, xx, yy = cyl(c, cx, wrap0, wrap1, r + .55, rr=0.8)                                                                           # leather cord wound round the grip
    pitch = 2.3 * SS; u = (yy + (xx - cx * SS) * 0.9) / pitch; ridge = 0.5 + 0.5 * np.cos(2 * np.pi * u); lea = c.noise(1.5, 1.5, 1.0)
    alb = np.array([26, 38, 58], np.float32)[None, None, :] * (0.70 + 0.55 * ridge[..., None]) * (1 + 0.14 * lea[..., None]); wear = np.clip(c.noise(18, 4, 1.0), 0, 2)[..., None] * 9; alb = alb + wear
    c.put(m, z + ridge * 0.55 * SS, alb, 0.20, 10)
    for yk in (wrap0, wrap1):                                                                                                          # an iron band at each end of the wrap
        m, z, xx, yy = cyl(c, cx, yk - 1.0, yk + 1.0, r + .75, rr=0.5); c.put(m, z, iron(c, (84, 84, 86), .1), 0.8, 60)
def pommel_and_ring(c, cx, y0, y1, w, ring_r):
    r = w / 2; m, z, xx, yy = sphere(c, cx, y0 + r * .55, r * 1.25, 0.9); c.put(m, z, iron(c, (76, 76, 80), .3), 0.85, 70)              # iron pommel cap
    m, z, xx, yy = cyl(c, cx, y1 - 5.0, y1, r + .9, rr=1.4); c.put(m, z, iron(c, (82, 82, 86), .2), 0.8, 60)                         # ferrule
    m, z, xx, yy = cyl(c, cx, y1 - 0.5, y1 + 2.2, r * .45, rr=0.5); c.put(m, z, iron(c, (80, 80, 84), .1), 0.8, 60)                   # the eye the ring passes through
    m, z, xx, yy = torus(c, cx, y1 + 1.0, ring_r, 1.15, 1.0); c.put(m, z + 0.5 * SS, iron(c, (170, 170, 168), .05), 0.95, 90)        # polished steel ring
def flail_handle(id_, name, hands, hl, w, gA, gB, dmin, dmax, speed, chain_m, ball_m, wrap):
    H = int(round(hl * PXM)); Wp = int(round(w * 2.6)) + 12; cx = Wp / 2.0; c = Cv(Wp, H + 14)
    handle(c, cx, 1, H - 6, w, wrap[0] * H, wrap[1] * H); pommel_and_ring(c, cx, 1, H - 4, w, w * .5)
    im = c.render(); total = round(hl + chain_m + ball_m, 2)
    ys, xs = np.nonzero(im[..., 3] > 8); im = im[:H + 10]
    return dict(id=id_, name=name, family="twohand" if hands == 2 else "blunt", hands=hands, lenM=total, gripA=gA, gripB=gB, dmin=dmin, dmax=dmax, speed=speed, cx=round(cx, 1), risky=True, w=im.shape[1], h=im.shape[0], pxm=PXM, chainLen=chain_m, ballR=ball_m), im
def chain_whip():
    L = 1.8; H = int(L * PXM); w = 11.0; Wp = 44; cx = Wp / 2.0; c = Cv(Wp, H + 4); hl = 0.42 * PXM
    handle(c, cx, 1, hl, w, hl * .10, hl * .86); m, z, xx, yy = sphere(c, cx, 3, w * .66, .8); c.put(m, z, iron(c, (76, 76, 80), .3), .85, 70)
    y = hl + 2; k = 0; link = 17.0
    while y < H - 40:
        if k % 2 == 0: m, z, xx, yy = torus(c, cx, y + link * .5, link * .27, 1.9, 1.0 / 0.55 * 0.55 * 1.0); h_ = link * .5
        else:
            m, z, xx, yy = cyl(c, cx, y, y + link, 1.9, rr=1.9); h_ = 0
        if k % 2 == 0:                                                                                                                       # a link seen flat: a long ring
            yy_, xx_ = np.mgrid[0:c.H, 0:c.W].astype(np.float32); a_, b_ = 5.4 * SS, link * .62 * SS; d = np.sqrt(((xx_ - cx * SS) / a_) ** 2 + ((yy_ - (y + link * .5) * SS) / b_) ** 2); tube = 1.9 * SS / ((a_ + b_) / 2); m = (np.abs(d - 1) < tube).astype(np.float32)
            z = np.sqrt(np.clip((tube) ** 2 - (d - 1) ** 2, 0, None)) * (a_ + b_) / 2
        c.put(m, z, iron(c, (150, 150, 150) if k % 2 == 0 else (125, 125, 128), .12), 0.9, 80)
        y += link * .62; k += 1
    yy_, xx_ = np.mgrid[0:c.H, 0:c.W].astype(np.float32); ty = H - 24; m, z, xx, yy = sphere(c, cx, ty, 7.5, 1.45); c.put(m, z, iron(c, (96, 96, 100), .3), .9, 70)    # the weight at the end
    im = c.render(); return dict(id="chain", name="Chain whip (experienced only)", family="blunt", hands=1, lenM=L, gripA=0.07, gripB=None, dmin=14, dmax=26, speed=1.0, cx=round(cx, 1), risky=True, w=im.shape[1], h=im.shape[0], pxm=PXM), im
meta = []
for d, im in (flail_handle("flail", "Flail", 1, 0.50, 11.5, 0.40, None, 18, 34, 0.90, 0.32, 0.075, (0.04, 0.62)),
              flail_handle("flail2", "Two-handed flail", 2, 1.25, 13.0, 0.16, 0.55, 30, 48, 0.60, 0.50, 0.095, (0.04, 0.62)), chain_whip()):
    cv2.imwrite(os.path.join(OUT, d["id"] + ".png"), im); meta.append(d)
json.dump(meta, open(os.path.join(OUT, "extra_real.json"), "w"), indent=1)
ex = os.path.join(OUT, "extra.json"); e = [t for t in json.load(open(ex)) if t["id"] not in ("flail", "flail2")]; json.dump(e, open(ex, "w"), indent=1); print("realistic:", [m["id"] for m in meta])
