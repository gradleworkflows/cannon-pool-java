# makes res/art/wip/mallet_template.png: 880x740 (4x) drawing canvas for the Mallet barrel, with guides (axis, pivot, muzzle, bearing line, footprint of the old bed); draw barrel and wooden bed on separate transparent layers
# run from res/art: python3 ../../tools/mallet_template.py
from PIL import Image, ImageDraw
import numpy as np
S = 4
bg = Image.new('RGBA', (220 * S, 185 * S), (222, 222, 226, 255))
d = ImageDraw.Draw(bg)
P = (119.04, 116.93); ang = np.radians(44.5); u = (-np.cos(ang), -np.sin(ang))
def pt(x, y): return (x * S, y * S)
d.line([pt(P[0] - u[0] * 40, P[1] - u[1] * 40), pt(P[0] + u[0] * 150, P[1] + u[1] * 150)], fill=(220, 40, 40, 255), width=2)   # bore axis through the pivot
d.line([pt(P[0] - 6, P[1]), pt(P[0] + 6, P[1])], fill=(0, 120, 255, 255), width=2); d.line([pt(P[0], P[1] - 6), pt(P[0], P[1] + 6)], fill=(0, 120, 255, 255), width=2)  # pivot
d.line([pt(0, 120), pt(220, 120)], fill=(0, 160, 80, 255), width=1)                                                         # bearing top
M = (P[0] + u[0] * 133, P[1] + u[1] * 133); d.ellipse([pt(M[0] - 2, M[1] - 2), pt(M[0] + 2, M[1] + 2)], outline=(220, 40, 40, 255), width=2)  # muzzle point
d.rectangle([pt(5, 127), pt(190, 185)], outline=(150, 110, 70, 255), width=1)   # footprint of the old bed (x 5..190, top y 127, floor y 185)
d.rectangle([pt(0, 0), pt(219.5, 184.5)], outline=(120, 120, 130, 255), width=1)
bg.convert('RGB').save('wip/mallet_template.png', optimize=True)
print('ok')
