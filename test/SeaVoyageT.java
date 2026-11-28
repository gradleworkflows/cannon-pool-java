import cp.*; import cp.draw.*; import cp.app.*; import com.badlogic.gdx.utils.*; import java.nio.file.*;
/** the sea view itself: sail by hand and the chart position, hour and sea follow; the heading keys turn.  SeaVoyageT */
public class SeaVoyageT {
  static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } System.out.println("ok   " + w); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(4); Weapon.load(); Roster.R.newGame(); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue s0 = r.get("ships").get(0);
    int[] stock = new int[10]; Battle bt = new Battle(Design.from(s0.get("design")), stock, s0.getInt("invCap"), Design.from(s0.get("mirror")), 6000, "A", "B");
    MapScreen m = new MapScreen(); Campaign c = new Campaign(); c.hasMap = true; double[] st = { 1000, 700 }; for (double y = 700; y < 800; y += 20) for (double x = 900; x < 1500; x += 20) { boolean ok = true; for (double d = -300; d <= 300; d += 20) if (!m.sea((int) ((x + d) / m.cell), (int) (y / m.cell))) ok = false; if (ok) { st = new double[] { x, y }; x = 9999; y = 9999; } }
    c.x = st[0]; c.y = st[1]; c.hour = 12; bt.campaign = true; bt.camp = c; bt.map = m; World S = World.S; S.chartWind = true; S.heading = 0; S.windAng = 0; Game.PEACE = true;
    InputState in = new InputState(); in.cx = 100; in.cy = 100; in.right = true; double x0 = c.x; double px0 = S.player.x;
    for (int f = 0; f < 60 * 25; f++) { bt.frame(1.0 / 60, in); if (f % 180 == 0) System.out.printf("  t=%ds ship x=%.0f vx=%.0f chart x=%.2f days=%.4f hour=%.2f%n", f / 60, S.player.x, S.player.vx, c.x, c.days, c.hour); }
    System.out.printf("ship moved %.0f px, chart x %.1f -> %.1f, hour %.2f, sea %s, heading %s%n", S.player.x - px0, x0, c.x, c.hour, bt.voy.sea, Voyage.degrees(S.heading));
    must(c.x > x0 + 0.5, "sailing right along heading east moves the ship east on the chart");
    in.headR = true; for (int f = 0; f < 60 * 2; f++) bt.frame(1.0 / 60, in); in.headR = false; must(Math.abs(S.heading - Math.toRadians(80)) < 0.3 && c.heading == S.heading, "holding the key turns the heading about 40 deg per second (" + Voyage.degrees(S.heading) + ")");
    System.out.println("ALL OK");
  }
}
