package cp.port;

import java.util.*;

/** An island as one shared 3D terrain H(x, z), cut into 2D layers: one step in z is one footstep. Layer hz is the harbour strip exactly as PortGen makes it (pier, town, shops),
 *  so every existing port keeps working; the layers in front of it are the foreshore, the ones behind it climb inland. Heights are pixels above the sea, like PortGen.h. */
public final class Island {
  public final PortGen g; public final int L, hz; final long seed;
  private double[][] cache; private int cacheLen = -1; private final HashMap<Integer, ArrayList<PortGen.Prop>> propCache = new HashMap<>();
  /** a building of the city on one layer: kind 0 house, 1 tall house, 2 tower, 3 the king's castle, 4 the fort on its islet */
  public static final class B { public int z, kind, wall, roof, floors; public boolean ind, gray, smith; public double x, w, h; }
  /** kind 5 = a field (crops, fenced); gray = a house of the old gray village; smith = its forge */
  private final HashMap<Integer, ArrayList<B>> cityMap = new HashMap<>(); private boolean cityDone;
  public static final double CASTLE_W = 1700, FORT_W = 900;
  public double grayX0 = Double.NaN, grayX1; public int grayZ0 = 0; public double fortX = Double.NaN; public int fortZ, fortR = 5; public double castleX; public int castleZ;
  /** a fort islet in the sea just behind the ship's lane, when the sea strip is long enough to hold it */
  void placeFort() { fortX = Double.NaN; double fx = g.d.seaRight ? g.d.dockX + g.d.dockLen + 1100 : g.d.dockX - 1100; if (fx > 300 && fx < g.h.length * PortGen.STEP - 400 && g.h[(int) (fx / PortGen.STEP)] < -30) { fortX = fx; fortZ = hz + 3 + fortR; } }
  public Island(PortGen g) {
    this.g = g; seed = g.d.seed * 977 + 13; L = 20 + (int) (PortGen.hash(seed, 1) * 21); hz = Math.max(5, L / 4); cache = new double[L][]; placeFort();
  }
  /** the cached layers go stale when the harbour strip is dredged or extended */
  public void reset() { cache = new double[L][]; cacheLen = -1; propCache.clear(); cityMap.clear(); cityDone = false; placeFort(); }
  static double lat(long s, int ix, int iz) { return PortGen.hash(s, ix * 7919L + iz * 104729L) * 2 - 1; }
  /** smooth 2D value noise (-1..1): about 250 px across, 4 footsteps deep */
  static double noise2(long s, double x, double z) {
    double fx = x / 250, fz = z / 6; int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz); double u = PortGen.ss(fx - ix), v = PortGen.ss(fz - iz);
    double a = lat(s, ix, iz) * (1 - u) + lat(s, ix + 1, iz) * u, b = lat(s, ix, iz + 1) * (1 - u) + lat(s, ix + 1, iz + 1) * u; return a * (1 - v) + b * v;
  }
  /** the ground heights of layer z, one per PortGen.STEP, same length as the harbour strip */
  public double[] layer(int z) {
    z = Math.max(0, Math.min(L - 1, z)); if (z == hz) return g.h;
    if (cacheLen != g.h.length) { cache = new double[L][]; cacheLen = g.h.length; propCache.clear(); cityMap.clear(); cityDone = false; placeFort(); }
    double[] a = cache[z]; if (a != null) return a;
    a = new double[g.h.length]; int dz = z - hz; double adz = Math.abs(dz), edge = PortGen.ss(z / (double) hz) * PortGen.ss((L - 1 - z) / (0.7 * (L - 1 - hz)));
    for (int i = 0; i < a.length; i++) {
      double x = i * PortGen.STEP, base = g.h[i], landW = PortGen.ss((base + 20) / 40), h = base;
      h += landW * 20 * noise2(seed, x, z) * Math.min(1, adz / 2);                                                   // the ground wanders from one footstep to the next
      if (dz > 0) h += landW * 0.9 * (g.d.hills + 30) * PortGen.ss(dz / (L * 0.45));                                  // inland the land climbs
      double sea = -(70 + 18 * PortGen.fbm(g.d.seed + 9, x * 0.004));
      double r = h * (edge + (1 - edge) * (1 - landW)) + sea * (1 - edge) * landW;
      if (z != hz) r = coast(r, x, z, adz, sea);
      a[i] = shelf(r);
    }
    if (!Double.isNaN(fortX) && z >= fortZ - fortR && z <= fortZ + fortR) { double dzz = (z - fortZ) / (double) fortR; for (int i = 0; i < a.length; i++) { double dx = (i * PortGen.STEP - fortX) / 560, r2 = dx * dx + dzz * dzz; if (r2 < 1) a[i] = Math.max(a[i], -30 + 130 * (1 - r2)); } }   // the islet
    return cache[z] = a;
  }
  /** The coast, from the depth of the layer: on every layer but the harbour the land does not end at the quay's sheer face but runs down a long beach into the sea, and where the waterline sits changes with z, so
   *  seen from above the shore is a cove: close to the quay beside the harbour, falling back inland on the layers further away (smoothly, so neighbouring footsteps never differ much). The sea floor then eases
   *  out as a shallow shelf (see shelf()). The west end of the island gets the same. */
  double coast(double r, double x, int z, double adz, double sea) {
    double bay = PortGen.ss(adz / 14), n1 = 0.5 + 0.5 * lat(seed, 3, z / 2), n2 = 0.5 + 0.5 * lat(seed, 5, z / 2);
    if (g.d.seaRight) {
      double xe = g.d.dockX + g.d.quay, xs = xe - (40 + 480 * bay * (0.55 + 0.45 * n1)), len = 380 + 160 * n2;
      if (x > xs - len) { if (x <= xs) { double t = (x - (xs - len)) / len; return r > 0 ? r * (1 - PortGen.ss(t)) : r; } return Math.max(-0.3 * (x - xs), sea); }
      double xw = g.leftShore, ws = xw + 60 + 300 * bay * (0.55 + 0.45 * n2), wl = 300 + 140 * n1;
      if (x < ws + wl) { if (x >= ws) { double t = (ws + wl - x) / wl; return r > 0 ? r * (1 - PortGen.ss(t)) : r; } return Math.max(-0.3 * (ws - x), sea); }
    }
    return r;
  }
  /** the shore from the height map: below the waterline the ground eases down as a beach (only 62% of the fall over the first 45 px of sea), so a man can wade in to the knees before it drops away to deep water */
  public static final double KNEE = 28;
  static double shelf(double r) { return r >= 0 ? r : r > -45 ? 0.62 * r : -27.9 + (r + 45) * 2.5; }
  public double height(double x, int z) { double[] h = layer(z); double t = Math.max(0, Math.min(h.length - 1.001, x / PortGen.STEP)); int i = (int) t; double f = t - i; return h[i] * (1 - f) + h[i + 1] * f; }
  /** where feet can stand: the harbour layer has the pier boards, every other layer only the ground */
  public double walk(double x, int z) { return z == hz ? g.walk(x) : height(x, z); }
  /** the buildings standing on layer z: the city climbing inland behind the main street, the castle far back on the high ground, the fort on its islet */
  public List<B> city(int z) {
    layer(z); if (!cityDone) { cityDone = true; buildCity(); } ArrayList<B> l = cityMap.get(z); return l == null ? Collections.<B>emptyList() : l;
  }
  void add(B b) { cityMap.computeIfAbsent(b.z, k -> new ArrayList<>()).add(b); }
  void buildCity() {
    PortDef d = g.d; int zEnd = hz + (int) ((L - 1 - hz) * 0.8); double x0 = d.townL - 200, x1 = d.townR + 200;
    castleZ = Math.min(L - 3, hz + (int) ((L - 1 - hz) * 0.72)); double best = -1e9; castleX = (d.townL + d.townR) / 2.0;
    for (double x = d.townL; x < d.townR - CASTLE_W; x += 40) { double m = 1e9; for (double xx = x; xx <= x + CASTLE_W; xx += 100) m = Math.min(m, height(xx, castleZ)); if (m > best) { best = m; castleX = x; } }
    for (int z = hz + 1; z <= zEnd; z++) {
      double dens = 1 - 0.45 * (z - hz) / (zEnd - hz + 1.0); long s = seed * 53 + z * 977L; int k = 0; double x = x0 + PortGen.hash(s, k++) * 60;
      while (x < x1) {
        double w = 150 + PortGen.hash(s, k++) * 110, g0 = height(x, z), g1 = height(x + w, z);
        if (Math.min(g0, g1) >= 20 && Math.abs(g0 - g1) <= 22 && PortGen.hash(s, k++) < dens && !(z >= castleZ - 1 && z <= castleZ + 1 && x + w > castleX - 40 && x < castleX + CASTLE_W + 40)) {
          B b = new B(); b.z = z; b.x = x; double r = PortGen.hash(s, k++); b.kind = r < 0.05 ? 2 : 0; b.ind = b.kind == 0 && PortGen.hash(s, k++) < 0.09;
          if (b.kind == 2) { b.w = 70; b.h = 240 + PortGen.hash(s, k++) * 90; }
          else {   b.w = w; // dense core, near the street: three to five storeys (1800s cities); the outskirts and the far hills stay at one or two
            double mid = (x0 + x1) / 2, half = (x1 - x0) / 2, core = PortGen.ss(1 - Math.abs(x + w / 2 - mid) / half) * (1 - 0.55 * (z - hz) / (zEnd - hz + 1.0)); int maxF = 2 + (int) Math.round(core * 3.0 * (0.6 + 0.4 * PortGen.hash(s, k++)));
            b.floors = b.ind ? 1 + (int) (PortGen.hash(s, k++) * 2) : 1 + (int) (PortGen.hash(s, k++) * maxF * 1.0 + 0.5 * core); b.floors = Math.max(1, Math.min(5, b.floors)); if (!b.ind && core > 0.55 && b.floors < 3 && PortGen.hash(s, k++) < 0.6) b.floors = 3 + (int) (PortGen.hash(s, k++) * (1 + 2 * core));
            b.floors = Math.min(5, b.floors); b.h = 30 + b.floors * 110; if (b.floors >= 3) b.kind = 1; if (b.floors >= 4) b.w = Math.max(b.w, 190); }
          b.wall = (int) (PortGen.hash(s, k++) * 12); b.roof = (int) (PortGen.hash(s, k++) * 6); if (b.roof == 2) b.roof = 4; /* a big city: no thatch */ add(b); x += b.w + 8 + PortGen.hash(s, k++) * 30;
        } else x += 50 + PortGen.hash(s, k++) * 70;
      }
    }
    buildZones(zEnd, x0, x1);
    B c = new B(); c.z = castleZ; c.kind = 3; c.x = castleX; c.w = CASTLE_W; c.h = 900; c.wall = 3; c.roof = 1; add(c);
    if (!Double.isNaN(fortX)) { B f = new B(); f.z = fortZ; f.kind = 4; f.w = FORT_W; f.x = fortX - FORT_W / 2; f.h = 330; f.wall = 3; f.roof = 0; add(f); }
  }
  /** the rest of the island: farms and hamlets inland and east of the city, and, in the far corner opposite the harbour, the old gray village (low, sooty houses, a forge) */
  void buildZones(int zEnd, double cx0, double cx1) {
    PortDef d = g.d; double right = g.rightShore - 120, left = g.leftShore + 60; boolean sr = d.seaRight;   // the island is long: the gray village is a 1500 px band at the end farthest from the harbour
    if (!sr) { grayX1 = right; grayX0 = right - 1500; } else { grayX0 = left; grayX1 = left + 1500; } grayZ0 = hz + 2;
    int[] grayWalls = { 3, 6, 7, 9 }, grayRoofs = { 1, 2, 1, 2, 4 };
    for (int z = hz + 1; z <= L - 2; z++) {
      long s = seed * 71 + z * 1301L; int k = 0; boolean inCityRows = z <= zEnd;
      for (double x = left; x < right; ) {
        boolean gray = x >= grayX0 && x < grayX1 && z >= grayZ0, city = inCityRows && x >= cx0 && x < cx1; if (city) { x = cx1 + 20; continue; }
        double cell = Math.floor(x / 420), ch = PortGen.hash(seed * 13 + z * 7L, (long) cell), w = gray ? 110 + PortGen.hash(s, k++) * 90 : 120 + PortGen.hash(s, k++) * 90;
        double g0 = height(x, z), g1 = height(x + w, z);
        if (gray) {
          if (Math.min(g0, g1) >= 18 && Math.abs(g0 - g1) <= 24 && PortGen.hash(s, k++) < 0.72) { B b = new B(); b.z = z; b.x = x; b.w = w; b.gray = true; b.floors = 1 + (int) (PortGen.hash(s, k++) * 1.7); b.h = 30 + b.floors * 132; b.kind = b.floors >= 3 ? 1 : 0; b.wall = grayWalls[(int) (PortGen.hash(s, k++) * grayWalls.length)]; b.roof = grayRoofs[(int) (PortGen.hash(s, k++) * grayRoofs.length)]; add(b); x += w + 4 + PortGen.hash(s, k++) * 16; }
          else x += 40 + PortGen.hash(s, k++) * 60; continue;
        }
        if (ch < 0.38) {   // a hamlet: small houses close together
          if (Math.min(g0, g1) >= 18 && Math.abs(g0 - g1) <= 24 && PortGen.hash(s, k++) < 0.7) { B b = new B(); b.z = z; b.x = x; b.w = w; b.kind = 0; b.floors = 1 + (int) (PortGen.hash(s, k++) * 1.6); b.h = 30 + b.floors * 110; b.wall = (int) (PortGen.hash(s, k++) * 12); b.roof = (int) (PortGen.hash(s, k++) * 6); add(b); x += w + 10 + PortGen.hash(s, k++) * 30; }
          else x += 40 + PortGen.hash(s, k++) * 50;
        } else if (ch < 0.80) {   // fields
          double fw = 260 + PortGen.hash(s, k++) * 160; if (Math.min(height(x, z), height(x + fw, z)) >= 14 && Math.abs(height(x, z) - height(x + fw, z)) <= 30 && PortGen.hash(s, k++) < 0.8) { B b = new B(); b.z = z; b.x = x; b.w = fw; b.kind = 5; b.wall = (int) (PortGen.hash(s, k++) * 3); b.h = 30; add(b); x += fw + 20; } else x += 60;
        } else x += 120 + PortGen.hash(s, k++) * 120;
      }
    }
    int fz = grayZ0 + (L - 2 - grayZ0) / 2; B best = null; for (B b : city(fz)) if (b.gray && b.kind == 0 && (best == null || Math.abs(b.x - (grayX0 + grayX1) / 2) < Math.abs(best.x - (grayX0 + grayX1) / 2))) best = b;
    if (best == null) for (int dz = -3; dz <= 3 && best == null; dz++) for (B b : city(Math.max(hz + 1, Math.min(L - 2, fz + dz)))) if (b.gray) { best = b; break; }
    if (best != null) { best.smith = true; best.ind = true; best.floors = 1; best.h = 170; best.w = Math.max(best.w, 190); best.wall = 9; best.roof = 1; }
  }
  boolean built(int z, double x) { for (B b : city(z)) if (x > b.x - 12 && x < b.x + b.w + 12) return true; return false; }
  /** trees, rocks and bushes of a layer other than the harbour (those of the harbour are PortGen.props) */
  public List<PortGen.Prop> props(int z) {
    if (z == hz) return g.props; layer(z); ArrayList<PortGen.Prop> l = propCache.get(z); if (l != null) return l; l = new ArrayList<>(); propCache.put(z, l);
    long s = seed * 31 + z * 131L; int k = 0; ArrayList<String> trees = new ArrayList<>(Arrays.asList(g.d.trees));
    for (double x = g.leftShore - 60; x < g.rightShore + 60; x += (60 + PortGen.hash(s, k++) * 150) / Math.max(0.2, g.d.treeDensity)) {
      double h = height(x, z); if (h < 24 || built(z, x)) continue; boolean tree = !trees.isEmpty() && PortGen.hash(s, k++) < 0.7;
      PortGen.Prop p = new PortGen.Prop(); p.key = tree ? trees.get((int) (PortGen.hash(s, k++) * trees.size())) : (PortGen.hash(s, k++) < 0.5 ? "P_bush_round" : "P_rock_grey_med");
      p.x = x; p.h = h; p.flip = PortGen.hash(s, k++) < 0.5; p.tint = 0.88 + 0.16 * PortGen.hash(s, k++); l.add(p);
    }
    return l;
  }
}
