import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.nio.file.*; import java.util.*;
/** lists texts that leave the screen or their plate/panel in a battle frame: TextT ship.json */
public class TextT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Rng.seedM32(9);
    Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
    Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 3000, "A", "B"); InputState in = new InputState(); int bad = 0; Set<String> seen = new HashSet<>();
    for (int f = 0; f < 200; f++) { bt.frame(1 / 60.0, in);
      if (f % 20 != 19) continue; bt.ui.fitTexts();
      for (Ui.Text t : bt.ui.texts) { if (t.s == null || t.col == Ui.SHADOW) continue; for (String ln : t.s.split("\n")) { double w = t.head ? Ui.headWidth(ln, t.size) : Ui.textWidth(ln, t.size), x0 = t.center ? t.x - w / 2 : t.x, x1 = x0 + w;
        double[] pl = null; double ay = t.y + t.size * 0.6, ba = 1e18; for (double[] p : bt.ui.platesDrawn) if (t.x >= p[0] && t.x <= p[0] + p[2] && ay >= p[1] && ay <= p[1] + p[3] && p[2] * p[3] < ba) { ba = p[2] * p[3]; pl = p; }
        String why = x0 < 0 || x1 > 1280 ? "screen" : pl != null && (x0 < pl[0] - 1 || x1 > pl[0] + pl[2] + 1) ? "plate" : null;
        if (why != null && seen.add(ln)) { bad++; System.out.println(why + " x=" + (int) x0 + ".." + (int) x1 + " y=" + (int) t.y + " size=" + String.format("%.1f", t.size) + " \"" + ln + "\""); } } } }
    System.out.println("bad " + bad);
  }
}
