import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** RigT: men in the water are picked up by the boat: it launches with no cargo target, rows to them one by one, takes them in, hoists them aboard; with the ship gone it floats free and still picks them up */
public class RigT {
  static final boolean FIX = true;
  static int bad; static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) bad++; }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5); Roster R = new Roster(); R.newGame(); Roster.R = R; Shop.INFINITE = false;
    JsonValue sa = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))).get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dA = withBeds(sa.get("design")), dB = withBeds(sa.get("mirror")); Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); World S = World.S; Body p = S.player; Squad q = Squad.of(dA, p, 0, 8, R.aboard()); p.squad = q;
    Design d = p.idz != null ? p.idz : p.design; Design.Deck top = null; for (Design.Deck D : d.decks) if (top == null || D.y < top.y) top = D; double cx = (top.x0 + top.x1) / 2; for (double[] n : q.nav.nodes) if (n[2] == 1 && Math.abs(n[1] - Interior.dkTop(top, n[0])) < 3 && n[0] > top.x0 + 10) { cx = n[0] - 8; break; }
    if (a.length > 0) { for (Design.Deck D : d.decks) System.out.println("deck y " + D.y + " x " + D.x0 + ".." + D.x1 + " t " + D.t + " top " + Interior.dkTop(D, (D.x0 + D.x1) / 2)); TreeMap<Double, double[]> m = new TreeMap<>(); for (double[] n : q.nav.nodes) { double[] r = m.computeIfAbsent(Math.round(n[1] / 4) * 4.0, k -> new double[] { 1e9, -1e9, 0 }); r[0] = Math.min(r[0], n[0]); r[1] = Math.max(r[1], n[0]); r[2]++; } for (Map.Entry<Double, double[]> e : m.entrySet()) System.out.println("nodes y " + e.getKey() + " n " + e.getValue()[2] + " x " + e.getValue()[0] + ".." + e.getValue()[1]); for (double[] n : q.nav.nodes) if (Math.abs(n[0] - cx) < 40 && n[1] > 330 && n[1] < 400) System.out.println("near " + Math.round(n[0]) + "," + Math.round(n[1]) + " k" + n[2]); System.out.println("STEP " + Nav.STEP + " cx " + cx + " floor " + Interior.seaFloor(d, cx)); }
    Squad.DARK = 0; for (int i = 0; i < 900; i++) q.update(1 / 60.0);
    Design.Gear c = new Design.Gear(); c.x = cx; c.y = Interior.seaFloor(d, cx); c.type = 1; d.cranes.add(c);
    Design.Gear b = new Design.Gear(); b.x = cx + 12; b.y = c.y; b.type = 4; d.boats.add(b);
    double[] launch = new double[3]; double[] sp = new double[3]; int[] ct = { 0, 1, 2 }; int[] bt = { 3, 4, 5 };
    for (int k = 0; k < 3; k++) {
      c.type = ct[k]; b.type = bt[k]; S.salv.clear(); S.swimmers.clear();
      for (Crew cw : q.crew) { cw.inWater = false; }
      Crew cw = q.crew.get(10 + k); cw.fall(S, p, 30 + 10 * k);
      for (int i = 0; i < 240; i++) { q.update(1 / 60.0); for (Iterator<Crew> it = S.swimmers.iterator(); it.hasNext(); ) { Crew w = it.next(); w.doom = false; if (!w.swim(S, 1 / 60.0)) it.remove(); } Flotsam.step(S, 1 / 60.0); Salvage.step(S, 1 / 60.0); p.vx = 0; p.vy = 0; }
      String m = Salvage.order(S, p, null); chk("order " + k + ": " + m, m.startsWith("The boat goes to pick up"));
      int tBoard = -1, tOut = -1; for (int i = 0; i < 60 * 150 && !S.salv.isEmpty(); i++) { q.update(1 / 60.0); for (Iterator<Crew> it = S.swimmers.iterator(); it.hasNext(); ) { Crew w = it.next(); w.doom = false; if (!w.swim(S, 1 / 60.0)) it.remove(); } Flotsam.step(S, 1 / 60.0); Salvage.step(S, 1 / 60.0); p.vx = 0; p.vy = 0; Salvage.Op o = S.salv.isEmpty() ? null : S.salv.get(0); if (o == null) break; if (tBoard < 0 && o.state >= Salvage.UNFOLD) tBoard = i; if (o.state == Salvage.OUT) { tOut = i; sp[k] = Salvage.rowSpeed(S, o); break; } }
      System.out.println("  ticks board " + tBoard + " out " + tOut + " salv " + S.salv.size() + " swimmers " + S.swimmers.size());
      launch[k] = (tOut - tBoard) / 60.0; System.out.println("  crane " + ct[k] + " boat " + bt[k] + ": launch (swing out + lower) " + launch[k] + " s, row speed " + sp[k]);
      for (int i = 0; i < 60 * 200 && !S.salv.isEmpty(); i++) { q.update(1 / 60.0); for (Iterator<Crew> it = S.swimmers.iterator(); it.hasNext(); ) { Crew w = it.next(); w.doom = false; if (!w.swim(S, 1 / 60.0)) it.remove(); } Flotsam.step(S, 1 / 60.0); Salvage.step(S, 1 / 60.0); p.vx = 0; p.vy = 0; }
    }
    chk("the light davit launches faster than the crane", launch[0] < launch[1] - 1); chk("the heavy derrick is the slowest", launch[2] > launch[1] + 3);
    chk("the jolly boat rows quicker than the longboat", sp[0] > sp[2]);
    System.out.println(bad == 0 ? "ALL OK" : "FAILED " + bad);
  }
}
