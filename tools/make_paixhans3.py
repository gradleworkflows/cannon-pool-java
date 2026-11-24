"""The three Paixhans variations of the Sytin war-encyclopedia plate "Bomb cannons" (tools/paixhans3_plate.png): the Prussian 25-pounder on its wheeled carriage, the French 22 cm on its iron slide and the Russian 3-pood on its casemate slide.
Each gun is traced from its engraving: the silhouette of the barrel (its top edge, mirrored about the bore axis, so what hides behind the carriage is still whole), the carriage cut from the drawing's own outline into the parts named below
(iron or wood, behind the barrel or in front of it), the engraving's lines cut into every part as grooves, and the girth set by the scale (the barrel's mass is the volume of that silhouette in iron minus the bore).
Everything is drawn muzzle RIGHT here and mirrored at the end (the game wants them muzzle-left).  python3 tools/make_paixhans3.py [key ...]
Writes tools/hand/<key>_{sil,groove,loop}.png (the barrel layers, editable in tools/pe.py), res/art/CANNON_ART_<key>.png, _b (behind the barrel) and _k (in front) and the index entries; prints the measures for Data.java"""
import numpy as np, json, os, sys, math
from PIL import Image, ImageOps, ImageDraw
from scipy.ndimage import gaussian_filter, gaussian_filter1d, binary_closing, binary_dilation, distance_transform_edt
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from relief import blur, lit, Sculpt
import make_paixhans as P
import make_howitzers as H
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art'); HAND = os.path.join(HERE, 'hand')
PLATE = os.path.join(HERE, 'paixhans3_plate.png')
K = 2.0                                                                                      # the sprite is the engraving enlarged 2x
IRONB = np.array([70, 74, 82], np.float32); WOODB = np.array([128, 92, 58], np.float32)

# ---- coordinates are the plate's own pixels; (x, y) lists are polygons, ('c', x, y, r) is a disc
GUNS = {
    'paix_prus': dict(box=(2, 22, 310, 162), mirror=False, xa=74, xb=304, axis=57.5, ytop=25, trun=(178, 58.5), ground=158, L=2.70, bore=0.223, emax=12, emin=-5,
        cut=[('rows', 154), ('rect', 70, 60, 90, 80)],
        hullmore=[('c', 178, 58.5, 14)],
        parts=[('cap', 'iron', 'f', 1.8, [('ann', 178, 58.5, 7, 13.5)], 'free'), ('capcore', 'iron', 'f', 2.3, [('c', 178, 58.5, 6)], 'free'), ('brace', 'iron', 'f', 1.6, [[(176, 63), (181, 67), (66, 133), (61, 129)]], 'free'),
               ('wheel_tyre', 'iron', 'b', 1.6, [('ann', 195, 106, 49.5, 52)], 'free'), ('wheel_hubcap', 'iron', 'b', 2.3, [('c', 195, 106, 5.5)], 'free'), ('axlebar', 'iron', 'b', 1.6, [[(195, 103), (195, 109), (86, 140), (84, 136)]], 'free'), ('wheel_hub', 'iron', 'b', 1.7, [('ann', 195, 106, 6.5, 10)], 'free'),
               ('wheel_felloe', 'wood', 'b', 1.0, [('ann', 195, 106, 38, 49.5)], 'free'), ('wheel_spokes', 'wood', 'b', 1.0, [('spokes', 195, 106, 9, 40, 12, 4.4, 6)], 'free'),
               ('plank', 'wood', 'b', 1.0, [[(46, 127), (60, 125), (100, 108), (135, 99), (172, 96), (174, 103), (136, 112), (106, 124), (98, 138), (64, 144), (46, 144)]], 'free'),
               ('bracket', 'wood', 'b', 0.95, [[(104, 79), (121, 79), (122, 100), (113, 129), (100, 129), (101, 100)]], 'free'),
               ('trail', 'wood', 'b', 1.0, [[(0, 0), (58, 0), (58, 400), (0, 400)]], 'lightcut')]),
    'paix_fr': dict(box=(318, 62, 630, 192), mirror=True, xa=326, xb=470, axis=90.5, ytop=66, trun=(401, 91), ground=188, mass=3600, bore=0.22, emax=12, emin=-5,
        cut=[('rows', 186), ('cols<', 388), ('rect', 544, 160, 566, 190), ('rect', 386, 161, 424, 190)],
        hullmore=[('c', 401, 91, 12), [(404, 97), (414, 93), (456, 134), (447, 139)]],
        parts=[('cap', 'iron', 'f', 1.8, [('ann', 401, 91, 6.5, 12)], 'free'), ('capcore', 'iron', 'f', 2.3, [('c', 401, 91, 5.5)], 'free'), ('frame', 'iron', 'f', 1.5, [[(386, 84), (472, 84), (472, 152), (386, 152)]]),
               ('rollpost', 'iron', 'f', 1.3, [[(551, 160), (558, 160), (558, 178), (551, 178)]], 'free'), ('roller', 'iron', 'f', 1.5, [('c', 554.5, 180, 7)], 'free'), ('rollhub', 'iron', 'f', 2.2, [('c', 554.5, 180, 2.5)], 'free'),
               ('pivotcol', 'iron', 'f', 1.2, [[(399, 160), (411, 160), (411, 178), (399, 178)]], 'free'), ('pivotbase', 'iron', 'f', 1.4, [[(390, 187), (420, 187), (415, 176), (395, 176)]], 'free'),
               ('slide', 'iron', 'f', 1.3, [[(0, 0), (700, 0), (700, 400), (0, 400)]])]),
    'paix_ru': dict(box=(108, 222, 520, 380), mirror=True, xa=112, xb=313, axis=249.5, ytop=226, trun=(208, 250), ground=377, mass=6388, bore=0.273, emax=10, emin=-3,
        cut=[('rows', 377), ('cols<', 160)],
        hullmore=[('c', 208, 250, 12), [(190, 245), (300, 245), (300, 276), (190, 276)]],
        parts=[('cap', 'iron', 'f', 1.8, [('ann', 208, 250, 6.5, 12)], 'free'), ('capcore', 'iron', 'f', 2.3, [('c', 208, 250, 5.5)], 'free'), ('block', 'iron', 'f', 1.45, [[(186, 244), (304, 244), (304, 312), (186, 312)]]),
               ('platform', 'wood', 'f', 1.0, [[(150, 328), (520, 328), (520, 400), (150, 400)]]),
               ('slide', 'iron', 'f', 1.3, [[(0, 0), (700, 0), (700, 400), (0, 400)]])]),
}

def load(cfg):
    bx0, by0, bx1, by1 = cfg['box']; im = Image.open(PLATE).convert('RGBA'); bg = Image.new('RGBA', im.size, (255, 255, 255, 255)); bg.alpha_composite(im)
    c = bg.convert('L').crop(cfg['box']); 
    if cfg['mirror']: c = ImageOps.mirror(c)
    c = c.resize((c.width * int(K), c.height * int(K)), Image.LANCZOS); return np.asarray(c).astype(np.float32) / 255.0
def T(cfg, x, y):
    bx0, by0, bx1, by1 = cfg['box']; xx = (bx0 + bx1 - x) if cfg['mirror'] else x; return (xx - bx0) * K, (y - by0) * K
def shape_mask(cfg, items, w, h):
    m = Image.new('L', (w, h), 0); d = ImageDraw.Draw(m)
    for it in items:
        if isinstance(it, tuple) and it[0] == 'c': x, y = T(cfg, it[1], it[2]); r = it[3] * K; d.ellipse([x - r, y - r, x + r, y + r], fill=255)
        elif isinstance(it, tuple) and it[0] == 'spokes':
            _, cx_, cy_, r1, r2, n_, w_, a0 = it; x, y = T(cfg, cx_, cy_)
            for q in range(n_):
                a = math.radians(a0 + 360.0 * q / n_); ux, uy = math.cos(a), math.sin(a); nx, ny = -uy * w_ * K / 2, ux * w_ * K / 2
                d.polygon([(x + ux * r1 * K + nx, y + uy * r1 * K + ny), (x + ux * r2 * K + nx * 0.8, y + uy * r2 * K + ny * 0.8), (x + ux * r2 * K - nx * 0.8, y + uy * r2 * K - ny * 0.8), (x + ux * r1 * K - nx, y + uy * r1 * K - ny)], fill=255)
        elif isinstance(it, tuple) and it[0] == 'ann':
            x, y = T(cfg, it[1], it[2]); r1, r2 = it[3] * K, it[4] * K; d.ellipse([x - r2, y - r2, x + r2, y + r2], fill=255); d.ellipse([x - r1, y - r1, x + r1, y + r1], fill=0)
        else: d.polygon([T(cfg, px, py) for px, py in it], fill=255)
    return np.asarray(m).astype(np.float32) / 255.0

def fill_small(m, area=60):
    from scipy.ndimage import label
    lab, n = label(~m); 
    if n == 0: return m
    sizes = np.bincount(lab.ravel()); small = sizes < area; small[0] = False; return m | small[lab]

def drop_islands(m, area=220):
    from scipy.ndimage import label
    lab, n = label(m)
    if n == 0: return m
    sizes = np.bincount(lab.ravel()); keep = sizes >= area; keep[0] = False; return keep[lab]

def clean(m, tol=1.1, ss=3):
    """crisp edges: follow the mask's outline with straight segments (Douglas-Peucker), fill with the even-odd rule, then shave off the stair-steps"""
    from skimage import measure
    h, w = m.shape; cs = measure.find_contours(blur(m.astype(np.float32), 1.0), 0.5); acc = np.zeros((h * ss, w * ss), bool)
    for c in cs:
        if len(c) < 8: continue
        c = measure.approximate_polygon(c, tol)
        if len(c) < 3: continue
        im = Image.new('L', (w * ss, h * ss), 0); ImageDraw.Draw(im).polygon([(x * ss + ss / 2.0, y * ss + ss / 2.0) for y, x in c], fill=255); acc ^= np.asarray(im) > 0
    return np.asarray(Image.fromarray((acc * 255).astype(np.uint8)).resize((w, h), Image.BOX)) > 127

def seams(ink, mask, minlen=11):
    """the engraving's long lines only (panel seams, outlines of straps), as thin grooves: the stipple and hatching are dropped"""
    from skimage.morphology import skeletonize
    from scipy.ndimage import label, binary_dilation as bd
    sk = skeletonize((ink > 0.36) & mask); lab, n = label(sk, structure=np.ones((3, 3)))
    if n == 0: return np.zeros(ink.shape, np.float32)
    sizes = np.bincount(lab.ravel()); keep = sizes >= minlen; keep[0] = False
    return gaussian_filter(bd(keep[lab], iterations=1).astype(np.float32), 0.7)

def rivets(ink, mask, amin=7, amax=130):
    """small dark round marks in the engraving are bolt heads: returns their centres"""
    from scipy.ndimage import label, center_of_mass
    lab, n = label((ink > 0.55) & mask); out = []
    for i in range(1, n + 1):
        ys, xs = np.nonzero(lab == i); a = len(ys)
        if amin <= a <= amax and (xs.max() - xs.min() + 1) <= 14 and (ys.max() - ys.min() + 1) <= 14 and a / ((xs.max() - xs.min() + 1) * (ys.max() - ys.min() + 1)) > 0.40: out.append((xs.mean(), ys.mean()))
    keep = [(x, y) for (x, y) in out if sum(1 for (u, v) in out if (u - x) ** 2 + (v - y) ** 2 < 14 ** 2) <= 3]            # a crowd of marks is hatching or text, not bolts
    return keep

def build(key):
    cfg = GUNS[key]; g = load(cfg); CH, CW = g.shape; yy, xx = np.mgrid[0:CH, 0:CW]
    M = blur((g < 0.935).astype(np.float32), 1.2) > 0.5; M = binary_closing(M, iterations=2); M0 = M.copy()           # M0: the whole drawing (the barrel is read from it); M: without the scenery
    for c in cfg['cut']:
        if c[0] == 'rows': M[int(T(cfg, 0, c[1])[1]):, :] = False
        if c[0] == 'rect': M[shape_mask(cfg, [[(c[1], c[2]), (c[3], c[2]), (c[3], c[4]), (c[1], c[4])]], CW, CH) > 0.5] = False
        if c[0] == 'cols<':
            x = T(cfg, c[1], 0)[0]; (M.__setitem__((slice(None), slice(0, int(x))), False) if not cfg['mirror'] else M.__setitem__((slice(None), slice(int(CW - (c[1] - cfg['box'][0]) * K), None)), False))
    # ---- the barrel: its top edge, mirrored about the bore axis
    ax = T(cfg, 0, cfg['axis'])[1]; xs = [T(cfg, cfg['xa'], 0)[0], T(cfg, cfg['xb'], 0)[0]]; xa, xb = int(round(min(xs))), int(round(max(xs))); y0 = int(T(cfg, 0, cfg['ytop'])[1])
    r = np.zeros(xb - xa + 1, np.float32)
    for i, x in enumerate(range(xa, xb + 1)):
        col = np.nonzero(M0[y0:int(ax) + 1, x])[0]; r[i] = (ax - (y0 + col[0])) if len(col) else 0.0
    r = gaussian_filter1d(r, 1.4); r[r < 0.6] = 0.0
    tx, ty = T(cfg, *cfg['trun']); muz = xb if cfg['mirror'] else xa                              # after mirroring the muzzle is on the right: for the Prussian gun (muzzle right already) the muzzle is xb; for the two mirrored ones it is the former left end, now xb as well
    muz = xb; ppm = (xb - xa) / (cfg.get('L') or 1.0) if 'L' in cfg else None
    if 'mass' in cfg:                                                                                 # the Russian gun: the real weight is known, the length follows from it
        lo, hi = 2.2, 5.0
        for _ in range(50):
            L = (lo + hi) / 2; pm = (xb - xa) / L; V = (math.pi * (r / pm) ** 2).sum() / pm; bore = math.pi * (cfg['bore'] / 2) ** 2 * max(0, L - 1.5 * cfg['bore']); m_ = 7200 * (V - bore); lo, hi = (L, hi) if m_ < cfg['mass'] else (lo, L)
        cfg['L'] = L; ppm = (xb - xa) / L
    L = cfg['L']; V = (math.pi * (r / ppm) ** 2).sum() / ppm; bore = math.pi * (cfg['bore'] / 2) ** 2 * max(0, L - 1.5 * cfg['bore']); mass = 7200 * (V - bore)
    dist = xb - tx if not cfg['mirror'] else None; dist = (xb - tx)                                   # trunnion to muzzle, px (muzzle right)
    rmax = r.max(); hp_ = int(math.ceil(rmax)) + 16; BH = 2 * hp_; BW = (xb - xa) + 1 + 2 * 20; CY = BH / 2.0
    sil = np.zeros((BH, BW), bool)
    for i in range(len(r)):
        if r[i] > 0.4: sil[int(round(CY - r[i])):int(round(CY + r[i])), 20 + i] = True
    ink_ = np.clip((0.80 - g) / 0.5, 0, 1); gr = np.zeros((BH, BW), np.float32)
    for i in range(3, len(r) - 3):                                                                    # the engraved bands that cross the barrel: a column that is dark all across
        h_ = int(r[i]); 
        if h_ < 4: continue
        seg = ink_[int(ax) - h_ + 3:int(ax) + h_ - 3, xa + i]
        if seg.mean() > 0.55: gr[int(round(CY - r[i])):int(round(CY + r[i])), 20 + i] = 255
    gr = np.where(sil, gaussian_filter(gr, 0.5) > 60, 0).astype(np.uint8) * 255
    def save(a, name):
        o = np.zeros(a.shape + (4,), np.uint8); o[..., 3] = a if a.dtype == np.uint8 else a.astype(np.uint8) * 255; o[..., :3] = 255; Image.fromarray(o).save(os.path.join(HAND, name + '.png'))
    save(sil, key + '_sil'); save(gr, key + '_groove'); save(np.zeros((BH, BW), bool), key + '_loop')
    img, meta = P.barrel_hand({'up': dist / P.PPM}, key); mx = meta['mx']; bpx = mx - dist; bpy = BH / 2.0
    # ---- the carriage: the drawing's outline minus the barrel (except where the drawing shows a part in front of it), split into parts
    hull = np.zeros((CH, CW), bool)
    for i in range(len(r)):
        if r[i] > 0.4: hull[int(round(ax - r[i])) - 2:int(round(ax + r[i])) + 2, xa + i] = True
    allow = shape_mask(cfg, cfg['hullmore'], CW, CH) > 0.5; avail = M & (~hull | allow)
    plist = []; ink = ink_; groups = {'b': None, 'f': None}; taken = np.zeros((CH, CW), bool); taken_disc = np.zeros((CH, CW), bool)
    for n, spec_ in enumerate(cfg['parts']):
        name, mat, grp, tone, items = spec_[:5]; flag = spec_[5] if len(spec_) > 5 else ''
        sm = shape_mask(cfg, items, CW, CH) > 0.5
        pm = (sm if flag == 'free' else (sm & avail)) & ~taken
        if flag == 'lightcut': pm &= ~taken_disc
        pm = fill_small(pm, 400 if flag == 'lightcut' else 60)
        if flag != 'free':                                                                           # the part goes on under the barrel (the engraving hides it): carry it up through the barrel's shadow so a raised barrel shows timber, not air
            zone = hull & ~allow; ext = pm.copy()
            for d in range(1, 15): ext |= np.roll(pm, -d, axis=0) & zone
            pm = ext
        if flag != 'free': pm = clean(drop_islands(pm))
        if flag == 'lightcut': pm = fill_small(binary_closing(pm, iterations=2) & sm & ~taken, 400)
        if grp == 'b' and flag != 'free': pm &= ~(hull & ~allow)
        if pm.sum() < 20: continue
        taken |= pm; (taken_disc.__ior__(sm) if flag == 'free' else None); Sc = Sculpt(CW, CH); mm = pm.astype(np.float32); Sc.A = np.clip(blur(mm, 0.7) * 1.4, 0, 1); hgt = 20.0 if mat == 'iron' else 16.0
        dtr = distance_transform_edt(pm); Sc.H = (hgt * (1.0 - np.exp(-dtr / 2.8))).astype(np.float32); eng = (seams(ink, pm) if flag != 'free' and mat == 'iron' else gaussian_filter(ink, 0.8) * (0.0 if flag == 'free' else 0.55)) * np.clip(Sc.A, 0, 1)
        if flag != 'free':
            rv = Image.new('L', (CW, CH), 0); dr = ImageDraw.Draw(rv)
            for (rx, ry) in rivets(ink, pm): dr.ellipse([rx - 3, ry - 3, rx + 3, ry + 3], fill=255)
            Sc.H = Sc.H + blur(np.asarray(rv).astype(np.float32) / 255, 0.9) * 5.0
        base = (IRONB if mat == 'iron' else WOODB) * tone
        if mat == 'wood':
            rng = np.random.default_rng(7 + n); gx = np.asarray(Image.fromarray(rng.random((CH // 2 + 2, CW // 36 + 2)).astype(np.float32), 'F').resize((CW, CH), Image.BICUBIC)); gx2 = np.asarray(Image.fromarray(rng.random((CH // 10 + 2, CW // 90 + 2)).astype(np.float32), 'F').resize((CW, CH), Image.BICUBIC)); Sc.H = Sc.H + (gx - 0.5) * 0.7 + (gx2 - 0.5) * 1.2; wtone = 0.88 + 0.24 * gx2[..., None]
            im = H.render(Sc, base, 30 + n, 0.10, 0.35, 0.0, 0.30, metal=False); a_ = np.asarray(im).astype(np.float32); a_[..., :3] *= wtone; im = Image.fromarray(np.clip(a_, 0, 255).astype(np.uint8))
        else: im = H.render(Sc, base, 30 + n, 0.2, 0.45, 0.0, 0.25, metal=True, hstreak=True)
        a = np.asarray(im).astype(np.float32); a[..., :3] *= (1 - 0.32 * eng[..., None]); im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
        tier = {'cap': 12.0, 'capcore': 17.0, 'wheel_hub': 9.0, 'wheel_hubcap': 14.0, 'roller': 6.0, 'rollhub': 10.0}.get(name, 7.0 if flag == 'free' else 0.0)
        plist.append((grp, pm, Sc, im, tier))
    for grp in ('b', 'f'):                                                                              # one height field per group, lit once: parts shade and shadow each other (rails under plates, bars over the wheel) as in the earlier guns
        its = [t for t in plist if t[0] == grp]
        if not its: continue
        Hall = np.zeros((CH, CW), np.float32); Aall = np.zeros((CH, CW), np.float32); col = np.zeros((CH, CW, 3), np.float32)
        for (_, pm, Sc, im, tier) in its:
            m_ = Sc.A > 0.35; Hall = np.where(m_, tier + Sc.H, Hall); Aall = np.maximum(Aall, Sc.A); col = np.where(m_[..., None], np.asarray(im)[..., :3].astype(np.float32), col)
        shade = np.asarray(lit(Hall, np.full((CH, CW, 3), 215.0, np.float32), Aall, spec=0.32, amb=0.36, k=1.9, ao=1.2, shadow=1.5)).astype(np.float32)
        ratio = shade[..., :3] / (215.0 * 0.82); out = np.dstack([np.clip(col * ratio, 0, 255), shade[..., 3]]); out[..., 3] = np.clip(Aall, 0, 1) * 255
        e_ = np.zeros((CH, CW), np.float32)
        groups[grp] = Image.fromarray(out.astype(np.uint8), 'RGBA')
    # ---- the sheet, the files
    gy = T(cfg, 0, cfg['ground'])[1]; cm = dict(w=CW, h=CH, px=float(tx), py=float(ty), mx=float(tx + dist), my=float(ty), bot=float(gy))
    big = Image.new('RGBA', (CW, CH)); big.paste(img, (int(round(tx - bpx)), int(round(ty - bpy))), img)
    sheet = Image.new('RGBA', (CW, CH), (125, 155, 175, 255))
    for gg in ('b',): 
        if groups[gg] is not None: sheet.alpha_composite(groups[gg])
    sheet.alpha_composite(big)
    if groups['f'] is not None: sheet.alpha_composite(groups['f'])
    idx = json.load(open(os.path.join(OUT, 'index.json')))
    def flip(im, m, W_): m = dict(m); m['px'] = W_ - 1 - m['px']; m['mx'] = W_ - 1 - m['mx']; return ImageOps.mirror(im), m
    fm = dict(meta); fm.pop('x0', None); fm['px'] = float(bpx); fm['py'] = float(bpy); f, fm = flip(img, fm, img.size[0]); fn = f'CANNON_ART_{key}.png'; f.save(os.path.join(OUT, fn), optimize=True); fm['file'] = fn; idx['CANNON_ART'][key] = fm
    for gg, suf in (('b', '_b'), ('f', '_k')):
        if groups[gg] is None: idx['CANNON_ART'].pop(key + suf, None); continue
        f2, m2 = flip(groups[gg], cm, CW); fn = f'CANNON_ART_{key}{suf}.png'; f2.save(os.path.join(OUT, fn), optimize=True); m2['file'] = fn; idx['CANNON_ART'][key + suf] = m2
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    cov = np.zeros((CH, CW), bool)
    for gg in ('b', 'f'):
        if groups[gg] is not None: cov |= np.asarray(groups[gg])[..., 3] > 40
    miss = M & ~cov & ~(hull & ~allow); dv = np.stack([np.where(M, 235 - 120 * ink_, 255)] * 3, -1).astype(np.uint8); dv[miss] = (255, 40, 40); dv[cov & ~miss] = (dv[cov & ~miss] * 0.55 + np.array([90, 160, 90]) * 0.45).astype(np.uint8)
    Image.fromarray(dv).save(f'/tmp/{key}_miss.png'); print(key, 'engraving pixels not drawn: %d (%.1f%%)' % (miss.sum(), 100.0 * miss.sum() / max(1, M.sum())))
    prev = []
    for th in (cfg.get('emax', 12), 0, cfg.get('emin', -5)):
        padded = Image.new('RGBA', (CW + 600, CH + 200)); padded.paste(big, (300, 100)); rot = padded.rotate(th, resample=Image.BICUBIC, center=(tx + 300, ty + 100)); sh = Image.new('RGBA', padded.size, (125, 155, 175, 255))
        if groups['b'] is not None: sh.alpha_composite(groups['b'], (300, 100))
        sh.alpha_composite(rot)
        if groups['f'] is not None: sh.alpha_composite(groups['f'], (300, 100))
        prev.append(sh.convert('RGB').crop((300, 100, 300 + CW, 100 + CH)))
    pv = Image.new('RGB', (CW, CH * 3)); [pv.paste(q, (0, i * CH)) for i, q in enumerate(prev)]; pv.quantize(64).save(f'/tmp/{key}_elev.png', optimize=True)
    sheet.convert('RGB').save(f'/tmp/{key}_full.png'); sheet.convert('RGB').resize((CW // 2, CH // 2), Image.LANCZOS).quantize(64).save(f'/tmp/{key}_sheet.png', optimize=True)
    car = np.zeros((CH, CW), bool)
    for gg in ('b', 'f'):
        if groups[gg] is not None: car |= np.asarray(groups[gg])[..., 3] > 40
    car &= ~allow; car &= (((xx - tx) ** 2 + (yy - ty) ** 2) > (1.5 * rmax) ** 2); PADX = 300; carp = np.zeros((CH, CW + 2 * PADX), bool); carp[:, PADX:PADX + CW] = car; bsil = np.zeros((CH, CW + 2 * PADX), bool)
    oy, ox = int(round(ty - bpy)), int(round(tx - bpx)) + PADX; bsil[max(0, oy):oy + BH, ox:ox + BW] = sil[max(0, -oy):, :][:CH - max(0, oy)]
    def hit(th):
        im_ = Image.fromarray((bsil * 255).astype(np.uint8)).rotate(th, resample=Image.BILINEAR, center=(tx + PADX, ty)); return ((np.asarray(im_) > 128) & carp).sum()
    h0 = hit(0); up = 0
    while up < 45 and hit(up + 1) - h0 < 30: up += 1
    dn = 0
    while dn > -45 and hit(dn - 1) - h0 < 30: dn -= 1
    print(key, 'geometric elevation limits: %d .. %d deg' % (dn, up))
    ppx_m = dist / ppm; tl = 28 * ppx_m; ph = (gy - ty) * tl / dist
    print(key, 'L %.2f m' % L, 'px/m %.1f' % (ppm), 'breech D %.2f m' % (2 * rmax / ppm), 'mass %.0f kg' % mass, 'trunnion-muzzle %.2f m' % ppx_m, 'tl %.1f' % tl, 'ph %.1f' % ph, 'ground below trunnion %.2f m' % ((gy - ty) / ppm), 'canvas', CW, CH)

if __name__ == '__main__':
    ks = [a for a in sys.argv[1:] if a in GUNS] or list(GUNS)
    for k in ks: build(k)
