package cp.app;

import cp.draw.Art;
import com.badlogic.gdx.utils.*;
import java.util.*;

/** The chart (Mapwright "Gale Tor"): the cartographer's basic chart shows the safe waters (danger 1-2) and their coasts; every other place stays blank until the ship has been there (Campaign.seen). Ports are chosen on it; the way there is found through safe water only (a grid of the sea, breadth-first). No OpenGL in here. */
public final class MapScreen {
  public static final class Port { public String name, id, sea; public double x, y; public int gx, gy; }
  public static final class Sea { public String name; public int danger; public double x, y; }
  public static final class Land { public String name; public double x, y; }
  static final double[] INK = { 40, 26, 12 }, CREAM = Ui.CREAM, GOLD = { 255, 232, 156 }, GREEN = { 47, 122, 76 }, GREY = { 90, 90, 90 }, OAK = { 43, 95, 143 }, RED = { 150, 40, 30 }, FOG = { 14, 18, 26 };
  static final double MW = 1040, MH = 693, MX = 120, MY = 13;     // where the chart sits in the 1280 x 720 screen
  public final List<Port> ports = new ArrayList<>(); public final List<Sea> seas = new ArrayList<>(); public final List<Land> lands = new ArrayList<>(); public int[][] grid; public int cell = 20, GW, GH; public double cw = 2400, ch = 1600;
  boolean[][] base;                                  // what the basic chart shows: the safe waters and the coast beside them
  public Campaign camp; public Set<String> built = new HashSet<>();     // the ports that have a harbour made (their ids)
  public Port sel; public List<int[]> route; public double routeLen; public String note = "", banner = "";
  public MapScreen() {
    try { JsonValue j = new JsonReader().parse(Art.text("map_data.json")); cw = j.get("size").getDouble(0); ch = j.get("size").getDouble(1); cell = j.getInt("cell", 20);
      for (JsonValue p = j.get("ports").child; p != null; p = p.next) { Port q = new Port(); q.name = p.getString("name"); q.id = p.getString("id", ""); q.sea = p.getString("sea", ""); q.x = p.getDouble("dx"); q.y = p.getDouble("dy"); ports.add(q); }
      for (JsonValue p = j.get("seas").child; p != null; p = p.next) { Sea r = new Sea(); r.name = p.getString("name"); r.danger = p.getInt("danger"); r.x = p.getDouble("x"); r.y = p.getDouble("y"); seas.add(r); }
      for (JsonValue p = j.get("lands").child; p != null; p = p.next) { Land r = new Land(); r.name = p.getString("name"); r.x = p.getDouble("x"); r.y = p.getDouble("y"); lands.add(r); }
      GH = j.get("grid").size; GW = j.get("grid").getString(0).length(); grid = new int[GH][GW]; int y = 0; for (JsonValue r = j.get("grid").child; r != null; r = r.next, y++) { String s = r.asString(); for (int x = 0; x < GW; x++) grid[y][x] = s.charAt(x) - '0'; }
    } catch (RuntimeException e) { note = "the chart data is missing"; GW = GH = 1; grid = new int[1][1]; }
    base = new boolean[GH][GW]; for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) if (safe(x, y)) for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) { int u = x + dx, v = y + dy; if (u >= 0 && v >= 0 && u < GW && v < GH && (grid[v][u] == 0 || dx * dx + dy * dy <= 2)) base[v][u] = true; }
    for (Port p : ports) { int[] g = nearSafe((int) (p.x / cell), (int) (p.y / cell)); p.gx = g[0]; p.gy = g[1]; }
  }
  public boolean safe(int x, int y) { return x >= 0 && y >= 0 && x < GW && y < GH && grid[y][x] >= 1 && grid[y][x] <= 2; }
  /** is this chart point known to the player: on the basic chart, or near somewhere he has been */
  public boolean known(double px, double py) {
    int gx = (int) (px / cell), gy = (int) (py / cell); if (gx < 0 || gy < 0 || gx >= GW || gy >= GH) return false;
    if (camp != null && camp.hasMap && base[gy][gx]) return true;
    if (camp != null) for (double[] s : camp.seen) if (Math.hypot(px - s[0], py - s[1]) <= s[2]) return true; return false;
  }
  /** the nearest sea cell of safe water to a cell */
  int[] nearSafe(int gx, int gy) {
    int[] best = { gx, gy }; double bd = 1e18;
    for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) if (safe(x, y)) { double d = (x - gx) * (x - gx) + (y - gy) * (y - gy); if (d < bd) { bd = d; best = new int[] { x, y }; } }
    return best;
  }
  /** a way through safe water between two cells (8 directions), or null */
  public List<int[]> path(int ax, int ay, int bx, int by) {
    int[][] prev = new int[GH * GW][]; boolean[] seen = new boolean[GH * GW]; ArrayDeque<int[]> q = new ArrayDeque<>(); q.add(new int[] { ax, ay }); seen[ay * GW + ax] = true;
    while (!q.isEmpty()) { int[] c = q.poll(); if (c[0] == bx && c[1] == by) break;
      for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) { if (dx == 0 && dy == 0) continue; int x = c[0] + dx, y = c[1] + dy; if (!safe(x, y) || seen[y * GW + x]) continue;
        if (dx != 0 && dy != 0 && (!safe(c[0], y) || !safe(x, c[1]))) continue; seen[y * GW + x] = true; prev[y * GW + x] = c; q.add(new int[] { x, y }); } }
    if (!seen[by * GW + bx]) return null; ArrayList<int[]> out = new ArrayList<>(); for (int[] c = new int[] { bx, by }; c != null; c = prev[c[1] * GW + c[0]]) out.add(0, c); return out;
  }
  public static double lenOf(List<int[]> p, int cell) { double l = 0; for (int i = 1; i < p.size(); i++) l += Math.hypot(p.get(i)[0] - p.get(i - 1)[0], p.get(i)[1] - p.get(i - 1)[1]) * cell; return l; }
  public static final double UNITS_PER_DAY = 110;
  public static double days(double len) { return len / UNITS_PER_DAY; }
  public Port at(String name) { for (Port p : ports) if (p.name.equals(name)) return p; return null; }
  /** a port is on the chart when its harbour lies in known waters */
  public boolean shown(Port p) { return known(p.x, p.y); }
  /** pick a destination: finds the way from where the ship is */
  public void select(Port p) {
    sel = p; route = null; routeLen = 0; if (p == null || camp == null) return;
    int[] s = nearSafe((int) (camp.x / cell), (int) (camp.y / cell)); if (Math.hypot(p.gx - (p.x / cell), p.gy - (p.y / cell)) > 3) return;
    route = path(s[0], s[1], p.gx, p.gy); if (route != null) routeLen = lenOf(route, cell);
  }
  /** the ship went along this way: everything beside it becomes known */
  public void discoverRoute(List<int[]> r, Port to) { if (camp == null || r == null) return; for (int i = 0; i < r.size(); i += 3) camp.discover((r.get(i)[0] + 0.5) * cell, (r.get(i)[1] + 0.5) * cell, 60); if (to != null) camp.discover(to.x, to.y, 110); }
  double sx(double x) { return MX + x / cw * MW; } double sy(double y) { return MY + y / ch * MH; }
  public Port portAt(double mx, double my) { Port b = null; double bd = 14 * 14; for (Port p : ports) { if (!shown(p)) continue; double d = (sx(p.x) - mx) * (sx(p.x) - mx) + (sy(p.y) - my) * (sy(p.y) - my); if (d < bd) { bd = d; b = p; } } return b; }
  boolean btn(Ui ui, double x, double y, double w, double h, String s, double[] role, boolean on, double mx, double my, boolean down) {
    boolean hot = on && Ui.in(mx, my, x, y, w, h); ui.plate(x, y, w, h, on ? role : GREY, false, hot, hot && down); double fs = ui.fit(s, 17, w, h); ui.text(x + w / 2, y + (h - fs) / 2 - 1, fs, s, on ? CREAM : new double[] { 170, 170, 170 }, true); return hot;
  }
  /** the fog: a soft field (the known cells blurred wide, then drawn in small steps) so the edge fades like mist instead of blocks */
  static final int SUB = 3; int[][] fogA; int fogKey = -1;
  void buildFog() {
    int key = (camp != null && camp.hasMap ? 1 : 0) + 2 * (camp == null ? 0 : camp.seen.size()); if (key == fogKey && fogA != null) return; fogKey = key;
    double[][] v = new double[GH][GW]; for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) v[y][x] = known((x + 0.5) * cell, (y + 0.5) * cell) ? 1 : 0;
    for (int pass = 0; pass < 3; pass++) { double[][] t = new double[GH][GW]; int r = 2;
      for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) { double sum = 0; int n = 0; for (int dx = -r; dx <= r; dx++) { int u = Math.max(0, Math.min(GW - 1, x + dx)); sum += v[y][u]; n++; } t[y][x] = sum / n; }
      for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) { double sum = 0; int n = 0; for (int dy = -r; dy <= r; dy++) { int w = Math.max(0, Math.min(GH - 1, y + dy)); sum += t[w][x]; n++; } v[y][x] = sum / n; } }
    int SW = GW * SUB, SH = GH * SUB; fogA = new int[SH][SW];
    for (int j = 0; j < SH; j++) for (int i = 0; i < SW; i++) { double fx = (i + 0.5) / SUB - 0.5, fy = (j + 0.5) / SUB - 0.5; int x0 = (int) Math.floor(fx), y0 = (int) Math.floor(fy); double tx = fx - x0, ty = fy - y0;
      double a = 0, b = 0; double[] c = new double[4]; for (int k = 0; k < 4; k++) { int u = Math.max(0, Math.min(GW - 1, x0 + (k & 1))), w = Math.max(0, Math.min(GH - 1, y0 + (k >> 1))); c[k] = v[w][u]; }
      double q = (c[0] * (1 - tx) + c[1] * tx) * (1 - ty) + (c[2] * (1 - tx) + c[3] * tx) * ty; double t = Math.max(0, Math.min(1, (q - 0.2) / 0.55)); t = t * t * (3 - 2 * t); fogA[j][i] = (int) Math.round(255 * (1 - t)); }
  }
  void fog(Ui ui) {
    buildFog(); int SW = GW * SUB, SH = GH * SUB; double cwp = MW / SW, chp = MH / SH;
    for (int j = -1; j < SH; j++) { int run = -1;
      for (int i = -1; i <= SW - 1 + 1; i++) { boolean in = i < SW;
        int j0 = Math.max(0, j), j1 = Math.min(SH - 1, j + 1), i0 = Math.max(0, i), i1 = Math.min(SW - 1, i + 1);
        double a00 = in ? fogA[j0][i0] : 255, a10 = in ? fogA[j0][i1] : 255, a01 = in ? fogA[j1][i0] : 255, a11 = in ? fogA[j1][i1] : 255;
        boolean full = in && a00 > 253 && a10 > 253 && a01 > 253 && a11 > 253; double qx = MX + (i + 0.5) * cwp, qy = MY + (j + 0.5) * chp;
        if (i < 0) { qx = MX; }
        if (full && run < 0) run = i; if (!full && run >= 0) { double x0 = run < 0 ? MX : Math.max(MX, MX + (run + 0.5) * cwp); double yy = Math.max(MY, qy); ui.rect(x0, yy, qx - x0 + 0.5, chp + 0.5, FOG, 255); run = -1; }
        if (in && !full) { double w = cwp + 0.4, h = chp + 0.4, x = Math.max(MX, qx), y = Math.max(MY, qy); ui.rects.quadAlpha(x, y, qx + w - x, qy + h - y, FOG[0], FOG[1], FOG[2], a00, a10, a01, a11); } } }
  }
  static boolean big(String n) { return n.equals("Varnheim") || n.equals("Ostra") || n.equals("Qadar Coast"); }
  double turn = 1; long turnNs; public boolean icon, faceLeft;                       // the ship's own render (ShipIcon) is available; which way it points
  /** the ship on the chart: its own picture, standing on the water at the spot, else a dot */
  void marker(Ui ui, double X, double Y) {
    cp.draw.Art.Tex T = icon ? cp.draw.Art.tex(ShipIcon.KEY) : null;
    if (T == null) { ui.circle(X, Y, 7, new double[] { 0, 0, 0 }, 255); ui.ring(X, Y, 11, 2, GOLD, 255); return; }
    long now = System.nanoTime(); double dt = turnNs == 0 ? 0 : Math.min(0.1, (now - turnNs) / 1e9); turnNs = now; double goal = faceLeft ? -1 : 1; turn += Math.max(-3 * dt, Math.min(3 * dt, goal - turn));
    double w = 84, h = w * T.h / T.w, sq = Math.max(0.12, Math.abs(turn)); ui.ellipseShadow(X, Y, w * 0.5 * sq); ui.imageFlip(ShipIcon.KEY, X - w * sq / 2, Y - h + 4, w * sq, h, turn < 0);
  }
  /** draws the chart; returns null, "close" or "sail:<port name>" (a sail is asked for only when there is a way through safe water) */
  public String frame(Ui ui, double mx, double my, boolean down, boolean pressed, int key) {
    ui.rect(0, 0, 1280, 720, new double[] { 14, 10, 6 }, 255);
    ui.rect(MX - 6, MY - 6, MW + 12, MH + 12, new double[] { 110, 74, 30 }, 255); ui.image("map_chart", MX, MY, MW, MH, 255); fog(ui);
    for (Land l : lands) if (known(l.x, l.y) && !l.name.startsWith("Islet") && !Character.isDigit(l.name.charAt(l.name.length() - 1)) && at(l.name) == null && big(l.name)) ui.text(sx(l.x), sy(l.y), 17, l.name.toUpperCase(Locale.ROOT), new double[] { 52, 36, 18 }, true);
    for (Sea s : seas) if (known(s.x, s.y)) ui.text(sx(s.x), sy(s.y), 14, s.name, new double[] { 36, 64, 92 }, true);
    if (route != null && route.size() > 1 && camp != null) faceLeft = route.get(route.size() - 1)[0] < route.get(0)[0];
    if (sel != null && route != null && route.size() > 1) for (int i = 1; i < route.size(); i++) ui.line(sx((route.get(i - 1)[0] + 0.5) * cell), sy((route.get(i - 1)[1] + 0.5) * cell), sx((route.get(i)[0] + 0.5) * cell), sy((route.get(i)[1] + 0.5) * cell), 3, RED, 230);
    Port hov = portAt(mx, my);
    for (Port p : ports) { if (!shown(p)) continue; boolean here = camp != null && p.name.equals(camp.where), s = p == sel; double X = sx(p.x), Y = sy(p.y);
      ui.circle(X, Y, s || p == hov ? 8 : 6, INK, 255); ui.circle(X, Y, s || p == hov ? 5.5 : 3.8, built.contains(p.id) ? GOLD : CREAM, 255); if (here) ui.ring(X, Y, 11, 2, GREEN, 255);
      ui.text(X, Y + 9, 13, p.name, new double[] { 30, 16, 6 }, true); }
    if (camp != null) { Port dk = camp.atSea() ? null : at(camp.where); if (camp.atSea() || dk != null) { double X = camp.atSea() ? sx(camp.x) : sx(dk.x), Y = camp.atSea() ? sy(camp.y) : sy(dk.y); marker(ui, X, Y); } }
    // side panel
    ui.panel(6, 240, 108, 240, 245);
    String act = null;
    if (btn(ui, 12, 250, 96, 36, "Close", OAK, true, mx, my, down) && pressed) act = "close";
    if (sel != null) { ui.text(60, 296, 13, sel.name, GOLD, true);
      if (route == null) { ui.text(60, 322, 12, "no way through", RED, true); ui.text(60, 338, 12, "safe water", RED, true); }
      else { ui.text(60, 322, 12, String.format(Locale.ROOT, "%.1f days", Math.max(0.1, days(routeLen))), CREAM, true); ui.text(60, 338, 12, built.contains(sel.id) ? "harbour open" : "no harbour yet", CREAM, true); }
      boolean here = camp != null && sel.name.equals(camp.where);
      boolean can = route != null && built.contains(sel.id) && !here; if (btn(ui, 12, 360, 96, 40, here ? "You are here" : "Set sail", GREEN, can, mx, my, down) && pressed && can) act = "sail:" + sel.name; }
    else ui.text(60, 300, 12, "Pick a port", CREAM, true);
    if (hov != null && pressed && !Ui.in(mx, my, 0, 240, 114, 240)) select(hov); else if (pressed && hov == null && Ui.in(mx, my, MX, MY, MW, MH)) select(null);
    if (!banner.isEmpty()) { ui.rect(MX + 120, MY + 8, MW - 240, 30, INK, 200); ui.text(MX + MW / 2, MY + 14, 16, banner, GOLD, true); }
    ui.text(MX + MW / 2, 704, 14, "The chart shows the safe waters and the places you have been   -   the rest is blank until you go there", new double[] { 236, 226, 186 }, true);
    if (key == com.badlogic.gdx.Input.Keys.ESCAPE) act = "close";
    return act;
  }
}
