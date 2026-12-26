import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** RandSails outdir [count] [seed]: random free-shaped sails (own spar, own corners) furled at 0, .25, .5, .75, 1; one contact sheet per sail row */
public class RandSails {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); int cnt = a.length > 1 ? Integer.parseInt(a[1]) : 8; Random R = new Random(a.length > 2 ? Long.parseLong(a[2]) : 3); new java.io.File(a[0]).mkdirs();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Design d = Design.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json));
    Mast m = d.masts.get(2); double[] fks = { 0, 0.25, 0.5, 0.75, 1 }; double z = 0.8;
    for (int s = 0; s < cnt; s++) {
      double ang = Math.toRadians((R.nextDouble() * 2 - 1) * 55), len = 1.0 + R.nextDouble() * 0.8, cu = -0.1 + R.nextDouble() * 0.2, cw = -0.35 + R.nextDouble() * 0.2;
      double[] p0 = { cu - len / 2 * Math.cos(ang), cw - len / 2 * Math.sin(ang) * 0.6 }, p1 = { cu + len / 2 * Math.cos(ang), cw + len / 2 * Math.sin(ang) * 0.6 };
      ArrayList<double[]> pts = new ArrayList<>(); pts.add(p0); pts.add(p1); int extra = 1 + R.nextInt(3);
      for (int k = 0; k < extra; k++) { double t = R.nextDouble(), bx = p0[0] + (p1[0] - p0[0]) * t, by = p0[1] + (p1[1] - p0[1]) * t; double dd = 0.5 + R.nextDouble() * 0.9; pts.add(new double[] { bx + (R.nextDouble() - 0.5) * 0.8, by + dd * 0.8 }); }
      double cx = 0, cy = 0; for (double[] p : pts) { cx += p[0]; cy += p[1]; } final double fx = cx / pts.size(), fy = cy / pts.size();
      pts.sort((x, y) -> Double.compare(Math.atan2(x[1] - fy, x[0] - fx), Math.atan2(y[1] - fy, y[0] - fx)));
      int i0 = pts.indexOf(p0), i1 = pts.indexOf(p1); Mast.Cust cs = new Mast.Cust(); cs.v = pts.toArray(new double[0][]); cs.k = new double[cs.v.length];
      cs.sp = new ArrayList<>(); cs.sp.add(new Object[] { Integer.valueOf(i0), Integer.valueOf(i1) });
      m.cs = new Mast.Cust[] { cs };
      StringBuilder sb = new StringBuilder(); for (double[] p : cs.v) sb.append(String.format("(%.2f,%.2f)", p[0], p[1])); System.out.println("sail " + s + " ang " + (int) Math.toDegrees(ang) + " " + sb);
      for (int q = 0; q < fks.length; q++) {
        SoftRaster sr = new SoftRaster(900, 1100); sr.clear(150, 200, 235); sr.view(450, 550, 1); Batch2 b = new Batch2();
        double ox = 450 - m.x * z, oy = 1000 - m.y * z; Gfx.Tf tf = (x, y) -> new double[] { ox + x * z, oy + y * z };
        GfxMast.mast(b, m, 1, tf, 0, null, fks[q], 0, new ArrayList<>()); sr.draw(b, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(String.format("%s/s%02d_%d.png", a[0], s, q)));
      }
    }
  }
}
