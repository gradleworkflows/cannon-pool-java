import cp.*; import cp.draw.*; import cp.app.*; import com.badlogic.gdx.utils.*; import java.nio.file.*;
/** wind randomness and the waves that follow it.  WindT [sev] */
public class WindT {
  static void must(boolean ok, String w) { if (!ok) { System.out.println("FAIL " + w); System.exit(1); } System.out.println("ok   " + w); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(3); Weapon.load(); Roster.R.newGame(); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue s0 = r.get("ships").get(0);
    int[] stock = new int[10]; Battle bt = new Battle(Design.from(s0.get("design")), stock, s0.getInt("invCap"), Design.from(s0.get("mirror")), 3000, "A", "B");
    World S = World.S; if (a.length > 0) S.weather.stormSev = Double.parseDouble(a[0]); double dt = 0.05; int turns = 0; double mn = 9, mx = 0, sum = 0, lastDir = S.wind.dir; int sq = 0, n = 0; double[] hist = new double[40]; String line = "";
    for (int i = 0; i < 20 * 60 * 10; i++) { S.t += dt; S.weather.step(dt, 12); Game.wind(dt); S.water.advance(dt, S.wind.dir, S.wind.speed); double v = S.wind.speed; mn = Math.min(mn, v); mx = Math.max(mx, v); sum += v; n++; if (S.wind.dir != lastDir) { turns++; lastDir = S.wind.dir; }
      if (i % 200 == 0) { line += String.format("%.2f ", v); } hist[Math.min(39, (int) (v / 0.1))]++; }
    System.out.println("wind speed over 20 min: min " + String.format("%.2f", mn) + " max " + String.format("%.2f", mx) + " mean " + String.format("%.2f", sum / n) + "  turns " + turns); System.out.println("every 10 s: " + line);
    must(mx - mn > 0.5, "the wind varies a lot (range " + String.format("%.2f", mx - mn) + ")"); must(turns >= 5 && turns <= 40, "it turns now and then (" + turns + " in 20 min)"); must(mn > 0 && mx < 4, "and stays sane");
    // the sea follows: with the wind to the right the trains' phases advance, a turn is followed late by the swell
    Water w = new Water(); double p0 = w.ph[2]; for (int i = 0; i < 600; i++) w.advance(0.05, 1, 0.8); must(w.ph[2] > p0 + 2000 && w.ph[4] > 0, "waves travel to the right with a right wind"); double pa = w.ph[2], pc = w.ph[4];
    for (int i = 0; i < 100; i++) w.advance(0.05, -1, 0.8); must(w.dirChop < w.dirSwell && w.dirSwell > 0.7, "after a turn the chop turns first (" + String.format("%.2f", w.dirChop) + ") and the swell later (" + String.format("%.2f", w.dirSwell) + ")");
    for (int i = 0; i < 2400; i++) w.advance(0.05, -1, 0.8); must(w.dirSwell < -0.9 && w.ph[2] < pa, "and then the whole sea runs to the left");
    System.out.println("ALL OK");
  }
}
