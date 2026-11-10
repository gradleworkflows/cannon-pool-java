import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
public class SailStyle { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body e = S.vsEnemy; Mast k = null; for (Mast m : e.masts) if (m.alive && m.rig.equals("square")) { k = m; break; }
  String[] names = { "Round shot", "Chain shot", "Bar shot", "Mortar bomb", "Carcass shell", "Rodman shot" }; double[] rr = { 10, 10, 10, 10, 10, 24 };
  Random rnd = new Random(5); int ni = Integer.parseInt(a[2]); Data.Ammo am = null; for (Data.Ammo x : Data.AMMO_ITEMS) if (x.name.equals(names[ni])) am = x;
  for (int h = 0; h < 3; h++) { Sails.Shape sh = Sails.mastShape(k, e.facing, S.t, S.wind, false); double[][] sp = sh.sails.get(1 % sh.sails.size()); double mx = 1e9, Mx = -1e9, my = 1e9, My = -1e9; for (double[] q : sp) { mx = Math.min(mx, q[0]); Mx = Math.max(Mx, q[0]); my = Math.min(my, q[1]); My = Math.max(My, q[1]); }
    double x = mx + (Mx - mx) * (0.3 + 0.4 * rnd.nextDouble()), y = my + (My - my) * (0.3 + 0.4 * rnd.nextDouble()); double[] w = e.worldOf(x, y); Combat.Ball b = new Combat.Ball(); b.obj = "BallRound"; b.team = S.player.team; b.ammo = am; b.dmul = 2.5; b.r = rr[ni]; b.mass = 4; b.x = w[0] - 5; b.y = w[1]; b.vx = 900; b.vy = 0; b.last = 900; b.sx = w[0]; b.sy = w[1]; Combat.ballHitsBody(b, e); }
  for (int f = 0; f < Integer.parseInt(a[3]); f++) bt.frame(1 / 60.0, in);
  double zz = 0.9; double[] c = e.worldOf(k.x, k.y - k.h * 0.45); bt.cam.cx = c[0]; bt.cam.cy = c[1]; bt.cam.z = zz; bt.scene.update(S, 0, c[0], c[1], 1280 / zz, 720 / zz, zz);
  SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
  for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
  sr.draw(sv.top, null); sr.draw(sv.add, null, 1, true); sr.draw(sv.shots, null); sr.draw(sv.puffs, null); sr.draw(sv.waterFront, null);
  ImageIO.write(sr.image(), "png", new java.io.File(a[1] + "_" + ni + ".png")); System.out.println(names[ni] + " holes " + k.holes.size() + " tear " + k.tear + " gone " + k.sailGone);
} }
