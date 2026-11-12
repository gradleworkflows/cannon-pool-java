package cp.draw;

import cp.*;
import java.util.*;

/** Point lights: a cannon flash, a fire, an explosion, a window at night. A light is a soft warm glow (a fan whose alpha falls to zero at its edge), drawn additively over the picture.
 *  At most MAX are drawn (the strongest newest ones), so the cost has a fixed ceiling. */
public final class Lights {
  public static boolean ON = true; public static final int MAX = 8;
  static final class L { double x, y, r, i, cr, cg, cb, life; }
  final ArrayList<L> list = new ArrayList<>();
  public void add(double x, double y, double r, double i, double cr, double cg, double cb, double life) {
    if (!ON) return; L l = new L(); l.x = x; l.y = y; l.r = r; l.i = i; l.cr = cr; l.cg = cg; l.cb = cb; l.life = life; list.add(l); if (list.size() > 64) list.remove(0);
  }
  public int count() { return list.size(); }
  /** how dark it is: 0 in full daylight, 1 at night */
  public static double dark(double hour) { return 1 - Math.min(1, SkyState.at(hour).sunV); }
  /** ages the lights; draws the newest MAX into out. dark: see dark() */
  public void draw(Batch2 out, double dt, double dark) {
    for (int k = list.size() - 1; k >= 0; k--) { L l = list.get(k); l.life -= dt; if (l.life <= 0) list.remove(k); }
    double f = 0.3 + 0.7 * dark; int from = Math.max(0, list.size() - MAX);
    for (int k = from; k < list.size(); k++) { L l = list.get(k); double fade = Math.min(1, l.life / 0.12); glow(out, l.x, l.y, l.r, l.cr, l.cg, l.cb, l.i * f * fade); }
  }
  /** a round glow: centre alpha a (0..1), zero at the rim */
  public static void glow(Batch2 out, double x, double y, double r, double cr, double cg, double cb, double a) {
    if (a <= 0.01) return; int n = 14; double[] av = new double[n]; double[][] P = new double[n][];
    for (int i = 0; i < n; i++) { double t = i * 2 * Math.PI / n; P[i] = new double[] { x + Math.cos(t) * r, y + Math.sin(t) * r }; }
    out.fanSoft(P, cr, cg, cb, 255 * a * 0.55, av);
  }
}
