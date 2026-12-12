import cp.*; import cp.draw.*; import cp.app.Ui; import java.util.*;
/** SeaShot out.png: the cranes (folded and swung out) and the boats (stowed, and afloat with oars) */
public class SeaShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Ui ui = new Ui(); ui.clear(); double S = 4;
    ui.rects.fill(new double[][] { { 0, 0 }, { 900, 0 }, { 900, 330 }, { 0, 330 } }, 70, 54, 36, 255);
    for (int t = 0; t < 3; t++) for (int k = 0; k < 2; k++) { Design.Gear g = new Design.Gear(); g.type = t; final double ox = 90 + t * 250, oy = 150 + k * 0; g.x = 0; g.y = 0; final double sx = k == 0 ? 0 : 120; SeaGearDraw.crane(ui.rects, (x, y) -> new double[] { ox + sx + x * S, oy + y * S }, g, 1, k == 0 ? 0 : 1, 255, 1); }
    ui.rects.fill(new double[][] { { 0, 150 }, { 900, 150 }, { 900, 330 }, { 0, 330 } }, 50, 90, 130, 255);
    for (int t = 3; t < 6; t++) { Design.Gear g = new Design.Gear(); g.type = t; final double ox = 110 + (t - 3) * 280; g.x = 0; g.y = 0; SeaGearDraw.draw(ui.rects, (x, y) -> new double[] { ox + x * S, 150 + y * S }, g, 255, 0, 1);
      final double oy = 260; SeaGearDraw.boat(ui.rects, (x, y) -> new double[] { ox + x * S, oy + y * S }, (Double) Smiths.SEA[t][4], 255, 1, 0.7, (int) (double) (Double) Smiths.SEA[t][6]); }
    SoftRaster sr = new SoftRaster(900, 330); sr.clear(30, 30, 40); sr.view(450, 165, 1); sr.draw(ui.rects, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0]));
  }
}
