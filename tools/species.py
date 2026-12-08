"""Species specs for creature_levels.py (design space 32x24, y down, facing right, ground at y=21)."""
import math, numpy as np
import pixcat
from cat_levels import cap, chain, ell, smooth, fbm, tri
from creature_levels import mix, smax
A = np.array

def walk_pose(t, hipx, shx, hy, stride, lift, thigh, shin, up, fh_off=0.0):
    legs = {}
    for side in ('far', 'near'):
        off = 0.5 if side == 'far' else 0.0
        fh = pixcat.foot(t + off, hipx, stride, lift); ff = pixcat.foot(t + off + 0.25, shx, stride, lift)
        toe = (fh[0], pixcat.GROUND - fh[1]); ank = (toe[0] - 0.9, toe[1] - 2.2); knee, a2 = pixcat.ik(hipx, hy + 1.2, ank[0], ank[1], thigh, shin, -1)
        hind = [(hipx, hy + 0.2), knee, a2, (toe[0] + 0.4, toe[1] - 0.3)]
        toe = (ff[0], pixcat.GROUND - ff[1]); wr = (toe[0], toe[1] - 1.6); el, w2 = pixcat.ik(shx, hy + 1.2, wr[0], wr[1], thigh, shin, 1)
        fore = [(shx, hy + 0.2), el, w2, (toe[0] + 0.5, toe[1] - 0.3)]
        legs[side] = (hind, fore)
    return legs

# ------------------------------------------------------------------ DOG (yellow lab by default)
def dog(skin='lab'):
    P = dict(lab=dict(b=(0.84, 0.64, 0.33), d=(0.62, 0.42, 0.20), l=(0.94, 0.84, 0.62), ear=(0.66, 0.46, 0.22), nose=(30, 24, 22)))[skin]
    legs = walk_pose(0.125, 9.5, 20.5, 12.6, 3.6, 1.8, 4.3, 3.8, 0)
    def geom(X, Y):
        far = np.maximum(chain(X, Y, legs['far'][0], [2.7, 1.3, 0.85, 1.1]), chain(X, Y, legs['far'][1], [2.3, 1.2, 0.85, 1.1]))
        near = np.maximum(chain(X, Y, legs['near'][0], [2.9, 1.4, 0.9, 1.2]), chain(X, Y, legs['near'][1], [2.5, 1.3, 0.9, 1.2]))
        tail = chain(X, Y, [(7.4, 10.8), (5.3, 9.6), (4.2, 7.6), (4.3, 5.6)], [1.3, 1.25, 1.1, 0.8])
        body = smax([ell(X, Y, 11.0, 11.7, 4.8, 3.7), ell(X, Y, 18.6, 12.0, 4.9, 4.3), ell(X, Y, 14.8, 11.6, 5.4, 3.5), cap(X, Y, (20.5, 10.0), (23.6, 7.9), 3.2, 2.5), ell(X, Y, 9.6, 12.4, 3.6, 3.4), ell(X, Y, 20.4, 12.6, 3.3, 3.5), ell(X, Y, 16, 12.4, 6.5, 3.4)])
        head = smax([ell(X, Y, 25.5, 7.0, 3.2, 2.8, -0.1), cap(X, Y, (26.4, 8.2), (30.5, 8.8), 1.95, 1.2), ell(X, Y, 26.6, 9.6, 2.6, 1.15, 0.12), ell(X, Y, 24.0, 8.4, 2.4, 2.2)])
        ear = tri(X, Y, (23.4, 4.6), (26.4, 5.0), (24.0, 10.6), rnd=0.9, th=1.1)
        return [('leg', far, True), ('tail', tail, False), ('torso', body, False), ('leg', near, False), ('head', head, False), ('ear', ear, False)]
    def color(kind, H, n, X, Y, lv):
        c = np.zeros(H.shape + (3,), np.float32) + A(P['b'])
        under = smooth(0.2, 0.8, n[..., 1]) * (Y > 10.5) * (0.6 if kind in ('leg',) else 1.0); c = mix(c, A(P['l']), under * 0.75)
        if kind == 'head':
            muz = smooth(27.0, 29.0, X) * smooth(10.5, 8.0, Y); c = mix(c, A(P['l']), muz * 0.35)
            brow = smooth(0.6, 0.0, np.abs(Y - 5.2 - (X - 25.6) * 0.0)) * 0
        if kind == 'ear': c = A(P['ear']) + 0 * c; c = mix(c, A(P['b']), smooth(8.5, 5.0, Y) * 0.55)
        if kind == 'tail': c = mix(c, A(P['l']), smooth(5.8, 4.6, Y) * 0.4)
        if kind == 'leg': c = mix(c, A(P['l']), smooth(18.5, 20.8, Y) * 0.55)
        return c
    def furdir(kind): return (1.6, 0.35) if kind in ('torso', 'head', 'tail') else (0.35, 1.6)
    def hairdir(kind, rng, y):
        if kind == 'leg': return rng.uniform(-0.25, 0.25), 1.0
        if kind == 'tail': return rng.uniform(-0.3, 0.3), -1.0
        if kind == 'ear': return rng.uniform(-0.2, 0.2), 1.0
        if kind == 'head': return -1.0, rng.uniform(0.1, 0.5)
        return -1.0, 0.15 + 0.5 * (y - 11.5) / 3.5 + rng.uniform(-0.15, 0.15)
    def face(d, Pt, sc, lv):
        eye = Pt(27.0, 6.9)
        if lv >= 1:
            er = 0.55 * sc; d.ellipse([eye[0] - er * 1.15, eye[1] - er * 0.8, eye[0] + er * 1.15, eye[1] + er * 0.75], fill=(46, 28, 16, 255) if lv >= 1 else (30, 20, 12, 255))
            if lv >= 3: d.ellipse([eye[0] - er * 0.35, eye[1] - er * 0.55, eye[0] - er * 0.05, eye[1] - er * 0.2], fill=(255, 255, 255, 230))
            if lv >= 4: d.arc([eye[0] - er * 1.25, eye[1] - er * 1.25, eye[0] + er * 1.25, eye[1] + er * 0.9], 200, 340, fill=(90, 60, 30, 200), width=max(1, int(sc * 0.07)))
        nose = Pt(30.5, 8.0); nr = 0.8 * sc
        d.ellipse([nose[0] - nr * 0.9, nose[1] - nr * 0.75, nose[0] + nr * 0.5, nose[1] + nr * 0.65], fill=P['nose'] + (255,))
        if lv >= 3:
            d.ellipse([nose[0] - nr * 0.4, nose[1] - nr * 0.6, nose[0] + nr * 0.1, nose[1] - nr * 0.25], fill=(255, 255, 255, 110))
            d.line([Pt(29.2, 9.5), Pt(28.0, 9.9), Pt(27.0, 9.6)], fill=(90, 60, 40, 220), width=max(1, int(sc * 0.07)))        # mouth line
        if lv >= 4:
            for i, (x, y) in enumerate(((29.0, 8.3), (28.4, 8.7), (29.4, 8.9))): d.ellipse([Pt(x, y)[0] - sc * 0.05, Pt(x, y)[1] - sc * 0.05, Pt(x, y)[0] + sc * 0.05, Pt(x, y)[1] + sc * 0.05], fill=(70, 50, 40, 200))
    return dict(name='dog_' + skin, geom=geom, color=color, furdir=furdir, hairdir=hairdir, face=face, shadow=(15.5, 21.3, 11.5), blur={'torso': 4.5, 'head': 3.5, 'ear': 2.4, 'leg': 2.0, 'tail': 1.6})

SPECIES = {'dog': dog('lab')}
