package cp.draw;

import cp.Anchors;
import java.util.List;

/** An anchor drawn as flat iron shapes (any Painter: the yard, the ship, the sea): ring at (x, y), turned by ang (radians; 0 = shank down), alpha 0..255 */
public final class AnchorDraw {
  private AnchorDraw() {}
  public static void draw(Painter dr, double x, double y, double ang, int type, double alpha, double shade) {
    double c = Math.cos(ang), s = Math.sin(ang); List<double[][]> L = Anchors.shape(type);
    for (int k = 0; k < L.size(); k++) { double[][] P = L.get(k), Q = new double[P.length][]; for (int i = 0; i < P.length; i++) Q[i] = new double[] { x + P[i][0] * c - P[i][1] * s, y + P[i][0] * s + P[i][1] * c };
      double lite = k == 1 ? 1.5 : 1;                                                            // the ring a little brighter
      dr.fill(Q, 56 * lite * shade, 58 * lite * shade, 64 * lite * shade, alpha); }
  }
  /** a cable from (x0, y0) to (x1, y1): a thin dark band that sags with slack (0 = taut) */
  public static void cable(Painter dr, double x0, double y0, double x1, double y1, double slack, double alpha) {
    int n = 12; double[][] top = new double[n + 1][], bot = new double[n + 1][]; double dx = x1 - x0, dy = y1 - y0, len = Math.hypot(dx, dy) + 1e-9, nx = -dy / len, ny = dx / len, w = 1.6;
    for (int i = 0; i <= n; i++) { double t = i / (double) n, sag = slack * 4 * t * (1 - t) * len * 0.12, px = x0 + dx * t + nx * sag, py = y0 + dy * t + ny * sag + sag * 0.3; top[i] = new double[] { px + nx * w, py + ny * w }; bot[n - i] = new double[] { px - nx * w, py - ny * w }; }
    double[][] P = new double[2 * n + 2][]; System.arraycopy(top, 0, P, 0, n + 1); System.arraycopy(bot, 0, P, n + 1, n + 1); dr.fill(P, 84, 72, 54, alpha);
  }
}
