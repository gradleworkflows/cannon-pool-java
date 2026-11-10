import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** CrewGame out_prefix : the real Battle with crewed ships: the crew sleep hidden, wake when the enemy is near, climb up and stand on the top deck (game view) */
public class CrewGame {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] args) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    int[] shots = { 20, 600, 1500, 2400 }; int si = 0; int fails = 0; BufferedImage out = new BufferedImage(1280, 360 * 4 / 2 * 2 / 2 * 1, BufferedImage.TYPE_INT_RGB); out = new BufferedImage(1280 * 2 / 2, 360 * 4, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = out.createGraphics();
    for (int f = 0; f <= 2400; f++) {
      bt.frame(1.0 / 60, in);
      if (si < shots.length && f == shots[si]) {
        World S = World.S; Body p = S.player; double z = 2.0; bt.scene.update(S, 0, p.x, p.y - 70, 1280 / z, 360 / z, z);
        SoftRaster sr = new SoftRaster(1280, 360); sr.clear(150, 200, 235); sr.view(bt.scene.camX, bt.scene.camY, bt.scene.zoom); sr.draw(bt.scene.waterBack, null);
        for (SceneView.ShipDraw d : bt.scene.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
        sr.draw(bt.scene.top, null); sr.draw(bt.scene.puffs, null); sr.draw(bt.scene.waterFront, null); g.drawImage(sr.image(), 0, si * 360, null);
        Squad q = p.squad; System.out.println("frame " + f + ": squad " + (q == null ? "none" : q.crew.size() + " crew, awake " + q.awake() + ", alarm " + q.alarm)); if (q == null) fails++; si++;
      }
    }
    ImageIO.write(out, "png", new java.io.File(args[0] + "_game.png")); System.out.println(fails == 0 ? "ALL OK" : "FAIL");
  }
}
