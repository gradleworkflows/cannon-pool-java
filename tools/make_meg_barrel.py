"""Mons Meg barrel picture (CANNON_ART_basilisk.png, logical 764x137, drawn at 2x): a body of revolution whose radius along the length was measured from the user's Mons_Barrel.stl
(profile in tools/meg_barrel_profile.json), lit per pixel like a round iron bar, with real iron texture. Run: python3 -I tools/make_meg_barrel.py"""
import os, json, numpy as np
from PIL import Image, ImageDraw
R0 = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
d = json.load(open(os.path.join(R0, 'tools/meg_barrel_profile.json'))); rc = np.array(d['r']); W = len(rc); H = 274
# the muzzle: the model's thin stepped rings are replaced by one heavy flared lip with a rounded face edge and an ogee down to the body, as on the real gun
body = float(np.median(rc[int(W * 0.2):int(W * 0.35)])); lip = rc.max(); n1, n2 = int(W * 0.026), int(W * 0.070)
for i in range(n2):
    if i < n1: rr = lip
    else: f = (i - n1) / (n2 - n1); f = f * f * (3 - 2 * f); rr = lip + (body - lip) * f
    if i < 9: rr = lip - (lip - body * 1.0) * 0.0 - lip * 0.09 * (1 - np.sin(i / 9 * np.pi / 2))
    rc[i] = rr
groove = int(W * 0.016); rc[groove:groove + 3] -= lip * 0.012
R = rc / rc.max() * (H / 2 - 2); slope = np.gradient(rc) / (d['length_units'] / W)
yy = np.arange(H)[:, None] - H / 2 + 0.5; s = yy / R[None, :]; inside = np.abs(s) < 1; s = np.clip(s, -1, 1)
nv = np.sqrt(1 - s * s); nz = -s; nu = np.clip(-slope[None, :] * 0.9, -1.4, 1.4); nn = np.sqrt(nv ** 2 + nz ** 2 + nu ** 2); nv, nz, nu = nv / nn, nz / nn, nu / nn
Ld = np.array([0.55, 0.75, -0.35]); Ld /= np.linalg.norm(Ld)
lam = np.clip(nv * Ld[0] + nz * Ld[1] + nu * Ld[2], 0, 1); shade = 0.24 + 0.72 * lam ** 0.9
spec = np.clip(nv * 0.45 + nz * 0.9 - nu * 0.15, 0, 1) ** 28 * 0.55
t = np.asarray(Image.open(os.path.join(R0, 'res/textures/metal/iron_2.jpg')).convert('L'), np.float32); t /= t.mean(); th, tw = t.shape
tex = np.clip(np.tile(t, (H // th + 2, W // tw + 2))[:H, :W], 0.3, 1.8)
rng = np.random.default_rng(5)
from PIL import ImageFilter
def noise(sc, seed, aniso=1.0):
    r = np.random.default_rng(seed); n = r.random((int(H / sc) + 3, int(W / (sc * aniso)) + 3)).astype(np.float32)
    return np.asarray(Image.fromarray((n * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC), np.float32) / 255
# hand-forged surface: hammer dents and pits change how the light falls (a bump map), the bar is not perfectly round
bump = 0.5 * noise(22, 1) + 0.3 * noise(9, 2) + 0.2 * noise(3, 3)
bg = np.gradient(bump, axis=0) * 6 + np.gradient(bump, axis=1) * 2
pits = (noise(2.5, 7) > 0.93).astype(np.float32); pits = np.asarray(Image.fromarray((pits * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(0.8)), np.float32) / 255
shade = np.clip(shade + 0.30 * bg - 0.5 * pits * 0.5, 0.05, 1.2)
# forge-welded staves: long dark seams at irregular heights, broken here and there
seams = np.zeros((H, W), np.float32)
for fy in (-0.78, -0.5, -0.2, 0.1, 0.42, 0.72):
    fy += rng.normal(0, 0.03); wob = np.cumsum(rng.normal(0, 0.0015, W)); line = np.abs(s - (fy + wob[None, :])) < 0.012
    gate = np.repeat((np.convolve(rng.random(W // 40 + 3), [1, 1, 1], 'same')[:W // 40 + 3] > 1.0)[None, :], 40, axis=1)[:, :W]; seams += line * gate[:1, :W] * 0.6
seams = np.asarray(Image.fromarray((np.clip(seams, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(0.7)), np.float32) / 255
# rust and scale: brown blooms, heavier on the lower half and beside the hoops, plus drips of rust streaking down
low = noise(30, 11) * 0.6 + noise(10, 12) * 0.4
near = np.clip(np.abs(np.gradient(slope)) * 25, 0, 1); near = np.asarray(Image.fromarray((np.repeat(near[None, :], H, 0) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(6)), np.float32) / 255
streak = np.asarray(Image.fromarray((noise(6, 21, 0.12) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.0)), np.float32) / 255
rust = 0.4 * np.clip((low - 0.58) * 2.0 + 0.5 * near + (streak - 0.55) * 1.2 * (yy.repeat(W, 1) / H + 0.4) + 0.1 * (yy.repeat(W, 1) / H), 0, 1) ** 1.5
tone = 0.7 + 0.5 * noise(60, 31)
tex2 = np.clip(tex * (0.8 + 0.4 * noise(4, 5)), 0.3, 1.9)
col = np.array([66, 64, 66], np.float32)[None, None, :] * shade[..., None] * (0.6 + 0.5 * tex2[..., None]) * tone[..., None]
col = col * (1 - 0.6 * rust[..., None]) + np.array([118, 66, 34], np.float32)[None, None, :] * (0.5 + 0.7 * shade[..., None]) * 0.6 * rust[..., None]
col += spec[..., None] * np.array([120, 116, 112], np.float32) * (1 - 0.7 * rust[..., None])
seam2 = np.clip(np.abs(np.gradient(slope)) * 40, 0, 1)[None, :]; col *= (1 - 0.45 * seam2[..., None]) * (1 - 0.3 * seams[..., None])
# the outline is a little uneven, as hand-forged iron is
edge = np.asarray(Image.fromarray((noise(14, 41, 3.0) * 255).astype(np.uint8)), np.float32)[H // 2, :] / 255
inside = np.abs(yy / (R[None, :] * (1 + 0.008 * (edge[None, :] - 0.5) * 2))) < 1
im = Image.fromarray(np.dstack([np.clip(col, 0, 255).astype(np.uint8), (inside * 255).astype(np.uint8)]), 'RGBA')
dr = ImageDraw.Draw(im); cx, cy = int(W * 0.733), H // 2                                                                              # the trunnion, end on, at the game's pivot (x 560 of 764)
dr.ellipse((cx - 32, cy - 32, cx + 32, cy + 32), fill=(42, 42, 46, 255), outline=(16, 16, 18, 255), width=3)
dr.ellipse((cx - 22, cy - 22, cx + 22, cy + 22), outline=(96, 96, 102, 255), width=3)
dr.ellipse((cx - 9, cy - 9, cx + 9, cy + 9), fill=(22, 22, 24, 255))
im.save(os.path.join(R0, 'res/art/CANNON_ART_basilisk.png'), optimize=True)
S = Image.new('RGBA', im.size, (150, 160, 170, 255)); S.alpha_composite(im); S.convert('RGB').resize((1300, 233)).save('/tmp/fv/new_barrel.png')
