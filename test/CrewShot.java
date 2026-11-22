import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** CrewShot prefix : the crew screen (lobby and sea) and sailors in the water */
public class CrewShot {
  static void shot(Ui ui, String out) throws Exception {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(ui.rects, null); BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t); ImageIO.write(im, "png", new java.io.File(out));
  }
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster R = Roster.R; R.newGame();
    R.sailors.get(2).xp = 140; R.sailors.get(2).battles = 4; R.sailors.get(2).kills = 7; R.equip(R.sailors.get(2), 0, "rapier"); R.equip(R.sailors.get(2), 1, "dirk"); R.sailors.get(5).aboard = false; R.sailors.get(6).aboard = false; R.sailors.get(9).xp = 60;
    CrewScreen cs = new CrewScreen(); cs.cap = 20; cs.sel = 2; Ui ui = new Ui(); cs.frame(ui, 0, 0, false, false, 0); shot(ui, a[0] + "_crew_lobby.png");
    cs.tab = 1; cs.sel = 0; ui = new Ui(); cs.frame(ui, 0, 0, false, false, 0); shot(ui, a[0] + "_crew_tavern.png");
    cs.tab = 0; cs.atSea = true; cs.sel = 1; R.equip(R.sailors.get(3), 0, "zweihander"); cs.sel = 3; ui = new Ui(); cs.frame(ui, 0, 0, false, false, 0); shot(ui, a[0] + "_crew_sea.png");
    // sailors in the water
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(sa.get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 700; f++) bt.frame(1 / 60.0, in);
    World S = World.S; Body p = S.player; int k = 0; for (Crew c : new ArrayList<>(p.squad.crew)) { if (c.dead()) continue; c.fall(S, p, (k % 7 - 3) * 22); if (++k >= 9) break; }
    for (int f = 0; f < 150; f++) bt.frame(1 / 60.0, in);
    double z = 2.0; BufferedImage out = new BufferedImage(1280, 720, BufferedImage.TYPE_INT_RGB); Graphics2D g = out.createGraphics();
    for (int row = 0; row < 2; row++) {
      double ax = 0, ay = 0; int n = 0; for (Crew c : S.swimmers) { ax += c.wx; ay += c.wy; n++; } ax /= Math.max(1, n); ay /= Math.max(1, n); bt.scene.update(S, 0, ax, ay - 20, 1280 / z, 360 / z, z);
      SoftRaster sr = new SoftRaster(1280, 360); sr.clear(150, 200, 235); sr.view(bt.scene.camX, bt.scene.camY, bt.scene.zoom); sr.draw(bt.scene.waterBack, null);
      for (SceneView.ShipDraw d : bt.scene.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
      sr.draw(bt.scene.top, null); sr.draw(bt.scene.puffs, null); sr.draw(bt.scene.waterFront, null); g.drawImage(sr.image(), 0, row * 360, null);
      for (int f = 0; f < 90; f++) bt.frame(1 / 60.0, in);
    }
    ImageIO.write(out, "png", new java.io.File(a[0] + "_swim.png")); System.out.println("swimmers " + S.swimmers.size() + " doomed " + S.swimmers.stream().filter(c -> c.doom).count() + " dead " + S.swimmers.stream().filter(Crew::dead).count());
  }
}
