"""the X-inch Dahlgren shell gun on its iron pivot chassis, drawn from the side-view drawing (1646 x 500 px, 259 px per metre: the 145-in barrel measures 956 px).
The drawing is the heavy 16,500 lb gun (its girth matches that mass); the light 12,000 lb gun is the same profile with its girth solved from the lighter weight.
Both sit on the same carriage, drawn in the drawing's own pixel coordinates: the trunnion is at (1028, 122), the deck at y = 401. The carriage polygons are read off the drawing and the
drawing's own line work is engraved into them, so every bolt, panel and slot comes from the original."""
import numpy as np, math, sys, os, json
from PIL import Image, ImageDraw, ImageOps
from scipy.ndimage import gaussian_filter
sys.path.insert(0, os.path.dirname(__file__))
from relief import blur, lit, Sculpt
import make_paixhans as P
import make_dahlgren as D
import make_howitzers as H

HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art'); HAND = os.path.join(HERE, 'hand')
REF = '/mnt/user-data/attachments/d2f376ff-5dfa-5860-97ee-f60fff388a81/020df06d-image.png'
PXM = 259.0                                          # drawing px per metre
TX, TY = 1028, 122                                   # the trunnion, in drawing px
X0 = 668                                             # the back of the cascabel
GUNS = {
    'dahlgren10l': dict(L=3.708, M=5443, d=0.254),   # light X-inch: 12,000 lb, 146 in (est.)
    'dahlgren10':  dict(L=3.683, M=7484, d=0.254),   # heavy X-inch (Model 1861): 16,500 lb, 145 in
    'dahlgren9':   dict(L=3.327, M=4082, d=0.2286, tr=325.0),   # IX-inch: 9,000 lb, 131 in; the same pivot chassis, a shorter chase
}
# the barrel profile read off the drawing: (x px, radius px), the drawing's axis at y = 125
PROF = [(668, 0), (669, 30), (673, 41), (690, 42), (691, 44), (698, 76), (705, 106), (709, 107), (775, 107), (965, 107), (985, 105), (1000, 103), (1030, 99), (1060, 95), (1090, 91), (1120, 85), (1150, 78),
        (1300, 70.5), (1450, 62.5), (1590, 55.5), (1600, 55.5), (1607, 59), (1618, 60), (1623, 57), (1624, 40)]
LREF = 956
def ref_of(u, Lpx):
    """barrel-local px -> the reference drawing's local px: the breech (first 300) and the muzzle (last 60) keep their size, the chase between them is stretched or squeezed"""
    u = np.asarray(u, np.float64)
    if Lpx == 956: return u
    return np.where(u <= 300, u, np.where(u >= Lpx - 60, u + (956 - Lpx), 300 + (u - 300) * (956 - 360) / (Lpx - 360.0)))
def pos_of(ur, Lpx):
    ur = np.asarray(ur, np.float64)
    if Lpx == 956: return ur
    return np.where(ur <= 300, ur, np.where(ur >= 896, ur - (956 - Lpx), 300 + (ur - 300) * (Lpx - 360.0) / (956 - 360)))

def solve(key):
    g = GUNS[key]; Lpx = int(round(LREF * g['L'] / 3.683)); xs = np.arange(Lpx); u = ref_of(xs, Lpx)
    px_ = np.array([p[0] for p in PROF]) - X0; r0 = np.interp(u, px_, [p[1] for p in PROF]); dx = 1.0 / PXM; lo, hi = 0.3, 1.3
    for _ in range(60):
        kr = (lo + hi) / 2; r = r0.copy(); r[r0 > 45] = r0[r0 > 45] * kr; V = (math.pi * (r / PXM) ** 2).sum() * dx
        bore = math.pi * (g['d'] / 2) ** 2 * max(0, g['L'] - 1.5 * g['d']); m = 7200 * (V - bore); lo, hi = (kr, hi) if m < g['M'] else (lo, kr)
    r = r0.copy(); r[r0 > 45] = r0[r0 > 45] * kr; return kr, r, Lpx

PE_DRAWN = ('dahlgren9',)
def make_barrel(key):
    kr, r, Lpx = solve(key); rmax = r.max(); x0 = 24; W = x0 + Lpx + 24; Hh = 2 * (int(math.ceil(rmax)) + 18); CY = Hh / 2.0
    print(key, 'girth factor %.3f' % kr, 'breech D %.2f m' % (2 * rmax / PXM), 'Lpx', Lpx)
    sil = np.zeros((Hh, W), bool)
    for i in range(Lpx):
        if r[i] > 0.4: sil[int(round(CY - r[i])):int(round(CY + r[i])), x0 + i] = True
    gr = Image.new('L', (W, Hh), 0); d = ImageDraw.Draw(gr)
    for xp in (692, 965, 1100, 1150, 1600):                                                              # the neck, the end of the full girth, the two steps of the reinforce, the muzzle band
        x = x0 + float(pos_of(xp - X0, Lpx)); ii = min(Lpx - 1, int(x - x0)); d.line([(x, CY - r[ii]), (x, CY + r[ii])], fill=255, width=2)
    cx_ = x0 + float(pos_of(768 - X0, Lpx)); ra = 0.92 * rmax; d.arc([cx_ - ra, CY - ra, cx_ + ra, CY + ra], 90, 270, fill=255, width=2)                                  # the dome shading rim the drawing shows on the breech
    gr = np.where(sil, np.array(gr), 0); lp = np.zeros((Hh, W), bool)
    def save(a, name):
        o = np.zeros((Hh, W, 4), np.uint8); o[..., 3] = (a.astype(np.uint8) * 255) if a.dtype == bool else a; Image.fromarray(o).save(os.path.join(HAND, name + '.png'))
    if key not in PE_DRAWN: save(sil, key + '_sil'); save(gr, key + '_groove'); save(lp, key + '_loop')     # the IX layers are drawn by hand in the pixel app (tools/draw_dahlgren9_pe.py)
    P.IRON_D, P.IRON_M, P.IRON_L, P.RUSTC = D.BLACK_D, D.BLACK_M, D.BLACK_L, D.BLACK_R
    ppx = Lpx - GUNS[key].get('tr', 360.0)
    img, meta = P.barrel_hand({'up': ppx / P.PPM}, key)
    a = np.asarray(img).copy(); yy, xx = np.mgrid[0:a.shape[0], 0:a.shape[1]]; a[(xx - (x0 + 12)) ** 2 + (yy - CY) ** 2 < 10 ** 2, 3] = 0      # the hole through the cascabel block (the 3D view shows it)
    return Image.fromarray(a), meta, ppx

def carriage():
    CW, CH = 1646, 410; ref = np.asarray(Image.open(REF).convert('L'))[:CH, :CW].astype(np.float32) / 255.0
    ink = np.clip((0.78 - ref) / 0.5, 0, 1)                                                          # the drawing's line work, 0..1
    parts = {}
    def mk(name, fn, hgt, rad=2.0):
        S = Sculpt(CW, CH); S.shape(fn, hgt, rad, solid=True); parts[name] = S
    pg = lambda pts: (lambda d: d.polygon(pts, fill=1))
    chassis = [(28, 276), (68, 276), (68, 318), (1421, 318), (1450, 318), (1480, 317), (1506, 316), (1524, 310), (1536, 297), (1543, 281), (1547, 267), (1598, 266), (1598, 401), (28, 401)]
    body = [(500, 316), (500, 197), (722, 197), (722, 175), (794, 175), (794, 133), (872, 133), (887, 124), (896, 111), (955, 108), (1105, 108), (1116, 125), (1118, 150), (1118, 316)]
    mk('chassis', pg(chassis), 14, 2.4); mk('body', pg(body), 22, 2.4)
    def bar(p0, p1, w):
        a = math.atan2(p1[1] - p0[1], p1[0] - p0[0]); nx, ny = -math.sin(a) * w / 2, math.cos(a) * w / 2
        return [(p0[0] + nx, p0[1] + ny), (p1[0] + nx, p1[1] + ny), (p1[0] - nx, p1[1] - ny), (p0[0] - nx, p0[1] - ny)]
    def disc(c, r): return lambda d: d.ellipse([c[0] - r, c[1] - r, c[0] + r, c[1] + r], fill=1)
    mk('arm1', lambda d: (d.polygon(bar((542, 282), (731, 128), 15), fill=1), d.ellipse([542 - 8, 282 - 8, 542 + 8, 282 + 8], fill=1)), 26, 1.6)
    mk('arm2', lambda d: (d.polygon(bar((932, 131), (1097, 283), 14), fill=1), d.ellipse([925, 124, 939, 138], fill=1)), 26, 1.6)
    mk('wheels', lambda d: (disc((542, 282), 28)(d), disc((1097, 283), 30)(d), disc((435, 341), 19)(d), disc((435, 371), 20)(d), disc((1372, 371), 20)(d)), 20, 2.0)
    mk('hoop', lambda d: (d.ellipse([895, 233, 995, 333], fill=1), d.rectangle([895, 283, 995, 356], fill=1), d.ellipse([905, 243, 985, 323], fill=0), d.rectangle([905, 283, 985, 347], fill=0)), 18, 1.6)
    mk('cap', lambda d: (d.rectangle([955, 96, 1105, 112], fill=1), d.ellipse([TX - 36, TY - 36, TX + 36, TY + 36], fill=1), d.rectangle([966, 90, 984, 98], fill=1), d.rectangle([1074, 92, 1092, 100], fill=1)), 24, 2.0)
    mk('drum', lambda d: (d.rectangle([288, 328, 345, 392], fill=1), d.ellipse([288, 318, 345, 338], fill=1), d.ellipse([288, 384, 345, 402], fill=1), d.rectangle([238, 350, 296, 398], fill=1), d.rectangle([233, 342, 292, 356], fill=1)), 22, 2.0)
    mk('screw', lambda d: (d.rectangle([487, 252, 528, 260], fill=1), d.ellipse([466, 245, 490, 269], fill=1), d.rectangle([470, 223, 476, 287], fill=1), d.ellipse([467, 220, 479, 232], fill=1), d.ellipse([467, 278, 479, 290], fill=1)), 18, 1.6)
    order = ['chassis', 'drum', 'body', 'arm1', 'arm2', 'hoop', 'wheels', 'cap', 'screw']
    tones = dict(chassis=(0.9, 0.9, 1.0), drum=(1.25, 1.25, 1.3), body=(1.0, 1.0, 1.05), arm1=(1.35, 1.35, 1.4), arm2=(1.35, 1.35, 1.4), hoop=(1.45, 1.45, 1.5), wheels=(1.5, 1.5, 1.55), cap=(1.6, 1.6, 1.65), screw=(1.7, 1.7, 1.75))
    img = None
    for i, n in enumerate(order):
        S = parts[n]; Hh = S.H.copy(); A = S.A
        eng = gaussian_filter(ink, 0.7) * np.clip(A, 0, 1)                                          # engrave the drawing's lines into the part
        S.H = (Hh - eng * 5.0).astype(np.float32)
        base = np.array([60, 64, 74], np.float32) * np.array(tones[n], np.float32)
        im = H.render(S, base, 20 + i, 0.2, 1.1, 0.7, 0.25, metal=True, hstreak=True)
        a = np.asarray(im).astype(np.float32); a[..., :3] *= (1 - 0.40 * eng[..., None]); im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
        img = im if img is None else Image.alpha_composite(img, im)
    return img, dict(CW=CW, CH=CH)

def build():
    car, c = carriage(); CW, CH = c['CW'], c['CH']; idx = json.load(open(os.path.join(OUT, 'index.json')))
    def flip(im, m, W_): m = dict(m); m['px'] = W_ - 1 - m['px']; m['mx'] = W_ - 1 - m['mx']; return ImageOps.mirror(im), m
    ppx_ref = 597.0
    cm = dict(w=CW, h=CH, px=float(TX), py=float(TY), mx=float(TX + ppx_ref), my=float(TY), bot=float(401))
    im2, m2 = flip(car, cm, CW); fn = 'CANNON_ART_dahlgren10_k.png'; im2.save(os.path.join(OUT, fn), optimize=True); m2['file'] = fn; idx['CANNON_ART']['dahlgren10_k'] = m2
    sheet = Image.new('RGBA', (CW, CH), (125, 155, 175, 255)); outs = {}
    for k in GUNS:
        img, meta, ppx = make_barrel(k); W, Hh = img.size
        fm = dict(meta); fm.pop('x0', None); f, fm = flip(img, fm, W); fn = f'CANNON_ART_{k}.png'; f.save(os.path.join(OUT, fn), optimize=True); fm['file'] = fn; idx['CANNON_ART'][k] = fm
        big = Image.new('RGBA', (CW, CH)); big.paste(img, (int(round(TX - meta['px'])), int(round(TY - meta['py']))), img); outs[k] = big
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1)
    for k, big in outs.items():
        s = sheet.copy(); s.alpha_composite(big); s.alpha_composite(car)
        s.convert('RGB').resize((CW // 2, CH // 2), Image.LANCZOS).quantize(64).save(f'/tmp/{k}_sheet.png', optimize=True)
    print('carriage', CW, CH, 'deck', 401, 'ground below trunnion', 401 - TY)

if __name__ == '__main__':
    build()
