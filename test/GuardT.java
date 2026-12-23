import cp.*; import cp.app.*; import cp.draw.*;
/** GuardT out: the player stands in fight mode; the mouse goes to 8 places; a picture of the player at each (zoom 7) */
public class GuardT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); SoftRaster sr = new SoftRaster(1280, 720);
    int[][] M = { {700,330},{780,330},{900,330},{900,250},{900,420},{760,230},{760,450},{600,330} }; int shot = 0;
    for (int f = 0; f < 40 + 8 * 40; f++) {
      int k = Math.max(0, Math.min(7, (f - 40) / 40)); in.cx = M[k][0]; in.cy = M[k][1]; if (f == 3) d.me.arm(d.me.main, Weapon.get("sw_ka053")); in.fight = f == 5; in.rmouse = (f - 40) / 40 % 2 == 1; d.frame(1 / 60.0, in, false); in.fight = false;
      if (f >= 70 && (f - 70) % 40 == 0) { sr.clear(20, 18, 16); sr.view(d.me.x + 8, d.me.y - 28, 16.0); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0] + (shot++) + ".png")); }
    }
  }
}
