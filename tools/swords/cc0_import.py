"""Step 9. Put the pieces of the cc0_missing sheets (cut by split_plates.py, prefixes KA / KB) into assets_src/swords.
python3 cc0_import.py repo wkA wkB
 - ordinary swords (hilt found)           -> assets_src/swords/swords/<id>.png   (build_atlas.py classifies them by shape)
 - daggers, maces, picks, katars, ...     -> assets_src/swords/extra/<id>.png + extra_cc0.json (class stats below, length in metres)
 - everything in DROP                     -> ignored (scabbards, spearheads, blurry or cropped pieces, found by eye)
The piece id is the cut id, in lower case ("kb017").  Orientation: swords stand tip up (normalize.py); for heads (mace, pick, axe, polearm) the wider end is the striking end."""
import sys, os, json, shutil
import numpy as np, cv2
R, WA, WB = sys.argv[1], sys.argv[2], sys.argv[3]
SRC = os.path.join(R, "assets_src", "swords"); EX = os.path.join(SRC, "extra"); PXM = 130
# kind: (name, family, hands, lenM, dmin, dmax, speed, gripA, gripB, head_is_strike_end)
KINDS = {
  "mace":    ("Mace",               "blunt",   1, 0.70, 16, 28, 0.95, 0.14, None, True),
  "pick":    ("War pick",           "blunt",   1, 0.85, 20, 32, 0.90, 0.14, None, True),
  "hammer":  ("Hammer",             "blunt",   1, 0.80, 20, 32, 0.90, 0.14, None, True),
  "axe":     ("Battle axe",         "blunt",   1, 0.85, 19, 31, 0.95, 0.14, None, True),
  "polearm": ("Halberd, long",      "polearm", 2, 2.10, 26, 40, 0.70, 0.30, 0.55, True),
  "long_hammer": ("Long war hammer", "blunt", 2, 1.55, 28, 42, 0.78, 0.30, 0.55, True),
  "long_pick":   ("Long war pick",   "blunt", 2, 1.55, 28, 42, 0.78, 0.30, 0.55, True),
  "guard_pick":  ("Horseman's pick",  "blunt", 1, 1.05, 22, 36, 0.85, 0.10, None, True),
  "long_mace":   ("Two-handed mace", "blunt", 2, 1.25, 28, 42, 0.75, 0.30, 0.55, True),
  "dagger":  ("Dagger",             "dagger",  1, 0.40, 7, 13, 1.50, 0.18, None, False),
  "katar":   ("Katar",              "dagger",  1, 0.42, 9, 15, 1.40, 0.22, None, False),
  "machete": ("Machete",            "sabre",   1, 0.62, 12, 20, 1.15, 0.22, None, False),
}
KIND = {
 "mace": "KB083 KA130 KA156 KA157 KA158 KA159 KA160 KA161 KA164 KA188 KA201 KA202 KA203 KA209 KA257 KB017 KB022 KB074 KB075",
 "long_pick": "KA032 KA179",
 "guard_pick": "KA129",
 "long_hammer": "KA180 KA181",
 "long_mace": "KA269 KB135",
 "pick": "KA165 KA124 KA228 KA229 KA070",
 "hammer": "KA255",
 "axe": "KB008",
 "polearm": "KA034 KA026 KA055 KA056 KA057 KA110 KA111 KA122 KA125 KA126 KA127 KA092 KB035 KB036 KB037 KB038",
 "dagger": "KA046 KA047 KA048 KA049 KA050 KA051 KA066 KA133 KA136 KA137 KA138 KA139 KA168 KA169 KA172 KA184 KA186 KA193 KA194 KA220 KA221 KA222 KA238 KA239 KA240 KA241 KA242 KB047 KB077 KB084 KB085 KB086 KB087 KB095 KB098 KB099",
 "katar": "KA025 KA263 KB021 KB127",
 "machete": "KA262",
}
DROP = set("""KA234 KA235 KA157 KA202 KA203 KA035 KA061 KA182 KB134 KB090 KA243 KA168 KA169 KA172 KA184 KA136 KA138 KB046 KA204 KB102 KB103 KA037 KA036 KA039 KA042 KA043 KA044 KA045 KA052 KA058 KA060 KA063 KA114 KA115 KA131 KA132 KA140 KA143 KA145 KA146 KA147 KA148 KA149 KA150 KA154 KA166 KA170 KA171 KA174 KA175 KA176 KA177
KA183 KA185 KA187 KA189 KA190 KA191 KA192 KA195 KA196 KA197 KA198 KA199 KA200 KA205 KA206 KA208 KA211 KA212 KA213 KA214 KA217 KA218 KA226 KA230 KA231 KA232 KA233 KA246 KA247 KA248 KA249 KA250 KA251 KA252 KA253 KA256
KA259 KA260 KA264 KA270 KA271 KA272 KA273 KA274 KA276 KA277 KA278 KA279 KB018 KB019 KB020 KB024 KB025 KB026 KB027 KB028 KB039 KB040 KB042 KB043 KB044 KB045 KB050 KB052 KB057 KB058 KB059 KB076 KB078 KB080 KB081 KB082
KB091 KB092 KB094 KB097 KB107 KB108 KB109 KB111 KB112 KB113 KB115 KB116 KB117 KB118 KB119 KB125 KB126 KB128 KB137 KB138 KB139""".split())
G = {t[1] for t in json.load(open("/tmp/cc0/groups.json"))["G"]}
GRAFT_IDS = "KA030 KA031 KA225 KA227 KA006".split()
ALLOW = set(GRAFT_IDS) | set("KB046 KA038 KA040 KA041 KA053 KA059 KA094 KA095 KA096 KA101 KA118 KB049 KB051 KB068 KB069".split())       # a little under the size limit of normalize.py, but real swords
FORCE_SWORD = {"KB046", "KA258", "KA030", "KA031", "KA225", "KA227", "KA006"}                                                                         # gauntlet sword (pata): its hilt is a cup, which the width test does not see
EXTMACE = {"KB083"}                                                                               # crystal mace: the photo ends in the middle of the shaft, a real handle is joined on
FLIP = set("KB046 KA242".split())                                                                 # normalize.py stood these upside down
FORCE = {"KB046"} | set(GRAFT_IDS) | set(sum([v.split() for v in KIND.values()], []))
os.makedirs(os.path.join(SRC, "swords"), exist_ok=True); os.makedirs(EX, exist_ok=True)
EXT = set("KA258 KB104 KB105 KB106 KB110 KB114 KB046 KA220 KA221 KA222 KB095".split())     # gauntlet / fist swords (pata): the photo cut the blade off
def extend_cut_top(im, grow=0.9):
    """Piece stands tip up. If the blade is cut flat at the top (the photo ended), grow it: the blade's own steel texture is repeated upwards and the last 18 % taper to a point."""
    a = im[..., 3] > 40; H, W = a.shape; ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H, W = a.shape
    wd = a.sum(1); top = float(np.mean(wd[:3]));
    if top < 0.45 * wd[:max(4, int(H * .3))].max(): return im, False       # already ends in a point
    r0 = 4; cols = np.nonzero(a[r0])[0]; cx, hw = (cols.min() + cols.max()) / 2.0, max(2.0, (cols.max() - cols.min()) / 2.0)
    n = int(H * grow); tex = im[r0:r0 + max(8, int(H * .12))]; th = tex.shape[0]
    new = np.zeros((n, W, 4), np.uint8); c0 = int(round(cx - hw)); wdt = int(round(2 * hw)) + 1
    base = im[r0, c0:c0 + wdt].copy()
    for i in range(n):                                                      # i = 0 is the row nearest to the old top
        t = i / max(1, n - 1); k = i % (2 * th); k = k if k < th else 2 * th - 1 - k; row = tex[k, c0:c0 + wdt].copy()
        fr = max(0.0, (t - 0.82) / 0.18); half = hw * (1 - fr) if fr > 0 else hw
        xx = np.arange(wdt) - hw; m = np.abs(xx) <= max(0.6, half)
        row[~m] = 0; row[m, 3] = np.maximum(row[m, 3], 255) if True else 0
        new[n - 1 - i, c0:c0 + wdt] = row
    return np.vstack([new, im]), True
GRAFT = {"KA030": ("top", "KA009"), "KA031": ("bottom", "KA204"), "KA225": ("top", "KA275"), "KA227": ("bottom", "KA267"), "KA006": ("bottom", "KA015")}   # bare Japanese blade: (tang end, donor katana)
def donor_hilt(path):
    """real photographed handle: from the tsuba down to the pommel, cut out of a complete katana (it stands tip up, hilt at the bottom).  returns (image, tsuka width, tsuba rows)"""
    im = cv2.imread(path, cv2.IMREAD_UNCHANGED); a = im[..., 3] > 40; ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H = im.shape[0]
    wd = np.convolve(a.sum(1).astype(float), np.ones(3) / 3, "same")
    flipped = os.path.basename(path).startswith("KA267")                                                                                         # this close-up stands with the handle at the top
    if flipped: im = np.rot90(im, 2).copy(); a = im[..., 3] > 40; wd = np.convolve(a.sum(1).astype(float), np.ones(3) / 3, "same")
    lo = int(H * .04) if flipped else int(H * .4); g = lo + int(np.argmax(wd[lo:H - int(H * .08)]))                                                 # the widest row is the tsuba
    tw = float(np.median(wd[g + max(3, int(H * .06)):H - 2])); top = g
    while top > 0 and wd[top - 1] > (wd[g] + tw) / 2: top -= 1
    hilt = im[max(0, top - 1):]; return hilt, tw, max(2, g - top + 1)
MANUAL = {}
_mp = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "assets_src", "swords", "_work", "graft_manual.json")
if os.path.exists(_mp): MANUAL = json.load(open(_mp))
def graft_parts(im, tang, donor):
    """blade (tip up, tang trimmed) and real handle (scaled to the blade) as two pieces + the automatic placement (x0, y0 of the handle, in blade pixels)"""
    if tang == "top": im = np.rot90(im, 2).copy()
    a = im[..., 3] > 40; ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; H, W = im.shape[:2]
    a = im[..., 3] > 40; bw = max(6.0, float(np.median(a[int(H * .4):int(H * .85)].sum(1)))); wd = a.sum(1)
    cut = H
    while cut > int(H * .7) and wd[cut - 1] < 0.8 * bw: cut -= 1                                                            # the tang (narrow, with its hole) goes
    im = im[:max(cut - 2, int(H * .7))]; H = im.shape[0]; a = im[..., 3] > 40; W = im.shape[1]
    cols = np.nonzero(a[H - 6:].any(0))[0]; cx = (cols.min() + cols.max()) / 2.0
    hilt, tw, tt = donor_hilt(donor); k = 1.15 * bw / tw
    hilt = cv2.resize(hilt, (max(2, int(hilt.shape[1] * k)), max(2, int(hilt.shape[0] * k))), interpolation=cv2.INTER_AREA); hh, hw = hilt.shape[:2]
    ha = hilt[..., 3] > 40; hc = np.mean(np.nonzero(ha[int(hh * .5):].any(0))[0]) if ha[int(hh * .5):].any() else hw / 2          # the tsuka axis
    return im, hilt, cx - hc, H - max(1, int(tt * k * .5))
def compose(blade, hilt, x0, y0):
    H, W = blade.shape[:2]; hh, hw = hilt.shape[:2]; x0 = int(round(x0)); y0 = int(round(y0))
    lx, ly = min(0, x0), min(0, y0); out = np.zeros((max(H, y0 + hh) - ly, max(W, x0 + hw) - lx, 4), np.uint8)
    out[-ly:-ly + H, -lx:-lx + W] = blade
    reg = out[y0 - ly:y0 - ly + hh, x0 - lx:x0 - lx + hw]; ov = hilt[..., 3:] / 255.0
    reg[...] = (hilt * ov + reg * (1 - ov)).astype(np.uint8); reg[..., 3] = np.maximum(reg[..., 3], hilt[..., 3]); return out
def graft_hilt(im, tang, donor, key=None):
    """Japanese blade without handle: cut the tang off and put a real tsuka and tsuba (copied from a complete katana) on it.  Blade stands tip up, the hilt goes below.
    graft_manual.json (from the placement tool) overrides the automatic placement: {id: {x, y, s, fh, fb}}"""
    blade, hilt, x0, y0 = graft_parts(im, tang, donor); m = MANUAL.get(key)
    if m:
        H = blade.shape[0]
        if m.get("fb"): blade = blade[:, ::-1].copy()
        if m.get("fh"): hilt = hilt[:, ::-1].copy()
        if m.get("s", 1) != 1: hilt = cv2.resize(hilt, (max(2, int(hilt.shape[1] * m["s"])), max(2, int(hilt.shape[0] * m["s"]))), interpolation=cv2.INTER_AREA)
        x0, y0 = m["x"] * H, m["y"] * H
    return compose(blade, hilt, x0, y0)
def extend_bottom(im, grow=0.5):
    """pole of a polearm cut off at the butt (bottom here): repeat the pole's own texture"""
    a = im[..., 3] > 40; ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H, W = a.shape
    r1 = H - 3; cols = np.nonzero(a[r1])[0]
    if len(cols) == 0: return im
    c0, c1 = cols.min(), cols.max() + 1; th = max(8, int(H * .12)); tex = im[H - 3 - th:H - 3, c0:c1]; n = int(H * grow); new = np.zeros((n, W, 4), np.uint8)
    for i in range(n):
        k = i % (2 * th); k = k if k < th else 2 * th - 1 - k; new[i, c0:c1] = tex[th - 1 - k]
    return np.vstack([im, new])
import glob
def box(x, n=5): return np.convolve(x, np.ones(n) / n, "same")
def alpha_mean(im, r0, r1):
    a = im[r0:r1, :, 3] > 40
    return im[r0:r1, :, :3][a].mean(0) if a.any() else np.array([128., 128, 128])
def row_cx(a): return np.array([np.mean(np.nonzero(r)[0]) if r.any() else np.nan for r in a])
def join(up, lo, ov, cu, cl, gain=True):
    """real part below a real part: the lower piece slides under the upper one by ov rows, colours of the lower one are matched to the upper one at the seam, then a soft crossfade"""
    ov = max(1, min(ov, up.shape[0] // 2, lo.shape[0] // 2)); lo = lo.copy()
    if gain:
        g = alpha_mean(up, up.shape[0] - 2 * ov, up.shape[0]) / np.maximum(alpha_mean(lo, 0, 2 * ov), 1); g = np.clip(g, .6, 1.6)
        lo[..., :3] = np.clip(lo[..., :3].astype(np.float32) * g, 0, 255).astype(np.uint8)
    dx = int(round(cu - cl)); Hu, Wu = up.shape[:2]; Hl, Wl = lo.shape[:2]; left = min(0, dx); Wc = max(Wu, dx + Wl) - left; Hc = Hu + Hl - ov
    U = np.zeros((Hc, Wc, 4), np.float32); U[:Hu, -left:-left + Wu] = up
    L = np.zeros((Hc, Wc, 4), np.float32); L[Hu - ov:Hu - ov + Hl, dx - left:dx - left + Wl] = lo
    t = np.zeros(Hc); t[Hu - ov:Hu] = (np.arange(ov) + .5) / ov; t[Hu:] = 1.0
    wl = L[..., 3] / 255. * t[:, None]; wu = U[..., 3] / 255. * (1 - t)[:, None]; tot = wu + wl + 1e-6
    out = np.zeros((Hc, Wc, 4), np.uint8); out[..., :3] = ((U[..., :3] * wu[..., None] + L[..., :3] * wl[..., None]) / tot[..., None]).astype(np.uint8)
    out[..., 3] = np.maximum(U[..., 3], L[..., 3]).astype(np.uint8); return out
_BD = None
def blade_donors():
    """complete real blades (point at the top, guard below) from the sword set"""
    global _BD
    if _BD is not None: return _BD
    _BD = []
    for f in sorted(glob.glob(os.path.join(SRC, "swords", "*.png"))):
        k = os.path.basename(f)[:-4]
        if k in EXT or k in GRAFT or k in FORCE_SWORD: continue
        im = cv2.imread(f, cv2.IMREAD_UNCHANGED)
        if im is None or im.ndim < 3 or im.shape[2] < 4: continue
        a = im[..., 3] > 40
        if not a.any(): continue
        ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H = im.shape[0]
        if H < 140: continue
        wd = box(a.sum(1).astype(float)); med = np.median(wd[int(H * .2):int(H * .5)])
        if med < 6 or wd[:3].max() > .45 * med: continue                                         # not a clean point
        g = int(H * .4) + int(np.argmax(wd[int(H * .4):]))
        runs = (np.diff(a[:g].astype(np.int8), axis=1) == 1).sum(1) + a[:g, 0]                    # blade pieces per row: more than one = fork, double blade, gap
        if (runs > 1).mean() > .01: continue
        gray = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2GRAY).astype(float); tex = float(np.std(gray[:int(g * .8)][a[:int(g * .8)]])); _BD.append((k, im, wd, row_cx(a), g, tex))
    return _BD
def donor_blade_extend(im, k, grow=0.9):
    force = k in ("KB046",)                                                                             # the tip is lost in glare: it looks rounded, not cut, so the test below must not skip it
    """blade of a fist or gauntlet sword cut off by the photo: a real tip, cut out of a complete sword, is put on the cut end (tip up)"""
    a = im[..., 3] > 40; ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H, W = a.shape
    wd = a.sum(1); m = max(6, int(H * .05))
    if not force and float(np.mean(wd[:3])) < 0.45 * wd[:max(4, int(H * .3))].max(): return im, False       # already ends in a point
    wt = float(np.median(wd[2:m + 2])); ct = float(np.nanmean(row_cx(a[2:m + 2]))); col = alpha_mean(im, 0, m * 2); L = H * grow; best = None
    gr = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2GRAY).astype(float); ttex = float(np.std(gr[:int(H * .6)][a[:int(H * .6)]]))
    for dk, dim, dwd, dcx, g, dtex in blade_donors():
        d = max(4, int(g * .04))
        for r1 in range(max(d + 2, int(g * .12)), int(g * .85), 3):
            w1 = float(np.median(dwd[r1 - d:r1 + d]))
            if w1 < 4: continue
            sc = wt / w1
            if not .45 < sc < 2.6: continue
            stab = float(np.std(dwd[r1 - d:r1 + d]) / w1); tilt = abs(dcx[r1] - np.nanmean(dcx[3:13])) / w1
            if stab > .1: continue
            dc = np.linalg.norm(alpha_mean(dim, r1 - d, r1 + d) - col); score = abs(r1 * sc - L) / L + dc / 70.0 + abs(np.log((dtex + 4) / (ttex + 4))) * 1.2 + stab * 6 + tilt * .2
            if best is None or score < best[0]: best = (score, dk, dim, r1, sc, dcx[r1], d)
    if best is None: return extend_cut_top(im, grow)
    score, dk, dim, r1, sc, dcx1, d = best; ov = max(6, int(H * .04)); seg = dim[:r1 + ov // max(sc, .3) .__int__() + 4] if False else dim[:int(r1 + ov / sc) + 2]
    seg = cv2.resize(seg, (max(2, int(seg.shape[1] * sc)), max(2, int(seg.shape[0] * sc))), interpolation=cv2.INTER_AREA)
    sa = seg[..., 3] > 40; cl = float(np.nanmean(row_cx(sa[-ov:]))); out = join(seg, im, ov, cl, ct)
    print("  blade %s: tip of %s (score %.2f, scale %.2f)" % (k, dk, score, sc)); return out, True
_PD = None
def pole_donors():
    """long real shafts of the other polearms: (id, shaft piece, width, colour)"""
    global _PD
    if _PD is not None: return _PD
    _PD = []
    for w in (WA, WB):
        for k in (KIND["polearm"] + " " + KIND["mace"]).split():
            f = os.path.join(w, "colour", k + ".png")
            if not k.startswith("KA" if w == WA else "KB"): continue
            if not os.path.exists(f): f = os.path.join(w, "upright", k + ".png")
            if os.path.exists(os.path.join(SRC, "_work", "hires", k + ".png")): f = os.path.join(SRC, "_work", "hires", k + ".png")
            if not os.path.exists(f): continue
            im = cv2.imread(f, cv2.IMREAD_UNCHANGED); a = im[..., 3] > 40
            if not a.any(): continue
            ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H = im.shape[0]; n = max(2, int(H * .3)); wd0 = a.sum(1)
            if wd0[H - n:].max() > wd0[:n].max() * 1.05: im = im[::-1].copy(); a = im[..., 3] > 40; wd0 = a.sum(1)       # head up
            wd = box(wd0.astype(float), 7); mw = float(np.median(wd[int(H * .6):])); ok = (wd > .7 * mw) & (wd < 1.35 * mw); ok[:int(H * .15)] = False
            best = (0, 0); st = None
            for i, v in enumerate(ok):                                                         # the longest even stretch of shaft
                if v and st is None: st = i
                if (not v or i == len(ok) - 1) and st is not None:
                    if i - st > best[1] - best[0]: best = (st, i)
                    st = None
            r0, r1 = best; mg = int((r1 - r0) * .06); r0 += mg; r1 -= mg
            if r1 - r0 < 80: continue
            _PD.append((k, im[r0:r1], mw, alpha_mean(im, r0, r1)))
    return _PD
def donor_pole_extend(im, k, n):
    """pole cut off at the butt (bottom): a real piece of shaft from another polearm (width and colour matched) is joined on"""
    a = im[..., 3] > 40; ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H, W = a.shape; wd = a.sum(1)
    m = max(8, int(H * .15)); wt = float(np.median(wd[H - m:])); ct = float(np.nanmean(row_cx(a[H - m:]))); col = alpha_mean(im, H - m, H); best = None
    for dk, seg, mw, dcol in pole_donors():
        if dk == k: continue
        sc = wt / mw
        if not .25 < sc < 3: continue
        score = np.linalg.norm(dcol - col) / 100.0 + max(0.0, n - seg.shape[0] * sc) / n * 2.0
        if best is None or score < best[0]: best = (score, dk, seg, sc)
    if best is None: return extend_bottom(im, n / H)
    score, dk, seg, sc = best; seg = cv2.resize(seg, (max(2, int(seg.shape[1] * sc)), max(2, int(seg.shape[0] * sc))), interpolation=cv2.INTER_AREA)
    if seg.shape[0] > n + 20: o = (seg.shape[0] - int(n)) // 2; seg = seg[o:o + int(n)]
    sa = seg[..., 3] > 40; cl = float(np.nanmean(row_cx(sa[:8]))); out = join(im, seg, max(12, int(H * .03)), ct, cl)
    print("  pole %s: shaft of %s (score %.2f, scale %.2f, +%d px)" % (k, dk, score, sc, seg.shape[0])); return out
_GD = None
def grip_donors():
    """real grips with their pommel (from the guard down), cut from complete swords"""
    global _GD
    if _GD is not None: return _GD
    _GD = []
    for f in sorted(glob.glob(os.path.join(SRC, "swords", "*.png"))):
        k = os.path.basename(f)[:-4]
        if k in GRAFT or k in EXT: continue
        im = cv2.imread(f, cv2.IMREAD_UNCHANGED)
        if im is None or im.ndim < 3 or im.shape[2] < 4: continue
        a = im[..., 3] > 40
        if not a.any(): continue
        ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H = im.shape[0]
        if H < 160: continue
        wd = box(a.sum(1).astype(float)); g = int(H * .5) + int(np.argmax(wd[int(H * .5):int(H * .97)]))                 # the guard: widest row in the lower half
        gripw = float(np.median(wd[int(H * .8):int(H * .97)])); r0 = g + 2
        while r0 < H - 40 and (wd[r0:r0 + 6] > gripw * 1.25).any(): r0 += 1                                          # walk down until the guard (and its quillons) are really over
        seg = im[r0:]; sa = seg[..., 3] > 40
        if seg.shape[0] < 40 or seg.shape[0] > H * .35: continue
        sw = box(sa.sum(1).astype(float)); n = len(sw); grip = float(np.median(sw[int(n * .15):int(n * .7)]))
        if grip < 6 or sw[int(n * .75):].max() < grip * 1.2 or sw[int(n * .75):].max() > grip * 2.6: continue           # must end in a real pommel, and no basket
        if (sw[int(n * .1):int(n * .8)] > grip * 1.6).any(): continue
        cxs = row_cx(sa); axis = float(np.nanmedian(cxs[int(n * .15):int(n * .7)]))
        if np.nanmax(np.abs(cxs[int(n * .15):] - axis)) > grip * 0.22: continue                                      # a hooked or bent pommel (sabre, pistol grip) does not belong on a mace
        runs = (np.diff(sa.astype(np.int8), axis=1) == 1).sum(1) + sa[:, 0]
        if (runs > 1).mean() > .02: continue
        _GD.append((k, seg, grip, alpha_mean(seg, 0, n)))
    return _GD
def cut_handle_end(im):
    """True when the handle end (bottom of the stored piece) is a flat cut: the last rows are as wide as the shaft above and nothing swells into a pommel"""
    a = im[..., 3] > 40; H = a.shape[0]; wd = a.sum(1).astype(float); body = wd[int(H * .72):int(H * .96)]
    if len(body) < 5 or body.max() < 6: return False
    return float(np.mean(wd[H - 3:])) > 0.8 * float(np.median(body)) and wd[int(H * .8):].max() < 1.35 * float(np.median(body))
def donor_grip_extend(im, k):
    """the handle of a mace, axe or knife is cut flat by the photo: a real grip with its pommel, cut from a complete sword, is joined on (handle end = bottom)"""
    a = im[..., 3] > 40; ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H = a.shape[0]
    m = max(8, int(H * .12)); wt = float(np.median(a.sum(1)[H - m:])); ct = float(np.nanmean(row_cx(a[H - m:]))); col = alpha_mean(im, H - m, H); best = None
    for dk, seg, grip, dcol in grip_donors():
        sc = wt / grip
        if not .5 < sc < 2.4: continue
        score = np.linalg.norm(dcol - col) / 90.0 + abs(np.log(sc)) * 1.0
        if best is None or score < best[0]: best = (score, dk, seg, sc)
    if best is None: return im, False
    if best[0] > 1.5: print("  handle %s: no donor grip matches (best %.2f)" % (k, best[0])); return im, False
    score, dk, seg, sc = best; seg = cv2.resize(seg, (max(2, int(seg.shape[1] * sc)), max(2, int(seg.shape[0] * sc))), interpolation=cv2.INTER_AREA)
    sa = seg[..., 3] > 40; cl = float(np.nanmean(row_cx(sa[:8]))); out = join(im, seg, max(8, int(H * .03)), ct, cl)
    print("  handle %s: grip and pommel of %s (score %.2f, scale %.2f)" % (k, dk, score, sc)); return out, True
def has_pommel(im):
    """the handle end (bottom) already swells into a knob or carries a guard"""
    a = im[..., 3] > 40; H = a.shape[0]; wd = box(a.sum(1).astype(float), 3); body = float(np.median(wd[int(H * .6):int(H * .9)]))
    if H <= 20: return True
    mx = float(wd[int(H * .88):H - 1].max()); return mx > 1.25 * max(body, 3) and float(np.mean(wd[H - 4:H - 1])) < 0.8 * mx            # swells and then rounds off: a real knob; a wide flat end is only the cut
def recolor_to(pom, ref):
    """move the colours of the knob (Lab mean and spread) onto those of the shaft it is joined to, keeping its own shading"""
    pa = pom[..., 3] > 40; ra = ref[..., 3] > 40
    if pa.sum() < 20 or ra.sum() < 20: return pom
    lp = cv2.cvtColor(pom[..., :3], cv2.COLOR_BGR2LAB).astype(np.float32); lr = cv2.cvtColor(ref[..., :3], cv2.COLOR_BGR2LAB).astype(np.float32)
    for c in range(3):
        mp, sp = float(lp[..., c][pa].mean()), float(lp[..., c][pa].std()) + 1e-3; mr, sr = float(lr[..., c][ra].mean()), float(lr[..., c][ra].std()) + 1e-3
        g = float(np.clip(sr / sp, .6, 1.6)) if c == 0 else float(np.clip(sr / sp, .3, 2.0))
        lp[..., c] = (lp[..., c] - mp) * g + mr
    out = pom.copy(); out[..., :3] = cv2.cvtColor(np.clip(lp, 0, 255).astype(np.uint8), cv2.COLOR_LAB2BGR); return out
def donor_pommel_add(im, k):
    """a mace or pole ends flat: only a real pommel (round knob), cut from the end of a complete sword's grip, is put on the end of the shaft (handle end = bottom)"""
    a = im[..., 3] > 40; ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H = a.shape[0]
    m = max(8, int(H * .06)); wt = float(np.median(a.sum(1)[H - m:])); ct = float(np.nanmean(row_cx(a[H - m:]))); col = alpha_mean(im, H - m, H); best = None
    for dk, seg, grip, dcol in grip_donors():
        n = seg.shape[0]; sw = box((seg[..., 3] > 40).sum(1).astype(float)); tail = int(n * .55)
        big = np.nonzero(sw[tail:] > grip * 1.15)[0]
        if len(big) == 0: continue
        ps = max(0, tail + int(big[0]) - max(3, int(grip * .5))); pom = seg[ps:]
        pw = float(sw[tail:].max()); sc = wt / grip
        if not .35 < sc < 2.6 or pom.shape[0] * sc < 6 or pw / grip > 2.4: continue
        score = np.linalg.norm(dcol - col) / 90.0 + abs(np.log(sc)) * .8 + abs(pw / grip - 1.6) * .6
        if best is None or score < best[0]: best = (score, dk, pom, sc)
    if best is None: print("  pommel %s: no donor knob fits (shaft width %.0f)" % (k, wt)); return im, False
    score, dk, pom, sc = best; pom = cv2.resize(pom, (max(2, int(pom.shape[1] * sc)), max(2, int(pom.shape[0] * sc))), interpolation=cv2.INTER_AREA)
    pom = recolor_to(pom, im[int(H * .65):]); pa = pom[..., 3] > 40; cl = float(np.nanmean(row_cx(pa[:6]))); out = join(im, pom, max(4, int(pom.shape[0] * .12)), ct, cl)
    print("  pommel %s: knob of %s (score %.2f, scale %.2f)" % (k, dk, score, sc)); return out, True
def handle_fraction(im):
    """share of the picture that is handle: from the first row (head end = top) where the shaft really begins, i.e. the next stretch is no wider than the shaft"""
    a = im[..., 3] > 40; H = a.shape[0]; wd = box(a.sum(1).astype(float), 5); sw = max(3.0, float(np.median(wd[int(H * .7):]))); win = max(6, int(H * .06))
    for r in range(0, int(H * .7)):
        if (wd[r:r + win] <= 1.4 * sw).all(): return 1.0 - r / H
    return 0.3
POMMEL_KINDS = {"mace": .62, "long_mace": .70, "long_hammer": .86, "long_pick": .86, "polearm": .88, "hammer": .70, "pick": .66}      # kind: how much of the picture should be handle
KNIFE_POMMEL = set()
EXTPOLE = set("KA055 KA056 KA057 KA110 KA111 KA122 KA125 KA126 KA127 KA092 KB035 KB036 KB037 KB038".split())
if os.environ.get("GRAFT_TOOL"):                                                                                                                  # GRAFT_TOOL=out.html: write the hand-placement page and stop
    import base64
    def b64(a): return "data:image/png;base64," + base64.b64encode(cv2.imencode(".png", a)[1].tobytes()).decode()
    data = {}
    for k, (tang, dn) in GRAFT.items():
        im = cv2.imread(os.path.join(WA, "colour", k + ".png"), cv2.IMREAD_UNCHANGED); blade, hilt, x0, y0 = graft_parts(im, tang, os.path.join(WA, "colour", dn + ".png"))
        H = blade.shape[0]; f = 300.0 / H; rs = lambda a: cv2.resize(a, (max(2, int(a.shape[1] * f)), max(2, int(a.shape[0] * f))), interpolation=cv2.INTER_AREA)
        m = MANUAL.get(k, {}); data[k] = {"blade": b64(rs(blade)), "hilt": b64(rs(hilt)), "x": m.get("x", x0 / H), "y": m.get("y", y0 / H), "s": m.get("s", 1), "fh": bool(m.get("fh")), "fb": bool(m.get("fb"))}
    html = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "graft_tool.html")).read().replace("__DATA__", json.dumps(data))
    open(os.environ["GRAFT_TOOL"], "w").write(html); print("tool written", os.environ["GRAFT_TOOL"], len(html) // 1024, "KB"); sys.exit(0)
def sil(a):
    ys, xs = np.nonzero(a); a = a[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    s = 192.0 / a.shape[0]; a = cv2.resize(a.astype(np.uint8) * 255, (max(1, int(a.shape[1] * s)), 192)) > 127
    c = int(np.mean(np.nonzero(a.any(0))[0])); canvas = np.zeros((192, 160), bool); x0 = 80 - c; lo, hi = max(0, x0), min(160, x0 + a.shape[1]); canvas[:, lo:hi] = a[:, lo - x0:hi - x0]; return canvas
def iou(a, b): return (a & b).sum() / max(1, (a | b).sum())
pieces = []
for w, tag in ((WA, "A"), (WB, "B")):
    up = json.load(open(os.path.join(w, "upright.json"))); src = json.load(open(os.path.join(w, "cut_src.json")))
    for k, v in sorted(up.items()):
        if k in DROP or (k not in G and k not in FORCE): continue
        p = os.path.join(w, "colour", k + ".png")
        if not os.path.exists(p): p = os.path.join(w, "upright", k + ".png")
        hp_ = os.path.join(SRC, "_work", "hires", k + ".png")
        if os.path.exists(hp_): p = hp_                                                                       # re-cut from the full-size photo (hires_recut.py)
        if v["junk"] and k not in FORCE and k not in ALLOW: continue
        pieces.append((k, p, v, src.get(k, {})))
swords, extras, seen, review, dup = {}, [], [], [], []
UP = []; NOGRIP = []
for k, p, v, src in sorted(pieces, key=lambda t: -t[2]["len_px"] * t[2]["width_px"]):
    im = cv2.imread(p, cv2.IMREAD_UNCHANGED)
    if k in FLIP: im = np.rot90(im, 2).copy()
    a = im[..., 3] > 40
    if not a.any(): continue
    s_ = sil(a)
    if any(max(iou(s_, t), iou(s_[:, ::-1], t)) > 0.94 for t in seen): dup.append(k); continue
    seen.append(s_)
    kind = next((c for c, ids in KIND.items() if k in ids.split()), None)
    if k in EXT and im.shape[0] > 420: q = 420.0 / im.shape[0]; im = cv2.resize(im, None, fx=q, fy=q, interpolation=cv2.INTER_AREA)        # a re-cut from the full photo is much bigger than the donors
    if k in EXT: im, grown = donor_blade_extend(im, k); a = im[..., 3] > 40
    if k in GRAFT: im = graft_hilt(im, GRAFT[k][0], os.path.join(WA, "colour", GRAFT[k][1] + ".png"), k); a = im[..., 3] > 40
    if kind is None:
        if not v["has_hilt"] and k not in FORCE_SWORD: review.append(k); continue
        swords[k] = {**v, "photo": src.get("file", ""), "plate": src.get("plate", "")}; v["len_px"] = im.shape[0]; cv2.imwrite(os.path.join(SRC, "swords", k + ".png"), im); continue
    name, fam, hands, L, dmin, dmax, spd, gA, gB, head = KINDS[kind]
    ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H, W = a.shape
    if head:                                           # the wider end strikes: make it the top here (the sprite is turned over below)
        wd = a.sum(1); n = max(2, int(H * .3))
        if wd[H - n:].max() > wd[:n].max() * 1.05: im = im[::-1].copy()
    if kind in ("axe", "dagger", "machete") and cut_handle_end(im):
        im, ok = donor_grip_extend(im, k)
        if not ok: NOGRIP.append(k); continue                                                                  # a cut handle and no real grip that fits: the piece is dropped
    if k in EXTMACE: im = donor_pole_extend(im, k, im.shape[0] * 0.9)
    elif k in EXTPOLE and im.shape[0] / max(1, im.shape[1]) < 25: im = donor_pole_extend(im, k, im.shape[0] * 0.5)
    if kind in POMMEL_KINDS:                                                                                  # maces and polearms: a proper long handle if short, then a real pommel on the end
        a = im[..., 3] > 40; ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; H0 = im.shape[0]; hf = handle_fraction(im)
        if hf < POMMEL_KINDS[kind] and k not in EXTMACE and kind != "polearm":
            n = min(0.8 * H0, (POMMEL_KINDS[kind] * H0 - hf * H0) / (1 - POMMEL_KINDS[kind])); im = donor_pole_extend(im, k, n); L *= im.shape[0] / H0; L = round(min(L, 1.5 if kind in ("mace", "hammer", "pick") else 2.4), 2)
            print("  short handle %s: +%d px, now %.2f m" % (k, int(n), L))
        if not has_pommel(im): im, _ok = donor_pommel_add(im, k)
    if k in KNIFE_POMMEL:                                                                                      # knives whose handle is cut flat at the top: a real knob from a complete grip
        a = im[..., 3] > 40; ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; H0 = im.shape[0]; im, _ok = donor_pommel_add(im, k); L = round(L * im.shape[0] / H0, 2)
    im = np.rot90(im, 2).copy(); a = im[..., 3] > 40; H, W = a.shape          # hilt (or butt) up, striking end down, like every weapon in the atlas
    ppm = H / L; pxm = 130 if (ppm < 1.3 * 130 or L > 0.9) else int(min(260, ppm)); hp = int(round(L * pxm)); s = hp / H; w_ = max(4, int(round(W * s))); sp = cv2.resize(im, (w_, hp), interpolation=cv2.INTER_AREA)
    top = sp[:max(3, int(hp * .12)), :, 3] > 40; cx = float(np.mean(np.nonzero(top)[1])) if top.any() else w_ / 2
    if s > 1.02: UP.append((k, round(s, 2)))
    eid = "cc_" + k.lower(); cv2.imwrite(os.path.join(EX, eid + ".png"), sp, [cv2.IMWRITE_PNG_COMPRESSION, 9])
    extras.append(dict(id=eid, name="%s (%s)" % (name, k), family=fam, hands=hands, lenM=L, gripA=gA, gripB=gB, dmin=dmin, dmax=dmax, speed=spd, cx=round(cx, 1), risky=False, w=w_, h=hp, kind=kind, pxm=pxm))
meta = json.load(open(os.path.join(SRC, "swords.json")))
meta["swords"] = {k: v for k, v in meta["swords"].items() if not k.startswith(("KA", "KB"))}; meta["swords"].update(swords)
json.dump(meta, open(os.path.join(SRC, "swords.json"), "w"), indent=1)
json.dump(extras, open(os.path.join(EX, "extra_cc0.json"), "w"), indent=1)
json.dump({"review": review, "dup": dup, "upscaled": UP, "dropped_cut_handle": NOGRIP}, open("/tmp/cc0/import_report.json", "w"))
print(len(swords), "swords,", len(extras), "other weapons;", len(review), "without hilt (review),", len(dup), "duplicates")
