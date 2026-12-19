import cv2, numpy as np
from bodymix import *
L = lambda i: cv2.imread(f'../../res/art/chars/{i}/p_torso.png', -1)
v = [('wine/gold', recolor(recolor(L('ch3'), 350, 0.9, 0.75), 42, 1.0, 1.0, (0.72, 1), 0.5)),
     ('black/red', recolor(recolor(L('ch4'), 215, 0.25, 0.45), 355, 1.1, 1.0, (0.72, 1))),
     ('dark green', wear(recolor(L('ch3'), 140, 0.8, 0.8), 18, 2)),
     ('rust/teal', recolor(recolor(L('ch0'), 18, 1.1, 0.95), 180, 0.9, 1.0, (0.72, 1))),
     ('grey rag', wear(recolor(L('ch7'), 30, 0.25, 0.8), 24, 3)),
     ('purple', recolor(L('ch6'), 275, 0.8, 0.8)),
     ('red shirt', dye_shirt(recolor(L('ch2'), 22, 1.0, 1.1), (60, 70, 190), 0.6)),
     ('navy', wear(recolor(L('ch4'), 225, 1.1, 0.6), 10, 5))]
tiles = []
for n, im in v:
    bg = np.full((150, 100, 3), (80, 70, 60), np.uint8); h, w = im.shape[:2]; a = im[..., 3:] / 255.
    bg[:h, :w] = (im[..., :3] * a + bg[:h, :w] * (1 - a)).astype(np.uint8); cv2.putText(bg, n, (2, 144), 0, 0.33, (255, 255, 255), 1); tiles.append(bg)
cv2.imwrite('/tmp/paint/bodies.png', cv2.resize(np.hstack(tiles), None, fx=2, fy=2, interpolation=cv2.INTER_NEAREST))
