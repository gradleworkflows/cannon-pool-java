import cp.*;
public class SeasonT {
  static int fails = 0;
  static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  public static void main(String[] a) {
    Seasons.YEAR = 48;
    double[] t = new double[4]; for (int i = 0; i < 4; i++) t[i] = Weather.tempAt(0.45, 14, 0, 0.2 * 48 + i * 12 + 6);
    double wh = -9, wl = 9; for (double d = 0; d < 48; d += 0.5) { wh = Math.max(wh, Seasons.warmth(d)); wl = Math.min(wl, Seasons.warmth(d)); } ok(wh > 0.99 && wl < -0.99, "warmth swings summer to winter");
    double hi = -99, lo = 99; for (double d = 0; d < 48; d += 1) { double v = Weather.tempAt(0.45, 14, 0, d); hi = Math.max(hi, v); lo = Math.min(lo, v); }
    ok(hi - lo > 15, "temperate swing " + (hi - lo));
    hi = -99; lo = 99; for (double d = 0; d < 48; d += 1) { double v = Weather.tempAt(0.95, 14, 0, d); hi = Math.max(hi, v); lo = Math.min(lo, v); }
    ok(hi - lo < 6, "tropic swing small " + (hi - lo));
    ok(Seasons.daylight(0.2, 30) != Seasons.daylight(0.2, 6) && Math.abs(Seasons.daylight(0.5, 6) - Seasons.daylight(0.5, 30)) > 1, "day length varies with season");
    // kinds over a long simulation at several places/seasons
    String[] nm = { "temperate", "tropic-wet", "tropic-dry", "peak windward", "peak leeward" };
    double dw = 0, dd = 0, bw = -1, bd = 2; for (double d = 0; d < 48; d += 0.5) { double w = Seasons.wet(d); if (w > bw) { bw = w; dw = d; } if (w < bd) { bd = w; dd = d; } }
    double[][] cfg = { { 0.45, 0.2 * 48 + 30, 0 }, { 0.9, dw, 0 }, { 0.9, dd, 0 }, { 0.5, 0.2 * 48 + 20, 0.8 }, { 0.5, 0.2 * 48 + 20, -0.5 } };
    double[] frac = new double[5]; int[] orog = new int[5]; int[] storms = new int[5]; boolean[] seen = new boolean[5];
    for (int c = 0; c < 5; c++) {
      Weather w = new Weather(); w.rnd = new java.util.Random(7 + c); w.lat = cfg[c][0]; w.date = cfg[c][1]; w.place(1000, cfg[c][0] * 1600, 2400, 1600, 3, false, cfg[c][2]); w.date = cfg[c][1]; w.begin();
      int last = -1; java.util.HashSet<String> pr = new java.util.HashSet<>();
      for (int i = 0; i < 200000; i++) { w.step(0.05, 6 + (i * 0.05 / 60) % 24); if (w.phase == Weather.STORM && last != 1) { storms[c]++; if (w.kind == Weather.K_OROGRAPHIC) orog[c]++; seen[w.kind] = true; } last = w.phase == Weather.STORM ? 1 : 0; if (w.phase == Weather.STORM) frac[c] += 1.0 / 200000; if (w.rain() > 0.3) pr.add(w.precipName()); }
      System.out.println(nm[c] + ": storms " + storms[c] + " orographic " + orog[c] + " " + pr);
    }
    ok(orog[0] == 0 && orog[1] == 0 && orog[2] == 0, "no orographic rain away from the peaks");
    ok(orog[3] > 0 && orog[3] > orog[4], "orographic rain on the windward side, less in the shadow");
    ok(storms[3] > storms[4], "rain shadow has fewer storms");
    ok(frac[1] > frac[2] * 1.3, "tropical wet season stormier than dry");
    ok(seen[Weather.K_FRONTAL] && seen[Weather.K_CONVECTIVE] && seen[Weather.K_DRIZZLE] && seen[Weather.K_MONSOON], "all four ordinary kinds occur");
    SkyState_ok();
    System.out.println(fails == 0 ? "ALL OK" : "FAILED " + fails);
  }
  static void SkyState_ok() {
    cp.draw.SkyState.daylight = 17; double u = 0; for (double h = 0; h < 24; h += 0.25) if (cp.draw.SkyState.at(h).sunV > 0.5) u += 0.25;
    cp.draw.SkyState.daylight = 8; double v = 0; for (double h = 0; h < 24; h += 0.25) if (cp.draw.SkyState.at(h).sunV > 0.5) v += 0.25;
    cp.draw.SkyState.daylight = 13; ok(u > v + 4, "sun is up longer with longer daylight " + u + " vs " + v);
  }
}
