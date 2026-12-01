#!/usr/bin/env python3
"""Writes the four Ostrian port definitions (res/art/ports/port_<id>.json) and the ports list."""
import json, random
H='house'; 
def walls(r,opts): return r.choice(opts)
def town(seed,x0,x1,mix,rules):
    r=random.Random(seed); x=x0; out=[]; i=0
    while x<x1-300:
        t=mix[i%len(mix)] if rules.get('cycle') else r.choice(mix)
        spec=rules['types'][t]; w=r.randint(*spec['w']); h=r.randint(*spec['h'])
        b={"type":spec.get('type',t),"x":x,"w":w,"h":h,"wall":r.choice(spec['wall']),"roof":r.choice(spec['roof']),"door":0.5,"decor":False,"chimney":r.random()<spec.get('chim',0.3)}
        if 'label' in spec: b['label']=spec['label']; 
        if 'action' in spec: b['action']=spec['action']
        for k in('sign','awning'):
            if spec.get(k): b[k]=True
        if spec.get('type',t)=='house': b['roofH']=int(h*0.28)
        if 'stock' in spec: b['stock']=spec['stock']
        out.append(b); x+=w+r.randint(50,110); i+=1
    return out
BR=["S_brick_red","S_brick_herringbone"]; ST=["S_stone_wall_beige","S_stone_blocks_grey","S_stone_wall_mossy_light"]; PL=["S_plaster_cracked","S_stone_wall_beige"]
TI=["S_roof_tiles_terracotta"]; SL=["S_slate_shingles"]; TH=["S_thatch"]
def must(b,i,**kw): b[i].update(kw)
def port(id,name,tag,seed,sea,width,mix,rules,extra,named,culture="ostrian",**kw):
    d={"id":id,"name":name,"culture":culture,"seed":seed,"tagline":tag,"width":width,"shoreL":900,"shoreR":width-1400,
       "base":kw.pop('base',92),"hills":kw.pop('hills',40),"cliff":kw.pop('cliff',0),
       "townL":1500,"townR":width-2500,"dockX":width-2400,"dockLen":kw.pop('dockLen',1000),"quay":kw.pop('quay',260),
       "trees":kw.pop('trees',["P_tree_cypress","P_tree_lemon","P_tree_broadleaf"]),"treeDensity":kw.pop('td',0.7),"rockDensity":kw.pop('rd',1),
       "dockProps":["P_barrel","P_crate"]*4,"seaRight":True}
    d.update(kw)
    bs=town(seed,d["townL"]+100,d["townR"],mix,rules)
    n=len(bs)
    for idx,spec in named.items():
        i=int(idx*n) if isinstance(idx,float) else idx
        bs[i].update(spec)
    d["buildings"]=bs
    json.dump(d,open(f"res/art/ports/port_{id}.json","w"),indent=1)
    return d
T=lambda **k:k
# ---- Valdemar Quay: merchants - big warehouses, shops, customs, counting houses, a long quay
rv={'types':{'house':T(w=(300,380),h=(320,350),wall=ST+PL,roof=TI,chim=.3),
 'shop':T(type='shop',w=(360,420),h=(320,340),wall=PL+BR,roof=TI,label='Shop',action='shop',sign=1,awning=1,chim=.4,stock=["P_barrel","P_crate"]),
 'warehouse':T(type='warehouse',w=(480,600),h=(240,280),wall=BR,roof=SL,stock=["P_crate","P_barrel","P_crate"])}}
port('valdemar','Valdemar Quay','the merchants\' quay - warehouses wall to wall',11,'Gull Reach',15000,
 ['shop','warehouse','house','warehouse','shop','house','warehouse'],dict(rv,cycle=True),None,
 {0.35:dict(type='tavern',label='Tavern',action='crew',sign=True,w=520,h=350,wall="S_plaster_cracked"),0.6:dict(type='customs',label='Counting House',w=420,h=300,wall="S_stone_blocks_grey",roof=TI[0]),0.8:dict(type='warehouse',label='Warehouse',action='hold',w=560,h=260,wall="S_brick_red",roof=SL[0])},
 dockLen=1500,quay=500,trees=["P_tree_cypress","P_tree_lemon"],td=.4)
# ---- Marisol: fishing & shipwrights - low thatch houses, sheds, slipways, small shipyard
rm={'types':{'house':T(w=(260,320),h=(280,310),wall=ST[:1]+["S_stone_wall_mossy_light","S_stone_wall_dark_mossy"],roof=TH,chim=.2),
 'shop':T(type='shop',w=(320,380),h=(300,320),wall=PL,roof=TH,label='Fishmonger',action='shop',sign=1,awning=1,chim=.3,stock=["P_barrel","P_crate"]),
 'warehouse':T(type='warehouse',w=(380,460),h=(220,250),wall=["S_wood_planks" if False else "S_brick_red"],roof=TH,stock=["P_barrel","P_crate"])}}
port('marisol','Marisol','fishing boats and the shipwrights\' slips',23,'Saltmeadow Bay',12500,
 ['house','house','warehouse','house','shop','house','house'],dict(rm,cycle=True),None,
 {0.3:dict(type='tavern',label='Tavern',action='crew',sign=True,w=480,h=330,wall="S_plaster_cracked",roof=TH[0]),0.7:dict(type='shipyard',label='Shipwrights',action='yard',w=640,h=330,wall="S_stone_blocks_grey",roof=SL[0],chimney=True)},
 dockLen=900,quay=120,base=70,hills=34,td=.9,trees=["P_tree_lemon","P_tree_broadleaf","P_tree_willow"])
# ---- San Corvane: fortress port - grey stone, slate roofs, a walled front, forts, tall cliff
rc={'types':{'house':T(w=(280,340),h=(320,360),wall=["S_stone_blocks_grey","S_stone_wall_dark_mossy"],roof=SL,chim=.4),
 'warehouse':T(type='warehouse',w=(420,520),h=(240,280),wall=["S_stone_blocks_grey"],roof=SL,stock=["P_crate","P_barrel"]),
 'shop':T(type='shop',w=(340,400),h=(320,340),wall=["S_stone_blocks_grey"],roof=SL,label='Armoury',action='shop',sign=1,chim=.5,stock=["P_crate"])}}
port('corvane','San Corvane','the fortress port - guns on every rock',37,'Bone Gate',15500,
 ['house','house','warehouse','house','shop','house'],dict(rc,cycle=True),None,
 {0.3:dict(type='tavern',label='Tavern',action='crew',sign=True,w=500,h=350,wall="S_stone_blocks_grey",roof=SL[0]),0.55:dict(type='customs',label='Garrison',w=520,h=320,wall="S_stone_blocks_grey",roof=SL[0]),0.8:dict(type='warehouse',label='Powder Store',action='hold',w=480,h=250,wall="S_stone_wall_dark_mossy",roof=SL[0])},
 culture="ostrian",base=100,hills=55,cliff=0,dockLen=1100,quay=400,td=.35,rd=1.8,trees=["P_tree_pine","P_tree_cypress"])
# ---- Castelrey: the naval academy - grand pale stone halls, orderly rows, tiled roofs, stormy north-west coast
ra={'types':{'house':T(w=(300,360),h=(330,360),wall=["S_stone_wall_beige","S_stone_wall_mossy_light"],roof=TI,chim=.5),
 'warehouse':T(type='warehouse',w=(420,480),h=(240,270),wall=["S_brick_herringbone"],roof=TI,stock=["P_crate","P_barrel"]),
 'shop':T(type='shop',w=(340,400),h=(330,350),wall=PL,roof=TI,label='Chandlery',action='shop',sign=1,awning=1,chim=.4,stock=["P_barrel"])}}
port('castelrey','Castelrey','the naval academy above the stormy coast',41,'Gale Fields',14500,
 ['house','house','shop','house','warehouse','house'],dict(ra,cycle=True),None,
 {0.25:dict(type='tavern',label='Tavern',action='crew',sign=True,w=500,h=350,wall="S_plaster_cracked"),0.5:dict(type='customs',label='Naval Academy',action='yard',w=760,h=380,wall="S_stone_wall_beige",roof=TI[0],chimney=True),0.75:dict(type='shipyard',label='Drill Yard',action='yard',w=600,h=330,wall="S_stone_blocks_grey",roof=SL[0])},
 base=96,hills=48,cliff=0,dockLen=1000,quay=300,td=.8,trees=["P_tree_pine","P_tree_broadleaf","P_tree_cypress"])
json.dump({"ports":["aurelia","valdemar","marisol","corvane","castelrey"]},open("res/art/ports/list.json","w"))
