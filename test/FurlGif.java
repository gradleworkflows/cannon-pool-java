import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** frames of one mast furling: FurlGif outdir [ship] [mast] [zoom] [frames] */
public class FurlGif {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); int si = a.length > 1 ? Integer.parseInt(a[1]) : 0, mi = a.length > 2 ? Integer.parseInt(a[2]) : 1; double z = a.length > 3 ? Double.parseDouble(a[3]) : 1.0; int n = a.length > 4 ? Integer.parseInt(a[4]) : 24;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Design d = Design.parse(r.get("ships").get(si).get("design").toJson(JsonWriter.OutputType.json));
    Mast m = d.masts.get(mi); new java.io.File(a[0]).mkdirs();
    for (int f = 0; f <= n; f++) {
      double fk = Math.round(f * 50.0 / n) / 50.0;       // the game moves the sail in the same steps
      SoftRaster sr = new SoftRaster(900, 1100); sr.clear(150, 200, 235); sr.view(450, 550, 1); Batch2 b = new Batch2();
      double ox = 450 - m.x * z, oy = 1000 - m.y * z; Gfx.Tf tf = (x, y) -> new double[] { ox + x * z, oy + y * z };
      GfxMast.mast(b, m, 1, tf, a.length > 5 ? f * 0.08 : 0, null, a.length > 5 ? 1.0 : fk, 0, new ArrayList<>()); sr.draw(b, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(String.format("%s/f%03d.png", a[0], f)));
    }
  }
}
