import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** RatShot out.png: the furled sails of a ship turned 28 degrees: left = hanging parts follow the ship (old), right = hanging straight down in the world */
public class RatShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Design d = Design.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json));
    Mast m = d.masts.get(a.length > 1 ? Integer.parseInt(a[1]) : 1); double z = 1.6, ang = 0, c = Math.cos(ang), s = Math.sin(ang);
    SoftRaster sr = new SoftRaster(1400, 1600); sr.clear(150, 200, 235); sr.view(700, 400, 1);
    for (int side = 0; side < 2; side++) { Batch2 b = new Batch2(); double ox = 350 + side * 640, oy = 1500;
      Gfx.Tf tf = (x, y) -> { double px = (x - m.x) * z, py = (y - m.y) * z; return new double[] { ox + c * px - s * py, oy + s * px + c * py }; };
      // ship-local down in the world is (0,1); local axes are turned by +ang, so world down in local = (s, c)
      if (side == 1) GfxMast.gravity(s, c); else GfxMast.gravity(0, 1);
      GfxMast.mast(b, m, 1, tf, 1.0, null, 1.0, 0, new ArrayList<>()); sr.draw(b, null); }
    GfxMast.gravity(0, 1); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0]));
  }
}
