package cp.app;

import cp.yard.Js;
import java.util.*;

/** The campaign's saved state: where the ship is (at sea on the chart, or in a port), whether the cartographer has given the basic chart, and the hour of the day. Plain data; the application reads and writes the JSON. */
public final class Campaign {
  public String where = "sea";              // "sea" or the name of a port the ship lies in
  public double x = 755, y = 610;           // the ship's place on the chart (2400 x 1600 chart units)
  public boolean hasMap;                    // the cartographer's basic chart of the safe waters
  public double hour = 21.5;                // night: the campaign opens at sea in the dark
  /** the ship's cruising speed in world px/s as last measured at sea (peak with slow decay): a heavy-laden or crippled ship cruises slowly, and then the chart takes it longer */
  public double cruise = REF_CRUISE; public static final double REF_CRUISE = 150;
  /** how fast this ship crosses the chart compared with the reference ship (load, damage and all the rest are in the measured cruise) */
  public double speedK() { return Math.max(0.25, Math.min(1.6, cruise / REF_CRUISE)); }
  public double heading;                    // the compass heading in radians: 0 east, pi/2 south (the chart's y grows down)
  public double days;                       // days sailed so far
  public final List<double[]> seen = new ArrayList<>();   // places discovered by going there: {x, y, radius} in chart units
  public boolean fresh = true;              // nothing was done yet (the opening scene)

  /** a place has been visited: the chart shows it from now on */
  public void discover(double x, double y, double r) { seen.add(new double[] { x, y, r }); }
  public boolean atSea() { return "sea".equals(where); }
  public String toJson() {
    Map<String, Object> m = new LinkedHashMap<>(); m.put("where", where); m.put("x", x); m.put("y", y); m.put("hasMap", hasMap); m.put("hour", hour); m.put("days", days); m.put("heading", heading); m.put("cruise", cruise); m.put("fresh", fresh); m.put("seen", new ArrayList<Object>(seen)); return Js.str(m);
  }
  public static Campaign fromJson(String json) {
    Campaign c = new Campaign();
    try { Map<String, Object> m = Js.O(Js.parse(json)); if (m == null) return c;
      c.where = Js.s(m, "where", "sea"); c.x = Js.n(m, "x", c.x); c.y = Js.n(m, "y", c.y); c.hasMap = m.get("hasMap") != null && Js.b(m, "hasMap"); c.hour = Js.n(m, "hour", c.hour); c.days = Js.n(m, "days", 0); c.heading = Js.n(m, "heading", 0); c.cruise = Math.max(20, Js.n(m, "cruise", REF_CRUISE)); c.fresh = m.get("fresh") == null || Js.b(m, "fresh");
      List<Object> sl = Js.L(m.get("seen")); if (sl != null) for (Object o : sl) { List<Object> t = Js.L(o); if (t != null && t.size() >= 3) c.seen.add(new double[] { Js.n(t.get(0), 0), Js.n(t.get(1), 0), Js.n(t.get(2), 0) }); }
    } catch (RuntimeException e) { /* a bad file starts over */ }
    return c;
  }
}
