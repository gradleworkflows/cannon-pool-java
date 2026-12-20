print("MISSING TYPES SCRIPT (v9): katana family, dao, montante/espadon, machete, cutlass, hammers, maces, flails, pikes")
import csv, os, time, requests
from collections import Counter

OUT = "cc0_missing"
os.makedirs(OUT, exist_ok=True)

# ---- 1) Commons categories (subcategories followed automatically, SUB_DEPTH levels) ----
CATEGORIES = [
    "Category:Main-gauche_daggers", "Category:Parrying_daggers", "Category:Left-hand_daggers", "Category:Rondel_daggers", "Category:Cinquedeas", "Category:Sword_breakers", "Category:Pata_(weapon)", "Category:Katar_(dagger)",
    "Category:Katanas", "Category:Tachi", "Category:Tantōs", "Category:Wakizashi", "Category:Nodachi", "Category:Ōdachi", "Category:Japanese_swords", "Category:Nihontō",
    "Category:Dao_(sword)", "Category:Chinese_swords", "Category:Jian",
    "Category:Montantes", "Category:Spadone", "Category:Two-handed_swords", "Category:Zweihänders", "Category:Claymores", "Category:Executioner's_swords",
    "Category:Machetes", "Category:Cutlasses", "Category:Naval_cutlasses", "Category:Bowie_knives",
    "Category:War_hammers", "Category:Warhammers", "Category:Maces", "Category:Flails", "Category:Morning_stars", "Category:Pikes_(weapons)", "Category:Pikes", "Category:Poleaxes", "Category:Ball_and_chain",
]

# ---- 2) Free-text file searches (catch what the categories miss) ----
SEARCHES = [
    "main gauche", "main-gauche dagger", "parrying dagger", "left-hand dagger", "left hand dagger bell guard", "cup-hilted dagger", "shell guard dagger", "Spanish left-hand dagger", "Italian left-hand dagger", "dague", "linkhanddolch", "Linkhanddolch", "parrying sword", "sword breaker", "swordbreaker dagger", "triple blade dagger", "gauntlet sword", "pata sword", "katar", "rondel dagger", "cinquedea", "ear dagger", "baselard", "swept hilt dagger", "knuckle guard dagger", "trench knife", "dirk",
    "katana", "katana museum", "tachi sword", "wakizashi", "tanto dagger", "nodachi", "odachi", "dao sabre", "Chinese dao sword", "liuyedao",
    "montante", "montante sword", "espadon", "espadón", "spadone", "spada a due mani", "zweihänder", "two-handed sword", "claymore", "executioner's sword", "Richtschwert",
    "machete", "cutlass", "naval cutlass", "boarding cutlass", "pirate cutlass",
    "war hammer", "warhammer medieval", "lucerne hammer", "mace medieval", "flanged mace", "flail weapon", "morning star weapon", "ball and chain weapon", "military flail",
    "pike weapon", "pike 17th century", "poleaxe", "boarding pike",
]
SEARCH_PER = 40

MAX_TOTAL = 900
SUB_DEPTH = 1
MAX_PER_CAT = 40
THUMB_WIDTH = 1280    # allowed: 250, 330, 500, 960, 1280, 1920 (use 1280 if slow or many errors)
ACCEPT = ("cc0", "public domain", "pd")   # CC0 or public domain only
import sys
if "--allow-by" in sys.argv:       # also CC BY and CC BY-SA: needs a credit line (artist + license are saved in LICENSE_AUDIT_LOG.csv) and BY-SA asks the same licence for changed copies
    ACCEPT = ACCEPT + ("cc by",)
# titles containing these are skipped (not swords / not useful)
SKIP_WORDS = ("reenact", "fencing", "tournament", "festival", "scabbard only", "kendo", "cosplay", "tattoo", "logo", "coat of arms", "flag")

API = "https://commons.wikimedia.org/w/api.php"
HEAD = {"User-Agent": "WeaponRefFetcher/1.0 (your-real-email@example.com)"}  # put a real contact here
S = requests.Session(); S.headers.update(HEAD)

def api(params):
    for i in range(6):
        try:
            r = S.get(API, params={**params, "format": "json"}, timeout=120)
        except Exception as e:
            print("network problem, retrying:", type(e).__name__); time.sleep(5 * (i + 1)); continue
        if r.status_code == 200:
            j = r.json()
            if "error" in j: print("API ERROR:", j["error"].get("info")); return {}
            return j
        print("HTTP", r.status_code, r.text[:200].replace("\n", " "))
        time.sleep(3 * (i + 1))
    return {}

def subcats(cat):
    out, cont = [], {}
    while True:
        d = api({"action": "query", "list": "categorymembers", "cmtitle": cat, "cmtype": "subcat", "cmlimit": 500, **cont})
        out += [m["title"] for m in d.get("query", {}).get("categorymembers", [])]
        if "continue" not in d: return out
        cont = d["continue"]

def cat_files(cat):
    cont, n = {}, 0
    while n < MAX_PER_CAT:
        d = api({"action": "query", "generator": "categorymembers", "gcmtitle": cat, "gcmtype": "file", "gcmlimit": 20,
                 "prop": "imageinfo", "iiprop": "url|extmetadata", "iiurlwidth": THUMB_WIDTH, **cont})
        for p in d.get("query", {}).get("pages", {}).values():
            n += 1; yield p
        if "continue" not in d: return
        cont = d["continue"]

def search_files(term):
    cont, n = {}, 0
    while n < SEARCH_PER:
        d = api({"action": "query", "generator": "search", "gsrsearch": term + " filetype:bitmap", "gsrnamespace": 6, "gsrlimit": 20,
                 "prop": "imageinfo", "iiprop": "url|extmetadata", "iiurlwidth": THUMB_WIDTH, **cont})
        for p in d.get("query", {}).get("pages", {}).values():
            n += 1; yield p
        if "continue" not in d: return
        cont = d["continue"]

def walk(cat, depth, seen):
    if cat in seen: return
    seen.add(cat); yield cat
    if depth > 0:
        for s in subcats(cat): yield from walk(s, depth - 1, seen)

done, rows, seen = set(), [], set()
LIC = Counter(); NSEEN = 0; REJ = Counter(); SAMPLE = {}

def take(p, source):
    """returns 1 if kept"""
    global NSEEN
    pid = p.get("pageid")
    if pid in done or not p.get("imageinfo"): return 0
    info = p["imageinfo"][0]; meta = info.get("extmetadata", {})
    lic = meta.get("LicenseShortName", {}).get("value", "").strip()
    LIC[lic or "(none)"] += 1; NSEEN += 1
    if not lic.lower().startswith(ACCEPT): REJ["license"] += 1; return 0
    title = p.get("title", "").lower()
    if any(w in title for w in SKIP_WORDS): REJ["skipword"] += 1; return 0
    url = info.get("thumburl") or info.get("url")
    if not url or not url.split("?")[0].lower().endswith((".jpg", ".jpeg", ".png")):
        REJ["extension"] += 1; SAMPLE.setdefault("extension", url); return 0
    name = "".join(c if c.isalnum() or c in "._-" else "_" for c in p["title"].replace("File:", ""))[:80]
    path = os.path.join(OUT, f"{pid}_{name}")
    if not os.path.exists(path):
        ok = False
        for wait in (0, 3, 10, 30, 60):
            time.sleep(wait)
            try:
                r = S.get(url, timeout=120)
            except Exception as e:                      # dropped connection, timeout, reset...
                print("download error, retrying:", type(e).__name__, url[-50:]); continue
            if r.status_code == 200 and r.content: ok = True; break
            print("download", r.status_code, url[-60:])
            if r.status_code not in (429, 503): break
        if not ok:
            REJ["download failed"] += 1; SAMPLE.setdefault("download failed", url); return 0
        tmp = path + ".part"; open(tmp, "wb").write(r.content); os.replace(tmp, path); time.sleep(1.0)
    done.add(pid)
    rows.append({"pageID": pid, "filename": os.path.basename(path), "source": source, "license": lic,
                 "licenseURL": meta.get("LicenseUrl", {}).get("value", ""),
                 "artist": meta.get("Artist", {}).get("value", "")[:120],
                 "sourcePage": info.get("descriptionurl"), "imageURL": info.get("url")})
    print(f"[{lic}] {name}")
    if len(rows) % 25 == 0: save_log()
    return 1

def save_log():
    if rows:
        with open(os.path.join(OUT, "LICENSE_AUDIT_LOG.csv"), "w", newline="", encoding="utf-8") as f:
            w = csv.DictWriter(f, fieldnames=list(rows[0])); w.writeheader(); w.writerows(rows)

EMPTY = []
import atexit; atexit.register(save_log)
for top in CATEGORIES:
    if len(done) >= MAX_TOTAL: break
    got = 0
    for cat in walk(top, SUB_DEPTH, seen):
        for p in cat_files(cat):
            if len(done) >= MAX_TOTAL: break
            got += take(p, cat)
    if got == 0: EMPTY.append(top)
    print(f"== {top}: {got} kept (seen {NSEEN}) REJECTED: {dict(REJ)}")

for term in SEARCHES:
    if len(done) >= MAX_TOTAL: break
    got = 0
    for p in search_files(term):
        if len(done) >= MAX_TOTAL: break
        got += take(p, "search:" + term)
    print(f"== search '{term}': {got} kept (seen {NSEEN}) REJECTED: {dict(REJ)}")

save_log()
print("CATEGORIES WITH NOTHING KEPT (wrong name or no CC0/PD files):", EMPTY)
print("REJECTED:", dict(REJ), SAMPLE)
print(f"Done: {len(rows)} files. Files seen: {NSEEN}. Licenses seen: {LIC.most_common(12)}")
