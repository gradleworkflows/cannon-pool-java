"""Download clean sword photos + facts from The Met Open Access API (CC0).  Run on YOUR PC:
    pip install requests pillow
    python3 met_swords.py            (resumable: run again after any stop)
Writes met_swords/<objectID>.jpg (max 1800 px, JPEG q80) and met_swords/met_swords.json with, for each object:
title, objectName, date, culture, medium, dimensions (the length is in here), classification, accession number, page URL.
Only public-domain objects that have a photo, made up to the year 1900 (set MAX_YEAR)."""
import os, re, io, json, time, requests
from PIL import Image

OUT = "met_swords"; os.makedirs(OUT, exist_ok=True)
MAX_YEAR = 1900
MAX_TOTAL = 1500
MAXSIDE = 1800
API = "https://collectionapi.metmuseum.org/public/collection/v1"
S = requests.Session(); S.headers["User-Agent"] = "SwordRefFetcher/1.0 (your-real-email@example.com)"   # put a real contact here
QUERIES = ["sword", "sabre", "saber", "rapier", "cutlass", "smallsword", "small sword", "backsword", "broadsword", "hanger", "hunting sword",
           "two-handed sword", "longsword", "claymore", "katana", "wakizashi", "tanto", "dagger", "dirk", "stiletto", "cinquedea", "main gauche",
           "scimitar", "kilij", "shamshir", "talwar", "yataghan", "falchion", "spadroon", "estoc", "schiavona", "cavalry sword", "naval sword",
           "officer's sword", "sword cane", "machete", "poniard", "rondel dagger", "basket-hilted", "cup-hilted", "swept hilt", "pallasch", "mameluke"]
GOOD = re.compile(r"(sword|sabre|saber|rapier|cutlass|dagger|dirk|stiletto|cinquedea|poniard|scimitar|kilij|shamshir|talwar|yataghan|falchion|"
                  r"hanger|estoc|katana|wakizashi|tanto|machete|spadroon|backsword|claymore|broadsword|main[- ]gauche|baselard|cane)", re.I)
BAD = re.compile(r"(scabbard|sheath|chape|locket|frog|belt|hanger fitting|sword guard|tsuba|menuki|pommel only|blade fragment|fragment|"
                 r"fitting|mount|model|miniature|toy|print|drawing|painting|photograph|textile|armor for|armour for)", re.I)

def get(url, **kw):
    for i in range(6):
        try:
            r = S.get(url, timeout=60, **kw)
            if r.status_code == 200: return r
            if r.status_code in (403, 404): return None
            print("HTTP", r.status_code, url[-60:]); time.sleep(3 * (i + 1))
        except Exception as e:
            print("network:", type(e).__name__); time.sleep(5 * (i + 1))
    return None

def ok(o):
    if not o or not o.get("isPublicDomain") or not o.get("primaryImage"): return False
    if (o.get("objectEndDate") or 9999) > MAX_YEAR: return False
    txt = " ".join(str(o.get(k, "")) for k in ("title", "objectName", "classification"))
    if not GOOD.search(txt) or BAD.search(o.get("objectName", "") + " " + o.get("title", "")): return False
    return True

if __name__ == "__main__":
    ids = []
    seen = set()
    for q in QUERIES:
        r = get(f"{API}/search", params={"q": q, "hasImages": "true", "isPublicDomain": "true", "departmentId": 4})
        if r is None: continue
        for i in (r.json().get("objectIDs") or []):
            if i not in seen: seen.add(i); ids.append(i)
        print(f"search '{q}': {len(ids)} ids so far", flush=True)
    meta_path = os.path.join(OUT, "met_swords.json")
    meta = json.load(open(meta_path)) if os.path.exists(meta_path) else {}
    for n, oid in enumerate(ids):
        if len(meta) >= MAX_TOTAL: break
        if str(oid) in meta: continue
        r = get(f"{API}/objects/{oid}")
        time.sleep(0.15)
        if r is None: continue
        o = r.json()
        if not ok(o): continue
        path = os.path.join(OUT, f"{oid}.jpg")
        if not os.path.exists(path):
            ir = get(o["primaryImage"])
            if ir is None: continue
            try:
                im = Image.open(io.BytesIO(ir.content)).convert("RGB")
                k = MAXSIDE / max(im.size)
                if k < 1: im = im.resize((int(im.width * k), int(im.height * k)), Image.LANCZOS)
                im.save(path + ".tmp", "JPEG", quality=80); os.replace(path + ".tmp", path)
            except Exception as e:
                print("image problem", oid, e); continue
        meta[str(oid)] = {k: o.get(k, "") for k in ("objectID", "title", "objectName", "objectDate", "objectBeginDate", "objectEndDate", "culture", "period",
                          "medium", "dimensions", "classification", "accessionNumber", "objectURL", "creditLine", "artistDisplayName")}
        print(f"[{len(meta)}] {o.get('title','')[:60]} | {o.get('objectDate','')} | {o.get('dimensions','')[:50]}", flush=True)
        if len(meta) % 20 == 0: json.dump(meta, open(meta_path, "w"), indent=1)
    json.dump(meta, open(meta_path, "w"), indent=1)
    print("done:", len(meta), "swords")
