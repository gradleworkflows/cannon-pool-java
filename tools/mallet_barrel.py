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
Pa = P + 20.0 * n                                     # the bore axis runs 20 px above the pivot: the flange sits on the bearing
dx, dy = f.X - Pa[0], f.Y - Pa[1]
s = dx * u[0] + dy * u[1]                           # along the bore from the pivot
v = dx * n[0] + dy * n[1]                           # across the bore, + = lit upper side
L = 114.0                                            # muzzle face at s=L
iron = 'res_tmp'
T = 'METAL_wrought.png'; T2 = 'METAL_iron.png'
tx = f.tex(T, 0.9); tx = tx.mean(2)[..., None] / 87.0          # wrought texture as brightness
ti = f.tex(T2, 0.8).mean(2)[..., None] / 78.0
nz1 = f.noise(1.2, 3); nz2 = f.noise(6, 4); nz3 = f.noise(0.5, 5)

# ---------------- barrel: the real one (Fort Nelson photos) is a smooth, matte blue-black tapered shell:
# narrow at the breech, wide at the muzzle, a thick muzzle collar, a few flat axial straps, no hoops, no rivets
Rb, Rm = 20.0, 26.5
def radius(s):
    t = np.clip((s + 6) / (L - 10 + 6), 0, 1)
    r = Rb + (Rm - Rb) * t ** 0.9
    col = np.clip((s - (L - 11)) / 2.0, 0, 1)                       # muzzle collar: a fat ring, chamfered on the inside
    r = r + 2.6 * col * (s <= L) - 0.5 * ((s > L - 11) & (s < L - 8))
    for c in (30, 58, 88):                                          # the plate joints running round the shell
        r -= 0.45 * np.exp(-((s - c) / 0.7) ** 2)
    r += 2.0 * np.clip((s - (L - 8)) / 2.0, 0, 1) * (s <= L)       # the muzzle flange is thicker than the shell
    return r

r = radius(s)
rb = 11.0
dome = np.where(s < -6, np.sqrt(np.clip(1 - ((s + 6) / rb) ** 2, 0, 1)), 1.0)
rr = r * dome
body = (np.abs(v) <= rr) & (s >= -6 - rb) & (s <= L)
Z0 = 16.0
hgt = Z0 + np.sqrt(np.clip(rr ** 2 - v ** 2, 0, None))
# two flat axial straps along the shell (as on the real mortar): thin raised strips at fixed angles
for th0, w in ((-0.66, 2.1), (-0.22, 2.1), (0.24, 2.4), (0.64, 2.4)):
    vs = rr * th0
    strap = (np.abs(v - vs) < w) & (s > 6) & (s < L - 8)
    hgt = hgt + 1.1 * strap
alb = np.array([54, 59, 70.0]) * (0.86 + 0.22 * tx + 0.08 * nz1[..., None] + 0.05 * nz3[..., None])
rust = np.clip(nz2 * 0.9 + 0.5 * nz3 - 0.55, 0, 1)
alb = alb * (1 - 0.3 * rust[..., None]) + rust[..., None] * 0.3 * np.array([90, 60, 40.0])
f.put(body, hgt, np.clip(alb, 0, 255) / 255, rough=0.72 + 0.12 * np.clip(nz3, -1, 1) * 0.5, metal=0.55)

for vv in (-0.8, -0.35, 0.1, 0.55, 0.9):
    d2 = (s - (L - 4.0)) ** 2 + (v - vv * (Rm + 3)) ** 2
    st = d2 <= 1.7 ** 2
    zz = hgt + 1.3 * np.sqrt(np.clip(1 - d2 / 1.7 ** 2, 0, 1))
    f.put(st & body, zz, np.array([48, 50, 56]) / 255.0, rough=0.4, metal=1.0)

# ---------------- muzzle face: an oval seen from above, dark open bore
rm = Rm + 2.6
k = 0.30
face = ((s - L) / (k * rm)) ** 2 + (v / rm) ** 2 <= 1
f.put(face, Z0 + rm * 0.9 + (L - s) * 0.5 - 1, np.array([30, 32, 38]) / 255.0, rough=0.8, metal=0.5)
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
m1, e1 = blk(-5, 6, -Rb - 9, Rb + 9, 2.5)             # breech plate wrapping the base
f.put(m1, Z0 + 21 + 4 * e1 + 1.2 * np.sqrt(np.clip(1 - (v / (Rb + 9)) ** 2, 0, 1)),
      np.clip(np.array([52, 55, 62.0]) * (0.85 + 0.25 * ti + 0.08 * nz1[..., None]), 0, 255) / 255, rough=0.5, metal=0.9)
m2 = None             # the lower cheek the trunnion sits in
for vv in np.linspace(-Rb - 5.5, Rb + 5.5, 9):         # the slots round the flange edge
    f.paint(m1 & (np.abs(s - 0.5) < 3.0) & (np.abs(v - vv) < 1.1), np.array([14, 15, 18]) / 255.0, 0.85)
# trunnion cap at the pivot: a big round iron end cap with a bolt and a ring of studs
cap = f.disc(P[0], P[1], 8.0)
zc = Z0 + 34 + 2 * np.sqrt(np.clip(1 - ((f.X - P[0]) ** 2 + (f.Y - P[1]) ** 2) / 64.0, 0, 1))
f.put(cap, zc, np.array([60, 57, 56]) / 255.0, rough=0.4, metal=1.0)
f.put(f.disc(P[0], P[1], 3.2), zc + 1.8, np.array([40, 38, 38]) / 255.0, rough=0.35, metal=1.0)
for a_ in np.radians(np.arange(0, 360, 60)):
    f.put(f.disc(P[0] + 5.7 * np.cos(a_), P[1] + 5.7 * np.sin(a_), 0.9), zc + 1.5, np.array([95, 92, 90]) / 255.0, rough=0.3, metal=1.0)

# ---------------- light it
f.shade(light=(-0.50, -0.55, 0.68), shadow_k=0.5, ao_k=1.0, bloom_k=0.5, edge_k=0.5, env_k=1.25)
f.save(OUT, preview='/tmp/mallet_new_preview.png')

# preview together with the carriage layer in front, on a dark wood backdrop
car = Image.open('CANNON_ART_mallet_c.png').convert('RGBA')
bar = Image.open(OUT).convert('RGBA')
bg = Image.new('RGBA', (220, 185), (70, 48, 36, 255)); bg.alpha_composite(bar); bg.alpha_composite(car)
bg.resize((660, 555), Image.LANCZOS).save('/tmp/mallet_new_comp.png')
print('ok')
