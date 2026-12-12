package cp;

import java.util.*;

/** The blacksmiths of the ports. A piece (a kind of shot or a gun) is not on sale: you find a smith at a port, pay him per piece, and he makes it; the first one he makes teaches you the piece (Known).
 *  - every smith has a skill (0..1) and can make the pieces whose difficulty is not above it; the best ones charge a great deal for it but are easy to find (almost every busy port has a master)
 *  - a specialist has a trade of his own: the one piece (a legendary gun, its own shot) nobody else can make, whatever their skill. They live in dangerous waters and forgotten places
 *  - the fee per piece is the cost of the piece times what the smith's name is worth; a specialist asks more for his rarity
 *  The same port always has the same smiths (they come from the port's id). */
public final class Smiths {
  private Smiths() {}
  public static final class Smith {
    public String name, port; public double skill, fee; public String trade;         // trade: the piece key only he can make (null = a general smith)
    public boolean gray;                                                             // the old forge of the gray village: very cheap traditional blades, nothing else, and he trusts anyone's coin
    public String cat = "";                                                          // a smith with a speciality: "ammo", "gun", "arms" (handheld), "fence" (iron railings); "" = a general smith
    public boolean special() { return trade != null; }
    /** lives in a forgotten place: not on any list until the player has heard of him (ASK AROUND) */
    public boolean hidden() { return special() && !Known.heard(Smiths.id(this)); }
    public boolean dealer() { return cat.equals("dealer"); }
    public String title() { return gray ? "Old forge of the gray village" : dealer() ? "Royal foundry agent" : special() ? "Specialist" : cat.equals("ammo") ? "Ammunition smith" : cat.equals("gun") ? "Gunsmith" : cat.equals("arms") ? "Armourer" : cat.equals("fence") ? "Railing smith" : skill >= 0.85 ? "Master smith" : skill >= 0.55 ? "Journeyman smith" : "Village smith"; }
  }
  /** pieces nobody but a specialist can make: the great historic guns and their own shot */
  public static final Set<Integer> LEGEND_GUNS = new LinkedHashSet<>(Arrays.asList(9, 10, 11, 29, 30, 33, 34, 36, 37, 41, 43, 44));
  public static final Set<Integer> LEGEND_AMMO = new LinkedHashSet<>(Arrays.asList(7, 8, 9));
  /** the shot any forge can turn out: everything else is a rare kind (uncommon ones a smith makes only for a customer he trusts, rare ones only a specialist knows) */
  public static final Set<Integer> COMMON_AMMO = new HashSet<>(Arrays.asList(0, 1, 2, 3, 6, 10, 22, 49));
  public static String gunKey(int i) { return "g:" + i; }
  public static String ammoKey(int i) { return "a:" + i; }
  /** 0 common, 1 uncommon (any good smith, for a regular), 2 rare (a specialist only) */
  public static int rarity(String key) {
    if (key.charAt(0) == 'w' || key.charAt(0) == 'f' || key.charAt(0) == 'b' || key.charAt(0) == 'x') return 0; int i = Integer.parseInt(key.substring(2)); if (key.charAt(0) == 'g') return LEGEND_GUNS.contains(i) ? 2 : 0;
    return COMMON_AMMO.contains(i) ? 0 : LEGEND_AMMO.contains(i) || difficulty(key) >= 0.45 ? 2 : 1;
  }
  public static boolean niche(String key) { return rarity(key) == 2; }
  public static List<String> nicheKeys() { ArrayList<String> l = new ArrayList<>(); for (int i = 0; i < Data.CANNONS.length; i++) if (Data.CANNONS[i] != null && LEGEND_GUNS.contains(i)) l.add(gunKey(i)); for (int i = 0; i < Data.AMMO_ITEMS.length; i++) if (niche(ammoKey(i))) l.add(ammoKey(i)); return l; }
  public static String nameOf(String key) {
    char k = key.charAt(0); if (k == 'w') { Shop.Item w = weapon(key); return w == null ? key : w.name; } int i = Integer.parseInt(key.substring(2));
    return k == 'g' ? Data.CANNONS[i].name : k == 'f' ? FENCES[i][0].toString() : k == 'b' ? BELLS[i][0].toString() : k == 'x' ? SEA[i][0].toString() : Data.AMMO_ITEMS[i].name;
  }
  /** iron railings (metal balustrades) for the ship's rails: name, base price, difficulty */
  public static final Object[][] FENCES = { { "Plain iron rail", 30.0, 0.10 }, { "Wrought-iron balustrade", 80.0, 0.30 }, { "Ornate bronze balustrade", 170.0, 0.55 }, { "Gilt filigree balustrade", 420.0, 0.80 } };
  public static String fenceKey(int i) { return "f:" + i; }
  /** the ship's bells: name, base price, difficulty, how high the bell body is (px of the ship's drawing), the weight in kg. A bell hangs where a hand can reach its rope (see Interior.BELL_REACH) */
  public static final Object[][] BELLS = { { "Hand bell", 25.0, 0.10, 14.0, 4.0 }, { "Small brass ship's bell", 70.0, 0.25, 20.0, 12.0 }, { "Bronze ship's bell", 170.0, 0.45, 26.0, 30.0 }, { "Great bronze bell", 420.0, 0.70, 36.0, 90.0 }, { "Charred voodoo bell", 140.0, 0.35, 22.0, 14.0 }, { "Blackened voodoo bell", 260.0, 0.55, 28.0, 34.0 } };
  public static String bellKey(int i) { return "b:" + i; }
  /** the ship's sea gear, made by a smith like a bell: name, base price, difficulty, kind, then for a crane: reach (px the boom carries a load out), the most it lifts (kg), its own weight (kg);
   *  for a boat: length (px), the load it carries (kg), seats. A crane hoists the boat and what it brings (see Salvage); the boat goes where the sea is. */
  public static final Object[][] SEA = {
    { "Light davit", 80.0, 0.25, "crane", 30.0, 120.0, 60.0 }, { "Ship's crane", 210.0, 0.45, "crane", 44.0, 380.0, 190.0 }, { "Heavy derrick", 520.0, 0.70, "crane", 60.0, 1000.0, 520.0 },
    { "Jolly boat", 60.0, 0.20, "boat", 26.0, 140.0, 2.0 }, { "Cutter", 150.0, 0.35, "boat", 34.0, 320.0, 3.0 }, { "Longboat", 330.0, 0.55, "boat", 44.0, 700.0, 4.0 } };
  public static String seaKey(int i) { return "x:" + i; }
  public static boolean isCrane(int i) { return "crane".equals(SEA[i][3]); }
  public static String weaponKey(String id) { return "w:" + id; }
  /** every handheld weapon the game has, as a smith's piece */
  public static List<String> weaponKeys() { ArrayList<String> l = new ArrayList<>(); for (Shop.Item it : Shop.items(Shop.ARMS)) l.add(weaponKey(it.id)); return l; }
  static Shop.Item weapon(String key) { String id = key.substring(2); for (Shop.Item it : Shop.items(Shop.ARMS)) if (it.id.equals(id)) return it; return null; }
  public static String id(Smith s) { return s.port + "/" + s.name; }
  /** the trust (0..4) a smith needs to have in the customer before he makes a piece: grows with how hard it is; the specialist's own trade asks for 3 */
  public static int tier(Smith s, String key) {
    if (s.dealer()) return niche(key) ? 2 : Math.max(0, tier(plain(s), key) - 1);
    if (key.equals(s.trade)) return 3; if (rarity(key) == 1) return 2; double d = difficulty(key);
    return d < 0.2 ? 0 : d < 0.35 ? 1 : d < 0.55 ? 2 : d < 0.75 ? 3 : 4;
  }
  static Smith plain(Smith s) { Smith p = new Smith(); p.port = s.port; p.name = s.name; p.skill = s.skill; return p; }
  /** is the customer trusted enough? (the smith must also be able to make it: canMake) */
  /** the agent of the main port wants forty times the custom of any other smith before he trusts you (he deals in fortunes) */
  public static final double DEALER_SCALE = 40;
  public static int trustOf(Smith s) { if (!s.dealer()) return Known.trust(id(s)); double g = Known.spent(id(s)) / DEALER_SCALE; int l = 0; for (int i = 1; i < Known.TRUST_AT.length; i++) if (g >= Known.TRUST_AT[i]) l = i; return l; }
  /** gold still to spend with him for the next level (0 at the top) */
  public static long toNext(Smith s) { int l = trustOf(s); if (l >= Known.TRUST_AT.length - 1) return 0; return Math.round(Math.max(0, Known.TRUST_AT[l + 1] * (s.dealer() ? DEALER_SCALE : 1) - Known.spent(id(s)))); }
  public static boolean trusted(Smith s, String key) { return s.gray ||  trustOf(s) >= tier(s, key); }
  /** a vague word about a piece, for the pieces you are not yet trusted with: enough to make you want to know */
  public static String hint(String key) {
    if (key.charAt(0) == 'w') return "\"a blade of a better kind...\""; if (key.charAt(0) == 'f') return "\"ironwork fit for a captain's rail...\""; if (key.charAt(0) == 'b') return "\"a bell with a voice that carries across the water...\""; if (key.charAt(0) == 'x') return "\"tackle for lifting and lowering at sea...\""; int i = Integer.parseInt(key.substring(2));
    if (key.charAt(0) == 'g') { Data.Cannon c = Data.CANNONS[i]; return c.len > 250 || c.cost > 3000 ? "\"a gun bigger than any you have seen...\"" : c.cost > 800 ? "\"a heavy gun the old gunners swear by...\"" : "\"a gun of a better make than these...\""; }
    Data.Ammo a = Data.AMMO_ITEMS[i]; if (a.blast != null) return "\"a shot that bursts...\""; if (a.fire != null) return "\"a shot that burns what it touches...\""; if (a.pellets > 0) return "\"a shot that sows the air...\""; return difficulty(key) > 0.6 ? "\"a shot for a gun you have not met...\"" : "\"a kind of shot few sailors know...\"";
  }
  /** how hard a piece is to make, 0..1 (the legendary ones are beyond any general smith) */
  public static double difficulty(String key) {
    char k = key.charAt(0); if (k == 'w') { Shop.Item w = weapon(key); return w == null ? 0.5 : Math.max(0.05, Math.min(0.9, (Math.log(Math.max(8, w.base)) - 2.0) / 3.2)); }
    int i = Integer.parseInt(key.substring(2)); if (k == 'f') return (Double) FENCES[i][2]; if (k == 'b') return (Double) BELLS[i][2]; if (k == 'x') return (Double) SEA[i][2];
    if (k == 'a') return Math.max(0.05, Math.min(0.9, 0.05 + 0.07 * (i == 0 ? 0 : Data.AMMO_META[i][1])));
    return Math.max(0.08, Math.min(0.95, (Math.log(Math.max(60, Data.CANNONS[i].cost)) - 3.5) / 6));
  }
  /** what the piece itself costs in metal and labour, before the smith's name */
  public static double base(String key) {
    char k = key.charAt(0); if (k == 'w') { Shop.Item w = weapon(key); return w == null ? 20 : w.base; } int i = Integer.parseInt(key.substring(2));
    return k == 'a' ? Math.round(2 + Data.AMMO_META[i][1] * 2.5) : k == 'f' ? (Double) FENCES[i][1] : k == 'b' ? (Double) BELLS[i][1] : k == 'x' ? (Double) SEA[i][1] : Math.max(10, Data.CANNONS[i].cost);
  }
  static final java.util.Map<String, String> KIND = new HashMap<>(); static { KIND.put("ammo", "a"); KIND.put("gun", "g"); KIND.put("arms", "w"); KIND.put("fence", "f"); }
  /** the traditional, trustworthy blades the gray forge makes */
  public static final Set<String> TRADITIONAL = new HashSet<>(Arrays.asList("arming", "longsword", "longsword2", "sabre", "spear", "dirk", "halberd"));
  /** a bell of the voodoo kind (the last two of BELLS): no smith casts it; it is only ever won from a voodoo ship (Loot) */
  public static boolean voodoo(String key) { return key.startsWith("b:") && Integer.parseInt(key.substring(2)) >= VOODOO_FROM; }
  public static final int VOODOO_FROM = 4;
  public static boolean canMake(Smith s, String key) {
    if (voodoo(key)) return false;
    if (s.gray) return key.startsWith("w:") && TRADITIONAL.contains(key.substring(2));
    if (s.dealer()) return true;                                                                              // the agent of the main port sells anything, at a price
    if (niche(key)) return key.equals(s.trade); String k = key.substring(0, 1); double d = difficulty(key);
    if (!s.cat.isEmpty()) return (k.equals(KIND.get(s.cat)) || s.cat.equals("fence") && (k.equals("b") || k.equals("x"))) && d <= Math.min(0.9, s.skill + 0.12);           // a trade smith is better at his own kind of work and makes nothing else
    if (s.special()) return key.equals(s.trade) || (k.equals("a") || k.equals("g")) && d <= s.skill;
    return (k.equals("a") || k.equals("g") || s.skill >= 0.85) && d <= s.skill;                              // a general smith does shot and guns; only a master turns his hand to arms and railings
  }
  /** the metal a piece eats (quintals each): the prototypes and legendary guns want steel and bronze hauled to the smith, not just gold */
  public static Map<String, Double> materials(String key) { return materials(key, null); }
  public static Map<String, Double> materials(String key, Smith forSmith) {
    LinkedHashMap<String, Double> m = new LinkedHashMap<>(); if (!niche(key) || forSmith != null && forSmith.dealer()) return m; double d = difficulty(key);       // the agent finds the metal himself (it is in the price) double d = difficulty(key);
    if (key.charAt(0) == 'g') { m.put("steel", Math.ceil(4 + 20 * d)); m.put("bronze", Math.ceil(2 + 8 * d)); } else if (d >= 0.7) m.put("iron", Math.ceil(1 + 4 * d)); return m;
  }
  public static String materialsText(String key) { return materialsText(key, null); }
  public static String materialsText(String key, Smith sm) { StringBuilder b = new StringBuilder(); for (Map.Entry<String, Double> e : materials(key, sm).entrySet()) b.append(b.length() > 0 ? ", " : "").append(Math.round(e.getValue())).append(" ").append(Forge.metal(e.getKey()).name.toLowerCase()); return b.toString(); }

  /** one more rumour for a customer of a trusted smith: that somebody, far away, works with a rare piece (the piece itself stays a hint) */
  public static String rumour(Smith s) { List<String> n = nicheKeys(); if (n.isEmpty()) return null; Random r = new Random(id(s).hashCode()); String k = n.get(r.nextInt(n.size())); return "He has heard of a smith in dangerous waters who works on " + hint(k).replace("\"", "") + ""; }
  /** gold per piece from this smith */
  public static long fee(Smith s, String key) { if (s.gray) return Math.max(1, Math.round(base(key) * 0.4)); if (s.dealer()) return Math.max(1, Math.round(base(key) * (niche(key) ? (key.charAt(0) == 'g' ? 9 : 6) : 2.5))); double m = !s.cat.isEmpty() ? 0.8 + 3.0 * s.skill * s.skill : s.special() ? 2.2 + 2.5 * s.skill : 0.7 + 3.5 * s.skill * s.skill; if (key.equals(s.trade)) m *= 1.8; return Math.max(1, Math.round(base(key) * m)); }
  /** the days a piece takes (0 for shot, which is made while you wait) */
  public static int days(String key) { return key.charAt(0) == 'a' ? 0 : key.charAt(0) == 'w' ? 1 + (int) (3 * difficulty(key)) : (int) Math.ceil(2 + 14 * difficulty(key)); }

  static final String[] FIRST = { "Anselm", "Berta", "Corvin", "Dagny", "Edric", "Fenna", "Gorm", "Hilde", "Ivo", "Jorun", "Kasimir", "Liesl", "Mathis", "Nils", "Osric", "Petra", "Rurik", "Sigrid", "Tomas", "Ulf", "Wendel", "Yrsa" };
  static final String[] LAST = { "Ironhand", "Blackanvil", "Coalbeard", "Hammerlin", "Forgeborn", "Ashgrove", "Slagmoor", "Redtongs", "Bellfounder", "Quenchwater", "Stonehearth", "Greyfile" };
  /** the smiths of a port; danger = how dangerous its waters are (1 safe .. 5 forgotten and wild) */
  /** the main port (the capital): its foundry agent sells even the legendary guns, for a fortune */
  public static String mainPort = "home";
  public static List<Smith> at(String portId, int danger) {
    Random r = new Random(portId.hashCode() * 2654435761L + 17); ArrayList<Smith> l = new ArrayList<>();
    if (portId.equals(mainPort)) { Smith d = mk(r, portId, 1.0); d.cat = "dealer"; l.add(d); }
    Smith v = mk(r, portId, 0.2 + 0.3 * r.nextDouble()); l.add(v);                                                                     // every port has a village smith
    if (r.nextDouble() < (danger <= 2 ? 0.75 : 0.35)) l.add(mk(r, portId, 0.55 + 0.25 * r.nextDouble()));
    if (r.nextDouble() < (danger <= 2 ? 0.7 : 0.25)) l.add(mk(r, portId, 0.85 + 0.13 * r.nextDouble()));                              // masters: dear, but the safe ports have them
    for (String c : new String[] { "ammo", "gun", "arms", "fence" }) if (r.nextDouble() < (danger <= 2 ? 0.4 : 0.22)) { Smith t = mk(r, portId, 0.4 + 0.5 * r.nextDouble()); t.cat = c; l.add(t); }   // trade smiths: shot, guns, handheld arms, iron railings
    if (danger >= 3 || danger == 2 && r.nextDouble() < 0.3) {                                                                         // the specialists live where it is dangerous, and nobody tells you where
      List<String> n = nicheKeys(); String trade = n.get(Math.floorMod(portId.hashCode(), n.size()));
      Smith p = mk(r, portId, 0.25 + 0.25 * r.nextDouble()); p.trade = trade; l.add(p); }
    Smith g = mk(r, portId, 0.7); g.gray = true; g.cat = "arms"; g.name = "Old " + g.name.split(" ")[0]; l.add(g);                                // the gray village's forge: found only far from the harbour, cheap and traditional
    return l;
  }
  static Smith mk(Random r, String port, double skill) { Smith s = new Smith(); s.port = port; s.name = FIRST[r.nextInt(FIRST.length)] + " " + LAST[r.nextInt(LAST.length)]; s.skill = skill; return s; }

  // ------------------------------------------------------------------ the economy: prices drift, and a smith does not always have what you ask for
  static double noise(String a, String b, long p) { long h = a.hashCode() * 0x9E3779B97F4A7C15L + b.hashCode() * 0xC2B2AE3D27D4EB4FL + p * 0x165667B19E3779F9L; h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L; h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL; h ^= h >>> 31; return (h >>> 11) / (double) (1L << 53); }
  /** the market price of a piece in a port against its list price (0.75 .. 1.65): it wanders from week to week, smoothly */
  public static double mult(String port, String key, int day) { int p = Math.floorDiv(day, 5); double f = Math.floorMod(day, 5) / 5.0, a = noise(port, key, p), b = noise(port, key, p + 1); return 0.75 + 0.9 * (a + (b - a) * f); }
  /** up (+1), down (-1) or steady (0) over the next days */
  public static int trend(String port, String key, int day) { double d = mult(port, key, day + 5) - mult(port, key, day); return d > 0.08 ? 1 : d < -0.08 ? -1 : 0; }
  /** does he have the metal and the time for it this week? The rarer the piece, the likelier he has not */
  public static boolean have(Smith s, String key, int day) { double p = s.dealer() && niche(key) ? 0.25 : niche(key) ? (key.charAt(0) == 'g' ? 0.35 : 0.5) : rarity(key) == 1 ? 0.75 : 0.95; return noise(id(s), key, Math.floorDiv(day, 6)) < p; }
  public static long price(Smith s, String key, int day) { return Math.max(1, Math.round(fee(s, key) * mult(s.port, key, day))); }

  // ------------------------------------------------------------------ rumours: the specialists are not on any list until somebody mentions them
  public static List<String[]> world = new ArrayList<>();       // {port id, danger} of every port on the chart (set by the app)
  /** a few drinks at the tavern: maybe news of a smith in this port that nobody told you about, or of one far away. Returns what you hear. */
  public static String askAround(String portId, int danger, Random r) {
    for (Smith s : at(portId, danger)) if (s.hidden() && r.nextDouble() < 0.5) { Known.hear(id(s)); return "A drinker leans over: \"" + s.name + " works the forge behind the old wall here. Doesn't take just anybody.\""; }
    ArrayList<Smith> far = new ArrayList<>(); for (String[] w : world) { if (w[0].equals(portId)) continue; for (Smith s : at(w[0], Integer.parseInt(w[1]))) if (s.hidden()) far.add(s); }
    if (far.isEmpty()) return "Nobody has anything to tell you today.";
    Smith s = far.get(r.nextInt(far.size())); if (r.nextDouble() < 0.5) return "Somebody mutters about a smith in the fog banks who works on " + hint(s.trade).replace("\"", "") + " - but not where.";
    Known.hear(id(s)); return "A sailor swears there is a smith called " + s.name + " at " + s.port + " who works on " + hint(s.trade).replace("\"", "") + ".";
  }

  /** hire a smith for n pieces: pays, delivers (shot straight to the warehouse, guns to the finished guns, arms and railings to the stores) and teaches the piece. Returns "" or why not. */
  public static String order(Smith s, String key, int n, Roster R, cp.app.Inventory inv) {
    if (n < 1) return "How many?"; if (!canMake(s, key)) return s.name + " cannot make " + nameOf(key) + (niche(key) ? ": only a specialist can." : ": that is not his work or too hard for him.");
    if (!trusted(s, key)) return s.name + " does not know you well enough for that.";
    int day = R == null ? 0 : (int) R.day; if (!have(s, key, day)) return s.name + " has no stock or time for that this week. Try again in a few days.";
    for (Map.Entry<String, Double> e : materials(key, s).entrySet()) if (R.metalOf(e.getKey()) < e.getValue() * n) return s.name + " wants " + Math.round(e.getValue() * n) + " quintals of " + Forge.metal(e.getKey()).name.toLowerCase() + " hauled to him for this (you have " + Math.round(R.metalOf(e.getKey())) + ").";
    long cost = price(s, key, day) * n; if (!Shop.INFINITE && R.gold < cost) return "Not enough gold (" + cost + " needed)";
    for (Map.Entry<String, Double> e : materials(key, s).entrySet()) R.addMetal(e.getKey(), -e.getValue() * n);
    if (!Shop.INFINITE) R.gold -= cost; Known.spend(id(s), cost); char k = key.charAt(0);
    if (k == 'a') { int i = Integer.parseInt(key.substring(2)); inv.warehouse[i] += n; Known.seeAmmo(i); }
    else if (k == 'g') { int i = Integer.parseInt(key.substring(2)); R.ready.merge(i, n, Integer::sum); Known.seeGun(i); R.dirty = true; }
    else if (k == 'w') { if (s.gray && n < Carry.BIG_ORDER) Carry.add(key.substring(2), n); else { R.stock.merge(key.substring(2), n, Integer::sum); R.dirty = true; } }
    else if (k == 'x') { R.stock.merge("gear:" + key.substring(2), n, Integer::sum); R.dirty = true; }
    else if (k == 'b') { R.stock.merge("bell:" + key.substring(2), n, Integer::sum); R.dirty = true; }
    else { R.stock.merge("fence:" + key.substring(2), n, Integer::sum); R.dirty = true; }
    return "";
  }
}
