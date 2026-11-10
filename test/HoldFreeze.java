import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class HoldFreeze {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Fracture.ON = true; Break.REAL_PEN = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue s0 = r.get("ships").get(0), s1 = r.get("ships").get(1);
    int[] stock = new int[10]; stock[0] = 50; stock[2] = 12; stock[4] = 5;
    Battle bt = new Battle(Design.from(s0.get("design")), stock, s0.getInt("invCap"), Design.from(s1.get("mirror")), 1000, "A", "B"); bt.hbOpen = true;
    InputState in = new InputState(); in.cx = 900; in.cy = 300;
    for (int f = 0; f < 60; f++) bt.frame(1.0/60, in);
    double[][] pts = { {480 + 10, 694 + 5}, {450 + 50, 150 + 70}, {450 + 50, 150 + 100}, {450 + 50, 150 + 20}, {480 + 10, 694 + 5} };
    for (double[] p : pts) { in.cx = p[0]; in.cy = p[1]; long t0 = System.nanoTime(); for (int f = 0; f < 3; f++) { in.mouse = true; bt.frame(1.0/60, in); } in.mouse = false; for (int f = 0; f < 120; f++) bt.frame(1.0/60, in);
      System.out.println("pt " + p[0] + "," + p[1] + " hold=" + bt.holdOpen + " ms=" + (System.nanoTime() - t0) / 1e6 + " ammo=" + World.S.ammo); }
    for (int f = 0; f < 200; f++) { in.mouse = true; bt.frame(1.0/60, in); } in.mouse = false; bt.frame(1.0/60, in);
    double c0 = 0; for (cp.Body.Gun g : World.S.player.cannons) c0 += g.cd; bt.holdOpen = true; for (int f = 0; f < 120; f++) bt.frame(1.0/60, in);
    double c1 = 0; for (cp.Body.Gun g : World.S.player.cannons) c1 += g.cd; System.out.println("cd before=" + c0 + " after 2s paused=" + c1);
    bt.holdOpen = false; for (int f = 0; f < 120; f++) bt.frame(1.0/60, in); double c2 = 0; for (cp.Body.Gun g : World.S.player.cannons) c2 += g.cd; System.out.println("after resume=" + c2 + (c0 == c1 && c2 < c1 ? " PAUSE OK" : " CHECK")); System.out.println("DONE");
  }
}
