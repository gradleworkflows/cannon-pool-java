"""Mons Meg barrel picture (CANNON_ART_basilisk.png, logical 764x137, drawn at 2x): a body of revolution whose radius along the length was measured from the user's Mons_Barrel.stl
(profile in tools/meg_barrel_profile.json), lit per pixel like a round iron bar, with real iron texture. Run: python3 -I tools/make_meg_barrel.py"""
import os, json, numpy as np
from PIL import Image, ImageDraw
R0 = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
d = json.load(open(os.path.join(R0, 'tools/meg_barrel_profile.json'))); rc = np.array(d['r']); W = len(rc); H = 274
R = rc / rc.max() * (H / 2 - 2); slope = np.gradient(rc) / (d['length_units'] / W)
yy = np.arange(H)[:, None] - H / 2 + 0.5; s = yy / R[None, :]; inside = np.abs(s) < 1; s = np.clip(s, -1, 1)
nv = np.sqrt(1 - s * s); nz = -s; nu = -slope[None, :] * 0.9; nn = np.sqrt(nv ** 2 + nz ** 2 + nu ** 2); nv, nz, nu = nv / nn, nz / nn, nu / nn
Ld = np.array([0.55, 0.75, -0.35]); Ld /= np.linalg.norm(Ld)
lam = np.clip(nv * Ld[0] + nz * Ld[1] + nu * Ld[2], 0, 1); shade = 0.16 + 0.75 * lam ** 0.9
spec = np.clip(nv * 0.45 + nz * 0.9 - nu * 0.15, 0, 1) ** 28 * 0.55
t = np.asarray(Image.open(os.path.join(R0, 'res/textures/metal/iron_2.jpg')).convert('L'), np.float32); t /= t.mean(); th, tw = t.shape
tex = np.clip(np.tile(t, (H // th + 2, W // tw + 2))[:H, :W], 0.3, 1.8)
rng = np.random.default_rng(5); blot = np.asarray(Image.fromarray((rng.random((H // 8 + 1, W // 8 + 1)) * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC), np.float32) / 255
col = np.array([70, 70, 76], np.float32)[None, None, :] * shade[..., None] * (0.65 + 0.45 * tex[..., None]) * (0.85 + 0.3 * blot[..., None]) + spec[..., None] * np.array([150, 150, 158], np.float32)
seam = np.clip(np.abs(np.gradient(slope)) * 40, 0, 1)[None, :]; col *= (1 - 0.45 * seam[..., None])
im = Image.fromarray(np.dstack([np.clip(col, 0, 255).astype(np.uint8), (inside * 255).astype(np.uint8)]), 'RGBA')
dr = ImageDraw.Draw(im); cx, cy = int(W * 0.733), H // 2                                                                              # the trunnion, end on, at the game's pivot (x 560 of 764)
dr.ellipse((cx - 32, cy - 32, cx + 32, cy + 32), fill=(42, 42, 46, 255), outline=(16, 16, 18, 255), width=3)
dr.ellipse((cx - 22, cy - 22, cx + 22, cy + 22), outline=(96, 96, 102, 255), width=3)
dr.ellipse((cx - 9, cy - 9, cx + 9, cy + 9), fill=(22, 22, 24, 255))
im.save(os.path.join(R0, 'res/art/CANNON_ART_basilisk.png'), optimize=True)
S = Image.new('RGBA', im.size, (150, 160, 170, 255)); S.alpha_composite(im); S.convert('RGB').resize((1300, 233)).save('/tmp/fv/new_barrel.png')
