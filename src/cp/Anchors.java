package cp;

import java.util.*;

/** The anchors a ship can carry. Each has a weight, a length, a holding power (how well its flukes bite per weight: the stockless pattern holds well and stows flat), the cable that comes with it (how
 *  deep a bottom it can reach) and the hands that forge it and heave it home. A ship with no anchor cannot hold station: it drifts in a calm and is carried by the weather. */
public final class Anchors {
  private Anchors() {}
  public static final class Type { public final String name, note; public final double kg, lenM, hold, cableM; public final boolean stock;
    Type(String n, double kg, double lenM, double hold, double cable, boolean stock, String note) { name = n; this.kg = kg; this.lenM = lenM; this.hold = hold; cableM = cable; this.stock = stock; this.note = note; }
    /** hands that forge it, hang it and heave it (the yard's hands, as for a gun) */
    public double hands() { return Math.max(1, Math.ceil(kg / 120)); }
    /** holding capacity in the units of the weather's pull (see Anchors.pull) */
    public double capacity() { return hold * Math.sqrt(kg) / 10; }
    public double px() { return lenM * Data.PX_PER_M; }
  }
  public static final Type[] ALL = {
    new Type("Kedge anchor", 120, 1.3, 0.6, 70, true, "light; warps the ship off a shoal, holds a calm"),
    new Type("Stocked bower", 900, 2.6, 1.0, 160, true, "the bow anchor of a sloop or a brig"),
    new Type("Admiralty pattern", 1800, 3.4, 1.3, 200, true, "the common bower of a ship of the line"),
    new Type("Trotman stockless", 4000, 4.6, 1.8, 240, false, "stows flat in the hawse; holds hard"),
    new Type("Sheet anchor", 3200, 4.4, 1.6, 260, true, "the last hope in a gale"),
    new Type("Great bower", 5500, 5.4, 2.0, 300, true, "the anchor of a first-rate: holds a hull against a storm") };
  public static final int RING_N = 12;
  public static Type of(int i) { return ALL[Math.max(0, Math.min(ALL.length - 1, i))]; }

  /** the pull of the weather on a ship that rides at anchor, in the units of Type.capacity: wind in m/s and the sea's state (0..5) */
  public static double pull(double windMs, double sev) { return 0.25 * windMs * (1 + 0.5 * sev); }

  /** the parts of an anchor as polygons, the ring at the origin, the shank pointing down (y down), in pixels */
  public static List<double[][]> shape(int type) {
    Type t = of(type); double u = t.px(); ArrayList<double[][]> L = new ArrayList<>();
    L.add(rect(-0.028 * u, 0, 0.028 * u, 0.9 * u));                                            // shank
    for (int i = 0; i < RING_N; i++) { double a0 = 2 * Math.PI * i / RING_N, a1 = 2 * Math.PI * (i + 1.15) / RING_N, r0 = 0.052 * u, r1 = 0.078 * u, cy = -0.06 * u;      // the ring: twelve short pieces round a hole
      L.add(new double[][] { { r0 * Math.cos(a0), cy + r0 * Math.sin(a0) }, { r1 * Math.cos(a0), cy + r1 * Math.sin(a0) }, { r1 * Math.cos(a1), cy + r1 * Math.sin(a1) }, { r0 * Math.cos(a1), cy + r0 * Math.sin(a1) } }); }
    if (t.stock) { L.add(rect(-0.36 * u, 0.085 * u, 0.36 * u, 0.14 * u)); L.add(rect(-0.40 * u, 0.07 * u, -0.34 * u, 0.155 * u)); L.add(rect(0.34 * u, 0.07 * u, 0.40 * u, 0.155 * u)); }      // the stock across the shank, with a knob at each end
    double[][] arm = { { 0, 0.80 }, { -0.34, 0.64 }, { -0.38, 0.70 }, { -0.14, 0.93 }, { 0, 0.97 } }, palm = { { -0.30, 0.66 }, { -0.47, 0.57 }, { -0.44, 0.77 }, { -0.37, 0.72 } };
    for (int s = -1; s <= 1; s += 2) { L.add(scale(arm, s, u)); L.add(scale(palm, s, u)); }
    return L;
  }
  static double[][] rect(double x0, double y0, double x1, double y1) { return new double[][] { { x0, y0 }, { x1, y0 }, { x1, y1 }, { x0, y1 } }; }
  static double[][] scale(double[][] p, int sx, double u) { double[][] r = new double[p.length][]; for (int i = 0; i < p.length; i++) r[sx < 0 ? i : p.length - 1 - i] = new double[] { sx * -p[i][0] * u, p[i][1] * u }; return r; }
}
