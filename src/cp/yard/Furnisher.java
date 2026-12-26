package cp.yard;

import static cp.yard.Js.*;

import cp.*;
import java.util.*;

/** Fits out the inside of a ship by itself: on every floor the rooms (great cabin aft, wardroom, crew quarters, galley forward; gun deck; hold with stores) with bulkheads and doors,
 *  and the furniture that belongs in each, so the cutaway shows a lived-in ship. Stairs and bunks come after, from Quarters.auto. Replaces rooms, walls and furniture; keeps decks, beams, guns. */
public final class Furnisher {
  private Furnisher() { }
  static final class Lv { double y, xa, xb, ceil; boolean gun; int idx; }
  static final class Rm { String type; double f0, f1; }
  static Map<String, Object> item(Object... kv) { LinkedHashMap<String, Object> m = new LinkedHashMap<>(); for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]); return m; }
  static List<Object> pts(double x0, double y0, double x1, double y1) { return new ArrayList<Object>(Arrays.asList(Arrays.asList((Object) x0, (Object) y0), Arrays.asList((Object) x1, (Object) y0), Arrays.asList((Object) x1, (Object) y1), Arrays.asList((Object) x0, (Object) y1))); }

  /** the walkable levels of the ship, lowest first: the hull floor and every deck, each with the x range inside the hull and the height of the ceiling over it */
  static List<Lv> levels(Design td) {
    double lo = 1e18, hi = -1e18; for (Block b : td.blocks) for (double[] p : b.pts) { lo = Math.min(lo, p[0]); hi = Math.max(hi, p[0]); }
    double xm = (lo + hi) / 2; ArrayList<Double> ys = new ArrayList<>(); double fy = Nav.floorY(td, xm); if (!Double.isNaN(fy)) ys.add(fy);
    for (Design.Deck k : td.decks) { double x = (Math.max(k.x0, lo) + Math.min(k.x1, hi)) / 2, s = Nav.surfaceNear(td, x, k.y, 40); if (!Double.isNaN(s)) ys.add(s); }
    ys.sort((a, b) -> Double.compare(b, a)); ArrayList<Double> u = new ArrayList<>(); for (double y : ys) if (u.isEmpty() || Math.abs(u.get(u.size() - 1) - y) > 12) u.add(y);
    ArrayList<Lv> out = new ArrayList<>();
    for (double y : u) { double[] sp = Interior.hullSpanAtY(td.blocks, y - 10); if (sp == null) continue; Lv v = new Lv(); v.y = y; v.xa = sp[0] + 10; v.xb = sp[1] - 10;
      double hc = Nav.headroom(td, (v.xa + v.xb) / 2, y); if (hc < 46 || v.xb - v.xa < 90) continue; v.ceil = y - Math.min(hc, 120);
      for (Design.Mount m : td.mounts) if (m.y < y + 6 && m.y > y - hc - 10 && m.x > v.xa && m.x < v.xb) v.gun = true; out.add(v); }
    out.sort((a, b) -> Double.compare(a.y, b.y)); for (int i = 0; i < out.size(); i++) out.get(i).idx = i; return out;
  }
  static final Set<String> KNOWN = new HashSet<>(); static { for (Furniture.Type t : Furniture.TYPES) KNOWN.add(t.id); }
  static double w(String t) { Furniture.Type f = Furniture.of(t); return f == null ? 20 : f.w; }

  public static String auto(Map<String, Object> d) {
    Design td = Design.parse(Js.str(d)); if (td.blocks.isEmpty()) return "Nothing to furnish";
    List<Lv> lv = levels(td); if (lv.isEmpty()) return "No floor with enough headroom: build decks first (Interior mode)";
    ArrayList<Object> rooms = new ArrayList<>(), walls = new ArrayList<>(), furn = new ArrayList<>(); int living = -1;
    for (int i = 0; i < lv.size() - 1; i++) if (!lv.get(i).gun) { living = i; break; }             // the highest floor that is not the gun deck (and not the hold) is the cabin deck
    if (living < 0) for (int i = 0; i < lv.size(); i++) if (!lv.get(i).gun) { living = i; break; }
    int lowest = lv.size() - 1; int nroom = 0, nwall = 0;
    for (Lv v : lv) {
      List<Rm> plan = new ArrayList<>();
      if (v.idx == lowest && lv.size() > 1) { plan.add(rm("bread", 0, 0.13)); plan.add(rm("hold", 0.13, 0.86)); plan.add(rm("boatswain", 0.86, 1)); }
      else if (v.gun) plan.add(rm("gundeck", 0, 1));
      else if (v.idx == living && v.xb - v.xa < 420) { plan.add(rm("captain", 0, 0.55)); plan.add(rm("wardroom", 0.55, 1)); }
      else if (v.idx == living) { plan.add(rm("captain", 0, 0.22)); plan.add(rm("wardroom", 0.22, 0.36)); plan.add(rm("quarters", 0.36, 0.80)); plan.add(rm("galley", 0.80, 1)); }
      else { plan.add(rm("quarters", 0, 0.7)); plan.add(rm("carpenter", 0.7, 0.85)); plan.add(rm("purser", 0.85, 1)); }
      double L = v.xb - v.xa; double h = v.y - v.ceil;
      for (Rm r : plan) { double x0 = v.xa + r.f0 * L, x1 = v.xa + r.f1 * L;
        rooms.add(item("type", r.type, "pts", pts(x0 + 1, v.ceil, x1 - 1, v.y), "paper", "none", "skirt", "none")); nroom++;
        if (r.f0 > 0 && nwall < Interior.MAX_WALLS - 1 && h >= 52) { double dh = Math.min(Design.Wall.DOOR_H, h - 4) / h; walls.add(item("a", Arrays.asList((Object) x0, (Object) v.y), "b", Arrays.asList((Object) x0, (Object) v.ceil), "t", 4.0, "w", 0.0, "doors", new ArrayList<Object>(Arrays.asList(Arrays.asList((Object) 0.0, (Object) dh))))); nwall++; }
        fit(r, x0, x1, v, td, furn); }
    }
    d.put("rooms", rooms); d.put("walls", walls); d.put("furn", furn);
    return nroom + " rooms, " + nwall + " bulkheads, " + furn.size() + " pieces of furniture";
  }
  static Rm rm(String t, double a, double b) { Rm r = new Rm(); r.type = t; r.f0 = a; r.f1 = b; return r; }
  /** what stands in a room: a list of pieces from the aft wall to the forward wall, spaced out; none where a gun stands */
  static void fit(Rm r, double x0, double x1, Lv v, Design td, List<Object> out) {
    String[] floor; boolean[] fl = null; double top = v.y - v.ceil;
    switch (r.type) {
      case "captain": floor = new String[] { "captain_bed", "wardrobe", "captain_desk", "armchair", "sideboard", "bookcase", "sea_chest" }; break;
      case "wardroom": floor = new String[] { "long_table", "side_chair", "settle_bench", "glazed_cabinet" }; break;
      case "galley": floor = new String[] { "galley_stove", "galley_dresser", "kitchen_table", "plate_rack", "pantry", "meat_safe" }; break;
      case "quarters": floor = new String[] { "sea_chest", "peg_rack", "sea_chest" }; break;
      case "gundeck": floor = new String[] { "weapon_rack", "cask", "ball_rack", "cask", "weapon_rack" }; break;
      case "bread": floor = new String[] { "cask", "cask", "pantry" }; break;
      case "hold": floor = new String[] { "cask", "cask", "cask", "cask", "iron_chest", "cask" }; break;
      case "boatswain": floor = new String[] { "peg_rack", "sea_chest", "ball_rack" }; break;
      case "carpenter": floor = new String[] { "chest_of_drawers", "sea_chest", "peg_rack" }; break;
      case "purser": floor = new String[] { "writing_desk", "sea_chest", "cask" }; break;
      default: floor = new String[0];
    }
    double x = x0 + 6; int k = 0; boolean casks = r.type.equals("hold") || r.type.equals("bread");
    while (floor.length > 0 && x < x1 - 8 && k < 40) {
      String t = floor[k % floor.length]; if (!KNOWN.contains(t)) { k++; continue; } double fw = w(t); Furniture.Type ty = Furniture.of(t);
      if (x + fw > x1 - 4) break; if (ty.h > top - 4) { k++; continue; }
      boolean clash = false; for (Design.Mount m : td.mounts) if (Math.abs(m.x - (x + fw / 2)) < fw / 2 + 22 && m.y > v.ceil - 4 && m.y < v.y + 6) clash = true;
      if (!clash) { out.add(item("t", t, "x", x + fw / 2, "y", v.y, "flip", (k / floor.length) % 2 == 1));
        if (casks && t.equals("cask") && ty.h * 2 < top - 2) out.add(item("t", "cask", "x", x + fw / 2, "y", v.y - ty.h, "flip", false)); }       // casks stand two high in the hold
      x += fw + (casks ? 2 : 14 + (k % 3) * 6); k++;
    }
    if (Furniture.of("hanging_lamp") != null && !r.type.equals("hold") && x1 - x0 > 60) out.add(item("t", "hanging_lamp", "x", (x0 + x1) / 2, "y", v.ceil, "flip", false));
    if (r.type.equals("wardroom") && Furniture.of("mess_table") != null && x1 - x0 > 70) out.add(item("t", "mess_table", "x", (x0 + x1) / 2 + 20, "y", v.ceil, "flip", false));
  }
}
