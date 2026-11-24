"""The Prussian bomb cannon's barrel as in the user's sketch of the German 15 cm 'Kurze Kanone' photo: a thick rounded breech block with the wedge slot through it,
a collar, then a long barrel tapering to a small muzzle swell. Drawn muzzle-right (trunnion at sil column 227), written muzzle-left. python3 tools/make_prussian_barrel.py"""
import numpy as np, sys, os, json, math
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_paixhans as P
from scipy.ndimage import gaussian_filter
HERE = os.path.dirname(os.path.abspath(__file__)); HAND = os.path.join(HERE, 'hand'); OUT = os.path.join(HERE, '..', 'res', 'art')
W, H, PPM, TC, CY = 501, 130, 170.4, 227, 65.0
def prof(xm):
    xb = -1.22
    if xm < xb or xm > 1.479: return 0.0
    if xm < xb + 0.09: u = (xb + 0.09 - xm) / 0.09; return 0.20 * math.sqrt(max(0, 1 - u * u))                 # the back of the barrel stays round
    if xm < -0.62: return 0.20
    if xm < -0.56: return 0.186
    if xm < 0.0: return 0.168 - 0.010 * (xm + 0.56) / 0.56
    if xm < 1.31: return 0.158 - 0.040 * xm / 1.31
    if xm < 1.34: return 0.118 - 0.006 * (xm - 1.31) / 0.03
    if xm < 1.40: return 0.112 + 0.023 * (xm - 1.34) / 0.06
    if xm < 1.455: return 0.135
    u = (xm - 1.455) / 0.024; return 0.135 * math.sqrt(max(0, 1 - u * u))
sil = np.zeros((H, W), bool); gr = np.zeros((H, W), np.uint8)
for x in range(W):
    r = prof((x - TC) / PPM) * PPM
    if r > 0.4: sil[int(round(CY - r)):int(round(CY + r)), x] = True
for xm in (-0.62, -0.56, 1.34, 1.40):
    x = int(round(TC + xm * PPM)); rr = int(prof(xm) * PPM) - 1; gr[int(CY - rr):int(CY + rr), x] = 255
def save(a, name):
    o = np.zeros(a.shape + (4,), np.uint8); o[..., :3] = 255; o[..., 3] = (a * 255).astype(np.uint8) if a.dtype == bool else a; Image.fromarray(o).save(os.path.join(HAND, name + '.png'))
save(sil, 'paix_prus_sil'); save(gr, 'paix_prus_groove'); save(np.zeros((H, W), bool), 'paix_prus_loop')
img, meta = P.barrel_hand({'up': 0.0}, 'paix_prus'); a = np.asarray(img).astype(np.float32)
# the slanted knife cut on the side of the breech: a flat oval face (plain, lit evenly, a crisp rim), then the wedge slot in it
cxo, ao, bo = TC - 0.93 * PPM, 0.30 * PPM, 0.165 * PPM
yy, xx = np.mgrid[0:H, 0:W]; q = ((xx + 0.5 - cxo) / ao) ** 2 + ((yy + 0.5 - CY) / bo) ** 2; face = q < 1.0; rim = (q >= 0.80) & (q < 1.0); out_rim = (q >= 1.0) & (q < 1.14) & (np.asarray(img)[..., 3] > 0)
tone = np.array([112.0, 114.0, 121.0], np.float32); gy = (1.0 - 0.20 * (yy - (CY - bo)) / (2 * bo))[..., None]
a[..., :3][face] = (tone * gy)[face] * (0.94 + 0.12 * np.clip(1 - q, 0, 1))[face][..., None]
a[..., :3][rim & (yy < CY)] *= 1.12; a[..., :3][rim & (yy >= CY)] *= 0.80; a[..., :3][out_rim] *= 0.55
# the wedge slot through the breech block: a dark rectangle with a lit lower lip
sx, sy, sw, sh = TC + (-0.92) * PPM, CY, 0.13 * PPM, 0.19 * PPM
slot = (abs(xx - sx) < sw / 2) & (abs(yy - sy) < sh / 2); edge = slot & ((abs(xx - sx) > sw / 2 - 2) | (abs(yy - sy) > sh / 2 - 2))
a[..., :3][slot] *= 0.22; a[..., :3][edge] = a[..., :3][edge] * 0.5 + 55
low = (abs(xx - sx) < sw / 2) & (yy > sy + sh / 2 - 1) & (yy < sy + sh / 2 + 2); a[..., :3][low] += 40
a[..., :3] *= 0.9
idx = json.load(open(os.path.join(OUT, 'index.json'))); e = idx['CANNON_ART']['paix_prus']
out = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA').transpose(Image.FLIP_LEFT_RIGHT); out.save(os.path.join(OUT, e['file']), optimize=True)
e.update(w=W, h=H, mx=float(W - 1 - (TC + 1.479 * PPM)) + 1, my=CY, px=float(W - TC), py=CY); e.pop('pol', None); json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1); print(e)
