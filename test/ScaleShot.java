import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO; import cp.yard.*;
/** ScaleShot out : sailors of several heights beside the real guns, bunk beds and decks of the bundled galleon */
public class ScaleShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); CrewRig.load(); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    Design d = Design.from(r.get("ships").get(0).get("design")); double[] H = { 27, 45, 65, 90 };
    BufferedImage out = new BufferedImage(1500, 420 * 2, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = out.createGraphics();
    // a stretch of the top deck with the long gun, then the lower decks
    String[] guns = { "gun_long", "gun_carronade", "rodman" };
    for (int row = 0; row < 2; row++) {
      Batch2 b = new Batch2(); double cx = row == 0 ? -250 : -120, floorY = Double.NaN;
      for (Block bl : d.blocks) b.fill(bl.pts, 70, 52, 38, 255); for (Design.Deck dk : d.decks) b.fill(Interior.dkStrip(dk, dk.x0, dk.x1, 40), 120, 90, 60, 255);
      double fy = row == 0 ? Nav.weatherY(d, cx) : Nav.surfaceNear(d, cx, 540, 80);
      if (row == 0) { Art.Can c = Art.can("gun_long"); b.tex(new double[][] { { cx + 60, fy - 60 - c.h }, { cx + 60 + c.w, fy - 60 - c.h }, { cx + 60 + c.w, fy - 60 }, { cx + 60, fy - 60 } }, "can:gun_long", 255, 255, 255, 255, new double[] { 1, 0, 0, 1, cx + 60, fy - 60 - c.h });
        Art.Can c2 = Art.can("gun_carronade"); b.tex(new double[][] { { cx - 160, fy - c2.h }, { cx - 160 + c2.w, fy - c2.h }, { cx - 160 + c2.w, fy }, { cx - 160, fy } }, "can:gun_carronade", 255, 255, 255, 255, new double[] { 1, 0, 0, 1, cx - 160, fy - c2.h }); }
      for (int i = 0; i < H.length; i++) {
        Nav.CREW_PX = H[i]; double[] J = new double[CrewAnim.N]; CrewAnim.target(CrewAnim.A_IDLE, CrewAnim.legacy(0), null, 0, 0, 0, 1, J); CrewRig.Look lk = new CrewRig.Look(); lk.fig = 3 + i * 8;
        CrewRig.draw(b, CrewRig.T(cx + 220 + i * 90, fy), J, lk);
      }
      Nav.CREW_PX = 27;
      if (row == 1) for (int i = 0; i < 4; i++) { double s = H[i] / 27.0, bx = cx + 90 + i * 0, bw = 56 * s, bh = 60 * s; double x0 = cx - 30 + i * 0; }
      SoftRaster sr = new SoftRaster(1500, 420); sr.clear(60, 92, 120); sr.view(cx + 200, fy - 110, 1.45); sr.draw(b, null); g.drawImage(sr.image(), 0, row * 420, null);
      g.setColor(java.awt.Color.WHITE); g.drawString(row == 0 ? "top deck: carronade, long gun, sailors 27 / 45 / 65 / 90 px" : "lower deck (same scale)", 8, row * 420 + 16);
    }
    ImageIO.write(out, "png", new java.io.File(a[0]));
  }
}
