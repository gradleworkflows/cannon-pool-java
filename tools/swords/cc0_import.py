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
  "dagger":  ("Dagger",             "dagger",  1, 0.40, 7, 13, 1.50, 0.18, None, False),
  "katar":   ("Katar",              "dagger",  1, 0.42, 9, 15, 1.40, 0.22, None, False),
  "machete": ("Machete",            "sabre",   1, 0.62, 12, 20, 1.15, 0.22, None, False),
}
KIND = {
 "mace": "KA130 KA156 KA157 KA158 KA159 KA160 KA161 KA164 KA188 KA201 KA202 KA203 KA209 KA257 KB017 KB022 KB074 KB075",
 "pick": "KA124 KA228 KA229 KA070",
 "hammer": "KA255",
 "axe": "KB008",
 "polearm": "KA026 KA055 KA056 KA057 KA110 KA111 KA122 KA125 KA126 KA127 KA129 KA092 KB035 KB036 KB037 KB038",
 "dagger": "KA046 KA047 KA048 KA049 KA050 KA051 KA066 KA133 KA136 KA137 KA138 KA139 KA168 KA169 KA172 KA184 KA186 KA193 KA194 KA220 KA221 KA222 KA238 KA239 KA240 KA241 KA242 KB046 KB047 KB077 KB084 KB085 KB086 KB087 KB095 KB098 KB099",
 "katar": "KA025 KA263 KB021 KB127",
 "machete": "KA262",
}
DROP = set("""KA204 KB102 KB103 KA037 KA036 KA039 KA042 KA043 KA044 KA045 KA052 KA058 KA060 KA063 KA114 KA115 KA131 KA132 KA140 KA143 KA145 KA146 KA147 KA148 KA149 KA150 KA154 KA166 KA170 KA171 KA174 KA175 KA176 KA177
KA183 KA185 KA187 KA189 KA190 KA191 KA192 KA195 KA196 KA197 KA198 KA199 KA200 KA205 KA206 KA208 KA211 KA212 KA213 KA214 KA217 KA218 KA226 KA230 KA231 KA232 KA233 KA246 KA247 KA248 KA249 KA250 KA251 KA252 KA253 KA256
KA259 KA260 KA264 KA270 KA271 KA272 KA273 KA274 KA276 KA277 KA278 KA279 KB018 KB019 KB020 KB024 KB025 KB026 KB027 KB028 KB039 KB040 KB042 KB043 KB044 KB045 KB050 KB052 KB057 KB058 KB059 KB076 KB078 KB080 KB081 KB082
KB091 KB092 KB094 KB097 KB107 KB108 KB109 KB111 KB112 KB113 KB115 KB116 KB117 KB118 KB119 KB125 KB126 KB128 KB137 KB138 KB139""".split())
G = {t[1] for t in json.load(open("/tmp/cc0/groups.json"))["G"]}
GRAFT_IDS = "KA030 KA031 KA225 KA227 KA006".split()
ALLOW = set(GRAFT_IDS) | set("KA038 KA040 KA041 KA053 KA059 KA094 KA095 KA096 KA101 KA118 KB049 KB051 KB068 KB069".split())       # a little under the size limit of normalize.py, but real swords
FORCE_SWORD = {"KA258", "KA030", "KA031", "KA225", "KA227", "KA006"}                                                                         # gauntlet sword (pata): its hilt is a cup, which the width test does not see
FLIP = set("KB046 KA242".split())                                                                 # normalize.py stood these upside down
FORCE = set(GRAFT_IDS) | set(sum([v.split() for v in KIND.values()], []))
os.makedirs(os.path.join(SRC, "swords"), exist_ok=True); os.makedirs(EX, exist_ok=True)
EXT = set("KA258 KB104 KB105 KB106 KB110 KB114 KA220 KA221 KA222 KB095 KB093 KB083".split())     # gauntlet / fist swords (pata): the photo cut the blade off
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
GRAFT = {"KA030": "top", "KA031": "bottom", "KA225": "top", "KA227": "bottom", "KA006": "bottom"}      # bare Japanese blades: which end holds the tang
def graft_hilt(im, tang):
    """Japanese blade without handle: cut the tang off, add habaki, tsuba and a wrapped tsuka (drawn, 4x supersampled).  Blade stands tip up, so the hilt goes below."""
    if tang == "top": im = np.rot90(im, 2).copy()
    a = im[..., 3] > 40; ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; H, W = im.shape[:2]
    im = im[:int(H * .94)]; H = im.shape[0]; a = im[..., 3] > 40
    rows = np.nonzero(a[-6:].any(1))[0]; cols = np.nonzero(a[H - 8:].any(0))[0]; cx = (cols.min() + cols.max()) / 2.0; bw = float(np.median(a[int(H * .5):int(H * .9)].sum(1))); bw = max(bw, 6.0)
    SS = 4; pad = int(bw * 4); CW = W + 2 * pad; hl = int(bw * 8.5); ch = int(bw * 3) + hl
    can = np.zeros((ch * SS, CW * SS, 4), np.uint8); X = int((cx + pad) * SS); S = SS
    def rect(x0, y0, x1, y1, col): cv2.rectangle(can, (int(x0 * S), int(y0 * S)), (int(x1 * S), int(y1 * S)), (*col, 255), -1)
    y = 0.0
    rect(X / S - bw * .62, y, X / S + bw * .62, y + bw * 1.1, (60, 140, 190)); y += bw * 1.1                       # habaki (gilt copper), BGR
    rect(X / S - bw * 1.55, y, X / S + bw * 1.55, y + bw * .42, (46, 44, 44)); rect(X / S - bw * 1.55, y + bw * .38, X / S + bw * 1.55, y + bw * .46, (70, 120, 160)); y += bw * .46     # tsuba
    t0 = y; tw = bw * 0.62
    cv2.ellipse(can, (X, int((t0 + hl * .5 / S * S) * S)), (int(tw * S), int(hl * .5 * S)), 0, 0, 360, (190, 205, 215, 255), -1)       # ray skin under the wrap
    rect(X / S - tw, t0 + bw * .2, X / S + tw, t0 + hl - bw * .6, (190, 205, 215))
    step = bw * .95; n = int((hl - bw * 1.0) / step)
    for i in range(n):                                                                                       # ito: dark braid, crossing diamonds
        y0 = t0 + bw * .3 + i * step
        cv2.line(can, (int((X / S - tw) * S), int(y0 * S)), (int((X / S + tw) * S), int((y0 + step) * S)), (38, 30, 30, 255), int(bw * .34 * S))
        cv2.line(can, (int((X / S + tw) * S), int(y0 * S)), (int((X / S - tw) * S), int((y0 + step) * S)), (38, 30, 30, 255), int(bw * .34 * S))
    rect(X / S - tw * .98, t0 + hl - bw * .8, X / S + tw * .98, t0 + hl - bw * .3, (60, 140, 190))                       # kashira
    cv2.circle(can, (X, int((t0 + bw * 3.2) * S)), int(bw * .28 * S), (70, 150, 200, 255), -1)                         # menuki
    can = cv2.resize(can, (CW, ch), interpolation=cv2.INTER_AREA)
    out = np.zeros((H + ch, CW, 4), np.uint8); out[:H, pad:pad + W] = im
    ov = can[..., 3:] / 255.0; reg = out[H - int(bw * .2):H - int(bw * .2) + ch]; n_ = reg.shape[0]; reg[...] = (can[:n_] * ov[:n_] + reg * (1 - ov[:n_])).astype(np.uint8); reg[..., 3] = np.maximum(reg[..., 3], can[:n_, :, 3])
    return out
def extend_bottom(im, grow=0.5):
    """pole of a polearm cut off at the butt (bottom here): repeat the pole's own texture"""
    a = im[..., 3] > 40; ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H, W = a.shape
    r1 = H - 3; cols = np.nonzero(a[r1])[0]
    if len(cols) == 0: return im
    c0, c1 = cols.min(), cols.max() + 1; th = max(8, int(H * .12)); tex = im[H - 3 - th:H - 3, c0:c1]; n = int(H * grow); new = np.zeros((n, W, 4), np.uint8)
    for i in range(n):
        k = i % (2 * th); k = k if k < th else 2 * th - 1 - k; new[i, c0:c1] = tex[th - 1 - k]
    return np.vstack([im, new])
EXTPOLE = set("KA055 KA056 KA057 KA110 KA111 KA122 KA125 KA126 KA127 KA129 KA092 KB035 KB036 KB037 KB038".split())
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
        if v["junk"] and k not in FORCE and k not in ALLOW: continue
        pieces.append((k, p, v, src.get(k, {})))
swords, extras, seen, review, dup = {}, [], [], [], []
for k, p, v, src in sorted(pieces, key=lambda t: -t[2]["len_px"] * t[2]["width_px"]):
    im = cv2.imread(p, cv2.IMREAD_UNCHANGED)
    if k in FLIP: im = np.rot90(im, 2).copy()
    a = im[..., 3] > 40
    if not a.any(): continue
    s_ = sil(a)
    if any(max(iou(s_, t), iou(s_[:, ::-1], t)) > 0.94 for t in seen): dup.append(k); continue
    seen.append(s_)
    kind = next((c for c, ids in KIND.items() if k in ids.split()), None)
    if k in EXT: im, grown = extend_cut_top(im); a = im[..., 3] > 40
    if k in GRAFT: im = graft_hilt(im, GRAFT[k]); a = im[..., 3] > 40
    if kind is None:
        if not v["has_hilt"] and k not in FORCE_SWORD: review.append(k); continue
        swords[k] = {**v, "photo": src.get("file", ""), "plate": src.get("plate", "")}; v["len_px"] = im.shape[0]; cv2.imwrite(os.path.join(SRC, "swords", k + ".png"), im); continue
    name, fam, hands, L, dmin, dmax, spd, gA, gB, head = KINDS[kind]
    ys, xs = np.nonzero(a); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]; a = im[..., 3] > 40; H, W = a.shape
    if head:                                           # the wider end strikes: make it the top here (the sprite is turned over below)
        wd = a.sum(1); n = max(2, int(H * .3))
        if wd[H - n:].max() > wd[:n].max() * 1.05: im = im[::-1].copy()
    if k in EXTPOLE: im = extend_bottom(im, 0.5 if im.shape[0] / max(1, im.shape[1]) < 25 else 0.0)
    im = np.rot90(im, 2).copy(); a = im[..., 3] > 40; H, W = a.shape          # hilt (or butt) up, striking end down, like every weapon in the atlas
    hp = int(round(L * PXM)); s = hp / H; w_ = max(4, int(round(W * s))); sp = cv2.resize(im, (w_, hp), interpolation=cv2.INTER_AREA)
    top = sp[:max(3, int(hp * .12)), :, 3] > 40; cx = float(np.mean(np.nonzero(top)[1])) if top.any() else w_ / 2
    eid = "cc_" + k.lower(); cv2.imwrite(os.path.join(EX, eid + ".png"), sp, [cv2.IMWRITE_PNG_COMPRESSION, 9])
    extras.append(dict(id=eid, name="%s (%s)" % (name, k), family=fam, hands=hands, lenM=L, gripA=gA, gripB=gB, dmin=dmin, dmax=dmax, speed=spd, cx=round(cx, 1), risky=False, w=w_, h=hp, kind=kind))
meta = json.load(open(os.path.join(SRC, "swords.json")))
meta["swords"] = {k: v for k, v in meta["swords"].items() if not k.startswith(("KA", "KB"))}; meta["swords"].update(swords)
json.dump(meta, open(os.path.join(SRC, "swords.json"), "w"), indent=1)
json.dump(extras, open(os.path.join(EX, "extra_cc0.json"), "w"), indent=1)
json.dump({"review": review, "dup": dup}, open("/tmp/cc0/import_report.json", "w"))
print(len(swords), "swords,", len(extras), "other weapons;", len(review), "without hilt (review),", len(dup), "duplicates")
