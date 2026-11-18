# draws the new Mallet's mortar barrel with gunforge (run from res/art: python3 ../../tools/mallet_barrel.py [out.png])
# axis passes through the trunnion pivot P=(119.04,116.93) and rises 44.5 deg up-left to the muzzle; 133 px from P to the muzzle face.
# parts: wrought-iron coil barrel (seams), forged hoops with rivets, swollen muzzle with an open bore, breech block with the
# trunnion cheeks, lifting lugs, rust/soot wear, then lit by gunforge.
import sys, numpy as np, scipy.ndimage as ndi
sys.path.insert(0, '../../tools')
from gunforge import Forge
from PIL import Image

OUT = sys.argv[1] if len(sys.argv) > 1 else 'wip/mallet_new.png'
f = Forge(220, 185, 4)
P = np.array([119.04, 116.93])
ang = np.radians(44.5)
u = np.array([-np.cos(ang), -np.sin(ang)])          # towards the muzzle
n = np.array([-u[1], u[0]]) * -1                    # up-right side (lit side)
if n[1] > 0: n = -n
dx, dy = f.X - P[0], f.Y - P[1]
s = dx * u[0] + dy * u[1]                           # along the bore from the pivot
v = dx * n[0] + dy * n[1]                           # across the bore, + = lit upper side
L = 133.0                                            # muzzle face at s=L
iron = 'res_tmp'
T = 'METAL_wrought.png'; T2 = 'METAL_iron.png'
tx = f.tex(T, 0.9); tx = tx.mean(2)[..., None] / 87.0          # wrought texture as brightness
ti = f.tex(T2, 0.8).mean(2)[..., None] / 78.0
nz1 = f.noise(1.2, 3); nz2 = f.noise(6, 4); nz3 = f.noise(0.5, 5)

# ---------------- barrel radius profile
R0 = 26.5
def radius(s):
    r = np.full_like(s, R0)
    r += 0.0045 * np.clip(-s + 20, 0, None) * 8 * 0 + np.clip((-s + 30) / 160, 0, 1) * 4.5   # a little thicker towards the breech
    # coil seams: forge-welded rings of wrought iron, one every 5.2 px
    ph = (s / 5.2) % 1.0
    seam = np.exp(-((ph - 0.5) / 0.07) ** 2)
    r -= 0.32 * seam
    # forged hoops (raised bands) with chamfered edges
    for c, w in ((8, 9), (31, 7), (56, 7), (84, 7), (108, 7)):
        d = np.abs(s - c) / (w / 2)
        r += 1.7 * np.clip(1.25 - d, 0, 1) ** 0.7 * (d < 1.25)
    # muzzle swell and lip
    r += 2.3 * np.clip((s - (L - 13)) / 5, 0, 1) * (s <= L)
    r += 1.0 * ((s > L - 3) & (s <= L))
    return r

r = radius(s)
rb = 13.0                                              # rounded breech behind the pivot
dome = np.where(s < -6, np.sqrt(np.clip(1 - ((s + 6) / rb) ** 2, 0, 1)), 1.0)
rr = r * dome
body = (np.abs(v) <= rr) & (s >= -6 - rb) & (s <= L)
Z0 = 16.0
hgt = Z0 + np.sqrt(np.clip(rr ** 2 - v ** 2, 0, None))
# albedo: iron, darker in the seams, brighter on hoops, rust speckle, soot near the muzzle
base = np.array([92, 86, 82.0])
alb = base * (0.80 + 0.30 * tx + 0.10 * nz1[..., None] + 0.06 * nz3[..., None])
ph = (s / 5.2) % 1.0
seamm = np.exp(-((ph - 0.5) / 0.09) ** 2)
alb *= (1 - 0.45 * seamm)[..., None]
hoop = np.zeros_like(s, bool)
for c, w in ((8, 9), (31, 7), (56, 7), (84, 7), (108, 7)):
    hoop |= np.abs(s - c) < w / 2 + 0.6
alb = np.where(hoop[..., None], alb * np.array([0.82, 0.84, 0.92]) * (1 + 0.1 * ti), alb)
rust = np.clip(nz2 * 0.9 + 0.5 * nz3 - 0.35, 0, 1)
alb = alb * (1 - 0.45 * rust[..., None]) + rust[..., None] * 0.45 * np.array([120, 66, 36.0])
soot = np.clip((s - (L - 30)) / 30, 0, 1) * 0.35
alb *= (1 - soot)[..., None]
f.put(body, hgt, np.clip(alb, 0, 255) / 255, rough=0.55 + 0.25 * np.clip(nz3, -1, 1) * 0.5 + 0.1 * rust, metal=0.9)

# rivets on the hoops: a row of domed heads
for c in (8, 31, 56, 84, 108):
    for th in np.radians(np.arange(-72, 73, 24)):
        rv = (R0 + 1.7 + np.clip((-c + 30) / 160, 0, 1) * 4.5) * np.sin(th)
        d2 = (s - c) ** 2 + (v - rv) ** 2
        rv_m = d2 <= 1.15 ** 2
        zz = Z0 + np.sqrt(np.clip(rr ** 2 - v ** 2, 0, None)) + 1.1 * np.sqrt(np.clip(1 - d2 / 1.15 ** 2, 0, 1))
        f.put(rv_m & body, zz, np.array([70, 66, 64]) / 255.0, rough=0.35, metal=1.0)

# ---------------- muzzle face: an oval seen from above, dark open bore
rm = R0 + 3.3
k = 0.30
face = ((s - L) / (k * rm)) ** 2 + (v / rm) ** 2 <= 1
f.put(face, Z0 + rm * 0.9 + (L - s) * 0.5 - 1, np.array([46, 43, 42]) / 255.0, rough=0.85, metal=0.5)
bore = ((s - L) / (k * rm * 0.88)) ** 2 + (v / (rm * 0.88)) ** 2 <= 1
depth = np.clip(1 - (((s - L) / (k * rm * 0.8)) ** 2 + (v / (rm * 0.8)) ** 2), 0, 1)
bal = np.array([6, 6, 7]) / 255.0 + np.dstack([np.clip(1 - depth, 0, 1) * 0.12] * 3) * np.array([0.9, 0.85, 0.8])
f.put(bore, Z0 + rm * 0.9 - 4 + (L - s) * 0.5 - 2, bal, rough=0.9, metal=0.1)
lipring = face & ~((((s - L) / (k * rm * 0.89)) ** 2 + (v / (rm * 0.89)) ** 2) <= 1) & (((s - L) / (k * rm * 0.80)) ** 2 + (v / (rm * 0.80)) ** 2 > 1)

# ---------------- breech block and trunnion cheeks (the heavy iron at the back)
def blk(smin, smax, vmin, vmax, ch=3.0):
    # a chamfered box in (s,v) space with a flat top
    ds = np.minimum(s - smin, smax - s); dv = np.minimum(v - vmin, vmax - v)
    m = (ds >= 0) & (dv >= 0)
    e = np.minimum(ds, dv)
    return m, np.clip(e / ch, 0, 1)
m1, e1 = blk(-18, 14, -R0 - 5, R0 + 5, 4.0)             # breech plate wrapping the base
f.put(m1, Z0 + 20 + 7 * e1 + 2.5 * np.sqrt(np.clip(1 - (v / (R0 + 5)) ** 2, 0, 1)),
      np.clip(np.array([78, 74, 74.0]) * (0.85 + 0.25 * ti + 0.08 * nz1[..., None]), 0, 255) / 255, rough=0.5, metal=0.9)
m2, e2 = blk(-14, 10, -R0 - 3, -R0 + 14, 2.5)             # the lower cheek the trunnion sits in
# trunnion cap at the pivot: a big round iron end cap with a bolt and a ring of studs
cap = f.disc(P[0], P[1], 8.0)
zc = Z0 + 34 + 2 * np.sqrt(np.clip(1 - ((f.X - P[0]) ** 2 + (f.Y - P[1]) ** 2) / 64.0, 0, 1))
f.put(cap, zc, np.array([60, 57, 56]) / 255.0, rough=0.4, metal=1.0)
f.put(f.disc(P[0], P[1], 3.2), zc + 1.8, np.array([40, 38, 38]) / 255.0, rough=0.35, metal=1.0)
for a_ in np.radians(np.arange(0, 360, 60)):
    f.put(f.disc(P[0] + 5.7 * np.cos(a_), P[1] + 5.7 * np.sin(a_), 0.9), zc + 1.5, np.array([95, 92, 90]) / 255.0, rough=0.3, metal=1.0)

# ---------------- lifting lugs (dolphin loops) on the top of the barrel, a pair at s=50
for sc in (44, 74):
    sl = np.abs(s - sc) < 1.4
    lug = sl & (v > R0 - 1) & (v < R0 + 7)
    arch = (np.abs(s - sc) < 4.0) & (np.abs((v - (R0 + 2.5)) - 0) < 4.5) & ~((np.abs(s - sc) < 2.3) & (np.abs(v - (R0 + 2.5)) < 3.2))
    for mk in (lug, arch & (v > R0 - 1)):
        f.put(mk, Z0 + 20 + (np.zeros_like(s)), np.array([58, 55, 55]) / 255.0, rough=0.4, metal=1.0)

# ---------------- light it
f.shade(light=(-0.50, -0.55, 0.68), shadow_k=0.5, ao_k=1.0, bloom_k=0.5, edge_k=0.5, env_k=0.95)
f.save(OUT, preview='/tmp/mallet_new_preview.png')

# preview together with the carriage layer in front, on a dark wood backdrop
car = Image.open('CANNON_ART_mallet_c.png').convert('RGBA')
bar = Image.open(OUT).convert('RGBA')
bg = Image.new('RGBA', (220, 185), (70, 48, 36, 255)); bg.alpha_composite(bar); bg.alpha_composite(car)
bg.resize((660, 555), Image.LANCZOS).save('/tmp/mallet_new_comp.png')
print('ok')
