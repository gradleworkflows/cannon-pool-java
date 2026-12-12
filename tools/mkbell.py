"""Paints the ship's bell sprites (res/art/BELL_0..3.png): a polished ship's bell in the manner of a brass wall bell: a square yoke
block and collar on top, a rounded shoulder, a gently flaring body, two raised beads and a thick foot rim around a dark mouth.
Banded mirror-polish light from the left (sharp highlight, dark reflection, bright rim light), no outline. Sizes match BellDraw.size()."""
import numpy as np, math
from PIL import Image
S = 3  # sprite pixels per world unit
H = [14, 20, 26, 36, 22, 28]
BRASS = [(58,32,6),(120,72,10),(190,128,22),(232,176,40),(250,214,84),(255,240,150),(255,252,222)]
BRONZE = [(36,20,10),(84,46,20),(138,84,34),(184,120,50),(220,160,84),(240,196,128),(255,232,180)]
def size(h):
    lipW = h*0.49
    return int(math.ceil((2*lipW+2)*S)), int(math.ceil((h+11)*S))
# burnt metal, darkest first: soot black, then a warm scorched brown; the heat tints (straw, purple, blue) are laid on top
CHAR = [(10,9,9),(22,19,18),(38,32,29),(62,50,42),(96,76,60),(138,112,88),(186,160,132)]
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
    h = H[ty]; W, Ht = size(h); voo = ty >= 4; ramp = np.array(CHAR if voo else (BRASS if ty <= 1 else BRONZE), float); rr = np.random.RandomState(40+ty); top = 6*S; bh = h*S; cx = W/2.0
    img = np.zeros((Ht, W, 4), np.uint8); ell = 0.045*bh
    def soft(sx, sy):
        a = Image.fromarray((rr.rand(Ht, W)*255).astype(np.uint8)).resize((max(2,W//sx), max(2,Ht//sy)), Image.BILINEAR).resize((W, Ht), Image.BICUBIC)
        return np.asarray(a, float)/255
    soot = soft(5, 24)*0.6 + soft(14, 12)*0.4          # vertical soot streaks and blotches
    cur = {'t': 0.0, 'body': False}
    def put(px, py, lum, k=1.0):
        if voo and cur['body']:
            lum = lum*0.80 - 0.10 - 0.30*max(0, soot[py,px]-0.45)/0.55          # the burn takes the shine off and darkens it
        v = min(0.999, max(0, lum))*(len(ramp)-1); i = int(v)
        if v-i > BAYER[py%4, px%4]*0.6+0.2: i += 1     # a light touch of dither, mostly hard bands
        c = ramp[min(i, len(ramp)-1)]*k
        if voo and cur['body']:
            tt = cur['t']                                                         # heat tint: straw, then purple, then blue towards the foot, in patches
            hm = min(1.0, max(0.0, soot[py,px]-0.42)*3.2*(0.5+tt))
            tint = np.array([120,96,40]) if tt < 0.45 else (np.array([96,52,110]) if tt < 0.75 else np.array([44,70,120]))
            c = c*(1-0.6*hm) + tint*0.6*hm
        img[py, px] = (*c.clip(0, 255).astype(np.uint8), 255)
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
            cur['body'] = False
            if t < 0: continue
            hw = prof(h*S, min(t, 1.0))
            sq = math.sqrt(max(0.0, 1-(dx/(hw+1e-6))**2)) if abs(dx) <= hw else 0
            lowEdge = bh*0.965 + ell*sq              # the foot's lower edge curves a little, as the rim is seen from slightly below
            if abs(dx) > hw or y > lowEdge: continue
            nx = dx/hw; cur['t'] = t; cur['body'] = True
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
    if voo:
        def px_(x, y, c):
            if 0 <= x < W and 0 <= y < Ht and img[y, x, 3]: img[y, x] = (*c, 255)
        # cracks: a few thin dark lines that fork, a glow of ember in the deepest one
        for k in range(2 + (ty-4)*2):
            x = cx + rr.uniform(-0.3, 0.3)*h*S; y = top + bh*rr.uniform(0.55, 0.8); 
            for step in range(int(bh*rr.uniform(0.10, 0.2))):
                px_(int(x), int(y), (4,3,3)); 
                if k == 0 and step % 3 == 0: px_(int(x)+1, int(y), (150,52,14))
                x += rr.uniform(-0.8, 0.8); y += 0.9
        # the cord wound round the waist, with a knot and two hanging ends
        cb = top + bh*0.52; hw0 = prof(h*S, 0.52)
        cord = (176,150,104) if ty == 4 else (150,28,24)        # hemp, or red thread
        for yy in range(int(cb), int(cb)+max(3, int(bh*0.045))):
            for xx in range(int(cx-hw0), int(cx+hw0)+1):
                wrap = (xx+yy) % 3
                px_(xx, yy, tuple(int(c*(0.55+0.25*wrap)) for c in cord))
        kx = int(cx+hw0*0.25); ky = int(cb)
        for dy in range(-1, 3):
            for dx2 in range(-1, 2): px_(kx+dx2, ky+dy, tuple(int(c*0.9) for c in cord))
        for dy in range(3, int(bh*0.16)): px_(kx-1, ky+dy, tuple(int(c*0.7) for c in cord)); px_(kx+2, ky+dy+1, tuple(int(c*0.62) for c in cord))
        bone = (222,214,190)
        for (bx_, by_) in ((kx-1, ky+int(bh*0.16)), (kx+2, ky+int(bh*0.16)+1)):      # bone beads on the ends
            for ddx, ddy in ((0,0),(1,0),(0,1),(1,1)): px_(bx_+ddx-(ddx and 0), by_+ddy, bone if ddx+ddy < 2 else (160,152,130))
        if ty == 5:                                                                   # painted ash marks round the shoulder: dots and short strokes
            for k in range(7):
                ang = -0.9+0.3*k; xx = int(cx+math.sin(ang)*h*S*0.31); yy = int(top+bh*0.30+ (0 if k % 2 == 0 else 2))
                px_(xx, yy, (218,212,196)); px_(xx, yy+1, (218,212,196))
                if k % 2: px_(xx, yy+2, (196,190,174)); px_(xx, yy+3, (170,164,150))
            for k in range(5):                                                         # white ring of chalk near the foot
                px_(int(cx-prof(h*S,0.8)*0.5+k*4), int(top+bh*0.78), (206,200,184))
    # the clapper ball hanging in the mouth
    cyc = top + bh*0.965 + ell*1.5; rc = max(1.4, h*0.06)*S
    for py in range(Ht):
        for px in range(W):
            dx = px+0.5-cx; dy = py+0.5-cyc
            if dx*dx+dy*dy <= rc*rc:
                nx, ny = dx/rc, dy/rc; lum = 0.62-0.42*(nx*0.8+ny*0.6)
                i = min(4, max(0, int(lum*4+(0.5 if BAYER[py%4,px%4] < (lum*4)%1 else 0))))
                img[py, px] = (*(ramp[min(i+1, 5)]*(0.55 if voo else 0.7)).clip(0,255).astype(np.uint8), 255)
    Image.fromarray(img).save(f'res/art/BELL_{ty}.png', optimize=True)
for t in range(6): make(t)
