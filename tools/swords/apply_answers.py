"""Turns assets_src/swords/answers.json (the user's own answers from the label quiz) into overrides.json, drops and extras names.
overrides.json value: "class|Name|hands" (hands may be empty = class default). python3 tools/swords/apply_answers.py [repo_root]"""
import json, os, re, sys
R = sys.argv[1] if len(sys.argv) > 1 else "."; D = os.path.join(R, "assets_src/swords")
ans = json.load(open(os.path.join(D, "answers.json"))); old = json.load(open(os.path.join(D, "overrides.json")))
M = {  # answer text -> (class, name)
 "17th-century european shell-hilted cavalry backsword (or palash)": ("cavalry", "Shell-hilted cavalry backsword"),
 "a distinctive type of north african saber": ("nimcha", "Nimcha"), "nimcha,a distinctive type of north african saber": ("nimcha", "Nimcha"),
 "arming sword": ("arming", "Arming sword"), "basket-hilted broadsword": ("basket", "Basket-hilted broadsword"), "bastard sidesword": ("sidesword", "Bastard sidesword"),
 "big executioner sword": ("exec", "Great executioner's sword"), "bird-head cavalry backsword": ("cavalry", "Bird-head cavalry backsword"), "caucasian qama": ("qama", "Qama"),
 "central european shell-hilted hunting saber/hanger": ("hanger", "Shell-hilted hunting hanger"), "chinese qing-dynasty dao saber": ("dao", "Dao"), "ming-to-qing dynasty chinese dao saber": ("dao", "Dao"),
 "cruciform broadsword": ("arming", "Cruciform broadsword"), "cup-hilt rapier": ("rapier", "Cup-hilt rapier"), "dish-hilt rapier": ("rapier", "Dish-hilt rapier"), "dagger": ("dagger", "Dagger"),
 "doppelhänder": ("doppel", "Doppelhander"), "dusack": ("dusack", "Dusack"), "estoc": ("estoc", "Estoc"), "european asymetrical guard estoc": ("estoc", "Estoc"),
 "european bilobate": ("sidesword", "Bilobate-hilt sword"), "european broadsword": ("arming", "Broadsword"), "european cavalry thrusting sword": ("cavalry", "Cavalry thrusting sword"),
 "european half-basket cavalry backsword / pallasch": ("cavalry", "Half-basket cavalry backsword"), "european heavy cavalry saber": ("cavalry", "Heavy cavalry sabre"),
 "european hunting hanger": ("hanger", "Hunting hanger"), "european lion-head cavalry broadsword": ("cavalry", "Lion-head cavalry broadsword"),
 "european main gauche": ("maing", "Main-gauche"), "european parrying dagger": ("maing", "Parrying dagger"), "left-hand parrying dagger": ("maing", "Left-hand parrying dagger"),
 "main gauche/parying dagger": ("maing", "Main-gauche"), "parying dagger": ("maing", "Parrying dagger"), "pierced-iron main gauche": ("maing", "Pierced-iron main-gauche"),
 "european open-hilted sidesword": ("sidesword", "Open-hilt sidesword"), "european sidesword": ("sidesword", "Sidesword"), "sidesword": ("sidesword", "Sidesword"),
 "european smallsword": ("small", "Smallsword"), "smallsword": ("small", "Smallsword"), "european stirrup-hilted cavalry broadsword": ("cavalry", "Stirrup-hilt cavalry broadsword"),
 "european swept-hilt broadsword": ("sidesword", "Swept-hilt broadsword"), "swept-hilt military broadsword": ("sidesword", "Swept-hilt military broadsword"), "european swept-hilt rapier": ("rapier", "Swept-hilt rapier"),
 "european walloon cavalry broadsword": ("cavalry", "Walloon cavalry broadsword"), "executioner": ("exec", "Executioner's sword"), "executioner sword": ("exec", "Executioner's sword"),
 "heavy executioner sword": ("exec", "Heavy executioner's sword"), "judicial executioner sword": ("exec", "Judicial executioner's sword"), "judicial german executioner's sword": ("exec", "German executioner's sword"),
 "judicial military executioner's sword": ("exec", "Military executioner's sword"), "executioner hanger": ("hanger", "Executioner's hanger"), "executioner's hanger": ("hanger", "Executioner's hanger"),
 "small executioner sword": ("exec", "Small executioner's sword"), "flamberge parrying dagger": ("maing", "Flamberge parrying dagger"), "flamberge rapier": ("rapier", "Flamberge rapier"),
 "fluted-grip hunting hanger with an s-curved/scrolled crossguard and small downturned shell guard": ("hanger", "Hunting hanger"), "gentleman's spadroon": ("cavalry", "Spadroon"), "hanger": ("hanger", "Hanger"),
 "great sword (zweihander)": ("great", "Zweihander"), "bidenhänder(zweihander)": ("great", "Zweihander"), "heavy cavalry palash": ("palash", "Heavy cavalry palash"), "heavy cavalry palash / broadsword": ("palash", "Heavy cavalry palash"),
 "pallasch": ("palash", "Pallasch"), "hungarian hussar palash": ("palash", "Hussar palash"), "hungarian open-hilt szabla": ("karabela", "Szabla"), "italian renaissance cinquedea": ("cinque", "Cinquedea"),
 "karabela / szabla": ("karabela", "Karabela"), "karabela saber": ("karabela", "Karabela"), "karabela-hilted backsword": ("karabela", "Karabela-hilted backsword"),
 "katana": ("katana", "Katana"), "ko-katana": ("katana", "Ko-katana"), "two-handed ō-wakizashi": ("katana", "O-wakizashi"), "longsword": ("long", "Longsword"),
 "ottoman broadsword": ("arming", "Ottoman broadsword"), "ottoman meç": ("arming", "Ottoman mec"), "ottoman yatagan": ("yataghan", "Ottoman yatagan"), "yataghan sword bayonet": ("yataghan", "Yataghan sword-bayonet"),
 "pata": ("pata", "Pata"), "pedang": ("pedang", "Pedang"), "qajar persian shamshir hybrid x european": ("shamshir", "Qajar shamshir (European hybrid)"), "rapier": ("rapier", "Rapier"),
 "schiavona": ("schiavona", "Schiavona"), "shamshir": ("shamshir", "Shamshir"), "shell-guard cavalry backsword": ("cavalry", "Shell-guard cavalry backsword"), "shell-hilted broadsword": ("basket", "Shell-hilted broadsword"),
 "spada a due mani/spadone": ("spadone", "Spadone"), "spadone": ("spadone", "Spadone"), "stiletto": ("stiletto", "Stiletto"), "straight sword cane": ("small", "Sword cane"),
 "straight-bladed palash / qaddara": ("palash", "Qaddara"), "swiss saber": ("cavalry", "Swiss saber"), "three-bar light cavalry saber": ("cavalry", "Light cavalry sabre"),
 "toledo spanish montante": ("montante", "Montante"), "turkish kilij": ("kilij", "Kilij"),
}
DROP = ["drop it", "too old", "excavated"]; DUP = {"sw_ka097", "sw_p005", "sw_p026", "sw_p126", "sw_p127", "sw_p143"}      # same photo as another entry (checked by comparing the pictures)
ov = dict(old); drops = []; hands = {}
for a in ans:
    i = a["id"]
    if not i.startswith("sw_"): continue
    k = i[3:].upper(); t = a["type"].strip().lower(); note = (a.get("note") or "").lower()
    if i in DUP or any(x in t for x in DROP): drops.append(k); ov.pop(k, None); continue
    h = a.get("hands") or ""
    if h == "2" or "half" in note or "near two" in note: h = "2"
    if t in M:
        c, n = M[t]; ov[k] = "%s|%s|%s" % (c, n, h)
    elif t == "(keep)":
        c = (old.get(k) or "").split("|")[0]; ov[k] = "%s|%s|%s" % (c, (old.get(k) or "").split("|")[1] if "|" in (old.get(k) or "") else "", h)
    else: print("UNMAPPED", i, t)
json.dump(ov, open(os.path.join(D, "overrides.json"), "w"), indent=0, sort_keys=True, ensure_ascii=False)
json.dump(sorted(drops), open(os.path.join(D, "drops.json"), "w")); print(len(ov), "overrides;", len(drops), "dropped:", drops)
