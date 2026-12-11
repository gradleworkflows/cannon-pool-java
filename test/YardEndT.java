import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import java.util.*;

/** drives the fort yard headless:  YardEndT out_prefix */
public class YardEndT {
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre; static String saved;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void click(double x, double yy) { mouse(x, yy, false); mouse(x, yy, true); mouse(x, yy, false); }
  static void drag(double x0, double y0, double x1, double y1) { mouse(x0, y0, false); mouse(x0, y0, true); for (int i = 1; i <= 8; i++) mouse(x0 + (x1 - x0) * i / 8, y0 + (y1 - y0) * i / 8, true); mouse(x1, y1, false); }
  static void check(String what, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fails++; }
  static void shot(String name) {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    try { javax.imageio.ImageIO.write(im, "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  static int n(String k) { return y.count(k); }
  public static void main(String[] a) throws Exception {
    pre = a[0]; Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true;
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) { saved = j; } public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Dsg.blankDesign(); } };
    in = new YIn(); y = new Yard(h); frame(); frame();
    y.addPreset("Hull"); y.addPreset("Hull"); frame(); y.fitView(); frame();
    y.setTool("ends"); y.endSel = 0; frame(); check("hull present", y.hullBox() != null);
    double cx = YardDraw.endCx(false); double[] hb0 = { y.endHalf(false, false, -20), y.endHalf(false, false, 22) };
    System.out.println("   default bow half-beams (top,keel): " + hb0[0] + " " + hb0[1]);
    check("default profile is mirrored", !y.endAsym(false));
    // open the bow view and drag the keel-side middle point outward
    y.zoom = 0.9; y.ox = 640 - cx * y.zoom; y.oy = 360 - YardDraw.OFF_Y * y.zoom; frame(); shot("1_bow");
    List<Object> pr = y.endProfile(false, false, false); double[] p2 = Js.pt(pr.get(2)); double[] sc = y.dtf(cx + p2[0], p2[1] + YardDraw.OFF_Y);
    drag(sc[0], sc[1], sc[0] + 60 * y.zoom, sc[1]); double[] p2b = Js.pt(y.endProfile(false, false, false).get(2)); check("dragging a hull point widens it: " + p2[0] + " -> " + p2b[0], p2b[0] > p2[0] + 30);
    check("the right side stored (mirrored by default)", !y.endAsym(false));
    y.undo(); check("undo restores", Js.pt(y.endProfile(false, false, false).get(2))[0] == p2[0]);
    // add a point on the outline between point 0 and 1
    double[] q0 = Js.pt(pr.get(0)), q1 = Js.pt(pr.get(1)); double[] mid = y.dtf(cx + (q0[0] + q1[0]) / 2, (q0[1] + q1[1]) / 2 + YardDraw.OFF_Y); int n0 = y.endProfile(false, false, false).size();
    click(mid[0], mid[1]); check("clicking the outline adds a point: " + n0 + " -> " + y.endProfile(false, false, false).size(), y.endProfile(false, false, false).size() == n0 + 1);
    // ctrl+click removes
    in.ctrl = true; double[] np = y.dtf(cx + Js.pt(y.endProfile(false, false, false).get(1))[0], Js.pt(y.endProfile(false, false, false).get(1))[1] + YardDraw.OFF_Y); click(np[0], np[1]); in.ctrl = false;
    check("ctrl+click removes it", y.endProfile(false, false, false).size() == n0);
    // asymmetric
    y.setEndSym(false, false); y.refresh(true); check("split into two sides", y.endAsym(false)); y.scaleEnd(false, 1.3); y.refresh(true); shot("2_scaled");
    y.copyEnd(false); y.refresh(true); check("copy to stern", y.endProfile(true, false, false).size() == y.endProfile(false, false, false).size());
    y.resetEnd(false); y.refresh(true); check("reset gives default again", !y.endAsym(false) && Math.abs(y.endHalf(false, false, -20) - hb0[0]) < 1);
    // the design reaches the engine
    y.scaleEnd(true, 1.5); y.refresh(true); Design dz = y.td; check("Design parses the cross-section", dz.sect[1][0] != null && dz.sect[1][0].length >= 3);
    shot("3_stern"); System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
