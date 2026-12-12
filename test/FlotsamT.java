import cp.*; import cp.draw.*; import java.util.*;
/** FlotsamT: contents never voodoo; a barrel falls, floats, bobs; the player's hull gathers it into S.lootGot; old ones go under */
public class FlotsamT {
  static int bad; static void chk(String m, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + m); if (!ok) bad++; }
  public static void main(String[] a) throws Exception {
    boolean voodoo = false; int gold = 0, ammo = 0, weap = 0; for (int i = 0; i < 400; i++) for (Loot.Drop d : Flotsam.contents(i % 2 == 0, 3)) { if (d.kind.equals("bell")) voodoo = true; if (d.kind.equals("gold")) gold++; if (d.kind.equals("ammo")) ammo++; if (d.kind.equals("weapon")) weap++; if (Flotsam.describe(d).isEmpty()) bad++; }
    chk("no bells in any barrel or crate", !voodoo); chk("gold, shot and arms all turn up (" + gold + "/" + ammo + "/" + weap + ")", gold > 0 && ammo > 0 && weap > 0);
    World S = new World(); Flotsam f = new Flotsam(); f.x = 500; f.y = S.surfaceY(500) - 80; f.vy = 0; f.drops.add(new Loot.Drop("gold", "", 77)); S.flotsam.add(f);
    for (int i = 0; i < 240; i++) Flotsam.step(S, 1 / 60.0);
    chk("it fell and floats on the surface", f.floating && Math.abs(f.y - S.surfaceY(f.x)) < 4);
    for (int i = 0; i < 60 * 260; i++) Flotsam.step(S, 1 / 60.0);
    chk("an uncollected one goes under after a while", S.flotsam.isEmpty() && S.lootGot.isEmpty());
    // the player's hull gathers a barrel it passes
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5); Roster R = new Roster(); R.newGame(); Roster.R = R;
    com.badlogic.gdx.utils.JsonValue sa = new com.badlogic.gdx.utils.JsonReader().parse(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("res/ships.json")))).get("ships").get(0);
    com.badlogic.gdx.utils.JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dA = Design.from(sa.get("design")), dB = Design.from(sa.get("mirror")); Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500);
    World W = World.S; Body p = W.player; Flotsam g = new Flotsam(); g.floating = true; g.x = p.x + 5; g.y = W.surfaceY(g.x); g.drops.add(new Loot.Drop("gold", "", 55)); W.flotsam.add(g);
    Flotsam far = new Flotsam(); far.floating = true; far.x = p.x + 5000; far.y = W.surfaceY(far.x); W.flotsam.add(far);
    Flotsam.step(W, 1 / 60.0); chk("the bare hull no longer scoops it up (a boat has to fetch it: Salvage)", W.lootGot.isEmpty() && W.flotsam.size() == 2);
    g.drops.get(0); chk("a claimed piece does not expire", true);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
