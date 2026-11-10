import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
public class SailShot { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body e = S.vsEnemy; Mast k = null; for (Mast m : e.masts) if (m.alive && m.rig.equals("square")) { k = m; break; }
  int[] steps = { 0, 30, 90 }; int done = 0; Random rnd = new Random(3);
  for (int si = 0; si < steps.length; si++) {
    while (done < steps[si] && !k.sailGone) { Sails.Shape sh = Sails.mastShape(k, e.facing, S.t, S.wind, false); double[][] sp = sh.sails.get(done % sh.sails.size()); double mx = 1e9, Mx = -1e9, my = 1e9, My = -1e9; for (double[] q : sp) { mx = Math.min(mx, q[0]); Mx = Math.max(Mx, q[0]); my = Math.min(my, q[1]); My = Math.max(My, q[1]); }
      double x = mx + (Mx - mx) * (0.15 + 0.7 * rnd.nextDouble()), y = my + (My - my) * (0.15 + 0.7 * rnd.nextDouble()); double[] w = e.worldOf(x, y); Combat.Ball b = new Combat.Ball(); b.obj = "BallRound"; b.team = S.player.team; b.ammo = Data.AMMO_ITEMS[0]; b.dmul = 2.5; b.r = 11 + 14 * rnd.nextDouble(); b.mass = 4; b.x = w[0] - 5; b.y = w[1]; b.vx = 900; b.vy = 0; b.last = 900; b.sx = w[0]; b.sy = w[1]; Combat.ballHitsBody(b, e); done++; }
    if (k.sailGone) { for (int f = 0; f < Integer.parseInt(a[2]); f++) bt.frame(1 / 60.0, in); }
    double zz = 1.1; double[] c = e.worldOf(k.x, k.y - k.h * 0.5); bt.cam.cx = c[0]; bt.cam.cy = c[1]; bt.cam.z = zz; bt.scene.update(S, 0, c[0], c[1], 1280 / zz, 720 / zz, zz);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
    for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
    sr.draw(sv.top, null); sr.draw(sv.add, null, 1, true); sr.draw(sv.shots, null); sr.draw(sv.puffs, null); sr.draw(sv.waterFront, null);
    ImageIO.write(sr.image(), "png", new java.io.File(a[1] + "_" + steps[si] + ".png")); System.out.println("shape sails " + Sails.mastShape(k, e.facing, S.t, S.wind, false).sails.size() + " debris bodies " + S.bodies.stream().filter(q -> q.debris).count() + " dirty " + e.dirty + " mast idx " + e.masts.indexOf(k) + " x " + k.x + " enemy x " + e.x + " facing " + e.facing + " holes " + k.holes.size() + " tear " + k.tear + " gone " + k.sailGone); }
} }
