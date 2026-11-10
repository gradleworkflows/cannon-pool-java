import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

public class BandsTest {
  static int fails = 0, checks = 0;
  static void ok(boolean c, String m) { checks++; if (!c) { fails++; System.out.println("FAIL " + m); } }
  static boolean eq(double a, double b) { return Math.abs(a - b) <= 1e-7 * Math.max(1, Math.abs(b)); }
  public static void main(String[] args) throws Exception {
    JsonValue root = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("test/ref_bands.json"))));
    Design fort = Design.fromFile(new String(Files.readAllBytes(Paths.get("/home/claude/cannon_pool/tools/test_fortress2.json"))));
    List<Band> synth = new ArrayList<>(); for (JsonValue c = root.get("synth").child; c != null; c = c.next) synth.add(Band.from(c));
    List<List<Band>> sets = Arrays.asList(fort.bands, synth);
    for (int s = 0; s < 2; s++) {
      JsonValue ref = root.get("out").get(s); List<Band> bands = sets.get(s);
      List<Bands.Poly> got = Bands.polys(fort.blocks, bands); JsonValue rp = ref.get("polys");
      ok(got.size() == rp.size, "set " + s + ": number of band pieces " + got.size() + " vs " + rp.size);
      for (int i = 0; i < Math.min(got.size(), rp.size); i++) {
        Bands.Poly g = got.get(i); JsonValue r = rp.get(i); String id = "set " + s + " piece " + i + ": ";
        ok(g.bi == r.getInt("bi") && g.blk == r.getInt("blk"), id + "band/block index");
        JsonValue pp = r.get("pts"); boolean e = g.pts.length == pp.size;
        if (e) for (int k = 0; k < g.pts.length; k++) e &= eq(g.pts[k][0], pp.get(k).get(0).asDouble()) && eq(g.pts[k][1], pp.get(k).get(1).asDouble());
        ok(e, id + "outline (" + g.pts.length + " vs " + pp.size + " pts)");
        JsonValue ed = r.get("edges"); boolean hasE = ed != null && !ed.isNull();
        boolean ee = (g.edges != null) == hasE;
        if (ee && hasE) { ee = g.edges.size() == ed.size; if (ee) for (int k = 0; k < g.edges.size(); k++) for (int q = 0; q < 4; q++) ee &= eq(g.edges.get(k)[q], ed.get(k).get(q).asDouble()); }
        ok(ee, id + "edges (" + (g.edges == null ? -1 : g.edges.size()) + " vs " + (hasE ? ed.size : -1) + ")");
      }
      JsonValue pr = ref.get("probes");
      for (int b = 0; b < bands.size(); b++) { double[] xs = { -250, -10, 0, 33, 180, 399 }; for (int k = 0; k < xs.length; k++) { JsonValue v = pr.get(b).get(k);
        ok(eq(Bands.tAt(bands.get(b), xs[k]), v.get(0).asDouble()) && eq(Bands.yAt(bands.get(b), xs[k]), v.get(1).asDouble()), "set " + s + " band " + b + " probe x=" + xs[k]); } }
    }
    System.out.println((fails == 0 ? "ALL PASSED" : fails + " FAILED") + " (" + checks + " checks)");
    System.exit(fails == 0 ? 0 : 1);
  }
}
