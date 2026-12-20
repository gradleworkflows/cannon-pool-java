"""Re-cut pieces from the ORIGINAL photo (the contact sheets shrank every photo twice, so thin or small pieces came out blurry).
python3 hires_recut.py repo work_dir layout.json id [id ...]   ->  assets_src/swords/_work/hires/<id>.png (upright, same orientation rule as normalize.py)
The small cut piece is found in the photo by template matching, then its mask is stretched over the full-size crop."""
import sys, os, json
import numpy as np, cv2
R, WORK, LAY = sys.argv[1:4]; ids = sys.argv[4:]
sys.argv = ["normalize", WORK]
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "normalize.py")).read().split("out = {}")[0]; ns = {}; exec(src, ns); upright = ns["upright"]
cut_src = json.load(open(os.path.join(WORK, "cut_src.json"))); lay = json.load(open(LAY)); cells = {c["id"]: c for s in lay["sheets"] for c in s["cells"]}; sheet_w = lay["sheets"][0]["size"][0]
ret_w = cv2.imread(os.path.join(WORK, "returned", "plates_1.png"), cv2.IMREAD_UNCHANGED).shape[1]; f = ret_w / sheet_w
for k in ids:
    c = cells[cut_src[k]["plate"]]; name = cut_src[k]["file"]
    ph = next((cv2.imread(p) for p in (os.path.join("/tmp/cc0/photos", name), os.path.join("/tmp/cc0/photos_b", name)) if os.path.exists(p)), None)
    cut = cv2.imread(os.path.join(WORK, "cut", k + ".png"), cv2.IMREAD_UNCHANGED)
    s = c["img"][2] * f / ph.shape[1]; small = cv2.resize(ph, None, fx=s, fy=s, interpolation=cv2.INTER_AREA)
    t = cut[..., :3].copy(); m = (cut[..., 3] > 40).astype(np.uint8) * 255; m3 = cv2.merge([m, m, m]).astype(np.float32) / 255
    res = cv2.matchTemplate(small, t, cv2.TM_SQDIFF, mask=cv2.merge([m, m, m]))
    _, _, loc, _ = cv2.minMaxLoc(res); x, y = loc; h, w = cut.shape[:2]
    X0, Y0, X1, Y1 = [int(round(v / s)) for v in (x, y, x + w, y + h)]; crop = ph[Y0:Y1, X0:X1]
    alpha = cv2.resize(cut[..., 3], (crop.shape[1], crop.shape[0]), interpolation=cv2.INTER_CUBIC); alpha = cv2.erode(alpha, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (3, 3))) if os.environ.get("ERODE", "1") == "1" else alpha; alpha = cv2.GaussianBlur(alpha, (0, 0), 0.8)      # one pixel in: no halo of the wall
    hi = np.dstack([crop, alpha]); r, _ = upright(hi)
    if r.shape[0] > 900: q = 900.0 / r.shape[0]; r = cv2.resize(r, None, fx=q, fy=q, interpolation=cv2.INTER_AREA)
    cv2.imwrite(os.path.join(R, "assets_src", "swords", "_work", "hires", k + ".png"), r); print(k, "photo", ph.shape[:2], "piece was", cut.shape[:2], "now", r.shape[:2], "match", round(float(cv2.minMaxLoc(res)[0]) / max(1, m.sum() / 255 * 3 * 255 * 255) , 4))
