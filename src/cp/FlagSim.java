package cp;

import java.util.ArrayList;

/** A flag as real cloth: a grid of threads (points joined by edges that carry the load), bent on to the mast at two toggles, blown by the apparent wind and pulled by its weight.
 *  The cloth moves in three dimensions (x along the ship, y down, z toward the viewer): it flutters out of the plane, the wind catches it where it is turned across the flow, and the folds that result are what is drawn.
 *  Every edge has a health: loaded past what it can bear it wears and then parts, and a rip runs on from the place it started because the neighbours of a parted thread take its load. A shot cuts the threads it passes through.
 *  The toggles have a strength too: shot, or loaded too hard, one lets go and the flag swings from the other; both, and it blows away. The cloth's own units are the ship's pixels. */
public final class FlagSim {
  public final int nu, nv, np; public final double W, H, dx, dy; public final boolean ensign;
  public final double[] x, y, z, ox, oy, oz, ax, ay, az; final int[] cnt;
  final int[] ea, eb; final double[] rest, hp, stiff; final boolean[] alive; int ne, ns, nh;
  final ArrayList<Integer>[] dependents; final ArrayList<Integer>[] pEdges;
  public boolean topPin = true, botPin = true; public double topD, botD, pinY, freeT, t, load, loadMax, maxStretch;
  public int worst, stepN; public int dirS = 1, dead, cells, ripped; public double[] lastWind = new double[3];
  /** px of cloth speed per unit of apparent wind */ public static final double VK = 78;
  /** gravity, quadratic wind drag on a face turned across the flow, drag along it, air drag on the motion */
  public static final double G = 46, KQ = 0.14, KT = 0.045, DAMP = 0.9;
  /** the load (mean acceleration of the cloth) a toggle bears before it lets go; the threads' own limits */
  /** the toggles are bent on a little closer than the hoist edge is long: the edge has some slack and bows out, as a real one does */
  public static final double TOGGLE = 0.97;
  public static final double PIN_CAP = 3200, FATIGUE_S = 1.16, FATIGUE_K = 0.6;

  @SuppressWarnings("unchecked") public FlagSim(double W, double H, boolean ensign, int dir) {
    this.W = W; this.H = H; this.ensign = ensign; dirS = dir >= 0 ? 1 : -1;
    nu = ensign ? 24 : 30; nv = ensign ? 12 : 3; np = nu * nv; dx = W / (nu - 1); dy = H / (nv - 1); cells = (nu - 1) * (nv - 1);
    x = new double[np]; y = new double[np]; z = new double[np]; ox = new double[np]; oy = new double[np]; oz = new double[np]; ax = new double[np]; ay = new double[np]; az = new double[np]; cnt = new int[np];
    int maxE = np * 7; ea = new int[maxE]; eb = new int[maxE]; rest = new double[maxE]; hp = new double[maxE]; stiff = new double[maxE]; alive = new boolean[maxE];
    dependents = new ArrayList[maxE]; pEdges = new ArrayList[np]; for (int i = 0; i < np; i++) pEdges[i] = new ArrayList<>();
    nh = (nu - 1) * nv; for (int j = 0; j < nv; j++) for (int i = 0; i < nu - 1; i++) edge(P(i, j), P(i + 1, j), 1.0, true);
    for (int j = 0; j < nv - 1; j++) for (int i = 0; i < nu; i++) edge(P(i, j), P(i, j + 1), 1.0, true); ns = ne;
    for (int j = 0; j < nv - 1; j++) for (int i = 0; i < nu - 1; i++) { int a = edge(P(i, j), P(i + 1, j + 1), 0.45, false), b = edge(P(i + 1, j), P(i, j + 1), 0.45, false); for (int e : cellE(i, j)) { dep(e, a); dep(e, b); } }
    for (int j = 0; j < nv; j++) for (int i = 0; i < nu - 2; i++) { int a = edge(P(i, j), P(i + 2, j), 0.12, false); dep(hE(i, j), a); dep(hE(i + 1, j), a); }
    for (int j = 0; j < nv - 2; j++) for (int i = 0; i < nu; i++) { int a = edge(P(i, j), P(i, j + 2), 0.12, false); dep(vE(i, j), a); dep(vE(i, j + 1), a); }
    for (int j = 0; j < nv; j++) for (int i = 0; i < nu; i++) { int p = P(i, j); x[p] = dirS * i * dx; y[p] = j * dy; z[p] = 0.025 * H * Math.sin(i * 0.8 + j * 0.3) * Math.min(1, i / 3.0); ox[p] = x[p]; oy[p] = y[p]; oz[p] = z[p]; }
    for (int e = 0; e < ne; e++) { rest[e] = Math.hypot(x[ea[e]] - x[eb[e]], y[ea[e]] - y[eb[e]]); if (rest[e] < 1e-9) rest[e] = 1e-9; }
  }
  int P(int i, int j) { return j * nu + i; }
  int hE(int i, int j) { return j * (nu - 1) + i; }
  int vE(int i, int j) { return nh + j * nu + i; }
  int[] cellE(int i, int j) { return new int[] { hE(i, j), hE(i, j + 1), vE(i, j), vE(i + 1, j) }; }
  int edge(int a, int b, double k, boolean structural) { int e = ne++; ea[e] = a; eb[e] = b; stiff[e] = k; hp[e] = 1; alive[e] = true; if (structural) { dependents[e] = new ArrayList<>(); pEdges[a].add(e); pEdges[b].add(e); } return e; }
  void dep(int structural, int other) { dependents[structural].add(other); }
  /** the edges along the border of the flag are hemmed: doubled cloth that does not wear (a shot still cuts it) */
  boolean hemmed(int e) { if (e < nh) { int j = e / (nu - 1); return j == 0 || j == nv - 1; } int k = e - nh, i = k % nu; return i == 0 || i == nu - 1; }
  public boolean cellAlive(int i, int j) { for (int e : cellE(i, j)) if (!alive[e]) return false; return true; }
  /** the flag is bent on at the top toggle, and at the bottom one */
  boolean pinned(int p) { return (p == 0 && topPin) || (p == (nv - 1) * nu && botPin); }
  public boolean onMast() { return topPin || botPin; }

  void breakEdge(int e) {
    if (!alive[e]) return; alive[e] = false; if (e < ns) { ripped++; for (int d : dependents[e]) alive[d] = false;
      for (int end : new int[] { ea[e], eb[e] }) for (int n : pEdges[end]) if (alive[n]) hp[n] -= 0.25; }      // the neighbours take the load of the thread that parted: the rip runs on
  }
  public void count() { int d = 0; for (int j = 0; j < nv - 1; j++) for (int i = 0; i < nu - 1; i++) if (!cellAlive(i, j)) d++; dead = d; }
  public double deadFrac() { return dead / (double) cells; }

  /** one step of the cloth: the apparent wind (signed, in the wind's units), how far the halyard has run down, in px */
  public void step(double dt, double app, double drop, double time) {
    t = time; double V = app * VK;
    if (((app >= 0) ? 1 : -1) != dirS && Math.abs(app) < 0.1 && onMast()) { dirS = -dirS; for (int p = 0; p < np; p++) { x[p] = -x[p]; ox[p] = -ox[p]; } }     // the wind has turned through calm: the flag swings round the mast
    pinY = drop; if (topPin) { x[0] = ox[0] = 0; y[0] = oy[0] = pinY; z[0] = oz[0] = 0; } int bp = (nv - 1) * nu; if (botPin) { x[bp] = ox[bp] = 0; y[bp] = oy[bp] = pinY + H * TOGGLE; z[bp] = oz[bp] = 0; }
    java.util.Arrays.fill(ax, 0); java.util.Arrays.fill(ay, 0); java.util.Arrays.fill(az, 0); java.util.Arrays.fill(cnt, 0);
    double inv = 1 / Math.max(1e-6, dt);
    for (int j = 0; j < nv - 1; j++) for (int i = 0; i < nu - 1; i++) { if (!cellAlive(i, j)) continue; int a = P(i, j), b = P(i + 1, j), c = P(i, j + 1), d = P(i + 1, j + 1); tri(a, b, c, V, inv); tri(b, d, c, V, inv); }
    double sx = 0, sy = 0, sz = 0, n = 0;
    for (int p = 0; p < np; p++) { if (cnt[p] > 0) { ax[p] /= cnt[p]; ay[p] /= cnt[p]; az[p] /= cnt[p]; } else { double[] w = wind(V, x[p], y[p], z[p]); ax[p] = 1.5 * (w[0] - (x[p] - ox[p]) * inv); ay[p] = 1.5 * (w[1] - (y[p] - oy[p]) * inv); az[p] = 1.5 * (w[2] - (z[p] - oz[p]) * inv); } ay[p] += G; if (cnt[p] > 0) { sx += ax[p]; sy += ay[p]; sz += az[p]; n++; } }
    load = n > 0 ? Math.sqrt(sx * sx + sy * sy + sz * sz) / n : 0; loadMax = Math.max(loadMax, load);
    double d2 = dt * dt, damp = Math.pow(DAMP, dt * 10);
    for (int p = 0; p < np; p++) { if (pinned(p)) continue; double vx = (x[p] - ox[p]) * damp, vy = (y[p] - oy[p]) * damp, vz = (z[p] - oz[p]) * damp; ox[p] = x[p]; oy[p] = y[p]; oz[p] = z[p]; x[p] += vx + ax[p] * d2; y[p] += vy + ay[p] * d2; z[p] += vz + az[p] * d2; }
    for (int it = 0; it < 12; it++) for (int e0 = 0; e0 < ne; e0++) { int e = (it & 1) == 0 ? e0 : ne - 1 - e0; if (!alive[e]) continue; int p = ea[e], q = eb[e]; boolean pp = pinned(p), pq = pinned(q); if (pp && pq) continue;
      double dxx = x[q] - x[p], dyy = y[q] - y[p], dzz = z[q] - z[p], l = Math.sqrt(dxx * dxx + dyy * dyy + dzz * dzz); if (l < 1e-9) continue;
      double diff = (l - rest[e]) / l * stiff[e]; if (e < ns && diff < 0 && false) continue; double wp = pp ? 0 : 1, wq = pq ? 0 : 1, k = diff / (wp + wq);
      x[p] += dxx * k * wp; y[p] += dyy * k * wp; z[p] += dzz * k * wp; x[q] -= dxx * k * wq; y[q] -= dyy * k * wq; z[q] -= dzz * k * wq; }
    if (topPin) { x[0] = 0; y[0] = pinY; z[0] = 0; } if (botPin) { x[bp] = 0; y[bp] = pinY + H * TOGGLE; z[bp] = 0; }
    boolean broke = false; double ms = 1;       // wear and breaking
    for (int e = 0; e < ns; e++) { if (!alive[e]) continue; double l = Math.sqrt(sq(x[eb[e]] - x[ea[e]]) + sq(y[eb[e]] - y[ea[e]]) + sq(z[eb[e]] - z[ea[e]])), s = l / rest[e]; if (hemmed(e)) continue; if (s > ms) { ms = s; worst = e; }
      boolean tape = hemmed(e);      // the hems and the taped hoist edge do not wear
      double thr = FATIGUE_S - 0.13 * (1 - Math.max(0, Math.min(1, hp[e])));      // a thread already damaged wears at a lower strain
      if (s > thr && !tape) hp[e] -= (s - thr) * dt * FATIGUE_K;
      if (hp[e] <= 0 || s > 1 + 0.45 * Math.min(1, hp[e]) + 0.12) { breakEdge(e); broke = true; } }
    if ((++stepN & 15) == 0) for (int p = 0; p < np; p++) if (Math.abs(x[p]) > 7 * W + 40 || y[p] > pinY + 7 * W + 60) { for (int e : pEdges[p]) breakEdge(e); }      // a scrap blown far off is gone
    maxStretch = ms; if (broke) { count(); for (int e = 0; e < ns; e++) if (alive[e] && hp[e] <= 0) breakEdge(e); count(); }
    double per = load;      // a toggle bears half the load of the whole cloth; it lets go when that passes what it can bear (less, the more it was hit)
    if (topPin && per > PIN_CAP * (1 - topD)) topPin = false; if (botPin && per > PIN_CAP * (1 - botD)) botPin = false;
    if (!onMast()) freeT += dt;
  }
  static double sq(double a) { return a * a; }
  double[] wind(double V, double px, double py, double pz) {
    double a = Math.abs(V), ph = 8.5 * t - 0.62 * (px * Math.signum(V == 0 ? 1 : V)); double[] w = lastWind;
    w[0] = V * (1 + 0.22 * Math.sin(1.3 * t + 0.2 * py)); w[1] = a * 0.13 * Math.sin(2.1 * t + 0.4 * px); w[2] = a * (0.55 * Math.sin(ph) + 0.28 * Math.sin(2.3 * ph + 1.1 * py / Math.max(1, H) * 3));
    return w;
  }
  void tri(int a, int b, int c, double V, double inv) {
    double ux = x[b] - x[a], uy = y[b] - y[a], uz = z[b] - z[a], vx = x[c] - x[a], vy = y[c] - y[a], vz = z[c] - z[a];
    double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx, l = Math.sqrt(nx * nx + ny * ny + nz * nz); if (l < 1e-9) return; nx /= l; ny /= l; nz /= l;
    double cx = (x[a] + x[b] + x[c]) / 3, cy = (y[a] + y[b] + y[c]) / 3, cz = (z[a] + z[b] + z[c]) / 3;
    double mvx = ((x[a] - ox[a]) + (x[b] - ox[b]) + (x[c] - ox[c])) / 3 * inv, mvy = ((y[a] - oy[a]) + (y[b] - oy[b]) + (y[c] - oy[c])) / 3 * inv, mvz = ((z[a] - oz[a]) + (z[b] - oz[b]) + (z[c] - oz[c])) / 3 * inv;
    double[] w = wind(V, cx, cy, cz); double rx = w[0] - mvx, ry = w[1] - mvy, rz = w[2] - mvz, vn = rx * nx + ry * ny + rz * nz, qn = KQ * vn * Math.abs(vn);
    double tx = rx - vn * nx, ty = ry - vn * ny, tz = rz - vn * nz, tl = Math.sqrt(tx * tx + ty * ty + tz * tz), kt = KT * tl;
    double fx = qn * nx + kt * tx, fy = qn * ny + kt * ty, fz = qn * nz + kt * tz;
    for (int p : new int[] { a, b, c }) { ax[p] += fx; ay[p] += fy; az[p] += fz; cnt[p]++; }
  }

  // ------------------------------------------------------------------ damage
  /** a ball (or a piece of rigging) goes through the cloth at (u, v) with radius r, in cloth heights: the threads it passes through are cut, those around it weakened, and the cloth jolts */
  public void hit(double u, double v, double r) {
    double hx = u * W, hy = v * H, rr = r * H;
    for (int e = 0; e < ns; e++) { int a = ea[e], b = eb[e]; double mx = (x0(a) + x0(b)) / 2, my = (y0(a) + y0(b)) / 2, d = Math.hypot(mx - hx, my - hy); if (alive[e] && d <= rr) breakEdge(e); else if (alive[e] && d <= rr * 3 + dx) hp[e] *= 0.3 + 0.7 * (d / (rr * 3 + dx)); }
    if (Math.hypot(hx, hy) < rr + 0.07 * H) { topD = Math.min(1, topD + 0.75); } if (Math.hypot(hx, H - hy) < rr + 0.07 * H) { botD = Math.min(1, botD + 0.75); }
    if (Math.hypot(hx, hy) < rr * 0.8) topPin = false; if (Math.hypot(hx, H - hy) < rr * 0.8) botPin = false;
    for (int p = 0; p < np; p++) { double d = Math.hypot(x0(p) - hx, y0(p) - hy); if (d < rr * 4 + 2 * dx && !pinned(p)) { double k = (1 - d / (rr * 4 + 2 * dx)) * 0.9; oz[p] -= k * (0.5 + 0.5 * Math.sin(p * 12.9)) * H * 0.12; } }
    count();
  }
  double x0(int p) { return dirS * x[p]; }
  double y0(int p) { return y[p] - pinY; }
  public void blowAway() { topPin = false; botPin = false; }

  // ------------------------------------------------------------------ what it looks like
  /** the screen position of the cloth at (u, v), relative to the top toggle at full hoist (a slight view from above and the side shows how far the cloth is out of the plane) */
  public void at(double u, double v, double[] o) {
    double gu = Math.max(0, Math.min(1, u)) * (nu - 1), gv = Math.max(0, Math.min(1, v)) * (nv - 1); int i = Math.min(nu - 2, (int) gu), j = Math.min(nv - 2, (int) gv); double fu = gu - i, fv = gv - j;
    int a = P(i, j), b = P(i + 1, j), c = P(i, j + 1), d = P(i + 1, j + 1); double w00 = (1 - fu) * (1 - fv), w10 = fu * (1 - fv), w01 = (1 - fu) * fv, w11 = fu * fv;
    double X = x[a] * w00 + x[b] * w10 + x[c] * w01 + x[d] * w11, Y = y[a] * w00 + y[b] * w10 + y[c] * w01 + y[d] * w11, Z = z[a] * w00 + z[b] * w10 + z[c] * w01 + z[d] * w11;
    o[0] = X + 0.12 * Z * dirS; o[1] = Y + 0.28 * Z;
  }
  /** the lit side: how squarely the cloth at (u, v) faces the light (about 0.8 flat on) */
  public double facing(double u, double v) {
    double gu = Math.max(0, Math.min(1, u)) * (nu - 1), gv = Math.max(0, Math.min(1, v)) * (nv - 1); int i = Math.min(nu - 2, (int) gu), j = Math.min(nv - 2, (int) gv);
    int a = P(i, j), b = P(i + 1, j), c = P(i, j + 1); double ux = x[b] - x[a], uy = y[b] - y[a], uz = z[b] - z[a], vx = x[c] - x[a], vy = y[c] - y[a], vz = z[c] - z[a];
    double fu = gu - i, fv = gv - j, r = 0;
    for (int k = 0; k < 4; k++) { double[] n = vnorm(i + (k & 1), j + (k >> 1)); double w = ((k & 1) == 0 ? 1 - fu : fu) * ((k >> 1) == 0 ? 1 - fv : fv); r += w * Math.abs(n[0] * -0.35 * dirS + n[1] * -0.45 + n[2] * 0.82); }
    return r;
  }
  /** the (smooth) normal of the cloth at a point of the grid, turned to face the viewer */
  double[] vnorm(int i, int j) {
    int i0 = Math.max(0, i - 1), i1 = Math.min(nu - 1, i + 1), j0 = Math.max(0, j - 1), j1 = Math.min(nv - 1, j + 1); int a = P(i0, j), b = P(i1, j), c = P(i, j0), d = P(i, j1);
    double ux = x[b] - x[a], uy = y[b] - y[a], uz = z[b] - z[a], vx = x[d] - x[c], vy = y[d] - y[c], vz = z[d] - z[c];
    double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx, l = Math.sqrt(nx * nx + ny * ny + nz * nz); if (l < 1e-9) return new double[] { 0, 0, 1 }; nx /= l; ny /= l; nz /= l; if (nz < 0) { nx = -nx; ny = -ny; nz = -nz; } return new double[] { nx, ny, nz };
  }
  public boolean aliveAt(double u, double v) { int i = Math.min(nu - 2, (int) (Math.max(0, Math.min(1, u)) * (nu - 1))), j = Math.min(nv - 2, (int) (Math.max(0, Math.min(1, v)) * (nv - 1))); return cellAlive(i, j); }
}
