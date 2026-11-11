package cp.app;

import cp.draw.Art;
import com.badlogic.gdx.utils.*;
import java.util.*;

/** The chart: the safe waters (danger 1-2) are drawn, the rest is fogged. Ports are chosen on it; the way there is found through safe water only (a grid of the sea, breadth-first). No OpenGL in here. */
public final class MapScreen {
  public static final class Port { public String name, id; public double x, y; public int gx, gy; }
  public static final class Reg { public String name; public int danger; public double x, y; }
  static final double[] INK = { 40, 26, 12 }, CREAM = Ui.CREAM, GOLD = { 255, 232, 156 }, GREEN = { 47, 122, 76 }, GREY = { 90, 90, 90 }, OAK = { 43, 95, 143 }, RED = { 150, 40, 30 };
  static final double MW = 1043, MH = 700, MX = 118, MY = 10;     // where the chart sits in the 1280 x 720 screen
  public final List<Port> ports = new ArrayList<>(); public final List<Reg> regs = new ArrayList<>(); public boolean[][] safe; public int cell = 20, GW, GH; public double cw = 2400, ch = 1600;
  public Campaign camp; public Set<String> built = new HashSet<>();     // the ports that have a harbour made (their ids)
  public Port sel; public List<int[]> route; public double routeLen; public String note = "", banner = "";
  public MapScreen() {
    try { JsonValue j = new JsonReader().parse(Art.text("map_data.json")); cw = j.get("size").getDouble(0); ch = j.get("size").getDouble(1); cell = j.getInt("cell", 20);
      for (JsonValue p = j.get("ports").child; p != null; p = p.next) { Port q = new Port(); q.name = p.getString("name"); q.id = p.getString("id", ""); q.x = p.getDouble("x"); q.y = p.getDouble("y"); ports.add(q); }
      for (JsonValue p = j.get("regions").child; p != null; p = p.next) { Reg r = new Reg(); r.name = p.getString("name"); r.danger = p.getInt("danger"); r.x = p.getDouble("x"); r.y = p.getDouble("y"); regs.add(r); }
      GH = j.get("safe").size; GW = j.get("safe").getString(0).length(); safe = new boolean[GH][GW]; int y = 0; for (JsonValue r = j.get("safe").child; r != null; r = r.next, y++) { String s = r.asString(); for (int x = 0; x < GW; x++) safe[y][x] = s.charAt(x) == '1'; }
    } catch (RuntimeException e) { note = "the chart data is missing"; }
    for (Port p : ports) { int[] g = nearSafe((int) (p.x / cell), (int) (p.y / cell)); p.gx = g[0]; p.gy = g[1]; }
  }
  /** the nearest sea cell of safe water to a cell */
  int[] nearSafe(int gx, int gy) {
    int[] best = { gx, gy }; double bd = 1e18; if (safe == null) return best;
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) if (safe[y][x]) { double d = (x - gx) * (x - gx) + (y - gy) * (y - gy); if (d < bd) { bd = d; best = new int[] { x, y }; } }
    return best;
  }
  /** a way through safe water between two cells (8 directions), or null */
  public List<int[]> path(int ax, int ay, int bx, int by) {
    if (safe == null) return null; int[][] prev = new int[GH * GW][]; boolean[] seen = new boolean[GH * GW]; ArrayDeque<int[]> q = new ArrayDeque<>(); q.add(new int[] { ax, ay }); seen[ay * GW + ax] = true;
    while (!q.isEmpty()) { int[] c = q.poll(); if (c[0] == bx && c[1] == by) break;
      for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) { if (dx == 0 && dy == 0) continue; int x = c[0] + dx, y = c[1] + dy; if (x < 0 || y < 0 || x >= GW || y >= GH || !safe[y][x] || seen[y * GW + x]) continue;
        if (dx != 0 && dy != 0 && (!safe[c[1]][x] || !safe[y][c[0]])) continue; seen[y * GW + x] = true; prev[y * GW + x] = c; q.add(new int[] { x, y }); } }
    if (!seen[by * GW + bx]) return null; ArrayList<int[]> out = new ArrayList<>(); for (int[] c = new int[] { bx, by }; c != null; c = prev[c[1] * GW + c[0]]) out.add(0, c); return out;
  }
  public static double lenOf(List<int[]> p, int cell) { double l = 0; for (int i = 1; i < p.size(); i++) l += Math.hypot(p.get(i)[0] - p.get(i - 1)[0], p.get(i)[1] - p.get(i - 1)[1]) * cell; return l; }
  public static final double UNITS_PER_DAY = 110;
  public static double days(double len) { return len / UNITS_PER_DAY; }
  public Port at(String name) { for (Port p : ports) if (p.name.equals(name)) return p; return null; }
  /** pick a destination: finds the way from where the ship is */
  public void select(Port p) {
    sel = p; route = null; routeLen = 0; if (p == null || camp == null) return;
    int[] s = nearSafe((int) (camp.x / cell), (int) (camp.y / cell)); route = path(s[0], s[1], p.gx, p.gy); if (route != null) routeLen = lenOf(route, cell);
  }
  double sx(double x) { return MX + x / cw * MW; } double sy(double y) { return MY + y / ch * MH; }
  public Port portAt(double mx, double my) { Port b = null; double bd = 14 * 14; for (Port p : ports) { double d = (sx(p.x) - mx) * (sx(p.x) - mx) + (sy(p.y) - my) * (sy(p.y) - my); if (d < bd) { bd = d; b = p; } } return b; }
  boolean btn(Ui ui, double x, double y, double w, double h, String s, double[] role, boolean on, double mx, double my, boolean down) {
    boolean hot = on && Ui.in(mx, my, x, y, w, h); ui.plate(x, y, w, h, on ? role : GREY, false, hot, hot && down); double fs = ui.fit(s, 17, w, h); ui.text(x + w / 2, y + (h - fs) / 2 - 1, fs, s, on ? CREAM : new double[] { 170, 170, 170 }, true); return hot;
  }
  /** draws the chart; returns null, "close" or "sail:<port name>" (a sail is asked for only when there is a way through safe water) */
  public String frame(Ui ui, double mx, double my, boolean down, boolean pressed, int key) {
    ui.rect(0, 0, 1280, 720, new double[] { 14, 10, 6 }, 255);
    ui.rect(MX - 6, MY - 6, MW + 12, MH + 12, new double[] { 110, 74, 30 }, 255); ui.image("map_chart", MX, MY, MW, MH, 255); ui.image("map_fog", MX, MY, MW, MH, 255);
    if (sel != null && route != null && route.size() > 1) for (int i = 1; i < route.size(); i++) ui.line(sx((route.get(i - 1)[0] + 0.5) * cell), sy((route.get(i - 1)[1] + 0.5) * cell), sx((route.get(i)[0] + 0.5) * cell), sy((route.get(i)[1] + 0.5) * cell), 3, RED, 230);
    Port hov = portAt(mx, my);
    for (Port p : ports) { boolean here = camp != null && p.name.equals(camp.where), s = p == sel; double X = sx(p.x), Y = sy(p.y);
      ui.circle(X, Y, s || p == hov ? 8 : 6, INK, 255); ui.circle(X, Y, s || p == hov ? 5.5 : 3.8, built.contains(p.id) ? GOLD : CREAM, 255); if (here) ui.ring(X, Y, 11, 2, GREEN, 255);
      ui.text(X, Y + 9, 13, p.name, new double[] { 30, 16, 6 }, true); }
    if (camp != null && camp.atSea()) { double X = sx(camp.x), Y = sy(camp.y); ui.circle(X, Y, 7, new double[] { 0, 0, 0 }, 255); ui.ring(X, Y, 11, 2, GOLD, 255); ui.text(X, Y - 30, 12, "YOUR SHIP", new double[] { 0, 0, 0 }, true); }
    // side panel
    ui.panel(6, 240, 106, 240, 245);
    String act = null;
    if (btn(ui, 12, 250, 94, 36, "Close", OAK, true, mx, my, down) && pressed) act = "close";
    if (sel != null) { ui.text(59, 296, 13, sel.name, GOLD, true);
      if (route == null) { ui.text(59, 322, 12, "no way through", RED, true); ui.text(59, 338, 12, "safe water", RED, true); }
      else { ui.text(59, 322, 12, String.format(Locale.ROOT, "%.1f days", Math.max(0.1, days(routeLen))), CREAM, true); ui.text(59, 338, 12, built.contains(sel.id) ? "harbour open" : "no harbour yet", CREAM, true); }
      boolean here = camp != null && sel.name.equals(camp.where);
      boolean can = route != null && built.contains(sel.id) && !here; if (btn(ui, 12, 360, 94, 40, here ? "You are here" : "Set sail", GREEN, can, mx, my, down) && pressed && can) act = "sail:" + sel.name; }
    else ui.text(59, 300, 12, "Pick a port", CREAM, true);
    if (hov != null && pressed && !Ui.in(mx, my, 0, 240, 112, 240)) select(hov); else if (pressed && hov == null && Ui.in(mx, my, MX, MY, MW, MH)) select(null);
    if (!banner.isEmpty()) { ui.rect(MX + 120, MY + 8, MW - 240, 30, INK, 200); ui.text(MX + MW / 2, MY + 14, 16, banner, GOLD, true); }
    ui.text(MX + MW / 2, 700, 14, "The cartographer's chart: the safe waters are marked   -   the dim seas beyond are known only by rumour", new double[] { 236, 226, 186 }, true);
    if (key == com.badlogic.gdx.Input.Keys.ESCAPE) act = "close";
    return act;
  }
}
