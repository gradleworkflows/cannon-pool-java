import cp.*; import cp.app.*; import cp.draw.*;
/** PlayT dir: a scripted player: slow cursor drag (walk), pull back, fast flick (lunge), hold, pull back, flick, spam flick (must not lunge). Frames every 2nd tick as jpg, plus a log line per 6 ticks */
public class PlayT {
  static java.lang.reflect.Field fld(String n) throws Exception { java.lang.reflect.Field f = DuelRing.class.getDeclaredField(n); f.setAccessible(true); return f; }
  static double lerp(double a, double b, double t) { t = Math.max(0, Math.min(1, t)); return a + (b - a) * t; }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); SoftRaster sr = new SoftRaster(1280, 720); java.lang.reflect.Field fcx = fld("cx"), fcy = fld("cy"), fz = fld("z");
    new java.io.File(a[0]).mkdirs(); d.foe.hp = 9999; d.foe.mode = Crew.M_SLEEP; for (int f = 0; f < 40; f++) { in.cx = 640; in.cy = 360; in.fight = f == 5; d.frame(1 / 60.0, in, false); in.fight = false; }
    d.foe.x = d.me.x + 330; d.foe.mode = Crew.M_SLEEP; int img = 0; double px = d.me.x; boolean prevUsed = false;
    for (int f = 0; f < 700; f++) {
      if (f == 300) d.foe.x = d.me.x + 190; if (f == 500) d.foe.x = d.me.x + 200;
      double fx = d.foe.x, mx = d.me.x, off;                    // the cursor as an offset from the captain
      if (f < 60) off = 30; else if (f < 200) off = lerp(30, fx - mx - 25, (f - 60) / 140.0); else if (f < 260) off = fx - mx - 25; else if (f < 320) off = lerp(fx - mx - 25, 25, (f - 260) / 60.0); else if (f < 380) off = f < 326 ? lerp(25, fx - mx - 5, (f - 320) / 6.0) : fx - mx - 5;
      else if (f < 440) off = lerp(fx - mx - 5, 25, (f - 380) / 50.0); else if (f < 446) off = lerp(25, 200, (f - 440) / 6.0); else if (f < 452) off = lerp(200, 40, (f - 446) / 6.0); else if (f < 458) off = lerp(40, 200, (f - 452) / 6.0); else if (f < 520) off = 200; else if (f < 580) off = lerp(200, 25, (f - 520) / 50.0); else off = f < 586 ? lerp(25, 210, (f - 580) / 6.0) : 210;
      double z = fz.getDouble(d), cx = fcx.getDouble(d), cy = fcy.getDouble(d); in.cx = 640 + (mx + off - cx) * z; in.cy = 360 + (d.me.y - 28 - cy) * z; d.frame(1 / 60.0, in, false);
      if (d.me.lungeUsed != prevUsed) { System.out.println("f " + f + " lungeUsed -> " + d.me.lungeUsed + " lungeT " + String.format("%.2f", d.me.lungeT)); prevUsed = d.me.lungeUsed; }
      if (f % 6 == 0 || (f > 438 && f < 460) || (f > 578 && f < 592)) { System.out.println("f " + f + " me " + String.format("%.1f", d.me.x) + " v " + String.format("%.0f", (d.me.x - px) * 10) + "px/s off " + (int) off + " gap " + (int) (d.foe.x - d.me.x) + " lean " + String.format("%.2f", d.me.swLean) + " used " + d.me.lungeUsed + " fv " + (int) d.me.flickV + " rc " + String.format("%.2f", d.me.recoverT) + " cd " + String.format("%.2f", d.me.flickCd) + " lT " + String.format("%.2f", d.me.lungeT) + " hp " + (int) d.me.hp + " fo " + d.me.fightOn + " rd " + (d.me.rd != null)); px = d.me.x; }
      if (f % 2 == 0) { sr.clear(20, 18, 16); sr.view(d.scene.camX, d.scene.camY, d.scene.zoom); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "jpg", new java.io.File(String.format("%s/f%04d.jpg", a[0], img++))); }
    }
  }
}
