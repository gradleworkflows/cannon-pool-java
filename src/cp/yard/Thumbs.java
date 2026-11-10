package cp.yard;

import cp.app.Ui;
import cp.draw.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.Base64;
import javax.imageio.ImageIO;

/** The small picture saved with a ship in the gallery: the shipyard view as it was when it was saved, 160 x 90, stored as a base64 PNG. */
public final class Thumbs {
  private Thumbs() {}
  public static final int W = 160, H = 90;
  /** a texture key for a stored picture (registers its pixels with Art), or null */
  public static String register(String b64) {
    if (b64 == null || b64.isEmpty()) return null;
    try { byte[] png = Base64.getDecoder().decode(b64); String key = "thumb:" + b64.length() + ":" + Integer.toHexString(b64.hashCode()); Art.dynamic(key, png, W, H); return key; } catch (RuntimeException e) { return null; }
  }
  /** renders a yard screen (its rectangles, already drawn into ui) and cuts out the view area, scaled to the thumbnail size */
  public static String make(Ui ui) {
    try {
      SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
      BufferedImage im = sr.image(), out = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
      int cw = 880, ch = 495, cx = 200, cy = 132;                           // the middle of the canvas, 16:9
      java.awt.Graphics2D g = out.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.setRenderingHint(java.awt.RenderingHints.KEY_RENDERING, java.awt.RenderingHints.VALUE_RENDER_QUALITY);
      BufferedImage half = new BufferedImage(cw / 2, ch / 2, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D h = half.createGraphics(); h.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
      h.drawImage(im.getSubimage(cx, cy, cw, ch), 0, 0, cw / 2, ch / 2, null); h.dispose();       // two steps keep thin ropes visible
      g.drawImage(half, 0, 0, W, H, null); g.dispose();
      ByteArrayOutputStream bo = new ByteArrayOutputStream(); ImageIO.write(out, "png", bo); return Base64.getEncoder().encodeToString(bo.toByteArray());
    } catch (Exception | Error e) { return null; }
  }
}
