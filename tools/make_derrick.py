"""rewrites carriages.crane_mallet in res/art/carriages.json: the user's derrick design (a wide sill slab carrying an A-frame, a luffing boom hinged beside a short post, a purchase from the apex to a block on the boom,
the topping tail through the post-top pulley, the lifting fall to a winch, a releasing hook with a trip lanyard, a strut and backstays to the far end of the sill). Run from the repo root."""
import json
p = 'res/art/carriages.json'; D = json.load(open(p)); V = {}
def v(k, x): V[k] = x
v('R', 'BR'); v('MX', '-L*1.25'); v('BPX', 'MX-L*0.3'); v('BPY', 'L*0.12'); v('XR', 'TXM+R*1.2'); v('YR', 'TM+R+L*0.33')
v('LB', 'sqrt((XR-BPX)*(XR-BPX)+(YR-BPY)*(YR-BPY))'); v('C0', '0.2'); v('S0', '0.9798'); v('TXS', 'TX+BX*R*1.5'); v('TYS', 'TY+BY*R*1.5')
v('C1', 'min(0.96,(TXS-BPX)/LB)'); v('S1', 'sqrt(1-C1*C1)'); v('H', 'BPY+LB*S0+L*0.2'); v('SH', 'L*0.045')
for i, a in enumerate(['A/0.25', '(A-0.25)/0.3', '(A-0.55)/0.2', '(A-0.8)/0.1', '(A-0.9)/0.1'], 1):
    v('q%d' % i, 'max(0,min(1,%s))' % a); v('Q%d' % i, 'q%d*q%d*(3-2*q%d)' % (i, i, i))
v('qa', 'min(1,q5/0.7)'); v('Q5a', 'qa*qa*(3-2*qa)'); v('qb', 'max(0,min(1,(q5-0.6)/0.4))'); v('Q5b', 'qb*qb*(3-2*qb)')
v('UU', 'Q2-Q5a'); v('DX', 'C0+(C1-C0)*UU'); v('DY', 'S0+(S1-S0)*UU'); v('DN', 'sqrt(DX*DX+DY*DY)')
v('TPX', 'BPX+LB*DX/DN'); v('TPY', 'BPY+LB*DY/DN'); v('TPY1', 'BPY+LB*S1'); v('TOP', 'TPY1-L*0.15-R-L*0.12')
v('MBX', 'BPX+(TPX-BPX)*0.6'); v('MBY', 'BPY+(TPY-BPY)*0.6')
v('PPX', 'BPX-L*0.09'); v('PPY', 'H*0.58'); v('WX', 'MX-L*0.6'); v('WY', 'L*0.22'); v('SEX', 'MX-L*0.82')
v('PX', '-BX*R*2.9*Q3*(1-Q4)'); v('PY', '-BY*R*2.9*Q3*(1-Q4)')
v('HK', 'D*0.28+(TYS-D*0.28)*Q1+(TOP-TYS)*Q4-(TOP-D*0.28)*Q5b')
v('HXH', 'TPX+PX+SW'); v('HY', 'HK+PY+R+L*0.12'); v('SR', 'max(0,1-q4*1000)*min(1,A*30)'); v('LAT', 'min(1,q4*4)')
v('LHX', '-L*0.98'); v('LHY', 'L*0.2'); v('RMX', 'MX-L*0.9'); v('RMY', 'L*0.2')
v('LDL', 'sqrt((HXH-LHX)*(HXH-LHX)+(HY-LHY)*(HY-LHY))'); v('LSAG', 'max(0,min(LDL*0.12,(HY+LHY)/2-L*0.02))')
def bar(x0, y0, x1, y1, w): return {"s": "bar", "x0": x0, "y0": y0, "x1": x1, "y1": y1, "w": w}
def rect(x, y, w, h, r=None):
    d = {"s": "rect", "x": x, "y": y, "w": w, "h": h}
    if r: d["r"] = r
    return d
def circ(x, y, r): return {"s": "circle", "x": x, "y": y, "r": r}
def arc(x, y, r0, r1, a0, a1): return {"s": "arc", "x": x, "y": y, "r0": r0, "r1": r1, "a0": a0, "a1": a1}
def poly(*pts): return {"s": "poly", "p": [list(q) for q in pts]}
P = []
def part(i, mat, ops, **k): d = {"id": i, "mat": mat, "ops": ops}; d.update(k); P.append(d)
WOOD = dict(tint=[150, 108, 74], ts=0.25, edge=0.45)
part('sill', 'wood:36', [poly(('MX-L*0.85', '0'), ('MX+L*0.5', '0'), ('MX+L*0.4', 'L*0.09'), ('MX-L*0.78', 'L*0.09'))], tint=[130, 92, 62], ts=0.25, edge=0.4)
part('legs', 'wood:36', [bar('MX+L*0.3', 'L*0.09', 'MX', 'H', 'L*0.09'), bar('MX-L*0.3', 'L*0.09', 'MX', 'H', 'L*0.09'), bar('MX+L*0.2', 'H*0.3', 'MX-L*0.2', 'H*0.3', 'L*0.04'), bar('MX+L*0.1', 'H*0.62', 'MX-L*0.1', 'H*0.62', 'L*0.035')], **WOOD)
part('post', 'wood:36', [bar('PPX', 'L*0.09', 'PPX', 'PPY', 'L*0.055')], **WOOD)
part('strut', 'wood:36', [bar('PPX', 'PPY', 'SEX', 'L*0.09', 'L*0.065')], **WOOD)
part('winchpost', 'wood:36', [bar('WX', 'L*0.09', 'WX', 'WY', 'L*0.05'), rect('WX', 'WY', 'L*0.15', 'L*0.1')], tint=[140, 100, 68], ts=0.25, edge=0.4)
part('irons', 'metal:iron', [rect('MX-L*0.3', 'L*0.11', 'L*0.1', 'L*0.05'), rect('MX+L*0.3', 'L*0.11', 'L*0.1', 'L*0.05'), rect('MX', 'H', 'L*0.15', 'L*0.05'), circ('BPX', 'BPY', 'L*0.045'), circ('PPX', 'PPY', 'L*0.03'), circ('MX', 'H-L*0.035', 'L*0.03'), rect('PPX', 'L*0.11', 'L*0.08', 'L*0.04'), rect('MX-L*0.8', 'L*0.1', 'L*0.08', 'L*0.04')], edge=0.25)
for i, o in enumerate((-0.03, 0, 0.03), 1): part('stay%d' % i, 'metal:steel', [bar('MX', 'H-L*0.035', 'MX-L*%s' % (0.84 + o), 'L*0.09', 'L*0.011')], edge=0.15)
part('wheel', 'metal:iron', [arc('WX', 'L*0.2', 'L*0.088', 'L*0.1', 0, 360), bar('WX-L*0.1', 'L*0.2', 'WX+L*0.1', 'L*0.2', 'L*0.012'), bar('WX-L*0.05', 'L*0.2+L*0.0866', 'WX+L*0.05', 'L*0.2-L*0.0866', 'L*0.012'), bar('WX-L*0.05', 'L*0.2-L*0.0866', 'WX+L*0.05', 'L*0.2+L*0.0866', 'L*0.012'), bar('WX+L*0.1', 'L*0.2', 'WX+L*0.12', 'L*0.29', 'L*0.014'), circ('WX', 'L*0.2', 'L*0.018')], edge=0.2)
part('mv_boom', 'wood:36', [bar('BPX', 'BPY', 'TPX', 'TPY', 'L*0.075')], **WOOD)
part('mv_tip', 'metal:iron', [circ('TPX', 'TPY', 'L*0.045'), arc('TPX', 'TPY', 'L*0.03', 'L*0.05', 0, 360)], edge=0.25)
part('mv_mid', 'metal:iron', [circ('MBX', 'MBY', 'L*0.034'), arc('MBX', 'MBY', 'L*0.022', 'L*0.04', 0, 360)], edge=0.25)
for i, o in enumerate((-1, 0, 1), 1): part('mv_purch%d' % i, 'metal:steel', [bar('MX+L*%s' % (0.012 * o), 'H-L*0.035', 'MBX+L*%s' % (0.012 * o), 'MBY', 'L*0.007')], edge=0.08)
part('mv_tail1', 'metal:steel', [bar('MBX', 'MBY', 'PPX', 'PPY', 'L*0.009')], edge=0.1)
part('mv_tail2', 'metal:steel', [bar('PPX', 'PPY', 'RMX', 'RMY', 'L*0.009')], edge=0.1)
part('mv_fall1', 'metal:steel', [bar('WX', 'WY+L*0.05', 'BPX', 'BPY+L*0.045', 'L*0.01')], edge=0.1)
part('mv_fall2', 'metal:steel', [bar('BPX', 'BPY+L*0.045', 'TPX', 'TPY+L*0.045', 'L*0.01')], edge=0.1)
part('mv_fall3', 'metal:steel', [bar('TPX', 'TPY', 'HXH', 'HY+L*0.03', 'L*0.011')], edge=0.1)
part('mv_hook', 'metal:iron', [arc('HXH', 'HY+L*0.02', 'L*0.008', 'L*0.024', 0, 360), bar('HXH', 'HY+L*0.02', 'HXH', 'HY-L*0.06', 'L*0.02'), arc('HXH', 'HY-L*0.075', 'L*0.012', 'L*0.036', 180, 360), bar('HXH+L*0.024', 'HY-L*0.075', 'HXH+L*0.03', 'HY-L*0.045', 'L*0.02')], edge=0.2)
part('mv_latch', 'metal:steel', [bar('HXH+L*0.03', 'HY-L*0.045', 'HXH+L*0.005+L*0.05*LAT', 'HY-L*0.045+L*0.012*LAT', 'L*0.012')], edge=0.1)
part('mv_lanyard', 'metal:steel', [{"s": "rope", "x0": "HXH+L*0.03", "y0": "HY-L*0.045", "x1": "LHX", "y1": "LHY", "w": "L*0.007", "sag": "LSAG"}], edge=0.05)
def peg(x, y): return [circ(x, y, 'L*0.034'), circ(x, y, 'L*0.016')]
part('pegs', 'metal:iron', peg('BPX', 'BPY') + peg('PPX', 'PPY') + peg('MX', 'H-L*0.035') + peg('WX', 'WY+L*0.05'), edge=0.5)
part('mv_pegs', 'metal:iron', peg('TPX', 'TPY') + peg('MBX', 'MBY'), edge=0.5)
D['carriages']['crane_mallet'] = {"note": "the Mallet's shell derrick, after the user's drawing and the 1857 engraving, standing on a wide sill slab on the deck (no ground anchors; a strut and backstays run to the sill's far end). An A-frame; a long boom hinged at the foot of the frame beside a short post, luffed by a purchase from the apex to a block on the boom whose tail runs through the post-top pulley down to a crewman; the lifting fall runs from the winch (at the rear) to the boom's foot, along the boom and over the tip pulley to one releasing hook whose latch is tripped by a lanyard. The tip runs from over the shell on the deck to over the muzzle. A = lift 0..1: hoist 0-.25, luff the boom out over the muzzle .25-.55, lower the shell down the bore .55-.75, trip the hook .75-.8, haul the hook up .8-.9, luff back .9-.97, lower the hook to the deck .97-1. The shell is the gun's own cannonball picture, drawn by the caller at the anchor 'shell' (shown while 'shellvis' > 0). Parts named mv_* move.", "vars": V, "parts": P,
    "anchors": {"shell": ["HXH", "HK+PY"], "shellvis": ["SR", "0"], "trolley": ["TPX", "TPY-HY"], "trolleyp": ["TPX", "TPY"], "hookp": ["HXH", "HY"], "pivot": ["BPX", "BPY"], "apex": ["MX", "H-L*0.035"], "post": ["PPX", "PPY"], "winch": ["WX", "WY+L*0.05"], "lanyardhand": ["LHX", "LHY"], "luffhand": ["RMX", "RMY"]}}
json.dump(D, open(p, 'w'), indent=1, ensure_ascii=False)
