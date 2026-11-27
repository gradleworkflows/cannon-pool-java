"""draws a swept-hilt rapier flat in the pixel editor, TRACED from a side view of a reference 3D model (Thingiverse 5319565, "17th century rapier" by Horror-, CC BY) rendered with a metric grid.
python3 tools/draw_rapier_pe.py -> /tmp/rapier/{back,mid,front}.png ; then  python3 tools/weaponshade.py --layers OUT.png 3 back.png mid.png front.png
What the hilt really is (from the reference): a big faceted barrel pommel on top, a slim wire-wrapped grip, ONE round knuckle bow that leaves the pommel, bulges out to the side and comes back to the guard,
two tilted side loops (a flat strap and a round wire) that circle the blade just under the guard, and a short round quillon bar across the blade base. The blade is slim, with a swollen ricasso."""
import subprocess, os, sys, math
sys.path.insert(0, os.path.dirname(__file__)); import weaponforge as wf
PE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'pe.py'); S = '/tmp/rapier/s'; os.makedirs('/tmp/rapier', exist_ok=True)
if os.path.exists(S): os.remove(S)
K = 3; PPM = 440.0 * K; CX = 104.0 * K; LAYERS = ['blade', '1_strap', '3_handle', '4_ferrule_soft', '6_quillon', '7_bow', '8_wire']   # back to front: every piece on its own layer, so each is shaded by itself
def run(c):
    r = subprocess.run(['python3', PE, S, c], capture_output=True, text=True)
    if r.returncode or 'ERROR' in r.stdout + r.stderr: print((r.stdout + r.stderr)[-600:]); raise SystemExit(1)
# reference-grid pixel (c, r) -> drawing pixel.  The grid image is 44 px per model unit, 1 unit = 8.7 mm; the axis of the blade is at c = 392
GS = 44.0; U = 0.0087
def g(c, r): return ((r - 129) / GS * U, (c - 392) / GS * U)                    # (u, v) in metres
def px(p): return CX + p[1] * PPM, 8 * K + p[0] * PPM
def pts(cr): return [g(c, r) for c, r in cr]
def poly(col, cr, n=10, sharp=False):
    sp = pts(cr) if sharp else wf.spline(pts(cr), n); run('color %s; poly %s fill' % (col, ' '.join('%.1f %.1f' % px(q) for q in sp)))
def bar(cr, b=4, col='#a4a8ac', open_=True):
    sp = wf.open_spline(pts(cr), 14) if open_ else wf.spline(pts(cr), 14); sp = list(sp) + ([] if open_ else [sp[0]])
    run('color %s; brush %d round; stroke %s' % (col, b * K, ' '.join('%.1f %.1f' % px(q) for q in sp)))
run('new %d %d' % (208 * K, 488 * K))
for n in LAYERS: run('layer %s' % n)
def on(n): run('use %s' % n)
# BACK: the blade (slim, swollen ricasso, to a needle point) and the flat strap loop that circles it
on('blade')
bl = [(0.075, -0.0088), (0.153, -0.0088), (0.153, -0.0078), (0.60, -0.0066), (0.95, -0.0030), (1.04, 0.0), (0.95, 0.0030), (0.60, 0.0066), (0.153, 0.0078), (0.153, 0.0088), (0.075, 0.0088)]
run('color #c0c8d0; poly %s fill' % ' '.join('%.1f %.1f' % px(q) for q in bl))
on('1_strap')
bar([(140, 655), (210, 630), (330, 645), (470, 690), (570, 750), (615, 830), (600, 905), (520, 940), (420, 942)], 4)             # the flat strap loop, upper edge to the right
bar([(140, 655), (128, 700), (140, 765), (225, 880), (330, 935)], 4)                                                            # ...and its far side, back to the quillon bar
# MID: pommel, neck, grip (wire wrapped), the quillon bar at the blade base
on('4_ferrule_soft')
poly('#a8acb0', [(334, 640), (442, 640), (442, 668), (334, 668)], sharp=True)    # a ferrule closing the grip's lower end
on('3_handle')   # a BALL pommel and the grip are ONE turned piece: the grip tapers a little toward the top, then turns into a ball
poly('#8c9096', [(345, 232), (417, 232), (424, 300), (427, 450), (428, 560), (428, 650), (334, 650), (334, 560), (335, 450), (338, 300)], sharp=True)    # the wire-wrapped grip, tapering up to the ball
poly('#a8acb0', [(381, 134), (387, 134), (393, 135), (399, 137), (405, 139), (410, 142), (415, 145), (420, 149), (424, 153), (428, 158), (431, 163), (434, 168), (436, 174), (438, 180), (439, 186), (439, 192), (439, 198), (438, 204), (436, 210), (434, 216), (431, 221), (428, 226), (424, 231), (420, 235), (415, 239), (410, 242), (405, 245), (399, 247), (393, 249), (387, 250), (381, 250), (375, 250), (369, 249), (363, 247), (357, 245), (352, 242), (347, 239), (342, 235), (338, 231), (334, 226), (331, 221), (328, 216), (326, 210), (324, 204), (323, 198), (323, 192), (323, 186), (324, 180), (326, 174), (328, 168), (331, 163), (334, 158), (338, 153), (342, 149), (347, 145), (352, 142), (357, 139), (363, 137), (369, 135), (375, 134)], sharp=True)    # the ball: a true sphere, smooth steel
on('6_quillon')
bar([(330, 962), (410, 968), (485, 962)], 5)                                                                                  # the quillon bar across the blade base
# FRONT: the round knuckle bow, from the pommel out to the side and back to the guard, and the round wire side loop across the blade
on('7_bow')
bar([(434, 190), (530, 215), (600, 265), (645, 350), (668, 450), (660, 540), (625, 600), (560, 640), (500, 665), (445, 690)], 5)      # knuckle bow
on('8_wire')
bar([(520, 668), (400, 700), (260, 722), (160, 748), (126, 795), (170, 845), (250, 900), (330, 940)], 3)                       # side wire loop: from the bow's end, across the blade, round the far side to the quillon bar
for n in LAYERS: run('save /tmp/rapier/%s.png %s' % (n, n))
