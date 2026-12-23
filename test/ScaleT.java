import cp.*; import cp.app.*; import cp.draw.*;
/** ScaleT out: the player in fight mode with a pike, a halberd, an odachi, a long sabre, a rapier, a dagger: one picture each (zoom 4) */
public class ScaleT {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); DuelRing d = new DuelRing(); InputState in = new InputState(); SoftRaster sr = new SoftRaster(1280, 720);
    String[] N = { "Zweihander (KB064)", "Doppelhander (KB132)", "Montante (KB129)", "Zweihander", "Zweihander (KB141)", "Rapier (swept hilt)" }; int shot = 0;
    for (String nm : N) { Weapon w = null; for (Weapon q : Weapon.all()) if (q.name.equals(nm)) w = q; if (w == null) { System.out.println("no " + nm); continue; }
      d.me.arm(w, null); in.cx = 760; in.cy = 330; for (int f = 0; f < 90; f++) { in.fight = f == 3; d.frame(1 / 60.0, in, false); in.fight = false; d.foe.x = 5000; }
      sr.clear(20, 18, 16); sr.view(d.me.x + 10, d.me.y - 20, 5.0); sr.draw(d.scene.top, null); javax.imageio.ImageIO.write(sr.image(), "png", new java.io.File(a[0] + (shot++) + ".png")); System.out.println(nm + " lenM " + w.lenM + " hands " + w.hands); }
  }
}
