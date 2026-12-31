package cp;

import com.badlogic.gdx.utils.JsonValue;
import static cp.Jx.*;

/** One hull block of a design: a polygon, a material, and how it looks. */
public final class Block {
  public double[][] pts;
  public String mat = "oak";
  public int tex = Integer.MIN_VALUE, wood = Integer.MIN_VALUE, cl = Integer.MIN_VALUE, z = Integer.MIN_VALUE, d = Integer.MIN_VALUE;
  public double[] tint;
  public boolean alive = true;
  /** a structure block (sterncastle, poop deck...) */
  public boolean st;
  /** half-width across the beam as seen in the bow / stern views (0 = worked out from the hull section) */
  public double zw;
  /** stretches of the outer wall of a structure that are open: {edge, t0, t1}, edge i runs from pts[i] to pts[i+1], t along it (0..1) */
  public double[][] open;
  /** the solid wood wall along the inside of the hull skin (set by Design.prepareWalls): base thickness, keel shape, which edges are skin, the size cap, the height range */
  public double wt, ws, tcap, wy0, whh; public boolean[] skin; public java.util.List<double[]> patches;
  /** the wall's thickness (px) on this edge at height yy; 0 where the edge is not hull skin */
  public double wallT(int edge, double xx, double yy) { if (wt <= 0 || skin == null || edge >= skin.length || !skin[edge]) return 0; if (open != null && pts != null && edge < pts.length) { double[] pa = pts[edge], pb = pts[(edge + 1) % pts.length]; double dx = pb[0] - pa[0], dy = pb[1] - pa[1], l2 = dx * dx + dy * dy; if (l2 > 1e-9) { double tt = ((xx - pa[0]) * dx + (yy - pa[1]) * dy) / l2; for (double[] o2 : open) if ((int) o2[0] == edge && tt >= o2[1] - 0.005 && tt <= o2[2] + 0.005 && o2[2] - o2[1] > 0.02) return 0; } } double mul = patchMul(xx, yy); return Math.min(tcap * Math.max(1, mul), wt * mul * (1 + 2 * ws * Math.max(0, Math.min(1, (yy - wy0) / whh)))); }
  /** how many times thicker the wall is here because of brushed areas (1 = not brushed) */
  public double patchMul(double xx, double yy) { double m = 1; if (patches != null) for (double[] p : patches) { double dd = Math.hypot(xx - p[0], yy - p[1]); if (dd >= p[2]) continue; double f = 1 - dd / p[2]; f = f * f * (3 - 2 * f); m = Math.max(m, 1 + (p[3] - 1) * f); } return m; }
  /** the inward unit normal of an edge */
  public double[] inward(int edge) { double[] a = pts[edge], b = pts[(edge + 1) % pts.length]; double dx = b[0] - a[0], dy = b[1] - a[1], l = Math.hypot(dx, dy); if (l < 1e-9) return new double[] { 0, 0 }; double ar = 0; for (int i = 0; i < pts.length; i++) { double[] p = pts[i], q = pts[(i + 1) % pts.length]; ar += p[0] * q[1] - q[0] * p[1]; } double sg = ar > 0 ? 1 : -1; return new double[] { -dy / l * sg, dx / l * sg }; }
  /** the vertical span of the free space inside the wall at x: {top, bottom} or null (the bottom is raised by the thickness of the wall under the floor) */
  public double[] innerSpan(double x) {
    double lo = Double.POSITIVE_INFINITY, hi = Double.NEGATIVE_INFINITY; int n = pts.length;
    for (int i = 0; i < n; i++) { double[] a = pts[i], b = pts[(i + 1) % n]; if ((a[0] - x) * (b[0] - x) > 0) continue;
      if (a[0] == b[0]) { lo = Math.min(lo, Math.min(a[1], b[1])); hi = Math.max(hi, Math.max(a[1], b[1])); continue; }
      double y = a[1] + ((b[1] - a[1]) * (x - a[0])) / (b[0] - a[0]); double t = wallT(i, x, y); double[] nw = inward(i);
      if (t > 0 && Math.abs(nw[1]) > 0.02) { double dy = nw[1] * t / Math.max(0.35, Math.abs(nw[1])) * (Math.abs(nw[1]) < 0.35 ? 1 : 1); y += Math.signum(nw[1]) * t / Math.max(0.35, Math.abs(nw[1])); }
      lo = Math.min(lo, y); hi = Math.max(hi, y); }
    return hi > lo ? new double[] { lo, hi } : null;
  }

  public static Block from(JsonValue j) {
    Block b = new Block();
    b.pts = pts(j.get("pts")); b.mat = str(j, "mat", "oak");
    if (has(j, "tex")) b.tex = (int) num(j, "tex"); if (has(j, "wood")) b.wood = (int) num(j, "wood"); if (has(j, "cl")) b.cl = (int) num(j, "cl"); if (has(j, "z")) b.z = (int) num(j, "z"); if (has(j, "d")) b.d = (int) num(j, "d");
    b.tint = arr(j.get("tint"));
    if (j.has("st")) b.st = bool(j, "st"); b.zw = num(j, "zw", 0);
    if (j.has("alive")) b.alive = bool(j, "alive");
    if (j.has("open")) { double[][] o = pts(j.get("open")); if (o != null && o.length > 0) b.open = o; }
    return b;
  }
}
