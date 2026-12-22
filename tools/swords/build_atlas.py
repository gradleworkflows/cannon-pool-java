"""Step 8. Put the coloured swords into the game: classify each one by its shape, give it guessed (class) stats, pack it into the weapon atlas at 130 px/m
and append it to res/art/weapons.json.   python3 build_atlas.py [repo_root]
Idempotent: every item whose id starts with "sw_" is dropped first and the atlas is cut back to its original height (ORIG_AH)."""
import re, sys, os, json, math, string
import numpy as np, cv2
R = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
SRC = os.path.join(R, "assets_src", "swords"); WJ = os.path.join(R, "res", "art", "weapons.json"); AT = os.path.join(R, "res", "art", "WEAPON_atlas.png")
def hires(H, L):
    """atlas pixels per metre for a picture whose source is H pixels tall and L metres long: 130, or up to 260 when the source really has that detail (small weapons)"""
    ppm = H / L
    return 130 if (ppm < 1.3 * 130 or L > 0.9) else int(min(260, ppm))
HIRES_SWORDS = {"KB046": 260}                                  # swords whose photo was re-cut at full size (hires_recut.py) and that deserve the finer atlas picture
PXM = 130; ORIG_AH = 277; PAD = 2
# class: (name, family, hands, length m, dmin, dmax, speed)   -- all guesses, tuned by class; one price formula (Shop) turns them into prices
CLASSES = {
  "rapier":    ("Rapier",              "rapier", 1, 1.12, 12, 20, 1.10),
  "sidesword": ("Sidesword",           "rapier", 1, 1.04, 14, 22, 1.05),
  "small":     ("Smallsword",          "rapier", 1, 0.92, 9, 16, 1.25),
  "basket":    ("Basket-hilt broadsword", "sabre", 1, 0.98, 17, 25, 0.95),
  "arming":    ("Arming sword",        "sabre", 1, 0.85, 15, 23, 1.00),
  "hanger":    ("Hanger or cutlass",              "sabre", 1, 0.72, 13, 21, 1.10),
  "cavalry":   ("Cavalry sabre",       "sabre", 1, 1.00, 16, 25, 1.00),
  "scimitar":  ("Curved sabre",        "sabre", 1, 0.90, 15, 24, 1.10),
  "long":      ("Longsword",           "twohand", 2, 1.25, 20, 32, 0.90),
  "great":     ("Great sword",         "twohand", 2, 1.55, 27, 42, 0.68),
  "katana":    ("Katana",              "sabre", 1, 0.95, 18, 28, 1.15),
  "dagger":    ("Dagger",              "dagger", 1, 0.40, 7, 13, 1.50),
  "falchion":  ("Messer or falchion",  "sabre", 1, 0.85, 17, 26, 0.95),
  "estoc":     ("Estoc",               "twohand", 2, 1.20, 17, 27, 0.95),
  "flamberge": ("Flamberge",           "twohand", 2, 1.50, 26, 38, 0.75),
  "hunting":   ("Hunting sword",       "sabre", 1, 0.70, 13, 20, 1.15),
  "yataghan":  ("Yataghan",            "sabre", 1, 0.70, 14, 22, 1.15),
}
# per-sword corrections made by looking at each picture (id -> class); the shape metrics alone get many wrong
OVR = json.load(open(os.path.join(SRC, "overrides.json")))
def metrics(im):
    A = im[..., 3] > 40; H, W = A.shape
    wid = A.sum(1).astype(float); k5 = np.convolve(wid, np.ones(5) / 5, "same"); g = int(np.argmax(k5[int(H * .5):])) + int(H * .5)
    lo, hi = int(H * .12), int(H * .55); seg = wid[lo:hi][wid[lo:hi] > 0]; body = float(np.median(seg)) if len(seg) else 1.0
    cen = np.array([np.mean(np.nonzero(A[r])[0]) if A[r].any() else np.nan for r in range(H)])
    ys = np.arange(H); ok = ~np.isnan(cen) & (ys < g - 3)
    t0 = np.nanmean(cen[:max(2, int(H * .04))]); h0 = np.nanmean(cen[g:]) if g < H else cen[g]
    line = t0 + (h0 - t0) * (ys - 0) / max(1, g)
    dev = (cen - line)[ok]; sag = float(np.max(np.abs(dev)) / H) if ok.sum() else 0.0
    side = float(dev[np.argmax(np.abs(dev))]) if ok.sum() else 0.0
    return dict(H=H, W=W, body=body / H, hf=(H - g) / H, R=float(k5[g] / body), sag=sag, span=W / H, g=g)
def classify(m):
    b, hf, Rr, sag = m["body"], m["hf"], m["R"], m["sag"]
    if sag >= 0.06: return "scimitar"
    if sag >= 0.03: return "cavalry" if Rr >= 2.6 else "hanger" if b > 0.045 else "scimitar"
    if hf >= 0.27 and b >= 0.045: return "great"
    if hf >= 0.21 and Rr < 6: return "long"
    if b < 0.034:
        return "rapier" if Rr >= 3.8 else "small"
    if Rr >= 5.0 and b >= 0.04: return "basket"
    if b >= 0.05 and sag >= 0.015: return "hanger"
    if Rr >= 3.8: return "sidesword"
    return "arming"
def hilt_tag(m, cl=None):
    Rr = m["R"]
    if cl == "katana": return "tsuba and wrapped grip"
    if cl == "dagger": return "dagger"
    return "swept hilt" if Rr >= 7 else "basket hilt" if Rr >= 5 else "knuckle-bow hilt" if Rr >= 3.6 else "cross hilt"
meta = json.load(open(os.path.join(SRC, "swords.json")))["swords"]
items, sprites = [], []; UPS = []
for k in sorted(meta):
    im = cv2.imread(os.path.join(SRC, "swords", k + ".png"), cv2.IMREAD_UNCHANGED); m = metrics(im); cl = OVR.get(k) or classify(m); name, fam, hands, L, dmin, dmax, spd = CLASSES[cl]
    im = np.rot90(im, 2).copy()                                           # the game draws hilt up, tip down
    A = im[..., 3] > 40; H, W = A.shape
    tip = np.mean(np.nonzero(A[int(H * .94):].any(0))[0]) if A[int(H * .94):].any() else W / 2; hx = np.mean(np.nonzero(A[:int(H * .12)].any(0))[0]) if A[:int(H * .12)].any() else W / 2
    if tip < hx - 0.01 * W and m["sag"] > 0.02: im = im[:, ::-1].copy(); A = im[..., 3] > 40       # curved blades bend to the right, like the ones already in the atlas
    pxm = hires(H, L) if k not in HIRES_SWORDS else min(HIRES_SWORDS[k], int(H / L)); hp = int(round(L * pxm)); s = hp / H; sw_ = max(4, int(round(W * s)))
    if s > 1.02: UPS.append((k, round(s, 2)))
    sp = cv2.resize(im, (sw_, hp), interpolation=cv2.INTER_AREA)
    Gr = np.nonzero(sp[:int(hp * m["hf"]) + 1, :, 3] > 40)[1]; cx = float(np.mean(np.nonzero(sp[:max(2, int(hp * m["hf"])), :, 3] > 40)[1])) if Gr.size else sw_ / 2
    hf = m["hf"]; gA = round(0.45 * hf, 3) if hands == 2 else round(0.5 * hf, 3); gB = round(0.95 * hf, 3) if hands == 2 else None
    dm = (m["body"] - 0.04) * 80                                           # a broader blade cuts a little deeper
    d = dict(id="sw_" + k.lower(), name="%s, %s (%s)" % (name, hilt_tag(m, cl), k), family=fam, hands=hands, lenM=L, tipUp=False, gripA=gA, gripB=gB, dmin=round(dmin + dm), dmax=round(dmax + dm),
             speed=spd, cx=round(cx, 1), cls=cl)
    if pxm != PXM: d["pxm"] = pxm
    items.append(d); sprites.append(sp)
print("pictures stretched larger than their source (pixel risk):", UPS)
if any(v > 1.15 for _, v in UPS): sys.exit("RULE BROKEN: a weapon picture is blown up past its source (it would look like pixel art): %s" % UPS)
# the weapons made by extra_weapons.py (katana family, pike, hammer, mace, flails): already at 130 px/m
EXD = os.path.join(SRC, "extra"); extra_ids = set()
for EXF in sorted(f for f in os.listdir(EXD) if f.startswith("extra") and f.endswith(".json")):
    for e in json.load(open(os.path.join(EXD, EXF))):
        if e["id"] in json.load(open(os.path.join(SRC, "aliases.json")))["remove"]: continue
        extra_ids.add(e["id"]); sp = cv2.imread(os.path.join(EXD, e["id"] + ".png"), cv2.IMREAD_UNCHANGED)
        d = dict(id=e["id"], name=e["name"], family=e["family"], hands=e["hands"], lenM=e["lenM"], tipUp=False, gripA=e["gripA"], gripB=e["gripB"], dmin=e["dmin"], dmax=e["dmax"], speed=e["speed"], cx=e["cx"], cls="extra")
        if e.get("pxm", PXM) != PXM: d["pxm"] = e["pxm"]
        if e.get("risky"): d["risky"] = True
        if e.get("chainLen"): d["chainLen"] = e["chainLen"]; d["ballR"] = e["ballR"]
        if e.get("ballItem"): d["ballItem"] = e["ballItem"]; d["ballK"] = e.get("ballK", 1.0)
        if e.get("linkItem"): d["linkItem"] = e["linkItem"]
        if e.get("ballUp"): d["ballUp"] = True
        if e.get("chain2"): d["chain2"] = True
        if e.get("chains"): d["chains"] = e["chains"]
        if e.get("chainMass"): d["chainMass"] = e["chainMass"]
        items.append(d); sprites.append(sp)
# shelf-pack under the existing atlas
order = sorted(range(len(items)), key=lambda i: -sprites[i].shape[0]); x = y = PAD; rowh = 0; y = ORIG_AH + PAD; place = {}
for i in order:
    h, w = sprites[i].shape[:2]
    if x + w + PAD > 1024: x = PAD; y += rowh + PAD; rowh = 0
    place[i] = (x, y); x += w + PAD; rowh = max(rowh, h)
AH = y + rowh + PAD
atlas = cv2.imread(AT, cv2.IMREAD_UNCHANGED)[:ORIG_AH]
new = np.zeros((AH, 1024, 4), np.uint8); new[:ORIG_AH, :atlas.shape[1]] = atlas
for i, (px, py) in place.items():
    h, w = sprites[i].shape[:2]; new[py:py + h, px:px + w] = sprites[i]; items[i].update(x=px, y=py, w=w, h=h)
cv2.imwrite(AT, new, [cv2.IMWRITE_PNG_COMPRESSION, 9])
j = json.load(open(WJ)); j["items"] = [t for t in j["items"] if not t["id"].startswith(("sw_", "cc_")) and t["id"] not in extra_ids]; j["ah"] = AH
cat = {}
for d in items:
    c = d.pop("cls"); cat[d["id"]] = c; j["items"].append(d)
AL = json.load(open(os.path.join(SRC, "aliases.json")))                                   # old drawn or blurry weapons: keep id, name and stats, show a real photographed weapon instead
by = {t["id"]: t for t in j["items"]}
for old, new in AL["alias"].items():
    o, n = by[old], by[new]
    for f in ("x", "y", "w", "h", "cx", "gripA", "gripB"): o[f] = n[f]
    o["pxm"] = round(n["h"] / o["lenM"], 1)
j["items"] = [t for t in j["items"] if t["id"] not in AL["remove"]]
json.dump(j, open(WJ, "w"), separators=(",", ":"))
IDX = os.path.join(os.path.dirname(WJ), "index.json"); t = open(IDX).read()                           # the game cuts the atlas into pictures with the size written in index.json: it must be the real one
t2 = re.sub(r'("weapon_atlas": \{\s*"w": )\d+(,\s*"h": )\d+', lambda m: m.group(1) + "1024" + m.group(2) + str(AH), t); open(IDX, "w").write(t2)
json.dump(cat, open(os.path.join(SRC, "classes.json"), "w"), indent=1)
from collections import Counter
print(len(items), "swords added; atlas", 1024, "x", AH, "; classes:", dict(Counter(cat.values())))
