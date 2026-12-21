"""Chinese straight swords (jian) from museum photos, cut out and written to assets_src/swords/extra/extra_jian.json
   python3 tools/swords/jian_photos.py .      (reads assets_src/swords/_work/jian/*.jpg)"""
import cv2, numpy as np, os, sys, json
R = sys.argv[1] if len(sys.argv) > 1 else "."; W = os.path.join(R, "assets_src", "swords", "_work", "jian"); OUT = os.path.join(R, "assets_src", "swords", "extra"); PXM = 260; meta = []
def met_jian():
    """Met DP119010: sword on a light grey ground with its scabbard beside it (the scabbard is left out). The ground is not flat, so it is estimated with a big median filter."""
    im = cv2.imread(os.path.join(W, "met_dp119010.jpg")); h, w = im.shape[:2]
    bg = cv2.resize(cv2.medianBlur(cv2.resize(im, (w // 4, h // 4), interpolation=cv2.INTER_AREA), 101), (w, h), interpolation=cv2.INTER_CUBIC)
    d = np.abs(im.astype(np.float32) - bg.astype(np.float32)).max(2); m = np.zeros((h, w), np.uint8); m[:, :1000] = (d[:, :1000] > 12) * 255
    top = np.nonzero(m.max(1))[0].min(); hilt_rows = slice(top, top + 345); m[hilt_rows, :1000] = (d[hilt_rows, :1000] > 30) * 255          # the soft shadow round the hilt is stricter
    m = cv2.morphologyEx(m, cv2.MORPH_CLOSE, np.ones((5, 5), np.uint8)); m = cv2.morphologyEx(m, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8))
    n, lab, st, _ = cv2.connectedComponentsWithStats(m); k = 1 + np.argmax(st[1:, 4]); m = ((lab == k) * 255).astype(np.uint8)
    ff = m.copy(); mm = np.zeros((h + 2, w + 2), np.uint8); cv2.floodFill(ff, mm, (0, 0), 255); m |= cv2.bitwise_not(ff)
    x, y, ww, hh = st[k][:4]; crop = im[y:y + hh, x:x + ww]; a = cv2.GaussianBlur(m[y:y + hh, x:x + ww], (0, 0), 0.8)
    return np.dstack([crop, a])
def add(id_, name, rgba, lenM, **kw):
    k = PXM * lenM / rgba.shape[0]; im = cv2.resize(rgba, (max(3, int(round(rgba.shape[1] * k))), int(round(PXM * lenM))), interpolation=cv2.INTER_AREA)
    im = cv2.copyMakeBorder(im, 3, 3, 3, 3, cv2.BORDER_CONSTANT, value=(0, 0, 0, 0)); xs = np.nonzero(im[im.shape[0] // 8, :, 3] > 40)[0]; cx = float(xs.mean()) if len(xs) else im.shape[1] / 2
    cv2.imwrite(os.path.join(OUT, id_ + ".png"), im); meta.append(dict(id=id_, name=name, w=im.shape[1], h=im.shape[0], pxm=PXM, cx=round(cx, 1), lenM=lenM, **kw))
add("jian_met_cloisonne", "Jian with cloisonne hilt (Met)", met_jian(), 0.88, family="sabre", hands=1, gripA=0.12, gripB=None, dmin=14, dmax=24, speed=1.1, risky=False)
json.dump(meta, open(os.path.join(OUT, "extra_jian.json"), "w"), indent=1); print("jian:", [m["id"] for m in meta])
