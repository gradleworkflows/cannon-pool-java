package cp.draw;

/** Draws whatever it is given as a cast shadow on the ground: every polygon and picture goes through one affine map that lays the figure down on the ground, away from the light, and is tinted shadow-dark.
 *  So the shadow is the real pose (the stride, the raised arm, the weapon), not a stand-in shape. The map, with h = height above the feet (fy - y):
 *    X = x + k*h             the light's slant: k = cot(elevation) toward the side away from the sun
 *    Y = fy - c*h + s*(X-x0)  c squashes the height into the ground's depth, s follows the slope of the ground
 *  A single picture does not overlap itself, so a translucent shadow stays even. */
public final class ShadowPainter implements Painter {
  final Painter out; final double a11, a12, t1, a21, a22, t2, r, g, b, alpha;
  public ShadowPainter(Painter out, double x0, double fy, double k, double c, double s, double r, double g, double b, double alpha) {
    this.out = out; a11 = 1; a12 = -k; t1 = k * fy; a21 = s; a22 = c + s * -k; t2 = (1 - c) * fy + s * (t1 - x0); this.r = r; this.g = g; this.b = b; this.alpha = alpha; }
  double[] pt(double[] p) { return new double[] { a11 * p[0] + a12 * p[1] + t1, a21 * p[0] + a22 * p[1] + t2 }; }
  double[][] poly(double[][] P) { double[][] Q = new double[P.length][]; for (int i = 0; i < P.length; i++) Q[i] = pt(P[i]); return Q; }
  double[] mat(double[] m) { return new double[] { a11 * m[0] + a12 * m[1], a21 * m[0] + a22 * m[1], a11 * m[2] + a12 * m[3], a21 * m[2] + a22 * m[3], a11 * m[4] + a12 * m[5] + t1, a21 * m[4] + a22 * m[5] + t2 }; }
  @Override public void fill(double[][] P, double r0, double g0, double b0, double a0) { out.fill(poly(P), r, g, b, a0 / 255 * alpha); }
  @Override public void tex(double[][] P, String key, double r0, double g0, double b0, double a0, double[] m) { out.tex(poly(P), key, r, g, b, a0 / 255 * alpha, mat(m)); }
}
