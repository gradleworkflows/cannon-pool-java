"""writes anims/crew_jobs_v1.json: the crew-job library for the rig bench (Animator > Import pasted).
angles: degrees, 0 = hanging down, -90 = forward, -180 = up; torso + = leaning forward; thigh - = knee forward, boot + = knee bent.
Run:  python3 make_crew_anims.py   (poses are a first pass, tune them in the bench)"""
import json, os
STAND = dict(head=-3, torso=7, armN=-20, armF=-15, thighN=-19, bootN=18, thighF=15, bootF=15)
def K(t, body=(0, 2.4), tool=90, off=(0, 0), **o):
    a = dict(STAND); a.update(o); return dict(t=t, angles=a, body=list(body), swordAngle=tool, swordOffset=list(off))
def A(name, plays, dur, keys, two=False, n=16, legs=False):
    d = dict(name=name, playsAs=plays, twoHanded=two, duration=dur, frames=n, ease="smooth", keys=keys)
    if legs: d["legsFront"] = True
    return d
def loop(keys):            # the last key repeats the first so the clip loops
    k0 = json.loads(json.dumps(keys[0])); k0["t"] = 1; return keys + [k0]
def stride(torso, armN, armF, bob, body_x=0, head=-3, w=1.0):
    ph = [(0, 28, 22, -28), (.25, 4, 30, 4), (.5, -26, -22, 26), (.75, 4, 30, 4)]   # thighN, bootN, thighF
    ks = []
    for t, th, bt, tf in ph:
        ks.append(K(t, body=(body_x, 2.4 + (bob if t in (.25, .75) else 0)), torso=torso, armN=armN, armF=armF, head=head,
                    thighN=th * w, bootN=max(6, bt * w), thighF=tf * w, bootF=max(6, 24 - bt * .3)))
    k0 = json.loads(json.dumps(ks[0])); k0["t"] = 1; return ks + [k0]
L = []
# ---- fetching and carrying a shot
L.append(A("Grab a shot", "grab", 1.2, loop([
    K(0, torso=8, armN=-25, armF=-20), K(.3, body=(6, 9), torso=52, head=10, armN=-28, armF=-24, thighN=-42, bootN=58, thighF=10, bootF=40),
    K(.55, body=(7, 10), torso=54, head=12, armN=-35, armF=-30, thighN=-44, bootN=60, thighF=12, bootF=42),
    K(.85, body=(0, 3), torso=6, head=-3, armN=-72, armF=-66)]), n=18))
L.append(A("Hold a shot", "hold", 2.4, loop([
    K(0, body=(-2, 3.6), torso=-8, head=-2, armN=-76, armF=-70, thighN=-12, bootN=14, thighF=8, bootF=12),
    K(.5, body=(-2, 4.2), torso=-10, head=0, armN=-78, armF=-72, thighN=-13, bootN=15, thighF=9, bootF=13),
    K(.75, body=(-2, 3.6), torso=-8, head=-2, armN=-76, armF=-70, thighN=-12, bootN=14, thighF=8, bootF=12)]), n=12))
L.append(A("Lift a shot to the muzzle", "lift", 1.0, loop([
    K(0, body=(-2, 3.6), torso=-8, armN=-76, armF=-70, thighN=-12, bootN=14, thighF=8, bootF=12),
    K(.5, body=(3, 1.2), torso=-16, head=-8, armN=-112, armF=-106, thighN=-5, bootN=8, thighF=4, bootF=6),
    K(.8, body=(6, 1.6), torso=-6, head=-4, armN=-100, armF=-96, thighN=-8, bootN=10, thighF=6, bootF=8)]), n=16))
L.append(A("Carry a shot (walking)", "carry", 0.9, stride(-8, -70, -64, 1.2), n=16))
L.append(A("Haul in a team (walking)", "haul", 0.95, stride(18, -8, -6, 1.0, body_x=4, head=2, w=.9), n=16))
# ---- cleaning and extinguishing
def thrust_pair(name, plays, dur, depth, twists, tool_ready=100):
    ks = [K(0, body=(-3, 2.4), torso=0, armN=-84, armF=-80, tool=tool_ready, thighN=-22, bootN=20, thighF=18, bootF=14)]
    ks.append(K(.25, body=(10, 3.6), torso=24, head=-6, armN=-92, armF=-90, tool=90, thighN=-36, bootN=26, thighF=26, bootF=6))
    t = .25
    for i in range(twists):
        t += .12; ks.append(K(round(t, 2), body=(11, 3.8), torso=25, head=-6, armN=-93, armF=-91, tool=90 + (12 if i % 2 == 0 else -12), thighN=-36, bootN=26, thighF=26, bootF=6))
    ks.append(K(round(min(.9, t + .22), 2), body=(-3, 2.4), torso=0, armN=-84, armF=-80, tool=tool_ready, thighN=-22, bootN=20, thighF=18, bootF=14))
    return A(name, plays, dur, loop(ks), two=True)
L.append(thrust_pair("Worm the bore", "worm", 1.4, 10, 3))
L.append(thrust_pair("Swab with the wet sponge", "swab", 1.3, 12, 2, 95))
L.append(A("Thumb over the vent", "vent", 1.0, loop([
    K(0, body=(2, 3), torso=12, head=6, armN=-22, armF=-62, tool=0, thighN=-24, bootN=22, thighF=20, bootF=14),
    K(.35, body=(2, 3.6), torso=14, head=8, armN=-22, armF=-70, tool=0, thighN=-24, bootN=22, thighF=20, bootF=14),
    K(.7, body=(2, 3.2), torso=13, head=7, armN=-22, armF=-68, tool=0, thighN=-24, bootN=22, thighF=20, bootF=14)]), n=12))
# ---- loading
L.append(A("Push in the powder cartridge", "powder", 1.1, loop([
    K(0, body=(0, 2.4), torso=6, armN=-50, armF=-44, tool=0),
    K(.4, body=(8, 3.2), torso=18, head=-4, armN=-94, armF=-60, tool=0, thighN=-32, bootN=24, thighF=24, bootF=8),
    K(.65, body=(11, 3.4), torso=22, head=-5, armN=-102, armF=-62, tool=0, thighN=-34, bootN=25, thighF=25, bootF=7),
    K(.85, body=(2, 2.6), torso=8, armN=-60, armF=-46, tool=0)]), n=16))
L.append(thrust_pair("Ram it home", "ram", 1.3, 14, 0, 110))
L.append(A("Wad and ball into the muzzle", "wad", 1.1, loop([
    K(0, body=(-1, 3), torso=-6, armN=-78, armF=-74, tool=0),
    K(.35, body=(6, 2.8), torso=14, head=-5, armN=-100, armF=-96, tool=0, thighN=-30, bootN=24, thighF=22, bootF=8),
    K(.55, body=(9, 3.4), torso=20, head=-4, armN=-96, armF=-92, tool=0, thighN=-34, bootN=26, thighF=26, bootF=6),
    K(.8, body=(1, 2.6), torso=4, armN=-50, armF=-46, tool=0)]), n=16))
# "load" is the old general loading animation: same as ramming
r = json.loads(json.dumps(L[-2])); r["name"] = "Load (ram)"; r["playsAs"] = "load"; L.append(r)
# ---- pricking and priming
L.append(A("Prick the cartridge (vent pick)", "prick", 0.8, loop([
    K(0, body=(2, 3), torso=14, head=8, armN=-66, armF=-26, tool=60, thighN=-24, bootN=22, thighF=20, bootF=14),
    K(.2, body=(2, 3.2), torso=16, head=9, armN=-58, armF=-26, tool=40, thighN=-24, bootN=22, thighF=20, bootF=14),
    K(.4, body=(2, 3), torso=14, head=8, armN=-68, armF=-26, tool=62, thighN=-24, bootN=22, thighF=20, bootF=14),
    K(.6, body=(2, 3.2), torso=16, head=9, armN=-58, armF=-26, tool=40, thighN=-24, bootN=22, thighF=20, bootF=14)]), n=12))
L.append(A("Prime the vent (powder horn)", "prime", 1.3, loop([
    K(0, body=(0, 2.4), torso=6, armN=-60, armF=-40, tool=170),
    K(.3, body=(4, 3), torso=14, head=8, armN=-112, armF=-64, tool=140, thighN=-26, bootN=22, thighF=20, bootF=14),
    K(.55, body=(4, 3), torso=15, head=9, armN=-108, armF=-66, tool=110, thighN=-26, bootN=22, thighF=20, bootF=14),
    K(.8, body=(2, 2.6), torso=8, armN=-70, armF=-44, tool=160)]), n=16))
L.append(A("Cover the vent (thumb stall)", "cover", 0.7, loop([
    K(0, body=(2, 3), torso=10, head=5, armN=-24, armF=-48, tool=0, thighN=-24, bootN=22, thighF=20, bootF=14),
    K(.4, body=(2, 3.6), torso=14, head=8, armN=-24, armF=-72, tool=0, thighN=-24, bootN=22, thighF=20, bootF=14),
    K(.7, body=(2, 3.4), torso=13, head=7, armN=-24, armF=-70, tool=0, thighN=-24, bootN=22, thighF=20, bootF=14)]), n=12))
# ---- aiming and firing
L.append(A("Aim: quoin and carriage", "aim", 1.4, loop([
    K(0, body=(4, 7), torso=34, head=8, armN=-58, armF=-42, tool=0, thighN=-40, bootN=48, thighF=14, bootF=30),
    K(.25, body=(6, 7.6), torso=38, head=10, armN=-66, armF=-48, tool=0, thighN=-42, bootN=50, thighF=14, bootF=32),
    K(.5, body=(3, 7), torso=33, head=8, armN=-56, armF=-40, tool=0, thighN=-40, bootN=48, thighF=14, bootF=30),
    K(.75, body=(6, 7.6), torso=38, head=10, armN=-66, armF=-48, tool=0, thighN=-42, bootN=50, thighF=14, bootF=32)]), n=16))
L.append(A("Fire: linstock", "fire", 1.6, loop([
    K(0, body=(0, 2.4), torso=4, armN=-84, armF=-40, tool=160, thighN=-22, bootN=20, thighF=18, bootF=14),
    K(.3, body=(3, 2.8), torso=-2, head=-12, armN=-102, armF=-30, tool=112, thighN=-26, bootN=22, thighF=22, bootF=12),
    K(.5, body=(3, 2.8), torso=-2, head=-14, armN=-104, armF=-30, tool=108, thighN=-26, bootN=22, thighF=22, bootF=12),
    K(.58, body=(-8, 3), torso=-18, head=-16, armN=-134, armF=-132, tool=150, thighN=-34, bootN=30, thighF=30, bootF=-4),
    K(.85, body=(-3, 2.6), torso=-6, head=-8, armN=-100, armF=-60, tool=160, thighN=-24, bootN=22, thighF=20, bootF=14)]), n=20))

# ---- the special guns: each has its own way of being served. Names are "<gun>_<step>": basilisk, jaivana, mallet, rodman.
def rope_haul(name, plays, dur, torso=-8, bx=0, tool=0):
    """hand over hand on the crane's fall: legs braced, body leaning back on each pull; one hand reaches up the rope while the other pulls it down to the chest"""
    lg = dict(thighN=-30, bootN=30, thighF=18, bootF=-6)
    pull = [(0, -40, -150, torso - 4, 1), (.25, -150, -150, torso, 0), (.5, -150, -40, torso - 4, 1), (.75, -150, -150, torso, 0)]
    # key 0: near hand pulls down while the far hand has reached up; key .5 the other way round; the in-between keys are the regrip
    ks = []
    for t, a, b, tq, back in pull:
        ks.append(K(t, body=(bx - 3 * back, 3 + (1 if back else 0)), torso=tq, head=-6, armN=a if t != .25 else -110, armF=b if t != .75 else -110, tool=tool, **lg))
    return A(name, plays, dur, loop(ks), two=True)
def cyc_arms(name, plays, dur, base, lo, hi, torso, bx=0, two=True, tool=90, legs=None):
    """a winch crank: the hands go round; arms swing between lo and hi twice per loop"""
    lg = legs or dict(thighN=-26, bootN=24, thighF=22, bootF=10)
    ks = []
    for i, (t, a, b) in enumerate(((0, lo, hi), (.25, hi, lo), (.5, lo, hi), (.75, hi, lo))):
        ks.append(K(t, body=(bx, 3 + (1 if i % 2 else 0)), torso=torso + (3 if i % 2 else 0), head=-2, armN=a, armF=b, tool=tool, **lg))
    return A(name, plays, dur, loop(ks), two=two)
# Basilisk: a very long barrel, the rammer is longer than the man: he walks the stave in, three strides
L.append(A("Basilisk: walk the rammer in", "basilisk_ram", 2.0, loop([
    K(0, body=(-4, 2.4), torso=0, armN=-84, armF=-80, tool=100, thighN=-22, bootN=20, thighF=18, bootF=14),
    K(.2, body=(8, 3.4), torso=18, head=-4, armN=-92, armF=-88, tool=90, thighN=-40, bootN=28, thighF=28, bootF=6),
    K(.35, body=(14, 3), torso=20, head=-4, armN=-94, armF=-90, tool=90, thighN=0, bootN=10, thighF=0, bootF=10),
    K(.5, body=(22, 3.4), torso=22, head=-4, armN=-94, armF=-92, tool=90, thighN=-40, bootN=28, thighF=28, bootF=6),
    K(.65, body=(30, 3), torso=24, head=-5, armN=-95, armF=-92, tool=90, thighN=0, bootN=10, thighF=0, bootF=10),
    K(.8, body=(32, 3.6), torso=26, head=-5, armN=-96, armF=-94, tool=90, thighN=-36, bootN=26, thighF=26, bootF=8),
    K(.92, body=(0, 2.6), torso=6, armN=-80, armF=-76, tool=100, thighN=-22, bootN=20, thighF=18, bootF=14)]), two=True, n=24))
r = json.loads(json.dumps(L[-1])); r["name"] = "Basilisk: walk the worm / sponge in"; r["playsAs"] = "basilisk_worm"; L.append(r)
r = json.loads(json.dumps(L[-2])); r["name"] = "Basilisk: walk the sponge in"; r["playsAs"] = "basilisk_swab"; L.append(r)
L.append(A("Basilisk: linstock on a long staff", "basilisk_fire", 1.8, loop([
    K(0, body=(0, 2.4), torso=4, armN=-86, armF=-50, tool=170),
    K(.3, body=(5, 2.8), torso=4, head=-12, armN=-108, armF=-70, tool=118, thighN=-28, bootN=22, thighF=24, bootF=12),
    K(.5, body=(5, 2.8), torso=4, head=-14, armN=-108, armF=-70, tool=112, thighN=-28, bootN=22, thighF=24, bootF=12),
    K(.6, body=(-8, 3), torso=-16, head=-16, armN=-130, armF=-128, tool=150, thighN=-34, bootN=30, thighF=30, bootF=-4),
    K(.88, body=(-3, 2.6), torso=-6, head=-8, armN=-100, armF=-60, tool=165)]), n=20))
# Jaivana: the 160 kg shot was loaded BY HAND: the team stoops round it, grips it with both arms and lifts together, backs straight, knees bent; the touch hole has a long fuse, lit at arm's length from behind the carriage
L.append(A("Jaivana: lift the shot by hand", "jaivana_lift", 1.8, loop([
    K(0, body=(4, 5.6), torso=46, head=8, armN=-50, armF=-46, tool=140, thighN=-48, bootN=56, thighF=-6, bootF=44),
    K(.3, body=(5, 6.4), torso=58, head=10, armN=-36, armF=-32, tool=140, thighN=-54, bootN=62, thighF=-8, bootF=48),
    K(.6, body=(1, 4.4), torso=30, head=4, armN=-62, armF=-58, tool=140, thighN=-40, bootN=46, thighF=2, bootF=34),
    K(.85, body=(-3, 3.2), torso=6, head=-2, armN=-84, armF=-80, tool=140, thighN=-26, bootN=24, thighF=18, bootF=14)]), two=True, n=20))
L.append(A("Jaivana: shove the shot home", "jaivana_ram", 1.6, loop([
    K(0, body=(-4, 4), torso=10, armN=-84, armF=-80, tool=100, thighN=-36, bootN=44, thighF=14, bootF=34),
    K(.3, body=(14, 4.6), torso=32, head=-6, armN=-92, armF=-90, tool=90, thighN=-52, bootN=40, thighF=44, bootF=-4),
    K(.5, body=(18, 5), torso=34, head=-6, armN=-94, armF=-92, tool=90, thighN=-52, bootN=40, thighF=46, bootF=-6),
    K(.8, body=(2, 4), torso=12, armN=-84, armF=-80, tool=100, thighN=-36, bootN=44, thighF=14, bootF=34)]), two=True, n=20))
L.append(A("Jaivana: light the long fuse", "jaivana_fire", 2.0, loop([
    K(0, body=(0, 2.4), torso=6, armN=-80, armF=-30, tool=165),
    K(.25, body=(4, 5), torso=26, head=6, armN=-100, armF=-40, tool=120, thighN=-32, bootN=38, thighF=22, bootF=24),
    K(.45, body=(5, 5.4), torso=30, head=8, armN=-104, armF=-40, tool=115, thighN=-34, bootN=40, thighF=24, bootF=26),
    K(.6, body=(-10, 3), torso=-14, head=-12, armN=-60, armF=-60, tool=150, thighN=-36, bootN=30, thighF=32, bootF=-6),
    K(.9, body=(-4, 2.6), torso=-4, head=-6, armN=-70, armF=-50, tool=165)]), n=24))
# Mallet's mortar: a hoist lifts the shell, the crew guides it down the bore, then everybody takes cover behind the carriage
L.append(rope_haul("Mallet: haul the fall hand over hand", "mallet_lift", 1.6, torso=-10, bx=-2))
L.append(A("Mallet: guide the shell down", "mallet_load", 1.8, loop([
    K(0, body=(2, 2.4), torso=-8, head=-6, armN=-150, armF=-146, tool=170, thighN=-14, bootN=12, thighF=10, bootF=12),
    K(.3, body=(4, 2.6), torso=-4, head=-8, armN=-136, armF=-132, tool=170, thighN=-14, bootN=12, thighF=10, bootF=12),
    K(.6, body=(5, 3), torso=2, head=-6, armN=-118, armF=-112, tool=165, thighN=-18, bootN=16, thighF=14, bootF=12),
    K(.85, body=(3, 2.6), torso=-2, head=-6, armN=-142, armF=-138, tool=170, thighN=-14, bootN=12, thighF=10, bootF=12)]), two=True, n=20))
L.append(A("Mallet: light the fuse and duck", "mallet_fire", 2.0, loop([
    K(0, body=(0, 2.4), torso=6, armN=-80, armF=-30, tool=165),
    K(.25, body=(4, 4), torso=22, head=6, armN=-98, armF=-40, tool=120, thighN=-30, bootN=34, thighF=22, bootF=22),
    K(.4, body=(4, 4.4), torso=24, head=8, armN=-100, armF=-40, tool=115, thighN=-30, bootN=34, thighF=22, bootF=22),
    K(.55, body=(-12, 9), torso=44, head=18, armN=-172, armF=-170, tool=165, thighN=-62, bootN=100, thighF=-50, bootF=96),
    K(.85, body=(-12, 9), torso=46, head=20, armN=-174, armF=-172, tool=165, thighN=-64, bootN=102, thighF=-52, bootF=98),
    K(.95, body=(-3, 3), torso=10, armN=-80, armF=-40, tool=165)]), n=24))
# Rodman: a crane with a hand winch lifts the 250 kg shot; the ramming staves are manned by several; a friction primer is fired by a lanyard from behind
L.append(rope_haul("Rodman: haul the fall hand over hand", "rodman_lift", 1.6, torso=-8, bx=2))
L.append(A("Rodman: ram with the long staves", "rodman_ram", 2.0, loop([
    K(0, body=(-4, 2.6), torso=2, armN=-84, armF=-80, tool=100, thighN=-26, bootN=22, thighF=20, bootF=14),
    K(.3, body=(10, 3.4), torso=24, head=-5, armN=-92, armF=-90, tool=90, thighN=-40, bootN=28, thighF=30, bootF=4),
    K(.45, body=(14, 3.6), torso=28, head=-6, armN=-94, armF=-92, tool=90, thighN=-42, bootN=28, thighF=32, bootF=2),
    K(.75, body=(0, 2.8), torso=6, armN=-84, armF=-80, tool=100, thighN=-26, bootN=22, thighF=20, bootF=14)]), two=True, n=24))
L.append(A("Rodman: pull the lanyard", "rodman_fire", 1.8, loop([
    K(0, body=(0, 2.4), torso=4, armN=-60, armF=-50, tool=0, thighN=-26, bootN=22, thighF=22, bootF=14),
    K(.3, body=(2, 2.8), torso=8, head=-6, armN=-70, armF=-50, tool=0, thighN=-30, bootN=26, thighF=26, bootF=12),
    K(.5, body=(-10, 3), torso=-20, head=-14, armN=10, armF=-44, tool=0, thighN=-36, bootN=30, thighF=36, bootF=-6),
    K(.6, body=(-9, 3), torso=-18, head=-12, armN=14, armF=-130, tool=0, thighN=-36, bootN=30, thighF=36, bootF=-6),
    K(.9, body=(-3, 2.6), torso=-4, head=-6, armN=-50, armF=-60, tool=0, thighN=-24, bootN=22, thighF=20, bootF=14)]), n=24))
# ---- aiming: every role of the aiming team. aim0 = pry the tail with a handspike, aim1 = crouch and slide the quoin, aim2 = measure at the muzzle with the quadrant
L.append(A("Aim role 1: heave the handspike", "aim0", 1.6, loop([
    K(0, body=(-6, 4), torso=26, head=2, armN=-70, armF=-64, tool=60, thighN=-36, bootN=40, thighF=14, bootF=30),
    K(.35, body=(-10, 5), torso=36, head=4, armN=-48, armF=-44, tool=40, thighN=-44, bootN=50, thighF=-6, bootF=40),
    K(.55, body=(-10, 5), torso=38, head=4, armN=-46, armF=-42, tool=40, thighN=-44, bootN=50, thighF=-6, bootF=40),
    K(.85, body=(-5, 3.6), torso=20, head=0, armN=-74, armF=-68, tool=64, thighN=-30, bootN=34, thighF=14, bootF=26)]), two=True, n=20))
L.append(A("Aim role 2: slide the quoin", "aim1", 1.4, loop([
    K(0, body=(4, 7), torso=34, head=8, armN=-58, armF=-42, tool=0, thighN=-40, bootN=48, thighF=14, bootF=30),
    K(.25, body=(6, 7.6), torso=38, head=10, armN=-66, armF=-48, tool=0, thighN=-42, bootN=50, thighF=14, bootF=32),
    K(.5, body=(3, 7), torso=33, head=8, armN=-56, armF=-40, tool=0, thighN=-40, bootN=48, thighF=14, bootF=30),
    K(.75, body=(6, 7.6), torso=38, head=10, armN=-66, armF=-48, tool=0, thighN=-42, bootN=50, thighF=14, bootF=32)]), n=16))
L.append(A("Aim role 3: quadrant at the muzzle", "aim2", 2.2, loop([
    K(0, body=(2, 2.4), torso=6, head=-6, armN=-100, armF=-30, tool=0, thighN=-22, bootN=20, thighF=18, bootF=14),
    K(.3, body=(4, 2.6), torso=10, head=-10, armN=-110, armF=-34, tool=20, thighN=-24, bootN=22, thighF=20, bootF=14),
    K(.55, body=(4, 2.6), torso=10, head=-12, armN=-112, armF=-34, tool=20, thighN=-24, bootN=22, thighF=20, bootF=14),
    K(.8, body=(2, 2.4), torso=6, head=-6, armN=-98, armF=-30, tool=0, thighN=-22, bootN=20, thighF=18, bootF=14)]), n=16))
# 36-pounder ("heavy"): screw wheel or handspikes and quoin
L.append(cyc_arms("Heavy: spin the elevating wheel", "heavy_aim", 1.4, 0, -70, -120, 6, bx=2, tool=0))
L.append(A("Heavy: handspike under the tail", "heavy_aim1", 1.6, L[-4]["keys"] and json.loads(json.dumps(L[-4]["keys"])), two=True, n=20))
# Jaivana: two men walk a tight circle cranking the vertical screw: the walk cycle with the arms locked on the bar
L.append(A("Jaivana: walk the screw round", "jaivana_aim", 2.0, stride(12, -78, -74, 0.5, 0, w=0.7), two=True, n=24))
# Mallet's mortar: crank at the rear, another taps the wedges with a mallet
L.append(cyc_arms("Mallet: crank the elevating screw", "mallet_aim", 1.2, 0, -60, -130, 10, bx=-2, tool=0))
L.append(A("Mallet: tap the wedges", "mallet_aim1", 1.2, loop([
    K(0, body=(4, 6), torso=36, head=8, armN=-120, armF=-50, tool=140, thighN=-40, bootN=48, thighF=14, bootF=30),
    K(.35, body=(5, 6.4), torso=40, head=10, armN=-60, armF=-50, tool=60, thighN=-42, bootN=50, thighF=14, bootF=32),
    K(.5, body=(5, 6.4), torso=40, head=10, armN=-58, armF=-50, tool=56, thighN=-42, bootN=50, thighF=14, bootF=32),
    K(.8, body=(4, 6), torso=36, head=8, armN=-118, armF=-50, tool=140, thighN=-40, bootN=48, thighF=14, bootF=30)]), n=16))
# Rodman: two men heave the iron bar in its notched socket, click by click; others turn the traverse cranks
L.append(A("Rodman: heave the ratchet bar", "rodman_aim", 1.8, loop([
    K(0, body=(-4, 3), torso=22, head=0, armN=-100, armF=-96, tool=60, thighN=-30, bootN=30, thighF=18, bootF=14),
    K(.4, body=(-10, 5), torso=34, head=2, armN=-58, armF=-54, tool=40, thighN=-46, bootN=52, thighF=-6, bootF=40),
    K(.5, body=(-10, 5), torso=34, head=2, armN=-58, armF=-54, tool=40, thighN=-46, bootN=52, thighF=-6, bootF=40),
    K(.58, body=(-9, 4.8), torso=32, head=2, armN=-60, armF=-56, tool=42, thighN=-44, bootN=50, thighF=-4, bootF=38),
    K(.9, body=(-4, 3), torso=22, head=0, armN=-100, armF=-96, tool=60, thighN=-30, bootN=30, thighF=18, bootF=14)]), two=True, n=24))
L.append(cyc_arms("Rodman: turn the traverse crank", "rodman_aim1", 1.2, 0, -60, -120, 6, bx=0, tool=0))
# The shell crane (Mallet's mortar, Rodman): three men work it, see Crew.craneWork. Duties: sling the shell on the hook, crank the winch, haul the traverse line.
CRANE = []
CRANE.append(A("Crane: sling the shell on the hook", "crane_sling", 1.8, loop([
    K(0, body=(0, 2.4), torso=-4, head=-14, armN=-160, armF=-150, tool=0, thighN=-8, bootN=8, thighF=6, bootF=8),
    K(.3, body=(1, 2.4), torso=-8, head=-18, armN=-172, armF=-156, tool=0, thighN=-8, bootN=8, thighF=6, bootF=8),
    K(.6, body=(1, 2.6), torso=-4, head=-14, armN=-152, armF=-168, tool=0, thighN=-10, bootN=10, thighF=8, bootF=8)]), two=True, n=16))
CRANE.append(cyc_arms("Crane: crank the winch", "crane_crank", 1.2, 0, -70, -110, 10, bx=-2, tool=0))
CRANE.append(rope_haul("Crane: haul the traverse line", "crane_pull", 1.8, torso=-14, bx=-2))
for a_ in CRANE: a_["twoHanded"] = False      # plain names (crane_sling ...), no t_ prefix: nothing is held but the line
L.extend(CRANE)
out = dict(format="cannon-pool-attack-animations", version=1, note="crew jobs: first pass, tune in the rig bench. 0 = arm hanging down, -90 forward, -180 up. The held line is the tool (rammer, worm, sponge, linstock, pick, horn).", animations=L)
p = os.path.join(os.path.dirname(os.path.abspath(__file__)), "anims", "crew_jobs_v1.json"); json.dump(out, open(p, "w"), indent=1)
json.dump(dict(out, animations=CRANE), open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "anims", "crane_v1.json"), "w"), indent=1)
print(len(L), "animations", os.path.getsize(p), "bytes")
