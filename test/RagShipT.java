import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** RagShipT: on a real ship, a sailor hit by a ball becomes a ragdoll that falls to the deck and stays on it; a near miss knocks a sailor down and he gets up again; thirty bodies at once stay cheap */
public class RagShipT {
  static int fails = 0; static void ck(String w, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + w); if (!ok) fails++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static Battle bt; static InputState in = new InputState();
  static void run(int n) { for (int i = 0; i < n; i++) bt.frame(1 / 60.0, in); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); Crew.GOD = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 3000, "A", "B"); run(120);
    World S = World.S; Body p = S.player, e = null; for (Body b : S.bodies) if (b != p && b.squad != null) e = b; Squad es = e.squad; for (Body.Gun g : e.cannons) g.alive = false; for (Body.Gun g : p.cannons) g.alive = false;
    ArrayList<Crew> pool = new ArrayList<>(); for (Crew c : es.crew) if (!c.dead() && c.rig.init && c.mode != Crew.M_WATER && c.pm == 0) pool.add(c); System.out.println("crew on the enemy ship: " + pool.size());
    Crew k = pool.get(0); double fy = k.y; k.kickVx = 160; k.kickVy = -140; k.ballKill();
    ck("a killed sailor is a ragdoll", k.dead() && k.rd != null);
    System.out.printf("start feet y %.0f x %.0f%n", fy, k.x);
    run(240); boolean fin = k.rd == null || k.rd.ok(); ck("it stays finite", fin);
    if (k.rd != null) { ck("it came to rest (asleep " + k.rd.asleep + ", speed " + String.format("%.0f", k.rd.speed()) + ")", k.rd.asleep || k.rd.speed() < 30); ck("it lies near the deck it fell on (feet y " + String.format("%.0f", k.rd.lowest()) + " from " + String.format("%.0f", fy) + ")", Math.abs(k.rd.lowest() - fy) < 90); }
    else ck("it fell into the sea or was removed (rd null: " + k.inWater + ")", k.inWater || k.gone);
    // a knocked-down sailor stands up again
    Crew q = pool.get(1); q.knock(180, -200); ck("a near miss knocks a sailor down", q.rd != null && !q.dead()); run(60 * 6);
    ck("and he gets up (rd " + (q.rd == null) + ", dead " + q.dead() + ", water " + q.inWater + ")", q.rd == null && !q.dead() || q.inWater);
    { long t1 = System.nanoTime(); run(120); System.out.printf("baseline %.2f ms a frame%n", (System.nanoTime() - t1) / 1e6 / 120); }
    // thirty bodies at once
    int n = 0; for (Crew c : pool) { if (c.dead() || c.rd != null) continue; c.kickVx = 100; c.kickVy = -100; c.ballKill(); if (++n >= 30) break; }
    long t0 = System.nanoTime(); run(120); double ms = (System.nanoTime() - t0) / 1e6 / 120; System.out.println("bodies " + n + ", " + String.format("%.2f", ms) + " ms a frame (whole battle)");
    int bad = 0; for (Crew c : es.crew) if (c.rd != null && !c.rd.ok()) bad++; ck("no blown-up body", bad == 0);
    System.out.println("fails " + fails);
  }
}
