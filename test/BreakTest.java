import cp.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

public class BreakTest {
  static int fails = 0, checks = 0;
  static void ok(boolean c, String m) { checks++; if (!c) { fails++; if (fails < 60) System.out.println("FAIL " + m); } }
  static boolean eq(double a, double b) { return Math.abs(a - b) <= 1e-6 * Math.max(1, Math.abs(b)); }
  static boolean eqj(double a, JsonValue v) { return v == null || v.isNull() ? Double.isNaN(a) || a == Integer.MIN_VALUE : eq(a, v.asDouble()); }
  static final double[][] DIRS = { { 0.9, 0.1 }, { -0.95, -0.2 }, { 0.8, 0.5 }, { -0.7, 0.6 }, { 1, -0.3 }, { -1, 0.05 }, { 0.6, -0.7 }, { 0.97, 0.2 } };
  static final HashMap<String, Double> DENS = new HashMap<>(); static { String[] n = { "BallRound", "BallSmall", "BallHeavy", "BallChain", "BallChain4", "BallBar", "BallBarrel", "BallShell", "BallRodman", "BallJaivana", "BallMallet" }; double[] d = { 12, 12, 16, 8, 8, 10, 5, 16, 22, 20, 24 }; for (int i = 0; i < n.length; i++) DENS.put(n[i], d[i]); }
  static final HashMap<String, Double> LOOKR = new HashMap<>(); static { String[] n = { "BallRound", "BallSmall", "BallHeavy", "BallChain", "BallChain4", "BallBar", "BallBarrel", "BallShell", "BallRodman", "BallJaivana", "BallMallet" }; double[] d = { 11, 11, 15, 9, 15, 10, 17, 13, 12, 12, 12 }; for (int i = 0; i < n.length; i++) LOOKR.put(n[i], d[i]); }
  static double ar(double[][] R) { double s = 0; for (int i = 0; i < R.length; i++) { double[] p = R[i], q = R[(i + 1) % R.length]; s += p[0] * q[1] - q[0] * p[1]; } return Math.abs(s / 2); }

  static void snap(String id, Body b, JsonValue s) {
    World S = World.S; JsonValue m = s.get("main");
    ok(Rng.count == s.getLong("rng"), id + " rng " + Rng.count + " vs " + s.getLong("rng"));
    ok(S.bodies.size() == s.getInt("nbod"), id + " nbod " + S.bodies.size() + " vs " + s.getInt("nbod"));
    ok(S.spl.size() == s.getInt("spl"), id + " spl " + S.spl.size() + " vs " + s.getInt("spl"));
    ok(S.fxList.size() == s.getInt("fx"), id + " fx " + S.fxList.size() + " vs " + s.getInt("fx"));
    JsonValue sy = s.get("sy"); ok(eq(S.surfaceY(b.x - 150), sy.get(0).asDouble()) && eq(S.surfaceY(b.x), sy.get(1).asDouble()) && eq(S.surfaceY(b.x + 150), sy.get(2).asDouble()), id + " surf");
    int alive = 0; for (Body.Blk k : b.blocks) if (k.alive) alive++;
    ok(b.blocks.size() == m.getInt("nb") && alive == m.getInt("alive"), id + " blocks " + alive + "/" + b.blocks.size() + " vs " + m.getInt("alive") + "/" + m.getInt("nb"));
    ok(eqj(b.maxHp, m.get("maxHp")) && eqj(Combat.hullFrac(b), m.get("frac")), id + " hp " + b.maxHp + " vs " + m.get("maxHp"));
    ok(b.sunk == m.getBoolean("sunk") && b.linkCheck == m.getBoolean("lc"), id + " flags sunk " + b.sunk + " lc " + b.linkCheck);
    ok(b.voids.size() == m.getInt("voids"), id + " voids " + b.voids.size() + " vs " + m.getInt("voids"));
    double va = 0; for (double[][] R : b.voids) va += ar(R); ok(eq(va, m.getDouble("voidA")), id + " voidA " + va + " vs " + m.getDouble("voidA"));
    JsonValue bj = m.get("blocks");
    for (int i = 0; i < Math.min(bj.size, b.blocks.size()); i++) { Body.Blk k = b.blocks.get(i); JsonValue j = bj.get(i);
      ok((k.alive ? 1 : 0) == j.get(0).asInt() && k.pts.length == j.get(1).asInt() && eq(k.area, j.get(2).asDouble()) && eq(k.gx, j.get(3).asDouble()) && eq(k.gy, j.get(4).asDouble()) && eq(k.hp, j.get(5).asDouble()) && eq(k.maxHp, j.get(6).asDouble()), id + " blk" + i + " " + k.alive + "," + k.pts.length + "," + k.area + "," + k.hp + " vs " + j); }
    JsonValue lj = m.get("leaks"); ok(lj.size == b.leaks.size(), id + " leaks " + b.leaks.size() + " vs " + lj.size);
    for (int i = 0; i < Math.min(lj.size, b.leaks.size()); i++) ok(eq(b.leaks.get(i).x, lj.get(i).get(0).asDouble()) && eq(b.leaks.get(i).y, lj.get(i).get(1).asDouble()) && eq(b.leaks.get(i).A, lj.get(i).get(2).asDouble()), id + " leak" + i);
    ok(eqj(b.water, m.get("water")), id + " water " + b.water + " vs " + m.get("water"));
    JsonValue fj = m.get("fires"); ok(fj.size == b.fires.size(), id + " fires " + b.fires.size() + " vs " + fj.size);
    for (int i = 0; i < Math.min(fj.size, b.fires.size()); i++) ok((b.fires.get(i).kind + ":" + Math.round(b.fires.get(i).t * 100)).equals(fj.get(i).asString()), id + " fire" + i + " " + b.fires.get(i).kind + ":" + Math.round(b.fires.get(i).t * 100) + " vs " + fj.get(i).asString());
    ok(b.hang.size() == m.getInt("hang"), id + " hang " + b.hang.size() + " vs " + m.getInt("hang"));
    JsonValue mj = m.get("masts"); for (int i = 0; i < mj.size; i++) { Mast k = b.masts.get(i); JsonValue j = mj.get(i); ok((k.alive ? 1 : 0) == j.get(0).asInt() && eq(k.tear, j.get(1).asDouble()) && k.holes.size() == j.get(2).asInt() && eq(k.hp, j.get(3).asDouble()) && (k.sailGone ? 1 : 0) == j.get(4).asInt(), id + " mast" + i + " " + k.alive + "," + k.tear + "," + k.holes.size() + "," + k.hp + " vs " + j); }
    JsonValue cj = m.get("cannons"); for (int i = 0; i < cj.size; i++) { Body.Gun k = b.cannons.get(i); ok((k.alive ? 1 : 0) == cj.get(i).get(0).asInt() && eq(k.hp, cj.get(i).get(1).asDouble()), id + " gun" + i + " " + k.alive + "," + k.hp + " vs " + cj.get(i)); }
    int dr = 0; for (Body.RopeRt r : b.ropes) if (!r.alive) dr++; ok(dr == m.getInt("ropes"), id + " dead ropes " + dr + " vs " + m.getInt("ropes"));
    JsonValue iz = m.get("idz"); ok((b.idz != null) == (iz != null && !iz.isNull()), id + " idz presence");
    if (b.idz != null && iz != null && !iz.isNull()) {
      JsonValue dj = iz.get("decks"), ej = iz.get("beams"); ok(dj.size == b.idz.decks.size() && ej.size == b.idz.beams.size(), id + " idz counts " + b.idz.decks.size() + "/" + b.idz.beams.size() + " vs " + dj.size + "/" + ej.size);
      for (int i = 0; i < Math.min(dj.size, b.idz.decks.size()); i++) { Design.Deck D = b.idz.decks.get(i); ok(eq(D.x0, dj.get(i).get(0).asDouble()) && eq(D.x1, dj.get(i).get(1).asDouble()) && eq(D.wear, dj.get(i).get(2).asDouble()), id + " deck" + i); }
      for (int i = 0; i < Math.min(ej.size, b.idz.beams.size()); i++) { Design.Beam B = b.idz.beams.get(i); JsonValue q = ej.get(i); ok(eq(B.a[0], q.get(0).asDouble()) && eq(B.a[1], q.get(1).asDouble()) && eq(B.b[0], q.get(2).asDouble()) && eq(B.b[1], q.get(3).asDouble()), id + " beam" + i); }
    }
    ok(b.paint.size() == m.getInt("paint"), id + " paint " + b.paint.size() + " vs " + m.getInt("paint"));
    ok(eqj(b.vx, m.get("vx")) && eqj(b.vy, m.get("vy")) && eqj(b.w, m.get("w")) && eqj(b.x, m.get("x")) && eqj(b.y, m.get("y")) && eqj(b.ang, m.get("ang")), id + " motion vx " + b.vx + " vs " + m.get("vx") + " w " + b.w + " vs " + m.get("w"));
    JsonValue dj = s.get("deb"); int di = 0;
    for (Body o : S.bodies) { if (o == b) continue; if (di >= dj.size) break; JsonValue j = dj.get(di++);
      ok(o.blocks.size() == j.getInt("nb") && o.debris == j.getBoolean("debris") && o.team == j.getInt("team") && eqj(o.x, j.get("x")) && eqj(o.y, j.get("y")) && eqj(o.vx, j.get("vx")) && eqj(o.vy, j.get("vy")) && eqj(o.w, j.get("w")) && eqj(o.life, j.get("life")) && eqj(o.M, j.get("M")), id + " deb" + (di - 1) + " nb " + o.blocks.size() + " x " + o.x + " vs " + j); }
  }

  public static void main(String[] args) throws Exception {
    for (String file : args.length > 0 ? args : new String[] { "test/ref_break_0.json", "test/ref_break_1.json", "test/ref_break_2.json", "test/ref_break_3.json", "test/ref_break_4.json" }) {
      JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get(file))));
      for (JsonValue c = r.get("cases").child; c != null; c = c.next) {
        int di = c.getInt("di"); String id = "d" + di; World.reset(); Rng.seedM32(12345 + di); Rng.count = 0; World S = World.S;
        Design d = Design.from(c.get("sea")); Body b = Body.make(d, 0);
        double low = -1e9; for (Body.Blk bl : b.blocks) for (double[] p : bl.pts) low = Math.max(low, p[1]); b.placeBody(400, Data.SEA - 16 - low); b.player = true; S.player = b; S.bodies.add(b); S.vs = true;
        JsonValue sn = c.get("snaps"); snap(id + " init", b, sn.get(0));
        for (int k = 0; k < sn.size - 1; k++) {
          JsonValue sj = sn.get(k + 1); String ik = id + " hit" + k;
          ArrayList<Integer> alive = new ArrayList<>(); for (int i = 0; i < b.blocks.size(); i++) if (b.blocks.get(i).alive) alive.add(i); if (alive.isEmpty()) break;
          Body.Blk tb = b.blocks.get(alive.get((k * 7 + 3) % alive.size())); double gx = 0, gy = 0; for (double[] p : b.worldPts(tb)) { gx += p[0] / tb.pts.length; gy += p[1] / tb.pts.length; }
          double[] dd = DIRS[k % DIRS.length]; double dl = Math.hypot(dd[0], dd[1]), dx = dd[0] / dl, dy = dd[1] / dl; Data.Ammo am = Data.AMMO_ITEMS[k % 10]; double r0 = LOOKR.get(am.obj), mass = DENS.get(am.obj) * Math.PI * (r0 / 100) * (r0 / 100), speed = 700 + 90 * (k % 5);
          Combat.Ball ball = new Combat.Ball(); ball.vx = dx * speed; ball.vy = dy * speed; ball.mass = mass; ball.team = 1; ball.ammo = am; ball.dmul = 1.6; ball.last = speed; ball.r = r0;
          int hitAt = -1; for (int t = -500; t <= 700; t += 4) { ball.sx = gx + dx * t; ball.sy = gy + dy * t; if (Combat.ballHitsBody(ball, b)) { hitAt = t; break; } }
          JsonValue hi = sj.get("hi"); ok(hitAt == hi.getInt("hitAt") && b.blocks.indexOf(tb) == hi.getInt("tb") && ball.dead == hi.getBoolean("dead") && eqj(ball.vx, hi.get("bvx")) && eqj(ball.vy, hi.get("bvy")), ik + " hi " + hitAt + " vs " + hi.getInt("hitAt") + " ball v " + ball.vx + "," + ball.vy + " vs " + hi.get("bvx") + "," + hi.get("bvy"));
          if (b.linkCheck) { b.linkCheck = false; Break.integrity(b); }
          Break.hangStep(b, 0.5); Inside.updateInside(b, 0.5); Combat.updateFires(b, 0.5); Break.updateSplinters(0.016);
          snap(ik, b, sj);
        }
      }
    }
    System.out.println("BreakTest: " + checks + " checks, " + fails + " failed");
  }
}
