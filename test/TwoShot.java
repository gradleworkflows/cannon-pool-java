import cp.*; import cp.app.*; import cp.draw.*; import java.util.*;
/** two-handed frames with the weapon drawn: TwoShot out.png */
public class TwoShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); CrewRig.load(); String[] fr = { "t_guard_00", "t_guardO_00", "t_walk_05", "t_run_05", "t_slash_03", "t_slash_09", "t_rising_09", "t_thrust_08" }; String[] wp = { "zweihander", "longsword" };
    List<String> ids = new ArrayList<>(); ids.add(null); ids.add("ch2"); Batch2 b = new Batch2(); double sx = 90, sy = 110;
    for (int r = 0; r < 2; r++) for (int w = 0; w < 2; w++) for (int i = 0; i < fr.length; i++) {
      double[] W = { 4, 0, 0, 4, 60 + i * sx * 1.0, 110 + (r * 2 + w) * sy }; CrewRig.Look lk = new CrewRig.Look(); lk.alpha = 255; lk.main = Weapon.get(wp[w]);
      if (!CaptainSprite.drawFrame(b, W, lk, ids.get(r), fr[i])) System.out.println("missing " + fr[i]);
    }
    int WW = (int) (60 + fr.length * sx), HH = (int) (4 * sy + 40); SoftRaster sr = new SoftRaster(WW, HH); sr.clear(150, 200, 235); sr.view(WW / 2.0, HH / 2.0, 1); sr.draw(b, null);
    javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok");
  }
}
