package cp;

import java.util.*;

/** What is not bolted down inside a ship, moving in the hull's frame under gravity (the tilt of the hull turns gravity): furniture slides and falls, bunks tear loose at a steep tilt,
 *  hammocks hang from their ropes and swing, and whatever gets out through a hole is gone (lost to the water). Runtime only: the saved design is never changed. */
public final class Loose {
  public static final double G = 980, MU_F = 0.55, MU_BUNK = 1.9, MU_K = 0.35;   // px/s^2 (about the game's gravity), static friction of furniture / of a bunk's bolts, sliding friction
  public static final int REST = 0, SLIDE = 1, FALL = 2, GONE = 3, CEIL = 4;
  public final Design d; public final int nf, nb;
  public final double[] fx, fy, fvx, fvy, fa, fav, fpy; public final int[] fm;                  // furniture: offset from the design spot, velocity, mode
  public final double[] bx, by, bvx, bvy; public final int[] bm; public final boolean[] bLoose;   // bunk beds (a bunk is bolted until it breaks loose)
  public final int[] rackN, rackKind;                                              // shot lying in each rack (slots used) and what it is (an index of GunCrew.KINDS; -1 empty)
  public final double[] hp, hw;                                                      // hammock swing angle (hull frame, 0 = hanging straight down in the hull) and its rate
  double prevW; boolean first = true;
  public final ArrayList<double[]> hits = new ArrayList<>();                          // {x, y, ux, uy, impact} an item that struck the hull hard enough to count: unit direction of travel, impact = size x speed^2 term
  public final ArrayList<double[]> lost = new ArrayList<>();                          // {x, y} in hull coordinates of what went overboard this step (for a splash)
  public int gone;

  public Loose(Design d) {
    this.d = d; nf = d.furn.size(); nb = d.beds.size();
    fx = new double[nf]; fy = new double[nf]; fvx = new double[nf]; fvy = new double[nf]; fm = new int[nf]; fa = new double[nf]; fav = new double[nf]; fpy = new double[nf]; java.util.Arrays.fill(fpy, Double.NaN);
    bx = new double[nb]; by = new double[nb]; bvx = new double[nb]; bvy = new double[nb]; bm = new int[nb]; bLoose = new boolean[nb];
    hp = new double[nb]; hw = new double[nb]; rackN = new int[nf]; rackKind = new int[nf]; java.util.Arrays.fill(rackKind, -1);
  }
  public boolean fits(Design dd) { return dd == d && d.furn.size() == nf && d.beds.size() == nb; }
  public static boolean gone(int mode) { return mode == GONE; }

  /** one step: ang = the hull's angle, w = its angular speed, solid = is there planking at this hull point (items bounce off a closed side, and are lost through a hole) */
  public void step(double dt, double ang, double w, java.util.function.BiPredicate<Double, Double> solid) {
    dt = Math.min(dt, 0.05); double s = Math.sin(ang), c = Math.cos(ang), alpha = first ? 0 : (w - prevW) / Math.max(dt, 1e-3); prevW = w; first = false; lost.clear(); hits.clear();
    for (int i = 0; i < nf; i++) { Design.Furn f = d.furn.get(i); Furniture.Type t = Furniture.of(f.t); if (t == null) continue;
      if (t.hang) {   // hung from the deckhead above: swings like a hammock (and is lost with its hooks only if the hull is gone: it stays)
        if (Double.isNaN(fpy[i])) { double[] col = Interior.hullColumn(d, f.x); fpy[i] = col == null ? f.y - 40 : Nav.ceilingAbove(d, f.x, f.y + 1, col[0]); }
        double wn = 2.6, dm = 0.7, tgt = Math.max(-1.0, Math.min(1.0, ang)); fav[i] += (-wn * wn * (fa[i] - tgt) - dm * fav[i] - alpha) * dt; fa[i] += fav[i] * dt; if (Math.abs(fa[i]) > 1.1) { fa[i] = Math.signum(fa[i]) * 1.1; fav[i] *= -0.3; } continue; }
      area = t.w * t.h; double[] r = item(fx[i], fy[i], fvx[i], fvy[i], fm[i], f.x, f.y, t.h, MU_F, true, s, c, dt, solid); fx[i] = r[0]; fy[i] = r[1]; fvx[i] = r[2]; fvy[i] = r[3]; int was = fm[i]; fm[i] = (int) r[4];
      if (fm[i] == FALL) { if (was != FALL) fav[i] = (i % 2 == 0 ? 1 : -1) * (1.5 + (i % 3) * 0.7) * Math.signum(fvx[i] == 0 ? 1 : fvx[i]); fa[i] += fav[i] * dt; } else { fav[i] = 0; fa[i] *= Math.exp(-14 * dt); }   // tumbles in the air, settles on landing
      if (fm[i] == GONE && was != GONE) { lost.add(new double[] { f.x + fx[i], f.y + fy[i] }); gone++; } }
    for (int i = 0; i < nb; i++) { Design.Bed b = d.beds.get(i);
      if (b.hammock) { double wn = 3.2, dm = 0.9, tgt = Math.max(-1.1, Math.min(1.1, ang)); hw[i] += (-wn * wn * (hp[i] - tgt) - dm * hw[i] - alpha) * dt; hp[i] += hw[i] * dt; if (Math.abs(hp[i]) > 1.2) { hp[i] = Math.signum(hp[i]) * 1.2; hw[i] *= -0.3; } continue; }
      if (!bLoose[i] && (c < 0.12 || Math.abs(s) > MU_BUNK * c)) { bLoose[i] = true; bm[i] = c < 0.12 ? FALL : SLIDE; }
      if (!bLoose[i]) continue;
      area = Nav.BED_W * Nav.BED_H; double[] r = item(bx[i], by[i], bvx[i], bvy[i], bm[i], b.x, b.y, Nav.BED_H, MU_F * 0.8, false, s, c, dt, solid); bx[i] = r[0]; by[i] = r[1]; bvx[i] = r[2]; bvy[i] = r[3]; int was = bm[i]; bm[i] = (int) r[4]; if (bm[i] == GONE && was != GONE) { lost.add(new double[] { b.x + bx[i], b.y + by[i] }); gone++; } }
  }

  /** striking the side of the hull: counts when the thing is big and fast (impact grows with its size and the square of its speed) */
  void bump(double x, double y, double vx, double vy, double h) { double v = Math.hypot(vx, vy), imp = area / 100 * (v / 100) * (v / 100); if (imp > IMPACT_MIN && v > 1) hits.add(new double[] { x, y - h / 2, vx / v, vy / v, imp }); }
  public static final double IMPACT_MIN = 120;
  /** a piece of height h standing at (x0 + ox, y0 + oy) (bottom centre); returns {ox, oy, vx, vy, mode} */
  double area = 1000;
  double[] item(double ox, double oy, double vx, double vy, int m, double x0, double y0, double h, double mu, boolean slidable, double s, double c, double dt, java.util.function.BiPredicate<Double, Double> solid) {
    if (m == GONE) return new double[] { ox, oy, 0, 0, GONE };
    double x = x0 + ox, y = y0 + oy;
    if (m == REST) { if (c > 0.05 && Math.abs(s) <= mu * c) return new double[] { ox, oy, 0, 0, REST }; m = c > 0.05 ? SLIDE : FALL; }
    if (m == CEIL) { if (c < -0.05) return new double[] { ox, oy, 0, 0, CEIL }; m = FALL; }
    if (m == SLIDE) {
      if (c <= 0.05) m = FALL; else {
        double a = G * (s - Math.signum(Math.abs(vx) < 1 ? s : vx) * MU_K * c); vx += a * dt; if (Math.abs(vx) < 3 && Math.abs(s) <= mu * c) return new double[] { x - x0, y - y0, 0, 0, REST };
        double nx = x + vx * dt; if (Nav.walled(d, x, y, nx, y)) { vx *= -0.25; nx = x; } double[] col = Interior.hullColumn(d, nx);
        if (col == null) { if (solid.test(nx, y)) { bump(nx, y, vx, 0, h); vx *= -0.3; nx = x; } else return new double[] { nx - x0, y - y0, vx, 0, GONE }; }
        double fl = Nav.surfaceNear(d, nx, y, 7);
        if (Double.isNaN(fl)) { double bot = Nav.floorY(d, nx); if (!Double.isNaN(bot) && bot < y - 7 && bot > y - 90) { bump(nx, y, vx, 0, h); vx *= -0.3; fl = y; nx = x; } else { x = nx; m = FALL; vy = 0; } }   // the hull's bottom rising steeply ahead is a side to strike
        if (m == SLIDE) { x = nx; y = Double.isNaN(fl) ? y : fl; }
        if (m == SLIDE) return new double[] { x - x0, y - y0, vx, 0, SLIDE };
      }
    }
    // FALL: free flight under the hull-frame gravity
    vx += G * s * dt; vy += G * c * dt; double nx = x + vx * dt, ny = y + vy * dt; if (Nav.walled(d, x, y, nx, y)) { vx *= -0.25; nx = x; } double[] col = Interior.hullColumn(d, nx);
    if (col == null) { if (solid.test(nx, ny)) { bump(nx, ny, vx, vy, h); vx *= -0.3; nx = x; } else return new double[] { nx - x0, ny - y0, vx, vy, GONE }; }
    if (vy > 0) { double fl = Nav.surfaceNear(d, nx, ny, Math.max(4, vy * dt + 3)); if (!Double.isNaN(fl) && ny >= fl - 1 && y <= fl + 2) return new double[] { nx - x0, fl - y0, vx * 0.6, 0, c > 0.05 ? SLIDE : REST }; }
    else if (col != null) { double top = Nav.ceilingAbove(d, nx, ny - h, col[0]); if (ny - h <= top) return new double[] { nx - x0, top + h - y0, 0, 0, CEIL }; }
    if (col != null && ny > col[1] + 2) { bump(nx, ny, vx, vy, h); }
    if (col != null && ny > col[1] + 2) return new double[] { nx - x0, col[1] - Nav.FLOOR_IN - y0, 0, 0, c > 0 ? SLIDE : CEIL };
    return new double[] { nx - x0, ny - y0, vx, vy, FALL };
  }
}
