package cp.draw;

import cp.Flotsam;
import java.util.List;

/** the floating barrels and crates: small painted wooden shapes that bob on the surface */
public final class FlotsamDraw {
  private FlotsamDraw() {}
  static double[] r(Flotsam f, double s, double px, double py) { double c = Math.cos(f.ang), n = Math.sin(f.ang); return new double[] { f.x + (px * c - py * n) * s, f.y + (px * n + py * c) * s }; }
  static double[][] q(Flotsam f, double s, double[]... p) { double[][] o = new double[p.length][]; for (int i = 0; i < p.length; i++) o[i] = r(f, s, p[i][0], p[i][1]); return o; }
  public static void draw(Painter dr, List<Flotsam> list) {
    for (Flotsam f : list) { double a = f.age > Flotsam.LIFE - 8 ? Math.max(0, (Flotsam.LIFE - f.age) / 8) * 255 : 255, s = 1.4;
      String key = f.crate ? "port:P_crate" : "port:P_barrel";
      if (Art.has(key)) {                                              // the dock crate and barrel pictures (ports art: P_crate, P_barrel), sat low in the water
        Art.Tex T = Art.tex(key); double w = f.crate ? 18 : 13, h = w * T.h / T.w, k = w / T.w, c = Math.cos(f.ang), n = Math.sin(f.ang), cy = f.y - h * 0.36;
        double ox = f.x - (c * w / 2 - n * h / 2), oy = cy - (n * w / 2 + c * h / 2);
        double[][] P = { { ox, oy }, { ox + c * w, oy + n * w }, { ox + c * w - n * h, oy + n * w + c * h }, { ox - n * h, oy + c * h } };
        dr.tex(P, key, 255, 255, 255, a, new double[] { c * k, n * k, -n * k, c * k, ox, oy }); continue;
      }
      if (!f.crate) {                                               // a barrel: bulged staves, two iron hoops
        dr.fill(q(f, s, new double[] { -4.6, -6 }, new double[] { 4.6, -6 }, new double[] { 5.6, -2 }, new double[] { 5.6, 2 }, new double[] { 4.6, 6 }, new double[] { -4.6, 6 }, new double[] { -5.6, 2 }, new double[] { -5.6, -2 }), 124, 80, 40, a);
        dr.fill(q(f, s, new double[] { -4.6, -6 }, new double[] { -1.2, -6 }, new double[] { -1.2, 6 }, new double[] { -4.6, 6 }, new double[] { -5.6, 2 }, new double[] { -5.6, -2 }), 164, 112, 58, a * 0.9);
        dr.fill(q(f, s, new double[] { 2.2, -6 }, new double[] { 4.6, -6 }, new double[] { 5.6, -2 }, new double[] { 5.6, 2 }, new double[] { 4.6, 6 }, new double[] { 2.2, 6 }), 86, 54, 28, a * 0.85);
        for (double hy : new double[] { -3.4, 3.4 }) dr.fill(q(f, s, new double[] { -5.4, hy - 0.7 }, new double[] { 5.4, hy - 0.7 }, new double[] { 5.4, hy + 0.7 }, new double[] { -5.4, hy + 0.7 }), 88, 84, 80, a);
        dr.fill(q(f, s, new double[] { -4, -6.6 }, new double[] { 4, -6.6 }, new double[] { 4, -5.6 }, new double[] { -4, -5.6 }), 190, 150, 96, a * 0.8);
      } else {                                                      // a crate: planks, a brace, nails
        dr.fill(q(f, s, new double[] { -7, -5.5 }, new double[] { 7, -5.5 }, new double[] { 7, 5.5 }, new double[] { -7, 5.5 }), 148, 106, 58, a);
        dr.fill(q(f, s, new double[] { -7, -5.5 }, new double[] { 7, -5.5 }, new double[] { 7, -3.4 }, new double[] { -7, -3.4 }), 184, 140, 82, a * 0.85);
        for (double py : new double[] { -1.6, 1.8 }) dr.fill(q(f, s, new double[] { -7, py - 0.35 }, new double[] { 7, py - 0.35 }, new double[] { 7, py + 0.35 }, new double[] { -7, py + 0.35 }), 92, 62, 32, a);
        dr.fill(q(f, s, new double[] { -6.4, -5.2 }, new double[] { -5, -5.6 }, new double[] { 6.4, 5.2 }, new double[] { 5, 5.6 }), 112, 76, 40, a);
        dr.fill(q(f, s, new double[] { 3.5, 2.5 }, new double[] { 7, 2.5 }, new double[] { 7, 5.5 }, new double[] { 3.5, 5.5 }), 90, 60, 30, a * 0.5);
        for (double[] n : new double[][] { { -6, -4.6 }, { 6, -4.6 }, { -6, 4.6 }, { 6, 4.6 } }) dr.fill(q(f, s, new double[] { n[0] - 0.5, n[1] - 0.5 }, new double[] { n[0] + 0.5, n[1] - 0.5 }, new double[] { n[0] + 0.5, n[1] + 0.5 }, new double[] { n[0] - 0.5, n[1] + 0.5 }), 200, 196, 186, a);
      } }
  }
}
