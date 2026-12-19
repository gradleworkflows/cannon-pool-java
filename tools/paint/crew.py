import cv2, json, numpy as np, os
from bodymix import *
R = json.load(open('../../res/art/ragparts.json')); ART = '../../res/art/'
HEAD_BASE = {'b2_legend': 'ch0', **{'lc_%d' % i: b for i, b in enumerate(['ch0', 'ch4', 'cap', 'ch5', 'ch2', 'ch3', 'ch7', 'ch6'], 1)}, **{'b2_' + k: 'cap' for k in ['old','medium','long','fork','vlong','point','short','braid','fork2','vlong2']}, 'red_lad': 'ch3', 'dark_heavy': 'ch0', 'old_scar': 'ch4', 'brown_rag': 'ch6', 'blond_lad': 'ch7', 'black_beard': 'cap', 'red_rag_dirty': 'ch5', 'yellow_rag': 'ch2'}
BASE_H = {'cap': 77, 'ch4': 78, 'ch7': 72, 'ch2': 73, 'ch6': 74, 'ch3': 70, 'ch0': 70, 'ch5': 77}
def part(rig, p): return cv2.imread(ART + R[rig]['parts'][p]['file'], -1), (R[rig]['parts'][p]['pvx'], R[rig]['parts'][p]['pvy'])
def blit(c, im, x, y):
    H, W = c.shape[:2]; h, w = im.shape[:2]; x, y = int(round(x)), int(round(y)); x0, y0, x1, y1 = max(x, 0), max(y, 0), min(x + w, W), min(y + h, H)
    if x1 <= x0 or y1 <= y0: return
    s = im[y0 - y:y1 - y, x0 - x:x1 - x]; a = s[..., 3:] / 255.; c[y0:y1, x0:x1] = (s[..., :3] * a + c[y0:y1, x0:x1] * (1 - a)).astype(np.uint8)
def clean_islands(im, min_px=60):
    """drop little detached specks of alpha (stray pixels from cutting or from hanging hair)"""
    n, lab, st, _ = cv2.connectedComponentsWithStats((im[..., 3] > 12).astype(np.uint8), connectivity=8); out = im.copy()
    for i in range(1, n):
        if st[i, cv2.CC_STAT_AREA] < min_px: out[lab == i, 3] = 0
    return out
def fade_bottom(h, rows=10, y0=None):
    """the head's own collar is cut off softly, so the body's collar and neck show through (no hard seam)"""
    h = h.copy(); H = y0 or h.shape[0]; a = h[..., 3].astype(np.float32)
    for y in range(max(0, H - rows), H): a[y] *= (H - 1 - y) / rows
    h[..., 3] = a.astype(np.uint8); return h
def skin_px(im):
    hh = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2HSV).astype(np.float32); return (im[..., 3] > 200) & (hh[..., 0] < 22) & (hh[..., 1] > 70) & (hh[..., 2] > 70)
def match_neck(torso, head, y0):
    """move the skin of the torso's neck/chest toward the head's neck colour"""
    ph = head[y0 - 22:y0 - 8, 36:62]; sm = skin_px(ph)
    if sm.sum() < 20: return torso
    hc = cv2.cvtColor(ph[..., :3], cv2.COLOR_BGR2LAB).astype(np.float32)[sm].mean(0)
    H, W = torso.shape[:2]; reg = np.zeros((H, W), np.float32); cv2.fillPoly(reg, [(np.array([(.40, 0), (.82, 0), (.82, .24), (.66, .52), (.54, .30), (.42, .14)]) * [W, H]).astype(np.int32)], 1)
    top = torso[:int(H * .3)]; ts = skin_px(top)
    if ts.sum() < 20: return torso
    tc = cv2.cvtColor(top[..., :3], cv2.COLOR_BGR2LAB).astype(np.float32)[ts].mean(0)
    m = cv2.GaussianBlur(reg, (0, 0), 2) * skin_px(torso).astype(np.float32); lab = cv2.cvtColor(torso[..., :3], cv2.COLOR_BGR2LAB).astype(np.float32)
    lab += (hc - tc)[None, None, :] * m[..., None]
    return np.dstack([cv2.cvtColor(np.clip(lab, 0, 255).astype(np.uint8), cv2.COLOR_LAB2BGR), torso[..., 3]])
def shorten_arm(part, hand, cut=12.0, a=0.30, b=0.80):
    """make the arm shorter, not smaller: a stretch of the upper arm/forearm is squeezed out along the arm's own axis; the shoulder, the hand and the thickness stay as painted"""
    im, (px, py) = part; d = np.array([hand[0] - px, hand[1] - py], np.float32); Ln = float(np.hypot(*d)); d /= Ln; n = np.array([-d[1], d[0]], np.float32)
    H, W = im.shape[:2]; yy, xx = np.mgrid[0:H, 0:W].astype(np.float32); rx, ry = xx - px, yy - py
    u = rx * d[0] + ry * d[1]; v = rx * n[0] + ry * n[1]; A, B = a * Ln, b * Ln
    us = np.where(u < A, u, np.where(u < B - cut, A + (u - A) * (B - A) / (B - A - cut), u + cut))
    mx = px + us * d[0] + v * n[0]; my = py + us * d[1] + v * n[1]
    out = cv2.remap(im, mx, my, cv2.INTER_CUBIC, borderMode=cv2.BORDER_CONSTANT, borderValue=(0, 0, 0, 0)); return out, (px, py)
def scale_part(p, sx, sy):
    im, (px, py) = p; return cv2.resize(im, (max(1, int(round(im.shape[1] * sx))), max(1, int(round(im.shape[0] * sy)))), interpolation=cv2.INTER_CUBIC), (px * sx, py * sy)
def build(body, head_file=None, vest=None, sash=None, pants=None, wear_n=0, seed=1, shirt=None, bulk=1.0, arm=12.0):
    """body: rig id for limbs/torso/layout. head_file: png in /tmp/paint/heads (None: body's own head)."""
    L = R[body]['layout']; P = {}
    for p in ['head', 'torso', 'arm', 'thigh_a', 'boot_a', 'thigh_b', 'boot_b']: P[p] = part(body, p); P[p] = (clean_islands(P[p][0]), P[p][1])
    t = P['torso'][0]
    if vest: t = recolor(t, *vest[:3], smin=(vest[3] if len(vest) > 3 else None), piece=body, layer='vest')
    if sash: t = recolor(t, *sash[:3], smin=(sash[3] if len(sash) > 3 else None), piece=body, layer='sash')
    if shirt: t = dye_shirt(t, *shirt)
    if wear_n: t = wear(t, wear_n, seed)
    P['torso'] = (t, P['torso'][1])
    if pants:
        for k in ('thigh_a', 'thigh_b'): P[k] = (recolor(P[k][0], *pants), P[k][1])
    if head_file:
        im = cv2.imread('/tmp/paint/heads/%s.png' % head_file, -1); y0 = BASE_H.get(HEAD_BASE[head_file], im.shape[0])
        if not head_file.startswith('b2_'): im = fade_bottom(im)           # b2 heads are faded before their beard is hung
        im = clean_islands(im); P['head'] = (im, part(HEAD_BASE[head_file], 'head')[1]); P['torso'] = (match_neck(P['torso'][0], im, y0), P['torso'][1])
    if arm:                                                              # the painted arms hang to the knee: shorter, not smaller
        hand = R[body]['hand']; px, py = P['arm'][1]; Ln = float(np.hypot(hand[0] - px, hand[1] - py)); cut = arm
        if bulk != 1.0:                                                  # strong men: thicker arms (and a bigger fist), then the extra length is cut out again
            s = 1 + (bulk - 1) * 1.2; P['arm'] = scale_part(P['arm'], s, s); hand = (hand[0] * s, hand[1] * s); cut = arm + (s - 1) * Ln
        P['arm'] = shorten_arm(P['arm'], hand, cut)
    if bulk != 1.0:                                  # strong men: deeper chest, thicker arms and legs, same height
        P['torso'] = scale_part(P['torso'], bulk, 1 + (bulk - 1) * .35); pass
        for k in ('thigh_a', 'thigh_b'): P[k] = scale_part(P[k], bulk, 1.0)
        for k in ('boot_a', 'boot_b'): P[k] = scale_part(P[k], 1 + (bulk - 1) * .6, 1.0)
    return P, L
def draw(P, L, c, ox, oy):
    def put(name, key, lay):
        im, (px, py) = P[name]; pv = L[lay]['pv']; blit(c, im, pv[0] - px + ox, pv[1] - py + oy)
    put('arm', 'arm', 'armF'); put('thigh_b', 'x', 'thighF'); put('boot_b', 'x', 'bootF'); put('thigh_a', 'x', 'thighN'); put('boot_a', 'x', 'bootN'); put('torso', 'x', 'torso'); put('head', 'x', 'head'); put('arm', 'arm', 'armN')
