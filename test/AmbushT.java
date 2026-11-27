import cp.draw.*; import cp.*; import cp.app.*; import cp.port.*; import java.util.*;
/** the gray village's ambush: small smith orders are carried, valuables draw the gang, F strikes, losing loses the pieces, big orders are shipped. AmbushT */
public class AmbushT {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } System.out.println("ok " + what); }
  static void run(PortScreen ps, double secs, boolean fight) { for (double t = 0; t < secs; t += 1 / 30.0) { boolean strike = false; if (fight) for (PortScreen.Thug th : ps.thugs) if (th.dead <= 0 && Math.abs(th.x - ps.capX) < 70) strike = true; ps.ambushStep(1 / 30.0, strike); } }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen(); ps.open(PortDef.list().get(0)); Island I = ps.isl; I.city(ps.capZ);
    List<Smiths.Smith> sm = Smiths.at(PortDef.list().get(0), 2); Smiths.Smith g = null; for (Smiths.Smith s : sm) if (s.gray) g = s; must(g != null, "the gray forge exists");
    must(Smiths.canMake(g, "w:longsword") && !Smiths.canMake(g, "w:rapier") && !Smiths.canMake(g, "a:0"), "he makes traditional blades only");
    Shop.INFINITE = true; Roster R = Roster.R; for (Forge.Metal m : Forge.METALS) R.addMetal(m.id, 9999);
    Carry.clear(); String e = Smiths.order(g, "w:longsword", 3, R, new Inventory()); must(e.isEmpty(), "small order accepted: " + e); must(Carry.count() == 3, "a small order is carried (" + Carry.count() + ")");
    int before = R.stock.getOrDefault("longsword", 0); e = Smiths.order(g, "w:longsword", 8, R, new Inventory()); must(e.isEmpty() && R.stock.getOrDefault("longsword", 0) == before + 8 && Carry.count() == 3, "a big order is delivered, not carried");
    System.out.println("carried value " + Carry.value() + " tempt " + Carry.TEMPT); must(Carry.value() >= Carry.TEMPT, "three longswords tempt the gang");
    ps.capZ = I.grayZ0 + 3; ps.capX = I.grayX0 + 600; ps.capH = I.walk(ps.capX, ps.capZ); ps.face = 1; run(ps, 0.1, false); must(ps.thugs.size() == 3, "the gang appears in the gray village");
    run(ps, 25, false); must(ps.capHp <= 100 && Carry.count() == 0 && ps.msg.contains("took everything"), "no fight: they take everything (hp " + ps.capHp + ")");
    // out of the village there is no ambush
    ps.capX = I.grayX1 + 1500; ps.capHp = 100; run(ps, 1, false); Carry.add("longsword", 3); run(ps, 2, false); must(ps.thugs.isEmpty(), "no ambush outside the gray village");
    // a fight that is won
    ps.capX = I.grayX0 + 600; ps.capHp = 100; run(ps, 0.1, false); must(ps.thugs.size() == 3, "the gang comes again");
    ps.face = 1; for (double t = 0; t < 40 && !ps.thugs.isEmpty(); t += 1 / 30.0) { for (PortScreen.Thug th : ps.thugs) if (th.dead <= 0) ps.face = th.x > ps.capX ? 1 : -1; run(ps, 1 / 30.0, true); ps.capHp = Math.max(ps.capHp, 40); }
    must(ps.thugs.isEmpty() && Carry.count() == 3, "fighting back beats them off and keeps the pieces");
    Carry.deliver(R); must(Carry.count() == 0 && R.stock.getOrDefault("longsword", 0) >= before + 11, "boarding hands the carried pieces to the crew");
    // the guard: it blocks, pushes back, cannot be held forever, and breaks
    Carry.clear(); Carry.add("longsword", 3); ps.thugs.clear(); ps.ambushDone = false; ps.spawned = false; ps.capX = I.grayX0 + 600; ps.capHp = 100; ps.guard = 1; ps.guardBreak = 0; ps.face = 1; ps.ambushStep(0.05, false, false); must(ps.thugs.size() == 3, "gang for the guard test");
    for (PortScreen.Thug th : ps.thugs) th.x = ps.capX + 4000; PortScreen.Thug g1 = ps.thugs.get(0); g1.x = ps.capX + 40; g1.wpn = 1; g1.cd = 0; double x0 = ps.capX, hp0 = ps.capHp; boolean sawBlock = false, broke = false; double minG = 1;
    for (double t = 0; t < 12; t += 1 / 30.0) { ps.face = g1.x > ps.capX ? 1 : -1; ps.ambushStep(1 / 30.0, false, true); sawBlock |= ps.blocking; if (ps.guardBreak > 0) broke = true; minG = Math.min(minG, ps.guard); for (PortScreen.Thug th : ps.thugs) if (th != g1) th.x = ps.capX + 4000; }
    must(sawBlock, "holding the guard blocks"); must(broke, "the guard cannot be held forever (it broke)"); must(ps.capPush != 0 || ps.capX != x0, "blocked blows push the captain back (moved " + (ps.capX - x0) + ")");
    System.out.println("hp lost " + (hp0 - ps.capHp));
    // technique: a parry in time opens a riposte; a stop-hit beats a swing; a thrust reaches further
    Carry.clear(); Carry.add("longsword", 3); ps.thugs.clear(); ps.ambushDone = false; ps.spawned = false; ps.capX = I.grayX0 + 600; ps.capHp = 100; ps.guard = 1; ps.guardBreak = 0; ps.face = 1; ps.riposte = 0; ps.ambushStep(0.05, false, false); 
    for (PortScreen.Thug th : ps.thugs) th.x = ps.capX + 4000; PortScreen.Thug p1 = ps.thugs.get(0); p1.wpn = 1; p1.x = ps.capX + 44; p1.cd = 0; p1.hp = 34; boolean parried = false; double hpA = ps.capHp;
    for (double t = 0; t < 3 && !parried; t += 1 / 30.0) { ps.ambushStep(1 / 30.0, false, p1.wind > 0 && p1.wind < 0.12); parried = ps.riposte > 0; for (PortScreen.Thug th : ps.thugs) if (th != p1) th.x = ps.capX + 4000; }
    must(parried && ps.capHp == hpA, "a parry in time takes no harm and opens a riposte (hp " + ps.capHp + ")");
    double hp1 = p1.hp; ps.ambushStep(1 / 30.0, true); must(p1.hp < hp1 - 30, "the riposte hits hard (" + (hp1 - p1.hp) + ")");
    ps.riposte = 0; for (int i = 0; i < 40; i++) ps.ambushStep(1 / 30.0, false); PortScreen.Thug p2 = ps.thugs.get(1); p2.wpn = 1; p2.hp = 34; p2.x = ps.capX + 96; p1.x = ps.capX + 4000; ps.face = 1; ps.ambushStep(1 / 30.0, true, false, false); must(p2.hp == 34, "a cut does not reach 96 px");
    for (int i = 0; i < 40; i++) ps.ambushStep(1 / 30.0, false); p2.x = ps.capX + 96; p2.hp = 34; ps.ambushStep(1 / 30.0, false, false, true); must(p2.hp < 34, "a thrust reaches 96 px");
    System.out.println("ALL OK");
  }
}
