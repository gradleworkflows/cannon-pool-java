import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** GrappleT [ship]: the enemy 40 m away, RAID: hooks haul the ships together and the boarders cross */
public class GrappleT {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] args) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(r.get("ships").get(0).get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    World S = World.S; Body p = S.player, e = S.vsEnemy; for (Body.Gun gq : e.cannons) gq.alive = false; for (int f = 0; f < 5; f++) bt.frame(1.0 / 60, in);
    double dir = e.x > p.x ? 1 : -1; for (int k = 0; k < 6; k++) e.x += dir * (Raid.gap(p, e) - 1200); bt.frame(1.0 / 60, in);
    System.out.println("gap " + (int) Raid.gap(p, e) + " can " + Raid.can(p, e) + " alongside " + Raid.alongside(p, e));
    int n = Game.raid(); System.out.println("sent " + n + " hooks " + (S.grapA != null));
    for (int f = 0; f < 40 * 60; f++) { bt.frame(1.0 / 60, in); if (f % 300 == 0) System.out.println("t=" + f / 60 + " gap " + (int) Raid.gap(p, e)); }
    int over = 0; for (Crew c : p.squad.crew) if (c.mode == Crew.M_RAID || c.raid > 0) over++; System.out.println("final gap " + (int) Raid.gap(p, e) + " raiders " + over + " captured " + e.captured + " foe crew " + e.squad.living());
  }
}
