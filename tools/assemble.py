#!/usr/bin/env python3
"""assemble: put a weapon together from separately drawn PARTS, then shade it once (so depth, shadows and the floating-part check cover the whole weapon).
  python3 tools/assemble.py OUT.png hilt_swept blade_curved [scale]
Parts live in tools/parts/. A HILT is a folder with back.png mid.png front.png (drawn on the 1320 px/m canvas, pommel on top, axis x=312, the blade seat at u=0.115 -> y=176);
a BLADE is a single PNG (blade_*.png) on the same canvas with its top at the same seat. Any hilt fits any blade drawn to that convention."""
import sys, os, numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); P = os.path.join(HERE, 'parts'); sys.path.insert(0, HERE); import weaponshade as ws
def over(dst, src):
    a = src[..., 3:4] / 255.; dst[..., :3] = dst[..., :3] * (1 - a) + src[..., :3] * a; dst[..., 3] = np.maximum(dst[..., 3], src[..., 3])
def assemble(hilt, blade, tmp='/tmp/asm'):
    os.makedirs(tmp, exist_ok=True); L = lambda f: np.asarray(Image.open(f).convert('RGBA')).astype(np.float32)
    b = L(os.path.join(P, blade + '.png')); outs = []
    for n in ('back', 'mid', 'front'):
        h = L(os.path.join(P, hilt, n + '.png')); o = np.zeros_like(h)
        if n == 'back': over(o, b)                      # the blade is the farthest thing back
        over(o, h); f = os.path.join(tmp, n + '.png'); Image.fromarray(o.astype(np.uint8), 'RGBA').save(f); outs.append(f)
    return outs
if __name__ == '__main__':
    out, hilt, blade = sys.argv[1:4]; sc = int(sys.argv[4]) if len(sys.argv) > 4 else 2; os.environ.setdefault('WS_D', '3'); ws.D = float(os.environ['WS_D'])
    fs = assemble(hilt, blade, '/tmp/asm_%s_%s' % (hilt, blade)); fl = ws.floating(fs); print('floating:', fl or 'none')
    Image.fromarray(ws.layers(fs, sc), 'RGBA').save(out); print(out)
