import cp.*; import cp.app.*; import cp.draw.*;
/** WoundT out: the player in fight mode with a few wounds put on by hand; a picture at zoom 16 */
public class WoundT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); SoftRaster sr = new SoftRaster(1280, 720);
    d.me.wounds.add(new double[] { 0, 1, 0.45, 0, 0.6, 0.9 }); d.me.wounds.add(new double[] { 0, 1, 0.75, 2.5, -0.7, 0.4 }); d.me.wounds.add(new double[] { 1, 1, 0.2, -1, 0, 0.7 }); d.me.wounds.add(new double[] { 2, 2, 0.5, 0, 0.3, 0.8 });
    d.me.wounds.add(new double[] { 0, 3, 0.5, 0, 1.3, 0.8 }); d.me.wounds.add(new double[] { 1, 6, 0.4, 0, 0, 0.6 }); d.me.wounds.add(new double[] { 0, 0, 0, 3.8, 0.3, 1.0 }); d.me.wounds.add(new double[] { 2, 7, 0.5, 0, 0.3, 0.6 });
    for (int f = 0; f < 60; f++) { in.cx = 760; in.cy = 330; in.fight = f == 5; d.frame(1 / 60.0, in, false); in.fight = false; }
    sr.clear(20, 18, 16); sr.view(d.me.x + 8, d.me.y - 24, 18.0); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0]));
  }
}
