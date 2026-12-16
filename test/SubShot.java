import cp.*; import cp.draw.*; import cp.app.Ui; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;

/** renders every page of the sail wiki and checks the buttons:  SubShot out_prefix */
public class SubShot {
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void click(double x, double yy) { mouse(x, yy, false); mouse(x, yy, true); mouse(x, yy, false); }
  static void check(String what, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fails++; }
  static void shot(String name) {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null);
    java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    try { javax.imageio.ImageIO.write(im, "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  public static void main(String[] a) throws Exception {
    pre = a[0]; Art.load("res/art"); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    final String starter = r.get("ships").child.get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() {
      public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    Map<String, Object> st = Js.O(Js.parse(starter));
    if (System.getProperty("gun") != null) for (Object o : (List<Object>) st.get("mounts")) Js.O(o).put("type", Double.parseDouble(System.getProperty("gun")));
    List<Object> bl = (List<Object>) st.get("bands"); String mode = System.getProperty("mode", "sub");
    if (mode.equals("sub")) {
      Map<String, Object> b0 = Js.O(bl.get(0)); b0.put("pk", Double.parseDouble(System.getProperty("pk", "1"))); b0.put("pf", 1.0); b0.put("pw", 2.0); Map<String, Object> b3 = Js.O(bl.get(3)); b3.put("pk", Double.parseDouble(System.getProperty("pk3", "2"))); b0.put("pst", Double.parseDouble(System.getProperty("pst", "0"))); b3.put("pst", Double.parseDouble(System.getProperty("pst3", "2"))); b3.put("pwd", 2.0); b0.put("vt", 1.0); b0.put("vn", Double.parseDouble(System.getProperty("vn", "1"))); b0.put("vs", 27.0); b0.put("vp", 13.0); b0.put("vh", 34.0); b3.put("vt", 2.0); b0.put("vst", Double.parseDouble(System.getProperty("vst0", "0"))); b0.put("vwd", 1.0); b3.put("vst", Double.parseDouble(System.getProperty("vst3", "0"))); b3.put("vs", 60.0); b3.put("vh", 36.0); ((Map<String, Object>) Js.O(bl.get(4))).put("vt", 3.0); Js.O(bl.get(4)).put("vs", 1.0); Js.O(bl.get(4)).put("vl", Double.parseDouble(System.getProperty("vl", "0"))); Js.O(bl.get(4)).put("vw", Double.parseDouble(System.getProperty("lvw", "3"))); Js.O(bl.get(4)).put("vp", Double.parseDouble(System.getProperty("lvp", "130"))); Js.O(bl.get(4)).put("vh", 60.0); if (System.getProperty("nopf") != null) b0.remove("pf");
      if (System.getProperty("bend") != null) { List<Object> pp = (List<Object>) b0.get("pts"); ((List<Object>) pp.get(2)).set(1, 25.0); }
      Map<String, Object> s1 = Js.O(bl.get(1)), s2 = Js.O(bl.get(2)); for (Map<String, Object> q : List.of(s1, s2)) { q.remove("pts"); q.remove("x0"); q.remove("x1"); q.put("par", 0.0); }
      s1.put("ps", -1.0); s1.put("pg", 6.0); s2.put("ps", 1.0); s2.put("pg", 0.0);
      LinkedHashMap<String, Object> s3 = new LinkedHashMap<>(); s3.put("y", 0.0); s3.put("t", 5.0); s3.put("c", 3.0); s3.put("dc", 1.0); s3.put("par", 1.0); s3.put("ps", -1.0); s3.put("pg", 2.0); bl.add(s3);
    }
    if (System.getProperty("fp") != null) { List<Object> pl = (List<Object>) st.get("paint"); if (pl == null) { pl = new ArrayList<>(); st.put("paint", pl); }
      LinkedHashMap<String, Object> fp = new LinkedHashMap<>(); fp.put("pts", Js.parse("[[0,0],[1,0],[1,1]]")); fp.put("mat", "oak"); fp.put("z", 1.0); fp.put("fb", Double.parseDouble(System.getProperty("fp"))); fp.put("fs", Double.parseDouble(System.getProperty("fs", "-1"))); fp.put("fo", Double.parseDouble(System.getProperty("fo", "2"))); if (System.getProperty("fh") != null) fp.put("fh", Double.parseDouble(System.getProperty("fh"))); fp.put("tint", Js.parse("[200,40,40]")); pl.add(fp); }
    if (System.getProperty("gun") != null) for (Object o : (List<Object>) st.get("mounts")) Js.O(o).put("type", Double.parseDouble(System.getProperty("gun")));
    final String studJson = Js.str(st); System.out.println("square masts with studs ");
    h = new Yard.Host() {
      public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {}
      public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(studJson)); } };
    in = new YIn(); y = new Yard(h); frame(); frame(); frame(); if (System.getProperty("rat") != null) { for (int i = 0; i < y.masts().size(); i++) y.autoShrouds(i); if (System.getProperty("fe") != null) for (Object o : y.list("ropes")) { Map<String,Object> rq = Js.O(o); if (!"rat".equals(rq.get("t"))) rq.put("fe", Double.parseDouble(System.getProperty("fe"))); } y.refresh(true); for (Object o : y.list("ropes")) { Map<String,Object> rq = Js.O(o); System.out.println("rope " + rq.get("t") + " a=" + rq.get("a") + " b=" + rq.get("b") + " w=" + rq.get("w") + " ts=" + rq.get("ts")); } frame(); frame(); }
    if (System.getProperty("foc") != null) { for (Object o : y.list("ropes")) { Map<String,Object> rq = Js.O(o); if ("shroud".equals(rq.get("t"))) { List<Object> bb = (List<Object>) rq.get("b"); double zz = Double.parseDouble(System.getProperty("zm", "3")); System.setProperty("ox", "" + (Double.parseDouble(System.getProperty("fox", "700")) - zz * ((Number) bb.get(0)).doubleValue())); System.setProperty("oy", "" + (Double.parseDouble(System.getProperty("foy", "380")) - zz * ((Number) bb.get(1)).doubleValue())); break; } } } y.zoom = Double.parseDouble(System.getProperty("zm", "0.9")); y.ox = Double.parseDouble(System.getProperty("ox", "-35")); y.oy = Double.parseDouble(System.getProperty("oy", "-18")); frame(); shot("yard");
    if (System.getProperty("dragrib") != null) { y.setTool("bands"); y.band = 0; frame(); frame(); double[] q = Arrays.stream(System.getProperty("dragrib").split(",")).mapToDouble(Double::parseDouble).toArray(); mouse(q[0], q[1], false); mouse(q[0], q[1], true); mouse(q[0] + q[2] / 2, q[1], true); mouse(q[0] + q[2], q[1], true); mouse(q[0] + q[2], q[1], false); frame(); shot("drag"); System.out.println("done drag"); return; }
    y.setTool("paint"); y.pwl = true; frame(); frame(); click(Double.parseDouble(System.getProperty("cx", "600")), Double.parseDouble(System.getProperty("cy", "540"))); frame(); frame(); shot("wl"); check("waterline made", y.count("paint") > 59);
    System.out.println("fails " + fails);
  }
}
