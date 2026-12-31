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
  /** the catalogue of wall covers / skirting boards (generated pixel-art tiles, see RoomTiles) */
  static String[] tileSet(String kind, String id) { if (id == null || id.equals("none")) return null; id = legacy(id); for (String[] t : RoomTiles.ALL) if (t[0].equals(id) && t[2].equals(kind)) return t; return null; }
  public static String legacyId(String id) { return legacy(id); }
  static String legacy(String id) { switch (id) { case "cream": return "paper_cream"; case "stripe_green": return "paper_green"; case "stripe_red": return "paper_red"; case "damask": return "paper_damask"; case "floral": return "paper_floral"; case "check": return "paper_check"; case "dots": return "paper_dots"; default: return id; } }
  public static String[][] tilesOf(String kind) { ArrayList<String[]> l = new ArrayList<>(); for (String[] t : RoomTiles.ALL) if (t[2].equals(kind)) l.add(t); return l.toArray(new String[0][]); }
  static int hash(int i, int j, int k) { int h = i * 73856093 ^ j * 19349663 ^ k * 83492791; h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15; return h; }
  /** one tile of the set at (x, y) in the hull frame, w x h game px; the variant and the mirroring are picked from the cell so the repeat does not show */
  static void rtile(Painter dr, Tf tf, double[] o, double[] X, double[] Y, String[] set, int i, int j, double x, double y, double w, double h, double a) {
    int nv = Integer.parseInt(set[3]); int hh = hash(i, j, set[0].length()); int v = Math.floorMod(hh, nv); boolean fl = (hh >> 8 & 1) == 1 && !set[0].startsWith("panel") && !set[0].startsWith("paper") && !set[0].startsWith("skirt_ironwood_carved");
    String nm = "RT_" + set[0] + "_" + v; Art.Obj ob = Art.OBJ.get(nm); if (ob == null) return;
    double[][] P = { aff(o, X, Y, x, y), aff(o, X, Y, x + w, y), aff(o, X, Y, x + w, y + h), aff(o, X, Y, x, y + h) };
    double kx = (fl ? -1 : 1) * (w / ob.w), ky = h / ob.h; double[] og = fl ? P[1] : P[0];
    dr.tex(P, "obj:" + nm, 255, 255, 255, a, new double[] { kx * X[0], kx * X[1], ky * Y[0], ky * Y[1], og[0], og[1] });
  }
  static boolean convex(double[][] P) { int n = P.length; double sg = 0; for (int i = 0; i < n; i++) { double[] a = P[i], b = P[(i + 1) % n], c = P[(i + 2) % n]; double z = (b[0] - a[0]) * (c[1] - b[1]) - (b[1] - a[1]) * (c[0] - b[0]); if (Math.abs(z) < 1e-9) continue; if (sg == 0) sg = Math.signum(z); else if (Math.signum(z) != sg) return false; } return true; }
  /** the light inside the hull: at night (dark 0..1) every room is dim; each lit candle or lamp warms the room it stands in with a flickering pool of light that stops at the room's walls, and its flame shines.
   *  Called after the furniture. dark = 0 draws only the glow of the flames (a faint one by day). */
  public static void lighting(Painter dr, Design d, Tf tf, double dark, cp.Loose lo) {
    if (d == null) return; double tm = System.nanoTime() * 1e-9;
    LightField lf = LightField.of(d, HOUR >= 0 ? HOUR : dark > 0.02 ? 23 : 12, 1, lo);
    if (lf != null && LightField.GL && dr instanceof Batch2 && lf.litL != null) { double[] um = lf.uvMap(tf); if (um != null) { Batch2 b2 = (Batch2) dr; b2.lit = lf; b2.litM = um; flames(dr, d, tf, dark, lo, tm); return; } }
    if (lf != null) { lf.draw(dr, tf, 0.85 + 0.15 * Math.sin(tm * 9) * Math.sin(tm * 3.1)); flames(dr, d, tf, dark, lo, tm); return; }
    if (dark > 0.02) for (Design.Room r : d.rooms) poly(dr, r.pts, c(6, 9, 24), 255 * Math.min(0.72, dark * 0.72), tf);
    if (d.furn == null) return; int fi = -1; ArrayList<Design.Furn> lit = new ArrayList<>();
    for (Design.Furn f0 : d.furn) { fi++; Furniture.Type t = Furniture.of(f0.t); double[] L = t == null ? null : Furniture.light(t); if (L == null) continue;
      if (lo != null && lo.nf == d.furn.size() && (lo.fm[fi] == cp.Loose.GONE || lo.out[fi])) continue;
      double fx = f0.x + (lo != null && lo.nf == d.furn.size() ? lo.fx[fi] : 0), fy0 = f0.y + (lo != null && lo.nf == d.furn.size() ? lo.fy[fi] : 0);
      double fy = t.hang ? fy0 + t.h * L[2] : fy0 - t.h * L[2];
      double fl = 1 - L[3] * (0.12 * Math.sin(tm * 9 + f0.x * 1.7) + 0.08 * Math.sin(tm * 23.1 + f0.y) + 0.05 * Math.sin(tm * 5.3 + f0.x)); double str = L[1] * fl * (0.35 + 0.65 * Math.max(dark, 0.25));
      lit.add(f0); Design.Room room = null; for (Design.Room r : d.rooms) if (r.contains(fx, fy)) { room = r; break; }
      double[][] clip = room != null && convex(room.pts) ? room.pts : null; double R = L[0] * (0.96 + 0.04 * fl);
      for (int k = 18; k >= 1; k--) {
        double rr = R * k / 18.0, al = str * 255 * 0.075 * (1.0 - (k - 1) / 20.0); double[][] C = new double[28][]; for (int q = 0; q < 28; q++) C[q] = new double[] { fx + Math.cos(q * Math.PI / 14) * rr, fy + Math.sin(q * Math.PI / 14) * rr * 0.92 };
        if (clip != null) { C = Bands.clipConvex(C, clip); if (C.length < 3) continue; }
        poly(dr, C, k > 9 ? c(255, 170, 70) : c(255, 206, 120), al, tf);
      }
      double hr = 3.2 * fl; double[][] H = new double[10][]; for (int q = 0; q < 10; q++) H[q] = new double[] { fx + Math.cos(q * Math.PI / 5) * hr, fy + Math.sin(q * Math.PI / 5) * hr }; poly(dr, H, c(255, 236, 170), 150 * str + 60, tf);
    }
    if (lo == null && !lit.isEmpty() && dark > 0.02) furniture(dr, lit, tf, 255);   // the lamps themselves stay bright above the dimming
  }
  /** hour of day used for the light inside (negative: night 23 h / day 12 h from the caller's dark flag) */
  public static double HOUR = -1;
  /** only the little bright flame of each lamp (the field does the light) */
  static void flames(Painter dr, Design d, Tf tf, double dark, cp.Loose lo, double tm) {
    if (d.furn == null) return; int fi = -1;
    for (Design.Furn f0 : d.furn) { fi++; Furniture.Type t = Furniture.of(f0.t); double[] L = t == null ? null : Furniture.light(t); if (L == null) continue;
      if (lo != null && lo.nf == d.furn.size() && (lo.fm[fi] == cp.Loose.GONE || lo.out[fi])) continue;
      boolean lz = lo != null && lo.nf == d.furn.size(); double fx = f0.x + (lz ? lo.fx[fi] : 0), fy0 = f0.y + (lz ? lo.fy[fi] : 0), fy = t.hang ? fy0 + t.h * L[2] : fy0 - t.h * L[2];
      double fl = 1 - L[3] * (0.12 * Math.sin(tm * 9 + f0.x * 1.7) + 0.08 * Math.sin(tm * 23.1 + f0.y)); double hr = 3.2 * fl; double[][] H = new double[10][]; for (int q = 0; q < 10; q++) H[q] = new double[] { fx + Math.cos(q * Math.PI / 5) * hr, fy + Math.sin(q * Math.PI / 5) * hr }; poly(dr, H, c(255, 236, 170), 150 * L[1] * fl + 60, tf); }
  }
  static final double CELL = 12;
  /** a room's wall cover (wallpaper, wood panelling, marble...) and skirting board: pixel-art tiles repeated over the room, kept inside its outline; drawn over the planks, behind everything else */
  public static void papers(Painter dr, List<Design.Room> rooms, Tf tf, double a) {
    if (rooms == null) return; double[] o = tf.at(0, 0), ex = tf.at(1, 0), ey = tf.at(0, 1); double[] X = { ex[0] - o[0], ex[1] - o[1] }, Y = { ey[0] - o[0], ey[1] - o[1] };
    for (Design.Room r : rooms) {
      String[] cv = tileSet("wall", r.paper), sk = tileSet("skirt", r.skirt);
      if (cv != null) {
        poly(dr, r.pts, c(Integer.parseInt(cv[4]), Integer.parseInt(cv[5]), Integer.parseInt(cv[6])), a, tf);
        double x0 = Math.floor(r.x0 / CELL) * CELL, y0 = Math.floor(r.y0 / CELL) * CELL;
        for (double x = x0; x < r.x1; x += CELL) for (double y = y0; y < r.y1; y += CELL) {
          if (!(r.contains(x + 0.6, y + 0.6) && r.contains(x + CELL - 0.6, y + 0.6) && r.contains(x + 0.6, y + CELL - 0.6) && r.contains(x + CELL - 0.6, y + CELL - 0.6))) continue;
          rtile(dr, tf, o, X, Y, cv, (int) Math.round(x / CELL), (int) Math.round(y / CELL), x, y, CELL, CELL, a);
        }
      }
      if (sk != null) {
        double H = 7, W = 14;
        for (double x = Math.floor(r.x0 / W) * W; x < r.x1; x += W) {
          double fy = Double.NaN; for (double yy = r.y1; yy > r.y0; yy -= 1) if (r.contains(x + W / 2, yy - 0.5)) { fy = yy; break; }
          if (Double.isNaN(fy) || !r.contains(x + 0.6, fy - 0.6) || !r.contains(x + W - 0.6, fy - 0.6) || !r.contains(x + 0.6, fy - H) || !r.contains(x + W - 0.6, fy - H)) continue;
          rtile(dr, tf, o, X, Y, sk, (int) Math.round(x / W), 0, x, fy - H, W, H, a);
        }
      }
    }
  }
  /** feet of the crew (design coordinates) that open the doors they come near; null in the yard (doors show half open) */
  public static List<double[]> crewPts = null;
  static final IdentityHashMap<double[], double[]> DOORST = new IdentityHashMap<>();
  /** a plank door in its doorway, seen from the side: shut it is a slab in the wall; a sailor coming near swings it open (a leaf of upright boards beside the wall, foreshortened as it swings), and it closes behind him */
  static void doorLeaf(Painter dr, double[] e, double[] p0, double[] p1, double nx, double ny, double[] col, double a, Tf tf) {
    double[] st = DOORST.get(e); long now = System.nanoTime(); if (st == null) { st = new double[] { 0, now }; DOORST.put(e, st); }
    double dt = Math.min(0.1, (now - st[1]) * 1e-9); st[1] = now; double mx = (p0[0] + p1[0]) / 2, my = (p0[1] + p1[1]) / 2, tgt = 0;
    if (crewPts == null) tgt = 0.6; else for (double[] q : crewPts) if (Math.abs(q[0] - mx) < 26 && q[1] > Math.min(p0[1], p1[1]) - 10 && q[1] < Math.max(p0[1], p1[1]) + 24) { tgt = 1; break; }
    st[0] += Math.max(-dt * 2.5, Math.min(dt * 2.5, tgt - st[0])); double o = st[0];
    double sg = nx >= 0 ? 1 : -1, ty = Math.min(p0[1], p1[1]), by = Math.max(p0[1], p1[1]);
    if (o < 0.08) { double w = 1.6; poly(dr, new double[][] { { mx - w, ty }, { mx + w, ty }, { mx + w, by }, { mx - w, by } }, rgb(col, 0.9), a, tf); for (int k = 1; k < 4; k++) line(dr, mx - w, ty + (by - ty) * k / 4, mx + w, ty + (by - ty) * k / 4, 0.5, rgb(col, 0.5), a, tf); return; }
    double W = 19 * o, x0 = mx, x1 = mx + sg * W;
    poly(dr, new double[][] { { x0, ty }, { x1, ty }, { x1, by }, { x0, by } }, rgb(col, 0.95), a, tf);
    for (int k = 1; k < 5; k++) { double xx = x0 + (x1 - x0) * k / 5; line(dr, xx, ty, xx, by, 0.6, rgb(col, 0.5), a, tf); }
    line(dr, x0, ty, x1, ty, 1.0, rgb(col, 1.3), a, tf); line(dr, x0, by, x1, by, 1.0, rgb(col, 0.45), a, tf); line(dr, x1, ty, x1, by, 1.2, rgb(col, 0.5), a, tf);
    for (int k = 0; k < 2; k++) { double yy = k == 0 ? ty + (by - ty) * 0.18 : by - (by - ty) * 0.18; line(dr, x0, yy, x0 + sg * Math.min(6, W), yy, 1.4, c(70, 66, 62), a, tf); }
    double hy = ty + (by - ty) * 0.52; poly(dr, new double[][] { { x1 - sg * Math.min(3.2, W), hy - 1 }, { x1 - sg * Math.min(1.4, W), hy - 1 }, { x1 - sg * Math.min(1.4, W), hy + 1 }, { x1 - sg * Math.min(3.2, W), hy + 1 } }, c(200, 164, 72), a, tf);
  }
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
      if (Math.abs(dx) < 0.5) for (double[] e : W.doors) doorLeaf(dr, e, new double[] { W.a[0] + dx * e[0] * l, W.a[1] + dy * e[0] * l }, new double[] { W.a[0] + dx * e[1] * l, W.a[1] + dy * e[1] * l }, nx, ny, m.col, a, tf);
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
  /** the ship's bells, hung where the crew can reach their ropes; swing[i] rocks a bell that has just been rung (0 = still) */
  public static void bells(Painter dr, List<cp.Design.Bell> bells, Tf tf, double a, double[] swing) { if (bells == null) return; for (int i = 0; i < bells.size(); i++) cp.draw.BellDraw.draw(dr, tf, bells.get(i), a, swing != null && i < swing.length ? swing[i] : 0, 1); }
  public static void beds(Painter dr, List<Bed> beds, Tf tf, double a, boolean[] ok) { beds(dr, beds, tf, a, ok, null); }
  /** with the design, a hammock is shown tied to the deck or the roof above its ends with two ropes (the same rope picture as the rigging) */
  public static void beds(Painter dr, List<Bed> beds, Tf tf, double a, boolean[] ok, cp.Design des) { beds(dr, beds, tf, a, ok, des, null); }
  public static void beds(Painter dr, List<Bed> beds, Tf tf, double a, boolean[] ok, cp.Design des, cp.Loose lo) {
    if (beds == null) return; if (lo != null && !(des != null && lo.fits(des))) lo = null;
    double[] o = tf.at(0, 0), ex = tf.at(1, 0), ey = tf.at(0, 1); double[] X = { ex[0] - o[0], ex[1] - o[1] }, Y = { ey[0] - o[0], ey[1] - o[1] };   // the full hull frame, rotation included
    double w = Nav.BED_W, h = Nav.BED_H, s = w / (Art.OBJ.containsKey("BunkBed") ? Art.OBJ.get("BunkBed").w : 300.0), sv = h / (Art.OBJ.containsKey("BunkBed") ? Art.OBJ.get("BunkBed").h : 304);
    for (int i = 0; i < beds.size(); i++) {
      Bed b0 = beds.get(i); if (lo != null && lo.bm[i] == cp.Loose.GONE) continue; Bed b = b0; if (lo != null && !b0.hammock && lo.bLoose[i]) { b = new Bed(); b.x = b0.x + lo.bx[i]; b.y = b0.y + lo.by[i]; b.flip = b0.flip; b.look = b0.look; } boolean good = ok == null || i >= ok.length || ok[i]; double f = b.flip ? -1 : 1;
      if (b.hammock) {                                                         // a hammock slung between two hooks above the floor (OBJ_ART Hammock)
        String hk = "Hammock" + (b.look > 0 && Art.OBJ.containsKey("Hammock__" + b.look) ? "__" + b.look : ""); Art.Obj ho = Art.OBJ.get(hk); if (ho == null) continue; double hw = Nav.HAM_W, hh = hw * ho.h / ho.w, hx0 = b.x - hw / 2, hy0 = b.y - Nav.HAM_H + 2;
        double[] cy = des != null ? Nav.hamCeil(des, b.x, b.y) : new double[] { hy0 - 40, hy0 - 40 }; double phi = lo != null ? lo.hp[i] : 0, sp = Math.sin(phi), cp = Math.cos(phi);
        double px = b.x, py = (cy[0] + cy[1]) / 2, mx = b.x, my = hy0 + hh / 2, L = my - py;                        // hangs from the middle of its ropes and swings about that point
        double cxm = px + L * sp, cym = py + L * cp;                                                              // its middle, swung
        double[] ux = { cp, sp }, uy = { -sp, cp };                                                                  // the hammock's own axes in the hull frame
        double[][] hc = { { -hw / 2, -hh / 2 }, { hw / 2, -hh / 2 }, { hw / 2, hh / 2 }, { -hw / 2, hh / 2 } }; double[][] HQ = new double[4][];
        for (int k = 0; k < 4; k++) HQ[k] = new double[] { cxm + hc[k][0] * ux[0] + hc[k][1] * uy[0], cym + hc[k][0] * ux[1] + hc[k][1] * uy[1] };
        double[][] HP = new double[4][]; for (int k = 0; k < 4; k++) HP[k] = aff(o, X, Y, HQ[k][0], HQ[k][1]);
        if (des != null) { double[] tint = { 205, 190, 170 };
          for (int e = 0; e < 2; e++) { double[] c0 = HQ[e == 0 ? 0 : 1]; double rx = c0[0] + (e == 0 ? 3 * ux[0] : -3 * ux[0]), ry = c0[1] + (e == 0 ? 3 * ux[1] : -3 * ux[1]) + 3 * uy[1]; Gfx.rope(dr, rx, ry, b.x + (e == 0 ? -1 : 1) * (hw / 2 - 3), cy[e], 2.2, tint, a, tf, 0); } }
        dr.tex(HP, "obj:" + hk, 255, good ? 255 : 130, good ? 255 : 120, a, new double[] { hw / ho.w * (cp * X[0] + sp * Y[0]), hw / ho.w * (cp * X[1] + sp * Y[1]), hh / ho.h * (-sp * X[0] + cp * Y[0]), hh / ho.h * (-sp * X[1] + cp * Y[1]), HP[0][0], HP[0][1] }); continue;
      }
      double x0 = b.x - w / 2, x1 = b.x + w / 2, y0 = b.y - h, y1 = b.y;
      double[][] P = { aff(o, X, Y, x0, y0), aff(o, X, Y, x1, y0), aff(o, X, Y, x1, y1), aff(o, X, Y, x0, y1) }; double[] og = aff(o, X, Y, f > 0 ? x0 : x1, y0);
      double[] m = { f * s * X[0], f * s * X[1], sv * Y[0], sv * Y[1], og[0], og[1] };
      dr.tex(P, "obj:BunkBed" + (b.look > 0 && Art.OBJ.containsKey("BunkBed__" + b.look) ? "__" + b.look : ""), 255, good ? 255 : 130, good ? 255 : 120, a, m);
    }
  }
  /** furniture: flat front-view sprites (OBJ_ART Furn_<id>), bottom centre at (x, y); hanging pieces hang from (x, y) */
  public static void furniture(Painter dr, List<Design.Furn> fl, Tf tf, double a) { furniture(dr, fl, tf, a, null); }
  public static void furniture(Painter dr, List<Design.Furn> fl, Tf tf, double a, cp.Loose lo) {
    if (fl == null) return; if (lo != null && lo.nf != fl.size()) lo = null; int fi = -1; double[] o = tf.at(0, 0), ex = tf.at(1, 0), ey = tf.at(0, 1); double[] X = { ex[0] - o[0], ex[1] - o[1] }, Y = { ey[0] - o[0], ey[1] - o[1] };
    for (Design.Furn f0 : fl) { fi++; if (lo != null && lo.fm[fi] == cp.Loose.GONE) continue; Design.Furn f = f0; if (lo != null) { f = f0.copy(); f.x += lo.fx[fi]; f.y += lo.fy[fi]; }
      Furniture.Type t = Furniture.of(f.t); String fk = t == null ? "" : "Furn_" + t.id + (f.look > 0 ? "__" + f.look : ""); Art.Obj ob = t == null ? null : Art.OBJ.get(fk); if (ob == null && t != null) { fk = "Furn_" + t.id; ob = Art.OBJ.get(fk); } if (ob == null) continue;
      double ta0 = lo == null || lo.nf != fl.size() ? 0 : lo.ta[fi], fa = (lo == null ? 0 : lo.fa[fi]) + ta0, sp = Math.sin(fa), cs = Math.cos(fa), fl2 = f.flip ? -1 : 1;
      double cx = f.x, cy = t.hang ? f.y + t.h / 2 : f.y - t.h / 2; if (ta0 != 0 && !t.hang) { cx += Math.sin(ta0) * t.h / 2; cy = f.y - Math.cos(ta0) * t.h / 2 - Math.abs(Math.sin(ta0)) * t.w / 2 * 0.9; }    // a lamp or candle tips about the edge of its base                                         // the piece's middle
      if (t.hang && lo != null && !Double.isNaN(lo.fpy[fi])) { double py = lo.fpy[fi], L = cy - py; cx = f.x + L * sp; cy = py + L * cs; }   // swung about the hook above
      else if (fa != 0) { /* tumbling: turns about its own middle */ }
      double[] ux = { cs, sp }, uy = { -sp, cs }, hw = { t.w / 2, t.h / 2 };
      double[][] P = new double[4][]; double[][] cr = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };
      for (int k = 0; k < 4; k++) P[k] = aff(o, X, Y, cx + cr[k][0] * hw[0] * ux[0] + cr[k][1] * hw[1] * uy[0], cy + cr[k][0] * hw[0] * ux[1] + cr[k][1] * hw[1] * uy[1]);
      double[] og = P[fl2 > 0 ? 0 : 1]; double kx = fl2 * (t.w / ob.w), ky = t.h / ob.h;
      double[] m = { kx * (cs * X[0] + sp * Y[0]), kx * (cs * X[1] + sp * Y[1]), ky * (-sp * X[0] + cs * Y[0]), ky * (-sp * X[1] + cs * Y[1]), og[0], og[1] };
      dr.tex(P, "obj:" + fk, 255, 255, 255, a, m);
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
  public static final String[] STAIR_KINDS = { "Plain steps", "Open stair, turned balusters", "Closed stair, riser boards", "Companionway, manropes", "Carved newels, twisted balusters", "Scrolled iron rail", "Grand stair, panelled balustrade", "Ladder, two rails and rungs" };
  static final double[] BRASS = { 214, 170, 62 }, ROPE = { 196, 170, 116 }, IRON_DK = { 44, 46, 52 };
  /** a flat or textured n-gon (a ball, a knob) */
  static void tdisc(Painter dr, double cx, double cy, double r, int w, double[] flat, double shade, boolean tx, double al, Tf tf) {
    int n = 10; double[][] P = new double[n][]; for (int i = 0; i < n; i++) P[i] = new double[] { cx + r * Math.cos(i * 2 * Math.PI / n), cy + r * Math.sin(i * 2 * Math.PI / n) };
    if (tx) tpoly(dr, P, w, flat, shade, al, tf, 0, 0.4); else poly(dr, P, rgb(flat, shade), al, tf);
  }
  /** a turned baluster standing on y = yb, h tall (profile: height fraction, half width), twisted = light and dark bands slanting across it */
  static void baluster(Painter dr, double x, double yb, double h, double[][] prof, double wd, int w, double[] flat, double shade, boolean tx, boolean twist, double al, Tf tf) {
    int n = prof.length; double[][] P = new double[2 * n][]; for (int i = 0; i < n; i++) { P[i] = new double[] { x - prof[i][1] * wd, yb - prof[i][0] * h }; P[2 * n - 1 - i] = new double[] { x + prof[i][1] * wd, yb - prof[i][0] * h }; }
    if (tx) tpoly(dr, P, w, flat, shade, al, tf, Math.PI / 2, 0.4); else poly(dr, P, rgb(flat, shade), al, tf);
    if (twist) for (double f = 0.22; f < 0.78; f += 0.1) line(dr, x - 1.1 * wd, yb - (f + 0.04) * h, x + 1.1 * wd, yb - (f - 0.04) * h, 0.7, rgb(flat, 0.5), al, tf);
  }
  static final double[][] VASE = { { 0, 1.0 }, { 0.08, 1.0 }, { 0.16, 0.55 }, { 0.34, 0.5 }, { 0.48, 1.4 }, { 0.6, 0.6 }, { 0.8, 0.5 }, { 0.9, 1.1 }, { 1, 1.1 } };
  static final double[][] STRAIGHT = { { 0, 0.8 }, { 1, 0.8 } };
  static final double[][] TURN = { { 0, 1.0 }, { 0.1, 1.0 }, { 0.2, 0.5 }, { 0.3, 1.2 }, { 0.4, 0.5 }, { 0.5, 1.3 }, { 0.6, 0.5 }, { 0.7, 1.2 }, { 0.8, 0.5 }, { 0.9, 1.0 }, { 1, 1.0 } };
  /** a vertical post with an optional ball on top */
  static void newel(Painter dr, double x, double yb, double h, double wd, int w, double[] flat, double shade, boolean tx, double ball, double[] ballCol, double al, Tf tf) {
    tbar(dr, x, yb, x, yb - h, wd, w, flat, shade, tx, al, tf); line(dr, x - wd * 0.7, yb - h * 0.82, x + wd * 0.7, yb - h * 0.82, 0.9, rgb(flat, shade * 0.55), al, tf);
    if (ball > 0) tdisc(dr, x, yb - h - ball * 0.7, ball, w, ballCol != null ? ballCol : flat, ballCol != null ? 1 : shade * 1.1, tx && ballCol == null, al, tf);
  }
  /** a rope between two points that sags a little, with knots */
  static void manrope(Painter dr, double x1, double y1, double x2, double y2, double sag, double al, Tf tf) {
    int n = 12; double px = x1, py = y1;
    for (int i = 1; i <= n; i++) { double t = (double) i / n, x = x1 + (x2 - x1) * t, y = y1 + (y2 - y1) * t + sag * 4 * t * (1 - t); line(dr, px, py, x, y, 1.3, rgb(ROPE, 0.85), al, tf); if (i % 3 == 0 && i < n) tdisc(dr, x, y, 1.5, 0, ROPE, 1.05, false, al, tf); px = x; py = y; }
  }
  static void stair(Painter dr, Stair s, boolean good, double a, Tf tf) {
    Timbers.Timber tm = Timbers.structOf(s.w); double[] wood = good ? tm.col : c(160, 60, 52), tread = good ? tm.col : c(200, 84, 70);
    double len = Math.hypot(s.x1 - s.x0, s.y1 - s.y0); if (len < 1) return; int n = (int) Math.max(2, Math.round(len / 9)); long ra = Math.round(a); int w = s.w; boolean tx = good; double ang = Math.atan2(s.y1 - s.y0, s.x1 - s.x0);
    int kind = good ? Math.max(0, Math.min(7, s.kind)) : 0; double RH = 22;            // the rail stands RH above the steps
    if (kind == 7) {                                                                       // a ladder: two rails (near and far) and a rung every 9 px
      double lx = s.x1 - s.x0, ly = s.y1 - s.y0, ll = Math.hypot(lx, ly), px = -ly / ll * 3.2, py = lx / ll * 3.2;
      tbar(dr, s.x0 - px, s.y0 - py, s.x1 - px, s.y1 - py, 1.8, w, wood, 0.6, tx, a, tf);
      for (int k = 0; k <= n; k++) { double t = (double) k / n, x = s.x0 + lx * t, y = s.y0 + ly * t; tbar(dr, x - px, y - py, x + px, y + py, 1.3, w, tread, 1.0, tx, a, tf); }
      tbar(dr, s.x0 + px, s.y0 + py, s.x1 + px, s.y1 + py, 1.8, w, wood, 0.95, tx, a, tf);
      return;
    }
    if (kind == 0) {
      tbar(dr, s.x0, s.y0, s.x1, s.y1, 4, w, wood, 0.8, tx, a, tf);
      for (int k = 1; k < n; k++) { double t = (double) k / n, x = s.x0 + (s.x1 - s.x0) * t, y = s.y0 + (s.y1 - s.y0) * t; tbar(dr, x - 4, y, x + 4, y, 2.4, w, tread, tm.iron ? 1.15 : 1.05, tx, a, tf); }
      tbar(dr, s.x0, s.y0 - RH, s.x1, s.y1 - RH, 1.6, w, wood, 0.8, tx, ra, tf); tbar(dr, s.x0, s.y0, s.x0, s.y0 - RH, 1.6, w, wood, 0.8, tx, ra, tf); tbar(dr, s.x1, s.y1, s.x1, s.y1 - RH, 1.6, w, wood, 0.8, tx, ra, tf);
      return;
    }
    double sx = Math.signum(s.x1 - s.x0); if (sx == 0) sx = 1;
    if (kind == 2 || kind == 6) {                                                          // closed: a solid sawtooth of risers and treads
      double[][] P = new double[2 * n + 3][]; int m = 0; P[m++] = new double[] { s.x0, s.y0 };
      for (int k = 1; k <= n; k++) { double xa = s.x0 + (s.x1 - s.x0) * (k - 1.0) / n, xb = s.x0 + (s.x1 - s.x0) * k / n, yb = s.y0 + (s.y1 - s.y0) * k / n; P[m++] = new double[] { xa, yb }; P[m++] = new double[] { xb, yb }; }
      P[m++] = new double[] { s.x1, s.y1 + 9 }; P[m++] = new double[] { s.x0, s.y0 + 9 };
      tpoly(dr, java.util.Arrays.copyOf(P, m), w, wood, 0.72, a, tf, ang, 0.4);
      for (int k = 1; k <= n; k++) { double xa = s.x0 + (s.x1 - s.x0) * (k - 1.0) / n, xb = s.x0 + (s.x1 - s.x0) * k / n, yb = s.y0 + (s.y1 - s.y0) * k / n;
        tbar(dr, xa - sx * 0.6, yb, xb + sx * 0.6, yb, 1.8, w, tread, 1.18, tx, a, tf); if (kind == 6) line(dr, xa - sx * 0.6, yb + 1.0, xb + sx * 0.6, yb + 1.0, 0.8, rgb(BRASS, 0.95), a, tf);   // brass nosing
        line(dr, xa, yb, xa, s.y0 + (s.y1 - s.y0) * (k - 1.0) / n, 0.8, rgb(tm.col, 0.45), a, tf); }
      if (kind == 2) { tbar(dr, s.x0, s.y0 - RH, s.x1, s.y1 - RH, 2.2, w, wood, 0.85, tx, ra, tf); for (int k = 1; k < n; k += 2) { double t = (double) k / n, x = s.x0 + (s.x1 - s.x0) * t, y = s.y0 + (s.y1 - s.y0) * t; baluster(dr, x, y - 1.3, RH - 1.5, STRAIGHT, 1.0, w, wood, 0.85, tx, false, ra, tf); } newel(dr, s.x0, s.y0, RH + 2, 3.2, w, wood, 0.8, tx, 0, null, ra, tf); newel(dr, s.x1, s.y1, RH + 2, 3.2, w, wood, 0.8, tx, 0, null, ra, tf); return; }
      // grand: a panelled balustrade (a solid wall of wood with sunk panels), a gilt rail and big newels with brass balls
      double[][] W = { { s.x0, s.y0 - 1 }, { s.x1, s.y1 - 1 }, { s.x1, s.y1 - RH }, { s.x0, s.y0 - RH } };
      tpoly(dr, W, w, wood, 0.8, ra, tf, ang, 0.4);
      int pn = (int) Math.max(2, Math.round(len / 26));
      for (int k = 0; k < pn; k++) { double t0 = (k + 0.14) / pn, t1 = (k + 0.86) / pn; double[][] Q = new double[4][]; double[] ys = { 4.5, RH - 4.5 };
        Q[0] = new double[] { s.x0 + (s.x1 - s.x0) * t0, s.y0 + (s.y1 - s.y0) * t0 - ys[0] }; Q[1] = new double[] { s.x0 + (s.x1 - s.x0) * t1, s.y0 + (s.y1 - s.y0) * t1 - ys[0] };
        Q[2] = new double[] { Q[1][0], Q[1][1] - (ys[1] - ys[0]) }; Q[3] = new double[] { Q[0][0], Q[0][1] - (ys[1] - ys[0]) };
        tpoly(dr, Q, w, wood, 0.55, ra, tf, ang, 0.4); line(dr, Q[0][0], Q[0][1], Q[1][0], Q[1][1], 0.8, rgb(tm.col, 1.3), ra, tf); }
      tbar(dr, s.x0, s.y0 - RH - 1, s.x1, s.y1 - RH - 1, 3.0, w, BRASS, 1.0, false, ra, tf);
      for (int e = 0; e < 2; e++) { double x = e == 0 ? s.x0 : s.x1, y = e == 0 ? s.y0 : s.y1; newel(dr, x, y, RH + 7, 4.4, w, wood, 0.85, tx, 3.4, BRASS, ra, tf); }
      return;
    }
    // open stairs: a stringer with a tread for each step, then the rail work of the kind
    tbar(dr, s.x0, s.y0, s.x1, s.y1, kind == 3 ? 3 : 4, w, wood, 0.8, tx, a, tf);
    for (int k = 1; k < n; k++) { double t = (double) k / n, x = s.x0 + (s.x1 - s.x0) * t, y = s.y0 + (s.y1 - s.y0) * t; tbar(dr, x - (kind == 3 ? 3.2 : 4.5), y, x + (kind == 3 ? 3.2 : 4.5), y, kind == 3 ? 2.0 : 2.6, w, tread, tm.iron ? 1.15 : 1.05, tx, a, tf); }
    if (kind == 1 || kind == 4) {
      for (int k = 1; k < n; k++) { double t = (double) k / n, x = s.x0 + (s.x1 - s.x0) * t, y = s.y0 + (s.y1 - s.y0) * t; baluster(dr, x, y - 1.3, RH - 1.5, kind == 4 ? TURN : VASE, kind == 4 ? 1.3 : 1.25, w, wood, 0.85, tx, kind == 4, ra, tf); }
      tbar(dr, s.x0, s.y0 - RH, s.x1, s.y1 - RH, kind == 4 ? 3.0 : 2.6, w, wood, 0.95, tx, ra, tf);
      for (int e = 0; e < 2; e++) { double x = e == 0 ? s.x0 : s.x1, y = e == 0 ? s.y0 : s.y1; newel(dr, x, y, RH + (kind == 4 ? 7 : 3), kind == 4 ? 4.2 : 3.4, w, wood, 0.85, tx, kind == 4 ? 3.2 : 2.4, null, ra, tf); }
    } else if (kind == 3) {
      for (int e = 0; e < 2; e++) { double x = e == 0 ? s.x0 : s.x1, y = e == 0 ? s.y0 : s.y1; tbar(dr, x, y, x, y - RH - 4, 2.2, w, IRON_DK, 1.0, false, ra, tf); tdisc(dr, x, y - RH - 5, 2.2, w, BRASS, 1, false, ra, tf); }
      manrope(dr, s.x0, s.y0 - RH, s.x1, s.y1 - RH, 3.5, ra, tf); manrope(dr, s.x0, s.y0 - RH * 0.55, s.x1, s.y1 - RH * 0.55, 2.5, Math.round(a * 0.55), tf);
    } else {                                                                              // 5: a wrought-iron rail of scrolls, in iron whatever the stair is made of
      tbar(dr, s.x0, s.y0 - RH, s.x1, s.y1 - RH, 2.4, 24, IRON_DK, 0.6, true, a, tf); tbar(dr, s.x0, s.y0 - 3, s.x1, s.y1 - 3, 1.6, 24, IRON_DK, 0.55, true, a, tf);
      int pn = (int) Math.max(2, Math.round(len / 14));
      for (int k = 0; k <= pn; k++) { double t = (double) k / pn, x = s.x0 + (s.x1 - s.x0) * t, y = s.y0 + (s.y1 - s.y0) * t; tbar(dr, x, y - 2, x, y - RH, 1.4, 24, IRON_DK, 0.6, true, a, tf); }
      for (int k = 0; k < pn; k++) { double t = (k + 0.5) / pn, cx = s.x0 + (s.x1 - s.x0) * t, cy = s.y0 + (s.y1 - s.y0) * t - RH * 0.5, r = Math.min(5.2, len / pn * 0.32);          // a ring between the uprights, with a curl each side
        double px = cx + r, py = cy; for (int i = 1; i <= 14; i++) { double th = i * 2 * Math.PI / 14; line(dr, px, py, cx + r * Math.cos(th), cy + r * Math.sin(th), 1.1, rgb(IRON_DK, 1.6), a, tf); px = cx + r * Math.cos(th); py = cy + r * Math.sin(th); }
        tdisc(dr, cx, cy, 1.1, 24, BRASS, 1, false, a, tf); }
    }
  }
  /** how far behind the gun's mount point its breeching rope is bent on: the back of its carriage sprite (the old rule was a fixed half of the barrel length, which left the rope in the air behind a bombard whose bed is short) */
  public static double ropeRear(cp.Data.Cannon t) {
    double dflt = t.len * 0.52; if (t.art == null) return dflt; Art.Can A = Art.can(t.art); if (A == null) return dflt;
    double s = t.len / Math.hypot(A.mx - A.px, A.my - A.py), rear = 0;
    for (String k : new String[] { t.art0, t.art, t.art2, t.art3 }) { Art.Can c = k == null ? null : Art.can(k); if (c != null) rear = Math.max(rear, (c.w - c.px) * s); }
    return rear <= 0 ? dflt : Math.max(0.25 * t.len, Math.min(0.6 * t.len, 0.7 * rear));
  }
  /** the breeching rope and tackles of the deck guns, seen in the cutaway: bolts stay where the yard put them, the ropes follow the gun as it runs out and comes back, and a part rope hangs from its bolt */
  public static void gunRopes(Painter dr, cp.Body b, Tf tf, cp.Loose lo) {
    cp.Design d = b.idz; if (d == null) return;
    for (int i = 0; i < b.cannons.size() && i < d.mounts.size(); i++) {
      cp.Body.Gun g = b.cannons.get(i); cp.Design.Mount m = d.mounts.get(i); cp.Data.Cannon t = cp.Data.CANNONS[m.type]; if (!g.alive || t == null || m.band != cp.Design.NOBAND || m.free) continue;
      double f = Math.cos(Math.toRadians(cp.yard.YardDraw.dockAim(m.type, null))) >= 0 ? 1 : -1, len = t.len, ph = cp.Jx.tr(t.ph) ? t.ph : 18, th = Math.max(0.9, cp.Loose.ropeD(m, t) * 0.18), gx = g.mx + g.rx, gy = g.my;
      boolean bOff = lo != null && i < lo.ng && lo.gBrkOff[i], tOff = lo != null && i < lo.ng && lo.gTkOff[i]; double[] col = { 196, 170, 116 };
      double rr = ropeRear(t), cx = gx - f * rr, cy = gy - ph * 0.5, bx = m.x - f * (rr + cp.Loose.RLEN + 8), by = m.y - 3, mx = (cx + bx) / 2, my = (cy + by) / 2 + 3 * (1 - Math.min(1, Math.hypot(cx - bx, cy - by) / (cp.Loose.RLEN + 8)));
      if (bOff) { line(dr, bx, by, bx + f * 4, by + 9, th, rgb(col, 0.8), 255, tf); } else { line(dr, cx, cy, mx, my, th, rgb(col, 0.9), 255, tf); line(dr, mx, my, bx, by, th, rgb(col, 0.9), 255, tf); }
      if (!tOff) { line(dr, gx + f * len * 0.18, gy - 4, m.x + f * (len * 0.18 + 24), m.y - 2, th * 0.7, rgb(col, 0.85), 255, tf); line(dr, gx - f * len * 0.1, gy - 5, m.x - f * (len * 0.1 + 18), m.y - 2, th * 0.7, rgb(col, 0.85), 255, tf); }
      tdisc(dr, bx, by, 1.8, 0, new double[] { 40, 40, 46 }, 1, false, 255, tf); tdisc(dr, m.x + f * (len * 0.18 + 24), m.y - 2, 1.6, 0, new double[] { 40, 40, 46 }, 1, false, 255, tf);
    }
  }
  public static void stairs(Painter dr, List<Stair> st, Tf tf, double a, boolean[] ok) {
    if (st == null) return;
    for (int i = 0; i < st.size(); i++) stair(dr, st.get(i), ok == null || i >= ok.length || ok[i], a, tf);
  }
}
