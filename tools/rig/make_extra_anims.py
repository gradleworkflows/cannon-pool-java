"""writes anims/crew_extra_v1.json: swim, chop, cook, shovel, reload, plug, getup (first pass; judge on the contact sheets, tune the numbers here).
angles in degrees: 0 = arm hanging down, -90 forward, -180 up; torso + leans forward; thigh - = knee forward, boot + = knee bent. body = [forward, down]."""
import json
ST = dict(head=-3, torso=7, armN=-20, armF=-15, thighN=-19, bootN=18, thighF=15, bootF=15)
def K(t, body=(0, 2.4), tool=90, **o):
    a = dict(ST); a.update(o); return dict(t=t, angles=a, body=list(body), swordAngle=tool, swordOffset=[0, 0])
def A(name, plays, dur, keys, n=16, two=False, loop=True):
    if loop:
        k0 = json.loads(json.dumps(keys[0])); k0["t"] = 1; keys = keys + [k0]
    return dict(name=name, playsAs=plays, twoHanded=two, duration=dur, frames=n, ease="smooth", keys=keys)
L = []
# treading water: upright, a little back, the arms sweep in and out at the surface, the legs scissor under it (the water hides them)
L.append(A("Swim: tread water", "swim", 1.6, [
    K(0,   body=(0, 5.6), torso=2, head=-2, armN=-30, armF=-80, thighN=-28, bootN=44, thighF=12, bootF=20),
    K(.25, body=(0, 6.6), torso=0, head=0,  armN=-80, armF=-52, thighN=-8,  bootN=24, thighF=-10, bootF=36),
    K(.5,  body=(0, 5.6), torso=2, head=-2, armN=-82, armF=-28, thighN=12,  bootN=20, thighF=-28, bootF=44),
    K(.75, body=(0, 6.6), torso=0, head=0,  armN=-52, armF=-78, thighN=-10, bootN=36, thighF=-8,  bootF=24)], n=20))
# chopping at the table: the knife hand lifts and falls, the other hand steadies the food
L.append(A("Chop at the table", "chop", 1.0, [
    K(0,   body=(4, 2.8), torso=14, head=8, armN=-70,  armF=-62, thighN=-20, bootN=18, thighF=14, bootF=14),
    K(.3,  body=(3, 2.6), torso=10, head=6, armN=-132, armF=-62, thighN=-20, bootN=18, thighF=14, bootF=14),
    K(.5,  body=(5, 3.0), torso=20, head=10, armN=-62, armF=-60, thighN=-22, bootN=20, thighF=14, bootF=14),
    K(.65, body=(4, 2.8), torso=14, head=8, armN=-68,  armF=-62, thighN=-20, bootN=18, thighF=14, bootF=14)], n=16))
# stirring a pot at the stove
L.append(A("Cook at the stove", "cook", 1.6, [
    K(0,   body=(2, 2.5), torso=8, head=6, armN=-78, armF=-34, thighN=-16, bootN=16, thighF=12, bootF=12),
    K(.25, body=(3, 2.6), torso=11, head=7, armN=-96, armF=-34, thighN=-16, bootN=16, thighF=12, bootF=12),
    K(.5,  body=(2, 2.5), torso=8, head=6, armN=-84, armF=-36, thighN=-16, bootN=16, thighF=12, bootF=12),
    K(.75, body=(1, 2.4), torso=5, head=5, armN=-64, armF=-34, thighN=-16, bootN=16, thighF=12, bootF=12)], n=16))
# shovelling: bend to the heap, drive the blade in, lift, swing it forward and throw
L.append(A("Shovel", "shovel", 1.3, [
    K(0,   body=(5, 5), torso=26, head=10, armN=-48, armF=-42, thighN=-34, bootN=40, thighF=18, bootF=22),
    K(.25, body=(9, 7), torso=42, head=16, armN=-36, armF=-30, thighN=-46, bootN=54, thighF=22, bootF=30),
    K(.5,  body=(2, 4), torso=12, head=4, armN=-96, armF=-88, thighN=-24, bootN=24, thighF=16, bootF=16),
    K(.7,  body=(-2, 3), torso=-8, head=-2, armN=-104, armF=-96, thighN=-18, bootN=18, thighF=14, bootF=14),
    K(.85, body=(2, 3.6), torso=14, head=6, armN=-70, armF=-62, thighN=-26, bootN=28, thighF=16, bootF=18)], n=20, two=True))
# reloading a gun held at the chest: head down at the lock, hands working
L.append(A("Reload a gun", "reload", 1.6, [
    K(0,   body=(0, 2.6), torso=4, head=12, armN=-86, armF=-70, thighN=-16, bootN=16, thighF=12, bootF=12),
    K(.3,  body=(0, 2.6), torso=4, head=14, armN=-96, armF=-60, thighN=-16, bootN=16, thighF=12, bootF=12),
    K(.55, body=(1, 2.7), torso=6, head=14, armN=-78, armF=-72, thighN=-16, bootN=16, thighF=12, bootF=12),
    K(.8,  body=(0, 2.6), torso=4, head=12, armN=-100, armF=-66, thighN=-16, bootN=16, thighF=12, bootF=12)], n=16, two=True))
# kneeling to drive a plug into a leak: one hand holds it, the other swings the mallet
L.append(A("Hammer a leak plug", "plug", 0.7, [
    K(0,   body=(7, 10), torso=44, head=16, armN=-78,  armF=-56, thighN=-74, bootN=92, thighF=22, bootF=70),
    K(.4,  body=(7, 10), torso=40, head=14, armN=-150, armF=-56, thighN=-74, bootN=92, thighF=22, bootF=70),
    K(.6,  body=(8, 10.4), torso=48, head=18, armN=-66, armF=-58, thighN=-74, bootN=92, thighF=22, bootF=70)], n=12))
# getting up after being knocked down: from hands and knees to standing (plays once)
L.append(A("Get up", "getup", 1.0, [
    K(0,   body=(9, 11), torso=64, head=22, armN=-26, armF=-20, thighN=-84, bootN=96, thighF=20, bootF=84),
    K(.4,  body=(5, 7), torso=40, head=14, armN=-36, armF=-30, thighN=-62, bootN=76, thighF=14, bootF=40),
    K(.75, body=(1, 3.4), torso=12, head=2, armN=-24, armF=-18, thighN=-26, bootN=28, thighF=14, bootF=16),
    K(1,   body=(0, 2.4), torso=7, head=-3, armN=-20, armF=-15, thighN=-19, bootN=18, thighF=15, bootF=15)], n=18, loop=False))
# being struck: knocked back, the head snaps, the arms fly up, then he recovers his stance (plays once, 0.45 s)
L.append(A("Hit: knocked back", "hit", 0.45, [
    K(0,   body=(0, 2.4), torso=7, head=-3, armN=-20, armF=-15, thighN=-19, bootN=18, thighF=15, bootF=15),
    K(.18, body=(-7, 3.0), torso=-24, head=-18, armN=-140, armF=-118, thighN=-6, bootN=24, thighF=26, bootF=20),
    K(.4,  body=(-5, 3.4), torso=-14, head=-10, armN=-110, armF=-92, thighN=-22, bootN=36, thighF=22, bootF=24),
    K(.7,  body=(-1, 2.8), torso=4, head=-2, armN=-60, armF=-50, thighN=-22, bootN=24, thighF=16, bootF=16),
    K(1,   body=(0, 2.4), torso=7, head=-3, armN=-30, armF=-24, thighN=-19, bootN=18, thighF=15, bootF=15)], n=10, loop=False))
# blocking a blow: braces, the knees give, the arm goes up to take it (plays once, 0.35 s)
L.append(A("Block: brace", "block", 0.35, [
    K(0,   body=(0, 2.4), torso=7, head=-3, armN=-20, armF=-15, thighN=-19, bootN=18, thighF=15, bootF=15),
    K(.3,  body=(3, 3.6), torso=16, head=6, armN=-158, armF=-48, thighN=-34, bootN=38, thighF=20, bootF=22),
    K(.6,  body=(2, 3.4), torso=13, head=4, armN=-150, armF=-44, thighN=-32, bootN=36, thighF=20, bootF=22),
    K(1,   body=(0, 2.6), torso=8, head=-2, armN=-60, armF=-30, thighN=-22, bootN=22, thighF=16, bootF=16)], n=8, loop=False))
# thumb over the vent: braced at the breech, the thumb presses down, the body rocks with it
L.append(A("Thumb over the vent", "vent", 1.0, [
    K(0,   body=(4, 3.0), torso=16, head=10, armN=-54, armF=-24, thighN=-26, bootN=24, thighF=16, bootF=16),
    K(.35, body=(5, 3.6), torso=20, head=13, armN=-38, armF=-26, thighN=-28, bootN=26, thighF=16, bootF=16),
    K(.6,  body=(3, 2.8), torso=13, head=8,  armN=-70, armF=-22, thighN=-24, bootN=22, thighF=16, bootF=16)], n=12))
# pricking the cartridge through the vent: the pick rises and stabs down, twice
L.append(A("Prick the cartridge (vent pick)", "prick", 0.8, [
    K(0,   body=(4, 3.0), torso=18, head=12, armN=-62, armF=-26, thighN=-26, bootN=24, thighF=16, bootF=16),
    K(.2,  body=(3, 2.8), torso=14, head=9,  armN=-104, armF=-26, thighN=-24, bootN=22, thighF=16, bootF=16),
    K(.35, body=(5, 3.4), torso=22, head=14, armN=-44, armF=-28, thighN=-28, bootN=26, thighF=16, bootF=16),
    K(.6,  body=(3, 2.8), torso=14, head=9,  armN=-100, armF=-26, thighN=-24, bootN=22, thighF=16, bootF=16),
    K(.8,  body=(5, 3.4), torso=22, head=14, armN=-46, armF=-28, thighN=-28, bootN=26, thighF=16, bootF=16)], n=12))
# stopping the vent with the thumb stall: a quick press and release
L.append(A("Cover the vent (thumb stall)", "cover", 0.7, [
    K(0,   body=(4, 3.0), torso=15, head=9, armN=-48, armF=-24, thighN=-26, bootN=24, thighF=16, bootF=16),
    K(.4,  body=(5, 3.5), torso=20, head=12, armN=-34, armF=-26, thighN=-28, bootN=26, thighF=16, bootF=16),
    K(.7,  body=(3, 2.8), torso=12, head=7, armN=-78, armF=-22, thighN=-24, bootN=22, thighF=16, bootF=16)], n=12))
# crawling on the floor, on hands and knees: the hands reach forward in turn and the knees follow (loops, 1.1 s)
def crawl(name, plays, by, torso, head, nrch, npul, frch, fpul, lead, trail):
    # prone: chest down, legs trailing behind; the arms alternately reach and drag, the legs alternately draw up and push
    # (the far arm is drawn with a different zero: about -175 is level, -100 is level for the near arm)
    ks = []
    for t, aN, aF, thN, boN, thF, boF, dz in [(0, nrch, fpul, trail[0], trail[1], lead[0], lead[1], 0), (.25, (nrch+npul)/2, (frch+fpul)/2, 70, 14, 74, 24, 1.2), (.5, npul, frch, lead[0], lead[1], trail[0], trail[1], 0), (.75, (nrch+npul)/2, (frch+fpul)/2, 74, 24, 70, 14, 1.2)]:
        ks.append(K(t, body=(by[0], by[1] + dz), torso=torso, head=head, armN=aN, armF=aF, thighN=thN, bootN=boN, thighF=thF, bootF=boF))
    return A(name, plays, 1.3, ks, n=16)
L.append(crawl("Crawl on the floor", "crawl", (30, 103), 86, -35, -128, -112, -190, -168, (76, 40), (70, 16)))
# on a ratline: the hands hold the rope ahead (the frames are anchored at the hand), the body lies along the net
L.append(crawl("Crawl along a ratline", "crawlrat", (30, 106), 86, -40, -138, -122, -198, -178, (76, 44), (70, 16)))
# the held tool's angle per key (0 = pointing down, 90 = forward, 180 = up): the blade down when digging / chopping, up when it is lifted
TOOL = {'shovel': [45, 28, 85, 125, 70], 'chop': [35, 150, 12, 35], 'cook': [30, 45, 32, 20], 'plug': [75, 165, 60]}
for a in L:
    t = TOOL.get(a['playsAs'])
    if t:
        for i, k in enumerate(a['keys']): k['swordAngle'] = t[i % len(t)] if i < len(t) else t[0]
json.dump(dict(format='cannon-pool-attack-animations', version=1, note='extra crew clips: first pass', animations=L), open('anims/crew_extra_v1.json', 'w'))
print(len(L), 'clips')
