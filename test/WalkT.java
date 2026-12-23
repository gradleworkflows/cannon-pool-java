import cp.*; import cp.app.*; import cp.draw.*;
/** WalkT out [back]: the player in fight mode walks (forward, or backward with "back"); a picture every 5 frames of the player only */
public class WalkT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); in.cx = 900; in.cy = 300; SoftRaster sr = new SoftRaster(1280, 720);
    boolean back = a.length > 1; int shot = 0;
    for (int f = 0; f < 200; f++) {
      in.fight = f == 5; in.walkR = !back && f > 30; in.walkL = back && f > 30; in.cx = 760; in.cy = 330;
      d.foe.x = 9999 > 0 ? d.foe.x : 0; d.frame(1 / 60.0, in, false); in.fight = false;
      if (f >= 80 && f < 80 + 4 * 8 && f % 4 == 0) { sr.clear(20, 18, 16); sr.view(d.me.x, d.me.y - 14, 6.0); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0] + (shot++) + ".png")); }
    }
    System.out.println("steps " + FightPuppet.STEPS + " mean len " + FightPuppet.STEPLEN / Math.max(1, FightPuppet.STEPS) + " (P=43) x " + d.me.x + " swLean " + d.me.swLean + " lungeT " + d.me.lungeT);
  }
}
