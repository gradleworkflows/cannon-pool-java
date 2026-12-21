import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import cp.yard.*; import java.awt.Graphics2D; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
/** GripShot out.png weaponId : one crewman holding the weapon in the three grips (normal, half-sword, reversed), side by side */
public class GripShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewDraw.FORCE_RIG = a.length > 2; String id = a.length > 1 ? a[1] : "longsword";
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design d = Design.parse(Js.str(m));
    Squad A = Squad.of(d, null, 0, 1); Crew c = A.crew.get(0); c.arm(Weapon.get(id), null); c.stationTop(A.top.get(0)); for (int i = 0; i < 400; i++) A.update(1 / 60.0);
    BufferedImage out = new BufferedImage(1500, 500, BufferedImage.TYPE_INT_RGB); Graphics2D g = out.createGraphics(); g.setColor(new java.awt.Color(150, 200, 235)); g.fillRect(0, 0, 1500, 500);
    for (int k = 0; k < 3; k++) {
      c.grip = k; A.showInside = true; for (int i = 0; i < 40; i++) A.update(1 / 60.0);
      System.out.println("before draw grip=" + c.grip + " flip? " + (c.grip == 2) + " main " + c.main.id); Batch2 b = new Batch2(); CrewDraw.drawSquad(b, A, 255); SoftRaster sr = new SoftRaster(500, 500); sr.clear(150, 200, 235); sr.view(c.x + 6, c.y - 24, 13); sr.draw(b, null); g.drawImage(sr.image(), k * 500, 0, null);
      System.out.println("grip " + k + " " + c.gripName() + " wield hands " + c.wield().hands + " gripA " + c.wield().gripA + " gripB " + c.wield().gripB);
    }
    ImageIO.write(out, "png", new java.io.File(a[0]));
  }
}
