package cp;

/** The game's random numbers. Seed it in tests to make runs repeatable (mulberry32, the same generator the JS reference tests install over Math.random). */
public final class Rng {
  private static java.util.SplittableRandom r = new java.util.SplittableRandom();
  private static boolean m32; private static int state;
  public static void seed(long s) { r = new java.util.SplittableRandom(s); m32 = false; }
  /** same stream as: mulberry32(a) in JS */
  public static void seedM32(int a) { state = a; m32 = true; }
  public static long count;
  public static double random() {
    count++;
    if (!m32) return r.nextDouble();
    state += 0x6D2B79F5; int t = state; t = (t ^ (t >>> 15)) * (1 | t); t = (t + ((t ^ (t >>> 7)) * (61 | t))) ^ t; return ((t ^ (t >>> 14)) & 0xffffffffL) / 4294967296.0;
  }
}
