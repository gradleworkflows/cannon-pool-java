import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO; import java.io.File; import java.util.*;
/** RagdollT: the ragdoll skeleton on a synthetic ground: bones keep their length, knees and elbows bend one way, it lands, slides, comes to rest, floats in water, piles on another body. Writes /tmp/rd/rd.png */
public class RagdollT {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  /** the ground: y = 0 flat for x < 150, then a ramp down-right, a box (wall) at x 260..300 */
  static final Ragdoll.Terrain T = new Ragdoll.Terrain() {
    public double[] push(double x, double y, double px, double py, double r) {
      double gy = x < 150 ? 0 : x > 400 ? 75 : (x - 150) * 0.3; double nx = 0, ny = -1; if (x >= 150 && x <= 400) { double l = Math.hypot(0.3, 1); nx = 0.3 / l; ny = -1 / l; }
      if (y + r > gy && py - r <= gy + 6) { double d = (y + r - gy) * -ny; return new double[] { nx * d, ny * d, nx, ny }; }
      return null; }
    public double depth(double x, double y) { return x > 420 ? y - 30 : -1; }
  };
  static double[] stand() { double[] J = new double[CrewAnim.N]; J[4] = 0.15; J[6] = 0.1; J[5] = 0.3; J[7] = 0.3; J[8] = 0.05; J[10] = -0.05; return J; }
  static double maxBoneErr(Ragdoll r, double[] len0) { double m = 0; int[][] B = { { 0, 1 }, { 1, 2 }, { 1, 3 }, { 3, 4 }, { 1, 5 }, { 5, 6 }, { 2, 7 }, { 7, 8 }, { 2, 9 }, { 9, 10 } }; for (int i = 0; i < B.length; i++) { double d = Math.hypot(r.x[B[i][0]] - r.x[B[i][1]], r.y[B[i][0]] - r.y[B[i][1]]); m = Math.max(m, Math.abs(d - len0[i]) / len0[i]); } return m; }
  static double[] lens(Ragdoll r) { int[][] B = { { 0, 1 }, { 1, 2 }, { 1, 3 }, { 3, 4 }, { 1, 5 }, { 5, 6 }, { 2, 7 }, { 7, 8 }, { 2, 9 }, { 9, 10 } }; double[] l = new double[B.length]; for (int i = 0; i < B.length; i++) l[i] = Math.hypot(r.x[B[i][0]] - r.x[B[i][1]], r.y[B[i][0]] - r.y[B[i][1]]); return l; }
  /** the knee bends back (cross product sign in the figure's own frame) */
  static double kneeBend(Ragdoll r, int a, int b, int c) { double ux = r.x[b] - r.x[a], uy = r.y[b] - r.y[a], vx = r.x[c] - r.x[b], vy = r.y[c] - r.y[b]; return (ux * vy - uy * vx) * r.face / (Math.hypot(ux, uy) * Math.hypot(vx, vy)); }
  static Ragdoll mk(int fig, int face, double[] J, double x, double y, double vx, double vy) { String id = RagSprite.id(fig, false); return new Ragdoll(fig, face, J, x, y, vx, vy, id, id == null ? null : RagSprite.dims(id)); }
  static void stick(SoftRaster sr, Batch2 b, Ragdoll r, double ox, double oy, double[] col) {
    CrewRig.Look lk = new CrewRig.Look(); lk.fig = r.fig; if (col[0] > col[2] + 40) { lk.tg = 220; lk.tb = 220; }
    double[] F = CrewRig.T(ox, oy); if (!RagSprite.draw(b, F, r, r.rig, lk)) CrewRig.draw(b, CrewRig.mul(CrewRig.T(ox + r.px(), oy + r.py()), CrewRig.S(r.face, 1)), r.pose(), lk);
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); new File("/tmp/rd").mkdirs();
    int W = 1280, H = 520; SoftRaster sr = new SoftRaster(W, H); sr.clear(160, 200, 230); sr.view(W / 2.0, H / 2.0, 1); Batch2 batch = new Batch2(); Gfx.Tf id = (x, y) -> new double[] { x, y };
    double ox = 40, oy = 300;
    Gfx.poly(batch, new double[][] { { ox - 40, oy }, { ox + 150, oy }, { ox + 400, oy + 75 }, { ox + 1200, oy + 75 }, { ox + 1200, oy + 200 }, { ox - 40, oy + 200 } }, new double[] { 110, 80, 50 }, 255, id);
    Gfx.poly(batch, new double[][] { { ox + 400, oy + 30 }, { ox + 1200, oy + 30 }, { ox + 1200, oy + 200 }, { ox + 380, oy + 200 } }, new double[] { 40, 100, 170 }, 110, id);
    System.out.println("dims " + Arrays.toString(RagSprite.dims(RagSprite.id(0, false))) + " puppet " + Arrays.toString(CrewRig.dims(0)));
    double[] J = stand(); double[] dd = RagSprite.dims(RagSprite.id(0, false)); double hpel = dd[4] + dd[5];
    // 1. dropped from 90 px high
    Ragdoll r1 = mk(0, 1, J, 40, -hpel - 90, 0, 0); double[] L1 = lens(r1); double maxErr = 0; double minKnee = 9, minElb = 9;
    for (int f = 0; f < 60 * 6; f++) { r1.step(1 / 60.0, 0, 980, T); maxErr = Math.max(maxErr, maxBoneErr(r1, L1)); if (f % 24 == 0 && f < 130) stick(sr, batch, r1, ox, oy, new double[] { 90, 30, 30 }); }
    ck("the bones keep their length through a fall (max error " + String.format("%.1f%%", 100 * maxErr) + ")", maxErr < 0.06);
    ck("it came to rest on the ground, not in it (lowest point " + String.format("%.1f", r1.lowest()) + ")", r1.lowest() < 1.5 && r1.lowest() > -3);
    ck("it went to sleep", r1.asleep); ck("it is lying down", r1.lying());
    stick(sr, batch, r1, ox, oy, new double[] { 30, 30, 30 });
    // 2. thrown to the right at 420 px/s, up 300: slides down the ramp
    Ragdoll r2 = mk(0, 1, J, 60, -hpel - 5, 420, -300); double[] L2 = lens(r2); double mE = 0; boolean nan = false;
    for (int f = 0; f < 60 * 7; f++) { r2.step(1 / 60.0, 0, 980, T); mE = Math.max(mE, maxBoneErr(r2, L2)); if (!r2.ok()) nan = true; if (f % 14 == 0 && f < 100) stick(sr, batch, r2, ox, oy, new double[] { 30, 90, 30 }); }
    ck("a thrown body stays whole (" + String.format("%.1f%%", 100 * mE) + ") and finite", mE < 0.08 && !nan);
    ck("it travelled to the right (pelvis x " + String.format("%.0f", r2.px()) + ")", r2.px() > 200);
    stick(sr, batch, r2, ox, oy, new double[] { 20, 80, 20 });
    // 3. into the water
    Ragdoll r3 = mk(0, -1, J, 470, -hpel - 60, 40, 0); for (int f = 0; f < 60 * 6; f++) r3.step(1 / 60.0, 0, 980, T);
    ck("in the water the body floats near the surface (pelvis y " + String.format("%.1f", r3.py()) + ", surface 30..75 rel. ground)", r3.inWater && r3.py() < 75 && r3.py() > 10 - 60);
    stick(sr, batch, r3, ox, oy, new double[] { 30, 30, 120 });
    // 4. two bodies, one dropped on the other
    Ragdoll b1 = mk(0, 1, J, -20, -hpel - 2, 0, 0), b2 = mk(2, 1, J, -18, -hpel - 70, 0, 0); ArrayList<Ragdoll> pile = new ArrayList<>(); pile.add(b1); pile.add(b2);
    for (int f = 0; f < 60 * 5; f++) { for (Ragdoll q : pile) q.step(1 / 60.0, 0, 980, T); Ragdoll.collide(pile); }
    double sep = Math.hypot(b1.px() - b2.px(), b1.py() - b2.py()); ck("one body lands on another and they do not coincide (pelvis distance " + String.format("%.1f", sep) + ")", sep > 5 && b1.ok() && b2.ok());
    stick(sr, batch, b1, ox, oy, new double[] { 120, 40, 40 }); stick(sr, batch, b2, ox, oy, new double[] { 40, 40, 120 });
    // 5. the figure rebuilt from the ragdoll's pose: the pose reproduces the points (no joint is lost in the conversion)
    Ragdoll q = new Ragdoll(0, 1, J, 0, -hpel, 0, 0); double[] Jq = q.pose(); double[][] P0 = CrewRig.points(J, 0), P1 = CrewRig.points(Jq, 0); double dm = 0; int wi = -1; for (int i = 0; i < P0.length; i++) { double e = Math.hypot(P0[i][0] - P1[i][0], P0[i][1] - P1[i][1]); if (e > dm) { dm = e; wi = i; } }
    for (int i = 0; i < P0.length; i++) System.out.printf("pt %d  %.2f %.2f  vs  %.2f %.2f%n", i, P0[i][0], P0[i][1], P1[i][0], P1[i][1]);
    ck("pose -> points -> pose -> points agrees (max " + String.format("%.2f", dm) + " px at " + wi + ")", dm < 0.8);
    // knees do not bend backwards after the fall: dead body, check all bones of the resting figure
    double kb = Math.min(kneeBend(r1, 2, 7, 8), kneeBend(r1, 2, 9, 10)); ck("knees of the resting body bend the right way (" + String.format("%.2f", kb) + ")", kb > -0.3);
    sr.draw(batch, null); ImageIO.write(sr.image(), "png", new File("/tmp/rd/rd.png"));
    System.out.println("fails " + fail);
  }
}
