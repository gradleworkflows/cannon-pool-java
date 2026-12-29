import cp.yard.*; import cp.*; import cp.app.*; import cp.draw.*; import java.nio.file.*; import java.util.*;
/** ms per battle frame (simulation only) with a yard-made ship:  BattlePerf */
public class BattleOut {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true; String json = new String(Files.readAllBytes(Paths.get("res/ships.json")));
    Map<String, Object> root = Js.O(Js.parse(json)); Map<String, Object> d = Js.O(Js.O(Js.L(root.get("ships")).get(0)).get("design"));
    Dsg.Ship s = new Dsg.Ship(); s.name = "x"; s.design = d; s.saved = 0; Gallery.Entry e = Gallery.Entry.of(s);
    Rng.seedM32(5); Battle bt = new Battle(e.design, e.inv.clone(), e.cap, e.mirror, 1000, e.name, e.name); InputState in = new InputState();
    World S0 = World.S; Body p = S0.player; Body en = S0.vsEnemy;
    for (int f = 0; f < 600; f++) { in.cx = 900; in.cy = 300; in.battleKey = f == 300; in.mouse = f > 330 && f % 90 < 30; bt.frame(1.0 / 60, in);
      if (f % 100 == 0 || f == 305 || f == 340) { double o = 0, r = 0; int n = 0; for (Body.Gun c : p.cannons) { o += c.outP; r += c.rust; n++; } double eo = 0; int en2 = 0; for (Body.Gun c : en.cannons) { eo += c.outP; en2++; } System.out.printf("f %d player out %.2f rust %.4f battle %b | enemy out %.2f fightT %.1f cd0 %.2f%n", f, o / n, r / n, p.battle, eo / en2, en.fightT, p.cannons.get(0).cd); } }
  }
}
