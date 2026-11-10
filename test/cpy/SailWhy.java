package cp.yard;
import cp.*; import cp.draw.*; import cp.app.Ui; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** SailWhy ship.json : why can this ship not set sail (the yard's own status text) */
public class SailWhy {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = a.length > 1;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get(a[0]))));
    final String starter = (r.has("design") ? r.get("design") : r).toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    YIn in = new YIn(); Yard y = new Yard(h); Ui ui = new Ui();
    long t0 = System.nanoTime(); int fr = 0; for (; fr < 6000; fr++) { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); if (fr > 5 && y.canSail) break; Thread.sleep(2); } System.out.println("frames " + fr + " secs " + (System.nanoTime() - t0) / 1e9);
    boolean[] ok = { true }; System.out.println(y.infoText(ok)); System.out.println("canSail " + y.canSail);
  }
}
