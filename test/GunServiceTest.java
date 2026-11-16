import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** GunServiceTest: the real Battle with crewed ships; every player gun is emptied and the crew must reload them (and fill racks) */
public class GunServiceTest {
  public static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static int ok, bad, refills0; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (c) ok++; else bad++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    HashSet<Integer> acts = new HashSet<>(); int emptied = 0, f0 = 1800; Squad q = null; int maxTeam = 0, jobsSeen = 0, carried = 0;
    for (int f = 0; f <= 9000; f++) {
      bt.frame(1.0 / 60, in); World S = World.S; Body p = S.player; q = p.squad; if (q == null) continue; for (Body.Gun g : p.cannons) if (g.svc && !Double.isNaN(g.want)) g.aim = g.want;      // this test is about loading: the barrels count as aimed (AimCrewTest covers turning them)
if (f == f0 - 3) { Body pb = p; Squad q0 = q; int placed = 0; for (Body.Gun g : pb.cannons) { if (placed >= 6) break; int nd = q0 == null ? -1 : q0.nav.nearest(g.mx, g.my + 10, 70); if (nd < 0 || q0.guns.recruit(nd, 1) == null) continue; double[] np = q0.nav.nodes.get(nd);
        Design.Furn fr = new Design.Furn(); fr.t = "ball_rack"; fr.x = g.mx + 34; fr.y = np[1]; pb.idz.furn.add(fr); placed++; } System.out.println("racks placed " + placed + " furn " + pb.idz.furn.size() + " loose " + (q0.loose == null ? -1 : q0.loose.nf) + " same " + (q0.loose != null && q0.loose.d == pb.idz)); }
      if (f == f0 + 2400) { for (Body.Gun g : p.cannons) if (g.alive && g.svc) { g.loaded = false; emptied++; } System.out.println("emptied " + emptied + " guns; crew " + q.crew.size() + " awake " + q.awake() + " racks " + (q.loose == null ? -1 : q.loose.nf) + " furn " + p.idz.furn.size() + " fits " + (q.loose != null && q.loose.fits(p.idz)) + " sqSame " + (q == p.squad)); }
      if (f == 3000 || f == 4500 || f == 6000 || f == 8000) for (GunService.Job j : q.guns.jobs) { StringBuilder sb = new StringBuilder(); for (Crew c : j.team) sb.append(" [m" + c.mode + " mv" + c.moving() + " at " + (int) c.x + "," + (int) c.y + " here " + c.here() + "]"); System.out.println("job refill=" + j.refill + " step " + j.step + " t " + j.t + " src " + j.src + " dst " + j.dst + " rack " + j.rackI + sb); }
      if (f == f0 + 2399) refills0 = GunService.refills;
      if (f == f0 + 1500) { int near = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc) { q.fireCue(g); for (Crew c : q.crew) if (c.fireT > 0) near++; } System.out.println("crew cued " + near + " modes:"); for (Crew c : q.crew) System.out.print(" " + c.mode + (c.moving() ? "m" : "")); System.out.println(); }
      for (GunService.Job j : q.guns.jobs) { jobsSeen++; maxTeam = Math.max(maxTeam, j.team.size()); }
      for (Crew c : q.crew) { if (c.carry) carried++; acts.add(c.sAct()); }
      if (f > f0 + 2400 && f % 900 == 0) { int l = 0, n = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc) { n++; if (g.loaded) l++; } System.out.println("frame " + f + ": loaded " + l + "/" + n + " jobs " + q.guns.jobs.size() + " loads " + GunService.loads + " refills " + GunService.refills + " locker " + GunService.lockerLoads); }
    }
    int n = 0, l = 0; for (Body.Gun g : World.S.player.cannons) if (g.alive && g.svc) { n++; if (g.loaded) l++; }
    chk("guns were put in service", n > 0); chk("crew loaded the emptied guns", GunService.loads > 0); chk("a good part of the guns are loaded again", l >= 10); System.out.println("refills before emptying: " + refills0); chk("racks were filled by hauling", GunService.refills > 0); chk("some shot came from racks", GunService.loads > GunService.lockerLoads);
    chk("sailors carried shot", carried > 0); chk("gun steps were played: worm " + acts.contains(CrewAnim.A_WORM) + " ram " + acts.contains(CrewAnim.A_RAM) + " prime " + acts.contains(CrewAnim.A_PRIME) + " aim " + acts.contains(CrewAnim.A_AIM) + " lift " + acts.contains(CrewAnim.A_LIFT) + " hold " + acts.contains(CrewAnim.A_HOLD), acts.contains(CrewAnim.A_WORM) && acts.contains(CrewAnim.A_RAM) && acts.contains(CrewAnim.A_PRIME) && acts.contains(CrewAnim.A_LIFT)); chk("a sailor plays the firing step at a gun that fires", acts.contains(CrewAnim.A_FIRE)); System.out.println(bad == 0 ? "ALL OK" : "FAIL");
  }
}
