package cp.yard;

import cp.app.Ui;
import java.util.function.DoubleUnaryOperator;

/** The side view as a reference in the other cut screens: the whole ship (hull and every structure) as one solid silhouette. */
final class SideRef {
  private SideRef() {}
  static void silhouette(Ui ui, Yard y, DoubleUnaryOperator fx, DoubleUnaryOperator fy) {
    double[] fill = { 70, 96, 130 }, edge = { 215, 230, 248 };
    for (int pass = 0; pass < 2; pass++) for (cp.Block b : y.td.blocks) {
      double[][] q = new double[b.pts.length][]; for (int i = 0; i < q.length; i++) q[i] = new double[] { fx.applyAsDouble(b.pts[i][0]), fy.applyAsDouble(b.pts[i][1]) };
      if (pass == 0) ui.rects.fill(q, fill[0], fill[1], fill[2], 255);
      else for (int i = 0; i < q.length; i++) { double[] u = q[i], v = q[(i + 1) % q.length]; ui.line(u[0], u[1], v[0], v[1], 1.4, edge, 230); } }
  }
}
