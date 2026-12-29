package cp;

import java.util.*;
import static cp.Geo.*;
import static cp.Data.*;
import cp.Body.Blk;

/** run.js: damage, wreckage, fire, explosions, balls hitting ships, firing, and the enemy's tactics. */
public final class Combat {
  private Combat() {}
  static World W() { return World.S; }
  public static final double THRUST = Double.parseDouble(System.getenv().getOrDefault("CP_THRUST", "500")),  IMPACT = 0.55, ROPE_CUT_P = 0.2, BIG_BLOCK = 900, HOLE_P = 0.15, LEAK_EVERY = 20, LEAK_BASE = 0.4;
  public static final int MAX_BALLS = 800;

  public static final class Pic { public String key; public double x, y, dx, dy, s; public boolean used; }
  public static final class DebPiece { public double[][] pts; public String mat; public int wood = Integer.MIN_VALUE, tex = Integer.MIN_VALUE, cl = Integer.MIN_VALUE, grp = Integer.MIN_VALUE; public double[] tint; public ArrayList<double[][]> torn; public Pic pic; }
  /** a shot in flight (replaces the GDevelop Physics2 object): y points down */
  public static final class Ball { public String skin; public Linked rig;
    public double x, y, vx, vy, mass, r, k, dmul, spin, a0, ang, last, age, trailT, px = Double.NaN, py = Double.NaN, sx = Double.NaN, sy = Double.NaN; public int team; public Ammo ammo; public String obj; public boolean gated; public double ox, ev, v0, roll, ex0, ey0, skipR; public Body skipBody;      // gated: shot by a gun (launch x, elevation, speed and the roll of the ship are kept for the mast hit chance)
    public double drawAng, tw, hitT; public int skips; public boolean hit, dead, splashed, crewDone; public HashSet<Object> seen = new HashSet<>(); public HashSet<Object> torn; public HashSet<Body.RopeRt> ropeRoll;
  }
  public static final class Lost { public double x, y, vx, vy, t, tw; public boolean splashed, done; public String obj, skin; }
  public static final HashMap<String, double[]> BALL_LOOK = new HashMap<>();        // {k, r, spin}
  static final HashMap<String, Double> BALL_DENS = new HashMap<>();
  static { Object[][] L = { { "BallRound", .5, 11., 0., 12. }, { "BallSmall", .5, 11., 0., 12. }, { "BallHeavy", .5, 15., 0., 16. }, { "BallChain", .5, 9., 520., 8. }, { "BallChain4", .5, 15., 380., 8. }, { "BallBar", .5, 10., 460., 10. },
      { "BallBarrel", 1., 17., 0., 5. }, { "BallShell", .5, 13., 0., 16. }, { "BallRodman", .5, 12., 0., 22. }, { "BallJaivana", .5, 12., 0., 20. }, { "BallMallet", .5, 12., 0., 24. } };
    for (Object[] l : L) { BALL_LOOK.put((String) l[0], new double[] { (Double) l[1], (Double) l[2], (Double) l[3] }); BALL_DENS.put((String) l[0], (Double) l[4]); } }
  /** Box2D circle mass in kg (worldScale 100 px per m) */
  static double ballMass(String obj, double rPx) { double rm = rPx / 100; return BALL_DENS.get(obj) * Math.PI * rm * rm; }

  // ---------------------------------------------------------------- state of a ship
  /** the crew run the guns out for a fight and pull them in after it (a gun left out in the spray rusts, and a rusty gun reloads slowly); a gun that is not out cannot fire */
  public static void runOut(Body b, double dt) {
    boolean want = b.player ? b.battle : b.fightT > 0; if (!b.player) b.fightT = Math.max(0, b.fightT - dt);
    for (Body.Gun c : b.cannons) { if (!c.alive) continue;
      double tgt = want && !c.off && !c.dummy ? 1 : 0; if (c.outP < tgt) c.outP = Math.min(tgt, c.outP + dt / 2.5); else if (c.outP > tgt) c.outP = Math.max(tgt, c.outP - dt / 2.5);
      if (c.outP > 0.5 && !b.debris) c.rust = Math.min(1, c.rust + dt / 900); if (c.outP < 0.95 && c.cd < 0.3) c.cd = 0.3; if (c.rust > 0 && c.cd > 0) c.cd += dt * 0.5 * c.rust; }
  }
  public static double hullFrac(Body b) { double h = 0; for (Blk bl : b.blocks) if (bl.alive) h += bl.hp; return b.maxHp > 0 ? h / b.maxHp : 0; }
  public static boolean fullyUnder(Body b) {
    boolean any = false;
    for (Blk bl : b.blocks) if (bl.alive) for (double[] p : b.worldPts(bl)) { any = true; if (p[1] < W().surfaceY(p[0])) return false; }
    return any;
  }
  public static void sinkBody(Body b) {
    if (b.sunk) return;
    World S = W(); b.sunk = true; b.lift = Data.BUOY_SUNK_LIFT; S.splash(b.x, 8, 4); Factions.sunk(S, b);
    if (b.team == 1) { Flotsam.fromWreck(S, b);
      if (S.vs) S.say("Enemy sunk!");
      else { S.score++; Quests.onSunk(); S.wave = 1 + S.score / 3; double gold = 40 + 10 * S.wave; S.gold += gold; S.earned += gold; S.say("Enemy sunk!  +" + (int) gold + " gold"); }
    } else if (b.ally) S.say("Ally sunk!");
    else if (!S.over) endRun("sunk");
  }
  
  public static void endRun(String why) { World S = W(); if (S.over) return; S.over = true; S.result = why; S.overT = 0; }

  // ---------------------------------------------------------------- wreckage
  public static Body spawnDebris(Body b, List<DebPiece> pieces, double[] c, double life, double kick) {
    ArrayList<DebPiece> blocks = new ArrayList<>(); for (DebPiece k : pieces) if (k.pts.length >= 3 && Math.abs(polyArea(k.pts)) > 25) blocks.add(k);
    if (blocks.isEmpty()) return null;
    Design d = new Design();
    for (DebPiece k : blocks) { Block bl = new Block(); bl.pts = normalizePoly(k.pts); bl.mat = k.mat; bl.wood = k.wood; bl.tex = k.tex; bl.cl = k.cl; bl.tint = k.tint; d.blocks.add(bl); }
    World S = W(); Body deb = Body.make(d, b.team);
    for (Blk bl : deb.blocks) { DebPiece k = bl.src < blocks.size() ? blocks.get(bl.src) : null; if (k != null && k.pic != null && !k.pic.used) { bl.pic = k.pic; k.pic.used = true; } }
    deb.placeBody(0, 0); deb.debris = true; deb.life = life != 0 ? life : 10; deb.maxHp = 1;
    double kk = kick;
    deb.vx = b.vx - b.w * (c[1] - b.y) + (Rng.random() - 0.5) * 120 * kk; deb.vy = b.vy + b.w * (c[0] - b.x) - (60 + Rng.random() * 60) * kk; deb.w = (Rng.random() - 0.5) * 3 * kk;
    boolean anyTorn = false; for (DebPiece k : blocks) if (k.torn != null && !k.torn.isEmpty()) anyTorn = true;
    if (anyTorn) for (Blk bl : deb.blocks) {
      DebPiece k = bl.src < blocks.size() ? blocks.get(bl.src) : blocks.get(0); double[][] Wp = deb.worldPts(bl); if (k.grp != Integer.MIN_VALUE) bl.grp = k.grp; if (k.torn == null) continue;
      boolean[] fr = new boolean[Wp.length]; boolean any = false;
      for (int i = 0; i < Wp.length; i++) { for (double[][] sg : k.torn) if (Break.edgeAlong(Wp[i], Wp[(i + 1) % Wp.length], sg)) { fr[i] = true; any = true; break; } }
      if (any) bl.fresh = fr;
    }
    boolean anyGrp = false; for (DebPiece k : blocks) if (k.grp != Integer.MIN_VALUE) anyGrp = true;
    if (anyGrp) Break.markSeams(deb, deb.blocks);
    S.bodies.add(deb); return deb;
  }
  public static Body spawnDebris(Body b, List<DebPiece> pieces, double[] c, double life) { return spawnDebris(b, pieces, c, life, 1); }
  public static void cutRopes(Body b, java.util.function.Predicate<Body.RopeRt> pred, double[] pt) { cutRopes(b, pred, pt, null, null); }
  /** the ropes picked by `pred` come loose; those tied to the fallen mast `brk` stay tied to its wreck `fall` */
  public static void cutRopes(Body b, java.util.function.Predicate<Body.RopeRt> pred, double[] pt, Mast brk, Body fall) {
    int n = 0; for (Body.RopeRt rp : new ArrayList<>(b.ropes)) if (rp.alive && pred.test(rp)) { dangle(b, rp, brk, fall, null, 0); n++; }
    if (n > 0) { b.rigDirty = true; if (pt != null) W().fx(pt[0], pt[1], 0.3, 0.2, "230;210;160"); }
  }
  // ---------------------------------------------------------------- loose ropes
  /** how near (px) to planking a rope's hull end must stay */
  static final double ROPE_HOLD = 16;
  static boolean hostGone(Body b, Body.End e) {
    if (!e.h) return false; if (!e.hostSet) { e.hostSet = true; e.host = Body.hostBlock(b.blocks, e.x, e.y); e.hostNear = e.host != null && Geo.ptNearPoly(e.host.pts, e.x, e.y, ROPE_HOLD); }
    if (e.host == null || !e.host.alive) return e.host != null;
    if (e.hostNear && !Geo.ptNearPoly(e.host.pts, e.x, e.y, ROPE_HOLD)) {          // the planking was carved away under the end: look for other planking there, else the rope hangs in the air and must let go
      Body.Blk k = null; for (Blk bl : b.blocks) if (bl.alive && Geo.ptNearPoly(bl.pts, e.x, e.y, ROPE_HOLD)) { k = bl; break; }
      if (k == null) return true; e.host = k;
    }
    return false;
  }
  /** what a rope end is still tied to: the ship (hull end whose planks stand, or a mast still up), the wreck of a fallen mast, or nothing (null) */
  static World.Anchor anchorOf(Body b, Body.RopeRt rp, boolean first, Mast brk, Body fall) {
    Body.End e = first ? rp.ea : rp.eb; World.Anchor a = new World.Anchor(); a.body = b;
    if (e == null) { double[] pp = first ? rp.a : rp.b; a.lx = pp[0]; a.ly = pp[1]; return a; }
    if (e.h) { if (hostGone(b, e)) return null; a.lx = e.x; a.ly = e.y; a.host = e.host; return a; }
    Mast k = b.masts.get(e.mi);
    if (k == brk && fall != null) { double[] l = Rig.ropeEndLocal(b, e), w = b.worldOf(l[0], l[1]), fl = fall.localOf(w[0], w[1]); a.body = fall; a.lx = fl[0]; a.ly = fl[1]; return a; }
    if (!k.alive || k == brk || ("sail".equals(e.t) && k.sailGone)) return null; a.end = e; return a;
  }
  static double[] anchorPos(World.Anchor a) { if (a.end != null) { double[] l = Rig.ropeEndLocal(a.body, a.end); return a.body.worldOf(l[0], l[1]); } return a.body.worldOf(a.lx, a.ly); }
  /** a rope comes loose. cut != null: it was cut at that world point (then only the part from end `keep` (0 or 1) is made) */
  static void dangle(Body b, Body.RopeRt rp, Mast brk, Body fall, double[] cut, int part) {
    World S = W(); boolean wasAlive = rp.alive; rp.alive = false; rp.conv = true; b.rigDirty = true; if (!wasAlive && cut == null) return; if ("rat".equals(rp.t)) return;
    double[][] e = Rig.ropeLocalPts(b, rp); double[] p0 = b.worldOf(e[0][0], e[0][1]), p1 = b.worldOf(e[1][0], e[1][1]);
    World.Anchor a0 = anchorOf(b, rp, true, brk, fall), a1 = anchorOf(b, rp, false, brk, fall);
    double g = Rig.ropeGauge(b, rp), th = (2.0 + 0.8 * g) * ("shroud".equals(rp.t) ? 1.2 : 1);
    double[][][] jobs = cut == null ? new double[][][] { { p0, p1 } } : null;
    if (cut == null) mkDangle(S, p0, p1, a0, a1, Math.max(rp.L0, Jx.hypot(p1[0] - p0[0], p1[1] - p0[1]) * 1.03), th, b);
    else { if (part == 0) mkDangle(S, p0, cut, a0, null, Math.max(8, Jx.hypot(cut[0] - p0[0], cut[1] - p0[1]) * 1.05), th, b); else mkDangle(S, cut, p1, null, a1, Math.max(8, Jx.hypot(p1[0] - cut[0], p1[1] - cut[1]) * 1.05), th, b); }
  }
  static void mkDangle(World S, double[] A, double[] B, World.Anchor a0, World.Anchor a1, double len, double th, Body b) {
    if (S.dang.size() >= 160) S.dang.remove(0);
    World.Dangle d = new World.Dangle(); d.n = (int) clamp(len / 14, 4, 16); d.x = new double[d.n]; d.y = new double[d.n]; d.px = new double[d.n]; d.py = new double[d.n]; d.seg = len / (d.n - 1); d.len = len; d.th = th; d.a0 = a0; d.a1 = a1;
    double dx = B[0] - A[0], dy = B[1] - A[1], L = Jx.hypot(dx, dy), sag = Math.max(0, len - L);
    for (int i = 0; i < d.n; i++) { double t = i / (double) (d.n - 1); d.x[i] = A[0] + dx * t; d.y[i] = A[1] + dy * t + Math.sin(t * Math.PI) * Math.sqrt(sag * len) * 0.5; d.px[i] = d.x[i] - b.vx * 0.016; d.py[i] = d.y[i] - b.vy * 0.016; }
    if (a0 == null && a1 == null) d.life = 9 + Rng.random() * 4; S.dang.add(d);
  }
  /** has the thing a loose rope is still tied to been destroyed or torn off (a plank that broke away, a mast that went down)? */
  static boolean anchorLost(World.Anchor an) {
    if (an.host != null && !an.host.alive) return true;
    if (an.host != null && an.end == null && !Geo.ptNearPoly(an.host.pts, an.lx, an.ly, ROPE_HOLD * 2)) return true;          // the planking it was tied to was carved away under it
    if (an.end != null) { Body b = an.body; if (an.end.mi < 0 || an.end.mi >= b.masts.size()) return true; Mast k = b.masts.get(an.end.mi); if (!k.alive || ("sail".equals(an.end.t) && k.sailGone)) return true; }
    return false;
  }
  public static void updateDangles(double dt) {
    World S = W(); if (S.dang.isEmpty()) return; dt = Math.min(dt, 0.04); double g = PXG * 0.9 * dt * dt; ArrayList<World.Dangle> adds = new ArrayList<>(); java.util.IdentityHashMap<Body, Integer> holds = new java.util.IdentityHashMap<>();
    for (World.Dangle d : S.dang) if (d.a0 != null && d.a1 != null && d.a0.body != d.a1.body) { Body w = d.a0.body.debris ? d.a0.body : d.a1.body.debris ? d.a1.body : null; if (w != null) holds.merge(w, 1, Integer::sum); }
    for (java.util.Iterator<World.Dangle> it = S.dang.iterator(); it.hasNext(); ) {
      World.Dangle d = it.next(); d.age += dt;
      for (int a = 0; a < 2; a++) { World.Anchor an = a == 0 ? d.a0 : d.a1; if (an != null && anchorLost(an)) { if (a == 0) d.a0 = null; else d.a1 = null; if (d.a0 == null && d.a1 == null) d.life = d.age + 9; }   // the plank or mast it was tied to broke or fell: the rope lets go and falls
        an = a == 0 ? d.a0 : d.a1; if (an != null && (an.body.dead || an.body.sunk || !S.bodies.contains(an.body))) { if (a == 0) d.a0 = null; else d.a1 = null; if (d.a0 == null && d.a1 == null) d.life = d.age + 6; } }
      if (d.age > d.life || d.age > 120) { it.remove(); continue; }
      if (d.a0 == null && d.a1 == null) { boolean deep = true; for (int i = 0; i < d.n; i++) if (d.y[i] < S.surfaceY(d.x[i]) + 160) { deep = false; break; } if (deep) { it.remove(); continue; } }       // a loose rope that has sunk out of sight is gone
      double[] pa = d.a0 != null ? anchorPos(d.a0) : null, pb = d.a1 != null ? anchorPos(d.a1) : null; int n = d.n;
      if (pa != null && pb != null && d.a0.body != d.a1.body && (d.a0.body.debris || d.a1.body.debris)) {       // a rope between the ship and a falling wreck: it takes the wreck's weight for a moment, then rips
        boolean w0 = d.a0.body.debris; Body wr = w0 ? d.a0.body : d.a1.body; double[] pw = w0 ? pa : pb, ps = w0 ? pb : pa;
        double dx = ps[0] - pw[0], dy = ps[1] - pw[1], dist = Math.max(1e-6, Jx.hypot(dx, dy)), strain = (dist - d.len) / d.len;
        if (strain > 0) {
          double ux = dx / dist, uy = dy / dist, acc = Math.min(2200, 6000 * strain) / Math.sqrt(Math.max(1, holds.getOrDefault(wr, 1))), rx = pw[0] - wr.x, ry = pw[1] - wr.y, I = 0.5 * Math.max(400, (wr.rad != 0 ? wr.rad : 60) * (wr.rad != 0 ? wr.rad : 60));
          double vrel = wr.vx * ux + wr.vy * uy; if (vrel < 0) acc += -vrel * 12;       // the rope also holds back the wreck's speed away from the ship
          wr.vx += ux * acc * dt; wr.vy += uy * acc * dt; wr.w += (rx * uy - ry * ux) * acc * dt / I * 0.5;
          d.strain += strain * dt; if (strain > 0.16 * (0.8 + 0.2 * d.th / 3) || d.strain > 0.03) { ripDangle(d, adds, w0 ? 0 : 1); it.remove(); continue; }
        }
      }
      for (int i = 0; i < n; i++) {
        double vx = (d.x[i] - d.px[i]) * 0.992, vy = (d.y[i] - d.py[i]) * 0.992; d.px[i] = d.x[i]; d.py[i] = d.y[i]; d.x[i] += vx; d.y[i] += vy + g;
        double wy = S.surfaceY(d.x[i]); if (d.y[i] > wy) {       // tarred rope does not float: the water slows it (drag) but it keeps going down, slowly
          double vy2 = (d.y[i] - d.py[i]) * 0.55; d.py[i] = d.y[i] - vy2; d.y[i] -= g * 0.45; d.px[i] = d.x[i] - (d.x[i] - d.px[i]) * 0.6; if (d.a0 == null && d.a1 == null) d.sunk = true; }
      }
      for (int it2 = 0; it2 < 8; it2++) {
        if (pa != null) { d.x[0] = pa[0]; d.y[0] = pa[1]; } if (pb != null) { d.x[n - 1] = pb[0]; d.y[n - 1] = pb[1]; }
        for (int i = 0; i < n - 1; i++) {
          double dx = d.x[i + 1] - d.x[i], dy = d.y[i + 1] - d.y[i], L = Math.max(1e-6, Jx.hypot(dx, dy)), df = (L - d.seg) / L; if (df < 0 && it2 > 0) df *= 0.15;       // slack is allowed: a rope can bunch up
          double w0 = i == 0 && pa != null ? 0 : 1, w1 = i + 1 == n - 1 && pb != null ? 0 : 1, ws = w0 + w1; if (ws == 0) continue;
          d.x[i] += dx * df * w0 / ws; d.y[i] += dy * df * w0 / ws; d.x[i + 1] -= dx * df * w1 / ws; d.y[i + 1] -= dy * df * w1 / ws;
        }
      }
      if (pa != null) { d.x[0] = pa[0]; d.y[0] = pa[1]; } if (pb != null) { d.x[n - 1] = pb[0]; d.y[n - 1] = pb[1]; }
    }
    S.dang.addAll(adds);
  }
  /** a rope under too much pull rips somewhere along its length: two loose ropes, each still tied at its own end */
  static void ripDangle(World.Dangle d, ArrayList<World.Dangle> out, int wreckEnd) {
    World S = W(); int k = Math.max(1, Math.min(d.n - 2, (int) (d.n * (0.3 + 0.4 * Rng.random()))));
    for (int part = 0; part < 2; part++) {
      int a = part == 0 ? 0 : k, b2 = part == 0 ? k : d.n - 1, m = b2 - a + 1; if (m < 2) continue; World.Dangle e = new World.Dangle(); e.n = m; e.x = new double[m]; e.y = new double[m]; e.px = new double[m]; e.py = new double[m]; e.seg = d.seg; e.len = d.seg * (m - 1); e.th = d.th; e.age = d.age;
      for (int i = 0; i < m; i++) { e.x[i] = d.x[a + i]; e.y[i] = d.y[a + i]; e.px[i] = d.px[a + i]; e.py[i] = d.py[a + i]; }
      if (part == 0) e.a0 = d.a0; else e.a1 = d.a1; if (e.a0 == null && e.a1 == null) e.life = e.age + 9; out.add(e);
    }
    double x = d.x[k], y = d.y[k]; S.fx(x, y, 0.3, 0.2, "230;210;160");
    for (int i = 0; i < 6 && S.spl.size() < Break.SPL_MAX - 10; i++) { World.Splinter q = new World.Splinter(); double an = Rng.random() * 6.28, l = 3 + Rng.random() * 6; q.poly = new double[][] { { 0, -0.5 }, { l, 0 }, { 0, 0.5 } }; q.x = x; q.y = y; q.rot = an; q.vx = Math.cos(an) * (30 + 60 * Rng.random()); q.vy = Math.sin(an) * (30 + 60 * Rng.random()) - 15; q.w = (Rng.random() - 0.5) * 14; q.t = 0; q.life = 0.8 + Rng.random() * 0.8; q.col = new double[] { 190, 165, 115 }; q.edge = new double[] { 210, 190, 140 }; q.drag = 3; S.spl.add(q); }
  }
  /** ropes whose planks or mast are gone let go of that end */
  public static void checkRopes(Body b) {
    for (Body.RopeRt rp : b.ropes) {
      if (!rp.alive) { if (!rp.conv) { rp.conv = true; dangle(b, rp, null, null, null, 0); } continue; }
      boolean lost = false;
      for (int q = 0; q < 2 && !lost; q++) { Body.End e = q == 0 ? rp.ea : rp.eb; if (e == null) continue; if (e.h) lost = hostGone(b, e); else { Mast k = b.masts.get(e.mi); lost = !k.alive || ("sail".equals(e.t) && k.sailGone); } }
      if (lost) dangle(b, rp, null, null, null, 0);
    }
  }

  public static boolean erodeBlock(Body b, Blk bl, double[] at) {
    double r = clamp(Math.sqrt(bl.area) * 0.2, 14, 36), a = Rng.random() * 6.2832; bl.hp = bl.maxHp * 0.4;
    ArrayList<double[][]> shp = Break.raggedShapes(at[0], at[1], r * 1.15, r * 0.9, a, 6); ArrayList<DebPiece> removed = Break.carveHull(b, shp, shp.size());
    if (removed.isEmpty()) { bl.hp = 0; return false; }
    Break.woodChips(removed, at[0], at[1], 0, -1, 320, 0, 0.15, 0.7); W().fx(at[0], at[1], 0.7, 0.3, "255;170;70"); return true;
  }
  public static void destroyBlock(Body b, Blk bl, double[] at) {
    if (at != null && bl.area > BIG_BLOCK && b.blocks.size() < 250 && !b.debris && erodeBlock(b, bl, at)) return;
    ArrayList<Blk> one = new ArrayList<>(); one.add(bl);
    ArrayList<double[][]> torn = Break.tornSegs(b, one); Break.markFresh(b, one);
    bl.alive = false; b.dirty = true; b.rigDirty = true; b.linkCheck = true; Inside.silDrop(b, one); ArrayList<double[][]> cl = new ArrayList<>(); cl.add(bl.pts); Break.paintCut(b, cl, one);
    double[][] pts = b.worldPts(bl); double[] c = polyCentroid(pts); W().fx(c[0], c[1], 0.9, 0.35, "255;170;70");
    DebPiece p = new DebPiece(); p.pts = pts; p.mat = bl.mat; p.wood = bl.wood; p.tex = Body.blockTex(bl); p.tint = bl.tint; p.torn = torn; p.grp = Break.seamKey(bl);
    ArrayList<DebPiece> pl = new ArrayList<>(); pl.add(p); spawnDebris(b, pl, c, 10);
    for (Mast k : b.masts) if (k.alive && k.host == bl) mastBreak(b, k);
    for (Body.Gun cn : b.cannons) if (cn.alive && cn.host == bl) cannonBreak(b, cn);
  }

  public static int sailTexIdx(Mast m, int si) {
    if (m.stx != null && si < m.stx.length && m.stx[si] >= 1) return (int) Math.min(m.stx[si], 3) - 1;                  // the yard chose this sail's cloth
    if (Sails.hasCust(m, si)) {
      double[][] v = m.cs[si].v; if (v.length == 3) return 2;
      double y0 = 1e18, y1 = -1e18; for (double[] p : v) { y0 = Math.min(y0, p[1]); y1 = Math.max(y1, p[1]); }
      double top = spanOf(v, y0, y1, true), bot = spanOf(v, y0, y1, false); double r = bot > 0.01 ? top / bot : 1; return r < 0.3 ? 2 : r < 0.85 ? 1 : 0;
    }
    return m.rig.equals("lateen") || m.rig.equals("jib") || m.rig.equals("staysail") || m.rig.equals("jibsail") ? 2 : m.rig.equals("gaff") ? 1 : 0;
  }
  static double spanOf(double[][] v, double y0, double y1, boolean top) {
    double lo = 1e18, hi = -1e18; boolean any = false;
    for (double[] p : v) { boolean ok = top ? p[1] <= y0 + 0.2 * (y1 - y0) + 1e-6 : p[1] >= y1 - 0.2 * (y1 - y0) - 1e-6; if (ok) { any = true; lo = Math.min(lo, p[0]); hi = Math.max(hi, p[0]); } }
    return any ? hi - lo : 0;
  }
  public static double[][] sailHolePoly(double[][] s, double[] hl) {
    double[] bb = Cut.bbOf(s); double cx = bb[0] + hl[0] * (bb[2] - bb[0]), cy = bb[1] + hl[1] * (bb[3] - bb[1]), r = hl[2] != 0 ? hl[2] : 4, sd = hl[3] != 0 ? hl[3] : 0.5; double[][] pts = new double[16][];
    double ax = hl.length > 7 ? hl[5] : 1, ay = hl.length > 7 ? hl[7] : 1, an = hl.length > 7 ? hl[6] : 0, gm = 1;
    if (hl.length > 10 && hl[9] > 0) gm = Math.min(hl[10], 1 + hl[9] * Math.max(0, W().t - hl[8]));       // the wind and fire widen it
    double ca = Math.cos(an), sa = Math.sin(an);
    for (int i = 0; i < 16; i++) { double a = (i / 16.0) * 6.2832, j = 0.72 + 0.4 * Math.abs(Math.sin(sd * 57 + i * 2.3)); double px = Math.cos(a) * r * ax * j * gm, py = Math.sin(a) * r * ay * j * gm; pts[i] = new double[] { cx + px * ca - py * sa, cy + px * sa + py * ca }; }
    return convexHull(pts);
  }
  static double[][] mapL(double[][] P, java.util.function.Function<double[], double[]> L) { double[][] r = new double[P.length][]; for (int i = 0; i < P.length; i++) r[i] = L.apply(P[i]); return r; }
  public static ArrayList<DebPiece> clothPieces(Body b, Mast k, List<double[][]> sails, java.util.function.Function<double[], double[]> L) {
    ArrayList<DebPiece> out = new ArrayList<>(); for (int si = 0; si < sails.size(); si++) out.addAll(clothPieces(b, k, sails, L, si)); return out;
  }
  /** the cloth left of sail `si` after its holes, as pieces */
  public static ArrayList<DebPiece> clothPieces(Body b, Mast k, List<double[][]> sails, java.util.function.Function<double[], double[]> L, int only) {
    ArrayList<DebPiece> out = new ArrayList<>();
    for (int si = only; si <= only && si < sails.size(); si++) {
      double[][] sp = sails.get(si); if (sp == null || sp.length < 3) continue; ArrayList<double[][]> pcs = new ArrayList<>(); pcs.add(convexHull(mapL(sp, L)));
      for (double[] hl : k.holes) {
        if ((hl.length > 4 ? hl[4] : 0) != si || pcs.size() > 60) continue;
        double[][] h = mapL(sailHolePoly(sp, hl), L); ArrayList<double[][]> nx = new ArrayList<>();
        for (double[][] q : pcs) { if (satGap(q, h) >= -0.2) nx.add(q); else for (double[][] r : Cut.convexDiff(q, h)) if (Math.abs(polyArea(r)) > 0.6) nx.add(r); }
        pcs = nx;
      }
      for (double[][] q : pcs) { DebPiece d = new DebPiece(); d.pts = q; d.mat = "cloth"; d.cl = sailTexIdx(k, si); d.tint = k.sct != null && si < k.sct.length && k.sct[si] != null && k.sct[si].length >= 3 ? k.sct[si] : null; out.add(d); }
    }
    return out;
  }
  static final double[][] ART = { { 295, 149, 153, 89 }, { 84, 35, 41, 21 } };        // CANNON_ART: nest, top: {w, h, px, py}
  public static ArrayList<DebPiece> mastFitPieces(Mast k, java.util.function.Function<double[], double[]> L) { return mastFitPieces(k, L, -1); }
  /** the crosstrees and nests of a mast; above >= 0: only those higher than that above the deck */
  public static ArrayList<DebPiece> mastFitPieces(Mast k, java.util.function.Function<double[], double[]> L, double above) {
    ArrayList<DebPiece> out = new ArrayList<>(); double rot = k.phi, c = Math.cos(rot), sn = Math.sin(rot);
    java.util.function.BiFunction<Double, Double, double[]> R = (x, y) -> new double[] { k.x + (x - k.x) * c - (y - k.y) * sn, k.y + (x - k.x) * sn + (y - k.y) * c };
    Timbers.Timber mtb = Timbers.timberOf(k.wood); double[] YARD = mtb != null ? new double[] { mtb.col[0] * 0.62, mtb.col[1] * 0.62, mtb.col[2] * 0.62 } : new double[] { 84, 58, 34 };
    for (Rig.XtPt x : Rig.xtPts(k)) {
      if (above >= 0 && k.y - x.y <= above) continue;
      String key = x.nest ? "nest" : "top"; double[] A = x.nest ? ART[0] : ART[1]; double wpx = x.nest ? Math.max(2 * x.w, (k.pw != 0 ? k.pw : 7) * 5) : 2 * x.w, s = wpx / A[0];
      double hh = (A[1] - A[3]) * s, up = A[3] * s, hw = (A[0] - A[2]) * s, lw = A[2] * s;
      double[] p0 = R.apply(k.x, x.y), W0 = L.apply(p0), W1 = L.apply(new double[] { p0[0] - sn, p0[1] + c }); double dl = Jx.hypot(W1[0] - W0[0], W1[1] - W0[1]); if (dl == 0) dl = 1;
      double[][] q = { { -lw, -up }, { hw, -up }, { hw, hh }, { -lw, hh } }; double[][] pts = new double[4][]; for (int i = 0; i < 4; i++) pts[i] = L.apply(R.apply(k.x + q[i][0], x.y + q[i][1]));
      DebPiece d = new DebPiece(); d.pts = pts; d.mat = "wreck"; d.tint = YARD; Pic pc = new Pic(); pc.key = key; pc.x = W0[0]; pc.y = W0[1]; pc.dx = (W1[0] - W0[0]) / dl; pc.dy = (W1[1] - W0[1]) / dl; pc.s = s; d.pic = pc; out.add(d);
    }
    return out;
  }
  public static void mastBreak(Body b, Mast k) {
    if (!k.alive) return; World S = W(); k.alive = false; b.dirty = true;
    java.util.function.Function<double[], double[]> L = p -> b.worldOf(p[0], p[1]);
    Sails.Shape sh = Sails.mastShape(k, b.facing, S.t, S.wind, false); ArrayList<DebPiece> pieces = new ArrayList<>();
    if (!Sails.isRopeSail(k)) { DebPiece d = new DebPiece(); d.pts = mapL(sh.pole, L); d.mat = "wreck"; pieces.add(d); }
    if (!Sails.isRopeSail(k) && !Sails.isFixed(k)) pieces.addAll(mastFitPieces(k, L));
    if (!k.sailGone) pieces.addAll(clothPieces(b, k, sh.sails, L));
    double[] c = L.apply(Sails.mastCom(k, b.facing)); S.fx(c[0], c[1], 0.8, 0.3, "255;190;90");
    int idx = b.masts.indexOf(k);
    Body deb = spawnDebris(b, pieces, c, 16);
    if (deb != null) { deb.vx += k.phi * 80; deb.w += k.phi * 1.2; }
    cutRopes(b, rp -> rp.mm != null && rp.mm.contains(idx), c, k, deb);
    S.splash(c[0], 4, 3);
    if (b.player) S.say(Math.abs(k.phi) > Sails.PHI_BREAK ? "The mast has toppled!" : "Mast shot away!");
  }
  /** the mast is shot through at the hit point: everything above falls (top part of the pole, crosstrees, sails, rigging) and a stump stays; a hit near the foot takes the whole mast */
  public static void mastCut(Body b, Mast k, double hx, double hy) {
    if (!k.alive) return; if (Sails.isRopeSail(k) || Sails.isFixed(k)) { mastBreak(b, k); return; }
    double[] l = b.localOf(hx, hy); double top = k.cutH > 0 ? k.cutH : k.h, cutH = k.y - l[1];
    if (cutH < k.h - 2) Flags.shootAway(k);
    if (cutH < Math.max(14, k.h * 0.12)) { mastBreak(b, k); return; }
    if (cutH >= top - 3) cutH = top - 3; if (top < 17) { mastBreak(b, k); return; }
    World S = W(); java.util.function.Function<double[], double[]> L = p -> b.worldOf(p[0], p[1]);
    Sails.Shape sh = Sails.mastShape(k, b.facing, S.t, S.wind, false); ArrayList<DebPiece> pieces = new ArrayList<>();
    double[][] P = sh.pole; double t = cutH / k.h, y0 = k.cutH > 0 ? k.cutH / k.h : 1;
    double[] cl = { P[0][0] + (P[3][0] - P[0][0]) * t, P[0][1] + (P[3][1] - P[0][1]) * t }, cr = { P[1][0] + (P[2][0] - P[1][0]) * t, P[1][1] + (P[2][1] - P[1][1]) * t };
    DebPiece d = new DebPiece(); d.pts = mapL(new double[][] { cl, cr, P[2], P[3] }, L); d.mat = "wreck"; pieces.add(d);
    pieces.addAll(mastFitPieces(k, L, cutH));
    if (!k.sailGone) pieces.addAll(clothPieces(b, k, sh.sails, L));
    double[] c = { hx, hy }; S.fx(c[0], c[1], 0.8, 0.3, "255;190;90");
    int idx = b.masts.indexOf(k); java.util.function.Predicate<Body.RopeRt> cutP = rp -> rp.mm != null && rp.mm.contains(idx) || (rp.ea != null && "sail".equals(rp.ea.t) && rp.ea.mi == idx) || (rp.eb != null && "sail".equals(rp.eb.t) && rp.eb.mi == idx);
    Body deb = spawnDebris(b, pieces, c, 16); if (deb != null) { deb.vx += k.phi * 80; deb.w += k.phi * 1.2; }
    cutRopes(b, cutP, c, k, deb);
    k.cutH = cutH; k.sailGone = true; k.hp = Math.max(1, k.maxHp * 0.35); b.dirty = true; b.rigDirty = true;
    if (b.player) S.say("The mast was shot through!");
  }
  /** a hit on a mast that may cut it at (hx, hy) */
  public static void hitMastAt(Body b, Mast k, double dmg, double hx, double hy) { k.hp -= dmg; if (k.hp <= 0) mastCut(b, k, hx, hy); }
  /** a fallen sail rips in two along a slanted line through its middle */
  static List<ArrayList<DebPiece>> tearHalves(ArrayList<DebPiece> pcs) {
    ArrayList<ArrayList<DebPiece>> r = new ArrayList<>(); if (pcs.isEmpty()) return r;
    double cx = 0, cy = 0; int n = 0; for (DebPiece d : pcs) for (double[] p : d.pts) { cx += p[0]; cy += p[1]; n++; } cx /= n; cy /= n;
    double a = 1.2 + Rng.random() * 0.8, nx = Math.cos(a), ny = Math.sin(a), tx = -ny, ty = nx, off = (Rng.random() - 0.5) * 40, B = 4000;
    double ox = cx + nx * off, oy = cy + ny * off;
    double[][] sideA = { { ox - tx * B, oy - ty * B }, { ox + tx * B, oy + ty * B }, { ox + tx * B + nx * B, oy + ty * B + ny * B }, { ox - tx * B + nx * B, oy - ty * B + ny * B } };
    double[][] sideB = { { ox - tx * B, oy - ty * B }, { ox + tx * B, oy + ty * B }, { ox + tx * B - nx * B, oy + ty * B - ny * B }, { ox - tx * B - nx * B, oy - ty * B - ny * B } };
    for (double[][] cut : new double[][][] { sideA, sideB }) {
      ArrayList<DebPiece> half = new ArrayList<>();
      for (DebPiece d : pcs) for (double[][] q : Cut.convexDiff(d.pts, cut)) if (Math.abs(polyArea(q)) > 20) { DebPiece e = new DebPiece(); e.pts = q; e.mat = d.mat; e.cl = d.cl; e.tint = d.tint; half.add(e); }
      if (!half.isEmpty()) r.add(half);
    }
    return r;
  }
  public static void sailBreak(Body b, Mast k) {
    if (!k.alive || k.sailGone) return; World S = W(); java.util.function.Function<double[], double[]> L = p -> b.worldOf(p[0], p[1]);
    Sails.Shape sh = Sails.mastShape(k, b.facing, S.t, S.wind, false); ArrayList<ArrayList<DebPiece>> per = new ArrayList<>(); for (int si = 0; si < sh.sails.size(); si++) per.add(clothPieces(b, k, sh.sails, L, si));
    k.sailGone = true; b.dirty = true; int idx = b.masts.indexOf(k); double[] c = L.apply(Sails.mastCom(k, b.facing)); S.fx(c[0], c[1], 0.7, 0.3, "240;235;220");
    cutRopes(b, rp -> (rp.ea != null && "sail".equals(rp.ea.t) && rp.ea.mi == idx) || (rp.eb != null && "sail".equals(rp.eb.t) && rp.eb.mi == idx), c);
    for (ArrayList<DebPiece> pcs : per) for (ArrayList<DebPiece> half : tearHalves(pcs)) spawnDebris(b, half, c, 10 + Rng.random() * 4, 0.5 + Rng.random() * 0.8);       // every sail falls on its own, in a couple of ragged rags
    if (b.player) S.say("The sails are shot to ribbons!");
  }
  /** the yard of sail yi is shot through: the sail comes down with it and hangs, bunched, from the ropes tied at its lower corners; it draws next to nothing now */
  public static void yardBreak(Body b, Mast k, int yi, double bx, double by) {
    if (!k.alive || Sails.ybrAt(k, yi)) return; World S = W(); int n = Math.max(Math.max(yi + 1, k.ybr != null ? k.ybr.length : 0), k.tiers);
    boolean[] y = k.ybr != null && k.ybr.length == n ? k.ybr.clone() : java.util.Arrays.copyOf(k.ybr != null ? k.ybr : new boolean[0], n); y[yi] = true; k.ybr = y; b.dirty = true; b.rigDirty = true;
    S.fx(bx, by, 0.5, 0.3, "255;220;160"); if (b.player) S.say("A yard is shot through, the sail comes down!");
  }
  /** one sail of a mast is shot to ribbons (worn through, or more hole than cloth): it falls in rags, the sheets tied to its corners are cut, the other sails stay and keep drawing */
  public static void sailBreakOne(Body b, Mast k, int si) {
    if (!k.alive || k.sailGone) return; World S = W(); java.util.function.Function<double[], double[]> L = p -> b.worldOf(p[0], p[1]);
    Sails.Shape sh = Sails.mastShape(k, b.facing, S.t, S.wind, false); if (si < 0 || si >= sh.sails.size() || Sails.goneAt(k, si)) return;
    ArrayList<DebPiece> pcs = clothPieces(b, k, sh.sails, L, si); int n = sh.sails.size();
    boolean[] g = k.sgone != null && k.sgone.length == n ? k.sgone.clone() : new boolean[n]; g[si] = true; k.sgone = g;
    int left = 0; for (boolean v : g) if (!v) left++; if (left == 0) k.sailGone = true;
    for (int i = k.holes.size() - 1; i >= 0; i--) if ((k.holes.get(i).length > 4 ? (int) k.holes.get(i)[4] : 0) == si) k.holes.remove(i);
    Sails.syncTear(k); b.dirty = true; b.rigDirty = true; int idx = b.masts.indexOf(k);
    double[][] cn = si < sh.corners.size() ? sh.corners.get(si) : new double[0][]; double[] c = L.apply(Sails.mastCom(k, b.facing)); if (!pcs.isEmpty()) { double[] q = pcs.get(0).pts[0]; c = q; }
    S.fx(c[0], c[1], 0.6, 0.3, "240;235;220");
    cutRopes(b, rp -> { for (Body.End e : new Body.End[] { rp.ea, rp.eb }) if (e != null && !e.h && "sail".equals(e.t) && e.mi == idx) { double[] q = Rig.ropeEndLocal(b, e); for (double[] cp : cn) if (Jx.hypot(cp[0] - q[0], cp[1] - q[1]) <= Rig.CORNER_TOL + 4) return true; } return false; }, c);
    for (ArrayList<DebPiece> half : tearHalves(pcs)) spawnDebris(b, half, c, 10 + Rng.random() * 4, 0.5 + Rng.random() * 0.8);
    if (b.player) S.say(left == 0 ? "The sails are shot to ribbons!" : "A sail is shot to ribbons!");
  }
  public static void cannonBreak(Body b, Body.Gun cn) {
    if (!cn.alive) return; if (System.getenv("CP_GUNTRACE") != null) new Throwable("gun break").printStackTrace(System.out); cn.alive = false; b.dirty = true;
    Cannon t = CANNONS[cn.type]; double len = cn.band != Design.NOBAND ? bandBarrel(t, cn.aim) : t.len; double[] p = b.cannonPos(cn); double a = cn.aim * RAD, dx = Math.cos(a), dy = Math.sin(a), nx = -dy, ny = dx, w = t.wid / 2;
    W().fx(p[0], p[1], 0.9, 0.3, "255;160;60");
    DebPiece d = new DebPiece(); d.mat = "metal";
    d.pts = new double[][] { { p[0] - dx * 7 + nx * w, p[1] - dy * 7 + ny * w }, { p[0] + dx * len + nx * (w - 1), p[1] + dy * len + ny * (w - 1) }, { p[0] + dx * len - nx * (w - 1), p[1] + dy * len - ny * (w - 1) }, { p[0] - dx * 7 - nx * w, p[1] - dy * 7 - ny * w } };
    ArrayList<DebPiece> l = new ArrayList<>(); l.add(d); spawnDebris(b, l, p, 14, 0.12);       // a wrecked gun drops where it stood: it is not thrown (a full kick sent it flying)
  }
  static final double RAD = Math.PI / 180;

  // ---------------------------------------------------------------- damage
  static double orOne(double v) { return Jx.tr(v) ? v : 1; }
  public static void hitBlock(Body b, Blk bl, double dmg, double[] at) {
    bl.hp -= dmg * orOne(Timbers.fx(Timbers.woodFx(bl.mat, bl.wood), "shock")); b.dirty = true;
    if (b.hang != null) for (Body.Hang h : b.hang) if (h.blocks.contains(bl)) h.t = Math.min(h.t, 0.08);
    if (bl.hp <= 0) {
      if (at == null && bl.area > BIG_BLOCK) { double[][] P = b.worldPts(bl); double[] g = polyCentroid(P), V = P[(int) Math.floor(Rng.random() * P.length)]; at = new double[] { V[0] + (g[0] - V[0]) * 0.25, V[1] + (g[1] - V[1]) * 0.25 }; }
      destroyBlock(b, bl, at);
    }
    double f = hullFrac(b); boolean any = false; for (Blk k : b.blocks) if (k.alive) { any = true; break; }
    if (!b.sunk && !b.debris && (f < (b.team == 0 ? 0.2 : 0.35) || !any)) sinkBody(b);
  }
  public static void hitMast(Body b, Mast k, double dmg) { k.hp -= dmg; if (k.hp <= 0) mastBreak(b, k); }
  public static void hitCannon(Body b, Body.Gun c, double dmg) { c.hp -= dmg; if (c.hp <= 0) cannonBreak(b, c); }

  // ---------------------------------------------------------------- fire
  static double[] fireCentre(Body b, Body.Fire f) {
    if (f.kind.equals("block")) { double x = 0, y = 0; double[][] w = b.worldPts((Blk) f.ref); for (double[] q : w) { x += q[0]; y += q[1]; } return new double[] { x / w.length, y / w.length }; }
    if (f.kind.equals("mast")) { Mast m = (Mast) f.ref; return b.worldOf(m.x, m.y - m.h * 0.4); }
    return b.cannonPos((Body.Gun) f.ref);
  }
  /** iron does not burn: a block of iron, and every gun (iron or bronze barrel), never catches fire */
  static boolean noFuel(String kind, Object ref) {
    if (kind.equals("cannon")) return true;
    if (kind.equals("block")) { int w = ((Blk) ref).wood; if (w >= 0 && w < Timbers.STRUCT_MATS.size()) return Timbers.STRUCT_MATS.get(w).iron; }
    return false;
  }
  public static void ignite(Body b, String kind, Object ref, double[] spec) {
    if (noFuel(kind, ref)) return;
    for (Body.Fire f : b.fires) if (f.ref == ref) { f.t = Math.min(f.t, f.life * 0.3); return; }
    if (b.fires.size() >= 16) return;
    Body.Fire f = new Body.Fire(); f.kind = kind; f.ref = ref; f.spec = spec; f.t = 0; f.life = spec[0]; f.sp = Rng.random() * spec[3]; f.acc = 0; b.fires.add(f);
  }
  public static boolean fireAlive(Body.Fire f) { if (f.ref instanceof Blk) return ((Blk) f.ref).alive; if (f.ref instanceof Mast) return ((Mast) f.ref).alive; return ((Body.Gun) f.ref).alive; }
  static double refMaxHp(Body.Fire f) { if (f.ref instanceof Blk) return ((Blk) f.ref).maxHp; if (f.ref instanceof Mast) return ((Mast) f.ref).maxHp; return ((Body.Gun) f.ref).maxHp; }
  static double clamp2(double v, double a, double b) { return Math.max(a, Math.min(b, v)); }
  /** how strong a fire is: it needs a moment to take hold, burns at full strength for a while, then dies down */
  static double fireStrength(Body.Fire f) { double age = f.t / Math.max(0.01, f.life); return Math.min(1, f.t / 2.5) * (age < 0.4 ? 1 : Math.max(0.25, 1 - (age - 0.4) / 0.6 * 0.75)); }
  static double outerRadius(double[][] w, double cx, double cy) { double r = 0; for (double[] q : w) r = Math.max(r, Jx.hypot(q[0] - cx, q[1] - cy)); return r; }
  /** the fire looks for fuel: the chance for each thing near it falls with the gap, is higher above it (flames climb) and downwind, follows how flammable it is
   *  (sails and masts burn easily, charred wood hardly), and is nothing under the sea and low above it where the spray keeps it wet */
  static void spread(Body b, Body.Fire f, double[] c, World S) {
    double inten = fireStrength(f), R = f.spec[2] * (0.55 + 0.45 * inten), wind = S.wind.dir * S.wind.speed, srcR;
    if (f.kind.equals("block")) srcR = outerRadius(b.worldPts((Blk) f.ref), c[0], c[1]); else if (f.kind.equals("mast")) srcR = ((Mast) f.ref).h * 0.3; else srcR = 14;
    int lit = 0;
    for (Blk bl : new ArrayList<>(b.blocks)) {
      if (lit >= 2) return; if (!bl.alive || bl == f.ref || burning(b, bl) || noFuel("block", bl)) continue;
      double[][] w = b.worldPts(bl); double x = 0, y = 0; for (double[] q : w) { x += q[0]; y += q[1]; } x /= w.length; y /= w.length;
      double flam = orOne(Timbers.fx(Timbers.woodFx(bl.mat, bl.wood), "flam")) * (bl.charred ? 0.12 : 1);
      if (tryCatch(f, c, srcR, x, y, outerRadius(w, x, y), R, flam, wind, S)) { ignite(b, "block", bl, f.spec); lit++; }
    }
    for (Mast m : b.masts) {
      if (lit >= 2) return; if (!m.alive || m == f.ref || burning(b, m)) continue; double[] mc = b.worldOf(m.x, m.y - m.h * 0.4);
      if (tryCatch(f, c, srcR, mc[0], mc[1], m.h * 0.3, R, 2.2, wind, S)) { ignite(b, "mast", m, f.spec); lit++; }                 // sails and tarred rigging
    }
  }
  static boolean burning(Body b, Object ref) { for (Body.Fire g : b.fires) if (g.ref == ref) return true; return false; }
  static boolean tryCatch(Body.Fire f, double[] c, double srcR, double tx, double ty, double tr, double R, double flam, double wind, World S) {
    double dx = tx - c[0], dy = ty - c[1], d = Jx.hypot(dx, dy), gap = Math.max(0, d - 0.6 * (srcR + tr)); if (gap >= R) return false;
    double sea = S.surfaceY(tx); if (ty > sea) return false; double wet = ty > sea - 30 ? 0.4 : 1;
    double up = d < 1 ? 0 : -dy / d, dirF = up >= 0 ? 1 + 0.7 * up : 1 + 0.65 * up, windF = Math.max(0.6, Math.min(1.5, 1 + 0.35 * wind * Math.signum(dx)));
    double p = 0.38 * flam * Math.pow(1 - gap / R, 1.2) * dirF * windF * wet * fireStrength(f);
    return Rng.random() < p;
  }
  public static void updateFires(Body b, double dt) {
    if (b.fires == null || b.fires.isEmpty()) return;
    if (b.debris || b.sunk) { b.fires = new ArrayList<>(); return; }
    World S = W(); ArrayList<Body.Fire> keep = new ArrayList<>(), snap = new ArrayList<>(b.fires);
    for (Body.Fire f : snap) {
      if (!fireAlive(f)) continue;
      double[] c = fireCentre(b, f);
      if (c[1] > S.surfaceY(c[0]) + 4) { S.fx(c[0], S.surfaceY(c[0]), 0.5, 0.5, "200;210;220"); continue; }
      f.t += dt; double dmg = refMaxHp(f) * f.spec[1] / f.life * dt;
      if (f.kind.equals("block")) hitBlock(b, (Blk) f.ref, dmg * orOne(Timbers.fx(Timbers.woodFx(((Blk) f.ref).mat, ((Blk) f.ref).wood), "flam")), null);
      else if (f.kind.equals("mast")) hitMast(b, (Mast) f.ref, dmg * 1.2); else hitCannon(b, (Body.Gun) f.ref, dmg);
      if (!fireAlive(f)) continue;
      f.acc += dt;
      { double env = Math.min(1, f.t / 0.9) * Math.min(1, Math.max(0, (f.life - f.t) / (f.life * 0.2 + 0.001))); if (S.flames.size() < 80) S.flames.add(new double[] { c[0], c[1], clamp2(0.6 + f.spec[1], 0.7, 1.6) * (0.35 + 0.65 * env), dt }); }
      if (f.acc > 0.22) { f.acc = 0; Rng.random(); Rng.random(); Rng.random(); Rng.random(); }      // the game's random numbers stay as they were; the flames are drawn by cp.draw.Fx
      f.sp += dt;
      if (f.sp >= f.spec[3]) { f.sp = 0; if (f.t < f.life * 0.75) spread(b, f, c, S); }
      if (f.t < f.life) keep.add(f); else if (f.ref instanceof Blk) ((Blk) f.ref).charred = true;       // burnt out: charred wood does not catch again easily
    }
    ArrayList<Body.Fire> nf = new ArrayList<>(); for (Body.Fire g : b.fires) if (keep.contains(g) || !snap.contains(g)) nf.add(g); b.fires = nf;
  }
  // ---------------------------------------------------------------- powder-keg mines
  /** a keg goes over the side at (x, y); dir = +1 to the right, -1 to the left; a crewman threw it */
  public static void throwKeg(Body by, double x, double y, int dir) {
    World S = W(); World.Mine m = new World.Mine(); m.x = x; m.y = y; m.vx = dir * (60 + 40 * Rng.random()) + by.vx; m.vy = -90 - 40 * Rng.random() + by.vy; m.w = dir * (2 + 2 * Rng.random()); m.team = by.team; m.by = by; S.mines.add(m);
  }
  static final double MINE_TRIGGER = 26, MINE_LIFE = 240;
  public static void updateMines(double dt) {
    World S = W(); if (S.mines.isEmpty()) return; dt = Math.min(dt, 0.05); Ammo mineAm = new Ammo("Powder keg mine", "BallBarrel", 1, 0, 1, 1, 1); mineAm.blast = Data.MINE_BLAST;
    for (java.util.Iterator<World.Mine> it = S.mines.iterator(); it.hasNext(); ) {
      World.Mine m = it.next(); m.t += dt;
      if (!m.floating) { m.vy += PXG * dt; m.x += m.vx * dt; m.y += m.vy * dt; m.rot += m.w * dt; double sy = S.surfaceY(m.x); if (m.y >= sy && m.vy > 0) { m.floating = true; m.y = sy; m.vx *= 0.15; m.vy = 0; m.w *= 0.2; S.splash(m.x, 6, 3); } }
      else { double sy = S.surfaceY(m.x); m.vx *= Math.pow(0.5, dt); m.x += m.vx * dt; m.y = sy + 2 + Math.sin(m.t * 2.3 + m.x * 0.05) * 1.5; m.rot = Math.sin(m.t * 1.7 + m.x * 0.03) * 0.25; }
      if (m.t > MINE_LIFE) { it.remove(); continue; }
      boolean go = false;
      if (m.floating || m.t > 0.4) for (Body b : S.bodies) {
        if (b.debris || b.sunk || b.team == m.team && b == m.by) continue; if (b.team == m.team && !S.vs) continue;
        if (Math.abs(b.x - m.x) > (b.rad != 0 ? b.rad : 250) + 60) continue;
        for (Blk bl : b.blocks) { if (!bl.alive) continue; double[] g = b.worldOf(bl.gx, bl.gy); if (Math.abs(g[0] - m.x) < MINE_TRIGGER + 8 && Math.abs(g[1] - m.y) < MINE_TRIGGER + 14 && Geo.ptNearPoly(b.worldPts(bl), m.x, m.y, MINE_TRIGGER)) { go = true; break; } }
        if (go) break;
      }
      if (go) { it.remove(); explode(m.x, m.y, mineAm); S.fx(m.x, m.y, 1.8, 0.7, "255;190;90"); S.splash(m.x, 12, 7); }
    }
  }

  public static void updateBergs(double dt) { Bergs.update(dt); }
  /** throw `n` pellets of `am.pel` from (x, y) around the direction of (vx, vy), spread over am.cone degrees, a little slower or faster each */
  /** the pellets' drag against the load's: a big load (the Tsar's stones, the bombards' and mortars' shrapnel) must still carry, so it may be at most 1.4 x the ball's */
  public static double pelDragPub(Ammo am) { return pelDrag(am); }
  static double pelDrag(Ammo am) { double r = Ballistics.dragMul(am.pel) / Ballistics.dragMul(am); return am.kg >= 12 ? Math.min(r, 1.4) : r; }
  public static void scatter(List<Ball> out, double x, double y, double vx, double vy, Ammo am, int team, double dmul, double rShot, double k, int n) {
    double sp = Jx.hypot(vx, vy), a0 = Math.atan2(vy, vx); double[] look = BALL_LOOK.get("BallSmall"); double r = Math.max(3, rShot * 0.4);
    for (int i = 0; i < n; i++) {
      Ball p = new Ball(); double a = a0 + (Rng.random() - 0.5) * am.cone * RAD, v = sp * (0.8 + 0.25 * Rng.random());
      p.obj = "BallSmall"; p.x = x; p.y = y; p.vx = Math.cos(a) * v; p.vy = Math.sin(a) * v; p.r = r; p.mass = ballMass("BallSmall", r); p.team = team; p.ammo = am.pel; p.dmul = dmul; p.k = k * pelDrag(am);       // the gun's drag, with the pellet's own mass and size
      if (am.pelSkins != null) p.skin = am.pelSkins[(int) (Rng.random() * am.pelSkins.length) % am.pelSkins.length]; p.gated = true; p.ox = x; p.v0 = v; p.ev = Math.atan2(-p.vy, Math.abs(p.vx)); p.roll = 0; p.spin = 0; p.a0 = Rng.random() * 360; p.last = v; out.add(p);
    }
  }
  public static void explode(double x, double y, Ammo am) {
    World S = W(); S.fx(x, y, am.blast[0] / 55, 0.4, "255;170;60");
    if (am.smoke > 0) { String col = am.smoke >= 3 ? "165;165;165" : "175;195;70"; S.fx(x, y - 6, am.blast[0] / 35, 4.5, col); S.fx(x + 14, y - 14, am.blast[0] / 45, 6.5, col); }
    if (am.light > 0) S.fx(x, y, 3.2, am.light >= 2 ? 8 : 3.5, "255;248;200");
    if (Math.abs(y - S.surfaceY(x)) < 140) S.splash(x, 9, 5);
    double R = am.blast[0] + 60;
    for (Body b : new ArrayList<>(S.bodies)) {
      if (b.debris || b.sunk) continue;
      double dx = b.x - x, dy = b.y - y, l = Math.max(1, Jx.hypot(dx, dy)); if (l > R + Math.max(250, b.rad)) continue;
      for (int bi = 0; bi < b.blocks.size(); bi++) { Blk bl = b.blocks.get(bi); if (!bl.alive) continue; double[] g = b.worldOf(bl.gx, bl.gy); double d = Jx.hypot(g[0] - x, g[1] - y); if (d < R) hitBlock(b, bl, am.blast[1] * (1 - d / R), null); }
      for (Body.Gun c : b.cannons) { if (!c.alive) continue; double[] pv = b.cannonPos(c); double d = Jx.hypot(pv[0] - x, pv[1] - y); if (d < R) hitCannon(b, c, am.blast[1] * 1.4 * (1 - d / R)); }
      double fall = 1 - clamp(l / (R + 250), 0, 1);
      b.applyImpulse((dx / l) * am.blast[2] * 50 * fall, ((dy / l) * am.blast[2] - 0.4) * 50 * fall, x, y);
    }
  }
  static final class Hit { String kind; Body.Gun c; Mast k; Blk bl; double nx, ny, px, py; }
  /** ball vs a ship: cannons first, then masts, then hull blocks. true when something was hit */
  /** how much of a sail one ball hole wears out (1 = shot to ribbons): about thirty holes for a ball of the size of a 12-pounder */
  public static final double SAIL_TEAR = 0.035;
  // ---- the chance that a ball that crosses a mast really strikes it (the game is a side view: sideways the ball wanders, the mast is thin)
  public static double SIG_AZ = 0.012, SIG_WIND = 0.006, SIG_ELEV = 0.006, SIG_V = 0.04;      // rad (left/right gun error; per unit of wind speed; up/down gun error) and the relative muzzle speed variance (powder quality)
  /** P(hit) = [Phi((x_r - x_aim)/s_z) - Phi((x_l - x_aim)/s_z)] x [Phi((y_top - y_aim)/s_y) - Phi((y_bot - y_aim)/s_y)];
   *  s_z = R tan(s_azimuth + s_wind + s_roll); s_y = sqrt((R sec^2(phi) s_elev)^2 + (2 g R^2 / (v^3 cos^2(phi)) s_v)^2). Lengths in game pixels, g = PXG.
   *  x: sideways across the line of fire (the mast stands in the middle of the ship: x_aim = 0, the mast is as wide as its pole plus the ball), y: height above the mast's foot (y_aim = where the ball crosses the mast). */
  public static double mastP(Ball ball, Mast k, double u, double r) {
    if (!ball.gated) return 1; double R = Math.max(1, Math.abs(ball.x - ball.ox)), cph = Math.max(0.05, Math.cos(ball.ev)), v = Math.max(50, ball.v0);
    double sz = Math.max(1e-6, R * Math.tan(SIG_AZ + SIG_WIND * W().wind.speed + clamp(ball.roll, 0, 0.08)));
    double sy = Math.max(1e-6, Math.hypot(R / (cph * cph) * SIG_ELEV, 2 * PXG * R * R / (v * v * v * cph * cph) * SIG_V * v));
    double top = k.cutH > 0 ? k.cutH : k.h, pw = (k.pw != 0 ? k.pw : 7) / 2, hw = pw + (pw * 0.47 - pw) * clamp(u / k.h, 0, 1) + r;
    double pz = Jx.cdf(hw / sz) - Jx.cdf(-hw / sz), py = Jx.cdf((top - u) / sy) - Jx.cdf((0 - u) / sy);
    return clamp(pz * py, 0, 1);
  }
  /** the speed a ball keeps after it used up `hp` of its damage `dm` going through something (the energy it has left follows the damage left) */
  public static String lastKind = ""; public static ArrayList<String> HITLOG;
  /** shreds of cloth torn out of a sail by a ball: small rags that flutter and sink slowly, in the sail's own colour */
  static void clothShreds(Mast k, int si, double x, double y, double vx, double vy, double r) {
    World S = W(); if (S.spl.size() > Break.SPL_MAX - 30) return; double[] t = k.sct != null && si < k.sct.length && k.sct[si] != null && k.sct[si].length >= 3 ? k.sct[si] : new double[] { 255, 255, 255 };
    double[] col = { Math.round(238 * t[0] / 255 * 0.85), Math.round(230 * t[1] / 255 * 0.85), Math.round(208 * t[2] / 255 * 0.85) };
    int n = (int) clamp(4 + r * 0.6, 5, 14);
    for (int i = 0; i < n; i++) {
      World.Splinter q = new World.Splinter(); double sz = r * (0.25 + 0.5 * Rng.random()), a0 = Rng.random() * 6.28; int m = 3 + (int) (Rng.random() * 2); q.poly = new double[m][];
      for (int j = 0; j < m; j++) { double a = a0 + j * 6.2832 / m, rr = sz * (0.5 + Rng.random() * 0.7); q.poly[j] = new double[] { Math.cos(a) * rr * 1.4, Math.sin(a) * rr * 0.7 }; }
      double sp = 40 + Rng.random() * 160, an = Rng.random() * 6.28;
      q.x = x + (Rng.random() - 0.5) * r; q.y = y + (Rng.random() - 0.5) * r; q.vx = vx * 0.25 + Math.cos(an) * sp; q.vy = vy * 0.1 + Math.sin(an) * sp - 30; q.rot = Rng.random() * 6.28; q.w = (Rng.random() - 0.5) * 9;
      q.t = 0; q.life = 1.6 + Rng.random() * 1.6; q.col = col; q.edge = new double[] { col[0] * 0.8, col[1] * 0.8, col[2] * 0.8 }; q.drag = 2.2 + Rng.random() * 1.5; S.spl.add(q);
    }
  }
  // ---------------------------------------------------------------- how each shot tears cloth
  /** 0 round shot (clean hole that frays and widens), 1 chain (long slits along the seams), 2 bar (wide horizontal gash), 3 bomb (vertical ribbons), 4 crater (shell dropping through), 5 burn (carcass: widening ash holes), 6 rip-off (huge slow ball: the sail is torn off its corners), 7 net (canister / grape: a hail of small punctures that run together) */
  public static final double[] TEAR_MUL = { 1, 2.2, 2, 2.5, 4, 1.5, 3, 4 };
  static int tearStyle(Ball ball) {
    String n = ball.ammo != null && ball.ammo.name != null ? ball.ammo.name : "";
    switch (n) { case "Chain shot": return 1; case "Bar shot": return 2; case "Mortar bomb": return 3; case "Carcass shell": return 5; case "Rodman shot": case "Mallet shell": case "Jaivana shot": return 4; case "Canister shot": case "Grape shot": return 7; default: }
    return ball.r >= 20 ? 6 : 0;
  }
  /** a hole: {u, v, r, seed, sail, length, angle, width, born, growth/s, max growth} (length, width in units of r) */
  static void addHoles(Mast k, int si, int sty, double u, double v, double r, double sw, double sh) {
    double now = W().t, sd = Rng.random();
    switch (sty) {
      case 1: k.holes.add(new double[] { u, v, r, sd, si, 4.5, Math.PI / 2 + (Rng.random() - 0.5) * 1.1, 0.32, now, 0.1, 1.5 }); break;
      case 2: k.holes.add(new double[] { u, v, r, sd, si, 5.2, (Rng.random() - 0.5) * 0.4, 0.5, now, 0.1, 1.4 }); break;
      case 3: for (int i = 0; i < 4; i++) k.holes.add(new double[] { clamp(u + (i - 1.5) * 28 / Math.max(40, sw), 0.02, 0.98), clamp(v + (Rng.random() - 0.5) * 0.12, 0.02, 0.98), r * 0.6, Rng.random(), si, 3.6, Math.PI / 2 + (Rng.random() - 0.5) * 0.25, 0.3, now, 0.08, 1.4 }); break;
      case 4: k.holes.add(new double[] { u, v, r, sd, si, 2.4, Rng.random() * 3, 2.2, now, 0.05, 1.3 }); break;
      case 5: k.holes.add(new double[] { u, v, r, sd, si, 1, 0, 1, now, 0.35, 4 }); break;
      case 6: k.holes.add(new double[] { u, v, r, sd, si, 2.1, Rng.random() * 3, 1.8, now, 0.05, 1.3 }); break;
      case 7: for (int i = 0; i < 10; i++) k.holes.add(new double[] { clamp(u + (Rng.random() - 0.5) * 0.3, 0.02, 0.98), clamp(v + (Rng.random() - 0.5) * 0.3, 0.02, 0.98), r * (0.25 + 0.3 * Rng.random()), Rng.random(), si, 1, 0, 1, now, 0.5, 3 }); break;
      default: k.holes.add(new double[] { u, v, r, sd, si, 1, 0, 1, now, 0.08, 1.6 });
    }
  }
  /** a ball so big it takes the sail off its corners: the sheets and tacks tied to it go (stretch, then rip) */
  /** a ball through a sail at (lx, ly) in the hull's frame: where it goes through the place a sheet or tack is tied to a corner, that line is torn away and the corner falls free (the cloth hangs from what still holds) */
  public static void cornerHit(Body b, Mast k, int si, Sails.Shape sh, double lx, double ly, double r, double bx, double by, double vx, double vy) {
    if (si >= sh.corners.size()) return; double[][] cs = sh.corners.get(si); int mi = b.masts.indexOf(k);
    for (int j = 0; j < cs.length; j++) {
      if (Jx.hypot(cs[j][0] - lx, cs[j][1] - ly) > r * 1.1 + 9) continue; int have = k.ccut != null && si < k.ccut.length ? k.ccut[si] : 0; if ((have >> j & 1) != 0) continue;
      for (Body.RopeRt rp : b.ropes) if (rp.alive && rp.snap <= 0 && rp.corners != null) for (int[] c : rp.corners) if (c[0] == mi && c[1] == si && c[2] == j) { startRip(b, rp, bx, by, vx, vy, 0.12); break; }
      int[] cc = k.ccut != null && k.ccut.length == sh.sails.size() ? k.ccut.clone() : new int[sh.sails.size()]; cc[si] |= 1 << j; k.ccut = cc; b.dirty = true;
      if (b.player) W().say("A sail corner is torn loose!");
    }
  }
  static void cutSailCorners(Body b, Mast k, int si, double bx, double by, double vx, double vy) {
    int mi = b.masts.indexOf(k);
    for (Body.RopeRt rp : b.ropes) if (rp.alive && rp.snap <= 0 && rp.corners != null) for (int[] c : rp.corners) if (c[0] == mi && c[1] == si) { startRip(b, rp, bx, by, vx, vy, 0.12); break; }
  }
  // ---------------------------------------------------------------- ropes: they stretch, then rip
  /** a rope is hit at (x, y) by something moving (vx, vy): it stretches out along the push, then gives way */
  static void startRip(Body b, Body.RopeRt rp, double x, double y, double vx, double vy, double t) {
    double[] l0 = b.localOf(x, y), l1 = b.localOf(x + vx * 0.02, y + vy * 0.02); double dx = l1[0] - l0[0], dy = l1[1] - l0[1], d = Math.max(1e-6, Jx.hypot(dx, dy));
    rp.snap = rp.snapT = t; rp.hx = l0[0]; rp.hy = l0[1]; rp.px = dx / d; rp.py = dy / d;
  }
  /** gunfire strength of a rope: a strike with `energy` (the ball's damage left) takes energy / (ROPE_HP x gauge) of the rope's strength at that point (the ball is a chord of fixed width cut out of the rope's width); the thin ones go with one ball,
   *  a thick shroud takes several and in between it hangs weakened (the tension of the rig then tears it where it was hit). (lx, ly) in the ship's frame, (dx, dy) the way the ball flew */
  public static final double ROPE_HP = 14;
  public static void ropeStrike(Body b, Body.RopeRt rp, double lx, double ly, double dx, double dy, double energy) {
    if (!rp.alive || rp.snap > 0) return; double g = Rig.ropeGauge(b, rp), d = energy / (ROPE_HP * g), n = Math.max(1e-6, Jx.hypot(dx, dy));
    rp.hx = lx; rp.hy = ly; rp.px = dx / n; rp.py = dy / n; rp.dmg = Math.min(1.5, rp.dmg + d);
    double[] w = b.worldOf(lx, ly); W().fx(w[0], w[1], 0.12, 0.12, "230;210;160");
    if (rp.dmg >= 1 - 1e-9) { double[] w1 = b.worldOf(lx + rp.px, ly + rp.py); startRip(b, rp, w[0], w[1], (w1[0] - w[0]) * 400, (w1[1] - w[1]) * 400, 0.16 + 0.1 * Rng.random()); }
  }
  public static void updateRopes(double dt) {
    World S = W();
    for (Body b : S.bodies) { if (b.ropes.isEmpty() || b.debris || b.sunk) continue; checkRopes(b);
      for (Body.RopeRt rp : b.ropes) {
        if (!rp.alive || rp.snap <= 0) continue; rp.snap -= dt; if (rp.snap > 0) continue;
        double[] h = b.worldOf(rp.hx, rp.hy); S.fx(h[0], h[1], 0.25, 0.2, "230;210;160");
        dangle(b, rp, null, null, h, 0); dangle(b, rp, null, null, h, 1);       // the two torn halves hang from where they are still tied
        for (int i = 0; i < 6 && S.spl.size() < Break.SPL_MAX - 10; i++) {       // loose fibres
          World.Splinter q = new World.Splinter(); double a = Rng.random() * 6.28, l = 3 + Rng.random() * 6; q.poly = new double[][] { { 0, -0.5 }, { l, 0 }, { 0, 0.5 } };
          q.x = h[0]; q.y = h[1]; q.rot = a; q.vx = Math.cos(a) * (30 + 60 * Rng.random()); q.vy = Math.sin(a) * (30 + 60 * Rng.random()) - 15; q.w = (Rng.random() - 0.5) * 14; q.t = 0; q.life = 0.8 + Rng.random() * 0.8;
          q.col = new double[] { 190, 165, 115 }; q.edge = new double[] { 210, 190, 140 }; q.drag = 3; S.spl.add(q);
        }
      }
    }
  }
  static double passF(double dm, double hp) { return clamp(Math.sqrt(Math.max(0, dm - hp) / Math.max(1e-6, dm)), 0.35, 0.95); }
  // ---------------------------------------------------------------- shock of a huge ball
  /** a ball heavier than CLEAVE_MASS (Basilisk heavy shot 5, Heavy Rothman 7.9) does more than punch a hole: it breaks the hull girder; the reach follows its energy K = mass x speed^2 / 2 */
  public static final double CLEAVE_MASS = 6, CLEAVE_K1 = 4e7, CLEAVE_COST = 700, CLEAVE_HP = 0.35;
  public static boolean CLEAVE = true;
  /** a ball with enormous energy (the Heavy Rothman and its like) drives a vertical cleft through the hull where it lands: from the point of impact up and down, every plank in a strip as wide as the ball goes, as far as its energy pays for (each block costs a share of its strength), so a big enough ball cuts the ship in two */
  static void cleave(Body b, Ball ball, double hx, double hy, double vl) {
    if (!CLEAVE || b.debris || b.sunk) return; if (ball.mass < CLEAVE_MASS) return; double K = 0.5 * ball.mass * vl * vl;
    if (ball.torn == null) ball.torn = new HashSet<>(); List<Object> key = Arrays.asList("cleave", b); if (ball.torn.contains(key)) return; ball.torn.add(key);
    double budget = K / CLEAVE_COST, half = ball.r * 0.85, reach = ball.r * 2.2 * Math.sqrt(K / CLEAVE_K1), lx = b.localOf(hx, hy)[0], ly = b.localOf(hx, hy)[1];
    ArrayList<Blk> in = new ArrayList<>();
    for (Blk bl : b.blocks) { if (!bl.alive) continue; double mn = 1e18, mx = -1e18; for (double[] q : bl.pts) { mn = Math.min(mn, q[0]); mx = Math.max(mx, q[0]); } if (mx < lx - half || mn > lx + half) continue; in.add(bl); }
    in.sort((p, q) -> Double.compare(Math.abs(p.gy - ly), Math.abs(q.gy - ly)));
    int n = 0; double[] fxp = { hx, hy };
    for (Blk bl : in) { if (n >= 140 || Math.abs(bl.gy - ly) > reach) break; double cost = bl.hp * CLEAVE_HP; if (budget < cost) break; budget -= cost; destroyBlock(b, bl, null); n++; }
    if (n > 0) { W().fx(fxp[0], fxp[1], 1.6, 0.6, "255;200;110"); W().splash(fxp[0], 6, 4); if (b.player) W().say("The hull is split open!"); b.linkCheck = true; }
  }
  /** the chain, the bar and the blades of a joined shot sweep the air between their parts: along each of them test the same hit as for a ball (the first part still free to hit does the testing) */
  public static void linkedHits() {
    World S = W();
    for (Ball ball : new ArrayList<>(S.balls)) {          // a hit can add splinters and debris to the list while it is walked
      Linked k = ball.rig; if (k == null || k.sampler() != ball || ball.splashed) continue; double r0 = ball.r;
      done:
      for (double[] sg : k.segments()) {
        double len = Jx.hypot(sg[2] - sg[0], sg[3] - sg[1]); int ns = (int) Math.max(1, Math.ceil(len / (0.6 * k.rh))); ball.r = sg[4];
        for (int q = 0; q <= ns; q++) { ball.sx = sg[0] + (sg[2] - sg[0]) * q / ns; ball.sy = sg[1] + (sg[3] - sg[1]) * q / ns;
          for (Body b : new ArrayList<>(S.bodies)) { if (b.team == ball.team || b.debris || b.sunk) continue; if (ballHitsBody(ball, b)) { if (ball.team == 0 && !b.player) { World SS = W(); Factions.shotAt(SS, b, SS.player != null && SS.player.squad != null && SS.player.squad.target == b); } break done; } } }
      }
      ball.r = r0; ball.sx = ball.sy = Double.NaN;
    }
  }
  /** the gun whose OPEN port the point (x, y) lies in, if the ball is small enough to go through it: a port with no lid, or a lidded port while its gun is run out (a dummy port is always shut) */
  static Body.Gun portAt(Body b, double x, double y, double r) {
    for (Body.Gun c : b.cannons) { if (!c.alive || c.band == Design.NOBAND || c.band < 0 || c.band >= b.bands.size() || c.dummy) continue; Band bd = b.bands.get(c.band); Data.Cannon t = CANNONS[c.type]; if (t == null) continue;
      boolean open = bd.lid == 0 || bd.lid == 6 || bd.lid == 8 || ((bd.lid < 4 || bd.lid == 9) && c.outP > 0.5); if (!open) continue; double hs = Math.max(9, Data.portSize(t) / 2); double[] pv = b.cannonPos(c);
      if (r <= hs * 1.1 && Jx.hypot(x - pv[0], y - pv[1]) <= hs * 0.95) return c; }
    return null;
  }
  public static boolean ballHitsBody(Ball ball, Body b) {
    World S = W(); double bx = !Double.isNaN(ball.sx) ? ball.sx : ball.x, by = !Double.isNaN(ball.sx) ? ball.sy : ball.y, r = ball.r;
    double reach = (b.rad != 0 ? b.rad : 200) + 90; if (Math.abs(b.x - bx) > reach || Math.abs(b.y - by) > reach + 80) return false;
    if (!b.ropes.isEmpty()) for (Body.RopeRt rp : b.ropes) {
      if (!rp.alive) continue; double[][] ends = Rig.ropeLocalPts(b, rp); double[] p = b.worldOf(ends[0][0], ends[0][1]), q = b.worldOf(ends[1][0], ends[1][1]);
      if (distSeg(bx, by, p, q)[0] < r + 1.5) {
        if (ball.ropeRoll == null) ball.ropeRoll = new HashSet<>(); if (ball.ropeRoll.contains(rp)) continue; ball.ropeRoll.add(rp);
        if (rp.snap <= 0 && Rng.random() < ROPE_CUT_P * orOne(ball.ammo.rope)) { startRip(b, rp, bx, by, ball.vx, ball.vy, 0.16 + 0.1 * Rng.random()); S.fx(bx, by, 0.15, 0.15, "230;210;160"); }
      }
    }
    if (!b.masts.isEmpty()) {
      double cl = Math.cos(b.ang), sl = Math.sin(b.ang), dx = bx - b.x, dy = by - b.y, lx = dx * cl + dy * sl + b.cx, ly = -dx * sl + dy * cl + b.cy;
      for (Mast k : new ArrayList<>(b.masts)) {
        if (!k.alive) continue;
        if (!Sails.isFixed(k) && (Math.abs(lx - k.x) > k.h * 2.2 || ly > k.y || ly < k.y - k.h - 20)) continue;
        if (Sails.isFixed(k) && Math.abs(lx - k.x) > k.h * 2.2) continue;
        Sails.Shape shp = Sails.mastShape(k, b.facing, S.t, S.wind, false); List<double[][]> sls = shp.sails;
        for (int si = 0; si < sls.size(); si++) {
          double[][] sp = sls.get(si); List<Object> key = Arrays.asList(k, si);
          if (ball.torn != null && ball.torn.contains(key)) continue;
          if (pointInPolyAny(sp, lx, ly)) {      // cloth does not stop a ball: it goes through, a little slower, and one hole at a time wears the sail out
            if (ball.torn == null) ball.torn = new HashSet<>(); ball.torn.add(key); double th = Sails.sailThick(k, si);
            int sty = tearStyle(ball); double[] st = Sails.tearOf(k, sls.size()); st[si] = Math.min(1, st[si] + SAIL_TEAR * TEAR_MUL[sty] * clamp(ball.r / 8, 0.6, 2) / th + (sty == 6 ? 0.2 : 0)); Sails.syncTear(k);       // each sail wears on its own
            if (sty == 6) cutSailCorners(b, k, si, bx, by, ball.vx, ball.vy);
            clothShreds(k, si, bx, by, ball.vx, ball.vy, ball.r); double loss = clamp(0.06 * th * 8 / Math.max(4, ball.r), 0.015, 0.10); ball.vx *= 1 - loss; ball.vy *= 1 - loss;
            if (k.holes.size() < 64) { double[] bb = Cut.bbOf(sp); double uu = (lx - bb[0]) / Math.max(1, bb[2] - bb[0]), vv = (ly - bb[1]) / Math.max(1, bb[3] - bb[1]); addHoles(k, si, sty, uu, vv, ball.r * 0.95, (bb[2] - bb[0]), (bb[3] - bb[1])); }
            cornerHit(b, k, si, shp, lx, ly, ball.r, bx, by, ball.vx, ball.vy);
            if (k.alive && !k.sailGone && !Sails.goneAt(k, si) && (st[si] >= 1 || Sails.openFrac(k, si) >= 0.6)) sailBreakOne(b, k, si);
          }
        }
        if (shp.cloth != null && k.fl.shows() && (ball.torn == null || !ball.torn.contains(Arrays.asList(k, "flag"))) && pointInPolyAny(shp.flag, lx, ly)) {      // a flag is cloth too: the ball goes through it and leaves a hole; the cloth frays, and a flag hit often enough is gone
          if (ball.torn == null) ball.torn = new HashSet<>(); ball.torn.add(Arrays.asList(k, "flag")); double[] uv = shp.cloth.uvOf(lx, ly);
          Flags.strike(k, uv[0], uv[1], clamp(ball.r / (k.fl.ensign ? 15.0 : 4.2), 0.05, 0.35)); if (k.fl.tear >= 0.9) Flags.shootAway(k);
        }
        if (k.alive && !Sails.isRopeSail(k) && !Sails.isFixed(k)) for (double[] yd : shp.yards) {      // a yard (the spar a sail hangs from) is a thin stick across the mast: a ball that crosses it can break it, and the sail comes down with it
          int yi = (int) yd[5]; List<Object> yk = Arrays.asList(k, "yard" + yi); if (Sails.ybrAt(k, yi) || (ball.torn != null && ball.torn.contains(yk))) continue;
          double th = yd[4] != 0 ? yd[4] : 2.6; if (distSeg(lx, ly, new double[] { yd[0], yd[1] }, new double[] { yd[2], yd[3] })[0] > r + th / 2 + 0.5) continue;
          if (ball.torn == null) ball.torn = new HashSet<>(); ball.torn.add(yk);
          if (Rng.random() >= mastP(ball, k, k.y - ly, r)) continue;       // it crossed beside the spar, not through it
          double sc0 = clamp(ball.last / 650, 0.25, 2.6) * (ball.team == 1 ? 0.75 : 1), dm0 = ball.ammo.dmg * sc0 * 1.2 * orOne(ball.ammo.mast) * ball.dmul;
          double[] yh = k.ydmg != null && k.ydmg.length > yi ? k.ydmg : (k.ydmg = k.ydmg == null ? new double[Math.max(4, yi + 1)] : java.util.Arrays.copyOf(k.ydmg, yi + 1)); yh[yi] += dm0;
          if (yh[yi] >= Sails.yardHp(k, yi)) yardBreak(b, k, yi, bx, by);
        }
      }
    }
    Hit hit = null;
    for (Body.Gun c : b.cannons) {
      if (!c.alive) continue; double[] pv = b.cannonPos(c); double d = Jx.hypot(bx - pv[0], by - pv[1]);
      if (d < r + Math.max(15, CANNONS[c.type].wid * 0.5 + 6)) { hit = new Hit(); hit.kind = "cannon"; hit.c = c; hit.nx = (bx - pv[0]) / (d != 0 ? d : 1); hit.ny = (by - pv[1]) / (d != 0 ? d : 1); hit.px = pv[0]; hit.py = pv[1]; break; }
    }
    if (hit == null) for (Mast k : b.masts) {
      if (!k.alive || Sails.isRopeSail(k) || (ball.torn != null && ball.torn.contains(k))) continue;
      double[][] pole = Sails.mastShape(k, b.facing, 0, null, true).pole; double[][] w = new double[pole.length][]; for (int i = 0; i < w.length; i++) w[i] = b.worldOf(pole[i][0], pole[i][1]);
      double[] r2 = circlePoly(bx, by, r, normalizePoly(w));
      if (r2 != null) {
        double[] lm = b.localOf(bx, by);
        if (Rng.random() >= mastP(ball, k, k.y - lm[1], r)) { if (ball.torn == null) ball.torn = new HashSet<>(); ball.torn.add(k); continue; }      // it crossed the mast sideways-wide of it: goes on
        hit = new Hit(); hit.kind = "mast"; hit.k = k; hit.nx = r2[1]; hit.ny = r2[2]; hit.px = r2[3]; hit.py = r2[4]; break;
      }
    }
    double[] lb = hit == null ? b.localOf(bx, by) : null;      // the ball in the ship's own frame, to skip the blocks it cannot touch
    if (hit == null) for (Blk bl : b.blocks) {
      if (!bl.alive) continue; if (ball.skipR > 0 && ball.skipBody == b && Jx.hypot(bx - ball.ex0, by - ball.ey0) < ball.skipR) continue; double[] bc = bl.bound(); double ddx = lb[0] - bc[0], ddy = lb[1] - bc[1], rr = bc[2] + r + 2; if (ddx * ddx + ddy * ddy > rr * rr) continue;
      double[] r2 = circlePoly(bx, by, r, b.worldPts(bl));
      if (r2 != null) { hit = new Hit(); hit.kind = "block"; hit.bl = bl; hit.nx = r2[1]; hit.ny = r2[2]; hit.px = r2[3]; hit.py = r2[4]; break; }
    }
    if (hit == null) return false;
    if (hit.kind.equals("block")) { Body.Gun pg = portAt(b, hit.px, hit.py, r); if (pg != null) { double[] pv = b.cannonPos(pg), nn = { bx - pv[0], by - pv[1] }; double nl = Math.hypot(nn[0], nn[1]); hit.kind = "cannon"; hit.c = pg; hit.bl = null; hit.nx = nl > 1e-6 ? nn[0] / nl : 0; hit.ny = nl > 1e-6 ? nn[1] / nl : -1; hit.px = pv[0]; hit.py = pv[1]; } }      // the ball struck an open gun port: no planking there, it goes in and meets the gun behind
    if (hit.kind.equals("mast") && ball.ammo.blast == null && ball.ammo.fire == null) {       // a solid ball that breaks the mast goes through it (cut at the hit point), slowed
      double sc0 = clamp(ball.last / 650, 0.25, 2.6) * (ball.team == 1 ? 0.75 : 1), dm0 = ball.ammo.dmg * sc0 * 1.2 * orOne(ball.ammo.mast) * ball.dmul;
      if (hit.k.hp - dm0 <= 0) { double f = passF(dm0, hit.k.hp); if (ball.torn == null) ball.torn = new HashSet<>(); ball.torn.add(hit.k); hitMastAt(b, hit.k, dm0, hit.px, hit.py); ball.vx *= f; ball.vy *= f; S.fx(hit.px, hit.py, 0.4, 0.2, "255;230;170"); return false; }
    }
    if (hit.kind.equals("cannon") && ball.ammo.blast == null && ball.ammo.fire == null) {       // a gun the ball has the energy to destroy does not stop it either
      double sc0 = clamp(ball.last / 650, 0.25, 2.6) * (ball.team == 1 ? 0.75 : 1), dm0 = ball.ammo.dmg * sc0 * ball.ammo.can * ball.dmul;
      if (dm0 >= hit.c.hp) { double f = passF(dm0, hit.c.hp); hitCannon(b, hit.c, dm0); ball.vx *= f; ball.vy *= f; S.fx(hit.px, hit.py, 0.4, 0.2, "255;230;170"); return false; }
    }
    if (HITLOG != null) HITLOG.add(hit.kind + (hit.kind.equals("block") ? " hp " + (int) hit.bl.hp + "/" + (int) hit.bl.maxHp : ""));
    lastKind = hit.kind + (hit.kind.equals("cannon") ? " hp " + (int) hit.c.hp : hit.kind.equals("mast") ? " hp " + (int) hit.k.hp : ""); ball.hit = true; double mb = ball.mass; Ammo am = ball.ammo; double vbx = ball.vx, vby = ball.vy;
    double vrx = vbx - (b.vx - b.w * (hit.py - b.y)), vry = vby - (b.vy + b.w * (hit.px - b.x)), vn = vrx * hit.nx + vry * hit.ny;
    double scale = clamp(ball.last / 650, 0.25, 2.6) * (ball.team == 1 ? 0.75 : 1);
    if (vn < 0) {
      double rx = hit.px - b.x, ry = hit.py - b.y, rn = rx * hit.ny - ry * hit.nx, j = (-(1 + 0.3) * vn) / (1 / mb + 1 / b.M + (rn * rn) / b.I);
      ball.vx = vbx + (j * hit.nx) / mb; ball.vy = vby + (j * hit.ny) / mb; b.applyImpulse(-j * hit.nx * IMPACT, -j * hit.ny * IMPACT, hit.px, hit.py);
    }
    if (b.squad != null && b.squad.loose != null) b.squad.loose.jolt(clamp(scale, 0.3, 2.0) * 0.9);     // the whole ship shudders: candles and lamps rock
    if (hit.kind.equals("block") && b.player && ball.team != b.team) batteryHit(b, hit.px, hit.py, am.dmg * scale * am.hull * ball.dmul);
    if (am.blast != null) {
      explode(hit.px, hit.py, am);
      if (hit.kind.equals("block")) { Data.Mat mt = MATS.get(hit.bl.mat); double tf = Math.sqrt(clamp(hit.bl.maxHp / Math.max(1, hit.bl.area / 1000 * mt.hp), 0.5, 60)); Break.carveHull(b, Break.raggedShapes(hit.px, hit.py, am.blast[0] * 0.28 / tf, am.blast[0] * 0.22 / tf, 0, 9), 0); }
      ball.dead = true; return true;
    }
    if (am.fire != null) {
      double sc = scale;
      if (hit.kind.equals("cannon")) { hitCannon(b, hit.c, am.dmg * sc * am.can * ball.dmul); if (hit.c.alive) ignite(b, "cannon", hit.c, am.fire); }
      else if (hit.kind.equals("mast")) { hitMastAt(b, hit.k, am.dmg * sc * ball.dmul, hit.px, hit.py); if (hit.k.alive) ignite(b, "mast", hit.k, am.fire); }
      else {
        hitBlock(b, hit.bl, am.dmg * sc * am.hull * ball.dmul, new double[] { hit.px, hit.py }); Blk lg = hit.bl.alive ? hit.bl : null;
        if (lg == null) { double[] L = b.localOf(hit.px, hit.py); double bd = 1e18; for (Blk x : b.blocks) if (x.alive) { double d = Jx.hypot(x.gx - L[0], x.gy - L[1]); if (d < bd) { bd = d; lg = x; } } }
        if (lg != null && lg.alive) ignite(b, "block", lg, am.fire);
      }
      S.fx(hit.px, hit.py, 0.8, 0.35, "255;150;50"); ball.dead = true; return true;
    }
    if (hit.kind.equals("cannon")) hitCannon(b, hit.c, am.dmg * scale * am.can * ball.dmul);
    else if (hit.kind.equals("mast")) hitMast(b, hit.k, am.dmg * scale * 1.2 * orOne(am.mast) * ball.dmul);
    else {
      double dmFull = am.dmg * scale * am.hull * ball.dmul, hp0 = hit.bl.hp; cleave(b, ball, hit.px, hit.py, Jx.hypot(vbx, vby)); if (!hit.bl.alive) return false;
      double cross = Math.PI * ball.r * ball.r / Math.max(1, hit.bl.area), dm = dmFull * clamp(cross / 0.2, 0.1, 1);      // a small ball does not break a whole timber: it drills a deep local hole (the punch below takes the full energy) and the block only gives way once it is weakened
      hitBlock(b, hit.bl, dm, new double[] { hit.px, hit.py });
      if (!hit.bl.alive && dm - hp0 >= 0.25 * dm) {       // the block was smashed and the ball still has most of its energy: it goes on to the next one, slower (a heavy, fast ball cuts through a whole hull this way)
        double f = passF(dm, hp0); ball.hit = false; ball.vx = vbx * f; ball.vy = vby * f; S.fx(hit.px, hit.py, 0.5, 0.2, "255;230;170"); return false;
      }
      Break.punch(b, hit.bl, hit.px, hit.py, ball.r, vbx, vby, dmFull);
      if (Break.lastThrough && Break.lastLeft > 0.03) {       // it came out on the other side with energy left: it goes on (slower) and can hit what is behind
        double f = clamp(Math.sqrt(Break.lastLeft), 0.3, 0.95); ball.hit = false; ball.vx = vbx * f; ball.vy = vby * f;
        ball.ex0 = hit.px; ball.ey0 = hit.py; ball.skipR = Break.lastDepth + 2 * Break.lastRE + 2 * ball.r + 20; ball.skipBody = b; S.fx(hit.px, hit.py, 0.5, 0.2, "255;230;170"); return false;
      }
    }
    S.fx(hit.px, hit.py, 0.4, 0.2, "255;230;170"); return true;
  }

  // ---------------------------------------------------------------- batteries (the player's magazine)
  public static void batteryHit(Body b, double wx, double wy, double dmg) {
    if (b.batts.isEmpty()) return;
    double dx = wx - b.x, dy = wy - b.y, c = Math.cos(b.ang), sn = Math.sin(b.ang), lx = dx * c + dy * sn + b.cx, ly = -dx * sn + dy * c + b.cy;
    for (Body.Batt bt : b.batts) {
      if (lx < bt.x0 - 4 || lx > bt.x1 + 4 || ly < bt.y0 - 4 || ly > bt.y1 + 4) continue;
      bt.dmg += dmg;
      if (!bt.hole && Rng.random() < HOLE_P) { bt.hole = true; W().say("A battery was holed! Ammunition may be lost overboard"); W().fx(wx, wy, 0.5, 0.3, "255;200;90"); }
    }
  }
  static int pickLoss(double frac) {
    World S = W(); double tot = 0; double[] w = new double[AMMO_ITEMS.length];
    for (int i = 0; i < w.length; i++) { w[i] = S.inv[i] > 0 ? Math.pow(1 / AMMO_META[i][1], 1 - frac) : 0; tot += w[i]; }
    if (tot <= 0) return -1; double r = Rng.random() * tot;
    for (int i = 0; i < w.length; i++) { r -= w[i]; if (r <= 0) return i; }
    for (int i = 0; i < w.length; i++) if (w[i] > 0) return i; return -1;
  }
  public static void leakTick(Body b) {
    World S = W();
    for (Body.Batt bt : b.batts) {
      if (!bt.hole) continue; double frac = Math.min(1, bt.dmg / bt.hp);
      if (Rng.random() >= clamp(LEAK_BASE + 0.6 * frac, 0, 1)) continue;
      int i = pickLoss(frac); if (i < 0) continue;
      S.inv[i]--; S.hbDirty = true; S.say("Lost overboard: " + AMMO_ITEMS[i].name);
      double side = (bt.x0 + bt.x1) / 2 < b.cx ? bt.x0 : bt.x1; double[] w = b.worldOf(side, bt.y1);
      Lost l = new Lost(); l.obj = AMMO_ITEMS[i].obj; l.skin = AMMO_ITEMS[i].skin; l.x = w[0]; l.y = w[1]; l.vx = (side == bt.x0 ? -1 : 1) * 70 * (b.facing != 0 ? b.facing : 1); l.vy = -30; S.lost.add(l);
    }
  }
  public static void updateLost(double dt) {
    World S = W();
    for (Lost l : S.lost) {
      l.t += dt; l.vy += PXG * dt; l.x += l.vx * dt; l.y += l.vy * dt;
      if (l.y > SEA - 6) { if (!l.splashed) { l.splashed = true; S.splash(l.x, 3, 2); } l.tw += dt; l.vy = Math.min(l.vy, 110); l.vx *= 0.9; }
      if (l.tw > 2.2 || l.t > 9) l.done = true;
    }
    S.lost.removeIf(l -> l.done);
  }

  // ---------------------------------------------------------------- firing
  /** how much harder a heavy ball hits than a long gun's: the damage of a hit followed only the shot type and the speed (which every gun reaches at the cap), so a 800 kg stone hit like a 7 kg iron ball. Now the weight counts, by its square root (a ball 100 times heavier hits 10 times harder); `kg` is the game's own ball mass, about a tenth of the real one for the stock guns, while the historical guns carry their real ball weight in ballKg */
  public static double massF(Cannon ct, double gameKg) { double real = ct.ballKg > 0 ? ct.ballKg : gameKg * 10; return clamp(Math.sqrt(real / 7), 0.5, 10); }
  public static int FIRED_P, FIRED_E; public static final int[] RET = new int[4];
  public static void fire(Body b, Body.Gun c, int ammoIdx, double speed, double aimDeg) { if (b.team == 0) FIRED_P++; else { FIRED_E++; b.firedFirst = true; }
    World S = W();
    if (S.balls.size() >= MAX_BALLS) { RET[0]++; c.cd = 1; return; }
    if (c.loose) { RET[1]++; c.cd = 0.4; return; }                                  // a gun adrift on the deck cannot be fired
    Cannon ct = CANNONS[c.type]; Ammo am = Data.shotFor(ct, ammoIdx); double[] pv = b.cannonPos(c); double ar = aimDeg * RAD, ml = c.band != Design.NOBAND ? bandBarrel(ct, aimDeg) : ct.len;
    if (!Data.accepts(ct, am)) { RET[2]++; c.cd = 0.3; if (b.player && (S.noAmmoT == 0 || S.t - S.noAmmoT > 1.5)) { S.noAmmoT = S.t; S.say("The " + ct.name + " cannot fire " + am.name.toLowerCase() + "! Pick another ammo"); } return; }
    if (b.player) {
      int ii = Arrays.asList(AMMO_ITEMS).indexOf(am);
      if (!(S.inv[ii] > 0)) { c.cd = 0.3; if (S.noAmmoT == 0 || S.t - S.noAmmoT > 1.5) { S.noAmmoT = S.t; S.say("Out of " + am.name + "! Pick another ammo (keys 1-9, 0 or the ammo bar)"); } return; }
      S.inv[ii]--; S.hbDirty = true;
    }
    if (ct.shell == null || am != ct.shell) c.lastAmmo = ammoIdx;
    if (ct.forged && misfire(b, c, ct, am, ammoIdx)) return;
    String oname = ct.objs[ammoIdx < ct.objs.length ? ammoIdx : 0] != null ? ct.objs[ammoIdx < ct.objs.length ? ammoIdx : 0] : am.obj; double[] look = BALL_LOOK.get(oname);
    Ball ball = new Ball(); ball.obj = oname; ball.skin = am.skin; ball.x = pv[0] + Math.cos(ar) * (ml + 6); ball.y = pv[1] + Math.sin(ar) * (ml + 6);
    double r0 = look[1]; double cal = ct.cal != 0 ? ct.cal : 1; ball.vx = Math.cos(ar) * speed; ball.vy = Math.sin(ar) * speed;
    ball.mass = ballMass(oname, r0 * cal) * ("stone".equals(am.mat) ? 2500.0 / 7200 : 1);       // the ball densities are iron's: a stone ball of the same size weighs a third
    double[] dg = Ballistics.dragFor(ct, am); double rec = Jx.tr(ct.rec) ? ct.rec : 1;
    double ix = -ball.vx / dg[1] * ball.mass * 0.1 * rec / VMUL, iy = -ball.vy / dg[1] * ball.mass * 0.1 * rec / VMUL;
    double dvm = Jx.hypot(ix, iy) / b.M, dvCap = 2.5 * rec; if (dvm > dvCap) { ix *= dvCap / dvm; iy *= dvCap / dvm; }
    b.applyImpulse(ix * RECOIL_SHIP, iy * RECOIL_SHIP, pv[0], pv[1]);
    if (Break.recoilStress(b, c) && b.player) W().say("The planking gave way under the " + ct.name + "!");
    ball.team = b.team; ball.ammo = am; ball.dmul = ct.dmg * DMG_MUL * Math.min(1, Math.pow(ct.mass / 0.03, 0.25)) * massF(ct, ball.mass); ball.r = r0 * cal; ball.k = dg[0];       // a light gun hits softer (a swivel at about 40%, a culverin 96%); it goes by the weight of the piece, not the bore: a long heavy gun can have a small bore and still hit hard
    ball.gated = true; ball.ox = ball.x; ball.v0 = speed; ball.ev = Math.atan2(-ball.vy, Math.abs(ball.vx)); ball.roll = Math.abs(b.ang) + 0.2 * Math.abs(b.w);
    ball.spin = look[2] != 0 ? look[2] * (Rng.random() < 0.5 ? -1 : 1) : Ballistics.exitSpin(ct, am, speed, r0 * cal, aimDeg); ball.a0 = Rng.random() * 360; ball.last = speed;
    if (am.pellets > 0 && am.fuse == 0) scatter(S.balls, ball.x, ball.y, ball.vx, ball.vy, am, ball.team, ball.dmul, r0 * cal, dg[0], Math.min(am.pellets, MAX_BALLS - S.balls.size() - 1));       // canister, grape, langrage: the shot is a handful of pellets from the muzzle
    else if (am.rig > 0 && S.balls.size() + 5 < MAX_BALLS) Linked.launch(S.balls, ball, am);       // chain, sliding bar, scissor star: several joined bodies
    else S.balls.add(ball);
    c.cd = am.reload * ct.reload * (b.player ? Jobs.reload(W().jobQ) : 1); c.cdMax = c.cd; if (c.svc) { c.loaded = false; if (b.squad != null) b.squad.fireCue(c); } Inside.recoilCheck(b, c); if (b.squad != null && b.squad.loose != null) { double rr = b.squad.loose.fired(b.cannons.indexOf(c), aimDeg, 1); b.squad.loose.jolt(0.12 + 0.2 * Math.min(1, Math.max(0, rr))); if (rr >= 0 && c.band == Design.NOBAND) { double slack = Math.max(9, Math.min(Loose.RLEN, ct.len * 0.3)); c.rx = -Math.signum(Math.cos(aimDeg * RAD)) * Math.min(Loose.RLEN, slack * (0.6 + 0.4 * Math.min(1, rr))); c.kick = Math.min(7, 2 + 4 * Math.min(1, rr) + (ct.rec > 1 ? ct.rec * 0.3 : 0)); } }
    S.muzzles.add(new double[] { pv[0] + Math.cos(ar) * (ml + 2), pv[1] + Math.sin(ar) * (ml + 2), ar, c.type, (Jx.tr(ct.ph) ? ct.ph : 14) + ml * Math.max(0, -Math.sin(ar)) });
  }
  /** the shot a gun really fires when the player picked `sel`: that one if the gun accepts it; else the last one this gun fired (if it is still in the hold); else the nearest one it accepts that is in the hold (a tie is random) */
  public static int pickAmmo(Body.Gun c, int sel, int[] inv) {
    Cannon ct = CANNONS[c.type]; World SW = W(); if (SW != null && SW.gunAmmo != null && c.type < SW.gunAmmo.length && SW.gunAmmo[c.type] >= 0 && SW.player != null && SW.player.cannons.contains(c)) { int g = SW.gunAmmo[c.type]; if (g < AMMO_ITEMS.length && inv[g] > 0 && Data.accepts(ct, AMMO_ITEMS[g])) return g; }      // the player chose a shot for this kind of gun (the guns panel)
    if (ct.shell != null) return sel; if (Data.accepts(ct, AMMO_ITEMS[sel])) return sel;
    if (c.lastAmmo >= 0 && c.lastAmmo < AMMO_ITEMS.length && inv[c.lastAmmo] > 0 && Data.accepts(ct, AMMO_ITEMS[c.lastAmmo])) return c.lastAmmo;
    int best = -1, bd = 1 << 20, ties = 0;
    for (int i = 0; i < AMMO_ITEMS.length; i++) { if (inv[i] <= 0 || !Data.accepts(ct, AMMO_ITEMS[i])) continue; int d = Math.abs(i - sel) + (AMMO_ITEMS[i].name.equals("Blank charge") ? 1000 : 0); if (d < bd) { bd = d; best = i; } }   // the nearest shot the gun takes; a blank charge (no ball) only when nothing else is left; ties go to the lower number, the same on every call, so the aim line and the shot agree
    return best >= 0 ? best : sel;
  }
  /** a forged gun can fail: it bursts when the design cannot take its charge, the shot can jam in the bore, and a shell can go off in the barrel (all of which blow the gun and hurt the ship). true when no shot leaves */
  /** how hard the player's last shot was charged (0.3 .. 1: the shot speed is 300 + 700 x charge); the AI always fires at 1 */
  public static double fireLevel = 1;
  static boolean misfire(Body b, Body.Gun c, Cannon ct, Ammo am, int ammoIdx) {
    double q = clamp(fireLevel, 0.3, 1), q2 = q * q;      // the pressure follows the charge: a gun that would burst at full power can be fired safely with less
    boolean ex = Data.explosive(am); double u = Rng.random(); int ai = Math.max(0, Arrays.asList(AMMO_ITEMS).indexOf(am));
    if (u < (ct.ratio > 0 ? Forge.burstP(ct.ratio * q2) : ct.burst * q2)) { gunBurst(b, c, ct, am, false, "The " + ct.name + " BURSTS!"); return true; }
    if (Rng.random() < Forge.clogP(ct.wind, ct.foul, ai)) {
      if (ex) { gunBurst(b, c, ct, am, true, "The " + am.name.toLowerCase() + " jammed in the " + ct.name + " and went off!"); return true; }
      c.cd = 5; if (b.player) W().say("The shot jams in the " + ct.name + ": the crew rams it clear (5 s)."); return true;
    }
    if (ex && Rng.random() < Forge.shellP(ct.pk * q2)) { gunBurst(b, c, ct, am, true, "The " + am.name.toLowerCase() + " went off inside the " + ct.name + " (too hard a charge for a shell)!"); return true; }
    return false;
  }
  /** the gun blows up: a blast sized by its charge (and the shell in it, if it was an explosive one), then the gun is gone */
  public static void gunBurst(Body b, Body.Gun c, Cannon ct, Ammo am, boolean shell, String say) {
    World S = W(); double[] pv = b.cannonPos(c); Ammo bang = new Ammo("Burst", "BallRound", 1, 0, 1, 1, 1); double e = Math.max(0.2, ct.bang);
    bang.blast = new double[] { 55 + 60 * Math.sqrt(e), 25 + 35 * e, 1.2 + e };
    explode(pv[0], pv[1], bang); if (shell && am.blast != null) explode(pv[0], pv[1], am);
    cannonBreak(b, c); if (b.player) S.say(say);
  }
  public static double chargeSecs(Cannon ct) { return clamp(1.1 * Math.pow(ct.mass / 0.025, 0.5), 0.8, 8); }
  public static double chargeTime(List<Body.Gun> guns) { double w = 0, t = 0; for (Body.Gun c : guns) { Cannon ct = CANNONS[c.type]; w += ct.mass; t += ct.mass * chargeSecs(ct); } return w != 0 ? t / w : 1.1; }

  // ---------------------------------------------------------------- the enemy's tactics
  private static final java.util.HashMap<Cannon, Integer> AI_AMMO = new java.util.HashMap<>();
  /** the shot the AI loads: the gun's own shot if it has one, else the first plain shot it accepts (the historic guns refuse the ordinary round shot, so index 0 made the AI fire nothing from them) */
  public static int aiAmmo(Cannon ct) {
    Integer r = AI_AMMO.get(ct); if (r != null) return r;
    int pick = -1; for (int i = 0; i < Data.AMMO_ITEMS.length && pick < 0; i++) { Ammo a = Data.AMMO_ITEMS[i]; if (a.gun >= 0 && Data.accepts(ct, a)) pick = i; }
    for (int i = 0; i < Data.AMMO_ITEMS.length && pick < 0; i++) { Ammo a = Data.AMMO_ITEMS[i]; if (Data.accepts(ct, a) && a.pellets == 0 && a.rig == 0 && a.blast == null && !a.name.toLowerCase().contains("blank")) pick = i; }
    if (pick < 0) pick = 0; AI_AMMO.put(ct, pick); return pick;
  }
  public static double aiVmax(Body.Gun c) { Cannon ct = CANNONS[c.type]; Ammo am = Data.shotFor(ct, aiAmmo(ct)); return Math.min(Ballistics.VCAP, am.spd * ct.spd * VMUL * Ballistics.dragFor(ct, am)[1] * 1000); }
  static final HashMap<Integer, Double> AI_REACH = new HashMap<>();
  public static double aiGunReach(Body.Gun c) { Double r = AI_REACH.get(c.type); if (r == null) { r = aiGunReach0(c); AI_REACH.put(c.type, r); } return r; }
  static double aiGunReach0(Body.Gun c) {
    Cannon ct = CANNONS[c.type]; double v = aiVmax(c), e = Math.min(45, ct.eMax()), e0 = Math.max(ct.eMin(), 5), ee = Math.max(e, e0);
    double kd = Ballistics.dragFor(ct, Data.shotFor(ct, aiAmmo(ct)))[0];
    if (kd > 0) { double[] f = Ballistics.ballFlight(kd, v, ee * RAD, 0, true); return f != null ? f[0] : 0; }
    return v * v * Math.sin(2 * ee * RAD) / PXG;
  }
  static double aiGunWeight(Body.Gun c) { Cannon ct = CANNONS[c.type]; Ammo am = Data.shotFor(ct, aiAmmo(ct)); return ct.dmg * (1 + 8 * ct.mass) * (ct.cal != 0 ? ct.cal : 1) / Math.max(0.3, am.reload * ct.reload); }
  /** how readily the people of each power board (1 = by the book): the free pirates and the clans like it, the merchants only take a helpless prey */
  static final double[] BOLD = { 0.95, 1.1, 0.85, 1.0, 1.3, 1.15, 0.6 };
  /** does this ship's captain board the target? He weighs the men (how many, how hurt), the guns (is he losing the duel?), the prey (crippled, dismasted) and his own temper; he does not board with a sinking
   *  ship or too few hands, and once he has made up his mind he sticks to it unless the odds turn badly against him. */
  public static void aiBoard(Body e, Body p) {
    Body.Ai A = e.ai; if (e.fixed || e.squad == null || p == null || p.squad == null || p.captured || p.sunk || e.team == p.team || e.sunk || e.dead) { A.board = 0; return; }
    if (Double.isNaN(A.bold)) A.bold = clamp((e.faction >= 0 && e.faction < BOLD.length ? BOLD[e.faction] : 1) * (0.85 + 0.3 * Rng.random()), 0.5, 1.5);
    int em = e.squad.living(), pm = Math.max(1, p.squad.living()); double eh = e.squad.hpFrac(), ph = Math.max(0.05, p.squad.hpFrac());
    int eg = 0, pg = 0; for (Body.Gun c : e.cannons) if (c.alive) eg++; for (Body.Gun c : p.cannons) if (c.alive) pg++;
    double men = em * eh / (pm * ph), duel = (pg + 1.0) / (eg + 1.0), hullE = e.hullFrac(), hullP = p.hullFrac(); int mastsP = 0, mastsAll = 0; for (Mast k : p.masts) { mastsAll++; if (k.alive) mastsP++; }
    boolean crippled = hullP < 0.45 || mastsAll > 0 && mastsP == 0, losing = duel > 1.5 && hullE < 0.85; double odds = men * A.bold;
    String why = ""; boolean go = false;
    if (em >= 5 && hullE > 0.3 && Math.abs(e.x - p.x) < 3000) {
      if (odds >= 1.35) { go = true; why = "outnumbers"; }
      else if (odds >= 0.95 && losing) { go = true; why = "losing the guns"; }
      else if (odds >= 0.8 && crippled) { go = true; why = "crippled prey"; }
    }
    if (A.board > 0 && !go && em >= 4 && hullE > 0.25 && odds >= 0.6 && Math.abs(e.x - p.x) < 3500) { go = true; why = A.why; }       // he has decided: only bad odds stop him
    if (go && A.board == 0 && !A.ruse && !e.engaged && (e.faction == Factions.PIRATES || e.faction == Factions.VOODOO || Rng.random() < 0.1)) {      // a sly captain comes in under the colours of a power the target trusts
      World S = W(); int pf = p.player ? S.trueFaction : p.faction, best = Factions.MERCHANT, br = -9;
      for (int f = 0; f < Factions.N; f++) { if (f == e.faction) continue; int r = pf >= 0 ? Factions.rel(f, pf) : 0; if (r > br) { br = r; best = f; } }
      e.flag = best; A.ruse = true; }
    if (!go && A.ruse) aiReveal(e);       // he gave it up: the true colours go up again
    A.board = go ? 1 : 0; A.why = why; A.boardWhy = odds;
  }
  /** the false colours come down and the true ones go up (no message: the player sees it or he does not) */
  public static void aiReveal(Body e) { e.ai.ruse = false; e.flag = -2; }
  /** a ship that boards: it throws the hooks when it is near, and sends its men over when the rails are together */
  public static void aiBoardAct(World S, Body e, Body p, double dt) {
    Body.Ai A = e.ai; A.boardT -= dt; if (A.ruse && (e.engaged || e.hitByPlayer)) aiReveal(e); if (e.squad == null || p.squad == null || !Raid.can(e, p)) return;
    double gap = Raid.gap(e, p);
    if (A.ruse) { if (gap > Raid.ALONG * 4) return; aiReveal(e); }       // under false colours he comes right up to you before the hooks fly
    if (gap > Raid.ALONG * 0.9 && S.grapA == null) { S.grapA = e; S.grapB = p; S.grapT = 50; S.grapCut = 20 + Rng.random() * 20; S.grapFade = 0; }       // no message: the player sees the hooks fly and the ship come in
    if (Raid.alongside(e, p) && A.boardT <= 0 && !e.squad.boardFailed) { int n = e.squad.raid(p, 0.75); A.boardT = 6; }
  }
  public static void aiThink(Body e, Body p) {
    Body.Ai A = e.ai; ArrayList<Body.AiGun> mine = new ArrayList<>();
    for (Body.Gun c : e.cannons) if (c.alive) { Body.AiGun g = new Body.AiGun(); g.c = c; g.r = aiReach(e, c) * 0.92; g.w = aiGunWeight(c); mine.add(g); }
    mine.sort((a, b) -> Double.compare(b.r, a.r)); A.guns = mine; A.n = mine.size();
    if (A.n <= 2) { if (!Jx.tr(A.base)) A.base = A.hold; A.hold = A.base; return; }
    ArrayList<double[]> theirs = new ArrayList<>(); for (Body.Gun c : p.cannons) if (c.alive) theirs.add(new double[] { aiReach(p, c) * 0.92, aiGunWeight(c) });
    double x0 = 1e9, x1 = -1e9; for (Blk bl : e.blocks) for (double[] pt : bl.pts) { x0 = Math.min(x0, pt[0]); x1 = Math.max(x1, pt[0]); }
    double minD = Math.max(700, 1.1 * (x1 - x0)), maxD = Math.min(16000, Math.max(minD + 100, mine.get(0).r)), stp = Math.max(100, (maxD - minD) / 70), best = -1e9; ArrayList<double[]> cands = new ArrayList<>();
    for (double d = minD; d <= maxD; d += stp) { double s = 0, af = accF(d); for (Body.AiGun g : mine) if (d <= g.r) s += g.w * af; for (double[] g : theirs) if (d <= g[0]) s -= 0.9 * g[1] * af; cands.add(new double[] { d, s }); if (s > best) best = s; }
    double thr = best - Math.abs(best) * 0.04 - 1e-6; ArrayList<double[]> ok = new ArrayList<>(); for (double[] q : cands) if (q[1] >= thr) ok.add(q);
    double T = clamp(0.45 * mine.get(0).r, minD, 12000); ok.sort((m, n) -> Double.compare(Math.abs(m[0] - T), Math.abs(n[0] - T)));
    if (Double.isNaN(A.jit)) A.jit = Rng.random() * 120; A.hold = ok.get(0)[0] + A.jit;
    A.sigmaBase = Jx.tr(A.sigmaBase) ? A.sigmaBase : 5;
  }
  static final HashMap<String, double[]> AI_SOL = new HashMap<>(); static final double[] AI_WAIT = new double[0];
  static double[] aiSolve(Body.Gun c, double kd, double vmax, double e0, double e1, double ddx, double up) {
    double qd = Math.max(10, Math.round(ddx / 12.0) * 12), qu = Math.round(up / 12.0) * 12; String key = CANNONS[c.type].name + "|" + (long) qd + "|" + (long) qu;
    if (AI_SOL.containsKey(key)) return AI_SOL.get(key);
    if (W().aiBudget <= 0) return AI_WAIT;
    W().aiBudget--; double[] r = Ballistics.dragSolve(kd, vmax, e0, e1, qd, qu);
    if (AI_SOL.size() > 5000) AI_SOL.clear(); AI_SOL.put(key, r); return r;
  }
  public static void resetCaches() { AI_SOL.clear(); AI_REACH.clear(); }
  public static final class Sol { public double aim, v, ang; public boolean wait; }
  static final Sol WAIT = new Sol(); static { WAIT.wait = true; }
  /** how much of a gun's kick reaches the ship: a broadside of thirty guns used to shove the ship back faster than its sails or oars could bring it forward, so the firing ships drifted apart until only the longest gun could still reach (and no one could ever come alongside to board) */
  public static double RECOIL_SHIP = Double.parseDouble(System.getenv().getOrDefault("CP_RECOIL", "0.3"));
  /** the firing arc. In the side view there is no sideways, so every gun used to bear at its full range and the long guns shredded the enemy before the short ones (carronades, bombards) could fire a shot. Now the two ships are taken to sail abeam of each other at ARC_K ship lengths apart: a target dx along the track is then at the bearing atan(dx / gap) off the beam, and a gun fires only while that is within its traverse (a pivot gun nearly all round, a carronade on its slide wide, a heavy bed-mounted bombard or a long gun narrow). Chase guns (fixed forward) are not limited. CP_ARC_K=0 switches it off. */
  public static double ARC_K = Double.parseDouble(System.getenv().getOrDefault("CP_ARC_K", "1.5"));
  public static double ARC_LONG = Double.parseDouble(System.getenv().getOrDefault("CP_ARC_LONG", "45"));
  /** traverse from the beam (degrees) of a gun class */
  public static double arcDeg(Cannon ct) {
    if (ct.index == 0 || ct.cls == Data.C_MO || ct.emin >= 40) return 85;            // swivels on their pivots, mortars lobbing over the rail
    if (ct.index == 3) return 70;                                                       // a carronade on its slide turns wide
    if (ct.cls == Data.C_BO || ct.cls == Data.C_GI) return 50;                          // a bombard lies in a heavy bed
    if (ct.index == 1 || ct.index == 2) return ARC_LONG;                                      // the culverin and the long gun: long and heavy, they turn least
    if (ct.spd >= 1.3 || ct.len > 160) return 40;                                       // the long, heavy guns have the narrowest arc
    return 55;
  }
  /** a ship's length (px), remembered */
  public static double shipLen(Body b) { if (b.lenC <= 0) { double x0 = 1e9, x1 = -1e9; for (Blk bl : b.blocks) for (double[] pt : bl.pts) { x0 = Math.min(x0, pt[0]); x1 = Math.max(x1, pt[0]); } b.lenC = x1 > x0 ? x1 - x0 : 1400; } return b.lenC; }
  /** the long guns (culverin, long gun, the long heavy barrels): they bear at their full flight range, but not on a target that is too close */
  public static boolean longGun(Cannon ct) { return ct.cls != Data.C_BO && ct.cls != Data.C_GI && ct.cls != Data.C_MO && ct.index != 0 && ct.index != 3 && ct.emin < 40 && (ct.index == 1 || ct.index == 2 || ct.spd >= 1.3 || ct.len > 160); }
  public static double ARC_MIN = Double.parseDouble(System.getenv().getOrDefault("CP_ARC_MIN", "0.7"));
  /** how near (px along the track) a target may be before this gun can no longer bear: only the long guns have one */
  public static double minRange(Body b, Cannon ct, boolean chase) { if (ARC_K <= 0 || chase || !longGun(ct)) return 0; return ARC_MIN * shipLen(b); }
  /** how far along the track (px) a target may be and still bear on this gun (a long gun: as far as it can throw) */
  public static double arcReach(Body b, Cannon ct, boolean chase) { if (ARC_K <= 0 || chase || longGun(ct)) return 1e9; return ARC_K * shipLen(b) * Math.tan(Math.min(arcDeg(ct), 86) * RAD); }
  public static boolean bears(Body b, Cannon ct, Body.Gun c, double dx) { boolean ch = fwdOnly(ct, c.band != Design.NOBAND); double a = Math.abs(dx); return a <= arcReach(b, ct, ch) && a >= minRange(b, ct, ch); }
  public static boolean tooClose(Body b, Cannon ct, Body.Gun c, double dx) { return Math.abs(dx) < minRange(b, ct, fwdOnly(ct, c.band != Design.NOBAND)); }
  /** {nearest, farthest} track distance at which this gun bears */
  public static double[] window(Body b, Body.Gun c) { Cannon ct = CANNONS[c.type]; boolean ch = fwdOnly(ct, c.band != Design.NOBAND); return new double[] { minRange(b, ct, ch), arcReach(b, ct, ch) }; }
  /** what the AI counts as a gun's reach: the flight of its ball, and the arc */
  public static double aiReach(Body b, Body.Gun c) { Cannon ct = CANNONS[c.type]; return Math.min(aiGunReach(c), arcReach(b, ct, fwdOnly(ct, c.band != Design.NOBAND))); }
  public static double AI_SPREAD = 2.5;
  /** the share of shots that still land at distance d (px): a long shot is mostly wasted, so standing far off is no longer the winning place and the ships come to grips */
  public static double accF(double d) { double q = d / 3100; return 1 / (1 + q * q); }
  public static Sol aiAim(Body b, Body.Gun c, Body p, double sigmaDeg) {
    Cannon ct = CANNONS[c.type]; double vmax = aiVmax(c); double[] pv = b.cannonPos(c); double g = PXG, dir = Math.signum(p.x - pv[0]); if (dir == 0) dir = -1;
    double angd = c.base, e0 = ct.eMin() - dir * angd, e1 = ct.eMax() - dir * angd;          // the stops are on the ship: a heeled ship moves them in the world
    if (fwdOnly(ct, c.band != Design.NOBAND) && dir != b.facing) return null;
    double tx = p.x, ty = p.y; double[] res = null;
    for (int pass = 0; pass < 2; pass++) {
      double ddx = Math.max(10, Math.abs(tx - pv[0])), up = pv[1] - ty; res = null;
      double kd = Ballistics.dragFor(ct, Data.shotFor(ct, aiAmmo(ct)))[0];
      if (kd > 0) { res = aiSolve(c, kd, vmax, e0, e1, ddx, up); if (res == AI_WAIT) return WAIT; }
      else if (e0 == e1) {
        double th = e0 * RAD, den = 2 * Math.pow(Math.cos(th), 2) * (ddx * Math.tan(th) - up); if (den <= 0) return null;
        double v = Math.sqrt(g * ddx * ddx / den); if (v > vmax) return null; res = new double[] { th, Math.max(v, 100), ddx / (v * Math.cos(th)) };
      }
      for (double v = 500; v <= vmax && res == null && kd <= 0; v += 60) {
        double disc = v * v * v * v - g * (g * ddx * ddx + 2 * up * v * v); if (disc < 0) continue;
        for (int sg = -1; sg <= 1; sg += 2) { double ang = Math.atan((v * v + sg * Math.sqrt(disc)) / (g * ddx)), e = ang / RAD; if (e >= e0 && e <= e1) { res = new double[] { ang, v, ddx / (v * Math.cos(ang)) }; break; } }
      }
      if (res == null) return null;
      tx = p.x + p.vx * res[2] * 0.8; ty = p.y + p.vy * res[2] * 0.8;
    }
    double e1r = Rng.random(), e2r = Rng.random(); double err = (e1r + e2r - 1) * (sigmaDeg != 0 ? sigmaDeg : 3) * RAD * AI_SPREAD * Math.max(0.5, Math.abs(p.x - pv[0]) / 1000);       // the miss grows with the range itself (it used to grow with its square root, so a distant gunner was nearly as good as a near one)
    Sol s = new Sol();
    if (e0 == e1) { s.aim = Math.atan2(-Math.sin(res[0]), dir * Math.cos(res[0])) / RAD; s.v = Math.min(vmax, res[1] * (1 + err * 2)); s.ang = res[0]; return s; }
    double ang = clamp(res[0] + err, Math.max(e0, 1) * RAD, Math.min(e1, 89) * RAD);
    s.aim = Math.atan2(-Math.sin(ang), dir * Math.cos(ang)) / RAD; s.v = res[1]; s.ang = ang; return s;
  }
  public static Body aiTarget(Body b) { Body best = null; double bd = 1e12; for (Body o : W().bodies) { if (o.team == b.team || o.debris || o.sunk || o.dead || o.captured) continue; double d = Math.abs(o.x - b.x); if (d < bd) { bd = d; best = o; } } return best; }
  public static double hullHalf(Body b) { if (Double.isNaN(b.hw)) { double x0 = 1e9, x1 = -1e9; for (Blk bl : b.blocks) for (double[] pt : bl.pts) { x0 = Math.min(x0, pt[0]); x1 = Math.max(x1, pt[0]); } b.hw = Math.max(20, (x1 - x0) / 2); } return b.hw; }
  public static double aiSpace(Body b, double th) {
    double s = Math.signum(th); if (s == 0) return th;
    for (Body o : W().bodies) { if (o == b || o.team != b.team || o.debris || o.sunk || o.dead) continue; double d = (o.x - b.x) * s; if (d <= 0) continue; double gap = d - hullHalf(b) - hullHalf(o); if (gap < 15) return -s * THRUST * 0.25; if (gap < 90) return 0; }
    return th;
  }
  public static double aiHold(Body e) {
    ArrayList<Body.Gun> g = new ArrayList<>(); for (Body.Gun c : e.cannons) if (c.alive) g.add(c);
    if (g.size() <= 2) return 520 + Rng.random() * 220;
    double[] reach = new double[g.size()]; for (int i = 0; i < reach.length; i++) { double v = Math.min(2600, 1800 * CANNONS[g.get(i).type].spd); reach[i] = v * v / PXG; } Arrays.sort(reach); double mid = reach[reach.length / 2];
    double x0 = 1e9, x1 = -1e9; for (Blk bl : e.blocks) for (double[] pt : bl.pts) { x0 = Math.min(x0, pt[0]); x1 = Math.max(x1, pt[0]); }
    return Math.max(clamp(0.5 * mid, 800, 1300), 1.1 * (x1 - x0)) + Rng.random() * 150;
  }
}
