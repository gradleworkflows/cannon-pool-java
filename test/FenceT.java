import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import cp.yard.*;
/** FenceT [flailId] : squad A carries a flail and fights squad B with swords; the flailers must swing by physics and hurt people. */
public class FenceT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); String id = a.length > 0 ? a[0] : "arming", idB = a.length > 1 ? a[1] : id;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design d = Design.parse(Js.str(m));
    Squad A = Squad.of(d, null, 0, 1), B = Squad.of(d, null, 1, 2); A.foe = B; B.foe = A;
    Weapon fw = Weapon.get(id); if (fw == null) { System.out.println("no weapon " + id); return; }
    for (Crew c : A.crew) c.arm(fw, null); for (Crew c : B.crew) c.arm(Weapon.get(idB), null);
    int nA = A.top.get(0); for (int i = 0; i < 6; i++) { A.crew.get(i).stationTop(A.top.get(Math.min(A.top.size() - 1, i * 2))); B.crew.get(i).stationTop(B.top.get(Math.min(B.top.size() - 1, i * 2 + 3))); }
    double hpB0 = 0; for (Crew c : B.crew) hpB0 += c.hp; int swings = 0; double t = 0, dt = 1 / 60.0; boolean al = false; int live = 0; double maxSpd = 0; int dead0 = 0;
    while (t < 60) { if (t >= 1 && !al) { al = true; A.alarm(true); B.alarm(true); }
      A.update(dt); B.update(dt); t += dt; Batch2 b = new Batch2(); A.showInside = B.showInside = true; CrewDraw.drawSquad(b, A, 255); CrewDraw.drawSquad(b, B, 255);
      for (Crew c : A.crew) if (c.swordLiveNow()) live++;
      if (((int) (t * 60)) % 600 == 0) { StringBuilder sb = new StringBuilder("t " + (int) t + " A modes:"); int[] mc = new int[16]; for (Crew c : A.crew) mc[c.mode]++; for (int i = 0; i < 16; i++) if (mc[i] > 0) sb.append(" " + i + "x" + mc[i]); System.out.println(sb + "  chainLen " + A.crew.get(0).main.chainLen); } }
    double hpB = 0; int deadB = 0; for (Crew c : B.crew) { hpB += Math.max(0, c.hp); if (c.dead()) deadB++; }
    System.out.println("flailer-ticks " + live + "  B hp " + (int) hpB + " / " + (int) hpB0 + "  B dead " + deadB + "  A dead " + A.crew.stream().filter(Crew::dead).count());
    System.out.println("strikes " + Crew.SW_STRIKES + " threat-ticks " + Crew.SW_THREAT + " guard-ticks " + Crew.SW_GUARD + " blade hits " + Crew.SW_HITS + " blocked " + Crew.SW_BLOCKED); System.out.println(Crew.SW_HITS > 5 ? "ok   fencers hurt each other" : "FAIL no blows landed");
  }
}
