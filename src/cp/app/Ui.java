package cp.app;

import cp.draw.*;
import java.util.*;

/** Flat screen-space drawing for the HUD and the buttons: rectangles go into a Batch2 (screen px, y down), text is a list the renderer draws with its own font. */
public final class Ui {
  public static final class Text { public double x, y, size; public String s; public double[] col; public boolean center, head, fitted; }
  public final Batch2 rects = new Batch2(); public final ArrayList<Text> texts = new ArrayList<>();
  /** The safety net for every screen: a text that would run out of the button, the panel or the screen it was put on is set smaller (down to 8.5) and, if it still does not fit, cut with "..".
   *  Called once per frame by the renderer after all drawing; texts that were already fitted are left alone. */
  public void fitTexts() { fitTexts0(); if (AUDIT) audit(); }
  void fitTexts0() {
    for (int i = 0; i < texts.size(); i++) {
      Text t = texts.get(i); if (t.s == null || t.s.isEmpty() || t.fitted) continue; if (t.col == SHADOW) continue; t.fitted = true;
      double ay = t.y + t.size * 0.6, l = 4, r = 1276, top = 0, bot = 720; double[] best = null, bp = null; double ba = 1e18, bpa = 1e18;
      for (double[] p : platesDrawn) if (t.x >= p[0] && t.x <= p[0] + p[2] && ay >= p[1] && ay <= p[1] + p[3] && p[2] * p[3] < ba) { ba = p[2] * p[3]; best = p; }
      if (best != null) { double in = best[4]; l = best[0] + in; r = best[0] + best[2] - in; top = best[1] + in * 0.8; bot = best[1] + best[3] - in * 0.8; }
      else { for (double[] p : panelsDrawn) if (t.x >= p[0] && t.x <= p[0] + p[2] && ay >= p[1] && ay <= p[1] + p[3] && p[2] * p[3] < bpa) { bpa = p[2] * p[3]; bp = p; } if (bp != null) { double in = bp[4] + 3; l = bp[0] + in; r = bp[0] + bp[2] - in; top = bp[1] + in * 0.8; bot = bp[1] + bp[3] - in * 0.8; } }
      if (!t.center) for (double[] p : platesDrawn) if (p != best && p[0] > t.x + 4 && p[0] < r && t.y + t.size > p[1] + 2 && t.y < p[1] + p[3] - 2) r = Math.min(r, p[0] - 6);       // a button to its right: stop before it
      String[] lines = t.s.split("\\n"); double ox = t.x, oy = t.y, os = t.size; String old = t.s;
      if (!t.center && t.x < l && t.x > l - 40) t.x = l;                                  // not on the trim
      if (t.center && best != null && Math.abs(t.x - (best[0] + best[2] / 2)) < 40) t.x = best[0] + best[2] / 2;
      double room = t.center ? 2 * Math.min(t.x - l, r - t.x) : r - t.x; if (room < 24) room = 24;
      double w = 0; for (String ln : lines) w = Math.max(w, t.head ? headWidth(ln, t.size) : textWidth(ln, t.size));
      if (w > room) { double fs = Math.max(8.5, t.head ? t.size * room / w : Math.max(t.size * (best != null ? 0.85 : 0.75), t.size * room / w)); if (lines.length == 1 && !t.head && textWidth(t.s, fs) > room) t.s = clip(t.s, fs, room); t.size = fs; }
      if (best != null && lines.length > 1 && bot - top > 8 && t.size * 1.12 * lines.length > bot - top) t.size = Math.max(8.5, (bot - top) / (1.12 * lines.length));       // two lines in a button: smaller so both fit between the trims
      double hgt = t.size * 1.12 * lines.length; if (bot - top > hgt && (t.y + hgt > bot || t.y < top) && ay > top - 30 && ay < bot + 30) t.y = Math.max(top, Math.min(bot - hgt, t.y));    // not on the trim, up or down
      if (t.x != ox || t.y != oy || t.size != os || !t.s.equals(old)) { if (i > 0) { Text sh = texts.get(i - 1); if (sh.col == SHADOW && sh.s != null && sh.s.equals(old) && sh.size == os) { sh.size = t.size; sh.s = t.s; sh.x += t.x - ox; sh.y += t.y - oy; } } }
    }
  }
  static final boolean AUDIT = System.getenv("CP_TEXT_AUDIT") != null; static final java.util.HashSet<String> AUDITED = new java.util.HashSet<>();
  /** debugging aid (env CP_TEXT_AUDIT=1): prints every text that still leaves the screen or its plate after fitTexts */
  void audit() {
    for (Text t : texts) { if (t.s == null || t.col == SHADOW) continue; for (String ln : t.s.split("\n")) { double w = t.head ? headWidth(ln, t.size) : textWidth(ln, t.size), x0 = t.center ? t.x - w / 2 : t.x, x1 = x0 + w; double ay = t.y + t.size * 0.6, ba = 1e18; double[] pl = null;
      for (double[] p : platesDrawn) if (t.x >= p[0] && t.x <= p[0] + p[2] && ay >= p[1] && ay <= p[1] + p[3] && p[2] * p[3] < ba) { ba = p[2] * p[3]; pl = p; }
      String why = x0 < -1 || x1 > 1281 ? "screen" : pl != null && (x0 < pl[0] - 1 || x1 > pl[0] + pl[2] + 1) ? "plate" : null;
      if (why != null && AUDITED.add(ln)) System.out.println("TEXT " + why + " x=" + (int) x0 + ".." + (int) x1 + " y=" + (int) t.y + " size=" + String.format("%.1f", t.size) + " \"" + ln + "\""); } } }
  public void clear() { rects.clear(); texts.clear(); panelsDrawn.clear(); platesDrawn.clear(); }
  public void rect(double x, double y, double w, double h, double[] fill, double a) { rects.fill(new double[][] { { x, y }, { x + w, y }, { x + w, y + h }, { x, y + h } }, fill[0], fill[1], fill[2], a); }
  public void box(double x, double y, double w, double h, double[] fill, double a, double[] border, double bw) { rect(x - bw, y - bw, w + 2 * bw, h + 2 * bw, border, 255); rect(x, y, w, h, fill, a); }
  public void text(double x, double y, double size, String s, double[] col, boolean center) {
    if (col[0] * 0.3 + col[1] * 0.59 + col[2] * 0.11 > 120) { Text sh = new Text(); sh.x = x + 1; sh.y = y + 1; sh.size = size; sh.s = s; sh.col = SHADOW; sh.center = center; texts.add(sh); }   // light text on wood gets a dark edge
    Text t = new Text(); t.x = x; t.y = y; t.size = size; t.s = s; t.col = col; t.center = center; texts.add(t); }

  /** a heading: set in the title font (res/font/title.fnt) and centred or left-aligned like text() */
  public void heading(double x, double y, double size, String s, double[] col, boolean center) {
    Text sh = new Text(); sh.x = x + 1; sh.y = y + 1; sh.size = size; sh.s = s; sh.col = SHADOW; sh.center = center; sh.head = true; texts.add(sh);
    Text t = new Text(); t.x = x; t.y = y; t.size = size; t.s = s; t.col = col; t.center = center; t.head = true; texts.add(t); }
  // ---- the wooden-and-brass skin (look: wood panels, brass corner brackets, plank buttons)
  public static final double[] SHADOW = { 18, 9, 3 }, EDGE = { 22, 13, 6 }, BRASS = { 178, 134, 58 }, BRASS_HI = { 236, 200, 116 }, BRASS_LO = { 84, 56, 20 }, CREAM = { 240, 230, 190 };
  static double[][] quad(double x, double y, double w, double h) { return new double[][] { { x, y }, { x + w, y }, { x + w, y + h }, { x, y + h } }; }
  static final double[] ID = { 1, 0, 0, 1, 0, 0 };
  /** a wood texture (picture index in WOODS), 1 texel per pixel, tinted */
  /** a GUI picture (Art key gui:<name>) stretched over a rectangle */
  public void image(String name, double x, double y, double w, double h, double a) {
    if (PLANS && (name.equals("bg_hold") || name.equals("bg_lobby") || name.equals("bg_settings") || name.equals("menu_bg") || name.equals("menu_full") || name.equals("wiki_bg"))) { sheet(); return; }
    String key = name.indexOf(':') >= 0 ? name : "gui:" + name; cp.draw.Art.Tex T = cp.draw.Art.tex(key); if (T == null) return;
    rects.tex(quad(x, y, w, h), key, 255, 255, 255, a, new double[] { w / T.w, 0, 0, h / T.h, x, y }); }
  /** a GUI picture of size w x h centred on (cx, cy), turned by ang radians (clockwise on the screen), tinted (null = none) */
  public void imageRot(String name, double cx, double cy, double w, double h, double ang, double a, double[] tint) {
    String key = name.indexOf(':') >= 0 ? name : "gui:" + name; cp.draw.Art.Tex T = cp.draw.Art.tex(key); if (T == null) return;
    double c = Math.cos(ang), s = Math.sin(ang), hx = w / 2, hy = h / 2;
    double[][] P = { { cx + c * -hx - s * -hy, cy + s * -hx + c * -hy }, { cx + c * hx - s * -hy, cy + s * hx + c * -hy }, { cx + c * hx - s * hy, cy + s * hx + c * hy }, { cx + c * -hx - s * hy, cy + s * -hx + c * hy } };
    double sx = w / T.w, sy = h / T.h; rects.tex(P, key, tint == null ? 255 : tint[0], tint == null ? 255 : tint[1], tint == null ? 255 : tint[2], a, new double[] { c * sx, s * sx, -s * sy, c * sy, P[0][0], P[0][1] }); }
  /** a piece of a picture drawn on the screen at (ox, oy) with scale sc, turned by ang about the pivot (pvx, pvy): only the rectangle (rx, ry, rw, rh) of the screen layout is shown, so a moving part can be echoed
   *  at another angle over the photograph it belongs to */
  public void imageGhost(String name, double ox, double oy, double sc, double rx, double ry, double rw, double rh, double pvx, double pvy, double ang, double a) {
    String key = name.indexOf(':') >= 0 ? name : "gui:" + name; cp.draw.Art.Tex T = cp.draw.Art.tex(key); if (T == null) return;
    double c = Math.cos(ang), s = Math.sin(ang); double[][] R = { { rx, ry }, { rx + rw, ry }, { rx + rw, ry + rh }, { rx, ry + rh } }; double[][] P = new double[4][];
    for (int i = 0; i < 4; i++) { double dx = R[i][0] - pvx, dy = R[i][1] - pvy; P[i] = new double[] { pvx + c * dx - s * dy, pvy + s * dx + c * dy }; }
    // texel (u, v) is at screen (ox + u * sc, oy + v * sc) before the turn
    double[] m = { c * sc, s * sc, -s * sc, c * sc, pvx + c * (ox - pvx) - s * (oy - pvy), pvy + s * (ox - pvx) + c * (oy - pvy) };
    rects.tex(P, key, 255, 255, 255, a, m); }
  /** a soft dark patch under something standing on the chart */
  public void ellipseShadow(double x, double y, double r) { for (int i = 3; i >= 1; i--) { double rr = r * i / 3; double[][] p = new double[14][]; for (int k = 0; k < 14; k++) p[k] = new double[] { x + Math.cos(k * Math.PI / 7) * rr, y + 2 + Math.sin(k * Math.PI / 7) * rr * 0.25 }; rects.fill(p, 20, 14, 6, 40); } }
  /** a GUI picture mirrored left-right when flip is true */
  public void imageFlip(String key, double x, double y, double w, double h, boolean flip) {
    cp.draw.Art.Tex T = cp.draw.Art.tex(key); if (T == null) return;
    rects.tex(quad(x, y, w, h), key, 255, 255, 255, 255, flip ? new double[] { -w / T.w, 0, 0, h / T.h, x + w, y } : new double[] { w / T.w, 0, 0, h / T.h, x, y }); }
  /** like image, but multiplied by a colour (tint 0..255 per channel) */
  public void imageTint(String name, double x, double y, double w, double h, double[] tint, double a) {
    String key = "gui:" + name; cp.draw.Art.Tex T = cp.draw.Art.tex(key); if (T == null) return;
    rects.tex(quad(x, y, w, h), key, tint[0], tint[1], tint[2], a, new double[] { w / T.w, 0, 0, h / T.h, x, y }); }
  public void wood(double x, double y, double w, double h, int idx, double[] tint, double a) { rects.tex(quad(x, y, w, h), "wood:" + idx, tint[0], tint[1], tint[2], a, ID); }
  /** a brass corner bracket; (fx, fy) mirror it so one picture serves all four corners */
  public void corner(double x, double y, double size, String name, boolean fx, boolean fy) {
    double s = size / 106.0; double[] m = { fx ? -s : s, 0, 0, fy ? -s : s, fx ? x + size : x, fy ? y + size : y };
    rects.tex(quad(x, y, size, size), "gui:" + name, 255, 255, 255, 255, m);
  }
  /** draw part (sx0,sy0)-(sx1,sy1) of a GUI picture stretched into the rectangle (dx,dy,dw,dh) */
  public void part(String name, double sx0, double sy0, double sx1, double sy1, double dx, double dy, double dw, double dh) {
    String key = "gui:" + name; cp.draw.Art.Tex T = cp.draw.Art.tex(key); if (T == null || dw <= 0 || dh <= 0) return;
    double a = dw / (sx1 - sx0), d = dh / (sy1 - sy0); rects.tex(quad(dx, dy, dw, dh), key, 255, 255, 255, 255, new double[] { a, 0, 0, d, dx - a * sx0, dy - d * sy0 }); }
  // ---- the gold ornament sheet (res/art/GUI_gold_sheet.png): four corners, a hexagonal bar frame and plain rails
  public boolean hasFrame() { return cp.draw.Art.tex("gui:gold") != null; }
  /** like part(), but the picture is turned a quarter: its x axis runs down the screen (for the vertical rails) */
  void partRot(String name, double sx0, double sy0, double sx1, double sy1, double dx, double dy, double dw, double dh) {
    String key = "gui:" + name; cp.draw.Art.Tex T = cp.draw.Art.tex(key); if (T == null || dw <= 0 || dh <= 0) return;
    double b = dh / (sx1 - sx0), c = dw / (sy1 - sy0); rects.tex(quad(dx, dy, dw, dh), key, 255, 255, 255, 255, new double[] { 0, b, c, 0, dx - c * sy0, dy - b * sx0 }); }
  static final double HB_Y0 = 488, HB_H = 179, HB_CAP = 115, HB_X0 = 760, HB_X1 = 1660;   // the hexagonal bar frame on the sheet
  /** the hexagonal gold bar around a wide, short rectangle: two end caps, plain rails, and an ornament in the middle when there is room */
  public void frameBar(double x, double y, double w, double h) {
    double s = h / HB_H, cw = Math.min(HB_CAP * s, w / 2.2), mid = 230 * s; boolean orn = w > 2 * cw + mid + 30 * s;
    if (orn) { part("gold", 885, HB_Y0, 1085, HB_Y0 + HB_H, x + cw, y, (w - 2 * cw - mid) / 2, h); part("gold", 1335, HB_Y0, 1535, HB_Y0 + HB_H, x + w / 2 + mid / 2, y, (w - 2 * cw - mid) / 2, h); part("gold", 1090, HB_Y0, 1330, HB_Y0 + HB_H, x + w / 2 - mid / 2, y, mid, h); }
    else part("gold", 885, HB_Y0, 1085, HB_Y0 + HB_H, x + cw, y, w - 2 * cw, h);
    part("gold", HB_X0, HB_Y0, HB_X0 + HB_CAP, HB_Y0 + HB_H, x, y, cw, h); part("gold", HB_X1 - HB_CAP, HB_Y0, HB_X1, HB_Y0 + HB_H, x + w - cw, y, cw, h); }
  // ---- the ornate wooden plates (res/art/GUI_plates.png: brown, red and green, 425 x 211 each): corners, edges with their centre ornament kept at full size, stretched wood in the middle
  static final double[][] PLATE = { { 36, 40 }, { 36, 279 }, { 36, 520 } }; static final double PW = 425, PH = 211, PCW = 105, PCH = 90, PSHELL = 100, PFLEUR = 80;
  /** debug: every panel and plate drawn this frame (x, y, w, h, border depth) so a test can find buttons that touch a panel's gold trim */
  public final ArrayList<double[]> panelsDrawn = new ArrayList<>(), platesDrawn = new ArrayList<>();
  public boolean hasPlates() { return cp.draw.Art.tex("gui:plates") != null || cp.draw.Art.tex("gui:kit") != null; }
  void partT(double sx0, double sy0, double sx1, double sy1, double dx, double dy, double dw, double dh, double[] t) {
    String key = "gui:plates"; cp.draw.Art.Tex T = cp.draw.Art.tex(key); if (T == null || dw <= 0.01 || dh <= 0.01) return;
    double a = dw / (sx1 - sx0), d = dh / (sy1 - sy0); rects.tex(quad(dx, dy, dw, dh), key, t[0], t[1], t[2], 255, new double[] { a, 0, 0, d, dx - a * sx0, dy - d * sy0 }); }
  static final double PED = 50;   // how deep the gold rail band is, in picture pixels
  // ---- the ornament kit (res/art/GUI_kit.png: corners, top / bottom strips with their flourish, side ornaments and a wood patch; brown, red, green stacked 280 px apart)
  static final double KH = 280;
  void kp(double sx0, double sy0, double sx1, double sy1, double dx, double dy, double dw, double dh, double[] t) {
    String key = "gui:kit"; cp.draw.Art.Tex T = cp.draw.Art.tex(key); if (T == null || dw <= 0.01 || dh <= 0.01) return;
    double a = dw / (sx1 - sx0), d = dh / (sy1 - sy0); rects.tex(quad(dx, dy, dw, dh), key, t[0], t[1], t[2], 255, new double[] { a, 0, 0, d, dx - a * sx0, dy - d * sy0 }); }
  void kitTileX(double sx0, double sx1, double sy0, double sy1, double dx, double dy, double dw, double dh, double s, double[] t) {
    double tw = (sx1 - sx0) * s; if (tw < 0.5 || dw <= 0) return; for (int i = 0; i * tw < dw; i++) { double w = Math.min(tw, dw - i * tw); kp(sx0, sy0, sx0 + (sx1 - sx0) * w / tw, sy1, dx + i * tw, dy, w, dh, t); } }
  /** the top rail's plain strip turned a quarter and repeated down a side (outer edge left, or right when `right`) */
  void kitSide(double sx0, double sx1, double sy0, double sy1, double dx, double dy, double dw, double dh, double s, boolean right, double[] t) {
    String key = "gui:kit"; if (cp.draw.Art.tex(key) == null || dh <= 0.01) return; double tl = (sx1 - sx0) * s; if (tl < 0.5) return;
    for (int j = 0; j * tl < dh; j++) { double h = Math.min(tl, dh - j * tl), y0 = dy + j * tl, c = right ? -s : s, e = right ? dx + s * sy1 : dx - s * sy0;
      rects.tex(quad(dx, y0, dw, h), key, t[0], t[1], t[2], 255, new double[] { 0, s, c, 0, e, y0 - s * sx0 }); } }
  boolean kitNoWood;
  void kit(double x, double y, double w, double h, int v, double s, double[] t) {
    double o = v * KH, cwd = 85 * s, chd = 78 * s, th = 49 * s, ov = 10 * s;
    // wood: a small patch repeated, every other tile mirrored
    double k = Math.max(0.4, s * 1.2), tw = 118 * k, tht = 109 * k, wx = x + 42 * s, wy = y + 42 * s, ww = w - 84 * s, wh = h - 84 * s;
    if (!kitNoWood) for (int j = 0; j < 1000 && j * tht < wh; j++) for (int i = 0; i * tw < ww; i++) { double dw = Math.min(tw, ww - i * tw), dh = Math.min(tht, wh - j * tht), fx = dw / tw, fy = dh / tht; boolean mx = i % 2 == 1, my = j % 2 == 1;
      double a0 = mx ? 290 : 172, a1 = mx ? 290 - 118 * fx : 172 + 118 * fx, b0 = my ? 193 : 84, b1 = my ? 193 - 109 * fy : 84 + 109 * fy; kp(a0, b0 + o, a1, b1 + o, wx + i * tw, wy + j * tht, dw, dh, t); }
    // top and bottom: plain rail repeated, the flourish at full size in the middle
    double lend = 25 * s, fl = 122 * s, m = w - 2 * (cwd - 3 * ov) - 2 * lend;
    for (int e = 0; e < 2; e++) { double sy0 = e == 0 ? 12 : 212, sy1 = e == 0 ? 61 : 260, dy = e == 0 ? y : y + h - th, bx = x + cwd - 3 * ov;
      if (m >= fl + 8 * s) { double g = (m - fl) / 2; kp(123, sy0 + o, 148, sy1 + o, bx, dy, lend, th, t); kitTileX(148, 170, sy0 + o, sy1 + o, bx + lend, dy, g, th, s, t); kp(170, sy0 + o, 292, sy1 + o, bx + lend + g, dy, fl, th, t);
        kitTileX(292, 314, sy0 + o, sy1 + o, bx + lend + g + fl, dy, g, th, s, t); kp(314, sy0 + o, 339, sy1 + o, bx + lend + 2 * g + fl, dy, lend, th, t); }
      else if (m > 0) { kp(123, sy0 + o, 148, sy1 + o, bx, dy, lend, th, t); kitTileX(148, 170, sy0 + o, sy1 + o, bx + lend, dy, m, th, s, t); kp(314, sy0 + o, 339, sy1 + o, bx + lend + m, dy, lend, th, t); } }
    // left and right: the side piece repeated down the edge (a whole number of copies, each a touch stretched to fit)
    double top = y + chd - 3 * ov, len = h - 2 * (chd - 3 * ov), sw = 52 * s, one = 68 * s; int n = Math.max(1, (int) Math.round(len / one)); double each = len / n;
    for (int e = 0; e < 2; e++) for (int j = 0; j < n; j++) { if (e == 0) kp(20, 104 + o, 72, 172 + o, x, top + j * each, sw, each + 3 * s, t); else kp(391, 104 + o, 442, 172 + o, x + w - sw, top + j * each, sw, each + 3 * s, t); }
    kp(21, 14 + o, 106, 92 + o, x, y, cwd, chd, t); kp(356, 14 + o, 441, 92 + o, x + w - cwd, y, cwd, chd, t); kp(21, 181 + o, 107, 259 + o, x, y + h - chd, cwd, chd, t); kp(355, 181 + o, 441, 259 + o, x + w - cwd, y + h - chd, cwd, chd, t); }
  /** wood grain tiled (every other tile mirrored, so the joins do not show) over a rectangle */
  void woodTiles(double X, double Y, double x, double y, double w, double h, double k, double[] t) {
    double sx0 = X + 70, sy0 = Y + 62, sw = 170, sh = 66, tw = sw * k, th = sh * k;
    for (int j = 0; j * th < h; j++) for (int i = 0; i * tw < w; i++) {
      double dw = Math.min(tw, w - i * tw), dh = Math.min(th, h - j * th), fx = dw / tw, fy = dh / th; boolean mx = i % 2 == 1, my = j % 2 == 1;
      double a0 = mx ? sx0 + sw : sx0, a1 = mx ? sx0 + sw * (1 - fx) : sx0 + sw * fx, b0 = my ? sy0 + sh : sy0, b1 = my ? sy0 + sh * (1 - fy) : sy0 + sh * fy;
      partT(a0, b0, a1, b1, x + i * tw, y + j * th, dw, dh, t); } }
  /** a small picture piece repeated along x (tile width = its source width * s), the last one cut */
  void tileX(double sx0, double sx1, double sy0, double sy1, double dx, double dy, double dw, double dh, double s, double[] t) {
    double tw = (sx1 - sx0) * s; if (tw < 0.5 || dw <= 0) return; for (int i = 0; i * tw < dw; i++) { double w = Math.min(tw, dw - i * tw); partT(sx0, sy0, sx0 + (sx1 - sx0) * w / tw, sy1, dx + i * tw, dy, w, dh, t); } }
  /** the top rail strip (sx0..sx1 along it, sy0..sy1 from the outer edge inwards) turned a quarter and repeated down a side; right = mirrored so the outer edge is on the right */
  void railSide(double sx0, double sx1, double sy0, double sy1, double dx, double dy, double dw, double dh, double s, boolean right, double[] t) {
    String key = "gui:plates"; cp.draw.Art.Tex T = cp.draw.Art.tex(key); if (T == null || dh <= 0.01) return; double tl = (sx1 - sx0) * s; if (tl < 0.5) return;
    for (int j = 0; j * tl < dh; j++) { double h = Math.min(tl, dh - j * tl), y0 = dy + j * tl, c = right ? -s : s, e = right ? dx + s * sy1 : dx - s * sy0;
      rects.tex(quad(dx, y0, dw, h), key, t[0], t[1], t[2], 255, new double[] { 0, s, c, 0, e, y0 - s * sx0 }); } }
  /** the same along y */
  void tileY(double sx0, double sx1, double sy0, double sy1, double dx, double dy, double dw, double dh, double s, double[] t) {
    double th = (sy1 - sy0) * s; if (th < 0.5 || dh <= 0) return; for (int j = 0; j * th < dh; j++) { double h = Math.min(th, dh - j * th); partT(sx0, sy0, sx1, sy0 + (sy1 - sy0) * h / th, dx, dy + j * th, dw, h, t); } }
  /** an ornate plate of any size, v = 0 brown, 1 red, 2 green; s = scale of the frame; t = colour multiplier */
  public void ornate(double x, double y, double w, double h, int v, double s, double[] t) {
    if (cp.draw.Art.tex("gui:kit") != null) { kit(x, y, w, h, v, s, t); return; }
    double X = PLATE[v][0], Y = PLATE[v][1], cw = Math.min(PCW * s, w / 2), ch = Math.min(PCH * s, h / 2), ed = PED * s;
    double mx = w - 2 * cw, my = h - 2 * ch, sh = Math.min(PSHELL * s, mx), fl = Math.min(PFLEUR * s, my), in = 38 * s;
    woodTiles(X, Y, x + in, y + in, w - 2 * in, h - 2 * in, 0.6, t);
    // top and bottom: the corners, then plain rail tiled (not stretched) up to the flourish with the shell, which keeps its size
    double flW = (PW - 2 * 122) * s;
    for (int e = 0; e < 2; e++) { double sy = e == 0 ? Y : Y + PH - PED, dy = e == 0 ? y : y + h - ed, gap = (mx - flW) / 2;
      if (gap >= 0 && flW > 8) { tileX(X + 105, X + 122, sy, sy + PED, x + cw, dy, gap, ed, s, t); tileX(X + PW - 122, X + PW - 105, sy, sy + PED, x + w - cw - gap, dy, gap, ed, s, t); partT(X + 122, sy, X + PW - 122, sy + PED, x + cw + gap, dy, flW, ed, t); }
      else tileX(X + 105, X + 122, sy, sy + PED, x + cw, dy, mx, ed, s, t); }
    // left and right: the same rail as the top and bottom turned a quarter, so the sides are as thick as the edges; the side ornament keeps its size in the middle
    for (int e = 0; e < 2; e++) { double bx = e == 0 ? x : x + w - ed, fx = e == 0 ? x : x + w - 52 * s;
      railSide(X + 105, X + 122, Y, Y + PED, bx, y + ch, ed, my, s, e == 1, t);
      partT(e == 0 ? X : X + PW - 52, Y + 84, e == 0 ? X + 52 : X + PW, Y + 127, fx, y + h / 2 - 21.5 * s, 52 * s, 43 * s, t); }
    partT(X, Y, X + PCW, Y + PCH, x, y, cw, ch, t); partT(X + PW - PCW, Y, X + PW, Y + PCH, x + w - cw, y, cw, ch, t);
    partT(X, Y + PH - PCH, X + PCW, Y + PH, x, y + h - ch, cw, ch, t); partT(X + PW - PCW, Y + PH - PCH, X + PW, Y + PH, x + w - cw, y + h - ch, cw, ch, t); }
  // ---- text measuring: the advances of the baked font (res/font/ui.fnt), at size * 1.25 / 48 per unit; a rough average when the file cannot be read
  static int[] ADV, ADVH;
  static void loadAdv() { if (ADV == null) ADV = readAdv("/font/ui.fnt"); if (ADVH == null) ADVH = readAdv("/font/title.fnt"); }
  static int[] readAdv(String file) {
    int[] a = new int[256];
    try (java.io.InputStream in = Ui.class.getResourceAsStream(file)) {
      if (in == null) throw new java.io.IOException("no font file");
      for (String l : new String(readAll(in), "UTF-8").split("\n")) if (l.startsWith("char ")) { int id = -1, ad = 0; for (String p : l.trim().split("\\s+")) { if (p.startsWith("id=")) id = Integer.parseInt(p.substring(3)); else if (p.startsWith("xadvance=")) ad = Integer.parseInt(p.substring(9)); } if (id >= 0 && id < 256) a[id] = ad; }
    } catch (Exception e) { for (int i = 0; i < 256; i++) a[i] = i >= 'A' && i <= 'Z' ? 29 : i == ' ' ? 13 : 20; }
    return a; }
  /** the width of a heading in the title font */
  public static double headWidth(String s, double size) { loadAdv(); double w = 0; for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); w += c < 256 ? (ADVH[c] > 0 ? ADVH[c] : 20) : 24; } return w * size * 1.25 / 48.0; }
  /** the width of a line of text in screen units */
  public static double textWidth(String s, double size) { loadAdv(); double w = 0; for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); w += c < 256 ? (ADV[c] > 0 ? ADV[c] : 20) : 24; } return w * size * 1.25 / 48.0; }
  /** the largest size (not above `size`, not below 8) at which the line fits in `room` */
  public static double fitSize(String s, double size, double room) { double w = textWidth(s, size); return w <= room ? size : Math.max(8, size * room / w); }
  /** the line cut with ".." until it fits in `room` at this size */
  public static String clip(String s, double size, double room) { if (textWidth(s, size) <= room) return s; while (s.length() > 1 && textWidth(s + "...", size) > room) s = s.substring(0, s.length() - 1); return s.trim() + "..."; }
  /** does plate() draw the gold bar frame for a button of this size? */
  public boolean barFrame(double w, double h) { return hasFrame() && h >= 30 && h <= 64 && w >= 110 && w <= 440; }
  /** a font size small enough for the label to fit between the frame's end caps (about half the size per letter) */
  public double fit(String s, double size, double w, double h) { double room = barFrame(w, h) ? w - 1.25 * h : w - 10; return fitSize(s, size, room); }
  /** the gold frame around a panel of any size: a scroll in each corner, plain rails along the edges (scale s) */
  public void frameBox(double x, double y, double w, double h, double s) {
    double th = 28 * s;
    part("gold", 250, 50, 290, 78, x + 200 * s, y + 24 * s, w - 400 * s, th); part("gold", 250, 560, 290, 588, x + 200 * s, y + h - 56 * s, w - 400 * s, th);
    partRot("gold", 250, 50, 290, 78, x + 19 * s, y + 250 * s, th, h - 500 * s); partRot("gold", 250, 50, 290, 78, x + w - 50 * s, y + 250 * s, th, h - 500 * s);
    part("gold", 28, 26, 359, 310, x, y, 331 * s, 284 * s); part("gold", 415, 23, 740, 310, x + w - 325 * s, y - 3 * s, 325 * s, 287 * s);
    part("gold", 27, 319, 358, 616, x, y + h - 297 * s, 331 * s, 297 * s); part("gold", 422, 319, 741, 615, x + w - 319 * s, y + h - 296 * s, 319 * s, 296 * s); }
  /** a 1 px bevel: light on the top and left edges, shade on the bottom and right */
  public void bevel(double x, double y, double w, double h, double[] hi, double[] lo, double a) {
    rect(x, y, w, 1, hi, a); rect(x, y, 1, h, hi, a); rect(x, y + h - 1, w, 1, lo, a); rect(x + w - 1, y, 1, h, lo, a);
  }
  /** a brass-framed dark-oak panel with a bracket in each corner */
  public void panel(double x, double y, double w, double h, double a) {
    if (PLANS) { planPanel(x, y, w, h, a); return; }
    if (hasPlates() && w >= 80 && h >= 50) { double ps = Math.max(0.22, Math.min(0.36, Math.min(h / 240, w / 240))); panelsDrawn.add(new double[] { x, y, w, h, 52 * ps }); if (cp.draw.Art.tex("gui:tile_greywood") != null) { rects.tex(quad(x + 42 * ps, y + 42 * ps, w - 84 * ps, h - 84 * ps), "gui:tile_greywood", 120, 120, 124, a, ID); kitNoWood = true; ornate(x, y, w, h, 0, ps, new double[] { 255, 255, 255 }); kitNoWood = false; return; }
      ornate(x, y, w, h, 0, ps, new double[] { 255, 255, 255 }); return; }
    if (hasFrame() && w >= 80 && h >= 50) {
      boolean bar = h < 140 && w > 2.5 * h; if (!bar) rect(x - 1, y - 1, w + 2, h + 2, EDGE, 255); double in = bar ? h * 0.17 : Math.max(5, 0.05 * Math.min(w, h)); double inx = bar ? h * 0.3 : in; if (grey) rects.tex(quad(x + inx, y + in, w - 2 * inx, h - 2 * in), "gui:tile_greywood", 215, 215, 220, a, ID); else wood(x + inx, y + in, w - 2 * inx, h - 2 * in, 28, new double[] { 190, 180, 170 }, a); rect(x + inx, y + in, w - 2 * inx, h - 2 * in, grey ? new double[] { 6, 6, 6 } : new double[] { 10, 5, 2 }, 70);
      if (bar) frameBar(x, y, w, h); else frameBox(x, y, w, h, Math.min(0.3, Math.min(w, h) / 625)); return;
    }
    rect(x - 1, y - 1, w + 2, h + 2, EDGE, 255);
    rect(x, y, w, h, BRASS, 255); bevel(x, y, w, h, BRASS_HI, BRASS_LO, 255);
    if (grey) rects.tex(quad(x + 3, y + 3, w - 6, h - 6), "gui:tile_greywood", 215, 215, 220, a, ID); else wood(x + 3, y + 3, w - 6, h - 6, 28, new double[] { 190, 180, 170 }, a); rect(x + 3, y + 3, w - 6, h - 6, grey ? new double[] { 6, 6, 6 } : new double[] { 10, 5, 2 }, 70); bevel(x + 3, y + 3, w - 6, h - 6, new double[] { 0, 0, 0 }, new double[] { 160, 120, 60 }, 120);
    double cs = Math.min(30, Math.min(w, h) / 3); corner(x, y, cs, "gold_scroll", false, false); corner(x + w - cs, y, cs, "gold_scroll", true, false); corner(x, y + h - cs, cs, "gold_scroll", false, true); corner(x + w - cs, y + h - cs, cs, "gold_scroll", true, true);
  }
  // ---- the "plans" look: one drafting-sheet style for every screen (navy sheet, thin linework, flat plates); false brings the old painted kit back
  public static boolean PLANS = true;
  public static final double[] CHROME = { 10, 30, 62 }, RULE = { 120, 180, 240 }, RULE_LO = { 60, 110, 170 };   // the yard's bars and side panels
  public static final double[] P_SHEET = { 14, 40, 78 }, P_FILL = { 10, 30, 62 }, P_LINE = { 120, 180, 240 }, P_INK = { 214, 236, 255 }, P_WELL = { 6, 18, 40 };
  /** the backdrop: the blue sheet with its fine and bold grid */
  public void sheet() {
    rect(0, 0, 1280, 720, P_SHEET, 255);
    for (int i = 0; i <= 32; i++) rect(i * 40, 0, 0.6, 720, P_LINE, 22); for (int i = 0; i <= 18; i++) rect(0, i * 40, 1280, 0.6, P_LINE, 22);
    for (int i = 0; i <= 128; i++) if (i % 4 != 0) rect(i * 10, 0, 0.4, 720, P_LINE, 9); for (int i = 0; i <= 72; i++) if (i % 4 != 0) rect(0, i * 10, 1280, 0.4, P_LINE, 9);
    rect(0, 0, 1280, 720, new double[] { 0, 0, 0 }, 0);
  }
  void frame1(double x, double y, double w, double h, double[] c, double a, double t) { rect(x, y, w, t, c, a); rect(x, y + h - t, w, t, c, a); rect(x, y, t, h, c, a); rect(x + w - t, y, t, h, c, a); }
  /** the plans panel: a dark-blue plate, a line border and an inner hairline, drafting ticks at the corners */
  void planPanel(double x, double y, double w, double h, double a) {
    panelsDrawn.add(new double[] { x, y, w, h, 6 }); rect(x, y, w, h, P_FILL, Math.min(255, a * 0.93)); frame1(x, y, w, h, P_LINE, 230, 1.5);
    if (w >= 40 && h >= 30) { frame1(x + 4, y + 4, w - 8, h - 8, P_LINE, 80, 0.8); double c = Math.min(10, Math.min(w, h) / 4); for (int i = 0; i < 4; i++) { double cx = i % 2 == 0 ? x : x + w, cy = i < 2 ? y : y + h, sx = i % 2 == 0 ? 1 : -1, sy = i < 2 ? 1 : -1; rect(Math.min(cx, cx + sx * (4 + c)), cy - 0.5, 4 + c, 1, P_INK, 200); rect(cx - 0.5, Math.min(cy, cy + sy * (4 + c)), 1, 4 + c, P_INK, 200); } }
  }
  /** the plans button: flat, one blue (green to confirm, red to refuse), a line border; the selected one is lit with a brass bar */
  void planPlate(double x, double y, double w, double h, double[] role, boolean on, boolean hot, boolean down) {
    platesDrawn.add(new double[] { x, y, w, h, 4 });
    boolean green = role[1] > role[0] * 1.2 && role[1] > role[2] * 1.2, red = role[0] > role[1] * 1.5 && role[0] > role[2] * 1.5;
    double[] base = green ? new double[] { 30, 104, 68 } : red ? new double[] { 128, 48, 44 } : new double[] { 30, 76, 134 }; double f = down ? 0.72 : hot ? 1.22 : on ? 1.18 : 1.0;
    double[] c = { Math.min(255, base[0] * f), Math.min(255, base[1] * f), Math.min(255, base[2] * f) };
    rect(x, y, w, h, c, 255); rect(x, y, w, Math.max(1, h * 0.08), P_INK, down ? 14 : 34); rect(x, y + h - 1, w, 1, new double[] { 0, 0, 0 }, 60);
    frame1(x, y, w, h, hot || on ? P_INK : P_LINE, on ? 255 : 210, 1);
    if (on) { rect(x + 3, y + h - 4, w - 6, 2, BRASS_HI, 255); }
  }
  /** a plank button. role = the colour the caller asked for (the blue default becomes plain oak); on = selected, hot = under the mouse, down = pressed */
  /** the picture of a shot (its in-game sprite), fitted into a square of the given size and centred on (cx, cy) */
  public void ammo(int type, double cx, double cy, double size) {
    String key = "obj:" + cp.Data.AMMO_ITEMS[type].obj; { String sk = cp.Data.AMMO_ITEMS[type].skin; if (sk != null && cp.draw.Art.tex("obj:" + sk) != null) key = "obj:" + sk; } cp.draw.Art.Tex T = cp.draw.Art.tex(key); if (T == null) { circle(cx, cy, size / 3, new double[] { 170, 176, 184 }, 255); return; }
    double k = size / Math.max(T.w, T.h), w = T.w * k, h = T.h * k; rects.tex(quad(cx - w / 2, cy - h / 2, w, h), key, 255, 255, 255, 255, new double[] { k, 0, 0, k, cx - w / 2, cy - h / 2 }); }
  public boolean grey;                       // the hold screen: panels and planks use the grey weathered wood
  /** the free area inside the trim of the smallest panel that holds the point {left, top, right, bottom}, or null */
  double[] inner(double cx, double cy) {
    double[] best = null; double ba = 1e18; for (double[] p : panelsDrawn) if (cx >= p[0] && cx <= p[0] + p[2] && cy >= p[1] && cy <= p[1] + p[3] && p[2] * p[3] < ba) { ba = p[2] * p[3]; best = p; }
    return best == null ? null : new double[] { best[0] + best[4] + 1, best[1] + best[4] + 1, best[0] + best[2] - best[4] - 1, best[1] + best[3] - best[4] - 1 };
  }
  public void plate(double x, double y, double w, double h, double[] role, boolean on, boolean hot, boolean down) {
    if (PLANS) { double[] in1 = inner(x + w / 2, y + h / 2); if (in1 != null) { double nx = Math.max(x, in1[0]), ny = Math.max(y, in1[1]), nr = Math.min(x + w, in1[2]), nb = Math.min(y + h, in1[3]); if (nr - nx >= 20 && nb - ny >= 10) { x = nx; y = ny; w = nr - nx; h = nb - ny; } } planPlate(x, y, w, h, role, on, hot, down); return; }
    double[] in0 = inner(x + w / 2, y + h / 2);       // a button never sits on the trim of the panel it is on: it is cut back to the free area
    if (in0 != null) { double nx = Math.max(x, in0[0]), ny = Math.max(y, in0[1]), nr = Math.min(x + w, in0[2]), nb = Math.min(y + h, in0[3]); if (nr - nx >= 20 && nb - ny >= 10) { x = nx; y = ny; w = nr - nx; h = nb - ny; } }
    platesDrawn.add(new double[] { x, y, w, h, (hasPlates() && w >= 110 && h >= 30 ? 49 * Math.min(0.4, h / 230) + 3 : 4) });       // the 5th number: how deep the trim is, the edge a text must stay inside
    if (hasPlates() && w >= 110 && h >= 30) {
      boolean green = role[1] > role[0] * 1.2 && role[1] > role[2] * 1.2, red = role[0] > role[1] * 1.5 && role[0] > role[2] * 1.5; int v = green ? 2 : red ? 1 : 0;
      double f = down ? 0.62 : hot ? 1.18 : 0.94; double[] t = on ? new double[] { 255, 215, 150 } : new double[] { 255, 255, 255 }; for (int i = 0; i < 3; i++) t[i] = Math.min(255, t[i] * f);
      double ps = Math.min(0.4, h / 230);
      if (v == 0 && cp.draw.Art.tex("gui:tile_greywood") != null) { double g = on ? 1.0 : 0.82, f2 = down ? 0.62 : hot ? 1.1 : 0.94; double[] gt = on ? new double[] { 255, 190, 90 } : null; rects.tex(quad(x + 42 * ps, y + 42 * ps, w - 84 * ps, h - 84 * ps), "gui:tile_greywood", 255 * g * f2, 255 * g * f2, 255 * g * f2, 255, ID); if (on) rect(x + 42 * ps, y + 42 * ps, w - 84 * ps, h - 84 * ps, gt, 70); kitNoWood = true; double[] t2 = { Math.min(255, 255 * f2), Math.min(255, 255 * f2), Math.min(255, 255 * f2) }; ornate(x, y, w, h, 2 - 2, ps, t2); kitNoWood = false; return; }
      ornate(x, y, w, h, v, ps, t); return;
    }
    double mx = Math.max(role[0], Math.max(role[1], role[2])), k = 255 / Math.max(1, mx) * 0.74; int idx; double[] t;
    boolean plain = role[0] == 43 && role[1] == 95 && role[2] == 143;
    if (on) { idx = 15; t = new double[] { 255, 200, 120 }; } else if (plain) { idx = -1; t = new double[] { 150, 105, 66 }; } else { idx = -1; t = new double[] { role[0] * k, role[1] * k, role[2] * k }; }
    double f = down ? 0.62 : hot ? 1.0 : 0.86; t = new double[] { Math.min(255, t[0] * f), Math.min(255, t[1] * f), Math.min(255, t[2] * f) };
    boolean fr = hasFrame() && h >= 30 && h <= 64 && w >= 110 && w <= 440; double i = fr ? h * 0.17 : 1, ix = fr ? h * 0.3 : 1;
    if (!fr) { rect(x - 1, y - 1, w + 2, h + 2, EDGE, 255); rect(x, y, w, h, on || hot ? BRASS_HI : BRASS, 255); }
    if (grey) { double g = on ? 1.0 : 0.78; double f2 = down ? 0.62 : hot ? 1.0 : 0.9; rects.tex(quad(x + ix, y + i, w - 2 * ix, h - 2 * i), "gui:tile_greywood", 255 * g * f2, 255 * g * f2, 255 * g * f2, 255, ID); if (on) rect(x + ix, y + i, w - 2 * ix, h - 2 * i, new double[] { 255, 190, 90 }, 70); } else if (idx < 0) rects.tex(quad(x + ix, y + i, w - 2 * ix, h - 2 * i), "gui:tile_plank", t[0], t[1], t[2], 255, ID); else wood(x + ix, y + i, w - 2 * ix, h - 2 * i, idx, t, 255);
    if (hot && !down) rect(x + ix, y + i, w - 2 * ix, h - 2 * i, new double[] { 255, 150, 40 }, 46);
    if (down) bevel(x + ix, y + i, w - 2 * ix, h - 2 * i, new double[] { 0, 0, 0 }, new double[] { 255, 220, 150 }, 90); else bevel(x + ix, y + i, w - 2 * ix, h - 2 * i, new double[] { 255, 235, 190 }, new double[] { 0, 0, 0 }, 70);
    if (fr) { frameBar(x, y, w, h); if (down) rect(x, y, w, h, new double[] { 0, 0, 0 }, 70); else if (hot) rect(x + ix, y + i, w - 2 * ix, h - 2 * i, new double[] { 0, 0, 0 }, 0); return; }
    if (h >= 18 && w >= 90) { circle(x + 5, y + h / 2, 1.8, BRASS_HI, 255); circle(x + w - 5, y + h / 2, 1.8, BRASS_HI, 255); }
  }
  /** a filled bar: border, background, fill (0..1) with a light sheen */
  public void gauge(double x, double y, double w, double h, double f, double[] fill, double[] bg, double[] border, double bw) {
    rect(x - bw, y - bw, w + 2 * bw, h + 2 * bw, border, 255); rect(x, y, w, h, bg, 255); f = Math.max(0, Math.min(1, f));
    if (f > 0) { rect(x, y, w * f, h, fill, 255); rect(x, y, w * f, Math.max(1, h * 0.38), new double[] { 255, 255, 255 }, 52); }
    rect(x, y + h - 1, w, 1, new double[] { 0, 0, 0 }, 70);
  }
  /** a dark inset (text fields, slider grooves) */
  public void inset(double x, double y, double w, double h, boolean focus) {
    if (PLANS) { double[] in1 = inner(x + w / 2, y + h / 2); if (in1 != null) { double nx = Math.max(x, in1[0]), ny = Math.max(y, in1[1]), nr = Math.min(x + w, in1[2]), nb = Math.min(y + h, in1[3]); if (nr - nx >= 20 && nb - ny >= 10) { x = nx; y = ny; w = nr - nx; h = nb - ny; } } rect(x, y, w, h, P_WELL, 255); frame1(x, y, w, h, focus ? P_INK : P_LINE, focus ? 255 : 170, 1); if (focus) frame1(x - 2, y - 2, w + 4, h + 4, BRASS_HI, 200, 1); return; }
    double[] in0 = inner(x + w / 2, y + h / 2); if (in0 != null) { double nx = Math.max(x, in0[0]), ny = Math.max(y, in0[1]), nr = Math.min(x + w, in0[2]), nb = Math.min(y + h, in0[3]); if (nr - nx >= 20 && nb - ny >= 10) { x = nx; y = ny; w = nr - nx; h = nb - ny; } }
    rect(x - 1, y - 1, w + 2, h + 2, EDGE, 255); rect(x, y, w, h, focus ? BRASS_HI : BRASS, 255); wood(x + 1, y + 1, w - 2, h - 2, 28, new double[] { 110, 100, 92 }, 255);
  }
  static final double[] C16X = new double[16], C16Y = new double[16]; static { for (int i = 0; i < 16; i++) { C16X[i] = Math.cos(i * 2 * Math.PI / 16); C16Y[i] = Math.sin(i * 2 * Math.PI / 16); } }
  public void circle(double x, double y, double r, double[] col, double a) { int n = 16; double[][] p = new double[n][]; for (int i = 0; i < n; i++) p[i] = new double[] { x + C16X[i] * r, y + C16Y[i] * r }; rects.fillConvex(p, col[0], col[1], col[2], a); }
  /** a straight line of the given width */
  public void line(double x0, double y0, double x1, double y1, double w, double[] col, double a) { double dx = x1 - x0, dy = y1 - y0, l = Math.sqrt(dx * dx + dy * dy); if (l < 1e-6) return; double nx = -dy / l * w / 2, ny = dx / l * w / 2; rects.fillConvex(new double[][] { { x0 + nx, y0 + ny }, { x1 + nx, y1 + ny }, { x1 - nx, y1 - ny }, { x0 - nx, y0 - ny } }, col[0], col[1], col[2], a); }
  /** a ring (an empty circle) of the given line width */
  public void ring(double x, double y, double r, double w, double[] col, double a) { int n = 14; for (int i = 0; i < n; i++) { double a0 = i * 2 * Math.PI / n, a1 = (i + 1) * 2 * Math.PI / n; line(x + Math.cos(a0) * r, y + Math.sin(a0) * r, x + Math.cos(a1) * r, y + Math.sin(a1) * r, w, col, a); } }
  public static boolean in(double px, double py, double x, double y, double w, double h) { return px >= x && px <= x + w && py >= y && py <= y + h; }
  static byte[] readAll(java.io.InputStream in) throws java.io.IOException { java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); byte[] b = new byte[8192]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); return o.toByteArray(); }
}
