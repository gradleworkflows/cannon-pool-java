import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
public class RopeRip { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body e = S.vsEnemy; Mast k = null; for (Mast m : e.masts) if (m.alive && m.rig.equals("square")) { k = m; break; }
  Body.RopeRt rp = null; for (Body.RopeRt r : e.ropes) if (r.alive && "shroud".equals(r.t)) { rp = r; break; } if (rp == null) for (Body.RopeRt r : e.ropes) if (r.alive && !"rat".equals(r.t)) { rp = r; break; }
  double[][] ep = Rig.ropeLocalPts(e, rp); double[] w = e.worldOf((ep[0][0] + ep[1][0]) / 2, (ep[0][1] + ep[1][1]) / 2); int tries = 0;
  while (rp.snap <= 0 && tries++ < 200) { Combat.Ball b = new Combat.Ball(); b.obj = "BallRound"; b.team = S.player.team; b.ammo = Data.AMMO_ITEMS[2]; b.dmul = 1; b.r = 6; b.mass = 4; b.x = w[0] - 5; b.y = w[1] - 12; b.vx = 900; b.vy = 0; b.last = 900; b.sx = w[0]; b.sy = w[1] - 12; Combat.ballHitsBody(b, e); }
  System.out.println("snap started " + (rp.snap > 0) + " after tries " + tries);
  int[] fr = { 5, 14, 40 };
  for (int q = 0; q < fr.length; q++) { int n = fr[q] - (q == 0 ? 0 : fr[q - 1]); for (int f = 0; f < n; f++) bt.frame(1 / 60.0, in);
    double zz = 2.2; bt.cam.cx = w[0]; bt.cam.cy = w[1]; bt.cam.z = zz; bt.scene.update(S, 0, w[0], w[1], 1280 / zz, 720 / zz, zz);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
    for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
    sr.draw(sv.top, null); sr.draw(sv.add, null, 1, true); sr.draw(sv.shots, null); sr.draw(sv.puffs, null); sr.draw(sv.waterFront, null);
    ImageIO.write(sr.image(), "png", new java.io.File(a[1] + "_" + q + ".png")); System.out.println("frame " + fr[q] + " alive " + rp.alive + " snap " + rp.snap + " spl " + S.spl.size()); }
} }
