import cp.*; import java.util.*;
/** two hull pieces side by side: an opening on their shared line erases the boundary on both sides */
public class OpenSeg {
  static int cnt(List<Block> bs) { int n = 0; for (Body.ExpPart e : Body.expand(bs)) if (e.inner != null) for (boolean q : e.inner) if (q) n++; return n; }
  static Block rect(double x0, double y0, double x1, double y1) { Block b = new Block(); b.pts = new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }; return b; }
  public static void main(String[] a) {
    Block A = rect(0, 0, 100, 100), B = rect(100, 0, 200, 100); List<Block> bs = Arrays.asList(A, B); int base = cnt(bs);
    A.open = new double[][] { { 1, 0.25, 0.75 } };   // edge 1 of A is its right side x=100
    int with = cnt(bs); System.out.println("inner edges " + base + " -> " + with);
    System.out.println(with > base ? "ok   boundary erased" : "FAIL");
    // the stretch is exactly 50 px on each side: 2 edges (one per piece) more than before
    System.out.println(with - base >= 2 ? "ok   both pieces lose the border" : "FAIL one side only");
  }
}
