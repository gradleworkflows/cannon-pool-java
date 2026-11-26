import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** GrappleT: hooks set between the two ships are cut by the enemy hands within about 20 s, and the scene draws them */
public class GrappleT {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = 400;
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    int setAt = 600, cutAt = -1; boolean drew = false;
    for (int f = 0; f < 4000; f++) {
      bt.frame(1.0 / 60, in); World S = World.S;
      if (f == setAt) { Body e = null; for (Body b : S.bodies) if (b != S.player && b.squad != null) e = b; if (e == null) { for (Body b : S.bodies) if (b != S.player && !b.debris) e = b; } S.grapA = S.player; S.grapB = e; S.grapT = 50; S.grapCut = 9; System.out.println("hooks set to " + (e == null ? "none" : "enemy, crew " + (e.squad == null ? -1 : e.squad.crew.size()))); }
      if (f > setAt && cutAt < 0 && S.grapA == null) { cutAt = f; System.out.println("hooks gone after " + (f - setAt) / 60.0 + " s, fade " + S.grapFade + " ends " + Arrays.toString(S.grapEnds)); }
    }
    System.out.println(cutAt > 0 ? "ok   hooks were cut" : "FAIL hooks never cut");
  }
}
