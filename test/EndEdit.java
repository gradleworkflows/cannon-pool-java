import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** EndEdit: drag a mast in the bow view and check its z */
public class EndEdit {
  static Yard y; static YIn in; static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String st = r.get("ships").child.get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(st)); } };
    in = new YIn(); y = new Yard(h); frame(); frame();
    y.zoom = 0.22; y.ox = 640 - YardDraw.endCx(false) * 0.22; y.oy = 380 - YardDraw.OFF_Y * 0.22; frame();
    Map<String, Object> k = y.item("masts", 0); double x0 = Js.n(k, "x", 0), top = Js.n(k, "y", 0) - Js.n(k, "h", 0) / 2;
    double[] s = y.dtf(YardDraw.endCx(false) + Js.n(k, "z", 0), top + YardDraw.OFF_Y); System.out.println("z before " + Js.n(k, "z", 0) + " x " + x0 + " at " + s[0] + "," + s[1]);
    mouse(s[0], s[1], false); mouse(s[0], s[1], true); mouse(s[0] + 20, s[1], true); System.out.println("mid z " + Js.n(y.item("masts", 0), "z", 0)); mouse(s[0] + 20, s[1], false);
    System.out.println("flash=" + y.flashMsg + " tool=" + y.tool); k = y.item("masts", 0); System.out.println("z after " + Js.n(k, "z", 0) + " x " + Js.n(k, "x", 0) + " (expect z>0, x same)");
    y.undo(); k = y.item("masts", 0); System.out.println("after undo z " + Js.n(k, "z", 0));
  }
}
