package cp.yard;

import cp.app.Ui;
import java.util.*;

/** A small immediate-mode panel toolkit on top of Ui: a scrolling column of titles, hints, buttons, grids, sliders and text fields. */
public final class Yui {
  public static final double[] BG = { 40, 28, 18 }, BORDER = { 178, 134, 58 }, WHITE = { 240, 230, 190 }, HEAD = { 236, 208, 132 }, TITLE = { 255, 232, 156 }, HINT = { 236, 226, 186 },
      BTN = { 43, 95, 143 }, BTN_ON = { 184, 121, 31 }, BTN_HOT = { 66, 120, 172 }, GREEN = { 47, 122, 76 }, RED = { 138, 58, 47 }, BLUE2 = { 58, 95, 138 }, BROWN = { 122, 90, 47 }, INK = { 20, 30, 48 };
  public final Ui ui; public YIn in; public double scroll;
  double px, py, pw, ph, cur, contentH; public boolean hover;
  String activeSlider, focusField; int caret;
  public boolean sliderStarted, sliderChanged, sliderEnded;
  public static boolean focusIs(String id) { return id.equals(focusId); }
  public static String focusId;           // the text field that owns the keyboard (shared by all panels)
  static final double CW = 0.57;

  public Yui(Ui ui) { this.ui = ui; }

  public void begin(YIn in, double x, double y, double w, double h) {
    this.in = in; px = x; py = y; pw = w; ph = h; cur = 14; sliderStarted = sliderChanged = sliderEnded = false;
    hover = Ui.in(in.mx, in.my, x, y, w, h);
    if (hover && in.wheel != 0) { scroll += Math.signum(in.wheel) * 60; in.wheel = 0; }
    if (flat) { MX = 10; ui.rect(x, y, w, h, Ui.CHROME, 255); ui.rect(x, y, w, 1, Ui.RULE, 255); ui.rect(x, y + h - 1, w, 1, Ui.RULE, 255); ui.rect(x, y, 1, h, Ui.RULE, 255); ui.rect(x + w - 1, y, 1, h, Ui.RULE, 255); ui.rect(x + 1, y + 1, w - 2, 1, Ui.RULE_LO, 200); } else { MX = 20; ui.panel(x, y, w, h, 255); }
  }
  public void end() {
    contentH = cur + 8; double max = Math.max(0, contentH - ph + 30); scroll = Math.max(0, Math.min(scroll, max));
    if (max > 0) { double bh = Math.max(24, ph * ph / contentH), by = py + (ph - bh) * (scroll / max); ui.rect(px + pw - 12, py + 22, 4, ph - 44, Ui.P_WELL, 200); ui.rect(px + pw - 12, by + 8 * (1 - scroll / max), 4, Math.max(12, bh - 16), Ui.P_LINE, 240); }
  }
  boolean vis(double h) { double y = py + 6 + cur - scroll, t = MX < 20 ? 4 : 14; return y >= py + t && y + h <= py + ph - t; }
  double y0() { return py + 6 + cur - scroll; }
  double MX = 20;       // the trim of the panel is about this deep: nothing is drawn on it (a flat panel needs only a small margin)
  /** the next panels are flat (a thin brass rule round a dark ink ground, no carved frame) */
  public static boolean flat;
  double inner() { return pw - 2 * MX; }

  public void space(double h) { cur += h; }
  public void sep() { if (vis(6)) { ui.rect(px + MX, y0() + 3, pw - 2 * MX, 1, Ui.RULE_LO, 255); ui.rect(px + MX, y0() + 4, pw - 2 * MX, 1, Ui.RULE, 120); } cur += 8; }
  public void title(String s) { if (vis(16)) ui.heading(px + MX, y0(), 15, s, TITLE, false); cur += 19; }
  public void head(String s) { cur += 4; if (vis(14)) ui.text(px + MX, y0(), 12, s, HEAD, false); cur += 15; }
  public void label(String s, double[] col) { if (vis(14)) ui.text(px + MX, y0(), 11, s, col, false); cur += 14; }
  public static List<String> wrap(String s, double width, double size) {
    ArrayList<String> out = new ArrayList<>();
    for (String para : s.split("\n", -1)) {
      String line = ""; for (String w : para.split(" ")) { if (line.isEmpty()) line = w; else if (cp.app.Ui.textWidth(line + " " + w, size) <= width) line += " " + w; else { out.add(line); line = w; } } out.add(line);
    }
    return out;
  }
  public void hint(String s) { hint(s, HINT, 11.5); }
  public void hint(String s, double[] col, double size) {
    List<String> ls = wrap(s, inner(), size); double lh = size * 1.3 + 1.5;
    for (String l : ls) { if (vis(lh)) ui.text(px + MX, y0(), size, l, col, false); cur += lh; }
    cur += 2;
  }
  boolean click(double x, double y, double w, double h) { return in.pressed && hover && Ui.in(in.mx, in.my, x, y, w, h) && in.my >= py && in.my <= py + ph; }
  boolean hot(double x, double y, double w, double h) { return hover && Ui.in(in.mx, in.my, x, y, w, h); }

  /** tests: every button drawn this frame (label, x, y, w, h) */
  public static java.util.List<Object[]> TRACE;
  void button(double x, double y, double w, double h, String label, double[] bg, boolean on, double size) {
    if (TRACE != null) TRACE.add(new Object[] { label, x, y, w, h, y >= py && y + h <= py + ph });
    boolean hot = hot(x, y, w, h), down = hot && in.down;
    ui.plate(x, y, w, h, bg, on, hot, down);
    List<String> ls = wrap(label, w - (w >= 110 ? 22 : 12), size); double inn = w >= 110 && h >= 30 ? 49 * Math.min(0.4, h / 230) * 0.8 + 2 : 3; if (ls.size() > 1) size = Math.max(8.5, Math.min(size, (h - 2 * inn) / ls.size() - 3)); double ty = y + (h - ls.size() * (size + 3)) / 2 + 1 + (down ? 1 : 0);
    for (String l : ls) { ui.text(x + w / 2, ty, size, l, Ui.CREAM, true); ty += size + 3; }
  }
  int lines(String label, double w, double size) { return wrap(label, w - (w >= 110 ? 22 : 12), size).size(); }
  public boolean btn(String label) { return btn(label, BTN, false); }
  public boolean btn(String label, double[] bg, boolean on) {
    double w = inner(), size = 12; int nl = lines(label, w, size); double h = Math.max(22, nl * (size + 3) + 8 + (nl > 1 ? 16 : 0));
    boolean hit = false;
    if (vis(h)) { double x = px + MX, y = y0(); button(x, y, w, h, label, bg, on, size); hit = click(x, y, w, h); }
    cur += h + 3; return hit;
  }
  /** a grid of equal buttons; returns the index clicked or -1; on = highlighted index (or -1) */
  public int grid(String[] labels, int cols, int on) {
    double gap = 3, w = (inner() - gap * (cols - 1)) / cols, size = 12; int rows = (labels.length + cols - 1) / cols, hit = -1;
    for (int r = 0; r < rows; r++) {
      int mxl = 1; for (int c = 0; c < cols; c++) { int i = r * cols + c; if (i < labels.length) mxl = Math.max(mxl, lines(labels[i], w, size)); }
      double h = Math.max(22, mxl * (size + 3) + 8 + (mxl > 1 ? (w >= 110 ? 16 : 6) : 0));
      if (vis(h)) for (int c = 0; c < cols; c++) { int i = r * cols + c; if (i >= labels.length) break; double x = px + MX + c * (w + gap), y = y0(); button(x, y, w, h, labels[i], BTN, i == on, size); if (click(x, y, w, h)) hit = i; }
      cur += h + gap;
    }
    return hit;
  }
  /** colour swatches in a grid; returns the index clicked or -1 */
  public int swatches(double[][] cols, int perRow, int on) {
    double gap = 3, w = (inner() - gap * (perRow - 1)) / perRow, h = 18; int hit = -1, rows = (cols.length + perRow - 1) / perRow;
    for (int r = 0; r < rows; r++) {
      if (vis(h)) for (int c = 0; c < perRow; c++) { int i = r * perRow + c; if (i >= cols.length) break; double x = px + MX + c * (w + gap), y = y0(); ui.box(x, y, w, h, cols[i], 255, i == on ? Ui.BRASS_HI : Ui.EDGE, i == on ? 2 : 1); if (click(x, y, w, h)) hit = i; }
      cur += h + gap;
    }
    return hit;
  }
  public void swatch(double[] col, String text) {
    if (vis(16)) { ui.box(px + MX, y0(), inner(), 14, col == null ? WHITE : col, 255, Ui.EDGE, 1); }
    cur += 18; if (text != null) label(text, new double[] { 207, 230, 251 });
  }
  /** horizontal slider; returns the (possibly changed) value. started / changed / ended describe this frame's interaction */
  public double slider(String id, String label, double v, double lo, double hi, double step, String fmt) {
    double h = 22; sliderStarted = sliderChanged = sliderEnded = false;
    if (vis(h)) {
      double x = px + MX, y = y0(), lw = label == null ? 0 : 14, tw = 40, bw = inner() - lw - tw - 6, bx = x + lw + 2;
      if (label != null) ui.text(x, y + 3, 11, label, HEAD, false);
      ui.inset(bx, y + 8, bw, 6, false);
      double f = (v - lo) / (hi - lo); f = Math.max(0, Math.min(1, f)); ui.plate(bx + f * bw - 4, y + 3, 8, 16, new double[] { 43, 95, 143 }, false, id.equals(activeSlider), id.equals(activeSlider));
      ui.text(bx + bw + 6, y + 4, 11, String.format(fmt, v), TITLE, false);
      if (in.pressed && hover && Ui.in(in.mx, in.my, bx - 4, y, bw + 8, h)) { activeSlider = id; sliderStarted = true; }
      if (id.equals(activeSlider)) {
        if (in.down) { double nf = Math.max(0, Math.min(1, (in.mx - bx) / bw)), nv = lo + nf * (hi - lo); nv = Math.round(nv / step) * step; nv = Math.max(lo, Math.min(hi, nv)); if (nv != v) { v = nv; sliderChanged = true; } }
        else { activeSlider = null; sliderEnded = true; }
      }
    } else if (id.equals(activeSlider) && !in.down) { activeSlider = null; sliderEnded = true; }
    cur += h + 1; return v;
  }
  /** a one-line text field; returns the text. Enter / clicking elsewhere leaves it; ended = true on the frame it lost the keyboard */
  public boolean fieldEnded;
  public String field(String id, String text, int maxLen) {
    double h = 22; fieldEnded = false;
    if (vis(h)) {
      double x = px + MX, y = y0(), w = inner(); boolean foc = id.equals(focusId);
      ui.inset(x, y, w, h - 2, foc);
      ui.text(x + 4, y + 4, 12, text + (foc && (System.currentTimeMillis() / 400) % 2 == 0 ? "|" : ""), WHITE, false);
      if (in.pressed && hover) { if (Ui.in(in.mx, in.my, x, y, w, h)) focusId = id; else if (foc) { focusId = null; fieldEnded = true; } }
      if (id.equals(focusId)) {
        in.textFocus = true;
        for (int i = 0; i < in.typed.length(); i++) { char c = in.typed.charAt(i); if (c >= 32 && c < 127 && text.length() < maxLen) text += c; }
        if (in.edge.contains(8) && text.length() > 0) text = text.substring(0, text.length() - 1);
        if (in.edge.contains(10)) { focusId = null; fieldEnded = true; }
      }
    }
    cur += h + 1; return text;
  }
  /** a collapsible section header: click it to fold or unfold; returns the new open state */
  public boolean sect(String title, boolean open) {
    double h = 20; if (vis(h)) { double x = px + MX, y = y0(), w = inner(); boolean hot = hover && Ui.in(in.mx, in.my, x, y, w, h);
      ui.rect(x, y, w, h - 2, hot ? new double[] { 60, 78, 104 } : new double[] { 44, 58, 80 }, 255); ui.text(x + 5, y + 3, 12, (open ? "v  " : ">  ") + title, HEAD, false);
      if (hot && in.pressed) { in.pressed = false; open = !open; } }
    cur += h + 2; return open;
  }
  /** a row of small labelled fields side by side; returns the texts, fieldIdx = the field that just lost the keyboard (-1 none) */
  public int fieldIdx = -1;
  public String[] fields(String[] ids, String[] labels, String[] texts, int maxLen) {
    double h = 22; fieldEnded = false; fieldIdx = -1; String[] r = texts.clone(); int nn = ids.length;
    if (vis(h)) {
      double gap = 4, w = (inner() - gap * (nn - 1)) / nn, y = y0();
      for (int i = 0; i < nn; i++) { double x = px + MX + i * (w + gap); boolean foc = ids[i].equals(focusId); double lw = Ui.textWidth(labels[i], 10) + 8;
        ui.inset(x, y, w, h - 2, foc); ui.text(x + 4, y + 5, 10, labels[i], new double[] { 150, 170, 200 }, false); ui.text(x + lw, y + 4, 12, r[i] + (foc && (System.currentTimeMillis() / 400) % 2 == 0 ? "|" : ""), WHITE, false);
        if (in.pressed && hover) { if (Ui.in(in.mx, in.my, x, y, w, h)) { focusId = ids[i]; in.pressed = false; } else if (foc) { focusId = null; fieldEnded = true; fieldIdx = i; } }
        if (ids[i].equals(focusId)) { in.textFocus = true;
          for (int k = 0; k < in.typed.length(); k++) { char c = in.typed.charAt(k); if (c >= 32 && c < 127 && r[i].length() < maxLen) r[i] += c; }
          if (in.edge.contains(8) && r[i].length() > 0) r[i] = r[i].substring(0, r[i].length() - 1);
          if (in.edge.contains(10) || in.edge.contains(9)) { focusId = null; fieldEnded = true; fieldIdx = i; } } }
    }
    cur += h + 1; return r;
  }
  // ---- floating menus: the one shared pop-up (drop-down lists and the right-click menu); drawn last by drawMenu so it sits on top
  public static final class Menu {
    public String id; public boolean fresh = true; public double x, y, w = 250, scroll; public final ArrayList<String[]> rows = new ArrayList<>();   // {kind (i item / h header / s separator), key, label, on (1/0), enabled (1/0)}
    public Menu item(String key, String label, boolean on) { rows.add(new String[] { "i", key, label, on ? "1" : "0", "1" }); return this; }
    public Menu item(String key, String label, boolean on, boolean enabled) { rows.add(new String[] { "i", key, label, on ? "1" : "0", enabled ? "1" : "0" }); return this; }
    public Menu head(String label) { rows.add(new String[] { "h", "", label, "0", "0" }); return this; }
    double rowH(String[] r) { return r[0].equals("h") ? 17 : 21; }
    double height() { double h = 8; for (String[] r : rows) h += rowH(r); return Math.min(h, 470); }
    double contentH() { double h = 8; for (String[] r : rows) h += rowH(r); return h; }
  }
  public static Menu menu; public static String pickId, pickKey;
  public static boolean menuHit(double mx, double my) { return menu != null && Ui.in(mx, my, menu.x - 2, menu.y - 2, menu.w + 4, menu.height() + 4); }
  /** show a menu at (x, y), kept on screen */
  public static void openMenu(Menu m, double x, double y) { m.x = Math.max(6, Math.min(x, 1274 - m.w)); m.y = Math.max(6, Math.min(y, 714 - m.height())); menu = m; }
  /** draws and runs the open menu; call once per frame after everything else */
  public static void drawMenu(Ui ui, YIn in) {
    Menu m = menu; if (m == null) return;
    double h = m.height(), maxS = Math.max(0, m.contentH() - h); boolean inside = Ui.in(in.mx, in.my, m.x, m.y, m.w, h);
    if (inside && in.wheel != 0) { m.scroll = Math.max(0, Math.min(maxS, m.scroll + Math.signum(in.wheel) * 44)); in.wheel = 0; }
    boolean was = !m.fresh; m.fresh = false;
    if (was && in.pressed && !inside) { menu = null; return; }
    if (was && in.edge.contains(27)) { menu = null; return; }
    ui.panel(m.x, m.y, m.w, h, 255);
    double y = m.y + 4 - m.scroll; String hit = null;
    for (String[] r : m.rows) {
      double rh = m.rowH(r); boolean vis = y >= m.y + 3 && y + rh <= m.y + h - 3;
      if (vis) {
        if (r[0].equals("h")) { ui.text(m.x + 10, y + 3, 10.5, r[2], HEAD, false); ui.rect(m.x + 8, y + rh - 2, m.w - 16, 1, Ui.RULE_LO, 255); }
        else {
          boolean en = r[4].equals("1"), hot = en && Ui.in(in.mx, in.my, m.x + 5, y, m.w - 10, rh - 1);
          ui.plate(m.x + 5, y, m.w - 10, rh - 1, BTN, r[3].equals("1"), hot, hot && in.down);
          ui.text(m.x + m.w / 2, y + 4, 12, r[2], en ? Ui.CREAM : new double[] { 140, 128, 108 }, true);
          if (hot && in.pressed && was) hit = r[1];
        }
      }
      y += rh;
    }
    if (maxS > 0) { double bh = Math.max(20, h * h / m.contentH()), by = m.y + 4 + (h - 8 - bh) * (m.scroll / maxS); ui.rect(m.x + m.w - 7, m.y + 6, 3, h - 12, new double[] { 20, 12, 6 }, 170); ui.rect(m.x + m.w - 7, by, 3, bh, Ui.BRASS_HI, 240); }
    if (hit != null) { pickId = m.id; pickKey = hit; menu = null; }
  }
  /** a drop-down: a button that opens the floating list; returns the picked index, -2 if none this frame */
  public int dropdown(String id, String[] items, int cur0) {
    String shown = cur0 >= 0 && cur0 < items.length ? items[cur0] : "(none)"; int pick = -2;
    if (id.equals(pickId)) { try { pick = Integer.parseInt(pickKey); } catch (NumberFormatException e) { pick = -2; } pickId = null; pickKey = null; }
    boolean isOpen = menu != null && id.equals(menu.id);
    double by = y0();
    if (btn(shown + (isOpen ? "  ^" : "  v"), BTN, false)) {
      if (isOpen) menu = null;
      else {
        Menu m = new Menu(); m.id = id; m.w = 310; for (int i = 0; i < items.length; i++) m.item(String.valueOf(i), items[i], i == cur0);
        double x = px + pw + 6; if (x + m.w > 1274) x = px - m.w - 6; openMenu(m, x, by);
        double sel = 0; for (int i = 0; i < cur0 && i < m.rows.size(); i++) sel += m.rowH(m.rows.get(i)); m.scroll = Math.max(0, Math.min(Math.max(0, m.contentH() - m.height()), sel - m.height() / 2));
      }
    }
    return pick;
  }
}
