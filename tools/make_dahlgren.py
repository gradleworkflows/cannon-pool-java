"""Dahlgren guns (US Navy, 1850s-60s): black cast-iron 'soda bottle' tubes on riveted painted-iron slide carriages.
The barrel is drawn by hand in tools/pe.py from the user's photographs (tools/hand/<key>_sil/_groove/_loop.png) and shaded by make_paixhans.barrel_hand (cylinder shading, texture, rust),
here in black enamel. The carriage is built from plates: riveted cheek with the trunnion cap, slide beam with stiffeners, bracket legs.
Art is drawn muzzle RIGHT and flipped (the game wants these muzzle-left: 'nat' list in GfxShip). Writes res/art/CANNON_ART_<key>.png (barrel) and _k (carriage);
python3 tools/make_dahlgren.py [key ...]"""
import numpy as np, json, os, sys, math
from PIL import Image, ImageOps
from scipy.ndimage import gaussian_filter
from relief import blur, lit, Sculpt
import make_paixhans as P
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art'); PPM = 180
BLACK_D = np.array([16, 17, 20], np.float32); BLACK_M = np.array([27, 29, 34], np.float32); BLACK_L = np.array([46, 50, 58], np.float32); BLACK_R = np.array([70, 44, 30], np.float32)
PAINT = np.array([164, 166, 162], np.float32)

# measurements in px at 180 px/m, from the photographs; trunnion = (0, 0), x towards the muzzle, y down
GUNS = {
    'dahlgren20': dict(up=3.133, carriage='slide20', ground=492),
    'dahlgren8': dict(up=1.416, carriage='slide8', ground=494, pxm=298, ppx=422, hole=(52, 112, 11)),     # 6,500 lb 8-inch: 298 px/m found from its mass (length 2.99 m); the carriage is the Charleston photograph at 1.444 px per photo px
    'dahlgren8r': dict(up=1.85, carriage='slide8r', ground=247, pxm=298, ppx=551),     # the converted 8-inch rifle (11-inch tube, 1876) on its geared slide; photo scale 0.542 sprite px per view px
    'dahlgren11': dict(up=2.466, carriage='cheek11', ground=262, pxm=298, ppx=735),     # XI-inch Monitor turret gun (Endicott lithograph); the print exaggerates the girth, so the radii are scaled to the real 7,121 kg at 4.09 m
    'dahlgren32': dict(up=1.61, carriage='pivot32', ground=215, pxm=330, ppx=533),          # 4,500 lb 32-pounder: scale 330 px/m found from its mass (length 2.70 m); the muzzle is 533 px from the trunnion
}

def paint_rivet(S, x, y, r=3.2, h=7): S.shape(lambda d: d.ellipse([x - r, y - r, x + r, y + r], fill=1), h, 0.7, 'plus')

def rivet_line(S, p0, p1, step=22):
    n = max(2, int(math.hypot(p1[0] - p0[0], p1[1] - p0[1]) / step))
    for i in range(n + 1): paint_rivet(S, p0[0] + (p1[0] - p0[0]) * i / n, p0[1] + (p1[1] - p0[1]) * i / n)

def inset(poly, d):
    cx = sum(p[0] for p in poly) / len(poly); cy = sum(p[1] for p in poly) / len(poly); out = []
    for (x, y) in poly:
        L = math.hypot(x - cx, y - cy) or 1; out.append((x + (cx - x) / L * d, y + (cy - y) / L * d))
    return out

def slide20(g, CW, CH, PX, PY):
    """the 20-inch's turret slide carriage (photograph): a riveted iron cheek with a sloping top, trunnion cap and gear housing, on a long riveted box beam with stiffeners and two bracket legs"""
    rng = np.random.default_rng(1864); S = Sculpt(CW, CH); T = lambda x, y: (PX + x, PY + y); GR = PY + g['ground']
    plate = np.zeros((CH, CW), np.float32); dark = np.zeros((CH, CW), np.float32)
    def poly(pts, h, rad=2.0, mark=True):
        m = S.shape(lambda d: d.polygon([T(*p) for p in pts], fill=1), h, rad, solid=True)
        if mark: plate[:] = np.maximum(plate, m)
        return m
    # bracket legs under the beam (drawn first, the beam overlaps their tops): a slim plate with a curved cut-out
    for x0, x1 in ((-448, -198), (7, 222)):
        poly([(x0, 280), (x1, 280), (x1, g['ground']), (x1 - 40, g['ground']), (x1 - 70, g['ground'] - 100), (x0 + 70, g['ground'] - 100), (x0 + 40, g['ground']), (x0, g['ground'])], 14)
        rivet_line(S, T(x0 + 12, 300), T(x0 + 12, g['ground'] - 120), 24); rivet_line(S, T(x1 - 12, 300), T(x1 - 12, g['ground'] - 120), 24)
    # the slide beam: a long box beam with a top flange
    poly([(-538, 265), (222, 265), (222, 385), (-538, 385)], 18)
    S.shape(lambda d: d.line([T(-538, 275), T(222, 275)], fill=1, width=3), 5, 0.8, 'cut'); S.shape(lambda d: d.line([T(-538, 376), T(222, 376)], fill=1, width=3), 5, 0.8, 'cut')
    rivet_line(S, T(-528, 285), T(212, 285), 26); rivet_line(S, T(-528, 366), T(212, 366), 26)
    for x in (-420, -250, -90, 60, 190):                                                                           # vertical stiffeners with a double row of rivets
        S.shape(lambda d: d.rectangle([T(x - 12, 290)[0], T(x - 12, 290)[1], T(x + 12, 360)[0], T(x + 12, 360)[1]], fill=1), 8, 1.0, 'plus')
        rivet_line(S, T(x - 7, 296), T(x - 7, 356), 20); rivet_line(S, T(x + 7, 296), T(x + 7, 356), 20)
    # the cheek
    cheek = [(-438, 262), (-70, -8), (30, -8), (85, 5), (172, 262)]
    poly(cheek, 24); S.shape(lambda d: d.line([T(-438, 262), T(-70, -8), T(30, -8), T(85, 5), T(172, 262)], fill=1, width=4), 9, 1.0, 'plus')      # the edge flange
    rivet_line(S, T(-418, 252), T(-80, 6), 24); rivet_line(S, T(-60, 254), T(150, 252), 24); rivet_line(S, T(82, 26), T(158, 244), 24)
    for (a, b, c_) in (((-380, 238), (-100, 238), 0),): rivet_line(S, T(*a), T(*b), 26)
    # the trunnion cap: a big round plate with its own rim, and the gear housing below
    for (cx, cy, R) in ((0, 0, 48), (62, 208, 42)):
        d_ = S.shape(lambda d: d.ellipse([PX + cx - R, PY + cy - R, PX + cx + R, PY + cy + R], fill=1), 34, 1.6, solid=True); dark[:] = np.maximum(dark, d_ * 0.6)
        S.shape(lambda d: d.ellipse([PX + cx - R + 6, PY + cy - R + 6, PX + cx + R - 6, PY + cy + R - 6], outline=1, width=3), 6, 0.8, 'cut')
        S.shape(lambda d: d.ellipse([PX + cx - 10, PY + cy - 10, PX + cx + 10, PY + cy + 10], fill=1), 10, 0.8, 'plus')
        for a in np.arange(0, 2 * math.pi, math.pi / 4): paint_rivet(S, PX + cx + (R - 12) * math.cos(a), PY + cy + (R - 12) * math.sin(a), 2.6, 5)
    gw = S.shape(lambda d: d.ellipse([PX - 368 - 36, PY + 230 - 36, PX - 368 + 36, PY + 230 + 36], fill=1), 30, 1.4, solid=True); dark[:] = np.maximum(dark, gw)      # the elevating gear wheel
    for a in np.arange(0, 2 * math.pi, math.pi / 4): S.shape(lambda d: d.line([T(-368, 230), T(-368 + 32 * math.cos(a), 230 + 32 * math.sin(a))], fill=1, width=3), 6, 0.6, 'cut')
    S.shape(lambda d: d.ellipse([PX - 368 - 9, PY + 230 - 9, PX - 368 + 9, PY + 230 + 9], fill=1), 12, 0.7, 'plus')
    S.shape(lambda d: d.line([T(20, 100), T(46, 112)], fill=1, width=7), 8, 1.0, 'plus'); S.shape(lambda d: d.line([T(34, 86), T(34, 130)], fill=1, width=7), 8, 1.0, 'plus')     # the little cross lever on the cheek
    # colour: light-grey paint, streaks of rust and rain, dark iron for the discs and the gear
    H = S.H; A = np.clip(S.A, 0, 1)
    def nz(sy, sx):
        n = rng.random((CH // sy + 2, CW // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((CW, CH), Image.BICUBIC))
    t = (nz(40, 60) * 0.5 + nz(12, 16) * 0.3 + nz(3, 3) * 0.2); streak = np.asarray(Image.fromarray(rng.random((4, CW // 5 + 2)).astype(np.float32), 'F').resize((CW, CH), Image.BICUBIC))
    base = PAINT[None, None, :] * (0.82 + 0.3 * t[..., None]) * (0.94 + 0.12 * streak[..., None])
    rust = np.clip((nz(6, 6) - 0.72) * 3.0, 0, 1) * np.clip(t * 1.4 - 0.5, 0, 1) * 0.6; base = base * (1 - rust[..., None]) + np.array([120, 84, 58], np.float32) * rust[..., None]
    dk = np.clip(dark, 0, 1)[..., None]; base = base * (1 - dk) + np.array([40, 42, 48], np.float32) * (0.8 + 0.4 * t[..., None]) * dk
    return lit(H, base.astype(np.float32), A, spec=0.10, amb=0.46, k=1.0, ao=0.7)

EXT = 75
def pivot32(g, CW, CH, PX, PY):
    """the small Dahlgren's iron pivot carriage (photograph): a cast cheek with a row of round lightening holes along its sloping top, the trunnion cap, a riveted front upright and a rear foot with eyes"""
    rng = np.random.default_rng(1855); S = Sculpt(CW, CH); T = lambda x, y: (PX + x, PY + y); GR = g['ground']
    cheek = [(-358, 148), (-308, 126), (-258, 92), (-198, 52), (-128, 18), (-58, 4), (-18, 8), (52, 30), (52, GR)] + [(-45 - 150 * t / 14, GR - 62 * math.sin(math.pi * t / 14) ** 0.8) for t in range(0, 15)] + [(-203, GR), (-232, GR - 22), (-353, GR - 28)]
    S.shape(lambda d: d.polygon([T(*p) for p in cheek], fill=1), 20, 2.0, solid=True)
    S.shape(lambda d: d.line([T(*p) for p in cheek[:7]], fill=1, width=5), 8, 1.0, 'plus')                              # the cast edge rib along the top
    HOLES = {'light': ((-163, 65), (-258, 138)), 'three': ((-120, 36), (-190, 84), (-258, 138))}.get(g.get('var'), ((-108, 30), (-163, 65), (-213, 105), (-258, 138)))
    HR = 17 if g.get('var') == 'light' else 22
    for (x, y) in HOLES:                                                                                                # the lightening holes
        S.shape(lambda d: d.ellipse([PX + x - HR, PY + y - HR, PX + x + HR, PY + y + HR], fill=1), 24, 1.2, 'cut'); S.A = S.A * (1 - S.mask(lambda d: d.ellipse([PX + x - HR + 2, PY + y - HR + 2, PX + x + HR - 2, PY + y + HR - 2], fill=1)))
    S.shape(lambda d: d.rectangle([PX - 40, PY + 36, PX + 52, PY + GR], fill=1), 8, 1.2, 'plus', solid=True)            # the front upright, a heavier casting bolted on
    if g['carriage'] == 'pivot32':                                                                                    # the pivot bar runs on down through the deck
        S.shape(lambda d: d.rectangle([PX - 22, PY + GR - 2, PX + 34, PY + GR + EXT], fill=1), 8, 1.0, 'plus', solid=True)
        S.shape(lambda d: d.rectangle([PX - 52, PY + GR - 4, PX + 64, PY + GR + 8], fill=1), 8, 1.0, 'plus', solid=True)   # the deck collar plate
        for x in (PX - 40, PX + 52): paint_rivet(S, x, PY + GR + 2, 4.0, 8)
    for y in np.arange(PY + 56, PY + GR - 10, 24): paint_rivet(S, PX + 40, y, 4.0, 8); paint_rivet(S, PX - 28, y, 4.0, 8)
    for y in (PY + GR - 36, PY + GR - 78): S.shape(lambda d: d.ellipse([PX - 220, PY + y - 14, PX - 192, PY + y + 14], outline=1, width=5), 10, 0.8, 'plus')      # eyes on the rear foot
    S.shape(lambda d: d.ellipse([PX - 345, PY + 150, PX - 305, PY + 190], fill=1), 14, 1.0, 'plus')
    for (cx, cy, R) in ((0, 0, 33),):                                                                                  # the trunnion cap
        S.shape(lambda d: d.ellipse([PX + cx - R, PY + cy - R, PX + cx + R, PY + cy + R], fill=1), 30, 1.4, solid=True)
        S.shape(lambda d: d.ellipse([PX + cx - R + 5, PY + cy - R + 5, PX + cx + R - 5, PY + cy + R - 5], outline=1, width=3), 6, 0.8, 'cut')
        for a in np.arange(0, 2 * math.pi, math.pi / 2): paint_rivet(S, PX + cx + (R + 4) * math.cos(a + 0.6), PY + cy + (R + 4) * math.sin(a + 0.6), 4.0, 10)
    H = S.H; A = np.clip(S.A, 0, 1)
    def nz(sy, sx):
        n = rng.random((CH // sy + 2, CW // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((CW, CH), Image.BICUBIC))
    t = nz(30, 40) * 0.6 + nz(8, 10) * 0.4; base = np.stack([BLACK_M * (0.8 + 0.5 * t[..., i]) for i in range(1)] * 1, -1)[..., 0, :] if False else BLACK_M[None, None, :] * (0.75 + 0.6 * t[..., None])
    rust = np.clip((nz(5, 5) - 0.74) * 3.0, 0, 1) * 0.5; base = base * (1 - rust[..., None]) + BLACK_R * rust[..., None]
    return lit(H, base.astype(np.float32), A, spec=0.12, amb=0.44, k=1.1, ao=0.7)

def slide8(g, CW, CH, PX, PY):
    """the 8-inch's riveted slide carriage (Charleston photograph, painted light grey): a long deep girder sloping down to the muzzle, a trapezoid cheek plate with the black trunnion cap and a black hand wheel, a truck leg under the front and a bracket with a black roller at the rear"""
    rng = np.random.default_rng(1861); S = Sculpt(CW, CH); K = 1.444
    T = lambda x, y: (PX + (x - 570) * K, PY + (y - 143) * K)
    dark = np.zeros((CH, CW), np.float32)
    def poly(pts, h, rad=2.0): return S.shape(lambda d: d.polygon([T(*p) for p in pts], fill=1), h, rad, solid=True)
    def disc(cx, cy, R, h=30, black=True):
        x, y = T(cx, cy); R *= K
        m = S.shape(lambda d: d.ellipse([x - R, y - R, x + R, y + R], fill=1), h, 1.4, solid=True)
        if black: dark[:] = np.maximum(dark, m)
        return x, y, R
    # the two truck legs and the muzzle-end frame, all standing on one ground line (y 485); each wheel is held by its own fork with a hub boss
    def fork(x0, x1, ytop, cy, R, h=12):
        poly([(x0, ytop), (x1, ytop), (x1, cy - 2), ((x0 + x1) / 2 + 9, cy + 9), ((x0 + x1) / 2 - 9, cy + 9), (x0, cy - 2)], h)
        S.shape(lambda d: d.line([T(x0 + 5, ytop + 4), T(x0 + 5, cy - 6)], fill=1, width=2), 4, 0.6, 'cut')
        return (x0 + x1) / 2
    for (x0, x1, cy, R) in ((356, 396, 462, 23), (434, 470, 466, 19)):
        cx = fork(x0, x1, 372, cy, R); x, y, R_ = disc(cx, cy, R, 24)
        S.shape(lambda d: d.ellipse([x - 9, y - 9, x + 9, y + 9], fill=1), 12, 0.8, 'plus'); S.shape(lambda d: d.ellipse([x - 3, y - 3, x + 3, y + 3], fill=1), 6, 0.6, 'cut')
    poly([(690, 392), (800, 392), (800, 485), (888, 485), (888, 392), (888, 392), (800, 392)], 12)                         # the muzzle-end frame: a deep end plate ...
    poly([(690, 392), (800, 392), (800, 485), (770, 485), (745, 450), (715, 418)], 12)                                      # ... with a curved gusset sweeping back under the girder
    poly([(792, 400), (896, 400), (896, 488), (792, 488)], 16); rivet_line(S, T(802, 410), T(886, 410), 20); rivet_line(S, T(802, 478), T(886, 478), 20)
    x, y, R_ = disc(844, 450, 30, 26); S.shape(lambda d: d.ellipse([x - 16, y - 16, x + 16, y + 16], fill=1), 14, 0.9, 'plus'); S.shape(lambda d: d.ellipse([x - 5, y - 5, x + 5, y + 5], fill=1), 7, 0.6, 'cut')
    # the girder, sloping down to the muzzle (right)
    poly([(40, 290), (880, 351), (880, 412), (40, 362)], 18)
    S.shape(lambda d: d.line([T(40, 292), T(880, 353)], fill=1, width=7), 8, 1.0, 'plus')                              # top flange
    S.shape(lambda d: d.line([T(40, 359), T(880, 409)], fill=1, width=4), 6, 0.8, 'cut')
    for x in (350, 800): S.shape(lambda d: d.line([T(x, 292 + (x - 40) * 0.0726), T(x, 362 + (x - 40) * 0.0595)], fill=1, width=3), 5, 0.8, 'cut')   # plate joints
    for x in np.arange(60, 870, 44):
        paint_rivet(S, *T(x, 304 + (x - 40) * 0.0726), 3.4, 7); paint_rivet(S, *T(x, 348 + (x - 40) * 0.062), 3.4, 7)
    # the cheek plate and its diagonal brace
    poly([(298, 147), (313, 147), (340, 270), (300, 292)], 12)
    cheek = [(283, 298), (545, 141), (603, 160), (618, 332), (283, 335)]
    poly(cheek, 24); S.shape(lambda d: d.line([T(*p) for p in cheek[:4]], fill=1, width=5), 8, 1.0, 'plus')
    rivet_line(S, T(300, 292), T(540, 152), 22); rivet_line(S, T(556, 156), T(604, 322), 24); rivet_line(S, T(300, 318), T(604, 322), 24)
    for (x, y) in ((420, 250), (470, 215), (380, 290), (500, 280), (440, 300)): paint_rivet(S, *T(x, y), 3.4, 7)
    disc(570, 143, 24, 34); disc(568, 300, 28, 26)                                                                       # trunnion cap, hand wheel
    x, y = T(568, 300)
    for a in np.arange(0, 2 * math.pi, math.pi / 5): S.shape(lambda d: d.line([(x + 6 * math.cos(a), y + 6 * math.sin(a)), (x + 36 * math.cos(a), y + 36 * math.sin(a))], fill=1, width=4), 7, 0.7, 'cut')
    S.shape(lambda d: d.ellipse([x - 8, y - 8, x + 8, y + 8], fill=1), 12, 0.7, 'plus')
    x, y = T(570, 143); S.shape(lambda d: d.ellipse([x - 24, y - 24, x + 24, y + 24], outline=1, width=3), 6, 0.8, 'cut')
    H = S.H; A = np.clip(S.A, 0, 1)
    def nz(sy, sx):
        n = rng.random((CH // sy + 2, CW // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((CW, CH), Image.BICUBIC))
    t = (nz(40, 60) * 0.5 + nz(12, 16) * 0.3 + nz(3, 3) * 0.2); streak = np.asarray(Image.fromarray(rng.random((4, CW // 5 + 2)).astype(np.float32), 'F').resize((CW, CH), Image.BICUBIC))
    base = PAINT[None, None, :] * (0.84 + 0.28 * t[..., None]) * (0.95 + 0.1 * streak[..., None])
    rust = np.clip((nz(6, 6) - 0.74) * 3.0, 0, 1) * np.clip(t * 1.4 - 0.5, 0, 1) * 0.5; base = base * (1 - rust[..., None]) + np.array([120, 84, 58], np.float32) * rust[..., None]
    dk = np.clip(dark, 0, 1)[..., None]; base = base * (1 - dk) + BLACK_M * (0.75 + 0.6 * t[..., None]) * dk
    return lit(H, base.astype(np.float32), A, spec=0.10, amb=0.46, k=1.0, ao=0.7)

def slide8r(g, CW, CH, PX, PY):
    """the geared slide of the 8-inch rifle (museum photograph): a low riveted box girder, a big cheek with the trunnion boss, a pillar with the black hand wheel and toothed gear at the front, a big spoked traverse wheel hung under the girder on its housing, and the upper rail with its bracket and roller at the rear"""
    rng = np.random.default_rng(1876); S = Sculpt(CW, CH); K = 0.542
    T = lambda x, y: (PX + (x - 885) * K, PY + (y - 545) * K)
    dark = np.zeros((CH, CW), np.float32)
    def poly(pts, h, rad=2.0): return S.shape(lambda d: d.polygon([T(*p) for p in pts], fill=1), h, rad, solid=True)
    def disc(cx, cy, R, h=30, black=False):
        x, y = T(cx, cy); R *= K
        m = S.shape(lambda d: d.ellipse([x - R, y - R, x + R, y + R], fill=1), h, 1.4, solid=True)
        if black: dark[:] = np.maximum(dark, m)
        return x, y, R
    def ring(cx, cy, R, w, black=True):
        x, y = T(cx, cy); R *= K
        m = S.shape(lambda d: d.ellipse([x - R, y - R, x + R, y + R], outline=1, width=max(2, int(w * K))), 18, 1.2, solid=True)
        if black: dark[:] = np.maximum(dark, m)
    GY = 1000
    # the rear roller on its fork, standing on the ground
    poly([(1585, 842), (1700, 842), (1700, 930), (1670, 950), (1615, 950), (1585, 930)], 12)
    x, y, R_ = disc(1642, 948, 52, 24, True); S.shape(lambda d: d.ellipse([x - 12, y - 12, x + 12, y + 12], fill=1), 10, 0.8, 'plus')
    # the girder
    poly([(0, 738), (1790, 738), (1790, 846), (0, 852)], 16)
    S.shape(lambda d: d.line([T(0, 741), T(1790, 741)], fill=1, width=5), 7, 0.9, 'plus'); S.shape(lambda d: d.line([T(0, 835), T(1790, 832)], fill=1, width=3), 5, 0.8, 'cut')
    for x in (300, 700, 1200, 1500): S.shape(lambda d: d.line([T(x, 744), T(x, 846)], fill=1, width=3), 5, 0.8, 'cut')
    for x in np.arange(30, 1780, 80): paint_rivet(S, *T(x, 760), 3.2, 6); paint_rivet(S, *T(x, 826), 3.2, 6)
    # the upper rail with its bracket and roller (rear)
    poly([(1040, 606), (1585, 606), (1585, 700), (1040, 700)], 12); S.shape(lambda d: d.line([T(1040, 612), T(1585, 612)], fill=1, width=4), 6, 0.8, 'plus')
    poly([(1480, 588), (1590, 588), (1610, 690), (1500, 706)], 14)
    disc(1695, 690, 46, 22)
    for x in np.arange(1070, 1580, 60): paint_rivet(S, *T(x, 690), 3.0, 6)
    poly([(1040, 700), (1100, 700), (1100, 738), (1040, 738)], 8)
    # the cheek plate with the big trunnion boss and the gear housings
    cheek = [(190, 598), (755, 508), (800, 470), (1040, 640), (1040, 738), (190, 738)]
    poly(cheek, 22); S.shape(lambda d: d.line([T(*p) for p in cheek[:3]], fill=1, width=5), 8, 1.0, 'plus')
    rivet_line(S, T(210, 632), T(740, 548), 40); rivet_line(S, T(210, 722), T(1030, 722), 42)
    for (x, y) in ((420, 690), (580, 640), (680, 690), (760, 700)): paint_rivet(S, *T(x, y), 3.6, 7)
    disc(885, 545, 135, 32); x, y, R_ = disc(885, 545, 84, 12, True)
    S.shape(lambda d: d.ellipse([x - R_ - 4, y - R_ - 4, x + R_ + 4, y + R_ + 4], outline=1, width=3), 6, 0.8, 'cut')
    for a in np.arange(0, 2 * math.pi, math.pi / 3): paint_rivet(S, *T(885 + 114 * math.cos(a + 0.4), 545 + 114 * math.sin(a + 0.4)), 4.2, 8)
    S.shape(lambda d: d.rectangle([x + 3, y - 6, x + 17, y + 6], fill=1), 8, 0.7, 'plus')
    disc(985, 668, 55, 26); disc(925, 775, 50, 26); x, y, R_ = disc(985, 668, 22, 10); S.shape(lambda d: d.ellipse([x - 6, y - 6, x + 6, y + 6], fill=1), 8, 0.6, 'cut')
    # the front pillar (a heavy box casting) with the hand wheel on top and the toothed gear at its foot
    poly([(200, 690), (395, 690), (395, GY - 10), (200, GY - 10)], 20); S.shape(lambda d: d.line([T(212, 700), T(212, GY - 24)], fill=1, width=3), 5, 0.8, 'cut')
    rivet_line(S, T(380, 702), T(380, GY - 24), 34)
    x, y, R_ = disc(320, 905, 96, 28, True)
    for a in np.arange(0, 2 * math.pi, math.pi / 12): S.shape(lambda d: d.line([(x + R_ * 0.88 * math.cos(a), y + R_ * 0.88 * math.sin(a)), (x + R_ * math.cos(a), y + R_ * math.sin(a))], fill=1, width=3), 5, 0.6, 'cut')
    S.shape(lambda d: d.ellipse([x - 16, y - 16, x + 16, y + 16], fill=1), 12, 0.8, 'plus')
    ring(285, 668, 68, 14); x, y = T(285, 668)
    for a in np.arange(0, 2 * math.pi, math.pi / 3): S.shape(lambda d: d.line([(x, y), (x + 68 * K * math.cos(a), y + 68 * K * math.sin(a))], fill=1, width=3), 6, 0.7, 'plus'); dark[:] = np.maximum(dark, S.mask(lambda d: d.line([(x, y), (x + 68 * K * math.cos(a), y + 68 * K * math.sin(a))], fill=1, width=3)))
    # the big spoked traverse wheel hung under the girder, black toothed rim, light swirl spokes
    x, y, R_ = disc(918, 880, 120, 30, True); S.shape(lambda d: d.ellipse([x - R_ * .88, y - R_ * .88, x + R_ * .88, y + R_ * .88], fill=1), 8, 0.8, 'plus')
    for a in np.arange(0, 2 * math.pi, 2 * math.pi / 5):
        ex, ey = x + R_ * 0.52 * math.cos(a + 0.5), y + R_ * 0.52 * math.sin(a + 0.5); S.shape(lambda d: d.ellipse([ex - R_ * .27, ey - R_ * .27, ex + R_ * .27, ey + R_ * .27], fill=1), 20, 1.0, 'cut')
    for a in np.arange(0, 2 * math.pi, math.pi / 28): S.shape(lambda d: d.line([(x + R_ * 0.93 * math.cos(a), y + R_ * 0.93 * math.sin(a)), (x + R_ * math.cos(a), y + R_ * math.sin(a))], fill=1, width=2), 4, 0.5, 'cut')
    S.shape(lambda d: d.ellipse([x - 22, y - 22, x + 22, y + 22], fill=1), 14, 0.9, 'plus'); S.shape(lambda d: d.ellipse([x - 7, y - 7, x + 7, y + 7], fill=1), 8, 0.6, 'cut')
    H = S.H; A = np.clip(S.A, 0, 1)
    def nz(sy, sx):
        n = rng.random((CH // sy + 2, CW // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((CW, CH), Image.BICUBIC))
    t = (nz(40, 60) * 0.5 + nz(12, 16) * 0.3 + nz(3, 3) * 0.2)
    base = PAINT[None, None, :] * (0.84 + 0.28 * t[..., None])
    rust = np.clip((nz(6, 6) - 0.74) * 3.0, 0, 1) * np.clip(t * 1.4 - 0.5, 0, 1) * 0.5; base = base * (1 - rust[..., None]) + np.array([120, 84, 58], np.float32) * rust[..., None]
    dk = np.clip(dark, 0, 1)[..., None]; base = base * (1 - dk) + BLACK_M * (0.75 + 0.6 * t[..., None]) * dk
    return lit(H, base.astype(np.float32), A, spec=0.10, amb=0.46, k=1.0, ao=0.7)

def cheek11(g, CW, CH, PX, PY):
    """the XI-inch's turret carriage (Endicott lithograph): a dark riveted iron cheek plate with a curved cut-out for the breech, the trunnion cap on its top edge, round cover plates and a hand wheel, standing on a low riveted sled"""
    rng = np.random.default_rng(1862); S = Sculpt(CW, CH); K = 1.6
    T = lambda x, y: (PX + x * K, PY + y * K)
    light = np.zeros((CH, CW), np.float32)
    def poly(pts, h, rad=2.0): return S.shape(lambda d: d.polygon([T(*p) for p in pts], fill=1), h, rad, solid=True)
    def disc(cx, cy, R, h=26, lt=True):
        x, y = T(cx, cy); R *= K
        m = S.shape(lambda d: d.ellipse([x - R, y - R, x + R, y + R], fill=1), h, 1.4, solid=True)
        if lt: light[:] = np.maximum(light, m)
        return x, y, R
    poly([(-215, 133), (150, 133), (150, 158), (-215, 158)], 14); S.shape(lambda d: d.line([T(-215, 136), T(150, 136)], fill=1, width=4), 6, 0.8, 'cut')
    for x in np.arange(-200, 150, 36): paint_rivet(S, *T(x, 146), 3.2, 6)
    cheek = [(-182, 138), (-182, 90), (-165, 86), (-125, 68), (-82, 40), (-45, 15), (-8, -2), (123, -5), (123, 138)]
    poly(cheek, 24); S.shape(lambda d: d.line([T(*p) for p in cheek[:-1]], fill=1, width=5), 8, 1.0, 'plus')
    rivet_line(S, T(-172, 128), T(-172, 96), 20); rivet_line(S, T(-150, 98), T(-45, 36), 20); rivet_line(S, T(-30, 14), T(112, 8), 20); rivet_line(S, T(112, 20), T(112, 128), 20); rivet_line(S, T(-172, 130), T(112, 130), 24)
    for (cx, cy, R) in ((93, 23, 22), (76, 95, 22), (-149, 118, 22)):
        x, y, R_ = disc(cx, cy, R); S.shape(lambda d: d.ellipse([x - R_ * .72, y - R_ * .72, x + R_ * .72, y + R_ * .72], outline=1, width=3), 6, 0.8, 'cut'); S.shape(lambda d: d.ellipse([x - 5, y - 5, x + 5, y + 5], fill=1), 8, 0.7, 'plus')
    x, y, R_ = disc(0, 0, 36, 30)                                                                                     # the trunnion cap
    S.shape(lambda d: d.ellipse([x - R_ * .8, y - R_ * .8, x + R_ * .8, y + R_ * .8], outline=1, width=3), 6, 0.8, 'cut')
    S.shape(lambda d: d.polygon([(x, y - R_ * .45), (x + R_ * .4, y + R_ * .3), (x - R_ * .4, y + R_ * .3)], outline=1), 4, 0.5, 'cut')
    x, y, R_ = disc(-5, 108, 31, 24, False)                                                                          # the hand wheel with its fan
    for a in np.arange(0, 2 * math.pi, math.pi / 2): S.shape(lambda d: d.line([(x, y), (x + R_ * .85 * math.cos(a + .5), y + R_ * .85 * math.sin(a + .5))], fill=1, width=7), 8, 0.8, 'cut')
    S.shape(lambda d: d.ellipse([x - 7, y - 7, x + 7, y + 7], fill=1), 10, 0.7, 'plus')
    H = S.H; A = np.clip(S.A, 0, 1)
    def nz(sy, sx):
        n = rng.random((CH // sy + 2, CW // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((CW, CH), Image.BICUBIC))
    t = (nz(40, 60) * 0.5 + nz(12, 16) * 0.3 + nz(3, 3) * 0.2)
    base = np.array([62, 64, 70], np.float32)[None, None, :] * (0.8 + 0.4 * t[..., None])
    rust = np.clip((nz(6, 6) - 0.76) * 3.0, 0, 1) * 0.4; base = base * (1 - rust[..., None]) + BLACK_R * rust[..., None]
    lt = np.clip(light, 0, 1)[..., None]; base = base * (1 - lt) + np.array([128, 130, 136], np.float32) * (0.85 + 0.3 * t[..., None]) * lt
    return lit(H, base.astype(np.float32), A, spec=0.10, amb=0.46, k=1.0, ao=0.7)

def screw11(g, CW, CH, PX, PY):
    """the elevating screw at the breech (lithograph): a threaded column standing on a foot behind the sled, with its nut block; drawn BEHIND the barrel so the breech hides its top as the gun elevates"""
    rng = np.random.default_rng(1863); S = Sculpt(CW, CH); T = lambda x, y: (PX + x, PY + y)
    X0 = -398
    S.shape(lambda d: d.polygon([T(-460, 253), T(-340, 253), T(-340, 225), T(-352, 215), T(-448, 215), T(-460, 228)], fill=1), 16, 1.6, solid=True)
    S.shape(lambda d: d.line([T(-340, 232), T(-345, 232)], fill=1, width=1), 2, 0.5, 'cut')
    S.shape(lambda d: d.rectangle([T(X0 - 17, 150)[0], T(X0 - 17, 150)[1], T(X0 + 17, 215)[0], T(X0 + 17, 215)[1]], fill=1), 18, 1.4, solid=True)       # the nut block
    for y in (160, 180, 200): paint_rivet(S, *T(X0 - 8, y), 3.0, 6); paint_rivet(S, *T(X0 + 8, y), 3.0, 6)
    col = S.shape(lambda d: d.rectangle([T(X0 - 12, -178)[0], T(X0 - 12, -178)[1], T(X0 + 12, 152)[0], T(X0 + 12, 152)[1]], fill=1), 30, 1.0, solid=True)    # the threaded column
    for y in np.arange(-172, 150, 7.0): S.shape(lambda d: d.line([T(X0 - 12, y), T(X0 + 12, y + 3)], fill=1, width=3), 5, 0.9, 'cut')
    S.shape(lambda d: d.rectangle([T(X0 - 42, -196)[0], T(X0 - 42, -196)[1], T(X0 + 42, -180)[0], T(X0 + 42, -180)[1]], fill=1), 14, 1.2, solid=True)         # the T handle at the top
    for dx in (-42, 42): S.shape(lambda d: d.ellipse([T(X0 + dx - 9, -197)[0], T(X0 + dx - 9, -197)[1], T(X0 + dx + 9, -179)[0], T(X0 + dx + 9, -179)[1]], fill=1), 12, 1.0, solid=True)
    H = S.H; A = np.clip(S.A, 0, 1)
    def nz(sy, sx):
        n = rng.random((CH // sy + 2, CW // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((CW, CH), Image.BICUBIC))
    t = (nz(40, 60) * 0.5 + nz(12, 16) * 0.3 + nz(3, 3) * 0.2)
    base = np.array([70, 72, 78], np.float32)[None, None, :] * (0.8 + 0.4 * t[..., None])
    return lit(H, base.astype(np.float32), A, spec=0.14, amb=0.44, k=1.1, ao=0.7)

def screw_gen(g, CW, CH, PX, PY):
    """an elevating screw behind the breech for the rifles that have one: threaded column, nut block, foot and T handle (drawn behind the barrel)"""
    X0, yfoot, ytop = g['screw']; rng = np.random.default_rng(1866); S = Sculpt(CW, CH); T = lambda x, y: (PX + x, PY + y)
    S.shape(lambda d: d.polygon([T(X0 - 44, yfoot + 6), T(X0 + 44, yfoot + 6), T(X0 + 44, yfoot - 10), T(X0 + 34, yfoot - 18), T(X0 - 34, yfoot - 18), T(X0 - 44, yfoot - 10)], fill=1), 16, 1.6, solid=True)
    S.shape(lambda d: d.rectangle([T(X0 - 17, yfoot - 66)[0], T(X0 - 17, yfoot - 66)[1], T(X0 + 17, yfoot - 18)[0], T(X0 + 17, yfoot - 18)[1]], fill=1), 18, 1.4, solid=True)
    for y in (yfoot - 56, yfoot - 40, yfoot - 26): paint_rivet(S, *T(X0 - 8, y), 3.0, 6); paint_rivet(S, *T(X0 + 8, y), 3.0, 6)
    S.shape(lambda d: d.rectangle([T(X0 - 12, ytop)[0], T(X0 - 12, ytop)[1], T(X0 + 12, yfoot - 64)[0], T(X0 + 12, yfoot - 64)[1]], fill=1), 30, 1.0, solid=True)
    for y in np.arange(ytop + 6, yfoot - 66, 7.0): S.shape(lambda d: d.line([T(X0 - 12, y), T(X0 + 12, y + 3)], fill=1, width=3), 5, 0.9, 'cut')
    S.shape(lambda d: d.rectangle([T(X0 - 42, ytop - 18)[0], T(X0 - 42, ytop - 18)[1], T(X0 + 42, ytop - 2)[0], T(X0 + 42, ytop - 2)[1]], fill=1), 14, 1.2, solid=True)
    for dx in (-42, 42): S.shape(lambda d: d.ellipse([T(X0 + dx - 9, ytop - 19)[0], T(X0 + dx - 9, ytop - 19)[1], T(X0 + dx + 9, ytop - 1)[0], T(X0 + dx + 9, ytop - 1)[1]], fill=1), 12, 1.0, solid=True)
    H = S.H; A = np.clip(S.A, 0, 1)
    def nz(sy, sx):
        n = rng.random((CH // sy + 2, CW // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((CW, CH), Image.BICUBIC))
    t = (nz(40, 60) * 0.5 + nz(12, 16) * 0.3 + nz(3, 3) * 0.2)
    base = np.array([70, 72, 78], np.float32)[None, None, :] * (0.8 + 0.4 * t[..., None])
    return lit(H, base.astype(np.float32), A, spec=0.14, amb=0.44, k=1.1, ao=0.7)

def build(k):
    g = GUNS[k]; P.IRON_D, P.IRON_M, P.IRON_L, P.RUSTC = BLACK_D, BLACK_M, BLACK_L, BLACK_R
    img, meta = P.barrel_hand({'up': g.get('ppx', g['up'] * PPM) / PPM}, k); W, Hh = img.size
    if 'hole' in g:                                                                                              # the hole through the cascabel knob
        hx, hy, hr = g['hole']; a = np.asarray(img).copy(); yy, xx = np.mgrid[0:Hh, 0:W]; a[(xx - hx) ** 2 + (yy - hy) ** 2 < hr * hr, 3] = 0; img = Image.fromarray(a)
    idx = json.load(open(os.path.join(OUT, 'index.json'))); dk = g.get('donor', k)
    PX = {'dahlgren20': 560, 'dahlgren8': 800, 'dahlgren8r': 520, 'dahlgren11': 540}.get(dk, int(meta['px']) + 20); PY = {'dahlgren20': 150, 'dahlgren8': 140, 'dahlgren8r': 130, 'dahlgren11': 215}.get(dk, int(meta['py']) + 30); CW = {'dahlgren20': 1150, 'dahlgren8': 1280, 'dahlgren8r': 1100, 'dahlgren11': 1300}.get(dk, int(W + 40)); CH = PY + g['ground'] + 30 + (EXT if g['carriage'] == 'pivot32' else 0)
    big = Image.new('RGBA', (CW, CH)); big.paste(img, (int(round(PX - meta['px'])), int(round(PY - meta['py']))), img)
    car = {'slide20': slide20, 'slide8': slide8, 'slide8r': slide8r, 'cheek11': cheek11, 'pivot32': pivot32}[g['carriage']](g, CW, CH, PX, PY)
    def flip(im, m, W_): m = dict(m); m['px'] = W_ - 1 - m['px']; m['mx'] = W_ - 1 - m['mx']; return ImageOps.mirror(im), m
    fm = dict(meta); fm.pop('x0', None); f, fm = flip(img, fm, W); fn = f'CANNON_ART_{k}.png'; f.save(os.path.join(OUT, fn), optimize=True); fm['file'] = fn; idx['CANNON_ART'][k] = fm
    cm = dict(w=CW, h=CH, px=float(PX), py=float(PY), mx=float(PX + (g['up'] * PPM if 'ppx' not in g else g['ppx'])), my=float(PY), bot=float(PY + g['ground']))
    im2, m2 = flip(car, cm, CW); fn = f'CANNON_ART_{k}_k.png'; im2.save(os.path.join(OUT, fn), optimize=True); m2['file'] = fn; idx['CANNON_ART'][k + '_k'] = m2
    if dk == 'dahlgren11' or 'screw' in g:
        im3, m3 = flip((screw_gen if 'screw' in g else screw11)(g, CW, CH, PX, PY), cm, CW); fn = f'CANNON_ART_{k}_s.png'; im3.save(os.path.join(OUT, fn), optimize=True); m3['file'] = fn; idx['CANNON_ART'][k + '_s'] = m3
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1); print(k, f.size, im2.size)
    sheet = Image.new('RGBA', (CW, CH), (125, 155, 175, 255)); sheet.alpha_composite(big); sheet.alpha_composite(car); sheet.convert('RGB').resize((CW // 2, CH // 2), Image.LANCZOS).quantize(64).save(f'/tmp/{k}_sheet.png', optimize=True)

if __name__ == '__main__':
    for k in ([a for a in sys.argv[1:] if a in GUNS] or list(GUNS)): build(k)
