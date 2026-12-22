"""Builds handle_placer.html (standalone, not connected to the game): the bare-blade swords with their blade and handle as two loose pictures.
Needs the atlas from before the handle patch (pass its png + json)."""
import json,base64,io,sys,os,numpy as np
from PIL import Image
atl, js, outf = sys.argv[1], sys.argv[2], sys.argv[3]
at=Image.open(atl).convert('RGBA'); by={w['id']:w for w in json.load(open(js))['items']}
def pic(i): w=by[i]; return at.crop((int(w['x']),int(w['y']),int(w['x']+w['w']),int(w['y']+w['h'])))
def b64(im): b=io.BytesIO(); im.save(b,'PNG'); return base64.b64encode(b.getvalue()).decode()
# id: (donor, tang rows cut, blade scale, handle scale, blade upside down, handle width stretch, start position dx, dy, turn) - the same numbers as tools/hd/patch_atlas.py
SP={'sw_ka225':('sw_ka266',50,0.40,0.55,False,1.0,(0,1.3,0)),'sw_ka227':('sw_ka266',49,0.40,0.55,False,1.0,(-0.3,2.7,-4)),'sw_ka030':('sw_ka266',46,0.75,0.69,False,1.0,(-0.3,2.1,0)),'sw_ka030b':('sw_ka266',46,1,1,False,1.0,(-1,2,0)),'sw_ka006':('sw_ka266',0,1,1,False,1.0,(-1.6,60.3,-2)),'sw_ka031':('sw_ka266',46,1,1,True,1.3,(-1.5,3.3,0))}
out={}
for rid,(don,cut,bs,ds,flip,stre,init) in SP.items():
    d=pic(don); da=np.asarray(d)[...,3]>40; tr=int(np.argmax(da.sum(1)[40:95]))+40; top=d.crop((0,0,d.width,min(d.height,tr+4)))
    if ds!=1: top=top.resize((round(top.width*ds),round(top.height*ds)),Image.LANCZOS)
    if stre!=1: top=top.resize((round(top.width*stre),top.height),Image.LANCZOS)
    rec=pic('sw_ka030' if rid=='sw_ka030b' else rid)
    if flip: rec=rec.transpose(Image.ROTATE_180)
    rec=rec.crop((0,cut,rec.width,rec.height))
    if bs!=1: rec=rec.resize((max(4,round(rec.width*bs)),round(rec.height*bs)),Image.LANCZOS)
    out[rid]={'name':('Katana (KA030B)' if rid=='sw_ka030b' else by[rid]['name']),'init':init,'blade':b64(rec),'handle':b64(top),'bw':rec.width,'bh':rec.height,'hw':top.width,'hh':top.height}
t=open(os.path.join(os.path.dirname(__file__),'template.html')).read().replace('__DATA__',json.dumps(out)); open(outf,'w').write(t); print(len(t)//1024,'KB')
