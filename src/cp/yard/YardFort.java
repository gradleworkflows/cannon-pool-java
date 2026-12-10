package cp.yard;

import static cp.yard.Js.*;

import cp.*;
import cp.draw.*;
import java.util.*;

/** What the shipyard does differently for a FORT: the island under the structure, the report, the island / garrison panel, and the template parts (a tower, a wall, a gatehouse) that are made into plain blocks, decks, stairs and beds that can then be edited like anything else. The structure is the design map `d` itself (no limits of a ship: it need not float, its pieces need not touch, anything may overlap); the island, the garrison and the attack side are kept in d["fortCfg"] so Undo covers them too. */
public final class YardFort {
  final Yard y; YardFort(Yard y) { this.y = y; }
  public static final String[] MATS = { "stone", "darkstone", "tile", "gate", "floor", "turf", "oak", "iron", "void" };
  public static final LinkedHashMap<String, double[][]> PRESETS = new LinkedHashMap<>();
  static void put(String k, double... v) { double[][] p = new double[v.length / 2][]; for (int i = 0; i < p.length; i++) p[i] = new double[] { v[2 * i], v[2 * i + 1] }; PRESETS.put(k, p); }
  static { put("Wall block", -80, -45, 80, -45, 80, 45, -80, 45); put("Slab", -100, -10, 100, -10, 100, 10, -100, 10); put("Pillar", -14, -60, 14, -60, 14, 60, -14, 60); put("Merlon", -9, -15, 9, -15, 9, 15, -9, 15);
    put("Buttress", -30, 60, 30, 60, 8, -60, -8, -60); put("Ramp", -80, 30, 80, 30, 80, -30); put("Roof", -90, 30, 90, 30, 14, -40, -14, -40); put("Arch top", -50, 0, 50, 0, 50, -10, 30, -34, 0, -44, -30, -34, -50, -10); put("Round tower", -40, 50, 40, 50, 40, -20, 24, -44, -24, -44, -40, -20); }

  // ---- the settings kept in the design (so Undo covers them)
  public Map<String, Object> cfg() { Map<String, Object> c = O(y.d.get("fortCfg")); if (c == null) { c = new LinkedHashMap<>(); y.d.put("fortCfg", c); } return c; }
  /** the island, garrison and side the design says (called after every refresh) */
  public void readCfg() {
    Fort f = y.fort; Map<String, Object> c = O(y.d.get("fortCfg")); if (f == null || c == null) return;
    f.islandW = n(c, "islandW", f.islandW); f.islandH = n(c, "islandH", f.islandH); f.islandDepth = n(c, "islandDepth", f.islandDepth); f.garrison = n(c, "garrison", f.garrison); f.seed = (int) n(c, "seed", f.seed); f.attack = (int) n(c, "attack", f.attack);
  }
  void writeCfg() { Fort f = y.fort; Map<String, Object> c = cfg(); c.put("islandW", f.islandW); c.put("islandH", f.islandH); c.put("islandDepth", f.islandDepth); c.put("garrison", f.garrison); c.put("seed", (double) f.seed); c.put("attack", (double) f.attack); }
  /** the fort the game saves: the island and this design */
  public String json() { writeCfg(); y.fort.body = O(Js.parse(Js.str(y.d))); return y.fort.toJson(); }

  // ---- the island behind the structure
  void drawGround(Gfx.Tf tf) {
    Fort f = y.fort; Batch2 dr = y.ui.rects;
    double[] a = y.dinv(-40, -40), b = y.dinv(1320, 760); double xa = a[0], xb = b[0], ys = Math.max(b[1], 60);
    Gfx.poly(dr, new double[][] { { xa, 0 }, { xb, 0 }, { xb, ys }, { xa, ys } }, new double[] { 30, 92, 150 }, 255, tf);        // the sea, behind the island
    Gfx.GROUND_SHADE = x -> { double s = 0; for (int k = -4; k <= 4; k++) s += f.height(x + k * 40); return s / 9; };
    try {
      double[] tm = Gfx.texMatrix(tf);
      for (double x = f.groundX0(); x < f.groundX1() - 1; x += Fort.COL) {
        double sx0 = tf.at(x, 0)[0], sx1 = tf.at(x + Fort.COL, 0)[0]; if (sx1 < -30 || sx0 > 1310) continue;
        double ya = -f.height(x), yb = -f.height(x + Fort.COL); Gfx.Look lk = new Gfx.Look(); lk.m = tm;
        Gfx.block(dr, new double[][] { { x, ya }, { x + Fort.COL, yb }, { x + Fort.COL, f.islandDepth }, { x, f.islandDepth } }, "bedrock", 1, tf, 255, lk);
      }
    } finally { Gfx.GROUND_SHADE = null; }
    Gfx.line(dr, xa, 0, xb, 0, 2, new double[] { 150, 210, 255 }, 160, tf);
  }
  /** the inside of the towers (floors, stairs, bunks, stores) the way the battle shows it, over the backdrop and under nothing: the editor works on what it sees */
  void drawInterior(Gfx.Tf tf) {
    Design d = y.td; Batch2 dr = y.ui.rects;
    GfxInside.papers(dr, d.rooms, tf, 255); GfxInside.interior(dr, d.decks, d.beams, d.walls, tf, 255, new ArrayList<>(), null);
    GfxInside.stairs(dr, d.stairs, tf, 255, null); GfxInside.beds(dr, d.beds, tf, 255, null, d); GfxInside.furniture(dr, d.furn, tf, 255);
  }

  // ---- the report on the right
  String info(boolean[] ok) {
    y.sync(); StringBuilder sb = new StringBuilder(); Nav qn = y.quarters(); int guns = y.count("mounts"), blocks = y.count("blocks"); boolean problem = false;
    sb.append("Blocks ").append(blocks).append("   Guns ").append(guns).append("   Garrison ").append((int) y.fort.garrison).append('\n');
    sb.append("Island ").append((int) y.fort.islandW).append(" x ").append((int) y.fort.islandH).append(" px high   enemy from the ").append(y.fort.attack == 0 ? "right" : y.fort.attack == 1 ? "left" : "left and right").append("\n\n");
    sb.append("Crew ").append(qn.crewCount()).append(" (").append(y.td.beds.size()).append(" bunk beds, ").append(y.td.stairs.size()).append(" stairs)\n");
    String qp = blocks == 0 ? "" : qn.problem(); if (!qp.isEmpty()) sb.append("CREW QUARTERS: ").append(qp).append(" (Interior mode)\n");
    if (blocks == 0) { sb.append("Nothing built yet: use the PARTS tools or add blocks.\n"); problem = true; }
    if (guns == 0) { sb.append("No guns yet: use the Cannons tool.\n"); problem = true; }
    if (qn.crewCount() == 0 && blocks > 0) sb.append("Nobody can man the fort: put bunk beds on a floor that reaches the roof (Interior mode).\n");
    sb.append("\nA fort never floats or sinks: its pieces do not have to touch and may overlap. Ground, towers and walls break like any hull when shot.\n\n").append(y.toolInfo());
    ok[0] = !problem; return sb.toString();
  }

  // ---- the island panel
  void slider(Yui p, String id, String label, String key, double lo, double hi, double step, String fmt, double cur) {
    p.label(label, Yui.WHITE); double v = p.slider(id, "", cur, lo, hi, step, fmt);
    if (p.sliderStarted) y.fortSnap = y.snap();
    if (p.sliderChanged) { cfg().put(key, v); readCfg(); }
    if (p.sliderEnded && y.fortSnap != null) { String after = y.snap(); cfg().put(key, v); readCfg(); y.pushUndo(y.fortSnap); y.fortSnap = null; y.noGate = true; y.refresh(true); }
  }
  void islandPanel(Yui p) {
    Fort f = y.fort;
    p.title("Island, garrison and attack");
    p.hint("The island is the ground the fort stands on (the same terrain as the real islands). The garrison is the crew: they man the guns from the bunks you place.");
    p.head("ISLAND");
    slider(p, "fi_w", "island width", "islandW", 900, 8000, 50, "%.0f", f.islandW);
    slider(p, "fi_h", "height above the sea", "islandH", 40, 700, 5, "%.0f", f.islandH);
    slider(p, "fi_d", "depth below the ground", "islandDepth", 200, 1500, 50, "%.0f", f.islandDepth);
    slider(p, "fi_s", "shape of the slopes (seed)", "seed", 0, 99, 1, "%.0f", f.seed);
    p.head("GARRISON AND ENEMY");
    slider(p, "fi_g", "garrison (the crew)", "garrison", 0, 200, 1, "%.0f", f.garrison);
    if (p.btn("Enemy ships come from: " + (f.attack == 0 ? "the right" : f.attack == 1 ? "the left" : "both sides"))) { y.pushUndo(y.snap()); cfg().put("attack", (double) ((f.attack + 1) % 3)); readCfg(); y.noGate = true; y.refresh(true); }
    p.head("STRUCTURE");
    if (p.btn("Replace with the sample fort")) { y.pushUndo(y.snap()); Fort s = Fort.sample(); String keep = Js.str(y.d.get("fortCfg")); Map<String, Object> nd = O(Js.parse(Js.str(s.bodyMap()))); nd.put("fortCfg", y.d.get("fortCfg")); y.d = nd; y.sel = -1; y.noGate = true; y.refresh(true); y.fitView(); y.flash("Sample fort (Undo brings yours back)"); }
    if (p.btn("Clear the structure", Yui.RED, false)) { y.pushUndo(y.snap()); for (String k : new String[] { "blocks", "mounts", "decks", "stairs", "beds", "furn", "rooms", "paint", "beams", "walls", "rails", "windows" }) y.d.put(k, new ArrayList<Object>()); y.sel = -1; y.noGate = true; y.refresh(true); y.flash("Cleared (Undo brings it back)"); }
  }

  // ---- the template parts
  public String part = "tower", mat = "stone"; public double pW = 280, pLen = 480, pH = 90, gW = 110, gH = 128; public int floors = 2, roof = 0, doors = 3, gKind = 0; String[] rooms = { "barracks", "guns", "store", "store", "store", "store", "store", "store", "store", "store", "store", "store" };
  void partPanel(Yui p) {
    p.title("Parts");
    p.hint("Pick a part, set it up, then click the island: it is built there as ordinary blocks, floors, stairs and beds, and from then on every piece can be moved, stretched, repainted or deleted by itself.");
    p.head("PART");
    String[] ks = { "tower", "wall", "gatehouse" }; String[] kl = { "Tower (hollow, with floors)", "Wall with battlements", "Gatehouse" };
    for (int i = 0; i < ks.length; i++) if (p.btn(kl[i], Yui.BTN, part.equals(ks[i]))) part = ks[i];
    p.head("MATERIAL");
    String[] pm = { "stone", "darkstone", "oak", "iron" }; for (String m : pm) if (p.btn(Data.MATS.get(m).name, Yui.BTN, mat.equals(m))) mat = m;
    if (part.equals("tower")) {
      p.head("TOWER");
      floors = (int) p.slider("pt_f", "floors", floors, 1, 12, 1, "%.0f"); pW = p.slider("pt_w", "width", pW, 160, 900, 10, "%.0f");
      if (p.btn("Roof: " + (roof == 0 ? "battlements" : "tile roof"))) roof = 1 - roof;
      if (p.btn("Side doors: " + (doors == 3 ? "both sides" : doors == 1 ? "left side" : doors == 2 ? "right side" : "none"))) doors = (doors + 1) % 4;
      for (int i = floors - 1; i >= 0; i--) { String r = rooms[i]; int ri = Math.max(0, Arrays.asList(Fort.ROOMS).indexOf(r)); if (p.btn("Floor " + (i + 1) + ": " + Fort.ROOM_NAME[ri])) rooms[i] = Fort.ROOMS[(ri + 1) % Fort.ROOMS.length]; }
    } else if (part.equals("wall")) {
      p.head("WALL"); pLen = p.slider("pw_l", "length", pLen, 60, 3000, 10, "%.0f"); pH = p.slider("pw_h", "height", pH, 20, 700, 5, "%.0f");
    } else { p.head("GATEHOUSE"); gW = p.slider("pg_w", "opening width", gW, 50, 400, 5, "%.0f"); gH = p.slider("pg_h", "opening height", gH, 60, 500, 5, "%.0f"); if (p.btn("Gate: " + (gKind == 0 ? "front gate (closed leaf)" : "side gate (open passage)"))) gKind = 1 - gKind; }
  }
  /** builds the chosen part at x, standing on the ground there */
  void place(double x) {
    Fort s = new Fort(); s.islandH = Math.max(20, y.fort.height(x)); s.islandW = y.fort.islandW; Fort.Tower t = null;
    if (part.equals("tower")) { t = new Fort.Tower(x, pW, floors); t.roofKind = roof; t.doors = doors; t.rooms = rooms.clone(); t.mat = mat; s.towers.add(t); }
    else if (part.equals("wall")) { Fort.Wall w = new Fort.Wall(x - pLen / 2, x + pLen / 2, pH, 36); w.mat = mat; s.walls.add(w); }
    else { Fort.Gate g = new Fort.Gate(x); g.w = gW; g.h = gH; g.kind = gKind; g.mat = mat; s.gates.add(g); }
    Map<String, Object> add = s.buildBody(); y.pushUndo(y.snap());
    for (String k : new String[] { "blocks", "decks", "stairs", "beds", "furn", "rooms", "paint", "beams", "walls", "mounts" }) { List<Object> src = L(add.get(k)); if (src == null || src.isEmpty()) continue; y.list(k).addAll(src); }
    y.noGate = true; y.refresh(true); y.flash((part.equals("tower") ? "Tower" : part.equals("wall") ? "Wall" : "Gatehouse") + " built (Undo takes it away)");
  }
  /** a new block of a preset shape at the middle of the view */
  public void addPreset(String name) {
    if (y.count("blocks") >= YardBase.MAX_BLOCKS) { y.flash("Block limit reached"); return; }
    double[] c = y.dinv(Yard.areaCx(), 360); double cx = Math.round(c[0] / 10) * 10, cy = Math.round(c[1] / 10) * 10; double[][] b = Geo.copy(PRESETS.get(name)); for (double[] q : b) { q[0] += cx; q[1] += cy; }
    y.pushUndo(y.snap()); LinkedHashMap<String, Object> nb = new LinkedHashMap<>(); nb.put("pts", ptsList(b)); nb.put("mat", y.mat); y.blocks().add(nb); y.sel = y.count("blocks") - 1; y.refresh(true);
  }
}
