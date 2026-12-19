"""Long beards for the painted side-view heads: strands drawn at 4x, hung from the existing beard, sampled colours, optional plaits with gold rings."""
import cv2, numpy as np
S = 4
def _rng(seed): return np.random.RandomState(seed)
def shade(c, f): return tuple(int(np.clip(v * f, 0, 255)) for v in c)
def path_pt(root_pt, cx, L, taper, lean, fork, t, wave, ph, fp=0.5, belly=0.0):
    """position of a strand at fraction t of the length, starting at root_pt"""
    x0, y0 = root_pt
    k = 1 + belly * np.sin(np.pi * min(1.0, t * 1.15)) - taper * (t ** 1.4)   # a beard bulges below the chin, then narrows
    x = cx + (x0 - cx) * k + lean * L * (t ** 1.6) + wave * np.sin(ph + t * 5.0) * t
    if fork and t > fp: x += np.sign(x0 - cx + 1e-6) * fork * (t - fp) / (1 - fp)
    return x, y0 + t * L * (1 - 0.18 * t * t)
def long_beard(im, root, cx, L, taper=0.7, lean=0.15, fork=0, pal=None, n=190, seed=1, wave=1.2, thick=(1.1, 2.0), plaits=None, rings=0, ring_col=(40, 160, 220), tip_col=None, ramp=9, canvas_L=None, extra=None, belly=0.18, clumps=7):
    H, W = im.shape[:2]; rng = _rng(seed); padR = 14; NH = H + int(canvas_L or L) + 14; NW = W + padR
    lay = np.zeros((NH * S, NW * S, 3), np.uint8); al = np.zeros((NH * S, NW * S), np.uint8)
    def P(x, y): return (int(round(x * S)), int(round(y * S)))
    rp = np.array(root, np.float32)
    def rootpt(s):
        d = np.cumsum(np.r_[0, np.hypot(*np.diff(rp, axis=0).T)]); d /= d[-1]; return float(np.interp(s, d, rp[:, 0])), float(np.interp(s, d, rp[:, 1]))
    # silhouette first, so there are no gaps between strands
    ts = np.linspace(0, 1, 30); le = [path_pt(rootpt(0), cx, L, taper, lean, fork, t, 0, 0, belly=belly) for t in ts]; ri = [path_pt(rootpt(1), cx, L, taper, lean, fork, t, 0, 0, belly=belly) for t in ts]
    sil = np.array([P(*p) for p in le + ri[::-1]], np.int32); base = pal[len(pal) // 2]
    cv2.fillPoly(lay, [sil], shade(base, 0.55)); cv2.fillPoly(al, [sil], 255)
    order = rng.permutation(n)
    for i in order:
        s = rng.uniform(); r0 = rootpt(s); c = pal[rng.randint(len(pal))]; ci = int(s * clumps); cr = _rng(seed * 100 + ci)   # strands hang in locks: a lock shares its sway and its length
        tmax = np.clip(cr.uniform(0.72, 1.0) + rng.uniform(-0.05, 0.03), 0.6, 1.0); ph = cr.uniform(0, 6.28) + rng.uniform(-0.35, 0.35); th = rng.uniform(*thick)
        edge = abs(s - 0.5) * 2; pts = [path_pt(r0, cx, L, taper, lean, fork, t, wave, ph, belly=belly) for t in np.linspace(0, tmax, 26)]
        for j in range(len(pts) - 1):
            t = j / 25; f = (0.62 + 0.55 * min(1, t / 0.35)) * (1.08 - 0.22 * edge) * rng.uniform(0.92, 1.08)
            if tip_col is not None and t > 0.8: c2 = tuple(int(a * (1 - (t - .8) * 4) + b * (t - .8) * 4) for a, b in zip(c, tip_col))
            else: c2 = c
            cv2.line(lay, P(*pts[j]), P(*pts[j + 1]), shade(c2, f), max(1, int(th * S * 0.5)), cv2.LINE_AA); cv2.line(al, P(*pts[j]), P(*pts[j + 1]), 255, max(1, int(th * S * 0.5)), cv2.LINE_AA)
    if extra: extra(lay, al, P, rng)
    lay = cv2.resize(lay, (NW, NH), interpolation=cv2.INTER_AREA); al = cv2.resize(al, (NW, NH), interpolation=cv2.INTER_AREA)
    head = np.zeros((NH, NW, 4), np.uint8); head[:H, :W] = im
    a_h = head[..., 3:4].astype(np.float32) / 255; a_b = al[..., None].astype(np.float32) / 255
    # beard layer over the head only below the old beard's lower edge (the roots hide in the old beard), head on top above it
    rs = sorted(root); rx = np.array([p[0] for p in rs], np.float32); ry = np.array([p[1] for p in rs], np.float32)
    rooty = np.interp(np.arange(NW), rx, ry)[None, :, None]; yy = np.arange(NH, dtype=np.float32)[:, None, None]
    a_b = a_b * np.clip((yy - rooty) / ramp, 0, 1)      # the roots fade into the old beard along the root line, no seam
    out_rgb = lay.astype(np.float32) * a_b + head[..., :3].astype(np.float32) * (1 - a_b)
    out_a = np.clip(a_b + a_h * (1 - a_b), 0, 1)
    return np.dstack([np.clip(out_rgb, 0, 255).astype(np.uint8), (out_a[..., 0] * 255).astype(np.uint8)]), (lay, al)
def sample_pal(im, poly, n=9, seed=0, smax=None):
    """colours taken from the painted beard itself"""
    m = np.zeros(im.shape[:2], np.uint8); cv2.fillPoly(m, [np.array(poly, np.int32)], 255); m &= (im[..., 3] > 200).astype(np.uint8) * 255
    if smax is not None: m &= ((cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2HSV)[..., 1] < smax * 255).astype(np.uint8) * 255)
    ys, xs = np.nonzero(m); r = _rng(seed); idx = r.choice(len(ys), n, replace=False); out = [tuple(int(v) for v in im[ys[i], xs[i], :3]) for i in idx]
    return sorted(out, key=lambda c: sum(c))
GOLD = [(30, 105, 170), (45, 160, 225), (90, 205, 250), (20, 70, 120)]   # dark, base, highlight, deep shadow (BGR)
def plait(lay, al, P, rng, x, y, length, w, pal, rings, sway=1.2, lean=0.0, step=None, tuft=7, style='gold'):
    """a braid hanging from (x,y): a solid body, diagonal bars alternating over it, gold rings at the given fractions, a loose tuft at the end"""
    step = step or 2.0; m = int(length / step)
    def cen(t): return x + lean * length * t * t + sway * np.sin(t * 4.0) * t, y + t * length
    ts = np.linspace(0, 1, 24); half = lambda t: w * (1 - 0.2 * t) / 2
    body = np.array([P(cen(t)[0] - half(t), cen(t)[1]) for t in ts] + [P(cen(t)[0] + half(t), cen(t)[1]) for t in ts[::-1]], np.int32)
    cv2.fillPoly(lay, [body], shade(pal[len(pal) // 2], 0.4)); cv2.fillPoly(al, [body], 255)
    for k in range(m):
        t = k / m; cx, cy = cen(t); c = pal[rng.randint(len(pal))]; wk = half(t) * 1.05; sgn = 1 if k % 2 == 0 else -1
        a, b = (cx - sgn * wk, cy - 0.3), (cx + sgn * wk, cy + step * 1.25)
        cv2.line(lay, P(*a), P(*b), shade(c, 1.12 if sgn > 0 else 0.95), max(2, int(step * S * 0.80)), cv2.LINE_AA)
        cv2.line(lay, P(a[0], a[1] + step * .55), P(b[0], b[1] + step * .55), shade(c, 0.5), max(1, int(S * 0.5)), cv2.LINE_AA)   # the shadow edge of the bar
        cv2.line(al, P(*a), P(*b), 255, max(2, int(step * S * 0.8)), cv2.LINE_AA)
    # loose end
    ex, ey = cen(1.0)
    for i in range(int(tuft * 2.2)):
        c = pal[rng.randint(len(pal))]; dx = rng.uniform(-w * .5, w * .5); ln = rng.uniform(tuft * 0.5, tuft)
        cv2.line(lay, P(ex + dx * .4, ey - 1), P(ex + dx * 1.3, ey + ln), shade(c, rng.uniform(.8, 1.15)), max(1, int(S * 0.55)), cv2.LINE_AA); cv2.line(al, P(ex + dx * .4, ey - 1), P(ex + dx * 1.3, ey + ln), 255, max(1, int(S * 0.55)), cv2.LINE_AA)
    for f in rings:
        cx, cy = cen(f); rw = half(f) + 0.8; hh = 1.45
        if style == 'gold': base, hi, lo, deep = GOLD[1], GOLD[2], GOLD[0], GOLD[3]
        else: base, hi, lo, deep = SILVER                                              # silver band
        box = np.array([P(cx - rw, cy - hh), P(cx + rw, cy - hh + 0.4), P(cx + rw, cy + hh + 0.4), P(cx - rw, cy + hh)], np.int32)
        cv2.fillPoly(lay, [box], deep); cv2.fillPoly(al, [box], 255)
        inner = np.array([P(cx - rw + .25, cy - hh + .3), P(cx + rw - .25, cy - hh + .65), P(cx + rw - .25, cy + hh), P(cx - rw + .25, cy + hh - .3)], np.int32); cv2.fillPoly(lay, [inner], base)
        cv2.line(lay, P(cx - rw + .6, cy - hh + .7), P(cx + rw - .6, cy - hh + 1.0), hi, max(1, int(S * 0.4)), cv2.LINE_AA)
        cv2.line(lay, P(cx - rw + .4, cy + hh - .3), P(cx + rw - .4, cy + hh), lo, max(1, int(S * 0.35)), cv2.LINE_AA)
        if style == 'obsidian':                                                         # a polished black crystal set in the band
            gx, gy = cx + 0.2, cy + 0.15; g = np.array([P(gx, gy - 2.3), P(gx + 1.7, gy), P(gx, gy + 2.3), P(gx - 1.7, gy)], np.int32)
            cv2.fillPoly(al, [np.array([P(gx, gy - 2.5), P(gx + 1.9, gy), P(gx, gy + 2.5), P(gx - 1.9, gy)], np.int32)], 255)
            cv2.fillPoly(lay, [np.array([P(gx, gy - 2.5), P(gx + 1.9, gy), P(gx, gy + 2.5), P(gx - 1.9, gy)], np.int32)], (150, 150, 158))   # silver bezel
            cv2.fillPoly(lay, [g], (26, 20, 24))
            cv2.fillPoly(lay, [np.array([P(gx, gy - 2.1), P(gx + 1.0, gy - .2), P(gx, gy + .3), P(gx - .9, gy - .3)], np.int32)], (70, 52, 66))   # the facet that catches light
            cv2.circle(lay, P(gx - .35, gy - .9), max(1, int(S * 0.32)), (238, 236, 244), -1, cv2.LINE_AA)                                        # the glint
SILVER = [(158, 160, 168), (226, 228, 236), (96, 98, 108), (58, 58, 68)]   # base, highlight, shade, deep
SILVER = (SILVER[0], SILVER[1], SILVER[2], SILVER[3])
