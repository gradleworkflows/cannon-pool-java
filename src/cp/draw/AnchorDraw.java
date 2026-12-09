package cp.draw;

import cp.Anchors;
import com.badlogic.gdx.utils.JsonValue;
import java.util.List;

/** An anchor drawn as flat iron shapes (any Painter: the yard, the ship, the sea): ring at (x, y), turned by ang (radians; 0 = shank down), alpha 0..255 */
public final class AnchorDraw {
  private AnchorDraw() {}
  public static void draw(Painter dr, double x, double y, double ang, int type, double alpha, double shade) { draw(dr, x, y, ang, type, alpha, shade, 1); }
  /** sc scales everything (the yard draws in screen pixels); the wrought-iron picture turns with the anchor, each part gets a dark rim, a lit edge and a shaded edge so the iron looks forged and round */
  public static void draw(Painter dr, double x, double y, double ang, int type, double alpha, double shade, double sc) {
    JsonValue sp = Art.ANIM.get("anc:a" + type);
    if (sp != null && Art.has("anc:a" + type)) {                                                           // the painted sprite, ring at (x, y)
      double c = Math.cos(ang), s = Math.sin(ang), w = sp.getDouble("w"), h = sp.getDouble("h"), ox = sp.getDouble("ox"), oy = sp.getDouble("oy"), k = sc * Anchors.of(type).px() / (sp.getDouble("len") * sp.getDouble("mag"));
      double[] m = { k * c, k * s, -k * s, k * c, x - k * (c * ox - s * oy), y - k * (s * ox + c * oy) };
      double[][] P = new double[4][]; double[][] Cn = { { 0, 0 }, { w, 0 }, { w, h }, { 0, h } };
      for (int i = 0; i < 4; i++) P[i] = new double[] { m[4] + m[0] * Cn[i][0] + m[2] * Cn[i][1], m[5] + m[1] * Cn[i][0] + m[3] * Cn[i][1] };
      dr.tex(P, "anc:a" + type, 255 * shade, 255 * shade, 255 * shade, alpha, m); return; }
    double c = Math.cos(ang), s = Math.sin(ang), ts = 0.2 * sc; List<Anchors.Part> L = Anchors.shape(type); boolean tx = Art.has("metal:wrought"); double[] m = { ts * c, ts * s, -ts * s, ts * c, x, y };
    double[][] FLAT = { { 70, 72, 80 }, { 112, 80, 48 }, { 122, 120, 112 }, { 214, 200, 166 }, { 150, 126, 86 } };
    for (int k = 0; k < L.size(); k++) { Anchors.Part pt = L.get(k); double[][] P = pt.p, Q = new double[P.length][]; double mx = 0, my = 0;
      for (int i = 0; i < P.length; i++) { Q[i] = new double[] { x + (P[i][0] * c - P[i][1] * s) * sc, y + (P[i][0] * s + P[i][1] * c) * sc }; mx += Q[i][0] / P.length; my += Q[i][1] / P.length; }
      double[][] G = new double[Q.length][]; for (int i = 0; i < Q.length; i++) { double dx = Q[i][0] - mx, dy = Q[i][1] - my, d = Math.hypot(dx, dy) + 1e-9; G[i] = new double[] { Q[i][0] + dx / d * 1.8 * sc, Q[i][1] + dy / d * 1.8 * sc }; }
      dr.fill(G, 16 * shade, 17 * shade, 20 * shade, alpha);                                              // the dark rim
      double lite = pt.ring ? 1.25 : 1;
      if (pt.mat == Anchors.IRON && tx) dr.tex(Q, "metal:wrought", Math.min(255, 235 * lite * shade), Math.min(255, 235 * lite * shade), Math.min(255, 245 * lite * shade), alpha, m);
      else { double[] f = FLAT[pt.mat]; dr.fill(Q, Math.min(255, f[0] * lite * shade), Math.min(255, f[1] * lite * shade), Math.min(255, f[2] * lite * shade), alpha); }
      if (k == 0 && pt.mat != Anchors.CANVAS) { double[][] hl = { { -0.028, 0.02 }, { -0.010, 0.02 }, { -0.010, 0.76 }, { -0.028, 0.76 } }, sh = { { 0.012, 0.02 }, { 0.028, 0.02 }, { 0.028, 0.76 }, { 0.012, 0.76 } }; double u = Anchors.of(type).px();    // a round shank: lit on one side, shaded on the other
        for (int pass = 0; pass < 2; pass++) { double[][] H = pass == 0 ? hl : sh, R = new double[4][]; for (int i = 0; i < 4; i++) { double px = H[i][0] * u, py = H[i][1] * u; R[i] = new double[] { x + (px * c - py * s) * sc, y + (px * s + py * c) * sc }; } if (pass == 0) dr.fill(R, 255, 255, 255, alpha * 0.22); else dr.fill(R, 0, 0, 0, alpha * 0.35); } }
    }
  }
  /** a cable from (x0, y0) to (x1, y1): a thin dark band that sags with slack (0 = taut) */
  public static void cable(Painter dr, double x0, double y0, double x1, double y1, double slack, double alpha) {
    int n = 12; double[][] top = new double[n + 1][], bot = new double[n + 1][]; double dx = x1 - x0, dy = y1 - y0, len = Math.hypot(dx, dy) + 1e-9, nx = -dy / len, ny = dx / len, w = 1.6;
    for (int i = 0; i <= n; i++) { double t = i / (double) n, sag = slack * 4 * t * (1 - t) * len * 0.12, px = x0 + dx * t + nx * sag, py = y0 + dy * t + ny * sag + sag * 0.3; top[i] = new double[] { px + nx * w, py + ny * w }; bot[n - i] = new double[] { px - nx * w, py - ny * w }; }
    double[][] P = new double[2 * n + 2][]; System.arraycopy(top, 0, P, 0, n + 1); System.arraycopy(bot, 0, P, n + 1, n + 1); dr.fill(P, 84, 72, 54, alpha);
  }
}
