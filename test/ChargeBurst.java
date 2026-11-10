import cp.*;
public class ChargeBurst { public static void main(String[] a) { double r = 1.4; for (double q : new double[] { 1, 0.8, 0.6, 0.3 }) System.out.printf("ratio %.1f charge level %.1f -> burst %.3f%n", r, q, Forge.burstP(r * q * q)); System.out.println(Forge.burstP(1.4) > 0.3 && Forge.burstP(1.4 * 0.36) == 0 ? "ALL OK" : "FAIL"); } }
