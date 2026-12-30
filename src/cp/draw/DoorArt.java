package cp.draw;

import cp.*;

/** the crew doors between layers, drawn in six styles with real wood grain and metal (never flat colour) */
public final class DoorArt {
  private DoorArt() {}
  public static final String[] NAMES = { "Plank door", "Arched door", "Low hatch", "Double door", "Iron door", "Open doorway" };
  /** height of a door of this style as a share of the standard doorway */
  public static double height(int kind) { return kind == 2 ? 0.55 : 1; }
  static int wood() { return Timbers.OAK; }
  static int metal() { return Art.METAL_TEX + Timbers.TIMBER_COUNT; }
  static void tex(Painter dr, double[][] P, int tex, double[] fallback, double k, double a, double[] m, Gfx.Tf tf) { if (!Gfx.texPoly(dr, P, tex, null, k, a, m, tf)) Gfx.poly(dr, P, new double[] { fallback[0] * k, fallback[1] * k, fallback[2] * k }, a, tf); }
  static double[][] rect(double x0, double y0, double x1, double y1) { return new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }; }
  /** a rounded-top leaf */
  static double[][] arch(double x0, double x1, double top, double foot, int seg) {
    double cx = (x0 + x1) / 2, r = (x1 - x0) / 2; java.util.ArrayList<double[]> p = new java.util.ArrayList<>(); p.add(new double[] { x0, foot }); p.add(new double[] { x0, top + r });
    for (int i = 1; i < seg; i++) { double t = Math.PI * i / seg; p.add(new double[] { cx - r * Math.cos(t), top + r - r * Math.sin(t) }); } p.add(new double[] { x1, top + r }); p.add(new double[] { x1, foot }); return p.toArray(new double[0][]);
  }
  /** x, y = the middle of the foot; w in metres */
  public static void draw(Painter dr, double x, double y, double w, int kind, Gfx.Tf tf, double a) {
    double wp = Math.max(8, w * Data.PX_PER_M), h = Design.LDoor.H * height(kind), x0 = x - wp / 2, x1 = x + wp / 2, top = y - h, f = 2.2;
    double[] wd = { 150, 106, 64 }, dk = { 58, 38, 22 }, fe = { 120, 120, 128 }; double[] pl = { 0, 0.5, -0.5, 0, x0, top }, pm = { 0.5, 0, 0, 0.5, x0, top };
    if (kind == 5) {                                                  // open doorway: a dark gap in a wooden frame
      tex(dr, rect(x0 - f, top - f, x1 + f, y), wood(), dk, 0.7, a, pm, tf); Gfx.poly(dr, rect(x0, top, x1, y), new double[] { 14, 12, 12 }, a, tf);
      Gfx.poly(dr, new double[][] { { x0, top }, { x1, top }, { x1 - 2, top + 5 }, { x0 + 2, top + 5 } }, new double[] { 40, 28, 18 }, a * 0.6, tf); return; }
    if (kind == 1) {                                                  // arched door
      tex(dr, arch(x0 - f, x1 + f, top - f, y, 10), wood(), dk, 0.6, a, pm, tf); tex(dr, arch(x0, x1, top, y, 10), wood(), wd, 1.0, a, pl, tf);
      for (int i = 1; i < 4; i++) Gfx.line(dr, x0 + wp * i / 4, top + wp / 2, x0 + wp * i / 4, y, 0.7, new double[] { 70, 46, 26 }, a, tf);
      for (int j = 0; j < 2; j++) { double yy = top + wp / 2 + (y - top - wp / 2) * (0.25 + 0.5 * j); tex(dr, rect(x0, yy - 1.4, x1, yy + 1.4), metal(), fe, 0.8, a, pm, tf); for (int i = 0; i < 4; i++) Gfx.poly(dr, rect(x0 + wp * (i + 0.5) / 4 - 0.7, yy - 0.7, x0 + wp * (i + 0.5) / 4 + 0.7, yy + 0.7), new double[] { 190, 190, 196 }, a, tf); }
      Gfx.poly(dr, rect(x1 - 4, y - h * 0.45, x1 - 2, y - h * 0.40), new double[] { 214, 176, 80 }, a, tf); return; }
    if (kind == 4) {                                                  // iron door: riveted plates and a bar
      tex(dr, rect(x0 - f, top - f, x1 + f, y), metal(), fe, 0.55, a, pm, tf); tex(dr, rect(x0, top, x1, y), metal(), fe, 1.0, a, pm, tf);
      for (int j = 1; j < 3; j++) Gfx.line(dr, x0, top + h * j / 3, x1, top + h * j / 3, 0.8, new double[] { 40, 40, 46 }, a, tf);
      for (int i = 0; i < 2; i++) for (int j = 0; j < 4; j++) Gfx.poly(dr, rect(x0 + 2 + i * (wp - 5) - 0.5, top + 3 + j * (h - 8) / 3 - 0.5, x0 + 2 + i * (wp - 5) + 0.5, top + 3 + j * (h - 8) / 3 + 0.5), new double[] { 200, 200, 206 }, a, tf);
      tex(dr, rect(x0 + wp * 0.62, y - h * 0.5 - 1, x1 - 1, y - h * 0.5 + 1), metal(), fe, 1.2, a, pm, tf); return; }
    if (kind == 3) {                                                  // double door: two leaves, a seam in the middle
      tex(dr, rect(x0 - f, top - f, x1 + f, y), wood(), dk, 0.6, a, pm, tf); double mid = x;
      tex(dr, rect(x0, top, mid - 0.4, y), wood(), wd, 1.0, a, pl, tf); tex(dr, rect(mid + 0.4, top, x1, y), wood(), wd, 1.0, a, pl, tf);
      for (int s = -1; s <= 1; s += 2) { double cx = mid + s * wp * 0.25; Gfx.line(dr, cx, top, cx, y, 0.6, new double[] { 70, 46, 26 }, a, tf); tex(dr, rect(mid + s * 1.2 - 0.6, y - h * 0.5 - 2, mid + s * 1.2 + 0.6, y - h * 0.5 + 2), metal(), fe, 1.2, a, pm, tf); }
      for (int j = 0; j < 2; j++) { double yy = top + h * (0.22 + 0.5 * j); tex(dr, rect(x0, yy - 1.2, x1, yy + 1.2), metal(), fe, 0.8, a, pm, tf); } return; }
    // plank door (0) and low hatch (2)
    tex(dr, rect(x0 - f, top - f, x1 + f, y), wood(), dk, 0.6, a, pm, tf); tex(dr, rect(x0, top, x1, y), wood(), wd, 1.0, a, pl, tf);
    int np = Math.max(2, (int) Math.round(wp / 5)); for (int i = 1; i < np; i++) Gfx.line(dr, x0 + wp * i / np, top, x0 + wp * i / np, y, 0.6, new double[] { 70, 46, 26 }, a, tf);
    if (kind == 2) { tex(dr, rect(x0, top + 2, x1, top + 4.5), metal(), fe, 0.8, a, pm, tf); tex(dr, rect(x0, y - 4.5, x1, y - 2), metal(), fe, 0.8, a, pm, tf);
      double[] c = { 40, 40, 46 }; Gfx.line(dr, x - 2, top + h * 0.5, x + 2, top + h * 0.5, 1.2, c, a, tf); Gfx.line(dr, x, top + h * 0.5 - 2, x, top + h * 0.5 + 2, 1.2, c, a, tf); return; }
    for (int j = 0; j < 2; j++) { double yy = top + h * (0.2 + 0.55 * j); tex(dr, rect(x0, yy - 1.5, x1, yy + 1.5), metal(), fe, 0.8, a, pm, tf); }
    Gfx.poly(dr, rect(x1 - 4, y - h * 0.45, x1 - 2, y - h * 0.40), new double[] { 214, 176, 80 }, a, tf);
  }
}
