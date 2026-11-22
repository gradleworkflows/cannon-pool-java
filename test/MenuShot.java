import cp.*; import cp.app.*; import cp.yard.YIn;  import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.Input; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.nio.file.*; import java.util.*;
/** lobby screens: screenshots, click simulation, settings round trip, a duel with a yard-made ship. MenuShot outPrefix */
public class MenuShot {
  static List<String> names = new ArrayList<>(Arrays.asList("Shipyard (current ship)", "Brig", "Sloop", "Frigate"));
  static String act = ""; static String thumb;
  static Inventory invt = new Inventory();
  static Menus.Host host = new Menus.Host() {
    public Inventory inventory() { return invt; } public int holdCap(int i) { return 400; }
    public List<String> shipNames() { return names; } public String thumbKey(int i) { return i < 6 ? thumb : null; } public void fleet(java.util.List<Integer> a, java.util.List<Integer> b, int you, double mid, double gap) { act = "fleet " + a + " " + b + " you" + you + " mid" + (int) mid + " gap" + (int) gap; } public void duel(int m, int f, double d) { act = "duel " + m + " " + f + " " + (int) d; } public void endless(int m) { act = "endless " + m; }
    public void campaign(boolean f) {} public boolean hasCampaign() { return false; } public void campaignSail() { act = "sail"; } public void shipyard() { act = "yard"; } public void reload() { act = "reload"; } public void quit() { act = "quit"; } public void settingsChanged() { act += "+chg"; } public String note() { return "3 saved ship(s) from 1 file(s)"; } public int crewCap() { return 16; } };
  static void shot(Menus m, String out, double mx, double my, boolean down, boolean pressed, double wheel, int key) throws Exception {
    Ui ui = new Ui(); m.frame(ui, mx, my, down, pressed, wheel, key);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    if (out != null) javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
  static String starterJson() throws Exception { return new com.badlogic.gdx.utils.JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))).get("ships").child.get("design").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json); }
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); String p = a[0]; Settings st = new Settings(); Menus m = new Menus(st, host);
    shot(m, p + "_main.png", 0, 0, false, false, 0, -1);
    shot(m, p + "_pressed.png", 640, 355, true, false, 0, -1); shot(m, null, 640, 355, true, false, 0, -1); shot(m, p + "_pressed.png", 640, 355, true, false, 0, -1); shot(m, null, 640, 413, false, false, 0, -1); shot(m, null, 640, 413, false, false, 0, -1); shot(m, null, 640, 413, false, false, 0, -1); shot(m, p + "_hover.png", 640, 413, false, false, 0, -1);
    { m.go(Menus.Screen.PORT); shot(m, null, 0, 0, false, false, 0, -1); must(m.screen == Menus.Screen.PORT, "the port opens (from the chart in the game)"); m.portScr.dtOverride = 0.0; shot(m, null, 0, 0, false, false, 0, -1);
      m.portScr.capX = 1470; shot(m, null, 0, 0, false, false, 0, -1); shot(m, null, 0, 0, false, false, 0, Input.Keys.E); must(m.screen == Menus.Screen.SHOP, "door E -> SHOP, got " + m.screen);
      shot(m, null, 0, 0, false, false, 0, Input.Keys.ESCAPE); must(m.screen == Menus.Screen.PORT, "Esc in the shop returns to the port"); shot(m, null, 0, 0, false, false, 0, Input.Keys.ESCAPE); must(m.screen == Menus.Screen.MAIN, "Esc in the port returns to the menu"); }
    shot(m, null, 640, 212, true, true, 0, -1); must(m.screen == Menus.Screen.MODE, "Play button -> MODE"); shot(m, p + "_mode.png", 0, 0, false, false, 0, -1); shot(m, null, 640, 422, true, true, 0, -1); must(m.screen == Menus.Screen.PLAY, "Sandbox -> PLAY");
    // a real snapshot from the shipyard
    { Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { try { return Js.O(Js.parse(starterJson())); } catch (Exception e) { throw new RuntimeException(e); } } };
      Yard y = new Yard(h); YIn yi = new YIn(); y.in = yi; y.setDesign(Js.O(Js.parse(starterJson()))); y.refresh(false); y.fitView(); y.update(0.016); y.draw(new Ui()); String b64 = y.snapshot(); must(b64 != null && b64.length() > 1000, "snapshot made (" + (b64 == null ? 0 : b64.length()) + " chars)");
      try { java.nio.file.Files.write(Paths.get("/tmp/ys/thumb2.png"), java.util.Base64.getDecoder().decode(b64)); } catch (Exception e) {} thumb = Thumbs.register(b64); must(thumb != null, "thumb registered"); }
    shot(m, null, 0, 0, false, false, 0, -1); shot(m, p + "_play.png", 0, 0, false, false, 0, -1);
    must(m.teamA.size() == 1 && m.teamB.size() == 1, "default teams 1 v 1");
    act = ""; shot(m, null, 150, 640, true, true, 0, -1); must(act.startsWith("duel 0 1 1200"), "1 v 1 starts a duel: " + act); shot(m, null, 0, 0, false, false, 0, -1);
    shot(m, null, 350, 194, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1); shot(m, null, 350, 252, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1);   // + ally (ship 0), + ally (ship 1)
    shot(m, null, 410, 296, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1); shot(m, null, 410, 354, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1);   // + foe x2
    must(m.teamA.size() == 3 && m.teamB.size() == 3, "teams grew to 3 v 3: " + m.teamA + m.teamB);
    shot(m, null, 700, 482, true, true, 0, -1); shot(m, null, 700, 482, true, false, 0, -1); shot(m, null, 0, 0, false, false, 0, -1); must(m.mid != 1200, "mid slider moved: " + m.mid);
    shot(m, null, 700, 532, true, true, 0, -1); shot(m, null, 1000, 532, true, false, 0, -1); shot(m, null, 0, 0, false, false, 0, -1); must(m.gap != 150, "gap slider moved: " + m.gap);
    shot(m, null, 0, 0, false, false, 0, -1); shot(m, p + "_play_fleet.png", 0, 0, false, false, 0, -1);
    act = ""; shot(m, null, 150, 640, true, true, 0, -1); must(act.startsWith("fleet [0, 0, 1] [1, 2, 3] you0"), "fleet starts: " + act); shot(m, null, 0, 0, false, false, 0, -1);
    shot(m, null, 0, 0, false, false, 0, -1); act = ""; shot(m, null, 400, 640, true, true, 0, -1); must(act.startsWith("endless 0"), "Endless button: " + act); shot(m, null, 0, 0, false, false, 0, -1);
    // scrollable ship list: many ships
    for (int i = 0; i < 20; i++) names.add("Extra ship " + i); shot(m, null, 200, 300, false, false, 0, -1); shot(m, null, 200, 300, false, false, 120, -1); shot(m, null, 200, 300, false, false, 120, -1); shot(m, p + "_play_scrolled.png", 200, 300, false, false, 0, -1);
    must(m.listOff > 0, "ship list scrolls: " + m.listOff); while (names.size() > 4) names.remove(names.size() - 1);
    shot(m, null, 0, 0, false, false, 0, -1); shot(m, null, 900, 640, true, true, 0, -1); must(m.screen == Menus.Screen.MAIN, "Back");
    shot(m, null, 0, 0, false, false, 0, -1); shot(m, null, 640, 451, true, true, 0, -1); must(m.screen == Menus.Screen.CONTROLS, "Controls button");
    shot(m, null, 0, 0, false, false, 0, -1); shot(m, p + "_controls.png", 0, 0, false, false, 0, -1);
    shot(m, null, 640, 134, true, true, 0, -1); shot(m, p + "_controls_foot.png", 0, 0, false, false, 0, -1); shot(m, null, 436, 134, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1);
    // rebind "Sail left" (first row): click then press K
    int before = st.key("sailL"); shot(m, null, 700, 289, true, true, 0, -1); shot(m, p + "_controls_wait.png", 0, 0, false, false, 0, -1);
    shot(m, null, 0, 0, false, false, 0, Input.Keys.K); must(st.key("sailL") == Input.Keys.K, "rebind took K (was " + before + ")");
    shot(m, null, 700, 289, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, Input.Keys.ESCAPE); must(st.key("sailL") == Input.Keys.K && m.screen == Menus.Screen.CONTROLS, "Esc cancels rebind, stays");
    // clash: bind Sail right to K too
    shot(m, null, 0, 0, false, false, 0, -1); shot(m, null, 700, 327, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, Input.Keys.K); must(st.clashes().contains("sailL") && st.clashes().contains("sailR"), "clash flagged");
    shot(m, p + "_controls_clash.png", 0, 0, false, false, 0, -1);
    shot(m, null, 480, 645, true, true, 0, -1); must(st.key("sailL") == Input.Keys.A && st.key("sailR") == Input.Keys.D, "reset defaults");
    shot(m, null, 0, 0, false, false, 0, -1); shot(m, null, 0, 0, false, false, 0, Input.Keys.ESCAPE); must(m.screen == Menus.Screen.MAIN, "Esc leaves controls");
    { m.go(Menus.Screen.HOLD); Inventory iv = invt; int tot = iv.warehouse[5] + iv.hold[5], h0 = iv.hold[5];
      shot(m, null, 650, 387, true, true, 0, -1); shot(m, null, 650, 387, true, false, 0, -1); shot(m, null, 0, 0, false, false, 0, -1);
      must(iv.warehouse[5] + iv.hold[5] == tot && Math.abs(iv.hold[5] - tot / 2) <= 2, "hold slider put half in the hold: " + iv.hold[5] + " of " + tot);
      shot(m, p + "_hold.png", 0, 0, false, false, 0, -1);
      shot(m, null, 470, 387, true, true, 0, -1); shot(m, null, 470, 387, true, false, 0, -1); shot(m, null, 0, 0, false, false, 0, -1); must(iv.hold[5] == 0, "slider to the left empties the hold: " + iv.hold[5]); m.go(Menus.Screen.MAIN); }
    shot(m, null, 640, 499, true, true, 0, -1); must(m.screen == Menus.Screen.SETTINGS, "Settings button");
    shot(m, null, 0, 0, false, false, 0, -1); shot(m, p + "_settings.png", 0, 0, false, false, 0, -1);
    int r0 = st.res; shot(m, null, 640, 160, true, true, 0, -1); must(st.res == r0 + 1, "resolution cycles");
    shot(m, null, 0, 0, false, false, 0, -1); boolean sm = st.smoothSea; shot(m, null, 640, 206, true, true, 0, -1); must(st.smoothSea != sm, "smooth toggles");
    shot(m, null, 0, 0, false, false, 0, -1); shot(m, null, 0, 0, false, false, 120, -1); shot(m, null, 0, 0, false, false, 120, -1); shot(m, null, 0, 0, false, false, 120, -1); shot(m, p + "_settings_scrolled.png", 0, 0, false, false, 0, -1);
    st.yardZoom = 1.75; st.res = 2; st.smoothSea = false; st.sky = 1; st.keys.put("furl", Input.Keys.G);
    Settings s2 = new Settings(); s2.fromJson(st.toJson()); must(s2.yardZoom == 1.75 && s2.res == 2 && !s2.smoothSea && s2.sky == 1 && s2.key("furl") == Input.Keys.G, "json round trip");
    // duel with a yard-made ship (Entry.of from a Dsg.Ship, like the app does)
    Fracture.ON = true; Break.REAL_PEN = true; String json = new String(Files.readAllBytes(Paths.get("res/ships.json")));
    Map<String, Object> root = Js.O(Js.parse(json)); Map<String, Object> d = Js.O(Js.O(Js.L(root.get("ships")).get(0)).get("design"));
    Dsg.Ship s = new Dsg.Ship(); s.name = "Shipyard (current ship)"; s.design = d; s.saved = 0; Gallery.Entry e = Gallery.Entry.of(s);
    Rng.seedM32(5); Battle bt = new Battle(e.design, e.inv.clone(), e.cap, e.mirror, 1000, e.name, e.name); InputState in = new InputState();
    for (int f = 0; f < 900; f++) { in.right = f % 300 < 150; in.mouse = f % 90 < 30; in.cx = 900; in.cy = 300; bt.frame(1.0 / 60, in); }
    System.out.println("ALL OK (duel with yard-made ship ran 900 frames)");
  }
}
