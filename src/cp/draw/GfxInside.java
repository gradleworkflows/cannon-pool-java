package cp.draw;

import cp.*;
import cp.Body.*;
import cp.Design.*;
import java.util.*;
import static cp.Geo.*;
import static cp.draw.Gfx.*;

/** inside.js drawing: what lies behind the planking shows through the holes */
public final class GfxInside {
  public static final class Inner { public double[][] C; public double[] c; }
  static final class Cache { String key; List<Inner> list; }
  static double[] bboxOf(double[][] P) { double x0 = 1e9, y0 = 1e9, x1 = -1e9, y1 = -1e9; for (double[] p : P) { if (p[0] < x0) x0 = p[0]; if (p[0] > x1) x1 = p[0]; if (p[1] < y0) y0 = p[1]; if (p[1] > y1) y1 = p[1]; } return new double[] { x0, y0, x1, y1 }; }

  /** the dark patches seen through holes, worked out again only when a hole / the silhouette / the standing hull changed (also drops holes that touch no standing hull any more) */
  public static List<Inner> innerPolys(Body b) {
    List<ExpPart> parts = Inside.silParts(b); int alive = 0; for (Blk bl : b.blocks) if (bl.alive) alive++;
    String key = b.voidVer + "|" + b.voids.size() + "|" + b.silVer + "|" + b.blocks.size() + "|" + alive;
    Cache ca = b.innerCache instanceof Cache ? (Cache) b.innerCache : null;
    if (ca != null && key.equals(ca.key)) return ca.list;
    ArrayList<double[][]> stP = new ArrayList<>(); ArrayList<double[]> stB = new ArrayList<>(); for (Blk bl : b.blocks) if (bl.alive) { stP.add(bl.pts); stB.add(bboxOf(bl.pts)); }
    ArrayList<double[][]> nv = new ArrayList<>();
    for (double[][] R : b.voids) { double[] q = bboxOf(R); boolean any = false; for (int i = 0; i < stP.size() && !any; i++) { double[] s = stB.get(i); if (s[0] < q[2] + 5 && s[2] > q[0] - 5 && s[1] < q[3] + 5 && s[3] > q[1] - 5 && satGap(R, stP.get(i)) < 5) any = true; } if (any) nv.add(R); }
    b.voids = nv;
    ArrayList<Inner> out = new ArrayList<>();
    for (double[][] R : b.voids) for (ExpPart pt : parts) {
      double[][] C = Bands.clipConvex(R, pt.pts); if (C.length < 3 || Math.abs(polyArea(C)) < 1) continue;
      double[] q = bboxOf(C); boolean any = false;
      for (int i = 0; i < stP.size() && !any; i++) { double[] s = stB.get(i); if (s[0] < q[2] + 12 && s[2] > q[0] - 12 && s[1] < q[3] + 12 && s[3] > q[1] - 12 && satGap(C, stP.get(i)) < 12) any = true; }
      if (!any) continue;
      Inner in = new Inner(); in.C = C; in.c = polyCentroid(C); out.add(in);
    }
    ca = new Cache(); ca.key = b.voidVer + "|" + b.voids.size() + "|" + b.silVer + "|" + b.blocks.size() + "|" + stP.size(); ca.list = out; b.innerCache = ca;
    return out;
  }
  static final double[][] LAYC = { { 96, 70, 46 }, { 78, 56, 38 }, { 60, 43, 30 } }; static final double[] LAYK = { 1, 0.78, 0.55 };
  public static void innards(Painter dr, Body b, Tf tf, double a) {
    if (b.voids == null || b.voids.isEmpty()) return;
    for (Inner in : innerPolys(b)) for (int l = 0; l < 3; l++) {
      double k = LAYK[l]; double[][] P = in.C;
      if (k != 1) { P = new double[in.C.length][]; for (int i = 0; i < P.length; i++) P[i] = new double[] { in.c[0] + (in.C[i][0] - in.c[0]) * k, in.c[1] + (in.C[i][1] - in.c[1]) * k }; }
      poly(dr, P, LAYC[l], a, tf);
    }
    if (!b.voids.isEmpty()) interior(dr, b.idz != null ? b.idz.decks : null, b.idz != null ? b.idz.beams : null, b.idz != null ? b.idz.walls : null, tf, a, Inside.silParts(b), null);
  }
  static double[] sc(double u) { return Double.isNaN(u) ? null : u < 0.5 ? c(70, 190, 110) : u < 0.8 ? c(230, 200, 70) : u < 1 ? c(245, 140, 50) : c(240, 60, 50); }
  /** decks and beams; parts = the convex pieces of the hull (a deck is cut to the hull's shape); hot = {deck, beam} stress 0..1+ (heat view) */
  public static void interior(Painter dr, List<Deck> decks, List<Beam> beams, Tf tf, double a, List<ExpPart> parts, double[][] hot) { interior(dr, decks, beams, null, tf, a, parts, hot); }
  /** wooden walls: a panel of boards (horizontal seams), cut to the hull like a beam; drawn behind the beams */
  static void walls(Painter dr, List<Design.Wall> walls, Tf tf, double a, List<ExpPart> parts) {
    for (Design.Wall W : walls) {
      Timbers.Timber m = Timbers.structOf(W.w); double l = W.len(); if (l < 1) continue; double dx = (W.b[0] - W.a[0]) / l, dy = (W.b[1] - W.a[1]) / l, nx = -dy * W.t / 2, ny = dx * W.t / 2;
      for (double[] sv : W.solid()) {
        double u0 = sv[0] * l, u1 = sv[1] * l; if (u1 - u0 < 0.5) continue;
        double[][] q = { { W.a[0] + dx * u0 + nx, W.a[1] + dy * u0 + ny }, { W.a[0] + dx * u1 + nx, W.a[1] + dy * u1 + ny }, { W.a[0] + dx * u1 - nx, W.a[1] + dy * u1 - ny }, { W.a[0] + dx * u0 - nx, W.a[1] + dy * u0 - ny } };
        if (parts != null && !parts.isEmpty()) { for (ExpPart pt : parts) { double[][] R = Bands.clipConvex(q, pt.pts); if (R.length >= 3 && Math.abs(polyArea(R)) > 0.5) tpoly(dr, R, W.w, m.col, 0.8, a, tf, Math.atan2(dy, dx), 0.6); } } else tpoly(dr, q, W.w, m.col, 0.8, a, tf, Math.atan2(dy, dx), 0.6);
        line(dr, q[0][0], q[0][1], q[1][0], q[1][1], 1, rgb(m.col, 1.3), a, tf); line(dr, q[3][0], q[3][1], q[2][0], q[2][1], 1, rgb(m.col, 0.45), a, tf);
        for (int i = 1; i * 11.0 < u1 - 1; i++) { double u = i * 11.0; if (u <= u0 + 1) continue; double cx = W.a[0] + dx * u, cy = W.a[1] + dy * u; line(dr, cx + nx, cy + ny, cx - nx, cy - ny, 0.9, rgb(m.col, 0.45), a, tf); }
      }
      for (double[] e : W.doors) for (double f : new double[] { e[0], e[1] }) { double u = f * l, cx = W.a[0] + dx * u, cy = W.a[1] + dy * u, ex = -dx * 2.5 * (f == e[0] ? 1 : -1) * 0, k = 1.6; line(dr, cx + nx * 1.5, cy + ny * 1.5, cx - nx * 1.5, cy - ny * 1.5, 2.2, rgb(m.col, 1.15), a, tf); }
    }
  }
  public static void interior(Painter dr, List<Deck> decks, List<Beam> beams, List<Design.Wall> walls, Tf tf, double a, List<ExpPart> parts, double[][] hot) {
    if (walls != null) walls(dr, walls, tf, a, parts);
    if (beams != null) for (int bi = 0; bi < beams.size(); bi++) {
      Beam B = beams.get(bi); Timbers.Timber m = Timbers.structOf(B.w); double l = Interior.beamLen(B); if (l < 1) continue;
      double dx = (B.b[0] - B.a[0]) / l, dy = (B.b[1] - B.a[1]) / l, nx = -dy * B.t / 2, ny = dx * B.t / 2; double[] hc = hot != null && bi < hot[1].length ? sc(hot[1][bi]) : null;
      double[][] bq = { { B.a[0] + nx, B.a[1] + ny }, { B.b[0] + nx, B.b[1] + ny }, { B.b[0] - nx, B.b[1] - ny }, { B.a[0] - nx, B.a[1] - ny } };
      if (parts != null && !parts.isEmpty()) { for (ExpPart pt : parts) { double[][] R = Bands.clipConvex(bq, pt.pts); if (R.length >= 3 && Math.abs(polyArea(R)) > 0.5) tpoly(dr, R, B.w, m.col, 0.9, a, tf, Math.atan2(dy, dx), 0.5); } }   // a beam is cut to the hull shape, its grain along it
      else tpoly(dr, bq, B.w, m.col, 0.9, a, tf, Math.atan2(dy, dx), 0.5);
      if (hc != null) line(dr, B.a[0], B.a[1], B.b[0], B.b[1], Math.max(2, B.t * 0.3), hc, Math.round(a * 0.8), tf);
    }
    if (decks != null) for (int di = 0; di < decks.size(); di++) {
      Deck D = decks.get(di); Timbers.Timber m = Timbers.structOf(D.w); double[] hc = hot != null && di < hot[0].length ? sc(hot[0][di]) : null; double[][] strip = Interior.dkStrip(D, D.x0, D.x1, Interior.dkShaped(D) ? 9 : 400);
      if (parts != null && !parts.isEmpty()) { for (ExpPart pt : parts) { double[][] R = Bands.clipConvex(strip, pt.pts); if (R.length >= 3 && Math.abs(polyArea(R)) > 1) tpoly(dr, R, D.w, m.col, 1.0, a, tf, 0, 0.5); } } else tpoly(dr, strip, D.w, m.col, 1.0, a, tf, 0, 0.5);
      int n = strip.length / 2; double[][] top = Arrays.copyOfRange(strip, 0, n), bot = new double[strip.length - n][]; for (int i = 0; i < bot.length; i++) bot[i] = strip[strip.length - 1 - i];
      double[][] t2 = new double[n][]; for (int i = 0; i < n; i++) t2[i] = new double[] { top[i][0], top[i][1] + 0.5 };
      ribbon(dr, t2, 1.4, rgb(m.col, 1.35), a, tf);
      ribbon(dr, bot, 1.2, hc != null ? hc : rgb(m.col, 0.45), a, tf);
      if (hc != null) { double[][] mid = new double[n][]; for (int i = 0; i < n; i++) mid[i] = new double[] { top[i][0], (top[i][1] + bot[i][1]) / 2 }; ribbon(dr, mid, 2, hc, Math.round(a * 0.7), tf); }
    }
  }

  static double[] aff(double[] o, double[] X, double[] Y, double x, double y) { return new double[] { o[0] + x * X[0] + y * Y[0], o[1] + x * X[1] + y * Y[1] }; }
  /** four-tier naval bunks seen from the side (the antique bunk picture, OBJ_ART BunkBed); ok[i] false tints the bed red (cannot reach the top deck) */
  public static void beds(Painter dr, List<Bed> beds, Tf tf, double a, boolean[] ok) { beds(dr, beds, tf, a, ok, null); }
  /** with the design, a hammock is shown tied to the deck or the roof above its ends with two ropes (the same rope picture as the rigging) */
  public static void beds(Painter dr, List<Bed> beds, Tf tf, double a, boolean[] ok, cp.Design des) { beds(dr, beds, tf, a, ok, des, null); }
  public static void beds(Painter dr, List<Bed> beds, Tf tf, double a, boolean[] ok, cp.Design des, cp.Loose lo) {
    if (beds == null) return; if (lo != null && !(des != null && lo.fits(des))) lo = null;
    double[] o = tf.at(0, 0), ex = tf.at(1, 0), ey = tf.at(0, 1); double[] X = { ex[0] - o[0], ex[1] - o[1] }, Y = { ey[0] - o[0], ey[1] - o[1] };   // the full hull frame, rotation included
    double w = Nav.BED_W, h = Nav.BED_H, s = w / 300.0, sv = h / (Art.OBJ.containsKey("BunkBed") ? Art.OBJ.get("BunkBed").h : 304);
    for (int i = 0; i < beds.size(); i++) {
      Bed b0 = beds.get(i); if (lo != null && lo.bm[i] == cp.Loose.GONE) continue; Bed b = b0; if (lo != null && !b0.hammock && lo.bLoose[i]) { b = new Bed(); b.x = b0.x + lo.bx[i]; b.y = b0.y + lo.by[i]; b.flip = b0.flip; } boolean good = ok == null || i >= ok.length || ok[i]; double f = b.flip ? -1 : 1;
      if (b.hammock) {                                                         // a hammock slung between two hooks above the floor (OBJ_ART Hammock)
        Art.Obj ho = Art.OBJ.get("Hammock"); if (ho == null) continue; double hw = Nav.HAM_W, hh = hw * ho.h / ho.w, hx0 = b.x - hw / 2, hy0 = b.y - Nav.HAM_H + 2;
        double[] cy = des != null ? Nav.hamCeil(des, b.x, b.y) : new double[] { hy0 - 40, hy0 - 40 }; double phi = lo != null ? lo.hp[i] : 0, sp = Math.sin(phi), cp = Math.cos(phi);
        double px = b.x, py = (cy[0] + cy[1]) / 2, mx = b.x, my = hy0 + hh / 2, L = my - py;                        // hangs from the middle of its ropes and swings about that point
        double cxm = px + L * sp, cym = py + L * cp;                                                              // its middle, swung
        double[] ux = { cp, sp }, uy = { -sp, cp };                                                                  // the hammock's own axes in the hull frame
        double[][] hc = { { -hw / 2, -hh / 2 }, { hw / 2, -hh / 2 }, { hw / 2, hh / 2 }, { -hw / 2, hh / 2 } }; double[][] HQ = new double[4][];
        for (int k = 0; k < 4; k++) HQ[k] = new double[] { cxm + hc[k][0] * ux[0] + hc[k][1] * uy[0], cym + hc[k][0] * ux[1] + hc[k][1] * uy[1] };
        double[][] HP = new double[4][]; for (int k = 0; k < 4; k++) HP[k] = aff(o, X, Y, HQ[k][0], HQ[k][1]);
        if (des != null) { double[] tint = { 205, 190, 170 };
          for (int e = 0; e < 2; e++) { double[] c0 = HQ[e == 0 ? 0 : 1]; double rx = c0[0] + (e == 0 ? 3 * ux[0] : -3 * ux[0]), ry = c0[1] + (e == 0 ? 3 * ux[1] : -3 * ux[1]) + 3 * uy[1]; Gfx.rope(dr, rx, ry, b.x + (e == 0 ? -1 : 1) * (hw / 2 - 3), cy[e], 2.2, tint, a, tf, 0); } }
        dr.tex(HP, "obj:Hammock", 255, good ? 255 : 130, good ? 255 : 120, a, new double[] { hw / ho.w * (cp * X[0] + sp * Y[0]), hw / ho.w * (cp * X[1] + sp * Y[1]), hh / ho.h * (-sp * X[0] + cp * Y[0]), hh / ho.h * (-sp * X[1] + cp * Y[1]), HP[0][0], HP[0][1] }); continue;
      }
      double x0 = b.x - w / 2, x1 = b.x + w / 2, y0 = b.y - h, y1 = b.y;
      double[][] P = { aff(o, X, Y, x0, y0), aff(o, X, Y, x1, y0), aff(o, X, Y, x1, y1), aff(o, X, Y, x0, y1) }; double[] og = aff(o, X, Y, f > 0 ? x0 : x1, y0);
      double[] m = { f * s * X[0], f * s * X[1], sv * Y[0], sv * Y[1], og[0], og[1] };
      dr.tex(P, "obj:BunkBed", 255, good ? 255 : 130, good ? 255 : 120, a, m);
    }
  }
  /** furniture: flat front-view sprites (OBJ_ART Furn_<id>), bottom centre at (x, y); hanging pieces hang from (x, y) */
  public static void furniture(Painter dr, List<Design.Furn> fl, Tf tf, double a) { furniture(dr, fl, tf, a, null); }
  public static void furniture(Painter dr, List<Design.Furn> fl, Tf tf, double a, cp.Loose lo) {
    if (fl == null) return; if (lo != null && lo.nf != fl.size()) lo = null; int fi = -1; double[] o = tf.at(0, 0), ex = tf.at(1, 0), ey = tf.at(0, 1); double[] X = { ex[0] - o[0], ex[1] - o[1] }, Y = { ey[0] - o[0], ey[1] - o[1] };
    for (Design.Furn f0 : fl) { fi++; if (lo != null && lo.fm[fi] == cp.Loose.GONE) continue; Design.Furn f = f0; if (lo != null) { f = f0.copy(); f.x += lo.fx[fi]; f.y += lo.fy[fi]; }
      Furniture.Type t = Furniture.of(f.t); Art.Obj ob = t == null ? null : Art.OBJ.get("Furn_" + t.id); if (ob == null) continue;
      double fa = lo == null ? 0 : lo.fa[fi], sp = Math.sin(fa), cs = Math.cos(fa), fl2 = f.flip ? -1 : 1;
      double cx = f.x, cy = t.hang ? f.y + t.h / 2 : f.y - t.h / 2;                                         // the piece's middle
      if (t.hang && lo != null && !Double.isNaN(lo.fpy[fi])) { double py = lo.fpy[fi], L = cy - py; cx = f.x + L * sp; cy = py + L * cs; }   // swung about the hook above
      else if (fa != 0) { /* tumbling: turns about its own middle */ }
      double[] ux = { cs, sp }, uy = { -sp, cs }, hw = { t.w / 2, t.h / 2 };
      double[][] P = new double[4][]; double[][] cr = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };
      for (int k = 0; k < 4; k++) P[k] = aff(o, X, Y, cx + cr[k][0] * hw[0] * ux[0] + cr[k][1] * hw[1] * uy[0], cy + cr[k][0] * hw[0] * ux[1] + cr[k][1] * hw[1] * uy[1]);
      double[] og = P[fl2 > 0 ? 0 : 1]; double kx = fl2 * (t.w / ob.w), ky = t.h / ob.h;
      double[] m = { kx * (cs * X[0] + sp * Y[0]), kx * (cs * X[1] + sp * Y[1]), ky * (-sp * X[0] + cs * Y[0]), ky * (-sp * X[1] + cs * Y[1]), og[0], og[1] };
      dr.tex(P, "obj:Furn_" + t.id, 255, 255, 255, a, m);
      if (t.slots > 0 && lo != null && lo.rackN[fi] > 0 && lo.rackKind[fi] >= 0) {                              // the shot lying in the rack's grooves (the game's own ball pictures)
        String bn = cp.GunCrew.KINDS[lo.rackKind[fi]].obj; Art.Obj bo = Art.OBJ.get(bn); boolean bar = Furniture.barRack(t); if (bar) { bn = "BallRound"; bo = Art.OBJ.get(bn); } double bd = bar ? t.w * 0.5 : t.w * Furniture.SLOT_D, bdh = bd;   // a bar shot lies along z: seen end-on it is one ball of the dumbbell
        if (bo != null) for (int sI = 0; sI < Math.min(t.slots, lo.rackN[fi]); sI++) { double[] sp2 = bar ? Furniture.barPos(sI) : Furniture.slotPos(sI); double lx = (fl2 > 0 ? sp2[0] : 1 - sp2[0]) * t.w - hw[0], ly = sp2[1] * t.h - hw[1];
          double bx = cx + lx * ux[0] + ly * uy[0], by2 = cy + lx * ux[1] + ly * uy[1]; double[][] Q = new double[4][];
          for (int k = 0; k < 4; k++) Q[k] = aff(o, X, Y, bx + cr[k][0] * bd / 2 * ux[0] + cr[k][1] * bdh / 2 * uy[0], by2 + cr[k][0] * bd / 2 * ux[1] + cr[k][1] * bdh / 2 * uy[1]);
          double kb = bd / bo.w, kh = bdh / bo.h; double[] mb = { kb * (cs * X[0] + sp * Y[0]), kb * (cs * X[1] + sp * Y[1]), kh * (-sp * X[0] + cs * Y[0]), kh * (-sp * X[1] + cs * Y[1]), Q[0][0], Q[0][1] };
          dr.tex(Q, "obj:" + bn, 255, 255, 255, a, mb); }
      }
    }
  }
  /** doors in the hull's side: a plank door in a frame on the edge, a handle on the free side */
  public static void hullDoors(Painter dr, List<Design.HDoor> ds, Tf tf, double a) {
    for (Design.HDoor k : ds) {
      double x = k.x, y = k.y, h = Design.HDoor.H, f = k.face;
      Gfx.poly(dr, new double[][] { { x - 5, y - h - 3 }, { x + 5, y - h - 3 }, { x + 5, y }, { x - 5, y } }, Gfx.c(58, 38, 22), a, tf);
      Gfx.poly(dr, new double[][] { { x - 3, y - h }, { x + 3, y - h }, { x + 3, y }, { x - 3, y } }, Gfx.c(150, 106, 64), a, tf);
      for (int j = 1; j < 5; j++) Gfx.line(dr, x - 3, y - h + j * h / 5, x + 3, y - h + j * h / 5, 0.7, Gfx.c(88, 60, 36), a, tf);
      Gfx.poly(dr, new double[][] { { x + f * 1.5, y - h * 0.45 }, { x + f * 3.5, y - h * 0.45 }, { x + f * 3.5, y - h * 0.38 }, { x + f * 1.5, y - h * 0.38 } }, Gfx.c(214, 176, 80), a, tf);
    }
  }
  /** stairs seen from the side: two stringers, treads and a handrail; ok[i] false paints them red */
  /** a straight bar of the structural material w (timber or metal), textured with its grain along the bar; flat red-ish colour when the stair is not usable */
  static void tbar(Painter dr, double x1, double y1, double x2, double y2, double th, int w, double[] flat, double shade, boolean textured, double alpha, Tf tf) {
    if (!textured) { line(dr, x1, y1, x2, y2, th, rgb(flat, shade), alpha, tf); return; }
    double l = Math.hypot(x2 - x1, y2 - y1); if (l < 0.01) return; double nx = -(y2 - y1) / l * th / 2, ny = (x2 - x1) / l * th / 2;
    tpoly(dr, new double[][] { { x1 + nx, y1 + ny }, { x2 + nx, y2 + ny }, { x2 - nx, y2 - ny }, { x1 - nx, y1 - ny } }, w, flat, shade, alpha, tf, Math.atan2(y2 - y1, x2 - x1), 0.4);
  }
  public static void stairs(Painter dr, List<Stair> st, Tf tf, double a, boolean[] ok) {
    if (st == null) return;
    for (int i = 0; i < st.size(); i++) {
      Stair s = st.get(i); boolean good = ok == null || i >= ok.length || ok[i]; Timbers.Timber tm = Timbers.structOf(s.w); double[] wood = good ? tm.col : c(160, 60, 52), tread = good ? tm.col : c(200, 84, 70);
      double len = Math.hypot(s.x1 - s.x0, s.y1 - s.y0); if (len < 1) continue; int n = (int) Math.max(2, Math.round(len / 9));
      tbar(dr, s.x0, s.y0, s.x1, s.y1, 4, s.w, wood, 0.8, good, a, tf);
      for (int k = 1; k < n; k++) { double t = (double) k / n, x = s.x0 + (s.x1 - s.x0) * t, y = s.y0 + (s.y1 - s.y0) * t; tbar(dr, x - 4, y, x + 4, y, 2.4, s.w, tread, tm.iron ? 1.15 : 1.05, good, a, tf); }
      double nx = 0, ny = -22; long ra = Math.round(a * 0.8);
      tbar(dr, s.x0 + nx, s.y0 + ny, s.x1 + nx, s.y1 + ny, 1.6, s.w, wood, 0.8, good, ra, tf);
      tbar(dr, s.x0, s.y0, s.x0 + nx, s.y0 + ny, 1.6, s.w, wood, 0.8, good, ra, tf); tbar(dr, s.x1, s.y1, s.x1 + nx, s.y1 + ny, 1.6, s.w, wood, 0.8, good, ra, tf);
    }
  }
}
