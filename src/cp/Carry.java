package cp;

import java.util.*;

/** Handheld pieces the captain is carrying on foot: a small order from a smith is not delivered, you carry it to your ship yourself. Worth a lot to the wrong people; a big order is shipped by cart and is never carried. */
public final class Carry {
  private Carry() {}
  /** the weapon id -> how many; plain data */
  public static final LinkedHashMap<String, Integer> items = new LinkedHashMap<>();
  /** an order of this many pieces or more is delivered by cart; fewer you carry */
  public static final int BIG_ORDER = 8;
  /** carrying at least this much (the pieces' list value) draws the gray village's men */
  public static final double TEMPT = 120;
  public static void add(String weaponId, int n) { items.merge(weaponId, n, Integer::sum); }
  public static int count() { int c = 0; for (int v : items.values()) c += v; return c; }
  /** what the pieces are worth (list price, not what a smith charged) */
  public static double value() { double v = 0; for (Map.Entry<String, Integer> e : items.entrySet()) for (Shop.Item it : Shop.items(Shop.ARMS)) if (it.id.equals(e.getKey())) v += it.base * e.getValue(); return v; }
  /** you board the ship: what you carried goes into the crew's stock */
  public static int deliver(Roster R) { int c = count(); if (R != null) for (Map.Entry<String, Integer> e : items.entrySet()) R.stock.merge(e.getKey(), e.getValue(), Integer::sum); if (R != null && c > 0) R.dirty = true; items.clear(); return c; }
  public static void clear() { items.clear(); }
}
