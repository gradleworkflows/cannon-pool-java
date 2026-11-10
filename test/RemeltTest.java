import cp.*; import cp.draw.*; import cp.yard.*; import cp.app.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** RemeltTest : stock makes casting cheaper, cast guns melt into metal, erasing a cast design melts its copies */
public class RemeltTest {
  static int fails = 0; static void check(String w, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + w); if (!ok) fails++; }
  static Yard y; static YIn in; static Ui ui = new Ui(); static int[] stock = new int[40];
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean d) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = d && !was; in.released = !d && was; in.down = d; frame(); }
  static void click(double x, double yy) { mouse(x, yy, false); mouse(x, yy, true); mouse(x, yy, false); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster R = Roster.R; R.newGame(); Shop.INFINITE = false;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); }
      public int cannonStock(int s) { return stock[s]; } public void takeCannons(int s, int n) { stock[s] -= n; } };
    in = new YIn(); y = new Yard(h); frame(); frame(); y.forgeOn(); frame();
    Forge.Gun g = Forge.add(Forge.template(0)); frame(); click(100, 100); frame(); Forge.Stats s = Forge.stats(g); String mid = g.metal;
    R.gold = 100000; R.metal.clear(); double[] n0 = Forge.need(g, 2);
    R.addMetal(mid, s.units * 2); double[] n1 = Forge.need(g, 2);
    check(String.format("with stock casting is cheaper: %.0f gold -> %.0f", n0[1], n1[1]), n1[1] < n0[1] - 1 && n1[2] == 0 && Math.abs(n1[3] - s.units * 2) < 1e-6);
    double g0 = R.gold; String err = R.cast(g, 2); check("cast uses the stock up, pays only labour: " + err, err.isEmpty() && R.metalOf(mid) < 1e-6 && Math.abs(g0 - R.gold - s.labour * 2) < 1e-6);
    R.forgeQ.clear(); R.metal.clear(); g0 = R.gold; err = R.cast(g, 1); check("without stock it buys the metal with gold", err.isEmpty() && Math.abs(g0 - R.gold - Forge.need(g, 1)[1]) < 1e-6 && R.gold < g0 - s.labour);
    R.forgeQ.clear(); stock[g.slot] = 5; g.made = 5; g.locked = true; R.metal.clear();
    double each = Forge.melt(g); check(String.format("a gun melts into %.1f quintals (90%% of %.1f)", each, s.units), Math.abs(each - s.units * 0.9) < 1e-9);
    R.melt(g, 2); stock[g.slot] -= 2; check("melting adds metal", Math.abs(R.metalOf(mid) - each * 2) < 1e-6);
    // the screen buttons
    frame(); int found = 0; for (Ui.Text t : ui.texts) if (t.s.contains("ERASE")||t.s.contains("DELETE")||t.s.contains("Not cast")||t.s.contains("MELT")) System.out.println("  text: " + t.s);
    for (Ui.Text t : ui.texts) if (t.s.startsWith("MELT ALL")) found++; check("the forge screen shows MELT buttons for a cast design", found >= 1);
    { double[] p = null; for (Ui.Text t : ui.texts) if (t.s.startsWith("MELT ALL")) p = new double[] { t.x, t.y + 4 }; if (p != null) click(p[0], p[1]); }
    check("MELT ALL empties the warehouse and fills the hold: stock " + stock[g.slot], stock[g.slot] == 0 && Math.abs(R.metalOf(mid) - each * 5) < 1e-6);
    // erase
    stock[g.slot] = 3; R.ready.put(g.slot, 2); Forge.Job j = new Forge.Job(); j.slot = g.slot; j.n = 1; j.total = j.days = 5; R.forgeQ.add(j); R.metal.clear(); int slot = g.slot;
    double want = each * 3 + each * 2 + s.units;
    { frame(); double[] p = null; for (Ui.Text t : ui.texts) if (t.s.startsWith("ERASE")) p = new double[] { t.x, t.y + 4 }; if (p != null) { click(p[0], p[1]); click(p[0], p[1]); } }
    check("ERASE asks twice, then removes the design: " + Forge.GUNS.size(), Forge.byId(g.id) == null && Data.CANNONS[slot] == null);
    check(String.format("erase melts warehouse, ready guns and the queued job (%.0f of %.0f)", R.metalOf(mid), want), stock[slot] == 0 && R.forgeQ.isEmpty() && R.ready.get(slot) == null && Math.abs(R.metalOf(mid) - want) < 1e-6);
    for (int i = 0; i < 3; i++) frame(); System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); System.exit(fails);
  }
}
