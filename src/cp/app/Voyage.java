package cp.app;

import java.util.*;

/** Sailing by hand in the sea view moves the ship over the chart: the way the ship moves along the screen (right or left) becomes a way along the compass heading (z depth is the heading:
 *  the side view stays, the heading turns). Pure logic (no drawing): the sea view calls step() every frame with how far the ship moved. */
public final class Voyage {
  /** chart units sailed per world pixel the ship moves: a ship at 150 px/s covers a chart day (110 units) in about 4 minutes, so a sea takes a long evening and the chart's click-travel stays the quick way */
  public static final double K = Double.parseDouble(System.getenv().getOrDefault("CP_VOYAGE_K", "0.003"));
  public static final double TURN = Math.toRadians(40);   // radians per second while a turn key is held
  public String sea = "", note = ""; public int danger = 1; public boolean blocked, changedDanger, enteredSea; public double moved;
  double discAcc;
  /** the sea (by its nearest named centre) a chart point lies in */
  public static MapScreen.Sea seaAt(MapScreen m, double x, double y) { MapScreen.Sea best = null; double bd = 1e18; for (MapScreen.Sea s : m.seas) { double d = Math.hypot(s.x - x, s.y - y); if (d < bd) { bd = d; best = s; } } return best; }
  public static String degrees(double h) { int d = (int) Math.round(Math.toDegrees(h) + 90) % 360; d = (d + 360) % 360; return String.format(Locale.ROOT, "%03d", d); }       // compass bearing: 000 north, 090 east
  public static String name(double h) { String[] n = { "N", "NE", "E", "SE", "S", "SW", "W", "NW" }; int i = (int) Math.round((((Math.toDegrees(h) + 90) % 360 + 360) % 360) / 45) % 8; return n[i]; }
  /** one frame: the ship moved dxWorld to the right (negative = left); returns the chart distance sailed. Land stops it (blocked). */
  public double step(Campaign camp, MapScreen map, double heading, double dxWorld) {
    blocked = false; changedDanger = false; enteredSea = false; moved = 0; if (camp == null || map == null) return 0;
    if (sea.isEmpty()) { MapScreen.Sea s = seaAt(map, camp.x, camp.y); sea = s == null ? "" : s.name; danger = map.dangerAt(camp.x, camp.y); }
    double u = Math.abs(dxWorld) * K; if (u < 1e-6) return 0; double sgn = dxWorld > 0 ? 1 : -1, ux = Math.cos(heading) * sgn, uy = Math.sin(heading) * sgn;
    // go in small steps so a fast ship cannot jump over a thin coast
    int n = Math.max(1, (int) Math.ceil(u / (map.cell * 0.4))); double each = u / n, x = camp.x, y = camp.y;
    for (int i = 0; i < n; i++) { double nx = x + ux * each, ny = y + uy * each; int gx = (int) Math.floor(nx / map.cell), gy = (int) Math.floor(ny / map.cell);
      if (nx < 20 || ny < 20 || nx > map.cw - 20 || ny > map.ch - 20 || !map.sea(gx, gy)) { blocked = true; break; } x = nx; y = ny; moved += each; }
    if (moved <= 0) return 0; camp.x = x; camp.y = y; camp.where = "sea"; camp.fresh = false;
    double days = MapScreen.days(moved); camp.days += days; camp.hour = (camp.hour + days * 24) % 24;
    discAcc += moved; if (discAcc >= 25) { discAcc = 0; camp.discover(camp.x, camp.y, 60); }
    MapScreen.Sea s = seaAt(map, x, y); int dg = map.dangerAt(x, y);
    if (s != null && !s.name.equals(sea)) { sea = s.name; enteredSea = true; note = "You enter " + s.name + (dg >= 5 ? " - deadly water" : dg >= 4 ? " - very dangerous water" : dg == 3 ? " - rough water" : ""); }
    if (dg != danger) { danger = dg; changedDanger = true; }
    return moved;
  }
}
