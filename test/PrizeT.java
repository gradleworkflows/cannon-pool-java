import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** GrappleT [ship]: the enemy 40 m away, RAID: hooks haul the ships together and the boarders cross */
public class PrizeT {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] args) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(r.get("ships").get(0).get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    World S = World.S; Body p = S.player, e = S.vsEnemy; for (Body.Gun gq : e.cannons) gq.alive = false; for (int f = 0; f < 5; f++) bt.frame(1.0 / 60, in);
    Roster.R = new Roster(); e.captured = true; S.result = "won"; Game.settleCrew();
    System.out.println("prizes " + Roster.R.prizes.size()); Roster.Prize z = Roster.R.prizes.get(0);
    System.out.println(z.name + " cost " + z.cost + " guns " + z.gunTypes.length + " gunValue " + z.gunValue() + " hullValue " + z.hullValue() + " json " + z.json.length());
    String js = Roster.R.toJson(); Roster back = new Roster(); back.fromJson(js); System.out.println("round trip " + back.prizes.size() + " " + back.prizes.get(0).name + " guns " + back.prizes.get(0).gunTypes.length + " cost " + back.prizes.get(0).cost + " design parses " + (Design.parse(back.prizes.get(0).json).mounts.size()));
  }
}
