# draws res/art/CANNON_ART_mallet_c.png: the heavy timber bed of Mallet's mortar (run from res/art: python3 ../../tools/mallet_bed.py; needs WOODS_10.jpg, METAL_iron.png, CANNON_ART_mallet.png)
from PIL import Image, ImageDraw, ImageFilter
import numpy as np, scipy.ndimage as ndi, math
W,H=220,185; SS=4; w,h=W*SS,H*SS
wood=np.array(Image.open('WOODS_10.jpg').convert('RGB')).astype(float)
iron=np.array(Image.open('METAL_iron.png').convert('RGB')).astype(float)
rng=np.random.default_rng(3)
img=np.zeros((h,w,3)); alpha=np.zeros((h,w))
yy,xx=np.mgrid[0:h,0:w]
def poly_mask(pts):
    im=Image.new('L',(w,h),0); ImageDraw.Draw(im).polygon([(x*SS,y*SS) for x,y in pts],fill=255); return np.array(im)>127
def paint(m,colarr,a=1.0):
    img[m]=colarr[m]; alpha[m]=a
def oak(shift,dark=0.62,rot=False):
    t=wood; yi=(yy*0.5+shift*7).astype(int)%256; xi=(xx*0.5+shift*13).astype(int)%256
    c=t[xi,yi] if rot else t[yi,xi]
    return c*dark
# 1. the bed: a heavy timber wedge (the profile of the engraving: a long front ramp, a level bearing for the mortar, a tall rear block), built of criss-crossed baulks
P=[(5,185),(5,160),(84,133),(98,127),(166,127),(171,102),(211,97),(216,108),(216,185)]
prof=poly_mask(P)
top,bot=96,185; LH=11.5
nl=int((bot-top)/LH)+1
for L in range(nl):
    ya,yb=bot-(L+1)*LH,bot-L*LH
    m=poly_mask([(0,ya),(220,ya),(220,yb),(0,yb)])&prof
    if not m.any(): continue
    if L%2==0:
        paint(m,oak(L,0.58))
        for jx in (40+L*17%60,120+L*23%70):
            j=poly_mask([(jx,ya),(jx+0.8,ya),(jx+0.8,yb),(jx,yb)]); img[j&m]*=0.35
    else:
        paint(m,oak(L,0.50,True)*0.9)
        n=int(210/(LH+1.5)); sw=210/n
        for k in range(n):
            cx=5+(k+0.5)*sw; cy=(ya+yb)/2
            for r in np.linspace(0.9,0.15,5)*LH*0.44:
                d2=(xx-cx*SS)**2+(yy-cy*SS)**2; ring=(d2<=(r*SS)**2)&(d2>=((r-0.7)*SS)**2); img[ring&m]*=0.72
            gap=poly_mask([(5+k*sw,ya),(5+k*sw+0.8,ya),(5+k*sw+0.8,yb),(5+k*sw,yb)]); img[gap&m]*=0.3
    seam=poly_mask([(0,yb-0.9),(220,yb-0.9),(220,yb),(0,yb)])&prof; img[seam]*=0.3
# the planks of the ramp run along its slope: a few lines parallel to it
for off in (9,18,27,36):
    for t in np.linspace(0,1,300):
        x=5+(84-5)*t; y=160+(133-160)*t+off
        mm=((xx-x*SS)**2+(yy-y*SS)**2)<=(0.45*SS)**2; img[mm&prof]*=0.5
# edge of the whole block: dark outline and a lit top edge
inner=ndi.binary_erosion(prof,iterations=int(1.2*SS)); img[prof&~inner]*=0.45
# 2. iron straps (vertical), their bolts, and the iron bed plate along the top of the block
for sx in (24,124,190):
    s_=prof&(abs(xx-sx*SS)<=2.2*SS); col=np.array([48,46,46]); img[s_]=col; hi=prof&(abs(xx-(sx-1.5)*SS)<=0.5*SS); img[hi]=(96,92,88)
    ys=np.where(prof[:,int(sx*SS)])[0]; ty=ys.min()/SS
    for by in (ty+6,ty+30,ty+54):
        if by<183:
            for dx,dy,r,c in ((0,0,1.9,(26,25,25)),(-0.5,-0.5,0.8,(150,146,138))):
                mm=((xx-(sx+dx)*SS)**2+(yy-(by+dy)*SS)**2)<=(r*SS)**2; img[mm]=c
g=iron[(yy*0.7).astype(int)%256,(xx*0.7).astype(int)%256].mean(2); g=(g-g.mean())/g.std()
plate=np.zeros((h,w),bool)
for (a_,b_) in ((P[1],P[2]),(P[2],P[3]),(P[3],P[4]),(P[4],P[5]),(P[5],P[6])):
    for t in np.linspace(0,1,320):
        x=a_[0]+(b_[0]-a_[0])*t; y=a_[1]+(b_[1]-a_[1])*t
        plate|=((xx-x*SS)**2+(yy-(y+1.6)*SS)**2)<=(2.3*SS)**2
plate&=(prof|ndi.binary_dilation(prof,iterations=SS))
img[plate]=np.dstack([62+g*6,59+g*6,58+g*6]).reshape(h,w,3)[plate]; alpha[plate]=1
tl=plate&~ndi.binary_erosion(plate,iterations=int(0.9*SS)); img[tl]*=0.6
# iron rings (ring bolts) like the engraving
for (cx,cy) in ((30,176),(190,170),(120,168)):
    for rr,c in ((5.2,(30,29,29)),(3.7,None)):
        d2=(xx-cx*SS)**2+(yy-cy*SS)**2
        if c is not None: mm=(d2<=(rr*SS)**2)&prof; img[mm]=c
        else:
            mm=(d2<=(rr*SS)**2)&prof; img[mm]=oak(5,0.45)[mm]
    for rr in (0.2,):
        pass
    d2=(xx-cx*SS)**2+(yy-(cy-6)*SS)**2; eye=(d2<=(1.8*SS)**2); img[eye&prof]=(20,19,19)
# the iron cradle fittings on the bearing: a half-cylinder seat and two clamps
seat=poly_mask([(96,127),(160,127),(160,123),(96,123)]); paint(seat,np.dstack([54+g*5,52+g*5,51+g*5]).reshape(h,w,3))
for cx in (104,152):
    cl=poly_mask([(cx-4,127),(cx+4,127),(cx+4,120),(cx-4,120)]); paint(cl,np.dstack([46+g*5,44+g*5,43+g*5]).reshape(h,w,3))
# 3. two beech quoins (pale wedges) under the breech, one over the other
def beech(m,seed):
    n=ndi.gaussian_filter(rng.normal(size=(h,w)),(0.5,14)); n=(n-n.mean())/n.std()
    base=np.dstack([158+n*10,116+n*9,74+n*7]); paint(m,base)
pt=123
q1=poly_mask([(92,pt),(150,pt),(150,pt-6),(92,pt-2.5)]); beech(q1,1)
q2=poly_mask([(100,pt-2.8),(150,pt-6.2),(150,pt-11),(106,pt-7.5)]); beech(q2,2)
for q,pts in ((q1,[(46,pt-3.5),(134,pt-9)]),(q2,[(60,pt-3.7),(134,pt-9.2)])): pass
lines=[((92,pt-2.5),(150,pt-6)),((106,pt-7.5),(150,pt-11))]
for (a,b) in lines:
    for t in np.linspace(0,1,200):
        x=a[0]+(b[0]-a[0])*t; y=a[1]+(b[1]-a[1])*t
        mm=((xx-x*SS)**2+(yy-y*SS)**2)<=(0.7*SS)**2; img[mm&(q1|q2)]=img[mm&(q1|q2)]*0.55+np.array([255,236,190])*0.45*0.6
for q in (q1,q2):
    e=ndi.binary_dilation(q,iterations=SS)&~q; img[e&(alpha==0)]=(60,40,22); alpha[e&(alpha==0)]=1
# 4. the elevating screw: an iron rod with a nut block on the plate and a bar handle
def line(a,b,r,c,hi=None):
    for t in np.linspace(0,1,260):
        x=a[0]+(b[0]-a[0])*t; y=a[1]+(b[1]-a[1])*t
        mm=((xx-x*SS)**2+(yy-y*SS)**2)<=(r*SS)**2; img[mm]=c; alpha[mm]=1
        if hi: mm2=((xx-(x-r*0.35)*SS)**2+(yy-(y-r*0.35)*SS)**2)<=((r*0.4)*SS)**2; img[mm2]=hi
blk=poly_mask([(154,pt),(172,pt),(170,pt-8),(156,pt-8)]); paint(blk,np.dstack([50+g*5,48+g*5,47+g*5]).reshape(h,w,3))
line((163,pt-8),(163,pt-26),2.4,(46,44,44),(120,116,110))
for k in range(9):
    yv=pt-10-k*1.9; line((160.8,yv),(165.2,yv+1.1),0.55,(14,13,13))
line((156,pt-27),(171,pt-24),1.6,(40,38,38),(110,106,100)); line((156,pt-27),(154.5,pt-29),1.8,(60,57,56))
res=np.dstack([np.clip(img,0,255),alpha*255]).astype(np.uint8)
big=Image.fromarray(res,'RGBA')
# soft contact shadow and a little light from the upper left
small=big.resize((W,H),Image.LANCZOS)
small.save('CANNON_ART_mallet_c.png')
bar=Image.open('CANNON_ART_mallet.png').convert('RGBA'); pre=Image.new('RGBA',(W,H),(70,70,78,255)); pre.alpha_composite(bar); pre.alpha_composite(small)
pre.resize((W*3,H*3),Image.LANCZOS).convert('RGB').quantize(128).save('/tmp/mallet_bed_preview.png',optimize=True)
