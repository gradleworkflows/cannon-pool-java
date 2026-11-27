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
poly('#8c9096', [(411.0, 251.0), (411.1, 252.6), (411.1, 254.2), (411.2, 255.6), (411.3, 257.0), (411.3, 258.3), (411.4, 259.7), (411.4, 261.1), (411.5, 262.5), (411.6, 264.1), (411.6, 265.9), (411.7, 267.8), (411.8, 269.9), (411.9, 272.3), (412.0, 275.0), (412.1, 277.9), (412.2, 280.9), (412.3, 284.1), (412.5, 287.4), (412.6, 290.9), (412.7, 294.6), (412.9, 298.4), (413.0, 302.4), (413.2, 306.5), (413.3, 310.8), (413.5, 315.3), (413.7, 320.0), (413.8, 324.9), (414.0, 330.0), (414.2, 335.3), (414.4, 340.9), (414.6, 346.8), (414.8, 352.9), (415.0, 359.1), (415.2, 365.6), (415.4, 372.2), (415.7, 378.9), (415.9, 385.7), (416.1, 392.5), (416.3, 399.4), (416.6, 406.3), (416.8, 413.2), (417.0, 420.0), (417.2, 426.9), (417.4, 433.9), (417.6, 441.1), (417.8, 448.4), (418.0, 455.8), (418.2, 463.2), (418.4, 470.6), (418.6, 478.0), (418.8, 485.4), (419.0, 492.6), (419.2, 499.7), (419.5, 506.7), (419.7, 513.4), (420.0, 520.0), (420.3, 526.4), (420.6, 532.7), (421.0, 539.0), (421.4, 545.2), (421.8, 551.3), (422.2, 557.3), (422.6, 563.1), (423.0, 568.9), (423.4, 574.5), (423.7, 579.9), (424.1, 585.2), (424.4, 590.3), (424.7, 595.3), (425.0, 600.0), (425.3, 604.8), (425.5, 609.3), (425.7, 613.6), (425.8, 617.6), (426.0, 621.4), (426.1, 625.1), (426.2, 628.6), (426.4, 632.1), (426.5, 635.6), (426.6, 639.1), (426.7, 642.6), (426.9, 646.2), (427.0, 650.0), (335.0, 650.0), (335.1, 646.2), (335.3, 642.6), (335.4, 639.1), (335.5, 635.6), (335.6, 632.1), (335.8, 628.6), (335.9, 625.1), (336.0, 621.4), (336.2, 617.6), (336.3, 613.6), (336.5, 609.3), (336.7, 604.8), (337.0, 600.0), (337.3, 595.3), (337.6, 590.3), (337.9, 585.2), (338.3, 579.9), (338.6, 574.5), (339.0, 568.9), (339.4, 563.1), (339.8, 557.3), (340.2, 551.3), (340.6, 545.2), (341.0, 539.0), (341.4, 532.7), (341.7, 526.4), (342.0, 520.0), (342.3, 513.4), (342.5, 506.7), (342.8, 499.7), (343.0, 492.6), (343.2, 485.4), (343.4, 478.0), (343.6, 470.6), (343.8, 463.2), (344.0, 455.8), (344.2, 448.4), (344.4, 441.1), (344.6, 433.9), (344.8, 426.9), (345.0, 420.0), (345.2, 413.2), (345.4, 406.3), (345.7, 399.4), (345.9, 392.5), (346.1, 385.7), (346.3, 378.9), (346.6, 372.2), (346.8, 365.6), (347.0, 359.1), (347.2, 352.9), (347.4, 346.8), (347.6, 340.9), (347.8, 335.3), (348.0, 330.0), (348.2, 324.9), (348.3, 320.0), (348.5, 315.3), (348.7, 310.8), (348.8, 306.5), (349.0, 302.4), (349.1, 298.4), (349.3, 294.6), (349.4, 290.9), (349.5, 287.4), (349.7, 284.1), (349.8, 280.9), (349.9, 277.9), (350.0, 275.0), (350.1, 272.3), (350.2, 269.9), (350.3, 267.8), (350.4, 265.9), (350.4, 264.1), (350.5, 262.5), (350.6, 261.1), (350.6, 259.7), (350.7, 258.3), (350.7, 257.0), (350.8, 255.6), (350.9, 254.2), (350.9, 252.6), (351.0, 251.0)], sharp=True)
on('6_quillon')
bar([(330, 962), (410, 968), (485, 962)], 5)                                                                                  # the quillon bar across the blade base
# FRONT: the round knuckle bow, from the pommel out to the side and back to the guard, and the round wire side loop across the blade
on('7_bow')
bar([(434, 190), (530, 215), (600, 265), (645, 350), (668, 450), (660, 540), (625, 600), (560, 640), (500, 665), (445, 690)], 5)      # knuckle bow
on('8_wire')
bar([(520, 668), (400, 700), (260, 722), (160, 748), (126, 795), (170, 845), (250, 900), (330, 940)], 3)                       # side wire loop: from the bow's end, across the blade, round the far side to the quillon bar
for n in LAYERS: run('save /tmp/rapier/%s.png %s' % (n, n))
