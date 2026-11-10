import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import java.util.*;
/** ForgeCmp prefix: a forged gun as the forge previews it and as a ship draws it */
public class ForgeCmp {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Shop.INFINITE = true;
    Forge.Gun g = Forge.template(2); g.name = "Big"; Forge.add(g); Forge.rebuild(g); Data.Cannon c = Data.CANNONS[g.slot]; System.out.printf("len %.1f wid %.1f ph %.1f art %s%n", c.len, c.wid, c.ph(), c.art);
    Art.Can A = Art.can(c.art); System.out.printf("sprite %.0fx%.0f px %.1f py %.1f mx %.1f my %.1f th %.1f pu %.1f cy %.1f bot %.1f%n", A.w, A.h, A.px, A.py, A.mx, A.my, A.th, A.pu, A.cy, A.bot);
    Ui u = new Ui(); u.rect(0, 0, 1280, 720, new double[] { 40, 70, 100 }, 255);
    for (int i = 0; i < 3; i++) { double ang = i == 0 ? 0 : i == 1 ? -30 : 180; GfxShip.cannon(u.rects, 200 + i * 300, 130, ang, g.slot, 0, (x, y) -> new double[] { x * 1.6, y * 1.6 }, 1, 0, -1, null); }
    for (int i = 0; i < 2; i++) GfxShip.cannon(u.rects, 200 + i * 300, 330, i == 0 ? 0 : 180, g.slot, 0, (x, y) -> new double[] { x * 1.6, y * 1.6 }, 1, 0, -1, new GfxShip.Bnd(30, new double[] { 120, 84, 48 }, 2)); 
    ui(u, a[0]);
  }
  static void ui(Ui u, String out) throws Exception {
    SoftRaster sr = new SoftRaster(1280, 720); sr.clear(18, 52, 84); sr.view(640, 360, 1); sr.draw(u.rects, null); java.awt.image.BufferedImage im = sr.image(); javax.imageio.ImageIO.write(im, "png", new java.io.File(out));
  }
}
