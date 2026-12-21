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

def hook_cut(box, hook_poly, clamps, name):
    """a hook sword hung on a teal wall (Forbidden City, Qing weapons). The wall is light except on the right, so: dark or whitish pixels = sword on the light part; the hook, which touches the dark part of the wall, is traced by hand (hook_poly). The two white plastic wall clamps are taken out: the part outside the sword is cut away and the part over the sword is filled with sword pixels copied from beside the clamp (grip wrap / bar)."""
    im = cv2.imread(os.path.join(W, "hook_forbidden_city.jpg")); h, w = im.shape[:2]; V = cv2.GaussianBlur(cv2.cvtColor(im, cv2.COLOR_BGR2HSV)[..., 2], (0, 0), 1.0)
    sm_ = cv2.GaussianBlur(im, (0, 0), 1.6).astype(np.int16); warm_ = (sm_[..., 1] - sm_[..., 2]) < 1          # the sword is brown/neutral (G <= R), the wall and its shadow are teal (G > R)
    m = ((((V < 120) & warm_) | (V > 208)) * 255).astype(np.uint8); x0, y0, x1, y1 = box; r = np.zeros_like(m); r[y0:y1, x0:x1] = m[y0:y1, x0:x1]
    r[:, hook_poly[0][0]:] = 0; poly = np.zeros_like(m); cv2.fillPoly(poly, [np.array(hook_poly, np.int32)], 255); r |= poly
    r = cv2.morphologyEx(r, cv2.MORPH_CLOSE, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7))); r = cv2.morphologyEx(r, cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (9, 9))); r = cv2.medianBlur(r, 9)
    n, lab, st, _ = cv2.connectedComponentsWithStats(r); k = 1 + np.argmax(st[1:, 4]); r = ((lab == k) * 255).astype(np.uint8)
    ff = r.copy(); mm = np.zeros((h + 2, w + 2), np.uint8); cv2.floodFill(ff, mm, (0, 0), 255); holes = cv2.bitwise_not(ff); n2, l2, s2, _ = cv2.connectedComponentsWithStats(holes)
    for i in range(1, n2):
        if s2[i, 4] < 2500: r[l2 == i] = 255                                      # small holes only: the gap between guard and grip is real
    img = im.copy(); al = r.copy()
    def run(col, y0_, y1_):                                                         # the first run of sword pixels in a column, between rows y0_ and y1_ -> (top, bottom)
        ys_ = np.nonzero(r[y0_:y1_, col] > 0)[0]
        if not len(ys_): return None
        t = ys_[0]; b = t
        for v_ in ys_[1:]:
            if v_ == b + 1: b = v_
            else: break
        return y0_ + t, y0_ + b
    for (rx0, ry0, rx1, ry1, sdx, sdy, mode, keep) in clamps:                      # mode "right": the body is as thick as just right of the clamp, "lerp": between the two sides; keep: columns of a post that stays below the body
        src = img[ry0 + sdy:ry1 + sdy, rx0 + sdx:rx1 + sdx].copy(); L_ = run(rx0 - 4, ry0, ry1); R_ = run(rx1 + 4, ry0, ry1)
        tl, bl = L_; tr, br = R_
        if mode == "right": tl, bl = tr - 0.105 * (rx1 + 4 - rx0 + 4), br - 0.105 * (rx1 + 4 - rx0 + 4)   # extrapolate the grip back along its own tilt
        for xx in range(rx0, rx1):
            f = (xx - rx0) / float(rx1 - rx0 - 1); top = tl + (tr - tl) * f; bot = (bl + (br - bl) * f) if mode == "lerp" else top + (br - tr)
            ramp = min(1.0, (xx - rx0 + 1) / 6.0, (rx1 - xx) / 6.0)
            for yy in range(ry0, ry1):
                if top <= yy <= bot:
                    img[yy, xx] = (src[yy - ry0, xx - rx0] * ramp + img[yy, xx] * (1 - ramp)).astype(np.uint8); al[yy, xx] = 255
                else:
                    al[yy, xx] = 0
                    if keep and yy > bot and keep[0] <= xx < keep[1]: al[yy, xx] = r[yy, xx]
    bar_ = np.zeros_like(al); bar_[765:850, 1575:1645] = 255; lit_ = ((cv2.cvtColor(img, cv2.COLOR_BGR2GRAY) > 105) & (al > 0) & (bar_ > 0)).astype(np.uint8) * 255   # leftover light wall strip beside the hook clamp
    lit_ = cv2.dilate(lit_, np.ones((5, 5), np.uint8)); img[:] = cv2.inpaint(img, lit_, 6, cv2.INPAINT_TELEA)
    cl = cv2.morphologyEx(al, cv2.MORPH_CLOSE, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (15, 15))); new = (cl > 0) & (al == 0)   # close the small gaps/notches in the grip and at the clamps
    if new.any(): img[:] = cv2.inpaint(img, (new * 255).astype(np.uint8), 5, cv2.INPAINT_TELEA)
    al = cl
    x, y, ww, hh = cv2.boundingRect(al); crop = img[y:y + hh, x:x + ww]; a = cv2.GaussianBlur(al[y:y + hh, x:x + ww], (0, 0), 0.8)
    return np.dstack([crop, a]), (x, y)
def level_and_turn(rgba, deg):
    """level the sword (the photo hangs it at a slant), then turn it so the grip end is at the top like every weapon sprite"""
    h, w = rgba.shape[:2]; pad = int(0.2 * max(h, w)); big = cv2.copyMakeBorder(rgba, pad, pad, pad, pad, cv2.BORDER_CONSTANT, value=(0, 0, 0, 0)); H, Wd = big.shape[:2]
    M = cv2.getRotationMatrix2D((Wd / 2, H / 2), deg, 1.0); rot = cv2.warpAffine(big, M, (Wd, H), flags=cv2.INTER_CUBIC, borderValue=(0, 0, 0, 0)); ys, xs = np.nonzero(rot[..., 3] > 20)
    rot = rot[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; return cv2.rotate(rot, cv2.ROTATE_90_CLOCKWISE)
def add(id_, name, rgba, lenM, **kw):
    k = PXM * lenM / rgba.shape[0]; im = cv2.resize(rgba, (max(3, int(round(rgba.shape[1] * k))), int(round(PXM * lenM))), interpolation=cv2.INTER_AREA)
    im = cv2.copyMakeBorder(im, 3, 3, 3, 3, cv2.BORDER_CONSTANT, value=(0, 0, 0, 0)); xs = np.nonzero(im[im.shape[0] // 8, :, 3] > 40)[0]; cx = float(xs.mean()) if len(xs) else im.shape[1] / 2
    cv2.imwrite(os.path.join(OUT, id_ + ".png"), im); meta.append(dict(id=id_, name=name, w=im.shape[1], h=im.shape[0], pxm=PXM, cx=round(cx, 1), lenM=lenM, **kw))
add("jian_met_cloisonne", "Jian with cloisonne hilt (Met)", met_jian(), 0.88, family="sabre", hands=1, gripA=0.12, gripB=None, dmin=14, dmax=24, speed=1.1, risky=False)
HOOK_LO = [(1300, 761), (1560, 783), (1650, 795), (1683, 800), (1707, 812), (1718, 827), (1723, 850), (1723, 880), (1717, 900), (1703, 917), (1683, 925), (1650, 930), (1627, 937), (1592, 942), (1598, 917), (1613, 903), (1640, 895), (1670, 891), (1687, 880), (1678, 863), (1675, 830), (1650, 828), (1600, 832), (1560, 829), (1300, 812)]
rg, _ = hook_cut((150, 600, 1740, 990), HOOK_LO, [(487, 622, 551, 746, 50, 5, "right", (484, 507)), (1583, 765, 1634, 850, -34, -3, "lerp", None)], "lo")
cv2.imwrite("/tmp/hook_lo_raw.png", rg)
add("hook_sword_lower", "Hook sword with hand guard (Qing, Forbidden City)", level_and_turn(rg, 6.0), 1.0, family="sabre", hands=1, gripA=0.14, gripB=None, dmin=14, dmax=24, speed=1.1, risky=False)
json.dump(meta, open(os.path.join(OUT, "extra_jian.json"), "w"), indent=1); print("jian:", [m["id"] for m in meta])
