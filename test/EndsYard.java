import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class EndsYard {
  static Yard y; static YIn in; static Ui ui = new Ui(); static int bad;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void click(double x, double yy) { mouse(x, yy, false); mouse(x, yy, true); mouse(x, yy, false); }
  static void chk(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) bad++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").child.get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame(); y.setTool("ends"); frame();
    double[] p1 = y.dtf(-200, -20), p2 = y.dtf(250, -20);
    click(p2[0], p2[1]); chk("first click sets the bow", y.d.get("bow") != null && y.d.get("stern") == null);
    click(p1[0], p1[1]); chk("second click sets the stern", y.d.get("stern") != null);
    Design dz = Design.parse(Js.str(y.d)); chk("the design reads them, bow right (fwdSign " + dz.fwdSign() + ")", dz.fwdSign() == 1 && dz.bow != null && dz.stern != null);
    in.ctrl = true; click(p2[0], p2[1]); in.ctrl = false; chk("Ctrl+click on a dot removes it", y.d.get("bow") == null);
    y.undo(); frame(); chk("undo brings it back", y.d.get("bow") != null);
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
