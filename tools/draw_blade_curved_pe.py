"""a curved one-edged blade (cutlass / hanger / sabre family) as a PART: tools/parts/blade_curved.png, same scale and axis as the rapier hilt (K=3, 1320 px/m, axis x=312, blade seat at u=0.115)."""
import subprocess, os, sys
sys.path.insert(0, os.path.dirname(__file__)); import weaponforge as wf
PE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'pe.py'); S = '/tmp/rapier/sb'; os.makedirs('/tmp/rapier', exist_ok=True)
if os.path.exists(S): os.remove(S)
K = 3; PPM = 440.0 * K; CX = 104.0 * K
def run(c):
    r = subprocess.run(['python3', PE, S, c], capture_output=True, text=True)
    if r.returncode or 'ERROR' in r.stdout + r.stderr: print((r.stdout + r.stderr)[-600:]); raise SystemExit(1)
def px(p): return CX + p[1] * PPM, 8 * K + p[0] * PPM
run('new %d %d' % (208 * K, 488 * K))
# spine runs straight at the seat then curves toward the front (+v); the edge is the other side; a clipped back at the tip (a false edge)
blade = [(0.115, -0.0140), (0.20, -0.0160), (0.40, -0.0110), (0.60, 0.0070), (0.74, 0.0300), (0.80, 0.0520), (0.792, 0.0560), (0.77, 0.0540), (0.60, 0.0370), (0.40, 0.0220), (0.20, 0.0165), (0.115, 0.0140)]
sp = wf.spline(blade, 10); run('color #c0c8d0; poly %s fill' % ' '.join('%.1f %.1f' % px(q) for q in sp))
fl = wf.open_spline([(0.17, 0.0), (0.40, 0.004), (0.60, 0.019), (0.74, 0.040)], 14); run('color #8e98a4; brush %d round; stroke %s' % (1 * K, ' '.join('%.1f %.1f' % px(q) for q in fl)))
os.makedirs(os.path.join(os.path.dirname(__file__), 'parts'), exist_ok=True)
run('save %s' % os.path.join(os.path.dirname(os.path.abspath(__file__)), 'parts', 'blade_curved.png'))
