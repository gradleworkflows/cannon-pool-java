import cp.yard.*; import cp.*; import cp.app.*; import cp.draw.*; import java.nio.file.*; import java.util.*;
/** ms per battle frame (simulation only) with a yard-made ship:  BattlePerf */
public class BattlePerf {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true; String json = new String(Files.readAllBytes(Paths.get("res/ships.json")));
    Map<String, Object> root = Js.O(Js.parse(json)); Map<String, Object> d = Js.O(Js.O(Js.L(root.get("ships")).get(0)).get("design"));
    Dsg.Ship s = new Dsg.Ship(); s.name = "x"; s.design = d; s.saved = 0; Gallery.Entry e = Gallery.Entry.of(s);
    Rng.seedM32(5); Battle bt = new Battle(e.design, e.inv.clone(), e.cap, e.mirror, 1000, e.name, e.name); InputState in = new InputState();
    for (int f = 0; f < 300; f++) { in.cx = 900; in.cy = 300; bt.frame(1.0 / 60, in); }
    for (int r = 0; r < 4; r++) { long t0 = System.nanoTime(); int n = 200; for (int f = 0; f < n; f++) { in.mouse = f % 90 < 30; in.cx = 900; in.cy = 300; bt.frame(1.0 / 60, in); } System.out.printf("round %d: %.2f ms/frame%n", r, (System.nanoTime() - t0) / 1e6 / n); }
  }
}
