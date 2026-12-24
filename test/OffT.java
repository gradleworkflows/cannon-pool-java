import cp.*; import cp.app.*; import cp.draw.*;
/** OffT out weaponId: the player with a weapon in fight mode, the mouse at 8 places; a picture of the player at each (zoom 14), to look at the off hand */
public class OffT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); SoftRaster sr = new SoftRaster(1280, 720);
    java.util.Random rr = new java.util.Random(7); int[][] M = new int[8][2]; for (int i = 0; i < 8; i++) { double an = rr.nextDouble() * 6.283, rad = 40 + rr.nextDouble() * 330; M[i][0] = (int) (640 + Math.cos(an) * rad); M[i][1] = (int) (330 + Math.sin(an) * rad * 0.7); } int shot = 0; boolean rm = a.length > 2;
    for (int f = 0; f < 40 + 8 * 40; f++) {
      if (f == 3) d.me.arm(Weapon.get(a[1]), rm ? Weapon.get("sw_ka053") : null);
      int k = Math.max(0, Math.min(7, (f - 40) / 40)); in.cx = M[k][0]; in.cy = M[k][1]; in.fight = f == 5; in.rmouse = rm && f > 40 && (f / 20) % 2 == 0; d.frame(1 / 60.0, in, false); in.fight = false;
      if (f >= 70 && (f - 70) % 40 == 0) { sr.clear(20, 18, 16); sr.view(d.me.x + 8, d.me.y - 26, (a.length > 3 ? Double.parseDouble(a[3]) : 14.0)); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0] + (shot++) + ".png")); }
    }
  }
}
