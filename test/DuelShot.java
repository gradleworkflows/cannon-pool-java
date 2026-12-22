import cp.*; import cp.app.*; import cp.draw.*; import com.badlogic.gdx.utils.*; import java.awt.image.BufferedImage; import java.util.*;
/** DuelShot out.png: a bout of the duel ring played by a script (walks to the foe, fight mode, swings), then a picture */
public class DuelShot {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.cx = 900; in.cy = 300;
    SoftRaster sr = new SoftRaster(1280, 720);
    for (int f = 0; f < 60 * 12; f++) {
      in.walkR = f > 20 && f < 200; in.fight = f == 30; in.mouse = f > 220 && f % 40 < 20; in.cx = 640 + 120 + 80 * Math.sin(f / 15.0); in.cy = 330 + 40 * Math.cos(f / 11.0);
      d.frame(1 / 60.0, in, false); in.fight = false; in.warp = false;
      if (f == 100 || f == 300 || f == 600) { sr.clear(20, 18, 16); sr.view(d.scene.camX, d.scene.camY, d.scene.zoom); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0] + f + ".png")); }
    }
    System.out.println("done");
  }
}
