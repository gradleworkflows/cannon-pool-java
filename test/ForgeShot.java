import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import java.util.*;
public class ForgeShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load();
    for (int k = 0; k < 4; k++) { Forge.Gun g = Forge.template(k); Forge.Stats s = Forge.stats(g); System.out.printf(Locale.ROOT, "%-9s len %.0f wid %.1f mass %.3f cal %.2f spd %.2f dmg %.2f reload %.2f hp %.0f safeP %.0f weak@%.0f gold %.0f days %.0f ok %s %s%n", g.name, s.len, s.wid, s.mass, s.cal, s.spd, s.dmg, s.reload, s.hp, s.safeP, s.weakX, s.gold, s.days, s.ok, s.problem); }
    int W = 1100, H = 560; BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB); java.awt.Graphics2D g2 = out.createGraphics(); g2.setColor(new java.awt.Color(28, 32, 42)); g2.fillRect(0, 0, W, H); int y = 10;
    for (int k = 0; k < 4; k++) for (int m = 0; m < 4; m++) if (k == 0 || m == 0) {
      Forge.Gun g = Forge.template(k); int[] r = Forge.render(g, Forge.METALS[m]); BufferedImage im = new BufferedImage(r[0], r[1], BufferedImage.TYPE_INT_ARGB); im.setRGB(0, 0, r[0], r[1], Arrays.copyOfRange(r, 4, r.length), 0, r[0]);
      g2.drawImage(im, 10, y, null); y += r[1] + 6; }
    javax.imageio.ImageIO.write(out, "png", new java.io.File(a[0]));
  }
}
