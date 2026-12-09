package cp.app;

/** test access to the fort screens */
public final class FortScreenAccess {
  public static Object fs;
  static FortScreen f() { return (FortScreen) fs; }
  public static void view(double s, double cx) { f().S = s; f().camX = cx; }
  public static int walls() { return f().fort.walls.size(); } public static int towers() { return f().fort.towers.size(); } public static int guns() { return f().fort.guns.size(); } public static int chosen() { return f().chosen.size(); }
}
