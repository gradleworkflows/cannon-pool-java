import cp.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
/** CreatureShot out.png : the sea creatures drawn in a software render: a whale blowing, a shark lunging at a low deck, the colossus swallowing a ship */
public class CreatureShot {
  static World S; static Game.Input in = new Game.Input();
  static void run(double sec) { for (int i = 0; i < sec * 60; i++) { S.t += 1 / 60.0; Game.update(1 / 60.0, in); } }
  static BufferedImage shot(double cx, double cy, double z, int w, int h, double fxT) {
    Batch2 crit = new Batch2(), back = new Batch2(), front = new Batch2(), top = new Batch2(), add = new Batch2(); WaterGfx.draw(back, front, S.water, cx, w / z, z, S.t); CreatureDraw.draw(top, crit, S, cx, w / z);
    for (double[] sh : S.seaHits) Fx.splash(sh[0], sh[1], sh[2], sh[3], sh[4], (int) sh[5], sh[6]); S.seaHits.clear(); for (double[] f : S.foams) Fx.foam(f[0], f[1], f[2], f[3]); S.foams.clear(); for (double[] s : S.spouts) Fx.spout(s[0], s[1], s[2]); S.spouts.clear(); for (double[] p : S.puffs) Fx.puff(p[0], p[1], p[2], "#8a1414"); S.puffs.clear();
    for (double t = 0; t < fxT; t += 1 / 60.0) Fx.step(1 / 60.0); Fx.draw(top, add);
    SoftRaster sr = new SoftRaster(w, h); sr.clear(150, 190, 225); sr.view(cx, cy, z); sr.draw(back, null); sr.draw(crit, null); sr.draw(top, null); sr.draw(add, null, 1, true); sr.draw(front, null); return sr.image(); }
  public static void main(String[] a) throws Exception { Art.load("res/art"); Fracture.ON = true; Weapon.load(); Roster.R.newGame(); Rng.seedM32(7);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); JsonValue iv = sa.get("inv"); int[] inv0 = new int[iv.size]; for (int i = 0; i < inv0.length; i++) inv0[i] = iv.get(i).asInt();
    Map<String, Object> m = Js.O(Js.parse(sa.get("design").toJson(JsonWriter.OutputType.json))); Quarters.auto(m); Design DA = Design.parse(Js.str(m));
    BufferedImage out = new BufferedImage(1500, 700, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g = out.createGraphics();
    Game.PEACE = true; Game.initEndless(DA, inv0.clone(), sa.getInt("invCap")); S = World.S; S.floorM = 2000; run(1); S.sea.animals.clear();
    Creatures.Animal w = S.sea.spawn(S, Creatures.find("humpback0"), 900, 700); w.st = Creatures.ST_BLOW; w.stT = 30; w.b.place(900, S.surfaceY(900) + 25, -1); w.fade = 1; w.cd = 0; run(2.2); g.drawImage(shot(900, 560, 0.7, 500, 700, 0.5), 0, 0, null);
    Creatures.EVERYWHERE = false; Creatures.LOW_OVERRIDE = true; Game.initEndless(DA, inv0.clone(), sa.getInt("invCap")); S = World.S; S.floorM = 600; run(2); S.sea.animals.clear(); Crew c = S.player.squad.crew.get(0); double[] f = S.player.worldOf(c.x, c.y);
    Creatures.Animal sh = S.sea.spawn(S, Creatures.find("shark0"), f[0] + 150, S.surfaceY(f[0]) + 60); sh.fade = 1; sh.target = c; sh.st = Creatures.ST_CIRCLE; sh.stT = 0; for (int i = 0; i < 400; i++) { run(0.02); if (sh.air) break; } run(0.1);
    g.drawImage(shot(f[0], 560, 0.9, 500, 700, 0.3), 500, 0, null); Creatures.LOW_OVERRIDE = false;
    Creatures.EVERYWHERE = true; Game.initEndless(DA, inv0.clone(), sa.getInt("invCap")); S = World.S; S.pit = true; S.floorM = 9000; run(1); S.sea.idleT = Creatures.IDLE_SEC - 0.5;
    BufferedImage o2 = new BufferedImage(1500, 700, BufferedImage.TYPE_INT_RGB); java.awt.Graphics2D g2 = o2.createGraphics(); double[] when = { 1.0, 3.2, 4.3 }; int k = 0; Body ship = S.player; double px = ship.x;
    for (int i = 0; i < 60 * 60 && k < 3; i++) { run(1 / 60.0); for (Creatures.Animal an : S.sea.animals) if (an.sp.cls == Creatures.COLOSSUS && an.st == Creatures.ST_AMBUSH && an.repickT > an.hp + when[k]) {
      BufferedImage im = shot(ship.x, 300, 0.2, 500, 700, 0.2); java.awt.Graphics2D gg = im.createGraphics(); gg.setColor(new java.awt.Color(110, 72, 40)); double sx = 250, sy = 350 - 0; gg.fillRect((int) sx - 60, 350 - 12, 120, 22); gg.dispose(); g2.drawImage(im, k * 500, 0, null); k++; break; } }
    ImageIO.write(o2, "png", new java.io.File(a[0].replace(".png", "_c.png")));
    ImageIO.write(out, "png", new java.io.File(a[0])); } }
