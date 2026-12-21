import cp.draw.*; import cp.*; import java.util.*;
/** multi-chain flails after a simulated swing: MetShot out.png id1 id2 ... */
public class MetShot { public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); double mpx = 400; Batch2 b = new Batch2(); int nW = a.length - 1;
    for (int v = 0; v < nW; v++) {
      Weapon w = Weapon.get(a[v + 1]); double k = mpx / w.pxm, ox = 200 + v * 400, oy = 100, hh = w.h * k;
      double[] M = { k, 0, 0, k, ox - (w.x + w.cx) * k, oy - w.y * k }; double[][] c = { { w.x, w.y }, { w.x + w.w, w.y }, { w.x + w.w, w.y + w.h }, { w.x, w.y + w.h } }, P = new double[4][];
      for (int i = 0; i < 4; i++) P[i] = new double[] { M[0] * c[i][0] + M[2] * c[i][1] + M[4], M[1] * c[i][0] + M[3] * c[i][1] + M[5] };
      b.tex(P, Weapon.ATLAS, 255, 255, 255, 255, M);
      List<Weapon.ChainSpec> specs = w.chains; Chain.State[] st = new Chain.State[specs.size()];
      for (int c2 = 0; c2 < st.length; c2++) st[c2] = new Chain.State();
      for (int f = 0; f < 100; f++) for (int c2 = 0; c2 < st.length; c2++) { Weapon.ChainSpec sp = specs.get(c2); double sw = f < 80 ? Math.sin(f / 90.0 * 1.6 * 2.4) * 0.25 * mpx : 0;
        Chain.step(st[c2], ox + sp.dx * mpx + sw, sp.top ? oy + 4 * k : oy + hh - 4 * k, 0, sp.top ? -1 : 1, mpx, sp.len, 1.0 / 60, sp.mass, sp.pitch); Chain.splay(st[c2], sp.fan * mpx); }
      for (int c2 = 0; c2 < st.length; c2++) { Weapon.ChainSpec sp = specs.get(c2); Chain.linkSub = specs.get(c2).sub; Chain.linkLenK = specs.get(c2).lenK; Chain.paint(b, st[c2], mpx, sp.ballR, 255, 255, 255, 255, Weapon.get(sp.ballItem), sp.ballK, Weapon.get(sp.linkItem)); }
    }
    SoftRaster sr = new SoftRaster(400 * nW + 20, 760); sr.clear(150, 200, 235); sr.view((400 * nW + 20) / 2.0, 380, 1); sr.draw(b, null);
    javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok"); } }
