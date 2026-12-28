package cp;

import java.util.*;
import static cp.Geo.*;
import static cp.Sails.*;
import cp.Sails.Shape;

/** sails.js (ropes and rig): which rope end lands where, which sail corners are tied, and the mast physics. */
public final class Rig {
  private Rig() {}
  public static final double CORNER_TOL = 10, TN_MAX = 80, XT_WF = 0.1;

  /** where a rope end lands: hull / pole / sail / free */
  public static final class Cls { public String t; public int mi = -1, blk = -1; public double frac; Cls(String t) { this.t = t; } }
  public static final class IRope {
    public double[] a, b; public String t; public double w = Double.NaN, gr; public int gc, cn = 1, fe; public boolean ts; public String kind = "loose"; public Cls ca, cb; public ArrayList<int[]> corners = new ArrayList<>(); public boolean tie, tieA, tieB;
    public double[] da = {0, 0}, db = {0, 0}; public ArrayList<Integer> hb = new ArrayList<>(), mm = new ArrayList<>(); public int mi = -1, blk = -1; public double frac, hx;
  }
  public static final class RopeInfo { public ArrayList<IRope> ropes = new ArrayList<>(); public ArrayList<Mast> masts = new ArrayList<>(); }

  public static ArrayList<Mast.Xt> xtList(Mast k) { return k != null && !isFixed(k) && !isRopeSail(k) && k.xt != null ? k.xt : new ArrayList<>(); }
  public static final class XtPt { public double y, x0, x1, w, f; public boolean nest; public int kd, jt; }
  public static ArrayList<XtPt> xtPts(Mast k) {
    ArrayList<XtPt> r = new ArrayList<>();
    for (Mast.Xt q : xtList(k)) { XtPt p = new XtPt(); double wf = q.wf != 0 ? q.wf : XT_WF; p.w = Math.max(6, wf * k.h); p.y = k.y - clamp(q.f, 0.2, 1) * k.h; p.x0 = k.x - p.w; p.x1 = k.x + p.w; p.f = q.f; p.nest = q.nest; p.kd = q.kd; p.jt = q.jt; if (k.cutH > 0 && k.y - p.y > k.cutH) continue; r.add(p); }
    return r;
  }
  public static double[][] attachPoints(Mast k) {
    Mast c = k.copy(); c.pulls = null; Shape sh = mastShape(c, 1, 0, null, false); ArrayList<double[]> out = new ArrayList<>();
    for (double[][] cc : sh.corners) for (double[] q : cc) out.add(q);
    out.addAll(sh.rings);
    HashSet<String> seen = new HashSet<>(); ArrayList<double[]> r = new ArrayList<>();
    for (double[] p : out) { double[] q = { Math.round(p[0]), Math.round(p[1]) }; String key = (long) q[0] + "," + (long) q[1]; if (seen.add(key)) r.add(q); }
    return r.toArray(new double[0][]);
  }

  public static RopeInfo ropeInfo(List<Block> blocks, List<Mast> masts, List<Design.Rope> ropes, double facing) { return ropeInfo(blocks, masts, ropes, facing, null); }
  /** expd: the already expanded parts of these blocks (Body.expand(blocks)), when the caller has them; only their outlines are read */
  public static RopeInfo ropeInfo(List<Block> blocks, List<Mast> masts, List<Design.Rope> ropes, double facing, List<Body.ExpPart> expd) {
    double f = facing != 0 ? facing : 1;
    ArrayList<double[][]> hulls = new ArrayList<>(); for (Body.ExpPart bl : expd != null ? expd : Body.expand(blocks)) hulls.add(normalizePoly(bl.pts));
    ArrayList<Shape> shapes = new ArrayList<>(); for (Mast k : masts) { Mast c = k.copy(); c.pulls = null; c.slackS = null; shapes.add(mastShape(c, f, 0, null, false)); }
    RopeInfo out = new RopeInfo();
    for (int i = 0; i < masts.size(); i++) {
      Mast m = new Mast(); m.pulls = new ArrayList<>(); m.sails = new ArrayList<>(); Shape sh = shapes.get(i);
      for (int si = 0; si < sh.corners.size(); si++) { double[][] c = sh.corners.get(si); Mast.SailRt s = new Mast.SailRt(); s.c = new double[][] { { c[0][0], c[0][1] }, { c[1][0], c[1][1] } }; s.att = new boolean[c.length]; s.area = Math.abs(polyArea(si < sh.sails.size() ? sh.sails.get(si) : new double[][] { { 0, 0 } })); m.sails.add(s); }
      m.sailF = 1; m.slackS = new double[0]; out.masts.add(m);
    }
    ArrayList<double[][]> apCache = new ArrayList<>(); for (int i = 0; i < masts.size(); i++) apCache.add(null);
    for (Design.Rope r : ropes) {
      Cls ca = cls(r.a, hulls, shapes, masts, f), cb = cls(r.b, hulls, shapes, masts, f); IRope o = new IRope(); o.a = r.a; o.b = r.b; o.ca = ca; o.cb = cb; o.t = r.t; o.w = r.w; o.ts = r.ts; o.gc = r.gc; o.gr = r.gr; o.cn = r.cn; o.fe = r.fe;
      if ("rat".equals(r.t)) {
        if (ca.t.equals("hull")) o.hb.add(ca.blk); if (cb.t.equals("hull")) o.hb.add(cb.blk);
        if (ca.t.equals("pole") || ca.t.equals("sail")) o.mm.add(ca.mi); if (cb.t.equals("pole") || cb.t.equals("sail")) o.mm.add(cb.mi);
        out.ropes.add(o); continue;
      }
      Cls h = ca.t.equals("hull") ? ca : cb.t.equals("hull") ? cb : null; Cls other = h == ca ? cb : ca; double[] hp = h == ca ? r.a : r.b;
      if (h != null && other.t.equals("pole")) { o.kind = "stay"; o.mi = other.mi; o.frac = other.frac; o.blk = h.blk; o.hx = hp[0]; }
      else if (h != null && other.t.equals("sail")) { o.kind = "sheet"; o.mi = other.mi; o.blk = h.blk; o.hx = hp[0]; }
      double tn = clamp(Double.isNaN(r.tn) ? 0 : r.tn, -TN_MAX, TN_MAX);
      for (int side = 0; side < 2; side++) {
        Cls mine = side == 0 ? ca : cb, theirs = side == 0 ? cb : ca; double[] pt = side == 0 ? r.a : r.b, tp = side == 0 ? r.b : r.a;
        boolean free = theirs.t.equals("free"), tied = false;
        for (int mi = 0; mi < out.masts.size(); mi++) { Mast m = out.masts.get(mi); for (int si = 0; si < m.sails.size(); si++) { Mast.SailRt sa = m.sails.get(si); for (int ci = 0; ci < sa.c.length; ci++) { double[] cp = sa.c[ci];
          if (Jx.hypot(cp[0] - pt[0], cp[1] - pt[1]) <= CORNER_TOL) {
            boolean cu = hasCust(masts.get(mi), si);
            if (!free) { o.corners.add(new int[] { mi, si, ci }); sa.att[ci] = true; }
            tied = true; m.pulls.add(new double[] { cp[0], cp[1], tp[0], tp[1], tn, cu ? 1 : 0 });
          } } } }
        for (int mi = 0; mi < shapes.size(); mi++) { Shape sh = shapes.get(mi);
          for (Map.Entry<Integer, double[][]> e : sh.vertsAt.entrySet()) { int si = e.getKey();
            for (double[] vp : e.getValue()) {
              if (Jx.hypot(vp[0] - pt[0], vp[1] - pt[1]) > CORNER_TOL) continue;
              Mast cl = out.masts.get(mi); Mast.SailRt cc = si < cl.sails.size() ? cl.sails.get(si) : null; boolean skip = false;
              if (cc != null) for (double[] c : cc.c) if (Jx.hypot(c[0] - vp[0], c[1] - vp[1]) < 0.5) { skip = true; break; }
              if (skip) continue;
              tied = true; out.masts.get(mi).pulls.add(new double[] { vp[0], vp[1], tp[0], tp[1], tn, 1 });
            } } }
        if (!tied) for (int mi = 0; mi < masts.size(); mi++) {
          if (tied) break;
          Mast k = masts.get(mi); double[][] aps = apCache.get(mi); if (aps == null) { aps = attachPoints(k); apCache.set(mi, aps); }
          boolean any = false; for (double[] q : aps) if (Jx.hypot(q[0] - pt[0], q[1] - pt[1]) <= CORNER_TOL) { any = true; break; }
          if (!any) for (double[] y : shapes.get(mi).yards) if (distSeg(pt[0], pt[1], new double[] { y[0], y[1] }, new double[] { y[2], y[3] })[0] <= (y[4] != 0 ? y[4] : 2.6) / 2 + 5) { any = true; break; }
          if (any) { tied = true; out.masts.get(mi).pulls.add(new double[] { pt[0], pt[1], tp[0], tp[1], tn, 0 }); }
        }
        if (tied) { o.tie = true; if (side == 0) o.tieA = true; else o.tieB = true; }
        if (tied && tn != 0) { double L = Jx.hypot(tp[0] - pt[0], tp[1] - pt[1]); if (L == 0) L = 1; double[] dd = { (tp[0] - pt[0]) / L * tn, (tp[1] - pt[1]) / L * tn }; if (side == 0) o.da = dd; else o.db = dd; }
      }
      if (ca.t.equals("hull")) o.hb.add(ca.blk); if (cb.t.equals("hull")) o.hb.add(cb.blk);
      if (ca.t.equals("pole") || ca.t.equals("sail")) o.mm.add(ca.mi); if (cb.t.equals("pole") || cb.t.equals("sail")) o.mm.add(cb.mi);
      out.ropes.add(o);
    }
    for (int i = 0; i < masts.size(); i++) {
      Mast k = masts.get(i), m = out.masts.get(i); int left = 0, right = 0;
      for (IRope o : out.ropes) if (o.kind.equals("stay") && o.mi == i && o.frac >= 0.35) { if (o.hx < k.x - 4) left++; else if (o.hx > k.x + 4) right++; }
      sailPower(m, k.rig);
    }
    return out;
  }

  static Cls cls(double[] p, ArrayList<double[][]> hulls, ArrayList<Shape> shapes, List<Mast> masts, double f) {
    java.util.function.IntSupplier ringNear = () -> {
      for (int mi = 0; mi < masts.size(); mi++) {
        if (masts.get(mi).sailGone) continue; Shape sh = shapes.get(mi);
        for (double[][] c : sh.corners) for (double[] q : c) if (Jx.hypot(q[0] - p[0], q[1] - p[1]) <= CORNER_TOL) return mi;
        for (double[][] vs : sh.vertsAt.values()) for (double[] q : vs) if (Jx.hypot(q[0] - p[0], q[1] - p[1]) <= CORNER_TOL) return mi;
      }
      return -1;
    };
    for (int i = 0; i < hulls.size(); i++) if (pointInPoly(hulls.get(i), p[0], p[1], 6)) { int rm = ringNear.getAsInt(); if (rm >= 0) { Cls c = new Cls("sail"); c.mi = rm; return c; } Cls c = new Cls("hull"); c.blk = i; return c; }
    for (int i = 0; i < masts.size(); i++) if (isRopeSail(masts.get(i))) { double[][] cc = shapes.get(i).corners.isEmpty() ? new double[0][] : shapes.get(i).corners.get(0); for (double[] cp : cc) if (Jx.hypot(cp[0] - p[0], cp[1] - p[1]) <= CORNER_TOL) { Cls c = new Cls("sail"); c.mi = i; return c; } }
    for (int i = 0; i < masts.size(); i++) for (XtPt x : xtPts(masts.get(i))) { if (distSeg(p[0], p[1], new double[] { x.x0, x.y }, new double[] { x.x1, x.y })[0] <= (x.nest ? 7 : 5)) { Cls c = new Cls("pole"); c.mi = i; c.frac = clamp((masts.get(i).y - x.y) / masts.get(i).h, 0.05, 1); return c; } }
    for (int i = 0; i < masts.size(); i++) {
      Mast k = masts.get(i);
      if (isRopeSail(k)) continue;
      double kw = k.pw != 0 ? k.pw : 7;
      if (isFixed(k)) {
        double[] r = distSeg(p[0], p[1], new double[] { k.x, k.y }, mastTip(k, f));
        if (r[0] <= kw / 2 + 7 && Jx.hypot(p[0] - k.x, p[1] - k.y) > 2) { Cls c = new Cls("pole"); c.mi = i; c.frac = Jx.hypot(r[1] - k.x, r[2] - k.y) / k.h; return c; }
        continue;
      }
      if (Math.abs(p[0] - k.x) <= kw / 2 + 7 && p[1] <= k.y - 10 && p[1] >= k.y - k.h - 8) { Cls c = new Cls("pole"); c.mi = i; c.frac = (k.y - p[1]) / k.h; return c; }
    }
    { int bi = -1; double bd = CORNER_TOL + 1e-9;
      for (int i = 0; i < shapes.size(); i++) if (!masts.get(i).sailGone) for (double[][] c : shapes.get(i).corners) for (double[] cp : c) { double dd = Jx.hypot(cp[0] - p[0], cp[1] - p[1]); if (dd < bd) { bd = dd; bi = i; } }
      if (bi >= 0) { Cls c = new Cls("sail"); c.mi = bi; return c; } }
    for (int i = 0; i < masts.size(); i++) for (double[][] sp : shapes.get(i).sails) {
      boolean near = pointInPolyAny(sp, p[0], p[1]);
      for (int j = 0; j < sp.length && !near; j++) if (Jx.hypot(sp[j][0] - p[0], sp[j][1] - p[1]) <= 16) near = true;
      if (near) { Cls c = new Cls("sail"); c.mi = i; return c; }
    }
    for (int si = 0; si < shapes.size(); si++) for (double[] y : shapes.get(si).yards) if (distSeg(p[0], p[1], new double[] { y[0], y[1] }, new double[] { y[2], y[3] })[0] <= (y[4] != 0 ? y[4] : 2.6) / 2 + 5) { Cls c = new Cls("sail"); c.mi = si; return c; }
    return new Cls("free");
  }

  /** area-weighted drive factor and per-sail slackness from the tied corners */
  public static void sailPower(Mast m, String rig) {
    double a = 0, p = 0; ArrayList<Double> sl = new ArrayList<>();
    if (m.sailGone) { m.sailF = 0; m.slackS = new double[0]; return; }
    int si0 = -1; int[] cc = m.ccut != null && m.ccut.length == m.sails.size() ? m.ccut.clone() : new int[m.sails.size()]; boolean ccChanged = false;
    for (Mast.SailRt s : m.sails) {
      si0++; if (Sails.goneAt(m, si0)) { sl.add(0.0); s.f = 0; continue; }       // a sail shot away on its own draws nothing and has no corners to lose
      int n = s.att.length, lost = 0; double loss = 0; boolean studSail = si0 >= Sails.nBase(m); for (int c = 0; c < n; c++) if (!s.att[c] && !studSail) { lost++; boolean was = s.tied0 != null && c < s.tied0.length && s.tied0[c];
        loss += (was ? 1.0 : 0.5) / n;      // a corner that had its sheet and lost it lets the wind blow the sail back: half of the sail's drive for each of the two, and with both gone the sail is useless
        if (was && (cc[si0] >> c & 1) == 0) { cc[si0] |= 1 << c; ccChanged = true; } }
      double f = 1 - loss;
      if ((rig.equals("staysail") || rig.equals("jibsail")) && lost == n) f = 0.15;
      a += s.area; p += s.area * Math.max(0, f); sl.add((double) lost / n); s.f = f;
    }
    if (ccChanged) m.ccut = cc;
    m.slackS = new double[sl.size()]; for (int i = 0; i < m.slackS.length; i++) m.slackS[i] = sl.get(i);
    m.sailF = a > 0 ? p / a : 1;
  }
  /** the same corner rules on a live ship: ropes can be shot through, anchors can be shot away */
  public static void rigRecompute(Body b) {
    for (Mast k : b.masts) if (k.sails != null) for (Mast.SailRt s : k.sails) s.att = new boolean[s.c.length];
    for (Body.RopeRt r : b.ropes) {
      if (!r.alive) continue;
      boolean dead = false; for (int i : r.hb) if (!b.blocks.get(i).alive) dead = true;
      if (dead) { r.alive = false; continue; }
      boolean skip = false; for (int i : r.mm) if (i >= b.masts.size() || !b.masts.get(i).alive) skip = true;
      if (skip) continue;
      for (int[] c : r.corners) b.masts.get(c[0]).sails.get(c[1]).att[c[2]] = true;
    }
    for (Mast k : b.masts) if (k.sails != null) sailPower(k, k.rig);
    b.rigDirty = false;
  }

  // ---------- the wind on the sails ----------
  public static List<double[]> sailForces(Body b, double dir, Wind wind, boolean furled) {
    ArrayList<double[]> out = new ArrayList<>();
    if (b.masts == null || furled) return out;
    double cosH = Math.cos(b.ang), spill = cosH > 0 ? cosH * cosH : 0;
    ArrayList<Object[]> list = new ArrayList<>(); double total = 0;
    for (Mast m : b.masts) {
      if (!m.alive) continue;
      Rigd r = RIGS.get(m.rig); double eff = dir == 0 ? r.down * 0.3 : (dir * wind.dir > 0 ? r.down : r.up);
      double Ae = (sailPowerArea(m) / 1000) * eff * sailFAt(m, wind.speed) * Math.max(0, Math.cos(m.phi));
      list.add(new Object[] { m, Ae }); total += Ae;
    }
    if (total <= 0.0001) return out;
    double hullA = 0; for (Body.Blk bl : b.blocks) if (bl.alive) hullA += bl.area;
    double net = Math.max(total * 0.25, total - HULL_SUB * hullA / 1000);
    double F = SAIL_K * Math.pow(net, SAIL_EXP) * wind.speed * (dir == 0 ? wind.dir : dir) * spill;
    for (Object[] o : list) {
      Mast m = (Mast) o[0]; double Ae = (Double) o[1]; double[] cm = mastCom(m, b.facing), p = b.worldOf(cm[0], cm[1]);
      out.add(new double[] { F * (Ae / total), 0, p[0], b.y + (p[1] - b.y) * HEEL_ARM });
    }
    return out;
  }

  // ---------- MAST PHYSICS ----------
  public static double ropeGauge(Body b, Body.RopeRt r) { double g = 1; for (int i : r.mm) if (i < b.masts.size() && b.masts.get(i) != null) g = Math.max(g, b.masts.get(i).rg != 0 ? b.masts.get(i).rg : 1); return "shroud".equals(r.t) ? g * 1.25 : g; }
  public static double mastLoad(Mast k, Wind wind, boolean furled) {
    if (wind == null) return 0;
    return LOAD_K * (sailLive(k) / 1000) * sailFAt(k, wind.speed) * wind.speed * wind.dir * (furled ? 0.1 : 1);
  }
  public static double[] ropeEndLocal(Body b, Body.End e) {
    if (e.h) return new double[] { e.x, e.y };
    Mast k = b.masts.get(e.mi); double c = Math.cos(k.phi), s = Math.sin(k.phi);
    return new double[] { k.x + e.ox * c - e.oy * s, k.y + e.ox * s + e.oy * c };
  }
  public static double[][] ropeLocalPts(Body b, Body.RopeRt r) { return new double[][] { r.ea != null ? ropeEndLocal(b, r.ea) : r.a, r.eb != null ? ropeEndLocal(b, r.eb) : r.b }; }
  public interface BreakFn { void run(Body b, Mast k); }
  public interface SnapFn { void run(Body b, Body.RopeRt r, double[] pt); }

  public static void rigStep(Body b, double dt, Wind wind, boolean furled, BreakFn breakFn, SnapFn snapFn) {
    if (b.rigDirty) rigRecompute(b);
    List<Mast> ms = b.masts;
    if (ms.isEmpty()) return;
    Body.Lag lg = b.lag; if (lg == null) { lg = b.lag = new Body.Lag(); lg.vx = b.vx; lg.vy = b.vy; lg.w = b.w; }
    if (dt > 1e-6) {
      double ra = (b.vx - lg.vx) / dt, rb = (b.vy - lg.vy) / dt, rc = (b.w - lg.w) / dt;
      lg.ax += (clamp(ra, -3000, 3000) - lg.ax) * 0.5; lg.ay += (clamp(rb, -3000, 3000) - lg.ay) * 0.5; lg.al += (clamp(rc, -60, 60) - lg.al) * 0.5;
      lg.vx = b.vx; lg.vy = b.vy; lg.w = b.w;
    }
    double wmax = 0;
    for (int i = 0; i < ms.size(); i++) {
      Mast k = ms.get(i); if (!k.alive || isFixed(k)) continue;
      double m = Math.max(0.005, mastMass(k)), Lc = k.h * 0.55, I = m * (Lc * Lc + k.h * k.h / 12), kr = 0, cr = 0;
      for (Body.RopeRt r : b.ropes) {
        if (!r.alive || r.ea == null || r.eb == null || "rat".equals(r.t)) continue;
        for (Body.End e : new Body.End[] { r.ea, r.eb }) if (!e.h && e.mi == i) { double g2 = Math.pow(ropeGauge(b, r), 2), rr = e.ox * e.ox + e.oy * e.oy; kr += (ROPE_EA * g2 / r.L0) * rr; cr += ROPE_C * g2 * rr; }
      }
      wmax = Math.max(wmax, Math.sqrt(kr / I) + cr / I);
    }
    int n = (int) Math.max(1, Math.min(160, Math.ceil(Math.max(dt * 240, dt * wmax * 0.7)))); double h = dt / n;
    final double cosA = Math.cos(b.ang), sinA = Math.sin(b.ang);
    for (Mast k : ms) { k.rigLoad = 0; k.wload = isFixed(k) ? 0 : mastLoad(k, wind, furled && b.player); }
    for (int j = 0; j < ms.size(); j++) {
      Mast sk = ms.get(j); if (!isRopeSail(sk) || !sk.alive) continue;
      double Lj = mastLoad(sk, wind, furled && b.player); LinkedHashMap<Integer, Integer> cnt = new LinkedHashMap<>(); int tot = 0;
      for (Body.RopeRt r : b.ropes) {
        if (!r.alive || r.ea == null || r.eb == null || "rat".equals(r.t)) continue;
        for (Body.End[] xy : new Body.End[][] { { r.ea, r.eb }, { r.eb, r.ea } }) { Body.End x = xy[0], y = xy[1];
          if (!x.h && x.mi == j && "sail".equals(x.t) && !y.h && "pole".equals(y.t) && y.mi < ms.size() && ms.get(y.mi) != null && ms.get(y.mi).alive && !isFixed(ms.get(y.mi))) { cnt.merge(y.mi, 1, Integer::sum); tot++; } }
      }
      for (Map.Entry<Integer, Integer> e : cnt.entrySet()) ms.get(e.getKey()).wload += Lj * e.getValue() / tot;
    }
    for (int step = 0; step < n; step++) {
      double[] Q = new double[ms.size()];
      for (Body.RopeRt r : b.ropes) {
        if (!r.alive || r.ea == null || r.eb == null || "rat".equals(r.t)) continue;
        int ia = r.ea.h ? -1 : r.ea.mi, ib = r.eb.h ? -1 : r.eb.mi;
        if ((ia >= 0 && !ms.get(ia).alive) || (ib >= 0 && !ms.get(ib).alive)) continue;
        if (ia >= 0 && ia == ib) continue;
        double[] la = ropeEndLocal(b, r.ea), lb = ropeEndLocal(b, r.eb), pa = P(b, cosA, sinA, la[0], la[1]), pb = P(b, cosA, sinA, lb[0], lb[1]);
        double dx = pb[0] - pa[0], dy = pb[1] - pa[1], L = Jx.hypot(dx, dy); if (L == 0) L = 1e-6; double ext = L - r.L0;
        if (ext <= 0) { r.T = 0; continue; }
        double[] va = velOf(b, ms, cosA, sinA, ia, pa), vb = velOf(b, ms, cosA, sinA, ib, pb); double ux = dx / L, uy = dy / L, ldot = (vb[0] - va[0]) * ux + (vb[1] - va[1]) * uy;
        double g2 = Math.pow(ropeGauge(b, r), 2), T = Math.max(0, (ROPE_EA * g2 / r.L0) * ext + ROPE_C * g2 * ldot);
        if (r.snap > 0 && r.dmg > 0.02) { r.T = T; continue; }       // already stretching toward the tear
        if (r.dmg > 0.02 && T > ROPE_T * g2 * (1 - Math.min(0.98, r.dmg))) { r.snap = r.snapT = 0.2 + 0.12 * Rng.random(); r.T = T; continue; }       // a rope worn by shot gives way at its weak point: it stretches there, then rips
        if (T > ROPE_T * g2) { r.alive = false; b.rigDirty = true; if (snapFn != null) snapFn.run(b, r, new double[] { (pa[0] + pb[0]) / 2, (pa[1] + pb[1]) / 2 }); continue; }
        r.T = T; double fr = T / (ROPE_T * g2);
        for (int e = 0; e < 2; e++) { int i = e == 0 ? ia : ib; double[] p = e == 0 ? pa : pb; double sgn = e == 0 ? 1 : -1;
          if (i >= 0) { Mast k = ms.get(i); double[] H = P(b, cosA, sinA, k.x, k.y); double rx = p[0] - H[0], ry = p[1] - H[1]; Q[i] += sgn * T * (ux * -ry + uy * rx); if (fr > k.rigLoad) k.rigLoad = fr; } }
      }
      for (int i = 0; i < ms.size(); i++) {
        Mast k = ms.get(i); if (!k.alive || isFixed(k)) continue;
        double m = Math.max(0.005, mastMass(k)), Lc = k.h * 0.55, I = m * (Lc * Lc + k.h * k.h / 12), th = b.ang + k.phi, st = Math.sin(th), ct = Math.cos(th);
        double[] H = P(b, cosA, sinA, k.x, k.y); double rx = H[0] - b.x, ry = H[1] - b.y;
        double ahx = lg.ax - lg.al * ry - b.w * b.w * rx, ahy = lg.ay + lg.al * rx - b.w * b.w * ry;
        double q = Q[i] + m * Data.PXG * Lc * st + (ct > 0 ? k.wload * Lc * ct : 0) - m * (ahx * Lc * ct + ahy * Lc * st) - I * lg.al;
        double pwk = (k.pw != 0 ? k.pw : 7) / 7, tauS = RUST_S * (k.rust != 0 ? k.rust : 1) * pwk * pwk * m * Data.PXG * Lc, tauK = 0.7 * tauS;
        double om = k.om;
        if (Math.abs(om) < 1e-4 && Math.abs(q) <= tauS) om = 0;
        else {
          double dr = Math.abs(om) > 1e-4 ? Math.signum(om) : Math.signum(q);
          double nom = om + ((q - dr * tauK) / I) * h - 1.2 * om * h;
          om = (Math.abs(om) > 1e-4 && om * nom < 0 && Math.abs(q) <= tauS) ? 0 : nom;
        }
        om = clamp(om, -8, 8); k.om = om; k.phi = k.phi + om * h;
      }
    }
    for (Mast k : ms) if (k.alive && Math.abs(k.phi) > PHI_BREAK) breakFn.run(b, k);
  }
  static double[] P(Body b, double cosA, double sinA, double x, double y) { double dx = x - b.cx, dy = y - b.cy; return new double[] { b.x + dx * cosA - dy * sinA, b.y + dx * sinA + dy * cosA }; }
  static double[] velOf(Body b, List<Mast> ms, double cosA, double sinA, int i, double[] p) {
    if (i < 0) return new double[] { b.vx - b.w * (p[1] - b.y), b.vy + b.w * (p[0] - b.x) };
    Mast k = ms.get(i); double[] H = P(b, cosA, sinA, k.x, k.y); double[] hv = { b.vx - b.w * (H[1] - b.y), b.vy + b.w * (H[0] - b.x) }; double om = b.w + k.om;
    return new double[] { hv[0] - om * (p[1] - H[1]), hv[1] + om * (p[0] - H[0]) };
  }
}
