package cp.app;
import com.badlogic.gdx.Gdx; import com.badlogic.gdx.files.*; import com.badlogic.gdx.utils.*; import cp.*; import cp.yard.*; import java.io.File; import java.nio.file.*; import java.util.*;
/** each ship is saved in its own file; a ship absent from memory keeps its file; only an explicit delete removes it */
public class SaveTest {
  static int fails; static void check(String m, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  public static void main(String[] a) throws Exception {
    final File home = java.nio.file.Files.createTempDirectory("cphome").toFile();
    Gdx.files = (com.badlogic.gdx.Files) java.lang.reflect.Proxy.newProxyInstance(SaveTest.class.getClassLoader(), new Class[] { com.badlogic.gdx.Files.class }, (p, m, args) -> m.getName().equals("external") ? new FileHandle(new File(home, (String) args[0])) : m.getName().equals("absolute") ? new FileHandle(new File((String) args[0])) : null);
    CannonPoolApp app = new CannonPoolApp(); Yard.Host h = app.yardHost;
    JsonValue r = new JsonReader().parse(new String(java.nio.file.Files.readAllBytes(Paths.get("res/ships.json")))); String st = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Gallery g = new Gallery(); String body = "{\"ships\":[{\"name\":\"Alpha\",\"design\":" + st + ",\"saved\":10},{\"name\":\"Beta Ship\",\"design\":" + st + ",\"saved\":20}]}";
    g.addText(body, "x.json"); check("two ships in memory", g.ships.size() == 2);
    h.saveGallery(g.toJson());
    File dir = new File(home, "CannonPool/ships"); String[] fs = dir.list((d, n) -> n.endsWith(".json")); check("one file per ship: " + Arrays.toString(fs), fs != null && fs.length == 2);
    // a ship that is gone from memory keeps its file
    g.ships.remove(1); h.saveGallery(g.toJson()); fs = dir.list((d, n) -> n.endsWith(".json")); check("a ship missing from memory is NOT erased", fs.length == 2);
    // explicit delete
    g.remove(g.ships.get(0)); h.saveGallery(g.toJson()); fs = dir.list((d, n) -> n.endsWith(".json") && !n.startsWith("_")); check("deleting removes only that ship's file: " + Arrays.toString(fs), fs.length == 1 && fs[0].startsWith("beta_ship"));
    check("the deleted list is kept", new File(dir, "_deleted.json").exists());
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
