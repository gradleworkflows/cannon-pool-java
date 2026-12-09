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
 ('lurk',  1.2, -0.80, -0.70, 0.05, 0.05, -1.2, -1.0, 1.50, 1.50, 0.05, 'smooth'),    # deep, body hanging straight down, mouth right under the ship
 ('rise',  0.7, -0.70,  0.30, 0.05, 0.10, -1.0,  3.0, 1.50, 1.50, 0.03, 'in'),        # shoots straight up, jaws opening around the ship
 ('snap',  0.12, 0.30, -1.00, 0.10, 0.10,  3.0,  3.2, 1.50, 1.48, 0.02, 'out'),       # the jaws slam shut: very fast, nothing left
 ('hang',  0.45, -1.00, -1.00, 0.10, 0.25, 3.2,  3.2, 1.48, 1.30, 0.02, 'smooth'),    # a moment standing out of the sea, starting to lean
 ('sink',  3.2, -1.00, -1.00, 0.25, 0.55,  3.2, -2.6, 1.30, -1.25, 0.06, 'smooth'),   # leans over, arches, then slowly heads back down into the deep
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
    sc = 0.12; P = R.scaled(R.parts(), sc); fps = 12; n = int(total() * fps); sea_y = 175; W_, H_ = 360, 440; hx = 180; body_w = sc * 330; frames = []
    for i in range(n):
        t = i / fps; ps = pose(t); im = R.frame(P, t * 0.8, ps['mouth'], ps['A'], 2.0, ps['steer'], 120); a = np.array(im)[..., 3] > 8; ys, xs = np.where(a); tip = xs.max(); tipy = ys[xs > tip - 4].mean()
        S_ = 2 * max(im.size); big = Image.new('RGBA', (S_, S_), (0, 0, 0, 0)); big.paste(im, (int(S_ / 2 - tip), int(S_ / 2 - tipy))); big = big.rotate(math.degrees(ps['pitch']), resample=Image.BICUBIC, center=(S_ / 2, S_ / 2))
        headY = sea_y - ps['rise'] * body_w; canvas = Image.new('RGBA', (W_, H_), (170, 205, 235, 255)); d = ImageDraw.Draw(canvas); d.rectangle([0, sea_y, W_, H_], fill=(40, 100, 150, 255))
        layer = Image.new('RGBA', (W_, H_), (0, 0, 0, 0)); layer.paste(big, (int(hx - S_ / 2), int(headY - S_ / 2)), big); canvas.alpha_composite(layer)
        under = Image.new('RGBA', (W_, H_), (0, 0, 0, 0)); ImageDraw.Draw(under).rectangle([0, sea_y, W_, H_], fill=(30, 90, 140, 150)); canvas.alpha_composite(under)
        if t < sum(p[1] for p in PHASES[:3]) - 0.02:
            sx = hx; d = ImageDraw.Draw(canvas); d.polygon([(sx - 26, sea_y - 12), (sx + 26, sea_y - 12), (sx + 19, sea_y + 4), (sx - 19, sea_y + 4)], fill=(110, 72, 40, 255)); d.line([(sx, sea_y - 12), (sx, sea_y - 52)], fill=(70, 46, 28, 255), width=3); d.polygon([(sx + 2, sea_y - 49), (sx + 2, sea_y - 22), (sx + 21, sea_y - 26)], fill=(235, 228, 205, 255))
        frames.append(canvas.convert('RGB').quantize(colors=24, dither=Image.Dither.NONE))
    frames[0].save('/tmp/sh/ambush2.gif', save_all=True, append_images=frames[1:], duration=int(1000 / fps), loop=0, optimize=True); print(os.path.getsize('/tmp/sh/ambush2.gif'), n)
