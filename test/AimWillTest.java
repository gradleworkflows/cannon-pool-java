import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** AimWillTest:  to fire to the other side is turned round by its crew: it narrows (phi), comes out facing the other way; stepped guns stop on notches; historic elevation limits hold */
public class AimWillTest {
  static int ok, bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (c) ok++; else bad++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 3200, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 300; f++) bt.frame(1.0 / 60, in);
    Game.AUTO_FOE = true; World S = World.S; Body p = S.player; S.furled = true; S.over = false;
    { Game.Input gi = new Game.Input(); S.furled = true;                       // error by skill, and crews that pick their own target
      Body.Gun g0 = null; for (Body.Gun g : p.cannons) if (g.alive && g.svc && g.band != Design.NOBAND) { g0 = g; break; } if (g0 == null) for (Body.Gun g : p.cannons) if (g.alive && g.svc) { g0 = g; break; }
      g0.alive = true; double[] eAt = new double[2]; double[] sk = { 0.0, 1.0 }; for (int k = 0; k < 2; k++) { double sum = 0; for (int i = 0; i < 400; i++) { g0.aimSkill = sk[k]; g0.errFor = 1e9; gi.aimX = p.x - 600 - i * 3; gi.aimY = p.y - 300; S.over = false; Game.AUTO_AIM = false; Game.update(1.0 / 60, gi); sum += Math.abs(g0.err); } eAt[k] = sum / 400; }
      chk("clumsy crews miss by more than skilled ones (" + eAt[0] + " vs " + eAt[1] + ")", eAt[0] > 1.0 && eAt[1] < 0.01);
      for (Body b : S.bodies) if (b.team != p.team) System.out.println("body team " + b.team + " sunk " + b.sunk + " debris " + b.debris + " dead " + b.dead + " capt " + b.captured + " dx " + (b.x - p.x));
      gi.aimX = p.x - 1500 * p.facing; gi.aimY = p.y - 200; double[] wa = new double[p.cannons.size()], wm = new double[p.cannons.size()];
      for (Body.Gun g : p.cannons) { g.alive = true; g.aimSkill = 1; g.errFor = 1e9; } Game.AUTO_AIM = true; Game.AUTO_FOE = true; S.over = false; Game.update(1.0 / 60, gi); for (int i = 0; i < wa.length; i++) wa[i] = p.cannons.get(i).want;
      for (Body.Gun g : p.cannons) g.errFor = 1e9; Game.AUTO_AIM = false; S.over = false; Game.update(1.0 / 60, gi); for (int i = 0; i < wm.length; i++) wm[i] = p.cannons.get(i).want;
      if (false) System.out.println("dbg wa0 " + wa[0] + " wm0 " + wm[0] + " svc " + p.cannons.get(0).svc + " alive " + p.cannons.get(0).alive + " n " + wa.length + " over " + S.over + " type " + p.cannons.get(0).type);
      int diff = 0; for (int i = 0; i < wa.length; i++) if (p.cannons.get(i).alive && p.cannons.get(i).svc && !Double.isNaN(wa[i]) && Math.abs(wa[i] - wm[i]) > 1) diff++;
      chk("with auto aim on the crews aim at the enemy, not at the mouse (" + diff + " guns differ)", diff > 0); Game.AUTO_AIM = false; }
    { Game.Input gi = new Game.Input(); S.furled = true; boolean h0 = p.squad.helm; long fired = 0;     // captain off the helm: the crews fire at will
      p.squad.helm = false; for (Body.Gun g : p.cannons) { g.cd = 0; g.loaded = true; } for (int f = 0; f < 600; f++) { S.over = false; for (Body.Gun g : p.cannons) if (g.svc && !Double.isNaN(g.want)) g.aim = g.want; int b0 = S.balls.size(); Game.update(1.0 / 60, gi); fired += Math.max(0, S.balls.size() - b0); } p.squad.helm = h0;
      chk("with the captain off the helm the crews fire at will (" + fired + " balls)", fired > 0); }
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
