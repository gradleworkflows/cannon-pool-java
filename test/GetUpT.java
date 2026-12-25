import cp.*; import cp.app.*; import cp.draw.*;
/** GetUpT dir: the captain is knocked down with the foe asleep; prints when the ragdoll ends, when he can fight again, and writes frames of the get-up */
public class GetUpT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); SoftRaster sr = new SoftRaster(1280, 720); new java.io.File(a[0]).mkdirs();
    for (int f = 0; f < 40; f++) { in.cx = 640; in.cy = 360; in.fight = f == 5; d.frame(1 / 60.0, in, false); in.fight = false; }
    boolean ok = d.me.ragdollOn(60, -60, true); System.out.println("ragdollOn " + ok); double tUp = -1, tFight = -1; int img = 0;
    for (int f = 0; f < 60 * 9; f++) { in.cx = 640; in.cy = 360; d.frame(1 / 60.0, in, false); if (ok && d.me.rd == null && tUp < 0 && f > 3) tUp = f / 60.0; if (tUp >= 0 && tFight < 0 && d.me.getT <= 0.9) tFight = f / 60.0;
      if (tUp >= 0 && f % 8 == 0 && img < 24) { sr.clear(20, 18, 16); sr.view(d.scene.camX, d.scene.camY, d.scene.zoom); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "jpg", new java.io.File(String.format("%s/f%04d.jpg", a[0], img++))); } }
    System.out.printf("ragdoll ends %.1f s, can fight again at %.1f s%n", tUp, tFight);
  }
}
