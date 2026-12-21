"""Studded clubs from your own photo downloads (Wikimedia Commons): cut out, coloured when black-and-white, turned head up, written to assets_src/swords/extra/extra_club.json
   python3 tools/swords/club_photos.py .      (reads assets_src/swords/_work/club/*.jpg)"""
import cv2, numpy as np, os, sys, json
R = sys.argv[1] if len(sys.argv) > 1 else "."; W = os.path.join(R, "assets_src", "swords", "_work", "club"); OUT = os.path.join(R, "assets_src", "swords", "extra"); PXM = 420; meta = []
def ramp(v, lo, hi):                      # v 0..1 -> colour between lo and hi (BGR)
    v = np.clip(v, 0, 1)[..., None]; return (np.array(lo) * (1 - v) + np.array(hi) * v)
def kanabo_base():
    g = cv2.imread(os.path.join(W, "kanabo_ring.jpg"), 0); h, w = g.shape; b = cv2.GaussianBlur(g, (0, 0), 2)
    m = np.zeros_like(g); m[:, :1730] = (b[:, :1730] < 118); m[:, 1730:] = (b[:, 1730:] < 95); m = (m * 255).astype(np.uint8)
    m = cv2.morphologyEx(m, cv2.MORPH_CLOSE, np.ones((7, 7), np.uint8)); n, lab, st, _ = cv2.connectedComponentsWithStats(m); m = ((lab == 1 + np.argmax(st[1:, 4])) * 255).astype(np.uint8)
    ff = m.copy(); mm = np.zeros((h + 2, w + 2), np.uint8); cv2.floodFill(ff, mm, (0, 0), 255); holes = cv2.bitwise_not(ff); holes[:, 1700:] = 0; m = m | holes      # the ring keeps its hole
    gc = np.full(g.shape, cv2.GC_BGD, np.uint8); gc[cv2.dilate(m, np.ones((9, 9), np.uint8)) > 0] = cv2.GC_PR_BGD; gc[m > 0] = cv2.GC_PR_FGD; gc[cv2.erode(m, np.ones((9, 9), np.uint8)) > 0] = cv2.GC_FGD
    cv2.grabCut(cv2.cvtColor(g, cv2.COLOR_GRAY2BGR), gc, None, np.zeros((1, 65)), np.zeros((1, 65)), 4, cv2.GC_INIT_WITH_MASK); m = ((gc == 1) | (gc == 3)).astype(np.uint8) * 255
    fringe = (m > 0) & (cv2.erode(m, np.ones((31, 31), np.uint8)) == 0) & (b > 125); m[fringe] = 0          # pale cloth shadow along the edge
    m = cv2.morphologyEx(m, cv2.MORPH_OPEN, np.ones((5, 5), np.uint8)); n, lab, st, _ = cv2.connectedComponentsWithStats(m); m = ((lab == 1 + np.argmax(st[1:, 4])) * 255).astype(np.uint8)
    g1 = cv2.GaussianBlur(g, (0, 0), 1.0); band = (m > 0) & (cv2.erode(m, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (13, 13))) == 0); band[:, 560:] = False; m[band & (g1 > 108)] = 0          # the pale cloth smears stuck to the head's edge
    ho = cv2.morphologyEx(m[:, :560], cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (11, 11))); m[:, :560] = ho          # thin cloth-shadow smears along the head go, the round stud bumps stay
    # the shaft is a straight bar: per column keep only the rows between the smoothed top and bottom edges (kills cloth specks stuck to it)
    top = np.full(w, -1.0); bot = np.full(w, -1.0)
    for x in range(520, 1722):
        r = np.nonzero(m[:, x] > 0)[0]
        if len(r): top[x] = r.min(); bot[x] = r.max()
    for x in range(520, 1722):
        lo, hi = max(520, x - 60), min(1722, x + 61); t_ = np.median(top[lo:hi][top[lo:hi] >= 0]); b_ = np.median(bot[lo:hi][bot[lo:hi] >= 0])
        m[:int(t_) - 1, x] = 0; m[int(b_) + 2:, x] = 0
    # colour: wood, iron ring and collar, iron studs (the photo is black and white)
    f = g.astype(np.float32) / 255.0; wood = ramp((f / 0.55) ** 0.9, (16, 24, 40), (82, 120, 176)); iron = ramp(f / 0.5, (30, 30, 28), (150, 150, 146)); stud = ramp(f / 0.7, (36, 40, 46), (170, 178, 186))
    col = wood.copy(); X = np.arange(w)[None, :].repeat(h, 0); col[X >= 1722] = iron[X >= 1722]
    s = np.zeros((h, w), np.uint8)
    for cx_, cy_, r_ in ((178, 156, 17), (230, 155, 18), (290, 153, 18), (348, 152, 18), (410, 152, 18)): cv2.circle(s, (cx_, cy_), int(r_ * 0.9), 1, -1)      # the five round studs (circle search on the photo)
    s = (s > 0) & (m > 0)
    col[s] = stud[s]; col = np.clip(col, 0, 255).astype(np.uint8)
    return np.dstack([col, cv2.GaussianBlur(m, (0, 0), 1.0)])                  # the whole photo, coloured, with the cut-out as alpha
def kanabo_ring():
    rgba = kanabo_base(); ys, xs = np.nonzero(rgba[..., 3] > 127); rgba = rgba[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    rgba = cv2.rotate(rgba, cv2.ROTATE_90_CLOCKWISE)                              # the studded head up, the ring at the grip
    rgba = cv2.copyMakeBorder(rgba, 3, 3, 3, 3, cv2.BORDER_CONSTANT, value=(0, 0, 0, 0)); return rgba

def straighten(b, x0=0, x1=1722, win=150):
    """the photo's club leans a little: shift every column so the centre line is level (so pieces of it can be joined)"""
    h, w = b.shape[:2]; a = b[..., 3] > 127; c = np.full(w, np.nan)
    for x in range(w):
        r = np.nonzero(a[:, x])[0]
        if len(r): c[x] = (r.min() + r.max()) / 2.0
    cs = np.copy(c)
    for x in range(w):
        lo, hi = max(0, x - win), min(w, x + win + 1); v = c[lo:hi]; v = v[~np.isnan(v)]; cs[x] = np.median(v) if len(v) else np.nan
    cs = np.where(np.isnan(cs), np.nanmean(cs[:1700]), cs); cs[1722:] = cs[1721]; sh = cs - h / 2.0
    mapy = (np.arange(h)[:, None] + sh[None, :]).astype(np.float32); mapx = np.arange(w, dtype=np.float32)[None, :].repeat(h, 0)
    return cv2.remap(b, mapx, mapy, cv2.INTER_CUBIC, borderMode=cv2.BORDER_CONSTANT, borderValue=(0, 0, 0, 0)), sh
def iron_patch(b):
    """a piece of the real iron collar to use as plate texture"""
    return b[100:170, 1732:1788, :3].copy()
def lang_ya_bang(b):
    """a 1.7 m wolf-tooth club from the same photo: the studded head twice (one copy joined below the other), an iron plate under each stud (real iron texture from the collar), the shaft stretched along its grain, the iron end cap"""
    st, sh = straighten(b); H = st.shape[0]; yc = H // 2
    studs = [(178, 156), (230, 155), (290, 153), (348, 152), (410, 152)]; studs = [(x, int(round(y - sh[x]))) for x, y in studs]
    def piece(x0, x1): return st[:, x0:x1].copy()
    A = piece(0, 485); B = piece(140, 485); shaft = piece(485, 1722); cap = piece(1722, 1796)
    def thick(p, col):
        r = np.nonzero(p[:, col, 3] > 127)[0]; return (r.max() - r.min() + 1) if len(r) else 1
    # the copy: scale it across so that its thick end meets the thin end of the first head, the shaft goes on with the same width
    def tsm(p):
        t = np.array([thick(p, c) if (p[:, c, 3] > 127).any() else 0 for c in range(p.shape[1])], np.float32); k = 25
        return np.array([np.median(t[max(0, c - k):c + k + 1]) for c in range(len(t))], np.float32)
    Th = float(tsm(A)[A.shape[1] - 6])                                      # the thickness where the first head ends: every copy and the shaft keep it
    def equal(p):
        t = tsm(p); mapx = np.arange(p.shape[1], dtype=np.float32)[None, :].repeat(H, 0); mapy = (yc + (np.arange(H)[:, None] - yc) * (t[None, :] / Th)).astype(np.float32)
        return cv2.remap(p, mapx, mapy, cv2.INTER_CUBIC, borderMode=cv2.BORDER_CONSTANT, borderValue=(0, 0, 0, 0)), t
    Bs, tB = equal(B); shaft_s, _ = equal(shaft); cap_s, _ = equal(cap); f = 1.0
    # plates: iron texture under every stud (both heads); the stud itself is pasted back on top
    ip = iron_patch(b); ip = cv2.resize(ip, (200, 200), interpolation=cv2.INTER_CUBIC); ip = cv2.GaussianBlur(ip, (0, 0), 1.2)
    def plated(p, pts, fs):
        """pts: (dest x, dest y, source x, source y, scale): a plate under each stud, then the real stud pixels (copied from the source stud, shrunk for the side rows) on top"""
        out = p.copy()
        for (cx, cy, sx, sy, sc) in pts:
            cy = int(yc + (cy - yc) * fs); sy = int(yc + (sy - yc) * fs); r = 19.0 * fs * sc; S = int(r * 2.35); x0, y0 = cx - S // 2, cy - S // 2
            if x0 < 0 or y0 < 0 or x0 + S > p.shape[1] or y0 + S > H: continue
            yy, xx = np.mgrid[0:S, 0:S].astype(np.float32); d = ((abs(xx - S / 2) / (S / 2)) ** 3.5 + (abs(yy - S / 2) / (S / 2)) ** 3.5) ** (1 / 3.5); inside = np.clip((1.0 - d) * S / 2.4, 0, 1)
            tex = cv2.resize(ip, (S, S), interpolation=cv2.INTER_AREA).astype(np.float32); bev = 1.0 + 0.22 * (np.clip(1 - np.minimum(xx, yy) / (S * 0.12), 0, 1) - np.clip(1 - np.minimum(S - xx, S - yy) / (S * 0.12), 0, 1))
            tex = np.clip(tex * bev[..., None] * 1.05 + 4, 0, 255); sh_ = cv2.GaussianBlur((inside * 255).astype(np.uint8), (0, 0), 3); roi = out[y0:y0 + S, x0:x0 + S]
            roi[..., :3] = (roi[..., :3] * (1 - 0.35 * sh_[..., None] / 255.0)).astype(np.uint8); k = inside[..., None]; roi[..., :3] = (roi[..., :3] * (1 - k) + tex * k).astype(np.uint8)
            Rs = int(19.0 * fs * 0.9) + 1; Rd = max(3, int(round(Rs * sc)))
            if sx - Rs < 0 or sy - Rs < 0 or sx + Rs >= p.shape[1] or sy + Rs >= H or cx - Rd < 0 or cy - Rd < 0 or cx + Rd >= p.shape[1] or cy + Rd >= H: continue
            patch = cv2.resize(p[sy - Rs:sy + Rs + 1, sx - Rs:sx + Rs + 1, :3], (2 * Rd + 1, 2 * Rd + 1), interpolation=cv2.INTER_AREA)
            mk = np.zeros((2 * Rd + 1, 2 * Rd + 1), np.uint8); cv2.circle(mk, (Rd, Rd), int(Rd * 0.93), 255, -1); mk = cv2.GaussianBlur(mk, (0, 0), 0.8)[..., None] / 255.0
            dst = out[cy - Rd:cy + Rd + 1, cx - Rd:cx + Rd + 1, :3]; dst[:] = (patch * mk + dst * (1 - mk)).astype(np.uint8)
        return out
    pitch = 58; side = 0; rows = [(x, y, x, y, 1.0) for (x, y) in studs]
    for i, (x, y) in enumerate(studs):                                     # the side rows: smaller copies of the same studs, half a pitch along, above and below the middle row
        for j, dy in enumerate(() if side == 0 else (-side, side)):
            xx_ = x + pitch // 2 * (1 if j == 0 else -1)
            if 150 < xx_ < 470: rows.append((xx_, yc + dy, x, y, 0.78))
    A2 = plated(A, rows, 1.0)
    rowsB = [(x - 140, int(round(yc + (y - yc) * Th / tB[min(len(tB) - 1, x - 140)])), x - 140, int(round(yc + (sy - yc) * Th / tB[min(len(tB) - 1, sx - 140)])), sc) for (x, y, sx, sy, sc) in rows if x - 140 > 0 and sx - 140 > 0]
    B2 = plated(Bs, rowsB, 1.0); B2 = np.concatenate([B2, B2], axis=1)
    # shaft: stretch along the grain to 1.7 m in all
    pxm_src = 1660.0; head_m = (A2.shape[1] + B2.shape[1]) / pxm_src; cap_m = cap_s.shape[1] / pxm_src; shaft_len = int(round((1.70 - head_m - cap_m) * pxm_src))
    shaft_l = cv2.resize(shaft_s, (shaft_len, H), interpolation=cv2.INTER_CUBIC)
    strip = np.concatenate([A2, B2, shaft_l, cap_s], axis=1); ys, xs = np.nonzero(strip[..., 3] > 127); strip = strip[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    rgba = cv2.rotate(strip, cv2.ROTATE_90_CLOCKWISE); return cv2.copyMakeBorder(rgba, 3, 3, 3, 3, cv2.BORDER_CONSTANT, value=(0, 0, 0, 0))
def add(id_, name, rgba, lenM, **kw):
    k = PXM * lenM / rgba.shape[0]; im = cv2.resize(rgba, (max(3, int(round(rgba.shape[1] * k))), int(round(PXM * lenM))), interpolation=cv2.INTER_AREA)
    xs = np.nonzero(im[im.shape[0] * 3 // 4, :, 3] > 40)[0]; cx = float(xs.mean()) if len(xs) else im.shape[1] / 2
    cv2.imwrite(os.path.join(OUT, id_ + ".png"), im); meta.append(dict(id=id_, name=name, w=im.shape[1], h=im.shape[0], pxm=PXM, cx=round(cx, 1), lenM=lenM, **kw))
add("club_kanabo_ring", "Studded club with iron ring (kanabo type)", kanabo_ring(), 1.15, family="blunt", hands=2, gripA=0.2, gripB=0.5, dmin=26, dmax=42, speed=0.75, risky=False)
add("club_lang_ya_bang", "Wolf-tooth club (lang ya bang)", lang_ya_bang(kanabo_base()), 1.70, family="blunt", hands=2, gripA=0.25, gripB=0.65, dmin=30, dmax=48, speed=0.62, risky=False)
json.dump(meta, open(os.path.join(OUT, "extra_club.json"), "w"), indent=1); print("clubs:", [m["id"] for m in meta])
