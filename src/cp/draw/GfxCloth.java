package cp.draw;

import cp.*;
import java.util.*;
import static cp.Geo.clamp;
import static cp.draw.Gfx.*;

/** gfx.js: sail cloth, mast / yard wood and the bands on them */
public final class GfxCloth {
  /** the part of the world on screen (set every frame in a battle for the loose parts): drawing skips what lies wholly outside it */
  public static final class View { public boolean on; public double x0, x1, y0, y1, z = 1; }
  public static final View VIEW = new View();
  public static void setView(double cx, double cy, double w, double h, double z) { VIEW.on = true; VIEW.z = z; VIEW.x0 = cx - w / 2 - 40; VIEW.x1 = cx + w / 2 + 40; VIEW.y0 = cy - h / 2 - 40; VIEW.y1 = cy + h / 2 + 40; }
  public static boolean inView(double x0, double y0, double x1, double y1) { return !VIEW.on || (x1 >= VIEW.x0 && x0 <= VIEW.x1 && y1 >= VIEW.y0 && y0 <= VIEW.y1); }

  static double[] col3(double[] c, double k) { return new double[] { Math.round(clamp(c[0] * k, 0, 255)), Math.round(clamp(c[1] * k, 0, 255)), Math.round(clamp(c[2] * k, 0, 255)) }; }

  /** a piece of torn-off cloth (flying wreckage): the sail's own picture and colour, in the wreck's own coordinates */
  public static boolean sailPoly(Painter dr, double[][] P, int ti, double[] tint, double k, double alpha, double[] m, Tf tf) {
    if (ti < 0 || ti >= Art.SAIL.size() || m == null) return false;
    Art.Sail A = Art.SAIL.get(ti); double[] c = col3(tint != null ? tint : WHITE, clamp(k, 0, 1));
    dr.tex(map(tf, P), "sail:" + ti, c[0], c[1], c[2], alpha, new double[] { m[0] * A.sc, m[1] * A.sc, m[2] * A.sc, m[3] * A.sc, m[4], m[5] });
    return true;
  }
  /** a sail's cloth: the polygon filled with a sail picture, tiled and anchored at (ox,oy) */
  public static boolean cloth(Painter dr, double[][] pts, int ti, double kk, Tf tf, double alpha, double ox, double oy) {
    if (ti < 0 || ti >= Art.SAIL.size() || pts.length < 3) return false;
    Art.Sail A = Art.SAIL.get(ti); double[] O = pt(tf, ox, oy), X = pt(tf, ox + 1, oy), Y = pt(tf, ox, oy + 1); double s = A.sc, v = Math.round(clamp(kk, 0, 1) * 255);
    dr.tex(map(tf, pts), "sail:" + ti, v, v, v, alpha, new double[] { (X[0] - O[0]) * s, (X[1] - O[1]) * s, (Y[0] - O[0]) * s, (Y[1] - O[1]) * s, O[0], O[1] });
    return true;
  }
  /** mast / yard wood: a grey wood picture tinted to the timber colour, grain along (ux,uy), tiled from the anchor (ox,oy) */
  public static boolean sparFill(Painter dr, double[][] pts, String key, double[] col, Tf tf, double ox, double oy, double ux, double uy, double alpha) {
    Art.Spar A = Art.SPAR.get(key); if (A == null || pts.length < 3) return false;
    double[] O = pt(tf, ox, oy), X = pt(tf, ox + ux, oy + uy), Y = pt(tf, ox - uy, oy + ux); double s = A.sc;
    double r = Math.round(clamp(col[0] * 255 / A.mean, 0, 255)), g = Math.round(clamp(col[1] * 255 / A.mean, 0, 255)), b = Math.round(clamp(col[2] * 255 / A.mean, 0, 255));
    dr.tex(map(tf, pts), "spar:" + key, r, g, b, alpha, new double[] { (X[0] - O[0]) * s, (X[1] - O[1]) * s, (Y[0] - O[0]) * s, (Y[1] - O[1]) * s, O[0], O[1] });
    return true;
  }
  /** a band picture (rope binding / iron band) laid across a spar: centre (cx,cy), (ax,ay) = unit vector across the spar, w across, h along */
  public static boolean band(Painter dr, String key, double cx, double cy, double ax, double ay, double w, double h, Tf tf, double alpha) {
    Art.Spar A = Art.SPAR.get(key); if (A == null) return false;
    double vx = -ay, vy = ax; double[] o = { cx - ax * w / 2 - vx * h / 2, cy - ay * w / 2 - vy * h / 2 };
    double[] O = pt(tf, o[0], o[1]), X = pt(tf, o[0] + ax * w, o[1] + ay * w), Y = pt(tf, o[0] + vx * h, o[1] + vy * h), Z = pt(tf, o[0] + ax * w + vx * h, o[1] + ay * w + vy * h);
    dr.tex(new double[][] { O, X, Z, Y }, "spar:" + key, 255, 255, 255, alpha, new double[] { (X[0] - O[0]) / A.w, (X[1] - O[1]) / A.w, (Y[0] - O[0]) / A.h, (Y[1] - O[1]) / A.h, O[0], O[1] });
    return true;
  }
  /** where the cloth's two sides are at height y: [left, right] */
  static double[] scanRange(double[][] P, double y) {
    double lo = 1e18, hi = -1e18;
    for (int i = 0; i < P.length; i++) { double[] a = P[i], b = P[(i + 1) % P.length]; if ((a[1] - y) * (b[1] - y) <= 0 && a[1] != b[1]) { double x = a[0] + (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]); if (x < lo) lo = x; if (x > hi) hi = x; } }
    return hi >= lo ? new double[] { lo, hi } : null;
  }
  /** the matrix carrying picture points T onto screen points S (an affine map is fixed by three points) */
  static double[] triMatrix(double[][] T, double[][] S) {
    double d1x = T[1][0] - T[0][0], d1y = T[1][1] - T[0][1], d2x = T[2][0] - T[0][0], d2y = T[2][1] - T[0][1], det = d1x * d2y - d1y * d2x; if (Math.abs(det) < 1e-9) return null;
    double p1x = S[1][0] - S[0][0], p1y = S[1][1] - S[0][1], p2x = S[2][0] - S[0][0], p2y = S[2][1] - S[0][1];
    double a = (p1x * d2y - p2x * d1y) / det, c = (p2x * d1x - p1x * d2x) / det, b = (p1y * d2y - p2y * d1y) / det, d = (p2y * d1x - p1y * d2x) / det;
    return new double[] { a, b, c, d, S[0][0] - a * T[0][0] - c * T[0][1], S[0][1] - b * T[0][0] - d * T[0][1] };
  }
  static void fillPoly(Painter dr, double[][] P, String key, double[] col, double alpha, double[] M) { dr.tex(P, key, col[0], col[1], col[2], alpha, M); }

  /** a sail's cloth with its picture warped with the sail as one continuous surface (thin triangles, exact at their corners) */
  public static boolean clothBands(Painter dr, double[][] outline, List<double[][]> pieces, int ti, double kk, Tf tf, double alpha, double my, double[] tint) {
    if (ti < 0 || ti >= Art.SAIL.size() || outline.length < 3) return false;
    Art.Sail A = Art.SAIL.get(ti);
    double ymin = 1e18, ymax = -1e18, wref = 1; for (double[] q : outline) { ymin = Math.min(ymin, q[1]); ymax = Math.max(ymax, q[1]); }
    if (ymax - ymin < 1) return false;
    final int NS = (int) clamp(Math.ceil((ymax - ymin) / 1.5), 2, 260); final double fh = (ymax - ymin) / NS;
    double[][] fine = new double[NS + 1][]; // {y, xc, w}
    for (int i = 0; i <= NS; i++) { double[] r = scanRange(outline, clamp(ymin + i * fh, ymin + 0.01, ymax - 0.01)); fine[i] = r != null ? new double[] { ymin + i * fh, (r[0] + r[1]) / 2, Math.max(r[1] - r[0], 0.5) } : null; if (r != null) wref = Math.max(wref, r[1] - r[0]); }
    double[] firstOk = null; for (double[] q : fine) if (q != null) { firstOk = q; break; } if (firstOk == null) return false;
    for (int i = 0; i <= NS; i++) if (fine[i] == null) fine[i] = i > 0 && fine[i - 1] != null ? fine[i - 1] : firstOk;
    final double s = A.sc, WREF = wref;
    // vert: {px, py, u, v}
    java.util.function.BiFunction<double[], Integer, double[]> vert = (e, sd) -> { double wp = Math.max(e[2], 0.25 * WREF), H = e[2] * 0.6 + 5; return new double[] { e[1] + sd * H, e[0], sd * H / wp * WREF / s, (e[0] - my) / s }; };
    java.util.function.BiFunction<Integer, Integer, Double> quadErr = (j, k) -> {
      double[] e0 = fine[j], e1 = fine[k]; double[][] V = { vert.apply(e0, -1), vert.apply(e0, 1), vert.apply(e1, 1), vert.apply(e1, -1) };
      double[] T1 = triMatrix(new double[][] { { V[0][0], V[0][1] }, { V[1][0], V[1][1] }, { V[2][0], V[2][1] } }, new double[][] { { V[0][2], V[0][3] }, { V[1][2], V[1][3] }, { V[2][2], V[2][3] } });
      double[] T2 = triMatrix(new double[][] { { V[0][0], V[0][1] }, { V[2][0], V[2][1] }, { V[3][0], V[3][1] } }, new double[][] { { V[0][2], V[0][3] }, { V[2][2], V[2][3] }, { V[3][2], V[3][3] } });
      if (T1 == null || T2 == null) return 1e9;
      double worst = 0;
      for (int i = j; i <= k; i++) {
        double[] e = fine[i]; double wp = Math.max(e[2], 0.25 * WREF);
        for (double f : new double[] { -0.5, 0, 0.5 }) {
          double x = e[1] + f * e[2], y = e[0], cr = (V[2][0] - V[0][0]) * (y - V[0][1]) - (V[2][1] - V[0][1]) * (x - V[0][0]); double[] T = cr <= 0 ? T1 : T2;
          double uAff = T[0] * x + T[2] * y + T[4], uTrue = f * e[2] / wp * WREF / s;
          worst = Math.max(worst, Math.abs(uAff - uTrue) * (wp / WREF) * s);
        }
      }
      return worst;
    };
    ArrayList<Integer> rows = new ArrayList<>(); rows.add(0);
    for (int j = 0; j < NS;) { int k = j + 1; for (; k < NS; k++) if (quadErr.apply(j, k + 1) > 0.7) break; rows.add(k); j = k; }
    double[] c = tint != null ? tint : WHITE; double kc = clamp(kk, 0, 1); double[] col = col3(c, kc);
    String key = "sail:" + ti;
    for (int r = 0; r + 1 < rows.size(); r++) {
      double[] e0 = fine[rows.get(r)], e1 = fine[rows.get(r + 1)]; double[][] V = { vert.apply(e0, -1), vert.apply(e0, 1), vert.apply(e1, 1), vert.apply(e1, -1) };
      for (int[] ix : new int[][] { { 0, 1, 2 }, { 0, 2, 3 } }) {
        double[][] W = new double[3][], U = new double[3][], WS = new double[3][];
        for (int i = 0; i < 3; i++) { W[i] = new double[] { V[ix[i]][0], V[ix[i]][1] }; U[i] = new double[] { V[ix[i]][2], V[ix[i]][3] }; WS[i] = pt(tf, W[i][0], W[i][1]); }
        double[] M = triMatrix(U, WS); if (M == null) continue;
        double cx = (W[0][0] + W[1][0] + W[2][0]) / 3, cy = (W[0][1] + W[1][1] + W[2][1]) / 3; double[][] big = new double[3][];
        for (int i = 0; i < 3; i++) { double dx = W[i][0] - cx, dy = W[i][1] - cy, l = Jx.hypot(dx, dy); if (l == 0) l = 1; big[i] = new double[] { W[i][0] + dx / l * 0.9, W[i][1] + dy / l * 0.9 }; }
        for (double[][] pc : pieces) { double[][] cp = Bands.clipConvex(pc, big); if (cp == null || cp.length < 3) continue; fillPoly(dr, map(tf, cp), key, col, alpha, M); }
      }
    }
    return true;
  }
  static boolean insideConvex(double[][] poly, double[][] tri) {
    int n = poly.length;
    for (double[] v : tri) {
      boolean pos = false, neg = false;
      for (int i = 0; i < n; i++) { double[] a = poly[i], b = poly[(i + 1) % n]; double c = (b[0] - a[0]) * (v[1] - a[1]) - (b[1] - a[1]) * (v[0] - a[0]); if (c > 1e-6) pos = true; else if (c < -1e-6) neg = true; if (pos && neg) return false; }
    }
    return true;
  }
  /** The cloth picture bent by the billow itself: sail = current outline, rest = rest outline (same points); (ox,oy) = mast foot; rot = the sail's lean */
  public static boolean clothMesh(Painter dr, double[][] sail, double[][] rest, List<double[][]> pieces, int ti, double kk, Tf tf, double alpha, double ox, double oy, double[] tint, double rot) {
    if (ti < 0 || ti >= Art.SAIL.size() || sail.length < 3 || rest.length != sail.length) return false;
    Art.Sail A = Art.SAIL.get(ti); int n = sail.length; double sc = A.sc; double[] c = tint != null ? tint : WHITE; double kc = clamp(kk, 0, 1); double[] col = col3(c, kc); String key = "sail:" + ti;
    double[][] D = new double[n][]; double maxD = 0; for (int i = 0; i < n; i++) { D[i] = new double[] { sail[i][0] - rest[i][0], sail[i][1] - rest[i][1] }; maxD = Math.max(maxD, Math.max(Math.abs(D[i][0]), Math.abs(D[i][1]))); }
    double rc = Math.cos(rot), rs = Math.sin(rot);
    if (maxD < 0.05) {
      double[] O = pt(tf, ox, oy), X = pt(tf, ox + sc * rc, oy + sc * rs), Y = pt(tf, ox - sc * rs, oy + sc * rc); double[] M = { X[0] - O[0], X[1] - O[1], Y[0] - O[0], Y[1] - O[1], O[0], O[1] };
      for (double[][] pc : pieces) fillPoly(dr, map(tf, pc), key, col, alpha, M);
      return true;
    }
    double x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9; for (double[] r : rest) { x0 = Math.min(x0, r[0]); x1 = Math.max(x1, r[0]); y0 = Math.min(y0, r[1]); y1 = Math.max(y1, r[1]); }
    double size = Math.max(Math.max(x1 - x0, y1 - y0), 1), zc = VIEW.z, mg = Math.min(60, maxD * 1.15 + 2);
    double cell = clamp(0.7 * size / Math.sqrt(zc * maxD + 0.05), 12, Math.max(22, size));
    x0 -= mg; x1 += mg; y0 -= mg; y1 += mg;
    int nx = Math.max(1, (int) Math.ceil((x1 - x0) / cell)), ny = Math.max(1, (int) Math.ceil((y1 - y0) / cell)); double gx = (x1 - x0) / nx, gy = (y1 - y0) / ny;
    double bx0 = 1e9, bx1 = -1e9, by0 = 1e9, by1 = -1e9; for (double[][] pc : pieces) for (double[] q : pc) { bx0 = Math.min(bx0, q[0]); bx1 = Math.max(bx1, q[0]); by0 = Math.min(by0, q[1]); by1 = Math.max(by1, q[1]); }
    double[][] pbox = new double[pieces.size()][]; for (int i = 0; i < pbox.length; i++) { double a = 1e9, b = 1e9, cc = -1e9, d = -1e9; for (double[] q : pieces.get(i)) { a = Math.min(a, q[0]); cc = Math.max(cc, q[0]); b = Math.min(b, q[1]); d = Math.max(d, q[1]); } pbox[i] = new double[] { a - 1, b - 1, cc + 1, d + 1 }; }
    int gw = nx + 1, N = gw * (ny + 1); double[] QX = new double[N], QY = new double[N], TU = new double[N], TV = new double[N], SX = new double[N], SY = new double[N];
    for (int j = 0; j <= ny; j++) for (int i = 0; i <= nx; i++) {
      double px = x0 + i * gx, py = y0 + j * gy; int k = j * gw + i; double sw = 0, dx = 0, dy = 0;
      for (int m = 0; m < n; m++) { double ex = px - rest[m][0], ey = py - rest[m][1], w = 1 / (ex * ex + ey * ey + 1); sw += w; dx += w * D[m][0]; dy += w * D[m][1]; }
      QX[k] = px + dx / sw; QY[k] = py + dy / sw;
      double ux = px - ox, uy = py - oy; TU[k] = (ux * rc + uy * rs) / sc; TV[k] = (-ux * rs + uy * rc) / sc;
      double[] sp = pt(tf, QX[k], QY[k]); SX[k] = sp[0]; SY[k] = sp[1];
    }
    for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) {
      int a = j * gw + i, b = a + 1, cI = a + gw + 1, d = a + gw;
      meshTri(dr, a, b, cI, QX, QY, TU, TV, SX, SY, bx0, bx1, by0, by1, pieces, pbox, key, col, alpha, tf);
      meshTri(dr, a, cI, d, QX, QY, TU, TV, SX, SY, bx0, bx1, by0, by1, pieces, pbox, key, col, alpha, tf);
    }
    return true;
  }
  static void meshTri(Painter dr, int i0, int i1, int i2, double[] QX, double[] QY, double[] TU, double[] TV, double[] SX, double[] SY, double bx0, double bx1, double by0, double by1,
      List<double[][]> pieces, double[][] pbox, String key, double[] col, double alpha, Tf tf) {
    double q0x = QX[i0], q1x = QX[i1], q2x = QX[i2], q0y = QY[i0], q1y = QY[i1], q2y = QY[i2];
    if (Math.max(q0x, Math.max(q1x, q2x)) < bx0 || Math.min(q0x, Math.min(q1x, q2x)) > bx1 || Math.max(q0y, Math.max(q1y, q2y)) < by0 || Math.min(q0y, Math.min(q1y, q2y)) > by1) return;
    if (VIEW.on && (Math.max(SX[i0], Math.max(SX[i1], SX[i2])) < VIEW.x0 || Math.min(SX[i0], Math.min(SX[i1], SX[i2])) > VIEW.x1 || Math.max(SY[i0], Math.max(SY[i1], SY[i2])) < VIEW.y0 || Math.min(SY[i0], Math.min(SY[i1], SY[i2])) > VIEW.y1)) return;
    double d1x = TU[i1] - TU[i0], d1y = TV[i1] - TV[i0], d2x = TU[i2] - TU[i0], d2y = TV[i2] - TV[i0], det = d1x * d2y - d1y * d2x; if (Math.abs(det) < 1e-9) return;
    double p1x = SX[i1] - SX[i0], p1y = SY[i1] - SY[i0], p2x = SX[i2] - SX[i0], p2y = SY[i2] - SY[i0];
    double ma = (p1x * d2y - p2x * d1y) / det, mc = (p2x * d1x - p1x * d2x) / det, mb = (p1y * d2y - p2y * d1y) / det, md = (p2y * d1x - p1y * d2x) / det;
    double[] M = { ma, mb, mc, md, SX[i0] - ma * TU[i0] - mc * TV[i0], SY[i0] - mb * TU[i0] - md * TV[i0] };
    double cx = (q0x + q1x + q2x) / 3, cy = (q0y + q1y + q2y) / 3; double[][] big = { { q0x, q0y }, { q1x, q1y }, { q2x, q2y } };
    for (double[] v : big) { double ex = v[0] - cx, ey = v[1] - cy, l = Jx.hypot(ex, ey); if (l == 0) l = 1; v[0] += ex / l * 0.9; v[1] += ey / l * 0.9; }
    double tx0 = Math.min(big[0][0], Math.min(big[1][0], big[2][0])), tx1 = Math.max(big[0][0], Math.max(big[1][0], big[2][0])), ty0 = Math.min(big[0][1], Math.min(big[1][1], big[2][1])), ty1 = Math.max(big[0][1], Math.max(big[1][1], big[2][1]));
    for (int pi = 0; pi < pieces.size(); pi++) {
      double[] pb = pbox[pi]; if (tx1 < pb[0] || tx0 > pb[2] || ty1 < pb[1] || ty0 > pb[3]) continue;
      double[][] cp = insideConvex(pieces.get(pi), big) ? big : Bands.clipConvex(pieces.get(pi), big); if (cp == null || cp.length < 3) continue;
      fillPoly(dr, map(tf, cp), key, col, alpha, M);
    }
  }
}
