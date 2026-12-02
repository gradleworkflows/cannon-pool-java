import cp.*; import cp.app.*; import java.util.*;
public class BathyT {
  static int fail = 0; static void ck(String n, boolean c) { System.out.println((c ? "ok   " : "FAIL ") + n); if (!c) fail++; }
  public static void main(String[] a) {
    MapScreen m = new MapScreen(); Bathy b = new Bathy(m.grid, m.cell);
    double mn = 1e9, mx = 0; int land = 0; for (double[] r : b.d) for (double v : r) { if (v == 0) land++; else { mn = Math.min(mn, v); mx = Math.max(mx, v); } }
    System.out.printf("   %dx%d cells, land %d, shallowest %.1f m, deepest %.0f m%n", b.gw, b.gh, land, mn, mx);
    ck("depths between 1 m and 7 km", mn >= 1.4 && mx > 3000 && mx > 9500 && mx <= 10000);
    // deeper away from the coast: average depth within 3 cells of land vs beyond 25
    double near = 0, far = 0; int nn = 0, nf = 0; for (int y = 0; y < b.gh; y++) for (int x = 0; x < b.gw; x++) { if (m.grid[y][x] == 0) continue; boolean c = false; for (int dy = -3; dy <= 3 && !c; dy++) for (int dx = -3; dx <= 3; dx++) { int u = x + dx, v = y + dy; if (u >= 0 && v >= 0 && u < b.gw && v < b.gh && m.grid[v][u] == 0) { c = true; break; } } if (c) { near += b.d[y][x]; nn++; } else { far += b.d[y][x]; nf++; } }
    System.out.printf("   mean depth near coast %.0f m, elsewhere %.0f m%n", near / nn, far / nf);
    ck("coasts are shallow, the open sea deep", near / nn < 300 && far / nf > near / nn * 5);
    ck("a bank rises from the deep", b.at(1180, 700) < 600 && b.at(1180, 700) < b.at(1180, 900) * 0.6);
    for (double[] q : new double[][] { { 1150, 1500 }, { 1150, 1380 }, { 160, 1300 }, { 1700, 160 } }) System.out.printf("   (%.0f,%.0f) %.0f m, land dist? grid %d%n", q[0], q[1], b.at(q[0], q[1]), m.grid[(int) (q[1] / 20)][(int) (q[0] / 20)]);
    ck("a trench is deeper than its surroundings", b.at(1150, 1500) > b.at(1150, 1380) + 400 && b.at(1150, 1500) > 3000);
    ck("Leviathan's Rest is a pit: bottomless in the middle, steep walls, ordinary sea 300 units away", b.at(2250, 1480) > 9000 && b.at(2250, 1480 - 300) < 5000 && b.at(2250, 1480 - 100) > b.at(2250, 1480 - 220) + 3000);
    ck("contours exist", b.contour(100).size() > 50 && b.contour(2000).size() > 20);
    ck("wave speed: deep water does not slow a 100 m wave, 3 m depth does", Bathy.speedRatio(500, 100) > 0.99 && Bathy.speedRatio(3, 100) < 0.5);
    ck("deep, transitional, shallow", Bathy.kind(80, 100).equals("deep") && Bathy.kind(20, 100).equals("transitional") && Bathy.kind(3, 100).equals("shallow"));
    System.out.println(fail == 0 ? "ALL OK" : fail + " FAILED");
  }
}
