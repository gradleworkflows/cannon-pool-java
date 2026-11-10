import cp.*; import cp.draw.*; import cp.Design.*; import java.util.*;
/** beds / hammocks / furniture drawn under a tilted hull frame must land on the hull-frame corners:  BedTilt */
public class BedTilt {
  public static void main(String[] a) {
    Art.load("res/art"); int fails = 0;
    double ang = 0.5, c = Math.cos(ang), s = Math.sin(ang);
    Gfx.Tf tf = (x, y) -> new double[] { 400 + x * c - y * s, 300 + x * s + y * c };
    for (int hammock = 0; hammock < 2; hammock++) {
      Bed b = new Bed(); b.x = 50; b.y = 20; b.hammock = hammock == 1;
      final List<double[][]> quads = new ArrayList<>(); final List<double[]> ms = new ArrayList<>();
      Painter p = new Painter() { public void fill(double[][] P, double r, double g, double bb, double al) {} public void tex(double[][] P, String k, double r, double g, double bb, double al, double[] m) { if (k.startsWith("obj:")) { quads.add(P); ms.add(m); } } };
      GfxInside.beds(p, Arrays.asList(b), tf, 255, null, null);
      if (quads.isEmpty()) { System.out.println("skip (no art) hammock=" + b.hammock); continue; }
      double[][] P = quads.get(0); double[] m = ms.get(0);
      double w = b.hammock ? Nav.HAM_W : Nav.BED_W, x0 = b.x - w / 2; double[] want = tf.at(x0, b.hammock ? b.y - Nav.HAM_H + 2 : b.y - Nav.BED_H);
      boolean ok = Math.hypot(P[0][0] - want[0], P[0][1] - want[1]) < 1e-6 && Math.abs(Math.hypot(P[1][0] - P[0][0], P[1][1] - P[0][1]) - w) < 1e-6 && Math.abs(Math.atan2(P[1][1] - P[0][1], P[1][0] - P[0][0]) - ang) < 1e-9 && Math.abs(Math.atan2(m[1], m[0]) - ang) < 1e-9;
      System.out.println((ok ? "ok   " : "FAIL ") + (b.hammock ? "hammock" : "bunk") + " follows the tilt"); if (!ok) fails++;
    }
    System.out.println(fails == 0 ? "ALL OK" : "FAILED");
  }
}
