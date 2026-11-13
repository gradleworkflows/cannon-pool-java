import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** sun/moon ship shadows: pictures at several hours and the cost per frame. ShadowTest outPrefix */
public class GunTilt {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 1500, "A", "B"); InputState in = new InputState();
    for (int i = 0; i < 90; i++) bt.frame(1 / 60.0, in); World S = World.S; Body p = S.player;
    for (double an : new double[] { 0, 0.25, -0.25 }) {
      p.ang = an; bt.scene.sky = true; bt.scene.hour = 12;
      bt.scene.update(S, 0, p.x, p.y, 1280 / 0.9, 720 / 0.9, 0.9);
      SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); sr.view(bt.scene.camX, bt.scene.camY, bt.scene.zoom); sr.draw(bt.scene.waterBack, null); sr.draw(bt.scene.shadow, null);
      for (SceneView.ShipDraw d : bt.scene.ships) { sr.draw(d.v.stat, d.v.model, 1, false); sr.draw(d.v.dyn, null, 1, false); } sr.draw(bt.scene.waterFront, null); sr.save(a[0] + "_ang" + (int) (an * 100) + ".png");
    }
    System.out.println("done");
  }
}
