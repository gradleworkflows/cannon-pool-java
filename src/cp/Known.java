package cp;

import java.util.*;

/** What the player has discovered. Only the round shot, the swivel gun and the culverin are known from the start; every other shot and gun stays unknown (hidden from the warehouse, the wiki and
 *  the shop) until a blacksmith has made one for the player (or the player forges or finds one). Once known, always known. The app keeps this in step with what the player owns and saves it. */
public final class Known {
  private Known() {}
  public static final int START_AMMO = 1;                                  // the round shot
  public static final Set<Integer> START_GUNS = new HashSet<>(Arrays.asList(0, 1));       // the swivel gun and the culverin
  static boolean[] ammo = new boolean[Data.AMMO_ITEMS.length], gun = new boolean[Data.CANNONS.length];
  public static boolean ammo(int i) { return i >= 0 && i < ammo.length && (i < START_AMMO || ammo[i]); }
  public static boolean gun(int i) {
    if (i < 0 || i >= gun.length) return false; Data.Cannon c = Data.CANNONS[i]; if (c == null) return false;
    return c.forged || START_GUNS.contains(i) || gun[i];
  }
  public static void seeAmmo(int i) { if (i >= 0 && i < ammo.length) ammo[i] = true; }
  public static void seeGun(int i) { if (i >= 0 && i < gun.length) gun[i] = true; }
  public static String ammoJson() { return bits(ammo); }
  public static String gunJson() { return bits(gun); }
  static String bits(boolean[] a) { StringBuilder s = new StringBuilder(); for (boolean b : a) s.append(b ? '1' : '0'); return s.toString(); }
  public static void load(String am, String gn) { fill(ammo, am); fill(gun, gn); }
  static void fill(boolean[] a, String s) { if (s == null) return; for (int i = 0; i < a.length && i < s.length(); i++) if (s.charAt(i) == '1') a[i] = true; }
  /** gold the player has spent with each smith (key: port/name): it builds his trust */
  static final Map<String, Double> spent = new HashMap<>();
  public static final double[] TRUST_AT = { 0, 40, 200, 800, 2500 };
  public static final String[] TRUST_NAME = { "a stranger", "a customer", "a regular", "trusted", "a confidant" };
  public static double spent(String smith) { return spent.getOrDefault(smith, 0.0); }
  public static void spend(String smith, double gold) { spent.merge(smith, gold, Double::sum); }
  public static int trust(String smith) { double g = spent(smith); int l = 0; for (int i = 1; i < TRUST_AT.length; i++) if (g >= TRUST_AT[i]) l = i; return l; }
  public static String trustJson() { StringBuilder b = new StringBuilder(); for (Map.Entry<String, Double> e : spent.entrySet()) b.append(e.getKey().replace(';', ' ').replace('=', ' ')).append('=').append(Math.round(e.getValue())).append(';'); return b.toString(); }
  public static void loadTrust(String t) { if (t == null) return; for (String part : t.split(";")) { int i = part.lastIndexOf('='); if (i > 0) try { spent.put(part.substring(0, i), Double.parseDouble(part.substring(i + 1))); } catch (NumberFormatException e) { } } }
  static final Set<String> heard = new HashSet<>();
  /** smiths in forgotten places the player has heard of (their key port/name) */
  public static boolean heard(String smith) { return heard.contains(smith); }
  public static void hear(String smith) { heard.add(smith); }
  public static String heardJson() { StringBuilder b = new StringBuilder(); for (String h : heard) b.append(h.replace(';', ' ')).append(';'); return b.toString(); }
  public static void loadHeard(String t) { if (t == null) return; for (String p : t.split(";")) if (!p.isEmpty()) heard.add(p); }
  public static void reset() { Firearms.loadOwned(null); Quests.reset(); Arrays.fill(ammo, false); Arrays.fill(gun, false); spent.clear(); heard.clear(); }
}
