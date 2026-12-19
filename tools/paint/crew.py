import cv2, json, numpy as np, os
from bodymix import *
R = json.load(open('../../res/art/ragparts.json')); ART = '../../res/art/'
HEAD_BASE = {**{'b2_' + k: 'cap' for k in ['old','medium','long','fork','vlong','point','short','braid','fork2','vlong2']}, 'red_lad': 'ch3', 'dark_heavy': 'ch0', 'old_scar': 'ch4', 'brown_rag': 'ch6', 'blond_lad': 'ch7', 'black_beard': 'cap', 'red_rag_dirty': 'ch5', 'yellow_rag': 'ch2'}
def part(rig, p): return cv2.imread(ART + R[rig]['parts'][p]['file'], -1), (R[rig]['parts'][p]['pvx'], R[rig]['parts'][p]['pvy'])
def blit(c, im, x, y):
    H, W = c.shape[:2]; h, w = im.shape[:2]; x, y = int(round(x)), int(round(y)); x0, y0, x1, y1 = max(x, 0), max(y, 0), min(x + w, W), min(y + h, H)
    if x1 <= x0 or y1 <= y0: return
    s = im[y0 - y:y1 - y, x0 - x:x1 - x]; a = s[..., 3:] / 255.; c[y0:y1, x0:x1] = (s[..., :3] * a + c[y0:y1, x0:x1] * (1 - a)).astype(np.uint8)
def build(body, head_file=None, vest=None, sash=None, pants=None, wear_n=0, seed=1, shirt=None):
    """body: rig id for limbs/torso/layout. head_file: png in /tmp/paint/heads (None: body's own head)."""
    L = R[body]['layout']; P = {}
    for p in ['head', 'torso', 'arm', 'thigh_a', 'boot_a', 'thigh_b', 'boot_b']: P[p] = part(body, p)
    t = P['torso'][0]
    if vest: t = recolor(t, *vest[:3], smin=(vest[3] if len(vest) > 3 else None), piece=body, layer='vest')
    if sash: t = recolor(t, *sash[:3], smin=(sash[3] if len(sash) > 3 else None), piece=body, layer='sash')
    if shirt: t = dye_shirt(t, *shirt)
    if wear_n: t = wear(t, wear_n, seed)
    P['torso'] = (t, P['torso'][1])
    if pants:
        for k in ('thigh_a', 'thigh_b'): P[k] = (recolor(P[k][0], *pants), P[k][1])
    if head_file:
        im = cv2.imread('/tmp/paint/heads/%s.png' % head_file, -1); P['head'] = (im, part(HEAD_BASE[head_file], 'head')[1])
    return P, L
def draw(P, L, c, ox, oy):
    def put(name, key, lay):
        im, (px, py) = P[name]; pv = L[lay]['pv']; blit(c, im, pv[0] - px + ox, pv[1] - py + oy)
    put('arm', 'arm', 'armF'); put('thigh_b', 'x', 'thighF'); put('boot_b', 'x', 'bootF'); put('thigh_a', 'x', 'thighN'); put('boot_a', 'x', 'bootN'); put('torso', 'x', 'torso'); put('head', 'x', 'head'); put('arm', 'arm', 'armN')
