package cp;

import java.util.*;

/** The ground tackle a ship can carry: not one anchor in six sizes but different kinds of tackle, each its own shape and its own manner of holding.
 *  stocked patterns (kedge, bower, Admiralty, sheet, great bower) bite hard but are awkward; the stockless pattern stows in the hawse; the killick and the grapnel are the small craft's; the mushroom sinks into soft
 *  ground and holds harder the longer it lies; the fluke anchor holds the most for its weight; the sea anchor is a canvas drogue: no bottom needed, it does not hold the ship but
 *  slows her drift, so it is the one tackle that works over deep water. */
public final class Anchors {
  private Anchors() {}
  public static final int STOCKED = 0, STOCKLESS = 1, KILLICK = 2, GRAPNEL = 3, MUSHROOM = 4, FLUKE = 5, DROGUE = 6;
  public static final class Type { public final String name, note; public final double kg, lenM, hold, cableM; public final int form; public final boolean stock;
    Type(String n, int form, double kg, double lenM, double hold, double cable, String note) { name = n; this.form = form; this.kg = kg; this.lenM = lenM; this.hold = hold; cableM = cable; this.note = note; stock = form == STOCKED; }
    /** hands that forge it, hang it and heave it (the yard's hands, as for a gun) */
    public double hands() { return handsAt(1); }
    /** the same anchor made bigger or smaller by size (a length factor): solid iron, so the weight goes with the cube */
    public double kgAt(double size) { return kg * size * size * size; }
    public double handsAt(double size) { return Math.max(1, Math.ceil(kgAt(size) / 120)); }
    public double capacityAt(double size) { return form == DROGUE ? 0 : hold * Math.sqrt(kgAt(size)) / 10; }
    public double pxAt(double size) { return px() * size; }
    /** the iron (or canvas and rope) in it costs by the kilo */
    public double costAt(double size) { return kgAt(size) * (form == DROGUE ? 0.12 : 0.3); }
    /** holding capacity in the units of the weather's pull (see Anchors.pull); a drogue holds nothing */
    public double capacity() { return form == DROGUE ? 0 : hold * Math.sqrt(kg) / 10; }
    public boolean drogue() { return form == DROGUE; }
    public boolean buries() { return form == MUSHROOM; }
    public double px() { return lenM * Data.PX_PER_M; }
  }
  /** (the first six keep their numbers: ships already built carry them) */
  public static final Type[] ALL = {
    new Type("Kedge anchor", STOCKED, 120, 1.3, 0.6, 70, "light; warps the ship off a shoal, holds a calm"),
    new Type("Stocked bower", STOCKED, 900, 2.6, 1.0, 160, "the bow anchor of a sloop or a brig"),
    new Type("Admiralty pattern", STOCKED, 1800, 3.4, 1.3, 200, "the common bower of a ship of the line"),
    new Type("Trotman stockless", STOCKLESS, 4000, 4.6, 1.8, 240, "no stock: stows flat in the hawse; holds hard"),
    new Type("Sheet anchor", STOCKED, 3200, 4.4, 1.6, 260, "the last hope in a gale"),
    new Type("Great bower", STOCKED, 5500, 5.4, 2.0, 300, "the anchor of a first-rate: holds a hull against a storm"),
    new Type("Killick (stone and wood)", KILLICK, 45, 1.1, 0.4, 40, "a stone in a wooden frame: a boat's anchor, forged by any carpenter"),
    new Type("Grapnel", GRAPNEL, 70, 1.0, 0.45, 60, "four prongs: catches rock and weed, a small craft's; also throws a boarding line"),
    new Type("Mushroom anchor", MUSHROOM, 700, 1.8, 0.8, 140, "sinks into mud and sand and holds harder the longer it lies (full strength after 40 s)"),
    new Type("Fluke anchor", FLUKE, 450, 2.0, 2.4, 150, "broad flukes, holds the most for its weight; stows flat"),
    new Type("Sea anchor (drogue)", DROGUE, 90, 2.2, 0, 400, "a canvas cone on a line: needs no bottom, does not hold the ship but slows her drift in deep water") };
  public static final double SIZE_MIN = 0.5, SIZE_MAX = 2.0;
  public static double clampSize(double s) { return Math.max(SIZE_MIN, Math.min(SIZE_MAX, Math.round(s * 10) / 10.0)); }
  public static final int RING_N = 12;
  public static Type of(int i) { return ALL[Math.max(0, Math.min(ALL.length - 1, i))]; }

  /** the pull of the weather on a ship that rides at anchor, in the units of Type.capacity: wind in m/s and the sea's state (0..5) */
  public static double pull(double windMs, double sev) { return 0.25 * windMs * (1 + 0.5 * sev); }

  /** a part of the drawing: a polygon and what it is made of (IRON the wrought-iron picture, WOOD, STONE, CANVAS, ROPE: flat colours) */
  public static final int IRON = 0, WOOD = 1, STONE = 2, CANVAS = 3, ROPE = 4;
  public static final class Part { public final double[][] p; public final int mat; public final boolean ring; Part(double[][] p, int mat, boolean ring) { this.p = p; this.mat = mat; this.ring = ring; } }

  /** the parts of the tackle as polygons, the ring at the origin, the shank pointing down (y down), in pixels */
  public static List<Part> shape(int type) {
    Type t = of(type); double u = t.px(); ArrayList<Part> L = new ArrayList<>(); int f = t.form;
    if (f == DROGUE) {                                                                                // a rope from the ring to a canvas cone: wide mouth up, narrow tail down
      L.add(new Part(rect(-0.012 * u, 0, 0.012 * u, 0.42 * u), ROPE, false));
      L.add(new Part(new double[][] { { -0.26 * u, 0.42 * u }, { 0.26 * u, 0.42 * u }, { 0.06 * u, 1.0 * u }, { -0.06 * u, 1.0 * u } }, CANVAS, false));
      L.add(new Part(new double[][] { { -0.26 * u, 0.40 * u }, { 0.26 * u, 0.40 * u }, { 0.26 * u, 0.45 * u }, { -0.26 * u, 0.45 * u } }, ROPE, false));        // the hoop at the mouth
      ring(L, u, f); return L; }
    double shank = f == FLUKE ? 0.82 : f == MUSHROOM ? 0.78 : 0.9;
    L.add(new Part(rect(-0.028 * u, 0, 0.028 * u, shank * u), f == KILLICK ? WOOD : IRON, false));
    ring(L, u, f);
    switch (f) {
      case STOCKED: L.add(new Part(rect(-0.36 * u, 0.085 * u, 0.36 * u, 0.14 * u), IRON, false)); L.add(new Part(rect(-0.40 * u, 0.07 * u, -0.34 * u, 0.155 * u), IRON, false)); L.add(new Part(rect(0.34 * u, 0.07 * u, 0.40 * u, 0.155 * u), IRON, false)); arms(L, u); break;
      case STOCKLESS: arms(L, u); L.add(new Part(new double[][] { { -0.07 * u, 0.74 * u }, { 0.07 * u, 0.74 * u }, { 0.07 * u, 0.9 * u }, { -0.07 * u, 0.9 * u } }, IRON, false)); break;      // the crown, the pivot of the flukes
      case KILLICK:                                                                                    // a stone lashed between two crooked wooden flukes
        L.add(new Part(new double[][] { { -0.16 * u, 0.4 * u }, { 0.16 * u, 0.4 * u }, { 0.2 * u, 0.72 * u }, { -0.2 * u, 0.72 * u } }, STONE, false));
        for (int s = -1; s <= 1; s += 2) L.add(new Part(sx(new double[][] { { 0.0, 0.62 }, { 0.30, 0.74 }, { 0.38, 0.95 }, { 0.30, 0.97 }, { 0.22, 0.82 }, { 0.0, 0.76 } }, s, u), WOOD, false));
        L.add(new Part(rect(-0.30 * u, 0.30 * u, 0.30 * u, 0.345 * u), WOOD, false)); break;
      case GRAPNEL:                                                                                    // four prongs: two seen side on, two end on
        for (int s = -1; s <= 1; s += 2) { L.add(new Part(sx(new double[][] { { 0, 0.74 }, { 0.30, 0.66 }, { 0.40, 0.80 }, { 0.30, 0.74 }, { 0, 0.90 }, { 0, 0.98 } }, s, u), IRON, false)); L.add(new Part(sx(new double[][] { { 0.02, 0.80 }, { 0.12, 0.74 }, { 0.17, 0.97 }, { 0.10, 0.99 } }, s, u), IRON, false)); } break;
      case MUSHROOM: { double[][] dome = new double[14][]; for (int i = 0; i < 14; i++) { double a = Math.PI * i / 13; dome[i] = new double[] { -Math.cos(a) * 0.40 * u, (0.78 - Math.sin(a) * 0.26) * u + 0.26 * u }; } L.add(new Part(flip(dome, u), IRON, false)); break; }
      case FLUKE:                                                                                      // a stock at the crown and two broad flat flukes
        L.add(new Part(rect(-0.30 * u, 0.80 * u, 0.30 * u, 0.85 * u), IRON, false));
        for (int s = -1; s <= 1; s += 2) L.add(new Part(sx(new double[][] { { 0.0, 0.72 }, { 0.44, 0.84 }, { 0.46, 1.0 }, { 0.0, 1.0 } }, s, u), IRON, false)); break;
      default: break;
    }
    return L;
  }
  static void ring(List<Part> L, double u, int f) { for (int i = 0; i < RING_N; i++) { double a0 = 2 * Math.PI * i / RING_N, a1 = 2 * Math.PI * (i + 1.15) / RING_N, r0 = 0.052 * u, r1 = 0.078 * u, cy = -0.06 * u; L.add(new Part(new double[][] { { r0 * Math.cos(a0), cy + r0 * Math.sin(a0) }, { r1 * Math.cos(a0), cy + r1 * Math.sin(a0) }, { r1 * Math.cos(a1), cy + r1 * Math.sin(a1) }, { r0 * Math.cos(a1), cy + r0 * Math.sin(a1) } }, f == KILLICK || f == DROGUE ? ROPE : IRON, true)); } }
  static void arms(List<Part> L, double u) {
    double[][] arm = { { 0, 0.80 }, { -0.34, 0.64 }, { -0.38, 0.70 }, { -0.14, 0.93 }, { 0, 0.97 } }, palm = { { -0.30, 0.66 }, { -0.47, 0.57 }, { -0.44, 0.77 }, { -0.37, 0.72 } };
    for (int s = -1; s <= 1; s += 2) { L.add(new Part(sx(arm, -s, u), IRON, false)); L.add(new Part(sx(palm, -s, u), IRON, false)); } }
  static double[][] rect(double x0, double y0, double x1, double y1) { return new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }; }
  /** the points mirrored across the shank (s = -1 as given, +1 mirrored), scaled; the order is kept so that the polygon stays a polygon */
  static double[][] sx(double[][] p, int s, double u) { double[][] r = new double[p.length][]; for (int i = 0; i < p.length; i++) r[s < 0 ? i : p.length - 1 - i] = new double[] { (s < 0 ? p[i][0] : -p[i][0]) * u, p[i][1] * u }; return r; }
  static double[][] flip(double[][] p, double u) { return p; }
}
