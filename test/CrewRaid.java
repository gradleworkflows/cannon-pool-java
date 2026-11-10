import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** CrewRaid out_prefix [shipIndex] : the real Battle; the enemy is moved alongside and weakened, the RAID goes, boarders jump or climb, fight and capture the ship */
public class CrewRaid {
  static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  static int fails = 0; static void ok(boolean c, String m) { System.out.println((c ? "ok   " : "FAIL ") + m); if (!c) fails++; }
  public static void main(String[] args) throws Exception {
    Art.load("res/art"); Rng.seedM32(321); JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(args.length > 1 ? Integer.parseInt(args[1]) : 0);
    JsonValue iv = sa.get("inv"); int[] inv = new int[iv.size]; for (int i = 0; i < inv.length; i++) inv[i] = iv.get(i).asInt();
    Battle bt = new Battle(withBeds(sa.get("design")), inv, sa.getInt("invCap"), withBeds(r.get("ships").get(args.length > 2 ? Integer.parseInt(args[2]) : (args.length > 1 ? Integer.parseInt(args[1]) : 0)).get("mirror")), 1500, "A", "B"); InputState in = new InputState();
    World S = World.S; Body p = S.player, e = S.vsEnemy;
    for (Body.Gun gq : e.cannons) gq.alive = false;
    for (int f = 0; f < 5; f++) bt.frame(1.0 / 60, in);
    double dir = e.x > p.x ? 1 : -1; for (int k = 0; k < 6; k++) { e.x += dir * (Raid.gap(p, e) - 70); }
    System.out.println("crew me " + p.squad.crew.size() + " foe " + e.squad.crew.size()); System.out.println("gap " + Raid.gap(p, e) + " deck me " + Raid.deckY(p) + " foe " + Raid.deckY(e) + " climb " + Raid.climb(p, e));
    for (int f = 0; f < 6 * 60; f++) { for (Body.Blk b : e.blocks) b.hp = Math.min(b.hp, b.maxHp * 0.46); e.x += dir * (Raid.gap(p, e) - 70) * 0.2; bt.frame(1.0 / 60, in); }
    System.out.println("over " + S.over + " " + S.result + " sunk " + e.sunk + " squad " + (e.squad != null ? e.squad.living() + " top " + e.squad.top.size() : "null") + " mine " + p.squad.mobile() + " sunkme " + p.sunk);
    ok(e.hullFrac() < 0.5, "enemy hull under half: " + e.hullFrac()); ok(Raid.alongside(p, e), "alongside, gap " + (int) Raid.gap(p, e));
    ok(Raid.target(S, p) == e, "the raid is offered"); int n = Game.raid(); ok(n > 0, n + " sailors sent");
    double[] rel = { 0.0, 0.3, 0.7, 1.2, 2.5, 5, 10, 25 }; int firstFly = -1; int si = 0; BufferedImage out = new BufferedImage(1280, 360 * 4, BufferedImage.TYPE_INT_RGB); BufferedImage out2 = new BufferedImage(1280, 360 * 4, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = out.createGraphics(), g2 = out2.createGraphics();
    int maxFly = 0, maxGuest = 0; boolean captured = false;
    for (int f = 1; f <= 60 * 70; f++) {
      for (Body.Blk b : e.blocks) b.hp = Math.min(b.hp, b.maxHp * 0.46); if (!e.captured && !e.sunk) e.x += dir * (Raid.gap(p, e) - 70) * 0.2;
      bt.frame(1.0 / 60, in); maxFly = Math.max(maxFly, S.flyers.size()); if (e.squad != null) maxGuest = Math.max(maxGuest, e.squad.guests.size());
      if (f == 60 * 30) { int[] md = new int[12], mg = new int[12]; for (Crew c : e.squad.crew) md[c.mode]++; for (Crew c : e.squad.guests) mg[c.mode]++; System.out.println("natives " + Arrays.toString(md) + " guests " + Arrays.toString(mg) + " alarm " + e.squad.alarm); for (int q = 0; q < 3; q++) { Crew n0 = e.squad.crew.get(q); System.out.println("native x " + n0.x + " y " + n0.y + " comp " + e.squad.compOf(n0.here())); } Crew c0 = e.squad.guests.get(0); System.out.println("guest comp " + e.squad.compOf(c0.here()) + " tgt " + (c0.tgtDbg())); System.out.println("guest0 x " + c0.x + " y " + c0.y + " act " + c0.act); }
      if (f == 300) { int[] md = new int[12]; for (Crew c : p.squad.crew) md[c.mode]++; System.out.println("modes " + Arrays.toString(md)); for (Crew c : p.squad.crew) if (c.mode == 9) { System.out.println("raider raid=" + c.raid + " x " + c.x + " y " + c.y + " moving " + c.path.length + " pi " + c.pi + " launchNode " + c.launchNodeDbg() + " alongside " + Raid.alongside(p, e) + " gap " + Raid.gap(p, e)); break; } }
      if (f % 300 == 0) System.out.println("t=" + f / 60 + "s  flying " + S.flyers.size() + "  guests " + e.squad.guests.size() + " (alive " + alive(e.squad.guests) + ")  defenders " + e.squad.living() + "  mine aboard " + p.squad.crew.size() + "  captured " + e.captured + " over " + S.over + " " + S.result);
      if (firstFly < 0 && !S.flyers.isEmpty()) firstFly = f;
      if (firstFly < 0 && f == 60 * 12 && si == 0) { }
      if (firstFly >= 0 && si < rel.length && f == firstFly + (int) Math.round(rel[si] * 60)) {
        double z = 1.4; bt.scene.update(S, 0, (p.x + e.x) / 2, p.y - 20, 1280 / z, 360 / z, z);
        SoftRaster sr = new SoftRaster(1280, 360); sr.clear(150, 200, 235); sr.view(bt.scene.camX, bt.scene.camY, bt.scene.zoom); sr.draw(bt.scene.waterBack, null);
        for (SceneView.ShipDraw d : bt.scene.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
        sr.draw(bt.scene.top, null); sr.draw(bt.scene.puffs, null); sr.draw(bt.scene.waterFront, null); (si < 4 ? g : g2).drawImage(sr.image(), 0, (si % 4) * 360, null); si++;
      }
      if (e.captured) captured = true; if (S.over && S.overT > 3) break;
    }
    { int dead = 0, wat = 0, gst = 0, away = 0, ot = 0; for (Crew c : p.squad.everyone()) { if (c.dead()) dead++; if (c.inWater) wat++; if (c.sq != c.home) gst++; } System.out.println("everyone " + p.squad.everyone().size() + " dead " + dead + " inWater " + wat + " guests " + gst + " out " + p.squad.out.size() + " raiders " + p.squad.raiders.size() + " swimmers " + S.swimmers.size()); }
    for (Crew c : p.squad.out) System.out.println("fell: x " + (int) c.x + " y " + (int) c.y + " raid " + c.raid + " mode " + c.mode + " dead " + c.dead() + " launch " + c.launchNodeDbg());
    ok(maxFly > 0, "boarders were in the air (max " + maxFly + ")"); ok(maxGuest > 0, "boarders landed (max " + maxGuest + ")"); ok(captured, "the ship was captured"); ok("won".equals(S.result), "battle won: " + S.result);
    ImageIO.write(out, "png", new java.io.File(args[0] + "_raid1.png")); ImageIO.write(out2, "png", new java.io.File(args[0] + "_raid2.png")); System.out.println(fails == 0 ? "ALL OK" : "FAIL");
  }
  static int alive(List<Crew> l) { int n = 0; for (Crew c : l) if (!c.dead()) n++; return n; }
}
