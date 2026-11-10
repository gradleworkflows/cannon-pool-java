package cp;

import java.util.*;
import static cp.Geo.*;
import static cp.Interior.*;
import cp.Design.*;

/** struct.js: a small 2D frame solver for the ship's interior (decks + beams + hull supports) and the strength checks for a gun's weight and recoil. */
public final class Struct {
  private Struct() {}
  public static final double IW_DECK = 150, IW_BEAM = 24, SIG0 = 1.1, E0 = 900, NODE_TOL = 6, GUN_ATT = 18, KANC = 2e5, KROT = 6e5, BORE_H = 5;

  /** solid iron I-beams are far stronger than timber for their size: a thick iron frame carries ridiculous loads */
  public static final double IRON_SIG = 3.0;
  public static double stSig(int w, double wear) { return SIG0 * Math.pow(Timbers.structOf(w).h, 0.8) * intLoadMul(w) * (Timbers.structOf(w).iron ? IRON_SIG : 1) * (1 - Math.min(0.85, wear)); }
  public static double stYoung(int w) { Timbers.Timber m = Timbers.structOf(w); return E0 * Math.pow(m.h, 0.7) * (m.iron ? 6 : 1); }

  public static final class Edge { public double[] p, q; public double nx, ny; }
  public static ArrayList<Edge> hullEdges(List<Block> blocks) {
    ArrayList<Edge> out = new ArrayList<>();
    for (Block bl : blocks) {
      double[][] P = bl.pts;
      for (int i = 0; i < P.length; i++) {
        double[] p = P[i], q = P[(i + 1) % P.length]; double dx = q[0] - p[0], dy = q[1] - p[1], l = Jx.hypot(dx, dy); if (l < 1) continue;
        double mx = (p[0] + q[0]) / 2, my = (p[1] + q[1]) / 2, nx = -dy / l, ny = dx / l;
        if (pointInPolyAny(P, mx + nx * 2.5, my + ny * 2.5)) { nx = -nx; ny = -ny; }
        boolean seam = false; for (Block o : blocks) if (o != bl && pointInPolyAny(o.pts, mx + nx * 2.5, my + ny * 2.5)) { seam = true; break; }
        if (seam) continue;
        Edge e = new Edge(); e.p = p; e.q = q; e.nx = nx; e.ny = ny; out.add(e);
      }
    }
    return out;
  }
  static Edge nearestEdge(List<Edge> edges, double x, double y, double[] dOut) {
    Edge best = null; double bd = 1e9; for (Edge e : edges) { double r = distSeg(x, y, e.p, e.q)[0]; if (r < bd) { bd = r; best = e; } }
    dOut[0] = bd; return best;
  }

  public static final class Anc { public double cap; public boolean floor; public int ai; }
  public static final class Node { public double x, y, lat, h, t, colCap; public Anc anc; public boolean rot; }
  public static final class Col { int n0, n1; double cap, hard, L; }
  public static final class Gun { public int n, deck = -1; public String kind; public double ax, ay; public boolean probe; public Col col; public Design.Mount m; }
  public static final class Mem {
    public String k; public int src, n0, n1; public double L, t, wid, A, I, S, E, sa, h, capN; public boolean hull; public Gun gun; double[][] kk, T;
  }
  public static final class Resp { double[] mf, ar; }
  public static final class Model {
    public ArrayList<Node> nodes = new ArrayList<>(); public ArrayList<Mem> mem = new ArrayList<>(); public ArrayList<Gun> guns = new ArrayList<>(); public ArrayList<Integer> anchors = new ArrayList<>(), lats = new ArrayList<>();
    public Design d; public int nP, nReal, n; Band_ bf; Resp[][] resp; Support[] sup;
  }
  static final class Par { String k; int i, n0, n1, w; double t, wear; boolean rot, end0, end1; Node a, b; }
  static final class Pt { double s; int n; Pt(double s, int n) { this.s = s; this.n = n; } }

  /** probes: {x, y} points that act like extra guns (for "how much does this spot carry") */
  public static Model structBuild(Design d, double[][] probes) {
    Model M = new Model(); ArrayList<Node> nodes = M.nodes; ArrayList<Mem> mem = M.mem; ArrayList<Edge> edges = hullEdges(d.blocks);
    final int[] none = {};
    class N { int nd(double x, double y, double tol) { for (int i = 0; i < nodes.size(); i++) if (Jx.hypot(nodes.get(i).x - x, nodes.get(i).y - y) <= tol) return i; Node q = new Node(); q.x = x; q.y = y; nodes.add(q); return nodes.size() - 1; } int nd(double x, double y) { return nd(x, y, NODE_TOL); } }
    N N_ = new N();
    ArrayList<Deck> decks = d.decks; ArrayList<Beam> beams = d.beams; ArrayList<Design.Mount> mounts = new ArrayList<>(d.mounts); int nProbe = probes == null ? 0 : probes.length;
    if (probes != null) for (double[] p : probes) { Design.Mount m = new Design.Mount(); m.x = p[0]; m.y = p[1]; m.type = -1; mounts.add(m); }
    ArrayList<Gun> guns = M.guns;
    for (int mi = 0; mi < mounts.size(); mi++) {
      Design.Mount m = mounts.get(mi); Gun g = new Gun();
      if (m.type == -1) { g.n = N_.nd(m.x, m.y, 1); g.kind = "probe"; g.ax = m.x; g.ay = m.y; g.deck = -1; g.probe = true; guns.add(g); continue; }
      double gy; String kind = "weather"; int deck = -1;
      if (m.band != Design.NOBAND) { deck = gunDeck(d, m); if (deck >= 0) { gy = dkC(decks.get(deck), m.x); kind = "deck"; } else { gy = m.y; kind = "free"; } }
      else {
        double[] tp = topAt(d, m.x); double ty = tp != null ? tp[0] : m.y; gy = ty + 4;
        for (int i = 0; i < decks.size(); i++) { Deck D = decks.get(i); if (m.x >= D.x0 - 2 && m.x <= D.x1 + 2 && dkTop(D, m.x) >= ty - 2 && dkTop(D, m.x) <= ty + 30 && (deck < 0 || dkTop(D, m.x) < dkTop(decks.get(deck), m.x))) deck = i; }
        if (deck >= 0) gy = dkC(decks.get(deck), m.x);
      }
      g.n = N_.nd(m.x, gy, 1); g.kind = kind; g.ax = m.x; g.ay = gy; g.deck = deck; g.m = m; guns.add(g);
    }
    // snapEnd
    java.util.function.BiFunction<Double, Double, Integer> snapEnd = (x, y) -> {
      for (Gun g : guns) if (!g.probe && Jx.hypot(g.ax - x, g.ay - y) <= GUN_ATT) return g.n;
      for (Deck D : decks) if (x >= D.x0 - 2 && x <= D.x1 + 2 && Math.abs(y - dkC(D, x)) <= dkT(D, x) / 2 + 5) return N_.nd(x, dkC(D, x));
      return N_.nd(x, y);
    };
    ArrayList<Par> par = new ArrayList<>();
    for (int i = 0; i < decks.size(); i++) {
      Deck D = decks.get(i); int n = dkShaped(D) ? (int) Math.max(1, Math.ceil((D.x1 - D.x0) / 34)) : 1; int prev = N_.nd(D.x0, dkC(D, D.x0));
      for (int k = 1; k <= n; k++) { double x = D.x0 + (D.x1 - D.x0) * k / n; int nn = N_.nd(x, dkC(D, x)); Par p = new Par(); p.k = "deck"; p.i = i; p.n0 = prev; p.n1 = nn; p.t = dkT(D, (x + D.x0 + (D.x1 - D.x0) * (k - 1) / n) / 2); p.w = D.w; p.wear = D.wear; p.rot = true; p.end0 = k == 1; p.end1 = k == n; par.add(p); prev = nn; }
    }
    for (int i = 0; i < beams.size(); i++) { Beam B = beams.get(i); Par p = new Par(); p.k = "beam"; p.i = i; p.n0 = snapEnd.apply(B.a[0], B.a[1]); p.n1 = snapEnd.apply(B.b[0], B.b[1]); p.t = B.t; p.w = B.w; p.wear = B.wear; par.add(p); }
    for (Par p : par) { p.a = nodes.get(p.n0); p.b = nodes.get(p.n1); }
    for (int i = 0; i < par.size(); i++) for (int j = i + 1; j < par.size(); j++) {
      Par A = par.get(i), B = par.get(j); if (A.n0 == B.n0 || A.n0 == B.n1 || A.n1 == B.n0 || A.n1 == B.n1) continue;
      double rx = A.b.x - A.a.x, ry = A.b.y - A.a.y, sx = B.b.x - B.a.x, sy = B.b.y - B.a.y, den = rx * sy - ry * sx; if (Math.abs(den) < 1e-6) continue;
      double s = ((B.a.x - A.a.x) * sy - (B.a.y - A.a.y) * sx) / den, u = ((B.a.x - A.a.x) * ry - (B.a.y - A.a.y) * rx) / den;
      if (s > 0.04 && s < 0.96 && u > 0.04 && u < 0.96) N_.nd(A.a.x + rx * s, A.a.y + ry * s);
    }
    for (Gun g : guns) {
      if (g.probe && g.kind.equals("probe")) continue;
      double[] col = hullColumn(d, g.ax); if (col == null || col[1] - g.ay < 6) continue;
      double cap = g.kind.equals("weather") ? hullCapAt(d, g.ax, g.ay) : 0.4 * hullCapAt(d, g.ax, g.ay);
      Col c = new Col(); c.n0 = g.n; c.n1 = N_.nd(g.ax, col[1]); c.cap = cap; c.hard = hullHard(d, g.ax, col[1] - 8); c.L = col[1] - g.ay; g.col = c; nodes.get(c.n1).colCap += cap; nodes.get(c.n1).rot = true;
    }
    for (Gun g : guns) if (!g.probe) nodes.get(g.n).lat = Math.max(nodes.get(g.n).lat, (g.kind.equals("weather") ? 1.0 : 0.5) * hullCapAt(d, g.ax, g.ay));
    for (Par p : par) {
      double L = Jx.hypot(p.b.x - p.a.x, p.b.y - p.a.y), ux = (p.b.x - p.a.x) / L, uy = (p.b.y - p.a.y) / L; ArrayList<Pt> pts = new ArrayList<>(); pts.add(new Pt(0, p.n0)); pts.add(new Pt(L, p.n1));
      double tol = p.k.equals("deck") ? p.t / 2 + 4 : NODE_TOL;
      for (int ni = 0; ni < nodes.size(); ni++) { if (ni == p.n0 || ni == p.n1) continue; Node q = nodes.get(ni); double s = (q.x - p.a.x) * ux + (q.y - p.a.y) * uy, perp = Math.abs((q.x - p.a.x) * uy - (q.y - p.a.y) * ux); if (s > 2 && s < L - 2 && perp <= tol) pts.add(new Pt(s, ni)); }
      pts.sort((a, b) -> Double.compare(a.s, b.s));
      for (int k = 0; k + 1 < pts.size(); k++) {
        if (pts.get(k).n == pts.get(k + 1).n) continue;
        Node a = nodes.get(pts.get(k).n), b = nodes.get(pts.get(k + 1).n); double L2 = Jx.hypot(b.x - a.x, b.y - a.y); if (L2 < 1.5) continue;
        double wid = p.k.equals("deck") ? IW_DECK : IW_BEAM; Timbers.Timber m = Timbers.structOf(p.w); Mem e = new Mem();
        e.k = p.k; e.src = p.i; e.n0 = pts.get(k).n; e.n1 = pts.get(k + 1).n; e.L = L2; e.t = p.t; e.wid = wid; e.A = p.t * wid; e.I = wid * p.t * p.t * p.t / 12; e.S = wid * p.t * p.t / 6; e.E = stYoung(p.w); e.sa = stSig(p.w, p.wear); e.h = m.h; e.hull = false; mem.add(e);
      }
      if (p.k.equals("deck")) { if (p.end0) nodes.get(p.n0).rot = true; if (p.end1) nodes.get(p.n1).rot = true; if (Timbers.structOf(p.w).iron) { Timbers.Timber im = Timbers.structOf(p.w); for (Node dn : new Node[] { nodes.get(p.n0), nodes.get(p.n1) }) { dn.h = Math.max(dn.h, im.h); dn.t = Math.max(dn.t, p.t); } } }      // an iron deck bears on the hull like an iron beam
      else { nodes.get(p.n0).h = Math.max(nodes.get(p.n0).h, Timbers.structOf(p.w).h); nodes.get(p.n1).h = Math.max(nodes.get(p.n1).h, Timbers.structOf(p.w).h); if (Timbers.structOf(p.w).iron) { nodes.get(p.n0).t = Math.max(nodes.get(p.n0).t, p.t); nodes.get(p.n1).t = Math.max(nodes.get(p.n1).t, p.t); } }
    }
    for (Gun g : guns) if (g.col != null) {
      Col c = g.col; double sa = SIG0 * Math.pow(c.hard, 0.8), A = Math.max(1, 0.3 * c.cap / sa); Mem e = new Mem();
      e.k = "column"; e.src = -1; e.gun = g; e.n0 = c.n0; e.n1 = c.n1; e.L = Math.max(6, c.L); e.t = 20; e.wid = A / 20; e.A = A; e.I = A * 33; e.S = A * 3.3; e.E = E0 * Math.pow(c.hard, 0.7); e.sa = sa; e.h = c.hard; e.hull = true; e.capN = c.cap; mem.add(e);
    }
    ArrayList<Integer> anchors = M.anchors; double[] dd = new double[1];
    for (int ni = 0; ni < nodes.size(); ni++) {
      Node q = nodes.get(ni); Edge e = nearestEdge(edges, q.x, q.y, dd); if (e == null || dd[0] > 8) continue;
      if (e.ny < -0.65) continue;
      boolean floor = e.ny > 0.5; double cap;
      if (floor) cap = floorCap(d, q.x);
      else { double xi = q.x - sign(e.nx != 0 ? e.nx : 1) * 14; double[] c2 = hullColumn(d, xi); cap = 0.75 * floorCap(d, c2 != null ? xi : q.x); }
      double bear = (1 + 0.45 * clamp(q.h - 1, 0, 3)) * (1 + 3 * clamp((q.t - BEAM_T0) / 16, 0, 1) + 2 * clamp((q.t - 24) / 24, 0, 1));      // a thick iron beam spreads its load over a wide plate on the hull
      Anc a = new Anc(); a.cap = Math.max(1, cap * bear + q.colCap); a.floor = floor; a.ai = anchors.size(); q.anc = a; anchors.add(ni);
    }
    for (int ni = 0; ni < nodes.size(); ni++) if (nodes.get(ni).lat > 0) M.lats.add(ni);
    M.d = d; M.nP = nProbe; M.nReal = d.mounts.size();
    return M;
  }

  // ---- dense linear algebra
  /** RCM-ordered banded LU (no pivoting; K is symmetric positive definite). */
  static final class Band_ {
    int n, bw, w; int[] perm, inv; double[] a;
    double[] solve(double[] b0) {
      double[] b = new double[n]; for (int i = 0; i < n; i++) b[i] = b0[perm[i]];
      for (int k = 0; k < n; k++) { double bk = b[k]; if (bk == 0) continue; int e = Math.min(n - 1, k + bw); for (int i = k + 1; i <= e; i++) b[i] -= a[i * w + (k - i + bw)] * bk; }
      for (int i = n - 1; i >= 0; i--) { double s = b[i]; int e = Math.min(n - 1, i + bw); for (int j = i + 1; j <= e; j++) s -= a[i * w + (j - i + bw)] * b[j]; double dv = a[i * w + bw]; if (dv == 0) dv = 1e-12; b[i] = s / dv; }
      double[] r = new double[n]; for (int i = 0; i < n; i++) r[perm[i]] = b[i]; return r;
    }
  }
  /** reverse Cuthill-McKee order of a graph and the empty band matrix for it */
  static Band_ bandOrder(int n, int[][] adj) {
    int[] deg = new int[n]; for (int i = 0; i < n; i++) deg[i] = adj[i].length;
    int[] order = new int[n]; boolean[] seen = new boolean[n]; int cnt = 0;
    while (cnt < n) {
      int st = -1; for (int i = 0; i < n; i++) if (!seen[i] && (st < 0 || deg[i] < deg[st])) st = i;
      int h = cnt; order[cnt++] = st; seen[st] = true;
      while (h < cnt) { int v = order[h++]; Integer[] bx = new Integer[adj[v].length]; for (int q = 0; q < bx.length; q++) bx[q] = adj[v][q]; java.util.Arrays.sort(bx, (p, q) -> Integer.compare(deg[p], deg[q])); for (int u : bx) if (!seen[u]) { seen[u] = true; order[cnt++] = u; } }
    }
    int[] perm = new int[n], inv = new int[n]; for (int i = 0; i < n; i++) { perm[i] = order[n - 1 - i]; inv[perm[i]] = i; }
    int bw = 0; for (int i = 0; i < n; i++) for (int j : adj[i]) bw = Math.max(bw, Math.abs(inv[i] - inv[j]));
    Band_ B = new Band_(); B.n = n; B.bw = bw; B.w = 2 * bw + 1; B.perm = perm; B.inv = inv; B.a = new double[n * B.w]; return B;
  }
  static void bandFactorize(Band_ B) {
    int n = B.n, bw = B.bw, w = B.w; double[] a = B.a;
    for (int k = 0; k < n; k++) {
      double dk = a[k * w + bw]; if (dk == 0) dk = 1e-12; int e = Math.min(n - 1, k + bw);
      for (int i = k + 1; i <= e; i++) { double f = a[i * w + (k - i + bw)] / dk; if (f == 0) continue; a[i * w + (k - i + bw)] = f; for (int j = k + 1; j <= e; j++) a[i * w + (j - i + bw)] -= f * a[k * w + (j - k + bw)]; }
    }
  }
  static Band_ bandFactor(double[] K, int n) {
    int[] deg = new int[n]; int[][] adj = new int[n][];
    for (int i = 0; i < n; i++) { int c = 0; for (int j = 0; j < n; j++) if (j != i && K[i * n + j] != 0) c++; adj[i] = new int[c]; c = 0; for (int j = 0; j < n; j++) if (j != i && K[i * n + j] != 0) adj[i][c++] = j; deg[i] = adj[i].length; }
    int[] order = new int[n]; boolean[] seen = new boolean[n]; int cnt = 0;
    while (cnt < n) {
      int st = -1; for (int i = 0; i < n; i++) if (!seen[i] && (st < 0 || deg[i] < deg[st])) st = i;
      int h = cnt; order[cnt++] = st; seen[st] = true;
      while (h < cnt) { int v = order[h++]; Integer[] bx = new Integer[adj[v].length]; for (int q = 0; q < bx.length; q++) bx[q] = adj[v][q]; java.util.Arrays.sort(bx, (p, q) -> Integer.compare(deg[p], deg[q])); for (int u : bx) if (!seen[u]) { seen[u] = true; order[cnt++] = u; } }
    }
    int[] perm = new int[n], inv = new int[n]; for (int i = 0; i < n; i++) { perm[i] = order[n - 1 - i]; inv[perm[i]] = i; }
    int bw = 0; for (int i = 0; i < n; i++) for (int j : adj[i]) bw = Math.max(bw, Math.abs(inv[i] - inv[j]));
    Band_ B = new Band_(); B.n = n; B.bw = bw; B.w = 2 * bw + 1; B.perm = perm; B.inv = inv; double[] a = new double[n * B.w]; B.a = a; int w = B.w;
    for (int i = 0; i < n; i++) { int pi = perm[i]; int lo = Math.max(0, i - bw), hi = Math.min(n - 1, i + bw); for (int j = lo; j <= hi; j++) a[i * w + (j - i + bw)] = K[pi * n + perm[j]]; }
    for (int k = 0; k < n; k++) {
      double dk = a[k * w + bw]; if (dk == 0) dk = 1e-12; int e = Math.min(n - 1, k + bw);
      for (int i = k + 1; i <= e; i++) { double f = a[i * w + (k - i + bw)] / dk; if (f == 0) continue; a[i * w + (k - i + bw)] = f; for (int j = k + 1; j <= e; j++) a[i * w + (j - i + bw)] -= f * a[k * w + (j - k + bw)]; }
    }
    return B;
  }
  static int[] luFactor(double[] A, int n) {
    int[] piv = new int[n];
    for (int k = 0; k < n; k++) {
      int p = k; double mx = Math.abs(A[k * n + k]); for (int i = k + 1; i < n; i++) { double v = Math.abs(A[i * n + k]); if (v > mx) { mx = v; p = i; } }
      piv[k] = p;
      if (p != k) for (int j = 0; j < n; j++) { double t = A[k * n + j]; A[k * n + j] = A[p * n + j]; A[p * n + j] = t; }
      double dk = A[k * n + k]; if (dk == 0) dk = 1e-12;
      for (int i = k + 1; i < n; i++) { double f = A[i * n + k] / dk; if (f == 0) continue; A[i * n + k] = f; for (int j = k + 1; j < n; j++) A[i * n + j] -= f * A[k * n + j]; }
    }
    return piv;
  }
  static double[] luSolve(double[] A, int[] piv, int n, double[] b) {
    for (int k = 0; k < n; k++) { int p = piv[k]; if (p != k) { double t = b[k]; b[k] = b[p]; b[p] = t; } }
    for (int k = 0; k < n; k++) for (int i = k + 1; i < n; i++) b[i] -= A[i * n + k] * b[k];
    for (int i = n - 1; i >= 0; i--) { double s = b[i]; for (int j = i + 1; j < n; j++) s -= A[i * n + j] * b[j]; double dv = A[i * n + i]; if (dv == 0) dv = 1e-12; b[i] = s / dv; }
    return b;
  }
  static double p3(double L) { return Math.pow(L, 3); }
  /** returns {k (6x6), T (6x6), G (6x6)} */
  static double[][][] memberK(Mem m, List<Node> nodes) {
    Node a = nodes.get(m.n0), b = nodes.get(m.n1); double L = m.L, c = (b.x - a.x) / L, s = (b.y - a.y) / L, EA = m.E * m.A / L, EI = m.E * m.I;
    double[][] k = { { EA, 0, 0, -EA, 0, 0 }, { 0, 12 * EI / p3(L), 6 * EI / (L * L), 0, -12 * EI / p3(L), 6 * EI / (L * L) }, { 0, 6 * EI / (L * L), 4 * EI / L, 0, -6 * EI / (L * L), 2 * EI / L },
      { -EA, 0, 0, EA, 0, 0 }, { 0, -12 * EI / p3(L), -6 * EI / (L * L), 0, 12 * EI / p3(L), -6 * EI / (L * L) }, { 0, 6 * EI / (L * L), 2 * EI / L, 0, -6 * EI / (L * L), 4 * EI / L } };
    double[][] T = { { c, s, 0, 0, 0, 0 }, { -s, c, 0, 0, 0, 0 }, { 0, 0, 1, 0, 0, 0 }, { 0, 0, 0, c, s, 0 }, { 0, 0, 0, -s, c, 0 }, { 0, 0, 0, 0, 0, 1 } };
    double[][] KT = new double[6][6]; for (int i = 0; i < 6; i++) for (int j = 0; j < 6; j++) { double t = 0; for (int q = 0; q < 6; q++) t += k[i][q] * T[q][j]; KT[i][j] = t; }
    double[][] G = new double[6][6]; for (int i = 0; i < 6; i++) for (int j = 0; j < 6; j++) { double t = 0; for (int q = 0; q < 6; q++) t += T[q][i] * KT[q][j]; G[i][j] = t; }
    return new double[][][] { k, T, G };
  }
  public static Model structSolve(Model M) {
    int N = M.nodes.size(), n = 3 * N;
    // the sparse pattern: a node is coupled to the nodes its members reach (no dense n x n matrix: it was 58 MB and most of the time)
    ArrayList<HashSet<Integer>> nb = new ArrayList<>(); for (int i = 0; i < N; i++) nb.add(new HashSet<>());
    for (Mem m : M.mem) { nb.get(m.n0).add(m.n1); nb.get(m.n1).add(m.n0); }
    int[][] adj = new int[n][];
    for (int ni = 0; ni < N; ni++) for (int c = 0; c < 3; c++) {
      int[] r = new int[2 + 3 * nb.get(ni).size()]; int q = 0; for (int c2 = 0; c2 < 3; c2++) if (c2 != c) r[q++] = 3 * ni + c2; for (int o : nb.get(ni)) for (int c2 = 0; c2 < 3; c2++) r[q++] = 3 * o + c2; adj[3 * ni + c] = r;
    }
    Band_ B = bandOrder(n, adj); int bw = B.bw, w = B.w; double[] a = B.a;
    for (Mem m : M.mem) {
      double[][][] e = memberK(m, M.nodes); m.kk = e[0]; m.T = e[1]; int[] dof = { 3 * m.n0, 3 * m.n0 + 1, 3 * m.n0 + 2, 3 * m.n1, 3 * m.n1 + 1, 3 * m.n1 + 2 };
      for (int i = 0; i < 6; i++) { int pi = B.inv[dof[i]]; for (int j = 0; j < 6; j++) a[pi * w + (B.inv[dof[j]] - pi + bw)] += e[2][i][j]; }
    }
    for (int ni : M.lats) { int p = B.inv[3 * ni]; a[p * w + bw] += 2 * M.nodes.get(ni).lat; }
    for (int ni : M.anchors) { int p = B.inv[3 * ni], p1 = B.inv[3 * ni + 1]; a[p * w + bw] += KANC; a[p1 * w + bw] += KANC; if (M.nodes.get(ni).rot) { int p2 = B.inv[3 * ni + 2]; a[p2 * w + bw] += KROT; } }
    double dmax = 0; for (int i = 0; i < n; i++) dmax = Math.max(dmax, a[i * w + bw]);
    for (int i = 0; i < n; i++) a[i * w + bw] += 1e-9 * dmax + 1e-6;
    M.n = n; bandFactorize(B); M.bf = B;
    M.resp = new Resp[M.guns.size()][3];
    return M;
  }
  static Resp structForces(Model M, double[] u) {
    Resp r = new Resp(); r.mf = new double[M.mem.size() * 4]; r.ar = new double[M.anchors.size() * 2 + M.lats.size()];
    for (int j = 0; j < M.mem.size(); j++) {
      Mem m = M.mem.get(j); int[] dof = { 3 * m.n0, 3 * m.n0 + 1, 3 * m.n0 + 2, 3 * m.n1, 3 * m.n1 + 1, 3 * m.n1 + 2 }; double[] ug = new double[6], ul = new double[6], f = new double[6];
      for (int q = 0; q < 6; q++) ug[q] = u[dof[q]];
      for (int i = 0; i < 6; i++) { double t = 0; for (int q = 0; q < 6; q++) t += m.T[i][q] * ug[q]; ul[i] = t; }
      for (int i = 0; i < 6; i++) { double t = 0; for (int q = 0; q < 6; q++) t += m.kk[i][q] * ul[q]; f[i] = t; }
      r.mf[4 * j] = -f[0]; r.mf[4 * j + 1] = f[1]; r.mf[4 * j + 2] = f[2]; r.mf[4 * j + 3] = f[5];
    }
    for (int k = 0; k < M.anchors.size(); k++) { int ni = M.anchors.get(k); r.ar[2 * k] = -KANC * u[3 * ni]; r.ar[2 * k + 1] = -KANC * u[3 * ni + 1]; }
    for (int k = 0; k < M.lats.size(); k++) { int ni = M.lats.get(k); r.ar[2 * M.anchors.size() + k] = -2 * M.nodes.get(ni).lat * u[3 * ni]; }
    return r;
  }

  // ---- strength checks
  public static double memberUtil(Mem m, double N, double V, double M1, double M2) {
    if (m.hull) return N <= 0 ? -N / m.capN : N / (0.3 * m.capN);
    double r = m.t / Math.sqrt(12), lam = 0.8 * m.L / r, scr = Math.PI * Math.PI * m.E / (lam * lam), sc = Math.min(m.sa, scr / 1.6);
    double ua = N >= 0 ? N / (m.A * m.sa) : -N / (m.A * sc), ub = Math.max(Math.abs(M1), Math.abs(M2)) / (m.S * m.sa), uv = Math.abs(V) / (m.A * 0.4 * m.sa);
    return Math.max(ua + ub, uv);
  }
  public static double anchorUtil(Anc q, double rx, double ry) { double up = -ry, a = up >= 0 ? up / q.cap : -up / (0.3 * q.cap), b = Math.abs(rx) / ((q.floor ? 0.8 : 2.0) * q.cap); return Jx.hypot(a, b); }
  public static final class Weak { public String k; public int i, mem, gun; }
  public static final class Eval { public double ratio; public Weak weak; public double[] mu, au; }
  public static Eval structEval(Model M, int gi, double Fx, double Fy, double Mz) {
    if (M.resp[gi][0] == null) for (int c = 0; c < 3; c++) { double[] b = new double[M.n]; b[3 * M.guns.get(gi).n + c] = 1; b = M.bf.solve(b); M.resp[gi][c] = structForces(M, b); }
    Resp[] R = M.resp[gi]; Eval ev = new Eval(); ev.mu = new double[M.mem.size()]; double worst = 0; Weak weak = null;
    for (int j = 0; j < M.mem.size(); j++) {
      Mem m = M.mem.get(j); int o = 4 * j; double[] g = new double[4];
      for (int q = 0; q < 4; q++) g[q] = Fx * R[0].mf[o + q] + Fy * R[1].mf[o + q] + Mz * R[2].mf[o + q];
      double u = memberUtil(m, g[0], g[1], g[2], g[3]); ev.mu[j] = u;
      if (u > worst) { worst = u; weak = new Weak(); weak.k = m.k; weak.i = m.src; weak.mem = j; weak.gun = m.gun != null ? M.guns.indexOf(m.gun) : -1; }
    }
    ev.au = new double[M.anchors.size()];
    for (int k = 0; k < M.anchors.size(); k++) {
      int ni = M.anchors.get(k); Anc q = M.nodes.get(ni).anc;
      double rx = Fx * R[0].ar[2 * k] + Fy * R[1].ar[2 * k] + Mz * R[2].ar[2 * k], ry = Fx * R[0].ar[2 * k + 1] + Fy * R[1].ar[2 * k + 1] + Mz * R[2].ar[2 * k + 1];
      double u = anchorUtil(q, rx, ry); ev.au[k] = u;
      if (u > worst) { worst = u; weak = new Weak(); weak.k = q.floor ? "floor" : "wall"; weak.i = ni; weak.mem = -1; weak.gun = -1; }
    }
    for (int k = 0; k < M.lats.size(); k++) {
      int ni = M.lats.get(k); int ix = 2 * M.anchors.size() + k;
      double rx = Fx * R[0].ar[ix] + Fy * R[1].ar[ix] + Mz * R[2].ar[ix], u = Math.abs(rx) / M.nodes.get(ni).lat;
      if (u > worst) { worst = u; weak = new Weak(); weak.k = "column"; weak.i = ni; weak.mem = -1; weak.gun = -1; }
    }
    ev.ratio = worst; ev.weak = weak; return ev;
  }

  // ---- cache
  static String structKey(Design d, double[][] probes) {
    StringBuilder s = new StringBuilder(); s.append(Double.toString(d.thick)).append('|');
    for (Block bl : d.blocks) { s.append(bl.mat == null ? "" : bl.mat).append(bl.wood == Integer.MIN_VALUE ? "" : String.valueOf(bl.wood)).append(':'); for (double[] p : bl.pts) s.append(Math.round(p[0] * 10)).append(',').append(Math.round(p[1] * 10)).append(';'); }
    s.append('|'); for (Design.Mount m : d.mounts) s.append(m.type).append(',').append(Double.toString(m.x)).append(',').append(Double.toString(m.y)).append(',').append(m.band == Design.NOBAND ? "-" : String.valueOf(m.band)).append(';');
    s.append('|'); for (Deck D : d.decks) { s.append(Double.toString(D.x0)).append(',').append(Double.toString(D.x1)).append(',').append(Double.toString(D.y)).append(',').append(Double.toString(D.t)).append(',').append(D.w).append(',').append(String.format(java.util.Locale.ROOT, "%.2f", Math.round(D.wear * 20) / 20.0)); if (D.pts != null) s.append('p').append(Arrays.deepToString(D.pts)); if (D.tp != null) s.append('t').append(Arrays.deepToString(D.tp)); s.append(';'); }
    s.append('|'); for (Beam B : d.beams) s.append(Double.toString(B.a[0])).append(',').append(Double.toString(B.a[1])).append(',').append(Double.toString(B.b[0])).append(',').append(Double.toString(B.b[1])).append(',').append(Double.toString(B.t)).append(',').append(B.w).append(',').append(String.format(java.util.Locale.ROOT, "%.2f", Math.round(B.wear * 20) / 20.0)).append(';');
    s.append('|'); for (Band bd : d.bands) s.append(Double.toString(bd.y)).append(',').append(Double.toString(bd.t)).append(';');
    if (probes != null) for (double[] p : probes) s.append('P').append(Double.toString(p[0])).append(',').append(Double.toString(p[1]));
    return s.toString();
  }
  static final LinkedHashMap<String, Model> ST_CACHE = new LinkedHashMap<>();
  static Design fastD; static double fastSig; static Model fastM;
  static double structSig(Design d) {
    double s = d.decks.size() * 7 + d.beams.size() * 13 + d.mounts.size();
    for (Deck D : d.decks) { double a = 0; if (D.pts != null) for (double[] q : D.pts) a += q[0] + q[1] * 3; double b = 0; if (D.tp != null) for (double[] q : D.tp) b += q[0] * 2 + q[1] * 5; s += D.x0 + D.x1 * 3 + D.y * 5 + D.t * 7 + D.w * 11 + a + b; }
    for (Beam B : d.beams) s += B.a[0] + B.a[1] * 3 + B.b[0] * 5 + B.b[1] * 7 + B.t * 11 + B.w * 13; return s;
  }
  public static Model structOfDesign(Design d, double[][] probes) {
    if (probes == null && d.idzRun) { double sg = structSig(d); if (fastD == d && fastSig == sg) return fastM; Model M = structOfDesign2(d, null); fastD = d; fastSig = sg; fastM = M; return M; }
    return structOfDesign2(d, probes);
  }
  public static Model structOfDesign(Design d) { return structOfDesign(d, null); }
  static Model structOfDesign2(Design d, double[][] probes) {
    String key = structKey(d, probes); Model hit = ST_CACHE.get(key); if (hit != null) return hit;
    Model M = structSolve(structBuild(d, probes)); ST_CACHE.put(key, M);
    if (ST_CACHE.size() > 10) { String first = ST_CACHE.keySet().iterator().next(); ST_CACHE.remove(first); }
    return M;
  }

  // ---- the loads of a gun
  public static double[] aimVec(double aimDeg) { return new double[] { Math.cos(aimDeg * Math.PI / 180), Math.sin(aimDeg * Math.PI / 180) }; }
  public static double[] gunForce(Data.Cannon t, double aimDeg, boolean withRecoil) {
    double W = gunWeight(t), R = withRecoil ? gunRecoil(t) : 0; double[] v = aimVec(aimDeg); double Fx = -R * v[0], Fy = W - R * v[1];
    double ph = Jx.tr(t.ph) ? t.ph : 9; return new double[] { Fx, Fy, Math.min(40, Math.max(BORE_H, ph - 4)) * Fx };
  }
  public static double[] designAims(Data.Cannon t) {
    if (Jx.def(t.emin) && t.emin == t.emax) return new double[] { -t.emin, -(180 - t.emin) };
    if (t.emin >= 50) return new double[] { -Math.max(t.emin, 62), -(180 - Math.max(t.emin, 62)), -88 };
    if (t.emax >= 40) return new double[] { -8, -172, -Math.min(t.emax, 80), -(180 - Math.min(t.emax, 80)) };
    return new double[] { -8, -172 };
  }
  public static final class Support { public String kind; public int deck; public double cap, weight, recoil, load, ratio, staticRatio; public Weak weak; }
  public static Support gunSupport(Design d, int mi) {
    Model M = structOfDesign(d); if (M.sup == null || M.sup.length != d.mounts.size()) M.sup = new Support[d.mounts.size()]; if (M.sup[mi] != null) return M.sup[mi];      // the same structure gives the same answer
    Design.Mount m = d.mounts.get(mi); Data.Cannon t = Data.CANNONS[m.type]; double W = gunWeight(t), R = gunRecoil(t); Gun g = M.guns.get(mi);
    boolean hasBeam = false; for (Mem q : M.mem) if (q.k.equals("beam") && (q.n0 == g.n || q.n1 == g.n)) { hasBeam = true; break; }
    String kind = g.kind.equals("free") ? (hasBeam ? "frame" : "none") : g.kind;
    Eval ev0 = structEval(M, mi, 0, W, 0); Eval best = new Eval(); best.ratio = 0;
    for (double a : designAims(t)) { double[] F = gunForce(t, a, true); Eval e = structEval(M, mi, F[0], F[1], F[2]); if (e.ratio > best.ratio) best = e; }
    double ratio = kind.equals("none") ? 9 : best.ratio; Support s = new Support();
    s.kind = kind; s.deck = g.deck; s.cap = (W + R) / Math.max(1e-6, ratio); s.weight = W; s.recoil = R; s.load = W + R; s.ratio = ratio; s.staticRatio = kind.equals("none") ? 9 : ev0.ratio; s.weak = best.weak; M.sup[mi] = s; return s;
  }
  public static final class Shot { public String kind; public double ratio; public Weak weak; public Model M; }
  public static Shot gunShot(Design d, int mi, double aimDeg) {
    Design.Mount m = d.mounts.get(mi); Data.Cannon t = Data.CANNONS[m.type]; Model M = structOfDesign(d); Gun g = M.guns.get(mi);
    boolean hasBeam = false; for (Mem q : M.mem) if (q.k.equals("beam") && (q.n0 == g.n || q.n1 == g.n)) { hasBeam = true; break; }
    String kind = g.kind.equals("free") ? (hasBeam ? "frame" : "none") : g.kind;
    double[] F = gunForce(t, aimDeg, true); Eval e = structEval(M, mi, F[0], F[1], F[2]);
    Shot s = new Shot(); s.kind = kind; s.ratio = kind.equals("none") ? 9 : e.ratio; s.weak = e.weak; s.M = M; return s;
  }
  public static double structProbeCap(Design d, double x, double y, double Fy) {
    Model M = structOfDesign(d, new double[][] { { x, y } }); int gi = M.guns.size() - 1; Eval e = structEval(M, gi, 0, Fy != 0 ? Fy : 1, 0);
    return 1 / Math.max(1e-9, e.ratio) * (Fy != 0 ? Fy : 1);
  }

  /** per deck and per beam the highest utilisation (one gun's design load, or every gun's when mi < 0), plus the floor anchors {x, y, use} */
  public static final class Heat { public double[] deck, beam; public ArrayList<double[]> anchors = new ArrayList<>(); }
  public static Heat stressMap(Design d, int mi) {
    Model M = structOfDesign(d); Heat h = new Heat(); h.deck = new double[d.decks.size()]; h.beam = new double[d.beams.size()]; HashMap<String, double[]> anc = new HashMap<>();
    for (int i = 0; i < d.mounts.size(); i++) {
      if (mi >= 0 && i != mi) continue; Data.Cannon t = Data.CANNONS[d.mounts.get(i).type];
      for (double a : designAims(t)) {
        double[] F = gunForce(t, a, true); Eval e = structEval(M, i, F[0], F[1], F[2]);
        for (int j = 0; j < M.mem.size(); j++) { Mem m = M.mem.get(j); if (e.mu == null || j >= e.mu.length) continue; if (m.k.equals("deck") && m.src >= 0 && m.src < h.deck.length) h.deck[m.src] = Math.max(h.deck[m.src], e.mu[j]); else if (m.k.equals("beam") && m.src >= 0 && m.src < h.beam.length) h.beam[m.src] = Math.max(h.beam[m.src], e.mu[j]); }
        for (int k = 0; k < M.anchors.size(); k++) { Node nd = M.nodes.get(M.anchors.get(k)); if (e.au == null || k >= e.au.length) continue; String key = Math.round(nd.x) + "," + Math.round(nd.y); double[] cur = anc.get(key); if (cur == null || cur[2] < e.au[k]) anc.put(key, new double[] { nd.x, nd.y, e.au[k] }); }
      }
    }
    h.anchors.addAll(anc.values()); return h;
  }
}
