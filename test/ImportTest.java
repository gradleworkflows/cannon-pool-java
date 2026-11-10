import cp.*; import cp.draw.*; import cp.app.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** ImportTest : files chosen or dropped are polled by the shipyard and imported into the gallery */
public class ImportTest {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Yard.SYNC_ANALYSIS = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    final String[][] q = { null }; final int[] got = { 0 }; final boolean[] asked = { false };
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); }
      public String[] takeImports() { String[] x = q[0]; q[0] = null; return x; } public int importPaths(Gallery g, String[] p) { got[0] = p.length; return 2; } public void chooseImport() { asked[0] = true; } };
    YIn in = new YIn(); Yard y = new Yard(h); Ui ui = new Ui(); y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame();
    q[0] = new String[] { "/x/a.json", "/x/b.json" }; y.in = in; y.update(0.016);
    boolean ok = y.galOpen && got[0] == 2 && y.galMsg.startsWith("Imported 2");
    System.out.println((ok ? "ok   " : "FAIL ") + "dropped files open the gallery and import: " + y.galMsg); System.out.println(ok ? "ALL OK" : "FAILED"); System.exit(ok ? 0 : 1);
  }
}
