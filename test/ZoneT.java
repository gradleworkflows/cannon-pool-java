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
    Game.AUTO_FOE = false; for (Body.Gun g : foe.cannons) g.alive = false;      // the enemy is harmless: the test is about our own crews
    chk("an enemy 60000 away is outside the prep zone", !Game.prepZone(S, p));
    for (Body.Gun g : p.cannons) { g.alive = true; g.loaded = false; g.cd = 0; }
    // no target picked: even an enemy at point blank gets no loading and no laying (the captain must choose, he may be fooled by false colours)
    for (int f = 0; f < 60 * 30; f++) { foe.x = p.x + 1500; foe.vx = 0; bt.frame(1.0 / 60, in); p.vx = 0; }
    int nan = 0, svc = 0, loaded = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc) { svc++; if (Double.isNaN(g.want)) nan++; if (g.loaded) loaded++; }
    chk("no target: the guns are not laid (" + nan + " of " + svc + ")", svc > 0 && nan == svc); chk("no target: nobody loads (" + loaded + " loaded)", loaded == 0); chk("no target: the zone is off", !Game.prepZone(S, p));
    // a click on the ship picks it; the same ship again lets it go
    Game.prevClick = false; Game.pickTarget(S, p, true, foe.x, foe.y, false); chk("a click on the ship chooses her", p.squad.target == foe);
    Game.pickTarget(S, p, false, foe.x, foe.y, false); Game.pickTarget(S, p, true, foe.x, foe.y, false); chk("the same ship again drops her", p.squad.target == null);
    Game.pickTarget(S, p, false, 0, 0, false); Game.pickTarget(S, p, true, foe.x + 5000, foe.y, false); chk("a click on empty sea chooses nobody", p.squad.target == null);
    Game.pickTarget(S, p, false, 0, 0, false); Game.pickTarget(S, p, true, foe.x, foe.y, false); chk("chosen again", p.squad.target == foe);
    foe.x = p.x + 60000; chk("target far away: outside the prep zone", !Game.prepZone(S, p));
    for (int f = 0; f < 60 * 20; f++) { foe.x = p.x + 60000; foe.vx = 0; bt.frame(1.0 / 60, in); p.vx = 0; }
    nan = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc && Double.isNaN(g.want)) nan++; chk("target far away: the guns stay unlaid (" + nan + " of " + svc + ")", nan == svc);
    p.squad.battle = true; chk("battle stations: the zone is on, the captain ordered it (he has a target)", Game.prepZone(S, p)); p.squad.battle = false;
    foe.x = p.x + 7683 * 1.2; chk("target a little beyond reach: in the prep zone", Game.prepZone(S, p));
    for (int f = 0; f < 60 * 90; f++) { foe.x = p.x + 7683 * 1.2; foe.vx = 0; bt.frame(1.0 / 60, in); p.vx = 0; }
    nan = 0; loaded = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc) { if (Double.isNaN(g.want)) nan++; if (g.loaded) loaded++; }
    System.out.println("dbg target " + p.squad.target + " zone " + Game.prepZone(S, p) + " mode " + p.squad.gunMode + " over " + S.over + " fx " + (foe.x - p.x));
    chk("prep zone: the guns are laid (" + (svc - nan) + " of " + svc + ")", nan < svc); chk("prep zone: the crews have loaded guns (" + loaded + ")", loaded > 0);
    // HOLD: the target stays chosen but nobody loads or lays
    p.squad.gunMode = 1; for (Body.Gun g : p.cannons) { g.loaded = false; g.cd = 0; } final long j0 = p.squad.guns.jobs.stream().filter(j -> !j.refill && !j.aim).count(); foe.x = p.x + 1500; chk("hold: no zone with the target at 1500", !Game.prepZone(S, p));
    for (int f = 0; f < 60 * 20; f++) { foe.x = p.x + 1500; foe.vx = 0; bt.frame(1.0 / 60, in); p.vx = 0; }
    { int n2 = 0, l2 = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc) { if (!Double.isNaN(g.want)) n2++; if (g.loaded) l2++; } chk("hold: guns not laid (" + n2 + "); only the loads already begun finish (" + l2 + " loaded, " + j0 + " under way)", n2 == 0 && l2 <= j0); }
    // READY: crews load, the captain lays on the mouse and fires
    p.squad.gunMode = 2; chk("ready: the zone is on whatever the distance", Game.prepZone(S, p));
    for (int f = 0; f < 60 * 60; f++) { bt.frame(1.0 / 60, in); p.vx = 0; foe.x = p.x + 1500; foe.vx = 0; }
    { int l2 = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc && g.loaded) l2++; chk("ready: the crews have loaded guns (" + l2 + ")", l2 > 0); }
    { Game.Input gi = new Game.Input(); S.over = false; gi.aimX = p.x + 1500; gi.aimY = p.y - 300; for (int f = 0; f < 5; f++) Game.update(1.0 / 60, gi); int n2 = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc && !Double.isNaN(g.want)) n2++; chk("ready: the guns lay on the mouse (" + n2 + ")", n2 > 0);
      for (Body.Gun g : p.cannons) { g.loaded = true; g.cd = 0; } int b0 = S.balls.size();
      for (int f = 0; f < 60 * 4; f++) { gi.mouseDown = true; Game.update(1.0 / 60, gi); for (Body.Gun g : p.cannons) if (g.svc && !Double.isNaN(g.want)) g.aim = g.want; } int b1 = S.balls.size(); gi.mouseDown = false; for (int f = 0; f < 60; f++) Game.update(1.0 / 60, gi);
      chk("ready: nobody fires while the button is down; the captain fires on release (" + b0 + " -> " + b1 + " -> " + S.balls.size() + ")", b1 == b0 && S.balls.size() > b1); }
    p.squad.gunMode = 0;
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
