"""draws the IX-inch Dahlgren barrel and the fine details of the pivot chassis in tools/pe.py (the pixel app), as text commands:
   python3 tools/draw_dahlgren9_pe.py barrel | details
The barrel's silhouette is a polygon with a hand-like wobble, sampled from the X-inch profile with its chase squeezed to 131 in and its girth solved from 9,000 lb (make_dahlgren10.solve);
the rings and the dome rim are strokes. The details (bolts, holes, slots, the screw thread, hub rings) are drawn at the drawing's own coordinates on layers of a 1646 x 410 canvas."""
import numpy as np, math, subprocess, sys, os, random
sys.path.insert(0, os.path.dirname(__file__))
import make_dahlgren10 as M
HERE = os.path.dirname(os.path.abspath(__file__)); HAND = os.path.join(HERE, 'hand'); PE = os.path.join(HERE, 'pe.py')
def run(sess, cmd):
    r = subprocess.run(['python3', PE, sess, cmd], capture_output=True, text=True)
    if r.returncode or 'ERROR' in r.stdout + r.stderr: print((r.stdout + r.stderr)[-500:]); raise SystemExit(1)
def fl(p): return ' '.join('%.1f %.1f' % q for q in p)

def barrel(key='dahlgren9'):
    random.seed(9); kr, r, Lpx = M.solve(key); rmax = r.max(); x0 = 24; W = x0 + Lpx + 24; Hh = 2 * (int(math.ceil(rmax)) + 18); CY = Hh / 2.0; S = '/tmp/ix/b_' + key
    for f in ('', '.guide'):
        pass
    os.system(f'rm -rf {S} {S}.guide {S}.view.png')
    run(S, f'new {W} {Hh}; layer sil; use sil; color #ffffff')
    wob = np.convolve(np.random.default_rng(3).normal(0, 0.35, Lpx + 20), np.ones(9) / 9, 'same')
    idx = list(range(0, Lpx, 5)) + [Lpx - 1]; top = []; bot = []
    for i in idx:
        if r[i] < 0.4: continue
        w = wob[i] if 12 < i < Lpx - 12 else 0.0                                                          # keep the corners and the muzzle lip exact
        top.append((x0 + i, CY - r[i] - w)); bot.append((x0 + i, CY + r[i] + w))
    # exact corner points of the breech and the cascabel block
    run(S, 'poly ' + fl(top + bot[::-1]) + ' fill')
    run(S, 'layer groove; use groove; color #ffffff; brush 2 round')
    for xp in (692, 965, 1100, 1150, 1600):
        x = x0 + float(M.pos_of(xp - M.X0, Lpx)); ii = min(Lpx - 1, int(x - x0)); rr = r[ii]
        run(S, 'stroke %.1f %.1f %.1f %.1f %.1f %.1f' % (x, CY - rr, x + random.uniform(-0.6, 0.6), CY, x, CY + rr))
    cx = x0 + float(M.pos_of(768 - M.X0, Lpx)); ra = 0.92 * rmax                                          # the dome rim
    pts = [(cx + ra * math.cos(math.radians(a)) + random.uniform(-0.4, 0.4), CY + ra * math.sin(math.radians(a)) + random.uniform(-0.4, 0.4)) for a in range(90, 271, 6)]
    run(S, 'stroke ' + fl(pts))
    run(S, 'layer loop; use loop')
    for n in ('sil', 'groove', 'loop'): run(S, f'save {HAND}/{key}_{n}.png {n}')
    print(key, 'barrel drawn in pe:', W, Hh, 'girth', round(kr, 3))

def details():
    random.seed(21); S = '/tmp/ix/det'; os.system(f'rm -rf {S} {S}.guide {S}.view.png')
    run(S, 'new 1646 410; layer bolt; use bolt; color #ffffff')
    J = lambda v, a=0.5: v + random.uniform(-a, a)
    for x in (534.5, 557.5, 580.5, 604):                                                                  # the rear plate's two rows of holes
        for y in (221, 240): run(S, f'layer hole; use hole; ellipse {J(x):.1f} {J(y):.1f} 5.6 5.6 fill')
    for x in (1090, 1106):                                                                                   # the cheek plate's bolts
        for y in (182, 214, 247): run(S, f'layer bolt; use bolt; ellipse {J(x):.1f} {J(y):.1f} 5.4 5.4 fill; layer hole; use hole; ellipse {J(x):.1f} {J(y):.1f} 2.2 2.2 fill')
    for (x, y, w) in ((975, 99, 9), (1084, 100, 9), (836, 128, 5), (591, 186, 6), (678, 184, 5), (934, 130, 4)):             # hex bolt heads
        pts = [(x + w * math.cos(math.radians(60 * k + 30)), y + 0.75 * w * math.sin(math.radians(60 * k + 30))) for k in range(6)]
        run(S, 'layer bolt; use bolt; poly ' + fl(pts) + ' fill')
    for (x, y, rx, ry) in ((916, 183, 19, 4), (47, 281, 17, 4), (47, 315, 17, 4), (75, 337, 15, 4), (628, 291, 18, 3), (1372, 371, 11, 4), (435, 371, 11, 4)):    # slots
        run(S, f'layer hole; use hole; ellipse {J(x):.1f} {J(y):.1f} {rx} {ry} fill')
    for (x, y) in ((1014, 223), (1044, 256)): run(S, f'layer bolt; use bolt; brush 2 round; ellipse {x} {y} 9 9; ellipse {x} {y} 3 3 fill')                   # fittings on the diagonal arm
    for (x, y, r1, r2) in ((543, 284, 13, 5), (1097, 284, 13, 5), (949, 267, 8, 4), (435, 341, 8, 4)): run(S, f'layer bolt; use bolt; brush 2 round; ellipse {x} {y} {r1} {r1}; ellipse {x} {y} {r2} {r2} fill')   # hubs and pins
    for k in range(7): x = 489 + k * 5.4; run(S, f'layer seam; use seam; color #ffffff; brush 2 round; line {x:.1f} 252 {x + 3:.1f} 260')                          # the screw's thread
    run(S, f'layer seam; use seam; brush 2 round; ellipse {M.TX} {M.TY} 30 30')                                    # the trunnion's end inside the cap
    for n in ('bolt', 'hole', 'seam'): run(S, f'save {HAND}/dahlgren10_det_{n}.png {n}')
    print('details drawn in pe')

if __name__ == '__main__':
    for a in sys.argv[1:]:
        {'barrel': barrel, 'details': details}[a]()
