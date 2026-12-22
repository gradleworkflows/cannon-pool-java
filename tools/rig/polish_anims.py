"""polish_anims.py: exaggerates the clips that read too small at game size (the crew is ~43 px tall): every angle and the body offset is pushed away from its mean over the loop by a factor.
writes anims/polish_v1.json with just those clips (bake it, merge it: the same playsAs replaces the old frames)."""
import json, copy
F = {'Thumb over the vent': 3.0, 'Prick the cartridge (vent pick)': 3.2, 'Cover the vent (thumb stall)': 2.6, 'Aim: quoin and carriage': 2.6, 'Aim role 2: slide the quoin': 2.0,
     'Aim role 3: quadrant at the muzzle': 2.0, 'Cook at the stove': 1.8, 'Reload a gun': 1.9, 'Mallet: tap the wedges': 1.5, 'Ram it home': 2.0, 'Load (ram)': 2.0,
     'Swab with the wet sponge': 1.9, 'Worm the bore': 1.9, 'Push in the powder cartridge': 1.6, 'Wad and ball into the muzzle': 1.5, 'Hold a shot': 1.6, 'Hammer a leak plug': 1.3}
out = []
for fn in ['crew_jobs_v1', 'crew_extra_v1']:
    for a in json.load(open(f'anims/{fn}.json'))['animations']:
        f = F.get(a['name'])
        if not f: continue
        a = copy.deepcopy(a); ks = a['keys']; n = len(ks) - 1 if ks[-1]['t'] == 1 and ks[0]['t'] == 0 else len(ks)
        for k in ks[0].get('angles', {}):
            m = sum(q['angles'][k] for q in ks[:n]) / n
            for q in ks: q['angles'][k] = round(m + (q['angles'][k] - m) * f, 1)
        for i in (0, 1):
            m = sum(q['body'][i] for q in ks[:n]) / n
            for q in ks: q['body'][i] = round(m + (q['body'][i] - m) * f, 2)
        out.append(a)
json.dump(dict(format='cannon-pool-attack-animations', version=1, note='polished (exaggerated) clips', animations=out), open('anims/polish_v1.json', 'w'))
print(len(out), 'clips')
