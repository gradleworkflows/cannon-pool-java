import cp.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*; import cp.yard.*; import java.awt.Graphics2D; import java.awt.image.BufferedImage; import javax.imageio.ImageIO;
/** PropShot outdir : every crew action drawn in the game with its props (tools, shot), 8 steps of the clip per row -> outdir/<case>.png */
public class PropShot {
  static Squad A; static Crew c; static Graphics2D g; 
  static void row(String name, int act, String gun, int role, int carry, double dur, int mode, String outDir, int fig) throws Exception {
    BufferedImage out = new BufferedImage(8 * 170, 200, BufferedImage.TYPE_INT_RGB); g = out.createGraphics(); g.setColor(new java.awt.Color(222, 205, 170)); g.fillRect(0, 0, out.getWidth(), out.getHeight());
    for (int k = 0; k < 8; k++) {
      CaptainSprite.CLOCK = 100 + k * dur / 8; c.blend = null; c.act = act; c.gunKey = gun; c.gunRole = role; c.carry = carry >= 0; c.carryKind = carry; c.mode = mode; c.face = 1; c.tilt = name.equals("crawlr1") ? -0.45 : name.equals("crawlr2") ? 0.5 : 0; c.u = k / 8.0; c.hitAge = k * dur / 8; c.blockAge = k * dur / 8;
      try { java.lang.reflect.Field f = Crew.class.getDeclaredField("phase"); f.setAccessible(true); f.setDouble(c, k * Math.PI * 2 / 8); } catch (Exception e) { }
      A.showInside = true; c.fadeA = 1; c.fadeT = 0; Batch2 b = new Batch2(); CrewDraw.drawSquad(b, A, 255); SoftRaster sr = new SoftRaster(170, 200); sr.clear(222, 205, 170); sr.view(c.x + 8, c.y - 18, 3.2); sr.draw(b, null);
      g.drawImage(sr.image(), k * 170, 0, null); }
    g.setColor(java.awt.Color.BLACK); g.drawString(name + (gun != null ? " [" + gun + "]" : ""), 4, 14); new java.io.File(outDir).mkdirs(); ImageIO.write(out, "png", new java.io.File(outDir + "/" + name + (gun != null ? "_" + gun : "") + ".png"));
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); CrewRig.load(); String dir = a[0];
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json"))));
    Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design d = Design.parse(Js.str(m));
    A = Squad.of(d, null, 0, 1); for (Crew q : A.crew) q.arm(null, null); 
    for (int i = 0; i < 6; i++) A.crew.get(i).stationTop(A.top.get(Math.min(A.top.size() - 1, i * 2))); for (int i = 0; i < 120; i++) A.update(1 / 60.0); c = A.crew.get(1); for (Crew q : A.crew) if (q != c) q.x += 6000;
    String only = a.length > 1 ? a[1] : null; int M = Crew.M_GUN;
    Object[][] T = { { "grab", CrewAnim.A_GRAB, null, 0, 0, 1.2 }, { "carry", CrewAnim.A_CARRY, null, 0, 0, 0.9 }, { "haul", CrewAnim.A_HAUL, null, 0, 3, 0.95 }, { "hold", CrewAnim.A_HOLD, null, 0, 0, 2.4 }, { "lift", CrewAnim.A_LIFT, null, 0, 0, 1.0 },
      { "worm", CrewAnim.A_WORM, null, 0, -1, 1.4 }, { "swab", CrewAnim.A_SWAB, null, 0, -1, 1.3 }, { "powder", CrewAnim.A_POWDER, null, 0, -1, 1.1 }, { "wad", CrewAnim.A_WAD, null, 0, 0, 1.1 }, { "ram", CrewAnim.A_RAM, null, 0, -1, 1.3 },
      { "prick", CrewAnim.A_PRICK, null, 0, -1, 0.8 }, { "prime", CrewAnim.A_PRIME, null, 0, -1, 1.3 }, { "vent", CrewAnim.A_VENT, null, 0, -1, 1.0 }, { "cover", CrewAnim.A_COVER, null, 0, -1, 0.7 },
      { "aim0", CrewAnim.A_AIM, null, 0, -1, 1.6 }, { "aim1", CrewAnim.A_AIM, null, 1, -1, 1.4 }, { "aim2", CrewAnim.A_AIM, null, 2, -1, 2.2 }, { "fire", CrewAnim.A_FIRE, null, 0, -1, 1.6 },
      { "chop", CrewAnim.A_CHOP, null, 0, -1, 1.0 }, { "cook", CrewAnim.A_COOK, null, 0, -1, 1.6 }, { "shovel", CrewAnim.A_SHOVEL, null, 0, -1, 1.3 }, { "sling", CrewAnim.A_SLING, null, 0, -1, 1.8 }, { "crank", CrewAnim.A_CRANK, null, 0, -1, 1.2 }, { "pull", CrewAnim.A_PULL, null, 0, -1, 1.8 },
      { "reload", CrewAnim.A_RELOAD, null, 0, -1, 1.6 }, { "plug", CrewAnim.A_RELOAD, null, 0, -1, 0.7 }, { "sand", CrewAnim.A_RELOAD, null, 0, -1, 1.3 }, { "hit", CrewAnim.A_HIT, null, 0, -1, 0.45 }, { "block", CrewAnim.A_BLOCK, null, 0, -1, 0.35 }, { "crawl", CrewAnim.A_CRAWL, null, 0, -1, 1.3 }, { "crawlr0", CrewAnim.A_CRAWLR, null, 0, -1, 1.3 }, { "crawlr1", CrewAnim.A_CRAWLR, null, 0, -1, 1.3 }, { "crawlr2", CrewAnim.A_CRAWLR, null, 0, -1, 1.3 } };
    for (Object[] t : T) { if (only != null && !((String) t[0]).startsWith(only)) continue; row((String) t[0], (Integer) t[1], (String) t[2], (Integer) t[3], (Integer) t[4], (Double) t[5], t[0].equals("reload") ? Crew.M_STAND : t[0].equals("plug") ? Crew.M_PLUG : t[0].equals("sand") ? Crew.M_FIRE : M, dir, 0); }
    System.out.println("done");
  }
}
