import com.badlogic.gdx.utils.*; import cp.*; import cp.yard.*; import cp.app.*; import cp.draw.*; import cp.port.*; import com.badlogic.gdx.Input; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.util.*;
/** the island as stacked z-layers: layer count, the harbour layer unchanged, footsteps in and out, shot per layer. IslandT outPrefix */
public class IslandT {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } System.out.println("ok " + what); }
  static boolean ships = true;
  static void shot(PortScreen ps, String out) throws Exception {
    Ui ui = new Ui(); ps.dtOverride = 0.0; ps.frame(ui, 0, 0, false, false, -1, k -> false);
    SceneView sv = ps.scene; SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235);
    if (ps.ship != null) { sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.back, null); sr.draw(sv.waterBack, null); if (ships) for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); } sr.draw(sv.top, null); sr.draw(sv.waterFront, null); }
    sr.view(640, 360, 1); sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics();
    g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
  static void press(PortScreen ps, int key) { for (int i = 0; i < 20; i++) ps.step(1 / 60.0, k -> k == key); ps.step(0.3, k -> false); }
  public static void main(String[] a) throws Exception { cp.app.PortScreen.FAR_CACHE = false;
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame(); PortScreen ps = new PortScreen(); { com.badlogic.gdx.utils.JsonValue r = new com.badlogic.gdx.utils.JsonReader().parse(new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("res/ships.json")))); Map<String, Object> m = Js.O(Js.parse(r.get("ships").get(0).get("design").toJson(com.badlogic.gdx.utils.JsonWriter.OutputType.json))); Quarters.auto(m); ps.ship = Design.parse(Js.str(m)); }
    for (String id : PortDef.list()) {
      ps.open(id); Island I = ps.isl; must(I.L >= 20 && I.L <= 40, id + " has " + I.L + " layers"); must(I.layer(I.hz) == ps.gen.h, id + " harbour layer is the strip");
      boolean land = false; for (int z = 0; z < I.L; z++) { double[] h = I.layer(z); if (h.length != ps.gen.h.length) must(false, "length"); for (double v : h) if (Double.isNaN(v)) must(false, "nan"); if (z != I.hz) { for (double v : h) if (v > 30) land = true; } }
      must(land, id + " has land on other layers");
      double[] f = I.layer(0), b = I.layer(I.L - 1); double mf = -1e9, mb = -1e9; for (double v : f) mf = Math.max(mf, v); for (double v : b) mb = Math.max(mb, v); must(mf < 5 && mb < 5, id + " falls to the sea at both ends " + mf + " " + mb);
      double d = 0; for (int z = 1; z < I.L; z++) { double[] p = I.layer(z - 1), q = I.layer(z); for (int i = 0; i < p.length; i++) if (Math.abs(p[i] - q[i]) > d) { d = Math.abs(p[i] - q[i]); System.out.println("z " + z + " i " + i + " " + (int) p[i] + " -> " + (int) q[i] + " base " + (int) ps.gen.h[i]); } } must(d < 60, id + " neighbouring layers differ by at most " + (int) d);
    }
    ps.open("aurelia"); Island I = ps.isl; shot(ps, a[0] + "_warm.png"); ps.step(0.02, k -> false); System.out.println("seaRight " + ps.def.seaRight + " dockX " + ps.def.dockX + " len " + ps.def.dockLen + " hlen " + ps.gen.h.length * PortGen.STEP + " townL " + ps.def.townL + " townR " + ps.def.townR); System.out.println("fort " + I.fortX + " castle " + I.castleX + " z " + I.castleZ + " of " + I.L + " buildings " + I.city(I.hz + 3).size()); ps.capX = ps.def.origin + 1500; ps.step(0.1, k -> false); must(ps.capZ == I.hz, "starts on the harbour layer");
    int z0 = ps.capZ; ps.step(1 / 60.0, k -> k == Input.Keys.W); System.out.println("after W z " + ps.capZ + " h " + ps.capH + " g " + I.walk(ps.capX, ps.capZ)); must(ps.capZ == z0 + 1 || ps.capZ == z0, "one key press is one footstep " + z0 + " -> " + ps.capZ);
    for (int i = 0; i < 60; i++) press(ps, Input.Keys.W); System.out.println("deepest z " + ps.capZ); must(ps.capZ > z0 && ps.capZ < I.L, "walked inland");
    must(ps.near == null && ps.nearAction == null, "no doors off the harbour layer"); ps.camX = ps.capX - 640; shot(ps, a[0] + "_back.png");
    for (int i = 0; i < 80; i++) { press(ps, Input.Keys.S); if (i < 12) System.out.println("S z " + ps.capZ + " capH " + (int) ps.capH + " next " + (int) I.walk(ps.capX, ps.capZ - 1)); } must(ps.capZ <= z0, "walked back out " + ps.capZ); System.out.println("front z " + ps.capZ); shot(ps, a[0] + "_front.png");
    ps.capZ = I.hz; ps.capH = I.walk(ps.capX, ps.capZ); shot(ps, a[0] + "_harbour.png");
    ps.capZ = I.hz; double cx = I.castleX; ps.capX = ps.def.townL + 3000; ps.capH = I.walk(ps.capX, I.hz); ps.camX = ps.capX - 640; shot(ps, a[0] + "_town.png");
    ps.capX = ps.def.dockX + ps.def.dockLen - 60; ps.capH = I.walk(ps.capX, I.hz); ps.camX = ps.capX - 700; for (int i = 0; i < 30; i++) ps.step(0.02, k -> false); ps.camX = ps.capX - 700; shot(ps, a[0] + "_pier.png"); System.out.println("fort " + I.fortX + " z " + I.fortZ);
    ps.capX = cx + 300; ps.camX = ps.capX - 640; for (int z = I.hz; z < I.castleZ - 4; z++) { ps.capZ = z; } shot(ps, a[0] + "_castle.png"); ps.capX = I.fortX - 640; ps.camX = I.fortX - 640 - 300; ps.capZ = I.hz; shot(ps, a[0] + "_fort.png"); must(!Double.isNaN(I.fortX) && I.height(I.fortX, I.fortZ) > 30 && I.height(I.fortX, I.hz) < 0, "fort islet stands in the sea behind the ship lane"); must(I.city(I.fortZ).stream().anyMatch(b -> b.kind == 4) && I.city(I.castleZ).stream().anyMatch(b -> b.kind == 3), "fort and castle exist"); System.out.println("castle " + cx + " z " + I.castleZ);
    ps.capX = cx + 300; ps.capZ = I.hz; ps.capH = I.walk(ps.capX, I.hz); ps.camX = ps.capX - 640; ps.hour = 18; shot(ps, a[0] + "_eve.png"); ps.hour = 12; ps.scene.weather = Weather.fair(); shot(ps, a[0] + "_noon.png");
    { int[] fc = new int[6]; int ind = 0, all = 0; for (int z = I.hz + 1; z < I.L; z++) for (Island.B b : I.city(z)) if (b.kind <= 1) { fc[b.floors]++; all++; if (b.ind) ind++; } System.out.println("floors histogram " + Arrays.toString(fc) + " workshops " + ind + " of " + all); must(fc[3] + fc[4] + fc[5] > 10 && fc[5] > 0 && fc[1] > 10, "dense core has 3-5 storeys, outskirts 1-2"); }
    ps.capZ = I.hz + 1; ps.capX = ps.def.townL + 5200; ps.capH = I.walk(ps.capX, ps.capZ); ps.camX = ps.capX - 640; shot(ps, a[0] + "_tall.png");
    ships = false; ps.capZ = I.hz; ps.capX = I.castleX + 850; ps.capH = I.walk(ps.capX, I.hz); ps.camX = ps.capX - 640; shot(ps, a[0] + "_castle_far.png");
    { double sx = ps.def.seaRight ? ps.def.dockX + 900 : ps.def.dockX - 900; ps.capZ = I.hz; ps.capX = sx; ps.capH = 0; ps.camX = I.castleX + I.CASTLE_W / 2.0 - 640; shot(ps, a[0] + "_castle_sea.png"); }
    { int gray = 0, fields = 0, smith = 0, hamlet = 0; for (int z = 1; z < I.L; z++) for (cp.port.Island.B b : I.city(z)) { if (b.gray) gray++; if (b.kind == 5) fields++; if (b.smith) smith++; if (!b.gray && b.z > I.hz && b.kind == 0 && b.x > I.g.d.townR + 300) hamlet++; }
      System.out.println("zones gray=" + gray + " fields=" + fields + " smith=" + smith + " eastHouses=" + hamlet + " grayX0=" + I.grayX0 + " grayZ0=" + I.grayZ0 + " L=" + I.L + " hz=" + I.hz);
      if (gray < 8 || fields < 3 || smith != 1) throw new RuntimeException("zones missing");
      ps.capZ = I.grayZ0 + 4; ps.capX = I.grayX0 + 600; ps.capH = I.walk(ps.capX, ps.capZ); ps.camX = ps.capX - 640; shot(ps, a[0] + "_gray.png");
      for (int z = I.L - 2; z > I.hz; z--) for (cp.port.Island.B b : I.city(z)) if (b.kind == 5 && b.wall == 0) { ps.capZ = z; ps.capX = b.x + b.w / 2; ps.capH = I.walk(ps.capX, z); ps.camX = ps.capX - 640; shot(ps, a[0] + "_field.png"); z = 0; break; }
      for (int z = 1; z < I.L; z++) for (cp.port.Island.B b : I.city(z)) if (b.smith) { ps.capZ = z; ps.capX = b.x + b.w / 2; ps.capH = I.walk(ps.capX, z); ps.camX = ps.capX - 640; shot(ps, a[0] + "_forge.png"); } }
    { cp.Carry.clear(); cp.Carry.add("longsword", 3); ps.capZ = I.grayZ0 + 3; ps.capX = I.grayX0 + 700; ps.capH = I.walk(ps.capX, ps.capZ); ps.camX = ps.capX - 640; ps.ambushStep(0.1, false); for (int i = 0; i < 40; i++) ps.ambushStep(1 / 30.0, false); shot(ps, a[0] + "_ambush.png"); cp.Carry.clear(); ps.thugs.clear(); }
    ps.capZ = I.castleZ - 1; ps.capX = I.castleX + 850; ps.capH = I.walk(ps.capX, ps.capZ); ps.camX = ps.capX - 640; shot(ps, a[0] + "_castle_near.png");
    ps.capZ = I.castleZ; ps.capX = I.castleX + 850; ps.capH = I.walk(ps.capX, ps.capZ); ps.camX = ps.capX - 1000; shot(ps, a[0] + "_castle_on.png");
    ps.capZ = I.fortZ - 4; ps.capX = I.fortX; ps.capH = I.walk(ps.capX, ps.capZ); ps.camX = ps.capX - 640; shot(ps, a[0] + "_fort_near.png");
    ps.capZ = I.hz; ps.capX = ps.def.dockX + ps.def.dockLen - 60; ps.capH = I.walk(ps.capX, I.hz); ps.camX = I.fortX - 640; shot(ps, a[0] + "_fort_far.png");
    System.out.println("ALL OK");
  }
}
