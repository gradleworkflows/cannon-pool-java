import cp.*; import cp.draw.*; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
/** CraneLoad outdir [fps] : a storyboard clip of loading the Mallet's mortar with its crane and three crew (prototype, not wired into the crew AI yet):
 *  the rigger slings the shell on the deck, the winchman cranks the wheel (the fall lifts it), the rope man hauls the traverse line (the trolley runs out),
 *  the shell is lowered into the muzzle, the sling is hauled out, the trolley runs back and the hook comes down. Frames out/f0000.png ... */
public class CraneLoad {
  static final class P { CrewAnim.State st = new CrewAnim.State(); double x, face = 1, ph, clock; int fig; int act = CrewAnim.A_IDLE; String prop; double propLen; }
  static final double K = 1.9;
  static double lerp(double t, double t0, double t1, double v0, double v1) { return t <= t0 ? v0 : t >= t1 ? v1 : v0 + (v1 - v0) * (t - t0) / (t1 - t0); }
  /** crane lift variable A over the clip's time (seconds) */
  static double A(double t) {
    if (t < 4) return 0.0; if (t < 10) return lerp(t, 4, 10, 0.02, 0.25); if (t < 15) return lerp(t, 10, 15, 0.25, 0.55); if (t < 18) return lerp(t, 15, 18, 0.55, 0.75);
    if (t < 19) return lerp(t, 18, 19, 0.75, 0.8); if (t < 21) return lerp(t, 19, 21, 0.8, 0.9); return lerp(t, 21, 26, 0.9, 1.0);
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); new java.io.File(a[0]).mkdirs(); int fps = a.length > 1 ? Integer.parseInt(a[1]) : 15;
    CrewAnim.Style sty = CrewAnim.legacy(0); Data.Cannon t9 = Data.CANNONS[9];
    double L = t9.len > 0 ? 75 : 75, bx = 420, by = 300, z = 2.6; int W = 760, H = 430; double T = 27;
    P rig = new P(), win = new P(), rop = new P(); rig.fig = 1; win.fig = 3; rop.fig = 5; rig.x = bx - L * 0.93; win.x = bx - L * 1.25 - L * 0.75; rop.x = bx - L * 1.25 - L * 0.33; rig.face = -1; win.face = 1; rop.face = 1;
    double dt = 1.0 / fps; double[] tgt = new double[CrewAnim.N]; int n = 0;
    for (double t = 0; t < T; t += dt, n++) {
      double A = A(t); GfxShip.CRANE = A; Carriage.NOW = t; Batch2 b = new Batch2();
      b.fill(new double[][] { { 0, by }, { 1200, by }, { 1200, by + 40 }, { 0, by + 40 } }, 96, 70, 46, 255);
      GfxShip.cannon(b, bx, by, -48, 9, 0, (x, y) -> new double[] { x, y }, 1, 0, -1, null);
      if (A < 0.035) { double hx = bx - L * 1.03, R = 15; double[][] c1 = new double[24][], c2 = new double[24][]; for (int i = 0; i < 24; i++) { double q = i * Math.PI / 12; c1[i] = new double[] { hx + R * Math.cos(q), by - R + R * Math.sin(q) }; c2[i] = new double[] { hx - R * 0.25 + R * 0.6 * Math.cos(q), by - R * 1.25 + R * 0.6 * Math.sin(q) }; } b.fill(c1, 38, 38, 42, 255); b.fill(c2, 78, 78, 86, 255); }
      // acts of the three crew over the clip
      rig.act = t < 3.5 ? CrewAnim.A_SLING : CrewAnim.A_IDLE; if (t > 17 && t < 20) rig.act = CrewAnim.A_SLING;
      boolean lift = t >= 4 && t < 10, lower = t >= 18 && t < 26; win.act = (lift || lower) ? CrewAnim.A_CRANK : CrewAnim.A_IDLE; win.prop = "crank"; win.propLen = 0.5;
      boolean run = (t >= 10 && t < 15) || (t >= 21 && t < 26); rop.act = run ? CrewAnim.A_PULL : CrewAnim.A_IDLE;
      java.util.List<String> ids = new java.util.ArrayList<>(CaptainSprite.charIds());
      for (P p : new P[] { rig, win, rop }) {    // the painted crew characters, with the baked crane clips (tools/rig/anims/crane_v1.json)
        p.clock += dt; String nm = p.act == CrewAnim.A_SLING ? "crane_sling" : p.act == CrewAnim.A_CRANK ? "crane_crank" : p.act == CrewAnim.A_PULL ? "crane_pull" : null; double dur = p.act == CrewAnim.A_CRANK ? 1.2 : 1.8;
        String fr = nm == null ? "idle_00" : String.format("%s_%02d", nm, (int) (p.clock / dur * 16) % 16);
        double[] M = CrewRig.mul(CrewRig.T(p.x, by), CrewRig.S(p.face, 1)); CrewRig.Look lk = new CrewRig.Look(); lk.alpha = 255; lk.main = null;
        if (!CaptainSprite.drawFrame(b, M, lk, ids.get(p.fig % ids.size()), fr)) System.out.println("missing " + fr);
      }
      SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 200, 235); sr.view(bx - L * 0.55, by - 58, z); sr.draw(b, null);
      ImageIO.write(sr.image(), "png", new java.io.File(String.format("%s/f%04d.png", a[0], n)));
    }
    System.out.println("frames " + n);
  }
}
