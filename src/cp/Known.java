package cp;

import java.util.*;

/** What the player has discovered. The plain shot (the first four kinds) and the ordinary guns are known from the start; the special shot and the legendary historic guns stay unknown
 *  (hidden from the warehouse, the wiki and the shop lists) until the player owns, makes or finds one. Once known, always known. The app keeps this in step with what the player owns and saves it. */
public final class Known {
  private Known() {}
  public static final int START_AMMO = 4;
  /** the great historic guns, which stay a question mark until their plans are found (or the gun is made / owned) */
  public static final Set<Integer> HIDDEN_GUNS = new HashSet<>(Arrays.asList(9, 10, 11, 29, 30, 33, 34, 36, 37, 41, 43, 44));
  static boolean[] ammo = new boolean[Data.AMMO_ITEMS.length], gun = new boolean[Data.CANNONS.length];
  public static boolean ammo(int i) { return i >= 0 && i < ammo.length && (i < START_AMMO || ammo[i]); }
  public static boolean gun(int i) {
    if (i < 0 || i >= gun.length) return false; Data.Cannon c = Data.CANNONS[i]; if (c == null) return false;
    return c.forged || !HIDDEN_GUNS.contains(i) || gun[i];
  }
  public static void seeAmmo(int i) { if (i >= 0 && i < ammo.length) ammo[i] = true; }
  public static void seeGun(int i) { if (i >= 0 && i < gun.length) gun[i] = true; }
  public static String ammoJson() { return bits(ammo); }
  public static String gunJson() { return bits(gun); }
  static String bits(boolean[] a) { StringBuilder s = new StringBuilder(); for (boolean b : a) s.append(b ? '1' : '0'); return s.toString(); }
  public static void load(String am, String gn) { fill(ammo, am); fill(gun, gn); }
  static void fill(boolean[] a, String s) { if (s == null) return; for (int i = 0; i < a.length && i < s.length(); i++) if (s.charAt(i) == '1') a[i] = true; }
  public static void reset() { Arrays.fill(ammo, false); Arrays.fill(gun, false); }
}
