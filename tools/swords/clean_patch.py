"""Clean one cut that still carries a pale patch of the museum wall: python3 clean_patch.py work_dir ID [hilt_frac=0.22]
Beige patch -> removed from the alpha; pale rust highlights on the blade -> painted over; the hilt (lowest part, in the cut's own orientation: pass --flip if the hilt is at the top) is left untouched."""
import sys, os
import numpy as np, cv2
w, i = sys.argv[1], sys.argv[2]; hf = float(sys.argv[3]) if len(sys.argv) > 3 and not sys.argv[3].startswith("--") else 0.22
p = os.path.join(w, "cut", i + ".png"); im = cv2.imread(p, cv2.IMREAD_UNCHANGED); H = im.shape[0]
hsv = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2HSV); A = im[..., 3] > 20; g = cv2.cvtColor(im[..., :3], cv2.COLOR_BGR2GRAY)
rows = np.arange(H)[:, None] * np.ones((1, im.shape[1])); blade = rows < H * (1 - hf) if "--flip" not in sys.argv else rows > H * hf
beige = (A & (hsv[..., 2] > 150) & (hsv[..., 1] > 25)).astype(np.uint8)
beige = cv2.dilate(cv2.morphologyEx(beige, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8)), np.ones((5, 5), np.uint8))
a = (A & (beige == 0)).astype(np.uint8)
k, lab, st, _ = cv2.connectedComponentsWithStats(a); a = (lab == 1 + np.argmax(st[1:, 4])).astype(np.uint8)
core = cv2.erode(a, np.ones((7, 7), np.uint8)); hi = np.percentile(g[core > 0], 90)
edge = (a > 0) & (core == 0) & (g > np.percentile(g[core > 0], 75)) & blade                  # bright rim of the old patch, blade only
a = np.where(edge, 0, a)
pale = cv2.dilate(((g > hi + 12) & (a > 0) & blade).astype(np.uint8), np.ones((3, 3), np.uint8))
pale = cv2.morphologyEx(pale, cv2.MORPH_OPEN, np.ones((3, 3), np.uint8))
# a pale strip across the blade (a label edge, a reflection): rows far brighter than their neighbours
rm = np.array([g[r][a[r] > 0].mean() if (a[r] > 0).sum() > 3 else 0 for r in range(H)], np.float32)
base = cv2.GaussianBlur(rm, (1, 0), 0) if False else np.convolve(np.pad(rm, 40, mode="edge"), np.ones(81) / 81, "valid")
strip = ((rm > base * 1.3) & (rm > 0))[:, None] & (a > 0) & blade
pale = np.where(strip, 1, pale).astype(np.uint8)
im[..., :3] = cv2.inpaint(im[..., :3], pale, 5, cv2.INPAINT_TELEA); im[..., 3] = np.where(a > 0, 255, 0)
cv2.imwrite(p, im); print(i, "cleaned")
