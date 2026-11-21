"""Split the wheel part of the Tsar outline template into its hub and the two spoke ('brim') types.
Template wheel: centre (457, 267), rim edge r=134.5, rim inner edge r=118, hoop r=95, hub r<=38.
Spoke type 1 points up (the numbers 1-4 mark its four copies, 90 degrees apart); type Z points to the lower right (the Z marks its four copies, between the others)."""
import numpy as np, os
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); T = os.path.join(HERE, 'tpl')
im = np.asarray(Image.open(os.path.join(T, 'tsar_carriage_outline.png')).convert('RGBA'))
red = (im[..., 0] > 150) & (im[..., 1] < 90) & (im[..., 2] < 90); L = (im[..., 3] > 100) & ~red
yy, xx = np.mgrid[:L.shape[0], :L.shape[1]]; CX, CY = 457, 267; r = np.hypot(xx - CX, yy - CY); a = np.degrees(np.arctan2(yy - CY, xx - CX))
def save(name, m):
    o = np.zeros(L.shape + (4,), np.uint8); o[..., 3] = (m & L) * 255; Image.fromarray(o).save(os.path.join(T, name), optimize=True); print(name, int((m & L).sum()))
save('tsar_hub.png', r <= 39)
save('tsar_spoke1.png', (r > 38) & (r < 121) & (a > -118) & (a < -62) & (xx < 475))
save('tsar_spokeZ.png', (r > 38) & (r < 121) & (a > 28) & (a < 60))
