import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** SpeedTest : the same 10 s of battle at 1x and at 3x: the world clock and the player's sail run 3 times as far */
public class SpeedTest {
  static double run(int speed, double[] out) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(Design.parse(sa.get("design").toJson(JsonWriter.OutputType.json)), inv, sa.getInt("invCap"), Design.parse(sa.get("mirror").toJson(JsonWriter.OutputType.json)), 1500, "A", "B"); InputState in = new InputState(); in.right = true;
    for (Body.Gun g : World.S.player.cannons) g.cd = 5; bt.speed = speed; World S = World.S; double x0 = S.player.x, t0 = S.t; for (int f = 0; f < 120; f++) bt.frame(1.0 / 60, in);
    out[0] = S.t - t0; out[1] = Math.abs(S.player.x - x0); double mc = 1e9; for (Body.Gun g : S.player.cannons) if (g.alive) mc = Math.min(mc, g.cd); out[2] = 5 - mc; return 0; }
  public static void main(String[] a) throws Exception { double[] a1 = new double[3], a3 = new double[3]; run(1, a1); run(3, a3);
    System.out.println("1x: t " + a1[0] + " moved " + a1[1] + "   3x: t " + a3[0] + " moved " + a3[1]);
    System.out.println("reload cd drop 1x " + a1[2] + " 3x " + a3[2]);
    boolean ok = Math.abs(a3[0] / a1[0] - 3) < 0.05 && a3[1] > a1[1] * 2 && Math.abs(a3[2] / a1[2] - 3) < 0.15; System.out.println(ok ? "ALL OK" : "FAIL"); } }
