"""Bake the sea creatures into game sprite atlases: for every species one PNG with rows of frames (a swim cycle with the mouth shut, and for the biters the same cycle with the mouth open),
made by the real puppet rigs, scaled to the size the animal has in the game, cropped, with the nose (where the game's head point goes) measured in every frame.
   python3 tools/bake_animals.py [species ...]          -> res/art/animals/baked/<species>.png and res/art/animals/animals.json
The lengths here are the lengths in cp/Creatures.java (Sp.len): keep the two tables the same (CreaturesT checks it)."""
import sys, os, json, math, numpy as np
from PIL import Image
sys.path.insert(0, 'tools')
OUT = 'res/art/animals'; os.makedirs(f'{OUT}/baked', exist_ok=True)
F = 12; sn = lambda p: math.sin(2 * math.pi * p)
# species -> (game length px, bake factor: how much smaller than the game size the picture is stored (the game draws it bigger), frames per cycle)
M = 24.6      # px per metre in the game (a sailor is 43 px = 1.75 m); real lengths in metres below, the same as cp/Creatures.java
LEN_M = {'clown': 0.11, 'butterfly': 0.18, 'angel': 0.28, 'lion': 0.33, 'grouper': 1.8, 'tuna': 2.2, 'shark0': 5.0, 'shark1': 3.2, 'shark2': 3.0, 'shark3': 3.8, 'shark4': 4.2,
         'leviathan_a': 150, 'leviathan_b': 130, 'colossus': 1000}
for i, m in enumerate([11, 12, 13, 14, 16, 18]): LEN_M[f'whale{i}'] = m
for i, m in enumerate([13, 14, 14.5, 15, 16]): LEN_M[f'humpback{i}'] = m
for i, m in enumerate([4, 4.3, 4.6, 5, 5.5]): LEN_M[f'beluga{i}'] = m
for i, m in enumerate([4, 4.2, 4.5, 4.8, 5]): LEN_M[f'narwhal{i}'] = m
LEN = {k: v * M for k, v in LEN_M.items()}
BAKE = {'leviathan_a': 0.3, 'leviathan_b': 0.3, 'colossus': 0.075, 'clown': 4.0, 'butterfly': 3.0, 'angel': 2.5, 'lion': 2.0}
NF = {'colossus': 8, 'leviathan_a': 10, 'leviathan_b': 10}

def sets_of(name):
    """{set name: [PIL frames]} from the species' rig"""
    ph = lambda n: [f / n for f in range(n)]
    n = NF.get(name, F)
    if name in ('clown', 'butterfly', 'angel', 'lion', 'grouper', 'tuna'):
        import fish_rig as R; P = R.parts_of(name); ln = name == 'lion'
        return dict(swim=[R.frame(P, 1 + 0.2 * sn(p), 1.0, 1 + 0.25 * sn(p + 0.25), 1.0, 0.15 * sn(p + 0.25), R.mane_pose(vx=0.4, turb=0.0) if ln else None, p) for p in ph(n)])
    if name.startswith('shark'):
        import shark_rig as R; k = int(name[5:]); P = R.parts_of(k)
        return {'swim': [R.frame(P, p, 0.0, sn(p), 1.0, 1.0 + 0.2 * sn(p)) for p in ph(n)], 'open': [R.frame(P, p, 1.0, sn(p), 1.0, 1.0 + 0.2 * sn(p)) for p in ph(n)]}
    if name.startswith('whale'):
        import whale_rig as R; k = int(name[5:]); spr = R.whale_of('tools/whale_sheet.png', k); body, jaw, flip, hinge, froot = R.parts_of(spr, k); mid = R.spine(np.array(spr)[..., 3] > 20); P = (body, jaw, flip, hinge, froot, mid)
        return dict(swim=[R.frame(P, p, 0.0, sn(p - 0.25)) for p in ph(n)])
    if name.startswith('humpback'):
        import humpback_rig as R; k = int(name[8:]); body, jaw, flip, hinge, froot, top, band, cols, xr_, hole = R.parts_of(k); mid = R.spine(body[..., 3] > 60); P = (body, jaw, flip, hinge, froot, top, band, cols, xr_, hole, mid)
        return {'swim': [R.frame(P, p, 0.0, sn(p - 0.25)) for p in ph(n)], 'open': [R.frame(P, p, 1.0, sn(p - 0.25)) for p in ph(n)]}
    if name.startswith('beluga') or name.startswith('narwhal'):
        import beluga_rig as B, narwhal_rig as N; R = B if name.startswith('beluga') else N; k = int(name[6:] if name.startswith('beluga') else name[7:])
        body, jaw, flip, hinge, froot, top, ext, below, xh = R.parts_of(k)
        if R is B: mid = R.spine(body[..., 3] > 60)
        else: a = body[..., 3] > 60; a[:, xh - 5:] = False; mid = R.spine(a)
        P = (body, jaw, flip, hinge, froot, top, ext, below, xh, mid)
        return dict(swim=[R.frame(P, p, 0.0, sn(p - 0.25)) for p in ph(n)])
    if name.startswith('leviathan'):
        import leviathan_rig as R; P = R.parts_of(name[10:])
        return {'swim': [R.frame(P, p, -1.0, 0.10) for p in ph(n)], 'open': [R.frame(P, p, 0.3, 0.10) for p in ph(n)]}
    if name == 'colossus':
        import colossus_rig as R; P = R.parts()
        return {'swim': [R.frame(P, p, -1.0, 0.10) for p in ph(n)], 'open': [R.frame(P, p, 0.8, 0.10) for p in ph(n)]}
    raise SystemExit('no rig for ' + name)

def bake(name):
    sets = sets_of(name); L = LEN[name]; q = BAKE.get(name, 1.0)
    a0 = np.array(sets['swim'][0])[..., 3] > 30; ys, xs = np.where(a0); w0 = xs.max() - xs.min() + 1; sc = L * q / w0          # the swim picture's width becomes the game length (times the bake factor)
    boxes = []
    for fr in sets.values():
        for im in fr: ys, xs = np.where(np.array(im)[..., 3] > 12); boxes.append((xs.min(), ys.min(), xs.max() + 1, ys.max() + 1))
    X0, Y0, X1, Y1 = min(b[0] for b in boxes), min(b[1] for b in boxes), max(b[2] for b in boxes), max(b[3] for b in boxes)
    cw, ch = int(math.ceil((X1 - X0) * sc)) + 4, int(math.ceil((Y1 - Y0) * sc)) + 4; cols = max(1, min(max(len(f) for f in sets.values()), 4096 // cw)); rows = 0; info = {}; frames = []
    for k, fr in sets.items(): info[k] = dict(row=rows, n=len(fr)); rows += int(math.ceil(len(fr) / cols))
    atlas = Image.new('RGBA', (cols * cw, rows * ch), (0, 0, 0, 0)); nose = {}
    for k, fr in sets.items():
        nose[k] = []
        for i, im in enumerate(fr):
            c = im.crop((X0, Y0, X1, Y1)).resize((int(round((X1 - X0) * sc)), int(round((Y1 - Y0) * sc))), Image.LANCZOS); r = info[k]['row'] + i // cols; col = i % cols
            atlas.paste(c, (col * cw + 2, r * ch + 2)); a = np.array(c)[..., 3] > 40; ys, xs = np.where(a); xr = xs.max(); sel = xs > xr - max(2, int(0.01 * c.size[0])); nose[k].append([int(xr + 2), int(round(ys[sel].mean() + 2))])
    pq = atlas.quantize(64, method=Image.FASTOCTREE, dither=Image.Dither.NONE)
    pq.save(f'{OUT}/baked/{name}.png', optimize=True)
    return dict(file=f'animals/baked/{name}.png', w=atlas.size[0], h=atlas.size[1], cw=cw, ch=ch, cols=cols, mag=round(1.0 / q, 4), len=LEN[name], sets=info, nose=nose)

if __name__ == '__main__':
    names = sys.argv[1:] or list(LEN); J = json.load(open(f'{OUT}/animals.json')) if os.path.exists(f'{OUT}/animals.json') else {}
    for n in names:
        J[n] = bake(n); print(n, J[n]['w'], J[n]['h'], os.path.getsize(f'{OUT}/baked/{n}.png') // 1024, 'KB', flush=True)
        json.dump(J, open(f'{OUT}/animals.json', 'w'))
