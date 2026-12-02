import cp.*; import cp.app.*;
public class TravelT {
  public static void main(String[] a) throws Exception {
    java.lang.reflect.Method m = MapScreen.class.getDeclaredMethod("travel", double.class); m.setAccessible(true);
    double[] days = new double[2]; double[] k = { 1.0, 0.5 };
    for (int i = 0; i < 2; i++) { MapScreen ms = new MapScreen(); Campaign c = new Campaign(); c.cruise = Campaign.REF_CRUISE * k[i]; ms.camp = c; Roster.R = new Roster(); double d0 = Roster.R.day; m.invoke(ms, 220.0); days[i] = Roster.R.day - d0; System.out.println("speed " + k[i] + ": 220 units took " + days[i] + " days, hour " + c.hour); }
    System.out.println(Math.abs(days[0] - 2) < 1e-6 && Math.abs(days[1] - 4) < 1e-6 ? "ALL OK" : "FAIL");
  }
}
