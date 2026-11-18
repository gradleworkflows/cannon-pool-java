# draws res/art/CANNON_ART_mallet_c.png: the timber bed of Mallet's mortar after the 1857 engraving (run from res/art: python3 ../../tools/mallet_bed.py; needs WOODS_10.jpg, METAL_iron.png, CANNON_ART_mallet.png)
# parts: the body (heavy timber, ring bolts), the ramp plank on its front, the iron cylinder bearing with its end cap and clamps, the rear beam box that runs through and sticks out, the beech quoins and the elevating screw
from PIL import Image, ImageDraw
import numpy as np, scipy.ndimage as ndi
W,H=220,185; SS=4; w,h=W*SS,H*SS
wood=np.array(Image.open('WOODS_10.jpg').convert('RGB')).astype(float); iron=np.array(Image.open('METAL_iron.png').convert('RGB')).astype(float)
rng=np.random.default_rng(3); img=np.zeros((h,w,3)); alpha=np.zeros((h,w)); yy,xx=np.mgrid[0:h,0:w]
def pm(pts):
    im=Image.new('L',(w,h),0); ImageDraw.Draw(im).polygon([(x*SS,y*SS) for x,y in pts],fill=255); return np.array(im)>127
def paint(m,c): img[m]=c[m]; alpha[m]=1
def oak(shift,k,rot=False,sx=0.5):
    yi=(yy*sx+shift*7).astype(int)%256; xi=(xx*sx+shift*13).astype(int)%256; return (wood[xi,yi] if rot else wood[yi,xi])*k
g=iron[(yy*0.7).astype(int)%256,(xx*0.7).astype(int)%256].mean(2); g=(g-g.mean())/g.std()
def ironc(base): return np.dstack([base+g*5,base-3+g*5,base-4+g*5]).reshape(h,w,3)
def disc(cx,cy,r,c,m=None):
    d=((xx-cx*SS)**2+(yy-cy*SS)**2)<=(r*SS)**2; d=d if m is None else d&m; img[d]=c; alpha[d]=1
def seg(a,b,r,c,m=None):
    for t in np.linspace(0,1,int(np.hypot(b[0]-a[0],b[1]-a[1])*6)+2): disc(a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t,r,c,m)
def ring(cx,cy,R,r,c):                      # an iron ring bolt hanging from an eye plate
    d2=(xx-cx*SS)**2+(yy-cy*SS)**2; m=(d2<=(R*SS)**2)&(d2>=((R-r)*SS)**2); img[m]=c; alpha[m]=1
# 1. the body: long timbers in layers, butt joints, bolts
body=pm([(5,185),(5,163),(84,134),(96,127),(190,127),(190,185)])
top,bot=120,185; LH=11.5
for L in range(int((bot-top)/LH)+1):
    ya,yb=bot-(L+1)*LH,bot-L*LH; m=pm([(0,ya),(220,ya),(220,yb),(0,yb)])&body
    if not m.any(): continue
    paint(m,oak(L,0.56)); 
    for jx in ((46+L*37)%150+20,(120+L*29)%150+20):
        img[pm([(jx,ya),(jx+0.8,ya),(jx+0.8,yb),(jx,yb)])&m]*=0.35
    img[pm([(0,yb-0.9),(220,yb-0.9),(220,yb),(0,yb)])&body]*=0.32
inner=ndi.binary_erosion(body,iterations=int(1.2*SS)); img[body&~inner]*=0.45
for (cx,cy) in ((36,172),(130,162)):        # ring bolts like the engraving
    disc(cx,cy-5,1.6,(24,23,23),body); ring(cx,cy,4.8,1.5,(34,32,32))
for (bx,by) in ((20,176),(60,181),(110,150),(165,176),(180,140)):
    disc(bx,by,1.5,(28,27,27),body); disc(bx-0.5,by-0.5,0.6,(150,146,138),body)
# 2. the ramp plank on the front: one thick plank, long grain along the slope, its thick end edge lit
ramp=pm([(5,158),(84,129),(96,125),(96,134),(84,134),(5,163)]); paint(ramp,oak(9,0.80,False,0.35))
for off in (1.6,3.2):
    for t in np.linspace(0,1,260):
        x=5+(84-5)*t; y=158+(129-158)*t+off; mm=((xx-x*SS)**2+(yy-y*SS)**2)<=(0.35*SS)**2; img[mm&ramp]*=0.55
edge=pm([(5,158),(8,157),(8,163),(5,163)]); img[edge]=(190,150,100)
tl=ramp&~ndi.binary_erosion(ramp,iterations=int(0.8*SS)); img[tl]*=0.6
for t in np.linspace(0,1,260):
    x=5+(84-5)*t; y=158+(129-158)*t; mm=((xx-x*SS)**2+(yy-(y-0.3)*SS)**2)<=(0.5*SS)**2; img[mm&ramp]=(196,158,108)
# 3. the iron cylinder bearing across the top with its end cap, and two clamps
cyl=pm([(94,127),(166,127),(166,120),(94,120)]); paint(cyl,ironc(66))
img[pm([(94,120),(166,120),(166,121.6),(94,121.6)])]=(122,118,112); img[pm([(94,125.4),(166,125.4),(166,127),(94,127)])]*=0.5
for cx in (112,150):
    cl=pm([(cx-5,127),(cx+5,127),(cx+5,117),(cx-5,117)]); paint(cl,ironc(48)); disc(cx,119.5,1.2,(20,20,20)); disc(cx-0.4,119.1,0.5,(140,136,128))
disc(98,131,6.2,(30,29,29)); disc(98,131,5.0,ironc(70)[int(131*SS),int(98*SS)],None); disc(98,131,2.0,(26,25,25)); disc(97.3,130.3,0.8,(150,146,138))
# 4. the rear beam box: a square timber running through the bed and sticking out behind, an iron ring on its side
box=pm([(166,102),(217,102),(217,141),(166,141)]); paint(box,oak(3,0.66,False,0.45))
for yb_ in (115,128): img[pm([(166,yb_),(217,yb_),(217,yb_+0.8),(166,yb_+0.8)])&box]*=0.4
img[pm([(166,102),(217,102),(217,103.6),(166,103.6)])]=(176,138,92)
bi=ndi.binary_erosion(box,iterations=int(1.2*SS)); img[box&~bi]*=0.45
for sx in (172,210):
    s_=box&(abs(xx-sx*SS)<=1.8*SS); img[s_]=(48,46,46); disc(sx,108,1.4,(26,25,25),box); disc(sx,135,1.4,(26,25,25),box)
disc(196,118,1.5,(24,23,23)); ring(196,123,4.6,1.5,(34,32,32))
# 5. the beech quoins on the bearing and the iron elevating screw on the box
def beech(m):
    n=ndi.gaussian_filter(rng.normal(size=(h,w)),(0.5,14)); n=(n-n.mean())/n.std(); paint(m,np.dstack([158+n*10,116+n*9,74+n*7]))
q1=pm([(122,120),(146,120),(146,113.5),(122,117.5)]); beech(q1); q2=pm([(124,117),(146,113.2),(146,108),(124,112.5)]); beech(q2)
for q in (q1,q2):
    e=q&~ndi.binary_erosion(q,iterations=int(0.9*SS)); img[e]*=0.5
blk=pm([(180,102),(200,102),(198,94),(182,94)]); paint(blk,ironc(50))
seg((190,94),(190,74),2.4,(46,44,44)); 
for k in range(9): seg((187.8,92-k*1.9),(192.2,93-k*1.9),0.55,(14,13,13))
seg((183,73),(198,70),1.6,(40,38,38)); seg((183,73),(181.5,71),1.8,(60,57,56))
res=Image.fromarray(np.dstack([np.clip(img,0,255),alpha*255]).astype(np.uint8),'RGBA').resize((W,H),Image.LANCZOS)
res.save('CANNON_ART_mallet_c.png')
bar=Image.open('CANNON_ART_mallet.png').convert('RGBA'); pre=Image.new('RGBA',(W,H),(70,70,78,255)); pre.alpha_composite(bar); pre.alpha_composite(res)
pre.resize((W*3,H*3),Image.LANCZOS).convert('RGB').quantize(128).save('/tmp/mallet_bed_preview.png',optimize=True)
