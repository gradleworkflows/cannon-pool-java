package cp.draw;

/** a Painter that only lets through what falls inside one convex window (screen space): what is behind a hole in a wall shows through the hole only */
public final class ClipPainter implements Painter {
  final Painter to; final double[][] win;
  public ClipPainter(Painter to, double[][] win) { this.to = to; this.win = win; }
  double[][] cut(double[][] P) { double[][] r = Gfx.clipConvex(P, win); return r.length >= 3 ? r : null; }
  public void fill(double[][] P, double r, double g, double b, double a) { double[][] c = cut(P); if (c != null) to.fill(c, r, g, b, a); }
  public void tex(double[][] P, String key, double r, double g, double b, double a, double[] m) { double[][] c = cut(P); if (c != null) to.tex(c, key, r, g, b, a, m); }
}
