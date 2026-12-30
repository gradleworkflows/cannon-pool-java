package cp.yard;

import static cp.Data.*;
import static cp.Geo.*;
import static cp.yard.Js.*;

import cp.*;
import java.util.*;

/** The left panels of the rigging tools (js: dock.js 1700-1910) and the rigging lines of the info panel. */
public abstract class YardRigPanel extends YardRigTools {
  String slSnap;
  /** do this to the selected mast (one undo step) */
  void withMast(Op fn) { Map<String, Object> k = mast(selMast); if (k == null) { flash("Select one first (click it on the ship)"); return; } pushUndo(snap()); fn.run(k, d); refresh(true); }
  void withSail(java.util.function.BiConsumer<Map<String, Object>, Integer> fn) {
    withMast((k, dd) -> { int ns = Sails.nSails(tm(k)); if (ns == 0) { flash("A bare bowsprit has no sail"); return; } fn.accept(k, Math.min(selSail, ns - 1)); });
  }
  boolean slides(Map<String, Object> k) { return mastOk(k) || rg(k).equals("sprittop"); }
  static String shortName(String r) { return rigName(r).replace(" rig", "").replace(" sail", ""); }

  /** a slider that sets a sail / crosstree position exactly; one undo step per drag */
  interface PosGet { double get(Map<String, Object> k, int si); }
  interface PosSet { void set(int mi, int si, Map<String, Object> k, double v); }
  void posSlider(Yui y, String id, String label, double lo, double hi, double step, double cur, PosSet set) {
    Map<String, Object> k = mast(selMast); if (k == null) return; int ns = Sails.nSails(tm(k)); int si = Math.min(selSail, Math.max(0, ns - 1));
    y.label(label, Yui.HEAD);
    double v = y.slider(id, null, clamp(cur, lo, hi), lo, hi, step, "%.1f px");
    if (y.sliderStarted) slSnap = snap();
    if (y.sliderChanged) { set.set(selMast, si, k, v); refresh(false); infoKey = ""; }
    if (y.sliderEnded && slSnap != null) { String after = snap(); if (!after.equals(slSnap)) { pushUndo(slSnap); } slSnap = null; refresh(true); }
  }
  void sailColour(Yui y) {
    Map<String, Object> k = mast(selMast); if (k == null || Sails.nSails(tm(k)) == 0) return; int si = Math.min(selSail, Sails.nSails(tm(k)) - 1);
    y.head("SAIL COLOUR (selected sail)");
    { String dw = YardProfile.cur.dyeWhy(); if (dw != null) { y.hint(dw, Yui.HINT, 10.5); return; } }
    List<Object> sct = L(k.get("sct")); Object co = sct != null && si < sct.size() ? sct.get(si) : null; double[] c = co != null ? Js.pt3(co) : null;
    y.swatch(c, c != null ? "colour rgb(" + (int) c[0] + "," + (int) c[1] + "," + (int) c[2] + ")" : "colour: natural cloth");
    double[] cur = c != null ? c.clone() : new double[] { 255, 255, 255 }; String[] nm = { "R", "G", "B" };
    for (int i = 0; i < 3; i++) {
      double nv = y.slider("sct" + i, nm[i], cur[i], 0, 255, 1, "%.0f");
      if (y.sliderStarted) slSnap = snap();
      if (y.sliderChanged) { cur[i] = nv; fill(k, "sct", si, null); setAt(k, "sct", si, Js.tint(cur)); infoKey = ""; }
      if (y.sliderEnded && slSnap != null) { String after = snap(); if (!after.equals(slSnap)) { String keep = after; pushUndo(slSnap); } slSnap = null; refresh(true); }
    }
    List<Object> swh = L(k.get("swh")); double w0 = swh != null && si < swh.size() ? n(swh.get(si), 0) : 0;
    double wv = y.slider("swh", "Whiter", Math.round(w0 * 100), 0, 100, 1, "%.0f");
    if (y.sliderStarted) slSnap = snap();
    if (y.sliderChanged) { fill(k, "swh", si, null); setAt(k, "swh", si, wv / 100 != 0 ? (Object) (wv / 100) : null); boolean any = false; for (Object o : L(k.get("swh"))) if (o != null) any = true; if (!any) k.remove("swh"); infoKey = ""; }
    if (y.sliderEnded && slSnap != null) { String after = snap(); if (!after.equals(slSnap)) pushUndo(slSnap); slSnap = null; refresh(true); }
    List<Object> stx = L(k.get("stx")); int t0 = stx != null && si < stx.size() ? (int) n(stx.get(si), 0) : 0;
    if (y.btn("Cloth texture: " + (t0 <= 0 ? "by the sail's shape" : "weave " + t0) + "  (click: next)")) { pushUndo(snap()); int nt = (t0 + 1) % 4; fill(k, "stx", si, null); setAt(k, "stx", si, nt == 0 ? null : (Object) (double) nt); boolean any = false; for (Object o : L(k.get("stx"))) if (o != null) any = true; if (!any) k.remove("stx"); infoKey = ""; refresh(true); }
    if (y.btn("Reset sail colour")) withMast((kk, dd) -> {
      List<Object> a = L(kk.get("sct")); if (a != null && si < a.size()) { a.set(si, null); boolean any = false; for (Object o : a) if (o != null) any = true; if (!any) kk.remove("sct"); }
      List<Object> c2 = L(kk.get("stx")); if (c2 != null && si < c2.size()) { c2.set(si, null); boolean any = false; for (Object o : c2) if (o != null) any = true; if (!any) kk.remove("stx"); }
      List<Object> b = L(kk.get("swh")); if (b != null && si < b.size()) { b.set(si, null); boolean any = false; for (Object o : b) if (o != null) any = true; if (!any) kk.remove("swh"); } });
  }
  void sailTuning(Yui y, boolean mastTool, boolean special) {
    Map<String, Object> k0 = mast(selMast); if (k0 == null) return; Mast tk = tm(k0); int ns = Sails.nSails(tk); int si = Math.min(selSail, Math.max(0, ns - 1));
    sailColour(y);
    if (mastTool) {
      y.head("SAIL TYPE (selected sail, yellow mark)");
      if (y.btn("OPEN THE SAIL WIKI (all sail types)", new double[] { 150, 62, 30 }, false)) sailWikiOn = true;
      ArrayList<String> labs = new ArrayList<>(); labs.add("Rig's own shape"); for (String c : CUST_LIST) labs.add("Sail: " + custName(c)); labs.add("Straighten edges"); labs.add("Flip shape (fore / aft)"); labs.add("Spars: back to top yard");
      int g = y.grid(labs.toArray(new String[0]), 2, -1);
      if (g >= 0) {
        if (isFixed(k0)) flash("Shapes work on mast sails (square / lateen / gaff)");
        else if (ns == 0) flash("A bare bowsprit has no sail");
        else {
          boolean cu = Sails.hasCust(tk, si);
          if (g == 0) { if (!cu) flash("This sail already has the rig's own shape"); else { pushUndo(snap()); custSet(selMast, si, null); sedit = 0; refresh(true); } }
          else if (g <= CUST_LIST.length) { pushUndo(snap()); custSet(selMast, si, custPreset(CUST_LIST[g - 1], rg(k0))); refresh(true); }
          else if (!cu) flash("Pick a shape first");
          else {
            Map<String, Object> c = O(L(k0.get("cs")).get(si)), c2 = O(Js.clone(c)); List<Object> v = L(c.get("v")); int nv = v.size(); pushUndo(snap());
            if (g == CUST_LIST.length + 1) { ArrayList<Object> z = new ArrayList<>(); for (int i = 0; i < nv; i++) z.add(0.004); c2.put("k", z); }
            else if (g == CUST_LIST.length + 2) {
              List<Object> kk = L(c.get("k")); ArrayList<Object> nvv = new ArrayList<>(); for (int i = nv - 1; i >= 0; i--) { double[] p = Js.pt(v.get(i)); nvv.add(Js.pt(-p[0], p[1])); }
              Map<String, Object> f = new LinkedHashMap<>(); f.put("v", nvv); ArrayList<Object> nk = new ArrayList<>(); for (int i = 0; i < nv; i++) nk.add(0.0);
              if (kk != null) for (int j = 0; j < kk.size() && j < nv; j++) nk.set(((nv - 2 - j) % nv + nv) % nv, kk.get(j)); f.put("k", nk);
              List<Object> sp = L(c.get("sp")); if (sp != null) { ArrayList<Object> ns2 = new ArrayList<>(); for (Object o : sp) { ArrayList<Object> q = new ArrayList<>(); for (Object e : L(o)) q.add(e instanceof Double ? (Object) (double) (nv - 1 - (int) (double) (Double) e) : Js.pt(-Js.pt(e)[0], Js.pt(e)[1])); ns2.add(q); } f.put("sp", ns2); }
              List<Object> rgl = L(c.get("rg")); if (rgl != null) { ArrayList<Integer> r = new ArrayList<>(); for (Object o : rgl) r.add(nv - 1 - (int) n(o, 0)); Collections.sort(r); ArrayList<Object> rr = new ArrayList<>(); for (int x : r) rr.add((double) x); f.put("rg", rr); }
              c2 = f;
            } else c2.remove("sp");
            custSet(selMast, si, c2); refresh(true);
          }
        }
      }
      if (y.btn("Shape editor: " + SEDIT_NAMES[sedit] + " (click to change mode)")) {
        if (isFixed(k0) || ns == 0) flash("Shapes work on mast sails (square / lateen / gaff)");
        else { if (!Sails.hasCust(tk, si)) { pushUndo(snap()); custSet(selMast, si, custPreset("rect", rg(k0))); refresh(true); } sedit = (sedit + 1) % 6; sparA = -1; infoKey = ""; }
      }
      { Attach.Result at = attachOf(tk, null); if (at != null && !at.allOk()) { StringBuilder w = new StringBuilder("LOOSE (red): will fall in a fight - "); boolean sp = false; for (boolean b : at.sparOk) if (!b) sp = true; if (sp) w.append("a spar is not on the mast. "); for (int q = 0; q < at.sailOk.length; q++) if (!at.sailOk[q]) w.append("sail " + (q + 1) + " hangs on nothing (drag its top corners onto a spar). "); y.hint(w.toString(), new double[] { 255, 110, 90 }, 10.5); } else if (at != null) y.hint("Everything hangs on something: spars on the mast, sails on spars.", Yui.HINT, 10); }
      y.hint("Editor: MOVE = drag a corner, or drag an edge to curve it. ADD = click an edge. DELETE = click a corner. RING = click a corner to fit (or remove) an iron ring: a place to tie a rope. SPARS = drag a spar end anywhere (it snaps to corners, or stays free: a gaff can be longer than the sail), drag a spar to move it, drag from a corner or from empty cloth to make a new one (up to 8), Ctrl+click removes one.");
    }
    y.head("SAIL SIZE");
    int a = y.grid(new String[] { "Sail wider (longer)", "Sail narrower (shorter)" }, 2, -1);
    if (a >= 0) withSail((k, i) -> { double w = Sails.sailWide(tm(k), i), st = Sails.hasCust(tm(k), i) ? Math.max(0.1, w * 0.15) : 0.1; setSailWide(selMast, i, w + (a == 0 ? st : -st)); });
    int mv = y.grid(new String[] { "Sail taller (more drop)", "Sail shorter (less drop)" }, 2, -1);
    if (mv >= 0) withSail((k, i) -> {
      if (!slides(k) && !isFixed(k)) { flash("Height only applies to sails on a mast (use Taller / Shorter for the rest)"); return; }
      double h = Sails.sailH(tm(k), i); if (!setSailH(selMast, i, h + (mv == 0 ? 0.1 : -0.1))) flash(mv == 0 ? "Sail is as tall as it can be here" : "Sail is as short as it can be"); });
    if (ns > 0 && (isRopeSail(k0) || slides(k0) || rg(k0).equals("jib"))) {
      double sh0 = n(k0, "h", 100); boolean cu = Sails.hasCust(tk, si), rs = isRopeSail(k0);
      if (rs) posSlider(y, "pos_y", special ? "Sail height" : "Sail on mast", -limY, limY, 0.5, -n(k0, "y", 0), (mi, i, k, v) -> reshapeSail(mi, i, q -> q.put("y", clamp(-v, -limY, limY)), null));
      else { double lim = (cu ? 3 : 0.8) * sh0; posSlider(y, "pos_off", special ? "Sail height" : "Sail on mast", -lim, lim, 0.5, Sails.sailOff(tk, si) * sh0, (mi, i, k, v) -> setSailOff(mi, i, v / sh0)); }
    }
    y.head("CLOTH AND YARD (less power, tougher)");
    int c = y.grid(new String[] { "Sail cloth thicker", "Sail cloth thinner", "Sail yard thicker", "Sail yard thinner" }, 2, -1);
    if (c >= 0) withSail((k, i) -> {
      Mast t = tm(k);
      if (c < 2) { fill(k, "ss", i, n(k, "sw", 1)); setAt(k, "ss", i, c == 0 ? Math.min(3, Sails.sailThick(t, i) + 0.25) : Math.max(0.5, Sails.sailThick(t, i) - 0.25)); }
      else { fill(k, "ys", i, 1.0); setAt(k, "ys", i, c == 2 ? Math.min(4, Sails.yardThick(t, i) + 0.25) : Math.max(0.5, Sails.yardThick(t, i) - 0.25)); } });
  }
  void rigging(Yui y) {
    y.head("RIGGING");
    int r = y.grid(new String[] { "Rigging thicker", "Rigging thinner" }, 2, -1);
    if (r >= 0) withMast((k, dd) -> k.put("rg", r == 0 ? Math.min(6, n(k, "rg", 1) + 0.5) : Math.max(0.5, n(k, "rg", 1) - 0.5)));
  }
  void typePicker(Yui y, String kind) {
    String[] rigs = rigsOf(kind); String[] labs = new String[rigs.length]; for (int i = 0; i < rigs.length; i++) labs[i] = kind.equals("mast") ? shortName(rigs[i]) : rigName(rigs[i]);
    int on = Arrays.asList(rigs).indexOf(newOf(kind)); int g = y.grid(labs, kind.equals("mast") ? 3 : 1, on);
    if (g >= 0) { if (kind.equals("mast")) newRig = rigs[g]; else if (kind.equals("sprit")) newSpec = rigs[g]; else newAir = rigs[g]; setTool(kind); }
  }
  void mastWood(Yui y) {
    Map<String, Object> k = mast(selMast); y.head("MAST WOOD");
    ArrayList<String> items = new ArrayList<>(); items.add("(plain material)"); final ArrayList<Integer> wn = new ArrayList<>(); wn.add(-1);        // a pick -> the wood number (the metals are not mast woods)
    for (int i = 0; i < Timbers.STRUCT_MATS.size(); i++) { Timbers.Timber t = Timbers.timberOf(i); if (t == null) continue; wn.add(i); items.add(t.name + "  [" + t.use + "]"); }
    int wk = k == null || k.get("wood") == null ? -1 : (int) n(k, "wood"); int cur = Math.max(0, wn.indexOf(wk)); int pick = y.dropdown("mastwood", items.toArray(new String[0]), cur);
    if (pick > -2) withMast((kk, dd) -> { int wv = pick < 0 ? -1 : wn.get(pick); if (wv < 0) kk.remove("wood"); else kk.put("wood", (double) wv); });
    if (cur > 0) y.hint(timberInfo(Timbers.timberOf(wk)), Yui.HINT, 10);
  }
  public void xtOp(int which) {
    Map<String, Object> k0 = mast(selMast); if (k0 == null) { flash("Select one first (click it on the ship)"); return; }
    if (isFixed(k0) || isRopeSail(k0)) { flash("Crosstrees go on a mast"); return; }
    pushUndo(snap());
    xtEdit(selMast, k -> {
      List<Object> xt = L(k.get("xt")); if (xt == null) { xt = new ArrayList<>(); k.put("xt", xt); }
      switch (which) {
        case 0: { if (xt.size() >= XT_MAX) { flash("At most " + XT_MAX + " (crosstrees + nest) on a mast"); return null; } double f = 0.62;
          outer: for (double c : new double[] { 0.62, 0.8, 0.45, 0.7, 0.54, 0.88 }) { for (Object o : xt) { Map<String, Object> q = O(o); if (!b(q, "nest") && Math.abs(n(q, "f", 0) - c) <= 0.07) continue outer; } f = c; break; }
          LinkedHashMap<String, Object> q = new LinkedHashMap<>(); q.put("f", f); q.put("wf", XT_WF); xt.add(q); return null; }
        case 1: { int j = -1; for (int i = 0; i < xt.size(); i++) if (!b(O(xt.get(i)), "nest")) j = i; if (j < 0) { flash("No crosstrees on this mast"); return null; } xt.remove(j); final int jj = j; return o -> o == jj ? -1 : o > jj ? o - 1 : o; }
        case 2: { int j = -1; for (int i = 0; i < xt.size(); i++) if (b(O(xt.get(i)), "nest")) { j = i; break; }
          if (j >= 0) { xt.remove(j); final int jj = j; return o -> o == jj ? -1 : o > jj ? o - 1 : o; }
          if (xt.size() >= XT_MAX) { flash("At most " + XT_MAX + " (crosstrees + nest) on a mast"); return null; }
          LinkedHashMap<String, Object> q = new LinkedHashMap<>(); q.put("f", 0.96); q.put("wf", 0.07); q.put("nest", 1.0); xt.add(q); return null; }
        case 3: for (Object o : xt) { Map<String, Object> q = O(o); q.put("wf", Math.min(0.3, n(q, "wf", XT_WF) + 0.015)); } return null;
        default: for (Object o : xt) { Map<String, Object> q = O(o); q.put("wf", Math.max(0.04, n(q, "wf", XT_WF) - 0.015)); } return null;
      }
    });
    Map<String, Object> k = mast(selMast); if (k != null && L(k.get("xt")) != null && L(k.get("xt")).isEmpty()) k.remove("xt");
    refresh(true);
  }

  @Override public void rigPanel(Yui y) {
    if (tool.equals("rope")) { ropePanel(y); return; }
    boolean mt = tool.equals("mast"), sp = tool.equals("sprit");
    Map<String, Object> k = mast(selMast); boolean sel = catOk(k, tool);
    if (mt) { y.title("Masts (square / lateen / gaff)"); y.hint("Pick a type, then click the deck to stand a mast. Click a mast to select it; drag its base to move it, the orange square to change its height."); y.head("NEW MAST TYPE"); }
    else if (sp) { y.title("Bowsprit rigs"); y.hint("Things that belong to the bowsprit. Pick a type, then click the deck near the bow (bowsprit, bowsprit + gaff sail) or click ON a bowsprit (sprit topsail)."); y.head("NEW BOWSPRIT RIG"); }
    else { y.title("Independent sails"); y.hint("Sails hung in the air by ropes only: no wood, no hull needed. Pick a type, then click ANYWHERE on the screen to put one there. Rope them to masts / the bowsprit with the rope tool."); y.head("NEW INDEPENDENT SAIL"); }
    typePicker(y, tool);
    if (!sel) return;
    y.sep();
    if (mt) {
      y.title("Selected mast"); Mast tk = tm(k);
      if (rigSec(y, 0, "MAST")) {
      int m1 = y.grid(new String[] { "Taller", "Shorter", "Mast thicker", "Mast thinner" }, 2, -1);
      if (m1 >= 0) withMast((kk, dd) -> { if (m1 == 0) setMastH(selMast, n(kk, "h", 100) + 10, null); else if (m1 == 1) setMastH(selMast, n(kk, "h", 100) - 10, null); else if (m1 == 2) kk.put("pw", Math.min(24, pw(kk) + 1)); else kk.put("pw", Math.max(3, pw(kk) - 1)); });
      mastWood(y);
      if (y.btn("Rig: next type (square / lateen / gaff)")) withMast((kk, dd) -> {
        String[] L3 = R_MAST; String nx = L3[(Arrays.asList(L3).indexOf(rg(kk)) + 1) % L3.length];
        retargetSails(selMast, q -> { q.put("rig", nx); if (!nx.equals("square")) q.put("tiers", 1.0); else if (n(q, "tiers", 1) < 2) q.put("tiers", 2.0); q.remove("sx"); q.remove("sv"); q.remove("so"); q.remove("cs"); }); selSail = 0; sedit = 0; });
      y.head("MAST ERA AND WOOD COLOUR");
      y.hint("The era sets how the stages, tops and nest are built: 1500s-1600s round fighting tops, 1700s square tops with netting, 1800s iron-banded.", Yui.HINT, 10.5);
      if (y.btn("Mast era: " + cp.draw.MastBuild.ERAS[Math.max(0, Math.min(2, (int) n(k, "ms", 1)))] + " (click for next)")) withMast((kk, dd) -> kk.put("ms", (double) (((int) n(kk, "ms", 1) + 1) % 3)));
      { List<Object> mc = L(k.get("mc")); double[] c0 = mc != null && mc.size() >= 3 ? Js.pt3(mc) : null; double[] cur = c0 != null ? c0.clone() : new double[] { 120, 84, 50 }; String[] cn = { "R", "G", "B" };
        y.swatch(c0, c0 != null ? "wood colour rgb(" + (int) c0[0] + "," + (int) c0[1] + "," + (int) c0[2] + ")" : "wood colour: the ship's timber");
        for (int i = 0; i < 3; i++) { double nv = y.slider("mc" + i, cn[i], cur[i], 0, 255, 1, "%.0f");
          if (y.sliderStarted) slSnap = snap();
          if (y.sliderChanged) { cur[i] = nv; ArrayList<Object> t = new ArrayList<>(); for (double v : cur) t.add((double) Math.round(v)); k.put("mc", t); refresh(false); infoKey = ""; }
          if (y.sliderEnded && slSnap != null) { String after = snap(); if (!after.equals(slSnap)) pushUndo(slSnap); slSnap = null; refresh(true); } }
        if (c0 != null && y.btn("Wood colour: back to the ship's timber")) withMast((kk, dd) -> kk.remove("mc")); }
      if (y.btn("Mast and nest: " + (selMast >= 0 && mast(selMast) != null && n(mast(selMast), "ml", 0) > 0 ? "IN FRONT of the sails" : "BEHIND the sails") + " (click to flip)")) withMast((kk, dd) -> { if (n(kk, "ml", 0) > 0) kk.remove("ml"); else kk.put("ml", 1.0); });
      if (y.btn("Mast fittings: plain / rope / iron / both")) withMast((kk, dd) -> { if (isFixed(kk) || isRopeSail(kk)) { flash("Fittings go on a mast"); return; } int st = ((int) n(kk, "sty", 0) + 1) % 4; if (st == 0) kk.remove("sty"); else kk.put("sty", (double) st); flash("Fittings: " + new String[] { "plain", "rope bindings", "iron bands", "rope + iron" }[st]); });
      }
      if (rigSec(y, 1, "CROSSTREES + NEST")) {
      y.hint("A crosstree is the bar across the mast that spreads the shrouds. The crow's nest sits at the top. Tie ropes to their ends with the Ropes tool, or press Auto shrouds there.");
      int xg = y.grid(new String[] { "Crosstrees +", "Crosstrees -" }, 2, -1); if (xg >= 0) xtOp(xg);
      if (y.btn("Crow's nest: on / off")) xtOp(2);
      int xh = y.grid(new String[] { "Cross wider", "Cross narrower" }, 2, -1); if (xh >= 0) xtOp(3 + xh);
      ArrayList<Rig.XtPt> pts = Rig.xtPts(tk); ArrayList<Integer> cross = new ArrayList<>(); int nest = -1; List<Object> xl = L(k.get("xt"));
      if (xl != null) for (int i = 0; i < xl.size(); i++) { if (b(O(xl.get(i)), "nest")) nest = i; else cross.add(i); }
      String[] labs = { "Crow's nest", "Crosstrees 1", "Crosstrees 2" };
      for (int s = -1; s <= 1; s++) {
        int idx = s < 0 ? nest : s < cross.size() ? cross.get(s) : -1; if (idx < 0) continue; final int fi = idx; double kh = n(k, "h", 100);
        posSlider(y, "xt" + s, labs[s + 1], 0.2 * kh, kh, 0.5, n(O(xl.get(idx)), "f", 0.6) * kh, (mi, si, kk, v) -> xtEdit(mi, q -> { List<Object> l = L(q.get("xt")); if (l != null && fi < l.size()) O(l.get(fi)).put("f", clamp(v / n(q, "h", 100), 0.2, 1)); return null; }));
      }
      for (int s2 = -1; s2 <= 1; s2++) {                                         // what each joint is: automatic, crosstrees only, or a top (platform)
        int idx = s2 < 0 ? nest : s2 < cross.size() ? cross.get(s2) : -1; if (idx < 0 || s2 < 0) continue; final int fi = idx; int kd0 = (int) n(O(xl.get(idx)), "kd", 0);
        if (y.btn(labs[s2 + 1] + ": " + new String[] { "auto (top on the lowest)", "crosstrees only", "top platform" }[kd0] + " (click)")) xtEdit(selMast, q -> { List<Object> l = L(q.get("xt")); if (l != null && fi < l.size()) { int nx = ((int) n(O(l.get(fi)), "kd", 0) + 1) % 3; if (nx == 0) O(l.get(fi)).remove("kd"); else O(l.get(fi)).put("kd", (double) nx); } return null; });
      }
      y.head("JOINT BETWEEN THE STAGES");
      y.hint("How each stage is joined to the one below. Pick for each joint: fidded doubling with cap and trestle-trees, a light cross-tree joint, a continuous pole with a shoulder, a stepped heel with a ring cap, iron collars, a lashed overlap, or a scarf with hoops.", Yui.HINT, 10.5);
      for (int s3 = 0; s3 <= 1; s3++) { int idx = s3 < cross.size() ? cross.get(s3) : -1; if (idx < 0) continue; final int fi = idx; int jt0 = (int) n(O(xl.get(idx)), "jt", 0);
        if (y.btn(labs[s3 + 1].replace("Crosstrees", "Joint") + ": " + cp.draw.MastBuild.JOINTS[Math.max(0, Math.min(7, jt0))] + " (click)")) xtEdit(selMast, q -> { List<Object> l = L(q.get("xt")); if (l != null && fi < l.size()) { int nx = ((int) n(O(l.get(fi)), "jt", 0) + 1) % 8; if (nx == 0) O(l.get(fi)).remove("jt"); else O(l.get(fi)).put("jt", (double) nx); } return null; }); }
      }
      if (rigSec(y, 2, "SAILS ON THIS MAST")) {
      int m2 = y.grid(new String[] { "Sails -", "Sails +", "Select sail: next" }, 3, -1);
      if (m2 == 0 || m2 == 1) withMast((kk, dd) -> { if (rg(kk).equals("square")) retargetSails(selMast, q -> q.put("tiers", m2 == 0 ? Math.max(1, n(q, "tiers", 1) - 1) : Math.min(3, n(q, "tiers", 1) + 1))); });
      if (m2 == 2) { int ns = Sails.nSails(tk); if (ns > 0) selSail = (selSail + 1) % ns; infoKey = ""; }
      if (rg(k).equals("square")) {
        int nb = Sails.nBase(tk), tier = Math.min(selSail, nb - 1); { int[] sa = Sails.studAt(tk, selSail); if (sa != null) tier = sa[0]; }
        int bits = Sails.studBits(tk, tier); final int ft = tier;
        y.hint("Studding sails hang beside the sail of tier " + (tier + 1) + " on booms. They add cloth and speed in a following wind.", Yui.HINT, 10.5);
        int sg = y.grid(new String[] { (bits & 1) != 0 ? "Fore side sail: ON" : "Fore side sail: off", (bits & 2) != 0 ? "Aft side sail: ON" : "Aft side sail: off" }, 2, -1);
        if (sg == 0 || sg == 1) { final int bit = sg == 0 ? 1 : 2; pushUndo(snap()); retargetSails(selMast, q -> { int[] a = new int[3]; List<Object> st = L(q.get("stud")); for (int i = 0; i < 3; i++) a[i] = st != null && i < st.size() ? (int) n(st.get(i), 0) & 3 : 0; a[ft] ^= bit; boolean any = false; for (int v : a) if (v != 0) any = true; if (!any) q.remove("stud"); else { ArrayList<Object> l = new ArrayList<>(); for (int v : a) l.add((double) v); q.put("stud", l); } }); infoKey = ""; refresh(true); }
      }
      }
      if (rigSec(y, 3, "SAIL SETTINGS")) sailTuning(y, true, false);
      if (rigSec(y, 4, "ROPES")) rigging(y);
      if (y.btn("Remove mast", Yui.RED, false)) withMast((kk, dd) -> { dropMast(selMast); selMast = -1; });
    } else {
      y.title("Selected sail");
      if (rigSec(y, 0, "SPAR + TYPE")) {
      int s1 = y.grid(new String[] { "Longer", "Shorter ", "Spar thicker", "Spar thinner" }, 2, -1);
      if (s1 >= 0) withMast((kk, dd) -> { if (s1 == 0) setMastH(selMast, n(kk, "h", 100) + 10, null); else if (s1 == 1) setMastH(selMast, n(kk, "h", 100) - 10, null); else if (s1 == 2) kk.put("pw", Math.min(24, pw(kk) + 1)); else kk.put("pw", Math.max(3, pw(kk) - 1)); });
      if (y.btn("Type: next (in this group)")) withMast((kk, dd) -> { String[] L3 = rigsOf(groupOf(kk)); String nx = L3[(Arrays.asList(L3).indexOf(rg(kk)) + 1) % L3.length];
        retargetSails(selMast, q -> { q.put("rig", nx); q.put("tiers", 1.0); q.remove("sx"); q.remove("sv"); q.remove("so"); }); selSail = 0; });
      if (isSpar(k)) {
        y.head("BOWSPRIT ANGLE AND HEEL");
        y.hint("Real bowsprits rise at different angles, and many start inside the hull: put the foot inside the hull and set the heel so the spar comes out of the stem.", Yui.HINT, 10.5);
        posSlider(y, "bsa", "Angle above the horizontal", 0, 70, 1, 90 - Math.toDegrees(Sails.BOW_LEAN + n(k, "ang", 0)), (mi, si, kk, v) -> { double a = Math.toRadians(90 - v) - Sails.BOW_LEAN; if (Math.abs(a) < 1e-4) kk.remove("ang"); else kk.put("ang", a); });
        posSlider(y, "bsh", "Heel inside the hull", 0, 150, 5, n(k, "hin", 0), (mi, si, kk, v) -> { if (v <= 0) kk.remove("hin"); else kk.put("hin", v); });
        y.head("BOWSPRIT PARTS AND JOINTS");
        y.hint("A big bowsprit is built in parts: the bowsprit, then the jib-boom, then the flying jib-boom. Each joint is either a cap and saddle with heel lashing, chain and fid, or bees and wythe.", Yui.HINT, 10.5);
        { List<Object> bj = L(k.get("bj")); int nb = bj == null ? 0 : bj.size();
          if (y.btn("Parts: " + (nb == 0 ? "one plain pole" : nb == 1 ? "bowsprit + jib-boom" : "bowsprit + jib-boom + flying jib-boom") + " (click)")) withMast((kk, dd) -> { List<Object> l = L(kk.get("bj")); int c = l == null ? 0 : l.size(); ArrayList<Object> nl = new ArrayList<>();
            for (int q = 0; q < (c + 1) % 3; q++) { LinkedHashMap<String, Object> mq = new LinkedHashMap<>(); mq.put("f", q == 0 ? 0.55 : 0.82); if (q < c) { Map<String, Object> o = O(l.get(q)); mq.put("f", o.get("f")); if (o.get("jt") != null) mq.put("jt", o.get("jt")); } nl.add(mq); }
            if (nl.isEmpty()) kk.remove("bj"); else kk.put("bj", nl); });
          for (int q = 0; bj != null && q < bj.size() && q < 2; q++) { final int fq = q; Map<String, Object> o = O(bj.get(q)); int jt0 = (int) n(o, "jt", 0);
            posSlider(y, "bjf" + q, "Joint " + (q + 1) + " position", 10, 95, 1, n(o, "f", 0.55) * 100, (mi, si, kk, v) -> { List<Object> l = L(kk.get("bj")); if (l != null && fq < l.size()) O(l.get(fq)).put("f", v / 100.0); });
            if (y.btn("Joint " + (q + 1) + ": " + cp.draw.MastBuild.BJOINTS[Math.max(0, Math.min(2, jt0 == 0 ? 0 : jt0 - 7))] + " (click)")) withMast((kk, dd) -> { List<Object> l = L(kk.get("bj")); if (l != null && fq < l.size()) { int cur = (int) n(O(l.get(fq)), "jt", 0); int nx = cur == 0 ? 8 : cur == 8 ? 9 : 0; if (nx == 0) O(l.get(fq)).remove("jt"); else O(l.get(fq)).put("jt", (double) nx); } }); } }
      }
      if (sp && isSpar(k) && y.btn("Add sprit topsail on this bowsprit")) {
        String why = canAddRig("sprittop");
        if (why != null) flash(why); else {
          pushUndo(snap()); double[] tp = tip(k); double u = 0.78, kx = n(k, "x", 0), ky = n(k, "y", 0); LinkedHashMap<String, Object> m = new LinkedHashMap<>();
          m.put("x", (double) Math.round(kx + (tp[0] - kx) * u)); m.put("y", (double) Math.round(ky + (tp[1] - ky) * u)); m.put("h", 60.0); m.put("rig", "sprittop"); m.put("tiers", 1.0); m.put("pw", 5.0); m.put("sw", 1.0);
          masts().add(m); selMast = masts().size() - 1; refresh(true);
        }
      }
      if (!sp && rg(k).equals("staysail") && y.btn("Flip staysail (point fore / aft)")) withMast((kk, dd) -> retargetSails(selMast, q -> { if (b(q, "flip")) q.remove("flip"); else q.put("flip", true); }));
      }
      if (Sails.nSails(tm(k)) > 0 && rigSec(y, 1, "SAIL SETTINGS")) sailTuning(y, false, true);
      if (rigSec(y, 2, "ROPES")) rigging(y);
      if (y.btn("Remove sail", Yui.RED, false)) withMast((kk, dd) -> { dropMast(selMast); selMast = -1; });
    }
  }

  int rigOpen = 0;
  /** an accordion section of the rigging panel: only one is open at a time; returns true when this one is open */
  boolean rigSec(Yui y, int i, String title) { boolean op = y.sect(title, rigOpen == i); if (op && rigOpen != i) rigOpen = i; else if (!op && rigOpen == i) rigOpen = -1; return rigOpen == i; }
  void withRope(Op fn) { Map<String, Object> r = item("ropes", ropeSel); if (r == null) { flash("Click a rope first (Ropes tool)"); return; } pushUndo(snap()); fn.run(r, d); infoKey = ""; refresh(true); }
  void tnBy(Double dv) {
    Map<String, Object> r = item("ropes", ropeSel); if (r == null) { flash("Click a rope first (Ropes tool)"); return; }
    String before = snap(); String m = setRopeTn(ropeSel, dv == null ? 0 : n(r, "tn", 0) + dv); if (!m.isEmpty()) { d = O(Js.parse(before)); sync(); flash(m); return; } pushUndo(before); refresh(true);
  }
  void ropePanel(Yui y) {
    y.title("Ropes");
    y.hint("Click near a rope to select it (its tension arrow appears); in DRAW mode click to start a rope, click again to end it; click the red cross on the selected rope to remove it. Very short ropes are fine. Auto-rig does the usual lines for you.");
    if (y.btn(ropeBelay ? "Click mode: BELAY POINTS (click to switch to SELECT)" : ropeDraw ? "Click mode: DRAW new ropes (click to switch to BELAY POINTS)" : "Click mode: SELECT ropes (click to switch to DRAW)")) { if (ropeBelay) { ropeBelay = false; ropeDraw = false; } else if (ropeDraw) { ropeDraw = false; ropeBelay = true; } else ropeDraw = true; rope = null; }
    y.hint(ropeBelay ? "BELAY: click the hull or a spar to set a bitt where the furling lines of the sails (clewlines, buntlines, leechlines) end. Each line goes to the nearest bitt under its yard. Click a bitt to select it, then remove it with the button below or the Delete key. Without bitts the lines find the spar or the deck by themselves." : ropeDraw ? "DRAW: click to start a rope, click again to end it." : "SELECT: click near any rope to pick it (click again to cycle through ropes on top of each other; click empty space to let go). Hold SHIFT and click to start a new rope.");
    if (ropeBelay) { y.hint("Belay points on this ship: " + list("belays").size() + (belaySel >= 0 ? "   (one selected)" : "")); if (y.btn("Remove the selected belay point", Yui.RED, false)) { if (belaySel >= 0 && belaySel < list("belays").size()) { pushUndo(snap()); list("belays").remove(belaySel); belaySel = -1; refresh(true); } else flash("Click a belay point first"); } }
    y.head("ROPE TYPE");
    y.hint("Line: any rope. Shroud: a thicker tarred rope that holds the mast sideways (carries 25% more). Ratlines: a rope ladder (two side lines with rungs); place it like a rope: click where it starts (it can start on the side of the hull), click where it ends. It is only a ladder: it holds nothing. Set its width below.\nRopes can be tied anywhere along a spar (gaff, boom, yard), at the ends of the crosstrees and on the rim of a crow's nest.");
    String[] TYL = { "line", "shroud", "rat" }, TYN = { "Line", "Shroud", "Ratlines" };
    if (y.btn("New ropes: " + TYN[Arrays.asList(TYL).indexOf(ropeType)] + " (click to change)")) ropeType = TYL[(Arrays.asList(TYL).indexOf(ropeType) + 1) % 3];
    if (y.btn("Selected rope: next type (line / shroud / ratlines)")) withRope((r, dd) -> { String nx = TYL[(Arrays.asList(TYL).indexOf(s(r, "t", "line")) + 1) % 3]; r.remove("t"); r.remove("w"); if (!nx.equals("line")) r.put("t", nx); if (nx.equals("rat")) { double[] ra = Js.pt(r.get("a")), rb = Js.pt(r.get("b")); r.put("w", Math.max(ratW != 0 ? ratW : 12.0, Math.round(0.12 * Math.hypot(ra[0] - rb[0], ra[1] - rb[1])))); r.put("ts", 1.0); } });
    int rw = y.grid(new String[] { "Ratlines wider", "Ratlines narrower" }, 2, -1);
    if (rw >= 0) { ratW = clamp((ratW != 0 ? ratW : 12) + (rw == 0 ? 4 : -4), 4, 160); Map<String, Object> r = item("ropes", ropeSel); if (r != null && s(r, "t", "").equals("rat")) { pushUndo(snap()); r.put("w", ratW); refresh(true); } flash("Ratline width " + (int) ratW + " px" + (r != null && s(r, "t", "").equals("rat") ? "" : " (for the next ones)")); }
    { Map<String, Object> re = item("ropes", ropeSel);
      if (re != null) { int fe0 = (int) n(re, "fe", 0); String rt0 = s(re, "t", "");
        y.label("Where it meets the hull: " + new String[] { "AUTOMATIC (" + (rt0.equals("line") || rt0.isEmpty() ? "plain" : "deadeyes and lanyard") + ")", "PLAIN (seized end, no deadeyes)", "DEADEYES AND LANYARD", "EYE SPLICE on a thimble, served", "SINGLE BLOCK", "TACKLE (two blocks, two falls)", "BELAYING PIN (figure of eight, coiled)", "BOWLINE on a ring bolt" }[Math.max(0, Math.min(7, fe0))], Yui.WHITE);
        if (y.btn("Rope end on the hull: next type (auto, plain, deadeyes, eye splice, block, tackle, belaying pin, bowline)")) withRope((r, dd) -> { int f1 = ((int) n(r, "fe", 0) + 1) % 8; if (f1 == 0) r.remove("fe"); else r.put("fe", (double) f1); });
      } else y.hint("(select a rope to choose how its end is finished on the hull: plain, or deadeyes and lanyard)"); }
    y.head("RATLINE GRID AND SHROUD PAIRS");
    y.hint("Ratlines are the grid: columns of shrouds with a ratline tied across them. Auto ratlines are tied across the real shrouds beside them, with deadeyes and chain plates on a channel at the foot. Plain shrouds can come in pairs (or three, four) and carry no ratlines.");
    { Map<String, Object> rs = item("ropes", ropeSel); String rt = rs == null ? "" : s(rs, "t", "");
      if (rt.equals("rat")) {
        double[] lim = Bands.stepRange(0);
        y.label("Grid: " + (n(rs, "gc", 0) > 0 ? (int) n(rs, "gc", 0) + " columns" : "columns by width") + ", rows every " + String.format("%.1f", n(rs, "gr", 0) > 0 ? n(rs, "gr", 0) : 9.5) + " (a sailor reaches " + String.format("%.1f", lim[0]) + " to " + String.format("%.1f", lim[1]) + ")", Yui.WHITE);
        int gg = y.grid(new String[] { "More columns", "Fewer columns", "Rows closer", "Rows further apart" }, 2, -1);
        if (gg >= 0) withRope((r, dd) -> { if (gg < 2) { double c0 = n(r, "gc", 0); if (c0 <= 0) c0 = Math.max(3, Math.round(n(r, "w", 12) / 14) + 1); double c1 = Math.max(2, Math.min(16, c0 + (gg == 0 ? 1 : -1))); r.put("gc", c1); } else { double g0 = n(r, "gr", 0) > 0 ? n(r, "gr", 0) : 9.5, g1 = Math.max(lim[0], Math.min(lim[1], g0 + (gg == 2 ? -0.5 : 0.5))); if (g1 != g0 + (gg == 2 ? -0.5 : 0.5)) flash(gg == 2 ? "Closer than a foot fits" : "Further than a sailor can reach"); r.put("gr", g1); } });
        if (y.btn("Grid back to automatic")) withRope((r, dd) -> { r.remove("gc"); r.remove("gr"); });
      } else if (rt.equals("shroud")) {
        y.label("This rope is " + new String[] { "one shroud", "a pair of shrouds", "three shrouds", "four shrouds" }[(int) Math.max(0, Math.min(3, n(rs, "cn", 1) - 1))], Yui.WHITE);
        if (y.btn("Shrouds in this rope: single / pair / three / four")) withRope((r, dd) -> { int c0 = (int) n(r, "cn", 1) % 4 + 1; if (c0 == 1) r.remove("cn"); else r.put("cn", (double) c0); });
      } else y.hint("(select a shroud or a ratline rope to set these)"); }
    if (y.btn("Auto shrouds + ratlines (selected mast, or every mast)")) {
      String before = snap(); ArrayList<Integer> ids = new ArrayList<>(); if (selMast >= 0 && mast(selMast) != null) ids.add(selMast); else for (int i = 0; i < masts().size(); i++) ids.add(i);
      int cnt = 0; for (int i : ids) cnt += autoShrouds(i);
      if (cnt == 0) { d = O(Js.parse(before)); sync(); flash("No room for shrouds (rope limit, or no deck beside the mast)"); } else { String after = snap(); d = O(Js.parse(before)); pushUndo(before); d = O(Js.parse(after)); flash(cnt + " shrouds added, with ratlines"); refresh(true); }
    }
    if (y.btn("Auto-rig every mast and sail (replaces all ropes)")) { String before = snap(); autoRigAll(); String after = snap(); d = O(Js.parse(before)); pushUndo(before); d = O(Js.parse(after)); ropeSel = -1; flash("Rigged: " + count("ropes") + " ropes"); refresh(true); }
    if (y.btn("Delete selected rope (Del)", Yui.RED, false)) deleteSelected();
    if (y.btn("Remove all ropes", Yui.RED, false)) { pushUndo(snap()); d.put("ropes", new ArrayList<Object>()); ropeSel = -1; refresh(true); }
    y.head("TENSION (selected rope)");
    y.hint("Click a rope that ends on a sail ring, then slide the yellow arrow handle along it: toward the other end PULLS the sail corner it is tied to, away PUSHES it. Every corner follows only its own rope.");
    int cg = y.grid(new String[] { "Select previous rope", "Select next rope" }, 2, -1);
    if (cg >= 0) { int nn = count("ropes"); if (nn == 0) flash("No ropes yet"); else { int dv = cg == 0 ? -1 : 1; ropeSel = ((ropeSel < 0 ? (dv > 0 ? -1 : 0) : ropeSel) + dv + nn) % nn; infoKey = ""; } }
    int tg = y.grid(new String[] { "Rope: pull sail (+5 px)", "Rope: push sail (-5 px)" }, 2, -1); if (tg >= 0) tnBy(tg == 0 ? 5.0 : -5.0);
    if (y.btn("Rope: reset tension")) tnBy(null);
  }

  /** the text under the info panel for the rigging tools */
  public String rigInfo() {
    StringBuilder sb = new StringBuilder(); Map<String, Object> k = mast(selMast);
    if (isRigTool(tool)) {
      if (catOk(k, tool)) {
        Mast t = tm(k); int ns = Sails.nSails(t), si = Math.min(selSail, Math.max(0, ns - 1)); boolean fx0 = isFixed(k);
        sb.append("Mast ").append(selMast + 1).append(": ").append(rigName(rg(k))).append(rg(k).equals("square") ? " x" + (int) n(k, "tiers", 1) : "").append(", ").append(fx0 ? "length " : "height ").append((int) n(k, "h", 0)).append(" (max ").append((int) mastMaxH(k)).append(")\nPole ").append((int) pw(k)).append(" px, rigging x").append(n(k, "rg", 1));
        if (ns > 0) {
          Sails.SailArea[] ar = Sails.sailAreas(t); int pw2 = si < ar.length ? (int) Math.round(100 * Sails.yardFactor(ar[si], Sails.yardThick(t, si)) * Sails.clothFactor(Sails.sailThick(t, si))) : 100; double off = Sails.sailOff(t, si);
          sb.append("\nSail ").append(si + 1).append("/").append(ns).append(" (yellow mark): width x").append(String.format("%.2f", Sails.sailWide(t, si))).append(", height x").append(String.format("%.2f", Sails.sailH(t, si)))
            .append(off != 0 ? ", moved " + (off > 0 ? "up " : "down ") + Math.round(Math.abs(off) * 100) + "%" : "").append(", cloth x").append(Sails.sailThick(t, si)).append(", yard x").append(Sails.yardThick(t, si)).append(" -> ").append(pw2).append("% power\nThick cloth and a thick yard take away power\n(thin ones tear / break more easily).");
          if (Sails.hasCust(t, si)) sb.append("\nCustom shape: ").append(t.cs[si].v.length).append(" corners (max ").append(CUST_MAX).append("). Use the Shape editor to move, add or delete corners and curve edges.");
        } else sb.append("\nA bowsprit is bolted to the bow and cannot topple.");
        if (rg(k).equals("sprittop")) sb.append("\nA small mast stepped on the bowsprit, with its platform, yard and square sail.\n(Place more: select a bowsprit + 'Add sprit topsail', or set the new type to this and click on a bowsprit.)\nDrag it along the bowsprit. Use the rope tool to tie the sail's top corners down to the bowsprit.");
        if (rg(k).equals("jibsail")) sb.append("\nA jib is a tall narrow sail hung by ropes: the head (orange end) is roped to the foremast, the two lower corners to the bowsprit.\nTie them with the rope tool. Drag the base to move it; wider = longer base along the bowsprit.");
        if (rg(k).equals("staysail")) sb.append("\nA staysail is just a sail hung by ropes (no wood): the tack is where you placed it, the head is up and aft.\nRope its head to a mast and its tack to the deck/bow (Tie them with the rope tool). Its pull is carried by those masts.");
        sb.append("\nDrag the base to move it, the orange square to change its ").append(fx0 ? "length." : "height.");
      } else sb.append(tool.equals("sprit") ? "Bowsprit rigs: bowsprit, bowsprit + gaff sail, sprit topsail.\nPick a type on the left, click the deck near the bow (a topsail: click ON a bowsprit).\nClick one to select it." : tool.equals("air") ? "Independent sails: staysail and jib, hung by ropes in the air.\nPick a type on the left, then click ANYWHERE to place one (no hull needed).\nClick one to select it, drag it to move it." : "Masts: square, lateen or gaff.\nPick a type on the left, click the deck to stand a mast.\nClick a mast to select it.");
    }
    if (tool.equals("rope")) {
      Map<String, Object> rr = item("ropes", ropeSel);
      if (rope == null && rr != null) { Ctl cc = ropeCtl(ropeSel); double tn = n(rr, "tn", 0); sb.append("Rope ").append(ropeSel + 1).append(cc != null ? (cc.o.tie ? ": tension " + (tn != 0 ? (tn > 0 ? "+" + (int) tn + " px (pulling the sail)" : (int) tn + " px (pushing the sail)") : "0 (neutral)") + "\nSlide the yellow arrow handle along the rope." : ": its end is not on a sail ring: re-tie it to a ring to tense the sail") : ": does not end on a sail ring (no tension arrow)").append('\n'); }
      sb.append(rope != null ? "Click where the rope ends.\n(Esc cancels)" : "Click to start a rope, click again to end it.\nHull + mast = STAY (holds the mast up: needs one each side, tied high).\nEvery sail has 2 lower corners: tie each one\n(rope to hull, mast or another sail).\nUntied corner = -25% of that sail's power.\nClick the red cross on a rope to remove it. Shift = exact spot (still on something).");
    }
    return sb.toString();
  }
}
