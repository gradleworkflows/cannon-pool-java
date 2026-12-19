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
    Firearms.Gun bought = Firearms.get("pistol_03"); Roster.R.stock.put("pistol_03", 1); Crew pc = A.crew.get(2); Roster.Sailor keep = pc.sailor; pc.sailor = Roster.R.sailors.get(0); pc.arm(pc.main, pc.off); ck("a bought gun goes to the player's own sailors", pc.gun == bought);
    Crew ec = A.crew.get(3); ec.arm(ec.main, ec.off); ck("an enemy sailor ignores it", ec.gun != null && ec.gun != bought || ec.sailor.id >= 0); Roster.R.stock.clear(); pc.sailor = keep; pc.arm(pc.main, pc.off);
    // a catalogue gun in the hand, rounds from the ship's stock
    String mid = null; for (Firearms.Gun g : Firearms.all()) if (g.cls.equals("musket") && !g.quest() && g.from <= 1700) { mid = g.id; break; } Weapon mw = Weapon.get(mid); ck("every catalogue gun is a weapon (" + mid + ", " + mw.family + ", two hands)", mw != null && mw.family.equals("longgun") && mw.hands == 2 && mw.gunId.equals(mid));
    Roster.R.rounds.clear(); Crew lc = A.crew.get(4); lc.arm(null, null); Roster.Sailor lkeep = lc.sailor; lc.sailor = Roster.R.sailors.get(1); lc.sailor.rounds = 0; lc.sailor.rload = null; lc.arm(mw, null);
    ck("the sailor holds that very gun", lc.gun != null && lc.gun.id.equals(mid)); ck("no rounds in the stores, no rounds in the pouch", lc.pouch == 0 && lc.sailor.rounds == 0);
    Roster.R.rounds.put("ball", 30); lc.arm(mw, null); ck("with rounds in the stores he takes them (" + lc.pouch + ")", lc.pouch > 0 && lc.sailor.rounds == lc.pouch && Roster.R.rounds.get("ball") == 30 - lc.pouch);
    int took = lc.pouch; lc.arm(null, null); ck("laying the gun down gives the rounds back to the stores", Roster.R.rounds.get("ball") == 30 && lc.gun == null);
    lc.sailor = lkeep; Roster.R.rounds.clear();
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
    // the captain's own hand: fire by the button, reload from the ship's rounds, the sword when a foe is in reach
    { Squad A4 = Squad.of(d, null, 0, 1), B4 = Squad.of(d, null, 1, 2); A4.foe = B4; B4.foe = A4; A4.makeCaptain(); Crew cap = A4.captain; ck("the squad has a captain", cap != null); cap.helmLock = false; Roster.R.rounds.clear(); Roster.R.rounds.put("ball", 20);
      cap.arm(mw, null); ck("the captain's gun is his, and he has no pouch: he draws on the stores (" + cap.roundsLeft() + ")", cap.gun != null && cap.roundsLeft() == 20);
      Crew foe4 = B4.crew.get(0); foe4.mode = Crew.M_STAND; foe4.x = cap.x + cap.face * 90; foe4.y = cap.y; foe4.hp = foe4.maxHp = 1000;
      int ev0 = A4.events.size(); cap.playerUpdate(dt, 0, 0, false, 0); for (int i = 0; i < 90; i++) { cap.update(dt); cap.playerUpdate(dt, 0, 0, false, -1); }
      ck("one press: one shot (a flash, the gun empty)", !cap.gunLoaded() && A4.events.stream().anyMatch(e -> e[0] == 1 || e[0] == 0)); A4.events.clear();
      double cx = cap.x; cap.playerUpdate(dt, 0, 0, false, 0); ck("the next press starts the reload", cap.gunReloading()); for (int i = 0; i < 20; i++) { cap.update(dt); cap.playerUpdate(dt, 1, 0, false, -1); } ck("he stands still while he loads", Math.abs(cap.x - cx) < 0.5);
      int frames = (int) (cap.reloadTime() * 60) + 30; for (int i = 0; i < frames; i++) { cap.update(dt); cap.playerUpdate(dt, 0, 0, false, -1); }
      ck("the gun is loaded again and one round left the stores", cap.gunLoaded() && Roster.R.rounds.get("ball") == 19);
      cap.playerUpdate(dt, 0, 0, false, 0); for (int i = 0; i < 90; i++) { cap.update(dt); cap.playerUpdate(dt, 0, 0, false, -1); } Roster.R.rounds.put("ball", 0); cap.playerUpdate(dt, 0, 0, false, 0); ck("no rounds in the stores: no reload", !cap.gunReloading() && !cap.gunLoaded());
      // aiming: the mouse above the foe lifts the arm and the line, a foe 70 px higher is hit only when aimed at
      Roster.R.rounds.put("ball", 30); cap.arm(mw, null); foe4.x = cap.x + cap.face * 100; foe4.y = cap.y - 70; foe4.hp = foe4.maxHp = 1000;
      cap.aimAt(true, cap.x + cap.face * 100, cap.y - 14 - 0); for (int i = 0; i < 40; i++) { cap.update(dt); cap.playerUpdate(dt, 0, 0, false, -1); } ck("mouse level: the arm stays flat (" + Math.toDegrees(cap.aimA) + ")", Math.abs(cap.aimA) < 0.1);
      cap.playerUpdate(dt, 0, 0, false, 0); ck("level aim does not pick a foe 70 px up", cap.tgt == null); for (int i = 0; i < 90; i++) { cap.update(dt); cap.playerUpdate(dt, 0, 0, false, -1); }
      for (int i = 0; i < 1500 && !cap.gunLoaded(); i++) { if (!cap.gunReloading()) cap.playerUpdate(dt, 0, 0, false, 0); cap.update(dt); cap.playerUpdate(dt, 0, 0, false, -1); }
      cap.aimAt(true, foe4.x, foe4.y - 14); for (int i = 0; i < 60; i++) { cap.update(dt); cap.playerUpdate(dt, 0, 0, false, -1); } ck("mouse up at the foe: the arm lifts (" + Math.toDegrees(cap.aimA) + ")", cap.aimA > 0.3);
      cap.playerUpdate(dt, 0, 0, false, 0); ck("aimed up: the foe is the target", cap.tgt == foe4);
      cap.aimAt(true, cap.x - 100, cap.y - 14); cap.playerUpdate(dt, 0, 0, false, -1); ck("mouse on the other side: he turns to it", cap.aimFace == -1);
      Roster.R.rounds.put("ball", 5); cap.arm(mw, null); cap.aimAt(false, 0, 0); for (int i = 0; i < 240; i++) { cap.update(dt); cap.playerUpdate(dt, 0, 0, false, -1); } foe4.y = cap.y; foe4.x = cap.x + cap.face * 14; cap.playerUpdate(dt, 0, 0, false, 0); ck("a foe in arm's reach: the butt, not the shot", cap.atk != null && cap.atk.kind == 0); Roster.R.rounds.clear(); }
    // a brawl of long guns
    Squad A3 = Squad.of(d, null, 0, 1), B3 = Squad.of(d, null, 1, 2); A3.foe = B3; B3.foe = A3; for (Crew c : A3.crew) c.arm(mw, null); for (Crew c : B3.crew) c.arm(mw, null);
    for (Crew c : B3.crew) { int n = B3.top.get(B3.rnd.nextInt(B3.top.size())); c.stationTop(n); } A3.alarm(true); B3.alarm(true); int sh3 = 0, butt = 0, bad3 = 0;
    for (int f = 0; f < 60 * 120; f++) { A3.update(dt); B3.update(dt); for (Squad s3 : new Squad[] { A3, B3 }) { for (double[] e : s3.events) if (e[0] == 1) sh3++; s3.events.clear(); for (Crew c : s3.crew) if (Double.isNaN(c.x + c.y) || c.pouch < 0) bad3++; } }
    int dead3 = 0; for (Crew c : A3.crew) if (c.dead()) dead3++; for (Crew c : B3.crew) if (c.dead()) dead3++; System.out.println("   120 s brawl of muskets: " + sh3 + " shots, " + dead3 + " dead");
    ck("the musketeers fired", sh3 > 10); ck("no NaN, no negative pouch with long guns", bad3 == 0);
    System.out.println("fails " + fail);
  }
}
