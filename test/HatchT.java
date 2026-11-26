import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** HatchT : a sailor walked down (and up) the first stair that reaches the weather deck: how deep below the deck line he is, and whether he is drawn */
public class HatchT {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(3); Roster R = new Roster(); Roster.R = R;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    for (int h = 0; h < r.get("ships").size; h++) {
      JsonValue sa = r.get("ships").get(h); Design d = withBeds(sa.get("design")); if (h != 0) continue;
      Body p0 = Body.make(d, 0); Squad q0 = Squad.of(d, p0, 0, 5, R.aboard()); double xm = (d.decks.get(0).x0 + d.decks.get(0).x1) / 2, yt = q0.topY(xm); Design.Stair ns = new Design.Stair(); ns.x0 = xm - 60; ns.x1 = xm + 20; ns.y0 = yt + 120; ns.y1 = yt; d.stairs.add(ns);
      JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int k = 0; k < inv.length; k++) inv[k] = iv.get(k).asInt();
      Game.initDuel(d, inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500); World S = World.S; Body p = S.player; Squad q = Squad.of(d, p, 0, 5, R.aboard()); p.squad = q; Crew c = q.crew.get(0); c.mode = Crew.M_STAND; c.onTop = false; c.sailor.xp = 0;
      Design.Stair best = null; for (Design.Stair st : d.stairs) if (Math.min(st.y0, st.y1) <= q.topY((st.x0 + st.x1) / 2) + 8) { best = st; break; }
      if (best == null) { System.out.println("hull " + h + ": no stair reaches the weather deck"); continue; }
      System.out.println("hull " + h + " stair (" + (int) best.x0 + "," + (int) best.y0 + ")-(" + (int) best.x1 + "," + (int) best.y1 + ") top y=" + (int) q.topY(best.x1));
      int popped = 0; boolean last = false;
      for (int i = 0; i <= 20; i++) { double u = i / 20.0; c.x = best.x0 + (best.x1 - best.x0) * u; c.y = best.y0 + (best.y1 - best.y0) * u; c.onTop = c.y <= q.topY(c.x) + 6;
        double hd = c.hatchDepth(); boolean vis = c.visible(); if (i > 0 && vis != last) popped++; last = vis;
        System.out.println(String.format("  u=%.2f y=%4.0f depth=%5.1f visible=%b", u, c.y, hd, vis)); }
      System.out.println("  visibility changes along the stair: " + popped); break;
    }
  }
}
