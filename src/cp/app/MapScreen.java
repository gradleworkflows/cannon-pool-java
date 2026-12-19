package cp.app;

import cp.draw.Art;
import com.badlogic.gdx.utils.*;
import java.util.*;

/** The chart (Mapwright "Gale Tor"): the cartographer's basic chart shows the safe waters (danger 1-2) and their coasts; every other place stays blank until the ship has been there (Campaign.seen). Ports are chosen on it; the way there is found through safe water only (a grid of the sea, breadth-first). No OpenGL in here. */
public final class MapScreen {
  public static final class Port { public String name, id, sea; public double x, y; public int gx, gy; }
  public static final class Sea { public String name; public int danger; public double x, y; }
  public static final class Land { public String name; public double x, y; }
  static final double[] FOGT = { 40, 44, 56 }, INK = { 40, 26, 12 }, CREAM = Ui.CREAM, GOLD = { 255, 232, 156 }, GREEN = { 47, 122, 76 }, GREY = { 90, 90, 90 }, OAK = { 43, 95, 143 }, RED = { 150, 40, 30 }, FOG = { 22, 26, 34 };
  static final double MINZ = 1.4, FIT = 0.40, CX0 = 640, CY0 = 360, GS = 0.4, GM = 21;     // screen pixels per chart unit at zoom 1 (the whole chart on the desk) and the point of the screen the view is centred on
  public double zoom = 1, vcx = 1200, vcy = 800, wheel; public boolean viewInit, follow = false; boolean pdown, dragging; double px0, py0, lmx, lmy;
  public double scale() { return FIT * zoom; }
  double wx(double X) { return vcx + (X - CX0) / scale(); } double wy(double Y) { return vcy + (Y - CY0) / scale(); }
  /** the view never leaves the chart and its gold frame: you are always looking at the map itself, however far you zoom or drag */
  void clampView() { zoom = Math.max(MINZ, Math.min(6, zoom)); double sc = scale(), m = (GM + 150) / sc; double lo = CX0 / sc - m, hi = cw + m - (1280 - CX0) / sc; vcx = lo > hi ? (lo + hi) / 2 : Math.max(lo, Math.min(hi, vcx)); lo = CY0 / sc - m; hi = ch + m - (720 - CY0) / sc; vcy = lo > hi ? (lo + hi) / 2 : Math.max(lo, Math.min(hi, vcy)); }
  public void zoomAt(double X, double Y, double f) { double bx = wx(X), by = wy(Y); zoom = Math.max(MINZ, Math.min(6, zoom * f)); vcx = bx - (X - CX0) / scale(); vcy = by - (Y - CY0) / scale(); clampView(); }
  double[] shipAt() { if (camp == null) return new double[] { cw / 2, ch / 2 }; if (camp.atSea()) return new double[] { camp.x, camp.y }; Port d = at(camp.where); return d != null ? new double[] { d.x, d.y } : new double[] { camp.x, camp.y }; }
  public final List<Port> ports = new ArrayList<>(); public final List<Sea> seas = new ArrayList<>(); public final List<Land> lands = new ArrayList<>(); public int[][] grid; public int cell = 20, GW, GH; public double cw = 2400, ch = 1600;
  boolean[][] base;                                  // what the basic chart shows: the safe waters and the coast beside them
  public Campaign camp; public Set<String> built = new HashSet<>();     // the ports that have a harbour made (their ids)
  public Port sel; public Route route; public double routeLen; public String note = "", banner = "";
  /** a way over the chart: a smooth line of points (chart units) with the distance along it */
  public static final class Route { public final List<double[]> pts = new ArrayList<>(); public double[] cum; public double len; public boolean danger; }
  public double[] goal;                                  // a spot of open water chosen by a click (no port there)
  public boolean sailing; public double prog, speedMul = 1, dt, steerX, steerY, acc, discAcc; Port dest; int[][] dl;     // under way: the distance along the route; the steering keys; the frame time
  public static final double SPEED = 120;               // chart units per second of real time at speed 1
  public MapScreen() {
    try { JsonValue j = new JsonReader().parse(Art.text("map_data.json")); cw = j.get("size").getDouble(0); ch = j.get("size").getDouble(1); cell = j.getInt("cell", 20);
      for (JsonValue p = j.get("ports").child; p != null; p = p.next) { Port q = new Port(); q.name = p.getString("name"); q.id = p.getString("id", ""); q.sea = p.getString("sea", ""); q.x = p.getDouble("dx"); q.y = p.getDouble("dy"); ports.add(q); }
      for (JsonValue p = j.get("seas").child; p != null; p = p.next) { Sea r = new Sea(); r.name = p.getString("name"); r.danger = p.getInt("danger"); r.x = p.getDouble("x"); r.y = p.getDouble("y"); seas.add(r); }
      for (JsonValue p = j.get("lands").child; p != null; p = p.next) { Land r = new Land(); r.name = p.getString("name"); r.x = p.getDouble("x"); r.y = p.getDouble("y"); lands.add(r); }
      GH = j.get("grid").size; GW = j.get("grid").getString(0).length(); grid = new int[GH][GW]; int y = 0; for (JsonValue r = j.get("grid").child; r != null; r = r.next, y++) { String s = r.asString(); for (int x = 0; x < GW; x++) grid[y][x] = s.charAt(x) - '0'; }
    } catch (RuntimeException e) { note = "the chart data is missing"; GW = GH = 1; grid = new int[1][1]; }
    base = new boolean[GH][GW]; for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) if (safe(x, y)) for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) { int u = x + dx, v = y + dy; if (u >= 0 && v >= 0 && u < GW && v < GH && (grid[v][u] == 0 || dx * dx + dy * dy <= 2)) base[v][u] = true; }
    buildClear();
    for (Port p : ports) { int[] g = nearSafe((int) (p.x / cell), (int) (p.y / cell)); p.gx = g[0]; p.gy = g[1]; }
  }
  public boolean safe(int x, int y) { return x >= 0 && y >= 0 && x < GW && y < GH && grid[y][x] >= 1 && grid[y][x] <= 2; }
  /** is this chart point known to the player: on the basic chart, or near somewhere he has been */
  public boolean known(double px, double py) {
    int gx = (int) (px / cell), gy = (int) (py / cell); if (gx < 0 || gy < 0 || gx >= GW || gy >= GH) return false;
    if (camp != null && camp.hasMap && base[gy][gx]) return true;
    if (camp != null) for (double[] s : camp.seen) if (Math.hypot(px - s[0], py - s[1]) <= s[2]) return true; return false;
  }
  /** the nearest sea cell of safe water to a cell */
  int[] nearSafe(int gx, int gy) {
    int[] best = { gx, gy }; double bd = 1e18;
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) if (safe(x, y)) { double d = (x - gx) * (x - gx) + (y - gy) * (y - gy); if (d < bd) { bd = d; best = new int[] { x, y }; } }
    return best;
  }
  /** the danger (1..5) of the water at a chart point (the nearest sea if it is land) and whether land is close */
  /** the very high peaks, where air forced up the slope really does rain out: x, y, radius of influence, height 0..1 (the wind is westerly, so the west side is windward and the east lies in the rain shadow) */
  static final double[][] PEAKS = { { 1650, 1298, 150, 1.0 }, { 922, 159, 220, 0.8 } };
  /** >0 on a peak's windward side (how strongly), <0 in its rain shadow, 0 far from any */
  public double peakAt(double x, double y) {
    double best = 0;
    for (double[] p : PEAKS) { double dx = x - p[0], dy = y - p[1], d = Math.sqrt(dx * dx + dy * dy); if (d > p[2] * 1.8) continue; double f = (1 - d / (p[2] * 1.8)) * p[3]; double v = dx <= 0 ? f : -0.7 * f; if (Math.abs(v) > Math.abs(best)) best = v; }
    return best;
  }
  public int dangerAt(double x, double y) { int[] c = nearOk(x, y, false); return c == null ? 1 : Math.max(1, Math.min(5, grid[c[1]][c[0]])); }
  /** the chart as the weather simulation sees it */
  public cp.Climate.Geo geo() { final MapScreen m = this; return new cp.Climate.Geo() { public double w() { return m.cw; } public double h() { return m.ch; } public boolean sea(double x, double y) { return m.sea((int) (x / m.cell), (int) (y / m.cell)); } public double peak(double x, double y) { return m.peakAt(x, y); } }; }
  /** the world's weather: made once, kept for the whole game (see cp.Climate); its named seas carry their anchors */
  public cp.Climate climate(long seed, double day) { if (cp.Climate.WORLD != null) return cp.Climate.WORLD; cp.Climate c = new cp.Climate(geo(), seed); for (Sea r : seas) c.anchor(r.name, r.x, r.y); c.spin(40); c.t = c.t; cp.Climate.WORLD = c; return c; }
  public boolean coastAt(double x, double y) { int gx = (int) Math.max(0, Math.min(GW - 1, x / cell)), gy = (int) Math.max(0, Math.min(GH - 1, y / cell)); return dl[gy][gx] <= 3; }
  public boolean sea(int x, int y) { return x >= 0 && y >= 0 && x < GW && y < GH && grid[y][x] >= 1; }
  boolean ok(int x, int y, boolean safeOnly) { return safeOnly ? safe(x, y) : sea(x, y); }
  /** how far each cell is from the coast, in cells (capped), so a route can keep off the rocks */
  void buildClear() {
    dl = new int[GH][GW]; ArrayDeque<int[]> q = new ArrayDeque<>();
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) { if (grid[y][x] == 0) { q.add(new int[] { x, y }); dl[y][x] = 0; } else dl[y][x] = 99; }
    while (!q.isEmpty()) { int[] c = q.poll(); if (dl[c[1]][c[0]] >= 4) continue; for (int k = 0; k < 4; k++) { int x = c[0] + (k == 0 ? 1 : k == 1 ? -1 : 0), y = c[1] + (k == 2 ? 1 : k == 3 ? -1 : 0); if (x < 0 || y < 0 || x >= GW || y >= GH || dl[y][x] <= dl[c[1]][c[0]] + 1) continue; dl[y][x] = dl[c[1]][c[0]] + 1; q.add(new int[] { x, y }); } }
  }
  double stepCost(int x, int y) { double c = 1; int d = grid[y][x]; if (d >= 3) c += (d - 2) * 0.9; int l = dl[y][x]; if (l <= 1) c += 1.4; else if (l == 2) c += 0.5; return c; }
  /** the nearest cell that may be sailed to a point */
  int[] nearOk(double px, double py, boolean safeOnly) {
    int gx = (int) Math.max(0, Math.min(GW - 1, px / cell)), gy = (int) Math.max(0, Math.min(GH - 1, py / cell)); if (ok(gx, gy, safeOnly)) return new int[] { gx, gy };
    int[] best = null; double bd = 1e18; for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) if (ok(x, y, safeOnly)) { double d = (x - px / cell) * (x - px / cell) + (y - py / cell) * (y - py / cell); if (d < bd) { bd = d; best = new int[] { x, y }; } } return best;
  }
  /** A* over the sea cells (8 directions, no cutting corners); the cost keeps a berth from the coast and avoids rough water */
  List<int[]> astar(int ax, int ay, int bx, int by, boolean safeOnly) {
    int N = GH * GW; double[] g = new double[N]; Arrays.fill(g, 1e18); int[] prev = new int[N]; Arrays.fill(prev, -1); boolean[] done = new boolean[N];
    PriorityQueue<double[]> q = new PriorityQueue<>((u, v) -> Double.compare(u[0], v[0])); g[ay * GW + ax] = 0; q.add(new double[] { 0, ay * GW + ax });
    while (!q.isEmpty()) { double[] t = q.poll(); int i = (int) t[1]; if (done[i]) continue; done[i] = true; int cx = i % GW, cy = i / GW; if (cx == bx && cy == by) break;
      for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) { if (dx == 0 && dy == 0) continue; int x = cx + dx, y = cy + dy; if (!ok(x, y, safeOnly)) continue; if (dx != 0 && dy != 0 && (!ok(cx, y, safeOnly) || !ok(x, cy, safeOnly))) continue;
        int j = y * GW + x; if (done[j]) continue; double ng = g[i] + (dx != 0 && dy != 0 ? 1.4142 : 1) * stepCost(x, y); if (ng < g[j]) { g[j] = ng; prev[j] = i; double h = Math.max(Math.abs(bx - x), Math.abs(by - y)) + 0.4142 * Math.min(Math.abs(bx - x), Math.abs(by - y)); q.add(new double[] { ng + h, j }); } } }
    if (prev[by * GW + bx] < 0 && !(ax == bx && ay == by)) return null; ArrayList<int[]> out = new ArrayList<>(); for (int i = by * GW + bx; i >= 0; i = prev[i]) out.add(0, new int[] { i % GW, i / GW }); return out;
  }
  /** is the straight line between two chart points all open water (a little wide of the keel); the ends may sit on the shore */
  boolean clearLine(double ax, double ay, double bx, double by, boolean safeOnly) {
    double L = Math.hypot(bx - ax, by - ay); if (L < 1e-6) return true; double ux = (bx - ax) / L, uy = (by - ay) / L, nx = -uy, ny = ux, w = cell * 0.3, stp = cell * 0.2;
    for (double d = 0; d <= L; d += stp) { if (d < cell * 0.9 || L - d < cell * 0.9) continue; double x = ax + ux * d, y = ay + uy * d;
      for (int k = -1; k <= 1; k++) { int gx = (int) Math.floor((x + nx * w * k) / cell), gy = (int) Math.floor((y + ny * w * k) / cell); if (!ok(gx, gy, safeOnly)) return false; } }
    return true;
  }
  static List<double[]> pull(List<double[]> p, java.util.function.BiPredicate<double[], double[]> clear) {
    ArrayList<double[]> o = new ArrayList<>(); int i = 0; o.add(p.get(0));
    while (i < p.size() - 1) { int j = p.size() - 1; while (j > i + 1 && !clear.test(p.get(i), p.get(j))) j--; o.add(p.get(j)); i = j; } return o;
  }
  /** a smooth way from one chart point to another through open water (safe water only, or any sea), or null */
  public Route plan(double sx, double sy, double ex, double ey, boolean safeOnly) {
    int[] a = nearOk(sx, sy, safeOnly), b = nearOk(ex, ey, safeOnly); if (a == null || b == null) return null; List<int[]> cells = astar(a[0], a[1], b[0], b[1], safeOnly); if (cells == null) return null;
    ArrayList<double[]> raw = new ArrayList<>(); raw.add(new double[] { sx, sy }); for (int[] c : cells) raw.add(new double[] { (c[0] + 0.5) * cell, (c[1] + 0.5) * cell }); raw.add(new double[] { ex, ey });
    java.util.function.BiPredicate<double[], double[]> cl = (u, v) -> clearLine(u[0], u[1], v[0], v[1], safeOnly);
    List<double[]> line = pull(raw, cl);
    for (int it = 0; it < 3 && line.size() > 2; it++) {                       // round the corners (Chaikin); a rounding that touches land is dropped
      ArrayList<double[]> r = new ArrayList<>(); r.add(line.get(0)); for (int i = 0; i + 1 < line.size(); i++) { double[] p = line.get(i), q = line.get(i + 1); if (i > 0) r.add(new double[] { p[0] * 0.75 + q[0] * 0.25, p[1] * 0.75 + q[1] * 0.25 }); if (i + 2 < line.size()) r.add(new double[] { p[0] * 0.25 + q[0] * 0.75, p[1] * 0.25 + q[1] * 0.75 }); } r.add(line.get(line.size() - 1));
      boolean good = true; for (int i = 0; i + 1 < r.size() && good; i++) good = clearLine(r.get(i)[0], r.get(i)[1], r.get(i + 1)[0], r.get(i + 1)[1], safeOnly); if (!good) break; line = r; }
    Route R = new Route(); double step = 5; R.pts.add(line.get(0)); double carry = 0;
    for (int i = 0; i + 1 < line.size(); i++) { double[] p = line.get(i), q = line.get(i + 1); double L = Math.hypot(q[0] - p[0], q[1] - p[1]); double d = step - carry; while (d <= L) { R.pts.add(new double[] { p[0] + (q[0] - p[0]) * d / L, p[1] + (q[1] - p[1]) * d / L }); d += step; } carry = L - (d - step); }
    R.pts.add(line.get(line.size() - 1)); R.cum = new double[R.pts.size()]; for (int i = 1; i < R.cum.length; i++) R.cum[i] = R.cum[i - 1] + Math.hypot(R.pts.get(i)[0] - R.pts.get(i - 1)[0], R.pts.get(i)[1] - R.pts.get(i - 1)[1]); R.len = R.cum[R.cum.length - 1];
    for (double[] p : R.pts) { int gx = (int) (p[0] / cell), gy = (int) (p[1] / cell); if (sea(gx, gy) && grid[gy][gx] > 2) R.danger = true; } return R;
  }
  public static double[] at(Route R, double s) {
    if (s <= 0) return R.pts.get(0); if (s >= R.len) return R.pts.get(R.pts.size() - 1); int lo = 0, hi = R.cum.length - 1; while (hi - lo > 1) { int m = (lo + hi) >> 1; if (R.cum[m] <= s) lo = m; else hi = m; }
    double t = (s - R.cum[lo]) / Math.max(1e-9, R.cum[hi] - R.cum[lo]); double[] p = R.pts.get(lo), q = R.pts.get(hi); return new double[] { p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t, q[0] - p[0], q[1] - p[1] };
  }
  public static final double UNITS_PER_DAY = 110;
  public static double days(double len) { return len / UNITS_PER_DAY; }
  public Port at(String name) { for (Port p : ports) if (p.name.equals(name)) return p; return null; }
  /** a port is on the chart when its harbour lies in known waters */
  public boolean shown(Port p) { return known(p.x, p.y); }
  double fromX() { return camp == null ? 0 : (camp.atSea() ? camp.x : (at(camp.where) != null ? at(camp.where).x : camp.x)); }
  double fromY() { return camp == null ? 0 : (camp.atSea() ? camp.y : (at(camp.where) != null ? at(camp.where).y : camp.y)); }
  void setRoute(double ex, double ey) {
    route = null; routeLen = 0; if (camp == null) return; Route r = plan(fromX(), fromY(), ex, ey, true); if (r == null) r = plan(fromX(), fromY(), ex, ey, false); route = r; if (r != null) { routeLen = r.len; if (sailing) prog = 0; } else sailing = false;
  }
  /** pick a destination port: finds the way from where the ship is (safe water if there is a way, else rough water, marked) */
  public void select(Port p) { sel = p; goal = null; route = null; routeLen = 0; dest = p; if (p == null) { if (sailing) sailing = false; return; } setRoute(p.x, p.y); }
  /** pick open water to sail to */
  public void goTo(double x, double y) {
    int gx = (int) (x / cell), gy = (int) (y / cell); if (!sea(gx, gy)) return; sel = null; dest = null; goal = new double[] { x, y }; setRoute(x, y);
  }
  void travel(double ds) {
    if (camp == null || ds <= 0) return; double dd = days(ds) / camp.speedK(); camp.days += dd; camp.hour = (camp.hour + dd * 24) % 24; cp.Roster.R.tick(dd);       // the time it takes follows the ship's real speed, and the crew eats, the forge works, the seasons turn camp.fresh = false; discAcc += ds; if (discAcc >= 25) { discAcc = 0; camp.discover(camp.x, camp.y, 60); }
  }
  /** the ship sails: along the route, or where the steering keys point it; returns "arrive:<port>" when a harbour is reached */
  String advance() {
    if (camp == null) return null; boolean steer = steerX != 0 || steerY != 0; double sp = SPEED * speedMul * dt * camp.speedK();       // the chart is the sea sped up: a slower ship covers less of it per second, and the days pass at the same rate for everyone
    if (steer) {
      sailing = false; route = null; goal = null; sel = null; dest = null; camp.where = "sea"; double l = Math.hypot(steerX, steerY), dx = steerX / l * sp, dy = steerY / l * sp; double nx = camp.x + dx, ny = camp.y + dy;
      boolean fx = sea((int) (nx / cell), (int) (camp.y / cell)), fy = sea((int) (camp.x / cell), (int) (ny / cell)), fb = sea((int) (nx / cell), (int) (ny / cell));
      double ox = camp.x, oy = camp.y; if (fb && (fx || fy)) { camp.x = nx; camp.y = ny; } else if (fx) camp.x = nx; else if (fy) camp.y = ny; camp.x = Math.max(2, Math.min(cw - 2, camp.x)); camp.y = Math.max(2, Math.min(ch - 2, camp.y));
      travel(Math.hypot(camp.x - ox, camp.y - oy)); if (Math.abs(dx) > 0.01) faceLeft = dx < 0; return docking();
    }
    if (!sailing || route == null) return null;
    double ox = camp.x; prog = Math.min(route.len, prog + sp); double[] p = at(route, prog); double ds = Math.hypot(p[0] - camp.x, p[1] - camp.y); camp.x = p[0]; camp.y = p[1]; camp.where = "sea"; travel(ds); if (p.length > 2 && Math.abs(p[2]) > 0.05) faceLeft = p[2] < 0;
    if (prog >= route.len - 1e-6) { sailing = false; Port d = dest; route = null; goal = null; if (d != null) { sel = d; camp.x = d.x; camp.y = d.y; if (built.contains(d.id)) { camp.discover(d.x, d.y, 110); return "arrive:" + d.name; } banner = d.name + " has no harbour yet - you drop anchor off the coast"; } }
    return docking();
  }
  /** a harbour close by is entered when the ship sails into it */
  String docking() {
    if (camp == null || (steerX == 0 && steerY == 0)) return null; for (Port p : ports) if (shown(p) && Math.hypot(p.x - camp.x, p.y - camp.y) < 16) { if (built.contains(p.id)) { camp.x = p.x; camp.y = p.y; camp.discover(p.x, p.y, 110); return "arrive:" + p.name; } if (steerX != 0 || steerY != 0) banner = p.name + " has no harbour yet"; }
    return null;
  }
  public double sx(double x) { return CX0 + (x - vcx) * scale(); } public double sy(double y) { return CY0 + (y - vcy) * scale(); }
  public Port portAt(double mx, double my) { Port b = null; double bd = 14 * 14; for (Port p : ports) { if (!shown(p)) continue; double d = (sx(p.x) - mx) * (sx(p.x) - mx) + (sy(p.y) - my) * (sy(p.y) - my); if (d < bd) { bd = d; b = p; } } return b; }
  boolean btn(Ui ui, double x, double y, double w, double h, String s, double[] role, boolean on, double mx, double my, boolean down) {
    boolean hot = on && Ui.in(mx, my, x, y, w, h); ui.plate(x, y, w, h, on ? role : GREY, false, hot, hot && down); double fs = ui.fit(s, 17, w, h); ui.text(x + w / 2, y + (h - fs) / 2 - 1, fs, s, on ? CREAM : new double[] { 170, 170, 170 }, true); return hot;
  }
  /** the fog: a soft field (the known cells blurred wide, then drawn in small steps) so the edge fades like mist instead of blocks */
  static final int SUB = 3; int[][] fogA; int fogKey = -1;
  void buildFog() {
    int key = (camp != null && camp.hasMap ? 1 : 0) + 2 * (camp == null ? 0 : camp.seen.size()); if (key == fogKey && fogA != null) return; fogKey = key;
    double[][] v = new double[GH][GW]; for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) v[y][x] = known((x + 0.5) * cell, (y + 0.5) * cell) ? 1 : 0;
    for (int pass = 0; pass < 3; pass++) { double[][] t = new double[GH][GW]; int r = 2;
      for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) { double sum = 0; int n = 0; for (int dx = -r; dx <= r; dx++) { int u = Math.max(0, Math.min(GW - 1, x + dx)); sum += v[y][u]; n++; } t[y][x] = sum / n; }
      for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) { double sum = 0; int n = 0; for (int dy = -r; dy <= r; dy++) { int w = Math.max(0, Math.min(GH - 1, y + dy)); sum += t[w][x]; n++; } v[y][x] = sum / n; } }
    int SW = GW * SUB, SH = GH * SUB; fogA = new int[SH][SW];
    for (int j = 0; j < SH; j++) for (int i = 0; i < SW; i++) { double fx = (i + 0.5) / SUB - 0.5, fy = (j + 0.5) / SUB - 0.5; int x0 = (int) Math.floor(fx), y0 = (int) Math.floor(fy); double tx = fx - x0, ty = fy - y0;
      double a = 0, b = 0; double[] c = new double[4]; for (int k = 0; k < 4; k++) { int u = Math.max(0, Math.min(GW - 1, x0 + (k & 1))), w = Math.max(0, Math.min(GH - 1, y0 + (k >> 1))); c[k] = v[w][u]; }
      double q = (c[0] * (1 - tx) + c[1] * tx) * (1 - ty) + (c[2] * (1 - tx) + c[3] * tx) * ty; double t = Math.max(0, Math.min(1, (q - 0.2) / 0.55)); t = t * t * (3 - 2 * t); fogA[j][i] = (int) Math.round(255 * (1 - t)); }
  }
  void fog(Ui ui) {
    buildFog(); int SW = GW * SUB, SH = GH * SUB; double X0 = sx(0), Y0 = sy(0), cwp = cw * scale() / SW, chp = ch * scale() / SH;
    int iLo = Math.max(-1, (int) Math.floor(-X0 / cwp) - 1), iHi = Math.min(SW, (int) Math.ceil((1280 - X0) / cwp) + 1), jLo = Math.max(-1, (int) Math.floor(-Y0 / chp) - 1), jHi = Math.min(SH - 1, (int) Math.ceil((720 - Y0) / chp) + 1);
    double t = System.nanoTime() / 1e9, fk = 720 * scale() / 512; double[] fm = { fk, 0, 0, fk, sx(t * 9), sy(t * 4) };   // the cloud is laid on the chart (it moves and grows with it) and creeps slowly
    for (int j = jLo; j <= jHi; j++) { int run = -1;
      for (int i = iLo; i <= iHi; i++) { boolean in = i < SW;
        int j0 = Math.max(0, j), j1 = Math.min(SH - 1, j + 1), i0 = Math.max(0, i), i1 = Math.min(SW - 1, i + 1);
        double a00 = in ? fogA[j0][i0] : 255, a10 = in ? fogA[j0][i1] : 255, a01 = in ? fogA[j1][i0] : 255, a11 = in ? fogA[j1][i1] : 255;
        boolean full = in && a00 > 253 && a10 > 253 && a01 > 253 && a11 > 253; double qx = X0 + (i + 0.5) * cwp, qy = Y0 + (j + 0.5) * chp;
        if (i < 0) { qx = X0; }
        if (full && run < 0) run = i; if (run >= 0 && (!full || i == iHi)) { double x0 = run < 0 ? X0 : Math.max(X0, X0 + (run + 0.5) * cwp); double yy = Math.max(Y0, qy); if (qx - x0 + 0.5 > 0) ui.rects.tex(Ui.quad(x0, yy, qx - x0 + 0.5, chp + 0.5), "gui:tile_fog", 255, 255, 255, 255, fm); run = -1; }
        if (in && !full) { double w = cwp + 0.4, h = chp + 0.4, x = Math.max(X0, qx), y = Math.max(Y0, qy); ui.rects.texFade(Ui.quad(x, y, qx + w - x, qy + h - y), "gui:tile_fog", 255, 255, 255, new double[] { a00, a10, a11, a01 }, fm); } } }
  }
  static boolean big(String n) { return n.equals("Varnheim") || n.equals("Ostra") || n.equals("Qadar Coast"); }
  double turn = 1; long turnNs; public boolean icon, faceLeft;                       // the ship's own render (ShipIcon) is available; which way it points
  /** the ship on the chart: its own picture, standing on the water at the spot, else a dot */
  void marker(Ui ui, double X, double Y) {
    if (off(X, Y)) return;
    cp.draw.Art.Tex T = icon ? cp.draw.Art.tex(ShipIcon.KEY) : null;
    if (T == null) { ui.circle(X, Y, 7, new double[] { 0, 0, 0 }, 255); ui.ring(X, Y, 11, 2, GOLD, 255); return; }
    long now = System.nanoTime(); double dt = turnNs == 0 ? 0 : Math.min(0.1, (now - turnNs) / 1e9); turnNs = now; double goal = faceLeft ? -1 : 1; turn += Math.max(-3 * dt, Math.min(3 * dt, goal - turn));
    double w = 84, h = w * T.h / T.w, sq = Math.max(0.12, Math.abs(turn)); ui.ellipseShadow(X, Y, w * 0.5 * sq); ui.imageFlip(ShipIcon.KEY, X - w * sq / 2, Y - h + 4, w * sq, h, turn < 0);
  }
  /** a label with a light edge round it, so it reads over the ship, the coast and the sea alike (all text is drawn after the pictures, so it lies above the ship) */
  static final double[] HALO = { 238, 224, 184 };
  boolean off(double X, double Y) { return X < -40 || X > 1320 || Y < -30 || Y > 750; }
  void label(Ui ui, double x, double y, double size, String s, double[] col) {
    if (off(x, y)) return;
    for (int k = 0; k < 8; k++) { Ui.Text h = new Ui.Text(); double a = k * Math.PI / 4; h.x = x + Math.cos(a) * 1.4; h.y = y + Math.sin(a) * 1.4; h.size = size; h.s = s; h.col = HALO; h.center = true; ui.texts.add(h); }
    ui.text(x, y, size, s, col, true);
  }
  /** a dashed line along a stretch of the route (distances along it), with a dark edge under the gold */
  void dashed(Ui ui, Route R, double from, double to, double w, double[] col, double a, double dash, double gap, double phase) {
    double s = from - phase; boolean first = true;
    while (s < to) { double s0 = Math.max(from, s), s1 = Math.min(to, s + dash); if (s1 > s0) { double[] p = at(R, s0), q = at(R, s1); ui.line(sx(p[0]), sy(p[1]), sx(q[0]), sy(q[1]), w + 2.2, INK, a * 0.7); } s += dash + gap; }
    s = from - phase; while (s < to) { double s0 = Math.max(from, s), s1 = Math.min(to, s + dash); if (s1 > s0) { double[] p = at(R, s0), q = at(R, s1); ui.line(sx(p[0]), sy(p[1]), sx(q[0]), sy(q[1]), w, col, a); } s += dash + gap; }
  }
  static final double[] ROUTE = { 238, 188, 64 }, DANGER = { 214, 84, 54 };
  static final double[] INK_SAFE = { 62, 34, 16 }, INK_RISK = { 148, 34, 22 };
  static double hash(int i) { double v = Math.sin(i * 12.9898 + 78.233) * 43758.5453; return v - Math.floor(v); }
  /** the way drawn as a captain would ink it: a trail of uneven ink dots that wander a little off the true line, a cross for every day at sea and a red X where it ends
   *  (what is behind the ship is a faint thin trail); no marching dashes, nothing a vector tool would draw */
  void dot(Ui ui, double X, double Y, double r, double[] c, double a) { if (X < -12 || X > 1292 || Y < -12 || Y > 732) return; ui.circle(X, Y, r, c, a); }
  void inkRoute(Ui ui, Route R, double done, boolean risk) {
    double[] ink = risk ? INK_RISK : INK_SAFE; double sc = scale(), zk = Math.min(1.7, 0.75 + 0.25 * zoom);
    int k = 0; for (double s = 0; s < done; s += 9 / sc, k++) { double[] q = wob(R, s, k, 0.7); dot(ui, sx(q[0]), sy(q[1]), (1.0 + 0.5 * hash(k * 3 + 1)) * zk, ink, 85); }
    k = 0; for (double s = 0; s < R.len - 9 / sc; s += (9 + 6 * hash(k * 7 + 2)) / sc, k++) { if (s < done) continue; double[] q = wob(R, s, k, 1.0); double X = sx(q[0]), Y = sy(q[1]); if (X < -12 || X > 1292 || Y < -12 || Y > 732) continue; double r = (1.5 + 1.0 * hash(k * 5 + 3) + (k % 5 == 0 ? 0.9 : 0)) * zk; ui.circle(X, Y, r, ink, 225 + 25 * hash(k));
      if (hash(k * 11 + 4) > 0.82) ui.circle(X + (hash(k * 13) - 0.5) * 7 * zk, Y + (hash(k * 17) - 0.5) * 7 * zk, 0.7 * zk, ink, 150); }
    for (double d = UNITS_PER_DAY; d < R.len - 20; d += UNITS_PER_DAY) { if (d < done) continue; double[] q = wob(R, d, (int) (d / 3), 0.5), a = at(R, d - 1), b = at(R, d + 1); double X = sx(q[0]), Y = sy(q[1]); if (X < -12 || X > 1292 || Y < -12 || Y > 732) continue; double ang = Math.atan2(sy(b[1]) - sy(a[1]), sx(b[0]) - sx(a[0])) + 0.78 + (hash((int) d) - 0.5) * 0.2, c = Math.cos(ang), n = Math.sin(ang), z = 4.5 * zk;
      ui.line(X - c * z, Y - n * z, X + c * z, Y + n * z, 1.9 * zk, ink, 235); ui.line(X + n * z, Y - c * z, X - n * z, Y + c * z, 1.9 * zk, ink, 235); }
    double[] e = R.pts.get(R.pts.size() - 1); double X = sx(e[0]), Y = sy(e[1]); double[] red = { 170, 28, 20 }; double z = 6.2 * zk;
    ui.line(X - z, Y - z, X + z, Y + z * 1.05, 2.6 * zk, red, 245); ui.line(X + z, Y - z * 1.04, X - z, Y + z, 2.6 * zk, red, 245); ui.circle(X - z, Y - z, 1.3 * zk, red, 200); ui.circle(X + z, Y - z, 1.2 * zk, red, 200);
  }
  /** a point of the way pushed sideways a little by a slow wander, so the trail is not a mathematical curve */
  double[] wob(Route R, double s, int k, double amt) {
    double[] p = at(R, s), a = at(R, s - 2), b = at(R, s + 2); double tx = b[0] - a[0], ty = b[1] - a[1], l = Math.hypot(tx, ty); if (l < 1e-9) return p; double nx = -ty / l, ny = tx / l;
    double w = (2.2 * Math.sin(s * 0.043 + 1.3) + 1.1 * Math.sin(s * 0.117 + 0.4) + 0.5 * (hash(k) - 0.5) * 2) * amt * 0.5 / scale(); return new double[] { p[0] + nx * w, p[1] + ny * w };
  }
  static final double PH = 150, WT = 780; static final int[] PW = { 28, 29, 31, 28, 30, 29 };
  /** the chart-room table: big planks laid on the chart's own coordinates, so wood and chart move and grow together; the chart lies on it with a shadow */
  void desk(Ui ui) {
    double sc = scale(), X0 = sx(0), Y0 = sy(0), W = cw * sc, H = ch * sc; ui.rect(0, 0, 1280, 720, new double[] { 20, 12, 6 }, 255);
    int r0 = (int) Math.floor(wy(0) / PH), r1 = (int) Math.floor(wy(720) / PH); double k = sc * 1.5, seam = Math.max(1.4, 3.2 * sc);
    for (int r = r0; r <= r1; r++) { double ty = sy(r * PH), th = PH * sc, off = hash(r * 31 + 5) * WT; int j0 = (int) Math.floor((wx(0) - off) / WT), j1 = (int) Math.floor((wx(1280) - off) / WT);
      for (int j = j0; j <= j1; j++) { double jx = sx(off + j * WT), v = 0.78 + 0.34 * hash(r * 977 + j * 13 + 2); int id = PW[(int) (hash(r * 131 + j * 7 + 9) * PW.length) % PW.length];
        ui.rects.tex(Ui.quad(jx, ty, WT * sc + 0.6, th + 0.6), "wood:" + id, 255 * v, 238 * v, 218 * v, 255, new double[] { k, 0, 0, k, jx + hash(r * 5 + j) * 300, ty + hash(r * 3 + j * 11) * 300 });
        ui.rect(jx - seam / 2, ty, seam, th, new double[] { 10, 6, 3 }, 190); }
      ui.rect(0, ty - seam / 2, 1280, seam, new double[] { 10, 6, 3 }, 200); ui.rect(0, ty + seam / 2, 1280, 1, new double[] { 255, 220, 170 }, 34); }
    for (int i = 7; i >= 1; i--) { double g = i * 4; ui.rect(X0 - GM - g + 8, Y0 - GM - g + 13, W + 2 * GM + 2 * g, H + 2 * GM + 2 * g, new double[] { 0, 0, 0 }, 17); }
    ui.rect(X0 - GM, Y0 - GM, W + 2 * GM, H + 2 * GM, new double[] { 88, 62, 22 }, 255);
    cp.draw.Art.Tex T = cp.draw.Art.tex("gui:map_chart"); if (T == null) return;
    double ix0 = Math.max(0, X0), iy0 = Math.max(0, Y0), ix1 = Math.min(1280, X0 + W), iy1 = Math.min(720, Y0 + H); if (ix1 > ix0 && iy1 > iy0) ui.rects.tex(Ui.quad(ix0, iy0, ix1 - ix0, iy1 - iy0), "gui:map_chart", 255, 255, 255, 255, new double[] { W / T.w, 0, 0, H / T.h, X0, Y0 });
  }
  /** the gold frame round the chart: plain rail tiled along the four sides and the carved corners of the ornament sheet */
  void frame(Ui ui) {
    if (!ui.hasFrame()) { return; }
    double X0 = sx(0), Y0 = sy(0), W = cw * scale(), H = ch * scale(), s = GS, x = X0 - GM, y = Y0 - GM, w = W + 2 * GM, h = H + 2 * GM, t = 40 * s, th = 28 * s;
    for (double u = 200 * s; u < w - 200 * s; u += t) { double d = Math.min(t, w - 200 * s - u); double X = x + u; if (X > 1290 || X + d < -10) continue;
      if (y + 24 * s < 730 && y + 52 * s > -10) ui.part("gold", 250, 50, 250 + d / s, 78, X, y + 24 * s, d, th); if (y + h - 56 * s < 730 && y + h - 28 * s > -10) ui.part("gold", 250, 50, 250 + d / s, 78, X, y + h - 56 * s, d, th); }
    for (double u = 250 * s; u < h - 250 * s; u += t) { double d = Math.min(t, h - 250 * s - u); double Y = y + u; if (Y > 730 || Y + d < -10) continue;
      if (x + 19 * s < 1290 && x + 47 * s > -10) ui.partRot("gold", 250, 50, 250 + d / s, 78, x + 19 * s, Y, th, d); if (x + w - 50 * s < 1290 && x + w - 22 * s > -10) ui.partRot("gold", 250, 50, 250 + d / s, 78, x + w - 50 * s, Y, th, d); }
    if (x < 400 && y < 300) ui.part("gold", 28, 26, 359, 310, x, y, 331 * s, 284 * s); if (x + w > 880 && y < 300) ui.part("gold", 415, 23, 740, 310, x + w - 325 * s, y - 3 * s, 325 * s, 287 * s);
    if (x < 400 && y + h > 420) ui.part("gold", 27, 319, 358, 616, x, y + h - 297 * s, 331 * s, 297 * s); if (x + w > 880 && y + h > 420) ui.part("gold", 422, 319, 741, 615, x + w - 319 * s, y + h - 296 * s, 319 * s, 296 * s);
  }
  /** brass tacks in the four corners and the dark of a lamp-lit room towards the edges */
  void pins(Ui ui) {
    double X0 = sx(0), Y0 = sy(0), W = cw * scale(), H = ch * scale(); double[][] c = { { X0 + 8, Y0 + 8 }, { X0 + W - 8, Y0 + 8 }, { X0 + 8, Y0 + H - 8 }, { X0 + W - 8, Y0 + H - 8 } };
    for (double[] q : c) { if (q[0] < -10 || q[0] > 1290 || q[1] < -10 || q[1] > 730) continue; ui.circle(q[0] + 2, q[1] + 3, 6, new double[] { 0, 0, 0 }, 90); ui.circle(q[0], q[1], 6, new double[] { 84, 58, 20 }, 255); ui.circle(q[0] - 0.7, q[1] - 0.7, 4.8, new double[] { 216, 172, 72 }, 255); ui.circle(q[0] - 1.8, q[1] - 2, 1.6, new double[] { 255, 242, 196 }, 230); }
  }
  // ---- the depth map: the sea floor in metres, darker = deeper, with isobaths (a button on the chart's left shows it over the water)
  public cp.Bathy bathy; public boolean showDepth; java.util.ArrayList<double[]>[] iso; static final double[] ISO = { 20, 100, 500, 1500, 3000, 6000, 9000 };
  static double depthT(double d) { return Math.log(1 + Math.max(0, d) / 30) / Math.log(1 + 10000.0 / 30); }
  @SuppressWarnings("unchecked") public void ensureBathy() { if (bathy == null) { bathy = new cp.Bathy(grid, cell); iso = new java.util.ArrayList[ISO.length]; for (int i = 0; i < ISO.length; i++) iso[i] = new java.util.ArrayList<>(bathy.contour(ISO[i])); } }
  void depthMap(Ui ui) {
    ensureBathy();
    double sc = scale(), cs = cell * sc; int x0 = Math.max(0, (int) Math.floor(((0 - CX0) / sc + vcx) / cell - 1)), x1 = Math.min(GW - 2, (int) Math.ceil(((1280 - CX0) / sc + vcx) / cell)), y0 = Math.max(0, (int) Math.floor(((0 - CY0) / sc + vcy) / cell - 1)), y1 = Math.min(GH - 2, (int) Math.ceil(((720 - CY0) / sc + vcy) / cell));
    for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) {
      double[] n = { Math.max(3, bathy.d[y][x]), Math.max(3, bathy.d[y][x + 1]), Math.max(3, bathy.d[y + 1][x]), Math.max(3, bathy.d[y + 1][x + 1]) }; double X = sx((x + 0.5) * cell), Y = sy((y + 0.5) * cell);
      if (X > 1290 || Y > 730 || X + cs < -10 || Y + cs < -10) continue;
      ui.rects.quadAlpha(X, Y, cs + 0.5, cs + 0.5, 6, 24, 66, 215 * Math.pow(depthT(n[0]), 0.85), 215 * Math.pow(depthT(n[1]), 0.85), 215 * Math.pow(depthT(n[2]), 0.85), 215 * Math.pow(depthT(n[3]), 0.85));
      double[] s = new double[4]; for (int i = 0; i < 4; i++) s[i] = 95 * (1 - Math.min(1, n[i] / 120)); if (s[0] + s[1] + s[2] + s[3] > 1) ui.rects.quadAlpha(X, Y, cs + 0.5, cs + 0.5, 150, 224, 208, s[0], s[1], s[2], s[3]);
    }
    for (int i = 0; i < ISO.length; i++) { double[] col = { 18, 40, 80 }; int k = 0; for (double[] sg : iso[i]) { k++; double ax = sx(sg[0]), ay = sy(sg[1]), bx = sx(sg[2]), by = sy(sg[3]); if ((ax < -5 && bx < -5) || (ax > 1285 && bx > 1285) || (ay < -5 && by < -5) || (ay > 725 && by > 725)) continue;
        ui.line(ax, ay, bx, by, i == 2 || i == 4 || i == 6 ? 1.3 : 0.8, col, i < 2 ? 120 : 150);
        if (sc > 1.1 && k % 53 == 7 && ax > 130 && ax < 1250 && ay > 40 && ay < 690) ui.text(ax, ay - 3, 9, (int) ISO[i] + " m", col, true); } }
  }
  void depthLegend(Ui ui, double mx, double my) {
    ui.rect(12, 590, 96, 10, new double[] { 236, 226, 190 }, 255); ui.rects.quadAlpha(12, 590, 96, 10, 150, 224, 208, 95, 0, 95, 0); ui.rects.quadAlpha(12, 590, 96, 10, 6, 24, 66, 0, 215, 0, 215);
    ui.text(18, 612, 10, "0", CREAM, true); ui.text(60, 612, 10, "depth, m", CREAM, true); ui.text(100, 612, 10, "10000", CREAM, true);
    if (mx > 130 && my > 40) { double wx = (mx - CX0) / scale() + vcx, wy = (my - CY0) / scale() + vcy; String t; if (wx < 0 || wy < 0 || wx > cw || wy > ch || !known(wx, wy)) t = "unknown waters"; else { int gx = (int) (wx / cell), gy = (int) (wy / cell); t = !sea(gx, gy) ? "land" : String.format(Locale.ROOT, "%,d m deep", Math.round(bathy.at(wx, wy))); } ui.text(60, 630, 12, t, CREAM, true); } }
  void vignette(Ui ui) {
    ui.rects.quadAlpha(0, 0, 1280, 110, 0, 0, 0, 150, 150, 0, 0); ui.rects.quadAlpha(0, 610, 1280, 110, 0, 0, 0, 0, 0, 150, 150); ui.rects.quadAlpha(0, 0, 130, 720, 0, 0, 0, 150, 0, 150, 0); ui.rects.quadAlpha(1150, 0, 130, 720, 0, 0, 0, 0, 150, 0, 150);
  }
  /** draws the chart; returns null, "close" or "arrive:<port name>" (the ship sailed into a harbour). Set dt and the steering before the call. */
  public String frame(Ui ui, double mx, double my, boolean down, boolean pressed, int key) {
    String act = advance();
    if (!viewInit) { viewInit = true; follow = false; zoom = 1.7; double[] sp = shipAt(); vcx = sp[0]; vcy = sp[1]; clampView(); }
    if (follow) { double[] sp = shipAt(); double k = Math.min(1, 6 * dt); vcx += (sp[0] - vcx) * k; vcy += (sp[1] - vcy) * k; clampView(); }
    desk(ui); if (showDepth) depthMap(ui); fog(ui); frame(ui);
    // 1. the way: the part sailed already is thin, the part ahead is a marching dashed line; a flag marks open water chosen by a click
    if (route != null && route.pts.size() > 1) { double[] col = route.danger ? INK_RISK : INK_SAFE; double done = sailing ? prog : 0;
      inkRoute(ui, route, done, route.danger);
      double[] e = route.pts.get(route.pts.size() - 1); if (goal != null) { double X = sx(e[0]), Y = sy(e[1]); ui.line(X, Y, X, Y - 20, 2, INK, 255); ui.rects.fill(new double[][] { { X, Y - 20 }, { X + 13, Y - 16 }, { X, Y - 12 } }, 170, 28, 20, 255); ui.circle(X, Y, 3, INK, 255); } }
    Port hov = portAt(mx, my);
    // 2. the places
    for (Port p : ports) { if (!shown(p) || off(sx(p.x), sy(p.y))) continue; boolean here = camp != null && p.name.equals(camp.where), s = p == sel; double X = sx(p.x), Y = sy(p.y);
      ui.circle(X, Y, s || p == hov ? 8 : 6, INK, 255); ui.circle(X, Y, s || p == hov ? 5.5 : 3.8, built.contains(p.id) ? GOLD : CREAM, 255); if (here) ui.ring(X, Y, 11, 2, GREEN, 255); }
    // 3. the ship
    if (camp != null) { Port dk = camp.atSea() ? null : at(camp.where); if (camp.atSea() || dk != null) { double X = camp.atSea() ? sx(camp.x) : sx(dk.x), Y = camp.atSea() ? sy(camp.y) : sy(dk.y); marker(ui, X, Y); } }
    // 4. the names, last: above the ship and the line
    for (Land l : lands) if (known(l.x, l.y) && !l.name.startsWith("Islet") && !Character.isDigit(l.name.charAt(l.name.length() - 1)) && at(l.name) == null && big(l.name)) label(ui, sx(l.x), sy(l.y), 17, l.name.toUpperCase(Locale.ROOT), new double[] { 52, 36, 18 });
    for (Sea s : seas) if (known(s.x, s.y)) label(ui, sx(s.x), sy(s.y), 14, s.name, new double[] { 36, 64, 92 });
    for (Port p : ports) { if (!shown(p)) continue; label(ui, sx(p.x), sy(p.y) + 9, 13, p.name, new double[] { 30, 16, 6 }); }
    // the date
    { String dt = cp.Seasons.dateText(cp.Roster.R.day) + "  -  " + cp.Seasons.name(cp.Roster.R.day); double dw = Ui.textWidth(dt, 15) + 28; ui.panel(640 - dw / 2, 8, dw, 30, 235); ui.text(640, 14, 15, dt, GOLD, true);
      java.util.List<String> jobs = cp.Quests.lines(); for (int k = 0; k < Math.min(3, jobs.size()); k++) { String jl = jobs.get(k); double jw = Ui.textWidth(jl, 12) + 22; ui.panel(640 - jw / 2, 42 + k * 24, jw, 22, 215); ui.text(640, 46 + k * 24, 12, jl, Ui.CREAM, true); } }
    // side panel
    ui.panel(6, 240, 108, 330, 245);
    if (btn(ui, 12, 250, 96, 36, "Close", OAK, true, mx, my, down) && pressed) act = act != null ? act : "close";
    if (sel != null || goal != null) { ui.text(60, 296, 13, sel != null ? sel.name : "Open water", GOLD, true);
      if (route == null) { ui.text(60, 322, 12, "no way there", RED, true); }
      else { ui.text(60, 322, 12, String.format(Locale.ROOT, "%.1f days", Math.max(0.1, days(sailing ? route.len - prog : route.len) / (camp == null ? 1 : camp.speedK()))), CREAM, true); ui.text(60, 338, 12, route.danger ? "rough water" : sel != null ? (built.contains(sel.id) ? "harbour open" : "no harbour yet") : "safe water", route.danger ? new double[] { 255, 150, 120 } : CREAM, true); } }
    else ui.text(60, 300, 12, sailing ? "Under way" : "Pick a port or a spot of sea", CREAM, true);
    boolean canSail = route != null && !sailing && route.len > 4; if (btn(ui, 12, 360, 96, 40, "Set sail", GREEN, canSail, mx, my, down) && pressed && canSail) { sailing = true; prog = 0; camp.where = "sea"; banner = ""; }
    if (btn(ui, 12, 406, 96, 34, "Stop", RED, sailing, mx, my, down) && pressed && sailing) { sailing = false; banner = "You hold the ship here"; }
    String sp = speedMul < 1.5 ? "Speed x1" : speedMul < 3 ? "Speed x2" : "Speed x4"; if (btn(ui, 12, 446, 96, 30, sp, OAK, true, mx, my, down) && pressed) speedMul = speedMul < 1.5 ? 2 : speedMul < 3 ? 4 : 1;
    ui.text(60, 486, 11, "Arrows / WASD", CREAM, true); ui.text(60, 500, 11, "steer by hand", CREAM, true);
    if (btn(ui, 12, 514, 30, 28, "+", OAK, true, mx, my, down) && pressed) zoomAt(CX0, CY0, 1.4);
    if (btn(ui, 45, 514, 30, 28, "-", OAK, true, mx, my, down) && pressed) zoomAt(CX0, CY0, 1 / 1.4);
    if (btn(ui, 78, 514, 30, 28, "Me", OAK, true, mx, my, down) && pressed) follow = true;
    ui.text(60, 548, 11, "wheel zooms, drag moves", CREAM, true);
    if (btn(ui, 12, 556, 96, 28, "Depths", showDepth ? GREEN : OAK, true, mx, my, down) && pressed) showDepth = !showDepth; if (showDepth) depthLegend(ui, mx, my);
    boolean onPanel = Ui.in(mx, my, 0, 240, 114, 400);
    if (wheel != 0 && !onPanel) { follow = false; zoomAt(mx, my, Math.exp(-wheel * 0.0015)); } wheel = 0;
    if (pressed && !onPanel) { pdown = true; dragging = false; px0 = mx; py0 = my; }
    if (pdown && down) { if (!dragging && Math.hypot(mx - px0, my - py0) > 6) { dragging = true; follow = false; } if (dragging) { vcx -= (mx - lmx) / scale(); vcy -= (my - lmy) / scale(); clampView(); } }
    if (pdown && !down) { pdown = false; if (!dragging) { if (hov != null) select(hov); else { double cx = wx(mx), cy = wy(my); if (cx >= 0 && cy >= 0 && cx < cw && cy < ch && sea((int) (cx / cell), (int) (cy / cell))) goTo(cx, cy); else select(null); } } dragging = false; }
    lmx = mx; lmy = my;
    if (!banner.isEmpty()) { ui.rect(240, 21, 920, 30, INK, 200); ui.text(700, 27, 16, banner, GOLD, true); }
    ui.text(700, 700, 14, "Click a port or open water, then Set sail  -  steer by hand  -  wheel zooms, drag moves the chart  -  the rest is blank until you go there", new double[] { 236, 226, 186 }, true);
    if (key == com.badlogic.gdx.Input.Keys.ESCAPE) act = act != null ? act : "close";
    if ("close".equals(act)) sailing = false;
    return act;
  }
}
