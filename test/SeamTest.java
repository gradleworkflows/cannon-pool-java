import cp.*; import java.util.*;
/** two hull pieces of different material touching: the seam is no rim, a bunk bed may stand across it */
public class SeamTest {
  static Block rect(String mat, double x0, double y0, double x1, double y1) { Block b = new Block(); b.mat = mat; b.pts = new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }; return b; }
  public static void main(String[] a) {
    Design d = new Design(); d.blocks.add(rect("oak", 0, 0, 100, 100)); d.blocks.add(rect("iron", 100, 0, 200, 100));
    double r = Nav.rimDist(d, 100, 50); System.out.println("rim distance on the seam " + r);
    System.out.println(r > 40 ? "ok   the seam is not a rim" : "FAIL the seam still counts as rim");
    double rc = Nav.rimDist(d, 100, 3); System.out.println(Math.abs(rc - 3) < 0.5 ? "ok   the outer wall still is (" + rc + ")" : "FAIL outer rim lost " + rc);
  }
}
