"""Downloads photos of the missing studded clubs: Chinese long-tooth (wolf tooth) bat, Japanese kanabo / tetsubo, other studded clubs.
Run on your PC:   python3 get_clubs.py
Uses only the Python standard library (no pip). Puts the photos in the folder  club_photos/  and writes  club_photos/list.txt.
Sources: The Met open-access API (if it still answers), Cleveland Museum of Art (CC0) and Wikimedia Commons (free licences only; the licence is written in list.txt).
Safe to run again: files that are already there are skipped. It stops by itself if the server keeps refusing."""
import os, re, json, time, urllib.request, urllib.parse, urllib.error
OUT = "club_photos"; os.makedirs(OUT, exist_ok=True)
UA = {"User-Agent": "ClubPhotoFetcher/1.0 (personal game art reference; slow and polite)"}
FAILS = {}                                   # failures in a row, per website: a website that keeps refusing is skipped, the others go on
def get(url, binary=False):
    host = urllib.parse.urlparse(url).netloc
    if FAILS.get(host, 0) >= 3: return None
    if not binary: time.sleep(2.5)                         # be slow and polite: one question every few seconds
    for i in range(3):
        try:
            with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=60) as r:
                d = r.read(); FAILS[host] = 0; return d if binary else json.loads(d.decode("utf-8"))
        except urllib.error.HTTPError as e:
            err = e
            if e.code in (404, 410): break                 # gone for good: do not retry
            if e.code == 429:                              # too many requests: the site asks us to slow down, so wait (as long as it says, or 40 s, 80 s, 120 s)
                w = int(e.headers.get("Retry-After") or 40 * (i + 1)); print("  the site says: too many requests, waiting", w, "seconds ..."); time.sleep(min(w, 180)); continue
            time.sleep(2 + 3 * i)
        except Exception as e:
            time.sleep(2 + 3 * i); err = e
    FAILS[host] = FAILS.get(host, 0) + 1; print("  failed:", url[:90], err); return None
LOG = open(os.path.join(OUT, "list.txt"), "a", encoding="utf-8")
def save(name, url, note):
    ext = os.path.splitext(urllib.parse.urlparse(url).path)[1].lower() or ".jpg"; fn = os.path.join(OUT, re.sub(r"[^A-Za-z0-9._-]+", "_", name)[:90] + ext)
    if os.path.exists(fn): return
    d = get(url, True)
    if d: open(fn, "wb").write(d); LOG.write(f"{fn}\t{note}\t{url}\n"); LOG.flush(); print("saved", fn, len(d) // 1024, "KB")
    time.sleep(1.5)
# ---------------- The Met (public domain, Arms and Armor)
WORDS = re.compile(r"club|mace|kanabo|tetsubo|bat\b|cudgel|wolf|tooth|studded|truncheon|bludgeon", re.I)
seen = set()
for q in ["kanabo"]:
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
# ---------------- Cleveland Museum of Art (CC0, Arms and Armor)
for q in ["club", "kanabo", "studded"]:
    r = get("https://openaccess-api.clevelandart.org/api/artworks/?has_image=1&cc0=1&limit=60&q=" + urllib.parse.quote(q))
    for o in (r or {}).get("data", []):
        txt = " ".join(str(o.get(k) or "") for k in ("title", "type", "culture")); dept = str(o.get("department", ""))
        if "arms" not in dept.lower() and "weapon" not in str(o.get("type", "")).lower(): continue
        if not WORDS.search(txt) or re.search(r"sword|dagger|helmet|armor|shield|gun|pistol|crossbow|spear|axe|knife|stirrup|saddle", txt, re.I): continue
        im = o.get("images") or {}; u = (im.get("print") or im.get("web") or {}).get("url")
        if u: print("Cleveland", o.get("id"), o.get("title")); save(f"cma_{o['id']}", u, f"{o.get('title')} | {o.get('culture')} | {o.get('creation_date')} | {o.get('url')} | CC0")
# ---------------- Wikimedia Commons: the club categories first (their files are all on topic), then a text search
def commons_files(titles):
    n = 0
    for i in range(0, len(titles), 40):
        r = get("https://commons.wikimedia.org/w/api.php?action=query&format=json&prop=imageinfo&iiprop=url|extmetadata|size&titles=" + urllib.parse.quote("|".join(titles[i:i + 40])))
        for p in ((r or {}).get("query") or {}).get("pages", {}).values():
            ii = (p.get("imageinfo") or [{}])[0]; md = ii.get("extmetadata") or {}; lic = (md.get("LicenseShortName") or {}).get("value", "?")
            if not ii.get("url") or not re.search(r"\.(jpe?g|png)$", ii["url"], re.I) or ii.get("width", 0) < 500: continue
            print("Commons", p["title"], "|", lic, "|", ii.get("width"), "x", ii.get("height")); save("wc_" + p["title"].replace("File:", ""), ii["url"], f"{p['title']} | {lic} | https://commons.wikimedia.org/wiki/{urllib.parse.quote(p['title'].replace(' ', '_'))}"); n += 1
    return n
for cat in ["Kanabo", "Samurai clubs and truncheons", "Kanamuchi (kanemuchi)", "Aribo (gojo kirikobo)", "Clubs (weapon)"]:
    r = get("https://commons.wikimedia.org/w/api.php?action=query&format=json&list=categorymembers&cmtype=file&cmlimit=100&cmtitle=" + urllib.parse.quote("Category:" + cat))
    t = [m["title"] for m in (r or {}).get("query", {}).get("categorymembers", [])]; print("Commons category", cat, ":", len(t), "files"); commons_files(t)
for q in ["kanabo", "lang ya bang", "studded club museum"]:
    r = get("https://commons.wikimedia.org/w/api.php?action=query&format=json&list=search&srnamespace=6&srlimit=30&srsearch=" + urllib.parse.quote(q))
    t = [m["title"] for m in (r or {}).get("query", {}).get("search", [])]; print("Commons search", q, ":", len(t), "files"); commons_files(t)
print("\nDone. Look through club_photos/, delete what is not a club, then send me the good ones (or push the folder to the GitHub repo).")
