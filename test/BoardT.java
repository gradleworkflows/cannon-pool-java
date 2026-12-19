import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the captain boards the enemy ship, shoots its ropes, jumps back; a failing boarding falls back. BoardT */
public class BoardT {
  static int fails = 0; static void ck(String w, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + w); if (!ok) fails++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static Battle bt; static InputState in = new InputState();
  static void run(int n) { for (int i = 0; i < n; i++) { Body p = World.S.player; for (Body b : World.S.bodies) if (b != p && b.squad != null) { b.vx = 0; p.vx = 0; } bt.frame(1 / 60.0, in); } }
  static boolean moving(Squad ps, Crew cap) { for (Crew c : ps.crew) if (c.raid >= 1 && !c.dead()) return true; for (Crew c : ps.raiders) if (c != cap && c.raid >= 1 && !c.dead()) return true; return false; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); Crew.GOD = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 3000, "A", "B"); run(30);
    World S = World.S; Body p = S.player, e = null; for (Body b : S.bodies) if (b != p && b.squad != null) e = b; Squad ps = p.squad, es = e.squad; Crew cap = ps.captain; for (Body.Gun g : e.cannons) g.alive = false; for (Body.Gun g : p.cannons) g.alive = false;
    // lay the ships side by side
    for (int i = 0; i < 40 && Raid.gap(p, e) > 14; i++) { e.x += (e.x > p.x ? -1 : 1) * Math.max(2, Raid.gap(p, e) * 0.5); }
    run(5); ck("the ships are alongside (gap " + Raid.gap(p, e) + ")", Raid.alongside(p, e)); ck("the enemy is a boarding target", Raid.target(S, p) == e);
    // the captain walks to the rail and jumps
    int h = cap.pn >= 0 ? cap.pn : cap.here(); int ln = ps.railToward(e, h); ck("a rail on the side of the enemy", ln >= 0);
    double[] lp = ps.nav.nodes.get(ln); cap.x = lp[0]; cap.y = lp[1]; cap.pn = ln; cap.ea = cap.eb = -1; ps.helm = false; cap.helmLock = false; run(10);
    ck("at the rail", ps.captainAtRail(e)); boolean went = ps.captainRaid(e); ck("the captain leaps", went);
    run(5); ck("in the air: not on either deck", cap.raid >= 2 && cap.sq == ps && !es.guests.contains(cap));
    run(150); ck("landed on the enemy deck (raid " + cap.raid + ")", cap.sq == es && es.guests.contains(cap) && cap.raid == 0);
    ck("he is still the player's captain (mode " + cap.mode + ")", cap.mode == Crew.M_PLAYER && ps.raiders.contains(cap) && ps.captain == cap);
    ck("his foes are the enemy sailors", cap.foes() == es.defenders() || cap.foes().equals(es.defenders()));
    double x0 = cap.x; in.walkR = true; run(30); in.walkR = false; ck("he walks on the enemy deck (" + (cap.x - x0) + ")", Math.abs(cap.x - x0) > 3);
    // he shoots the enemy ropes from there, not his own
    Firearms.Gun mus = null; for (Firearms.Gun g : Firearms.all()) if (g.id.equals("long_gun_25")) mus = g;
    cap.gun = mus; Firearms.Load ball = Firearms.load("ball"); cap.fload = ball; Firearms.Shot sh = Firearms.shot(mus, ball);
    Body.RopeRt er = null; double[][] ee = null; for (Body.RopeRt q : e.ropes) if (q.alive && q.mm != null && !q.mm.isEmpty() && Rig.ropeGauge(e, q) < 99) { double[][] pe = Rig.ropeLocalPts(e, q); if (Math.abs(pe[1][1] - pe[0][1]) > 20 && Math.abs(pe[1][1] - pe[0][1]) > 0.4 * Math.abs(pe[1][0] - pe[0][0])) { er = q; ee = pe; break; } }
    ck("the enemy has a thin rope", er != null);
    if (er != null) { double mx = (ee[0][0] + ee[1][0]) / 2, my = (ee[0][1] + ee[1][1]) / 2; cap.face = 1; double[] mz = { mx - 40, my }; int mine0 = 0; for (Body.RopeRt q : p.ropes) if (q.dmg > 0 || q.snap > 0) mine0++;
      int n = 0, cut = 0, rh0 = cap.ropeHits; for (int i = 0; i < 3000; i++) { er.alive = true; er.snap = 0; er.dmg = 0; cap.fireLine(sh, mz, 0); if (er.dmg > 0) cut++; }
      int mine1 = 0; for (Body.RopeRt q : p.ropes) if (q.dmg > 0 || q.snap > 0) mine1++;
      ck("the enemy's rope is cut from the enemy deck (" + cut + " of 3000)", cut > 20); ck("his own ship's ropes are untouched", mine1 == mine0); }
    // back
    h = cap.pn >= 0 ? cap.pn : cap.here(); int ln2 = es.railToward(p, h); double[] lp2 = es.nav.nodes.get(ln2); cap.x = lp2[0]; cap.y = lp2[1]; cap.pn = ln2; cap.ea = cap.eb = -1; cap.gun = null; run(10);
    ck("jump back", ps.captainBack()); run(150);
    // the crew boards; the order to retreat brings them home
    for (Crew c : ps.crew) { if (c.mode == Crew.M_SLEEP) c.mode = Crew.M_STAND; c.hp = c.maxHp = 1e5; }
    int sent = Game.raid(); ck("boarders sent (" + sent + ")", sent >= 3);
    for (int i = 0; i < 1800 && moving(ps, cap); i++) run(1);
    int over = ps.boarders(); ck("boarders stand on the enemy deck (" + over + ")", over >= 3);
    ck("they are in the enemy's frame", ps.raiders.stream().anyMatch(c -> c.sq == es && c.raid == 0));
    int crewAboard = ps.crew.size(); int back = Game.retreat(); ck("the order to retreat sends them back (" + back + " of " + over + ")", back >= over - 1);
    for (int i = 0; i < 2400 && (ps.boarders() > 0 || moving(ps, cap)); i++) run(1); ck("the retreat is complete (" + ps.boarders() + " left)", ps.boarders() == 0);
    ck("they are in their own crew again (" + ps.crew.size() + " vs " + crewAboard + ")", ps.crew.size() >= crewAboard + over - 2 && ps.crew.stream().allMatch(c -> c.sq == ps));
    // a second wave goes over and is cut to pieces: the boarding fails and the rest fall back by themselves
    for (Crew c : ps.crew) if (c.mode == Crew.M_SLEEP) c.mode = Crew.M_STAND; ps.boardFailed = false; int s2 = Game.raid(); for (int i = 0; i < 1800 && moving(ps, cap); i++) run(1);
    int o2 = ps.boarders(); ck("a second wave stands over (" + o2 + ", sent " + s2 + ")", o2 >= 3);
    Crew.GOD = false; int killed = 0; for (Crew c : new ArrayList<>(ps.raiders)) if (c != cap && c.sq == es && c.raid == 0 && !c.dead() && killed < o2 - 1) { c.hp = 0; killed++; }
    boolean sawFailed = false, sawBack = false; for (int i = 0; i < 1800 && !sawBack; i++) { run(1); if (ps.boardFailed) sawFailed = true; for (Crew c : ps.crew) if (c.raid == 1 && c.sq == es) sawBack = true; if (ps.boarders() == 0 && i > 120) break; }
    ck("the boarding is called failed", sawFailed);
    System.out.println(fails == 0 ? "fails 0" : "fails " + fails); System.exit(fails == 0 ? 0 : 1);
  }
}
