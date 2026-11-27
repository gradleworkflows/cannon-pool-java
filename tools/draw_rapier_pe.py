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
on('2_pommel')   # the ball sits BEHIND (lower in z than) the handle, which is seated in front of its lower part
poly('#a8acb0', [(381, 140), (387, 140), (393, 141), (398, 143), (404, 145), (409, 148), (414, 151), (418, 154), (423, 159), (426, 163), (429, 168), (432, 173), (434, 179), (436, 184), (437, 190), (437, 196), (437, 202), (436, 208), (434, 213), (432, 219), (429, 224), (426, 229), (423, 233), (418, 238), (414, 241), (409, 244), (404, 247), (398, 249), (393, 251), (387, 252), (381, 252), (375, 252), (369, 251), (364, 249), (358, 247), (353, 244), (348, 241), (344, 238), (339, 233), (336, 229), (333, 224), (330, 219), (328, 213), (326, 208), (325, 202), (325, 196), (325, 190), (326, 184), (328, 179), (330, 173), (333, 168), (336, 163), (339, 159), (344, 154), (348, 151), (353, 148), (358, 145), (364, 143), (369, 141), (375, 140)], sharp=True)
on('3_handle_soft')   # the handle: a long taper in to a waist that overlaps the ball's underside
poly('#8c9096', [(401, 240), (401, 241), (401, 242), (401, 242), (401, 243), (401, 244), (401, 245), (401, 246), (401, 247), (401, 247), (401, 248), (401, 249), (401, 250), (401, 251), (401, 252), (401, 253), (401, 254), (401, 255), (401, 256), (401, 257), (401, 258), (401, 259), (401, 260), (401, 261), (401, 262), (402, 263), (402, 265), (402, 266), (402, 268), (402, 270), (402, 272), (403, 273), (403, 275), (403, 278), (403, 280), (404, 282), (404, 284), (404, 287), (405, 289), (405, 292), (405, 294), (406, 297), (406, 300), (406, 303), (407, 306), (407, 309), (407, 313), (408, 316), (408, 320), (408, 323), (409, 327), (409, 331), (409, 334), (410, 338), (410, 342), (411, 346), (411, 350), (411, 354), (412, 358), (412, 362), (413, 366), (413, 370), (414, 374), (414, 379), (414, 383), (415, 387), (415, 392), (416, 396), (416, 401), (417, 405), (417, 410), (417, 415), (418, 419), (418, 424), (419, 429), (419, 434), (419, 439), (420, 444), (420, 449), (420, 454), (421, 459), (421, 464), (421, 469), (422, 475), (422, 480), (422, 485), (423, 491), (423, 497), (423, 503), (424, 509), (424, 515), (424, 521), (424, 527), (425, 532), (425, 538), (425, 544), (426, 550), (426, 555), (426, 560), (426, 565), (426, 570), (427, 575), (427, 579), (427, 584), (427, 589), (427, 593), (427, 597), (428, 602), (428, 606), (428, 609), (428, 613), (428, 617), (428, 620), (428, 623), (428, 626), (428, 629), (428, 631), (428, 634), (428, 636), (428, 638), (428, 640), (428, 642), (428, 644), (428, 646), (428, 648), (428, 650), (334, 650), (334, 648), (334, 646), (334, 644), (334, 642), (334, 640), (334, 638), (334, 636), (334, 634), (334, 631), (334, 629), (334, 626), (334, 623), (334, 620), (334, 617), (334, 613), (334, 609), (334, 606), (334, 602), (335, 597), (335, 593), (335, 589), (335, 584), (335, 579), (335, 575), (336, 570), (336, 565), (336, 560), (336, 555), (336, 550), (337, 544), (337, 538), (337, 532), (338, 527), (338, 521), (338, 515), (338, 509), (339, 503), (339, 497), (339, 491), (340, 485), (340, 480), (340, 475), (341, 469), (341, 464), (341, 459), (342, 454), (342, 449), (342, 444), (343, 439), (343, 434), (343, 429), (344, 424), (344, 419), (345, 415), (345, 410), (345, 405), (346, 401), (346, 396), (347, 392), (347, 387), (348, 383), (348, 379), (348, 374), (349, 370), (349, 366), (350, 362), (350, 358), (351, 354), (351, 350), (351, 346), (352, 342), (352, 338), (353, 334), (353, 331), (353, 327), (354, 323), (354, 320), (354, 316), (355, 313), (355, 309), (355, 306), (356, 303), (356, 300), (356, 297), (357, 294), (357, 292), (357, 289), (358, 287), (358, 284), (358, 282), (359, 280), (359, 278), (359, 275), (359, 273), (360, 272), (360, 270), (360, 268), (360, 266), (360, 265), (360, 263), (361, 262), (361, 261), (361, 260), (361, 259), (361, 258), (361, 257), (361, 256), (361, 255), (361, 254), (361, 253), (361, 252), (361, 251), (361, 250), (361, 249), (361, 248), (361, 247), (361, 247), (361, 246), (361, 245), (361, 244), (361, 243), (361, 242), (361, 242), (361, 241), (361, 240)], sharp=True)
on('6_quillon')
bar([(330, 962), (410, 968), (485, 962)], 5)                                                                                  # the quillon bar across the blade base
# FRONT: the round knuckle bow, from the pommel out to the side and back to the guard, and the round wire side loop across the blade
on('7_bow')
bar([(434, 190), (530, 215), (600, 265), (645, 350), (668, 450), (660, 540), (625, 600), (560, 640), (500, 665), (445, 690)], 5)      # knuckle bow
on('8_wire')
bar([(520, 668), (400, 700), (260, 722), (160, 748), (126, 795), (170, 845), (250, 900), (330, 940)], 3)                       # side wire loop: from the bow's end, across the blade, round the far side to the quillon bar
for n in LAYERS: run('save /tmp/rapier/%s.png %s' % (n, n))
