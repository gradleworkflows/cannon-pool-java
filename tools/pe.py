"""pe: a headless pixel-art editor for Claude, driven by text commands (state kept in a session file between calls).
   python3 tools/pe.py SESSION "new 200 100; color #aa3322; brush 2; mirror m1 90 100 0; stroke 20 30 60 40 90 35; view 0 0 120 80"
Everything is in IMAGE PIXELS. A pixel (x, y) covers x..x+1, y..y+1; coordinates written with a fraction (100.0 = the edge between pixel 99 and 100) are exact points.
The virtual mouse: move x y / down / up. Every command that moves it reports where it is (image pixel, colour under it, layer).
After every stroke a small zoomed GUIDE picture (pixel grid, coordinate rulers, mirror lines, reference under it) is saved in SESSION.guide/ : guides are only for looking, delete the folder when done.
Commands (';' or newline separates them):
  new W H | layer NAME | use NAME | hide NAME | show NAME | layers | clear | undo | redo
  color #rrggbb [alpha] | pick x y | brush N [round|square] | tool pencil|eraser|line|rect|rectfill|ellipse|ellipsefill|dither|lighten|darken|fill|smudge | tol N (fill tolerance)
  mirror ID ANGLE X Y   a mirror line through point (X, Y) at ANGLE degrees (0 = horizontal line, 90 = vertical line, 45 = rising diagonal); several lines combine
  mirror off ID | mirrors (list) | mirrors clear
  move x y | down | up | stroke x1 y1 x2 y2 ...  (down at the first point, up at the last)
  line x1 y1 x2 y2 | rect x1 y1 x2 y2 [fill] | ellipse cx cy rx ry [fill] | poly x1 y1 x2 y2 ... [fill] | fill x y | dot x y
  copy x1 y1 x2 y2 dx dy (copy the box to a shifted place) | cut x1 y1 x2 y2 dx dy (move it) | flip x1 y1 x2 y2 h|v
  ref FILE [scale ox oy alpha]  (a reference picture under everything, drawn at scale, offset in image pixels) | ref off
  view x1 y1 x2 y2 [zoom]  (write the picture of that box now) | whole [zoom] | guide on|off | cursor (report)
  save FILE.png [layer]  (flattened, or one layer) | meta FILE_INDEX KEY mx my px py [bot]  (add the game's index.json entry)"""
import sys, os, re, json, pickle, math
import numpy as np
from PIL import Image, ImageDraw

def hexrgb(s):
    s = s.lstrip('#'); return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))

class PE:
    def __init__(self, path):
        self.path = path; self.W = self.H = 0; self.layers = {}; self.order = []; self.cur = None; self.hidden = set(); self.color = (0, 0, 0, 255); self.brush = 1; self.shape = 'round'
        self.tool = 'pencil'; self.tol = 0; self.mirrors = {}; self.ref = None; self.guide = True; self.undo_s = []; self.redo_s = []; self.mx = self.my = 0.0; self.is_down = False
        self.stroke_pts = []; self.start = None; self.snap = None; self.gcount = 0; self.dirty = None
        if os.path.exists(path): self.__dict__.update(pickle.load(open(path, 'rb')))
    def save_state(self):
        d = {k: v for k, v in self.__dict__.items() if k not in ('path',)}; pickle.dump(d, open(self.path, 'wb'))
    # ---------------------------------------------------------------- mirrors: reflect a pixel across every line (the set closes under all lines)
    def reflect(self, p, ang, c):
        a = math.radians(ang); d = (math.cos(a), math.sin(a)); v = (p[0] - c[0], p[1] - c[1]); t = v[0] * d[0] + v[1] * d[1]
        return (2 * (c[0] + d[0] * t) - p[0], 2 * (c[1] + d[1] * t) - p[1])
    def mirrored(self, pix):
        pts = {(x, y) for x, y in pix}
        if not self.mirrors: return pts
        for _ in range(3):                                                                  # a few rounds close the group for two or three lines
            new = set(pts)
            for (ang, c) in self.mirrors.values():
                for (x, y) in pts:
                    q = self.reflect((x + 0.5, y + 0.5), ang, c); new.add((int(math.floor(q[0])), int(math.floor(q[1]))))
            if new == pts: break
            pts = new
        return pts
    # ---------------------------------------------------------------- drawing
    def L(self): return self.layers[self.cur]
    def begin(self): self.snap = {k: v.copy() for k, v in self.layers.items()}; self.dirty = None
    def end(self):
        if self.snap is not None:
            self.undo_s.append(self.snap); self.undo_s = self.undo_s[-40:]; self.redo_s = []; self.snap = None
    def stamp(self, x, y):
        r = self.brush; x, y = int(math.floor(x)), int(math.floor(y))
        if r <= 1: return [(x, y)]
        out = []; lo = -(r // 2); hi = lo + r                                                  # odd brush: centred on the pixel; even brush: centred on its top-left corner
        for dy in range(lo, hi):
            for dx in range(lo, hi):
                if self.shape == 'square': out.append((x + dx, y + dy)); continue
                cx = dx + (0.0 if r % 2 else 0.5); cy = dy + (0.0 if r % 2 else 0.5)
                if cx * cx + cy * cy <= (r / 2.0) ** 2 + 0.25: out.append((x + dx, y + dy))
        return out
    @staticmethod
    def seg(x1, y1, x2, y2):
        x1, y1, x2, y2 = int(math.floor(x1)), int(math.floor(y1)), int(math.floor(x2)), int(math.floor(y2)); n = max(abs(x2 - x1), abs(y2 - y1), 1); pts = []
        for i in range(n + 1): pts.append((round(x1 + (x2 - x1) * i / n), round(y1 + (y2 - y1) * i / n)))
        return pts
    def paint(self, pix, tool=None):
        tool = tool or self.tool; pts = self.mirrored(pix); A = self.L(); H, W = A.shape[:2]; xs = [p[0] for p in pts]; ys = [p[1] for p in pts]
        for (x, y) in pts:
            if not (0 <= x < W and 0 <= y < H): continue
            if tool in ('pencil', 'line', 'rect', 'rectfill', 'ellipse', 'ellipsefill'): A[y, x] = self.color
            elif tool == 'eraser': A[y, x] = (0, 0, 0, 0)
            elif tool == 'dither':
                if (x + y) % 2 == 0: A[y, x] = self.color
            elif tool in ('lighten', 'darken'):
                if A[y, x, 3] > 0:
                    k = 1.18 if tool == 'lighten' else 0.82; A[y, x, :3] = np.clip(A[y, x, :3].astype(float) * k + (8 if tool == 'lighten' else -4), 0, 255)
            elif tool == 'smudge':
                pass
        if pts:
            b = (min(xs), min(ys), max(xs), max(ys)); d = self.dirty; self.dirty = b if d is None else (min(d[0], b[0]), min(d[1], b[1]), max(d[2], b[2]), max(d[3], b[3]))
    def flood(self, x, y):
        A = self.L(); H, W = A.shape[:2]; seeds = self.mirrored([(int(x), int(y))]); cnt = 0
        for (sx, sy) in seeds:
            if not (0 <= sx < W and 0 <= sy < H): continue
            tgt = A[sy, sx].astype(int).copy(); seen = np.zeros((H, W), bool); st = [(sx, sy)]
            while st:
                cx, cy = st.pop()
                if not (0 <= cx < W and 0 <= cy < H) or seen[cy, cx]: continue
                if np.abs(A[cy, cx].astype(int) - tgt).max() > self.tol: continue
                seen[cy, cx] = True; st += [(cx + 1, cy), (cx - 1, cy), (cx, cy + 1), (cx, cy - 1)]
            A[seen] = self.color if self.tool != 'eraser' else (0, 0, 0, 0); cnt += int(seen.sum())
            ys, xs = np.nonzero(seen)
            if len(xs): b = (xs.min(), ys.min(), xs.max(), ys.max()); d = self.dirty; self.dirty = b if d is None else (min(d[0], b[0]), min(d[1], b[1]), max(d[2], b[2]), max(d[3], b[3]))
        return cnt
    def shape_pix(self, kind, x1, y1, x2, y2):
        pts = []
        if kind == 'line': pts = self.seg(x1, y1, x2, y2)
        elif kind in ('rect', 'rectfill'):
            xa, xb = sorted((int(math.floor(x1)), int(math.floor(x2)))); ya, yb = sorted((int(math.floor(y1)), int(math.floor(y2))))
            if kind == 'rectfill': pts = [(x, y) for y in range(ya, yb + 1) for x in range(xa, xb + 1)]
            else: pts = self.seg(xa, ya, xb, ya) + self.seg(xb, ya, xb, yb) + self.seg(xb, yb, xa, yb) + self.seg(xa, yb, xa, ya)
        elif kind in ('ellipse', 'ellipsefill'):
            cx, cy = (x1 + x2) / 2.0, (y1 + y2) / 2.0; rx, ry = abs(x2 - x1) / 2.0, abs(y2 - y1) / 2.0; n = int(max(rx, ry) * 8) + 16
            if kind == 'ellipsefill':
                for y in range(int(cy - ry) - 1, int(cy + ry) + 2):
                    for x in range(int(cx - rx) - 1, int(cx + rx) + 2):
                        if rx > 0 and ry > 0 and ((x + 0.5 - cx) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2 <= 1: pts.append((x, y))
            else:
                for i in range(n): a = 2 * math.pi * i / n; pts.append((int(math.floor(cx + rx * math.cos(a) - 1e-9 * 0)), int(math.floor(cy + ry * math.sin(a)))))
        if kind in ('line', 'rect', 'ellipse'):
            out = []
            for (x, y) in pts: out += self.stamp(x, y)
            return out
        return pts
    # ---------------------------------------------------------------- the virtual mouse
    def report(self):
        ix, iy = int(math.floor(self.mx)), int(math.floor(self.my)); under = '-'
        if self.cur and 0 <= ix < self.W and 0 <= iy < self.H:
            c = self.L()[iy, ix]; under = '#%02x%02x%02x a%d' % tuple(c)
        return f"mouse ({self.mx:.1f},{self.my:.1f}) pixel ({ix},{iy}) under {under} layer {self.cur} tool {self.tool} colour #{self.color[0]:02x}{self.color[1]:02x}{self.color[2]:02x} brush {self.brush} {'DOWN' if self.is_down else 'up'}"
    def move(self, x, y):
        px, py = self.mx, self.my; self.mx, self.my = float(x), float(y)
        if self.is_down:
            self.stroke_pts.append((self.mx, self.my))
            if self.tool in ('pencil', 'eraser', 'dither', 'lighten', 'darken'):
                pix = []
                for (a, b) in self.seg(px, py, self.mx, self.my): pix += self.stamp(a, b)
                self.paint(pix)
    def down(self):
        if self.is_down: return
        self.begin(); self.is_down = True; self.start = (self.mx, self.my); self.stroke_pts = [(self.mx, self.my)]
        if self.tool in ('pencil', 'eraser', 'dither', 'lighten', 'darken'): self.paint(self.stamp(self.mx, self.my))
        elif self.tool == 'fill': self.flood(self.mx, self.my)
    def up(self):
        if not self.is_down: return None
        self.is_down = False
        if self.tool in ('line', 'rect', 'rectfill', 'ellipse', 'ellipsefill'):
            self.paint(self.shape_pix(self.tool, self.start[0], self.start[1], self.mx, self.my))
        self.end(); return self.make_guide()
    # ---------------------------------------------------------------- pictures
    def flat(self, bg=None):
        im = Image.new('RGBA', (self.W, self.H), (0, 0, 0, 0))
        for k in self.order:
            if k in self.hidden: continue
            im.alpha_composite(Image.fromarray(self.layers[k], 'RGBA'))
        return im
    def box_image(self, x1, y1, x2, y2, zoom):
        x1, y1 = max(0, int(x1)), max(0, int(y1)); x2, y2 = min(self.W, int(x2)), min(self.H, int(y2)); w, h = x2 - x1, y2 - y1; z = zoom
        base = Image.new('RGBA', (w * z, h * z), (0, 0, 0, 255)); px = base.load()
        for yy in range(h * z):
            for xx in range(w * z):
                px[xx, yy] = (46, 46, 52, 255) if ((xx // z + yy // z) % 2 == 0) else (60, 60, 66, 255)
        if self.ref is not None:
            f, sc, ox, oy, al = self.ref; r = Image.open(f).convert('RGBA'); r = r.resize((max(1, int(r.width * sc)), max(1, int(r.height * sc))), Image.LANCZOS)
            lay = Image.new('RGBA', (self.W, self.H), (0, 0, 0, 0)); lay.paste(r, (int(ox), int(oy))); crop = lay.crop((x1, y1, x2, y2)).resize((w * z, h * z), Image.NEAREST)
            a = np.asarray(crop).copy(); a[..., 3] = (a[..., 3] * al).astype(np.uint8); base.alpha_composite(Image.fromarray(a, 'RGBA'))
        fl = self.flat().crop((x1, y1, x2, y2)).resize((w * z, h * z), Image.NEAREST); base.alpha_composite(fl)
        d = ImageDraw.Draw(base)
        if z >= 6:
            for i in range(w + 1): d.line([(i * z, 0), (i * z, h * z)], fill=(255, 255, 255, 10))
            for j in range(h + 1): d.line([(0, j * z), (w * z, j * z)], fill=(255, 255, 255, 10))
        for (ang, c) in self.mirrors.values():                                                     # the mirror lines, dashed magenta
            a = math.radians(ang); dx, dy = math.cos(a), math.sin(a); L = 4000
            pa = ((c[0] - dx * L - x1) * z, (c[1] - dy * L - y1) * z); pb = ((c[0] + dx * L - x1) * z, (c[1] + dy * L - y1) * z)
            n = 400
            for i in range(0, n, 2):
                t0, t1 = i / n, (i + 1) / n; d.line([(pa[0] + (pb[0] - pa[0]) * t0, pa[1] + (pb[1] - pa[1]) * t0), (pa[0] + (pb[0] - pa[0]) * t1, pa[1] + (pb[1] - pa[1]) * t1)], fill=(255, 60, 220, 255), width=1)
        step = 5 if w <= 60 else 10 if w <= 140 else 20 if w <= 320 else 50                          # rulers with labels
        pad = 22; out = Image.new('RGBA', (w * z + pad, h * z + pad), (20, 20, 24, 255)); out.paste(base, (pad, pad)); d = ImageDraw.Draw(out)
        for x in range((x1 // step) * step, x2 + 1, step):
            if x >= x1: X = pad + (x - x1) * z; d.line([(X, pad - 6), (X, pad)], fill=(220, 220, 120, 255)); d.text((X + 1, 2), str(x), fill=(220, 220, 120, 255))
        for y in range((y1 // step) * step, y2 + 1, step):
            if y >= y1: Y = pad + (y - y1) * z; d.line([(pad - 6, Y), (pad, Y)], fill=(220, 220, 120, 255)); d.text((0, Y + 1), str(y), fill=(220, 220, 120, 255))
        if self.is_down or True:
            mx, my = pad + (self.mx - x1) * z, pad + (self.my - y1) * z
            if x1 <= self.mx <= x2 and y1 <= self.my <= y2: d.line([(mx - 6, my), (mx + 6, my)], fill=(80, 255, 255, 255)); d.line([(mx, my - 6), (mx, my + 6)], fill=(80, 255, 255, 255))
        return out
    def make_guide(self):
        if not self.guide or self.dirty is None: return None
        gd = self.path + '.guide'; os.makedirs(gd, exist_ok=True); b = self.dirty; pad = 6
        x1, y1, x2, y2 = b[0] - pad, b[1] - pad, b[2] + pad + 1, b[3] + pad + 1; w, h = x2 - x1, y2 - y1
        if w < 40: x1 -= (40 - w) // 2; x2 = x1 + 40
        if h < 28: y1 -= (28 - h) // 2; y2 = y1 + 28
        return self.write_view(x1, y1, x2, y2, None, os.path.join(gd, 'g%03d.png' % self.gcount))
    def write_view(self, x1, y1, x2, y2, zoom, fn):
        x1, y1 = max(0, int(x1)), max(0, int(y1)); x2, y2 = min(self.W, int(x2)), min(self.H, int(y2)); w, h = x2 - x1, y2 - y1
        z = zoom or max(1, min(16, 520 // max(w, 1), 340 // max(h, 1)))
        im = self.box_image(x1, y1, x2, y2, z).convert('RGB').quantize(48); im.save(fn, optimize=True); self.gcount += 1
        return f"{fn}  [pixels {x1},{y1} to {x2},{y2}, zoom {z}]"

def run(sess, text):
    p = PE(sess); out = []
    def num(s): return float(s)
    for raw in re.split(r'[;\n]', text):
        t = raw.strip()
        if not t or t.startswith('#'): continue
        a = t.split(); c = a[0]; r = a[1:]
        try:
            if c == 'new':
                p.W, p.H = int(r[0]), int(r[1]); p.layers = {'main': np.zeros((p.H, p.W, 4), np.uint8)}; p.order = ['main']; p.cur = 'main'; p.undo_s = []; out.append(f'canvas {p.W}x{p.H}')
            elif c == 'layer': p.layers[r[0]] = np.zeros((p.H, p.W, 4), np.uint8); p.order.append(r[0]); p.cur = r[0]
            elif c == 'use': p.cur = r[0]
            elif c == 'hide': p.hidden.add(r[0])
            elif c == 'show': p.hidden.discard(r[0])
            elif c == 'layers': out.append('layers (bottom to top): ' + ', '.join(('*' if k == p.cur else '') + k + (' (hidden)' if k in p.hidden else '') for k in p.order))
            elif c == 'clear': p.begin(); p.L()[:] = 0; p.end()
            elif c == 'undo':
                if p.undo_s: p.redo_s.append({k: v.copy() for k, v in p.layers.items()}); p.layers = p.undo_s.pop(); out.append('undone')
            elif c == 'redo':
                if p.redo_s: p.undo_s.append({k: v.copy() for k, v in p.layers.items()}); p.layers = p.redo_s.pop(); out.append('redone')
            elif c == 'color':
                col = hexrgb(r[0]); p.color = col + (int(r[1]) if len(r) > 1 else 255,)
            elif c == 'pick':
                x, y = int(num(r[0])), int(num(r[1])); p.color = tuple(int(v) for v in p.L()[y, x]); out.append('colour #%02x%02x%02x a%d' % p.color)
            elif c == 'brush': p.brush = int(r[0]); p.shape = r[1] if len(r) > 1 else p.shape
            elif c == 'tool': p.tool = r[0]
            elif c == 'tol': p.tol = int(r[0])
            elif c == 'mirror':
                if r[0] == 'off': p.mirrors.pop(r[1], None)
                else: p.mirrors[r[0]] = (num(r[1]), (num(r[2]), num(r[3])))
                out.append('mirrors: ' + ', '.join(f'{k}: angle {v[0]:g} through ({v[1][0]:g},{v[1][1]:g})' for k, v in p.mirrors.items()))
            elif c == 'mirrors':
                if r and r[0] == 'clear': p.mirrors = {}
                out.append('mirrors: ' + (', '.join(f'{k}: angle {v[0]:g} through ({v[1][0]:g},{v[1][1]:g})' for k, v in p.mirrors.items()) or 'none'))
            elif c == 'move': p.move(num(r[0]), num(r[1])); out.append(p.report())
            elif c == 'down': p.down(); out.append(p.report())
            elif c == 'up':
                g = p.up(); out.append(p.report()); out.append('guide ' + g if g else '')
            elif c == 'stroke':
                v = [num(x) for x in r]; p.move(v[0], v[1]); p.down()
                for i in range(2, len(v), 2): p.move(v[i], v[i + 1])
                g = p.up(); out.append(p.report()); out.append('guide ' + g if g else '')
            elif c in ('line', 'rect', 'ellipse', 'poly', 'dot'):
                fill = 'fill' in r; v = [num(x) for x in r if x != 'fill']; p.begin()
                if c == 'line': p.paint(p.shape_pix('line', *v[:4]), 'line'); p.mx, p.my = v[2], v[3]
                elif c == 'rect': p.paint(p.shape_pix('rectfill' if fill else 'rect', *v[:4]), 'rect'); p.mx, p.my = v[2], v[3]
                elif c == 'ellipse': p.paint(p.shape_pix('ellipsefill' if fill else 'ellipse', v[0] - v[2], v[1] - v[3], v[0] + v[2], v[1] + v[3]), 'ellipse'); p.mx, p.my = v[0], v[1]
                elif c == 'dot': p.paint(p.stamp(v[0], v[1]), 'pencil'); p.mx, p.my = v[0], v[1]
                else:
                    pts = [(v[i], v[i + 1]) for i in range(0, len(v) - 1, 2)]; edge = []
                    for i in range(len(pts)): edge += p.shape_pix('line', *pts[i], *pts[(i + 1) % len(pts)])
                    if fill:
                        m = Image.new('L', (p.W, p.H), 0); ImageDraw.Draw(m).polygon(pts, fill=255); ys, xs = np.nonzero(np.asarray(m)); edge += list(zip(xs.tolist(), ys.tolist()))
                    p.paint(edge, 'pencil')
                p.end(); g = p.make_guide(); out.append(p.report()); out.append('guide ' + g if g else '')
            elif c == 'fill':
                p.begin(); n = p.flood(num(r[0]), num(r[1])); p.mx, p.my = num(r[0]), num(r[1]); p.end(); g = p.make_guide(); out.append(f'filled {n} pixels'); out.append('guide ' + g if g else '')
            elif c in ('copy', 'cut'):
                x1, y1, x2, y2, dx, dy = [int(num(v)) for v in r[:6]]; A = p.L(); p.begin(); blk = A[y1:y2, x1:x2].copy()
                if c == 'cut': A[y1:y2, x1:x2] = 0
                for yy in range(blk.shape[0]):
                    for xx in range(blk.shape[1]):
                        if blk[yy, xx, 3] > 0 and 0 <= y1 + yy + dy < p.H and 0 <= x1 + xx + dx < p.W: A[y1 + yy + dy, x1 + xx + dx] = blk[yy, xx]
                p.dirty = (min(x1, x1 + dx), min(y1, y1 + dy), max(x2, x2 + dx), max(y2, y2 + dy)); p.end(); g = p.make_guide(); out.append('guide ' + g if g else '')
            elif c == 'flip':
                x1, y1, x2, y2 = [int(num(v)) for v in r[:4]]; A = p.L(); p.begin(); blk = A[y1:y2, x1:x2].copy(); A[y1:y2, x1:x2] = blk[:, ::-1] if r[4] == 'h' else blk[::-1]
                p.dirty = (x1, y1, x2, y2); p.end(); g = p.make_guide(); out.append('guide ' + g if g else '')
            elif c == 'ref':
                if r[0] == 'off': p.ref = None
                else: p.ref = (r[0], num(r[1]) if len(r) > 1 else 1.0, num(r[2]) if len(r) > 2 else 0, num(r[3]) if len(r) > 3 else 0, num(r[4]) if len(r) > 4 else 0.5)
            elif c == 'guide': p.guide = r[0] == 'on'
            elif c == 'cursor': out.append(p.report())
            elif c == 'view':
                v = [int(num(x)) for x in r[:4]]; out.append('view ' + p.write_view(*v, int(r[4]) if len(r) > 4 else None, p.path + '.view.png'))
            elif c == 'whole': out.append('view ' + p.write_view(0, 0, p.W, p.H, int(r[0]) if r else None, p.path + '.view.png'))
            elif c == 'save':
                if len(r) > 1: Image.fromarray(p.layers[r[1]], 'RGBA').save(r[0], optimize=True)
                else: p.flat().save(r[0], optimize=True)
                out.append('saved ' + r[0])
            elif c == 'meta':
                idx = json.load(open(r[0])); mx, my, px, py = [float(v) for v in r[2:6]]; im = Image.open(os.path.basename(r[0]) and p.path + '.tmp.png') if False else None
                ent = dict(w=p.W, h=p.H, mx=mx, my=my, px=px, py=py, bot=float(r[6]) if len(r) > 6 else my + 90); idx['CANNON_ART'][r[1]] = ent; json.dump(idx, open(r[0], 'w'), indent=1); out.append('index entry ' + r[1])
            else: out.append('unknown command: ' + t)
        except Exception as e:
            out.append(f'ERROR in "{t}": {type(e).__name__}: {e}'); break
    p.save_state(); return '\n'.join(o for o in out if o)

if __name__ == '__main__':
    print(run(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else sys.stdin.read()))
