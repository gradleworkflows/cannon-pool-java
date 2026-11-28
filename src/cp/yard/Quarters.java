package cp.yard;

import static cp.yard.Js.*;

import cp.*;
import java.util.*;

/** Crew quarters on the editable design tree: lists, checks and the automatic layout (stairs first so every floor reaches the top deck, then bunk beds). */
public final class Quarters {
  private Quarters() {}

  public static List<Object> beds(Map<String, Object> d) { return L(d, "beds", true); }
  public static List<Object> stairs(Map<String, Object> d) { return L(d, "stairs", true); }
  public static boolean any(Map<String, Object> d) { List<Object> a = L(d.get("beds")), b = L(d.get("stairs")); return (a != null && !a.isEmpty()) || (b != null && !b.isEmpty()); }
  public static Map<String, Object> bed(double x, double y, boolean flip) { LinkedHashMap<String, Object> m = new LinkedHashMap<>(); m.put("x", x); m.put("y", y); if (flip) m.put("flip", true); return m; }
  public static Map<String, Object> stair(double x0, double y0, double x1, double y1) { LinkedHashMap<String, Object> m = new LinkedHashMap<>(); m.put("x0", x0); m.put("y0", y0); m.put("x1", x1); m.put("y1", y1); return m; }

  /** a stair line stays inside the hull (its top end may touch the weather deck) */
  /** the point lies in the seam between two different hull pieces (each within 8 px): a stair may cross where pieces nearly meet */
  static boolean bridgesPieces(Design d, double x, double y) { int c = 0; for (Block bl : d.blocks) if (Geo.ptNearPoly(bl.pts, x, y, 8)) c++; return c >= 2; }
  public static boolean stairInside(Design d, double x0, double y0, double x1, double y1) {
    double len = Math.hypot(x1 - x0, y1 - y0); int k = (int) Math.max(2, Math.ceil(len / 2));          // fine steps: a thin gap between pieces must not be skipped over
    for (int i = 1; i < k; i++) { double t = (double) i / k, px = x0 + (x1 - x0) * t, py = y0 + (y1 - y0) * t; if (!Interior.nearHull(d, px, py, 2) && !bridgesPieces(d, px, py)) return false; }
    return true;
  }
  /** a stair is steep enough to fit but not a ladder, not a flat ramp */
  public static String stairShape(double x0, double y0, double x1, double y1) { return stairShape(x0, y0, x1, y1, false); }
  /** a ladder (the ladder style) may be as steep as you like, up to straight up */
  public static String stairShape(double x0, double y0, double x1, double y1, boolean ladder) {
    double rise = y0 - y1, run = Math.abs(x1 - x0);
    if (rise < 22) return "A stair must climb at least 22 px";
    if (!ladder && run < rise * 0.35) return "Too steep for a stair: give it more run, or pick the ladder style (steep stairs are ladders)"; if (false) return "Too steep for a stair: give it more run";
    if (run > rise * 3.5) return "Too flat: use the floor";
    return "";
  }

  /** replaces the quarters with an automatic layout; returns a one-line report */
  public static String auto(Map<String, Object> d) {
    d.put("stairs", new ArrayList<Object>()); d.put("beds", new ArrayList<Object>()); d.remove("crew");
    Design td = Design.parse(Js.str(d)); if (td.blocks.isEmpty()) return "Nothing to furnish";
    double cx = 0, n0 = 0; for (Block b : td.blocks) for (double[] p : b.pts) { cx += p[0]; n0++; } cx /= Math.max(1, n0);
    int guard = 0, skipped = 0; HashSet<Integer> failedLevels = new HashSet<>();
    while (guard++ < Nav.MAX_STAIRS + 6 && td.stairs.size() < Nav.MAX_STAIRS) {
      Nav nav = new Nav(td); int N = nav.nodes.size(); int[] comp = new int[N]; Arrays.fill(comp, -1); int nc = 0; ArrayList<ArrayList<Integer>> comps = new ArrayList<>();
      for (int i = 0; i < N; i++) {
        double[] p = nav.nodes.get(i); if (comp[i] >= 0 || nav.reachMain[i] || p[2] == Nav.K_STAIR) continue;
        ArrayList<Integer> c = new ArrayList<>(); ArrayDeque<Integer> q = new ArrayDeque<>(); q.add(i); comp[i] = nc;
        while (!q.isEmpty()) { int a = q.poll(); c.add(a); for (Nav.Edge e : nav.adj.get(a)) if (comp[e.to] < 0 && !nav.reachMain[e.to] && nav.nodes.get(e.to)[2] != Nav.K_STAIR) { comp[e.to] = nc; q.add(e.to); } }
        comps.add(c); nc++;
      }
      comps.removeIf(c -> c.size() < 10 || failedLevels.contains(c.get(0)));       // scraps of floor (the steep ends of the keel) need no stair
      if (comps.isEmpty()) break;
      comps.sort((a, b) -> Double.compare(nav.nodes.get(a.get(0))[1], nav.nodes.get(b.get(0))[1]));          // the highest floor first, so the lower ones can join it
      ArrayList<Integer> c = comps.get(0); double best = 1e18; double[] bs = null;
      for (int ii = 0; ii < c.size(); ii += 2) {
        double[] p = nav.nodes.get(c.get(ii));
        for (int m = 0; m < N; m++) {
          if (!nav.reachMain[m]) continue; double[] q = nav.nodes.get(m); if (q[2] == Nav.K_STAIR || q[3] == p[3]) continue;
          double rise = p[1] - q[1], run = Math.abs(q[0] - p[0]); if (rise < 22 || rise > 520 || run < rise * 0.45 || run > rise * 1.8) continue;
          double score = rise + 0.15 * Math.abs(p[0] - cx) + Math.abs(run - rise) * 0.2; if (score >= best) continue;
          if (!Quarters.stairShape(p[0], p[1], q[0], q[1]).isEmpty()) continue;
          boolean clash = false; for (Design.Stair s : td.stairs) if (Math.abs(s.x0 - p[0]) < 30 && Math.abs(s.y0 - p[1]) < 10) clash = true; if (clash) continue;
          if (!stairInside(td, p[0], p[1], q[0], q[1])) continue;
          best = score; bs = new double[] { p[0], p[1], q[0], q[1] };
        }
      }
      if (bs == null) { failedLevels.add(c.get(0)); skipped++; continue; }
      Design.Stair s = new Design.Stair(); s.x0 = Math.round(bs[0]); s.y0 = Math.round(bs[1] * 10) / 10.0; s.x1 = Math.round(bs[2]); s.y1 = Math.round(bs[3] * 10) / 10.0; td.stairs.add(s);
      stairs(d).add(stair(s.x0, s.y0, s.x1, s.y1));
    }
    // bunk beds: the lowest floors first, spaced out, never in a stair's way
    Nav nav = new Nav(td); int cap = 0; double tot = 0;
    ArrayList<int[]> order = new ArrayList<>(); HashMap<Integer, ArrayList<Integer>> byLvl = new HashMap<>();
    for (int i = 0; i < nav.nodes.size(); i++) { double[] p = nav.nodes.get(i); if (p[2] == Nav.K_STAIR || p[2] == Nav.K_TOP || !nav.reachMain[i]) continue; byLvl.computeIfAbsent((int) p[3], k -> new ArrayList<>()).add(i); tot += Nav.STEP; }
    cap = (int) Math.max(4, Math.min(60, Math.round(tot / (Nav.BED_W + 6) * 0.5)));
    ArrayList<Integer> lv = new ArrayList<>(byLvl.keySet()); lv.sort((a, b) -> Double.compare(nav.nodes.get(byLvl.get(b).get(0))[1], nav.nodes.get(byLvl.get(a).get(0))[1]));         // lowest (largest y) first
    int placed = 0; Design.Bed last;
    outer:
    for (int l : lv) {
      double lastX = -1e9;
      ArrayList<Integer> ids = byLvl.get(l); ids.sort((a, b) -> Double.compare(nav.nodes.get(a)[0], nav.nodes.get(b)[0]));
      for (int id : ids) {
        if (placed >= cap) break outer; double[] p = nav.nodes.get(id);
        if (p[0] - lastX < Nav.BED_W + 6 || !Nav.bedFits(td, p[0], p[1]) || stairNear(td, p[0], p[1])) continue;
        Design.Bed b = new Design.Bed(); b.x = Math.round(p[0]); b.y = Math.round(p[1] * 10) / 10.0; b.flip = placed % 2 == 1; td.beds.add(b); if (Nav.bedCut(td) >= 0) { td.beds.remove(td.beds.size() - 1); continue; } beds(d).add(bed(b.x, b.y, b.flip)); lastX = p[0]; placed++;
      }
    }
    return td.stairs.size() + " stair" + (td.stairs.size() == 1 ? "" : "s") + ", " + placed + " bunk bed" + (placed == 1 ? "" : "s") + " (" + placed * Nav.BUNKS + " crew)" + (skipped > 0 ? "; " + skipped + " floor(s) could not be joined by a stair" : "");
  }
  static boolean stairNear(Design d, double x, double y) {
    for (Design.Stair s : d.stairs) { double len = Math.hypot(s.x1 - s.x0, s.y1 - s.y0); int k = (int) Math.max(2, Math.ceil(len / 6)); for (int i = 0; i <= k; i++) { double t = (double) i / k, px = s.x0 + (s.x1 - s.x0) * t, py = s.y0 + (s.y1 - s.y0) * t; if (py > y - Nav.BED_H - 24 && py < y + 8 && Math.abs(px - x) < Nav.BED_W / 2 + 12) return true; } }
    return false;
  }
}
