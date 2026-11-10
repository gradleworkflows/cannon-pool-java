import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class IntZoom {
  public static void main(String[] a) throws Exception {
    IntShot.pre = a[0]; Art.load("res/art"); Yard.SYNC_ANALYSIS = true; int idx = Integer.parseInt(a[1]);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String st = r.get("ships").get(idx).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(st)); } };
    IntShot.in = new YIn(); IntShot.y = new Yard(h); IntShot.frame(); Yard y = IntShot.y; Quarters.auto(y.d); y.refresh(false); y.interiorOn(); IntShot.frame();
    List<Object> beds = Js.L(y.d.get("beds")); Map<String, Object> b = Js.O(beds.get(Integer.parseInt(a[2])));
    y.zoom = Double.parseDouble(a[3]); y.ox = 640 - Js.n(b, "x", 0) * y.zoom; y.oy = 380 - (Js.n(b, "y", 0) - 30) * y.zoom; IntShot.frame(); IntShot.frame(); IntShot.shot("zoom");
  }
}
