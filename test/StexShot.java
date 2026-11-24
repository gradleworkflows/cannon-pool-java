import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** StexShot out.png [zoom] : the decks, beams and walls of the bundled galleon drawn in the textured materials (every deck, beam and wall gets the next timber or metal) */
public class StexShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    java.util.Map<String, Object> mm = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(mm); Design d = Design.parse(Js.str(mm)); double zoom = a.length > 1 ? Double.parseDouble(a[1]) : 1.2;
    int k = 0; for (Design.Deck D : d.decks) D.w = (k++ * 5) % 28; for (Design.Beam B : d.beams) B.w = (k++ * 3) % 28; for (Design.Wall W : d.walls) W.w = (k++ * 7) % 28;
    for (Design.Stair S : d.stairs) S.w = (k++ * 9) % 28;
    Batch2 b = new Batch2(); for (Block bl : d.blocks) b.fill(bl.pts, 40, 32, 26, 255);
    GfxInside.interior(b, d.decks, d.beams, d.walls, (x, y) -> new double[] { x, y }, 255, null, null);
    GfxInside.stairs(b, d.stairs, (x, y) -> new double[] { x, y }, 255, null);
    SoftRaster sr = new SoftRaster(1000, 520); sr.clear(24, 30, 40); double cx = a.length > 2 ? Double.parseDouble(a[2]) : 100, cy = a.length > 3 ? Double.parseDouble(a[3]) : 300; sr.view(cx, cy, zoom); sr.draw(b, null);
    ImageIO.write(sr.image(), "png", new java.io.File(a[0]));
  }
}
