from crew import *
import sys
PANTS = lambda h, s, v: (h, s, v, None, None, 0.0, 0.66)  # recolor(im, hue, sat, val, zone, smin, vmax)
def pants(h, s, v): return (h, s, v, None, 0.0, 0.95, None, 'vest', 0.08)
RECIPES = [
 ('1 old braided', 'ch2', 'b2_old',    (270, .55, .5),  (45, 1, 1),   pants(215, .25, .7), None, 6),
 ('2 red rag',     'ch4', 'b2_medium', (28, .7, 1.25),   (355, .9, 1), pants(35, .45, .85), None, 0),
 ('3 cream rag',   'ch3', 'b2_long',   (205, .8, .7),   (45, .9, 1),  pants(28, .3, .8),  None, 0),
 ('4 teal fork',   'ch7', 'b2_fork',   (350, .55, .65), (180, .8, 1), pants(40, .3, .9),  None, 8),
 ('5 vlong',       'ch0', 'b2_vlong',  (150, .5, .55),  (20, 1, .9),  pants(210, .25, .75), None, 0),
 ('6 brown point', 'ch5', 'b2_point',  (210, .5, .6),   (45, 1, 1),   pants(30, .5, .8),  None, 10),
 ('7 green short', 'ch6', 'b2_short',  (18, 1.0, .9),   (275, .7, .9), pants(35, .4, .85), None, 0),
 ('8 braid',       'ch2', 'b2_braid',  (95, .6, .65),   (355, .9, 1), pants(25, .35, .75), None, 14),
 ('9 orange fork', 'ch3', 'b2_fork2',  (215, .9, .8),   (30, 1, 1),   pants(45, .3, .9),  None, 0),
 ('10 ash vlong',  'ch4', 'b2_vlong2', (140, .6, .5),   (350, .8, .9), pants(28, .25, .7), None, 5),
]
S = 1.5; cw = 190; H = 345; out = []
for i, (name, body, head, vest, sash, pn, shirt, wn) in enumerate(RECIPES):
    P, L = build(body, head, vest, sash, None, wn, i + 1, shirt)
    for k in ('thigh_a', 'thigh_b'): P[k] = (recolor(P[k][0], *pn[:3], smin=pn[4], vmax=pn[5], sth=pn[8]), P[k][1])
    c = np.full((H, cw, 3), (92, 80, 70), np.uint8); draw(P, L, c, -433, 0); cv2.putText(c, name, (4, 14), 0, 0.45, (255, 255, 255), 1, cv2.LINE_AA); out.append(c)
rows = [np.hstack(out[:5]), np.hstack(out[5:])]
cv2.imwrite('/tmp/paint/crew10_b2.png', cv2.resize(np.vstack(rows), None, fx=S, fy=S, interpolation=cv2.INTER_CUBIC))
