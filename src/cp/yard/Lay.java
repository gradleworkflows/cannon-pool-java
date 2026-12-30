package cp.yard;

import static cp.yard.Js.*;
import java.util.*;

/** Depth layers of a ship: side views stacked across the beam (z). The centre layer (z = 0) IS the normal ship design: its interior lives at the top of the design map,
 *  so the game and every older tool keep working. Every other layer keeps its own interior in d["layers"][i]["items"] (same keys as the top level).
 *  d["lact"] = the layer being edited. While another layer is edited, YardBase.list/item/count and the typed copy td read that layer's interior instead. */
public final class Lay {
  private Lay() {}
  public static final String[] KEYS = { "decks", "beams", "walls", "beds", "stairs", "furn", "rooms", "anchors", "hdoors", "ldoors" };
  /** does layer i own its structures? Only sterncastle layers do: each has its own hull pieces (more than one is allowed), each with its own wall edge */
  public static boolean hasOwn(Map<String, Object> d, int i) { return has(d) && i != center(d) && i >= 0 && role(d, i).equals(CASTLE) && items(d, i).get("blocks") instanceof List; }
  /** is `k` stored per layer for the layer being edited? ("blocks" only on a sterncastle layer with its own structures) */
  public static boolean keyed(Map<String, Object> d, String k) { return isKey(k) || ("blocks".equals(k) && onOther(d) && hasOwn(d, active(d))); }
  static boolean isKey(String k) { for (String s : KEYS) if (s.equals(k)) return true; return false; }
  public static List<Object> all(Map<String, Object> d) { return L(d.get("layers")); }
  public static boolean has(Map<String, Object> d) { List<Object> l = all(d); return l != null && !l.isEmpty(); }
  public static int count(Map<String, Object> d) { List<Object> l = all(d); return l == null ? 0 : l.size(); }
  public static Map<String, Object> layer(Map<String, Object> d, int i) { List<Object> l = all(d); return l != null && i >= 0 && i < l.size() ? O(l.get(i)) : null; }
  public static double z(Map<String, Object> d, int i) { Map<String, Object> m = layer(d, i); return m == null ? 0 : n(m, "z", 0); }
  /** the centre layer: the one at z = 0 */
  public static int center(Map<String, Object> d) { int best = -1; double bz = 1e18; for (int i = 0; i < count(d); i++) { double a = Math.abs(z(d, i)); if (a < bz) { bz = a; best = i; } } return best; }
  public static int active(Map<String, Object> d) { if (!has(d)) return -1; int a = (int) n(d.get("lact"), center(d)); return a < 0 || a >= count(d) ? center(d) : a; }
  public static boolean onOther(Map<String, Object> d) { return has(d) && active(d) != center(d); }
  public static void setActive(Map<String, Object> d, int i) { if (has(d) && i >= 0 && i < count(d)) d.put("lact", (double) i); }
  /** layer indexes from the outside (largest z) to the centre */
  public static List<Integer> order(Map<String, Object> d) { List<Integer> r = new ArrayList<>(); for (int i = 0; i < count(d); i++) r.add(i); r.sort((a, b) -> Double.compare(z(d, b), z(d, a))); return r; }
  static Map<String, Object> copyItems(Map<String, Object> src) { Map<String, Object> m = new LinkedHashMap<>(); for (String k : KEYS) { List<Object> l = L(src.get(k)); m.put(k, l == null ? new ArrayList<Object>() : (List<Object>) Js.clone(l)); } return m; }
  /** a new base layer: the decks, beams, walls, stairs, beds, anchors and doors of the layer it is made from, but no rooms and no furniture (those are set per layer) */
  static Map<String, Object> copyBase(Map<String, Object> src) { Map<String, Object> m = copyItems(src); m.put("rooms", new ArrayList<Object>()); m.put("furn", new ArrayList<Object>()); return m; }
  /** the interior map of a layer (the design map itself for the centre); a layer that has none yet gets a copy of the centre's */
  public static Map<String, Object> items(Map<String, Object> d, int i) {
    if (!has(d) || i == center(d) || i < 0) return d;
    Map<String, Object> m = layer(d, i); Map<String, Object> it = O(m.get("items")); if (it == null) { it = copyBase(d); m.put("items", it); } return it;
  }
  public static Map<String, Object> activeItems(Map<String, Object> d) { return onOther(d) ? items(d, active(d)) : d; }
  /** the design map as the layer `i` sees it (a shallow copy with that layer's interior in place), for parsing into a typed Design */
  public static Map<String, Object> view(Map<String, Object> d, int i) {
    if (!has(d) || i == center(d)) return d;
    Map<String, Object> v = new LinkedHashMap<>(d); Map<String, Object> it = items(d, i); boolean wall = count(d) >= 2 && role(d, i).equals(WALL); for (String k : KEYS) v.put(k, wall || it.get(k) == null ? new ArrayList<Object>() : it.get(k)); if (hasOwn(d, i)) { v.put("blocks", it.get("blocks")); v.put("bands", new ArrayList<Object>()); } v.remove("layers"); return v;
  }
  public static Map<String, Object> activeView(Map<String, Object> d) { return view(d, active(d)); }
  /** make `n` layers from the hull's outside to the centre; the interior of the centre is copied into every one */
  public static void make(Map<String, Object> d, double[] zs) {
    List<Object> out = new ArrayList<>(); for (double z : zs) { Map<String, Object> m = new LinkedHashMap<>(); m.put("z", z); if (z != 0) m.put("items", copyBase(d)); out.add(m); }
    d.put("layers", out); d.put("lact", (double) center(d));
  }
  public static int add(Map<String, Object> d, double z, int copyFrom) {
    Map<String, Object> m = new LinkedHashMap<>(); m.put("z", z); m.put("items", copyBase(items(d, copyFrom))); all(d).add(m); return count(d) - 1;
  }
  public static void remove(Map<String, Object> d, int i) { int a = active(d); all(d).remove(i); d.put("lact", (double) (a == i ? center(d) : a > i ? a - 1 : a)); }
  /** layer roles. WALL = the outermost layer (its mirror is the other side of the ship): the planked outside, only gun holes, nothing stands on it. BASE = the inside of the hull (the centre is always base). CASTLE = the hanging sterncastle structure. Only "castle" is stored (d.layers[i].role); the wall is always the outermost layer. */
  public static final String WALL = "wall", BASE = "base", CASTLE = "castle";
  public static int outer(Map<String, Object> d) { int best = -1; double bz = -1e18; for (int i = 0; i < count(d); i++) if (z(d, i) > bz) { bz = z(d, i); best = i; } return best; }
  public static String role(Map<String, Object> d, int i) {
    if (!has(d) || i == center(d)) return BASE; if (count(d) >= 2 && i == outer(d)) return WALL;
    Map<String, Object> m = layer(d, i); Object o = m == null ? null : m.get("role"); return CASTLE.equals(o) ? CASTLE : BASE;
  }
  public static void setCastle(Map<String, Object> d, int i, boolean on) { Map<String, Object> m = layer(d, i); if (m == null || role(d, i).equals(WALL) || i == center(d)) return;
    if (on) { m.put("role", CASTLE); Map<String, Object> it = items(d, i); if (!(it.get("blocks") instanceof List)) { it.put("blocks", new ArrayList<Object>()); for (String k : KEYS) it.put(k, new ArrayList<Object>()); } }   // starts empty: draw the structure with the other layers shown as ghosts
    else { m.remove("role"); items(d, i).remove("blocks"); } }
  /** how many layers of a role the whole ship has: every layer except the centre exists twice (both sides) */
  public static int total(Map<String, Object> d, String role) { if (!has(d)) return role.equals(BASE) ? 1 : 0; int n = 0; for (int i = 0; i < count(d); i++) if (role(d, i).equals(role)) n += i == center(d) ? 1 : 2; return n; }
  /** the layer a gun at depth z stands on: the layer whose z is nearest to |z| (a gun with z 0 is on the centre layer) */
  public static int layerOf(Map<String, Object> d, double z) { int best = center(d); double bd = 1e18; for (int i = 0; i < count(d); i++) { double k = Math.abs(Math.abs(z) - z(d, i)); if (k < bd - 1e-9) { bd = k; best = i; } } return best; }
  public static boolean onActive(Map<String, Object> d, double z) { return !has(d) || layerOf(d, z) == active(d); }
  /** depth z a new gun gets on the layer being edited (0 on the centre layer) */
  public static double activeZ(Map<String, Object> d) { return has(d) && onOther(d) ? z(d, active(d)) : 0; }
}
