import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class YardLookInt {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").child.get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    YIn in = new YIn(); Yard y = new Yard(h); Ui ui = new Ui(); for (int i = 0; i < 2; i++) { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
    // click INTERIOR in the header
    double[] pos = null; for (Ui.Text t : ui.texts) if (t.s.equals("INTERIOR")) pos = new double[] { t.x, t.y + 6 };
    in.mx = pos[0]; in.my = pos[1]; in.pressed = true; in.down = true; y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); in.pressed = false; in.down = false; in.released = true;
    for (int i = 0; i < 3; i++) { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
    pos = null; for (Ui.Text t : ui.texts) if (t.s.startsWith("Structural stress map")) pos = new double[] { t.x, t.y + 6 };
    if (pos != null) { in.mx = pos[0]; in.my = pos[1]; in.pressed = true; in.down = true; y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); in.pressed = false; in.down = false; in.released = true; for (int i = 0; i < 3; i++) { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); } }
    System.out.println("interior on: " + y.interiorIsOn());
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    javax.imageio.ImageIO.write(im, "png", new java.io.File(a[0]));
  }
}
