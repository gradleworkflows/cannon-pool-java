import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
public class RopeHang { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body e = S.vsEnemy; Mast k = null; for (Mast m : e.masts) if (m.alive && m.rig.equals("square")) { k = m; break; }
  Mast mk = null; for (Mast m : e.masts) if (m.alive && m.rig.equals("square")) { mk = m; break; }
  Body.RopeRt hr = null; for (Body.RopeRt r : e.ropes) if (r.alive && r.ea != null && r.eb != null && (r.ea.h ^ r.eb.h) && !"rat".equals(r.t)) { Body.End he = r.ea.h ? r.ea : r.eb; if (Body.hostBlock(e.blocks, he.x, he.y) != null) { hr = r; break; } }
  int before = (int) e.ropes.stream().filter(r -> r.alive).count();
  double[] c = e.worldOf(mk.x, mk.y - mk.h * 0.4); double[] w = c;
  int[] fr = { 1, 60, 120 };
  for (int q = 0; q < fr.length; q++) { int n = fr[q] - (q == 0 ? 0 : fr[q - 1]);
    if (q == 0) { Body.End he = hr.ea.h ? hr.ea : hr.eb; Body.Blk host = Body.hostBlock(e.blocks, he.x, he.y); Combat.destroyBlock(e, host, e.worldOf(he.x, he.y)); Combat.mastBreak(e, mk); }
    for (World.Dangle dd : S.dang) if (dd.a0 != null && dd.a1 != null) System.out.println("  pre-frame both-anchored dangle len " + dd.len);
    for (int f = 0; f < n; f++) bt.frame(1 / 60.0, in);
    double zz = 0.6; bt.cam.cx = w[0]; bt.cam.cy = w[1] + 60; bt.cam.z = zz; bt.scene.update(S, 0, w[0], w[1] + 60, 1280 / zz, 720 / zz, zz);
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(150, 200, 235); SceneView sv = bt.scene; sr.view(sv.camX, sv.camY, sv.zoom); sr.draw(sv.waterBack, null);
    for (SceneView.ShipDraw d : sv.ships) { sr.draw(d.v.stat, d.v.model, d.alpha / 255, false); sr.draw(d.v.dyn, null, d.alpha / 255, false); }
    sr.draw(sv.top, null); sr.draw(sv.add, null, 1, true); sr.draw(sv.shots, null); sr.draw(sv.puffs, null); sr.draw(sv.waterFront, null);
    ImageIO.write(sr.image(), "png", new java.io.File(a[1] + "_" + q + ".png")); System.out.println("frame " + fr[q] + " ropes alive " + e.ropes.stream().filter(r -> r.alive).count() + " of " + before + " dangles " + S.dang.size() + " both-anchored " + S.dang.stream().filter(x -> x.a0 != null && x.a1 != null).count() + " wreck speed " + S.bodies.stream().filter(x -> x.debris).mapToDouble(x -> Math.hypot(x.vx, x.vy)).max().orElse(0)); }
} }
