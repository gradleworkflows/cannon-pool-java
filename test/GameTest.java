import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

public class GameTest {
  static int fails = 0, checks = 0; static String firstFail = null;
  static void ok(boolean c, String m) { checks++; if (!c) { fails++; if (fails < 40) System.out.println("FAIL " + m); } }
  static boolean eq(double a, double b) { return Math.abs(a - b) <= 1e-6 * Math.max(1, Math.abs(b)); }
  static boolean eqj(double a, JsonValue v) { return v == null || v.isNull() ? Double.isNaN(a) : eq(a, v.asDouble()); }
  static void body(String id, Body b, JsonValue j) {
    ok(eqj(b.x, j.get("x")) && eqj(b.y, j.get("y")) && eqj(b.ang, j.get("ang")) && eqj(b.vx, j.get("vx")) && eqj(b.vy, j.get("vy")) && eqj(b.w, j.get("w")), id + " pose x=" + b.x + "/" + j.get("x") + " y=" + b.y + "/" + j.get("y") + " ang=" + b.ang + "/" + j.get("ang") + " vx=" + b.vx + "/" + j.get("vx"));
    int alive = 0; for (Body.Blk k : b.blocks) if (k.alive) alive++;
    ok(eqj(Combat.hullFrac(b), j.get("frac")) && alive == j.getInt("alive") && b.blocks.size() == j.getInt("nb") && b.sunk == j.getBoolean("sunk") && b.debris == j.getBoolean("debris") && b.dead == j.getBoolean("dead"), id + " hull frac " + Combat.hullFrac(b) + "/" + j.get("frac") + " alive " + alive + "/" + j.getInt("alive") + " nb " + b.blocks.size() + "/" + j.getInt("nb") + " sunk " + b.sunk);
    ok(eqj(b.life, j.get("life")) && eqj(b.water, j.get("water")) && b.leaks.size() == j.getInt("leaks"), id + " life/water");
    if (b.ai != null) ok(eqj(b.ai.hold, j.get("hold")) || b.debris, id + " hold " + b.ai.hold + "/" + j.get("hold"));
    JsonValue gj = j.get("guns"); ok(gj.size == b.cannons.size(), id + " guns n"); for (int i = 0; i < Math.min(gj.size, b.cannons.size()); i++) { Body.Gun g = b.cannons.get(i); JsonValue q = gj.get(i); ok((g.alive ? 1 : 0) == q.get(0).asInt() && eqj(g.cd, q.get(1)) && eqj(g.aim, q.get(2)) && eqj(g.hp, q.get(3)), id + " gun" + i + " " + g.alive + "," + g.cd + "," + g.aim + " vs " + q); }
    JsonValue mj = j.get("masts"); for (int i = 0; i < Math.min(mj.size, b.masts.size()); i++) { Mast k = b.masts.get(i); JsonValue q = mj.get(i); ok((k.alive ? 1 : 0) == q.get(0).asInt() && eqj(k.phi, q.get(1)) && eqj(k.tear, q.get(2)), id + " mast" + i + " " + k.alive + "," + k.phi + " vs " + q); }
  }
  public static void main(String[] args) throws Exception {
    Creatures.ON = false;           // the references are the JS game: no sea creatures
    for (String file : args) {
      JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get(file))));
      String tag = r.getInt("PA") + "v" + r.getInt("PB");
      Rng.seedM32(r.getInt("SEED")); Rng.count = 0; JsonValue iv = r.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
      if (r.getBoolean("endless", false)) { Game.enemyByWave.clear(); for (JsonValue e = r.get("enemies").child; e != null; e = e.next) Game.enemyByWave.add(Design.from(e)); Game.initEndless(Design.from(r.get("mine")), inv, r.getInt("invCap")); } else Game.initDuel(Design.from(r.get("mine")), inv, r.getInt("invCap"), Design.from(r.get("enemy")), r.getDouble("DIST"));
      World S = World.S; if (!r.getBoolean("endless", false)) S.camZ = r.get("init").getDouble("camz");
      JsonValue sc = r.get("script"), sn = r.get("snaps"); int si = 0; int NF = r.getInt("frames"); final int SNAP = r.getInt("snap");
      for (int f = 0; f < NF; f++) {
        JsonValue q = sc.get(f); Game.Input in = new Game.Input(); in.dirIn = q.get(0).asDouble(); in.furlEdge = q.get(1).asInt() == 1; in.mouseDown = q.get(2).asInt() == 1; in.ammoKey = q.get(3).asInt(); in.aimX = q.get(4).asDouble(); in.aimY = q.get(5).asDouble();
        double dt = Math.min(1.0 / 60, 0.05); S.t += dt; Game.update(dt, in);
        if (f % SNAP == SNAP - 1 || f < 3) {
          JsonValue s = sn.get(si++); String id = tag + " f" + f + " ";
          ok(Rng.count == s.getLong("rng"), id + "rng " + Rng.count + " vs " + s.getLong("rng"));
          JsonValue wj = s.get("wind"); ok(eq(S.wind.dir, wj.get(0).asDouble()) && eq(S.wind.speed, wj.get(1).asDouble()) && eq(S.windT, wj.get(2).asDouble()) && eq(S.windNext, wj.get(3).asDouble()), id + "wind " + S.wind.speed + "/" + wj.get(1));
          ok(S.score == s.getInt("score") && S.over == s.getBoolean("over") && (S.result == null) == s.get("result").isNull(), id + "score/over " + S.over + " " + S.result);
          JsonValue ij = s.get("inv"); boolean invOk = true; for (int i = 0; i < ij.size; i++) if (S.inv[i] != ij.get(i).asInt()) invOk = false; ok(invOk, id + "inv");
          ok(eqj(S.charge, s.get("charge")) && S.charging == s.getBoolean("charging") && S.ammo == s.getInt("ammo") && S.furled == s.getBoolean("furled"), id + "controls charge " + S.charge + "/" + s.get("charge"));
          ok(S.bodies.size() == s.getInt("nbod") && S.balls.size() == s.getInt("nballs") && S.fxList.size() == s.getInt("nfx") && S.spl.size() == s.getInt("nspl") && S.lost.size() == s.getInt("nlost"), id + "counts bod " + S.bodies.size() + "/" + s.getInt("nbod") + " balls " + S.balls.size() + "/" + s.getInt("nballs") + " fx " + S.fxList.size() + "/" + s.getInt("nfx") + " spl " + S.spl.size() + "/" + s.getInt("nspl"));
          ok(eqj(S.underT, s.get("underT")) && S.grace == s.getBoolean("grace"), id + "grace");
          JsonValue bj = s.get("balls"); for (int i = 0; i < Math.min(bj.size, S.balls.size()); i++) { Combat.Ball b = S.balls.get(i); JsonValue z = bj.get(i); ok(eqj(b.x, z.get(0)) && eqj(b.y, z.get(1)) && eqj(b.vx, z.get(2)) && eqj(b.vy, z.get(3)) && (b.hit ? 1 : 0) == z.get(4).asInt() && eqj(b.age, z.get(5)), id + "ball" + i + " " + b.x + "," + b.y + "," + b.vx + " vs " + z); }
          double bs = 0; for (Combat.Ball b : S.balls) bs += b.x + b.y; ok(eqj(bs, s.get("ballsum")), id + "ballsum");
          body(id + "P", S.player, s.get("p")); if (S.vsEnemy != null && !s.get("e").isNull()) body(id + "E", S.vsEnemy, s.get("e"));
          JsonValue dj = s.get("deb"); int di = 0; double ds = 0; for (Body b : S.bodies) { if (b == S.player || b == S.vsEnemy) continue; ds += b.x + b.y; if (di < dj.size) { JsonValue z = dj.get(di++); ok(eqj(b.x, z.get(0)) && eqj(b.y, z.get(1)) && eqj(b.vx, z.get(2)) && eqj(b.vy, z.get(3)) && b.blocks.size() == z.get(4).asInt(), id + "deb" + (di - 1) + " " + b.x + "," + b.y + " vs " + z); } }
          ok(eqj(ds, s.get("debsum")), id + "debsum " + ds + "/" + s.get("debsum"));
          JsonValue yj = s.get("sy"); ok(eqj(S.surfaceY(S.player.x - 200), yj.get(0)) && eqj(S.surfaceY(S.player.x), yj.get(1)) && eqj(S.surfaceY(S.player.x + 600), yj.get(2)), id + "surf");
          if (fails > 0 && firstFail == null) { firstFail = id; System.out.println("first divergence at " + id); }
          if (fails > 15) break;
        }
      }
    }
    System.out.println("GameTest: " + checks + " checks, " + fails + " failed");
  }
}
