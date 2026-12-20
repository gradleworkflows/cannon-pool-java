"""Step 5. Colour a black-and-white sword by part, keeping the photo's light and dark.
python3 colorize.py swords_work [id ...] [--style steel|brass|gilt|iron]   -> swords_work/colour/S001.png
Parts (from the width profile of the upright cut-out): blade (above the guard), guard (around the widest row),
grip (below the guard), pommel (the last ~8%).  Real colour photos are left alone (already coloured)."""
import sys, os, json
import numpy as np, cv2
WORK = sys.argv[1]
args = [a for a in sys.argv[2:] if not a.startswith("--")]
style = "iron"
for i, a in enumerate(sys.argv):
    if a == "--style": style = sys.argv[i + 1]; args = [x for x in args if x != style]
os.makedirs(os.path.join(WORK, "colour"), exist_ok=True)
info = json.load(open(os.path.join(WORK, "upright.json")))
# (shadow, mid, light) in BGR; luminance picks a position on the ramp
RAMP = {
    "steel":   [(52, 44, 40), (150, 140, 132), (240, 236, 230)],
    "blued":   [(48, 36, 30), (120, 100, 85), (215, 205, 195)],
    "brass":   [(22, 52, 88), (52, 128, 196), (150, 220, 250)],
    "gilt":    [(20, 60, 110), (40, 150, 225), (140, 235, 255)],
    "iron":    [(26, 26, 28), (80, 78, 76), (170, 168, 165)],
    "leather": [(16, 20, 26), (36, 46, 62), (82, 98, 120)],
    "wood":    [(18, 26, 40), (44, 60, 90), (100, 124, 152)],
}
def ramp(lum, name):
    s, m, l = [np.array(c, np.float32) for c in RAMP[name]]
    t = lum[..., None]
    return np.where(t < .5, s + (m - s) * (t / .5), m + (l - m) * ((t - .5) / .5))

def prep(im):
    """firm up the hilt (thin rings and bars come out of the background removal half transparent) and lift the contrast of dull plates"""
    im = im.copy(); h = im.shape[0]
    al = im[..., 3].astype(np.float32)
    lowz = np.arange(h)[:, None] >= int(h * .62)                  # hilt zone
    al = np.where(lowz & (al > 6), np.clip(al * 2.2 + 30, 0, 255), np.where(al > 6, np.clip(al * 1.15, 0, 255), 0))
    im[..., 3] = al.astype(np.uint8)
    A = im[..., 3] > 12
    g = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2GRAY)
    cl = cv2.createCLAHE(clipLimit=2.5, tileGridSize=(2, 8)).apply(g)
    g2 = np.where(A, cl, g)
    return im, g2

def longest_run(mask1d):
    best, cur, bs, s = 0, 0, 0, 0
    for i, v in enumerate(mask1d):
        if v:
            if cur == 0: s = i
            cur += 1
            if cur > best: best, bs = cur, s
        else: cur = 0
    return bs, bs + best

def colourise(im, g, hilt_style):
    im, gray = prep(im)
    h, w = im.shape[:2]; A = im[..., 3] > 12
    hsv = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2HSV)
    if A.any() and hsv[..., 1][A].mean() > 70:                      # a real colour photo (gilt, enamel...): keep its colours
        return im
    lum = gray.astype(np.float32) / 255
    lo, hi = np.percentile(lum[A], 2), np.percentile(lum[A], 99)
    lum = np.clip((lum - lo) / max(1e-3, hi - lo), 0, 1) ** 0.9
    rows = np.arange(h)[:, None] * np.ones((1, w))
    guard_y = int((1 - g) * h); pommel_y = int(h * 0.93); band = max(3, int(h * 0.02))
    blade = ramp(lum, "steel"); gd = ramp(lum, hilt_style); grip = ramp(lum, "leather")
    w_blade = np.clip((guard_y - band - rows) / band + .5, 0, 1)[..., None]
    rowW = A.sum(1).astype(np.float32)
    bw = float(np.median(rowW[int(h * .12):int(h * .55)][rowW[int(h * .12):int(h * .55)] > 0] if (rowW[int(h * .12):int(h * .55)] > 0).any() else [10]))
    basket = float(rowW[guard_y:pommel_y].max() if pommel_y > guard_y else 0) > 3.0 * bw and float(np.percentile(rowW[guard_y:pommel_y][rowW[guard_y:pommel_y] > 0], 60)) > 2.2 * bw
    w_grip = np.zeros((h, w), np.float32)
    if not basket and pommel_y > guard_y + band + 8:
        seg = np.arange(guard_y + band, pommel_y)
        thin = rowW[seg] <= max(bw, 6) * 1.15                       # a grip is no wider than the blade
        thin = cv2.erode(thin.astype(np.uint8)[:, None], np.ones((5, 1), np.uint8))[:, 0].astype(bool)
        if thin.any():
            s0, s1 = longest_run(thin)
            if s1 - s0 >= h * .035:
                y0, y1 = seg[s0], seg[s1 - 1]
                cx = np.median(np.nonzero(A[y0:y1 + 1].any(0))[0])
                half = max(bw, 6) * .62
                col = (np.abs(np.arange(w) - cx) <= half)[None, :]
                w_grip[y0:y1 + 1] = col.astype(np.float32)
    w_grip = cv2.GaussianBlur(w_grip, (5, 5), 0)[..., None]
    w_hilt = np.clip(1 - w_blade - w_grip, 0, 1)
    out = blade * w_blade + grip * w_grip + gd * w_hilt
    out = out * .8 + im[..., :3].astype(np.float32) * .2
    res = im.copy(); res[..., :3] = np.clip(out, 0, 255).astype(np.uint8)
    return res

def steel_only(im):
    """no hilt in the picture (a scabbard, a bare blade): just a faint steel tint, no leather or brass"""
    lum = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2GRAY).astype(np.float32) / 255
    out = ramp(lum, "steel") * .6 + im[..., :3].astype(np.float32) * .4
    res = im.copy(); res[..., :3] = np.clip(out, 0, 255).astype(np.uint8); return res

ids = args or sorted(info)
for i in ids:
    im = cv2.imread(os.path.join(WORK, "upright", i + ".png"), cv2.IMREAD_UNCHANGED)
    if im is None: continue
    if info[i].get("junk") and not args: continue          # small pieces are coloured only when asked for by id
    out = colourise(im, info[i]["guard_frac"], style) if info[i].get("has_hilt", True) else steel_only(im)
    cv2.imwrite(os.path.join(WORK, "colour", i + ".png"), out)
print(len(ids), "coloured with", style, "hilt")
