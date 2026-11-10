"""check_export.py DIR : checks a mapwright export (world json, tiles json, land/regions/danger images) the way the game will read it."""
import sys, json, glob, collections
import numpy as np
from PIL import Image
from scipy import ndimage as ndi
d = sys.argv[1] if len(sys.argv) > 1 else '.'
f = lambda pat: glob.glob(d + '/' + pat)[0]
W = json.load(open(f('*-world.json'))); T = json.load(open(f('*-tiles-*.json')))
L = np.array(Image.open(f('*land-mask*.png')).convert('L')) > 127
R = np.array(Image.open(f('*regions*.png')).convert('RGB')); D = np.array(Image.open(f('*danger*.png')).convert('L'))
bad = 0
def fail(m):
    global bad; bad += 1; print('FAIL', m)
hx = lambda h: tuple(int(h[i:i + 2], 16) for i in (1, 3, 5))
if (L.shape[1], L.shape[0]) != (W['chart']['width'], W['chart']['height']): fail('layer size differs from chart size')
ds = ndi.distance_transform_edt(L); dl = ndi.distance_transform_edt(~L)
col = {s['name']: hx(s['color']) for s in W['seas']}; names = set(col)
for p in W['ports']:
    x, y, dk = p['x'], p['y'], p['dock']
    if not (L[y, x] and ds[y, x] <= 10): fail('port not on the coast: ' + p['name'])
    if L[dk['y'], dk['x']] or dl[dk['y'], dk['x']] > 10: fail('dock not in water at the coast: ' + p['name'])
    if tuple(R[dk['y'], dk['x']]) != col[p['sea']]: fail('dock is not in its sea: ' + p['name'])
for s in W['seas']:
    w = s['water']
    if L[w['y'], w['x']] or tuple(R[w['y'], w['x']]) != col[s['name']]: fail('sea anchor not in its own water: ' + s['name'])
sc = {tuple(sorted(e)) for e in W['seaConnections']}; ct = {tuple(sorted((s['name'], o))) for s in W['seas'] for o in s['connectsTo']}
if sc != ct: fail('seaConnections differs from connectsTo')
g = collections.defaultdict(set)
for a, b in sc: g[a].add(b); g[b].add(a)
seen = {W['seas'][0]['name']}; st = list(seen)
while st:
    u = st.pop()
    for v in g[u]:
        if v not in seen: seen.add(v); st.append(v)
if seen != names: fail('seas not reachable by water: %s' % (names - seen))
if len({l['name'] for l in W['lands']}) != len(W['lands']) or not all('id' in l for l in W['lands']): fail('land names must be unique and have ids')
t = T['terrain']
if len(t) != T['height'] or any(len(r) != T['width'] for r in t) or len(T['elevationMeters']) != T['width'] * T['height']: fail('tiles shape wrong')
print('ALL OK' if not bad else '%d problem(s)' % bad)
