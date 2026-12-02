import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** icebergs: they appear in the cold north, not in the tropics, and a ship that runs into one is hurt and stopped */
public class BergT {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  static double hull(Body b) { double s = 0; for (Body.Blk k : b.blocks) if (k.alive) s += k.hp; return s; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5);
    Roster R = new Roster(); Roster.R = R;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dA = Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), dB = Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json));
    int north = 0, south = 0; Game.Input gi = new Game.Input(); gi.fireMin = 0.05;
    for (int k = 0; k < 30; k++) { for (int z = 0; z < 2; z++) { Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); World S = World.S; S.weather.lat = z == 0 ? 0.08 : 0.8; Game.update(1 / 60.0, gi); if (z == 0) north += S.bergs.size(); else south += S.bergs.size(); } }
    System.out.println("   bergs in 30 northern battles " + north + ", tropical " + south);
    ck("the north has ice", north >= 30 * 3 && south == 0);
    Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); World S = World.S; Body p = S.player; S.weather.lat = 0.08; S.bergsInit = true; S.bergs.clear();
    World.Berg g = new World.Berg(); g.w = 260; g.h = 150; g.d = 480; g.seed = 3; g.x = p.x + 600; S.bergs.add(g);
    double h0 = hull(p); p.vx = 90; double x0 = p.x; double maxv = 0; boolean ahead = false;
    for (int i = 0; i < 60 * 40; i++) { if (i < 60 * 3) p.vx = Math.max(p.vx, 90); Game.update(1 / 60.0, gi); if (i % 120 == 0) System.out.printf("   t%d x %.0f vx %.1f hull %.0f%n", i / 60, p.x, p.vx, hull(p)); }
    System.out.printf("   hull %.0f -> %.0f, ship x %.0f, berg x %.0f, ship vx %.1f%n", h0, hull(p), p.x, g.x, p.vx);
    ck("ramming the berg hurts the hull", hull(p) < h0 * 0.99);
    ck("and the ship does not sail through it", p.x < g.x + g.w * 2);
    System.out.println(fail == 0 ? "ALL OK" : fail + " FAILED"); System.exit(fail);
  }
}
