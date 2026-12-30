package cp.draw;

import cp.*;
import java.util.*;

/** the windows of a ship, 36 historic styles (the 12 painted pictures stay as the stern lights, style numbers 0..11; these are style numbers 100 and up).
 *  Frames are wood, iron or brass with real grain and metal, the glass is a translucent pane with a sheen and a bevel and shows a little of the room behind it. */
public final class WinArt {
  private WinArt() {}
  public static final int FIRST = 100;
  public static final String[] CATS = { "Slits, scuttles and grilles (1500s-1700s)", "Leaded casements (1500-1700)", "Sash windows (1680-1800)", "Portholes and deck lights (1750-1800)", "Shuttered windows (1500-1800)", "Skylights and lamp lights (1650-1800)" };
  /** { name, category, from, to, shape (rect arch round oval slit), kind, option, width:height as 1:x } */
  static final String[][] S = {
    { "Musket Loophole", "0", "1500", "1800", "slit", "slit", "", "2.6" }, { "Splayed Gun-Loop Slit", "0", "1500", "1650", "slit", "slit", "splay", "2.2" }, { "Barred Iron-Grille Light", "0", "1500", "1800", "rect", "grille", "", "1.0" },
    { "Round Scuttle", "0", "1550", "1800", "round", "scuttle", "", "1.0" }, { "Oval Scuttle", "0", "1600", "1750", "oval", "scuttle", "", "0.8" }, { "Quarter-Gallery Privy Slit", "0", "1600", "1800", "slit", "slit", "louver", "2.4" },
    { "Diamond-Pane Leaded Casement", "1", "1500", "1700", "rect", "lead", "diamond", "1.2" }, { "Square-Pane Leaded Casement", "1", "1550", "1700", "rect", "lead", "square", "1.2" }, { "Two-Light Casement", "1", "1550", "1750", "rect", "casement", "2", "0.9" },
    { "Three-Light Casement", "1", "1580", "1750", "rect", "casement", "3", "0.62" }, { "Round-Headed Leaded Light", "1", "1550", "1700", "arch", "lead", "diamond", "1.5" }, { "Roundel (Bull's-Eye Pane) Casement", "1", "1500", "1700", "rect", "roundel", "", "1.1" },
    { "Bowed Leaded Window", "1", "1600", "1700", "rect", "lead", "diamond bowed", "1.0" },
    { "Two-over-Two Sash", "2", "1700", "1800", "rect", "sash", "2x2", "1.5" }, { "Six-over-Six Sash", "2", "1700", "1800", "rect", "sash", "3x4", "1.5" }, { "Nine-over-Nine Sash", "2", "1710", "1800", "rect", "sash", "3x6", "1.6" },
    { "Twelve-over-Twelve Sash", "2", "1720", "1800", "rect", "sash", "4x6", "1.6" }, { "Round-Headed Sash", "2", "1700", "1800", "arch", "sash", "3x4", "1.7" }, { "Half-Raised Sash", "2", "1700", "1800", "rect", "sash", "3x4 raised", "1.5" }, { "Fixed Sash Light", "2", "1690", "1800", "rect", "sash", "2x3", "1.0" },
    { "Brass Porthole", "3", "1780", "1800", "round", "porthole", "brass", "1.0" }, { "Hinged Porthole with Wing-Nuts", "3", "1790", "1800", "round", "porthole", "hinged", "1.0" }, { "Oval Brass Porthole", "3", "1780", "1800", "oval", "porthole", "oval", "0.8" },
    { "Deadlight-Covered Porthole", "3", "1750", "1800", "round", "porthole", "cover", "1.0" }, { "Bull's-Eye Deadlight", "3", "1700", "1800", "round", "lens", "", "1.0" }, { "Prism Deck Light", "3", "1790", "1800", "rect", "prism", "", "1.0" },
    { "Closed Plank Shutter", "4", "1500", "1800", "rect", "shutter", "closed", "1.2" }, { "Shutters Open Both Sides", "4", "1500", "1800", "rect", "shutter", "open", "1.2" }, { "Heavy Hinged Deadlight Shutter", "4", "1600", "1800", "rect", "shutter", "dead", "1.0" },
    { "Louvered Shutters", "4", "1650", "1800", "rect", "shutter", "louver", "1.3" }, { "Sliding Shutter", "4", "1650", "1800", "rect", "shutter", "slide", "1.0" }, { "Half-Shutter (Upper Open)", "4", "1600", "1800", "rect", "shutter", "half", "1.2" },
    { "Deck Skylight", "5", "1650", "1800", "rect", "skylight", "", "0.5" }, { "Companion Light", "5", "1650", "1800", "rect", "skylight", "companion", "0.7" }, { "Light-Room Lamp Window (Double Glass)", "5", "1650", "1800", "rect", "lamp", "", "1.0" },
    { "Glazed Lantern Light", "5", "1700", "1800", "rect", "lantern", "", "1.3" } };
  public static int count() { return S.length; }
  public static boolean isNew(int s) { return s >= FIRST && s < FIRST + S.length; }
  static int cl(int k) { return Math.max(0, Math.min(S.length - 1, k)); }
  public static String name(int k) { return S[cl(k)][0]; }
  public static int cat(int k) { return Integer.parseInt(S[cl(k)][1]); }
  public static String era(int k) { return S[cl(k)][2] + "-" + S[cl(k)][3]; }
  public static String shape(int k) { return S[cl(k)][4]; }
  /** height as a multiple of the width for a freshly picked style */
  public static double aspect(int k) { return Double.parseDouble(S[cl(k)][7]); }
  public static int[] inCat(int c) { int n = 0; for (String[] s : S) if (Integer.parseInt(s[1]) == c) n++; int[] r = new int[n]; n = 0; for (int i = 0; i < S.length; i++) if (Integer.parseInt(S[i][1]) == c) r[n++] = i; return r; }
  static boolean has(String[] s, String w) { return (" " + s[6] + " ").contains(" " + w + " "); }
  /** how much of the room behind shows a warm lamp glow (0 day .. 1 night), set by whoever draws the scene */
  public static double LIT = 0;

  static final int WV = 129, WD = 128;
  static final double[] IRONC = { 120, 120, 128 };
  Painter dr; Gfx.Tf tf; double a, x, y, w, h;
  static double[][] rect(double ax, double ay, double bx, double by) { return new double[][] { { ax, ay }, { bx, ay }, { bx, by }, { ax, by } }; }
  static double[][] ellipse(double cx, double cy, double rx, double ry, int n) { double[][] p = new double[n][]; for (int i = 0; i < n; i++) { double t = 2 * Math.PI * i / n; p[i] = new double[] { cx + rx * Math.cos(t), cy + ry * Math.sin(t) }; } return p; }
  static double[][] arch(double x0, double x1, double top, double foot) { double r = (x1 - x0) / 2, cx = (x0 + x1) / 2; ArrayList<double[]> p = new ArrayList<>(); p.add(new double[] { x0, foot }); p.add(new double[] { x0, top + r }); for (int i = 1; i < 12; i++) { double t = Math.PI * i / 12; p.add(new double[] { cx - r * Math.cos(t), top + r - r * Math.sin(t) }); } p.add(new double[] { x1, top + r }); p.add(new double[] { x1, foot }); return p.toArray(new double[0][]); }
  void fill(double[][] P, double[] c, double al) { Gfx.poly(dr, P, c, al * a / 255, tf); }
  void ln(double ax, double ay, double bx, double by, double th, double[] c, double al) { Gfx.line(dr, ax, ay, bx, by, th, c, al * a / 255, tf); }
  void wood(double[][] P, int tex, double k, double ox, double oy) { if (!Gfx.texPoly(dr, P, tex, null, k, a, new double[] { 0.3, 0, 0, 0.3, ox, oy }, tf)) fill(P, new double[] { 120 * k, 84 * k, 50 * k }, 255); }
  void metal(double[][] P, String key, double k) { if (Art.tex(key) != null) dr.tex(Gfx.map(tf, P), key, Math.min(255, 255 * k), Math.min(255, 255 * k), Math.min(255, 255 * k), a, new double[] { 0.22, 0, 0, 0.22, P[0][0] * 3, P[0][1] * 3 }); else fill(P, new double[] { 120 * k, 120 * k, 128 * k }, 255); }
  /** the room behind the glass: dark, or warm when a lamp burns inside */
  void behind(double[][] P) { double l = LIT; fill(P, new double[] { 18 + 190 * l, 22 + 140 * l, 30 + 60 * l }, 215); if (l > 0.02) fill(P, new double[] { 255, 200, 120 }, 90 * l); }
  /** glass: the room behind, then the pane picture (a pale tint, mostly clear), a bevel and a sheen */
  void glass(double[][] P) {
    behind(P); double[] bb = bounds(P); double sx = (bb[2] - bb[0]) / 80.0, sy = (bb[3] - bb[1]) / 80.0;
    if (Art.tex("glass") != null) dr.tex(Gfx.map(tf, P), "glass", 255, 255, 255, a * 0.85, new double[] { sx, 0, 0, sy, bb[0] - 24 * sx, bb[1] - 24 * sy }); else fill(P, new double[] { 181, 220, 220 }, 100);
    double ww = bb[2] - bb[0], hh = bb[3] - bb[1], s1 = ww * 0.28; double[][] band = { { bb[0] + ww * 0.18, bb[3] }, { bb[0] + ww * 0.18 + s1, bb[3] }, { bb[0] + ww * 0.18 + s1 + hh * 0.55, bb[1] }, { bb[0] + ww * 0.18 + hh * 0.55, bb[1] } };
    double[][] c = Gfx.clipConvex(band, P); if (c.length >= 3) fill(c, new double[] { 255, 255, 255 }, 58); double[][] band2 = { { bb[0] + ww * 0.58, bb[3] }, { bb[0] + ww * 0.58 + s1 * 0.4, bb[3] }, { bb[0] + ww * 0.58 + s1 * 0.4 + hh * 0.55, bb[1] }, { bb[0] + ww * 0.58 + hh * 0.55, bb[1] } };
    c = Gfx.clipConvex(band2, P); if (c.length >= 3) fill(c, new double[] { 255, 255, 255 }, 34);
    for (int i = 0; i < P.length; i++) { double[] p = P[i], q = P[(i + 1) % P.length]; boolean lit = (q[1] - p[1]) * 0 + (p[0] + q[0]) / 2 < (bb[0] + bb[2]) / 2 || (p[1] + q[1]) / 2 < (bb[1] + bb[3]) / 2; ln(p[0], p[1], q[0], q[1], 0.6, lit ? new double[] { 255, 255, 255 } : new double[] { 20, 30, 40 }, lit ? 120 : 110); }
  }
  static double[] bounds(double[][] P) { double a0 = 1e9, b0 = 1e9, a1 = -1e9, b1 = -1e9; for (double[] p : P) { a0 = Math.min(a0, p[0]); a1 = Math.max(a1, p[0]); b0 = Math.min(b0, p[1]); b1 = Math.max(b1, p[1]); } return new double[] { a0, b0, a1, b1 }; }
  /** a line cut to a convex polygon */
  void cut(double[][] P, double ax, double ay, double bx, double by, double th, double[] c, double al) {
    double t0 = 0, t1 = 1, dx = bx - ax, dy = by - ay; int n = P.length; double sgn = 0; for (int i = 0; i < n; i++) { double[] p = P[i], q = P[(i + 1) % n]; sgn += (q[0] - p[0]) * (q[1] + p[1]); } sgn = sgn > 0 ? -1 : 1;
    for (int i = 0; i < n; i++) { double[] p = P[i], q = P[(i + 1) % n]; double ex = q[0] - p[0], ey = q[1] - p[1], nx = sgn * ey, ny = -sgn * ex, num = nx * (ax - p[0]) + ny * (ay - p[1]), den = nx * dx + ny * dy;
      if (Math.abs(den) < 1e-9) { if (num > 0) return; } else { double t = -num / den; if (den < 0) t0 = Math.max(t0, t); else t1 = Math.min(t1, t); } }
    if (t0 < t1) ln(ax + dx * t0, ay + dy * t0, ax + dx * t1, ay + dy * t1, th, c, al);
  }
  static final double[] CAME = { 70, 72, 80 }, WOODL = { 70, 46, 26 };
  /** the shape of the opening, grown by g */
  double[][] hole(String shape, double g) {
    double hw = w / 2 + g, hh = h / 2 + g;
    switch (shape) { case "round": { double r = Math.min(hw, hh); return ellipse(x, y, r, r, 24); } case "oval": return ellipse(x, y, hw, hh, 28); case "arch": return arch(x - hw, x + hw, y - hh, y + hh); case "slit": return rect(x - hw, y - hh, x + hw, y + hh); default: return rect(x - hw, y - hh, x + hw, y + hh); }
  }
  void grid(double[][] P, int cols, int rows, double th, double[] c) { double[] b = bounds(P); for (int i = 1; i < cols; i++) cut(P, b[0] + (b[2] - b[0]) * i / cols, b[1] - 1, b[0] + (b[2] - b[0]) * i / cols, b[3] + 1, th, c, 255); for (int j = 1; j < rows; j++) cut(P, b[0] - 1, b[1] + (b[3] - b[1]) * j / rows, b[2] + 1, b[1] + (b[3] - b[1]) * j / rows, th, c, 255); }
  void diamonds(double[][] P, double step, double th) { double[] b = bounds(P); double span = (b[2] - b[0]) + (b[3] - b[1]); for (double t = -span; t < span; t += step) { cut(P, b[0] + t, b[3] + 1, b[0] + t + (b[3] - b[1]) + 2, b[1] - 1, th, CAME, 255); cut(P, b[2] - t, b[3] + 1, b[2] - t - (b[3] - b[1]) - 2, b[1] - 1, th, CAME, 255); } }
  void frame(String shape, double fw, int tex, double k) { double[][] O = hole(shape, fw), I = hole(shape, 0); wood(O, tex, k, x, y); }
  void bolts(double[][] P, int n, double r) { for (int i = 0; i < n; i++) { double[] p = P[i * P.length / n]; Gfx.circle(dr, p[0], p[1], r, new double[] { 190, 190, 196 }, a, tf, 6); } }
  /** brass rim round the opening */
  void rim(String shape, double rw, String key) { double[][] O = hole(shape, rw); metal(O, key, 1.0); double[][] I = hole(shape, 0); behind(I); }

  /** x, y = the middle of the window; w, h its size in design px; k = the style number (0 = the first new style) */
  public static void draw(Painter dr, double x, double y, double w, double h, int k, boolean flip, Gfx.Tf tf, double a, double deg) {
    String[] s = S[cl(k)]; WinArt d = new WinArt(); d.dr = dr; d.a = a; d.x = x; d.y = y; d.w = w; d.h = h;
    if (deg != 0) { double c = Math.cos(Math.toRadians(deg)), sn = Math.sin(Math.toRadians(deg)); final Gfx.Tf t0 = tf; tf = (px, py) -> { double dx = px - x, dy = py - y; return t0.at(x + dx * c - dy * sn, y + dx * sn + dy * c); }; }
    d.tf = tf; String shape = s[4], kind = s[5]; double fw = Math.max(1.3, Math.min(w, h) * 0.13), L = x - w / 2, R = x + w / 2, T = y - h / 2, B = y + h / 2;
    switch (kind) {
      case "slit": { d.wood(rect(L - 2, T - 2, R + 2, B + 2), WD, 0.55, x, y); double sp = has(s, "splay") ? w * 0.5 : 0; double[][] P = { { x - w / 2 - sp, T }, { x + w / 2 + sp, T }, { x + w / 2, B }, { x - w / 2, B } }; if (sp > 0) { d.wood(new double[][] { { x - w / 2 - sp - 1.5, T - 1.5 }, { x + w / 2 + sp + 1.5, T - 1.5 }, { x + w / 2 + 1, B + 1.5 }, { x - w / 2 - 1, B + 1.5 } }, WD, 0.45, x, y); } d.fill(P, new double[] { 6, 6, 8 }, 255); d.fill(new double[][] { { x - w / 2, T }, { x + w / 2, T }, { x + w / 2, T + h * 0.3 }, { x - w / 2, T + h * 0.3 } }, new double[] { 150, 170, 190 }, 60);
        if (has(s, "louver")) for (int i = 0; i < 5; i++) { double yy = T + 2 + i * (h - 4) / 5; d.wood(new double[][] { { L, yy + 1.5 }, { R, yy }, { R, yy + 1.2 }, { L, yy + 2.7 } }, WV, 1.0, i * 5, 0); } break; }
      case "grille": { d.wood(rect(L - fw, T - fw, R + fw, B + fw), WD, 0.65, x, y); double[][] I = rect(L, T, R, B); d.behind(I); int nb = Math.max(3, (int) (w / 3)); for (int i = 0; i <= nb; i++) d.metal(rect(L + w * i / nb - 0.6, T, L + w * i / nb + 0.6, B), "metal:iron", 0.85); for (int j = 1; j < 3; j++) d.metal(rect(L, T + h * j / 3 - 0.6, R, T + h * j / 3 + 0.6), "metal:iron", 0.85); d.bolts(I, 4, 0.7); break; }
      case "scuttle": { d.rim(shape, fw * 1.2, "metal:iron"); double[][] I = d.hole(shape, 0); d.glass(I); d.grid(I, 2, 2, 0.5, CAME); d.bolts(d.hole(shape, fw * 0.7), 8, 0.8); break; }
      case "lead": { d.wood(d.hole(shape, fw), WD, 0.7, x, y); double[][] I = d.hole(shape, 0); d.glass(I); double step = Math.max(2.6, w / 5); if (has(s, "diamond")) d.diamonds(I, step, 0.55); else d.grid(I, Math.max(2, (int) (w / 4)), Math.max(2, (int) (h / 4)), 0.55, CAME);
        if (has(s, "bowed")) { for (int i = 1; i < 3; i++) { double bx = L + w * i / 3; d.ln(bx - 1, T, bx + 1, B, 1.0, new double[] { 20, 14, 10 }, 90); } } d.wood(rect(L - fw, B, R + fw, B + fw * 0.8), WD, 0.85, x, B); break; }
      case "casement": { int n = Integer.parseInt(s[6].trim().split(" ")[0]); d.wood(rect(L - fw, T - fw, R + fw, B + fw), WD, 0.7, x, y); double lw = w / n; for (int i = 0; i < n; i++) { double[][] I = rect(L + lw * i + 0.8, T + 0.8, L + lw * (i + 1) - 0.8, B - 0.8); d.glass(I); d.diamonds(I, Math.max(2.6, lw / 3), 0.5); d.wood(rect(L + lw * i, T, L + lw * (i + 1), T + 1.2), WV, 1.0, i * 7, 0); d.wood(rect(L + lw * i, B - 1.2, L + lw * (i + 1), B), WV, 1.0, i * 7, 4); if (i > 0) d.wood(rect(L + lw * i - 0.8, T, L + lw * i + 0.8, B), WV, 1.0, i * 7, 2); } d.metal(rect(R - 3, y - 0.8, R - 1, y + 0.8), "metal:iron", 0.9); break; }
      case "roundel": { d.wood(rect(L - fw, T - fw, R + fw, B + fw), WD, 0.7, x, y); double[][] I = rect(L, T, R, B); d.behind(I); int cols = Math.max(2, (int) (w / 4.5)), rows = Math.max(2, (int) (h / 4.5)); double cw = w / cols, ch = h / rows; for (int i = 0; i < cols; i++) for (int j = 0; j < rows; j++) { double cx = L + cw * (i + 0.5), cy = T + ch * (j + 0.5), r = Math.min(cw, ch) * 0.46; double[][] C = ellipse(cx, cy, r, r, 14); d.glass(C); d.fill(ellipse(cx, cy, r * 0.35, r * 0.35, 8), new double[] { 255, 255, 255 }, 50); d.ln(cx - r, cy, cx + r, cy, 0.4, CAME, 120); } d.grid(I, cols, rows, 0.6, CAME); break; }
      case "sash": { String[] o = s[6].trim().split(" "); int cols = 2, rows = 2; for (String t : o) if (t.matches("\\d+x\\d+")) { cols = Integer.parseInt(t.split("x")[0]); rows = Integer.parseInt(t.split("x")[1]); } boolean raised = has(s, "raised");
        d.wood(d.hole(shape, fw), WV, 0.95, x, y); double[][] I = d.hole(shape, 0); double mid = T + h * 0.5; double up = raised ? h * 0.28 : 0;
        d.glass(I); d.grid(I, cols, rows, 0.9, WOODL); d.cut(I, L - 1, mid - up, R + 1, mid - up, 1.6, new double[] { 150, 104, 62 }, 255); d.cut(I, L - 1, mid - up + 1.2, R + 1, mid - up + 1.2, 0.6, new double[] { 20, 14, 10 }, 200);
        if (raised) d.fill(rect(L, B - up, R, B), new double[] { 6, 8, 12 }, 160);
        d.wood(rect(L - fw, B, R + fw, B + fw * 0.9), WV, 1.05, x, B); d.wood(rect(L - fw - 1, T - fw - 1.2, R + fw + 1, T - fw + 0.2), WV, 1.05, x, T); break; }
      case "porthole": { boolean oval = has(s, "oval"), cover = has(s, "cover"), hinged = has(s, "hinged"); String shp = oval ? "oval" : "round"; double rw = Math.max(1.6, Math.min(w, h) * 0.17); d.rim(shp, rw, "metal:bronze"); double[][] I = d.hole(shp, 0);
        if (cover) { d.metal(d.hole(shp, 0), "metal:iron", 0.8); d.ln(L + 1, y, R - 1, y, 0.9, new double[] { 20, 20, 24 }, 200); d.metal(rect(R - 1, y - 2.2, R + 2.5, y + 2.2), "metal:iron", 0.9); d.metal(rect(L - 2.5, y - 2, L + 1, y + 2), "metal:iron", 0.9); d.dot2(x, y, Math.min(w, h) * 0.12, new double[] { 60, 60, 66 }); }
        else { d.glass(I); double r = Math.min(w, h) / 2; d.fill(ellipse(x, y, r * 0.78, r * 0.78, 20), new double[] { 255, 255, 255 }, 0); if (hinged) { for (int i = 0; i < 4; i++) { double an = Math.toRadians(45 + i * 90); d.dot2(x + Math.cos(an) * (r + rw * 0.5), y + Math.sin(an) * (r + rw * 0.5), rw * 0.42, new double[] { 205, 160, 60 }); } d.metal(rect(R + rw * 0.3, y - 1.3, R + rw + 3, y + 1.3), "metal:bronze", 1.0); } d.bolts(d.hole(shp, rw * 0.6), 8, 0.6); } break; }
      case "lens": { d.rim("round", Math.max(1.6, w * 0.16), "metal:iron"); double[][] I = d.hole("round", 0); d.glass(I); double r = Math.min(w, h) / 2; for (int i = 4; i >= 1; i--) d.fill(ellipse(x, y, r * i / 4.0, r * i / 4.0, 18), new double[] { 190, 225, 210 }, 22); d.fill(ellipse(x - r * 0.3, y - r * 0.3, r * 0.22, r * 0.14, 10), new double[] { 255, 255, 255 }, 150); d.bolts(d.hole("round", Math.max(1.6, w * 0.1)), 6, 0.7); break; }
      case "prism": { d.metal(rect(L - fw, T - fw, R + fw, B + fw), "metal:iron", 0.8); double[][] I = rect(L, T, R, B); d.glass(I); int n = 3; for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) { double cx0 = L + w * i / n, cy0 = T + h * j / n, cw = w / n, ch = h / n; d.fill(new double[][] { { cx0, cy0 }, { cx0 + cw, cy0 }, { cx0 + cw / 2, cy0 + ch / 2 } }, new double[] { 255, 255, 255 }, 40); d.fill(new double[][] { { cx0, cy0 + ch }, { cx0 + cw, cy0 + ch }, { cx0 + cw / 2, cy0 + ch / 2 } }, new double[] { 20, 40, 40 }, 60); } d.grid(I, n, n, 0.8, new double[] { 60, 60, 66 }); break; }
      case "shutter": { String m = s[6].trim(); d.wood(rect(L - fw, T - fw, R + fw, B + fw), WD, 0.7, x, y); double[][] I = rect(L, T, R, B);
        if (m.equals("closed") || m.equals("dead") || m.equals("louver") || m.equals("slide") || m.equals("half")) {
          double[][] open = null; if (m.equals("half")) { open = rect(L, T, R, y); d.glass(open); d.grid(open, 2, 2, 0.7, WOODL); }
          double sy0 = m.equals("half") ? y : T; double[][] Lf = rect(L, sy0, R, B); int np = Math.max(2, (int) (w / 4)); for (int i = 0; i < np; i++) d.wood(rect(L + w * i / np + 0.2, sy0, L + w * (i + 1) / np - 0.2, B), WV, 1.0, i * 11, 0);
          if (m.equals("louver")) { for (int i = 0; i < 7; i++) { double yy = T + 1.5 + i * (h - 3) / 7; d.fill(rect(L + 1, yy + 1.4, R - 1, yy + 2.4), new double[] { 10, 8, 8 }, 220); } }
          else if (m.equals("slide")) { d.metal(rect(L - fw, T - fw - 1.4, R + fw + w * 0.5, T - fw), "metal:iron", 0.8); d.wood(rect(L + w * 0.4, T, R + w * 0.5, B), WV, 1.0, 3, 3); d.ln(L + w * 0.4, T, L + w * 0.4, B, 0.7, new double[] { 20, 14, 10 }, 220); }
          else if (m.equals("dead")) { d.metal(rect(L, T + h * 0.2, R, T + h * 0.2 + 1.8), "metal:iron", 0.85); d.metal(rect(L, B - h * 0.2 - 1.8, R, B - h * 0.2), "metal:iron", 0.85); d.metal(rect(R - 4, y - 1.2, R - 1, y + 1.2), "metal:iron", 0.9); }
          else { d.wood(rect(L, y - 1, R, y + 1), WD, 0.9, 0, y); d.metal(rect(L, T + h * 0.18, L + w * 0.4, T + h * 0.18 + 1.2), "metal:iron", 0.85); d.metal(rect(L, B - h * 0.18 - 1.2, L + w * 0.4, B - h * 0.18), "metal:iron", 0.85); }
          d.dot2(R - 3, y + 1, 0.9, new double[] { 60, 60, 66 }); }
        else { d.glass(I); d.grid(I, 2, 3, 0.8, WOODL); for (int sd = -1; sd <= 1; sd += 2) { double ex = sd < 0 ? L - w * 0.5 : R; double[][] Sh = rect(ex, T, ex + w * 0.5, B); int np = 3; for (int i = 0; i < np; i++) d.wood(rect(ex + w * 0.5 * i / np + 0.15, T, ex + w * 0.5 * (i + 1) / np - 0.15, B), WV, 1.0, i * 9 + (sd + 1) * 5, 0); d.metal(rect(ex, T + h * 0.2, ex + w * 0.5, T + h * 0.2 + 1), "metal:iron", 0.85); d.metal(rect(ex, B - h * 0.2 - 1, ex + w * 0.5, B - h * 0.2), "metal:iron", 0.85); } }
        break; }
      case "skylight": { boolean comp = has(s, "companion"); d.wood(rect(L - 2, B - h * 0.45, R + 2, B), WD, 0.75, x, B); double[][] G = { { L + 1, B - h * 0.45 }, { R - 1, B - h * 0.45 }, { R - w * 0.12, T }, { L + w * 0.12, T } }; d.glass(G); d.wood(new double[][] { { L - 1, B - h * 0.45 }, { L + w * 0.12 - 1, T - 1 }, { L + w * 0.12 + 1, T - 1 }, { L + 1.5, B - h * 0.45 } }, WV, 0.9, 0, 0); d.wood(new double[][] { { R + 1, B - h * 0.45 }, { R - w * 0.12 + 1, T - 1 }, { R - w * 0.12 - 1, T - 1 }, { R - 1.5, B - h * 0.45 } }, WV, 0.9, 5, 0); int nb = comp ? 2 : 3; for (int i = 1; i < nb + 1; i++) { double t = (double) i / (nb + 1); d.ln(L + 1 + (R - L - 2) * t, B - h * 0.45, L + w * 0.12 + (w * 0.76) * t, T, 0.9, new double[] { 20, 14, 10 }, 255); } d.metal(rect(L + w * 0.12, T - 1.5, R - w * 0.12, T), "metal:bronze", 0.95); break; }
      case "lamp": { d.metal(rect(L - fw, T - fw, R + fw, B + fw), "metal:bronze", 0.8); double[][] I1 = rect(L, T, x - 0.5, B), I2 = rect(x + 0.5, T, R, B); d.glass(I1); d.glass(I2); d.fill(rect(L + 1.5, T + 1.5, R - 1.5, B - 1.5), new double[] { 255, 214, 130 }, 60 * (0.4 + LIT)); d.metal(rect(x - 0.8, T, x + 0.8, B), "metal:bronze", 1.0); d.bolts(rect(L, T, R, B), 4, 0.6); d.ln(L + 2, T + h * 0.5, R - 2, T + h * 0.5, 0.3, new double[] { 255, 255, 255 }, 90); break; }
      case "lantern": { d.metal(rect(L - fw, T - fw, R + fw, B + fw), "metal:bronze", 0.7); double[][] I = rect(L + 0.5, T + h * 0.1, R - 0.5, B - h * 0.08); d.glass(I); d.grid(I, 2, 3, 0.8, new double[] { 80, 56, 30 }); d.metal(new double[][] { { L - fw, T }, { R + fw, T }, { x + w * 0.2, T - h * 0.14 }, { x - w * 0.2, T - h * 0.14 } }, "metal:bronze", 1.0); d.dot2(x, T - h * 0.17, Math.max(0.8, w * 0.08), new double[] { 220, 180, 80 }); break; }
      default: d.glass(rect(L, T, R, B));
    }
  }
  void dot2(double cx, double cy, double r, double[] c) { Gfx.circle(dr, cx, cy, r, c, a, tf, 10); }
}
