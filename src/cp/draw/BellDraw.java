package cp.draw;

import cp.Design;
import cp.Smiths;

/** A ship's bell drawn as flat metal shapes (any Painter, through a transform from the ship's drawing to the target: the shipyard, the inside of the ship).
 *  (x, y) is the middle of the body, h its height (Smiths.BELLS), swing a small angle in radians about the hanger (the bell rocks when it is rung). The rope hangs from the clapper to a hand's height. */
public final class BellDraw {
  private BellDraw() {}
  static final double[][] METAL = { { 214, 170, 72 }, { 206, 160, 66 }, { 168, 116, 56 }, { 134, 104, 62 }, { 70, 56, 46 }, { 40, 34, 32 } };
  static double[] rot(Gfx.Tf tf, double hx, double hy, double sw, double px, double py) { double c = Math.cos(sw), s = Math.sin(sw), dx = px - hx, dy = py - hy; return tf.at(hx + dx * c - dy * s, hy + dx * s + dy * c); }
  /** pixels per world unit of the painted sprites (tools/mkbell.py makes them: the same sizes) */
  static final int PS = 3;
  public static int[] size(int ty) { double h = (Double) Smiths.BELLS[ty][3], lipW = h * 0.49; return new int[] { (int) Math.ceil((2 * lipW + 2) * PS), (int) Math.ceil((h + 11) * PS) }; }
  public static void draw(Painter dr, Gfx.Tf tf, Design.Bell b, double alpha, double swing, double shade) {
    int ty = Math.max(0, Math.min(Smiths.BELLS.length - 1, b.type)); double h = (Double) Smiths.BELLS[ty][3], x = b.x, y = b.y, hx = x, hy = y - h / 2 - 5; double[] m = METAL[ty];
    // the hanger: a bracket from the top of the bell up to where it is fixed
    poly(dr, tf, hx, hy, swing, new double[][] { { x - 1.3, y - h / 2 + 1 }, { x + 1.3, y - h / 2 + 1 }, { x + 1.3, hy }, { x - 1.3, hy } }, 70 * shade, 56 * shade, 40 * shade, alpha);
    metal(dr, tf, hx, hy, swing, new double[][] { { x - 1.3, y - h / 2 + 1 }, { x + 1.3, y - h / 2 + 1 }, { x + 1.3, hy }, { x - 1.3, hy } }, "metal:wrought", 255, 0.9);
    if (Art.has("bell:" + ty)) {                                                                                             // the painted bell: crown, body, lip and clapper in one picture
      int[] sz = size(ty); double x0 = x - sz[0] / (2.0 * PS), y0 = y - h / 2 - 6, k = 1.0 / PS;
      double[] p0 = rot(tf, hx, hy, swing, x0, y0), p1 = rot(tf, hx, hy, swing, x0 + 1, y0), p2 = rot(tf, hx, hy, swing, x0, y0 + 1);
      double[] mm = { (p1[0] - p0[0]) * k, (p1[1] - p0[1]) * k, (p2[0] - p0[0]) * k, (p2[1] - p0[1]) * k, p0[0], p0[1] };
      double w = sz[0] * k, hh = sz[1] * k;
      dr.tex(new double[][] { rot(tf, hx, hy, swing, x0, y0), rot(tf, hx, hy, swing, x0, y0 + hh), rot(tf, hx, hy, swing, x0 + w, y0 + hh), rot(tf, hx, hy, swing, x0 + w, y0) }, "bell:" + ty, 255 * shade, 255 * shade, 255 * shade, alpha, mm);
      double cy2 = y + h / 2 + 1.5, rl = 16;                                                                               // the rope: twisted strands
      for (int i = 0; i < 8; i++) { double a0 = cy2 + i * rl / 8, a1 = a0 + rl / 8, o = (i % 2 == 0 ? -0.12 : 0.12); poly(dr, tf, hx, hy, swing * 0.5, new double[][] { { x - 0.7 + o, a0 }, { x + 0.7 + o, a0 }, { x + 0.7 - o, a1 }, { x - 0.7 - o, a1 } }, (i % 2 == 0 ? 190 : 150) * shade, (i % 2 == 0 ? 160 : 124) * shade, (i % 2 == 0 ? 108 : 80) * shade, alpha); }
      poly(dr, tf, hx, hy, swing * 0.5, circle(x, cy2 + rl, 1.7), 150 * shade, 120 * shade, 80 * shade, alpha);
      return;
    }
    int n = 14; double[][] L = new double[n + 1][], R = new double[n + 1][];
    for (int i = 0; i <= n; i++) { double t = i / (double) n, hw = h * (0.09 + 0.40 * Math.pow(t, 2.3)) + (t < 0.15 ? 0 : 0); double yy = y - h / 2 + t * h; L[i] = new double[] { x - hw, yy }; R[i] = new double[] { x + hw, yy }; }
    double[][] body = new double[2 * (n + 1)][]; for (int i = 0; i <= n; i++) { body[i] = L[i]; body[n + 1 + i] = R[n - i]; }
    poly(dr, tf, hx, hy, swing, grow(body, x, y, 0.9), m[0] * 0.45 * shade, m[1] * 0.4 * shade, m[2] * 0.4 * shade, alpha * 0.55);                  // a soft shade under the edge, not a dark outline
    poly(dr, tf, hx, hy, swing, body, m[0] * shade, m[1] * shade, m[2] * shade, alpha);
    double[][] lit = new double[2 * (n + 1)][]; for (int i = 0; i <= n; i++) { lit[i] = L[i]; lit[n + 1 + i] = new double[] { x + (L[n - i][0] - x) * 0.45, L[n - i][1] }; }
    poly(dr, tf, hx, hy, swing, lit, Math.min(255, m[0] * 1.22) * shade, Math.min(255, m[1] * 1.22) * shade, Math.min(255, m[2] * 1.2) * shade, alpha * 0.8);   // the lit left side
    double[][] sh = new double[2 * (n + 1)][]; for (int i = 0; i <= n; i++) { sh[i] = new double[] { x + (R[i][0] - x) * 0.55, R[i][1] }; sh[n + 1 + i] = R[n - i]; }
    poly(dr, tf, hx, hy, swing, sh, m[0] * 0.62 * shade, m[1] * 0.6 * shade, m[2] * 0.6 * shade, alpha * 0.85);                           // the shaded right side
    if (Art.has("metal:bronze")) {                                                                                       // the cast metal's own grain: the bronze picture laid over the colour (brass, the small bells, shows more of its gold)
      double[] o = tf.at(0, 0), ex = tf.at(1, 0), ey = tf.at(0, 1), k = { 0.12 }; double[] mm = { (ex[0] - o[0]) * k[0], (ex[1] - o[1]) * k[0], (ey[0] - o[0]) * k[0], (ey[1] - o[1]) * k[0], o[0], o[1] };
      double[][] Q = new double[body.length][]; for (int i = 0; i < body.length; i++) Q[i] = rot(tf, hx, hy, swing, body[i][0], body[i][1]);
      double t = ty <= 1 ? 255 : 235; dr.tex(Q, "metal:bronze", t * shade, t * shade, t * shade, alpha * (ty <= 1 ? 0.55 : 0.8), mm);
    }
    double lipW = h * 0.49; poly(dr, tf, hx, hy, swing, new double[][] { { x - lipW, y + h / 2 - h * 0.1 }, { x + lipW, y + h / 2 - h * 0.1 }, { x + lipW + 0.5, y + h / 2 }, { x - lipW - 0.5, y + h / 2 } }, m[0] * 0.78 * shade, m[1] * 0.74 * shade, m[2] * 0.7 * shade, alpha);   // the thick lip
    metal(dr, tf, hx, hy, swing, new double[][] { { x - lipW, y + h / 2 - h * 0.1 }, { x + lipW, y + h / 2 - h * 0.1 }, { x + lipW + 0.5, y + h / 2 }, { x - lipW - 0.5, y + h / 2 } }, "metal:bronze", 255, 1.0);
    poly(dr, tf, hx, hy, swing, new double[][] { { x - h * 0.2, y - h / 2 + h * 0.3 }, { x - h * 0.12, y - h / 2 + h * 0.3 }, { x - h * 0.15, y + h / 2 - h * 0.25 }, { x - h * 0.24, y + h / 2 - h * 0.25 } }, 255 * shade, 240 * shade, 190 * shade, alpha * 0.28);          // a glint
    // the clapper and the rope (the rope swings the other way)
    double cy = y + h / 2 + 1.5, rl = 16; poly(dr, tf, hx, hy, swing, circle(x, cy, Math.max(1.6, h * 0.075)), 60 * shade, 52 * shade, 46 * shade, alpha);
    metal(dr, tf, hx, hy, swing, circle(x, cy, Math.max(1.6, h * 0.075)), "metal:wrought", 255, 0.9);
    poly(dr, tf, hx, hy, swing * 0.5, new double[][] { { x - 0.6, cy }, { x + 0.6, cy }, { x + 0.6, cy + rl }, { x - 0.6, cy + rl } }, 168 * shade, 140 * shade, 96 * shade, alpha);
    poly(dr, tf, hx, hy, swing * 0.5, circle(x, cy + rl, 1.7), 150 * shade, 120 * shade, 80 * shade, alpha);
  }
  /** the point where a hand takes the rope (ship drawing coordinates): the sailor stands here to ring */
  public static double[] pull(Design.Bell b) { double h = (Double) Smiths.BELLS[Math.max(0, Math.min(Smiths.BELLS.length - 1, b.type))][3]; return new double[] { b.x, b.y + h / 2 + 17.5 }; }
  static double[][] circle(double cx, double cy, double r) { double[][] p = new double[8][]; for (int i = 0; i < 8; i++) p[i] = new double[] { cx + Math.cos(i * Math.PI / 4) * r, cy + Math.sin(i * Math.PI / 4) * r }; return p; }
  static double[][] grow(double[][] P, double cx, double cy, double d) { double[][] Q = new double[P.length][]; for (int i = 0; i < P.length; i++) { double dx = P[i][0] - cx, dy = P[i][1] - cy, l = Math.hypot(dx, dy) + 1e-9; Q[i] = new double[] { P[i][0] + dx / l * d, P[i][1] + dy / l * d }; } return Q; }
  /** the same shape laid with a metal picture (key) on top of its colour */
  static void metal(Painter dr, Gfx.Tf tf, double hx, double hy, double sw, double[][] P, String key, double t, double a) {
    if (!Art.has(key)) return; double[] o = tf.at(0, 0), ex = tf.at(1, 0), ey = tf.at(0, 1), k = { 0.12 }; double[] mm = { (ex[0] - o[0]) * k[0], (ex[1] - o[1]) * k[0], (ey[0] - o[0]) * k[0], (ey[1] - o[1]) * k[0], o[0], o[1] };
    // wound the way the body is (down the left side, up the right) so the painter cuts it up the same way
    double cross = 0; for (int i = 0; i < P.length; i++) { double[] u = P[i], v = P[(i + 1) % P.length]; cross += u[0] * v[1] - v[0] * u[1]; }
    double[][] Q = new double[P.length][]; for (int i = 0; i < P.length; i++) Q[i] = rot(tf, hx, hy, sw, P[cross > 0 ? P.length - 1 - i : i][0], P[cross > 0 ? P.length - 1 - i : i][1]); dr.tex(Q, key, t, t, t, a * 255, mm);
  }
  static void poly(Painter dr, Gfx.Tf tf, double hx, double hy, double sw, double[][] P, double r, double g, double b, double a) {
    double[][] Q = new double[P.length][]; for (int i = 0; i < P.length; i++) Q[i] = rot(tf, hx, hy, sw, P[i][0], P[i][1]); dr.fill(Q, r, g, b, a);
  }
}
