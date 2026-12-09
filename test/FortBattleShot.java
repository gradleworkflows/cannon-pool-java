import cp.*; import cp.app.*; import cp.draw.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO; import com.badlogic.gdx.utils.*;
/** FortBattleShot out.png [seconds] [zoom] [side 0|1|2]: a fort battle frame, as the player sees it */
public class FortBattleShot { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Fracture.ON = true;
  JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(0); int side = a.length > 3 ? Integer.parseInt(a[3]) : 0;
  Fort f = Fort.sample(); f.attack = side; ArrayList<Game.Slot> foes = new ArrayList<>(); for (int i = 0; i < (side == 2 ? 2 : 1); i++) { boolean lf = side == 1 || (side == 2 && i == 1); Game.Slot s = new Game.Slot(Design.from(sa.get(lf ? "design" : "mirror")), "Enemy", false); s.left = lf; foes.add(s); }
  int[] inv = new int[Data.AMMO_ITEMS.length]; Arrays.fill(inv, 200); Battle bt = new Battle(f, foes, new double[] { 1200, 1500 }, inv, 1000); InputState in = new InputState();
  double secs = a.length > 1 ? Double.parseDouble(a[1]) : 20; for (int i = 0; i < secs * 60; i++) bt.frame(1 / 60.0, in);
  World S = World.S; Body p = S.player; double zz = a.length > 2 ? Double.parseDouble(a[2]) : 0.5; bt.cam.cx = p.x; bt.cam.cy = p.y - 260; bt.cam.z = zz; bt.frame(1 / 60.0, in); bt.cam.cx = p.x + (a.length > 4 ? Double.parseDouble(a[4]) : 0); bt.cam.cy = p.y - 260; bt.cam.z = zz;
  bt.scene.update(S, 0, bt.cam.cx, bt.cam.cy, 1280 / zz, 720 / zz, zz);
  SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
  for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
  sr.draw(sv.top, null); sr.draw(sv.add, null, 1, true); sr.draw(sv.shots, null); sr.draw(sv.puffs, null); sr.draw(sv.waterFront, null);
  ImageIO.write(sr.image(), "png", new java.io.File(a[0])); System.out.println("ok squad " + (p.squad != null) + " crew " + (p.squad == null ? -1 : p.squad.crew.size()) + " strength " + Game.fortStrength(p)); } }
