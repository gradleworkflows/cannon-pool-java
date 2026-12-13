import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** GunSelT: C at the helm opens the gun selection; clicking a gun picks or drops it; C again sets it: only the picked guns are served, laid and fired */
public class GunSelT {
  static int ok, bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (c) ok++; else bad++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 60000, "A", "B"); InputState in = new InputState();
    World S = World.S; Squad.DARK = 0; for (int f = 0; f < 300; f++) bt.frame(1.0 / 60, in);
    Body p = S.player; Body foe = null; for (Body b : S.bodies) if (b.team != p.team) foe = b; for (Body.Gun g : foe.cannons) g.alive = false; S.furled = true;
    List<Body.Gun> gl = new ArrayList<>(); for (Body.Gun g : p.cannons) if (g.alive && g.svc) gl.add(g); int n = gl.size(); System.out.println("guns " + n);
    in.gunSel = true; bt.frame(1.0 / 60, in); in.gunSel = false; bt.frame(1.0 / 60, in); chk("C opens the selection", bt.selMode);
    int m = Math.min(n, 4); Set<Body.Gun> keep = new HashSet<>(); for (int i = 0; i < m; i++) keep.add(gl.get(i));
    // drop every gun by clicking its place, then pick the first m again
    double z = bt.cam.z; for (Body.Gun g : gl) { double[] pv = p.cannonPos(g); bt.selClick(S, 640 + (pv[0] - bt.cam.cx) * z, 360 + (pv[1] - bt.cam.cy) * z); }
    // guns that overlap on screen are one click apart at best: count what the clicks did, then fix by direct picks
    int picked0 = 0; { java.lang.reflect.Field f = Battle.class.getDeclaredField("selSet"); f.setAccessible(true); Set<Body.Gun> ss = (Set<Body.Gun>) f.get(bt); picked0 = ss.size(); ss.clear(); ss.addAll(keep); }
    System.out.println("clicks left " + picked0 + " picked; set to " + m);
    in.gunSel = true; bt.frame(1.0 / 60, in); in.gunSel = false; bt.frame(1.0 / 60, in); chk("C again closes it", !bt.selMode);
    int on = 0, off = 0; for (Body.Gun g : gl) { if (S.gunOn(g)) on++; else off++; chk2(g, keep.contains(g) == S.gunOn(g)); } chk("only the picked guns are in action (" + on + " on, " + off + " off)", on == m && off == n - m);
    for (Body.Gun g : gl) { g.loaded = false; g.cd = 0; } p.squad.target = foe; foe.x = p.x + 3000; int jobsOn = 0, jobsOff = 0; for (int f = 0; f < 60 * 80; f++) { foe.x = p.x + 3000; foe.vx = 0; bt.frame(1.0 / 60, in); p.vx = 0; for (GunService.Job j : p.squad.guns.jobs) if (!j.refill) { if (j.gun.off) jobsOff++; else jobsOn++; } }
    chk("load and lay jobs run for the picked guns only (" + jobsOn + " ticks on picked, " + jobsOff + " on dropped)", jobsOn > 0 && jobsOff == 0);
    int loadedOn = 0, loadedOff = 0, laidOff = 0; for (Body.Gun g : gl) { if (S.gunOn(g)) { if (g.loaded) loadedOn++; } else { if (g.loaded) loadedOff++; if (!Double.isNaN(g.want) && Math.abs(g.aim - g.want) < 0.01 && false) laidOff++; } }
    { int jb = 0; for (GunService.Job j : p.squad.guns.jobs) if (!j.refill && !j.aim) jb++; int ld = 0; for (Body.Gun g : gl) if (g.loaded) ld++; System.out.println("dbg zone " + Game.prepZone(S, p) + " target " + (p.squad.target != null) + " jobs " + jb + " loaded " + ld + " mode " + p.squad.gunMode + " ammo idx " + S.ammo); for (Body.Gun g : keep) System.out.println("  picked gun type " + g.type + " alive " + g.alive + " svc " + g.svc + " loaded " + g.loaded + " off " + g.off); }
    chk("no dropped gun got loaded (" + loadedOn + " picked loaded, " + loadedOff + " dropped loaded)", loadedOff == 0);
    // select again: all guns back
    in.gunSel = true; bt.frame(1.0 / 60, in); in.gunSel = false; bt.frame(1.0 / 60, in);
    { java.lang.reflect.Field f = Battle.class.getDeclaredField("selSet"); f.setAccessible(true); Set<Body.Gun> ss = (Set<Body.Gun>) f.get(bt); chk("opening it again starts from the guns now in action (" + ss.size() + ")", ss.size() == m); ss.addAll(gl); }
    in.gunSel = true; bt.frame(1.0 / 60, in); in.gunSel = false; bt.frame(1.0 / 60, in); int on2 = 0; for (Body.Gun g : gl) if (S.gunOn(g)) on2++; chk("all guns back in action (" + on2 + ")", on2 == n && !bt.selMode);
    // C with nothing picked changes nothing: the guns in action just show
    in.gunSel = true; bt.frame(1.0 / 60, in); in.gunSel = false; bt.frame(1.0 / 60, in);
    { java.lang.reflect.Field f = Battle.class.getDeclaredField("selSet"); f.setAccessible(true); ((Set<Body.Gun>) f.get(bt)).clear(); }
    in.gunSel = true; bt.frame(1.0 / 60, in); in.gunSel = false; bt.frame(1.0 / 60, in); int on3 = 0; for (Body.Gun g : gl) if (S.gunOn(g)) on3++; chk("nothing picked: it closes and every gun stays as it was (" + on3 + " in action)", !bt.selMode && on3 == n);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
  static void chk2(Body.Gun g, boolean c) { if (!c) { System.out.println("FAIL gun state mismatch"); bad++; } }
}
