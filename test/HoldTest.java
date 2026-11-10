import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** HoldTest: forged guns in a battle: ammo rules, bursts, jams, a shell that goes off in the bore */
public class HoldTest {
  static int fails, checks;
  static void check(String m, boolean c) { checks++; if (!c) fails++; System.out.println((c ? "ok   " : "FAIL ") + m); }
  static double alive(Body b) { double n = 0; for (Body.Blk k : b.blocks) if (k.alive) n += k.hp; return n; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Forge.importText(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get(a[0])))); Forge.Gun hg = Forge.GUNS.get(0);
    Battle bt = new Battle(Dsg0.of(sa.get("design")), inv, sa.getInt("invCap"), Dsg0.of(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 90; f++) bt.frame(1 / 60.0, in);
    World S = World.S; Body p = S.player; Arrays.fill(S.inv, 500); for (Body.Gun c : p.cannons) c.alive = false; Body.Gun g0 = p.cannons.get(0); g0.alive = true; g0.type = hg.slot; g0.cd = 0;
    Combat.fire(p, g0, 0, 500, g0.aim); System.out.printf("after the shot: cd %.1f s alive %s type %d%n", g0.cd, g0.alive, g0.type);
    in.mouse = true; double first = -1; for (int f = 0; f < 60 * 200; f++) { bt.frame(1 / 60.0, in); if (first < 0 && S.charge > 0) first = f / 60.0; if (f % 3600 == 0) System.out.printf("  t=%ds cd %.1f charge %.2f wait %s gunAlive %s%n", f / 60, g0.cd, S.charge, S.waitReload, g0.alive); }
    System.out.println("bar starts after " + first + " s");
  }
}
