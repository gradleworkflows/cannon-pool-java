package cp;

import java.util.*;
import static cp.Geo.*;

/** core.js "cutting shapes out of convex pieces": craters, bullet tunnels, splinters. */
public final class Cut {
  private Cut() {}
  public static double[][] clipKeep(double[][] P, double nx, double ny, double c) {
    ArrayList<double[]> out = new ArrayList<>(); int n = P.length;
    for (int i = 0; i < n; i++) {
      double[] a = P[i], b = P[(i + 1) % n]; double fa = nx * a[0] + ny * a[1] - c, fb = nx * b[0] + ny * b[1] - c;
      if (fa <= 0) out.add(a);
      if ((fa < 0 && fb > 0) || (fa > 0 && fb < 0)) { double t = fa / (fa - fb); out.add(new double[] { a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t }); }
    }
    return out.toArray(new double[0][]);
  }
  /** convex A minus convex C = a few convex pieces (one per edge of C) */
  public static List<double[][]> convexDiff(double[][] A, double[][] C) {
    int n = C.length; double[] cc = polyCentroid(C); ArrayList<double[][]> pieces = new ArrayList<>(); double[][] rest = A;
    for (int i = 0; i < n && rest.length >= 3; i++) {
      double[] p = C[i], q = C[(i + 1) % n]; double nx = q[1] - p[1], ny = -(q[0] - p[0]); double L = Jx.hypot(nx, ny); if (L < 1e-9) continue;
      nx /= L; ny /= L; double c = nx * p[0] + ny * p[1];
      if (nx * cc[0] + ny * cc[1] > c) { nx = -nx; ny = -ny; c = -c; }
      double[][] out = clipKeep(rest, -nx, -ny, -c);
      if (out.length >= 3 && Math.abs(polyArea(out)) > 1e-3) pieces.add(out);
      rest = clipKeep(rest, nx, ny, c);
    }
    return pieces;
  }
  public static double[][] convexClip(double[][] A, double[][] C) {
    int n = C.length; double[] cc = polyCentroid(C); double[][] r = A;
    for (int i = 0; i < n && r.length >= 3; i++) {
      double[] p = C[i], q = C[(i + 1) % n]; double nx = q[1] - p[1], ny = -(q[0] - p[0]); double L = Jx.hypot(nx, ny); if (L < 1e-9) continue;
      nx /= L; ny /= L; double c = nx * p[0] + ny * p[1];
      if (nx * cc[0] + ny * cc[1] > c) { nx = -nx; ny = -ny; c = -c; }
      r = clipKeep(r, nx, ny, c);
    }
    return r.length >= 3 ? r : new double[0][];
  }
  public static double ptsDistBoundary(double[][] P, double x, double y) { double d = 1e9; for (int i = 0; i < P.length; i++) { double r = distSeg(x, y, P[i], P[(i + 1) % P.length])[0]; if (r < d) d = r; } return d; }
  public static final class Piece { public double[][] pts; public boolean[] inner, fresh; public Piece(double[][] p, boolean[] i, boolean[] f) { pts = p; inner = i; fresh = f; } }
  /** parts = convex pieces with optional inner flags; returns the pieces left after cutting convex C out */
  public static List<Piece> carvePolys(List<Piece> parts, double[][] C, double minArea) {
    ArrayList<Piece> out = new ArrayList<>(); double ma = minArea != 0 ? minArea : 6;
    for (Piece part : parts) {
      ArrayList<double[][]> pcs = new ArrayList<>();
      for (double[][] q : convexDiff(part.pts, C)) { double[][] nq = normalizePoly(q); if (Math.abs(polyArea(nq)) >= ma) pcs.add(nq); }
      for (double[][] q : pcs) {
        int n = q.length; boolean[] inner = new boolean[n], fresh = new boolean[n];
        for (int i = 0; i < n; i++) {
          double[] a = q[i], b = q[(i + 1) % n], m = { (a[0] + b[0]) / 2, (a[1] + b[1]) / 2 }; boolean onC = ptsDistBoundary(C, m[0], m[1]) <= 0.8, inn = false;
          if (!onC) {
            for (double[][] o : pcs) if (o != q && ptsDistBoundary(o, m[0], m[1]) <= 0.8) { inn = true; break; }
            if (!inn && part.inner != null) for (int k = 0; k < part.pts.length; k++) if (part.inner[k] && distSeg(m[0], m[1], part.pts[k], part.pts[(k + 1) % part.pts.length])[0] <= 0.8) { inn = true; break; }
          }
          inner[i] = inn; fresh[i] = onC;
        }
        out.add(new Piece(q, inner, fresh));
      }
    }
    return out;
  }
  /** an irregular convex blob (ellipse rx along ang, ry across), like a splintered crater */
  public static double[][] jaggedBlob(double cx, double cy, double rx, double ry, double ang, int n, double jit) {
    double[][] pts = new double[n][]; double c = Math.cos(ang), s = Math.sin(ang);
    for (int i = 0; i < n; i++) {
      double t = ((double) i / n) * 6.2832 + Rng.random() * 0.2, k = 1 - jit + Rng.random() * 2 * jit, x = Math.cos(t) * rx * k, y = Math.sin(t) * ry * k;
      pts[i] = new double[] { cx + x * c - y * s, cy + x * s + y * c };
    }
    return convexHull(pts);
  }
  public static double[] bbOf(double[][] p) { double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9; for (double[] q : p) { if (q[0] < x0) x0 = q[0]; if (q[0] > x1) x1 = q[0]; if (q[1] < y0) y0 = q[1]; if (q[1] > y1) y1 = q[1]; } return new double[] { x0, y0, x1, y1 }; }
  /** break a convex piece into n+1 convex fragments with random cuts, mostly along the grain */
  public static List<double[][]> fragmentPoly(double[][] poly, int n, double grain, double spread) {
    ArrayList<double[][]> pcs = new ArrayList<>(); pcs.add(poly);
    for (int i = 0; i < n; i++) {
      int bi = 0; double ba = 0; for (int k = 0; k < pcs.size(); k++) { double a = Math.abs(polyArea(pcs.get(k))); if (a > ba) { ba = a; bi = k; } }
      double[][] q = pcs.get(bi); double[] c = polyCentroid(q);
      double a = grain + (Rng.random() - 0.5) * 2 * (Double.isNaN(spread) ? 0.6 : spread), off = (Rng.random() - 0.5) * 0.5;
      double nx = -Math.sin(a), ny = Math.cos(a); double[] bb = bbOf(q); double size = Math.max(bb[2] - bb[0], bb[3] - bb[1]), cc = nx * (c[0] + nx * off * size * 0.3) + ny * (c[1] + ny * off * size * 0.3);
      double[][] A = clipKeep(q, nx, ny, cc), B = clipKeep(q, -nx, -ny, -cc);
      if (A.length < 3 || B.length < 3 || Math.abs(polyArea(A)) < 2 || Math.abs(polyArea(B)) < 2) break;
      pcs.remove(bi); pcs.add(bi, B); pcs.add(bi, A);
    }
    return pcs;
  }
}
