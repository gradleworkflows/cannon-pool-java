package cp;

import java.util.*;
import static cp.Geo.*;
import cp.Design.*;

/** interior.js (run-time part): decks and beams inside the hull, and how a gun's weight and recoil spread through them. */
public final class Interior {
  private Interior() {}
  /** raised while the fort yard is open (YardBase.fortLimits) */ public static int MAX_DECKS = 100, MAX_BEAMS = 800, MAX_WALLS = 60; public static final double DECK_T0 = 2.5, BEAM_T0 = 8, WALL_T0 = 6, INT_TMIN = 1.5, INT_TMAX = 24, BEAM_TMAX = 48, DECK_REACH = 30;
  public static double gunWeight(Data.Cannon t) { return t.mass * 1000; }
  public static double gunRecoil(Data.Cannon t) { return 30 * (Jx.tr(t.rec) ? t.rec : 1) * t.cal * t.cal * (t.emin >= 50 ? 1.5 : 1); }
  public static double gunLoad(Data.Cannon t) { return gunWeight(t) + gunRecoil(t); }
  public static double intHard(int w) { return Timbers.structOf(w).h; }
  public static double intLoadMul(int w) { Timbers.Timber t = Timbers.structOf(w); return orOne(t.fx("load")) * orOne(t.fx("recoil")); }
  static double orOne(double v) { return v != 0 ? v : 1; }
  public static double beamLen(Beam b) { return Jx.hypot(b.b[0] - b.a[0], b.b[1] - b.a[1]); }
  public static double[] beamTop(Beam b) { return b.a[1] <= b.b[1] ? b.a : b.b; }
  public static double[] beamBot(Beam b) { return b.a[1] <= b.b[1] ? b.b : b.a; }

  /** [top, bottom] of the hull at x, or null */
  public static double[] hullColumn(Design d, double x) {
    double top = 1e9, bot = -1e9;
    for (Block bl : d.blocks) { double[] sp = bl.innerSpan(x); if (sp != null) { top = Math.min(top, sp[0]); bot = Math.max(bot, sp[1]); } }
    return bot > top ? new double[] { top, bot } : null;
  }
  /** the underside of every hull piece at x that is not resting on another piece: {floor y, ceiling y (the piece's own top), block index}. A structure (castle, poop, a second hull joined above the first) is walked like a deck */
  public static List<double[]> blockFloors(Design d, double x) {
    List<double[]> r = new ArrayList<>();
    for (int i = 0; i < d.blocks.size(); i++) {
      double[] sp = d.blocks.get(i).innerSpan(x); if (sp == null || sp[1] - sp[0] < 30) continue;
      boolean under = false; for (int j = 0; j < d.blocks.size() && !under; j++) if (j != i && Geo.pointInPolyAny(d.blocks.get(j).pts, x, sp[1] + 3)) under = true;
      if (under) {                                                        // a structure standing on another piece: its floor is the top of what carries it
        double ty = -1e9; for (int j = 0; j < d.blocks.size(); j++) { if (j == i) continue; double[] s2 = vSpan(d.blocks.get(j).pts, x); if (s2 != null && s2[0] <= sp[1] + 3 && s2[1] > sp[1] && s2[0] > ty) ty = s2[0]; }
        if (ty > sp[0] && ty - sp[0] >= 30 && ty <= sp[1] + 3) r.add(new double[] { ty, sp[0], i });
        continue;
      }
      double fy = sp[1] - Nav.FLOOR_IN; boolean low = true; double[] col = hullColumn(d, x); if (col != null && Math.abs(col[1] - sp[1]) < 4) low = false;     // the lowest floor of the ship is level 0 already
      if (low) r.add(new double[] { fy, sp[0], i });
    }
    return r;
  }
  public static Block hullWoodAt(Design d, double x, double y) {
    Block best = null; double bd = 1e9;
    for (Block bl : d.blocks) {
      if (pointInPolyAny(bl.pts, x, y)) return bl;
      double dd = 1e9; for (int i = 0; i < bl.pts.length; i++) dd = Math.min(dd, distSeg(x, y, bl.pts[i], bl.pts[(i + 1) % bl.pts.length])[0]);
      if (dd < bd) { bd = dd; best = bl; }
    }
    return best;
  }
  public static double hullHard(Design d, double x, double y) {
    Block bl = hullWoodAt(d, x, y); if (bl == null) return 1;
    Timbers.MatInfo m = Timbers.matOf(bl); if (m.timber != null) return m.timber.h;
    switch (bl.mat) { case "cork": return 0.35; case "oak": return 1; case "iron": return 4; case "ballast": return 1.2; default: return 1; }
  }
  public static double hullLoadMul(Design d, double x, double y) {
    Block bl = hullWoodAt(d, x, y); if (bl == null) return 1; HashMap<String, Double> f = Timbers.woodFx(bl.mat, bl.wood);
    return orOne(Timbers.fx(f, "load")) * orOne(Timbers.fx(f, "recoil"));
  }
  public static boolean nearHull(Design d, double x, double y, double r) { for (Block bl : d.blocks) if (ptNearPoly(bl.pts, x, y, r)) return true; return false; }
  public static double hullCapAt(Design d, double x, double y) {
    double[] col = hullColumn(d, x); if (col == null) return 0; double depth = Math.max(6, col[1] - y);
    return 120 * Math.pow(hullHard(d, x, y), 0.8) * Math.pow(clamp(depth / 55, 0.25, 3), 1.1) * Math.pow(d.hullThick(), 0.8) * hullLoadMul(d, x, y);
  }
  public static double floorCap(Design d, double x) {
    double[] col = hullColumn(d, x); if (col == null) return 0;
    return 110 * Math.pow(hullHard(d, x, col[1] - 6), 0.8) * Math.pow(d.hullThick(), 0.8) * Math.pow(clamp((col[1] - col[0]) / 55, 0.6, 3), 0.5) * hullLoadMul(d, x, col[1] - 6);
  }
  /** a ship's bell is rung from the deck by a hand on its rope: the bell's lower rim may hang at most this far above the floor (a sailor is Nav.CREW_H tall: arm up, a little over a head and a half) and at least BELL_LOW (clear of the floor) */
  public static final double BELL_REACH = 62, BELL_LOW = 8;
  /** the floor the crew stand on to ring a bell hanging at (x, y): the top of the nearest deck, or the hull floor, beneath its rim; NaN if there is none */
  public static double bellFloor(Design d, double x, double y, int type) {
    double rim = y + ((Double) Smiths.BELLS[type][3]) / 2, best = Double.NaN;
    for (Deck D : d.decks) { if (!deckAt(D, x)) continue; double t = dkTop(D, x); if (t >= rim - 1 && (Double.isNaN(best) || t < best)) best = t; }
    double[] col = hullColumn(d, x); if (col != null) { double f = col[1] - Nav.FLOOR_IN; if (f >= rim - 1 && col[0] < y && (Double.isNaN(best) || f < best)) best = f; }
    return best;
  }
  /** why a bell cannot hang here, or null if it can: it needs a floor beneath it to stand on, room to stand, no deck through its body, and its rim within reach of a hand */
  public static String bellWhy(Design d, double x, double y, int type) {
    double h = ((Double) Smiths.BELLS[type][3]), top = y - h / 2, rim = y + h / 2, floor = bellFloor(d, x, y, type);
    if (Double.isNaN(floor)) return "There is no deck beneath it: hang a bell where the crew can stand to ring it.";
    double gap = floor - rim;
    if (gap > BELL_REACH) return String.format(java.util.Locale.ROOT, "Too high: its rim is %.0f above the deck and a sailor reaches only %.0f. Hang it lower.", gap, BELL_REACH);
    if (gap < BELL_LOW) return "Too low: it would touch the deck. Lift it a little.";
    double ceil = -1e9;
    for (Deck D : d.decks) { if (!deckAt(D, x)) continue; double t = dkTop(D, x), bot = t + dkT(D, x); if (Math.abs(t - floor) < 1.5) continue;
      if (bot > top + 3 && t < rim - 1 && t < floor) return "A deck is in the way of the bell.";
      if (bot <= floor - 2) ceil = Math.max(ceil, bot); }
    if (ceil > -1e8 && floor - ceil < Nav.CREW_H) return "There is no room for a sailor to stand under it (the deck above is too low).";
    return null;
  }
  /** the top of the highest deck at x (open to the sky: nothing above it), NaN if there is no deck there */
  public static double seaFloor(Design d, double x) { double best = Double.NaN; for (Deck D : d.decks) { if (!deckAt(D, x)) continue; double t = dkTop(D, x); if (Double.isNaN(best) || t < best) best = t; } return best; }
  public static final int MAX_CRANES = 2, MAX_BOATS = 2;
  /** why a crane or boat cannot stand here, or null: it stands on the highest deck; a boat is stowed within a crane's reach on that deck */
  public static String seaWhy(Design d, double x, int type, int exceptBoat) {
    double f = seaFloor(d, x); if (Double.isNaN(f)) return "Stand it on a deck: there is none under this point.";
    if (Smiths.isCrane(type)) return null;
    double reach = (Double) Smiths.SEA[type][4] * 1.0; for (Gear c : d.cranes) if (Math.abs(c.x - x) <= (Double) Smiths.SEA[c.type][4] && Math.abs(c.y - f) < 6) return null;
    return "A boat is stowed within reach of a crane (on the same deck): place a crane first and stow the boat beside it.";
  }
  public static boolean deckAt(Deck D, double x) { return x >= D.x0 - 2 && x <= D.x1 + 2; }
  public static double dkC(Deck D, double x) { return D.y + D.t / 2 + (D.pts != null && D.pts.length > 0 ? Bands.splineAt(D.pts, x) : 0); }
  public static double dkT(Deck D, double x) { return Math.max(2, D.t + (D.tp != null && D.tp.length > 0 ? Bands.splineAt(D.tp, x) : 0)); }
  public static double dkTop(Deck D, double x) { return dkC(D, x) - dkT(D, x) / 2; }
  public static boolean dkShaped(Deck D) { return (D.pts != null && D.pts.length > 0) || (D.tp != null && D.tp.length > 0); }
  public static double[][] dkStrip(Deck D, double x0, double x1, double step) {
    int n = (int) Math.max(1, Math.ceil((x1 - x0) / (step != 0 ? step : 6))); double[] xs = new double[n + 1]; for (int i = 0; i <= n; i++) xs[i] = x0 + (x1 - x0) * i / n;
    double[][] r = new double[2 * (n + 1)][]; for (int i = 0; i <= n; i++) r[i] = new double[] { xs[i], dkTop(D, xs[i]) };
    for (int i = 0; i <= n; i++) { double x = xs[n - i]; r[n + 1 + i] = new double[] { x, dkTop(D, x) + dkT(D, x) }; } return r;
  }
  public static boolean nearOutline(Design d, double x, double y, double r) { for (Block bl : d.blocks) for (int i = 0; i < bl.pts.length; i++) if (distSeg(x, y, bl.pts[i], bl.pts[(i + 1) % bl.pts.length])[0] <= r) return true; return false; }
  public static int gunDeck(Design d, Mount m) {
    int best = -1; double bd = 1e9;
    for (int i = 0; i < d.decks.size(); i++) { Deck D = d.decks.get(i); if (!deckAt(D, m.x)) continue; double dy = dkTop(D, m.x) - m.y; if (dy < -4 || dy > DECK_REACH) continue; if (Math.abs(dy) < bd) { bd = Math.abs(dy); best = i; } }
    return best;
  }
  public static double deckArea(Deck D) { double a = 0; int n = (int) Math.max(1, Math.ceil((D.x1 - D.x0) / 8)); for (int i = 0; i < n; i++) a += dkT(D, D.x0 + (i + 0.5) * (D.x1 - D.x0) / n) * (D.x1 - D.x0) / n; return Math.max(0, a); }
  public static double beamArea(Beam B) { return beamLen(B) * B.t; }
  /** { mass, cost } of decks and beams */
  public static double[] interiorStats(Design d) {
    double[] r = ownStats(d);
    if (d.raw != null && d.raw.has("layers")) for (com.badlogic.gdx.utils.JsonValue l = d.raw.get("layers").child; l != null; l = l.next) {      // the other layers of the ship: each exists on both sides of the centre, so it weighs and costs twice
      double z = l.getDouble("z", 0); com.badlogic.gdx.utils.JsonValue it = l.get("items"); if (Math.abs(z) < 0.5 || it == null) continue;
      try { Design sub = Design.from(it); double[] q = ownStats(sub); double bm = 0, bc = 0; double tm = Body.thickMass(d.hullThick());
        for (Block bl : sub.blocks) { double a = Math.abs(Geo.polyArea(bl.pts)); Timbers.MatInfo m = Timbers.matOf(bl); bm += a * Data.A2M * m.dens * tm; bc += a / 1000 * m.cost * 10 * tm; }
        r[0] += 2 * (q[0] + bm); r[1] += 2 * (q[1] + bc); } catch (RuntimeException e) { /* a layer that cannot be read adds nothing */ } }
    return r;
  }
  static double[] ownStats(Design d) {
    double mass = 0, cost = 0;
    for (Deck D : d.decks) { Timbers.Timber m = Timbers.structOf(D.w); mass += deckArea(D) * Data.A2M * m.dens; cost += deckArea(D) / 1000 * m.cost * 8; }
    for (Beam B : d.beams) { Timbers.Timber m = Timbers.structOf(B.w); mass += beamArea(B) * Data.A2M * m.dens; cost += beamArea(B) / 1000 * m.cost * 8; }
    for (Design.Wall W : d.walls) { Timbers.Timber m = Timbers.structOf(W.w); double ar = W.len() * W.t; mass += ar * Data.A2M * m.dens; cost += ar / 1000 * m.cost * 8; }
    for (Design.Stair S : d.stairs) { Timbers.Timber m = Timbers.structOf(S.w); double ar = S.len() * 9; mass += ar * Data.A2M * m.dens; cost += ar / 1000 * m.cost * 8; }
    return new double[] { mass, cost };
  }
  /** highest block surface at x: {y, blockIndex} or null */
  public static double[] topAt(Design d, double x) {
    double[] best = null;
    for (int i = 0; i < d.blocks.size(); i++) { double[] sp = vSpan(d.blocks.get(i).pts, x); if (sp != null && (best == null || sp[0] < best[0])) best = new double[] { sp[0], i }; }
    return best;
  }
  public static double[] hullSpanAtY(List<Block> blocks, double y) {
    double lo = Double.POSITIVE_INFINITY, hi = Double.NEGATIVE_INFINITY;
    for (Block bl : blocks) { double[][] P = bl.pts; for (int i = 0; i < P.length; i++) { double[] a = P[i], b = P[(i + 1) % P.length]; if ((a[1] - y) * (b[1] - y) > 0 || a[1] == b[1]) continue; double x = a[0] + ((b[0] - a[0]) * (y - a[1])) / (b[1] - a[1]); double t = bl.wallT(i, x, y); if (t > 0) { double[] nw = bl.inward(i); if (Math.abs(nw[0]) > 0.02) x += Math.signum(nw[0]) * t / Math.max(0.35, Math.abs(nw[0])); } lo = Math.min(lo, x); hi = Math.max(hi, x); } }
    return hi > lo ? new double[] { lo, hi } : null;
  }
  /** the block of a list that carries a point (mounts etc.) */
  public static <T> int hostIndex(List<double[][]> polys, List<Boolean> alive, double x, double y) {
    int best = -1; double bd = 1e9;
    for (int i = 0; i < polys.size(); i++) {
      if (alive != null && !alive.get(i)) continue;
      if (pointInPoly(polys.get(i), x, y + 4, 3)) return i;
      double[] c = polyCentroid(polys.get(i)); double d = Jx.hypot(c[0] - x, c[1] - y); if (d < bd) { bd = d; best = i; }
    }
    return best;
  }
}
