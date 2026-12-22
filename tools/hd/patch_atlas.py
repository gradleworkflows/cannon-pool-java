"""Patch the weapon atlas in place: python3 -I tools/hd/patch_atlas.py <game_root>
Works from the CURRENT res/art/WEAPON_atlas.png + weapons.json (unlike hdpack.py, which restarts from the *.orig files).
 - DROP: ids removed from the game (picture rectangle cleared)
 - RESCALE: id -> new lenM (same picture, drawn smaller/larger by changing the item's pxm)
 - HANDLE: bare blades that get a real tsuba + handle copied from a complete photographed katana (donor), joined at the blade's tang end
"""
import json, os, sys, re
import numpy as np
from PIL import Image
root = sys.argv[1] if len(sys.argv) > 1 else "."
art = os.path.join(root, "res/art"); aF, jF = os.path.join(art, "WEAPON_atlas.png"), os.path.join(art, "weapons.json")
DROP = ["sw_kb104", "sw_kb105", "sw_kb106", "sw_kb110"]          # blades cut off in the photo (no real tip to copy): pata x3 and the pedang
RESCALE = {"sw_ka219": 0.76, "sw_ka258": 0.76, "sw_kb114": 0.76}   # fist swords: the gauntlet was far too big
TANTO = ["sw_ka225", "sw_ka227"]   # wide short blades: tanto, not katana (blade scaled to ~0.30 m, handle copied from the katana and scaled to match)
HANDLE = {"sw_ka030b": ("sw_ka266", 46), "sw_ka225": ("sw_ka266", 50, 0.40, False, 0.55), "sw_ka227": ("sw_ka266", 49, 0.40, False, 0.55), "sw_ka030": ("sw_ka266", 46, 0.75, False, 0.69), "sw_ka006": ("sw_ka266", 0, 1.0), "sw_ka031": ("sw_ka266", 46, 1.0, False, 1.0, True, 1.3)}   # KA031 was stored upside down: the point at the top, the tang (two peg holes) at the bottom   # id: (donor, rows of tang to cover, blade scale). The two bare blades had been drawn at 0.95 m as the whole sword; a katana blade is about 0.70 m, so they shrink before the handle goes on
J = json.load(open(jF, encoding="utf-8")); by = {i["id"]: i for i in J["items"]}; at = Image.open(aF).convert("RGBA")
def pic(i): w = by[i]; return at.crop((int(w["x"]), int(w["y"]), int(w["x"] + w["w"]), int(w["y"] + w["h"])))
def axis(img, r0, r1):
    a = np.asarray(img)[..., 3] > 40; pts = [(r, np.nonzero(a[r])[0].mean()) for r in range(r0, r1) if a[r].any()]
    r = np.array([p[0] for p in pts], float); c = np.array([p[1] for p in pts]); k = np.polyfit(r, c, 1); return k[0], np.polyval(k, r1)   # dx per row, centre at r1
# positions the user set by hand in tools/hd/place/handle_placer.html (handle pivot = the bottom centre of the handle, measured from the blade's top centre, in pixels; turn in degrees, clockwise)
PLACE = {"sw_ka225": (0, 1.3, 0), "sw_ka227": (-0.3, 2.7, -4), "sw_ka030": (-0.3, 2.1, 0), "sw_ka030b": (-1, 2, 0), "sw_ka006": (-1.6, 60.3, -2), "sw_ka031": (-1.5, 3.3, 0)}
HLEN = {"sw_ka030": 0.85}   # the wakizashi handle 15% shorter so it is not a miniature katana
SUNNOBI = ["sw_ka227"]   # the long tanto
WAKI = ["sw_ka030"]   # O-wakizashi: blade ~0.58 m, handle ~0.19 m, one hand (or a tight two); its full-size twin is the new Katana KA030B
if "sw_ka030b" not in by:
    c = dict(by["sw_ka030"]); c.update(id="sw_ka030b", name="Katana (KA030B)"); J["items"].append(c); by["sw_ka030b"] = c
new = {}
for rid, spec in HANDLE.items():
    donor, cut = spec[0], spec[1]; bs = spec[2] if len(spec) > 2 else 1.0; mirror = len(spec) > 3 and spec[3]; ds = spec[4] if len(spec) > 4 else 1.0; flip = len(spec) > 5 and spec[5]; stretch = spec[6] if len(spec) > 6 else 1.0      # stretch: handle made thicker (a ko-katana is a compact, stout sword)      # mirror: the game draws every curved blade bulging to the left with the point to the right; KA031 was the other way round
    d = pic(donor); da = np.asarray(d)[..., 3] > 40; wd = da.sum(1); tr = int(np.argmax(wd[40:95])) + 40           # the tsuba = the widest row
    top = d.crop((0, 0, d.width, min(d.height, tr + 4)))
    if ds != 1.0: top = top.resize((round(top.width * ds), round(top.height * ds)), Image.LANCZOS)
    if stretch != 1.0: top = top.resize((round(top.width * stretch), top.height), Image.LANCZOS)
    if rid in HLEN: top = top.resize((top.width, round(top.height * HLEN[rid])), Image.LANCZOS)      # a shorter handle, same thickness
    rec = pic(rid)
    if flip: rec = rec.transpose(Image.ROTATE_180)
    rec = rec.crop((0, cut, by[rid]["w"], by[rid]["h"]))
    if mirror: rec = rec.transpose(Image.FLIP_LEFT_RIGHT)
    if bs != 1.0: rec = rec.resize((max(4, round(rec.width * bs)), round(rec.height * bs)), Image.LANCZOS)
    if rid in PLACE:
        dx, dy, tn = PLACE[rid]; M = 40; CW = rec.width + top.width * 2 + 2 * M; CH = rec.height + top.height * 2 + 2 * M; bx, byy = CW / 2, top.height + M
        cv = Image.new("RGBA", (CW, CH), (0, 0, 0, 0)); cv.alpha_composite(rec, (int(round(bx - rec.width / 2)), int(round(byy))))
        lay = Image.new("RGBA", (CW, CH), (0, 0, 0, 0)); lay.paste(top, (int(round(bx + dx - top.width / 2)), int(round(byy + dy - top.height))))
        lay = lay.rotate(-tn, resample=Image.BICUBIC, center=(bx + dx, byy + dy)); cv.alpha_composite(lay); bb = cv.getbbox(); out = cv.crop(bb); new[rid] = (out, int(round(byy + dy)) - bb[1]); print(rid, "placed by hand ->", out.size); continue
    sd, _ = axis(top, 2, top.height - 5); sr, cr = axis(rec, 1, 14)
    ang = np.degrees(np.arctan(sr)) - np.degrees(np.arctan(sd)) + 0.0
    pad = 14; T = Image.new("RGBA", (top.width + 2 * pad, top.height + 2 * pad), (0, 0, 0, 0)); T.paste(top, (pad, pad))
    cx0 = pad + axis(top, top.height - 9, top.height - 2)[1]; T = T.rotate(ang, resample=Image.BICUBIC, center=(cx0, pad + top.height - 3))
    ta = np.asarray(T)[..., 3] > 40; ys = np.nonzero(ta.any(1))[0]; T = T.crop((0, ys[0], T.width, ys[-1] + 1))
    tcx = np.nonzero(np.asarray(T)[-3:, :, 3].max(0) > 40)[0].mean()                                                 # the tsuba's centre at the bottom
    W = int(max(T.width, rec.width) + 2 * pad); H = T.height + rec.height - 2
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0)); rx = int(round(W / 2 - cr)); out.alpha_composite(rec, (rx, T.height - 2))
    out.alpha_composite(T, (int(round(rx + cr - tcx)), 0)); bb = out.getbbox(); out = out.crop(bb); new[rid] = (out, T.height - 2 - bb[1])
    print(rid, "handle from", donor, "turn %.1f deg" % ang, "->", out.size)
rects = []
for i in DROP: rects.append(by[i]); J["items"].remove(by[i])
for i in new: rects.append(by[i])
clear = np.asarray(at).copy()
for w in rects: clear[int(w["y"]):int(w["y"] + w["h"]), int(w["x"]):int(w["x"] + w["w"])] = 0
at = Image.fromarray(clear)
AW = max(at.width, 2048); PAD = 2; x, y, rowh, pos = PAD, at.height + PAD, 0, []
for i, (im, tsr) in new.items():
    if x + im.width + PAD > AW: x = PAD; y += rowh + PAD; rowh = 0
    pos.append((i, x, y)); x += im.width + PAD; rowh = max(rowh, im.height)
AH = y + rowh + PAD; big = Image.new("RGBA", (AW, AH), (0, 0, 0, 0)); big.paste(at, (0, 0))
for i, px, py in pos:
    im, tsr = new[i]; big.paste(im, (px, py)); w = by[i]; h = im.height; pxm = 260
    a = np.asarray(im)[..., 3] > 40; gB = tsr / h; gA = 0.475 * gB; rows = max(2, int(gA * h)); cx = np.nonzero(a[:rows].any(0))[0].mean() if a[:rows].any() else im.width / 2
    if i in WAKI: w.update(hands=1, dmin=15, dmax=23, speed=1.3)
    if i in TANTO: w.update(family="dagger", name="%s (%s)" % ("Sunnobi-tanto" if i in SUNNOBI else "Tanto", i[3:].upper()), dmin=9, dmax=15, speed=1.45)
    w.update(x=px, y=py, w=im.width, h=h, pxm=pxm, lenM=round(h / pxm, 3), gripA=round(0.5 * gB if i in TANTO or i in WAKI else gA, 3), gripB=(None if i in TANTO or i in WAKI else round(gB, 3)), hands=(1 if i in TANTO or i in WAKI else 2), cx=round(float(cx), 1)); print(i, "lenM", w["lenM"], "gripA/B", w["gripA"], w["gripB"])
LENM = {"sw_ka031": 0.85, "sw_ka225": 0.37, "sw_ka266": 1.01, "sw_ka141": 1.02}      # KA225 a classic tanto, KA266 and KA141 true full-size katanas; the lengths are set by drawing size, not by resampling      # ko-katana: shorter, more compact than a katana (drawn smaller, not resampled)
for i, lm in list(RESCALE.items()) + list(LENM.items()): w = by[i]; w["pxm"] = round(w["h"] / lm, 1); w["lenM"] = lm
J["aw"], J["ah"] = AW, AH
ix = os.path.join(art, "index.json"); s = open(ix, encoding="utf-8").read()
s2 = re.sub(r'("weapon_atlas": \{\s*"w": )\d+(,\s*"h": )\d+', lambda m: m.group(1) + str(AW) + m.group(2) + str(AH), s); open(ix, "w", encoding="utf-8").write(s2)
big.save(aF); json.dump(J, open(jF, "w", encoding="utf-8"), separators=(",", ":"), ensure_ascii=False); print("atlas", AW, "x", AH)
