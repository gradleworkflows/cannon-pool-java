"""Paints the ship's bell sprites (res/art/BELL_0..3.png) as pixel art: banded light from the left, dithered between bands,
pitted cast metal, a crown loop, a thick lip, no dark outline. Sizes must match BellDraw.size()."""
import numpy as np, math, random
from PIL import Image
S = 3  # sprite pixels per world unit
H = [14, 20, 26, 36]
RAMPS = {  # dark -> light
 'brass': [(92,58,18),(150,102,30),(204,150,48),(240,198,92),(255,236,160)],
 'bronze': [(44,26,14),(88,52,26),(132,82,38),(178,118,56),(226,166,92)],
}
def size(h):
    lipW = h*0.49
    return int(math.ceil((2*lipW+2)*S)), int(math.ceil((h+11)*S))
BAYER = np.array([[0,8,2,10],[12,4,14,6],[3,11,1,9],[15,7,13,5]])/16.0
def make(ty):
    h = H[ty]; W, Ht = size(h); rnd = np.random.RandomState(ty*7+3)
    ramp = RAMPS['brass' if ty <= 1 else 'bronze']; R = np.array(ramp, float)
    img = np.zeros((Ht, W, 4), np.uint8)
    cx = W/2.0; top = 6*S  # y of bell top in px (crown above)
    bh = h*S
    from PIL import ImageFilter
    def soft(sx, sy, r):
        a = Image.fromarray((rnd.rand(Ht, W)*255).astype(np.uint8)).resize((max(2,W//sx), max(2,Ht//sy)), Image.BILINEAR).resize((W, Ht), Image.BICUBIC)
        return np.asarray(a, float)/255
    noise = soft(8, 10, 1)*0.6 + soft(3, 14, 1)*0.4   # blotches and faint vertical casting streaks, no per-pixel grain
    for py in range(Ht):
        for px in range(W):
            y = py - top; t = y/bh
            dx = px + 0.5 - cx
            body = 0 <= t <= 1; hw = 0
            if body:
                hw = bh*(0.09+0.40*max(t,0)**2.3)
            lipT = 0.9; lip = 0.9 <= t <= 1.0 if body else False
            if lip: hw = bh*0.49*(1.0 if t>0.9 else 1)
            if body and abs(dx) <= hw:
                nx = dx/max(hw,1e-6)
                # bulge normal: the lip and the neck are rounder
                lum = 0.50 - 0.42*nx + 0.10*math.cos(nx*1.6) 
                # ridges: bands that catch the light on top and shade below
                for rt, rw in ((0.40, 0.020), (0.47, 0.014), (0.62, 0.020)):
                    d = (t-rt)/rw
                    if -1 < d < 0: lum += 0.16*(1+d)
                    elif 0 <= d < 1: lum -= 0.20*(1-d)
                if lip:
                    u = (t-0.9)/0.1; lum += 0.13 if u < 0.25 else (-0.04 if u < 0.7 else -0.16)
                # a long highlight streak
                if -0.62 < nx < -0.40 and 0.12 < t < 0.8: lum += 0.17
                # sheen near the top, soft shade near the foot of the right side
                lum += 0.10*(1-t) - 0.06*t*(nx > 0)
                lum += (noise[py,px]-0.5)*0.34
                # pits and scratches
                # edge falloff one step (no outline)
                if abs(dx) > hw-1.2: lum -= 0.16
                lum = min(0.999, max(0, lum))
                v = lum*(len(R)-1); i = int(v); f = v-i
                if f > BAYER[py%4, px%4]: i += 1
                c = R[min(i, len(R)-1)].copy()
                if ty >= 2 and t > 0.5 and noise[py,px] < 0.30: c = c*0.6 + np.array([60,120,96])*0.4   # a little verdigris
                img[py,px] = (*c.astype(np.uint8), 255)
    for _ in range(3+ty*2):   # a few dents: a dark pixel with a light one beside it
        dx = rnd.randint(int(cx-h*S*0.2), int(cx+h*S*0.2)); dy = rnd.randint(int(top+bh*0.3), int(top+bh*0.85))
        if img[dy,dx,3] and img[dy,dx+1,3]:
            img[dy,dx,:3] = (img[dy,dx,:3]*0.7).astype(np.uint8); img[dy,dx+1,:3] = np.minimum(255, img[dy,dx+1,:3]*1.15).astype(np.uint8)
    # crown loop on top
    for py in range(Ht):
        for px in range(W):
            y = py-top; r = math.hypot(px+0.5-cx, y+0.5*S*0 + 2.2*S)
            r1, r2 = 1.7*S, 2.5*S
            if 0 <= py < top+2 and r1 < r < r2 and y < 1.0*S:
                nx = (px+0.5-cx)/r2; lum = 0.55-0.45*nx; i = min(4, max(0, int(lum*4+ (0.5 if BAYER[py%4,px%4] < lum*4%1 else 0))))
                img[py,px] = (*[int(x*0.85) for x in R[i]], 255)
    # clapper ball under the lip
    cyc = top + bh + 1.2*S; rc = max(1.6, h*0.075)*S
    for py in range(Ht):
        for px in range(W):
            dx = px+0.5-cx; dy = py+0.5-cyc
            if dx*dx+dy*dy <= rc*rc:
                nx, ny = dx/rc, dy/rc; lum = 0.45 - 0.35*(nx+ny)*0.7 + (noise[py,px]-0.5)*0.2
                i = min(4, max(0, int(lum*4+(0.5 if BAYER[py%4,px%4] < (lum*4)%1 else 0))))
                g = np.array([60,56,52]) + np.array([34,32,30])*i
                img[py,px] = (*np.clip(g,0,255).astype(np.uint8), 255)
    Image.fromarray(img).save(f'res/art/BELL_{ty}.png', optimize=True)
for t in range(4): make(t)
