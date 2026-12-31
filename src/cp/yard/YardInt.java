package cp.yard;

import static cp.Geo.*;
import static cp.Interior.*;
import static cp.yard.Js.*;

import cp.*;
import cp.app.Ui;
import cp.draw.*;
import java.util.*;

/** The interior editor of the shipyard (js: dockint.js): decks, beams, the supports under the guns, and the crew quarters (bunk beds and stairs).
 *  The yard hands it the mouse, the panels and the drawing while it is on; the normal editor is hidden, the hull turns see-through and the guns become ghosts. */
final class YardInt {
  static final String[][] TOOLS = { { "hull", "HULL SHAPE: drag corners / sides / a whole piece, join pieces" }, { "deck", "Deck: click the hull (a floor across, like a band)" }, { "beam", "Beam: click, click (Shift = straight)" }, { "stair", "Stairs: click the foot, then the top" }, { "hdoor", "Hull door: click the hull edge (click a door again to remove it)" }, { "ldoor", "Layer door: click a deck to put a crew doorway into the next layer (click one again to remove it)" }, { "gun", "Gun: click the deck or a gun band to put the chosen gun on this layer" }, { "wthick", "Wall thickness: click the hull wall to make it thicker there (Shift+click takes a brushed area away)" }, { "sel", "Select / edit (click, then drag the handles)" } };
  static final String[][] ROOM_TOOLS = { { "room", "Room zone: click two corners; the type is set below" }, { "ammo", "Hold stores (batteries): magazine, lockers..." }, { "furn", "Furniture: place in the room opened from the list" }, { "bed", "Bunk bed: click a floor or deck" }, { "hammock", "Hammock: click a floor (one sailor, slung above the floor)" }, { "wall", "Wall: click, click (upright). Crew cannot pass it" }, { "door", "Door: click a wall to put a doorway in it (Shift+click a doorway removes it)" }, { "open", "Wall opening: click a structure edge; drag the end points; Shift+click a point to close it" }, { "sel", "Select / edit (click, then drag the handles)" } };
  /** "build" (hull, decks, beams, bunks, stairs) or "rooms" (beams hidden: walls, room zones, hold stores, wall openings) */
  String mode = "build"; boolean showStress = false, night = false, showGuns = true, showRig = true;      // structural mode: the green / orange / red load map on decks, beams and anchors
  boolean rooms() { return mode.equals("rooms"); }
  boolean lyBehind = true, lyAll = true, lyFront = false, lySure; double lyA = 0.4; int lyN = 5; String lyTxt = "5", lyZT = ""; int lyZi = -2;
  final HashMap<String, Design> lyCache = new HashMap<>(); String lyCacheKey = "";
  boolean layerGhost = false;       // off: the layers are the plan boxes of the main shipyard now
  /** the layers (decks) from the highest down */
  int[] layerOrder(Design d) { Integer[] o = new Integer[d.decks.size()]; for (int i = 0; i < o.length; i++) o[i] = i; Arrays.sort(o, (a, b) -> Double.compare(dkC(d.decks.get(a), (d.decks.get(a).x0 + d.decks.get(a).x1) / 2), dkC(d.decks.get(b), (d.decks.get(b).x0 + d.decks.get(b).x1) / 2))); int[] r = new int[o.length]; for (int i = 0; i < r.length; i++) r[i] = o[i]; return r; }
  /** the layer just above the selected one, or -1 */
  int layerAbove(Design d, int sel) { int[] o = layerOrder(d); for (int k = 1; k < o.length; k++) if (o[k] == sel) return o[k - 1]; return -1; }
  static String meters(double px) { return String.format("%.1f m", px / (Nav.CREW_PX / 1.65)); }
  /** the two ends of the hull as dashed vertical lines with its length, and the ends at the selected layer's height in yellow */
  void drawHullGuides(Design d, Gfx.Tf tf, List<Body.ExpPart> parts) {
    double mn = 1e9, mx = -1e9, top = -1e9; for (Body.ExpPart bl : parts) for (double[] p : bl.pts) { mn = Math.min(mn, p[0]); mx = Math.max(mx, p[0]); top = Math.max(top, p[1]); } if (mn >= mx) return;
    double[] cy = { 120, 220, 255 }, yel = { 255, 230, 90 }, a = y.dinv(0, 0), b = y.dinv(1280, 720);
    for (double xx : new double[] { mn, mx }) for (double yy = a[1]; yy < b[1]; yy += 14) y.ln(xx, yy, xx, yy + 7, 1.4, cy, 210, tf);
    double[] s = y.dtf((mn + mx) / 2, top + 22); y.ui.text(s[0], s[1], 12, "hull length " + meters(mx - mn), cy, true);
    if ("deck".equals(selK) && selI >= 0 && selI < d.decks.size()) { Design.Deck D = d.decks.get(selI); double yy = dkC(D, (D.x0 + D.x1) / 2); double[] sp = hullSpanAtY(d.blocks, yy);
      if (sp != null) { for (double xx : new double[] { sp[0], sp[1] }) y.ln(xx, yy - 16, xx, yy + 16, 2, yel, 230, tf); y.ln(sp[0], yy + 12, sp[1], yy + 12, 1, yel, 160, tf); double[] q = y.dtf((sp[0] + sp[1]) / 2, yy + 12); y.ui.text(q[0], q[1] + 4, 11, "hull here " + meters(sp[1] - sp[0]), yel, true); } }
  }
  void setMode(String m) { if (mode.equals(m)) return; gunZoomed = false; mode = m; tool = m.equals("rooms") ? "room" : "sel"; pend = null; selK = null; selI = -1; mount = -1; dr = null; y.tool = "edit"; y.sel = -1; y.bsel = -1; y.infoKey = ""; }
  static final class IDrag { String k, h, snap; int i; boolean moved; double gx, gy; Map<String, Object> o0; ArrayList<Object[]> att = new ArrayList<>(); }

  final Yard y; boolean on;
  String tool = "deck"; int wood = Timbers.OAK, stairKind = 0; double dT = DECK_T0, bT = BEAM_T0, wT = WALL_T0;
  String roomType = "galley"; static final double[][] ROOM_COL = { { 255, 170, 80 }, { 120, 190, 255 }, { 190, 150, 255 }, { 255, 130, 150 }, { 255, 220, 100 }, { 200, 120, 100 }, { 130, 230, 170 }, { 170, 170, 170 }, { 100, 220, 220 }, { 200, 200, 130 } };
  static double[] roomCol(String type) { for (int i = 0; i < Design.ROOM_TYPES.length; i++) if (Design.ROOM_TYPES[i][0].equals(type)) return ROOM_COL[i % ROOM_COL.length]; return ROOM_COL[ROOM_COL.length - 1]; }
  String selK; int selI = -1; int mount = -1; boolean ipt, itp, flipNext, showNav;
  double[] pend; IDrag dr; Struct.Heat heat; double[] weakPos; String weakKey, weakWhat = "", heatKey, repKey, navKey; Struct.Support[] rep; Nav nav; double scroll, rscroll;

  final IntGui gui; YardInt(Yard y) { this.y = y; gui = new IntGui(this); }

  // ------------------------------------------------------------------ the room registry, the camera glide and the furniture
  int lockRoom = -1; String furnType = "mess_table"; boolean glide; double gox, goy, gz; LinkedHashMap<String, Double> charged = new LinkedHashMap<>(); boolean chargedInit;
  void glideTo(double tox, double toy, double tz) { gox = tox; goy = toy; gz = tz; glide = true; }
  void focusRoom(int i) {
    Design d = y.td; if (i < 0 || i >= d.rooms.size()) return; Design.Room r = d.rooms.get(i); lockRoom = i; tool = "furn"; pend = null; selK = null; selI = -1; y.infoKey = "";
    double w = Math.max(40, r.x1 - r.x0) + 60, h = Math.max(40, r.y1 - r.y0) + 60, z = Math.min(Math.min(740 / w, 620 / h), 3.0); z = Math.max(YardBase.DZ_MIN, z);
    glideTo(630 - (r.x0 + r.x1) / 2 * z, 370 - (r.y0 + r.y1) / 2 * z, z);
  }
  boolean gunZoomed;
  /** selecting a deck gun: the camera glides to it so that the gun, its ring bolts and its ropes fill the view */
  void focusGun(int i) {
    Design d = y.td; if (i < 0 || i >= d.mounts.size()) return; Design.Mount m = d.mounts.get(i); Data.Cannon t = Data.CANNONS[m.type]; if (t == null || m.band != Design.NOBAND) return;
    double ph = Jx.tr(t.ph) ? t.ph : 18, hw = t.len * 0.5 + Loose.RLEN + 24, w = 2 * hw, h = ph + 40, z = Math.min(Math.min(740 / w, 620 / h), 4.0); z = Math.max(YardBase.DZ_MIN, z);
    gunZoomed = true; glideTo(630 - m.x * z, 370 - (m.y - ph / 2) * z, z);
  }
  void unfocusGun() { if (!gunZoomed) return; gunZoomed = false; double a = y.ox, b = y.oy, c = y.zoom; y.fitView(); glideTo(y.ox, y.oy, y.zoom); y.ox = a; y.oy = b; y.zoom = c; }
  void unlockRoom() { lockRoom = -1; if (tool.equals("furn")) tool = "room"; double a = y.ox, b = y.oy, c = y.zoom; y.fitView(); glideTo(y.ox, y.oy, y.zoom); y.ox = a; y.oy = b; y.zoom = c; }
  /** called every frame by the yard while the interior editor is open */
  public void tick(double dt) {
    gui.keys();
    if (!glide) return;
    if (y.in.wheel != 0 || y.in.mid || (y.in.space && y.in.down)) { glide = false; return; }
    double k = 1 - Math.exp(-9 * dt); y.ox += (gox - y.ox) * k; y.oy += (goy - y.oy) * k; y.zoom += (gz - y.zoom) * k;
    if (Math.abs(gox - y.ox) < 0.4 && Math.abs(goy - y.oy) < 0.4 && Math.abs(gz - y.zoom) < 0.002) { y.ox = gox; y.oy = goy; y.zoom = gz; glide = false; }
  }
  /** the materials follow the furniture of the design: placing charges the stock, removing (delete, undo) gives it back */
  void settleMaterials() {
    if (Roster.R == null) return; LinkedHashMap<String, Double> need = Furniture.need(y.td);
    if (!chargedInit) { charged = need; chargedInit = true; return; }
    HashSet<String> keys = new HashSet<>(need.keySet()); keys.addAll(charged.keySet());
    for (String k : keys) { double dlt = need.getOrDefault(k, 0.0) - charged.getOrDefault(k, 0.0); if (Math.abs(dlt) > 1e-9) Roster.R.addMetal(k, -dlt); }
    charged = need;
  }
  static double[] furnBox(Design.Furn f, Furniture.Type t) { double y0 = t.hang ? f.y : f.y - t.h; return new double[] { f.x - t.w / 2, y0, f.x + t.w / 2, y0 + t.h }; }
  /** the room that holds a piece (its middle point), or -1 */
  static int roomOfFurn(Design d, Design.Furn f) { Furniture.Type t = Furniture.of(f.t); if (t == null) return -1; double[] b = furnBox(f, t); for (int i = 0; i < d.rooms.size(); i++) if (d.rooms.get(i).contains(f.x, (b[1] + b[3]) / 2)) return i; return -1; }
  void addFurn(Design d, double[] lp) {
    if (lockRoom < 0 || lockRoom >= d.rooms.size()) { y.flash("Open a room from the list first (the camera goes there)"); return; }
    Furniture.Type t = Furniture.of(furnType); if (t == null) return; Design.Room r = d.rooms.get(lockRoom); double x = Math.round(lp[0]), yy;
    double[] lt0 = Furniture.light(t); int onj = -1; double ontop = 0;
    if (lt0 != null && !t.hang) for (Design.Furn g : d.furn) { Furniture.Type tj = Furniture.of(g.t); if (tj == null || tj.hang || Furniture.light(tj) != null) continue; double top = g.y - tj.h + 2; if (Math.abs(x - g.x) <= tj.w / 2 && lp[1] > top - 22 && lp[1] < g.y) { if (onj < 0 || top < ontop) { onj = 1; ontop = top; } } }
    if (onj >= 0) yy = Math.round(ontop * 10) / 10.0;                // a lamp or candle clicked above a table or chest stands on top of it
    else if (t.hang) yy = Math.round(lp[1]); else { yy = Nav.surfaceNear(d, x, lp[1], 24); if (Double.isNaN(yy)) { y.flash("Click a floor or a deck: " + t.name.toLowerCase() + " stands on it"); return; } yy = Math.round(yy * 10) / 10.0; }
    Design.Furn nf = new Design.Furn(); nf.x = x; nf.y = yy; double[] bx = furnBox(nf, t); double my = (bx[1] + bx[3]) / 2;
    for (double px : new double[] { x - t.w / 2 + 2, x, x + t.w / 2 - 2 }) if (!r.contains(px, my)) { y.flash("It does not fit in this room"); return; }
    if (d.furn.size() >= 150) { y.flash("Most furniture allowed: 150"); return; }
    String lack = Furniture.lacks(t); if (!lack.isEmpty()) { y.flash("Not enough materials: missing " + lack + " (buy them in the shop)"); return; }
    y.pushUndo(y.snap()); Map<String, Object> m = new LinkedHashMap<>(); m.put("t", t.id); m.put("x", x); m.put("y", yy); m.put("flip", flipNext); y.list("furn").add(m); selK = "furn"; selI = y.count("furn") - 1; y.refresh(true);
  }
  boolean hullTool() { return on && (tool.equals("hull") || tool.equals("ammo")); }
  void enter() { chargedInit = false; lockRoom = -1; glide = false; y.settleDrag(); on = true; pend = null; selK = null; selI = -1; mount = -1; dr = null; y.tool = "edit"; y.sel = -1; y.psel = -1; y.band = -1; y.selMount = -1; y.multiOn = false; y.infoKey = ""; }
  void exit() { y.settleDrag(); dr = null; on = false; farWall = false; if (Lay.onOther(y.d)) { Lay.setActive(y.d, Lay.center(y.d)); y.refresh(false); } pend = null; y.infoKey = ""; }
  void flipKey() { Map<String, Object> o = selItem(); if (o != null && "bed".equals(selK)) { y.pushUndo(y.snap()); o.put("flip", !b(o, "flip")); y.refresh(true); } else flipNext = !flipNext; }
  void cancel() { rpts.clear(); pend = null; selK = null; selI = -1; mount = -1; grp.clear(); boxA = boxB = null; }

  // ------------------------------------------------------------------ typed helpers
  static Design.Deck deckOf(Map<String, Object> m) {
    Design.Deck k = new Design.Deck(); k.x0 = n(m, "x0"); k.x1 = n(m, "x1"); k.y = n(m, "y"); k.t = n(m, "t"); k.w = (int) n(m, "w", 0); k.full = b(m, "full");
    k.pts = m.get("pts") != null ? Js.pts(m.get("pts")) : null; k.tp = m.get("tp") != null ? Js.pts(m.get("tp")) : null; return k;
  }
  List<Object> lst(String k) { return y.list(k.equals("deck") ? "decks" : k.equals("beam") ? "beams" : k.equals("wall") ? "walls" : k.equals("bed") ? "beds" : k.equals("room") ? "rooms" : k.equals("furn") ? "furn" : "stairs"); }
  Map<String, Object> item(String k, int i) { List<Object> l = lst(k); return i >= 0 && i < l.size() ? O(l.get(i)) : null; }
  Map<String, Object> selItem() { return selK == null ? null : item(selK, selI); }
  double dt(String k) { return k.equals("deck") ? dT : k.equals("wall") ? wT : bT; }
  static String woodName(int w) { Timbers.Timber t = Timbers.structOf(w); return t.name + (t.iron ? "  [iron]" : ""); }

  /** magnet to guns, beam ends, deck ends, the hull skin and deck faces; otherwise a 2 px grid */
  double[] snap(Design d, double x, double yy, boolean free) {
    double R = 9 / y.zoom; if (free || !gui.snapOn || y.in.alt) return new double[] { x, yy };
    double[] best = null; double bd = R;
    for (Design.Mount m : d.mounts) { if (!gOn(m)) continue; double k = Math.hypot(m.x - x, m.y - yy); if (k < bd) { bd = k; best = new double[] { m.x, m.y }; } }
    for (Design.Beam B : d.beams) for (double[] q : new double[][] { B.a, B.b }) { double k = Math.hypot(q[0] - x, q[1] - yy); if (k < bd) { bd = k; best = new double[] { q[0], q[1] }; } }
    for (Design.Deck D : d.decks) for (double xe : new double[] { D.x0, D.x1 }) for (double ye : new double[] { dkTop(D, xe), dkTop(D, xe) + dkT(D, xe) }) { double k = Math.hypot(xe - x, ye - yy); if (k < bd) { bd = k; best = new double[] { xe, ye }; } }
    if (best != null) return best;
    for (Block bl : d.blocks) for (int i = 0; i < bl.pts.length; i++) { double[] r = distSeg(x, yy, bl.pts[i], bl.pts[(i + 1) % bl.pts.length]); if (r[0] < bd) { bd = r[0]; best = new double[] { r[1], r[2] }; } }
    if (best != null) return best;
    for (Design.Deck D : d.decks) if (x >= D.x0 - 1 && x <= D.x1 + 1) { double tp = dkTop(D, x), bt = tp + dkT(D, x); if (Math.abs(yy - tp) < R) return new double[] { x, tp }; if (Math.abs(yy - bt) < R) return new double[] { x, bt }; }
    return new double[] { Math.round(x / 2) * 2, Math.round(yy / 2) * 2 };
  }
  /** a point of a stair end: on a floor / deck / the weather deck near the cursor, null when nothing is near */
  static final double STAIR_SNAP = 34;                     // forgiving: a stair end snaps to the nearest floor, deck or top deck this close
  /** every surface a sailor can stand on at x (floor, deck tops, top deck) with room to stand (headroom): the only places a stair end may rest */
  static ArrayList<Double> walkable(Design d, double x) {
    ArrayList<Double> r = new ArrayList<>(); double[] col = Interior.hullColumn(d, x); if (col == null) return r;
    double fy = col[1] - Nav.FLOOR_IN; if (fy - Nav.ceilingAbove(d, x, fy, col[0]) >= Nav.CREW_H) r.add(fy);
    for (Design.Deck e : d.decks) if (Interior.deckAt(e, x) && x >= e.x0 && x <= e.x1) { double ty = Interior.dkTop(e, x); if (ty > col[0] && ty - Nav.ceilingAbove(d, x, ty, col[0]) >= Nav.CREW_H) r.add(ty); }
    for (double[] f : Interior.blockFloors(d, x)) if (f[0] - Math.max(f[1], Nav.ceilingAbove(d, x, f[0], f[1])) >= Nav.CREW_H) r.add(f[0]);
    double wy = Nav.weatherY(d, x); if (!Double.isNaN(wy)) r.add(wy);
    return r;
  }
  double[] stairEnd(Design d, double x, double yy) {
    x = Math.round(x); double best = Double.NaN, bd = STAIR_SNAP;
    for (double v : walkable(d, x)) if (Math.abs(v - yy) < bd) { bd = Math.abs(v - yy); best = v; }
    double[] edge = null; double ed = bd;      // the edge of a hull piece or structure is a deck at any angle: a stair or ladder may end on it
    for (Block bl : d.blocks) for (int i = 0; i < bl.pts.length; i++) { double[] r = Geo.distSeg(x, yy, bl.pts[i], bl.pts[(i + 1) % bl.pts.length]); if (r[0] < ed - 0.5) { ed = r[0]; edge = new double[] { Math.round(r[1]), Math.round(r[2] * 10) / 10.0 }; } }
    if (edge != null) return edge;
    return Double.isNaN(best) ? null : new double[] { x, best };
  }
  /** the walkable surface at x nearest to yy that is at least `rise` px above `below` (the foot); a click a few pixels past a deck's end slides back onto it */
  double[] stairTopAbove(Design d, double x0, double yy, double below, double rise) {
    for (int k = 0; k <= 8; k++) for (int sg = -1; sg <= 1; sg += 2) {
      if (k == 0 && sg > 0) continue; double x = Math.round(x0) + sg * k * 3, best = Double.NaN, bd = 60;
      for (double v : walkable(d, x)) if (v <= below - rise && Math.abs(v - yy) < bd) { bd = Math.abs(v - yy); best = v; }
      if (!Double.isNaN(best)) return new double[] { x, best };
    }
    return null;
  }
  /** what lies under the cursor: {kind, index} */
  Object[] hit(Design d, double x, double yy) {
    double R = 12 / y.zoom;
    for (int i = 0; i < d.mounts.size(); i++) { Design.Mount m = d.mounts.get(i); if (!gOn(m)) continue; if (Math.hypot(m.x - x, m.y - (m.band != Design.NOBAND ? 0 : 8) - yy) < R + 4 / y.zoom && Math.hypot(m.x - x, m.y - yy) < R + 10) return new Object[] { "mount", i }; }
    for (int i = 0; i < d.beds.size(); i++) { Design.Bed b = d.beds.get(i); if (Math.abs(b.x - x) <= b.w() / 2 + 2 && yy <= b.y + 3 && yy >= b.y - b.h() - 2) return new Object[] { "bed", i }; }
    for (int i = 0; i < d.stairs.size(); i++) { Design.Stair s = d.stairs.get(i); if (distSeg(x, yy, new double[] { s.x0, s.y0 }, new double[] { s.x1, s.y1 })[0] <= 7 + 3 / y.zoom) return new Object[] { "stair", i }; }
    for (int i = d.furn.size() - 1; i >= 0; i--) { Design.Furn f = d.furn.get(i); Furniture.Type t = Furniture.of(f.t); if (t == null) continue; double[] b = furnBox(f, t); if (x >= b[0] && x <= b[2] && yy >= b[1] && yy <= b[3]) return new Object[] { "furn", i }; }
    Object[] best = null; double bd = 1e9;
    if (rooms()) for (int i = 0; i < d.walls.size(); i++) { Design.Wall B = d.walls.get(i); double[] r = distSeg(x, yy, B.a, B.b); if (r[0] <= B.t / 2 + 4 / y.zoom && r[0] < bd) { bd = r[0]; best = new Object[] { "wall", i }; } }
    if (!rooms()) for (int i = 0; i < d.beams.size(); i++) { Design.Beam B = d.beams.get(i); double[] r = distSeg(x, yy, B.a, B.b); if (r[0] <= B.t / 2 + 4 / y.zoom && r[0] < bd) { bd = r[0]; best = new Object[] { "beam", i }; } }
    for (int i = 0; i < d.decks.size(); i++) { Design.Deck D = d.decks.get(i); if (x >= D.x0 - 3 && x <= D.x1 + 3 && Math.abs(yy - dkC(D, x)) <= dkT(D, x) / 2 + 3) { double k = Math.abs(yy - dkC(D, x)); if (k < bd) { bd = k; best = new Object[] { "deck", i }; } } }
    if (best == null) for (int i = d.rooms.size() - 1; i >= 0; i--) { Design.Room r = d.rooms.get(i); if (r.contains(x, yy)) return new Object[] { "room", i }; }
    return best;
  }
  String handle(Design d, double[] lp) {
    if (selK == null) return null; double R = 10 / y.zoom;
    if (selK.equals("deck")) {
      if (selI >= d.decks.size()) return null; Design.Deck o = d.decks.get(selI);
      if (ipt && o.pts != null) for (int k = 0; k < o.pts.length; k++) if (Math.hypot(lp[0] - o.pts[k][0], lp[1] - dkC(o, o.pts[k][0])) < R) return "p" + k;
      if (itp && o.tp != null) for (int k = 0; k < o.tp.length; k++) if (Math.hypot(lp[0] - o.tp[k][0], lp[1] - dkTop(o, o.tp[k][0])) < R) return "t" + k;
      if (Math.hypot(lp[0] - o.x0, lp[1] - dkC(o, o.x0)) < R) return "e0"; if (Math.hypot(lp[0] - o.x1, lp[1] - dkC(o, o.x1)) < R) return "e1"; return null;
    }
    if (selK.equals("beam")) { if (selI >= d.beams.size()) return null; Design.Beam o = d.beams.get(selI); if (Math.hypot(lp[0] - o.a[0], lp[1] - o.a[1]) < R) return "a"; if (Math.hypot(lp[0] - o.b[0], lp[1] - o.b[1]) < R) return "b"; return null; }
    if (selK.equals("wall")) { if (selI >= d.walls.size()) return null; Design.Wall o = d.walls.get(selI); if (Math.hypot(lp[0] - o.a[0], lp[1] - o.a[1]) < R) return "a"; if (Math.hypot(lp[0] - o.b[0], lp[1] - o.b[1]) < R) return "b"; return null; }
    if (selK.equals("room")) { if (selI >= d.rooms.size()) return null; Design.Room o = d.rooms.get(selI); for (int k = 0; k < o.pts.length; k++) if (Math.hypot(lp[0] - o.pts[k][0], lp[1] - o.pts[k][1]) < R) return "c" + k; return null; }
    if (selK.equals("stair")) { if (selI >= d.stairs.size()) return null; Design.Stair o = d.stairs.get(selI); if (Math.hypot(lp[0] - o.x0, lp[1] - o.y0) < R) return "a"; if (Math.hypot(lp[0] - o.x1, lp[1] - o.y1) < R) return "b"; return null; }
    return null;
  }

  // ------------------------------------------------------------------ room zones and wall openings
  /** the points of the room being drawn (click the first point again, or press Enter, to close it) */
  ArrayList<double[]> rpts = new ArrayList<>(); boolean roomRect;
  void roomClick(Design d, double[] lp, boolean shift) {
    double[] p = { Math.round(lp[0]), Math.round(lp[1]) };
    if (roomRect) { if (rpts.isEmpty()) { rpts.add(p); return; } double[] a = rpts.get(0); rpts.clear(); finishRoom(d, new double[][] { a, { p[0], a[1] }, p, { a[0], p[1] } }); return; }
    if (rpts.size() >= 3 && Math.hypot(p[0] - rpts.get(0)[0], p[1] - rpts.get(0)[1]) < 12 / y.zoom) { closeRoom(d); return; }
    if (rpts.size() >= 40) { y.flash("Most room corners: 40"); return; }
    rpts.add(p);
  }
  void closeRoom(Design d) { if (rpts.size() < 3) { y.flash("A room needs at least 3 corners"); return; } double[][] P = rpts.toArray(new double[0][]); rpts.clear(); finishRoom(d, P); }
  void finishRoom(Design d, double[][] P) {
    double ar = 0; for (int i = 0; i < P.length; i++) { double[] a = P[i], b = P[(i + 1) % P.length]; ar += a[0] * b[1] - b[0] * a[1]; } if (Math.abs(ar) / 2 < 400) { y.flash("That room is too small"); return; }
    double cx = 0, cy = 0; for (double[] q : P) { cx += q[0]; cy += q[1]; } cx /= P.length; cy /= P.length;
    boolean in = d.inFree(cx, cy); if (!in) { y.flash("A room belongs inside the hull, not inside its solid wall"); return; }
    if (d.rooms.size() >= 60) { y.flash("Most rooms allowed: 60"); return; }
    y.pushUndo(y.snap()); Map<String, Object> nr = new LinkedHashMap<>(); nr.put("pts", Js.ptsList(P)); nr.put("type", roomType);
    y.list("rooms").add(nr); selK = "room"; selI = y.count("rooms") - 1; tool = "sel"; y.refresh(true);
  }
  static final String[] SLEEP_ROOMS = { "quarters", "captain", "wardroom", "quartermaster", "cockpit" };
  /** a bunk bed belongs to a sleeping room when its middle or either end stands in one (a bed pushed against the room's edge still counts) */
  static boolean sleepRoomNear(Design d, double x, double yy, double w) { return sleepRoomAt(d, x, yy) || sleepRoomAt(d, x - w / 2 + 6, yy) || sleepRoomAt(d, x + w / 2 - 6, yy); }
  static boolean sleepRoomAt(Design d, double x, double yy) { for (Design.Room r : d.rooms) if (r.contains(x, yy)) for (String t : SLEEP_ROOMS) if (t.equals(r.type)) return true; return false; }
  List<Object> openList(int bi) { Map<String, Object> m = y.blk(bi); Object o = m == null ? null : m.get("open"); return o == null ? null : L(o); }
  static double[] openAt(List<Object> l, int k) { List<Object> e = L(l.get(k)); return new double[] { n(e.get(0), 0), n(e.get(1), 0), n(e.get(2), 0) }; }
  void setOpen(int bi, int k, double e, double t0, double t1) { List<Object> l = openList(bi); List<Object> el = new ArrayList<>(); el.add(e); el.add(t0); el.add(t1); l.set(k, el); }
  static double[] edgePt(double[][] P, int e, double t) { double[] p = P[e], q = P[(e + 1) % P.length]; return new double[] { p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t }; }
  static double edgeLen(double[][] P, int e) { double[] p = P[e], q = P[(e + 1) % P.length]; return Math.hypot(q[0] - p[0], q[1] - p[1]); }
  static double edgeT(double[][] P, int e, double x, double yy) { double[] p = P[e], q = P[(e + 1) % P.length]; double dx = q[0] - p[0], dy = q[1] - p[1], l2 = dx * dx + dy * dy; return l2 < 1e-9 ? 0 : clamp(((x - p[0]) * dx + (yy - p[1]) * dy) / l2, 0, 1); }
  /** the Opening tool: click an edge of a structure to open a stretch of its wall; its two end points slide along the edge; Shift+click an end point to close the opening again */
  void pressOpen(Design d, double[] lp, boolean shift) {
    double R = 10 / y.zoom; int nb = y.count("blocks"); boolean ctrl = y.in != null && y.in.ctrl;
    if (shift || ctrl) for (int bi = 0; bi < nb; bi++) {                       // Shift / Ctrl+click anywhere on an open stretch closes that stretch
      Map<String, Object> bm = y.blk(bi); if (bm == null) continue; List<Object> ol = openList(bi); if (ol == null) continue; double[][] P = y.pts(bi);
      for (int k = 0; k < ol.size(); k++) { double[] o = openAt(ol, k); if ((int) o[0] >= P.length) continue; double[] qa = edgePt(P, (int) o[0], o[1]), qb = edgePt(P, (int) o[0], o[2]);
        if (distSeg(lp[0], lp[1], qa, qb)[0] < R * 1.3) { y.pushUndo(y.snap()); ol.remove(k); if (ol.isEmpty()) bm.remove("open"); y.refresh(true); y.flash("Opening closed"); return; } } }
    for (int bi = 0; bi < nb; bi++) {
      Map<String, Object> bm = y.blk(bi); if (bm == null) continue; List<Object> ol = openList(bi); if (ol == null) continue; double[][] P = y.pts(bi);
      for (int k = 0; k < ol.size(); k++) { double[] o = openAt(ol, k); if ((int) o[0] >= P.length) continue;
        double[] qa = edgePt(P, (int) o[0], o[1]), qb = edgePt(P, (int) o[0], o[2]); int nearEnd = Math.hypot(lp[0] - qb[0], lp[1] - qb[1]) < Math.hypot(lp[0] - qa[0], lp[1] - qa[1]) ? 1 : 0;   // when both ends are close, the nearer one is taken
        for (int end = nearEnd; end < 2; end++) { double[] q = edgePt(P, (int) o[0], o[1 + end]);
          if (Math.hypot(lp[0] - q[0], lp[1] - q[1]) < R) {
            if (shift) { y.pushUndo(y.snap()); ol.remove(k); if (ol.isEmpty()) bm.remove("open"); y.refresh(true); y.flash("Opening closed"); return; }
            dr = new IDrag(); dr.k = "open"; dr.i = bi; dr.h = (end == 0 ? "a" : "b") + k; dr.snap = y.snap(); return;
          } }
      }
    }
    for (int bi = 0; bi < nb; bi++) {                                           // a click on any opened stretch (of any piece, even where two pieces share an edge) closes the nearest one
      Map<String, Object> bm = y.blk(bi); if (bm == null) continue; List<Object> ol = openList(bi); if (ol == null) continue; double[][] P = y.pts(bi);
      for (int k = 0; k < ol.size(); k++) { double[] o = openAt(ol, k); if ((int) o[0] >= P.length) continue; double[] qa = edgePt(P, (int) o[0], o[1]), qb = edgePt(P, (int) o[0], o[2]);
        if (distSeg(lp[0], lp[1], qa, qb)[0] < R * 1.3 && Math.hypot(lp[0] - qa[0], lp[1] - qa[1]) > R && Math.hypot(lp[0] - qb[0], lp[1] - qb[1]) > R) { y.pushUndo(y.snap()); ol.remove(k); if (ol.isEmpty()) bm.remove("open"); y.refresh(true); y.flash("Opening closed (click the edge again to open a new stretch)"); return; } } }
    int bb = -1, be = -1; double bd = R * 1.6;
    for (int bi = 0; bi < nb; bi++) { Map<String, Object> bm = y.blk(bi); if (bm == null) continue; double[][] P = y.pts(bi); for (int e = 0; e < P.length; e++) { double r = distSeg(lp[0], lp[1], P[e], P[(e + 1) % P.length])[0]; if (r < bd) { bd = r; bb = bi; be = e; } } }
    if (bb < 0) { y.flash("Click the edge of a hull piece or structure (castle, poop deck, gallery...) to open its wall"); return; }
    double[][] P = y.pts(bb); double len = edgeLen(P, be), t = edgeT(P, be, lp[0], lp[1]), h = Math.min(0.5, 12 / Math.max(1, len)), t0 = Math.max(0, t - h), t1 = Math.min(1, t + h);
    List<Object> ol = openList(bb); if (ol != null) for (int k = 0; k < ol.size(); k++) { double[] o = openAt(ol, k); if ((int) o[0] == be && o[1] < t1 + 0.0001 && o[2] > t0 - 0.0001) { double[] o2 = openAt(ol, k); double[] qa2 = edgePt(P, be, o2[1]), qb2 = edgePt(P, be, o2[2]); if (Math.hypot(lp[0] - qa2[0], lp[1] - qa2[1]) > R * 1.3 && Math.hypot(lp[0] - qb2[0], lp[1] - qb2[1]) > R * 1.3) { y.pushUndo(y.snap()); ol.remove(k); if (ol.isEmpty()) y.blk(bb).remove("open"); y.refresh(true); y.flash("Opening closed (click the edge again to open a new stretch)"); return; } y.flash("Drag the end point to change this opening"); return; } }
    if ((t1 - t0) * len < 6) { y.flash("Not enough wall there"); return; }
    y.pushUndo(y.snap()); List<Object> el = new ArrayList<>(); el.add((double) be); el.add(t0); el.add(t1); y.blk(bb).computeIfAbsent("open", kk -> new ArrayList<Object>()); L(y.blk(bb).get("open")).add(el); y.refresh(true);
    int kn = L(y.blk(bb).get("open")).size() - 1; dr = new IDrag(); dr.k = "open"; dr.i = bb; dr.h = "b" + kn; dr.gx = t; dr.gy = 1; dr.snap = null;       // keep the button down and drag: the stretch grows from where you clicked to where you let go
  }
  void dragOpen(IDrag r, double[] lp) {
    double[][] P = y.pts(r.i); List<Object> ol = openList(r.i); int k = Integer.parseInt(r.h.substring(1)); if (P == null || ol == null || k >= ol.size()) return; double[] o = openAt(ol, k); int e = (int) o[0]; if (e >= P.length) return;
    double len = edgeLen(P, e), minT = 6 / Math.max(1, len), t = edgeT(P, e, lp[0], lp[1]), lo = 0, hi = 1;
    for (int j = 0; j < ol.size(); j++) { if (j == k) continue; double[] q = openAt(ol, j); if ((int) q[0] != e) continue; if (q[2] <= o[1] + 1e-6) lo = Math.max(lo, q[2]); else if (q[1] >= o[2] - 1e-6) hi = Math.min(hi, q[1]); }
    if (r.gy == 1) { double ta = r.gx, t0 = Math.min(ta, t), t1 = Math.max(ta, t); if (t1 - t0 < minT) { t0 = Math.max(lo, ta - minT / 2); t1 = Math.min(hi, t0 + minT); } setOpen(r.i, k, e, Math.max(lo, t0), Math.min(hi, t1)); return; }
    if (r.h.charAt(0) == 'a') setOpen(r.i, k, e, clamp(t, lo, o[2] - minT), o[2]); else setOpen(r.i, k, e, o[1], clamp(t, o[1] + minT, hi));
  }
  // ------------------------------------------------------------------ adding
  void addDeck(Design d, double yy) {
    double t = dT;
    if (Interior.hullSpanAtY(d.blocks, yy + t / 2) == null) { y.flash("Click inside the hull"); return; }
    for (Design.Deck q : d.decks) { double xm = clamp(0, q.x0, q.x1); if (Math.abs(dkC(q, xm) - (yy + t / 2)) < Math.max(6, t)) { y.flash("There is a deck there already (select it to edit)"); return; } }
    if (d.decks.size() >= MAX_DECKS) { y.flash("Most decks allowed: " + MAX_DECKS); return; }
    y.pushUndo(y.snap());
    Map<String, Object> nd = new LinkedHashMap<>(); nd.put("x0", 0.0); nd.put("x1", 10.0); nd.put("y", (double) Math.round(yy)); nd.put("t", t); nd.put("w", (double) wood); nd.put("full", true);
    y.list("decks").add(nd); Sea.syncDecks(y.d); y.sync();
    if (!deckInside(y.td, y.td.decks.get(y.td.decks.size() - 1))) { y.restore(y.undo.remove(y.undo.size() - 1)); y.undoN--; y.refresh(false); y.flash("A deck must lie inside the hull"); return; }
    if (Nav.bedCut(y.td) >= 0) { y.restore(y.undo.remove(y.undo.size() - 1)); y.undoN--; y.refresh(false); y.flash("A deck cannot go through a bunk bed"); return; }
    selK = "deck"; selI = y.count("decks") - 1; tool = "sel"; y.refresh(true);
  }
  /** a piece that reaches both hull walls goes on following them (full) */
  boolean segFull(Design d, Map<String, Object> o, double[] sg) {
    Design.Deck D2 = deckOf(o); double[] sl = Interior.hullSpanAtY(d.blocks, dkC(D2, sg[0])), sr = Interior.hullSpanAtY(d.blocks, dkC(D2, sg[1]));
    return sl != null && sr != null && sg[0] - sl[0] < 8 && sr[1] - sg[1] < 8;
  }
  /** the stretches of a deck that lie inside the hull (at least 10 px long; gaps under 6 px do not split it) */
  static List<double[]> deckSegments(Design d, Design.Deck D) {
    ArrayList<double[]> out = new ArrayList<>(); double st = 2, start = Double.NaN, last = Double.NaN;
    for (double x = D.x0; x <= D.x1 + 0.01; x += st) {
      double xx = Math.min(x, D.x1), yy = dkC(D, xx); boolean in = false; for (Block bl : d.blocks) if (Geo.ptNearPoly(bl.pts, xx, yy, 3)) { in = true; break; }
      if (in) { if (Double.isNaN(start)) start = xx; last = xx; }
      else if (!Double.isNaN(start) && xx - last > 6) { if (last - start >= 10) out.add(new double[] { start, last }); start = Double.NaN; }
    }
    if (!Double.isNaN(start) && last - start >= 10) out.add(new double[] { start, last }); return out;
  }
  static boolean deckInside(Design d, Design.Deck D) { return Sea.deckInside(d, D, 4); }
  /** the Door tool: a doorway (a gap DOOR_H tall, its foot on the nearest floor) in the wall that is clicked; Shift+click a doorway takes it out */
  void pressDoor(Design d, double[] lp, boolean shift) {
    int wi = -1; double bd = 1e9; for (int i = 0; i < d.walls.size(); i++) { Design.Wall W = d.walls.get(i); double[] r = distSeg(lp[0], lp[1], W.a, W.b); if (r[0] <= W.t / 2 + 6 / y.zoom && r[0] < bd) { bd = r[0]; wi = i; } }
    if (wi < 0) { y.flash("Click a wall to put a door in it"); return; }
    Design.Wall W = d.walls.get(wi); double l = W.len(); double tc = Math.max(0, Math.min(1, ((lp[0] - W.a[0]) * (W.b[0] - W.a[0]) + (lp[1] - W.a[1]) * (W.b[1] - W.a[1])) / (l * l)));
    List<Object> dl = L(y.list("walls").get(wi) instanceof Map ? O(y.list("walls").get(wi)).get("doors") : null);
    for (int k = 0; k < W.doors.size(); k++) { double[] e = W.doors.get(k); if (tc >= e[0] - 0.01 && tc <= e[1] + 0.01) { if (shift && dl != null) { y.pushUndo(y.snap()); dl.remove(k); y.refresh(true); y.flash("Doorway closed"); } else y.flash("There is a doorway here (Shift+click removes it)"); return; } }
    double dyl = W.b[1] - W.a[1]; if (Math.abs(dyl) < 0.5 * l) { y.flash("Doors go in upright walls"); return; }
    // the foot of the door stands on the floor right under the click (a deck or the hull floor, never the roof); no floor under it: no door
    double wx = W.a[0] + (W.b[0] - W.a[0]) * tc, wy = W.a[1] + dyl * tc, floorY = Double.NaN;
    double hf = Nav.floorY(d, wx); if (!Double.isNaN(hf) && hf >= wy - 6) floorY = hf;
    for (Design.Deck D : d.decks) { if (wx < D.x0 || wx > D.x1) continue; double top = dkC(D, wx) - dkT(D, wx) / 2; if (top >= wy - 6 && (Double.isNaN(floorY) || top < floorY)) floorY = top; }
    if (Double.isNaN(floorY)) { y.flash("No floor under that spot: a door needs a floor to stand on"); return; }
    double ty0 = Math.min(W.a[1], W.b[1]), ty1 = Math.max(W.a[1], W.b[1]); if (floorY > ty1 + 4 || floorY < ty0 + 20) { y.flash("The wall does not reach down to that floor"); return; }
    double head = Nav.headroom(d, wx, floorY), dh = Math.min(Math.min(Design.Wall.DOOR_H, head - 2), floorY - ty0); if (dh < 40) { y.flash("Not enough height for a door here"); return; }
    double tf = (floorY - W.a[1]) / dyl, tt = (floorY - dh - W.a[1]) / dyl, t0 = Math.max(0, Math.min(tf, tt)), t1 = Math.min(1, Math.max(tf, tt));
    for (double[] e : W.doors) if (t0 < e[1] && t1 > e[0]) { y.flash("It would overlap another doorway"); return; }
    y.pushUndo(y.snap()); Map<String, Object> wm = O(y.list("walls").get(wi)); List<Object> nl = L(wm.get("doors")); if (nl == null) { nl = new ArrayList<>(); wm.put("doors", nl); }
    List<Object> el = new ArrayList<>(); el.add(Math.round(t0 * 1000) / 1000.0); el.add(Math.round(t1 * 1000) / 1000.0); nl.add(el); y.refresh(true); y.flash("Doorway made");
  }
  void addWall(Design d, double[] a, double[] b2) {
    Design.Wall W = new Design.Wall(); W.a = new double[] { Math.round(a[0]), Math.round(a[1]) }; W.b = new double[] { Math.round(b2[0]), Math.round(b2[1]) }; W.t = wT; W.w = wood;
    if (W.len() < 8) { y.flash("Too short"); return; } if (d.walls.size() >= MAX_WALLS) { y.flash("Most walls allowed: " + MAX_WALLS); return; }
    Design.Beam B = W.asBeam(); if (!Sea.cropBeam(d, B)) { y.flash("A wall must stand inside the hull (the part outside is cut off)"); return; } W.a = B.a; W.b = B.b;
    { Design t2 = Design.parse(Js.str(y.d)); t2.walls.add(W); if (Nav.bedCut(t2) >= 0) { y.flash("A wall cannot go through a bunk bed"); return; } }
    y.pushUndo(y.snap()); Map<String, Object> m = new LinkedHashMap<>(); m.put("a", pt(W.a[0], W.a[1])); m.put("b", pt(W.b[0], W.b[1])); m.put("t", W.t); m.put("w", (double) W.w); y.list("walls").add(m); y.refresh(true);
  }
  void addBeam(Design d, double[] a, double[] b2) {
    Design.Beam B = new Design.Beam(); B.a = new double[] { Math.round(a[0]), Math.round(a[1]) }; B.b = new double[] { Math.round(b2[0]), Math.round(b2[1]) }; B.t = bT; B.w = wood;
    if (Sea.beamLen(B) < 8) { y.flash("Too short"); return; } if (d.beams.size() >= MAX_BEAMS) { y.flash("Most beams allowed: " + MAX_BEAMS); return; }
    if (!Sea.cropBeam(d, B)) { y.flash("A beam must cross the hull (the part outside is cut off)"); return; } if (Sea.beamOverlap(d.beams, B) >= 2) { y.flash("Two beams on each other is the most"); return; }
    { Design t2 = Design.parse(Js.str(y.d)); t2.beams.add(B); if (Nav.bedCut(t2) >= 0) { y.flash("A beam cannot go through a bunk bed"); return; } }
    y.pushUndo(y.snap()); Map<String, Object> m = new LinkedHashMap<>(); m.put("a", pt(B.a[0], B.a[1])); m.put("b", pt(B.b[0], B.b[1])); m.put("t", B.t); m.put("w", (double) B.w); y.list("beams").add(m); y.refresh(true);
  }
  static double ldW = 0.9; static int ldKind = 0;
  /** crew doorways into the next layer: a frame on the deck; green = wide enough for a man (the number is how many walk through side by side), red = too narrow */
  void layerDoors(cp.draw.Painter dr, Design d, Gfx.Tf tf) {
    for (Design.LDoor k : d.ldoors) { int ln = k.lanes(); double[] col = ln > 0 ? new double[] { 120, 230, 150 } : new double[] { 255, 120, 100 }, h = { Design.LDoor.H }; double wpx = Math.max(8, k.w * Data.PX_PER_M);
      final Design.LDoor kd = k; cp.draw.DoorArt.BEHIND = G -> { Design g = kd.to >= 0 && Lay.has(y.d) ? lyDesign(kd.to) : null; if (g == null) return; double[][] win = Gfx.map(tf, G); cp.draw.ClipPainter cp2 = new cp.draw.ClipPainter(dr, win); GfxInside.interior(cp2, g.decks, g.beams, g.walls, tf, 235, null, null); GfxInside.furniture(cp2, g.furn, tf, 235); GfxInside.stairs(cp2, g.stairs, tf, 235, allOk(g.stairs.size())); GfxInside.beds(cp2, g.beds, tf, 235, allOk(g.beds.size()), g); };
      try { cp.draw.DoorArt.draw(dr, k.x, k.y, k.w, k.kind, tf, 255); } finally { cp.draw.DoorArt.BEHIND = null; } if (ln <= 0) { Gfx.line(dr, k.x - wpx / 2, k.y - h[0], k.x + wpx / 2, k.y, 2, col, 255, tf); Gfx.line(dr, k.x + wpx / 2, k.y - h[0], k.x - wpx / 2, k.y, 2, col, 255, tf); }
      double[] q = y.dtf(k.x, k.y - h[0] - 4); y.ui.text(q[0], q[1] - 12, 10, String.format(java.util.Locale.ROOT, "%.1f m  %s", k.w, ln > 0 ? ln + (ln == 1 ? " lane" : " lanes") : "TOO NARROW"), col, true); }
  }
  /** a doorway into the next layer (toward the centre, or outward from the centre) on the deck nearest the click; clicking one removes it */
  void addLDoor(Design d, double[] lp) {
    if (!Lay.has(y.d)) { y.flash("There is only one layer. Add a layer first (side view, layers)."); return; }
    for (int i = 0; i < d.ldoors.size(); i++) { Design.LDoor k = d.ldoors.get(i); if (Math.abs(k.x - lp[0]) < 14 && lp[1] > k.y - Design.LDoor.H - 6 && lp[1] < k.y + 6) { y.pushUndo(y.snap()); y.list("ldoors").remove(i); y.refresh(true); return; } }
    double sy = Nav.surfaceNear(d, lp[0], lp[1], 40); if (Double.isNaN(sy)) { y.flash("A layer door needs a floor or deck at its foot: click on one"); return; }
    List<Integer> ord = Lay.order(y.d); int at = ord.indexOf(Lay.active(y.d)), to = at + 1 < ord.size() ? ord.get(at + 1) : at > 0 ? ord.get(at - 1) : -1; if (to < 0) { y.flash("There is no other layer to open into"); return; }
    y.pushUndo(y.snap()); Map<String, Object> o = new LinkedHashMap<>(); o.put("x", Math.round(lp[0] * 10) / 10.0); o.put("y", Math.round(sy * 10) / 10.0); o.put("w", ldW); o.put("to", (double) to); o.put("kind", (double) ldKind); y.list("ldoors").add(o); y.refresh(true);
  }
  /** a door in the hull's side at the floor level nearest the click; clicking one removes it */
  void addHDoor(Design d, double[] lp) {
    for (int i = 0; i < d.hdoors.size(); i++) { Design.HDoor k = d.hdoors.get(i); if (Math.abs(k.x - lp[0]) < 14 && lp[1] > k.y - Design.HDoor.H - 6 && lp[1] < k.y + 6) { y.pushUndo(y.snap()); y.list("hdoors").remove(i); y.refresh(true); return; } }
    double[] e = hullEdge(d, lp[0], lp[1]); if (e == null) { y.flash("Click the hull's edge (the planking's outer side) at a floor or a deck"); return; }
    double sy = Nav.surfaceNear(d, e[0] - e[1] * 12, lp[1] + Design.HDoor.H * 0.5, 40); if (Double.isNaN(sy)) { y.flash("A door needs a floor or deck at its foot: build one there first"); return; }
    double[] e2 = hullEdge(d, e[0], sy - 22); if (e2 == null) e2 = e;
    y.pushUndo(y.snap()); Map<String, Object> o = new LinkedHashMap<>(); o.put("x", Math.round(e2[0] * 10) / 10.0); o.put("y", Math.round(sy * 10) / 10.0); o.put("face", e2[1]); y.list("hdoors").add(o); y.refresh(true);
  }
  /** the hull's outline at this height near x: {edge x, outward direction} or null */
  double[] hullEdge(Design d, double x, double yy) {
    double best = 1e9; double[] r = null;
    for (int k = -40; k <= 40; k++) { double a = x + k, b = a + 1; boolean ia = d.inHull(a, yy), ib = d.inHull(b, yy); if (ia == ib) continue; double dd = Math.abs(k + 0.5); if (dd < best) { best = dd; r = new double[] { ia ? a + 0.5 : b - 0.5, ia ? 1 : -1 }; } }
    return r;
  }
  boolean bedClash(Design d, double x, double yy, int except) { return bedClash(d, x, yy, except, false); }
  boolean bedClash(Design d, double x, double yy, int except, boolean ham) {
    for (int i = 0; i < d.beds.size(); i++) { if (i == except) continue; Design.Bed o = d.beds.get(i); double need = o.hammock && ham ? 20 : (o.w() + (ham ? Nav.HAM_W : Nav.BED_W)) / 2 + 2; if (Math.abs(o.x - x) < need && Math.abs(o.y - yy) < 8) return true; } return false;
  }
  void addBed(Design d, double[] lp) { addBed(d, lp, false); }
  void addBed(Design d, double[] lp, boolean ham) {
    double x = Math.round(lp[0]), sy = Nav.surfaceNear(d, x, lp[1], 24);
    if (Double.isNaN(sy)) { y.flash("Click a floor or a deck: a bunk bed stands on it"); return; }
    if (d.beds.size() >= Nav.MAX_BEDS) { y.flash("Most beds allowed: " + Nav.MAX_BEDS); return; }
    String nm = ham ? "a hammock" : "a bunk bed"; double bh = ham ? Nav.HAM_H : Nav.BED_H;
    if (!Nav.bedFits(d, x, sy, ham)) { y.flash("No room: " + nm + " needs a flat floor, " + (int) bh + " px of headroom" + (ham ? " and a deck or the roof no more than " + (int) (Nav.HAM_ROPE * 1.5) + " px higher (its ropes tie to it; each end has its own rope, so a curved or slanted roof is fine)" : "") + ""); return; }
    if (bedClash(d, x, sy, -1, ham)) { y.flash("Another bed is in the way"); return; }
    if (!ham && !sleepRoomNear(d, x, sy - bh / 2, Nav.BED_W)) { y.flash("Bunk beds go inside a sleeping room (crew quarters, captain, wardroom...): draw one in Rooms mode first (hammocks may hang anywhere, even on the gun decks)"); return; }
    y.pushUndo(y.snap()); { Map<String, Object> nb = Quarters.bed(x, Math.round(sy * 10) / 10.0, flipNext); if (ham) nb.put("hammock", true); y.list("beds").add(nb); } selK = "bed"; selI = y.count("beds") - 1; y.refresh(true);
  }
  void addStair(Design d, double[] a, double[] b2) {
    double[] p = stairEnd(d, a[0], a[1]), q = stairEnd(d, b2[0], b2[1]);
    if (p == null || q == null) { y.flash("The " + (p == null ? "first" : "second") + " end is not on a walkable surface: a stair rests on a floor, a deck top, the edge of a hull piece or the top deck, with 48 px of headroom (beams and walls cannot hold one; end it on a deck or the hull)"); return; }
    if (p[1] < q[1]) { double[] t = p; p = q; q = t; }
    if (p[1] - q[1] < 22) { double[] hi = a[1] < b2[1] ? a : b2, lo = hi == a ? b2 : a; double[] ft = stairEnd(d, lo[0], lo[1]); double[] up = ft == null ? null : stairTopAbove(d, hi[0], hi[1], ft[1], 22); if (up != null) { p = ft; q = up; } }
    String why = Quarters.stairShape(p[0], p[1], q[0], q[1], stairKind == 7); if (!why.isEmpty()) { y.flash(why); return; }
    if (!Quarters.stairInside(d, p[0], p[1], q[0], q[1])) { y.flash("A stair must lie inside the hull"); return; }
    if (d.stairs.size() >= Nav.MAX_STAIRS) { y.flash("Most stairs allowed: " + Nav.MAX_STAIRS); return; }
    y.pushUndo(y.snap()); { Map<String, Object> sm = Quarters.stair(p[0], Math.round(p[1] * 10) / 10.0, q[0], Math.round(q[1] * 10) / 10.0); sm.put("w", (double) wood); sm.put("kind", (double) stairKind); y.list("stairs").add(sm); } selK = "stair"; selI = y.count("stairs") - 1; y.refresh(true);
  }

  // ------------------------------------------------------------------ mouse
  // ------------------------------------------------------------------ handy things: group selection, copy, paste, duplicate
  final ArrayList<String> grp = new ArrayList<>();                 // the group: "kind:index" (Shift+click, Shift+drag a box); the main selection stays selK/selI
  double[] boxA, boxB;                                             // the box being dragged
  final ArrayList<Object[]> clip = new ArrayList<>(); double[] clipAt;     // copied things: {kind, map}
  boolean inGrp(String k, int i) { return grp.contains(k + ":" + i); }
  void grpToggle(String k, int i) { String s = k + ":" + i; if (!grp.remove(s)) grp.add(s); }
  static final String[] IKINDS = { "deck", "beam", "wall", "bed", "stair", "room", "furn" };
  /** the middle of a thing, to pick it with a box and to place a copy */
  double[] anchorOf(String k, Map<String, Object> o) {
    if (o.get("a") instanceof List && o.get("b") instanceof List) { double[] a = Js.pt(o.get("a")), b = Js.pt(o.get("b")); return new double[] { (a[0] + b[0]) / 2, (a[1] + b[1]) / 2 }; }
    if (o.get("pts") instanceof List && k.equals("room")) { double[][] P = Js.pts(o.get("pts")); double sx = 0, sy = 0; for (double[] p : P) { sx += p[0]; sy += p[1]; } return P.length == 0 ? new double[] { 0, 0 } : new double[] { sx / P.length, sy / P.length }; }
    double x = o.get("x") instanceof Number ? n(o, "x") : (n(o, "x0") + n(o, "x1")) / 2, yy = o.get("y") instanceof Number ? n(o, "y") : (n(o, "y0") + n(o, "y1")) / 2; return new double[] { x, yy };
  }
  /** move a thing by (dx, dy): every position it has */
  static void shiftBy(String k, Map<String, Object> o, double dx, double dy) {
    for (String s : new String[] { "x", "x0", "x1" }) if (o.get(s) instanceof Number) o.put(s, n(o, s) + dx);
    for (String s : new String[] { "y", "y0", "y1" }) if (o.get(s) instanceof Number) o.put(s, n(o, s) + dy);
    for (String s : new String[] { "a", "b" }) if (o.get(s) instanceof List && ((List<?>) o.get(s)).size() == 2) { double[] p = Js.pt(o.get(s)); o.put(s, Js.pt(p[0] + dx, p[1] + dy)); }
    for (String s : new String[] { "pts", "tp", "plan" }) if (o.get(s) instanceof List) { List<Object> nl = new ArrayList<>(); for (Object q : (List<?>) o.get(s)) { double[] p = Js.pt(q); nl.add(Js.pt(p[0] + dx, k.equals("deck") ? p[1] : p[1] + dy)); } o.put(s, nl); }
  }
  /** the things in the group (the main selection too when there is a group) as {kind, index} */
  List<Object[]> picked() {
    List<Object[]> r = new ArrayList<>();
    if (grp.isEmpty()) { if (selK != null && selItem() != null) r.add(new Object[] { selK, selI }); return r; }
    for (String s : grp) { int c = s.indexOf(':'); String k = s.substring(0, c); int i = Integer.parseInt(s.substring(c + 1)); if (item(k, i) != null) r.add(new Object[] { k, i }); }
    return r;
  }
  void copy() {
    List<Object[]> p = picked(); if (p.isEmpty()) { y.flash("Select something first (Shift+click or Shift+drag a box adds more)"); return; }
    clip.clear(); for (Object[] q : p) clip.add(new Object[] { q[0], O(Js.clone(item((String) q[0], (Integer) q[1]))) });
    Map<String, Object> f = (Map<String, Object>) clip.get(0)[1]; clipAt = anchorOf((String) clip.get(0)[0], f); y.flash("Copied " + clip.size() + " thing" + (clip.size() == 1 ? "" : "s") + " (Ctrl+V pastes at the mouse)");
  }
  void paste(double[] at) {
    if (clip.isEmpty()) { y.flash("Nothing copied yet (Ctrl+C)"); return; }
    double dx = Math.round(at[0] - clipAt[0]), dy = Math.round(at[1] - clipAt[1]); y.pushUndo(y.snap()); grp.clear(); boolean decks = false;
    for (Object[] c : clip) { String k = (String) c[0]; Map<String, Object> o = O(Js.clone((Map<String, Object>) c[1])); shiftBy(k, o, dx, dy); List<Object> l = lst(k); l.add(o); grp.add(k + ":" + (l.size() - 1)); if (k.equals("deck")) decks = true; }
    if (decks) Sea.syncDecks(y.d); if (grp.size() == 1) { String s = grp.get(0); selK = s.substring(0, s.indexOf(':')); selI = Integer.parseInt(s.substring(s.indexOf(':') + 1)); grp.clear(); } else { selK = null; selI = -1; }
    y.refresh(true); y.flash("Pasted " + clip.size());
  }
  void dup() { copy(); if (clip.isEmpty()) return; paste(new double[] { clipAt[0] + 16, clipAt[1] }); }
  void selectBox(double[] a, double[] b, boolean add) {
    double lx = Math.min(a[0], b[0]), hx = Math.max(a[0], b[0]), ly = Math.min(a[1], b[1]), hy = Math.max(a[1], b[1]); if (!add) grp.clear();
    for (String k : IKINDS) { List<Object> l = lst(k); for (int i = 0; i < l.size(); i++) { Map<String, Object> o = O(l.get(i)); if (o == null) continue; double[] c = anchorOf(k, o); if (c[0] >= lx && c[0] <= hx && c[1] >= ly && c[1] <= hy && !inGrp(k, i)) grp.add(k + ":" + i); } }
    selK = null; selI = -1; y.flash(grp.size() + " selected: drag one to move them all, Del deletes, Ctrl+C copies");
  }
  void drawGroup(Gfx.Tf tf) {
    for (Object[] q : picked()) if (!grp.isEmpty()) { Map<String, Object> o = item((String) q[0], (Integer) q[1]); double[] c = anchorOf((String) q[0], o), s = y.dtf(c[0], c[1]); y.ring(s[0], s[1], 7, new double[] { 255, 230, 90 }, 255); }
    if (boxA != null && boxB != null) y.outline(new double[][] { boxA, { boxB[0], boxA[1] }, boxB, { boxA[0], boxB[1] } }, 1.6, new double[] { 255, 230, 120 }, 230, tf);
  }
  void press(double mx, double my) {
    y.sync(); Design d = y.td; double[] lp = y.dinv(mx, my); boolean shift = y.in.shift;
    if (wallView() && !tool.equals("hull") && !tool.equals("wthick")) { y.flash("This is the outer wall layer: only the planked outside and the gun holes. Choose another layer to build inside."); return; }
    if (tool.equals("sel")) {
      String hd = handle(d, lp);
      if (hd != null && hd.matches("[pt]\\d+") && shift) {                       // Shift+click removes a curve point
        Map<String, Object> o = item("deck", selI); String key = hd.charAt(0) == 'p' ? "pts" : "tp"; y.pushUndo(y.snap()); List<Object> a = L(o.get(key)); a.remove(Integer.parseInt(hd.substring(1))); if (a.size() < 2) o.remove(key);
        Sea.syncDecks(y.d); y.refresh(true); return;
      }
      if (hd == null && "deck".equals(selK) && (ipt || itp) && item("deck", selI) != null) {
        Map<String, Object> o = item("deck", selI); String key = ipt ? "pts" : "tp"; String snap = y.snap(); int at = addPoint(d, d.decks.get(selI), o, key, lp);
        if (at >= 0) { dr = new IDrag(); dr.k = "deck"; dr.i = selI; dr.h = (ipt ? "p" : "t") + at; dr.snap = snap; dr.moved = true; Sea.syncDecks(y.d); y.refresh(true); return; }
        if (at == -2) return;
      }
      if (hd != null) { dr = new IDrag(); dr.k = selK; dr.i = selI; dr.h = hd; dr.snap = y.snap(); dr.gx = lp[0]; dr.gy = lp[1]; Map<String, Object> so = selItem(); if (so != null) dr.o0 = O(Js.clone(so)); return; }
      Object[] h = hit(d, lp[0], lp[1]);
      if (shift) {                                                              // Shift+click adds or removes a thing from the group; Shift+drag on empty space draws a box
        if (h != null && !h[0].equals("mount")) { if (grp.isEmpty() && selK != null && selItem() != null) grp.add(selK + ":" + selI); grpToggle((String) h[0], (Integer) h[1]); selK = (String) h[0]; selI = (Integer) h[1]; mount = -1; return; }
        if (h == null) { boxA = lp; boxB = lp; dr = new IDrag(); dr.k = "box"; dr.moved = true; return; }
      }
      if (h != null && !h[0].equals("mount") && grp.size() > 1 && inGrp((String) h[0], (Integer) h[1])) {          // drag a thing of the group: they all move
        dr = new IDrag(); dr.k = "gmove"; dr.h = "move"; dr.snap = y.snap(); dr.gx = lp[0]; dr.gy = lp[1];
        for (Object[] q : picked()) dr.att.add(new Object[] { q[0], q[1], O(Js.clone(item((String) q[0], (Integer) q[1]))) }); return; }
      if (!shift) grp.clear();
      if (h == null) { selK = null; selI = -1; mount = -1; unfocusGun(); }
      else if (h[0].equals("mount")) { int was = mount; mount = (Integer) h[1]; if (was != mount) focusGun(mount); selK = null; selI = -1; Map<String, Object> mm = gunMap(mount); if (mm != null && mm.get("band") == null) { dr = new IDrag(); dr.k = "mount"; dr.i = mount; dr.h = "move"; dr.snap = y.snap(); dr.gx = lp[0]; dr.gy = lp[1]; dr.o0 = O(Js.clone(mm)); } }
      else {
        unfocusGun(); selK = (String) h[0]; selI = (Integer) h[1]; mount = -1; Map<String, Object> o = selItem();
        if (selK.equals("deck")) { wood = (int) n(o, "w", 0); dT = n(o, "t"); } else if (selK.equals("beam")) { wood = (int) n(o, "w", 0); bT = n(o, "t"); } else if (selK.equals("wall")) { wood = (int) n(o, "w", 0); wT = n(o, "t"); } else if (selK.equals("stair")) wood = (int) n(o, "w", 0);
        dr = new IDrag(); dr.k = selK; dr.i = selI; dr.h = "move"; dr.snap = y.snap(); dr.gx = lp[0]; dr.gy = lp[1]; dr.o0 = O(Js.clone(o));
        if (selK.equals("deck")) {                                               // the beds and the stair ends that stand on the deck go with it
          Design.Deck D = d.decks.get(selI);
          for (int i = 0; i < d.beds.size(); i++) { Design.Bed bd = d.beds.get(i); if (deckAt(D, bd.x) && Math.abs(dkTop(D, bd.x) - bd.y) < 4) dr.att.add(new Object[] { "bed", i, O(Js.clone(item("bed", i))) }); }
          for (int i = 0; i < d.stairs.size(); i++) { Design.Stair s = d.stairs.get(i);
            if (deckAt(D, s.x0) && Math.abs(dkTop(D, s.x0) - s.y0) < 4) dr.att.add(new Object[] { "stairlo", i, O(Js.clone(item("stair", i))) });
            if (deckAt(D, s.x1) && Math.abs(dkTop(D, s.x1) - s.y1) < 4) dr.att.add(new Object[] { "stairhi", i, O(Js.clone(item("stair", i))) }); }
        }
      }
      return;
    }
    double[] p = snap(d, lp[0], lp[1], false);
    switch (tool) {
      case "deck": addDeck(d, lp[1]); pend = null; break;
      case "hdoor": addHDoor(d, lp); break;
      case "ldoor": addLDoor(d, lp); break;
      case "gun": if (Lay.has(y.d) && Lay.role(y.d, Lay.active(y.d)).equals(Lay.WALL)) y.flash("Guns stand on the base layers. The wall layer only gets the holes."); else y.mountPlace(lp); break;
      case "wthick": brushWall(d, lp, shift); break;
      case "bed": addBed(d, lp); break;
      case "hammock": addBed(d, lp, true); break;
      case "open": pressOpen(d, lp, shift); break;
      case "door": pressDoor(d, lp, shift); break;
      case "room": roomClick(d, lp, shift); break;
      case "furn": { Object[] fh = hit(d, lp[0], lp[1]); if (fh != null && fh[0].equals("furn")) { tool = "sel"; selK = "furn"; selI = (Integer) fh[1]; Map<String, Object> fo = selItem(); dr = new IDrag(); dr.k = "furn"; dr.i = selI; dr.h = "move"; dr.snap = y.snap(); dr.gx = lp[0]; dr.gy = lp[1]; dr.o0 = O(Js.clone(fo)); } else addFurn(d, lp); break; }
      case "beam": case "wall": case "stair": {
        if (pend == null) { pend = tool.equals("stair") ? new double[] { lp[0], lp[1] } : new double[] { p[0], p[1] }; break; }   // a stair end snaps to a floor, never to the beam/deck-end magnets
        double[] pd = pend; double[] q = { p[0], p[1] }; pend = null;
        if (tool.equals("beam")) { if (shift || Math.abs(q[0] - pd[0]) < 5) q[0] = pd[0]; else if (Math.abs(q[1] - pd[1]) < 5) q[1] = pd[1]; addBeam(d, pd, q); } else if (tool.equals("wall")) { if (!shift) q[0] = pd[0]; addWall(d, pd, q); } else addStair(d, pd, new double[] { lp[0], lp[1] });
        break; }
      default: break;
    }
  }
  /** click on the selected deck in a point mode: a new control point right there (-1 = not on the deck, -2 = refused with a message) */
  int addPoint(Design d, Design.Deck D, Map<String, Object> o, String key, double[] lp) {
    List<Object> arr = L(o.get(key)); int cnt = arr == null ? 0 : arr.size();
    if (cnt >= 40) { y.flash("Point limit reached (40)"); return -2; }
    if (Math.abs(lp[1] - dkC(D, lp[0])) > dkT(D, lp[0]) / 2 + 5 || lp[0] < D.x0 || lp[0] > D.x1) return -1;
    double x = Math.round(lp[0]); if (arr == null || arr.isEmpty()) { arr = new ArrayList<>(); arr.add(pt(D.x0, 0)); arr.add(pt(D.x1, 0)); o.put(key, arr); }
    double[][] P = Js.pts(arr); double[][] cur = key.equals("pts") ? P : P; double dv = Math.round(Bands.splineAt(cur, x)); int at = 0; while (at < P.length && P[at][0] <= x) at++;
    if ((at > 0 && x - P[at - 1][0] < 4) || (at < P.length && P[at][0] - x < 4)) { y.flash("Too close to another point"); return -2; }
    arr.add(at, pt(x, dv)); return at;
  }
  void drag(double mx, double my) {
    IDrag r = dr; if (r == null) return; y.sync(); Design d = y.td; double[] lp = y.dinv(mx, my);
    if (r.k.equals("box")) { boxB = lp; return; }
    if (r.k.equals("gmove")) { double dx = Math.round(lp[0] - r.gx), dy = Math.round(lp[1] - r.gy); r.moved = true;
      for (Object[] a : r.att) { Map<String, Object> o = item((String) a[0], (Integer) a[1]); if (o == null) continue; Map<String, Object> c = O(Js.clone((Map<String, Object>) a[2])); shiftBy((String) a[0], c, dx, dy); o.clear(); o.putAll(c); }
      y.refresh(true); return; }
    if (r.k.equals("open")) { r.moved = true; dragOpen(r, lp); y.refresh(true); return; }
    if (r.k.equals("mount")) { Map<String, Object> mm = gunMap(r.i); if (mm == null) { dr = null; return; } if (!r.moved && Math.hypot(lp[0] - r.gx, lp[1] - r.gy) < 3 / y.zoom) return; r.moved = true;
      double x = Math.round(n(r.o0, "x") + lp[0] - r.gx), sy = Nav.surfaceNear(d, x, n(r.o0, "y") + lp[1] - r.gy, 40); if (!Double.isNaN(sy) && Math.abs(Nav.footSlope(d, x, sy)) > Nav.MAX_PLACE_SLOPE) { y.flash("Too steep: a gun would slide off a floor leaning more than about 35 degrees"); return; } if (!Double.isNaN(sy)) { mm.put("x", x); mm.put("y", Math.round(sy * 10) / 10.0); y.refresh(true); } return; }          // an opening belongs to a hull block, not to the stairs list
    Map<String, Object> o = item(r.k, r.i); if (o == null) { dr = null; return; }
    if (!r.moved && r.h.equals("move") && Math.hypot(lp[0] - r.gx, lp[1] - r.gy) < 3 / y.zoom) return;
    r.moved = true;
    switch (r.k) {
      case "open": dragOpen(r, lp); y.refresh(true); return;
      case "furn": { o.put("x", Math.round(n(r.o0, "x") + lp[0] - r.gx)); o.put("y", Math.round(n(r.o0, "y") + lp[1] - r.gy)); break; }
      case "room": {
        if (r.o0 == null) return;
        List<Object> op = L(r.o0.get("pts")); List<Object> np = new ArrayList<>();
        if (r.h.equals("move")) { double dx = Math.round(lp[0] - r.gx), dy = Math.round(lp[1] - r.gy); for (Object q : op) { double[] c = Js.pt(q); np.add(Js.pt(c[0] + dx, c[1] + dy)); } }
        else { int c = Integer.parseInt(r.h.substring(1)); for (int k = 0; k < op.size(); k++) np.add(k == c ? Js.pt(Math.round(lp[0]), Math.round(lp[1])) : op.get(k)); }
        o.put("pts", np); break; }
      case "deck": {
        Design.Deck D = d.decks.get(r.i);
        if (r.h.equals("move")) {
          double dy = Math.round(lp[1] - r.gy); if (o.get("bnd") != null) o.put("bdy", n(r.o0, "bdy") + dy); else o.put("y", (double) Math.round(n(r.o0, "y") + dy));
          for (Object[] a : r.att) { Map<String, Object> src = O(a[2]); Map<String, Object> t = item(((String) a[0]).startsWith("stair") ? "stair" : "bed", (Integer) a[1]); if (t == null) continue;
            if (a[0].equals("bed")) t.put("y", n(src, "y") + dy); else if (a[0].equals("stairlo")) t.put("y0", n(src, "y0") + dy); else t.put("y1", n(src, "y1") + dy); }
        } else if (r.h.charAt(0) == 'p' || r.h.charAt(0) == 't') {
          o.remove("bnd"); o.remove("bdy");                                                  // bending a deck by hand cuts it loose from its band
          String key = r.h.charAt(0) == 'p' ? "pts" : "tp"; int k = Integer.parseInt(r.h.substring(1)); List<Object> arr = L(o.get(key)); if (arr == null || k >= arr.size()) return; List<Object> pk = L(arr.get(k));
          if (key.equals("pts")) pk.set(1, clamp(Math.round(lp[1] - (n(o, "y") + n(o, "t") / 2)), -120, 120));
          else { double yc = dkC(D, n(pk.get(0), 0)), T = clamp(2 * (yc - lp[1]), INT_TMIN, INT_TMAX); pk.set(1, (double) Math.round(T - n(o, "t"))); }
          if (k > 0 && k < arr.size() - 1) pk.set(0, (double) Math.round(clamp(lp[0], n(L(arr.get(k - 1)).get(0), 0) + 4, n(L(arr.get(k + 1)).get(0), 0) - 4)));
        } else {
          double[] sp = Interior.hullSpanAtY(d.blocks, dkC(D, r.h.equals("e0") ? D.x0 : D.x1)); if (sp == null) return; double x = clamp(lp[0], sp[0] + 1, sp[1] - 1);
          if (r.h.equals("e0")) o.put("x0", (double) Math.round(Math.min(x, D.x1 - 10))); else o.put("x1", (double) Math.round(Math.max(x, D.x0 + 10)));
          Design.Deck D2 = deckOf(o); double[] sl = Interior.hullSpanAtY(d.blocks, dkC(D2, D2.x0)), sr = Interior.hullSpanAtY(d.blocks, dkC(D2, D2.x1));
          o.put("full", sl != null && sr != null && D2.x0 - sl[0] < 8 && sr[1] - D2.x1 < 8);
        }
        Sea.syncDecks(y.d); Sea.syncBandDecks(y.d); break; }
      case "beam": case "wall": {
        double[] p = snap(d, lp[0], lp[1], false);
        if ((r.h.equals("a") || r.h.equals("b")) && r.k.equals("wall")) o.remove("doors");
        if (r.h.equals("a")) o.put("a", pt(Math.round(p[0]), Math.round(p[1]))); else if (r.h.equals("b")) o.put("b", pt(Math.round(p[0]), Math.round(p[1])));
        else { double dx = Math.round(lp[0] - r.gx), dy = Math.round(lp[1] - r.gy); double[] a0 = Js.pt(r.o0.get("a")), b0 = Js.pt(r.o0.get("b")); o.put("a", pt(a0[0] + dx, a0[1] + dy)); o.put("b", pt(b0[0] + dx, b0[1] + dy)); }
        break; }
      case "stair": {
        if (r.h.equals("a") || r.h.equals("b")) { double[] p = stairEnd(d, lp[0], lp[1]); if (p == null) p = new double[] { Math.round(lp[0]), Math.round(lp[1]) }; if (r.h.equals("a")) { o.put("x0", p[0]); o.put("y0", p[1]); } else { o.put("x1", p[0]); o.put("y1", p[1]); } }
        else { double dx = Math.round(lp[0] - r.gx), dy = Math.round(lp[1] - r.gy); o.put("x0", n(r.o0, "x0") + dx); o.put("y0", n(r.o0, "y0") + dy); o.put("x1", n(r.o0, "x1") + dx); o.put("y1", n(r.o0, "y1") + dy);
          double[] a = stairEnd(d, n(o, "x0"), n(o, "y0")), c = stairEnd(d, n(o, "x1"), n(o, "y1")); if (a != null) { o.put("x0", a[0]); o.put("y0", a[1]); } if (c != null) { o.put("x1", c[0]); o.put("y1", c[1]); } }
        break; }
      case "bed": { double x = Math.round(lp[0]), sy = Nav.surfaceNear(d, x, lp[1], 40); o.put("x", x); if (!Double.isNaN(sy)) o.put("y", Math.round(sy * 10) / 10.0); break; }
      default: break;
    }
    y.infoKey = "";
  }
  void release() {
    IDrag r = dr; dr = null; if (r == null || !r.moved) return;
    if (r.k.equals("box")) { double[] a = boxA, b = boxB; boxA = boxB = null; if (a != null && b != null) selectBox(a, b, true); return; }
    if (r.k.equals("gmove")) { y.pushUndo(r.snap); Sea.syncDecks(y.d); y.refresh(true); return; }
    if (r.k.equals("open") || r.k.equals("mount")) { if (r.snap != null) y.pushUndo(r.snap); y.refresh(true); return; }
    y.sync(); Design d = y.td; Map<String, Object> o = item(r.k, r.i); if (o == null) return; String bad = "";
    switch (r.k) {
      case "deck": {
        Design.Deck D = d.decks.get(r.i); List<double[]> sg = deckSegments(d, D);      // like a side band: what is outside the hull is cut away, and the deck goes on where the hull goes on
        if (sg.isEmpty()) bad = "A deck must lie inside the hull";
        else if (!(sg.size() == 1 && sg.get(0)[0] <= D.x0 + 0.5 && sg.get(0)[1] >= D.x1 - 0.5)) {
          List<Object> dl = y.list("decks"); if (dl.size() - 1 + sg.size() > MAX_DECKS) bad = "Too many decks (" + MAX_DECKS + " at most) to keep the pieces of this deck";
          else {
            for (Object[] a : r.att) { double ax = ((String) a[0]).equals("bed") ? n(item("bed", (Integer) a[1]), "x") : n(item("stair", (Integer) a[1]), ((String) a[0]).equals("stairlo") ? "x0" : "x1"); boolean on = false; for (double[] q : sg) if (ax >= q[0] - 1 && ax <= q[1] + 1) on = true; if (!on) { bad = "A bed or a stair would be left without floor"; break; } }
            if (bad.isEmpty()) {
              o.put("x0", (double) Math.round(sg.get(0)[0])); o.put("x1", (double) Math.round(sg.get(0)[1])); o.put("full", segFull(d, o, sg.get(0)));
              for (int q = 1; q < sg.size(); q++) { Map<String, Object> c = O(Js.clone(o)); c.put("x0", (double) Math.round(sg.get(q)[0])); c.put("x1", (double) Math.round(sg.get(q)[1])); c.put("full", segFull(d, o, sg.get(q))); dl.add(r.i + q, c); }
              y.sync(); d = y.td; D = d.decks.get(r.i);
            }
          }
        }
        if (bad.isEmpty()) for (int i = 0; i < d.decks.size() && bad.isEmpty(); i++) { if (i == r.i) continue; Design.Deck q = d.decks.get(i); for (double x = Math.max(q.x0, D.x0); x <= Math.min(q.x1, D.x1); x += 10) if (Math.abs(dkC(q, x) - dkC(D, x)) < Math.max(5, (dkT(q, x) + dkT(D, x)) / 2 * 0.8)) { bad = "Two decks can't share the same place"; break; } }
        break; }
      case "wall": { Design.Wall W = d.walls.get(r.i); Design.Beam B = W.asBeam(); if (W.len() < 8) bad = "Too short"; else if (!Sea.cropBeam(d, B)) bad = "A wall must stand inside the hull"; else { o.put("a", pt(B.a[0], B.a[1])); o.put("b", pt(B.b[0], B.b[1])); } break; }
      case "beam": { Design.Beam B = d.beams.get(r.i); if (Sea.beamLen(B) < 8) bad = "Too short"; else if (!Sea.cropBeam(d, B)) bad = "A beam must cross the hull"; else { o.put("a", pt(B.a[0], B.a[1])); o.put("b", pt(B.b[0], B.b[1])); y.sync(); B = y.td.beams.get(r.i); if (Sea.beamOverlap(d.beams, B) >= 2) bad = "Two beams on each other is the most"; } break; }
      case "stair": {
        Design.Stair s = d.stairs.get(r.i); double[] p = stairEnd(d, s.x0, s.y0), q = stairEnd(d, s.x1, s.y1);
        if (p == null || q == null || Math.abs(p[1] - s.y0) > 2.5 || Math.abs(q[1] - s.y1) > 2.5) bad = "Both ends of a stair must rest on a floor, a deck or the top deck with room for a sailor (48 px of headroom)";
        else { if (s.y0 < s.y1) { o.put("x0", s.x1); o.put("y0", s.y1); o.put("x1", s.x0); o.put("y1", s.y0); y.sync(); s = y.td.stairs.get(r.i); }
          bad = Quarters.stairShape(s.x0, s.y0, s.x1, s.y1); if (bad.isEmpty() && !Quarters.stairInside(y.td, s.x0, s.y0, s.x1, s.y1)) bad = "A stair must lie inside the hull"; }
        break; }
      case "furn": { Design.Furn f = d.furn.get(r.i); Furniture.Type t = Furniture.of(f.t); if (t != null && !t.hang) { double sy = Nav.surfaceNear(d, f.x, f.y, 24); if (Double.isNaN(sy)) bad = "Furniture stands on a floor or a deck"; else o.put("y", Math.round(sy * 10) / 10.0); y.sync(); f = y.td.furn.get(r.i); } if (bad.isEmpty() && roomOfFurn(y.td, f) < 0) bad = "Furniture must stay inside a room"; break; }
      case "bed": { Design.Bed b = d.beds.get(r.i); if (!b.hammock && !sleepRoomNear(d, b.x, b.y - b.h() / 2, b.w())) bad = "A bunk bed must stay inside a sleeping room"; else if (!Nav.bedFits(d, b.x, b.y, b.hammock)) bad = "No room there for a bed (flat floor, headroom)"; else if (bedClash(d, b.x, b.y, r.i, b.hammock)) bad = "Another bed is in the way"; break; }
      default: break;
    }
    if (bad.isEmpty()) { y.sync(); d = y.td; }
    if (bad.isEmpty() && (r.k.equals("deck") || r.k.equals("beam") || r.k.equals("wall")) && Nav.bedCut(d) >= 0) bad = "A " + r.k + " cannot go through a bunk bed";
    if (!bad.isEmpty()) { y.restore(r.snap); y.flash(bad); y.refresh(false); return; }
    y.pushUndo(r.snap); y.refresh(true);
  }
  void delete() {
    if (grp.size() > 1) { y.pushUndo(y.snap()); List<Object[]> p = picked(); p.sort((u, v) -> ((Integer) v[1]).compareTo((Integer) u[1]));
      for (Object[] q : p) { List<Object> l = lst((String) q[0]); int i = (Integer) q[1]; if (i >= 0 && i < l.size()) l.remove(i); }
      grp.clear(); selK = null; selI = -1; Sea.syncDecks(y.d); y.refresh(true); return; }
    Map<String, Object> o = selItem(); if (o == null) { y.flash("Select a deck, beam, wall, bed or stair first"); return; }
    y.pushUndo(y.snap()); lst(selK).remove(selI); selK = null; selI = -1; y.refresh(true);
  }
  /** is the layer being edited the outer wall (the planked outside)? */
  /** looking at the far wall from inside (the layer after the centre) */
  boolean farWall;
  boolean far() { return farWall && wallView(); }
  boolean wallView() { return Lay.has(y.d) && Lay.count(y.d) >= 2 && Lay.role(y.d, Lay.active(y.d)).equals(Lay.WALL); }
  /** the gun holes of the wall layer: a round port with a wooden lip and a dark, deep inside, in front of every gun of the layers behind */
  void drawWallHoles(Design d, Gfx.Tf tf) {
    Batch2 dr = y.ui.rects; boolean far = far();
    for (Design.Mount m : d.mounts) { Data.Cannon t = Data.CANNONS[m.type]; if (t == null) continue; double hs = Math.max(9, YardBase.portSize(t) / 2), cx = m.x, cy = m.band != Design.NOBAND ? m.y : m.y - (Jx.tr(t.ph) ? t.ph : 18) * 0.55;
      int kind = 1; if (m.band != Design.NOBAND && m.band >= 0 && m.band < d.bands.size()) kind = Math.max(0, Math.min(3, d.bands.get(m.band).pk));      // the hole has the shape of the port of its band: square, round, arched or wide
      double a0 = hs * (kind == 3 ? 1.3 : 1), b0 = hs * (kind == 3 ? 0.8 : 1);
      if (m.band == Design.NOBAND && !insideHull(d, cx, cy)) continue;
      cy = Math.max(cy, hullTopAt(d, cx) + b0 + 7);                    // the wall stands above the gun: the hole is always a closed hole in the wall, it never cuts the top edge
      Gfx.tpoly(dr, GfxShip.portPoly(kind, cx, cy, 1, 0, 0, -1, a0 + 3.2, b0 + 3.2, 0), 4, new double[] { 140, 100, 60 }, far ? 0.8 : 1.25, 255, tf, 0, 1);       // the lip: planks around the port
      if (far) { Gfx.tpoly(dr, GfxShip.portPoly(kind, cx, cy, 1, 0, 0, -1, a0 + 0.4, b0 + 0.4, 0), 4, new double[] { 60, 42, 26 }, 0.45, 255, tf, 0, 1); Gfx.poly(dr, GfxShip.portPoly(kind, cx, cy, 1, 0, 0, -1, a0 * 0.86, b0 * 0.86, 0), new double[] { 150, 195, 225 }, 255, tf); Gfx.poly(dr, GfxShip.portPoly(kind, cx, cy, 1, 0, 0, -1, a0 * 0.7, b0 * 0.7, b0 * 0.18), new double[] { 190, 220, 240 }, 140, tf); continue; }   // seen from inside: the port is a bright opening of daylight
      Gfx.tpoly(dr, GfxShip.portPoly(kind, cx, cy, 1, 0, 0, -1, a0 + 0.4, b0 + 0.4, 0), 4, new double[] { 40, 28, 18 }, 0.30, 255, tf, 0, 1);          // the inside wall of the port
      Gfx.tpoly(dr, GfxShip.portPoly(kind, cx, cy, 1, 0, 0, -1, a0 * 0.84, b0 * 0.84, -b0 * 0.12), 4, new double[] { 30, 20, 14 }, 0.10, 255, tf, 0, 1);   // deep and dark behind it
      { double[][] win = Gfx.map(tf, GfxShip.portPoly(kind, cx, cy, 1, 0, 0, -1, a0, b0, 0)); ClipPainter cp2 = new ClipPainter(dr, win); Band bd = m.band != Design.NOBAND && m.band >= 0 && m.band < d.bands.size() ? d.bands.get(m.band) : null;     // what stands behind the hole: the gun, seen through it only
        double[] gp = restPose(d, m, bd); boolean sn = GfxShip.NOFRAME; GfxShip.NOFRAME = true;
        try { if (bd != null && Carriage.has("truck") && t.sideArt != null) Carriage.drawGun(cp2, t, t.len * 0.5, t.wid, m.x, m.y + gp[3], Math.cos(Math.toRadians(gp[2])) >= 0 ? 1 : -1, 0, -1, tf, 255, null);
          GfxShip.FULL = bd != null; GfxShip.RAIL = m.rail; GfxShip.cannon(cp2, m.x, m.y + gp[3], gp[2], m.type, 0, tf, y.zoom, gp[0], gp[1], bd != null ? new GfxShip.Bnd(bd, Bands.tAt(bd, m.x), 2) : null); } finally { GfxShip.NOFRAME = sn; GfxShip.FULL = false; } } }
  }
  /** the top of the hull at x (smallest y of any block crossing x) */
  static double hullTopAt(Design d, double x) {
    double best = 1e9;
    for (Block bl : d.blocks) for (int i = 0; i < bl.pts.length; i++) { double[] p = bl.pts[i], q = bl.pts[(i + 1) % bl.pts.length];
      if ((p[0] - x) * (q[0] - x) <= 0 && p[0] != q[0]) { double yy = p[1] + (q[1] - p[1]) * (x - p[0]) / (q[0] - p[0]); if (yy < best) best = yy; } }
    return best;
  }
  static double[][] ring(double cx, double cy, double r) { double[][] q = new double[28][]; for (int i = 0; i < q.length; i++) { double a = Math.PI * 2 * i / q.length; q[i] = new double[] { cx + r * Math.cos(a), cy + r * Math.sin(a) }; } return q; }
  /** does this gun stand on the layer being edited? */
  /** a port gun stands on the deck under it: the carriage rests on the deck top and leans with the deck's slope (the band's slope when there is no deck under it) */
  boolean isDragging() { return dr != null; }
  static double[] restPose(Design d, Design.Mount m, Band bd) {
    double[] gp = YardDraw.gunPose(d, m, bd); if (bd == null || Data.CANNONS[m.type] == null) return gp; int k = Interior.gunDeck(d, m); if (k < 0) return gp;
    Design.Deck D = d.decks.get(k); double hw = Math.max(12, Data.CANNONS[m.type].len * 0.4);
    double a = Interior.dkTop(D, Math.min(D.x1, m.x + hw)), b = Interior.dkTop(D, Math.max(D.x0, m.x - hw)), w = Math.min(D.x1, m.x + hw) - Math.max(D.x0, m.x - hw); if (w < 4) return gp;
    double sl = Math.max(-0.7, Math.min(0.7, (a - b) / w)), l = Math.hypot(1, sl), deg = Math.toDegrees(Math.atan(sl)), c = Interior.dkTop(D, m.x);
    for (int i = -4; i <= 4; i++) { double xi = Math.max(D.x0, Math.min(D.x1, m.x + hw * i / 4.0)); c = Math.min(c, Interior.dkTop(D, xi) - sl * (xi - m.x)); }       // rests on the highest points under it
    return new double[] { sl / l, -1 / l, gp[2], c - Data.CANNONS[m.type].ph() * l - m.y };       // the pivot of the barrel stands one carriage height above the deck
  }
  boolean gOn(Design.Mount m) { return Lay.onActive(y.d, m.z); }
  Map<String, Object> gunMap(int i) { List<Object> l = y.list("mounts"); return i >= 0 && i < l.size() ? O(l.get(i)) : null; }
  /** the ropes that hold a deck gun: the breeching rope from its cascabel to a ring bolt behind it, and the tackles to bolts in the deck; a thin rope for a heavy gun shows orange / red */
  void drawGunRopes(Design d, Gfx.Tf tf) {
    for (int i = 0; i < d.mounts.size(); i++) { Design.Mount m = d.mounts.get(i); if (m.band != Design.NOBAND || !gOn(m)) continue; Data.Cannon t = Data.CANNONS[m.type]; if (t == null) continue;
      double f = Math.cos(Math.toRadians(YardDraw.dockAim(m.type, null))) >= 0 ? 1 : -1, len = t.len, ph = Jx.tr(t.ph) ? t.ph : 18, dd = Loose.ropeD(m, t), th = Math.max(1, dd * 0.22), hold = Loose.holdsSin(m, t);
      double[] col = m.free ? new double[] { 120, 120, 120 } : hold < 0.35 ? new double[] { 235, 70, 60 } : hold < 0.6 ? new double[] { 240, 150, 60 } : new double[] { 200, 172, 118 };
      if (!m.free) {
        double sl = Nav.footSlope(d, m.x, m.y), rr = cp.draw.GfxInside.ropeRear(t), cx = m.x - f * rr, cy = m.y - ph * 0.5 + sl * (cx0(m, f, rr) - m.x), bx = m.x - f * (rr + Loose.RLEN + 8), by = m.y - 3 + sl * (bx0(m, f, rr) - m.x);
        y.ln(cx, cy, (cx + bx) / 2, (cy + by) / 2 + 3, th, col, 255, tf); y.ln((cx + bx) / 2, (cy + by) / 2 + 3, bx, by, th, col, 255, tf);
        double fx = m.x + f * len * 0.18, fy = m.y - 4 + sl * f * len * 0.18, gx2 = m.x + f * (len * 0.18 + 24), gy2 = m.y - 2 + sl * f * (len * 0.18 + 24); y.ln(fx, fy, gx2, gy2, th * 0.7, col, 255, tf);       // train tackle forward
        y.ln(m.x - f * len * 0.1, m.y - 5 - sl * f * len * 0.1, m.x - f * (len * 0.1 + 18), m.y - 2 - sl * f * (len * 0.1 + 18), th * 0.7, col, 255, tf);                                                  // side tackle (seen end-on, shown behind the carriage)
        for (int e = 0; e < 3 + m.ties; e++) { double ex = e == 0 ? bx : e == 1 ? gx2 : m.x - f * (len * 0.1 + 18) - (e - 2) * f * 6; double[] q = y.dtf(ex, e == 0 ? by : gy2); y.ring(q[0], q[1], 2.2 * Math.max(0.8, y.zoom * 0.6), new double[] { 40, 40, 46 }, 255); }
      }
    }
  }
  static double cx0(Design.Mount m, double f, double rr) { return m.x - f * rr; }
  static double bx0(Design.Mount m, double f, double rr) { return m.x - f * (rr + Loose.RLEN + 8); }
  void setGunRope(double v) { Map<String, Object> m = gunMap(mount); if (m == null) return; y.pushUndo(y.snap()); if (v <= 0) m.remove("rope"); else m.put("rope", v); y.refresh(true); }
  void setStairKind(int k) {
    String why = YardProfile.cur.stairWhy(k); if (why != null) { y.flash(why); return; }
    stairKind = k; Map<String, Object> o = selItem(); if (o != null && selK.equals("stair")) { y.pushUndo(y.snap()); o.put("kind", (double) k); y.refresh(true); }
  }
  void setWood(int w) {
    String why = YardProfile.cur.matWhy(w); if (why != null) { y.flash(Timbers.structOf(w).name + ": " + why); return; }
    int oldWood = wood; wood = w; Map<String, Object> o = selItem(); if (o != null && Timbers.isMetal(w) && selK != null && !selK.equals("stair") && !selK.equals("furn")) { double tm = selK.equals("beam") ? BEAM_TMAX : INT_TMAX; String iw = YardProfile.cur.ironWhy(n(o, "t"), tm); if (iw != null) { y.flash(Timbers.structOf(w).name + ": " + iw + " - thin it first"); wood = oldWood; return; } }
    if (o != null && (selK.equals("deck") || selK.equals("beam") || selK.equals("wall") || selK.equals("stair"))) { y.pushUndo(y.snap()); o.put("w", (double) w); y.refresh(true); }
  }
  void thick(double delta) {
    String kind = selK != null && (selK.equals("deck") || selK.equals("beam") || selK.equals("wall")) ? selK : tool.equals("beam") ? "beam" : tool.equals("wall") ? "wall" : "deck"; Map<String, Object> o = selItem(); boolean sel = o != null && selK.equals(kind);
    double cur = sel ? n(o, "t") : dt(kind), tmax = kind.equals("beam") ? BEAM_TMAX : INT_TMAX, v = clamp(cur + delta, INT_TMIN, tmax);
    int mat = sel ? (int) n(o, "w", 0) : wood; if (Timbers.isMetal(mat) && delta > 0) { String iw = YardProfile.cur.ironWhy(v, tmax); if (iw != null) { v = Math.max(cur, Math.max(INT_TMIN, Math.floor(tmax * YardProfile.cur.ironFrac()))); y.flash(iw); if (v <= cur) return; } } if (kind.equals("deck")) dT = v; else if (kind.equals("wall")) wT = v; else bT = v;
    if (sel) { y.pushUndo(y.snap()); double was = n(o, "t"); o.put("t", v); y.sync(); if (Nav.bedCut(y.td) >= 0) { o.put("t", was); y.undo.remove(y.undo.size() - 1); y.undoN--; y.refresh(false); y.flash("Too thick: it would cut a bunk bed"); return; } y.refresh(true); }
  }
  void clearAll() { y.pushUndo(y.snap()); y.d.put("decks", new ArrayList<Object>()); y.d.put("beams", new ArrayList<Object>()); y.d.put("walls", new ArrayList<Object>()); y.d.put("beds", new ArrayList<Object>()); y.d.put("stairs", new ArrayList<Object>()); y.d.put("rooms", new ArrayList<Object>()); y.d.put("furn", new ArrayList<Object>()); selK = null; selI = -1; y.refresh(true); y.flash("Interior cleared"); }

  // ------------------------------------------------------------------ analysis (cached while the design does not change)
  String key() { return y.snapOnce(); }
  Nav nav() { String k = key(); if (nav == null || !k.equals(navKey)) { navKey = k; nav = new Nav(y.td); } return nav; }
  Struct.Support[] report() {
    if (dr != null && dr.moved && rep != null && rep.length == y.td.mounts.size()) return rep;
    String k = key(); if (rep == null || !k.equals(repKey) || rep.length != y.td.mounts.size()) { repKey = k; Struct.Support[] r = new Struct.Support[y.td.mounts.size()]; for (int i = 0; i < r.length; i++) { try { r[i] = Struct.gunSupport(y.td, i); } catch (RuntimeException e) { r[i] = null; } } rep = r; }
    return rep;
  }
  Struct.Heat heat() {
    if (dr != null && dr.moved && heat != null) return heat;
    String k = key() + "|" + mount; if (heat == null || !k.equals(heatKey)) { heatKey = k; try { heat = Struct.stressMap(y.td, mount); } catch (RuntimeException e) { heat = new Struct.Heat(); heat.deck = new double[y.td.decks.size()]; heat.beam = new double[y.td.beams.size()]; } }
    return heat;
  }
  static String word(Struct.Support s) { return s.kind.equals("none") ? "NO SUPPORT: falls" : s.staticRatio > 1 ? "too heavy: falls" : s.ratio > 1 ? "OVERLOAD: breaks on firing" : s.ratio > 0.7 ? "tight: tires with every shot" : "safe"; }
  static double[] col(Struct.Support s) { return s.kind.equals("none") || s.ratio > 1 ? new double[] { 255, 70, 60 } : s.ratio > 0.7 ? new double[] { 255, 205, 70 } : new double[] { 90, 220, 120 }; }

  /** the readout on the right; ok = no gun problem and the quarters are right */
  String info(boolean[] ok) {
    y.syncOnce(); Design d = y.td; Struct.Support[] r = report(); StringBuilder sb = new StringBuilder(); Nav nv = nav(); int none = 0, over = 0, marg = 0;
    for (Struct.Support s : r) if (s != null) { if (s.kind.equals("none")) none++; else if (s.ratio > 1) over++; else if (s.ratio > 0.7) marg++; }
    double[] st = Interior.interiorStats(d);
    sb.append("INTERIOR   decks ").append(d.decks.size()).append("/").append(MAX_DECKS).append("   beams ").append(d.beams.size()).append("/").append(MAX_BEAMS).append("   walls ").append(d.walls.size()).append("/").append(MAX_WALLS).append("\n");
    sb.append("Bunk beds ").append(d.beds.size()).append("/").append(Nav.MAX_BEDS).append("   stairs ").append(d.stairs.size()).append("/").append(Nav.MAX_STAIRS).append("\n");
    sb.append(String.format(Locale.ROOT, "Weight %.2f   cost %d\n", st[0], Math.round(st[1]))).append("\nCREW  ").append(nv.crewCount()).append(" of ").append(nv.bunks()).append(" bunks used\n");
    int awake = nv.crewCount() > 0 ? Math.max(1, (int) Math.round(nv.crewCount() * 0.05)) : 0; sb.append("(").append(awake).append(" stay awake on watch, 5%)\n");
    String qp = nv.problem(); if (!qp.isEmpty()) sb.append("QUARTERS: ").append(qp).append("\n"); else sb.append("Quarters: every bunk has stairs to the top deck.\n");
    sb.append("\n");
    if (d.mounts.isEmpty()) sb.append("No guns yet (add them in the normal editor).\n");
    else {
      sb.append("GUNS: ").append(none).append(" unsupported, ").append(over).append(" overloaded, ").append(marg).append(" tight\n"); int calm = 0;
      for (int i = 0; i < r.length; i++) { Struct.Support s = r[i]; if (s == null) continue; if (!s.kind.equals("none") && s.ratio <= 0.7 && mount != i) { calm++; continue; } sb.append(mount == i ? "> " : "  ").append(i + 1).append(". ").append(Data.CANNONS[d.mounts.get(i).type].name).append(d.mounts.get(i).band != Design.NOBAND ? " (band)" : " (deck)").append(": ").append(word(s)).append("\n"); }
      if (calm > 0) sb.append("  + ").append(calm).append(" more guns are safe; click one to see it\n");
      if (mount >= 0 && mount < r.length && r[mount] != null) { Struct.Support g = r[mount]; sb.append("\nGun ").append(mount + 1).append(": weight ").append(Math.round(g.weight)).append(" + recoil ").append(Math.round(g.recoil)).append(" = ").append(Math.round(g.load)).append("\nHeld by: ").append(g.kind.equals("weather") ? "the hull planking" + (g.deck >= 0 ? " + deck " + (g.deck + 1) : "") : g.kind.equals("deck") ? "deck " + (g.deck + 1) : g.kind.equals("frame") ? "its frame of beams" : "nothing").append("\n"); }
      if (mount >= 0 && weakPos != null && !weakWhat.isEmpty()) sb.append("Weak point (red ring): ").append(weakWhat).append("\n");
    }
    Map<String, Object> o = selItem();
    if (o != null) {
      Struct.Heat h = heat(); sb.append("\n");
      if (selK.equals("deck")) { Timbers.Timber m = Timbers.structOf((int) n(o, "w", 0)); sb.append("Deck ").append(selI + 1).append(": ").append(m.name).append(", ").append((int) n(o, "t")).append(" px thick").append(b(o, "full") ? ", right across" : ", partial").append("\nworking at ").append(Math.round((selI < h.deck.length ? h.deck[selI] : 0) * 100)).append("%\n"); }
      else if (selK.equals("wall")) { Timbers.Timber m = Timbers.structOf((int) n(o, "w", 0)); sb.append("Wall ").append(selI + 1).append(": ").append(m.name).append(", ").append((int) n(o, "t")).append(" px thick\nCrew cannot pass it.\n"); }
      else if (selK.equals("beam")) { Timbers.Timber m = Timbers.structOf((int) n(o, "w", 0)); sb.append("Beam ").append(selI + 1).append(": ").append(m.name).append(", ").append((int) n(o, "t")).append(" px thick\nworking at ").append(Math.round((selI < h.beam.length ? h.beam[selI] : 0) * 100)).append("%\n"); }
      else if (selK.equals("furn")) { Design.Furn fo = selI < d.furn.size() ? d.furn.get(selI) : null; Furniture.Type ft = fo == null ? null : Furniture.of(fo.t); if (ft != null) sb.append(ft.name).append(": cost ").append(Furniture.costText(ft)).append(" (Del gives it back)\n"); }
      else if (selK.equals("bed")) { sb.append(selI < d.beds.size() && d.beds.get(selI).hammock ? "Hammock " : "Bunk bed ").append(selI + 1).append(selI < d.beds.size() && d.beds.get(selI).hammock ? ": one sailor sleeps here.\n" : ": four crew sleep here.\n").append(selI < nv.bedOk.length && nv.bedOk[selI] ? "It has stairs to the top deck." : "NO WAY UP: it needs a floor with stairs.").append("\nPress F to turn it round.\n"); }
      else { sb.append("Stair ").append(selI + 1).append(" (").append(Timbers.structOf((int) n(o, "w", 0)).name).append("): climbs ").append(Math.round(n(o, "y0") - n(o, "y1"))).append(" px.\n").append(selI < nv.stairOk.length && nv.stairOk[selI] ? "Connects two floors." : "Not resting on floors at both ends (red).").append("\n"); }
    }
    sb.append("\n");
    switch (tool) {
      case "deck": sb.append("Deck: click inside the hull. It spans the hull like a side band;\nthen drag its ends to shorten it, or its middle to move it (beds and stairs on it go along).\n"); break;
      case "door": sb.append("Door: click a wall. A doorway ").append((int) Design.Wall.DOOR_H).append(" px tall opens with its foot on the floor; the crew walk through it.\nShift+click a doorway to close it. (Moving a wall end removes its doors.)\n"); break;
      case "wall": sb.append(pend != null ? "Click where it ends. (Esc cancels)\n" : "Wall: click both ends. Upright unless Shift is held.\nCrew cannot walk through a wall; they can through beams.\n"); break;
      case "beam": sb.append(pend != null ? "Click where it ends. (Esc cancels)\n" : "Beam: click both ends (they snap to guns, decks, beams, hull).\nTriangles are far stiffer than posts.\n"); break;
      case "hammock": sb.append("Hammock: click a floor (in a sleeping room or out on a gun deck, as in the old ships). One sailor sleeps in it. Two ropes tie it to the deck or the roof above (at most ").append((int) Nav.HAM_ROPE).append(" px over its ends); it needs ").append((int) Nav.HAM_H).append(" px of headroom but only a narrow strip of floor, so hammocks can be set close together.\n"); break;
      case "ldoor": sb.append("Layer door: click a deck to put a doorway for crew into the next layer across the beam. Crew can only go from one layer into the next through a doorway. Its width (set on the right) is how many men can go through side by side: each man needs ").append(Lanes.LANE_M).append(" m. Click a door again to remove it.\n"); break;
      case "hdoor": sb.append("Hull door: click the hull edge (the outer side of the planking) where a floor or deck reaches it. The hull edge cannot be crossed anywhere else; the captain walks out through the door, or jumps in through it from outside. Click a door again to remove it.\n"); break;
      case "bed": sb.append("Bunk bed: click a floor or a deck. It needs a flat floor and ").append((int) Nav.BED_H).append(" px of headroom. F turns the next one round.\n"); break;
      case "furn": sb.append(lockRoom < 0 ? "Open a room from the REGISTER in the left panel: the camera goes to it.\n" : "Furniture: click a floor in the room to place the chosen piece. Click a piece to move it. F mirrors the next one.\n"); break;
      case "room": sb.append(roomRect ? "Room (rectangle): click two opposite corners.\n" : "Room zone: click its corners one by one (any shape); click the first corner again, or press Enter, to close it.\nBunk beds go inside crew quarters, the captain's cabin, the wardroom, the quartermaster's room or the cockpit.\n"); break;
      case "open": sb.append("Wall opening: click the edge of a structure to open a stretch of its wall to the hull. Click inside an opened stretch to close it again.\nPress on the edge and drag to choose the stretch (a plain click gives a short one). Drag the two end points to change it. Shift+click (or Ctrl+click) anywhere on the stretch closes it.\nAn opening that faces down with only sea below is a hole to the outside.\n"); break;
      case "stair": sb.append(pend != null ? "Click the top of the stair, on the floor above or the top deck. (Esc cancels)\n" : "Stairs: click the foot on a floor, then the top on a higher floor or the top deck.\nEvery ship needs stairs: the crew come up from their bunks by them.\n"); break;
      default: sb.append("Select: click a deck, beam, bed, stair or room; drag the handles.\n"); break;
    }
    if (rooms()) { String ms = missing(d); sb.append(ms.isEmpty() ? "Rooms: all required rooms are there.\n" : "Rooms still missing: " + ms + "\n"); }
    sb.append("Colours: green easy, yellow working, orange tight, red breaks.\nA gun that is not held falls like a cannonball: it smashes the decks and the bottom, and the hole floods.");
    { String rw = WoodNeed.need(d); if (!rw.isEmpty()) { String sh = WoodNeed.shortWhy(d); sb.append("\nRARE WOOD  ").append(rw).append(sh == null ? "" : "\nNot enough in the hold: " + sh + ". Buy it by the kilo at a dangerous port."); if (sh != null) { ok[0] = false; none++; } } }
    ok[0] = ok[0] && none == 0 && over == 0 && qp.isEmpty(); return sb.toString();
  }

  // ------------------------------------------------------------------ the picture
  // ------------------------------------------------------------------ the hull tool: the normal hull editing, with nothing (paint, rails, bands...) in the way
  static final double[] C_CY = { 90, 230, 255 };
  void drawHullEdit(Gfx.Tf tf) {
    for (int i = 0; i < y.count("blocks"); i++) { double[][] P = y.pts(i); if (i != y.sel) y.outline(P, 1.6, C_CY, 200, tf); for (double[] p : P) y.dot(y.dtf(p[0], p[1]), 3, i == y.sel ? YardDraw.C_WHITE : C_CY); }
    if (y.sel >= 0 && y.blk(y.sel) != null) { double[][] P = y.pts(y.sel); y.outline(P, 3, y.blocked > 0 ? YardDraw.C_RED : YardDraw.C_YEL, 255, tf); for (double[] h : YardBase.stretchHandles(P)) y.box(y.dtf(h[2], h[3]), 5, YardDraw.C_ORA); for (double[] p : P) y.dot(y.dtf(p[0], p[1]), 4.5, YardDraw.C_WHITE); }
  }
  /** hull pieces that touch can be crossed by stairs: pull the corners of the selected piece onto the edges of the pieces next to it (within JOIN px) so they meet exactly */
  static final double JOIN = 16;
  void joinPieces() {
    if (y.sel < 0 || y.blk(y.sel) == null) { y.flash("Select a hull piece first (click it)"); return; }
    double[][] P = y.pts(y.sel); String snap = y.snap(); int moved = 0; double[][] cur = Geo.copy(P), all = Geo.copy(P); boolean[] mv = new boolean[P.length];
    for (int k = 0; k < P.length; k++) {
      double bd = JOIN, bx = P[k][0], by = P[k][1]; boolean on = false;
      for (int i = 0; i < y.count("blocks"); i++) { if (i == y.sel) continue; double[][] O = y.pts(i); for (int j = 0; j < O.length; j++) { double[] r = distSeg(P[k][0], P[k][1], O[j], O[(j + 1) % O.length]); if (r[0] < bd) { bd = r[0]; bx = r[1]; by = r[2]; on = true; } } }
      if (!on || bd <= 0.05) continue; mv[k] = true; all[k] = new double[] { Math.round(bx * 2) / 2.0, Math.round(by * 2) / 2.0 };
    }
    int want = 0; for (boolean m : mv) if (m) want++;
    if (want > 0) {                                                                                  // corners that landed on each other become one
      ArrayList<double[]> keep = new ArrayList<>(); for (double[] q : all) if (keep.isEmpty() || Math.hypot(q[0] - keep.get(keep.size() - 1)[0], q[1] - keep.get(keep.size() - 1)[1]) >= 4) keep.add(q);
      while (keep.size() > 3 && Math.hypot(keep.get(0)[0] - keep.get(keep.size() - 1)[0], keep.get(0)[1] - keep.get(keep.size() - 1)[1]) < 4) keep.remove(keep.size() - 1);
      if (keep.size() != all.length) { all = keep.toArray(new double[0][]); cur = Geo.copy(all); mv = new boolean[all.length]; java.util.Arrays.fill(mv, true); P = all; }
    }
    if (want > 0) {
      y.blk(y.sel).put("pts", Js.ptsList(all));
      if (y.okBlock(y.sel, y.pts(y.sel))) { cur = all; moved = want; }                           // all the corners at once (a flat seam needs both ends to move)
      else for (int k = 0; k < P.length; k++) {                                                   // else one by one, keeping what is valid
        if (!mv[k]) continue; double[] was = cur[k]; cur[k] = all[k]; y.blk(y.sel).put("pts", Js.ptsList(cur)); if (y.okBlock(y.sel, y.pts(y.sel))) moved++; else cur[k] = was;
      }
    }
    y.d = O(Js.parse(snap));
    if (moved == 0) { y.flash("Nothing to join: no corner of this piece can reach another piece within " + (int) JOIN + " px (or they already meet). Drag a corner closer first."); return; }
    y.pushUndo(snap); y.blk(y.sel).put("pts", Js.ptsList(cur));
    y.refresh(true); y.flash(moved + " corner(s) joined: stairs can cross where the pieces meet");
  }
  static double minEdge(double[][] P) { double m = 1e9; for (int i = 0; i < P.length; i++) m = Math.min(m, Math.hypot(P[(i + 1) % P.length][0] - P[i][0], P[(i + 1) % P.length][1] - P[i][1])); return m; }
  void hullPanel(Yui u) {
    u.head("HULL PIECES");
    u.hint("Same handles as the normal editor: drag a white corner, an orange side handle, or the middle of a piece. The paint, rails and bands are hidden here so they are not in the way. Pieces must keep touching each other.");
    int n = y.count("blocks"); u.hint(y.sel >= 0 ? "Piece " + (y.sel + 1) + " of " + n + (y.blk(y.sel) != null && b(y.blk(y.sel), "st") ? " (structure)" : "") : n + " pieces. Click one to select it.");
    int g = u.grid(new String[] { "Previous piece", "Next piece" }, 2, -1); if (g == 0 && n > 0) y.sel = (y.sel <= 0 ? n : y.sel) - 1; if (g == 1 && n > 0) y.sel = (y.sel + 1) % n;
    if (u.btn("JOIN to the pieces next to it (within " + (int) JOIN + " px)")) joinPieces();
    if (u.btn("Delete this piece", Yui.RED, false)) y.deleteSelected();
    if (u.btn("LIFT items out of the hull wall")) liftFromWall();
    if (u.btn("Make every deck 9 cm thick (historic)")) { y.pushUndo(y.snap()); for (Object o : y.list("decks")) O(o).put("t", Interior.DECK_T0); y.refresh(true); y.flash("Decks are now 9 cm: the deck beams carry them"); }
    y.thickness(u);
  }
  double brushR = 60, brushK = 3;
  /** the wall thickness brush: a click on the wall adds a thick area there (radius and strength from the panel); Shift+click removes the nearest brushed area */
  void brushWall(Design d, double[] lp, boolean shift) {
    List<Object> pl = y.list("wpatch");
    if (shift) { int bi = -1; double bd = 1e9; for (int i = 0; i < d.wpatch.size(); i++) { double[] q = d.wpatch.get(i); double dd = Math.hypot(lp[0] - q[0], lp[1] - q[1]); if (dd < Math.max(12, q[2]) && dd < bd) { bd = dd; bi = i; } } if (bi < 0) { y.flash("No brushed area here"); return; } y.pushUndo(y.snap()); pl.remove(bi); y.refresh(true); return; }
    boolean near = false; for (Block bl : d.blocks) { if (bl.pts == null) continue; for (int i = 0; i < bl.pts.length && !near; i++) { double[] a = bl.pts[i], e = bl.pts[(i + 1) % bl.pts.length]; double dx = e[0] - a[0], dy = e[1] - a[1], l2 = dx * dx + dy * dy; if (l2 < 1e-9) continue; double u = Math.max(0, Math.min(1, ((lp[0] - a[0]) * dx + (lp[1] - a[1]) * dy) / l2)); if (Math.hypot(lp[0] - a[0] - dx * u, lp[1] - a[1] - dy * u) < 14 + brushR * 0.3) near = true; } }
    if (!near) { y.flash("Click on the hull wall"); return; }
    y.pushUndo(y.snap()); List<Object> q = new ArrayList<>(); q.add(Math.round(lp[0] * 10) / 10.0); q.add(Math.round(lp[1] * 10) / 10.0); q.add(brushR); q.add(brushK); pl.add(q); y.refresh(true);
  }
  void wallPanel(Yui u) {
    u.head("WALL THICKNESS BRUSH");
    u.hint("The hull wall is thin by default. Make all of it thicker with the hull thickness slider, or brush the places that need it (a gun deck, the bow, the keel). Click the wall to add a thick area; Shift+click an area to take it away. Nothing (a gun, a bed, furniture) may stand inside the wood.");
    brushR = Math.max(20, Math.min(200, u.slider("brushR", null, Math.round(brushR), 20, 200, 5, "%.0f")));
    u.label("brush radius " + Math.round(brushR) + " px", Yui.TITLE);
    brushK = Math.max(1.5, Math.min(6, u.slider("brushK", null, Math.round(brushK * 10), 15, 60, 1, "%.0f") / 10));
    u.label("thicker by x" + String.format("%.1f", brushK), Yui.TITLE);
    u.hint(y.td.wpatch.size() + " brushed area(s)."); if (!y.td.wpatch.isEmpty() && u.btn("Remove all brushed areas", Yui.RED, false)) { y.pushUndo(y.snap()); y.list("wpatch").clear(); y.refresh(true); }
    y.thickness(u);
  }
  /** furniture and beds that stand inside the solid wall (after it was made thicker) are set back on the floor that is now free: the nearest floor or deck above them */
  void liftFromWall() {
    Design d = y.td; int moved = 0; y.pushUndo(y.snap());
    List<Object> fl = y.list("furn"); for (int i = 0; i < fl.size() && i < d.furn.size(); i++) { Design.Furn f = d.furn.get(i); Furniture.Type t = Furniture.of(f.t); if (t == null || t.hang) continue;
      if (d.inFree(f.x - t.w * 0.4, f.y - 3) && d.inFree(f.x + t.w * 0.4, f.y - 3)) continue; double sy = Nav.surfaceNear(d, f.x, f.y - 40, 70); if (Double.isNaN(sy) || sy >= f.y) continue; O(fl.get(i)).put("y", Math.round(sy * 10) / 10.0); moved++; }
    List<Object> bl = y.list("beds"); for (int i = 0; i < bl.size() && i < d.beds.size(); i++) { Design.Bed b = d.beds.get(i); if (d.inFree(b.x, b.y - 3)) continue; double sy = Nav.surfaceNear(d, b.x, b.y - 40, 70); if (Double.isNaN(sy) || sy >= b.y) continue; O(bl.get(i)).put("y", Math.round(sy * 10) / 10.0); moved++; }
    y.flash(moved == 0 ? "Nothing to lift" : moved + " item(s) lifted out of the wall"); y.refresh(true);
  }
  static String storeName(String k) { for (String[] t : Design.STORE_TYPES) if (t[0].equals(k)) return t[1]; return "Ammo store"; }
  void drawOpenings(Design d, Gfx.Tf tf, Batch2 dr0) {
    if (rooms()) for (double[] f : floatingDoors(d)) { double[] sp = y.dtf(f[0], f[1]); y.ring(sp[0], sp[1], 9, new double[] { 255, 90, 70 }, 255); }
    for (int bi = 0; bi < d.blocks.size(); bi++) { Block bl = d.blocks.get(bi); if (bl.open == null) continue; double[][] P = bl.pts;
      for (double[] o : bl.open) { int e = (int) o[0]; if (e >= P.length) continue; double[] a = edgePt(P, e, o[1]), b = edgePt(P, e, o[2]);
        if (!tool.equals("open")) continue;   // the border is simply gone; a thin guide with end handles shows only while the Opening tool is in hand
        y.ln(a[0], a[1], b[0], b[1], 1, new double[] { 120, 230, 255 }, 150, tf);
        for (double[] q : new double[][] { a, b }) { double[] s = y.dtf(q[0], q[1]); y.ring(s[0], s[1], 5, new double[] { 120, 230, 255 }, 255); } } }
  }
  /** the rig as a visual aid: the real masts with their sails set (GfxMast), and under the deck the part that goes into the hull: mast, partners at each deck, step block on the keel; the bowsprit heel back to the foremast */
  void drawMastsIn(Design d, Gfx.Tf tf, Batch2 dr0) {
    if (!showRig) return;
    double[] pole = { 150, 110, 70 }, dark = { 40, 28, 16 }; Mast fore = null;
    for (Mast m : d.masts) if (m.rig.equals("square") && m.x > (fore == null ? -1e9 : fore.x)) fore = m;
    String sig = y.cKey + "|" + Lay.active(y.d); if (!sig.equals(innerKey)) { innerCmds = new ArrayList<>(); rec = innerCmds; try {          // the parts inside the hull are worked out once per change of the design, then only drawn
    for (Mast m : d.masts) {                                                     // the parts inside the hull
      if (m.rig.equals("sprittop") || m.rig.equals("jibsail") || m.rig.equals("staysail")) continue;
      double w = Math.max(3.5, m.pw) * 1.0; double[] tip = Sails.mastTip(m, 1); boolean spr = m.rig.equals("jib") || Math.abs(tip[0] - m.x) > Math.abs(tip[1] - m.y);
      if (spr) { double fx = fore != null ? fore.x : m.x - 80, dx = tip[0] - m.x, dy = tip[1] - m.y, t = dx != 0 ? (m.x - fx) / dx : 0; double[] bx = { m.x - dx * t, m.y - dy * t }; { double lt = 0; for (double u = 0; u <= 1.0001; u += 0.02) if (insideHull(d, m.x - dx * t * u, m.y - dy * t * u)) lt = u; else if (u > 0.1 && lt < u - 0.1) break; if (lt <= 0) continue; bx = new double[] { m.x - dx * t * lt, m.y - dy * t * lt }; }
        double l = Math.hypot(dx, dy), nx = -dy / l * w, ny = dx / l * w; double[][] q = { { bx[0] + nx, bx[1] + ny }, { m.x + nx, m.y + ny }, { m.x - nx, m.y - ny }, { bx[0] - nx, bx[1] - ny } };
        hp(d, dr0, tf, q, pole, true, m.x, m.y, 1);
        double[][] bit = { { m.x - w * 3 - 6, m.y + w - 1 }, { m.x - w * 3 + 4, m.y + w - 1 }, { m.x - w * 3 + 4, m.y + w + 22 }, { m.x - w * 3 - 6, m.y + w + 22 } };   // a bitt: the post the heel is held by
        hp(d, dr0, tf, bit, new double[] { 120, 86, 54 }, false, 0, 0, 1); continue; }
      double sl = (tip[0] - m.x) / Math.max(1, m.y - tip[1]);                         // the rake: x per y going up; the mast goes on down inside the hull along the same line
      double yb = m.y; for (double yy = m.y + 2; yy < m.y + 900; yy += 2) { if (insideHull(d, m.x + sl * (yy - m.y), yy)) yb = yy; else if (yb > m.y && yy > yb + 24) break; }   // down the axis while it is inside the hull
      if (yb <= m.y + 6) continue; yb -= 2; double wl = w * 1.12;
      double xb = m.x + sl * (yb - m.y);
      double[][] q = { { xb - wl, yb }, { xb + wl, yb }, { m.x + w, m.y }, { m.x - w, m.y } };
      hp(d, dr0, tf, q, pole, true, m.x, m.y, 1);
      for (double yy = m.y + 34; yy < yb - 16; yy += 38) { double fx = m.x + sl * (yy - m.y), ww = w + (wl - w) * (yy - m.y) / Math.max(1, yb - m.y);        // wooldings: dark rope bands round the mast
        double[][] bd = { { fx - ww - 1, yy }, { fx + ww + 1, yy }, { fx + ww + 1, yy + 4 }, { fx - ww - 1, yy + 4 } }; hp(d, dr0, tf, bd, new double[] { 48, 34, 22 }, false, 0, 0, 0); }
      for (Design.Deck dk : d.decks) if (dk.y > m.y + 2 && dk.y < yb - 4 && dk.x0 <= m.x && dk.x1 >= m.x) { double fx = m.x + sl * (dk.y - m.y);      // the partners: a framed collar where the mast passes each deck
        double cw = w + 5; while (cw > w && !(insideHull(d, fx - cw, dk.y) && insideHull(d, fx + cw, dk.y))) cw -= 1;
        double[][] c = { { fx - cw, dk.y - 4 }, { fx + cw, dk.y - 4 }, { fx + cw, dk.y + 4 }, { fx - cw, dk.y + 4 } }; hp(d, dr0, tf, c, new double[] { 110, 78, 48 }, false, 0, 0, 1); }
      double hw = w * 3.2; while (hw > wl && !(insideHull(d, xb - hw, yb - 1.5) && insideHull(d, xb + hw, yb - 1.5))) hw *= 0.92;              // the block never goes past the hull side (the bow narrows)
      double[][] st = { { xb - hw, yb }, { xb + hw, yb }, { xb + hw * 0.75, yb - 9 }, { xb - hw * 0.75, yb - 9 } };                      // the step: a heavy block on the keelson
      hp(d, dr0, tf, st, new double[] { 100, 70, 42 }, false, 0, 0, 1.2);
    }
    } finally { rec = null; } innerKey = sig; }
    for (Object[] c : innerCmds) { @SuppressWarnings("unchecked") List<double[][]> pcs = (List<double[][]>) c[0]; double[] col = (double[]) c[1]; boolean wood = (Boolean) c[2]; double ox = (Double) c[3], oy = (Double) c[4], lw = (Double) c[5];
      for (double[][] pc : pcs) { if (!(wood && GfxCloth.sparFill(dr0, pc, "mast", col, tf, ox, oy, 1, 0, 255))) Gfx.poly(dr0, pc, col, 255, tf); if (lw > 0) y.outline(pc, lw, new double[] { 40, 28, 16 }, 220, tf); } }
    Rig.RopeInfo ri = d.masts.isEmpty() ? null : Rig.ropeInfo(d.blocks, d.masts, d.ropes, 1);
    for (int i = 0; ri != null && i < d.masts.size(); i++) { Mast k = d.masts.get(i).copy(); k.slackS = ri.masts.get(i).slackS; k.pulls = ri.masts.get(i).pulls;      // the real masts and sails, sails set
      try { GfxMast.SUP = GfxMast.supports(d.masts, 1); GfxMast.BEL = d.belays; GfxMast.mast(dr0, k, 1, tf, 0.0, new Sails.Wind(1, 0.75), false, 0, null); } finally { GfxMast.SUP = null; GfxMast.BEL = null; } }
  }
  private List<Object[]> rec, innerCmds = new ArrayList<>(); private String innerKey = ""; private java.awt.geom.Area hullA; private int hullH;
  /** the union of the hull pieces as an Area, kept while the pieces do not change (it is expensive to build) */
  java.awt.geom.Area hullArea(Design d) { int h = 17; for (Block bl : d.blocks) h = h * 31 + java.util.Arrays.deepHashCode(bl.pts); if (hullA == null || h != hullH) { hullH = h; List<double[][]> hl = new ArrayList<>(); for (Block bl : d.blocks) hl.add(bl.pts); hullA = Geo.unionArea(hl); } return hullA; }
  /** an inner part (inside the hull only): cut to the hull so that nothing can stick out, whatever the slope of the hull side or of the mast */
  void hp(Design d, Batch2 dr0, Gfx.Tf tf, double[][] q, double[] col, boolean wood, double ox, double oy, double lw) {
    if (rec != null) { rec.add(new Object[] { Geo.clipToArea(q, hullArea(d)), col, wood, ox, oy, lw }); return; }
    List<double[][]> hl = new ArrayList<>(); for (Block bl : d.blocks) hl.add(bl.pts);
    for (double[][] pc : Geo.clipToUnion(q, hl)) { if (!(wood && GfxCloth.sparFill(dr0, pc, "mast", col, tf, ox, oy, 1, 0, 255))) Gfx.poly(dr0, pc, col, 255, tf); if (lw > 0) y.outline(pc, lw, new double[] { 40, 28, 16 }, 220, tf); }
  }
  /** is the point inside the hull (any block)? */
  static boolean insideHull(Design d, double x, double yy) { for (Block bl : d.blocks) if (Geo.pointInPolyAny(bl.pts, x, yy)) return true; return false; }
  /** the lowest hull point under (x, y0): where a mast steps on the keel */
  static double hullBottomAt(Design d, double x, double y0) {
    double best = y0;
    for (Block bl : d.blocks) for (int i = 0; i < bl.pts.length; i++) { double[] p = bl.pts[i], q = bl.pts[(i + 1) % bl.pts.length];
      if ((p[0] - x) * (q[0] - x) <= 0 && p[0] != q[0]) { double yy = p[1] + (q[1] - p[1]) * (x - p[0]) / (q[0] - p[0]); if (yy > best) best = yy; } }
    return best - 4;
  }
  void draw(Ui ui) {
    y.ui = ui; y.syncOnce(); settleMaterials(); Design d = y.td; Gfx.Tf tf = y.tf(); Batch2 dr0 = ui.rects; Nav nv = nav();
    GfxShip.NOFRAME = !wallView();                                 // the gun holes (ports) are only on the outer wall layers
    ui.rect(0, 0, 1280, 720, new double[] { 13, 21, 33 }, 255);
    double gs = 20; while (gs * y.zoom < 24) gs *= (gs == 20 ? 2.5 : 2);
    double[] a = y.dinv(0, 0), b2 = y.dinv(1280, 720); double xa = Math.max(-YardBase.limX, Math.ceil(a[0] / gs) * gs), xb = Math.min(YardBase.limX, b2[0]), ya = Math.max(-YardBase.limY, Math.ceil(a[1] / gs) * gs), yb = Math.min(YardBase.limY, b2[1]);
    double[] white = { 255, 255, 255 };
    for (double x = xa; x <= xb; x += gs) y.ln(x, Math.max(-YardBase.limY, a[1]), x, Math.min(YardBase.limY, b2[1]), 1, white, 14, tf);
    for (double yy = ya; yy <= yb; yy += gs) y.ln(Math.max(-YardBase.limX, a[0]), yy, Math.min(YardBase.limX, b2[0]), yy, 1, white, 14, tf);
    double[] tm = Gfx.texMatrix(tf);
    for (Block bl : d.blocks) { Gfx.Look lk = new Gfx.Look(); lk.tex = YardDraw.blockTexOf(bl); lk.tint = bl.tint; lk.m = tm; if (far()) { double[] tn = bl.tint == null ? new double[] { 255, 255, 255 } : bl.tint; lk.tint = new double[] { tn[0] * 0.66, tn[1] * 0.66, tn[2] * 0.66 }; } Gfx.block(dr0, bl.pts, bl.mat, 1, tf, wallView() ? 255 : 95, lk); }
    if (far()) GfxCut.innerFace(dr0, d, tf);
    List<Body.ExpPart> parts = Body.expand(d.blocks);
    if (!d.bands.isEmpty() && !far()) { GfxShip.Layers BL = new GfxShip.Layers(); GfxShip.addDecor(BL, dr0, null, null, null, y.expandedBlocks(), d.bands, tf, y.zoom, 120, tm); Gfx.LIT = null; BL.run(); }       // the side bands and their gun ports, see-through, so the decks can be lined up with them
    { // the beakhead and other free outside parts: only what is outside the hull (what goes inside is cut: it is seen from outside only)
      List<double[][]> hp = new ArrayList<>(); for (Block bl : d.blocks) hp.add(bl.pts); List<Body.PaintRt> fr = new ArrayList<>();
      for (Design.Paint p : d.paint) if (p.free) for (double[][] pc : (p.ins ? java.util.Collections.singletonList(p.pts) : Geo.clipOutside(p.pts, hp))) { Body.PaintRt q = new Body.PaintRt(); q.free = true; q.pts = pc; q.mat = p.mat; q.tex = p.tex; q.tint = p.tint; q.z = p.z; q.d = p.d; fr.add(q); }
      if (!fr.isEmpty() && !far()) { GfxShip.Layers FL = new GfxShip.Layers(); GfxShip.addDecor(FL, dr0, fr, null, null, null, null, tf, y.zoom, 255, tm); Gfx.LIT = null; FL.run(); } }
    if (wallView()) drawWallHoles(d, tf);
    if (hullTool()) drawHullEdit(tf);
    if (!tool.equals("room")) rpts.clear();
    for (int i = 0; i < d.rooms.size(); i++) { Design.Room r = d.rooms.get(i); double[] c = roomCol(r.type); double[][] q = r.pts;
      Gfx.poly(dr0, q, c, 55, tf); y.outline(q, 1.4, c, 200, tf); double[] s0 = y.dtf((r.x0 + r.x1) / 2, (r.y0 + r.y1) / 2); { String rn0 = Design.roomName(r.type); double rw = (r.x1 - r.x0) * y.zoom, rh = (r.y1 - r.y0) * y.zoom, z = Math.max(1, y.zoom / 0.6); double fs = Math.min(11, Math.sqrt(rw * rh) * 0.075) / Math.pow(z, 0.5); fs = Math.min(fs, rw / (rn0.length() * 0.62 + 1)); if (lockRoom >= 0) fs = Math.min(fs, 8); if (fs >= 5.5) ui.text(s0[0], s0[1], fs, rn0, new double[] { 255, 255, 255 }, true); }
      if (selK != null && selK.equals("room") && selI == i) for (double[] q2 : q) { double[] s1 = y.dtf(q2[0], q2[1]); y.ring(s1[0], s1[1], 5, new double[] { 255, 240, 90 }, 255); } }
    if (tool.equals("room") && !rpts.isEmpty()) { double[] lp = y.dinv(y.in.mx, y.in.my), yel = { 255, 230, 120 }; if (roomRect) { double[] ra = rpts.get(0); y.outline(new double[][] { ra, { lp[0], ra[1] }, lp, { ra[0], lp[1] } }, 1.6, yel, 220, tf); } else { for (int k = 0; k + 1 < rpts.size(); k++) y.ln(rpts.get(k)[0], rpts.get(k)[1], rpts.get(k + 1)[0], rpts.get(k + 1)[1], 1.6, yel, 220, tf); double[] l = rpts.get(rpts.size() - 1); y.ln(l[0], l[1], lp[0], lp[1], 1.2, yel, 120, tf); for (double[] q2 : rpts) { double[] s1 = y.dtf(q2[0], q2[1]); y.ring(s1[0], s1[1], 4, yel, 255); } } }
    drawOpenings(d, tf, dr0);
    if (rooms()) for (int i = 0; i < d.batts.size(); i++) { Design.Batt bt = d.batts.get(i); double[] c = { 255, 210, 70 }; double[][] q = { { bt.x0, bt.y0 }, { bt.x1, bt.y0 }, { bt.x1, bt.y1 }, { bt.x0, bt.y1 } };
      Gfx.poly(dr0, q, c, 45, tf); y.outline(q, tool.equals("ammo") && i == y.bsel ? 3 : 1.4, c, 220, tf); double[] s0 = y.dtf((bt.x0 + bt.x1) / 2, (bt.y0 + bt.y1) / 2); ui.text(s0[0], s0[1], 11, storeName(bt.kind), new double[] { 255, 255, 255 }, true); }
    Struct.Heat hm = heat(); double[][] hot = showStress && !rooms() ? new double[][] { hm.deck, hm.beam } : null;
    if (!wallView()) drawLayerGhosts(tf, dr0, parts);
    GfxInside.papers(dr0, d.rooms, tf, 255);
    if (!wallView()) drawMastsIn(d, tf, dr0);                                                // after the rooms, so the masts show through the cabins
    if (layerGhost && !rooms() && "deck".equals(selK) && selI >= 0 && selI < d.decks.size() && d.decks.size() > 1) {
      int up = layerAbove(d, selI); List<Design.Deck> others = new ArrayList<>(), cur1 = new ArrayList<>(), gh = new ArrayList<>(); for (int i = 0; i < d.decks.size(); i++) (i == selI ? cur1 : i == up ? gh : others).add(d.decks.get(i));
      GfxInside.interior(dr0, others, new ArrayList<Design.Beam>(), new ArrayList<Design.Wall>(), tf, 60, parts, null);
      GfxInside.interior(dr0, cur1, d.beams, d.walls, tf, 255, parts, hot);
      if (!gh.isEmpty()) GfxInside.interior(dr0, gh, new ArrayList<Design.Beam>(), new ArrayList<Design.Wall>(), tf, 95, parts, null);
    } else GfxInside.interior(dr0, d.decks, rooms() ? new ArrayList<Design.Beam>() : d.beams, d.walls, tf, 255, parts, hot);
    if (!wallView() || far()) GfxCut.wall(dr0, d, tf);                                                // the hull edge: a solid wood wall in front of the rooms and decks, thickness = the hull thickness slider, thicker toward the keel by the fill slider
    if (!rooms() && !wallView()) drawHullGuides(d, tf, parts);
    if (!rooms() && showStress) for (double[] an : hm.anchors) { double[] q = y.dtf(an[0], an[1]); double[] c = an[2] > 1 ? new double[] { 240, 60, 50 } : an[2] > 0.8 ? new double[] { 245, 140, 50 } : an[2] > 0.5 ? new double[] { 230, 200, 70 } : new double[] { 70, 190, 110 }; y.ring(q[0], q[1], 3.5, c, 230); }
    drawGroup(tf);
    if (mount >= 0 && mount < d.mounts.size()) {                         // what really limits the selected gun, even when it is not a deck or beam (the map above shows only those)
      String wk = heatKey + "|w" + mount; if (!wk.equals(weakKey)) { weakKey = wk; weakPos = null; weakWhat = "";
        try { Struct.Support sp = Struct.gunSupport(y.td, mount); Struct.Weak w = sp.weak; if (w != null && sp.ratio > 0.7) { Struct.Model M = Struct.structOfDesign(y.td);
            if (w.mem >= 0 && w.mem < M.mem.size()) { Struct.Mem m = M.mem.get(w.mem); Struct.Node na = M.nodes.get(m.n0), nb = M.nodes.get(m.n1); weakPos = new double[] { (na.x + nb.x) / 2, (na.y + nb.y) / 2 }; }
            else if (w.i >= 0 && w.i < M.nodes.size()) { Struct.Node na = M.nodes.get(w.i); weakPos = new double[] { na.x, na.y }; }
            weakWhat = w.k.equals("deck") ? "a deck" : w.k.equals("beam") ? "a beam" : w.k.equals("column") ? "the hull planking beside the gun (sideways recoil)" : w.k.equals("floor") ? "the hull under the deck it stands on" : w.k.equals("wall") ? "the hull wall where the support is fixed" : "the gun's own mounting"; } } catch (RuntimeException e) { weakPos = null; } }
      if (weakPos != null) { double[] q = y.dtf(weakPos[0], weakPos[1]); y.ring(q[0], q[1], 9, new double[] { 255, 60, 50 }, 255); y.ring(q[0], q[1], 6, new double[] { 255, 60, 50 }, 200); }
    }
    GfxInside.furniture(dr0, d.furn, tf, 255); GfxInside.lighting(dr0, d, tf, night ? 1 : 0, null);
    if (rooms() && lockRoom >= 0 && lockRoom < d.rooms.size()) y.outline(d.rooms.get(lockRoom).pts, 3, new double[] { 255, 240, 90 }, 255, tf);
    GfxInside.beds(dr0, d.beds, tf, 255, nv.bedOk, d); GfxInside.stairs(dr0, d.stairs, tf, 255, nv.stairOk); GfxInside.hullDoors(dr0, d.hdoors, tf, 255); layerDoors(dr0, d, tf);
    if (showNav) for (int i = 0; i < nv.nodes.size(); i++) { double[] p = nv.nodes.get(i); double[] q = y.dtf(p[0], p[1]); y.ring(q[0], q[1], 1.8, nv.reach[i] ? new double[] { 90, 230, 140 } : new double[] { 255, 120, 90 }, 200); for (Nav.Edge e : nv.adj.get(i)) if (e.to > i) { double[] r2 = nv.nodes.get(e.to); y.ln(p[0], p[1], r2[0], r2[1], 1, nv.reach[i] ? new double[] { 90, 230, 140 } : new double[] { 255, 120, 90 }, 150, tf); } }
    Map<String, Object> so = selItem();
    if (so != null) {
      double[] yel = { 255, 240, 90 };
      if (selK.equals("deck") && selI < d.decks.size()) { Design.Deck o = d.decks.get(selI); double[][] strip = dkStrip(o, o.x0, o.x1, 4); for (int i = 0; i < strip.length; i++) { double[] q = strip[i], q2 = strip[(i + 1) % strip.length]; y.ln(q[0], q[1], q2[0], q2[1], 2.4, yel, 255, tf); }
        for (double x : new double[] { o.x0, o.x1 }) y.ring(y.dtf(x, dkC(o, x))[0], y.dtf(x, dkC(o, x))[1], 5, yel, 255);
        if (ipt && o.pts != null) for (double[] q : o.pts) { double[] s = y.dtf(q[0], dkC(o, q[0])); y.ring(s[0], s[1], 5, new double[] { 120, 220, 255 }, 255); }
        if (itp && o.tp != null) for (double[] q : o.tp) { double[] s = y.dtf(q[0], dkTop(o, q[0])); y.ring(s[0], s[1], 5, new double[] { 255, 160, 120 }, 255); } }
      else if (selK.equals("beam") && selI < d.beams.size()) { Design.Beam o = d.beams.get(selI); y.ln(o.a[0], o.a[1], o.b[0], o.b[1], 2, yel, 160, tf); for (double[] q : new double[][] { o.a, o.b }) { double[] s = y.dtf(q[0], q[1]); y.ring(s[0], s[1], 5, yel, 255); } }
      else if (selK.equals("wall") && selI < d.walls.size()) { Design.Wall o = d.walls.get(selI); y.ln(o.a[0], o.a[1], o.b[0], o.b[1], 2, yel, 160, tf); for (double[] q : new double[][] { o.a, o.b }) { double[] s2 = y.dtf(q[0], q[1]); y.ring(s2[0], s2[1], 5, yel, 255); } }
      else if (selK.equals("stair") && selI < d.stairs.size()) { Design.Stair o = d.stairs.get(selI); y.ln(o.x0, o.y0, o.x1, o.y1, 2, yel, 160, tf); for (double[] q : new double[][] { { o.x0, o.y0 }, { o.x1, o.y1 } }) { double[] s = y.dtf(q[0], q[1]); y.ring(s[0], s[1], 5, yel, 255); } }
      else if (selK.equals("furn") && selI < d.furn.size()) { Design.Furn o = d.furn.get(selI); Furniture.Type t = Furniture.of(o.t); if (t != null) { double[] b = furnBox(o, t); y.outline(new double[][] { { b[0], b[1] }, { b[2], b[1] }, { b[2], b[3] }, { b[0], b[3] } }, 2, yel, 255, tf); } }
      else if (selK.equals("bed") && selI < d.beds.size()) { Design.Bed o = d.beds.get(selI); double h = o.w() / 2 + 3; y.outline(new double[][] { { o.x - h, o.y + 3 }, { o.x + h, o.y + 3 }, { o.x + h, o.y - o.h() - 3 }, { o.x - h, o.y - o.h() - 3 } }, 2, yel, 255, tf); }
    }
    Gfx.GA = 255;                                                          // guns are drawn as the real cannons, not as ghosts
    if (showGuns) try { for (int pass = 1; pass <= 2; pass++) for (Design.Mount m : d.mounts) { if (!gOn(m)) continue; Band bd = m.band != Design.NOBAND && m.band >= 0 && m.band < d.bands.size() ? d.bands.get(m.band) : null; if (bd != null || pass == 1) { double[] gp = restPose(d, m, bd); GfxShip.FULL = bd != null && pass == 2; GfxShip.RAIL = m.rail; GfxShip.cannon(dr0, m.x, m.y + gp[3], gp[2], m.type, 0, tf, y.zoom, gp[0], gp[1], bd != null ? new GfxShip.Bnd(bd, Bands.tAt(bd, m.x), pass) : null); } } }
    finally { Gfx.GA = 255; }
    if (showGuns && Carriage.has("truck")) for (Design.Mount m : d.mounts) { if (!gOn(m)) continue;          // the carriages of the broadside guns, under the barrels
      Band bd = m.band != Design.NOBAND && m.band >= 0 && m.band < d.bands.size() ? d.bands.get(m.band) : null; Data.Cannon ct = Data.CANNONS[m.type]; if (bd == null || ct == null || ct.sideArt == null) continue;
      double[] gp = restPose(d, m, bd); Carriage.drawGun(dr0, ct, ct.len * 0.5, ct.wid, m.x, m.y + gp[3], Math.cos(Math.toRadians(gp[2])) >= 0 ? 1 : -1, 0, -1, tf, 255, null); }
    if (showGuns) drawGunRopes(d, tf);
    Struct.Support[] r = report();
    for (int i = 0; i < d.mounts.size() && i < r.length; i++) {
      Struct.Support s = r[i]; if (s == null) continue; Design.Mount m = d.mounts.get(i); if (!gOn(m)) continue; double[] q = y.dtf(m.x, m.y - (m.band != Design.NOBAND ? 0 : 6));
      if (mount == i) Gfx.circle(dr0, q[0], q[1], 13 * y.zoom + 3, new double[] { 255, 230, 120 }, 45, null, 20);                     // only the selected gun is marked
      if (showStress && s.kind.equals("deck") && s.deck >= 0 && s.deck < d.decks.size()) { double[] bot = y.dtf(m.x, d.decks.get(s.deck).y); y.ln(q[0], q[1], bot[0], bot[1], 1.5, col(s), 200, null); }
    }
    if (pend != null) {                                                  // the rubber band of the thing being placed
      double[] lp = y.dinv(y.in.mx, y.in.my), p = snap(d, lp[0], lp[1], false); double[] yel = { 255, 230, 120 };
      if (tool.equals("wall")) { double[] q = { p[0], p[1] }; if (!y.in.shift) q[0] = pend[0]; y.ln(pend[0], pend[1], q[0], q[1], wT, yel, 150, tf); }
      if (tool.equals("beam")) { double[] q = { p[0], p[1] }; if (y.in.shift || Math.abs(q[0] - pend[0]) < 5) q[0] = pend[0]; else if (Math.abs(q[1] - pend[1]) < 5) q[1] = pend[1]; y.ln(pend[0], pend[1], q[0], q[1], bT, yel, 150, tf); }
      else { double[] q = stairEnd(d, lp[0], lp[1]); if (q == null) q = lp; y.ln(pend[0], pend[1], q[0], q[1], 4, yel, 170, tf); }
      double[] s = y.dtf(pend[0], pend[1]); y.ring(s[0], s[1], 4, new double[] { 255, 240, 90 }, 255);
    }
    if ((tool.equals("bed") || tool.equals("hammock")) && !y.uiHover) { boolean hmk = tool.equals("hammock"); double[] lp = y.dinv(y.in.mx, y.in.my); double x = Math.round(lp[0]), sy = Nav.surfaceNear(d, x, lp[1], 24); if (!Double.isNaN(sy)) { boolean fits = Nav.bedFits(d, x, sy, hmk) && !bedClash(d, x, sy, -1, hmk); Design.Bed gb = new Design.Bed(); gb.x = x; gb.y = sy; gb.flip = flipNext; gb.hammock = hmk; ArrayList<Design.Bed> one = new ArrayList<>(); one.add(gb); GfxInside.beds(dr0, one, tf, 150, new boolean[] { fits }, d); } }
  }

  // ------------------------------------------------------------------ the panels
  // ------------------------------------------------------------------ depth layers (side views across the ship)
  Design lyDesign(int i) {
    String k = Js.str(y.d); if (!k.equals(lyCacheKey)) { lyCache.clear(); lyCacheKey = k; }
    String ck = "L" + i; Design g = lyCache.get(ck); if (g == null) { try { g = Design.parse(Js.str(Lay.view(y.d, i))); } catch (RuntimeException e) { return null; } lyCache.put(ck, g); } return g;
  }
  static boolean[] allOk(int n) { boolean[] r = new boolean[n]; Arrays.fill(r, true); return r; }
  /** the other layers, seen through: each layer further back is fainter */
  void drawLayerGhosts(Gfx.Tf tf, Batch2 dr0, List<Body.ExpPart> parts) {
    Map<String, Object> dd = y.d; if (!Lay.has(dd) || Lay.count(dd) < 2 || !lyBehind && !lyFront) return;
    int act = Lay.active(dd); double za = Lay.z(dd, act); List<Integer> ord = Lay.order(dd); List<Integer> behind = new ArrayList<>(), front = new ArrayList<>();
    for (int i : ord) { if (i == act || b(Lay.layer(dd, i), "hid")) continue; if (Lay.z(dd, i) < za) behind.add(i); else if (Lay.z(dd, i) > za) front.add(0, i); }   // nearest first
    if (lyBehind) ghostSet(behind, tf, dr0, parts);
    if (lyFront) ghostSet(front, tf, dr0, parts);
  }
  void ghostSet(List<Integer> near, Gfx.Tf tf, Batch2 dr0, List<Body.ExpPart> parts) {
    int cnt = lyAll ? near.size() : Math.min(1, near.size());
    for (int k = cnt - 1; k >= 0; k--) { Design g = lyDesign(near.get(k)); if (g == null) continue; double a = 255 * lyA / (1 + 0.45 * k);
      GfxInside.interior(dr0, g.decks, g.beams, g.walls, tf, a, parts, null); GfxInside.furniture(dr0, g.furn, tf, a); GfxInside.stairs(dr0, g.stairs, tf, a, allOk(g.stairs.size())); GfxInside.beds(dr0, g.beds, tf, a, allOk(g.beds.size()), g); }
  }
  static String lfmt(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.1f", v); }
  /** the gun tool's panel: which gun, and which layer it goes on */
  void gunPanel(Yui u) {
    u.head("GUN TO PLACE");
    Data.Cannon t = Data.CANNONS[y.gun]; int g = u.grid(new String[] { "< PREVIOUS", "NEXT >" }, 2, -1);
    if (g >= 0) { int k = y.gun, nn = Data.CANNONS.length; for (int s = 0; s < nn; s++) { k = (k + (g == 1 ? 1 : nn - 1)) % nn; if (Data.CANNONS[k] != null && YardProfile.cur.gunWhy(k) == null) break; } y.gun = k; t = Data.CANNONS[y.gun]; }
    u.hint(t == null ? "no gun" : t.name + String.format(Locale.ROOT, "  (%.1f m long, %.1f m wide)", t.len / Data.PX_PER_M, t.wid / Data.PX_PER_M), Yui.HINT, 11.5);
    Map<String, Object> dd = y.d; if (Lay.has(dd)) { int a = Lay.active(dd); u.hint("It goes on: " + Lay.role(dd, a).toUpperCase() + " layer, z " + lfmt(Lay.z(dd, a)) + ". The mirror layer on the other side gets the same gun.", Yui.HINT, 10.5); }
    else u.hint("No layers yet: the gun goes on the ship's single side view.", Yui.HINT, 10.5);
  }
  void layersPanel(Yui u) {
    Map<String, Object> dd = y.d;
    if (!Lay.has(dd)) {
      u.hint("The ship is one side view now. Layers are side views stacked across the ship, nearest the middle last. Each one is edited just like this. Your interior is copied into every new layer.", Yui.HINT, 10.5);
      if (u.btn("MAKE 5 LAYERS (copy this interior into each)", Yui.BTN, false)) { y.pushUndo(y.snap()); double hm = Math.max(30, y.maxHalfBeam()); Lay.make(dd, new double[] { Math.round(hm * 0.9), Math.round(hm * 0.9 * 0.75), Math.round(hm * 0.9 * 0.5), Math.round(hm * 0.9 * 0.25), 0 }); y.refresh(true); cancel(); }
      return; }
    int act = Lay.active(dd), cen = Lay.center(dd); List<Integer> ord = Lay.order(dd);
    for (int i : ord) { Map<String, Object> m = Lay.layer(dd, i); double z = Lay.z(dd, i); String s = (b(m, "hid") ? "[hidden] " : "") + Lay.role(dd, i).toUpperCase() + "  z " + lfmt(z) + (i == cen ? "  (centre: the game ship)" : ""); if (u.btn(s, Yui.BTN, i == act)) { if (i != act) { Lay.setActive(dd, i); cancel(); y.refresh(false); } } }
    u.hint("Layers in the whole ship (both sides): " + Lay.total(dd, Lay.BASE) + " base, " + Lay.total(dd, Lay.CASTLE) + " sterncastle, " + Lay.total(dd, Lay.WALL) + " outer wall. The outermost layer is the wall: planked outside with gun holes, nothing stands on it.", Yui.HINT, 10.5);
    try { double[] bx = y.hullBox(); if (bx != null) for (LayerAdvice.Note nt : LayerAdvice.advise(dd, bx[1] - bx[0], bx[3] - bx[2], y.maxHalfBeam(), Design.WALL_PX * y.td.thick)) u.hint((nt.level == 0 ? "OK: " : nt.level == 1 ? "! " : "!! ") + nt.text, nt.level == 0 ? new double[] { 170, 225, 160 } : nt.level == 1 ? new double[] { 245, 215, 110 } : new double[] { 250, 135, 110 }, 10.5); } catch (RuntimeException e) { }
    int g = u.grid(new String[] { "ADD LAYER", "DELETE LAYER" }, 2, -1); int g2 = u.grid(new String[] { "ADD STERNCASTLE LAYER (empty)" }, 1, -1);
    if (g == 0 || g2 == 0) {
      double za = Lay.z(dd, act), nz = Double.NaN; double nb = act == cen ? 1e18 : -1e18;
      for (int i = 0; i < Lay.count(dd); i++) { double z = Lay.z(dd, i); if (act == cen ? (z > za && z < nb) : (z < za && z > nb)) nb = z; }
      if (act == cen) nz = nb > 1e17 ? 20 : Math.round((za + nb) / 2); else nz = nb < -1e17 ? Math.round(za / 2) : Math.round((za + nb) / 2);
      if (Double.isNaN(nz) || Math.abs(nz - za) < 1 || (act != cen && nb > -1e17 && Math.abs(nz - nb) < 1)) y.flash("No room for another layer here"); else { y.pushUndo(y.snap()); int ni = Lay.add(dd, nz, act); if (g2 == 0) Lay.setCastle(dd, ni, true); Lay.setActive(dd, ni); cancel(); y.refresh(true); y.flash("Layer added at z " + lfmt(nz) + " (decks, beams, walls and stairs copied; no rooms or furniture)"); }
    }
    if (g == 1) { if (act == cen) y.flash("The centre layer is the ship itself: it cannot be deleted"); else { y.pushUndo(y.snap()); Lay.remove(dd, act); cancel(); y.refresh(true); } }
    Map<String, Object> am = Lay.layer(dd, Lay.active(dd)); act = Lay.active(dd);
    if (act != cen && Lay.role(dd, act).equals(Lay.WALL)) u.hint("This is the outer wall layer. It is fixed: only the gun holes belong here.", Yui.HINT, 10.5);
    else if (act != cen) { boolean cs = Lay.role(dd, act).equals(Lay.CASTLE); if (u.btn(cs ? "Role: STERNCASTLE (click: base)" : "Role: BASE (click: sterncastle)", Yui.BTN, cs)) { y.pushUndo(y.snap()); Lay.setCastle(dd, act, !cs); } } if (Lay.role(dd, act).equals(Lay.CASTLE)) u.hint("This layer has its own structures (hull pieces), each with its own wall edge. It starts empty: with GHOSTS on you see the other layers, so you can draw each piece with the Hull shape tool. Add as many pieces as the structure needs.", Yui.HINT, 10.5);
    if (act != cen) {
      u.head("this layer: depth z (distance from the centre line)"); String fid = "lay_z"; if (!Yui.focusIs(fid) || lyZi != act) { lyZT = lfmt(Lay.z(dd, act)); lyZi = act; } lyZT = u.field(fid, lyZT, 8);
      if (u.fieldEnded) { try { double nz = Math.round(Double.parseDouble(lyZT.trim().replace(',', '.'))); boolean clash = nz <= 0; for (int i = 0; i < Lay.count(dd); i++) if (i != act && Math.abs(Lay.z(dd, i) - nz) < 1) clash = true; if (clash) y.flash("z must be above 0 and not the same as another layer"); else { y.pushUndo(y.snap()); am.put("z", nz); y.refresh(true); } } catch (NumberFormatException e) { y.flash("Type a number"); } }
      if (u.btn(b(am, "hid") ? "SHOW this layer as a ghost" : "HIDE this layer (no ghost)", Yui.BTN, b(am, "hid"))) { if (b(am, "hid")) am.remove("hid"); else am.put("hid", Boolean.TRUE); }
    }
    u.head("GHOSTS");
    lyA = u.slider("lay_ghost", "see-through", lyA, 0.05, 1.0, 0.05, "%.2f");
    int gg = u.grid(new String[] { lyBehind ? "behind: ON" : "behind: off", lyFront ? "in front: ON" : "in front: off" }, 2, -1); if (gg == 0) lyBehind = !lyBehind; if (gg == 1) lyFront = !lyFront;
    if (u.btn(lyAll ? "ALL layers (each fainter): ON" : "ALL layers: off (only the next one)", Yui.BTN, lyAll)) lyAll = !lyAll;
    if (act != cen) u.hint("You are on a layer behind the centre one: the game still uses the centre layer. Fit-out buttons work on the centre layer only. Copy (Ctrl+C) here and paste on another layer to move things across.", Yui.HINT, 10.5);
  }
  String bdT = ""; int bdI = -2;
  void bandDeckPanel(Yui u, Design d) {
    u.head("FOLLOWS A SIDE BAND");
    if (u.btn("Floors under all gun bands (auto)", Yui.BTN, false)) { y.pushUndo(y.snap()); int made = Sea.bandDecksAuto(y.d); y.refresh(true); y.flash(made == 0 ? "Every gun band already has its floor" : made + " floor(s) made, each follows its band"); }
    Map<String, Object> o = "deck".equals(selK) ? selItem() : null; if (o == null) { return; }
    int bi = (int) n(o.get("bnd"), -1); List<Integer> cand = new ArrayList<>(); for (int i = 0; i < d.bands.size(); i++) { boolean gun = false; for (Design.Mount m : d.mounts) if (m.band == i) gun = true; if (gun) cand.add(i); }
    if (cand.isEmpty()) for (int i = 0; i < d.bands.size(); i++) if (d.bands.get(i).par < 0) cand.add(i);
    if (bi >= 0 && !cand.contains(bi)) cand.add(bi);
    if (u.btn(bi < 0 ? "Follows: no band (click to pick)" : "Follows: band " + (bi + 1) + " (click: next)", Yui.BTN, bi >= 0)) {
      int ni = -1; int at = cand.indexOf(bi); if (at + 1 < cand.size()) ni = cand.get(at + 1); if (bi < 0 && !cand.isEmpty()) ni = cand.get(0);
      y.pushUndo(y.snap()); if (ni < 0) { o.remove("bnd"); o.remove("bdy"); } else { Design.Deck D = d.decks.get(selI); double xm = (D.x0 + D.x1) / 2; o.put("bnd", (double) ni); o.put("bdy", Math.round(Interior.dkTop(D, xm) - Bands.yAt(d.bands.get(ni), xm))); } y.refresh(true); }
    if (bi >= 0) { u.head("deck top below the band centre (px)"); String fid = "int_bdy"; if (!Yui.focusIs(fid) || bdI != selI) { bdT = String.valueOf((long) n(o, "bdy", 0)); bdI = selI; } bdT = u.field(fid, bdT, 8);
      if (u.fieldEnded) { try { double v = Math.round(Double.parseDouble(bdT.trim().replace(',', '.'))); y.pushUndo(y.snap()); o.put("bdy", v); y.refresh(true); } catch (NumberFormatException e) { y.flash("Type a number"); } } }
  }
  /** the hold stores: a battery is an ammunition space; its type says what is kept in it */
  void storePanel(Yui u) {
    u.head("HOLD STORES (BATTERIES)");
    u.hint("Same tool as the old Batteries tab: click inside the hull to put one, drag sides or corners, Ctrl+click removes. Then say what it is:");
    Map<String, Object> r = y.item("batts", y.bsel);
    String[] nm = new String[Design.STORE_TYPES.length]; int cur = -1; for (int i = 0; i < nm.length; i++) { nm[i] = Design.STORE_TYPES[i][1] + (Design.STORE_TYPES[i][2].equals("1") ? " *" : ""); if (r != null && Design.STORE_TYPES[i][0].equals(Js.str(r.get("kind")))) cur = i; }
    int g = u.grid(nm, 1, cur); if (g >= 0) { if (r == null) y.flash("Select a battery first (click it)"); else { y.pushUndo(y.snap()); r.put("kind", Design.STORE_TYPES[g][0]); y.refresh(true); } }
    u.hint("* required");
    if (r != null) { double m2 = (Js.n(r.get("x1"), 0) - Js.n(r.get("x0"), 0)) * (Js.n(r.get("y1"), 0) - Js.n(r.get("y0"), 0)) / (Data.PX_PER_M * Data.PX_PER_M); StringBuilder sb = new StringBuilder(String.format(Locale.ROOT, "This store: %.1f m2 (26 px = 1 m). Filled with one kind alone it holds:\n", m2));
      for (int i = 0; i < Data.AMMO_ITEMS.length; i++) sb.append(Shop.AMMO_NAMES_PUB[i]).append(' ').append(Data.packCount(i, m2)).append(i % 2 == 1 ? "\n" : "    "); u.hint(sb.toString()); }
    u.hint("Count = area x 0.906 / (pi r2) for balls (hexagonal packing); chain and bar shot from their shape. All the stores share one pool: the hold is filled with a mix.");
  }
  /** the rooms mode: which rooms the ship has, and which are still missing */
  /** foot point of every doorway that does not stand on a floor (a wall moved, a deck was deleted, or an old door put in the wrong place): {x, y, wallIndex} */
  List<double[]> floatingDoors(Design d) {
    ArrayList<double[]> r = new ArrayList<>(); for (int wi = 0; wi < d.walls.size(); wi++) { Design.Wall W = d.walls.get(wi); for (double[] e : W.doors) { double[] a = { W.a[0] + (W.b[0] - W.a[0]) * e[0], W.a[1] + (W.b[1] - W.a[1]) * e[0] }, b = { W.a[0] + (W.b[0] - W.a[0]) * e[1], W.a[1] + (W.b[1] - W.a[1]) * e[1] }; double[] ft = a[1] > b[1] ? a : b;
      if (Double.isNaN(Nav.surfaceNear(d, ft[0], ft[1], 6))) r.add(new double[] { ft[0], ft[1], wi }); } }
    return r;
  }
  void roomsPanel(Yui u, Design d) {
    { List<double[]> fd = floatingDoors(d); if (!fd.isEmpty()) u.hint(fd.size() + " doorway(s) do not stand on a floor (red ring in the view): Shift+click them with the Door tool and place them again.", new double[] { 255, 150, 130 }, 11.5); }
    if (tool.equals("room")) {
    u.head("ROOM ZONES");
    u.hint("Pick the type, then draw it. * = every ship needs it.", Yui.HINT, 10.5);
    String[] rn = new String[Design.ROOM_TYPES.length]; int cur = 0; for (int i = 0; i < rn.length; i++) { rn[i] = Design.ROOM_TYPES[i][1] + (Design.ROOM_TYPES[i][2].equals("1") ? " *" : "") + (roomCount(d, Design.ROOM_TYPES[i][0]) > 0 ? "  (" + roomCount(d, Design.ROOM_TYPES[i][0]) + ")" : ""); if (Design.ROOM_TYPES[i][0].equals(roomType)) cur = i; }
    int rg = u.grid(rn, 1, cur); if (rg >= 0) { roomType = Design.ROOM_TYPES[rg][0]; Map<String, Object> rso = selItem(); if (rso != null && selK.equals("room")) { y.pushUndo(y.snap()); rso.put("type", roomType); y.refresh(true); } }
    if (u.btn(roomRect ? "Drawing: rectangles (click to change)" : "Drawing: any shape (click to change)", Yui.BTN, false)) { roomRect = !roomRect; rpts.clear(); }
    }
    u.head("REGISTER OF ROOMS");
    if (d.rooms.isEmpty()) u.hint("No rooms yet. Draw one with the Room tool; then click it here to go in and furnish it.");
    for (int i = 0; i < d.rooms.size(); i++) { Design.Room r = d.rooms.get(i); int fc = 0; for (Design.Furn f : d.furn) if (roomOfFurn(d, f) == i) fc++;
      if (u.btn((i + 1) + ".  " + Design.roomName(r.type) + (fc > 0 ? "   (" + fc + " pieces)" : ""), Yui.BTN, lockRoom == i)) focusRoom(i); }
    if (lockRoom >= 0) {
      { Map<String, Object> ro = lockRoom < y.list("rooms").size() ? O(y.list("rooms").get(lockRoom)) : null;
        for (int pass = 0; pass < 2; pass++) { String key = pass == 0 ? "paper" : "skirt", kind = pass == 0 ? "wall" : "skirt";
          u.head(pass == 0 ? "WALL COVER (paper, wood, marble)" : "SKIRTING BOARD");
          String[][] ts = GfxInside.tilesOf(kind); String[] pn = new String[ts.length + 1]; pn[0] = pass == 0 ? "Bare planks" : "No skirting"; String cur = ro == null || ro.get(key) == null ? "none" : String.valueOf(ro.get(key)); if (pass == 0 && !cur.equals("none")) cur = GfxInside.legacyId(cur); int pc = 0;
          for (int i = 0; i < ts.length; i++) { pn[i + 1] = ts[i][1]; if (ts[i][0].equals(cur)) pc = i + 1; }
          int pg = u.grid(pn, 1, pc); if (pg >= 0 && ro != null) { y.pushUndo(y.snap()); ro.put(key, pg == 0 ? "none" : ts[pg - 1][0]); y.refresh(true); } } }
      u.head("FURNITURE");
      if (u.btn("Leave the room (see the whole ship)", Yui.BROWN, false)) unlockRoom();
      for (Furniture.Type t : Furniture.TYPES) { String lack = Furniture.lacks(t); if (u.btn(t.name + "  -  " + Furniture.costText(t) + (lack.isEmpty() ? "" : "  (missing: " + lack + ")"), lack.isEmpty() ? Yui.BTN : new double[] { 110, 60, 52 }, furnType.equals(t.id))) { furnType = t.id; tool = "furn"; } }
      StringBuilder st = new StringBuilder("In stock: "); for (String k : new String[] { "wood", "ceramic", "iron", "bronze" }) st.append((long) Math.floor(Roster.R.metalOf(k) * 10) / 10.0).append(' ').append(Furniture.matName(k)).append("   "); u.hint(st.toString());
      u.hint("Materials come from the shop (Goods). Removing a piece gives its materials back.");
    }
    String miss = missing(d); u.hint(miss.isEmpty() ? "All required rooms are there." : "Missing: " + miss, miss.isEmpty() ? new double[] { 174, 240, 184 } : new double[] { 255, 200, 140 }, 11);
    if (tool.equals("open")) { u.hint("Opening tool: press on the edge of a castle or other structure and DRAG along it to open exactly that stretch. Shift+click on a stretch closes it.", Yui.HINT, 10.5);
      if (u.btn("Close ALL openings", Yui.RED, false)) { y.pushUndo(y.snap()); for (int bi = 0; bi < y.count("blocks"); bi++) { Map<String, Object> bm = y.blk(bi); if (bm != null) bm.remove("open"); } y.refresh(true); y.flash("All openings closed"); } }
  }
  static String shortName(String id) {
    switch (id) { case "hull": return "Hull shape"; case "wthick": return "Wall thickness"; case "deck": return "Deck"; case "beam": return "Beam"; case "bed": return "Bunk bed"; case "hammock": return "Hammock"; case "stair": return "Stairs"; case "hdoor": return "Hull door"; case "ldoor": return "Layer door"; case "sel": return "Select"; case "room": return "Room zone"; case "ammo": return "Hold store"; case "furn": return "Furniture"; case "wall": return "Wall"; case "door": return "Door"; case "open": return "Opening"; default: return id; }
  }
  static int roomCount(Design d, String type) { int c = 0; for (Design.Room r : d.rooms) if (r.type.equals(type)) c++; return c; }
  /** the required rooms and hold stores the ship does not have yet (a hint for now: sailing is not blocked) */
  static String missing(Design d) {
    StringBuilder sb = new StringBuilder();
    for (String[] t : Design.ROOM_TYPES) if (t[2].equals("1") && roomCount(d, t[0]) == 0) sb.append(sb.length() > 0 ? ", " : "").append(t[1]);
    for (String[] t : Design.STORE_TYPES) if (t[2].equals("1")) { boolean has = false; for (Design.Batt b : d.batts) if (t[0].equals(b.kind)) has = true; if (!has) sb.append(sb.length() > 0 ? ", " : "").append(t[1]); }
    return sb.toString();
  }
  void pick() {
    if ("intstair".equals(Yui.pickId)) { String k = Yui.pickKey; Yui.pickId = null; Yui.pickKey = null; if (k != null && k.startsWith("k")) setStairKind(Integer.parseInt(k.substring(1))); }
    if ("introom".equals(Yui.pickId)) { String k = Yui.pickKey; Yui.pickId = null; Yui.pickKey = null; if (k != null && k.startsWith("r")) { roomType = k.substring(1); Map<String, Object> rso = selItem(); if (rso != null && "room".equals(selK)) { y.pushUndo(y.snap()); rso.put("type", roomType); y.refresh(true); } } }
    if ("introomsel".equals(Yui.pickId)) { String k = Yui.pickKey; Yui.pickId = null; Yui.pickKey = null; Map<String, Object> rso = selItem(); if (k != null && k.startsWith("r") && rso != null && "room".equals(selK)) { y.pushUndo(y.snap()); rso.put("type", k.substring(1)); y.refresh(true); } }
    if ("intwood".equals(Yui.pickId)) { String k = Yui.pickKey; Yui.pickId = null; Yui.pickKey = null; if (k != null && k.startsWith("w")) setWood(Integer.parseInt(k.substring(1))); }
  }
}
