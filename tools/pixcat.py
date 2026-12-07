#!/usr/bin/env python3
"""Pixel-art cat generator: hand-pixelled head and body, legs and tail rasterised per frame with pixel-art shading rules (light from the upper left, no dark outline),
a lateral-sequence walk (hind left, fore left, hind right, fore right), body/head bob, tail sway, blinking. Several coat skins from one set of shapes.
Usage: tools/pixcat.py outdir   -> cat_<skin>.png (frame strips) and a preview gif. Cells are 32x24, the cat faces right."""
import sys, math, os
from PIL import Image

W, H, GROUND = 32, 24, 21
SKINS = {  # b base, B shade, h highlight, w underside/muzzle light, W underside shade, s stripe, e eye, i inner ear, n nose
 'orange': dict(b='d98a3c', B='a9602a', h='f0aa5c', w='f6e2bc', W='d3b98f', s='a24b1f', e='f2e66a', i='e9a08e', n='d77a7a', pat='tabby'),
 'grey':   dict(b='8d96a3', B='646c79', h='b4bcc7', w='e4e7ea', W='b9bec6', s='555c68', e='9ad06a', i='e0a8ae', n='d98c94', pat='tabby'),
 'black':  dict(b='2f2f3a', B='1e1e27', h='4d4d5c', w='3a3a47', W='262630', s='2f2f3a', e='e6c94a', i='6b4a55', n='8a5a62', pat='none'),
 'tuxedo': dict(b='2f2f3a', B='1e1e27', h='4d4d5c', w='f1f1ee', W='cfcfcc', s='2f2f3a', e='9ad06a', i='e0a8ae', n='e0a0a8', pat='tux'),
 'calico': dict(b='f1ece2', B='cdc7ba', h='ffffff', w='f1ece2', W='cdc7ba', s='d98a3c', e='6fb2d8', i='e0a8ae', n='e0a0a8', pat='calico'),
 'siamese':dict(b='efe0c8', B='cdb998', h='fff4e2', w='f4e8d4', W='d6c4a6', s='5a4638', e='6fb2e0', i='b88f8a', n='6a4a46', pat='point'),
}
def rgb(h): return tuple(int(h[i:i+2], 16) for i in (0, 2, 4)) + (255,)

HEAD = [  # 11 x 9, facing right. letters as in SKINS
 "..bb...bb..",
 ".bibb.bibb.",
 ".bbbbbbbbb.",
 "bbhhbbbbbbb",
 "bbhbbbebbbb",
 "bbbbbbbbbww",
 ".bbbbbwwwnw",
 ".BBbbwwwwww",
 "..BBBwwwWW.",
]
HEAD_BLINK = [r.replace('e', 'B') for r in HEAD]
TORSO = [  # 16 x 7: rump on the left, chest on the right
 "..bbbbbbbbbbbb..",
 ".bbhhhhhhhhhbbb.",
 "bbbbbbbbbbbbbbbb",
 "bbbbbbbbbbbbbbbw",
 "BbbbbbbbbbbbbwwW",
 ".BBBBBBBBBwwwWW.",
 "..WWWWWWWWWWWW..",
]

def parse(rows): return {(x, y): c for y, r in enumerate(rows) for x, c in enumerate(r) if c != '.'}

def coat(skin, letter, x, y, part):
    """the colour of a letter at a cell position: tabby stripes, tuxedo whites, calico patches, siamese points"""
    S = SKINS[skin]; pat = S['pat']; c = letter
    if pat == 'tabby' and letter in 'bh' and part in ('torso', 'head', 'tail', 'leg'):
        if part == 'torso' and x % 4 == 1 and y in (0, 1, 2, 3): c = 's'
        if part == 'head' and (x, y) in ((3, 2), (4, 2), (5, 2), (7, 2), (3, 3), (6, 3)): c = 's'
        if part == 'tail' and x % 3 == 0: c = 's'
    if pat == 'tux':
        if part == 'leg' and y > 2: c = 'w'
        if part == 'head' and letter in 'bh' and y >= 5 and x >= 5: c = 'w'
        if part == 'torso' and x >= 12 and y >= 2 and letter in 'bh': c = 'w'
    if pat == 'calico' and part in ('torso', 'head', 'tail', 'leg') and letter in 'bh':
        blob = math.sin(x * 0.9 + (3 if part == 'torso' else 0)) + math.sin(y * 1.3 + x * 0.4)
        if part == 'torso' and 4 < x < 9 and y < 4: c = 's'
        elif part == 'torso' and 10 <= x < 14 and y < 3: c = 'B2'
        if part == 'head' and (x < 4 or (x == 4 and y < 3)): c = 's'
        if part == 'head' and 6 <= x <= 8 and y <= 2: c = 'B2'
        if part == 'tail': c = 's' if x % 4 < 2 else 'B2'
    if pat == 'point':
        if part == 'tail' and y < 7: c = 's'
        if part == 'head' and (y <= 1 or x <= 1 or (x >= 8 and y >= 5)) and letter in 'bhB': c = 's'
        if part == 'leg' and letter in 'bhB' and y >= 12: c = 's'
    return c

def color(skin, c, far=False):
    S = SKINS[skin]
    if c == 'B2': col = rgb('3a3a46')
    else: col = rgb(S[c])
    if far: col = tuple(int(v * 0.72) for v in col[:3]) + (255,)
    return col

class Cell:
    def __init__(s, skin): s.im = Image.new('RGBA', (W, H), (0, 0, 0, 0)); s.skin = skin
    def put(s, x, y, col):
        if 0 <= x < W and 0 <= y < H: s.im.putpixel((int(x), int(y)), col)
    def sprite(s, rows_or_map, ox, oy, part, far=False, flip=False):
        m = rows_or_map if isinstance(rows_or_map, dict) else parse(rows_or_map)
        for (x, y), l in m.items():
            c = coat(s.skin, l, x, y, part); s.put(ox + x, oy + y, color(s.skin, c, far))
    def limb(s, pts, widths, part, far=False, paw=None):
        """rasterise a chain of segments with pixel-art shading: highlight toward the upper left, shade toward the lower right"""
        px = {}
        for k in range(len(pts) - 1):
            (x0, y0), (x1, y1) = pts[k], pts[k + 1]; w0, w1 = widths[k], widths[min(k + 1, len(widths) - 1)]
            n = int(max(abs(x1 - x0), abs(y1 - y0)) * 3) + 1
            for t in range(n + 1):
                u = t / n; cx, cy = x0 + (x1 - x0) * u, y0 + (y1 - y0) * u; r = (w0 + (w1 - w0) * u) / 2
                for yy in range(int(cy - r - 1), int(cy + r + 2)):
                    for xx in range(int(cx - r - 1), int(cx + r + 2)):
                        dx, dy = xx + 0.5 - cx, yy + 0.5 - cy; d = math.hypot(dx, dy)
                        if d <= r + 0.02:
                            sh = (dx * -0.6 + dy * -0.8) / max(d, 1e-6) if d > 1e-6 else 0
                            px[(xx, yy)] = 'h' if (sh > 0.55 and d > r * 0.45) else ('B' if (sh < -0.45 and d > r * 0.45) else 'b')
        for (x, y), l in px.items():
            c = coat(s.skin, l, x, y, part); s.put(x, y, color(s.skin, c, far))

def ik(hx, hy, fx, fy, a, b, bend):
    dx, dy = fx - hx, fy - hy; d = math.hypot(dx, dy); mx = a + b - 0.01
    if d > mx: dx *= mx / d; dy *= mx / d; d = mx
    c = max(-1, min(1, (a * a + d * d - b * b) / (2 * a * d))); ang = math.acos(c); base = math.atan2(dy, dx) + bend * ang
    return (hx + math.cos(base) * a, hy + math.sin(base) * a), (hx + dx, hy + dy)

def foot(cyc, hx, stride, lift, duty=0.62):
    """foot x offset and lift (px) for a gait phase 0..1: stance slides back under the body, swing carries it forward"""
    cyc %= 1.0
    if cyc < duty: u = cyc / duty; return hx + stride * (0.5 - u), 0.0
    u = (cyc - duty) / (1 - duty); e = 0.5 - 0.5 * math.cos(math.pi * u); return hx + stride * (-0.5 + e), math.sin(math.pi * u) * lift

def draw_cat(skin, t, mode='walk', blink=False, headtilt=0):
    """one frame; t in 0..1 is the phase of the gait (or of the idle loop)"""
    c = Cell(skin); walking = mode == 'walk'
    bob = (1 if math.sin(4 * math.pi * t + 0.4) > 0.35 else 0) if walking else 0     # the body dips on each footfall pair: twice a cycle
    hipx, shx = 10.0, 20.0; hy = sy = 13.0 + bob * 0.5
    stride, lift = (4.2, 2.2) if walking else (0, 0)
    # tail behind everything: root at the rump, a lazy question mark that sways later than the body (follow-through)
    sway = math.sin(2 * math.pi * (t - 0.18) * (1 if walking else 1)) * (1.0 if walking else 1.6)
    root = (8.0, 10.5 + bob * 0.5); tail = [root, (5.5, 9.0 + sway * 0.3), (4.2 + sway * 0.4, 6.2), (4.6 + sway * 0.7, 3.6)]
    c.limb(tail, [2.0, 2.0, 1.8, 1.6], 'tail')
    # far-side legs (the right side of the cat: out of phase), darker
    legs = []
    for side in ('far', 'near'):
        off = 0.5 if side == 'far' else 0.0
        fh = foot(t + off + 0.0, hipx, stride, lift); ff = foot(t + off + 0.75 - 0.5 * 0, shx, stride, lift)   # hind then fore, a quarter cycle apart
        fh = foot(t + off, hipx, stride, lift); ff = foot(t + off + 0.25, shx, stride, lift)
        legs.append((side, fh, ff))
    def draw_legs(side, fh, ff, far):
        # hind: hip -> knee (forward) -> hock (back) -> paw
        toe = (fh[0], GROUND - fh[1]); ankle = (toe[0] - 0.9, toe[1] - 2.0)
        knee, ank = ik(hipx, hy + 1.2, ankle[0], ankle[1], 3.6, 3.4, -1)
        c.limb([(hipx, hy + 0.5), knee, ank, (toe[0] + 0.3, toe[1] - 0.2)], [3.4, 2.2, 1.8, 2.0], 'leg', far)
        # fore: shoulder -> elbow (back) -> wrist -> paw
        toe = (ff[0], GROUND - ff[1]); wrist = (toe[0], toe[1] - 1.4)
        elbow, wr = ik(shx, sy + 1.2, wrist[0], wrist[1], 3.8, 3.6, 1)
        c.limb([(shx, sy + 0.5), elbow, wr, (toe[0] + 0.5, toe[1] - 0.2)], [3.2, 2.0, 1.8, 2.0], 'leg', far)
    draw_legs(*legs[0], True)
    c.sprite(TORSO, 7, 9 + bob, 'torso')
    draw_legs(*legs[1], False)
    hb = 5 + bob + (1 if (walking and math.sin(4 * math.pi * t - 0.6) > 0.4) else 0)       # the head follows the body a little late: a second, smaller bob
    c.sprite(HEAD_BLINK if blink else HEAD, 20, hb - 1 + headtilt, 'head')
    return c.im

def strip(frames):
    im = Image.new('RGBA', (W * len(frames), H), (0, 0, 0, 0))
    for i, f in enumerate(frames): im.paste(f, (i * W, 0))
    return im

def main(out):
    os.makedirs(out, exist_ok=True); N = 8
    prev = []
    for skin in SKINS:
        walk = [draw_cat(skin, k / N) for k in range(N)]
        idle = [draw_cat(skin, k / 6, 'idle', blink=(k == 4), headtilt=(1 if k in (2, 3) else 0)) for k in range(6)]
        strip(walk + idle).save(f'{out}/cat_{skin}.png'); prev.append((skin, walk, idle))
    # preview: 8x, all skins, walk frames laid out + a gif of the walk
    S = 5; sheet = Image.new('RGBA', (W * 8 * 4, H * len(prev) * 4), (150, 190, 215, 255))
    for r, (skin, walk, idle) in enumerate(prev):
        for k in range(8): sheet.alpha_composite(walk[k].resize((W * 4, H * 4), Image.NEAREST), (k * W * 4, r * H * 4))
    sheet.convert('RGB').save(f'{out}/preview_walk.png')
    frames = []
    for k in range(N):
        g = Image.new('RGBA', (W * S * 3, H * S * 2), (150, 190, 215, 255))
        for i, (skin, walk, idle) in enumerate(prev): g.alpha_composite(walk[k].resize((W * S, H * S), Image.NEAREST), ((i % 3) * W * S, (i // 3) * H * S))
        frames.append(g.convert('P', palette=Image.ADAPTIVE))
    frames[0].save(f'{out}/walk.gif', save_all=True, append_images=frames[1:], duration=110, loop=0, disposal=2)
if __name__ == '__main__': main(sys.argv[1] if len(sys.argv) > 1 else 'out_cat')
