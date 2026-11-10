import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** SailRun ship.json : does the ship move under sail in a battle? */
public class SailRun {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get(a[0])))); JsonValue dj = r.has("design") ? r.get("design") : r;
    Design d = Design.parse(dj.toJson(JsonWriter.OutputType.json)); int[] inv = new int[200]; Arrays.fill(inv, 500);
    Battle bt = new Battle(d, inv, 99999, d, 1500, "A", "B"); InputState in = new InputState();
    for (int f = 0; f <= 1800; f++) { bt.frame(1 / 60.0, in); if (f % 300 == 0) { Body p = World.S.player; System.out.printf("t=%2ds x=%.0f vx=%.2f vy=%.2f ang=%.1f sunk=%b wind=%.1f masts=%d sails=%d%n", f / 60, p.x, p.vx, p.vy, Math.toDegrees(p.ang), p.sunk, World.S.wind.speed, p.masts.size(), p.masts.stream().mapToInt(m -> m.sails.size()).sum()); } }
  }
}
