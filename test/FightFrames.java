import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import cp.yard.*; import java.awt.Graphics2D; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
/** FightFrames out.png weaponA weaponB : a crew duel in the PAINTED style (the baked frames), a close-up of one fencer every 0.35 s */
public class FightFrames { static { if (System.getProperty("fist") != null) Crew.SHOW_FISTS = true; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); String idA = a.length > 1 ? a[1] : "arming", idB = a.length > 2 ? a[2] : idA;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design d = Design.parse(Js.str(m));
    Squad A = Squad.of(d, null, 0, 1), B = Squad.of(d, null, 1, 2); A.foe = B; B.foe = A;
    for (Crew c : A.crew) c.arm(Weapon.get(idA), null); for (Crew c : B.crew) c.arm(Weapon.get(idB), null);
    for (int i = 0; i < 6; i++) { A.crew.get(i).stationTop(A.top.get(Math.min(A.top.size() - 1, i * 2))); B.crew.get(i).stationTop(B.top.get(Math.min(B.top.size() - 1, i * 2 + 3))); }
    for (int i = 0; i < 120; i++) { A.update(1 / 60.0); B.update(1 / 60.0); } A.alarm(true); B.alarm(true);
    BufferedImage out = new BufferedImage(1800, 600, BufferedImage.TYPE_INT_RGB); Graphics2D g = out.createGraphics(); g.setColor(new java.awt.Color(150, 200, 235)); g.fillRect(0, 0, 1800, 600);
    Crew c = null; int shown = 0; double t = 0;
    for (int f = 0; f < 60 * 40 && shown < 6; f++) { A.update(1 / 60.0); B.update(1 / 60.0); t += 1 / 60.0; A.showInside = B.showInside = true;
      if (c == null) { for (Crew q : A.crew) if (q.swordLiveNow() && !q.dead()) { c = q; break; } }
      if (c != null && System.getProperty("fist") != null) { c.guard(true); if (System.getProperty("fist").equals("half") && c.grip == 0) { c.cycleGrip(); } }
      if (c != null && f % 21 == 0) { Batch2 b = new Batch2(); CrewDraw.drawSquad(b, A, 255); CrewDraw.drawSquad(b, B, 255); SoftRaster sr = new SoftRaster(300, 300); sr.clear(150, 200, 235); double[] ad = c.aimDesired(); if (c.fists().length > 0) ad = c.fists()[0]; sr.view(c.x + c.face * ad[0], c.y + ad[1], 12); sr.draw(b, null); g.drawImage(sr.image(), (shown % 6) * 300, 0, null);
        System.out.printf("t %.1f live %b th %.2f R %.1f lean %.2f grip %d stam %.2f%n", t, c.swordLiveNow(), c.aimDesired()[2], c.swR, c.swLean, c.grip, c.fStam); shown++; } }
    ImageIO.write(out.getSubimage(0, 0, 1800, 300), "png", new java.io.File(a[0]));
  }
}
