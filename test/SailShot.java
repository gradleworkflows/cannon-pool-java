import java.awt.image.BufferedImage; import javax.imageio.ImageIO; import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** a pirate that means to board comes in under a friendly flag with his guns silent, and shows his colours when the hooks fly or he is hit. SailShot */
public class SailShot {
  static int fails = 0; static void ck(String w, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + w); if (!ok) fails++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static Battle bt; static InputState in = new InputState();
  static void run(int n) { for (int i = 0; i < n; i++) bt.frame(1 / 60.0, in); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); Crew.GOD = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); run(30);
    World S = World.S; Body p = S.player; S.wind.speed = 0.8; S.wind.dir = 1;
    for (int f = 0; f < 120; f++) run(1);
    String[] names = { "off_noon", "on_noon", "on_eve", "on_dawn" }; boolean[] on = { false, true, true, true }; double[] hours = { 12, 12, 18.2, 6.8 };
    for (int k = 0; k < 4; k++) { SailLight.ON = on[k]; bt.scene.sky = true; bt.scene.hour = hours[k]; SailLight.setSun(hours[k]); for (int f = 0; f < 3; f++) run(1);
      double zz = 1.15; bt.cam.cx = p.x; bt.cam.cy = p.y - 60; bt.cam.z = zz; bt.scene.update(S, 0, bt.cam.cx, bt.cam.cy, 1280 / zz, 720 / zz, zz);
      SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
      for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
      sr.draw(sv.top, null); sr.draw(sv.waterFront, null); ImageIO.write(sr.image(), "png", new java.io.File("/tmp/fl/sail_" + names[k] + ".png")); }
    System.out.println("done"); System.exit(0);
  }
}
