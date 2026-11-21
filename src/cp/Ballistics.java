package cp;

import java.util.*;
import static cp.Data.*;
import static cp.Geo.clamp;

/** Air drag and shot solving (core.js, "air drag" section). */
public final class Ballistics {
  private Ballistics() {}
  public static final double DRAG_VREF = 1000, VCAP = 9000;

  /** a shot's flight. level: until it is back at height 0 -> {x, t}; otherwise until x = X -> {y, t}; null if it never gets there */
  public static double[] ballFlight(double k, double v, double angRad, double X, boolean level) {
    double dt = 1.0 / 60, x = 0, y = 0, vx = v * Math.cos(angRad), vy = v * Math.sin(angRad), t = 0;
    for (int i = 0; i < 2400; i++) {
      double f = 1 / (1 + k * Jx.hypot(vx, vy) * dt); vx *= f; vy *= f; vy -= PXG * dt;
      double nx = x + vx * dt, ny = y + vy * dt;
      if (level) { if (ny < 0 && vy < 0) return new double[] { x + (nx - x) * (y / (y - ny)), t }; }
      else if (nx >= X) { double u = (X - x) / (nx - x); return new double[] { y + (ny - y) * u, t + dt * u }; }
      else if (vx <= 0.5 || (ny < -4000 && vy < 0)) return null;
      x = nx; y = ny; t += dt;
    }
    return null;
  }

  private static final HashMap<String, Double> DK0 = new HashMap<>();
  /** the drag k (1/px) that, at DRAG_VREF px/s and 45 degrees, throws exactly r times the vacuum range */
  public static double dragK0(double r) {
    String key = String.format(Locale.ROOT, "%.4f", r); Double hit = DK0.get(key); if (hit != null) return hit;
    double target = r * DRAG_VREF * DRAG_VREF / PXG, lo = 0, hi = 0.05;
    for (int i = 0; i < 40; i++) { double m = (lo + hi) / 2; double[] rg = ballFlight(m, DRAG_VREF, Math.PI / 4, 0, true); if (rg != null && rg[0] > target) lo = m; else hi = m; }
    double v = (lo + hi) / 2; DK0.put(key, v); return v;
  }

  /** drag is a property of the shot, in every gun: the air slows a body in proportion to its cross-section over its mass, so a light, wide shot (bar, chain, pellets) is slowed hard and a heavy, dense one (a big stone, a Rodman shot) hardly at all.
   *  bc = mass / (pi r2) in kg per m2; the round shot (5.4 kg, 60 mm radius) is the reference and takes the gun's own drag unchanged. */
  public static final double BC_REF = 5.4 / (Math.PI * 0.06 * 0.06);
  public static double bc(Ammo a) { double rad = a.rad, kg = a.kg; if (a.index >= 0 && a.index < SHOT_PHYS.length) { rad = SHOT_PHYS[a.index][0]; kg = SHOT_PHYS[a.index][1]; } return kg / (Math.PI * rad * rad); }
  /** how many times the round shot's drag this shot feels (0.25 to 5) */
  public static double dragMul(Ammo a) { return a == null ? 1 : clamp(BC_REF / bc(a), 0.25, 5); }

  private static final HashMap<String, double[]> DF = new HashMap<>();
  /** {k: drag per px, boost: muzzle speed multiplier} for one gun firing one kind of shot */
  public static double[] dragFor(Cannon ct, Ammo am) {
    Ammo a = am == null ? AMMO_ITEMS[0] : am; String key = ct.name + "|" + a.name; double[] o = DF.get(key); if (o != null) return o;
    double r = ct.dr == 0 ? 1 : ct.dr, base = a.spd * ct.spd * VMUL * 1000;
    if (r >= 1) o = new double[] { 0, 1 };
    else { double boost = clamp(1 / Math.sqrt(r), 1, Math.max(1, VCAP / base)), vref = base * boost; o = new double[] { dragK0(r) * (DRAG_VREF * DRAG_VREF) / (vref * vref), boost }; }
    o[0] *= dragMul(a); DF.put(key, o); return o;
  }

  /** a shot's height error at the target: >= 0 means it passes at or above `up` */
  private static double miss(double k, double v, double ang, double X, double up) { double[] f = ballFlight(k, v, ang, X, false); return f != null ? f[0] - up : -1e9; }
  private static double[] hit(double k, double ddx, double v, double ang, double X) { double[] f = ballFlight(k, v, ang, X, false); return new double[] { ang, v, f != null ? f[1] : ddx / (v * Math.cos(ang)) }; }

  /** the speed and elevation that land a shot with air drag on a target ddx away and `up` higher; {angRad, v, t} or null */
  public static double[] dragSolve(double k, double vmax, double e0, double e1, double ddx, double up) {
    double X = ddx;
    if (e0 == e1) {
      double th = e0 * RAD; if (miss(k, vmax, th, X, up) < 0) return null;
      double lo = 100, hi = vmax; for (int i = 0; i < 28; i++) { double m = (lo + hi) / 2; if (miss(k, m, th, X, up) < 0) lo = m; else hi = m; }
      return hit(k, ddx, Math.max(hi, 100), th, X);
    }
    double a0 = Math.max(e0, 1), a1 = Math.min(e1, 89);
    double vmin = Math.sqrt(PXG * (up + Math.sqrt(up * up + X * X))) * 0.98;
    if (vmin > vmax) return null;
    { boolean any = false; for (double a = a0; a <= a1 + 1.99 && !any; a += 2) if (miss(k, vmax, Math.min(a, a1) * RAD, X, up) >= 0) any = true; if (!any) return null; }
    for (double v = 500 + 60 * Math.max(0, Math.floor((vmin - 500) / 60)); v <= vmax + 59; v += 60) {
      double vv = Math.min(v, vmax), pa = a0, pf = miss(k, vv, a0 * RAD, X, up);
      for (double a = a0 + 2; a <= a1 + 1.99; a += 2) {
        double an = Math.min(a, a1), f = miss(k, vv, an * RAD, X, up);
        if ((pf < 0) != (f < 0) && pf > -1e8) {
          double lo = pa, hi = an, fl = pf;
          for (int i = 0; i < 14; i++) { double m = (lo + hi) / 2, fm = miss(k, vv, m * RAD, X, up); if ((fm < 0) == (fl < 0)) { lo = m; fl = fm; } else hi = m; }
          return hit(k, ddx, vv, (lo + hi) / 2 * RAD, X);
        }
        pa = an; pf = f; if (an >= a1) break;
      }
      if (vv >= vmax) break;
    }
    return null;
  }

  /** a shot rubs the barrel on its way out (degrees per second of spin) */
  public static double barrelSpin(double aimDeg) {
    double a = aimDeg * RAD, dir = Math.cos(a) >= 0 ? 1 : -1, up = Math.atan2(-Math.sin(a), Math.abs(Math.cos(a))) / RAD;
    return dir * (clamp(up / 45, -2, 2) * 300 * (0.7 + Rng.random() * 0.6) + (Rng.random() - 0.5) * 260);
  }

  /** dry sliding friction of a shot on a bore, by the barrel's metal and the shot's material (rough textbook values) */
  public static double friction(String metal, String mat) {
    int m = "bronze".equals(metal) ? 0 : "wrought iron".equals(metal) ? 2 : "steel".equals(metal) ? 3 : 1;             // bronze, cast iron, wrought iron, steel
    double[] row;
    switch (mat == null ? "iron" : mat) {
      case "stone": row = new double[] { 0.50, 0.60, 0.65, 0.55 }; break;      // rough rock on metal grips hardest
      case "steel": row = new double[] { 0.27, 0.36, 0.40, 0.33 }; break;
      case "lead": row = new double[] { 0.22, 0.30, 0.32, 0.28 }; break;       // soft lead smears and slides
      case "copper": row = new double[] { 0.25, 0.30, 0.32, 0.27 }; break;
      case "wood": row = new double[] { 0.22, 0.25, 0.26, 0.24 }; break;       // a wooden sabot or a wad
      default: row = new double[] { 0.28, 0.42, 0.45, 0.38 }; }                // iron
    return row[m];
  }
  /** the spin a shot has on leaving the barrel (degrees per second, + = clockwise on screen when it flies right). It rubs the bore: pressed on the lower wall by its weight (topspin, most when the barrel is level) or bounced up
   *  against the upper wall by the gas (backspin), so the sign is mostly down-the-bore-roll with a random bounce. Size = friction x looseness of the fit x muzzle speed / ball radius, the same for every gun and every shot. */
  public static double exitSpin(Cannon ct, Ammo am, double speed, double rBall, double aimDeg) {
    double mu = friction(ct.metal, am.mat), loose = clamp(ct.wind * 8, 0.2, 1.5), a = aimDeg * RAD, dir = Math.cos(a) >= 0 ? 1 : -1;
    double roll = 0.6 * Math.abs(Math.cos(a)), bounce = (Rng.random() + Rng.random() + Rng.random() - 1.5) * 1.6;
    double w = dir * (roll + bounce) * mu * 0.12 * loose * speed / Math.max(2, rBall);
    return clamp(w / RAD, -1500, 1500);
  }

  // ---- aiming so that the mouse is the highest point of the arc
  /** the direction (rad above level) from the muzzle to the highest point of a shot fired at elevation th with muzzle speed v and air drag k */
  static double apexDir(double th, double k, double v) {
    double dt = 1.0 / 120, x = 0, y = 0, vx = v * Math.cos(th), vy = v * Math.sin(th);
    for (int i = 0; i < 6000; i++) { vy -= PXG * dt; x += vx * dt; y += vy * dt; if (k > 0) { double f = 1 / (1 + k * Jx.hypot(vx, vy) * dt); vx *= f; vy *= f; } if (vy <= 0) break; }
    return Math.atan2(y, x);
  }
  private static final HashMap<Long, Double> APEX = new HashMap<>();
  /** the elevation (rad) the barrel needs so that the highest point of the ball's arc lies in the direction `al` (rad above level) from the gun. In a vacuum tan(elevation) = 2 tan(al) whatever the speed; with air drag it is found by bisection (cached) */
  public static double apexElev(double al, double k, double v) {
    if (al >= Math.PI / 2 - 1e-4) return Math.PI / 2; if (al <= 0) return 0;
    if (k <= 0) return Math.atan(2 * Math.tan(al));
    long key = Math.round(Math.toDegrees(al) * 8) * 1000003L + Float.floatToIntBits((float) k) * 31L + Float.floatToIntBits((float) v); Double c = APEX.get(key); if (c != null) return c;
    double lo = al, hi = Math.PI / 2 - 1e-3; for (int i = 0; i < 20; i++) { double m = (lo + hi) / 2; if (apexDir(m, k, v) < al) lo = m; else hi = m; }
    double r = (lo + hi) / 2; if (APEX.size() > 8000) APEX.clear(); APEX.put(key, r); return r;
  }
}
