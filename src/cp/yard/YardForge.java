package cp.yard;

import cp.*;
import cp.app.Ui;
import java.util.*;

/** The artillery forge, a space of the shipyard: draw a barrel profile, pick a metal, read the numbers, and cast guns (metal + gold + days on the calendar).
 *  Left: your designs and the templates. Middle: the profile editor (drag points, click the outline to add one, right-click or Del to remove) with the weak places coloured, and the finished barrel with the metal bent around it.
 *  Right: the numbers of the gun, the cost, and the casting queue. */
public final class YardForge {
  final Yard y; public boolean on; boolean decor; final YardDecor dc;
  Forge.Gun sel; int selPt = -1, selBp = -1, qtyIdx; String nbuf = ""; String drag; double dragK, listScroll, msgT; String msg = ""; boolean sure;
  static final double CX = 306, CY = 58, CW = 628, CH = 326, LX = 14, LW = 280, RX = 948, RW = 318;
  static final double[] BG = { 12, 7, 3 }, OAK = Yui.BTN, DIM = { 200, 186, 150 }, WARN = { 255, 150, 120 };
  static final int[] QTY = { 1, 5, 10 };
  public YardForge(Yard y) { this.y = y; this.dc = new YardDecor(this); }

  public void enter() { on = true; decor = false; msg = ""; sure = false; if (sel == null && !Forge.GUNS.isEmpty()) sel = Forge.GUNS.get(0); }
  void say(String m) { msg = m; msgT = 7; }
  boolean locked() { return sel != null && (sel.locked || sel.made > 0); }

  // ---- input
  public void update(double dt) {
    YIn in = y.in; if (msgT > 0) msgT -= dt; in.textFocus = Yui.focusId != null && Yui.focusId.startsWith("forge");
    if (in.key((char) 27)) { if (decor) { decor = false; dc.finish(); } else on = false; return; }
    if (sel != null && (in.key((char) 127) || in.key((char) 46) || in.key((char) 8)) && selPt > 0 && selPt < sel.prof.size() - 1 && !locked()) { sel.prof.remove(selPt); selPt = -1; Forge.rebuild(sel); }
    if (drag != null && sel != null) {
      if (!in.down) { drag = null; Forge.rebuild(sel); return; }
      double ax = CY + CH / 2, x0 = CX + 20; double wx = (in.mx - x0) / dragK, wr = Math.abs(ax - in.my) / dragK;
      if (drag.equals("pt")) { double[] p = sel.prof.get(selPt); int n = sel.prof.size(); if (selPt > 0) { double lo = sel.prof.get(selPt - 1)[0] + 0.3, hi = selPt == n - 1 ? Forge.MAX_LEN : sel.prof.get(selPt + 1)[0] - 0.3; p[0] = Math.round(Math.max(lo, Math.min(hi, wx)) * 10) / 10.0; } p[1] = Math.round(Math.max(0.3, Math.min(Forge.MAX_WID / 2.0, wr)) * 10) / 10.0; fixAfterEdit(); }
      else if (drag.equals("trun")) sel.trun = Math.round(Math.max(1, Math.min(sel.len() - 3, wx)) * 2) / 2.0; else if (drag.equals("breech")) sel.breech = Math.round(Math.max(2, Math.min(sel.len() - 8, wx)) * 2) / 2.0;
      else if (drag.equals("bp") && selBp >= 0 && selBp < sel.bp.size()) { double[] q = sel.bp.get(selBp); int n = sel.bp.size(); if (selBp > 0 && selBp < n - 1) q[0] = Math.round(Math.max(sel.bp.get(selBp - 1)[0] + 0.3, Math.min(sel.bp.get(selBp + 1)[0] - 0.3, wx)) * 10) / 10.0; q[1] = Math.round(Math.max(1, Math.min(Forge.MAX_WID - 2, 2 * wr)) * 10) / 10.0; sel.fix(); }
      else if (drag.equals("c0")) sel.cx0 = Math.round(Math.max(sel.breech, Math.min(sel.cx1 - 0.5, wx)) * 2) / 2.0; else if (drag.equals("c1")) sel.cx1 = Math.round(Math.max(sel.cx0 + 0.5, Math.min(sel.len() - 4, wx)) * 2) / 2.0;
    }
  }
  /** thicken (+) or thin (-) the wall: the selected point only, or every point over the bore */
  void wall(double d) {
    if (sel == null) return;
    for (int i = 0; i < sel.prof.size(); i++) { double[] p = sel.prof.get(i); if (selPt >= 0 ? i != selPt : p[0] < sel.breech) continue; p[1] = Math.round(Math.max(sel.bore / 2 + 0.1, Math.min(Forge.MAX_WID / 2.0, p[1] + d)) * 10) / 10.0; }
    Forge.rebuild(sel);
  }
  void fixAfterEdit() { if (sel == null) return; sel.fix(); sel.trun = Math.min(sel.trun, sel.len() - 3); sel.breech = Math.min(sel.breech, Math.max(2, sel.len() - 8)); }

  boolean btn(Ui ui, double x, double y0, double w, double h, String label, double[] bg, boolean on, double size) {
    YIn in = y.in; boolean hot = Ui.in(in.mx, in.my, x, y0, w, h); ui.plate(x, y0, w, h, bg, on, hot, hot && in.down); double fs = Ui.fitSize(label, size, w - 14); ui.text(x + w / 2, y0 + (h - fs) / 2 - 1, fs, label, Ui.CREAM, true); return hot && in.pressed;
  }

  /** a box to type a number in: returns the number when it is committed (Enter, or a click elsewhere), else NaN */
  double numField(Ui ui, String id, double x, double y0, double w, double h, double val, boolean enabled) {
    YIn in = y.in; boolean foc = id.equals(Yui.focusId); double out = Double.NaN; ui.inset(x, y0, w, h, foc);
    ui.text(x + w / 2, y0 + (h - 12.5) / 2 - 1, 12.5, foc ? nbuf + ((System.currentTimeMillis() / 400) % 2 == 0 ? "|" : "") : String.format(Locale.ROOT, "%.1f px", val), Yui.WHITE, true);
    if (in.pressed) { if (enabled && Ui.in(in.mx, in.my, x, y0, w, h)) { if (!foc) { Yui.focusId = id; nbuf = String.format(Locale.ROOT, "%.1f", val); } } else if (foc) { out = parse(); Yui.focusId = null; } }
    if (foc && Yui.focusId != null) { for (int i = 0; i < in.typed.length(); i++) { char c = in.typed.charAt(i); if ((c >= '0' && c <= '9' || c == '.') && nbuf.length() < 6) nbuf += c; } if (in.edge.contains(8) && !nbuf.isEmpty()) nbuf = nbuf.substring(0, nbuf.length() - 1); if (in.edge.contains(10)) { out = parse(); Yui.focusId = null; } }
    return out;
  }
  double parse() { try { return Double.parseDouble(nbuf); } catch (NumberFormatException e) { return Double.NaN; } }
  /** set the main bore (a custom bore keeps its shape and is scaled) */
  void setBore(double v) {
    if (sel == null || Double.isNaN(v)) return; v = Math.max(1.5, Math.min(50, v)); if (!sel.bp.isEmpty()) { double f = v / Math.max(0.1, sel.bore); for (double[] q : sel.bp) q[1] *= f; } sel.bore = v; Forge.rebuild(sel);
  }
  void setBall(double v) { if (sel == null || Double.isNaN(v)) return; sel.ball = Math.max(0.1, v); Forge.rebuild(sel); }

  // ---- drawing
  public void draw(Ui ui) {
    YIn in = y.in; ui.rect(0, 0, 1280, 720, new double[] { 18, 52, 84 }, 255); ui.rect(0, 0, 1280, 720, BG, 232);
    ui.heading(640, 8, 24, "ARTILLERY FORGE", Yui.TITLE, true);
    ui.text(14, 18, 12, Roster.R.dateLabel() + "   -   gold: " + Shop.gold() + (Shop.INFINITE ? " (testing)" : ""), DIM, false);
    if (btn(ui, 1120, 12, 144, 32, "BACK TO SHIPYARD", Yui.GREEN, false, 12)) { on = false; return; }
    if (Forge.TEST_TOOLS && btn(ui, 812, 12, 150, 32, "EXPORT DESIGNS", OAK, false, 12)) { if (y.host == null) say("Not available here."); else { ArrayList<Forge.Gun> one = new ArrayList<>(); if (sel != null) one.add(sel); else one.addAll(Forge.GUNS); String where = one.isEmpty() ? null : y.host.exportText(sel != null ? sel.name.replaceAll("[^A-Za-z0-9_-]+", "_") + ".json" : "all_guns.json", Forge.exportText(one)); say(one.isEmpty() ? "No designs to export." : where == null ? "Could not write the file." : "Exported " + one.size() + " design(s) to " + where + (sel != null ? "" : "")); } }
    if (Forge.TEST_TOOLS && btn(ui, 968, 12, 144, 32, "IMPORT DESIGNS", OAK, false, 12)) { if (y.host == null) say("Not available here."); else { int n = y.host.importGuns(); say(n > 0 ? "Imported " + n + " design(s)." : "Nothing new in the guns folder (or drop gun files on the window)."); } }
    int t0 = ui.texts.size(); left(ui); clamp(ui, t0, LX + 10, LX + LW - 14);
    t0 = ui.texts.size(); if (decor && sel != null) dc.draw(ui); else middle(ui); clamp(ui, t0, CX, CX + CW - 8);
    t0 = ui.texts.size(); right(ui); clamp(ui, t0, RX + 14, RX + RW - 24);
    if (msgT > 0) ui.text(640, 704, 14, msg, new double[] { 255, 224, 150 }, true);
  }

  void left(Ui ui) {
    YIn in = y.in; ui.panel(LX, 52, LW, 654, 238); ui.text(LX + 14, 62, 15, "YOUR GUNS (" + Forge.GUNS.size() + "/" + Forge.MAX_GUNS + ")", Yui.HEAD, false);
    double ly = 86, rh = 30, vis = 300; int n = Forge.GUNS.size(); if (Ui.in(in.mx, in.my, LX, ly, LW, vis) && in.wheel != 0) { listScroll -= Math.signum(in.wheel) * rh; in.wheel = 0; } listScroll = Math.max(0, Math.min(Math.max(0, n * rh - vis), listScroll));
    if (n == 0) ui.text(LX + LW / 2, ly + 30, 13, "No guns yet. Start from a template below.", DIM, true);
    for (int i = 0; i < n; i++) {
      Forge.Gun g = Forge.GUNS.get(i); double ry = ly + i * rh - listScroll; if (ry < ly - 1 || ry + rh - 3 > ly + vis) continue;
      boolean hot = Ui.in(in.mx, in.my, LX + 8, ry, LW - 16, rh - 3) && in.my < ly + vis; ui.plate(LX + 8, ry, LW - 16, rh - 3, OAK, g == sel, hot, hot && in.down); if (hot && in.pressed) { sel = g; selPt = -1; sure = false; }
      ui.text(LX + 16, ry + 6, 12.5, g.name, Ui.CREAM, false); ui.text(LX + LW - 24, ry + 7, 11, g.locked || g.made > 0 ? "x" + g.made : "", Yui.HEAD, true);
    }
    ui.text(LX + 14, ly + vis + 8, 12, "NEW FROM A TEMPLATE", Yui.HEAD, false);
    for (int k = 0; k < Forge.TEMPLATES.length; k++) if (btn(ui, LX + 10 + (k % 2) * 134, ly + vis + 28 + (k / 2) * 34, 130, 30, Forge.TEMPLATES[k], OAK, false, 13)) { Forge.Gun g = Forge.add(Forge.template(k)); if (g == null) say("The forge has no room for more designs (" + Forge.MAX_GUNS + ")."); else { sel = g; selPt = -1; say("New design: " + g.name + "."); } }
    double by = ly + vis + 100;
    if (btn(ui, LX + 10, by, 264, 30, "COPY the selected design", Yui.GREEN, false, 12)) { if (sel == null) say("Pick a design first."); else { Forge.Gun c = Forge.add(sel.copy()); if (c == null) say("The forge has no room for more designs."); else { Forge.rename(c, uniqueName(sel.name)); sel = c; selPt = -1; say("Copied: edit the copy freely."); } } }
    boolean cast = sel != null && (sel.made > 0 || sel.locked); int stock = sel == null || y.host == null ? 0 : y.host.cannonStock(sel.slot);
    if (btn(ui, LX + 10, by + 36, 264, 30, sure ? "Sure? Click again" : (cast ? "ERASE (melts every copy)" : "DELETE design"), sel != null ? Yui.RED : new double[] { 70, 60, 50 }, false, 12)) {
      if (sel == null) say("Pick a design first."); else if (!sure) sure = true; else {
        int cp = sel.slot; String nm = sel.name; int have = y.host == null ? 0 : y.host.cannonStock(cp); if (have > 0) y.host.takeCannons(cp, have);
        double q = Roster.R.melt(sel, have) + Roster.R.erase(sel); sel = Forge.GUNS.isEmpty() ? null : Forge.GUNS.get(0); selPt = -1; sure = false; y.sync();
        say("Erased " + nm + (q > 0 ? ": " + String.format(Locale.ROOT, "%.0f", q) + " quintals of metal back in your stock." : ".")); } }
    if (sel != null && cast) {
      double each = Forge.melt(sel);
      if (btn(ui, LX + 10, by + 72, 128, 28, "MELT 1", stock > 0 ? Yui.GREEN : new double[] { 70, 60, 50 }, false, 12)) meltDown(1);
      if (btn(ui, LX + 146, by + 72, 128, 28, "MELT ALL (" + stock + ")", stock > 0 ? Yui.GREEN : new double[] { 70, 60, 50 }, false, 12)) meltDown(stock);
      ui.text(LX + 14, by + 104, 11, String.format(Locale.ROOT, "1 gun -> %.0f q. of %s (90%%)", each, Forge.metal(sel.metal).name.toLowerCase()), DIM, false);
    } else if (sel != null) ui.text(LX + 14, by + 80, 11, "Not cast yet.", DIM, false);
    if (sel != null) {
      ui.text(LX + 14, by + 118, 12, "NAME", Yui.HEAD, false); boolean foc = "forgename".equals(Yui.focusId); ui.inset(LX + 10, by + 134, 264, 28, foc);
      ui.text(LX + 16, by + 141, 13, sel.name + (foc && (System.currentTimeMillis() / 400) % 2 == 0 ? "|" : ""), Yui.WHITE, false);
      if (in.pressed) { if (Ui.in(in.mx, in.my, LX + 10, by + 134, 264, 28)) Yui.focusId = "forgename"; else if (foc) Yui.focusId = null; }
      if (foc) { String nm = sel.name; for (int i = 0; i < in.typed.length(); i++) { char c = in.typed.charAt(i); if (c >= 32 && c < 127 && nm.length() < 22) nm += c; } if (in.edge.contains(8) && !nm.isEmpty()) nm = nm.substring(0, nm.length() - 1); if (in.edge.contains(10)) Yui.focusId = null; if (!nm.equals(sel.name)) Forge.rename(sel, nm); }
    }
    ui.text(LX + 14, 650, 11, "Guns appear in the shipyard's cannon list", DIM, false); ui.text(LX + 14, 665, 11, "and the cannon warehouse once cast.", DIM, false);
  }
  String uniqueName(String base) { String b = base.replaceAll(" \\(copy( \\d+)?\\)$", ""), nm = b + " (copy)"; int k = 2; while (true) { boolean taken = false; for (Forge.Gun g : Forge.GUNS) if (g.name.equals(nm)) taken = true; if (!taken) return nm; nm = b + " (copy " + k++ + ")"; } }

  /** world -> screen of the profile editor */
  double k() { if (drag != null) return dragK; if (sel == null) return 6; double L = Math.max(20, sel.len()), R = Math.max(3, sel.maxR()); return Math.min(8, Math.min((CW - 40) / L, (CH - 40) / (2 * R + 2))); }

  /** keep the texts drawn since index `from` inside the panel [l, r]: smaller type first, then cut with ".." */
  void clamp(Ui ui, int from, double l, double r) {
    for (int i = from; i < ui.texts.size(); i++) {
      Ui.Text t = ui.texts.get(i); if (t.head || t.s == null || t.s.isEmpty()) continue; double room = t.center ? 2 * Math.min(t.x - l, r - t.x) : r - t.x; if (room < 30) room = 30; if (Ui.textWidth(t.s, t.size) <= room) continue;
      double fs = Ui.fitSize(t.s, t.size, room); String str = t.s; if (fs < 9.5) { fs = 9.5; str = Ui.clip(str, fs, room); }
      t.size = fs; t.s = str; if (i > from) { Ui.Text sh = ui.texts.get(i - 1); if (sh.col == Ui.SHADOW && sh.size > 0) { sh.size = fs; sh.s = str; } }
    }
  }
  void middle(Ui ui) {
    YIn in = y.in; ui.panel(CX - 8, CY - 6, CW + 16, CH + 12, 238); double ax = CY + CH / 2, x0 = CX + 20;
    if (sel == null) { ui.text(CX + CW / 2, CY + CH / 2 - 8, 16, "Pick or create a design on the left.", new double[] { 255, 224, 150 }, true); return; }
    double k = k(); Forge.Stats st = Forge.stats(sel); Forge.Metal m = Forge.metal(sel.metal); double L = sel.len();
    ui.rect(CX, CY, CW, CH, new double[] { 14, 34, 56 }, 255);
    for (double gx = 0; gx <= (CW - 20) / k; gx += 10) ui.rect(x0 + gx * k, CY, 1, CH, new double[] { 40, 76, 112 }, gx % 50 == 0 ? 150 : 70);
    for (double gy = -CH / 2 / k; gy <= CH / 2 / k; gy += 5) ui.rect(CX, ax + gy * k, CW, 1, new double[] { 40, 76, 112 }, Math.abs(gy) < 1e-6 ? 190 : 60);
    // the body, in strips; the wall coloured by how safe it is (red = the weak place)
    double minM = 1e9; if (st.margin != null) for (double v : st.margin) minM = Math.min(minM, v);
    for (int i = 0; i < Math.floor(L); i++) {
      double r = sel.r(i + 0.5), sx = x0 + i * k, w = k + 0.6; ui.rect(sx, ax - r * k, w, 2 * r * k, new double[] { m.col[0] * 0.75, m.col[1] * 0.75, m.col[2] * 0.75 }, 255);
      if (st.margin != null && i < st.margin.length) { double q = Math.max(0, Math.min(1, (st.margin[i] / Math.max(1, minM) - 1) / 1.2)); double[] c = { 230 - 170 * q, 70 + 150 * q, 60 }; ui.rect(sx, ax - r * k, w, Math.min(5, r * k), c, 235); ui.rect(sx, ax + r * k - Math.min(5, r * k), w, Math.min(5, r * k), c, 235); }
    }
    for (double bx0 = sel.breech; bx0 < L; bx0 += 1) { double bw = Math.min(1, L - bx0), bdm = sel.bd(bx0 + bw / 2); ui.rect(x0 + bx0 * k, ax - bdm / 2 * k, bw * k + 0.6, bdm * k, new double[] { 8, 8, 10 }, 245); }       // the bore
    // the charge: the powder lies in the bore from cx0 to cx1 and fills `fill` of its height; the shot sits against it
    Forge.Powder pw = Forge.powder(sel.powder); double cxa = x0 + sel.cx0 * k, cxb = x0 + sel.cx1 * k, bh = Math.max(sel.bd(sel.cx0), sel.bd(sel.cx1)) * k;
    for (double q0 = sel.cx0; q0 < sel.cx1; q0 += 1) { double qw = Math.min(1, sel.cx1 - q0), qd = sel.bd(q0 + qw / 2); ui.rect(x0 + q0 * k, ax - qd / 2 * k, qw * k + 0.6, qd * k, pw.col, 50); ui.rect(x0 + q0 * k, ax + qd / 2 * k - qd * k * sel.fill, qw * k + 0.6, qd * k * sel.fill, pw.col, 255); }
    ui.circle(cxb + sel.ball / 2 * k, ax, sel.ball / 2 * k, new double[] { 150, 154, 166 }, 255); ui.circle(cxb + sel.ball / 2 * k - sel.ball * 0.12 * k, ax - sel.ball * 0.12 * k, sel.ball * 0.18 * k, new double[] { 215, 220, 232 }, 150);
    double my = ax - bh / 2 - 16; marker(ui, cxa, my, "powder", pw.col, "c0".equals(drag)); marker(ui, cxb, my, "", pw.col, "c1".equals(drag)); ui.text(cxb, my - 18, 10, "powder end", pw.col, true);
    for (int i = 0; i + 1 < sel.prof.size(); i++) { double[] a = sel.prof.get(i), b = sel.prof.get(i + 1); seg(ui, x0 + a[0] * k, ax - a[1] * k, x0 + b[0] * k, ax - b[1] * k, 2, new double[] { 235, 245, 255 }); seg(ui, x0 + a[0] * k, ax + a[1] * k, x0 + b[0] * k, ax + b[1] * k, 1.2, new double[] { 150, 175, 200 }); }
    if (!sel.bp.isEmpty()) {       // the custom bore: its top edge with handles
      for (int i = 0; i + 1 < sel.bp.size(); i++) { double[] a = sel.bp.get(i), b = sel.bp.get(i + 1); seg(ui, x0 + a[0] * k, ax - a[1] / 2 * k, x0 + b[0] * k, ax - b[1] / 2 * k, 1.5, new double[] { 255, 190, 80 }); seg(ui, x0 + a[0] * k, ax + a[1] / 2 * k, x0 + b[0] * k, ax + b[1] / 2 * k, 1.5, new double[] { 255, 190, 80 }); }
      for (int i = 0; i < sel.bp.size(); i++) { double[] q = sel.bp.get(i); ui.box(x0 + q[0] * k - 4, ax - q[1] / 2 * k - 4, 8, 8, i == selBp ? new double[] { 255, 255, 255 } : new double[] { 255, 170, 60 }, 255, new double[] { 10, 20, 30 }, 1); }
    }
    // markers: breech (solid end), trunnion, weak place
    double bx = x0 + sel.breech * k; ui.rect(bx - 0.5, ax - 16, 1.5, 32, new double[] { 255, 200, 90 }, 220); marker(ui, bx, ax + 22, "breech", new double[] { 255, 200, 90 }, "breech".equals(drag));
    double tx = x0 + sel.trun * k; marker(ui, tx, ax, "trunnion", new double[] { 120, 230, 255 }, "trun".equals(drag)); ui.circle(tx, ax, Math.max(3, 0.5 * sel.r(sel.trun) * k * 0.5), new double[] { 120, 230, 255 }, 120);
    if (!st.ok || st.safeP < 1e8) { double wx = x0 + st.weakX * k; ui.rect(wx - 1, ax - sel.r(st.weakX) * k - 14, 2, 12, WARN, 255); ui.text(wx, ax - sel.r(st.weakX) * k - 44, 11, "weakest", WARN, true); }
    for (int i = 0; i < sel.prof.size(); i++) { double[] p = sel.prof.get(i); boolean on = i == selPt; ui.box(x0 + p[0] * k - 4, ax - p[1] * k - 4, 8, 8, on ? new double[] { 255, 220, 90 } : new double[] { 90, 190, 255 }, 255, new double[] { 10, 20, 30 }, 1); }
    ui.text(CX + 8, CY + 6, 12, locked() ? "LOCKED: this design was cast. Copy it to change it." : "Drag the points. Click the outline to add one. Right-click or Del removes one. Drag the powder markers.", locked() ? WARN : Yui.HINT, false);
    ui.text(CX + 400, CY + CH - 22, 11, String.format(Locale.ROOT, "%.0f px long, bore %.1f%s", L, sel.bore, sel.bp.isEmpty() ? "" : " (varies)"), DIM, false);
    if (!locked()) {
      ui.text(CX + 8, CY + CH - 22, 11.5, selPt >= 0 ? "WALL (point)" : "WALL (all)", Yui.HEAD, false);
      if (btn(ui, CX + 262, CY + CH - 28, 126, 22, sel.bp.isEmpty() ? "CUSTOM BORE" : "UNIFORM BORE", sel.bp.isEmpty() ? OAK : Yui.GREEN, !sel.bp.isEmpty(), 11)) { if (sel.bp.isEmpty()) { double L2 = sel.len(); sel.bp.add(new double[] { sel.breech, sel.bore }); sel.bp.add(new double[] { sel.cx1, sel.bore }); sel.bp.add(new double[] { L2, sel.bore }); selBp = -1; say("Custom bore: drag the orange points; click the bore's edge to add one, right-click removes."); } else { sel.bp.clear(); selBp = -1; say("The bore is one diameter again."); } Forge.rebuild(sel); }
      if (btn(ui, CX + 190, CY + CH - 28, 28, 22, "-", OAK, false, 15)) wall(-0.5); if (btn(ui, CX + 222, CY + CH - 28, 28, 22, "+", OAK, false, 15)) wall(0.5);
    }
    if (!locked()) editInput(ui, k, ax, x0);
    // bore and metal controls
    double cy = CY + CH + 14; ui.text(CX, cy + 6, 13, "BORE", Yui.HEAD, false);
    if (btn(ui, CX + 50, cy, 30, 28, "-", OAK, false, 18) && !locked()) setBore(Math.round((sel.bore - 0.2) * 10) / 10.0);
    double nv = numField(ui, "forgebore", CX + 82, cy, 66, 28, sel.bore, !locked()); if (!Double.isNaN(nv)) setBore(nv);
    if (btn(ui, CX + 152, cy, 30, 28, "+", OAK, false, 18) && !locked()) setBore(Math.round((sel.bore + 0.2) * 10) / 10.0);
    ui.text(CX + 190, cy + 6, 12, "METAL", Yui.HEAD, false);
    for (int i = 0; i < Forge.METALS.length; i++) { Forge.Metal mm = Forge.METALS[i]; if (btn(ui, CX + 264 + i * 90, cy, 86, 28, mm.name.replace("Crucible ", "").replace("Gun ", ""), OAK, mm.id.equals(sel.metal), 11) && !locked()) { sel.metal = mm.id; Forge.rebuild(sel); } }
    // the charge and the shot
    double c2 = cy + 34; ui.text(CX, c2 + 6, 12, "POWDER", Yui.HEAD, false);
    for (int i = 0; i < Forge.POWDERS.length; i++) { Forge.Powder q = Forge.POWDERS[i]; if (btn(ui, CX + 82 + i * 86, c2, 82, 28, q.name, OAK, q.id.equals(sel.powder), 12) && !locked()) { sel.powder = q.id; Forge.rebuild(sel); } }
    ui.text(CX + 352, c2 + 6, 12, "FILL", Yui.HEAD, false);
    if (btn(ui, CX + 396, c2, 30, 28, "-", OAK, false, 18) && !locked()) { sel.fill = Math.max(0.05, Math.round((sel.fill - 0.05) * 100) / 100.0); Forge.rebuild(sel); }
    ui.text(CX + 484, c2 + 6, 12, String.format(Locale.ROOT, "%.0f%%  (%.0f px2)", sel.fill * 100, st.area), Ui.CREAM, true);
    if (btn(ui, CX + 542, c2, 30, 28, "+", OAK, false, 18) && !locked()) { sel.fill = Math.min(1, Math.round((sel.fill + 0.05) * 100) / 100.0); Forge.rebuild(sel); }
    double c3 = c2 + 34; ui.text(CX, c3 + 6, 13, "SHOT", Yui.HEAD, false);
    if (btn(ui, CX + 50, c3, 30, 28, "-", OAK, false, 18) && !locked()) setBall(Math.round((sel.ball - 0.1) * 10) / 10.0);
    double bv = numField(ui, "forgeball", CX + 82, c3, 66, 28, sel.ball, !locked()); if (!Double.isNaN(bv)) setBall(bv);
    if (btn(ui, CX + 152, c3, 30, 28, "+", OAK, false, 18) && !locked()) setBall(Math.round((sel.ball + 0.1) * 10) / 10.0);
    ui.text(CX + 190, c3 + 6, 11, "RATED FOR", Yui.HEAD, false);
    for (int i = 0; i < Forge.SHOT.length; i++) { boolean on = (sel.allow >> i & 1) != 0; if (btn(ui, CX + 296 + i * 47, c3, 45, 28, Forge.SHOT[i], on ? Yui.GREEN : new double[] { 70, 60, 50 }, on, 10.5) && !locked()) { sel.allow ^= 1 << i; Forge.rebuild(sel); } }
    ui.text(CX, c3 + 36, 11.5, pw.note, DIM, false);
    String rate = ""; boolean xp = (sel.allow & (8 | 16 | 32)) != 0; if (xp) rate = "Explosive shot is rated: a jam or a hard charge sets it off inside the gun (and your hull)."; ui.text(CX, c3 + 50, 11.5, rate, WARN, false);
    // the finished barrel
    double py = c3 + 68, ph = 706 - py - 8; ui.panel(CX - 8, py - 6, CW + 16, ph + 12, 238); ui.rect(CX, py, CW, ph - 6, new double[] { 30, 19, 12 }, 255); ui.rect(CX, py + (ph - 6) * 0.6, CW, (ph - 6) * 0.4, new double[] { 20, 12, 8 }, 90);
    Data.Cannon c = sel.slot >= 0 ? Data.CANNONS[sel.slot] : null; cp.draw.Art.Can A = c == null ? null : cp.draw.Art.can(c.art);
    if (A != null) { double sc = Math.min(Math.min((CW - 30) / A.w, (ph - 24) / A.h), 3.0), w = A.w * sc, h = A.h * sc, ix = CX + (CW - w) / 2, iy = py + (ph - 6 - h) / 2; ui.image("can:" + c.art, ix, iy, w, h, 255); }
    ui.text(CX + 8, py + 4, 11, "THE FINISHED BARREL", DIM, false);
    if (btn(ui, CX + CW - 168, py + 2, 160, 24, "DECORATE (pictures)", Yui.GREEN, false, 11)) { decor = true; dc.enter(); }
  }

  void seg(Ui ui, double x1, double y1, double x2, double y2, double w, double[] c) { double dx = x2 - x1, dy = y2 - y1, l = Math.max(1e-6, Math.hypot(dx, dy)), nx = -dy / l * w / 2, ny = dx / l * w / 2; ui.rects.fill(new double[][] { { x1 + nx, y1 + ny }, { x2 + nx, y2 + ny }, { x2 - nx, y2 - ny }, { x1 - nx, y1 - ny } }, c[0], c[1], c[2], 255); }
  void marker(Ui ui, double x, double yy, String label, double[] c, boolean on) { ui.box(x - 5, yy - 5, 10, 10, on ? new double[] { 255, 255, 255 } : c, 255, new double[] { 10, 20, 30 }, 1); ui.text(x, yy + 8, 10, label, c, true); }

  /** pressing in the editor: a point, a marker, or the outline (adds a point) */
  void editInput(Ui ui, double k, double ax, double x0) {
    YIn in = y.in; if (!Ui.in(in.mx, in.my, CX, CY, CW, CH)) return;
    if (in.rpressed) { for (int i = 1; i < sel.bp.size() - 1; i++) { double[] q = sel.bp.get(i); if (Math.hypot(in.mx - (x0 + q[0] * k), in.my - (ax - q[1] / 2 * k)) < 9) { sel.bp.remove(i); selBp = -1; Forge.rebuild(sel); return; } } for (int i = 1; i < sel.prof.size() - 1; i++) { double[] p = sel.prof.get(i); if (Math.hypot(in.mx - (x0 + p[0] * k), in.my - (ax - p[1] * k)) < 9) { sel.prof.remove(i); selPt = -1; Forge.rebuild(sel); return; } } }
    if (!in.pressed || drag != null) return;
    double bx = x0 + sel.breech * k, tx = x0 + sel.trun * k;
    for (int i = 0; i < sel.prof.size(); i++) { double[] p = sel.prof.get(i); if (Math.hypot(in.mx - (x0 + p[0] * k), in.my - (ax - p[1] * k)) < 9) { selPt = i; drag = "pt"; dragK = k; return; } }
    for (int i = 0; i < sel.bp.size(); i++) { double[] q = sel.bp.get(i); if (Math.hypot(in.mx - (x0 + q[0] * k), in.my - (ax - q[1] / 2 * k)) < 9) { selBp = i; drag = "bp"; dragK = k; return; } }
    if (!sel.bp.isEmpty()) { double wx0 = (in.mx - x0) / k, wr0 = Math.abs(ax - in.my) / k; if (wx0 > sel.breech + 0.5 && wx0 < sel.len() - 0.5 && Math.abs(wr0 * 2 - sel.bd(wx0)) * k / 2 < 6 && sel.bp.size() < 12) { int at = 1; while (at < sel.bp.size() && sel.bp.get(at)[0] < wx0) at++; sel.bp.add(at, new double[] { Math.round(wx0 * 10) / 10.0, Math.round(sel.bd(wx0) * 10) / 10.0 }); selBp = at; drag = "bp"; dragK = k; return; } }
    double pmy = ax - Math.max(sel.bd(sel.cx0), sel.bd(sel.cx1)) / 2 * k - 16; if (Math.hypot(in.mx - (x0 + sel.cx0 * k), in.my - pmy) < 10) { drag = "c0"; dragK = k; return; } if (Math.hypot(in.mx - (x0 + sel.cx1 * k), in.my - pmy) < 10) { drag = "c1"; dragK = k; return; }
    if (Math.hypot(in.mx - tx, in.my - ax) < 10) { drag = "trun"; dragK = k; return; } if (Math.hypot(in.mx - bx, in.my - (ax + 22)) < 11) { drag = "breech"; dragK = k; return; }
    double wx = (in.mx - x0) / k, wr = Math.abs(ax - in.my) / k;
    if (wx > 0.3 && wx < sel.len() && Math.abs(wr - sel.r(wx)) * k < 8 && sel.prof.size() < Forge.MAX_PTS) {
      int at = 1; while (at < sel.prof.size() && sel.prof.get(at)[0] < wx) at++; sel.prof.add(at, new double[] { Math.round(wx * 10) / 10.0, Math.round(sel.r(wx) * 10) / 10.0 }); selPt = at; drag = "pt"; dragK = k;
    } else selPt = -1;
  }

  void right(Ui ui) {
    YIn in = y.in; ui.panel(RX, 52, RW, 654, 238); if (sel == null) return; Forge.Stats s = Forge.stats(sel); Forge.Metal m = Forge.metal(sel.metal); double x = RX + 16, yy = 64;
    ui.text(x, yy, 18, sel.name, Yui.TITLE, false); ui.text(x, yy + 30, 12, m.name + (sel.made > 0 ? "   -   " + sel.made + " cast" : "") + String.format(Locale.ROOT, "   (strength %.0f, x%.2f)", m.tens, m.dens), DIM, false); yy += 54;
    String[][] rows = {
      { "Size", String.format(Locale.ROOT, "%.0f long, %.1f wide (px)", s.len, s.wid) }, { "Weight", String.format(Locale.ROOT, "%.0f (culverin 25)", s.mass * 1000) },
      { "Bore / shot", String.format(Locale.ROOT, "%.1f / %.1f px, windage %.0f%%", sel.bore, sel.ball, s.wind * 100) }, { "Power", String.format(Locale.ROOT, "x%.2f", s.dmg) }, { "Shot speed", String.format(Locale.ROOT, "x%.2f", s.spd) },
      { "Reload", String.format(Locale.ROOT, "x%.2f", s.reload) }, { "Strength", String.format(Locale.ROOT, "%.0f", s.hp) },
      { "Powder", Forge.powder(sel.powder).name + String.format(Locale.ROOT, ", %.0f px2 (%.0f%%)", s.area, sel.fill * 100) },
      { "Pressure", String.format(Locale.ROOT, "%.0f against %.0f safe (weak at %.0f px)", s.pk, s.safeP, s.weakX) },
      { "Bursts", s.burst <= 0 ? "never" : String.format(Locale.ROOT, "%.0f%% of shots", s.burst * 100) }, { "Shot jams", String.format(Locale.ROOT, "%.1f%% of shots", s.clog * 100) },
      { "Elevation", String.format(Locale.ROOT, "%.0f to %.0f deg%s", s.emin, s.emax, s.mortar ? " mortar" : "") }, { "Deck space", String.format(Locale.ROOT, "%.0f%s", s.space, s.decks > 1 ? ", " + (int) s.decks + " decks" : "") } };
    for (String[] r : rows) { ui.text(x, yy, 12, r[0], DIM, false); ui.text(x + 100, yy, 12, r[1], r[0].equals("Bursts") && s.burst > 0 ? WARN : Ui.CREAM, false); yy += 18; }
    yy += 4; if (!s.ok) ui.text(x, yy, 12.5, s.problem, WARN, false); else if (s.burst >= 0.99) ui.text(x, yy, 12.5, "It will burst on the first shot!", WARN, false); else if (s.burst > 0) ui.text(x, yy, 12.5, "It can be cast, but it may burst.", WARN, false); else ui.text(x, yy, 12.5, "The design can be cast.", new double[] { 150, 230, 150 }, false);
    if (s.ok && s.burst <= 0 && s.spd < 0.5) ui.text(x, yy + 14, 11, "Too little powder: the shot only lobs out weakly.", WARN, false); else if (s.ok && (sel.allow & (16 | 32 | 8)) != 0 && s.pk > 20) ui.text(x, yy + 14, 11, "Shells may go off in the barrel at this pressure.", WARN, false); yy += 30;
    ui.rect(x, yy - 6, RW - 32, 1, new double[] { 178, 134, 58 }, 160);
    int n = QTY[qtyIdx]; double[] nd = Forge.need(sel, n); double have = Roster.R.metalOf(sel.metal); boolean enough = true;
    ui.text(x, yy, 13, "CAST", Yui.HEAD, false); for (int q = 0; q < QTY.length; q++) if (btn(ui, x + 60 + q * 62, yy - 4, 56, 26, "x" + QTY[q], OAK, q == qtyIdx, 13)) qtyIdx = q; yy += 32;
    ui.text(x, yy, 12, String.format(Locale.ROOT, "metal: %.0f q. of %s, %.0f from your stock", nd[0], m.name.toLowerCase(), nd[3]), Ui.CREAM, false); yy += 17;
    ui.text(x, yy, 12, nd[2] > 0 ? String.format(Locale.ROOT, "buy the other %.0f q. (%.0f gold)", nd[2], nd[2] * m.price) : "stock covers it: only the labour is paid", nd[2] > 0 ? DIM : new double[] { 150, 230, 150 }, false); yy += 17;
    ui.text(x, yy, 12, "gold: " + (long) nd[1] + (Shop.INFINITE ? "  (free while testing)" : ""), Ui.CREAM, false); yy += 17; ui.text(x, yy, 12, String.format(Locale.ROOT, "forge time: %.0f days", Forge.daysFor(sel, n)), Ui.CREAM, false); yy += 24;
    if (btn(ui, x, yy, RW - 32, 40, "CAST " + n + " x " + sel.name, s.ok && enough ? Yui.GREEN : new double[] { 70, 60, 50 }, false, 15)) { String r = Roster.R.cast(sel, n); if (r.isEmpty()) { say("The furnace is lit: " + n + " x " + sel.name + " in " + (int) Forge.daysFor(sel, n) + " days."); } else say(r); } yy += 56;
    ui.text(x, yy, 13, "IN THE FORGE", Yui.HEAD, false); yy += 20;
    if (Roster.R.forgeQ.isEmpty()) ui.text(x, yy, 12, "Nothing is being cast.", DIM, false);
    for (Forge.Job j : Roster.R.forgeQ) { Forge.Gun g = Forge.bySlot(j.slot); if (g == null || yy > 660) continue; ui.text(x, yy, 12, j.n + " x " + g.name, Ui.CREAM, false); ui.gauge(x + 150, yy + 2, 120, 10, 1 - j.days / Math.max(0.01, j.total), new double[] { 220, 150, 50 }, new double[] { 22, 30, 20 }, Ui.EDGE, 1); ui.text(x + 276, yy, 11, String.format(Locale.ROOT, "%.0fd", Math.ceil(j.days)), DIM, false); yy += 20; }
    int rdy = 0; for (int v : Roster.R.ready.values()) rdy += v; if (rdy > 0) ui.text(x, yy + 4, 12, rdy + " finished gun(s) on the way to the warehouse", new double[] { 150, 230, 150 }, false);
  }
  private void meltDown(int n) {
    if (sel == null || y.host == null || n < 1) return; int have = y.host.cannonStock(sel.slot); n = Math.min(n, have); if (n < 1) { say("None of those in the warehouse."); return; }
    y.host.takeCannons(sel.slot, n); double q = Roster.R.melt(sel, n); say(String.format(Locale.ROOT, "Melted %d x %s: +%.0f quintals of %s.", n, sel.name, q, Forge.metal(sel.metal).name.toLowerCase()));
  }
}
