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
    S.say(b.player ? (lit ? "Lightning strikes our ship - fire!" : "Lightning strikes our ship!") : (lit ? "Lightning sets a ship ablaze!" : "Lightning strikes a ship!"));
  }
}
