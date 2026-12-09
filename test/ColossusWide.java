import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import java.awt.image.BufferedImage; import java.awt.*;
/** ColossusWide out.png : the whole ambush in four wide frames, real ship, the Colossus in full */
public class ColossusWide {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Creatures.EVERYWHERE = true; Game.PEACE = true; Fracture.ON = true;
    java.util.Map<String, Object> m = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design DA = Design.parse(Js.str(m));
    Game.initEndless(DA, inv, sa.getInt("invCap")); World S = World.S; S.pit = true; S.floorM = 9000; Game.Input in = new Game.Input(); SceneView sc = new SceneView();
    for (int i = 0; i < 60; i++) { S.t += 1 / 60.0; Game.update(1 / 60.0, in); } S.sea.animals.clear(); S.sea.idleT = Creatures.IDLE_SEC - 0.5; Body ship = S.player;
    double z = 0.04; int W = 640, H = 360; BufferedImage out = new BufferedImage(W * 3, H * 2, BufferedImage.TYPE_INT_RGB); Graphics2D g = out.createGraphics(); int k = 0; String[] lab = { "waiting below", "rising under the ship", "jaws open around the ship", "the jaws close", "0.8 s later", "2.5 s later" }; double[] when = { 1.5, 3.0, 0.0, 0.0 };
    double tAmb = -1; boolean[] got = new boolean[4];
    for (int i = 0; i < 60 * 60 && k < 6; i++) {
      S.t += 1 / 60.0; Game.update(1 / 60.0, in); double t = 0; Creatures.Animal c = null; for (Creatures.Animal an : S.sea.animals) if (an.sp.cls == Creatures.COLOSSUS) c = an; if (c == null) continue;
      if (c.st == Creatures.ST_AMBUSH && tAmb < 0) tAmb = S.t; double ph = c.st == Creatures.ST_AMBUSH ? c.repickT - c.hp : -99;
      double[] at = { -9, 0.9, 1.5, 3.2 }; boolean take = k == 0 ? (c.st == Creatures.ST_LURK && c.age > 0.3) : k == 1 ? ph > 3.0 * Creatures.TS : k == 2 ? ph > 4.45 * Creatures.TS : k == 3 ? ph > 4.78 * Creatures.TS : k == 4 ? ph > 4.78 * Creatures.TS + 0.8 : ph > 4.78 * Creatures.TS + 2.5; if (!take) continue;
      sc.sky = true; sc.hour = 12; sc.update(S, 1 / 60.0, ship.x, -2500, 1280 / z, 720 / z, z);
      SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); sr.view(sc.camX, sc.camY, sc.zoom); sr.draw(sc.waterBack, null); sr.draw(sc.shadow, null); sr.draw(sc.critters, null);
      for (SceneView.ShipDraw d : sc.ships) { sr.draw(d.v.stat, d.v.model, 1, false); sr.draw(d.v.dyn, null, 1, false); } sr.draw(sc.shade, null); sr.draw(sc.top, null); sr.draw(sc.add, null, 1, true); sr.draw(sc.waterFront, null);
      BufferedImage im = sr.image(); g.drawImage(im.getScaledInstance(W, H, Image.SCALE_SMOOTH), (k % 3) * W, (k / 3) * H, null); g.setColor(Color.WHITE); g.setFont(new Font("SansSerif", Font.BOLD, 16)); g.drawString((k + 1) + ". " + lab[k], (k % 3) * W + 10, (k / 3) * H + 22); k++;
    }
    System.out.println("result " + S.result + " sunk " + ship.sunk + " i-loop k " + k + " idle " + S.sea.idleT + " animals " + S.sea.animals.size() + " pit " + S.pit + " over " + S.over + " t " + S.t); for (Creatures.Animal an : S.sea.animals) System.out.println(an.sp.id + " " + an.st);
    javax.imageio.ImageIO.write(out, "png", new java.io.File(a[0])); System.out.println("frames " + k);
  }
}
