import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import java.util.*;

/** drives the fort yard headless:  YardEnd2T out_prefix */
public class YardEnd2T {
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
  static java.util.List<double[][]> hpl(Yard y) { java.util.List<double[][]> r = new java.util.ArrayList<>(); for (cp.Block b : y.td.blocks) r.add(b.pts); return r; }
  public static Map<String, Object> galleon() throws Exception { com.badlogic.gdx.utils.JsonValue sa = new com.badlogic.gdx.utils.JsonReader().parse(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("res/ships.json")), "UTF-8")).get("ships"); return Js.O(Js.parse(sa.get(0).get("design").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json))); }
  public static void main(String[] a) throws Exception {
    pre = a[0]; Art.load("res/art"); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; final Map<String, Object> g0 = galleon();
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) { saved = j; } public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return g0; } };
    in = new YIn(); y = new Yard(h); frame(); frame(); y.sync(); y.setTool("ends"); frame();
    for (int i = 0; i < y.count("rails"); i++) { Map<String, Object> r = y.item("rails", i); double xm = (Js.n(r, "x0", 0) + Js.n(r, "x1", 0)) / 2; double[] t = y.topAt(xm); System.out.println("RAIL " + i + " x " + Js.n(r, "x0", 0) + ".." + Js.n(r, "x1", 0) + " h " + Js.n(r, "h", 0) + " top " + (t == null ? null : t[0]) + " zwB " + y.railZwPub(i, false)); }
    for (double[] s0 : y.hullStations()) System.out.println("ST x " + Math.round(s0[0]) + " y " + Math.round(s0[1]) + ".." + Math.round(s0[2]));

    for (int e = 0; e < 2; e++) { double cx = YardDraw.endCx(e == 1); y.zoom = 0.8; y.ox = 640 - cx * y.zoom; y.oy = 330 - YardDraw.OFF_Y * y.zoom; frame(); shot("e" + e); }
    int sti = -1; for (int i = 0; i < y.td.blocks.size(); i++) if (y.td.blocks.get(i).st) sti = i; check("ship has a castle block", sti >= 0);
    double w0 = y.blockZw(sti, true); System.out.println("   castle default half-width " + w0 + ", handles " + y.endHandles(true).size());
    // drag the castle's right handle (stern view) wider
    double cx = YardDraw.endCx(true); double[] hd = null; for (double[] hh : y.endHandles(true)) if (hh[0] == 0 && hh[1] == sti && hh[2] > 0) hd = hh; double[] sc = y.dtf(cx + hd[3], hd[4] + YardDraw.OFF_Y);
    mouse(sc[0], sc[1], false); mouse(sc[0], sc[1], true); System.out.println("   drag type " + (y.drag == null ? null : y.drag.type) + " at " + sc[0] + "," + sc[1] + " flash " + y.flashMsg); mouse(sc[0] + 30 * y.zoom, sc[1], true); System.out.println("   mid zw " + y.item("blocks", sti).get("zw") + " drag " + (y.drag == null ? null : y.drag.type) + " mx " + in.mx + " down " + in.down); mouse(sc[0] + 30 * y.zoom, sc[1], false); double w1 = 0; int wi = -1; for (int i = 0; i < y.td.blocks.size(); i++) if (y.td.blocks.get(i).st && y.td.blocks.get(i).zw > 0) { wi = i; w1 = y.td.blocks.get(i).zw; } check("a castle width was dragged: block " + wi + " zw " + w1, wi >= 0 && w1 > 0);
    // chaser at the stern
    y.setTool("mount"); frame(); int m0 = y.count("mounts"); double[] cp = y.dtf(cx, hd[4] + YardDraw.OFF_Y); click(cp[0], cp[1]); check("stern chaser placed: mounts " + m0 + " -> " + y.count("mounts"), y.count("mounts") == m0 + 1);
    Map<String, Object> mm = y.item("mounts", y.count("mounts") - 1); check("flagged as a stern chaser", Js.n(mm, "ch", 0) == 2); check("Design parses ch", y.td.mounts.get(y.td.mounts.size() - 1).ch == 2);
    // face paint
    y.setTool("ends"); int p0 = y.count("endPaint"); LinkedHashMap<String, Object> q = new LinkedHashMap<>(); q.put("e", 1.0); q.put("x0", -30.0); q.put("x1", 30.0); q.put("y0", hd[4] - 10); q.put("y1", hd[4] + 10); q.put("mat", "oak"); y.list("endPaint").add(q); y.refresh(true); check("face paint parsed", y.td.endPaint.size() == p0 + 1);
    frame(); shot("e1b"); y.zoom = 0.8; y.ox = 640 - YardDraw.endCx(false) * y.zoom; frame(); shot("e0b");
    { y.zoom = 0.11; y.ox = 640; y.oy = 300 - Plans.boxCy(0) * y.zoom - 0; frame(); System.out.println("PLAN slices " + Plans.slices(y).size() + " needed " + Plans.needed(y) + " extra " + Plans.extraCount(y)); shot("plans"); }
    { java.util.List<Plans.Sl> sl = Plans.slices(y); Plans.Sl dk = null; for (Plans.Sl s0 : sl) if (s0.deck && s0.name.equals("DECK 3")) dk = s0; double cy = Plans.boxCy(dk.box); java.util.List<Object> pl = Plans.plan(y, dk); double[] p3 = Js.pt(pl.get(4)); double[] sc2 = y.dtf(p3[0], cy - p3[1]);
      drag(sc2[0], sc2[1], sc2[0], sc2[1] - 40 * y.zoom); java.util.List<Object> pl2 = Plans.plan(y, Plans.slices(y).get(dk.box)); double[] p3b = Js.pt(pl2.get(4)); check("deck plan point dragged: hb " + p3[1] + " -> " + p3b[1], p3b[1] > p3[1] + 20);
      check("stored in the deck and parsed", y.td.decks.size() > 0 && java.util.Arrays.stream(y.td.decks.toArray(new Design.Deck[0])).anyMatch(k -> k.plan != null)); }
    { y.d.put("planCustom", Boolean.TRUE); y.refresh(true); int c0 = y.count("cuts"); Plans.addCut(y); check("a cut line is added: " + c0 + " -> " + y.count("cuts"), y.count("cuts") == c0 + 1); y.setTool("ends"); y.zoom = 0.5; y.ox = 640; y.oy = 300; frame();
      double cy0 = Js.n(y.item("cuts", 0), "y", 0); double[] sp = y.dtf(0, cy0); drag(sp[0], sp[1], sp[0], sp[1] - 30 * y.zoom); double cy1 = Js.n(y.item("cuts", 0), "y", 0); check("the cut line moves: " + cy0 + " -> " + cy1, cy1 < cy0 - 15);
      check("it becomes a plan slice", Plans.slices(y).stream().anyMatch(s0 -> s0.custom)); check("Design has it too", y.count("cuts") == 1); frame(); shot("cuts"); }
    { java.util.List<double[][]> sq = new java.util.ArrayList<>(); sq.add(new double[][] { { 0, 0 }, { 100, 0 }, { 100, 100 }, { 0, 100 } }); double[][] half = { { 50, 20 }, { 150, 20 }, { 150, 80 }, { 50, 80 } };
      check("clip keeps only the part on the hull: outside area " + Geo.outsideArea(half, sq), Math.abs(Geo.outsideArea(half, sq) - 3000) < 1); check("fully inside paint is unchanged", Geo.outsideArea(new double[][] { { 10, 10 }, { 20, 10 }, { 20, 20 } }, sq) < 0.5);
      for (int pi : y.paintOut()) { double[][] pp = y.td.paint.get(pi).pts; double cx0 = 0, cy0 = 0; for (double[] qq : pp) { cx0 += qq[0]; cy0 += qq[1]; } System.out.println("   PO " + pi + " at " + Math.round(cx0 / pp.length) + "," + Math.round(cy0 / pp.length) + " area " + Math.round(Math.abs(Geo.polyArea(pp))) + " outside " + Math.round(Geo.outsideArea(pp, hpl(y)))); }
      System.out.println("   galleon paint blocks sticking out: " + y.paintOut().size() + " of " + y.td.paint.size()); y.zoom = 0.5; y.ox = 640; y.oy = 300; frame(); shot("paint"); }
    y.undo(); y.undo(); System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
}
