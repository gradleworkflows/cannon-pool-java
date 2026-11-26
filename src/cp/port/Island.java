package cp.port;

import java.util.*;

/** An island as one shared 3D terrain H(x, z), cut into 2D layers: one step in z is one footstep. Layer hz is the harbour strip exactly as PortGen makes it (pier, town, shops),
 *  so every existing port keeps working; the layers in front of it are the foreshore, the ones behind it climb inland. Heights are pixels above the sea, like PortGen.h. */
public final class Island {
  public final PortGen g; public final int L, hz; final long seed;
  private double[][] cache; private int cacheLen = -1; private final HashMap<Integer, ArrayList<PortGen.Prop>> propCache = new HashMap<>();
  public Island(PortGen g) {
    this.g = g; seed = g.d.seed * 977 + 13; L = 20 + (int) (PortGen.hash(seed, 1) * 21); hz = Math.max(5, L / 4); cache = new double[L][];
  }
  /** the cached layers go stale when the harbour strip is dredged or extended */
  public void reset() { cache = new double[L][]; cacheLen = -1; propCache.clear(); }
  static double lat(long s, int ix, int iz) { return PortGen.hash(s, ix * 7919L + iz * 104729L) * 2 - 1; }
  /** smooth 2D value noise (-1..1): about 250 px across, 4 footsteps deep */
  static double noise2(long s, double x, double z) {
    double fx = x / 250, fz = z / 6; int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz); double u = PortGen.ss(fx - ix), v = PortGen.ss(fz - iz);
    double a = lat(s, ix, iz) * (1 - u) + lat(s, ix + 1, iz) * u, b = lat(s, ix, iz + 1) * (1 - u) + lat(s, ix + 1, iz + 1) * u; return a * (1 - v) + b * v;
  }
  /** the ground heights of layer z, one per PortGen.STEP, same length as the harbour strip */
  public double[] layer(int z) {
    z = Math.max(0, Math.min(L - 1, z)); if (z == hz) return g.h;
    if (cacheLen != g.h.length) { cache = new double[L][]; cacheLen = g.h.length; propCache.clear(); }
    double[] a = cache[z]; if (a != null) return a;
    a = new double[g.h.length]; int dz = z - hz; double adz = Math.abs(dz), edge = PortGen.ss(z / (double) hz) * PortGen.ss((L - 1 - z) / (0.7 * (L - 1 - hz)));
    for (int i = 0; i < a.length; i++) {
      double x = i * PortGen.STEP, base = g.h[i], landW = PortGen.ss((base + 20) / 40), h = base;
      h += landW * 20 * noise2(seed, x, z) * Math.min(1, adz / 2);                                                   // the ground wanders from one footstep to the next
      if (dz > 0) h += landW * 0.9 * (g.d.hills + 30) * PortGen.ss(dz / (L * 0.45));                                  // inland the land climbs
      double sea = -(70 + 18 * PortGen.fbm(g.d.seed + 9, x * 0.004));
      a[i] = h * (edge + (1 - edge) * (1 - landW)) + sea * (1 - edge) * landW;
    }
    return cache[z] = a;
  }
  public double height(double x, int z) { double[] h = layer(z); double t = Math.max(0, Math.min(h.length - 1.001, x / PortGen.STEP)); int i = (int) t; double f = t - i; return h[i] * (1 - f) + h[i + 1] * f; }
  /** where feet can stand: the harbour layer has the pier boards, every other layer only the ground */
  public double walk(double x, int z) { return z == hz ? g.walk(x) : height(x, z); }
  /** trees, rocks and bushes of a layer other than the harbour (those of the harbour are PortGen.props) */
  public List<PortGen.Prop> props(int z) {
    if (z == hz) return g.props; layer(z); ArrayList<PortGen.Prop> l = propCache.get(z); if (l != null) return l; l = new ArrayList<>(); propCache.put(z, l);
    long s = seed * 31 + z * 131L; int k = 0; ArrayList<String> trees = new ArrayList<>(Arrays.asList(g.d.trees));
    for (double x = g.leftShore - 60; x < g.rightShore + 60; x += (60 + PortGen.hash(s, k++) * 150) / Math.max(0.2, g.d.treeDensity)) {
      double h = height(x, z); if (h < 24) continue; boolean tree = !trees.isEmpty() && PortGen.hash(s, k++) < 0.7;
      PortGen.Prop p = new PortGen.Prop(); p.key = tree ? trees.get((int) (PortGen.hash(s, k++) * trees.size())) : (PortGen.hash(s, k++) < 0.5 ? "P_bush_round" : "P_rock_grey_med");
      p.x = x; p.h = h; p.flip = PortGen.hash(s, k++) < 0.5; p.tint = 0.88 + 0.16 * PortGen.hash(s, k++); l.add(p);
    }
    return l;
  }
}
