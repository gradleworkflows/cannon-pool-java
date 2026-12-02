import cp.*; import java.util.*;
/** the cold on the crew: days at sea in the far north with and without something hot, then a rest in port */
public class ColdT {
  static int fails = 0; static int alive0 = 0; static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  public static void main(String[] a) {
    for (int mode = 0; mode < 3; mode++) {
      Roster R = Roster.R; R.newGame(); R.sheltered = false; R.lat = mode == 2 ? 0.8 : 0.05; R.food = 1e7; R.citrus = 1e7; R.larder.clear(); if (mode == 1) { R.larder.put("rum", 1500.0); R.larder.put("tea", 800.0); }
      int n0 = R.sailors.size(); double day = 0;
      double maxCold = 0, maxFrost = 0; int maimed = 0;
      for (int i = 0; i < 40 * 24; i++) { R.tick(1 / 24.0); day += 1 / 24.0; for (Roster.Sailor s : R.sailors) { maxCold = Math.max(maxCold, s.cold); maxFrost = Math.max(maxFrost, s.frost); } }
      for (Roster.Sailor s : R.sailors) if (s.maimed) maimed++;
      System.out.println("mode " + mode + (mode == 0 ? " north, nothing hot" : mode == 1 ? " north, rum and tea" : " tropics") + ": alive " + R.sailors.size() + "/" + n0 + " maxCold " + String.format("%.1f", maxCold) + " frost " + String.format("%.2f", maxFrost) + " maimed " + maimed + " news " + R.news.size());
      if (mode == 0) alive0 = R.sailors.size();
      if (mode == 0) ok(R.sailors.size() < n0 || maxCold > 6 || maimed > 0, "unprotected crew suffers badly in 40 polar days");
      if (mode == 1) ok(R.sailors.size() > alive0, "warm drinks save more of the crew than nothing hot");
      if (mode == 2) ok(R.sailors.size() == n0 && maxCold == 0, "tropics: no cold at all");
      if (mode == 0 && R.sailors.size() > 0) { R.sheltered = true; for (int i = 0; i < 24 * 10; i++) R.tick(1 / 24.0); double c = 0; for (Roster.Sailor s : R.sailors) c = Math.max(c, s.cold); ok(c < 0.5, "ten days in port thaw the survivors"); }
    }
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); System.exit(fails);
  }
}
