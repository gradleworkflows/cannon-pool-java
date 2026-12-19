"""Step 4. Stand each cut-out upright (blade up, hilt down) and measure it.
python3 normalize.py swords_work    -> swords_work/upright/S001.png + upright.json {id: {len_px, guard_frac, grip:[a,b], width_px}}
Axis = principal axis of the alpha.  The hilt end is the end that is closer to the widest cross-section (the guard)."""
import sys, os, json
import numpy as np, cv2
WORK = sys.argv[1]
os.makedirs(os.path.join(WORK, "upright"), exist_ok=True)

def upright(im):
    a = im[..., 3] > 12
    ys, xs = np.nonzero(a)
    pts = np.stack([xs, ys], 1).astype(np.float32); c = pts.mean(0)
    u, s, vt = np.linalg.svd(pts - c, full_matrices=False)
    ax = vt[0]; ang = np.degrees(np.arctan2(ax[1], ax[0]))        # long axis angle
    rot = ang + 90                                                 # make it vertical
    h, w = im.shape[:2]; d = int(np.hypot(h, w)) + 4
    M = cv2.getRotationMatrix2D((float(c[0]), float(c[1])), rot, 1.0)
    M[0, 2] += d / 2 - c[0]; M[1, 2] += d / 2 - c[1]
    r = cv2.warpAffine(im, M, (d, d), flags=cv2.INTER_CUBIC, borderValue=(0, 0, 0, 0))
    m = r[..., 3] > 12; ys, xs = np.nonzero(m)
    r = r[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    wid = (r[..., 3] > 12).sum(1).astype(np.float32)            # width per row
    k = np.convolve(wid, np.ones(5) / 5, "same")
    if np.argmax(k) < len(k) / 2: r = np.rot90(r, 2).copy(); k = k[::-1]   # the guard (widest row) must be in the lower half: hilt down, tip up
    return r, k

out = {}
for f in sorted(os.listdir(os.path.join(WORK, "cut"))):
    im = cv2.imread(os.path.join(WORK, "cut", f), cv2.IMREAD_UNCHANGED)
    r, k = upright(im)
    H = len(k); g = int(np.argmax(k))
    cv2.imwrite(os.path.join(WORK, "upright", f), r)
    out[f[:-4]] = {"len_px": H, "width_px": int(k.max()), "guard_frac": round(1 - g / H, 3)}   # 0 = hilt end, 1 = tip
print(len(out), "upright")
json.dump(out, open(os.path.join(WORK, "upright.json"), "w"), indent=1)
