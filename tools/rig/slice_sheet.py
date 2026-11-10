from PIL import Image
import numpy as np, json, os
from scipy import ndimage as ndi
sheet=Image.open('/tmp/ps/sheet_alpha.png').convert('RGBA'); A=np.array(sheet)
al=A[...,3]>40
lab,n=ndi.label(ndi.binary_dilation(al,iterations=2)); objs=ndi.find_objects(lab)
comps=[]
for i,sl in enumerate(objs):
    area=int((lab[sl]==i+1).sum())
    if area>1500: comps.append(dict(id=i+1,x=sl[1].start,y=sl[0].start,w=sl[1].stop-sl[1].start,h=sl[0].stop-sl[0].start,area=area))
def cell(c): return (c['y']>=384)*4+min(3,c['x']//352)
def clean(im):
    a=np.array(im); m=a[...,3]>40
    core=ndi.binary_erosion(m,iterations=2)
    idx=ndi.distance_transform_edt(~core,return_distances=False,return_indices=True)
    rgb=a[...,:3][idx[0],idx[1]]
    a[...,:3]=np.where(core[...,None],a[...,:3],rgb)
    al=np.where(core,255,0).astype(float); al=ndi.gaussian_filter(al,0.7); a[...,3]=np.clip(al,0,255).astype('uint8'); a[...,3]=np.where(ndi.binary_dilation(core,iterations=1),a[...,3],0)
    return Image.fromarray(a)
def crop(c):
    m=(lab==c['id'])&al; sl=(slice(c['y'],c['y']+c['h']),slice(c['x'],c['x']+c['w']))
    out=A[sl].copy(); out[...,3]=np.where(m[sl],out[...,3],0)
    im=clean(Image.fromarray(out)); bb=im.getbbox(); return im.crop(bb)
cells={}
for c in comps: cells.setdefault(cell(c),[]).append(c)
names={0:'ch0',1:'cap',2:'ch2',3:'ch3',4:'ch4',5:'ch5',6:'ch6',7:'ch7'}
CAP={'head':([490,14],[525,80],'torso'),}
def trim_top_center(im,frac=.16):
    a=np.array(im)[...,3]>40; H,W=a.shape; return float(np.where(a[:max(2,int(H*frac))])[1].mean())
def split_leg(leg,s):
    H=leg.height; cut=int(round(H*.50)); th=int(round(H*.545)); 
    thigh=leg.crop((0,0,leg.width,th)); body=np.array(thigh)
    band=leg.crop((0,max(0,cut-6),leg.width,cut)).resize((leg.width,6+(th-cut)),Image.BICUBIC)
    out=Image.new('RGBA',leg.size if False else (leg.width,th),(0,0,0,0)); out.paste(leg.crop((0,0,leg.width,cut-6)),(0,0)); out.alpha_composite(band,(0,cut-6))
    boot=leg.crop((0,int(round(H*.485)),leg.width,H)); return out,boot
res={}
for k,cs in cells.items():
    ht=[c for c in cs if 185<=c['h']<=200 and 86<=c['w']<=95]
    pr=[c for c in cs if 114<=c['w']<=118 and 170<=c['h']<=180]
    arms=sorted([c for c in cs if c['y']%384>60 and c['y']%384<120 and 50<=c['w']<=100 and 125<=c['h']<=170 and c['area']>3500],key=lambda c:-c['w'])
    big=[c for c in cs if c['w']>=96 and 125<=c['h']<=135]
    arm=big[0] if big else (arms[0] if arms else None)
    print(k,names[k],'headtorso',len(ht),'pair',len(pr),'arm',None if arm is None else (arm['w'],arm['h']))
    if not(ht and pr and arm): continue
    hti,pri,armi=crop(ht[0]),crop(pr[0]),crop(arm)
    s=188/hti.height
    # head / torso
    a=np.array(hti)[...,3]>40; H,W=a.shape; wd=a.sum(1); n=min(range(int(H*.28),int(H*.5)),key=lambda r:wd[r])
    head=hti.crop((0,0,W,n+9)); torso=hti.crop((0,n-7,W,H))
    # legs: split the pair at the valley
    ap=np.array(pri)[...,3]>40; colsum=ap.sum(0); lo,hi=int(pri.width*.38),int(pri.width*.62); sx=min(range(lo,hi),key=lambda c:colsum[c])
    legL=pri.crop((0,0,sx,pri.height)); legR=pri.crop((sx,0,pri.width,pri.height))
    legL=legL.crop(legL.getbbox()); legR=legR.crop(legR.getbbox())
    ta,ba=split_leg(legL,s); tb,bb=split_leg(legR,s)
    parts={'head':head,'torso':torso,'arm':armi,'thigh_a':ta,'boot_a':ba,'thigh_b':tb,'boot_b':bb}
    d=f'/tmp/chars/{names[k]}'; os.makedirs(d,exist_ok=True); out={}
    for nme,im in parts.items():
        if abs(s-1)>0.005: im=im.resize((max(1,round(im.width*s)),max(1,round(im.height*s))),Image.LANCZOS)
        im.save(f'{d}/{nme}.png'); out[nme]=im
    # local pivots (captain: head neck (35,66) in 67x77, torso hip (43,122) in 85x125, arm shoulder (19,16), thigh (24,6)/(46x91) boot (26,6)/(50x86))
    def tcx(im,fr=.12): 
        a=np.array(im)[...,3]>40; return float(np.where(a[:max(2,int(im.height*fr))])[1].mean())
    def bcx(im,fr=.12):
        a=np.array(im)[...,3]>40; return float(np.where(a[-max(2,int(im.height*fr)):])[1].mean())
    pv={'head':[bcx(out['head']),out['head'].height-11],'torso':[out['torso'].width*43/85,out['torso'].height-3],'arm':[tcx(out['arm'],.16),out['arm'].height*.128],
        'thigh_a':[tcx(out['thigh_a']),6],'boot_a':[tcx(out['boot_a']),6],'thigh_b':[tcx(out['thigh_b']),6],'boot_b':[tcx(out['boot_b']),6]}
    aa=np.array(out['arm'])[...,3]>40; hy=int(out['arm'].height*.9); hand=[float(np.where(aa[-max(3,int(out['arm'].height*.22)):])[1].mean())+ (0.09*out['arm'].width if out['arm'].width>85 else 0), hy]
    res[names[k]]={'pv':pv,'hand':hand,'sizes':{n:list(i.size) for n,i in out.items()}}
json.dump(res,open('/tmp/chars/pivots.json','w'),indent=1)
print({k:v['sizes'] for k,v in res.items() if k=='cap'})
