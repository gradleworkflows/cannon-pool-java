import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
public class CurtainShot {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); Rng.seedM32(5); Roster R = new Roster(); R.newGame(); Roster.R = R;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Design dA = withBeds(sa.get("design")), dB = withBeds(sa.get("mirror")); Game.initDuel(dA, inv, sa.getInt("invCap"), dB, 1500); Body p = World.S.player; Squad q = Squad.of(dA, p, 0, 5, R.aboard()); p.squad = q;
    Design.Room rm = new Design.Room(); rm.type = "cockpit"; boolean lg = a.length > 1; double hw = lg ? 130 : 60, hh = lg ? 20 : 40; rm.pts = new double[][] { { -hw, 480 - hh }, { hw, 480 - hh }, { hw, 480 + hh }, { -hw, 480 + hh } }; rm.box(); p.idz.rooms.add(rm);
    BufferedImage o = new BufferedImage(1200, 300, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = o.createGraphics();
    System.out.println("obj " + Art.OBJ.get("Curtain_l0") + " room " + q.surgery.room("cockpit") + " bodyIdz " + (p.idz == q.body.idz) + " frame " + Arrays.toString(CrewDraw.frame(p)));
    System.out.println("pieces " + AnimCfg.curtain().pieces.size() + " dir " + Art.dir + " exists " + new java.io.File(Art.dir, "curtain_anim.json").exists());
    double[] us = { 0.3, 0.7, 0.5 };  for (int i = 0; i < 3; i++) { q.surgery.curtain = us[i]; q.surgery.opening = i == 2; Batch2 b = new Batch2(); CrewDraw.drawSquad(b, q, 255); SoftRaster sr = new SoftRaster(400, 300); sr.clear(60, 70, 80); double[] Fm = CrewDraw.frame(p); sr.view(Fm[0] * 0 + Fm[4] + Fm[2] * 480, Fm[5] + Fm[3] * 480 - 0, 3.0); sr.draw(b, null); g.drawImage(sr.image(), i * 400, 0, null); }
    ImageIO.write(o, "png", new java.io.File(a[0] + "_curtain.png"));
  }
}
