import sys, numpy as np, cv2
from gritty import *
W, H = 85, 70
def head(seed=1, hair=(96, 80, 64), skin=1.0, beard=0.7, age=0.6):
    c = Canvas(W, H)
    P = [(27,30),(29,14),(38,4),(52,1),(64,4),(71,12),(73,22),(75,28),(74,31),(78,36),(79.5,38),(77,40),(76,42),(77,44),(75.5,46),(76,48),(74,51),(73.5,56),(70.5,60),(61,60),(54,57),(52,62),(53,70),(33,70),(34,50),(29,44),(27,36)]
    m = c.mask(P, 0.5); core = (m > 0.5).astype(np.float32)
    # form: a pillow from the silhouette plus the face's own bumps
    h = inflate(core, 9, 2.2) * 1.0
    h += 3.2 * blob(c, 77, 37, 3.2, 4, 0)          # nose
    h += 3.2 * blob(c, 71, 28, 5, 2.0, 0.1)        # brow ridge
    h -= 3.4 * blob(c, 68, 32.5, 3.6, 2.6, 0)        # eye socket
    h += 1.6 * blob(c, 66, 40, 5, 4, 0.3)          # cheekbone
    h -= 1.4 * blob(c, 64, 47, 3, 2.5, 0)          # hollow cheek
    h += 1.4 * blob(c, 75, 46, 2.2, 1.5, 0)        # lips
    h += 1.2 * blob(c, 72, 56, 3, 2.4, 0)          # chin
    h -= 1.3 * blob(c, 74, 50, 2, 0.9, 0)          # under lip
    h += 1.5 * blob(c, 56, 55, 9, 3, 0.2)          # jaw line
    # neck muscle
    h += 1.0 * blob(c, 44, 62, 5, 9, 0.2)
    # ear
    ear = c.mask([(41,32),(43.5,30.5),(46.5,31.5),(47,35.5),(46,40),(43.5,42),(41.5,40),(41,36)], 0.4); h = h + 2.0 * cv2.GaussianBlur(ear, (0, 0), c.s * 0.6)
    h -= 1.2 * blob(c, 44, 36, 1.6, 3.5, 0.1)
    d, n = light(h, -0.35, -0.75, 0.55, 5.5 / c.s * 2.2)
    # colour: skin ramp from the light
    t = np.clip(d * 1.15, 0, 1); col = ramp(t, [(0, (26, 18, 17)), (0.3, (80, 57, 48)), (0.62, (142, 104, 86)), (1, (200, 156, 130))]) * skin
    mott = fbm(c.h, c.w, 7, 4, seed) - 0.5; col *= (1 + mott[..., None] * 0.42); col *= (1 + (fbm(c.h, c.w, 2.2, 3, seed + 2) - 0.5)[..., None] * 0.25)
    red = blob(c, 70, 40, 7, 6) * 0.25 + blob(c, 77, 38, 3, 3) * 0.35 + blob(c, 44, 37, 3, 4) * 0.2   # sun-burnt cheek, nose, ear
    col += red[..., None] * np.array([0.10, -0.01, -0.03], np.float32)
    # cavities darker and cooler
    cav = np.clip(-(h - cv2.GaussianBlur(h, (0, 0), 6 * c.s / 4)) * 0.18, 0, 0.6); col *= (1 - cav[..., None] * 0.9)
    c.over(col, m)
    # eye
    eye = blob(c, 68.2, 31.8, 2.6, 0.9, 0.12); c.over((0.10, 0.06, 0.05), np.clip(eye * 0.9, 0, 1) * m)
    c.over((0.88, 0.80, 0.70), np.clip(blob(c, 67.0, 31.8, 1.1, 0.5, 0.1) * 0.85, 0, 1) * m)
    c.over((0.05, 0.03, 0.03), np.clip(blob(c, 68.6, 31.8, 0.9, 0.9) * 1.1, 0, 1) * m)
    c.over((0.9, 0.9, 0.9), np.clip(blob(c, 68.2, 31.5, 0.3, 0.3), 0, 1) * 0.8 * m)
    c.over((0.12, 0.07, 0.05), np.clip(blob(c, 68, 30.2, 3.2, 0.5, 0.1) * 0.5, 0, 1) * m)   # lid crease
    # mouth line
    c.over((0.12, 0.05, 0.05), np.clip(blob(c, 75.5, 47.5, 2.2, 0.35, -0.2) * 1.3, 0, 1) * m)
    # nostril
    c.over((0.12, 0.06, 0.05), np.clip(blob(c, 75.5, 40.8, 1.2, 0.5, 0.2) * 1.1, 0, 1) * m)
    # wrinkles: forehead lines, crow's feet, nasolabial
    for k, y in enumerate([13, 17, 21]):
        line = c.mask([(58 + k, y), (66, y - 0.6), (72, y + 0.4)], 0.3)
        c.over((0.22, 0.12, 0.09), cv2.GaussianBlur(line, (0, 0), c.s * 0.25) * 0.28 * age * m)
    for k in range(3):
        a = -0.5 + k * 0.4; line = c.mask([(62, 32), (62 - 3 * np.cos(a), 32 + 3 * np.sin(a) * 1.4)], 0.3)
        c.over((0.22, 0.12, 0.09), cv2.GaussianBlur(line, (0, 0), c.s * 0.25) * 0.3 * age * m)
    line = c.mask([(70, 41), (67, 46), (68, 50)], 0.3); c.over((0.2, 0.1, 0.08), cv2.GaussianBlur(line, (0, 0), c.s * 0.3) * 0.35 * age * m)
    # hair: a short crop over the top and back of the head, thinning at the temple
    hair_m = c.mask([(26,34),(26,14),(36,2),(52,0),(63,3),(68,9),(66,15),(58,17),(52,21),(47,27),(44,29),(38,27),(33,33),(32,46),(30,44)], 0.4) * m
    cx0, cy0 = 54, 24
    flow = lambda x, y: np.arctan2(y - cy0, x - cx0) + 0.15
    lay, al = strands(c, hair_m, 3600, flow, 6.5, tuple(v * 0.7 for v in hair), tuple(min(255, v * 1.7) for v in hair), 0.28, 0.42, seed)
    base = np.clip(hair_m * 0.30, 0, 1); c.over(np.array(hair, np.float32) / 255 * 0.8 * (0.6 + 0.6 * d[..., None]), base * (1 - blob(c, 60, 14, 9, 5) * 0.4))
    c.over(lay, al * hair_m)
    # sideburn / beard: stubble and a short beard on the jaw and cheek
    stub_m = c.mask([(44,40),(52,38),(60,40),(68,46),(72,50),(74,55),(72,58),(62,57),(54,55),(48,50)], 0.5) * m * (1 - blob(c, 75, 47.5, 3, 2) * 0.8)
    nz = fbm(c.h, c.w, 0.9, 2, seed + 5); dots = np.clip((nz - 0.48) * 6, 0, 1) * stub_m * beard
    dens = stub_m * (0.6 + 0.4 * fbm(c.h, c.w, 9, 3, seed + 7))
    c.over(np.array((120, 108, 98), np.float32) / 255, np.clip(dots * 0.75 * dens, 0, 1)); c.over(np.array((70, 58, 52), np.float32) / 255, np.clip(stub_m * 0.16 * beard, 0, 1))
    lay2, al2 = strands(c, stub_m, 900, lambda x, y: -0.9 + 0.3 * np.sin(x * 0.4), 3.2, tuple(v * 0.8 for v in hair), tuple(v * 1.6 for v in hair), 0.22, 0.4, seed + 9)
    c.over(lay2, al2 * stub_m * beard)
    # eyebrow
    lb, ab = strands(c, c.mask([(63,27),(72,27.2),(72,29),(64,29.5)], 0.2) * m, 130, lambda x, y: -0.05, 4.5, tuple(v * 0.6 for v in hair), tuple(v * 1.2 for v in hair), 0.3, 0.6, seed + 11)
    c.over(lb, ab); c.over((0.16, 0.12, 0.10), np.clip(blob(c, 68, 28.6, 4.5, 1.0, 0.05) * 0.5, 0, 1) * m)
    # weather: grain, dirt streaks, the edge darkened a touch
    gr = fbm(c.h, c.w, 1.2, 2, seed + 3) - 0.5; c.rgb = np.clip(c.rgb * (1 + gr[..., None] * 0.18), 0, 1)
    dirt = np.clip((fbm(c.h, c.w, 10, 4, seed + 21) - 0.55) * 3, 0, 1) * m; c.rgb = c.rgb * (1 - dirt[..., None] * 0.25 * np.array([0.8, 1.0, 1.1], np.float32))
    c.a = c.a * 1.0
    return c.result()
if __name__ == '__main__':
    import os; os.makedirs('/tmp/paint', exist_ok=True)
    im = head(); cv2.imwrite('/tmp/paint/head.png', cv2.cvtColor(im, cv2.COLOR_RGBA2BGRA))
    ref = cv2.imread('/home/claude/cannon-pool-java/res/art/chars/ch0/p_head.png', cv2.IMREAD_UNCHANGED)
    def on(bg, im): 
        a = im[..., 3:4] / 255.0; return (im[..., :3] * a + np.array(bg) * (1 - a)).astype(np.uint8)
    both = np.hstack([on((92, 80, 70), cv2.cvtColor(im, cv2.COLOR_RGBA2BGRA)), on((92, 80, 70), ref)]); both = cv2.resize(both, None, fx=5, fy=5, interpolation=cv2.INTER_CUBIC); cv2.imwrite('/tmp/paint/head_vs.png', both)
