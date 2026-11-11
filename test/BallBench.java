import cp.*; import java.util.*;
/** cost of the drag solver: BallBench */
public class BallBench { public static void main(String[] a) {
  double[][] cases = { { 0.0004, 3500, 5, 45, 1200, 0 }, { 0.0004, 3500, 5, 45, 2500, 100 }, { 0.0004, 3500, 5, 45, 6000, 0 }, { 0.0004, 3500, 5, 45, 9000, -200 }, { 0.0004, 3500, 5, 45, 20000, 0 }, { 0.001, 2500, 5, 45, 3000, 300 } };
  for (double[] c : cases) { long best = Long.MAX_VALUE; double[] r = null; for (int k = 0; k < 20; k++) { long t0 = System.nanoTime(); r = Ballistics.dragSolve(c[0], c[1], c[2], c[3], c[4], c[5]); best = Math.min(best, System.nanoTime() - t0); }
    System.out.printf("ddx %.0f up %.0f: %s, %.2f ms%n", c[4], c[5], r == null ? "no solution" : String.format("v %.0f ang %.1f", r[1], Math.toDegrees(r[0])), best / 1e6); } } }
