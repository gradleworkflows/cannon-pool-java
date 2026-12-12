package cp.draw;

import cp.*;
import static cp.Data.*;

/** water.js drawWater: the three planes of the sea as meshes (the glassy shader on top is the renderer's job) */
public final class WaterGfx {
  /** true: the sea darkens smoothly with depth (one gradient); false: the seven stacked bands of the original (cheaper, for weak devices) */
  public static boolean SMOOTH = true;
  static final double[][] LAYER = { { 0, 62, 146, 220, 205 }, { 60, 26, 84, 152, 120 }, { 170, 10, 44, 100, 130 }, { 450, 6, 30, 78, 120 }, { 1100, 4, 20, 56, 140 }, { 2600, 2, 12, 38, 170 }, { 5200, 1, 6, 22, 200 } };
  static final double[] STOPS = { 0, 15, 35, 60, 90, 130, 180, 250, 350, 480, 650, 900, 1250, 1700, 2300, 3000, 4000, 5200, 6800 };
  static double[][] STOP_COL;
  static double sm(double a, double b, double x) { double t = Math.max(0, Math.min(1, (x - a) / (b - a))); return t * t * (3 - 2 * t); }
  /** the colour of all seven layers composited, with each layer fading in around its depth instead of starting with a hard edge */
  static double[][] stopColours() {
    if (STOP_COL != null) return STOP_COL; double[][] out = new double[STOPS.length][];
    for (int k = 0; k < STOPS.length; k++) {
      double d = STOPS[k], C0 = 0, C1 = 0, C2 = 0, A = 0;
      for (int i = 0; i < LAYER.length; i++) { double[] L = LAYER[i]; double w = i == 0 ? 1 : sm(L[0] * 0.3, L[0] * 1.7, d), a = L[4] / 255.0 * w; C0 = L[1] * a + C0 * (1 - a); C1 = L[2] * a + C1 * (1 - a); C2 = L[3] * a + C2 * (1 - a); A = a + A * (1 - a); }
      out[k] = new double[] { C0 / Math.max(1e-6, A), C1 / Math.max(1e-6, A), C2 / Math.max(1e-6, A), A * 255 };
    }
    return STOP_COL = out;
  }
  static void border(Batch2 b, double[] xs, double[] ys, double basal, double r, double g, double bl, double a) {
    int n = xs.length; double[] up = new double[n], dn = new double[n];
    for (int i = 0; i < n; i++) { int i0 = Math.max(0, i - 1), i1 = Math.min(n - 1, i + 1); double sl = Math.abs(ys[i1] - ys[i0]) / Math.max(1e-6, xs[i1] - xs[i0]); double h = (basal + sl * basal * 1.2) / 2; up[i] = ys[i] - h; dn[i] = ys[i] + h; }
    b.strip(xs, up, dn, r, g, bl, a);
  }
  /** camX = view centre, viewW = view width in world px, zoom = screen px per world px */
  /** the surface of the last frame drawn: x and y per column (world units), for things that must follow the waterline */
  public static double[] SX, SY;
  /** the tide the ground shader draws the sea by (world units, + = high): set by the scene that draws land (the port) */
  public static double LEVEL;
  public static void draw(Batch2 B, Batch2 F, Water W, double camX, double viewW, double zoom, double t) {
    B.clear(); F.clear();
    double halfW = viewW / 2 + 60, st = COL_W * Math.max(1, Math.round(0.5 / zoom)), x0 = Math.floor((camX - halfW) / st) * st; int n = (int) Math.ceil((2 * halfW) / st) + 2;
    double[] xs = new double[n], ys = new double[n], yb = new double[n], ym = new double[n];
    for (int i = 0; i < n; i++) { double x = x0 + i * st; xs[i] = x; ys[i] = W.surfaceY(x); yb[i] = W.baseWave(x * 0.7 + 400) - 16 + 4 * Math.sin(x * 0.017 + t * 0.9); ym[i] = W.baseWave(x * 0.85 + 180) - 8 + 3 * Math.sin(x * 0.023 - t * 0.7 + 1.3); }
    SX = xs; SY = ys;
    double wpp = 1.5 / Math.max(0.05, zoom), bot = WATER_BOTTOM;
    B.below(xs, yb, 0, bot, 128, 196, 238, 130); border(B, xs, yb, wpp, 255, 255, 255, 150);
    B.below(xs, ym, 0, bot, 70, 150, 222, 110); border(B, xs, ym, wpp, 255, 255, 255, 190);
    if (SMOOTH) F.belowGradient(xs, ys, STOPS, stopColours(), bot);
    else { F.below(xs, ys, 0, bot, 62, 146, 220, 205); F.below(xs, ys, 60, bot, 26, 84, 152, 120); F.below(xs, ys, 170, bot, 10, 44, 100, 130); F.below(xs, ys, 450, bot, 6, 30, 78, 120);
      F.below(xs, ys, 1100, bot, 4, 20, 56, 140); F.below(xs, ys, 2600, bot, 2, 12, 38, 170); F.below(xs, ys, 5200, bot, 1, 6, 22, 200); }
    border(F, xs, ys, wpp, 255, 255, 255, 255);
  }
}
