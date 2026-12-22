#!/usr/bin/env python3
"""hdpack.py - puts your own full-size weapon cut-outs into the game's weapon atlas.

Needs only:  sudo apt install python3-pil python3-numpy python3-opencv      (no pip)

  python3 tools/hd/hdpack.py <game folder> <folder with your cut-outs> [--ppm 260] [--max-height 8192] [--dry]

Cut-outs: transparent PNGs named by weapon id: KA120.png or sw_ka120.png, zweihander.png ...
Any size, any direction: the tool stands the weapon up with the hilt on top, mirrors blades that bend left,
trims the border, scales to <ppm> pixels per metre of the weapon's real length (never bigger than your picture has),
averages pixels with alpha weighting (no dark edges), packs it under the old atlas and rewrites x,y,w,h,cx,pxm.
The first run saves res/art/WEAPON_atlas.orig.png and weapons.orig.json; every run starts again from them.
"""
import sys, os, json, shutil, math
import numpy as np
from PIL import Image

THR = 0.16

def load(path):
    a = np.asarray(Image.open(path).convert("RGBA"), dtype=np.float32) / 255.0
    a[..., :3] *= a[..., 3:4]          # premultiply
    return a

def bbox(m):
    ys, xs = np.nonzero(m[..., 3] > THR)
    if len(ys) == 0: return None
    return xs.min(), ys.min(), xs.max() + 1, ys.max() + 1

def deskew(m):
    """a sword photographed at an angle: turn it until its long axis is vertical (only when it is clearly tilted)"""
    import cv2
    ys, xs = np.nonzero(m[..., 3] > THR)
    if len(ys) < 50: return m
    X = np.stack([xs - xs.mean(), ys - ys.mean()], 1); w, v = np.linalg.eigh(np.cov(X.T)); ax = v[:, 1]
    ang = math.degrees(math.atan2(ax[0], ax[1]))
    if ang > 90: ang -= 180
    if ang < -90: ang += 180
    if abs(ang) < 7: return m
    h, wd = m.shape[:2]; d = int(math.hypot(h, wd)) + 4
    M = cv2.getRotationMatrix2D((wd / 2, h / 2), -ang, 1); M[0, 2] += (d - wd) / 2; M[1, 2] += (d - h) / 2
    r = cv2.warpAffine(np.ascontiguousarray(m), M, (d, d), flags=cv2.INTER_CUBIC, borderValue=(0, 0, 0, 0))
    r[..., 3] = np.clip(r[..., 3], 0, 1); bb = bbox(r)
    return np.ascontiguousarray(r[bb[1]:bb[3], bb[0]:bb[2]])

def orient(m):
    m = deskew(m)
    if m.shape[1] > m.shape[0] * 1.15: m = np.rot90(m, -1)
    w = (m[..., 3] > THR).sum(axis=1); h = len(w); t = h // 3
    if w[h - t:].max() > w[:t].max() * 1.05: m = m[::-1, ::-1]
    A = m[..., 3] > THR; h, wd = A.shape
    xs = np.arange(wd)[None, :]
    cnt = A.sum(axis=1); cx = (A * xs).sum(axis=1) / np.maximum(cnt, 1)
    top = cx[: max(1, int(h * .12))][cnt[: max(1, int(h * .12))] > 0]
    bot = cx[int(h * .94):][cnt[int(h * .94):] > 0]
    if len(top) and len(bot):
        hx, tx = top.mean(), bot.mean()
        line = hx + (tx - hx) * np.arange(h) / h
        dev = np.abs(cx - line)[cnt > 0].max()
        if tx < hx - .01 * wd and dev / h > .02: m = m[:, ::-1]
    return np.ascontiguousarray(m)

def resize(m, tw, th):
    ch = [np.asarray(Image.fromarray(np.ascontiguousarray(m[..., i]), "F").resize((tw, th), Image.BOX)) for i in range(4)]
    return np.stack(ch, axis=-1)

def main():
    a = sys.argv[1:]
    if len(a) < 2: print(__doc__); return
    game, src = a[0], a[1]; ppm, maxh, dry = 260, 8192, False
    i = 2
    while i < len(a):
        if a[i] == "--ppm": ppm = int(a[i + 1]); i += 1
        elif a[i] == "--max-height": maxh = int(a[i + 1]); i += 1
        elif a[i] == "--dry": dry = True
        i += 1
    art = os.path.join(game, "res/art")
    atlasF, jsonF = os.path.join(art, "WEAPON_atlas.png"), os.path.join(art, "weapons.json")
    atlasO, jsonO = os.path.join(art, "WEAPON_atlas.orig.png"), os.path.join(art, "weapons.orig.json")
    if not os.path.exists(jsonF): print("no res/art/weapons.json in", game); return
    if not os.path.exists(atlasO) and not dry:
        shutil.copy(atlasF, atlasO); shutil.copy(jsonF, jsonO); print("saved the originals (*.orig.*)")
    aSrc = atlasO if os.path.exists(atlasO) else atlasF; jSrc = jsonO if os.path.exists(jsonO) else jsonF
    J = json.load(open(jSrc, encoding="utf-8")); by = {it["id"]: it for it in J["items"]}
    oldrect = {it["id"]: (int(it["x"]), int(it["y"]), int(it["w"]), int(it["h"])) for it in J["items"]}
    old = Image.open(aSrc).convert("RGBA")
    files = sorted(f for f in os.listdir(src) if f.lower().endswith(".png"))
    if not files: print("no .png files in", src); return
    placed = []; skipped = 0
    for f in files:
        n = f[:-4]; it = by.get(n.lower()) or by.get("sw_" + n.lower())
        if it is None: print("  ?? no weapon with id %s (tried %s and sw_%s) - skipped" % (n, n.lower(), n.lower())); skipped += 1; continue
        m = load(os.path.join(src, f)); bb = bbox(m)
        if bb is None: print("  ?? %s is empty - skipped" % n); skipped += 1; continue
        m = orient(m[bb[1]:bb[3], bb[0]:bb[2]]); H, W = m.shape[:2]; ln = float(it["lenM"])
        use = int(min(ppm, math.floor(H / ln)))
        if use < int(it.get("pxm", 130)):
            print("  -- %s: your picture only has %d px per metre, the game already has %d - kept the old one" % (n, int(H / ln), int(it.get("pxm", 130)))); skipped += 1; continue
        th = round(ln * use); tw = max(4, round(W * th / H)); r = resize(m, tw, th)
        rows = max(2, round(float(it["gripA"]) * th)); ys, xs = np.nonzero(r[:rows, :, 3] > THR)
        cx = xs.mean() if len(xs) else tw / 2
        it["w"], it["h"], it["cx"], it["pxm"] = tw, th, round(float(cx), 1), use
        placed.append((it["id"], r)); print("  ok %-22s %5d x %-5d at %d px/m (from %d x %d)" % (n, tw, th, use, W, H))
    print("%d pictures, %d skipped" % (len(placed), skipped))
    if not placed or dry: return
    AW = max(old.width, 2048); PAD = 2
    placed.sort(key=lambda p: -p[1].shape[0])
    x, y, rowh, pos = PAD, old.height + PAD, 0, []
    for id_, r in placed:
        h, w = r.shape[:2]
        if x + w + PAD > AW: x = PAD; y += rowh + PAD; rowh = 0
        pos.append((x, y)); x += w + PAD; rowh = max(rowh, h)
    AH = y + rowh + PAD
    if AH > maxh:
        print("the atlas would be %d x %d, more than --max-height %d. Use a smaller --ppm (try %d) or fewer pictures." % (AW, AH, maxh, int(ppm * math.sqrt(maxh / AH) * .9))); return
    out = Image.new("RGBA", (AW, AH), (0, 0, 0, 0)); out.paste(old, (0, 0))
    clear = Image.new("RGBA", (1, 1), (0, 0, 0, 0))
    for id_, r in placed:
        ox, oy, ow, oh = oldrect[id_]; out.paste((0, 0, 0, 0), (ox, oy, ox + ow, oy + oh))
    for (id_, r), (px, py) in zip(placed, pos):
        al = r[..., 3:4]; rgb = np.where(al > 0, r[..., :3] / np.maximum(al, 1e-6), 0)
        im = np.concatenate([rgb, al], axis=-1); im = (np.clip(im, 0, 1) * 255 + .5).astype(np.uint8)
        out.paste(Image.fromarray(im, "RGBA"), (px, py)); by[id_]["x"], by[id_]["y"] = px, py
    J["aw"], J["ah"] = AW, AH
    ix = os.path.join(art, "index.json")
    if os.path.exists(ix):
        import re
        s = open(ix, encoding="utf-8").read(); s2 = re.sub(r'("weapon_atlas": \{\s*"w": )\d+(,\s*"h": )\d+', lambda m: m.group(1) + str(AW) + m.group(2) + str(AH), s)
        if s2 != s: open(ix, "w", encoding="utf-8").write(s2); print("index.json updated")
    out.save(atlasF); json.dump(J, open(jsonF, "w", encoding="utf-8"), separators=(",", ":"), ensure_ascii=False)
    print("atlas %d x %d, file %d KB. Start the game." % (AW, AH, os.path.getsize(atlasF) // 1024))

if __name__ == "__main__": main()
