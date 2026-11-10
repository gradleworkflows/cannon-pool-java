import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class FracShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    int i = Integer.parseInt(a[1]); Design d = Design.from(r.get("ships").get(i).get("design")); Fracture.ON = true; Body b = Body.make(d, 0);
    Batch2 B = new Batch2(); Random rn = new Random(3);
    for (Body.Blk k : b.blocks) { double[] c = Geo.polyCentroid(k.pts); double[][] p = new double[k.pts.length][]; for (int q = 0; q < p.length; q++) p[q] = new double[] { c[0] + (k.pts[q][0] - c[0]) * 0.97, c[1] + (k.pts[q][1] - c[1]) * 0.97 }; B.fill(p, 90 + rn.nextInt(150), 90 + rn.nextInt(150), 90 + rn.nextInt(150), 255); }
    double x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9; for (Body.Blk k : b.blocks) for (double[] p : k.pts) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); y0 = Math.min(y0, p[1]); y1 = Math.max(y1, p[1]); }
    double z = Math.min(1280 / (x1 - x0 + 40), 720 / (y1 - y0 + 40)); SoftRaster sr = new SoftRaster(1280, 720); sr.clear(30, 40, 60); sr.view((x0 + x1) / 2, (y0 + y1) / 2, z); sr.draw(B, null); sr.save(a[0]);
  }
}
