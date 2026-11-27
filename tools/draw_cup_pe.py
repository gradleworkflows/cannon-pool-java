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
run(S, 'new %d %d' % (208 * K, 488 * K)); L = ['1_flange', '2_cup', '3_hollow', '4_grip', '5_wire', '6_strap', '7_pommel']
for n in L: run(S, 'layer ' + n)
import math
def U(n): run(S, 'use ' + n)
def bar(col, pts, b):
    sp = wf.open_spline(pts, 14); run(S, 'color %s; brush %d round; stroke %s' % (col, int(round(b * K)), ' '.join('%.1f %.1f' % px(q) for q in sp)))
# an 1860-pattern naval cutlass hilt (after a photo): a HALF-BOWL of brass on the knuckle side (+v) with its hollow facing us, a small flat flange on the other side,
# a black leather grip with brass wire spirals going IN FRONT of the hollow, a tall brass acorn cap and a strap from the cap down to the bowl's rim
U('1_flange'); poly(S, '#c8a040', [px(q) for q in wf.spline([(0.098, -0.004), (0.100, -0.030), (0.104, -0.052), (0.110, -0.046), (0.112, -0.020), (0.115, -0.004)], 10)])
cx_u, cx_v, R = 0.150, 0.010, 0.056
shell = [(cx_u - R * math.cos(math.radians(a_)), cx_v + R * math.sin(math.radians(a_))) for a_ in range(0, 181, 6)]
U('2_cup'); poly(S, '#c8a040', [px(q) for q in shell])                                       # the outer half-dome
hol = [(cx_u - (R - .009) * math.cos(math.radians(a_)), cx_v + (R - .009) * math.sin(math.radians(a_))) for a_ in range(0, 181, 6)]
U('3_hollow'); poly(S, '#b08830', [px(q) for q in hol])                                      # the concave inside
U('4_grip'); poly(S, '#342822', sym([(0.045, 0.0150), (0.065, 0.0175), (0.095, 0.0175), (0.124, 0.0155)]))      # black leather grip
U('5_wire')
for i in range(5): u0 = 0.054 + i * 0.0145; bar('#c8a040', [(u0, -0.0160), (u0 + 0.003, 0.0), (u0 + 0.007, 0.0160)], 2)   # brass wire spirals
U('6_strap'); bar('#c8a040', [(0.046, 0.010), (0.060, 0.030), (0.084, 0.044), (0.107, 0.0465)], 2)          # strap from the cap to the rim
U('7_pommel'); poly(S, '#c09838', sym([(0.000, 0.0045), (0.012, 0.0120), (0.026, 0.0165), (0.040, 0.0175), (0.050, 0.0150), (0.052, 0.0140)]))   # tall brass acorn cap
for n in L: run(S, 'save %s %s' % (os.path.join(OUT, n + '.png'), n))
# the blade: broad, curved, with a clipped (false-edge) tip
B = '/tmp/cup_b'
if os.path.exists(B): os.remove(B)
run(B, 'new %d %d' % (208 * K, 488 * K))
blade = [(0.095, -0.0150), (0.20, -0.0180), (0.38, -0.0130), (0.55, 0.0020), (0.66, 0.0180), (0.715, 0.0330), (0.705, 0.0400), (0.66, 0.0450), (0.55, 0.0400), (0.38, 0.0300), (0.20, 0.0250), (0.095, 0.0150)]
poly(B, '#c0c8d0', [px(q) for q in wf.spline(blade, 10)])
fl = wf.open_spline([(0.21, 0.0035), (0.38, 0.0085), (0.55, 0.020), (0.66, 0.030)], 14); run(B, 'color #8e98a4; brush %d round; stroke %s' % (1 * K, ' '.join('%.1f %.1f' % px(q) for q in fl)))
run(B, 'save %s' % os.path.join(HERE, 'parts', 'blade_cutlass.png'))
