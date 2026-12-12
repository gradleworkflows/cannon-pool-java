import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** SharkBoatT: sharks and the salvage boat: bites wound, kill or throw a rower overboard by how they land; wounded crews row slower; a shark near the boat goes for it and the captain is warned */
public class SharkBoatT {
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
    Flotsam f = new Flotsam(); f.crate = true; f.floating = true; f.x = p.x + 260; f.y = S.surfaceY(f.x); f.drops.add(new Loot.Drop("gold", "", 80)); S.flotsam.add(f);
    Design.Gear c = new Design.Gear(); c.x = cx; c.y = Interior.seaFloor(d, cx); c.type = 1; d.cranes.add(c);
    Design.Gear b = new Design.Gear(); b.x = cx + 12; b.y = c.y; b.type = 4; d.boats.add(b);
    String m = Salvage.order(S, p, f); chk("the order is taken: " + m, m.startsWith("The boat goes"));
    int crewBefore = q.crew.size(); int steps = 0;
    for (; steps < 60 * 120 && !S.salv.isEmpty() && S.salv.get(0).state != Salvage.OUT; steps++) { q.update(1 / 60.0); Flotsam.step(S, 1 / 60.0); Salvage.step(S, 1 / 60.0); p.vx = 0; p.vy = 0; }
    Salvage.Op op = S.salv.get(0); chk("the boat is rowing out with " + op.crew.size() + " hands", op.state == Salvage.OUT && op.crew.size() >= 2); double fitBefore = Salvage.fit(op);
    // geometry: the same shark (power 60, gape 10) with its mouth on a man, at his edge, and beside the boat
    Crew v = op.crew.get(0); double gp = 10; double on = Salvage.inMouth(v, v.wx, v.wy - 4, gp), edge = Salvage.inMouth(v, v.wx + 14, v.wy - 4, gp), far = Salvage.inMouth(v, v.wx + 60, v.wy - 4, gp);
    System.out.println("coverage: on him " + on + ", at his edge " + edge + ", far " + far); chk("the mouth on a man covers most of him, at his edge a little, far none", on > 0.7 && edge > 0.05 && edge < 0.4 && far == 0);
    int dead = 0, over = 0, wound = 0, miss = 0;
    for (int k = 0; k < 200; k++) { for (Crew cw : q.crew) { cw.hp = cw.maxHp; cw.inWater = false; cw.mode = Crew.M_STAND; } Salvage.Op t = new Salvage.Op(); t.state = Salvage.OUT; t.x = 0; t.y = 0; Crew cw = q.crew.get(0); cw.wx = 0; cw.wy = -4; t.crew.add(cw); World.S.swimmers.clear();
      int h = Salvage.bitten(S, t, 60, 0, -8, 10); if (h == 0) miss++; else if (t.crew.isEmpty()) { if (World.S.swimmers.get(0).dead()) dead++; else over++; } else wound++; }
    System.out.println("jaws closed on him: killed " + dead + ", thrown out alive " + over + ", wounded " + wound + ", missed " + miss); chk("jaws closing right on a man take him whole", dead == 200);
    dead = 0; over = 0; wound = 0; miss = 0; for (int k = 0; k < 200; k++) { Salvage.Op t = new Salvage.Op(); t.state = Salvage.OUT; Crew cw = q.crew.get(0); cw.hp = cw.maxHp; cw.inWater = false; cw.mode = Crew.M_STAND; cw.wx = 0; cw.wy = -4; t.crew.add(cw); World.S.swimmers.clear();
      int h = Salvage.bitten(S, t, 60, 13, -8, 10); if (h == 0) miss++; else if (t.crew.isEmpty()) { if (World.S.swimmers.get(0).dead()) dead++; else over++; } else wound++; }
    System.out.println("jaws closing at his side: killed " + dead + ", thrown out alive " + over + ", wounded " + wound + ", missed " + miss); chk("jaws catching his side only wound him", wound > 150 && dead == 0);
    Salvage.Op tt = new Salvage.Op(); tt.state = Salvage.OUT; { Crew cw = q.crew.get(0); cw.hp = cw.maxHp; cw.inWater = false; cw.mode = Crew.M_STAND; cw.wx = 0; cw.wy = -4; tt.crew.add(cw); } chk("jaws that close beside the boat catch no one", Salvage.bitten(S, tt, 60, 80, 20, 10) == 0 && tt.crew.size() == 1);
    S.say(""); World.S.swimmers.clear(); for (Crew cw : op.crew) { cw.mode = Crew.M_COOK; }
    // a wounded crew rows slower
    for (Crew cw : op.crew) cw.hp = cw.maxHp * 0.3; chk("a wounded crew rows slower (fit " + fitBefore + " -> " + Salvage.fit(op) + ")", Salvage.fit(op) < fitBefore - 0.2); for (Crew cw : op.crew) cw.hp = cw.maxHp;
    // a shark near the boat goes for it
    Creatures.Sp sp = Creatures.find("shark2"); Creatures.Animal an = S.sea.spawn(S, sp, op.x + 60, S.surfaceY(op.x) + 30); int bites = S.sea.stats[0]; boolean warned = false; int lost = 0;
    for (int i = 0; i < 60 * 90 && !S.salv.isEmpty(); i++) { q.update(1 / 60.0); S.sea.step(S, 1 / 60.0, new Game.Input()); Flotsam.step(S, 1 / 60.0); Salvage.step(S, 1 / 60.0); p.vx = 0; p.vy = 0; if (S.sea.stats[0] > bites) break; }
    chk("the shark bit the boat (" + (S.sea.stats[0] - bites) + " bites)", S.sea.stats[0] > bites); chk("the captain was warned", op.warned);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
