"""Step 1. Filter the downloaded folder.  python3 intake.py cc0_swords [out_dir]
Drops: small images, near-duplicates (dHash), images with very little detail.
Keeps colour AND black-and-white (b&w is the main source; it is coloured later by colorize.py).
Writes <out_dir>/intake.json: [{id:S001, file, w, h, bw, source, license, artist}] and prints a summary."""
import sys, os, json, csv
import numpy as np, cv2

SRC = sys.argv[1] if len(sys.argv) > 1 else "cc0_swords"
OUT = sys.argv[2] if len(sys.argv) > 2 else "swords_work"
MIN_LONG = 700            # px, longest side
HASH_DIST = int(os.environ.get("HASH_DIST", 6))   # hamming distance below which two images are "the same"
os.makedirs(OUT, exist_ok=True)

def dhash(g):
    s = cv2.resize(g, (17, 16), interpolation=cv2.INTER_AREA)
    return (s[:, 1:] > s[:, :-1]).flatten()

def bwscore(im):
    hsv = cv2.cvtColor(cv2.resize(im, (128, 128)), cv2.COLOR_BGR2HSV)
    m = hsv[..., 2] > 30
    return float((hsv[..., 1][m] > 46).mean()) if m.any() else 0.0

meta = {}
log = os.path.join(SRC, "LICENSE_AUDIT_LOG.csv")
if os.path.exists(log):
    for r in csv.DictReader(open(log, encoding="utf-8")): meta[r["filename"]] = r

kept, hashes, drop = [], [], {"small": 0, "dup": 0, "flat": 0, "bad": 0}
for f in sorted(os.listdir(SRC)):
    if not f.lower().endswith((".jpg", ".jpeg", ".png")): continue
    im = cv2.imread(os.path.join(SRC, f))
    if im is None: drop["bad"] += 1; continue
    h, w = im.shape[:2]
    if max(h, w) < MIN_LONG: drop["small"] += 1; continue
    g = cv2.cvtColor(im, cv2.COLOR_BGR2GRAY)
    if g.std() < 18: drop["flat"] += 1; continue
    hh = dhash(g)
    if any((hh != o).sum() <= HASH_DIST for o in hashes): drop["dup"] += 1; continue
    hashes.append(hh)
    m = meta.get(f, {})
    kept.append({"id": "S%03d" % (len(kept) + 1), "file": f, "w": w, "h": h, "bw": bwscore(im) < 0.04,
                 "source": m.get("sourcePage", ""), "license": m.get("license", ""), "artist": m.get("artist", "")})
json.dump(kept, open(os.path.join(OUT, "intake.json"), "w"), indent=1)
print(f"kept {len(kept)}  dropped {drop}  (b&w among kept: {sum(k['bw'] for k in kept)})")
