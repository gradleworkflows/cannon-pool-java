"""the Dahlgren rifles, made from the guns already built: each takes a donor gun's barrel shape (the 32-pounder's slim one, the VIII-inch's, the XI-inch's or the 20-inch's big bottle) and its carriage;
the girth is solved so the traced silhouette weighs what the real gun weighed at its real length (iron 7,200 kg/m3, bore depth = length - 1.5 diameters)"""
import numpy as np, math, sys, os
from PIL import Image, ImageDraw
sys.path.insert(0, os.path.dirname(__file__))
import make_dahlgren as D
# key: donor, length m, mass kg, bore m
RIFLES = {
    'dahlgren_r20':   dict(donor='dahlgren32', L=1.95,  M=608,   d=0.1016, var='light'),    # 1,340 lb; length estimated
    'dahlgren_r30':   dict(donor='dahlgren32', L=2.337, M=1452,  d=0.1067, var='three'),    # 3,200 lb, 92 in
    'dahlgren_r50':   dict(donor='dahlgren32', L=2.718, M=1631,  d=0.1295, screw=(-285, 187, -125)),    # 3,596 lb, 107 in
    'dahlgren_r80':   dict(donor='dahlgren8',  L=3.20,  M=3583,  d=0.1524, screw=(-430, 232, -135)),    # 7,900 lb (one account); length estimated
    'dahlgren_r150':  dict(donor='dahlgren11', L=3.556, M=7257,  d=0.1905),    # about 16,000 lb, 140 in (est.)
    'dahlgren13':     dict(donor='dahlgren20', L=4.115, M=16329, d=0.3302, smooth=1),    # XIII-inch shell gun: 36,000 lb, 162 in (est.)
    'dahlgren15':     dict(donor='dahlgren20', L=4.115, M=19051, d=0.381, smooth=1),     # XV-inch (Passaic): 42,000 lb, 162 in (est.)
    'dahlgren15l':    dict(donor='dahlgren20', L=4.521, M=19504, d=0.381, smooth=1),     # XV-inch (Tecumseh, 16 in longer): 43,000 lb, 178 in (est.)
    'dahlgren_r12in': dict(donor='dahlgren20', L=4.521, M=20638, d=0.3048),    # 45,500 lb, 178 in (est.)
}
def PPX(dk):
    g = D.GUNS[dk]; return g.get('ppx', g['up'] * D.PPM)
def donor_shape(dk):
    a = np.asarray(Image.open(f'tools/hand/{dk}_sil.png'))[..., 3] > 0
    cols = np.nonzero(a.any(0))[0]; x0, x1 = cols[0], cols[-1] + 1
    r = np.array([a[:, x].sum() / 2.0 for x in range(x0, x1)]); return a.shape, x0, x1, r
def solve(key):
    R = RIFLES[key]; (H, W), x0, x1, r = donor_shape(R['donor']); n = len(r); s = r / r.max()
    dx = R['L'] / n; lo, hi = 0.02, 1.5
    for _ in range(60):
        Rm = (lo + hi) / 2; V = (math.pi * (Rm * s) ** 2).sum() * dx; bore = math.pi * (R['d'] / 2) ** 2 * max(0, R['L'] - 3 * Rm)
        m = 7200 * (V - bore); lo, hi = (Rm, hi) if m < R['M'] else (lo, Rm)
    return Rm, s, (H, W), x0, x1, n / R['L']
def make(key):
    R = RIFLES[key]; Rm, s, (H, W), x0, x1, ppm = solve(key); rpx = Rm * ppm; H = max(H, 2 * int(math.ceil(rpx)) + 16); CY = H / 2.0
    print(key, 'breech D %.2f m' % (2 * Rm), 'px r %.1f' % rpx, 'canvas half-height', CY, 'px/m %.0f' % ppm, 'muzzle-trunnion m', round(PPX(R['donor']) / ppm, 2), 'tl', round(28 * PPX(R['donor']) / ppm, 1))
    assert CY <= {'dahlgren8': 140, 'dahlgren20': 150, 'dahlgren11': 215}.get(R['donor'], 999), 'canvas taller than the donor PY'
    sil = np.zeros((H, W), bool)
    for i in range(len(s)):
        r = rpx * s[i]; yy0, yy1 = int(round(CY - r)), int(round(CY + r)); sil[max(0, yy0):yy1, x0 + i] = True
    n0 = x1 - x0
    for u, w_, h_ in (() if R.get('smooth') else ((0.30, 7, 0.13), (0.965, 5, 0.09))):                                                            # rifle sights: the rear sight socket and the front sight
        xi = int(x0 + u * n0); top = int(round(CY - rpx * s[min(len(s) - 1, int(u * n0))]))
        sil[max(0, top - int(h_ * rpx)):top + 2, xi:xi + w_] = True
    gr = Image.new('L', (W, H), 0); d = ImageDraw.Draw(gr)
    n = x1 - x0
    for u in ((0.16, 0.31) if R['M'] > 3000 and not R.get('smooth') else ()): x = x0 + u * n; d.line([(x, CY - rpx * 1.0), (x, CY + rpx * 1.0)], fill=255, width=2)      # the wrought-iron breech band
    gr = np.where(sil, np.array(gr), 0)
    lp = Image.new('L', (W, H), 0); d = ImageDraw.Draw(lp)
    ro = min(0.2 * rpx, 2 * (x0 - 1)); cx = x0 + 0.5 * ro; d.ellipse([cx - ro, CY - ro, cx + ro, CY + ro], fill=255); d.ellipse([cx - ro * 0.55, CY - ro * 0.55, cx + ro * 0.55, CY + ro * 0.55], fill=0)  # the cascabel loop
    lp = np.array(lp) > 0
    def save(a, name):
        o = np.zeros((H, W, 4), np.uint8); o[..., 3] = (a.astype(np.uint8) * 255) if a.dtype == bool else a; Image.fromarray(o).save(f'tools/hand/{name}.png')
    save(sil, key + '_sil'); save(gr, key + '_groove'); save(lp, key + '_loop')
    dg = D.GUNS[R['donor']]; D.GUNS[key] = dict(dg, donor=R['donor'], **{q: R[q] for q in ('var', 'screw') if q in R}); D.GUNS[key].pop('hole', None)
    return key
if __name__ == '__main__':
    ks = [a for a in sys.argv[1:] if a in RIFLES] or list(RIFLES)
    for k in ks: make(k); D.build(k)
