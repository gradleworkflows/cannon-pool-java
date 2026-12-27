import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** JunkShot outdir: a junk-rigged mast set, 25%, 50%, 75% and fully folded */
public class JunkShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); new java.io.File(a[0]).mkdirs();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Design d = Design.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json));
    Mast m = d.masts.get(2); m.rig = "junk"; m.cs = null; m.sct = null; m.tiers = 1; double z = 1.3; double[] fks = { 0, 0.25, 0.5, 0.75, 1 };
    for (int q = 0; q < fks.length; q++) { SoftRaster sr = new SoftRaster(900, 1100); sr.clear(150, 200, 235); sr.view(450, 550, 1); Batch2 b = new Batch2(); double ox = 450 - m.x * z, oy = 1000 - m.y * z; Gfx.Tf tf = (x, y) -> new double[] { ox + x * z, oy + y * z };
      GfxMast.mast(b, m, 1, tf, 0, null, fks[q], 0, new ArrayList<>()); sr.draw(b, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(String.format("%s/j%d.png", a[0], q))); }
  }
}
