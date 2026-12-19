package cp.draw;

import cp.*;
import java.util.*;
import static cp.draw.Gfx.*;

/** The rope work of a square sail as it was made and rigged in the age of sail: the bolt-rope sewn round the whole edge (stitched to the canvas), the cringles (eyes worked into the bolt-rope) at the clews and along the leeches,
 *  the robands that lash the head to the yard, the reef bands with their reef points, and the buntlines that gather the foot up to the yard. */
public final class SailTrim {
  private SailTrim() {}
  public static boolean ON = true;
  static final double[] ROPE = { 224, 196, 150 }, STITCH = { 52, 42, 32 }, TAR = { 60, 44, 30 };
  static double area(double[][] P) { double a = 0; for (int i = 0; i < P.length; i++) { double[] p = P[i], q = P[(i + 1) % P.length]; a += p[0] * q[1] - q[0] * p[1]; } return a; }

  /** the bolt-rope round the sail's edge, a row of stitches just inside it, and the cringles at the corners and up the sides */
  public static void border(Painter dr, double[][] s, double k, Tf tf) {
    if (!ON || s == null || s.length < 3) return; double z = GfxCloth.VIEW.z; boolean fine = z > 0.45;
    double sg = area(s) >= 0 ? 1 : -1, th = 1.7, ph = 0; int n = s.length; double[] tint = { ROPE[0] * k, ROPE[1] * k, ROPE[2] * k };
    for (int i = 0; i < n; i++) { double[] a = s[i], b = s[(i + 1) % n]; double l = Math.hypot(b[0] - a[0], b[1] - a[1]); if (l < 0.05) continue;
      if (!rope(dr, a[0], a[1], b[0], b[1], th, tint, 255, tf, ph)) line(dr, a[0], a[1], b[0], b[1], th, tint, 255, tf);
      ph += l / (th * 3.2);
      if (fine && l > 3) { double ux = (b[0] - a[0]) / l, uy = (b[1] - a[1]) / l, nx = -uy * sg, ny = ux * sg;       // the stitches that hold the bolt-rope to the canvas: a dash every few pixels, a little inside the rope
        for (double t = 1.2; t + 0.8 < l; t += 2.6) { double x = a[0] + ux * t + nx * 1.45, y = a[1] + uy * t + ny * 1.45; line(dr, x, y, x + ux * 1.0 + nx * 0.5, y + uy * 1.0 + ny * 0.5, 0.45, STITCH, 150, tf); } } }
    // the corners (the clews and the earings) carry a big cringle; the sides carry smaller ones where the bowlines and leechlines are made fast
    double perim = 0; for (int i = 0; i < n; i++) perim += Math.hypot(s[(i + 1) % n][0] - s[i][0], s[(i + 1) % n][1] - s[i][1]); double step = Math.max(14, perim / 14), acc = step * 0.5;
    for (int i = 0; i < n; i++) { double[] p = s[(i + n - 1) % n], c = s[i], q = s[(i + 1) % n]; double a1 = Math.atan2(c[1] - p[1], c[0] - p[0]), a2 = Math.atan2(q[1] - c[1], q[0] - c[0]), d = Math.abs(Math.atan2(Math.sin(a2 - a1), Math.cos(a2 - a1)));
      if (d > 0.7 && Math.hypot(q[0] - c[0], q[1] - c[1]) + Math.hypot(c[0] - p[0], c[1] - p[1]) > 8) cringle(dr, c[0], c[1], 4.4, k, tf); }
    for (int i = 0; i < n; i++) { double[] a = s[i], b = s[(i + 1) % n]; double l = Math.hypot(b[0] - a[0], b[1] - a[1]); boolean side = Math.abs(b[1] - a[1]) > Math.abs(b[0] - a[0]) * 0.8;
      double t = acc - 0; while (t < l) { if (side && l > 16 && t > 4 && t < l - 4) cringle(dr, a[0] + (b[0] - a[0]) * t / l, a[1] + (b[1] - a[1]) * t / l, 3.0, k, tf); t += step; } acc = t - l; }
  }
  static void cringle(Painter dr, double x, double y, double size, double k, Tf tf) {
    for (int i = 0; i < 12; i++) { double a0 = i * Math.PI / 6, a1 = (i + 1.1) * Math.PI / 6, r = size * 0.5; line(dr, x + r * Math.cos(a0), y + r * Math.sin(a0), x + r * Math.cos(a1), y + r * Math.sin(a1), Math.max(0.6, size * 0.22), new double[] { ROPE[0] * k * 0.85, ROPE[1] * k * 0.85, ROPE[2] * k * 0.85 }, 255, tf); }
  }
  /** the horizontal extent of the polygon at height y (min and max x of where its edges cross), or null */
  static double[] slice(double[][] s, double y) {
    double lo = 1e18, hi = -1e18; int n = s.length; for (int i = 0; i < n; i++) { double[] a = s[i], b = s[(i + 1) % n]; if ((a[1] <= y && b[1] > y) || (b[1] <= y && a[1] > y)) { double x = a[0] + (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]); lo = Math.min(lo, x); hi = Math.max(hi, x); } }
    return hi < lo ? null : new double[] { lo, hi };
  }
  /** the work of a sail that hangs from a yard: robands, reef bands and points, buntlines. y = {x0, y0, x1, y1, thickness, sail index}; s = the sail */
  public static void rig(Painter dr, double[][] s, double[] y, double k, Tf tf) {
    if (!ON || s == null || s.length < 3) return; double z = GfxCloth.VIEW.z; double top = 1e18, bot = -1e18, x0 = 1e18, x1 = -1e18; for (double[] q : s) { top = Math.min(top, q[1]); bot = Math.max(bot, q[1]); x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); }
    double H = bot - top, W = x1 - x0; if (H < 12 || W < 12) return; double[] tint = { ROPE[0] * k, ROPE[1] * k, ROPE[2] * k };
    // the robands: short lashings that hold the head of the sail to the yard, each one a turn round the yard and through an eyelet in the sail
    double yl = Math.hypot(y[2] - y[0], y[3] - y[1]); int nr = (int) Math.max(4, yl / 9.5);
    for (int i = 0; i <= nr; i++) { double u = (i + 0.5) / (nr + 1), px = y[0] + (y[2] - y[0]) * u, py = y[1] + (y[3] - y[1]) * u; if (px < x0 - 1 || px > x1 + 1) continue; double th = y[4] != 0 ? y[4] : 2.6;
      line(dr, px - 0.8, py - th * 0.55, px + 0.8, py + th * 0.55 + 1.8, 0.95, tint, 255, tf); circle(dr, px + 0.8, py + th * 0.55 + 1.8, 0.7, TAR, 255, tf, 6); }
    // the reef bands: a strip of doubled canvas across the sail, one or two, with the reef points hanging through it in pairs
    if (z > 0.3) for (double d : H > 46 ? new double[] { 0.27, 0.52 } : new double[] { 0.34 }) {
      double yy = top + d * H, bh = Math.max(2.2, H * 0.04); double[] a = slice(s, yy + 0.3), b = slice(s, yy + bh - 0.3); if (a == null || b == null) continue; double xl = Math.max(a[0], b[0]) + 1.2, xr = Math.min(a[1], b[1]) - 1.2; if (xr - xl < 8) continue;
      poly(dr, new double[][] { { xl, yy }, { xr, yy }, { xr, yy + bh }, { xl, yy + bh } }, new double[] { 255, 248, 230 }, 26, tf);
      line(dr, xl, yy, xr, yy, 0.5, STITCH, 120, tf); line(dr, xl, yy + bh, xr, yy + bh, 0.5, STITCH, 120, tf);
      for (double x = xl + 3; x < xr - 2; x += Math.max(6.5, W / 14)) { double[] pt = { tint[0] * 0.8, tint[1] * 0.8, tint[2] * 0.8 }; line(dr, x, yy + 0.3, x - 0.2, yy + bh + 2.6, 0.7, pt, 235, tf); line(dr, x + 1.1, yy + bh - 0.2, x + 1.0, yy + bh + 2.2, 0.55, pt, 200, tf); }
    }
    // the buntlines: from the foot, over the face of the sail, up to the yard, which is how the sail is gathered up to be furled
    if (z > 0.3 && H > 30) for (double u : new double[] { 0.3, 0.7 }) {
      double[] f = slice(s, bot - 1.2); if (f == null) continue; double fx = f[0] + (f[1] - f[0]) * u, hx = x0 + W * (0.38 + 0.24 * u), yy = top + 1.0, sag = 0.02 * W;
      double px = fx, py = bot - 0.8; int seg = 6; for (int i = 1; i <= seg; i++) { double t = i / (double) seg, nx = fx + (hx - fx) * t + Math.sin(t * Math.PI) * sag * (u < 0.5 ? -1 : 1), ny = bot - 0.8 + (yy - (bot - 0.8)) * t; if (!rope(dr, px, py, nx, ny, 0.95, tint, 255, tf, i * 0.31)) line(dr, px, py, nx, ny, 0.9, tint, 255, tf); px = nx; py = ny; }
      circle(dr, hx, yy, 1.1, TAR, 255, tf, 8);
    }
  }
}
