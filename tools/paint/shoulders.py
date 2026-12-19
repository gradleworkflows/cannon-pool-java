import cv2, numpy as np
from crew import *
import crew_demo, crew_demo2, legend_crew as LC
def fig_demo(rec, i):
    name, body, head, vest, sash, pn, shirt, wn = rec
    P, L = build(body, head, vest, sash, None, wn, i + 1, shirt)
    for k in ('thigh_a', 'thigh_b'): P[k] = (recolor(P[k][0], *pn[:3], smin=pn[4], vmax=pn[5], sth=pn[8]), P[k][1])
    return name, body, P, L
figs = [fig_demo(r, i) for i, r in enumerate(crew_demo.RECIPES)] + [fig_demo(r, i) for i, r in enumerate(crew_demo2.RECIPES)]
LC.make_heads()
P, L = LC.fig('ch4', 'b2_legend', (0, 0, .26, 0.0), (355, 1.1, .8, .5), (210, .2, .5), 6, 1, 1.2); figs.append(('LEGEND', 'ch4', P, L))
for i, (n, body, head, vest, sash, pn, wn) in enumerate(LC.CREW):
    P, L = LC.fig(body, head, vest, sash, pn, wn, i + 2, 1.11); figs.append(('crew' + n, body, P, L))
T = []
for name, body, P, L in figs:
    c = np.full((220, 160, 3), (92, 80, 70), np.uint8); draw(P, L, c, -433, 0)
    crop = c[70:170, 10:110].copy(); crop = cv2.resize(crop, None, fx=3, fy=3, interpolation=cv2.INTER_CUBIC)
    cv2.putText(crop, name, (4, 14), 0, .45, (255, 255, 255), 1, cv2.LINE_AA); T.append(crop)
rows = [np.hstack(T[i:i + 5]) for i in range(0, len(T), 5)]
w = rows[0].shape[1]; rows = [np.pad(r, ((0, 0), (0, w - r.shape[1]), (0, 0))) for r in rows]
for k in range(0, len(rows), 3): cv2.imwrite('/tmp/paint/shoulders_%d.png' % (k // 3), np.vstack(rows[k:k + 3]))
print(len(figs), 'figures')
