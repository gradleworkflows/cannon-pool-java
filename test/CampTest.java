import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.Graphics2D; import java.awt.RenderingHints; import java.nio.file.*; import java.util.*;
/** the campaign: the chart (safe waters only), the sea start with no enemy, the arrow and the chart table. CampTest outPrefix */
public class CampTest {
  static void must(boolean ok, String what) { if (!ok) { System.out.println("FAIL " + what); System.exit(1); } System.out.println("ok   " + what); }
  static void run(Battle bt, InputState in, int n) { for (int i = 0; i < n; i++) bt.frame(1 / 60.0, in); }
  static void png(Ui ui, String out, boolean world, Battle bt) throws Exception {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(10, 14, 30); sr.view(640, 360, 1);
    if (world) { sr.view(bt.scene.camX, bt.scene.camY, bt.scene.zoom); sr.draw(bt.scene.waterBack, null); for (SceneView.ShipDraw d : bt.scene.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); } sr.draw(bt.scene.waterFront, null); sr.view(640, 360, 1); }
    sr.draw(ui.rects, null); java.awt.image.BufferedImage im = sr.image(); Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); ui.fitTexts(); for (Ui.Text t : ui.texts) PFont.draw(g, t);
    javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Rng.seedM32(9); Weapon.load(); Roster.R.newGame();
    // ---- the chart
    MapScreen m = new MapScreen(); must(m.ports.size() == 26, "26 ports in the world: " + m.ports.size());
    m.camp = new Campaign(); m.built.add("aurelia"); m.camp.hasMap = true; MapScreen.Port au = m.at("Port Aurelia"), sc = m.at("Valdemar Quay"), far = m.at("Al-Mirsad"); m.camp.x = (au.gx + 0.5) * 20; m.camp.y = (au.gy + 0.5) * 20; int sh = 0; for (MapScreen.Port q : m.ports) if (m.shown(q)) sh++; System.out.println("ports on the basic chart: " + sh); must(au != null && sc != null && far != null, "ports found");
    m.select(sc); must(m.route != null, "a way to San Corvane through safe water, " + String.format("%.1f", MapScreen.days(m.routeLen)) + " days");
    boolean allSafe = true; for (double[] c : m.route.pts) if (Math.hypot(c[0] - sc.x, c[1] - sc.y) > 24 && Math.hypot(c[0] - m.camp.x, c[1] - m.camp.y) > 24) { boolean s1 = m.safe((int) (c[0] / 20), (int) (c[1] / 20)); if (!s1) System.out.println("  unsafe at " + (int) c[0] + "," + (int) c[1]); allSafe &= s1; } must(allSafe && !m.route.danger, "every point of the route is safe water (" + m.route.pts.size() + " points, " + (int) m.route.len + " units)");
    { double crow = Math.hypot(sc.x - m.camp.x, sc.y - m.camp.y); must(m.route.len >= crow - 1 && m.route.len < crow * 2.2, "the route is no longer than twice the crow-flies line (" + (int) m.route.len + " vs " + (int) crow + ")");
      double turn = 0; for (int i = 2; i < m.route.pts.size(); i++) { double[] p0 = m.route.pts.get(i - 2), p1 = m.route.pts.get(i - 1), p2 = m.route.pts.get(i); double a1 = Math.atan2(p1[1] - p0[1], p1[0] - p0[0]), a2 = Math.atan2(p2[1] - p1[1], p2[0] - p1[0]); double d = Math.abs(a2 - a1); if (d > Math.PI) d = 2 * Math.PI - d; turn = Math.max(turn, d); } must(turn < 0.6, "no sharp corners in the line (largest turn " + (int) Math.toDegrees(turn) + " deg per 5 units)"); }
    { MapScreen.Port tgt = m.at("Castelrey"); m.select(tgt); double rl0 = m.routeLen; m.sailing = true; m.prog = 0; m.dt = 0.05; m.camp.where = "sea"; double d0 = m.camp.days; String r = null; int n = 0; while (r == null && m.sailing && n++ < 5000) { r = m.frame(new Ui(), 0, 0, false, false, -1); if (n == 16) { Ui u3 = new Ui(); m.icon = false; m.frame(u3, 0, 0, false, false, -1); png(u3, a[0] + "_sailing.png", false, null); } }
      must(r == null && !m.sailing && Math.hypot(m.camp.x - tgt.x, m.camp.y - tgt.y) < 2 || r != null, "the ship sailed along the line to the port (" + n + " frames, " + String.format("%.2f", m.camp.days - d0) + " days)");
      must(m.camp.days - d0 > 0.5 && Math.abs((m.camp.days - d0) - MapScreen.days(rl0)) < 0.2, "days passed while sailing");
      m.camp.x = (au.gx + 0.5) * 20; m.camp.y = (au.gy + 0.5) * 20; m.camp.where = "sea"; m.select(null); }
    { m.goTo(m.camp.x + 160, m.camp.y); must(m.goal != null && m.route != null, "a click on open water makes a route"); m.sailing = false; m.goal = null; m.route = null;
      m.dt = 0.05; m.steerX = 1; m.steerY = 0; double x0 = m.camp.x; for (int i = 0; i < 20; i++) m.frame(new Ui(), 0, 0, false, false, -1); m.steerX = 0; must(m.camp.x > x0 + 50, "steering by hand moves the ship"); m.camp.x = x0; }
    { m.steerX = 0; m.camp.x = 20 * 5 + 10; m.camp.y = 20 * 5 + 10; m.steerX = -1; m.camp.where = "sea"; for (int i = 0; i < 80; i++) m.frame(new Ui(), 0, 0, false, false, -1); m.steerX = 0; must(m.sea((int) (m.camp.x / 20), (int) (m.camp.y / 20)), "the helm cannot run the ship onto land"); m.camp.x = (au.gx + 0.5) * 20; m.camp.y = (au.gy + 0.5) * 20; }
    m.select(far); System.out.println("Al-Mirsad route " + (m.route == null ? "none" : String.format("%.1f days", MapScreen.days(m.routeLen))));
    m.select(sc); Ui ui = new Ui(); String act = m.frame(ui, 100, 100, false, false, -1); png(ui, a[0] + "_map.png", false, null);
    m.select(au); ui = new Ui(); m.frame(ui, 0, 0, false, false, -1); must(m.route != null, "route to the home port exists");
    // ---- a campaign Battle: peace, night, the arrow
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Map<String, Object> dm = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(dm); String dj = Js.str(dm);
    Game.PEACE = true; Battle probe = new Battle(Design.parse(dj), inv.clone(), sa.getInt("invCap")); run(probe, new InputState(), 5); Squad sq0 = World.S.player.squad; double[] wn = sq0.nav.nodes.get(sq0.wheelNode); double wx = wn[0], wy = wn[1];
    Design d = Design.parse(dj); Design.Room rm = new Design.Room(); rm.type = "cartography"; rm.pts = new double[][] { { wx - 260, wy - 60 }, { wx - 120, wy - 60 }, { wx - 120, wy + 40 }, { wx - 260, wy + 40 } }; rm.box(); d.rooms.add(rm);
    Battle bt = new Battle(d, inv.clone(), sa.getInt("invCap")); bt.campaign = true; bt.arrowOn = true; bt.scene.sky = true; bt.scene.hour = 21.5; InputState in = new InputState();
    run(bt, in, 700); World S = World.S; int foes = 0; for (Body b : S.bodies) if (b.team == 1) foes++; must(foes == 0 && S.bodies.size() == 1, "no opponent at sea (bodies " + S.bodies.size() + ")");
    must(bt.cartoRoom() != null, "ship has a cartography room"); in.helm = true; run(bt, in, 2); in.helm = false; run(bt, in, 2); Squad sq = S.player.squad; Crew c = sq.captain; must(!sq.helm, "captain left the helm");
    run(bt, in, 1); png(bt.ui, a[0] + "_arrow.png", true, bt);
    in.use = true; run(bt, in, 1); in.use = false; must(bt.action == null, "G at the wheel does not open the chart"); 
    in.walkL = true; in.run = true; for (int i = 0; i < 900 && !(rm.contains(c.x, c.y) || rm.contains(c.x, c.y - 24)); i++) run(bt, in, 1); in.walkL = false; run(bt, in, 10);
    must(rm.contains(c.x, c.y) || rm.contains(c.x, c.y - 24), "captain walked into the cartography room (x " + (int) c.x + ")"); png(bt.ui, a[0] + "_inroom.png", true, bt);
    in.use = true; run(bt, in, 1); in.use = false; must("map".equals(bt.action), "G in the cartography room opens the chart");
    { boolean okI = ShipIcon.make(bt.scene, World.S.player); must(okI && ShipIcon.w > 20, "the ship icon rendered (" + ShipIcon.w + "x" + ShipIcon.h + ")"); java.nio.file.Files.write(java.nio.file.Paths.get(a[0] + "_icon.png"), Art.tex(ShipIcon.KEY).png); m.icon = true; m.camp.where = "sea"; m.select(sc); Ui u2 = new Ui(); m.frame(u2, 0, 0, false, false, -1); png(u2, a[0] + "_mapship.png", false, null); }
    // a ship without a room gets the CHART button
    Battle nb = new Battle(Design.parse(dj), inv.clone(), sa.getInt("invCap")); nb.campaign = true; run(nb, in, 3); must(nb.cartoRoom() == null, "no room"); nb.frame(1 / 60.0, in);
    in.mouse = false; in.cx = 272; in.cy = 17; in.mouse = true; run(nb, in, 1); in.mouse = false; run(nb, in, 1); must("map".equals(nb.action), "the CHART button opens the chart when the ship has no cartography room");
    // the campaign save
    Campaign cp = new Campaign(); cp.hasMap = true; cp.where = "Port Aurelia"; Campaign c2 = Campaign.fromJson(cp.toJson()); must(c2.hasMap && c2.where.equals("Port Aurelia") && !c2.atSea(), "campaign JSON round trip");
    System.out.println("done");
  }
}
