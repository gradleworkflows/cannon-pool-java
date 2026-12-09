package cp;

import cp.yard.Js;
import java.util.*;

/** A fort on a small island, as the fort editor keeps it: an island, walls, towers, gun posts and a garrison. toDesign makes the Design the battle runs (design y = 0 is the sea; the fort does not float). */
public final class Fort {
  public double islandW = 2200, islandH = 220, islandDepth = 700, garrison = 24;
  public static final class Wall { public double x0, x1, h = 90, t = 36; public String mat = "stone"; public Wall(double x0, double x1, double h, double t) { this.x0 = x0; this.x1 = x1; this.h = h; this.t = t; } }
  public static final class Tower { public double x, w = 120, h = 190; public boolean roof = true; public String mat = "stone"; public Tower(double x, double w, double h) { this.x = x; this.w = w; this.h = h; } }
  public static final class Gun { public double x, y; public int type, dir = 1; public boolean onTower; public Gun(double x, double y, int type, int dir) { this.x = x; this.y = y; this.type = type; this.dir = dir; } }
  public final ArrayList<Wall> walls = new ArrayList<>(); public final ArrayList<Tower> towers = new ArrayList<>(); public final ArrayList<Gun> guns = new ArrayList<>();

  /** the plateau the fort stands on: y (design, negative = above the sea) */
  public double top() { return -islandH; }
  static double[][] rect(double x0, double y0, double x1, double y1) { return new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }; }
  static Map<String, Object> block(double[][] pts, String mat) { LinkedHashMap<String, Object> b = new LinkedHashMap<>(); b.put("pts", Js.ptsList(pts)); b.put("mat", mat); return b; }

  public static Fort sample() {
    Fort f = new Fort(); f.walls.add(new Wall(-760, -260, 90, 38)); f.walls.add(new Wall(260, 760, 90, 38)); f.walls.add(new Wall(-260, 260, 70, 44));
    f.towers.add(new Tower(-860, 150, 210)); f.towers.add(new Tower(860, 150, 210)); f.towers.add(new Tower(0, 170, 250));
    f.guns.add(new Gun(520, f.top() - 90, 3, 1)); f.guns.add(new Gun(660, f.top() - 90, 3, 1)); f.guns.add(new Gun(860, f.top() - 210, 3, 1)); f.guns.add(new Gun(-520, f.top() - 90, 3, -1));
    return f;
  }
  // ---- saving
  public String toJson() {
    LinkedHashMap<String, Object> m = new LinkedHashMap<>(); m.put("islandW", islandW); m.put("islandH", islandH); m.put("islandDepth", islandDepth); m.put("garrison", garrison);
    ArrayList<Object> w = new ArrayList<>(), t = new ArrayList<>(), g = new ArrayList<>();
    for (Wall k : walls) { LinkedHashMap<String, Object> o = new LinkedHashMap<>(); o.put("x0", k.x0); o.put("x1", k.x1); o.put("h", k.h); o.put("t", k.t); o.put("mat", k.mat); w.add(o); }
    for (Tower k : towers) { LinkedHashMap<String, Object> o = new LinkedHashMap<>(); o.put("x", k.x); o.put("w", k.w); o.put("h", k.h); o.put("roof", k.roof); o.put("mat", k.mat); t.add(o); }
    for (Gun k : guns) { LinkedHashMap<String, Object> o = new LinkedHashMap<>(); o.put("x", k.x); o.put("y", k.y); o.put("type", (double) k.type); o.put("dir", (double) k.dir); g.add(o); }
    m.put("walls", w); m.put("towers", t); m.put("guns", g); return Js.str(m);
  }
  public static Fort fromJson(String json) {
    try {
      Map<String, Object> m = Js.O(Js.parse(json)); Fort f = new Fort(); f.islandW = Js.n(m.get("islandW"), f.islandW); f.islandH = Js.n(m.get("islandH"), f.islandH); f.islandDepth = Js.n(m.get("islandDepth"), f.islandDepth); f.garrison = Js.n(m.get("garrison"), f.garrison);
      List<Object> w = Js.L(m.get("walls")), t = Js.L(m.get("towers")), g = Js.L(m.get("guns"));
      if (w != null) for (Object o : w) { Map<String, Object> k = Js.O(o); Wall x = new Wall(Js.n(k.get("x0"), 0), Js.n(k.get("x1"), 0), Js.n(k.get("h"), 90), Js.n(k.get("t"), 36)); if (k.get("mat") != null) x.mat = String.valueOf(k.get("mat")); f.walls.add(x); }
      if (t != null) for (Object o : t) { Map<String, Object> k = Js.O(o); Tower x = new Tower(Js.n(k.get("x"), 0), Js.n(k.get("w"), 120), Js.n(k.get("h"), 190)); x.roof = !Boolean.FALSE.equals(k.get("roof")); f.towers.add(x); }
      if (g != null) for (Object o : g) { Map<String, Object> k = Js.O(o); f.guns.add(new Gun(Js.n(k.get("x"), 0), Js.n(k.get("y"), 0), (int) Js.n(k.get("type"), 0), Js.n(k.get("dir"), 1) < 0 ? -1 : 1)); }
      return f;
    } catch (RuntimeException e) { return null; }
  }
  /** the height of the highest wall or tower top (design y) at x, or the plateau */
  public double topAt(double x) { double y = top(); for (Wall w : walls) if (x >= Math.min(w.x0, w.x1) && x <= Math.max(w.x0, w.x1)) y = Math.min(y, top() - w.h); for (Tower t : towers) if (Math.abs(x - t.x) <= t.w / 2) y = Math.min(y, top() - t.h); return y; }
  public Design toDesign() {
    LinkedHashMap<String, Object> d = new LinkedHashMap<>(); ArrayList<Object> bl = new ArrayList<>(), mt = new ArrayList<>(); double W = islandW / 2, top = top();
    bl.add(block(new double[][] { { -W - 260, islandDepth }, { -W, 0 }, { -W + 260, top }, { W - 260, top }, { W, 0 }, { W + 260, islandDepth } }, "bedrock"));
    for (Wall w : walls) bl.add(block(rect(Math.min(w.x0, w.x1), top - w.h, Math.max(w.x0, w.x1), top + 4), w.mat));
    for (Tower t : towers) { bl.add(block(rect(t.x - t.w / 2, top - t.h, t.x + t.w / 2, top + 4), t.mat)); if (t.roof) bl.add(block(new double[][] { { t.x - t.w / 2 - 10, top - t.h }, { t.x + t.w / 2 + 10, top - t.h }, { t.x, top - t.h - t.w * 0.55 } }, "oak")); }
    for (Gun g : guns) { LinkedHashMap<String, Object> m = new LinkedHashMap<>(); m.put("x", g.x); m.put("y", g.y); m.put("z", 0.0); m.put("type", (double) g.type); m.put("dir", (double) g.dir); mt.add(m); }
    d.put("blocks", bl); d.put("mounts", mt); d.put("fort", true); d.put("garrison", garrison); d.put("crew", garrison);
    return Design.parse(Js.str(d));
  }
}
