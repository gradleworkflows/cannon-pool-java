import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** RescueT: men in the water are picked up by the boat: it launches with no cargo target, rows to them one by one, takes them in, hoists them aboard; with the ship gone it floats free and still picks them up */
public class RescueT {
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
    if (a.length > 0) { int[] md = new int[20]; for (Crew cw : q.crew) md[cw.mode]++; System.out.println("modes " + Arrays.toString(md) + " hour " + ShipBell.hour); int node = q.nav.nearest(cx, Interior.seaFloor(d, cx), 40); System.out.println("node " + node + " comp " + (node >= 0 ? q.comp[node] : -1)); Map<Integer,Integer> cm = new TreeMap<>(); for (Crew cw : q.crew) { int h = cw.here(); cm.merge(h < 0 ? -1 : q.comp[h], 1, Integer::sum); } System.out.println("crew comps " + cm); }
    Design.Gear c = new Design.Gear(); c.x = cx; c.y = Interior.seaFloor(d, cx); c.type = 1; d.cranes.add(c);
    Design.Gear b = new Design.Gear(); b.x = cx + 12; b.y = c.y; b.type = 4; d.boats.add(b);

    chk("nobody in the water: refused", Salvage.order(S, p, null).contains("Nobody is in the water"));
    int crewBefore = q.crew.size(); List<Crew> fell = new ArrayList<>(); for (int i = 0; i < 3; i++) { Crew cw = q.crew.get(10 + i); cw.fall(S, p, 30 + 25 * i); fell.add(cw); }
    for (int i = 0; i < 240; i++) { q.update(1 / 60.0); for (Iterator<Crew> it = S.swimmers.iterator(); it.hasNext(); ) { Crew cw = it.next(); if (S.swimmers.size() > 0 && FIX) cw.doom = false; if (!cw.swim(S, 1 / 60.0)) it.remove(); } p.vx = 0; p.vy = 0; }
    for (Crew cw : fell) System.out.println("  swimmer rolled " + cw.rolled + " rising " + cw.rising + " doom " + cw.doom + " sinkT " + cw.sinkT + " hp " + cw.hp + " wy " + cw.wy + " surf " + S.surfaceY(cw.wx) + " dead " + cw.dead());
    chk("three men are in the water, afloat (" + Salvage.rescuable(S, p).size() + ")", Salvage.rescuable(S, p).size() == 3);
    System.out.println("== order 1"); String m = Salvage.order(S, p, null); chk("the rescue is ordered: " + m, m.startsWith("The boat goes to pick up"));
    Set<Crew> wasIn = new HashSet<>(); Set<Crew> hands = new HashSet<>(S.salv.get(0).walking); int[] seen = new int[9]; int picked = 0; boolean sawIn = false;
    for (int i = 0; i < 60 * 240 && !S.salv.isEmpty(); i++) { q.update(1 / 60.0); for (Iterator<Crew> it = S.swimmers.iterator(); it.hasNext(); ) { Crew cw = it.next(); if (S.swimmers.size() > 0 && FIX) cw.doom = false; if (!cw.swim(S, 1 / 60.0)) it.remove(); } Flotsam.step(S, 1 / 60.0); Salvage.step(S, 1 / 60.0); p.vx = 0; p.vy = 0;
      for (Salvage.Op o : S.salv) { seen[o.state]++; picked = Math.max(picked, o.pass.size()); } for (Crew hh : hands) if (S.swimmers.contains(hh) && !wasIn.contains(hh)) { wasIn.add(hh); System.out.println("  hand in swimmers at tick " + i + " state " + (S.salv.isEmpty() ? -1 : S.salv.get(0).state) + " mode " + hh.mode + " inWater " + hh.inWater); } }
    System.out.println("== loop 1 done"); chk("the boat took " + picked + " men aboard", picked == 3); chk("the operation finished", S.salv.isEmpty());
    int alive = 0; for (Crew cw : fell) if (!cw.dead() && !cw.inWater && q.crew.contains(cw)) alive++; chk("all three are back on deck (" + alive + ")", alive == 3); chk("the ship has all her crew again (" + q.crew.size() + " of " + crewBefore + ")", q.crew.size() == crewBefore && q.out.isEmpty() && S.swimmers.isEmpty());
    { int dd = 0, md = 0; for (Crew cw : q.crew) { if (cw.dead()) dd++; } System.out.println("crew " + q.crew.size() + " out " + q.out.size() + " dead in list " + dd + " swimmers " + S.swimmers.size()); }
    for (Crew cw : S.swimmers) System.out.println("  left in water: fell=" + fell.contains(cw) + " boatHand " + hands.contains(cw) + " dead " + cw.dead() + " gone " + cw.gone + " doom " + cw.doom + " rolled " + cw.rolled + " rising " + cw.rising + " x " + cw.wx + " y " + cw.wy + " hp " + cw.hp + " mode " + cw.mode);
    System.out.println("states seen (ticks): " + Arrays.toString(seen));
    // the ship is lost with the boat out
    fell.clear(); for (int i = 0; i < 2; i++) { Crew cw = q.crew.get(14 + i); cw.fall(S, p, 40 + 30 * i); fell.add(cw); }
    for (int i = 0; i < 240; i++) { q.update(1 / 60.0); for (Iterator<Crew> it = S.swimmers.iterator(); it.hasNext(); ) { Crew cw = it.next(); if (S.swimmers.size() > 0 && FIX) cw.doom = false; if (!cw.swim(S, 1 / 60.0)) it.remove(); } p.vx = 0; p.vy = 0; }
    m = Salvage.order(S, p, null); chk("a second rescue: " + m, m.startsWith("The boat goes to pick up"));
    for (int i = 0; i < 60 * 120 && (S.salv.isEmpty() || S.salv.get(0).state != Salvage.OUT); i++) { q.update(1 / 60.0); for (Iterator<Crew> it = S.swimmers.iterator(); it.hasNext(); ) { Crew cw = it.next(); if (S.swimmers.size() > 0 && FIX) cw.doom = false; if (!cw.swim(S, 1 / 60.0)) it.remove(); } Salvage.step(S, 1 / 60.0); p.vx = 0; p.vy = 0; }
    chk("the boat is out", !S.salv.isEmpty() && S.salv.get(0).state == Salvage.OUT); p.sunk = true;
    for (int i = 0; i < 60 * 120; i++) { for (Iterator<Crew> it = S.swimmers.iterator(); it.hasNext(); ) { Crew cw = it.next(); if (S.swimmers.size() > 0 && FIX) cw.doom = false; if (!cw.swim(S, 1 / 60.0)) it.remove(); } Salvage.step(S, 1 / 60.0); }
    Salvage.Op ad = S.salv.isEmpty() ? null : S.salv.get(0); chk("the boat floats free (adrift) after the ship is gone", ad != null && ad.adrift); chk("and took up the two men (" + (ad == null ? -1 : ad.pass.size()) + ")", ad != null && ad.pass.size() == 2 && S.swimmers.isEmpty());
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
