import cp.yard.*; import cp.app.*; import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** CrewGunT : the crew's real firearms: each pistol sailor is issued a gun of the year (never a quest gun), its stats drive reload / range / hit chance, a mate in the line stops the shot, the pouch is spent in a brawl and nobody shoots with an empty pouch */
public class CrewGunT {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Roster.R = new Roster(); Roster.R.newGame(); Rng.seedM32(3);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design d = Design.parse(Js.str(m));
    Squad A = Squad.of(d, null, 0, 1), B = Squad.of(d, null, 1, 2); A.foe = B; B.foe = A;
    for (Crew c : A.crew) c.armLegacy(CrewAnim.PISTOL); for (Crew c : B.crew) c.armLegacy(CrewAnim.PISTOL);
    int year = Firearms.year(Roster.R.day); int issued = 0, bad = 0; HashSet<String> kinds = new HashSet<>(); double rmin = 1e9, rmax = 0;
    for (Crew c : A.crew) { if (c.gun != null) { issued++; kinds.add(c.gun.id); if (c.gun.quest() || c.gun.from > year || c.pouch <= 0 || c.fload == null) bad++; rmin = Math.min(rmin, c.reloadTime()); rmax = Math.max(rmax, c.reloadTime()); } }
    ck("every pistol sailor is issued a real gun (" + issued + " of " + A.crew.size() + ", " + kinds.size() + " kinds)", issued == A.crew.size() && kinds.size() > 1);
    ck("no quest gun, no gun from after the year, a load and a pouch", bad == 0);
    ck("reload times differ between guns (" + String.format("%.1f", rmin) + " to " + String.format("%.1f", rmax) + " s)", rmax > rmin * 1.1);
    Crew c0 = A.crew.get(0); ck("the hit chance falls with the range", c0.hitChance(20) > c0.hitChance(120) && c0.hitChance(120) >= c0.hitChance(300));
    String g0 = c0.gun.id; c0.arm(c0.main, c0.off); ck("arming again keeps the gun", g0.equals(c0.gun.id));
    A.alarm(true); B.alarm(true); for (int i = 0; i < 30; i++) { A.update(1 / 60.0); B.update(1 / 60.0); }
    Firearms.Gun bought = Firearms.get("pistol_03"); Roster.R.arms.put("pistol_03", 1); Crew pc = A.crew.get(2); Roster.Sailor keep = pc.sailor; pc.sailor = Roster.R.sailors.get(0); pc.arm(pc.main, pc.off); ck("a bought gun goes to the player's own sailors", pc.gun == bought);
    Crew ec = A.crew.get(3); ec.arm(ec.main, ec.off); ck("an enemy sailor ignores it", ec.gun != null && ec.gun != bought || ec.sailor.id >= 0); Roster.R.arms.clear(); pc.sailor = keep; pc.arm(pc.main, pc.off);
    // a mate in the line of fire
    Crew sh = A.crew.get(0), mate = A.crew.get(1), foe = B.crew.get(0); sh.x = 100; sh.y = 200; mate.x = 160; mate.y = 200; foe.x = 260; foe.y = 200; sh.tgt = foe; mate.mode = Crew.M_STAND;
    ck("a mate between him and the target stops the shot", sh.mateInLine()); mate.y = 120; ck("a mate on another deck does not", !sh.mateInLine()); mate.x = 400; mate.y = 200; ck("a mate behind the target does not", !sh.mateInLine());
    // the old behaviour is kept when the variants are off
    Variants.ON = false; Squad C = Squad.of(d, null, 0, 3); for (Crew c : C.crew) c.armLegacy(CrewAnim.PISTOL); boolean legacy = true; for (Crew c : C.crew) if (c.gun != null) legacy = false; Variants.ON = true; ck("with the variants off nobody is issued a gun (the regression digest)", legacy);
    // a brawl: pistols only on both sides
    Squad A2 = Squad.of(d, null, 0, 1), B2 = Squad.of(d, null, 1, 2); A2.foe = B2; B2.foe = A2; for (Crew c : A2.crew) c.armLegacy(CrewAnim.PISTOL); for (Crew c : B2.crew) c.armLegacy(CrewAnim.PISTOL);
    for (Crew c : B2.crew) { int n = B2.top.get(B2.rnd.nextInt(B2.top.size())); c.stationTop(n); }
    int[] p0 = new int[A2.crew.size()]; for (int i = 0; i < p0.length; i++) p0[i] = A2.crew.get(i).pouch;
    A2.alarm(true); B2.alarm(true); int shots = 0, fizz = 0, negative = 0, shotsEmpty = 0; double dt = 1 / 60.0, nan = 0; int hurt0 = 0;
    for (int f = 0; f < 60 * 150; f++) {
      A2.update(dt); B2.update(dt);
      for (Squad s : new Squad[] { A2, B2 }) { for (double[] e : s.events) { if (e[0] == 1) shots++; else if (e[0] == 0) fizz++; } s.events.clear(); for (Crew c : s.crew) { if (Double.isNaN(c.x + c.y)) nan++; if (c.pouch < 0) negative++; } }
    }
    int spent = 0, dead = 0; for (int i = 0; i < p0.length; i++) { spent += p0[i] - A2.crew.get(i).pouch; } for (Crew c : A2.crew) if (c.dead()) dead++; for (Crew c : B2.crew) if (c.dead()) dead++;
    System.out.println("   150 s brawl: " + shots + " shots, " + fizz + " misfires/other, " + spent + " rounds taken from pouches, " + dead + " dead");
    ck("the gunners fired", shots > 20); ck("rounds were taken from the pouches (they reloaded)", spent > 0); ck("no pouch below zero, no NaN positions", negative == 0 && nan == 0);
    ck("somebody was hit by a real gun", dead > 0 || A2.crew.stream().anyMatch(c -> c.hp < c.maxHp) || B2.crew.stream().anyMatch(c -> c.hp < c.maxHp));
    System.out.println("fails " + fail);
  }
}
