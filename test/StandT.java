import cp.*; import cp.app.*; import cp.draw.*;
public class StandT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); SoftRaster sr = new SoftRaster(1280, 720);
    Weapon w = null; for (Weapon q : Weapon.all()) if (q.name.startsWith("Stiletto")) w = q; d.me.arm(w, null);
    for (int f = 0; f < 60; f++) { d.frame(1 / 60.0, in, false); d.foe.x = 5000; }
    sr.clear(20, 18, 16); sr.view(d.me.x, d.me.y - 22, 8.0); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0]));
    System.out.println("feet y(world) " + d.me.y);
  }
}
