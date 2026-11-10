import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO; import java.util.*;
/** WeaponLab prefix : contact sheets of every weapon: one row per attack, 6 moments each, plus the ready pose and the real sizes */
public class WeaponLab {
  static final int W = 300, H = 190; static final double Z = 3.0;
  static BufferedImage cell(int fig, CrewAnim.Style st, int act, CrewAnim.Atk atk, double u, double flash) {
    double[] J = new double[CrewAnim.N]; CrewAnim.target(act, st, atk, u, 0, 0.5, 1.3, J);
    Batch2 b = new Batch2(); CrewRig.Look lk = new CrewRig.Look(); lk.fig = fig; lk.style(st); lk.flash = flash;
    for (int i = 0; i < 2; i++) b.fill(new double[][] { { -80, 0 }, { 150, 0 }, { 150, 10 }, { -80, 10 } }, 70, 52, 38, 255);
    CrewRig.draw(b, CrewRig.T(0, 0), J, lk);
    SoftRaster sr = new SoftRaster(W, H); sr.clear(86, 110, 130); sr.view(14, -22, Z); sr.draw(b, null); return sr.image();
  }
  static void sheet(String file, List<CrewAnim.Style> styles, int fig0) throws Exception {
    int rows = 0; for (CrewAnim.Style s : styles) rows += s.atk.length + 1;
    BufferedImage o = new BufferedImage(7 * W, rows * H, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = o.createGraphics(); int r = 0, k0 = 0;
    for (CrewAnim.Style s : styles) {
      g.drawImage(cell(fig0 + k0, s, CrewAnim.A_IDLE, null, 0, 0), 0, r * H, null); g.drawImage(cell(fig0 + k0, s, CrewAnim.A_GUARD, null, 0, 0), W, r * H, null); g.drawImage(cell(fig0 + k0, s, CrewAnim.A_BLOCK, null, 0, 0), 2 * W, r * H, null);
      g.drawImage(cell(fig0 + k0, s, CrewAnim.A_WALK, null, 0, 0), 3 * W, r * H, null);
      g.setColor(java.awt.Color.WHITE); g.drawString(s.name + "  (idle, guard, block, walk)", 4, r * H + 12); r++;
      for (CrewAnim.Atk k : s.atk) {
        double[] ts = { 0, 0.25, k.hit - 0.1, k.hit, k.hit + 0.15, 0.9, 1 };
        for (int c = 0; c < 7; c++) { double fl = k.flashAt >= 0 && ts[c] >= k.flashAt ? Math.max(0, 1 - (ts[c] - k.flashAt) / 0.2) : 0; g.drawImage(cell(fig0 + k0, s, CrewAnim.A_ATTACK, k, ts[c], fl), c * W, r * H, null); }
        g.drawString(String.format("%s  dur %.2f  range %.0f..%.0f  dmg %.0f-%.0f", k.name, k.dur, k.minR, k.maxR, k.dmin, k.dmax), 4, r * H + 12); r++;
      }
      k0++;
    }
    ImageIO.write(o, "png", new java.io.File(file));
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); CrewRig.load(); Weapon.load();
    for (Weapon w : Weapon.all()) System.out.printf("%-13s %-9s hands %d len %.2f m = %.1f px  reach %.2f  grip %.2f/%.2f%n", w.id, w.family, w.hands, w.lenM, w.lenPx(), w.reach(), w.gripA, w.gripB);
    ArrayList<CrewAnim.Style> A = new ArrayList<>(), B = new ArrayList<>(), C = new ArrayList<>();
    for (String id : new String[] { "rapier", "rapier_cage" }) A.add(CrewAnim.style(Weapon.get(id), id.equals("rapier") ? Weapon.get("dirk") : null));
    for (String id : new String[] { "stiletto", "arming", "sabre", "basket" }) A.add(CrewAnim.style(Weapon.get(id), id.equals("sabre") ? Weapon.PISTOL : null));
    for (String id : new String[] { "longsword", "zweihander", "flamberge" }) B.add(CrewAnim.style(Weapon.get(id), null));
    for (String id : new String[] { "spear", "halberd" }) B.add(CrewAnim.style(Weapon.get(id), null));
    C.add(CrewAnim.style(Weapon.get("morning_star"), null)); C.add(CrewAnim.style(Weapon.get("dirk"), null)); C.add(CrewAnim.style(null, null)); C.add(CrewAnim.style(Weapon.PISTOL, null));
    sheet(a[0] + "_w1.png", A, 2); sheet(a[0] + "_w2.png", B, 11); sheet(a[0] + "_w3.png", C, 20);
  }
}
