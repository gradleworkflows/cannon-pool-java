package cp;

import com.badlogic.gdx.utils.JsonValue;
import static cp.Jx.*;

/** A side / decoration band along the hull (core.js "bands"). Optional numbers are NaN when the design leaves them out. */
public final class Band {
  public double y, t, x0 = UNDEF, x1 = UNDEF, cv = UNDEF, cf = UNDEF, tv = UNDEF, tf = UNDEF, rt = UNDEF, zl = UNDEF, zh = UNDEF, ea = UNDEF, eb = UNDEF, dc = UNDEF;
  public int d = Integer.MIN_VALUE, c, tex = Integer.MIN_VALUE, trim = Integer.MIN_VALUE;
  public boolean zz, gs;
  /** wraps round the ends: bit 1 = shows in the bow view, bit 2 = in the stern view (default both) */
  public int wrap = 3;
  public double[][] pts, tp;
  public double[] tint;

  public static Band from(JsonValue j) {
    Band b = new Band();
    b.y = num(j, "y", 0); b.t = num(j, "t", 0); b.x0 = num(j, "x0"); b.x1 = num(j, "x1"); b.cv = num(j, "cv"); b.cf = num(j, "cf"); b.tv = num(j, "tv"); b.tf = num(j, "tf");
    b.rt = num(j, "rt"); b.zl = num(j, "zl"); b.zh = num(j, "zh"); b.ea = num(j, "ea"); b.eb = num(j, "eb"); b.dc = num(j, "dc");
    b.c = (int) num(j, "c", 0); if (has(j, "tex")) b.tex = (int) num(j, "tex"); if (has(j, "trim")) b.trim = (int) num(j, "trim");
    if (has(j, "d")) b.d = (int) num(j, "d"); b.zz = bool(j, "zz"); b.gs = bool(j, "gs"); b.pts = pts(j.get("pts")); b.tp = pts(j.get("tp"));
    b.tint = arr(j.get("tint")); if (has(j, "wrap")) b.wrap = (int) num(j, "wrap");
    return b;
  }
  public boolean hasX() { return x1 > x0; }          // false when undefined (NaN compares false), like the JS
  public boolean isTrim() { return trim != Integer.MIN_VALUE; }
  public boolean hasPts() { return pts != null && pts.length > 0; }
  public boolean hasTp() { return tp != null && tp.length > 0; }
  public boolean hasEnds() { return def(ea) || def(eb); }
}
