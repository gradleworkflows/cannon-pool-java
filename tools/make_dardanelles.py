"""Dardanelles Gun (1464, cast bronze, 5.18 m, 17 t; the barrel and the chamber screw together; Fort Nelson).
The barrel is built straight from the user's sketch (tools/dardanelles_sketch.png: actual size, shape and perspective, drawn in three colours + black lines):
  main (88,137,133) = brightest surface, side (35,82,78) = middle, deep (6,40,37) = darkest (recessed slot ends).
The sketch's black lines become engraved grooves, its side/deep blocks become recesses; the cylinder is shaded by the barrel's own silhouette and every pixel
is coloured only from the three-colour ramp deep -> side -> main (no outline round the sprite).
Writes res/art/CANNON_ART_dardanelles.png; python3 tools/make_dardanelles.py"""
import numpy as np, json, os
from PIL import Image
from scipy.ndimage import binary_dilation, distance_transform_edt
from relief import blur, lit
HERE = os.path.dirname(os.path.abspath(__file__)); OUT = os.path.join(HERE, '..', 'res', 'art')
MAIN = np.array([88, 137, 133], np.float32); SIDE = np.array([35, 82, 78], np.float32); DEEP = np.array([6, 40, 37], np.float32)
PIV = 0.9; CROP = (10, 20, 928, 202); AXIS = 111; X0, X1 = 18, 920          # crop box in sketch px, the gun's axis row, muzzle and breech x

def barrel():
    a = np.array(Image.open(os.path.join(HERE, 'dardanelles_sketch.png')).convert('RGBA'))
    a = a[CROP[1]:CROP[3], CROP[0]:CROP[2]]; Hh, W = a.shape[:2]
    solid = a[..., 3] > 128; rgb = a[..., :3].astype(int)
    isc = lambda c: (rgb == np.array(c)).all(-1) & solid
    blk = isc((0, 0, 0)); sd = isc((35, 82, 78)); dp = isc((6, 40, 37))
    edge = blk & binary_dilation(~solid, iterations=3)                              # the sketch's outer outline: not engraved, just the silhouette
    line = blk & ~edge                                                              # the sketch's black lines mark where one shape ends and the next begins: they are not thick grooves in the metal
    from scipy.ndimage import label, binary_erosion
    thin = line & ~binary_erosion(line, iterations=1) | (line & ~binary_erosion(line, structure=np.ones((3, 1)))) & ~binary_erosion(line, structure=np.ones((1, 3)))   # keep only a hairline of each
    thin = line & (~binary_erosion(line, iterations=1))
    lab, n = label(solid & ~blk); size = np.bincount(lab.ravel()); xs = np.arange(W)[None, :] + CROP[0]
    strip = ((xs > 30) & (xs < 57)) | ((xs > 512) & (xs < 594)) | ((xs > 871) & (xs < 907))
    glyph = np.zeros_like(solid)
    for i in range(1, n + 1):
        if size[i] < 700 and not (strip & (lab == i)).any(): glyph |= lab == i                        # the small enclosed shapes (the engraved motifs) are shallow recesses
    # silhouette per column -> the cylinder's radius and axis there
    cy = np.zeros(W, np.float32); hh = np.zeros(W, np.float32)
    for x in range(W):
        ys = np.nonzero(solid[:, x])[0]
        if len(ys): cy[x] = (ys[0] + ys[-1]) / 2; hh[x] = (ys[-1] - ys[0]) / 2 + 0.5
    hh = np.where(hh > 0, hh, 1); dy = np.arange(Hh)[:, None] - cy[None, :]
    cyl = np.sqrt(np.clip(hh[None, :] ** 2 - dy ** 2, 0, None))
    cutm = blur(thin.astype(np.float32), 0.7) * 1.6 + blur(glyph.astype(np.float32), 1.2) * 2.6 + blur(sd.astype(np.float32), 1.0) * 2.0 + blur(dp.astype(np.float32), 1.0) * 4.0
    rng = np.random.default_rng(1464)
    grain = blur(rng.random((Hh, W)).astype(np.float32), 0.8) * 5 - 2.5                              # fine cast-bronze grain
    H = np.where(solid, cyl - cutm + grain * 0.08, 0).astype(np.float32)
    alpha = np.clip(blur(solid.astype(np.float32), 0.7) * 1.3, 0, 1)
    I = np.asarray(lit(H, np.full(H.shape + (3,), 255, np.float32), alpha, spec=0.0, amb=0.30, k=1.0, ao=0.0).convert('RGB'), np.float32)[..., 0] / 255
    t = 0.52 + 0.48 * np.clip((I - 0.40) / (0.80 - 0.40), 0, 1)                                      # lit side = main, the shaded underside = side
    t = t - 0.55 * np.clip(blur(thin.astype(np.float32), 0.6) * 1.2, 0, 1) - 0.30 * np.clip(blur(glyph.astype(np.float32), 1.0), 0, 1) * 0
    t = t + grain * 0.006
    t = np.clip(t, 0, 1)[..., None]                                                                   # ramp: deep (grooves, recess floors) .. side (shade) .. main (light)
    col = np.where(t < 0.5, DEEP + (SIDE - DEEP) * (t / 0.5), SIDE + (MAIN - SIDE) * ((t - 0.5) / 0.5))
    for m, c in ((sd, SIDE), (dp, DEEP)):                                                            # the recessed blocks keep the sketch's own colours, lightly shaded
        mm = np.clip(blur(m.astype(np.float32), 0.7), 0, 1)[..., None]; col = col * (1 - mm) + (c * (0.85 + 0.3 * t)) * mm
    img = Image.fromarray(np.dstack([np.clip(col, 0, 255), alpha * 255]).astype(np.uint8), 'RGBA')
    my = AXIS - CROP[1]; return img, dict(w=W, h=Hh, px=float(X0 - CROP[0] + PIV * (X1 - X0)), py=float(my), mx=float(X0 - CROP[0]), my=float(my), bot=float(my + 90))

if __name__ == '__main__':
    img, meta = barrel(); idx = json.load(open(os.path.join(OUT, 'index.json'))); f = 'CANNON_ART_dardanelles.png'
    img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART']['dardanelles'] = meta
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1); print(img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    bg = Image.new('RGBA', img.size, (120, 100, 80, 255)); bg.alpha_composite(img); bg.convert('RGB').quantize(64).save('/tmp/dd_b.png', optimize=True)
