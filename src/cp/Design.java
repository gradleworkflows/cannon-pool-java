package cp;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import java.util.*;
import static cp.Jx.*;

/** A ship design as saved by the shipyard (hull, guns, decks, beams, rigging, decoration). */
public final class Design {
  public static final int NOBAND = Integer.MIN_VALUE;
  public static final class Mount { public double x, y, z; /* z: depth across the beam (bow / stern views) */ public int type, band = NOBAND; /** side guns: the port tilts with the band (default); false keeps it upright */ public boolean tilt = true; /** which way the gun faces: 1 = toward the bow (default), -1 = toward the stern */ public int dir = 1; /** how the gun is held to the deck: rope = thickness of the breeching rope and tackles in cm (0 = sized to the gun), ties = extra lashings, free = not tied down at all */ public double rope; public int ties; public boolean free; /** a chaser: 1 = fixed at the bow, 2 = at the stern (placed in the end views); 0 = an ordinary gun */ public int ch; /** a fitting on the top rail of a weather deck: 0 none, 1 open bulwark notch, 2 swivel-gun socket (always open) */ public int rail; }
  public static final class Deck {
    public double x0, x1, y, t; public int w; public boolean full; public double[][] pts, tp, plan; public double wear;
    public Deck copy() { Deck d = new Deck(); d.x0 = x0; d.x1 = x1; d.y = y; d.t = t; d.w = w; d.full = full; d.pts = pts == null ? null : Geo.copy(pts); d.tp = tp == null ? null : Geo.copy(tp); d.wear = wear; return d; }
  }
  public static final class Beam { public double[] a, b; public double t; public int w; public double wear; public boolean dead; public Beam copy() { Beam r = new Beam(); r.a = a.clone(); r.b = b.clone(); r.t = t; r.w = w; r.wear = wear; return r; } }
  /** a wooden wall (a partition): crew cannot walk through it (a beam they can: the hull has depth, they pass between the posts) */
  public static final class Wall { public double[] a, b; public double t; public int w; public double wear; public static final double DOOR_H = 58;
    /** doorways: {t0, t1} as fractions of the wall from a to b; the crew walk through them */
    public final ArrayList<double[]> doors = new ArrayList<>();
    public Wall copy() { Wall r = new Wall(); r.a = a.clone(); r.b = b.clone(); r.t = t; r.w = w; r.wear = wear; for (double[] e : doors) r.doors.add(e.clone()); return r; }
    /** the stretches of solid wall as {u0, u1} fractions (the doorways left out) */
    public ArrayList<double[]> solid() { ArrayList<double[]> r = new ArrayList<>(); ArrayList<double[]> ds = new ArrayList<>(doors); ds.sort((p, q) -> Double.compare(p[0], q[0])); double at = 0; for (double[] e : ds) { if (e[0] > at + 1e-6) r.add(new double[] { at, e[0] }); at = Math.max(at, e[1]); } if (at < 1 - 1e-6) r.add(new double[] { at, 1 }); return r; }
    public double len() { return Math.hypot(b[0] - a[0], b[1] - a[1]); }
    public Beam asBeam() { Beam r = new Beam(); r.a = a.clone(); r.b = b.clone(); r.t = t; r.w = w; return r; } }
  /** a two-tier bunk bed standing on a floor: (x, y) is the middle of its feet; two crew sleep in it */
  public static final class Bed { public static final String[] LOOK_NAMES = { "Plain linen", "Red wool", "Blue knit", "Green twill", "Red plaid", "Dark plaid", "Brown canvas", "Cream knit" }; public double x, y; public int look; public boolean flip, hammock;      // hammock: one sailor, slung above the floor (smaller than a four-tier bunk)
    public double w() { return hammock ? Nav.HAM_W : Nav.BED_W; } public double h() { return hammock ? Nav.HAM_H : Nav.BED_H; } public int cap() { return hammock ? 1 : Nav.BUNKS; } }
  /** a stair: bottom end (x0, y0) on a floor, top end (x1, y1) on the floor above (or the weather deck) */
  public static final class Stair { public double x0, y0, x1, y1; public int w, kind; /* 0..6, see GfxInside.STAIR_KINDS */ public double len() { return Math.hypot(x1 - x0, y1 - y0); } }
  public static final class Rope { public double[] a, b; public String t; public double w = Double.NaN, tn, gr; public int gc, cn = 1, fe; public boolean ts; }
  /** an anchor hung at the hawse: where it stows on the hull (x, y) and which pattern (Anchors.ALL) */
  public static final class Anch { public double x, y, size = 1; public int type; }
  /** a boom or a boat of the ship's sea gear: (x, y) is where its foot stands (the deck top), type = a row of Smiths.SEA. A crane swings a boat out over the side and hoists loads; a boat is stowed on deck by the crane (see Salvage) */
  public static final class Gear { public double x, y; public int type; }
  /** a ship's bell: (x, y) is the middle of the bell's body, type = a piece of Smiths.BELLS. Where it may hang: Interior.bellWhy */
  public static final class Bell { public double x, y; public int type; }
  public static final class Win { public double x, y, w, h, s; public boolean fl; public int d = Integer.MIN_VALUE; public double a; }
  /** the index of the biggest hull block (the main hull) */
  public static int biggestBlock(java.util.List<Block> bl) { int bi = -1; double ba = -1; for (int i = 0; i < bl.size(); i++) if (bl.get(i).pts != null) { double a = Math.abs(Geo.polyArea(bl.get(i).pts)); if (a > ba) { ba = a; bi = i; } } return bi; }
  /** the hull pieces a paint block is clipped to: all of them, or the one it belongs to */
  public static java.util.List<double[][]> hullFor(Paint p, java.util.List<double[][]> all, java.util.List<Block> blocks) { return p.hb >= 0 && p.hb < blocks.size() && blocks.get(p.hb).pts != null ? java.util.Collections.singletonList(blocks.get(p.hb).pts) : all; }
  public static final class Paint { public boolean free, ins; /** the one hull block a waterline paint belongs to (-1 = all) */ public int hb = -1; public double[][] pts; public String mat = "oak"; public int tex = -1; public double[] tint; public int z = 1; public int d = Integer.MIN_VALUE; public boolean wl; public int fb = -1, fs = -1; public double fo, fh; }
  public static final int STRIP_MAX = 300;
  /** paint that follows a side band: from the band's edge (plus a gap) up or down to the hull edge, or for a set thickness; the shape is made again from the band, so it bends with it */
  static void followBands(Design d) {
    boolean any = false; for (Paint p : d.paint) if (p.fb >= 0 && p.fb < d.bands.size()) any = true; if (!any) return;
    java.util.List<Bands.Poly> polys = Bands.polys(d.blocks, d.bands);
    for (Paint p : d.paint) {
      if (p.fb < 0 || p.fb >= d.bands.size()) continue; Band bd = d.bands.get(p.fb); double lo = 1e18, hi = -1e18;
      for (Bands.Poly q : polys) if (q.bi == p.fb) for (double[] v : q.pts) { lo = Math.min(lo, v[0]); hi = Math.max(hi, v[0]); }
      if (lo >= hi) continue; int n = (int) Math.max(2, Math.min(80, Math.ceil((hi - lo) / 8)));
      double[][] P = new double[2 * (n + 1)][];
      for (int i = 0; i <= n; i++) { double x = lo + (hi - lo) * i / n, e = Bands.yAt(bd, x) + p.fs * (Bands.tAt(bd, x) / 2 + p.fo); P[i] = new double[] { x, e }; P[2 * n + 1 - i] = new double[] { x, p.fh > 0 ? e + p.fs * p.fh : p.fs < 0 ? -4000 : 4000 }; }
      p.pts = P;
    }
  }
  /** the window strips: rows of windows along a line (or bent line) that may be angled; each window sits on the line and, if the strip turns, tilts with it. Windows whose middle is not on the hull are left out. */
  static void stripWindows(Design d, JsonValue j) {
    int total = 0;
    for (JsonValue c : list(j, "wstrips")) {
      double[][] P = pts(c.get("pts")); if (P == null || P.length < 2) continue;
      double w = Math.max(2, num(c, "w", 14)), h = Math.max(2, num(c, "h", 18)), gap = Math.max(0, num(c, "gap", 4)); int sty = (int) num(c, "s", 0); boolean fl = bool(c, "fl"), turn = !has(c, "turn") || bool(c, "turn"); int dd = has(c, "d") ? (int) num(c, "d") : Integer.MIN_VALUE;
      double[] seg = new double[P.length - 1]; double len = 0; for (int i = 0; i + 1 < P.length; i++) { seg[i] = Math.hypot(P[i + 1][0] - P[i][0], P[i + 1][1] - P[i][1]); len += seg[i]; }
      if (len < w) continue; int n = Math.min(STRIP_MAX, (int) Math.floor((len + gap) / (w + gap) + 1e-9)); if (n < 1) continue;
      double span = n * w + (n - 1) * gap, off = (len - span) / 2 + w / 2, pitch = w + gap;
      for (int k = 0; k < n && total < 2 * STRIP_MAX; k++) {
        double s = off + k * pitch, run = 0; int i = 0; while (i < seg.length - 1 && run + seg[i] < s) { run += seg[i]; i++; }
        double t = seg[i] <= 0 ? 0 : Math.max(0, Math.min(1, (s - run) / seg[i])), x = P[i][0] + (P[i + 1][0] - P[i][0]) * t, y = P[i][1] + (P[i + 1][1] - P[i][1]) * t;
        boolean on = false; for (Block b : d.blocks) if (Geo.pointInPolyAny(b.pts, x, y)) { on = true; break; } if (!on) continue;
        double ang = Math.toDegrees(Math.atan2(P[i + 1][1] - P[i][1], P[i + 1][0] - P[i][0])); if (ang > 90) ang -= 180; if (ang <= -90) ang += 180;
        Win wn = new Win(); wn.x = x; wn.y = y; wn.w = w; wn.h = h; wn.s = sty; wn.fl = fl; wn.d = dd; wn.a = turn ? ang : 0; d.windows.add(wn); total++;
      }
    }
  }
  /** a named area of the interior (kitchen, dining room...) for the rooms that later features will use */
  public static final class Room {
    public double x0, y0, x1, y1; public String type = "other", paper = "none", skirt = "none"; public double[][] pts;
    public void box() { x0 = y0 = 1e18; x1 = y1 = -1e18; for (double[] p : pts) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); y0 = Math.min(y0, p[1]); y1 = Math.max(y1, p[1]); } }
    public boolean contains(double x, double y) { if (x < x0 || x > x1 || y < y0 || y > y1) return false; boolean in = false; for (int i = 0, k = pts.length - 1; i < pts.length; k = i++) if ((pts[i][1] > y) != (pts[k][1] > y) && x < (pts[k][0] - pts[i][0]) * (y - pts[i][1]) / (pts[k][1] - pts[i][1]) + pts[i][0]) in = !in; return in; }
    public Room copy() { Room r = new Room(); r.type = type; r.paper = paper; r.skirt = skirt; r.pts = new double[pts.length][]; for (int i = 0; i < pts.length; i++) r.pts[i] = pts[i].clone(); r.box(); return r; }
  }
  /** room zones: {id, name, required ("1"/"0")}. The hold stores (magazines, lockers...) are batteries instead: STORE_TYPES */
  public static final String[][] ROOM_TYPES = {
    { "gundeck", "Gun deck", "0" }, { "galley", "Galley (cook room)", "1" }, { "manger", "Manger", "0" }, { "wardroom", "Wardroom", "0" }, { "captain", "Captain's quarters (great cabin)", "1" },
    { "gallery", "Quarter gallery", "0" }, { "cockpit", "Cockpit (surgeon's theatre)", "0" }, { "surgeon", "Surgeon's cabin / dispensary", "0" }, { "purser", "Purser's / steward's room", "0" }, { "bread", "Bread room", "0" },
    { "boatswain", "Boatswain's store", "0" }, { "carpenter", "Carpenter's store", "0" }, { "hold", "Hold", "1" }, { "ballast", "Ballast (stone bed)", "1" }, { "bilge", "Bilge / well (pumps)", "1" },
    { "lightroom", "Magazine light-room (lamp passage)", "0" }, { "cartography", "Cartography room", "0" }, { "quartermaster", "Quartermaster's room", "0" }, { "dining", "Dining room", "0" }, { "quarters", "Crew quarters", "0" }, { "other", "Other room", "0" } };
  /** what a battery (an ammunition space in the hold) is: {id, name, required} */
  public static final String[][] STORE_TYPES = { { "magazine", "Grand magazine (copper-lined)", "1" }, { "hanging", "Hanging magazine", "0" }, { "filling", "Filling room", "0" }, { "shot", "Shot locker", "0" }, { "spirit", "Spirit room / provisions", "0" } };
  public static String roomName(String type) { for (String[] t : ROOM_TYPES) if (t[0].equals(type)) return t[1]; return "Room"; }
  /** a piece of furniture: type id, position (bottom centre; a hanging piece: top centre), mirrored */
  public static final class Furn { public String t = ""; public double x, y; public boolean flip; /** which look (wood and cloth) it is drawn in: 0 = the default art, 1..LOOKS-1 = the extra looks (OBJ_ART Furn_<id>__<look>) */ public int look; public static final int LOOKS = 6; public static final String[] LOOK_NAMES = { "Default", "Pine and oak", "Dark walnut", "Mahogany", "Old weathered", "Elm and teak" }; public Furn copy() { Furn f = new Furn(); f.t = t; f.x = x; f.y = y; f.flip = flip; f.look = look; return f; } }
  /** a door in the hull's side: the only way through the hull edge besides the hatch stairs; (x, y) = the edge at the floor, face = +1 opens to the right, -1 to the left */
  /** a doorway for crew from this layer into the next one across the beam: w = its width in metres (a man needs Lanes.LANE_M), to = the layer index it opens into */
  public static final class LDoor { public double x, y, w = 0.9; public int to = -1, kind; public static final double H = 46; public int lanes() { return (int) Math.floor(w / Lanes.LANE_M + 1e-9); } }
  public static final class HDoor { public double x, y; public int face = 1; public static final double H = 46; }
  public static final class Batt { public double x0, y0, x1, y1; public String kind = ""; }

  public final ArrayList<Block> blocks = new ArrayList<>();
  public final ArrayList<Band> bands = new ArrayList<>();
  public final ArrayList<Mount> mounts = new ArrayList<>();
  public final ArrayList<Deck> decks = new ArrayList<>();
  public final ArrayList<Beam> beams = new ArrayList<>();
  public final ArrayList<Wall> walls = new ArrayList<>();
  public final ArrayList<Bed> beds = new ArrayList<>();
  public final ArrayList<Stair> stairs = new ArrayList<>();
  public final ArrayList<HDoor> hdoors = new ArrayList<>(); public final ArrayList<LDoor> ldoors = new ArrayList<>();
  public final ArrayList<Room> rooms = new ArrayList<>();
  public final ArrayList<Furn> furn = new ArrayList<>();
  public int crew = -1;                   // crew limit chosen in the yard (-1 = every bunk is used)
  public final ArrayList<Mast> masts = new ArrayList<>();
  public final ArrayList<Rope> ropes = new ArrayList<>();
  public final ArrayList<Win> windows = new ArrayList<>();
  public final ArrayList<Anch> anchors = new ArrayList<>();
  public final ArrayList<Bell> bells = new ArrayList<>();
  /** bitts / cleats where the furling lines of the sails are belayed (ship-local x, y), each on the hull or a spar */
  public final ArrayList<double[]> belays = new ArrayList<>();
  /** a fort on an island: the body does not float or move, and its garrison (crew) is not a ship's crew */
  public boolean fort, voodoo; public ArrayList<Gear> cranes = new ArrayList<>(), boats = new ArrayList<>(); public int garrison; /** a fort's smoothed ground height above the sea at x (the ground shader mixes its layers by it) */ public java.util.function.DoubleUnaryOperator groundShade;
  public final ArrayList<Paint> paint = new ArrayList<>();
  public final ArrayList<Batt> batts = new ArrayList<>();
  public final ArrayList<Body.RailRt> rails = new ArrayList<>();      // the balustrades the game builds (railsBuild), decoration only
  public double thick = 1;                // planking thickness (0.5 .. 2.5)
  public static final double WALL_PX = 4.5;     // the solid wood wall of the hull is thin by default (px at hull thickness x1.0); thicker by the slider or by brushing an area
  /** brushed thick areas of the wall: {x, y, radius, multiplier} */
  public ArrayList<double[]> wpatch = new ArrayList<>();
  public double wallShape = 0.3;          // the solid wood edge of the hull in the cutaway: 0 = even thickness, 1 = three times as thick at the keel as at the top
  public boolean idzRun;                  // a live copy of the interior at sea
  public boolean broken;                  // exported flag: the hull pieces do not touch
  public JsonValue raw;                   // the untouched JSON
  public Variants.Roll roll;              // an enemy: what it was rolled (Variants.dress)

  /** is this point inside the hull's outline */
  public boolean inHull(double x, double y) { for (Block bl : blocks) if (Geo.pointInPolyAny(bl.pts, x, y)) return true; return false; }
  /** the hull door a body at this point (mid-height) can pass: it lies in the door's height band on the door's outward side */
  public boolean doorOpen(double px, double py) { for (HDoor k : hdoors) if (py > k.y - HDoor.H - 4 && py < k.y + 2 && (px - k.x) * k.face > -8 && (px - k.x) * k.face < 500) return true; return false; }
  public double hullThick() { return thick >= 0.5 && thick <= 2.5 ? thick : 1; }

  /** the two purple markers of the shipyard: where the bow and the stern are (null = not set: the bow is to the right) */
  public double[] bow, stern;
  /** hull cross-sections seen end-on (bow / stern views): {hb, y} points top to bottom, hb = half-beam; [bow,stern][right,left]; null = the default shape */
  /** paint on the bow / stern faces: {end 0 bow 1 stern, z0, z1, y0, y1} with the material and tint */
  public static final class EPaint { public int e; public double x0, x1, y0, y1; public String mat = "oak"; public double[] tint; }
  /** extra empty-hull slices: {y, outline {x, half-breadth}} (the plan views) */
  public static final class HSlice { public double y; public double[][] plan; }
  public final ArrayList<HSlice> hullSlices = new ArrayList<>();
  /** the cuts (body plan): { x, castle(0/1), y0, hw0, y1, hw1, ... } sorted by x. When there are two or more they decide the beam at every point of the side view (and so the light on the hull) */
  public final List<double[]> stations = new ArrayList<>();
  public final ArrayList<EPaint> endPaint = new ArrayList<>();
  public double[][][][] sect = new double[2][2][][];
  /** +1 if the bow lies to the right of the stern in the design, -1 if to the left */
  /** how the beam narrows toward the ends (the lofted hull): bow tip, stern tip, how long the fine ends are */
  public double bowTip = 0.12, sternTip = 0.85, fine = 0.32;
  private double[] hbox;
  /** {x0, x1, y0, y1} of the hull blocks (structures left out) */
  public double[] hullBoxNS() {
    if (hbox != null) return hbox; double x0 = 1e18, x1 = -1e18, y0 = 1e18, y1 = -1e18;
    for (Block b : blocks) if (!b.st && b.pts != null) for (double[] p : b.pts) { x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]); y0 = Math.min(y0, p[1]); y1 = Math.max(y1, p[1]); }
    return hbox = x1 > x0 ? new double[] { x0, x1, y0, y1 } : null;
  }
  /** half the beam of one end (0 bow, 1 stern) at height y: the stored cross-section, or the default (widest a third of the way down, the upper works falling inward) */
  public double endHalf(int e, double y) {
    double[][] pr = sect[e][0]; double[] bx = hullBoxNS(); if (bx == null) return 0;
    if (pr == null || pr.length < 2) { int N = 6; pr = new double[N + 1][]; for (int i = 0; i <= N; i++) { double u = (double) i / N, yy = bx[2] + (bx[3] - bx[2]) * u, f = u < 0.3 ? 0.8 + 0.2 * (u / 0.3) : 1 - 0.65 * Math.pow((u - 0.3) / 0.7, 2); pr[i] = new double[] { (bx[1] - bx[0]) * 0.09 * f, yy }; } }
    if (y <= pr[0][1]) return pr[0][0];
    for (int i = 1; i < pr.length; i++) if (y <= pr[i][1]) { double[] a = pr[i - 1], b = pr[i]; return b[1] > a[1] ? a[0] + (b[0] - a[0]) * (y - a[1]) / (b[1] - a[1]) : b[0]; }
    return pr[pr.length - 1][0];
  }
  /** the beam at a station as a fraction of the widest: sb = distance from the bow end, 0..1 of the length */
  public double taperAt(double sb) {
    double a = Math.max(0, Math.min(1, sb / Math.max(0.05, fine))), b = Math.max(0, Math.min(1, (1 - sb) / (Math.max(0.05, fine) * 0.8)));
    return (bowTip + (1 - bowTip) * a * a * (3 - 2 * a)) * (sternTip + (1 - sternTip) * b * b * (3 - 2 * b));
  }
  private double baseHalf(double x, double y) {
    double[] bx = hullBoxNS(); if (bx == null) return 0; double len = bx[1] - bx[0], hbMid = Math.max(6, Math.max(endHalf(0, y), endHalf(1, y)));
    double sb = fwdSign() > 0 ? (bx[1] - x) / len : (x - bx[0]) / len; return hbMid * taperAt(Math.max(0, Math.min(1, sb)));
  }
  private static double planHalf(double[][] pl, double x) {
    if (pl == null || pl.length < 2) return -1; if (x < pl[0][0] || x > pl[pl.length - 1][0]) return 0;
    for (int i = 1; i < pl.length; i++) if (x <= pl[i][0]) { double[] a = pl[i - 1], b = pl[i]; return b[0] > a[0] ? a[1] + (b[1] - a[1]) * (x - a[0]) / (b[0] - a[0]) : b[1]; } return pl[pl.length - 1][1];
  }
  /** half the beam of the hull at this point of the side view: the lofted default, corrected by the plan of each hull slice you drew (blended between the slices) */
  public double breadth(double x, double y) {
    if (stations.size() >= 2) return cp.yard.Stations.halfAt(stations, x, y);
    double base = baseHalf(x, y); if (hullSlices.isEmpty()) return base;
    HSlice lo = null, hi = null; double rl = 1, rh = 1;
    for (HSlice h : hullSlices) { if (h.plan == null || h.plan.length < 2) continue; double bh = baseHalf(x, h.y), ph = planHalf(h.plan, x), r = bh > 0.5 && ph >= 0 ? ph / bh : 1;
      if (h.y <= y && (lo == null || h.y > lo.y)) { lo = h; rl = r; } if (h.y >= y && (hi == null || h.y < hi.y)) { hi = h; rh = r; } }
    double r = lo == null && hi == null ? 1 : lo == null ? rh : hi == null ? rl : hi.y - lo.y < 1e-6 ? rl : rl + (rh - rl) * (y - lo.y) / (hi.y - lo.y);
    return base * Math.max(0, r);
  }
  /** a number that changes when the hull's shape changes (what the light map depends on) */
  /** the sun for the hull shading: compass angle of the light on the side view (deg), height above the horizon (deg), and how strong the shading is (1 = normal) */
  public double lightAz = 9, lightEl = 51, lightStr = 1;
  public long hullSig() {
    long k = 1469598103934665603L; for (Block b : blocks) if (!b.st && b.pts != null) for (double[] p : b.pts) { k = (k ^ Double.doubleToLongBits(p[0])) * 1099511628211L; k = (k ^ Double.doubleToLongBits(p[1])) * 1099511628211L; }
    for (int e = 0; e < 2; e++) if (sect[e][0] != null) for (double[] p : sect[e][0]) { k = (k ^ Double.doubleToLongBits(p[0])) * 1099511628211L; k = (k ^ Double.doubleToLongBits(p[1])) * 1099511628211L; }
    for (HSlice h : hullSlices) { k = (k ^ Double.doubleToLongBits(h.y)) * 1099511628211L; if (h.plan != null) for (double[] p : h.plan) { k = (k ^ Double.doubleToLongBits(p[0])) * 1099511628211L; k = (k ^ Double.doubleToLongBits(p[1])) * 1099511628211L; } }
    for (double[] st : stations) for (double v : st) k = (k ^ Double.doubleToLongBits(v)) * 1099511628211L;
    k = (k ^ Double.doubleToLongBits(lightAz + 3 * lightEl + 11 * lightStr)) * 1099511628211L;
    k = (k ^ Double.doubleToLongBits(bowTip + 7 * sternTip + 13 * fine + fwdSign())) * 1099511628211L; return k;
  }
  public int fwdSign() { return bow != null && stern != null && bow[0] < stern[0] ? -1 : 1; }
  public static Design from(JsonValue j) {
    Design d = new Design(); d.raw = j; d.voodoo = j.getBoolean("voodoo", false) || j.getString("name", "").toLowerCase().matches(".*vo+do+.*"); double[] bw = arr(j.get("bow")), st = arr(j.get("stern")); if (bw != null && bw.length >= 2) d.bow = bw; if (st != null && st.length >= 2) d.stern = st;
    for (JsonValue c : list(j, "stations")) { JsonValue pr = c.get("prof"); if (pr == null || pr.size < 2) continue; double[] a = new double[2 + 2 * pr.size]; a[0] = num(c, "x"); a[1] = c.getBoolean("castle", false) ? 1 : 0; int n = 0; for (JsonValue q = pr.child; q != null; q = q.next, n++) { a[2 + 2 * n] = q.getDouble(0); a[3 + 2 * n] = q.getDouble(1); } d.stations.add(a); }
    d.stations.sort((u, v) -> Double.compare(u[0], v[0]));
    for (JsonValue c : list(j, "hullSlices")) { HSlice k = new HSlice(); k.y = num(c, "y"); if (c.has("plan")) k.plan = pts(c.get("plan")); d.hullSlices.add(k); }
    for (JsonValue c : list(j, "endPaint")) { EPaint k = new EPaint(); k.e = (int) num(c, "e"); k.x0 = num(c, "x0"); k.x1 = num(c, "x1"); k.y0 = num(c, "y0"); k.y1 = num(c, "y1"); k.mat = str(c, "mat", "oak"); k.tint = arr(c.get("tint")); d.endPaint.add(k); }
    if (j.has("lightAz")) d.lightAz = num(j, "lightAz"); if (j.has("lightEl")) d.lightEl = num(j, "lightEl"); if (j.has("lightStr")) d.lightStr = num(j, "lightStr");
    { JsonValue sc = j.get("sect"); if (sc != null) { if (sc.has("bowTip")) d.bowTip = num(sc, "bowTip"); if (sc.has("sternTip")) d.sternTip = num(sc, "sternTip"); if (sc.has("fine")) d.fine = num(sc, "fine"); String[] ks = { "bow", "stern" }; for (int e = 0; e < 2; e++) { JsonValue r = sc.get(ks[e]), l = sc.get(ks[e] + "L"); if (r != null && r.size >= 2) d.sect[e][0] = pts(r); d.sect[e][1] = l != null && l.size >= 2 ? pts(l) : d.sect[e][0]; } } }
    for (JsonValue c : list(j, "blocks")) d.blocks.add(Block.from(c));
    for (JsonValue c : list(j, "bands")) d.bands.add(Band.from(c));
    for (int bi = 0; bi < d.bands.size(); bi++) { Band cb = d.bands.get(bi); if (cb.par >= 0 && cb.par < bi) { Band p = d.bands.get(cb.par); cb.parent = p; if (!cb.hasX() && p.hasX()) { cb.x0 = p.x0; cb.x1 = p.x1; } if (!def(cb.ea) && def(p.ea)) cb.ea = p.ea; if (!def(cb.eb) && def(p.eb)) cb.eb = p.eb; cb.wrap = p.wrap; } }
    for (JsonValue c : list(j, "mounts")) { Mount m = new Mount(); m.dir = num(c, "dir", 1) < 0 ? -1 : 1; m.z = num(c, "z", 0); m.x = num(c, "x"); m.y = num(c, "y"); m.type = (int) num(c, "type"); if (m.type == Data.OLD_BASILISK) m.type = Data.POCKET_PISTOL; if (m.type < 0 || m.type >= Data.CANNONS.length || Data.CANNONS[m.type] == null) continue; if (has(c, "band")) m.band = (int) num(c, "band"); if (c.has("tilt")) m.tilt = c.getBoolean("tilt"); if (c.has("rope")) m.rope = c.getDouble("rope"); if (c.has("ties")) m.ties = c.getInt("ties"); if (c.has("free")) m.free = c.getBoolean("free"); if (c.has("ch")) m.ch = c.getInt("ch"); if (c.has("rail")) m.rail = c.getInt("rail"); d.mounts.add(m); }
    for (int bi = 0; bi < d.bands.size(); bi++) { double[] xs = new double[d.mounts.size()]; int n = 0; for (Mount m : d.mounts) if (m.band == bi) xs[n++] = m.x; if (n >= 2) { xs = java.util.Arrays.copyOf(xs, n); java.util.Arrays.sort(xs); d.bands.get(bi).gx = xs; } }
    for (JsonValue c : list(j, "decks")) { Deck k = new Deck(); k.x0 = num(c, "x0"); k.x1 = num(c, "x1"); k.y = num(c, "y"); k.t = num(c, "t"); k.w = (int) num(c, "w"); k.full = bool(c, "full"); k.pts = pts(c.get("pts")); k.tp = pts(c.get("tp")); if (c.has("plan")) k.plan = pts(c.get("plan")); k.wear = num(c, "wear", 0); d.decks.add(k); }
    for (JsonValue c : list(j, "beams")) { Beam k = new Beam(); k.a = arr(c.get("a")); k.b = arr(c.get("b")); k.t = num(c, "t"); k.w = (int) num(c, "w"); k.wear = num(c, "wear", 0); d.beams.add(k); }
    for (JsonValue c : list(j, "walls")) { Wall k = new Wall(); k.a = arr(c.get("a")); k.b = arr(c.get("b")); k.t = num(c, "t"); k.w = (int) num(c, "w"); k.wear = num(c, "wear", 0); JsonValue dj = c.get("doors"); if (dj != null) for (JsonValue e : dj) { double[] q = arr(e); if (q != null && q.length >= 2) k.doors.add(new double[] { q[0], q[1] }); } d.walls.add(k); }
    for (JsonValue c : list(j, "beds")) { Bed k = new Bed(); k.x = num(c, "x"); k.y = num(c, "y"); k.flip = bool(c, "flip"); k.hammock = bool(c, "hammock"); k.look = Math.max(0, Math.min(Bed.LOOK_NAMES.length - 1, (int) num(c, "look"))); d.beds.add(k); }
    for (JsonValue c : list(j, "stairs")) { Stair k = new Stair(); k.x0 = num(c, "x0"); k.y0 = num(c, "y0"); k.x1 = num(c, "x1"); k.y1 = num(c, "y1"); k.w = (int) num(c, "w", 0); k.kind = (int) num(c, "kind", 0); d.stairs.add(k); }
    for (JsonValue c : list(j, "ldoors")) { LDoor k = new LDoor(); k.x = num(c, "x"); k.y = num(c, "y"); k.w = num(c, "w", 0.9); k.to = (int) num(c, "to", -1); k.kind = (int) num(c, "kind", 0); d.ldoors.add(k); }
    for (JsonValue c : list(j, "hdoors")) { HDoor k = new HDoor(); k.x = num(c, "x"); k.y = num(c, "y"); k.face = num(c, "face", 1) < 0 ? -1 : 1; d.hdoors.add(k); }
    for (JsonValue c : list(j, "furn")) { Furn f = new Furn(); f.t = str(c, "t", ""); f.x = num(c, "x"); f.y = num(c, "y"); f.flip = bool(c, "flip"); f.look = Math.max(0, Math.min(Furn.LOOKS - 1, (int) num(c, "look"))); if (Furniture.of(f.t) != null) d.furn.add(f); }
    for (JsonValue c : list(j, "rooms")) { Room k = new Room(); k.type = str(c, "type", "other"); k.paper = str(c, "paper", "none"); k.skirt = str(c, "skirt", "none"); k.pts = c.has("pts") ? pts(c.get("pts")) : new double[][] { { num(c, "x0"), num(c, "y0") }, { num(c, "x1"), num(c, "y0") }, { num(c, "x1"), num(c, "y1") }, { num(c, "x0"), num(c, "y1") } }; if (k.pts == null || k.pts.length < 3) continue; k.box(); d.rooms.add(k); }
    d.crew = (int) num(j, "crew", -1);
    for (JsonValue c : list(j, "masts")) d.masts.add(Mast.from(c));
    for (JsonValue c : list(j, "ropes")) { Rope r = new Rope(); r.a = arr(c.get("a")); r.b = arr(c.get("b")); r.t = str(c, "t", null); r.w = num(c, "w"); r.ts = bool(c, "ts"); r.gc = (int) num(c, "gc", 0); r.gr = num(c, "gr", 0); r.cn = Math.max(1, Math.min(4, (int) num(c, "cn", 1))); r.fe = Math.max(0, Math.min(7, (int) num(c, "fe", 0))); r.tn = num(c, "tn", 0); d.ropes.add(r); }
    for (JsonValue c : list(j, "anchors")) { Anch a = new Anch(); a.x = num(c, "x"); a.y = num(c, "y"); a.type = Math.max(0, Math.min(Anchors.ALL.length - 1, (int) num(c, "type", 1))); a.size = Anchors.clampSize(num(c, "size", 1)); d.anchors.add(a); }
    for (JsonValue c : list(j, "cranes")) { Gear g = new Gear(); g.x = num(c, "x"); g.y = num(c, "y"); g.type = Math.max(0, Math.min(2, (int) num(c, "type", 0))); d.cranes.add(g); }
    for (JsonValue c : list(j, "boats")) { Gear g = new Gear(); g.x = num(c, "x"); g.y = num(c, "y"); g.type = Math.max(3, Math.min(Smiths.SEA.length - 1, (int) num(c, "type", 3))); d.boats.add(g); }
    for (JsonValue c : list(j, "belays")) d.belays.add(new double[] { num(c, "x"), num(c, "y") });
    for (JsonValue c : list(j, "bells")) { Bell b = new Bell(); b.x = num(c, "x"); b.y = num(c, "y"); b.type = Math.max(0, Math.min(Smiths.BELLS.length - 1, (int) num(c, "type", 1))); d.bells.add(b); }
    for (JsonValue c : list(j, "windows")) { Win w = new Win(); w.x = num(c, "x"); w.y = num(c, "y"); w.w = num(c, "w"); w.h = num(c, "h"); w.s = num(c, "s", 0); w.fl = bool(c, "fl"); if (has(c, "d")) w.d = (int) num(c, "d"); w.a = num(c, "a", 0); d.windows.add(w); }
    stripWindows(d, j);
    for (JsonValue c : list(j, "paint")) { Paint p = new Paint(); p.free = bool(c, "free"); p.ins = bool(c, "ins"); p.wl = bool(c, "wl"); p.hb = has(c, "hb") ? (int) num(c, "hb") : -1; p.fb = has(c, "fb") ? (int) num(c, "fb") : -1; p.fs = num(c, "fs", -1) > 0 ? 1 : -1; p.fo = num(c, "fo", 0); p.fh = Math.max(0, num(c, "fh", 0)); p.pts = pts(c.get("pts")); if (p.pts == null && p.fb >= 0) p.pts = new double[][] { { 0, 0 }, { 1, 0 }, { 1, 1 } }; p.mat = str(c, "mat", "oak"); p.tex = has(c, "tex") ? (int) num(c, "tex") : -1; p.tint = arr(c.get("tint")); p.z = has(c, "z") && num(c, "z") == 0 ? 0 : 1; if (has(c, "d")) p.d = (int) num(c, "d"); d.paint.add(p); }
    for (Paint p : d.paint) if (p.wl && p.hb < 0) p.hb = biggestBlock(d.blocks);              // an old waterline paint belongs to the main hull, not to the rudder or the other pieces
    { double hx0 = 1e9, hx1 = -1e9, hy1 = -1e9; for (Block bk : d.blocks) if (bk.pts != null) for (double[] q : bk.pts) { hx0 = Math.min(hx0, q[0]); hx1 = Math.max(hx1, q[0]); hy1 = Math.max(hy1, q[1]); }
      if (hx0 < hx1) for (Paint p : d.paint) if (p.wl && p.pts != null && p.pts.length > 2) { double mn = 1e9, mx = -1e9, my = -1e9; for (double[] q : p.pts) { mn = Math.min(mn, q[0]); mx = Math.max(mx, q[0]); my = Math.max(my, q[1]); }
        for (double[] q : p.pts) { if (q[0] <= mn + 0.5) q[0] = Math.min(q[0], hx0 - 60); if (q[0] >= mx - 0.5) q[0] = Math.max(q[0], hx1 + 60); if (q[1] >= my - 0.5) q[1] = Math.max(q[1], hy1 + 60); } } }       // the waterline (underwater) paint always runs out past the ends and the keel of the hull; the hull clips it, so no strip of bare planks is left at the stern or the bow
    followBands(d);
    for (JsonValue c : list(j, "batts")) { Batt b = new Batt(); b.x0 = num(c, "x0"); b.y0 = num(c, "y0"); b.x1 = num(c, "x1"); b.y1 = num(c, "y1"); b.kind = str(c, "kind", ""); d.batts.add(b); }
    for (JsonValue c : list(j, "railsBuilt")) {
      Body.RailRt r = new Body.RailRt(); r.h = num(c, "h", 14); if (has(c, "d")) r.d = (int) num(c, "d"); String col = str(c, "col", "#a0703c"); r.rgb = new double[] { Integer.parseInt(col.substring(1, 3), 16), Integer.parseInt(col.substring(3, 5), 16), Integer.parseInt(col.substring(5, 7), 16) };
      for (JsonValue q : list(c, "pillars")) { Body.PillarRt p = new Body.PillarRt(); p.j = (int) num(q, "j", 0); p.x = num(q, "x"); p.y = num(q, "y"); p.h = num(q, "h"); p.end = bool(q, "end"); if (has(q, "link")) p.link = new double[] { num(q.get("link"), "x"), num(q.get("link"), "y"), num(q.get("link"), "h") }; r.pillars.add(p); }
      d.rails.add(r);
    }
    d.thick = num(j, "thick", 1); d.wallShape = Math.max(0, Math.min(1, num(j, "wallShape", 0.3))); for (JsonValue c : list(j, "wpatch")) { double[] q = c.asDoubleArray(); if (q.length >= 4) d.wpatch.add(q); } d.broken = bool(j, "_broken"); d.fort = bool(j, "fort"); d.garrison = (int) num(j, "garrison", 0);
    d.prepareWalls();
    return d;
  }
  /** tell every hull piece how thick its solid wood wall is and which of its edges are skin (not joined to another piece, not opened): decks, floors and furniture stay inside it */
  public void prepareWalls() {
    for (int bi = 0; bi < blocks.size(); bi++) { Block b = blocks.get(bi); int n = b.pts == null ? 0 : b.pts.length; if (n < 3) continue;
      double y0 = 1e9, y1 = -1e9, ar = 0; for (int i = 0; i < n; i++) { y0 = Math.min(y0, b.pts[i][1]); y1 = Math.max(y1, b.pts[i][1]); double[] q = b.pts[(i + 1) % n]; ar += b.pts[i][0] * q[1] - q[0] * b.pts[i][1]; }
      b.wt = WALL_PX * hullThick(); b.ws = wallShape; b.patches = wpatch; b.wy0 = y0; b.whh = Math.max(1, y1 - y0); b.tcap = 0.2 * Math.sqrt(Math.abs(ar) / 2); b.skin = new boolean[n];
      for (int i = 0; i < n; i++) { double[] a = b.pts[i], e = b.pts[(i + 1) % n]; double l = Math.hypot(e[0] - a[0], e[1] - a[1]); if (l < 0.5) continue; boolean op = false; if (b.open != null) for (double[] o : b.open) if ((int) o[0] == i && o[1] <= 0.02 && o[2] >= 0.98) op = true; if (op) continue;
        double[] nw = b.inward(i); double mx = (a[0] + e[0]) / 2 - nw[0] * 1.5, my = (a[1] + e[1]) / 2 - nw[1] * 1.5; boolean sh = false; for (int k = 0; k < blocks.size() && !sh; k++) if (k != bi && blocks.get(k).pts != null && Geo.pointInPolyAny(blocks.get(k).pts, mx, my)) sh = true; b.skin[i] = !sh; } }
  }
  /** the gun ports cut through the wall: {x0, y0, x1, y1} around every side gun (the barrel and the carriage need the opening) */
  public ArrayList<double[]> ports() { ArrayList<double[]> r = new ArrayList<>(); for (Mount m : mounts) { if (m.band == NOBAND) continue; double h = 26; try { h = Math.max(20, Data.CANNONS[m.type].wid + 8); } catch (RuntimeException e) { } r.add(new double[] { m.x - 70, m.y - h / 2, m.x + 70, m.y + h / 2 }); } return r; }
  /** is this point free space: inside the hull and not inside the solid wall */
  public boolean inFree(double x, double y) {
    for (double[] p : ports()) if (x >= p[0] && x <= p[2] && y >= p[1] && y <= p[3]) for (Block bl : blocks) if (bl.pts != null && Geo.pointInPolyAny(bl.pts, x, y)) return true;
    for (Block bl : blocks) { if (bl.pts == null || !Geo.pointInPolyAny(bl.pts, x, y)) continue; boolean free = true; int n = bl.pts.length;
      for (int i = 0; i < n && free; i++) { double t = bl.wallT(i, x, y); if (t <= 0) continue; double[] a = bl.pts[i], e = bl.pts[(i + 1) % n]; double dx = e[0] - a[0], dy = e[1] - a[1], l2 = dx * dx + dy * dy; if (l2 < 1e-9) continue; double u = Math.max(0, Math.min(1, ((x - a[0]) * dx + (y - a[1]) * dy) / l2)); if (Math.hypot(x - (a[0] + dx * u), y - (a[1] + dy * u)) < t) free = false; }
      if (free) return true; }
    return false;
  }
  static Iterable<JsonValue> list(JsonValue j, String k) { JsonValue a = j.get(k); ArrayList<JsonValue> r = new ArrayList<>(); if (a != null && !a.isNull()) for (JsonValue c = a.child; c != null; c = c.next) r.add(c); return r; }
  public static Design parse(String json) { return from(new JsonReader().parse(json)); }
  /** a saved gallery file ({ships:[{design}]}) or a bare design */
  public static Design fromFile(String json) {
    JsonValue r = new JsonReader().parse(json);
    JsonValue ships = r.get("ships"); if (ships != null && ships.child != null) return from(ships.child.get("design"));
    return from(r);
  }
  /** a copy with the same blocks / mounts / bands but its own deck and beam lists (the live interior of a ship at sea) */
  public Design runCopy() {
    Design d = new Design(); d.blocks.addAll(blocks); d.mounts.addAll(mounts); d.bands.addAll(bands); d.thick = thick; d.wallShape = wallShape; d.wpatch = wpatch; d.idzRun = true;
    for (Deck k : decks) d.decks.add(k.copy()); for (Beam k : beams) d.beams.add(k.copy()); for (Wall k : walls) d.walls.add(k.copy()); d.beds.addAll(beds); d.stairs.addAll(stairs); d.hdoors.addAll(hdoors); d.ldoors.addAll(ldoors); for (Room k : rooms) d.rooms.add(k.copy()); for (Furn k : furn) d.furn.add(k.copy()); d.crew = crew; return d;
  }
}
