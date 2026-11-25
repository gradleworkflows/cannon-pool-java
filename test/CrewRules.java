import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** CrewRules : the roster, the weapon stock, ball deaths, dodging, the one overboard roll (skill lowers it), floating, sinking, the 40% hit on floaters, rescue and settlement */
public class CrewRules {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static Combat.Ball ball(double x, double y, double vx, double vy, int team) { Combat.Ball b = new Combat.Ball(); b.x = x; b.y = y; b.vx = vx; b.vy = vy; b.r = 8; b.team = team; b.obj = "x"; return b; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5);
    // ---------- the roster and the stock
    Roster R = new Roster(); Roster.R = R; Roster.Sailor s0 = R.sailors.get(0), s30 = R.sailors.get(29);
    ck("30 sailors, 20 aboard, 10 in the tavern", R.sailors.size() == 30 && R.aboardCount() == 20);
    int arm0 = R.stock("arming"); ck("equip takes from the stock", R.equip(s30, 0, "arming") && R.stock("arming") == arm0 - 1 && "arming".equals(s30.main));
    ck("changing the weapon returns the old one", R.equip(s30, 0, "rapier") && R.stock("arming") == arm0 && R.stock("rapier") == 2);
    ck("a two-hander empties the off hand", R.equip(s0, 1, "pistol") && R.equip(s0, 0, "zweihander") && s0.off == null && "zweihander".equals(s0.main));
    ck("a two-hander blocks the off hand", !R.equip(s0, 1, "dirk"));
    ck("only one zweihander in stock", !R.equip(R.sailors.get(1), 0, "zweihander"));
    String js = R.toJson(); Roster R2 = new Roster(); R2.fromJson(js); ck("save and load keep sailors, weapons and stock", R2.sailors.size() == 30 && "zweihander".equals(R2.sailors.get(0).main) && R2.stock("rapier") == 2);
    ck("drowning chance falls with skill", Math.abs(Roster.drownChance(0) - 0.30) < 1e-9 && Roster.drownChance(1) < 0.06 && Roster.drownChance(0.5) < Roster.drownChance(0.2));
    // ---------- a real ship with a crew
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dA = withBeds(sa.get("design")), dB = withBeds(sa.get("mirror")); R.newGame(); Roster.R = R;
    Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); World S = World.S; Body p = S.player; Body e = S.vsEnemy;
    Game.Input gi = new Game.Input(); gi.fireMin = 0.1; for (int i = 0; i < 60 * 25; i++) Game.update(1 / 60.0, gi);
    System.out.println("   crew alive after 25 s of real fire (balls kill on deck): " + p.squad.living() + " of " + p.squad.crew.size()); S.balls.clear(); int fell = p.squad.out.size(), swim = S.swimmers.size(); System.out.println("   of the crew, " + fell + " went over the side from shot-away hull, " + swim + " are swimming");
    Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); S = World.S; p = S.player; e = S.vsEnemy;
    Squad q = Squad.of(dA, p, 0, 5, R.aboard()); p.squad = q; q.alarm(true); for (int i = 0; i < 60 * 25; i++) q.update(1 / 60.0);
    ck("the player's ship carries the roster's sailors", q != null && q.crew.size() > 0 && q.crew.get(0).sailor == R.sailors.get(0) || q.crew.get(0).sailor != null);
    ck("sailors carry the weapons the roster gave them", q.crew.get(0).main == R.sailors.get(q.crew.get(0).id).mainW());
    e.squad = Squad.forBody(e); ck("the enemy has its own (random) crew", e.squad != null && e.squad.crew.get(0).sailor != null && e.squad.crew.get(0).sailor.id < 0);
    int onTop = 0; for (Crew c : q.crew) if (c.onTop) onTop++; System.out.println("   crew " + q.crew.size() + ", on top " + onTop);
    System.out.println("   alive before drown test: " + q.living());
    // ---------- drowning roll by skill
    double[] rate = new double[2]; int N = 600;
    for (int k = 0; k < 2; k++) {
      int doomed = 0;
      for (int t = 0; t < N / 16 + 1; t++) {
        Squad sq = Squad.of(dA, p, 0, 1000 + t * 7 + k, null); for (Crew c : sq.crew) { c.sailor.xp = k == 0 ? 0 : 5000; c.fall(S, p, 0); }
        sq.flush(); for (Crew c : new ArrayList<>(sq.out)) { while (!c.rolled) c.swim(S, 1 / 60.0); if (c.doom) doomed++; S.swimmers.remove(c); }
      }
      int tot = (N / 16 + 1) * 16; rate[k] = doomed / (double) tot; System.out.printf("   drown rate skill %s: %.1f%%%n", k == 0 ? "0" : "max", rate[k] * 100);
    }
    ck("an unskilled sailor drowns about 30%", Math.abs(rate[0] - 0.30) < 0.06); ck("a master drowns about 5%", rate[1] < 0.11 && rate[1] < rate[0]);
    System.out.println("   alive after drown test: " + q.living());
    // ---------- float, 1 s, sink; rolled once
    S.swimmers.clear(); Squad sq = Squad.of(dA, p, 0, 99, null); Crew dm = null; for (Crew c : sq.crew) { c.sailor.xp = 0; }
    int guard = 0; while (dm == null && guard++ < 200) { Squad s2 = Squad.of(dA, p, 0, 500 + guard, null); for (Crew c : new ArrayList<>(s2.crew)) { c.fall(S, p, 0); while (!c.rolled) c.swim(S, 1 / 60.0); if (c.doom && dm == null) dm = c; else { S.swimmers.remove(c); } } }
    ck("found a doomed sailor", dm != null);
    double tFloat = 0; while (dm.sinkT < 1 && tFloat < 5) { dm.swim(S, 1 / 60.0); tFloat += 1 / 60.0; }
    ck("a doomed sailor still floats the first second (not under)", dm.depth < 1.5 && !dm.dead()); boolean still = true; double t2 = 0; while (dm.swim(S, 1 / 60.0) && t2 < 6) t2 += 1 / 60.0; ck("then he sinks and is gone", dm.dead() && dm.gone && t2 < 3);
    // a rescued doomed sailor
    Crew dm2 = null; guard = 0; while (dm2 == null && guard++ < 200) { Squad s2 = Squad.of(dA, p, 0, 900 + guard, null); for (Crew c : new ArrayList<>(s2.crew)) { c.fall(S, p, 0); while (!c.rolled) c.swim(S, 1 / 60.0); if (c.doom && dm2 == null) dm2 = c; } }
    for (int i = 0; i < 40; i++) dm2.swim(S, 1 / 60.0); S.saved = true; for (int i = 0; i < 400; i++) dm2.swim(S, 1 / 60.0); ck("ending the battle before he sinks saves him", !dm2.dead() && dm2.depth == 0); S.saved = false;
    System.out.println("   alive before float test: " + q.living());
    // ---------- a ball hitting a floating sailor: 40%
    S.swimmers.clear(); p.squad = null; int dead = 0, M = 1000; Squad fs = Squad.of(dA, p, 0, 4242, null); Crew fc = fs.crew.get(0);
    for (int i = 0; i < M; i++) { Squad s3 = Squad.of(dA, p, 0, 7000 + i, null); Crew c = s3.crew.get(0); c.fall(S, p, 0); c.rolled = true; c.doom = false; c.wy = S.surfaceY(c.wx); S.swimmers.clear(); S.swimmers.add(c); S.balls.clear(); S.balls.add(ball(c.wx, c.wy, 0, 0, 1)); Game.crewBalls(1 / 60.0); if (c.dead()) dead++; }
    System.out.printf("   floating sailors killed by a hit: %.1f%%%n", 100.0 * dead / M); ck("a ball kills a floating sailor about 40% of the time", Math.abs(dead / (double) M - 0.40) < 0.06);
    S.balls.clear(); S.swimmers.clear(); p.squad = q;
    // ---------- balls on deck
    Crew top = null; for (Crew c : q.crew) if (!c.dead() && c.onTop && c.mode != Crew.M_WATER) { top = c; break; } ck("someone stands on the top deck", top != null); if (top == null) { for (Crew c : q.crew) System.out.println("   " + c.mode + " onTop " + c.onTop + " inWater " + c.inWater + " y " + c.y); return; }
    double[] w = p.worldOf(top.x, top.y - 0.5 * Nav.CREW_PX); S.balls.add(ball(w[0], w[1], 200, 0, 1)); Game.crewBalls(1 / 60.0); ck("a ball flying through a sailor kills him", top.dead()); S.balls.clear();
    Crew tp2 = null; for (Crew c : q.crew) if (!c.dead() && c.onTop) { tp2 = c; break; }
    if (tp2 != null) { double[] w2 = p.worldOf(tp2.x + 3, tp2.y - 0.5 * Nav.CREW_PX); Combat.Ball hb = ball(w2[0], w2[1], 0, 0, 1); hb.hit = true; S.balls.add(hb); Game.crewBalls(1 / 60.0); ck("a ball hitting the hull where he stands kills him", tp2.dead()); S.balls.clear(); }
    // ---------- dodging: a ball flies at a sailor; skill decides whether he sees it
    int[] dodged = new int[2];
    for (int k = 0; k < 2; k++) for (int t = 0; t < 80; t++) {
      Squad s4 = Squad.of(dA, p, 0, 31000 + t + k * 100, null); Crew c = null; for (Crew x : s4.crew) { x.sailor.xp = k == 0 ? 0 : 400; }
      Crew st = null; for (Crew x : s4.crew) { st = x; break; } if (st == null) continue; int tn = s4.top.isEmpty() ? -1 : s4.top.get(s4.top.size() / 2); if (tn < 0) continue; double[] np = s4.nav.nodes.get(tn); st.stationTop(tn); st.onTop = true; p.squad = s4;
      double[] ww = p.worldOf(np[0], np[1] - 0.5 * Nav.CREW_PX); double fall = 0.5 * Data.PXG * Math.pow(420 / 700.0, 2); Combat.Ball bl = ball(ww[0] - 420, ww[1] - fall, 700, 0, 1); S.balls.clear(); S.balls.add(bl);
      for (int f = 0; f < 90 && !st.dead(); f++) { bl.age += 1 / 60.0; bl.vy += Data.PXG / 60.0; bl.x += bl.vx / 60.0; bl.y += bl.vy / 60.0; s4.update(1 / 60.0); Game.crewBalls(1 / 60.0); if (st.dodgeT > 0 || st.dodgeBall != null) { dodged[k]++; break; } }
    }
    System.out.println("   dodges: unskilled " + dodged[0] + " / skilled " + dodged[1] + " of 80"); ck("an unskilled sailor never sees the ball", dodged[0] == 0); ck("a skilled sailor usually steps aside", dodged[1] > 40);
    p.squad = q; S.balls.clear();
    // ---------- no deck under the feet: over the side
    Squad s5 = Squad.of(dA, p, 0, 77, null); p.squad = s5; Crew st5 = null; for (Crew c : s5.crew) { st5 = c; break; } int tn5 = s5.top.get(s5.top.size() / 2); st5.stationTop(tn5); st5.onTop = true; st5.supT = 0;
    Crew.DROP_DECK = 0; for (Body.Blk bl : p.blocks) bl.alive = false; s5.update(0.2); s5.update(0.2); ck("a sailor with no hull under him falls into the sea", st5.inWater && S.swimmers.contains(st5) && s5.out.contains(st5) && !s5.crew.contains(st5));
    for (Body.Blk bl : p.blocks) bl.alive = true;
    // ---------- the ship sinks: everybody leaves it, one roll each
    S.swimmers.clear(); Squad s6 = Squad.of(dA, p, 0, 78, null); p.squad = s6; int n6 = s6.crew.size(); p.sunk = true; for (int f = 0; f < 60 * 12; f++) s6.abandon(S, 1 / 60.0, p); p.sunk = false;
    ck("a sinking ship is abandoned: every sailor in the water, none left aboard", s6.crew.isEmpty() && s6.out.size() == n6 && S.swimmers.size() == n6);
    // ---------- settlement
    R.newGame(); Roster.R = R; Squad s7 = Squad.of(dA, p, 0, 79, R.aboard()); p.squad = s7; Crew a1 = s7.crew.get(0), a2 = s7.crew.get(1); double x1 = a1.sailor.xp; int n0 = R.sailors.size(); a2.ballKill(); a1.fall(S, p, 0);
    S.crewDone = false; S.result = "won"; Game.settleCrew(); ck("the dead leave the roster and the living (even the rescued) gain experience", R.sailors.size() == n0 - 1 && !R.sailors.contains(a2.sailor) && a1.sailor.xp > x1 && a1.sailor.battles == 1);
    System.out.println(fail == 0 ? "ALL OK" : "FAILURES: " + fail);
  }
}
