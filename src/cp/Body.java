package cp;

import java.util.*;
import static cp.Geo.*;
import static cp.Data.*;
import cp.Design.*;

/** body.js: ships as rigid bodies made of polygon blocks; buoyancy by submerged area. Also the run-time state a ship carries at sea. */
public final class Body {
  /** a hull block at sea (convex polygon with hit points) */
  public static final class Blk {
    public double[][] pts; public String mat; public int wood = Integer.MIN_VALUE, tex = Integer.MIN_VALUE, cl = Integer.MIN_VALUE, src, grp = Integer.MIN_VALUE, d = Integer.MIN_VALUE; public double[] tint; public boolean[] inner, fresh; public int shard = Integer.MIN_VALUE;
    public double area, gx, gy, io, hp, maxHp; public boolean alive = true, charred; public Object pic;
    private double[][] bPts; private int bN; private double bSig; private final double[] bc = new double[3];
    /** {x, y, radius} of a circle around the outline (local frame); recomputed when the outline changes */
    public double[] bound() {
      double sg = 0; for (double[] q : pts) sg += q[0] * 1.37 + q[1] * 2.11;
      if (bPts != pts || bN != pts.length || bSig != sg) { double mx = 0, my = 0; for (double[] q : pts) { mx += q[0]; my += q[1]; } mx /= pts.length; my /= pts.length; double rr = 0; for (double[] q : pts) rr = Math.max(rr, Math.hypot(q[0] - mx, q[1] - my)); bc[0] = mx; bc[1] = my; bc[2] = rr; bPts = pts; bN = pts.length; bSig = sg; }
      return bc;
    }
  }
  public static final class Gun { /** how far the gun is run out through its port (1 = out for a fight, 0 = pulled in and the lid shut) and how rusty it is (0..1: guns left out in the spray rust) */ public double outP = 1, rust; /** a fitting on the top rail: 0 none, 1 bulwark notch, 2 swivel socket */ public int rail; /** a dummy port: painted lid, nothing behind it, never fires */ public boolean dummy; /** 1 = bow chaser, 2 = stern chaser: it sits in a hidden band at the hull's end */ public int ch; /** the captain switched this gun off in the gun selection (C): it is not served, laid or fired until he selects it again */ public boolean off; /** the way the gun was set to face in the shipyard, in the world: 1 = right, -1 = left */ public int face = 1; public double mx, my, hp, maxHp, cd, cdMax, aim; public int type, band = Design.NOBAND; public boolean tilt = true; public Blk host; public boolean alive = true, loose; /** the angle (deg, world) of the surface the gun stands on: the ship's heel plus the slope of the floor under it. The barrel's stops are measured from it */ public double base; /** recoil run-out: how far the gun is rolled back on its breeching rope right now (px, eases back to 0) */ public double rx; /** muzzle rise from the shot (deg, eases back) */ public double kick; public int lastAmmo = -1; public boolean loaded = true, svc; /** where the crew is turning the barrel to (NaN: nobody asked), and the pending volley: the charge to fire with once aimed (-1: none) */ public double want = Double.NaN, queued = -1, queuedT; public double crane, err, errFor = 1e9, aimSkill = 0.5, phi, stepAcc; /** phi: how far (deg, 0..180) the gun has turned round towards the other side; the barrel shows foreshortened by cos(phi) */ public int pile, pileKind = -1; }
  public static final class Batt { public double x0, y0, x1, y1, dmg, hp; public boolean hole; public String kind = ""; }
  public static final class PaintRt { public boolean free; public double[][] pts; public boolean[] inner, fresh; public String mat = "oak"; public int tex = -1; public double[] tint; public int z = 1, d = Integer.MIN_VALUE; public Blk host; }
  /** balustrade pillar (decoration): x,y at the deck, h tall, end post with finial, link = {x, y, h} of the higher balustrade it is tied to */
  public static final class PillarRt { public int j; public double x, y, h; public boolean end; public double[] link; public Blk host; }
  public static final class RailRt { public double[] rgb = {160, 112, 60}; public double h; public int d = Integer.MIN_VALUE; public ArrayList<PillarRt> pillars = new ArrayList<>(); }
  public static final class WinRt { public double x, y, w, h, s; public boolean fl; public int d = Integer.MIN_VALUE; public double a; public Blk host; }
  /** one end of a rope: on the hull (fixed local position) or on a mast / sail (offset in the mast's frame) */
  public static final class End { public boolean h; public double x, y; public String t; public int mi; public double ox, oy; public Blk host; public boolean hostSet, hostNear; }
  public static final class RopeRt { public double[] a, b; public String t; public double w = Double.NaN, gr; public int gc, cn = 1, fe; public boolean ts; public String kind; public ArrayList<Integer> hb, mm; public ArrayList<int[]> corners; public End ea, eb; public double L0, T; public boolean alive = true, conv; public double snap, snapT, hx, hy, px, py; /** worn by gunfire: the share of its strength lost (0 sound, 1 gone), and where it is weakest is (hx, hy) with the push direction (px, py), in the ship's own frame */ public double dmg; }
  public static final class Leak { public double x, y, A, r; }
  public static final class Hang { public ArrayList<Blk> blocks; public double neck, t; }
  public static final class Fire { public String kind; public Object ref; public double[] spec; public double t, life, sp, acc, snuff, retryT; }
  public static final class Lag { public double vx, vy, w, ax, ay, al; }
  public double lenC = -1;                          // the ship's length, worked out once (Combat.shipLen)
  public static final class Ai { /** boarding: 0 none, 1 the ship is closing to board, the crew goes over every few seconds; bold = how readily this captain boards (0.7..1.3, fixed per ship) */ public int board; public boolean ruse; public double bold = Double.NaN, boardT, boardWhy; public String why = ""; public double cd, hold = 600, t, gap, sigma = Double.NaN, base = Double.NaN, jit = Double.NaN, sigmaBase; public ArrayList<Data.Cannon> dummy; public List<AiGun> guns; public int n; }
  public static final class AiGun { public Gun c; public double r, w; }

  /** the power this ship sails for (-1 none), how sharp its watch is, how far it has come to doubt the player's colours (1 = it knows), whether it fights him, whether the captain chose it as his target and whether his guns have hit it */ public int faction = -1; /** the colours this ship flies when they are not its own (-2: its own): a ruse before a boarding */ public int flag = -2; public double watch = 0.6, susp; public boolean engaged, stood, designated, hitByPlayer, firedFirst; public int team; public ArrayList<Blk> blocks = new ArrayList<>(); public ArrayList<Gun> cannons = new ArrayList<>(); public double x, y, ang, vx, vy, w, cx, cy, M = 1, I = 1;
  /** the design this ship was made from (what a prize is built from) */
  public Design design;
  /** a fort: it stays where it was put (no float, no drift, no sinking) */
  public boolean fixed;
  /** fight time: the crew run the guns out (the player gives the order); an AI ship is at it while it has a target (fightT counts down) */ public boolean battle; public double fightT;
  public boolean captured, sunk, debris, dead, player, ally, dirty, rigDirty, linkCheck, intDirty, ckOn; public int ckPos; public double sinkT, under, lift = 1, age, maxHp, life, thick = 1, rad, hw = Double.NaN;
  public Ai ai = new Ai(); public int facing = 1; public ArrayList<Mast> masts = new ArrayList<>(); public ArrayList<Band> bands = new ArrayList<>(); public ArrayList<WinRt> windows = new ArrayList<>(); public ArrayList<RailRt> rails = new ArrayList<>();
  public ArrayList<Batt> batts = new ArrayList<>(); public double battT; public ArrayList<PaintRt> paint = new ArrayList<>(); public ArrayList<RopeRt> ropes = new ArrayList<>();
  public ArrayList<double[][]> voids = new ArrayList<>(); public int voidVer, silVer; public ArrayList<Leak> leaks = new ArrayList<>(); public Compart comp; public double water, wAcc, leakT, wx, wy, wres; public int wetLeaks;
  public List<Block> sil; public ArrayList<double[][]> outline = new ArrayList<>(); public Design idz; public Squad squad; public ArrayList<double[]> links; public HashMap<String, Object> bpCache = new HashMap<>(); public double[][] dummy; public ArrayList<Hang> hang = new ArrayList<>(); public ArrayList<Fire> fires = new ArrayList<>(); public double elecT = 1e9, elecQ; public HashSet<Object> shocked = new HashSet<>(); public double sparkT;
  public Lag lag; public String label; public double groanT;
  public List<ExpPart> silParts; public Object innerCache;

  public static final double[] ZERO2 = {0, 0};
  public interface Surf { double at(double x); }

  /** how much of the hull is left, 0..1 */
  public double hullFrac() { double h = 0; for (Blk bl : blocks) if (bl.alive) h += Math.max(0, bl.hp); return maxHp <= 0 ? 1 : Math.min(1, h / maxHp); }
  public double[] worldOf(double lx, double ly) { double dx = lx - cx, dy = ly - cy, c = Math.cos(ang), s = Math.sin(ang); return new double[] { x + dx * c - dy * s, y + dx * s + dy * c }; }
  public double[] localOf(double wx, double wy) { double dx = wx - x, dy = wy - y, c = Math.cos(ang), s = Math.sin(ang); return new double[] { dx * c + dy * s + cx, -dx * s + dy * c + cy }; }
  public double[][] worldPts(Blk bl) { double[][] r = new double[bl.pts.length][]; for (int i = 0; i < r.length; i++) r[i] = worldOf(bl.pts[i][0], bl.pts[i][1]); return r; }
  public double[] cannonPos(Gun c) { return worldOf(c.mx, c.band != Design.NOBAND ? c.my : c.my - (Jx.tr(CANNONS[c.type].ph) ? CANNONS[c.type].ph : 9)); }
  public void placeBody(double ox, double oy) { double c = Math.cos(ang), s = Math.sin(ang); x = ox + cx * c - cy * s; y = oy + cx * s + cy * c; }
  public void applyImpulse(double ix, double iy, double wx, double wy) { vx += ix / M; vy += iy / M; w += ((wx - x) * iy - (wy - y) * ix) / I; }

  public static int blockTex(Blk bl) { if (bl.tex != Integer.MIN_VALUE) return bl.tex; if ("iron".equals(bl.mat) && Timbers.isMetal(bl.wood)) return 1000 + bl.wood; Data.Mat m = MATS.get(bl.mat); return m != null && m.tex != Integer.MIN_VALUE ? m.tex : -1; }
  public static Blk hostBlock(List<Blk> blocks, double x, double y) {
    Blk best = null; double bd = 1e9;
    for (Blk bl : blocks) { if (!bl.alive) continue; if (pointInPoly(bl.pts, x, y + 4, 3)) return bl; double[] c = polyCentroid(bl.pts); double d = Jx.hypot(c[0] - x, c[1] - y); if (d < bd) { bd = d; best = bl; } }
    return best;
  }

  /** a ship from a sea-ready design (what the shipyard exports after pruning whatever hangs in the air) */
  public static Body make(Design design, int team) {
    Body b = new Body(); b.team = team; b.design = design; b.fixed = design.fort; b.facing = (team == 1 ? -1 : 1) * design.fwdSign(); b.bands.addAll(design.bands); b.thick = design.hullThick();
    boolean broken = design.broken;
    double yLo = 1e9, yHi = -1e9; for (Block bl : design.blocks) for (double[] p : bl.pts) { yLo = Math.min(yLo, p[1]); yHi = Math.max(yHi, p[1]); }
    double dryLine = yLo + 0.55 * (yHi - yLo);
    List<ExpPart> expd = expand(design.blocks);      // computed once: the rope set-up below needs the very same parts
    for (ExpPart bl : Fracture.ON ? Fracture.all(expd, design.hullThick()) : expd) {
      double[][] pts = normalizePoly(Geo.copy(bl.pts)); double area = Math.abs(polyArea(pts)); double[] g = polyCentroid(pts);
      HashMap<String, Double> fxw = Timbers.woodFx(bl.mat, bl.wood); double wet = Timbers.fx(fxw, "wetOnly"); double dry = wet != 0 && g[1] + 0 < dryLine - 0 ? wet : 1;
      double hp = broken ? 1 : (area / 1000) * Timbers.matOf(bl.mat, bl.wood).hp * design.hullThick() * dry;
      Blk k = new Blk(); k.pts = pts; k.mat = bl.mat; k.wood = bl.wood; k.tex = bl.tex; k.cl = bl.cl; k.tint = bl.tint; k.inner = bl.inner; k.src = bl.src; k.d = bl.d; k.shard = bl.shard; k.area = area; k.gx = g[0]; k.gy = g[1]; k.io = polyInertiaO(pts); k.hp = hp; k.maxHp = hp;
      b.blocks.add(k); b.maxHp += hp;
    }
    for (Mount m : design.mounts) { Data.Cannon t = CANNONS[m.type]; Gun c = new Gun(); c.mx = m.x; c.my = m.y; c.type = m.type; c.band = m.band; c.dummy = m.band != Design.NOBAND && m.band >= 0 && m.band < design.bands.size() && design.bands.get(m.band).lid >= 4 && design.bands.get(m.band).lid <= 8; c.ch = m.ch; c.rail = m.rail; c.tilt = m.tilt; c.host = hostBlock(b.blocks, m.x, m.y); c.hp = t.hp; c.maxHp = t.hp; c.cd = 0; c.face = m.dir * (team == 1 ? -1 : 1); c.aim = Data.clampAim(c.face > 0 ? -Data.restAim(t) : -(180 - Data.restAim(t)), t); b.cannons.add(c); }
    for (Design.Batt r : design.batts) { Batt t = new Batt(); t.kind = r.kind == null ? "" : r.kind; t.x0 = r.x0; t.y0 = r.y0; t.x1 = r.x1; t.y1 = r.y1; t.hp = Math.max(30, battArea(r) / 20); b.batts.add(t); }
    { java.util.List<double[][]> hullP = new ArrayList<>(); for (cp.Block hb : design.blocks) hullP.add(hb.pts);
      for (Design.Paint p : design.paint) if (!p.ins) for (double[][] pc : (p.free ? java.util.Collections.singletonList(normalizePoly(Geo.copy(p.pts))) : Geo.clipToUnion(p.pts, Design.hullFor(p, hullP, design.blocks)))) { double[] g = polyCentroid(pc); PaintRt q = new PaintRt(); q.free = p.free; q.pts = pc; q.mat = p.mat; q.tex = p.tex; q.tint = p.tint; q.z = p.z; q.d = p.d; q.host = hostBlock(b.blocks, g[0], g[1]); b.paint.add(q); } }      // paint is only colour: it is drawn only where there is hull under it
    for (RailRt r0 : design.rails) { RailRt r = new RailRt(); r.rgb = r0.rgb; r.h = r0.h; r.d = r0.d; for (PillarRt p0 : r0.pillars) { PillarRt p = new PillarRt(); p.j = p0.j; p.x = p0.x; p.y = p0.y; p.h = p0.h; p.end = p0.end; p.link = p0.link; p.host = hostBlock(b.blocks, p.x, p.y); r.pillars.add(p); } b.rails.add(r); }
    for (Design.Win w : design.windows) { WinRt r = new WinRt(); r.x = w.x; r.y = w.y; r.w = w.w; r.h = w.h; r.s = w.s; r.fl = w.fl; r.d = w.d; r.a = w.a; r.host = hostBlock(b.blocks, w.x, w.y); b.windows.add(r); }
    for (Mast k : design.masts) {
      Mast m = k.copy(); m.alive = true; m.hp = Sails.mastHp(k); m.maxHp = m.hp; m.phi = 0; m.om = 0; m.rust = 1 + 0.3 * Math.sin(k.x * 12.9898 + k.h * 78.233); m.tear = 0; m.holes = new ArrayList<>(); m.host = hostBlock(b.blocks, k.x, k.y);
      m.pulls = null; m.slackS = null; m.sailGone = false; m.sgone = null; m.stear = null; m.ccut = null; m.ybr = null; m.ydmg = null; m.sailF = Double.NaN; b.masts.add(m);
    }
    Rig.RopeInfo info = Rig.ropeInfo(design.blocks, design.masts, design.ropes, b.facing, expd);
    for (Rig.IRope r : info.ropes) {
      RopeRt o = new RopeRt(); o.a = r.a; o.b = r.b; o.t = r.t; o.w = r.w; o.ts = r.ts; o.gc = r.gc; o.gr = r.gr; o.cn = r.cn; o.fe = r.fe; o.kind = r.kind; o.hb = r.hb; o.mm = r.mm; o.corners = r.corners; o.ea = endOf(design, r.a, r.ca, r.da); o.eb = endOf(design, r.b, r.cb, r.db);
      o.L0 = Math.max(1, Jx.hypot(r.b[0] + r.db[0] - r.a[0] - r.da[0], r.b[1] + r.db[1] - r.a[1] - r.da[1])); o.T = 0; o.alive = true; b.ropes.add(o);
    }
    for (int i = 0; i < b.masts.size(); i++) {
      Mast k = b.masts.get(i), im = info.masts.get(i); k.pulls = im.pulls; k.sails = new ArrayList<>();
      for (Mast.SailRt sa : im.sails) { Mast.SailRt s = new Mast.SailRt(); s.c = sa.c; s.att = new boolean[sa.c.length]; s.area = sa.area; k.sails.add(s); }
    }
    Rig.rigRecompute(b); for (Mast k : b.masts) if (k.sails != null) for (Mast.SailRt s : k.sails) s.tied0 = s.att.clone();
    b.computeProps(true);
    b.rad = 50; for (Blk bl : b.blocks) for (double[] p : bl.pts) b.rad = Math.max(b.rad, Jx.hypot(p[0] - b.cx, p[1] - b.cy));
    for (Mast k : b.masts) { double[] tp = Sails.mastTip(k, b.facing); b.rad = Math.max(b.rad, Math.max(Jx.hypot(tp[0] - b.cx, tp[1] - b.cy), Jx.hypot(k.x - b.cx, k.y - b.cy) + (Sails.isFixed(k) ? k.h * 0.4 : 0))); }
    Inside.init(b, design);
    Openings.carve(b, design);
    return b;
  }
  static End endOf(Design design, double[] pt, Rig.Cls c, double[] dd) {
    End e = new End();
    if (c.t.equals("pole") || c.t.equals("sail")) { e.t = c.t; e.mi = c.mi; Mast m = design.masts.get(c.mi); e.ox = pt[0] + dd[0] - m.x; e.oy = pt[1] + dd[1] - m.y; }
    else { e.h = true; e.x = pt[0]; e.y = pt[1]; }
    return e;
  }
  public static double battArea(Design.Batt r) { return Math.max(0, r.x1 - r.x0) * Math.max(0, r.y1 - r.y0); }

  /** one convex piece of a design block (expandBlocks) with the look of the block */
  public static final class ExpPart { public double[][] pts; public String mat; public int wood, tex, cl, src, d = Integer.MIN_VALUE, shard = Integer.MIN_VALUE; public double[] tint; public boolean[] inner; }
  public static List<ExpPart> expand(List<Block> blocks) {
    ArrayList<ExpPart> out = new ArrayList<>(); ArrayList<double[]> osg = Openings.segs(blocks); osg.addAll(Openings.seams(blocks));
    for (int src = 0; src < blocks.size(); src++) { Block bl = blocks.get(src); List<Geo.Part> cps = Openings.apply(convexParts(bl.pts), osg); for (Geo.Part c : cps) { ExpPart e = new ExpPart(); e.pts = c.pts; e.mat = bl.mat; e.wood = bl.wood; e.tex = bl.tex; e.cl = bl.cl; e.tint = bl.tint; e.src = src; e.d = bl.d; e.inner = c.inner; out.add(e); } }
    return out;
  }

  public void computeProps(boolean init) {
    double[] o0 = init ? ZERO2 : worldOf(0, 0); double ox = o0[0], oy = o0[1];
    double Mm = 0, sx = 0, sy = 0; ArrayList<double[]> parts = new ArrayList<>(); ArrayList<Blk> pb = new ArrayList<>();
    for (Blk bl : blocks) {
      if (!bl.alive) continue;
      double f = 1 - clamp(bl.hp / bl.maxHp, 0, 1), d = Timbers.matOf(bl.mat, bl.wood).dens * thickMass(thick);
      double dens = d + f * BUOY_FLOOD * Math.max(0, RHO - d), m = bl.area * A2M * dens;
      parts.add(new double[] { m, bl.gx, bl.gy }); pb.add(bl); Mm += m; sx += m * bl.gx; sy += m * bl.gy;
    }
    for (Gun c : cannons) if (c.alive) { double m = CANNONS[c.type].mass; parts.add(new double[] { m, c.mx, c.my - 9 }); pb.add(null); Mm += m; sx += m * c.mx; sy += m * (c.my - 9); }
    if (design != null) for (Design.Anch an : design.anchors) { double m = Anchors.of(an.type).kgAt(an.size) / 1e5; parts.add(new double[] { m, an.x, an.y }); pb.add(null); Mm += m; sx += m * an.x; sy += m * an.y; }   // the anchors are solid iron at the hawse
    if (water > 0) { parts.add(new double[] { water, wx, wy }); pb.add(null); Mm += water; sx += water * wx; sy += water * wy; }
    for (Mast k : masts) if (k.alive) { double m = Sails.mastMass(k); double[] cm = Sails.mastCom(k, facing); parts.add(new double[] { m, cm[0], cm[1] }); pb.add(null); Mm += m; sx += m * cm[0]; sy += m * cm[1]; }
    Mm = Math.max(Mm, 0.05); double ncx = sx / Mm, ncy = sy / Mm; double In = -Mm * (ncx * ncx + ncy * ncy);
    for (int i = 0; i < parts.size(); i++) { double[] p = parts.get(i); Blk bl = pb.get(i); In += bl != null ? (p[0] / bl.area) * bl.io : p[0] * (p[1] * p[1] + p[2] * p[2]); }
    M = Mm; I = Math.max(In, 1); cx = ncx; cy = ncy; dirty = false;
    if (!init) { double c = Math.cos(ang), s = Math.sin(ang); x = ox + cx * c - cy * s; y = oy + cx * s + cy * c; }
  }
  public static double thickMass(double t) { return 0.6 + 0.4 * t; }

  public double[] bodyTop() { double top = 1e9, sy = 0; for (Blk bl : blocks) if (bl.alive) for (double[] p : worldPts(bl)) if (p[1] < top) { top = p[1]; sy = p[0]; } return new double[] { top, sy }; }

  /** one physics step: gravity + buoyancy from the real submerged area (vertical strips) + water drag + optional thrust. extra = list of {fx, fy, wx, wy} */
  private static double[][] scrPts = new double[16][]; private static final double[] sp = new double[2];
  /** scratch rows for the hull outline in world space (the buoyancy step runs for every plank of every ship each substep; nothing may keep the rows) */
  private static double[][] scrP(int n) { if (scrPts.length < n) { double[][] g = new double[Math.max(n, scrPts.length * 2)][]; System.arraycopy(scrPts, 0, g, 0, scrPts.length); scrPts = g; } for (int i = 0; i < n; i++) if (scrPts[i] == null) scrPts[i] = new double[2]; return scrPts; }
  public void stepBody(double dt, Surf surf, double thrust, List<double[]> extra) {
    if (dirty) computeProps(false);
    double c = Math.cos(ang), s = Math.sin(ang); double Fx = thrust, Fy = M * PXG, T = 0;
    for (Blk bl : blocks) {
      if (!bl.alive) continue;
      int np = bl.pts.length; double[][] P = scrP(np); for (int i = 0; i < np; i++) { double[] p = bl.pts[i]; double dx = p[0] - cx, dy = p[1] - cy; double[] q = P[i]; q[0] = x + dx * c - dy * s; q[1] = y + dx * s + dy * c; }
      double mn = 1e9, mx = -1e9, lo = 1e9; for (int i = 0; i < np; i++) { double[] p = P[i]; if (p[0] < mn) mn = p[0]; if (p[0] > mx) mx = p[0]; if (p[1] < lo) lo = p[1]; }
      if (lo > surf.at(mn) + 400 && lo > SEA + 700) continue;
      int n = (int) clamp(Math.ceil((mx - mn) / BUOY_STRIP), 1, 40); double sw = (mx - mn) / n;
      for (int j = 0; j < n; j++) {
        double xc = mn + (j + 0.5) * sw; if (!vSpan(P, np, xc, sp)) continue;
        double top = Math.max(sp[0], surf.at(xc)); if (sp[1] <= top) continue;
        double h = sp[1] - top, mw = h * sw * A2M * RHO, py = (top + sp[1]) / 2, rx = xc - x, ry = py - y, vpx = vx - w * ry, vpy = vy + w * rx;
        double fx = -(BUOY_KH + BUOY_KHQ * Math.abs(vpx)) * mw * vpx, fy = -mw * PXG * lift - BUOY_KV * mw * vpy;
        Fx += fx; Fy += fy; T += rx * fy - ry * fx * Sails.HEEL_ARM;
      }
    }
    if (extra != null) for (double[] f : extra) { Fx += f[0]; Fy += f[1]; T += (f[2] - x) * f[1] - (f[3] - y) * f[0]; }
    T -= BUOY_WDAMP * I * w;
    vx += (Fx / M) * dt; vy += (Fy / M) * dt; w += (T / I) * dt;
    vx = clamp(vx, -2500, 2500); vy = clamp(vy, -2500, 2500); w = clamp(w, -12, 12);
    x += vx * dt; y += vy * dt; ang += w * dt;
  }
  public void stepBodySub(double dt, Surf surf, double thrust, List<double[]> extra) {
    int n = (int) Math.max(1, Math.min(4, Math.ceil(dt / (1.0 / 100))));
    for (int i = 0; i < n; i++) stepBody(dt / n, surf, thrust, extra);
  }
}
