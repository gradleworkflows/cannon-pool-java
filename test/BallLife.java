import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.awt.*; import java.awt.image.BufferedImage; import java.nio.file.*; import java.util.*; import javax.imageio.ImageIO;
public class BallLife { public static void main(String[] a) throws Exception { Art.load("res/art"); Weapon.load(); Roster.R.newGame();
  Gallery g = new Gallery(); g.addText(new String(Files.readAllBytes(Paths.get(a[0]))), "x.json"); Gallery.Entry A = Gallery.Entry.of(g.ships.get(0));
  Battle bt = new Battle(A.design, A.inv.clone(), A.cap, A.mirror, 7000, "A", "B"); InputState in = new InputState(); for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
  World S = World.S; Body e = S.vsEnemy; Mast k = null; for (Mast m : e.masts) if (m.alive && m.rig.equals("square")) { k = m; break; }
  Body.Blk tgt = null; for (Body.Blk kk : e.blocks) if (kk.alive && (tgt == null || kk.gy > tgt.gy)) tgt = kk; double[] w = e.worldOf(tgt.gx, tgt.gy - 20);
  Combat.Ball b = new Combat.Ball(); b.obj = "BallRound"; b.team = S.player.team; b.ammo = Data.AMMO_ITEMS[0]; b.dmul = 1; b.r = 10; b.mass = 0.5; b.x = w[0] - 40; b.y = w[1]; b.vx = 900; b.vy = 0; b.last = 900; b.age = 8; b.k = 0.0005; S.balls.add(b);
  double tHit = -1, tSplash = -1, tDead = -1; for (int f = 0; f < 60 * 40; f++) { bt.frame(1 / 60.0, in); double t = f / 60.0; if (b.hit && tHit < 0) tHit = t; if (b.splashed && tSplash < 0) tSplash = t; if (b.dead && tDead < 0) { tDead = t; break; } }
  System.out.println("age at start 8 s: hit at " + tHit + " s, reached the sea at " + tSplash + " s, removed at " + tDead + " s, underwater time " + b.tw);
} }
