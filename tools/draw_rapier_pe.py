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
poly('#a8acb0', [(364, 244), (398, 244), (398, 274), (364, 274)], sharp=True)    # the stem the ball sits on, hidden behind the handle's top
on('3_handle_soft')   # the handle ends in a CLEAN FLAT CUT across the ball (its top corners touch the ball's outline); no neck, waist or taper between them
poly('#8c9096', [(405.0, 264.0), (405.1, 265.8), (405.1, 267.5), (405.2, 269.1), (405.2, 270.7), (405.3, 272.3), (405.3, 273.9), (405.4, 275.5), (405.4, 277.2), (405.5, 278.9), (405.6, 280.8), (405.7, 282.8), (405.8, 285.0), (405.9, 287.4), (406.0, 290.0), (406.2, 292.8), (406.3, 295.6), (406.5, 298.6), (406.7, 301.7), (406.9, 304.9), (407.1, 308.2), (407.3, 311.6), (407.5, 315.2), (407.8, 318.9), (408.0, 322.8), (408.3, 326.9), (408.5, 331.1), (408.8, 335.4), (409.0, 340.0), (409.3, 344.7), (409.5, 349.7), (409.8, 354.8), (410.1, 360.1), (410.4, 365.5), (410.6, 371.1), (410.9, 376.9), (411.2, 382.7), (411.5, 388.7), (411.8, 394.8), (412.1, 401.0), (412.4, 407.3), (412.7, 413.6), (413.0, 420.0), (413.3, 426.6), (413.6, 433.4), (413.8, 440.5), (414.1, 447.7), (414.4, 455.1), (414.7, 462.5), (414.9, 470.0), (415.2, 477.5), (415.5, 484.9), (415.8, 492.3), (416.1, 499.5), (416.4, 506.6), (416.7, 513.4), (417.0, 520.0), (417.3, 526.4), (417.7, 532.7), (418.1, 539.0), (418.4, 545.2), (418.8, 551.3), (419.2, 557.3), (419.6, 563.1), (420.0, 568.9), (420.4, 574.5), (420.8, 579.9), (421.1, 585.2), (421.4, 590.3), (421.7, 595.3), (422.0, 600.0), (422.3, 604.8), (422.5, 609.3), (422.7, 613.6), (422.8, 617.6), (423.0, 621.4), (423.1, 625.1), (423.2, 628.6), (423.4, 632.1), (423.5, 635.6), (423.6, 639.1), (423.7, 642.6), (423.9, 646.2), (424.0, 650.0), (338.0, 650.0), (338.1, 646.2), (338.3, 642.6), (338.4, 639.1), (338.5, 635.6), (338.6, 632.1), (338.8, 628.6), (338.9, 625.1), (339.0, 621.4), (339.2, 617.6), (339.3, 613.6), (339.5, 609.3), (339.7, 604.8), (340.0, 600.0), (340.3, 595.3), (340.6, 590.3), (340.9, 585.2), (341.2, 579.9), (341.6, 574.5), (342.0, 568.9), (342.4, 563.1), (342.8, 557.3), (343.2, 551.3), (343.6, 545.2), (343.9, 539.0), (344.3, 532.7), (344.7, 526.4), (345.0, 520.0), (345.3, 513.4), (345.6, 506.6), (345.9, 499.5), (346.2, 492.3), (346.5, 484.9), (346.8, 477.5), (347.1, 470.0), (347.3, 462.5), (347.6, 455.1), (347.9, 447.7), (348.2, 440.5), (348.4, 433.4), (348.7, 426.6), (349.0, 420.0), (349.3, 413.6), (349.6, 407.3), (349.9, 401.0), (350.2, 394.8), (350.5, 388.7), (350.8, 382.7), (351.1, 376.9), (351.4, 371.1), (351.6, 365.5), (351.9, 360.1), (352.2, 354.8), (352.5, 349.7), (352.7, 344.7), (353.0, 340.0), (353.2, 335.4), (353.5, 331.1), (353.7, 326.9), (354.0, 322.8), (354.2, 318.9), (354.5, 315.2), (354.7, 311.6), (354.9, 308.2), (355.1, 304.9), (355.3, 301.7), (355.5, 298.6), (355.7, 295.6), (355.8, 292.8), (356.0, 290.0), (356.1, 287.4), (356.2, 285.0), (356.3, 282.8), (356.4, 280.8), (356.5, 278.9), (356.6, 277.2), (356.6, 275.5), (356.7, 273.9), (356.7, 272.3), (356.8, 270.7), (356.8, 269.1), (356.9, 267.5), (356.9, 265.8), (357.0, 264.0)], sharp=True)
on('6_quillon')
bar([(330, 962), (410, 968), (485, 962)], 5)                                                                                  # the quillon bar across the blade base
# FRONT: the round knuckle bow, from the pommel out to the side and back to the guard, and the round wire side loop across the blade
on('7_bow')
bar([(434, 190), (530, 215), (600, 265), (645, 350), (668, 450), (660, 540), (625, 600), (560, 640), (500, 665), (445, 690)], 5)      # knuckle bow
on('8_wire')
bar([(520, 668), (400, 700), (260, 722), (160, 748), (126, 795), (170, 845), (250, 900), (330, 940)], 3)                       # side wire loop: from the bow's end, across the blade, round the far side to the quillon bar
for n in LAYERS: run('save /tmp/rapier/%s.png %s' % (n, n))
