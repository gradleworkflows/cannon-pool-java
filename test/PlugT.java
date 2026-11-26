import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** PlugT: holes opened under the waterline of the player's ship get sailors walking to them and plugging them by hand */
public class PlugT {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = 400;
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState(); int maxPlug = 0, f0 = 1800, n0 = 0;
    for (int f = 0; f < 5400; f++) {
      bt.frame(1.0 / 60, in); World S = World.S; Body p = S.player; if (p.squad == null) continue;
      if (f == f0) { double[] b = Raid.bounds(p); for (int i = 0; i < 4; i++) { double[] lp = new double[] { b[0] + (b[2] - b[0]) * (0.3 + 0.12 * i), b[3] - 8 }; double[] loc = p.localOf(lp[0], lp[1]); Inside.addLeak(p, lp[0], lp[1], 8); } n0 = p.leaks.size(); System.out.println("leaks opened " + n0); }
      if (f > f0) { int m = 0; for (Crew c : p.squad.crew) if (c.mode == Crew.M_PLUG) m++; maxPlug = Math.max(maxPlug, m); }
      if (f > f0 && f % 600 == 0) System.out.println("f " + f + " leaks " + p.leaks.size() + " plugging " + maxPlug + " plugged " + Crew.plugged + " water " + (int) p.water);
    }
    System.out.println(Crew.plugged > 0 ? "ok   sailors plugged " + Crew.plugged + " leaks by hand (max " + maxPlug + " at once)" : "FAIL nobody plugged a leak");
  }
}
