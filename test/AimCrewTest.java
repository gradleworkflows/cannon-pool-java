import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** AimCrewTest: with a crew the barrels are turned by hand towards the mouse; the gun fires only once it is aimed */
public class AimCrewTest {
  static int ok, bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (c) ok++; else bad++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    int f0 = 600; HashSet<Integer> roles = new HashSet<>(); int unaimedMax = 0, aimActs = 0, queuedMax = 0, aimJobs = 0; double sumDiff0 = -1; boolean firedAfter = false; int shots0 = 0;
    for (int f = 0; f < 4200; f++) {
      World S = World.S; if (f >= f0) { in.cx = f < f0 + 1500 ? 800 : 480; in.cy = 300; }
      if (f >= f0 + 1500 && f < f0 + 1740) in.mouse = true; else if (f == f0 + 1740) in.mouse = false;
      bt.frame(1.0 / 60, in); S = World.S; Body p = S.player; Squad q = p.squad; if (q == null) continue;
      if (f >= f0) { int un = 0, qd = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc) { if (!Game.aimed(g)) un++; if (g.queued >= 0) qd++; } unaimedMax = Math.max(unaimedMax, un); queuedMax = Math.max(queuedMax, qd);
        for (Crew c : q.crew) if (c.sAct() == CrewAnim.A_AIM) { aimActs++; roles.add(c.gunRole); } for (GunService.Job j : q.guns.jobs) if (j.aim) aimJobs++; }
      if (f == f0 + 1400) { int un = 0, n = 0; double md = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc) { n++; if (!Game.aimed(g)) un++; md = Math.max(md, Math.abs(g.aim - g.want)); } System.out.println("after 1400 frames: unaimed " + un + "/" + n + " worst gap " + md); chk("guns have been turned to the mouse by hand (not all at once)", un < n && un > 0); }
    }
    { World S = World.S; Body p = S.player; Game.Input gi = new Game.Input(); gi.fireMin = 0.05; S.furled = true; S.over = false;      // the volley: aim somewhere new, hold the button, let go
      gi.aimX = p.x - 600; gi.aimY = p.y - 300; for (int f = 0; f < 600; f++) { gi.mouseDown = f < 120; S.over = false; Game.update(1.0 / 60, gi); int qd = 0; for (Body.Gun g : p.cannons) if (g.alive && g.queued >= 0) qd++; queuedMax = Math.max(queuedMax, qd); if (f == 5) System.out.println("dbg over " + S.over + " off " + java.util.Arrays.toString(S.gunOff).length() + " armed " + p.cannons.size() + " down " + gi.mouseDown + " charging " + S.charging + " ch " + S.charge); if (f == 130) System.out.println("queued after release " + qd + " charging " + S.charging); } }
    { World S = World.S; Body p = S.player; Game.Input gi = new Game.Input(); S.furled = true;                       // error by skill, and crews that pick their own target
      Body.Gun g0 = null; for (Body.Gun g : p.cannons) if (g.alive && g.svc) { g0 = g; break; }
      g0.alive = true; double[] eAt = new double[2]; double[] sk = { 0.0, 1.0 }; for (int k = 0; k < 2; k++) { double sum = 0; for (int i = 0; i < 400; i++) { g0.aimSkill = sk[k]; g0.errFor = 1e9; gi.aimX = p.x - 600 - i * 3; gi.aimY = p.y - 300; S.over = false; Game.AUTO_AIM = false; Game.update(1.0 / 60, gi); sum += Math.abs(g0.err); } eAt[k] = sum / 400; }
      chk("clumsy crews miss by more than skilled ones (" + eAt[0] + " vs " + eAt[1] + ")", eAt[0] > 1.0 && eAt[1] < 0.01);
      Game.AUTO_AIM = true; g0.aimSkill = 1; g0.errFor = 1e9; gi.aimX = p.x + 1500 * p.facing; gi.aimY = p.y - 200; S.over = false; for (Body b : S.bodies) if (b.team != p.team && !b.sunk) System.out.println("foe at " + (b.x - p.x) + "," + (b.y - p.y) + " facing " + p.facing); Game.update(1.0 / 60, gi); double wantOff = g0.want; Game.AUTO_AIM = false; g0.errFor = 1e9; S.over = false; Game.update(1.0 / 60, gi); double wantMouse = g0.want;
      boolean foe = false; for (Body b : S.bodies) if (b.team != p.team && !b.sunk && !b.debris) foe = true;
      System.out.println("foes " + S.bodies.stream().filter(b -> b.team != p.team && !b.sunk && !b.debris && !b.dead && !b.captured).count() + " of " + S.bodies.size()); chk("with auto aim on the crews aim at the enemy, not at the mouse (" + wantOff + " vs " + wantMouse + ")", !foe || Math.abs(wantOff - wantMouse) > 1); Game.AUTO_AIM = false; }
    { World S = World.S; Body p = S.player; Game.Input gi = new Game.Input(); S.furled = true; boolean h0 = p.squad.helm; long fired = 0;     // captain off the helm: the crews fire at will
      p.squad.helm = false; for (Body.Gun g : p.cannons) { g.cd = 0; g.loaded = true; } for (int f = 0; f < 600; f++) { S.over = false; for (Body.Gun g : p.cannons) if (g.svc && !Double.isNaN(g.want)) g.aim = g.want; int b0 = S.balls.size(); Game.update(1.0 / 60, gi); fired += Math.max(0, S.balls.size() - b0); } p.squad.helm = h0;
      chk("with the captain off the helm the crews fire at will (" + fired + " balls)", fired > 0); }
    System.out.println("aim jobs seen " + aimJobs + " aim acts " + aimActs + " roles " + roles + " aims done " + GunService.aims + " max unaimed " + unaimedMax + " max queued " + queuedMax);
    chk("crews took on aim jobs", aimJobs > 0 && GunService.aims > 0); chk("sailors played the aiming act", aimActs > 0); chk("some guns were not yet aimed when the mouse moved (the barrel takes time)", unaimedMax > 0);
    chk("a released volley waits for its guns to be aimed (queued " + queuedMax + ")", queuedMax > 0);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
