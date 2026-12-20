"""Step 7. Gather the coloured swords of every work dir into one set, drop duplicates, sort scabbards out.
python3 export_set.py out_dir work_dir [work_dir ...]
   -> out_dir/swords/<id>.png  out_dir/scabbards/<id>.png  out_dir/swords.json   (ids carry the set prefix: C = cutting-weapon sheets, P = the rest)
NOT_SWORD: pieces the width profile cannot tell from a sword, found by eye (scabbards with metal fittings, belts, stands)."""
import sys, os, json, shutil
import numpy as np, cv2
NOT_SWORD = {"C040", "C042", "C071", "C085", "C086", "C089", "C102", "C106", "P088", "P105"}
BAD = set()
FORCE_SWORD = {"P023"}            # excavated Viking-type sword: its guard is too low-contrast for the width test
out = sys.argv[1]; works = sys.argv[2:]
for d in ("swords", "scabbards"): os.makedirs(os.path.join(out, d), exist_ok=True)
items = []
for w in works:
    u = json.load(open(os.path.join(w, "upright.json"))); lay = json.load(open(os.path.join(w, "cut_src.json")))
    for k, v in sorted(u.items()):
        if v["junk"] or k in BAD: continue
        items.append((k, w, v, lay.get(k, {})))
def sil(path):
    a = cv2.imread(path, cv2.IMREAD_UNCHANGED)[..., 3] > 40
    ys, xs = np.nonzero(a); a = a[ys.min():ys.max() + 1, xs.min():xs.max() + 1]
    s = 192.0 / a.shape[0]; a = cv2.resize(a.astype(np.uint8) * 255, (max(1, int(a.shape[1] * s)), 192)) > 127
    c = int(np.mean(np.nonzero(a.any(0))[0])); canvas = np.zeros((192, 160), bool)
    x0 = 80 - c; lo, hi = max(0, x0), min(160, x0 + a.shape[1]); canvas[:, lo:hi] = a[:, lo - x0:hi - x0]; return canvas
def iou(a, b): return (a & b).sum() / max(1, (a | b).sum())
sw, sc, dup = [], [], []
for k, w, v, src in items:
    p = os.path.join(w, "colour", k + ".png")
    if not os.path.exists(p): continue
    (sc if (k in NOT_SWORD or (not v["has_hilt"] and k not in FORCE_SWORD)) else sw).append((k, p, v, src))
sw.sort(key=lambda t: -t[2]["len_px"] * t[2]["width_px"]); kept = []; sils = []
for k, p, v, src in sw:                                     # biggest (best resolved) first; a later look-alike is a duplicate
    s = sil(p)
    if any(max(iou(s, t), iou(s[:, ::-1], t)) > 0.94 for t in sils): dup.append(k); continue
    sils.append(s); kept.append((k, p, v, src))
meta = {}
for k, p, v, src in kept:
    shutil.copy(p, os.path.join(out, "swords", k + ".png")); meta[k] = {**v, "photo": src.get("file", ""), "plate": src.get("plate", "")}
for k, p, v, src in sc: shutil.copy(p, os.path.join(out, "scabbards", k + ".png"))
json.dump({"swords": meta, "scabbards": [t[0] for t in sc], "duplicates": dup}, open(os.path.join(out, "swords.json"), "w"), indent=1)
print(len(kept), "swords,", len(sc), "scabbards/blades,", len(dup), "duplicates dropped:", " ".join(sorted(dup)))
