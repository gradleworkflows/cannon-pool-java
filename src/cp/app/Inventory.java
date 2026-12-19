package cp.app;

import cp.Data;
import cp.yard.Js;
import java.util.*;

/** What the player owns, and it does not reset between battles: the ship's HOLD (what goes to sea, limited by the ship's ammunition space) and the WAREHOUSE (everything that does not fit).
 *  slots[k] = the ammo type shown in hotbar slot k (-1 = empty); a type you do not have is not shown at all. Plain data; the application loads and saves the JSON text. */
public final class Inventory {
  public static final int N = Data.AMMO_ITEMS.length, HOT = 10;      // N kinds of shot; the hotbar has HOT slots
  public final int[] hold = new int[N], warehouse = new int[N], cannons = new int[Data.CANNONS.length]; public final int[] slots = new int[HOT];
  /** stock for a new game (until the shop exists): balls per type */
  public static final int[] START = new int[N]; static { int[] s0 = { 600, 150, 120, 80, 40, 40, 100, 30, 30, 20 }; for (int i = 0; i < N; i++) START[i] = i < s0.length ? s0[i] : 20; }
  public Inventory() { restock(); for (int i = 0; i < HOT; i++) slots[i] = i; }
  public void restock() { for (int i = 0; i < N; i++) if (i < cp.Known.START_AMMO || cp.Known.ammo(i)) warehouse[i] = Math.max(warehouse[i], START[i]); refresh(); }
  /** what the player owns is known: a kind of shot in the hold or warehouse, a gun in stock */
  public void refresh() { for (int i = 0; i < N; i++) if (warehouse[i] + hold[i] > 0) cp.Known.seeAmmo(i); for (int i = 0; i < cannons.length; i++) if (cannons[i] > 0) cp.Known.seeGun(i); }
  public static double units(int[] a) { double u = 0; for (int i = 0; i < N; i++) u += a[i] * Data.AMMO_META[i][0]; return u; }
  public static int total(int[] a) { int t = 0; for (int v : a) t += v; return t; }
  public double used() { return units(hold); }

  /** the balls that go to sea with a ship of this space. Too much in the hold: the extra goes to the warehouse (returns how many balls moved). An empty hold is filled from the warehouse the way the ship is usually loaded. */
  public int[] forBattle(int cap, int[] loadout) {
    int moved = 0;
    if (total(hold) == 0) { for (int i = 0; i < N; i++) { int want = Math.min(i < loadout.length ? loadout[i] : 0, warehouse[i]); while (want > 0 && used() + want * Data.AMMO_META[i][0] > cap) want--; hold[i] += want; warehouse[i] -= want; } }
    for (int i = N - 1; i >= 0 && used() > cap; i--) while (hold[i] > 0 && used() > cap) { hold[i]--; warehouse[i]++; moved++; }
    lastMoved = moved; arrange(); return hold.clone();
  }
  public int lastMoved;
  /** move n balls of a type between hold and warehouse (negative n = back to the warehouse); respects the ship's space */
  public int move(int type, int n, int cap) {
    if (n > 0) { int k = Math.min(n, warehouse[type]); while (k > 0 && used() + k * Data.AMMO_META[type][0] > cap) k--; hold[type] += k; warehouse[type] -= k; arrange(); return k; }
    int k = Math.min(-n, hold[type]); hold[type] -= k; warehouse[type] += k; return -k;
  }
  /** every type that is in the hold has a hotbar slot (the first free one) */
  public void arrange() { arrange(hold); }
  public void arrange(int[] have) {
    for (int i = 0; i < N; i++) if (have[i] > 0 && i != Data.KEG && slotOf(i) < 0) {
      int put = -1; for (int k = 0; k < HOT && put < 0; k++) if (slots[k] < 0) put = k;
      for (int k = 0; k < HOT && put < 0; k++) if (slots[k] >= 0 && have[slots[k]] <= 0) put = k;           // all ten slots are taken by kinds that are out of stock (the first ten kinds): a shot you have now takes the place of one you have not, so the stone balls and the guns' own shots reach the hotbar
      if (put >= 0) slots[put] = i; }
  }
  public int slotOf(int type) { for (int k = 0; k < HOT; k++) if (slots[k] == type) return k; return -1; }
  public String toJson() {
    Map<String, Object> m = new LinkedHashMap<>(); m.put("hold", arr(hold)); m.put("warehouse", arr(warehouse)); m.put("slots", arr(slots)); m.put("cannons", arr(cannons)); m.put("seenA", cp.Known.ammoJson()); m.put("seenG", cp.Known.gunJson()); m.put("trust", cp.Known.trustJson()); m.put("heard", cp.Known.heardJson()); m.put("ownedArms", cp.Firearms.ownedJson()); m.put("quests", cp.Quests.json()); return Js.str(m);
  }
  static List<Object> arr(int[] a) { ArrayList<Object> l = new ArrayList<>(); for (int v : a) l.add((double) v); return l; }
  public void fromJson(String json) {
    try {
      Map<String, Object> m = Js.O(Js.parse(json)); if (m == null) return;
      read(m.get("hold"), hold, 0, 100000); read(m.get("warehouse"), warehouse, 0, 1000000); read(m.get("slots"), slots, -1, N - 1); read(m.get("cannons"), cannons, 0, 100000); cp.Firearms.loadOwned(m.get("ownedArms") instanceof String ? (String) m.get("ownedArms") : null); cp.Quests.load(m.get("quests") instanceof String ? (String) m.get("quests") : null); cp.Known.loadHeard(m.get("heard") instanceof String ? (String) m.get("heard") : null); cp.Known.loadTrust(m.get("trust") instanceof String ? (String) m.get("trust") : null); cp.Known.load(m.get("seenA") instanceof String ? (String) m.get("seenA") : null, m.get("seenG") instanceof String ? (String) m.get("seenG") : null); refresh();
      boolean[] seen = new boolean[N]; for (int k = 0; k < HOT; k++) { if (slots[k] >= 0 && seen[slots[k]]) slots[k] = -1; else if (slots[k] >= 0) seen[slots[k]] = true; }
    } catch (RuntimeException e) { /* a bad file keeps the starting stock */ }
  }
  static void read(Object o, int[] to, int lo, int hi) { List<Object> l = Js.L(o); if (l == null) return; for (int i = 0; i < to.length && i < l.size(); i++) to[i] = (int) Math.max(lo, Math.min(hi, Js.n(l.get(i), to[i]))); }
}
