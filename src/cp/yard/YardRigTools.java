package cp.yard;

import static cp.Data.*;
import static cp.Geo.*;
import static cp.yard.Js.*;

import cp.*;
import cp.draw.Gfx;
import java.util.*;

/** The mouse side of rigging: placing and dragging masts, the sail shape editor, the rope tool with its tension arrow, and their overlays. */
public abstract class YardRigTools extends YardRig {
  /** the data of a rigging drag (carried in Drag.extra) */
  public static final class RD { public int mi, si, k, part; public double gx, gy; public double[][] uw; public boolean fresh; }
  static double r2(double v) { return Math.round(v * 100) / 100.0; }

  // ---- the sail shape editor
  public final class SE { public Map<String, Object> k, cs; public int si; public Mast t; public Sails.Frame fr; }
  public SE sailEditTarget() {
    Map<String, Object> k = mast(selMast); if (k == null || !catOk(k, tool)) return null; Mast t = tm(k); int ns = Sails.nSails(t); if (ns == 0) return null;
    int si = Math.min(selSail, ns - 1); if (!Sails.hasCust(t, si)) return null;
    SE e = new SE(); e.k = k; e.si = si; e.cs = O(L(k.get("cs")).get(si)); e.t = t; e.fr = Sails.sailFrame(t, si, 1); return e;
  }
  static double[] cend(Map<String, Object> cs, Sails.Frame fr, Object e) {
    List<Object> v = L(cs.get("v"));
    if (e instanceof Double) { int i = (int) (double) (Double) e; return i >= 0 && i < v.size() ? Sails.custW(fr, 1, Js.pt(v.get(i))) : null; }
    if (e instanceof List) return Sails.custW(fr, 1, Js.pt(e)); return null;
  }
  static List<Object> topYard(Map<String, Object> cs) {
    double[][] v = Js.pts(cs.get("v")); double wmin = 1e9; for (double[] p : v) wmin = Math.min(wmin, p[1]);
    double u0 = 1e9, u1 = -1e9; for (double[] p : v) if (p[1] <= wmin + 0.04) { u0 = Math.min(u0, p[0]); u1 = Math.max(u1, p[0]); }
    if (u1 - u0 < 0.3) { double c = (u0 + u1) / 2; u0 = c - 0.15; u1 = c + 0.15; }
    ArrayList<Object> r = new ArrayList<>(); r.add(Js.pt(u0, wmin)); r.add(Js.pt(u1, wmin)); return r;
  }
  static List<Object> uw(Sails.Frame fr, double[] q) { return Js.pt(r2(clamp((q[0] - fr.cx) / (fr.W / 2), -8, 8)), r2(clamp((q[1] - fr.ytop) / fr.H, -4, 5))); }
  static List<Object> nums(double... v) { ArrayList<Object> l = new ArrayList<>(); for (double x : v) l.add(x); return l; }
  List<Object> kList(Map<String, Object> c2) { List<Object> kk = L(c2.get("k")); if (kk == null) { kk = new ArrayList<>(); for (int i = 0; i < L(c2.get("v")).size(); i++) kk.add(0.0); c2.put("k", kk); } return kk; }
  /** chord of edge j: middle, outward normal, length */
  double[] custNormal(SE T, int j) {
    Mast.Cust cs = T.t.cs[T.si]; int nv = cs.v.length; double[][] wv = new double[nv][]; for (int i = 0; i < nv; i++) wv[i] = Sails.custW(T.fr, 1, cs.v[i]);
    double[] a = wv[j], b = wv[(j + 1) % nv]; double ar = 0; for (int q = 0; q < nv; q++) { double[] p1 = wv[q], p2 = wv[(q + 1) % nv]; ar += p1[0] * p2[1] - p2[0] * p1[1]; }
    double dx = b[0] - a[0], dy = b[1] - a[1], Ln = Math.hypot(dx, dy); if (Ln == 0) Ln = 1; double sg = ar > 0 ? 1 : -1;
    return new double[] { (a[0] + b[0]) / 2, (a[1] + b[1]) / 2, sg * dy / Ln, -sg * dx / Ln, Ln };
  }
  void shiftIdx(Map<String, Object> c2, int at, int by, boolean spOnly) {
    List<Object> sp = L(c2.get("sp")); if (sp != null) for (Object o : sp) { List<Object> q = L(o); for (int i = 0; i < 2; i++) { Object x = q.get(i); if (x instanceof Double && (Double) x > at) q.set(i, (Double) x + by); } }
    if (spOnly) return;
    List<Object> rgl = L(c2.get("rg")); if (rgl != null) for (int i = 0; i < rgl.size(); i++) { double x = n(rgl.get(i), 0); if (x > at) rgl.set(i, x + by); }
  }

  /** MOVE (drag corners, drag an edge to curve it) / ADD / DELETE / SPARS / RING */
  public boolean sailEditPress(double[] lp) {
    SE T = sailEditTarget(); if (T == null) return false;
    Map<String, Object> cs = T.cs; Sails.Frame fr = T.fr; int si = T.si; List<Object> v = L(cs.get("v")); int nv = v.size(); double R = 11 / zoom; String snap = snap();
    double[][] wv = new double[nv][]; for (int i = 0; i < nv; i++) wv[i] = Sails.custW(fr, 1, Js.pt(v.get(i)));
    int bi = -1; double bd = R; for (int j = 0; j < nv; j++) { double dd = Math.hypot(wv[j][0] - lp[0], wv[j][1] - lp[1]); if (dd < bd) { bd = dd; bi = j; } }
    int ej = -1; double ed = 9 / zoom; double[] eq = null;
    for (int j = 0; j < nv; j++) { double[][] pts = Sails.custEdge(T.t.cs[si], fr, 1, j, 10); for (int q = 0; q < pts.length - 1; q++) { double[] r = distSeg(lp[0], lp[1], pts[q], pts[q + 1]); if (r[0] < ed) { ed = r[0]; ej = j; eq = r; } } }
    if (sedit == 5) {
      if (bi < 0) return false;
      pushUndo(snap); Map<String, Object> c2 = O(Js.clone(cs)); TreeSet<Integer> rg = new TreeSet<>(); List<Object> old = L(c2.get("rg")); if (old != null) for (Object o : old) rg.add((int) n(o, 0));
      boolean had = rg.contains(bi); if (had) rg.remove(bi); else rg.add(bi);
      if (rg.isEmpty()) c2.remove("rg"); else { ArrayList<Object> l = new ArrayList<>(); for (int x : rg) l.add((double) x); c2.put("rg", l); }
      custSet(selMast, si, c2); flash(had ? "Ring taken off that corner" : "Iron ring fitted to that corner: ropes can tie to it"); refresh(true); return true;
    }
    if (sedit == 4) {
      if (Math.abs(lp[0] - fr.cx) > fr.W * 1.3 + 30 || lp[1] < fr.ytop - 50 || lp[1] > fr.ytop + fr.H + 50) return false;
      Map<String, Object> c2 = O(Js.clone(cs)); List<Object> sp = L(c2.get("sp")); if (sp == null) { sp = new ArrayList<>(); sp.add(topYard(cs)); c2.put("sp", sp); }
      double[][][] ends = new double[sp.size()][2][]; for (int k = 0; k < sp.size(); k++) for (int e = 0; e < 2; e++) ends[k][e] = cend(c2, fr, L(sp.get(k)).get(e));
      int hs = -1, he = -1; double hb = R; for (int k = 0; k < ends.length; k++) for (int e = 0; e < 2; e++) if (ends[k][e] != null) { double dd = Math.hypot(ends[k][e][0] - lp[0], ends[k][e][1] - lp[1]); if (dd < hb) { hb = dd; hs = k; he = e; } }
      int bs = -1; double bdd = 8 / zoom; for (int k = 0; k < ends.length; k++) if (ends[k][0] != null && ends[k][1] != null) { double[] r = distSeg(lp[0], lp[1], ends[k][0], ends[k][1]); if (r[0] < bdd) { bdd = r[0]; bs = k; } }
      if (in.ctrl) { int k = hs >= 0 ? hs : bs; if (k < 0) return false; pushUndo(snap); sp.remove(k); spsel = -1; if (sp.isEmpty()) c2.remove("sp"); custSet(selMast, si, c2); refresh(true); return true; }
      if (hs >= 0) { spsel = hs; startRd("spd", snap, selMast, si, hs, he); custSet(selMast, si, c2); infoKey = ""; return true; }
      if (bs >= 0) {
        spsel = bs; ArrayList<Object> nu = new ArrayList<>(); double[][] uws = new double[2][]; for (int i = 0; i < 2; i++) { List<Object> u = uw(fr, ends[bs][i]); nu.add(u); uws[i] = Js.pt(u); }
        sp.set(bs, nu); custSet(selMast, si, c2); RD rd = startRd("spd", snap, selMast, si, bs, -1); rd.gx = lp[0]; rd.gy = lp[1]; rd.uw = uws; infoKey = ""; return true;
      }
      if (sp.size() >= 8) { flash("Spar limit reached (8 per sail)"); return true; }
      Object start = bi >= 0 ? (Object) (double) bi : uw(fr, lp); Object second = start instanceof List ? Js.pt(Js.pt(start)[0], Js.pt(start)[1]) : start;
      ArrayList<Object> ns = new ArrayList<>(); ns.add(start); ns.add(second); sp.add(ns); spsel = sp.size() - 1;
      RD rd = startRd("spd", snap, selMast, si, sp.size() - 1, 1); rd.fresh = true; custSet(selMast, si, c2); infoKey = ""; return true;
    }
    if (sedit == 3) {
      if (bi < 0) return false;
      if (nv <= CUST_MIN) { flash("A sail needs at least " + CUST_MIN + " corners"); return true; }
      pushUndo(snap); Map<String, Object> c2 = O(Js.clone(cs)); List<Object> kk = kList(c2), v2 = L(c2.get("v")); int pv = (bi + nv - 1) % nv;
      kk.set(pv, 0.0); kk.remove(bi); v2.remove(bi);
      List<Object> rgl = L(c2.get("rg")); if (rgl != null) { ArrayList<Object> nr = new ArrayList<>(); for (Object o : rgl) { int x = (int) n(o, 0); if (x == bi) continue; nr.add((double) (x > bi ? x - 1 : x)); } if (nr.isEmpty()) c2.remove("rg"); else c2.put("rg", nr); }
      List<Object> sp = L(c2.get("sp")); if (sp != null) for (Object o : sp) { List<Object> q = L(o); for (int i = 0; i < 2; i++) { Object x = q.get(i); if (x instanceof Double) { int xi = (int) (double) (Double) x; if (xi == bi) q.set(i, Js.pt(Js.pt(v.get(bi))[0], Js.pt(v.get(bi))[1])); else if (xi > bi) q.set(i, (double) (xi - 1)); } } }
      Map<String, Object> k2 = O(Js.clone(T.k)); L(k2.get("cs")).set(si, c2);
      if (custFolded(k2, si)) { undo.remove(undo.size() - 1); flash("Cannot delete that corner: the sail would fold over itself"); return true; }
      custSet(selMast, si, c2); sedge = 0; refresh(true); return true;
    }
    if (sedit == 2) {
      if (bi >= 0 || ej < 0) return bi >= 0;
      if (nv >= CUST_MAX) { flash("Sail corner limit reached (" + CUST_MAX + ")"); return true; }
      Map<String, Object> c2 = O(Js.clone(cs)); List<Object> kk = kList(c2), v2 = L(c2.get("v")); double k0 = n(kk.get(ej), 0);
      v2.add(ej + 1, Js.pt(r2(clamp((eq[1] - fr.cx) / (fr.W / 2), -4, 4)), r2(clamp((eq[2] - fr.ytop) / fr.H, -2, 3))));
      kk.set(ej, r2(k0 / 2)); kk.add(ej + 1, r2(k0 / 2)); shiftIdx(c2, ej, 1, false);
      RD rd = startRd("svx", snap, selMast, si, ej + 1, 0); rd.gx = 0; rd.gy = 0;
      custSet(selMast, si, c2); sedge = ej; refresh(true); return true;
    }
    if (bi >= 0) { RD rd = startRd("svx", snap, selMast, si, bi, 0); rd.gx = wv[bi][0] - lp[0]; rd.gy = wv[bi][1] - lp[1]; return true; }
    if (ej >= 0) { sedge = ej; startRd("sed", snap, selMast, si, ej, 0); infoKey = ""; return true; }
    return false;
  }
  RD startRd(String type, String snap, int mi, int si, int k, int part) {
    Drag dr = new Drag(); dr.type = type; dr.idx = mi; dr.snap = snap; dr.orig = snap; RD rd = new RD(); rd.mi = mi; rd.si = si; rd.k = k; rd.part = part; dr.extra = rd; drag = dr; return rd;
  }
  /** what hangs on what, for one mast of the design being edited (null if it cannot be worked out) */
  Attach.Result attachOf(Mast k, Sails.Shape[] shOut) { try { Mast c = k.copy(); c.pulls = null; c.slackS = null; Sails.Shape sh = Sails.mastShape(c, 1, 0, null, false); if (shOut != null) shOut[0] = sh; return Attach.analyze(c, sh); } catch (RuntimeException e) { return null; } }
  /** the aid: a corner dragged near a spar of the mast (or the mast itself) sticks to it. It is only an aid: hold shift, or pull it away again, and the corner is free (and loose, and will fall in a fight) */
  double[] attachSnap(Mast k, double[] w, int si, int corner, double tol) {
    Sails.Shape[] sh = new Sails.Shape[1]; if (attachOf(k, sh) == null) return null; double best = tol; double[] out = null;
    double[] own = null, own2 = null; if (corner >= 0 && k.cs != null && si < k.cs.length && k.cs[si] != null && k.cs[si].sp != null) for (Object[] ab : k.cs[si].sp) for (int e = 0; e < 2; e++) if (ab[e] instanceof Integer && (Integer) ab[e] == corner) { double[] p = Sails.custEnd(k.cs[si], Sails.sailFrame(k, si, 1), 1, ab[0]), q = Sails.custEnd(k.cs[si], Sails.sailFrame(k, si, 1), 1, ab[1]); if (p != null && q != null) { own = p; own2 = q; } }
    for (double[] y : sh[0].yards) { if (own != null && (Math.abs(y[0] - own[0]) < 0.6 && Math.abs(y[1] - own[1]) < 0.6 || Math.abs(y[2] - own[0]) < 0.6 && Math.abs(y[3] - own[1]) < 0.6)) continue;
      double[] r = distSeg(w[0], w[1], new double[] { y[0], y[1] }, new double[] { y[2], y[3] }); if (r[0] < best) { best = r[0]; out = new double[] { r[1], r[2] }; } }
    return out;
  }
  void sailEditDrag(Drag dr, double[] lp) {
    RD rd = (RD) dr.extra; Map<String, Object> k = mast(rd.mi); if (k == null) return; Mast t = tm(k); if (!Sails.hasCust(t, rd.si)) return;
    Map<String, Object> cs = O(L(k.get("cs")).get(rd.si)); Sails.Frame fr = Sails.sailFrame(t, rd.si, 1); Map<String, Object> c2 = O(Js.clone(cs));
    if (dr.type.equals("svx")) { double[] w = { lp[0] + rd.gx, lp[1] + rd.gy }; if (!in.shift) { double[] sn = attachSnap(t, w, rd.si, rd.k, 9 / zoom); if (sn != null) w = sn; } L(c2.get("v")).set(rd.k, Js.pt(r2(clamp((w[0] - fr.cx) / (fr.W / 2), -4, 4)), r2(clamp((w[1] - fr.ytop) / fr.H, -2, 3)))); }
    else { SE T = new SE(); T.k = k; T.cs = cs; T.si = rd.si; T.t = t; T.fr = fr; double[] o = custNormal(T, rd.k); double off = (lp[0] - o[0]) * o[2] + (lp[1] - o[1]) * o[3]; kList(c2).set(rd.k, r2(clamp(off / o[4], -0.5, 0.5))); }
    Map<String, Object> k2 = O(Js.clone(k)); L(k2.get("cs")).set(rd.si, c2);
    if (custFolded(k2, rd.si)) { flash("A sail cannot fold over itself"); return; }
    custSet(rd.mi, rd.si, c2);
  }
  void sparDrag(Drag dr, double[] lp) {
    RD rd = (RD) dr.extra; Map<String, Object> k = mast(rd.mi); if (k == null) return; Mast t = tm(k); if (!Sails.hasCust(t, rd.si)) return;
    Map<String, Object> cs = O(L(k.get("cs")).get(rd.si)); Sails.Frame fr = Sails.sailFrame(t, rd.si, 1); Map<String, Object> c2 = O(Js.clone(cs)); List<Object> sp = L(c2.get("sp")); if (sp == null || rd.k >= sp.size()) return;
    List<Object> q = L(sp.get(rd.k));
    if (rd.part < 0) {
      double du = (lp[0] - rd.gx) / (fr.W / 2), dw = (lp[1] - rd.gy) / fr.H; ArrayList<Object> nu = new ArrayList<>();
      for (double[] e : rd.uw) nu.add(Js.pt(r2(clamp(e[0] + du, -8, 8)), r2(clamp(e[1] + dw, -4, 5)))); sp.set(rd.k, nu);
    } else {
      int near = -1; double nd = 9 / zoom; List<Object> v = L(cs.get("v")); for (int j = 0; j < v.size(); j++) { double[] w = Sails.custW(fr, 1, Js.pt(v.get(j))); double dd = Math.hypot(w[0] - lp[0], w[1] - lp[1]); if (dd < nd) { nd = dd; near = j; } }
      Object other = q.get(1 - rd.part); boolean otherIsNear = other instanceof Double && (int) (double) (Double) other == near;
      q.set(rd.part, near >= 0 && !otherIsNear ? (Object) (double) near : uw(fr, lp));
    }
    custSet(rd.mi, rd.si, c2);
  }
  void sparCleanup(Drag dr) {
    RD rd = (RD) dr.extra; Map<String, Object> k = mast(rd.mi); if (k == null) return; Mast t = tm(k); if (!Sails.hasCust(t, rd.si)) return;
    Map<String, Object> cs = O(L(k.get("cs")).get(rd.si)); List<Object> sp = L(cs.get("sp")); if (sp == null) return; Sails.Frame fr = Sails.sailFrame(t, rd.si, 1); ArrayList<Object> keep = new ArrayList<>();
    for (Object o : sp) { double[] p = cend(cs, fr, L(o).get(0)), r = cend(cs, fr, L(o).get(1)); if (p != null && r != null && Math.hypot(r[0] - p[0], r[1] - p[1]) >= 6) keep.add(o); }
    if (keep.size() != sp.size()) { Map<String, Object> c2 = O(Js.clone(cs)); if (keep.isEmpty()) c2.remove("sp"); else c2.put("sp", keep); custSet(rd.mi, rd.si, c2); spsel = -1; }
  }

  // ---- mast tools
  @Override public boolean rigDragType(String t) { return t.equals("mastH") || t.equals("mastX") || t.equals("svx") || t.equals("sed") || t.equals("spd") || t.equals("rten") || t.equals("rpt"); }
  @Override public void rigReleased(Drag dr) { if (dr.type.equals("spd")) sparCleanup(dr); }

  @Override public boolean rigPress(double[] lp, double mx) {
    masts(); String nr = newOf(tool);
    if (sedit != 0 && sailEditPress(lp)) return true;
    if (selMast >= 0 && catOk(mast(selMast), tool)) {
      Map<String, Object> k = mast(selMast); double[] tp = tip(k);
      if (Math.hypot(lp[0] - tp[0], lp[1] - tp[1]) < 14 / zoom) { Drag dr = new Drag(); dr.type = "mastH"; dr.idx = selMast; dr.snap = snap(); dr.orig = dr.snap; dr.ends = mastEnds(selMast); drag = dr; return true; }
    }
    int hit = -1; double bd = 1e9;
    for (int i = 0; i < masts().size(); i++) {
      Map<String, Object> k = mast(i); if (!catOk(k, tool)) continue;
      if (isFixed(k)) { if (nr.equals("sprittop") && isSpar(k)) continue; double[] r = distSeg(lp[0], lp[1], new double[] { n(k, "x", 0), n(k, "y", 0) }, tip(k)); if (r[0] < 12 / zoom + 4 && r[0] < bd) { bd = r[0]; hit = i; } continue; }
      double kx = n(k, "x", 0), ky = n(k, "y", 0), kh = n(k, "h", 100);
      if (Math.abs(lp[0] - kx) < 12 / zoom + 4 && lp[1] < ky + 10 && lp[1] > ky - kh - 8 && Math.abs(lp[0] - kx) < bd) { bd = Math.abs(lp[0] - kx); hit = i; }
    }
    if (hit >= 0) { selMast = hit; Drag dr = new Drag(); dr.type = "mastX"; dr.idx = hit; dr.snap = snap(); dr.orig = dr.snap; dr.moved = false; dr.sx = mx; dr.ends = mastEnds(hit); drag = dr; infoKey = ""; return true; }
    boolean fx1 = fixedR(nr), ropeS = ropeSailR(nr); Near spb = null;
    if (nr.equals("sprittop")) { spb = sparNear(lp[0], lp[1], -1); if (spb == null || spb.r[0] > 40) { selMast = -1; infoKey = ""; flash("Click on a bowsprit to step the sprit topmast on it (place a bowsprit first)"); return true; } }
    double ty; double[] tt = null;
    if (nr.equals("sprittop")) ty = Math.round(spb.r[2]); else if (ropeS) ty = clamp(snap5(lp[1]), -limY, limY); else { tt = topAt(lp[0]); ty = tt == null ? 0 : tt[0]; }
    if ((!nr.equals("sprittop") && !ropeS && tt == null) || (!ropeS && !nr.equals("sprittop") && Math.abs(lp[1] - ty) > 80)) { selMast = -1; infoKey = ""; flash("Click on the deck to place a mast"); return true; }
    String why = canAddRig(nr); if (why != null) { flash(why); return true; }
    pushUndo(snap()); LinkedHashMap<String, Object> m = new LinkedHashMap<>();
    m.put("x", nr.equals("sprittop") ? (double) Math.round(spb.r[1]) : snap5(lp[0])); m.put("y", ty);
    m.put("h", Math.min(nr.equals("staysail") ? 90 : nr.equals("jibsail") ? 110 : nr.equals("sprittop") ? 60 : fx1 ? 80 : 100, Math.max(MAST_MIN, Math.floor((ty + limY) / 5) * 5)));
    m.put("rig", nr); m.put("tiers", nr.equals("square") ? 2.0 : 1.0); m.put("pw", ropeS ? 4.0 : 7.0); m.put("sw", 1.0);
    masts().add(m); selMast = masts().size() - 1; infoKey = ""; refresh(true); return true;
  }
  @Override public boolean rigDrag(Drag dr, double[] lp, double mx) {
    switch (dr.type) {
      case "svx": case "sed": sailEditDrag(dr, lp); infoKey = ""; return true;
      case "spd": sparDrag(dr, lp); infoKey = ""; return true;
      case "rten": dragRopeTn(dr, lp); return true;
      case "rpt": {      // one end of the selected rope follows the mouse (it re-attaches to the hull, a spar or a sail; it never lets go into the air)
        Map<String, Object> r = item("ropes", dr.idx); if (r == null) { drag = null; return true; }
        Snap sn = ropeSnap(lp, rEnd(r, 1 - dr.e)); if (sn.t.equals("free")) { flash("A rope end must stay on the hull, a spar, a sail or paint"); return true; }
        List<Object> pt = new ArrayList<>(); pt.add((double) Math.round(sn.x)); pt.add((double) Math.round(sn.y)); r.put(dr.e == 0 ? "a" : "b", pt); infoKey = ""; refresh(true); return true; }
      case "mastH": {
        Map<String, Object> k = mast(dr.idx); if (k == null) { drag = null; return true; }
        double[] dv = Sails.mastDir(tm(k), 1); double along = isFixed(k) ? ((lp[0] - n(k, "x", 0)) * dv[0] + (lp[1] - n(k, "y", 0)) * dv[1]) / (dv[0] * dv[0] + dv[1] * dv[1]) : n(k, "y", 0) - lp[1];
        setMastH(dr.idx, in.shift ? along : snap5(along), dr.ends); infoKey = ""; return true; }
      case "mastX": {
        if (!dr.moved && Math.abs(mx - dr.sx) > 5) dr.moved = true;
        if (dr.moved) {
          Map<String, Object> k = mast(dr.idx); if (k == null) { drag = null; return true; }
          double x = clamp(snap5(lp[0]), -limX, limX); double[] t = isRopeSail(k) ? new double[] { clamp(snap5(lp[1]), -limY, limY) } : topAt(x);
          if (rg(k).equals("sprittop")) { Near sb = sparNear(lp[0], lp[1], dr.idx); if (sb != null) moveMast(dr.idx, Math.round(sb.r[1]), Math.round(sb.r[2]), dr.ends); }
          else if (t != null) { moveMast(dr.idx, x, t[0], dr.ends); if (n(k, "h", 0) > mastMaxH(k)) setMastH(dr.idx, mastMaxH(k), dr.ends); }
        }
        return true; }
      default: return false;
    }
  }

  // ---- the rope tool
  public final class Ctl { public Rig.IRope o; public double[] dir, S, O, nrm, mid; public double L, maxPull, maxPush; }
  public Ctl ropeCtl(int i) {
    Map<String, Object> r = item("ropes", i); if (r == null) return null; Rig.RopeInfo info = ri(); if (i >= info.ropes.size()) return null; Rig.IRope o = info.ropes.get(i);
    if (!o.tie) return null;
    double[] a = rEnd(r, 0), b = rEnd(r, 1); double Ln = Math.hypot(b[0] - a[0], b[1] - a[1]); if (Ln < 3) return null;
    boolean sailA = o.tieA; Ctl c = new Ctl(); c.o = o; c.S = sailA ? a : b; c.O = sailA ? b : a; c.L = Ln; c.dir = new double[] { (c.O[0] - c.S[0]) / Ln, (c.O[1] - c.S[1]) / Ln }; c.nrm = new double[] { -c.dir[1], c.dir[0] };
    c.mid = new double[] { (a[0] + b[0]) / 2, (a[1] + b[1]) / 2 }; c.maxPull = Math.min(TN_MAX, Math.floor(Ln * 0.9)); c.maxPush = TN_MAX; return c;
  }
  public double[][] ropeTrack(Ctl c) { double off = TN_OFF / zoom, half = Math.max(c.L / 2, 28 / zoom);
    return new double[][] { { c.mid[0] - c.dir[0] * half + c.nrm[0] * off, c.mid[1] - c.dir[1] * half + c.nrm[1] * off }, { c.mid[0] + c.dir[0] * half + c.nrm[0] * off, c.mid[1] + c.dir[1] * half + c.nrm[1] * off } }; }
  public double[] ropeHandle(Ctl c, double tn) { double off = TN_OFF / zoom; return new double[] { c.mid[0] + c.nrm[0] * off + c.dir[0] * tn, c.mid[1] + c.nrm[1] * off + c.dir[1] * tn }; }
  static double[] effOf(Rig.RopeInfo ri, double[] p) {
    for (Rig.IRope o : ri.ropes) {
      if (Math.hypot(o.a[0] - p[0], o.a[1] - p[1]) < 1.5 && (o.da[0] != 0 || o.da[1] != 0)) return new double[] { p[0] + o.da[0], p[1] + o.da[1] };
      if (Math.hypot(o.b[0] - p[0], o.b[1] - p[1]) < 1.5 && (o.db[0] != 0 || o.db[1] != 0)) return new double[] { p[0] + o.db[0], p[1] + o.db[1] };
    }
    return null;
  }
  public String setRopeTn(int i, double tn) {
    Map<String, Object> r = item("ropes", i); Ctl ctl = ropeCtl(i); if (r == null) return "Select a rope first (click on it)"; if (ctl == null) return "This rope does not end on a sail ring";
    tn = Math.round(clamp(tn, -ctl.maxPush, ctl.maxPull)); if (tn != 0) r.put("tn", tn); else r.remove("tn"); return "";
  }
  void dragRopeTn(Drag dr, double[] lp) { Ctl ctl = ropeCtl(dr.idx); if (ctl == null) return; String m = setRopeTn(dr.idx, (lp[0] - ctl.mid[0]) * ctl.dir[0] + (lp[1] - ctl.mid[1]) * ctl.dir[1]); if (!m.isEmpty()) flash(m); }

  public static final class Snap { public double x, y, dist; public String t; Snap(double x, double y, double dist, String t) { this.x = x; this.y = y; this.dist = dist; this.t = t; } }
  /** where a rope end lands: hull corners / edges, mast poles, sail corners; else free air */
  public Snap ropeSnap(double[] lp, double[] avoid) {
    double R = 14 / zoom, RS = 22 / zoom; Snap[] best = { null }; Rig.RopeInfo ri0 = ri();
    class Tk { void take(double x, double y, double dist, String t, double rr) {
      if (avoid != null && Math.hypot(x - avoid[0], y - avoid[1]) < 2.5) return;
      if (dist < (rr > 0 ? rr : R) && (best[0] == null || dist < best[0].dist)) best[0] = new Snap(Math.round(x), Math.round(y), dist, t); } }
    Tk tk = new Tk();
    for (Block bl : td.blocks) for (int k = 0; k < bl.pts.length; k++) {
      double[] p = bl.pts[k]; tk.take(p[0], p[1], Math.hypot(p[0] - lp[0], p[1] - lp[1]) * 0.8, "hull", 0);
      double[] r = distSeg(lp[0], lp[1], p, bl.pts[(k + 1) % bl.pts.length]); tk.take(r[1], r[2], r[0], "hull", 0);
    }
    for (Mast k : td.masts) {
      for (double[] p : Rig.attachPoints(k)) { tk.take(p[0], p[1], Math.hypot(p[0] - lp[0], p[1] - lp[1]) * 0.45, "sail", RS * 0.45); double[] e = effOf(ri0, p); if (e != null) tk.take(p[0], p[1], Math.hypot(e[0] - lp[0], e[1] - lp[1]) * 0.45, "sail", RS * 0.45); }
      if (!Sails.isRopeSail(k)) {
        Mast c = k.copy(); c.pulls = null; c.slackS = null; Sails.Shape shp = Sails.mastShape(c, 1, 0, null, false);
        for (double[] y : shp.yards) { double[] r = distSeg(lp[0], lp[1], new double[] { y[0], y[1] }, new double[] { y[2], y[3] }); tk.take(r[1], r[2], r[0] * 0.7, "sail", RS * 0.5); }
        for (Rig.XtPt x : Rig.xtPts(k)) { for (double px : new double[] { x.x0, x.x1 }) tk.take(px, x.y, Math.hypot(px - lp[0], x.y - lp[1]) * 0.5, "pole", RS * 0.5); double[] r = distSeg(lp[0], lp[1], new double[] { x.x0, x.y }, new double[] { x.x1, x.y }); tk.take(r[1], r[2], r[0] * 0.8, "pole", RS * 0.4); }
      }
      if (Sails.isFixed(k)) { double[] r = distSeg(lp[0], lp[1], new double[] { k.x, k.y }, Sails.mastTip(k, 1)); if (r[0] < R * 0.8 && Math.hypot(r[1] - k.x, r[2] - k.y) > 12) tk.take(r[1], r[2], r[0], "pole", 0); }
      else if (Math.abs(lp[0] - k.x) < R * 0.8 && lp[1] < k.y - 8 && lp[1] > k.y - k.h - 8) tk.take(k.x, clamp(lp[1], k.y - k.h, k.y - 12), Math.abs(lp[0] - k.x), "pole", 0);
    }
    if (best[0] == null) for (Design.Paint pb : td.paint) if (ptNearPoly(pb.pts, lp[0], lp[1], 2)) return new Snap(Math.round(lp[0]), Math.round(lp[1]), 0, "paint");
    return best[0] != null ? best[0] : new Snap(Math.round(lp[0]), Math.round(lp[1]), 0, "free");
  }
  double[] ropeMid(Rig.RopeInfo info, int i) { Map<String, Object> r = item("ropes", i); Rig.IRope o = info.ropes.get(i); double[] a = rEnd(r, 0), b = rEnd(r, 1); return new double[] { (a[0] + o.da[0] / 2 + b[0] + o.db[0] / 2) / 2, (a[1] + o.da[1] / 2 + b[1] + o.db[1] / 2) / 2 }; }

  @Override public boolean ropePress(double[] lp) {
    List<Object> ropes = list("ropes");
    if (ropeBelay) {      // BELAY mode: click a bitt to select it; click the hull or a spar to set a new one. A belay point can never be in the air.
      List<Object> bl = list("belays"); int bi = -1; double bd = 11 / zoom;
      for (int i = 0; i < bl.size(); i++) { Map<String, Object> b = O(bl.get(i)); double dd = Math.hypot(lp[0] - n(b, "x", 0), lp[1] - n(b, "y", 0)); if (dd < bd) { bd = dd; bi = i; } }
      if (bi >= 0) { belaySel = bi; return true; }
      Snap sn = ropeSnap(lp, null); if (sn.t.equals("free")) { flash("A belay point must be on the hull or on a spar, never in the air"); return true; }
      pushUndo(snap()); Map<String, Object> nb = new LinkedHashMap<>(); nb.put("x", (double) Math.round(sn.x)); nb.put("y", (double) Math.round(sn.y)); bl.add(nb); belaySel = bl.size() - 1; refresh(true); return true;
    }
    if (rope == null) {
      Ctl ctl = ropeSel >= 0 ? ropeCtl(ropeSel) : null;
      if (ctl != null) {
        double tn0 = n(item("ropes", ropeSel), "tn", 0); double[] H = ropeHandle(ctl, tn0); double[][] TR = ropeTrack(ctl); double[] tr = distSeg(lp[0], lp[1], TR[0], TR[1]);
        if (Math.hypot(lp[0] - H[0], lp[1] - H[1]) < 13 / zoom || tr[0] < 7 / zoom) { Drag dr = new Drag(); dr.type = "rten"; dr.idx = ropeSel; dr.snap = snap(); dr.orig = dr.snap; drag = dr; dragRopeTn(dr, lp); return true; }
      }
      Rig.RopeInfo info = ri();
      if (ropeSel >= 0 && ropeSel < ropes.size() && ropeSel < info.ropes.size()) { double[] m = ropeMid(info, ropeSel); if (Math.hypot(lp[0] - m[0], lp[1] - m[1]) < 12 / zoom) { pushUndo(snap()); ropes.remove(ropeSel); ropeSel = -1; infoKey = ""; refresh(true); return true; } }
      if (!ropeDraw && !in.shift && ropeSel >= 0 && ropeSel < ropes.size() && ropeSel < ri().ropes.size()) {      // a selected rope: grab one of its ends and drag it, the rest of the rope stays where it is
        Map<String, Object> sr = O(ropes.get(ropeSel)); Rig.IRope so = ri().ropes.get(ropeSel); double[] ra = rEnd(sr, 0), rb = rEnd(sr, 1);
        double[][] E2 = { { ra[0] + so.da[0], ra[1] + so.da[1] }, { rb[0] + so.db[0], rb[1] + so.db[1] } }; int ge = -1; double gd = 11 / zoom;
        for (int e = 0; e < 2; e++) { double dd = Math.hypot(lp[0] - E2[e][0], lp[1] - E2[e][1]); if (dd < gd) { gd = dd; ge = e; } }
        if (ge >= 0) { Drag dr = new Drag(); dr.type = "rpt"; dr.idx = ropeSel; dr.e = ge; dr.snap = snap(); dr.orig = dr.snap; drag = dr; return true; }
      }
      if (!ropeDraw && !in.shift) {      // SELECT mode: a click anywhere near a rope (or inside a ladder) picks the nearest one; clicking the same place again takes the next one under it; empty space lets go
        double tol = 12 / zoom; List<int[]> cand = new ArrayList<>(); List<Double> cd = new ArrayList<>();
        for (int i = 0; i < ropes.size() && i < info.ropes.size(); i++) {
          Map<String, Object> r = O(ropes.get(i)); Rig.IRope o = info.ropes.get(i); double[] ra = rEnd(r, 0), rb = rEnd(r, 1);
          double[] A = { ra[0] + o.da[0], ra[1] + o.da[1] }, B = { rb[0] + o.db[0], rb[1] + o.db[1] }; double dd = distSeg(lp[0], lp[1], A, B)[0];
          if ("rat".equals(s(r, "t", "line"))) dd = Math.max(0, dd - 0.5 * Math.max(8, n(r, "w", 12)) * 0.6);
          if (dd < tol) { int k = 0; while (k < cd.size() && cd.get(k) <= dd) k++; cand.add(k, new int[] { i }); cd.add(k, dd); }
        }
        if (cand.isEmpty()) { if (ropeSel >= 0) { ropeSel = -1; infoKey = ""; } return true; }
        int pick = cand.get(0)[0]; for (int k = 0; k < cand.size(); k++) if (cand.get(k)[0] == ropeSel) { pick = cand.get((k + 1) % cand.size())[0]; break; }
        ropeSel = pick; infoKey = ""; if (cand.size() > 1) flash("Click again here for the next rope under the mouse (" + cand.size() + " here)"); else if (ropeCtl(pick) == null) flash("This rope does not end on a sail ring, so it has no tension arrow");
        return true;
      }
      if (!in.shift) {
        int bi = -1; double bdd = 1e9;
        for (int i = 0; i < ropes.size() && i < info.ropes.size(); i++) if (i != ropeSel) { double[] m = ropeMid(info, i); double dd = Math.hypot(lp[0] - m[0], lp[1] - m[1]); if (dd < 9 / zoom && dd < bdd) { bdd = dd; bi = i; } }
        if (bi >= 0) { ropeSel = bi; infoKey = ""; if (ropeCtl(bi) == null) flash("This rope does not end on a sail ring, so it has no tension arrow"); return true; }
      }
      if (!in.shift) {
        boolean free = ropeSnap(lp, null).t.equals("free"); int bi = -1; double bdist = 7 / zoom;
        for (int i = 0; i < ropes.size() && i < info.ropes.size(); i++) {
          Map<String, Object> r = O(ropes.get(i)); Rig.IRope o = info.ropes.get(i); double[] ra = rEnd(r, 0), rb = rEnd(r, 1);
          double[] A = { ra[0] + o.da[0], ra[1] + o.da[1] }, B = { rb[0] + o.db[0], rb[1] + o.db[1] }; double[] q = distSeg(lp[0], lp[1], A, B);
          boolean farFromEnds = Math.min(Math.hypot(lp[0] - A[0], lp[1] - A[1]), Math.hypot(lp[0] - B[0], lp[1] - B[1])) > 11 / zoom;
          if (q[0] < bdist && (free || (farFromEnds && q[0] < 5 / zoom))) { bdist = q[0]; bi = i; }
        }
        if (bi >= 0) { ropeSel = bi; infoKey = ""; if (ropeCtl(bi) == null) flash("This rope does not end on a sail ring, so it has no tension arrow"); return true; }
      }
    }
    Snap sn = ropeSnap(lp, rope);
    if (in.shift && sn.t.equals("free")) { boolean onHull = false; for (Block bl : td.blocks) if (ptNearPoly(bl.pts, lp[0], lp[1], 1.5)) onHull = true; sn = new Snap(Math.round(lp[0]), Math.round(lp[1]), 0, onHull ? "hull" : "free"); }
    else if (in.shift) sn = new Snap(Math.round(lp[0]), Math.round(lp[1]), 0, sn.t);
    if (sn.t.equals("free")) { flash("A rope cannot end in empty air: tie it to the hull, a mast, a sail or paint"); return true; }
    if (rope == null) { rope = new double[] { sn.x, sn.y }; infoKey = ""; return true; }
    double[] a = rope; rope = null; infoKey = "";
    if (Math.hypot(sn.x - a[0], sn.y - a[1]) < 3) { flash("Rope too short: cancelled"); return true; }
    if (ropes.size() >= MAX_ROPES) { flash("Rope limit reached (" + MAX_ROPES + ")"); return true; }
    pushUndo(snap()); Map<String, Object> nr = newRope(a, new double[] { sn.x, sn.y });
    if (ropeType.equals("shroud")) nr.put("t", "shroud"); else if (ropeType.equals("rat")) { nr.put("t", "rat"); nr.put("w", Math.max(ratW != 0 ? ratW : 12.0, Math.round(0.12 * Math.hypot(sn.x - a[0], sn.y - a[1])))); nr.put("ts", 1.0); }       // a real ladder: wide on its channel at the foot (about an eighth of its length), narrowing to the masthead, tied across true shrouds
    ropes.add(nr); ropeSel = ropes.size() - 1; refresh(true); return true;
  }

  // ---- overlays
  @Override public void drawRigOverlay(Gfx.Tf tf) {
    if (isRigTool(tool)) for (int i = 0; i < td.masts.size() && i < masts().size(); i++) {
      Map<String, Object> km = mast(i); if (!catOk(km, tool)) continue; Mast k = td.masts.get(i); boolean sel = i == selMast;
      double[] b = dtf(k.x, k.y), t = dtf(Sails.mastTip(k, 1)[0], Sails.mastTip(k, 1)[1]);
      ring(b[0], b[1], 5, sel ? C_YEL : C_WHITE, 255);
      { Sails.Shape[] sh0 = new Sails.Shape[1]; Attach.Result at = Sails.isRopeSail(k) || Sails.isFixed(k) ? null : attachOf(k, sh0);       // anything that hangs on nothing is shown in red: it will fall in a fight
        if (at != null) { for (int q = 0; q < at.sparOk.length; q++) if (!at.sparOk[q]) { double[] y = sh0[0].yards.get(q), p0 = dtf(y[0], y[1]), p1 = dtf(y[2], y[3]); ln(p0[0], p0[1], p1[0], p1[1], 5, C_REDL, 230, null); ring(p0[0], p0[1], 8, C_REDL, 255); ring(p1[0], p1[1], 8, C_REDL, 255); }
          for (int q = 0; q < at.sailOk.length; q++) if (!at.sailOk[q]) { double[][] pl = sh0[0].sails.get(q); for (int e = 0; e < pl.length; e++) { double[] p0 = dtf(pl[e][0], pl[e][1]), p1 = dtf(pl[(e + 1) % pl.length][0], pl[(e + 1) % pl.length][1]); ln(p0[0], p0[1], p1[0], p1[1], 2.5, C_REDL, 220, null); } } } }
      if (sel && Sails.nSails(k) > 0) {
        Mast c = k.copy(); c.pulls = null; c.slackS = null; Sails.Shape sh = Sails.mastShape(c, 1, 0, null, false); int si = Math.min(selSail, Sails.nSails(k) - 1); double[] yd = null;
        for (double[] q : sh.yards) if ((int) q[5] == si) { yd = q; break; }
        double[][] sp = si < sh.sails.size() ? sh.sails.get(si) : null;
        if (sedit != 0 && Sails.hasCust(k, si)) {
          Mast.Cust cs = k.cs[si]; Sails.Frame fr = Sails.sailFrame(k, si, 1); double[] col = sedit == 3 ? C_RED : sedit == 2 ? new double[] { 120, 220, 255 } : sedit == 5 ? new double[] { 255, 190, 60 } : C_YEL;
          for (int j = 0; j < cs.v.length; j++) { double[][] pts = Sails.custEdge(cs, fr, 1, j, 10); boolean on = j == sedge && sedit == 1; for (int q = 0; q < pts.length - 1; q++) { double[] p0 = dtf(pts[q][0], pts[q][1]), p1 = dtf(pts[q + 1][0], pts[q + 1][1]); ln(p0[0], p0[1], p1[0], p1[1], on ? 4 : 2, on ? C_ORA : col, 255, null); } }
          if (sedit == 4 && cs.sp != null) for (int q = 0; q < cs.sp.size(); q++) {
            double[] p0 = Sails.custEnd(cs, fr, 1, cs.sp.get(q)[0]), p1 = Sails.custEnd(cs, fr, 1, cs.sp.get(q)[1]); if (p0 == null || p1 == null) continue;
            double[] a0 = dtf(p0[0], p0[1]), a1 = dtf(p1[0], p1[1]); boolean on = q == spsel; ln(a0[0], a0[1], a1[0], a1[1], on ? 6 : 4, on ? new double[] { 255, 200, 60 } : C_ORA, 170, null);
            for (double[] a : new double[][] { a0, a1 }) ring(a[0], a[1], 7, on ? new double[] { 255, 255, 120 } : new double[] { 255, 190, 80 }, 255);
          }
          for (double[] p : cs.v) { double[] w = Sails.custW(fr, 1, p), q = dtf(w[0], w[1]); ring(q[0], q[1], sedit == 4 ? 4 : 6, sedit == 4 ? new double[] { 140, 200, 255 } : col, 255); }
        }
        if (yd != null) { double[] p0 = dtf(yd[0], yd[1]), p1 = dtf(yd[2], yd[3]); ln(p0[0], p0[1], p1[0], p1[1], 2, C_YEL, 255, null); }
        else if (sp != null && sp.length > 0) { double cx = 0, cy = 0; for (double[] q : sp) { cx += q[0] / sp.length; cy += q[1] / sp.length; } double[] q = dtf(cx, cy); ring(q[0], q[1], 5, C_YEL, 255); }
      }
      if (sel) box(t, 6, C_ORA);
    }
    if (tool.equals("rope")) drawRopeLayer(tf);
  }
  void drawRopeCross(int i) {
    Rig.RopeInfo info = ri(); if (i >= info.ropes.size()) return; double[] m0 = ropeMid(info, i), m = dtf(m0[0], m0[1]);
    ring(m[0], m[1], 11, new double[] { 200, 40, 40 }, 240); ring(m[0], m[1], 11, C_WHITE, 70);
    ln(m[0] - 5, m[1] - 5, m[0] + 5, m[1] + 5, 2.6, C_WHITE, 255, null); ln(m[0] - 5, m[1] + 5, m[0] + 5, m[1] - 5, 2.6, C_WHITE, 255, null);
  }
  void drawRopeLayer(Gfx.Tf tf) {
    Rig.RopeInfo info = ri();
    for (Mast k : td.masts) {                                        // every place a rope can be tied (yellow = the corners a sail needs roped down)
      ArrayList<double[]> req = new ArrayList<>(); try { Mast c = k.copy(); c.pulls = null; c.slackS = null; for (double[][] cc : Sails.mastShape(c, 1, 0, null, false).corners) for (double[] p : cc) req.add(p); } catch (RuntimeException e) { /* no corners */ }
      for (Rig.XtPt x : Rig.xtPts(k)) for (double px : new double[] { x.x0, x.x1 }) { double[] q = dtf(px, x.y); ring(q[0], q[1], 4, new double[] { 190, 225, 255 }, 170); }
      for (double[] pt : Rig.attachPoints(k)) { double[] ef = effOf(info, pt); double[] q = dtf(ef != null ? ef[0] : pt[0], ef != null ? ef[1] : pt[1]); boolean isReq = false; for (double[] c : req) if (Math.hypot(c[0] - pt[0], c[1] - pt[1]) < 3) isReq = true; ring(q[0], q[1], isReq ? 6 : 4, isReq ? C_YEL : new double[] { 190, 225, 255 }, 170); }
    }
    if (rope == null && ropeSel >= 0 && ropeSel < td.ropes.size() && ropeSel < info.ropes.size()) {
      drawRopeCross(ropeSel);
      Ctl ctl = ropeCtl(ropeSel);
      if (ctl != null) {
        double tn = n(item("ropes", ropeSel), "tn", 0); double[] col = ctl.o.tie ? C_YEL : new double[] { 170, 170, 170 }; Rig.IRope ro = ctl.o;
        { double[] A = dtf(ro.a[0] + ro.da[0], ro.a[1] + ro.da[1]), B = dtf(ro.b[0] + ro.db[0], ro.b[1] + ro.db[1]); ln(A[0], A[1], B[0], B[1], 6, col, 90, null); }
        double[][] TR = ropeTrack(ctl); double[] S2 = TR[0], O2 = TR[1]; double hd = 7 / zoom;
        ln(S2[0], S2[1], O2[0], O2[1], 1.5, col, 190, tf);
        for (int sg = -1; sg <= 1; sg += 2) ln(O2[0], O2[1], O2[0] - ctl.dir[0] * hd * 1.6 + ctl.nrm[0] * sg * hd, O2[1] - ctl.dir[1] * hd * 1.6 + ctl.nrm[1] * sg * hd, 1.5, col, 190, tf);
        double[] H = ropeHandle(ctl, tn); double sg2 = tn < 0 ? -1 : 1, hh = 6 / zoom;
        Gfx.poly(ui.rects, new double[][] { { H[0] + ctl.dir[0] * hh * 1.6 * sg2, H[1] + ctl.dir[1] * hh * 1.6 * sg2 }, { H[0] - ctl.dir[0] * hh * sg2 + ctl.nrm[0] * hh, H[1] - ctl.dir[1] * hh * sg2 + ctl.nrm[1] * hh }, { H[0] - ctl.dir[0] * hh * sg2 - ctl.nrm[0] * hh, H[1] - ctl.dir[1] * hh * sg2 - ctl.nrm[1] * hh } }, col, 255, tf);
      }
    }
    if (!uiHover) {
      double[] lp = dinv(in.mx, in.my); Snap sn = in.shift ? new Snap(lp[0], lp[1], 0, "free") : ropeSnap(lp, rope); double[] q = dtf(sn.x, sn.y);
      if (rope != null) { double[] p = dtf(rope[0], rope[1]); ln(p[0], p[1], q[0], q[1], 2, C_YEL, 220, null); ring(p[0], p[1], 5, C_YEL, 255); }
      ring(q[0], q[1], 6, sn.t.equals("free") ? new double[] { 170, 170, 170 } : C_YEL, 200);
    }
  }
}
