#!/usr/bin/env python3
"""Run after every bake: turns the baked frames (res/art/captain/rig, res/art/chars/*) into 256-colour PNGs, about a quarter of the size
(the full-quality frames are reproducible with tools/rig/bake_custom.js). Usage: python3 tools/shrink.py"""
from PIL import Image
import glob, os, io
a = b = 0
for pat in ['res/art/captain/rig/*.png', 'res/art/chars/*/*.png']:
    for p in glob.glob(pat):
        im = Image.open(p)
        if im.mode == 'P': continue
        o = im.convert('RGBA').quantize(colors=256, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.FLOYDSTEINBERG)
        d = io.BytesIO(); o.save(d, 'PNG', optimize=True); s = os.path.getsize(p); a += s
        if len(d.getvalue()) < s: open(p, 'wb').write(d.getvalue())
        b += os.path.getsize(p)
print('%.1f MB -> %.1f MB' % (a / 1e6, b / 1e6))
