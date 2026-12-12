package cp;

import java.util.*;
import static cp.Data.*;

/** The sea's other waves, beyond the wind chop and storm swell of Water: capillary ripples, distant-storm swell, cross sea, the tide, storm surge on a coast, infragravity breathing, rogue waves
 *  ("three sisters"), a meteotsunami ahead of a squall, a tsunami when the volcano fires, and the wake of every moving ship. Logic only: it sets Water's knobs and spawns its travelling pulses. */
public final class Waves {
  /** chart distance from the ship to the volcano (set by the sea view; huge when none is near) */
  public static double volcanoDist = 1e9;
  public static double dealtWake;                         // test stat
  static double sisT = 200, volT = 0, wakeT, eruptAt = -1; static int lastPhase = -1, lastKind = -1;
  static final IdentityHashMap<Body, double[]> HULL = new IdentityHashMap<>();
  public static void reset() { sisT = 150 + Rng.random() * 200; wakeT = 0; eruptAt = -1; lastPhase = -1; lastKind = -1; HULL.clear(); volcanoDist = 1e9; }
  /** the tide is the moon's. Day 0 is a new moon (29.53 days to the next). The moon crosses the sky each 24 h 50 min, so it is overhead (or underfoot) twice in that time: the water is high at both, low between, i.e. a 12.42 h cycle.
   *  It is stronger at new and full moon (spring tides, sun and moon pulling together) and weaker at the quarters (neaps). The moon drawn in the sky (SkyState) crosses at moonTransit(day), so high water is when it is straight up. */
  public static final double SYNODIC = 29.53;
  public static double tide(double day) { double age = day % SYNODIC; double phi = 2 * Math.PI * ((1 - 1 / SYNODIC) * day - 0.5); return 9 * (1 + 0.45 * Math.cos(4 * Math.PI * age / SYNODIC)) * Math.cos(2 * phi); }
  /** the hour of the day (0..24) at which the moon crosses the meridian: noon at a new moon, 50 minutes later each day; full moon at midnight */
  public static double moonTransit(double day) { double age = ((day % SYNODIC) + SYNODIC) % SYNODIC; return (12 + 24 * age / SYNODIC) % 24; }

  public static void update(World S, double dt) {
    if (S == null || S.weather == null || S.player == null || S.water == null) return; dt = Math.min(dt, 0.1);
    Weather wx = S.weather; Water W = S.water; boolean storm = wx.phase == Weather.STORM;
    // --- what the sea is made of right now
    W.rip += ((0.35 + 0.65 * Math.min(1, S.wind.speed / 0.9)) * (wx.waveK() > 1.4 ? 0.6 : 1) - W.rip) * Math.min(1, dt / 8);
    double swellT = Math.min(1.5, 0.15 + 0.5 * Math.max(0, wx.lat < 0.6 ? 1 : 0.6) + (storm ? 0 : 0.35 * (wx.phase == Weather.CLEAR ? 1 : 0))); if (wx.waveK() > 1.4) swellT *= 0.4;   // a calm sea still rolls with an old swell, most just after a storm has passed
    W.swell += (swellT - W.swell) * Math.min(1, dt / 40);
    double crossT = storm && wx.kind == Weather.K_FRONTAL ? 0.5 + 0.1 * wx.sev : wx.phase == Weather.CLEAR ? 0.7 : 0; W.cross += (Math.min(1, crossT) - W.cross) * Math.min(1, dt / 30);     // a front's wind shift or a clearing sea leaves two systems crossing
    double over = Math.max(0, wx.waveK() - 1); W.ig += ((0.4 + 3 * over) - W.ig) * Math.min(1, dt / 30);
    double surge = wx.coast && storm ? Math.min(45, 16 * Math.max(0, wx.sev - 1.4)) : 0;
    double tide = Roster.R != null ? tide(Roster.R.day) : 0;
    W.level += (tide + surge - W.level) * Math.min(1, dt / 12);
    if (wx.coast && storm && surge > 20 && S.t - surgeMsg > 120) { surgeMsg = S.t; S.say("Storm surge: the sea is piling up against the coast"); }
    // --- events
    if (storm && wx.sev >= 3.3) { sisT -= dt * (0.6 + 0.4 * wx.sev / 3); if (sisT <= 0) { sisT = 160 + Rng.random() * 260; spawn(S, Water.SISTERS, 190, 55 + 18 * wx.sev, 130, 7500, "Lookout: three great waves coming from the "); } }
    if (storm && wx.kind == Weather.K_CONVECTIVE && wx.sev >= 2.6 && (lastPhase != Weather.STORM || lastKind != wx.kind)) spawn(S, Water.METEO, 420, 40 + 8 * wx.sev, 260, 6500, "The squall line shoves a wall of water ahead of it, from the ");
    lastPhase = wx.phase; lastKind = wx.kind;
    if (volcanoDist < 420) { volT -= dt; if (eruptAt < 0 && Rng.random() < dt / 600) { eruptAt = S.t; S.say("The Isle of Ashes fires! Hold on: the sea is drawing back"); S.fx(S.player.x, S.player.y - 400, 0.5, 0.5, "255;120;40"); } }
    if (eruptAt >= 0 && S.t - eruptAt > 6) { eruptAt = -1; double k = 1 - volcanoDist / 420; spawn(S, Water.TSUNAMI, 640, 55 + 120 * k, 900, 9000, null); }
    // --- wakes
    wakeT -= dt; if (wakeT <= 0) { wakeT = 0.1; for (Body b : new ArrayList<>(S.bodies)) wake(S, b, 0.1); }
  }
  static double surgeMsg = -1e9;
  public static void spawn(World S, int type, double v, double amp, double w, double dist, String msg) {
    Water.Pulse p = new Water.Pulse(); p.type = type; p.v = v; p.amp = amp; p.w = w; double dir = S.wind.dir >= 0 ? 1 : -1; if (type == Water.TSUNAMI) dir = Rng.random() < 0.5 ? 1 : -1; p.dir = dir;
    p.x0 = S.player.x - dir * dist; p.t0 = S.water.t; p.maxAge = (2 * dist + 2000) / v; S.water.pulses.add(p);
    if (msg != null) S.say(msg + (dir > 0 ? "left!" : "right!")); }
  /** a hull under way pushes up a bow wave and leaves a trailing wake: columns are kicked at the stem and the stern, the sea carries them away behind */
  static void wake(World S, Body b, double dt) {
    if (b.debris || b.sunk || b.blocks.isEmpty() || Math.abs(b.vx) < 12) return; double sy = S.water.surfaceYFast(b.x); if (Math.abs(b.y - sy) > 260) return;
    double[] h = HULL.get(b); if (h == null) { double lo = 1e9, hi = -1e9; for (Body.Blk bl : b.blocks) for (double[] p : bl.pts) { lo = Math.min(lo, p[0]); hi = Math.max(hi, p[0]); } h = new double[] { lo, hi }; HULL.put(b, h); }
    double sp = Math.min(260, Math.abs(b.vx)), dir = b.vx > 0 ? 1 : -1; double[] bow = b.worldOf(dir > 0 ? h[1] : h[0], 0), stern = b.worldOf(dir > 0 ? h[0] : h[1], 0);
    double k = 0.2 + sp * 0.012; S.water.splash(bow[0], -k * 0.6, 2); S.water.splash(stern[0] - dir * 8, k * 0.8, 3); dealtWake += k;
  }
}
