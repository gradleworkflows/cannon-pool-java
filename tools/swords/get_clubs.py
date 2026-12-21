"""Downloads photos of the missing studded clubs: Chinese long-tooth (wolf tooth) bat, Japanese kanabo / tetsubo, other studded clubs.
Run on your PC:   python3 get_clubs.py
Uses only the Python standard library (no pip). Puts the photos in the folder  club_photos/  and writes  club_photos/list.txt.
Sources: The Met open-access API (public domain only) and Wikimedia Commons (free licences only; the licence is written in list.txt).
Safe to run again: files that are already there are skipped. It stops by itself if the server keeps refusing."""
import os, re, json, time, urllib.request, urllib.parse
OUT = "club_photos"; os.makedirs(OUT, exist_ok=True)
UA = {"User-Agent": "ClubPhotoFetcher/1.0 (personal game art reference)"}
FAILS = [0]
def get(url, binary=False):
    if FAILS[0] >= 5: raise SystemExit("The server keeps refusing (5 failures in a row). Stopped. Try again later.")
    for i in range(3):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60) as r:
                d = r.read(); FAILS[0] = 0; return d if binary else json.loads(d.decode("utf-8"))
        except Exception as e:
            time.sleep(2 + 3 * i); err = e
    FAILS[0] += 1; print("  failed:", url[:90], err); return None
LOG = open(os.path.join(OUT, "list.txt"), "a", encoding="utf-8")
def save(name, url, note):
    ext = os.path.splitext(urllib.parse.urlparse(url).path)[1].lower() or ".jpg"; fn = os.path.join(OUT, re.sub(r"[^A-Za-z0-9._-]+", "_", name)[:90] + ext)
    if os.path.exists(fn): return
    d = get(url, True)
    if d: open(fn, "wb").write(d); LOG.write(f"{fn}\t{note}\t{url}\n"); LOG.flush(); print("saved", fn, len(d) // 1024, "KB")
    time.sleep(0.4)
# ---------------- The Met (public domain, Arms and Armor)
WORDS = re.compile(r"club|mace|kanabo|tetsubo|bat\b|cudgel|wolf|tooth|studded|truncheon|bludgeon", re.I)
seen = set()
for q in ["kanabo", "tetsubo", "studded club", "wolf tooth club", "lang ya bang", "spiked club", "iron club", "Chinese mace", "Japanese club", "club Chinese arms armor", "cudgel"]:
    r = get("https://collectionapi.metmuseum.org/public/collection/v1/search?hasImages=true&q=" + urllib.parse.quote(q))
    for oid in (r or {}).get("objectIDs") or []:
        if oid in seen: continue
        seen.add(oid); o = get(f"https://collectionapi.metmuseum.org/public/collection/v1/objects/{oid}")
        if not o or not o.get("isPublicDomain") or "Arms" not in (o.get("department") or ""): continue
        txt = " ".join(str(o.get(k) or "") for k in ("title", "objectName", "classification", "culture", "country"))
        if not WORDS.search(txt) or re.search(r"sword|dagger|helmet|armor|shield|gun|pistol|crossbow|bow\b|spear|axe|knife", o.get("objectName") or "", re.I): continue
        print("Met", oid, o.get("title"), "|", o.get("culture"))
        for i, u in enumerate([o.get("primaryImage")] + (o.get("additionalImages") or [])):
            if u: save(f"met_{oid}_{i}", u, f"{o.get('title')} | {o.get('culture')} | {o.get('objectDate')} | {o.get('objectURL')} | public domain")
# ---------------- Wikimedia Commons (free licences)
for q in ["kanabo", "tetsubo", "lang ya bang", "wolf tooth club", "Chinese spiked club", "Japanese iron club museum", "studded club weapon museum"]:
    r = get("https://commons.wikimedia.org/w/api.php?action=query&format=json&generator=search&gsrnamespace=6&gsrlimit=20&prop=imageinfo&iiprop=url|extmetadata|size&gsrsearch=" + urllib.parse.quote(q))
    for p in ((r or {}).get("query") or {}).get("pages", {}).values():
        ii = (p.get("imageinfo") or [{}])[0]; md = ii.get("extmetadata") or {}; lic = (md.get("LicenseShortName") or {}).get("value", "?")
        if not ii.get("url") or not re.search(r"public domain|cc0|cc by|pd", lic, re.I) or ii.get("width", 0) < 600: continue
        if not re.search(r"\.(jpe?g|png)$", ii["url"], re.I): continue
        print("Commons", p["title"], "|", lic); save("wc_" + p["title"].replace("File:", ""), ii["url"], f"{p['title']} | {lic}")
print("\nDone. Look through club_photos/, delete what is not a club, then send me the good ones (or push the folder to the GitHub repo).")
