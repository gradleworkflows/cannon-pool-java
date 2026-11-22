import cp.*; import cp.draw.*; import cp.app.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
/** ForgeTest out_prefix : the forge screen driven by clicks, the numbers, casting, the calendar, saving, the shop's metals and the gun drawn on a ship */
public class ForgeTest {
  static final double CXW = 306;
  static Yard y; static YIn in; static Ui ui = new Ui(); static int fails = 0; static String pre;
  static void frame() { y.in = in; y.update(0.016); ui.clear(); y.draw(ui); in.endFrame(); }
  static void mouse(double x, double yy, boolean down) { boolean was = in.down; in.mx = x; in.my = yy; in.pressed = down && !was; in.released = !down && was; in.down = down; frame(); }
  static void click(double x, double yy) { mouse(x, yy, false); mouse(x, yy, true); mouse(x, yy, false); }
  static void drag(double x0, double y0, double x1, double y1) { mouse(x0, y0, false); mouse(x0, y0, true); for (int i = 1; i <= 8; i++) mouse(x0 + (x1 - x0) * i / 8, y0 + (y1 - y0) * i / 8, true); mouse(x1, y1, false); }
  static void check(String what, boolean ok) { System.out.println((ok ? "ok   " : "FAIL ") + what); if (!ok) fails++; }
  static void shot(Ui u, String name) {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(u.rects, null);
    java.awt.image.BufferedImage im = sr.image(); java.awt.Graphics2D g = im.createGraphics(); g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    u.fitTexts(); for (Ui.Text t : u.texts) PFont.draw(g, t);
    try { javax.imageio.ImageIO.write(im, "png", new java.io.File(pre + "_" + name + ".png")); } catch (java.io.IOException e) { throw new RuntimeException(e); } }
  public static void main(String[] a) throws Exception {
    pre = a[0]; Art.load("res/art"); Weapon.load(); Rng.seedM32(5); Yard.SYNC_ANALYSIS = true; Roster R = Roster.R; R.newGame(); Shop.INFINITE = true;
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); final String starter = r.get("ships").get(0).get("design").toJson(JsonWriter.OutputType.json);
    Yard.Host h = new Yard.Host() { public void saveGallery(String j) {} public void saveCurrent(String j) {} public void sail(Map<String, Object> d) {} public void exit() {} public int importShips(Gallery g) { return 0; } public Map<String, Object> starter() { return Js.O(Js.parse(starter)); } };
    in = new YIn(); y = new Yard(h); frame(); frame(); y.forgeOn(); frame(); check("the forge opens", y.forgeIsOn()); shot(ui, "1_empty");
    click(84, 429); frame(); check("a template makes a design: " + Forge.GUNS.size(), Forge.GUNS.size() == 1 && Forge.GUNS.get(0).slot == 12 && Data.CANNONS[12] != null && Data.CANNONS[12].forged);
    Forge.Gun g = Forge.GUNS.get(0); Data.Cannon c = Data.CANNONS[12]; Forge.Stats s0 = Forge.stats(g);
    check(String.format("the culverin template is a culverin: mass %.3f speed %.2f cal %.2f", s0.mass, s0.spd, s0.cal), Math.abs(s0.mass - 0.025) < 0.002 && Math.abs(s0.spd - 1) < 0.05 && Math.abs(s0.cal - 1) < 0.01);
    shot(ui, "2_culverin");
    double r0 = g.prof.get(4)[1]; drag(486, 188, 486, 150); check("dragging a point changes the profile: r " + r0 + " -> " + g.prof.get(4)[1], g.prof.get(4)[1] > r0 + 3);
    Forge.Stats s1 = Forge.stats(g); check(String.format("a fatter barrel is heavier (%.3f -> %.3f) and stronger (%.0f -> %.0f)", s0.mass, s1.mass, s0.safeP, s1.safeP), s1.mass > s0.mass * 1.5 && s1.safeP >= s0.safeP);
    int pts = g.prof.size(); click(560, 221 - (int) (g.r(29) * 8)); check("clicking the outline adds a point: " + pts + " -> " + g.prof.size(), g.prof.size() == pts + 1);
    mouse(0, 0, false); in.rpressed = true; in.mx = 560; in.my = 221 - (int) (g.r(29) * 8); frame(); check("right-click on a point removes it", g.prof.size() == pts);
    // a wall too thin is refused
    Forge.Gun thin = g.copy(); thin.prof.get(4)[1] = 2.3; Forge.Stats st = Forge.stats(thin); check("a wall thinner than the limit cannot be cast: " + st.problem, !st.ok);
    Forge.Gun big = g.copy(); big.bore = 12; check("a bore wider than the wall allows is refused: " + Forge.stats(big).problem, !Forge.stats(big).ok);
    // metals
    double[] sp = new double[4]; for (int m = 0; m < 4; m++) { Forge.Gun q = Forge.template(2); q.metal = Forge.METALS[m].id; Forge.Stats z = Forge.stats(q); sp[m] = z.safeP; } check(String.format("steel is stronger than bronze than iron (%.0f %.0f %.0f %.0f)", sp[0], sp[1], sp[2], sp[3]), sp[3] > sp[2] && sp[2] > sp[1] && sp[1] > sp[0]);
    // casting
    Forge.Gun cg = Forge.add(Forge.template(0)); R.metal.clear(); Shop.INFINITE = false; R.gold = 0; String rr = R.cast(cg, 2); check("no metal and no gold, no cast: " + rr, !rr.isEmpty() && R.forgeQ.isEmpty()); Shop.INFINITE = true; R.metal.clear();
    R.addMetal("iron", 100); rr = R.cast(cg, 2); double[] nd = Forge.need(cg, 2); check("with metal it casts and takes " + (int) nd[0] + " quintals (left " + (int) R.metalOf("iron") + ")", rr.isEmpty() && R.forgeQ.size() == 1 && Math.abs(R.metalOf("iron") - (100 - nd[0])) < 1e-6 && cg.locked);
    shot(ui, "3_casting");
    R.tick(1); check("it is not ready after one day", R.ready.isEmpty()); R.tick(Forge.daysFor(cg, 2)); check("after the forge days the guns are ready (" + R.ready + ") and the news says so", R.ready.getOrDefault(cg.slot, 0) == 2 && R.news.stream().anyMatch(n -> n.contains("forge finished")) && R.forgeQ.isEmpty());
    // save and load
    R.metal.put("bronze", 12.5); Forge.byId(cg.id).powder = "smokeless"; Forge.byId(cg.id).fill = 0.35; Forge.byId(cg.id).ball = 3.5; Forge.byId(cg.id).allow = 5; Forge.byId(cg.id).cx1 = 18; String js = R.toJson(); R.forgeQ.clear(); Forge.Gun cg2 = Forge.byId(cg.id); R.cast(cg2, 1);
    js = R.toJson(); Roster R2 = new Roster(); check("a new Roster wipes the forge", Forge.GUNS.isEmpty()); R2.fromJson(js); Roster.R = R2;
    check("loading brings the designs, the guns types, the queue and the metal back", Forge.GUNS.size() == 2 && Data.CANNONS[cg.slot] != null && R2.forgeQ.size() == 1 && Math.abs(R2.metalOf("bronze") - 12.5) < 1e-9 && Forge.byId(cg.id).made == 2 && Forge.byId(cg.id).locked && R2.ready.getOrDefault(cg.slot, 0) == 2);
    Forge.Gun lg = Forge.byId(cg.id); check("the charge, the shot and the ratings are saved (" + lg.powder + " " + lg.fill + " " + lg.ball + " " + lg.allow + " " + lg.cx1 + ")", lg.powder.equals("smokeless") && Math.abs(lg.fill - 0.35) < 1e-9 && Math.abs(lg.ball - 3.5) < 1e-9 && lg.allow == 5 && Math.abs(lg.cx1 - 18) < 1e-9 && Data.CANNONS[lg.slot].allow == 5);
    // the powder, the fill and the shot
    Forge.Gun pg = Forge.template(0); Forge.Stats p0 = Forge.stats(pg); pg.powder = "smokeless"; Forge.Stats p1 = Forge.stats(pg); pg.powder = "guncotton"; Forge.Stats p2 = Forge.stats(pg);
    check(String.format("stronger powder: more pressure (%.0f < %.0f < %.0f) and more speed (%.2f < %.2f < %.2f)", p0.pk, p1.pk, p2.pk, p0.spd, p1.spd, p2.spd), p0.pk < p1.pk && p1.pk < p2.pk && p0.spd < p1.spd && p1.spd < p2.spd);
    check(String.format("guncotton in a cast-iron culverin bursts (%.2f)", p2.burst), p2.burst >= 0.99 && p0.burst == 0);
    pg = Forge.template(0); pg.fill = 0.3; Forge.Stats f1 = Forge.stats(pg); pg.fill = 0.9; Forge.Stats f2 = Forge.stats(pg); check(String.format("more powder: more pressure and speed (%.0f/%.2f -> %.0f/%.2f), same wall", f1.pk, f1.spd, f2.pk, f2.spd), f2.pk > f1.pk * 2.5 && f2.spd > f1.spd);
    pg = Forge.template(0); pg.cx1 = 40; Forge.Stats c1 = Forge.stats(pg); check(String.format("a longer charge is a bigger bang (%.2f -> %.2f)", p0.bang, c1.bang), c1.bang != p0.bang && c1.safeP != p0.safeP);
    pg = Forge.template(0); pg.ball = pg.bore * 0.6; Forge.Stats b1 = Forge.stats(pg); pg.ball = pg.bore * 0.98; Forge.Stats b2 = Forge.stats(pg);
    check(String.format("a smaller ball: weaker blow (power %.2f vs %.2f), a tight one jams more (%.2f%% vs %.2f%%)", b1.dmg, b2.dmg, b1.clog * 100, b2.clog * 100), b1.dmg < b2.dmg && b2.clog > b1.clog * 3);
    pg = Forge.template(0); check("a new culverin design is rated like a culverin: round, chain, bar", pg.allow == (1 | 4 | 64)); pg = Forge.template(3); check("the mortar template is rated for explosives", (pg.allow & (8 | 16 | 32)) == (8 | 16 | 32));
    pg = Forge.template(0); pg.allow = 0; check("a gun rated for nothing cannot be cast", !Forge.stats(pg).ok);
    // the new controls on the forge screen
    click(223, 463); frame(); Forge.Gun mg = Forge.GUNS.get(Forge.GUNS.size() - 1); check("the mortar template is the new design: " + mg.name, mg.name.startsWith("Custom mortar"));
    click(616, 446); frame(); check("click Guncotton", mg.powder.equals("guncotton")); click(863, 446); frame(); click(863, 446); frame(); check(String.format("fill + twice (%.2f)", mg.fill), Math.abs(mg.fill - 0.45) < 1e-9);
    click(671, 480); frame(); check("the HEAVY toggle switches it off (allow " + mg.allow + ")", (mg.allow & 2) == 0); click(365, 480); frame(); check(String.format("shot - (%.1f px)", mg.ball), mg.ball < 7.2 - 0.05 && mg.ball > 6);
    shot(ui, "5_charge");
    Forge.Gun hg = Forge.template(0); hg.prof.clear(); double[][] hp = { { 0, 10 }, { 8, 30 }, { 20, 50 }, { 40, 55 }, { 300, 40 }, { 340, 36 } }; for (double[] q : hp) hg.prof.add(q); hg.bore = 40; hg.breech = 40; hg.trun = 150; hg.cx0 = -1; hg.cx1 = -1; hg.metal = "steel";
    Forge.Stats hs = Forge.stats(hg); check(String.format("twice the Rodman (340 x 110 px) can be cast, and is very dear (%.0f gold, %.0f days)", hs.gold, hs.days), hs.ok && hs.gold > 100000);
    hg.prof.get(5)[0] = 341; check("longer than 340 is refused: " + Forge.stats(hg).problem, !Forge.stats(hg).ok); hg.prof.get(5)[0] = 340; hg.prof.get(3)[1] = 56; check("wider than 110 is refused: " + Forge.stats(hg).problem, !Forge.stats(hg).ok);
    // the wall control
    click(223, 463); frame(); Forge.Gun wgl = Forge.GUNS.get(Forge.GUNS.size() - 1); double wr0 = wgl.prof.get(2)[1]; click(CXW + 222 + 14, 58 + 326 - 28 + 11); frame(); check(String.format("WALL + thickens the barrel (%.1f -> %.1f)", wr0, wgl.prof.get(2)[1]), wgl.prof.get(2)[1] > wr0 + 0.4);
    click(CXW + 190 + 14, 58 + 326 - 28 + 11); frame(); click(CXW + 190 + 14, 58 + 326 - 28 + 11); frame(); check(String.format("WALL - thins it (%.1f)", wgl.prof.get(2)[1]), wgl.prof.get(2)[1] < wr0 - 0.4);
    // typed numbers and a custom bore
    mg = Forge.GUNS.get(Forge.GUNS.size() - 1); double bwas = mg.bore; click(421, 412); frame(); for (int q = 0; q < 4; q++) { in.edge.add(8); frame(); } in.typed.append("9.5"); frame(); in.edge.add(10); frame(); check(String.format("typing 9.5 in the BORE box (was %.1f): %.1f", bwas, mg.bore), Math.abs(mg.bore - 9.5) < 1e-9);
    click(421, 480); frame(); for (int q = 0; q < 4; q++) { in.edge.add(8); frame(); } in.typed.append("6.5"); frame(); in.edge.add(10); frame(); check(String.format("typing 6.5 in the SHOT box: %.1f", mg.ball), Math.abs(mg.ball - 6.5) < 1e-9);
    click(306 + 262 + 60, 58 + 326 - 28 + 11); frame(); check("CUSTOM BORE makes a bore profile of 3 points: " + mg.bp.size(), mg.bp.size() == 3); mg.bp.get(1)[1] = mg.bore * 1.25; mg.bp.get(2)[1] = mg.bore * 0.8; Forge.rebuild(mg); frame(); shot(ui, "6_custom");
    Forge.Gun cb = Forge.template(0); double e0 = Forge.stats(cb).spd; cb.bp.add(new double[] { 6, 4.4 }); cb.bp.add(new double[] { 20, 4.4 }); cb.bp.add(new double[] { 64, 3.0 }); Forge.Stats sb = Forge.stats(cb);
    check(String.format("a choked muzzle (3.0) takes the ball down: shot %.2f (max %.2f), windage %.0f%%", cb.ball, 3.0 * 0.99, sb.wind * 100), cb.ball <= 3.0 * 0.99 + 1e-9 && sb.ok);
    cb = Forge.template(0); cb.bp.add(new double[] { 6, 7 }); cb.bp.add(new double[] { 20, 7 }); cb.bp.add(new double[] { 64, 4.4 }); Forge.Stats sw = Forge.stats(cb); Forge.Stats s00 = Forge.stats(Forge.template(0));
    check(String.format("a wide powder chamber (7 against 4.4) leaves a thinner wall: safe pressure %.0f against %.0f, more powder area %.0f against %.0f", sw.safeP, s00.safeP, sw.area, s00.area), sw.safeP < s00.safeP && sw.area > s00.area);
    cb = Forge.template(0); cb.bp.add(new double[] { 6, 4.4 }); cb.bp.add(new double[] { 30, 4.4 }); cb.bp.add(new double[] { 64, 4.4 }); cb.bp.get(1)[1] = 2.0; Forge.Stats s2 = Forge.stats(cb); check(String.format("a pinched bore in the middle (2.0) holds the ball to it (%.2f)", cb.ball), cb.ball <= 1.98 + 0.001 || cb.minBd(cb.cx1, cb.len()) > 2.0);
    Forge.Gun sv = Forge.add(Forge.template(0)); sv.bp.add(new double[] { 6, 4.4 }); sv.bp.add(new double[] { 20, 5.0 }); sv.bp.add(new double[] { 64, 4.0 }); Forge.rebuild(sv); String js2 = Roster.R.toJson(); Roster R3 = new Roster(); R3.fromJson(js2); Roster.R = R3; Forge.Gun sv2 = Forge.byId(sv.id);
    check("a custom bore is saved and loaded (" + (sv2 == null ? -1 : sv2.bp.size()) + " points, bore " + (sv2 == null ? 0 : sv2.bore) + ")", sv2 != null && sv2.bp.size() == 3 && Math.abs(sv2.bd(64) - 4.0) < 1e-9); Roster.R = R2;
    // the shop sells the metals
    Inventory inv = new Inventory(); Shop.Item iron = null; for (Shop.Item it : Shop.items(Shop.GOODS)) if (it.id.equals("m:iron")) iron = it; check("the shop's GOODS tab sells metals: " + Shop.items(Shop.GOODS).size(), iron != null && Shop.items(Shop.GOODS).size() == 4);
    double have0 = R2.metalOf("iron"); Shop.buy(iron, 50, inv); check("buying metal fills the hold", Math.abs(R2.metalOf("iron") - have0 - 50) < 1e-9); Shop.sell(iron, 10, inv); check("selling takes it out", Math.abs(R2.metalOf("iron") - have0 - 40) < 1e-9);
    boolean listed = false; for (Shop.Item it : Shop.items(Shop.HEAVY)) if (Data.CANNONS[it.type].forged) listed = true; check("forged guns are not for sale in the heavy tab", !listed);
    // the gun on a ship: drawn, in a deck, firing numbers sane
    Ui u = new Ui(); u.rect(0, 0, 1280, 720, new double[] { 40, 70, 100 }, 255); int[] slots = { 12, 13, 14 }; double xx = 160;
    for (int sl : slots) { if (Data.CANNONS[sl] == null) continue; GfxShip.cannon(u.rects, xx, 400, -20, sl, 0, (x, yy) -> new double[] { x * 3 - 200 + 0, yy * 3 - 800 }, 1, 0, -1, null); xx += 140; }
    shot(u, "4_onship"); check("the gun draws on a ship without errors", true);
    Data.Cannon fc = Data.CANNONS[cg.slot]; check(String.format("the gun type has sane numbers: len %.0f wid %.1f dmg %.2f spd %.2f reload %.2f ph %.0f", fc.len, fc.wid, fc.dmg, fc.spd, fc.reload, fc.ph), fc.len > 10 && fc.wid > 4 && fc.dmg > 0.5 && fc.spd > 0.5 && fc.ph >= 3);
    System.out.println(fails == 0 ? "ALL OK" : fails + " FAILED"); System.exit(fails);
  }
}
