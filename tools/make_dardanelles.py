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
    from scipy.ndimage import label, binary_erosion, find_objects, gaussian_filter
    a = np.array(Image.open(os.path.join(HERE, 'dardanelles_sketch.png')).convert('RGBA'))
    a = a[CROP[1]:CROP[3], CROP[0]:CROP[2]]; Hh, W = a.shape[:2]
    solid = a[..., 3] > 128; rgb = a[..., :3].astype(int)
    isc = lambda c: (rgb == np.array(c)).all(-1) & solid
    blk = isc((0, 0, 0)); sd = isc((35, 82, 78)); dp = isc((6, 40, 37))
    edge = blk & binary_dilation(~solid, iterations=3); line = blk & ~edge; solid = solid & ~edge; thin = line & ~binary_erosion(line, iterations=1)
    # ONLY THE SHAPES are taken from the sketch: silhouette, hoops/rings (the narrow tall shapes between double lines -> raised bands), recessed motifs and slots; the colours and lines are not
    lab, n = label(solid & ~blk); xs = np.arange(W)[None, :] + CROP[0]
    strip = ((xs > 30) & (xs < 57)) | ((xs > 512) & (xs < 594)) | ((xs > 871) & (xs < 907))
    ridge = np.zeros_like(solid); glyph = np.zeros_like(solid)
    for i, sl in enumerate(find_objects(lab), 1):
        if sl is None: continue
        hgt = sl[0].stop - sl[0].start; wid = sl[1].stop - sl[1].start; m = lab == i; area = m.sum()
        if area > 6000: continue                                                                    # the big body shapes
        if hgt > 70 and wid < 16: ridge |= m                                                         # a hoop: a band between a pair of lines
        elif area < 700 and not (strip & m).any(): glyph |= m                                        # an engraved motif
    l2, n2 = label(line, structure=np.ones((3, 3))); hoopl = np.zeros_like(solid)
    for i, sl in enumerate(find_objects(l2), 1):
        if sl is not None and sl[0].stop - sl[0].start > 50: hoopl |= (l2 == i)                       # the long curved lines of the sketch are the hoops: each is a rib that follows its own arc
    from scipy.ndimage import binary_closing, binary_fill_holes
    band = ((xs >= 458) & (xs <= 489)) | ((xs >= 681) & (xs <= 719))                                                       # the arrow and spike bands: their outlines touch the hoop lines beside them, so cut them out by position
    gl = line & band; hoopl &= ~band
    for i, sl in enumerate(find_objects(l2), 1):
        if sl is not None and sl[0].stop - sl[0].start <= 50 and not (strip & (l2 == i)).any(): gl |= (l2 == i)         # the outlines of the small motifs
    fl = binary_fill_holes(gl) & ~gl; lf, nf = label(fl); sz = np.bincount(lf.ravel()); fl &= (sz[lf] < 900) & (sz[lf] > 4)        # only the small closed outlines are filled in
    glyph |= fl                                                                                                            # beside the collar the motifs are engraved exactly like those at the ends: the whole shape cut in, outline not raised
    hoopl &= ~(((xs >= 508) & (xs <= 540)) | ((xs >= 564) & (xs <= 596)))                                                 # the collar slot columns work like the flange barcode strips: slots only, no ribs
    cy = np.zeros(W, np.float32); hh = np.ones(W, np.float32)
    for x in range(W):
        ys = np.nonzero(solid[:, x])[0]
        if len(ys): cy[x] = (ys[0] + ys[-1]) / 2; hh[x] = (ys[-1] - ys[0]) / 2 + 0.5
    from scipy.ndimage import median_filter
    hh = np.where(hh > 1.5, median_filter(hh, size=13, mode='nearest'), hh); cy = np.where(hh > 1.5, median_filter(cy, size=13, mode='nearest'), cy)     # kills one-pixel notches in the sketch's outline
    w_ = (hh > 1.5).astype(np.float32); hh = gaussian_filter(hh * w_, 5) / np.maximum(gaussian_filter(w_, 5), 1e-3); cy = gaussian_filter(cy * w_, 5) / np.maximum(gaussian_filter(w_, 5), 1e-3)    # the silhouette steps one pixel at a time: smooth it or every step shows as a straight vertical line
    hh = np.where(w_ > 0, np.maximum(hh, 1), 1)
    dy = np.arange(Hh)[:, None] - cy[None, :]; cyl = np.sqrt(np.clip(hh[None, :] ** 2 - dy ** 2, 0, None))
    F = lambda m, r: blur(m.astype(np.float32), r)
    rng = np.random.default_rng(1464)
    H = cyl + F(ridge, 1.5) * 2.5 + F(hoopl, 1.6) * 5.5 - F(glyph, 1.0) * 3.0 - F(sd, 0.9) * 2.5 - F(dp, 0.9) * 5.0
    H = H + (blur(rng.random((Hh, W)), 0.7) - 0.5) * 0.9 + (blur(rng.random((Hh, W)), 3.0) - 0.5) * 2.2    # cast surface: fine pitting and a slight hammered waver
    H = np.where(solid, H, 0).astype(np.float32); alpha = np.clip(blur(solid.astype(np.float32), 0.7) * 1.3, 0, 1)
    # patina: verdigris over bronze. big soft patches, rain streaks running down, copper showing at the worn high edges, dark in the hollows
    def nz(sy, sx, amp=1.0):
        n = rng.random((Hh // sy + 2, W // sx + 2)).astype(np.float32); return np.asarray(Image.fromarray(n, 'F').resize((W, Hh), Image.BICUBIC)) * amp
    patch = nz(24, 30) * 0.5 + nz(9, 11) * 0.3 + nz(3, 3) * 0.2
    mix = np.clip(0.5 + (patch - 0.5) * 0.9, 0, 1)[..., None]
    main = MAIN * 1.18; pale = np.array([150, 196, 176], np.float32); dark = np.array([46, 98, 90], np.float32)
    base = np.where(mix > 0.5, main + (pale - main) * (mix - 0.5) * 1.4, dark + (main - dark) * mix * 2)
    gy, gx = np.gradient(gaussian_filter(H, 1.0)); slope = np.clip(np.hypot(gx, gy) * 0.9, 0, 1)
    wear = np.clip((slope - 0.35) * 2.2, 0, 1) * np.clip(patch * 1.6 - 0.45, 0, 1)
    base = base * (1 - 0.5 * wear[..., None]) + np.array([128, 92, 52], np.float32) * 0.5 * wear[..., None]       # bare bronze at worn edges
    cav = np.clip(F(glyph, 1.5) + F(sd, 1.2) * 0.8 + F(dp, 1.2) * 1.6, 0, 1)[..., None]
    base = base * (1 - 0.55 * cav) + DEEP * 0.55 * cav
    img = lit(H, base, alpha, spec=0.22, amb=0.36, k=1.15, ao=1.1, shadow=0.35)
    # the end caps face away from the light and went dark, so the rims looked cut off: lift them toward the main colour, more the nearer the end of the barrel
    arr = np.asarray(img, np.float32).copy(); lift = np.zeros((Hh, W), np.float32)
    for y in range(Hh):
        xs_ = np.nonzero(solid[y])[0]
        if len(xs_) == 0: continue
        for x in range(xs_[0], min(xs_[0] + 22, W)): lift[y, x] = max(lift[y, x], (22 - (x - xs_[0])) / 22)
        for x in range(max(xs_[-1] - 22, 0), xs_[-1] + 1): lift[y, x] = max(lift[y, x], (22 - (xs_[-1] - x)) / 22)
    lift = blur(lift, 1.5)[..., None] * 0.6; arr[..., :3] = arr[..., :3] * (1 - lift) + (MAIN * 1.12) * lift; img = Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), 'RGBA')
    my = AXIS - CROP[1]; return img, dict(w=W, h=Hh, px=float(X0 - CROP[0] + PIV * (X1 - X0)), py=float(my), mx=float(X0 - CROP[0]), my=float(my), bot=float(my + 90))

if __name__ == '__main__':
    img, meta = barrel(); idx = json.load(open(os.path.join(OUT, 'index.json'))); f = 'CANNON_ART_dardanelles.png'
    img.save(os.path.join(OUT, f), optimize=True); meta['file'] = f; idx['CANNON_ART']['dardanelles'] = meta
    json.dump(idx, open(os.path.join(OUT, 'index.json'), 'w'), indent=1); print(img.size, os.path.getsize(os.path.join(OUT, f)) // 1024, 'KB')
    bg = Image.new('RGBA', img.size, (120, 100, 80, 255)); bg.alpha_composite(img); bg.convert('RGB').quantize(64).save('/tmp/dd_b.png', optimize=True)
