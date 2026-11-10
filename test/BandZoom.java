import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** a ship at high zoom: BandZoom out.png zoom camX camY */
public class BandZoom {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    double z = Double.parseDouble(a[1]), cx = Double.parseDouble(a[2]), cy = Double.parseDouble(a[3]);
    World.reset(); World S = World.S; Design d = Design.from(r.get("ships").get(0).get("design")); Body b = Body.make(d, 0); b.x = 0; b.y = Data.SEA - 60; S.bodies.add(b); S.player = b;
    SceneView sv = new SceneView(); sv.update(S, 0.016, cx, cy, 1280 / z, 720 / z, z);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); sr.view(cx, cy, z);
    for (SceneView.ShipDraw sd : sv.ships) { sr.draw(sd.v.stat, sd.v.model); sr.draw(sd.v.dyn, null); }
    sr.save(a[0]);
  }
}
