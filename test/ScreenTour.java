import cp.*; import cp.app.*; import cp.draw.*; import java.util.*;
/** one picture of every lobby screen:  ScreenTour outPrefix */
public class ScreenTour {
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Settings st = new Settings(); Menus m = new Menus(st, MenuShot.host);
    for (Menus.Screen s : Menus.Screen.values()) {
      try { m.go(s); for (int i = 0; i < 3; i++) MenuShot.shot(m, null, 0, 0, false, false, 0, -1); MenuShot.shot(m, a[0] + "_" + s.name().toLowerCase() + ".png", 0, 0, false, false, 0, -1); System.out.println("shot " + s); } catch (Throwable t) { System.out.println("skip " + s + " " + t); }
    }
  }
}
