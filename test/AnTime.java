import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*;
/** how long the float analysis takes on each shipped design:  AnTime */
public class AnTime {
  static int fails = 0; static void ck(String w, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + w); if (!c) fails++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    for (int rep = 0; rep < 2; rep++) for (int i = 0; i < r.get("ships").size; i++) { Design d = Design.parse(r.get("ships").get(i).get("design").toJson(JsonWriter.OutputType.json));
      long t0 = System.nanoTime(); Analysis.Result res = Analysis.analyze(d, true); long t1 = System.nanoTime();
      System.out.println((rep == 0 ? "cold " : "warm ") + r.get("ships").get(i).getString("name", "ship" + i) + ": " + (t1 - t0) / 1000000 + " ms (float " + res.floatMs + ")  blocks " + d.blocks.size() + " masts " + d.masts.size() + (res.floats ? " floats" : " !floats")); }
  
    Design d = Design.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json)); final double[] last = { -1 }; final boolean[] mono = { true }; final java.util.ArrayList<String> ph = new java.util.ArrayList<>();
    Analysis.Result ok = Analysis.analyze(d, true, new Analysis.Ctl() { public boolean cancelled() { return false; } public void progress(double f, String p) { if (f < last[0]) mono[0] = false; last[0] = f; if (!ph.contains(p)) ph.add(p); } });
    ck("progress only goes forward and ends at 100% (" + ph + ")", ok != null && mono[0] && last[0] == 1);
    final int[] n = { 0 }; Analysis.Result cut = Analysis.analyze(d, true, new Analysis.Ctl() { public boolean cancelled() { return ++n[0] > 3; } public void progress(double f, String p) { } });
    ck("a cancelled test stops early and returns nothing", cut == null && n[0] < 40);
    System.out.println(fails == 0 ? "ALL OK" : "FAILED");
  }
}
