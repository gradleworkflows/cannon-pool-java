import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.Graphics2D; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** FurlFilm outdir : frames of the crew furling and setting the sails of the player's ship (wide view w_*.jpg, close view on the main mast c_*.jpg) */
public class FurlFilm {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static int n;
  static void shot(Battle bt, String dir, double[] wide, double[] close) throws Exception {
    World S = World.S; double[][] cams = { wide, close }; String[] pre = { "w", "c" };
    for (int v = 0; v < 2; v++) { double z = cams[v][2]; int W = (int) cams[v][3], H = (int) cams[v][4]; bt.scene.update(S, 0, cams[v][0], cams[v][1], W / z, H / z, z);
      SoftRaster sr = new SoftRaster(W, H); sr.clear(150, 200, 235); sr.view(bt.scene.camX, bt.scene.camY, bt.scene.zoom); sr.draw(bt.scene.waterBack, null);
      for (SceneView.ShipDraw d : bt.scene.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
      sr.draw(bt.scene.top, null); sr.draw(bt.scene.puffs, null); sr.draw(bt.scene.waterFront, null);
      BufferedImage im = sr.image(), rgb = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB); Graphics2D g = rgb.createGraphics(); g.drawImage(im, 0, 0, null); g.dispose(); ImageIO.write(rgb, "jpg", new java.io.File(String.format("%s/%s_%04d.jpg", dir, pre[v], n))); }
    n++;
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Fracture.ON = true; Break.REAL_PEN = true; Weapon.load(); Roster.R.newGame(); Rng.seedM32(7); new java.io.File(a[0]).mkdirs();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 40000, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 240; f++) bt.frame(1 / 60.0, in);
    World S = World.S; Body p = S.player; p.squad.showInside = true; Mast mm = p.masts.get(2);
    int[] plan = { 1, 2, 0 }; int phase = -1; double tAt = 0; int fr = 0, step = 5, idle = 0;
    while (phase < 3 && fr < 60 * 200) {
      if (fr % 60 == 0 && phase < 0 && fr >= 180) { phase = 0; S.furlLvl = plan[0]; S.furled = true; }
      bt.frame(1 / 60.0, in); fr++;
      if (phase >= 0 && phase < 3 && Math.abs(S.furlK - S.furlLvl * 0.5) < 1e-4) { idle++; if (idle > 90) { phase++; idle = 0; if (phase < 3) { S.furlLvl = plan[phase]; S.furled = S.furlLvl > 0; } } } else idle = 0;
      if (fr % step == 0) { double[] cw = p.worldOf(mm.x, mm.y - 150), ww = p.worldOf((mm.x - 150), mm.y - 250); shot(bt, a[0], new double[] { ww[0], ww[1], 0.62, 960, 540 }, new double[] { cw[0], cw[1], 1.5, 960, 540 }); }
    }
    System.out.println("frames " + n + " sim seconds " + fr / 60.0 + " phase " + phase);
  }
}
