"""Paints the ship's bell sprites (res/art/BELL_0..3.png): a polished ship's bell in the manner of a brass wall bell: a square yoke
block and collar on top, a rounded shoulder, a gently flaring body, two raised beads and a thick foot rim around a dark mouth.
Banded mirror-polish light from the left (sharp highlight, dark reflection, bright rim light), no outline. Sizes match BellDraw.size()."""
import numpy as np, math
from PIL import Image
S = 3  # sprite pixels per world unit
H = [14, 20, 26, 36]
BRASS = [(58,32,6),(120,72,10),(190,128,22),(232,176,40),(250,214,84),(255,240,150),(255,252,222)]
BRONZE = [(36,20,10),(84,46,20),(138,84,34),(184,120,50),(220,160,84),(240,196,128),(255,232,180)]
def size(h):
    lipW = h*0.49
    return int(math.ceil((2*lipW+2)*S)), int(math.ceil((h+11)*S))
BAYER = np.array([[0,8,2,10],[12,4,14,6],[3,11,1,9],[15,7,13,5]])/16.0
# brightness across the body, left edge (-1) to right edge (1): a polished cylinder reflecting a bright window and a dark room
XS = [-1.0, -0.86, -0.66, -0.50, -0.42, -0.30, -0.08, 0.14, 0.40, 0.62, 0.80, 0.93, 1.0]
BR = [0.30,  0.56,  0.80,  0.88,  1.00,  0.84,  0.64,  0.48, 0.30, 0.42, 0.62, 0.46, 0.22]
def prof(h, t):
    if t < 0.18: return h*(0.10 + 0.25*math.sin(t/0.18*math.pi/2))
    if t < 0.80: return h*(0.35 + 0.04*(t-0.18)/0.62)
    if t < 0.96: return h*(0.39 + 0.10*((t-0.80)/0.16)**1.6)
    return h*0.49
def make(ty):
    h = H[ty]; W, Ht = size(h); ramp = np.array(BRASS if ty <= 1 else BRONZE, float); top = 6*S; bh = h*S; cx = W/2.0
    img = np.zeros((Ht, W, 4), np.uint8); ell = 0.045*bh
    def put(px, py, lum, k=1.0):
        v = min(0.999, max(0, lum))*(len(ramp)-1); i = int(v)
        if v-i > BAYER[py%4, px%4]*0.6+0.2: i += 1     # a light touch of dither, mostly hard bands
        img[py, px] = (*(ramp[min(i, len(ramp)-1)]*k).clip(0, 255).astype(np.uint8), 255)
    for py in range(Ht):
        for px in range(W):
            dx = px+0.5-cx; y = py+0.5-top; t = y/bh
            # --- the yoke block and the collar above the shoulder
            if -5.3*S <= y < -1.1*S and abs(dx) <= 2.0*S:
                nx = dx/(2.0*S); put(px, py, 0.80-0.55*(nx+1)/2 + (0.2 if nx < -0.6 else 0) - 0.12*((y+5.3*S)/(4.2*S)))
                if abs(dx) < 0.45*S and abs(y+3.2*S) < 0.45*S: put(px, py, 0.08)   # the pin hole
                continue
            if -1.1*S <= y < 0.5*S and abs(dx) <= 1.35*S:
                nx = dx/(1.35*S); put(px, py, 0.55-0.4*nx + (0.35 if abs(y+0.2*S) < 0.18*S else 0)); continue
            if t < 0: continue
            hw = prof(h*S, min(t, 1.0))
            sq = math.sqrt(max(0.0, 1-(dx/(hw+1e-6))**2)) if abs(dx) <= hw else 0
            lowEdge = bh*0.965 + ell*sq              # the foot's lower edge curves a little, as the rim is seen from slightly below
            if abs(dx) > hw or y > lowEdge: continue
            nx = dx/hw
            if t >= 0.965 or y > bh*0.965 - ell*sq*0.0:      # the dark mouth, seen under the foot rim
                u = (y-bh*0.965)/max(1e-6, lowEdge-bh*0.965)
                put(px, py, 0.14+0.20*u+0.10*(1-abs(nx)), 1.0); continue
            lum = float(np.interp(nx, XS, BR))
            lum += 0.10*(1-t) if t < 0.5 else 0
            if t < 0.18: lum += 0.16*math.cos(t/0.18*math.pi/2)*(nx < 0.1)   # the shoulder catches the window
            # raised beads: a bright upper edge and a dark underside; the foot rim
            for bt, bw in ((0.845, 0.020), (0.905, 0.020)):
                d = (t-bt)/bw
                if 0 <= d < 0.6: lum += 0.22
                elif 0.6 <= d < 1.6: lum -= 0.30
            if t > 0.935: lum += 0.14 if t < 0.95 else -0.10      # the foot: a lit lip over a shadow line
            if abs(nx) > 0.94: lum -= 0.10
            put(px, py, lum)
    # the clapper ball hanging in the mouth
    cyc = top + bh*0.965 + ell*1.5; rc = max(1.4, h*0.06)*S
    for py in range(Ht):
        for px in range(W):
            dx = px+0.5-cx; dy = py+0.5-cyc
            if dx*dx+dy*dy <= rc*rc:
                nx, ny = dx/rc, dy/rc; lum = 0.62-0.42*(nx*0.8+ny*0.6)
                i = min(4, max(0, int(lum*4+(0.5 if BAYER[py%4,px%4] < (lum*4)%1 else 0))))
                img[py, px] = (*(ramp[min(i+1, 5)]*0.7).clip(0,255).astype(np.uint8), 255)
    Image.fromarray(img).save(f'res/art/BELL_{ty}.png', optimize=True)
for t in range(4): make(t)
