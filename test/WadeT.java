import cp.*; import cp.app.*; import cp.draw.*; import cp.port.*; import cp.yard.*; import com.badlogic.gdx.Input; import java.awt.Graphics2D; import java.util.*;
/** WadeT port [outPng]: walk from land into the sea on every layer: how deep does he get, and does the shore ease in (no step over 12 px of ground)? */
public class WadeT {
  public static void main(String[] a) throws Exception { PortScreen.FAR_CACHE = false;
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen(); ps.open(a[0]); Island isl = ps.isl;
    int shores = 0, deepest = 0; double maxDepth = 0, maxStep = 0; int wadeLayers = 0; String shot = null; double sx = 0; int sz = -1;
    for (int z = 0; z < isl.L; z++) { if (z == isl.hz) continue; int n = 0; double md = 0;
      for (double x = ps.minX() + 50; x < ps.maxX() - 300; x += 40) {
        if (isl.walk(x, z) < 5 || isl.walk(x + 40, z) >= 5) continue;                       // a land-to-sea edge looking right
        ps.capZ = z; ps.capX = x; ps.capH = isl.walk(x, z); ps.zCool = 9;
        for (int i = 0; i < 600; i++) ps.step(1 / 60.0, k -> k == Input.Keys.D);
        double d = -ps.capH; if (d > 0) { n++; md = Math.max(md, d); if (sz < 0 && d > 8) { sz = z; sx = ps.capX; } } maxDepth = Math.max(maxDepth, d); }
      for (double x = 0; x + 8 < isl.layer(z).length * PortGen.STEP; x += 8) { double s = Math.abs(isl.walk(x + 8, z) - isl.walk(x, z)); if (isl.walk(x, z) > -Island.KNEE - 1 && isl.walk(x, z) < 6) maxStep = Math.max(maxStep, s / 8); }
      if (n > 0) { wadeLayers++; } shores += n; }
    System.out.printf("%s: shores %d, layers with wading %d, deepest %.1f (knee %.0f), steepest beach slope %.2f%n", a[0], shores, wadeLayers, maxDepth, Island.KNEE, maxStep);
    if (a.length > 1 && sz >= 0) { ps.capZ = sz; ps.capX = sx; ps.capH = isl.walk(sx, sz); ps.camX = sx - 640; ps.dtOverride = 0.0; ps.step(0.01, k -> false);
      Ui ui = new Ui(); ps.frame(ui, 0, 0, false, false, -1, k -> false); SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235);
      SceneView sv = ps.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.back, null); sr.draw(sv.waterBack, null); sr.draw(sv.waterFront, null); sr.view(640, 360, 1); sr.draw(ui.rects, null);
      javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[1])); System.out.println("shot z" + sz + " x" + (int) sx + " h " + ps.capH); }
  }
}
