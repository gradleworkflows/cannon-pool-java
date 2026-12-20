"""Download clean sword photos + facts from The Met Open Access API (CC0).  Run on YOUR PC:
    pip install requests pillow
    python3 met_swords.py            (resumable: run again after any stop)
Writes met_swords/<objectID>.jpg (max 1800 px, JPEG q80) and met_swords/met_swords.json with, for each object:
title, objectName, date, culture, medium, dimensions (the length is in here), classification, accession number, page URL.
Only public-domain objects that have a photo, made up to the year 1900 (set MAX_YEAR)."""
import os, re, io, json, time, requests
try:
    from PIL import Image
except ImportError:      # no Pillow: save the museum's smaller web image as it is (no resize needed)
    Image = None

OUT = "met_swords"; os.makedirs(OUT, exist_ok=True)
MAX_YEAR = 1900
MAX_TOTAL = 1500
NONEURO_MAX = 120      # swords from outside Europe/America (katana, kilij, shamshir...) allowed in small number; their daggers are skipped
MAXSIDE = 1800
API = "https://collectionapi.metmuseum.org/public/collection/v1"
S = requests.Session(); S.headers["User-Agent"] = "SwordRefFetcher/1.0 (your-real-email@example.com)"   # put a real contact here
QUERIES = ["sword", "sabre", "saber", "rapier", "cutlass", "smallsword", "small sword", "backsword", "broadsword", "hanger", "hunting sword",
           "two-handed sword", "longsword", "claymore", "katana", "wakizashi", "tanto", "dagger", "dirk", "stiletto", "cinquedea", "main gauche",
           "scimitar", "kilij", "shamshir", "talwar", "yataghan", "falchion", "spadroon", "estoc", "schiavona", "cavalry sword", "naval sword",
           "officer's sword", "sword cane", "machete", "poniard", "rondel dagger", "basket-hilted", "cup-hilted", "swept hilt", "pallasch", "mameluke",
           "hunting hanger", "naval cutlass", "boarding sword", "spadone", "zweihander", "flamberge", "bastard sword", "rapier hilt", "court sword", "dress sword",
           "military sword", "infantry sword", "dragoon sword", "light cavalry sabre", "officer sabre", "side arm", "Pappenheimer", "Walloon sword", "mortuary sword",
           "cutlass 18th century", "smallsword 18th century", "rapier 17th century", "hanger 18th century", "sword 16th century", "sword 15th century"]
GOOD = re.compile(r"(sword|sabre|saber|rapier|cutlass|dagger|dirk|stiletto|cinquedea|poniard|scimitar|kilij|shamshir|talwar|yataghan|falchion|"
                  r"hanger|estoc|katana|wakizashi|tanto|machete|spadroon|backsword|claymore|broadsword|main[- ]gauche|baselard|cane)", re.I)
BAD = re.compile(r"(scabbard|sheath|chape|locket|frog|belt|hanger fitting|sword guard|tsuba|menuki|pommel only|blade fragment|fragment|"
                 r"fitting|mount|model|miniature|toy|print|drawing|painting|photograph|textile|armor for|armour for)", re.I)

EURO = re.compile(r"(german|italian|french|english|british|spanish|dutch|netherlandish|flemish|swiss|austrian|scottish|irish|swedish|danish|norwegian|russian|polish|"
                  r"hungarian|american|united states|portuguese|belgian|european|saxon|bohemian|milan|toledo|solingen|passau|brescia|venice|venetian|"
                  r"england|france|italy|germany|spain|netherlands|switzerland|austria|scotland|sweden|denmark|poland|hungary|russia|belgium|portugal|"
                  r"london|paris|vienna|dresden|augsburg|nuremberg|munich|innsbruck|seville|madrid|naples|florence|genoa|rome|boston|philadelphia|new york)", re.I)
ORIENT_SWORD = re.compile(r"(katana|wakizashi|tachi|tanto|sabre|saber|scimitar|kilij|shamshir|talwar|yataghan|sword)", re.I)
ORIENT_DAGGER = re.compile(r"(dagger|knife|dirk|kris|khanjar|jambiya|kard|kindjal|qama|katar|poniard|stiletto)", re.I)

def euro(o):
    return bool(EURO.search(" ".join(str(o.get(k, "")) for k in ("culture", "country", "region", "subregion", "geographyType", "city", "state", "title"))))

FAILS = [0]                                   # requests that failed for good, in a row: the server is not answering, stop instead of looping
def get(url, **kw):
    if FAILS[0] >= 5: raise SystemExit("The server keeps refusing (5 failed requests in a row). Stopped. Nothing is wrong with your computer; try again later, or skip this script.")
    for i in range(3):
        try:
            r = S.get(url, timeout=60, **kw)
            if r.status_code == 200: FAILS[0] = 0; return r
            if r.status_code in (403, 404, 410): FAILS[0] += 1; return None
            print("HTTP", r.status_code, url[-60:]); time.sleep(3 * (i + 1))
        except Exception as e:
            print("network:", type(e).__name__); time.sleep(5 * (i + 1))
    FAILS[0] += 1
    return None

def ok(o):
    if not o or not o.get("isPublicDomain") or not o.get("primaryImage"): return False
    if (o.get("objectEndDate") or 9999) > MAX_YEAR: return False
    txt = " ".join(str(o.get(k, "")) for k in ("title", "objectName", "classification"))
    if not GOOD.search(txt) or BAD.search(o.get("objectName", "") + " " + o.get("title", "")): return False
    return True

def wanted(o, n_non):
    """European/American swords and daggers: yes.  Elsewhere: only swords, and only up to NONEURO_MAX."""
    if euro(o): return True
    name = (o.get("objectName", "") + " " + o.get("title", ""))
    if ORIENT_DAGGER.search(name) and not re.search(r"sword|sabre|saber|katana|tachi|wakizashi|scimitar|shamshir|kilij|talwar", name, re.I): return False
    return ORIENT_SWORD.search(name) is not None and n_non < NONEURO_MAX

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
    n_non = sum(1 for v in meta.values() if v.get("european") is False)
    for n, oid in enumerate(ids):
        if len(meta) >= MAX_TOTAL: break
        if str(oid) in meta: continue
        r = get(f"{API}/objects/{oid}")
        time.sleep(0.15)
        if r is None: continue
        o = r.json()
        if not ok(o) or not wanted(o, n_non): continue
        is_euro = euro(o); n_non += 0 if is_euro else 1
        path = os.path.join(OUT, f"{oid}.jpg")
        if not os.path.exists(path):
            ir = get(o["primaryImage"] if Image else (o.get("primaryImageSmall") or o["primaryImage"]))
            if ir is None: continue
            try:
                if Image:
                    im = Image.open(io.BytesIO(ir.content)).convert("RGB")
                    k = MAXSIDE / max(im.size)
                    if k < 1: im = im.resize((int(im.width * k), int(im.height * k)), Image.LANCZOS)
                    im.save(path + ".tmp", "JPEG", quality=80)
                else:
                    open(path + ".tmp", "wb").write(ir.content)
                os.replace(path + ".tmp", path)
            except Exception as e:
                print("image problem", oid, e); continue
        meta[str(oid)] = {k: o.get(k, "") for k in ("objectID", "title", "objectName", "objectDate", "objectBeginDate", "objectEndDate", "culture", "period",
                          "medium", "dimensions", "classification", "accessionNumber", "objectURL", "creditLine", "artistDisplayName", "country", "region")}
        meta[str(oid)]["european"] = is_euro
        print(f"[{len(meta)}] {o.get('title','')[:60]} | {o.get('objectDate','')} | {o.get('dimensions','')[:50]}", flush=True)
        if len(meta) % 20 == 0: json.dump(meta, open(meta_path, "w"), indent=1)
    json.dump(meta, open(meta_path, "w"), indent=1)
    print("done:", len(meta), "swords")
