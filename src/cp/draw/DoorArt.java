package cp.draw;

import cp.*;
import java.util.*;

/** the crew doors between layers: 52 historic styles (1500s to 1800), all drawn with real wood grain, iron, copper and cloth, never flat colour.
 *  Each style is {name, category, from year, to year, top shape, leaf, option}; the leaf and option say how it is made. */
public final class DoorArt {
  private DoorArt() {}
  public static final String[] CATS = { "Plank doors (1500s-1600s)", "Joinery and panels (1650-1800)", "Glazed and ventilated (1680-1800)", "Ornate and ceremonial (1600-1800)", "Combat, utility, below deck (1600-1800)" };
  static final String[][] S = {
    { "Board-and-Batten Door", "0", "1500", "1800", "flat", "batten", "" }, { "Ledged-and-Braced Door", "0", "1500", "1800", "flat", "ledged", "" }, { "Flush Plank Door", "0", "1500", "1800", "flat", "flush", "" },
    { "Studded Oak Plank Door", "0", "1500", "1700", "flat", "stud", "" }, { "Iron-Strapped Door", "0", "1500", "1700", "flat", "strap", "" }, { "Double-Planked Clench-Nailed Door", "0", "1550", "1750", "flat", "clench", "" },
    { "Tudor-Arched Castle Door", "0", "1500", "1650", "tudor", "stud", "strap" }, { "Gothic Pointed-Arch Bulkhead Door", "0", "1500", "1600", "gothic", "strap", "" }, { "Round-Headed Portal Door", "0", "1550", "1700", "round", "stud", "" },
    { "Beakhead Bulkhead Door", "0", "1580", "1700", "flat", "batten", "beak" }, { "Forecastle Entrance Door", "0", "1500", "1700", "flat", "ledged", "low" }, { "Steerage Bulkhead Door", "0", "1600", "1800", "flat", "batten", "" },
    { "Half-Door (Dutch / Split Door)", "0", "1550", "1800", "flat", "half", "" }, { "Batten Companionway Door", "0", "1600", "1800", "flat", "batten", "short" },
    { "Two-Panel Stile-and-Rail Door", "1", "1650", "1800", "flat", "panel", "1x2" }, { "Three-Panel Stile-and-Rail Door", "1", "1650", "1800", "flat", "panel", "1x3" }, { "Four-Panel Georgian Door", "1", "1700", "1800", "flat", "panel", "2x2" },
    { "Six-Panel Colonial / Georgian Door", "1", "1700", "1800", "flat", "panel", "2x3" }, { "Raised-and-Fielded Panel Door", "1", "1680", "1800", "flat", "panel", "2x2 raised" }, { "Flush-Beaded Panel Door", "1", "1700", "1800", "flat", "beaded", "" },
    { "Bolection-Molded Panel Door", "1", "1650", "1750", "flat", "panel", "2x2 bolection" }, { "Trompe-l'Oeil Painted Panel Door", "1", "1650", "1800", "flat", "panel", "2x2 painted" }, { "Marquetry / Veneered Cabin Door", "1", "1680", "1800", "flat", "marquetry", "" },
    { "Half-Glazed Sash Cabin Door", "2", "1680", "1800", "flat", "glaz", "half 2x2" }, { "Six-Pane Glazed Door", "2", "1700", "1800", "flat", "glaz", "full 2x3" }, { "Nine-Pane Glazed Door", "2", "1700", "1800", "flat", "glaz", "full 3x3" },
    { "Multi-Mullion French Cabin Door", "2", "1720", "1800", "flat", "glaz", "french 3x5" }, { "Stern-Walk Balcony Door", "2", "1650", "1800", "round", "glaz", "full 2x4 balcony" }, { "Quarter-Gallery Door", "2", "1650", "1800", "round", "glaz", "full 2x3 small" },
    { "Full-Louvered (Venetian) Door", "2", "1680", "1800", "flat", "louver", "full" }, { "Half-Louvered / Half-Panel Door", "2", "1680", "1800", "flat", "louver", "half" }, { "Wooden-Lattice Storeroom Door", "2", "1650", "1800", "flat", "lattice", "" },
    { "Slatted Ventilation Door", "2", "1650", "1800", "flat", "slat", "" }, { "Jalousie Cabin Door", "2", "1750", "1800", "flat", "louver", "jalousie" },
    { "Baroque Relief-Carved Portal Door", "3", "1600", "1750", "flat", "panel", "2x2 raised baroque" }, { "Caryatid-Flanked Cabin Doorway", "3", "1620", "1700", "flat", "panel", "1x2 caryatid" }, { "Polychrome & Gilded Bulkhead Door", "3", "1600", "1750", "flat", "panel", "2x2 painted gilt" },
    { "Heraldic Cartouche-Crowned Door", "3", "1600", "1800", "flat", "panel", "2x2 raised cartouche" }, { "Broken-Pediment Portal Door", "3", "1680", "1800", "flat", "panel", "2x2 raised pediment" }, { "Fluted-Pilaster Neoclassical Door", "3", "1760", "1800", "flat", "panel", "2x2 pilaster" },
    { "Rococo Scrollwork Cabin Door", "3", "1730", "1780", "flat", "panel", "1x2 painted rococo" }, { "Garland & Rosette Lintel Door", "3", "1750", "1800", "flat", "panel", "2x2 painted garland" },
    { "Knockdown (Removable) Bulkhead Door", "4", "1650", "1800", "flat", "batten", "knock" }, { "Lift-Off Pintle Cabin Door", "4", "1600", "1800", "flat", "panel", "1x2 pintle" }, { "Screen-Bulkhead Canvas Door", "4", "1650", "1800", "flat", "canvas", "" },
    { "Screen-Bulkhead Wooden Panel Door", "4", "1650", "1800", "flat", "screen", "" }, { "Copper-Fitted Magazine Door", "4", "1650", "1800", "flat", "copper", "" }, { "Felt-Sealed Light-Room Door", "4", "1700", "1800", "flat", "felt", "" },
    { "Flush Orlop Storeroom Door", "4", "1600", "1800", "flat", "flush", "hasp" }, { "Roundhouse / Quarter-Gallery Privy Door", "4", "1650", "1800", "flat", "panel", "1x2 privy small" }, { "High-Coaming Weather-Deck Door", "4", "1650", "1800", "flat", "panel", "1x2 coaming" },
    { "Sliding Bulkhead Door", "4", "1750", "1800", "flat", "flush", "slide" } };
  /** set while a door is drawn in the editor: draws what lies behind a glass pane (the next layer), given the pane polygon in design coordinates */
  public static java.util.function.Consumer<double[][]> BEHIND;
  public static int count() { return S.length; }
  public static String name(int k) { return S[clamp(k)][0]; }
  public static int cat(int k) { return Integer.parseInt(S[clamp(k)][1]); }
  public static String era(int k) { return S[clamp(k)][2] + "-" + S[clamp(k)][3]; }
  /** the style numbers of one category */
  public static int[] inCat(int c) { int n = 0; for (String[] s : S) if (Integer.parseInt(s[1]) == c) n++; int[] r = new int[n]; n = 0; for (int i = 0; i < S.length; i++) if (Integer.parseInt(S[i][1]) == c) r[n++] = i; return r; }
  static int clamp(int k) { return Math.max(0, Math.min(S.length - 1, k)); }
  static boolean has(String[] s, String w) { return (" " + s[6] + " ").contains(" " + w + " "); }
  /** height of a door of this style as a share of the standard doorway */
  public static double height(int k) { String[] s = S[clamp(k)]; return has(s, "low") ? 0.8 : has(s, "short") ? 0.62 : has(s, "small") || has(s, "privy") ? 0.78 : has(s, "coaming") ? 0.86 : 1; }
  /** a narrowest sensible width factor: a privy or a hatch is narrower than the doorway drawn */
  static double widthK(String[] s) { return has(s, "small") || has(s, "privy") ? 0.8 : 1; }

  // ------------------------------------------------------------------ drawing helpers
  static final int WV = 129, WD = 128, WP = 136;                       // honey planks and dark planks (the "continuing" tiles run the whole length), plankless gold (tinted for panels)
  static final double[] DK = { 52, 34, 20 }, IRON = { 130, 130, 138 };
  Painter dr; Gfx.Tf tf; double a, x0, x1, tY, y, wp, h, cx; String top;
  static double[][] rect(double ax, double ay, double bx, double by) { return new double[][] { { ax, ay }, { bx, ay }, { bx, by }, { ax, by } }; }
  /** the y of the top edge of the doorway at x */
  double topAt(double x, double grow) {
    double r = wp / 2 + grow, c = cx;
    switch (top) {
      case "round": { double sp = tY + wp / 2, d = Math.min(r, Math.abs(x - c)); return sp - Math.sqrt(Math.max(0, r * r - d * d)); }
      case "gothic": { double sp = tY + 0.866 * wp, R = wp + grow; double ex = x < c ? x1 + grow : x0 - grow; double d = Math.min(R, Math.abs(x - ex)); return sp - Math.sqrt(Math.max(0, R * R - d * d)) - (grow > 0 ? 0 : 0); }
      case "tudor": { double rise = 0.3 * wp, sp = tY + rise, e = Math.min(1, Math.abs(x - c) / r); return sp - rise * Math.sqrt(Math.max(0, 1 - e * e)) - grow; }
      default: return tY - grow;
    }
  }
  double[][] outline(double grow) {
    ArrayList<double[]> p = new ArrayList<>(); double lx = x0 - grow, rx = x1 + grow; p.add(new double[] { lx, y });
    int n = top.equals("flat") ? 1 : 16; for (int i = 0; i <= n; i++) { double x = lx + (rx - lx) * i / n; p.add(new double[] { x, topAt(x, grow) }); } p.add(new double[] { rx, y }); return p.toArray(new double[0][]);
  }
  void fill(double[][] P, double[] c, double al) { Gfx.poly(dr, P, c, al * a / 255, tf); }
  void wood(double[][] P, int tex, double[] tint, double k, double ox, double oy) { if (!Gfx.texPoly(dr, P, tex, tint, k, a, new double[] { 0.34, 0, 0, 0.34, ox, oy }, tf)) Gfx.poly(dr, P, new double[] { 150 * k, 106 * k, 64 * k }, a, tf); }
  /** paint over wood: a flat colour with the grain still showing through */
  void paint(double[][] P, double[] c, double k, double ox, double oy) { fill(P, new double[] { c[0] * k, c[1] * k, c[2] * k }, 255); double a0 = a; a = a0 * 0.3; wood(P, WV, null, 1.0, ox, oy); a = a0; }
  void metal(double[][] P, String key, double k) { if (Art.tex(key) != null) dr.tex(Gfx.map(tf, P), key, Math.min(255, 255 * k), Math.min(255, 255 * k), Math.min(255, 255 * k), a, new double[] { 0.25, 0, 0, 0.25, P[0][0] * 3, P[0][1] * 3 }); else Gfx.poly(dr, P, new double[] { 120 * k, 120 * k, 128 * k }, a, tf); }
  void ln(double ax, double ay, double bx, double by, double w, double[] c) { Gfx.line(dr, ax, ay, bx, by, w, c, a, tf); }
  void dot(double px, double py, double r, double[] c) { Gfx.circle(dr, px, py, r, c, a, tf, 8); }
  /** the leaf's inner top at x (a little inside the frame) */
  double lt(double x) { return topAt(x, 0); }
  /** a vertical band of the leaf from xa to xb between yb (bottom) and the leaf top (or yt if given) */
  double[][] band(double xa, double xb, double yt, double yb) { return new double[][] { { xa, Math.max(yt, lt(xa)) }, { xb, Math.max(yt, lt(xb)) }, { xb, yb }, { xa, yb } }; }
  void planks(int tex, double[] tint, double k, int n, double yb) { double pw = wp / n; for (int i = 0; i < n; i++) { double xa = x0 + i * pw + 0.2, xb = x0 + (i + 1) * pw - 0.2; wood(band(xa, xb, -1e9, yb), tex, tint, k * (0.9 + 0.1 * ((i * 7) % 3) / 2.0), i * 13.7 + 3, 0); } }
  void studs(double ax, double bx, double ay, double by, int nx, int ny) { for (int i = 0; i < nx; i++) for (int j = 0; j < ny; j++) { double px = nx == 1 ? (ax + bx) / 2 : ax + (bx - ax) * i / (nx - 1), py = ny == 1 ? (ay + by) / 2 : ay + (by - ay) * j / (ny - 1); if (py > lt(px) + 1.5) { dot(px, py, 0.75, new double[] { 40, 40, 46 }); dot(px - 0.2, py - 0.2, 0.4, new double[] { 190, 190, 196 }); } } }
  void strap(double yy, double len, boolean fromLeft) { double xa = fromLeft ? x0 : x1 - len, xb = fromLeft ? x0 + len : x1; metal(rect(xa, yy - 1.3, xb, yy + 1.3), "metal:iron", 0.9); double ex = fromLeft ? xb : xa; dot(ex, yy, 1.9, new double[] { 70, 70, 78 }); }
  void hinges(boolean pin) { for (double f : new double[] { 0.18, 0.78 }) { double yy = tY + h * f + (top.equals("flat") ? 0 : wp * 0.3); if (pin) { metal(rect(x0 - 2, yy - 1, x0 + 1, yy + 1), "metal:iron", 0.8); } else metal(rect(x0 - 0.5, yy - 1.1, x0 + wp * 0.28, yy + 1.1), "metal:iron", 0.9); } }
  void handle(double[] c, boolean ring) { double hx = x1 - 3.5, hy = tY + h * 0.55; if (ring) { Gfx.circle(dr, hx, hy, 1.6, new double[] { 40, 40, 46 }, a, tf, 10); Gfx.circle(dr, hx, hy, 0.9, new double[] { 70, 50, 30 }, a, tf, 10); } else { fill(rect(hx - 1, hy - 0.8, hx + 1.2, hy + 2.2), c, 255); dot(hx, hy, 1, c); } }
  void gilt(double[][] P) { fill(P, new double[] { 226, 186, 80 }, 255); }
  void scroll(double px, double py, double r, int dir) { double[] g = { 226, 186, 80 }; for (int i = 0; i < 10; i++) { double t0 = i * 0.55, t1 = (i + 1) * 0.55, r0 = r * (1 - i / 11.0), r1 = r * (1 - (i + 1) / 11.0); ln(px + dir * r0 * Math.cos(t0), py - r0 * Math.sin(t0), px + dir * r1 * Math.cos(t1), py - r1 * Math.sin(t1), 0.9, g); } }

  /** x, y = the middle of the foot; w in metres; k = the style number */
  public static void draw(Painter dr, double x, double y, double w, int k, Gfx.Tf tf, double a) {
    String[] s = S[clamp(k)]; DoorArt d = new DoorArt(); d.dr = dr; d.tf = tf; d.a = a; d.y = y; d.cx = x; d.top = s[4]; d.wp = Math.max(8, w * Data.PX_PER_M * widthK(s)); d.h = Design.LDoor.H * height(k); d.x0 = x - d.wp / 2; d.x1 = x + d.wp / 2; d.tY = y - d.h;
    boolean coam = has(s, "coaming"); double yb = coam ? y - 5 : y, f = 2.4;
    if (has(s, "pilaster")) { for (int sd = -1; sd <= 1; sd += 2) { double px = sd < 0 ? d.x0 - 6 : d.x1 + 1; d.wood(rect(px, d.tY - 4, px + 5, y), WP, new double[] { 215, 200, 180 }, 0.95, px, 0); for (int i = 1; i < 4; i++) d.ln(px + i * 1.25, d.tY - 2, px + i * 1.25, y, 0.5, new double[] { 120, 105, 85 }); d.fill(rect(px - 1, d.tY - 6, px + 6, d.tY - 4), new double[] { 200, 185, 160 }, 255); } d.fill(rect(d.x0 - 7, d.tY - 8, d.x1 + 7, d.tY - 6), new double[] { 215, 200, 180 }, 255); }
    d.wood(d.outline(f), WD, null, 0.62, 0, 0);                                   // the frame: dark wood, grain along the stiles
    if (has(s, "slide")) { d.metal(rect(d.x0 - 6, d.tY - 5, d.x1 + 10, d.tY - 3), "metal:iron", 0.8); for (double rx : new double[] { d.x0 + 3, d.x1 - 3 }) d.dot(rx, d.tY - 4, 1.3, new double[] { 60, 60, 66 }); }
    String L = s[5]; double[] tintP = has(s, "painted") ? (has(s, "gilt") ? new double[] { 150, 40, 40 } : has(s, "rococo") ? new double[] { 150, 190, 200 } : has(s, "garland") ? new double[] { 230, 225, 205 } : new double[] { 80, 110, 150 }) : null;
    switch (L) {
      case "flush": { d.planks(WV, null, 1.0, Math.max(3, (int) Math.round(d.wp / 8)), yb); if (has(s, "hasp")) { d.metal(rect(d.x1 - 9, d.tY + d.h * 0.45, d.x1 - 1, d.tY + d.h * 0.5), "metal:iron", 0.9); d.fill(rect(d.x1 - 7, d.tY + d.h * 0.5, d.x1 - 4, d.tY + d.h * 0.58), new double[] { 120, 90, 40 }, 255); } d.hinges(false); if (!has(s, "hasp")) d.handle(new double[] { 214, 176, 80 }, false); break; }
      case "batten": { d.planks(WV, null, 1.0, Math.max(3, (int) Math.round(d.wp / 6)), yb); for (int j = 0; j < 2; j++) { double yy = d.tY + d.h * (0.25 + 0.5 * j); d.wood(rect(d.x0 + 1, yy - 1.6, d.x1 - 1, yy + 1.6), WD, null, 0.8, 5, yy); } if (has(s, "knock")) for (double hx : new double[] { d.x0 + 3, d.x1 - 3 }) { d.metal(rect(hx - 1, d.tY + 2, hx + 1, d.tY + 9), "metal:iron", 0.8); d.metal(rect(hx - 1, yb - 9, hx + 1, yb - 2), "metal:iron", 0.8); } d.hinges(false); d.handle(new double[] { 60, 60, 66 }, true); break; }
      case "ledged": { d.planks(WV, null, 0.95, Math.max(3, (int) Math.round(d.wp / 6)), yb); for (int j = 0; j < 3; j++) { double yy = d.tY + d.h * (0.18 + 0.32 * j); d.wood(rect(d.x0 + 1, yy - 1.5, d.x1 - 1, yy + 1.5), WD, null, 0.85, 7, yy); } d.ln(d.x0 + 2, yb - d.h * 0.18, d.x1 - 2, d.tY + d.h * 0.18 + 1, 2.2, new double[] { 70, 46, 26 }); d.hinges(false); d.handle(new double[] { 60, 60, 66 }, true); break; }
      case "stud": { d.planks(WV, null, 1.0, Math.max(3, (int) Math.round(d.wp / 6)), yb); if (has(s, "strap")) { d.strap(d.tY + d.h * 0.3, d.wp * 0.8, true); d.strap(d.tY + d.h * 0.78, d.wp * 0.8, true); } d.studs(d.x0 + 3, d.x1 - 3, d.tY + (top(s) ? d.wp * 0.55 : 4), yb - 4, Math.max(2, (int) (d.wp / 6)), 6); d.handle(new double[] { 60, 60, 66 }, true); break; }
      case "strap": { d.planks(WV, null, 1.0, Math.max(3, (int) Math.round(d.wp / 6)), yb); for (double f2 : new double[] { 0.2, 0.52, 0.82 }) d.strap(d.tY + d.h * f2 + (top(s) ? d.wp * 0.25 : 0), d.wp * (f2 > 0.5 ? 0.9 : 1.0), true); d.handle(new double[] { 60, 60, 66 }, true); break; }
      case "clench": { d.planks(WD, null, 0.9, 4, yb); int nd = 7; for (int i = 0; i < nd; i++) { double t = (double) i / nd, xa = d.x0 + d.wp * t - d.wp * 0.2, xb = xa + d.wp / nd * 1.1; d.wood(new double[][] { { Math.max(d.x0, xa), yb }, { Math.max(d.x0, xb), yb }, { Math.min(d.x1, xb + d.wp * 0.5), d.tY + 1 }, { Math.min(d.x1, xa + d.wp * 0.5), d.tY + 1 } }, WV, null, 1.0, i * 9, 4); d.ln(xa, yb, xa + d.wp * 0.5, d.tY + 1, 0.5, DK); } d.studs(d.x0 + 3, d.x1 - 3, d.tY + 5, yb - 4, Math.max(2, (int) (d.wp / 6)), 6); d.handle(new double[] { 60, 60, 66 }, true); break; }
      case "half": { double m = d.tY + d.h * 0.5; d.planks(WV, null, 1.0, Math.max(3, (int) Math.round(d.wp / 6)), yb); d.fill(rect(d.x0, d.tY, d.x1, m - 1), new double[] { 12, 10, 10 }, 255); d.fill(rect(d.x0, d.tY, d.x1, d.tY + 4), new double[] { 28, 22, 18 }, 255); d.planks(WV, null, 0.7, 2, d.tY + 1); d.wood(rect(d.x0, d.tY, d.x1, d.tY + 3), WD, null, 0.7, 2, 2); d.wood(rect(d.x0, m - 1.5, d.x1, m + 1.5), WD, null, 0.85, 3, m); d.hinges(false); d.metal(rect(d.x1 - 6, m - 3, d.x1 - 1, m - 1.5), "metal:iron", 0.9); break; }
      case "panel": panels(d, s, tintP, yb); break;
      case "beaded": { d.planks(WV, null, 0.95, Math.max(4, (int) Math.round(d.wp / 3)), yb); for (int i = 1; i < Math.max(4, (int) Math.round(d.wp / 3)); i++) d.ln(d.x0 + d.wp * i / Math.max(4, (int) Math.round(d.wp / 3)), d.tY + 1, d.x0 + d.wp * i / Math.max(4, (int) Math.round(d.wp / 3)), yb, 0.45, new double[] { 90, 56, 30 }); d.hinges(false); d.handle(new double[] { 214, 176, 80 }, false); break; }
      case "marquetry": { d.wood(rect(d.x0, d.tY, d.x1, yb), WP, new double[] { 150, 80, 45 }, 1.0, 0, 0); double mx = d.cx, my = d.tY + d.h * 0.45, r = d.wp * 0.36; d.wood(new double[][] { { mx, my - r * 1.3 }, { mx + r, my }, { mx, my + r * 1.3 }, { mx - r, my } }, WV, new double[] { 250, 235, 200 }, 1.0, 5, 5); d.wood(new double[][] { { mx, my - r * 0.7 }, { mx + r * 0.5, my }, { mx, my + r * 0.7 }, { mx - r * 0.5, my } }, WD, null, 0.9, 1, 1); d.ln(mx, my - r * 1.3, mx + r, my, 0.6, DK); d.ln(mx + r, my, mx, my + r * 1.3, 0.6, DK); d.ln(mx, my + r * 1.3, mx - r, my, 0.6, DK); d.ln(mx - r, my, mx, my - r * 1.3, 0.6, DK); d.fill(rect(d.x0 + 1.5, d.tY + 1.5, d.x1 - 1.5, d.tY + 2.3), new double[] { 235, 215, 170 }, 255); d.fill(rect(d.x0 + 1.5, yb - 2.3, d.x1 - 1.5, yb - 1.5), new double[] { 235, 215, 170 }, 255); d.handle(new double[] { 214, 176, 80 }, false); break; }
      case "glaz": glazed(d, s, yb); break;
      case "louver": { boolean jal = has(s, "jalousie"), half = has(s, "half"); d.wood(rect(d.x0, d.tY, d.x1, yb), WV, null, 0.8, 0, 0); double yl = half ? d.tY + d.h * 0.52 : yb; int ns = (int) ((yl - d.tY - 4) / (jal ? 2.6 : 3.6)); double sh = (yl - d.tY - 4) / ns; for (int i = 0; i < ns; i++) { double yy = d.tY + 3 + i * sh; d.fill(rect(d.x0 + 2.4, yy + sh * 0.4, d.x1 - 2.4, yy + sh * 0.6 + 1), new double[] { 10, 8, 8 }, 255); d.wood(new double[][] { { d.x0 + 2, yy + sh * 0.7 }, { d.x1 - 2, yy }, { d.x1 - 2, yy + 1.6 }, { d.x0 + 2, yy + sh * 0.7 + 1.6 } }, WV, null, 1.05, 3, yy); } if (jal) d.metal(rect(d.cx - 0.5, d.tY + 3, d.cx + 0.5, yl - 1), "metal:bronze", 1.0); if (half) { d.wood(rect(d.x0 + 3, yl + 3, d.x1 - 3, yb - 3), WV, null, 0.8, 1, 1); d.ln(d.x0 + 3, yl + 3, d.x1 - 3, yl + 3, 0.7, DK); } d.handle(new double[] { 214, 176, 80 }, false); break; }
      case "lattice": { d.wood(rect(d.x0, d.tY, d.x1, yb), WV, null, 0.7, 0, 0); d.fill(rect(d.x0 + 2, d.tY + 2, d.x1 - 2, yb - 2), new double[] { 10, 8, 8 }, 255); double st = 5; for (double t = -d.h; t < d.wp + d.h; t += st) { double xa = d.x0 + t, xb = d.x0 + t + d.h; clipLine(d, xa, yb - 2, xb, d.tY + 2, 1.5, 1); clipLine(d, d.x0 + d.wp - t, yb - 2, d.x0 + d.wp - t - d.h, d.tY + 2, 1.5, 1); } d.hinges(false); d.handle(new double[] { 60, 60, 66 }, true); break; }
      case "slat": { d.wood(rect(d.x0, d.tY, d.x1, yb), WV, null, 0.75, 0, 0); d.fill(rect(d.x0 + 2, d.tY + 2, d.x1 - 2, yb - 2), new double[] { 10, 8, 8 }, 255); int n = Math.max(3, (int) (d.wp / 4)); for (int i = 0; i < n; i++) { double xa = d.x0 + 2 + (d.wp - 4) * (i + 0.2) / n; d.wood(rect(xa, d.tY + 2, xa + (d.wp - 4) / n * 0.55, yb - 2), WV, null, 1.0, i * 11, 0); } for (double f2 : new double[] { 0.12, 0.88 }) d.wood(rect(d.x0 + 1, d.tY + d.h * f2 - 1.5, d.x1 - 1, d.tY + d.h * f2 + 1.5), WD, null, 0.9, 2, 2); d.handle(new double[] { 60, 60, 66 }, true); break; }
      case "canvas": { double[][] P = d.band(d.x0 + 1.5, d.x1 - 1.5, d.tY + 1.5, yb - 1); if (Art.tex("sail:0") != null) dr.tex(Gfx.map(tf, P), "sail:0", 235, 235, 225, a, new double[] { 0.45, 0, 0, 0.45, d.x0, d.tY }); else d.fill(P, new double[] { 205, 190, 160 }, 255); for (int i = 1; i < 3; i++) d.ln(d.x0 + d.wp * i / 3, d.tY + 2, d.x0 + d.wp * i / 3, yb - 1, 0.5, new double[] { 150, 130, 100 }); d.wood(rect(d.x0 + 1.5, d.tY + 1.5, d.x1 - 1.5, d.tY + 3.5), WD, null, 0.9, 2, 2); d.wood(rect(d.x0 + 1.5, yb - 3.5, d.x1 - 1.5, yb - 1.5), WD, null, 0.9, 2, 2); for (int i = 0; i < 5; i++) d.dot(d.x0 + 3 + (d.wp - 6) * i / 4, d.tY + 2.5, 0.7, new double[] { 190, 160, 60 }); d.ln(d.x1 - 1, d.tY + 3, d.x1 - 1, yb - 3, 1.2, new double[] { 150, 120, 70 }); break; }
      case "screen": { d.wood(rect(d.x0, d.tY, d.x1, yb), WD, null, 0.9, 0, 0); d.wood(rect(d.x0 + 3, d.tY + 3, d.x1 - 3, yb - 3), WV, null, 1.05, 5, 5); d.ln(d.x0 + 3, d.tY + 3, d.x1 - 3, d.tY + 3, 0.6, DK); d.ln(d.x0 + 3, yb - 3, d.x1 - 3, yb - 3, 0.6, DK); d.metal(rect(d.x0 - 0.5, d.tY + 4, d.x0 + 2, d.tY + 6), "metal:iron", 0.8); d.metal(rect(d.x0 - 0.5, yb - 6, d.x0 + 2, yb - 4), "metal:iron", 0.8); d.handle(new double[] { 60, 60, 66 }, false); break; }
      case "copper": { d.planks(WD, null, 0.95, Math.max(3, (int) Math.round(d.wp / 6)), yb); d.metal(rect(d.x0 + 0.5, d.tY + 0.5, d.x1 - 0.5, yb - 0.5), "metal:bronze", 0.95); for (int i = 1; i < 3; i++) d.ln(d.x0 + d.wp * i / 3, d.tY + 1, d.x0 + d.wp * i / 3, yb - 1, 0.7, new double[] { 90, 54, 30 }); for (int i = 0; i < 4; i++) for (int j = 0; j < 7; j++) d.dot(d.x0 + 2 + (d.wp - 4) * i / 3.0, d.tY + 3 + (d.h - 6) * j / 6.0, 0.5, new double[] { 70, 44, 26 }); d.handle(new double[] { 60, 60, 66 }, true); break; }
      case "felt": { d.planks(WD, null, 0.9, 3, yb); d.fill(rect(d.x0 + 1.5, d.tY + 1.5, d.x1 - 1.5, yb - 1.5), new double[] { 96, 30, 28 }, 255); for (int i = 0; i < 40; i++) { double fx = d.x0 + 2 + ((i * 37) % 100) / 100.0 * (d.wp - 4), fy = d.tY + 2 + ((i * 53) % 100) / 100.0 * (d.h - 4); d.dot(fx, fy, 0.5, new double[] { 120, 44, 40 }); } d.wood(rect(d.x0 + 4, d.tY + 4, d.x1 - 4, d.tY + d.h * 0.4), WD, null, 0.85, 2, 2); d.fill(rect(d.x0 + 5.5, d.tY + 5.5, d.x1 - 5.5, d.tY + d.h * 0.4 - 1.5), new double[] { 255, 200, 110 }, 200); d.ln(d.cx, d.tY + 5.5, d.cx, d.tY + d.h * 0.4 - 1.5, 0.8, DK); d.metal(rect(d.x0 + 1, d.tY + d.h * 0.7, d.x1 - 1, d.tY + d.h * 0.7 + 2), "metal:iron", 0.8); d.handle(new double[] { 60, 60, 66 }, false); break; }
      default: d.planks(WV, null, 1.0, 4, yb);
    }
    if (coam) { d.wood(rect(d.x0 - 3, y - 5.5, d.x1 + 3, y), WD, null, 0.75, 4, 4); d.ln(d.x0 - 3, y - 5.5, d.x1 + 3, y - 5.5, 0.7, new double[] { 20, 14, 10 }); }
    if (has(s, "beak")) { d.wood(rect(d.x0 - 4, d.tY - 6, d.x1 + 4, d.tY - 2), WD, null, 0.95, 0, 0); for (int i = 0; i < 4; i++) d.gilt(new double[][] { { d.x0 + d.wp * (i + 0.2) / 4, d.tY - 5 }, { d.x0 + d.wp * (i + 0.5) / 4, d.tY - 7.5 }, { d.x0 + d.wp * (i + 0.8) / 4, d.tY - 5 } }); }
    if (has(s, "pintle")) for (double f2 : new double[] { 0.12, 0.85 }) { double yy = d.tY + d.h * f2; d.metal(rect(d.x0 - 2.5, yy - 1.2, d.x0 + 1, yy + 1.2), "metal:iron", 0.9); d.metal(rect(d.x0 - 3, yy - 3.5, d.x0 - 2, yy + 3.5), "metal:iron", 0.8); }
    if (has(s, "cartouche")) { double cy = d.tY - 6; d.gilt(new double[][] { { d.cx, cy - 6 }, { d.cx + 5, cy - 3 }, { d.cx + 5, cy + 2 }, { d.cx, cy + 6 }, { d.cx - 5, cy + 2 }, { d.cx - 5, cy - 3 } }); d.fill(new double[][] { { d.cx, cy - 4 }, { d.cx + 3, cy - 2 }, { d.cx + 3, cy + 1 }, { d.cx, cy + 4 }, { d.cx - 3, cy + 1 }, { d.cx - 3, cy - 2 } }, new double[] { 140, 36, 36 }, 255); d.ln(d.cx - 3, cy, d.cx + 3, cy, 0.8, new double[] { 226, 186, 80 }); d.ln(d.cx, cy - 4, d.cx, cy + 4, 0.8, new double[] { 226, 186, 80 }); d.scroll(d.cx - 5, cy + 2, 4, -1); d.scroll(d.cx + 5, cy + 2, 4, 1); }
    if (has(s, "pediment")) { double by = d.tY - 3; for (int sd = -1; sd <= 1; sd += 2) { double ex = d.cx + sd * (d.wp / 2 + 3), ix = d.cx + sd * 2.5; d.wood(new double[][] { { ex, by }, { ix, by - d.wp * 0.22 }, { ix, by - d.wp * 0.22 - 2.2 }, { ex, by - 2.2 } }, WP, new double[] { 190, 130, 80 }, 1.0, 3, 3); } d.dot(d.cx, by - d.wp * 0.2, 2.2, new double[] { 226, 186, 80 }); d.fill(rect(d.x0 - 3.5, by - 0.5, d.x1 + 3.5, by + 2), new double[] { 110, 74, 44 }, 255); }
    if (has(s, "garland")) { double gy = d.tY - 3; d.ln(d.x0 - 3, gy, d.x1 + 3, gy, 1.2, new double[] { 70, 46, 26 }); for (int i = 0; i < 12; i++) { double t = i / 11.0, gx = d.x0 - 2 + (d.wp + 4) * t, sag = Math.sin(t * Math.PI) * 3.5; d.dot(gx, gy + sag, 1.4, new double[] { 70, 130, 70 }); if (i % 4 == 2) d.dot(gx, gy + sag, 1.4, new double[] { 220, 120, 120 }); } for (double rx : new double[] { d.x0 - 2, d.x1 + 2 }) { d.dot(rx, gy, 2.2, new double[] { 226, 186, 80 }); d.dot(rx, gy, 1, new double[] { 150, 40, 40 }); } }
    if (has(s, "caryatid")) for (int sd = -1; sd <= 1; sd += 2) { double px = d.cx + sd * (d.wp / 2 + 5); d.wood(rect(px - 2.5, d.tY + 8, px + 2.5, y), WP, new double[] { 215, 200, 180 }, 0.95, px, 0); d.wood(new double[][] { { px - 3.5, d.tY + 3 }, { px + 3.5, d.tY + 3 }, { px + 2.5, d.tY + 8 }, { px - 2.5, d.tY + 8 } }, WP, new double[] { 215, 200, 180 }, 1.0, px, 4); d.dot(px, d.tY - 1, 2.2, new double[] { 225, 200, 170 }); d.ln(px - 2, d.tY + 14, px - 2, y - 3, 0.5, new double[] { 130, 115, 95 }); d.ln(px + 2, d.tY + 14, px + 2, y - 3, 0.5, new double[] { 130, 115, 95 }); }
    if (has(s, "rococo")) { d.scroll(d.cx - 4, d.tY - 2, 5, -1); d.scroll(d.cx + 4, d.tY - 2, 5, 1); d.scroll(d.x0 + 4, y - 8, 4, 1); d.scroll(d.x1 - 4, y - 8, 4, -1); }
  }
  static boolean top(String[] s) { return !s[4].equals("flat"); }
  static void clipLine(DoorArt d, double ax, double ay, double bx, double by, double th, int unused) {      // a lattice slat, cut to the leaf
    double lo = d.x0 + 2, hi = d.x1 - 2, dx = bx - ax; if (Math.abs(dx) < 1e-6) return; double t0 = (lo - ax) / dx, t1 = (hi - ax) / dx; if (t0 > t1) { double q = t0; t0 = t1; t1 = q; } t0 = Math.max(0, t0); t1 = Math.min(1, t1); if (t0 >= t1) return;
    d.wood(new double[][] { { ax + dx * t0, ay + (by - ay) * t0 - th }, { ax + dx * t1, ay + (by - ay) * t1 - th }, { ax + dx * t1, ay + (by - ay) * t1 + th }, { ax + dx * t0, ay + (by - ay) * t0 + th } }, WV, null, 1.0, 3, 3);
  }
  /** stile-and-rail panelling: the options say how many (CxR), raised / bolection / painted / gilt / baroque / privy */
  static void panels(DoorArt d, String[] s, double[] tintP, double yb) {
    String[] o = s[6].split(" "); int cols = 1, rows = 2; for (String t : o) if (t.matches("\\d+x\\d+")) { cols = Integer.parseInt(t.split("x")[0]); rows = Integer.parseInt(t.split("x")[1]); }
    boolean raised = has(s, "raised"), bol = has(s, "bolection"), gilt = has(s, "gilt"), baroque = has(s, "baroque"), privy = has(s, "privy");
    double st = Math.max(2.6, d.wp * 0.14); if (tintP != null) d.paint(d.band(d.x0, d.x1, -1e9, yb), tintP, 1.0, 0, 0); else d.wood(d.band(d.x0, d.x1, -1e9, yb), WV, null, 1.0, 0, 0);
    double pw = (d.wp - st * (cols + 1)) / cols, rail = st, ph = (yb - d.tY - rail * (rows + 1)) / rows;
    for (int c = 0; c < cols; c++) for (int r = 0; r < rows; r++) { double ax = d.x0 + st + c * (pw + st), ay = d.tY + rail + r * (ph + rail), bx = ax + pw, by = ay + ph; if (ay < d.lt(ax + pw / 2) + 1) continue;
      if (tintP != null) d.paint(rect(ax, ay, bx, by), tintP, bol ? 1.05 : 0.85, ax * 3, ay * 3); else d.wood(rect(ax, ay, bx, by), WV, null, bol ? 0.95 : 0.72, ax * 3, ay * 3);                                                // the panel sits back from the frame: dark top and left edge, light bottom and right
      d.ln(ax, ay, bx, ay, 1.0, new double[] { 30, 20, 12 }); d.ln(ax, ay, ax, by, 1.0, new double[] { 30, 20, 12 }); d.ln(ax, by, bx, by, 0.7, new double[] { 235, 205, 160 }); d.ln(bx, ay, bx, by, 0.7, new double[] { 235, 205, 160 });
      if (raised || baroque) { double in = Math.min(pw, ph) * 0.22; if (tintP != null) d.paint(rect(ax + in, ay + in, bx - in, by - in), tintP, 1.15, ax * 3 + 7, ay * 3); else d.wood(rect(ax + in, ay + in, bx - in, by - in), WV, null, 0.95, ax * 3 + 7, ay * 3); d.ln(ax + in, by - in, bx - in, by - in, 0.6, new double[] { 20, 12, 8 }); d.ln(bx - in, ay + in, bx - in, by - in, 0.6, new double[] { 20, 12, 8 }); }
      if (bol) { d.ln(ax - 0.8, ay - 0.8, bx + 0.8, ay - 0.8, 1.3, new double[] { 215, 165, 110 }); d.ln(ax - 0.8, by + 0.8, bx + 0.8, by + 0.8, 1.3, new double[] { 215, 165, 110 }); d.ln(ax - 0.8, ay - 0.8, ax - 0.8, by + 0.8, 1.3, new double[] { 215, 165, 110 }); d.ln(bx + 0.8, ay - 0.8, bx + 0.8, by + 0.8, 1.3, new double[] { 215, 165, 110 }); }
      if (baroque) { d.scroll(ax + pw * 0.3, ay + ph * 0.5, Math.min(pw, ph) * 0.26, 1); d.scroll(bx - pw * 0.3, ay + ph * 0.5, Math.min(pw, ph) * 0.26, -1); d.dot((ax + bx) / 2, (ay + by) / 2, 1.5, new double[] { 226, 186, 80 }); }
      if (gilt) d.ln(ax + 1, ay + 1, bx - 1, ay + 1, 0.9, new double[] { 226, 186, 80 });
      if (privy && r == 0) for (int i = 0; i < 3; i++) d.fill(rect(ax + pw * 0.25, ay + ph * (0.25 + 0.2 * i), bx - pw * 0.25, ay + ph * (0.25 + 0.2 * i) + 1), new double[] { 8, 6, 6 }, 255); }
    if (has(s, "trompe") || has(s, "painted") && !gilt && tintP != null && !has(s, "rococo") && !has(s, "garland")) { /* the painted panels look raised: a painted highlight along the top-left of each */ }
    d.hinges(false); d.handle(new double[] { 214, 176, 80 }, false);
  }
  /** glazed doors: wooden stiles, glass with sky light and muntins; half = glass in the upper half only */
  static void glazed(DoorArt d, String[] s, double yb) {
    String[] o = s[6].split(" "); int cols = 2, rows = 3; for (String t : o) if (t.matches("\\d+x\\d+")) { cols = Integer.parseInt(t.split("x")[0]); rows = Integer.parseInt(t.split("x")[1]); }
    boolean half = has(s, "half"), french = has(s, "french"), bal = has(s, "balcony"); double st = Math.max(2.4, d.wp * 0.11), gy1 = half ? d.tY + d.h * 0.55 : yb - (bal ? d.h * 0.18 : st * 1.6);
    d.wood(d.band(d.x0, d.x1, -1e9, yb), WV, null, 0.95, 0, 0);
    double gx0 = d.x0 + st, gx1 = d.x1 - st, gy0 = d.tY + st; double[][] G = d.band(gx0, gx1, gy0, gy1); d.fill(G, new double[] { 24, 34, 44 }, BEHIND != null ? 150 : 255); if (BEHIND != null) BEHIND.accept(G); d.fill(G, new double[] { 150, 195, 215 }, 90); d.fill(new double[][] { { gx0, gy1 }, { gx0 + (gx1 - gx0) * 0.5, gy1 }, { gx0 + (gx1 - gx0) * 0.9, Math.max(gy0, gy1 - (gy1 - gy0) * 0.55) }, { gx0, Math.max(gy0, gy1 - (gy1 - gy0) * 0.55) } }, new double[] { 235, 245, 250 }, 70);
    for (int i = 1; i < cols; i++) { double mx = gx0 + (gx1 - gx0) * i / cols; d.wood(rect(mx - 0.5, Math.max(gy0, d.lt(mx)), mx + 0.5, gy1), WD, null, 0.9, i, 0); }
    for (int j = 1; j < rows; j++) { double my = gy0 + (gy1 - gy0) * j / rows; d.wood(rect(gx0, my - 0.5, gx1, my + 0.5), WD, null, 0.9, j, 0); }
    if (french) { d.wood(rect(d.cx - 0.7, d.tY, d.cx + 0.7, yb), WD, null, 0.8, 3, 0); d.metal(rect(d.cx - 3, d.tY + d.h * 0.5, d.cx + 3, d.tY + d.h * 0.5 + 0.8), "metal:bronze", 1.0); }
    if (half) { d.wood(rect(d.x0 + st, gy1 + st * 0.5, d.x1 - st, yb - st), WV, null, 0.8, 5, 5); d.ln(d.x0 + st, gy1 + st * 0.5, d.x1 - st, gy1 + st * 0.5, 0.8, new double[] { 30, 20, 12 }); }
    if (bal) { double ry = yb - d.h * 0.2; d.wood(rect(d.x0 - 2, ry - 1, d.x1 + 2, ry + 1), WD, null, 0.95, 4, 4); for (int i = 0; i <= 7; i++) d.wood(rect(d.x0 - 1.5 + (d.wp + 3) * i / 7.0 - 0.6, ry + 1, d.x0 - 1.5 + (d.wp + 3) * i / 7.0 + 0.6, yb), WD, null, 1.0, i * 3, 0); }
    d.handle(new double[] { 214, 176, 80 }, false);
  }
}
