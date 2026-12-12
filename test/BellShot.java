import cp.*; import cp.draw.*; import cp.app.Ui; import java.util.*;
/** BellShot out.png: the four bells drawn big, at rest and rocking */
public class BellShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Ui ui = new Ui(); ui.clear();
    for (int t = 0; t < 6; t++) for (int k = 0; k < 2; k++) { Design.Bell b = new Design.Bell(); b.type = t; b.x = 0; b.y = 0; final double ox = 100 + t * 150, oy = 120 + k * 200, s = 5; ui.rects.fill(new double[][] { { ox - 80, oy - 100 }, { ox + 80, oy - 100 }, { ox + 80, oy + 90 }, { ox - 80, oy + 90 } }, 70, 54, 36, 255); BellDraw.draw(ui.rects, (x, y) -> new double[] { ox + x * s, oy + y * s }, b, 255, k == 0 ? 0 : 0.14, 1); }
    SoftRaster sr = new SoftRaster(1000, 440); sr.clear(30, 30, 40); sr.view(500, 220, 1); sr.draw(ui.rects, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0]));
  }
}
