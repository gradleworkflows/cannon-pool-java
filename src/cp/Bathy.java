package cp;

import java.util.*;

/** The depth map of the whole chart (metres): a shelf off every coast, a slope down to the abyss, banks and seamounts that come close to the surface, and a few trenches. Built from the chart's land cells with
 *  a fixed seed, so it is the same in every game. Logic only: the chart draws it, and the waves read it (wave speed, shoaling, breakers). */
public final class Bathy {
  public final int gw, gh, cell; public final double[][] d;                  // the depth at the centre of each chart cell (0 on land)
  public static final double G = 9.81;
  /** named banks that rise from the deep (x, y, radius in chart units, how much of the depth they remove 0..1) */
  static final double[][] BANKS = { { 1180, 700, 70, 0.93 }, { 1900, 520, 55, 0.88 }, { 800, 1180, 80, 0.95 }, { 1450, 1420, 60, 0.9 }, { 2050, 1250, 50, 0.85 }, { 330, 300, 60, 0.9 }, { 1500, 260, 65, 0.94 }, { 640, 1450, 55, 0.9 } };
  /** trenches: polylines (chart units) and how much deeper they cut */
  /** pits: bottomless holes with steep walls (x, y, radius, depth m): Leviathan's Rest, the far south-east, where the sea floor simply falls away */
  static final double[][] PITS = { { 2250, 1480, 170, 10000 } };
  static final double[][][] TRENCHES = { { { 40, 1060 }, { 160, 1300 }, { 260, 1560 } }, { { 800, 1550 }, { 1150, 1500 }, { 1500, 1480 }, { 1800, 1530 } }, { { 1500, 20 }, { 1700, 160 }, { 2000, 330 }, { 2250, 330 } } };

  public Bathy(int[][] grid, int cell) {
    gh = grid.length; gw = grid[0].length; this.cell = cell; d = new double[gh][gw];
    double[][] dc = landDistance(grid);
    for (int y = 0; y < gh; y++) for (int x = 0; x < gw; x++) { if (grid[y][x] == 0) { d[y][x] = 0; continue; }
      double px = (x + 0.5) * cell, py = (y + 0.5) * cell, c = dc[y][x];
      double steep = near(px, py, 1650, 1298, 260) ? 0.55 : 1;                        // the volcano drops away steeply
      double base = depthOfDistance(c * steep);
      double n = fbm(px / 130.0, py / 130.0) - 0.5;                                    // the sea floor is not smooth
      double basin = 0.55 + 0.95 * fbm(px / 520.0 + 40, py / 520.0 + 11) ;                // broad basins and rises, so the depth changes from place to place and not only with the coast
      double v = base * (1 + 0.45 * n * smooth(2, 10, c)) * (1 + (basin - 1) * smooth(5, 16, c)) + 14 * n * (1 - smooth(0, 6, c));
      for (double[] b : BANKS) { double r = Math.hypot(px - b[0], py - b[1]) / b[2]; if (r < 2.2) v *= 1 - b[3] * Math.exp(-r * r * 1.1) * smooth(5, 12, c); }
      for (double[][] t : TRENCHES) { double r = distToPoly(px, py, t); if (r < 90) v += 2600 * Math.exp(-(r * r) / (2 * 28 * 28)) * smooth(10, 22, c); }
      v = Math.max(1.5, Math.min(6800, v));
      for (double[] p : PITS) { double r = Math.hypot(px - p[0], py - p[1]) / p[2]; if (r < 1.25) { double w = smooth(1.15, 0.45, r); w = w * w * (3 - 2 * w); v = v * (1 - w) + (p[3] * (0.92 + 0.08 * fbm(px / 60.0, py / 60.0))) * w; } }      // steep walls, a ragged floor
      d[y][x] = v; }
  }
  static boolean near(double x, double y, double cx, double cy, double r) { return Math.hypot(x - cx, y - cy) < r; }
  static double smooth(double a, double b, double x) { double t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }
  /** metres for a distance from the coast in cells: shelf to ~150 m by 6 cells, the slope to ~3800 m by ~22 */
  static double depthOfDistance(double c) {
    if (c <= 6) return 3 + 147 * Math.pow(c / 6, 1.5);
    double t = Math.min(1, (c - 6) / 16); return 150 + 3650 * (t * t * (3 - 2 * t)) + Math.max(0, c - 22) * 25;
  }
  static double distToPoly(double x, double y, double[][] P) { double best = 1e18; for (int i = 0; i + 1 < P.length; i++) { double ax = P[i][0], ay = P[i][1], bx = P[i + 1][0], by = P[i + 1][1], dx = bx - ax, dy = by - ay, l2 = dx * dx + dy * dy, t = l2 < 1e-9 ? 0 : Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / l2)); best = Math.min(best, Math.hypot(x - (ax + dx * t), y - (ay + dy * t))); } return best; }
  /** the distance (in cells) from each cell to the nearest land cell: a two-pass chamfer transform */
  static double[][] landDistance(int[][] g) {
    int h = g.length, w = g[0].length; double[][] o = new double[h][w]; final double A = 1, B = 1.4142;
    for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) o[y][x] = g[y][x] == 0 ? 0 : 1e9;
    for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { double v = o[y][x]; if (x > 0) v = Math.min(v, o[y][x - 1] + A); if (y > 0) { v = Math.min(v, o[y - 1][x] + A); if (x > 0) v = Math.min(v, o[y - 1][x - 1] + B); if (x < w - 1) v = Math.min(v, o[y - 1][x + 1] + B); } o[y][x] = v; }
    for (int y = h - 1; y >= 0; y--) for (int x = w - 1; x >= 0; x--) { double v = o[y][x]; if (x < w - 1) v = Math.min(v, o[y][x + 1] + A); if (y < h - 1) { v = Math.min(v, o[y + 1][x] + A); if (x < w - 1) v = Math.min(v, o[y + 1][x + 1] + B); if (x > 0) v = Math.min(v, o[y + 1][x - 1] + B); } o[y][x] = v; }
    for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (o[y][x] > 1e8) o[y][x] = 60;       // a chart with no land at all
    return o; }
  static double h2(int x, int y) { long h = x * 374761393L + y * 668265263L; h = (h ^ (h >> 13)) * 1274126177L; h ^= h >> 16; return (h & 0xffff) / 65535.0; }
  static double vn(double x, double y) { int xi = (int) Math.floor(x), yi = (int) Math.floor(y); double fx = x - xi, fy = y - yi; fx = fx * fx * (3 - 2 * fx); fy = fy * fy * (3 - 2 * fy);
    return (h2(xi, yi) * (1 - fx) + h2(xi + 1, yi) * fx) * (1 - fy) + (h2(xi, yi + 1) * (1 - fx) + h2(xi + 1, yi + 1) * fx) * fy; }
  static double fbm(double x, double y) { return 0.55 * vn(x, y) + 0.3 * vn(x * 2.1 + 7, y * 2.1 + 3) + 0.15 * vn(x * 4.3 + 1, y * 4.3 + 9); }

  /** depth in metres at a chart point (bilinear between cell centres) */
  public double at(double x, double y) {
    double fx = x / cell - 0.5, fy = y / cell - 0.5; int x0 = (int) Math.floor(fx), y0 = (int) Math.floor(fy); double tx = fx - x0, ty = fy - y0;
    return (n(x0, y0) * (1 - tx) + n(x0 + 1, y0) * tx) * (1 - ty) + (n(x0, y0 + 1) * (1 - tx) + n(x0 + 1, y0 + 1) * tx) * ty; }
  double n(int x, int y) { return d[Math.max(0, Math.min(gh - 1, y))][Math.max(0, Math.min(gw - 1, x))]; }
  /** the speed of a long wave in this depth: sqrt(g h) (m/s), and the ratio to a deep-water wave of the given length (1 = deep: it does not feel the bottom) */
  public static double longSpeed(double depth) { return Math.sqrt(G * Math.max(0.5, depth)); }
  public static double speedRatio(double depth, double wavelength) { double k = 2 * Math.PI / wavelength, c0 = Math.sqrt(G / k), c = Math.sqrt(G / k * Math.tanh(k * Math.max(0.3, depth))); return c / c0; }
  /** "deep" (deeper than half a wavelength), "transitional" or "shallow" (shallower than a twentieth) */
  public static String kind(double depth, double wavelength) { return depth > wavelength / 2 ? "deep" : depth < wavelength / 20 ? "shallow" : "transitional"; }

  /** isobath segments for a depth level (chart units): marching squares over the cell centres */
  public List<double[]> contour(double level) {
    ArrayList<double[]> out = new ArrayList<>();
    for (int y = 0; y + 1 < gh; y++) for (int x = 0; x + 1 < gw; x++) {
      double a = d[y][x] - level, b = d[y][x + 1] - level, c = d[y + 1][x + 1] - level, e = d[y + 1][x] - level; if (d[y][x] == 0 || d[y][x + 1] == 0 || d[y + 1][x + 1] == 0 || d[y + 1][x] == 0) continue;
      int m = (a > 0 ? 1 : 0) | (b > 0 ? 2 : 0) | (c > 0 ? 4 : 0) | (e > 0 ? 8 : 0); if (m == 0 || m == 15) continue;
      double x0 = (x + 0.5) * cell, y0 = (y + 0.5) * cell;
      double[] T = { x0 + cell * lerp(a, b), y0 }, R = { x0 + cell, y0 + cell * lerp(b, c) }, Bm = { x0 + cell * lerp(e, c), y0 + cell }, L = { x0, y0 + cell * lerp(a, e) };
      double[][] s; switch (m) { case 1: case 14: s = new double[][] { T, L }; break; case 2: case 13: s = new double[][] { T, R }; break; case 3: case 12: s = new double[][] { L, R }; break; case 4: case 11: s = new double[][] { R, Bm }; break;
        case 6: case 9: s = new double[][] { T, Bm }; break; case 7: case 8: s = new double[][] { L, Bm }; break; case 5: s = new double[][] { T, R, L, Bm }; break; default: s = new double[][] { T, L, R, Bm }; }
      for (int i = 0; i + 1 < s.length; i += 2) out.add(new double[] { s[i][0], s[i][1], s[i + 1][0], s[i + 1][1] }); }
    return out; }
  static double lerp(double a, double b) { return Math.abs(a - b) < 1e-9 ? 0.5 : Math.max(0, Math.min(1, a / (a - b))); }
}
