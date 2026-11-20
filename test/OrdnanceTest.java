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
    // scatter: a canister makes a handful of pellets, a shrapnel shell none until its fuse
    g.type = 2; Data.Ammo can = Data.AMMO_ITEMS[22]; S.balls.clear(); g.cd = 0; Arrays.fill(S.inv, 50); Combat.fire(p, g, 22, 700, 10);
    int n = S.balls.size(); System.out.println(n == can.pellets ? "ok   canister throws " + n + " pellets" : "FAIL canister pellets " + n);
    S.balls.clear(); g.cd = 0; Combat.fire(p, g, 26, 700, -45); int n1 = S.balls.size(); for (Combat.Ball b : S.balls) { b.y -= 2500; b.vy = -60; b.vx = 300; b.k = 0; b.px = Double.NaN; b.py = Double.NaN; }
    for (int f = 0; f < 90; f++) { bt.frame(1 / 60.0, in); if (f % 15 == 0) for (Combat.Ball b : S.balls) if (b.ammo == Data.AMMO_ITEMS[26]) System.out.printf("  f%d age %.2f y %.0f hit %b splashed %b dead %b%n", f, b.age, b.y, b.hit, b.splashed, b.dead); } int n2 = 0; for (Combat.Ball b : S.balls) if (b.ammo == Data.AMMO_ITEMS[26].pel) n2++;
    System.out.println(n1 == 1 && n2 > 0 ? "ok   shrapnel flies as one shell, then bursts into " + n2 + " pellets" : "FAIL shrapnel " + n1 + " / " + n2);
    System.out.println(fails == 0 ? "ok   " + shots + " shots from " + guns + " guns" : "FAIL " + fails + " errors");
  }
}
