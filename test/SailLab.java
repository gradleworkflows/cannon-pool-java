import cp.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.*; import java.awt.geom.*; import java.awt.image.BufferedImage; import java.util.*;

/** SailLab out.png [rig...] : every sail preset drawn on a mast of each rig (the rows), side by side, in a light breeze: the sail cloth, its yards, and the mast */
public class SailLab {
  static final JsonReader JR = new JsonReader();
  public static void main(String[] a) throws Exception {
    String out = a[0]; String[] rigs = a.length > 1 ? Arrays.copyOfRange(a, 1, a.length) : new String[] { "square", "gaff", "lateen" };
    String[] kinds = YardRig.CUST_LIST; int cw = 240, ch = 320; BufferedImage im = new BufferedImage(cw * (kinds.length + 1), ch * rigs.length, BufferedImage.TYPE_INT_RGB); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setColor(new Color(150, 195, 225)); g.fillRect(0, 0, im.getWidth(), im.getHeight());
    for (int r = 0; r < rigs.length; r++) for (int c = 0; c <= kinds.length; c++) {
      String kind = c == 0 ? null : kinds[c - 1]; String js = "{\"x\":0,\"y\":0,\"h\":150,\"rig\":\"" + rigs[r] + "\",\"tiers\":1" + (kind == null ? "" : ",\"cs\":[" + YardRig.custPresetJson(kind, rigs[r]) + "]") + "}";
      Mast m = Mast.from(JR.parse(js)); Sails.Wind w = new Sails.Wind(1, 0.35); Sails.Shape sh = Sails.mastShape(m, 1, 1.3, w, false);
      AffineTransform at = g.getTransform(); g.translate(c * cw + cw * 0.5, r * ch + ch - 40); g.scale(0.9, 0.9);
      g.setColor(new Color(110, 80, 50)); path(g, sh.pole, true);
      for (double[][] s : sh.sails) { g.setColor(new Color(236, 228, 208)); path(g, s, true); g.setColor(new Color(150, 140, 120)); g.setStroke(new BasicStroke(1f)); poly(g, s); }
      g.setColor(new Color(170, 160, 140)); for (double[][] f : sh.folds) poly(g, f);
      g.setColor(new Color(80, 55, 35)); for (double[] y : sh.yards) { g.setStroke(new BasicStroke((float) y[4])); g.draw(new Line2D.Double(y[0], y[1], y[2], y[3])); }
      g.setTransform(at); g.setColor(Color.BLACK); g.setFont(new Font("SansSerif", Font.PLAIN, 12)); g.drawString(rigs[r] + " / " + (kind == null ? "rig's own" : kind), c * cw + 8, r * ch + 16);
    }
    javax.imageio.ImageIO.write(im, "png", new java.io.File(out)); System.out.println("saved " + out);
  }
  static void path(Graphics2D g, double[][] p, boolean fill) { if (p.length < 2) return; Path2D.Double q = new Path2D.Double(); q.moveTo(p[0][0], p[0][1]); for (int i = 1; i < p.length; i++) q.lineTo(p[i][0], p[i][1]); q.closePath(); g.fill(q); }
  static void poly(Graphics2D g, double[][] p) { for (int i = 0; i + 1 < p.length; i++) g.draw(new Line2D.Double(p[i][0], p[i][1], p[i + 1][0], p[i + 1][1])); }
}
