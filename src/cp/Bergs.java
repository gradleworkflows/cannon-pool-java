package cp;

import cp.Body.Blk;
import java.util.*;

/** icebergs and growlers: a faceted, jagged shape with a deep, wide hidden part (and sometimes a ram of ice sticking out under the water),
 *  drifting, rocking, shedding chunks when hit, rolling over when the balance goes, splitting when broken, melting in warmer water. */
public final class Bergs {
  private Bergs() { }
  static double hash(double seed, int i) { double v = Math.sin(seed * 12.9898 + i * 78.233) * 43758.5453; return v - Math.floor(v); }
  public static double dealt;                  // for the tests: the hull damage the ice has done
  static World W() { return World.S; }

  public static World.Berg make(double x, double w, double h, double d, double seed, boolean growler) {
    World.Berg b = new World.Berg(); b.x = x; b.w = w; b.h = h; b.d = d; b.seed = seed; b.growler = growler; b.toeSide = hash(seed, 90) < 0.5 ? -1 : 1; b.toeLen = w * (0.25 + 0.5 * hash(seed, 91)); b.toeD = 0.28 + 0.3 * hash(seed, 92); b.shape(); return b;
  }
  /** the local outline: jagged top from left to right (the ends on the waterline), then the hidden part right to left; y down, the waterline is y = 0 */
  public static double[][] shapeOf(World.Berg b) {
    ArrayList<double[]> P = new ArrayList<>(); int n = b.growler ? 6 : 12; double s = b.seed;
    for (int i = 0; i < n; i++) { double u = (double) i / (n - 1), env = Math.sin(Math.PI * Math.pow(u, 0.85)); boolean end = i == 0 || i == n - 1;
      double hh = end ? 0 : b.h * (0.5 + 0.5 * hash(s, i)) * (0.55 + 0.45 * env) * (hash(s, i + 20) < 0.25 ? 1.35 : 1), x = -b.w + 2 * b.w * u + (end ? 0 : (hash(s, i + 40) - 0.5) * b.w * 0.14); P.add(new double[] { x, -hh }); }
    double[][] U = { { 1.04, 0.14 }, { 1.12, 0.34 }, { 0.95, 0.58 }, { 0.62, 0.8 }, { 0.2, 0.96 }, { -0.25, 1.0 }, { -0.62, 0.84 }, { -0.98, 0.6 }, { -1.12, 0.36 }, { -1.03, 0.14 } };
    ArrayList<double[]> L = new ArrayList<>(); for (int i = 0; i < U.length; i++) { double[] u = U[i]; L.add(new double[] { u[0] * b.w * (1 + 0.1 * (hash(s, 60 + i) - 0.5)), u[1] * b.d * (1 + 0.1 * (hash(s, 70 + i) - 0.5)) }); }
    if (!b.growler) { int at = b.toeSide > 0 ? 2 : 7; double[] a = L.get(at); double sx = b.toeSide; L.add(at + (b.toeSide > 0 ? 1 : 0), new double[] { sx * (b.w * 1.05 + b.toeLen), b.d * b.toeD }); L.add(at + (b.toeSide > 0 ? 2 : 1), new double[] { sx * (b.w * 0.9 + b.toeLen * 0.2), b.d * (b.toeD + 0.16) }); }
    for (double[] q : L) P.add(q);
    // ragged: split every edge a few times, pushing the middle sideways; the top stays above the waterline
    double[][] R = P.toArray(new double[0][]); int topN = n;
    for (int lv = 0; lv < 3; lv++) { ArrayList<double[]> O = new ArrayList<>(); for (int i = 0; i < R.length; i++) { double[] a = R[i], c = R[(i + 1) % R.length]; O.add(a); boolean isTop = i < R.length - 0 && a[1] <= 0 && c[1] <= 0 && !(a[1] == 0 && c[1] == 0);
        double dx = c[0] - a[0], dy = c[1] - a[1], len = Math.hypot(dx, dy); if (len < 14) continue; double j = (hash(s, 500 + lv * 97 + i) - 0.5) * len * (lv == 0 ? 0.34 : 0.26), mx = (a[0] + c[0]) / 2 - dy / len * j, my = (a[1] + c[1]) / 2 + dx / len * j; if (isTop) my = Math.min(my, -1); O.add(new double[] { mx, my }); } R = O.toArray(new double[0][]); }
    return R;
  }
  /** the outline in the world now */
  public static void place(World.Berg b, double surf, double dt) {
    if (b.poly == null) b.shape(); double sc = b.scale, cr = Math.cos(b.rot + 0.012 * Math.sin(b.t * 0.6 + b.seed)), sr = Math.sin(b.rot + 0.012 * Math.sin(b.t * 0.6 + b.seed)), mn = 1e9, mx = -1e9;
    double[][] rel = new double[b.poly.length][];
    for (int i = 0; i < rel.length; i++) { double cx = b.poly[i][0] * sc, cy = (b.poly[i][1] - b.pivot) * sc; rel[i] = new double[] { cx * cr - cy * sr, cx * sr + cy * cr }; mn = Math.min(mn, rel[i][1]); mx = Math.max(mx, rel[i][1]); }
    double H = mx - mn, frac = (b.h * sc) / Math.max(1, (b.h + b.d) * sc) * 1.6, want = surf - frac * H - mn + Math.sin(b.t * 0.7 + b.seed) * (b.growler ? 2.5 : 1);
    if (!b.placed) { b.py = want; b.placed = true; } else b.py += (want - b.py) * Math.min(1, dt * 1.6);
    if (b.wp == null || b.wp.length != rel.length) b.wp = new double[rel.length][2];
    for (int i = 0; i < rel.length; i++) { b.wp[i][0] = b.x + rel[i][0]; b.wp[i][1] = b.py + rel[i][1]; }
  }
  static boolean inPoly(double[][] P, double x, double y) { return Geo.pointInPolyAny(P, x, y); }
  static boolean overlap(double[][] P, double[][] blk) {
    for (double[] q : blk) if (inPoly(P, q[0], q[1])) return true;
    double cx = 0, cy = 0; for (double[] q : blk) { cx += q[0]; cy += q[1]; } cx /= blk.length; cy /= blk.length; if (inPoly(P, cx, cy)) return true;
    for (double[] q : P) if (Geo.pointInPolyAny(blk, q[0], q[1])) return true; return false;
  }
  static void spawn(World S) {
    S.bergsInit = true; if (S.weather == null || S.player == null) return; double lat = S.weather.lat; int nb = 0, ng = 0;
    if (lat < 0.34) { nb = 1 + (int) (Rng.random() * 3); ng = 2 + (int) (Rng.random() * 3); } else if (lat < 0.44 && Rng.random() < 0.35) ng = 1 + (int) (Rng.random() * 2);
    double px = S.player.x;
    for (int i = 0; i < nb + ng; i++) {
      boolean g = i >= nb; double w = g ? 40 + 35 * Rng.random() : 200 + 230 * Rng.random(), h = g ? 14 + 12 * Rng.random() : 110 + 170 * Rng.random(), d = g ? w * 0.5 : h * 2.6 + w * 0.4;
      double dx = 700 + 2400 * Rng.random(); World.Berg b = make(px + (Rng.random() < 0.65 ? dx : -dx * 0.7), w, h, d, Rng.random() * 100, g); b.vx = (Rng.random() - 0.5) * 10; b.y = S.surfaceY(b.x); S.bergs.add(b);
    }
  }
  /** the chance that a man on the lookout sees it: the less in the dark and the fog */
  static double sight(World S, World.Berg b) { double fog = S.weather != null ? S.weather.fog : 0, dk = S.weather != null ? S.weather.darkness() : 0; return (b.growler ? 500 : 1000) * (1 - 0.6 * fog) * (1 - 0.55 * dk); }
  /** a chunk breaks off: a growler floats away from the side that was hit, the berg is smaller and may roll over */
  static void calve(World S, World.Berg b, double fromX, double frac) {
    if (b.growler || b.scale < 0.3) return; double dir = fromX >= b.x ? 1 : -1;
    World.Berg g = make(b.x + dir * b.w * b.scale * 0.9, Math.max(18, b.w * b.scale * 0.22 * Math.sqrt(frac * 8)), Math.max(8, b.h * b.scale * 0.14), 40, Rng.random() * 100, true); g.vx = b.vx + dir * (14 + 20 * Rng.random()); g.y = S.surfaceY(g.x); g.d = g.w * 0.5; g.shape(); S.bergs.add(g);
    b.scale = Math.max(0.2, b.scale - frac); b.rotV += dir * (0.25 + 0.4 * Rng.random()); if (b.scale < 0.72 && Rng.random() < 0.5 || Rng.random() < 0.15) b.rotT = (Rng.random() < 0.5 ? -1 : 1) * (0.7 + 0.8 * Rng.random());
    S.splash(b.x + dir * b.w * b.scale, 14, b.w * 0.25 * b.scale); S.seaHits.add(new double[] { b.x + dir * b.w * b.scale, S.surfaceY(b.x), 0, 480, 10, 0, 0 }); S.fx(b.x + dir * b.w * b.scale * 0.9, b.y - 10, 1.4, 0.7, "225;238;255");
  }
  /** the berg breaks apart in two or three */
  static void breakUp(World S, World.Berg b) {
    b.split = true; int n = 2 + (Rng.random() < 0.4 ? 1 : 0); for (int i = 0; i < n; i++) { double u = n == 1 ? 0 : (i - (n - 1) / 2.0), sw = b.w * b.scale * (0.38 + 0.15 * Rng.random()), sh = b.h * b.scale * (0.45 + 0.2 * Rng.random());
      World.Berg c = make(b.x + u * b.w * b.scale * 0.7, sw, sh, sh * 2.4 + sw * 0.3, Rng.random() * 100, sw < 70); c.vx = b.vx + u * (8 + 10 * Rng.random()); c.y = S.surfaceY(c.x); c.rotV = u * 0.3; if (sw < 120) c.growler = sw < 70; S.bergs.add(c); }
    S.splash(b.x, 22, b.w * b.scale * 0.6); S.seaHits.add(new double[] { b.x, S.surfaceY(b.x), 0, 520, 14, 0, 0 }); S.fx(b.x, b.y - b.h * b.scale * 0.5, 2.2, 0.9, "225;238;255"); S.say("The iceberg splits apart with a crack like a broadside");
  }
  public static void update(double dt) {
    World S = W(); if (!S.bergsInit) spawn(S); if (S.bergs.isEmpty()) return; dt = Math.min(dt, 0.05);
    double wc = S.weather != null ? S.weather.waterC() : -1.8; ArrayList<World.Berg> keep = new ArrayList<>(S.bergs);
    for (World.Berg g : keep) {
      g.t += dt; g.hitT -= dt; g.x += g.vx * dt; g.y = S.surfaceY(g.x);
      // rocking and rolling: a spring toward the resting angle that is slow and under-damped, so a berg that has lost balance wallows
      double acc = 1.3 * (g.rotT - g.rot) - 0.5 * g.rotV; g.rotV += acc * dt; g.rot += g.rotV * dt; g.rot = Math.max(-1.7, Math.min(1.7, g.rot)); if (Math.abs(g.rotV) < 0.02 && Math.abs(g.rotT - g.rot) < 0.05) g.rotT = g.rot;
      g.rollSplash -= dt; if (Math.abs(g.rotV) > 0.22 && g.rollSplash <= 0) { g.rollSplash = 0.35; double e = (g.rotV > 0 ? 1 : -1) * g.w * g.scale; S.splash(g.x + e, 9 * Math.abs(g.rotV) * 4, g.w * g.scale * 0.3); S.seaHits.add(new double[] { g.x + e, g.y, 0, 330, 7, 0, 0 }); }
      // melting: bergs only waste away in warmer water (the south edge of the cold)
      g.scale -= dt * 0.00003 * Math.max(0, wc + 1.0) * (g.growler ? 5 : 1); if (g.scale < (g.growler ? 0.35 : 0.14)) { S.bergs.remove(g); S.splash(g.x, 6, 10); continue; }
      place(g, g.y, dt); double sz = g.growler ? 0.2 : Math.min(1.5, 0.5 + g.w * g.scale / 300), maxX = g.w * g.scale * 1.3 + (g.growler ? 0 : g.toeLen * g.scale);
      // cannon shot breaks off ice
      for (Combat.Ball ball : S.balls) { if (ball.dead || ball.hit || Math.abs(ball.x - g.x) > maxX || ball.y < g.top() - 20 || ball.y > g.y + g.d * g.scale + 20) continue;
        if (!inPoly(g.wp, ball.x, ball.y)) continue; ball.dead = true; double dmg = Math.min(0.5, 0.0012 * ball.r + 0.0002 * ball.mass), fl = g.growler ? 3 : 1; g.hp -= dmg * fl; g.chip += dmg; g.rotV += (ball.x < g.x ? 1 : -1) * 0.05; g.hitT = 0.4;
        S.fx(ball.x, ball.y, 0.9, 0.5, "230;240;255"); S.seaHits.add(new double[] { ball.x, Math.min(ball.y, g.y), 0, 260, 5, 0, 0 });
        if (g.chip > 0.06 && !g.growler) { g.chip = 0; calve(S, g, ball.x, 0.05 + 0.04 * Rng.random()); } }
      if (g.hp <= 0) { S.bergs.remove(g); if (!g.growler && g.scale > 0.45) breakUp(S, g); else { S.splash(g.x, 8, 14); S.fx(g.x, g.y - 6, 1.2, 0.6, "225;238;255"); } continue; }
      // ships
      for (Body b : new ArrayList<>(S.bodies)) {
        if (b.debris || b.sunk) continue; double rad = (b.rad != 0 ? b.rad : 250) + maxX + 80; if (Math.abs(b.x - g.x) > rad) continue;
        if (b.player && g.t - g.warn > 25 && Math.abs(b.x - g.x) < sight(S, g) && Math.abs(b.vx) > 20 && (b.x < g.x) == (b.vx - g.vx > 0)) { g.warn = g.t; S.say(g.growler ? "Growler ahead: ice just under the water" : g.toeLen > g.w * 0.5 ? "Iceberg ahead! It looks wider under the water" : "Iceberg ahead!"); }
        double rel = Math.abs(b.vx - g.vx) + 0.5 * Math.abs(b.vy); boolean any = false; double lowest = -1e9;
        for (Blk bl : new ArrayList<>(b.blocks)) {
          if (!bl.alive) continue; double[] c = b.worldOf(bl.gx, bl.gy); if (Math.abs(c[0] - g.x) > maxX + 40 || c[1] < g.top() - 30 || c[1] > g.y + g.d * g.scale + 30) continue;
          if (!overlap(g.wp, b.worldPts(bl))) continue; any = true; lowest = Math.max(lowest, c[1]);
          double dmg = bl.maxHp * 0.004 * rel * sz * dt * (rel > 40 ? 1.5 : 1); if (rel > 6) { Combat.hitBlock(b, bl, dmg, c); dealt += dmg; }
        }
        if (any) {
          double dir = b.x >= g.x ? 1 : -1, under = lowest > g.y + 6 ? 1 : 0;       // a block below the waterline touches the part you cannot see
          if ((b.vx - g.vx) * dir < 0) { b.vx = g.vx + (b.vx - g.vx) * -0.25; S.splash(g.x + dir * g.w * g.scale, 7, 4); if (rel > 25) { S.fx(g.x + dir * g.w * g.scale * 0.9, g.y - 6, 1.1, 0.5, "230;240;255"); if (b.player) S.say(under > 0 ? "We struck the ice under the water!" : "We hit the berg!"); } g.rotV += -dir * Math.min(0.5, rel * 0.004); }
          if (rel > 8 && g.hitT <= 0) { g.hitT = 0.3; S.fx(g.x + dir * g.w * g.scale * 0.9, g.y - 4, 0.6, 0.35, "225;238;255"); S.seaHits.add(new double[] { b.x - dir * 30, g.y, 0, 200, 4, 0, 0 }); }
          g.hp -= rel * 0.00035 * (b.M > 0 ? Math.min(3, b.M / 3000) : 1) * dt * 60 * (g.growler ? 4 : 1 / Math.max(0.5, g.scale * 1.5)); g.chip += rel * 0.00018 * dt * 60;
          if (g.chip > 0.1 && !g.growler && rel > 15) { g.chip = 0; calve(S, g, b.x, 0.06); }
          b.vx += dir * (15 + 45 * sz) * dt; g.vx -= dir * 0.3 * dt * (g.growler ? 8 : 0.5);
        }
      }
    }
  }
}
