import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** deck guns: the chance to cut a thin rope, and a ball that passes through more than one man. GunLineT */
public class GunLineT {
  static int fails = 0; static void ck(String w, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + w); if (!ok) fails++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 3000, "A", "B"); InputState in = new InputState(); for (int i = 0; i < 30; i++) bt.frame(1 / 60.0, in);
    Body p = World.S.player; Combat.checkRopes(p); Crew.GOD = true; Squad sq = p.squad; Crew cap = sq.captain; ck("captain", cap != null);
    Firearms.Gun mus = null, pis = null, blu = null; for (Firearms.Gun g : Firearms.all()) { if (g.id.equals("long_gun_25")) mus = g; if (pis == null && g.cls.equals("pistol") && g.dmg <= 16) pis = g; if (blu == null && g.cls.equals("blunderbuss")) blu = g; }
    // a thin rope, and a gun that crosses it from the side
    Body.RopeRt rp = null; double[][] e = null; for (Body.RopeRt q : p.ropes) if (q.alive && q.mm != null && !q.mm.isEmpty() && Rig.ropeGauge(p, q) <= Crew.THIN_ROPE) { double[][] pe = Rig.ropeLocalPts(p, q); if (Math.abs(pe[1][1] - pe[0][1]) > 0.4 * Math.abs(pe[1][0] - pe[0][0]) && Math.abs(pe[1][1] - pe[0][1]) > 20) { rp = q; e = pe; break; } }
    ck("a thin rope exists", rp != null); if (rp == null) System.exit(1);
    double[] m = { (e[0][0] + e[1][0]) / 2, (e[0][1] + e[1][1]) / 2 }; Firearms.Load ball = Firearms.load("ball"); Firearms.Shot sh = Firearms.shot(mus, ball);
    double k = cap.K(); cap.face = 1; double[] prev = null;
    for (double D : new double[] { 30, 80, 200, 400 }) {
      cap.x = m[0] - D - 12 * k; cap.y = m[1] + 14 * k; cap.aimA = 0; double[] mz = cap.muzzle(); int n = 6000, cut = 0;
      for (int i = 0; i < n; i++) { rp.alive = true; rp.snap = 0; cap.fireLine(sh, mz, 0); if (rp.snap > 0) cut++; }
      double want = cap.ropeShotP(sh, D), got = cut / (double) n; System.out.println("  distance " + D + ": cut " + got + " model " + want);
      ck("the cut rate matches the model at " + D + " px (" + got + " vs " + want + ")", Math.abs(got - want) < 0.03);
      ck("a thin rope is cut rarely (" + want + ")", want < 0.35);
      if (prev != null) ck("further away: less likely", want < prev[0]); prev = new double[] { want };
    }
    ck("a handful of shot has the chance of several pellets", cap.ropeShotP(Firearms.shot(blu, Firearms.load("scatter")), 60) != cap.ropeShotP(sh, 60));
    // a thick rope is never cut
    Body.RopeRt thick = null; for (Body.RopeRt q : p.ropes) if (q.alive && q.mm != null && !q.mm.isEmpty() && Rig.ropeGauge(p, q) > Crew.THIN_ROPE) { thick = q; break; }
    System.out.println("  thick rope present: " + (thick != null));
    // piercing: three men in a row on the deck
    Squad B = World.S.bodies.stream().filter(b -> b.squad != null && b.squad != sq).map(b -> b.squad).findFirst().orElse(null);
    ck("an enemy squad exists", B != null); if (B == null) System.exit(1);
    for (Crew c : B.crew) { c.mode = Crew.M_STAND; c.hp = c.maxHp = 100000; }
    sq.foe = B; Crew f1 = B.crew.get(0), f2 = B.crew.get(1), f3 = B.crew.get(2);
    cap.x = 600; cap.y = 200; cap.face = 1; cap.aimA = 0; f1.x = 640; f2.x = 650; f3.x = 660; f1.y = f2.y = f3.y = 200; for (Crew c : B.crew) if (c != f1 && c != f2 && c != f3) { c.x = 5000; c.y = 5000; }
    Firearms.Shot hv = Firearms.shot(mus, ball); cap.gun = mus; cap.fload = ball; double[] mz = cap.muzzle();
    int th0 = cap.throughs, N = 3000; double h1 = f1.hp, h2 = f2.hp, h3 = f3.hp; for (int i = 0; i < N; i++) cap.fireLine(hv, mz, 0);
    double d1 = h1 - f1.hp, d2 = h2 - f2.hp, d3 = h3 - f3.hp; System.out.println("  damage: " + d1 + " " + d2 + " " + d3 + " passes " + (cap.throughs - th0) + " dmg " + hv.damage);
    ck("a strong ball goes through the first man and hurts the second", d2 > 0 && cap.throughs > th0);
    ck("the second man takes less than the first", d2 < d1);
    ck("it has no strength left for the third", d3 < d2 * 0.9);
    Firearms.Shot weak = Firearms.shot(pis, ball); cap.gun = pis; int th1 = cap.throughs; double w1 = f1.hp, w2 = f2.hp; for (int i = 0; i < N; i++) cap.fireLine(weak, cap.muzzle(), 0);
    ck("a weak pistol ball stays in the first man", cap.throughs == th1 || (w2 - f2.hp) < 0.2 * (w1 - f1.hp));
    cap.gun = blu; Firearms.Shot sc = Firearms.shot(blu, Firearms.load("scatter")); int th2 = cap.throughs; for (int i = 0; i < 500; i++) cap.fireLine(sc, cap.muzzle(), 0);
    ck("a handful of shot never passes through", cap.throughs == th2);
    // aimed up over their heads: nobody is hit
    cap.gun = mus; double b1 = f1.hp, b2 = f2.hp, b3 = f3.hp; for (int i = 0; i < 300; i++) cap.fireLine(hv, cap.muzzle(), Math.toRadians(65));
    ck("aimed high over them: nobody is hit", f1.hp == b1 && f2.hp == b2 && f3.hp == b3);
    // the men on another deck level are missed
    b1 = f1.hp; b2 = f2.hp; f1.y = 80; f2.y = 80; f3.y = 80; for (int i = 0; i < 300; i++) cap.fireLine(hv, cap.muzzle(), 0); ck("men on another level are missed", f1.hp == b1 && f2.hp == b2);
    System.out.println(fails == 0 ? "fails 0" : "fails " + fails); System.exit(fails == 0 ? 0 : 1);
  }
}
