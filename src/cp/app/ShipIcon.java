package cp.app;

import cp.*;
import cp.draw.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import javax.imageio.ImageIO;

/** The ship's own render as a small picture with a transparent background (for the chart): the meshes the battle draws are rasterised twice, on black and on white, and the alpha is recovered from the difference. */
public final class ShipIcon {
  private ShipIcon() {}
  public static final String KEY = "gui:shipicon"; public static int w, h;
  /** renders the player's ship from a scene that holds it; registers the picture under KEY and returns true */
  public static boolean make(SceneView scene, Body p) {
    try {
      if (scene == null || p == null || scene.ships.isEmpty()) return false;
      double[] hs = Game.hullSize(p); double half = Math.max(40, hs[0]), up = Math.max(30, hs[2] * 1.9 + 30), dr = Math.max(8, hs[1]);
      int W = 560; double z = W / (2 * half * 1.08); int H = (int) Math.ceil((up + dr + 24) * z); double cy = p.y - up / 2 + dr / 2;
      BufferedImage[] im = new BufferedImage[2];
      for (int k = 0; k < 2; k++) { SoftRaster sr = new SoftRaster(W, H); int bg = k == 0 ? 0 : 255; sr.clear(bg, bg, bg); sr.view(p.x, cy, z);
        for (SceneView.ShipDraw d : scene.ships) if (d.v != null) { sr.draw(d.v.stat, d.v.model, 1, false); sr.draw(d.v.dyn, null, 1, false); } im[k] = sr.image(); }
      BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
      for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int a = im[0].getRGB(x, y), b = im[1].getRGB(x, y); int[] c = new int[3]; double al = 0;
        for (int s = 0; s < 3; s++) { int sh = 16 - 8 * s; int va = (a >> sh) & 255, vb = (b >> sh) & 255; al += 1 - (vb - va) / 255.0; c[s] = va; } al = Math.max(0, Math.min(1, al / 3));
        if (al < 0.02) { out.setRGB(x, y, 0); continue; } int r = (int) Math.min(255, c[0] / al), g = (int) Math.min(255, c[1] / al), bl = (int) Math.min(255, c[2] / al);
        out.setRGB(x, y, ((int) Math.round(al * 255) << 24) | (r << 16) | (g << 8) | bl); }
      // crop to the painted area
      int x0 = W, x1 = 0, y0 = H, y1 = 0; for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) if ((out.getRGB(x, y) >>> 24) > 8) { x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y); }
      if (x1 <= x0 || y1 <= y0) return false; BufferedImage crop = out.getSubimage(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
      double k = Math.min(1.0, 240.0 / crop.getWidth()); int nw = Math.max(8, (int) (crop.getWidth() * k)), nh = Math.max(4, (int) (crop.getHeight() * k));
      BufferedImage sm = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_ARGB); java.awt.Graphics2D g = sm.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.drawImage(crop, 0, 0, nw, nh, null); g.dispose();
      ByteArrayOutputStream bo = new ByteArrayOutputStream(); ImageIO.write(sm, "png", bo); Art.replace(KEY, bo.toByteArray(), nw, nh); w = nw; h = nh; return true;
    } catch (Exception | Error e) { return false; }
  }
}
