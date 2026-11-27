"""draws a swept-hilt rapier flat in the pixel editor, TRACED from a side view of a reference 3D model (Thingiverse 5319565, "17th century rapier" by Horror-, CC BY) rendered with a metric grid.
python3 tools/draw_rapier_pe.py -> /tmp/rapier/{back,mid,front}.png ; then  python3 tools/weaponshade.py --layers OUT.png 3 back.png mid.png front.png
What the hilt really is (from the reference): a big faceted barrel pommel on top, a slim wire-wrapped grip, ONE round knuckle bow that leaves the pommel, bulges out to the side and comes back to the guard,
two tilted side loops (a flat strap and a round wire) that circle the blade just under the guard, and a short round quillon bar across the blade base. The blade is slim, with a swollen ricasso."""
import subprocess, os, sys, math
sys.path.insert(0, os.path.dirname(__file__)); import weaponforge as wf
PE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'pe.py'); S = '/tmp/rapier/s'; os.makedirs('/tmp/rapier', exist_ok=True)
if os.path.exists(S): os.remove(S)
K = 3; PPM = 440.0 * K; CX = 104.0 * K; LAYERS = ['blade', '1_strap', '2_pommel', '3_handle_soft', '4_ferrule_soft', '6_quillon', '7_bow', '8_wire']   # back to front: every piece on its own layer, so each is shaded by itself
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
on('2_pommel')   # a plain BALL, drawn first so it lies behind the handle in z
poly('#a8acb0', [(381.0, 140.0), (384.9, 140.1), (388.8, 140.5), (392.6, 141.2), (396.4, 142.2), (400.2, 143.4), (403.8, 144.8), (407.3, 146.6), (410.7, 148.5), (413.9, 150.7), (417.0, 153.1), (419.9, 155.7), (422.6, 158.5), (425.1, 161.5), (427.4, 164.7), (429.5, 168.0), (431.3, 171.5), (432.9, 175.0), (434.3, 178.7), (435.3, 182.5), (436.1, 186.3), (436.7, 190.1), (437.0, 194.0), (437.0, 198.0), (436.7, 201.9), (436.1, 205.7), (435.3, 209.5), (434.3, 213.3), (432.9, 217.0), (431.3, 220.5), (429.5, 224.0), (427.4, 227.3), (425.1, 230.5), (422.6, 233.5), (419.9, 236.3), (417.0, 238.9), (413.9, 241.3), (410.7, 243.5), (407.3, 245.4), (403.8, 247.2), (400.2, 248.6), (396.4, 249.8), (392.6, 250.8), (388.8, 251.5), (384.9, 251.9), (381.0, 252.0), (377.1, 251.9), (373.2, 251.5), (369.4, 250.8), (365.6, 249.8), (361.8, 248.6), (358.2, 247.2), (354.7, 245.4), (351.3, 243.5), (348.1, 241.3), (345.0, 238.9), (342.1, 236.3), (339.4, 233.5), (336.9, 230.5), (334.6, 227.3), (332.5, 224.0), (330.7, 220.5), (329.1, 217.0), (327.7, 213.3), (326.7, 209.5), (325.9, 205.7), (325.3, 201.9), (325.0, 198.0), (325.0, 194.0), (325.3, 190.1), (325.9, 186.3), (326.7, 182.5), (327.7, 178.7), (329.1, 175.0), (330.7, 171.5), (332.5, 168.0), (334.6, 164.7), (336.9, 161.5), (339.4, 158.5), (342.1, 155.7), (345.0, 153.1), (348.1, 150.7), (351.3, 148.5), (354.7, 146.6), (358.2, 144.8), (361.8, 143.4), (365.6, 142.2), (369.4, 141.2), (373.2, 140.5), (377.1, 140.1)], sharp=True)
poly('#a8acb0', [(364, 244), (398, 244), (398, 294), (364, 294)], sharp=True)    # the stem the ball sits on, hidden behind the handle's top
on('3_handle_soft')   # the handle ends in a CLEAN FLAT CUT across the ball (its top corners touch the ball's outline); no neck, waist or taper between them
poly('#8c9096', [(405.0, 284.0), (405.1, 285.5), (405.1, 287.0), (405.2, 288.3), (405.2, 289.6), (405.3, 291.0), (405.3, 292.3), (405.4, 293.6), (405.4, 295.0), (405.5, 296.5), (405.6, 298.1), (405.7, 299.8), (405.8, 301.7), (405.9, 303.8), (406.0, 306.0), (406.2, 308.4), (406.3, 310.8), (406.5, 313.4), (406.7, 316.0), (406.9, 318.7), (407.1, 321.5), (407.3, 324.5), (407.5, 327.6), (407.8, 330.9), (408.0, 334.3), (408.3, 337.9), (408.5, 341.7), (408.8, 345.8), (409.0, 350.0), (409.3, 354.5), (409.5, 359.2), (409.8, 364.1), (410.1, 369.3), (410.4, 374.6), (410.6, 380.1), (410.9, 385.8), (411.2, 391.5), (411.5, 397.4), (411.8, 403.4), (412.1, 409.5), (412.4, 415.6), (412.7, 421.8), (413.0, 428.0), (413.3, 434.3), (413.6, 440.9), (413.8, 447.7), (414.1, 454.6), (414.4, 461.7), (414.7, 468.8), (414.9, 476.0), (415.2, 483.2), (415.5, 490.3), (415.8, 497.4), (416.1, 504.3), (416.4, 511.1), (416.7, 517.7), (417.0, 524.0), (417.3, 530.2), (417.7, 536.3), (418.1, 542.4), (418.4, 548.5), (418.8, 554.4), (419.2, 560.3), (419.6, 566.0), (420.0, 571.6), (420.4, 577.1), (420.8, 582.4), (421.1, 587.6), (421.4, 592.6), (421.7, 597.4), (422.0, 602.0), (422.3, 606.7), (422.5, 611.0), (422.7, 615.1), (422.8, 619.0), (423.0, 622.6), (423.1, 626.2), (423.2, 629.6), (423.4, 632.9), (423.5, 636.2), (423.6, 639.5), (423.7, 642.9), (423.9, 646.4), (424.0, 650.0), (338.0, 650.0), (338.1, 646.4), (338.3, 642.9), (338.4, 639.5), (338.5, 636.2), (338.6, 632.9), (338.8, 629.6), (338.9, 626.2), (339.0, 622.6), (339.2, 619.0), (339.3, 615.1), (339.5, 611.0), (339.7, 606.7), (340.0, 602.0), (340.3, 597.4), (340.6, 592.6), (340.9, 587.6), (341.2, 582.4), (341.6, 577.1), (342.0, 571.6), (342.4, 566.0), (342.8, 560.3), (343.2, 554.4), (343.6, 548.5), (343.9, 542.4), (344.3, 536.3), (344.7, 530.2), (345.0, 524.0), (345.3, 517.7), (345.6, 511.1), (345.9, 504.3), (346.2, 497.4), (346.5, 490.3), (346.8, 483.2), (347.1, 476.0), (347.3, 468.8), (347.6, 461.7), (347.9, 454.6), (348.2, 447.7), (348.4, 440.9), (348.7, 434.3), (349.0, 428.0), (349.3, 421.8), (349.6, 415.6), (349.9, 409.5), (350.2, 403.4), (350.5, 397.4), (350.8, 391.5), (351.1, 385.8), (351.4, 380.1), (351.6, 374.6), (351.9, 369.3), (352.2, 364.1), (352.5, 359.2), (352.7, 354.5), (353.0, 350.0), (353.2, 345.8), (353.5, 341.7), (353.7, 337.9), (354.0, 334.3), (354.2, 330.9), (354.5, 327.6), (354.7, 324.5), (354.9, 321.5), (355.1, 318.7), (355.3, 316.0), (355.5, 313.4), (355.7, 310.8), (355.8, 308.4), (356.0, 306.0), (356.1, 303.8), (356.2, 301.7), (356.3, 299.8), (356.4, 298.1), (356.5, 296.5), (356.6, 295.0), (356.6, 293.6), (356.7, 292.3), (356.7, 291.0), (356.8, 289.6), (356.8, 288.3), (356.9, 287.0), (356.9, 285.5), (357.0, 284.0)], sharp=True)
on('6_quillon')
bar([(330, 962), (410, 968), (485, 962)], 5)                                                                                  # the quillon bar across the blade base
# FRONT: the round knuckle bow, from the pommel out to the side and back to the guard, and the round wire side loop across the blade
on('7_bow')
bar([(434, 190), (530, 215), (600, 265), (645, 350), (668, 450), (660, 540), (625, 600), (560, 640), (500, 665), (445, 690)], 5)      # knuckle bow
on('8_wire')
bar([(520, 668), (400, 700), (260, 722), (160, 748), (126, 795), (170, 845), (250, 900), (330, 940)], 3)                       # side wire loop: from the bow's end, across the blade, round the far side to the quillon bar
for n in LAYERS: run('save /tmp/rapier/%s.png %s' % (n, n))
