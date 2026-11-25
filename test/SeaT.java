import cp.*; import cp.app.*; import cp.draw.*; import cp.yard.*; import com.badlogic.gdx.utils.*; import java.nio.file.*; import java.util.*;
public class SeaT {
  @SuppressWarnings("unchecked") static Design withBeds(JsonValue j) { Map<String, Object> m = Js.O(Js.parse(j.toJson(JsonWriter.OutputType.json))); Quarters.auto(m); return Design.parse(Js.str(m)); }
  public static void main(String[] a) throws Exception {
    Art.load("res/art"); Weapon.load(); Roster.R.newGame(); Rng.seedM32(5);
    JsonValue r = new JsonReader().parse(new String(Files.readAllBytes(Paths.get("res/ships.json")))); JsonValue sa = r.get("ships").get(2), sb = r.get("ships").get(1);
    int[] inv = new int[Data.AMMO_ITEMS.length]; Arrays.fill(inv, 50);
    Battle bt = new Battle(withBeds(sa.get("design")), inv, 2000, withBeds(sb.get("mirror")), 3200, "A", "B"); InputState in = new InputState();
    for (int f = 0; f < 30; f++) bt.frame(1 / 60.0, in);
    double x = 920 + 50, y = 690 + 15; try { java.lang.reflect.Field fx = Battle.class.getDeclaredField("AB_Y"); fx.setAccessible(true); y = fx.getDouble(null) + 15; } catch (Exception e) {}
    System.out.println("click at " + x + "," + y + " campaign " + bt.campaign);
    in.cx = x; in.cy = y; for (int f = 0; f < 3; f++) bt.frame(1 / 60.0, in); in.mouse = true; for (int f = 0; f < 3; f++) bt.frame(1 / 60.0, in); in.mouse = false; for (int f = 0; f < 3; f++) bt.frame(1 / 60.0, in);
    System.out.println("seaOpen " + bt.seaOpen);
    // drag the first slider
    in.cx = 400; in.cy = 100; for (int f = 0; f < 3; f++) bt.frame(1 / 60.0, in);
  }
}
