package cp.draw;

import cp.Design;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.*;
import javax.imageio.ImageIO;

/** How the hull's roundness catches the light, worked out from the ship's own shape: the beam at every point of the side view comes from the end sections, the taper and the hull slices,
 *  and its slope (how fast the beam changes going down and going toward the ends) tilts the surface toward or away from the light. Baked once per hull shape into one small picture. */
public final class HullLight {
  public final String key; public final double x0, y0, step;
  HullLight(String key, double x0, double y0, double step) { this.key = key; this.x0 = x0; this.y0 = y0; this.step = step; }
  static final Map<Long, HullLight> DONE = new HashMap<>();

  /** the light picture for this hull (null if it has none to show) */
  public static HullLight of(Design d) {
    if (d == null) return null; double[] bx = d.hullBoxNS(); if (bx == null || bx[1] - bx[0] < 40 || bx[3] - bx[2] < 12) return null;
    long sig = d.hullSig(); HullLight h = DONE.get(sig); if (h != null) return h;
    if (DONE.size() > 40) DONE.clear();
    double step = Math.max(3, (bx[1] - bx[0]) / 200); int W = (int) Math.ceil((bx[1] - bx[0]) / step) + 2, H = (int) Math.ceil((bx[3] - bx[2]) / step) + 2;
    double[][] bv = new double[W + 2][H + 2];
    for (int i = 0; i < W + 2; i++) for (int j = 0; j < H + 2; j++) bv[i][j] = d.breadth(bx[0] + (i - 1) * step, bx[2] + (j - 1) * step);
    double[][] r = new double[W][H]; double el = Math.toRadians(Math.max(8, Math.min(88, d.lightEl))), az = Math.toRadians(d.lightAz), str = Math.max(0, Math.min(4, d.lightStr)); double lz = Math.sin(el), lx = Math.cos(el) * Math.sin(az), ly = -Math.cos(el) * Math.cos(az);   // the sun
    for (int i = 0; i < W; i++) for (int j = 0; j < H; j++) {
      double gain = 2.5 * str, gx = gain * (bv[i + 2][j + 1] - bv[i][j + 1]) / (2 * step), gy = gain * (bv[i + 1][j + 2] - bv[i + 1][j]) / (2 * step), nl = Math.sqrt(gx * gx + gy * gy + 1);
      r[i][j] = (-gx * lx - gy * ly + lz) / nl / lz; }
    BufferedImage im = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
    for (int i = 0; i < W; i++) for (int j = 0; j < H; j++) {
      double s = 0, c = 0; for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { int u = i + a, v = j + b; if (u >= 0 && v >= 0 && u < W && v < H) { s += r[u][v]; c++; } } double q = s / c;
      int argb; if (q < 1) { double a = Math.min(0.92, (1 - q) * 1.15 * str); argb = ((int) Math.round(255 * a) << 24) | (6 << 16) | (8 << 8) | 16; } else { double a = Math.min(0.30, (q - 1) * 0.5 * str); argb = ((int) Math.round(255 * a) << 24) | (255 << 16) | (238 << 8) | 205; }
      im.setRGB(i, j, argb); }
    String key = "hull:lit:" + Long.toHexString(sig);
    try { ByteArrayOutputStream o = new ByteArrayOutputStream(); ImageIO.write(im, "png", o); Art.dynamic(key, o.toByteArray(), W, H); } catch (Exception e) { return null; }
    h = new HullLight(key, bx[0] - step, bx[2] - step, step); DONE.put(sig, h); return h;
  }
}
