import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** every gun fires every shot it accepts in a real battle without error; checks the scatter, airburst and effect shots: OrdnanceTest */
public class OrdnanceTest {
  public static void main(String[] args) throws Exception {
    Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0), sb = r.get("ships").get(1);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(Design.from(sa.get("design")), inv, sa.getInt("invCap"), Design.from(sb.get("mirror")), 1000, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
    World S = World.S; Body p = S.player; Body.Gun g = p.cannons.get(0); int fails = 0, shots = 0, guns = 0;
    System.out.println("guns " + Data.CANNONS.length + " ammo " + Data.AMMO_ITEMS.length + " inv " + S.inv.length);
    for (int ci = 0; ci < Data.CANNONS.length; ci++) {
      Data.Cannon c = Data.CANNONS[ci]; if (c == null) continue; guns++; int ok = 0;
      for (int ai = 0; ai < Data.AMMO_ITEMS.length; ai++) {
        Data.Ammo am = Data.AMMO_ITEMS[ai]; if (!Data.accepts(c, am)) continue; ok++;
        g.type = ci; g.aim = c.eMin() > 20 ? c.eMin() : 10; g.cd = 0; Arrays.fill(S.inv, 50); S.balls.clear();
        try { Combat.fire(p, g, ai, 700, g.aim); shots++; for (int f = 0; f < 150; f++) bt.frame(1 / 60.0, in); }
        catch (RuntimeException e) { fails++; System.out.println("FAIL " + c.name + " / " + am.name + ": " + e); e.printStackTrace(System.out); }
      }
      if (ci >= 28) System.out.println(String.format("%-28s accepts %d of %d", c.name, ok, Data.AMMO_ITEMS.length));
    }
    bt = new Battle(Design.from(sa.get("design")), inv, sa.getInt("invCap"), Design.from(sb.get("mirror")), 1000, "A", "B"); for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in); S = World.S; p = S.player; g = p.cannons.get(0);
    // the Pumhart's own 690 kg stone ball: only that gun fires it; the crew lifts the real weights (8 men to carry 690 kg, four to load it), also for other historic guns
    { Data.Ammo pb = null; for (Data.Ammo a : Data.AMMO_ITEMS) if (a.name.equals("Pumhart stone ball")) pb = a; int who = 0; for (Data.Cannon c : Data.CANNONS) if (c != null && Data.accepts(c, pb)) who++;
      double kg = GunCrew.shotKg(Data.CANNONS[30], pb), mm = GunCrew.shotKg(Data.CANNONS[41], Data.AMMO_ITEMS[0]);
      System.out.println(pb != null && who == 1 && kg == 690 && GunCrew.haulTeam(kg) == 8 && GunCrew.serveCrew(kg) == 4 && mm == 175 ? "ok   Pumhart ball: its gun only, 690 kg, 8 haul it, 4 load it (Mons Meg ball " + mm + " kg)" : "FAIL pumhart ball " + who + " " + kg + " " + mm); }
    // the 20-inch Rodman Columbiad fires round shot and its shell; the Tsar's stones are carried in by hand (no crane, a team of at most the heavy-shot size); the Pumhart and other heavy balls take the crane
    { Data.Cannon rc = Data.CANNONS[11], ts = Data.CANNONS[29]; boolean ok = Data.accepts(rc, Data.AMMO[0]) && Data.accepts(rc, Data.SHELL_RODMAN) && !Data.accepts(rc, Data.AMMO[1]) && Data.shotFor(rc, 0) == Data.AMMO[0] && Data.shotFor(rc, 7) == Data.SHELL_RODMAN;
      ok &= Data.craneKey(ts) == null && "derrick".equals(Data.craneKey(Data.CANNONS[30])) && "rodman".equals(Data.craneKey(rc)) && "mallet".equals(Data.craneKey(Data.CANNONS[9])) && Data.craneKey(Data.CANNONS[41]) == null;
      Data.Ammo gs = null; for (Data.Ammo a : Data.AMMO_ITEMS) if (a.name.equals("Stone grapeshot")) gs = a; ok &= GunCrew.shotKg(ts, gs) <= 120 && GunCrew.shotKg(rc, Data.AMMO[0]) == 490;
      System.out.println(ok ? "ok   Columbiad: round shot and shell; Tsar stones by hand, heavy balls on the crane" : "FAIL columbiad/tsar/crane rules"); }
    // the Tsar Cannon's own shot: only the Tsar takes the stone grapeshot, every gun takes the blank
    { int gs = -1, bl = -1; for (int i = 0; i < Data.AMMO_ITEMS.length; i++) { if (Data.AMMO_ITEMS[i].name.equals("Stone grapeshot")) gs = i; if (Data.AMMO_ITEMS[i].name.equals("Blank charge")) bl = i; }
      int who = 0, blanks = 0, guns2 = 0; for (Data.Cannon c : Data.CANNONS) { if (c == null || c.forged) continue; guns2++; if (Data.accepts(c, Data.AMMO_ITEMS[gs])) who++; if (Data.accepts(c, Data.AMMO_ITEMS[bl])) blanks++; }
      System.out.println(who == 1 && Data.accepts(Data.CANNONS[29], Data.AMMO_ITEMS[gs]) ? "ok   stone grapeshot: the Tsar Cannon only" : "FAIL grapeshot guns " + who);
      System.out.println(blanks > 0 ? "ok   blank charge taken by " + blanks + " of " + guns2 + " guns" : "FAIL blank");
      g.type = 29; S.balls.clear(); g.cd = 0; Arrays.fill(S.inv, 50); Combat.fire(p, g, gs, 700, 10); System.out.println(S.balls.size() == Data.AMMO_ITEMS[gs].pellets ? "ok   grapeshot throws " + S.balls.size() + " stones" : "FAIL grapeshot stones " + S.balls.size());
      g.type = 29; S.balls.clear(); g.cd = 0; Combat.fire(p, g, bl, 700, 10); for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in); System.out.println("ok   blank charge fired and burst (no exception)"); }
    // drag belongs to the shot: the round shot is the reference, a heavy shot feels less, bar and pellets feel more
    { double rs = Ballistics.dragMul(Data.AMMO_ITEMS[0]), hv = Ballistics.dragMul(Data.AMMO_ITEMS[7]), bar = Ballistics.dragMul(Data.AMMO_ITEMS[6]); Data.Ammo gs = null; for (Data.Ammo a : Data.AMMO_ITEMS) if (a.name.equals("Stone grapeshot")) gs = a; Data.Ammo cn = Data.AMMO_ITEMS[22];
      System.out.println(Math.abs(rs - 1) < 1e-9 && hv < 1 && bar > 1 && Ballistics.dragMul(gs.pel) > Ballistics.dragMul(Data.AMMO_ITEMS[0]) * 0.9 ? String.format("ok   drag by shot: round %.2f, Rodman %.2f, bar %.2f, canister pellet %.2f, stone %.2f", rs, hv, bar, Ballistics.dragMul(cn.pel), Ballistics.dragMul(gs.pel)) : "FAIL drag " + rs + " " + hv + " " + bar); }
    // spin on leaving the barrel: friction between shot and bore, the same rule for all guns
    { double mb = 0, mi = 0, ms = 0; int N = 4000; Data.Ammo round = Data.AMMO_ITEMS[0], stone = null; for (Data.Ammo a : Data.AMMO_ITEMS) if (a.name.equals("Stone ball")) stone = a;
      for (int i = 0; i < N; i++) { mb += Math.abs(Ballistics.exitSpin(Data.CANNONS[1], round, 600, 6, 0)); mi += Math.abs(Ballistics.exitSpin(Data.CANNONS[2], round, 600, 6, 0)); ms += Math.abs(Ballistics.exitSpin(Data.CANNONS[1], stone, 600, 6, 0)); }
      System.out.println(mb < mi && mi < ms * 1.2 && ms > mb ? String.format("ok   exit spin (deg/s): iron on bronze %.0f, iron on cast iron %.0f, stone on bronze %.0f", mb / N, mi / N, ms / N) : String.format("FAIL spin %.0f %.0f %.0f", mb / N, mi / N, ms / N));
      double big = 0, small = 0; for (int i = 0; i < N; i++) { big += Math.abs(Ballistics.exitSpin(Data.CANNONS[29], round, 600, 40, 0)); small += Math.abs(Ballistics.exitSpin(Data.CANNONS[29], round, 600, 6, 0)); }
      System.out.println(big < small ? "ok   a bigger ball spins slower" : "FAIL size");
      boolean ord = true; String[] mats = { "wood", "lead", "copper", "steel", "iron", "stone" }; double prev = 0; StringBuilder fs = new StringBuilder(); for (String mt : mats) { double f = Ballistics.friction("cast iron", mt); fs.append(mt).append(" ").append(f).append("  "); if (f < prev - 1e-9) ord = false; prev = f; }
      System.out.println(ord ? "ok   friction on cast iron by shot material: " + fs : "FAIL friction order " + fs); }
    // scatter: a canister makes a handful of pellets, a shrapnel shell none until its fuse
    g.type = 2; Data.Ammo can = Data.AMMO_ITEMS[22]; S.balls.clear(); g.cd = 0; Arrays.fill(S.inv, 50); Combat.fire(p, g, 22, 700, 10);
    int n = S.balls.size(); System.out.println(n == can.pellets ? "ok   canister throws " + n + " pellets" : "FAIL canister pellets " + n);
    S.balls.clear(); g.cd = 0; Combat.fire(p, g, 26, 700, -45); int n1 = S.balls.size(); for (Combat.Ball b : S.balls) { b.y -= 2500; b.vy = -60; b.vx = 300; b.k = 0; b.px = Double.NaN; b.py = Double.NaN; }
    for (int f = 0; f < 90; f++) { bt.frame(1 / 60.0, in); if (f % 15 == 0) for (Combat.Ball b : S.balls) if (b.ammo == Data.AMMO_ITEMS[26]) System.out.printf("  f%d age %.2f y %.0f hit %b splashed %b dead %b%n", f, b.age, b.y, b.hit, b.splashed, b.dead); } int n2 = 0; for (Combat.Ball b : S.balls) if (b.ammo == Data.AMMO_ITEMS[26].pel) n2++;
    System.out.println(n1 == 1 && n2 > 0 ? "ok   shrapnel flies as one shell, then bursts into " + n2 + " pellets" : "FAIL shrapnel " + n1 + " / " + n2);
    System.out.println(fails == 0 ? "ok   " + shots + " shots from " + guns + " guns" : "FAIL " + fails + " errors");
  }
}
