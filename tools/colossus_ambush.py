"""The colossus's ambush as a pose track (what the game's AI plays) and a small preview: it waits under the ship with its mouth right below the hull, arches up out of the sea with the jaws wide,
snaps them shut very fast on the ship (nothing is left), hangs a moment, then sinks slowly head first.  Each phase gives the numbers the rig takes (mouth -1..1, steer rad, undulation A) and how far the head is raised."""
import sys, os, math, json, numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, 'tools')
import colossus_rig as R
# (name, seconds, mouth0, mouth1, steer0, steer1, head_rise0, head_rise1, pitch0, pitch1, undulation A, ease)
# pitch: direction the head points, radians (0 = along the sea, +pi/2 = straight up, negative = down); rise: head height over the hull's keel in body widths (negative = deeper)
# It comes up VERTICALLY from the deep: hangs under the ship nose up, shoots up through it, snaps, stands a moment out of the sea, then leans over and slides back down.
PHASES = [
 ('lurk',  2.0, -0.80, -0.70, 0.05, 0.05, -1.3, -0.9, 1.50, 1.50, 0.04, 'smooth'),
 ('rise',  2.0, -0.70,  1.00, 0.05, 0.08, -0.9,  0.9, 1.50, 1.50, 0.02, 'smooth'),
 ('engulf',0.7,  1.00,  1.00, 0.08, 0.08,  0.9,  1.1, 1.50, 1.50, 0.02, 'smooth'),
 ('snap',  0.15, 1.00, -1.00, 0.08, 0.08,  1.1,  1.1, 1.50, 1.48, 0.01, 'out'),
 ('hang',  0.9, -1.00, -1.00, 0.08, 0.20, 1.1,  1.1, 1.48, 1.30, 0.02, 'smooth'),
 ('sink',  6.0, -1.00, -1.00, 0.20, 0.55,  1.1, -2.8, 1.30, -1.25, 0.04, 'smooth'),
]
def ease(k, a):
    k = min(max(k, 0.0), 1.0)
    return k * k * (3 - 2 * k) if a == 'smooth' else k * k if a == 'in' else 1 - (1 - k) ** 3
def pose(t):
    """the pose at time t seconds: mouth, steer, A, head_rise"""
    for n, d, m0, m1, s0, s1, r0, r1, p0, p1, A, e in PHASES:
        if t < d or n == PHASES[-1][0]:
            k = ease(t / d, e); return dict(phase=n, mouth=m0 + (m1 - m0) * k, steer=s0 + (s1 - s0) * k, A=A, rise=r0 + (r1 - r0) * k, pitch=p0 + (p1 - p0) * k)
        t -= d
def total(): return sum(p[1] for p in PHASES)
if __name__ == '__main__':
    sc = 0.2; P = R.scaled(R.parts(), sc); fps = 10; n = int(total() * fps); sea_y = 150; W_, H_ = 320, 420; hx = 180; body_w = sc * 330; frames = []
    for i in range(n):
        t = i / fps; ps = pose(t); im = R.frame(P, t * 0.8, ps['mouth'], ps['A'], 2.0, ps['steer'], 200); a = np.array(im)[..., 3] > 8; ys, xs = np.where(a); tip = xs.max(); tipy = ys[xs > tip - 4].mean()
        S_ = 2 * max(im.size); big = Image.new('RGBA', (S_, S_), (0, 0, 0, 0)); big.paste(im, (int(S_ / 2 - tip), int(S_ / 2 - tipy))); big = big.rotate(math.degrees(ps['pitch']), resample=Image.BICUBIC, center=(S_ / 2, S_ / 2))
        headY = sea_y - ps['rise'] * body_w; canvas = Image.new('RGBA', (W_, H_), (170, 205, 235, 255)); d = ImageDraw.Draw(canvas); d.rectangle([0, sea_y, W_, H_], fill=(40, 100, 150, 255))
        layer = Image.new('RGBA', (W_, H_), (0, 0, 0, 0)); layer.paste(big, (int(hx - S_ / 2), int(headY - S_ / 2)), big); canvas.alpha_composite(layer)
        under = Image.new('RGBA', (W_, H_), (0, 0, 0, 0)); ImageDraw.Draw(under).rectangle([0, sea_y, W_, H_], fill=(30, 90, 140, 150)); canvas.alpha_composite(under)
        if t < sum(p[1] for p in PHASES[:4]) - 0.02:
            sx = hx; d = ImageDraw.Draw(canvas); d.polygon([(sx - 12, sea_y - 6), (sx + 12, sea_y - 6), (sx + 9, sea_y + 2), (sx - 9, sea_y + 2)], fill=(110, 72, 40, 255)); d.line([(sx, sea_y - 6), (sx, sea_y - 26)], fill=(70, 46, 28, 255), width=2); d.polygon([(sx + 1, sea_y - 24), (sx + 1, sea_y - 10), (sx + 10, sea_y - 12)], fill=(235, 228, 205, 255))
        frames.append(canvas.convert('RGB').quantize(colors=24, dither=Image.Dither.NONE))
    frames[0].save('/tmp/sh/ambush2.gif', save_all=True, append_images=frames[1:], duration=int(1000 / fps), loop=0, optimize=True); print(os.path.getsize('/tmp/sh/ambush2.gif'), n)
