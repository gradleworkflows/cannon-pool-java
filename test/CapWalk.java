import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.awt.Graphics2D; import java.awt.image.BufferedImage; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** the baked-rig captain walking and running: shots across a stride, and the foot-slide check (ground distance per stride vs the frames' stride). CapWalk outPrefix */
public class CapWalk {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static void shot(Battle bt, String out, double z) throws Exception { shot(bt, out, z, World.S.player.squad.captain); }
  static void shot(Battle bt, String out, double z, Crew c) throws Exception {
    World S = World.S; Body p = S.player; double[] w = p.worldOf(c.x, c.y - 20); bt.scene.update(S, 0, w[0], w[1], 1280 / z, 720 / z, z);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); sr.view(bt.scene.camX, bt.scene.camY, bt.scene.zoom); sr.draw(bt.scene.waterBack, null);
    for (SceneView.ShipDraw d : bt.scene.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
    sr.draw(bt.scene.top, null); sr.draw(bt.scene.puffs, null); sr.draw(bt.scene.waterFront, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(out));
  }
  static void run(Battle bt, InputState in, int n) { for (int i = 0; i < n; i++) bt.frame(1 / 60.0, in); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 3000, "A", "B"); InputState in = new InputState();
    run(bt, in, 120); World S = World.S; Squad sq = S.player.squad; Crew c = sq.captain; Crew.GOD = true; Squad.FALLS = false;
    in.helm = true; run(bt, in, 2); in.helm = false; run(bt, in, 2);
    for (int pass = 0; pass < 2; pass++) { boolean run = pass == 1; in.run = run; in.walkR = sq.body.facing > 0; in.walkL = !in.walkR; run(bt, in, 20);
      double x0 = c.x, p0 = c.sPhase(); run(bt, in, 60); System.out.println((run ? "run" : "walk") + " speed px/s " + Math.abs(c.x - x0) + " phase/s " + (c.sPhase() - p0) + " act " + c.sAct());
      for (int i = 0; i < 6; i++) { run(bt, in, 7); shot(bt, a[0] + (run ? "_run" : "_walk") + i + ".png", 6.0); } }
    in.walkR = in.walkL = false; in.run = false; run(bt, in, 5); int k = 0;
    for (Crew w : new ArrayList<>(sq.crew)) { if (w.dead() || k >= 6) continue; w.x = c.x - 26 * (k + 1); w.y = c.y; w.onTop = c.onTop; w.hp = 100; w.pm = 0; k++; }
    bt.frame(1 / 60.0, in); shot(bt, a[0] + "_crewA.png", 5.0);
    for (Crew w : sq.crew) System.out.println("crew fig " + w.fig + " act " + w.sAct() + " x " + (int) (w.x - c.x));
    System.out.println("done");
  }
}
