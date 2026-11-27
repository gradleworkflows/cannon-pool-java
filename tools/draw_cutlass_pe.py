"""draws the naval cutlass flat in the pixel editor (tools/pe.py) with weaponshade's key colours:  python3 tools/draw_cutlass_pe.py  -> /tmp/cutlass/cut.png"""
import subprocess, os, sys, numpy as np
sys.path.insert(0, os.path.dirname(__file__)); import weaponforge as wf
PE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'pe.py'); S = '/tmp/cutlass/s'; os.makedirs('/tmp/cutlass', exist_ok=True)
for f in ('/tmp/cutlass/s',): 
    if os.path.exists(f): os.remove(f)
PPM = 440.0; CX = 72.0
def run(c):
    r = subprocess.run(['python3', PE, S, c], capture_output=True, text=True)
    if r.returncode or 'ERROR' in r.stdout + r.stderr: print((r.stdout + r.stderr)[-600:]); raise SystemExit(1)
def px(p): return CX + p[1] * PPM, 8 + p[0] * PPM
def poly(col, pts, closed=True):
    sp = wf.spline(pts, 10); xy = [px(q) for q in sp]; run('color %s; poly %s fill' % (col, ' '.join('%.1f %.1f' % q for q in xy)))
def turn(col, prof):
    p = wf.open_spline(prof, 14); L = [(u, r) for u, r in p]; R = [(u, -r) for u, r in p][::-1]; xy = [px((u, v)) for u, v in L + R]; run('color %s; poly %s fill' % (col, ' '.join('%.1f %.1f' % q for q in xy)))
def stroke(col, pts, brush):
    sp = wf.open_spline(pts, 12); run('color %s; brush %d round; stroke %s' % (col, brush, ' '.join('%.1f %.1f' % px(q) for q in sp)))
run("new 144 372")
poly('#c0c8d0', [[0.17,-0.012],[0.30,-0.016],[0.50,-0.003],[0.66,0.028],[0.76,0.055],[0.745,0.052],[0.70,0.062],[0.58,0.055],[0.40,0.040],[0.25,0.030],[0.17,0.014]])
stroke('#8e98a4', [[0.22,0.004],[0.40,0.012],[0.58,0.030],[0.68,0.048]], 3)
turn('#46301e', [[0.02,0.020],[0.04,0.023],[0.10,0.022],[0.17,0.021]])
turn('#c8a040', [[0.0,0.012],[0.012,0.026],[0.03,0.030],[0.045,0.022]])
poly('#606468', [[0.150,-0.060],[0.168,-0.092],[0.200,-0.108],[0.232,-0.090],[0.240,-0.050],[0.246,0.010],[0.238,0.070],[0.215,0.104],[0.182,0.092],[0.158,0.055],[0.146,0.000]])
poly('#202020', [[0.176,-0.052],[0.196,-0.074],[0.222,-0.066],[0.232,-0.020],[0.232,0.030],[0.220,0.068],[0.200,0.076],[0.182,0.050],[0.172,0.000]])
poly('#c0c8d0', [[0.185,-0.012],[0.215,-0.012],[0.215,0.014],[0.185,0.014]])
run('save /tmp/cutlass/cut.png')
