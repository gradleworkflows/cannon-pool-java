package cp;

import com.badlogic.gdx.utils.JsonValue;
import static cp.Jx.*;

/** One hull block of a design: a polygon, a material, and how it looks. */
public final class Block {
  public double[][] pts;
  public String mat = "oak";
  public int tex = Integer.MIN_VALUE, wood = Integer.MIN_VALUE, cl = Integer.MIN_VALUE, z = Integer.MIN_VALUE, d = Integer.MIN_VALUE;
  public double[] tint;
  public boolean alive = true;
  /** a structure block (sterncastle, poop deck...) */
  public boolean st;
  /** half-width across the beam as seen in the bow / stern views (0 = worked out from the hull section) */
  public double zw;
  /** stretches of the outer wall of a structure that are open: {edge, t0, t1}, edge i runs from pts[i] to pts[i+1], t along it (0..1) */
  public double[][] open;

  public static Block from(JsonValue j) {
    Block b = new Block();
    b.pts = pts(j.get("pts")); b.mat = str(j, "mat", "oak");
    if (has(j, "tex")) b.tex = (int) num(j, "tex"); if (has(j, "wood")) b.wood = (int) num(j, "wood"); if (has(j, "cl")) b.cl = (int) num(j, "cl"); if (has(j, "z")) b.z = (int) num(j, "z"); if (has(j, "d")) b.d = (int) num(j, "d");
    b.tint = arr(j.get("tint"));
    if (j.has("st")) b.st = bool(j, "st"); b.zw = num(j, "zw", 0);
    if (j.has("alive")) b.alive = bool(j, "alive");
    if (j.has("open")) { double[][] o = pts(j.get("open")); if (o != null && o.length > 0) b.open = o; }
    return b;
  }
}
