import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** SalvageT: the captain sends a boat for a floating crate: the crew walk to the crane, the boom swings out, the boat goes down, rows out, loads, rows back, the crane hoists it, the loot arrives;
 *  too heavy for the crane or the boat is refused; no crane, no boat, no hands are refused */
public class SalvageT {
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
    chk("no crane: refused", Salvage.order(S, p, f).contains("no crane"));
    Design.Gear c = new Design.Gear(); c.x = cx; c.y = Interior.seaFloor(d, cx); c.type = 1; d.cranes.add(c);
    chk("no boat: refused", Salvage.order(S, p, f).contains("no boat"));
    Design.Gear b = new Design.Gear(); b.x = cx + 12; b.y = c.y; b.type = 4; d.boats.add(b);
    chk("a boat stowed beside the crane is allowed by the yard rule", Interior.seaWhy(d, b.x, 4, -1) == null && Interior.seaWhy(d, b.x + 400, 4, -1) != null);
    Flotsam heavy = new Flotsam(); heavy.crate = true; heavy.floating = true; heavy.x = p.x + 300; heavy.y = S.surfaceY(heavy.x); heavy.drops.add(new Loot.Drop("gold", "", 1500)); S.flotsam.add(heavy);
    chk("a 405 kg bullion chest: too heavy for the cutter (" + Math.round(heavy.weight()) + " kg)", Salvage.order(S, p, heavy).contains("Too heavy for the boat"));
    Flotsam mid = new Flotsam(); mid.crate = true; mid.floating = true; mid.x = p.x + 320; mid.y = S.surfaceY(mid.x); mid.drops.add(new Loot.Drop("gold", "", 600)); S.flotsam.add(mid);
    d.cranes.get(0).type = 0; chk("a 180 kg crate: too heavy for the light davit, the cutter could carry it", Salvage.order(S, p, mid).contains("Too heavy for the crane")); d.cranes.get(0).type = 1;
    double w = f.weight(); chk("the small crate weighs " + Math.round(w) + " kg (30 kg crate + coin)", w > 40 && w < 60);
    p.vx = 40; chk("a ship at speed: refused", Salvage.order(S, p, f).contains("too fast")); p.vx = 0; p.vy = 0;
    String m = Salvage.order(S, p, f); chk("the order is taken: " + m, m.startsWith("The boat goes")); chk("a second boat cannot take the same piece's crane", Salvage.order(S, p, mid).contains("busy") || Salvage.order(S, p, mid).contains("Too heavy") || Salvage.order(S, p, mid).contains("No boat"));
    int crewBefore = q.crew.size(); boolean sawBoarded = false, sawOut = false, sawUnfold = false, sawCargo = false; double maxU = 0;
    int[] seen = new int[9];
    for (int i = 0; i < 60 * 200 && !S.salv.isEmpty(); i++) { q.update(1 / 60.0); Flotsam.step(S, 1 / 60.0); Salvage.step(S, 1 / 60.0); p.vx = 0; p.vy = 0;
      for (Salvage.Op o : S.salv) { seen[o.state]++; if (o.state == Salvage.OUT) sawOut = true; maxU = Math.max(maxU, o.u); if (o.cargo) sawCargo = true; if (o.state == Salvage.OUT && o.crew.size() > 0 && q.out.containsAll(o.crew)) sawBoarded = true; } }
    chk("the boom swung out (u " + maxU + ")", maxU >= 1); chk("the crew left the ship's list and rowed (" + seen[Salvage.OUT] + " ticks out)", sawBoarded && sawOut); chk("the cargo came aboard the boat", sawCargo);
    chk("the operation finished", S.salv.isEmpty()); chk("the loot reached the stores queue (gold 80)", S.lootGot.size() == 1 && S.lootGot.get(0).n == 80);
    chk("the crew are all back on the ship (" + q.crew.size() + " of " + crewBefore + ")", q.crew.size() == crewBefore && q.out.isEmpty());
    System.out.println("states seen (ticks): " + Arrays.toString(seen));
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
