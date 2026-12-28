package cp.yard;

import static cp.Geo.*;
import static cp.yard.Js.*;

import cp.*;
import java.util.*;

/** Makes a design sea-ready the way the JS game does it (pruneDesign + pruneInterior + the balustrades railsBuild + the "broken" flag), on the editable tree. */
public final class Sea {
  private Sea() {}
  static final double TOUCH = 1.6;

  static Design typed(Map<String, Object> d) { return Design.parse(Js.str(d)); }

  // ---------- balustrades (core.js railsBuild) -> list of {col,h,eh,mode,pillars:[{j,x,y,h,end,link?}]}
  public static List<Object> railsBuild(Map<String, Object> d) {
    ArrayList<Object> out = new ArrayList<>(); List<Object> rails = L(d.get("rails")); if (rails == null) return out;
    Design td = typed(d);
    for (Object ro : rails) {
      Map<String, Object> r = O(ro); double x0 = n(r, "x0"), x1 = n(r, "x1"), sp = n(r, "sp"), h = n(r, "h"), eh = n(r, "eh"), mode = n(r, "mode");
      double len = x1 - x0; int cnt = (int) Math.max(2, Math.min(80, Math.round(len / sp) + 1)); ArrayList<Object> ps = new ArrayList<>();
      double[] L0 = b(r, "lk0") ? link(rails, r, td, true) : null, L1 = b(r, "lk1") ? link(rails, r, td, false) : null;
      for (int j = 0; j < cnt; j++) {
        double x = Math.round((x0 + len * j / (cnt - 1)) * 10) / 10.0; double[] t = Interior.topAt(td, x); if (t == null) continue;
        boolean end = (mode == 0 && (j == 0 || j == cnt - 1)) || (mode == 2 && j == 0) || (mode == 3 && j == cnt - 1);
        double ex = j == 0 ? eh : r.get("eh2") != null ? n(r, "eh2") : eh; double[] L = j == 0 ? L0 : j == cnt - 1 ? L1 : null;
        LinkedHashMap<String, Object> p = new LinkedHashMap<>(); p.put("j", (double) j); p.put("x", x); p.put("y", t[0]);
        if (L != null) { p.put("h", Math.min(600, Math.max(h, t[0] - L[1] + L[2]))); p.put("end", true); LinkedHashMap<String, Object> lk = new LinkedHashMap<>(); lk.put("x", L[0]); lk.put("y", L[1]); lk.put("h", L[2]); p.put("link", lk); }
        else { p.put("h", end ? h + ex : h); p.put("end", end); }
        ps.add(p);
      }
      LinkedHashMap<String, Object> e = new LinkedHashMap<>(); e.put("col", r.get("col")); e.put("h", h); Js.put(e, "eh", eh); e.put("mode", mode); if (r.get("d") != null) e.put("d", r.get("d")); e.put("pillars", ps); out.add(e);
    }
    return out;
  }
  static double[] link(List<Object> rails, Map<String, Object> r, Design td, boolean stern) {
    double x = stern ? n(r, "x0") : n(r, "x1"); double[] t = Interior.topAt(td, x); if (t == null) return null; double[] best = null; double bdx = 0;
    for (Object oo : rails) {
      Map<String, Object> o = O(oo); if (o == r) continue; double ox = stern ? n(o, "x1") : n(o, "x0"), dx = Math.abs(ox - x); if (dx > 40) continue;
      double[] to = Interior.topAt(td, ox); if (to == null || to[0] > t[0] - 3) continue;
      if (best == null || dx < bdx) { best = new double[] { ox, to[0], n(o, "h") }; bdx = dx; }
    }
    return best;
  }

  // ---------- interior (interior.js pruneInterior)
  /** full decks span the hull exactly: their ends follow the hull walls (interior.js syncDecks) */
  public static void syncDecks(Map<String, Object> d) {
    Design td = typed(d); List<Object> decks = L(d.get("decks")); if (decks == null) return;
    for (int i = 0; i < decks.size() && i < td.decks.size(); i++) {
      Design.Deck D = td.decks.get(i); if (!D.full) continue; double a = D.x0, b = D.x1; boolean ok = false;
      for (int k = 0; k < 4; k++) { double[] sl = Interior.hullSpanAtY(td.blocks, Interior.dkC(D, a)), sr = Interior.hullSpanAtY(td.blocks, Interior.dkC(D, b)); if (sl == null || sr == null) break; ok = true; a = sl[0] + 1; b = sr[1] - 1; }
      if (ok && b - a > 10) { D.x0 = Math.round(a); D.x1 = Math.round(b); O(decks.get(i)).put("x0", D.x0); O(decks.get(i)).put("x1", D.x1); }
    }
  }
  // ---------- decks that follow a side band: guns in its ports always stand on a floor
  /** decks with "bnd" (a band index) and "bdy" (how far the deck top lies below the band's centre line) follow that band's curve: move or bend the band and the deck goes with it */
  public static void syncBandDecks(Map<String, Object> d) {
    List<Object> decks = L(d.get("decks")); if (decks == null) return; boolean any = false; for (Object o : decks) if (O(o).get("bnd") != null) { any = true; break; } if (!any) return;
    Design td = typed(d); List<Band> bs = td.bands;
    for (int i = 0; i < decks.size(); i++) {
      Map<String, Object> m = O(decks.get(i)); if (m.get("bnd") == null) continue; int bi = (int) n(m.get("bnd"), -1);
      if (bi < 0 || bi >= bs.size()) { m.remove("bnd"); m.remove("bdy"); continue; }                  // the band is gone: the deck keeps where it is
      Band bd = bs.get(bi); double x0 = n(m, "x0", 0), x1 = n(m, "x1", 0), off = n(m, "bdy", 0), t = n(m, "t", Interior.DECK_T0); if (x1 <= x0) continue;
      int k = (int) Math.max(1, Math.ceil((x1 - x0) / 36)); double top0 = Bands.yAt(bd, x0) + off; List<Object> pts = new ArrayList<>(); boolean flat = true;
      for (int j = 0; j <= k; j++) { double x = Math.round(x0 + (x1 - x0) * j / k); double dy = Math.round((Bands.yAt(bd, x) + off - top0) * 10) / 10.0; if (Math.abs(dy) > 0.4) flat = false; List<Object> q = new ArrayList<>(); q.add(x); q.add(dy); pts.add(q); }
      m.put("y", (double) Math.round(top0 * 10) / 10.0); if (flat) m.remove("pts"); else m.put("pts", pts);
    }
  }
  /** a floor under every gun band that has guns and none yet; returns how many were made */
  public static int bandDecksAuto(Map<String, Object> d) {
    Design td = typed(d); List<Object> decks = L(d, "decks", true), mounts = L(d.get("mounts")); if (mounts == null) return 0; int made = 0;
    for (int bi = 0; bi < td.bands.size(); bi++) {
      List<double[]> g = new ArrayList<>(); double lo = 1e9, hi = -1e9;
      for (Design.Mount m : td.mounts) if (m.band == bi) { Data.Cannon c = Data.CANNONS[m.type]; double foot = c == null ? 8 : Math.min(Interior.DECK_REACH - 4, 0.5 * c.wid + 5); g.add(new double[] { m.y + foot - Bands.yAt(td.bands.get(bi), m.x) }); lo = Math.min(lo, m.x); hi = Math.max(hi, m.x); }
      if (g.isEmpty()) continue; boolean has = false; for (Object o : decks) if ((int) n(O(o).get("bnd"), -1) == bi) has = true; if (has) continue;
      g.sort((a, b) -> Double.compare(a[0], b[0])); double off = Math.round(g.get(g.size() / 2)[0]);
      Map<String, Object> m = new LinkedHashMap<>(); m.put("x0", (double) Math.round(lo - 14)); m.put("x1", (double) Math.round(hi + 14)); m.put("y", 0.0); m.put("t", Interior.DECK_T0); m.put("w", 0.0); m.put("full", false); m.put("bnd", (double) bi); m.put("bdy", off); decks.add(m); made++;
    }
    if (made > 0) syncBandDecks(d); return made;
  }
  public static void pruneInterior(Map<String, Object> d) {
    syncDecks(d); Design td = typed(d); List<Object> decks = L(d.get("decks")), beams = L(d.get("beams"));
    if (decks != null) {
      ArrayList<Object> keep = new ArrayList<>();
      for (int i = 0; i < decks.size(); i++) if (deckInside(td, td.decks.get(i), 3)) keep.add(decks.get(i));
      while (keep.size() > Interior.MAX_DECKS) keep.remove(keep.size() - 1);
      d.put("decks", keep);
    }
    if (beams != null) {
      ArrayList<Object> keep = new ArrayList<>(); ArrayList<Design.Beam> kt = new ArrayList<>();
      for (int i = 0; i < beams.size(); i++) { Design.Beam B = td.beams.get(i); if (beamInside(td, B) && beamOverlap(kt, B) < 2 && keep.size() < Interior.MAX_BEAMS) { keep.add(beams.get(i)); kt.add(B); } }
      d.put("beams", keep);
    }
    List<Object> walls = L(d.get("walls"));
    if (walls != null) { ArrayList<Object> keep = new ArrayList<>(); for (int i = 0; i < walls.size() && i < td.walls.size(); i++) { Design.Wall W = td.walls.get(i); if (beamInside(td, W.asBeam()) && keep.size() < Interior.MAX_WALLS) keep.add(walls.get(i)); } d.put("walls", keep); }
    List<Object> beds = L(d.get("beds")), stairs = L(d.get("stairs"));
    if (beds != null) { ArrayList<Object> keep = new ArrayList<>(); for (int i = 0; i < beds.size() && i < td.beds.size(); i++) { Design.Bed b = td.beds.get(i); if (Interior.nearHull(td, b.x, b.y - 10, 4) && keep.size() < Nav.MAX_BEDS) keep.add(beds.get(i)); } d.put("beds", keep); }
    if (stairs != null) { ArrayList<Object> keep = new ArrayList<>(); for (int i = 0; i < stairs.size() && i < td.stairs.size(); i++) { Design.Stair s = td.stairs.get(i); if (Interior.nearHull(td, s.x0, s.y0, 4) && Interior.nearHull(td, s.x1, s.y1, 6) && keep.size() < Nav.MAX_STAIRS) keep.add(stairs.get(i)); } d.put("stairs", keep); }
  }
  static boolean deckInside(Design d, Design.Deck D, double tol) {
    for (double x = D.x0; x <= D.x1 + 0.01; x += 8) { double xx = Math.min(x, D.x1), yy = Interior.dkC(D, xx); boolean in = false; for (Block bl : d.blocks) if (ptNearPoly(bl.pts, xx, yy, tol)) { in = true; break; } if (!in) return false; }
    return true;
  }
  /** a beam is cut to the hull: only the part inside the outline stays. false when less than 8 px is inside */
  public static boolean cropBeam(Design d, Design.Beam B) {
    double len = Interior.beamLen(B); if (len < 1) return false; int k = (int) Math.max(2, Math.ceil(len / 2)); int t0 = -1, t1 = -1;
    for (int i = 0; i <= k; i++) { double px = B.a[0] + (B.b[0] - B.a[0]) * i / k, py = B.a[1] + (B.b[1] - B.a[1]) * i / k; boolean in = false; for (Block bl : d.blocks) if (Geo.pointInPolyAny(bl.pts, px, py)) { in = true; break; } if (in) { if (t0 < 0) t0 = i; t1 = i; } }
    if (t0 < 0 || (t1 - t0) * len / k < 8) return false;
    double[] a = { B.a[0] + (B.b[0] - B.a[0]) * t0 / k, B.a[1] + (B.b[1] - B.a[1]) * t0 / k }, b = { B.a[0] + (B.b[0] - B.a[0]) * t1 / k, B.a[1] + (B.b[1] - B.a[1]) * t1 / k };
    B.a = new double[] { Math.round(a[0]), Math.round(a[1]) }; B.b = new double[] { Math.round(b[0]), Math.round(b[1]) }; return true;
  }
  static boolean beamInside(Design d, Design.Beam B) { Design.Beam c = new Design.Beam(); c.a = B.a.clone(); c.b = B.b.clone(); c.t = B.t; c.w = B.w; return cropBeam(d, c); }
  static double beamLen(Design.Beam b) { return Math.hypot(b.b[0] - b.a[0], b.b[1] - b.a[1]); }
  static int beamOverlap(List<Design.Beam> list, Design.Beam B) {
    double lb = beamLen(B); if (lb == 0) lb = 1; double ux = (B.b[0] - B.a[0]) / lb, uy = (B.b[1] - B.a[1]) / lb; int n = 0;
    for (Design.Beam E : list) {
      if (E == B) continue; double le = beamLen(E); if (le == 0) le = 1; double ex = (E.b[0] - E.a[0]) / le, ey = (E.b[1] - E.a[1]) / le;
      if (Math.abs(ux * ey - uy * ex) > 0.14 || ux * ex + uy * ey == 0) continue;
      double da = Math.abs((E.a[0] - B.a[0]) * uy - (E.a[1] - B.a[1]) * ux), db = Math.abs((E.b[0] - B.a[0]) * uy - (E.b[1] - B.a[1]) * ux);
      if (Math.max(da, db) > (B.t + E.t) / 2 * 0.9 + 2) continue;
      double s0 = (E.a[0] - B.a[0]) * ux + (E.a[1] - B.a[1]) * uy, s1 = (E.b[0] - B.a[0]) * ux + (E.b[1] - B.a[1]) * uy, lo = Math.max(0, Math.min(s0, s1)), hi = Math.min(lb, Math.max(s0, s1));
      if (hi - lo > 0.4 * Math.min(lb, le)) n++;
    }
    return n;
  }

  // ---------- what hangs in the air (sails.js attachInfo / pruneDesign)
  static double[] thinSeg(double[] a) { return a; }
  static double[][] thinPoly(double x0, double y0, double x1, double y1, double w) {
    double L = Math.hypot(x1 - x0, y1 - y0); if (L == 0) L = 1; double nx = -(y1 - y0) / L * w, ny = (x1 - x0) / L * w;
    return new double[][] { { x0 + nx, y0 + ny }, { x1 + nx, y1 + ny }, { x1 - nx, y1 - ny }, { x0 - nx, y0 - ny } };
  }
  static boolean polysTouch(double[][] A, double[][] B, double tol, double[] a, double[] b) {
    if (a[0] > b[2] + tol || b[0] > a[2] + tol || a[1] > b[3] + tol || b[1] > a[3] + tol) return false;
    for (double[] p : A) if (pointInPolyAny(B, p[0], p[1])) return true;
    for (double[] p : B) if (pointInPolyAny(A, p[0], p[1])) return true;
    int nA = A.length, nB = B.length;
    for (int i = 0; i < nA; i++) { double[] p = A[i], q = A[(i + 1) % nA];
      for (int j = 0; j < nB; j++) { double[] r = B[j], s = B[(j + 1) % nB];
        if (segsCross(p, q, r, s)) return true;
        if (distSeg(r[0], r[1], p, q)[0] <= tol || distSeg(s[0], s[1], p, q)[0] <= tol || distSeg(p[0], p[1], r, s)[0] <= tol || distSeg(q[0], q[1], r, s)[0] <= tol) return true;
      } }
    return false;
  }
  /** {paint[], masts[], rails[], ropes[]} of booleans, and the number of failures */
  static final class Att { boolean[] paint, masts, rails, ropes; int bad; }
  static Att attachInfo(Map<String, Object> d) {
    Design td = typed(d); ArrayList<double[][]> blocks = new ArrayList<>(); for (Body.ExpPart e : Body.expand(td.blocks)) blocks.add(e.pts);
    List<Mast> masts = td.masts; List<Design.Rope> ropes = td.ropes; List<Design.Paint> paint = td.paint;
    ArrayList<Anc> anchors = new ArrayList<>(); for (double[][] p : blocks) anchors.add(new Anc(p));
    boolean[] mOk = new boolean[masts.size()];
    for (int i = 0; i < mOk.length; i++) { Mast k = masts.get(i); boolean v = Sails.isRopeSail(k); if (!v && !"sprittop".equals(k.rig)) for (double[][] P : blocks) if (ptNearPoly(P, k.x, k.y, 8)) { v = true; break; } mOk[i] = v; }
    for (int i = 0; i < mOk.length; i++) { Mast k = masts.get(i);
      if ("sprittop".equals(k.rig) || ("jib".equals(k.rig) && !mOk[i])) { boolean v = false; for (int j = 0; j < mOk.length; j++) { Mast m = masts.get(j); if (Sails.isSpar(m) && mOk[j] && distSeg(k.x, k.y, new double[] { m.x, m.y }, Sails.mastTip(m, 1))[0] < 60) { v = true; break; } } mOk[i] = v; } }
    for (int i = 0; i < mOk.length; i++) {
      if (!mOk[i]) continue; Mast k = masts.get(i); Sails.Shape sh = Sails.mastShape(k, 1, 0, null, false);
      if (!Sails.isRopeSail(k)) anchors.add(new Anc(sh.pole));
      for (double[][] s : sh.sails) if (s != null && s.length > 2) anchors.add(new Anc(s));
      for (double[] y : sh.yards) anchors.add(new Anc(thinPoly(y[0], y[1], y[2], y[3], (y.length > 4 && y[4] != 0 ? y[4] : 2.6) / 2 + 0.5)));
    }
    Rig.RopeInfo ri = ropes.isEmpty() ? null : Rig.ropeInfo(td.blocks, td.masts, td.ropes, 1);
    Anc[] pA = new Anc[paint.size()]; for (int i = 0; i < pA.length; i++) pA[i] = new Anc(paint.get(i).pts);
    boolean[] pOk = new boolean[pA.length], rOk = new boolean[ropes.size()];
    for (int it = 0; it < 6; it++) {
      boolean ch = false;
      for (int i = 0; i < ropes.size(); i++) {
        if (rOk[i]) continue; Rig.IRope o = ri == null || i >= ri.ropes.size() ? null : ri.ropes.get(i); Design.Rope r = ropes.get(i);
        if (o != null && endOk(o.ca, r.a, mOk, pA, pOk) && endOk(o.cb, r.b, mOk, pA, pOk)) { rOk[i] = true; ch = true; anchors.add(new Anc(thinPoly(r.a[0] + o.da[0], r.a[1] + o.da[1], r.b[0] + o.db[0], r.b[1] + o.db[1], 1.5))); }
      }
      for (int i = 0; i < pA.length; i++) {
        if (pOk[i]) continue; boolean t = false; for (Anc a : anchors) if (polysTouch(pA[i].p, a.p, TOUCH, pA[i].b, a.b)) { t = true; break; }
        if (t) { pOk[i] = true; ch = true; anchors.add(pA[i]); }
      }
      if (!ch) break;
    }
    for (int i = 0; i < mOk.length; i++) {
      if (!Sails.isRopeSail(masts.get(i))) continue; boolean v = false;
      for (int j = 0; j < ropes.size() && !v; j++) if (rOk[j] && ri != null && ri.ropes.get(j).mm.contains(i)) { Rig.IRope q = ri.ropes.get(j); for (Rig.Cls c : new Rig.Cls[] { q.ca, q.cb }) if ("hull".equals(c.t) || (("pole".equals(c.t) || "sail".equals(c.t)) && !Sails.isRopeSail(masts.get(c.mi)) && mOk[c.mi])) { v = true; break; } }
      mOk[i] = v;
    }
    for (int j = 0; j < ropes.size(); j++) if (rOk[j]) for (int m : ri.ropes.get(j).mm) if (!mOk[m]) { rOk[j] = false; break; }
    List<Object> rb = railsBuild(d); boolean[] railOk = new boolean[rb.size()]; for (int i = 0; i < railOk.length; i++) railOk[i] = !L(O(rb.get(i)).get("pillars")).isEmpty();
    for (int i = 0; i < paint.size(); i++) if (paint.get(i).free) pOk[i] = true;
    Att a = new Att(); a.paint = pOk; a.masts = mOk; a.rails = railOk; a.ropes = rOk;
    for (boolean v : pOk) if (!v) a.bad++; for (boolean v : mOk) if (!v) a.bad++; for (boolean v : railOk) if (!v) a.bad++; for (boolean v : rOk) if (!v) a.bad++;
    return a;
  }
  static final class Anc { double[][] p; double[] b; Anc(double[][] p) { this.p = p; b = Cut.bbOf(p); } }
  static boolean endOk(Rig.Cls c, double[] pt, boolean[] mOk, Anc[] pA, boolean[] pOk) {
    if ("hull".equals(c.t)) return true;
    if ("pole".equals(c.t) || "sail".equals(c.t)) return mOk[c.mi];
    for (int j = 0; j < pA.length; j++) if (pOk[j] && ptNearPoly(pA[j].p, pt[0], pt[1], TOUCH)) return true;
    return false;
  }
  public static Map<String, Object> pruneDesign(Map<String, Object> d) {
    Map<String, Object> c = O(Js.clone(d));
    for (int it = 0; it < 3; it++) {
      Att a = attachInfo(c); if (a.bad == 0) break;
      filt(c, "paint", a.paint); filt(c, "rails", a.rails); filt(c, "ropes", a.ropes); filt(c, "masts", a.masts);
    }
    return c;
  }
  static void filt(Map<String, Object> c, String k, boolean[] ok) { List<Object> l = L(c.get(k)); ArrayList<Object> r = new ArrayList<>(); if (l != null) for (int i = 0; i < l.size(); i++) if (i < ok.length && ok[i]) r.add(l.get(i)); c.put(k, r); }

  /** designProblems(d).disconnected */
  public static boolean disconnected(Map<String, Object> d) {
    Design td = typed(d); List<Body.ExpPart> E = td.blocks.isEmpty() ? new ArrayList<>() : Body.expand(td.blocks); int n = E.size(); int[] par = new int[n]; for (int i = 0; i < n; i++) par[i] = i;
    for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) { double g = satGap(E.get(i).pts, E.get(j).pts); if (g <= 3 || E.get(i).src == E.get(j).src) par[find(par, i)] = find(par, j); }
    for (int i = 1; i < n; i++) if (find(par, i) != find(par, 0)) return true;
    return false;
  }
  static int find(int[] p, int i) { while (p[i] != i) { p[i] = p[p[i]]; i = p[i]; } return i; }

  /** what the sea gets: pruneDesign, pruneInterior, the broken flag and the built balustrades (tools/export_ships.js seaD) */
  public static Map<String, Object> seaD(Map<String, Object> d0) {
    Map<String, Object> d = pruneDesign(O(Js.clone(d0)));
    if (d.get("decks") != null || d.get("beams") != null || d.get("walls") != null) pruneInterior(d);
    d.put("_broken", disconnected(d)); d.put("railsBuilt", railsBuild(d));
    return d;
  }
}
