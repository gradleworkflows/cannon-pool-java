import cv2, numpy as np
from headmix import *
from beard import *
capR = [(38, 50), (46, 55), (56, 57), (62, 54)]
h = load('cap'); pal = sample_pal(h, BEARD['cap'], 12, 2, smax=0.25)
def extra(lay, al, P, rng):
    plait(lay, al, P, rng, 49.5, 86, 50, 6.4, pal, [0.03, 0.34, 0.66, 0.97], sway=1.0, lean=0.08)
    plait(lay, al, P, rng, 57.5, 84, 38, 5.6, pal, [0.04, 0.48, 0.93], sway=-0.8, lean=0.1)
out, _ = long_beard(h, capR, 52, L=40, taper=0.55, lean=0.05, pal=pal, seed=5, wave=1.5, canvas_L=150, extra=extra)
bg = np.full(out.shape[:2] + (3,), (92, 80, 70), np.uint8); a = out[..., 3:] / 255.
f = (out[..., :3] * a + bg * (1 - a)).astype(np.uint8); cv2.imwrite('/tmp/paint/oldman.png', cv2.resize(f, None, fx=5, fy=5, interpolation=cv2.INTER_CUBIC)); print(out.shape)
