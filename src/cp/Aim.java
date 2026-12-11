package cp;

import java.util.*;
import static cp.Data.*;
import static cp.Geo.*;

/** The aim lines: where each of the player's guns would send a ball with the aim and power it has right now (the same flight as the real shot: gravity, air drag, the sea; the enemy ship counts as standing still). Nothing here changes the game. */
public final class Aim {
  /** one gun's flight: points {x, y, x, y ...} and where it ends */
  public static final class Path { public double[] pts = new double[0]; public int n; public double ex, ey; public boolean hitShip, ready; public int type; public Body.Gun gun; public double gx, wmin, wmax = 1e9; }
  /** the length of a game step the flight is traced with: the real balls move once per frame, and a slow frame makes them drop more, so the lines follow the frame time the game is really running at */
  public static double step = 1.0 / 60;

  /** what a foe ship has that stops a ball, in the world as it is now (kept for the frame) */
  static final class Foe { Body b; double[] gx, gy, gr; int ng; Body.Blk[] blk; double[] bx, by, br; int nb; int gw, gh; double gx0, gy0, cw, ch; int[] head, next, cellOf, stamp; int q;      // a grid over the block circles: a probe looks only at the cells it touches
    static final double CELL = 64; }
  static Foe foeOf(Body b) {
    Foe f = new Foe(); f.b = b; int n = b.cannons.size(); f.gx = new double[n]; f.gy = new double[n]; f.gr = new double[n];
    for (Body.Gun c : b.cannons) if (c.alive) { double[] pv = b.cannonPos(c); f.gx[f.ng] = pv[0]; f.gy[f.ng] = pv[1]; f.gr[f.ng] = Math.max(15, CANNONS[c.type].wid * 0.5 + 6); f.ng++; }
    int m = 0; for (Body.Blk bl : b.blocks) if (bl.alive) m++; f.blk = new Body.Blk[m]; f.bx = new double[m]; f.by = new double[m]; f.br = new double[m];      // the circles round the live blocks, read once a frame instead of per probe
    for (Body.Blk bl : b.blocks) if (bl.alive) { double[] bc = bl.bound(); f.blk[f.nb] = bl; f.bx[f.nb] = bc[0]; f.by[f.nb] = bc[1]; f.br[f.nb] = bc[2]; f.nb++; }
    if (f.nb > 0) { double x0 = 1e18, y0 = 1e18, x1 = -1e18, y1 = -1e18; for (int j = 0; j < f.nb; j++) { x0 = Math.min(x0, f.bx[j] - f.br[j]); y0 = Math.min(y0, f.by[j] - f.br[j]); x1 = Math.max(x1, f.bx[j] + f.br[j]); y1 = Math.max(y1, f.by[j] + f.br[j]); }
      f.gx0 = x0; f.gy0 = y0; f.gw = (int) Math.min(200, Math.floor((x1 - x0) / Foe.CELL) + 1); f.gh = (int) Math.min(200, Math.floor((y1 - y0) / Foe.CELL) + 1); double cw = (x1 - x0) / f.gw + 1e-9, ch = (y1 - y0) / f.gh + 1e-9; f.cw = cw; f.ch = ch;
      f.head = new int[f.gw * f.gh]; java.util.Arrays.fill(f.head, -1); int[] nxt = new int[f.nb * 16]; int[] own = new int[f.nb * 16]; int ne = 0;
      for (int j = 0; j < f.nb; j++) { int c0 = (int) ((f.bx[j] - f.br[j] - x0) / cw), c1 = (int) ((f.bx[j] + f.br[j] - x0) / cw), r0 = (int) ((f.by[j] - f.br[j] - y0) / ch), r1 = (int) ((f.by[j] + f.br[j] - y0) / ch);
        for (int r = Math.max(0, r0); r <= Math.min(f.gh - 1, r1); r++) for (int c = Math.max(0, c0); c <= Math.min(f.gw - 1, c1); c++) { if (ne == nxt.length) { nxt = java.util.Arrays.copyOf(nxt, ne * 2); own = java.util.Arrays.copyOf(own, ne * 2); } int cell = r * f.gw + c; nxt[ne] = f.head[cell]; own[ne] = j; f.head[cell] = ne++; } }
      f.next = nxt; f.cellOf = own; f.stamp = new int[f.nb]; }
    return f;
  }
  /** the radius of the ball this gun throws (as Combat.fire makes it) */
  static double ballRadius(Cannon ct, Ammo am, int ai) {
    String o = ct.objs[ai < ct.objs.length ? ai : 0] != null ? ct.objs[ai < ct.objs.length ? ai : 0] : am.obj; double[] look = Combat.BALL_LOOK.get(o); return look == null ? 8 : look[1] * (ct.cal != 0 ? ct.cal : 1);
  }
  /** the flight of one shot of gun `c` at `power` (0..1 of the power bar); null when the gun cannot fire what is loaded */
  public static Path trace(World S, Body p, Body.Gun c, double power) { return trace(S, p, c, power, step, null); }
  public static Path trace(World S, Body p, Body.Gun c, double power, double DT, List<Foe> foes) {
    DT = Math.max(1.0 / 240, Math.min(0.05, DT)); int every = Math.max(1, (int) Math.round(0.05 / DT)), maxN = (int) (30 / DT);
    Cannon ct = CANNONS[c.type]; int ai = Combat.pickAmmo(c, S.ammo, S.inv); Ammo am = Data.shotFor(ct, ai);
    if (!Data.accepts(ct, am)) return null;
    double[] dg = Ballistics.dragFor(ct, am), pv = p.cannonPos(c); double ar = c.aim * RAD, ml = c.band != Design.NOBAND ? bandBarrel(ct, c.aim) : ct.len, rb = ballRadius(ct, am, ai);
    double speed = am.spd * ct.spd * VMUL * dg[1] * (300 + 700 * power), k = dg[0];
    double x = pv[0] + Math.cos(ar) * (ml + 6), y = pv[1] + Math.sin(ar) * (ml + 6), vx = Math.cos(ar) * speed, vy = Math.sin(ar) * speed;
    double[] buf = new double[2 * (maxN / every + 4)]; int n = 0; buf[n++] = x; buf[n++] = y; Path r = new Path(); r.type = c.type; r.gx = pv[0]; { double[] wn = Combat.window(p, c); r.wmin = wn[0]; r.wmax = wn[1]; } r.ready = c.cd <= 0 && (!c.svc || c.loaded);
    double lim = 3000 + 1500 / S.camZ + (S.vs ? 1.6 * (S.vsSpan != 0 ? S.vsSpan : S.vsDist) : 0) + 4000;      // where the real ball is dropped
    double maxAge = S.vs ? 22 : 9; if (foes == null) { foes = new ArrayList<>(); for (Body b : S.bodies) if (b.team != p.team && !b.debris && !b.sunk && !b.dead) foes.add(foeOf(b)); }
    { double sp0 = Jx.hypot(vx, vy); if (k > 0 && sp0 > 1) { double f0 = 1 / (1 + k * sp0 * DT); vx *= f0; vy *= f0; } }      // the frame a ball is born in already slows it once (the game does the drag after the move)
    for (int i = 0; i < maxN && i * DT < maxAge; i++) {
      double x0 = x, y0 = y; vy += PXG * DT; x += vx * DT; y += vy * DT;
      double sp = Jx.hypot(vx, vy); if (k > 0 && sp > 1) { double f = 1 / (1 + k * sp * DT); vx *= f; vy *= f; }
      double wy = S.surfaceYFast(x);
      boolean hit = false; int ns = (int) Math.max(1, Math.min(14, Math.ceil(Jx.hypot(x - x0, y - y0) / Math.max(6, rb))));       // the game looks along the step like this, so a thin thing cannot be skipped
      for (int q = 1; q <= ns && !hit; q++) { double qx = x0 + (x - x0) * q / ns, qy = y0 + (y - y0) * q / ns; for (Foe f : foes) if (touches(f, qx, qy, rb)) { hit = true; r.ex = qx; r.ey = qy; break; } }
      if (hit) { r.hitShip = true; break; }
      if (y > wy + 8) { r.ex = x; r.ey = wy; break; }
      if (i % every == every - 1) { buf[n++] = x; buf[n++] = y; }
      r.ex = x; r.ey = y;
      if (Math.abs(x - p.x) > lim) break;
    }
    buf[n++] = r.ex; buf[n++] = r.ey; r.pts = Arrays.copyOf(buf, n); r.n = n / 2; return r;
  }
  /** does a ball of radius r at (x, y) touch the ship: a gun or a hull block? (a mast only stops it by chance, so the line goes on) */
  static boolean touches(Foe f, double x, double y, double r) {
    Body b = f.b; double reach = (b.rad != 0 ? b.rad : 200) + 90; if (Math.abs(b.x - x) > reach || Math.abs(b.y - y) > reach + 80) return false;
    for (int i = 0; i < f.ng; i++) { double dx = x - f.gx[i], dy = y - f.gy[i], rr = r + f.gr[i]; if (dx * dx + dy * dy < rr * rr) return true; }
    double[] l = b.localOf(x, y);
    if (f.nb == 0) return false;
    int c0 = (int) Math.floor((l[0] - r - 2 - f.gx0) / f.cw), c1 = (int) Math.floor((l[0] + r + 2 - f.gx0) / f.cw), r0 = (int) Math.floor((l[1] - r - 2 - f.gy0) / f.ch), r1 = (int) Math.floor((l[1] + r + 2 - f.gy0) / f.ch);
    if (c1 < 0 || r1 < 0 || c0 >= f.gw || r0 >= f.gh) return false; int qid = ++f.q;
    for (int rr0 = Math.max(0, r0); rr0 <= Math.min(f.gh - 1, r1); rr0++) for (int cc = Math.max(0, c0); cc <= Math.min(f.gw - 1, c1); cc++) for (int e = f.head[rr0 * f.gw + cc]; e >= 0; e = f.next[e]) {
      int j = f.cellOf[e]; if (f.stamp[j] == qid) continue; f.stamp[j] = qid;
      double dx = l[0] - f.bx[j], dy = l[1] - f.by[j], rr = f.br[j] + r + 2; if (dx * dx + dy * dy > rr * rr) continue; Body.Blk bl = f.blk[j];
      if (pointInPolyAny(bl.pts, l[0], l[1])) return true;
      for (int i = 0; i < bl.pts.length; i++) if (distSeg(l[0], l[1], bl.pts[i], bl.pts[(i + 1) % bl.pts.length])[0] < r) return true;
    }
    return false;
  }

  // ---- the player's guns, kept between frames (a ship with hundreds of guns re-traces a third of them each frame)
  final IdentityHashMap<Body.Gun, Path> cache = new IdentityHashMap<>(); int frame;
  public List<Path> update(World S, double power) {
    Body p = S.player; ArrayList<Path> out = new ArrayList<>(); if (p == null) return out; frame++;
    ArrayList<Body.Gun> gs = new ArrayList<>(); for (Body.Gun c : p.cannons) if (c.alive && !S.gunOff[c.type]) gs.add(c);
    List<Foe> foes = null;
    int every = gs.size() > 100 ? 5 : gs.size() > 24 ? 3 : 1; { IdentityHashMap<Body.Gun, Boolean> live = new IdentityHashMap<>(); for (Body.Gun c : gs) live.put(c, Boolean.TRUE); cache.keySet().removeIf(c -> !live.containsKey(c)); }
    for (int i = 0; i < gs.size(); i++) {
      Body.Gun c = gs.get(i); Path old = cache.get(c);
      if (old == null || (i + frame) % every == 0) { if (foes == null) { foes = new ArrayList<>(); for (Body b : S.bodies) if (b.team != p.team && !b.debris && !b.sunk && !b.dead) foes.add(foeOf(b)); } Path t = trace(S, p, c, power, step, foes); if (t == null) { cache.remove(c); continue; } cache.put(c, t); old = t; }
      old.ready = c.cd <= 0 && (!c.svc || c.loaded); old.gun = c; out.add(old);
    }
    return out;
  }
}
