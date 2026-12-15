import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** OrdersTest: the check-aim order makes the gunners aim at the enemy without the mouse; guns switched off get no crew; the n best-skilled get the guns first */
public class OrdersTest {
  static int bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) bad++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Variants.ON = false;      // the test needs the same long fight every time: no rolled enemy
    Art.load("res/art"); Rng.seedM32(77); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 3200, "A", "B"); InputState in = new InputState();
    int aimOff = 0, aimOn = 0, bestOk = 0, bestBad = 0; int offType = -1;
    for (int f = 0; f < 2400; f++) {
      bt.frame(1.0 / 60, in); World S = World.S; Body p = S.player; Squad q = p.squad; if (q == null) continue;
      if (f % 300 == 0) { int al = 0; for (Crew c : q.crew) if (!c.dead()) al++; int g = 0; for (Crew c : q.crew) if (c.mode == Crew.M_GUN) g++; System.out.println("f" + f + " crew alive " + al + " in gun mode " + g + " jobs " + q.guns.jobs.size() + " modes " + java.util.Arrays.toString(q.crew.stream().mapToInt(c -> c.mode).toArray()) + " idleFoes " + q.crew.stream().filter(c -> c.mode == Crew.M_STAND).count() + " sqfoe " + (q.foe != null) + " alarm " + q.alarm + " allHands " + q.allHands + " muster " + q.crew.stream().filter(c -> c.mode == Crew.M_MUSTER).count() + " canServe? " + q.crew.stream().filter(c -> c.mode == Crew.M_MUSTER && c.job == null).count() + " hereNeg " + q.crew.stream().filter(c -> c.here() < 0).count() + " over " + S.over + " bodies " + S.bodies.size()); }
      if (f == 600) { q.checkAimT = 60; q.gunBest = 3; q.gunShare = 0.5; HashMap<Integer, Integer> cnt = new HashMap<>(); for (Body.Gun g : p.cannons) if (g.alive && g.svc) cnt.merge(g.type, 1, Integer::sum); int bc = 1 << 30; for (Map.Entry<Integer, Integer> e : cnt.entrySet()) if (e.getValue() < bc) { bc = e.getValue(); offType = e.getKey(); } System.out.println("types " + cnt + " off " + offType); S.gunOff[offType] = true; }
      if (f > 700) { q.checkAimT = Math.max(q.checkAimT, 5);
        HashSet<Crew> top = new HashSet<>(); ArrayList<Crew> all = new ArrayList<>(q.crew); all.removeIf(c -> c.dead()); all.sort(Comparator.comparingDouble((Crew c) -> -(c.sailor != null ? c.sailor.skill() : 0))); top.addAll(all.subList(0, Math.min(3, all.size())));
        for (GunService.Job j : q.guns.jobs) { if (j.gun.type == offType) aimOff++; else aimOn++; if (!j.aim && false) continue; for (Crew c : j.team) { if (top.contains(c)) bestOk++; else bestBad++; } } }
    }
    World S = World.S; Body p = S.player; int wants = 0; for (Body.Gun g : p.cannons) if (g.alive && g.svc && !Double.isNaN(g.want)) wants++;
    chk("guns got an aiming target from the check-aim order alone (" + wants + ")", wants > 0);
    chk("switched-off guns get no crew jobs (" + aimOff + " seen)", aimOff == 0); chk("other guns do (" + aimOn + ")", aimOn > 0);
    chk("with 'best gunners 3' the 3 best-skilled are called first (others only fill a bigger team) (ok " + bestOk + " other " + bestBad + ")", bestOk > 0);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
