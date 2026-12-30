package cp;

import com.badlogic.gdx.utils.JsonValue;
import java.util.*;

/** passages are as deep (across the beam) as the centre layer is thick: that depth decides if a man can walk through at all and how many can walk on top of each other (lanes) */
public final class Lanes {
  private Lanes() {}
  /** the depth one man takes across the beam, in metres */
  public static final double LANE_M = 0.5;
  /** a ship made without layers keeps this many lanes */
  public static final int DEFAULT = 3;
  /** the depth of the centre passage in metres, or -1 when the ship has no layers (nothing is known) */
  public static double depthM(Design d) {
    if (d == null || d.raw == null || !d.raw.has("layers")) return -1;
    TreeSet<Double> zs = new TreeSet<>(); for (JsonValue l = d.raw.get("layers").child; l != null; l = l.next) zs.add(Math.round(Math.abs(l.getDouble("z", 0)) * 2) / 2.0);
    if (zs.size() < 2) return -1; Iterator<Double> it = zs.iterator(); it.next(); return it.next() / Data.PX_PER_M;
  }
  /** how many men fit side by side across the passage: 0 = too narrow to walk through */
  public static int of(Design d) { double m = depthM(d); return m < 0 ? DEFAULT : (int) Math.floor(m / LANE_M + 1e-9); }
}
