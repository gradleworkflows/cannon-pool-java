#!/usr/bin/env python3
"""weaponforge: turns a plain description of rounded shapes into a shaded, textured weapon sprite.

A weapon is a list of parts, drawn back to front. Every outline is a smooth closed spline through the points you give
(Catmull-Rom turned into curves, so nothing is ever polygonal). Coordinates are metres: u runs from the pommel (0) down
to the tip, v is across the weapon (0 = the centre line). Output: <out>/<id>.png, vertical, pommel on top, no dark outline.

part = {"mat": "steel|iron|brass|wood|leather|bone|cord", "pts": [[u,v],...]  # outline, closed spline
        "round": 0..1    # how round the cross-section is (1 = a cylinder, 0.35 = a flat blade with bevels)
        "ridge": 0..1    # a central fuller / ridge line on a blade
        "tone": [r,g,b]  # optional multiplicative tint, e.g. a darker brass}
turned part = {"mat":..., "turn": [[u,radius],...]}   # a lathe-turned shape (belaying pin, grip, pommel), smooth radius profile
"""
import sys, json, os
import numpy as np, cv2
from PIL import Image

PXM = int(os.environ.get("WF_PXM", 130))   # pixels per metre (the game atlas is 130; render higher for big sprites)
SS = 4             # supersampling
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'res', 'art')

MAT = {  # base colour, specular strength, shininess, texture file / procedural kind
  'steel':  dict(c=(168,176,184), spec=.95, sh=60, tex='METAL_steel.png', tt=.22),
  'iron':   dict(c=(104,106,110), spec=.45, sh=22, tex='METAL_iron.png', tt=.30),
  'brass':  dict(c=(190,152,70),  spec=.80, sh=40, tex='METAL_bronze.png', tt=.20),
  'wood':   dict(c=(122,82,48),   spec=.12, sh=8,  tex=None, tt=0, grain=True),
  'leather':dict(c=(70,46,30),    spec=.18, sh=10, tex=None, tt=0, leather=True),
  'bone':   dict(c=(206,192,160), spec=.25, sh=14, tex=None, tt=0, grain=True),
  'wire':   dict(c=(150,154,160),  spec=.9, sh=50, tex=None, tt=0, wire=True),
  'cord':   dict(c=(150,124,86),  spec=.05, sh=4,  tex=None, tt=0, cord=True),
}
LIGHT = np.array([-0.55, -0.60, 0.58]); LIGHT /= np.linalg.norm(LIGHT)

def spline(pts, n=24):
    """closed Catmull-Rom through pts -> dense smooth outline"""
    P = np.array(pts, float); m = len(P); out = []
    for i in range(m):
        p0, p1, p2, p3 = P[(i-1) % m], P[i], P[(i+1) % m], P[(i+2) % m]
        for t in np.linspace(0, 1, n, endpoint=False):
            out.append(.5*((2*p1) + (-p0+p2)*t + (2*p0-5*p1+4*p2-p3)*t*t + (-p0+3*p1-3*p2+p3)*t**3))
    return np.array(out)

def open_spline(pts, n=40):
    P = np.array(pts, float); P = np.vstack([2*P[0]-P[1], P, 2*P[-1]-P[-2]]); out = []
    for i in range(1, len(P)-2):
        p0, p1, p2, p3 = P[i-1], P[i], P[i+1], P[i+2]
        for t in np.linspace(0, 1, n, endpoint=(i == len(P)-3)):
            out.append(.5*((2*p1) + (-p0+p2)*t + (2*p0-5*p1+4*p2-p3)*t*t + (-p0+3*p1-3*p2+p3)*t**3))
    return np.array(out)

def tile(name, H, W, seed):
    im = Image.open(os.path.join(RES, name)).convert('L'); a = np.asarray(im, float)/255.
    a = (a - a.mean()); ty, tx = int(np.ceil(H/a.shape[0]))+1, int(np.ceil(W/a.shape[1]))+1
    return np.tile(a, (ty, tx))[:H, :W]

def noise(H, W, sc, seed):
    r = np.random.RandomState(seed); small = r.rand(max(2, H//sc+2), max(2, W//sc+2)).astype(np.float32)
    return cv2.resize(small, (W, H), interpolation=cv2.INTER_CUBIC)

def render(spec, seed=1):
    L = spec['len']; Wm = spec.get('width', 0.2)
    W = int(Wm*PXM*SS)+8*SS; H = int((L+0.04)*PXM*SS); cx = W/2; seedr = seed
    img = np.zeros((H, W, 3), np.float32); alpha = np.zeros((H, W), np.float32); height_all = np.zeros((H, W), np.float32)
    toX = lambda v: cx + v*PXM*SS; toY = lambda u: 2*SS + u*PXM*SS
    for pi, part in enumerate(spec['parts']):
        m = np.zeros((H, W), np.uint8)
        tubeR = None
        if 'tube' in part:
            pp = open_spline(part['tube']); r0 = part.get('r', .006); rr = np.interp(np.linspace(0, 1, len(pp)), np.linspace(0, 1, len(r0)), r0) if isinstance(r0, list) else np.full(len(pp), r0)
            tubeR = np.zeros((H, W), np.float32); m = np.zeros((H, W), np.uint8)
            for (u, v), r in zip(pp, rr):
                c = (int(round(toX(v)*16)), int(round(toY(u)*16))); rad = int(round(r*PXM*SS*16))
                cv2.circle(m, c, rad, 255, -1, lineType=cv2.LINE_AA, shift=4); cv2.circle(tubeR, (int(round(toX(v))), int(round(toY(u)))), max(1, int(round(r*PXM*SS))), float(r*PXM*SS), -1)
            xy = None; round_ = 1.0; ridge = 0
        elif 'turn' in part:
            prof = open_spline(part['turn']); pts = np.vstack([np.c_[prof[:, 1], prof[:, 0]], np.c_[-prof[::-1, 1], prof[::-1, 0]]])
            xy = np.c_[toX(pts[:, 0]), toY(pts[:, 1])]; round_ = 1.0; ridge = 0
        else:
            pts = spline(part["pts"]); xy = np.c_[toX(pts[:, 1]), toY(pts[:, 0])]; round_ = part.get('round', .5); ridge = part.get('ridge', 0)
        if xy is not None: cv2.fillPoly(m, [np.round(xy*16).astype(np.int32)], 255, lineType=cv2.LINE_AA, shift=4)
        mk = m > 127
        if not mk.any(): continue
        # height: a rounded cross-section from the distance to the edge, scaled by the local half-width across
        d = cv2.distanceTransform(mk.astype(np.uint8), cv2.DIST_L2, 5).astype(np.float32)
        hw = np.zeros_like(d)
        if tubeR is not None: hw = np.maximum(1.0, cv2.dilate(tubeR, np.ones((int(PXM*SS*.02)|1,)*2, np.uint8)))
        for y in range(H if tubeR is None else 0):
            xs = np.where(mk[y])[0]
            if len(xs): hw[y, xs[0]:xs[-1]+1] = max(1.0, (xs[-1]-xs[0]+1)/2.)
        t = np.clip(d/np.maximum(hw, 1), 0, 1)
        prof = np.sqrt(np.clip(1-(1-t)**2, 0, 1))                       # a circle's cross-section
        flat = np.minimum(1, t/ max(.12, 1-round_))                      # a flat top with rounded bevels
        hgt = (round_*prof + (1-round_)*flat) * (np.minimum(hw, 5*SS*1.6) if tubeR is None else hw)
        if ridge:
            cen = np.abs(np.arange(W)[None, :] - np.array([(np.where(mk[y])[0][[0, -1]].mean() if mk[y].any() else cx) for y in range(H)])[:, None])
            hgt += ridge*np.maximum(0, 1 - cen/(np.maximum(hw, 1)*.45)) * 1.4*SS*.5
        hgt = cv2.GaussianBlur(hgt, (0, 0), SS*.5)
        hgt[~mk] = 0
        # shadow cast by what is already drawn beneath/over (ambient occlusion from the new part onto the old)
        occ = cv2.GaussianBlur(mk.astype(np.float32), (0, 0), SS*1.6); img *= (1 - .38*occ[..., None]*(alpha[..., None] > 0))
        # normals and light
        gy, gx = np.gradient(hgt)
        if part.get('concave'): gx, gy = -gx, -gy
        n = np.dstack([-gx*1.4, -gy*1.4, np.ones_like(hgt)]); n /= np.linalg.norm(n, axis=2, keepdims=True)
        dif = np.clip((n*LIGHT).sum(2), 0, 1); hv = LIGHT + np.array([0, 0, 1.]); hv /= np.linalg.norm(hv)
        spec_ = np.clip((n*hv).sum(2), 0, 1)
        mat = MAT[part['mat']]; col = np.array(mat['c'], np.float32)
        if 'tone' in part: col = col*np.array(part['tone'], np.float32)/255.
        base = np.ones((H, W), np.float32)
        if mat.get('tex'): base = 1 + mat['tt']*tile(mat['tex'], H, W, seedr)*2.2
        if mat.get('grain'):
            g = noise(H, W//6+1, 3*SS, seedr+pi); g = cv2.resize(g, (W, H)); base = 1 + .22*(np.sin((np.arange(W)[None, :]*.5/SS + g*7)) )*.5 + .25*(noise(H, W, 14*SS, seedr)-.5)
        if mat.get('leather'): base = 1 + .5*(noise(H, W, 2*SS, seedr)-.5) + .3*(noise(H, W, 7*SS, seedr+3)-.5)
        if mat.get('cord'):
            base = 1 + .35*np.sin(np.arange(H)[:, None]*.9/SS*3 + np.arange(W)[None, :]*.5/SS)
        lit = .34 + .78*dif
        rgb = col[None, None, :]*(base*lit)[..., None] + 255*mat['spec']*(spec_**mat['sh'])[..., None]*.55
        # blades darken toward the thin edge a little, brighter along the ridge (already in the height)
        a = cv2.GaussianBlur(mk.astype(np.float32), (0, 0), .5*SS*.6)
        img = np.where(mk[..., None], rgb, img); alpha = np.maximum(alpha, mk.astype(np.float32)); height_all = np.maximum(height_all, hgt)
    rgba = np.dstack([np.clip(img, 0, 255), alpha*255]).astype(np.uint8)
    out = cv2.resize(rgba, (W//SS, H//SS), interpolation=cv2.INTER_AREA)
    # premultiplied-style resize leaves dark fringes at the edge: re-colour the edge from its inside
    return out

def save(spec, outdir):
    os.makedirs(outdir, exist_ok=True); im = render(spec); p = os.path.join(outdir, spec['id']+'.png'); Image.fromarray(im, 'RGBA').save(p); return p

if __name__ == '__main__':
    out = sys.argv[2] if len(sys.argv) > 2 else '/tmp/wf'
    for s in json.load(open(sys.argv[1])): print(save(s, out))
