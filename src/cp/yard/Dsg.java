package cp.yard;

import static cp.Data.*;
import static cp.Geo.*;
import static cp.yard.Js.*;

import cp.*;
import java.util.*;

/** Design rules of the shipyard, on the editable JSON tree (ports of core.js / interior.js functions with the same names). */
public final class Dsg {
  private Dsg() {}
  public static final int MAX_BATTS = 12, MAX_BLOCKS = 40, MAX_VERTS = 100;
  public static final double BATT_PX = Data.PX_PER_M * Data.PX_PER_M * Data.UNIT_M2, STRUCT_PX = 160, BASE_CAP = 60, BATT_MINSZ = 12, BATT_MAXSZ = 500, LIM_X = 2800;

  public static Map<String, Object> blankDesign() {
    return O(parse("{\"blocks\":[{\"mat\":\"oak\",\"pts\":[[-130,-20],[130,-20],[106,40],[-106,40]]},{\"mat\":\"ballast\",\"pts\":[[-50,40],[50,40],[40,50],[-40,50]]}],\"mounts\":[],\"masts\":[],\"ropes\":[],\"decks\":[],\"beams\":[]}"));
  }
  static Object parse(String s) { return Js.parse(s); }

  static List<Object> mirrorPts(Object pts, boolean reverse) {
    double[][] p = pts(pts); double[][] q = new double[p.length][]; for (int i = 0; i < p.length; i++) q[i] = new double[] { -p[i][0], p[i][1] };
    return ptsList(reverse ? reversed(q) : q);
  }
  static void swapKeys(Map<String, Object> o, String a, String b) {          // JS: const s = o[b], f = o[a]; if (f !== undefined) { o[b] = f; if (s !== undefined) o[a] = s; else delete o[a]; }
    Object s = o.get(b), f = o.get(a); if (f != null) { o.put(b, f); if (s != null) o.put(a, s); else o.remove(a); }
  }
  public static Map<String, Object> mirrorDesign(Map<String, Object> d0) {
    Map<String, Object> m = O(Js.clone(d0));
    for (Object b : L(m.get("blocks"))) { Map<String, Object> bl = O(b); double[][] P0 = pts(bl.get("pts")); List<Object> op = bl.get("open") == null ? null : L(bl.get("open"));
      double[][] ends = null; if (op != null) { ends = new double[op.size()][]; for (int k = 0; k < ends.length; k++) { List<Object> e = L(op.get(k)); int ei = (int) n(e.get(0), 0); double t0 = n(e.get(1), 0), t1 = n(e.get(2), 0); double[] p = P0[ei % P0.length], q = P0[(ei + 1) % P0.length];
          ends[k] = new double[] { -(p[0] + (q[0] - p[0]) * t0), p[1] + (q[1] - p[1]) * t0, -(p[0] + (q[0] - p[0]) * t1), p[1] + (q[1] - p[1]) * t1 }; } }
      double[][] P1 = normalizePoly(pts(mirrorPts(bl.get("pts"), false))); bl.put("pts", ptsList(P1));
      if (op != null) { List<Object> nl = new ArrayList<>(); for (double[] en : ends) { int be = -1; double bd = 1.5; for (int e = 0; e < P1.length; e++) { double[] p = P1[e], q = P1[(e + 1) % P1.length]; double d = Math.max(segDist(en[0], en[1], p, q), segDist(en[2], en[3], p, q)); if (d < bd) { bd = d; be = e; } }
          if (be < 0) continue; double[] p = P1[be], q = P1[(be + 1) % P1.length]; double dx = q[0] - p[0], dy = q[1] - p[1], l2 = dx * dx + dy * dy; if (l2 < 1e-9) continue; double ta = ((en[0] - p[0]) * dx + (en[1] - p[1]) * dy) / l2, tb = ((en[2] - p[0]) * dx + (en[3] - p[1]) * dy) / l2;
          List<Object> el = new ArrayList<>(); el.add((double) be); el.add(Math.max(0, Math.min(ta, tb))); el.add(Math.min(1, Math.max(ta, tb))); nl.add(el); }
        if (nl.isEmpty()) bl.remove("open"); else bl.put("open", nl); } }
    if (m.get("paint") != null) for (Object p : L(m.get("paint"))) { Map<String, Object> pp = O(p); pp.put("pts", ptsList(normalizePoly(pts(mirrorPts(pp.get("pts"), false))))); }
    if (m.get("rails") != null) for (Object o : L(m.get("rails"))) {
      Map<String, Object> r = O(o); double a = -n(r, "x1"), b = -n(r, "x0"); r.put("x0", a); r.put("x1", b);
      if (n(r, "mode") == 2) r.put("mode", 3.0); else if (n(r, "mode") == 3) r.put("mode", 2.0);
      Object l0 = r.get("lk0"), l1 = r.get("lk1"); if (l1 == null) r.remove("lk0"); else r.put("lk0", l1); if (l0 == null) r.remove("lk1"); else r.put("lk1", l0);
      if (r.get("eh2") != null) { Object e = r.get("eh"); r.put("eh", r.get("eh2")); r.put("eh2", e); }
    }
    if (m.get("bands") != null) for (Object o : L(m.get("bands"))) {
      Map<String, Object> bd = O(o);
      if (b(bd, "rt")) bd.put("rt", -n(bd, "rt"));
      if (bd.get("cf") != null || bd.get("cv") != null) swapKeys(bd, "cf", "cv");
      if (n(bd, "x1", Double.NaN) > n(bd, "x0", Double.NaN)) { double a = -n(bd, "x1"), b = -n(bd, "x0"); bd.put("x0", a); bd.put("x1", b); }
      if (bd.get("ea") != null || bd.get("eb") != null) {
        Object a = bd.get("eb") == null ? null : (Object) (-n(bd, "eb")), b = bd.get("ea") == null ? null : (Object) (-n(bd, "ea"));
        bd.remove("ea"); bd.remove("eb"); if (a != null) bd.put("ea", a); if (b != null) bd.put("eb", b);
      }
      if (bd.get("pts") != null) bd.put("pts", mirrorPts(bd.get("pts"), true));
      if (bd.get("tp") != null) bd.put("tp", mirrorPts(bd.get("tp"), true));
      if (bd.get("tf") != null || bd.get("tv") != null) swapKeys(bd, "tf", "tv");
    }
    if (m.get("batts") != null) for (Object o : L(m.get("batts"))) { Map<String, Object> r = O(o); double a = -n(r, "x1"), b = -n(r, "x0"); r.put("x0", a); r.put("x1", b); }
    for (String ek : new String[] { "bow", "stern" }) if (m.get(ek) instanceof List) { List<Object> pt = L(m.get(ek)); if (pt.size() >= 2) pt.set(0, -((Number) pt.get(0)).doubleValue()); }
    for (Object o : L(m.get("mounts"))) { Map<String, Object> c = O(o); c.put("x", -n(c, "x")); }
    if (m.get("masts") != null) for (Object o : L(m.get("masts"))) { Map<String, Object> k = O(o); k.put("x", -n(k, "x")); }
    if (m.get("windows") != null) for (Object o : L(m.get("windows"))) { Map<String, Object> w = O(o); w.put("x", -n(w, "x")); w.put("fl", !b(w, "fl")); if (w.get("a") != null) w.put("a", -n(w, "a")); }
    if (m.get("wstrips") != null) for (Object o : L(m.get("wstrips"))) { Map<String, Object> w = O(o); w.put("pts", mirrorPts(w.get("pts"), false)); w.put("fl", !b(w, "fl")); }
    if (m.get("belays") != null) for (Object o : L(m.get("belays"))) { Map<String, Object> r = O(o); r.put("x", -n(r.get("x"), 0)); }
    if (m.get("ropes") != null) for (Object o : L(m.get("ropes"))) { Map<String, Object> r = O(o); List<Object> a = L(r.get("a")), b = L(r.get("b")); a.set(0, -n(a.get(0), 0)); b.set(0, -n(b.get(0), 0)); }
    mirrorInterior(m);
    return m;
  }
  public static void mirrorInterior(Map<String, Object> m) {
    if (m.get("layers") != null) for (Object lo : L(m.get("layers"))) { Map<String, Object> it = O(O(lo).get("items")); if (it != null) mirrorInterior(it); }
    if (m.get("decks") != null) for (Object o : L(m.get("decks"))) {
      Map<String, Object> D = O(o); double a = -n(D, "x1"), b = -n(D, "x0"); D.put("x0", a); D.put("x1", b);
      if (D.get("pts") != null) D.put("pts", mirrorPts(D.get("pts"), true)); if (D.get("tp") != null) D.put("tp", mirrorPts(D.get("tp"), true));
    }
    if (m.get("beams") != null) for (Object o : L(m.get("beams"))) { Map<String, Object> B = O(o); List<Object> a = L(B.get("a")), b = L(B.get("b")); a.set(0, -n(a.get(0), 0)); b.set(0, -n(b.get(0), 0)); }
    if (m.get("walls") != null) for (Object o : L(m.get("walls"))) { Map<String, Object> B = O(o); List<Object> a = L(B.get("a")), b = L(B.get("b")); a.set(0, -n(a.get(0), 0)); b.set(0, -n(b.get(0), 0)); }
    if (m.get("stations") != null) for (Object o : L(m.get("stations"))) { Map<String, Object> S = O(o); S.put("x", -n(S, "x")); }
    if (m.get("beds") != null) for (Object o : L(m.get("beds"))) { Map<String, Object> B = O(o); B.put("x", -n(B, "x")); B.put("flip", !b(B, "flip")); }
    if (m.get("stairs") != null) for (Object o : L(m.get("stairs"))) { Map<String, Object> S = O(o); S.put("x0", -n(S, "x0")); S.put("x1", -n(S, "x1")); }
    if (m.get("furn") != null) for (Object o : L(m.get("furn"))) { Map<String, Object> S = O(o); S.put("x", -n(S, "x")); S.put("flip", !b(S, "flip")); }
    if (m.get("rooms") != null) for (Object o : L(m.get("rooms"))) { Map<String, Object> S = O(o); if (S.get("pts") != null) S.put("pts", mirrorPts(S.get("pts"), true)); else { double a = -n(S, "x1"), b = -n(S, "x0"); S.put("x0", a); S.put("x1", b); } }
  }
  static double segDist(double x, double y, double[] p, double[] q) { double dx = q[0] - p[0], dy = q[1] - p[1], l2 = dx * dx + dy * dy, t = l2 < 1e-9 ? 0 : Math.max(0, Math.min(1, ((x - p[0]) * dx + (y - p[1]) * dy) / l2)); return Math.hypot(x - (p[0] + dx * t), y - (p[1] + dy * t)); }

  // ---- ammunition stores
  public static boolean battInside(Map<String, Object> d, Map<String, Object> r) {
    double x0 = n(r, "x0"), x1 = n(r, "x1"), y0 = n(r, "y0"), y1 = n(r, "y1");
    int nx = (int) Math.max(2, Math.ceil((x1 - x0) / 8)), ny = (int) Math.max(2, Math.ceil((y1 - y0) / 8));
    List<Object> bl = L(d.get("blocks")); double[][][] P = new double[bl.size()][][]; for (int i = 0; i < P.length; i++) P[i] = pts(O(bl.get(i)).get("pts"));
    for (int i = 0; i <= nx; i++) for (int j = 0; j <= ny; j++) {
      double x = x0 + (x1 - x0) * i / nx, y = y0 + (y1 - y0) * j / ny; boolean in = false;
      for (double[][] p : P) if (ptNearPoly(p, x, y, 1)) { in = true; break; }
      if (!in) return false;
    }
    return true;
  }
  public static int[] ammoCapacity(Map<String, Object> d) {              // {batt, struct, base, total}
    double bt = 0, st = 0;
    if (d.get("batts") != null) for (Object o : L(d.get("batts"))) { Map<String, Object> r = O(o); if (battInside(d, r)) bt += Math.max(0, n(r, "x1") - n(r, "x0")) * Math.max(0, n(r, "y1") - n(r, "y0")) / BATT_PX; }
    for (Object o : L(d.get("blocks"))) { Map<String, Object> bl = O(o); if (b(bl, "st")) st += Math.abs(polyArea(pts(bl.get("pts")))) / STRUCT_PX; }
    int b = (int) Math.round(bt), s = (int) Math.round(st); return new int[] { b, s, (int) BASE_CAP, b + s + (int) BASE_CAP };
  }
  public static int[] ammoLoadout(Map<String, Object> d) {
    int cap = ammoCapacity(d)[3]; boolean mor = false, car = false, rod = false, jai = false, mal = false;
    for (Object o : L(d.get("mounts"))) { Cannon cg = CANNONS[(int) n(O(o), "type")]; if (cg == null) continue; Ammo sh = cg.shell; if (sh == SHELL_MORTAR) mor = true; if (sh == SHELL_CARCASS) car = true; if (sh == SHELL_RODMAN) rod = true; if (sh == SHELL_JAIVANA) jai = true; if (sh == SHELL_MALLET) mal = true; }
    double[] w = { 0.45, 0.25, 0.15, 0.15, mor ? 0.25 : 0, car ? 0.25 : 0, 0.06, rod ? 0.3 : 0, jai ? 0.3 : 0, mal ? 0.3 : 0 }; double tw = 0; for (double v : w) tw += v;
    int[] r = new int[Data.AMMO_ITEMS.length]; for (int i = 0; i < r.length; i++) { double wi = i < w.length ? w[i] : 0; r[i] = (int) Math.max(wi > 0 && i >= 4 ? 2 : 0, Math.floor((cap * wi / tw) / AMMO_META[i][0])); }
    return r;
  }


  // ---- gun placement (core.js mountProblem, hullDepthAt, bandHalfAt)
  public static double bandHalfAt(Band bd, double x) { return Bands.tAt(bd, x) / 2 + (bd.zz ? (Jx.tr(bd.zh) ? bd.zh : Bands.ZZ_H) / 2 : 0); }
  public static double hullDepthAt(Design d, double x) {
    double top = 1e9, bot = -1e9; for (Block bl : d.blocks) { double[] sp = vSpan(bl.pts, x); if (sp != null) { top = Math.min(top, sp[0]); bot = Math.max(bot, sp[1]); } } return bot > top ? bot - top : 0;
  }
  /** '' if all guns fit, otherwise what is wrong; the design needs blocks, bands and mounts */
  public static String mountProblem(Map<String, Object> dd) {
    Design d = Design.parse(Js.str(dd)); List<Design.Mount> ms = d.mounts; int n = ms.size();
    for (int i = 0; i < n; i++) {
      Design.Mount m = ms.get(i); Cannon t = CANNONS[m.type]; String nm = t.name + " " + (i + 1);
      if (m.band != Design.NOBAND) {
        if (m.band < 0 || m.band >= d.bands.size()) return nm + " has lost its band"; Band bd = d.bands.get(m.band);
        if (Jx.tr(bd.dc)) return nm + " is on a decoration band: guns need a side band";
        if (bd.gs && (m.x < bd.x0 - 1 || m.x > bd.x1 + 1)) return nm + " is outside its gun segment";
        if (!bd.gs && ((Jx.def(bd.ea) && m.x < bd.ea - 1) || (Jx.def(bd.eb) && m.x > bd.eb + 1))) return nm + " is past the end line of its band";
        if (t.side == false && t.sideSet) return nm + " is too big for a gun port: put it on deck";
        if (Bands.tAt(bd, m.x) < t.wid + 8) return nm + " needs a band at least " + fmt(t.wid + 8) + " px thick where it sits";
        boolean on = false; for (Block bl : d.blocks) if (pointInPolyAny(bl.pts, m.x, m.y)) { on = true; break; } if (!on) return nm + " is not on the hull";
      } else if (!d.inFree(m.x, m.y - 6)) return nm + " is inside the solid hull wall: solid wood cannot hold a gun (move it in, or make the wall thinner)";
      else if (t.decks > 1 && hullDepthAt(d, m.x) < t.decks * DECK_PX) return nm + " needs " + fmt(t.decks) + " decks of hull under it (" + fmt(t.decks * DECK_PX) + " px)";
    }
    Integer[] order = new Integer[n]; for (int i = 0; i < n; i++) order[i] = i; Arrays.sort(order, (a, b) -> Double.compare(ms.get(a).x, ms.get(b).x));
    for (int a = 0; a < n; a++) {
      int i = order[a]; Design.Mount m = ms.get(i); Cannon t = CANNONS[m.type];
      for (int c = a + 1; c < n; c++) {
        int j = order[c]; Design.Mount o = ms.get(j); if (o.x - m.x >= 70) break; if (Math.round(o.z) != Math.round(m.z)) continue; Cannon u = CANNONS[o.type]; int lo = Math.min(i, j) + 1, hi = Math.max(i, j) + 1;
        if (m.band != Design.NOBAND || o.band != Design.NOBAND) { if (m.band == o.band && Math.abs(o.x - m.x) < ((t.wid + 8) + (u.wid + 8)) / 2 + 2) return "gun ports " + lo + " and " + hi + " overlap"; }
        else if (Math.max(t.space, u.space) >= 24 && Math.abs(o.x - m.x) < (t.space + u.space) / 2) return t.name + " " + (i + 1) + " and " + u.name + " " + (j + 1) + " are too close";
      }
    }
    return "";
  }
  static String fmt(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v); }

  /** the checks an imported or loaded ship has to pass (a subset of core.js validDesign: structure, limits and the typed parser) */
  public static boolean validDesign(Map<String, Object> d) {
    try {
      if (d == null || !(d.get("blocks") instanceof List) || !(d.get("mounts") instanceof List) || L(d.get("blocks")).size() > MAX_BLOCKS || L(d.get("blocks")).isEmpty()) return false;
      if (d.get("batts") != null) { List<Object> a = L(d.get("batts")); if (a == null || a.size() > MAX_BATTS) return false; for (Object o : a) { Map<String, Object> r = O(o); if (r == null) return false; double w = n(r, "x1") - n(r, "x0"), h = n(r, "y1") - n(r, "y0"); if (!(w >= BATT_MINSZ && h >= BATT_MINSZ && w <= BATT_MAXSZ && h <= BATT_MAXSZ)) return false; } }
      if (d.get("thick") != null && !(n(d, "thick") >= 0.5 && n(d, "thick") <= 2.5)) return false;
      for (Object o : L(d.get("blocks"))) { Map<String, Object> b = O(o); if (b == null || !(b.get("pts") instanceof List)) return false; int k = L(b.get("pts")).size(); if (k < 3 || k > MAX_VERTS) return false; for (double[] p : pts(b.get("pts"))) if (!Double.isFinite(p[0]) || !Double.isFinite(p[1])) return false; }
      for (Object o : L(d.get("mounts"))) { Map<String, Object> m = O(o); if (m == null) return false; double ty = n(m, "type"); if (!Double.isFinite(n(m, "x")) || !Double.isFinite(n(m, "y")) || !(ty >= 0 && ty < CANNONS.length) || (CANNONS[(int) ty] == null && ty < 12)) return false; }      // a slot of the artillery forge may be empty here (the gun was cast in another game or the forge file is gone): the ship still loads, without that gun
      Design.parse(Js.str(d));
      return true;
    } catch (RuntimeException e) { return false; }
  }

  /** A gallery entry: {name, design, saved} */
  public static final class Ship { public String name; public Map<String, Object> design; public double saved; public String thumb; }

  /** ships_from_text of gallery.js: accepts an exported gallery {ships}, the save file {gallery, design}, a list of ships, a ship {name, design} or a bare design */
  /** the first complete JSON object / array of a text, whatever follows it (null-safe: returns the text unchanged if none closes) */
  public static String firstValue(String t) {
    if (t == null) return ""; int i = 0, n = t.length(); while (i < n && t.charAt(i) != '{' && t.charAt(i) != '[') i++;
    int depth = 0; boolean str = false;
    for (int k = i; k < n; k++) { char c = t.charAt(k);
      if (str) { if (c == '\\') k++; else if (c == '"') str = false; continue; }
      if (c == '"') str = true; else if (c == '{' || c == '[') depth++; else if (c == '}' || c == ']') { depth--; if (depth == 0) return t.substring(i, k + 1); } }
    return t.substring(Math.min(i, n));
  }
  public static List<Ship> shipsFromText(String txt, String fname, int[] bad) {
    Object o; ArrayList<Ship> out = new ArrayList<>(); try { o = parse(txt); } catch (RuntimeException e) { try { o = parse(firstValue(txt)); } catch (RuntimeException e2) { if (bad != null) bad[0]++; return out; } }      // junk after the data (a copy that took a bit too much) is ignored
    List<Object> L = new ArrayList<>(); Map<String, Object> M = O(o);
    if (o instanceof List) L = L(o);
    else if (M != null && M.get("ships") instanceof List) L = L(M.get("ships"));
    else if (M != null && M.get("gallery") instanceof List) L = new ArrayList<>(L(M.get("gallery")));
    else if (M != null && M.get("design") != null && M.get("blocks") == null) L.add(M);
    else if (M != null && M.get("blocks") instanceof List) { LinkedHashMap<String, Object> g = new LinkedHashMap<>(); g.put("name", (fname == null ? "Imported" : fname).replaceAll("\\.[^.]*$", "")); g.put("design", M); L.add(g); }
    if (M != null && M.get("design") != null && M.get("blocks") == null && M.get("gallery") instanceof List) { LinkedHashMap<String, Object> g = new LinkedHashMap<>(); g.put("name", "Current ship (import)"); g.put("design", M.get("design")); L.add(g); }
    for (Object e : L) {
      Map<String, Object> g = O(e); Map<String, Object> d = g == null ? null : O(g.get("design") != null ? g.get("design") : g.get("blocks") instanceof List ? g : null);
      String nm = g != null && g.get("name") instanceof String && !((String) g.get("name")).trim().isEmpty() ? ((String) g.get("name")).trim() : "Imported " + (out.size() + 1); if (nm.length() > 24) nm = nm.substring(0, 24);
      if (d != null) dropDeadGuns(d);
      if (d != null && validDesign(d)) { Ship s = new Ship(); s.name = nm; s.design = O(Js.clone(d)); s.saved = g.get("saved") instanceof Double ? (Double) g.get("saved") : 0; if (g.get("thumb") instanceof String && ((String) g.get("thumb")).length() < 400000) s.thumb = (String) g.get("thumb"); if (s.design.get("decks") == null) s.design.put("decks", new ArrayList<Object>()); if (s.design.get("beams") == null) s.design.put("beams", new ArrayList<Object>()); out.add(s); }
      else if (bad != null) bad[0]++;
    }
    return out;
  }

  /** guns of a slot that no longer exists (an old save) are taken off the ship, so the rest of the ship can still be loaded */
  public static int dropDeadGuns(Map<String, Object> d) {
    List<Object> ms = d == null ? null : L(d.get("mounts")); if (ms == null) return 0; int n = 0;
    for (java.util.Iterator<Object> it = ms.iterator(); it.hasNext(); ) { Map<String, Object> m = O(it.next()); if (m == null) continue; double ty = n(m, "type");
      if (!(ty >= 0 && ty < CANNONS.length) || (CANNONS[(int) ty] == null && ty < 12)) { it.remove(); n++; } }
    return n;
  }

  /** designProblems (core.js): the structural rules of a legal ship */
  public static final class Problems { public boolean overlap, disconnected, empty, folded; public String foldWhy = ""; }
  public static Problems problems(Map<String, Object> d, Design td) {
    Problems o = new Problems(); o.empty = td.blocks.isEmpty();
    for (int i = 0; i < td.blocks.size(); i++) { String w = Geo.foldProblem(td.blocks.get(i).pts); if (!w.isEmpty() && !o.folded) { o.folded = true; o.foldWhy = "block " + (i + 1) + ": " + w; } }
    List<Object> bl = Js.L(d.get("blocks")); List<Body.ExpPart> E = td.blocks.isEmpty() ? new ArrayList<>() : Body.expand(td.blocks); int n = E.size(); int[] par = new int[n]; for (int i = 0; i < n; i++) par[i] = i;
    for (int i = 0; i < n; i++) for (int j = i + 1; j < n; j++) {
      double g = Geo.satGap(E.get(i).pts, E.get(j).pts);
      if (g < -3 && E.get(i).src != E.get(j).src && !Js.b(Js.O(bl.get(E.get(i).src)), "st") && !Js.b(Js.O(bl.get(E.get(j).src)), "st")) o.overlap = true;
      if (g <= 3 || E.get(i).src == E.get(j).src) par[find(par, i)] = find(par, j);
    }
    for (int i = 1; i < n; i++) if (find(par, i) != find(par, 0)) o.disconnected = true;
    return o;
  }
  static int find(int[] p, int i) { while (p[i] != i) { p[i] = p[p[i]]; i = p[i]; } return i; }
}
