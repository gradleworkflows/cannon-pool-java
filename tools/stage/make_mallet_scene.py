"""Builds tools/stage/scenes/mallet_crane.json: the Mallet's mortar, its crane, the shell and three crew, keyed from the game's own crane geometry.
Run:  ./build.sh StageDump /tmp/stage_dump.json && python3 tools/stage/make_mallet_scene.py /tmp/stage_dump.json"""
import json, math, sys, os
d = json.load(open(sys.argv[1])); L = d['L']; R = d['BR']; PH = d['ph']; path = d['path']
def at(A, k):                       # interpolate the dumped path at lift value A
    i = min(49, int(A * 50)); u = A * 50 - i; a, b = path[i], path[i + 1]; return a[k] + (b[k] - a[k]) * u
def Aof(t):                         # the old prototype schedule (seconds -> A)
    pts = [(0, 0), (4, .02), (10, .25), (15, .55), (18, .75), (19, .8), (21, .9), (26, 1.0), (27, 1.0)]
    for (t0, a0), (t1, a1) in zip(pts, pts[1:]):
        if t <= t1: return a0 + (a1 - a0) * (t - t0) / (t1 - t0)
    return 1.0
def K(t, v, e='smooth'): return dict(t=t, v=round(v, 2), e=e)
T = [0, 4, 10, 15, 18, 19, 21, 23, 24.5, 26, 27]
# key times: the trolley and hook follow the game's path; after the push-in the hook is hauled out, the trolley runs back, then the hook comes down
tx = [at(Aof(t), 'tx') for t in T]; ty = [at(Aof(t), 'ty') for t in T]; hx = [at(Aof(t), 'hx') for t in T]; hy = [at(Aof(t), 'hy') for t in T]
# the dump's A path has the hook coming down together with the trolley's return; here the hook comes down after it (the game's current rule): keep the path as dumped
nodes = []
nodes.append(dict(type='shape', id='crane', ch={}, polys=d['shapes']))
rot = 48 - math.degrees(math.atan2(120.7, 62.6)); s = 75 / math.hypot(62.6, 120.7)
nodes.append(dict(type='image', id='barrel', src='res/art/CANNON_ART_mallet.png', ax=75.25, ay=159.5, scale=round(s, 4), flip=True, ch=dict(x=[K(0, 0)], y=[K(0, PH)], rot=[K(0, rot)]), ))
nodes.append(dict(type='point', id='trolley', mode='key', draw=dict(shape='box', size=7, color='#4a4a52'), ch=dict(x=[K(t, v) for t, v in zip(T, tx)], y=[K(t, v) for t, v in zip(T, ty)])))
# the hook hangs from the trolley and swings; held at its keyed place while the crew push the shell along the bore (blend = 1)
len_keys = [K(t, ty[i] - hy[i]) for i, t in enumerate(T)]
nodes.append(dict(type='point', id='hook', mode='hang', parent='trolley', draw=dict(shape='circle', size=5, color='#3a3a42'),
    ch=dict(len=len_keys, blend=[K(0, 0, 'hold'), K(15, 1, 'hold'), K(19, 0, 'hold')], x=[K(t, v) for t, v in zip(T, hx)], y=[K(t, v) for t, v in zip(T, hy)])))
nodes.append(dict(type='rope', id='hoist', a='trolley', b='hook', w=1.1, color='#d8d2c0', seg=18, ch={}))
nodes.append(dict(type='image', id='shell', src='res/art/OBJ_ball_mallet.png', ax=21, ay=26, scale=round(d['ballk'], 4), follow='hook', ch=dict(ox=[K(0, 0)], oy=[K(0, -(R + 1.5))], alpha=[K(0, 1, 'hold'), K(19, 0, 'hold')], z=[K(0, 0, 'hold'), K(15, -1, 'hold')])))
# the sling: two ropes from the hook to the shell's iron hooks; at the unslinging they are let go and hang
for sd, nm in ((-1, 'L'), (1, 'R')):
    nodes.append(dict(type='point', id='lug' + nm, mode='attach', parent='hook', ch=dict(ox=[K(0, sd * R * 1.0)], oy=[K(0, -(R * 0.9 + 1.5))])))
    nodes.append(dict(type='rope', id='sling' + nm, a='hook', b='lug' + nm, w=0.8, color='#bdb8a8', seg=10, ch=dict(len=[K(0, 24.5)], pin=[K(0, 1, 'hold'), K(19.2, 0, 'hold')])))
nodes.append(dict(type='image', id='carriage', src='res/art/CANNON_ART_mallet_c.png', ax=75.25, ay=159.5, scale=round(s, 4), flip=True, ch=dict(x=[K(0, 0)], y=[K(0, PH)])))
# crew: painted characters, baked crane clips, standing where Crew.craneWork puts them
def clips(*a): return [dict(t=t, name=n, cycle=c) for t, n, c in a]
nodes.append(dict(type='actor', id='rigger', char='ch2', height=30, ch=dict(x=[K(0, -0.93 * L)], y=[K(0, 0)], face=[K(0, -1, 'hold')]), clips=clips((0, 'crane_sling', 1.8), (3.5, 'idle', 1.2), (17, 'crane_sling', 1.8), (20, 'idle', 1.2))))
nodes.append(dict(type='actor', id='winchman', char='ch4', height=30, ch=dict(x=[K(0, -2.0 * L)], y=[K(0, 0)], face=[K(0, 1, 'hold')]), clips=clips((0, 'idle', 1.2), (4, 'crane_crank', 1.2), (10, 'idle', 1.2), (18, 'crane_crank', 1.2), (26, 'idle', 1.2))))
nodes.append(dict(type='actor', id='ropeman', char='ch6', height=30, ch=dict(x=[K(0, -1.58 * L)], y=[K(0, 0)], face=[K(0, 1, 'hold')]), clips=clips((0, 'idle', 1.2), (10, 'crane_pull', 1.8), (15, 'idle', 1.2), (21, 'crane_pull', 1.8), (26, 'idle', 1.2))))
sc = dict(format='cannon-pool-stage', version=1, duration=27, gravity=900, sky='#8fc4ea', note="Mallet's mortar loading. World units = game pixels at the gun's scale, origin = the mount on the deck, x right, y up.", nodes=nodes)
out = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'scenes', 'mallet_crane.json'); json.dump(sc, open(out, 'w'), indent=1); print('wrote', out, os.path.getsize(out), 'bytes')
