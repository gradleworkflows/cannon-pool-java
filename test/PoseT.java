package cp;
/** prints the ragdoll's joint bend signs for the resting pose */
public class PoseT {
  static double cr(double[][] P, int a, int b, int c) { double ux = P[b][0] - P[a][0], uy = P[b][1] - P[a][1], vx = P[c][0] - P[b][0], vy = P[c][1] - P[b][1]; return (ux * vy - uy * vx) / Math.hypot(ux, uy); }
  public static void main(String[] a) throws Exception {
    cp.draw.Art.load("res/art"); String id = cp.draw.RagSprite.id(0, false); double[] dm = cp.draw.RagSprite.dims(id);
    double[][] P = cp.draw.CrewRig.points(new double[12], 0, dm); String[] n = { "HEAD", "NECK", "PEL", "ELA", "HNA", "ELB", "HNB", "KNA", "FTA", "KNB", "FTB" };
    for (int i = 0; i < 11; i++) System.out.printf("%s (%.1f, %.1f)%n", n[i], P[i][0], P[i][1]);
    System.out.printf("knee A cr %.2f  knee B cr %.2f  elbow A cr %.2f elbow B cr %.2f%n", cr(P, 2, 7, 8), cr(P, 2, 9, 10), cr(P, 1, 3, 4), cr(P, 1, 5, 6));
  }
}
