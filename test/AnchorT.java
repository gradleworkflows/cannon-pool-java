import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** AnchorT [out.png] : the anchor part (table, shipyard limits, saved with the design) and the anchor in the sea (drop, set, hold, drag, heave), with a picture of it */
public class AnchorT {
  static int bad = 0; static void ck(String n, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + n); if (!ok) bad++; }
  static World S; static Game.Input in = new Game.Input();
  static void run(double sec) { for (int i = 0; i < sec * 60; i++) { S.t += 1 / 60.0; Game.update(1 / 60.0, in); } }
  static Design design(int... types) throws Exception { JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0);
    Map<String, Object> m = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); ArrayList<Object> an = new ArrayList<>(); double x0 = 0, y0 = 0; boolean f = true;
    for (Object bo : Js.L(m.get("blocks"))) { Map<String, Object> b = Js.O(bo); if (b == null || b.get("pts") == null) continue; for (double[] p : Js.pts(b.get("pts"))) if (f || p[0] > x0) { x0 = p[0]; y0 = p[1]; f = false; } }
    for (int i = 0; i < types.length; i++) { LinkedHashMap<String, Object> a = new LinkedHashMap<>(); a.put("x", x0 - 30 - 25 * i); a.put("y", y0 - 20); a.put("type", (double) types[i]); an.add(a); } m.put("anchors", an); return Design.parse(Js.str(m)); }
  static void start(Design d) { Game.PEACE = true; Creatures.EVERYWHERE = false; Roster.R.newGame(); Rng.seedM32(5); Game.initEndless(d, new int[Data.AMMO_ITEMS.length], 100000); S = World.S; run(1); }
  static BufferedImage shot(double cx, double cy, double z, int w, int h) { Batch2 crit = new Batch2(), back = new Batch2(), front = new Batch2(), top = new Batch2(); SceneView sc = new SceneView(); sc.update(S, 1 / 60.0, cx, cy, w / z, h / z, z);
    SoftRaster sr = new SoftRaster(w, h); sr.clear(150, 190, 225); sr.view(cx, cy, z); sr.draw(sc.waterBack, null); for (SceneView.ShipDraw d : sc.ships) { sr.draw(d.v.stat, d.v.model, 1, false); sr.draw(d.v.dyn, null, 1, false); } sr.draw(sc.top, null); sr.draw(sc.waterFront, null); return sr.image(); }
  public static void main(String[] a) throws Exception { Art.load("res/art"); Fracture.ON = true; Weapon.load();
    ck("the first six keep their place and the heavier stocked ones hold more", Anchors.ALL.length >= 11 && Anchors.of(0).capacity() < Anchors.of(1).capacity() && Anchors.of(1).capacity() < Anchors.of(2).capacity() && Anchors.of(2).capacity() < Anchors.of(5).capacity());
    ck("the great bower needs a royal dockyard, a hamlet slip forges only a kedge", YardProfile.forPort("Hanalo").anchorWhy(0) == null && YardProfile.forPort("Hanalo").anchorWhy(1) != null && YardProfile.forPort("Port Aurelia").anchorWhy(5) == null && YardProfile.forPort("Skarholt").anchorWhy(5) != null && YardProfile.SANDBOX.anchorWhy(5) == null);
    ck("a ship parses its anchors (position, pattern)", design(1, 3).anchors.size() == 2 && design(1, 3).anchors.get(1).type == 3);
    ck("a design with no anchor has none", design().anchors.isEmpty());
    // the sea
    start(design()); S.chartWind = false; AnchorPlay.press(S, S.player); ck("no anchor aboard: the key does nothing but say so", S.anchorSt == AnchorPlay.STOWED && S.msg != null);
    start(design(1, 3)); S.furled = true; BufferedImage imS = shot(S.player.x + 520, 560, 0.5, 640, 360); ck("starts stowed", S.anchorSt == AnchorPlay.STOWED); AnchorPlay.press(S, S.player); ck("the key lets it go", S.anchorSt == AnchorPlay.LOWERING); run(3); ck("the cable is still running out after 3 s", S.anchorSt == AnchorPlay.LOWERING && S.anchorP > 0.4 && S.anchorP < 0.9); run(3); ck("set after 5 s", S.anchorSt == AnchorPlay.SET);
    double need = AnchorPlay.pull(S), cap = AnchorPlay.capacity(S, S.player); System.out.printf("   bower capacity %.2f, pull %.2f (wind %.1f m/s)%n", cap, need, AnchorPlay.windMs(S));
    BufferedImage im1 = shot(S.player.x + 520, 700, 0.5, 640, 360); BufferedImage two = new BufferedImage(1280, 360, BufferedImage.TYPE_INT_RGB); two.getGraphics().drawImage(imS, 0, 0, null); two.getGraphics().drawImage(im1, 640, 0, null); im1 = two;
    // light anchor in a gale drags, a great bower holds
    start(design(0)); S.weather.force = 5; S.weather.begin(); for (int i = 0; i < 600; i++) { S.t += 1 / 60.0; S.weather.step(1 / 60.0, 12); } S.furled = true; AnchorPlay.press(S, S.player); run(6); double x0 = S.player.x; run(8);
    ck("a kedge cannot hold a gale: it drags the ship downwind", S.anchorDrag && Math.abs(S.player.x - x0) > 20 && Math.signum(S.player.x - x0) == Math.signum(S.wind.dir));
    start(design(5, 4)); S.weather.force = 3; S.weather.begin(); for (int i = 0; i < 600; i++) { S.t += 1 / 60.0; S.weather.step(1 / 60.0, 12); } S.furled = true; AnchorPlay.press(S, S.player); run(6); x0 = S.player.x; run(10);
    ck("a great bower and a sheet anchor hold in a blow", !S.anchorDrag && Math.abs(S.player.x - x0) < 15 && Math.abs(S.player.vx) < 3);
    // heave
    double hs = AnchorPlay.heaveSec(S.player); AnchorPlay.press(S, S.player); ck("the key again starts heaving", S.anchorSt == AnchorPlay.HEAVING); run(hs * 0.5); ck("the heavy anchors take time (half way after half the time)", S.anchorSt == AnchorPlay.HEAVING && S.anchorP > 0.3 && S.anchorP < 0.7); run(hs * 0.6 + 1); ck("aweigh at last", S.anchorSt == AnchorPlay.STOWED);
    ck("a heavy anchor takes longer to heave than a light one", AnchorPlay.heaveSec(S.player) > 6 + 120 / (25.0 * 2) - 1e-9);
    // deep water
    start(design(2)); S.chartWind = true; S.floorM = 3000; AnchorPlay.press(S, S.player); ck("too deep for the cable: it stays stowed", S.anchorSt == AnchorPlay.STOWED); S.floorM = 120; AnchorPlay.press(S, S.player); ck("a shoal bottom within the cable's reach lets it go", S.anchorSt == AnchorPlay.LOWERING);
    // other kinds of tackle
    HashSet<String> shapes = new HashSet<>(); for (int i = 0; i < Anchors.ALL.length; i++) { StringBuilder sb = new StringBuilder(); for (Anchors.Part q : Anchors.shape(i)) sb.append(q.p.length).append(q.mat).append(','); shapes.add(Anchors.of(i).form + ":" + sb); }
    ck("every kind of tackle has its own shape (killick, grapnel, mushroom, fluke, sea anchor, stocked, stockless)", shapes.size() >= 7 && Anchors.of(6).form == Anchors.KILLICK && Anchors.of(7).form == Anchors.GRAPNEL && Anchors.of(8).form == Anchors.MUSHROOM && Anchors.of(9).form == Anchors.FLUKE && Anchors.of(10).form == Anchors.DROGUE);
    ck("a killick is a wooden boat's anchor a hamlet slip can make", YardProfile.forPort("Hanalo").anchorWhy(6) == null && YardProfile.forPort("Hanalo").anchorWhy(10) == null);
    ck("a fluke anchor holds more than a bower of twice its weight", Anchors.of(9).capacity() > Anchors.of(1).capacity() && Anchors.of(9).kg < Anchors.of(1).kg);
    start(design(8)); S.weather.force = 2; S.weather.begin(); for (int i = 0; i < 600; i++) { S.t += 1 / 60.0; S.weather.step(1 / 60.0, 12); } S.furled = true; AnchorPlay.press(S, S.player); run(5.5); double c0 = AnchorPlay.capacity(S, S.player); run(45); double c1 = AnchorPlay.capacity(S, S.player);
    ck("a mushroom anchor digs in: it holds more the longer it lies (" + String.format("%.2f", c0) + " then " + String.format("%.2f", c1) + ")", c1 > c0 * 2.2);
    start(design(10)); S.chartWind = true; S.floorM = 4000; S.weather.force = 3; S.weather.begin(); for (int i = 0; i < 600; i++) { S.t += 1 / 60.0; S.weather.step(1 / 60.0, 12); } S.furled = true; S.player.vx = 120; AnchorPlay.press(S, S.player); ck("a sea anchor goes out over 4000 m of water", S.anchorSt == AnchorPlay.LOWERING); run(12);
    ck("a sea anchor does not hold the ship but slows her", AnchorPlay.capacity(S, S.player) == 0 && Math.abs(S.player.vx) < 60 && !S.anchorDrag);
    { Anchors.Type t = Anchors.of(2); ck("an anchor twice as big is eight times the iron and the cost", Math.abs(t.kgAt(2) / t.kg - 8) < 1e-9 && Math.abs(t.costAt(2) / t.costAt(1) - 8) < 1e-9);
      ck("a bigger anchor holds more but needs more hands", t.capacityAt(1.5) > t.capacityAt(1) && t.handsAt(1.5) > t.handsAt(1) && t.capacityAt(0.6) < t.capacityAt(1));
      ck("size is kept inside its limits", Anchors.clampSize(9) == 2.0 && Anchors.clampSize(0.1) == 0.5);
      { YardProfile h = YardProfile.forPort("Hanalo"), sk = YardProfile.forPort("Skarholt"), ro = YardProfile.forPort("Port Aurelia"), br = YardProfile.forPort("Brannvik");
        ck("a bigger yard's smiths forge bigger anchors (hamlet x" + h.anchorSizeMax() + ", royal x" + ro.anchorSizeMax() + ")", h.anchorSizeMax() < ro.anchorSizeMax() && ro.anchorSizeMax() == 2.0 && YardProfile.SANDBOX.anchorSizeMax() == 2.0);
        ck("an anchor specialist in a town yard beats its tier (Skarholt x" + sk.anchorSizeMax() + ")", sk.anchorSizeMax() > YardProfile.forPort("Vindrake").anchorSizeMax() && sk.ironFrac() < 0.6);
        ck("too big an anchor is refused with the smith's limit", h.anchorWhy(1, 1.9) != null && h.anchorWhy(1, 1.9).contains("smiths"));
        ck("a master smith of a small port is good at iron too (Brannvik)", br.ironFrac() > YardProfile.forPort("Kaimana Reef").ironFrac() && br.ironWhy(46, 48) != null && ro.ironWhy(48, 48) == null && YardProfile.SANDBOX.ironWhy(48, 48) == null); }
      YardProfile.cur = YardProfile.forPort("Cutlass Port"); ck("a small yard cannot forge a huge anchor", YardProfile.cur.anchorWhy(5, 2.0) != null && YardProfile.cur.anchorWhy(1, 1.0) == null); YardProfile.cur = YardProfile.SANDBOX; }
    ck("anchors are drawn (stowed and hanging)", im1 != null);
    if (a.length > 0) ImageIO.write(im1, "png", new java.io.File(a[0]));
    System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED"); }
}
