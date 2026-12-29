package cp.draw;

import cp.*;
import java.util.*;

/** the cutaway side view of a ship (like a naval architect's plan): the hull see-through, the decks, rooms, furniture and stairs inside it, and the masts stepping down through the decks to the keel */
public final class GfxCut {
  private GfxCut() { }
  /** how solid the hull is drawn over the inside (0..255) */
  public static final double HULL_A = 38;
  /** lowest point of the hull under x (the keel line), or NaN when the hull is not there */
  public static double keelAt(Design d, double x) {
    double lo = Double.NaN;
    for (Block b : d.blocks) { if (b.pts == null || b.pts.length < 3) continue;
      for (Geo.Part p : Geo.convexPartsNC(Geo.copy(b.pts))) { double[] s = Geo.vSpan(p.pts, x); if (s != null && (Double.isNaN(lo) || s[1] > lo)) lo = s[1]; } }
    return lo;
  }
  /** the decks, beams, walls, rooms, furniture, beds and stairs of the ship, inside the hull */
  public static void inside(Painter dr, Design d, Gfx.Tf tf) {
    for (Block b : d.blocks) { if (b.pts == null || b.pts.length < 3) continue;         // the far side of the hull, seen from inside: pale planking the rooms stand against
      Data.Mat mt = Data.MATS.get(b.mat); int tx = b.tex != Integer.MIN_VALUE ? b.tex : mt != null && mt.tex != Integer.MIN_VALUE ? mt.tex : -1; double[] base = tx >= 0 ? Gfx.woodAvg(tx, b.tint) : mt != null ? mt.col : new double[] { 120, 90, 60 }; double[] col = { Math.min(255, base[0] * 0.45 + 40), Math.min(255, base[1] * 0.45 + 34), Math.min(255, base[2] * 0.45 + 30) };
      Gfx.poly(dr, b.pts, col, 255, tf); }
    GfxInside.papers(dr, d.rooms, tf, 255);
    GfxInside.interior(dr, d.decks, d.beams, d.walls, tf, 255, new ArrayList<>(), null);
    GfxInside.furniture(dr, d.furn, tf, 255); GfxInside.beds(dr, d.beds, tf, 255, null, d); GfxInside.stairs(dr, d.stairs, tf, 255, null); GfxInside.hullDoors(dr, d.hdoors, tf, 255);
    masts(dr, d, tf);
  }
  /** the hull's cut edge in the cutaway: a solid wood wall along the inside of the outline (planking, frames and fill) in the real wood texture, without any lines.
   *  Thickness = the hull thickness slider (9 px at x1.0); it grows toward the keel by Design.wallShape. It has depth: a lit lip, the body, a shaded inner face and a soft shadow on what stands behind it.
   *  Every piece is cut to its hull piece, so nothing sticks out of the hull; edges shared with another hull piece or opened by the Opening tool stay bare. The shapes are cached until the design changes. */
  static final class WItem { double[][] pts; int w; double[] col; double sh, ang; boolean shadow; double alpha; }
  static String wKey = ""; static ArrayList<WItem> wItems = new ArrayList<>();
  public static void wall(Painter dr, Design d, Gfx.Tf tf) {
    StringBuilder kb = new StringBuilder().append(d.hullThick()).append('|').append(d.wallShape).append('|').append(Arrays.deepToString(d.wpatch.toArray())).append('|'); for (double[] pr : d.ports()) kb.append(Arrays.toString(pr));
    for (Block b : d.blocks) { kb.append('#').append(b.wood).append(Arrays.deepHashCode(b.pts)).append(Arrays.deepHashCode(b.open)); }
    String key = kb.toString(); if (!key.equals(wKey)) { wItems = wallItems(d); wKey = key; }
    for (WItem it : wItems) { if (it.shadow) Gfx.poly(dr, it.pts, it.col, it.alpha, tf); else Gfx.tpoly(dr, it.pts, it.w, it.col, it.sh, 255, tf, it.ang, 0.5); }
  }
  static ArrayList<WItem> wallItems(Design d) {
    ArrayList<WItem> out = new ArrayList<>(); double base = Design.WALL_PX * d.hullThick(), shape = d.wallShape;
    java.awt.geom.Area ports = new java.awt.geom.Area(); for (double[] pr : d.ports()) ports.add(new java.awt.geom.Area(new java.awt.geom.Rectangle2D.Double(pr[0], pr[1], pr[2] - pr[0], pr[3] - pr[1])));
    PORTS = ports;
    for (int bi = 0; bi < d.blocks.size(); bi++) { Block b = d.blocks.get(bi); double[][] P0 = b.pts; int n0 = P0 == null ? 0 : P0.length; if (n0 < 3) continue;
      ArrayList<double[]> rp = new ArrayList<>(); ArrayList<Integer> re = new ArrayList<>();      // the outline cut into short stretches where a brushed area lies, so the wall can swell inside it
      for (int i = 0; i < n0; i++) { double[] a0 = P0[i], e0 = P0[(i + 1) % n0]; rp.add(a0); re.add(i); if (!d.wpatch.isEmpty()) { double L0 = Math.hypot(e0[0] - a0[0], e0[1] - a0[1]); int k = (int) Math.min(40, Math.floor(L0 / 8)); for (int q = 1; q <= k; q++) { rp.add(new double[] { a0[0] + (e0[0] - a0[0]) * q / (k + 1.0), a0[1] + (e0[1] - a0[1]) * q / (k + 1.0) }); re.add(i); } } }
      double[][] P = rp.toArray(new double[0][]); int n = P.length;
      java.awt.geom.Path2D.Double pp = new java.awt.geom.Path2D.Double(); pp.moveTo(P[0][0], P[0][1]); for (int i = 1; i < n; i++) pp.lineTo(P[i][0], P[i][1]); pp.closePath(); java.awt.geom.Area inside = new java.awt.geom.Area(pp);
      double y0 = 1e9, y1 = -1e9, ar = 0; for (int i = 0; i < n; i++) { y0 = Math.min(y0, P[i][1]); y1 = Math.max(y1, P[i][1]); double[] q = P[(i + 1) % n]; ar += P[i][0] * q[1] - q[0] * P[i][1]; }
      double sg = ar > 0 ? 1 : -1, hh = Math.max(1, y1 - y0), tcap = 0.2 * Math.sqrt(Math.abs(ar) / 2);       // a small piece (the rudder) never turns into solid wood
      int w = b.wood != Integer.MIN_VALUE ? b.wood : 4; double[] col = Timbers.structOf(w).col;
      double[][] N = new double[n][], Q = new double[n][];
      for (int i = 0; i < n; i++) { double[] a = P[(i + n - 1) % n], c = P[i], e = P[(i + 1) % n];
        double[] n1 = nrm(c[0] - a[0], c[1] - a[1], sg), n2 = nrm(e[0] - c[0], e[1] - c[1], sg); double mx = n1[0] + n2[0], my = n1[1] + n2[1], ml = Math.hypot(mx, my); if (ml < 1e-6) { mx = n1[0]; my = n1[1]; ml = 1; } mx /= ml; my /= ml;
        double mul = b.patchMul(c[0], c[1]); double dot = Math.max(0.55, mx * n1[0] + my * n1[1]), t = Math.min(tcap * Math.max(1, mul), base * mul * (1 + 2 * shape * ((c[1] - y0) / hh))); N[i] = new double[] { mx, my }; Q[i] = new double[] { c[0] + mx * t / dot, c[1] + my * t / dot }; }
      for (int i = 0; i < n; i++) { int j = (i + 1) % n; double[] a = P[i], e = P[j]; if (Math.hypot(e[0] - a[0], e[1] - a[1]) < 0.5) continue;
        if (b.open != null) { boolean op = false; for (double[] o : b.open) if ((int) o[0] == re.get(i) && o[2] - o[1] > 0.02) op = true; if (op) continue; }
        double[] nn = nrm(e[0] - a[0], e[1] - a[1], sg), mid = { (a[0] + e[0]) / 2 - nn[0] * 1.5, (a[1] + e[1]) / 2 - nn[1] * 1.5 }; boolean shared = false;     // a point just outside the edge: inside another piece = a joint, not a skin
        for (int k = 0; k < d.blocks.size() && !shared; k++) if (k != bi && d.blocks.get(k).pts != null && Geo.pointInPolyAny(d.blocks.get(k).pts, mid[0], mid[1])) shared = true;
        if (shared) continue;
        double ang = Math.atan2(e[1] - a[1], e[0] - a[0]); double t = Math.max(Math.hypot(Q[i][0] - a[0], Q[i][1] - a[1]), Math.hypot(Q[j][0] - e[0], Q[j][1] - e[1]));
        double fl = Math.min(0.2, 2.6 / Math.max(1, t)), fs = Math.min(0.26, 3.4 / Math.max(1, t));          // the lip (lit) and the inner face (in shade), as shares of the thickness
        double[] f0 = { 0, fl, 1 - fs, 1 }; double[] sh = { 1.3, 0.97, 0.55 };
        for (int k = 0; k < 3; k++) cutTo(out, inside, new double[][] { mixp(a, Q[i], f0[k]), mixp(e, Q[j], f0[k]), mixp(e, Q[j], f0[k + 1]), mixp(a, Q[i], f0[k + 1]) }, w, col, sh[k], ang, false, 255);
        for (int k = 0; k < 2; k++) { double o0 = k == 0 ? 0 : 3.5, o1 = k == 0 ? 3.5 : 8; cutTo(out, inside, new double[][] { off(Q[i], N[i], o0), off(Q[j], N[j], o0), off(Q[j], N[j], o1), off(Q[i], N[i], o1) }, w, new double[] { 8, 5, 3 }, 1, ang, true, k == 0 ? 70 : 32); }
      } }
    return out;
  }
  /** the piece cut to the hull piece (the area inside the outline), so a corner or a narrow notch never pushes wood outside the hull */
  static java.awt.geom.Area PORTS = new java.awt.geom.Area();
  static void cutTo(ArrayList<WItem> out, java.awt.geom.Area inside, double[][] q, int w, double[] col, double sh, double ang, boolean shadow, double alpha) {
    java.awt.geom.Path2D.Double pp = new java.awt.geom.Path2D.Double(); pp.moveTo(q[0][0], q[0][1]); for (int i = 1; i < q.length; i++) pp.lineTo(q[i][0], q[i][1]); pp.closePath();
    java.awt.geom.Area a = new java.awt.geom.Area(pp); if (!shadow || true) a.intersect(inside); if (!shadow) a.subtract(PORTS); if (a.isEmpty()) return;
    ArrayList<double[]> cur = new ArrayList<>(); double[] c = new double[6];
    for (java.awt.geom.PathIterator it = a.getPathIterator(null, 0.25); !it.isDone(); it.next()) { int t = it.currentSegment(c);
      if (t == java.awt.geom.PathIterator.SEG_MOVETO) { cur = new ArrayList<>(); cur.add(new double[] { c[0], c[1] }); }
      else if (t == java.awt.geom.PathIterator.SEG_LINETO) cur.add(new double[] { c[0], c[1] });
      else if (t == java.awt.geom.PathIterator.SEG_CLOSE && cur.size() >= 3) { WItem it2 = new WItem(); it2.pts = cur.toArray(new double[0][]); it2.w = w; it2.col = col; it2.sh = sh; it2.ang = ang; it2.shadow = shadow; it2.alpha = alpha; out.add(it2); } }
  }
  // ---- the far wall seen from inside: dark inner planking with the frames (ribs) standing along it
  static String fKey = ""; static ArrayList<WItem> fItems = new ArrayList<>();
  public static void innerFace(Painter dr, Design d, Gfx.Tf tf) {
    StringBuilder kb = new StringBuilder(); for (Block b : d.blocks) kb.append('#').append(b.wood).append(Arrays.deepHashCode(b.pts)); kb.append(d.bands.size()); for (Band bd : d.bands) kb.append(bd.hashCode()); String key = kb.toString();
    if (!key.equals(fKey)) { fKey = key; fItems = new ArrayList<>();
      List<Object[]> shapes = new ArrayList<>(); for (Block b : d.blocks) shapes.add(new Object[] { b.pts, b.wood });
      try { for (Bands.Poly bp : Bands.polys(d.blocks, d.bands)) if (bp.pts != null && bp.blk >= 0 && bp.blk < d.blocks.size()) shapes.add(new Object[] { bp.pts, d.blocks.get(bp.blk).wood }); } catch (RuntimeException e) { }   // the side bands are hull too
      for (Object[] sh : shapes) { double[][] bpts = (double[][]) sh[0]; int bwood = (Integer) sh[1]; if (bpts == null || bpts.length < 3) continue; double x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9; for (double[] q : bpts) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); y0 = Math.min(y0, q[1]); y1 = Math.max(y1, q[1]); }
        java.awt.geom.Path2D.Double pp = new java.awt.geom.Path2D.Double(); pp.moveTo(bpts[0][0], bpts[0][1]); for (int i = 1; i < bpts.length; i++) pp.lineTo(bpts[i][0], bpts[i][1]); pp.closePath(); java.awt.geom.Area in = new java.awt.geom.Area(pp);
        cutTo(fItems, in, bpts, bwood, new double[] { 120, 84, 52 }, 0.38, 0, false, 255);                       // the inner skin: planks, dark in the shade of the deck above
        for (double x = Math.ceil(x0 / 29) * 29; x < x1; x += 29) cutTo(fItems, in, new double[][] { { x - 3, y0 - 2 }, { x + 3, y0 - 2 }, { x + 3, y1 + 2 }, { x - 3, y1 + 2 } }, 4, new double[] { 130, 92, 56 }, 0.7, 90, false, 255);   // a frame (rib) every ~1.1 m
        for (double x = Math.ceil(x0 / 29) * 29; x < x1; x += 29) cutTo(fItems, in, new double[][] { { x + 3, y0 - 2 }, { x + 7, y0 - 2 }, { x + 7, y1 + 2 }, { x + 3, y1 + 2 } }, 4, new double[] { 20, 12, 6 }, 0.2, 0, true, 80); } }          // its shadow on the planks
    PORTS = new java.awt.geom.Area();
    for (WItem it : fItems) { if (it.shadow) Gfx.poly(dr, it.pts, it.col, it.alpha, tf); else Gfx.tpoly(dr, it.pts, it.w, it.col, it.sh, 255, tf, it.ang, 0.5); }
  }
  static double[] mixp(double[] a, double[] b, double f) { return new double[] { a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f }; }
  static double[] off(double[] q, double[] n, double o) { return new double[] { q[0] + n[0] * o, q[1] + n[1] * o }; }
  static double[] nrm(double dx, double dy, double sg) { double l = Math.hypot(dx, dy); if (l < 1e-9) return new double[] { 0, 0 }; return new double[] { -dy / l * sg, dx / l * sg }; }
  /** each mast goes on down from its deck to the keel: the foot stands in a step on the keelson, and at every deck it passes there is a collar (the partners) that holds it */
  public static void masts(Painter dr, Design d, Gfx.Tf tf) {
    for (Mast m : d.masts) {
      if (!m.alive || Sails.isRopeSail(m) || m.hin > 0 || m.rig.equals("jib")) continue;
      double keel = keelAt(d, m.x); if (Double.isNaN(keel) || keel <= m.y + 6) continue;
      double w = m.pw != 0 ? m.pw : 7, yb = keel - Math.max(5, w * 0.55);
      double[][] pole = { { m.x - w / 2, m.y }, { m.x + w / 2, m.y }, { m.x + w / 2, yb }, { m.x - w / 2, yb } };
      double[] POLE = m.wood != Integer.MIN_VALUE ? rgbMul(Timbers.timberOf(m.wood).col, 0.72) : Gfx.POLE;
      if (!GfxCloth.sparFill(dr, pole, "mast", POLE, tf, m.x, m.y, 1, 0, 255)) Gfx.poly(dr, pole, POLE, 255, tf);
      Gfx.line(dr, m.x - w / 2, m.y, m.x - w / 2, yb, 1.1, rgbMul(POLE, 0.55), 255, tf); Gfx.line(dr, m.x + w / 2, m.y, m.x + w / 2, yb, 1.1, rgbMul(POLE, 0.55), 255, tf);
      double[] dark = rgbMul(Gfx.POLE, 0.55);
      for (Design.Deck k : d.decks) { if (k.y <= m.y + 2 || k.y >= yb || m.x < k.x0 || m.x > k.x1) continue; double th = Math.max(5, k.t) * 1.5;       // the partners: a framed collar where the mast crosses a deck
        Gfx.poly(dr, new double[][] { { m.x - w * 0.95, k.y - th / 2 }, { m.x + w * 0.95, k.y - th / 2 }, { m.x + w * 0.95, k.y + th / 2 }, { m.x - w * 0.95, k.y + th / 2 } }, dark, 255, tf);
        Gfx.line(dr, m.x - w * 0.95, k.y - th / 2, m.x + w * 0.95, k.y - th / 2, 1, rgbMul(dark, 1.6), 255, tf); }
      Gfx.poly(dr, new double[][] { { m.x - w * 1.3, yb - w * 0.2 }, { m.x + w * 1.3, yb - w * 0.2 }, { m.x + w * 1.6, keel }, { m.x - w * 1.6, keel } }, dark, 255, tf);       // the step on the keelson
      Gfx.line(dr, m.x - w * 1.3, yb - w * 0.2, m.x + w * 1.3, yb - w * 0.2, 1.2, rgbMul(dark, 1.7), 255, tf);
    }
  }
  static double[] rgbMul(double[] c, double k) { return new double[] { Math.min(255, c[0] * k), Math.min(255, c[1] * k), Math.min(255, c[2] * k) }; }
}
