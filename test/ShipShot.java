import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** every ship of res/ships.json, alone, with the software rasterizer:  ShipShot out_prefix [zoom] */
public class ShipShot {
  public static void main(String[] args) throws Exception {
    Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    double z = args.length > 1 ? Double.parseDouble(args[1]) : 0.8; int i = 0;
    for (JsonValue sj = r.get("ships").child; sj != null; sj = sj.next, i++) {
      for (int side = 0; side < 2; side++) {
        World.reset(); World S = World.S; Design d = Design.from(sj.get(side == 0 ? "design" : "mirror")); Body b = Body.make(d, side); b.x = 0; b.y = Data.SEA - 60; S.bodies.add(b); S.player = b;
        SceneView sv = new SceneView(); sv.update(S, 0.016, 0, 380, 1280 / z, 720 / z, z);
        SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); sr.view(0, 380, z); sr.draw(sv.waterBack, null);
        for (SceneView.ShipDraw sd : sv.ships) { sr.draw(sd.v.stat, sd.v.model); sr.draw(sd.v.dyn, null); }
        sr.draw(sv.waterFront, null); sr.save(args[0] + "_" + i + "_" + side + ".png");
      }
    }
  }
}
