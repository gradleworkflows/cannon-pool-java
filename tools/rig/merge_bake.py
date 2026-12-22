"""Puts a bake of an Animator export (bake_custom.js output) into the game's art.
usage: python3 tools/rig/merge_bake.py anims.json bakedir [res/art]
Each animation replaces the game action it 'plays as' (two-handed ones get the t_ prefix; a name containing 'finisher' becomes t_finisher).
Frames are trimmed to their alpha box and written as 256-colour-friendly PNGs (run tools/shrink.py afterwards); each frame keeps its time `t`
so animations with uneven frame spacing play at the right speed."""
import json, os, sys
from PIL import Image
src, bake = sys.argv[1], sys.argv[2]; art = sys.argv[3] if len(sys.argv) > 3 else 'res/art'
lib = json.load(open(src))['animations']; os.chdir(art)
def target(a):
    n = a['name']; base = 'finisher' if 'finisher' in n.lower() else a.get('playsAs', 'new')
    return ('t_' if a.get('twoHanded') else '') + base if base != 'sit' else 'sit'
def trim(srcf, dst, f, ax0, gy):
    im = Image.open(srcf).convert('RGBA'); bb = im.split()[3].getbbox(); im.crop(bb).save(dst, optimize=True)
    e = dict(w=bb[2]-bb[0], h=bb[3]-bb[1], ax=ax0-bb[0], ay=gy-bb[1], hx=round(f['hx']-bb[0], 1), hy=round(f['hy']-bb[1], 1), wang=round(f.get('wang') or 60, 1))
    if f.get('t') is not None: e['t'] = f['t']
    return e
def purge(d, pre):
    for k in [k for k in d if k.startswith(pre + '_') and k[len(pre)+1:].isdigit()]: d.pop(k)
BW = float(os.environ.get('BAKE_W', 300)); cj = json.load(open('captain/captain.json')); fr = cj['frames']; cnt = cj['rig']['counts']; cc = json.load(open('chars/chars.json')); n = 0
for a in lib:
    import re; nm = re.sub(r'[^A-Za-z0-9]+', '_', a['name']); act = target(a)
    mc = json.load(open(f'{bake}/cap/meta.json'))
    key = nm
    cnt[act] = len(mc[key]); cc['counts'][act] = len(mc[key]); purge(fr, act)
    for i, f in enumerate(mc[key]):
        k = f'{act}_{i:02d}'; e = trim(f'{bake}/cap/{key}_{i:02d}.png', f'captain/rig/{k}.png', f, BW / 2, 377); e['file'] = f'captain/rig/{k}.png'; fr[k] = e; n += 1
    for cid, v in cc['chars'].items():
        m = json.load(open(f'{bake}/{cid}/meta.json'))[key]; purge(v['frames'], act)
        for i, f in enumerate(m):
            k = f'{act}_{i:02d}'; e = trim(f'{bake}/{cid}/{key}_{i:02d}.png', f'chars/{cid}/{k}.png', f, BW / 4, 188); e['file'] = f'chars/{cid}/{k}.png'; v['frames'][k] = e; n += 1
json.dump(cj, open('captain/captain.json', 'w')); json.dump(cc, open('chars/chars.json', 'w')); print(n, 'frames merged')
