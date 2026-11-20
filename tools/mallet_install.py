# installs the Mallet's mortar made from the user's drawings: builds the lit layers, copies them over CANNON_ART_mallet(.c).png and rewrites the index.json entries
# (run from res/art: python3 ../../tools/mallet_install.py). Anchors come from the drawing: the barrel turns about the hinge ball (P), its axis comes from the ring and collar.
import sys, re, shutil, numpy as np, scipy.ndimage as ndi
sys.path.insert(0, '../../tools')
import mallet_build as mb

mb.render(['barrel'], 'wip/mallet_barrel_new.png')
mb.render(['carriage', 'hinge'], 'wip/mallet_carriage_new.png')
rgb, al, ln, ir = mb.load('barrel.png'); mask = al > 0.5
SS = 4; H, W = mask.shape
dt = ndi.distance_transform_edt(mask); yy, xx = np.mgrid[0:H, 0:W]
reg = (yy > 590) & (xx > W - 600) & (xx < W - 400)
i = np.argmax(np.where(reg, dt, 0)); by_, bx_ = divmod(i, W); P = np.array([bx_ / SS, by_ / SS])         # centre of the hinge ball
light = (rgb.mean(2) > 58) & mask
lab, n = ndi.label(ndi.binary_opening(light, iterations=16))
comps = []
for k in range(1, n + 1):
    ys, xs = np.nonzero(lab == k)
    if len(ys) > 700: comps.append((k, xs.mean() / SS, ys.mean() / SS))
ring = max(comps, key=lambda c: c[2]); col = min(comps, key=lambda c: c[2])
c1 = np.array(ring[1:]); c2 = np.array(col[1:]); u = (c2 - c1) / np.linalg.norm(c2 - c1)
S = (xx / SS - c1[0]) * u[0] + (yy / SS - c1[1]) * u[1]
mouth = c1 + u * S[lab == col[0]].max()
L = 136.0
m = P + L * u
bot = (np.nonzero(mb.load('carriage.png')[1] > 0.5)[0].max() + 1) / SS
print('pivot', P, 'axis', u, 'mouth', mouth, 'muzzle point', m, 'bottom', bot)

def block(key, d):
    return '  "%s": {\n' % key + ',\n'.join('   "%s": %s' % (k, v if isinstance(v, str) else repr(round(float(v), 4))) for k, v in d.items()) + '\n  }'

barrel = dict(w=mb.W, h=mb.H, px=P[0], py=P[1], mx=m[0], my=m[1], bot=bot, bx=P[0], by=P[1], file='"CANNON_ART_mallet.png"', vmx=mouth[0], vmy=mouth[1], vax=u[0], vay=u[1])
carr = dict(w=mb.W, h=mb.H, px=P[0], py=P[1], mx=m[0], my=m[1], bot=bot, file='"CANNON_ART_mallet_c.png"')
barrel['w'] = str(mb.W); barrel['h'] = str(mb.H); carr['w'] = str(mb.W); carr['h'] = str(mb.H)
txt = open('index.json').read()
for key, d in (('mallet', barrel), ('mallet_c', carr)):
    mm = re.search(r'  "%s": \{.*?\n  \}' % key, txt, re.S)
    txt = txt[:mm.start()] + block(key, d) + txt[mm.end():]
open('index.json', 'w').write(txt)
for old, new in (('CANNON_ART_mallet.png', 'wip/mallet_barrel_new.png'), ('CANNON_ART_mallet_c.png', 'wip/mallet_carriage_new.png')):
    shutil.copy(old, 'wip/old_' + old)
    shutil.copy(new, old)
print('installed')
