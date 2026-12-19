# Moves black-and-white / near-grey images into _bw (nothing is deleted). Run on your PC:
#   python split_bw.py cc0_swords
# Needs: pip install pillow numpy
import sys, os, shutil, csv
import numpy as np
from PIL import Image

SRC = sys.argv[1] if len(sys.argv) > 1 else "cc0_swords"
THR = float(sys.argv[2]) if len(sys.argv) > 2 else 0.02   # raise to be stricter (more files go to _bw)
BW = os.path.join(SRC, "_bw"); os.makedirs(BW, exist_ok=True)

def colour_score(path):
    im = Image.open(path).convert("RGB"); im.thumbnail((256, 256))
    a = np.asarray(im).astype(np.float32) / 255
    mx, mn = a.max(2), a.min(2)
    sat = (mx - mn) / np.maximum(mx, 1e-3)
    m = mx > 0.12                        # ignore pure black
    if m.sum() < 50: return 0.0
    # share of pixels with real colour (not just sepia/paper tint); paper tint has low saturation
    return float((sat[m] > 0.18).mean())

rows, nbw = [], 0
for f in sorted(os.listdir(SRC)):
    p = os.path.join(SRC, f)
    if not os.path.isfile(p) or not f.lower().endswith((".jpg", ".jpeg", ".png")): continue
    try: s = colour_score(p)
    except Exception as e: print("skip", f, e); continue
    bw = s < THR
    rows.append((f, round(s, 4), "bw" if bw else "colour"))
    if bw: shutil.move(p, os.path.join(BW, f)); nbw += 1
with open(os.path.join(SRC, "colour_scores.csv"), "w", newline="") as fh:
    w = csv.writer(fh); w.writerow(["file", "colour_share", "class"]); w.writerows(rows)
print(f"{nbw} moved to _bw, {len(rows)-nbw} kept. Scores in colour_scores.csv")
