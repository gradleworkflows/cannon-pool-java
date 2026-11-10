import json,re,base64
s=open('cut_tpl.html').read()
def b64(path): return 'data:image/png;base64,'+base64.b64encode(open(path,'rb').read()).decode()
names=['head','torso','arm','thigh_a','boot_a','thigh_b','boot_b']
cap={n:b64(f'/tmp/ps/parts/{n}.png') for n in names}
pv=json.load(open('/tmp/chars/pivots.json')); chars={}
for i,cid in enumerate([c for c in pv if c!='cap']):
    chars[cid]={'name':f'Crew {i+1} ({cid})','imgs':{n:b64(f'/tmp/chars/{cid}/{n}.png') for n in names},'layout':pv[cid]['layout'],'hand':[round(pv[cid]['hand'][0],1),round(pv[cid]['hand'][1],1)]}
t=s.replace('__IMG__',json.dumps(cap)).replace('__CHARS__',json.dumps(chars))
open('cut_bench.html','w').write(t); m=re.search(r'<script>(.*)</script>',t,re.S); open('chk4.js','w').write(m.group(1)); print(len(t)//1024,'KB',list(chars))
