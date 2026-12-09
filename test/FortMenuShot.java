import cp.*; import cp.app.*; import cp.draw.*; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
/** FortMenuShot outPrefix : the fort editor and the enemy picker (clicks and pictures) */
public class FortMenuShot {
  static String act = ""; static Inventory invt = new Inventory();
  static Menus.Host host = new Menus.Host() {
    public Inventory inventory() { return invt; } public int holdCap(int i) { return 400; } public List<String> shipNames() { return Arrays.asList("A", "B"); } public String thumbKey(int i) { return null; }
    public void duel(int a, int b, double d) {} public void fleet(List<Integer> a, List<Integer> b, int y, double m, double g) {} public void endless(int m) {} public void shipyard() {} public void reload() {} public void quit() {} public void settingsChanged() {} public String note() { return ""; }
    public void campaign(boolean f) {} public boolean hasCampaign() { return false; } public void campaignSail() {} public int crewCap() { return 20; }
    public void fortBattle(Fort f, List<String> src, double[] d) { act = "fort " + src + " " + Arrays.toString(d) + " guns " + f.guns.size(); } };
  static void shot(Menus m, String out, double mx, double my, boolean down, boolean pressed, double wheel, int key) throws Exception {
    Ui ui = new Ui(); m.frame(ui, mx, my, down, pressed, wheel, key);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    if (out != null) javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
  static int bad = 0; static void ck(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) bad++; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Menus m = new Menus(new Settings(), host);
    m.go(Menus.Screen.MODE); shot(m, null, 640, 422, true, true, 0, -1); ck("Sandbox opens the choice of the two fights", m.screen == Menus.Screen.SBMODE); shot(m, a[0] + "_sb.png", 0, 0, false, false, 0, -1);
    shot(m, null, 640, 378, true, true, 0, -1); ck("Fort battle opens the fort editor", m.screen == Menus.Screen.FORT); shot(m, null, 0, 0, false, false, 0, -1);
    // a wall dragged on the island, then a tower and a gun clicked
    shot(m, null, 0, 0, false, false, 0, -1); shot(m, null, 1020, 176, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1);        // Wall tool
    int w0 = 0; { java.lang.reflect.Field f = m.getClass().getDeclaredField("fortScr"); f.setAccessible(true); FortScreenAccess.fs = f.get(m); }
    w0 = FortScreenAccess.walls(); shot(m, null, 300, 400, true, true, 0, -1); shot(m, null, 420, 400, true, false, 0, -1); shot(m, null, 420, 400, false, false, 0, -1);
    ck("dragging with the wall tool adds a wall (" + w0 + " -> " + FortScreenAccess.walls() + ")", FortScreenAccess.walls() == w0 + 1);
    shot(m, null, 1020, 212, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1); int t0 = FortScreenAccess.towers(); shot(m, null, 480, 380, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1);
    ck("the tower tool adds a tower", FortScreenAccess.towers() == t0 + 1);
    shot(m, null, 1020, 284, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1); int g0 = FortScreenAccess.guns(); shot(m, null, 560, 372, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1);
    ck("the gun tool adds a gun", FortScreenAccess.guns() == g0 + 1); shot(m, a[0] + "_editor.png", 0, 0, false, false, 0, -1);
    FortScreenAccess.view(1.0, -860); shot(m, a[0] + "_zoom.png", 0, 0, false, false, 0, -1); FortScreenAccess.view(1.0, 0); shot(m, a[0] + "_zoom2.png", 0, 0, false, false, 0, -1); FortScreenAccess.view(0.42, 0);
    shot(m, null, 1100, 662, true, true, 0, -1); ck("Choose the enemy opens the picker", m.screen == Menus.Screen.FORTFOES); shot(m, null, 0, 0, false, false, 0, -1);
    shot(m, null, 560, 600, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1); shot(m, null, 80, 240, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1); shot(m, null, 560, 600, true, true, 0, -1); shot(m, null, 0, 0, false, false, 0, -1);
    ck("cards can be added to the fight (" + FortScreenAccess.chosen() + ")", FortScreenAccess.chosen() == 2); shot(m, a[0] + "_picker.png", 0, 0, false, false, 0, -1);
    shot(m, null, 1100, 662, true, true, 0, -1); ck("Start the battle hands the fort and the ships to the host: " + act, act.startsWith("fort [gallery:") && act.contains("guns " + FortScreenAccess.guns()));
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
  }
}
