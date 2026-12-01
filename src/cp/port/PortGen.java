package cp.port;

import java.util.*;

/** Makes the island of a PortDef: the ground height every STEP pixels (beach, hills, a flat town stretch, a cliff, seabed), flat plots under the buildings, and the trees, rocks, bushes and
 *  barrels scattered over it. Pure data, no drawing: the same definition always gives the same island. Heights are pixels above the sea (negative = seabed). */
public final class PortGen {
  public static final double STEP = 8, PIER_H = 44;   // the boards stand above the highest wave crest (about 27 px on screen at the harbour zoom)
  public static final class Prop { public String key; public double x, h, y; public boolean flip, front, onDock; public double tint = 1; }
  public final PortDef d; public double[] h; public final ArrayList<Prop> props = new ArrayList<>(); public double leftShore, rightShore;

  public static double hash(long seed, long i) { long z = seed * 0x9E3779B97F4A7C15L + i * 0xBF58476D1CE4E5B9L + 0x94D049BB133111EBL; z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L; z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL; z ^= z >>> 31; return (z >>> 11) / (double) (1L << 53); }
  public static double ss(double t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
  /** smooth value noise in -1..1 */
  public static double noise(long seed, double x) { long i = (long) Math.floor(x); double f = x - i, u = f * f * (3 - 2 * f); return (hash(seed, i) * (1 - u) + hash(seed, i + 1) * u) * 2 - 1; }
  public static double fbm(long seed, double x) { return noise(seed, x) * 0.6 + noise(seed + 17, x * 2.3) * 0.28 + noise(seed + 41, x * 5.1) * 0.12; }

  public PortGen(PortDef d) {
    this.d = d; int n = (int) (d.width / STEP) + 2; h = new double[n];
    for (int i = 0; i < n; i++) {
      double x = i * STEP, xo = x - d.origin, a = ss((x - d.shoreL) / 460 + 0.5), b = ss((d.shoreR - x) / (d.seaRight ? 420 : 200) + 0.5), env = a * b, cAt = Double.isNaN(d.cliffAt) ? d.shoreR - 900 : d.cliffAt;
      double town = ss((x - d.townL) / 160) * ss((d.townR - x) / 160), land = d.base + d.hills * fbm(d.seed, xo * 0.0021) * (1 - 0.85 * town) + 12 * fbm(d.seed + 5, xo * 0.011) * (1 - town) + d.cliff * ss((x - cAt) / 600) * (Double.isNaN(d.cliffEnd) ? 1 : 1 - ss((x - d.cliffEnd) / 300));   // cliffEnd: the rise comes down again after it, so a street can run on level ground to the pier
      if (d.mount > 0) land += d.mount * ss(-xo / 3000) * (0.5 + 0.5 * fbm(d.seed + 77, xo * 0.00009));        // low hills in the wild country west of the town
      if (d.cape > 0) { double cp = ss((x - d.capeX) / d.cape); land = land * (1 - cp) + PIER_H * cp; }               // the headland falls to a beach
      h[i] = env * land - (1 - env) * (70 + 18 * fbm(d.seed + 9, x * 0.004));
    }
    double[] lv = new double[d.buildings.size()]; int q = 0;
    for (PortDef.Bld b : d.buildings) lv[q++] = flatten(b.x - b.w / 2, b.x + b.w / 2, b.level);
    q = 0; for (PortDef.Bld b : d.buildings) { double lvl = lv[q++]; for (int i = 0; i < h.length; i++) { double x = i * STEP; if (x >= b.x - b.w / 2 && x <= b.x + b.w / 2) h[i] = lvl; } }   // neighbours' slopes never tilt a floor
    if (d.quay > 0 && d.seaRight) { double qs = d.dockX - 55, qe = d.dockX + d.quay;       // the stone quay: level with the boards, a sheer face into the water
      for (int i = 0; i < h.length; i++) { double x = i * STEP; if (x < qs || x > qe + 40) continue; if (x <= qe) { double w = ss((x - qs) / 55); h[i] = h[i] * (1 - w) + PIER_H * w; } else { double w = ss((x - qe) / 40); h[i] = PIER_H * (1 - w) + Math.min(h[i], -30) * w; } } }
    leftShore = shore(true); rightShore = shore(false);
    scatter();
  }
  /** more sea bed to the right, so a long hull and the view beside it never run off the end of the island */
  public void extend(double toX) {
    int n = (int) (toX / STEP) + 2; if (n <= h.length) return; int o = h.length; h = Arrays.copyOf(h, n);
    for (int i = o; i < n; i++) h[i] = -(70 + 18 * fbm(d.seed + 9, i * STEP * 0.004));
  }
  /** a berth for a big keel: the sea bed west of the pier end is dredged to `depth` below the sea and rises back to its natural height under the pier (the shore is left alone) */
  public void dredge(double fromX, double depth) {
    for (int i = 0; i < h.length; i++) { double x = i * STEP; if (h[i] > 0) continue; double w;
      if (d.seaRight) { if (x < fromX - 520) continue; w = x >= fromX ? 1 : 1 - ss((fromX - x) / 520); } else { if (x > fromX + 320) continue; w = x <= fromX ? 1 : 1 - ss((x - fromX) / 320); }
      double tgt = -depth * w + h[i] * (1 - w); if (tgt < h[i]) h[i] = tgt; }
  }
  double flatten(double x0, double x1, double fixed) {
    double lvl = Double.isNaN(fixed) ? (height(x0) + height((x0 + x1) / 2) + height(x1)) / 3 : fixed, m = 110;
    for (int i = 0; i < h.length; i++) { double x = i * STEP, dist = x < x0 ? x0 - x : x > x1 ? x - x1 : 0; if (dist > m) continue; double w = 1 - ss(dist / m); h[i] = h[i] * (1 - w) + lvl * w; }
    return lvl;
  }
  double shore(boolean left) {
    if (left) { for (int i = 1; i < h.length; i++) if (h[i - 1] < 0 && h[i] >= 0) return i * STEP; return d.shoreL; }
    for (int i = h.length - 1; i > 0; i--) if (h[i] < 0 && h[i - 1] >= 0) return i * STEP; return d.shoreR;
  }
  /** ground height under x (linear between samples) */
  public double height(double x) { double t = Math.max(0, Math.min(h.length - 1.001, x / STEP)); int i = (int) t; double f = t - i; return h[i] * (1 - f) + h[i + 1] * f; }
  /** the walking height: the ground, or the pier boards where the pier is */
  public double walk(double x) { double g = height(x); if (x >= d.dockX && x <= d.dockX + d.dockLen) g = Math.max(g, PIER_H); return g; }
  public double pierEnd() { return d.dockX; }
  boolean busy(double x, double pad) { for (PortDef.Bld b : d.buildings) if (Math.abs(x - b.x) < b.w / 2 + pad) return true; return false; }

  void scatter() {
    long s = d.seed * 31 + 7; int k = 0;
    ArrayList<String> trees = new ArrayList<>(Arrays.asList(d.trees)), bushes = new ArrayList<>(Arrays.asList("P_bush_round", "P_bush_flowers", "P_grass_a", "P_grass_a")), rocksHill = new ArrayList<>(Arrays.asList("P_rock_grey_med", "P_rock_small_a", "P_rock_mossy", "P_rock_s1", "P_rock_s2", "P_rock_flat_grey", "P_rock_big_grey")), rocksBeach = new ArrayList<>(Arrays.asList("P_rock_sand", "P_rock_sand_med", "P_rock_s3", "P_rock_s2", "P_rock_small_b"));
    // trees
    for (double x = leftShore + 60; x < rightShore - 60 && !trees.isEmpty(); x += (70 + hash(s, k++) * 130) / Math.max(0.2, d.treeDensity)) {
      double g = height(x); if (busy(x, 60)) continue; String t = trees.get((int) (hash(s, k++) * trees.size())); boolean palm = t.contains("palm");
      if (g < (palm ? 8 : 34)) continue; add(t, x, g, hash(s, k++) < 0.5, hash(s, k++) < 0.15, true);
    }
    // bushes and grass tufts
    for (double x = leftShore + 150; x < rightShore - 40; x += 40 + hash(s, k++) * 120) { double g = height(x); if (g < 30 || busy(x, 20)) continue; add(bushes.get((int) (hash(s, k++) * bushes.size())), x, g, hash(s, k++) < 0.5, false, false); }
    // rocks: pale ones on the beach, grey ones up the hills and along the cliff
    for (double x = leftShore - 120; x < rightShore + 60; x += (110 + hash(s, k++) * 260) / Math.max(0.2, d.rockDensity)) {
      double g = height(x); if (busy(x, 20) || g < -30) continue; List<String> pool = g < 30 ? rocksBeach : rocksHill; add(pool.get((int) (hash(s, k++) * pool.size())), x, g, hash(s, k++) < 0.5, hash(s, k++) < 0.5, false);
    }
    // stock beside the shops (barrels, crates), and the cargo on the pier
    for (PortDef.Bld b : d.buildings) for (int i = 0; i < b.stock.length; i++) { double x = b.x + b.w / 2 + 26 + i * 34; add(b.stock[i], x, height(x), hash(s, k++) < 0.5, true, false); }
    for (int i = 0; i < d.dockProps.length; i++) { double x = d.dockX + 90 + i * (d.dockLen - 220) / Math.max(1, d.dockProps.length - 1) ; Prop p = add(d.dockProps[i], x, PIER_H, hash(s, k++) < 0.5, true, false); p.onDock = true; }
    props.sort(Comparator.comparingDouble(p -> p.x));
  }
  Prop add(String key, double x, double g, boolean flip, boolean front, boolean tree) {
    Prop p = new Prop(); p.key = key; p.x = x; p.h = g; p.flip = flip; p.front = front; p.tint = 0.88 + 0.16 * hash(d.seed, props.size() * 13L + 3); props.add(p); return p;
  }
}
