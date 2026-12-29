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
  /** sub-band: index of the band it follows (-1 = none), side (-1 above / +1 below the parent) and gap to the parent edge; parent is linked by Design */
  /** gun ports of this band: shape (0 square, 1 round, 2 arched, 3 wide), frame colour (-1 = the band colour, darkened), frame width (<=0 = default 2) */
  public int pk, pf = -1, pst, pwd; public double pw;
  /** port lid type: 0 open (no lid), 1 full lid (top-hinged), 2 half-port (shutters round the run-out barrel), 3 scuttle-lidded (lid with a small flap), 4 dummy / false port (painted lid, never opens, no gun behind) */
  public int lid;
  /** side details hung on the band: kind (0 none, 1 vertical ribs, 2 channels with chain plates, 3 entry ladder), step between them, height, width, first position (x of the first one) */
  /** x of the guns in the ports of this band, sorted (set by Design): ribs and channels then sit exactly between them */ public double[] gx;
  /** look of the details: colour (-1 = the band colour), made of (0 plain, 1 golden trim, 2 wood texture), wood, tint strength */ public int vc = -1, vst, vwd; public double vk = 1;
  /** per detail: how far it was moved along the band by hand (x), by index */ public double[] vo;
  /** ladder type (0 rope ladder with rungs, 1 plain wooden cleats, 2 carved ladder, 3 broad stairway with handrails) and the gap between its steps */ public int vl; public double vr = 6;
  public int vt, vn = 1; public double vs = 40, vh = 30, vw = 3, vp;
  public int par = -1, ps = 1; public double pg; public Band parent;
  public double[][] pts, tp;
  public double[] tint;

  public static Band from(JsonValue j) {
    Band b = new Band();
    b.y = num(j, "y", 0); b.t = num(j, "t", 0); b.x0 = num(j, "x0"); b.x1 = num(j, "x1"); b.cv = num(j, "cv"); b.cf = num(j, "cf"); b.tv = num(j, "tv"); b.tf = num(j, "tf");
    b.rt = num(j, "rt"); b.zl = num(j, "zl"); b.zh = num(j, "zh"); b.ea = num(j, "ea"); b.eb = num(j, "eb"); b.dc = num(j, "dc");
    b.c = (int) num(j, "c", 0); if (has(j, "tex")) b.tex = (int) num(j, "tex"); if (has(j, "trim")) b.trim = (int) num(j, "trim");
    if (has(j, "d")) b.d = (int) num(j, "d"); b.zz = bool(j, "zz"); b.gs = bool(j, "gs"); b.pts = pts(j.get("pts")); b.tp = pts(j.get("tp"));
    b.pk = (int) num(j, "pk", 0); b.lid = (int) num(j, "lid", 0); b.pf = has(j, "pf") ? (int) num(j, "pf") : -1; b.pw = num(j, "pw", 0); b.vc = has(j, "vc") ? (int) num(j, "vc") : -1; b.vst = (int) num(j, "vst", 0); b.vwd = (int) num(j, "vwd", 0); b.vk = num(j, "vk", 1); b.vl = (int) num(j, "vl", 0); b.vr = num(j, "vr", 6); b.vo = arr(j.get("vo")); b.vt = (int) num(j, "vt", 0); b.vn = Math.max(1, Math.min(4, (int) num(j, "vn", 1))); b.vs = num(j, "vs", 40); b.vh = num(j, "vh", 30); b.vw = num(j, "vw", 3); b.vp = num(j, "vp", 0); b.pst = (int) num(j, "pst", 0); b.pwd = (int) num(j, "pwd", 0);
    if (has(j, "par")) { b.par = (int) num(j, "par"); b.ps = num(j, "ps", 1) < 0 ? -1 : 1; b.pg = num(j, "pg", 0); }
    b.tint = arr(j.get("tint")); if (has(j, "wrap")) b.wrap = (int) num(j, "wrap");
    return b;
  }
  public boolean hasX() { return x1 > x0; }          // false when undefined (NaN compares false), like the JS
  public boolean isTrim() { return trim != Integer.MIN_VALUE; }
  public boolean hasPts() { return pts != null && pts.length > 0; }
  public boolean hasTp() { return tp != null && tp.length > 0; }
  public boolean hasEnds() { return def(ea) || def(eb); }
}
