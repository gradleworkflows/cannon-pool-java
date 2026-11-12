#!/usr/bin/env python3
"""Builds the stand-alone Port Workshop page (one HTML file, no game needed).
   python3 tools/port_editor/build.py DATA_DIR OUT.html     DATA_DIR holds port_data.json and baked_layout.json (test/DumpPort.java writes them)."""
import json, sys, base64, io, os
from PIL import Image
data, out = sys.argv[1], sys.argv[2]; root = os.path.join(os.path.dirname(__file__), '..', '..', 'res', 'art', 'ports')
ports = json.load(open(os.path.join(root, 'ports.json'))); items = ports if isinstance(ports, list) else ports.get('items') or ports.get('assets') or list(ports.values())[0]
A = {}
for e in items:
    if e.get('kind') not in ('texture', 'prop'): continue
    fn = os.path.join(root, e['file'])
    if not os.path.exists(fn): continue
    im = Image.open(fn).convert('RGBA'); lim = 96 if e['kind'] == 'texture' else 128; s = min(1.0, lim / max(im.size))
    if s < 1: im = im.resize((max(1, round(im.width * s)), max(1, round(im.height * s))), Image.LANCZOS)
    q = im.quantize(48, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE); buf = io.BytesIO(); q.save(buf, 'PNG', optimize=True)
    A[e['id']] = {'kind': e['kind'], 'w': e['w'], 'h': e['h'], 'src': 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()}
t = open(os.path.join(os.path.dirname(__file__), 'template.html')).read()
t = t.replace('/*PORT*/null', open(os.path.join(data, 'port_data.json')).read()).replace('/*BAKED*/null', open(os.path.join(data, 'baked_layout.json')).read()).replace('/*ASSETS*/null', json.dumps(A, separators=(',', ':')))
open(out, 'w').write(t); print(len(A), 'images,', round(len(t) / 1024), 'KB')
