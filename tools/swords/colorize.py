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
    "leather": [(14, 24, 40), (34, 58, 100), (90, 130, 180)],
    "wood":    [(18, 30, 52), (46, 80, 128), (110, 160, 205)],
}
def ramp(lum, name):
    s, m, l = [np.array(c, np.float32) for c in RAMP[name]]
    t = lum[..., None]
    return np.where(t < .5, s + (m - s) * (t / .5), m + (l - m) * ((t - .5) / .5))

def colourise(im, g, hilt_style):
    h = im.shape[0]
    lum = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2GRAY).astype(np.float32) / 255
    lum = np.clip((lum - lum[im[..., 3] > 12].min()) / max(1e-3, np.ptp(lum[im[..., 3] > 12])), 0, 1)
    rows = np.arange(h)[:, None] * np.ones((1, im.shape[1]))
    guard_y = int((1 - g) * h)                                   # row of the guard (0 = top = tip)
    pommel_y = int(h * 0.93)
    out = np.zeros(im.shape[:2] + (3,), np.float32)
    blade = ramp(lum, "steel"); gd = ramp(lum, hilt_style); grip = ramp(lum, "leather"); pom = ramp(lum, hilt_style)
    band = max(3, int(h * 0.025))
    w_blade = np.clip((guard_y - band - rows) / band + .5, 0, 1)[..., None]       # 1 above the guard, 0 below
    # grip: only the narrow central column below the guard (not the curved quillons / knuckle bow)
    A = im[..., 3] > 12
    seg = slice(guard_y + band, pommel_y)
    wid = A[seg].sum(1); wid = wid[wid > 0]
    cols = np.arange(im.shape[1])[None, :]
    cxs = np.array([np.median(np.nonzero(r)[0]) for r in A[seg] if r.any()])
    cx0 = float(np.median(cxs)) if len(cxs) else im.shape[1] / 2
    gw = float(np.percentile(wid, 40)) if len(wid) else 10
    near = (np.abs(cols - cx0) < gw * 0.75)
    rowW = A.sum(1).astype(np.float32)
    thin = (rowW <= gw * 1.7)[:, None]                          # cage / basket rows are much wider than the grip itself: leave those metal
    thin = cv2.erode(thin.astype(np.uint8), np.ones((9, 1), np.uint8)).astype(bool)
    bw = float(np.median(A[:max(1, int(guard_y * 0.8))].sum(1))) if guard_y > 10 else gw     # blade width
    basket = len(wid) > 0 and float(np.percentile(wid, 60)) > 3.0 * max(bw, 1)                 # basket / cage hilt: all metal, no leather
    w_grip = (((rows > guard_y + band) & (rows < pommel_y)) & near & thin)[..., None].astype(np.float32)
    if basket: w_grip[:] = 0
    w_pom = (rows >= pommel_y)[..., None].astype(np.float32)
    w_guard = np.clip(1 - w_blade - w_grip - w_pom, 0, 1)
    w_grip = cv2.GaussianBlur(w_grip[..., 0], (5, 5), 0)[..., None]
    out = blade * w_blade + grip * w_grip + pom * w_pom + gd * w_guard
    # keep the photo's own micro-contrast: blend 75 % ramp colour with 25 % original grey
    orig = im[..., :3].astype(np.float32)
    out = out * .75 + orig * .25
    res = im.copy(); res[..., :3] = np.clip(out, 0, 255).astype(np.uint8)
    return res

ids = args or sorted(info)
for i in ids:
    im = cv2.imread(os.path.join(WORK, "upright", i + ".png"), cv2.IMREAD_UNCHANGED)
    if im is None: continue
    cv2.imwrite(os.path.join(WORK, "colour", i + ".png"), colourise(im, info[i]["guard_frac"], style))
print(len(ids), "coloured with", style, "hilt")
