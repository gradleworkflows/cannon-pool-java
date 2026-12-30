package cp.yard;

import cp.*;
import cp.app.Ui;
import java.util.*;

/** The help layers of the cut screens (plan and cross): each one can be switched off, so the screen is not crowded.
 *  SIDE = the full side silhouette, OTHER = the small reference of the other cut type, DECKS, GUNS, MASTS, TIPS = short written hints. */
final class CutHelp {
  private CutHelp() {}
  static boolean open = true, side = true, other = true, decks = true, guns = false, masts = false, tips = true;
  static final double[] SIL = { 70, 96, 130 }, EDGE = { 215, 230, 248 }, YEL = { 255, 230, 90 }, CYAN = { 110, 210, 255 };

  /** the HELP toggles in a left panel */
  static void panel(Yui l, String otherName) {
    l.sep(); if (l.btn(open ? "HELP LAYERS: shown (click to hide)" : "HELP LAYERS: hidden", Yui.BTN, open)) open = !open;
    if (!open) return;
    int g = l.grid(new String[] { side ? "side silhouette: ON" : "side silhouette: off", other ? otherName + ": ON" : otherName + ": off", decks ? "decks: ON" : "decks: off", guns ? "guns: ON" : "guns: off", masts ? "masts: ON" : "masts: off", tips ? "tips: ON" : "tips: off" }, 2, -1);
    if (g == 0) side = !side; if (g == 1) other = !other; if (g == 2) decks = !decks; if (g == 3) guns = !guns; if (g == 4) masts = !masts; if (g == 5) tips = !tips;
  }
  static double[] hull(Yard y) { double[] b = y.hullBox(); return b == null ? new double[] { -100, 100, 0, 100 } : b; }
  static double halfTop(Yard y, double x, double[] hy) { double m = 0; for (int i = 0; i <= 12; i++) m = Math.max(m, y.stationHalf(false, x, hy[0] + (hy[1] - hy[0]) * i / 12.0)); return m; }

  static void frame(Ui ui, double x, double y0, double w, double h, String title) {
    ui.panel(x - 4, y0 - 4, w + 8, h + 8, 240); ui.rect(x, y0, w, h, new double[] { 8, 20, 40 }, 255); ui.text(x + 6, y0 + 4, 10, title, new double[] { 200, 215, 235 }, false);
  }
  /** a small cross-section of the hull at design x, with the cut height marked (ySel = NaN: none) */
  static void crossInset(Ui ui, Yard y, double bx, double by, double w, double h, double x, double ySel) {
    double[] hy = Plans.heightRange(y); frame(ui, bx, by, w, h, "CROSS SECTION here  (x " + Math.round(x) + ")");
    double hm = 10; for (int i = 0; i <= 12; i++) hm = Math.max(hm, y.stationHalf(false, x, hy[0] + (hy[1] - hy[0]) * i / 12.0));
    double sc = Math.min((w - 20) / (2 * Math.max(hm, 30)), (h - 34) / Math.max(1, hy[1] - hy[0])), cx = bx + w / 2, top = by + 22;
    int N = 13; double[][] p = new double[2 * N][]; for (int i = 0; i < N; i++) { double v = hy[0] + (hy[1] - hy[0]) * i / (N - 1.0), hw = y.stationHalf(false, x, v); p[i] = new double[] { cx - hw * sc, top + (v - hy[0]) * sc }; p[2 * N - 1 - i] = new double[] { cx + hw * sc, top + (v - hy[0]) * sc }; }
    ui.rects.fill(p, SIL[0], SIL[1], SIL[2], 255); for (int i = 0; i < p.length; i++) { double[] u = p[i], v = p[(i + 1) % p.length]; if (i == N - 1) continue; ui.line(u[0], u[1], v[0], v[1], 1.4, EDGE, 230); }
    if (!Double.isNaN(ySel)) { double ly = top + (ySel - hy[0]) * sc; ui.line(bx + 6, ly, bx + w - 6, ly, 2, YEL, 255); }
  }
  /** a small top-down silhouette of the ship (its widest outline), with the section at design x marked */
  static void planInset(Ui ui, Yard y, double bx, double by, double w, double h, double xMark) {
    double[] b = hull(y), hy = Plans.heightRange(y); frame(ui, bx, by, w, h, "TOP VIEW (widest outline)");
    int N = 40; double[] hs = new double[N + 1]; double hm = 10; for (int i = 0; i <= N; i++) { hs[i] = halfTop(y, b[0] + (b[1] - b[0]) * i / N, hy); hm = Math.max(hm, hs[i]); }
    double sc = Math.min((w - 20) / (b[1] - b[0]), (h - 34) / (2 * hm)), cy = by + 22 + (h - 26) / 2, x0 = bx + 10;
    double[][] p = new double[2 * (N + 1)][]; for (int i = 0; i <= N; i++) { double px = x0 + (b[1] - b[0]) * i / N * sc; p[i] = new double[] { px, cy - hs[i] * sc }; p[2 * N + 1 - i] = new double[] { px, cy + hs[i] * sc }; }
    ui.rects.fill(p, SIL[0], SIL[1], SIL[2], 255); for (int i = 0; i < p.length; i++) { double[] u = p[i], v = p[(i + 1) % p.length]; ui.line(u[0], u[1], v[0], v[1], 1.4, EDGE, 230); }
    double mx = x0 + (xMark - b[0]) * sc; ui.line(mx, by + 20, mx, by + h - 4, 2, YEL, 255);
  }
  /** guns and masts seen from the front or the back at design x (cross screen): rings at (z, y) */
  static void crossMarks(Ui ui, Yard y, double x, java.util.function.DoubleUnaryOperator fu, java.util.function.DoubleUnaryOperator fv) {
    if (guns) for (Design.Mount m : y.td.mounts) if (Math.abs(m.x - x) < 28) { double px = fu.applyAsDouble(m.z), py = fv.applyAsDouble(m.y); ui.line(px - 5, py, px + 5, py, 2, new double[] { 255, 200, 120 }, 255); ui.line(px, py - 5, px, py + 5, 2, new double[] { 255, 200, 120 }, 255); }
    if (masts) for (Mast m : y.td.masts) if (Math.abs(m.x - x) < 14) { double px = fu.applyAsDouble(m.z), py = fv.applyAsDouble(m.y); ui.line(px - 6, py - 6, px + 6, py + 6, 2, new double[] { 190, 255, 160 }, 255); ui.line(px - 6, py + 6, px + 6, py - 6, 2, new double[] { 190, 255, 160 }, 255); ui.text(px + 8, py - 6, 10, "mast", new double[] { 190, 255, 160 }, false); }
  }
}
