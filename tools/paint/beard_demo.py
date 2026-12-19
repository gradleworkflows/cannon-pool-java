import cv2, numpy as np
from headmix import *
from beard import *
GREY = [(205, 205, 200), (180, 180, 176), (155, 155, 152), (225, 225, 220), (130, 130, 128)]
BLOND = [(120, 190, 225), (95, 165, 205), (140, 205, 235), (75, 140, 185), (105, 175, 215)]
capR = [(38, 50), (46, 55), (56, 57), (62, 54)]
tiles = []
for name, kw in [('medium', dict(L=16, taper=.5, lean=.1)), ('long', dict(L=34, taper=.7)), ('forked', dict(L=38, taper=.45, fork=7, lean=.05)), ('very long', dict(L=80, taper=.8, lean=.2, wave=2))]:
    h = load('cap'); pal = sample_pal(h, BEARD['cap'], 11, 2); out, _ = long_beard(h, capR, 50, pal=pal, seed=3, **kw)
    bg = np.full((out.shape[0], out.shape[1], 3), (92, 80, 70), np.uint8); a = out[..., 3:] / 255.; f = (out[..., :3] * a + bg * (1 - a)).astype(np.uint8)
    f = np.pad(f, ((0, 200 - f.shape[0]), (0, 0), (0, 0)), constant_values=92); tiles.append(cv2.resize(f, None, fx=4, fy=4, interpolation=cv2.INTER_CUBIC))
cv2.imwrite('/tmp/paint/beards.png', np.hstack(tiles))
