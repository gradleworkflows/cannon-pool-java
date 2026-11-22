package cp.yard;

import cp.*;
import cp.app.Ui;
import java.util.*;

/** The decorating screen of the forge: pictures (SVG, or images turned into outlines) wrapped round the barrel, engraved into the metal or raised from it. Pick one on the barrel and drag it along and round;
 *  the barrel is round, so a picture turned toward the edge narrows and bends. Size, turn and depth have sliders; any number of pictures, each can be deleted. */
final class YardDecor {
  final YardForge f; final Yard y; Decal sel; String sdrag, notice = ""; int[] pv; double pvAt; boolean dirty = true, moving; double offX; String[] files = new String[0]; double fileScroll;
  YardDecor(YardForge f) { this.f = f; this.y = f.y; }
  static final double[] DIM = YardForge.DIM, OAK = YardForge.OAK;

  void enter() { dirty = true; sel = f.sel != null && !f.sel.decals.isEmpty() ? f.sel.decals.get(0) : null; refresh(); }
  void refresh() { files = y.host == null ? new String[0] : y.host.decalFiles(); if (files == null) files = new String[0]; }
  void changed() { dirty = true; }
  void finish() { if (f.sel != null) Forge.rebuild(f.sel); }

  /** add a picture from a file of the decals folder */
  void load(String name) {
    Forge.Gun g = f.sel; if (g == null || y.host == null) return; if (g.decals.size() >= Decal.MAX_DECALS) { notice = "At most " + Decal.MAX_DECALS + " pictures on a barrel: delete one first."; return; }
    String base = name.replaceAll("\\.[^.]*$", ""); String low = name.toLowerCase(); Decal d = null;
    try { if (low.endsWith(".svg")) { String t = y.host.decalText(name); d = t == null ? null : Decal.fromSvg(t, base); } else { int[] p = y.host.decalPixels(name); d = p == null ? null : Decal.fromImage(Arrays.copyOfRange(p, 2, p.length), p[0], p[1], base); } } catch (RuntimeException e) { d = null; }
    if (d == null) { notice = "Could not read a picture from " + name + "."; return; }
    double L = g.len(), r = Math.max(2, g.r(L * 0.5)); d.w = Math.max(4, Math.min(Math.min(L * 0.4, r * 2.2), r * 2.2 / Math.max(1, d.asp))); d.x = Math.max(g.breech + d.w / 2, Math.min(L - d.w / 2, L * 0.5)); d.ang = 0; d.depth = 0.5; g.decals.add(d); sel = d; notice = "Added " + base + " (" + d.points() + " points)."; changed(); finish();
  }

  /** a slider: returns the new value while it is being dragged, else NaN */
  double slider(Ui ui, String id, double x, double y0, double w, String label, double v, double lo, double hi, String shown) {
    YIn in = this.y.in; ui.text(x, y0, 11.5, label + "   " + shown, Yui.HEAD, false); double ty = y0 + 20; ui.rect(x, ty - 2, w, 4, new double[] { 20, 12, 6 }, 255); ui.rect(x, ty - 1, w, 1, new double[] { 90, 66, 34 }, 200);
    double t = (v - lo) / (hi - lo); t = Math.max(0, Math.min(1, t)); ui.box(x + t * w - 5, ty - 8, 10, 16, id.equals(sdrag) ? new double[] { 255, 230, 140 } : new double[] { 190, 150, 70 }, 255, new double[] { 20, 12, 6 }, 1);
    if (in.pressed && Ui.in(in.mx, in.my, x - 8, ty - 11, w + 16, 22)) sdrag = id;
    if (id.equals(sdrag)) { if (!in.down) { sdrag = null; finish(); return Double.NaN; } return lo + Math.max(0, Math.min(1, (in.mx - x) / w)) * (hi - lo); }
    return Double.NaN;
  }

  void draw(Ui ui) {
    YIn in = y.in; Forge.Gun g = f.sel; double X = YardForge.CX, W = YardForge.CW, Y = YardForge.CY; ui.panel(X - 8, Y - 6, W + 16, 706 - Y, 238);
    if (g == null) return; boolean lock = f.locked();
    ui.text(X + 8, Y, 14, "DECORATE: " + g.name, Yui.HEAD, false);
    if (f.btn(ui, X + W - 150, Y - 2, 146, 24, "BACK TO THE FORGE", Yui.GREEN, false, 11)) { f.decor = false; finish(); return; }
    ui.text(X + 8, Y + 20, 11, lock ? "LOCKED: this design was cast. Copy it to change it." : "Drag a picture on the barrel to move it along and round; near the edge it narrows and bends.", lock ? YardForge.WARN : Yui.HINT, false);
    // the barrel
    double py = Y + 40, ph = 196; ui.rect(X, py, W, ph, new double[] { 30, 19, 12 }, 255); ui.rect(X, py + ph * 0.62, W, ph * 0.38, new double[] { 20, 12, 8 }, 110);
    if (dirty && (!(in.down && (moving || sdrag != null)) || System.currentTimeMillis() - pvAt > 130)) { pv = Forge.preview(g); dirty = false; pvAt = System.currentTimeMillis(); }
    double sc = 1, ix = X, iy = py, L = g.len();
    if (pv != null) { sc = Math.min(Math.min((W - 20) / pv[0], (ph - 16) / pv[1]), 8.0); double w = pv[0] * sc, h = pv[1] * sc; ix = X + (W - w) / 2; iy = py + (ph - h) / 2; ui.image("can:forgedec", ix, iy, w, h, 255); }
    double k = sc * Forge.S;                                                       // screen px per game px
    double bx = ix + (pv == null ? 0 : pv[2] * sc), by = iy + (pv == null ? 0 : pv[3] * sc);            // the screen position of game x = 0 and the axis
    // a frame round the selected picture (where it lies on the barrel)
    for (Decal d : g.decals) if (d == sel) {
      double rd = Math.max(1, g.r(Math.max(0, Math.min(L, d.x)))), th = Math.toRadians(d.ang), cy = by + Math.sin(th) * rd * k, cx = bx + d.x * k, hw = d.w / 2 * k, hh = Math.min(rd * k, d.w * d.asp / 2 * k * Math.max(0.2, Math.cos(th)));
      double[] c = { 255, 230, 120 }; ui.rect(cx - hw, cy - hh, 2 * hw, 1.5, c, 200); ui.rect(cx - hw, cy + hh, 2 * hw, 1.5, c, 200); ui.rect(cx - hw, cy - hh, 1.5, 2 * hh, c, 200); ui.rect(cx + hw, cy - hh, 1.5, 2 * hh, c, 200);
    }
    // pick and drag on the barrel
    if (!lock && pv != null) {
      boolean inside = Ui.in(in.mx, in.my, X, py, W, ph); double gx = (in.mx - bx) / k, gy = (in.my - by) / k; double rr = Math.max(1, g.r(Math.max(0, Math.min(L, gx)))), ang = Math.toDegrees(Math.asin(Math.max(-0.97, Math.min(0.97, gy / rr))));
      if (inside && in.pressed) { Decal hit = null; double best = 1e9; for (Decal d : g.decals) { double dx = Math.abs(gx - d.x) / (d.w / 2), da = Math.abs(ang - d.ang) / Math.max(8, Math.toDegrees(d.w * d.asp / 2 / rr)); double q = Math.max(dx, da); if (q < 1.15 && q < best) { best = q; hit = d; } } if (hit != null) { sel = hit; moving = true; offX = hit.x - gx; } }
      if (moving) { if (!in.down) { moving = false; finish(); } else if (sel != null) { sel.x = Math.max(g.breech * 0.5, Math.min(L, gx + offX)); sel.ang = Math.max(-80, Math.min(80, ang)); changed(); } }
    }
    ui.text(X + 8, py + 4, 10.5, String.format(Locale.ROOT, "%.0f px long", L), DIM, false);
    // the list of pictures
    double ly = py + ph + 12, lw = 230; ui.text(X, ly, 12, "PICTURES (" + g.decals.size() + "/" + Decal.MAX_DECALS + ")", Yui.HEAD, false);
    for (int i = 0; i < g.decals.size(); i++) {
      Decal d = g.decals.get(i); double ry = ly + 18 + i * 25; boolean on = d == sel;
      if (f.btn(ui, X, ry, lw - 28, 23, d.name.length() > 22 ? d.name.substring(0, 21) + "…" : d.name, OAK, on, 11)) sel = d;
      if (!lock && f.btn(ui, X + lw - 24, ry, 24, 23, "x", new double[] { 140, 50, 40 }, false, 12)) { g.decals.remove(i); if (sel == d) sel = g.decals.isEmpty() ? null : g.decals.get(Math.min(i, g.decals.size() - 1)); changed(); finish(); break; }
    }
    if (g.decals.isEmpty()) ui.text(X, ly + 22, 11.5, "No pictures yet. Import one below.", DIM, false);
    // the controls of the selected picture
    double cx = X + lw + 20, cw = W - lw - 20;
    if (sel != null && g.decals.contains(sel) && !lock) {
      Decal d = sel; ui.text(cx, ly, 12, "SELECTED: " + d.name, Yui.HEAD, false);
      if (f.btn(ui, cx, ly + 18, 144, 26, "ENGRAVE (cut in)", OAK, !d.emboss, 11)) { d.emboss = false; changed(); finish(); }
      if (f.btn(ui, cx + 150, ly + 18, 140, 26, "RAISE (relief)", OAK, d.emboss, 11)) { d.emboss = true; changed(); finish(); }
      double hw = (cw - 14) / 2, v;
      v = slider(ui, "dsz", cx, ly + 52, hw, "SIZE", d.w, 2, 90, String.format(Locale.ROOT, "%.0f px", d.w)); if (!Double.isNaN(v)) { d.w = v; changed(); }
      v = slider(ui, "ddp", cx + hw + 14, ly + 52, hw, d.emboss ? "HEIGHT" : "DEPTH", d.depth, 0.02, 1, String.format(Locale.ROOT, "%.0f%%", d.depth * 100)); if (!Double.isNaN(v)) { d.depth = v; changed(); }
      v = slider(ui, "dtn", cx, ly + 90, hw, "TURN", d.rot, -180, 180, String.format(Locale.ROOT, "%.0f deg", d.rot)); if (!Double.isNaN(v)) { d.rot = Math.round(v); changed(); }
      v = slider(ui, "dal", cx + hw + 14, ly + 90, hw, "ALONG", d.x, 0, L, String.format(Locale.ROOT, "%.0f px", d.x)); if (!Double.isNaN(v)) { d.x = v; changed(); }
      v = slider(ui, "dar", cx, ly + 128, hw, "AROUND (up/down)", d.ang, -80, 80, String.format(Locale.ROOT, "%.0f deg", d.ang)); if (!Double.isNaN(v)) { d.ang = Math.round(v); changed(); }
      if (f.btn(ui, cx + hw + 14, ly + 130, 100, 24, "DELETE", new double[] { 140, 50, 40 }, false, 11)) { int i = g.decals.indexOf(d); g.decals.remove(d); sel = g.decals.isEmpty() ? null : g.decals.get(Math.min(i, g.decals.size() - 1)); changed(); finish(); }
      if (f.btn(ui, cx + hw + 120, 0 + ly + 130, 100, 24, "SVG TEXT", OAK, false, 11) && y.host != null) { String where = y.host.exportText(d.name.replaceAll("[^A-Za-z0-9_-]+", "_") + ".svg", d.toSvg()); notice = where == null ? "Not available here." : "Saved the outline as SVG: " + where; }
    } else if (lock) ui.text(cx, ly, 11.5, "Copy the design to decorate it.", YardForge.WARN, false);
    // import
    double fy = ly + 206; ui.rect(X, fy - 6, W, 1, new double[] { 90, 66, 34 }, 200); ui.text(X, fy, 12, "IMPORT A PICTURE", Yui.HEAD, false);
    if (f.btn(ui, X + 170, fy - 3, 90, 22, "REFRESH", OAK, false, 11)) refresh();
    String folder = y.host == null ? null : y.host.decalFolder(); ui.text(X + 270, fy, 10.5, folder == null ? "Not available here." : "Put .svg/.png/.jpg in " + folder, DIM, false);
    if (files.length == 0) ui.text(X, fy + 22, 11.5, "No picture files found.", DIM, false);
    int perRow = 3; double bw = (W - 8) / perRow;
    for (int i = 0; i < Math.min(files.length, 12); i++) { String n = files[i]; if (f.btn(ui, X + (i % perRow) * bw, fy + 20 + (i / perRow) * 26, bw - 6, 23, n.length() > 30 ? n.substring(0, 29) + "…" : n, OAK, false, 11) && !lock) load(n); }
    if (!notice.isEmpty()) ui.text(X, 706 - 16, 11.5, notice, new double[] { 255, 224, 150 }, false);
  }
}
