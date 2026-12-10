package cp;

import cp.yard.Js;
import java.util.*;

/** A fort on a small island, as the fort editor keeps it: a cliff island, walls with battlements, towers with floors and rooms, a gatehouse, guns and a garrison.
 *  toDesign makes the Design the battle runs (design y = 0 is the sea; the fort does not float). The towers are hollow: floors, stairs, bunks and stores inside, so the ship interior code (decks, stairs, beds, furniture, the crew) works in them as it does in a hull. */
public final class Fort {
  public static final double FH = 84, SIDE = 22, DECK = 9;     // floor to floor, side wall thickness, floor board thickness
  public double islandW = 2200, islandH = 220, islandDepth = 700, garrison = 24; public int seed = 3; /** which side the enemy ships come from: 0 right, 1 left, 2 both */ public int attack = 0;
  public static final String[] ROOMS = { "guns", "barracks", "magazine", "store" };
  public static final String[] ROOM_NAME = { "Gun room", "Barracks", "Powder magazine", "Store room" };
  public static final class Wall { public double x0, x1, h = 90, t = 36; public String mat = "stone"; public boolean crenel = true; public Wall(double x0, double x1, double h, double t) { this.x0 = x0; this.x1 = x1; this.h = h; this.t = t; } }
  public static final class Tower { public double x, w = 280; public int floors = 2, roofKind = 0, doors = 3;   // doors: side doors of the ground floor, bit 1 left, bit 2 right
    public String mat = "stone"; public String[] rooms = { "barracks", "guns", "store", "store" };
    public Tower(double x, double w, int floors) { this.x = x; this.w = w; this.floors = Math.max(1, Math.min(12, floors)); }
    public double h() { return floors * FH + 14; } }
  public static final class Gate { public double x, w = 110, h = 128; public int kind;   // kind 0: a front gate (the leaf faces us), 1: a side gate (an open passage, the leaf swung back)
    public String mat = "stone"; public Gate(double x) { this.x = x; } }
  public static final class Gun { public double x, y; public int type, dir = 1; public Gun(double x, double y, int type, int dir) { this.x = x; this.y = y; this.type = type; this.dir = dir; } }
  /** the structure as a shipyard design map (blocks, decks, stairs, beds, furniture, rooms, paint, guns) without the ground: what the fort editor edits freely. Null: the structure is made from the wall / tower / gate / gun lists (the template parts). */ public Map<String, Object> body;
  public final ArrayList<Wall> walls = new ArrayList<>(); public final ArrayList<Tower> towers = new ArrayList<>(); public final ArrayList<Gate> gates = new ArrayList<>(); public final ArrayList<Gun> guns = new ArrayList<>();

  /** the plateau the fort stands on: y (design, negative = above the sea) */
  public double top() { return -islandH; }
  static double[][] rect(double x0, double y0, double x1, double y1) { return new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }; }
  static Map<String, Object> block(double[][] pts, String mat) { LinkedHashMap<String, Object> b = new LinkedHashMap<>(); b.put("pts", Js.ptsList(pts)); b.put("mat", mat); return b; }

  public static Fort sample() {
    Fort f = new Fort(); f.walls.add(new Wall(-760, -280, 90, 38)); f.walls.add(new Wall(280, 760, 90, 38));
    Tower a = new Tower(-860, 280, 2); a.rooms = new String[] { "store", "barracks", "store", "store" }; f.towers.add(a);
    Tower b = new Tower(860, 280, 2); b.rooms = new String[] { "magazine", "barracks", "store", "store" }; f.towers.add(b);
    Tower c = new Tower(0, 300, 3); c.roofKind = 1; c.rooms = new String[] { "store", "barracks", "barracks", "store" }; f.towers.add(c);
    f.gates.add(new Gate(-420));
    double t = f.top(); f.guns.add(new Gun(520, t - 90, 5, 1)); f.guns.add(new Gun(660, t - 90, 5, 1)); f.guns.add(new Gun(860, t - 2 * FH - 12, 5, 1)); f.guns.add(new Gun(-520, t - 90, 5, -1)); f.guns.add(new Gun(-860, t - 2 * FH - 12, 5, -1)); f.guns.add(new Gun(0, t - 3 * FH - 12, 5, 1));
    return f;
  }
  // ---- saving
  static LinkedHashMap<String, Object> o() { return new LinkedHashMap<>(); }
  public String toJson() {
    LinkedHashMap<String, Object> m = o(); m.put("islandW", islandW); m.put("islandH", islandH); m.put("islandDepth", islandDepth); m.put("garrison", garrison); m.put("seed", (double) seed); m.put("attack", (double) attack);
    m.put("body", Js.O(Js.parse(Js.str(bodyMap())))); return Js.str(m);
  }
  public static Fort fromJson(String json) {
    try {
      Map<String, Object> m = Js.O(Js.parse(json)); Fort f = new Fort(); f.islandW = Js.n(m.get("islandW"), f.islandW); f.islandH = Js.n(m.get("islandH"), f.islandH); f.islandDepth = Js.n(m.get("islandDepth"), f.islandDepth); f.garrison = Js.n(m.get("garrison"), f.garrison); f.seed = (int) Js.n(m.get("seed"), f.seed); f.attack = (int) Js.n(m.get("attack"), 0);
      List<Object> w = Js.L(m.get("walls")), t = Js.L(m.get("towers")), g = Js.L(m.get("guns")), ga = Js.L(m.get("gates"));
      if (w != null) for (Object q : w) { Map<String, Object> k = Js.O(q); Wall x = new Wall(Js.n(k.get("x0"), 0), Js.n(k.get("x1"), 0), Js.n(k.get("h"), 90), Js.n(k.get("t"), 36)); if (k.get("mat") != null) x.mat = String.valueOf(k.get("mat")); x.crenel = !Boolean.FALSE.equals(k.get("crenel")); f.walls.add(x); }
      if (t != null) for (Object q : t) { Map<String, Object> k = Js.O(q); Tower x = new Tower(Js.n(k.get("x"), 0), Js.n(k.get("w"), 280), (int) Js.n(k.get("floors"), k.get("h") != null ? Math.round((Js.n(k.get("h"), 190) - 14) / FH) : 2)); x.roofKind = (int) Js.n(k.get("roofKind"), Boolean.FALSE.equals(k.get("roof")) ? 0 : 1); x.doors = (int) Js.n(k.get("doors"), 3); if (k.get("mat") != null) x.mat = String.valueOf(k.get("mat")); List<Object> r = Js.L(k.get("rooms")); if (r != null) for (int i = 0; i < Math.min(4, r.size()); i++) x.rooms[i] = String.valueOf(r.get(i)); f.towers.add(x); }
      if (ga != null) for (Object q : ga) { Map<String, Object> k = Js.O(q); Gate x = new Gate(Js.n(k.get("x"), 0)); x.w = Js.n(k.get("w"), 110); x.h = Js.n(k.get("h"), 128); x.kind = (int) Js.n(k.get("kind"), 0); f.gates.add(x); }
      if (g != null) for (Object q : g) { Map<String, Object> k = Js.O(q); f.guns.add(new Gun(Js.n(k.get("x"), 0), Js.n(k.get("y"), 0), (int) Js.n(k.get("type"), 0), Js.n(k.get("dir"), 1) < 0 ? -1 : 1)); }
      if (m.get("body") != null) f.body = Js.O(m.get("body")); else f.body = f.buildBody();      // an older save lists towers and walls: they become the free structure
      return f;
    } catch (RuntimeException e) { return null; }
  }
  /** the height (design y) of the highest wall, tower or gatehouse top at x, or the plateau */
  public double topAt(double x) {
    double y = top();
    for (Wall w : walls) if (x >= Math.min(w.x0, w.x1) && x <= Math.max(w.x0, w.x1)) y = Math.min(y, top() - w.h);
    for (Tower t : towers) if (Math.abs(x - t.x) <= t.w / 2) y = Math.min(y, top() - t.h());
    for (Gate g : gates) if (Math.abs(x - g.x) <= g.w / 2 + 34) y = Math.min(y, top() - g.h - 30);
    return y;
  }
  /** the tower whose body holds x, or null */
  public Tower towerAt(double x) { for (Tower t : towers) if (Math.abs(x - t.x) <= t.w / 2) return t; return null; }
  /** the surface the nearest floor of a tower, a wall top or the plateau gives at (x, y): where a gun at that spot stands */
  public double standY(double x, double y) {
    double best = top(), bd = Math.abs(y - best); Tower t = towerAt(x);
    if (t != null) { for (int i = 0; i <= t.floors; i++) { double fy = top() - i * FH - (i == t.floors ? 12 : 0); if (Math.abs(y - fy) < bd) { bd = Math.abs(y - fy); best = fy; } } return best; }
    for (Wall w : walls) if (x >= Math.min(w.x0, w.x1) && x <= Math.max(w.x0, w.x1)) { double fy = top() - w.h; if (Math.abs(y - fy) < bd) { bd = Math.abs(y - fy); best = fy; } }
    for (Gate g : gates) if (Math.abs(x - g.x) <= g.w / 2 + 34) { double fy = top() - g.h - 30; if (Math.abs(y - fy) < bd) { bd = Math.abs(y - fy); best = fy; } }
    return best;
  }

  /** the ground height above the sea (px) at x: the flat plateau the fort stands on, then wandering natural slopes down to the sea floor, the way an island's terrain is made (PortGen's noise) */
  public double height(double x) {
    double P = islandW / 2 - 120, ax = Math.abs(x), R = 560 + islandH * 1.2;
    if (ax <= P) return islandH + 0;
    double t = Math.min(1, (ax - P) / R), sm = t * t * (3 - 2 * t), w = Math.sin(Math.PI * Math.min(1, t * 1.15));
    double n = cp.port.PortGen.fbm(seed * 31L + 5, x * 0.006) * 70 * w + cp.port.PortGen.fbm(seed * 31L + 9, x * 0.03) * 14 * w;
    double steep = islandH * (1 - Math.pow(sm, 0.85)) + (-260) * Math.pow(sm, 0.85);
    return Math.min(islandH, steep + n);
  }
  public static final double COL = 20;
  /** how far from the middle the ground still reaches ships (it is shallower than 60 px): enemies start beyond it */
  public double shoreX() { double x = islandW / 2 - 120; while (x < groundX1() && height(x) > -60) x += COL; return x; }
  /** the ground as columns {x0, x1}: every one a block of the Design (rock that does not break) */
  public double groundX0() { return -(islandW / 2 - 120) - (560 + islandH * 1.2); }
  public double groundX1() { return -groundX0(); }
  static void crenels(List<Object> bl, double x0, double x1, double ytop, String mat) { for (double x = x0 + 5; x + 17 <= x1 - 2; x += 33) bl.add(block(rect(x, ytop - 15, x + 18, ytop + 3), mat)); }

  /** the structure made from the template parts (walls, towers, gates, guns) */
  public Map<String, Object> buildBody() {
    LinkedHashMap<String, Object> d = o(); ArrayList<Object> bl = new ArrayList<>(), mt = new ArrayList<>(), decks = new ArrayList<>(), stairs = new ArrayList<>(), beds = new ArrayList<>(), furn = new ArrayList<>(), rooms = new ArrayList<>(), paint = new ArrayList<>();
    double W = islandW / 2, top = top();
    for (Wall w : walls) {
      double a = Math.min(w.x0, w.x1), b = Math.max(w.x0, w.x1); bl.add(block(rect(a, top - w.h, b, top + 4), w.mat)); if (w.crenel) crenels(bl, a, b, top - w.h, w.mat);
    }
    for (Gate g : gates) {                                           // two piers, a lintel above the opening, the gate leaf in it and battlements on top
      double a = g.x - g.w / 2 - 34, b = g.x + g.w / 2 + 34, ly = top - g.h;
      bl.add(block(rect(a, top - g.h - 30, g.x - g.w / 2, top + 4), g.mat)); bl.add(block(rect(g.x + g.w / 2, top - g.h - 30, b, top + 4), g.mat));
      bl.add(block(new double[][] { { g.x - g.w / 2, ly - 30 }, { g.x + g.w / 2, ly - 30 }, { g.x + g.w / 2, ly - 8 }, { g.x + g.w / 4, ly + 10 }, { g.x, ly + 22 }, { g.x - g.w / 4, ly + 10 }, { g.x - g.w / 2, ly - 8 } }, g.mat));
      if (g.kind == 0) bl.add(block(rect(g.x - g.w / 2 + 6, ly + 14, g.x + g.w / 2 - 6, top + 2), "gate"));
      else { paint.add(paintBlock(rect(g.x - g.w / 2, ly + 22, g.x + g.w / 2, top), "darkstone")); paint.add(paintBlock(rect(g.x + g.w / 2 - 12, ly + 24, g.x + g.w / 2 - 2, top), "gate")); }   // a passage through the wall, the leaf standing open against the pier
      crenels(bl, a, b, top - g.h - 30, g.mat);
    }
    ArrayList<double[]> emb = new ArrayList<>();                     // the gun holes {x, y of the floor, dir}
    for (Gun g : guns) { Tower t = towerAt(g.x); if (t != null && g.y > top - t.h() + 10) emb.add(new double[] { g.x, g.y, g.dir }); }
    int bunks = 0;
    for (Tower t : towers) {
      double xl = t.x - t.w / 2, xr = t.x + t.w / 2, il = xl + SIDE, ir = xr - SIDE, ytop = top - t.floors * FH;
      // side walls cut where a gun fires through them (and a door at the ground floor)
      for (int side = 0; side < 2; side++) {
        double sx0 = side == 0 ? xl : ir, sx1 = side == 0 ? il : xr; ArrayList<double[]> holes = new ArrayList<>();
        if ((t.doors & (side + 1)) != 0) holes.add(new double[] { top - 62, top - 2 });
        for (double[] e : emb) if (Math.abs(e[0] - t.x) <= t.w / 2 && (e[2] > 0) == (side == 1)) holes.add(new double[] { e[1] - 56, e[1] - 24 });
        holes.sort((p, q) -> Double.compare(p[0], q[0])); double y = ytop - 14;
        for (double[] h : holes) { if (h[0] > y + 2) bl.add(block(rect(sx0, y, sx1, h[0]), t.mat)); y = Math.max(y, h[1]); }
        if (top + 4 > y + 2) bl.add(block(rect(sx0, y, sx1, top + 4), t.mat));
      }
      for (int side = 0; side < 2; side++) if ((t.doors & (side + 1)) != 0) { double dx = side == 0 ? xl : xr; paint.add(paintBlock(rect(dx - (side == 0 ? 12 : 0), top - 58, dx + (side == 0 ? 0 : 12), top - 2), "gate")); }   // the door leaf swung open outside
      boolean hl = (t.floors - 1) % 2 == 0;                          // the stair of the top floor climbs to the roof through a hatch in the slab, on the left or the right
      double hh0 = hl ? il : ir - 66, hh1 = hl ? il + 66 : ir;
      if (hl) bl.add(block(rect(hh1, ytop - 12, xr, ytop + 4), t.mat)); else bl.add(block(rect(xl, ytop - 12, hh0, ytop + 4), t.mat));
      if (hl) bl.add(block(rect(xl, ytop - 12, il, ytop + 4), t.mat)); else bl.add(block(rect(ir, ytop - 12, xr, ytop + 4), t.mat));
      if (t.roofKind == 1) paint.add(paintBlock(new double[][] { { xl - 14, ytop - 12 }, { xr + 14, ytop - 12 }, { t.x + 10, ytop - 12 - t.w * 0.55 }, { t.x - 10, ytop - 12 - t.w * 0.55 } }, "tile"));
      else { crenels(bl, xl, xr, ytop - 12, t.mat); }
      paint.add(paintBlock(rect(il, ytop + 4, ir, top + 2), "stone")); bl.add(block(rect(il, ytop - 12, ir, top + 2), "void"));
      for (int i = 0; i < t.floors; i++) {                          // floor i stands at y
        double y = top - i * FH, yc = y - FH + DECK + 2; String kind = t.rooms[i]; if (i == 0 && kind.equals("barracks")) kind = "store";      // bunks stand on the upper floors (the ground floor is the way in)
        if (i == 0) { /* the ground is the floor */ } else { double h0 = il, h1 = ir; if ((i - 1) % 2 == 0) h0 = il + 66; else h1 = ir - 66; decks.add(deck(h0, h1, y)); }
        LinkedHashMap<String, Object> rm = o(); rm.put("type", kind.equals("guns") ? "gundeck" : kind.equals("barracks") ? "quarters" : kind.equals("magazine") ? "lightroom" : "boatswain"); rm.put("pts", Js.ptsList(rect(il, y - FH + 12, ir, y))); rooms.add(rm);
        { boolean left = i % 2 == 0; LinkedHashMap<String, Object> s = o(); s.put("x0", left ? il + 6 : ir - 6); s.put("y0", y); s.put("x1", left ? il + 62 : ir - 62); s.put("y1", i + 1 < t.floors ? y - FH : y - FH - 12); s.put("w", 1.0); s.put("kind", 0.0); stairs.add(s); }
        double fl = il + 8, fr = ir - 8;                              // the part of the floor that is neither stair nor hatch
        if (i > 0) { if (i % 2 == 1) fl = il + 90; else fr = ir - 90; }
        if (i % 2 == 0) fl = Math.max(fl, il + 90); else fr = Math.min(fr, ir - 90);
        if (kind.equals("barracks")) for (double bx = fl + 34; bx + 34 <= fr; bx += 72) { LinkedHashMap<String, Object> b = o(); b.put("x", bx); b.put("y", y - 1); beds.add(b); bunks++; }
        else if (kind.equals("magazine")) for (double fx = fl + 18; fx + 18 <= fr; fx += 42) { LinkedHashMap<String, Object> f = o(); f.put("t", "iron_chest"); f.put("x", fx); f.put("y", y - 1); furn.add(f); }
        else if (kind.equals("store")) for (double fx = fl + 22; fx + 22 <= fr; fx += 56) { LinkedHashMap<String, Object> f = o(); f.put("t", (fx / 56) % 2 < 1 ? "iron_chest" : "sea_chest"); f.put("x", fx); f.put("y", y - 1); furn.add(f); }
        else if (kind.equals("guns")) for (double fx = fl + 18; fx + 18 <= fr; fx += 80) { LinkedHashMap<String, Object> f = o(); f.put("t", "ball_rack"); f.put("x", fx); f.put("y", y - 1); furn.add(f); }
      }
    }
    for (Gun g : guns) { LinkedHashMap<String, Object> m = o(); m.put("x", g.x); m.put("y", g.y); m.put("z", 0.0); m.put("type", (double) g.type); m.put("dir", (double) g.dir); mt.add(m); }
    d.put("blocks", bl); d.put("mounts", mt); d.put("decks", decks); d.put("stairs", stairs); d.put("beds", beds); d.put("furn", furn); d.put("rooms", rooms); d.put("paint", paint);
    return d;
  }
  public Map<String, Object> bodyMap() { if (body == null) body = buildBody(); return body; }
  /** the Design the battle runs: the structure plus the ground, a block of rock for every column of the island */
  public Design toDesign() {
    Map<String, Object> d = Js.O(Js.parse(Js.str(bodyMap()))); List<Object> bl = Js.L(d.get("blocks")); if (bl == null) { bl = new ArrayList<>(); d.put("blocks", bl); }
    ArrayList<Object> g = new ArrayList<>();
    for (double x = groundX0(); x < groundX1() - 1; x += COL) { double ya = -height(x), yb = -height(x + COL); g.add(block(new double[][] { { x, ya }, { x + COL, yb }, { x + COL, islandDepth }, { x, islandDepth } }, "bedrock")); }
    g.addAll(bl); d.put("blocks", g);
    d.put("fort", true); d.put("garrison", garrison); d.put("crew", garrison);
    Design dz = Design.parse(Js.str(d)); dz.groundShade = x -> { double s = 0; for (int k = -4; k <= 4; k++) s += height(x + k * 40); return s / 9; }; return dz;
  }
  static Map<String, Object> deck(double x0, double x1, double y) { LinkedHashMap<String, Object> k = o(); k.put("x0", x0); k.put("x1", x1); k.put("y", y); k.put("t", DECK); k.put("w", 1.0); return k; }
  static Map<String, Object> paintBlock(double[][] pts, String mat) { Map<String, Object> p = block(pts, mat); p.put("z", 0.0); return p; }
}
