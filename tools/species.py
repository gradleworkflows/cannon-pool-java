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


# ------------------------------------------------------------------ RAT (brown rat)
def rat(skin='brown'):
    P = dict(brown=dict(b=(0.50, 0.40, 0.32), d=(0.33, 0.26, 0.20), l=(0.78, 0.70, 0.60), pink=(0.88, 0.62, 0.60)))[skin]
    legs = walk_pose(0.125, 9.0, 18.6, 16.4, 2.2, 1.2, 2.6, 2.3, 0)
    def geom(X, Y0):
        X, Y = X, Y0 + 1.3        # the body is lifted so the legs show under it
        Yl = Y0
        far = np.maximum(chain(X, Yl, legs['far'][0], [1.3, 0.8, 0.55, 0.75]), chain(X, Yl, legs['far'][1], [1.2, 0.75, 0.55, 0.75]))
        near = np.maximum(chain(X, Yl, legs['near'][0], [1.4, 0.85, 0.6, 0.8]), chain(X, Yl, legs['near'][1], [1.3, 0.8, 0.6, 0.8]))
        tail = chain(X, Y, [(6.8, 17.4), (5.0, 18.6), (3.6, 19.6), (2.4, 19.2), (2.0, 17.8)], [0.8, 0.7, 0.58, 0.46, 0.35])
        body = smax([ell(X, Y, 12.5, 15.4, 6.2, 3.9), ell(X, Y, 8.8, 16.4, 3.6, 3.4), ell(X, Y, 18.0, 16.2, 3.6, 3.0), cap(X, Y, (18.5, 15.5), (21.5, 14.8), 2.7, 2.3)])
        head = smax([ell(X, Y, 22.6, 14.8, 2.8, 2.5), cap(X, Y, (23.6, 15.5), (28.8, 16.6), 1.9, 0.6)])
        ear = ell(X, Y, 21.4, 12.5, 1.6, 1.8)
        return [('leg', far, True), ('tail', tail, False), ('torso', body, False), ('leg', near, False), ('head', head, False), ('ear', ear, False)]
    def color(kind, H, n, X, Y, lv):
        c = np.zeros(H.shape + (3,), np.float32) + A(P['b'])
        c = mix(c, A(P['d']), smooth(14.5, 12.0, Y) * 0.5)                                              # darker back
        under = smooth(0.2, 0.8, n[..., 1]) * (Y > 15.5); c = mix(c, A(P['l']), under * 0.7)
        if kind == 'tail': c = A(P['pink']) * 0.85 + 0 * c; c = mix(c, A(P['d']), smooth(17.0, 19.5, Y) * 0.0 + 0.0 * c[..., 0])
        if kind == 'ear': c = A(P['pink']) + 0 * c
        if kind == 'leg': c = mix(c, A(P['pink']), smooth(19.0, 20.6, Y) * 0.85)
        if kind == 'head': c = mix(c, A(P['l']), smooth(26.0, 28.6, X) * 0.35)
        return c
    def furdir(kind): return (1.4, 0.4) if kind in ('torso', 'head') else (0.4, 1.4)
    def hairdir(kind, rng, y):
        if kind == 'leg': return rng.uniform(-0.25, 0.25), 1.0
        if kind == 'head': return -1.0, rng.uniform(0.1, 0.4)
        return -1.0, 0.1 + rng.uniform(-0.2, 0.3)
    def face(d, Pt, sc, lv):
        eye = Pt(24.6, 12.6); er = 0.45 * sc
        d.ellipse([eye[0] - er, eye[1] - er, eye[0] + er, eye[1] + er], fill=(14, 10, 10, 255))
        if lv >= 3: d.ellipse([eye[0] - er * 0.5, eye[1] - er * 0.7, eye[0] - er * 0.1, eye[1] - er * 0.3], fill=(255, 255, 255, 220))
        nose = Pt(28.9, 15.2); nr = 0.5 * sc; d.ellipse([nose[0] - nr * 0.8, nose[1] - nr, nose[0] + nr * 0.5, nose[1] + nr * 0.6], fill=(222, 140, 140, 255))
        if lv >= 3:
            for ang in (-0.5, -0.1, 0.3):
                a0 = Pt(27.6, 15.0 + ang * 0.2); d.line([a0, (a0[0] + 4.0 * sc, a0[1] + (ang * 3.0 + 0.5) * sc)], fill=(240, 236, 228, 200), width=max(1, int(sc * (0.05 if lv >= 4 else 0.1))))
            d.line([Pt(27.4, 16.3), Pt(26.4, 16.6)], fill=(70, 50, 44, 200), width=max(1, int(sc * 0.06)))
    return dict(name='rat_' + skin, geom=geom, color=color, furdir=furdir, hairdir=hairdir, face=face, shadow=(13.5, 21.3, 8.5), blur={'torso': 4.0, 'head': 3.0, 'leg': 1.8, 'tail': 1.0, 'ear': 1.5}, hairs=True)

# ------------------------------------------------------------------ POLAR BEAR
def bear(skin='polar'):
    P = dict(polar=dict(b=(0.95, 0.93, 0.86), d=(0.78, 0.74, 0.64), l=(0.99, 0.98, 0.95), nose=(22, 20, 22)))[skin]
    legs = walk_pose(0.125, 9.0, 21.0, 13.4, 3.4, 1.6, 3.6, 3.4, 0)
    def geom(X, Y):
        far = np.maximum(chain(X, Y, legs['far'][0], [3.0, 2.1, 1.7, 1.9]), chain(X, Y, legs['far'][1], [2.8, 2.0, 1.7, 1.9]))
        near = np.maximum(chain(X, Y, legs['near'][0], [3.3, 2.2, 1.8, 2.0]), chain(X, Y, legs['near'][1], [3.0, 2.1, 1.8, 2.0]))
        tail = ell(X, Y, 5.6, 9.0, 1.1, 1.0)
        body = smax([ell(X, Y, 10.0, 11.7, 4.9, 4.3), ell(X, Y, 15.8, 11.2, 6.2, 4.6), ell(X, Y, 20.8, 11.0, 4.4, 4.6), cap(X, Y, (21.5, 9.8), (25.0, 8.8), 3.6, 2.6)])
        head = smax([ell(X, Y, 26.2, 8.9, 2.7, 2.4, -0.1), cap(X, Y, (27.0, 9.8), (29.9, 10.5), 1.75, 1.2)])
        ear = ell(X, Y, 24.7, 6.7, 1.05, 1.05)
        return [('leg', far, True), ('tail', tail, False), ('torso', body, False), ('leg', near, False), ('head', head, False), ('ear', ear, False)]
    def color(kind, H, n, X, Y, lv):
        c = np.zeros(H.shape + (3,), np.float32) + A(P['b'])
        c = mix(c, A(P['d']), smooth(0.2, 0.9, -n[..., 1]) * 0.0 + smooth(0.1, 0.9, n[..., 1]) * (Y > 11) * 0.55)     # shadowed belly/undersides a creamy grey
        c = mix(c, A(P['l']), smooth(0.2, 0.9, -n[..., 1]) * 0.4)                                                     # bright back
        if kind == 'leg': c = mix(c, A(P['d']), smooth(19.0, 21.0, Y) * 0.35)
        if kind == 'ear': c = mix(c, A(P['d']), 0.3 + 0 * H)
        return c
    def furdir(kind): return (1.3, 0.5) if kind in ('torso', 'head', 'tail') else (0.5, 1.3)
    def hairdir(kind, rng, y):
        if kind == 'leg': return rng.uniform(-0.3, 0.3), 1.0
        if kind == 'head': return -1.0, rng.uniform(0.1, 0.5)
        return -1.0, 0.1 + 0.5 * (y - 10) / 4 + rng.uniform(-0.2, 0.2)
    def face(d, Pt, sc, lv):
        eye = Pt(27.5, 8.4); er = 0.38 * sc
        d.ellipse([eye[0] - er, eye[1] - er * 0.8, eye[0] + er, eye[1] + er * 0.8], fill=(16, 12, 12, 255))
        if lv >= 3: d.ellipse([eye[0] - er * 0.5, eye[1] - er * 0.6, eye[0] - er * 0.1, eye[1] - er * 0.2], fill=(255, 255, 255, 220))
        if lv >= 4: d.arc([eye[0] - er * 1.6, eye[1] - er * 1.4, eye[0] + er * 1.6, eye[1] + er * 1.0], 200, 340, fill=(120, 110, 95, 200), width=max(1, int(sc * 0.06)))
        nose = Pt(29.9, 10.2); nr = 0.8 * sc; d.ellipse([nose[0] - nr * 0.85, nose[1] - nr * 0.8, nose[0] + nr * 0.45, nose[1] + nr * 0.55], fill=P['nose'] + (255,))
        if lv >= 3:
            d.ellipse([nose[0] - nr * 0.45, nose[1] - nr * 0.65, nose[0] + nr * 0.0, nose[1] - nr * 0.3], fill=(255, 255, 255, 110))
            d.line([Pt(29.1, 11.4), Pt(28.0, 11.8), Pt(27.0, 11.4)], fill=(60, 50, 46, 210), width=max(1, int(sc * 0.07)))
        if lv >= 5:
            for x, y in ((28.4, 10.0), (28.9, 10.4), (28.2, 10.5)): d.ellipse([Pt(x, y)[0] - sc * 0.05, Pt(x, y)[1] - sc * 0.05, Pt(x, y)[0] + sc * 0.05, Pt(x, y)[1] + sc * 0.05], fill=(70, 60, 55, 190))
    return dict(name='bear_' + skin, geom=geom, color=color, furdir=furdir, hairdir=hairdir, face=face, shadow=(15.5, 21.3, 12.5), fur=1.3, blur={'torso': 4.5, 'head': 3.5, 'leg': 2.2, 'tail': 1.0, 'ear': 1.5})

# ------------------------------------------------------------------ SEAL (harbour seal resting on the ice, head up)
def seal(skin='harbour'):
    P = dict(harbour=dict(b=(0.58, 0.55, 0.50), d=(0.27, 0.25, 0.24), l=(0.84, 0.80, 0.72), nose=(18, 16, 16)))[skin]
    def geom(X, Y):
        body = smax([cap(X, Y, (5.0, 19.6), (13.0, 18.2), 1.2, 3.0), cap(X, Y, (13.0, 18.2), (20.5, 17.0), 3.0, 3.3), ell(X, Y, 17.0, 18.0, 4.4, 3.1), cap(X, Y, (20.5, 16.4), (23.8, 14.0), 2.7, 2.2)])
        h, w = X.shape; lump = fbm(h, w, w / 32.0 * 2.6, w / 32.0 * 1.6, 33, 3); fold = np.abs(np.sin((X * 1.15 + Y * 0.35 + lump * 2.2))); inside = body > 0.04; body = np.where(inside, np.maximum(body * (1 - 0.10 * (1 - fold)) + 0.22 * (lump - 0.5), 0.05), 0)
        body = body * smooth(21.25, 20.4, Y)      # the belly rests flat on the ice
        head = smax([ell(X, Y, 25.1, 13.3, 2.5, 2.2), ell(X, Y, 27.4, 14.2, 1.9, 1.25)])
        rear = np.maximum(ell(X, Y, 3.4, 19.9, 2.8, 1.1, -0.35), ell(X, Y, 3.6, 18.5, 2.6, 1.0, 0.25))
        fore = ell(X, Y, 18.8, 19.6, 2.7, 1.05, 0.45)
        return [('leg', rear, True), ('torso', body, False), ('head', head, False), ('leg', fore, False)]
    def color(kind, H, n, X, Y, lv):
        h, w = H.shape; c = np.zeros(H.shape + (3,), np.float32) + A(P['b'])
        c = mix(c, A(P['l']), smooth(0.1, 0.9, n[..., 1]) * 0.75)                                  # pale belly
        c = mix(c, A(P['d']), smooth(0.2, 0.9, -n[..., 1]) * 0.45)                                 # darker back
        sp = fbm(h, w, w / 32.0 * 1.1, w / 32.0 * 1.1, 91, 2); spots = smooth(0.56, 0.66, sp) * (0.55 + 0.45 * smooth(0.0, 0.9, -n[..., 1])); c = mix(c, A(P['d']), spots * 0.85)
        if kind == 'leg': c = mix(c, A(P['d']), 0.35 + 0 * H)
        return c
    def furdir(kind): return (1.2, 0.6)
    def hairdir(kind, rng, y): return -1.0, rng.uniform(-0.2, 0.3)
    def face(d, Pt, sc, lv):
        eye = Pt(26.0, 12.7); er = 0.62 * sc
        d.ellipse([eye[0] - er, eye[1] - er, eye[0] + er, eye[1] + er], fill=(12, 10, 10, 255))
        if lv >= 3: d.ellipse([eye[0] - er * 0.55, eye[1] - er * 0.7, eye[0] - er * 0.05, eye[1] - er * 0.2], fill=(255, 255, 255, 235))
        nose = Pt(28.8, 13.9); nr = 0.55 * sc; d.ellipse([nose[0] - nr * 0.9, nose[1] - nr * 0.7, nose[0] + nr * 0.4, nose[1] + nr * 0.6], fill=P['nose'] + (255,))
        if lv >= 3: d.line([Pt(28.4, 15.1), Pt(27.5, 15.3), Pt(26.7, 15.0)], fill=(50, 44, 42, 200), width=max(1, int(sc * 0.06)))
        if lv >= 2:
            for ang in (-0.6, -0.2, 0.2, 0.6):
                a0 = Pt(27.9, 14.5 + ang * 0.25); d.line([a0, (a0[0] + 2.3 * sc, a0[1] + (ang * 2.0 + 0.6) * sc)], fill=(248, 246, 238, 230), width=max(1, int(sc * (0.05 if lv >= 4 else 0.1))))
    return dict(name='seal_' + skin, geom=geom, color=color, furdir=furdir, hairdir=hairdir, face=face, shadow=(14.0, 21.2, 13.0), fur=0.9, hairs=False, blur={'torso': 2.0, 'head': 2.2, 'leg': 1.5})

# ------------------------------------------------------------------ WALRUS
def walrus(skin='pacific'):
    P = dict(pacific=dict(b=(0.52, 0.36, 0.28), d=(0.30, 0.20, 0.16), l=(0.78, 0.58, 0.48), ivory=(0.96, 0.92, 0.80), nose=(60, 38, 34)))[skin]
    def geom(X, Y):
        body = smax([cap(X, Y, (5.0, 19.2), (12.5, 17.6), 1.5, 3.9), cap(X, Y, (12.5, 17.6), (20.0, 16.8), 3.9, 4.2), ell(X, Y, 16.5, 17.2, 5.0, 4.0), cap(X, Y, (20.0, 16.4), (23.0, 15.2), 3.6, 3.0)])
        h, w = X.shape; lump = fbm(h, w, w / 32.0 * 2.2, w / 32.0 * 1.4, 47, 3); fold = np.abs(np.sin((X * 1.3 + Y * 0.5 + lump * 3.0))); wr = fbm(h, w, w / 32.0 * 0.7, w / 32.0 * 0.7, 12, 2)
        inside = body > 0.04; body = np.where(inside, np.maximum(body * (1 - 0.16 * (1 - fold)) + 0.3 * (lump - 0.5) + 0.12 * (wr - 0.5), 0.05), 0) * smooth(21.25, 20.4, Y)
        head = smax([ell(X, Y, 24.6, 14.9, 2.9, 2.6), ell(X, Y, 27.2, 16.0, 2.5, 1.9)])
        rear = np.maximum(ell(X, Y, 3.2, 20.0, 2.8, 1.1, -0.35), ell(X, Y, 3.6, 18.6, 2.6, 1.0, 0.25))
        fore = ell(X, Y, 19.4, 19.9, 2.9, 1.15, 0.5)
        tusk_far = cap(X, Y, (27.0, 17.4), (27.6, 20.2), 0.42, 0.18); tusk = cap(X, Y, (26.2, 17.5), (26.6, 20.5), 0.45, 0.2)
        return [('leg', rear, True), ('tusk', tusk_far, True), ('torso', body, False), ('head', head, False), ('tusk', tusk, False), ('leg', fore, False)]
    def color(kind, H, n, X, Y, lv):
        h, w = H.shape
        if kind == 'tusk': return np.zeros(H.shape + (3,), np.float32) + A(P['ivory'])
        c = np.zeros(H.shape + (3,), np.float32) + A(P['b'])
        c = mix(c, A(P['l']), smooth(0.1, 0.9, n[..., 1]) * 0.6)
        c = mix(c, A(P['d']), smooth(0.2, 0.9, -n[..., 1]) * 0.4)
        mott = fbm(h, w, w / 32.0 * 1.4, w / 32.0 * 1.4, 77, 2); c = mix(c, A(P['l']), smooth(0.5, 0.75, mott) * 0.35); c = mix(c, A(P['d']), smooth(0.55, 0.3, mott) * 0.3)
        if kind == 'head': c = mix(c, A(P['l']), smooth(25.5, 28.5, X) * smooth(13.8, 17.0, Y) * 0.45)
        if kind == 'leg': c = mix(c, A(P['d']), 0.3 + 0 * H)
        return c
    def furdir(kind): return (1.0, 0.6)
    def hairdir(kind, rng, y): return -1.0, rng.uniform(-0.2, 0.3)
    def face(d, Pt, sc, lv):
        eye = Pt(25.7, 13.7); er = 0.42 * sc
        d.ellipse([eye[0] - er, eye[1] - er, eye[0] + er, eye[1] + er], fill=(14, 10, 10, 255))
        if lv >= 3: d.ellipse([eye[0] - er * 0.5, eye[1] - er * 0.7, eye[0] - er * 0.05, eye[1] - er * 0.2], fill=(255, 255, 255, 220))
        if lv >= 4: d.arc([eye[0] - er * 1.7, eye[1] - er * 1.6, eye[0] + er * 1.7, eye[1] + er * 1.3], 190, 350, fill=(60, 40, 32, 200), width=max(1, int(sc * 0.07)))
        nose = Pt(29.3, 15.0); nr = 0.5 * sc; d.ellipse([nose[0] - nr * 0.7, nose[1] - nr * 0.7, nose[0] + nr * 0.5, nose[1] + nr * 0.7], fill=P['nose'] + (255,))
        if lv >= 3:
            import random as _r; rr = _r.Random(5)
            for i in range(26 if lv >= 4 else 12):          # the whisker pad: short stiff bristles in rows
                x = 26.6 + rr.random() * 2.6; y = 15.7 + rr.random() * 1.5; a0 = Pt(x, y); d.line([a0, (a0[0] + 0.55 * sc, a0[1] + (0.25 + rr.random() * 0.4) * sc)], fill=(236, 214, 170, 235), width=max(1, int(sc * (0.05 if lv >= 4 else 0.1))))
            d.line([Pt(28.6, 17.6), Pt(27.2, 18.0), Pt(25.8, 17.4)], fill=(50, 34, 30, 200), width=max(1, int(sc * 0.07)))
    return dict(name='walrus_' + skin, geom=geom, color=color, furdir=furdir, hairdir=hairdir, face=face, shadow=(14.0, 21.2, 13.5), fur=1.0, hairs=False, blur={'torso': 2.0, 'head': 2.2, 'leg': 1.5, 'tusk': 1.0})

# ------------------------------------------------------------------ WHALES (one builder, many species)
def sbody(X, Y, pts, rs):
    return smax([cap(X, Y, pts[i], pts[i + 1], rs[i], rs[i + 1]) for i in range(len(pts) - 1)], 14.0)
def profile(X, Y, x0, x1, R, a, b, yc0, tail_up, dip=0.0, melon=0.0, tailR=0.0):
    """a smooth streamlined spindle: round cross-sections, thickness r(x) = R*u^a*(1-u)^b (peak normalised to R), spine gently curved"""
    u = np.clip((X - x0) / (x1 - x0), 0, 1); pk = (a / (a + b)); norm = pk ** a * (1 - pk) ** b
    r = R * (u ** a) * ((1 - u) ** b) / norm + 0.5 * (1 - u) ** 10 + 0.0 + melon * np.exp(-(((X - 27.3) / 1.9) ** 2)); yc = yc0 - tail_up * (1 - u) ** 2 + 0.25 * u + dip * u ** 5
    fl = tailR * smooth(0.0, 0.07, u) * (1 - 0.35 * u); r = (r ** 3 + fl ** 3) ** (1 / 3.0) if tailR > 0 else r        # a sturdy tail stock (caudal peduncle)
    inside = (X >= x0) & (X <= x1); d = (Y - yc) / np.maximum(r, 1e-3)
    return np.sqrt(np.clip(r * r - (Y - yc) ** 2, 0, None)) * inside * (np.abs(d) < 1), r, yc
def whale(name, pts, rs, flukes, dorsal, pect, color_fn, face_fn, extra=None, fur=0.15, wr=0.0, wr_f=(2.0, 1.2), merge_fluke=False, stock_cut=(5.4, 7.2), merge_dorsal=False):
    def geom(X, Y):
        body = sbody(X, Y, pts, rs) if pts is not None and not callable(pts) else pts(X, Y)[0]
        if wr > 0:
            h, w = X.shape; lump = fbm(h, w, w / 32.0 * wr_f[0], w / 32.0 * wr_f[1], 21, 3); body = np.where(body > 0.04, np.maximum(body + wr * (lump - 0.5), 0.05), 0)
        if callable(flukes): fl = flukes(X, Y)
        else: fl = np.maximum(ell(X, Y, *flukes[0]), ell(X, Y, *flukes[1]))
        out = []
        if merge_fluke: body = smax([body * smooth(stock_cut[0], stock_cut[1], X), fl], 8.0)       # the stock stops where the notch starts
        else: out.append(('fluke', fl, True))
        if dorsal is not None and merge_dorsal: body = smax([body, dorsal(X, Y)], 10.0)      # the fin grows out of the back
        elif dorsal is not None: out.append(('fin', dorsal(X, Y) if callable(dorsal) else tri(X, Y, *dorsal[:3], rnd=dorsal[3], th=0.6), False))
        out.append(('torso', body, False))
        if extra: out += extra(X, Y)
        out.append(('pect', pect(X, Y) if callable(pect) else ell(X, Y, *pect), False))
        return out
    return dict(name=name, geom=geom, color=color_fn, furdir=lambda k: (1.4, 0.5), hairdir=lambda k, r, y: (-1.0, 0.0), face=face_fn, shadow=(16, 40, 5), fur=fur, hairs=False, blur={'torso': 2.2, 'fin': 1.0, 'fluke': 1.0, 'pect': 1.2})

PROF_O = (4.4, 30.8, 3.6, 1.4, 0.7, 12.6, 2.3, 1.5, 0.4, 1.0)       # x0, x1, R, a, b, spine, tail lift  (deepest about 38% back from the nose)
def fluke_o(X, Y):
    """flukes grow out of the tail stock: the leading edges start tangent to the stock's top and bottom lines and sweep back to two tips (the lower one a bit longer), a notch between"""
    up = tri(X, Y, (8.4, 9.8), (6.3, 10.05), (2.6, 7.4), rnd=0.2, th=0.45); dn = tri(X, Y, (8.4, 12.2), (6.3, 10.75), (2.2, 14.2), rnd=0.2, th=0.45)
    return np.maximum(up, dn)
def pect_o(X, Y):
    """big rounded paddle hanging from behind the jaw, pointing down and back"""
    return ell(X, Y, 21.7, 17.3, 3.4, 1.55, 1.2)
def dorsal_o(X, Y):
    """tall, swept dorsal fin with a convex leading edge"""
    return tri(X, Y, (13.2, 9.6), (19.8, 9.4), (19.0, 1.7), rnd=0.4, th=0.7)
def orca():
    pts = lambda X, Y: profile(X, Y, *PROF_O)
    BLK = A((0.06, 0.07, 0.09)); WHT = A((2.7, 2.72, 2.75)); GRY = A((0.40, 0.43, 0.48))
    def soft(e, rx, ry): return smooth(0.0, 0.45, e / (min(rx, ry) * 1.15))
    def color(kind, H, n, X, Y, lv):
        c = np.zeros(H.shape + (3,), np.float32) + BLK
        if kind == 'torso':
            _, rr, yc = profile(X, Y, *PROF_O)
            sheen = smooth(-0.35, -0.95, n[..., 1]) * 0.55; c = mix(c, A((0.20, 0.23, 0.29)), sheen)
            line = yc + rr * (0.80 - 0.72 * smooth(20.0, 27.5, X))                                         # thin white belly strip that widens into the white lower jaw
            belly = smooth(0.0, 0.5, Y - line) * smooth(8.5, 11.0, X) * np.maximum((profile(X, Y, *PROF_O)[0] > 0.05).astype(np.float32), smooth(7.0, 9.0, X)); c = mix(c, WHT, belly)
            lobe = soft(ell(X, Y, 14.3, 14.0, 3.0, 1.15, -0.12), 3.0, 1.15) * (Y > 12.4); c = mix(c, WHT, lobe)                                    # genital patch
            patch = soft(ell(X, Y, 24.6, 11.45, 1.7, 0.6, -0.12), 1.7, 0.6); c = mix(c, WHT, patch)                                                     # eye patch
            sad = soft(ell(X, Y, 17.4, 9.5, 3.4, 0.7, 0.12), 3.4, 0.7); c = mix(c, GRY, sad * 0.55)
        else:
            c = mix(c, A((0.16, 0.18, 0.22)), smooth(-0.3, -0.9, n[..., 1]) * 0.4)
        return c
    def face(d, Pt, sc, lv):
        eye = Pt(26.3, 12.55); er = 0.28 * sc; d.ellipse([eye[0] - er, eye[1] - er, eye[0] + er, eye[1] + er], fill=(8, 6, 6, 255))
        if lv >= 3: d.ellipse([eye[0] - er * 0.45, eye[1] - er * 0.6, eye[0] - er * 0.05, eye[1] - er * 0.2], fill=(255, 255, 255, 220))
        d.line([Pt(30.6, 14.3), Pt(28.9, 14.5), Pt(27.2, 14.3), Pt(25.8, 13.7)], fill=(40, 42, 48, 230), width=max(1, int(sc * (0.08 if lv >= 3 else 0.2))))
    return whale('orca', pts, None, fluke_o, dorsal_o, pect_o, color, face, wr=0.0, merge_fluke=True)

# ------------------------------------------------------------------ BLUE WHALE
PROF_B = (3.4, 31.2, 2.15, 2.2, 0.95, 12.2, 1.2, 1.0, 0.0, 0.85)       # very slender, flat pointed rostrum, throat pouch from the dip
def blade(X, Y, pts, h=0.34, sig=0.2):
    """a thin flat fin from a hand-drawn outline (design coordinates), softly rounded at the edges"""
    from PIL import Image, ImageDraw
    from scipy.ndimage import gaussian_filter
    px = float(X[0, 1] - X[0, 0]); x0 = float(X[0, 0]) - px / 2; y0 = float(Y[0, 0]) - px / 2
    im = Image.new('L', (X.shape[1], X.shape[0]), 0); ImageDraw.Draw(im).polygon([((x - x0) / px, (y - y0) / px) for x, y in pts], fill=255)
    m = (np.asarray(im) > 127).astype(np.float32); return h * gaussian_filter(m, sig / px) * (m > 0)
# whale flukes in a three-quarter view: a swept wing each side of a notch, the leading edges convex, the trailing edges concave, lower tip a little longer
FLUKE_B = [(7.8, 10.5), (6.5, 9.4), (5.0, 8.5), (3.6, 8.0), (2.6, 8.0), (3.2, 8.8), (4.4, 10.0), (5.3, 11.1), (4.7, 12.2), (3.4, 13.7), (2.2, 14.8), (3.6, 14.7), (5.2, 14.0), (6.7, 12.8), (7.8, 12.0)]
def fluke_b(X, Y): return blade(X, Y, FLUKE_B, 0.34, 0.2)
DORSAL_B = [(11.5, 10.95), (12.4, 10.15), (13.4, 9.65), (14.4, 9.35), (15.3, 9.2), (14.8, 9.85), (15.0, 10.55), (15.5, 11.05)]
def dorsal_b(X, Y): return blade(X, Y, DORSAL_B, 0.85, 0.14)
def pect_b(X, Y): return ell(X, Y, 21.3, 15.6, 3.2, 0.95, 1.1)
def blue():
    pts = lambda X, Y: profile(X, Y, *PROF_B)
    def color(kind, H, n, X, Y, lv):
        h, w = H.shape; _, rr, yc = profile(X, Y, *PROF_B); f = (Y - yc) / np.maximum(rr, 0.2)          # f = -1 top ... +1 bottom, follows the body's curve
        back = A((0.40, 0.47, 0.60)); belly = A((1.05, 1.13, 1.2)); c = np.zeros(H.shape + (3,), np.float32) + back
        c = mix(c, A((0.46, 0.54, 0.67)), smooth(-0.9, -0.2, f) * smooth(0.6, 0.0, f) * 0.5)                  # slightly lighter flank
        edge = 0.10 + 0.55 * smooth(27.0, 10.0, X)                                                             # the pale belly is deep at the throat, thin toward the tail
        edge = 0.80 - 0.55 * smooth(10.0, 28.0, X) * 0.0 - (0.7 * smooth(12.0, 27.0, X))
        c = mix(c, belly, smooth(edge - 0.06, edge + 0.06, f) * (kind == 'torso') * (f < 1.1) * smooth(8.0, 10.0, X))
        if kind == 'torso' and lv >= 1:
            fr = (f - 0.18) / 0.82; pl = (fr > 0) & (X > 12.5); k = 8 if lv < 3 else 11
            lines = np.abs(np.sin(np.clip(fr, 0, 1) * k * 3.14159 + X * 0.05)); mask = smooth(0.55, 0.9, lines); c = mix(c, A((0.30, 0.38, 0.52)), pl.astype(np.float32) * mask * 0.35 * smooth(14.0, 20.0, X))     # throat pleats
        mott = fbm(h, w, w / 32.0 * 2.0, w / 32.0 * 1.4, 61, 3); c = mix(c, A((0.50, 0.58, 0.70)), smooth(0.55, 0.8, mott) * 0.18)
        if kind in ('pect', 'fluke'): c = mix(c, A((0.36, 0.43, 0.56)), 0.3 + 0 * H)
        return c
    def face(d, Pt, sc, lv):
        eye = Pt(26.2, 11.75); er = 0.22 * sc; d.ellipse([eye[0] - er, eye[1] - er, eye[0] + er, eye[1] + er], fill=(12, 14, 20, 255))
        if lv >= 3: d.ellipse([eye[0] - er * 0.5, eye[1] - er * 0.7, eye[0] - er * 0.05, eye[1] - er * 0.25], fill=(255, 255, 255, 210))
        d.line([Pt(31.0, 12.55), Pt(28.5, 12.85), Pt(26.8, 12.55), Pt(25.4, 11.9)], fill=(40, 52, 72, 230), width=max(1, int(sc * (0.09 if lv >= 3 else 0.2))))
    return whale('blue', pts, None, fluke_b, dorsal_b, pect_b, color, face, fur=0.08, merge_fluke=True, stock_cut=(6.2, 7.8), merge_dorsal=True)

# ------------------------------------------------------------------ SPERM WHALE
PROF_S = (3.6, 30.9, 3.55, 1.9, 0.45, 11.9, 1.1, 0.6, 0.0, 0.8)
def fluke_s(X, Y):
    c = (5.2, 11.0); k = 1.12; return blade(X, Y, [(c[0] + (x - c[0]) * k, c[1] + (y - c[1]) * k) for x, y in FLUKE_B], 0.4, 0.2)
SPERM_HUMP = [(12.6, 9.9), (13.8, 8.9), (15.0, 8.7), (16.2, 9.1), (17.2, 9.9)]
def dorsal_s(X, Y): return blade(X, Y, SPERM_HUMP, 0.9, 0.35)
def extra_s(X, Y):
    jaw = cap(X, Y, (21.5, 15.1), (28.8, 14.9), 0.85, 0.3); return [('jaw', jaw, False)]
def pect_s(X, Y): return ell(X, Y, 19.6, 16.0, 2.0, 0.72, 1.0)
def sperm():
    pts = lambda X, Y: profile(X, Y, *PROF_S)
    def color(kind, H, n, X, Y, lv):
        h, w = H.shape; _, rr, yc = profile(X, Y, *PROF_S); f = (Y - yc) / np.maximum(rr, 0.2)
        c = np.zeros(H.shape + (3,), np.float32) + A((0.36, 0.35, 0.39))
        c = mix(c, A((0.46, 0.44, 0.47)), smooth(0.1, 0.8, f) * 0.6)                                # lighter underside
        if kind == 'jaw': return np.zeros(H.shape + (3,), np.float32) + A((0.52, 0.50, 0.53))
        if kind == 'torso':      # cobblestone skin: a voronoi mosaic of rounded plates over the rear two thirds, dark crevices between them
            from scipy.spatial import cKDTree
            rs = np.random.RandomState(4); seeds = np.stack([rs.uniform(3.0, 27, 230), rs.uniform(6.0, 17, 230)], 1); tree = cKDTree(seeds * [1.0, 1.35])
            d, idx = tree.query(np.stack([X.ravel(), Y.ravel() * 1.35], 1), k=2); d1 = d[:, 0].reshape(h, w); d2 = d[:, 1].reshape(h, w); cid = idx[:, 0].reshape(h, w)
            edge = smooth(0.0, 0.3, d2 - d1); shade_id = 0.88 + 0.24 * ((cid * 7919) % 100 / 100.0); m = smooth(26.0, 19.0, X) * smooth(f.max() * 0 + 1.2, 0.6, np.abs(f))
            c = c * (1 - m[..., None] * (1 - shade_id[..., None] * (0.55 + 0.45 * edge[..., None])))
        if kind in ('pect', 'fluke'): c = mix(c, A((0.28, 0.27, 0.31)), 0.4 + 0 * H)
        return c
    def face(d, Pt, sc, lv):
        eye = Pt(25.4, 13.4); er = 0.2 * sc; d.ellipse([eye[0] - er, eye[1] - er, eye[0] + er, eye[1] + er], fill=(10, 10, 14, 255))
        if lv >= 3: d.ellipse([eye[0] - er * 0.5, eye[1] - er * 0.7, eye[0] - er * 0.05, eye[1] - er * 0.25], fill=(255, 255, 255, 200))
        d.line([Pt(30.2, 14.0), Pt(28.0, 14.3), Pt(25.0, 14.3)], fill=(30, 28, 32, 230), width=max(1, int(sc * (0.1 if lv >= 3 else 0.2))))
        if lv >= 4:
            for i in range(14): x = 24.5 + i * 0.36; y = 14.34 - 0.03 * i; p = Pt(x, y); d.polygon([p, (p[0] + 0.12 * sc, p[1]), (p[0] + 0.06 * sc, p[1] + 0.28 * sc)], fill=(240, 236, 224, 230))     # the teeth of the lower jaw
        bh = Pt(28.6, 9.75); d.ellipse([bh[0] - 0.5 * sc, bh[1] - 0.12 * sc, bh[0] + 0.5 * sc, bh[1] + 0.12 * sc], fill=(14, 12, 16, 230))
    return whale('sperm', pts, None, fluke_s, dorsal_s, pect_s, color, face, extra=extra_s, fur=0.12, wr=0.22, wr_f=(5.0, 1.4), merge_fluke=True, stock_cut=(6.2, 7.8), merge_dorsal=True)

SPECIES = {'dog': dog('lab'), 'rat': rat('brown'), 'bear': bear('polar'), 'seal': seal('harbour'), 'walrus': walrus('pacific'), 'orca': orca(), 'blue': blue(), 'sperm': sperm()}
