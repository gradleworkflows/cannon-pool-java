package cp.draw;

import cp.Design;
import cp.Smiths;

/** the ship's sea gear: a crane (a post and a boom that lies against it, barely seen, until it is swung out) and the boat (stowed on deck, or on the water with its oars) */
public final class SeaGearDraw {
  private SeaGearDraw() {}
  /** the height of the post and its thickness, by crane type */
  static double postH(int ty) { return ty == 0 ? 22 : ty == 1 ? 28 : 36; }
  static double postW(int ty) { return ty == 0 ? 2.4 : ty == 1 ? 3.2 : 4.2; }
  /** which way the boom swings out: towards the nearer end of the deck it stands on (a crane at the middle swings to the right) */
  public static int dir(Design d, Design.Gear g) { for (Design.Deck D : d.decks) if (g.x >= D.x0 - 2 && g.x <= D.x1 + 2 && Math.abs(cp.Interior.dkTop(D, g.x) - g.y) < 4) return g.x < (D.x0 + D.x1) / 2 ? -1 : 1; return 1; }
  /** the boom length: reach (the load hangs reach*0.6 out from the post when it is swung fully out) */
  static double boomL(int ty) { return (Double) Smiths.SEA[ty][4] * 0.73; }
  /** the tip of the boom in ship coordinates when unfolded by u (0 lying against the post .. 1 swung out) */
  public static double[] tip(Design.Gear g, int dir, double u) { double th = Math.toRadians(90 - 55 * u), L = boomL(g.type); return new double[] { g.x + dir * L * Math.cos(th), g.y - postH(g.type) - L * Math.sin(th) }; }
  static double[][] quad(double x0, double y0, double x1, double y1, double w) { double dx = x1 - x0, dy = y1 - y0, l = Math.hypot(dx, dy) + 1e-9, nx = -dy / l * w / 2, ny = dx / l * w / 2; return new double[][] { { x0 + nx, y0 + ny }, { x1 + nx, y1 + ny }, { x1 - nx, y1 - ny }, { x0 - nx, y0 - ny } }; }
  /** the shape laid over with a picture (key) at its own grain: wood or metal under the colour */
  static void grain(Painter dr, Gfx.Tf tf, double[][] P, String key, double r, double g, double b, double a, double k) {
    if (!Art.has(key)) return; double[] o = tf.at(0, 0), ex = tf.at(1, 0), ey = tf.at(0, 1); dr.tex(map(tf, P), key, r, g, b, a, new double[] { (ex[0] - o[0]) * k, (ex[1] - o[1]) * k, (ey[0] - o[0]) * k, (ey[1] - o[1]) * k, o[0], o[1] });
  }
  static double[][] map(Gfx.Tf tf, double[][] P) { double[][] Q = new double[P.length][]; for (int i = 0; i < P.length; i++) Q[i] = tf.at(P[i][0], P[i][1]); return Q; }
  /** a crane of type g.type standing at (g.x, g.y) (the deck top), its boom swung out by u, towards dir */
  public static void crane(Painter dr, Gfx.Tf tf, Design.Gear g, int dir, double u, double alpha, double shade) {
    int ty = g.type; double H = postH(ty), W = postW(ty); double[] c = ty == 0 ? new double[] { 126, 92, 54 } : ty == 1 ? new double[] { 92, 88, 84 } : new double[] { 66, 64, 66 };
    double a = alpha * (0.55 + 0.45 * u);                                                        // folded: thin and half seen against the rail
    double[][] post = { { g.x - W / 2, g.y }, { g.x + W / 2, g.y }, { g.x + W / 2 * 0.8, g.y - H }, { g.x - W / 2 * 0.8, g.y - H } };
    dr.fill(map(tf, post), c[0] * shade, c[1] * shade, c[2] * shade, a); grain(dr, tf, post, ty == 0 ? "wood:2" : "metal:wrought", 230 * shade, 225 * shade, 220 * shade, a * 0.7, 0.1);
    dr.fill(map(tf, new double[][] { { g.x - W / 2, g.y }, { g.x - W * 0.1, g.y }, { g.x - W * 0.1, g.y - H }, { g.x - W / 2 * 0.8, g.y - H } }), Math.min(255, c[0] * 1.3) * shade, Math.min(255, c[1] * 1.3) * shade, Math.min(255, c[2] * 1.3) * shade, a * 0.8);
    dr.fill(map(tf, new double[][] { { g.x - W * 0.9, g.y - 0.5 }, { g.x + W * 0.9, g.y - 0.5 }, { g.x + W * 0.9, g.y - 2.4 }, { g.x - W * 0.9, g.y - 2.4 } }), c[0] * 0.8 * shade, c[1] * 0.8 * shade, c[2] * 0.8 * shade, a);   // the foot
    double[] tp = tip(g, dir, u); double bw = W * (0.55 + 0.25 * u);
    dr.fill(map(tf, quad(g.x, g.y - H, tp[0], tp[1], bw)), c[0] * 0.9 * shade, c[1] * 0.9 * shade, c[2] * 0.9 * shade, a); grain(dr, tf, quad(g.x, g.y - H, tp[0], tp[1], bw), ty == 0 ? "wood:2" : "metal:wrought", 230 * shade, 225 * shade, 220 * shade, a * 0.7, 0.1);
    if (u > 0.2) { dr.fill(map(tf, quad(g.x + dir * W * 0.5, g.y - H * 0.35, g.x + dir * boomL(ty) * 0.45 * Math.cos(Math.toRadians(90 - 55 * u)), g.y - H - boomL(ty) * 0.45 * Math.sin(Math.toRadians(90 - 55 * u)), bw * 0.6)), c[0] * 0.75 * shade, c[1] * 0.75 * shade, c[2] * 0.75 * shade, a * 0.9); }   // the stay
    dr.fill(map(tf, new double[][] { { tp[0] - 1, tp[1] - 1 }, { tp[0] + 1, tp[1] - 1 }, { tp[0] + 1, tp[1] + 1 }, { tp[0] - 1, tp[1] + 1 } }), 40 * shade, 38 * shade, 36 * shade, a);       // the sheave
  }
  /** a rope from (x0,y0) to (x1,y1) in ship coordinates */
  public static void line(Painter dr, Gfx.Tf tf, double x0, double y0, double x1, double y1, double w, double alpha) { dr.fill(map(tf, quad(x0, y0, x1, y1, w)), 170, 146, 100, alpha); }
  /** a boat: length L, seen from the side with its bow up at both ends; (0,0) is the waterline in the middle. oar = the stroke phase (radians) for the oars on the near side, or a negative number for none */
  public static void boat(Painter dr, Gfx.Tf tf, double L, double alpha, double shade, double oar, int oarsmen) {
    double d = L * 0.2, s = L / 2;
    // simple: a gunwale curve on top, a rounded keel below
    double[][] top = new double[9][], bot = new double[9][]; for (int i = 0; i <= 8; i++) { double t = i / 8.0, e = Math.pow(Math.abs(t - 0.5) * 2, 2.0); top[i] = new double[] { -s + L * t, -d * 0.55 - d * 0.55 * e }; bot[i] = new double[] { -s + L * (0.1 + 0.8 * t), d * 0.55 * (1 - Math.pow(Math.abs(t - 0.5) * 2, 2.4)) }; }
    double[][] P = new double[18][]; for (int i = 0; i <= 8; i++) { P[i] = top[i]; P[17 - i] = bot[i]; }
    dr.fill(map(tf, P), 118 * shade, 76 * shade, 40 * shade, alpha); grain(dr, tf, P, "wood:2", 215 * shade, 190 * shade, 160 * shade, alpha * 0.6, 0.12);
    double[][] strake = new double[18][]; for (int i = 0; i <= 8; i++) { strake[i] = top[i]; strake[17 - i] = new double[] { top[i][0], top[i][1] + d * 0.42 }; }
    dr.fill(map(tf, strake), 168 * shade, 116 * shade, 64 * shade, alpha); grain(dr, tf, strake, "wood:3", 235 * shade, 205 * shade, 170 * shade, alpha * 0.45, 0.12);
    double[][] under = new double[18][]; for (int i = 0; i <= 8; i++) { under[i] = new double[] { bot[i][0], bot[i][1] - d * 0.4 }; under[17 - i] = bot[i]; }
    dr.fill(map(tf, under), 84 * shade, 54 * shade, 30 * shade, alpha * 0.9);
    for (int k = 1; k <= 3; k++) { double x = -s + L * (0.2 + 0.2 * k); dr.fill(map(tf, new double[][] { { x - 1.1, -d * 0.62 }, { x + 1.1, -d * 0.62 }, { x + 1.1, -d * 0.4 }, { x - 1.1, -d * 0.4 } }), 100 * shade, 68 * shade, 36 * shade, alpha); }   // thwarts
    if (oar >= 0) for (int k = 0; k < Math.max(1, oarsmen); k++) { double x = -s * 0.5 + s * k / Math.max(1.0, oarsmen - 1) * (oarsmen > 1 ? 0.9 : 0), sw = Math.sin(oar + k * 0.4) * 0.5, ox = x - 1.5, oy = -d * 0.6;
      dr.fill(map(tf, quad(ox, oy, ox - 6 + sw * 7, oy + 11, 0.8)), 150 * shade, 112 * shade, 70 * shade, alpha); }
  }
  /** the yard's and the deck's picture of a placed piece: a crane (boom swung out by u) or the stowed boat */
  public static void draw(Painter dr, Gfx.Tf tf, Design.Gear g, double alpha, double u, double shade) {
    if (Smiths.isCrane(g.type)) { crane(dr, tf, g, 1, u, alpha, shade); return; }
    double L = (Double) Smiths.SEA[g.type][4]; boat(dr, (x, y) -> tf.at(g.x + x, g.y - L * 0.11 + y), L, alpha, shade, -1, 0);
  }
}
