"""Run on YOUR PC after the download.  python3 shrink_for_upload.py cc0_swords [out=swords_small] [part_mb=6]
Makes the 14 GB folder small enough to send:
  - drops tiny images, near-duplicates and flat/empty images (same filters as intake.py)
  - shrinks the rest to 1800 px on the long side, JPEG quality 80 (a 3-sword plate stays sharp enough)
  - copies LICENSE_AUDIT_LOG.csv (only the rows that are kept)
  - packs everything into small tar.gz parts (default 6 MB):  swords_small_parts/swords_001.part, 002 ...
To join on the other side:  cat swords_*.part > swords.tar.gz && tar xzf swords.tar.gz
Needs: pip install opencv-python numpy"""
import sys, os, csv, io, tarfile, shutil
import numpy as np, cv2

SRC = sys.argv[1] if len(sys.argv) > 1 else "cc0_swords"
OUT = sys.argv[2] if len(sys.argv) > 2 else "swords_small"
PART_MB = float(sys.argv[3]) if len(sys.argv) > 3 else 6
MAXSIDE, MIN_LONG, HASH_DIST, Q = 1800, 700, 6, 80
os.makedirs(OUT, exist_ok=True)

def dhash(g):
    s = cv2.resize(g, (17, 16), interpolation=cv2.INTER_AREA)
    return (s[:, 1:] > s[:, :-1]).flatten()

meta = {}
log = os.path.join(SRC, "LICENSE_AUDIT_LOG.csv")
if os.path.exists(log):
    for r in csv.DictReader(open(log, encoding="utf-8")): meta[r["filename"]] = r

hashes, kept, drop, size_in, size_out = [], [], {"small": 0, "dup": 0, "flat": 0, "bad": 0}, 0, 0
files = sorted(f for f in os.listdir(SRC) if f.lower().endswith((".jpg", ".jpeg", ".png")))
for n, f in enumerate(files):
    p = os.path.join(SRC, f); size_in += os.path.getsize(p)
    im = cv2.imread(p)
    if im is None: drop["bad"] += 1; continue
    h, w = im.shape[:2]
    if max(h, w) < MIN_LONG: drop["small"] += 1; continue
    g = cv2.cvtColor(im, cv2.COLOR_BGR2GRAY)
    if g.std() < 18: drop["flat"] += 1; continue
    hh = dhash(g)
    if any((hh != o).sum() <= HASH_DIST for o in hashes): drop["dup"] += 1; continue
    hashes.append(hh)
    k = MAXSIDE / max(h, w)
    if k < 1: im = cv2.resize(im, (int(w * k), int(h * k)), interpolation=cv2.INTER_AREA)
    name = os.path.splitext(f)[0] + ".jpg"
    cv2.imwrite(os.path.join(OUT, name), im, [cv2.IMWRITE_JPEG_QUALITY, Q])
    size_out += os.path.getsize(os.path.join(OUT, name)); kept.append(name)
    if n % 100 == 0: print(f"{n}/{len(files)} kept {len(kept)}", flush=True)

rows = []
for name in kept:
    for ext in (".jpg", ".jpeg", ".png"):
        m = meta.get(os.path.splitext(name)[0] + ext)
        if m: rows.append(m); break
if rows:
    with open(os.path.join(OUT, "LICENSE_AUDIT_LOG.csv"), "w", newline="", encoding="utf-8") as fh:
        w = csv.DictWriter(fh, fieldnames=list(rows[0])); w.writeheader(); w.writerows(rows)
print(f"kept {len(kept)} of {len(files)}  dropped {drop}  size {size_in/1e9:.1f} GB -> {size_out/1e6:.0f} MB")

# pack into small parts
tmp = OUT + ".tar.gz"
with tarfile.open(tmp, "w:gz") as t: t.add(OUT, arcname="cc0_swords")
PD = OUT + "_parts"; os.makedirs(PD, exist_ok=True)
sz = int(PART_MB * 1e6); i = 0
with open(tmp, "rb") as fh:
    while True:
        b = fh.read(sz)
        if not b: break
        i += 1; open(os.path.join(PD, "swords_%03d.part" % i), "wb").write(b)
os.remove(tmp)
print(f"{i} parts of about {PART_MB} MB in {PD}/")
