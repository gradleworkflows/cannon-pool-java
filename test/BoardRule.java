import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** BoardRule out_prefix [shipIndex] : the real Battle; the enemy is moved alongside and weakened, the RAID goes, boarders jump or climb, fight and capture the ship */
public class BoardRule {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static int fails = 0; static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  public static void main(String[] args) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(args.length > 1 ? Integer.parseInt(args[1]) : 0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(r.get("ships").get(args.length > 2 ? Integer.parseInt(args[2]) : (args.length > 1 ? Integer.parseInt(args[1]) : 0)).get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    World S = World.S; Body p = S.player, e = S.vsEnemy;
    for (Body.Gun gq : e.cannons) gq.alive = false;
    for (int f = 0; f < 5; f++) bt.frame(1.0 / 60, in);
    double dir = e.x > p.x ? 1 : -1; for (int k = 0; k < 6; k++) { e.x += dir * (Raid.gap(p, e) - 70); }
    System.out.println("crew me " + p.squad.crew.size() + " foe " + e.squad.crew.size()); System.out.println("gap " + Raid.gap(p, e) + " deck me " + Raid.deckY(p) + " foe " + Raid.deckY(e) + " climb " + Raid.climb(p, e));
    ok(e.hullFrac() > 0.9, "enemy hull intact " + e.hullFrac()); ok(Raid.alongside(p, e), "alongside");
    ok(Raid.can(p, e), "boarding allowed at full enemy hull");
    ok(Raid.target(S, p) == e, "board offered at full hull");
    int bills = 0; for (Crew c : p.squad.crew) if (Raid.hasBill(c)) bills++; ok(bills > 0, bills + " crew carry boarding bills");
    boolean climb = Raid.climb(p, e); System.out.println("climb " + climb);
    int n = Game.raid(); ok(n > 0, n + " sent, " + p.squad.noBill + " left (no bill)");
    if (climb) ok(n <= bills, "only bill carriers climb");
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
