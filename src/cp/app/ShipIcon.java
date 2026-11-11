package cp.app;

import cp.*;
import cp.draw.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;

/** The ship's own render as a small two-tone picture (black and coffee brown) with a transparent background (for the chart): the meshes the battle draws are rasterised twice, on black and on white, and the shape is recovered from the difference. */
public final class ShipIcon {
  private ShipIcon() {}
  static final int[] CB = { 14, 10, 8 }, CAFE = { 128, 98, 62 };      // black, and the coffee brown of the chart's water lines
  public static final String KEY = "gui:shipicon"; public static int w, h;
  static void grow(double[] bb, cp.draw.Batch2 b, double[] M) {
    for (int o = 0; o + 5 < b.n * cp.draw.Batch2.STRIDE; o += cp.draw.Batch2.STRIDE) { if ((Float.floatToRawIntBits(b.v[o + 4]) >>> 24) < 8) continue; double x = b.v[o], y = b.v[o + 1]; if (M != null) { double nx = M[0] * x + M[2] * y + M[4], ny = M[1] * x + M[3] * y + M[5]; x = nx; y = ny; }
      bb[0] = Math.min(bb[0], x); bb[1] = Math.min(bb[1], y); bb[2] = Math.max(bb[2], x); bb[3] = Math.max(bb[3], y); }
  }
  /** renders the player's ship from a scene that holds it; registers the picture under KEY and returns true */
  public static boolean make(SceneView scene, Body p) {
    try {
      if (scene == null || p == null || scene.ships.isEmpty()) return false;
      double[] bb = { 1e18, 1e18, -1e18, -1e18 };                    // the painted area of the ship in world units, from its meshes
      for (SceneView.ShipDraw d : scene.ships) if (d.v != null) { grow(bb, d.v.stat, d.v.model); grow(bb, d.v.dyn, null); }
      if (bb[2] <= bb[0] || bb[3] <= bb[1]) return false; int W = 560; double z = W / (bb[2] - bb[0]), cx = (bb[0] + bb[2]) / 2, cy = (bb[1] + bb[3]) / 2; int H = Math.max(8, (int) Math.ceil((bb[3] - bb[1]) * z)); W += 2; H += 2;
      BufferedImage[] im = new BufferedImage[2];
      for (int k = 0; k < 2; k++) { SoftRaster sr = new SoftRaster(W, H); int bg = k == 0 ? 0 : 255; sr.clear(bg, bg, bg); sr.view(cx, cy, z);
        for (SceneView.ShipDraw d : scene.ships) if (d.v != null) { sr.draw(d.v.stat, d.v.model, 1, false); sr.draw(d.v.dyn, null, 1, false); } im[k] = sr.image(); }
      BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB); double[] al = new double[W * H], lu = new double[W * H]; double sum = 0, cnt = 0;
      for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int a = im[0].getRGB(x, y), b = im[1].getRGB(x, y); double t = 0, l = 0;
        for (int s = 0; s < 3; s++) { int sh = 16 - 8 * s; int va = (a >> sh) & 255, vb = (b >> sh) & 255; t += 1 - (vb - va) / 255.0; l += va; } t = Math.max(0, Math.min(1, t / 3)); al[y * W + x] = t;
        if (t > 0.02) { lu[y * W + x] = l / 3 / t; sum += lu[y * W + x] * t; cnt += t; } }
      double thr = cnt > 0 ? sum / cnt : 60;                                  // the ship's two tones: what is darker than its average is black, the rest is the chart's coffee brown
      for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { double t = al[y * W + x]; if (t < 0.02) { out.setRGB(x, y, 0); continue; }
        double k = Math.max(0, Math.min(1, (lu[y * W + x] - thr) / 14 + 0.5)); k = k * k * (3 - 2 * k);
        int r = (int) Math.round(CB[0] + (CAFE[0] - CB[0]) * k), g = (int) Math.round(CB[1] + (CAFE[1] - CB[1]) * k), bl = (int) Math.round(CB[2] + (CAFE[2] - CB[2]) * k);
        out.setRGB(x, y, ((int) Math.round(t * 255) << 24) | (r << 16) | (g << 8) | bl); }
      // crop to the painted area
      int x0 = W, x1 = 0, y0 = H, y1 = 0; for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) if ((out.getRGB(x, y) >>> 24) > 8) { x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); }
      if (x1 <= x0 || y1 <= y0) return false; BufferedImage crop = out.getSubimage(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
      double k = Math.min(1.0, 240.0 / crop.getWidth()); int nw = Math.max(8, (int) (crop.getWidth() * k)), nh = Math.max(4, (int) (crop.getHeight() * k));
      BufferedImage sm = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_ARGB); java.awt.Graphics2D g = sm.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.drawImage(crop, 0, 0, nw, nh, null); g.dispose();
      ByteArrayOutputStream bo = new ByteArrayOutputStream(); ImageIO.write(sm, "png", bo); Art.replace(KEY, bo.toByteArray(), nw, nh); w = nw; h = nh; return true;
    } catch (Exception | Error e) { return false; }
  }
}
