import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
/** CrewLab out_prefix : contact sheets of the puppet (poses, attacks of the four weapon states) */
public class CrewLab {
  static BufferedImage cell(int fig, CrewAnim.Style st, int act, CrewAnim.Atk atk, double u, double ph, double flash, double Z, int W, int H) {
    double[] J = new double[CrewAnim.N]; CrewAnim.target(act, st, atk, u, ph, 0.5, 1.3, J);
    Batch2 b = new Batch2(); CrewRig.Look lk = new CrewRig.Look(); lk.fig = fig; lk.style(st); lk.flash = flash;
    CrewRig.draw(b, CrewRig.T(0, 0), J, lk);
    SoftRaster sr = new SoftRaster(W, H); sr.clear(86, 110, 130); sr.view(10, -13, Z); sr.draw(b, null); return sr.image();
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); CrewRig.load();
    int W = 200, H = 150; double Z = 4.6;
    // sheet 1: poses
    Object[][] P = { { CrewAnim.A_IDLE, 0.0 }, { CrewAnim.A_WALK, 0.0 }, { CrewAnim.A_WALK, 1.6 }, { CrewAnim.A_RUN, 0.4 }, { CrewAnim.A_STAIR, 0.5 }, { CrewAnim.A_CLIMB, 0.9 }, { CrewAnim.A_JUMP, 0.12 }, { CrewAnim.A_JUMP, 0.4 }, { CrewAnim.A_JUMP, 0.9 }, { CrewAnim.A_DEAD, 1.0 }, { CrewAnim.A_HIT, 0.0 } };
    BufferedImage o = new BufferedImage(P.length * W, 3 * H, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = o.createGraphics();
    int[] figs = { 0, 10, 29 };
    for (int r = 0; r < 3; r++) for (int c = 0; c < P.length; c++) { int act = (Integer) P[c][0]; double v = (Double) P[c][1]; double u = act == CrewAnim.A_JUMP ? v : act == CrewAnim.A_DEAD ? 1 : 0; double ph = act == CrewAnim.A_JUMP || act == CrewAnim.A_DEAD ? 0 : v; g.drawImage(cell(figs[r], CrewAnim.legacy(r == 2 ? CrewAnim.SWORD : 0), act, null, u, ph, 0, Z, W, H), c * W, r * H, null); }
    ImageIO.write(o, "png", new java.io.File(a[0] + "_poses.png"));
    // sheet 2: attacks, one row per attack of every loadout, 5 moments
    int rows = 0; for (int lo = 0; lo < 4; lo++) rows += CrewAnim.legacy(lo).atk.length;
    BufferedImage o2 = new BufferedImage(6 * W, rows * H, BufferedImage.TYPE_INT_RGB); g = o2.createGraphics(); int r = 0;
    for (int lo = 0; lo < 4; lo++) for (CrewAnim.Atk k : CrewAnim.legacy(lo).atk) {
      double[] ts = { 0, 0.25, k.hit - 0.08, k.hit, k.hit + 0.15, 0.9 };
      for (int c = 0; c < 6; c++) { double fl = k.flashAt >= 0 && ts[c] >= k.flashAt ? Math.max(0, 1 - (ts[c] - k.flashAt) / 0.2) : 0; g.drawImage(cell(lo * 5 + 2, CrewAnim.legacy(lo), CrewAnim.A_ATTACK, k, ts[c], 0, fl, Z, W, H), c * W, r * H, null); }
      g.setColor(java.awt.Color.WHITE); g.drawString(CrewAnim.legacy(lo).name + ": " + k.name, 4, r * H + 12); r++;
    }
    ImageIO.write(o2, "png", new java.io.File(a[0] + "_attacks.png"));
  }
}
