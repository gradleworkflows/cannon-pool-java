import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
/** LongLab out : a sailor with each kind of long gun: guard, aim, fire, butt stroke, reload */
public class LongLab {
  static BufferedImage cell(int fig, CrewAnim.Style st, int act, CrewAnim.Atk atk, double u, double flash, double Z, int W, int H) {
    double[] J = new double[CrewAnim.N]; CrewAnim.target(act, st, atk, u, 0, 0.5, 1.3, J);
    Batch2 b = new Batch2(); CrewRig.Look lk = new CrewRig.Look(); lk.fig = fig; lk.style(st); lk.flash = flash; CrewRig.draw(b, CrewRig.T(0, 0), J, lk);
    SoftRaster sr = new SoftRaster(W, H); sr.clear(86, 110, 130); sr.view(34, -20, Z); sr.draw(b, null); return sr.image();
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); java.util.ArrayList<String> idl = new java.util.ArrayList<>(); for (String c : new String[] { "musket", "rifle", "blunderbuss", "carbine" }) for (Firearms.Gun g0 : Firearms.all()) if (g0.cls.equals(c)) { idl.add(g0.id); break; } String[] ids = idl.toArray(new String[0]); int W = 300, H = 190; double Z = 3.4;
    BufferedImage o = new BufferedImage(6 * W, ids.length * H, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = o.createGraphics();
    for (int r = 0; r < ids.length; r++) { Weapon w = Weapon.get(ids[r]); CrewAnim.Style st = CrewAnim.style(w, null); CrewAnim.Atk sh = st.atk[0], bu = st.atk.length > 1 ? st.atk[1] : st.atk[0];
      BufferedImage[] c = { cell(3, st, CrewAnim.A_GUARD, null, 0, 0, Z, W, H), cell(3, st, CrewAnim.A_ATTACK, sh, 0.35, 0, Z, W, H), cell(3, st, CrewAnim.A_ATTACK, sh, 0.52, 1, Z, W, H), cell(3, st, CrewAnim.A_ATTACK, sh, 0.8, 0, Z, W, H), cell(3, st, CrewAnim.A_ATTACK, bu, 0.5, 0, Z, W, H), cell(3, st, CrewAnim.A_RELOAD, null, 0, 0, Z, W, H) };
      for (int k = 0; k < 6; k++) g.drawImage(c[k], k * W, r * H, null); g.setColor(java.awt.Color.WHITE); g.drawString(w.name + "  " + w.family + " L=" + String.format("%.2f", w.lenM), 4, r * H + 12); }
    ImageIO.write(o, "png", new java.io.File(a[0] + "_long.png"));
  }
}
