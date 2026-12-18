package cp;

import java.util.*;

/** The weather of the whole chart, simulated, as if the chart were a flat strip of a round world: the top edge is the north pole, the bottom edge the equator, the left and right edges are joined, and a storm that goes
 *  over the pole comes out on the far side of it.
 *
 *  A coarse grid (60 x 40) holds temperature, moisture and the rain that falls. Land and sea heat and cool at different speeds; warm air is low pressure; the pressure also has the real belts (polar high, subpolar low,
 *  subtropical high, equatorial low) which the seasons slide north and south. The wind is the geostrophic wind of that pressure (it circles lows and highs because the world turns), slowed and turned inwards by the ground
 *  and by mountains, and it carries heat and moisture. Moist air that is lifted (where winds meet, or up a mountain) rains out. Storms are live vortices: they are born where the air is unstable (over warm sea in the tropics,
 *  along the polar front in the temperate belt), are steered by the wind, grow over warm water and die over land or cold water, and each one is a pressure low, so it blows its own wind.
 *  Some seas have an anchor, a standing heat or pressure the sim then answers to (the Rending's deep low, the Doldrums' high, Leviathan's Rest that flips between a quiet sea and a storm).
 *
 *  Deterministic: its own Random, StrictMath, a fixed time step. Time is in days; one step is a quarter of a day. */
public final class Climate {
  /** the one weather of the game (made by MapScreen.climate) */
  public static Climate WORLD;
  public static boolean ON = !Boolean.getBoolean("cp.noclimate");
  public static final int GW = 60, GH = 40; public static final double STEP = 0.25;
  /** one chart unit per day per m/s of wind: a 10 m/s wind carries air 60 units a day */
  static final double WINDK = 6.0;
  /** real seconds that make one day of the sea's weather while a ship sails (storms cross a sea in several minutes) */
  public static final double DAY_SEC = 1440;

  /** what the weather is at one place */
  public static final class Sample { public double storm, fog, wind, wx, wy, rain, temp, moist; public int kind; public boolean calm; }
  public interface Geo { double w(); double h(); boolean sea(double x, double y); double peak(double x, double y); }
  /** a place with a standing push on the weather */
  public static final class Anchor { public String name; public double x, y, r, dP, dT, calm, fog; public float[][] g; public boolean flips; public boolean quiet; public double flipT; public double stormBirth; }
  public static final class Storm { public double x, y, r, s, age; public boolean tropical; }

  final Geo geo; final double W, H, cw, ch; final Random rnd; public double t;                  // t: days
  public final float[][] T = new float[GH][GW], Q = new float[GH][GW], P = new float[GH][GW], U = new float[GH][GW], V = new float[GH][GW], R = new float[GH][GW], T2 = new float[GH][GW], Q2 = new float[GH][GW];
  final float[][] Ub = new float[GH][GW], Vb = new float[GH][GW];                            // the wind of the air without the storms: what steers them
  final float[][] land = new float[GH][GW], peak = new float[GH][GW];
  public final ArrayList<Storm> storms = new ArrayList<>(); public final ArrayList<Anchor> anchors = new ArrayList<>(); public int born, died, wraps, polar;

  public Climate(Geo g, long seed) {
    geo = g; W = g.w(); H = g.h(); cw = W / GW; ch = H / GH; rnd = new Random(seed);
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) { int n = 0; double pk = 0; for (int sy = 0; sy < 2; sy++) for (int sx = 0; sx < 2; sx++) { double px = (x + 0.25 + 0.5 * sx) * cw, py = (y + 0.25 + 0.5 * sy) * ch; if (!g.sea(px, py)) n++; pk = Math.max(pk, Math.abs(g.peak(px, py))); } land[y][x] = n / 4f; peak[y][x] = (float) pk; }
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) { T[y][x] = (float) teq(lat(y), land[y][x], 0, x); Q[y][x] = land[y][x] > 0.5 ? 0.3f : 0.55f; }
  }
  /** the named seas with a standing push (by the names in res/art/map_data.json), placed at the sea's chart point */
  public void anchor(String name, double x, double y) {
    Anchor a = new Anchor(); a.name = name; a.x = x; a.y = y;
    switch (name) {
      case "The Rending": a.r = 220; a.dP = -16; a.stormBirth = 1; break;                  // open deep sea under a standing giant low: storm after storm
      case "Gale Fields": a.r = 160; a.dP = -6; a.stormBirth = 0.4; break;                 // the storm track runs through it all year
      case "The Black Doldrums": a.r = 200; a.dP = 7; a.calm = 0.9; a.fog = 0.5; break;    // a standing high: no wind, mist
      case "Frostwake": a.r = 160; a.dT = -9; a.fog = 0.35; break;                          // cold water, ice, fog
      case "The Maw": a.r = 90; a.dP = -12; a.stormBirth = 0.25; break;                    // the whirlpool's own low
      case "Leviathan's Rest": a.r = 230; a.flips = true; a.flipT = 3 + 5 * rnd.nextDouble(); a.quiet = rnd.nextBoolean(); break;     // quiet and deep, or a storm: it flips every few days
      default: return;
    }
    a.g = new float[GH][GW]; for (int j = 0; j < GH; j++) for (int i = 0; i < GW; i++) a.g[j][i] = (float) infl(a, (i + 0.5) * cw, (j + 0.5) * ch); anchors.add(a);
  }
  public Anchor anchor(String name) { for (Anchor a : anchors) if (a.name.equals(name)) return a; return null; }

  // ---- the world's own numbers
  double lat(int gy) { return (gy + 0.5) / GH; }
  static double base(double lat) { return lat < 0.28 ? -18 + 15 * (lat / 0.28) : lat < 0.6 ? 3 + 14 * ((lat - 0.28) / 0.32) : 23 + 9 * Math.min(1, (lat - 0.6) / 0.4); }
  double teq(double lat, double ld, double w, int gx) { return base(lat) + Seasons.amp(lat) * w * (ld > 0.5 ? 1.4 : 0.6); }
  /** the belts of pressure: latitude in degrees (90 = pole at the top edge, 0 = the line at the bottom), the line's belt sliding north in summer */
  static double beltP(double lat, double w) { double phi = (1 - lat) * 90 - 5 * w; return 8 * StrictMath.cos(2 * Math.PI * (phi - 30) / 60); }
  static double fcor(double lat) { return Math.max(0.3, StrictMath.sin(Math.toRadians((1 - lat) * 90 + 0.01))); }
  int wx(int x) { return ((x % GW) + GW) % GW; }
  int cy(int y) { return Math.max(0, Math.min(GH - 1, y)); }

  /** advance the weather by dt days (any amount; it runs whole steps) */
  public void advance(double dtDays) { double goal = t + dtDays; while (t + STEP <= goal + 1e-9) step(); }
  /** run from the start of the world up to day d (used once when a game begins: storms are already out there) */
  public void spin(double days) { advance(days); }

  void step() {
    double day = t, w = Seasons.warmth(day);
    // anchors flip
    for (Anchor a : anchors) if (a.flips) { a.flipT -= STEP; if (a.flipT <= 0) { a.quiet = !a.quiet; a.flipT = a.quiet ? 3 + 6 * rnd.nextDouble() : 2 + 4 * rnd.nextDouble(); } }
    // temperature: relax toward what the place and the season want, then carry it with the wind
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) { double ld = land[y][x], eq = teq(lat(y), ld, w, x) + aT(x, y), k = Math.min(1, STEP / (ld > 0.5 ? 2.5 : 12)); T[y][x] += (eq - T[y][x]) * k; }
    advect(T, T2, U, V); for (int y = 0; y < GH; y++) System.arraycopy(T2[y], 0, T[y], 0, GW);
    // the pressure of the air alone, its wind, then the storms' lows and the final wind
    pressure(w, false); wind(Ub, Vb, true); stormsStep(w); pressure(w, true); wind(U, V, false);
    // moisture: evaporation over warm sea, carried by the wind, wrung out where the air is forced up
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) { double ev = (1 - land[y][x]) * Math.max(0, (T[y][x] + 4) / 34) * 0.3; Q[y][x] = (float) Math.min(1.2, Q[y][x] + (ev * (1.15 - Q[y][x]) + 0.02 * land[y][x] * (0.3 - Q[y][x])) * STEP); }
    advect(Q, Q2, U, V); for (int y = 0; y < GH; y++) System.arraycopy(Q2[y], 0, Q[y], 0, GW);
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) {
      double div = (U[y][wx(x + 1)] - U[y][wx(x - 1)]) * 0.5 + (V[cy(y + 1)][x] - V[cy(y - 1)][x]) * 0.5, conv = Math.max(0, -div);                // winds that meet lift the air
      double oro = Math.max(0, U[y][x] * (peak[y][wx(x + 1)] - peak[y][wx(x - 1)]) * 0.5 + V[y][x] * (peak[cy(y + 1)][x] - peak[cy(y - 1)][x]) * 0.5);   // wind blowing up a slope
      double vs = stormLift(x, y), rr = 4 * Math.max(0, Q[y][x] - 0.5) * (0.12 + conv * 0.5 + oro * 3 + vs * 0.35); rr = Math.min(1, rr);
      R[y][x] += (rr - R[y][x]) * 0.5f; Q[y][x] = (float) Math.max(0, Q[y][x] - R[y][x] * STEP * 0.55);
    }
    t += STEP;
  }
  double aT(int x, int y) { double s = 0; for (Anchor a : anchors) if (a.dT != 0) s += a.dT * a.g[y][x]; return s; }
  /** 0..1 how much of the anchor's push reaches (x, y) in chart units (the sea wraps east-west) */
  double infl(Anchor a, double x, double y) { double dx = Math.abs(x - a.x); if (dx > W / 2) dx = W - dx; double d = Math.hypot(dx, y - a.y) / a.r; return d >= 2 ? 0 : StrictMath.exp(-d * d); }
  void pressure(double w, boolean withStorms) {
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) {
      double la = lat(y), p = beltP(la, w) - 0.32 * (T[y][x] - base(la));                                  // warm = low
      for (Anchor a : anchors) { double inf = a.g[y][x]; if (inf < 0.01) continue; p += a.flips ? (a.quiet ? 9 : -13) * inf : a.dP * inf; }
      P[y][x] = (float) p;
    }
    if (withStorms) for (Storm s : storms) for (int y = Math.max(0, (int) (s.y / ch) - 8); y <= Math.min(GH - 1, (int) (s.y / ch) + 8); y++) for (int dx = -8; dx <= 8; dx++) { int x = wx((int) (s.x / cw) + dx); double ddx = (x + 0.5) * cw - s.x; if (ddx > W / 2) ddx -= W; if (ddx < -W / 2) ddx += W; double d = Math.hypot(ddx, (y + 0.5) * ch - s.y) / s.r; if (d < 2.2) P[y][x] -= (float) (3.6 * s.s * StrictMath.exp(-d * d)); }
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) T2[y][x] = P[y][x];                              // one light smoothing: no noise
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) P[y][x] = (float) (0.5 * T2[y][x] + 0.125 * (T2[y][wx(x - 1)] + T2[y][wx(x + 1)] + T2[cy(y - 1)][x] + T2[cy(y + 1)][x]));
  }
  /** wind from the pressure: geostrophic (along the isobars, because the world turns), turned toward the low and slowed by the ground and by mountains; anchors can still the air */
  void wind(float[][] u, float[][] v, boolean steering) {
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) {
      double dpe = (P[y][wx(x + 1)] - P[y][wx(x - 1)]) * 0.5, dpn = (P[cy(y - 1)][x] - P[cy(y + 1)][x]) * 0.5, f = fcor(lat(y)), G = 7;      // east, north gradients
      double ue = -G * dpn / f, vn = G * dpe / f, sp = Math.hypot(ue, vn), ld = land[y][x], rot = steering ? 0 : Math.toRadians(ld > 0.5 ? 38 : 18);                // turned toward lower pressure (north hemisphere: counter-clockwise from the isobars)
      double c = StrictMath.cos(rot), s = StrictMath.sin(rot), ue2 = ue * c - vn * s, vn2 = ue * s + vn * c; double k = steering ? 1 : 1 - 0.38 * ld - 0.5 * peak[y][x];
      double still = 0; for (Anchor a : anchors) { double inf = a.g[y][x]; if (a.calm > 0) still = Math.max(still, a.calm * inf); if (a.flips && a.quiet) still = Math.max(still, 0.92 * inf); }
      double m = k * (1 - still); ue2 *= m; vn2 *= m; double sp2 = Math.hypot(ue2, vn2); if (sp2 > 38) { ue2 *= 38 / sp2; vn2 *= 38 / sp2; }
      u[y][x] = (float) ue2; v[y][x] = (float) -vn2;                                                      // screen y is south
    }
  }
  /** semi-Lagrangian carry: what is at a cell came from upwind */
  void advect(float[][] src, float[][] dst, float[][] u, float[][] v) {
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) { double fx = x - u[y][x] * WINDK * STEP / cw, fy = y - v[y][x] * WINDK * STEP / ch; dst[y][x] = bil(src, fx, fy); }
  }
  float bil(float[][] a, double fx, double fy) { fy = Math.max(0, Math.min(GH - 1, fy)); int x0 = (int) Math.floor(fx), y0 = (int) Math.floor(fy); double ax = fx - x0, ay = fy - y0; int x1 = wx(x0 + 1), y1 = cy(y0 + 1); x0 = wx(x0); y0 = cy(y0);
    return (float) ((a[y0][x0] * (1 - ax) + a[y0][x1] * ax) * (1 - ay) + (a[y1][x0] * (1 - ax) + a[y1][x1] * ax) * ay); }
  double stormLift(int x, int y) { double s = 0; double px = (x + 0.5) * cw, py = (y + 0.5) * ch; for (Storm st : storms) { double dx = Math.abs(px - st.x); if (dx > W / 2) dx = W - dx; double d = Math.hypot(dx, py - st.y) / st.r; if (d < 2) s = Math.max(s, st.s * StrictMath.exp(-d * d)); } return s; }

  // ---- the storms
  double sampleF(float[][] a, double x, double y) { return bil(a, x / cw - 0.5, y / ch - 0.5); }
  void stormsStep(double w) {
    int tc = 0, ex = 0, po = 0; for (Storm s : storms) { if (s.tropical) tc++; else if (s.y / H < 0.25) po++; else ex++; }
    // birth: the tropical sea in its warm season, the polar front, the cold north; anchors with a storm of their own
    if (rnd.nextDouble() < 0.5 * STEP && tc < 4) { double y = H * (0.72 + 0.2 * rnd.nextDouble()), x = W * rnd.nextDouble(); int gx = (int) (x / cw), gy = (int) (y / ch); if (land[gy][gx] < 0.2 && T[gy][gx] > 25 && Q[gy][gx] > 0.5 && (w > -0.2 || rnd.nextDouble() < 0.15)) spawn(x, y, 1.6 + rnd.nextDouble(), 70 + 40 * rnd.nextDouble(), true); }
    if (rnd.nextDouble() < 0.55 * STEP && ex < 7) { double y = H * (0.3 + 0.22 * rnd.nextDouble()), x = W * rnd.nextDouble(); int gx = (int) (x / cw), gy = (int) (y / ch); double dT = Math.abs(T[cy(gy - 2)][gx] - T[cy(gy + 2)][gx]); if (land[gy][gx] < 0.6 && dT > 5) spawn(x, y, 1.2 + rnd.nextDouble() * 1.2, 90 + 60 * rnd.nextDouble(), false); }
    if (rnd.nextDouble() < 0.2 * STEP && po < 3) { double y = H * (0.04 + 0.18 * rnd.nextDouble()), x = W * rnd.nextDouble(); int gx = (int) (x / cw), gy = (int) (y / ch); if (land[gy][gx] < 0.6) spawn(x, y, 0.8 + rnd.nextDouble(), 80, false); }
    for (Anchor a : anchors) {
      boolean q = a.flips && a.quiet; double wantBirth = a.flips ? (q ? 0 : 0.7) : a.stormBirth; if (wantBirth > 0 && rnd.nextDouble() < wantBirth * 0.5 * STEP) { int near = 0; for (Storm s : storms) if (Math.hypot(s.x - a.x, s.y - a.y) < a.r) near++; if (near < (a.flips ? 2 : a.name.equals("The Rending") ? 3 : 1)) spawn(a.x + (rnd.nextDouble() - 0.5) * a.r, a.y + (rnd.nextDouble() - 0.5) * a.r * 0.6, (a.name.equals("The Rending") ? 3.2 : 2.0) + rnd.nextDouble(), a.r * 0.6, false); }
    }
    for (Iterator<Storm> it = storms.iterator(); it.hasNext();) {
      Storm s = it.next(); s.age += STEP; int gx = wx((int) (s.x / cw)), gy = cy((int) (s.y / ch)); double la = s.y / H;
      double ux = sampleF(Ub, s.x, s.y), vy = sampleF(Vb, s.x, s.y);                                     // steered by the air around it
      double bx = s.tropical ? -1.5 : 0.8, by = s.tropical ? -4.5 : -0.7;                                  // the drift of a vortex on a round world, as a wind (m/s): tropical ones west and poleward, the others east and poleward (y is south)
      s.x += (ux + bx) * WINDK * STEP; s.y += (vy + by) * WINDK * STEP;
      double ds;                                                                                          // growth and decay per day
      if (s.tropical) ds = (T[gy][gx] > 25 && land[gy][gx] < 0.3 && la > 0.55 ? 0.30 : -0.5) + (la < 0.5 ? -0.3 : 0) - 0.04 * Math.max(0, s.age - 8);
      else { double dT = Math.abs(T[cy(gy - 2)][gx] - T[cy(gy + 2)][gx]); ds = (dT > 5 ? 0.22 : -0.15) - 0.05 * Math.max(0, s.age - 7); }
      ds -= 0.9 * land[gy][gx] + 0.6 * peak[gy][gx];
      for (Anchor a : anchors) { double inf = infl(a, s.x, s.y); if (a.flips && a.quiet) ds -= 1.4 * inf; else if (a.stormBirth > 0.9 && inf > 0.3) ds += 0.35 * inf; if (a.calm > 0) ds -= 1.2 * a.calm * inf; }
      s.s = Math.max(0, Math.min(s.tropical ? 5 : 4, s.s + ds * STEP)); s.r = Math.min(s.r + (s.s > 2 ? 3 : 0) * STEP, 200);
      if (s.x < 0) { s.x += W; wraps++; } else if (s.x >= W) { s.x -= W; wraps++; }
      if (s.y < 0) { s.y = -s.y; s.x = (s.x + W / 2) % W; polar++; }                                      // over the pole: out the other side, travelling south
      if (s.y > H * 0.99) s.s *= 0.85;
      if (s.s < 0.12 || s.y > H) { it.remove(); died++; }
    }
  }
  void spawn(double x, double y, double str, double r, boolean tropical) { Storm s = new Storm(); s.x = x; s.y = Math.max(1, Math.min(H - 1, y)); s.r = r; s.s = str; s.tropical = tropical; storms.add(s); born++; }

  // ---- what a ship sees
  /** the weather at a chart point (x, y in chart units) */
  public Sample at(double x, double y) {
    Sample o = new Sample(); x = ((x % W) + W) % W; y = Math.max(0, Math.min(H - 1e-6, y));
    double u = sampleF(U, x, y), v = sampleF(V, x, y), rn = sampleF(R, x, y), q = sampleF(Q, x, y), tt = sampleF(T, x, y), lt = y / H; o.wx = u; o.wy = v; o.wind = Math.hypot(u, v); o.rain = rn; o.temp = tt; o.moist = q;
    double sv = 0; boolean trop = false; for (Storm s : storms) { double dx = Math.abs(x - s.x); if (dx > W / 2) dx = W - dx; double d = Math.hypot(dx, y - s.y) / s.r; if (d < 2) { double c = s.s * StrictMath.exp(-d * d); if (c > sv) { sv = c; trop = s.tropical; } } }
    double st = Math.max(sv, Math.max(Math.min(5, rn * 4.2), Math.max(0, (o.wind - 15) / 5)));
    double still = 0; double fogA = 0; for (Anchor a : anchors) { double inf = infl(a, x, y); if (a.calm > 0) still = Math.max(still, a.calm * inf); if (a.flips && a.quiet) { still = Math.max(still, 0.92 * inf); st *= 1 - 0.95 * Math.min(1, inf * 1.6); } fogA = Math.max(fogA, a.fog * inf * (a.flips ? 0 : 1)); }
    if (still > 0.5) st *= 1 - still;
    o.storm = Math.max(0, Math.min(5, st)); o.calm = o.wind < 3.2 && o.storm < 0.3 || still > 0.6;
    o.fog = Math.min(1, fogA + (lt < 0.28 ? 0.45 * Math.max(0, q - 0.4) : 0) + (o.calm ? 0.35 * Math.max(0, q - 0.4) : 0) + (rn < 0.3 && q > 0.7 && tt < 8 ? 0.25 : 0));
    o.kind = sv > 0.8 ? (trop ? 3 : 0) : rn > 0.2 ? (peakNear(x, y) > 0.1 ? 4 : tt > 22 ? 1 : 0) : 2;
    return o;
  }
  double peakNear(double x, double y) { int gx = wx((int) (x / cw)), gy = cy((int) (y / ch)); return peak[gy][gx]; }
  /** 1 = land (grid) for the chart map overlay */
  public double landAt(int gx, int gy) { return land[cy(gy)][wx(gx)]; }
}
