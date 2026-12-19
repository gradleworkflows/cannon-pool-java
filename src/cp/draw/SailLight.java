package cp.draw;

import cp.*;
import java.util.*;
import static cp.draw.Gfx.*;

/** What makes a sail cloth and not plastic: the sun on its belly (the lit side toward the sun, the far edges falling away into shadow), the folds lit on one side and in shade on the other,
 *  the glow of a low sun coming through thin canvas, and the wind's ripples running across it from luff to leech. Drawn over the sail's picture; it reads the real position of the sun in the sky. */
public final class SailLight {
  private SailLight() {}
  /** the sun as the sky has it now: x (-1 left .. 1 right of the screen), elevation 0..1, how bright the day is 0..1 */
  public static double sx = 0, elev = 0.5, bright = 1; public static int bucket;
  public static boolean ON = true;
  public static void setSun(double hour) { SkyState s = SkyState.at(hour); sx = (s.sunX - 0.5) * 2.2; elev = Math.min(1, s.sunE / 0.56); bright = s.sunV; bucket = (int) Math.round(hour * 12) * 4 + (int) Math.round(bright * 3); }
  static final double[] SHADE = { 28, 34, 66 }, SUNC = { 255, 246, 220 }, GLOW = { 255, 130, 45 };

  static double[][] inset(double[][] P, double cx, double cy, double f, double ox, double oy) { double[][] o = new double[P.length][]; for (int i = 0; i < P.length; i++) o[i] = new double[] { cx + ox + f * (P[i][0] - cx), cy + oy + f * (P[i][1] - cy) }; return o; }
  static void clipped(Painter dr, double[][] subj, List<double[][]> pieces, double[] col, int a, Tf tf) {
    if (a <= 0) return; for (double[][] pc : pieces) { double[][] q = Gfx.clipConvex(subj, pc); if (q != null && q.length >= 3) poly(dr, q, col, Math.min(255, a), tf); }
  }
  /** s: the sail as it is cut now; rest: in still air (or null); pieces: the convex pieces of the cloth left whole */
  public static void shade(Painter dr, double[][] s, double[][] rest, List<double[][]> pieces, Tf tf, double t, Sails.Wind wind, boolean furled) {
    if (!ON || furled || s == null || s.length < 3 || pieces == null || pieces.isEmpty()) return;
    double x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9; double cx = 0, cy = 0; for (double[] q : s) { x0 = Math.min(x0, q[0]); x1 = Math.max(x1, q[0]); y0 = Math.min(y0, q[1]); y1 = Math.max(y1, q[1]); cx += q[0]; cy += q[1]; } cx /= s.length; cy /= s.length;
    double w = x1 - x0, h = y1 - y0, size = Math.max(w, h); if (size < 7) return;
    double belly = 0; if (rest != null && rest.length == s.length) { for (int i = 0; i < s.length; i++) belly += Math.hypot(s[i][0] - rest[i][0], s[i][1] - rest[i][1]); belly /= s.length; } double bb = Math.min(1, belly / (0.07 * size));     // how full the sail is blown
    double day = Math.max(0.12, bright), wsp = wind != null ? Math.min(1.2, wind.speed) : 0.5;
    double lx = sx, ly = -(0.35 + 0.8 * elev), ll = Math.hypot(lx, ly); lx /= ll; ly /= ll;
    double low = Math.max(0, 1 - elev * 1.4) * bright;          // a low sun shines through the canvas: warm, strongest toward the sun's edge
    double[] sunCol = { SUNC[0] + (GLOW[0] - SUNC[0]) * low, SUNC[1] + (GLOW[1] - SUNC[1]) * low, SUNC[2] + (GLOW[2] - SUNC[2]) * low };
    int nu = (int) Math.max(8, Math.min(56, w / 1.8)), nv = (int) Math.max(6, Math.min(30, h / 2.4)); double gw = w / nu, gh = h / nv; boolean ripple = size > 14 && wsp > 0.15 && GfxCloth.VIEW.z > 0.3;
    double dir = wind != null && wind.dir < 0 ? -1 : 1, ph = t * (0.35 + 0.6 * wsp), nrip = Math.max(2.5, w / 13), full = (0.55 + 0.45 * bb);
    // the light on the cloth is worked out as two profiles, across and down, each laid on as thin strips: smooth, and a handful of strokes instead of a grid
    for (int pass = 0; pass < 2; pass++) { int n = pass == 0 ? nu : nv;
      for (int q = 0; q < n; q++) { double u = (q + 0.5) / n, lit;
        if (pass == 0) { double a = (u - 0.5 - 0.2 * lx) / 0.36; lit = 0.5 * Math.exp(-a * a * 0.9) * full * 1.0 - 0.12;       // across: the belly is full of light where it faces the sun, and falls away to the luff and the leech
          if (ripple) lit += 0.07 * Math.min(1, wsp) * Math.sin(2 * Math.PI * (dir * u * nrip - ph)) * (0.4 + 0.6 * Math.min(1, bb + 0.25)); }       // the wind's ripples run from luff to leech
        else { double b = (u - 0.42 - 0.12 * ly) / 0.5; lit = 0.4 * Math.exp(-b * b * 0.9) * full - 0.1 - 0.22 * Math.max(0, u - 0.62) / 0.38; }       // down: the foot lies in the shadow of the sail below and of the deck
        double[] col; int al; if (lit > 0) { col = sunCol; al = (int) (lit * 200 * bright * (0.6 + 0.4 * elev + 0.55 * low)); } else { col = SHADE; al = (int) (-lit * 190 * (0.55 + 0.45 * day)); }
        if (al < 1) continue; double[][] r = pass == 0 ? new double[][] { { x0 + q * gw, y0 - 1 }, { x0 + (q + 1) * gw, y0 - 1 }, { x0 + (q + 1) * gw, y1 + 1 }, { x0 + q * gw, y1 + 1 } } : new double[][] { { x0 - 1, y0 + q * gh }, { x1 + 1, y0 + q * gh }, { x1 + 1, y0 + (q + 1) * gh }, { x0 - 1, y0 + (q + 1) * gh } };
        clipped(dr, r, pieces, col, al, tf); } }
  }
  /** a fold of the cloth: a thin shade, with a thin light beside it on the side toward the sun */
  public static void fold(Painter dr, double[][] ln, Tf tf) {
    if (!ON || ln == null || ln.length < 2) return; double lx = sx, ly = -(0.35 + 0.8 * elev), ll = Math.hypot(lx, ly); lx /= ll; ly /= ll;
    ribbon(dr, ln, 3.4, SHADE, 26, tf); ribbon(dr, ln, 1.6, SHADE, 46, tf);       // a soft crease in the cloth, shade only: no white line
    if (bright > 0.06) { double[][] o = new double[ln.length][]; for (int i = 0; i < ln.length; i++) o[i] = new double[] { ln[i][0] + lx * 1.8, ln[i][1] + ly * 1.8 }; ribbon(dr, o, 2.6, SUNC, (int) (16 * bright), tf); }      // and the faintest light on the side toward the sun
  }
}
