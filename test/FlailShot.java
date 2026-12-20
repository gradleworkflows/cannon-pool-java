import cp.draw.*; import cp.*;
/** the assembled flail (photographed haft, live chain, photographed head) at rest and mid-swing: FlailShot out.png */
public class FlailShot { public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Weapon w = Weapon.get("flail"), bw = Weapon.get(w.ballItem); double mpx = 420, k = mpx / w.pxm; Batch2 b = new Batch2();
    for (int v = 0; v < 2; v++) {
      double ox = 120 + v * 380, oy = 20, hh = w.h * k;
      double[] M = { k, 0, 0, k, ox - (w.x + w.cx) * k, oy - w.y * k }; double[][] c = { { w.x, w.y }, { w.x + w.w, w.y }, { w.x + w.w, w.y + w.h }, { w.x, w.y + w.h } }, P = new double[4][];
      for (int i = 0; i < 4; i++) P[i] = new double[] { M[0] * c[i][0] + M[2] * c[i][1] + M[4], M[1] * c[i][0] + M[3] * c[i][1] + M[5] };
      b.tex(P, Weapon.ATLAS, 255, 255, 255, 255, M);
      Chain.State s = new Chain.State(); int n = Math.max(4, (int) Math.round(w.chainLen / 0.055)); double seg = w.chainLen * mpx / n; s.x = new double[n + 1]; s.y = new double[n + 1];
      for (int i = 0; i <= n; i++) { double t = i / (double) n; s.x[i] = ox + (v == 0 ? Math.sin(t * 0.5) : t * 1.2) * w.chainLen * mpx * 0.6; s.y[i] = oy + hh + (v == 0 ? Math.cos(t * .5) : 1 - t * .35) * w.chainLen * mpx * t; }
      s.bvx = v == 1 ? 22 : 0; s.bvy = v == 1 ? 6 : 0; Chain.paint(b, s, mpx, w.ballR, 255, 255, 255, 255, bw, w.ballK, Weapon.get(w.linkItem));
    }
    SoftRaster sr = new SoftRaster(760, 560); sr.clear(150, 200, 235); sr.view(380, 280, 1); sr.draw(b, null);
    javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok"); } }
