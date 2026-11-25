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
  // ---- guns: a gun on wheels or a timber bed is held by its breeching rope and tackles; when they part it slides, rolls and falls like any loose weight
  public final int ng; public final double[] gx, gy, gvx, gvy, gBrk, gTk, gStill; public final int[] gm; public final boolean[] gLoose, gBrkOff, gTkOff;
  public static final double[] ROPES = { 3, 4, 5, 6, 8, 10, 12, 15, 20 };           // rope thicknesses on offer (cm)
  public static final double AUTO_MAX = 10, RLEN = 22;                                 // the heaviest rope a gun comes with from the yard (cm), the slack of the breeching rope (px)
  public static boolean wheeled(Data.Cannon t) { return (t.cls & Data.C_MO) == 0; }          // mortars sit on timber beds; every other gun is on a carriage with wheels or trucks
  /** the rope thickness (cm) that is used: the one set on the mount, or the thinnest that holds the gun comfortably (never above AUTO_MAX: the very heavy guns need a thicker one set by hand) */
  public static double ropeD(Design.Mount m, Data.Cannon t) {
    if (m.rope > 0) return m.rope; double need = Math.max(Interior.gunWeight(t) * 0.9 / 2.0, Interior.gunRecoil(t) * 1.8 / 4.0);
    for (double d : ROPES) if (d * d >= need && d <= AUTO_MAX) return d; return AUTO_MAX;
  }
  public static double tackleCap(Design.Mount m, Data.Cannon t) { double d = ropeD(m, t); return 2.0 * d * d * (1 + 0.5 * m.ties); }
  public static double breechCap(Design.Mount m, Data.Cannon t) { double d = ropeD(m, t); return 4.0 * d * d * (1 + 0.5 * m.ties); }
  /** how steep the deck may be before the tackles part: sin(heel) the gun's tackles hold (rolling adds to it) */
  public static double holdsSin(Design.Mount m, Data.Cannon t) { return Math.min(1.5, tackleCap(m, t) / Math.max(1, Interior.gunWeight(t))); }
  /** lamps and candles: what each stands on (index of a table or chest; -1 the floor; -2 not worked out yet), where it sits on it, how fast it slides, and whether its flame is out */
  public final int[] lsup; public final double[] lrel, lvx; public final boolean[] out;
  /** tipping of the lamps and candles: lean angle (rad, hull frame) and its rate, and the state: 0 standing, 1 toppling, 2 lying */
  public final double[] ta, tw; public final int[] ts; final java.util.Random rnd = new java.util.Random(7);
  public final ArrayList<double[]> spills = new ArrayList<>();                         // {x, y, kind (0 candle, 1 oil lamp)} a lit lamp or candle that fell and landed
  public final ArrayList<String> news = new ArrayList<>();                            // what to tell the player (a rope parted, a gun went over the side)
  double prevW, alphaNow; boolean first = true;
  public final ArrayList<double[]> hits = new ArrayList<>();                          // {x, y, ux, uy, impact} an item that struck the hull hard enough to count: unit direction of travel, impact = size x speed^2 term
  public final ArrayList<double[]> lost = new ArrayList<>();                          // {x, y} in hull coordinates of what went overboard this step (for a splash)
  public int gone;

  public Loose(Design d) {
    this.d = d; nf = d.furn.size(); nb = d.beds.size();
    fx = new double[nf]; fy = new double[nf]; fvx = new double[nf]; fvy = new double[nf]; fm = new int[nf]; fa = new double[nf]; fav = new double[nf]; fpy = new double[nf]; java.util.Arrays.fill(fpy, Double.NaN);
    bx = new double[nb]; by = new double[nb]; bvx = new double[nb]; bvy = new double[nb]; bm = new int[nb]; bLoose = new boolean[nb];
    ng = d.mounts.size(); gx = new double[ng]; gy = new double[ng]; gvx = new double[ng]; gvy = new double[ng]; gBrk = new double[ng]; gTk = new double[ng]; gStill = new double[ng]; gm = new int[ng]; gLoose = new boolean[ng]; gBrkOff = new boolean[ng]; gTkOff = new boolean[ng];
    hp = new double[nb]; hw = new double[nb]; rackN = new int[nf]; rackKind = new int[nf]; java.util.Arrays.fill(rackKind, -1);
    ta = new double[nf]; tw = new double[nf]; ts = new int[nf]; lsup = new int[nf]; java.util.Arrays.fill(lsup, -2); lrel = new double[nf]; lvx = new double[nf]; out = new boolean[nf];
  }
  public boolean fits(Design dd) { return dd == d && d.furn.size() == nf && d.beds.size() == nb && d.mounts.size() == ng; }
  /** a shock through the ship (a gun fired, a ball struck): every standing lamp and candle is knocked and rocks on its base; a tall narrow one may go over */
  public void jolt(double k) {
    for (int i = 0; i < nf && i < d.furn.size(); i++) { Design.Furn f = d.furn.get(i); Furniture.Type t = Furniture.of(f.t); if (t == null || t.hang || Furniture.light(t) == null || ts[i] != 0 || out[i]) continue; tw[i] += (rnd.nextBoolean() ? 1 : -1) * k * (0.6 + rnd.nextDouble()) * 7 * 8.75 / Math.max(8, t.h * 0.5); }
  }
  /** the lean at which a lamp or candle goes over: its base is about half as wide as the piece is, so tall and thin ones go first */
  static double tipLimit(Furniture.Type t) { return Math.atan(0.5 * t.w / (t.h * 0.5)); }
  /** the piece a lamp or candle stands on (its foot on the top of it), or -1 for the floor */
  int supportOf(int i) {
    Design.Furn f = d.furn.get(i); int best = -1; double bt = 1e18;
    for (int j = 0; j < nf; j++) { if (j == i) continue; Design.Furn g = d.furn.get(j); Furniture.Type tj = Furniture.of(g.t); if (tj == null || tj.hang || Furniture.light(tj) != null) continue;
      double top = g.y - tj.h + 2; if (Math.abs(f.x - g.x) <= tj.w / 2 && Math.abs(f.y - top) < 7 && top < bt) { best = j; bt = top; } }
    return best;
  }
  public static boolean gone(int mode) { return mode == GONE; }

  /** one step: ang = the hull's angle, w = its angular speed, solid = is there planking at this hull point (items bounce off a closed side, and are lost through a hole) */
  public void step(double dt, double ang, double w, java.util.function.BiPredicate<Double, Double> solid) {
    dt = Math.min(dt, 0.05); double s = Math.sin(ang), c = Math.cos(ang), alpha = first ? 0 : (w - prevW) / Math.max(dt, 1e-3); prevW = w; first = false; alphaNow = alpha; lost.clear(); hits.clear();
    for (int i = 0; i < nf; i++) { Design.Furn f = d.furn.get(i); Furniture.Type t = Furniture.of(f.t); if (t == null) continue;
      if (t.hang) {   // hung from the deckhead above: swings like a hammock (and is lost with its hooks only if the hull is gone: it stays)
        if (Double.isNaN(fpy[i])) { double[] col = Interior.hullColumn(d, f.x); fpy[i] = col == null ? f.y - 40 : Nav.ceilingAbove(d, f.x, f.y + 1, col[0]); }
        double wn = 2.6, dm = 0.7, tgt = Math.max(-1.0, Math.min(1.0, ang)); fav[i] += (-wn * wn * (fa[i] - tgt) - dm * fav[i] - alpha) * dt; fa[i] += fav[i] * dt; if (Math.abs(fa[i]) > 1.1) { fa[i] = Math.signum(fa[i]) * 1.1; fav[i] *= -0.3; } continue; }
      double[] Lg = Furniture.light(t);
      if (Lg != null && !out[i] && ts[i] < 2) {       // tipping: rocks on its base after a shock; over the limit (or on a steeply leaning deck) it topples
        double lim = tipLimit(t);
        if (ts[i] == 0) { tw[i] += (-196 * ta[i] - 6 * tw[i] - alpha * 0.5) * dt; ta[i] += tw[i] * dt; if (Math.abs(ta[i]) > lim || Math.abs(ang) > lim * 1.15) { ts[i] = 1; if (Math.abs(ta[i]) < 0.02) ta[i] = Math.signum(Math.abs(ang) > 0.01 ? ang : 1) * 0.03; tw[i] = Math.signum(ta[i]) * Math.max(0.5, Math.abs(tw[i])); } }
        else { tw[i] += Math.signum(ta[i]) * 28 * dt; ta[i] += tw[i] * dt; if (Math.abs(ta[i]) >= 1.5) { ta[i] = Math.signum(ta[i]) * 1.5; ts[i] = 2; out[i] = true; spills.add(new double[] { f.x + fx[i] + Math.signum(ta[i]) * t.h * 0.4, f.y + fy[i], t.id.equals("candle") ? 0 : 1 }); } }
      }
      if (Lg != null && lsup[i] == -2) { lsup[i] = supportOf(i); if (lsup[i] >= 0) lrel[i] = f.x - d.furn.get(lsup[i]).x; }
      if (Lg != null && lsup[i] >= 0) {                      // standing on a table or chest: it goes with it, slides on it when the deck leans, and goes off its edge
        int j = lsup[i]; Design.Furn g = d.furn.get(j); Furniture.Type tj = Furniture.of(g.t);
        if (fm[j] == GONE || fm[j] == FALL) { fx[i] = g.x + fx[j] + lrel[i] - f.x; fy[i] = fy[j]; fvx[i] = fvx[j]; fvy[i] = fvy[j]; fm[i] = FALL; lsup[i] = -1; }
        else {
          if (Math.abs(s) > 0.3 || Math.abs(lvx[i]) > 1) { lvx[i] += G * (s - Math.signum(Math.abs(lvx[i]) < 1 ? s : lvx[i]) * 0.2 * c) * dt; if (Math.abs(s) <= 0.3 && Math.abs(lvx[i]) < 6) lvx[i] = 0; lrel[i] += lvx[i] * dt; }
          if (Math.abs(lrel[i]) > tj.w / 2 + 1) { fx[i] = g.x + fx[j] + lrel[i] - f.x; fy[i] = fy[j]; fvx[i] = lvx[i]; fvy[i] = 0; fm[i] = FALL; lsup[i] = -1; lvx[i] = 0; }
          else { fx[i] = g.x + fx[j] + lrel[i] - f.x; fy[i] = fy[j]; fvx[i] = 0; fvy[i] = 0; fm[i] = REST; continue; }
        }
      }
      area = t.w * t.h; double[] r = item(fx[i], fy[i], fvx[i], fvy[i], fm[i], f.x, f.y, t.h, Lg != null ? 0.3 : MU_F, true, s, c, dt, solid); fx[i] = r[0]; fy[i] = r[1]; fvx[i] = r[2]; fvy[i] = r[3]; int was = fm[i]; fm[i] = (int) r[4];
      if (fm[i] == FALL) { if (was != FALL) fav[i] = (i % 2 == 0 ? 1 : -1) * (1.5 + (i % 3) * 0.7) * Math.signum(fvx[i] == 0 ? 1 : fvx[i]); fa[i] += fav[i] * dt; } else { fav[i] = 0; fa[i] *= Math.exp(-14 * dt); }   // tumbles in the air, settles on landing
      if (Lg != null && !out[i]) { if (was == FALL && fm[i] != FALL && fm[i] != GONE) { out[i] = true; spills.add(new double[] { f.x + fx[i], f.y + fy[i], t.id.equals("candle") ? 0 : 1 }); } else if (fm[i] == GONE) out[i] = true; }
      if (fm[i] == GONE && was != GONE) { lost.add(new double[] { f.x + fx[i], f.y + fy[i] }); gone++; } }
    for (int i = 0; i < nb; i++) { Design.Bed b = d.beds.get(i);
      if (b.hammock) { double wn = 3.2, dm = 0.9, tgt = Math.max(-1.1, Math.min(1.1, ang)); hw[i] += (-wn * wn * (hp[i] - tgt) - dm * hw[i] - alpha) * dt; hp[i] += hw[i] * dt; if (Math.abs(hp[i]) > 1.2) { hp[i] = Math.signum(hp[i]) * 1.2; hw[i] *= -0.3; } continue; }
      if (!bLoose[i] && (c < 0.12 || Math.abs(s) > MU_BUNK * c)) { bLoose[i] = true; bm[i] = c < 0.12 ? FALL : SLIDE; }
      if (!bLoose[i]) continue;
      area = Nav.BED_W * Nav.BED_H; double[] r = item(bx[i], by[i], bvx[i], bvy[i], bm[i], b.x, b.y, Nav.BED_H, MU_F * 0.8, false, s, c, dt, solid); bx[i] = r[0]; by[i] = r[1]; bvx[i] = r[2]; bvy[i] = r[3]; int was = bm[i]; bm[i] = (int) r[4]; if (bm[i] == GONE && was != GONE) { lost.add(new double[] { b.x + bx[i], b.y + by[i] }); gone++; } }
  }


  /** the guns: the breeching rope and tackles hold a gun against the roll and the recoil; if they part it is a loose weight (mu: rolling gun on wheels 0.05, a bombard on its bed 0.5) */
  public void stepGuns(Body b, double dt, double ang, double w, java.util.function.BiPredicate<Double, Double> solid, double alpha) {
    dt = Math.min(dt, 0.05); double s = Math.sin(ang), c = Math.cos(ang);
    for (int i = 0; i < ng && i < b.cannons.size(); i++) {
      Body.Gun g = b.cannons.get(i); Design.Mount m = d.mounts.get(i); Data.Cannon t = Data.CANNONS[m.type]; if (t != null && g.alive) {                                  // the barrel's stops are on the gun's own footing: the ship's heel and the slope of the floor under it (a loose gun that has slid onto a slope or a steep deck follows that)
        double sl0 = g.band != Design.NOBAND ? Double.NaN : (Nav.surfaceNear(d, g.mx + 4, g.my, 12) - Nav.surfaceNear(d, g.mx - 4, g.my, 12)) / 8;
        g.base = Math.toDegrees(ang + (Double.isNaN(sl0) ? 0 : Math.atan(Math.max(-2, Math.min(2, sl0))))); g.aim = Data.clampAimRel(g.aim, t, g.base); if (!Double.isNaN(g.want)) g.want = Data.clampAimRel(g.want, t, g.base); }
      if (t == null || !g.alive || g.band != Design.NOBAND) continue;
      double kg = Math.max(1, Interior.gunWeight(t)); boolean wh = wheeled(t); double x0 = m.x, y0 = m.y;
      double gxn = x0 + gx[i], sl = (Nav.surfaceNear(d, gxn + 4, y0 + gy[i], 12) - Nav.surfaceNear(d, gxn - 4, y0 + gy[i], 12)) / 8;      // the floor under it may itself slope (a curved hull bottom, a leaning deck): that adds to the heel of the ship
      double th = ang + (Double.isNaN(sl) ? 0 : Math.atan(Math.max(-2, Math.min(2, sl)))), sEff = Math.sin(th), cEff = Math.cos(th);
      g.rx *= Math.exp(-(gLoose[i] ? 5 : 2.0) * dt); if (Math.abs(g.rx) < 0.05) g.rx = 0; g.kick *= Math.exp(-3.5 * dt); if (g.kick < 0.03) g.kick = 0;
      if (!gLoose[i]) {
        if (Double.isNaN(Nav.surfaceNear(d, x0 + gx[i], y0 + gy[i], 8))) continue;                // not standing on a floor (a rampart, a gallery): nothing to slide on
        if (m.free) { gLoose[i] = true; gm[i] = REST; }
        else {
          double lat = Math.abs(sEff) + 0.25 * Math.abs(alpha) * 50 / G, cap = tackleCap(m, t) * (1 - 0.6 * gTk[i]), ratio = kg * lat / Math.max(1, cap);
          gTk[i] = Math.min(1, gTk[i] + dt * Math.max(0, ratio - 0.5) * 0.02);
          if (ratio > 1) { gTkOff[i] = true; gLoose[i] = true; gm[i] = SLIDE; gvx[i] = 0; news.add("The tackles of the " + t.name.toLowerCase() + " parted: it is loose!"); }
        }
      }
      if (!gLoose[i]) { g.loose = false; continue; }
      g.loose = true; area = Math.max(900, kg * 40); muK = wh ? 0.06 : 0.5; double mu = wh ? 0.05 : 0.9; if (gm[i] == REST && cEff > 0.05 && Math.abs(sEff) > mu * cEff || gm[i] == REST && Math.abs(gvx[i]) > 1) gm[i] = SLIDE;
      double vx0 = gvx[i], hh = Jx.tr(t.ph) ? t.ph : 20; double[] r = item(gx[i], gy[i], gvx[i], gvy[i], gm[i], x0, y0, hh, mu, false, sEff, cEff, dt, solid); muK = MU_K;
      gx[i] = r[0]; gy[i] = r[1]; gvx[i] = r[2]; gvy[i] = r[3]; int was = gm[i]; gm[i] = (int) r[4];
      if (!gBrkOff[i] && !m.free && gm[i] != GONE && Math.abs(gx[i]) > RLEN) {                       // the breeching rope runs out: a jerk on it
        double jerk = kg * Math.abs(gvx[i]) / 130.0, cap = breechCap(m, t) * (1 - 0.5 * gBrk[i]); gBrk[i] += 0.1; gx[i] = Math.signum(gx[i]) * RLEN; if (jerk > cap) { gBrkOff[i] = true; news.add("The breeching rope of the " + t.name.toLowerCase() + " snapped!"); } else gvx[i] *= -0.2;
      }
      if (vx0 != 0 && Math.signum(vx0) != Math.signum(gvx[i]) && Math.abs(vx0) > 25) {                // struck a wall: the weight goes into the structure round it
        double e = 0.5 * kg * vx0 * vx0 / 1e4; for (Design.Deck e2 : d.decks) if (Interior.deckAt(e2, x0 + gx[i]) && Math.abs(Interior.dkTop(e2, x0 + gx[i]) - (y0 + gy[i])) < 30) e2.wear = Math.min(Inside.wearCap(e2.w), e2.wear + e * 1e-3 * Inside.wearRate(e2.w));
        for (Design.Beam bm : d.beams) { double[] q = Geo.distSeg(x0 + gx[i], y0 + gy[i] - 10, bm.a, bm.b); if (q[0] < 30) bm.wear = Math.min(Inside.wearCap(bm.w), bm.wear + e * 1e-3 * Inside.wearRate(bm.w)); }
        hits.add(new double[] { x0 + gx[i], y0 + gy[i] - hh / 2, Math.signum(vx0), 0, Math.min(2000, e * 4) }); }
      if (gm[i] == GONE && was != GONE) { lost.add(new double[] { x0 + gx[i], y0 + gy[i] }); gone++; g.alive = false; b.dirty = true; news.add("The " + t.name.toLowerCase() + " went over the side!"); continue; }
      g.mx = x0 + gx[i]; g.my = y0 + gy[i];
      if (gm[i] == REST && Math.abs(sEff) < 0.2 && !m.free) { gStill[i] += dt; if (gStill[i] > 6) { gLoose[i] = false; gTk[i] = 0; gBrk[i] = 0; gTkOff[i] = false; gBrkOff[i] = false; gStill[i] = 0; g.loose = false; news.add("The crew lashed the " + t.name.toLowerCase() + " down again."); } } else gStill[i] = 0;
    }
  }
  /** a gun fires: the breeching rope takes the recoil (a thin one parts), and a gun that is not held kicks back across the deck */
  public double fired(int i, double aimDeg, double speedRatio) {
    if (i < 0 || i >= ng) return -1; Design.Mount m = d.mounts.get(i); Data.Cannon t = Data.CANNONS[m.type]; if (t == null || m.band != Design.NOBAND) return -1;
    double kg = Math.max(1, Interior.gunWeight(t)), L = Interior.gunRecoil(t) * Math.max(0.5, speedRatio), dir = -Math.signum(Math.cos(Math.toRadians(aimDeg))); if (dir == 0) dir = 1;
    if (!m.free && !gBrkOff[i] && !gLoose[i]) {
      double cap = breechCap(m, t) * (1 - 0.5 * gBrk[i]), ratio = L / Math.max(1, cap); gBrk[i] = Math.min(1, gBrk[i] + 0.012 * ratio * ratio);
      if (ratio > 1) { gBrkOff[i] = true; news.add("The breeching rope of the " + t.name.toLowerCase() + " snapped!"); } else return Math.min(1, ratio);
    }
    gLoose[i] = true; if (gm[i] == REST || gm[i] == GONE) gm[i] = SLIDE; gvx[i] += dir * Math.min(300, 600 * L / (L + kg * 2)); gStill[i] = 0; return -1;
  }
  /** striking the side of the hull: counts when the thing is big and fast (impact grows with its size and the square of its speed) */
  void bump(double x, double y, double vx, double vy, double h) { double v = Math.hypot(vx, vy), imp = area / 100 * (v / 100) * (v / 100); if (imp > IMPACT_MIN && v > 1) hits.add(new double[] { x, y - h / 2, vx / v, vy / v, imp }); }
  public static final double IMPACT_MIN = 120;
  /** a piece of height h standing at (x0 + ox, y0 + oy) (bottom centre); returns {ox, oy, vx, vy, mode} */
  double area = 1000, muK = MU_K;
  double[] item(double ox, double oy, double vx, double vy, int m, double x0, double y0, double h, double mu, boolean slidable, double s, double c, double dt, java.util.function.BiPredicate<Double, Double> solid) {
    if (m == GONE) return new double[] { ox, oy, 0, 0, GONE };
    double x = x0 + ox, y = y0 + oy;
    if (m == REST) { if (c > 0.05 && Math.abs(s) <= mu * c) return new double[] { ox, oy, 0, 0, REST }; m = c > 0.05 ? SLIDE : FALL; }
    if (m == CEIL) { if (c < -0.05) return new double[] { ox, oy, 0, 0, CEIL }; m = FALL; }
    if (m == SLIDE) {
      if (c <= 0.05) m = FALL; else {
        double a = G * (s - Math.signum(Math.abs(vx) < 1 ? s : vx) * muK * c); vx += a * dt; if (Math.abs(vx) < 3 && Math.abs(s) <= mu * c) return new double[] { x - x0, y - y0, 0, 0, REST };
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
