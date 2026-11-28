import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** shipyard: Del removes masts too, Ctrl+C / Ctrl+V pastes a copy at the mouse.  YardCopyT */
public class YardCopyT {
  static Yard y; static YIn in = new YIn(); static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } System.out.println("ok   " + w); }
  static int n(String k) { return Js.L(y.d.get(k)).size(); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String st = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(st)); } };
    y = new Yard(h); frame(); frame();
    // mast: select, Del
    y.setTool("mast"); int m0 = n("masts"); must(m0 > 0, "ship has masts (" + m0 + ")"); in.mx = 600; in.my = 400; int gone = -1;
    for (int i = 0; i < m0 && gone < 0; i++) { y.selMast = i; in.edge.add(46); frame(); if (n("masts") == m0 - 1) gone = i; else System.out.println("   mast " + i + ": " + y.flashMsg); }
    must(gone >= 0, "Del removes a selected mast (mast " + gone + ")"); y.undo(); must(n("masts") == m0, "undo brings it back");
    // copy a mast, paste at the mouse
    y.selMast = 0; in.ctrl = true; in.edge.add((int) 'C'); frame(); double[] at = y.dtf(0, 0); in.mx = 500; in.my = 300; y.selMast = -1; in.edge.add((int) 'V'); frame(); in.ctrl = false;
    must(n("masts") == m0 + 1, "Ctrl+V pastes a mast (" + n("masts") + ")");
    double px = Js.n(Js.O(Js.L(y.d.get("masts")).get(n("masts") - 1)), "x", 0); double[] w = y.dinv(500, 300); System.out.println("pasted x " + px + " mouse design x " + w[0]);
    must(Math.abs(px - w[0]) < 1.5, "at the mouse");
    // block
    y.setTool("edit"); int b0 = n("blocks"); y.sel = b0 - 1; in.ctrl = true; in.edge.add((int) 'C'); frame(); double[][] bp = y.pts(0); double[] sc = y.dtf(bp[0][0], bp[0][1]); in.mx = sc[0]; in.my = sc[1]; in.edge.add((int) 'V'); frame(); in.ctrl = false;
    System.out.println("blocks " + b0 + " -> " + n("blocks") + " " + y.flashMsg);
    y.sel = n("blocks") - 1; in.edge.add(46); frame(); must(n("blocks") == b0, "Del removes the pasted block (" + n("blocks") + ")");
    int nb = n("blocks"); in.ctrl = true; in.edge.add((int) 'Z'); frame(); in.ctrl = false; must(n("blocks") != nb, "Ctrl+Z undoes (" + nb + " -> " + n("blocks") + ")");
    System.out.println("ALL OK");
  }
}
