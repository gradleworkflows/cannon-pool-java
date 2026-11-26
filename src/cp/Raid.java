package cp;

/** Boarding rules: when a raid is possible (the enemy is afloat and within boarding range, at any time), which way the boarders go (jump down or climb up) and where. The crew's movement itself is in Crew. */
public final class Raid {
  private Raid() {}
  /** the enemy must have less than this much hull left */
  public static final double MAXHP = 0.5;
  /** the hulls must be this close (px) to jump across: about 4 m of water between them */
  public static final double ALONG = 110;
  /** boarding hooks reach this far (px, about 50 m): the boarders go to the rail and the ships are hauled together */
  public static final double GRAPPLE = 1500;
  /** the enemy's deck must be this much higher (px, about 1.2 m) than ours before the boarders have to climb instead of jumping */
  public static final double CLIMB_MIN = 30;

  /** world bounding box {x0, y0, x1, y1} of the hull blocks that are still there */
  public static double[] bounds(Body b) {
    double x0 = 1e18, y0 = 1e18, x1 = -1e18, y1 = -1e18;
    for (Body.Blk bl : b.blocks) { if (!bl.alive) continue; for (double[] p : bl.pts) { double[] w = b.worldOf(p[0], p[1]); x0 = Math.min(x0, w[0]); x1 = Math.max(x1, w[0]); y0 = Math.min(y0, w[1]); y1 = Math.max(y1, w[1]); } }
    return new double[] { x0, y0, x1, y1 };
  }
  /** the open water between two hulls along x (negative: they overlap) */
  public static double gap(Body a, Body b) { double[] A = bounds(a), B = bounds(b); return Math.max(B[0] - A[2], A[0] - B[2]); }
  /** world y of the highest part of the weather deck that the crew can walk (smaller = higher) */
  public static double deckY(Body b) {
    Squad s = b.squad; if (s == null || s.top.isEmpty()) return b.y; double m = 1e18;
    for (int n : s.top) { double[] p = s.nav.nodes.get(n); m = Math.min(m, b.worldOf(p[0], p[1])[1]); }
    return m;
  }
  public static boolean climb(Body me, Body foe) { return deckY(foe) < deckY(me) - CLIMB_MIN; }
  public static boolean alongside(Body a, Body b) { return gap(a, b) <= ALONG; }
  /** the boarding bill: a special short axe with a hook; a sailor needs one in a hand to climb the side of a ship whose deck is higher than his own */
  public static final String BILL = "boarding_bill";
  public static boolean hasBill(Crew c) { return c.main != null && BILL.equals(c.main.id) || c.off != null && BILL.equals(c.off.id); }
  /** can this ship send boarders at that one now? Any time the enemy is afloat and within boarding range (the hull does not matter). */
  public static boolean can(Body me, Body e) {
    if (e == me || e.team == me.team || e.debris || e.sunk || e.dead || e.captured || e.squad == null || e.squad.top.isEmpty() || e.squad.living() == 0) return false;
    return gap(me, e) <= GRAPPLE;
  }
  static double cacheT = -1; static Body cacheFor, cacheTo;
  /** the enemy this ship could board right now (the nearest one), or null */
  public static Body target(World S, Body me) {
    if (me == null || me.squad == null || me.sunk || S.over) return null;
    if (S.t == cacheT && cacheFor == me) return cacheTo;
    cacheT = S.t; cacheFor = me; cacheTo = null; double bd = 1e18;
    if (me.squad.mobile() > 0) for (Body e : S.bodies) if (can(me, e)) { double d = Math.abs(e.x - me.x); if (d < bd) { bd = d; cacheTo = e; } }
    return cacheTo;
  }
}
