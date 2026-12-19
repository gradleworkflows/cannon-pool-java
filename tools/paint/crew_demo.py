from crew import *
import sys
PANTS = lambda h, s, v: (h, s, v, None, None, 0.0, 0.66)  # recolor(im, hue, sat, val, zone, smin, vmax)
def pants(h, s, v): return (h, s, v, None, 0.0, 0.95, None, 'vest', 0.08)
RECIPES = [
 ('1 red lad',     'ch3', 'red_lad',       (350, .9, .75), (42, 1, 1),   pants(25, .6, .55), None, 0),
 ('2 dark heavy',  'ch0', 'dark_heavy',    (215, .25, .5), None,         pants(30, .5, .6), None, 0),
 ('3 old scar',    'ch4', 'old_scar',      (225, 1.1, .6), (30, .2, .8), pants(210, .3, .5), None, 10),
 ('4 brown rag',   'ch6', 'brown_rag',     (275, .8, .8),  (180, .9, 1), pants(35, .35, .7), None, 0),
 ('5 blond lad',   'ch7', 'blond_lad',     (30, .25, .8),  (355, 1, 1),  pants(40, .2, .75), None, 24),
 ('6 black beard', 'ch2', 'black_beard',   (150, .7, .6),  (45, 1, 1),   pants(20, .3, .45), None, 0),
 ('7 dirty red',   'ch5', 'red_rag_dirty', (18, 1.1, .95), (180, .8, 1), pants(220, .35, .55), None, 18),
 ('8 yellow rag',  'ch0', 'yellow_rag',    (95, .7, .8),   (275, .8, .9), pants(28, .45, .65), None, 0),
 ('9 grey salt',   'ch7', 'old_scar',      (350, .7, .55), None,         pants(35, .25, .5), None, 12),
 ('10 rust',       'ch3', 'dark_heavy',    (18, 1.1, .95), (355, 1, 1),  pants(200, .25, .6), None, 6),
]
S = 1.5; cw = 190; H = 335; out = []
for i, (name, body, head, vest, sash, pn, shirt, wn) in enumerate(RECIPES):
    P, L = build(body, head, vest, sash, None, wn, i + 1, shirt)
    for k in ('thigh_a', 'thigh_b'): P[k] = (recolor(P[k][0], *pn[:3], smin=pn[4], vmax=pn[5], sth=pn[8]), P[k][1])
    c = np.full((H, cw, 3), (92, 80, 70), np.uint8); draw(P, L, c, -433, 0); cv2.putText(c, name, (4, 14), 0, 0.45, (255, 255, 255), 1, cv2.LINE_AA); out.append(c)
rows = [np.hstack(out[:5]), np.hstack(out[5:])]
cv2.imwrite('/tmp/paint/crew10.png', cv2.resize(np.vstack(rows), None, fx=S, fy=S, interpolation=cv2.INTER_CUBIC))
