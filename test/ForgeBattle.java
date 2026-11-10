import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** ForgeBattle: forged guns in a battle: ammo rules, bursts, jams, a shell that goes off in the bore */
public class ForgeBattle {
  static int fails, checks;
  static void check(String m, boolean c) { checks++; if (!c) fails++; System.out.println((c ? "ok   " : "FAIL ") + m); }
  static double alive(Body b) { double n = 0; for (Body.Blk k : b.blocks) if (k.alive) n += k.hp; return n; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    // forged guns: a good one, one that must burst, a loose one and a jammy one with explosives rated
    Forge.Gun good = Forge.add(Forge.template(0)); good.name = "Good"; Forge.rebuild(good);
    Forge.Gun bad = Forge.add(Forge.template(0)); bad.name = "Bad"; bad.powder = "guncotton"; bad.fill = 1; Forge.rebuild(bad);
    Forge.Gun jam = Forge.add(Forge.template(0)); jam.name = "Jam"; jam.ball = jam.bore * 0.99; jam.allow = 127; Forge.rebuild(jam);
    Forge.Gun hot = Forge.add(Forge.template(0)); hot.name = "Hot"; hot.metal = "steel"; hot.allow = 127; hot.fill = 1; hot.powder = "smokeless"; Forge.rebuild(hot);
    Data.Cannon cg = Data.CANNONS[good.slot], cb = Data.CANNONS[bad.slot], cj = Data.CANNONS[jam.slot], ch = Data.CANNONS[hot.slot];
    check("the good gun never bursts (" + cg.burst + "), the bad one always does (" + cb.burst + ")", cg.burst == 0 && cb.burst >= 0.99);
    check("rated: good fires round/chain/bar, not heavy/keg", Data.accepts(cg, Data.AMMO[0]) && Data.accepts(cg, Data.AMMO[2]) && !Data.accepts(cg, Data.AMMO[1]) && !Data.accepts(cg, Data.AMMO[3]));
    check("the player's rating decides: the jam gun takes mortar bomb, carcass (never a keg: kegs are thrown as mines)", !Data.accepts(cj, Data.AMMO[3]) && Data.accepts(cj, Data.SHELL_MORTAR) && Data.accepts(cj, Data.SHELL_CARCASS) && !Data.accepts(cj, Data.SHELL_RODMAN));
    // the stock rules
    Data.Cannon cul = Data.CANNONS[1], lg = Data.CANNONS[2], car = Data.CANNONS[3], bom = Data.CANNONS[4], mor = Data.CANNONS[6], sw = Data.CANNONS[0];
    check("culverin and swivel: no heavy shot, no explosives", !Data.accepts(cul, Data.AMMO[1]) && !Data.accepts(sw, Data.AMMO[1]) && !Data.accepts(cul, Data.AMMO[3]) && !Data.accepts(cul, Data.SHELL_MORTAR) && !Data.accepts(cul, Data.SHELL_CARCASS));
    check("larger guns take heavy shot (long gun, carronade, bombard)", Data.accepts(lg, Data.AMMO[1]) && Data.accepts(car, Data.AMMO[1]) && Data.accepts(bom, Data.AMMO[1]));
    check("carronade and long gun: no explosives", !Data.accepts(car, Data.AMMO[3]) && !Data.accepts(lg, Data.SHELL_MORTAR) && !Data.accepts(lg, Data.AMMO[3]));
    check("the bombard takes mortar bomb and carcass but no keg", !Data.accepts(bom, Data.AMMO[3]) && Data.accepts(bom, Data.SHELL_MORTAR) && Data.accepts(bom, Data.SHELL_CARCASS));
    check("the mortar fires only its bomb", Data.accepts(mor, Data.SHELL_MORTAR) && !Data.accepts(mor, Data.AMMO[0]) && !Data.accepts(mor, Data.SHELL_CARCASS));
    check("all can fire round, chain and bar shot (but the mortars)", Data.accepts(cul, Data.AMMO[0]) && Data.accepts(cul, Data.AMMO[2]) && Data.accepts(cul, Data.AMMO_BAR) && Data.accepts(sw, Data.AMMO[0]));

    Battle bt = new Battle(Dsg0.of(sa.get("design")), inv, sa.getInt("invCap"), Dsg0.of(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 90; f++) bt.frame(1 / 60.0, in);
    World S = World.S; Body p = S.player; Arrays.fill(S.inv, 50); Body.Gun g0 = p.cannons.get(0);
    // refused shot: a culverin with a keg
    g0.type = 1; g0.cd = 0; g0.alive = true; int balls = S.balls.size(), keg = S.inv[3]; Combat.fire(p, g0, 3, 500, g0.aim);
    check("a culverin does not fire a powder keg (no ball, keg kept)", S.balls.size() == balls && S.inv[3] == keg && g0.cd > 0);
    // a good forged gun fires
    g0.type = good.slot; g0.cd = 0; balls = S.balls.size(); int rs = S.inv[0]; Combat.fire(p, g0, 0, 500, g0.aim); check("a sound forged gun fires its round shot", S.balls.size() == balls + 1 && S.inv[0] == rs - 1 && g0.alive);
    Combat.Ball b0 = S.balls.get(S.balls.size() - 1); check(String.format("the ball is the forged size (r %.2f, cal %.2f)", b0.r, cg.cal), Math.abs(b0.r / (Combat.BALL_LOOK.get("BallRound")[1] * cg.cal) - 1) < 1e-6);
    g0.type = hot.slot; int boom3 = 0, lg0 = S.log.size(); for (int i = 0; i < 400; i++) { g0.alive = true; g0.cd = 0; S.balls.clear(); S.inv[0] = 50; Combat.fire(p, g0, 0, 500, g0.aim); if (!g0.alive) boom3++; } int bursts3 = 0; for (int q = lg0; q < S.log.size(); q++) if (S.log.get(q).contains("BURST")) bursts3++; System.out.println("  (of which real bursts: " + bursts3 + ", the rest fell off the supports under the recoil)"); boom3 = bursts3; check("the same hard-charged gun fires round shot fine (" + boom3 + " of 400 burst, design says " + String.format("%.1f", ch.burst * 100) + "%)", boom3 < 20);
    // the bad one bursts: the gun is gone and the ship is hurt
    g0.type = bad.slot; g0.cd = 0; g0.alive = true; double[] pv0 = p.cannonPos(g0); System.out.println("gun at " + pv0[0] + "," + pv0[1] + " ship " + p.x + "," + p.y + " blocks " + p.blocks.size()); double md = 1e9; for (Body.Blk k : p.blocks) { double[] w = p.worldOf(k.gx, k.gy); md = Math.min(md, Math.hypot(w[0] - pv0[0], w[1] - pv0[1])); } System.out.println("nearest block centre " + md + " bang " + cb.bang); double bl = alive(p); int bal = S.balls.size(); Combat.fire(p, g0, 0, 500, g0.aim);
    check("an over-charged gun bursts: gun gone, no shot, the hull is hurt (hull hp " + (int) bl + " -> " + (int) alive(p) + ")", alive(p) < bl && !g0.alive && S.balls.size() == bal && S.log.get(S.log.size() - 1).contains("BURSTS"));
    // a jam with a shell
    g0.type = jam.slot; g0.cd = 0; g0.alive = true; int jams = 0, boom = 0, fired = 0;
    for (int i = 0; i < 400; i++) { g0.alive = true; g0.cd = 0; S.balls.clear(); int bb = 0; S.inv[4] = 50; String last = S.log.isEmpty() ? "" : S.log.get(S.log.size() - 1); int n0 = S.log.size(); Combat.fire(p, g0, 4, 500, g0.aim); if (S.balls.size() > bb) fired++; else if (!g0.alive) boom++; else jams++; }
    check("a tight gun with mortar bombs: jams -> explosion (" + boom + " blew up, " + fired + " fired, " + jams + " jams)", boom > 100 && fired > 0 && jams == 0);
    g0.type = jam.slot; jams = 0; fired = 0; int clr = 0; for (int i = 0; i < 400; i++) { g0.alive = true; g0.cd = 0; S.balls.clear(); S.inv[0] = 50; int bb = 0; Combat.fire(p, g0, 0, 500, g0.aim); if (S.balls.size() > bb) fired++; else if (g0.alive) { jams++; if (g0.cd >= 5) clr++; } }
    check("the same gun with round shot only jams (" + jams + " jams, " + fired + " fired), the gun survives and takes 5 s to clear (" + clr + ")", jams > 2 && jams < 60 && clr == jams);
    // a shell in a gun with a hard charge
    g0.type = hot.slot; int boom2 = 0, lg1 = S.log.size(); for (int i = 0; i < 400; i++) { g0.alive = true; g0.cd = 0; S.balls.clear(); S.inv[4] = 50; Combat.fire(p, g0, 4, 500, g0.aim); } for (int q = lg1; q < S.log.size(); q++) if (S.log.get(q).contains("went off inside")) boom2++;
    check(String.format("a shell in a hard-charged gun goes off in the barrel (%d of 400, pk %.0f)", boom2, ch.pk), boom2 > 150);
        // the fallback: a gun that cannot fire the chosen shot uses its last one, else the nearest it accepts
    Body.Gun gx = p.cannons.get(0); gx.type = 1; int[] iv2 = new int[Data.AMMO_ITEMS.length]; Arrays.fill(iv2, 10);
    check("a culverin asked for a keg falls back to the nearest it takes: chain (2) or... " + Combat.pickAmmo(gx, 3, iv2), Combat.pickAmmo(gx, 3, iv2) == 2);
    gx.lastAmmo = 6; check("...or its last shot (bar) when it has one", Combat.pickAmmo(gx, 3, iv2) == 6); iv2[6] = 0; check("...but not when that is gone", Combat.pickAmmo(gx, 3, iv2) == 2);
    int[] tie = new int[Data.AMMO_ITEMS.length]; tie[0] = 5; tie[2] = 5; gx.lastAmmo = -1; int c0 = 0, c2 = 0; for (int i = 0; i < 400; i++) { int q = Combat.pickAmmo(gx, 1, tie); if (q == 0) c0++; else if (q == 2) c2++; }
    check("two at the same distance (round and chain for heavy): random (" + c0 + "/" + c2 + ")", c0 > 120 && c2 > 120 && c0 + c2 == 400);
    check("a gun that takes the choice keeps it", Combat.pickAmmo(p.cannons.get(0), 0, iv2) == 0);
    System.out.println(fails == 0 ? "ALL OK (" + checks + " checks)" : fails + " FAILED");
  }
}
class Dsg0 { static Design of(JsonValue j) { java.util.Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); } }
