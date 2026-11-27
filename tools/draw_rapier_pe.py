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
on('3_handle_soft')   # the handle ends in a CLEAN FLAT CUT across the ball (its top corners touch the ball's outline); no neck, waist or taper between them
poly('#8c9096', [(418.0, 238.0), (418.1, 240.2), (418.1, 242.3), (418.1, 244.4), (418.2, 246.3), (418.2, 248.3), (418.2, 250.2), (418.2, 252.2), (418.3, 254.3), (418.3, 256.5), (418.3, 258.8), (418.4, 261.3), (418.4, 264.0), (418.5, 266.9), (418.5, 270.0), (418.6, 273.4), (418.7, 276.8), (418.8, 280.5), (418.9, 284.2), (419.0, 288.1), (419.1, 292.2), (419.2, 296.4), (419.3, 300.7), (419.4, 305.2), (419.5, 309.9), (419.7, 314.7), (419.8, 319.6), (419.9, 324.7), (420.0, 330.0), (420.2, 335.5), (420.3, 341.2), (420.4, 347.1), (420.6, 353.2), (420.7, 359.5), (420.9, 365.9), (421.0, 372.5), (421.2, 379.2), (421.3, 385.9), (421.5, 392.7), (421.6, 399.5), (421.8, 406.4), (421.9, 413.2), (422.0, 420.0), (422.2, 426.9), (422.3, 433.9), (422.5, 441.1), (422.6, 448.4), (422.8, 455.8), (422.9, 463.2), (423.0, 470.6), (423.2, 478.0), (423.3, 485.4), (423.5, 492.6), (423.6, 499.7), (423.8, 506.7), (423.9, 513.4), (424.0, 520.0), (424.2, 526.4), (424.3, 532.7), (424.5, 539.0), (424.6, 545.2), (424.8, 551.3), (425.0, 557.3), (425.1, 563.1), (425.3, 568.9), (425.4, 574.5), (425.5, 579.9), (425.7, 585.2), (425.8, 590.3), (425.9, 595.3), (426.0, 600.0), (426.2, 604.8), (426.2, 609.3), (426.3, 613.6), (426.4, 617.6), (426.5, 621.4), (426.6, 625.1), (426.6, 628.6), (426.7, 632.1), (426.8, 635.6), (426.8, 639.1), (426.9, 642.6), (427.0, 646.2), (427.0, 650.0), (335.0, 650.0), (335.0, 646.2), (335.1, 642.6), (335.2, 639.1), (335.2, 635.6), (335.3, 632.1), (335.4, 628.6), (335.4, 625.1), (335.5, 621.4), (335.6, 617.6), (335.7, 613.6), (335.8, 609.3), (335.8, 604.8), (336.0, 600.0), (336.1, 595.3), (336.2, 590.3), (336.3, 585.2), (336.5, 579.9), (336.6, 574.5), (336.7, 568.9), (336.9, 563.1), (337.0, 557.3), (337.2, 551.3), (337.4, 545.2), (337.5, 539.0), (337.7, 532.7), (337.8, 526.4), (338.0, 520.0), (338.1, 513.4), (338.2, 506.7), (338.4, 499.7), (338.5, 492.6), (338.7, 485.4), (338.8, 478.0), (339.0, 470.6), (339.1, 463.2), (339.2, 455.8), (339.4, 448.4), (339.5, 441.1), (339.7, 433.9), (339.8, 426.9), (340.0, 420.0), (340.1, 413.2), (340.2, 406.4), (340.4, 399.5), (340.5, 392.7), (340.7, 385.9), (340.8, 379.2), (341.0, 372.5), (341.1, 365.9), (341.3, 359.5), (341.4, 353.2), (341.6, 347.1), (341.7, 341.2), (341.8, 335.5), (342.0, 330.0), (342.1, 324.7), (342.2, 319.6), (342.3, 314.7), (342.5, 309.9), (342.6, 305.2), (342.7, 300.7), (342.8, 296.4), (342.9, 292.2), (343.0, 288.1), (343.1, 284.2), (343.2, 280.5), (343.3, 276.8), (343.4, 273.4), (343.5, 270.0), (343.5, 266.9), (343.6, 264.0), (343.6, 261.3), (343.7, 258.8), (343.7, 256.5), (343.7, 254.3), (343.8, 252.2), (343.8, 250.2), (343.8, 248.3), (343.8, 246.3), (343.9, 244.4), (343.9, 242.3), (343.9, 240.2), (344.0, 238.0)], sharp=True)
on('6_quillon')
bar([(330, 962), (410, 968), (485, 962)], 5)                                                                                  # the quillon bar across the blade base
# FRONT: the round knuckle bow, from the pommel out to the side and back to the guard, and the round wire side loop across the blade
on('7_bow')
bar([(434, 190), (530, 215), (600, 265), (645, 350), (668, 450), (660, 540), (625, 600), (560, 640), (500, 665), (445, 690)], 5)      # knuckle bow
on('8_wire')
bar([(520, 668), (400, 700), (260, 722), (160, 748), (126, 795), (170, 845), (250, 900), (330, 940)], 3)                       # side wire loop: from the bow's end, across the blade, round the far side to the quillon bar
for n in LAYERS: run('save /tmp/rapier/%s.png %s' % (n, n))
