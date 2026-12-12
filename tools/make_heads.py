#!/usr/bin/env python3
"""res/art/chars/heads.json: where the head is in every baked crew frame (for hats and beards of townsfolk): [centre x, top y, front x, back x, chin y] in frame pixels."""
import json, os
from PIL import Image
import numpy as np
R = 'res/art/chars'; j = json.load(open(R + '/chars.json')); out = {}
FAM = ('walk', 'run', 'idle', 'guard', 'hit', 'block', 'air', 'sit')
for ch, c in j['chars'].items():
    d = {}
    for name, fr in c['frames'].items():
        if name.rsplit('_', 1)[0] not in FAM: continue
        a = np.array(Image.open(fr['file'].replace('chars/', R + '/', 1) if not os.path.exists('res/art/' + fr['file']) else 'res/art/' + fr['file']).convert('RGBA'))[:, :, 3] > 60
        rows = np.where(a.any(axis=1))[0]
        if len(rows) == 0: continue
        top = int(rows[0]); H = a.shape[0]; hh = max(18, int(round(0.145 * c.get('height', 167))))      # head height from the figure's height
        band = a[top:top + hh]; xs = np.where(band[min(len(band) - 1, hh // 3):].any(axis=0))[0]
        mid = a[top + int(hh * 0.45):top + int(hh * 0.7)]; mx = np.where(mid.any(axis=0))[0]
        if len(mx) == 0: continue
        front = int(mx.max()); back = int(np.where(a[top + 3:top + int(hh * 0.6)].any(axis=0))[0].min()); cx = (front + back) / 2
        d[name] = [round(cx, 1), top, front, back, top + hh]
    out[ch] = d
json.dump(out, open(R + '/heads.json', 'w'), separators=(',', ':')); print({k: len(v) for k, v in out.items()}, os.path.getsize(R + '/heads.json'))
