import cp.*; import cp.draw.*; import java.util.*; import javax.imageio.ImageIO;
/** StairShot out.png [zoom] [wood] : the seven stair styles side by side */
public class StairShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); double zoom = a.length > 1 ? Double.parseDouble(a[1]) : 2.2; int wd = a.length > 2 ? Integer.parseInt(a[2]) : 0;
    List<Design.Stair> L = new ArrayList<>(); for (int k = 0; k < 7; k++) { Design.Stair s = new Design.Stair(); s.x0 = k * 110; s.y0 = 0; s.x1 = k * 110 + 90; s.y1 = -54; s.w = wd; s.kind = k; L.add(s); }
    Batch2 b = new Batch2(); b.fill(new double[][] { { -20, 6 }, { 780, 6 }, { 780, 60 }, { -20, 60 } }, 30, 24, 20, 255);
    GfxInside.stairs(b, L, (x, y) -> new double[] { x, y }, 255, null);
    SoftRaster sr = new SoftRaster(1000, 330); sr.clear(70, 80, 96); sr.view(a.length > 3 ? Double.parseDouble(a[3]) : 190, -10, zoom); sr.draw(b, null);
    ImageIO.write(sr.image(), "png", new java.io.File(a[0]));
  }
}
