import cp.draw.*; import cp.*;
/** flail2, chain whip and double flail, each after a simulated swing: NewShot out.png */
public class NewShot { public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); String[] ids = { "flail2", "chain", "double_flail" }; double mpx = 300; Batch2 b = new Batch2();
    for (int v = 0; v < 3; v++) {
      Weapon w = Weapon.get(ids[v]), bw = Weapon.get(w.ballItem), lw = Weapon.get(w.linkItem); double k = mpx / w.pxm, ox = 220 + v * 420, oy = 150, hh = w.h * k;
      double[] M = { k, 0, 0, k, ox - (w.x + w.cx) * k, oy - w.y * k }; double[][] c = { { w.x, w.y }, { w.x + w.w, w.y }, { w.x + w.w, w.y + w.h }, { w.x, w.y + w.h } }, P = new double[4][];
      for (int i = 0; i < 4; i++) P[i] = new double[] { M[0] * c[i][0] + M[2] * c[i][1] + M[4], M[1] * c[i][0] + M[3] * c[i][1] + M[5] };
      b.tex(P, Weapon.ATLAS, 255, 255, 255, 255, M);
      for (int e = 0; e < (w.chain2 ? 2 : 1); e++) {
        Chain.State s = new Chain.State(); double ay = e == 0 ? oy + hh : oy, dir = e == 0 ? 1 : -1;
        for (int f = 0; f < 90; f++) { double ang = f / 90.0 * 1.6; double sw = Math.sin(ang * 2.4) * 0.35 * mpx;           // a swing of the handle side to side
          Chain.step(s, ox + sw * (f < 70 ? 1 : 0.2), ay, 0, dir, mpx, w.chainLen, 1.0 / 60, w.chainMass); }
        Chain.paint(b, s, mpx, w.ballR, 255, 255, 255, 255, bw, w.ballK, lw);
      }
    }
    SoftRaster sr = new SoftRaster(1300, 780); sr.clear(150, 200, 235); sr.view(650, 330, 1); sr.draw(b, null);
    javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok"); } }
