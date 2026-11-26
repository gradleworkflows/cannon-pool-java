package cp;

import java.util.*;

/** Watertight compartments. The hull is cut into cells; decks and walls (the doorways left open) and nothing else keep cells apart, so the space between decks and walls is a
 *  room of its own. A stair joins the two rooms it connects (water goes down a stair as easily as a sailor). A hole lets water into the room it is in, and the room fills no further than
 *  the sea outside it (cells under the sea surface), so a flooded bilge does not drag the rest of the ship down. A hull with no decks or walls is one room: nothing changes for it. */
public final class Compart {
  public static final double G = 40;                     // cell size in px
  public double ox, oy; public int nx, ny; public int[] id;       // cell -> room (-1: no hull there)
  public int n; public double[] w, capEff; public int[] cells;     // per room: water (mass units), room under the sea (mass units), number of cells
  public double[] ccx, ccy;                                       // per cell centre, local
  double refresh; String sig; public int[][] links = new int[0][];     // per stair: {lower room, upper room}
  /** water finds its level through the stairs: whatever the upper room holds runs down into the lower room first; when the lower room is full (up to the sea outside it) the rest stays up or rises into the upper one */
  public void flow(double dt) {
    double k = Math.min(1, dt * 1.5);
    for (int[] e : links) { int lo = e[0], hi = e[1];
      double down = Math.min(w[hi], Math.max(0, capEff[lo] - w[lo])) * k; w[hi] -= down; w[lo] += down;                    // down first
      double up = Math.min(w[lo] - capEff[lo], Math.max(0, capEff[hi] - w[hi])) * k; if (up > 0) { w[lo] -= up; w[hi] += up; } }   // a full lower room pushes the surplus up
  }

  /** the signature of what splits the rooms: rebuild when it changes */
  static String sigOf(Body b) {
    Design z = b.idz; if (z == null) return "none:" + b.blocks.size();
    double s = 0; for (Design.Deck d : z.decks) s += d.y * 3 + d.x0 + d.x1; for (Design.Wall k : z.walls) s += k.a[0] + 2 * k.a[1] + 3 * k.b[0] + 5 * k.b[1] + k.doors.size(); for (Design.Stair t : z.stairs) s += t.x0 + t.y0 + t.x1 + t.y1;
    return z.decks.size() + "/" + z.walls.size() + "/" + z.stairs.size() + "/" + (long) s;
  }

  public static Compart of(Body b) {
    Compart old = b.comp; String sg = sigOf(b);
    if (old != null && old.sig.equals(sg)) return old;
    Compart c = build(b, old); c.sig = sg; b.comp = c; return c;
  }

  static Compart build(Body b, Compart old) {
    Compart c = new Compart();
    if (old != null) { c.ox = old.ox; c.oy = old.oy; c.nx = old.nx; c.ny = old.ny; }
    else {
      double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9; for (Body.Blk bl : b.blocks) for (double[] p : bl.pts) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); y0 = Math.min(y0, p[1]); y1 = Math.max(y1, p[1]); }
      c.ox = x0 - G; c.oy = y0 - G; c.nx = (int) Math.ceil((x1 - x0) / G) + 3; c.ny = (int) Math.ceil((y1 - y0) / G) + 3;
      while ((long) c.nx * c.ny > 40000) { c.nx = (c.nx + 1) / 2; c.ny = (c.ny + 1) / 2; }       // a huge hull: bigger cells would be needed; keep the grid bounded (cells stay G, the far end is then not covered)
    }
    int N = c.nx * c.ny; c.id = new int[N]; Arrays.fill(c.id, -1); c.ccx = new double[N]; c.ccy = new double[N]; boolean[] in = new boolean[N];
    for (int j = 0; j < c.ny; j++) for (int i = 0; i < c.nx; i++) { int k = j * c.nx + i; c.ccx[k] = c.ox + (i + 0.5) * G; c.ccy[k] = c.oy + (j + 0.5) * G; }
    for (Body.Blk bl : b.blocks) { if (!bl.alive) continue; double bx0 = 1e9, by0 = 1e9, bx1 = -1e9, by1 = -1e9; for (double[] p : bl.pts) { bx0 = Math.min(bx0, p[0]); bx1 = Math.max(bx1, p[0]); by0 = Math.min(by0, p[1]); by1 = Math.max(by1, p[1]); }
      int i0 = Math.max(0, (int) Math.floor((bx0 - c.ox) / G)), i1 = Math.min(c.nx - 1, (int) Math.floor((bx1 - c.ox) / G)), j0 = Math.max(0, (int) Math.floor((by0 - c.oy) / G)), j1 = Math.min(c.ny - 1, (int) Math.floor((by1 - c.oy) / G));
      for (int j = j0; j <= j1; j++) for (int i = i0; i <= i1; i++) { int k = j * c.nx + i; if (!in[k] && Geo.pointInPoly(bl.pts, c.ccx[k], c.ccy[k], 0)) in[k] = true; } }
    // barriers: decks and walls (solid stretches only)
    ArrayList<double[]> bar = new ArrayList<>(); Design z = b.idz;
    if (z != null) {
      for (Design.Deck d : z.decks) bar.add(new double[] { d.x0, d.y, d.x1, d.y });
      for (Design.Wall k : z.walls) { double dx = k.b[0] - k.a[0], dy = k.b[1] - k.a[1]; for (double[] u : k.solid()) bar.add(new double[] { k.a[0] + dx * u[0], k.a[1] + dy * u[0], k.a[0] + dx * u[1], k.a[1] + dy * u[1] }); }
    }
    // union-find over the cells that touch and are not parted by a barrier
    int[] par = new int[N]; for (int k = 0; k < N; k++) par[k] = k;
    for (int j = 0; j < c.ny; j++) for (int i = 0; i < c.nx; i++) {
      int k = j * c.nx + i; if (!in[k]) continue;
      if (i + 1 < c.nx && in[k + 1] && !parted(bar, c.ccx[k], c.ccy[k], c.ccx[k + 1], c.ccy[k + 1])) union(par, k, k + 1);
      if (j + 1 < c.ny && in[k + c.nx] && !parted(bar, c.ccx[k], c.ccy[k], c.ccx[k + c.nx], c.ccy[k + c.nx])) union(par, k, k + c.nx);
    }
    ArrayList<int[]> st = new ArrayList<>();      // a stair does not merge its two rooms: water runs down it into the lower room first (see flow)
    if (z != null) for (Design.Stair t : z.stairs) { int a = c.cellAt(t.x0, t.y0 - 6), d = c.cellAt(t.x1, t.y1 - 6); if (a >= 0 && d >= 0 && in[a] && in[d]) st.add(t.y0 > t.y1 ? new int[] { a, d } : new int[] { d, a }); }
    HashMap<Integer, Integer> rooms = new HashMap<>(); int nr = 0;
    for (int k = 0; k < N; k++) if (in[k]) { int r = find(par, k); Integer q = rooms.get(r); if (q == null) { q = nr++; rooms.put(r, q); } c.id[k] = q; }
    ArrayList<int[]> lk = new ArrayList<>(); for (int[] e : st) { int lo = c.id[e[0]], hi = c.id[e[1]]; if (lo != hi) lk.add(new int[] { lo, hi }); } c.links = lk.toArray(new int[0][]);
    c.n = nr; c.w = new double[nr]; c.capEff = new double[nr]; c.cells = new int[nr]; for (int k = 0; k < N; k++) if (c.id[k] >= 0) c.cells[c.id[k]]++;
    if (old != null && old.id != null && old.id.length == N) {            // the water stays where it was: each old room hands its water to the new rooms by the cells they share
      int[][] share = new int[old.n][c.n]; for (int k = 0; k < N; k++) if (old.id[k] >= 0 && c.id[k] >= 0) share[old.id[k]][c.id[k]]++;
      for (int r = 0; r < old.n; r++) { int tot = 0; for (int q = 0; q < c.n; q++) tot += share[r][q]; if (tot == 0) continue; for (int q = 0; q < c.n; q++) c.w[q] += old.w[r] * share[r][q] / tot; }
    } else if (old != null) { double s = 0; for (double v : old.w) s += v; if (c.n > 0) for (int q = 0; q < c.n; q++) c.w[q] = s / c.n; }
    c.refresh = 0; return c;
  }
  static boolean parted(ArrayList<double[]> bar, double ax, double ay, double bx, double by) {
    for (double[] s : bar) if (cross(ax, ay, bx, by, s[0], s[1], s[2], s[3])) return true; return false;
  }
  static boolean cross(double ax, double ay, double bx, double by, double cx, double cy, double dx, double dy) {
    double d1 = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax), d2 = (bx - ax) * (dy - ay) - (by - ay) * (dx - ax), d3 = (dx - cx) * (ay - cy) - (dy - cy) * (ax - cx), d4 = (dx - cx) * (by - cy) - (dy - cy) * (bx - cx);
    return d1 * d2 < 0 && d3 * d4 < 0;
  }
  static int find(int[] p, int x) { while (p[x] != x) { p[x] = p[p[x]]; x = p[x]; } return x; }
  static void union(int[] p, int a, int b) { a = find(p, a); b = find(p, b); if (a != b) p[a] = b; }

  public int cellAt(double x, double y) { int i = (int) Math.floor((x - ox) / G), j = (int) Math.floor((y - oy) / G); return i < 0 || j < 0 || i >= nx || j >= ny ? -1 : j * nx + i; }
  /** the room of a point (the nearest cell with hull in it within two cells), or -1 */
  public int roomAt(double x, double y) {
    int k = cellAt(x, y); if (k >= 0 && id[k] >= 0) return id[k];
    int i0 = (int) Math.floor((x - ox) / G), j0 = (int) Math.floor((y - oy) / G); int best = -1; double bd = 1e18;
    for (int j = j0 - 2; j <= j0 + 2; j++) for (int i = i0 - 2; i <= i0 + 2; i++) { if (i < 0 || j < 0 || i >= nx || j >= ny) continue; int q = j * nx + i; if (id[q] < 0) continue; double d = (ccx[q] - x) * (ccx[q] - x) + (ccy[q] - y) * (ccy[q] - y); if (d < bd) { bd = d; best = id[q]; } }
    return best;
  }
  /** each room's capacity under the sea (mass units): the cells whose centre is under the water outside */
  public void sea(Body b) {
    Arrays.fill(capEff, 0); World S = World.S; int N = id.length;
    for (int k = 0; k < N; k++) { if (id[k] < 0) continue; double[] p = b.worldOf(ccx[k], ccy[k]); if (p[1] > S.surfaceY(p[0])) capEff[id[k]] += G * G * Data.A2M * Data.RHO; }
  }
  public double total() { double s = 0; for (double v : w) s += v; return s; }
}
