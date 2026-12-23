import cp.*; import cp.app.*; import cp.draw.*; import java.util.*;
/** HitT out: walks to the foe, fight mode, then a hard blow on the foe (and on the player): they fall, lie on the floor and get up; pictures along the way */
public class HitT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.cx = 900; in.cy = 300; SoftRaster sr = new SoftRaster(1280, 720);
    int shot = 0;
    for (int f = 0; f < 60 * 8; f++) {
      in.walkR = f > 20 && f < 150; in.fight = f == 30; d.frame(1 / 60.0, in, false); in.fight = false;
      if (f == 200) { d.foe.hurt(9, d.me);  System.out.println("falls me " + d.me.falls + " foe " + d.foe.falls + " rd " + (d.me.rd != null) + " " + (d.foe.rd != null)); }
      if (f % 7 == 0 && (d.foe.sHitAge() < 0.4 || d.foe.sBlockAge() < 0.3) && f > 150) System.out.println("f " + f + " main " + (d.foe.main == null ? "null" : d.foe.main.name) + " sw " + d.foe.swordLiveNow() + " pup " + d.foe.pupNow());
      if ((d.foe.sHitAge() < 0.4 || d.foe.sBlockAge() < 0.3) && f > 150 && (f % 7 == 0) && shot < 6) { sr.clear(20, 18, 16); sr.view(d.scene.camX, d.scene.camY, d.scene.zoom); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0] + (shot++) + ".png")); }
    }
    System.out.println("end falls me " + d.me.falls + " foe " + d.foe.falls + " rd " + (d.me.rd != null) + " " + (d.foe.rd != null) + " hp " + (int) d.me.hp + " " + (int) d.foe.hp);
  }
}
