package cp;

import java.util.*;
import cp.Body.Blk;

/** Lightning that can hit a ship.  The storm throws strikes at a rate lambda(sev) (Weather.lightningRate, strikes per minute: it follows the water's danger and the storm's
 *  phase). Where one lands is a point (X, Z) of the sea under the storm cell:
 *    X ~ uniform over the cell, whose width is  Wc = 16000 + 1000 * sev  (a stronger storm is a bigger cell, so each strike is spread thinner)
 *    Z ~ exponential with scale  Z0 = 40000 / (1 + 0.35 * (D - 1))   (Z = how far in front of or behind the fighting lane; D = the water's danger 1..5; a harder water has a
 *        denser, closer cell, so more of the strikes fall in the lane where the ships are)
 *  A ship of length L whose highest mast stands H over the water attracts every strike that falls within r = 0.9 * H of it (the striking distance of a tall conductor), so
 *    P(hit | strike) = min(1, (L + 2r) / Wc) * (1 - exp(-r / Z0))
 *  and its expected hits per minute are  lambda(sev) * P.  Bad luck is real: a short ship in a weak storm is hit rarely, a tall three-master in a level-5 water often.
 *  What a hit does: the energy  Q = (0.4 + 1.0 * u) * (0.7 + 0.15 * sev)  (u uniform 0..1) is spent on the mast it struck: it loses 0.6 * Q of its hit points; the hull blocks near
 *  the mast's foot lose 0.12 * Q each; and each of them catches fire with  p = 1 - exp(-1.6 * Q * (1 - 0.6 * rain))  (rain wets the wood: less than half the chance in a downpour;
 *  the hull blocks use 0.6 of it, falling with their distance). Iron never burns (Combat.ignite). */
public final class Lightning {
  public static final double WC0 = 16000, WCK = 1000, Z0K = 40000, RHO = 0.9;
  public static final double[] FIRE = { 14, 0.5, 70, 2.4 };            // {life, frac, spread, every}: like the carcass fire, shorter
  public static double cellWidth(double sev) { return WC0 + WCK * sev; }
  public static double depthScale(int danger) { return Z0K / (1 + 0.35 * (Math.max(1, Math.min(5, danger)) - 1)); }
  public static double captureRadius(double H) { return RHO * Math.max(0, H); }
  /** the chance that one strike of the storm hits a ship of length L and top height H */
  public static double hitProb(double L, double H, double sev, int danger) {
    double r = captureRadius(H); return Math.min(1, (L + 2 * r) / cellWidth(sev)) * (1 - Math.exp(-r / depthScale(danger)));
  }
  public static double energy(double u, double sev) { return (0.4 + 1.0 * u) * (0.7 + 0.15 * sev); }
  public static double igniteProb(double Q, double rain) { return 1 - Math.exp(-1.6 * Q * (1 - 0.6 * Math.max(0, Math.min(1, rain)))); }

  /** the ship's length (x extent of its live blocks) and the height of its highest live mast over the water; null for a wreck */
  public static double[] sizeOf(Body b, World S) { return size(b, S); }
  static double[] size(Body b, World S) {
    if (b.debris || b.sunk || b.dead) return null;
    double lo = 1e18, hi = -1e18; for (Blk bl : b.blocks) if (bl.alive) for (double[] q : b.worldPts(bl)) { lo = Math.min(lo, q[0]); hi = Math.max(hi, q[0]); }
    if (lo > hi) return null; double top = 1e18, tx = (lo + hi) / 2;
    for (Mast m : b.masts) if (m.alive) { double[] t = b.worldOf(m.x, m.y - m.h); if (t[1] < top) { top = t[1]; tx = t[0]; } }
    if (top > 1e17) for (Blk bl : b.blocks) if (bl.alive) for (double[] q : b.worldPts(bl)) if (q[1] < top) { top = q[1]; tx = q[0]; }
    return new double[] { hi - lo, Math.max(30, S.surfaceY(tx) - top), (lo + hi) / 2, tx };
  }

  /** one strike of the storm: choose its point, find the ship it hits (if any) and do the damage. Returns the ship hit or null; w.boltX is set to where the bolt shows on the screen. */
  public static Body resolve(World S, Weather w, double camX, double camZ, Random rnd) {
    double Wc = cellWidth(w.sev), centre = S.player != null ? S.player.x : camX;
    double X = centre + (rnd.nextDouble() - 0.5) * Wc, Z = -depthScale(w.danger) * Math.log(1 - rnd.nextDouble());
    Body hit = null; double hitX = X, best = 1e18;
    for (Body b : S.bodies) { double[] sz = size(b, S); if (sz == null) continue; double r = captureRadius(sz[1]); double dx = Math.abs(X - sz[2]);
      if (Z < r && dx < sz[0] / 2 + r && dx < best) { best = dx; hit = b; hitX = sz[3]; } }
    if (hit == null) return null;                    // a miss falls somewhere in the open sea: the bolt the sky drew stays where it was drawn
    double sx = 640 + (hitX - camX) * camZ; w.boltX = Math.max(0.03, Math.min(0.97, sx / 1280));          // a hit: the bolt comes down on the mast
    strike(S, w, hit, hitX, rnd); return hit;
  }

  static void strike(World S, Weather w, Body b, double hx, Random rnd) {
    double Q = energy(rnd.nextDouble(), w.sev), pi = igniteProb(Q, w.rain());
    Mast m = null; double d = 1e18; for (Mast k : b.masts) if (k.alive) { double[] t = b.worldOf(k.x, k.y - k.h); double dd = Math.abs(t[0] - hx); if (dd < d) { d = dd; m = k; } }
    double[] at; if (m != null) at = b.worldOf(m.x, m.y - m.h); else at = new double[] { hx, S.surfaceY(hx) - 40 };
    S.fx(at[0], at[1], 2.2, 0.45, "210;225;255");
    double[] foot = m != null ? b.worldOf(m.x, m.y) : at;
    boolean lit = false;
    if (m != null) { Combat.hitMast(b, m, 0.6 * Q * m.maxHp); if (m.alive && rnd.nextDouble() < pi) { Combat.ignite(b, "mast", m, FIRE); lit = true; } }
    for (Blk bl : new ArrayList<>(b.blocks)) { if (!bl.alive) continue; double[][] p = b.worldPts(bl); double cx = 0, cy = 0; for (double[] q : p) { cx += q[0]; cy += q[1]; } cx /= p.length; cy /= p.length;
      double dist = Math.hypot(cx - foot[0], cy - foot[1]); if (dist > 140) continue;
      Combat.hitBlock(b, bl, 0.12 * Q * bl.maxHp, null); if (bl.alive && rnd.nextDouble() < 0.6 * pi * Math.exp(-dist / 90)) { Combat.ignite(b, "block", bl, FIRE); lit = true; } }
    b.elecT = 0; b.elecQ = Q; b.shocked.clear(); b.sparkT = 0;                 // every piece of iron on the ship now carries the charge
    S.say(b.player ? (lit ? "Lightning strikes our ship - fire!" : "Lightning strikes our ship!") : (lit ? "Lightning sets a ship ablaze!" : "Lightning strikes a ship!"));
  }

  // ---------------------------------------------------------------- the iron carries the current
  /** the charge left on the iron t seconds after the strike: a quick exponential decay, c = exp(-t / TAU) */
  public static final double TAU = 1.5, SHOCK_LO = 0.4, SHOCK_HI = 1.9, CUT = 0.08;
  public static double charge(double t) { return Math.exp(-t / TAU); }
  /** Real conductivities in S/m (20 C): wrought iron 1.0e7 (resistivity ~1.0e-7 ohm m), crucible steel 5.5e6, gun bronze 6.7e6, cast iron 1.1e6; oak 1e-11 when dry (an insulator, 1e11 ohm m)
   *  and about 1e-2.5 when soaked with spray and rain; seawater 4.8. A path takes a share  e = s / (s + S_HALF)  of the surge that crosses it (S_HALF = 1e5 S/m: the conductivity
   *  of the sooty, wet rigging and the sea return that compete with it): every metal is ~1, wood is ~1e-8, so only the metal is "electrified". e is then divided by the value for
   *  wrought iron, so the iron of the hull is exactly 1 and the ratios between the metals are real (cast iron 0.93, bronze 1.0). */
  public static final double S_IRON = 1.0e7, S_STEEL = 5.5e6, S_BRONZE = 6.7e6, S_CAST = 1.1e6, S_OAK_DRY = 1e-11, S_OAK_WET = 3e-3, S_HALF = 1e5;
  public static double share(double sigma) { return sigma / (sigma + S_HALF); }
  public static double rel(double sigma) { return share(sigma) / share(S_IRON); }
  public static double woodSigma(double rain) { return Math.pow(10, Math.log10(S_OAK_DRY) + (Math.log10(S_OAK_WET) - Math.log10(S_OAK_DRY)) * Math.max(0, Math.min(1, rain))); }
  /** a touch at charge c on a path of conductivity s does  rho * maxHp  with  rho = c * rel(s) * U(0.4, 1.9): at full charge on iron 60% of the touches are deadly (rho >= 1:
   *  (1.9 - 1) / (1.9 - 0.4) = 0.6), and the deadly window closes when c * 1.9 < 1, i.e. 0.96 s after the strike; later touches only burn */
  public static double shockRatio(double c, double rel, double u) { return c * rel * (SHOCK_LO + (SHOCK_HI - SHOCK_LO) * u); }
  public static double shockRatio(double c, double u) { return shockRatio(c, 1, u); }
  static boolean ironBlock(Blk bl) { return bl.alive && bl.wood >= 0 && bl.wood < Timbers.STRUCT_MATS.size() && Timbers.STRUCT_MATS.get(bl.wood).iron; }
  /** how strongly this crew member is in touch with electrified metal: rel() of the best piece he stands on, leans on or works at (0 = none). Guns count as cast iron. */
  static double touching(Body b, Crew c) {
    if (c.dead() || c.inWater) return 0; double k = Crew.K(), best = 0;
    for (Blk bl : b.blocks) if (ironBlock(bl) && (Geo.pointInPoly(bl.pts, c.x, c.y + 8 * k, 4) || Geo.pointInPoly(bl.pts, c.x, c.y - 10 * k, 4))) best = Math.max(best, rel(S_IRON));
    for (Body.Gun g : b.cannons) if (g.alive && Math.hypot(g.mx - c.x, g.my - c.y) < 26 * k) best = Math.max(best, rel(S_CAST));
    return best;
  }
  public static void update(Body b, double dt, Random rnd) {
    if (b.elecT > 6 || b.squad == null) return; b.elecT += dt; double c = charge(b.elecT); if (c < CUT) { b.elecT = 1e9; return; }
    World S = World.S; b.sparkT -= dt;
    if (b.sparkT <= 0) { b.sparkT = 0.12; for (Blk bl : b.blocks) if (ironBlock(bl) && rnd.nextDouble() < 0.25) { double[] w = b.worldOf(bl.pts[0][0], bl.pts[0][1]); S.fx(w[0], w[1], 0.5 + c, 0.18, "190;215;255"); }
      for (Body.Gun g : b.cannons) if (g.alive && rnd.nextDouble() < 0.4) { double[] w = b.cannonPos(g); S.fx(w[0], w[1], 0.6 + c, 0.18, "190;215;255"); } }
    ArrayList<Crew> all = new ArrayList<>(b.squad.crew); all.addAll(b.squad.guests); if (b.squad.captain != null) all.add(b.squad.captain);
    int dead = 0; boolean cap = false, hurt = false;
    for (Crew m : all) { if (b.shocked.contains(m)) continue; double e = touching(b, m); if (e <= 0) continue; b.shocked.add(m);
      boolean was = !m.dead(); m.shock(shockRatio(c, e, rnd.nextDouble()) * m.maxHp); hurt = true; if (was && m.dead()) { dead++; if (m == b.squad.captain) cap = true; } }
    if (hurt) S.say(cap ? "The captain is struck dead by the current!" : dead > 0 ? "The current through the iron kills " + dead + (dead == 1 ? " sailor!" : " sailors!") : "The current through the iron shocks the crew!");
  }
}
