import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.util.*;
/** DuelShot out.png: a bout of the duel ring played by a script (walks to the foe, fight mode, swings), then a picture */
public class DuelShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.cx = 900; in.cy = 300;
    SoftRaster sr = new SoftRaster(1280, 720);
    double minD = 1e9; int jumps = 0;
    for (int f = 0; f < 60 * 20; f++) {
      in.walkR = f > 20 && f < 400; in.jump = f == 50 || f == 90; in.down = f > 130 && f < 160; in.fight = f == 30; in.mouse = f > 220 && f % 40 < 20; in.cx = 640 + 120 + 80 * Math.sin(f / 15.0); in.cy = 330 + 40 * Math.cos(f / 11.0);
      d.frame(1 / 60.0, in, false); in.fight = false; in.warp = false; in.jump = false; if (!d.me.dead() && !d.foe.dead()) minD = Math.min(minD, Math.abs(d.me.x - d.foe.x));
      if (f == 100 || f == 300 || f == 600) { sr.clear(20, 18, 16); sr.view(d.scene.camX, d.scene.camY, d.scene.zoom); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0] + f + ".png")); }
    }
    System.out.println("done minDist " + (int) minD + " clangs " + Crew.SW_CLANGS + " hits " + Crew.SW_HITS + " meHp " + (int) d.me.hp + " foeHp " + (int) d.foe.hp + " falls me " + d.me.falls + " foe " + d.foe.falls);
  }
}
