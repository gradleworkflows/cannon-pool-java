"""The colossus's ambush as a pose track (what the game's AI plays) and a small preview: it waits under the ship with its mouth right below the hull, arches up out of the sea with the jaws wide,
snaps them shut very fast on the ship (nothing is left), hangs a moment, then sinks slowly head first.  Each phase gives the numbers the rig takes (mouth -1..1, steer rad, undulation A) and how far the head is raised."""
import sys, os, math, json, numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, 'tools')
import colossus_rig as R
# (name, seconds, mouth0, mouth1, steer0, steer1, head_rise0, head_rise1 (in body widths, 0 = head level with the hull's keel, negative = deeper), undulation A, ease)
PHASES = [
 ('lurk',  1.2, -0.85, -0.70,  0.10,  0.15, -1.6, -1.4, 0.05, 'smooth'),     # mouth right under the ship, nearly still
 ('arch',  0.9, -0.70,  0.30,  0.15,  0.70, -1.4,  0.9, 0.04, 'in'),         # the body arches up out of the sea, jaws opening as it rises
 ('snap',  0.12, 0.30, -1.00,  0.70,  0.72,  0.9,  1.0, 0.03, 'out'),        # the jaws slam shut: very fast
 ('hang',  0.35, -1.00, -1.00, 0.72,  0.60,  1.0,  0.9, 0.03, 'smooth'),     # nothing left of the ship
 ('sink',  3.0, -1.00, -1.00,  0.60, -0.55,  0.9, -2.2, 0.07, 'smooth'),     # slowly down, head first
]
def ease(k, a):
    k = min(max(k, 0.0), 1.0)
    return k * k * (3 - 2 * k) if a == 'smooth' else k * k if a == 'in' else 1 - (1 - k) ** 3
def pose(t):
    """the pose at time t seconds: mouth, steer, A, head_rise"""
    for n, d, m0, m1, s0, s1, r0, r1, A, e in PHASES:
        if t < d or n == PHASES[-1][0]:
            k = ease(t / d, e); return dict(phase=n, mouth=m0 + (m1 - m0) * k, steer=s0 + (s1 - s0) * k, A=A, rise=r0 + (r1 - r0) * k)
        t -= d
def total(): return sum(p[1] for p in PHASES)
if __name__ == '__main__':
    P = R.scaled(R.parts(), 0.2); fps = 12; n = int(total() * fps); sea_y = 235; W_, H_ = 520, 340; hx = 400
    frames = []; ship_alive = True
    for i in range(n):
        t = i / fps; ps = pose(t); im = R.frame(P, t * 0.8, ps['mouth'], ps['A'], 2.0, ps['steer'], 300); a = np.array(im)[..., 3] > 8; ys, xs = np.where(a); tip = xs.max(); tipy = ys[xs > tip - 6].mean()
        body_w = 0.2 * 330; headY = sea_y - ps['rise'] * body_w * 1.0 - 0 + 0
        canvas = Image.new('RGBA', (W_, H_), (170, 205, 235, 255)); d = ImageDraw.Draw(canvas); d.rectangle([0, sea_y, W_, H_], fill=(40, 100, 150, 255))
        layer = Image.new('RGBA', (W_, H_), (0, 0, 0, 0)); layer.paste(im, (int(hx - tip), int(headY - tipy)), im); canvas.alpha_composite(layer)
        under = Image.new('RGBA', (W_, H_), (0, 0, 0, 0)); ud = ImageDraw.Draw(under); ud.rectangle([0, sea_y, W_, H_], fill=(30, 90, 140, 150)); canvas.alpha_composite(under)
        if t < sum(p[1] for p in PHASES[:3]) - 0.02:      # the ship, until the jaws have closed on it
            sx = hx - 32; d = ImageDraw.Draw(canvas); d.polygon([(sx - 40, sea_y - 18), (sx + 40, sea_y - 18), (sx + 30, sea_y + 6), (sx - 30, sea_y + 6)], fill=(110, 72, 40, 255)); d.line([(sx, sea_y - 18), (sx, sea_y - 78)], fill=(70, 46, 28, 255), width=4); d.polygon([(sx + 3, sea_y - 74), (sx + 3, sea_y - 32), (sx + 32, sea_y - 38)], fill=(235, 228, 205, 255))
        frames.append(canvas.convert('RGB').quantize(colors=28, dither=Image.Dither.NONE))
    frames[0].save('/tmp/sh/ambush.gif', save_all=True, append_images=frames[1:], duration=int(1000 / fps), loop=0, optimize=True); print(os.path.getsize('/tmp/sh/ambush.gif'), n)
