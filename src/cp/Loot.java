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
  /** hand the drops to the player's stores */
  public static void award(List<Drop> drops, Inventory inv) {
    for (Drop d : drops) {
      if (d.kind.equals("gold")) Roster.R.gold += d.n; else if (d.kind.equals("weapon")) Roster.R.stock.merge(d.id, d.n, Integer::sum);
      else if (d.kind.equals("ammo")) inv.warehouse[Integer.parseInt(d.id)] += d.n; else if (d.kind.equals("cannon")) inv.cannons[Integer.parseInt(d.id)] += d.n;
    }
    Roster.R.dirty = true;
  }
}
