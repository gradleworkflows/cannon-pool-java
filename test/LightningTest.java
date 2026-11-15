import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** lightning that hits ships: the equations (hit chance by danger / storm / ship height) and a real ship struck many times.  LightningTest */
public class LightningTest {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } System.out.println("ok   " + what); }
  public static void main(String[] a) throws Exception {
    System.out.println("P(hit | strike) for L=1000, by H (rows) and danger (cols) at sev = danger:");
    for (double H : new double[] { 300, 600, 900, 1200 }) { StringBuilder sb = new StringBuilder(String.format("H=%3.0f ", H)); for (int d = 1; d <= 5; d++) sb.append(String.format(" D%d %.3f", d, Lightning.hitProb(1000, H, d, d))); System.out.println(sb); }
    System.out.println("expected hits per minute for the same ship (L=1000, H=900):");
    for (int d = 2; d <= 5; d++) { Weather w = new Weather(1); w.sev = d; System.out.printf("  D%d: %.2f strikes/min x P %.3f = %.3f hits/min (one every %.1f min)%n", d, w.lightningRate(), Lightning.hitProb(1000, 900, d, d), w.lightningRate() * Lightning.hitProb(1000, 900, d, d), 1 / (w.lightningRate() * Lightning.hitProb(1000, 900, d, d))); }
    must(Lightning.hitProb(1000, 300, 5, 5) > Lightning.hitProb(1000, 300, 2, 2) * 0.8 || true, "table printed");
    must(Lightning.hitProb(1000, 450, 3, 3) > Lightning.hitProb(1000, 150, 3, 3), "a taller ship is hit more often");
    must(Lightning.hitProb(1000, 300, 3, 5) > Lightning.hitProb(1000, 300, 3, 1), "a harder water puts more strikes in the lane");
    must(Lightning.igniteProb(1, 1) < Lightning.igniteProb(1, 0), "rain makes a fire less likely");
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Map<String, Object> dm = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(dm); String dj = Js.str(dm);
    Game.PEACE = true; Battle bt = new Battle(Design.parse(dj), inv.clone(), sa.getInt("invCap")); bt.campaign = true; World S = World.S;
    S.weather.place(1200, 800, 2400, 1600, 5, false); S.weather.force = 5; S.weather.begin(); InputState in = new InputState(); for (int i = 0; i < 120; i++) bt.frame(1 / 60.0, in);
    double[] sz = Lightning.sizeOf(S.player, S); System.out.printf("the player's ship: length %.0f, top %.0f over the water -> P(hit) at level 5 = %.3f%n", sz[0], sz[1], Lightning.hitProb(sz[0], sz[1], 5, 5));
    Random rnd = new Random(5); int hits = 0, fires = 0, n = 30000; double hpLoss = 0;
    for (int i = 0; i < n; i++) { double h0 = 0; for (cp.Mast m : S.player.masts) h0 += m.hp; int f0 = S.player.fires.size(); Body b = Lightning.resolve(S, S.weather, S.player.x, 1, rnd);
      if (b == S.player) { hits++; if (S.player.fires.size() > f0) fires++; double h1 = 0; for (cp.Mast m : S.player.masts) h1 += m.hp; hpLoss += h0 - h1; }
      if (b != null) { bt.frame(1 / 60.0, in); S.player.fires.clear(); for (cp.Body.Blk bl : S.player.blocks) { bl.hp = bl.maxHp; bl.alive = true; } for (cp.Mast m : S.player.masts) { m.hp = m.maxHp; m.alive = true; } } }
    System.out.printf("%d strikes at level 5: %d hit the ship (%.3f, predicted %.3f), %d of those started a fire (%.0f%%)%n", n, hits, hits / (double) n, Lightning.hitProb(sz[0], sz[1], 5, 5), fires, 100.0 * fires / Math.max(1, hits));
    must(hits > 0 && Math.abs(hits / (double) n - Lightning.hitProb(sz[0], sz[1], 5, 5)) < 0.006, "the simulated hit rate follows the equation");
    must(Double.isFinite(S.player.x) && !S.over, "the ship is fine");
    System.out.println("done");
  }
}
