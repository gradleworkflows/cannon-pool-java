import cp.*; import cp.app.*; import cp.draw.*;
/** GhostT dir: the player is knocked down and lies still; the awake foe fights him. Prints where the foe's blade aims vs the lying body, writes frames */
public class GhostT {
  static double g(Object o, String n) throws Exception { java.lang.reflect.Field f = Crew.class.getDeclaredField(n); f.setAccessible(true); return ((Number) f.get(o)).doubleValue(); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); SoftRaster sr = new SoftRaster(1280, 720);
    new java.io.File(a[0]).mkdirs(); for (int f = 0; f < 40; f++) { in.cx = 640; in.cy = 360; in.fight = f == 5; d.frame(1 / 60.0, in, false); in.fight = false; }
    d.me.hp = 9999; int img = 0;
    for (int f = 0; f < 500; f++) {
      in.cx = 640; in.cy = 360; if (f == 60) d.me.ragdollOn(d.foe.x > d.me.x ? -60 : 60, -60, true);
      d.frame(1 / 60.0, in, false);
      if (f >= 60 && f % 5 == 0) { double[][] bb = d.me.bodyBones(); double mnx = 1e9, mxx = -1e9, mny = 1e9, mxy = -1e9; for (double[] b : bb) { mnx = Math.min(mnx, Math.min(b[0], b[2])); mxx = Math.max(mxx, Math.max(b[0], b[2])); mny = Math.min(mny, Math.min(b[1], b[3])); mxy = Math.max(mxy, Math.max(b[1], b[3])); }
        System.out.println("f " + f + " meRd " + (d.me.rd != null) + " rdpx " + (d.me.rd != null ? (int) d.me.rd.px() : 0) + " me " + (int) d.me.x + "," + (int) d.me.y + " bones x " + (int) mnx + ".." + (int) mxx + " y " + (int) mny + ".." + (int) mxy + " foe " + (int) d.foe.x + " ph " + g(d.foe, "fsPh") + " aim " + (int) g(d.foe, "fMx") + "," + (int) g(d.foe, "fMy") + " mode " + d.foe.mode + " act " + d.foe.act + " tgtDbg " + d.foe.tgtDbg() + " hp " + String.format("%.2f", 9999 - d.me.hp) + " wounds " + d.me.wounds.size()); }
      if (f % 6 == 0 && f >= 60 && f < 300) { sr.clear(20, 18, 16); sr.view(d.scene.camX, d.scene.camY, d.scene.zoom); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "jpg", new java.io.File(String.format("%s/f%04d.jpg", a[0], img++))); }
    }
  }
}
