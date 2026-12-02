import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
public class BergShot { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 3200, "A", "B"); InputState in = new InputState();
  World S = World.S; Body p = S.player; S.weather.lat = 0.1; S.weather.force = 0; S.weather.begin(Weather.FAIR); S.weather.snow = 0.8; S.bergsInit = true; S.bergs.clear();
  for (int i = 0; i < 3; i++) { World.Berg b = new World.Berg(); b.growler = i == 2; b.seed = 4 + i * 9; b.w = i == 0 ? 320 : i == 1 ? 200 : 55; b.h = i == 0 ? 200 : i == 1 ? 110 : 20; b.d = b.h * 2.6 + b.w * 0.4; b.x = p.x + 800 + i * 700; S.bergs.add(b); }
  for (int f = 0; f < 60; f++) bt.frame(1 / 60.0, in);
  bt.cam.cx = p.x + 850; bt.cam.cy = p.y - 40; bt.cam.z = 0.8; for (int f = 0; f < 5; f++) bt.frame(1 / 60.0, in);
  double zz = 0.3; bt.scene.update(S, 0, p.x + 1100, p.y - 60, 1280 / zz, 720 / zz, zz);
  SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.back, null); sr.draw(sv.waterBack, null);
  for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
  sr.draw(sv.top, null); sr.draw(sv.add, null, 1, true); sr.draw(sv.shots, null); sr.draw(sv.puffs, null); sr.draw(sv.waterFront, null);
  ImageIO.write(sr.image(), "png", new java.io.File(a[1])); System.out.println("ok"); } }
