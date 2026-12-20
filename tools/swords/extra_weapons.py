"""Weapons with no usable museum photo, made here: katana family by scaling the game's katana, a pike from the spear, and drawn hammer / mace / flails.
python3 extra_weapons.py repo_root   -> assets_src/swords/extra/<id>.png (130 px/m, hilt up, business end down) + extra.json (stats, all guesses)
build_atlas.py packs them into the atlas next to the swords."""
import sys, os, json, math
import numpy as np, cv2
R = sys.argv[1] if len(sys.argv) > 1 else "."
OUT = os.path.join(R, "assets_src", "swords", "extra"); os.makedirs(OUT, exist_ok=True)
PXM = 130; SS = 4                                         # atlas px per metre; supersampling for the drawn ones
wj = json.load(open(os.path.join(R, "res", "art", "weapons.json"))); base = {i["id"]: i for i in wj["items"]}
atlas = cv2.imread(os.path.join(R, "res", "art", "WEAPON_atlas.png"), cv2.IMREAD_UNCHANGED)
def crop(i): d = base[i]; return atlas[int(d["y"]):int(d["y"] + d["h"]), int(d["x"]):int(d["x"] + d["w"])].copy(), d
meta = []
def put(id_, name, fam, hands, len_m, gA, gB, dmin, dmax, speed, cx, img, risky=False):
    cv2.imwrite(os.path.join(OUT, id_ + ".png"), img)
    meta.append(dict(id=id_, name=name, family=fam, hands=hands, lenM=len_m, gripA=gA, gripB=gB, dmin=dmin, dmax=dmax, speed=speed, cx=round(cx, 1), risky=risky, w=img.shape[1], h=img.shape[0]))
# ---- from the game's own katana and spear: the same picture at another length
kat, kd = crop("katana"); spr, sd = crop("spear")
def scaled(im, d, new_len, wk=1.0):
    h = int(round(new_len * PXM)); s = h / im.shape[0]; w = max(4, int(round(im.shape[1] * s * wk))); return cv2.resize(im, (w, h), interpolation=cv2.INTER_AREA), d["cx"] * s * wk
for id_, name, fam, hands, L, gA, gB, dm, dM, sp, wk in [
    ("wakizashi", "Wakizashi", "sabre", 1, 0.62, 0.14, None, 11, 19, 1.30, 1.0),
    ("tanto", "Tanto", "dagger", 1, 0.32, 0.22, None, 6, 11, 1.60, 1.0),
    ("nodachi", "Nodachi", "twohand", 2, 1.42, 0.08, 0.20, 26, 40, 0.75, 1.0),
    ("odachi", "Odachi", "twohand", 2, 1.80, 0.07, 0.17, 32, 48, 0.62, 1.0)]:
    im, cx = scaled(kat, kd, L, wk); put(id_, name, fam, hands, L, gA, gB, dm, dM, sp, cx, im)
im, cx = scaled(spr, sd, 3.6, 1.15); put("pike", "Pike", "polearm", 2, 3.6, 0.30, 0.58, 20, 32, 0.60, cx, im)
# ---- drawn parts
def canvas(w, h): return np.zeros((h * SS, w * SS, 4), np.uint8)
def shade(img, mask, c0, c1, axis, noise=6, seed=0):
    """fill mask with a cylinder-like gradient dark(c0) -> light(c1) -> dark across `axis` (1 = across x), with a little grain"""
    h, w = mask.shape; t = (np.linspace(0, 1, w)[None, :] if axis == 1 else np.linspace(0, 1, h)[:, None]) * np.ones((h, w)); v = np.sin(np.pi * np.clip(t, 0, 1)) ** 0.8
    rng = np.random.RandomState(seed); g = rng.normal(0, noise, (h, w, 1)); col = np.array(c0, np.float32) + (np.array(c1, np.float32) - np.array(c0, np.float32)) * v[..., None] + g
    img[..., :3] = np.where(mask[..., None] > 0, np.clip(col, 0, 255), img[..., :3]); img[..., 3] = np.maximum(img[..., 3], mask * 255)
STEEL = ((60, 58, 56), (205, 205, 200)); IRON = ((38, 38, 40), (130, 128, 125)); WOOD = ((24, 38, 64), (80, 120, 170)); LEATH = ((16, 20, 28), (52, 66, 90))
def rect(img, x0, y0, x1, y1, pal, seed=0, axis=1):
    m = np.zeros(img.shape[:2], np.uint8); cv2.rectangle(m, (int(x0 * SS), int(y0 * SS)), (int(x1 * SS), int(y1 * SS)), 1, -1)
    sub = m[int(y0 * SS):int(y1 * SS) + 1, int(x0 * SS):int(x1 * SS) + 1]; view = img[int(y0 * SS):int(y1 * SS) + 1, int(x0 * SS):int(x1 * SS) + 1]; shade(view, sub, pal[0], pal[1], axis, seed=seed)
def poly(img, pts, pal, seed=0, axis=1):
    m = np.zeros(img.shape[:2], np.uint8); cv2.fillPoly(m, [np.array([[int(x * SS), int(y * SS)] for x, y in pts], np.int32)], 1); ys, xs = np.nonzero(m)
    x0, x1, y0, y1 = xs.min(), xs.max() + 1, ys.min(), ys.max() + 1; shade(img[y0:y1, x0:x1], m[y0:y1, x0:x1], pal[0], pal[1], axis, seed=seed)
def circle(img, cx, cy, r, pal, seed=0):
    m = np.zeros(img.shape[:2], np.uint8); cv2.circle(m, (int(cx * SS), int(cy * SS)), int(r * SS), 1, -1); y0, y1, x0, x1 = int((cy - r) * SS), int((cy + r) * SS) + 1, int((cx - r) * SS), int((cx + r) * SS) + 1
    shade(img[y0:y1, x0:x1], m[y0:y1, x0:x1], pal[0], pal[1], 1, seed=seed)
def handle(img, cx, y0, y1, w=5.0, grip=(0.0, 0.55)):
    rect(img, cx - w / 2, y0, cx + w / 2, y1, WOOD, seed=1)
    g0, g1 = y0 + (y1 - y0) * grip[0], y0 + (y1 - y0) * grip[1]; rect(img, cx - w / 2 - .3, g0, cx + w / 2 + .3, g1, LEATH, seed=2)
    for y in np.arange(g0, g1, 2.2): cv2.line(img, (int((cx - w / 2) * SS), int(y * SS)), (int((cx + w / 2) * SS), int((y + 1.6) * SS)), (8, 10, 14, 255), 2)
    circle(img, cx, y0 + 1.5, w * .62, IRON, seed=3)                                      # pommel
def finish(img): 
    im = cv2.resize(img, (img.shape[1] // SS, img.shape[0] // SS), interpolation=cv2.INTER_AREA); return im
def chain(img, cx, y0, y1, link=4.4):
    y = y0; k = 0
    while y < y1:
        e = np.zeros(img.shape[:2], np.uint8); w2, h2 = (link * .55, link * .5) if k % 2 == 0 else (link * .22, link * .5)
        cv2.ellipse(img, (int(cx * SS), int((y + link * .5) * SS)), (int(w2 * SS), int(h2 * SS)), 0, 0, 360, (150, 148, 145, 255), max(2, int(1.1 * SS))); y += link * .62; k += 1
def spiked_ball(img, cx, cy, r, spikes=12):
    for k in range(spikes):
        a = 2 * math.pi * k / spikes; p0 = (cx + math.cos(a) * r * .8, cy + math.sin(a) * r * .8); tip = (cx + math.cos(a) * r * 1.55, cy + math.sin(a) * r * 1.55)
        n = (-math.sin(a) * r * .22, math.cos(a) * r * .22); poly(img, [(p0[0] + n[0], p0[1] + n[1]), tip, (p0[0] - n[0], p0[1] - n[1])], IRON, seed=k, axis=1)
    circle(img, cx, cy, r, IRON, seed=9)
# war hammer: 0.9 m, hammer face on the left, back fluke on the right
L = 0.90; H = int(L * PXM); W = 34; cx = 17.0; im = canvas(W, H)
handle(im, cx, 0, H - 22, w=5.2, grip=(0.05, 0.5))
rect(im, cx - 3.2, H - 40, cx - 2.2, H - 14, STEEL, seed=4); rect(im, cx + 2.2, H - 40, cx + 3.2, H - 14, STEEL, seed=5)            # langets down the haft
rect(im, cx - 9, H - 24, cx + 1.5, H - 10, STEEL, seed=6, axis=0); rect(im, cx - 9.5, H - 25, cx - 8, H - 9, IRON, seed=7, axis=0)     # hammer head: face
poly(im, [(cx + 1.5, H - 24), (cx + 13, H - 14), (cx + 1.5, H - 10)], STEEL, seed=8, axis=0)                                           # back fluke
put("warhammer", "War hammer", "blunt", 1, L, 0.12, None, 22, 34, 0.85, cx, finish(im))
# heavy mace: 0.85 m, six-flanged head
L = 0.85; H = int(L * PXM); W = 36; cx = 18.0; im = canvas(W, H)
handle(im, cx, 0, H - 26, w=5.4, grip=(0.05, 0.5))
poly(im, [(cx - 3.0, H - 30), (cx + 3.0, H - 30), (cx + 4.2, H - 24), (cx - 4.2, H - 24)], IRON, seed=1)
poly(im, [(cx - 6, H - 24), (cx + 6, H - 24), (cx + 7, H - 6), (cx + 3, H - 2), (cx - 3, H - 2), (cx - 7, H - 6)], STEEL, seed=2, axis=1)
for dx, a in ((-1, 0), (1, 0)):
    for yy in (H - 22, H - 15, H - 8): poly(im, [(cx + dx * 5, yy), (cx + dx * 12.5, yy + 3.5), (cx + dx * 5, yy + 7)], STEEL, seed=int(yy), axis=0)      # the flanges
put("mace", "Heavy mace", "blunt", 1, L, 0.12, None, 24, 38, 0.80, cx, finish(im))
# flails: the sprite is the HANDLE only (with an iron ring at its end); the chain and the spiked ball are simulated and drawn by the game (cp.draw.Chain)
def flail_handle(id_, name, hands, hl, chain_m, ball_m, gA, gB, dmin, dmax, speed, w_px=5.4):
    H = int(hl * PXM); W = 24; cx = 12.0; im = canvas(W, H)
    handle(im, cx, 0, H - 4, w=w_px, grip=(0.04, 0.62)); rect(im, cx - w_px * .75, H - 7, cx + w_px * .75, H - 2, IRON, seed=3, axis=0)
    cv2.ellipse(im, (int(cx * SS), int((H - 3) * SS)), (int(2.2 * SS), int(2.2 * SS)), 0, 0, 360, (150, 148, 145, 255), int(1.2 * SS))      # the ring the chain hangs from
    total = round(hl + chain_m + ball_m, 2)
    put(id_, name, "twohand" if hands == 2 else "blunt", hands, total, gA, gB, dmin, dmax, speed, cx, finish(im), risky=True); meta[-1].update(chainLen=chain_m, ballR=ball_m)
# (drawn with real lighting now: realistic_flails.py)  flail_handle("flail", "Flail", 1, 0.50, 0.32, 0.075, 0.40, None, 18, 34, 0.90)
# flail_handle("flail2", "Two-handed flail", 2, 1.25, 0.50, 0.095, 0.16, 0.55, 30, 48, 0.60, w_px=6.2)
json.dump(meta, open(os.path.join(OUT, "extra.json"), "w"), indent=1); print(len(meta), "extra weapons")
