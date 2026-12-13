import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** DrownT: a man in the water is safe for the first minute; then each minute he may lose his strength (a few seconds of weakness, then he goes under) unless the boat reaches him */
public class DrownT {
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


    Crew w = q.crew.get(19); Crew.DROWN_SCALE = 3; List<Crew> all = new ArrayList<>(); for (int i = 0; i < 16; i++) { Crew cw = q.crew.get(i); cw.fall(S, p, 20 + 8 * i); all.add(cw); }
    int faded = 0, maxFade = 0; double t = 0; boolean early = false; double firstFade = -1;
    for (int i = 0; i < 60 * 75; i++) { t = i / 60.0; q.update(1 / 60.0); for (Iterator<Crew> it = S.swimmers.iterator(); it.hasNext(); ) { Crew cw = it.next(); if (!cw.swim(S, 1 / 60.0)) it.remove(); } p.vx = 0; p.vy = 0;
      int f = 0; for (Crew cw : all) if (cw.fade > 0 || cw.doom) f++; if (f > 0 && firstFade < 0) firstFade = t; if (t < 55 && f > 0) early = true; faded = Math.max(faded, f); }
    System.out.println("first one fading at " + firstFade + " s, " + faded + " of 16 weakened by 75 s");
    chk("nobody weakens in the first minute (" + (early ? "somebody did" : "none") + ")", !early); chk("after the minute some lose their strength (" + faded + ")", faded >= 3 && faded < 16 + 1 && firstFade > 59 && firstFade < 62);
    int gone = 0; for (Crew cw : all) if (cw.gone || cw.dead()) gone++; System.out.println("drowned by 75 s: " + gone); chk("the weakened go under a few seconds later (" + gone + ")", gone >= 3);
    // the same men would have lived if the boat had come: a fading man (not yet under) is taken in
    S.swimmers.clear(); Crew.DROWN_SCALE = 1; w.inWater = false; w.mode = Crew.M_STAND; w.fall(S, p, 40); for (int i = 0; i < 240; i++) { q.update(1 / 60.0); for (Iterator<Crew> it = S.swimmers.iterator(); it.hasNext(); ) { Crew cw = it.next(); if (!cw.swim(S, 1 / 60.0)) it.remove(); } }
    w.fade = Crew.FADE_T; chk("a man who is fading can still be rescued", Salvage.rescuable(S, p).contains(w)); w.doom = true; w.sinkT = 2; chk("a man going under cannot", !Salvage.rescuable(S, p).contains(w));
    chk("the chance is higher for the weak, wounded and cold", Roster.drownPerMinute(0.1, 0.3, 0.5) > Roster.drownPerMinute(0.9, 1, 0) * 3 && Roster.drownPerMinute(0.5, 0.2, 0) > Roster.drownPerMinute(0.5, 1, 0));
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
