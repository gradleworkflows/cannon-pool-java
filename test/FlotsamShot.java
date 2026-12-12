import cp.*; import cp.draw.*; import cp.app.Ui; import java.util.*;
/** FlotsamShot out.png: a barrel and a crate afloat, at rest and bobbing */
public class FlotsamShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Ui ui = new Ui(); ui.clear(); List<Flotsam> l = new ArrayList<>();
    for (int i = 0; i < 4; i++) { Flotsam f = new Flotsam(); f.crate = i % 2 == 1; f.x = 30 + i * 30; f.y = 40; f.ang = i < 2 ? 0 : 0.3; l.add(f); }
    ui.rects.fill(new double[][] { { 0, 0 }, { 200, 0 }, { 200, 60 }, { 0, 60 } }, 60, 110, 150, 255); FlotsamDraw.draw(ui.rects, l);
    SoftRaster sr = new SoftRaster(200, 60); sr.clear(30, 30, 40); sr.view(100, 30, 1); sr.draw(ui.rects, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0]));
  }
}
