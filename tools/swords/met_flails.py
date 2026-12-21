"""Two real military flails from the Metropolitan Museum photos, cut into parts: handle, weights, link windows.
   python3 tools/swords/met_flails.py .   (reads /tmp/cc0/photos*/70756217.jpg and 58752587.jpg once, then works from assets_src/swords/_work/met/*.png)"""
import cv2, numpy as np, os, sys, json, glob
R = sys.argv[1] if len(sys.argv) > 1 else "."; W = os.path.join(R, "assets_src", "swords", "_work", "met"); OUT = os.path.join(R, "assets_src", "swords", "extra"); os.makedirs(W, exist_ok=True)
def rgba(im, th=150, fill=True, close=5):
    """cut-out without the backdrop: solid pieces get a filled, slightly eroded matte with colours pulled from inside the edge (no grey fringe, no shadow); thin chains get a soft matte with the backdrop colour taken back out"""
    H, Wd = im.shape[:2]; sm = cv2.resize(im, (Wd // 8, H // 8), interpolation=cv2.INTER_AREA); bg = cv2.resize(cv2.medianBlur(sm, 41), (Wd, H), interpolation=cv2.INTER_CUBIC)
    d = np.abs(im.astype(int) - bg.astype(int)).sum(2).astype(np.float32)
    if fill:
        m = (d > th).astype(np.uint8) * 255; m = cv2.morphologyEx(m, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8)); m = cv2.morphologyEx(m, cv2.MORPH_CLOSE, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (close, close)))
        ff = m.copy(); cv2.floodFill(ff, np.zeros((H + 2, Wd + 2), np.uint8), (0, 0), 128); m = np.where(ff == 128, 0, 255).astype(np.uint8)
        core = cv2.erode(m, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7))); ring = cv2.dilate(core, np.ones((9, 9), np.uint8)) & ~cv2.erode(core, np.ones((9, 9), np.uint8))
        rgb = cv2.inpaint(im, ring, 4, cv2.INPAINT_TELEA); al = cv2.GaussianBlur(core, (0, 0), 0.9); return np.dstack([rgb, al])
    a = np.clip((d - 120) / 80.0, 0, 1); a = cv2.GaussianBlur(a, (0, 0), 0.6); af = np.maximum(a, 0.12)[..., None]
    rgb = np.clip((im.astype(np.float32) - (1 - af) * bg.astype(np.float32)) / af, 0, 255).astype(np.uint8)
    low = ((a < 0.25) * 255).astype(np.uint8); rgb = cv2.inpaint(rgb, cv2.dilate(low, np.ones((3, 3), np.uint8)), 3, cv2.INPAINT_TELEA)
    return np.dstack([rgb, (a * 255).astype(np.uint8)])
def rgba_dark(im, lo, span):
    """matte for chains that are darker than the backdrop: alpha from how much darker each pixel is, backdrop colour taken back out of the edge"""
    H, Wd = im.shape[:2]; sm = cv2.resize(im, (Wd // 8, H // 8), interpolation=cv2.INTER_AREA); bg = cv2.resize(cv2.medianBlur(sm, 41), (Wd, H), interpolation=cv2.INTER_CUBIC)
    g = cv2.cvtColor(im, cv2.COLOR_BGR2GRAY).astype(np.float32); gb = cv2.cvtColor(bg, cv2.COLOR_BGR2GRAY).astype(np.float32); a = np.clip((gb - g - lo) / span, 0, 1); a = cv2.GaussianBlur(a, (0, 0), 0.7)
    af = np.maximum(a, 0.15)[..., None]; rgb = np.clip((im.astype(np.float32) - (1 - af) * bg.astype(np.float32)) / af, 0, 255).astype(np.uint8)
    rgb = cv2.inpaint(rgb, cv2.dilate(((a < 0.3) * 255).astype(np.uint8), np.ones((3, 3), np.uint8)), 3, cv2.INPAINT_TELEA); return np.dstack([rgb, (a * 255).astype(np.uint8)])
def tight(p):
    ys, xs = np.nonzero(p[..., 3] > 40); return p[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
def body(p, lo, top_lo=None):
    """keep the rows of a hanging weight that are wide enough (drops the chain's eye ring and links above and below it)"""
    w = (p[..., 3] > 40).sum(1); mx = w.max(); rows = np.nonzero(w >= lo * mx)[0]; t = np.nonzero(w >= (top_lo if top_lo else lo) * mx)[0]
    return tight(p[max(0, t.min() - 1):rows.max() + 3])
def biggest(p, x0=None, x1=None):
    m = (p[..., 3] > 40).astype(np.uint8); k, lab, st, _ = cv2.connectedComponentsWithStats(m); i = 1 + int(np.argmax(st[1:, 4])); q = p.copy(); q[lab != i, 3] = 0; return q
if not os.path.exists(os.path.join(W, "p_handle.png")):
    ia = cv2.imread(glob.glob("/tmp/cc0/photos*/70756217.jpg")[0]); ib = cv2.imread(glob.glob("/tmp/cc0/photos*/58752587.jpg")[0]); a = rgba(ia); b = rgba(ib); a2 = rgba(ia, 0, False); b2 = rgba(ib, 0, False)
    cv2.imwrite(os.path.join(W, "p_handle.png"), biggest(tight(rgba(ia, 230)[500:1548, 400:570])))        # 2890: the flared-butt tube and its neck
    cv2.imwrite(os.path.join(W, "p_ball1.png"), body(biggest(a[1480:1740, 580:850]), 0.3, 0.2)); cv2.imwrite(os.path.join(W, "p_ball2.png"), body(biggest(a[1170:1380, 730:960]), 0.3, 0.2))
    cv2.imwrite(os.path.join(W, "p_link.png"), a2[740:806, 665:700])
    cv2.imwrite(os.path.join(W, "q_handle.png"), tight(biggest(b[900:1760, 440:620]))); cv2.imwrite(os.path.join(W, "q_ball.png"), body(biggest(b[30:230, 400:620]), 0.22)); cv2.imwrite(os.path.join(W, "q_link.png"), b2[203:444, 475:570])
def L(n): return cv2.imread(os.path.join(W, n + ".png"), cv2.IMREAD_UNCHANGED)
def put(name, img, pxm_k):
    cv2.imwrite(os.path.join(OUT, name + ".png"), img)
sc = lambda p, k: cv2.resize(p, (max(3, int(round(p.shape[1] * k))), max(3, int(round(p.shape[0] * k)))), interpolation=cv2.INTER_AREA)
PXM = 420; meta = []
def prop(id_, img, gripA, name, PXM=PXM):
    img = cv2.copyMakeBorder(img, 3, 3, 3, 3, cv2.BORDER_CONSTANT, value=(0, 0, 0, 0))              # a transparent margin, so the picture is never cut at its bounds
    meta.append(dict(id=id_, name=name, family="prop", hands=1, lenM=round(img.shape[0] / PXM, 3), gripA=gripA, gripB=None, dmin=0, dmax=0, speed=1, cx=round(img.shape[1] / 2.0, 1), w=img.shape[1], h=img.shape[0], pxm=PXM)); put(id_, img, 0)
def centred(p):
    """pad a link window on one side so the chain's own centre line is the middle of the picture (the game centres the picture on the line between two chain nodes)"""
    a = p[..., 3].astype(np.float64); cx = (a.sum(0) * np.arange(p.shape[1])).sum() / max(a.sum(), 1); d = int(round(2 * cx - (p.shape[1] - 1)))
    return cv2.copyMakeBorder(p, 0, 0, max(0, -d), max(0, d), cv2.BORDER_CONSTANT, value=(0, 0, 0, 0))
def one_run(p):
    """a straight handle is one run of pixels per row: keep only the run that continues the one above (drops chain bits and shadow patches stuck to its sides)"""
    q = p.copy(); prev = None
    for y in range(p.shape[0] - 1, -1, -1) if False else range(p.shape[0]):
        a = p[y, :, 3] > 60; runs = []; x = 0
        while x < len(a):
            if a[x]:
                x0 = x
                while x < len(a) and a[x]: x += 1
                runs.append((x0, x))
            else: x += 1
        if not runs: continue
        if prev is None: best = max(runs, key=lambda r: r[1] - r[0])
        else: best = max(runs, key=lambda r: (min(r[1], prev[1]) - max(r[0], prev[0])) * 1000 + (r[1] - r[0]))
        keep = np.zeros(len(a), bool); keep[best[0]:best[1]] = True; keep = cv2.dilate(keep.astype(np.uint8), np.ones(3, np.uint8)).astype(bool)[:len(a)] if False else keep
        q[y, ~keep, 3] = 0
        if prev is None or (best[1] - best[0]) > 0.5 * (prev[1] - prev[0]): prev = best
    return q
def deskew(p):
    """straighten a handle photographed slightly tilted: fit a line through the centres of its rows and rotate it upright"""
    ys = []; xs = []
    for y in range(0, p.shape[0], 3):
        r = np.nonzero(p[y, :, 3] > 100)[0]
        if len(r) > 3: ys.append(y); xs.append(r.mean())
    sl = np.polyfit(ys, xs, 1)[0]; ang = np.degrees(np.arctan(sl)); H, Wd = p.shape[:2]; pad = int(abs(sl) * H) + 4
    q = cv2.copyMakeBorder(p, 0, 0, pad, pad, cv2.BORDER_CONSTANT, value=(0, 0, 0, 0)); M = cv2.getRotationMatrix2D((q.shape[1] / 2, H / 2), -ang, 1.0)
    return tight(cv2.warpAffine(q, M, (q.shape[1], H), flags=cv2.INTER_CUBIC, borderValue=(0, 0, 0, 0)))
def centre(p): xs = np.nonzero(p[-6, :, 3] > 40)[0]; return float(xs.mean())
# ---- 36.25.2890: iron handle with two chains of fine twisted links, each with a pear-shaped weight
h = cv2.rotate(tight(one_run(deskew(L("p_handle")))), cv2.ROTATE_180); k = PXM * 0.62 / h.shape[0]; h = sc(h, k)                # 0.50 m long, butt up
b1 = L("p_ball1"); b2 = L("p_ball2"); kb = k * 1.0; b1 = sc(L("p_ball1"), kb * 2); b2 = sc(L("p_ball2"), kb * 2)
lk = centred(L("p_link")); lk = sc(lk, 1.0)
prop("met_pear_a", b1, 0.06, "weight", 840); prop("met_pear_b", b2, 0.06, "weight", 840); prop("met_twist_link", lk, 0.5, "link")
meta.append(dict(id="flail_met2", name="Two-chain flail (Met 36.25.2890)", family="blunt", hands=1, lenM=1.15, gripA=0.12, gripB=None, dmin=20, dmax=34, speed=0.80, cx=round(centre(h), 1), risky=True, w=h.shape[1], h=h.shape[0], pxm=PXM, chainLen=0.55, ballR=0.04,
  chains=[dict(len=0.55, ballR=0.04, ballItem="met_pear_a", ballK=1.4, linkItem="met_twist_link", dx=0, fan=-0.012, mass=4, sub=1, lenK=1.5), dict(len=0.70, ballR=0.045, ballItem="met_pear_b", ballK=1.4, linkItem="met_twist_link", dx=0, fan=0.012, mass=5, sub=1, lenK=1.5)])); put("flail_met2", h, 0)
# ---- 14.25.1366: short iron tube handle with three long-linked chains ending in faceted weights
h3 = cv2.rotate(tight(one_run(deskew(L("q_handle")))), cv2.ROTATE_180); k3 = PXM * 0.34 / h3.shape[0]; h3 = sc(h3, k3)
bq = cv2.rotate(L("q_ball"), cv2.ROTATE_180); bq = sc(bq, k3 * 2.3); lq = sc(centred(L("q_link")), 0.5)
prop("met_facet", bq, 0.05, "weight", 840); prop("met_oval_link", lq, 0.5, "link")
meta.append(dict(id="flail_met3", name="Three-chain flail (Met 14.25.1366)", family="blunt", hands=1, lenM=0.70, gripA=0.15, gripB=None, dmin=22, dmax=36, speed=0.85, cx=round(centre(h3), 1), risky=True, w=h3.shape[1], h=h3.shape[0], pxm=PXM, chainLen=0.34, ballR=0.04,
  chains=[dict(len=0.30, pitch=0.10, sub=1, lenK=1.17, ballR=0.04, ballItem="met_facet", ballK=1.0, linkItem="met_oval_link", dx=0, fan=-0.03, mass=4), dict(len=0.20, pitch=0.10, sub=1, lenK=1.17, ballR=0.04, ballItem="met_facet", ballK=1.0, linkItem="met_oval_link", dx=0.0, mass=4), dict(len=0.30, pitch=0.10, sub=1, lenK=1.17, ballR=0.04, ballItem="met_facet", ballK=1.0, linkItem="met_oval_link", dx=0, fan=0, mass=4)])); put("flail_met3", h3, 0)
# ---- 58752556: tube handle, twisted rope chain, star-spiked ball;   58747991: fluted handle, chain of pierced discs, bell weight
def upright_axis(p):
    """rotate so the long axis of the piece is vertical (handles photographed on a slant)"""
    ys, xs = np.nonzero(p[..., 3] > 100); pts = np.column_stack([xs, ys]).astype(np.float32); (cx, cy), (w, h), ang = cv2.minAreaRect(pts)
    if w > h: ang += 90
    pad = int(max(p.shape[:2]) * 0.5); q = cv2.copyMakeBorder(p, pad, pad, pad, pad, cv2.BORDER_CONSTANT, value=(0, 0, 0, 0)); M = cv2.getRotationMatrix2D((cx + pad, cy + pad), ang, 1.0)
    return tight(cv2.warpAffine(q, M, (q.shape[1], q.shape[0]), flags=cv2.INTER_CUBIC, borderValue=(0, 0, 0, 0)))
if not os.path.exists(os.path.join(W, "s_handle.png")):
    ia = cv2.imread(glob.glob("/tmp/cc0/photos*/58752556.jpg")[0]); ib = cv2.imread(glob.glob("/tmp/cc0/photos*/58747991.jpg")[0]); a = rgba(ia, 60); b = rgba(ib, 60); a2 = rgba_dark(ia, 45, 40); b2 = rgba_dark(ib, 30, 40); S = 1 / 0.35
    hs0 = a[int(70 * S):int(570 * S), int(222 * S):int(274 * S)].copy(); hs0[:int(40 * S), :int(15 * S), 3] = 0                  # the top ring stays, the chain passing through it on the left does not
    cv2.imwrite(os.path.join(W, "s_handle.png"), tight(biggest(hs0)))
    a3 = rgba(ia, 110, True, 29); sb = a3[int(15 * S):int(170 * S), int(20 * S):int(134 * S)].copy()          # a stricter matte for the ball: the soft shadow beside its spikes is not part of it
    cv2.imwrite(os.path.join(W, "s_ball.png"), tight(biggest(sb)))
    cv2.imwrite(os.path.join(W, "s_link.png"), a2[int(66 * S):int(122 * S), int(158 * S):int(232 * S)])
    chain = b.copy(); chain[:, :int(478 * S), 3] = chain[:, :int(478 * S), 3]; hb = b.copy(); hb[int(76 * S):int(400 * S), int(55 * S):int(114 * S), 3] = 0          # the handle is everything outside the box around the chain and weight
    cv2.imwrite(os.path.join(W, "t_handle.png"), tight(biggest(hb[int(40 * S):int(600 * S), int(98 * S):int(385 * S)])))
    cv2.imwrite(os.path.join(W, "t_ball.png"), tight(biggest(rgba(ib, 120, True, 21)[int(325 * S):int(396 * S), int(56 * S):int(132 * S)])))
    cv2.imwrite(os.path.join(W, "t_link.png"), b2[int(92 * S):int(330 * S), int(71 * S):int(111 * S)])
hs = cv2.rotate(upright_axis(L("s_handle")), cv2.ROTATE_180); ks = PXM * 0.46 / hs.shape[0]; hs = sc(hs, ks)
bs = cv2.rotate(L("s_ball"), cv2.ROTATE_90_COUNTERCLOCKWISE); bs = sc(bs, ks * 2.0); ls = cv2.rotate(centred(cv2.rotate(L("s_link"), cv2.ROTATE_90_CLOCKWISE)), cv2.ROTATE_180) if False else centred(cv2.rotate(L("s_link"), cv2.ROTATE_90_CLOCKWISE))
prop("met_star", bs, 0.06, "weight", 840); prop("met_rope_link", sc(ls, 0.6), 0.5, "link")
meta.append(dict(id="flail_met_star", name="Star-spiked flail (Met 58752556)", family="blunt", hands=1, lenM=0.95, gripA=0.2, gripB=None, dmin=24, dmax=38, speed=0.85, cx=round(centre(hs), 1), risky=True, w=hs.shape[1], h=hs.shape[0], pxm=PXM, chainLen=0.32, ballR=0.06,
  chains=[dict(len=0.32, pitch=0.08, ballR=0.06, ballItem="met_star", ballK=2.3, linkItem="met_rope_link", sub=1, lenK=1.25, mass=5)])); put("flail_met_star", hs, 0)
ht = cv2.rotate(upright_axis(L("t_handle")), cv2.ROTATE_180); kt = PXM * 0.5 / ht.shape[0]; ht = sc(ht, kt)
bt = sc(L("t_ball"), kt * 2); lt = sc(centred(L("t_link")[:235]), 0.5)
prop("met_bell", bt, 0.08, "weight", 840); prop("met_disc_link", lt, 0.5, "link")
meta.append(dict(id="flail_met_disc", name="Disc-chain flail (Met 58747991)", family="blunt", hands=1, lenM=1.0, gripA=0.2, gripB=None, dmin=22, dmax=36, speed=0.85, cx=round(centre(ht), 1), risky=True, w=ht.shape[1], h=ht.shape[0], pxm=PXM, chainLen=0.4, ballR=0.04,
  chains=[dict(len=0.4, pitch=0.06, ballR=0.04, ballItem="met_bell", ballK=2.6, linkItem="met_disc_link", sub=1, lenK=1.15, mass=5)])); put("flail_met_disc", ht, 0)
# ---- the chain whip and the double flail, from the same real iron handle (36.25.2890): a short grip with a long thin twisted-link chain, and two of the handle butt to butt (the flared butts make the middle of the staff), a chain at each end
h0 = tight(one_run(deskew(L("p_handle")))); kw = PXM * 0.45 / h0.shape[0]; hw = cv2.rotate(sc(h0, kw), cv2.ROTATE_180)             # butt up, the neck (where the chain hangs) at the bottom
bw = sc(L("p_ball1"), kb * 2 * 0.55); prop("met_whip_tip", bw, 0.06, "weight", 840)
meta.append(dict(id="chain", name="Chain whip", family="blunt", hands=1, lenM=round(hw.shape[0] / PXM + 1.3 + 0.03, 2), gripA=0.20, gripB=None, dmin=14, dmax=26, speed=1.0, cx=round(centre(hw), 1), risky=True, w=hw.shape[1], h=hw.shape[0], pxm=PXM, chainLen=1.3, ballR=0.03, chainMass=1.0,
  chains=[dict(len=1.3, ballR=0.03, ballItem="met_whip_tip", ballK=0.9, linkItem="met_twist_link", sub=1, lenK=1.5, mass=1.0)])); put("chain", hw, 0)
top_ = sc(h0, kw); bot_ = cv2.rotate(top_, cv2.ROTATE_180); dxj = int(round(centre(cv2.rotate(top_, cv2.ROTATE_180)) - centre(top_)))
def cxr(p, y): xs = np.nonzero(p[y, :, 3] > 40)[0]; return float(xs.mean()) if len(xs) else p.shape[1] / 2.0
d_ = int(round(cxr(top_, top_.shape[0] - 3) - cxr(bot_, 2))); Wd = max(top_.shape[1], bot_.shape[1]) + abs(d_) + 4; ov = 2
stf = np.zeros((top_.shape[0] + bot_.shape[0] - ov, Wd, 4), np.uint8); xt = 2 + max(0, -d_); xb = 2 + max(0, d_)
stf[:top_.shape[0], xt:xt + top_.shape[1]] = top_; reg = stf[top_.shape[0] - ov:, xb:xb + bot_.shape[1]]; stf[top_.shape[0] - ov:, xb:xb + bot_.shape[1]] = np.where(bot_[..., 3:] > 127, bot_, reg); stf = tight(stf)
meta.append(dict(id="double_flail", name="Double flail", family="twohand", hands=2, lenM=round(stf.shape[0] / PXM + 0.7, 2), gripA=0.5, gripB=0.30, dmin=24, dmax=40, speed=0.80, cx=round(float(np.mean(np.nonzero(stf[stf.shape[0] // 2, :, 3] > 40)[0])), 1), risky=True, w=stf.shape[1], h=stf.shape[0], pxm=PXM, chainLen=0.34, ballR=0.04,
  chains=[dict(len=0.34, ballR=0.04, ballItem="met_pear_a", ballK=1.4, linkItem="met_twist_link", fan=-0.01, mass=4, sub=1, lenK=1.5), dict(len=0.34, ballR=0.04, ballItem="met_pear_b", ballK=1.4, linkItem="met_twist_link", top=True, fan=0.01, mass=4, sub=1, lenK=1.5)])); put("double_flail", stf, 0)
json.dump(meta, open(os.path.join(OUT, "extra_met.json"), "w"), indent=1); print([(m["id"], m["w"], m["h"]) for m in meta])
