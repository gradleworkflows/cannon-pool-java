import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** CreaturesT: the living sea, headless. Sharks, fish, whales, the Colossus and the splashes they make. */
public class CreaturesT {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  static Design DA; static int[] inv0; static int cap;
  static World fresh(boolean pit, double floor) { Game.PEACE = true; Game.initEndless(DA, inv0.clone(), cap); World S = World.S; S.pit = pit; S.floorM = floor; return S; }
  static void run(World S, double sec, double dirIn) { Game.Input in = new Game.Input(); in.dirIn = dirIn; for (int i = 0; i < sec * 60; i++) { S.t += 1 / 60.0; Game.update(1 / 60.0, in); S.seaHits.clear(); S.foams.size(); } }
  public static void main(String[] a) throws Exception { Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); Rng.seedM32(7);
    com.badlogic.gdx.utils.JsonValue r = new com.badlogic.gdx.utils.JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); com.badlogic.gdx.utils.JsonValue sa = r.get("ships").get(0); com.badlogic.gdx.utils.JsonValue iv = sa.get("inv"); inv0 = new int[iv.size]; for (int i = 0; i < inv0.length; i++) inv0[i] = iv.get(i).asInt(); cap = sa.getInt("invCap");
    { Map<String, Object> m = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); DA = Design.parse(Js.str(m)); }
    // 1. a populated sea
    World S = fresh(false, 600); run(S, 30, 1); Creatures c = S.sea; int[] n = new int[5]; for (Creatures.Animal an : c.animals) n[an.sp.cls]++;
    System.out.println("   over 600 m of water: fish " + n[0] + " sharks " + n[1] + " whales " + n[2] + " leviathans " + n[3]);
    ck("fish, sharks and whales fill the sea", n[0] > 8 && n[1] >= 1 && n[2] >= 1 && n[3] == 0); boolean fin = true; for (Creatures.Animal an : c.animals) for (int k = 0; k < an.b.px.length; k++) if (Double.isNaN(an.b.px[k]) || Double.isNaN(an.b.py[k])) fin = false; ck("no NaN", fin);
    { Game.Input in0 = new Game.Input(); long t0 = System.nanoTime(); for (int i = 0; i < 1200; i++) { S.t += 1 / 60.0; c.step(S, 1 / 60.0, in0); S.seaHits.clear(); S.foams.clear(); S.spouts.clear(); S.puffs.clear(); } double ms = (System.nanoTime() - t0) / 1e6 / 1200; System.out.printf("   sea step %.3f ms per frame with %d animals%n", ms, c.animals.size()); ck("the sea costs under 1 ms a frame", ms < 1.0); }
    S = fresh(false, 20); run(S, 5, 0); boolean reef = true, any = false; for (Creatures.Animal an : S.sea.animals) { any = true; if (an.sp.cls == Creatures.WHALE || an.sp.id.equals("shark3")) reef = false; } ck("a shallow reef has no whales and no deep sharks", any && reef);
    // 2. fish bolt from a moving ship
    S = fresh(false, 600); run(S, 3, 0); Creatures.Animal f0 = null; for (Creatures.Animal an : S.sea.animals) if (an.school != null) { f0 = an; break; }
    Creatures.School sc = f0.school; Body p = S.player; for (Creatures.Animal an : S.sea.animals) if (an.school == sc) { an.b.place(p.x + 20, p.y + 150, 1); } p.vx = 120; run(S, 1.0, 0);
    System.out.println("   school scare " + sc.scare); ck("a school under a ship under way bolts", sc.scare > 0 || S.sea.stats[2] > 0);
    // 3. a shark and a sailor in the water
    S = fresh(false, 600); run(S, 2, 0); Crew sail = null; for (Crew cw : S.player.squad.crew) { sail = cw; break; } sail.fall(S, S.player, 0); S.sea.animals.clear(); Creatures.Animal sh = S.sea.spawn(S, Creatures.find("shark0"), sail.wx + 400, sail.wy + 150);
    double hp0 = sail.hp; run(S, 25, 0); System.out.println("   bites " + S.sea.stats[0] + " crew hp " + (int) sail.hp + " dead " + sail.dead() + " blood " + S.sea.bloods.size());
    ck("a shark finds a swimmer and bites him", S.sea.stats[0] > 0 && sail.hp < hp0); ck("the bite splashes and foams", S.sea.stats[6] > 0 || S.foams.size() > 0 || S.sea.stats[7] > 0);
    // 4. a shark and the crew of a low ship lunges out of the sea
    Creatures.LOW_OVERRIDE = true; S = fresh(false, 600); run(S, 2, 0); S.sea.animals.clear(); sh = S.sea.spawn(S, Creatures.find("shark0"), S.player.x + 300, S.player.y + 80);
    run(S, 40, 0); System.out.println("   lunges " + S.sea.stats[1] + " bites " + S.sea.stats[0]); Creatures.LOW_OVERRIDE = false;
    ck("sharks circle and lunge at the crew of a low ship", S.sea.stats[1] > 0 || S.sea.stats[0] > 0);
    // 5. a whale rises, blows and breaches
    S = fresh(false, 2000); run(S, 1, 0); S.sea.animals.clear(); Creatures.Animal w = S.sea.spawn(S, Creatures.find("humpback0"), S.player.x + 1200, S.player.y + 900); w.st = Creatures.ST_RISE; w.stT = 40; run(S, 90, 0);
    System.out.println("   blows " + S.sea.stats[4] + " breaches " + S.sea.stats[3] + " splash events " + S.sea.stats[6]); ck("a whale surfaces and blows", S.sea.stats[4] > 0);
    // 6. the colossus
    Creatures.EVERYWHERE = true; S = fresh(true, 9000); run(S, 5, 0); S.sea.animals.clear(); S.sea.idleT = Creatures.IDLE_SEC - 1; int sp0 = S.spl.size(); double tPick = -1; boolean seen = false;
    Game.Input in = new Game.Input(); for (int i = 0; i < 100 * 60; i++) { S.t += 1 / 60.0; Game.update(1 / 60.0, in); S.seaHits.clear(); S.spouts.clear(); S.foams.clear(); if (!seen) for (Creatures.Animal an : S.sea.animals) if (an.sp.cls == Creatures.COLOSSUS) seen = true; if (S.over) { tPick = i / 60.0; break; } }
    System.out.println("   colossus appeared " + seen + ", ship eaten at " + tPick + " s, result " + S.result + ", splinters " + S.spl.size());
    ck("the colossus rises after three idle minutes and swallows the ship", seen && "sunk".equals(S.result));
    ck("the ship's bits fly out", S.spl.size() > 10 || sp0 < S.spl.size());
    S = fresh(true, 9000); run(S, 5, 1); S.sea.idleT = Creatures.IDLE_SEC - 1; run(S, 5, 1); boolean none = true; for (Creatures.Animal an : S.sea.animals) if (an.sp.cls == Creatures.COLOSSUS) none = false; ck("steering resets the three minutes", none);
    // 8. real sizes, the baked sprites, the splash that scales with the body, tsunamis
    boolean allArt = true, sizeOk = true; for (Creatures.Sp q : Creatures.SP) { com.badlogic.gdx.utils.JsonValue j = Art.ANIM.get(q.art); if (j == null) { allArt = false; System.out.println("   no sprite for " + q.id); continue; } if (Math.abs(j.getDouble("len") - q.len) > 0.6) { sizeOk = false; System.out.println("   size differs " + q.id + " " + j.getDouble("len") + " vs " + q.len); } }
    ck("every species has its painted sprite", allArt); ck("the sprite was baked at the species' real length", sizeOk);
    ck("a great white is 5 m, a clownfish 11 cm, a sperm whale 11-18 m", Math.abs(Creatures.find("shark0").len / Creatures.M - 5) < 0.01 && Math.abs(Creatures.find("clown").len / Creatures.M - 0.11) < 0.01 && Creatures.find("whale0").len / Creatures.M >= 11 && Creatures.find("whale5").len / Creatures.M <= 18);
    { com.badlogic.gdx.utils.JsonValue j = Art.ANIM.get("colossus"); double gape = j.getDouble("ch") * j.getDouble("mag"), yard = 2 * cp.yard.YardBase.LIM_X; System.out.println("   Colossus open mouth " + gape + " px; the shipyard's widest ship " + yard + " px");
      ck("the Colossus' open mouth is wider than the biggest ship the shipyard allows (with 15% to spare)", gape >= yard * 1.15); }
    S = fresh(false, 600); double eS = Splash.piece(S, S.player.x + 500, Data.SEA, 0, 300, 12, 60, true), eW = Splash.piece(S, S.player.x + 700, Data.SEA, 0, 400, 47, 40, true), eC = Splash.piece(S, S.player.x + 900, Data.SEA, 0, 300, 800, 600, true);
    System.out.println("   splash energy shark " + eS + " whale " + eW + " colossus " + eC + "  waves " + Splash.amp(eS) + " " + Splash.amp(eW) + " " + Splash.amp(eC));
    ck("a bigger body makes a much bigger splash", eS < eW && eW < eC * 1e-3); ck("a shark makes no wave, a Colossus a tsunami", Splash.amp(eS) < 5 && Splash.amp(eC) > 60);
    int np = S.water.pulses.size(); Splash.wave(S, S.player.x, Splash.amp(eC), true); boolean tsu = false; for (Water.Pulse pu : S.water.pulses) if (pu.type == Water.TSUNAMI) tsu = true; ck("the Colossus' wave is a tsunami travelling both ways", tsu && S.water.pulses.size() == np + 2);
    // 9. cannonballs hurt the animals, but not the Colossus
    S = fresh(false, 2000); run(S, 1, 0); S.sea.animals.clear(); Creatures.Animal sk = S.sea.spawn(S, Creatures.find("shark0"), S.player.x + 900, S.surfaceY(S.player.x + 900) + 120); sk.fade = 1;
    boolean hurt = false; for (int i = 0; i < 12 && !sk.corpse; i++) { Combat.Ball ball = new Combat.Ball(); ball.x = sk.b.px[3]; ball.y = sk.b.py[3]; ball.vx = 800; ball.vy = 0; ball.r = 11; ball.mass = 1; S.balls.add(ball); S.sea.step(S, 1 / 60.0, new Game.Input()); if (sk.hp < 1 || sk.corpse) hurt = true; S.balls.remove(ball); }
    ck("a cannonball wounds a shark", hurt); ck("enough of them kill it and it becomes a corpse that is still drawn", sk.corpse && !sk.dead);
    for (int i = 0; i < 60 * 45; i++) S.sea.step(S, 1 / 60.0, new Game.Input()); ck("the corpse fades away after a while", sk.dead);
    Creatures.EVERYWHERE = true; S = fresh(true, 9000); run(S, 1, 0); S.sea.animals.clear(); Creatures.Animal col = S.sea.spawn(S, Creatures.find("colossus"), S.player.x + 3000, S.surfaceY(S.player.x) + 6000); col.fade = 1;
    for (int i = 0; i < 20; i++) { Combat.Ball ball = new Combat.Ball(); ball.x = col.b.px[3]; ball.y = col.b.py[3]; ball.vx = 900; ball.r = 17; ball.mass = 1; S.balls.add(ball); S.sea.step(S, 1 / 60.0, new Game.Input()); S.balls.remove(ball); }
    ck("the Colossus cannot be killed", !col.corpse && !col.dead && col.hp >= 0.99 * 1);
    boolean l0 = false, l1 = false; for (int i = 0; i < 20; i++) { Creatures.Animal fa = new Creatures.Animal(); fa.sp = Creatures.find("clown"); fa.seed = i * 13.7; if (fa.front()) l1 = true; else l0 = true; } ck("the small fish swim on both layers: in front of the ships and behind them", l0 && l1);
    ck("the Colossus is always in front", col.front());
    // 7. a cat falls in the sea
    S = fresh(false, 600); S.sea.drop("cat", S.player.x + 200, S.player.y - 200, 0, 0, 14, true); run(S, 2, 0); ck("a cat that falls in splashes", S.sea.stats[6] > 0);
    System.out.println(fail == 0 ? "ALL OK" : fail + " FAILED"); System.exit(fail); } }
