package cp.audio;

import cp.*;
import java.util.*;

/** Sound for a sea battle, from what the simulation shows: muzzle flashes, splashes, splinters, a mast or a sail going, a rope parting, a hull or a wreck changing speed all at once, something crossing the water.
 *  It only READS the world and never changes it, so a muted game plays the same fight. Loud things are rate-limited so a broadside is a broadside and not a wall of noise. */
public final class BattleAudio {
  private BattleAudio() {}
  static Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
  static final class BS { double vx, vy, y; boolean init, under; double cool; }
  static final IdentityHashMap<Body, BS> bs = new IdentityHashMap<>(); static final IdentityHashMap<Mast, double[]> ms = new IdentityHashMap<>(); static final IdentityHashMap<Body.RopeRt, Boolean> ropes = new IdentityHashMap<>();
  static double clock, budget = 12; static long last; static final Map<String, Double> cool = new HashMap<>();
  static final Random R = Sfx.R;

  static void emit(String name, double x, double cx, double range, double vol, double pitch) {
    double dx = x - cx, v = Sfx.near(dx, range * 4) * vol; if (v < 0.02 || budget < 1) return; Double c = cool.get(name); if (c != null && clock < c) return; cool.put(name, clock + 0.05 + 0.04 * R.nextDouble()); budget--;
    Sfx.play(name, Math.min(1, v), Sfx.pan(dx, range), pitch);
  }
  /** cx = the world x at the centre of the screen, range = half the width of the screen in world units */
  static double camX, range = 640;
  public static void step(World S, double cx, double range) {
    camX = cx; BattleAudio.range = range;
    Sfx.start(); long now = System.nanoTime(); double dt = last == 0 ? 0.016 : Math.min(0.1, (now - last) / 1e9); last = now; clock += dt; budget = Math.min(14, budget + dt * 18);
    Set<Object> cur = Collections.newSetFromMap(new IdentityHashMap<>());
    for (double[] m : S.muzzles) { cur.add(m); if (!seen.contains(m)) emit("boom", m[0], cx, range, 0.35 + 0.6 * Sfx.near(m[0] - cx, range * 4), 0.92 + 0.16 * R.nextDouble()); }
    for (double[] h : S.seaHits) { cur.add(h); if (!seen.contains(h)) { double sz = Math.max(0, Math.min(1, h.length > 3 ? h[3] / 520 : 0.4)); emit(sz > 0.7 ? "splash_huge" : sz > 0.3 ? "splash_big" : "splash_small", h[0], cx, range, 0.25 + 0.6 * sz, 0.85 + 0.3 * R.nextDouble()); } }
    int fresh = 0; double sx = 0, sy = 0; for (World.Splinter p : S.spl) { cur.add(p); if (!seen.contains(p)) { fresh++; sx += p.x; sy += p.y; } }
    if (fresh > 0) { sx /= fresh; double vol = Math.min(1, 0.25 + 0.05 * fresh); emit(fresh >= 40 ? "wood_tear_big" : fresh >= 8 ? "wood_rip" : fresh >= 3 ? "wood_snap_m" : "wood_snap_s", sx, cx, range, vol, 0.9 + 0.2 * R.nextDouble()); }
    for (World.Fx f : S.fxList) { cur.add(f); if (!seen.contains(f) && f.scale >= 0.45) emit("crack", f.x, cx, range, 0.15 + 0.5 * Math.min(1, f.scale), 0.8 + 0.5 * R.nextDouble()); }
    for (Body b : new ArrayList<>(S.bodies)) {
      BS s = bs.computeIfAbsent(b, k -> new BS()); double surf = S.water.surfaceY(b.x), m = Math.max(1, b.M), big = Math.min(1, Math.sqrt(m) / 120);
      if (!s.init) { s.init = true; s.vx = b.vx; s.vy = b.vy; s.y = b.y; s.under = b.y > surf; if (b.debris && b.blocks.size() > 0) emit(b.blocks.size() > 14 ? "wood_tear_big" : "wood_rip", b.x, cx, range, 0.4 + 0.5 * big, 0.9 + 0.2 * R.nextDouble()); continue; }
      double dv = Math.hypot(b.vx - s.vx, b.vy - s.vy); s.cool -= dt;
      boolean under = b.y > surf; if (under != s.under && (b.debris || b.blocks.size() < 40)) { double sp = Math.hypot(b.vx, b.vy); if (sp > 60) emit(big > 0.55 ? "splash_huge" : big > 0.2 ? "splash_big" : "splash_small", b.x, cx, range, Math.min(1, 0.2 + 0.4 * big + sp / 900), 0.85 + 0.3 * R.nextDouble()); } s.under = under;
      double thr = b.debris ? 110 : 55; if (dv > thr && s.cool <= 0) { s.cool = 0.2; double v = Math.min(1, dv / 500) * (0.4 + 0.6 * big) + 0.15; emit(b.debris ? (big > 0.35 ? "wood_thud" : "wood_snap_m") : "hull_slam", b.x, cx, range, Math.min(1, v), 0.85 + 0.3 * R.nextDouble()); }
      s.vx = b.vx; s.vy = b.vy; s.y = b.y;
      for (Mast k : b.masts) { double[] st = ms.computeIfAbsent(k, q -> new double[] { q.alive ? 1 : 0, torn(q), gone(q) }); double[] w = b.worldOf(k.x, k.y + k.h * 0.5); if (st[0] == 1 && !k.alive) { st[0] = 0; emit("mast_break", w[0], cx, range, 1, 0.92 + 0.12 * R.nextDouble()); }
        double tn = torn(k), gn = gone(k); if (tn > st[1] + 0.12) { emit("sail_rip", w[0], cx, range, 0.5 + 0.4 * Math.min(1, tn - st[1]), 0.9 + 0.2 * R.nextDouble()); st[1] = tn; } else if (tn < st[1]) st[1] = tn; if (gn > st[2]) { emit("sail_tear", w[0], cx, range, 0.85, 0.95 + 0.1 * R.nextDouble()); } st[2] = gn; }
      for (Body.RopeRt r : b.ropes) { Boolean was = ropes.get(r); if (was == null) ropes.put(r, r.alive); else if (was && !r.alive) { ropes.put(r, false); emit("rope_snap", b.x, cx, range, 0.45, 0.9 + 0.25 * R.nextDouble()); } }
    }
    if (bs.size() > 200) bs.keySet().retainAll(new HashSet<>(S.bodies));
    seen = cur;
    double rain = S.weather != null ? S.weather.rain() : 0; Sfx.ambient("waves", 0.5); Sfx.ambient("wind", 0.22 + 0.4 * (S.weather != null ? S.weather.darkness() : 0)); Sfx.ambient("rain", Math.min(1, rain * 1.3) * 0.7);
  }
  static double torn(Mast k) { double t = 0; if (k.stear != null) for (double v : k.stear) t += v; return t; }
  static double gone(Mast k) { double n = 0; if (k.sgone != null) for (boolean g : k.sgone) if (g) n++; return n; }
  /** a bell struck at world x: loudest near the camera (the camera and its half-width are noted by step) */
  public static void bellAt(double wx, double amp, double pitch) { bellAt(wx, amp, pitch, "bell_strike"); }
  public static void bellAt(double wx, double amp, double pitch, String snd) { double dx = wx - camX; double n = Sfx.near(dx, Math.max(600, range * 1.6)); if (n <= 0.02) return; Sfx.play(snd, 0.7 * amp * n, Sfx.pan(dx, Math.max(1, range)), pitch); }
}
