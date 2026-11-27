"""draws a swept-hilt rapier flat in the pixel editor, after a reference photo: python3 tools/draw_rapier_pe.py -> /tmp/rapier/rap.png
The hilt is made of THIN ROUND BARS (quillons, knuckle bow, side loops, counterguard rings), each a pencil stroke; the shader turns every stroke into a tube."""
import subprocess, os, sys, math
sys.path.insert(0, os.path.dirname(__file__)); import weaponforge as wf
PE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'pe.py'); S = '/tmp/rapier/s'; os.makedirs('/tmp/rapier', exist_ok=True)
if os.path.exists(S): os.remove(S)
PPM = 440.0; CX = 104.0
def run(c):
    r = subprocess.run(['python3', PE, S, c], capture_output=True, text=True)
    if r.returncode or 'ERROR' in r.stdout + r.stderr: print((r.stdout + r.stderr)[-600:]); raise SystemExit(1)
def px(p): return CX + p[1] * PPM, 8 + p[0] * PPM
def poly(col, pts):
    sp = wf.spline(pts, 10); run('color %s; poly %s fill' % (col, ' '.join('%.1f %.1f' % px(q) for q in sp)))
def turn(col, prof):
    p = wf.open_spline(prof, 14); xy = [px((u, r)) for u, r in p] + [px((u, -r)) for u, r in p][::-1]; run('color %s; poly %s fill' % (col, ' '.join('%.1f %.1f' % q for q in xy)))
def bar(pts, b=5, col='#a4a8ac'):
    sp = wf.open_spline(pts, 14); run('color %s; brush %d round; stroke %s' % (col, b, ' '.join('%.1f %.1f' % px(q) for q in sp)))
def ring(cu, cv, ru, rv, b=5, a0=0, a1=360):
    pts = [(cu + ru * math.sin(math.radians(a)), cv + rv * math.cos(math.radians(a))) for a in range(int(a0), int(a1) + 1, 6)]; run('color #a4a8ac; brush %d round; stroke %s' % (b, ' '.join('%.1f %.1f' % px(q) for q in pts)))
run('new 208 488')
# blade: a long flat diamond blade, wider at the ricasso, to a needle point
poly('#c0c8d0', [[0.235,-0.0135],[0.60,-0.0105],[0.95,-0.0045],[1.04,0.0],[0.95,0.0045],[0.60,0.0105],[0.235,0.0135]])
# grip (wire wrapped, a little swollen in the middle) and the faceted pommel
turn('#8c9096', [[0.052,0.0125],[0.08,0.0150],[0.115,0.0145],[0.150,0.0125],[0.168,0.0120]])
poly('#a4a8ac', [[0.0,-0.010],[0.006,-0.017],[0.030,-0.019],[0.052,-0.014],[0.050,0.014],[0.030,0.019],[0.006,0.017],[0.0,0.010]])
# the swept hilt: quillons curling in an S, the knuckle bow and its side loops, the counterguard rings
bar([[0.205,-0.010],[0.205,-0.075],[0.182,-0.135],[0.150,-0.170],[0.138,-0.160]], 5)        # near quillon, curling forward
bar([[0.205,0.010],[0.208,0.080],[0.225,0.140],[0.250,0.160],[0.262,0.145]], 5)              # far quillon, curling the other way
bar([[0.196,-0.012],[0.155,-0.060],[0.105,-0.098],[0.060,-0.080],[0.052,-0.030]], 5)         # knuckle bow, up to the pommel
bar([[0.150,-0.078],[0.116,-0.126],[0.082,-0.140],[0.060,-0.112]], 4)                         # a side loop
bar([[0.205,0.000],[0.140,0.030],[0.090,0.060],[0.060,0.040],[0.052,0.020]], 4)               # the far loop
ring(0.255, 0.0, 0.052, 0.062, 6); ring(0.255, 0.0, 0.026, 0.032, 4)                          # counterguard ring and the inner one
bar([[0.255,-0.062],[0.255,0.062]], 3); bar([[0.203,0.0],[0.307,0.0]], 3)                    # its cross bars
poly('#202020', [[0.236,-0.044],[0.262,-0.050],[0.282,-0.020],[0.282,0.025],[0.262,0.050],[0.236,0.044],[0.230,0.0]])   # the dark opening seen through the ring
bar([[0.255,-0.062],[0.255,0.062]], 3); bar([[0.203,0.0],[0.307,0.0]], 3)
ring(0.255, 0.0, 0.052, 0.062, 6)
poly('#606468', [[0.192,-0.020],[0.205,-0.026],[0.218,-0.020],[0.218,0.020],[0.205,0.026],[0.192,0.020]])    # the guard block
run('save /tmp/rapier/rap.png')
