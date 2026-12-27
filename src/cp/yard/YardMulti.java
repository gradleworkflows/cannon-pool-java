package cp.yard;

import static cp.Data.*;
import static cp.Geo.*;
import static cp.yard.Js.*;

import cp.*;
import cp.draw.*;
import java.util.*;
import java.util.function.Supplier;

/** Multi-select, group move / duplicate / delete, nudge and flip (js: dock.js 781-1049). */
public abstract class YardMulti extends YardRigPanel {
  public static final String[] MS_KINDS = { "b", "m", "w", "r", "p", "k", "o", "n", "s" };          // strips; blocks, mounts, windows, rails, paint, masts, ropes, bands
  static final double RAD = Math.PI / 180;
  public static final class MS {
    public final LinkedHashMap<String, ArrayList<Integer>> a = new LinkedHashMap<>();
    public MS() { for (String k : MS_KINDS) a.put(k, new ArrayList<>()); }
    public ArrayList<Integer> g(String k) { return a.get(k); }
    public int count() { int c = 0; for (ArrayList<Integer> l : a.values()) c += l.size(); return c; }
    public MS copy() { MS m = new MS(); for (String k : MS_KINDS) m.a.get(k).addAll(a.get(k)); return m; }
    public boolean has(String k, int i) { return a.get(k).contains(i); }
    public void toggle(String k, int i) { ArrayList<Integer> l = a.get(k); int j = l.indexOf(i); if (j >= 0) l.remove(j); else l.add(i); }
  }
  public static boolean DBG = false;
  @Override int multiSelCount() { return ms.count(); }
  /** keys that are about WHERE a thing is (not its look or kind): never copied to the others of a multi-selection */
  static final java.util.Set<String> POS_KEYS = new java.util.HashSet<>(java.util.Arrays.asList("x", "y", "z", "x0", "x1", "y0", "y1", "pts", "plan", "ea", "eb", "tp", "a", "b", "band", "s0", "s1"));
  /** with several things selected, the settings panel of their kind works on the first one and every change is copied to the others of that kind */
  @Override void multiPanel(Yui y) {
    y.title("Selection: " + ms.count() + " thing" + (ms.count() == 1 ? "" : "s")); multiButtons(y);
    String[] kinds = { "b", "m", "w", "r", "p", "n" }, tools = { "edit", "mount", "win", "rail", "paint", "bands" }, lists = { "blocks", "mounts", "windows", "rails", "paint", "bands" }; int ki = -1;
    String want = tool.equals("paint") ? "p" : tool.equals("mount") ? "m" : tool.equals("win") ? "w" : tool.equals("rail") ? "r" : tool.equals("bands") ? "n" : tool.equals("edit") || tool.equals("struct") || tool.equals("addv") || tool.equals("delv") ? "b" : null;
    for (int i = 0; i < kinds.length; i++) if (ms.g(kinds[i]).size() > 0 && (want == null ? ki < 0 : kinds[i].equals(want))) ki = i;
    if (ki < 0) { y.hint("Pick a tool of what you selected (Cannons for guns, Windows, Side bands, Paint, Edit for blocks) to change the settings of all of them at once."); return; }
    java.util.ArrayList<Integer> ids = ms.g(kinds[ki]); int prim = ids.get(0); String lk = lists[ki]; Map<String, Object> pm = item(lk, prim); if (pm == null) return;
    y.sep(); y.head("CHANGES GO TO ALL " + ids.size() + " SELECTED (" + lk + ")");
    String oldTool = tool; int oSel = sel, oPsel = psel, oMount = selMount, oWin = win, oBand = band, oRsel = rsel;
    tool = tools[ki]; switch (ki) { case 0: sel = prim; break; case 1: selMount = prim; break; case 2: win = prim; break; case 3: rsel = prim; break; case 4: psel = prim; break; default: band = prim; }
    Map<String, Object> bm = O(Js.parse(Js.str(pm)));
    try { toolBody(y); } finally { tool = oldTool; if (sel == prim) sel = oSel; if (psel == prim) psel = oPsel; if (selMount == prim) selMount = oMount; if (win == prim) win = oWin; if (band == prim) band = oBand; if (rsel == prim) rsel = oRsel; }
    Map<String, Object> pm2 = item(lk, prim); if (pm2 == null || bm == null) return; boolean any = false;
    for (String k : new java.util.ArrayList<>(pm2.keySet())) { if (POS_KEYS.contains(k)) continue; String nv = Js.str(pm2.get(k)), ov = bm.containsKey(k) ? Js.str(bm.get(k)) : null; if (nv.equals(ov)) continue;
      for (int j = 1; j < ids.size(); j++) { Map<String, Object> o = item(lk, ids.get(j)); if (o != null) { o.put(k, Js.clone(pm2.get(k))); any = true; } } }
    for (String k : bm.keySet()) if (!pm2.containsKey(k) && !POS_KEYS.contains(k)) for (int j = 1; j < ids.size(); j++) { Map<String, Object> o = item(lk, ids.get(j)); if (o != null && o.remove(k) != null) any = true; }
    if (any) refresh(true);
  }
  public MS ms = new MS();
  static final class MD { MS sel; double y1, x1; boolean add; }

  @Override public boolean isMulti() { return tool.equals("multi") || multiOn; }
  @Override public void resetMulti() { ms = new MS(); }
  @Override public boolean toolAvailable(String t) { return true; }
  public void toggleMulti() {
    settleDrag(); multiOn = !multiOn; if (!multiOn && !tool.equals("multi")) ms = new MS(); infoKey = "";
    flash(multiOn ? "Multi-select ON: drag a box / click to select, drag to move, D duplicates, Del deletes (works in any tool)" : "Multi-select OFF");
  }

  /** run fn with the document temporarily replaced (and synced) */
  <T> T with(Map<String, Object> doc, Supplier<T> fn) {
    Map<String, Object> sd = d; Design st = td; d = doc;
    try { sync(); return fn.get(); } finally { d = sd; td = st; }
  }

  int msLen(String k) { return count(k.equals("b") ? "blocks" : k.equals("m") ? "mounts" : k.equals("w") ? "windows" : k.equals("r") ? "rails" : k.equals("p") ? "paint" : k.equals("k") ? "masts" : k.equals("n") ? "bands" : k.equals("s") ? "wstrips" : "ropes"); }
  /** the points a box must contain to select an item */
  double[][] msAnchors(String k, int i) {
    switch (k) {
      case "b": return new double[][] { polyCentroid(pts(i)) };
      case "p": return new double[][] { polyCentroid(ppts(i)) };
      case "m": { Map<String, Object> m = item("mounts", i); return new double[][] { { n(m, "x"), n(m, "y") } }; }
      case "w": { Map<String, Object> w = item("windows", i); return new double[][] { { n(w, "x"), n(w, "y") } }; }
      case "s": return Js.pts(item("wstrips", i).get("pts"));
      case "k": { Map<String, Object> m = item("masts", i); return new double[][] { { n(m, "x"), n(m, "y") } }; }
      case "o": { Map<String, Object> r = item("ropes", i); return new double[][] { Js.pt(r.get("a")), Js.pt(r.get("b")) }; }
      case "n": { Map<String, Object> bd = item("bands", i); double[] sp = bandSpan(bd); if (sp == null) sp = new double[] { 0, 0 }; return new double[][] { { sp[0], bandYAt(bd, sp[0]) }, { sp[1], bandYAt(bd, sp[1]) } }; }
      default: { Map<String, Object> r = item("rails", i); double[] t = topAt((n(r, "x0") + n(r, "x1")) / 2); double y = t != null ? t[0] : 0; return new double[][] { { n(r, "x0"), y }, { n(r, "x1"), y } }; }
    }
  }
  MS msInBox(double x0, double y0, double x1, double y1) {
    MS s = new MS(); double lx = Math.min(x0, x1), hx = Math.max(x0, x1), ly = Math.min(y0, y1), hy = Math.max(y0, y1);
    for (String k : MS_KINDS) for (int i = 0; i < msLen(k); i++) { boolean all = true; for (double[] p : msAnchors(k, i)) if (!(p[0] >= lx && p[0] <= hx && p[1] >= ly && p[1] <= hy)) all = false; if (all) s.g(k).add(i); }
    return s;
  }
  /** what is under the cursor: {kind, index} or null; only = restrict to a selection */
  Object[] msHit(double[] lp, MS only) {
    double tol = 1 / zoom;
    for (int i = 0; i < count("mounts"); i++) { Map<String, Object> m = item("mounts", i); if ((only == null || only.has("m", i)) && Math.hypot(lp[0] - n(m, "x"), lp[1] - (n(m, "y") - 6)) < 12 * tol + 4) return new Object[] { "m", i }; }
    for (int i = 0; i < count("masts"); i++) {
      Map<String, Object> k = mast(i); if (only != null && !only.has("k", i)) continue; double kx = n(k, "x", 0), ky = n(k, "y", 0), kh = n(k, "h", 100);
      if (isFixed(k)) { if (distSeg(lp[0], lp[1], new double[] { kx, ky }, tip(k))[0] < 10 * tol + 3) return new Object[] { "k", i }; }
      else if (isRopeSail(k) ? Math.hypot(lp[0] - kx, lp[1] - (ky - kh / 2)) < Math.max(16, kh / 2) : Math.abs(lp[0] - kx) < 9 * tol + 3 && lp[1] < ky + 8 && lp[1] > ky - kh - 6) return new Object[] { "k", i };
    }
    for (int i = 0; i < count("windows"); i++) { Map<String, Object> w = item("windows", i); if ((only == null || only.has("w", i)) && Math.hypot(lp[0] - n(w, "x"), lp[1] - n(w, "y")) <= Math.max(n(w, "w"), n(w, "h")) / 2 + 3) return new Object[] { "w", i }; }
    for (int i = 0; i < count("wstrips"); i++) { double[][] P = Js.pts(item("wstrips", i).get("pts")); if (only != null && !only.has("s", i)) continue; for (int k = 0; k + 1 < P.length; k++) if (segDist(lp[0], lp[1], P[k], P[k + 1]) <= 6 / Math.max(0.2, zoom)) return new Object[] { "s", i }; }
    for (int i = 0; i < count("rails"); i++) {
      Map<String, Object> r = item("rails", i); if ((only != null && !only.has("r", i)) || lp[0] < n(r, "x0") - 4 || lp[0] > n(r, "x1") + 4) continue;
      double[] t = topAt(clamp(lp[0], n(r, "x0"), n(r, "x1"))); if (t != null && lp[1] < t[0] + 3 && lp[1] > t[0] - n(r, "h") - n(r, "eh") - 6) return new Object[] { "r", i };
    }
    for (int i = count("bands") - 1; i >= 0; i--) {
      Map<String, Object> bd = item("bands", i); if (only != null && !only.has("n", i)) continue; double[] sp = bandSpan(bd);
      if (sp != null && lp[0] >= sp[0] && lp[0] <= sp[1] && Math.abs(lp[1] - bandYAt(bd, lp[0])) <= Dsg.bandHalfAt(td.bands.get(i), lp[0]) + 2 && inHull(lp[0], lp[1])) return new Object[] { "n", i };
    }
    for (int i = 0; i < count("ropes"); i++) { Map<String, Object> r = item("ropes", i); if ((only == null || only.has("o", i)) && distSeg(lp[0], lp[1], Js.pt(r.get("a")), Js.pt(r.get("b")))[0] < 5 * tol + 2) return new Object[] { "o", i }; }
    for (int i = count("paint") - 1; i >= 0; i--) if ((only == null || only.has("p", i)) && pointInPolyAny(ppts(i), lp[0], lp[1])) return new Object[] { "p", i };
    for (int i = count("blocks") - 1; i >= 0; i--) if ((only == null || only.has("b", i)) && pointInPolyAny(pts(i), lp[0], lp[1])) return new Object[] { "b", i };
    return null;
  }

  /** what is out of place in the CURRENT (synced) design: a move or copy is refused if it creates a NEW entry here */
  HashSet<String> msFlaws() {
    HashSet<String> f = new HashSet<>();
    for (int i = 0; i < count("mounts"); i++) {
      Map<String, Object> m = item("mounts", i);
      if (m.get("band") != null) { if (!inHull(n(m, "x"), n(m, "y"))) f.add("m" + i); }
      else { double[] t = topAt(n(m, "x")); if (t == null || Math.abs(t[0] - n(m, "y")) > 1.5) f.add("m" + i); }
    }
    for (int i = 0; i < count("windows"); i++) { Map<String, Object> w = item("windows", i); if (!inHull(n(w, "x"), n(w, "y"))) f.add("w" + i); }
    for (int i = 0; i < count("bands"); i++) {
      Map<String, Object> bd = item("bands", i); if (hullSpan(n(bd, "y", 0)) == null) f.add("n" + i);
      if (!b(bd, "dc") && !b(bd, "gs")) for (int j = 0; j < i; j++) { Map<String, Object> o = item("bands", j); if (!b(o, "dc") && !b(o, "gs") && Math.abs(n(o, "y") - n(bd, "y")) < (n(o, "t") + n(bd, "t")) / 2) f.add("nn" + i); }
    }
    for (int i = 0; i < count("rails"); i++) { Map<String, Object> r = item("rails", i); if (topAt(n(r, "x0")) == null || topAt(n(r, "x1")) == null) f.add("r" + i); }
    for (int i = 0; i < count("masts"); i++) {
      Map<String, Object> k = mast(i); if (isRopeSail(k)) continue;
      if (rg(k).equals("sprittop")) { Near sb = sparNear(n(k, "x", 0), n(k, "y", 0), -1); if (sb == null || sb.r[0] > 60) f.add("k" + i); continue; }
      double[] t = topAt(n(k, "x", 0)); if (t == null || Math.abs(t[0] - n(k, "y", 0)) > 1.5) f.add("k" + i);
    }
    try { if (!Dsg.mountProblem(d).isEmpty()) f.add("mountProblem"); } catch (RuntimeException e) { f.add("mountProblem"); }
    return f;
  }
  /** is the candidate acceptable compared to the base? blockIdx = blocks that moved / are new */
  String msWhy = "";
  boolean msLegal(Map<String, Object> cand, Map<String, Object> base, List<Integer> blockIdx) {
    msWhy = ""; HashSet<String> bf = with(base, this::msFlaws);
    return with(cand, () -> {
      if (!Dsg.validDesign(d)) { msWhy = "invalid"; if (DBG) System.out.println("msLegal: invalid"); return false; }
      for (int i : blockIdx) if (i >= count("blocks") || !okBlock(i, pts(i))) { if (DBG) System.out.println("msLegal: okBlock " + i); return false; }
      for (String k : msFlaws()) if (!bf.contains(k)) { msWhy = k; if (DBG) System.out.println("msLegal: new flaw " + k); return false; }
      return true;
    });
  }
  /** the design moved by (dx, dy): the candidate document, or null if impossible */
  Map<String, Object> msApply(String snap, MS sel, double dx, double dy) {
    Map<String, Object> cand = O(Js.parse(snap));
    return with(cand, () -> {
      // rope ends tied to moving masts follow them (found before anything moves)
      LinkedHashMap<String, double[]> mark = new LinkedHashMap<>(); HashMap<Integer, double[]> mastMove = new HashMap<>(); ArrayList<double[]> pre = new ArrayList<>();
      for (int i : sel.g("k")) for (double[] e : mastEnds(i)) pre.add(new double[] { i, e[0], e[1] });
      for (int i : sel.g("b")) { Map<String, Object> bl = blk(i); bl.put("pts", Js.ptsList(shift(pts(i), dx, dy))); }
      if (sel.g("b").size() == count("blocks") && count("blocks") > 0) shiftInterior(dx, dy);   // the whole hull moves: its inside goes with it
      for (int i : sel.g("p")) { Map<String, Object> p = item("paint", i); p.put("pts", Js.ptsList(shift(ppts(i), dx, dy))); }
      for (int i : sel.g("w")) { Map<String, Object> w = item("windows", i); w.put("x", n(w, "x") + dx); w.put("y", n(w, "y") + dy); }
      for (int i : sel.g("s")) { Map<String, Object> w = item("wstrips", i); w.put("pts", Js.ptsList(shift(Js.pts(w.get("pts")), dx, dy))); }
      for (int i : sel.g("r")) { Map<String, Object> r = item("rails", i); r.put("x0", n(r, "x0") + dx); r.put("x1", n(r, "x1") + dx); }
      for (int i : sel.g("n")) {
        Map<String, Object> bd = item("bands", i); bd.put("y", n(bd, "y") + dy - (n(bd, "rt", 0) != 0 ? Math.tan(n(bd, "rt", 0) * RAD) * dx : 0));
        if (n(bd, "x1", 0) > n(bd, "x0", 0)) { bd.put("x0", n(bd, "x0") + dx); bd.put("x1", n(bd, "x1") + dx); }
        if (bd.get("ea") != null) bd.put("ea", n(bd, "ea") + dx); if (bd.get("eb") != null) bd.put("eb", n(bd, "eb") + dx);
        for (String key : new String[] { "pts", "tp" }) if (bd.get(key) != null) { ArrayList<Object> l = new ArrayList<>(); for (double[] q : Js.pts(bd.get(key))) l.add(Js.pt(q[0] + dx, q[1])); bd.put(key, l); }
      }
      sync();
      for (int i : sel.g("k")) {
        Map<String, Object> k = mast(i); double ox = n(k, "x", 0), oy = n(k, "y", 0); k.put("x", ox + dx);
        if (isRopeSail(k) || rg(k).equals("sprittop")) k.put("y", oy + dy); else { double[] t = topAt(ox + dx); if (t == null) return null; k.put("y", t[0]); }
        mastMove.put(i, new double[] { n(k, "x", 0) - ox, n(k, "y", 0) - oy });
      }
      HashSet<Integer> mset = new HashSet<>(sel.g("m")); for (int i = 0; i < count("mounts"); i++) { Map<String, Object> m = item("mounts", i); if (m.get("band") != null && sel.g("n").contains((int) n(m, "band"))) mset.add(i); }
      sync();
      for (int i : mset) {
        Map<String, Object> m = item("mounts", i); m.put("x", n(m, "x") + dx);
        if (m.get("band") != null) { Map<String, Object> bd = item("bands", (int) n(m, "band")); if (bd == null) return null; m.put("y", bandYAt(bd, n(m, "x"))); }
        else { double[] t = topAt(n(m, "x")); if (t == null) return null; m.put("y", t[0]); }
      }
      for (double[] e : pre) { double[] mv = mastMove.get((int) e[0]); mark.put((int) e[1] + "." + (int) e[2], mv); }
      for (int i : sel.g("o")) { mark.put(i + ".0", new double[] { dx, dy }); mark.put(i + ".1", new double[] { dx, dy }); }
      for (Map.Entry<String, double[]> en : mark.entrySet()) { String[] kk = en.getKey().split("\\."); Map<String, Object> r = item("ropes", Integer.parseInt(kk[0])); if (r == null) continue; int e = Integer.parseInt(kk[1]); double[] p = rEnd(r, e); setEnd(r, e, p[0] + en.getValue()[0], p[1] + en.getValue()[1]); }
      return d;
    });
  }
  /** move everything of the interior editor by (dx, dy) */
  void shiftInterior(double dx, double dy) {
    for (String k : new String[] { "decks", "beams", "walls", "beds", "stairs", "batts", "rooms", "furn" }) for (int i = 0; i < count(k); i++) {
      Map<String, Object> m = item(k, i); if (m == null) continue;
      if (m.get("x0") != null) m.put("x0", n(m, "x0") + dx); if (m.get("x1") != null) m.put("x1", n(m, "x1") + dx);
      if (m.get("y0") != null) m.put("y0", n(m, "y0") + dy); if (m.get("y1") != null) m.put("y1", n(m, "y1") + dy);
      if (k.equals("decks") && m.get("y") != null) m.put("y", n(m, "y") + dy);
      if (k.equals("beds") || k.equals("furn")) { m.put("x", n(m, "x") + dx); m.put("y", n(m, "y") + dy); }
      for (String key : new String[] { "a", "b" }) if ((k.equals("beams") || k.equals("walls")) && m.get(key) != null) { double[] q = Js.pt(m.get(key)); m.put(key, Js.pt(q[0] + dx, q[1] + dy)); }
      for (String key : new String[] { "pts", "tp" }) if (m.get(key) != null) m.put(key, Js.ptsList(shift(Js.pts(m.get(key)), dx, dy)));
    }
  }
  static double[][] shift(double[][] P, double dx, double dy) { double[][] r = new double[P.length][]; for (int i = 0; i < r.length; i++) r[i] = new double[] { P[i][0] + dx, P[i][1] + dy }; return r; }
  Map<String, Object> msTry(String snap, MS sel, double dx, double dy) {
    Map<String, Object> cand = msApply(snap, sel, dx, dy); if (cand == null) return null;
    return msLegal(cand, O(Js.parse(snap)), sel.g("b")) ? cand : null;
  }
  /** full move, else slide along x, else along y */
  Map<String, Object> msMoveTo(String snap, MS sel, double dx, double dy) {
    double[][] tries = { { dx, dy }, { dx, 0 }, { 0, dy } };
    for (double[] t : tries) { if (t[0] == 0 && t[1] == 0 && (dx != 0 || dy != 0)) continue; Map<String, Object> c = msTry(snap, sel, t[0], t[1]); if (c != null) return c; }
    return null;
  }

  @Override public boolean multiPress(double[] lp, double mx) {
    boolean sh = in.shift;
    Object[] inSel = ms.count() > 0 && !sh ? msHit(lp, ms) : null;
    if (inSel != null) { startMove(lp); return true; }
    Object[] hit = msHit(lp, null);
    if (hit != null) {
      if (sh) ms.toggle((String) hit[0], (Integer) hit[1]); else { ms = new MS(); ms.g((String) hit[0]).add((Integer) hit[1]); startMove(lp); }
      infoKey = ""; return true;
    }
    Drag dr = new Drag(); dr.type = "mbox"; dr.x0 = lp[0]; dr.y0 = lp[1]; MD md = new MD(); md.x1 = lp[0]; md.y1 = lp[1]; md.add = sh; dr.extra = md; drag = dr; infoKey = ""; return true;
  }
  void startMove(double[] lp) { Drag dr = new Drag(); dr.type = "mmove"; dr.snap = snap(); dr.orig = dr.snap; MD md = new MD(); md.sel = ms.copy(); dr.extra = md; dr.x0 = lp[0]; dr.y0 = lp[1]; drag = dr; infoKey = ""; }
  @Override public void multiDrag(Drag dr, double[] lp) {
    MD md = (MD) dr.extra;
    if (dr.type.equals("mbox")) { md.x1 = lp[0]; md.y1 = lp[1]; return; }
    double dx = Math.round(lp[0] - dr.x0), dy = Math.round(lp[1] - dr.y0);
    if (!dr.moved && Math.hypot(dx, dy) * zoom < 3) return; dr.moved = true;
    Map<String, Object> c = msMoveTo(dr.snap, md.sel, dx, dy);
    if (c != null) { d = c; blocked = 0; sync(); } else blocked = 0.25;
  }
  @Override public void multiRelease(Drag dr) {
    MD md = (MD) dr.extra;
    if (dr.type.equals("mbox")) {
      boolean tiny = Math.hypot(md.x1 - dr.x0, md.y1 - dr.y0) * zoom < 4;
      if (tiny) { if (!md.add) ms = new MS(); }
      else { MS s = msInBox(dr.x0, dr.y0, md.x1, md.y1); if (md.add) { for (String k : MS_KINDS) for (int i : s.g(k)) if (!ms.has(k, i)) ms.g(k).add(i); } else ms = s; }
      infoKey = ""; return;
    }
    if (!snap().equals(dr.snap)) { pushUndo(dr.snap); refresh(true); }
    infoKey = "";
  }
  public void msNudge(double dx, double dy) {
    settleDrag(); if (ms.count() == 0) { flash("Nothing selected: drag a box with the Select multiple tool"); return; }
    String sn = snap(); Map<String, Object> c = msTry(sn, ms, dx, dy); if (c == null) { flash("Cannot move that way: something would end up overlapping or floating"); return; }
    pushUndo(sn); d = c; refresh(true);
  }
  @Override public void msSeedHook() { msSeed(); }
  /** the single selection of the current tool becomes the start of the multi-selection */
  void msSeed() {
    if (ms.count() > 0) return; MS s = new MS(); String t = tool;
    if ((t.equals("edit") || t.equals("struct") || t.equals("addv") || t.equals("delv")) && blk(sel) != null) s.g("b").add(sel);
    else if (t.equals("paint") && item("paint", psel) != null) s.g("p").add(psel);
    else if (t.equals("mount") && item("mounts", selMount) != null) s.g("m").add(selMount);
    else if (t.equals("win") && item("windows", win) != null) s.g("w").add(win);
    else if (t.equals("rail") && item("rails", rsel) != null) s.g("r").add(rsel);
    else if (t.equals("bands") && item("bands", band) != null) s.g("n").add(band);
    else if (isRigTool(t) && mast(selMast) != null) s.g("k").add(selMast);
    ms = s; if (!multiOn) { multiOn = true; infoKey = ""; }
  }
  public void msSelectAll() { MS s = new MS(); for (String k : MS_KINDS) for (int i = 0; i < msLen(k); i++) s.g(k).add(i); ms = s; infoKey = ""; }
  @Override public void msDelete() {
    if (ms.count() == 0) return;
    if (ms.g("b").size() >= count("blocks")) { flash("A ship needs at least one hull block: deselect one"); return; }
    pushUndo(snap());
    for (String k : new String[] { "m", "w", "s" }) { ArrayList<Integer> idx = new ArrayList<>(ms.g(k)); idx.sort(Collections.reverseOrder()); List<Object> l = list(k.equals("m") ? "mounts" : k.equals("s") ? "wstrips" : "windows"); for (int i : idx) if (i < l.size()) l.remove(i); }
    ArrayList<Integer> bi = new ArrayList<>(ms.g("n")); bi.sort(Collections.reverseOrder()); for (int i : bi) if (i < count("bands")) dropBand(i);
    for (String k : new String[] { "r", "p", "o", "k", "b" }) { ArrayList<Integer> idx = new ArrayList<>(ms.g(k)); idx.sort(Collections.reverseOrder()); List<Object> l = list(k.equals("r") ? "rails" : k.equals("p") ? "paint" : k.equals("o") ? "ropes" : k.equals("k") ? "masts" : "blocks"); for (int i : idx) if (i < l.size()) l.remove(i); }
    ms = new MS(); sel = -1; band = -1; refresh(true);
  }

  /** copy the group to a free spot; "" = done (d and ms updated), else the reason */
  public String msDuplicate() {
    if (ms.count() == 0) return "Select something first (Select multiple tool: drag a box)";
    String snap = snap(); MS sl = ms; double lx = 1e9, hx = -1e9, ly = 1e9, hy = -1e9;
    for (String k : MS_KINDS) for (int i : sl.g(k)) { double[][] P = k.equals("b") ? pts(i) : k.equals("p") ? ppts(i) : msAnchors(k, i); for (double[] p : P) { lx = Math.min(lx, p[0]); hx = Math.max(hx, p[0]); ly = Math.min(ly, p[1]); hy = Math.max(hy, p[1]); } }
    double W = Math.max(8, hx - lx) + 4, H = Math.max(8, hy - ly) + 4; ArrayList<double[]> offs = new ArrayList<>(); offs.add(new double[] { W, 0 }); offs.add(new double[] { -W, 0 }); offs.add(new double[] { 0, -H }); offs.add(new double[] { 0, H });
    ArrayList<double[]> sp = new ArrayList<>(); for (int ox = -160; ox <= 160; ox += 8) for (int oy = -120; oy <= 120; oy += 8) if (Math.abs(ox) + Math.abs(oy) >= 8) sp.add(new double[] { ox, oy });
    sp.sort((p, q) -> Double.compare(Math.hypot(p[0], p[1]), Math.hypot(q[0], q[1]))); offs.addAll(sp);
    Map<String, Object> base0 = O(Js.parse(snap)); int bad0 = with(base0, () -> badness(d));
    for (double[] of : offs) {
      final double ox = of[0], oy = of[1]; Map<String, Object> base = O(Js.parse(snap)), cand = O(Js.parse(snap)); final int[] n0 = new int[MS_KINDS.length]; final ArrayList<Integer> nb = new ArrayList<>(); final MS[] ns = { null };
      boolean ok = with(cand, () -> {
        for (int q = 0; q < MS_KINDS.length; q++) n0[q] = msLen(MS_KINDS[q]);
        for (int i : sl.g("b")) { Map<String, Object> c = O(Js.clone(O(base.get("blocks") instanceof List ? L(base.get("blocks")).get(i) : null))); c.put("pts", Js.ptsList(shift(Js.pts(c.get("pts")), ox, oy))); nb.add(count("blocks")); blocks().add(c); }
        for (int i : sl.g("p")) { Map<String, Object> c = O(Js.clone(L(base.get("paint")).get(i))); c.put("pts", Js.ptsList(shift(Js.pts(c.get("pts")), ox, oy))); list("paint").add(c); }
        for (int i : sl.g("s")) { Map<String, Object> c = O(Js.clone(L(base.get("wstrips")).get(i))); c.put("pts", Js.ptsList(shift(Js.pts(c.get("pts")), ox, oy))); list("wstrips").add(c); }
        for (int i : sl.g("w")) { Map<String, Object> c = O(Js.clone(L(base.get("windows")).get(i))); c.put("x", n(c, "x") + ox); c.put("y", n(c, "y") + oy); list("windows").add(c); }
        for (int i : sl.g("r")) { Map<String, Object> c = O(Js.clone(L(base.get("rails")).get(i))); c.put("x0", n(c, "x0") + ox); c.put("x1", n(c, "x1") + ox); list("rails").add(c); }
        HashMap<Integer, Integer> bmap = new HashMap<>();
        for (int i : sl.g("n")) {
          Map<String, Object> c = O(Js.clone(L(base.get("bands")).get(i))); c.put("y", n(c, "y") + oy - (n(c, "rt", 0) != 0 ? Math.tan(n(c, "rt", 0) * RAD) * ox : 0));
          if (n(c, "x1", 0) > n(c, "x0", 0)) { c.put("x0", n(c, "x0") + ox); c.put("x1", n(c, "x1") + ox); } if (c.get("ea") != null) c.put("ea", n(c, "ea") + ox); if (c.get("eb") != null) c.put("eb", n(c, "eb") + ox);
          for (String key : new String[] { "pts", "tp" }) if (c.get(key) != null) { ArrayList<Object> l = new ArrayList<>(); for (double[] q : Js.pts(c.get(key))) l.add(Js.pt(q[0] + ox, q[1])); c.put(key, l); }
          if (c.get("par") != null) { Integer np = bmap.get((int) n(c, "par")); if (np != null) c.put("par", (double) np); else { c.remove("par"); c.remove("ps"); c.remove("pg"); } }
          bmap.put(i, count("bands")); list("bands").add(c);
        }
        sync();
        for (int i : sl.g("k")) {
          Map<String, Object> c = O(Js.clone(L(base.get("masts")).get(i))); c.put("x", n(c, "x", 0) + ox);
          if (isRopeSail(c) || rg(c).equals("sprittop")) c.put("y", n(c, "y", 0) + oy); else { double[] t = topAt(n(c, "x", 0)); if (t == null) return false; c.put("y", t[0]); }
          list("masts").add(c);
        }
        ArrayList<Integer> mi = new ArrayList<>(); List<Object> bm = L(base.get("mounts")); for (int i = 0; i < bm.size(); i++) { Map<String, Object> m = O(bm.get(i)); if (sl.g("m").contains(i) || (m.get("band") != null && sl.g("n").contains((int) n(m, "band")))) mi.add(i); }
        sync();
        for (int i : mi) {
          Map<String, Object> c = O(Js.clone(bm.get(i))); c.put("x", n(c, "x") + ox);
          if (c.get("band") != null && bmap.containsKey((int) n(c, "band"))) c.put("band", (double) bmap.get((int) n(c, "band")));
          if (c.get("band") != null) { Map<String, Object> bd = item("bands", (int) n(c, "band")); if (bd == null) return false; c.put("y", bandYAt(bd, n(c, "x"))); } else { double[] t = topAt(n(c, "x")); if (t == null) return false; c.put("y", t[0]); }
          list("mounts").add(c);
        }
        List<Object> br = L(base.get("ropes")); for (int i : sl.g("o")) { Map<String, Object> c = O(Js.clone(br.get(i))); double[] a = Js.pt(c.get("a")), bb = Js.pt(c.get("b")); setEnd(c, 0, a[0] + ox, a[1] + oy); setEnd(c, 1, bb[0] + ox, bb[1] + oy); list("ropes").add(c); }
        sync();
        if (!nb.isEmpty()) { boolean touch = false; for (int j : nb) for (int q = 0; q < count("blocks"); q++) if (!nb.contains(q) && partsGap(pts(j), pts(q)) <= 3) touch = true; if (!touch) return false; }
        { Sea.Att ai = Sea.attachInfo(d); ArrayList<Object> keep = new ArrayList<>(); List<Object> rl = list("ropes"); for (int q = 0; q < rl.size(); q++) if (q < n0[6] || (q < ai.ropes.length && ai.ropes[q])) keep.add(rl.get(q)); d.put("ropes", keep); sync(); }
        if (badness(d) > bad0) return false;
        MS m2 = new MS(); for (int q = 0; q < MS_KINDS.length; q++) for (int i = n0[q]; i < msLen(MS_KINDS[q]); i++) m2.g(MS_KINDS[q]).add(i); ns[0] = m2; return true;
      });
      if (!ok) continue;
      if (!msLegal(cand, base, nb)) continue;
      d = cand; ms = ns[0]; sync(); return "";
    }
    return "No room for another copy of that group";
  }

  /** mirror the selection left-right ("h") or up-down ("v") about its middle */
  public void flipSelected(String axis) {
    settleDrag(); boolean had = ms.count() > 0; if (!had) msSeed(); MS sl = ms; boolean wasMulti = multiOn;
    Runnable restore = () -> { if (!had && !isMulti()) ms = new MS(); infoKey = ""; };
    if (!had && !wasMulti) multiOn = false;
    if (sl.count() == 0) { restore.run(); flash("Select a hull block, structure, paint block or band first (or several with Select multiple)"); return; }
    boolean hz = !axis.equals("v");
    if (!hz && (!sl.g("m").isEmpty() || !sl.g("r").isEmpty() || !sl.g("k").isEmpty() || !sl.g("o").isEmpty())) { restore.run(); flash("Up-down flip only works on hull, structures, paint, windows and bands (deselect cannons, balustrades, masts and ropes)"); return; }
    double lo = 1e9, hi = -1e9;
    for (String k : MS_KINDS) for (int i : sl.g(k)) { double[][] P = k.equals("b") ? pts(i) : k.equals("p") ? ppts(i) : msAnchors(k, i); for (double[] p : P) { double v = p[hz ? 0 : 1]; lo = Math.min(lo, v); hi = Math.max(hi, v); } }
    final double c2 = Math.round(lo + hi); String snap = snap(); Map<String, Object> base = O(Js.parse(snap)), cand = O(Js.parse(snap));
    java.util.function.DoubleUnaryOperator f = v -> c2 - v;
    String err = with(cand, () -> {
      for (int i : sl.g("b")) { double[][] P = pts(i), Q = new double[P.length][]; for (int j = 0; j < P.length; j++) Q[j] = hz ? new double[] { f.applyAsDouble(P[j][0]), P[j][1] } : new double[] { P[j][0], f.applyAsDouble(P[j][1]) }; blk(i).put("pts", Js.ptsList(normalizePoly(Q))); }
      for (int i : sl.g("p")) { double[][] P = ppts(i), Q = new double[P.length][]; for (int j = 0; j < P.length; j++) Q[j] = hz ? new double[] { f.applyAsDouble(P[j][0]), P[j][1] } : new double[] { P[j][0], f.applyAsDouble(P[j][1]) }; item("paint", i).put("pts", Js.ptsList(normalizePoly(Q))); }
      for (int i : sl.g("s")) { Map<String, Object> w = item("wstrips", i); double[][] P = Js.pts(w.get("pts")), Q = new double[P.length][]; for (int j = 0; j < P.length; j++) Q[j] = hz ? new double[] { f.applyAsDouble(P[j][0]), P[j][1] } : new double[] { P[j][0], f.applyAsDouble(P[j][1]) }; w.put("pts", Js.ptsList(Q)); if (hz) w.put("fl", !b(w, "fl")); }
      for (int i : sl.g("w")) { Map<String, Object> w = item("windows", i); if (hz) { w.put("x", f.applyAsDouble(n(w, "x"))); w.put("fl", !b(w, "fl")); if (w.get("a") != null) w.put("a", -n(w, "a")); } else w.put("y", f.applyAsDouble(n(w, "y"))); }
      for (int i : sl.g("r")) {
        Map<String, Object> r = item("rails", i); double a = f.applyAsDouble(n(r, "x1")), bb = f.applyAsDouble(n(r, "x0")); r.put("x0", a); r.put("x1", bb);
        if (n(r, "mode", 0) == 2) r.put("mode", 3.0); else if (n(r, "mode", 0) == 3) r.put("mode", 2.0);
        Object l0 = r.get("lk0"), l1 = r.get("lk1"); r.remove("lk0"); r.remove("lk1"); if (l1 != null) r.put("lk0", l1); if (l0 != null) r.put("lk1", l0);
        if (r.get("eh2") != null) { Object e = r.get("eh"); r.put("eh", r.get("eh2")); r.put("eh2", e); }
      }
      for (int i : sl.g("n")) {
        Map<String, Object> bd = item("bands", i);
        if (hz) {
          if (n(bd, "rt", 0) != 0) { bd.put("y", Math.round((n(bd, "y") + Math.tan(n(bd, "rt", 0) * RAD) * c2) * 10) / 10.0); bd.put("rt", -n(bd, "rt", 0)); }
          if (bd.get("cf") != null || bd.get("cv") != null) { Object sv = bd.get("cv"), fv = bd.get("cf"); if (fv != null) { bd.put("cv", fv); if (sv != null) bd.put("cf", sv); else bd.remove("cf"); } }
          if (n(bd, "x1", 0) > n(bd, "x0", 0)) { double a = f.applyAsDouble(n(bd, "x1")), bb = f.applyAsDouble(n(bd, "x0")); bd.put("x0", a); bd.put("x1", bb); }
          if (bd.get("ea") != null || bd.get("eb") != null) { Object a = bd.get("eb") == null ? null : (Object) f.applyAsDouble(n(bd, "eb")), bb = bd.get("ea") == null ? null : (Object) f.applyAsDouble(n(bd, "ea")); bd.remove("ea"); bd.remove("eb"); if (a != null) bd.put("ea", a); if (bb != null) bd.put("eb", bb); }
          for (String key : new String[] { "pts", "tp" }) if (bd.get(key) != null) { double[][] P = Js.pts(bd.get(key)); ArrayList<Object> l = new ArrayList<>(); for (int j = P.length - 1; j >= 0; j--) l.add(Js.pt(f.applyAsDouble(P[j][0]), P[j][1])); bd.put(key, l); }
          if (bd.get("tf") != null || bd.get("tv") != null) { Object s2 = bd.get("tv"), f2 = bd.get("tf"); if (f2 != null) { bd.put("tv", f2); if (s2 != null) bd.put("tf", s2); else bd.remove("tf"); } }
        } else {
          bd.put("y", f.applyAsDouble(n(bd, "y"))); if (n(bd, "rt", 0) != 0) bd.put("rt", -n(bd, "rt", 0)); if (n(bd, "cv", 0) != 0) bd.put("cv", -n(bd, "cv", 0)); if (n(bd, "cf", 0) != 0) bd.put("cf", -n(bd, "cf", 0));
          if (bd.get("pts") != null) { ArrayList<Object> l = new ArrayList<>(); for (double[] q : Js.pts(bd.get("pts"))) l.add(Js.pt(q[0], -q[1])); bd.put("pts", l); }
        }
      }
      sync();
      HashSet<Integer> mset = new HashSet<>(sl.g("m")); for (int i = 0; i < count("mounts"); i++) { Map<String, Object> m = item("mounts", i); if (m.get("band") != null && sl.g("n").contains((int) n(m, "band"))) mset.add(i); }
      for (int i : mset) {
        Map<String, Object> m = item("mounts", i); if (hz) m.put("x", f.applyAsDouble(n(m, "x")));
        if (m.get("band") != null) { Map<String, Object> bd = item("bands", (int) n(m, "band")); if (bd == null) return "Cannot flip that"; m.put("y", bandYAt(bd, n(m, "x"))); }
        else { double[] t = topAt(n(m, "x")); if (t == null) return "Cannot flip: a cannon would end up off the deck"; m.put("y", t[0]); }
      }
      for (int i : sl.g("k")) {
        Map<String, Object> k = mast(i); k.put("x", f.applyAsDouble(n(k, "x", 0)));
        if (!(isRopeSail(k) || rg(k).equals("sprittop"))) { double[] t = topAt(n(k, "x", 0)); if (t == null) return "Cannot flip: a mast would end up off the deck"; k.put("y", t[0]); }
      }
      for (int i : sl.g("o")) { Map<String, Object> r = item("ropes", i); double[] a = rEnd(r, 0), bb = rEnd(r, 1); setEnd(r, 0, f.applyAsDouble(a[0]), a[1]); setEnd(r, 1, f.applyAsDouble(bb[0]), bb[1]); }
      sync(); return "";
    });
    if (!err.isEmpty()) { restore.run(); flash(err); return; }
    if (!msLegal(cand, base, sl.g("b"))) { restore.run(); flash("Cannot flip that here: something would overlap or float (select the cannons / masts on it too, or use Select multiple)"); return; }
    pushUndo(snap); d = cand; refresh(true); restore.run(); flash(hz ? "Flipped left-right" : "Flipped up-down");
  }

  /** resize everything selected together (about the middle of the selection): hull, structures, paint, windows, balustrades, bands, masts, ropes and the places of the cannons */
  public void scaleSelected(double fac) {
    settleDrag(); boolean had = ms.count() > 0; if (!had) msSeed(); MS sl = ms; boolean wasMulti = multiOn;
    Runnable restore = () -> { if (!had && !isMulti()) ms = new MS(); infoKey = ""; };
    if (!had && !wasMulti) multiOn = false;
    if (sl.count() == 0) { restore.run(); flash("Select something first (or use Select multiple)"); return; }
    if (fac < 0.2 || fac > 5) { restore.run(); flash("Scale between 0.2 and 5"); return; }
    double lx = 1e9, hx = -1e9, ly = 1e9, hy = -1e9;
    for (String k : MS_KINDS) for (int i : sl.g(k)) { double[][] P = k.equals("b") ? pts(i) : k.equals("p") ? ppts(i) : msAnchors(k, i); for (double[] p : P) { lx = Math.min(lx, p[0]); hx = Math.max(hx, p[0]); ly = Math.min(ly, p[1]); hy = Math.max(hy, p[1]); } }
    final double cx = Math.round((lx + hx) / 2), cy = Math.round((ly + hy) / 2), f = fac; String snap = snap(); Map<String, Object> base = O(Js.parse(snap)), cand = O(Js.parse(snap));
    java.util.function.DoubleUnaryOperator X = v -> Math.round((cx + (v - cx) * f) * 10) / 10.0, Y = v -> Math.round((cy + (v - cy) * f) * 10) / 10.0, Z = v -> Math.round(v * f * 10) / 10.0;
    String err = with(cand, () -> {
      for (int i : sl.g("b")) { double[][] P = pts(i), Q = new double[P.length][]; for (int j = 0; j < P.length; j++) Q[j] = new double[] { X.applyAsDouble(P[j][0]), Y.applyAsDouble(P[j][1]) }; blk(i).put("pts", Js.ptsList(normalizePoly(Q))); }
      for (int i : sl.g("p")) { double[][] P = ppts(i), Q = new double[P.length][]; for (int j = 0; j < P.length; j++) Q[j] = new double[] { X.applyAsDouble(P[j][0]), Y.applyAsDouble(P[j][1]) }; item("paint", i).put("pts", Js.ptsList(normalizePoly(Q))); }
      for (int i : sl.g("s")) { Map<String, Object> w = item("wstrips", i); double[][] P = Js.pts(w.get("pts")), Q = new double[P.length][]; for (int j = 0; j < P.length; j++) Q[j] = new double[] { X.applyAsDouble(P[j][0]), Y.applyAsDouble(P[j][1]) }; w.put("pts", Js.ptsList(Q)); w.put("w", Math.max(2, Z.applyAsDouble(n(w, "w", 12)))); w.put("h", Math.max(2, Z.applyAsDouble(n(w, "h", 20)))); if (w.get("gap") != null) w.put("gap", Math.max(0, Z.applyAsDouble(n(w, "gap", 4)))); }
      for (int i : sl.g("w")) { Map<String, Object> w = item("windows", i); w.put("x", X.applyAsDouble(n(w, "x"))); w.put("y", Y.applyAsDouble(n(w, "y"))); w.put("w", Math.max(2, Z.applyAsDouble(n(w, "w", 12)))); w.put("h", Math.max(2, Z.applyAsDouble(n(w, "h", 20)))); }
      for (int i : sl.g("r")) { Map<String, Object> r = item("rails", i); r.put("x0", X.applyAsDouble(n(r, "x0"))); r.put("x1", X.applyAsDouble(n(r, "x1"))); for (String key : new String[] { "h", "sp", "eh", "eh2" }) if (r.get(key) != null) r.put(key, Math.max(1, Z.applyAsDouble(n(r, key, 1)))); }
      for (int i : sl.g("n")) {
        Map<String, Object> bd = item("bands", i); double T = Math.tan(n(bd, "rt", 0) * RAD);
        bd.put("y", Math.round((f * n(bd, "y") + (1 - f) * (cy - T * cx)) * 10) / 10.0); bd.put("t", Math.max(2, Z.applyAsDouble(n(bd, "t", 10))));
        for (String key : new String[] { "x0", "x1", "ea", "eb" }) if (bd.get(key) != null) bd.put(key, X.applyAsDouble(n(bd, key)));
        for (String key : new String[] { "cv", "cf" }) if (bd.get(key) != null) bd.put(key, Z.applyAsDouble(n(bd, key)));
        for (String key : new String[] { "pts", "tp" }) if (bd.get(key) != null) { ArrayList<Object> l = new ArrayList<>(); for (double[] q : Js.pts(bd.get(key))) l.add(Js.pt(X.applyAsDouble(q[0]), Z.applyAsDouble(q[1]))); bd.put(key, l); }
      }
      sync();
      HashSet<Integer> mset = new HashSet<>(sl.g("m")); for (int i = 0; i < count("mounts"); i++) { Map<String, Object> m = item("mounts", i); if (m.get("band") != null && sl.g("n").contains((int) n(m, "band"))) mset.add(i); }
      for (int i : mset) {
        Map<String, Object> m = item("mounts", i); m.put("x", X.applyAsDouble(n(m, "x")));
        if (m.get("band") != null) { Map<String, Object> bd = item("bands", (int) n(m, "band")); if (bd == null) return "Cannot scale that"; m.put("y", bandYAt(bd, n(m, "x"))); }
        else { double[] t = topAt(n(m, "x")); if (t == null) return "Cannot scale: a cannon would end up off the deck"; m.put("y", t[0]); }
      }
      for (int i : sl.g("k")) {
        Map<String, Object> k = mast(i); k.put("x", X.applyAsDouble(n(k, "x", 0))); if (k.get("h") != null) k.put("h", Z.applyAsDouble(n(k, "h", 0))); if (k.get("pw") != null) k.put("pw", Math.max(2, Z.applyAsDouble(n(k, "pw", 6))));
        if (isRopeSail(k) || rg(k).equals("sprittop")) k.put("y", Y.applyAsDouble(n(k, "y", 0))); else { double[] t = topAt(n(k, "x", 0)); if (t == null) return "Cannot scale: a mast would end up off the deck"; k.put("y", t[0]); }
      }
      if (sl.g("b").size() == count("blocks") && count("blocks") > 0) {     // the whole hull: the inside (decks, beams, batteries) goes with it
        for (int i = 0; i < count("decks"); i++) { Map<String, Object> dk = item("decks", i); for (String key : new String[] { "x0", "x1" }) if (dk.get(key) != null) dk.put(key, X.applyAsDouble(n(dk, key))); if (dk.get("y") != null) dk.put("y", Y.applyAsDouble(n(dk, "y"))); for (String key : new String[] { "t", "w" }) if (dk.get(key) != null) dk.put(key, Math.max(1, Z.applyAsDouble(n(dk, key)))); if (dk.get("pts") != null) { ArrayList<Object> l = new ArrayList<>(); for (double[] q : Js.pts(dk.get("pts"))) l.add(Js.pt(X.applyAsDouble(q[0]), Z.applyAsDouble(q[1]))); dk.put("pts", l); } }
        for (int i = 0; i < count("beams"); i++) { Map<String, Object> bm = item("beams", i); for (String key : new String[] { "a", "b" }) if (bm.get(key) != null) { double[] q = Js.pt(bm.get(key)); bm.put(key, Js.pt(X.applyAsDouble(q[0]), Y.applyAsDouble(q[1]))); } for (String key : new String[] { "t", "w" }) if (bm.get(key) != null) bm.put(key, Math.max(1, Z.applyAsDouble(n(bm, key)))); }
        for (int i = 0; i < count("batts"); i++) { Map<String, Object> bt = item("batts", i); for (String key : new String[] { "x0", "x1" }) if (bt.get(key) != null) bt.put(key, X.applyAsDouble(n(bt, key))); for (String key : new String[] { "y0", "y1" }) if (bt.get(key) != null) bt.put(key, Y.applyAsDouble(n(bt, key))); }
      }
      for (int i : sl.g("o")) { Map<String, Object> r = item("ropes", i); double[] a = rEnd(r, 0), bb = rEnd(r, 1); setEnd(r, 0, X.applyAsDouble(a[0]), Y.applyAsDouble(a[1])); setEnd(r, 1, X.applyAsDouble(bb[0]), Y.applyAsDouble(bb[1])); if (r.get("w") != null) r.put("w", Math.max(1, Z.applyAsDouble(n(r, "w", 1)))); }
      sync(); return "";
    });
    if (!err.isEmpty()) { restore.run(); flash(err); return; }
    if (!msLegal(cand, base, sl.g("b"))) { restore.run(); flash(msWhy.equals("invalid") ? "Cannot scale that: the result would break a size limit of the game (a smaller step may fit)" : msWhy.startsWith("mount") ? "Cannot scale that here: the cannons would overlap or leave the deck (cannons keep their size)" : "Cannot scale that here: something would overlap or float (select what touches it too, or use Select all)"); return; }
    pushUndo(snap); d = cand; refresh(true); restore.run(); flash(String.format(Locale.ROOT, "Scaled to %.0f%%", f * 100));
  }

  // ---- panel and overlay
  @Override public void multiButtons(Yui y) {
    int g = y.grid(new String[] { "Select all", "Clear selection" }, 2, -1); if (g == 0) msSelectAll(); if (g == 1) { ms = new MS(); infoKey = ""; }
    if (y.btn("DUPLICATE group (D)", Yui.GREEN, false)) duplicateSelected();
    if (y.btn("Delete group (Del)", Yui.RED, false)) msDelete();
    if (tool.equals("multi")) { y.head("NUDGE 1 px"); int ng = y.grid(new String[] { "Left", "Right", "Up", "Down" }, 4, -1); if (ng == 0) msNudge(-1, 0); if (ng == 1) msNudge(1, 0); if (ng == 2) msNudge(0, -1); if (ng == 3) msNudge(0, 1); }
  }
  @Override public void drawMulti(Gfx.Tf tf) {
    double[] col = blocked > 0 ? new double[] { 255, 90, 70 } : new double[] { 90, 230, 255 };
    for (int i : ms.g("b")) if (i < count("blocks")) { double[][] P = pts(i); for (int j = 0; j < P.length; j++) { double[] q = P[(j + 1) % P.length]; ln(P[j][0], P[j][1], q[0], q[1], 3, col, 255, tf); } }
    for (int i : ms.g("p")) if (i < count("paint")) { double[][] P = ppts(i); for (int j = 0; j < P.length; j++) { double[] q = P[(j + 1) % P.length]; ln(P[j][0], P[j][1], q[0], q[1], 2.5, col, 255, tf); } }
    for (String k : new String[] { "m", "w", "r", "k", "o", "n", "s" }) for (int i : ms.g(k)) {
      if (i >= msLen(k)) continue;
      for (double[] a : msAnchors(k, i)) { double[] q = dtf(a[0], a[1]); ring(q[0], q[1], 8, new double[] { 20, 30, 40 }, 255); ring(q[0], q[1], 6, col, 255); }
      if (k.equals("n") && i < td.bands.size()) { Band bd = td.bands.get(i); double[] sp = bandSpan(item("bands", i)); if (sp != null) for (int sg = -1; sg <= 1; sg += 2) for (double x = sp[0]; x < sp[1]; x += 4) { double x2 = Math.min(x + 4, sp[1]); ln(x, Bands.yAt(bd, x) + sg * Dsg.bandHalfAt(bd, x), x2, Bands.yAt(bd, x2) + sg * Dsg.bandHalfAt(bd, x2), 2.5, col, 255, tf); } }
      if (k.equals("o")) { double[] a = dtf(rEnd(item("ropes", i), 0)[0], rEnd(item("ropes", i), 0)[1]), bb = dtf(rEnd(item("ropes", i), 1)[0], rEnd(item("ropes", i), 1)[1]); ln(a[0], a[1], bb[0], bb[1], 3, col, 200, null); }
      if (k.equals("w") && i < td.windows.size()) { Design.Win w = td.windows.get(i); outline(GfxShip.windowPoly(w.x, w.y, w.w, w.h, (int) w.s, 3), 2, col, 255, tf); }
    }
    Drag dr = drag;
    if (dr != null && dr.type.equals("mbox")) {
      MD md = (MD) dr.extra; double[] a = dtf(dr.x0, dr.y0), bb = dtf(md.x1, md.y1); double[][] pts = { { a[0], a[1] }, { bb[0], a[1] }, { bb[0], bb[1] }, { a[0], bb[1] } };
      Gfx.poly(ui.rects, pts, new double[] { 90, 230, 255 }, 40, null); for (int j = 0; j < 4; j++) { double[] q = pts[(j + 1) % 4]; ln(pts[j][0], pts[j][1], q[0], q[1], 1.5, new double[] { 90, 230, 255 }, 255, null); }
    }
  }
}
