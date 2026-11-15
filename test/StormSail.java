import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** a ship at sea in each storm level: does it stay afloat and finite, how high do the waves throw it.  StormSail */
public class StormSail {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } System.out.println("ok   " + what); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Map<String, Object> dm = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(dm); String dj = Js.str(dm);
    for (int L = 0; L <= 5; L++) {
      Game.PEACE = true; Battle bt = new Battle(Design.parse(dj), inv.clone(), sa.getInt("invCap")); bt.campaign = true; bt.scene.sky = true; bt.scene.hour = 15; World S = World.S;
      S.weather.place(1200, 800, 2400, 1600, Math.max(1, L), false); S.weather.force = L; S.weather.begin(); InputState in = new InputState();
      double lo = 1e9, hi = -1e9, vmax = 0, alo = 1e9, ahi = -1e9; for (int i = 0; i < 60 * 30; i++) { bt.frame(1 / 60.0, in); Body p = S.player; if (i > 60 * 15) { lo = Math.min(lo, p.y); hi = Math.max(hi, p.y); alo = Math.min(alo, p.ang); ahi = Math.max(ahi, p.ang); } vmax = Math.max(vmax, Math.hypot(p.vx, p.vy)); }
      Body p = S.player; System.out.printf("level %d: waves x%.2f, ship y %.0f..%.0f (swing %.0f px), roll %.1f deg, top speed %.1f, wind %.2f%n", L, S.weather.waveK(), lo, hi, hi - lo, Math.toDegrees(ahi - alo), vmax, S.wind.speed);
      must(Double.isFinite(p.x) && Double.isFinite(p.y) && !S.over, "level " + L + ": the ship is afloat and finite");
      bt.scene.update(S, 0.016, p.x, p.y, 1280, 720, 1); must(bt.scene.weather == S.weather, "the scene reads the world's weather");
    }
    System.out.println("done");
  }
}
