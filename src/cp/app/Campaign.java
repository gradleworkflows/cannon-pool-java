package cp.app;

import cp.yard.Js;
import java.util.*;

/** The campaign's saved state: where the ship is (at sea on the chart, or in a port), whether the cartographer has given the basic chart, and the hour of the day. Plain data; the application reads and writes the JSON. */
public final class Campaign {
  public String where = "sea";              // "sea" or the name of a port the ship lies in
  public double x = 755, y = 610;           // the ship's place on the chart (2400 x 1600 chart units)
  public boolean hasMap;                    // the cartographer's basic chart of the safe waters
  public double hour = 21.5;                // night: the campaign opens at sea in the dark
  public double days;                       // days sailed so far
  public boolean fresh = true;              // nothing was done yet (the opening scene)

  public boolean atSea() { return "sea".equals(where); }
  public String toJson() {
    Map<String, Object> m = new LinkedHashMap<>(); m.put("where", where); m.put("x", x); m.put("y", y); m.put("hasMap", hasMap); m.put("hour", hour); m.put("days", days); m.put("fresh", fresh); return Js.str(m);
  }
  public static Campaign fromJson(String json) {
    Campaign c = new Campaign();
    try { Map<String, Object> m = Js.O(Js.parse(json)); if (m == null) return c;
      c.where = Js.s(m, "where", "sea"); c.x = Js.n(m, "x", c.x); c.y = Js.n(m, "y", c.y); c.hasMap = m.get("hasMap") != null && Js.b(m, "hasMap"); c.hour = Js.n(m, "hour", c.hour); c.days = Js.n(m, "days", 0); c.fresh = m.get("fresh") == null || Js.b(m, "fresh");
    } catch (RuntimeException e) { /* a bad file starts over */ }
    return c;
  }
}
