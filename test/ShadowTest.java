import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** sun/moon ship shadows: pictures at several hours and the cost per frame. ShadowTest outPrefix */
public class ShadowTest {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 1500, "A", "B"); InputState in = new InputState();
    for (int i = 0; i < 90; i++) bt.frame(1 / 60.0, in); World S = World.S; Body p = S.player;
    for (double hr : new double[] { 8, 12, 17.5, 21.5 }) {
      bt.scene.sky = true; bt.scene.hour = hr; for (int i = 0; i < 3; i++) bt.frame(1 / 60.0, in); bt.scene.hour = hr;
      long t0 = System.nanoTime(); int N = 2000; for (int i = 0; i < N; i++) { bt.scene.shadow.clear(); Shadows.ships(bt.scene.shadow, S.bodies, hr, Data.SEA, bt.scene.camX, bt.scene.viewW); } double us = (System.nanoTime() - t0) / 1e3 / N;
      t0 = System.nanoTime(); for (int i = 0; i < N; i++) { bt.scene.shade.clear(); Shadows.shade(bt.scene.shade, S.bodies, bt.scene.viewsForTest(), hr, bt.scene.camX, bt.scene.viewW); } double us2 = (System.nanoTime() - t0) / 1e3 / N;
      System.out.printf("hour %.1f: shadow verts %d, %.1f us per frame; shade verts %d, %.1f us%n", hr, bt.scene.shadow.n, us, bt.scene.shade.n, us2);
      bt.scene.update(S, 0, p.x, p.y, 1280 / 0.55, 720 / 0.55, 0.55); bt.scene.hour = hr; bt.scene.update(S, 0, p.x, p.y, 1280 / 0.55, 720 / 0.55, 0.55);
      SoftRaster sr = new SoftRaster(1280, 720); double[] sky = hr < 18 && hr > 6 ? new double[] { 150, 200, 235 } : new double[] { 20, 30, 60 }; sr.clear((int) sky[0], (int) sky[1], (int) sky[2]); sr.view(bt.scene.camX, bt.scene.camY, bt.scene.zoom); sr.draw(bt.scene.waterBack, null); sr.draw(bt.scene.shadow, null);
      for (SceneView.ShipDraw d : bt.scene.ships) { sr.draw(d.v.stat, d.v.model, 1, false); sr.draw(d.v.dyn, null, 1, false); } sr.draw(bt.scene.shade, null); if (hr > 20) { bt.scene.add.clear(); bt.scene.lights.add(900, 500, 150, 0.9, 255, 190, 90, 1); bt.scene.lights.add(1300, 470, 100, 0.5, 255, 140, 50, 1); bt.scene.lights.draw(bt.scene.add, 0.0, 1.0); sr.draw(bt.scene.add, null); } sr.draw(bt.scene.waterFront, null); sr.save(a[0] + "_h" + (int) hr + ".png");
    }
    System.out.println("done");
  }
}
