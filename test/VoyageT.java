import cp.*; import cp.app.*; 
/** sailing by hand moves the ship over the chart along the heading; land stops it; the wind follows the heading.  VoyageT */
public class VoyageT {
  static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } System.out.println("ok   " + w); }
  /** a point of open water with a clear 300 units each way */
  static double[] open(MapScreen m) { for (double y = 700; y < 800; y += 20) for (double x = 900; x < 1500; x += 20) { boolean ok = true; for (double d = -300; d <= 300; d += 20) if (!m.sea((int) ((x + d) / m.cell), (int) (y / m.cell)) || !m.sea((int) (x / m.cell), (int) ((y + d) / m.cell))) ok = false; if (ok) return new double[] { x, y }; } return new double[] { 1000, 700 }; }
  public static void main(String[] a) throws Exception {
    cp.draw.Art.load("res/art"); Rng.seedM32(2); MapScreen m = new MapScreen(); Campaign c = new Campaign(); c.hasMap = true; Voyage v = new Voyage();
    double[] st = open(m); c.x = st[0]; c.y = st[1]; double x0 = c.x, y0 = c.y, d0 = c.days; // Lantern Cay / the central sea
    System.out.println("start sea: " + Voyage.seaAt(m, c.x, c.y).name + "  danger " + m.dangerAt(c.x, c.y) + "  grid water " + m.sea((int) (c.x / m.cell), (int) (c.y / m.cell)));
    double mv = v.step(c, m, 0, 30000); must(mv > 40 && Math.abs(c.y - y0) < 1e-6 && c.x > x0 + 40, "30000 px to the right along heading east moves the ship east on the chart (" + String.format("%.0f", mv) + " units)");
    double xb = c.x; v.step(c, m, 0, -30000); must(c.x < xb - 40, "sailing left goes back (west)"); 
    c.x = st[0]; c.y = st[1]; v.step(c, m, Math.PI / 2, 30000); must(c.y > st[1] + 40 && Math.abs(c.x - st[0]) < 1e-6, "heading south (pi/2): right means south on the chart");
    c.x = st[0]; c.y = st[1]; v.step(c, m, -Math.PI / 2, 30000); must(c.y < st[1] - 40, "heading north");
    must(c.days > d0 && c.hour != 21.5, "days and the hour run as you sail (days " + String.format("%.2f", c.days) + ")");
    // land: sail west from the Ostrian coast side until blocked
    c.x = st[0]; c.y = st[1]; boolean hit = false; for (int i = 0; i < 200 && !hit; i++) { v.step(c, m, Math.PI, 20000); hit = v.blocked; } System.out.println("west from (900,700) stopped at x=" + (int) c.x + " blocked=" + hit); must(hit && m.sea((int) (c.x / m.cell), (int) (c.y / m.cell)), "land stops the ship, and it stays in open water");
    // sea change reports
    c.x = st[0]; c.y = st[1]; v = new Voyage(); v.step(c, m, 0, 1); String s0 = v.sea; boolean entered = false; for (int i = 0; i < 600 && !entered; i++) { v.step(c, m, 0.0, 20000); entered = v.enteredSea; if (v.blocked) break; } System.out.println("first sea " + s0 + " -> " + v.sea + "  note: " + v.note); must(entered, "crossing into another sea is reported");
    // wind relative to the heading
    World S = new World(); World.S = S; S.chartWind = true; S.windInit = true; S.windAng = 0; S.heading = 0; S.wind.speed = 0.9; S.windSp = 0.9; Game.wind(0.05); must(S.wind.dir == 1 && S.wind.speed > 0.7, "wind from behind drives the ship (" + String.format("%.2f", S.wind.speed) + ")");
    S.heading = Math.PI; for (int i = 0; i < 5; i++) Game.wind(0.05); must(S.wind.dir == -1 && S.wind.speed > 0.6, "heading the other way, the same wind is dir -1 (a headwind relative to the ship facing right)");
    S.heading = Math.PI / 2; for (int i = 0; i < 5; i++) Game.wind(0.05); must(S.wind.speed < 0.35, "wind across the heading barely drives (" + String.format("%.2f", S.wind.speed) + ")");
    System.out.println("ALL OK");
  }
}
