import cp.*; import java.util.*;
/** the weather: levels, the cycle, which clouds appear where.  WeatherTest */
public class WeatherTest {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } System.out.println("ok   " + what); }
  static Weather at(int danger, double lat, boolean coast, double hour, int force) { Weather w = new Weather(5); w.place(0, lat * 1600, 2400, 1600, danger, coast); w.force = force; w.hour = hour; w.begin(); return w; }
  public static void main(String[] a) {
    // the five levels
    double[] rain = new double[6], dark = new double[6], bolts = new double[6], waves = new double[6];
    for (int L = 0; L <= 5; L++) { Weather w = at(Math.max(1, L), 0.5, false, 12, L); rain[L] = w.rain(); dark[L] = w.darkness(); bolts[L] = w.lightningRate(); waves[L] = w.waveK(); System.out.printf("level %d: rain %.2f dark %.2f lightning/min %.1f waves x%.2f%n", L, rain[L], dark[L], bolts[L], waves[L]); }
    must(rain[0] == 0 && rain[1] > 0.5, "level 1 is rain (none when fair)"); must(bolts[1] == 0 && bolts[2] > 1, "level 2 brings a few lightning strikes, level 1 none");
    must(dark[2] > dark[1] && dark[1] > dark[0], "the sky gets darker with the level"); must(waves[2] < 1.2 && waves[3] > 1.4, "bigger waves start at level 3 (x" + String.format("%.2f", waves[3]) + ")");
    boolean up = true; for (int L = 1; L < 5; L++) up &= bolts[L + 1] >= bolts[L] && waves[L + 1] > waves[L] && dark[L + 1] > dark[L]; must(up, "lightning, waves and darkness rise with the level");
    // the cycle: a level-3 sea is not always in a storm, and the storm is as strong as the level
    Weather w = new Weather(3); w.place(0, 800, 2400, 1600, 3, false); w.hour = 12; w.begin(Weather.FAIR); int fairT = 0, stormT = 0; double maxSev = 0; for (int i = 0; i < 60 * 60 * 10; i++) { w.step(1 / 60.0, 12); if (w.phase == Weather.FAIR) fairT++; if (w.phase == Weather.STORM) stormT++; maxSev = Math.max(maxSev, w.sev); }
    must(fairT > 0 && stormT > 0 && Math.abs(maxSev - 3) < 0.05, "the sea cycles fair and storm, the storm reaches its level (fair " + fairT / 3600 + " min, storm " + stormT / 3600 + " min, max " + String.format("%.2f", maxSev) + ")");
    // which clouds: counts over many skies
    String[] zones = { "polar", "temperate", "tropical" }; double[] lats = { 0.1, 0.45, 0.85 };
    int[][] count = new int[3][Weather.TYPES.length]; for (int z = 0; z < 3; z++) for (int n = 0; n < 400; n++) { Weather x = new Weather(n * 31 + z); x.place(0, lats[z] * 1600, 2400, 1600, 1, n % 4 == 0); x.hour = n % 2 == 0 ? 6.2 : 11; x.force = 0; x.begin(); for (Weather.Cloud c : x.clouds) count[z][c.type]++; }
    for (int z = 0; z < 3; z++) { StringBuilder sb = new StringBuilder(zones[z] + " (fair): "); for (int t = 0; t < Weather.TYPES.length; t++) if (count[z][t] > 0) sb.append(Weather.TYPES[t]).append(' ').append(count[z][t]).append(", "); System.out.println(sb); }
    must(count[0][Weather.NACREOUS] > 100 && count[1][Weather.NACREOUS] == 0 && count[2][Weather.NACREOUS] == 0, "nacreous clouds only in the polar north");
    must(count[2][Weather.CUMULUS] > count[0][Weather.CUMULUS], "more cumulus in the tropics than at the pole"); must(count[2][Weather.GLORY] > 0 && count[0][Weather.GLORY] == 0, "morning glory in the tropics (morning, near a coast) only");
    must(count[1][Weather.LENTIC] > 0 && count[1][Weather.CB] == 0, "lenticular clouds near coasts; no thunderheads in fair weather");
    // storms by level
    int[][] sc = new int[6][Weather.TYPES.length]; for (int L = 1; L <= 5; L++) for (int n = 0; n < 300; n++) { Weather x = new Weather(n + 1000 * L); x.place(0, (n % 3 == 0 ? 0.1 : n % 3 == 1 ? 0.45 : 0.85) * 1600, 2400, 1600, L, false); x.force = L; x.hour = 14; x.begin(); for (Weather.Cloud c : x.clouds) sc[L][c.type]++; }
    must(sc[1][Weather.CB] > 0 && sc[1][Weather.WALL] == 0 && sc[1][Weather.FUNNEL] == 0, "level 1 has rain cloud and no wall / funnel"); must(sc[3][Weather.SHELF] > 0 && sc[2][Weather.SHELF] == 0, "arcus from level 3");
    must(sc[4][Weather.WALL] > 0 && sc[3][Weather.WALL] == 0 && sc[4][Weather.TAIL] > 0, "wall and tail clouds from level 4"); must(sc[5][Weather.FUNNEL] > 0 && sc[4][Weather.FUNNEL] == 0, "funnel clouds at level 5 only");
    must(sc[5][Weather.MAMMATUS] > 0 && sc[1][Weather.MAMMATUS] == 0, "mammatus in the heavy storms"); must(sc[5][Weather.CB] > sc[1][Weather.CB], "more thunderheads in the heavier storms");
    // every cloud type can appear somewhere
    boolean[] seen = new boolean[Weather.TYPES.length]; for (int p = 0; p < 4; p++) for (int z = 0; z < 3; z++) for (int L = 0; L <= 5; L++) for (int hr = 0; hr < 24; hr += 3) for (int n = 0; n < 12; n++) { Weather x = new Weather(n * 7 + p * 100 + L); x.place(0, lats[z] * 1600, 2400, 1600, Math.max(1, L), n % 2 == 0); x.hour = hr + 0.5; x.force = L == 0 && p != 0 ? -1 : L; x.begin(p); for (Weather.Cloud c : x.clouds) seen[c.type] = true; }
    StringBuilder miss = new StringBuilder(); for (int t = 0; t < seen.length - 1; t++) if (!seen[t]) miss.append(Weather.TYPES[t]).append(", "); must(miss.length() == 0, "all 23 cloud kinds can appear (missing: " + miss + ")");
    // the lightning
    Weather lt = at(4, 0.5, false, 12, 4); int strikes = 0; for (int i = 0; i < 60 * 120; i++) { double f0 = lt.flash; lt.step(1 / 60.0, 12); if (lt.flash > f0 + 0.3) strikes++; } must(strikes >= 15 && strikes <= 60, "level 4 strikes " + strikes + " times in two minutes");
    float[] p1 = new float[48], p2 = new float[48]; lt.pack(p1, p2); int shown = 0; for (int i = 0; i < 12; i++) if (p2[i * 4] > 0) shown++; must(shown > 0 && shown <= 12, "the clouds pack into the shader's 12 slots (" + shown + ")");
    // phases of one sea over a long time: how many cloud kinds an hour of play shows
    HashSet<Integer> kinds = new HashSet<>(); Weather lg = new Weather(9); lg.place(0, 400, 2400, 1600, 4, true); lg.begin(Weather.FAIR); for (int i = 0; i < 60 * 3600; i++) { lg.step(1 / 60.0, (6 + i / 3600.0 / 1.0) % 24); if (i % 600 == 0) for (Weather.Cloud c : lg.clouds) kinds.add(c.type); } System.out.println("one hour at a level-4 coast of the north: " + kinds.size() + " kinds seen; sample: " + lg.describe());
    must(kinds.size() >= 10, "an hour of sailing shows a rich variety of clouds");
    System.out.println("done");
  }
}
