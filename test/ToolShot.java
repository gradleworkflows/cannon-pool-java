import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO; import java.awt.*;
/** ToolShot out.png [zoom]: a sailor in each gun-service step with his tool (placeholder poses: the baked frames of the gun clips do not exist yet) */
public class ToolShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); double Z = a.length > 1 ? Double.parseDouble(a[1]) : 3.2;
    int[] acts = { CrewAnim.A_RAM, CrewAnim.A_SWAB, CrewAnim.A_WORM, CrewAnim.A_POWDER, CrewAnim.A_PRICK, CrewAnim.A_FIRE, CrewAnim.A_AIM, CrewAnim.A_AIM, CrewAnim.A_AIM, CrewAnim.A_AIM, CrewAnim.A_AIM };
    String[] keys = { null, null, null, null, null, null, null, null, "rodman", "mallet", "mallet" }; int[] roles = { 0, 0, 0, 0, 0, 0, 0, 2, 0, 1, 0 };
    String[] pn = { "rammer", "sponge", "worm", "ladle", "pricker", "linstock", "handspike", "quadrant", "ratchet_bar", "mallet", "crank" }; double[] pl = { 2.4, 2.4, 2.2, 2.2, 0.5, 1.4, 1.6, 0.4, 2.0, 0.5, 0.5 };
    int cw = 230, W = cw * acts.length / 2 + 40, H = 640; BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB); Graphics2D g = out.createGraphics(); g.setColor(new Color(60, 52, 44)); g.fillRect(0, 0, W, H); g.setColor(Color.WHITE);
    for (int i = 0; i < acts.length; i++) {
      double[] J = new double[CrewAnim.N]; CrewAnim.target(acts[i], new CrewAnim.Style(), null, 0.5, 0.3, 0.5, 1.3, J);
      Batch2 b = new Batch2(); CrewRig.Look lk = new CrewRig.Look(); lk.fig = 5 + i; lk.prop = pn[i]; lk.propLen = pl[i]; CrewRig.draw(b, CrewRig.T(0, 0), J, lk);
      SoftRaster sr = new SoftRaster(cw, 320); sr.clear(86, 110, 130); sr.view(14, -16, Z); sr.draw(b, null); g.drawImage(sr.image(), (i % (acts.length / 2 + 1)) * cw, (i / (acts.length / 2 + 1)) * 320, null); g.drawString(pn[i], (i % (acts.length / 2 + 1)) * cw + 6, (i / (acts.length / 2 + 1)) * 320 + 14);
    }
    ImageIO.write(out, "png", new java.io.File(a[0])); System.out.println("ok");
  }
}
