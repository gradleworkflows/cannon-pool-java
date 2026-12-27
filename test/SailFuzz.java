import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** SailFuzz [count] [seed]: random, often nonsense, free-shaped sails on every rig; furled 0..1; reports crashes, NaN, huge shapes, and drawing errors */
public class SailFuzz {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); int cnt = a.length > 0 ? Integer.parseInt(a[0]) : 400; Random R = new Random(a.length > 1 ? Long.parseLong(a[1]) : 1);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); Design d = Design.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json));
    String[] rigs = { "lateen", "gaff", "square" }; Map<String, Integer> bad = new TreeMap<>(); int ok = 0; Mast m = d.masts.get(2);
    for (int it = 0; it < cnt; it++) {
      String rig = rigs[R.nextInt(rigs.length)]; m.rig = rig; m.tiers = 1; int nv = 3 + R.nextInt(R.nextInt(4) == 0 ? 12 : 4); Mast.Cust cs = new Mast.Cust(); cs.v = new double[nv][]; cs.k = new double[nv];
      for (int i = 0; i < nv; i++) { cs.v[i] = new double[] { (R.nextDouble() * 3 - 1.5) * (R.nextInt(8) == 0 ? 4 : 1), (R.nextDouble() * 2 - 0.5) }; cs.k[i] = R.nextInt(3) == 0 ? (R.nextDouble() - 0.5) * 2 : 0; }
      if (R.nextInt(6) == 0) cs.v[1] = cs.v[0].clone();       // two corners on top of each other
      if (R.nextInt(2) == 0) { cs.sp = new ArrayList<>(); int ns = 1 + R.nextInt(3); for (int q = 0; q < ns; q++) cs.sp.add(new Object[] { R.nextInt(3) == 0 ? (Object) new double[] { R.nextDouble() * 2 - 1, R.nextDouble() } : (Object) Integer.valueOf(R.nextInt(nv)), Integer.valueOf(R.nextInt(nv)) }); }
      m.cs = new Mast.Cust[] { cs };
      String tag = rig + (cs.sp == null ? " nospar" : " spar") + " nv" + (nv > 6 ? ">6" : "<=6");
      try { for (double fk : new double[] { 0, 0.2, 0.5, 0.8, 1 }) { Sails.Shape s = Sails.mastShape(m, 1, 0, null, fk);
          for (double[][] p : s.sails) for (double[] q : p) if (Double.isNaN(q[0]) || Double.isNaN(q[1]) || Math.abs(q[0]) > 20000 || Math.abs(q[1]) > 20000) throw new RuntimeException("bad number " + Arrays.toString(q) + " at furl " + fk);
          Batch2 b = new Batch2(); SoftRaster sr = new SoftRaster(200, 200); GfxMast.mast(b, m, 1, (x, y) -> new double[] { 100 + x * 0.1, 150 + y * 0.1 }, 0, null, fk, 0, new ArrayList<>()); }
        ok++; } catch (Throwable e) { StackTraceElement t = e.getStackTrace().length > 0 ? e.getStackTrace()[0] : null; String key = tag + ": " + e.getClass().getSimpleName() + " " + (e.getMessage() == null ? "" : e.getMessage().replaceAll("[-0-9.]+", "#")) + " @" + (t == null ? "?" : t.getFileName() + ":" + t.getLineNumber()); bad.merge(key, 1, Integer::sum); }
    }
    System.out.println("ok " + ok + " of " + cnt); for (Map.Entry<String, Integer> e : bad.entrySet()) System.out.println(e.getValue() + "x " + e.getKey());
  }
}
