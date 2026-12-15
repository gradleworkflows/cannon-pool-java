import cp.*; import cp.app.*; import cp.draw.*;
/** how long one frame of a lobby screen takes to build (ms), plans look on and off:  UiPerf */
public class UiPerf {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Settings st = new Settings(); Menus m = new Menus(st, MenuShot.host);
    for (boolean plans : new boolean[] { true, false }) { Ui.PLANS = plans;
      for (Menus.Screen s : new Menus.Screen[] { Menus.Screen.MAIN, Menus.Screen.SETTINGS, Menus.Screen.SHOP, Menus.Screen.CREW }) {
        m.go(s); Ui ui = new Ui(); for (int i = 0; i < 30; i++) { ui = new Ui(); m.frame(ui, 0, 0, false, false, 0, -1); ui.fitTexts(); }
        long t0 = System.nanoTime(); int n = 200; for (int i = 0; i < n; i++) { ui = new Ui(); m.frame(ui, 0, 0, false, false, 0, -1); ui.fitTexts(); }
        System.out.printf("plans=%b %-9s %.2f ms/frame  texts=%d%n", plans, s, (System.nanoTime() - t0) / 1e6 / n, ui.texts.size());
      } }
  }
}
