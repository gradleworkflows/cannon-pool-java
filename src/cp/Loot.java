package cp;

import cp.app.Inventory;
import java.util.*;

/** What a beaten ship gives. Nothing yet (the player has unlimited gold while the shop is tested); the hook is here so a ship class (brig, galleon, first rate...) from the shipyard's prefixes
 *  can hand out better goods later: gold, weapons, ammunition, cannons and, later, cargo. Call award() when a ship is sunk or captured. */
public final class Loot {
  private Loot() {}
  public static final class Drop { public final String kind, id; public final int n; public Drop(String kind, String id, int n) { this.kind = kind; this.id = id; this.n = n; } }
  /** the drops a defeated ship of this class gives (shipClass = null until the shipyard has prefixes); empty for now */
  public static List<Drop> roll(String shipClass, boolean captured, Random r) { return new ArrayList<>(); }
  /** the voodoo goods a beaten voodoo ship carried (the bells that hung on her): nothing voodoo is for sale, a boarding that wins is the only way to get it */
  public static List<Drop> fromCapture(Design d, String label) {
    ArrayList<Drop> l = new ArrayList<>(); if (d == null || !(d.voodoo || label != null && label.toLowerCase().matches(".*vo+do+.*"))) return l;
    int[] n = new int[Smiths.BELLS.length]; for (Design.Bell b : d.bells) if (b.type >= Smiths.VOODOO_FROM) n[b.type]++;
    for (int i = 0; i < n.length; i++) if (n[i] > 0) l.add(new Drop("bell", String.valueOf(i), n[i])); return l;
  }
  /** the voodoo loot of a captured ship goes into the stores and leaves her (so keeping her whole does not hand it over twice) */
  public static List<Drop> take(Design d, String label) {
    List<Drop> l = fromCapture(d, label); if (l.isEmpty()) return l; award(l, null);
    for (int i = d.bells.size() - 1; i >= 0; i--) if (d.bells.get(i).type >= Smiths.VOODOO_FROM) d.bells.remove(i);
    com.badlogic.gdx.utils.JsonValue js = d.raw == null ? null : d.raw.get("bells");
    if (js != null) for (int i = js.size - 1; i >= 0; i--) if (js.get(i).getInt("type", 1) >= Smiths.VOODOO_FROM) js.remove(i);
    return l;
  }
  /** hand the drops to the player's stores */
  public static void award(List<Drop> drops, Inventory inv) {
    for (Drop d : drops) {
      if (d.kind.equals("gold")) Roster.R.gold += d.n; else if (d.kind.equals("weapon")) Roster.R.stock.merge(d.id, d.n, Integer::sum);
      else if (d.kind.equals("bell")) Roster.R.stock.merge("bell:" + d.id, d.n, Integer::sum); else if (d.kind.equals("ammo")) inv.warehouse[Integer.parseInt(d.id)] += d.n; else if (d.kind.equals("cannon")) inv.cannons[Integer.parseInt(d.id)] += d.n;
    }
    Roster.R.dirty = true;
  }
}
