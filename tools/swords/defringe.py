"""Remove hanging cords, tassels and cloth (they would look like they fly when the sword swings):
python3 defringe.py repo_root ID [ID ...] [--k 9]      works on assets_src/swords/swords/<ID>.png, keeps a backup next to it in assets_src/swords/_before/.
Opening with a k x k disc removes anything thinner than k px; the edges of what stays are then grown back (3 px) inside the old shape."""
import sys, os, shutil
import numpy as np, cv2
R = sys.argv[1]; ids = [a for a in sys.argv[2:] if not a.startswith("--")]; K = int(sys.argv[sys.argv.index("--k") + 1]) if "--k" in sys.argv else 9
ids = [i for i in ids if not i.isdigit()]
D = os.path.join(R, "assets_src", "swords", "swords"); B = os.path.join(R, "assets_src", "swords", "_before"); os.makedirs(B, exist_ok=True)
for i in ids:
    p = os.path.join(D, i + ".png"); b = os.path.join(B, i + ".png")
    if not os.path.exists(b): shutil.copy(p, b)
    im = cv2.imread(b, cv2.IMREAD_UNCHANGED); a = (im[..., 3] > 40).astype(np.uint8)
    op = cv2.morphologyEx(a, cv2.MORPH_OPEN, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (K, K)))
    k, lab, st, _ = cv2.connectedComponentsWithStats(op); op = (lab == 1 + np.argmax(st[1:, 4])).astype(np.uint8)
    keep = cv2.dilate(op, cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (7, 7))) & a
    im[..., 3] = np.where(keep > 0, im[..., 3], 0); ys, xs = np.nonzero(im[..., 3] > 0); im = im[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    cv2.imwrite(p, im); print(i, "->", im.shape[:2])
