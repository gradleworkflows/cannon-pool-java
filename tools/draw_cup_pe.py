"""a naval cutlass hilt: leather grip, brass cap, and a turned iron cup guard (a bowl around the blade axis, so in side view it is a turned profile).  -> tools/parts/hilt_cup/ ; also a broad curved blade -> tools/parts/blade_cutlass.png
Same canvas as the rapier parts (K=3, 1320 px/m, axis x=312, pommel top at y=24, blade seat u=0.115)."""
import subprocess, os, sys
sys.path.insert(0, os.path.dirname(__file__)); import weaponforge as wf
HERE = os.path.dirname(os.path.abspath(__file__)); PE = os.path.join(HERE, 'pe.py'); K = 3; PPM = 440.0 * K; CX = 104.0 * K
OUT = os.path.join(HERE, 'parts', 'hilt_cup'); os.makedirs(OUT, exist_ok=True)
def run(S, c):
    r = subprocess.run(['python3', PE, S, c], capture_output=True, text=True)
    if r.returncode or 'ERROR' in r.stdout + r.stderr: print((r.stdout + r.stderr)[-500:]); raise SystemExit(1)
def px(p): return CX + p[1] * PPM, 8 * K + p[0] * PPM
def sym(prof, n=14):   # a turned profile [(u, half-width)] -> a closed outline mirrored about the axis
    sp = wf.open_spline(prof, n); return [px((u, r)) for u, r in sp] + [px((u, -r)) for u, r in sp][::-1]
def poly(S, col, xy): run(S, 'color %s; poly %s fill' % (col, ' '.join('%.1f %.1f' % q for q in xy)))
S = '/tmp/cup_s'
if os.path.exists(S): os.remove(S)
run(S, 'new %d %d' % (208 * K, 488 * K)); L = ['1_grip', '2_cap', '3_cup', '4_rim']
for n in L: run(S, 'layer ' + n)
run(S, 'use 1_grip'); poly(S, '#4a321f', sym([(0.030, 0.0165), (0.060, 0.0185), (0.090, 0.0175), (0.118, 0.0160)]))                 # leather grip, a little swelling
run(S, 'use 2_cap'); poly(S, '#c09838', sym([(0.000, 0.0100), (0.006, 0.0195), (0.020, 0.0225), (0.034, 0.0185), (0.040, 0.0170)]))   # brass cap
run(S, 'use 3_cup'); poly(S, '#585c60', sym([(0.112, 0.0170), (0.124, 0.0330), (0.142, 0.0560), (0.162, 0.0660), (0.180, 0.0640), (0.190, 0.0600)]))   # the bowl: narrow at the grip, flaring to the mouth
run(S, 'use 4_rim'); poly(S, '#585c60', sym([(0.184, 0.0605), (0.188, 0.0660), (0.197, 0.0675), (0.205, 0.0640), (0.203, 0.0585)]))   # the rolled rim
for n in L: run(S, 'save %s %s' % (os.path.join(OUT, n + '.png'), n))
# the blade: broad, curved, with a clipped (false-edge) tip
B = '/tmp/cup_b'
if os.path.exists(B): os.remove(B)
run(B, 'new %d %d' % (208 * K, 488 * K))
blade = [(0.095, -0.0150), (0.20, -0.0180), (0.38, -0.0130), (0.55, 0.0020), (0.66, 0.0180), (0.715, 0.0330), (0.705, 0.0400), (0.66, 0.0450), (0.55, 0.0400), (0.38, 0.0300), (0.20, 0.0250), (0.095, 0.0150)]
poly(B, '#c0c8d0', [px(q) for q in wf.spline(blade, 10)])
fl = wf.open_spline([(0.21, 0.0035), (0.38, 0.0085), (0.55, 0.020), (0.66, 0.030)], 14); run(B, 'color #8e98a4; brush %d round; stroke %s' % (1 * K, ' '.join('%.1f %.1f' % px(q) for q in fl)))
run(B, 'save %s' % os.path.join(HERE, 'parts', 'blade_cutlass.png'))
