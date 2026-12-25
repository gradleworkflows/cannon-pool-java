import cp.*; import cp.app.*; import cp.draw.*;
/** DownT dir: the foe is knocked down (ragdoll); the player walks up and stabs/cuts at the lying body with the cursor. Prints the foe's hp over time and writes frames */
public class DownT {
  static java.lang.reflect.Field fld(String n) throws Exception { java.lang.reflect.Field f = DuelRing.class.getDeclaredField(n); f.setAccessible(true); return f; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); SoftRaster sr = new SoftRaster(1280, 720); java.lang.reflect.Field fcx = fld("cx"), fcy = fld("cy"), fz = fld("z");
    new java.io.File(a[0]).mkdirs(); d.foe.hp = 9999; d.foe.mode = Crew.M_SLEEP; for (int f = 0; f < 40; f++) { in.cx = 640; in.cy = 360; in.fight = f == 5; d.frame(1 / 60.0, in, false); in.fight = false; }
    d.foe.x = d.me.x + 90; int img = 0; double hp0 = d.foe.hp;
    for (int f = 0; f < 420; f++) {
      if (f == 30) { d.foe.mode = Crew.M_STAND; d.foe.knock(-300, -250); d.foe.knock(-300, -250); }
      double z = fz.getDouble(d), cx = fcx.getDouble(d), cy = fcy.getDouble(d); double fx = d.foe.rd != null ? d.foe.rd.px() : d.foe.x, fy = d.foe.rd != null ? d.foe.rd.y[2] : d.foe.y - 20;
      double tx = f < 60 ? d.me.x + 30 : fx - 6 + 4 * Math.sin(f * 0.3), ty = f < 60 ? d.me.y - 28 : fy + 6 * Math.sin(f * 0.37);
      in.cx = 640 + (tx - cx) * z; in.cy = 360 + (ty - cy) * z; d.frame(1 / 60.0, in, false);
      if (f % 20 == 0) System.out.println("f " + f + " rd " + (d.foe.rd != null) + " foe " + (int) fx + "," + (int) fy + " me " + (int) d.me.x + " foeHp " + (int) d.foe.hp + " pierce " + String.format("%.2f", d.me.pierceT) + " wounds " + d.foe.wounds.size());
      if (f % 4 == 0 && f >= 60) { sr.clear(20, 18, 16); sr.view(d.scene.camX, d.scene.camY, d.scene.zoom); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "jpg", new java.io.File(String.format("%s/f%04d.jpg", a[0], img++))); }
    }
  }
}
