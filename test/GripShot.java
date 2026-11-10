import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO; import java.util.*;
/** GripShot out.png : the hands close up for every weapon in its ready pose (and one attack frame) */
public class GripShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); CrewRig.load(); Weapon.load(); ArrayList<Weapon> L = new ArrayList<>(); for (Weapon w : Weapon.all()) if (w.hands > 0 && !w.prop && !w.id.equals("pistol")) L.add(w);
    int W = 300, H = 260, cols = 6, rows = (L.size() * 2 + cols - 1) / cols; BufferedImage o = new BufferedImage(cols * W, rows * H, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = o.createGraphics(); int i = 0;
    for (Weapon w : L) for (int v = 0; v < 2; v++) {
      CrewAnim.Style st = CrewAnim.style(w, v == 1 && w.hands == 1 && !w.family.equals("dagger") ? Weapon.get("dirk") : null); double[] J = new double[CrewAnim.N];
      if (v == 0) CrewAnim.target(CrewAnim.A_GUARD, st, null, 0, 0, 0.5, 1, J); else CrewAnim.target(CrewAnim.A_ATTACK, st, st.atk[0], st.atk[0].hit, 0, 0.5, 1, J);
      Batch2 b = new Batch2(); CrewRig.Look lk = new CrewRig.Look(); lk.fig = 5 + i; lk.style(st); CrewRig.draw(b, CrewRig.T(0, 0), J, lk);
      double[] hh = CrewRig.lastHandA == null ? new double[] { 20, -30 } : CrewRig.lastHandA; SoftRaster sr = new SoftRaster(W, H); sr.clear(86, 110, 130); sr.view(hh[0] + 6, hh[1] - 4, 9.0); sr.draw(b, null); g.drawImage(sr.image(), (i % cols) * W, (i / cols) * H, null); g.setColor(java.awt.Color.WHITE); g.drawString(w.id + (v == 0 ? " guard" : " " + st.atk[0].name), (i % cols) * W + 4, (i / cols) * H + 12); i++;
    }
    ImageIO.write(o, "png", new java.io.File(a[0]));
  }
}
