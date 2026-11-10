import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** random clicks, drags, keys and panel presses on every tool; the design must stay legal and nothing may throw:  YardMonkey [steps] [seed] */
public class YardMonkey {
  static Yard y; static YIn in = new YIn(); static Ui ui = new Ui();
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  public static void main(String[] a) throws Exception {
    int steps = a.length > 0 ? Integer.parseInt(a[0]) : 2000; long seed = a.length > 1 ? Long.parseLong(a[1]) : 1;
    Art.load("res/art"); Rng.seedM32(5); Random rnd = new Random(seed);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final ArrayList<String> starters = new ArrayList<>(); for (JsonValue sj = r.get("ships").child; sj != null; sj = sj.next) starters.add(sj.get("design").toJson(JsonWriter.OutputType.json));
    final int[] which = { 0 };
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starters.get(which[0]))); } };
    String[] tools = { "view", "edit", "addv", "delv", "struct", "batt", "paint", "rail", "mount", "bands", "win", "mast", "sprit", "air", "rope", "mast", "rope", "multi", "multi", "multi" };
    int bad = 0, thrown = 0, frames = 0, changed = 0; String prevSnap = ""; String lastAct = "";
    for (int round = 0; round < 3; round++) {
      which[0] = round % starters.size(); y = new Yard(h); frame(); frame();
      for (int s = 0; s < steps / 3; s++) {
        try {
          int k = rnd.nextInt(10); String t = tools[rnd.nextInt(tools.length)];
          if (k == 0) { y.setTool(t); lastAct = "tool " + t; }
          else if (k <= 3) { double[] p = y.dtf(-300 + rnd.nextDouble() * 700, -150 + rnd.nextDouble() * 400); lastAct = "click " + y.tool + " " + (int) p[0] + "," + (int) p[1] + (rnd.nextInt(5) == 0 ? " shift" : ""); in.shift = lastAct.endsWith("shift"); in.ctrl = rnd.nextInt(12) == 0; mouse(p[0], p[1], false); mouse(p[0], p[1], true); mouse(p[0], p[1], false); in.shift = in.ctrl = false; }
          else if (k <= 6) { double[] p = y.dtf(-300 + rnd.nextDouble() * 700, -150 + rnd.nextDouble() * 400), q = { p[0] + rnd.nextGaussian() * 60, p[1] + rnd.nextGaussian() * 40 }; lastAct = "drag " + y.tool + " " + (int) p[0] + "," + (int) p[1] + " -> " + (int) q[0] + "," + (int) q[1]; mouse(p[0], p[1], false); mouse(p[0], p[1], true); for (int i = 1; i <= 5; i++) mouse(p[0] + (q[0] - p[0]) * i / 5, p[1] + (q[1] - p[1]) * i / 5, true); mouse(q[0], q[1], false); }
          else if (k == 7) { double px = rnd.nextBoolean() ? 20 + rnd.nextDouble() * 170 : 1045 + rnd.nextDouble() * 220, py = 20 + rnd.nextDouble() * 680; if (px > 1000 && rnd.nextInt(3) > 0) px = 30 + rnd.nextDouble() * 160; lastAct = "panel click " + (int) px + "," + (int) py + " tool " + y.tool; if (px > 1000) px = Math.min(px, 1200); mouse(px, py, false); mouse(px, py, true); mouse(px, py, false); }
          else if (k == 8) { char c = "UDHMDM".charAt(rnd.nextInt(6)); if (rnd.nextInt(4) == 0) c = (char) 46; lastAct = "key " + (int) c; in.edge.add((int) c); frame(); }
          else if (k == 9 && rnd.nextInt(4) == 0) { double[] p = y.dtf(-300 + rnd.nextDouble() * 700, -150 + rnd.nextDouble() * 400); in.mx = p[0]; in.my = p[1]; in.rpressed = true; frame(); in.rpressed = false; lastAct = "right-click"; if (cp.yard.Yui.menu != null) { double[] q = { cp.yard.Yui.menu.x + 40 + rnd.nextInt(150), cp.yard.Yui.menu.y + 10 + rnd.nextInt(380) }; lastAct = "right-click then click menu " + (int) q[0] + "," + (int) q[1]; mouse(q[0], q[1], false); mouse(q[0], q[1], true); mouse(q[0], q[1], false); } }
          else if (k == 9 && rnd.nextInt(3) == 0) { int w = rnd.nextInt(5); lastAct = "multi-op " + w; if (w == 0) y.msSelectAll(); else if (w == 1) y.flipSelected("h"); else if (w == 2) y.flipSelected("v"); else if (w == 3) y.msNudge(rnd.nextInt(5) - 2, rnd.nextInt(5) - 2); else y.msDelete(); }
          else { in.mx = 100; in.my = 300; in.wheel = rnd.nextBoolean() ? 100 : -100; lastAct = "wheel"; frame(); }
          frames++; { String sn = y.snap(); if (!sn.equals(prevSnap)) changed++; prevSnap = sn; }
          Map<String, Object> d = y.d; Design td = Design.parse(Js.str(d)); Dsg.Problems p = Dsg.problems(d, td);
          boolean ok = Dsg.validDesign(d) && !p.folded && !p.overlap && !p.disconnected && !p.empty;
          if (!ok) { bad++; if (bad <= 5) System.out.println("BAD after '" + lastAct + "': valid=" + Dsg.validDesign(d) + " folded=" + p.folded + " overlap=" + p.overlap + " disc=" + p.disconnected + " empty=" + p.empty); y.undo(); }
        } catch (Throwable e) { thrown++; if (thrown <= 5) { System.out.println("THROWN after '" + lastAct + "': " + e); StackTraceElement[] st = e.getStackTrace(); for (int i = 0; i < Math.min(6, st.length); i++) System.out.println("    " + st[i]); } y.settleDrag(); in.down = false; }
      }
    }
    System.out.println("steps=" + frames + " illegal-states=" + bad + " exceptions=" + thrown + " design-changes=" + changed);
    System.exit(bad == 0 && thrown == 0 ? 0 : 1);
  }
}
