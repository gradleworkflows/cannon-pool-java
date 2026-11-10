package cp;

import java.util.*;
import static cp.Geo.*;

/** Pre-fractured timber: every wooden hull block is divided, once when the ship is built, into the shards a real timber hull splits into.
 *  The shards of one designed block share one pattern (so the convex pieces the block is cut into for the physics do not show as long straight seams):
 *  planks run along the grain and their butt joints are staggered like bricks. Shards are held by their contact length, so damage separates a ship into
 *  many irregular timbers instead of the outlines of the designed blocks. Deterministic and independent of the game's random numbers
 *  (the replay tests are unaffected); the application switches it on with ON. */
public final class Fracture {
  private Fracture() {}
  public static boolean ON = false;
  /** typical shard size along / across the grain (px) at hull thickness 1 */
  public static double ALONG = 84, ACROSS = 24;

  static boolean wooden(Body.ExpPart e) { return "oak".equals(e.mat); }

  public static List<Body.ExpPart> all(List<Body.ExpPart> in, double thick) {
    LinkedHashMap<Integer, ArrayList<Body.ExpPart>> bySrc = new LinkedHashMap<>();
    for (Body.ExpPart e : in) bySrc.computeIfAbsent(e.src, k -> new ArrayList<>()).add(e);
    ArrayList<Body.ExpPart> out = new ArrayList<>(); int shard = 0;
    for (ArrayList<Body.ExpPart> g : bySrc.values()) shard = split(g, thick, shard, out);
    return out;
  }

  /** one designed block (its convex parts); appends the shards to out and returns the next free shard id */
  static int split(List<Body.ExpPart> parts, double thick, int shard, List<Body.ExpPart> out) {
    Body.ExpPart e0 = parts.get(0); double area = 0; for (Body.ExpPart e : parts) area += Math.abs(polyArea(e.pts));
    double k = Math.sqrt(Math.max(0.5, thick)), la = ALONG * k, lt = ACROSS * k;
    if (!wooden(e0) || area < 2.4 * la * lt) { for (Body.ExpPart e : parts) { e.shard = shard; out.add(e); } return shard + 1; }
    boolean vertical = e0.tex != Integer.MIN_VALUE && e0.tex >= 100;
    double ku = vertical ? 1 / lt : 1 / la, kv = vertical ? 1 / la : 1 / lt;             // scaled space: one unit = one typical shard
    double bx0 = 1e9, by0 = 1e9, bx1 = -1e9, by1 = -1e9; long hs = 1469598103934665603L;
    for (Body.ExpPart e : parts) for (double[] q : e.pts) { bx0 = Math.min(bx0, q[0]); bx1 = Math.max(bx1, q[0]); by0 = Math.min(by0, q[1]); by1 = Math.max(by1, q[1]); hs = (hs ^ Double.doubleToLongBits(Math.round(q[0] * 10) / 10.0)) * 1099511628211L; hs = (hs ^ Double.doubleToLongBits(Math.round(q[1] * 10) / 10.0)) * 1099511628211L; }
    Random rnd = new Random(hs);
    ArrayList<double[]> seeds = new ArrayList<>();                                   // scaled coordinates (u, v)
    double u0 = bx0 * ku, u1 = bx1 * ku, v0 = by0 * kv, v1 = by1 * kv;
    // rows run along the grain: for horizontal planks a row is one plank (the grain is x), for vertical ones a column; butt joints stagger by half a shard
    int r0 = (int) Math.floor(vertical ? u0 : v0) - 1, r1 = (int) Math.ceil(vertical ? u1 : v1) + 1, c0 = (int) Math.floor(vertical ? v0 : u0) - 1, c1 = (int) Math.ceil(vertical ? v1 : u1) + 1;
    for (int r = r0; r <= r1; r++) {
      double off = (r & 1) * 0.5 + rnd.nextDouble() * 0.2;
      for (int c = c0; c <= c1; c++) {
        if (rnd.nextDouble() < 0.18) continue;                                                   // a missing seed = one longer, bigger timber
        double a = r + 0.5 + (rnd.nextDouble() - 0.5) * 0.5, b = c + off + (rnd.nextDouble() - 0.5) * 0.7;
        double su = vertical ? a : b, sv = vertical ? b : a, x = su / ku, y = sv / kv; boolean in = false;
        for (Body.ExpPart e : parts) if (insideConvex(e.pts, x, y)) { in = true; break; }
        if (in) seeds.add(new double[] { su, sv });
      }
    }
    if (seeds.size() < 2) { for (Body.ExpPart e : parts) { e.shard = shard; out.add(e); } return shard + 1; }
    double minArea = 0.12 * la * lt; ArrayList<Body.ExpPart> made = null;
    for (int pass = 0; pass < 60; pass++) {
      made = new ArrayList<>(); double[] areaOf = new double[seeds.size()];
      for (int i = 0; i < seeds.size(); i++) {
        double[] a = seeds.get(i);
        for (Body.ExpPart e : parts) {
          boolean[] base = new boolean[e.pts.length]; for (int q = 0; q < base.length; q++) base[q] = e.inner != null && q < e.inner.length && e.inner[q];
          double[][] poly = e.pts; boolean[] fl = base;
          for (int j = 0; j < seeds.size() && poly != null; j++) {
            if (j == i) continue; double[] b = seeds.get(j); double du = b[0] - a[0], dv = b[1] - a[1]; if (du * du + dv * dv > 14) continue;
            double nx = 2 * ku * du, ny = 2 * kv * dv, c = b[0] * b[0] + b[1] * b[1] - a[0] * a[0] - a[1] * a[1];
            Object[] r = clip(poly, fl, nx, ny, c); if (r == null) poly = null; else { poly = (double[][]) r[0]; fl = (boolean[]) r[1]; }
          }
          double pa = poly == null ? 0 : Math.abs(polyArea(poly)); if (poly == null || pa < 0.5) continue;
          Body.ExpPart x = new Body.ExpPart(); x.pts = poly; x.mat = e.mat; x.wood = e.wood; x.tex = e.tex; x.cl = e.cl; x.tint = e.tint; x.src = e.src; x.inner = fl; x.shard = shard + i; made.add(x); areaOf[i] += pa;
        }
      }
      int worst = -1; for (int i = 0; i < areaOf.length; i++) if (areaOf[i] < minArea && (worst < 0 || areaOf[i] < areaOf[worst])) worst = i;
      if (worst < 0 || seeds.size() <= 2) break;
      seeds.remove(worst);                                                                // a sliver of a shard would hang by a thread: let its neighbours take the room
    }
    out.addAll(made); shard += seeds.size();
    return shard;
  }

  static boolean insideConvex(double[][] P, double x, double y) {
    int sg = 0; for (int i = 0; i < P.length; i++) { double[] a = P[i], b = P[(i + 1) % P.length]; double z = (b[0] - a[0]) * (y - a[1]) - (b[1] - a[1]) * (x - a[0]); if (z > 1e-9) { if (sg < 0) return false; sg = 1; } else if (z < -1e-9) { if (sg > 0) return false; sg = -1; } }
    return true;
  }

  /** convex polygon clipped to n.p <= c; fl[i] = the edge leaving vertex i is an inner line (an old one of the design, or a crack made here) */
  static Object[] clip(double[][] P, boolean[] fl, double nx, double ny, double c) {
    ArrayList<double[]> v = new ArrayList<>(); ArrayList<Boolean> f = new ArrayList<>(); int n = P.length;
    for (int i = 0; i < n; i++) {
      double[] a = P[i], b = P[(i + 1) % n]; double fa = nx * a[0] + ny * a[1] - c, fb = nx * b[0] + ny * b[1] - c; boolean ina = fa <= 1e-9, inb = fb <= 1e-9;
      if (ina && inb) { v.add(a); f.add(fl[i]); }
      else if (ina) { v.add(a); f.add(fl[i]); double t = fa / (fa - fb); v.add(new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t }); f.add(true); }
      else if (inb) { double t = fa / (fa - fb); v.add(new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t }); f.add(fl[i]); }
    }
    for (int i = v.size() - 1; i >= 0 && v.size() > 1; i--) { double[] a = v.get(i), b = v.get((i + 1) % v.size()); if (Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]) < 1e-7) { v.remove(i); f.remove(i); } }
    if (v.size() < 3) return null;
    boolean[] ff = new boolean[f.size()]; for (int i = 0; i < ff.length; i++) ff[i] = f.get(i);
    return new Object[] { v.toArray(new double[0][]), ff };
  }
}
