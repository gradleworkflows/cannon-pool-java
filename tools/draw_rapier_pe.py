"""draws a swept-hilt rapier flat in the pixel editor, after a reference photo: python3 tools/draw_rapier_pe.py -> /tmp/rapier/rap.png
The hilt is made of THIN ROUND BARS (quillons, knuckle bow, side loops, counterguard rings), each a pencil stroke; the shader turns every stroke into a tube."""
import subprocess, os, sys, math
sys.path.insert(0, os.path.dirname(__file__)); import weaponforge as wf
PE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'pe.py'); S = '/tmp/rapier/s'; os.makedirs('/tmp/rapier', exist_ok=True)
if os.path.exists(S): os.remove(S)
PPM = 440.0; CX = 104.0
LAYERS = ['back', 'mid', 'front']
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
for n in LAYERS: run('layer %s' % n)
def on(n): run('use %s' % n)
# BACK: the blade, then the far quillon and far loop (they are behind the grip and the ring)
on('back')
poly('#c0c8d0', [[0.235,-0.0135],[0.60,-0.0105],[0.95,-0.0045],[1.04,0.0],[0.95,0.0045],[0.60,0.0105],[0.235,0.0135]])
bar([[0.205,0.010],[0.208,0.080],[0.225,0.140],[0.250,0.160],[0.262,0.145]], 5)                 # far quillon (its tip may hang free: that is how a quillon ends)
bar([[0.205,0.000],[0.140,0.030],[0.090,0.045],[0.062,0.030],[0.052,0.000]], 4)                  # far loop, ends INSIDE the pommel
# MID: the grip, the pommel, the guard block and the ring with the dark opening
on('mid')
turn('#8c9096', [[0.052,0.0125],[0.08,0.0150],[0.115,0.0145],[0.150,0.0125],[0.200,0.0120]])      # the grip runs down INTO the guard block
poly('#a4a8ac', [[0.0,-0.010],[0.006,-0.017],[0.030,-0.019],[0.052,-0.014],[0.050,0.014],[0.030,0.019],[0.006,0.017],[0.0,0.010]])
poly('#606468', [[0.192,-0.020],[0.205,-0.026],[0.218,-0.020],[0.218,0.020],[0.205,0.026],[0.192,0.020]])
poly('#202020', [[0.236,-0.044],[0.262,-0.050],[0.282,-0.020],[0.282,0.025],[0.262,0.050],[0.236,0.044],[0.230,0.0]])
ring(0.255, 0.0, 0.052, 0.062, 6); ring(0.255, 0.0, 0.026, 0.032, 4)
bar([[0.255,-0.062],[0.255,0.062]], 3); bar([[0.203,0.0],[0.307,0.0]], 3)
bar([[0.205,0.0],[0.205,0.060],[0.240,0.062]], 4)                                                 # joins the ring to the guard block
# FRONT: the near quillon, the knuckle bow and the side loop pass in front of the grip
on('front')
bar([[0.205,-0.010],[0.205,-0.075],[0.182,-0.135],[0.150,-0.170],[0.138,-0.160]], 5)
bar([[0.196,-0.012],[0.155,-0.060],[0.105,-0.098],[0.060,-0.080],[0.050,-0.030],[0.050,-0.008]], 5)   # knuckle bow ends in the pommel
bar([[0.162,-0.046],[0.130,-0.100],[0.090,-0.118],[0.064,-0.090]], 4)                              # side loop: starts ON the knuckle bow, ends on it again
bar([[0.064,-0.090],[0.060,-0.080]], 4)
for n in LAYERS: run('save /tmp/rapier/%s.png %s' % (n, n))
