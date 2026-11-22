import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import java.awt.*; import javax.imageio.ImageIO;
/** CrewHp out_prefix : the real Battle with crewed ships: the crew sleep hidden, wake when the enemy is near, climb up and stand on the top deck (game view) */
public class CrewHp {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] args) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    int fails = 0; java.util.function.BooleanSupplier dummy = () -> true;
    for (int f = 0; f < 300; f++) bt.frame(1.0 / 60, in);
    World S = World.S; Body p = S.player; Squad q = p.squad;
    System.out.printf("crew %d  crewFrac %.2f%n", q.everyone().size(), S.crewFrac); if (Math.abs(S.crewFrac - 1) > 0.01) { System.out.println("FAIL full crew should be 100%"); fails++; }
    { Crew v = q.everyone().get(1); String nm = v.sailor != null ? v.sailor.name : "A sailor"; S.msgT = 0; v.hp = 0; double fr0 = S.crewFrac; java.util.ArrayList<String> said = new java.util.ArrayList<>();
      for (int f = 0; f < 150; f++) { bt.frame(1.0 / 60, in); if (S.msgT > 0 && !said.contains(S.msg)) said.add(S.msg); }
      System.out.println("messages: " + said); if (said.stream().noneMatch(m -> m.equals(nm + " died, may he rest"))) { System.out.println("FAIL no death message for " + nm); fails++; } }
    int k = 0; for (Crew c : q.everyone()) if (k++ % 2 == 0) c.hp = 0; for (int f = 0; f < 10; f++) bt.frame(1.0 / 60, in);
    System.out.printf("half dead: crewFrac %.2f over %b%n", S.crewFrac, S.over); if (S.crewFrac < 0.4 || S.crewFrac > 0.6 || S.over) { System.out.println("FAIL half crew"); fails++; }
    shot(bt, args[0] + "_half.png");
    for (Crew c : q.everyone()) c.hp = 0; for (int f = 0; f < 10; f++) bt.frame(1.0 / 60, in);
    System.out.printf("all dead: crewFrac %.2f over %b result %s%n", S.crewFrac, S.over, S.result); if (!S.over || !"crew".equals(S.result)) { System.out.println("FAIL should lose at once"); fails++; }
    for (int f = 0; f < 90; f++) bt.frame(1.0 / 60, in); shot(bt, args[0] + "_lost.png");
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED");
  }
  public static void shot(Battle bt, String file) throws Exception {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
    for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
    sr.draw(sv.top, null); sr.draw(sv.waterFront, null); sr.view(640, 360, 1); sr.draw(bt.ui.rects, null);
    BufferedImage im = sr.image(); Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); bt.ui.fitTexts(); for (Ui.Text t : bt.ui.texts) PFont.draw(g, t);
    ImageIO.write(im, "png", new java.io.File(file));
  }
}
