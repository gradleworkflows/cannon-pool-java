"""Download clean sword photos + facts from the Cleveland Museum of Art Open Access API (CC0). Run on YOUR PC:
    pip install requests pillow
    python3 cleveland_swords.py          (resumable)
Writes cleveland_swords/<id>.jpg (max 1800 px) and cleveland_swords.json (title, date, culture, measurements, accession, url).
European/American swords up to the year 1900; a few non-European swords."""
import os, re, io, json, time, requests
try:
    from PIL import Image
except ImportError:      # no Pillow: save the museum's smaller web image as it is (no resize needed)
    Image = None
OUT = "cleveland_swords"; os.makedirs(OUT, exist_ok=True)
MAX_YEAR, MAX_TOTAL, NONEURO_MAX, MAXSIDE = 1900, 800, 80, 1800
API = "https://openaccess-api.clevelandart.org/api/artworks/"
S = requests.Session(); S.headers["User-Agent"] = "SwordRefFetcher/1.0 (your-real-email@example.com)"
QUERIES = ["sword", "sabre", "rapier", "cutlass", "smallsword", "backsword", "hanger", "broadsword", "longsword", "two-handed sword", "claymore", "katana",
           "cavalry sword", "naval sword", "dress sword", "hunting sword", "dagger", "dirk", "stiletto", "main gauche", "scimitar", "kilij", "shamshir", "spadone", "estoc"]
GOOD = re.compile(r"(sword|sabre|saber|rapier|cutlass|dagger|dirk|stiletto|scimitar|kilij|shamshir|talwar|hanger|estoc|katana|wakizashi|tanto|falchion|claymore|main.gauche|spadone)", re.I)
BAD = re.compile(r"(scabbard|sheath|chape|locket|guard only|tsuba|fragment|fitting|model|miniature|toy|print|drawing|painting|photograph|textile)", re.I)
EURO = re.compile(r"(german|italian|french|english|british|spanish|dutch|netherlandish|flemish|swiss|austrian|scottish|swedish|danish|russian|polish|hungarian|american|portuguese|belgian|european|saxon|bohemian)", re.I)

FAILS = [0]                                   # requests that failed for good, in a row: the server is not answering, stop instead of looping
def get(url, **kw):
    if FAILS[0] >= 5: raise SystemExit("The server keeps refusing (5 failed requests in a row). Stopped. Nothing is wrong with your computer; try again later, or skip this script.")
    for i in range(3):
        try:
            r = S.get(url, timeout=60, **kw)
            if r.status_code == 200: FAILS[0] = 0; return r
            if r.status_code in (403, 404, 410): FAILS[0] += 1; return None
            print("HTTP", r.status_code); time.sleep(3 * (i + 1))
        except Exception as e:
            print("network:", type(e).__name__); time.sleep(5 * (i + 1))
    FAILS[0] += 1
    return None

def year(o, k):
    v = o.get(k)
    return v if isinstance(v, int) else None

if __name__ == "__main__":
    meta_path = os.path.join(OUT, "cleveland_swords.json")
    meta = json.load(open(meta_path)) if os.path.exists(meta_path) else {}
    n_non = sum(1 for v in meta.values() if v.get("european") is False)
    for q in QUERIES:
        skip = 0
        while len(meta) < MAX_TOTAL:
            r = get(API, params={"q": q, "has_image": 1, "cc0": 1, "limit": 100, "skip": skip})
            if r is None: break
            data = r.json().get("data", [])
            if not data: break
            for o in data:
                oid = str(o.get("id"))
                if oid in meta: continue
                dept = str(o.get("department", "")); typ = str(o.get("type", "")); title = o.get("title", "") or ""
                if "arms" not in dept.lower() and "weapon" not in typ.lower(): continue
                if not GOOD.search(title + " " + typ) or BAD.search(title + " " + typ): continue
                end = year(o, "creation_date_latest") or year(o, "creation_date_earliest")
                if end is None or end > MAX_YEAR: continue
                url = ((o.get("images") or {}).get("web") or {}).get("url")
                if not url: continue
                cult = " ".join(o.get("culture") or []) if isinstance(o.get("culture"), list) else str(o.get("culture", ""))
                eu = bool(EURO.search(cult + " " + title))
                if not eu and (n_non >= NONEURO_MAX or re.search(r"dagger|knife|dirk", title, re.I)): continue
                ir = get(url)
                if ir is None: continue
                try:
                    p = os.path.join(OUT, oid + ".jpg")
                    if Image:
                        im = Image.open(io.BytesIO(ir.content)).convert("RGB"); k = MAXSIDE / max(im.size)
                        if k < 1: im = im.resize((int(im.width * k), int(im.height * k)), Image.LANCZOS)
                        im.save(p + ".tmp", "JPEG", quality=80)
                    else:
                        open(p + ".tmp", "wb").write(ir.content)
                    os.replace(p + ".tmp", p)
                except Exception as e:
                    print("image problem", oid, e); continue
                n_non += 0 if eu else 1
                meta[oid] = {"id": oid, "title": title, "date": o.get("creation_date", ""), "earliest": o.get("creation_date_earliest"), "latest": o.get("creation_date_latest"),
                             "culture": cult, "technique": o.get("technique", ""), "measurements": o.get("measurements", ""), "department": dept,
                             "accession": o.get("accession_number", ""), "url": o.get("url", ""), "european": eu}
                print(f"[{len(meta)}] {title[:60]} | {o.get('creation_date','')} | {str(o.get('measurements',''))[:50]}", flush=True)
                if len(meta) % 20 == 0: json.dump(meta, open(meta_path, "w"), indent=1)
                time.sleep(0.3)
            skip += 100
        print("query done:", q, len(meta), flush=True)
    json.dump(meta, open(meta_path, "w"), indent=1)
    print("done:", len(meta), "swords")
