import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** FurlShot out.png furl [mastIndex zoom]: all masts of /tmp/base_galleon.json drawn at that furl amount (0 set .. 1 furled) */
public class FurlShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("/tmp/base_galleon.json"))));
    JsonValue dj = r.has("design") ? r.get("design") : r.has("ships") ? r.get("ships").get(0).get("design") : r;
    Design d = Design.parse(dj.toJson(JsonWriter.OutputType.json)); double fu = Double.parseDouble(a[1]), z = a.length > 3 ? Double.parseDouble(a[3]) : 0.5;
    int only = a.length > 2 ? Integer.parseInt(a[2]) : -1; double cx = 640, cy = 400;
    if (only >= 0) { Mast m = d.masts.get(only); cx = m.x; cy = m.y - m.h / 2; }
    SoftRaster sr = new SoftRaster(1400, 800); sr.clear(150, 200, 235); sr.view(700, 400, 1); Batch2 b = new Batch2();
    final double fx = only >= 0 ? cx : 250, fy = only >= 0 ? cy : -150; final double zz = z;
    Gfx.Tf tf = (x, y) -> new double[] { 700 + (x - fx) * zz, 400 + (y - fy) * zz };
    GfxMast.SUP = GfxMast.supports(d.masts, 1); if (System.getenv("BEL") != null) { Mast m0 = d.masts.get(0); double[] t = Sails.mastTip(m0, 1); d.belays.add(new double[] { m0.x + (t[0] - m0.x) * 0.2, m0.y + (t[1] - m0.y) * 0.2 }); } GfxMast.BEL = d.belays; for (int i = 0; i < d.masts.size(); i++) { if (only >= 0 && i != only) continue; GfxMast.mast(b, d.masts.get(i), 1, tf, 1.0, null, fu, 0, new ArrayList<>()); }
    sr.draw(b, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0]));
    for (int i = 0; i < d.masts.size(); i++) { Mast m = d.masts.get(i); System.out.println(i + " x=" + m.x + " y=" + m.y + " h=" + m.h + " sails=" + (m.cs == null ? 0 : m.cs.length)); }
  }
}
