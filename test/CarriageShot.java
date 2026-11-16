import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** the ship seen from inside with the gun carriages:  CarriageShot out.png [shipIndex] [zoom] */
public class CarriageShot {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); int si = a.length > 1 ? Integer.parseInt(a[1]) : 0; double z = a.length > 2 ? Double.parseDouble(a[2]) : 1.2;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(si);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 3200, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 120; f++) bt.frame(1 / 60.0, in);
    World S = World.S; Body p = S.player; for (int f = 0; f < 5; f++) bt.frame(1 / 60.0, in); p.squad.showInside = true; if (a.length > 3) { int k = 0; for (Body.Gun g : p.cannons) g.phi = Double.parseDouble(a[3]) * (k++ % 4) / 3.0; }
    bt.cam.cx = p.x + 60; bt.cam.cy = p.y + 30; bt.cam.z = z; bt.scene.update(S, 0, bt.cam.cx, bt.cam.cy, 1280 / z, 720 / z, z);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
    for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
    sr.draw(sv.top, null); sr.draw(sv.waterFront, null); ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok");
  }
}
