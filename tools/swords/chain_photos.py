"""Downloads small public-domain photos of real chains from the Metropolitan Museum's open API (Arms and Armor and other departments), for the flail chain.
Run on your PC:   python3 chain_photos.py        (only the standard library; about 40 small JPEGs, a few hundred KB each at most)
It makes the folder chains/ with the pictures and chains/titles.txt; push the folder to the GitHub repo and tell me."""
import json, os, urllib.request, urllib.parse, time
OUT = "chains"; os.makedirs(OUT, exist_ok=True)
def get(url):
    for _ in range(3):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "cannon-pool-chains"}), timeout=60) as r: return r.read()
        except Exception as e: err = e; time.sleep(2)
    print("failed", url, err); return None
ids = []
for q in ("chain links", "iron chain", "chain", "chain flail", "ball and chain", "manacle chain"):
    d = get("https://collectionapi.metmuseum.org/public/collection/v1/search?hasImages=true&isPublicDomain=true&q=" + urllib.parse.quote(q))
    if d:
        for i in (json.loads(d).get("objectIDs") or [])[:120]:
            if i not in ids: ids.append(i)
print(len(ids), "candidates")
n = 0; titles = open(os.path.join(OUT, "titles.txt"), "w")
for i in ids:
    if n >= 40: break
    d = get("https://collectionapi.metmuseum.org/public/collection/v1/objects/%d" % i)
    if not d: continue
    o = json.loads(d); t = (o.get("title") or "") + " " + (o.get("objectName") or "")
    if "chain" not in t.lower() or "mail" in t.lower() or not o.get("primaryImageSmall"): continue
    img = get(o["primaryImageSmall"])
    if not img: continue
    open(os.path.join(OUT, "%d.jpg" % i), "wb").write(img); titles.write("%d\t%s\t%s\n" % (i, o.get("title"), o.get("objectURL"))); titles.flush(); n += 1; print(n, i, o.get("title"))
print("done:", n, "pictures in", OUT)
