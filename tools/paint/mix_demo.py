import numpy as np, cv2, os
from headmix import *
os.makedirs('/tmp/paint/heads', exist_ok=True)
V = []
def add(name, im): V.append((name, im)); cv2.imwrite('/tmp/paint/heads/%s.png' % name, im)
# a long-faced, pale, red-haired lad from ch3
h = load('ch3'); h = warp(h, [(80, 40, 10, 3, 1), (70, 56, 9, 0, 3), (60, 50, 12, -1, 2)]); h = tone(h, 'ch3', 14, -3); h = hair_color(h, 'ch3', (40, 80, 150), 0.95); add('red_lad', h)
# a dark, heavy-jawed man from ch0 with grey stubble
h = load('ch0'); h = warp(h, [(72, 55, 12, 1, 4), (62, 45, 14, 2, 0), (76, 36, 7, 3, 2)]); h = tone(h, 'ch0', -22, 6); h = hair_color(h, 'ch0', (28, 30, 34), 0.9); h = grey(h, BEARD['ch0'], 0.55, 20); add('dark_heavy', h)
# a grey old salt with a scar, from ch4 with a green rag
h = load('ch4'); h = recolor_cloth(h, 125, 1.0, 0.9, 0.35); h = warp(h, [(78, 38, 8, 3, 1), (66, 28, 9, 1, 2)]); h = scar(h, [(60, 22), (64, 30), (69, 40), (72, 50)], 1.0); h = tone(h, 'ch4', -8, 5); add('old_scar', h)
# a boy with a brown rag (ch6 recoloured)
h = load('ch6'); h = recolor_cloth(h, 28, 0.7, 0.8, 0.3); h = tone(h, 'ch6', -10, 4); add('brown_rag', h)
# a fair man with a red rag (ch7 face, ch2 rag colour?) 
h = load('ch7'); h = warp(h, [(78, 41, 7, 2, -1), (66, 58, 9, -1, 3)]); h = tone(h, 'ch7', 18, -2); h = hair_color(h, 'ch7', (60, 120, 170), 0.9); add('blond_lad', h)
# a bearded man: cap's beard dyed black, bandana red
h = load('cap'); h = hair_color(h, 'cap', (24, 24, 28), 0.85, BEARD['cap']); h = tone(h, 'cap', -14, 8); add('black_beard', h)
# ch5 with a blue rag turned red and sun-burnt
h = load('ch5'); h = recolor_cloth(h, 357, 1.0, 1.0, 0.5); h = tone(h, 'ch5', 6, 10); h = dirt(h, 0.45, 4); add('red_rag_dirty', h)
# ch2 with a yellow rag
h = load('ch2'); h = recolor_cloth(h, 46, 1.0, 1.1, 0.5); h = tone(h, 'ch2', -4, 3); add('yellow_rag', h)
# the originals for reference
names = ['cap', 'ch0', 'ch2', 'ch3', 'ch4', 'ch5', 'ch6', 'ch7']
S = 3; cols = 4; cw, chh = 100, 84
def tile(name, im, x, y, sheet):
    a = im[..., 3:4] / 255.0; rgb = (im[..., :3] * a + np.array((92, 80, 70)) * (1 - a)).astype(np.uint8); rgb = cv2.resize(rgb, None, fx=S, fy=S, interpolation=cv2.INTER_CUBIC)
    sheet[y * S:y * S + rgb.shape[0], x * S:x * S + rgb.shape[1]] = rgb; cv2.putText(sheet, name, (x * S + 4, y * S + 14), cv2.FONT_HERSHEY_SIMPLEX, 0.45, (255, 255, 255), 1, cv2.LINE_AA)
rows = 2 + 1; sheet = np.zeros((rows * chh * S, cols * cw * S, 3), np.uint8); sheet[:] = (92, 80, 70)
for k, (n, im) in enumerate(V): tile(n, im, (k % cols) * cw, (k // cols) * chh, sheet)
for k, n in enumerate(['ch3', 'ch0', 'ch4', 'ch6']): tile('orig ' + n, load(n), k * cw, 2 * chh, sheet)
cv2.imwrite('/tmp/paint/heads_variants.png', sheet); print(sheet.shape)
