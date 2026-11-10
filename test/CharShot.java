import cp.*; import cp.app.*; import cp.draw.*; import java.util.*;
/** every crew character and the captain, a few baked frames each, drawn through the game's own sprite path. CharShot out.png */
public class CharShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); CrewRig.load(); List<String> ids = new ArrayList<>(); ids.add(null); ids.addAll(CaptainSprite.charIds()); System.out.println("characters " + ids);
    String[][] fr = { { "walk_03", "walk_12", "run_05", "run_14" }, { "idle_00", "guard_00", "overhead_05", "thrust_06" }, { "slash_07", "air_06", "air_18", "climb_05" } };
    Batch2 b = new Batch2(); int rows = ids.size(); double sx = 70, sy = 100;
    for (int r = 0; r < rows; r++) for (int g = 0; g < 3; g++) for (int i = 0; i < 4; i++) {
      double[] W = { 1, 0, 0, 1, 40 + (g * 4 + i) * sx, 90 + r * sy }; CrewRig.Look lk = new CrewRig.Look(); lk.alpha = 255; lk.main = null;
      boolean ok = CaptainSprite.drawFrame(b, W, lk, ids.get(r), fr[g][i]); if (!ok) System.out.println("missing " + ids.get(r) + " " + fr[g][i]);
    }
    SoftRaster sr = new SoftRaster((int) (40 + 12 * sx), (int) (30 + rows * sy)); sr.clear(150, 200, 235); sr.view((40 + 12 * sx) / 2, (30 + rows * sy) / 2, 1); sr.draw(b, null);
    javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok");
  }
}
