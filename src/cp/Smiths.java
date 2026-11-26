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
    public boolean special() { return trade != null; }
    public String title() { return special() ? "Specialist" : skill >= 0.85 ? "Master smith" : skill >= 0.55 ? "Journeyman smith" : "Village smith"; }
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
    int i = Integer.parseInt(key.substring(2)); if (key.charAt(0) == 'g') return LEGEND_GUNS.contains(i) ? 2 : 0;
    return COMMON_AMMO.contains(i) ? 0 : LEGEND_AMMO.contains(i) || difficulty(key) >= 0.45 ? 2 : 1;
  }
  public static boolean niche(String key) { return rarity(key) == 2; }
  public static List<String> nicheKeys() { ArrayList<String> l = new ArrayList<>(); for (int i = 0; i < Data.CANNONS.length; i++) if (Data.CANNONS[i] != null && LEGEND_GUNS.contains(i)) l.add(gunKey(i)); for (int i = 0; i < Data.AMMO_ITEMS.length; i++) if (niche(ammoKey(i))) l.add(ammoKey(i)); return l; }
  public static String nameOf(String key) { int i = Integer.parseInt(key.substring(2)); return key.charAt(0) == 'g' ? Data.CANNONS[i].name : Data.AMMO_ITEMS[i].name; }
  public static String id(Smith s) { return s.port + "/" + s.name; }
  /** the trust (0..4) a smith needs to have in the customer before he makes a piece: grows with how hard it is; the specialist's own trade asks for 3 */
  public static int tier(Smith s, String key) {
    if (key.equals(s.trade)) return 3; if (rarity(key) == 1) return 2; double d = difficulty(key);
    return d < 0.2 ? 0 : d < 0.35 ? 1 : d < 0.55 ? 2 : d < 0.75 ? 3 : 4;
  }
  /** is the customer trusted enough? (the smith must also be able to make it: canMake) */
  public static boolean trusted(Smith s, String key) { return Known.trust(id(s)) >= tier(s, key); }
  /** a vague word about a piece, for the pieces you are not yet trusted with: enough to make you want to know */
  public static String hint(String key) {
    int i = Integer.parseInt(key.substring(2));
    if (key.charAt(0) == 'g') { Data.Cannon c = Data.CANNONS[i]; return c.len > 250 || c.cost > 3000 ? "\"a gun bigger than any you have seen...\"" : c.cost > 800 ? "\"a heavy gun the old gunners swear by...\"" : "\"a gun of a better make than these...\""; }
    Data.Ammo a = Data.AMMO_ITEMS[i]; if (a.blast != null) return "\"a shot that bursts...\""; if (a.fire != null) return "\"a shot that burns what it touches...\""; if (a.pellets > 0) return "\"a shot that sows the air...\""; return difficulty(key) > 0.6 ? "\"a shot for a gun you have not met...\"" : "\"a kind of shot few sailors know...\"";
  }
  /** how hard a piece is to make, 0..1 (the legendary ones are beyond any general smith) */
  public static double difficulty(String key) {
    int i = Integer.parseInt(key.substring(2));
    if (key.charAt(0) == 'a') return Math.max(0.05, Math.min(0.9, 0.05 + 0.07 * (i == 0 ? 0 : Data.AMMO_META[i][1])));
    return Math.max(0.08, Math.min(0.95, (Math.log(Math.max(60, Data.CANNONS[i].cost)) - 3.5) / 6));
  }
  /** what the piece itself costs in metal and labour, before the smith's name */
  public static double base(String key) {
    int i = Integer.parseInt(key.substring(2)); return key.charAt(0) == 'a' ? Math.round(2 + Data.AMMO_META[i][1] * 2.5) : Math.max(10, Data.CANNONS[i].cost);
  }
  public static boolean canMake(Smith s, String key) { return niche(key) ? key.equals(s.trade) : s.special() ? key.equals(s.trade) || difficulty(key) <= s.skill : difficulty(key) <= s.skill; }
  /** one more rumour for a customer of a trusted smith: that somebody, far away, works with a rare piece (the piece itself stays a hint) */
  public static String rumour(Smith s) { List<String> n = nicheKeys(); if (n.isEmpty()) return null; Random r = new Random(id(s).hashCode()); String k = n.get(r.nextInt(n.size())); return "He has heard of a smith in dangerous waters who works on " + hint(k).replace("\"", "") + ""; }
  /** gold per piece from this smith */
  public static long fee(Smith s, String key) { double m = s.special() ? 2.2 + 2.5 * s.skill : 0.7 + 3.5 * s.skill * s.skill; if (key.equals(s.trade)) m *= 1.8; return Math.max(1, Math.round(base(key) * m)); }
  /** the days a piece takes (0 for shot, which is made while you wait) */
  public static int days(String key) { return key.charAt(0) == 'a' ? 0 : (int) Math.ceil(2 + 14 * difficulty(key)); }

  static final String[] FIRST = { "Anselm", "Berta", "Corvin", "Dagny", "Edric", "Fenna", "Gorm", "Hilde", "Ivo", "Jorun", "Kasimir", "Liesl", "Mathis", "Nils", "Osric", "Petra", "Rurik", "Sigrid", "Tomas", "Ulf", "Wendel", "Yrsa" };
  static final String[] LAST = { "Ironhand", "Blackanvil", "Coalbeard", "Hammerlin", "Forgeborn", "Ashgrove", "Slagmoor", "Redtongs", "Bellfounder", "Quenchwater", "Stonehearth", "Greyfile" };
  /** the smiths of a port; danger = how dangerous its waters are (1 safe .. 5 forgotten and wild) */
  public static List<Smith> at(String portId, int danger) {
    Random r = new Random(portId.hashCode() * 2654435761L + 17); ArrayList<Smith> l = new ArrayList<>();
    String nm; { nm = FIRST[r.nextInt(FIRST.length)] + " " + LAST[r.nextInt(LAST.length)]; }
    Smith v = new Smith(); v.port = portId; v.name = nm; v.skill = 0.2 + 0.3 * r.nextDouble(); l.add(v);                         // every port has a village smith
    if (r.nextDouble() < (danger <= 2 ? 0.75 : 0.35)) { Smith j = new Smith(); j.port = portId; j.name = FIRST[r.nextInt(FIRST.length)] + " " + LAST[r.nextInt(LAST.length)]; j.skill = 0.55 + 0.25 * r.nextDouble(); l.add(j); }
    if (r.nextDouble() < (danger <= 2 ? 0.7 : 0.25)) { Smith m = new Smith(); m.port = portId; m.name = FIRST[r.nextInt(FIRST.length)] + " " + LAST[r.nextInt(LAST.length)]; m.skill = 0.85 + 0.13 * r.nextDouble(); l.add(m); }     // masters: dear, but the safe ports have them
    if (danger >= 3 || danger == 2 && r.nextDouble() < 0.3) {                                                                         // the specialists live where it is dangerous
      List<String> n = nicheKeys(); String trade = n.get(Math.floorMod(portId.hashCode(), n.size()));
      Smith p = new Smith(); p.port = portId; p.name = FIRST[r.nextInt(FIRST.length)] + " " + LAST[r.nextInt(LAST.length)]; p.skill = 0.25 + 0.25 * r.nextDouble(); p.trade = trade; l.add(p); }
    for (Smith s : l) s.fee = 0;
    return l;
  }

  /** hire a smith for n pieces: pays, delivers (shot straight to the warehouse, guns to the finished guns of the roster) and teaches the piece. Returns "" or why not. */
  public static String order(Smith s, String key, int n, Roster R, cp.app.Inventory inv) {
    if (n < 1) return "How many?"; if (!canMake(s, key)) return s.name + " cannot make " + nameOf(key) + (niche(key) ? ": only a specialist can." : ": too hard for him.");
    if (!trusted(s, key)) return s.name + " does not know you well enough for that.";
    long cost = fee(s, key) * n; if (!Shop.INFINITE && R.gold < cost) return "Not enough gold (" + cost + " needed)";
    if (!Shop.INFINITE) R.gold -= cost; Known.spend(id(s), cost); int i = Integer.parseInt(key.substring(2));
    if (key.charAt(0) == 'a') { inv.warehouse[i] += n; Known.seeAmmo(i); } else { R.ready.merge(i, n, Integer::sum); Known.seeGun(i); R.dirty = true; }
    return "";
  }
}
