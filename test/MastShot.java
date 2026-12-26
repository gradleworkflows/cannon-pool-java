import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** a close picture of one mast as the side view draws it: MastShot out.png [ship] [mast] [zoom] */
public class MastShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); int si = a.length > 1 ? Integer.parseInt(a[1]) : 0, mi = a.length > 2 ? Integer.parseInt(a[2]) : 0; double z = a.length > 3 ? Double.parseDouble(a[3]) : 2.2;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Design d = Design.parse(r.get("ships").get(si).get("design").toJson(JsonWriter.OutputType.json));
    Mast m = d.masts.get(mi); System.out.println("mast " + mi + " x " + m.x + " y " + m.y + " h " + m.h + " tiers " + m.tiers + " rig " + m.rig + " xt " + (m.xt == null ? 0 : m.xt.size()));
    SoftRaster sr = new SoftRaster(900, 1100); sr.clear(150, 200, 235); sr.view(450, 550, 1); Batch2 b = new Batch2();
    double ox = 450 - m.x * z, oy = 1000 - m.y * z; Gfx.Tf tf = (x, y) -> new double[] { ox + x * z, oy + y * z };
    GfxMast.mast(b, m, 1, tf, 0, null, (a.length > 4 ? Double.parseDouble(a[4]) : 1.0), 0, new ArrayList<>()); sr.draw(b, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0]));
  }
}
