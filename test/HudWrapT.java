import cp.app.*; import cp.yard.*; import java.util.*;
/** HudWrapT: the longest lines of the battle HUD wrap to fit their panels */
public class HudWrapT { public static void main(String[] a) { cp.draw.Art.load("res/art"); int bad = 0;
  String[] L = { "CREW  20 of 20   in water 12   boarding 8", "BOAT  rowing to a man in the water (on its own)  6 aboard  (recalled)", "WIND  >>> 12.4 (shifting)", "SCORE 123456   WAVE 12   GOLD 99999", "ENEMY  hull 100%   guns 40" };
  for (String s : L) { List<String> w = Yui.wrap(s, 280 - 24, 13); double mx = 0; for (String x : w) mx = Math.max(mx, Ui.textWidth(x, 13)); boolean ok = mx <= 280 - 24 + 1; if (!ok) bad++; System.out.println((ok ? "ok   " : "FAIL ") + w.size() + " line(s), widest " + (int) mx + "px: " + s); }
  String msg = "The ship is lost: the boat is on its own and picks up what men it can. SHARK! Someone is savaged and thrown into the water."; List<String> w = Yui.wrap(msg, 880, 15); double mx = 0; for (String x : w) mx = Math.max(mx, Ui.textWidth(x, 15)); System.out.println((mx <= 881 ? "ok   " : "FAIL ") + "banner wraps to " + w.size() + " lines, widest " + (int) mx); if (mx > 881) bad++;
  System.out.println(bad == 0 ? "ALL OK" : "FAIL"); } }
