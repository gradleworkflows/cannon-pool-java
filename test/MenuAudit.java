import cp.*; import cp.app.*; import cp.draw.*; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
/** screenshots of every lobby screen: MenuAudit outPrefix */
public class MenuAudit {
  static Inventory invt = new Inventory(); static List<String> names = new ArrayList<>(Arrays.asList("Shipyard (current ship)", "Brig", "Sloop", "Frigate"));
  static Menus.Host host = new Menus.Host() {
    public Inventory inventory() { return invt; } public int holdCap(int i) { return 400; } public List<String> shipNames() { return names; } public String thumbKey(int i) { return null; }
    public void fleet(List<Integer> a, List<Integer> b, int you, double mid, double gap) {} public void duel(int m, int f, double d) {} public void endless(int m) {} public void campaign(boolean f) {} public boolean hasCampaign() { return false; } public void campaignSail() {} public void shipyard() {} public void reload() {} public void quit() {} public void settingsChanged() {} public String note() { return "3 saved ship(s)"; } public int crewCap() { return 16; } };
  static void shot(Menus m, String out) throws Exception {
    Ui ui = new Ui(); m.frame(ui, 0, 0, false, false, 0, -1); m.frame(ui = new Ui(), 0, 0, false, false, 0, -1);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    for (double[] b : ui.platesDrawn) { double cx = b[0] + b[2] / 2, cy = b[1] + b[3] / 2; double[] best = null; for (double[] pn : ui.panelsDrawn) if (cx > pn[0] && cx < pn[0] + pn[2] && cy > pn[1] && cy < pn[1] + pn[3] && (best == null || pn[2] * pn[3] < best[2] * best[3])) best = pn;
      if (best != null) { double ed = best[4] + 1; if (b[0] < best[0] + ed || b[1] < best[1] + ed || b[0] + b[2] > best[0] + best[2] - ed || b[1] + b[3] > best[1] + best[3] - ed) System.out.println(out.replaceAll(".*_", "") + ": button " + (int) b[0] + "," + (int) b[1] + " " + (int) b[2] + "x" + (int) b[3] + " touches panel " + (int) best[0] + "," + (int) best[1] + " " + (int) best[2] + "x" + (int) best[3]); } }
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t); javax.imageio.ImageIO.write(im, "png", new java.io.File(out)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Menus m = new Menus(new Settings(), host);
    for (Menus.Screen s : Menus.Screen.values()) { m.go(s); shot(m, a[0] + "_" + s.name().toLowerCase() + ".png"); }
    System.out.println("done");
  }
}
