package cp.yard;

import cp.*;
import java.util.*;

/** a cannon may not stand with its barrel inside a deck plank or through a roof (the top edge of a structure): the editor refuses it and takes the gun off */
final class Poke {
  private Poke() {}
  /** null = fine; else what the barrel goes through */
  static String why(Design d, Design.Mount m) {
    Data.Cannon t = Data.CANNONS[m.type]; if (t == null) return null;
    Band bd = m.band >= 0 && m.band < d.bands.size() ? d.bands.get(m.band) : null; double[] gp = YardInt.restPose(d, m, bd);
    double bx = m.x, by = m.y + gp[3], px = bx + gp[0] * t.ph(), py = by + gp[1] * t.ph(), an = Math.toRadians(gp[2]), dx = Math.cos(an), dy = Math.sin(an), tl = t.len;
    double ax = px - dx * 0.4 * tl, ay = py - dy * 0.4 * tl, ex = px + dx * tl, ey = py + dy * tl;
    for (double s = -0.4 * tl; s <= tl; s += 0.5) { double x = px + dx * s, y = py + dy * s;
      for (Design.Deck D : d.decks) { if (!Interior.deckAt(D, x)) continue; double top = Interior.dkTop(D, x), bot = top + Interior.dkT(D, x); if (y > top + 0.8 && y < bot - 0.3) return "a deck"; } }
    for (Block bl : d.blocks) { double[][] P = bl.pts; for (int i = 0; i < P.length; i++) { double[] p = P[i], q = P[(i + 1) % P.length]; double ex2 = q[0] - p[0], ey2 = q[1] - p[1];
      if (Math.abs(ey2) > 0.5 * Math.abs(ex2) || Math.abs(ex2) < 1) continue;       // only a roof: an edge that lies flat. The side wall is where the ports are
      if (cross(ax, ay, ex, ey, p[0], p[1], q[0], q[1])) return "a roof"; } }
    return null;
  }
  static boolean cross(double ax, double ay, double bx, double by, double cx, double cy, double dx, double dy) {
    double d1 = o(cx, cy, dx, dy, ax, ay), d2 = o(cx, cy, dx, dy, bx, by), d3 = o(ax, ay, bx, by, cx, cy), d4 = o(ax, ay, bx, by, dx, dy); return d1 * d2 < 0 && d3 * d4 < 0;
  }
  static double o(double ax, double ay, double bx, double by, double cx, double cy) { return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax); }
  /** the indices (into d.mounts) of the guns that poke through something */
  static List<Integer> bad(Design d, List<String> whys) {
    ArrayList<Integer> r = new ArrayList<>(); for (int i = 0; i < d.mounts.size(); i++) { String w = why(d, d.mounts.get(i)); if (w != null) { r.add(i); whys.add(w); } } return r;
  }
}
