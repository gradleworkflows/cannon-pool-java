import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
public class AimShot { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  if (a.length > 2) Forge.importText(new String(Files.readAllBytes(Paths.get(a[2]))));
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 3200, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 60; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body p = S.player, e = S.vsEnemy; Arrays.fill(S.inv, 500); int keep = 0; for (Body.Gun c : p.cannons) if (c.alive) { if (c.type < 12 && keep < 7 && keep++ >= 0) continue; c.alive = false; }
  bt.aimOn = true; double zz = 0.55; bt.cam.cx = (p.x + e.x) / 2; bt.cam.cy = p.y - 120; bt.cam.z = zz; in.cx = 640 + (e.x - bt.cam.cx) * zz; in.cy = 360 + (e.y - 60 - bt.cam.cy) * zz;
  for (int f = 0; f < 6; f++) { in.wheel = -40; bt.frame(1 / 60.0, in); } in.wheel = 0; zz = bt.cam.z; System.out.println("zoom " + zz + " p.x " + p.x + " e.x " + e.x);
  in.cx = 640 + (e.x - bt.cam.cx) * bt.cam.z; in.cy = 360 + (e.y - 60 - bt.cam.cy) * bt.cam.z;
  in.mouse = true; for (int f = 0; f < 70; f++) { for (Body.Gun c : p.cannons) if (c.svc && !Double.isNaN(c.want)) c.aim = c.want; in.cx = 640 + (e.x - bt.cam.cx) * bt.cam.z; in.cy = 360 + (e.y - 60 - bt.cam.cy) * bt.cam.z; bt.frame(1 / 60.0, in); } zz = bt.cam.z;
  bt.scene.update(S, 0, bt.cam.cx, bt.cam.cy, 1280 / zz, 720 / zz, zz);
  SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
  for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
  sr.draw(sv.top, null); sr.draw(sv.add, null, 1, true); sr.draw(sv.shots, null); sr.draw(sv.puffs, null); sr.draw(sv.waterFront, null);
  sr.view(640, 360, 1); sr.draw(bt.ui.rects, null);
  BufferedImage im = sr.image(); Graphics2D gg = im.createGraphics(); for (Ui.Text t : bt.ui.texts) { gg.setFont(new Font(Font.MONOSPACED, Font.PLAIN, (int) t.size)); gg.setColor(new Color((int) t.col[0], (int) t.col[1], (int) t.col[2])); int w = gg.getFontMetrics().stringWidth(t.s.split("\n")[0]); gg.drawString(t.s.split("\n")[0], (int) (t.center ? t.x - w / 2 : t.x), (int) (t.y + t.size)); }
  ImageIO.write(im, "png", new java.io.File(a[1])); System.out.println("ok charge " + S.charge); } }
