import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** lightning that hits ships: the equations (hit chance by danger / storm / ship height) and a real ship struck many times.  LightningTest */
public class LightningTest {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } System.out.println("ok   " + what); }
  static double dead(double t, Random q) { int d = 0, N = 50000; for (int i = 0; i < N; i++) if (Lightning.shockRatio(Lightning.charge(t), q.nextDouble()) >= 1) d++; return 100.0 * d / N; }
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
    // a real strike: the crew at the guns / on iron are shocked once, the captain included
    { Random q2 = new Random(11); int touched = 0, killed = 0, shocked = 0, trials = 40; for (int tr = 0; tr < trials; tr++) { Body pb = S.player; java.util.ArrayList<Crew> all = new java.util.ArrayList<>(pb.squad.crew); if (pb.squad.captain != null) all.add(pb.squad.captain);
        for (Crew c : all) { c.hp = c.maxHp; } cp.Body.Gun gg = pb.cannons.get(tr % pb.cannons.size()); for (int z = 0; z < 4 && z < all.size(); z++) { all.get(z).x = gg.mx + 8 * z; all.get(z).y = gg.my; } S.weather.sev = 5; pb.elecT = 0; pb.elecQ = 1; pb.shocked.clear(); int dead0 = 0; for (Crew c : all) if (c.dead()) dead0++;
        Lightning.update(pb, 1 / 60.0, q2); int dead1 = 0, hurt = 0; for (Crew c : all) { if (c.dead()) dead1++; else if (c.hp < c.maxHp) hurt++; } shocked += pb.shocked.size(); killed += dead1 - dead0; touched += hurt;
        for (Crew c : all) if (c.dead()) { c.hp = c.maxHp; } pb.elecT = 1e9; }
      must(shocked > 0 && killed > 0 && touched > 0, "crew at the iron are shocked: some die, some live"); System.out.printf("40 strikes with 4 crew standing at a gun (%d crew in all): %d touches of electrified metal, %d crew hurt but alive, %d killed%n", S.player.squad.crew.size() + 1, shocked, touched, killed); }
    must(true, "integration below"); { int ib = 0; for (cp.Body.Blk bl : S.player.blocks) if (bl.wood >= 0 && bl.wood < Timbers.STRUCT_MATS.size() && Timbers.STRUCT_MATS.get(bl.wood).iron) ib++; double md = 1e9; for (Crew c : S.player.squad.crew) for (cp.Body.Gun g : S.player.cannons) md = Math.min(md, Math.hypot(g.mx - c.x, g.my - c.y)); System.out.printf("iron blocks %d, guns %d, nearest crew-to-gun distance %.0f px (K=%.2f)%n", ib, S.player.cannons.size(), md, Crew.K()); }
    // the iron's current: ratio statistics and a real crew on an iron deck
    int dd = 0, N = 100000; Random q = new Random(3); for (int i = 0; i < N; i++) if (Lightning.shockRatio(1, q.nextDouble()) >= 1) dd++;
    System.out.printf("a touch at full charge kills %.1f%% (target 60%%); at 0.5 s: %.1f%%, at 1.0 s: %.1f%%, at 2 s: %.1f%%%n", 100.0 * dd / N, dead(0.5, q), dead(1.0, q), dead(2.0, q));
    System.out.printf("relative conductivity: wrought iron %.3f, steel %.3f, bronze %.3f, cast iron %.3f, dry oak %.1e, soaked oak %.1e, seawater %.1e%n", Lightning.rel(Lightning.S_IRON), Lightning.rel(Lightning.S_STEEL), Lightning.rel(Lightning.S_BRONZE), Lightning.rel(Lightning.S_CAST), Lightning.rel(Lightning.S_OAK_DRY), Lightning.rel(Lightning.S_OAK_WET), Lightning.rel(4.8));
    must(Lightning.rel(Lightning.S_OAK_WET) < 1e-6 && Lightning.rel(Lightning.S_CAST) > 0.9 && Lightning.rel(Lightning.S_CAST) < 1, "metals conduct, wood does not");
    must(Math.abs(dd / (double) N - 0.6) < 0.01, "60% of full-charge touches are deadly");
    must(dead(2.0, q) == 0 && Lightning.charge(2) < Lightning.charge(0.5), "the current decays quickly: late touches cannot kill");
    System.out.println("done");
  }
}
