package cp.yard;
import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** OrphanTest: a ship with cannons of a forge design that no longer exists must not crash the shipyard or a battle */
public class OrphanTest {
  static int fails; static void check(String m, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Forge.Gun g = Forge.add(Forge.template(0)); int slot = g.slot;
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery gg) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    YIn in = new YIn(); Ui ui = new Ui(); Yard y = new Yard(h); y.in = in; y.update(0.016); ui.clear(); y.draw(ui);
    List<Object> M = Js.L(y.d.get("mounts")); int n0 = M.size(); Map<String, Object> m = Js.O(Js.clone(M.get(0))); m.put("type", (double) slot); m.put("x", 9999.0); M.add(m); y.refresh(true);
    check("a forged cannon can be on the ship while its design exists: " + y.td.mounts.size(), y.td.mounts.size() == n0 + 1 || y.td.mounts.size() == n0);
    Forge.GUNS.remove(g); Data.CANNONS[slot] = null; y.refresh(true); y.update(0.016); ui.clear(); y.draw(ui);
    check("after the design is deleted the ship loses that cannon and the yard still draws: " + Js.L(y.d.get("mounts")).size() + " mounts", Js.L(y.d.get("mounts")).size() <= n0);
    Map<String, Object> bad = Js.O(Js.parse(starter)); List<Object> BM = Js.L(bad.get("mounts")); Map<String, Object> bm = Js.O(Js.clone(BM.get(0))); bm.put("type", (double) slot); BM.add(bm); Design dz = Design.parse(Js.str(bad));
    check("a design with an unknown cannon type parses without it: " + dz.mounts.size() + " of " + BM.size(), dz.mounts.size() == BM.size() - 1);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); System.exit(fails);
  }
}
