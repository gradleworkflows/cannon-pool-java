"""Adds the O-katana and the Odachi to the weapon atlas (run after patch_atlas.py):
  python3 -I tools/hd/add_odachi.py <game_root> <full-size cut-out of KA266>
 - Odachi (KA266D): the complete photographed katana KA266, from its full-size cut-out, drawn 1.50 m long (blade ~1.1 m, long handle, big guard)
 - O-katana (KA030C): the complete katana KA030B, drawn 1.20 m long
Both are one real sword drawn bigger, with nothing added or drawn."""
import sys, os, json, re
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); import hdpack
root, src = sys.argv[1], sys.argv[2]; art = os.path.join(root, "res/art"); aF, jF = os.path.join(art, "WEAPON_atlas.png"), os.path.join(art, "weapons.json")
J = json.load(open(jF, encoding="utf-8")); by = {i["id"]: i for i in J["items"]}; at = Image.open(aF).convert("RGBA")
new = []
if "sw_ka266d" not in by:
    m = hdpack.load(src); bb = hdpack.bbox(m); m = hdpack.orient(m[bb[1]:bb[3], bb[0]:bb[2]]); H, W = m.shape[:2]; th = round(1.5 * 260); tw = max(4, round(W * th / H)); r = hdpack.resize(m, tw, th)
    al = r[..., 3:4]; rgb = np.where(al > 0, r[..., :3] / np.maximum(al, 1e-6), 0); im = Image.fromarray((np.clip(np.concatenate([rgb, al], -1), 0, 1) * 255 + .5).astype(np.uint8), "RGBA")
    c = dict(by["sw_ka266"]); c.update(id="sw_ka266d", name="Odachi (KA266D)", family="twohand", lenM=1.5, dmin=27, dmax=42, speed=0.72, pxm=260, w=tw, h=th); new.append((c, im))
if "sw_ka030c" not in by:
    s = by["sw_ka030b"]; sp = at.crop((int(s["x"]), int(s["y"]), int(s["x"] + s["w"]), int(s["y"] + s["h"]))); k = 1.2 / s["lenM"]; im = sp.resize((round(sp.width * k), round(sp.height * k)), Image.LANCZOS)
    c = dict(s); c.update(id="sw_ka030c", name="O-katana (KA030C)", lenM=1.2, dmin=21, dmax=33, speed=1.0, pxm=260, w=im.width, h=im.height, cx=round(s["cx"] * k, 1)); new.append((c, im))
AW = max(at.width, 2048); PAD = 2; x, y, rowh, pos = PAD, at.height + PAD, 0, []
for c, im in new:
    if x + im.width + PAD > AW: x = PAD; y += rowh + PAD; rowh = 0
    pos.append((x, y)); x += im.width + PAD; rowh = max(rowh, im.height)
if not new: print("already there"); sys.exit()
AH = y + rowh + PAD; big = Image.new("RGBA", (AW, AH), (0, 0, 0, 0)); big.paste(at, (0, 0))
for (c, im), (px, py) in zip(new, pos): big.paste(im, (px, py)); c["x"], c["y"] = px, py; c["lenM"] = round(im.height / 260, 3); J["items"].append(c); print(c["name"], im.size, c["lenM"], "m")
J["aw"], J["ah"] = AW, AH; ix = os.path.join(art, "index.json"); s = open(ix, encoding="utf-8").read()
open(ix, "w", encoding="utf-8").write(re.sub(r'("weapon_atlas": \{\s*"w": )\d+(,\s*"h": )\d+', lambda m: m.group(1) + str(AW) + m.group(2) + str(AH), s))
big.save(aF); json.dump(J, open(jF, "w", encoding="utf-8"), separators=(",", ":"), ensure_ascii=False); print("atlas", AW, "x", AH)
