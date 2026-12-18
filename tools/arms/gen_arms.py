import sys, json, shutil, os
sys.path.insert(0, 'tools/arms')
from arms_data import D
from PIL import Image
SRC = 'tools/arms/src_sprites'; RES = 'res/art'
def aset(lock, cls, i):
    if cls == 'revolver' or i == 'pistol_11': return 'revolver'
    if cls == 'blunderbuss': return 'blunderbuss'
    if lock == 'wheellock': return 'wheellock'
    if lock in ('snaphance', 'miquelet'): return 'snaplock'
    if lock == 'percussion': return 'percussion'
    return 'flintlock_pistol' if cls == 'pistol' else 'flintlock_musket'

def anchors(im, cls, i):
    """where the moving parts are on the (stock-left, muzzle-right) picture, as fractions of its width and height:
    mz muzzle, ck tip of the cock or hammer, pn the pan or nipple, bb the underside of the barrel (the ramrod runs there), bt barrel half-thickness"""
    al = np.array(im)[:, :, 3] > 90; H, W = al.shape
    cols = np.where(al.any(0))[0]; x1 = cols.max()
    # muzzle: the right end of the main barrel (ignore a thin bayonet or sight: take the last column that is at least 40% as tall as the barrel body)
    body = np.array([al[:, x].sum() for x in range(W)]); ref = np.median(body[int(W * .75):int(W * .9)]) if W > 10 else 1
    xm = x1
    while xm > 0 and body[xm] < 0.45 * ref: xm -= 1
    ys = np.where(al[:, max(0, xm - 3)])[0]; ym = (ys.min() + ys.max()) / 2; th = (ys.max() - ys.min()) / 2
    # cock: the highest point in the first half (the cock stands above the lock)
    lo, hi = (int(W * .08), int(W * .62)) if cls in ('pistol', 'revolver') else (int(W * .05), int(W * .40))
    top = [(np.where(al[:, x])[0].min(), x) for x in range(lo, hi) if al[:, x].any()]
    yc, xc = min(top)
    # pan: a little in front of the cock, on top of the barrel there
    xp = min(W - 1, xc + int(W * (.035 if cls in ('pistol', 'revolver') else .018)))
    colp = np.where(al[:, xp])[0]; yp = max(colp.min(), min(colp.max(), ym - th)) if len(colp) else ym - th
    xb = int(W * .8); colb = np.where(al[:, xb])[0]; yb = colb.max() if len(colb) else ym + th
    return dict(mz=[round(xm / W, 4), round(ym / H, 4)], ck=[round(xc / W, 4), round(yc / H, 4)], pn=[round(xp / W, 4), round(float(yp) / H, 4)], bb=round(yb / H, 4), bt=round(th / H, 4))
# the automatic search for the muzzle, cock and pan is wrong for these: the bayonet blade is not the barrel; the long gun's lock is in the middle of the gun, under a brass block
OVR = {'long_gun_25': dict(mz=[0.833, 0.145], bt=0.04), 'long_gun_33': dict(ck=[0.552, 0.02], pn=[0.566, 0.20])}
INV = set()
MIS = {'flintlock': 12, 'snaphance': 10, 'miquelet': 9, 'wheellock': 8, 'percussion': 4, 'revolver': 3}
import statistics
MEDB = {c: statistics.median([v[6] for v in D.values() if v[2] == c]) for c in {v[2] for v in D.values()}}
MEDK = {c: statistics.median([v[8] for v in D.values() if v[2] == c]) for c in {v[2] for v in D.values()}}
out = []
for i, (name, lock, cls, date, org, L, B, bore, kg, est, hist) in D.items():
    s = aset(lock, cls, i)
    rng = {'pistol': 22, 'revolver': 25, 'carbine': 45, 'musket': 65, 'fowling': 60, 'rifle': 150, 'blunderbuss': 16}[cls]
    if cls == 'rifle' and bore > .6: rng = 90
    if cls == 'rifle' and 'Hall' in name: rng = 130
    acc = {'pistol': 3, 'revolver': 3, 'carbine': 4, 'musket': 4, 'fowling': 5, 'rifle': 8, 'blunderbuss': 1}[cls]
    if cls in ('pistol',) and B > 35: acc = 4
    rel = {'flintlock_pistol': 16, 'flintlock_musket': 20, 'wheellock': 35, 'snaplock': 24, 'percussion': 14, 'revolver': 45, 'blunderbuss': 22}[s]
    shots, gap = 1, 0.0
    if cls == 'rifle' and lock != 'percussion' and 'Hall' not in name and 'Ferguson' not in name: rel = 30
    if 'Kentucky' in name: rel = 35
    if 'Ferguson' in name: rel = 8
    if 'Hall' in name: rel = 7
    if i == 'pistol_10': shots, gap, rel = 6, 3.0, 40
    if i == 'pistol_11': shots, gap, rel = 4, 2.5, 45
    if i == 'long_gun_33': shots, gap, rel = 11, 1.5, 60
    if i == 'pistol_26': shots, gap, rel = 5, 1.3, 45
    # a longer barrel shoots farther and a heavier gun is slower to bring up and reload: every gun differs a little from its class
    if cls != 'blunderbuss': rng = round(rng * (0.8 + 0.4 * min(1.5, B / MEDB[cls])))
    rel = max(5, round(rel + (kg - MEDK[cls]) * 1.5)) if rel > 10 else rel
    dmg = max(10, round(bore * bore * 75))
    if cls == 'blunderbuss': dmg = 70
    mis = MIS['revolver' if s == 'revolver' else lock]
    if i in ('pistol_10', 'pistol_11'): mis = 15
    im = Image.open(f'{SRC}/{i}.png').convert('RGBA'); bb = im.getbbox(); im = im.crop(bb)
    import numpy as np
    al = np.array(im)[:, :, 3] > 40; cols = al.sum(0); n = len(cols); lw = cols[:n // 4].mean(); rw = cols[-(n // 4):].mean()
    if (rw > lw) != (i in INV): im = im.transpose(Image.FLIP_LEFT_RIGHT)
    shutil.copy(f'{SRC}/{i}.png', '/tmp/_x.png'); im.save(f'{RES}/ARM_{i}.png')
    out.append(dict(id=i, name=name, lock=lock, cls=cls, set=s, date=date, origin=org, lenCm=L, barrelCm=B, bore=bore, kg=kg, est=est, hist=hist,
        an={**anchors(im, cls, i), **OVR.get(i, {})}, rangeM=rng, dmg=dmg, acc=acc, reloadS=rel, shots=shots, gapS=gap, misfire=mis, pw=im.width, ph=im.height))
cls_order = {'pistol': 0, 'revolver': 0, 'carbine': 1, 'fowling': 1, 'musket': 2, 'rifle': 3, 'blunderbuss': 4}
out.sort(key=lambda r: (cls_order[r['cls']], r['id']))
json.dump(dict(items=out), open(f'{RES}/arms.json', 'w'), ensure_ascii=False, separators=(',', ':'))
idx = json.load(open(f'{RES}/index.json'))
import gen_fx
idx['GUI_ART'].update(gen_fx.build(RES))
for r in out: idx['GUI_ART']['arm_' + r['id']] = dict(w=r['pw'], h=r['ph'], file=f"ARM_{r['id']}.png")
json.dump(idx, open(f'{RES}/index.json', 'w'), indent=1, ensure_ascii=False)
print(len(out), sum(os.path.getsize(f'{RES}/ARM_{r["id"]}.png') for r in out)//1024, 'KB')
