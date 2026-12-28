package cp;

import com.badlogic.gdx.utils.JsonValue;
import java.util.*;
import static cp.Jx.*;

/** One mast / spar / rope-sail of a design (plus the live state it has at sea). Optional numbers use NaN for JS "undefined". */
public final class Mast {
  /** depth across the beam (the bow / stern views): 0 = the centreline, + toward the viewer's right when looking at the bow */
  public double z;
  /** a crosstree or crow's nest */
  public static final class Xt { public double f, wf; public boolean nest; /** 0 auto, 1 crosstrees only, 2 top (platform) */ public int kd; /** the joint type below this joint's stage: 0 by era, 1..7 */ public int jt; }
  /** a free-shaped sail: corners (u, w), edge bulges, optional spars (each end = corner index or free point), iron rings */
  public static final class Cust {
    public double[][] v; public double[] k; public ArrayList<Object[]> sp; public int[] rg;
    public Cust copy() { Cust c = new Cust(); c.v = Geo.copy(v); c.k = k; c.sp = sp; c.rg = rg; return c; }
    static Object end(JsonValue e) { return e.isNumber() ? (Object) Integer.valueOf(e.asInt()) : (Object) Jx.arr(e); }
    public static Cust from(JsonValue j) {
      if (j == null || j.isNull()) return null; Cust c = new Cust(); c.v = Jx.pts(j.get("v")); c.k = Jx.arr(j.get("k"));
      if (Jx.has(j, "sp")) { c.sp = new ArrayList<>(); for (JsonValue s = j.get("sp").child; s != null; s = s.next) c.sp.add(new Object[] { end(s.get(0)), end(s.get(1)) }); }
      if (Jx.has(j, "rg")) { JsonValue r = j.get("rg"); c.rg = new int[r.size]; int i = 0; for (JsonValue q = r.child; q != null; q = q.next) c.rg[i++] = q.asInt(); }
      return c;
    }
  }
  /** per sail, at sea: the two lower corners, which are tied, the cloth area, its drive factor */
  public static final class SailRt { public double[][] c; public boolean[] att, tied0; public double area, f; }   // tied0: the corners that had a sheet or tack when the ship was made

  /** the era of the staged mast: 0 1500s-1600s, 1 1700s, 2 1800s; mc = the wood colour override (RGB) */ public int ms = 1; public double[] mc; /** the joints of a bowsprit: {fraction along it, type 8 cap and saddle / 9 bees and wythe (0 = by order)} */ public ArrayList<double[]> bj;
  public double x, y, h; public String rig = "square"; public int tiers = 1;
  public double pw = 7, sw = 1; public double[] ss, ys, sx, sv, so, swh, stx; public int sty, ml; public boolean flip; public double rg = 1; public int wood = Integer.MIN_VALUE;
  public double phi, om, rust = 1, hin, ang; public Cust[] cs; /** studding (side) sails: per tier, bit 1 = a sail fore of the course, bit 2 = aft of it */ public int[] stud; public ArrayList<Xt> xt;
  // live state
  /** the flag this mast flies (colours, hoist, tears) */ public Flag fl = new Flag();
  public boolean alive = true, sailGone; public double cutH, hp, maxHp, tear, sailF = Double.NaN, rigLoad, wload;
  public boolean[] sgone; public double[] stear; public int[] ccut; public boolean[] ybr; public double[] ydmg;     // ybr: the yard of that sail is broken and the sail has come down;     // ccut: per sail, a bit per corner torn loose;   // per sail (copy-on-write for sgone): a sail shot away on its own, the damage each sail has taken
  public double[] slackS; public ArrayList<double[]> pulls; public ArrayList<SailRt> sails;
  public ArrayList<double[]> holes = new ArrayList<>(); public Body.Blk host; public double[][] sct; public double[] sctRaw;

  public static double[] numArr(JsonValue a) { return Jx.arr(a); }
  public static Mast from(JsonValue j) {
    Mast m = new Mast(); m.z = num(j, "z", 0); m.x = num(j, "x", 0); m.y = num(j, "y", 0); m.h = num(j, "h", 0); m.rig = str(j, "rig", "square"); m.tiers = (int) num(j, "tiers", 1); if (m.tiers == 0) m.tiers = 1;
    double pw = num(j, "pw", 0); m.pw = pw != 0 ? pw : 7; double sw = num(j, "sw", 0); m.sw = sw != 0 ? sw : 1; m.ss = numArr(j.get("ss")); m.ys = numArr(j.get("ys")); m.sx = numArr(j.get("sx")); m.sv = numArr(j.get("sv")); m.so = numArr(j.get("so"));
    m.flip = bool(j, "flip"); double rg = num(j, "rg", 0); m.rg = rg != 0 ? rg : 1; if (has(j, "wood")) m.wood = (int) num(j, "wood"); m.sty = (int) num(j, "sty", 0); m.ml = num(j, "ml", 0) > 0 ? 1 : 0; m.swh = numArr(j.get("swh")); m.stx = numArr(j.get("stx"));
    m.ms = has(j, "ms") ? (int) num(j, "ms") : 1; if (has(j, "mc")) m.mc = numArr(j.get("mc")); if (has(j, "bj")) { m.bj = new ArrayList<>(); for (JsonValue q = j.get("bj").child; q != null; q = q.next) m.bj.add(new double[] { num(q, "f", 0.6), num(q, "jt", 0) }); } m.phi = num(j, "phi", 0); m.hin = num(j, "hin", 0); m.ang = num(j, "ang", 0); m.om = num(j, "om", 0); double ru = num(j, "rust", 0); m.rust = ru != 0 ? ru : 1;
    if (has(j, "cs")) { JsonValue c = j.get("cs"); m.cs = new Cust[c.size]; int i = 0; for (JsonValue q = c.child; q != null; q = q.next) m.cs[i++] = Cust.from(q); }
    if (has(j, "stud")) { double[] sd = Jx.arr(j.get("stud")); if (sd != null) { m.stud = new int[sd.length]; for (int i = 0; i < sd.length; i++) m.stud[i] = Double.isNaN(sd[i]) ? 0 : (int) sd[i] & 3; } }
    if (has(j, "xt")) { m.xt = new ArrayList<>(); for (JsonValue q = j.get("xt").child; q != null; q = q.next) { Xt x = new Xt(); x.f = num(q, "f", 0); x.wf = num(q, "wf", 0); x.nest = bool(q, "nest"); x.kd = (int) num(q, "kd", 0); x.jt = (int) num(q, "jt", 0); m.xt.add(x); } }
    if (has(j, "sct")) { m.sct = Jx.pts(j.get("sct")); if (m.sct != null) for (int i = 0; i < m.sct.length; i++) if (m.sct[i] != null && m.sct[i].length < 3) m.sct[i] = null; }   // a null / empty entry means "no tint for that sail"
    if (has(j, "sailGone")) m.sailGone = bool(j, "sailGone"); if (has(j, "tear")) m.tear = num(j, "tear", 0);
    Sails.ensureStud(m);
    return m;
  }
  /** a copy of the design-level fields (live state is not copied, the way the JS spreads {x, y, h, rig...}) */
  public Mast copy() {
    Mast m = new Mast(); m.z = z; m.x = x; m.y = y; m.h = h; m.rig = rig; m.tiers = tiers; m.pw = pw; m.sw = sw; m.ss = ss; m.ys = ys; m.sx = sx; m.sv = sv; m.so = so; m.flip = flip; m.rg = rg; m.wood = wood; m.sty = sty; m.ml = ml; m.swh = swh; m.stx = stx;
    m.ms = ms; m.mc = mc; m.bj = bj; m.phi = phi; m.hin = hin; m.ang = ang; m.om = om; m.rust = rust; m.cs = cs; m.stud = stud; m.xt = xt; m.sct = sct; m.sailGone = sailGone; m.cutH = cutH; m.tear = tear; m.pulls = pulls; m.slackS = slackS; m.sgone = sgone; m.ccut = ccut; m.ybr = ybr; return m;
  }
}
