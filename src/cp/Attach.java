package cp;

import java.util.*;

/** What hangs on what on one mast: a spar hangs on the mast (or on another spar that does), a sail hangs on the spars its corners touch. It is worked out from the shapes alone, so nothing has to be set by hand; whatever hangs on nothing is loose and falls when the ship is in a fight. */
public final class Attach {
  private Attach() {}
  public static final double TOL = 3.5;
  public static final class Result {
    /** per spar (same order as Sails.Shape.yards): hangs on the mast or on a spar that does */ public boolean[] sparOk;
    /** per sail (same order as Sails.Shape.sails): how many of its corners touch a spar that is held */ public int[] sailHeld;
    /** per sail: held by at least two corners = hung up properly */ public boolean[] sailOk;
    public boolean allOk() { for (boolean b : sparOk) if (!b) return false; for (boolean b : sailOk) if (!b) return false; return true; }
  }
  static double segDist(double px, double py, double ax, double ay, double bx, double by) { double dx = bx - ax, dy = by - ay, L2 = dx * dx + dy * dy, t = L2 < 1e-9 ? 0 : Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / L2)); return Math.hypot(px - (ax + t * dx), py - (ay + t * dy)); }
  static double segSeg(double[] a, double[] b) {       // the nearest two segments (a, b = x0 y0 x1 y1) come to each other
    double d = Math.min(Math.min(segDist(a[0], a[1], b[0], b[1], b[2], b[3]), segDist(a[2], a[3], b[0], b[1], b[2], b[3])), Math.min(segDist(b[0], b[1], a[0], a[1], a[2], a[3]), segDist(b[2], b[3], a[0], a[1], a[2], a[3])));
    double d1 = (a[2] - a[0]) * (b[1] - a[1]) - (a[3] - a[1]) * (b[0] - a[0]), d2 = (a[2] - a[0]) * (b[3] - a[1]) - (a[3] - a[1]) * (b[2] - a[0]), d3 = (b[2] - b[0]) * (a[1] - b[1]) - (b[3] - b[1]) * (a[0] - b[0]), d4 = (b[2] - b[0]) * (a[3] - b[1]) - (b[3] - b[1]) * (a[2] - b[0]);
    return d1 * d2 < 0 && d3 * d4 < 0 ? 0 : d;
  }
  public static Result analyze(Mast m, Sails.Shape sh) {
    Result r = new Result(); int ns = sh.yards.size(); r.sparOk = new boolean[ns]; double[] axis = { m.x, m.y, m.x, m.y - m.h }; double reach = Math.max(2, m.pw) + TOL;
    for (int i = 0; i < ns; i++) { double[] y = sh.yards.get(i); r.sparOk[i] = segSeg(y, axis) <= reach; }
    for (boolean ch = true; ch; ) { ch = false; for (int i = 0; i < ns; i++) if (!r.sparOk[i]) for (int j = 0; j < ns; j++) if (r.sparOk[j] && segSeg(sh.yards.get(i), sh.yards.get(j)) <= TOL) { r.sparOk[i] = true; ch = true; break; } }
    int n = sh.sails.size(); r.sailHeld = new int[n]; r.sailOk = new boolean[n];
    for (int s = 0; s < n; s++) { int c = 0; for (double[] q : sh.sails.get(s)) for (int i = 0; i < ns; i++) if (r.sparOk[i]) { double[] y = sh.yards.get(i); if (segDist(q[0], q[1], y[0], y[1], y[2], y[3]) <= TOL) { c++; break; } } r.sailHeld[s] = c; r.sailOk[s] = c >= 2; }
    return r;
  }
}
