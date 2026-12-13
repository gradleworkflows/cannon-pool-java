import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** ZoneT: far enemy = guns not laid, nobody loads or turns a barrel; an enemy inside the prep zone = crews load and lay; inside reach = fire */
public class ZoneT {
  static int ok, bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (c) ok++; else bad++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 60000, "A", "B"); InputState in = new InputState();
    World S = World.S; Squad.DARK = 0; for (int f = 0; f < 300; f++) bt.frame(1.0 / 60, in);
    Body p = S.player; Body foe = null; for (Body b : S.bodies) if (b.team != p.team) foe = b; S.furled = true;
    double far = 0; for (Body.Gun g : p.cannons) if (g.alive) far = Math.max(far, Game.maxReach(S, g)); System.out.println("longest reach " + far + " prep zone " + (far * 1.5 + 600) + " foe at " + Math.abs(foe.x - p.x));
    chk("an enemy 60000 away is outside the prep zone", !Game.prepZone(S, p));
    for (Body.Gun g : p.cannons) { g.alive = true; g.loaded = false; g.cd = 0; }
    for (int f = 0; f < 60 * 30; f++) { foe.x = p.x + 60000; foe.vx = 0; bt.frame(1.0 / 60, in); p.vx = 0; }
    int nan = 0, svc = 0, loaded = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc) { svc++; if (Double.isNaN(g.want)) nan++; if (g.loaded) loaded++; }
    chk("far: no gun is laid (" + nan + " of " + svc + ")", svc > 0 && nan == svc); chk("far: nobody loads (" + loaded + " loaded)", loaded == 0);
    chk("far: no gun job for the crews (" + p.squad.guns.jobs.stream().filter(j -> !j.refill).count() + ")", p.squad.guns.jobs.stream().noneMatch(j -> !j.refill));
    p.squad.battle = true; foe.x = p.x + 60000; chk("battle stations: the zone is everywhere, the captain ordered it", Game.prepZone(S, p));
    for (int f = 0; f < 60 * 5; f++) { foe.x = p.x + 60000; foe.vx = 0; bt.frame(1.0 / 60, in); p.vx = 0; }
    { int n2 = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc && !Double.isNaN(g.want)) n2++; chk("battle stations: the guns are laid even though the enemy is far (" + n2 + ")", n2 > 0); }
    p.squad.battle = false; chk("order cancelled: the far enemy is outside the zone again", !Game.prepZone(S, p));
    foe.x = p.x + far * 1.2; chk("an enemy a little beyond reach is in the prep zone", Game.prepZone(S, p));
    for (int f = 0; f < 60 * 90; f++) { foe.x = p.x + far * 1.2; foe.vx = 0; bt.frame(1.0 / 60, in); p.vx = 0; }
    nan = 0; loaded = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc) { if (Double.isNaN(g.want)) nan++; if (g.loaded) loaded++; }
    chk("prep zone: the guns are laid (" + (svc - nan) + " of " + svc + ")", nan < svc); chk("prep zone: the crews have loaded guns (" + loaded + ")", loaded > 0);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
