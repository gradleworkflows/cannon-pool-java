import cp.*; import cp.app.*; import cp.draw.*; import java.util.*;
/** The chart's weather: belts of wind, storms that live and wrap round, the special seas */
public class ClimateT {
  static int fails; static void ck(String s, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + s); if (!ok) fails++; }
  static Climate make(MapScreen m, long seed) { Climate c = new Climate(m.geo(), seed); for (MapScreen.Sea r : m.seas) c.anchor(r.name, r.x, r.y); return c; }
  static double chk(Climate c) { double h = 0; for (int y = 0; y < Climate.GH; y++) for (int x = 0; x < Climate.GW; x++) { h = (h * 31 + c.T[y][x] + 3 * c.Q[y][x] + 7 * c.U[y][x] + 11 * c.R[y][x]) % 1e9; } for (Climate.Storm s : c.storms) h = (h * 31 + s.x + s.y + s.s) % 1e9; return h; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); MapScreen m = new MapScreen(); Climate c = make(m, 7);
    long t0 = System.nanoTime(); c.spin(60); double msStep = (System.nanoTime() - t0) / 1e6 / (60 / Climate.STEP); System.out.printf("   spin-up of 60 days: %.3f ms per step (%d storms alive)%n", msStep, c.storms.size());
    ck("a step of the whole chart costs well under 5 ms", msStep < 5);
    // a year of it: gather statistics
    double[] uz = new double[10]; int[] nz = new int[10]; double[] sp = new double[10]; HashMap<Climate.Storm, double[]> trk = new HashMap<>(); double tcDx = 0, tcDy = 0; int tcN = 0, exN = 0; double exDx = 0; double maxWind = 0; int nan = 0; double stormsSum = 0; int steps = 0;
    double[] rend = new double[3], dold = new double[3], rest = new double[6]; int[] restN = new int[2]; double[] far = new double[2];
    MapScreen.Sea rs = null; for (MapScreen.Sea q : m.seas) if (q.name.equals("The Rending")) rs = q;
    for (int i = 0; i < 4 * 360; i++) {
      c.advance(Climate.STEP); steps++; stormsSum += c.storms.size();
      for (Climate.Storm s : c.storms) { double[] p = trk.get(s); if (p != null) { double dx = s.x - p[0]; if (dx > 600) dx -= 2400; if (dx < -600) dx += 2400; double dy = s.y - p[1]; if (Math.abs(dy) < 300) { if (s.tropical) { tcDx += dx; tcDy += dy; tcN++; } else { exDx += dx; exN++; } } } trk.put(s, new double[] { s.x, s.y }); }
      for (int y = 0; y < Climate.GH; y++) for (int x = 0; x < Climate.GW; x++) { float u = c.U[y][x], v = c.V[y][x]; if (Float.isNaN(u) || Float.isNaN(v) || Float.isNaN(c.T[y][x]) || Float.isNaN(c.P[y][x])) nan++; maxWind = Math.max(maxWind, Math.hypot(u, v));
        if (c.landAt(x, y) < 0.2) { int z = Math.min(9, y * 10 / Climate.GH); uz[z] += u; sp[z] += Math.hypot(u, v); nz[z]++; } }
      Climate.Sample sr = c.at(110, 560); rend[0] += sr.storm; rend[1] += sr.wind; rend[2]++;
      Climate.Sample sd = c.at(1150, 1260); dold[0] += sd.storm; dold[1] += sd.wind; dold[2]++;
      Climate.Sample sf = c.at(1184, 686); far[0] += sf.storm; far[1]++;
      Climate.Anchor ra = c.anchor("Leviathan's Rest"); Climate.Sample sl = c.at(2250, 1480); int k = ra.quiet ? 0 : 1; rest[k * 3] += sl.storm; rest[k * 3 + 1] += sl.wind; rest[k * 3 + 2] = Math.max(rest[k * 3 + 2], sl.storm); restN[k]++;
    }
    System.out.print("   zonal mean wind u (+ = from the west), by tenth of the chart from the pole:"); for (int z = 0; z < 10; z++) System.out.printf(" %.1f", uz[z] / Math.max(1, nz[z])); System.out.println();
    System.out.printf("   alive %.1f storms on average; strongest wind %.1f m/s; the Rending: storm %.2f wind %.1f; Black Doldrums: storm %.2f wind %.1f; Lantern Sound (central hub): storm %.2f%n", stormsSum / steps, maxWind, rend[0] / rend[2], rend[1] / rend[2], dold[0] / dold[2], dold[1] / dold[2], far[0] / far[1]);
    System.out.printf("   Leviathan's Rest: quiet %d steps (storm %.2f wind %.1f, worst %.2f), stormy %d steps (storm %.2f wind %.1f)%n", restN[0], rest[0] / Math.max(1, restN[0]), rest[1] / Math.max(1, restN[0]), rest[2], restN[1], rest[3] / Math.max(1, restN[1]), rest[4] / Math.max(1, restN[1]));
    System.out.printf("   tropical storms drift %.2f / %.2f units per step (x / y) over %d samples; the others %.2f in x; %d crossed the east-west edge, %d the pole; %d born, %d died%n", tcDx / Math.max(1, tcN), tcDy / Math.max(1, tcN), tcN, exDx / Math.max(1, exN), c.wraps, c.polar, c.born, c.died);
    ck("no NaN in a year", nan == 0); ck("winds stay below 40 m/s", maxWind <= 40.5);
    ck("trade winds blow from the east in the tropics", uz[8] / Math.max(1, nz[8]) < 0 && uz[9] / Math.max(1, nz[9]) < 0); ck("westerlies blow in the temperate belt", uz[4] / Math.max(1, nz[4]) > 0 || uz[5] / Math.max(1, nz[5]) > 0); ck("polar easterlies blow in the far north", uz[0] / Math.max(1, nz[0]) < 0 || uz[1] / Math.max(1, nz[1]) < 0);
    ck("there are storms about, not none and not a swarm", stormsSum / steps > 2 && stormsSum / steps < 30);
    ck("tropical storms drift west and toward the pole", tcN > 20 && tcDx < 0 && tcDy < 0); ck("storms cross the edge of the chart and come in on the other side", c.wraps > 0);
    ck("the Rending is stormy nearly all the time", rend[0] / rend[2] > 1.8 && rend[0] / rend[2] > 2 * far[0] / far[1]);
    ck("the Black Doldrums are calm", dold[0] / dold[2] < 0.5 && dold[1] / dold[2] < 4);
    ck("Leviathan's Rest has quiet spells and stormy ones", restN[0] > 100 && restN[1] > 100); ck("when it is quiet it is really quiet", rest[2] < 1.0 && rest[1] / Math.max(1, restN[0]) < 3); ck("when it storms it is a storm", rest[3] / Math.max(1, restN[1]) > 1.2);
    // determinism
    Climate d1 = make(m, 3), d2 = make(m, 3); d1.advance(40); d2.advance(10); d2.advance(30); ck("the same seed gives the same weather (however the days are split)", chk(d1) == chk(d2)); Climate d3 = make(m, 4); d3.advance(40); ck("another seed gives another", chk(d3) != chk(d1));
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  } }
