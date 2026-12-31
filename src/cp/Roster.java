package cp;

import cp.yard.Js;
import java.util.*;

/** The crew the player owns, kept between battles (the app loads and saves the JSON): every sailor with a name, a weapon in each hand, and a skill that grows by surviving and fighting.
 *  Sailors are ABOARD (they sail, up to the ship's bunks) or in the TAVERN (the reserve, like the warehouse but for people). Weapons come from a STOCK (the store will fill it later).
 *  A sailor who dies is gone, with the weapons; survivors, even those pulled from the water, stay on the roster. */
public final class Roster {
  /** the game's roster (the application replaces it with the saved one) */
  public static Roster R;
  /** strength is trained by labour (hauling, kegs, plugging leaks, gun work) and by fighting; it has a very high cap: STR_CAP times a novice's force at the top (a man of the strongest tier). TIERS are the steps the stronger-looking art will use */
  public static final double BRAWN_SCALE = 300, STR_CAP = 3.0; public static final int TIERS = 6;
  public static double might(double brawn) { return 1 - Math.exp(-Math.max(0, brawn) / BRAWN_SCALE); }
  public static double strMul(double brawn) { return 1 + (STR_CAP - 1) * might(brawn); }
  public static int tierOf(double brawn) { return Math.min(TIERS - 1, (int) (might(brawn) * TIERS)); }
  /** the captain's own training (he is no roster sailor) */
  public double captainBrawn;
  public static final double XP_BATTLE = 10, XP_HIT = 1, XP_KILL = 6, XP_DODGE = 4, XP_SCALE = 80;
  public static final String[] RANKS = { "Landlubber", "Deckhand", "Able seaman", "Veteran", "Master-at-arms" };
  static final double[] RANK_AT = { 0, .15, .35, .55, .75 };

  public static final class Sailor {
    public int id, fig, battles, kills, rounds; public String name, main, off, job, rload; public double xp, brawn; public boolean aboard = true;
    public double strengthMul() { return strMul(brawn); } public int tier() { return tierOf(brawn); }
    /** days without food (aboard) and the days he can bear it: his own, 2 to 4 weeks */
    public double hunger, starveAt = 14 + 14 * Math.random();
    public double hungry() { return Math.min(1, hunger / starveAt); }
    /** days without lime or lemon juice: scurvy weakens him and kills at SCURVY_FATAL */
    public double scurvy;
    /** cold exposure (days, weighted): hypothermia weakens him and kills at COLD_FATAL; frost 0..1: frostbite, which at 1 costs him fingers or toes for good (maimed) */
    public double cold, frost; public boolean maimed;
    public double coldFrac() { return Math.min(1, cold / COLD_FATAL); }
    public double scurvyFrac() { return Math.min(1, scurvy / SCURVY_FATAL); }
    /** strength in a fight: the hungry and the scurvy-sick are weaker */
    public double vigor() { return (1 - 0.4 * hungry()) * (1 - 0.3 * scurvyFrac()) * (1 - 0.4 * coldFrac()) * (1 - 0.2 * frost) * (maimed ? 0.8 : 1); }
    public double skill() { return 1 - Math.exp(-xp / XP_SCALE); }
    public String rank() { double s = skill(); int r = 0; for (int i = 0; i < RANK_AT.length; i++) if (s >= RANK_AT[i]) r = i; return RANKS[r]; }
    public Weapon mainW() { return main == null ? null : Weapon.get(main); }
    public Weapon offW() { return off == null ? null : Weapon.get(off); }
  }
  /** a captured ship waiting in the port: kept whole (to the shipyard), stripped of its guns, or sold for its parts */
  public static final class Prize { public String name, json; public int cost, guns; public int[] gunTypes = new int[0]; public double hull = 1; public long id;
    /** what the guns alone are worth (before the market's sell-back share) */
    public int gunValue() { int v = 0; for (int t : gunTypes) if (t >= 0 && t < Data.CANNONS.length && Data.CANNONS[t] != null) v += (int) Data.CANNONS[t].cost; return v; }
    /** the hull, masts and fittings: the ship's price less its guns, worth less the more it is shot up */
    public int hullValue() { return (int) Math.max(0, (cost - gunValue()) * Math.max(0.3, hull)); } }
  public final ArrayList<Prize> prizes = new ArrayList<>();
  public final ArrayList<Sailor> sailors = new ArrayList<>(); public final LinkedHashMap<String, Integer> stock = new LinkedHashMap<>(); /** rounds of shot in the stores (load id -> rounds); the guns are in the weapon stock under their own ids */ public final LinkedHashMap<String, Integer> rounds = new LinkedHashMap<>(); public int nextId = 1; public boolean dirty; public double gold;
  /** the calendar (days since the start of the game; it ticks in the menus too), the rations in the hold, and what happened while time passed */
  /** where the ship is on the chart (0 = the cold north edge .. 1 = the tropical south) and whether the crew is under a roof (in port or in a menu): the air they live in */
  public double lat = 0.5; public boolean sheltered = true;
  public double day, food = START_FOOD; public final ArrayList<String> news = new ArrayList<>();
  /** bottles of lime and lemon juice in the hold: a sailor drinks a bottle a week; without it scurvy grows, with it hunger is borne longer */
  /** what warms a man: spirits, hot drinks and fat. The crew takes them from the larder when the air bites */
  public static final String[] WARM = { "rum", "brandy", "madeira", "port", "tea", "coffee", "soup", "condensed", "ginger", "butter", "suet", "muttonsuet", "honey" };
  /** how much a job keeps a man in the open (1 on deck all day, less for the men who work below) */
  static double exposure(String job) { if (job == null) return 0.8; switch (job) { case "sailing_master": case "mate": case "bosun": case "quartermaster": return 1; case "gunner": return 0.7; case "carpenter": return 0.6; case "cooper": case "surgeon": return 0.4; default: return 0.3; } }
  public static double keep = 1;                                  // how well the ship's food furniture keeps the food (1 = barrels only)
  public double citrus = START_CITRUS;
  /** the other foods of the larder, by Food id (units; spoiled by the day, eaten fresh-first) */
  public final LinkedHashMap<String, Double> larder = new LinkedHashMap<>();
  public double stored(String id) { return larder.getOrDefault(id, 0.0); }
  public void store(String id, double n) { double v = Math.max(0, stored(id) + n); if (v < 1e-6) larder.remove(id); else larder.put(id, v); dirty = true; }
  /** sailor-days of food in the hold: the rations and every other food */
  public double feedTotal() { double t = food; for (Map.Entry<String, Double> e : larder.entrySet()) { Food f = Food.get(e.getKey()); if (f != null) t += f.feed * e.getValue(); } return t; }
  /** the artillery forge: metal in the hold (quintals, by Forge.Metal id), the guns being cast, and the guns finished but not yet moved to the warehouse by the application */
  public final LinkedHashMap<String, Double> metal = new LinkedHashMap<>(); public final ArrayList<Forge.Job> forgeQ = new ArrayList<>(); public final LinkedHashMap<Integer, Integer> ready = new LinkedHashMap<>();
  public double metalOf(String id) { return metal.getOrDefault(id, 0.0); }
  public void addMetal(String id, double n) { double v = Math.max(0, metalOf(id) + n); if (v < 1e-6) metal.remove(id); else metal.put(id, v); dirty = true; }
  /** start casting n guns of a design: takes metal and gold now, the guns come after the forge days. Returns "" or the reason it cannot. */
  public String cast(Forge.Gun g, int n) {
    Forge.Stats s = Forge.stats(g); if (!s.ok) return s.problem; if (n < 1) return "Nothing to cast."; double[] nd = Forge.need(g, n);
    if (!Shop.INFINITE && gold < nd[1]) return "Not enough gold (" + (long) nd[1] + " needed" + (nd[2] > 0 ? ", " + (long) Math.ceil(nd[2]) + " quintals of metal to buy" : "") + ").";
    addMetal(g.metal, -nd[3]); if (!Shop.INFINITE) gold -= nd[1]; Forge.Job j = new Forge.Job(); j.slot = g.slot; j.n = n; j.total = j.days = Forge.daysFor(g, n); forgeQ.add(j); g.locked = true; dirty = true;
    return "";
  }
  /** melt n cast guns of a design back into metal (the caller takes them out of the warehouse); returns the quintals gained */
  public double melt(Forge.Gun g, int n) { double q = Forge.melt(g) * n; addMetal(g.metal, q); dirty = true; return q; }
  /** erase a design that was cast: the jobs and the finished guns on the way are melted too (the warehouse copies are melted by the caller); returns the quintals gained */
  public double erase(Forge.Gun g) {
    double q = 0, per = Forge.melt(g);
    for (Iterator<Forge.Job> it = forgeQ.iterator(); it.hasNext(); ) { Forge.Job j = it.next(); if (j.slot == g.slot) { q += Forge.stats(g).units * j.n; it.remove(); } }
    Integer r = ready.remove(g.slot); if (r != null) q += per * r;
    addMetal(g.metal, q); Forge.GUNS.remove(g); if (g.slot >= 0) Data.CANNONS[g.slot] = null; dirty = true; return q;
  }
  public static final double START_FOOD = 360, EAT_PER_DAY = 1, START_CITRUS = 60, CITRUS_WEEK = 7, SCURVY_FATAL = 63, CITRUS_HUNGER = 0.67, COLD_FATAL = 12;

  public Roster() { newGame(); }
  static final String[] FIRST = { "Diego", "Mateo", "Jack", "Tom", "Alonso", "Pedro", "Will", "Hugo", "Samuel", "Bartolo", "Ezra", "Nico", "Jorge", "Ned", "Esteban", "Cyrus", "Luis", "Roberto", "Henry", "Ignacio", "Silas", "Tobias", "Rafael", "Gideon", "Andres", "Caleb", "Joaquin", "Felix", "Amos", "Lorenzo" };
  static final String[] LAST = { "Vega", "Morgan", "Reyes", "Hawkins", "Cruz", "Blackwood", "Ortega", "Flint", "Navarro", "Teach", "Salazar", "Rackham", "Mendoza", "Drake", "Castillo", "Bonny", "Herrera", "Kidd", "Rojas", "Avery", "Pinzon", "Wren", "Castro", "Silver" };
  public static String name(Random r) { return FIRST[r.nextInt(FIRST.length)] + " " + LAST[r.nextInt(LAST.length)]; }
  public static Sailor make(Random r, int id) { Sailor s = new Sailor(); s.id = id; s.name = name(r); s.fig = r.nextInt(CrewFigs()); return s; }
  static int CrewFigs() { return 40; }       // the sheet has 40 figures (the rig wraps if it ever has fewer)
  static { R = new Roster(); }

  /** a new game: thirty sailors, a stock of weapons, the first of them armed */
  public void newGame() {
    captainBrawn = 0; sailors.clear(); stock.clear(); rounds.clear(); rounds.put("ball", 40); nextId = 1; Random r = new Random(7);
    String[][] st = { { "arming", "24" }, { "sabre", "6" }, { "basket", "4" }, { "rapier", "3" }, { "rapier_cage", "3" }, { "dirk", "6" }, { "stiletto", "4" }, { "longsword", "3" }, { "longsword2", "2" }, { "zweihander", "1" }, { "flamberge", "1" }, { "spear", "3" }, { "halberd", "3" }, { "morning_star", "3" }, { "boarding_bill", "16" }, { "cavalry_sabre", "4" }, { "katana", "2" }, { "claymore", "2" }, { "chain", "2" }, { "pistol", "12" } };
    for (String[] e : st) stock.put(e[0], Integer.parseInt(e[1]));
    for (int i = 0; i < 30; i++) { Sailor s = make(r, nextId++); sailors.add(s); if (i >= 20) s.aboard = false; if (i < 20) equip(s, 0, "arming"); else if (i < 26) equip(s, 0, "sabre"); if (i < 8) equip(s, 1, "pistol"); else if (i < 16) equip(s, 1, "boarding_bill"); }
    day = 0; food = START_FOOD; citrus = START_CITRUS; larder.clear(); news.clear(); Forge.clear(); metal.clear(); forgeQ.clear(); ready.clear(); metal.put("iron", 400.0); metal.put("sand", 8.0); Jobs.autoAssign(this);
    dirty = true;
  }
  /** a gun (or any weapon) is the player's: in the stock or in a sailor's hand */
  public boolean owns(String id) { if (stock(id) > 0) return true; for (Sailor s : sailors) if (id.equals(s.main) || id.equals(s.off)) return true; return false; }
  public int stock(String id) { return stock.getOrDefault(id, 0); }
  public int aboardCount() { int n = 0; for (Sailor s : sailors) if (s.aboard) n++; return n; }
  public List<Sailor> aboard() { ArrayList<Sailor> l = new ArrayList<>(); for (Sailor s : sailors) if (s.aboard) l.add(s); return l; }
  public Sailor byId(int id) { for (Sailor s : sailors) if (s.id == id) return s; return null; }

  /** put a weapon (an id, or null for bare hands) in a hand (0 main, 1 other); the old one goes back to the stock. A two-hander frees the other hand. False when there is none in stock or it does not fit. */
  public boolean equip(Sailor s, int hand, String id) {
    Weapon w = id == null ? null : Weapon.get(id);
    if (id != null && (w == null || w.prop || stock(id) <= 0)) return false;
    if (hand == 1 && w != null && w.hands == 2) return false;                      // a two-hander has no off hand use
    if (hand == 1 && s.main != null && Weapon.get(s.main) != null && Weapon.get(s.main).hands == 2) return false;
    String old = hand == 0 ? s.main : s.off; if (old != null) stock.merge(old, 1, Integer::sum);
    if (id != null) stock.merge(id, -1, Integer::sum);
    if (hand == 0) { s.main = id; if (w != null && w.hands == 2 && s.off != null) { stock.merge(s.off, 1, Integer::sum); s.off = null; } } else s.off = id;
    dirty = true; return true;
  }
  /** the weapons a hand can take now: the one it holds and everything in stock that fits (a pistol alone in the main hand is allowed) */
  public List<String> choices(Sailor s, int hand) {
    ArrayList<String> l = new ArrayList<>(); l.add(null);
    String held = hand == 0 ? s.main : s.off;
    for (Weapon w : Weapon.all()) {
      if (w.prop) continue; if (hand == 1 && w.hands == 2) continue;
      if (w.id.equals(held) || stock(w.id) > 0) l.add(w.id);
    }
    return l;
  }
  /** the chance, each minute in the water, that a man (of this swimming skill) loses his strength and goes under: 5% for the best swimmer, 30% for the worst. The wounded and the chilled are likelier. */
  public static double drownChance(double skill) { return 0.30 - 0.25 * Math.max(0, Math.min(1, skill)); }
  public static double drownPerMinute(double skill, double hpFrac, double chill) { return Math.min(0.9, drownChance(skill) * (1 + 0.8 * (1 - Math.max(0, Math.min(1, hpFrac)))) * (1 + Math.max(0, Math.min(1, chill))) * Crew.DROWN_SCALE); }

  /** after a battle: the dead are struck off (weapons lost with them); every survivor gains experience and the battle. victory adds a little. */
  public void settle(Collection<Sailor> survivors, Collection<Sailor> dead, boolean victory) {
    for (Sailor s : dead) sailors.remove(s);
    for (Sailor s : survivors) { s.battles++; s.xp += XP_BATTLE + (victory ? 4 : 0); }
    dirty = true;
  }

  // ---- time and food
  /** time passes (days): the rations are eaten and spoil, hunger grows when the hold is empty, and a sailor who bears it no longer dies. Jobs: the quality of the jobs of the sailors aboard. */
  public void tick(double days) { tick(days, null); }
  public void tick(double days, double[] q) {
    if (days <= 0) return; day += days; forgeTick(days); List<Sailor> crew = aboard(); if (q == null) q = Jobs.quality(crew);
    food -= food * (1 - Math.exp(-Jobs.spoil(q) * keep * days));                                              // barrels: what spoils
    double rel = Jobs.spoil(q) / 0.008 * keep;                                                                  // the cooper's effect on every other food (1 at a normal cooper)
    for (Iterator<Map.Entry<String, Double>> it = larder.entrySet().iterator(); it.hasNext(); ) { Map.Entry<String, Double> e = it.next(); Food f = Food.get(e.getKey()); if (f == null) { it.remove(); continue; } double v = e.getValue() * Math.exp(-f.spoil * rel * days); if (v < 1e-4) it.remove(); else e.setValue(v); }
    double need = crew.size() * EAT_PER_DAY * Jobs.meals(q) * Jobs.waste(q) * days, left = need, protect = 0;
    if (left > 0 && !larder.isEmpty()) {                                                                 // the cook serves what spoils fastest first
      ArrayList<Food> order = new ArrayList<>(); for (String id : larder.keySet()) { Food f = Food.get(id); if (f != null && f.feed > 0) order.add(f); }
      order.sort((a, b) -> Double.compare(b.eatKey(), a.eatKey()));
      for (Food f : order) { if (left <= 1e-9) break; double have = larder.get(f.id), u = Math.min(have, left / f.feed); left -= u * f.feed; protect += u * f.c; if (have - u < 1e-4) larder.remove(f.id); else larder.put(f.id, have - u); }
    }
    double eatenR = Math.min(food, left); food -= eatenR; left -= eatenR; double unfed = need > 0 ? left / need : 0;
    if (food < 1e-6) food = 0; boolean changed = false;
    double pneed = crew.size() * Jobs.waste(q) * days, gap = Math.max(0, pneed - protect), cdrunk = Math.min(citrus, gap / CITRUS_WEEK); citrus -= cdrunk; if (citrus < 1e-6) citrus = 0;      // fresh food cures first, the juice covers the rest
    double cdry = pneed > 0 ? Math.max(0, 1 - (protect + cdrunk * CITRUS_WEEK) / pneed) : 0, covered = pneed > 0 ? 1 - cdry : 0;
    double slow = citrus > 0 || covered > 0.5 ? CITRUS_HUNGER : 1;                                          // with juice or fresh fruit, hunger is borne longer
    double temp = Weather.tempAt(lat, (day - Math.floor(day)) * 24, 0, day), cK = Weather.coldKAt(temp), warm = 0;                  // the air, how bitter it is, and how much of the crew's need for something hot is met
    if (cK > 0.05 && !sheltered && !crew.isEmpty()) { double want = crew.size() * days * 0.5 * cK, got = 0; for (String id : WARM) { if (got >= want) break; Double have = larder.get(id); if (have == null || have <= 0) continue; double u = Math.min(have, want - got); got += u; if (have - u < 1e-4) larder.remove(id); else larder.put(id, have - u); } warm = want > 0 ? Math.min(1, got / want) : 0; }
    for (Iterator<Sailor> it = sailors.iterator(); it.hasNext(); ) {
      Sailor s = it.next(); if (s.aboard && s.maimed == false && s.frost >= 1) { s.maimed = true; s.frost = 0.3; news.add(s.name + " lost fingers and toes to the frost."); while (news.size() > 8) news.remove(0); changed = true; }
      if (s.aboard && cK > 0.05 && !sheltered) { double ex = exposure(s.job); s.cold += days * cK * ex * 1.4 * (1 - 0.8 * warm); if (temp < -2 && s.cold > 0.35 * COLD_FATAL) s.frost += days * 0.25 * ex * (1 - 0.6 * warm); }
      else if (s.aboard) { s.cold = Math.max(0, s.cold - (sheltered ? 3 : 2) * days); if (!s.maimed || s.frost > 0.3) s.frost = Math.max(s.maimed ? 0.3 : 0, s.frost - 0.3 * days); }
      if (s.aboard && s.cold >= COLD_FATAL) { news.add(s.name + " froze to death, may he rest."); while (news.size() > 8) news.remove(0); it.remove(); changed = true; continue; }
      if (!s.aboard) { if (s.hunger > 0) s.hunger = Math.max(0, s.hunger - 2 * days); continue; }
      if (unfed > 0) s.hunger += days * unfed * slow; else s.hunger = Math.max(0, s.hunger - 2 * days);
      if (cdry > 0) s.scurvy += days * cdry; else s.scurvy = Math.max(0, s.scurvy - 3 * days);
      if (s.scurvy >= SCURVY_FATAL) { news.add(s.name + " died of scurvy, may he rest."); while (news.size() > 8) news.remove(0); it.remove(); changed = true; continue; }
      if (s.hunger >= s.starveAt) { news.add(s.name + " starved, may he rest (" + (int) Math.round(s.hunger) + " days without food)."); while (news.size() > 8) news.remove(0); it.remove(); changed = true; }
    }
    dirty = dirty || changed || (int) day != (int) (day - days);
  }
  void forgeTick(double days) {
    for (Iterator<Forge.Job> it = forgeQ.iterator(); it.hasNext(); ) { Forge.Job j = it.next(); j.days -= days; if (j.days > 0) continue; it.remove(); Forge.Gun g = Forge.bySlot(j.slot); if (g == null) continue;
      g.made += j.n; ready.merge(j.slot, j.n, Integer::sum); news.add("The forge finished " + j.n + " x " + g.name + "."); while (news.size() > 8) news.remove(0); dirty = true; }
  }
  /** days of juice left for the crew aboard */
  public double citrusDays() { int n = aboardCount(); return n == 0 ? 1e9 : citrus * CITRUS_WEEK / n; }
  /** days of food left for the crew aboard */
  public double foodDays() { int n = aboardCount(); return n == 0 ? 1e9 : feedTotal() / (n * EAT_PER_DAY); }
  public String dateLabel() { int d = (int) day; return "Day " + (d + 1) + "  (week " + (d / 7 + 1) + ")"; }

  // ---- saving
  public String toJson() {
    Map<String, Object> m = new LinkedHashMap<>(); ArrayList<Object> l = new ArrayList<>();
    for (Sailor s : sailors) { Map<String, Object> o = new LinkedHashMap<>(); o.put("id", (double) s.id); o.put("name", s.name); o.put("fig", (double) s.fig); o.put("main", s.main); o.put("off", s.off); o.put("xp", s.xp); if (s.brawn > 0) o.put("brawn", s.brawn); o.put("battles", (double) s.battles); o.put("kills", (double) s.kills); o.put("rounds", (double) s.rounds); if (s.rload != null) o.put("rload", s.rload); if (s.job != null) o.put("job", s.job); o.put("hunger", s.hunger); o.put("scurvy", s.scurvy); if (s.cold > 0) o.put("cold", s.cold); if (s.frost > 0) o.put("frost", s.frost); if (s.maimed) o.put("maimed", true); o.put("starveAt", s.starveAt); o.put("aboard", s.aboard); l.add(o); }
    ArrayList<Object> pz = new ArrayList<>(); for (Prize z : prizes) { Map<String, Object> o = new LinkedHashMap<>(); o.put("name", z.name); o.put("json", z.json); o.put("cost", (double) z.cost); o.put("hull", z.hull); o.put("id", (double) z.id); ArrayList<Object> gt = new ArrayList<>(); for (int t : z.gunTypes) gt.add((double) t); o.put("guns", gt); pz.add(o); } m.put("prizes", pz);
    m.put("sailors", l); m.put("captainBrawn", captainBrawn); Map<String, Object> st = new LinkedHashMap<>(); for (Map.Entry<String, Integer> e : stock.entrySet()) st.put(e.getKey(), (double) e.getValue()); m.put("stock", st); Map<String, Object> rm = new LinkedHashMap<>(); for (Map.Entry<String, Integer> e : rounds.entrySet()) if (e.getValue() > 0) rm.put(e.getKey(), (double) e.getValue()); m.put("rounds", rm); m.put("next", (double) nextId); m.put("gold", gold); m.put("day", day); m.put("food", food); m.put("citrus", citrus); Map<String, Object> lm = new LinkedHashMap<>(); for (Map.Entry<String, Double> e : larder.entrySet()) lm.put(e.getKey(), e.getValue()); m.put("larder", lm); m.put("forge", Forge.toJson()); Map<String, Object> mm = new LinkedHashMap<>(); for (Map.Entry<String, Double> e : metal.entrySet()) mm.put(e.getKey(), e.getValue()); m.put("metal", mm);
    ArrayList<Object> ql = new ArrayList<>(); for (Forge.Job j : forgeQ) { Map<String, Object> o = new LinkedHashMap<>(); o.put("slot", (double) j.slot); o.put("n", (double) j.n); o.put("days", j.days); o.put("total", j.total); ql.add(o); } m.put("queue", ql); Map<String, Object> rd = new LinkedHashMap<>(); for (Map.Entry<Integer, Integer> e : ready.entrySet()) rd.put(String.valueOf(e.getKey()), (double) e.getValue()); m.put("ready", rd);
    return Js.str(m);
  }
  public void fromJson(String json) {
    try {
      Map<String, Object> m = Js.O(Js.parse(json)); if (m == null) return; List<Object> l = Js.L(m.get("sailors")); if (l == null) return; captainBrawn = Js.n(m, "captainBrawn", 0);
      ArrayList<Sailor> read = new ArrayList<>();
      for (Object o : l) { Map<String, Object> e = Js.O(o); if (e == null) continue; Sailor s = new Sailor(); s.id = (int) Js.n(e, "id", read.size() + 1); s.name = e.get("name") instanceof String ? (String) e.get("name") : "Sailor"; s.fig = (int) Js.n(e, "fig", 0);
        s.main = e.get("main") instanceof String ? (String) e.get("main") : null; s.off = e.get("off") instanceof String ? (String) e.get("off") : null; s.xp = Js.n(e, "xp", 0); s.brawn = Js.n(e, "brawn", 0); s.battles = (int) Js.n(e, "battles", 0); s.kills = (int) Js.n(e, "kills", 0); s.rounds = (int) Js.n(e, "rounds", 0); s.rload = e.get("rload") instanceof String ? (String) e.get("rload") : null; s.job = e.get("job") instanceof String ? (String) e.get("job") : null; s.hunger = Js.n(e, "hunger", 0); s.scurvy = Js.n(e, "scurvy", 0); s.cold = Js.n(e, "cold", 0); s.frost = Js.n(e, "frost", 0); s.maimed = Boolean.TRUE.equals(e.get("maimed")); s.starveAt = Js.n(e, "starveAt", 14 + 14 * Math.random()); s.aboard = !Boolean.FALSE.equals(e.get("aboard")); read.add(s); }
      Map<String, Object> st = Js.O(m.get("stock")); LinkedHashMap<String, Integer> sk = new LinkedHashMap<>(); if (st != null) for (Map.Entry<String, Object> e : st.entrySet()) sk.put(e.getKey(), (int) Js.n(e.getValue(), 0));
      prizes.clear(); List<Object> pl = Js.L(m.get("prizes")); if (pl != null) for (Object o : pl) { Map<String, Object> e = Js.O(o); if (e == null || !(e.get("json") instanceof String)) continue; Prize z = new Prize(); z.name = e.get("name") instanceof String ? (String) e.get("name") : "Prize"; z.json = (String) e.get("json"); z.cost = (int) Js.n(e, "cost", 0); z.hull = Js.n(e, "hull", 1); z.id = (long) Js.n(e, "id", prizes.size() + 1); List<Object> gl = Js.L(e.get("guns")); if (gl != null) { z.gunTypes = new int[gl.size()]; for (int i = 0; i < z.gunTypes.length; i++) z.gunTypes[i] = (int) Js.n(gl.get(i), 0); } prizes.add(z); }
      sailors.clear(); sailors.addAll(read); stock.clear(); stock.putAll(sk); rounds.clear(); { Map<String, Object> rm = Js.O(m.get("rounds")); if (rm != null) for (Map.Entry<String, Object> e : rm.entrySet()) rounds.put(e.getKey(), (int) Js.n(e.getValue(), 0)); else rounds.put("ball", 40); } nextId = (int) Js.n(m, "next", read.size() + 1); gold = Js.n(m, "gold", 0); day = Js.n(m, "day", 0); food = Js.n(m, "food", START_FOOD); citrus = Js.n(m, "citrus", START_CITRUS);
      Forge.fromJson(Js.L(m.get("forge"))); metal.clear(); Map<String, Object> mm = Js.O(m.get("metal")); if (mm != null) for (Map.Entry<String, Object> e : mm.entrySet()) { double v = Js.n(e.getValue(), 0); if (v > 0) metal.put(e.getKey(), v); } else metal.put("iron", 400.0);
      forgeQ.clear(); List<Object> ql = Js.L(m.get("queue")); if (ql != null) for (Object o : ql) { Map<String, Object> e = Js.O(o); if (e == null) continue; Forge.Job j = new Forge.Job(); j.slot = (int) Js.n(e, "slot", -1); j.n = (int) Js.n(e, "n", 0); j.days = Js.n(e, "days", 1); j.total = Js.n(e, "total", j.days); if (Forge.bySlot(j.slot) != null && j.n > 0) forgeQ.add(j); }
      ready.clear(); Map<String, Object> rd = Js.O(m.get("ready")); if (rd != null) for (Map.Entry<String, Object> e : rd.entrySet()) { try { int k = Integer.parseInt(e.getKey()); int v = (int) Js.n(e.getValue(), 0); if (v > 0 && Forge.bySlot(k) != null) ready.put(k, v); } catch (NumberFormatException x) { /* skip */ } }
      larder.clear(); Map<String, Object> lm = Js.O(m.get("larder")); if (lm != null) for (Map.Entry<String, Object> e : lm.entrySet()) { double v = Js.n(e.getValue(), 0); if (v > 0 && Food.get(e.getKey()) != null) larder.put(e.getKey(), v); }
    } catch (RuntimeException e) { /* a bad file keeps the starting crew */ }
  }

  /** the crew of an enemy or allied ship: made fresh each battle, not kept */
  public static ArrayList<Sailor> randomCrew(int n, Random r, double skillLo, double skillHi) {
    ArrayList<Sailor> l = new ArrayList<>();
    for (int i = 0; i < n; i++) {
      Sailor s = make(r, -1 - i); double sk = skillLo + (skillHi - skillLo) * r.nextDouble(); s.xp = -Math.log(1 - Math.min(0.95, sk)) * XP_SCALE;
      double d = r.nextDouble();
      if (d < .40) s.main = r.nextBoolean() ? "arming" : "sabre"; else if (d < .50) s.main = "basket"; else if (d < .62) { s.main = r.nextBoolean() ? "rapier" : "rapier_cage"; if (r.nextBoolean()) s.off = "dirk"; }
      else if (d < .72) { s.main = "sabre"; s.off = "pistol"; } else if (d < .80) s.main = "pistol"; else if (d < .85) s.main = r.nextBoolean() ? "longsword" : "longsword2"; else if (d < .90) s.main = r.nextBoolean() ? "spear" : "halberd";
      else if (d < .94) s.main = "morning_star"; else if (d < .96) s.main = "zweihander"; else if (d < .985) { s.main = "stiletto"; } /* the rest fight bare-handed */
      l.add(s);
    }
    return l;
  }
}
